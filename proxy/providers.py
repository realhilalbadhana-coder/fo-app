"""Model provider with key rotation.

One provider only: NVIDIA NIM (integrate.api.nvidia.com). Keys come from the
environment as a comma list (NVIDIA_KEYS); a key is never written to a log, a
response or an exception message. When a key fails with an auth, rate-limit or
server error, or times out, it goes into a short cooldown and the next key takes
the request. The caller sees one answer or one generic failure.
"""

import json
import logging
import os
import threading
import time
import urllib.error
import urllib.request

PROVIDER_NAME = "nvidia"
BASE_URL = os.environ.get("NVIDIA_BASE_URL", "https://integrate.api.nvidia.com/v1").rstrip("/")
COOLDOWN_SECONDS = int(os.environ.get("KEY_COOLDOWN_SECONDS", "60"))
TIMEOUT_SECONDS = float(os.environ.get("MODEL_TIMEOUT_SECONDS", "60"))
RETRY_STATUSES = {401, 403, 408, 429, 500, 502, 503, 504}

log = logging.getLogger("providers")


class ProviderError(Exception):
    """Raised when every key failed. The message is safe to show a user."""

    def __init__(self, message="Could not get an answer just now. Try again in a moment.", reason="unknown"):
        super().__init__(message)
        self.message = message
        self.reason = reason


# Model ids exactly as NVIDIA names them. "auto" is ours, not a model.
MODELS = {
    "auto": {"id": None, "label": "Auto"},
    "nemotron-3-ultra": {"id": "nvidia/nemotron-3-ultra-550b-a55b", "label": "Nemotron 3 Ultra"},
    "flash": {"id": "thinkingmachines/inkling-2-mini", "label": "Flash"},
}
DEFAULT_MODEL = "flash"
AUTO_FALLBACK = "flash"


def model_choices():
    """What the picker shows: Auto first, then the named models."""
    return [{"key": k, "label": v["label"]} for k, v in MODELS.items()]


def resolve_model(requested, message=""):
    """Turn a picker key into a model id. Auto decides per message."""
    key = (requested or "").strip().lower()
    if key not in MODELS:
        key = DEFAULT_MODEL
    if key == "auto":
        return MODELS[pick_auto(message)]["id"]
    return MODELS[key]["id"]


def pick_auto(message=""):
    """Cheap, deterministic routing. No extra call, no provider name shown.

    Short everyday questions go to Flash, which answers in about a second. Long
    messages, code and anything that reads like reasoning go to Nemotron 3 Ultra.
    """
    text = (message or "").strip()
    words = len(text.split())
    code_markers = ("```", "def ", "class ", "function", "SELECT ", "{", "};", "import ", "==")
    reasoning_markers = ("why ", "prove", "derive", "step by step", "compare", "analyse", "analyze", "plan ")
    lowered = text.lower()
    if any(marker in text for marker in code_markers) and words > 6:
        return "nemotron-3-ultra"
    if words > 90:
        return "nemotron-3-ultra"
    if any(marker in lowered for marker in reasoning_markers) and words > 18:
        return "nemotron-3-ultra"
    return AUTO_FALLBACK


class KeyRing:
    """Ordered rotation across keys with a per-key cooldown."""

    def __init__(self, keys):
        self._keys = [k.strip() for k in keys if k and k.strip()]
        self._cooling = [0.0] * len(self._keys)
        self._last_ok = [0.0] * len(self._keys)
        self._cursor = 0
        self._lock = threading.Lock()

    def __len__(self):
        return len(self._keys)

    def order(self, start_index=None):
        """Round-robin: start at the next key, then the rest, with cooling keys last.

        Spreading requests across the keys is what makes three keys worth having; a
        cooling key is still tried last so a full cooldown never refuses a message.
        """
        with self._lock:
            now = time.time()
            count = len(self._keys)
            start = self._cursor if start_index is None else start_index % count
            sequence = [(start + offset) % count for offset in range(count)]
            ready = [i for i in sequence if self._cooling[i] <= now]
            cooling = sorted(
                [i for i in sequence if self._cooling[i] > now],
                key=lambda i: self._cooling[i],
            )
            return ready + cooling

    def key(self, index):
        return self._keys[index]

    def cool(self, index, reason):
        with self._lock:
            self._cooling[index] = time.time() + COOLDOWN_SECONDS
        log.warning(
            "key_rotated provider=%s keyIndex=%d reason=%s cooldown=%ds",
            PROVIDER_NAME, index, reason, COOLDOWN_SECONDS,
        )

    def succeed(self, index):
        with self._lock:
            self._cooling[index] = 0.0
            self._last_ok[index] = time.time()
            self._cursor = (index + 1) % len(self._keys)

    def healthy_count(self, window_seconds=3600):
        """How many keys actually answered within the window."""
        with self._lock:
            cutoff = time.time() - window_seconds
            return sum(1 for stamp in self._last_ok if stamp >= cutoff)

    def ever_answered(self):
        """How many keys have answered since this process started."""
        with self._lock:
            return sum(1 for stamp in self._last_ok if stamp > 0)


