"""Fetch RS3 wiki Infobox Monster bucket rows for a list of NPC ids (batched, cached)."""
import json, sys, os, subprocess, time

OUT = sys.argv[1]
ids = []
for path in sys.argv[2:]:
    with open(path, encoding='utf-8') as f:
        for line in f:
            parts = line.rstrip('\n').split('\t')
            if parts[0].isdigit():
                ids.append(int(parts[0]))
ids = sorted(set(ids))
cache = {}
if os.path.exists(OUT):
    cache = json.load(open(OUT, encoding='utf-8'))
fields = ['page_name', 'page_name_sub', 'id', 'combat_level', 'life_points', 'melee_max_hit', 'ranged_max_hit',
          'magic_max_hit', 'attack_rate', 'attack_style', 'primary_attack_style', 'attack_level', 'ranged_level',
          'magic_level', 'defence_level', 'armour', 'is_aggressive', 'melee_accuracy', 'ranged_accuracy',
          'magic_accuracy', 'melee_affinity', 'ranged_affinity', 'magic_affinity', 'weakness_affinity', 'weakness',
          'special_max_hit', 'size', 'version_anchor']
todo = [i for i in ids if str(i) not in cache]
print('ids', len(ids), 'todo', len(todo))
for start in range(0, len(todo), 40):
    batch = todo[start:start + 40]
    ors = ','.join("{'id',%d}" % i for i in batch)
    q = "bucket('infobox_monster').select(%s).where(bucket.Or(%s)).limit(500).run()" % (
        ','.join("'%s'" % f for f in fields), ors)
    r = subprocess.run(['curl', '-sG', '-A', '950RevTest-top50/1.0 (local research)', 'https://runescape.wiki/api.php',
                        '--data-urlencode', 'action=bucket', '--data-urlencode', 'format=json',
                        '--data-urlencode', 'query=' + q], capture_output=True, text=True, encoding='utf-8')
    try:
        data = json.loads(r.stdout)
    except Exception as e:
        print('bad json for batch', start, r.stdout[:300]); continue
    if 'error' in data:
        print('error', data['error']); break
    rows = data.get('bucket', [])
    found = set()
    for row in rows:
        for i in row.get('id', []):
            if i in batch:
                cache.setdefault(str(i), []).append(row); found.add(i)
    for i in batch:
        if i not in found:
            cache[str(i)] = []
    print('batch', start, 'rows', len(rows), 'found', len(found))
    json.dump(cache, open(OUT, 'w', encoding='utf-8'), indent=0)
    time.sleep(0.5)
json.dump(cache, open(OUT, 'w', encoding='utf-8'), indent=0)
missing = [i for i in ids if not cache.get(str(i))]
print('done; ids without an infobox row:', len(missing), missing[:60])
