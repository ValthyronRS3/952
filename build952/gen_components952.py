#!/usr/bin/env python3
"""Generates Components952.java: where every interface component of the old cache sits in cache 2779.

Old cache: OLD=<path> (default ..\\..\\ValthyronRs3\\cache, a 951.1 flat cache). The engine's own 950 pins
say, per interface, whether that cache still equals 950 there; where it does, the old ids are the 950 ids.
Each interface whose component files differ between the two caches is aligned top-down: the children of
matched parents are matched in id order, first on their bytes with the parent id and same-interface
component references blanked, then on header fields, then by position when a gap has equal size.
Run from the project root:  python build952/gen_components952.py [check]
"""
import collections, difflib, hashlib, json, os, re, struct, sys
from pathlib import Path
sys.dont_write_bytecode = True
ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(Path(__file__).resolve().parent))
NEW = (ROOT / 'cache').as_posix()
OLD = os.environ.get('OLD', (ROOT.parent.parent / 'ValthyronRs3' / 'cache').as_posix())
os.environ['RC'] = NEW
import root952_cache as rc

def load(cache):
    rc.CACHE = cache; rc._ref.clear()
    out = {}
    for g in sorted(rc.ref(3)):
        try: out[g] = rc.group(3, g) or {}
        except Exception: out[g] = {}
    return out
new, old = load(NEW), load(OLD)

# --- 950 pins: does the old cache equal 950 for this interface? -------------------------------------
PIN = re.compile(r'(?<![\d.])3[./](\d{1,4})[./](\d{1,4})\s*["=,:\s+]+\s*"?([0-9a-f]{64})')
pins = collections.defaultdict(dict)
for d in ('Valthyron952/resources', 'Valthyron952/game', 'Valthyron952/network', 'OpenNXT/src'):
    for p in (ROOT / d).rglob('*'):
        if p.suffix in ('.properties', '.java', '.kt', '.json', '.txt', '.tsv'):
            try: text = p.read_text(encoding='utf-8', errors='replace')
            except OSError: continue
            for m in PIN.finditer(text): pins[int(m.group(1))][int(m.group(2))] = m.group(3)
def sha(b): return hashlib.sha256(b).hexdigest()

def hdr(b):
    p = 0; fmt = b[p]; p += 1
    t = b[p]; p += 1
    if t & 0x80:
        t &= 0x7f; p = b.index(0, p) + 1
    ct, x, y, wd, h = struct.unpack('>HhhHH', b[p:p+10]); p += 10
    modes = b[p:p+4]; p += 4
    wm, hm = struct.unpack('>bb', modes[:2])
    if fmt >= 5 and (wm == 4 or hm == 4): p += 4
    par = struct.unpack('>H', b[p:p+2])[0]
    return dict(type=t, ct=ct, x=x, y=y, w=wd, h=h, modes=bytes(modes), parent=-1 if par == 65535 else par,
                hidden=b[p+2] & 1, ppos=p, n=len(b))

def norm(iface, b, h):
    """Bytes with the parent id and references to components of the same interface blanked."""
    b = bytearray(b); b[h['ppos']:h['ppos']+2] = b'PP'
    key = struct.pack('>H', iface); i = b.find(key)
    while i >= 0:
        if i + 4 <= len(b) and i != h['ppos'] - 0: b[i+2:i+4] = b'CC'
        i = b.find(key, i + 4)
    return bytes(b)

