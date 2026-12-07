"""Step 2: fetch each mapped page's current revision (batched) and survey the drop sections."""
import json, os, sys, collections, re
sys.path.insert(0, os.path.dirname(__file__))
import wiki_fetch as W, wikitext as T
OUT = W.ROOT + '/harvest'
ident = json.load(open(OUT + '/step1-identities.json'))
pages = []
for r in ident:
    for c in (r['exact'] or r['candidates']):
        if c['page_name'] not in pages: pages.append(c['page_name'])
revs = W.revisions(pages)
json.dump({t: ({k: v for k, v in r.items() if k != 'content'} if r else None) for t, r in revs.items()},
          open(OUT + '/step2-revisions.json', 'w'), indent=1)
os.makedirs(OUT + '/pages', exist_ok=True)
tmpl = collections.Counter(); heads = collections.Counter(); nodrops = []
weight = collections.Counter()
for r in ident:
    for c in (r['exact'] or r['candidates'])[:1]:
        weight[c['page_name']] += r['placements']
for t, r in revs.items():
    if not r: nodrops.append(t); continue
    safe = re.sub(r'[\/:*?"<>|]', '_', t)
    open(OUT + '/pages/' + safe + '.wikitext', 'w', encoding='utf-8').write(r['content'])
    text = T.strip_comments(r['content'])
    secs = [s for s in T.sections(text) if s[0] == 2 and 'drop' in s[1].lower()]
    if not secs: nodrops.append(t); continue
    for lvl, title, s, e in secs:
        body = text[s:e]
        for lvl2, t2, s2, e2 in T.sections(body):
            heads[t2.strip().lower()] += weight[t]
        for _, _, raw in T.find_templates(body):
            name, params = T.parse_template(raw)
            tmpl[name] += weight[t]
print('pages', len(pages), 'fetched', sum(1 for r in revs.values() if r), 'without a drops section', len(nodrops))
print('TEMPLATES (weighted by placements):')
for k, v in tmpl.most_common(80): print('  %6d %s' % (v, k))
print('HEADINGS:')
for k, v in heads.most_common(120): print('  %6d %s' % (v, k))
print('NO DROPS:', nodrops[:80])
