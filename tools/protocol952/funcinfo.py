"""funcinfo.py <build> <rva> [...]: function bounds (.pdata), strings it references, and the calls around the address."""
import struct, sys
from pathlib import Path
sys.path.insert(0, str(Path(__file__).parent))
from findparser import Image

def pdata(img):
    d = img.data; pe = struct.unpack_from("<I", d, 0x3c)[0]
    rva, size = struct.unpack_from("<II", d, pe + 24 + 112 + 3 * 8)
    raw = img.read(img.base + rva, size)
    return [struct.unpack_from("<III", raw, i) for i in range(0, len(raw) - 11, 12)]

def cstr(img, va):
    s = img.read(va, 96)
    if not s: return None
    z = s.find(b"\0")
    if z < 4: return None
    s = s[:z]
    return s.decode("latin1") if all(32 <= c < 127 for c in s) else None

def func_of(funcs, rva):
    import bisect
    i = bisect.bisect_right([f[0] for f in funcs], rva) - 1
    return funcs[i] if i >= 0 and funcs[i][0] <= rva < funcs[i][1] else None

if __name__ == "__main__":
    img = Image(int(sys.argv[1])); funcs = sorted(pdata(img))
    for arg in sys.argv[2:]:
        rva = int(arg, 16); f = func_of(funcs, rva)
        if not f: print("%x: no function" % rva); continue
        start, end = f[0], f[1]
        strs = []; before = []
        for ins in img.dis(img.base + start, end - start):
            if "rip" in ins.op_str and ins.mnemonic == "lea":
                try:
                    disp = int(ins.op_str.split("rip")[1].replace("]", "").replace(" ", ""), 16)
                    s = cstr(img, ins.address + ins.size + disp)
                    if s and s not in strs: strs.append(s)
                except ValueError: pass
            if ins.address < img.base + rva: before.append(ins)
        print("%x: func %x-%x (+0x%x, size 0x%x)" % (rva, start, end, rva - start, end - start))
        for ins in before[-6:]: print("      %x  %-6s %s" % (ins.address - img.base, ins.mnemonic, ins.op_str))
        for s in strs[:12]: print("      str:", s)
