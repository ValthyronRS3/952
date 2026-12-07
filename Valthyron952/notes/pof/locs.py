import sys
sys.path.insert(0, r"C:/Users/developer/Desktop/950RevTest/tools")
import map950
names = {}
for line in open(r"C:/Users/developer/Desktop/950RevTest/dumps/objects.txt", encoding="utf-8"):
    if line.startswith("#"): continue
    p = line.rstrip("\n").split("\t")
    if len(p) >= 2 and p[0].isdigit(): names[int(p[0])] = p[1]
rx, ry = int(sys.argv[1]), int(sys.argv[2])
flt = sys.argv[3].lower() if len(sys.argv) > 3 else None
gid, st, locs = map950.load_region(rx, ry)
seen = {}
for (i, lx, ly, pl, sh, rot) in locs:
    n = names.get(i, "?")
    if n in ("<unnamed>", "?", "null") and not flt: continue
    if flt and flt not in n.lower() and flt != "all": continue
    print(i, n, rx*64+lx, ry*64+ly, pl, sh, rot)
