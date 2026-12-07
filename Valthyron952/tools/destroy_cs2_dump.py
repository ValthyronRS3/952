#!/usr/bin/env python3
"""Read-only CS2 disassembly of the 950 cache, for the Destroy-option port.

Reuses the AstraNXT reader exactly the way tools/cache950.py does: point
OPENNXT_CACHE_PATH at this project's 950 cache and import the 947 research
readers without modifying them. Writes nothing anywhere.

  python destroy_cs2_dump.py script <id> [<id>...]     disassemble client scripts
  python destroy_cs2_dump.py iface  <id>               list an interface group's files
"""
import os
import sys
from pathlib import Path

sys.dont_write_bytecode = True
os.environ.setdefault("PYTHONDONTWRITEBYTECODE", "1")

CACHE = os.environ.get("CACHE950_PATH", r"C:\Users\developer\Desktop\950RevTest\cache")
TOOLS = r"C:\Users\developer\Desktop\AstraNXT\OpenNXT\tools"
os.environ["OPENNXT_CACHE_PATH"] = CACHE
sys.path.insert(0, TOOLS)

from inspect_native947_interface_slots import archive, FLAT  # noqa: E402
from dump_native947_cs2 import decode, NAMES  # noqa: E402

assert Path(FLAT).resolve() == Path(CACHE).resolve(), "cache override failed: %s" % FLAT


def cmd_script(ids):
    for sid in map(int, ids):
        print("SCRIPT %d" % sid)
        try:
            listing = decode(sid)
        except Exception as exc:  # noqa: BLE001 - a malformed script is a finding, not a crash
            print("   ERROR %s" % exc)
            continue
        for index, (pos, op, arg) in enumerate(listing):
            print("%5d %6d %-18s %r" % (index, pos, NAMES.get(op, "op_%04x" % op), arg))


def cmd_iface(ids):
    for iid in map(int, ids):
        files = archive(3, iid)
        print("INTERFACE %d: %d files" % (iid, len(files)))
        for fid in sorted(files):
            print("   file %d: %d bytes" % (fid, len(files[fid])))


if __name__ == "__main__":
    {"script": cmd_script, "iface": cmd_iface}[sys.argv[1]](sys.argv[2:])
