#!/usr/bin/env python3
"""Local picture-gallery regression: only real sent pictures, per account, encrypted."""
import json, os, sys, threading, urllib.error, urllib.request
os.environ.pop('REDIS_URL', None); os.environ.pop('WAJO_API_KEY', None)
import server
from store import Store

TINY = ('data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8'
        'z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==')


def main():
    real = '--redis' in sys.argv
    if real:
        from redislite import Redis
        redis = Redis(decode_responses=True)
    else:
        import fakeredis
        redis = fakeredis.FakeRedis(decode_responses=True)
    server.STORE._client = redis; server.STORE.backend = 'redis'
    server.NOTEBOOKS_ENABLED = True; server.SCHEDULES_ENABLED = True; server.IMAGES_ENABLED = True
    http = server.ProxyHTTPServer(('127.0.0.1', 0), server.Handler)
    threading.Thread(target=http.serve_forever, daemon=True).start()
    base = 'http://127.0.0.1:%d' % http.server_port

    def call(path, body=None, token=None):
        headers = {'Content-Type': 'application/json'}
        if token: headers['Authorization'] = 'Bearer ' + token
        req = urllib.request.Request(base + path, headers=headers, data=None if body is None else json.dumps(body).encode())
        try:
            with urllib.request.urlopen(req, timeout=8) as r: return r.status, json.load(r)
        except urllib.error.HTTPError as e:
            try: return e.code, json.load(e)
            except Exception: return e.code, {}

    out = []
    def check(name, ok): out.append((name, bool(ok)))
    try:
        a = call('/api/signup', {'email': 'img-a@example.test', 'password': 'local-fixture-only'})[1]
        b = call('/api/signup', {'email': 'img-b@example.test', 'password': 'local-fixture-only'})[1]
        ta, tb, aid = a['accessToken'], b['accessToken'], a['accountId']
        check('gallery is empty before any picture', call('/api/images/list', {}, ta)[1]['images'] == [])
        chat = call('/api/chat/new', {}, ta)[1]
        data = server.STORE.data(aid)
        server._turn_into(server._find_conversation(data, chat['id']), 'user', 'What is this?')
        ident = server._keep_image(aid, data, TINY, chat['id'])
        server.STORE.save_data(aid, data)
        check('a sent picture is kept with its chat', bool(ident))
        rows = call('/api/images/list', {}, ta)[1]['images']
        check('the gallery lists it with its chat', len(rows) == 1 and rows[0]['conversationId'] == chat['id'])
        got = call('/api/images/get', {'id': ident}, ta)
        check('the picture comes back as it was sent', got[0] == 200 and got[1]['dataUrl'] == TINY)
        check('another account sees no pictures', call('/api/images/list', {}, tb)[1]['images'] == [])
        check('another account cannot fetch the picture', call('/api/images/get', {'id': ident}, tb)[0] == 404)
        check('an unknown id is 404', call('/api/images/get', {'id': 'img_doesnotexist'}, ta)[0] == 404)
        second = Store(); second._client = redis
        raw = redis.get(second._image_key_name(aid, ident))
        check('the picture is not readable in storage', raw is not None and TINY.split(',')[1][:24] not in raw)
        check('no picture is invented for a chat without one', server._keep_image(aid, data, None, chat['id']) is None)
        call('/api/delete-account', {'password': 'local-fixture-only'}, ta)
        check('account deletion removes the stored picture', redis.get(second._image_key_name(aid, ident)) is None)
    finally:
        http.shutdown(); http.server_close()
        if real: redis.shutdown()
    for name, ok in out: print(('PASS ' if ok else 'FAIL ') + name)
    print('ALL IMAGE CHECKS PASSED' if all(o for _, o in out) else 'CHECK FAILURES')


if __name__ == '__main__':
    main()
