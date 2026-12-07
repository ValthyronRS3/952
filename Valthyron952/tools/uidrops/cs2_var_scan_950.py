#!/usr/bin/env python3
"""Scan every 950 client script (index 12) for the variables and components it touches.

Read-only. Builds, once per run, an index of:
  * var references: (opcode family, domain byte, id) -> set of script ids
  * component references: any push of an int that decodes as a plausible
    interface:component hash (iface in the index-3 group set) -> set of script ids
  * gosub edges, so a reader can be traced to the script that calls it

The packed operand of getvar/setvar is  domain << 24 | id << 8 | flags  (the death2
round-2 derivation: 0x02032F00 is domain 2 - a client variable - and 0x00CCBC00 is
varbit 52412).  Nothing here assumes a meaning for an id; it only reports who reads
and writes it, which is the evidence a binding needs.

  python cs2_var_scan_950.py varp:1037 varc:2360 varbit:38915 script:1211 ...
"""
import json
import os
import sys
from collections import defaultdict
from pathlib import Path

sys.dont_write_bytecode = True
HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parent / "death2"))
import cs2_decode_950 as cs2  # noqa: E402

GETVAR, SETVAR, GETVARBIT, SETVARBIT, PUSH, GOSUB = 0x1ca, 0x195, 0x30, 0xa2, 0x511, 0x895
CACHE_INDEX = HERE / "cs2-index-950.json"


def build():
    ids = sorted(cs2.reference(12))
    vars_ = defaultdict(set)          # "kind:domain:id" -> scripts
    comps = defaultdict(set)          # "iface:comp" -> scripts
    gosubs = defaultdict(set)         # callee -> callers
    strings = defaultdict(set)        # script -> strings (only kept for scripts we ask about)
    failed = []
    ifaces = set(cs2.reference(3))
    for sid in ids:
        try:
            ins, _ = cs2.decode(cs2.script(sid))
        except Exception:                                   # noqa: BLE001
            failed.append(sid)
            continue
        for _s, _e, op, arg in ins:
            if op in (GETVAR, SETVAR):
                domain, ident = (arg >> 24) & 0xff, (arg >> 8) & 0xffff
                vars_["%s:%d:%d" % ("get" if op == GETVAR else "set", domain, ident)].add(sid)
            elif op in (GETVARBIT, SETVARBIT):
                domain, ident = (arg >> 24) & 0xff, (arg >> 8) & 0xffff
                vars_["%s:%d:%d" % ("getbit" if op == GETVARBIT else "setbit", domain, ident)].add(sid)
            elif op == PUSH and isinstance(arg, tuple) and arg[0] == 0:
                value = arg[1]
                if value > 0:
                    iface, comp = value >> 16, value & 0xffff
                    if iface in ifaces:
                        comps["%d:%d" % (iface, comp)].add(sid)
            elif op == GOSUB:
                gosubs[arg].add(sid)
    return {"vars": {k: sorted(v) for k, v in vars_.items()},
            "components": {k: sorted(v) for k, v in comps.items()},
            "gosubs": {str(k): sorted(v) for k, v in gosubs.items()},
            "failed": failed, "scripts": len(ids)}


def index():
    if CACHE_INDEX.exists():
        return json.loads(CACHE_INDEX.read_text(encoding="utf-8"))
    built = build()
    CACHE_INDEX.write_text(json.dumps(built), encoding="utf-8")
    return built


KIND_DOMAIN = {"varp": ("get:0:%d", "set:0:%d"), "varc": ("get:2:%d", "set:2:%d"),
               "varbit": ("getbit:0:%d", "setbit:0:%d")}


def main():
    data = index()
    print("scripts=%d decodeFailures=%d" % (data["scripts"], len(data["failed"])))
    for arg in sys.argv[1:]:
        kind, _, ident = arg.partition(":")
        if kind == "component":
            print("%s -> scripts %s" % (arg, data["components"].get(ident, [])))
            continue
        if kind == "script":
            print("script %s <- callers %s" % (ident, data["gosubs"].get(ident, [])))
            continue
        if kind == "domains":
            seen = defaultdict(int)
            for key in data["vars"]:
                op, domain, _ = key.split(":")
                seen[(op, domain)] += 1
            for key in sorted(seen):
                print("  family %s domain %s: %d distinct ids" % (key[0], key[1], seen[key]))
            continue
        if kind not in KIND_DOMAIN:
            print("unknown kind %r" % kind)
            continue
        getk, setk = (p % int(ident) for p in KIND_DOMAIN[kind])
        print("%s readers=%s writers=%s" % (arg, data["vars"].get(getk, []), data["vars"].get(setk, [])))


if __name__ == "__main__":
    main()
