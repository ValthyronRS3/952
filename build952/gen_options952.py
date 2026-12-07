#!/usr/bin/env python3
"""Finds objects and NPCs whose right-click options changed slot between the old cache and cache 2779.

Options are opcodes 30-34 (slots 1-5) followed by the option text. A definition whose old and new options
are the same words in different slots (or with a slot removed) gets a row: new slot -> old slot.
  python build952/gen_options952.py   -> temp/options-diff.txt and resources line table for Options952
"""
import difflib, os, re, sys
from pathlib import Path
sys.dont_write_bytecode = True
ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(Path(__file__).resolve().parent))
NEW = (ROOT / 'cache').as_posix()
OLD = os.environ.get('OLD', (ROOT.parent.parent / 'ValthyronRs3' / 'cache').as_posix())
os.environ['RC'] = NEW
import root952_cache as rc
OPT = re.compile(rb'(?<![ -~])([\x1e-\x22])([A-Z][ -~]{1,39})\x00')
def options(b):
    out = {}
    for m in OPT.finditer(b):
        slot = m.group(1)[0] - 29
        if slot not in out: out[slot] = m.group(2).decode('latin1')
    return out
def norm(s): return re.sub(r'[^a-z]', '', s.lower())
def alike(a, b):
    a, b = norm(a), norm(b)
    return a == b or (len(a) > 3 and len(b) > 3 and (a.startswith(b) or b.startswith(a))) or difflib.SequenceMatcher(None, a, b).ratio() >= 0.8
def load(cache, index):
    rc.CACHE = cache; rc._ref.clear(); out = {}
    for g in rc.ref(index):
        try: out[g] = rc.group(index, g) or {}
        except Exception: out[g] = {}
    return out
lines = []; rows = []
for name, kind, index, shift in (('object', 'O', 16, 8), ('npc', 'N', 18, 7)):
    old, new = load(OLD, index), load(NEW, index); count = 0
    for g in sorted(set(old) & set(new)):
        for f in sorted(set(old[g]) & set(new[g])):
            if old[g][f] == new[g][f]: continue
            a, b = options(old[g][f]), options(new[g][f])
            if a == b or not a or not b: continue
            remap = {}
            for ns, text in b.items():
                same = [os_ for os_, t in a.items() if alike(t, text)]
                if same and ns not in same: remap[ns] = same[0]
            if not remap: continue
            i = (g << shift) | f; count += 1
            lines.append('%s %d: %s -> %s  remap new->old %s' % (name, i, a, b, remap))
            rows.append('%s%d:%s' % (kind, i, ''.join('%d%d' % kv for kv in sorted(remap.items()))))
    lines.append('%ss with options in a different slot: %d' % (name, count)); print(lines[-1])
(ROOT / 'temp/options-diff.txt').write_text('\n'.join(lines) + '\n', encoding='utf-8')
(ROOT / 'temp/options952.txt').write_text(','.join(rows))
