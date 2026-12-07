"""Tiny concrete x86-64 interpreter for RS3 packet parser functions (objdump intel syntax).

The parser is called as parser(ctx=rcx, buffer=rdx). buffer+0x10 -> data pointer, buffer+0x18 -> position.
Unknown memory reads return stable fake pointers so pointer chains work. Calls are not entered (except
small known readers can be inlined via `follow`); their arguments are recorded as sinks.
Sinks: every call's (rcx, rdx, r8, r9), every store of a register/imm to non-stack memory, every
cmp/test against an immediate. Each sink value is later probed per input byte.
"""
import re

MASK = (1 << 64) - 1
REGS64 = ["rax", "rbx", "rcx", "rdx", "rsi", "rdi", "rbp", "rsp"] + [f"r{i}" for i in range(8, 16)]
SUB = {}
for r, e, w, b in [("rax", "eax", "ax", "al"), ("rbx", "ebx", "bx", "bl"), ("rcx", "ecx", "cx", "cl"), ("rdx", "edx", "dx", "dl"),
                   ("rsi", "esi", "si", "sil"), ("rdi", "edi", "di", "dil"), ("rbp", "ebp", "bp", "bpl"), ("rsp", "esp", "sp", "spl")]:
    SUB[r] = (r, 64); SUB[e] = (r, 32); SUB[w] = (r, 16); SUB[b] = (r, 8)
for i in range(8, 16):
    SUB[f"r{i}"] = (f"r{i}", 64); SUB[f"r{i}d"] = (f"r{i}", 32); SUB[f"r{i}w"] = (f"r{i}", 16); SUB[f"r{i}b"] = (f"r{i}", 8)
SUB["ah"] = ("rax", "h"); SUB["bh"] = ("rbx", "h"); SUB["ch"] = ("rcx", "h"); SUB["dh"] = ("rdx", "h")
SIZEKW = {"BYTE": 8, "WORD": 16, "DWORD": 32, "QWORD": 64, "XMMWORD": 128}

CTX, BUFOBJ, DATA, STACK = 0x1000_0000_0000, 0x2000_0000_0000, 0x3000_0000_0000, 0x7000_0000_0000


class Stop(Exception):
    pass


def sx(v, bits):
    v &= (1 << bits) - 1
    return v - (1 << bits) if v >> (bits - 1) else v


