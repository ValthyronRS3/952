"""Extract RS3 NXT packet opcode/size registrar tables from a WIN64 client using objdump.

Same method as tools/native_protocol_extractor.py (straight-line evaluation of RCX/RDX/R8 at
CALL/JMP sites, then the unique contiguous stride table), without pefile/capstone.
"""
import collections, json, re, struct, subprocess, sys

REG64 = {}
for a, b in [("eax", "rax"), ("ebx", "rbx"), ("ecx", "rcx"), ("edx", "rdx"), ("esi", "rsi"), ("edi", "rdi"),
             ("ebp", "rbp"), ("esp", "rsp")]:
    REG64[a] = b
for n in range(8, 16):
    REG64[f"r{n}d"] = f"r{n}"; REG64[f"r{n}w"] = f"r{n}"; REG64[f"r{n}b"] = f"r{n}"
for a, b in [("ax", "rax"), ("bx", "rbx"), ("cx", "rcx"), ("dx", "rdx"), ("al", "rax"), ("bl", "rbx"), ("cl", "rcx"), ("dl", "rdx"),
             ("si", "rsi"), ("di", "rdi"), ("sil", "rsi"), ("dil", "rdi")]:
    REG64[a] = b
ALLREGS = set(REG64) | set(REG64.values()) | {"rip"}


def norm(r):
    return REG64.get(r, r)


def pe_sections(path):
    d = open(path, "rb").read(4096)
    pe = struct.unpack_from("<I", d, 0x3c)[0]
    nsec = struct.unpack_from("<H", d, pe + 6)[0]
    opt = struct.unpack_from("<H", d, pe + 20)[0]
    base = struct.unpack_from("<Q", d, pe + 24 + 24)[0]
    secs = []
    off = pe + 24 + opt
    for i in range(nsec):
        name = d[off:off + 8].rstrip(b"\0").decode()
        vsize, va, rawsize, rawptr = struct.unpack_from("<IIII", d, off + 8)
        chars = struct.unpack_from("<I", d, off + 36)[0]
        secs.append(dict(name=name, va=base + va, vsize=vsize, rawsize=rawsize, chars=chars))
        off += 40
    return base, secs


def signed32(v):
    return struct.unpack("<i", struct.pack("<I", v & 0xFFFFFFFF))[0]


def parse_int(s):
    s = s.strip()
    neg = s.startswith("-")
    s = s.lstrip("-")
    v = int(s, 16) if s.startswith("0x") else int(s)
    return -v if neg else v


LINE = re.compile(r"^\s*([0-9a-f]+):\s+(?:[0-9a-f]{2} )+\s*\t?(\S+)\s*(.*)$")


