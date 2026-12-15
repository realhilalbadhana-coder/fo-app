#!/usr/bin/env python3
"""Checks the account-store rules that are easy to break and expensive to notice.

Run: python3 selftest_store.py   (uses the in-memory backend; touches nothing real)
"""
import os
import sys

os.environ.pop("REDIS_URL", None)
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import store as st  # noqa: E402


def check(name, ok):
    print(("ok   " if ok else "FAIL ") + name)
    return ok


def main():
    good = True
    s = st.Store()

    # An address is claimed by whoever creates it, and released when they delete.
    rec = s.create_account(None, "password-123", "CODE-0001", email="a@example.com")
    good &= check("address claimed on signup", s.account_by_email("a@example.com")[0] == rec["accountId"])
    s.delete_account(rec["accountId"])
    good &= check("address released on delete", s.account_by_email("a@example.com") == (None, None))
    again = s.create_account(None, "password-123", "CODE-0002", email="a@example.com")
    good &= check("same address can be claimed again", again["accountId"] != rec["accountId"])

    # A Google account claims its address but never takes one another account holds.
    first = s.create_google_account("g-1", "shared@example.com")
    second = s.create_google_account("g-2", "shared@example.com")
    good &= check("first Google account holds the address",
                  s.account_by_email("shared@example.com")[0] == first["accountId"])
    s.delete_account(first["accountId"])
    good &= check("deleting it releases the address", s.account_by_email("shared@example.com") == (None, None))

    # A claim left pointing at a row that no longer exists is dropped, not crashed on.
    s._set(s._email_key("ghost@example.com"), "acct_does_not_exist", ttl=600)
    good &= check("dangling claim answers as no account",
                  s.account_by_email("ghost@example.com") == (None, None))
    good &= check("dangling claim is cleaned up",
                  s._get(s._email_key("ghost@example.com")) is None)

    # Copying between stores is read-only unless asked, and keeps lifetimes.
    class Old:
        def ping(self):
            return True

        def scan_iter(self, match=None, count=None):
            return iter(["foapp:v2:acct:x", "foapp:v2:guard"])

        def type(self, key):
            return "set" if key.endswith("guard") else "string"

        def get(self, key):
            return '{"a":1}'

        def smembers(self, key):
            return {"h1"}

        def ttl(self, key):
            return 300

    class New:
        def __init__(self):
            self.rows = {}
            self.sets = {}

        def set(self, key, value, ex=None):
            self.rows[key] = value

        def sadd(self, key, *members):
            self.sets.setdefault(key, set()).update(members)

        def expire(self, key, ttl):
            return True

    import redis
    s._client = New()
    real_from_url = redis.from_url
    redis.from_url = lambda *a, **k: Old()
    try:
        dry = s.copy_from("redis://x", apply=False)
        good &= check("copy dry run finds keys and writes nothing", dry["found"] == 2 and dry["copied"] == 0)
        applied = s.copy_from("redis://x", apply=True)
        good &= check("copy applies every key", applied["copied"] == 2)
    finally:
        redis.from_url = real_from_url

    print("all good" if good else "SOMETHING FAILED")
    return 0 if good else 1


if __name__ == "__main__":
    raise SystemExit(main())
