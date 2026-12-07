import sys, re
sys.path.insert(0, r"C:\Users\developer\AppData\Local\Temp\claude\C--Users-developer-Desktop-950RevTest\7a6af1fa-8953-4275-8a6e-0cc2321cb764\scratchpad\d2")
import cs2
from inspect_native947_interface_slots import reference
pats = [p.lower() for p in sys.argv[1:]]
ids = sorted(reference(12))
print("scripts", len(ids))
hits = 0
for sid in ids:
    try:
        ss = cs2.strings(sid)
    except Exception:
        continue
    for s in ss:
        low = s.lower()
        if any(p in low for p in pats):
            print("%6d  %r" % (sid, s))
            hits += 1
            break
print("hits", hits)
