#!/usr/bin/env python3
"""Learns the 952 client-script opcode numbering from 950 listings.

952 renumbered the script opcodes. tools/leagues-research/scripts/*.txt are 950 listings (name and
operand per instruction); a script that did not change decodes instruction for instruction with the
same operands, which gives each 952 opcode its 950 name and operand width. Writes
protocol-analysis/952/cs2-opcodes-952.json {opcode952: [name, width]}; width 0 marks push.
"""
import glob, json, os, re, struct, sys
from pathlib import Path
sys.dont_write_bytecode = True
ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(Path(__file__).resolve().parent))
import cs2_952 as c

name_width = {}
for op, w in c.WID.items():
    o947 = c.TO947.get(op)
    nm = c.N947.get(o947) or c.N950.get(op) or ('op947_%x' % o947 if o947 is not None else 'op950_%x' % op)
    name_width.setdefault(nm, set()).add(w)
LINE = re.compile(r'^(\d{4}) (\S+)\s+(.*?)(?: ; .*)?$')

def listing(path):
    out = []
    for line in open(path, encoding='utf-8'):
        m = LINE.match(line.rstrip('\n'))
        if not m: continue
        nm, a = m.group(2), m.group(3).strip()
        if nm == 'push':
            if a.startswith('"'): arg = json.loads(a)
            elif a.endswith('L'): arg = ('L', int(a[:-1]))
            else: arg = int(a)
        else: arg = int(a)
        out.append((nm, arg))
    return out

learned = {}; used = 0; skipped = 0
def attempt(sid, ins):
    g = c.rc.group(12, sid)
    if not g: return False
    d = g.get(0) or next(iter(g.values()))
    sw = struct.unpack('>H', d[-2:])[0]; end = len(d) - sw - 18
    if struct.unpack('>i', d[end:end + 4])[0] != len(ins): return False
    p = d.index(0) + 1; found = {}
    for nm, arg in ins:
        if p + 2 > end: return False
        op, = struct.unpack('>H', d[p:p + 2]); p += 2
        if nm == 'push':
            k = d[p]; p += 1
            if isinstance(arg, str):
                if k != 2: return False
                e = d.index(0, p)
                if d[p:e].decode('cp1252') != arg: return False
                p = e + 1
            elif isinstance(arg, tuple):
                if k != 1 or struct.unpack('>q', d[p:p + 8])[0] != arg[1]: return False
                p += 8
            else:
                if k != 0 or struct.unpack('>i', d[p:p + 4])[0] != arg: return False
                p += 4
            w = 0
        else:
            ws = name_width.get(nm)
            if not ws or len(ws) != 1: return False
            w = next(iter(ws))
            if w == 4:
                if struct.unpack('>i', d[p:p + 4])[0] != arg: return False
                p += 4
            else:
                if d[p] != arg: return False
                p += 1
        prev = found.get(op) or learned.get(op)
        if prev and prev != [nm, w]: return False
        found[op] = [nm, w]
    if p != end: return False
    learned.update(found)
    return True

files = sorted(glob.glob(str(ROOT / 'tools/leagues-research/scripts/*.txt')))
for f in files:
    sid = int(Path(f).stem)
    try: ok = attempt(sid, listing(f))
    except Exception: ok = False
    used += ok; skipped += not ok
out = ROOT / 'protocol-analysis/952/cs2-opcodes-952.json'
out.write_text(json.dumps({'%04x' % k: v for k, v in sorted(learned.items())}, indent=0), encoding='utf-8')
print('listings matched %d, not matched %d, opcodes learned %d' % (used, skipped, len(learned)))