def _keys_from_env():
    raw = os.environ.get("NVIDIA_KEYS", "")
    return [part for part in raw.split(",") if part.strip()]


RING = KeyRing(_keys_from_env())


def _post(path, payload, key, timeout):
    request = urllib.request.Request(
        BASE_URL + path,
        data=json.dumps(payload).encode("utf-8"),
        headers={
            "Authorization": "Bearer " + key,
            "Content-Type": "application/json",
            "Accept": "application/json",
        },
        method="POST",
    )
    with urllib.request.urlopen(request, timeout=timeout) as response:
        return response.status, json.loads(response.read().decode("utf-8"))


def stream_chat(messages, model_key=DEFAULT_MODEL, max_tokens=1024, temperature=0.4,
                timeout=None, start_index=None, model_id=None):
    """Yield the answer as the model writes it.

    Keys rotate only before the first piece arrives: once text has been handed to the
    caller it cannot be taken back, so a failure mid-stream is raised rather than retried.
    """
    if len(RING) == 0:
        raise ProviderError("Chat is not configured on this server yet.")
    if model_id is None:
        last = messages[-1].get("content") if messages else ""
        model_id = resolve_model(model_key, last if isinstance(last, str) else "")
    payload = {
        "model": model_id,
        "messages": messages,
        "max_tokens": max_tokens,
        "temperature": temperature,
        "stream": True,
    }
    last_reason = "unknown"
    for index in RING.order(start_index):
        request = urllib.request.Request(
            BASE_URL + "/chat/completions",
            data=json.dumps(payload).encode("utf-8"),
            headers={
                "Authorization": "Bearer " + RING.key(index),
                "Content-Type": "application/json",
                "Accept": "text/event-stream",
            },
            method="POST",
        )
        emitted = False
        try:
            with urllib.request.urlopen(request, timeout=timeout or TIMEOUT_SECONDS) as response:
                for raw in response:
                    line = raw.decode("utf-8", "ignore").strip()
                    if not line.startswith("data:"):
                        continue
                    data = line[5:].strip()
                    if not data or data == "[DONE]":
                        continue
                    try:
                        obj = json.loads(data)
                    except ValueError:
                        continue
                    choices = obj.get("choices") or []
                    if not choices:
                        continue
                    piece = (choices[0].get("delta") or {}).get("content")
                    if piece:
                        emitted = True
                        yield piece
            RING.succeed(index)
            return
        except urllib.error.HTTPError as error:
            last_reason = "http_%d" % error.code
            if emitted:
                raise ProviderError(reason=last_reason)
            if error.code in RETRY_STATUSES:
                RING.cool(index, last_reason)
                continue
            raise ProviderError(reason=last_reason)
        except (urllib.error.URLError, TimeoutError, OSError):
            last_reason = "timeout"
            if emitted:
                raise ProviderError(reason=last_reason)
            RING.cool(index, last_reason)
            continue
        except ValueError:
            last_reason = "bad_json"
            if emitted:
                raise ProviderError(reason=last_reason)
            RING.cool(index, last_reason)
            continue
    raise ProviderError(reason=last_reason)


