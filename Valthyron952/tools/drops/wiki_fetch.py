"""Cached, batched RS3 wiki access for the r6 drops harvest (Bucket API + revisions).

Every response is cached under temp/top50/wiki/r6-drops/ keyed by a hash of the request, so a rerun
reproduces the harvest offline. Requests are batched (<=50 titles or ids per call) and paced.
"""
import hashlib, json, os, time, urllib.parse, urllib.request

ROOT = 'C:/Users/developer/Desktop/950RevTest/temp/top50/wiki/r6-drops'
API = 'https://runescape.wiki/api.php'
UA = '950RevTest-top50-r6-drops/1.0 (local research; cached, batched)'
CACHE = os.path.join(ROOT, 'api-cache')
os.makedirs(CACHE, exist_ok=True)

def _get(params):
    key = hashlib.sha256(json.dumps(params, sort_keys=True).encode()).hexdigest()[:24]
    path = os.path.join(CACHE, key + '.json')
    if os.path.exists(path):
        with open(path, encoding='utf-8') as f:
            return json.load(f)['response']
    url = API + '?' + urllib.parse.urlencode(params)
    req = urllib.request.Request(url, headers={'User-Agent': UA})
    for attempt in range(4):
        try:
            with urllib.request.urlopen(req, timeout=60) as r:
                data = json.loads(r.read().decode('utf-8'))
            break
        except Exception as e:
            if attempt == 3: raise
            time.sleep(3 * (attempt + 1))
    with open(path, 'w', encoding='utf-8') as f:
        json.dump({'params': params, 'fetched': time.strftime('%Y-%m-%dT%H:%M:%SZ', time.gmtime()), 'response': data}, f)
    time.sleep(0.7)
    return data

def bucket(query):
    data = _get({'action': 'bucket', 'format': 'json', 'query': query})
    if 'bucket' not in data:
        raise RuntimeError('bucket error: %r' % (data,))
    return data['bucket']

def revisions(titles):
    """Return {requested title: {'title','revid','timestamp','content'} or None} following redirects."""
    out = {}
    for i in range(0, len(titles), 50):
        chunk = titles[i:i + 50]
        data = _get({'action': 'query', 'format': 'json', 'formatversion': '2', 'prop': 'revisions',
                     'rvprop': 'ids|timestamp|content', 'rvslots': 'main', 'redirects': '1',
                     'titles': '|'.join(chunk)})
        q = data['query']
        norm = {n['from']: n['to'] for n in q.get('normalized', [])}
        redir = {r['from']: r['to'] for r in q.get('redirects', [])}
        pages = {p['title']: p for p in q['pages']}
        for t in chunk:
            t2 = norm.get(t, t); t3 = redir.get(t2, t2)
            p = pages.get(t3)
            if p is None or p.get('missing') or 'revisions' not in p:
                out[t] = None; continue
            rev = p['revisions'][0]
            out[t] = {'title': p['title'], 'revid': rev['revid'], 'timestamp': rev['timestamp'],
                      'content': rev['slots']['main']['content']}
    return out

def expand(texts, title='Drops'):
    """Expand many wikitext snippets in one call each batch; returns list of expanded strings."""
    out = []
    SEP = '\n@@@R6DROPS-SEP@@@\n'
    for i in range(0, len(texts), 25):
        chunk = texts[i:i + 25]
        data = _get({'action': 'expandtemplates', 'format': 'json', 'prop': 'wikitext', 'title': title,
                     'text': SEP.join(chunk)})
        parts = data['expandtemplates']['wikitext'].split('@@@R6DROPS-SEP@@@')
        if len(parts) != len(chunk):
            raise RuntimeError('expand split mismatch')
        out.extend(parts)
    return out
