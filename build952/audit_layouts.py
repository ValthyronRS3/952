#!/usr/bin/env python3
"""Layout audit for server->client packets.

For every 950 server opcode that Wire952 translates, the 950 client's parser is run on a random 950
payload and the 952 client's parser on the bytes Wire952 produced from it. Both parsers end in a call
to the same internal routine, so the arguments of that first call must be equal. A difference means
the translation delivers a different value to the 952 client than the 950 client would have read.

The parsers are executed by a small x86-64 interpreter (capstone only); a parser using an instruction
it does not know, or calling a helper before it has read the payload, is reported as not checked.

  python build952\\audit_layouts.py emit   > temp\\audit-probes.txt      (opcode + hex payload lines)
  java ... com.rs.tools.Wire952Probe < temp\\audit-probes.txt > temp\\audit-wire.txt
  python build952\\audit_layouts.py check temp\\audit-wire.txt
  python build952\\audit_layouts.py fields 950|952 <opcode>              (per-byte field map)
"""
import json, random, struct, sys
from pathlib import Path
import capstone
from capstone import x86_const as X

ROOT = Path(__file__).resolve().parents[1]
EXE = {950: ROOT / 'client/rs2client.exe',
       952: ROOT / 'OpenNXT/data/clients/952/win64/original/rs2client.exe'}
REG = {950: 'native950-registrars.json', 952: 'native952-registrars.json'}
M64 = (1 << 64) - 1
BUF, DATA, STACK, THIS, FAKE = 0x7000_0000, 0x7100_0000, 0x7300_0000, 0x7400_0000, 0x7500_0000
RETURN = 0xdead0000
DEEP = False


class Stop(Exception):
    pass


class Image:
    def __init__(self, rev):
        self.rev = rev
        d = self.d = EXE[rev].read_bytes()
        pe = struct.unpack_from('<I', d, 0x3c)[0]
        nsec = struct.unpack_from('<H', d, pe + 6)[0]
        opt = struct.unpack_from('<H', d, pe + 20)[0]
        self.base = struct.unpack_from('<Q', d, pe + 24 + 24)[0]
        self.secs = []
        for i in range(nsec):
            o = pe + 24 + opt + 40 * i
            name = d[o:o + 8].rstrip(b'\0').decode()
            vs, va, rs, ro = struct.unpack_from('<IIII', d, o + 8)
            self.secs.append((name, self.base + va, vs, ro, rs))
        self.text = next(s for s in self.secs if s[0] == '.text')
        self.md = capstone.Cs(capstone.CS_ARCH_X86, capstone.CS_MODE_64)
        self.md.detail = True
        reg = json.loads((ROOT / 'protocol-analysis/952' / REG[rev]).read_text())[1]
        self.dbase = int(reg['descriptorBaseVA'], 16)
        self.stride = reg['stride']
        self.count = reg['count']
        self.sizes = {p['opcode']: p['size'] for p in reg['packets']}
        self.parsers = self._parsers()
        self.cache = {}

    def rd(self, va, n):
        for name, a, vs, ro, rs in self.secs:
            if a <= va < a + max(vs, rs):
                o = va - a
                chunk = self.d[ro + o:ro + min(o + n, rs)] if o < rs else b''
                return chunk + b'\0' * (n - len(chunk))
        return None

    def _parsers(self):
        """descriptor+0x10 is handed to a binder as `lea rdx,[rip+x]`, right after the std::function
        object's vtable was loaded with `lea rax,[rip+y]`; vtable slot 2 is the parser."""
        t = self.d[self.text[3]:self.text[3] + self.text[4]]
        ta = self.text[1]
        out, i = {}, -1
        lo, hi = self.dbase, self.dbase + self.stride * self.count
        while True:
            i = t.find(b'\x48\x8d\x15', i + 1)
            if i < 0:
                break
            tgt = ta + i + 7 + struct.unpack_from('<i', t, i + 3)[0]
            if not (lo <= tgt < hi) or (tgt - lo) % self.stride != 0x10:
                continue
            op = (tgt - lo) // self.stride
            j = t.rfind(b'\x48\x8d\x05', max(0, i - 64), i)
            if j < 0:
                continue
            vt = ta + j + 7 + struct.unpack_from('<i', t, j + 3)[0]
            raw = self.rd(vt, 24)
            if raw is None:
                continue
            fn = struct.unpack('<3Q', raw)[2]
            if ta <= fn < ta + self.text[4]:
                out.setdefault(op, fn)
        return out

    def ins(self, va):
        got = self.cache.get(va)
        if got is None:
            raw = self.rd(va, 16) if self.text[1] <= va < self.text[1] + self.text[4] else None
            got = next(self.md.disasm(raw, va, 1), None) if raw else None
            self.cache[va] = got
        return got


