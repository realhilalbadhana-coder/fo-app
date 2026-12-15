#!/usr/bin/env python3
"""Per-account Task runs on our own model keys.

There is no Wajo behind this path, so the run is a bounded reasoning loop that
plans, drafts and checks - it cannot send email, change a calendar or reach any
outside service, and the screen says so. Everything a run produces lives in the
account's own encrypted record: its conversations, its turns, its progress.

Limits are constants here, in one place: runs per account per day, steps per
run, and a deadline per run. Spend is counted per account so it can be read
back, and logged without any message content.
"""

import json
import threading
import time
import uuid

import providers

STEP_CAP = 12
RUNS_PER_DAY = 30
DEADLINE_SECONDS = 90
MAX_MESSAGE_CHARS = 4000
MAX_TITLE_CHARS = 70

PHASES = (
    ("plan", "Plan the work in at most five short steps. No preamble, no commentary."),
    ("work", "Do the work now. Be concrete and specific to what was asked."),
    ("check", "Check the result against what was asked. Fix anything wrong or missing, "
              "then give the final answer alone, with no meta-commentary."),
)

SYSTEM = (
    "You are the Task helper inside this app. You work only from what this person tells "
    "you and from what they have told the app before. You cannot send email, change a "
    "calendar, place calls, make purchases or reach any outside service, and you must not "
    "claim or imply that you can. If the task needs something you cannot do, say so in one "
    "plain sentence and do the part you can do here. Answer in the language they wrote in."
)


class TaskError(Exception):
    def __init__(self, code, message):
        super().__init__(message)
        self.code = code
        self.message = message


def _now():
    return time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime())


def _today():
    return time.strftime("%Y-%m-%d", time.gmtime())


def _bucket(store, account_id):
    data = store.data(account_id)
    task = data.get("task")
    if not isinstance(task, dict):
        task = {}
    task.setdefault("conversations", {})
    task.setdefault("order", [])
    runs = task.get("runs")
    if not isinstance(runs, dict) or runs.get("day") != _today():
        runs = {"day": _today(), "count": 0}
    task["runs"] = runs
    data["task"] = task
    return data, task


def _save(store, account_id, data):
    store.save_data(account_id, data)


def list_conversations(store, account_id):
    _data, task = _bucket(store, account_id)
    rows = []
    for cid in task.get("order", []):
        row = task["conversations"].get(cid)
        if not row:
            continue
        rows.append({
            "id": row["id"],
            "title": row.get("title") or "Task",
            "channel": "task",
            "startedAt": row.get("startedAt") or "",
            "status": row.get("status") or "complete",
        })
    return rows


def transcript(store, account_id, conversation_id):
    _data, task = _bucket(store, account_id)
    row = task["conversations"].get(conversation_id)
    if not row:
        raise TaskError("not_found", "No such task in this account.")
    return {
        "id": row["id"],
        "status": row.get("status"),
        "progress": row.get("progress") or "",
        "reply": row.get("reply") or "",
        "error": row.get("error") or "",
        "turns": row.get("turns") or [],
    }


def reply(store, account_id, conversation_id):
    return transcript(store, account_id, conversation_id)


def start(store, account_id, message, conversation_id=None):
    text = (message or "").strip()
    if not text:
        raise TaskError("empty_message", "Type what you want done.")
    if len(text) > MAX_MESSAGE_CHARS:
        raise TaskError("too_long", "That is too long for one task. Shorten it.")

    data, task = _bucket(store, account_id)
    runs = task["runs"]
    if int(runs.get("count") or 0) >= RUNS_PER_DAY:
        raise TaskError(
            "task_limit",
            "You have used today's %d task runs. They start again tomorrow." % RUNS_PER_DAY,
        )

    cid = (conversation_id or "").strip() or ("task_" + uuid.uuid4().hex[:16])
    row = task["conversations"].get(cid)
    if row is None:
        row = {
            "id": cid,
            "title": text[:MAX_TITLE_CHARS],
            "channel": "task",
            "startedAt": _now(),
            "status": "working",
            "progress": "Planning",
            "reply": "",
            "error": "",
            "turns": [],
            "spend": {"calls": 0, "chars": 0},
        }
        task["conversations"][cid] = row
        task.setdefault("order", []).insert(0, cid)
    elif row.get("status") == "working":
        raise TaskError("already_running", "That task is still running.")

    row["status"] = "working"
    row["progress"] = "Planning"
    row["reply"] = ""
    row["error"] = ""
    row.pop("stopRequested", None)
    row["turns"].append({"role": "user", "text": text, "at": _now()})
    runs["count"] = int(runs.get("count") or 0) + 1
    _save(store, account_id, data)

    thread = threading.Thread(target=_run, args=(store, account_id, cid), daemon=True)
    thread.start()
    return {"conversationId": cid, "status": "working", "progress": "Planning"}


def rename(store, account_id, conversation_id, title):
    """Give one of this account's task threads a name."""
    cid = (conversation_id or "").strip()
    name = " ".join((title or "").split())[:MAX_TITLE_CHARS]
    if not cid:
        raise TaskError("bad_request", "conversationId is required.")
    if not name:
        raise TaskError("empty_title", "Give the task a name.")
    data, task = _bucket(store, account_id)
    row = task["conversations"].get(cid)
    if row is None:
        raise TaskError("not_found", "That task is not on this account.")
    row["title"] = name
    _save(store, account_id, data)
    return {"id": cid, "title": name}


