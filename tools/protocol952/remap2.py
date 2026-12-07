"""Field-shape matching remap (950 wire -> 952 wire) for fixed-size server packets."""
import json, sys, collections, difflib
from probe import layout, binding, KINDS
from emu import Stop

m = json.load(open('mapping_950_to_952.json'))


def cmp_transform(c950, c952):
    for name, f in KINDS.items():
        if f(c950 & 255) == c952 & 255:
            return name
    return None


def fields(L):
    """Unique fields in order of first use; drop strict subsets of a bigger field."""
    out = []
    for f in L['fields']:
        bs = [(k, (tuple(sh) if isinstance(sh, list) else sh), kind) for k, sh, kind in f['bytes'] if sh is not None]
        if not bs:
            continue
        ks = frozenset(k for k, _, _ in bs)
        cmpc = int(f['sink'][3:], 16) if f['sink'].startswith('cmp') else None
        out.append(dict(ks=ks, bytes=bs, cmp=cmpc, sink=f['sink']))
    res = []
    for f in out:
        if any(f['ks'] < g['ks'] for g in out):
            continue
        if any(f['ks'] == g['ks'] for g in res):
            continue
        res.append(f)
    return res


def shape(f):
    return tuple(sorted((sh if isinstance(sh, int) else (99, str(sh))) if not isinstance(sh, int) else (sh, '') for _, sh, _ in f['bytes']))


def remap(o, n, size):
    L = {b: layout(b, binding(b, op)['parser'], size) for b, op in ((950, o), (952, n))}
    for b in L:
        if L[b]['error'] or L[b]['consumed'] != size:
            return dict(status='emu-fail', detail={b: (L[b]['error'], L[b]['consumed']) for b in L})
    F = {b: fields(L[b]) for b in L}
    sm = difflib.SequenceMatcher(None, [shape(f) for f in F[950]], [shape(f) for f in F[952]], autojunk=False)
    perm, notes = {}, []
    pairs = []
    ua, ub = set(range(len(F[950]))), set(range(len(F[952])))
    for blk in sm.get_matching_blocks():
        for i in range(blk.size):
            pairs.append((blk.a + i, blk.b + i)); ua.discard(blk.a + i); ub.discard(blk.b + i)
    # leftovers: pair fields whose shape is unique among the leftovers on both sides
    for i in sorted(ua):
        cands = [j for j in ub if shape(F[952][j]) == shape(F[950][i])]
        same950 = [x for x in ua if shape(F[950][x]) == shape(F[950][i])]
        if len(cands) == 1 and len(same950) == 1:
            pairs.append((i, cands[0])); ub.discard(cands[0])
    # last resort: exactly one single-byte field left on each side (same byte, used whole vs as bit-fields)
    la = [i for i in ua if len(F[950][i]['bytes']) == 1 and all(i != p[0] for p in pairs)]
    lb = [j for j in ub if len(F[952][j]['bytes']) == 1]
    if len(la) == 1 and len(lb) == 1:
        pairs.append((la[0], lb[0]))
        notes.append('single-byte leftover paired (bit-field vs whole byte)')
    for ia, ib in pairs:
        if True:
            a, c = F[950][ia], F[952][ib]
            by950 = {sh: (k, kind) for k, sh, kind in a['bytes']}
            single = len(a['bytes']) == 1 and len(c['bytes']) == 1
            for k, sh, kind in c['bytes']:
                if sh in by950: k0, kind0 = by950[sh]
                elif single: k0, kind0 = a['bytes'][0][0], a['bytes'][0][2]
                else: continue
                if a['cmp'] is not None and c['cmp'] is not None:
                    t = cmp_transform(a['cmp'], c['cmp'])
                    if t is None:
                        notes.append(f'cmp {a["cmp"]:#x}/{c["cmp"]:#x}')
                        continue
                    kind0, kind = '', t
                if k in perm and perm[k][0] != k0:
                    notes.append(f'conflict b{k}')
                perm.setdefault(k, (k0, kind0, kind))
    used950 = {v[0] for v in perm.values()}
    read950 = set().union(*[f['ks'] for f in F[950]]) if F[950] else set()
    read952 = set().union(*[f['ks'] for f in F[952]]) if F[952] else set()
    unread950 = sorted(set(range(size)) - read950)
    unread952 = sorted(set(range(size)) - read952)
    # unread bytes carry nothing the client uses: pair them in order
    for k952, k950 in zip(unread952, unread950):
        perm.setdefault(k952, (k950, 'unread', 'unread'))
    complete = sorted(perm) == list(range(size)) and len({v[0] for v in perm.values()}) == size
    identity = complete and all(v[0] == k and v[1] in (v[2], 'unread') for k, v in perm.items())
    hard = [x for x in notes if not x.startswith('single-byte leftover')]
    return dict(status='ok' if complete and not hard else 'partial', identity=identity,
                perm={k: list(v) for k, v in sorted(perm.items())}, notes=notes,
                fields950=len(F[950]), fields952=len(F[952]),
                unmapped952=[k for k in range(size) if k not in perm])


if __name__ == '__main__':
    out, stats = {}, collections.Counter()
    for r in m['server']['rows']:
        o, n, size = r['op950'], r['op952'], r['size']
        if n is None or size <= 0 or r['confidence'] != 'high':
            continue
        try:
            res = remap(o, n, size)
        except Exception as e:
            res = dict(status='emu-fail', detail=repr(e)[:200])
        out[o] = dict(op952=n, size=size, **res)
        stats[(res['status'], res.get('identity'))] += 1
    json.dump(out, open('remap_server_fixed.json', 'w'), indent=1)
    print(stats)