CC = {'o': lambda f: f['of'], 'no': lambda f: not f['of'], 'b': lambda f: f['cf'], 'ae': lambda f: not f['cf'],
      'e': lambda f: f['zf'], 'ne': lambda f: not f['zf'], 'be': lambda f: f['cf'] or f['zf'],
      'a': lambda f: not f['cf'] and not f['zf'], 's': lambda f: f['sf'], 'ns': lambda f: not f['sf'],
      'l': lambda f: f['sf'] != f['of'], 'ge': lambda f: f['sf'] == f['of'],
      'le': lambda f: f['zf'] or f['sf'] != f['of'], 'g': lambda f: not f['zf'] and f['sf'] == f['of'],
      'p': lambda f: False, 'np': lambda f: True}
ALIAS = {'z': 'e', 'nz': 'ne', 'c': 'b', 'nc': 'ae', 'nae': 'b', 'nb': 'ae', 'na': 'be', 'nbe': 'a',
         'nge': 'l', 'nl': 'ge', 'ng': 'le', 'nle': 'g'}


class Emu:
    def __init__(self, img, payload):
        self.img = img
        self.mem = {}
        self.r = {}
        self.f = dict(zf=False, cf=False, sf=False, of=False)
        self.payload = payload
        self.obs = []
        self.calls = 0
        self.wq(BUF + 0x10, DATA)
        self.wq(BUF + 0x18, 0)
        self.wq(BUF + 0x8, DATA)
        self.wq(BUF + 0x20, len(payload))
        for i, b in enumerate(payload):
            self.mem[DATA + i] = b
        self.setreg(X.X86_REG_RSP, STACK)
        self.setreg(X.X86_REG_RCX, THIS)
        self.setreg(X.X86_REG_RDX, BUF)

    # --- memory
    def read(self, a, n):
        a &= M64
        if n == 8 and 0x7400_0000 <= a < 0x7800_0000 and a not in self.mem:
            return 0x7600_0000 + ((a * 16) & 0xffff00)   # an unknown object field: a non-null pointer
        v = 0
        for k in range(n):
            b = self.mem.get(a + k)
            if b is None:
                raw = self.img.rd(a + k, 1) if a >= self.img.base else None
                b = raw[0] if raw else 0
            v |= b << (8 * k)
        return v

    def write(self, a, n, v):
        a &= M64
        for k in range(n):
            self.mem[a + k] = (v >> (8 * k)) & 255

    def wq(self, a, v):
        self.write(a, 8, v)

    # --- registers (capstone ids -> 64-bit parent, size, shift)
    def _reg(self, rid):
        name = self.img.md.reg_name(rid)
        info = REGMAP.get(name)
        if info is None:
            raise Stop('register ' + name)
        return info

    def getreg(self, rid):
        parent, size, shift = self._reg(rid)
        return (self.r.get(parent, 0) >> shift) & ((1 << (8 * size)) - 1)

    def setreg(self, rid, v):
        parent, size, shift = self._reg(rid)
        if size == 8:
            self.r[parent] = v & M64
        elif size == 4:
            self.r[parent] = v & 0xffffffff
        else:
            mask = ((1 << (8 * size)) - 1) << shift
            self.r[parent] = (self.r.get(parent, 0) & ~mask) | ((v << shift) & mask)

    def ea(self, ins, op):
        m = op.mem
        a = m.disp
        if m.base:
            a += ins.address + ins.size if m.base == X.X86_REG_RIP else self.getreg(m.base)
        if m.index:
            a += self.getreg(m.index) * m.scale
        return a & M64

    def get(self, ins, op):
        if op.type == X.X86_OP_REG:
            return self.getreg(op.reg)
        if op.type == X.X86_OP_IMM:
            return op.imm & ((1 << (8 * op.size)) - 1)
        return self.read(self.ea(ins, op), op.size)

    def put(self, ins, op, v):
        if op.type == X.X86_OP_REG:
            self.setreg(op.reg, v)
        else:
            a = self.ea(ins, op)
            self.write(a, op.size, v)
            if not (STACK - 0x20000 <= a < STACK + 0x1000) and not (BUF <= a < BUF + 0x100):
                self.obs.append(v & ((1 << (8 * op.size)) - 1) & 0xffffffff)

    def flags(self, res, size, cf=False, of=False):
        bits = 8 * size
        res &= (1 << bits) - 1
        self.f = dict(zf=res == 0, sf=bool(res >> (bits - 1)), cf=cf, of=of)
        return res

    def _hasbuf(self):
        return BUF in (self.r.get('rcx', 0), self.r.get('rdx', 0), self.r.get('r8', 0), self.r.get('r9', 0))

    def _record(self):
        sp = self.getreg(X.X86_REG_RSP)
        a = [self.r.get('rdx', 0), self.r.get('r8', 0), self.r.get('r9', 0)]
        a += [self.read(sp + 0x20 + 8 * k, 8) for k in range(4)]
        if DEEP:  # values handed over in a stack structure or in rcx
            a += [self.r.get('rcx', 0)] + [self.read(sp + 0x40 + 4 * k, 4) for k in range(48)]
        self.obs += [v & 0xffffffff for v in a]
        self.calls += 1
        self.r['rax'] = FAKE
        for scratch in ('rcx', 'rdx', 'r8', 'r9', 'r10', 'r11'):
            self.r[scratch] = 0

    def _ret(self):
        sp = self.getreg(X.X86_REG_RSP)
        self.setreg(X.X86_REG_RSP, sp + 8)
        return self.read(sp, 8)

    def run(self, entry, limit=20000):
        """Runs the parser to its return. A call that is handed the packet buffer is a read helper and
        is executed; any other call is an output: its arguments are recorded and it returns a dummy."""
        pc = entry
        self.wq(STACK, RETURN)
        frames = [entry]
        for _ in range(limit):
            if pc == RETURN:
                return ('ret', None, pc)
            ins = self.img.ins(pc)
            if ins is None:
                raise Stop('undecodable at %x' % pc)
            nxt = pc + ins.size
            mn = ins.mnemonic
            ops = ins.operands
            if mn == 'call':
                tgt = ops[0].imm if ops[0].type == X.X86_OP_IMM else None
                if tgt is not None and self._hasbuf() and len(frames) < 6:
                    sp = (self.getreg(X.X86_REG_RSP) - 8) & M64
                    self.setreg(X.X86_REG_RSP, sp)
                    self.wq(sp, nxt)
                    frames.append(tgt)
                    pc = tgt
                else:
                    self._record()
                    pc = nxt
                continue
            if mn == 'ret':
                pc = self._ret()
                if len(frames) > 1:
                    frames.pop()
                continue
            if mn == 'int3':
                raise Stop('int3')
            if mn == 'jmp':
                tgt = ops[0].imm if ops[0].type == X.X86_OP_IMM else None
                if tgt is not None and (getattr(self, 'follow', False) or frames[-1] - 0x40 <= tgt < frames[-1] + 0x1800):
                    pc = tgt
                    continue
                if tgt is not None and self._hasbuf() and len(frames) < 6:
                    frames[-1] = tgt
                    pc = tgt
                    continue
                self._record()
                pc = self._ret()
                if len(frames) > 1:
                    frames.pop()
                continue
            if mn[0] == 'j':
                cc = ALIAS.get(mn[1:], mn[1:])
                if cc not in CC:
                    raise Stop(mn)
                pc = ops[0].imm if CC[cc](self.f) else nxt
                continue
            if mn.startswith('cmov'):
                cc = ALIAS.get(mn[4:], mn[4:])
                v = self.get(ins, ops[1])
                if CC[cc](self.f):
                    self.put(ins, ops[0], v)
                elif ops[0].size == 4:
                    self.put(ins, ops[0], self.get(ins, ops[0]))
            elif mn.startswith('set') and len(ops) == 1:
                cc = ALIAS.get(mn[3:], mn[3:])
                self.put(ins, ops[0], 1 if CC[cc](self.f) else 0)
            elif mn in ('mov', 'movzx', 'movabs'):
                self.put(ins, ops[0], self.get(ins, ops[1]))
            elif mn in ('movsx', 'movsxd'):
                v = self.get(ins, ops[1])
                b = 8 * ops[1].size
                if v >> (b - 1):
                    v -= 1 << b
                self.put(ins, ops[0], v & ((1 << (8 * ops[0].size)) - 1))
            elif mn == 'lea':
                self.put(ins, ops[0], self.ea(ins, ops[1]) & ((1 << (8 * ops[0].size)) - 1))
            elif mn in ('add', 'sub', 'cmp', 'and', 'or', 'xor', 'test', 'adc', 'sbb'):
                size = ops[0].size
                bits = 8 * size
                mask = (1 << bits) - 1
                a = self.get(ins, ops[0])
                b = self.get(ins, ops[1]) & mask
                if ops[1].type == X.X86_OP_IMM:
                    b = ops[1].imm & mask
                if mn in ('add', 'adc'):
                    c = self.f['cf'] if mn == 'adc' else 0
                    res = a + b + c
                    sa, sb, sr = a >> (bits - 1), b >> (bits - 1), (res >> (bits - 1)) & 1
                    res = self.flags(res, size, cf=res > mask, of=(sa == sb and sr != sa))
                elif mn in ('sub', 'cmp', 'sbb'):
                    c = self.f['cf'] if mn == 'sbb' else 0
                    res = a - b - c
                    sa, sb, sr = a >> (bits - 1), b >> (bits - 1), ((res & mask) >> (bits - 1)) & 1
                    res = self.flags(res, size, cf=a < b + c, of=(sa != sb and sr != sa))
                else:
                    res = a & b if mn in ('and', 'test') else a | b if mn == 'or' else a ^ b
                    res = self.flags(res, size)
                if mn not in ('cmp', 'test'):
                    self.put(ins, ops[0], res)
            elif mn in ('shl', 'sal', 'shr', 'sar', 'rol', 'ror'):
                size = ops[0].size
                bits = 8 * size
                mask = (1 << bits) - 1
                a = self.get(ins, ops[0])
                n = (self.get(ins, ops[1]) if len(ops) > 1 else 1) & (63 if size == 8 else 31)
                if mn in ('shl', 'sal'):
                    res = (a << n) & mask
                elif mn == 'shr':
                    res = a >> n
                elif mn == 'sar':
                    res = ((a - (1 << bits) if a >> (bits - 1) else a) >> n) & mask
                else:
                    n %= bits
                    res = ((a << n) | (a >> (bits - n))) & mask if mn == 'rol' else ((a >> n) | (a << (bits - n))) & mask
                if mn not in ('rol', 'ror') and n:
                    self.flags(res, size)
                self.put(ins, ops[0], res)
            elif mn in ('inc', 'dec', 'neg', 'not'):
                size = ops[0].size
                mask = (1 << (8 * size)) - 1
                a = self.get(ins, ops[0])
                res = (a + 1 if mn == 'inc' else a - 1 if mn == 'dec' else -a if mn == 'neg' else ~a) & mask
                if mn != 'not':
                    cf = self.f['cf'] if mn != 'neg' else a != 0
                    self.flags(res, size, cf=cf)
                self.put(ins, ops[0], res)
            elif mn == 'imul' and len(ops) >= 2:
                size = ops[0].size
                bits = 8 * size
                def sg(v):
                    return v - (1 << bits) if v >> (bits - 1) else v
                a = sg(self.get(ins, ops[1] if len(ops) == 3 else ops[0]))
                b = sg(self.get(ins, ops[2] if len(ops) == 3 else ops[1]) & ((1 << bits) - 1))
                self.put(ins, ops[0], (a * b) & ((1 << bits) - 1))
            elif mn in ('bt', 'btr', 'bts'):
                v = self.get(ins, ops[0])
                n = self.get(ins, ops[1]) % (8 * ops[0].size)
                self.f['cf'] = bool((v >> n) & 1)
                if mn != 'bt':
                    self.put(ins, ops[0], v & ~(1 << n) if mn == 'btr' else v | (1 << n))
            elif mn == 'bswap':
                size = ops[0].size
                self.put(ins, ops[0], int.from_bytes(self.get(ins, ops[0]).to_bytes(size, 'little'), 'big'))
            elif mn == 'push':
                sp = (self.getreg(X.X86_REG_RSP) - 8) & M64
                self.setreg(X.X86_REG_RSP, sp)
                self.wq(sp, self.get(ins, ops[0]))
            elif mn == 'pop':
                sp = self.getreg(X.X86_REG_RSP)
                self.put(ins, ops[0], self.read(sp, 8))
                self.setreg(X.X86_REG_RSP, sp + 8)
            elif mn == 'xchg':
                a, b = self.get(ins, ops[0]), self.get(ins, ops[1])
                self.put(ins, ops[0], b)
                self.put(ins, ops[1], a)
            elif mn in ('cdqe', 'cwde'):
                if mn == 'cdqe':
                    v = self.getreg(X.X86_REG_EAX)
                    self.setreg(X.X86_REG_RAX, v | (0xffffffff00000000 if v >> 31 else 0))
                else:
                    v = self.getreg(X.X86_REG_AX)
                    self.setreg(X.X86_REG_EAX, v | (0xffff0000 if v >> 15 else 0))
            elif mn in ('nop', 'movaps', 'movups', 'movdqa', 'movdqu', 'movss', 'movsd', 'xorps', 'pxor',
                        'movq', 'movd', 'endbr64', 'prefetchw', 'cvtsi2ss', 'cvtsi2sd', 'mulss', 'divss',
                        'addss', 'subss', 'cvtdq2ps', 'unpcklps', 'shufps', 'movlhps', 'punpckldq', 'cvtps2pd',
                        'movdqa', 'lock inc', 'lock dec'):
                if mn.startswith('lock'):
                    pass
                self.xmm = True
            else:
                raise Stop(mn + ' ' + ins.op_str)
            pc = nxt
        raise Stop('step limit')


