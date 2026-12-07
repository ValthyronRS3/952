#!/usr/bin/env python3
"""Layout audit for client->server packets.

Every place a client binary builds a packet starts with `lea reg,[rip+descriptor]`. From there the
writer is run with every unknown input (register, object field) replaced by a random tag, three
times with different tags. Each byte it puts in the packet is then recognised as one byte of one
tagged input with one of the four byte transforms (plain, +128, negated, 128-x).

That gives, for both client versions, the shape of the packet: which bytes belong to one value, in
what byte order, with what transform. Wire952's CLIENT_MAPS claims "950 byte i is 952 byte j, with
these transforms"; the claim is checked against the two shapes.

  python build952\\audit_senders.py            every opcode Wire952 translates
  python build952\\audit_senders.py 34 88      only these 950 opcodes, with the byte tables
"""
import json, random, re, struct, sys
from pathlib import Path
sys.path.insert(0, str(Path(__file__).resolve().parent))
import audit_layouts as A
from capstone import x86_const as X

ROOT = A.ROOT
OUT, OUTDATA = 0x7a00_0000, 0x7b00_0000
TR = {'plain': lambda v: v, '+128': lambda v: (v + 128) & 255, 'neg': lambda v: (-v) & 255, '128-': lambda v: (128 - v) & 255}
KIND = {0: 'plain', 1: '+128', 2: 'neg', 3: '128-'}


class Sender(A.Emu):
    def __init__(self, img, seed):
        self.rng = random.Random(seed)
        self.sources = {}          # key -> tag value
        self.order = []            # keys in first-use order
        self.ptrs = {}
        super().__init__(img, b'')
        self.mem = {}
        for name in ['rax', 'rcx', 'rdx', 'rbx', 'rbp', 'rsi', 'rdi'] + ['r%d' % i for i in range(8, 16)]:
            self.r[name] = 0x7700_0000_0000 + self.tag(('reg', name))
        self.r['rsp'] = A.STACK
        self.write(OUT + 0x18, 8, OUTDATA)
        self.write(OUT + 0x20, 8, 0)
        self.first_call = True
        self.follow = True

    def tag(self, key):
        v = self.sources.get(key)
        if v is None:
            v = self.rng.getrandbits(32)
            self.sources[key] = v
            self.order.append(key)
        return v

    def read(self, a, n):
        a &= A.M64
        if any((a + k) in self.mem for k in range(n)):
            return super().read(a, n)
        img = self.img
        for name, base, vs, ro, rs in img.secs:
            if base <= a < base + max(vs, rs):
                if name in ('.text', '.rdata'):
                    return super().read(a, n)
                break
        if n == 8:
            v = self.ptrs.get(a)
            if v is None:
                v = self.ptrs[a] = 0x7800_0000_0000 + 0x10000 * (len(self.ptrs) + 1)
        else:
            v = self.tag(('mem', a, n)) & ((1 << (8 * n)) - 1)
        self.write(a, n, v)
        return v

    def _record(self):
        rcx = self.r.get('rcx', 0)
        super()._record()
        if self.first_call:               # the packet allocator: hands back the buffer object
            self.first_call = False
            self.write(rcx + 8, 8, OUT)
            self.write(rcx, 8, OUT)
            self.r['rax'] = OUT

    def packet(self, size):
        n = self.read(OUT + 0x20, 8)
        n = size if size > 0 else min(n, 64)
        return [self.mem.get(OUTDATA + i) for i in range(n)]


def refs(img, target):
    t = img.d[img.text[3]:img.text[3] + img.text[4]]
    ta = img.text[1]
    out = []
    for rex in (b'\x48\x8d', b'\x4c\x8d'):
        i = -1
        while True:
            i = t.find(rex, i + 1)
            if i < 0:
                break
            if (t[i + 2] & 0xc7) == 0x05 and ta + i + 7 + struct.unpack_from('<i', t, i + 3)[0] == target:
                out.append(ta + i)
    return [r for r in sorted(out) if r > img.text[1] + 0x20000]


