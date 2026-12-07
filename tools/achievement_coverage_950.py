"""Produce a review queue for every named cache achievement, without treating references as proof.

Literal variable writes are useful navigation hints only: they do not establish that a gameplay
route exists, that it is reachable, or that it persists. The report deliberately makes no 'done'
claim for those rows. Re-run after catalogue or gameplay changes.
"""
import csv
import json
import re
from collections import Counter, defaultdict
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / 'protocol-analysis/achievements-950'
tasks = json.loads((OUT / 'catalogue.json').read_text())
writes = defaultdict(set)
for file in (ROOT / 'Valthyron952/game/com/rs/game/player/client').glob('Native950*.java'):
    if any(x in file.name for x in ('Acceptance', 'Dump', 'Probe', 'Test')):
        continue
    source = file.read_text(encoding='latin-1')
    # Only direct literal writes; arrays, computed ids and whole-state publishers need review.
    for match in re.finditer(r'\b(setVarBit|setVar|bit|varp)\s*\(\s*(?:(?:p|player|acting)\s*,\s*)?(\d+)\s*,', source):
        kind = 'varbit' if match[1] in ('setVarBit', 'bit') else 'varp'
        writes[kind, int(match[2])].add(file.name)

events = defaultdict(set)
for line in (ROOT / 'Valthyron952/resources/native950/achievement-events-950.tsv').read_text().splitlines():
    if not line or line.startswith('#'):
        continue
    event, item, raw, task, step, label = line.split('\t')
    events[int(task)].add(event)

rows = []
for task in tasks:
    if not task.get('name') or task.get('17'):
        continue
    ids = defaultdict(set)
    for op, kind in [('13','varp'),('14','varp'),('35','varbit')]:
        for c in task.get(op, []):
            ids[kind].update(c['ids'])
    for op, kind in [('23','varp'),('36','varbit')]:
        for c in task.get(op, []):
            ids[kind].add(c['id'])
    refs = sorted({file for kind, values in ids.items() for value in values for file in writes[kind,value]})
    types = []
    for op, name in [('12','skill'),('15','achievement'),('21','quest')]:
        if task.get(op):
            types.append(name)
    if ids:
        types.append('variable')
    rows.append({
        'id':task['id'], 'name':task['name'],
        'description':' / '.join(x[1] for x in task.get('descriptions',[])),
        'completion_inputs':','.join(types) or 'review decoder',
        'variable_ids':'; '.join(kind+':'+','.join(map(str,sorted(values))) for kind,values in ids.items()),
        'item_event_bindings':','.join(sorted(events[task['id']])),
        'literal_write_candidates':'; '.join(refs),
        'review_status':'requires gameplay review' if ids else 'dependency review',
    })
path = OUT / 'coverage-review.tsv'
with path.open('w',newline='',encoding='utf-8') as f:
    w=csv.DictWriter(f,fieldnames=list(rows[0]),delimiter='\t');w.writeheader();w.writerows(rows)
counts=Counter(r['completion_inputs'] for r in rows)
print(f'{len(rows)} named non-removed achievements -> {path}')
for key,count in sorted(counts.items()):print(f'{key}: {count}')
