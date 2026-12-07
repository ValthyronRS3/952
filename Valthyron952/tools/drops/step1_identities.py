"""Step 1: placed attackable identities (by placement count) -> wiki infobox_monster rows."""
import json, os, sys, collections
sys.path.insert(0, os.path.dirname(__file__))
import wiki_fetch as W
WT = 'C:/Users/developer/Desktop/950RevTest/temp/top50/wt/r6-drops/'
OUT = W.ROOT + '/harvest'
os.makedirs(OUT, exist_ok=True)

names = {}
for line in open('C:/Users/developer/Desktop/950RevTest/dumps/npcs.txt', encoding='utf-8', errors='replace'):
    if line.startswith('#'): continue
    f = line.rstrip('\n').split('\t')
    if len(f) >= 2 and f[0].isdigit(): names[int(f[0])] = f[1]

placed = []
for line in open(WT + 'reports/r5-npcanim2-placed-census-after.tsv', encoding='latin-1'):
    if line.startswith('#') or line.startswith('placements'): continue
    f = line.rstrip('\n').split('\t')
    placed.append({'placements': int(f[0]), 'npc': int(f[1]), 'name': f[2], 'refusal': f[11] if len(f) > 11 else ''})
ids = [p['npc'] for p in placed]
rows_by_id = collections.defaultdict(list)
for i in range(0, len(ids), 40):
    chunk = ids[i:i + 40]
    ors = ','.join("{'id',%d}" % x for x in chunk)
    q = ("bucket('infobox_monster').select('page_name','page_name_sub','id','name','version_anchor','combat_level',"
         "'is_members_only','options').where(bucket.Or(%s)).limit(500).run()" % ors)
    for r in W.bucket(q):
        for x in r.get('id', []) or []:
            if x in chunk: rows_by_id[x].append(r)
result = []
for p in placed:
    cands = rows_by_id.get(p['npc'], [])
    cache_name = names.get(p['npc'], p['name'])
    exact = [c for c in cands if (c.get('name') or '').lower() == cache_name.lower()]
    result.append(dict(p, cacheName=cache_name, candidates=cands, exact=exact))
json.dump(result, open(OUT + '/step1-identities.json', 'w'), indent=1)
c = collections.Counter('none' if not r['candidates'] else ('one' if len(r['candidates']) == 1 else 'many') for r in result)
print('ids', len(result), dict(c))
print('placements with any wiki row', sum(r['placements'] for r in result if r['candidates']), 'of', sum(r['placements'] for r in result))
pages = collections.Counter(r['candidates'][0]['page_name'] for r in result if r['candidates'])
print('distinct pages (first candidate)', len(pages))
for r in result[:40]:
    print(r['placements'], r['npc'], r['cacheName'], '->', [(c['page_name_sub'], c.get('name')) for c in r['candidates']])