REGMAP = {}
for i, n in enumerate(['rax', 'rcx', 'rdx', 'rbx', 'rsp', 'rbp', 'rsi', 'rdi']):
    e = 'e' + n[1:]
    w = n[1:]
    REGMAP[n] = (n, 8, 0)
    REGMAP[e] = (n, 4, 0)
    REGMAP[w] = (n, 2, 0)
    if n in ('rax', 'rcx', 'rdx', 'rbx'):
        REGMAP[n[1] + 'l'] = (n, 1, 0)
        REGMAP[n[1] + 'h'] = (n, 1, 8)
    else:
        REGMAP[w + 'l'] = (n, 1, 0)
for i in range(8, 16):
    n = 'r%d' % i
    REGMAP[n] = (n, 8, 0)
    REGMAP[n + 'd'] = (n, 4, 0)
    REGMAP[n + 'w'] = (n, 2, 0)
    REGMAP[n + 'b'] = (n, 1, 0)


def parse(img, op, payload):
    """Runs one parser. Returns (status, consumed, args) where status is 'ok' or a reason."""
    fn = img.parsers.get(op)
    if fn is None:
        return ('no parser found', 0, None)
    e = Emu(img, payload)
    try:
        kind, tgt, pc = e.run(fn)
    except Stop as why:
        return ('interpreter: %s' % why, 0, None)
    except Exception as why:
        return ('interpreter error: %s' % type(why).__name__, 0, None)
    pos = e.read(BUF + 0x18, 8)
    return ('ok', pos, e.obs)


