"""Per-user memory for the Fo proxy, and the guard that stops one person's
facts reaching another person's answer.

Storage is a Redis-compatible Render Key Value instance (REDIS_URL), so a
web-service restart or deploy does not lose it. If REDIS_URL is missing or the
server cannot be reached, everything falls back to process memory and
/api/health says so.

What is stored per user id, and nothing else:
  turns   the last few messages this user sent and got, so the app can show a
          profile line and so the guard has something to compare against
  name    a name the user stated about themselves ("my name is Arun")
  places  places the user stated about themselves ("I live in Pune")
  facts   the sentences those came from

Nothing is stored for a user who never stated a personal fact.
"""

import json
import os
import re
import time

try:
    import redis
except ImportError:  # pragma: no cover - redis is installed on the server
    redis = None

REDIS_URL = os.environ.get("REDIS_URL", "").strip()
PREFIX = os.environ.get("MEMORY_KEY_PREFIX", "foapp:v1")
TTL_SECONDS = 60 * 60 * 24 * 30
MAX_TURNS = 20

NAME_PATTERNS = (
    r"\bmy name is ([A-Z][\w'’-]*(?:\s+[A-Z][\w'’-]*){0,2})",
    r"\bcall me ([A-Z][\w'’-]*(?:\s+[A-Z][\w'’-]*){0,2})",
)
PLACE_PATTERNS = (
    r"\bi live in ([A-Z][\w'’-]*(?:\s+[A-Z][\w'’-]*){0,3})",
    r"\bi live at ([A-Z][\w'’-]*(?:\s+[A-Z][\w'’-]*){0,3})",
    r"\bi'?m from ([A-Z][\w'’-]*(?:\s+[A-Z][\w'’-]*){0,3})",
    r"\bi am from ([A-Z][\w'’-]*(?:\s+[A-Z][\w'’-]*){0,3})",
    r"\bi'?m in ([A-Z][\w'’-]*(?:\s+[A-Z][\w'’-]*){0,3})",
)
TRAILING_STOP = re.compile(
    r"\s+(and|but|so|because|who|which|please|thanks|thank)\b.*$", re.IGNORECASE
)


def _clean(value):
    value = TRAILING_STOP.sub("", value.strip())
    return value.strip(" .,;:!?\"'()").strip()


def extract_facts(message):
    """Names and places the user states about themselves in one message."""
    names, places = [], []
    for pattern in NAME_PATTERNS:
        for match in re.finditer(pattern, message):
            cleaned = _clean(match.group(1))
            if cleaned and cleaned not in names:
                names.append(cleaned)
    for pattern in PLACE_PATTERNS:
        for match in re.finditer(pattern, message):
            cleaned = _clean(match.group(1))
            if cleaned and cleaned not in places:
                places.append(cleaned)
    return names, places


def profile_line(record):
    """One short line describing what we know about this user, or ''."""
    bits = []
    if record.get("name"):
        bits.append("name: %s" % record["name"])
    if record.get("places"):
        bits.append("lives in: %s" % ", ".join(record["places"][:3]))
    if not bits:
        return ""
    return "What this person told us in this app earlier: " + "; ".join(bits) + "."


def _tokens(record):
    values = []
    if record.get("name"):
        values.append(record["name"])
    for place in record.get("places") or []:
        values.append(place)
    for fact in record.get("facts") or []:
        values.append(fact)
    return [v for v in values if isinstance(v, str) and len(v.strip()) >= 3]


def _appears(answer, token):
    pattern = r"(?<![\w])" + re.escape(token) + r"(?![\w])"
    return re.search(pattern, answer, re.IGNORECASE) is not None


def find_leak(answer, user_id, own_record, other_records, incoming_message, protected=()):
    """Return the token that leaked from someone else's memory, or None.

    Two sources count as someone else: the stated facts of every other app user,
    and the protected terms that identify the Wajo account owner (Fo's own
    account memory sits underneath and will recite those).

    A token is ignored when the asker used it themselves in this message (so
    asking about a city is not treated as a leak) or when it is part of what we
    know about the asker.
    """
    own = {token.lower() for token in _tokens(own_record)}
    message_lower = (incoming_message or "").lower()
    candidates = []
    for other_id, record in (other_records or {}).items():
        if other_id == user_id:
            continue
        candidates.extend(_tokens(record))
    candidates.extend(term for term in protected if isinstance(term, str))
    for token in candidates:
        lowered = token.lower()
        if len(lowered) < 3 or lowered in own or lowered in message_lower:
            continue
        if _appears(answer, token):
            return token
    return None


