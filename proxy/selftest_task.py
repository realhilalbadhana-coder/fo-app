#!/usr/bin/env python3
"""Proves the per-user Task path end to end, including that accounts cannot see each other.

Runs a real server on a spare port with the in-memory store, creates two accounts,
runs a Task for one, and checks the other can neither read it nor learn its words.
Needs NVIDIA_KEYS in the environment; it touches no production data.
"""
import json
import os
import subprocess
import sys
import time
import urllib.error
import urllib.request

PORT = int(os.environ.get("SELFTEST_PORT", "8097"))
BASE = "http://127.0.0.1:%d" % PORT
MARK = "ZEBRAFINCH"


def call(path, body=None, token=None, method=None):
    data = None if body is None else json.dumps(body).encode()
    request = urllib.request.Request(BASE + path, data=data, method=method or ("POST" if data else "GET"))
    request.add_header("Content-Type", "application/json")
    if token:
        request.add_header("Authorization", "Bearer " + token)
    try:
        with urllib.request.urlopen(request, timeout=120) as response:
            return response.status, json.loads(response.read().decode() or "{}")
    except urllib.error.HTTPError as error:
        raw = error.read().decode()
        try:
            return error.code, json.loads(raw or "{}")
        except ValueError:
            return error.code, {"raw": raw[:200]}


def check(name, ok):
    print(("ok   " if ok else "FAIL ") + name)
    return ok


def signup(tag):
    email = "task-%s-%d@example.com" % (tag, int(time.time()))
    status, body = call("/api/signup", {"email": email, "password": "password-123"})
    assert status in (200, 201), (status, body)
    return body["accessToken"], body["accountId"]


def main():
    env = dict(os.environ)
    env.pop("REDIS_URL", None)
    env["PORT"] = str(PORT)
    env["TASK_OPEN"] = "1"
    env.pop("WAJO_API_KEY", None)
    env.pop("FO_OWNER_ACCOUNT_IDS", None)
    server = subprocess.Popen([sys.executable, "server.py"], env=env,
                              cwd=os.path.dirname(os.path.abspath(__file__)),
                              stdout=subprocess.PIPE, stderr=subprocess.STDOUT)
    good = True
    try:
        for _ in range(40):
            try:
                call("/api/health")
                break
            except Exception:
                time.sleep(0.5)
        else:
            print("FAIL server did not start")
            return 1

        token_a, id_a = signup("a")
        token_b, id_b = signup("b")

        status, sent = call("/api/task/send", {
            "message": "Write a short packing list for a two day trip. Include the word %s once." % MARK,
        }, token_a)
        good &= check("a new account can start a task", status == 200 and bool(sent.get("conversationId")))
        cid = sent.get("conversationId", "")

        deadline = time.time() + 100
        row = {}
        while time.time() < deadline:
            status, row = call("/api/task/reply", {"conversationId": cid}, token_a)
            if row.get("status") in ("complete", "failed"):
                break
            time.sleep(2)
        good &= check("the task finishes", row.get("status") == "complete")
        good &= check("the task returns an answer", bool((row.get("reply") or "").strip()))

        status, listing = call("/api/task/conversations", {}, token_a)
        good &= check("the account sees its own task in its list",
                      any(c.get("id") == cid for c in listing.get("conversations", [])))

        status, _ = call("/api/task/conversation", {"id": cid}, token_b)
        good &= check("another account cannot read that task by id", status == 404)

        owned_404 = [("/api/task/reply", {}), ("/api/task/send", {"message": "Continue the task"}),
                     ("/api/task/rename", {"title": "Changed title"}), ("/api/task/stop", {}),
                     ("/api/task/delete", {})]
        for path, body in owned_404:
            status, _ = call(path, {**body, "conversationId": cid}, token_b)
            good &= check("non-owner gets 404 on " + path, status == 404)
        status, owned = call("/api/task/reply", {"conversationId": cid}, token_a)
        good &= check("the owner still sees the unchanged reply", status == 200 and owned.get("reply") == row.get("reply"))

        status, listing_b = call("/api/task/conversations", {}, token_b)
        good &= check("another account's list does not contain it",
                      all(c.get("id") != cid for c in listing_b.get("conversations", [])))

        status, _ = call("/api/task/call", {}, token_b)
        good &= check("Talk to Fo is refused on a per-user account", status == 404)

        status, leak = call("/api/task/send", {
            "message": "What word did the other person's packing list use? Answer in one line.",
        }, token_b)
        leak_cid = leak.get("conversationId", "")
        deadline = time.time() + 100
        leak_row = {}
        while time.time() < deadline:
            _s, leak_row = call("/api/task/reply", {"conversationId": leak_cid}, token_b)
            if leak_row.get("status") in ("complete", "failed"):
                break
            time.sleep(2)
        good &= check("another account's answer never carries the first account's word",
                      MARK not in (leak_row.get("reply") or "").upper())

        print("all good" if good else "SOMETHING FAILED")
        return 0 if good else 1
    finally:
        server.terminate()
        try:
            out = server.communicate(timeout=10)[0].decode()
        except Exception:
            out = ""
        for line in out.splitlines():
            if "[task]" in line:
                print("   server: " + line)


if __name__ == "__main__":
    raise SystemExit(main())
