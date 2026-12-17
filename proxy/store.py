"""Accounts, per-account encrypted data, the hashed guard index and rate limits.

Everything that belongs to a person lives under their account id:

  foapp:v2:acct:<id>      account row (phone, password hash, session version,
                          recovery hash, canary result, lock state)
  foapp:v2:phone:<phone>  phone -> account id
  foapp:v2:data:<id>      AES-GCM blob: conversation id, turns, stated facts
  foapp:v2:guard          SET of HMAC hashes of every stated fact, so one
                          account's words can be recognised in another account's
                          answer without ever reading their plaintext

The data key is derived per account: HKDF(server secret, info="acct:<id>").
The guard index holds only irreversible HMACs, never plaintext.

The server secret comes from AUTH_SECRET / MEMORY_SECRET when they are set. If
they are not, the process generates one and keeps it in Redis, which is weaker
(a copy of Redis then holds both the secret and the ciphertext) and is reported
as such in the README.
"""

import base64
import hashlib
import hmac
import json
import os
import secrets
import threading
import time

import redis
from cryptography.hazmat.primitives.ciphers.aead import AESGCM
from cryptography.hazmat.primitives import hashes
from cryptography.hazmat.primitives.kdf.hkdf import HKDF

import auth

PREFIX = os.environ.get("MEMORY_KEY_PREFIX", "foapp:v2")
TTL_SECONDS = 60 * 60 * 24 * 30
REDIS_URL = os.environ.get("REDIS_URL", "").strip()

CHAT_PER_MINUTE_ACCOUNT = int(os.environ.get("CHAT_PER_MINUTE_ACCOUNT", "30"))
CHAT_PER_MINUTE_IP = int(os.environ.get("CHAT_PER_MINUTE_IP", "60"))
SIGNUP_PER_DAY_IP = int(os.environ.get("SIGNUP_PER_DAY_IP", "5"))


