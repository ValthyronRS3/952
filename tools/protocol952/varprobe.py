"""Probe variable-length parsers with a chosen base payload (control bytes fixed), flipping only free bytes."""
import sys, json
import probe
from probe import run, classify, resolve, describe, binding, best_forcing


def layout_with_base(b, parser, base, free):
    """base: payload bytes; free: indexes that may be flipped (others are structural: lengths, terminators, type chars)."""
    n = len(base)
    probe.FOLLOW[0] = False
    flat0, pos0, err0 = run(b, parser, base)
    if err0 or pos0 != n:
        probe.FOLLOW[0] = True
        flat0, pos0, err0 = run(b, parser, base)
    keys = [k for k, _ in flat0]
    deps = {}
    for k in free:
        d = bytearray(base); d[k] ^= 0x5A
        if d[k] == 0: d[k] = 0x33
        flat1, _, _ = run(b, parser, bytes(d))
        if [x for x, _ in flat1] != keys:
            deps.setdefault('cf', []).append(k); continue
        for i, ((nm, v0), (_, v1)) in enumerate(zip(flat0, flat1)):
            if v0 != v1:
                deps.setdefault(i, []).append(k)
    fields, seen = [], set()
    for i, ks in sorted((x for x in deps.items() if x[0] != 'cf'), key=lambda x: x[0]):
        if tuple(ks) in seen: continue
        seen.add(tuple(ks))
        def get(data, i=i):
            # classify flips one byte over 0..255 starting from a zero buffer; rebase onto `base`
            return 0
        # rebased getter: vary byte k from base, other bytes fixed at base
        raw = []
        for k in ks:
            def getk(data, i=i, k=k):
                d = bytearray(base); d[k] = data[k]
                f, _, _ = run(b, parser, bytes(d))
                return f[i][1] if i < len(f) else 0
            um, kind = classify(getk, k, n)
            raw.append((k, um, kind))
        # resolve needs value at "all zero" of this field: emulate by zeroing the field bytes in base
        def getz(data, i=i, ks=ks):
            d = bytearray(base)
            for k in ks: d[k] = data[k]
            f, _, _ = run(b, parser, bytes(d))
            return f[i][1] if i < len(f) else 0
        parts = probe.resolve(getz, n, raw)
        fields.append(dict(sink=keys[i], bytes=parts))
    return dict(consumed=pos0, error=err0, fields=fields, cf=deps.get('cf', []), n=n)


def show(res):
    print('  consumed', res['consumed'], '/', res['n'], 'err', res['error'], 'cf', res['cf'])
    for f in res['fields']:
        print('   ', f['sink'], '=', describe(f))
