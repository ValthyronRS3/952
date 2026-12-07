#!/usr/bin/env python3
import sys, importlib.util, json
sys.dont_write_bytecode = True
spec = importlib.util.spec_from_file_location("vpe", r"C:\Users\developer\Desktop\950RevTest\tools\verify_950_player_effects.py")
vpe = importlib.util.module_from_spec(spec); spec.loader.exec_module(vpe)
legacy = vpe.Cache(r"C:\Users\developer\Desktop\Valthyron-PS\data\cache", False)
modern = vpe.Cache(r"C:\Users\developer\Desktop\950RevTest\cache", True)

def groups(cache, index):
    try:
        return sorted(cache.reference(index).keys())
    except Exception as e:
        return "ERR %s" % e

for index in (6, 11, 40):
    g = groups(legacy, index)
    print("910 index %d: %s" % (index, ("count=%d min=%s max=%s" % (len(g), g[0], g[-1])) if isinstance(g, list) and g else g))
for index in (6, 11, 40):
    g = groups(modern, index)
    print("950 index %d: %s" % (index, ("count=%d min=%s max=%s" % (len(g), g[0], g[-1])) if isinstance(g, list) and g else g))

l11 = groups(legacy, 11)
m40 = groups(modern, 40)
if isinstance(l11, list) and isinstance(m40, list):
    m40s = set(m40)
    print("910 index11 groups (first 120):", l11[:120])
    print("910 index11 count:", len(l11))
    missing = [g for g in l11 if g not in m40s]
    print("910 index11 ids absent from 950 index40:", len(missing), missing[:40])
    # size comparison for the legacy level-up jingle ids
    ids = [30,38,66,48,58,56,52,34,70,44,42,40,36,64,54,46,28,68,61,10,60,50,32,301,417]
    for i in sorted(set(ids)):
        try:
            a = legacy.raw(11, i)
            la = len(a)
        except Exception as e:
            la = "ERR"
        try:
            b = modern.raw(40, i)
            lb = len(b)
        except Exception as e:
            lb = "ERR"
        print("  jingle id %-4d 910/index11 bytes=%-10s 950/index40 bytes=%s" % (i, la, lb))
