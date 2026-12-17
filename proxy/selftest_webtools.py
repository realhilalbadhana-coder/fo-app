#!/usr/bin/env python3
"""Real web reading for the owner's Task: proof of a live fetch, plus the wiring into /api/task/send."""
import json, os, sys, threading, urllib.error, urllib.request
os.environ.pop('REDIS_URL', None)
import server
import webtools

REAL = '--offline' not in sys.argv


def main():
    out = []
    def check(name, ok): out.append((name, bool(ok)))

    if REAL:
        page = webtools.fetch('https://example.com')
        check('a real page is fetched and read', page['status'] == 200 and 'documentation examples' in page['text'])
        check('the page keeps its title', page['title'] == 'Example Domain')
        try:
            webtools.fetch('http://127.0.0.1:9/secret'); check('a private address is refused', False)
        except webtools.WebError as error:
            check('a private address is refused', error.code == 'blocked_host')
        try:
            webtools.fetch('file:///etc/passwd'); check('a non-web scheme is refused', False)
        except webtools.WebError as error:
            check('a non-web scheme is refused', error.code == 'bad_url')
        check('a URL in the task is found', webtools.urls_in('open https://example.com and read it') == ['https://example.com'])
        context = webtools.context_for('read https://example.com for me')
        check('the task gets the page text as evidence', 'documentation examples' in context['text'] and context['fetched'])

    seen = {}
    def fake_fo(name, arguments, timeout=60):
        seen['name'] = name
        seen['message'] = arguments.get('message', '')
        return {'conversationId': 'fo_fixture', 'status': 'complete', 'response': 'read it'}
    server.fo_tool = fake_fo

    import fakeredis
    server.STORE._client = fakeredis.FakeRedis(decode_responses=True)
    server.STORE.backend = 'redis'
    account = server.STORE.create_account(None, 'owner-fixture', '', '')
    account_id = account['accountId']
    server.FO_OWNER_ACCOUNTS = (account_id,)
    token = server.STORE.tokens_for(account_id, 1)['accessToken']
    http = server.ProxyHTTPServer(('127.0.0.1', 0), server.Handler)
    threading.Thread(target=http.serve_forever, daemon=True).start()
    base = 'http://127.0.0.1:%d' % http.server_port
    try:
        body = json.dumps({'message': 'read https://example.com and tell me what it says'}).encode()
        req = urllib.request.Request(base + '/api/task/send', data=body,
                                     headers={'Content-Type': 'application/json', 'Authorization': 'Bearer ' + token})
        with urllib.request.urlopen(req, timeout=60) as response:
            payload = json.load(response)
        check('the owner task route answers', payload.get('reply') == 'read it')
        check('what Fo receives contains the real page text', 'documentation examples' in seen.get('message', ''))
        check('the reply reports which page was read', payload.get('webRead') == ['https://example.com'])
    finally:
        http.shutdown(); http.server_close()

    for name, ok in out: print(('PASS ' if ok else 'FAIL ') + name)
    print('ALL WEB CHECKS PASSED' if all(o for _, o in out) else 'CHECK FAILURES')


if __name__ == '__main__':
    main()
