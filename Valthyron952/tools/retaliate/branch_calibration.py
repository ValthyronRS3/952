"""Settle the 947 branch opcodes 0x647 / 0x412 against the 950 script corpus. Read-only.

Two independent structural tests, printed together:

1. *Dispatch chains.* The compiler emits `<getvar V> <push k> <cond 1> <branch m>` for an if/else;
   chaining that shape on the SAME variable with three or more DISTINCT constants is a value
   dispatch, which is coherent only when the conditional arm is taken on EQUALITY. Script 1741
   (the run orb) is the control: it uses 0x647 over varc 119 with the four documented values
   0/1/3/4 of varp 463 and the arm for 0 assigns exactly the static graphics of 1465:19 / 1465:16.
2. *The -1 idiom.* `x != -1` / `x == -1` guards are pervasive; `x < -1` and `x >= -1` are not. An
   opcode whose comparisons are dominated by -1 is therefore equality-family.

Usage: python -B tools/retaliate/branch_calibration.py
"""
import collections
import _cache950 as cache

GETVAR, GETVARBIT, PUSH, UNCOND = 0x1ca, 0x30, 0x511, 0x713
CANDIDATES = (0x647, 0x412)


def chains(ops, branchop):
    out, n, i = [], len(ops), 0
    while i < n - 3:
        if ops[i][0] in (GETVAR, GETVARBIT) and ops[i + 1][0] == PUSH and ops[i + 2][0] == branchop \
                and ops[i + 2][1] == 1 and ops[i + 3][0] == UNCOND:
            var, seen, head = (ops[i][0], ops[i][1]), [ops[i + 1][1][1]], i
            nxt = i + 4 + ops[i + 3][1]
            while nxt < n - 3 and ops[nxt][0] == var[0] and ops[nxt][1] == var[1] \
                    and ops[nxt + 1][0] == PUSH and ops[nxt + 2][0] == branchop and ops[nxt + 2][1] == 1 \
                    and ops[nxt + 3][0] == UNCOND:
                seen.append(ops[nxt + 1][1][1])
                nxt = nxt + 4 + ops[nxt + 3][1]
            if len(set(seen)) >= 3:
                out.append((head, var, seen))
        i += 1
    return out


def main():
    ids = sorted(cache.scripts.cache.reference(12))
    hits = {op: [] for op in CANDIDATES}
    sites = collections.Counter()
    minus1 = collections.Counter()
    decoded = 0
    for sid in ids:
        try:
            instructions, _tail = cache.decode_script(sid)
        except Exception:                            # noqa: BLE001 - a refused script is simply skipped
            continue
        decoded += 1
        ops = [(op, arg) for _a, _b, op, arg, _raw in instructions]
        for op in CANDIDATES:
            for head, var, seen in chains(ops, op):
                hits[op].append((sid, head, var, seen))
        for i in range(1, len(ops) - 1):
            op = ops[i][0]
            if op in (UNCOND, PUSH) or ops[i + 1][0] != UNCOND or ops[i - 1][0] != PUSH or ops[i - 1][1][0] != 0:
                continue
            sites[op] += 1
            if ops[i - 1][1][1] == -1:
                minus1[op] += 1
    print("scripts decoded %d of %d" % (decoded, len(ids)))
    for op in CANDIDATES:
        print("opcode %#06x: %d dispatch chains (>=3 distinct constants on one variable)" % (op, len(hits[op])))
        for sid, head, var, seen in hits[op][:8]:
            kind = "varbit" if var[0] == GETVARBIT else ("varc" if (var[1] >> 24) == 2 else "varp")
            print("    script %-6d at %-4d %s %-6d values %s" % (sid, head, kind, (var[1] >> 8) & 0xffff, seen))
    print()
    for op, n in sites.most_common(12):
        print("opcode %#06x  conditional sites %6d  compared with -1 %6d (%5.1f%%)"
              % (op, n, minus1[op], 100.0 * minus1[op] / n))


if __name__ == "__main__":
    main()
