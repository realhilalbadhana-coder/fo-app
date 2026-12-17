"""Account-scoped scheduled runs: storage, atomic claim, state. Execution lives in server.py."""
from datetime import datetime, timedelta, timezone
import secrets

MAX_PENDING = 20
MAX_TITLE = 80
MAX_PROMPT = 2000
HORIZON = timedelta(days=366)
PATHS = frozenset('/api/scheduled/' + route for route in ('list', 'create', 'cancel'))
TICK_PATH = '/api/scheduled/tick'
DUE_KEY_SUFFIX = ':scheduled-due'


class ScheduleError(Exception):
    def __init__(self, status, code, message):
        super().__init__(message)
        self.status, self.code, self.message = status, code, message


def _now():
    return datetime.now(timezone.utc)


def _iso(moment):
    return moment.astimezone(timezone.utc).isoformat().replace('+00:00', 'Z')


def _parse(value):
    try:
        moment = datetime.fromisoformat(str(value).replace('Z', '+00:00'))
    except (TypeError, ValueError):
        raise ScheduleError(400, 'bad_time', 'Give a valid ISO-8601 time.') from None
    if moment.tzinfo is None:
        raise ScheduleError(400, 'bad_time', 'The time needs a timezone.')
    return moment.astimezone(timezone.utc)


def _clean(text, limit, label):
    value = ' '.join(str(text or '').split())
    if not value or len(value) > limit:
        raise ScheduleError(400, 'bad_text', '%s must be 1 to %d characters.' % (label, limit))
    return value


def due_key(store):
    return store.prefix + DUE_KEY_SUFFIX


def public(row):
    return {key: row.get(key) for key in
            ('id', 'title', 'prompt', 'runAt', 'state', 'attempts', 'createdAt', 'finishedAt', 'error')}


def list_rows(store, account_id):
    return [public(row) for row in sorted(store.read_schedules(account_id).values(),
                                          key=lambda r: r['runAt'])]


def create(store, account_id, body, now=None):
    now = now or _now()
    title = _clean(body.get('title'), MAX_TITLE, 'Title')
    prompt = str(body.get('prompt') or '').strip()
    if not prompt or len(prompt) > MAX_PROMPT:
        raise ScheduleError(400, 'bad_prompt', 'The prompt must be 1 to %d characters.' % MAX_PROMPT)
    run_at = _parse(body.get('runAt'))
    if run_at <= now - timedelta(seconds=30):
        raise ScheduleError(400, 'time_past', 'That time has already passed.')
    if run_at > now + HORIZON:
        raise ScheduleError(400, 'time_far', 'Pick a time within the next year.')
    ident = 'run_' + secrets.token_hex(12)

    def edit(rows):
        pending = [row for row in rows.values() if row['state'] in ('scheduled', 'running')]
        if len(pending) >= MAX_PENDING:
            raise ScheduleError(409, 'schedule_limit', 'You already have %d pending runs.' % MAX_PENDING)
        row = {'id': ident, 'title': title, 'prompt': prompt, 'runAt': _iso(run_at),
               'state': 'scheduled', 'attempts': 0, 'createdAt': _iso(now), 'finishedAt': None,
               'error': None, 'conversationId': None}
        rows[ident] = row
        return row

    row = store.update_schedules(account_id, edit)
    store.due_add(account_id, ident, run_at.timestamp())
    return row


def cancel(store, account_id, body):
    ident = str(body.get('id') or '')
    def edit(rows):
        row = rows.get(ident)
        if row is None:
            raise ScheduleError(404, 'not_found', 'No such scheduled run.')
        if row['state'] == 'running':
            raise ScheduleError(409, 'already_running', 'That run is already going.')
        if row['state'] == 'scheduled':
            row['state'] = 'canceled'
            row['finishedAt'] = _iso(_now())
        return row
    row = store.update_schedules(account_id, edit)
    store.due_drop(account_id, ident)
    return row


def claim_due(store, limit=5, now=None):
    """ZREM decides the winner, so a repeated or overlapping tick cannot run the same row twice."""
    now = now or _now()
    claimed = []
    for member in store.due_pop(now.timestamp(), limit):
        account_id, _, ident = member.partition(':')
        if not account_id or not ident:
            continue
        def edit(rows, ident=ident):
            row = rows.get(ident)
            if row is None or row['state'] != 'scheduled':
                return None
            row['state'] = 'running'
            row['attempts'] = int(row.get('attempts') or 0) + 1
            return row
        try:
            row = store.update_schedules(account_id, edit)
        except KeyError:
            row = None
        if row is not None:
            claimed.append((account_id, row))
    return claimed


def finish(store, account_id, ident, ok, error=None, conversation_id=None):
    def edit(rows):
        row = rows.get(ident)
        if row is None:
            return None
        row['state'] = 'done' if ok else 'failed'
        row['finishedAt'] = _iso(_now())
        row['error'] = None if ok else (error or 'The run did not finish.')[:300]
        if conversation_id:
            row['conversationId'] = conversation_id
        return row
    return store.update_schedules(account_id, edit)
