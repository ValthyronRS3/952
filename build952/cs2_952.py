#!/usr/bin/env python3
"""Disassembles client scripts straight from the flat cache (cache/12/<id>.dat).

952 renumbered the script opcodes; the 952 table is protocol-analysis/952/cs2-opcodes-952.json,
learned by build952/learn_cs2_952.py from 950 listings. Names and widths of the 950 opcodes come from Valthyron952/reports/r3-decoder3-cs2-registry-950.tsv,
r3-decoder3-cs2-opnames.tsv and protocol-analysis/ui-scripts-950-evidence.json.

  python build952\\cs2_952.py <script id> [...]      print the listing
"""
import json, os, struct, sys
from pathlib import Path
sys.dont_write_bytecode = True
ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(Path(__file__).resolve().parent))
os.environ.setdefault('RC', str(ROOT / 'cache').replace('\\', '/'))
import root952_cache as rc

EV = json.loads((ROOT / 'protocol-analysis/ui-scripts-950-evidence.json').read_text(encoding='utf-8'))
TO947 = {}
for k, v in EV['opcodeMap947to950'].items(): TO947[int(v['opcode950'], 16)] = int(k, 16)
for k, v in (EV.get('opcodeMapPositional947to950') or {}).items(): TO947.setdefault(int(v['opcode950'], 16), int(k, 16))
WID = {}
for line in (ROOT / 'Valthyron952/reports/r3-decoder3-cs2-registry-950.tsv').read_text().splitlines()[1:]:
    f = line.split('\t')
    if len(f) > 3: WID[int(f[0], 16)] = 4 if f[3] == '1' else 1
N947 = {0x35e: 'iload', 0x592: 'istore', 0x25a: 'sload', 0x717: 'sstore', 0x895: 'gosub', 0x495: 'return', 0x713: 'branch',
        0x647: 'branch_eq', 0x412: 'branch_ne', 0x511: 'push', 0x51a: 'switch', 0x1ca: 'getvar', 0x195: 'setvar',
        0x30: 'getvarbit', 0xa2: 'setvarbit', 0x1d: 'add', 0x51e: 'multiply', 0x585: 'divide'}
for k, v in ((EV.get('clientOperationNames') or {}).get('947') or {}).items(): N947.setdefault(int(k, 16), v)
for line in (ROOT / 'Valthyron952/reports/r3-decoder3-cs2-opnames.tsv').read_text().splitlines()[1:]:
    f = line.split('\t')
    if len(f) > 2 and f[0]: N947.setdefault(int(f[0], 16), f[2])
N950 = {int(k, 16): v for k, v in ((EV.get('clientOperationNames') or {}).get('950') or {}).items()}
PUSH = next(o for o, old in TO947.items() if old == 0x511)
DOM = {0: 'varp', 1: 'varnpc', 2: 'varc', 3: 'varworld', 4: 'varregion', 5: 'varobj', 6: 'varclan', 7: 'varclansetting', 9: 'varplayergroup'}


TABLE = ROOT / 'protocol-analysis/952/cs2-opcodes-952.json'
OPS = {int(k, 16): v for k, v in json.loads(TABLE.read_text()).items()} if TABLE.is_file() else {}


def _walk(d, p, end, guess):
    """Decodes d[p:end] with the learned 952 table; `guess` supplies widths for unlearned opcodes."""
    ins = []
    while p < end:
        op, = struct.unpack('>H', d[p:p + 2]); p += 2
        nm, w = OPS.get(op) or ('op952_%x' % op, guess.get(op))
        if w is None: return None, op
        if w == 0:
            if p >= end: return None, None
            k = d[p]; p += 1
            if k == 0: arg, = struct.unpack('>i', d[p:p + 4]); p += 4
            elif k == 1: arg, = struct.unpack('>q', d[p:p + 8]); p += 8
            elif k == 2:
                e = d.find(0, p)
                if e < 0 or e >= end: return None, None
                arg = d[p:e].decode('cp1252'); p = e + 1
            else: return None, None
            nm = 'push'
        elif w == 4:
            if p + 4 > end: return None, None
            arg, = struct.unpack('>i', d[p:p + 4]); p += 4
        else:
            arg = d[p]; p += 1
        ins.append((nm, arg))
    return (ins, None) if p == end else (None, None)


def script(sid):
    g = rc.group(12, sid)
    if not g: return None
    d = g.get(0) or next(iter(g.values()))
    sw = struct.unpack('>H', d[-2:])[0]
    end = len(d) - sw - 18
    count, = struct.unpack('>i', d[end:end + 4])
    locs = struct.unpack('>6H', d[end + 4:end + 16])
    p = end + 16; switches = []
    if sw:
        n = d[p]; p += 1
        for _ in range(n):
            m, = struct.unpack('>H', d[p:p + 2]); p += 2; t = {}
            for _ in range(m):
                k, v = struct.unpack('>ii', d[p:p + 8]); p += 8; t[k] = v
            switches.append(t)
    start = d.index(0) + 1

    def solve(guess):  # unlearned opcodes: try operand width 1, then 4, until the whole script fits
        ins, unknown = _walk(d, start, end, guess)
        if ins is not None: return ins if len(ins) == count else None
        if unknown is None or len(guess) > 14: return None
        for w in (1, 4):
            g2 = dict(guess); g2[unknown] = w
            r = solve(g2)
            if r is not None: return r
        return None
    ins = solve({})
    if ins is None: raise ValueError('script %d did not decode cleanly' % sid)
    return dict(id=sid, locals=locs, ins=ins, switches=switches)


def lines(s):
    out = []
    for i, (nm, arg) in enumerate(s['ins']):
        note = ''
        if nm in ('getvar', 'setvar'):
            v = arg & 0xffffffff; note = ' ; %s %d' % (DOM.get(v >> 24, 'dom%d' % (v >> 24)), (v >> 8) & 0xffff)
        elif nm in ('getvarbit', 'setvarbit'): note = ' ; varbit %d' % ((arg & 0xffffffff) >> 8)
        elif nm.startswith('branch'): note = ' ; -> %04d' % (i + 1 + arg)
        elif nm == 'switch': note = ' ; ' + ', '.join('%d -> %04d' % (k, i + 1 + v) for k, v in sorted(s['switches'][arg].items()))
        out.append('%04d %-28s %s%s' % (i, nm, json.dumps(arg) if isinstance(arg, str) else arg, note))
    return out


if __name__ == '__main__':
    for a in sys.argv[1:]:
        s = script(int(a))
        print('// script %s  locals/args %s' % (a, s['locals']))
        print('\n'.join(lines(s)))
