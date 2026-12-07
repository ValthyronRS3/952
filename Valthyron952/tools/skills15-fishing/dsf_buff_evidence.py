"""SKILLS15 fishing: read-only evidence for the Deep Sea Fishing buff structs on the 950 buff bar.
For each struct: its params (2794 name, 8109 side, 8112 timer, 8114/8115 sort keys) and the variable that
CS4252 (writer: clock()+ticks*30) and CS11073 (reader) use in their switch case for that struct."""
import json, sys
from pathlib import Path
ROOT = Path(r"C:\Users\developer\Desktop\950RevTest")
sys.path.insert(0, str(ROOT / 'tools')); sys.path.insert(0, str(ROOT / 'Valthyron952' / 'tools'))
import verify_950_components as c
from verify_950_buff_bar import switch_tables
m = json.loads((ROOT / 'protocol-analysis/ui-scripts-950-evidence.json').read_text())['opcodeMap947to950']
inv = {int(v['opcode950'], 16): int(k, 16) for k, v in m.items()}
def script(sid):
    raw = c.archive(12, sid)[0]; ins, tail = c.cs.decode(raw, inv); return ins, switch_tables(ins, tail)
def first_var(ins, start, limit=12):
    for j in range(start, min(start + limit, len(ins))):
        op = ins[j][2]
        if op in (0x1ca, 0x195, 0x30, 0xa2): return hex(op), ins[j][3]
    return None
structs = [int(x) for x in sys.argv[1].split(',')]
ins4252, sw4252 = script(4252); ins11073, sw11073 = script(11073); ins11077, sw11077 = script(11077)
for s in structs:
    p = c.cs.cache.params(s)
    print('struct', s, {k: p.get(k) for k in (2794, 8109, 8110, 8112, 8114, 8115, 2961)})
    for name, ins, sws in (('4252', ins4252, sw4252), ('11073', ins11073, sw11073), ('11077', ins11077, sw11077)):
        hit = [t[s] for t in sws if s in t]
        print('  ', name, 'case' if hit else 'NO CASE', [first_var(ins, h) for h in hit])
