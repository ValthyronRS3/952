#!/usr/bin/env python3
"""Read-only CS2 evidence for the 950 shop screen (interface 1265), TOP50 #3 round 3.

Decodes 950 client scripts with tools/verify_950_ui_scripts.py's decoder and the opcode map saved
in protocol-analysis/ui-scripts-950-evidence.json (opcodeMap947to950), so every opcode below is
printed in the 947 numbering the project already reasons in.

Questions this answers:
  * does the shop grid lay out a fixed count, or the stock container's own size?
  * does any 1265 component, or any script that writes to 1265, address a SECOND grid or a page /
    scroll offset into the stock container?  (It does: the layout script 6087 draws TWO stacked
    sections, the upper from the container in varp 305 and the lower from the one in varp 304, and
    the cell scripts 6088/6089 own a component family each - see componentWriters below. Neither
    varp is ever written by a script, and this server sends varp 305 = -1.)
  * WHAT is that second section for?  (It is a FREE-COLLECTION section, not a second page of
    purchasable stock: script 6089 labels a cell whose container equals varp 305 "Take 1/5/10/50/
    500/All" and prints the literal price text "Free!" for it, where the varp-304 section gets
    "Buy ..." and a price from 2720 and the backpack gets "Sell ...". See secondSection below; the
    strings are lifted straight out of 6089's own decode.)
  * which scripts write text into the header components 1265:8/9/216/217?

Usage:  python tools/shops3_shop_scripts.py [--dump ID ...] [--out FILE]
Nothing is written to the cache; --out writes a derived JSON report only.
"""
import argparse, collections, json, os, sys
from pathlib import Path

sys.dont_write_bytecode = True
ROOT = Path("C:/Users/developer/Desktop/950RevTest")
sys.path.insert(0, str(ROOT / "tools"))
sys.path.insert(0, str(Path("C:/Users/developer/Desktop/AstraNXT/OpenNXT/tools")))
os.environ.setdefault("OPENNXT_CACHE_PATH", str(ROOT / "cache"))

import inspect_native947_interface_slots as cache          # noqa: E402
import importlib.util                                       # noqa: E402
spec = importlib.util.spec_from_file_location("verify950", ROOT / "tools" / "verify_950_ui_scripts.py")
verify = importlib.util.module_from_spec(spec)
spec.loader.exec_module(verify)

EVIDENCE = json.load(open(ROOT / "protocol-analysis/ui-scripts-950-evidence.json", encoding="utf-8"))
MAP = {int(k, 16): int(v["opcode950"], 16) for k, v in EVIDENCE["opcodeMap947to950"].items()}
INVERSE = {v: k for k, v in MAP.items()}
assert len(INVERSE) == len(MAP), "opcode map is not bijective"

SHOP_INTERFACE = 1265
SHOP_SCRIPTS = [2720, 6077, 6083, 6087, 6089, 6093, 12649, 12750, 17401, 1425, 6103, 6104]


def scripts():
    cache.FLAT = ROOT / "cache"
    cache.archive.cache_clear(); cache.reference.cache_clear()
    out = {}
    for sid in cache.reference(12):
        try:
            out[sid] = cache.archive(12, sid)[0]
        except Exception:
            pass
    return out


def decoded(raw):
    ok, bad = {}, {}
    for sid, data in raw.items():
        try:
            ok[sid] = verify.decode(data, INVERSE)
        except (ValueError, IndexError, KeyError) as ex:
            bad[sid] = str(ex)
    return ok, bad


def pushes(ins):
    """Every integer literal pushed by the script."""
    out = []
    for p, q, op, arg, rawb in ins:
        if op == 0x511 and isinstance(arg, tuple) and arg[0] in (0, 1):
            out.append(arg[1])
    return out