class Machine:
    def __init__(self, code, data_bytes, maxsteps=30000, loader=None, image=None, forced=None):
        self.code = code            # dict addr -> (mn, ops, next_addr)
        self.loader = loader        # loader(addr) -> dict of more code, for chunks outside the function
        self.r = {k: 0 for k in REGS64}
        self.r["rcx"], self.r["rdx"], self.r["rsp"] = CTX, BUFOBJ, STACK
        self.r["r8"] = len(data_bytes)      # some parsers receive the payload length as a 3rd argument
        self.mem = {}
        self.data = data_bytes
        self.w64(BUFOBJ + 0x10, DATA)
        self.w64(BUFOBJ + 0x18, 0)
        self.w64(BUFOBJ + 0x20, len(data_bytes))
        self.flags = dict(zf=0, sf=0, cf=0, of=0)
        self.sinks = []
        self.fake = 0x5000_0000_0000
        self.steps = 0
        self.maxsteps = maxsteps
        self.calln = 0
        self.track_loads = True
        self.image = image          # (sections, filebytes) to back reads of the client's own data
        self.forced = forced or {}  # branch ip -> taken? overrides
        self.branches = []          # conditional branch ips seen, in order
        self.x = {}                 # xmm registers as 128-bit ints
        self.follow_buffer = False  # enter callees that receive the packet buffer
        self.is_func_start = None
        self.follow_stack_obj = False
        self.cur_ip, self.cur_ins = 0, None
        self.hooks = {}             # call target -> fn(machine) that emulates it (sets rax)

    # ---- memory
    def rb(self, a):
        if DATA <= a < DATA + 0x100000:
            k = a - DATA
            if k < len(self.data) and self.track_loads: self.maxread = max(getattr(self, 'maxread', -1), k)
            if k < len(self.data):
                return self.data[k]
            return 0
        if a in self.mem:
            return self.mem[a]
        if self.image:
            for lo, hi, raw, name in self.image[0]:
                if lo <= a < hi and name in ('.data', '.rdata', '_RDATA'):
                    v = self.image[1][raw + a - lo]
                    if getattr(self, 'script_log', None) is not None and getattr(self, 'streams', None):
                        for st in self.streams:
                            p = 0
                            for i in range(8): p |= self.mem.get(st + 0x28 + i, 0) << (8 * i)
                            if p == a and self.cur_ins and self.cur_ins[0] == 'movzx':
                                self.script_log.append((self.cur_ip, a, v)); break
                    return v
        # fabricate stable pointer bytes for unknown 8-byte aligned slots
        base = a & ~7
        v = (0x4000_0000_0000 + (base & 0xFFFF_FFFF) * 0x100) & MASK
        for i in range(8):
            self.mem.setdefault(base + i, (v >> (8 * i)) & 0xFF)
        return self.mem[a]

    def rd(self, a, bits):
        if self.track_loads and not (DATA <= a < DATA + 0x100000) and not (STACK - 0x10000 <= a <= STACK + 0x10000) \
                and not (BUFOBJ <= a < BUFOBJ + 0x40) and not (CTX <= a < CTX + 0x40):
            self.sinks.append(("load", len(self.sinks), a, 64))
        v = 0
        for i in range(bits // 8):
            v |= self.rb(a + i) << (8 * i)
        return v

    def wr(self, a, v, bits):
        for i in range(bits // 8):
            self.mem[a + i] = (v >> (8 * i)) & 0xFF

    def w64(self, a, v):
        self.wr(a, v, 64)

    # ---- registers
    def getr(self, name):
        r, w = SUB[name]
        v = self.r[r]
        if w == "h":
            return (v >> 8) & 0xFF
        return v & ((1 << w) - 1)

    def setr(self, name, v):
        r, w = SUB[name]
        if w == 64:
            self.r[r] = v & MASK
        elif w == 32:
            self.r[r] = v & 0xFFFFFFFF
        elif w == "h":
            self.r[r] = (self.r[r] & ~0xFF00) | ((v & 0xFF) << 8)
        else:
            m = (1 << w) - 1
            self.r[r] = (self.r[r] & ~m) | (v & m)

    def width(self, op):
        if op in SUB:
            w = SUB[op][1]
            return 8 if w == "h" else w
        m = re.match(r"(BYTE|WORD|DWORD|QWORD|XMMWORD) PTR", op)
        return SIZEKW[m[1]] if m else None

    def addr(self, op, ip_next):
        if "gs:" in op or "fs:" in op:
            return 0x6000_0000_0000
        m = re.search(r"\[(.*)\]", op)
        expr = m[1]
        total = 0
        for sign, term in re.findall(r"([+-]?)([^+-]+)", expr):
            s = -1 if sign == "-" else 1
            if "*" in term:
                rg, sc = term.split("*")
                total += s * self.getr(rg) * int(sc)
            elif term == "rip":
                total += s * ip_next
            elif term in SUB:
                total += s * self.getr(term)
            else:
                total += s * int(term, 16 if term.startswith("0x") else 10)
        return total & MASK

    def val(self, op, ip_next, bits=None):
        op = op.strip()
        if op in SUB:
            return self.getr(op)
        if "[" in op or "gs:" in op or "fs:" in op:
            w = self.width(op) or bits or 64
            return self.rd(self.addr(op, ip_next), w)
        return int(op, 16) & MASK if op.startswith("0x") else int(op) & MASK

    def store(self, op, v, ip_next, bits):
        if op in SUB:
            self.setr(op, v)
            return
        a = self.addr(op, ip_next)
        w = self.width(op) or bits
        self.wr(a, v, w)
        if not (STACK - 0x10000 <= a <= STACK + 0x10000) and not (BUFOBJ <= a < BUFOBJ + 0x40):
            self.sinks.append(("store", re.sub(r"0x[0-9a-f]+", "N", op.split("[")[1]), v & ((1 << w) - 1), w))

    def setflags_logic(self, res, bits):
        res &= (1 << bits) - 1
        self.flags.update(zf=int(res == 0), sf=res >> (bits - 1) & 1, cf=0, of=0)

    def setflags_sub(self, a, b, bits):
        m = (1 << bits) - 1
        a &= m; b &= m
        res = (a - b) & m
        self.flags.update(zf=int(res == 0), sf=res >> (bits - 1), cf=int(a < b),
                          of=int(((a ^ b) & (a ^ res)) >> (bits - 1) & 1))

    def cond(self, cc):
        f = self.flags
        return {"e": f["zf"], "z": f["zf"], "ne": not f["zf"], "nz": not f["zf"],
                "b": f["cf"], "c": f["cf"], "nae": f["cf"], "ae": not f["cf"], "nb": not f["cf"], "nc": not f["cf"],
                "be": f["cf"] or f["zf"], "a": not (f["cf"] or f["zf"]),
                "l": f["sf"] != f["of"], "ge": f["sf"] == f["of"], "le": f["zf"] or f["sf"] != f["of"],
                "g": not f["zf"] and f["sf"] == f["of"], "s": f["sf"], "ns": not f["sf"]}[cc]

    def run(self, start, follow=lambda target: False):
        ip = start
        callstack = []
        while True:
            self.steps += 1
            if self.steps > self.maxsteps:
                raise Stop("steps")
            if ip not in self.code:
                more = self.loader(ip) if self.loader else None
                if not more or ip not in more:
                    raise Stop(f"no code at {ip:#x}")
                self.code.update(more)
            mn, ops, nxt = self.code[ip]
            self.cur_ip, self.cur_ins = ip, (mn, ops)
            if getattr(self, 'trace', None) is not None: self.trace.append((ip, mn, ops))
            if mn.startswith("rex") and ops:
                bits = ops.split(None, 1); mn = bits[0]; ops = bits[1] if len(bits) > 1 else ""
            if mn in ("lock", "rep", "repz", "repnz", "bnd", "notrack") and ops:
                bits = ops.split(None, 1); mn = bits[0]; ops = bits[1] if len(bits) > 1 else ""
            parts = [p.strip() for p in re.split(r",(?![^\[]*\])", ops)] if ops else []
            ip_next = nxt
            if mn in ("int", "ud2", "int1", "hlt") or (mn == "int3" and False):
                if callstack:
                    ip = callstack.pop(); self.r["rsp"] = (self.r["rsp"] + 8) & MASK; self.r["rax"] = 0; continue
                raise Stop(f"abort {mn} {ops}")
            if mn in ("ret",):
                if callstack:
                    ip = callstack.pop(); self.r["rsp"] = (self.r["rsp"] + 8) & MASK; continue
                return
            if mn in ("nop", "int3", "endbr64", "data16", "cs") or mn.startswith("prefetch"):
                ip = nxt; continue
            if mn == "mov" or mn == "movabs":
                w = self.width(parts[0]) or self.width(parts[1]) or 64
                v = self.val(parts[1], ip_next, w)
                self.store(parts[0], v, ip_next, w)
                if parts[0] not in SUB and parts[1] not in SUB and "[" not in parts[1]:
                    pass
            elif mn in ("movzx",):
                v = self.val(parts[1], ip_next)
                self.store(parts[0], v, ip_next, self.width(parts[0]))
            elif mn in ("movsx", "movsxd"):
                sw = self.width(parts[1])
                v = sx(self.val(parts[1], ip_next), sw) & MASK
                self.store(parts[0], v, ip_next, self.width(parts[0]))
            elif mn in ("cdqe",):
                self.r["rax"] = sx(self.r["rax"], 32) & MASK
            elif mn in ("cwde",):
                self.setr("eax", sx(self.r["rax"], 16))
            elif mn in ("cbw",):
                self.setr("ax", sx(self.r["rax"], 8))
            elif mn == "cdq":
                self.setr("edx", 0xFFFFFFFF if self.r["rax"] >> 31 & 1 else 0)
            elif mn == "cqo":
                self.r["rdx"] = MASK if self.r["rax"] >> 63 & 1 else 0
            elif mn == "lea":
                self.store(parts[0], self.addr(parts[1], ip_next), ip_next, self.width(parts[0]))
            elif mn in ("add", "sub", "and", "or", "xor", "adc", "sbb"):
                w = self.width(parts[0]) or self.width(parts[1]) or 64
                a = self.val(parts[0], ip_next, w); b = self.val(parts[1], ip_next, w)
                if mn == "xor" and parts[0] == parts[1]:
                    res = 0
                elif mn == "add": res = a + b
                elif mn == "adc": res = a + b + self.flags["cf"]
                elif mn == "sub": res = a - b
                elif mn == "sbb": res = a - b - self.flags["cf"]
                elif mn == "and": res = a & b
                elif mn == "or": res = a | b
                else: res = a ^ b
                m = (1 << w) - 1
                if mn in ("sub", "sbb"): self.setflags_sub(a, b, w)
                elif mn in ("add", "adc"):
                    self.flags.update(zf=int(res & m == 0), sf=(res & m) >> (w - 1), cf=int(res > m), of=0)
                else: self.setflags_logic(res, w)
                self.store(parts[0], res & m, ip_next, w)
            elif mn in ("shl", "sal", "shr", "sar", "rol", "ror"):
                w = self.width(parts[0])
                a = self.val(parts[0], ip_next, w)
                c = (self.val(parts[1], ip_next) if len(parts) > 1 else 1) & (63 if w == 64 else 31)
                m = (1 << w) - 1
                if mn in ("shl", "sal"): res = (a << c) & m
                elif mn == "shr": res = (a & m) >> c
                elif mn == "sar": res = (sx(a, w) >> c) & m
                elif mn == "rol": res = ((a << c) | (a >> (w - c))) & m
                else: res = ((a >> c) | (a << (w - c))) & m
                self.setflags_logic(res, w)
                self.store(parts[0], res, ip_next, w)
            elif mn in ("neg", "not", "inc", "dec"):
                w = self.width(parts[0])
                a = self.val(parts[0], ip_next, w)
                m = (1 << w) - 1
                res = {"neg": -a, "not": ~a, "inc": a + 1, "dec": a - 1}[mn] & m
                if mn == "neg": self.flags.update(cf=int(a != 0), zf=int(res == 0), sf=res >> (w - 1))
                elif mn != "not": self.flags.update(zf=int(res == 0), sf=res >> (w - 1))
                self.store(parts[0], res, ip_next, w)
            elif mn == "imul":
                if len(parts) == 3:
                    w = self.width(parts[0]); res = sx(self.val(parts[1], ip_next, w), w) * sx(self.val(parts[2], ip_next, w), w)
                elif len(parts) == 2:
                    w = self.width(parts[0]); res = sx(self.val(parts[0], ip_next, w), w) * sx(self.val(parts[1], ip_next, w), w)
                else:
                    w = self.width(parts[0]); a = sx(self.val(parts[0], ip_next, w), w); bb = sx(self.getr({64:'rax',32:'eax',16:'ax',8:'al'}[w]), w)
                    res = a * bb
                    if w == 64: self.r['rax'] = res & MASK; self.r['rdx'] = (res >> 64) & MASK
                    elif w == 32: self.setr('eax', res); self.setr('edx', res >> 32)
                    else: self.setr('ax', res)
                    ip = nxt; continue
                self.store(parts[0], res & ((1 << w) - 1), ip_next, w)
            elif mn in ("cmp", "test"):
                w = self.width(parts[0]) or self.width(parts[1]) or 64
                a = self.val(parts[0], ip_next, w); b = self.val(parts[1], ip_next, w)
                if mn == "cmp":
                    self.setflags_sub(a, b, w)
                    if not (parts[1] in SUB or "[" in parts[1]):
                        self.sinks.append(("cmp", parts[1], a & ((1 << w) - 1), w))
                else:
                    self.setflags_logic(a & b, w)
            elif mn.startswith("set"):
                self.store(parts[0], int(bool(self.cond(mn[3:]))), ip_next, 8)
            elif mn.startswith("cmov"):
                if self.cond(mn[4:]):
                    w = self.width(parts[0])
                    self.store(parts[0], self.val(parts[1], ip_next, w), ip_next, w)
            elif mn == "push":
                self.r["rsp"] = (self.r["rsp"] - 8) & MASK
                self.wr(self.r["rsp"], self.val(parts[0], ip_next, 64), 64)
            elif mn == "pop":
                self.setr(parts[0], self.rd(self.r["rsp"], 64)); self.r["rsp"] = (self.r["rsp"] + 8) & MASK
            elif mn == "jmp":
                t = parts[0]
                if re.fullmatch(r"(0x)?[0-9a-f]+", t):
                    tgt = int(t, 16)
                    if tgt in self.code: ip = tgt; continue
                    if self.loader and not (self.is_func_start and self.is_func_start(tgt)):
                        more = self.loader(tgt)
                        if more and tgt in more:
                            self.code.update(more); ip = tgt; continue
                    # tail call
                    self._call(tgt);
                    if callstack:
                        ip = callstack.pop(); continue
                    return
                tgt = self.val(t, ip_next, 64)
                if tgt in self.code or (self.loader and self.loader(tgt) and tgt in self.loader(tgt)):
                    if tgt not in self.code: self.code.update(self.loader(tgt))
                    ip = tgt; continue
                self._call(None)
                if callstack:
                    ip = callstack.pop(); continue
                return
            elif mn.startswith("j"):
                self.branches.append(ip)
                taken = self.forced[ip] if ip in self.forced else self.cond(mn[1:])
                if taken:
                    ip = int(parts[0], 16); continue
            elif mn == "call":
                t = parts[0]
                tgt = int(t, 16) if re.fullmatch(r"(0x)?[0-9a-f]+", t) else None
                takes_buffer = BUFOBJ in (self.r["rcx"], self.r["rdx"], self.r["r8"], self.r["r9"]) or \
                    (self.follow_stack_obj and STACK - 0x10000 <= self.r["rcx"] <= STACK + 0x10000)
                if tgt is not None and tgt in self.hooks:
                    self.hooks[tgt](self); ip = nxt; continue
                if tgt is not None and (follow(tgt) or (self.follow_buffer and takes_buffer and len(callstack) < 4)):
                    callstack.append(nxt); self.r["rsp"] = (self.r["rsp"] - 8) & MASK
                    ip = tgt; continue
                self._call(tgt)
            elif mn in ("movups", "movaps", "movdqu", "movdqa", "xorps", "pxor", "movq", "movd", "movss", "movsd",
                        "cvtsi2ss", "cvtsi2sd", "cvttss2si", "cvtss2sd", "punpcklbw", "pshufd", "shufps", "unpcklps"):
                # SIMD: ignore (rare in fixed-field parsers); clobber destination GPR if any
                if parts and parts[0] in SUB: self.setr(parts[0], 0)
            elif mn == "mul":
                w = self.width(parts[0]); a = self.val(parts[0], ip_next, w)
                res = a * self.getr({64:'rax',32:'eax',16:'ax',8:'al'}[w])
                if w == 64: self.r['rax'] = res & MASK; self.r['rdx'] = (res >> 64) & MASK
                elif w == 32: self.setr('eax', res); self.setr('edx', res >> 32)
                else: self.setr('ax', res)
            elif mn in ("movups", "movaps", "movdqu", "movdqa", "lddqu", "movsd", "movq", "movss", "movd", "movupd", "movapd") and len(parts) == 2:
                bits = {"movsd": 64, "movq": 64, "movss": 32, "movd": 32}.get(mn, 128)
                d, sr = parts
                # source value
                if sr.startswith("xmm"): v = self.x.get(sr, 0) & ((1 << bits) - 1)
                elif sr in SUB: v = self.getr(sr)
                else: v = self.rd(self.addr(sr, ip_next), bits)
                if d.startswith("xmm"):
                    if "[" in sr or mn in ("movq", "movd") or bits == 128: self.x[d] = v
                    else: self.x[d] = (self.x.get(d, 0) & ~((1 << bits) - 1)) | v
                elif d in SUB: self.setr(d, v)
                else:
                    a = self.addr(d, ip_next)
                    for i in range(0, bits, 64):
                        self.store(f"QWORD PTR [{d.split('[')[1]}" if False else d, 0, ip_next, 8) if False else None
                    self.wr(a, v, bits)
                    if not (STACK - 0x10000 <= a <= STACK + 0x10000):
                        for i in range(0, bits, 64):
                            self.sinks.append(("store", "x+" + str(i // 8) + ":" + re.sub(r"0x[0-9a-f]+", "N", d.split("[")[1]), (v >> i) & MASK, 64))
            elif any(x.startswith(("xmm", "ymm")) for x in parts) or mn.startswith(("cvt", "pun", "psh", "pand", "por", "pxor", "movs", "movap", "movup", "movdq", "addp", "subp", "mulp", "divp", "adds", "subs", "muls", "divs", "comis", "ucomis", "sqrt", "maxs", "mins", "xorp", "andp", "orp", "unpck", "shufp", "blend", "pins", "pext", "pcmp", "pmov", "packs", "packu")):
                if parts and parts[0] in SUB: self.setr(parts[0], 0)
            elif mn in ("bt", "bts", "btr", "btc"):
                w = self.width(parts[0]) or 64
                a = self.val(parts[0], ip_next, w); n = self.val(parts[1], ip_next) % w
                self.flags["cf"] = (a >> n) & 1
                if mn != "bt":
                    a = a | (1 << n) if mn == "bts" else (a & ~(1 << n) if mn == "btr" else a ^ (1 << n))
                    self.store(parts[0], a, ip_next, w)
            elif mn == "xadd":
                w = self.width(parts[0]) or self.width(parts[1]); a = self.val(parts[0], ip_next, w); b2 = self.val(parts[1], ip_next, w)
                self.store(parts[0], (a + b2) & ((1 << w) - 1), ip_next, w); self.store(parts[1], a, ip_next, w)
            elif mn in ("xchg",):
                a = self.val(parts[0], ip_next); b = self.val(parts[1], ip_next)
                self.store(parts[0], b, ip_next, self.width(parts[0]) or 64); self.store(parts[1], a, ip_next, self.width(parts[1]) or 64)
            elif mn in ("bswap",):
                w = self.width(parts[0]); v = self.val(parts[0], ip_next, w)
                self.store(parts[0], int.from_bytes(v.to_bytes(w // 8, "little"), "big"), ip_next, w)
            elif mn in ("movbe",):
                raise Stop("movbe")
            else:
                raise Stop(f"unhandled {mn} {ops} at {ip:#x}")
            ip = nxt

    def _call(self, tgt):
        self.calln += 1
        args = [self.r["rcx"], self.r["rdx"], self.r["r8"], self.r["r9"]]
        sp = self.r["rsp"]
        tl, self.track_loads = self.track_loads, False
        args += [self.rd(sp + 0x20 + 8 * i, 64) for i in range(4)]   # stack-passed arguments 5..8
        self.track_loads = tl
        # arguments passed by pointer to stack temporaries: record the pointed-to value too
        for a in list(args[:4]):
            if STACK - 0x10000 <= a <= STACK + 0x10000:
                args.append(self.rd(a, 64))
        self.sinks.append(("call", self.calln, tuple(args)))
        self.fake += 0x1000
        self.r["rax"] = self.fake


def load_code(img, start, end):
    code = {}
    rows = img.dis(start, end)
    for i, (a, mn, ops, t) in enumerate(rows):
        nxt = rows[i + 1][0] if i + 1 < len(rows) else end
        code[a] = (mn, ops, nxt)
    return code