def starts(img, ref, descriptor):
    """Where to begin: at the reference itself, or, when the reference is a tiny "return the
    descriptor" stub, right after each call to the routine that contains it (rax = descriptor)."""
    ins = img.ins(ref)
    nxt = img.ins(ref + ins.size) if ins else None
    if not (nxt and nxt.mnemonic == 'ret'):
        return [(ref, None)]
    t = img.d[img.text[3]:img.text[3] + img.text[4]]
    ta = img.text[1]
    o = ref - ta
    while o > 0 and not (t[o - 1] == 0xcc and t[o] != 0xcc):
        o -= 1
        if ref - ta - o > 0x400:
            return []
    fn = ta + o
    out, i = [], -1
    while True:
        i = t.find(bytes([0xe8]), i + 1)
        if i < 0:
            break
        if ta + i + 5 + struct.unpack_from('<i', t, i + 1)[0] == fn:
            out.append((ta + i + 5, descriptor))
    return out


def shape(img, start, size, runs=7, rax=None):
    """Per packet byte: set of (source index, shift, transform) that explains it in every run."""
    cand = None
    reason = None
    for seed in range(runs):
        e = Sender(img, 1000 + seed)
        if rax is not None:
            e.r['rax'] = rax
        try:
            e.run(start, limit=6000)
        except A.Stop as why:
            reason = str(why)
        except Exception as why:
            reason = type(why).__name__
        pkt = e.packet(size)
        here = []
        for b in pkt:
            s = set()
            if b is not None:
                for idx, key in enumerate(e.order):
                    v = e.sources[key]
                    for sh in (0, 8, 16, 24):
                        for name, f in TR.items():
                            if f((v >> sh) & 255) == b:
                                s.add((idx, sh, name))
                    for bit in range(32):       # a one-bit flag (the run/ctrl modifier)
                        for name, f in TR.items():
                            if f((v >> bit) & 1) == b:
                                s.add((idx, 100 + bit, name))
            here.append((b is not None, s))
        if cand is None:
            cand = here
        else:
            cand = [(w0 and w1, s0 & s1) for (w0, s0), (w1, s1) in zip(cand, here)] if len(cand) == len(here) else None
            if cand is None:
                return None, 'packet length differs between runs'
    return cand, reason


def best(byte):
    written, s = byte
    if not written:
        return None
    whole = [x for x in s if x[1] < 100]
    if len(whole) == 1:
        return whole[0]
    if len(s) == 1:
        return next(iter(s))
    if not s:
        return ('const',)
    if all(x[1] >= 100 for x in s) and len({x[2] for x in s}) == 1:
        return (-1, 100, next(iter(s))[2])        # a one-bit flag; which bit is not pinned down
    return ('ambiguous', tuple(sorted(s)))


def client_maps():
    src = (ROOT / 'build952/src/com/rs/network/protocol/modern950/Wire952.java').read_text(encoding='utf-8')
    to950 = [int(x) for x in re.search(r'CLIENT_TO_950 = \{([^}]*)\}', src).group(1).split(',')]
    maps = {}
    for m in re.finditer(r'CLIENT_MAPS\[(\d+)\] = new int\[\]\[\]\{(.*?)\};', src):
        maps[int(m.group(1))] = [tuple(int(x) for x in t.split(',')) for t in re.findall(r'\{([^{}]*)\}', m.group(2))]
    return to950, maps


def describe(row):
    if row is None:
        return 'not written'
    if row[0] == 'const':
        return 'constant/unknown'
    if row[0] == 'ambiguous':
        return 'ambiguous'
    return ('flag %s' % row[2]) if row[1] >= 100 else 'v%d>>%d %s' % row


