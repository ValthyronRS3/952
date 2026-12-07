#!/usr/bin/env python3
"""Stream projectiles, round 3: does any 950 CS2 script name a projectile?

The prompt's first remaining avenue was "a 950 CS2 script that issues a projectile for a named
creature ... a script that fires a projectile names its graphic id as a literal".  This scan does
not need the command table: every CS2 constant is pushed by the 950 push
opcode 0x0334 (protocol-analysis/ui-scripts-950-evidence.json maps 947 0x511 -> 950 0x334 with
396,157 supporting instances) followed by a kind byte, so an int32 literal is the exact byte
sequence 03 34 00 <4 bytes big-endian>.  Scanning the raw bytes of
every script in cache index 12 for that sequence gives the complete literal census without
decoding, and therefore without the operand-width search failing on any script.

Usage:  python cs2_literal_census.py <out.tsv> [id ...]
With ids, prints which scripts push each of those literals; without, prints the census summary.
Writes only the file named on the command line.
"""
import os
import sys
from collections import defaultdict
from pathlib import Path

sys.dont_write_bytecode = True
CACHE = os.environ.get("CACHE950_PATH", r"C:\Users\developer\Desktop\950RevTest\cache")
TOOLS = r"C:\Users\developer\Desktop\AstraNXT\OpenNXT\tools"
os.environ["OPENNXT_CACHE_PATH"] = CACHE
sys.path.insert(0, TOOLS)
from inspect_native947_interface_slots import archive, reference, FLAT  # noqa: E402

assert Path(FLAT).resolve() == Path(CACHE).resolve(), "cache override failed: %s" % FLAT

PUSH_INT = b"\x03\x34\x00"


def literals(data):
    out = []
    p = data.find(PUSH_INT)
    while p != -1:
        value = int.from_bytes(data[p + 3:p + 7], "big", signed=True)
        out.append(value)
        p = data.find(PUSH_INT, p + 1)
    return out


def main():
    out_path = sys.argv[1]
    wanted = set(int(a) for a in sys.argv[2:])
    counts = defaultdict(int)
    holders = defaultdict(set)
    ids = list(reference(12))
    scanned = 0
    for sid in ids:
        try:
            data = archive(12, sid)[0]
        except Exception:
            continue
        scanned += 1
        for value in literals(data):
            counts[value] += 1
            if value in wanted and len(holders[value]) < 40:
                holders[value].add(sid)
    with open(out_path, "w", encoding="latin1") as handle:
        handle.write("# stream projectiles round 3: CS2 int32 literal census over cache index 12.\n")
        handle.write("# scripts scanned: %d of %d\n" % (scanned, len(ids)))
        handle.write("literal\tpushCount\tscripts\n")
        for value in sorted(wanted):
            handle.write("%d\t%d\t%s\n" % (value, counts[value], sorted(holders[value])))
    print("scanned", scanned, "scripts;", len(counts), "distinct int literals")
    for value in sorted(wanted):
        print("literal %-8d pushed %d time(s) in scripts %s" % (value, counts[value], sorted(holders[value])[:12]))


if __name__ == "__main__":
    main()
