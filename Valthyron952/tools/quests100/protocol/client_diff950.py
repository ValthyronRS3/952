"""Read-only: where the deployed 950 client differs from the original, by PE section and VA.

quests100 protocol pass (verification fix). Prints every differing byte run with its section and virtual
address, and names the field when a difference falls in the PE headers / section table.

Usage: python client_diff950.py [original.exe] [deployed.exe]
"""
import struct
import sys

ORIGINAL = r"C:\Users\developer\Desktop\950RevTest\OpenNXT\data\clients\950\win64\original\rs2client.exe"
DEPLOYED = r"C:\Users\developer\Desktop\950RevTest\client\rs2client.exe"
SECTION_FIELDS = {8: ("VirtualSize", 4), 12: ("VirtualAddress", 4), 16: ("SizeOfRawData", 4),
                  20: ("PointerToRawData", 4), 24: ("PointerToRelocations", 4), 28: ("PointerToLinenumbers", 4),
                  32: ("NumberOfRelocations", 2), 34: ("NumberOfLinenumbers", 2), 36: ("Characteristics", 4)}


def main():
    a = open(sys.argv[1] if len(sys.argv) > 1 else ORIGINAL, "rb").read()
    b = open(sys.argv[2] if len(sys.argv) > 2 else DEPLOYED, "rb").read()
    assert len(a) == len(b), "sizes differ"
    pe = struct.unpack_from("<I", a, 0x3C)[0]
    nsec = struct.unpack_from("<H", a, pe + 6)[0]
    optsz = struct.unpack_from("<H", a, pe + 20)[0]
    base = struct.unpack_from("<Q", a, pe + 24 + 24)[0]
    checksum = pe + 24 + 64
    table = pe + 24 + optsz
    secs = []
    for i in range(nsec):
        o = table + 40 * i
        vsize, va, rsize, raw = struct.unpack_from("<IIII", a, o + 8)
        secs.append((a[o:o + 8].rstrip(b"\0").decode(), va, raw, rsize))

    def where(fo):
        for name, va, raw, rsize in secs:
            if raw <= fo < raw + rsize:
                return name, base + va + fo - raw
        return "headers", base + fo

    diffs = [i for i in range(len(a)) if a[i] != b[i]]
    print("differing bytes: %d" % len(diffs))
    print("PE checksum (file 0x%x): original 0x%x, deployed 0x%x" % (checksum, struct.unpack_from("<I", a, checksum)[0],
                                                                  struct.unpack_from("<I", b, checksum)[0]))
    runs = []
    for fo in diffs:
        name, va = where(fo)
        if runs and runs[-1][0] == name and va - runs[-1][2] <= 16:
            runs[-1][2] = va
            runs[-1][3] += 1
        else:
            runs.append([name, va, va, 1])
    per = {}
    for name, lo, hi, n in runs:
        per.setdefault(name, [lo, hi, 0])
        per[name][0] = min(per[name][0], lo)
        per[name][1] = max(per[name][1], hi)
        per[name][2] += n
        extra = ""
        if name == "headers" and table <= lo - base < table + 40 * nsec:
            entry = (lo - base - table) // 40
            rel = lo - base - table - 40 * entry
            for off, (field, width) in SECTION_FIELDS.items():
                if off <= rel < off + width:
                    fmt = "<H" if width == 2 else "<I"
                    at = table + 40 * entry + off
                    extra = "  (section %s %s 0x%x -> 0x%x)" % (secs[entry][0], field, struct.unpack_from(fmt, a, at)[0],
                                                              struct.unpack_from(fmt, b, at)[0])
        print("run %-8s 0x%x..0x%x %4d byte(s)%s" % (name, lo, hi, n, extra))
    for name, (lo, hi, n) in per.items():
        print("total %-8s %5d byte(s) 0x%x..0x%x" % (name, n, lo, hi))


if __name__ == "__main__":
    main()
