"""Accounts, sessions and password handling for the Fo proxy.

Passwords: scrypt from the standard library, random 16-byte salt, never
reversible and never logged. Tokens: HMAC-SHA256 over a compact JSON payload,
so they are stateless and cheap to check. Every token carries the account's
session version, so "sign out everywhere" is one counter bump.
"""

import base64
import hashlib
import hmac
import json
import os
import secrets
import time

SCRYPT_N = 2 ** 14
SCRYPT_R = 8
SCRYPT_P = 1
SCRYPT_DKLEN = 32

ACCESS_TTL_SECONDS = int(os.environ.get("ACCESS_TTL_SECONDS", str(60 * 30)))
REFRESH_TTL_SECONDS = int(os.environ.get("REFRESH_TTL_SECONDS", str(60 * 60 * 24 * 30)))
MAX_FAILED_LOGINS = int(os.environ.get("MAX_FAILED_LOGINS", "5"))
LOCKOUT_SECONDS = int(os.environ.get("LOCKOUT_SECONDS", str(15 * 60)))


def b64(raw):
    return base64.urlsafe_b64encode(raw).decode().rstrip("=")


def unb64(text):
    padding = "=" * (-len(text) % 4)
    return base64.urlsafe_b64decode(text + padding)


def normalize_phone(value):
    digits = "".join(ch for ch in str(value or "") if ch.isdigit())
    if len(digits) < 10 or len(digits) > 15:
        return None
    return digits


def hash_password(password, salt=None):
    salt = salt or secrets.token_bytes(16)
    digest = hashlib.scrypt(
        password.encode("utf-8"),
        salt=salt,
        n=SCRYPT_N,
        r=SCRYPT_R,
        p=SCRYPT_P,
        dklen=SCRYPT_DKLEN,
    )
    return b64(salt), b64(digest)


def check_password(password, salt_b64, digest_b64):
    try:
        salt = unb64(salt_b64)
        expected = unb64(digest_b64)
    except Exception:
        return False
    _salt, digest = hash_password(password, salt)
    return hmac.compare_digest(digest, b64(expected))


def new_recovery_code():
    """Readable one-time code, grouped for transcription."""
    raw = secrets.token_hex(8).upper()
    return "-".join(raw[i:i + 4] for i in range(0, len(raw), 4))


def hash_recovery(code):
    salt = secrets.token_bytes(16)
    digest = hashlib.pbkdf2_hmac("sha256", code.strip().upper().encode(), salt, 120_000)
    return b64(salt), b64(digest)


def check_recovery(code, salt_b64, digest_b64):
    try:
        salt = unb64(salt_b64)
        expected = unb64(digest_b64)
    except Exception:
        return False
    digest = hashlib.pbkdf2_hmac("sha256", code.strip().upper().encode(), salt, 120_000)
    return hmac.compare_digest(b64(digest), b64(expected))


def _sign(secret, payload_b64):
    return b64(hmac.new(secret.encode(), payload_b64.encode(), hashlib.sha256).digest())


def issue_token(secret, account_id, session_version, kind):
    ttl = ACCESS_TTL_SECONDS if kind == "access" else REFRESH_TTL_SECONDS
    payload = {
        "sub": account_id,
        "sv": session_version,
        "k": kind,
        "exp": int(time.time()) + ttl,
        "jti": secrets.token_hex(6),
    }
    body = b64(json.dumps(payload, separators=(",", ":")).encode())
    return body + "." + _sign(secret, body), ttl, payload["jti"]


def verify_token(secret, token, kind):
    """Return the payload, or None. Never raises on bad input."""
    if not isinstance(token, str) or token.count(".") != 1:
        return None
    body, signature = token.split(".", 1)
    if not hmac.compare_digest(_sign(secret, body), signature):
        return None
    try:
        payload = json.loads(unb64(body))
    except Exception:
        return None
    if payload.get("k") != kind:
        return None
    if int(payload.get("exp", 0)) < int(time.time()):
        return None
    return payload


def bearer_token(headers):
    value = headers.get("Authorization") or ""
    if not value.lower().startswith("bearer "):
        return None
    return value.split(" ", 1)[1].strip() or None
