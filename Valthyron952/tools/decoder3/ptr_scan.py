#!/usr/bin/env python3
"""Read-only: find every 8-byte little-endian occurrence of a VA in the image.

A C++ client dispatches per-widget-type decoders through vtables, so a decode body
has no direct call site; the way in is the vtable slot that holds its address.
Prints the containing section, the slot VA, and the neighbouring slots.
"""
import argparse, os, sys
sys.dont_write_bytecode = True
sys.path.insert(0, os.environ.get("REV950_TOOLS", r"C:\Users\developer\Desktop\950RevTest\tools"))
import dis950


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("value")
    ap.add_argument("--rev", default="950")
    ap.add_argument("--around", type=int, default=0, help="also print N slots either side")
    args = ap.parse_args()
    va = int(args.value, 0)
    img = dis950.Image(dis950.EXE_950 if args.rev == "950" else dis950.EXE_947)
    pat = va.to_bytes(8, "little")
    n = 0
    for name, sva, vsz, data, ex in img.secs:
        idx = 0
        while True:
            idx = data.find(pat, idx)
            if idx < 0:
                break
            slot = sva + idx
            print("%x  [%s]%s" % (slot, name, "  (unaligned)" if slot % 8 else ""))
            for k in range(-args.around, args.around + 1):
                o = idx + k * 8
                if k and 0 <= o <= len(data) - 8:
                    print("    %+3d  %x -> %x" % (k, sva + o, int.from_bytes(data[o:o + 8], "little")))
            n += 1
            idx += 1
    print("# %d pointer hits" % n)


if __name__ == "__main__":
    main()
