#!/usr/bin/env python3
"""Read-only: why each CS2 script the previous pass refused now decodes.

For the seven 950 scripts (and the one 947 script) that the 2026-09-20 pass could not
decode, name the unknown opcodes, the operand width the client's own registration flag
gives them, the 947 counterpart the registration alignment forces, and the decoded
instruction count against the script's own footer.

Writes only the file named by --output.
"""
import argparse, sys
from pathlib import Path
sys.dont_write_bytecode = True
HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parent))
import verify_950_ui_scripts as V

REFUSED950 = [2162, 3503, 7909, 13281, 15232, 15322, 15340]
REFUSED947 = [2162]
# The unknown opcodes each script carried, from reports/cs2-950-self-check.txt of 2026-09-20.
UNKNOWN950 = {2162: [0x4e1, 0x1f9], 3503: [0x582], 7909: [0x521], 13281: [0x862],
              15232: [0x105, 0x77, 0x8e], 15322: [0x3a0], 15340: [0x1b7]}
UNKNOWN947 = {2162: [0x21, 0x6d0]}


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--output")
    args = ap.parse_args()
    old = V.all_scripts(str(V.OLD_CACHE))
    new = V.all_scripts(str(V.PROJECT / "cache"))
    old_decoded = {}
    for sid, data in old.items():
        try:
            old_decoded[sid] = V.decode(data)
        except (ValueError, IndexError):
            pass
    votes, mapping = V.collections.defaultdict(V.collections.Counter), {}
    for sid, (ins, tail) in old_decoded.items():
        data = old[sid]; other = new.get(sid)
        if other is None or data[:ins[0][0]] != other[:ins[0][0]]:
            continue
        cursor = ins[0][0]; pairs = []
        for p, q, op, arg, raw in ins:
            code = int.from_bytes(other[cursor:cursor + 2], "big"); cursor += 2
            width = len(raw) + (1 if op in V.THREE else 0)
            cand = other[cursor:cursor + width]; cursor += width
            same = (len(cand) == width and int.from_bytes(cand, "big") == arg) if op in V.THREE else cand == raw
            if not same:
                break
            pairs.append((op, code))
        else:
            if other[cursor:] != tail:
                continue
            for op, code in pairs:
                votes[op][code] += 1
    for op, c in votes.items():
        top, n = c.most_common(1)[0]
        if n >= 1 and n / sum(c.values()) >= 0.995:
            mapping[op] = top
    mapping[0x576] = 0x443
    inverse = {v: k for k, v in mapping.items()}
    reg = V.align_registrations(mapping)
    full = dict(mapping)
    full.update({int(k, 16): int(v, 16) for k, v in reg["alignment947to950"].items()})
    back = {v: k for k, v in full.items()}
    lines = ["Scripts the 2026-09-20 pass refused, and what settles each of them", ""]
    lines.append("947 (1 script):")
    for sid in REFUSED947:
        ins, tail = V.decode(old[sid])
        lines.append("  947 %d: %d instructions, footer %d" % (sid, len(ins), V.footer(old[sid])[1]))
        for op in UNKNOWN947[sid]:
            lines.append("      opcode 0x%03x  client flag %s  width %d  occurrences in this script %d"
                         % (op, "wide" if op in V.WIDE947 else "narrow", V.WIDTHS947[op],
                            sum(1 for i in ins if i[2] == op)))
    lines.append("")
    lines.append("950 (7 scripts):")
    for sid in REFUSED950:
        ins, tail = V.decode(new[sid], inverse, V.WIDTHS950_CLIENT)
        lines.append("  950 %d: %d instructions, footer %d" % (sid, len(ins), V.footer(new[sid])[1]))
        for op in UNKNOWN950[sid]:
            a = back.get(op)
            lines.append("      opcode 0x%03x  client flag %s  width %d  947 counterpart %s (%s)"
                         % (op, "wide" if op in V.WIDE950 else "narrow", V.WIDTHS950_CLIENT[op],
                            hex(a) if a is not None else "none (new in 950)",
                            "exact seed pair" if a in mapping and mapping[a] == op else "registration alignment"))
    text = "\n".join(lines) + "\n"
    print(text)
    if args.output:
        Path(args.output).write_text(text, encoding="utf-8", newline="\n")
        print("WROTE", args.output)


if __name__ == "__main__":
    main()
