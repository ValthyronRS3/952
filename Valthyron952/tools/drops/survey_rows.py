import json, os, sys, collections, re
sys.path.insert(0, os.path.dirname(__file__))
import wiki_fetch as W, wikitext as T
OUT = W.ROOT + '/harvest'
ident = json.load(open(OUT + '/step1-identities.json'))
weight = collections.Counter()
for r in ident:
    for c in (r['exact'] or r['candidates'])[:1]: weight[c['page_name']] += r['placements']
notes = collections.Counter(); rar = collections.Counter(); qty = collections.Counter(); params = collections.Counter()
for page, w in weight.items():
    p = OUT + '/pages/' + re.sub(r'[\/:*?"<>|]', '_', page) + '.wikitext'
    if not os.path.exists(p): continue
    text = T.strip_comments(open(p, encoding='utf-8').read())
    for lvl, title, s, e in T.sections(text):
        if lvl != 2 or 'drop' not in title.lower(): continue
        for _, _, raw in T.find_templates(text[s:e]):
            name, pr = T.parse_template(raw)
            if name != 'DropsLine': continue
            for k in pr: params[k] += w
            for k in ('raritynotes', 'namenotes', 'quantitynotes'):
                if pr.get(k): notes[re.sub(r'\s+', ' ', pr[k])[:160]] += w
            r = pr.get('rarity', '')
            rar[re.sub(r'\d', '9', r) if '/' in r and '{' not in r else r[:40]] += w
            q = pr.get('quantity', '')
            qty[re.sub(r'\d+', '9', q)[:40]] += w
print('PARAMS', params.most_common(40))
print('RARITY SHAPES'); [print('  %6d %s' % (v, k)) for k, v in rar.most_common(40)]
print('QTY SHAPES'); [print('  %6d %s' % (v, k)) for k, v in qty.most_common(40)]
print('NOTES'); [print('  %6d %s' % (v, k)) for k, v in notes.most_common(120)]
