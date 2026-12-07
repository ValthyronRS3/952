"""Read-only exact Eclipsed Soul buff timer proof in the paired 950 cache."""
import sys, json, hashlib
from pathlib import Path
sys.dont_write_bytecode = True
root = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(root / 'tools'))
import cache950 as cache
import verify_950_lodestones as decoder
import verify_950_ui_scripts as cs

rows = []
for struct in (50228, 32272):
    raw = cache.archive(22, struct >> 5)[struct & 31]
    row = dict(struct=struct, params=cache.params(struct), sha256=hashlib.sha256(raw).hexdigest(), scripts={})
    for script in (4252, 6570, 9379, 11073, 11077):
        ins, tail = decoder.script(script)
        switches = decoder.switches(tail)
        positions = [i for i, (_, _, op, _, _) in enumerate(ins) if op == 0x51a]
        for n, table in enumerate(switches):
            if struct not in table: continue
            positions_by_key = {key: positions[n] + 1 + offset for key, offset in table.items()}
            start = positions_by_key[struct]
            end = min([v for v in positions_by_key.values() if v > start] + [len(ins)])
            row['scripts'][str(script)] = dict(start=start, body=list(cs.lines(ins[start:min(end,start+45)])))
    rows.append(row)
out = root / 'protocol-analysis/combat-authenticity-2026-09-30-prayer-buff-cache.json'
out.write_text(json.dumps(rows, indent=2), encoding='utf-8')
print(json.dumps(rows, indent=2))
