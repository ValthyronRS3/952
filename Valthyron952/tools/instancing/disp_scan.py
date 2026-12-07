#!/usr/bin/env python3
"""Linear .text scan for instructions with a given memory displacement (read-only)."""
import sys, argparse
sys.dont_write_bytecode = True
sys.path.insert(0, r"C:\Users\developer\Desktop\950RevTest\tools")
import capstone
from dis950 import Image, EXE_950

ap = argparse.ArgumentParser()
ap.add_argument("disps", nargs="+")
ap.add_argument("--writes-only", action="store_true")
args = ap.parse_args()
want = {int(v, 16) for v in args.disps}

img = Image(EXE_950)
name, sva, vsz, data, ex = [s for s in img.secs if s[0] == ".text"][0]
for i in img.md.disasm(data, sva):
    for op in i.operands:
        if op.type == capstone.x86.X86_OP_MEM and op.mem.disp in want \
                and op.mem.base not in (capstone.x86.X86_REG_RIP, capstone.x86.X86_REG_RSP, capstone.x86.X86_REG_RBP):
            if args.writes_only and not i.op_str.startswith("dword ptr [") and not i.op_str.startswith("qword ptr ["):
                continue
            print("%x  %-8s %s" % (i.address, i.mnemonic, i.op_str))
            break
