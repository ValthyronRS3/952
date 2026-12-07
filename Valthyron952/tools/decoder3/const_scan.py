#!/usr/bin/env python3
"""Read-only: list every executable-section instruction carrying a given immediate.

Used to find a decoder by one of its distinctive literals (e.g. the IF1 component
option-mask loop masks its accumulator with 0xfff and compares it against 0xfff).
Prints address, mnemonic and operands so nearby hits can be clustered by hand.
"""
import argparse, os, sys
sys.dont_write_bytecode = True
sys.path.insert(0, os.environ.get("REV950_TOOLS", r"C:\Users\developer\Desktop\950RevTest\tools"))
import dis950
from capstone import x86


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("value")
    ap.add_argument("--rev", default="950")
    ap.add_argument("--mnemonics", default="")
    ap.add_argument("--cluster", type=int, default=0, help="only print hits within N bytes of another hit")
    args = ap.parse_args()
    want = int(args.value, 0)
    keep = set(args.mnemonics.split(",")) if args.mnemonics else None
    img = dis950.Image(dis950.EXE_950 if args.rev == "950" else dis950.EXE_947)
    hits = []
    for name, sva, vsz, data, ex in img.secs:
        if not ex:
            continue
        for i in dis950._disasm_resync(img, data, sva):
            if keep and i.mnemonic not in keep:
                continue
            for op in i.operands:
                if op.type == x86.X86_OP_IMM and op.imm == want:
                    hits.append((i.address, i.mnemonic, i.op_str))
                    break
    if args.cluster:
        near = [h for k, h in enumerate(hits)
                if (k and h[0] - hits[k - 1][0] <= args.cluster)
                or (k + 1 < len(hits) and hits[k + 1][0] - h[0] <= args.cluster)]
        hits = near
    for a, m, o in hits:
        print("%x  %-8s %s" % (a, m, o))
    print("# %d hits" % len(hits))


if __name__ == "__main__":
    main()
