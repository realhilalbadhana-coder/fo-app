#!/usr/bin/env python3
"""Settings endpoints: every row's action really changes or reads the account."""
import json, os, sys, threading, urllib.error, urllib.request
os.environ.pop('REDIS_URL', None); os.environ.pop('WAJO_API_KEY', None)
import server

def main():
    if '--redis' in sys.argv:
        from redislite import Redis
        redis = Redis(decode_responses=True)
    else:
        import fakeredis
        redis = fakeredis.FakeRedis(decode_responses=True)
    server.STORE._client = redis; server.STORE.backend = 'redis'
    server.NOTEBOOKS_ENABLED = True
    http = server.ProxyHTTPServer(('127.0.0.1', 0), server.Handler)
    threading.Thread(target=http.serve_forever, daemon=True).start()
    base = 'http://127.0.0.1:%d' % http.server_port

    def call(path, body=None, token=None):
        headers = {'Content-Type': 'application/json'}
        if token: headers['Authorization'] = 'Bearer ' + token
        req = urllib.request.Request(base + path, headers=headers,
                                     data=None if body is None else json.dumps(body).encode())
        try:
            with urllib.request.urlopen(req, timeout=30) as r: return r.status, json.load(r)
        except urllib.error.HTTPError as e:
            try: return e.code, json.load(e)
            except Exception: return e.code, {}

    out = []
    def check(name, ok): out.append((name, bool(ok)))
    try:
        a = call('/api/signup', {'email': 'set-a@example.test', 'password': 'local-fixture-only'})[1]
        b = call('/api/signup', {'email': 'set-b@example.test', 'password': 'local-fixture-only'})[1]
        ta, tb = a['accessToken'], b['accessToken']
        check('settings needs a session', call('/api/settings/overview', {}, None)[0] == 401)
        s, ov = call('/api/settings/overview', {}, ta)
        check('overview answers with the account and real counts', s == 200 and ov['usage']['chats'] == 0 and ov['account']['email'].startswith('set-a'))
        check('overview lists the model names the app can choose', isinstance(ov.get('models'), list) and len(ov['models']) >= 1)
        chat = call('/api/chat/new', {}, ta)[1]
        ov2 = call('/api/settings/overview', {}, ta)[1]
        check('usage counts a real conversation', ov2['usage']['chats'] == 1)
        s, prefs = call('/api/settings/prefs', {'theme': 'dim', 'speakAnswers': True, 'nonsense': 'x'}, ta)
        check('a preference change is saved and unknown keys are dropped', prefs['prefs']['theme'] == 'dim' and 'nonsense' not in prefs['prefs'])
        check('the change is still there when the screen reopens', call('/api/settings/overview', {}, ta)[1]['prefs']['theme'] == 'dim')
        call('/api/settings/memory', {'add': 'Studies in Srinagar'}, ta)
        check('memory shows the fact back', 'Studies in Srinagar' in call('/api/settings/overview', {}, ta)[1]['memory'])
        call('/api/settings/memory', {'remove': 'Studies in Srinagar'}, ta)
        check('memory removes only that fact', 'Studies in Srinagar' not in call('/api/settings/overview', {}, ta)[1]['memory'])
        check('another account sees none of it', call('/api/settings/overview', {}, tb)[1]['memory'] == [])
        check('a report is stored', call('/api/settings/report', {'text': 'The drawer closes on its own'}, ta)[1]['saved'])
        check('an empty report is refused', call('/api/settings/report', {'text': '  '}, ta)[0] == 400)
        s, web = call('/api/settings/web-test', {}, ta)
        check('the web test really reads a page', s == 200 and web['title'] == 'Example Domain' and web['status'] == 200)
        exported = call('/api/settings/export', {}, ta)[1]
        check('the export carries this account data', exported['account']['email'].startswith('set-a') and len(exported['chats']) == 1)
        check('clearing history removes the chats', call('/api/settings/clear-history', {}, ta)[1]['removed'] == 1
              and call('/api/settings/overview', {}, ta)[1]['usage']['chats'] == 0)
    finally:
        http.shutdown(); http.server_close()
        if '--redis' in sys.argv: redis.shutdown()
    for name, ok in out: print(('PASS ' if ok else 'FAIL ') + name)
    print('ALL SETTINGS CHECKS PASSED' if all(o for _, o in out) else 'CHECK FAILURES')

if __name__ == '__main__':
    main()
