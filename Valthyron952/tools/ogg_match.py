import sys, importlib.util, hashlib
sys.dont_write_bytecode = True
spec = importlib.util.spec_from_file_location("vpe", r"C:\Users\developer\Desktop\950RevTest\tools\verify_950_player_effects.py")
vpe = importlib.util.module_from_spec(spec); spec.loader.exec_module(vpe)

def ogg_payload(data, start=0):
    """Concatenate every Ogg page's segment payload, ignoring serial/CRC/granule."""
    out = bytearray(); p = data.find(b"OggS", start)
    if p < 0: return b""
    pages = 0
    while p >= 0 and p + 27 <= len(data):
        if data[p:p+4] != b"OggS": break
        nseg = data[p+26]
        table = data[p+27:p+27+nseg]
        if len(table) < nseg: break
        size = sum(table)
        body = data[p+27+nseg:p+27+nseg+size]
        if len(body) < size: break
        out += body; pages += 1
        p = p + 27 + nseg + size
    return bytes(out), pages

modern = vpe.Cache(r"C:\Users\developer\Desktop\950RevTest\cache", True)
raw = vpe.unpack(modern.raw(40, 25881))
c, cp = ogg_payload(raw, raw.find(b"OggS"))
w = open(r"C:\Users\developer\Desktop\950RevTest\temp\skills4\wiki\levelup\ogg\agility149.ogg","rb").read()
o, op = ogg_payload(w)
print("cache payload", len(c), "pages", cp, "sha", hashlib.sha256(c).hexdigest()[:16])
print("wiki  payload", len(o), "pages", op, "sha", hashlib.sha256(o).hexdigest()[:16])
print("equal:", c == o)
print("wiki is prefix of cache:", c.startswith(o), " cache prefix of wiki:", o.startswith(c))
n = min(len(c), len(o))
same = next((i for i in range(n) if c[i] != o[i]), n)
print("common prefix bytes:", same, "of", n)
print("cache OggS count:", raw.count(b"OggS"), "wiki OggS count:", w.count(b"OggS"))
