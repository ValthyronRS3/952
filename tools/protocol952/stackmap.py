"""Map the frames of an nxtclienterror report to server packet parsers of an original client.

usage: stackmap.py <build> <decoded.bin>
The report is: message, NUL, u8 0, u8 count, one 8-byte header word, then <count> big-endian RVAs.
"""
import json, re, struct, sys, bisect
from pathlib import Path
sys.path.insert(0, str(Path(__file__).parent))
from findparser import Image, server_table, ROOT

def all_parsers(img, table):
    base = int(table["descriptorBaseVA"], 16); stride = table["stride"]; n = table["count"]
    a, b, raw, _ = next(s for s in img.secs if s[3] == ".text")
    text = img.data[raw:raw + (b - a)]
    out = {}
    pos = 0
    while True:
        pos = text.find(b"\x48\x8d\x15", pos)
        if pos < 0: break
        tgt = a + pos + 7 + struct.unpack_from("<i", text, pos + 3)[0]
        off = tgt - base - 0x10
        if 0 <= off < stride * n and off % stride == 0:
            op = off // stride
            back = text[pos - 0x60:pos]; vt = None; p = 0
            while True:
                p = back.find(b"\x48\x8d\x05", p)
                if p < 0: break
                vt = a + pos - 0x60 + p + 7 + struct.unpack_from("<i", back, p + 3)[0]; p += 1
            if vt is not None:
                d = img.read(vt + 16, 8)
                if len(d) == 8:
                    dispatch = struct.unpack("<Q", d)[0]; parser = dispatch
                    for ins in img.dis(dispatch, 32)[:5]:
                        if ins.mnemonic == "jmp" and ins.op_str.startswith("0x"): parser = int(ins.op_str, 16); break
                        if ins.mnemonic in ("call", "ret"): break
                    out[op] = parser
        pos += 1
    return out

def frames(path):
    b = Path(path).read_bytes(); z = b.index(b"\0")
    count = b[z + 2]  # then one 8-byte header word, then <count> big-endian 8-byte RVAs, innermost first
    return b[:z].decode(), [int.from_bytes(b[z + 12 + i * 8: z + 20 + i * 8], "big") for i in range(count)]

if __name__ == "__main__":
    build = int(sys.argv[1]); img = Image(build); table = server_table(build)
    parsers = all_parsers(img, table)
    names = {}
    tr = ROOT / "logs/wire952-trace.log"
    if tr.exists():
        for line in open(tr):
            m = re.match(r"\S+ (\S+) 950:(\d+) 952:(\d+)", line)
            if m: names[int(m[3]) if build == 952 else int(m[2])] = m[1]
    starts = sorted((va, op) for op, va in parsers.items())
    keys = [s[0] for s in starts]
    msg, fr = frames(sys.argv[2]); print(msg, "| parsers found", len(parsers))
    for i, rva in enumerate(fr):
        va = img.base + rva
        j = bisect.bisect_right(keys, va) - 1
        note = ""
        if j >= 0 and va - keys[j] < 0x4000:
            op = starts[j][1]; note = "near parser op %d %s (+0x%x)" % (op, names.get(op, "?"), va - keys[j])
        print("#%02d rva %9x  %s" % (i, rva, note))
