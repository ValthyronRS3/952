"""Trace current combat buff metadata and exact timer/stack CS2 switch cases, read-only."""
import sys, json, hashlib
from pathlib import Path
sys.dont_write_bytecode = True
ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / 'tools'))
import cache950 as cache
import verify_950_lodestones as decoder
import verify_950_ui_scripts as cs

WANTED = ('runic charge', 'flow', 'searing winds', 'shadow imbued', 'channelled might',
          'tsunami', 'sunshine', 'concentrated blast', 'dracolich', "death\'s swiftness", 'galeshot')
scripts = {}
for sid in (4252, 6570, 9379, 11073, 11077):
    ins, tail = decoder.script(sid)
    switches = decoder.switches(tail)
    positions = [i for i, (_, _, op, _, _) in enumerate(ins) if op == 0x51a]
    tables = [{key: positions[n] + 1 + offset for key, offset in table.items()} for n, table in enumerate(switches)]
    scripts[sid] = (ins, tables)

rows = []
for group in range(1800):
    try: files = cache.archive(22, group)
    except (FileNotFoundError, KeyError): continue
    for file, raw in files.items():
        sid = (group << 5) | file
        try: p = cache.params(sid)
        except (ValueError, KeyError, IndexError): continue
        name = str(p.get(2794, ''))
        if not any(term in name.lower() for term in WANTED): continue
        row = {'struct': sid, 'name': name, 'params': p, 'sha256': hashlib.sha256(raw).hexdigest(), 'scripts': {}}
        for script, (ins, tables) in scripts.items():
            for table in tables:
                if sid not in table: continue
                start = table[sid]
                end = min([v for v in table.values() if v > start] + [len(ins)])
                row['scripts'][str(script)] = {'start': start, 'body': list(cs.lines(ins[start:min(end,start+45)]))}
        rows.append(row)
out = ROOT / 'protocol-analysis/combat-authenticity-2026-09-30-buff-cache.json'
out.write_text(json.dumps(rows, indent=2), encoding='utf-8')
for row in rows:
    print(row['struct'], row['name'], 'bar=', row['params'].get(8109), 'timer=', row['params'].get(8112), 'scripts=', ','.join(row['scripts']))
print('Saved', len(rows), 'matched structs to', out)