def extract(path, scan):
    base, secs = pe_sections(path)
    text = next(s for s in secs if s["name"] == ".text")
    writable = [(s["va"], s["va"] + max(s["vsize"], s["rawsize"])) for s in secs if s["chars"] & 0x80000000]
    start, stop = text["va"], text["va"] + min(scan, text["vsize"])
    p = subprocess.Popen(["objdump", "-d", "-M", "intel", "--no-show-raw-insn", f"--start-address={start}",
                          f"--stop-address={stop}", path], stdout=subprocess.PIPE, text=True)
    groups = collections.defaultdict(list)
    regs = {}
    line_re = re.compile(r"^\s*([0-9a-f]+):\s+(\S+)\s*(.*?)\s*$")
    for raw in p.stdout:
        m = line_re.match(raw)
        if not m:
            continue
        addr = int(m[1], 16)
        mn = m[2]
        ops = m[3]
        comment = None
        if "#" in ops:
            ops, comment = ops.split("#", 1)
            ops = ops.strip(); comment = comment.strip()
        if mn in ("int3", "ret", "(bad)") or mn.startswith("rep") and "ret" in ops:
            regs.clear(); continue
        parts = [o.strip() for o in re.split(r",(?![^\[]*\])", ops)] if ops else []
        if mn == "mov" and len(parts) == 2 and parts[0] in ALLREGS:
            dst = norm(parts[0]); src = parts[1]; val = None
            if re.fullmatch(r"-?0x[0-9a-f]+|-?\d+", src):
                val = parse_int(src)
                if parts[0].startswith("e") or parts[0].endswith("d"):
                    val &= 0xFFFFFFFF
            elif src in ALLREGS:
                val = regs.get(norm(src))
            regs.pop(dst, None)
            if val is not None:
                regs[dst] = val
            continue
        if mn == "xor" and len(parts) == 2 and parts[0] == parts[1] and parts[0] in ALLREGS:
            regs[norm(parts[0])] = 0; continue
        if mn == "lea" and len(parts) == 2:
            dst = norm(parts[0]); regs.pop(dst, None)
            mem = re.search(r"\[(.*)\]", parts[1])
            if "rip" in parts[1] and comment:
                tm = re.match(r"(0x[0-9a-f]+|[0-9a-f]+)", comment)
                if tm:
                    regs[dst] = int(tm[1], 16)
            elif mem:
                expr = mem[1].replace(" ", "")
                terms = re.findall(r"([+-]?)([a-z0-9]+(?:\*\d)?)", expr)
                total = 0; ok = True
                for sign, t in terms:
                    sgn = -1 if sign == "-" else 1
                    if "*" in t:
                        r, sc = t.split("*")
                        if norm(r) in regs: total += sgn * regs[norm(r)] * int(sc)
                        else: ok = False
                    elif t in ALLREGS:
                        if norm(t) in regs: total += sgn * regs[norm(t)]
                        else: ok = False
                    else:
                        total += sgn * parse_int(t)
                if ok:
                    regs[dst] = total
            continue
        if mn in ("call", "jmp"):
            tm = re.fullmatch(r"(?:0x)?([0-9a-f]+)(?:\s*<.*>)?", ops)
            if tm and all(k in regs for k in ("rcx", "rdx", "r8")):
                target = int(tm[1], 16)
                desc, opc, size = regs["rcx"], regs["rdx"], signed32(regs["r8"])
                if 0 <= opc < 512 and -2 <= size < 10000 and any(a <= desc < b for a, b in writable):
                    groups[target].append(dict(opcode=opc, size=size, descriptorVA=desc, callSiteVA=addr, transfer=mn))
            regs.clear(); continue
        if mn.startswith("j"):
            regs.clear(); continue
        if parts and parts[0] in ALLREGS:
            regs.pop(norm(parts[0]), None)
        if mn in ("xchg", "cpuid", "mul", "div", "imul", "idiv", "cdq", "cqo", "rdtsc"):
            regs.clear()
    p.wait()
    return base, groups


def select(groups, lo, hi):
    out = []
    for target, rows in groups.items():
        rows = sorted(rows, key=lambda r: r["opcode"])
        # last registration per opcode wins (duplicates are unexpected)
        if not lo <= len(rows) <= hi:
            continue
        if [r["opcode"] for r in rows] != list(range(len(rows))):
            continue
        b = rows[0]["descriptorVA"]
        strides = {(r["descriptorVA"] - b) // r["opcode"] for r in rows[1:]}
        if len(strides) != 1:
            continue
        stride = strides.pop()
        if not all(r["descriptorVA"] == b + r["opcode"] * stride for r in rows):
            continue
        out.append(dict(registrarVA=hex(target), count=len(rows), descriptorBaseVA=hex(b), stride=stride,
                        packets=[dict(opcode=r["opcode"], size=r["size"], descriptorVA=hex(r["descriptorVA"])) for r in rows]))
    return out


if __name__ == "__main__":
    path, scan = sys.argv[1], int(sys.argv[2], 0)
    base, groups = extract(path, scan)
    tables = select(groups, 60, 400)
    summary = [(t["registrarVA"], t["count"], t["stride"]) for t in tables]
    print(json.dumps(summary))
    big = sorted(((len(v), hex(k)) for k, v in groups.items()), reverse=True)[:8]
    print("largest call-target groups:", big)
    json.dump(tables, open(sys.argv[3], "w"), indent=1)