def align_interface(iface, fo, fn):
    ho = {c: hdr(b) for c, b in fo.items()}; hn = {c: hdr(b) for c, b in fn.items()}
    no = {c: norm(iface, fo[c], ho[c]) for c in fo}; nn = {c: norm(iface, fn[c], hn[c]) for c in fn}
    def kids(h):
        k = collections.defaultdict(list)
        for c in sorted(h): k[h[c]['parent']].append(c)
        return k
    ko, kn = kids(ho), kids(hn)
    # shape of the subtree below a component, so repeated rows are told apart by what they contain
    def deep(c, h, n, k, memo):
        if c not in memo: memo[c] = sha(n[c] + b''.join(bytes.fromhex(deep(x, h, n, k, memo)) for x in k.get(c, [])))
        return memo[c]
    mo, mn = {}, {}
    sigs = [
        lambda c, h, n, k, memo: deep(c, h, n, k, memo),
        lambda c, h, n, k, memo: n[c],
        lambda c, h, n, k, memo: (h[c]['type'], h[c]['ct'], h[c]['x'], h[c]['y'], h[c]['w'], h[c]['h'], h[c]['modes'], h[c]['n'], len(k.get(c, []))),
        lambda c, h, n, k, memo: (h[c]['type'], h[c]['ct'], h[c]['w'], h[c]['h'], h[c]['modes'], len(k.get(c, []))),
        lambda c, h, n, k, memo: (h[c]['type'], len(k.get(c, [])) > 0),
    ]
    m, rev, how = {}, {}, {}
    def align(lo, ln):
        added = 0
        for level, s in enumerate(sigs):
            a_ = [c for c in lo if c not in m]; b_ = [c for c in ln if c not in rev]
            if not a_ or not b_: break
            sm = difflib.SequenceMatcher(None, [s(c, ho, no, ko, mo) for c in a_], [s(c, hn, nn, kn, mn) for c in b_], autojunk=False)
            for blk in sm.get_matching_blocks():
                for k in range(blk.size):
                    a, b = a_[blk.a + k], b_[blk.b + k]
                    m[a] = b; rev[b] = a; how[a] = level; added += 1
            # re-split around the new anchors so later, looser levels cannot cross them
            if added: return added + split(lo, ln)
        a_ = [c for c in lo if c not in m]; b_ = [c for c in ln if c not in rev]
        if a_ and len(a_) == len(b_) and all(ho[a]['type'] == hn[b]['type'] for a, b in zip(a_, b_)):
            for a, b in zip(a_, b_): m[a] = b; rev[b] = a; how[a] = 9; added += 1
        return added
    def split(fo_, fn_):
        added = 0
        bounds = [(-1, -1)] + [(a, m[a]) for a in fo_ if a in m and m[a] in fn_] + [(10**9, 10**9)]
        # keep only order-preserving anchors
        keep = [bounds[0]]
        for a, b in bounds[1:]:
            if b > keep[-1][1]: keep.append((a, b))
        for (a0, b0), (a1, b1) in zip(keep, keep[1:]):
            so = [i for i in fo_ if a0 < i < a1 and i not in m]; sn = [i for i in fn_ if b0 < i < b1 and i not in rev]
            if so and sn: added += align(so, sn)
        return added
    todo = [(-1, -1)]
    while todo:
        po, pn = todo.pop()
        before = set(m)
        split(ko.get(po, []), kn.get(pn, []))
        for a in ko.get(po, []):
            if a in m and a not in before: todo.append((a, m[a]))
    return m, how, ho, hn

result = {}; report = []
tot_changed = tot_moved = tot_lost = 0
for iface in sorted(set(old) & set(new)):
    fo, fn = old[iface], new[iface]
    if not fo or not fn or fo == fn: continue
    try: m, how, ho, hn = align_interface(iface, fo, fn)
    except Exception as e:
        report.append('%d: could not be read (%s)' % (iface, e)); continue
    pin = pins.get(iface, {})
    pin_ok = sum(1 for c, h in pin.items() if c in fo and sha(fo[c]) == h)
    # Guesswork guard. Levels 0-3 compare content; 4 and 9 only type and position. An interface that is
    # mostly matched by position was redesigned (711 is a different window altogether): nothing is emitted
    # for it. Elsewhere the positional matches are kept only when most of the interface matched on content.
    strong = sum(1 for a in m if how[a] <= 3)
    redesigned = strong < 0.5 * len(fo)
    if redesigned: m = {}
    elif strong < 0.8 * len(fo): m = {a: b for a, b in m.items() if how[a] <= 3}
    lost = sorted(set(fo) - set(m)); moved = {a: b for a, b in m.items() if a != b}
    weak = sorted(a for a in moved if how[a] >= 3)
    tot_changed += 1; tot_moved += len(moved); tot_lost += len(lost)
    result[iface] = dict(map=m, how=how, lost=lost, old=len(fo), new=len(fn), pins=len(pin), pin_ok=pin_ok)
    report.append('%s%d: %d -> %d comps, moved %d (loosely matched %d), unmatched %d%s%s' % (
        'REDESIGNED ' if redesigned else '', iface, len(fo), len(fn), len(moved), len(weak), len(lost),
        '' if not pin else ', old cache equals 950 for %d of %d pins' % (pin_ok, len(pin)),
        '' if not lost else ' | unmatched: ' + ' '.join(map(str, lost[:40]))))
