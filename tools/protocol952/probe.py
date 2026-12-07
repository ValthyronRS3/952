"""Infer the wire layout of a fixed-size packet parser by concrete emulation + byte probing."""
import random, json, pickle, sys
import prot_server as ps
from emu import Machine, Stop, load_code

C = '/mnt/user-data/uploads/ValthyronRS3/OpenNXT/data/clients'
_img = {}
_bind = None


def img(b):
    if b not in _img:
        _img[b] = ps.Image(f'{C}/{b}/win64/original/rs2client.exe')
    return _img[b]


def binding(b, op):
    global _bind
    if _bind is None:
        _bind = pickle.load(open('bind.pkl', 'rb'))
    return _bind[b][op]


_code = {}


_chunks = {}


def chunk(b, addr):
    key = (b, addr)
    if key not in _chunks:
        f = img(b).func(addr)
        lo, hi = (f if f else (addr, addr + 0x400))
        if not f:
            lo = addr
        _chunks[key] = load_code(img(b), lo, hi)
    return _chunks[key]


def code_for(b, start):
    key = (b, start)
    if key not in _code:
        _code[key] = dict(chunk(b, start))
    return _code[key]


FOLLOW = [False]
_st = {}


def _starts(b):
    if b not in _st:
        _st[b] = set(img(b).starts) - img(b).chained
    return _st[b]


def run(b, parser, data, forced=None, want_branches=False):
    code = code_for(b, parser)
    m = Machine(dict(code), data, loader=lambda a: chunk(b, a), image=(img(b).secs, img(b).data), forced=forced)
    m.follow_buffer = FOLLOW[0]
    st = _starts(b)
    m.is_func_start = lambda a: a in st
    try:
        m.run(parser)
        err = None
    except Stop as e:
        err = str(e)
    # value sinks: stores and call args; keep comparable tuples
    flat = []
    for s in m.sinks:
        if s[0] == 'call':
            for i, v in enumerate(s[2]):
                flat.append((f'call{s[1]}.a{i}', v))
        elif s[0] == 'store':
            flat.append((f'store[{s[1]}]', s[2]))
        elif s[0] == 'load':
            flat.append(('load', s[2]))
        else:
            flat.append((f'cmp{s[1]}', s[2]))
    m.track_loads = False
    pos = m.rd(0x2000_0000_0000 + 0x18, 64)
    if want_branches:
        return flat, pos, err, m.branches
    return flat, pos, err


KINDS = {'': lambda v: v, '+128': lambda v: (v + 128) & 255, '128-': lambda v: (128 - v) & 255, 'neg': lambda v: (-v) & 255}


def classify(get, k, n):
    """Find (shift, transform) of byte k in a sink value: value(v)-value(0) == u*(T(v)-T(0)) mod 2^32 or 2^64.
    u is 2^shift for packed fields, or 2^shift*stride for table indexes (then shift is ('x', u))."""
    def at(v):
        d = bytearray(n); d[k] = v
        return get(bytes(d))
    probes = (1, 2, 7, 100, 127, 128, 200, 255)
    b0 = at(0)
    D = {v: at(v) - b0 for v in probes}
    for M in (1 << 32, 1 << 64):
        for name, f in KINDS.items():
            T = {v: f(v) - f(0) for v in probes}
            u = (D[1] * pow(T[1] % M, -1, M)) % M
            if u == 0:
                continue
            if all((u * T[v] - D[v]) % M == 0 for v in probes):
                return (u, M), name
    # bit-field use of a transformed byte: sink = U * ((T(v) >> s) & (2^w-1)) + C
    allv = list(range(256))
    vals = {v: at(v) for v in allv}
    for M in (1 << 32, 1 << 64):
        for name, f in KINDS.items():
            for w in range(1, 8):
                for s in range(0, 8 - w + 1):
                    x = {v: (f(v) >> s) & ((1 << w) - 1) for v in allv}
                    v1 = next((v for v in allv if x[v] == 1), None)
                    v0 = next((v for v in allv if x[v] == 0), None)
                    if v1 is None or v0 is None:
                        continue
                    U = (vals[v1] - vals[v0]) % M
                    if U and all((vals[v] - vals[v0] - U * x[v]) % M == 0 for v in allv):
                        return ('bits', s, w, U, M), name
    return None, None


def coverage(b, parser, n, base, forced):
    flat0, pos0, err0 = run(b, parser, base, forced)
    if err0 or pos0 != n:
        return -1
    hit = set()
    for k in range(n):
        d = bytearray(base); d[k] ^= 0x5A
        flat1, _, _ = run(b, parser, bytes(d), forced)
        if [x for x, _ in flat1] != [x for x, _ in flat0] or any(a != c for (_, a), (_, c) in zip(flat0, flat1)):
            hit.add(k)
    return len(hit)


