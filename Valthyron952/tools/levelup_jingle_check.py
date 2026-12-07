#!/usr/bin/env python3
import sys, json, importlib.util
sys.dont_write_bytecode = True
spec = importlib.util.spec_from_file_location("vpe", r"C:\Users\developer\Desktop\950RevTest\tools\verify_950_player_effects.py")
vpe = importlib.util.module_from_spec(spec); spec.loader.exec_module(vpe)
modern = vpe.Cache(r"C:\Users\developer\Desktop\950RevTest\cache", True)
legacy = vpe.Cache(r"C:\Users\developer\Desktop\Valthyron-PS\data\cache", False)
ids = json.load(open(r"C:\Users\developer\Desktop\950RevTest\temp\skills4\wiki\levelup\jingle-ids.json"))
# named music archives from the 950 enum dump
named = set()
for line in open(r"C:\Users\developer\Desktop\950RevTest\temp\skills4\wiki\levelup\music-tracks-950.tsv", encoding='utf-8'):
    parts = line.rstrip("\n").split("\t")
    if len(parts) == 3 and parts[2].isdigit(): named.add(int(parts[2]))
print("named music archives:", len(named))
for name, v in ids.items():
    if not isinstance(v, int):
        print("%-42s NO WIKI ID" % name); continue
    try:
        raw = modern.raw(40, v); ok950 = len(raw)
    except Exception as e:
        ok950 = "ABSENT"
    try:
        rawl = legacy.raw(40, v); ok910 = len(rawl)
    except Exception as e:
        ok910 = "ABSENT"
    same = (ok950 == ok910 and ok950 != "ABSENT" and modern.raw(40, v) == legacy.raw(40, v))
    head = modern.raw(40, v)[:12].hex() if ok950 != "ABSENT" else ""
    print("%-42s id=%-6d 950bytes=%-8s 910bytes=%-8s identical=%-5s namedMusic=%-5s head=%s"
          % (name, v, ok950, ok910, same, v in named, head))
