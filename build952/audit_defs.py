#!/usr/bin/env python3
"""Lists item, object and NPC definitions whose names or right-click options differ between the old cache
(OLD=<path>, default ../../ValthyronRs3/cache) and cache 2779. Text only: other fields are ignored.
  python build952/audit_defs.py   -> temp/defs-diff.txt
"""
import os, re, sys
from pathlib import Path
sys.dont_write_bytecode = True
ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(Path(__file__).resolve().parent))
NEW = (ROOT / 'cache').as_posix()
OLD = os.environ.get('OLD', (ROOT.parent.parent / 'ValthyronRs3' / 'cache').as_posix())
os.environ['RC'] = NEW
import root952_cache as rc
TEXT = re.compile(rb'[ -~]{3,}')
def strings(b): return [s.decode('latin1') for s in TEXT.findall(b)]
def load(cache, index):
    rc.CACHE = cache; rc._ref.clear(); out = {}
    for g in rc.ref(index):
        try: out[g] = rc.group(index, g) or {}
        except Exception: out[g] = {}
    return out
lines = []
for name, index, shift in (('item', 19, 8), ('object', 16, 8), ('npc', 18, 7)):
    old, new = load(OLD, index), load(NEW, index)
    same = text = added = removed = other = 0
    for g in sorted(set(old) | set(new)):
        fo, fn = old.get(g, {}), new.get(g, {})
        for f in sorted(set(fo) | set(fn)):
            i = (g << shift) | f
            if f not in fn: removed += 1; lines.append('%s %d removed: %s' % (name, i, strings(fo[f])[:1])); continue
            if f not in fo: added += 1; continue
            if fo[f] == fn[f]: same += 1; continue
            a, b = strings(fo[f]), strings(fn[f])
            if a == b: other += 1; continue
            text += 1; lines.append('%s %d text changed: %s -> %s' % (name, i, [s for s in a if s not in b][:6], [s for s in b if s not in a][:6]))
    lines.append('%ss: %d identical, %d changed in name/options, %d changed in other fields only, %d new, %d removed' % (name, same, text, other, added, removed))
    print(lines[-1])
(ROOT / 'temp/defs-diff.txt').write_text('\n'.join(lines) + '\n', encoding='utf-8')
