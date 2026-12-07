#!/usr/bin/env python3
"""Scene-load family scan for the 950 client (read-only).

Walks the basic blocks of every registered server-packet handler in
protocol-analysis/950-native.json and reports each parser that reaches one of the
map/scene entry points supplied on the command line (call targets and/or rip-referenced
globals). Modelled on tools/combat2/zone_family_scan.py.

Usage: scene_family_scan.py --calls 0x1402fdae0 [--globals 0x140...]
"""
import argparse, json, re, sys
from pathlib import Path
sys.dont_write_bytecode = True
sys.path.insert(0, r"C:\Users\developer\Desktop\950RevTest\tools")
import capstone
from dis950 import Image, EXE_950

ROOT = Path(r"C:\Users\developer\Desktop\950RevTest")


def sizes(path):
    out = {}
    for line in open(path, encoding="utf-8"):
        m = re.match(r"^(\d+)\s*=\s*(-?\d+)\s*$", line.strip())
        if m:
            out[int(m.group(1))] = int(m.group(2))
    return out


def walk(img, start, limit=6000):
    seen, todo, out = set(), [start], {}
    while todo:
        va = todo.pop()
        if va in seen:
            continue
        seen.add(va)
        cur = va
        while len(out) < limit:
            ins = img.dis(cur, 64)
            if not ins:
                break
            i = ins[0]
            if i.address in out:
                break
            out[i.address] = i
            m = i.mnemonic
            if m.startswith("ret") or m in ("int3", "ud2"):
                break
            if m.startswith("j"):
                tgt = i.operands[0].imm if (i.operands and i.operands[0].type == capstone.x86.X86_OP_IMM) else None
                if tgt is not None and start - 0x40000 < tgt < start + 0x40000 and tgt not in seen:
                    todo.append(tgt)
                if m == "jmp":
                    break
            cur = i.address + i.size
    return out


def ripdisp(i):
    for op in i.operands:
        if op.type == capstone.x86.X86_OP_MEM and op.mem.base == capstone.x86.X86_REG_RIP:
            return i.address + i.size + op.mem.disp
    return None


def calltarget(i):
    if i.mnemonic != "call":
        return None
    if i.operands and i.operands[0].type == capstone.x86.X86_OP_IMM:
        return i.operands[0].imm
    return None


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--calls", default="")
    ap.add_argument("--globals", default="")
    args = ap.parse_args()
    calls = {int(v, 16) for v in args.calls.split(",") if v.strip()}
    globs = {int(v, 16) for v in args.globals.split(",") if v.strip()}
    img = Image(EXE_950)
    srv = sizes(ROOT / "protocol-analysis" / "950-server-sizes.toml")
    handlers = json.load(open(ROOT / "protocol-analysis" / "950-native.json"))["handlers"]
    hits = []
    for h in handlers:
        pt = int(h["parserTarget"], 16)
        ins = walk(img, pt)
        found = set()
        for i in ins.values():
            t = calltarget(i)
            if t in calls:
                found.add("call:0x%x" % t)
            r = ripdisp(i)
            if r in globs:
                found.add("glob:0x%x" % r)
        if found:
            hits.append((h["opcode"], srv.get(h["opcode"]), pt, len(ins), sorted(found)))
    hits.sort()
    print("opcode size parser      insns  reaches")
    for op, sz, pt, n, f in hits:
        print("%3d  %4s  0x%x  %5d  %s" % (op, sz, pt, n, ",".join(f)))
    print("# %d handlers" % len(hits))


main()
