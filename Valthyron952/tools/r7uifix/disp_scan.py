#!/usr/bin/env python3
"""r7 uifix: read-only sweep of the 950 client for memory operands with given displacements.

Usage: python disp_scan.py <out.tsv> <disp> [<disp> ...]
Writes address, mnemonic, operands for every instruction whose memory operand displacement matches.
"""
import sys
sys.dont_write_bytecode = True
sys.path.insert(0, r"C:\Users\developer\Desktop\950RevTest\tools")
import capstone
import dis950

out = open(sys.argv[1], "w")
disps = {int(a, 0) for a in sys.argv[2:]}
img = dis950.Image(dis950.EXE_950)
n = 0
for name, sva, vsz, data, ex in img.secs:
    if not ex:
        continue
    for i in dis950._disasm_resync(img, data, sva):
        for op in i.operands:
            if op.type == capstone.x86.X86_OP_MEM and op.mem.base != capstone.x86.X86_REG_RIP and op.mem.disp in disps:
                out.write("%x\t%s\t%s\n" % (i.address, i.mnemonic, i.op_str))
                n += 1
                break
out.close()
print("# %d hits" % n)
