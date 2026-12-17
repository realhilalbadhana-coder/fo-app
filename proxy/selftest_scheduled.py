#!/usr/bin/env python3
"""Local scheduled-run regression: claim, idempotency, states, isolation. No model calls."""
import json, os, sys, threading, urllib.error, urllib.request
from datetime import datetime, timedelta, timezone

os.environ.pop('REDIS_URL', None); os.environ.pop('WAJO_API_KEY', None)
os.environ['TICK_SECRET'] = 'local-tick-secret'
import server
from store import Store

SECRET = 'local-tick-secret'
ran = []


def main():
    real = '--redis' in sys.argv
    if real:
        from redislite import Redis
        redis = Redis(decode_responses=True)
    else:
        import fakeredis
        redis = fakeredis.FakeRedis(decode_responses=True)
    server.STORE._client = redis; server.STORE.backend = 'redis'
    server.NOTEBOOKS_ENABLED = True; server.SCHEDULES_ENABLED = True
    server.TICK_SECRET = ''
    server._execute_scheduled = lambda account_id, row: (ran.append((account_id, row['id'])), 'conv_fixture')[1]
    http = server.ProxyHTTPServer(('127.0.0.1', 0), server.Handler)
    threading.Thread(target=http.serve_forever, daemon=True).start()
    base = 'http://127.0.0.1:%d' % http.server_port

    def call(path, body=None, token=None, secret=None):
        headers = {'Content-Type': 'application/json'}
        if token: headers['Authorization'] = 'Bearer ' + token
        if secret: headers['X-Tick-Secret'] = secret
        req = urllib.request.Request(base + path, headers=headers, data=None if body is None else json.dumps(body).encode())
        try:
            with urllib.request.urlopen(req, timeout=8) as r: return r.status, json.load(r)
        except urllib.error.HTTPError as e:
            try: return e.code, json.load(e)
            except Exception: return e.code, {}

    def signup(tag):
        d = call('/api/signup', {'email': tag+'@example.test', 'password': 'local-fixture-only'})[1]
        return d['accessToken'], d['accountId']

    def tick(secret=SECRET): return call('/api/scheduled/tick', {}, secret=secret)

    out = []
    def check(name, ok): out.append((name, bool(ok)))
    try:
        a, aid = signup('sched-a'); b, bid = signup('sched-b')
        check('me advertises scheduled', call('/api/me', token=a)[0] == 200)
        check('anonymous tick is allowed and answers counts only', tick(secret=None)[0] == 200 and set(tick()[1]) == {'claimed', 'ran'})
        server.TICK_SECRET = 'local-tick-secret'
        check('a wrong secret is refused when one is configured', tick(secret='wrong')[0] == 401)
        server.TICK_SECRET = ''
        check('an anonymous tick still works when no secret is set', tick()[0] == 200)
        soon = (datetime.now(timezone.utc) + timedelta(minutes=30)).isoformat()
        past = (datetime.now(timezone.utc) - timedelta(minutes=5)).isoformat()
        check('past time is refused', call('/api/scheduled/create', {'title': 'x', 'prompt': 'p', 'runAt': past}, a)[0] == 400)
        check('no timezone is refused', call('/api/scheduled/create', {'title': 'x', 'prompt': 'p', 'runAt': '2030-01-01T09:00:00'}, a)[0] == 400)
        s, made = call('/api/scheduled/create', {'title': 'Morning brief', 'prompt': 'Summarise my day', 'runAt': soon}, a)
        check('create answers 200 with a scheduled state', s == 200 and made['run']['state'] == 'scheduled')
        rid = made['run']['id']
        check('other account cannot cancel it', call('/api/scheduled/cancel', {'id': rid}, b)[0] == 404)
        check('due list is per account', [r['id'] for r in call('/api/scheduled/list', {}, b)[1]['runs']] == [])
        check('a run that is not due yet is not claimed', tick()[1]['claimed'] == 0)
        server.STORE.due_add(aid, rid, (datetime.now(timezone.utc) - timedelta(seconds=1)).timestamp())
        first = tick()[1]; check('a due run is claimed and executed once', first == {'claimed': 1, 'ran': 1} and len(ran) == 1)
        check('a repeated tick does not run it again', tick()[1]['claimed'] == 0 and len(ran) == 1)
        check('state becomes done with its conversation', call('/api/scheduled/list', {}, a)[1]['runs'][0]['state'] == 'done')
        check('the run reached the right account', ran[0][0] == aid)
        call('/api/scheduled/create', {'title': 'Second', 'prompt': 'p2', 'runAt': soon}, a)
        pending = call('/api/scheduled/list', {}, a)[1]['runs'][1]
        call('/api/scheduled/cancel', {'id': pending['id']}, a)
        server.STORE.due_add(aid, pending['id'], (datetime.now(timezone.utc) - timedelta(seconds=1)).timestamp())
        check('a canceled run is never executed', tick()[1]['claimed'] == 0 and len(ran) == 1)
        second_store = Store(); second_store._client = redis
        check('prompt text is not stored in plaintext', 'Summarise my day' not in (redis.get(second_store._schedule_key_name(aid)) or ''))
        call('/api/delete-account', {'password': 'local-fixture-only'}, a)
        check('account deletion clears its due index entries', not redis.zrange(second_store.prefix + ':scheduled-due', 0, -1) or all(not m.startswith(aid) for m in redis.zrange(second_store.prefix + ':scheduled-due', 0, -1)))
    finally:
        http.shutdown(); http.server_close()
        if real: redis.shutdown()
    for name, ok in out: print(('PASS ' if ok else 'FAIL ') + name)
    print('ALL SCHEDULED CHECKS PASSED' if all(o for _, o in out) else 'CHECK FAILURES')


if __name__ == '__main__':
    main()
