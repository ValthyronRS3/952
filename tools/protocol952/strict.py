"""Strict comparison of a parser and its callees (depth-limited) between 950 and 952.

Keeps immediates and memory displacements (byte offsets, transforms, shifts). Only absolute code/data
addresses are normalised, since those always move between builds. Identical => same wire layout.
"""
import re, sys, json
from probe import img, binding


def norm_ins(mn, ops):
    ops = re.sub(r"\[rip[+-]0x[0-9a-f]+\]", "[rip+ADDR]", ops)
    if mn.startswith("j") or mn == "call":
        ops = re.sub(r"^(0x)?[0-9a-f]+(\s*<.*>)?$", "TARGET", ops)
    return f"{mn} {ops}"


strict_limit = [12]


def func_body(b, addr):
    """Instructions of the function at addr plus any chunks reached by jumps that are not function starts."""
    starts = set(img(b).starts) - img(b).chained
    todo, done, rows_all = [addr], set(), []
    while todo:
        a = todo.pop(0)
        if a in done: continue
        if len(rows_all) >= strict_limit[0] or abs(a - addr) > 0x20000: continue
        rows = _chunk_rows(b, a)
        for r in rows: done.add(r[0])
        rows_all.append(rows)
        # fall-through into a chained continuation chunk (no jump instruction)
        if rows and rows[-1][1] not in ("ret", "jmp", "int3"):
            f = img(b).func(rows[-1][0])
            if f and f[1] in img(b).chained and f[1] not in done:
                todo.append(f[1])
        for ra, mn, ops, t in rows:
            if mn.startswith("j") and re.fullmatch(r"(0x)?[0-9a-f]+", ops.strip()):
                tgt = int(ops, 16)
                if tgt not in done and tgt not in starts:
                    todo.append(tgt)
    # order chunks by discovery, flatten
    out = []
    for rows in rows_all: out += rows
    return out


def _chunk_rows(b, addr):
    f = img(b).func(addr)
    lo, hi = f if f else (addr, addr + 0x200)
    rows = img(b).dis(lo, hi)
    if not f:
        # cut at first ret
        cut = []
        for r in rows:
            cut.append(r)
            if r[1] == "ret":
                break
        rows = cut
    return rows


def callees(rows):
    out = []
    for a, mn, ops, t in rows:
        if mn == "call" and re.fullmatch(r"(0x)?[0-9a-f]+", ops.strip()):
            out.append(int(ops, 16))
    return out


def tree(b, addr, depth, seen=None):
    seen = seen if seen is not None else set()
    if addr in seen:
        return []
    seen.add(addr)
    rows = func_body(b, addr)
    sig = [norm_ins(mn, ops) for _, mn, ops, _ in rows]
    res = [(addr, sig)]
    if depth > 0:
        for c in callees(rows):
            res += tree(b, c, depth - 1, seen)
    return res


def compare(addr950, addr952, depth=2):
    t0, t1 = tree(950, addr950, depth), tree(952, addr952, depth)
    if len(t0) != len(t1):
        return False, f"callee count {len(t0)} vs {len(t1)}"
    for (a0, s0), (a1, s1) in zip(t0, t1):
        if s0 != s1:
            # first difference
            for i, (x, y) in enumerate(zip(s0, s1)):
                if x != y:
                    return False, f"differs in {a0:#x}/{a1:#x} at instr {i}: {x} | {y}"
            return False, f"length differs in {a0:#x}/{a1:#x}"
    return True, f"{len(t0)} functions identical"


if __name__ == "__main__":
    o, n = int(sys.argv[1]), int(sys.argv[2])
    print(compare(binding(950, o)['parser'], binding(952, n)['parser'], int(sys.argv[3]) if len(sys.argv) > 3 else 2))
