#!/usr/bin/env python3
"""r7 uifix: one read-only sweep of the 950 client's executable sections for immediate operands.

Usage: python imm_scan.py <value> [<value> ...]   (decimal or 0x..)
Prints every instruction whose immediate operand equals one of the values (any mnemonic).
"""
import sys
sys.dont_write_bytecode = True
sys.path.insert(0, r"C:\Users\developer\Desktop\950RevTest\tools")
import capstone
import dis950

vals = {int(a, 0) for a in sys.argv[1:]}
img = dis950.Image(dis950.EXE_950)
img.md.detail = True
hits = 0
for name, sva, vsz, data, ex in img.secs:
    if not ex:
        continue
    for i in dis950._disasm_resync(img, data, sva):
        for op in i.operands:
            if op.type == capstone.x86.X86_OP_IMM and (op.imm & 0xffffffff) in vals:
                print("%x  %-8s %s" % (i.address, i.mnemonic, i.op_str))
                hits += 1
                break
print("# %d hits" % hits)
