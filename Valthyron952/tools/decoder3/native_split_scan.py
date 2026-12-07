#!/usr/bin/env python3
"""Read-only re-derivation of the native widget (types 11/12/13/15/16) block boundaries.

For every one of the 143 records the type block is treated as an opaque run of k bytes and
every k in [0, record length) is tried against the common tail (version extension, 32-bit
option mask, option keys, opBase, options, pause text, drag fields, target verb/cursors,
mouse-over cursor, params, 25 hooks, 5 transmit lists); the k values at which the tail
consumes the record exactly are kept.

The client decodes the type block in one virtual per component class, taking only the
component, the buffer and the format (rs2client.exe: the call at 0x1403404ba through
vtable+0x48), so a type's block length is one constant per (type, format) pair and cannot
vary per record. This tool therefore reports the feasible k per record SPLIT BY FORMAT, so
the "could the layout differ between format 9 and format 11?" loophole is measured rather
than assumed.

Writes only the file named by --output.
"""
import argparse, collections, sys
from pathlib import Path
sys.dont_write_bytecode = True
HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parent))
import verify_950_components as C
import verify_950_ui_scripts as cs

TYPES = (11, 12, 13, 15, 16)


def feasible(raw):
    """Every opaque block length at which the common tail consumes this record exactly."""
    out = []
    saved = dict(C.NATIVE_OPAQUE)
    try:
        for k in range(0, len(raw)):
            C.NATIVE_OPAQUE.clear()
            C.NATIVE_OPAQUE.update({t: k for t in TYPES})
            try:
                d = C.decode(raw)
            except Exception:
                continue
            if not d.get("undecodedType") and d.get("_consumed") == len(raw):
                out.append(k)
    finally:
        C.NATIVE_OPAQUE.clear()
        C.NATIVE_OPAQUE.update(saved)
    return out


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--cache", default=str(C.DEFAULT_CACHE))
    ap.add_argument("--output")
    args = ap.parse_args()
    cs.cache.FLAT = Path(args.cache)
    cs.cache.archive.cache_clear()
    cs.cache.reference.cache_clear()
    rows = []
    for iid in cs.cache.reference(3):
        files = cs.cache.archive(3, iid)
        items = files.items() if isinstance(files, dict) else enumerate(files)
        for cid, raw in items:
            if not raw or len(raw) < 2:
                continue
            t = raw[1] & 0x7F
            if t not in TYPES:
                continue
            rows.append((iid, cid, t, raw[0], feasible(raw), len(raw)))
    lines = ["Native widget block boundaries: feasible opaque-block lengths per record",
             "records: %d" % len(rows), ""]
    per = collections.defaultdict(list)
    for iid, cid, t, fmt, ks, n in rows:
        per[(t, fmt)].append((iid, cid, ks, n))
    for (t, fmt), group in sorted(per.items()):
        common = set(group[0][2])
        for _, _, ks, _ in group:
            common &= set(ks)
        unique = [g for g in group if len(g[2]) == 1]
        lines.append("type %-2d format %-3d records %-3d  k feasible for EVERY record of this (type,format): %s"
                     % (t, fmt, len(group), sorted(common)))
        lines.append("    records with a unique k: %d %s"
                     % (len(unique), sorted({g[2][0] for g in unique})))
        multi = collections.Counter(tuple(g[2]) for g in group)
        lines.append("    feasible sets: %s" % sorted(multi.items()))
    lines.append("")
    lines.append("Per-record detail (interface:component type format feasible-k length):")
    for iid, cid, t, fmt, ks, n in sorted(rows):
        lines.append("  %d:%d type=%d format=%d k=%s len=%d" % (iid, cid, t, fmt, ks, n))
    text = "\n".join(lines) + "\n"
    print("\n".join(lines[:2 + 2 * len(per)]))
    if args.output:
        Path(args.output).write_text(text, encoding="utf-8", newline="\n")
        print("WROTE", args.output)


if __name__ == "__main__":
    main()
