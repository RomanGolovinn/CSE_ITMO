#!/usr/bin/env python3
import concurrent.futures
import http.cookiejar
import sys
import urllib.error
import urllib.parse
import urllib.request
import json

BASE = (sys.argv[1] if len(sys.argv) > 1 else 'http://127.0.0.1:18080/lab3').rstrip('/')


def client():
    jar = http.cookiejar.CookieJar()
    return urllib.request.build_opener(urllib.request.HTTPCookieProcessor(jar)), jar


def request(opener, path='/controller', method='GET', headers=None):
    req = urllib.request.Request(BASE + path, method=method, headers=headers or {})
    try:
        response = opener.open(req, timeout=15)
    except urllib.error.HTTPError as error:
        response = error
    return response.status, response.read().decode('utf-8'), response.headers


def main():
    a, jar = client()
    b, _ = client()
    status, body, headers = request(a)
    assert status == 200 and '2854' in body and 'История проверок пуста' in body
    assert 'HttpOnly' in headers['Set-Cookie']
    assert 'no-store' in headers['Cache-Control']
    assert request(a, '/')[0] == 200
    status, body, _ = request(a, '/controller?x=1&y=1&r=2')
    assert status == 200 and 'Попадание' in body and 'Сформировать новый запрос' in body
    status, body, _ = request(a, '/controller?x=-1&y=-1&r=2')
    assert status == 200 and 'Промах' in body
    assert request(a)[1].count('class="point-row"') == 2
    assert 'История проверок пуста' in request(b)[1]
    status, body, _ = request(a, '/controller?x=0&y=-4&y=0&y=4&r=5')
    assert status == 200 and body.count('class="point-row"') == 3
    assert request(a)[1].count('class="point-row"') == 5
    invalid = ['x=1', 'x=4&y=0&r=2', 'x=0&y=0.5&r=2', 'x=NaN&y=0&r=2',
               'x=0&y=0&r=1.5', 'x=0&x=1&y=0&r=1', 'x=0&y=0&y=bad&r=1',
               'x=0&y=0&r=1&r=2', 'source=graph&x=9&y=0&r=1',
               'x=%3Cscript%3E&y=0&r=1']
    for query in invalid:
        status, body, _ = request(a, '/controller?' + query)
        assert status == 400, (query, status)
        assert '<script>' not in body
    assert request(a)[1].count('class="point-row"') == 5, 'Invalid batch changed history'
    status, body, _ = request(a, '/controller?source=graph&x=0.25&y=-4.5&r=5')
    assert status == 200 and 'Попадание' in body
    assert 'data-radius="5"' in request(a)[1]
    for path in ['/area-check', '/index.jsp', '/WEB-INF/form.jsp', '/WEB-INF/result.jsp']:
        assert request(a, path)[0] == 404, path
    assert request(a, '/controller?x=0&y=0&r=1', 'POST')[0] == 405
    assert request(a, '/css/style.css')[0] == 200
    assert request(a, '/js/script.js')[0] == 200
    status, body, headers = request(
        a,
        '/controller?source=form&x=1&y=1&r=2',
        headers={'Accept': 'application/json'}
    )
    payload = json.loads(body)
    assert status == 200 and headers.get_content_type() == 'application/json'
    assert payload['results'][0]['hit'] is True and len(payload['history']) == 7
    assert 'Сформировать новый запрос' not in body
    cookie = '; '.join(f'{c.name}={c.value}' for c in jar)

    def parallel_check(index):
        req = urllib.request.Request(BASE + '/controller?x=0&y=0&r=1', headers={'Cookie': cookie})
        with urllib.request.urlopen(req, timeout=15) as response:
            return response.status

    with concurrent.futures.ThreadPoolExecutor(max_workers=8) as pool:
        assert all(code == 200 for code in pool.map(parallel_check, range(16)))
    assert request(a)[1].count('class="point-row"') == 23, 'Concurrent update lost a point'
    print('HTTP smoke tests passed: routing, JSP, validation, batches, session isolation, concurrency, assets.')


if __name__ == '__main__':
    main()