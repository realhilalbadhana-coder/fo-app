#!/usr/bin/env python3
"""Proves the streaming turn end to end: real chunks, honest stages, clean frames, isolation.

Runs a real server on a spare port with the in-memory store and calls the real model.
Needs NVIDIA_KEYS in the environment; it touches no production data.
"""
import json
import os
import subprocess
import sys
import time
import urllib.error
import urllib.request

PORT = int(os.environ.get("SELFTEST_PORT", "8098"))
BASE = "http://127.0.0.1:%d" % PORT


def call(path, body=None, token=None):
    data = None if body is None else json.dumps(body).encode()
    request = urllib.request.Request(BASE + path, data=data, method="POST" if data else "GET")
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


def turns_of(store, account_id):
    """The turns of that account's active conversation, wherever the model keeps them."""
    data = store.data(account_id)
    convs = data.get("conversations") or []
    active = data.get("activeConversationId")
    conv = next((c for c in convs if c.get("id") == active), convs[-1] if convs else {})
    return conv.get("turns") or []


def signup(tag):
    email = "stream-%s-%d@example.com" % (tag, int(time.time() * 1000))
    status, body = call("/api/signup", {"email": email, "password": "password-123"})
    assert status in (200, 201), (status, body)
    return body["accessToken"], body["accountId"]


def stream(token, message, stop_after=None):
    """Read the SSE frames. Returns (frames, raw_text, stopped_early)."""
    body = json.dumps({"message": message}).encode()
    request = urllib.request.Request(BASE + "/api/chat/stream", data=body, method="POST")
    request.add_header("Content-Type", "application/json")
    request.add_header("Authorization", "Bearer " + token)
    frames = []
    raw = []
    with urllib.request.urlopen(request, timeout=120) as response:
        assert response.headers.get("Content-Type", "").startswith("text/event-stream"), response.headers.get("Content-Type")
        event = None
        for line in response:
            text = line.decode("utf-8", "ignore").rstrip("\n")
            if text.startswith("event:"):
                event = text[6:].strip()
            elif text.startswith("data:"):
                payload = json.loads(text[5:].strip())
                frames.append((event, payload))
                raw.append(text[5:].strip())
                if stop_after is not None and len(frames) >= stop_after:
                    response.close()
                    return frames, "\n".join(raw), True
    return frames, "\n".join(raw), False


