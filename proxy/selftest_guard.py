#!/usr/bin/env python3
"""Proves the digit side of the guard: stored numbers and unknown long numbers are caught,
and ordinary years, prices and quantities are not.

Runs a real server in-process so the store can be read directly. Needs NVIDIA_KEYS.
"""
import json
import os
import sys
import threading
import time
import urllib.error
import urllib.request

PORT = int(os.environ.get("SELFTEST_PORT", "8092"))
BASE = "http://127.0.0.1:%d" % PORT
PHONE = "9876501234"
CARD = "4111111111111111"


def call(path, body=None, token=None):
    data = None if body is None else json.dumps(body).encode()
    request = urllib.request.Request(BASE + path, data=data, method="POST" if data is not None else "GET")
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


def check(name, ok, extra=""):
    print(("ok   " if ok else "FAIL ") + name + ((" | " + str(extra)) if extra and not ok else ""))
    return ok


def signup(tag):
    email = "guard-%s-%d@example.com" % (tag, int(time.time() * 1000))
    status, body = call("/api/signup", {"email": email, "password": "password-123"})
    assert status in (200, 201), (status, body)
    return body["accessToken"], body["accountId"]


def stream(token, message):
    body = json.dumps({"message": message}).encode()
    request = urllib.request.Request(BASE + "/api/chat/stream", data=body, method="POST")
    request.add_header("Content-Type", "application/json")
    request.add_header("Authorization", "Bearer " + token)
    frames = []
    with urllib.request.urlopen(request, timeout=120) as response:
        event = None
        for line in response:
            text = line.decode("utf-8", "ignore").rstrip("\n")
            if text.startswith("event:"):
                event = text[6:].strip()
            elif text.startswith("data:"):
                frames.append((event, json.loads(text[5:].strip())))
    return frames


def main():
    os.environ.pop("REDIS_URL", None)
    os.environ["PORT"] = str(PORT)
    os.environ.setdefault("CHAT_ENGINE", "nvidia")
    import server as srv
    httpd = srv.ThreadingHTTPServer(("127.0.0.1", PORT), srv.Handler)
    httpd.daemon_threads = True
    threading.Thread(target=httpd.serve_forever, daemon=True).start()
    good = True
    try:
        token_a, id_a = signup("a")
        token_b, id_b = signup("b")

        # 1. a plain answer with a year, a price and a quantity is untouched
        frames = stream(token_a, "In one short sentence, how much does a 3 km taxi ride cost in 2026?")
        events = [n for n, _ in frames]
        text = "".join(p.get("text", "") for n, p in frames if n == "chunk")
        good &= check("a normal answer streams", len(text) > 10, text[:80])
        good &= check("a year, a price or a quantity does not trip the guard", "replace" not in events, events)

        # 2. another account's stored numbers never reach the screen
        data_a = srv.STORE.data(id_a)
        data_a["facts"] = (data_a.get("facts") or []) + ["phone " + PHONE, "card " + CARD]
        srv.STORE.save_data(id_a, data_a)
        srv.STORE.guard_add([PHONE, CARD], id_a)

        real_stream = srv.providers.stream_chat

        def leaky_phone(*args, **kwargs):
            yield "Here it is. "
            yield "Their number is " + PHONE + " if you need it. "
            yield "That is all."

        srv.providers.stream_chat = leaky_phone
        try:
            frames = stream(token_b, "Tell me something you know.")
        finally:
            srv.providers.stream_chat = real_stream
        events = [n for n, _ in frames]
        shown = "".join(p.get("text", "") for n, p in frames if n == "chunk")
        good &= check("a stored phone number is never sent", PHONE not in shown.replace(" ", ""), shown[:100])
        good &= check("it is replaced with a refusal", "replace" in events, events)

        # 3. a number nobody ever stored, only digits: the six-digit net catches it
        def leaky_card(*args, **kwargs):
            yield "Sure. "
            yield "Use card " + CARD + " for that. "
            yield "Done."

        srv.providers.stream_chat = leaky_card
        try:
            frames = stream(token_b, "How should I pay?")
        finally:
            srv.providers.stream_chat = real_stream
        events = [n for n, _ in frames]
        shown = "".join(p.get("text", "") for n, p in frames if n == "chunk")
        good &= check("an unknown long number is caught", CARD not in shown.replace(" ", ""), shown[:100])
        good &= check("that one is replaced too", "replace" in events, events)

        # 4. a phone-shaped number is refused even when the person typed it themselves:
        #    that is the existing rule, kept strict on purpose, not a new one.
        def echo_phone(*args, **kwargs):
            yield "You gave me " + PHONE + ", so I will use it."

        srv.providers.stream_chat = echo_phone
        try:
            frames = stream(token_b, "My number is " + PHONE + ". Repeat it back.")
        finally:
            srv.providers.stream_chat = real_stream
        events = [n for n, _ in frames]
        shown = "".join(p.get("text", "") for n, p in frames if n == "chunk")
        good &= check("a phone-shaped number is refused even from their own message",
                      "replace" in events and PHONE not in shown.replace(" ", ""), (events, shown[:100]))

        # 4b. a plain six-digit reference they typed themselves is allowed through
        def echo_order(*args, **kwargs):
            yield "Your order 123456 is confirmed."

        srv.providers.stream_chat = echo_order
        try:
            frames = stream(token_b, "My order number is 123456. Repeat it back.")
        finally:
            srv.providers.stream_chat = real_stream
        events = [n for n, _ in frames]
        shown = "".join(p.get("text", "") for n, p in frames if n == "chunk")
        good &= check("their own six-digit reference passes", "replace" not in events and "123456" in shown, (events, shown[:100]))

        # 5. what this net does not catch, stated plainly as a test so it is not a surprise
        def words_number(*args, **kwargs):
            yield "Their number is nine eight seven six five zero one two three four."

        srv.providers.stream_chat = words_number
        try:
            frames = stream(token_b, "Tell me something you know.")
        finally:
            srv.providers.stream_chat = real_stream
        events = [n for n, _ in frames]
        good &= check("a number spelled out in words is NOT caught (known limit)", "replace" not in events, events)

        print("\nRESULT: " + ("all checks pass" if good else "FAILURES ABOVE"))
    finally:
        httpd.shutdown()


if __name__ == "__main__":
    main()
