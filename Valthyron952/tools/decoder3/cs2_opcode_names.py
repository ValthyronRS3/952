#!/usr/bin/env python3
"""Read-only: recover CS2 operation names from the clients' own diagnostic strings.

The release builds keep no symbol table, but a minority of CS2 handlers pass their own
operation name to a diagnostic formatter, and that name survives as an .rdata string
("cc_if_anim_play", "enum_string", "quest_statreq_stat", ...). For every registered opcode
this tool collects the name-shaped strings reachable from its handler (the handler itself
and the functions it calls, to depth 3) and keeps a name only when

  * the handler reaches exactly one such string, and
  * that string is reached from exactly one handler in the revision

so a name shared by a family of handlers through a common helper is discarded rather than
attached to an arbitrary opcode.

Names recovered independently from the two revisions are a third, independent check on the
947 -> 950 correspondence: a paired opcode must carry the same name in both.

Writes only the file named by --out. Neither executable is modified.
"""
import argparse, bisect, collections, os, re, sys
sys.dont_write_bytecode = True
sys.path.insert(0, os.environ.get("REV950_TOOLS", r"C:\Users\developer\Desktop\950RevTest\tools"))
import dis950
from capstone import x86

NAME = re.compile(rb"^[a-z][a-z0-9_]{3,63}$")
DEPTH = 3


def analyse(img):
    base = img.base
    ranges = [(s, s + max(v, len(d))) for n, s, v, d, e in img.secs if e]

    def in_text(va):
        return any(a <= va < b for a, b in ranges)

    strings = {}
    for name, sva, vsz, data, ex in img.secs:
        if ex:
            continue
        for m in re.finditer(rb"[\x20-\x7e]{4,64}\x00", data):
            s = m.group()[:-1]
            if NAME.match(s) and b"_" in s:
                strings[sva + m.start()] = s.decode("ascii")

    rows = []
    for name, sva, vsz, data, ex in img.secs:
        if name != ".pdata":
            continue
        for k in range(len(data) // 12):
            b = data[k * 12:k * 12 + 12]
            beg = base + int.from_bytes(b[0:4], "little")
            end = base + int.from_bytes(b[4:8], "little")
            unw = base + int.from_bytes(b[8:12], "little")
            u = img.read(unw, 1)
            rows.append((beg, end, bool(u and ((u[0] >> 3) & 4))))
    rows.sort()
    extent = {}
    cur = None
    for beg, end, chained in rows:
        if not chained:
            cur = beg
            extent[cur] = end
        elif cur is not None and beg == extent.get(cur):
            extent[cur] = end
    starts = sorted(extent)

    def func_of(va):
        k = bisect.bisect_right(starts, va) - 1
        return starts[k] if k >= 0 and va < extent[starts[k]] else None

    frefs = collections.defaultdict(set)
    fcalls = collections.defaultdict(set)
    for name, sva, vsz, data, ex in img.secs:
        if not ex:
            continue
        for i in dis950._disasm_resync(img, data, sva):
            f = func_of(i.address)
            if f is None:
                continue
            if i.mnemonic == "lea":
                for op in i.operands:
                    if op.type == x86.X86_OP_MEM and op.mem.base == x86.X86_REG_RIP:
                        t = i.address + i.size + op.mem.disp
                        if t in strings:
                            frefs[f].add(t)
            elif i.mnemonic in ("call", "jmp") and i.operands and i.operands[0].type == x86.X86_OP_IMM:
                t = i.operands[0].imm
                if in_text(t):
                    fcalls[f].add(t)
    return strings, frefs, fcalls


def names_for(registry, strings, frefs, fcalls):
    def reach(h, depth=DEPTH, seen=None):
        seen = seen or set()
        if h in seen or depth < 0:
            return set()
        seen.add(h)
        out = set(frefs.get(h, ()))
        if depth:
            for c in fcalls.get(h, ()):
                out |= reach(c, depth - 1, seen)
        return out

    raw = {}
    for op, handler in registry.items():
        found = {strings[s] for s in reach(handler)}
        if len(found) == 1:
            raw[op] = found.pop()
    counts = collections.Counter(raw.values())
    return {op: n for op, n in raw.items() if counts[n] == 1}


def load_registry(path):
    reg = {}
    for line in open(path, encoding="utf-8").read().splitlines()[1:]:
        f = line.split("\t")
        reg[int(f[0], 16)] = int(f[1], 16)
    return reg


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--reg947", required=True)
    ap.add_argument("--reg950", required=True)
    ap.add_argument("--out")
    args = ap.parse_args()
    out = {}
    for rev, exe, path in (("947", dis950.EXE_947, args.reg947), ("950", dis950.EXE_950, args.reg950)):
        img = dis950.Image(exe)
        strings, frefs, fcalls = analyse(img)
        reg = load_registry(path)
        out[rev] = (names_for(reg, strings, frefs, fcalls), reg)
        print("%s: %d name-shaped strings, %d opcodes with a 1:1 name" % (rev, len(strings), len(out[rev][0])))
    n947, r947 = out["947"]
    n950, r950 = out["950"]
    lines = ["opcode947\topcode950\tname\thandler947\thandler950"]
    for op, name in sorted(n947.items()):
        lines.append("0x%04x\t\t%s\t0x%x\t" % (op, name, r947[op]))
    for op, name in sorted(n950.items()):
        lines.append("\t0x%04x\t%s\t\t0x%x" % (op, name, r950[op]))
    text = "\n".join(lines) + "\n"
    if args.out:
        open(args.out, "w", encoding="utf-8", newline="\n").write(text)
        print("WROTE", args.out)


if __name__ == "__main__":
    main()
