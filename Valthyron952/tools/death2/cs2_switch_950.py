#!/usr/bin/env python3
"""Round 2 (verify follow-up): print a 950 client script's SWITCH tables as well as its instructions.

The previous round's decoder (cs2_decode_950.py) stopped at the instruction boundary and returned the
footer as opaque bytes, which is why the report could only say "script 687 prints five percentage
strings" and not "case key N maps to M%". The footer layout is the standard one:

    end            = len(data) - switchLength - 18        (switchLength = the last two bytes)
    data[end:end+4]  numOpcodes
    end+4 .. end+16  SIX shorts of local/stack counts (this revision carries six, not the four of the
                     older loaders; script 687 reads 15 / 2 / 0 / 9 / 0 / 0)
    end+16           numSwitches (one byte)      <- switchLength counts from HERE to len-2
    end+17 ..        per switch: count (short), then count * (int key, int jump offset)
    len-2 .. len     switchLength

    Verified self-consistent: for every script decoded this round the parse ends exactly at len-2, and
    switchLength == 1 + sum(2 + 8*cases).

Switch i is the table consumed by the i-th `switch` (0x51a) instruction, whose operand is i. The jump
offset is relative to the instruction AFTER the switch, in INSTRUCTION indices, exactly like branch.

Read-only: nothing here writes to the cache.

Usage:  python cs2_switch_950.py <scriptId> [...]
"""
import os
import sys
from pathlib import Path

sys.dont_write_bytecode = True
HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import cs2_decode_950 as cs2  # noqa: E402  (path first)


def footer(data):
    """Return (numOpcodes, locals, switchTables) for one raw script file."""
    switch_length = int.from_bytes(data[-2:], 'big')
    end = len(data) - switch_length - 18
    num_opcodes = int.from_bytes(data[end:end + 4], 'big')
    counts = [int.from_bytes(data[end + 4 + 2 * i:end + 6 + 2 * i], 'big') for i in range(6)]
    p = end + 16
    num_switches = data[p]
    p += 1
    tables = []
    for _ in range(num_switches):
        count = int.from_bytes(data[p:p + 2], 'big')
        p += 2
        table = []
        for _ in range(count):
            key = int.from_bytes(data[p:p + 4], 'big', signed=True)
            jump = int.from_bytes(data[p + 4:p + 8], 'big', signed=True)
            table.append((key, jump))
            p += 8
        tables.append(table)
    if p != len(data) - 2:
        raise ValueError('switch footer ended at %d, expected %d' % (p, len(data) - 2))
    return num_opcodes, counts, tables


def show(sid):
    data = cs2.script(sid)
    num_opcodes, counts, tables = footer(data)
    ins, _ = cs2.decode(data)
    print("=== script %d: %d instructions, footer counts %s, %d switch table(s)"
          % (sid, num_opcodes, counts, len(tables)))
    # Byte offset -> instruction index, so a jump target can be printed as the instruction it lands on.
    index = {}
    for i, (start, _end, _op, _arg) in enumerate(ins):
        index[start] = i
    switch_at = [i for i, (_s, _e, op, _a) in enumerate(ins) if op == 0x51a]
    for i, table in enumerate(tables):
        where = switch_at[i] if i < len(switch_at) else -1
        print("  switch %d (instruction %d, %d case(s)):" % (i, where, len(table)))
        for key, jump in table:
            target = where + 1 + jump if where >= 0 else -1
            print("      case %-6d -> +%-4d (instruction %d)" % (key, jump, target))
    for i, (start, _e, op, arg) in enumerate(ins):
        print("  %4d %5d %04x %-13s %r" % (i, start, op, cs2.NAMES.get(op, ''), arg))
    return ins, tables


if __name__ == '__main__':
    for a in sys.argv[1:]:
        show(int(a))