def best_forcing(b, parser, n, base):
    best, bestcov = {}, coverage(b, parser, n, base, {})
    if bestcov == n:
        return best
    _, _, _, br = run(b, parser, base, {}, want_branches=True)
    seen = []
    for ip in br:
        if ip not in seen:
            seen.append(ip)
    for ip in seen[:12]:
        for val in (True, False):
            f = dict(best); f[ip] = val
            c = coverage(b, parser, n, base, f)
            if c > bestcov:
                best, bestcov = f, c
        if bestcov == n:
            break
    return best


def layout(b, parser, n, seed=1):
    FOLLOW[0] = False
    res = layout1(b, parser, n, seed)
    if res['error'] or res['consumed'] != n:
        FOLLOW[0] = True
        try:
            res2 = layout1(b, parser, n, seed)
        finally:
            FOLLOW[0] = False
        if not res2['error'] and res2['consumed'] == n:
            res2['followedHelpers'] = True
            return res2
    return res


def layout1(b, parser, n, seed=1):
    rnd = random.Random(seed)
    base = bytes(rnd.randrange(256) for _ in range(n))
    for attempt in range(24):
        cand = bytes(rnd.randrange(256) for _ in range(n)) if attempt else base
        if attempt in (1, 2):
            cand = bytes([attempt - 1] * n)     # all zero, all one
        _, pos, err = run(b, parser, cand)
        if pos == n and not err:
            base = cand
            break
    forced = best_forcing(b, parser, n, base)
    _run = run
    def run_f(bb, pp, dd):
        return _run(bb, pp, dd, forced)
    globals()['run'] = run_f
    try:
        return _layout(b, parser, n, base, forced)
    finally:
        globals()['run'] = _run


def _layout(b, parser, n, base, forced):
    flat0, pos0, err0 = run(b, parser, base)
    keys = [k for k, _ in flat0]
    deps = {}
    for k in range(n):
        d = bytearray(base); d[k] ^= 0x5A
        flat1, _, err1 = run(b, parser, bytes(d))
        if [x for x, _ in flat1] != keys:
            deps.setdefault('__controlflow__', []).append(k)
            continue
        for i, ((name, v0), (_, v1)) in enumerate(zip(flat0, flat1)):
            if v0 != v1:
                deps.setdefault(i, []).append(k)
    fields = []
    seen = set()
    for i, ks in sorted((x for x in deps.items() if x[0] != '__controlflow__'), key=lambda x: x[0]):
        sig = tuple(ks)
        if sig in seen:
            continue
        seen.add(sig)
        name = keys[i]
        def get(data, i=i):
            flat, _, _ = run(b, parser, data)
            return flat[i][1] if i < len(flat) else 0
        raw = []
        for k in ks:
            um, kind = classify(get, k, n)
            raw.append((k, um, kind))
        parts = resolve(get, n, raw)
        fields.append(dict(sink=name, sinkIndex=i, bytes=parts))
    return dict(consumed=pos0, error=err0, fields=fields, controlflowBytes=deps.get('__controlflow__', []),
                forced={hex(k): v for k, v in forced.items()})


PARTNER = {'': '+128', '+128': '', 'neg': '128-', '128-': 'neg'}
F0 = {('', False): 0, ('+128', True): -128, ('+128', False): 128, ('', True): 0,
      ('neg', False): 0, ('128-', True): -128, ('128-', False): 128, ('neg', True): 0}


def resolve(get, n, raw):
    """Pick, per byte, between a transform and its sign-extended partner using the all-zero value."""
    import itertools
    known = [(k, um, kind) for k, um, kind in raw if um is not None and um[0] != 'bits']
    out = [(k, None, None) for k, um, kind in raw if um is None]
    out += [(k, ('bits', um[1], um[2]), kind) for k, um, kind in raw if um is not None and um[0] == 'bits']
    if not known:
        return out
    M = max(um[1] for _, um, _ in known)
    v0 = get(bytes(n)) % M
    opts = [[(kind, False), (PARTNER[kind], True)] for _, _, kind in known]
    choice = None
    for combo in itertools.product(*opts):
        pred = sum(um[0] * F0[c] for (_, um, _), c in zip(known, combo)) % M
        if pred == v0:
            # prefer unsigned for low bytes: first match in product order already does
            choice = combo
            break
    if choice is None:
        choice = [o[0] for o in opts]
    for (k, (u, m), _), (kind, signed) in zip(known, choice):
        sh = u.bit_length() - 1 if u & (u - 1) == 0 else ('x', u)
        out.append((k, sh, kind))
    return out


def describe(field):
    ps_ = sorted(field['bytes'], key=lambda x: -(x[1] if isinstance(x[1], int) else -1))
    return ' '.join(f"b{k}{'' if kind == '' else '(' + str(kind) + ')'}<<{sh}" for k, sh, kind in ps_)


if __name__ == '__main__':
    b, op, n = int(sys.argv[1]), int(sys.argv[2]), int(sys.argv[3])
    p = binding(b, op)['parser']
    res = layout(b, p, n)
    print('consumed', res['consumed'], 'error', res['error'], 'cf', res['controlflowBytes'])
    for f in res['fields']:
        print(' ', f['sink'], '=', describe(f))
