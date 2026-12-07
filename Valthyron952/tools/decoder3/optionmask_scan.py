#!/usr/bin/env python3
"""Read-only census of the 950 component version extension and option mask.

The 950 client reads the option mask as a 32-bit big-endian integer for every format >= 6
and as a 24-bit one below that (rs2client.exe 0x14034057f vs 0x1403405be, both feeding the
same local), so the version extension ends one byte earlier than the first reading of this
cache assumed. This tool measures the consequence over the whole index: which components
actually set a bit above 24, and what the extension's own fields hold.

Client field walk for the bytes between the type block and the option mask
(rs2client.exe 0x1403404ba..0x1403405e7):
  format >= 6 : one 32-bit BE integer; only its low u16 is kept (component+0x8e), -1 = unset,
                otherwise resolved in the global registry built by 0x140146f80 and indexed by
                0x1401ce130, and on a non-null entry the component's virtual at vtable+0x100 runs
  format >= 9 : one byte, stored at component+0x40
  then        : the option mask itself

Writes only the file named by --output.
"""
import argparse, collections, os, sys
from pathlib import Path
sys.dont_write_bytecode = True
HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parent))
import verify_950_components as C
import verify_950_ui_scripts as cs


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--cache", default=str(C.DEFAULT_CACHE))
    ap.add_argument("--output")
    args = ap.parse_args()
    cs.cache.FLAT = Path(args.cache)
    cs.cache.archive.cache_clear()
    cs.cache.reference.cache_clear()
    lines = []
    wide = []
    total = 0
    ext = collections.Counter()
    fmt9 = collections.Counter()
    kept = collections.Counter()
    for iid in cs.cache.reference(3):
        files = cs.cache.archive(3, iid)
        items = files.items() if isinstance(files, dict) else enumerate(files)
        for cid, raw in items:
            if not raw:
                continue
            try:
                d = C.decode(raw)
            except Exception:
                continue
            if d.get("undecodedType") or d.get("_consumed") != len(raw):
                continue
            total += 1
            g = d.get("gapBytes")
            if not g:
                continue
            b = bytes.fromhex(g)
            om = d["optionMask"]
            if om > 0xFFFFFF:
                wide.append((iid, cid, d["type"], d["format"], om, g))
            if len(b) >= 5:
                ext[int.from_bytes(b[-5:-3], "big")] += 1
                k = int.from_bytes(b[-3:-1], "big")
                kept[k] += 1
                fmt9[b[-1]] += 1
    lines.append("950 component option mask / version extension census (read-only)")
    lines.append("components decoded exactly: %d; with a version extension: %d" % (total, sum(fmt9.values())))
    lines.append("")
    lines.append("option mask bits above 24 (lost by the previous 24-bit reading): %d components" % len(wide))
    for iid, cid, t, f, om, g in sorted(wide):
        lines.append("  %d:%d type=%d format=%d optionMask=0x%08x extension=%s" % (iid, cid, t, f, om, g))
    lines.append("")
    lines.append("extension field 1 (discarded high half of the 32-bit integer): %s"
                 % sorted(ext.items(), key=lambda kv: -kv[1])[:8])
    lines.append("extension field 2 (kept u16, registry id; 65535 = unset): %d distinct, top %s"
                 % (len(kept), sorted(kept.items(), key=lambda kv: -kv[1])[:10]))
    lines.append("extension field 3 (format >= 9 byte at component+0x40): %s"
                 % sorted(fmt9.items(), key=lambda kv: -kv[1])[:8])
    text = "\n".join(lines) + "\n"
    print(text)
    if args.output:
        Path(args.output).write_text(text, encoding="utf-8", newline="\n")
        print("WROTE", args.output)


if __name__ == "__main__":
    main()
