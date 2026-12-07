#!/usr/bin/env python3
"""Read-only CS2 disassembly for the 950 cache, by search rather than by assumption.

The 947-era reader (AstraNXT tools/dump_native947_cs2.py) assumes a 1-byte operand for every
opcode it does not know.  On 950 scripts that is wrong often enough to desynchronise: script
16554 decodes to 13 instructions where its own footer says 7.  The destroy pass hit the same wall
(script 6793: 315 decoded, 159 declared) and gave up on CS2 as evidence.

This decoder does not guess.  Every CS2 script carries two independent checks in its own bytes:
the declared instruction count, and the exact offset where the instruction stream ends.  So the
operand width of each unknown opcode is *solved for* instead of assumed: a depth-first search over
the plausible widths for each distinct opcode, requiring the walk to consume the instruction
stream exactly and to produce exactly the declared number of instructions.  A width assignment is
reported only when the search finds it; when two assignments both fit, the script is reported
AMBIGUOUS and nothing is claimed from it.

Once solved for one script the width table is reused, which makes each next script cheaper and
cross-checks the widths across scripts: a width that is right for 16554 must also work for 11047.

  python cs2_950_dis.py <id> [<id>...]

Writes nothing anywhere.
"""
import os
import sys
from pathlib import Path

sys.dont_write_bytecode = True

CACHE = os.environ.get("CACHE950_PATH", r"C:\Users\developer\Desktop\950RevTest\cache")
TOOLS = r"C:\Users\developer\Desktop\AstraNXT\OpenNXT\tools"
os.environ["OPENNXT_CACHE_PATH"] = CACHE
sys.path.insert(0, TOOLS)

from inspect_native947_interface_slots import archive, FLAT  # noqa: E402

assert Path(FLAT).resolve() == Path(CACHE).resolve(), "cache override failed: %s" % FLAT

PUSH = 0x511               # push constant: kind byte, then int32 / int64 / cstring
VARBIT = (0x30, 0xa2)      # getvarbit / setvarbit: 3-byte operand
# Widths the 947 reader already established for 947-era opcodes; treated as fixed starting points
# and re-checked by the search (an opcode is only pinned once a script's two checks accept it).
FOUR = {0x35e, 0x592, 0x713, 0x647, 0x412, 0xab, 0x454, 0x73d, 0x3f2, 0x25a, 0x717, 0x895,
        0x267, 0x51a, 0x56, 0x96, 0x639, 0x1ca, 0x195}
NAMES = {0x35e: 'iload', 0x592: 'istore', 0x25a: 'sload', 0x717: 'sstore', 0x895: 'gosub',
         0x495: 'return', 0x713: 'branch', 0x647: 'branch_eq', 0x412: 'branch_ne', 0x511: 'push',
         0x267: 'join', 0x83c: 'cc_setop', 0x550: 'cc_setobject', 0x7d0: 'cc_setobject_nonum',
         0x30: 'getvarbit', 0xa2: 'setvarbit'}

CANDIDATE_WIDTHS = (1, 4, 2, 3, 0)

# opcode -> solved operand width, shared across every script this run disassembles.
SOLVED = {}


def _frame(sid):
    d = archive(12, sid)[0]
    start = d.index(0) + 1
    end = len(d) - int.from_bytes(d[-2:], 'big') - 18
    expected = int.from_bytes(d[end:end + 4], 'big')
    return d, start, end, expected


def _step(d, p, op, width):
    """Consume one instruction's operand, returning (newPosition, decodedArgument)."""
    if op == PUSH:
        kind = d[p]
        p += 1
        if kind == 2:
            e = d.index(0, p)
            return e + 1, d[p:e].decode('cp1252')
        if kind in (0, 1):
            n = 8 if kind == 1 else 4
            return p + n, int.from_bytes(d[p:p + n], 'big', signed=True)
        raise ValueError('constant kind %d' % kind)
    if width == 0:
        return p, None
    value = int.from_bytes(d[p:p + width], 'big', signed=(width == 4))
    if op in VARBIT:
        return p + width, 'id=%d flag=%d' % (value >> 8, value & 255)
    return p + width, value


def _fixed_width(op):
    if op == PUSH:
        return None
    if op in VARBIT:
        return 3
    if op in FOUR:
        return 4
    return SOLVED.get(op)


def _search(d, start, end, expected):
    """Depth-first over the operand width of each still-unknown opcode. Returns every solution."""
    solutions = []

    def walk(p, count, widths, out):
        if len(solutions) > 1:
            return                       # two is already enough to call it ambiguous
        if p == end:
            if count == expected:
                solutions.append((dict(widths), list(out)))
            return
        if p > end or count > expected:
            return
        if p + 2 > end:
            return
        op = int.from_bytes(d[p:p + 2], 'big')
        fixed = _fixed_width(op)
        if op in widths:
            fixed = widths[op]
        choices = (fixed,) if fixed is not None else CANDIDATE_WIDTHS
        if op == PUSH:
            choices = (None,)
        for width in choices:
            try:
                nxt, arg = _step(d, p + 2, op, width)
            except (ValueError, IndexError):
                continue
            if nxt > end:
                continue
            if op != PUSH and width is not None and op not in widths:
                widths[op] = width
                out.append((p, op, arg))
                walk(nxt, count + 1, widths, out)
                out.pop()
                del widths[op]
            else:
                out.append((p, op, arg))
                walk(nxt, count + 1, widths, out)
                out.pop()

    walk(start, 0, {}, [])
    return solutions


def decode(sid):
    d, start, end, expected = _frame(sid)
    solutions = _search(d, start, end, expected)
    if not solutions:
        raise ValueError('no operand-width assignment reproduces %d instructions ending at %d'
                         % (expected, end))
    if len(solutions) > 1:
        raise ValueError('AMBIGUOUS: more than one operand-width assignment fits')
    widths, listing = solutions[0]
    SOLVED.update(widths)
    return listing, widths, expected


if __name__ == '__main__':
    for sid in map(int, sys.argv[1:]):
        print('SCRIPT %d' % sid)
        try:
            listing, widths, expected = decode(sid)
        except Exception as exc:                                   # noqa: BLE001
            print('   ERROR %s' % exc)
            continue
        print('   %d instructions (declared %d); widths solved this script: %s'
              % (len(listing), expected,
                 ', '.join('%04x=%d' % (op, w) for op, w in sorted(widths.items()))))
        for index, (pos, op, arg) in enumerate(listing):
            print('%5d %6d %-20s %r' % (index, pos, NAMES.get(op, 'op_%04x' % op), arg))