def main():
    import threading
    os.environ.pop("REDIS_URL", None)
    os.environ["PORT"] = str(PORT)
    os.environ.setdefault("CHAT_ENGINE", "nvidia")
    import server as srv
    httpd = srv.ThreadingHTTPServer(("127.0.0.1", PORT), srv.Handler)
    httpd.daemon_threads = True
    threading.Thread(target=httpd.serve_forever, daemon=True).start()
    server = httpd
    good = True
    try:
        for _ in range(60):
            try:
                urllib.request.urlopen(BASE + "/api/health", timeout=2).read()
                break
            except Exception:
                time.sleep(0.5)

        token_a, id_a = signup("a")
        token_b, id_b = signup("b")

        # 1. a real streamed turn
        frames, raw, _ = stream(token_a, "Give me three separate sentences about rivers, one after another, each ending with a full stop.")
        events = [name for name, _ in frames]
        good &= check("frames arrive", len(frames) >= 3, events)
        good &= check("first frame is the thinking stage", frames and frames[0] == ("stage", {"stage": "thinking"}), frames[:1])
        good &= check("writing stage comes before any text",
                      "stage" in events and "writing" in [p.get("stage") for n, p in frames if n == "stage"]
                      and events.index("chunk") > [i for i, (n, p) in enumerate(frames) if n == "stage" and p.get("stage") == "writing"][0],
                      events)
        chunks = [p["text"] for n, p in frames if n == "chunk"]
        good &= check("more than one chunk (it is really streamed)", len(chunks) >= 2, len(chunks))
        done = [p for n, p in frames if n == "done"]
        good &= check("one done frame", len(done) == 1, len(done))
        joined = "".join(chunks)
        good &= check("chunks add up to the stored answer", bool(done) and joined.strip() == done[0]["answer"].strip(),
                      (joined[:80], done[0]["answer"][:80] if done else None))
        good &= check("answer is real text", len(joined.strip()) > 15, joined[:80])
        good &= check("last frame is done", events[-1] == "done", events[-3:])
        good &= check("no error frame", "error" not in events, events)

        # 2. the streamed turn is stored against this account only
        turns_a = turns_of(srv.STORE, id_a)
        turns_b = turns_of(srv.STORE, id_b)
        stored = [t for t in turns_a if t.get("role") == "assistant"]
        good &= check("the answer is stored on its own account",
                      bool(stored) and stored[-1].get("text", "").strip() == done[0]["answer"].strip(), len(turns_a))
        good &= check("the question is stored too",
                      any(t.get("role") == "user" and "river" in t.get("text", "").lower() for t in turns_a), len(turns_a))
        good &= check("the other account holds none of it", turns_b == [], len(turns_b))

        # 4. stopping mid-stream: the connection closes, the server stays healthy
        frames2, raw2, stopped = stream(token_b, "Count slowly from one to fifty, one number per line.", stop_after=3)
        good &= check("client can stop mid-stream", stopped, len(frames2))
        time.sleep(1.0)
        status, health = call("/api/health")
        good &= check("server is healthy after a stopped stream", status == 200 and health.get("ok") is True, status)

        # 5. a bad session gets no stream at all
        try:
            stream("not-a-token", "hello")
            good &= check("bad token refused", False)
        except urllib.error.HTTPError as error:
            good &= check("bad token refused", error.code == 401, error.code)

        # 6. empty message refused before any stream opens
        try:
            stream(token_a, "   ")
            good &= check("empty message refused", False)
        except urllib.error.HTTPError as error:
            good &= check("empty message refused", error.code == 400, error.code)

        # 7. Another account's facts never enter the provider prompt. Independently,
        # a phone-shaped value supplied by a test provider is blocked on output.
        token_c, id_c = signup("c")
        planted = "2025550178"
        data_a = srv.STORE.data(id_a)
        data_a["facts"] = (data_a.get("facts") or []) + [planted]
        srv.STORE.save_data(id_a, data_a)

        real_stream = srv.providers.stream_chat

        provider_inputs = []

        def leaky(messages, *args, **kwargs):
            provider_inputs.extend(messages)
            yield "Here is a fact. "
            yield "The code " + planted + " belongs to another person. "
            yield "That is all."

        srv.providers.stream_chat = leaky
        try:
            frames_c, _, _ = stream(token_c, "Tell me something you know.")
        finally:
            srv.providers.stream_chat = real_stream
        good &= check("the account never sends another account's fact to the provider",
                      bool(provider_inputs) and planted not in json.dumps(provider_inputs))
        events_c = [n for n, _ in frames_c]
        shown_c = "".join(p["text"] for n, p in frames_c if n == "chunk")
        good &= check("the leaking sentence is never sent as a chunk", planted not in shown_c, shown_c[:120])
        good &= check("it is replaced with a refusal", "replace" in events_c, events_c)
        good &= check("the done frame says it was blocked",
                      bool([p for n, p in frames_c if n == "done"]) and [p for n, p in frames_c if n == "done"][0].get("blocked") is True,
                      [p for n, p in frames_c if n == "done"])
        stored_c = [t for t in turns_of(srv.STORE, id_c) if t.get("role") == "assistant"]
        good &= check("the refusal is what gets stored", bool(stored_c) and planted not in stored_c[-1].get("text", ""),
                      stored_c[-1].get("text", "")[:80] if stored_c else None)

        print("\nRESULT: " + ("all checks pass" if good else "FAILURES ABOVE"))
        return 0 if good else 1
    finally:
        server.shutdown()


if __name__ == "__main__":
    raise SystemExit(main())