def chat(messages, model_key=DEFAULT_MODEL, max_tokens=1024, temperature=0.4, timeout=None, start_index=None, model_id=None):
    """One completion with rotation. Returns (text, model_id, key_index).

    Never raises a provider-specific error to the caller: on total failure it
    raises ProviderError with a generic message.
    """
    if len(RING) == 0:
        raise ProviderError("Chat is not configured on this server yet.")
    if model_id is None:
        last = messages[-1].get("content") if messages else ""
        model_id = resolve_model(model_key, last if isinstance(last, str) else "")
    payload = {
        "model": model_id,
        "messages": messages,
        "max_tokens": max_tokens,
        "temperature": temperature,
    }
    last_reason = "unknown"
    for index in RING.order(start_index):
        try:
            status, body = _post("/chat/completions", payload, RING.key(index), timeout or TIMEOUT_SECONDS)
        except urllib.error.HTTPError as error:
            last_reason = "http_%d" % error.code
            if error.code in RETRY_STATUSES:
                RING.cool(index, last_reason)
                continue
            raise ProviderError(reason=last_reason)
        except (urllib.error.URLError, TimeoutError, OSError):
            last_reason = "timeout"
            RING.cool(index, last_reason)
            continue
        except ValueError:
            last_reason = "bad_json"
            RING.cool(index, last_reason)
            continue
        if status >= 400:
            last_reason = "http_%d" % status
            RING.cool(index, last_reason)
            continue
        text = _text_of(body)
        if not text:
            last_reason = "empty"
            RING.cool(index, last_reason)
            continue
        RING.succeed(index)
        return text, model_id, index
    log.warning("all_keys_failed provider=%s reason=%s keys=%d", PROVIDER_NAME, last_reason, len(RING))
    raise ProviderError(reason=last_reason)


# Vision: the ids that can actually read a picture. Tried in order, and the one
# that answers is remembered so the next image does not pay for the failures.
VISION_MODELS = tuple(
    m.strip() for m in os.environ.get("NVIDIA_VISION_MODELS", "").split(",") if m.strip()
) or (
    "nvidia/nemotron-3.5-super-vl-120b-a12b",
    "nvidia/nemotron-3-nano-omni-30b-a3b-reasoning",
)
_vision_choice = {"id": None}


def chat_vision(messages, max_tokens=1024, temperature=0.2, timeout=None):
    """One answer about an image. Returns (text, model_id, key_index)."""
    if len(RING) == 0:
        raise ProviderError("Chat is not configured on this server yet.")
    known = _vision_choice["id"]
    order = ([known] if known else []) + [m for m in VISION_MODELS if m != known]
    for candidate in order:
        try:
            text, used, index = chat(
                messages,
                model_id=candidate,
                max_tokens=max_tokens,
                temperature=temperature,
                timeout=timeout,
            )
        except ProviderError as error:
            log.warning("vision_model_failed model=%s reason=%s", candidate, getattr(error, "reason", "provider"))
            continue
        if text.strip():
            _vision_choice["id"] = used
            return text, used, index
    log.warning("all_vision_models_failed provider=%s tried=%d", PROVIDER_NAME, len(order))
    raise ProviderError("Could not read that picture just now. Try again in a moment.")


def list_models(match=("vl", "vision", "omni", "multimodal")):
    """Model ids this key can actually reach, filtered to ones that may read pictures."""
    if len(RING) == 0:
        return []
    request = urllib.request.Request(
        BASE_URL + "/models",
        headers={"Authorization": "Bearer " + RING.key(0), "Accept": "application/json"},
    )
    try:
        with urllib.request.urlopen(request, timeout=20) as response:
            body = json.loads(response.read().decode("utf-8"))
    except Exception as error:
        log.warning("list_models_failed reason=%s", type(error).__name__)
        return []
    ids = [str(item.get("id") or "") for item in (body.get("data") or []) if isinstance(item, dict)]
    return sorted(i for i in ids if any(m in i.lower() for m in match))


def _text_of(body):
    choices = body.get("choices") or []
    if not choices:
        return ""
    message = choices[0].get("message") or {}
    content = (message.get("content") or "").strip()
    if content:
        return content
    # Reasoning models can spend the whole budget before writing an answer.
    return (message.get("reasoning_content") or "").strip()


def health():
    """What /api/health may show: counts and flags, never a key."""
    return {
        "provider": PROVIDER_NAME,
        "keys": len(RING),
        # Keys that answered in the last hour. It is held in memory, so it reads 0
        # after every restart or deploy until traffic arrives; that is not an outage.
        "keysHealthy": RING.healthy_count(),
        "keysAnsweredSinceBoot": RING.ever_answered(),
        "keysHealthyNote": "keys that answered in the last hour; 0 right after a restart is expected",
        "models": [m["label"] for m in MODELS.values()],
    }
