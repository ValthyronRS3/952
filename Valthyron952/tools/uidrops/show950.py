#!/usr/bin/env python3
"""Annotated 950 CS2 listing: resolves packed var operands and component hashes. Read-only."""
import sys
from pathlib import Path
sys.dont_write_bytecode = True
sys.path.insert(0, str(Path(__file__).resolve().parent.parent / "death2"))
import cs2_decode_950 as cs2  # noqa: E402

def show(sid, limit=None):
    try:
        ins, _ = cs2.decode(cs2.script(sid))
    except Exception as ex:                                       # noqa: BLE001
        print("=== script %d UNDECODABLE (%s)" % (sid, ex)); return
    print("=== script %d (%d instructions)" % (sid, len(ins)))
    for i, (s, _e, op, arg) in enumerate(ins):
        if limit and i >= limit: print("   ... (%d more)" % (len(ins) - limit)); break
        extra = ""
        if op in (0x1ca, 0x195):
            extra = "  domain=%d %s=%d" % ((arg >> 24) & 255,
                    "varc" if ((arg >> 24) & 255) == 2 else "varp", (arg >> 8) & 0xffff)
        elif op in (0x30, 0xa2):
            extra = "  varbit=%d" % ((arg >> 8) & 0xffff)
        elif op == 0x511 and isinstance(arg, tuple) and arg[0] == 0 and arg[1] > 0x10000:
            extra = "  hash=%d:%d" % (arg[1] >> 16, arg[1] & 0xffff)
        print("%5d %5d %04x %-13s %r%s" % (i, s, op, cs2.NAMES.get(op, ''), arg, extra))

if __name__ == "__main__":
    for a in sys.argv[1:]:
        sid, _, lim = a.partition("/")
        show(int(sid), int(lim) if lim else None)
