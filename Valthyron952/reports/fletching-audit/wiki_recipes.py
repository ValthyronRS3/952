import os, re, sys, glob
d = r"C:\Users\developer\Desktop\950RevTest\temp\skills4\wiki\fletching"
rows = []
redirects = []
for f in sorted(glob.glob(os.path.join(d, "*.wikitext"))):
    name = os.path.basename(f)[:-9]
    t = open(f, encoding="utf-8", errors="replace").read()
    if t.lstrip().lower().startswith("#redirect"):
        redirects.append((name, re.search(r"\[\[([^\]]+)\]\]", t).group(1)))
        continue
    # find every Infobox Recipe block (handles nested braces roughly by scanning)
    for m in re.finditer(r"\{\{Infobox Recipe", t):
        i = m.start(); depth = 0; j = i
        while j < len(t):
            if t.startswith("{{", j): depth += 1; j += 2; continue
            if t.startswith("}}", j):
                depth -= 1; j += 2
                if depth == 0: break
                continue
            j += 1
        block = t[i:j]
        fields = {}
        for line in block.split("\n"):
            mm = re.match(r"\s*\|\s*([A-Za-z0-9_]+)\s*=\s*(.*)", line)
            if mm: fields[mm.group(1)] = mm.group(2).strip()
        if fields.get("skill1") and "letch" not in fields.get("skill1", "") and "letch" not in fields.get("skill2", ""):
            continue
        keep = ["skill1", "skill1lvl", "skill1exp", "ticks", "tool", "facility", "quest", "mat1", "mat1qty", "mat2", "mat2qty", "mat3", "mat3qty", "output1", "output1qty"]
        rows.append((name, {k: fields.get(k, "") for k in keep}))
    for m in re.finditer(r"\{\{Feather recipes([^}]*)\}\}", t, re.S):
        fields = {}
        for line in m.group(1).split("\n"):
            mm = re.match(r"\s*\|\s*([A-Za-z0-9_]+)\s*=\s*(.*)", line)
            if mm: fields[mm.group(1)] = mm.group(2).strip()
        rows.append((name, {"skill1": "Fletching(feather)", "skill1lvl": fields.get("lvl", ""), "skill1exp": fields.get("xp", ""), "ticks": fields.get("ticks", ""), "tool": "", "facility": "", "quest": "", "mat1": fields.get("mat1", ""), "mat1qty": fields.get("mat1qty", ""), "mat2": "Feather", "mat2qty": fields.get("mat1qty", ""), "mat3": "", "mat3qty": "", "output1": fields.get("output", ""), "output1qty": fields.get("outputqty", "")}))
print("REDIRECTS:")
for r in redirects: print("  %s -> %s" % r)
print("RECIPES:")
for name, f in rows:
    print("%s | lvl=%s xp=%s ticks=%s tool=%s fac=%s quest=%s | %s x%s + %s x%s + %s x%s -> %s x%s" % (
        name, f["skill1lvl"], f["skill1exp"], f["ticks"], f["tool"], f["facility"], f["quest"][:40], f["mat1"], f["mat1qty"] or "1", f["mat2"], f["mat2qty"] or ("1" if f["mat2"] else ""), f["mat3"], f["mat3qty"], f["output1"], f["output1qty"] or "1"))
