#!/usr/bin/env python3
"""Read-only 950 CS2 lister (r7 uifix copy of the survey's cs2show, pointed at the r7-uifix worktree tools)."""
import json, os, sys, pickle
from pathlib import Path
sys.dont_write_bytecode = True
ROOT = Path(r"C:\Users\developer\Desktop\950RevTest")
WT = ROOT / "temp" / "top50" / "wt" / "r7-uifix"
os.environ["OPENNXT_CACHE_PATH"] = str(ROOT / "cache")
sys.path.insert(0, str(WT / "tools"))
import verify_950_ui_scripts as v
v.cache.FLAT = ROOT / "cache"; v.cache.archive.cache_clear(); v.cache.reference.cache_clear()
EV = json.load(open(WT / "reports" / "ui-scripts-950-evidence.json"))
inv = {int(x["opcode950"], 16): int(k, 16) for k, x in EV["opcodeMap947to950"].items()}
for k, x in EV["opcodeMapPositional947to950"].items():
    inv.setdefault(int(x["opcode950"], 16), int(k, 16))
w950 = dict(v.WIDTHS950_CLIENT)
w950.update({int(k, 16): x["width"] for k, x in EV["opcodeWidths950"].items()})
names947 = {int(k, 16): n for k, n in EV["clientOperationNames"]["947"].items()}
MEM = {0x895:'gosub',0x511:'push',0x35e:'iload',0x592:'istore',0x713:'branch',0x647:'branch_eq',0x412:'branch_ne',0x3f2:'branch_lt',0xab:'branch_gt',0x454:'branch_ge',0x51a:'switch',0x1ca:'getvar',0x195:'setvar',0x30:'getvarbit',0xa2:'setvarbit',0x59d:'scale',0x109:'cc_find',0x691:'cc_create',0x5:'cc_deleteall',0xe4:'if_sethide',0x1f0:'if_setoninvtransmit',0x83c:'cc_setop',0x391:'cc_setobject',0x834:'cc_setgraphic',0x67c:'enum',0x354:'oc_param',0x495:'return',0x25a:'sload',0x717:'sstore'}
def script(sid): return v.cache.archive(12, sid)[0]
def name(op):
    o = op & 0xffff
    return MEM.get(op) or names947.get(op) or ("new950:%x" % o if op & v.NATIVE950 else "")
def show(sid, limit=None):
    try:
        ins, tail = v.decode(script(sid), inv, w950)
    except Exception as ex:
        print("=== %d UNDECODABLE %s" % (sid, ex)); return
    print("=== script %d (%d ins) tail=%r" % (sid, len(ins), tail if not isinstance(tail, (bytes, bytearray)) else tail.hex()))
    for i, (s, e, op, arg, raw) in enumerate(ins):
        if limit and i >= limit: print("  ..."); break
        o = op & 0xffff
        n = name(op)
        extra = ""
        if op in (0x1ca, 0x195) and isinstance(arg, int):
            extra = " %s %d" % ("varc" if (arg >> 24) & 255 == 2 else "varp", (arg >> 8) & 0xffff)
        elif op in (0x30, 0xa2) and isinstance(arg, int):
            extra = " varbit %d" % ((arg >> 8) & 0xffffff)
        elif op == 0x511 and isinstance(arg, tuple) and arg[0] == 0 and arg[1] > 0x10000:
            extra = " (hash %d:%d)" % (arg[1] >> 16, arg[1] & 0xffff)
        print("%4d %04x %-18s %r%s" % (i, o, n, arg, extra))
if __name__ == "__main__":
    for a in sys.argv[1:]:
        sid, _, lim = a.partition("/")
        show(int(sid), int(lim) if lim else None)
