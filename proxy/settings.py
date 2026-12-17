"""Everything the Settings screen reads or changes, on the account's own record."""
import json
import time

import providers
import tasks
import webtools

PATHS = frozenset('/api/settings/' + route for route in (
    'overview', 'prefs', 'memory', 'report', 'web-test', 'export', 'clear-history'))
DEFAULT_PREFS = {"notifications": True, "speakAnswers": False, "theme": "warm", "taskWeb": True}
MAX_REPORT = 2000
MAX_FACTS = 40


def _now():
    return time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime())


def prefs(data):
    stored = data.get("prefs") if isinstance(data.get("prefs"), dict) else {}
    merged = dict(DEFAULT_PREFS)
    for key, value in stored.items():
        if key in merged and isinstance(value, type(merged[key])):
            merged[key] = value
    return merged


def save_prefs(data, incoming):
    current = prefs(data)
    changed = {}
    for key, value in (incoming or {}).items():
        if key in DEFAULT_PREFS and isinstance(value, type(DEFAULT_PREFS[key])):
            current[key] = value
            changed[key] = value
    data["prefs"] = current
    return changed


def overview(store, account_id, record, data):
    convs = data.get("conversations") or []
    books = store.read_notebooks(account_id) if hasattr(store, "read_notebooks") else {}
    images = store.read_images(account_id) if hasattr(store, "read_images") else []
    schedules = store.read_schedules(account_id) if hasattr(store, "read_schedules") else {}
    spend = tasks.spend(store, account_id)
    return {
        "account": {
            "email": record.get("email") or "",
            "name": (data.get("profile") or {}).get("name") or "",
            "createdAt": record.get("createdAt") or "",
        },
        "usage": {
            "taskRuns": spend["runs"], "taskLimit": spend["limit"],
            "modelCalls": spend["modelCalls"], "chars": spend["chars"],
            "chats": len(convs), "notebooks": len(books), "images": len(images),
            "scheduled": len([r for r in schedules.values() if r.get("state") == "scheduled"]),
            "facts": len(data.get("facts") or []),
        },
        "prefs": prefs(data),
        "memory": (data.get("facts") or [])[-MAX_FACTS:],
        "about": {"app": "0.0.0.27", "server": "fo-chat-proxy"},
        "theme": prefs(data)["theme"],
    }


def memory_edit(store, account_id, body):
    """Facts the app learned, listed and removable by the person they belong to."""
    data = store.data(account_id)
    facts = [str(item) for item in (data.get("facts") or [])]
    remove = str(body.get("remove") or "").strip()
    add = str(body.get("add") or "").strip()
    if remove:
        facts = [item for item in facts if item != remove]
    if add and len(add) <= 300 and add not in facts:
        facts.append(add)
    data["facts"] = facts[-MAX_FACTS:]
    store.save_data(account_id, data)
    return {"facts": data["facts"]}


def clear_history(store, account_id):
    data = store.data(account_id)
    removed = len(data.get("conversations") or [])
    data["conversations"] = []
    data.pop("turns", None)
    data.pop("activeConversationId", None)
    store.save_data(account_id, data)
    return {"removed": removed}


def report(store, account_id, body):
    """A problem report is stored on the account; it never carries a password or a token."""
    text = " ".join(str(body.get("text") or "").split())
    if not text or len(text) > MAX_REPORT:
        raise ValueError("Write between 1 and %d characters." % MAX_REPORT)
    data = store.data(account_id)
    rows = data.setdefault("reports", [])
    rows.append({"text": text, "at": _now()})
    data["reports"] = rows[-20:]
    store.save_data(account_id, data)
    return {"saved": True, "at": rows[-1]["at"]}


def web_test():
    """A real read of a real page, so the Browser row proves itself instead of claiming."""
    page = webtools.fetch("https://example.com")
    return {"url": page["finalUrl"], "title": page["title"], "status": page["status"],
            "excerpt": page["text"][:200]}


def export(store, account_id, record, data):
    """Everything the account holds, as one file he can keep."""
    return {
        "exportedAt": _now(),
        "account": {"email": record.get("email") or ""},
        "chats": data.get("conversations") or [],
        "facts": data.get("facts") or [],
        "notebooks": list((store.read_notebooks(account_id) if hasattr(store, "read_notebooks") else {}).values()),
        "scheduled": list((store.read_schedules(account_id) if hasattr(store, "read_schedules") else {}).values()),
        "images": store.read_images(account_id) if hasattr(store, "read_images") else [],
        "prefs": prefs(data),
    }


def models():
    """The model names the app can really choose, straight from the provider list."""
    try:
        return providers.model_choices()
    except Exception:
        return []
