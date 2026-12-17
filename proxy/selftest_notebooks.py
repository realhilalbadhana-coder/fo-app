#!/usr/bin/env python3
"""Local Notebook regression, default Redis emulation or --redis for a disposable instance."""
import concurrent.futures
import json
import os
import threading
import sys
import urllib.error
import urllib.request

os.environ.pop('REDIS_URL', None)
os.environ.pop('WAJO_API_KEY', None)
import server
from store import Store


def main():
    real = "--redis" in sys.argv
    if real:
        from redislite import Redis  # Test-only; starts a disposable local socket.
        redis = Redis(decode_responses=True)
    else:
        import fakeredis
        redis = fakeredis.FakeRedis(decode_responses=True)
    print("Test store:", "disposable Redis" if real else "Redis emulation")
    server.STORE._client = redis
    server.STORE.backend = 'redis'
    server.NOTEBOOKS_ENABLED = True
    http = server.ProxyHTTPServer(('127.0.0.1', 0), server.Handler)
    threading.Thread(target=http.serve_forever, daemon=True).start()
    base = 'http://127.0.0.1:%d' % http.server_port

    def call(path, body=None, token=None, expect=200):
        headers = {'Content-Type': 'application/json'}
        if token:
            headers['Authorization'] = 'Bearer ' + token
        req = urllib.request.Request(base + path, headers=headers, data=None if body is None else json.dumps(body).encode())
        try:
            with urllib.request.urlopen(req, timeout=5) as response:
                status, data = response.status, json.load(response)
        except urllib.error.HTTPError as error:
            status, data = error.code, json.load(error)
        assert status == expect, (path, status, expect)
        return data

    def nb(action, token, body=None, expect=200):
        return call('/api/notebooks/'+action, {} if body is None else body, token, expect)

    def signup(tag):
        d = call('/api/signup', {'email': tag+'@example.test', 'password': 'local-fixture-only'}, expect=201)
        return d['accessToken'], d['accountId']

    def check(note, result):
        assert result, note
        print('PASS', note)

    try:
        a, aid = signup('a'); b, bid = signup('b')
        ca = call('/api/chat/new', {}, a)['id']; cb = call('/api/chat/new', {}, b)['id']
        check('authenticated account advertises notebooks', call('/api/me', token=a)['notebooks'])
        nb('list', None, expect=401)
        nb('create', a, {'name': ''}, 400)
        x = nb('create', a, {'name':'Private fixture', 'accountId':bid}, 201)['notebook']['id']
        y = nb('create', b, {'name':'Second fixture'}, 201)['notebook']['id']
        check('lists use session account, not body', [n['id'] for n in nb('list', a, {'accountId':bid})['notebooks']] == [x]
              and [n['id'] for n in nb('list', b, {'accountId':aid})['notebooks']] == [y])
        for left, other_book, other_chat, own_book in ((a,y,cb,x),(b,x,ca,y)):
            for action in ('open','rename','delete','add','remove'):
                nb(action,left,{'id':other_book,'name':'Wrong','chatId':other_chat},404)
            nb('add', left, {'id':own_book,'chatId':other_chat},404)
        check('foreign notebook CRUD and chat membership return 404 in both directions', True)
        nb('add', a, {'id':x,'chatId':ca})
        nb('add', a, {'id':x,'chatId':ca})
        check('open links the same saved chat once', [c['id'] for c in nb('open',a,{'id':x})['chats']]==[ca])
        nb('rename', a, {'id':x,'name':'Renamed fixture'})
        second_store = Store(); second_store._client = redis
        check('name persists in a new store sharing the same Redis', 'Renamed fixture' in [r['name'] for r in second_store.read_notebooks(aid).values()])
        raw=redis.get(server.STORE._notebook_key_name(aid)); check('notebook names and chat IDs are not plaintext in storage','Renamed fixture' not in raw and ca not in raw)
        nb('remove', a, {'id':x,'chatId':ca})
        check('remove unlinks only the chat', nb('open',a,{'id':x})['chats']==[] and call('/api/history?id='+ca,token=a)['id']==ca)
        nb('add', a, {'id':x,'chatId':ca}); nb('delete', a, {'id':x}); nb('open',a,{'id':x},404)
        check('deleting a notebook preserves its original chat', call('/api/history?id='+ca,token=a)['id']==ca)
        def create(i):
            return nb('create',a,{'name':'Concurrent fixture %d'%i},201)['notebook']['id']
        with concurrent.futures.ThreadPoolExecutor(4) as pool: ids=set(pool.map(create,range(8)))
        check('concurrent edits do not overwrite one another', ids=={n['id'] for n in nb('list',a)['notebooks']})
        call('/api/delete-account', {'password':'local-fixture-only'}, a)
        check('account deletion removes its encrypted notebook record', not redis.exists(server.STORE._notebook_key_name(aid)))
        nb('list', a, expect=401)
        check('deleting fixture A preserves fixture B', nb('open',b,{'id':y})['notebook']['id']==y)
    finally:
        http.shutdown(); http.server_close()
        if real:
            redis.shutdown()


if __name__ == '__main__':
    main()
