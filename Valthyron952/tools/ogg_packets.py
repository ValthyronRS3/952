import sys, importlib.util, hashlib
sys.dont_write_bytecode = True
spec = importlib.util.spec_from_file_location("vpe", r"C:\Users\developer\Desktop\950RevTest\tools\verify_950_player_effects.py")
vpe = importlib.util.module_from_spec(spec); spec.loader.exec_module(vpe)

def packets(data, start):
    """Reassemble Ogg logical-stream packets via the lacing table."""
    out, cur = [], bytearray()
    p = data.find(b"OggS", start)
    while p >= 0 and p + 27 <= len(data) and data[p:p+4] == b"OggS":
        nseg = data[p+26]
        table = data[p+27:p+27+nseg]
        if len(table) < nseg: break
        body_at = p + 27 + nseg
        off = body_at
        for lace in table:
            chunk = data[off:off+lace]; off += lace
            cur += chunk
            if lace != 255:
                out.append(bytes(cur)); cur = bytearray()
        p = off
    if cur: out.append(bytes(cur))
    return out

modern = vpe.Cache(r"C:\Users\developer\Desktop\950RevTest\cache", True)
raw = vpe.unpack(modern.raw(40, 25881))
cp = packets(raw, raw.find(b"OggS"))
w = open(r"C:\Users\developer\Desktop\950RevTest\temp\skills4\wiki\levelup\ogg\agility149.ogg","rb").read()
wp = packets(w, 0)
print("cache packets", len(cp), [len(x) for x in cp[:5]])
print("wiki  packets", len(wp), [len(x) for x in wp[:5]])
for i in range(min(4, len(cp), len(wp))):
    print(" packet", i, "cache", len(cp[i]), hashlib.sha256(cp[i]).hexdigest()[:16],
          "wiki", len(wp[i]), hashlib.sha256(wp[i]).hexdigest()[:16], "equal", cp[i]==wp[i])
# audio packets comparison
ca, wa = cp[3:], wp[3:]
print("audio packets cache", len(ca), "wiki", len(wa),
      "equal", ca == wa,
      "first20equal", ca[:20] == wa[:20])
