import re, sys, difflib, json
import strict
from probe import binding
def norm(mn, ops):
    ops = re.sub(r"\[rip[+-]0x[0-9a-f]+\]", "[G]", ops)
    ops = re.sub(r"0x([0-9a-f]{4,})", lambda m: "BIG" if int(m[1],16) >= 0x1000 else m[0], ops)
    if mn.startswith("j") or mn == "call": ops = re.sub(r"^(0x)?[0-9a-f]+.*$", "T", ops)
    return f"{mn} {ops}"
def body(b, o, limit=600):
    rows = strict.func_body(b, binding(b, o)['parser'])[:limit]
    return [norm(mn, ops) for _, mn, ops, _ in rows], rows
def vdiff(o, n, show=True):
    a, ra = body(950, o); c, rc = body(952, n)
    sm = difflib.SequenceMatcher(None, a, c, autojunk=False)
    diffs = [op for op in sm.get_opcodes() if op[0] != 'equal']
    if show:
        print(f'{o}->{n}: {len(a)}/{len(c)} instrs, ratio {sm.ratio():.3f}, {len(diffs)} diff blocks')
        for tag, i1, i2, j1, j2 in diffs[:25]:
            print('  -', ' ; '.join(a[i1:i2])[:200]); print('  +', ' ; '.join(c[j1:j2])[:200])
    return sm.ratio(), len(diffs)
if __name__ == '__main__':
    vdiff(int(sys.argv[1]), int(sys.argv[2]))
