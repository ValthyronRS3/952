"""Locate a server packet's parser in an original WIN64 client (capstone, no objdump).

usage: findparser.py <build 950|952> <opcode> [--dis N]
Same method as prot_server.bindings: the descriptor is bound by `lea rdx,[desc+0x10]` shortly
after `lea rax,[vtable]`; vtable+0x10 is the dispatch method (possibly a jmp thunk).
"""
import json, struct, sys
from pathlib import Path
import capstone

ROOT = Path(__file__).resolve().parents[2]


class Image:
    def __init__(self, build):
        # RS2CLIENT_EXE picks another binary of the same build (the Vulkan client has its own code layout).
        import os
        self.path = Path(os.environ["RS2CLIENT_EXE"]) if os.environ.get("RS2CLIENT_EXE") else ROOT / f"OpenNXT/data/clients/{build}/win64/original/rs2client.exe"
        self.data = self.path.read_bytes()
        d = self.data
        pe = struct.unpack_from("<I", d, 0x3c)[0]
        nsec = struct.unpack_from("<H", d, pe + 6)[0]
        opt = struct.unpack_from("<H", d, pe + 20)[0]
        self.base = struct.unpack_from("<Q", d, pe + 48)[0]
        self.secs = []
        off = pe + 24 + opt
        for _ in range(nsec):
            vsize, va, rawsize, rawptr = struct.unpack_from("<IIII", d, off + 8)
            self.secs.append((self.base + va, self.base + va + rawsize, rawptr, d[off:off + 8].rstrip(b"\0").decode()))
            off += 40
        self.md = capstone.Cs(capstone.CS_ARCH_X86, capstone.CS_MODE_64)

    def read(self, va, n):
        for a, b, raw, _ in self.secs:
            if a <= va < b:
                o = raw + va - a
                return self.data[o:o + n]
        return b""

    def dis(self, va, n):
        return list(self.md.disasm(self.read(va, n), va))


def server_table(build):
    t = json.load(open(ROOT / f"protocol-analysis/952/native{build}-registrars.json"))
    t.sort(key=lambda x: x["count"])
    return t[1]


def parser_of(img, table, opcode):
    base = int(table["descriptorBaseVA"], 16)
    stride = table["stride"]
    want = base + stride * opcode + 0x10
    a, b, raw, _ = next(s for s in img.secs if s[3] == ".text")
    text = img.data[raw:raw + (b - a)]
    pos = 0
    hits = []
    while True:
        pos = text.find(b"\x48\x8d\x15", pos)
        if pos < 0:
            break
        disp = struct.unpack_from("<i", text, pos + 3)[0]
        if a + pos + 7 + disp == want:
            hits.append(a + pos)
        pos += 1
    out = []
    for site in hits:
        back = text[site - a - 0x60: site - a]
        vt = None
        p = 0
        while True:
            p = back.find(b"\x48\x8d\x05", p)
            if p < 0:
                break
            disp = struct.unpack_from("<i", back, p + 3)[0]
            vt = site - 0x60 + p + 7 + disp
            p += 1
        if vt is None:
            continue
        dispatch = struct.unpack("<Q", img.read(vt + 16, 8))[0]
        parser = dispatch
        for ins in img.dis(dispatch, 32)[:5]:
            if ins.mnemonic == "jmp" and ins.op_str.startswith("0x"):
                parser = int(ins.op_str, 16)
                break
            if ins.mnemonic in ("call", "ret"):
                break
        out.append((site, vt, dispatch, parser))
    return out


if __name__ == "__main__":
    build, opcode = int(sys.argv[1]), int(sys.argv[2])
    img = Image(build)
    table = server_table(build)
    print("table", table["descriptorBaseVA"], "stride", table["stride"], "count", table["count"])
    for site, vt, dispatch, parser in parser_of(img, table, opcode):
        print("site %x vtable %x dispatch %x parser %x" % (site, vt, dispatch, parser))
        if "--dis" in sys.argv:
            n = int(sys.argv[sys.argv.index("--dis") + 1])
            for ins in img.dis(parser, n):
                print("%x  %-8s %s" % (ins.address, ins.mnemonic, ins.op_str))
