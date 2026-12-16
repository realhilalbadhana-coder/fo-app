#!/usr/bin/env python3
"""Proves per-user chat history end to end: list, open, rename, delete, search.

Two real accounts on a real server. Everything must stay inside the signed-in account:
the other account's conversation id answers 404 on every operation, and a user id in
the body changes nothing. Needs NVIDIA_KEYS; touches no production data.
"""
import json
import os
import sys
import threading
import time
import urllib.error
import urllib.request

PORT = int(os.environ.get("SELFTEST_PORT", "8096"))
BASE = "http://127.0.0.1:%d" % PORT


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
    email = "hist-%s-%d@example.com" % (tag, int(time.time() * 1000))
    status, body = call("/api/signup", {"email": email, "password": "password-123"})
    assert status in (200, 201), (status, body)
    return body["accessToken"], body["accountId"]


def stream(token, message, conversation_id=None):
    body = {"message": message}
    if conversation_id:
        body["conversationId"] = conversation_id
    request = urllib.request.Request(BASE + "/api/chat/stream", data=json.dumps(body).encode(), method="POST")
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

        # 1. a first conversation, named from what was asked
        frames = stream(token_a, "Tell me one short sentence about the ZEBRAFINCH bird.")
        conv_a = [p for n, p in frames if n == "done"][0]["conversationId"]
        good &= check("a streamed turn creates a conversation with an id", conv_a.startswith("conv_"), conv_a)

        status, listed = call("/api/history", token=token_a)
        good &= check("the list shows it", status == 200 and len(listed.get("conversations", [])) == 1, listed)
        title = (listed.get("conversations") or [{}])[0].get("title", "")
        good &= check("the title comes from the question", title.lower().startswith("tell me one short sentence"), title)
        good &= check("the active conversation is the one just used", listed.get("activeId") == conv_a, listed.get("activeId"))

        # 2. open it: the turns are there, in order
        status, opened = call("/api/history?id=" + conv_a, token=token_a)
        roles = [t.get("role") for t in opened.get("turns", [])]
        good &= check("opening it returns the question and the answer", status == 200 and roles == ["user", "assistant"], roles)

        # 3. rename
        status, renamed = call("/api/chat/rename", {"id": conv_a, "title": "Bird notes"}, token=token_a)
        status2, listed2 = call("/api/history", token=token_a)
        good &= check("rename sticks", status == 200 and "Bird notes" in json.dumps(listed2), renamed)

        # 4. a second conversation, and the first one keeps its own turns
        status, fresh = call("/api/chat/new", {}, token=token_a)
        conv_a2 = fresh.get("id", "")
        stream(token_a, "Now one short sentence about the sea.", conversation_id=conv_a2)
        status, listed3 = call("/api/history", token=token_a)
        good &= check("two conversations, newest first",
                      len(listed3.get("conversations", [])) == 2 and listed3["conversations"][0]["id"] == conv_a2, listed3)
        status, first_again = call("/api/history?id=" + conv_a, token=token_a)
        good &= check("the first conversation still holds only its own turns",
                      "ZEBRAFINCH" in json.dumps(first_again).upper() and "sea" not in json.dumps(first_again).lower(),
                      first_again)

        # 4b. pinning: the pinned conversation sorts first even though it is the older one
        status, pinned = call("/api/chat/pin", {"id": conv_a, "pinned": True}, token=token_a)
        status2, listed_pin = call("/api/history", token=token_a)
        first = (listed_pin.get("conversations") or [{}])[0]
        good &= check("pinning answers with the new state", status == 200 and pinned.get("pinned") is True, pinned)
        good &= check("a pinned conversation sorts to the top", first.get("id") == conv_a and first.get("pinned") is True, listed_pin)
        status, opened_pin = call("/api/history?id=" + conv_a, token=token_a)
        good &= check("opening it reports the pin", opened_pin.get("pinned") is True, opened_pin.get("pinned"))
        status, pinned_b = call("/api/chat/pin", {"id": conv_a, "pinned": True}, token=token_b)
        good &= check("/api/chat/pin on another account's id answers 404", status == 404, (status, pinned_b))
        call("/api/chat/pin", {"id": conv_a, "pinned": False}, token=token_a)
        status2, listed_unpin = call("/api/history", token=token_a)
        good &= check("unpinning puts it back in time order",
                      (listed_unpin.get("conversations") or [{}])[0].get("id") == conv_a2, listed_unpin)

        # 5. search inside this account only
        status, found = call("/api/history?q=zebrafinch", token=token_a)
        good &= check("search finds it in its own account", len(found.get("results", [])) == 1, found)
        status, found_b = call("/api/history?q=zebrafinch", token=token_b)
        good &= check("search finds nothing for the other account", found_b.get("results") == [], found_b)

        # 6. the other account gets nothing, and cannot even confirm an id exists
        status, listed_b = call("/api/history", token=token_b)
        good &= check("its own list is empty", listed_b.get("conversations") == [], listed_b)
        for path, body in (
            ("/api/chat/conversation", {"id": conv_a}),
            ("/api/chat/rename", {"id": conv_a, "title": "stolen"}),
            ("/api/chat/delete", {"id": conv_a}),
            ("/api/chat/conversation", {"id": conv_a, "userId": id_a, "accountId": id_a}),
        ):
            status, payload = call(path, body, token=token_b)
            good &= check("%s on another account's id answers 404" % path, status == 404, (status, payload))
        status, opened_b = call("/api/history?id=" + conv_a, token=token_b)
        good &= check("GET open on another account's id answers 404", status == 404, status)
        status, still = call("/api/history?id=" + conv_a, token=token_a)
        good &= check("and the owner's conversation is untouched",
                      status == 200 and "ZEBRAFINCH" in json.dumps(still).upper(), status)

        # 7. no token, no history at all
        status, _ = call("/api/history")
        good &= check("no token answers 401", status == 401, status)

        # 8. delete, and the list reflects it
        status, deleted = call("/api/chat/delete", {"id": conv_a}, token=token_a)
        status2, listed4 = call("/api/history", token=token_a)
        ids = [c["id"] for c in listed4.get("conversations", [])]
        good &= check("delete removes it", status == 200 and conv_a not in ids and conv_a2 in ids, (deleted, ids))
        status, gone = call("/api/history?id=" + conv_a, token=token_a)
        good &= check("the deleted conversation answers 404", status == 404, status)

        # 9. a stopped turn keeps the question and no answer
        status, fresh2 = call("/api/chat/new", {}, token=token_a)
        conv_s = fresh2.get("id", "")
        body = json.dumps({"message": "Count from one to fifty, one number per line.", "conversationId": conv_s}).encode()
        request = urllib.request.Request(BASE + "/api/chat/stream", data=body, method="POST")
        request.add_header("Content-Type", "application/json")
        request.add_header("Authorization", "Bearer " + token_a)
        with urllib.request.urlopen(request, timeout=120) as response:
            seen = 0
            for line in response:
                if line.startswith(b"event: data"):
                    pass
                seen += 1
                if seen > 4:
                    response.close()
                    break
        time.sleep(1.0)
        status, stopped_conv = call("/api/history?id=" + conv_s, token=token_a)
        turns = stopped_conv.get("turns", [])
        good &= check("a stopped turn keeps the question",
                      len(turns) == 1 and turns[0].get("role") == "user", turns)
        good &= check("a stopped turn stores no answer",
                      all(t.get("role") != "assistant" for t in turns), turns)
        good &= check("a stopped turn is marked as stopped",
                      bool(turns) and turns[0].get("stopped") is True, turns)

        print("\nRESULT: " + ("all checks pass" if good else "FAILURES ABOVE"))
    finally:
        httpd.shutdown()


if __name__ == "__main__":
    main()
