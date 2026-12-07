#!/usr/bin/env python3
"""Linear .text scan for a window of shift/mask constants (read-only).

Prints every 64-instruction window of the 950 client's .text that contains all of the
requested shift amounts. Used to locate the consumer of the REBUILD_REGION chunk palette,
whose 26-bit entry has to be taken apart by shifts.
"""
import sys, argparse
sys.dont_write_bytecode = True
sys.path.insert(0, r"C:\Users\developer\Desktop\950RevTest\tools")
import capstone
from dis950 import Image, EXE_950

ap = argparse.ArgumentParser()
ap.add_argument("--shifts", default="0xe,0x18")
ap.add_argument("--window", type=int, default=64)
args = ap.parse_args()
want = {int(v, 16) for v in args.shifts.split(",")}

img = Image(EXE_950)
sec = [s for s in img.secs if s[0] == ".text"][0]
name, sva, vsz, data, ex = sec
md = img.md
md.detail = True
print("# .text 0x%x len 0x%x" % (sva, len(data)), file=sys.stderr)

ring = []
for i in md.disasm(data, sva):
    val = None
    if i.mnemonic in ("shr", "shl", "sar", "rol", "ror") and len(i.operands) == 2 \
            and i.operands[1].type == capstone.x86.X86_OP_IMM:
        val = i.operands[1].imm
    ring.append((i.address, val))
    if len(ring) > args.window:
        ring.pop(0)
    have = {v for _, v in ring if v is not None}
    if want <= have:
        print("hit window 0x%x..0x%x  shifts=%s" % (ring[0][0], ring[-1][0], sorted(have)))
        ring = []