def main():
    to950, maps = client_maps()
    want = [int(x) for x in sys.argv[1:]]
    a, b = A.Image(950), A.Image(952)
    reg = {950: json.loads((ROOT / 'protocol-analysis/952/native950-registrars.json').read_text())[0],
           952: json.loads((ROOT / 'protocol-analysis/952/native952-registrars.json').read_text())[0]}
    size = {rev: {p['opcode']: p['size'] for p in reg[rev]['packets']} for rev in reg}
    base = {rev: int(reg[rev]['descriptorBaseVA'], 16) for rev in reg}
    for op952, op950 in enumerate(to950):
        if op950 < 0 or (want and op950 not in want):
            continue
        r950 = refs(a, base[950] + 16 * op950)
        r952 = refs(b, base[952] + 16 * op952)
        s950, s952 = size[950][op950], size[952][op952]
        head = '950:%d (size %d) <- 952:%d (size %d)' % (op950, s950, op952, s952)
        if s950 != s952 or s950 <= 0:
            print(head, '| SKIP: variable or different size')
            continue
        if not r950 or not r952:
            print(head, '| SKIP: sender not found (950 refs %d, 952 refs %d)' % (len(r950), len(r952)))
            continue
        e950 = [x for r in r950 for x in starts(a, r, base[950] + 16 * op950)]
        e952 = [x for r in r952 for x in starts(b, r, base[952] + 16 * op952)]
        r950, r952 = [x[0] for x in e950], [x[0] for x in e952]
        sh950 = [shape(a, r, s950, rax=d) for r, d in e950]
        sh952 = [shape(b, r, s952, rax=d) for r, d in e952]
        mapping = maps.get(op950) or [(i, 0, 0) for i in range(s950)]
        verdicts = []
        for (c950, why950), at950 in zip(sh950, r950):
            for (c952, why952), at952 in zip(sh952, r952):
                if c950 is None or c952 is None:
                    verdicts.append(('SKIP', 'unstable output', at950, at952, None, None))
                    continue
                rows950, rows952 = [best(x) for x in c950], [best(x) for x in c952]
                known = sum(1 for r in rows950 if r and len(r) == 3), sum(1 for r in rows952 if r and len(r) == 3)
                if known[0] < s950 or known[1] < s952:
                    verdicts.append(('PARTIAL', '950 knows %d/%d bytes, 952 %d/%d (%s / %s)' % (
                        known[0], s950, known[1], s952, why950, why952), at950, at952, rows950, rows952))
                problems, pair = [], {}
                for i, (src, t952, t950) in enumerate(mapping):
                    x, y = rows950[i], rows952[src] if src < len(rows952) else None
                    if not (x and y and len(x) == 3 and len(y) == 3):
                        continue
                    flag = x[1] >= 100 or y[1] >= 100
                    if flag and not (x[1] >= 100 and y[1] >= 100):
                        problems.append('950 byte %d and 952 byte %d: one is a flag, the other a value byte' % (i, src))
                        continue
                    if not flag and x[1] != y[1]:
                        problems.append('950 byte %d is bits %d.. but 952 byte %d is bits %d..' % (i, x[1], src, y[1]))
                    # what the map does to a 952 byte must equal what the two clients really do
                    INV = {'plain': 'plain', '+128': '+128', 'neg': 'neg', '128-': '128-'}
                    domain = [TR[y[2]](0), TR[y[2]](1)] if flag else range(256)   # the 952 bytes that can occur
                    claimed = [TR[KIND[t950]](TR[INV[KIND[t952]]](v)) for v in domain]
                    actual = [TR[x[2]](TR[INV[y[2]]](v)) for v in domain]
                    if claimed != actual:
                        problems.append('950 byte %d is "%s" and 952 byte %d is "%s", but the map converts "%s" to "%s"'
                                        % (i, x[2], src, y[2], KIND.get(t952), KIND.get(t950)))
                    if not flag and pair.setdefault(x[0], y[0]) != y[0]:
                        problems.append('950 value v%d is split over 952 values v%d and v%d' % (x[0], pair[x[0]], y[0]))
                if problems:
                    verdicts.append(('MISMATCH', '; '.join(problems), at950, at952, rows950, rows952))
                elif known[0] == s950 and known[1] == s952:
                    verdicts.append(('OK', '', at950, at952, rows950, rows952))
        kinds = [v[0] for v in verdicts]
        final = 'OK' if 'OK' in kinds and 'MISMATCH' not in kinds else 'MISMATCH' if 'MISMATCH' in kinds and 'OK' not in kinds else \
                'MIXED' if 'MISMATCH' in kinds else 'PARTIAL' if 'PARTIAL' in kinds else 'SKIP'
        note = ''
        part = [v for v in verdicts if v[0] == 'PARTIAL']
        if final == 'PARTIAL' and part:
            note = ' | ' + part[0][1].split(' (')[0]
        print(head, '|', final, '| senders 950 %d, 952 %d' % (len(r950), len(r952)) + note)
        for v in verdicts:
            if v[0] in ('MISMATCH',) or want:
                print('    %s 950@%x 952@%x %s' % (v[0], v[2], v[3], v[1]))
                if want and v[4]:
                    for i in range(s950):
                        print('      byte %2d  950 %-22s 952 %-22s' % (i, describe(v[4][i]), describe(v[5][i])))


if __name__ == '__main__':
    main()