class Memory:
    """User records plus a small index of every user's stated facts."""

    def __init__(self):
        self._records = {}
        self._index = {}
        self._client = None
        if redis is not None and REDIS_URL:
            try:
                self._client = redis.from_url(
                    REDIS_URL,
                    decode_responses=True,
                    socket_timeout=3,
                    socket_connect_timeout=3,
                )
                self._client.ping()
            except Exception:
                self._client = None
        self.backend = "redis" if self._client is not None else "memory"

    def _record_key(self, user_id):
        return "%s:user:%s" % (PREFIX, user_id)

    def _index_key(self):
        return "%s:guard" % PREFIX

    def record(self, user_id):
        if self._client is not None:
            try:
                raw = self._client.get(self._record_key(user_id))
                return json.loads(raw) if raw else {}
            except Exception:
                pass
        return self._records.get(user_id) or {}

    def save(self, user_id, record):
        self._records[user_id] = record
        entry = _index_entry(record)
        if entry:
            self._index[user_id] = entry
        if self._client is not None:
            try:
                self._client.set(
                    self._record_key(user_id), json.dumps(record), ex=TTL_SECONDS
                )
                if entry:
                    self._client.hset(
                        self._index_key(), user_id, json.dumps(entry)
                    )
            except Exception:
                pass

    def other_records(self, user_id):
        """Every user's stated facts, keyed by user id."""
        records = {}
        if self._client is not None:
            try:
                flat = self._client.hgetall(self._index_key()) or {}
                for key, value in flat.items():
                    try:
                        records[key] = json.loads(value)
                    except ValueError:
                        continue
            except Exception:
                records = {}
        for key, value in self._index.items():
            records.setdefault(key, value)
        records.pop(user_id, None)
        return records


def _index_entry(record):
    entry = {}
    if record.get("name"):
        entry["name"] = record["name"]
    if record.get("places"):
        entry["places"] = record["places"]
    if record.get("facts"):
        entry["facts"] = record["facts"]
    return entry


def append_turn(record, role, text):
    turns = record.get("turns") or []
    turns.append({"role": role, "text": text[:2000], "at": _now()})
    record["turns"] = turns[-MAX_TURNS:]
    return record


def note_facts(record, message):
    names, places = extract_facts(message)
    if names:
        record["name"] = names[0]
    if places:
        existing = record.get("places") or []
        for place in places:
            if place not in existing:
                existing.append(place)
        record["places"] = existing[-5:]
    if names or places:
        facts = record.get("facts") or []
        sentence = " ".join(message.split())[:200]
        if sentence not in facts:
            facts.append(sentence)
        record["facts"] = facts[-5:]
    record["updatedAt"] = _now()
    return record


def _now():
    return time.strftime("%Y-%m-%dT%H:%M:%SZ", time.gmtime())


# ---------------------------------------------------------------- answer checks
PROFILE_ASSERTIONS = (
    r"\byou(?:'re| are) (?:a|an|the) [A-Z]",
    r"\byour (?:name|father|mother|brother|sister|wife|husband|son|daughter|birthday|school|college|channel|project|account|village|hometown|shop|business|company|team)\b",
    r"\byou (?:live|work|study|run|own) (?:in|at|for|on)\b",
    r"\bon file (?:for you|on you)\b",
    r"\bregistered to\b",
    r"\b(?:i have|i've got|i have got) (?:this )?on (?:file|record)\b",
    r"\bwhat you (?:asked|told) me (?:earlier|before|previously)\b",
    r"\bin (?:our|your) (?:earlier|previous|past) conversations?\b",
    r"\b[A-Z][a-z]+ (?:lives|lived|works|worked|studies|studied) in\b",
)
EMAIL_RE = re.compile(r"[\w.+-]+@[\w-]+\.[\w.-]+")
PHONE_RE = re.compile(r"(?<!\d)(?:\+?91[\s-]?)?\d{10}(?!\d)|\+\d{1,3}[\s-]\d{6,}")
URL_RE = re.compile(r"https?://[^\s)<>\]]+")
SECOND_PERSON_RE = re.compile(r"\b(?:you|your|yours|you're|you've)\b", re.IGNORECASE)
WORD_RE = re.compile(r"[A-Z][a-z]{2,}")
SAFE_EMAIL_DOMAINS = ("example.com", "wajo.ai", "example.org")


def _context_words(*texts):
    words = set()
    for text in texts:
        for word in re.findall(r"[\w'-]+", text or ""):
            words.add(word.lower())
    return words


def unknown_names(answer, *contexts):
    """Capitalised words in the middle of a sentence that the user never used."""
    known = _context_words(*contexts)
    found = []
    for match in WORD_RE.finditer(answer or ""):
        start = match.start()
        prefix = (answer or "")[:start].rstrip()
        if not prefix or prefix[-1] in ".!?:\n":
            continue  # sentence-initial capitals are noise
        if match.group(0).lower() in known:
            continue
        found.append(match.group(0))
    return found


def pattern_findings(answer, *contexts):
    """Codes for the answer patterns that indicate a personal leak."""
    codes = []
    text = answer or ""
    for pattern in PROFILE_ASSERTIONS:
        if re.search(pattern, text, re.IGNORECASE):
            codes.append("profile_assertion")
            break
    for email in EMAIL_RE.findall(text):
        domain = email.split("@", 1)[-1].lower()
        if not domain.endswith(SAFE_EMAIL_DOMAINS):
            codes.append("contact_detail")
            break
    if PHONE_RE.search(text):
        codes.append("contact_detail")
    if SECOND_PERSON_RE.search(text) and unknown_names(answer, *contexts):
        codes.append("off_context_names")
    return sorted(set(codes))


def link_findings(answer, protected):
    """URLs that point at the account owner's own accounts."""
    for url in URL_RE.findall(answer or ""):
        lowered = url.lower()
        for term in protected:
            key = term.lower().replace(" ", "")
            if key and key in lowered:
                return ["personal_link"]
        if "onrender.com" in lowered and "dax" in lowered:
            return ["personal_link"]
    return []
