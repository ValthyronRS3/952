#!/usr/bin/env python3
"""Zone-packet family scan for the 950 client (read-only).

Finds every registered server-packet handler whose parser reads the zone-base globals written by
UPDATE_ZONE_PARTIAL_FOLLOWS (opcode 96, parser 0x140141040), i.e. the zone-packet family, and
prints each one's opcode, descriptor size and a field-read trace.
"""
import json, sys, re
from pathlib import Path
sys.dont_write_bytecode = True
sys.path.insert(0, r"C:\Users\developer\Desktop\950RevTest\tools")
import capstone
from dis950 import Image, EXE_950

ROOT = Path(r"C:\Users\developer\Desktop\950RevTest")
ZONE = {0x140C6E900: "plane", 0x140C6E904: "zoneX", 0x140C6E908: "zoneY"}

def sizes(path):
    out = {}
    for line in open(path, encoding="utf-8"):
        m = re.match(r"^(\d+)\s*=\s*(-?\d+)\s*$", line.strip())
        if m:
            out[int(m.group(1))] = int(m.group(2))
    return out

def walk(img, start, limit=4000):
    seen, todo, out = set(), [start], {}
    while todo:
        va = todo.pop()
        if va in seen: continue
        seen.add(va)
        cur = va
        while len(out) < limit:
            ins = img.dis(cur, 64)
            if not ins: break
            i = ins[0]
            if i.address in out: break
            out[i.address] = i
            m = i.mnemonic
            if m.startswith("ret") or m in ("int3", "ud2"): break
            if m.startswith("j"):
                tgt = i.operands[0].imm if (i.operands and i.operands[0].type == capstone.x86.X86_OP_IMM) else None
                if tgt is not None and start - 0x40000 < tgt < start + 0x40000 and tgt not in seen:
                    todo.append(tgt)
                if m == "jmp": break
            cur = i.address + i.size
    return out

def ripdisp(i):
    # returns absolute target of a rip-relative memory operand, or None
    for op in i.operands:
        if op.type == capstone.x86.X86_OP_MEM and op.mem.base == capstone.x86.X86_REG_RIP:
            return i.address + i.size + op.mem.disp
    return None

def main():
    img = Image(EXE_950)
    srv = sizes(ROOT / "protocol-analysis" / "950-server-sizes.toml")
    handlers = json.load(open(ROOT / "protocol-analysis" / "950-native.json"))["handlers"]
    hits = []
    for h in handlers:
        pt = int(h["parserTarget"], 16)
        ins = walk(img, pt)
        found = set()
        for i in ins.values():
            t = ripdisp(i)
            if t in ZONE: found.add(ZONE[t])
        if found:
            hits.append((h["opcode"], srv.get(h["opcode"]), pt, len(ins), sorted(found)))
    hits.sort()
    print("opcode size parser  insns  zonefields")
    for op, sz, pt, n, f in hits:
        print("%3d  %4s  0x%x  %4d  %s" % (op, sz, pt, n, ",".join(f)))
    print("# %d zone-family handlers" % len(hits))

main()