def fields(img, op, size):
    """Per payload byte: which output value it reaches, at what shift, with what transform."""
    base = parse(img, op, bytes(size))
    if base[0] != 'ok':
        return base[0]
    out = []
    for i in range(size):
        one = bytearray(size)
        one[i] = 1
        got = parse(img, op, bytes(one))
        hit = []
        if got[0] == 'ok' and len(got[2]) == len(base[2]):
            for a, (v0, v1) in enumerate(zip(base[2], got[2])):
                if v0 == v1:
                    continue
                x = v0 ^ v1
                s = (x & -x).bit_length() - 1
                b0, b1 = (v0 >> s) & 255, (v1 >> s) & 255
                t = {(0, 1): 'plain', (128, 129): '+128', (0, 255): 'neg', (128, 127): '128-'}.get((b0, b1), '?%d,%d' % (b0, b1))
                hit.append('out%d<<%d %s' % (a, s, t))
        elif got[0] == 'ok':
            hit.append('changes control flow')
        out.append((i, hit))
    return (base[1], out)


def probes(img950):
    random.seed(952)
    out = []
    for op in sorted(img950.parsers):
        size = img950.sizes.get(op)
        if size is None or size <= 0:
            continue
        for _ in range(6):
            out.append((op, bytes(random.randrange(256) for _ in range(size))))
    return out