def strings(ins):
    return [arg[1] for p, q, op, arg, rawb in ins if op == 0x511 and isinstance(arg, tuple) and arg[0] == 2]


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--dump", nargs="*", type=int, default=[])
    ap.add_argument("--out")
    args = ap.parse_args()

    raw = scripts()
    ok, bad = decoded(raw)
    print("950 scripts: %d read, %d decoded, %d undecoded" % (len(raw), len(ok), len(bad)))

    report = {"scriptsRead": len(raw), "scriptsDecoded": len(ok), "undecoded": len(bad)}

    # --- who references interface 1265 at all -------------------------------------------------
    base = SHOP_INTERFACE << 16
    refs = collections.defaultdict(list)
    for sid, (ins, tail) in ok.items():
        for v in pushes(ins):
            if base <= v < base + 0x10000:
                refs[sid].append(v - base)
    print("\nscripts pushing a 1265 component hash: %d" % len(refs))
    for sid in sorted(refs):
        print("  script %-6d components %s" % (sid, sorted(set(refs[sid]))))
    report["componentWriters"] = {str(k): sorted(set(v)) for k, v in refs.items()}

    # --- who references the stock container 139 -----------------------------------------------
    holders = sorted(sid for sid, (ins, tail) in ok.items() if 139 in pushes(ins))
    print("\nscripts pushing the literal 139: %d -> %s" % (len(holders), holders[:40]))
    report["literal139"] = holders

    # --- who reads and who WRITES the shop varps ------------------------------------------------
    # varp 304 carries the stock container of the grid's LOWER section and varp 305 the container of
    # the upper one (6087 is called with both; 6088/6089 pick components 1265:14-18 when the
    # container they are handed is varp 305's, and 1265:20-25 otherwise). If the client could page
    # or switch a container by itself it would have to write one of those varps; nothing does, so
    # both are the server's choice - and this server sends varp 305 = -1, drawing one section.
    # The upper section is NOT a second page of stock: 6089 prices it "Free!" and labels it
    # "Take ...", so a truncated store's rows cannot go there. See secondSection below.
    GETVAR, SETVAR = 0x1ca, 0x195
    varps = {}
    for varp, what in ((303, "buy/sell tab"), (304, "stock container (lower section)"),
                       (305, "free-collection container (upper section; 'Free!' / 'Take ...')"),
                       (306, "currency code"), (301, "shop flags"), (299, "shop flags")):
        packed = varp << 8
        readers = sorted(sid for sid, (ins, tail) in ok.items()
                         if packed in [a for p, q, op, a, rb in ins if op == GETVAR])
        writers = sorted(sid for sid, (ins, tail) in ok.items()
                         if packed in [a for p, q, op, a, rb in ins if op == SETVAR])
        varps[str(varp)] = {"what": what, "readers": readers, "writers": writers}
        print("\nvarp %-4d (%s): read by %d scripts %s" % (varp, what, len(readers), readers))
        print("           written by %d scripts %s" % (len(writers), writers))
    report["shopVarps"] = varps

    # --- the four components the 910 branch writes the shop name into ---------------------------
    header = {}
    for comp in (8, 9, 216, 217):
        h = (SHOP_INTERFACE << 16) | comp
        users = sorted(sid for sid, (ins, tail) in ok.items() if h in pushes(ins))
        header[str(comp)] = {"hash": h, "writers": users}
        print("component %d:%-4d hash %-10d addressed by %s" % (SHOP_INTERFACE, comp, h, users or "NOTHING"))
    report["headerComponents"] = header

    # --- the shop scripts themselves -----------------------------------------------------------
    report["shopScripts"] = {}
    for sid in SHOP_SCRIPTS:
        if sid not in ok:
            print("\nscript %d: %s" % (sid, "MISSING" if sid not in raw else "UNDECODED " + bad.get(sid, "")))
            report["shopScripts"][str(sid)] = {"status": "missing" if sid not in raw else "undecoded"}
            continue
        ins, tail = ok[sid]
        ints = pushes(ins)
        row = {
            "instructions": len(ins),
            "arguments": [int.from_bytes(tail[n:n + 2], "big") for n in (10, 12, 14)],
            "locals": [int.from_bytes(tail[n:n + 2], "big") for n in (4, 6, 8)],
            "calls": sorted({a for p, q, op, a, rb in ins if op == 0x895}),
            "getvar": sorted({a for p, q, op, a, rb in ins if op == 0x1ca}),
            "setvar": sorted({a for p, q, op, a, rb in ins if op == 0x195}),
            "literals": sorted(set(ints)),
            "strings": strings(ins),
        }
        report["shopScripts"][str(sid)] = row
        print("\nscript %-6d instructions=%-5d args=%s locals=%s" % (sid, len(ins), row["arguments"], row["locals"]))
        print("   calls   %s" % row["calls"])
        print("   getvar  %s   setvar %s" % (row["getvar"], row["setvar"]))
        print("   strings %s" % row["strings"][:8])

    # --- what the SECOND (varp 305) section is for ------------------------------------------------
    # 6089 draws one cell. Its first act is to choose a component family by comparing the container
    # it was handed to varp 305 (instructions 12-15), and its options and price text are chosen by
    # the same comparison further down: instructions 189-246 for the options and 484-489 for the
    # price. The three families are exclusive and are laid down in this order in the decode.
    section = {}
    if 6089 in ok:
        labels = strings(ok[6089][0])
        families = {"varp305": [], "backpack93": [], "varp304": []}
        which = None
        for text in labels:
            if text.startswith("Take "): which = "varp305"
            elif text.startswith("Sell "): which = "backpack93"
            elif text.startswith("Buy "): which = "varp304"
            else: continue
            families[which].append(text)
        section = {
            "cellScript": 6089,
            "picksFamilyBy": "comparing its container argument to varp 305 (getvar 78080)",
            "optionLabels": families,
            "varp305PriceText": "Free!" if "Free!" in labels else None,
            "varp304PriceSource": "gosub 2720" if 2720 in [a for p, q, op, a, rb in ok[6089][0] if op == 0x895] else None,
            "verdict": ("the varp-305 section is a FREE-COLLECTION section - its cells are labelled "
                        "'Free!' and offer Take 1/5/10/50/500/All - not a second page of purchasable "
                        "stock, so a truncated store's overflow rows cannot honestly be put in it"),
        }
        print("\nsecond section (varp 305): options %s, price text %r -> %s"
              % (families["varp305"], section["varp305PriceText"], section["verdict"]))
    report["secondSection"] = section

    for sid in args.dump:
        print("\n===== SCRIPT %d =====" % sid)
        if sid not in ok:
            print("  not decoded: %s" % bad.get(sid, "missing"))
            continue
        ins, tail = ok[sid]
        print("  locals=%s arguments=%s tail=%s" % (
            [int.from_bytes(tail[n:n + 2], "big") for n in (4, 6, 8)],
            [int.from_bytes(tail[n:n + 2], "big") for n in (10, 12, 14)],
            tail.hex()))
        for i, line in enumerate(verify.lines(ins)):
            print("  %4d %s" % (i, line))

    if args.out:
        Path(args.out).write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")
        print("\nWROTE %s" % args.out)


if __name__ == "__main__":
    main()
