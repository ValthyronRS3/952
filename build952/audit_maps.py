#!/usr/bin/env python3
"""Compares placed map objects between the old cache (OLD=<path>, default ..\\..\\ValthyronRs3\\cache) and cache 2779.

For every map square whose object file differs: objects removed, added, and moved (same id, nearest new place).
  python build952/audit_maps.py                 summary of every changed square -> temp/maps-diff.txt
  python build952/audit_maps.py X Y [radius]    objects around a tile in both caches
"""
import collections, os, sys
from pathlib import Path
sys.dont_write_bytecode = True
ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(Path(__file__).resolve().parent))
NEW = (ROOT / 'cache').as_posix()
OLD = os.environ.get('OLD', (ROOT.parent.parent / 'ValthyronRs3' / 'cache').as_posix())
os.environ['RC'] = NEW
import root952_cache as rc

def use(cache): rc.CACHE = cache; rc._ref.clear()

def locs(b, rx, ry):
    """[(id, x, y, plane, type, rotation)] of one square's object file."""
    out = []; p = 0; oid = -1
    def smart():
        nonlocal p
        v = b[p]
        if v < 128: p += 1; return v
        v = ((v << 8) | b[p+1]) - 32768; p += 2; return v
    def big():
        t = 0
        while True:
            v = smart(); t += v
            if v != 32767: return t
    while p < len(b):
        inc = big()
        if inc == 0: break
        oid += inc; loc = 0
        while True:
            d = smart()
            if d == 0: break
            loc += d - 1
            a = b[p]; p += 1
            if a & 0x80:
                f = b[p]; p += 1
                if f & 1: p += 8
                for bit in (2, 4, 8, 16, 32, 64, 128):
                    if f & bit: p += 2
            out.append((oid, rx * 64 + ((loc >> 6) & 63), ry * 64 + (loc & 63), loc >> 12, (a >> 2) & 31, a & 3))
    return out

def square(cache, rx, ry):
    use(cache)
    try: g = rc.group(5, rx | (ry << 7))
    except Exception: return None
    if not g or 0 not in g: return []
    try: return locs(g[0], rx, ry)
    except Exception: return None

if len(sys.argv) >= 3 and sys.argv[1] == 'id':
    # python build952/audit_maps.py id <first> <last> <rx,ry> [<rx,ry> ...]   where objects of those ids are placed
    lo, hi = int(sys.argv[2]), int(sys.argv[3])
    for name, cache in (('old', OLD), ('new', NEW)):
        for sq in sys.argv[4:]:
            rx, ry = map(int, sq.split(','))
            for o in square(cache, rx, ry) or []:
                if lo <= o[0] <= hi: print(name, 'id %d at %d,%d,%d type %d rot %d' % o)
    sys.exit()
if len(sys.argv) >= 3:
    x, y = int(sys.argv[1]), int(sys.argv[2]); r = int(sys.argv[3]) if len(sys.argv) > 3 else 6
    for name, cache in (('old', OLD), ('new', NEW)):
        rows = []
        for rx in {(x - r) >> 6, (x + r) >> 6}:
            for ry in {(y - r) >> 6, (y + r) >> 6}:
                rows += [o for o in square(cache, rx, ry) or [] if abs(o[1] - x) <= r and abs(o[2] - y) <= r]
        print(name, len(rows))
        for o in sorted(rows, key=lambda o: (o[1], o[2])): print('  id %d at %d,%d,%d type %d rot %d' % o)
    sys.exit()

use(OLD); old_groups = set(rc.ref(5))
use(NEW); new_groups = set(rc.ref(5))
lines = []; total = collections.Counter()
for g in sorted(old_groups & new_groups):
    rx, ry = g & 127, g >> 7
    use(OLD); a = rc.container(5, g)
    use(NEW); b = rc.container(5, g)
    if a == b: continue
    lo, ln = square(OLD, rx, ry), square(NEW, rx, ry)
    if lo is None or ln is None: lines.append('square %d,%d: unreadable' % (rx, ry)); continue
    so, sn = collections.Counter(lo), collections.Counter(ln)
    gone = list((so - sn).elements()); came = list((sn - so).elements())
    if not gone and not came: continue
    moved = []; by = collections.defaultdict(list)
    for o in came: by[o[0]].append(o)
    for o in list(gone):
        c = [n for n in by[o[0]] if n[3] == o[3]]
        if c:
            n = min(c, key=lambda n: abs(n[1] - o[1]) + abs(n[2] - o[2])); by[o[0]].remove(n); came.remove(n); gone.remove(o)
            moved.append((o, n))
    total['squares'] += 1; total['moved'] += len(moved); total['removed'] += len(gone); total['added'] += len(came)
    shifts = collections.Counter((n[1] - o[1], n[2] - o[2]) for o, n in moved)
    lines.append('square %d,%d (tiles %d..%d, %d..%d): moved %d, removed %d, added %d; commonest shifts %s' % (
        rx, ry, rx * 64, rx * 64 + 63, ry * 64, ry * 64 + 63, len(moved), len(gone), len(came), shifts.most_common(3)))
    for o, n in moved[:400]: lines.append('  moved id %d  %d,%d,%d -> %d,%d,%d' % (o[0], o[1], o[2], o[3], n[1], n[2], n[3]))
    for o in gone[:200]: lines.append('  removed id %d at %d,%d,%d' % o[:4])
    for o in came[:200]: lines.append('  added id %d at %d,%d,%d' % o[:4])
lines.append('changed squares %(squares)d: objects moved %(moved)d, removed %(removed)d, added %(added)d' % total)
(ROOT / 'temp').mkdir(exist_ok=True)
(ROOT / 'temp/maps-diff.txt').write_text('\n'.join(lines) + '\n')
print(lines[-1]); print('\n'.join(l for l in lines if l.startswith('square'))[:6000])