only_old = sorted(g for g in old if old[g] and not new.get(g)); only_new = sorted(g for g in new if new[g] and not old.get(g))
report.append('interfaces changed %d, components moved %d, unmatched %d' % (tot_changed, tot_moved, tot_lost))
report.append('interfaces only in the old cache: %s' % only_old)
report.append('interfaces only in cache 2779: %s' % only_new)
(ROOT / 'temp').mkdir(exist_ok=True)
(ROOT / 'temp/components-align.txt').write_text('\n'.join(report) + '\n')
print('\n'.join(report[-3:]))

# --- check against the maps made by hand -------------------------------------------------------------
def check():
    src = (ROOT / 'build952/src/com/rs/network/protocol/modern950/Root952.java').read_text()
    t = [int(x) for x in re.search(r'TO_952 = \{([\d,]+)\}', src).group(1).split(',')]
    if 1477 in result:
        m = result[1477]['map']; bad = [(a, t[a], m.get(a)) for a in range(len(t)) if m.get(a) != t[a]]
        print('1477 vs Root952: %d of %d agree; first differences (950, Root952, here): %s' % (len(t) - len(bad), len(t), bad[:12]))
    hand37 = {52: 15, 62: 26, 72: 37, 82: 48, 92: 59, 103: 87, 114: 98, 125: 109, 136: 120, 147: 131, 149: 141, 161: 144,
              159: 147, 157: 150, 155: 153, 153: 156, 151: 159, 163: 137, 42: 179, 167: 69, 170: 73, 34: 171, 35: 172, 21: 161, 22: 162}
    if 37 in result:
        m = result[37]['map']; print('37 vs hand map: %s' % {a: (b, m.get(a)) for a, b in hand37.items() if m.get(a) != b})
    if 1370 in result: print('1370: 30 -> %s, 32 -> %s' % (result[1370]['map'].get(30), result[1370]['map'].get(32)))
    for i, f in ((1420, lambda c: c if c < 111 else c - 2 if c <= 113 else c if c < 119 else c - 4 if c < 234 else c - 5),
                 (1431, lambda c: c - 3 if c >= 5 else c)):
        if i in result:
            m = result[i]['map']; bad = [(a, f(a), b) for a, b in sorted(m.items()) if f(a) != b]
            print('%d vs Root952 rule: %d of %d agree; differences %s' % (i, len(m) - len(bad), len(m), bad[:12]))
if 'check' in sys.argv: check()

SKIP = (1477, 1420, 1431)   # Root952 has its own maps for these
# Found by hand where the alignment has no answer (37: deposit/withdraw all, and two containers the forge unhides).
HAND = {37: {167: 69, 170: 73, 21: 161, 22: 162}}
for i, extra in HAND.items():
    if i in result:
        for a, b in extra.items(): result[i]['map'].setdefault(a, b)
rows = ['%d,%d,%d' % (i, a, b) for i in sorted(result) if i not in SKIP for a, b in sorted(result[i]['map'].items()) if a != b]
out = ROOT / 'build952/src/com/rs/network/protocol/modern950/Components952.java'
out.write_text("""package com.rs.network.protocol.modern950;

/**
 * Build 952: interface components whose id moved between the old cache and cache 2779, outside the three
 * interfaces Root952 maps itself. Generated by build952/gen_components952.py by aligning the component
 * trees of both caches. %d components in %d interfaces.
 */
final class Components952 {
    private static final java.util.HashMap<Integer, Integer> TO_952 = new java.util.HashMap<Integer, Integer>(),
            TO_950 = new java.util.HashMap<Integer, Integer>();
    private static final String MOVES = "%s";
    static {
        String[] m = MOVES.split(",");
        for (int i = 0; i + 2 < m.length; i += 3) {
            int f = Integer.parseInt(m[i]) << 16, a = Integer.parseInt(m[i + 1]), b = Integer.parseInt(m[i + 2]);
            TO_952.put(f | a, f | b);
            TO_950.put(f | b, f | a);
        }
    }
    private Components952() { }
    static int to952(int hash) { Integer v = TO_952.get(hash); return v == null ? hash : v; }
    static int to950(int hash) { Integer v = TO_950.get(hash); return v == null ? hash : v; }
}
""" % (len(rows), len({r.split(',')[0] for r in rows}), ','.join(rows)))
print('wrote %s: %d moved components' % (out.name, len(rows)))
