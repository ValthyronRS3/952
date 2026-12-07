#!/usr/bin/env python3
"""Align the 947 and 950 CS2 opcode registration orders (read-only).

Input: the two TSVs produced by cs2_registry_scan.py, plus the exact 947->950 opcode
map inferred from unchanged script programs (ui-scripts-950-evidence.json).

Method
------
Both clients register every CS2 operation by calling one helper with the opcode in r8w
and the handler thunk in rdx; the registration sites appear in source order. The 1,183
opcode pairs that the script corpus already proves are strictly increasing in BOTH
registration orders, so the two lists are one sequence with insertions and deletions.
Anchoring on those pairs and pairing the unmapped opcodes inside each gap positionally
is forced wherever the gap holds the same number of opcodes on both sides.

Leave-one-out: every anchor is removed in turn and the gap re-paired; an anchor the
alignment reproduces on its own is corroborated independently of the script corpus.

Writes only the file named by --out.
"""
import argparse, json, sys
sys.dont_write_bytecode = True


def load(path):
    rows = []
    for ln in open(path, encoding="utf-8").read().splitlines()[1:]:
        f = ln.split("\t")
        rows.append((int(f[0], 16), int(f[1], 16), int(f[2], 16)))
    return rows


def forced_pairs(o947, o950, anchors):
    """anchors: sorted list of (i947, i950). Returns (pairs, unbalanced segments)."""
    pairs = {}
    unbalanced = []
    prev = (-1, -1)
    for a in list(anchors) + [(len(o947), len(o950))]:
        g1 = list(range(prev[0] + 1, a[0]))
        g2 = list(range(prev[1] + 1, a[1]))
        if len(g1) == len(g2):
            for x, y in zip(g1, g2):
                pairs[o947[x]] = o950[y]
        elif g1 or g2:
            unbalanced.append((prev[0] + 1, a[0], prev[1] + 1, a[1], len(g1), len(g2)))
        prev = a
    return pairs, unbalanced


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--reg947", required=True)
    ap.add_argument("--reg950", required=True)
    ap.add_argument("--evidence", required=True)
    ap.add_argument("--out")
    args = ap.parse_args()

    r947 = load(args.reg947)
    r950 = load(args.reg950)
    o947 = [r[0] for r in r947]
    o950 = [r[0] for r in r950]
    h947 = {r[0]: r[1] for r in r947}
    h950 = {r[0]: r[1] for r in r950}
    i947 = {o: i for i, o in enumerate(o947)}
    i950 = {o: i for i, o in enumerate(o950)}

    ev = json.load(open(args.evidence, encoding="utf-8"))
    exact = {int(k, 16): int(v["opcode950"], 16) for k, v in ev["opcodeMap947to950"].items()}
    support = {int(k, 16): v["support"] for k, v in ev["opcodeMap947to950"].items()}

    unregistered = {"947": [hex(a) for a in exact if a not in i947],
                    "950": [hex(b) for b in exact.values() if b not in i950]}
    anchors = sorted((i947[a], i950[b]) for a, b in exact.items() if a in i947 and b in i950)
    mono = all(anchors[k][0] < anchors[k + 1][0] and anchors[k][1] < anchors[k + 1][1]
               for k in range(len(anchors) - 1))
    pairs, unbalanced = forced_pairs(o947, o950, anchors)

    # Leave-one-out corroboration of every exact mapping.
    loo = {"reproduced": [], "notForced": [], "contradicted": []}
    aset = list(anchors)
    for k, (x, y) in enumerate(aset):
        reduced = aset[:k] + aset[k + 1:]
        lo = aset[k - 1] if k else (-1, -1)
        hi = aset[k + 1] if k + 1 < len(aset) else (len(o947), len(o950))
        g1 = list(range(lo[0] + 1, hi[0]))
        g2 = list(range(lo[1] + 1, hi[1]))
        a, b = o947[x], o950[y]
        if len(g1) != len(g2):
            loo["notForced"].append(hex(a))
            continue
        got = dict(zip([o947[i] for i in g1], [o950[j] for j in g2]))
        if got.get(a) == b:
            loo["reproduced"].append(hex(a))
        else:
            loo["contradicted"].append({"947": hex(a), "exact950": hex(b),
                                        "alignment950": hex(got.get(a)) if got.get(a) is not None else None})

    newpairs = {a: b for a, b in pairs.items() if a not in exact}
    report = {
        "method": __doc__.strip(),
        "counts": {"registrations947": len(r947), "registrations950": len(r950),
                   "exactMappings": len(exact), "anchorsUsed": len(anchors),
                   "strictlyIncreasingInBoth": mono,
                   "forcedNewPairs": len(newpairs),
                   "totalCorrespondence": len(newpairs) + len(anchors),
                   "unregisteredExactOpcodes": unregistered},
        "unbalancedSegments": [
            {"range947": [s[0], s[1]], "range950": [s[2], s[3]],
             "opcodes947": [hex(o) for o in o947[s[0]:s[1]]],
             "opcodes950": [hex(o) for o in o950[s[2]:s[3]]]} for s in unbalanced],
        "leaveOneOut": {"reproduced": len(loo["reproduced"]), "notForced": loo["notForced"],
                        "contradicted": loo["contradicted"]},
        "lowSupportExactMappings": {hex(a): {"opcode950": hex(exact[a]), "support": support[a],
                                             "index947": i947.get(a), "index950": i950.get(exact[a]),
                                             "handler947": hex(h947.get(a, 0)), "handler950": hex(h950.get(exact[a], 0)),
                                             "leaveOneOut": ("reproduced" if hex(a) in loo["reproduced"]
                                                             else "notForced" if hex(a) in loo["notForced"]
                                                             else "unregistered" if a not in i947 or exact[a] not in i950
                                                             else "contradicted")}
                                    for a in sorted(exact) if support[a] <= 2},
        "alignment947to950": {hex(a): hex(b) for a, b in sorted(newpairs.items())},
        "handlers": {"947": {hex(k): hex(v) for k, v in sorted(h947.items())},
                     "950": {hex(k): hex(v) for k, v in sorted(h950.items())}},
    }
    print("registrations 947=%d 950=%d anchors=%d monotone=%s forcedNew=%d contradicted=%d notForced=%d"
          % (len(r947), len(r950), len(anchors), mono, len(newpairs),
             len(loo["contradicted"]), len(loo["notForced"])))
    for s in report["unbalancedSegments"]:
        print("UNBALANCED", s["range947"], s["opcodes947"], "|", s["range950"], s["opcodes950"])
    if args.out:
        open(args.out, "w", encoding="utf-8", newline="\n").write(json.dumps(report, indent=2) + "\n")
        print("WROTE", args.out)


if __name__ == "__main__":
    main()