def delete(store, account_id, conversation_id):
    """Remove one of this account's task threads and its transcript."""
    cid = (conversation_id or "").strip()
    if not cid:
        raise TaskError("bad_request", "conversationId is required.")
    data, task = _bucket(store, account_id)
    if cid not in task["conversations"]:
        raise TaskError("not_found", "That task is not on this account.")
    task["conversations"].pop(cid, None)
    order = task.get("order") or []
    task["order"] = [x for x in order if x != cid]
    _save(store, account_id, data)
    return {"deleted": True, "id": cid}


def stop(store, account_id, conversation_id):
    """Ask a running task to end at its next step boundary.

    The flag is stored, not held in memory, so it survives the request ending and the
    loop sees it on its next read. A task that already finished is left alone.
    """
    cid = (conversation_id or "").strip()
    if not cid:
        raise TaskError("bad_request", "conversationId is required.")
    data, task = _bucket(store, account_id)
    row = task["conversations"].get(cid)
    if row is None:
        raise TaskError("not_found", "That task is not on this account.")
    if row.get("status") != "working":
        return {"conversationId": cid, "status": row.get("status") or "complete", "stopping": False}
    row["stopRequested"] = True
    _save(store, account_id, data)
    return {"conversationId": cid, "status": "working", "stopping": True}


def _stop_requested(store, account_id, conversation_id):
    try:
        _data, task = _bucket(store, account_id)
        row = task["conversations"].get(conversation_id) or {}
        return bool(row.get("stopRequested"))
    except Exception:
        return False


def _run(store, account_id, conversation_id):
    """The bounded loop. Reads and writes only this account's own record."""
    deadline = time.monotonic() + DEADLINE_SECONDS
    try:
        data, task = _bucket(store, account_id)
        row = task["conversations"].get(conversation_id)
        if row is None:
            return
        ask = ""
        for turn in reversed(row["turns"]):
            if turn.get("role") == "user":
                ask = turn.get("text") or ""
                break

        messages = [{"role": "system", "content": SYSTEM}, {"role": "user", "content": ask}]
        final = ""
        stopped = False
        for index, (name, instruction) in enumerate(PHASES):
            if index >= STEP_CAP:
                break
            if _stop_requested(store, account_id, conversation_id):
                stopped = True
                break
            remaining = deadline - time.monotonic()
            if remaining <= 2:
                break
            row["progress"] = {"plan": "Planning", "work": "Working", "check": "Checking"}.get(name, "Working")
            _save(store, account_id, data)

            step_messages = messages + [{"role": "user", "content": instruction}]
            text, _model, _key = providers.chat(
                step_messages,
                model_key="auto",
                max_tokens=700,
                temperature=0.3,
                timeout=max(3.0, min(30.0, remaining)),
            )
            text = (text or "").strip()
            if not text:
                raise TaskError("empty_answer", "The task came back empty. Try again.")
            spend = row.setdefault("spend", {"calls": 0, "chars": 0})
            spend["calls"] = int(spend.get("calls") or 0) + 1
            spend["chars"] = int(spend.get("chars") or 0) + len(text)
            if name == "work":
                final = text
            if name == "check":
                final = text
            messages = messages + [{"role": "assistant", "content": text}]

        if stopped:
            data, task = _bucket(store, account_id)
            row = task["conversations"].get(conversation_id)
            row["status"] = "stopped"
            row["progress"] = "Stopped"
            row["reply"] = final
            row.pop("stopRequested", None)
            if final:
                row["turns"].append({"role": "assistant", "text": final, "at": _now(), "stopped": True})
            _save(store, account_id, data)
            print("[task] account=%s conversation=%s status=stopped kept=%d"
                  % (account_id, conversation_id, len(final or "")), flush=True)
            return

        if not final:
            raise TaskError("empty_answer", "The task did not finish in time. Try again.")

        data, task = _bucket(store, account_id)
        row = task["conversations"].get(conversation_id)
        row["status"] = "complete"
        row["progress"] = "Done"
        row["reply"] = final
        row["turns"].append({"role": "assistant", "text": final, "at": _now()})
        _save(store, account_id, data)
        print("[task] account=%s conversation=%s status=complete calls=%s chars=%s"
              % (account_id, conversation_id, row["spend"]["calls"], row["spend"]["chars"]), flush=True)
    except TaskError as error:
        _fail(store, account_id, conversation_id, error.message)
        print("[task] account=%s conversation=%s status=failed code=%s"
              % (account_id, conversation_id, error.code), flush=True)
    except providers.ProviderError:
        _fail(store, account_id, conversation_id,
              "The task could not run right now. Try again in a minute.")
        print("[task] account=%s conversation=%s status=failed code=provider"
              % (account_id, conversation_id), flush=True)
    except Exception as error:  # defensive: never leave a run stuck at working
        _fail(store, account_id, conversation_id,
              "The task stopped unexpectedly (%s)." % type(error).__name__)
        print("[task] account=%s conversation=%s status=failed code=unexpected"
              % (account_id, conversation_id), flush=True)


def _fail(store, account_id, conversation_id, message):
    try:
        data, task = _bucket(store, account_id)
        row = task["conversations"].get(conversation_id)
        if row is None:
            return
        row["status"] = "failed"
        row["progress"] = ""
        row["error"] = message
        _save(store, account_id, data)
    except Exception:
        pass


def spend(store, account_id):
    """What this account has used today: runs and model calls. No content."""
    _data, task = _bucket(store, account_id)
    runs = task.get("runs") or {}
    calls = 0
    chars = 0
    for row in task.get("conversations", {}).values():
        row_spend = row.get("spend") or {}
        calls += int(row_spend.get("calls") or 0)
        chars += int(row_spend.get("chars") or 0)
    return {"day": runs.get("day"), "runs": int(runs.get("count") or 0),
            "limit": RUNS_PER_DAY, "modelCalls": calls, "chars": chars}
