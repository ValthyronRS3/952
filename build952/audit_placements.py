#!/usr/bin/env python3
"""Checks the object positions written into the engine sources against cache 2779.

The engine names map objects by id and tile in many places (`o.getId()==110943&&o.getX()==3781&&o.getY()==4238`,
table rows `{110931,3847,4261,...}`, calls `(110947,3672,4326)`). Every "id, x, y" found in the sources whose id
is a placed map object is looked up in cache 2779: still there, moved nearby (within 12 tiles), or gone.
  python build952/audit_placements.py        -> temp/placements-audit.txt
"""
import collections, os, pickle, re, sys
from pathlib import Path
sys.dont_write_bytecode = True
ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(Path(__file__).resolve().parent))
NEW = (ROOT / 'cache').as_posix()
os.environ['RC'] = NEW
import root952_cache as rc

def locs(b, rx, ry):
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
            out.append((oid, rx * 64 + ((loc >> 6) & 63), ry * 64 + (loc & 63), loc >> 12))
    return out

def placements():
    """id -> set of (x, y, plane), for the whole map of cache 2779 (cached in temp)."""
    cache = ROOT / 'temp/placements-2779.pickle'
    if cache.exists(): return pickle.loads(cache.read_bytes())
    rc.CACHE = NEW; rc._ref.clear()
    out = collections.defaultdict(set); bad = 0
    for g in sorted(rc.ref(5)):
        try:
            grp = rc.group(5, g)
            if grp and 0 in grp:
                for o in locs(grp[0], g & 127, g >> 7): out[o[0]].add(o[1:])
        except Exception: bad += 1
    out = dict(out); (ROOT / 'temp').mkdir(exist_ok=True); cache.write_bytes(pickle.dumps(out))
    print('map read: %d object ids, %d unreadable squares' % (len(out), bad))
    return out

placed = placements()
TRIPLE = re.compile(r'(?<![\w.])(\d{3,6})\s*,\s*(\d{3,5})\s*,\s*(\d{3,5})(?![\w.])')
CHECK = re.compile(r'getId\(\)\s*==\s*(\d{3,6})\s*&&\s*\w+\.getX\(\)\s*==\s*(\d{3,5})\s*&&\s*\w+\.getY\(\)\s*==\s*(\d{3,5})')
ok = moved = gone = 0; lines = []; seen = set()
overlay = {p.name for p in (ROOT / 'build952/src').rglob('*.java')}
for base in ('build952/src', 'Valthyron952/game', 'Valthyron952/network'):
    for path in sorted((ROOT / base).rglob('*.java')):
        if 'Acceptance' in path.name or 'Smoke' in path.name or 'Test' in path.name: continue
        if base != 'build952/src' and path.name in overlay: continue   # the overlay copy is the one that runs
        try: text = path.read_text(encoding='utf-8', errors='replace')
        except OSError: continue
        for n, line in enumerate(text.split('\n'), 1):
            for m in list(TRIPLE.finditer(line)) + list(CHECK.finditer(line)):
                oid, x, y = int(m.group(1)), int(m.group(2)), int(m.group(3))
                if oid not in placed or not (1000 <= x <= 7000 and 1000 <= y <= 13000): continue
                key = (path.name, oid, x, y)
                if key in seen: continue
                seen.add(key)
                spots = placed[oid]
                if any(s[0] == x and s[1] == y for s in spots): ok += 1; continue
                near = sorted((max(abs(s[0] - x), abs(s[1] - y)), s) for s in spots if abs(s[0] - x) <= 12 and abs(s[1] - y) <= 12)
                rel = path.relative_to(ROOT).as_posix()
                if near:
                    moved += 1
                    lines.append('MOVED %s:%d  object %d  %d,%d -> %s' % (rel, n, oid, x, y, ' or '.join('%d,%d,%d' % s for _, s in near[:3])))
                else:
                    # an id that is placed somewhere but nowhere near: likely not an object position at all
                    gone += 1; lines.append('GONE? %s:%d  object %d at %d,%d (placed %d times elsewhere)' % (rel, n, oid, x, y, len(spots)))
lines.sort()
lines.append('object positions in the sources: %d still right, %d moved nearby, %d not found near' % (ok, moved, gone))
(ROOT / 'temp/placements-audit.txt').write_text('\n'.join(lines) + '\n')
print(lines[-1])