class Store:
    def __init__(self):
        self._client = None
        self._local = {}
        self._feature_lock = threading.RLock()
        self.prefix = PREFIX
        if REDIS_URL:
            try:
                self._client = redis.from_url(
                    REDIS_URL,
                    decode_responses=True,
                    socket_timeout=4,
                    socket_connect_timeout=4,
                )
                self._client.ping()
            except Exception:
                self._client = None
        self.backend = "redis" if self._client is not None else "memory"

    # ---------------------------------------------------------------- secrets
    def _secret(self, name, env_name):
        value = os.environ.get(env_name, "").strip()
        if value:
            return value.encode()
        if self._client is not None:
            key = "%s:secret:%s" % (PREFIX, name)
            existing = self._client.get(key)
            if existing:
                return existing.encode()
            generated = secrets.token_hex(32)
            self._client.setnx(key, generated)
            return (self._client.get(key) or generated).encode()
        if name not in self._local:
            self._local[name] = secrets.token_hex(32)
        return self._local[name].encode()

    @property
    def auth_secret(self):
        return self._secret("auth", "AUTH_SECRET").decode()

    def _data_key(self, account_id):
        return HKDF(
            algorithm=hashes.SHA256(),
            length=32,
            salt=b"fo-app-v2",
            info=("acct:" + account_id).encode(),
        ).derive(self._secret("memory", "MEMORY_SECRET"))

    # ----------------------------------------------------------------- redis
    def _get(self, key):
        if self._client is not None:
            return self._client.get(key)
        return self._local.get(key)

    def _set(self, key, value, ttl=TTL_SECONDS):
        if self._client is not None:
            self._client.set(key, value, ex=ttl)
        else:
            self._local[key] = value

    def _delete(self, key):
        if self._client is not None:
            self._client.delete(key)
        else:
            self._local.pop(key, None)

    # -------------------------------------------------------------- accounts
    def _acct_key(self, account_id):
        return "%s:acct:%s" % (PREFIX, account_id)

    def _phone_key(self, phone):
        return "%s:phone:%s" % (PREFIX, phone)

    def account_by_phone(self, phone):
        account_id = self._get(self._phone_key(phone))
        if not account_id:
            return None, None
        record = self.account(account_id)
        if not record:
            self._delete(self._phone_key(phone))
            return None, None
        return account_id, record

    def _email_key(self, email):
        return "%s:email:%s" % (PREFIX, email)

    def account_by_email(self, email):
        account_id = self._get(self._email_key(email))
        if not account_id:
            return None, None
        record = self.account(account_id)
        if not record:
            # The row is gone but the address still pointed at it: drop the stale claim.
            self._delete(self._email_key(email))
            return None, None
        return account_id, record

    def copy_from(self, old_url, apply=False):
        """Copy every key this app owns from an older Redis into this one.

        Read-only unless apply=True. Values are copied byte for byte and keep their
        remaining lifetime; nothing is deleted from the old store, so a bad copy can
        always be retried against the untouched original.
        """
        import redis as _redis

        old = _redis.from_url(old_url, decode_responses=True, socket_timeout=8, socket_connect_timeout=8)
        old.ping()
        if self._client is None:
            return {"ok": False, "error": "this process is not on a Redis backend"}

        found = copied = 0
        by_type = {}
        for key in old.scan_iter(match=PREFIX + ":*", count=500):
            found += 1
            kind = old.type(key)
            by_type[kind] = by_type.get(kind, 0) + 1
            if not apply:
                continue
            ttl = old.ttl(key)
            if kind == "string":
                value = old.get(key)
                if value is None:
                    continue
                if ttl and ttl > 0:
                    self._client.set(key, value, ex=ttl)
                else:
                    self._client.set(key, value)
            elif kind == "set":
                members = old.smembers(key)
                if not members:
                    continue
                self._client.sadd(key, *members)
                if ttl and ttl > 0:
                    self._client.expire(key, ttl)
            elif kind == "hash":
                mapping = old.hgetall(key)
                if not mapping:
                    continue
                self._client.hset(key, mapping=mapping)
                if ttl and ttl > 0:
                    self._client.expire(key, ttl)
            else:
                by_type["skipped_" + kind] = by_type.pop(kind, 1)
                continue
            copied += 1

        return {"ok": True, "applied": bool(apply), "found": found, "copied": copied, "types": by_type}

    def _claim_email(self, email, account_id):
        """Point an address at an account only if nothing else holds it."""
        key = self._email_key(email.strip().lower())
        if self._get(key):
            return False
        self._set(key, account_id, ttl=TTL_SECONDS * 12)
        return True

    def link_email(self, account_id, email):
        record = self.account(account_id)
        if not record:
            return None
        record["email"] = email
        self.save_account(account_id, record)
        self._set(self._email_key(email), account_id, ttl=TTL_SECONDS * 12)
        return record

    def account(self, account_id):
        raw = self._get(self._acct_key(account_id))
        if not raw:
            return None
        try:
            return json.loads(raw)
        except ValueError:
            return None

    def save_account(self, account_id, record):
        self._set(self._acct_key(account_id), json.dumps(record))
        if record.get("phone"):
            self._set(self._phone_key(record["phone"]), account_id, ttl=None if False else TTL_SECONDS * 12)

    def _github_key(self, github_id):
        return "%s:gh:%s" % (PREFIX, str(github_id))

    def account_by_github(self, github_id):
        account_id = self._get(self._github_key(github_id))
        if not account_id:
            return None, None
        record = self.account(account_id)
        if not record:
            self._delete(self._github_key(github_id))
            return None, None
        return account_id, record

    def link_github(self, account_id, github_id, github_login):
        record = self.account(account_id)
        if not record:
            return None
        record["githubId"] = str(github_id)
        record["githubLogin"] = github_login
        self.save_account(account_id, record)
        self._set(self._github_key(github_id), account_id, ttl=TTL_SECONDS * 12)
        return record

    def create_github_account(self, github_id, github_login):
        account_id = "acct_" + secrets.token_hex(12)
        record = {
            "accountId": account_id,
            "phone": None,
            "githubId": str(github_id),
            "githubLogin": github_login,
            "createdAt": _now(),
            "sessionVersion": 1,
            "failedLogins": 0,
            "lockedUntil": 0,
            "canary": {"checks": 0, "failures": 0, "lastResult": "pending", "lastRunAt": ""},
        }
        self.save_account(account_id, record)
        self._set(self._github_key(github_id), account_id, ttl=TTL_SECONDS * 12)
        return record

    def _google_key(self, google_id):
        return "%s:goog:%s" % (PREFIX, str(google_id))

    def account_by_google(self, google_id):
        account_id = self._get(self._google_key(google_id))
        if not account_id:
            return None, None
        record = self.account(account_id)
        if not record:
            self._delete(self._google_key(google_id))
            return None, None
        return account_id, record

    def link_google(self, account_id, google_id, google_email):
        record = self.account(account_id)
        if not record:
            return None
        record["googleId"] = str(google_id)
        record["googleEmail"] = google_email
        self.save_account(account_id, record)
        self._set(self._google_key(google_id), account_id, ttl=TTL_SECONDS * 12)
        if google_email:
            # Claim the address so a password signup cannot register the same one, but
            # never take it from an account that already holds it.
            self._claim_email(str(google_email), account_id)
        return record

    def create_google_account(self, google_id, google_email):
        account_id = "acct_" + secrets.token_hex(12)
        record = {
            "accountId": account_id,
            "phone": None,
            "googleId": str(google_id),
            "googleEmail": google_email,
            "createdAt": _now(),
            "sessionVersion": 1,
            "failedLogins": 0,
            "lockedUntil": 0,
            "canary": {"checks": 0, "failures": 0, "lastResult": "pending", "lastRunAt": ""},
        }
        self.save_account(account_id, record)
        self._set(self._google_key(google_id), account_id, ttl=TTL_SECONDS * 12)
        if google_email:
            # Claim the address so a password signup cannot register the same one, but
            # never take it from an account that already holds it.
            self._claim_email(str(google_email), account_id)
        return record

    def put_handoff(self, account_id, linked):
        code = secrets.token_hex(18)
        self._set("%s:handoff:%s" % (PREFIX, code), json.dumps({"a": account_id, "l": bool(linked)}), ttl=120)
        return code

    def take_handoff(self, code):
        if not isinstance(code, str) or len(code) < 16:
            return None
        key = "%s:handoff:%s" % (PREFIX, code)
        raw = self._get(key)
        if not raw:
            return None
        self._delete(key)
        try:
            return json.loads(raw)
        except ValueError:
            return None

    def create_account(self, phone, password, recovery_code, email=None):
        account_id = "acct_" + secrets.token_hex(12)
        salt, digest = auth.hash_password(password)
        rsalt, rdigest = auth.hash_recovery(recovery_code)
        record = {
            "accountId": account_id,
            "phone": phone,
            "email": email,
            "passwordSalt": salt,
            "passwordHash": digest,
            "recoverySalt": rsalt,
            "recoveryHash": rdigest,
            "createdAt": _now(),
            "sessionVersion": 1,
            "failedLogins": 0,
            "lockedUntil": 0,
            "canary": {"checks": 0, "failures": 0, "lastResult": "pending", "lastRunAt": ""},
        }
        self.save_account(account_id, record)
        if email:
            self._set(self._email_key(email), account_id, ttl=TTL_SECONDS * 12)
        return record

    # -------------------------------------------------------------- sessions
    def bump_session(self, account_id):
        record = self.account(account_id)
        if not record:
            return None
        record["sessionVersion"] = int(record.get("sessionVersion", 1)) + 1
        self.save_account(account_id, record)
        return record["sessionVersion"]

    def tokens_for(self, account_id, session_version):
        secret = self.auth_secret
        access, access_ttl, _ = auth.issue_token(secret, account_id, session_version, "access")
        refresh, refresh_ttl, refresh_jti = auth.issue_token(secret, account_id, session_version, "refresh")
        self._set(self._refresh_key(account_id), refresh_jti)
        return {
            "accessToken": access,
            "refreshToken": refresh,
            "expiresInSeconds": access_ttl,
            "refreshExpiresInSeconds": refresh_ttl,
        }

    def _refresh_key(self, account_id):
        return "%s:rt:%s" % (PREFIX, account_id)

    def verify_refresh(self, token):
        """A refresh token is good only while it is the newest one for the account."""
        payload = auth.verify_token(self.auth_secret, token, "refresh")
        if not payload:
            return None, None
        record = self.account(payload.get("sub"))
        if not record:
            return None, None
        if int(payload.get("sv", -1)) != int(record.get("sessionVersion", 0)):
            return None, None
        pinned = self._get(self._refresh_key(payload["sub"]))
        if pinned and payload.get("jti") != pinned:
            return None, None
        return payload["sub"], record

    def verify(self, token, kind="access"):
        payload = auth.verify_token(self.auth_secret, token, kind)
        if not payload:
            return None, None
        record = self.account(payload.get("sub"))
        if not record:
            return None, None
        if int(payload.get("sv", -1)) != int(record.get("sessionVersion", 0)):
            return None, None
        return payload["sub"], record

    # ------------------------------------------------------------ encrypted data
    def _data_key_name(self, account_id):
        return "%s:data:%s" % (PREFIX, account_id)

    def data(self, account_id):
        raw = self._get(self._data_key_name(account_id))
        if not raw:
            return {}
        try:
            blob = base64.b64decode(raw)
            plaintext = AESGCM(self._data_key(account_id)).decrypt(blob[:12], blob[12:], account_id.encode())
            return json.loads(plaintext)
        except Exception:
            return {}

    def save_data(self, account_id, record):
        plaintext = json.dumps(record).encode()
        nonce = os.urandom(12)
        blob = nonce + AESGCM(self._data_key(account_id)).encrypt(nonce, plaintext, account_id.encode())
        self._set(self._data_key_name(account_id), base64.b64encode(blob).decode())

    # --------------------------------------------------------- private notebooks
    def _notebook_key_name(self, account_id):
        return "%s:notebooks:%s" % (PREFIX, account_id)

    def _notebook_codec(self, account_id):
        return AESGCM(self._data_key(account_id)), ("notebooks:" + account_id).encode()

    @staticmethod
    def _decode_notebooks(raw, codec, aad):
        if raw is None:
            return {}
        blob = base64.b64decode(raw)
        rows = json.loads(codec.decrypt(blob[:12], blob[12:], aad))
        if not isinstance(rows, dict):
            raise ValueError("Bad notebook store shape.")
        return rows

    @staticmethod
    def _encode_notebooks(rows, codec, aad):
        nonce = os.urandom(12)
        body = json.dumps(rows, separators=(",", ":"), ensure_ascii=False).encode()
        return base64.b64encode(nonce + codec.encrypt(nonce, body, aad)).decode()

    def read_notebooks(self, account_id):
        codec, aad = self._notebook_codec(account_id)
        return self._decode_notebooks(self._get(self._notebook_key_name(account_id)), codec, aad)

    def update_notebooks(self, account_id, edit):
        """Serialize concurrent edits without rewriting the account's Chat or Task record."""
        key = self._notebook_key_name(account_id)
        account_key = self._acct_key(account_id)
        codec, aad = self._notebook_codec(account_id)
        if self._client is not None:
            for _ in range(8):
                with self._client.pipeline() as tx:
                    try:
                        tx.watch(account_key, key)
                        if not tx.exists(account_key):
                            raise KeyError("Account is no longer active.")
                        rows = self._decode_notebooks(tx.get(key), codec, aad)
                        result = edit(rows)
                        tx.multi()
                        if rows:
                            tx.set(key, self._encode_notebooks(rows, codec, aad), ex=TTL_SECONDS * 12)
                        else:
                            tx.delete(key)
                        tx.execute()
                        return result
                    except redis.exceptions.WatchError:
                        continue
            raise RuntimeError("Concurrent notebook edits. Retry.")
        with self._feature_lock:
            if not self._get(account_key):
                raise KeyError("Account is no longer active.")
            rows = self._decode_notebooks(self._get(key), codec, aad)
            result = edit(rows)
            if rows:
                self._set(key, self._encode_notebooks(rows, codec, aad), ttl=TTL_SECONDS * 12)
            else:
                self._delete(key)
            return result

    # ------------------------------------------------------ private schedules
    def _schedule_key_name(self, account_id):
        return "%s:scheduled:%s" % (PREFIX, account_id)

    def _schedule_codec(self, account_id):
        return AESGCM(self._data_key(account_id)), ("scheduled:" + account_id).encode()

    def read_schedules(self, account_id):
        codec, aad = self._schedule_codec(account_id)
        return self._decode_notebooks(self._get(self._schedule_key_name(account_id)), codec, aad)

    def update_schedules(self, account_id, edit):
        key = self._schedule_key_name(account_id)
        account_key = self._acct_key(account_id)
        codec, aad = self._schedule_codec(account_id)
        if self._client is not None:
            for _ in range(8):
                with self._client.pipeline() as tx:
                    try:
                        tx.watch(account_key, key)
                        if not tx.exists(account_key):
                            raise KeyError("Account is no longer active.")
                        rows = self._decode_notebooks(tx.get(key), codec, aad)
                        result = edit(rows)
                        tx.multi()
                        if rows:
                            tx.set(key, self._encode_notebooks(rows, codec, aad), ex=TTL_SECONDS * 12)
                        else:
                            tx.delete(key)
                        tx.execute()
                        return result
                    except redis.exceptions.WatchError:
                        continue
            raise RuntimeError("Concurrent schedule edits. Retry.")
        with self._feature_lock:
            if not self._get(account_key):
                raise KeyError("Account is no longer active.")
            rows = self._decode_notebooks(self._get(key), codec, aad)
            result = edit(rows)
            if rows:
                self._set(key, self._encode_notebooks(rows, codec, aad), ttl=TTL_SECONDS * 12)
            else:
                self._delete(key)
            return result

    def due_add(self, account_id, ident, when):
        member = "%s:%s" % (account_id, ident)
        if self._client is not None:
            self._client.zadd(self.prefix + ":scheduled-due", {member: float(when)})
        else:
            self._local.setdefault(self.prefix + ":scheduled-due", {})[member] = float(when)

    def due_drop(self, account_id, ident):
        member = "%s:%s" % (account_id, ident)
        if self._client is not None:
            self._client.zrem(self.prefix + ":scheduled-due", member)
        else:
            self._local.get(self.prefix + ":scheduled-due", {}).pop(member, None)

    def due_pop(self, when, limit):
        """The due index holds only account ids, run ids and times, never a prompt or an answer."""
        key = self.prefix + ":scheduled-due"
        if self._client is not None:
            members = self._client.zrangebyscore(key, "-inf", float(when), start=0, num=limit)
            return [member for member in members if self._client.zrem(key, member)]
        rows = self._local.get(key, {})
        ready = sorted((score, member) for member, score in rows.items() if score <= when)[:limit]
        for _, member in ready:
            rows.pop(member, None)
        return [member for _, member in ready]

    # ---------------------------------------------------------- chat pictures
    def _images_key_name(self, account_id):
        return "%s:images:%s" % (PREFIX, account_id)

    def _image_key_name(self, account_id, image_id):
        return "%s:image:%s:%s" % (PREFIX, account_id, image_id)

    def _images_codec(self, account_id):
        return AESGCM(self._data_key(account_id)), ("images:" + account_id).encode()

    def read_images(self, account_id):
        codec, aad = self._images_codec(account_id)
        rows = self._decode_notebooks(self._get(self._images_key_name(account_id)), codec, aad)
        return rows.get("items") if isinstance(rows.get("items"), list) else []

    def add_image(self, account_id, row, data_url, keep=200):
        """The picture lives in its own encrypted key; only its details are indexed."""
        codec, aad = self._images_codec(account_id)
        nonce = os.urandom(12)
        blob = nonce + AESGCM(self._data_key(account_id)).encrypt(
            nonce, data_url.encode(), ("image:" + account_id + ":" + row["id"]).encode())
        self._set(self._image_key_name(account_id, row["id"]), base64.b64encode(blob).decode(), ttl=TTL_SECONDS * 12)

        def edit(rows):
            items = rows.get("items") if isinstance(rows.get("items"), list) else []
            items = [item for item in items if item.get("id") != row["id"]]
            items.append(row)
            rows["items"] = items[-keep:]
            return rows
        return self.update_images(account_id, edit)

    def update_images(self, account_id, edit):
        key = self._images_key_name(account_id)
        account_key = self._acct_key(account_id)
        codec, aad = self._images_codec(account_id)
        if self._client is not None:
            for _ in range(8):
                with self._client.pipeline() as tx:
                    try:
                        tx.watch(account_key, key)
                        if not tx.exists(account_key):
                            raise KeyError("Account is no longer active.")
                        rows = self._decode_notebooks(tx.get(key), codec, aad)
                        result = edit(rows)
                        tx.multi()
                        tx.set(key, self._encode_notebooks(rows, codec, aad), ex=TTL_SECONDS * 12)
                        tx.execute()
                        return result
                    except redis.exceptions.WatchError:
                        continue
            raise RuntimeError("Concurrent image edits. Retry.")
        with self._feature_lock:
            if not self._get(account_key):
                raise KeyError("Account is no longer active.")
            rows = self._decode_notebooks(self._get(key), codec, aad)
            result = edit(rows)
            self._set(key, self._encode_notebooks(rows, codec, aad), ttl=TTL_SECONDS * 12)
            return result

    def get_image(self, account_id, image_id):
        raw = self._get(self._image_key_name(account_id, image_id))
        if not raw:
            return None
        blob = base64.b64decode(raw)
        return AESGCM(self._data_key(account_id)).decrypt(
            blob[:12], blob[12:], ("image:" + account_id + ":" + image_id).encode()).decode()

    def drop_images(self, account_id):
        for row in self.read_images(account_id):
            self._delete(self._image_key_name(account_id, row.get("id") or ""))

    # ------------------------------------------------------------- guard index
    def _guard_key(self):
        return "%s:guard" % PREFIX

    def _token_hash(self, token):
        pepper = self._secret("guard", "GUARD_PEPPER")
        return hmac.new(pepper, _normalise(token).encode(), hashlib.sha256).hexdigest()

    def guard_add(self, tokens, account_id=None):
        hashes = [self._token_hash(t) for t in tokens if t and len(t.strip()) >= 3]
        if not hashes:
            return
        if self._client is not None:
            try:
                self._client.sadd(self._guard_key(), *hashes)
                if account_id:
                    self._client.sadd("%s:guard:%s" % (PREFIX, account_id), *hashes)
            except Exception:
                pass
        else:
            self._local.setdefault("__guard__", set()).update(hashes)

    def delete_account(self, account_id):
        """Remove the account row, its phone mapping, its data and its guard hashes."""
        record = self.account(account_id) or {}
        phone = record.get("phone")
        own_guard = "%s:guard:%s" % (PREFIX, account_id)
        removed_hashes = 0
        if self._client is not None:
            try:
                hashes = list(self._client.smembers(own_guard) or [])
                if hashes:
                    self._client.srem(self._guard_key(), *hashes)
                    removed_hashes = len(hashes)
                self._client.delete(own_guard)
            except Exception:
                pass
        else:
            self._local.pop(own_guard, None)
        with self._feature_lock:
            for row in (self.read_schedules(account_id) or {}).values():
                self.due_drop(account_id, row.get("id") or "")
            self._delete(self._acct_key(account_id))
            self._delete(self._notebook_key_name(account_id))
            self._delete(self._schedule_key_name(account_id))
            self.drop_images(account_id)
            self._delete(self._images_key_name(account_id))
        self._delete(self._data_key_name(account_id))
        self._delete(self._refresh_key(account_id))
        if phone:
            self._delete(self._phone_key(phone))
        # Release the addresses and provider ids this account held, but only the ones
        # that still point at it: never steal a claim another account now owns.
        for email in (record.get("email"), record.get("googleEmail")):
            if email:
                key = self._email_key(str(email).strip().lower())
                if self._get(key) == account_id:
                    self._delete(key)
        for key_name, value in (
            ("_google_key", record.get("googleId")),
            ("_github_key", record.get("githubId")),
        ):
            if value:
                key = getattr(self, key_name)(value)
                if self._get(key) == account_id:
                    self._delete(key)
        return {"deleted": True, "guardHashesRemoved": removed_hashes, "hadData": bool(record)}

    def guard_hit(self, answer, allowed_words):
        """True when the answer contains a word another account stated about itself."""
        # Normalised the same way as the stored tokens, so "9876501234." in a message
        # still excuses "9876501234" in the answer.
        allowed = {_normalise(w) for w in allowed_words if w}
        candidates = []
        for word in _words(answer):
            if word.lower() in allowed:
                continue
            candidates.append(self._token_hash(word))
        if not candidates:
            return False
        if self._client is not None:
            try:
                pipe = self._client.pipeline(transaction=False)
                for hashed in candidates:
                    pipe.sismember(self._guard_key(), hashed)
                return any(pipe.execute())
            except Exception:
                return False
        known = self._local.get("__guard__", set())
        return any(hashed in known for hashed in candidates)

    # ------------------------------------------------------------- rate limits
    def count(self, scope, ttl_seconds):
        key = "%s:rl:%s" % (PREFIX, scope)
        if self._client is not None:
            try:
                pipe = self._client.pipeline(transaction=True)
                pipe.incr(key)
                pipe.expire(key, ttl_seconds, nx=True)
                value, _ = pipe.execute()
                return int(value)
            except Exception:
                return 0
        bucket = self._local.setdefault("__rl__", {})
        entry = bucket.get(key)
        now = time.time()
        if not entry or entry[1] < now:
            entry = [0, now + ttl_seconds]
        entry[0] += 1
        bucket[key] = entry
        return entry[0]

    # ---------------------------------------------------------------- canary
    def account_ids(self, limit=50):
        if self._client is None:
            return []
        found = []
        try:
            for key in self._client.scan_iter(match="%s:acct:*" % PREFIX, count=100):
                found.append(key.rsplit(":", 1)[-1])
                if len(found) >= limit:
                    break
        except Exception:
            return []
        return found


def _normalise(token):
    """Digits keep only their digits, so 4111 1111 1111 1111 and 4111111111111111 match.

    Words keep their letters, with the same spaces and dashes removed.
    """
    import re

    text = (token or "").strip().lower()
    digits = re.sub(r"\D", "", text)
    letters = re.sub(r"[^a-z]", "", text)
    if len(digits) >= 3 and len(digits) >= len(letters):
        return digits
    return text


def _words(text):
    import re

    # Words and numbers both: a fact can be a phone number as easily as a name.
    return [w for w in re.findall(r"[A-Za-z0-9][A-Za-z0-9'’-]{2,}", text or "")]


def _now():
    return time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime())