def main():
    cmd = sys.argv[1]
    if cmd == 'emit':
        for op, p in probes(Image(950)):
            print(op, p.hex())
        return
    if cmd == 'fields':
        global DEEP
        DEEP = len(sys.argv) > 4
        img = Image(int(sys.argv[2]))
        op = int(sys.argv[3])
        size = img.sizes[op] if img.sizes[op] > 0 else 16
        print('parser %x size %d' % (img.parsers.get(op, 0), img.sizes[op]))
        r = fields(img, op, size)
        if isinstance(r, str):
            print(r)
        else:
            print('consumed before the first call:', r[0])
            for i, hit in r[1]:
                print('  byte %2d -> %s' % (i, ', '.join(hit) or '-'))
        return
    if cmd == 'check':
        a, b = Image(950), Image(952)
        rows = {}
        for line in Path(sys.argv[2]).read_text().splitlines():
            f = line.split()
            if len(f) < 3:
                continue
            rows.setdefault(int(f[0]), []).append((bytes.fromhex(f[1]), int(f[2]), bytes.fromhex(f[3]) if len(f) > 3 else b''))
        good, bad, skipped, reordered = [], [], [], []
        for op950, samples in sorted(rows.items()):
            op952 = samples[0][1]
            if op952 < 0:
                skipped.append((op950, op952, 'not translated (dropped)'))
                continue
            verdict = None
            seq950, seq952 = [], []
            for p950, _, p952 in samples:
                r950, r952 = parse(a, op950, p950), parse(b, op952, p952)
                if r950[0] != 'ok' or r952[0] != 'ok':
                    verdict = ('skip', '950: %s / 952: %s' % (r950[0], r952[0]))
                    break
                if r950[1] < len(p950) or r952[1] < len(p952):
                    verdict = ('skip', 'payload not fully read (950 read %d/%d, 952 read %d/%d)'
                               % (r950[1], len(p950), r952[1], len(p952)))
                    break
                seq950.append(r950[2])
                seq952.append(r952[2])
            if verdict is None:
                def varying(seqs):
                    if len({len(x) for x in seqs}) != 1:
                        return None
                    keep = [i for i in range(len(seqs[0])) if len({x[i] for x in seqs}) > 1]
                    return [[x[i] for i in keep] for x in seqs]
                v950, v952 = varying(seq950), varying(seq952)
                if v950 is None or v952 is None:
                    verdict = ('skip', 'control flow depends on the payload')
                elif not v950[0] and not v952[0]:
                    verdict = ('skip', 'no payload-dependent output seen')
                elif v950 == v952:
                    pass
                elif [sorted(x) for x in v950] == [sorted(x) for x in v952]:
                    verdict = ('order', 'same values, different order: 950 %s / 952 %s' % (
                        ' '.join('%x' % v for v in v950[0]), ' '.join('%x' % v for v in v952[0])))
                else:
                    verdict = ('bad', '950 out %s / 952 out %s / 950 %s -> 952 %s' % (
                        ' '.join('%x' % v for v in v950[0]), ' '.join('%x' % v for v in v952[0]),
                        samples[0][0].hex(), samples[0][2].hex()))
            if verdict is None:
                good.append(op950)
            elif verdict[0] == 'order':
                reordered.append((op950, op952, verdict[1]))
            elif verdict[0] == 'bad':
                bad.append((op950, op952, verdict[1]))
            else:
                skipped.append((op950, op952, verdict[1]))
        print('MATCH (%d):' % len(good), good)
        print('\nMISMATCH (%d):' % len(bad))
        for row in bad:
            print('  950:%d -> 952:%d  %s' % row)
        print('\nSAME VALUES, DIFFERENT ORDER (%d):' % len(reordered))
        for row in reordered:
            print('  950:%d -> 952:%d  %s' % row)
        print('\nNOT CHECKED (%d):' % len(skipped))
        for row in skipped:
            print('  950:%d -> 952:%d  %s' % row)


if __name__ == '__main__':
    main()
