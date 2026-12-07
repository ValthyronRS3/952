"""Disassemble 950 client scripts with the saved 947->950 opcode map. Read-only.

  python -B tools/retaliate/cs2_disassemble.py 8129 8131 9876 9877 13896
"""
import sys
import _cache950 as cache

for sid in [int(a) for a in sys.argv[1:]]:
    try:
        instructions, _tail = cache.decode_script(sid)
    except Exception as failure:                     # noqa: BLE001 - a refusal is data here
        print("==== script", sid, "REFUSED", repr(failure))
        continue
    print("==== script", sid, "instructions", len(instructions))
    for index, line in enumerate(cache.scripts.lines(instructions)):
        print("%4d %s" % (index, line))
