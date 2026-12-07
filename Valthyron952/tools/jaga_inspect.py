import sys, importlib.util
sys.dont_write_bytecode = True
spec = importlib.util.spec_from_file_location("vpe", r"C:\Users\developer\Desktop\950RevTest\tools\verify_950_player_effects.py")
vpe = importlib.util.module_from_spec(spec); spec.loader.exec_module(vpe)
modern = vpe.Cache(r"C:\Users\developer\Desktop\950RevTest\cache", True)
for aid in (25881, 11796):
    raw = modern.raw(40, aid)
    print("archive", aid, "rawlen", len(raw), "rawhead", raw[:16].hex())
    try:
        data = vpe.unpack(raw)
        print("  unpacked", len(data), "head", data[:64].hex())
        print("  ascii", "".join(chr(c) if 32 <= c < 127 else "." for c in data[:96]))
        print("  OggS at", data.find(b"OggS"))
    except Exception as e:
        print("  unpack failed:", e)
