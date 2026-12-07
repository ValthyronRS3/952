import re, collections
D = r"C:\Users\developer\Desktop\950RevTest\temp\skills4\out\fletching-probe-src"

def parse_items(s):
    return [(int(q), int(i), n) for q, i, n in re.findall(r"(\d+)x(\d+)'([^']*)'", s)]

# ---- current registry ----
cur = []
for line in open(D + r"\current-recipes.txt", encoding="utf-8"):
    m = re.match(r"CUR '([^']*)' lvl=(\d+) xpBatch=([\d.]+) anim=(-?\d+) delay=(\d+) in=\[(.*?)\] out=\[(.*?)\] tools=\[(.*?)\]", line)
    if not m: continue
    cur.append(dict(label=m.group(1), lvl=int(m.group(2)), xp=float(m.group(3)), anim=int(m.group(4)), delay=int(m.group(5)),
                    inp=parse_items(m.group(6)), out=parse_items(m.group(7)), tools=[int(t) for t in m.group(8).split()]))

# ---- cache records (non-noted, non-dungeoneering) ----
cache = []
for line in open(D + r"\main.txt", encoding="utf-8"):
    m = re.match(r"REC (\d+) '([^']*)' -> (\d+) '([^']*)' lvl=(\d+) qty=(\d+) xp=(-?[\d.]+)(.*?) in=\[(.*?)\] alt=\[(.*?)\] tools=\[(.*?)\]( other=\[(.*?)\])? opts=\[(.*?)\] stack=(\w+)", line)
    if not m: continue
    flags = m.group(8) + " " + (m.group(13) or "")
    sec = re.search(r"sec2641=(\d+)", flags); req = re.search(r"2646=(\d+)", flags)
    alts = []
    for sm in re.finditer(r"struct(\d+)\{(.*?)\}", m.group(10)):
        alts.append((int(sm.group(1)), parse_items(sm.group(2))))
    tools = [(int(t), n) for t, n in re.findall(r"(\d+)'([^']*)'", m.group(11))]
    cache.append(dict(id=int(m.group(1)), name=m.group(2), out=int(m.group(3)), outname=m.group(4), lvl=int(m.group(5)), qty=int(m.group(6)),
                      xp=float(m.group(7)), peritem=("2686=" in flags), sec=int(sec.group(1)) if sec else 0, req=int(req.group(1)) if req else 0,
                      inp=parse_items(m.group(9)), alts=alts, tools=tools, opts=m.group(14), stack=m.group(15)))

def batch_xp(r):
    return round(r["xp"] * r["qty"], 2) if r["peritem"] else r["xp"]

# ---- wiki recipes ----
wiki = {}
for line in open(D + r"\wiki-recipes.txt", encoding="utf-8"):
    m = re.match(r"(\S+) \| lvl=(\S*) xp=(\S*) ticks=(\S*) tool=(.*?) fac=(.*?) quest=(.*?) \| (.*?) x(\S*) \+ (.*?) x(\S*) \+ (.*?) x(\S*) -> (.*?) x(\S*)$", line.strip().replace("[[", "").replace("]]", ""))
    if not m: continue
    out = m.group(14).strip().lower(); mat1 = m.group(8).strip().lower()
    key = (out, mat1)
    if key in wiki: continue
    wiki[key] = dict(page=m.group(1), lvl=m.group(2), xp=m.group(3), ticks=m.group(4), outqty=m.group(15), mat1=mat1, mat1qty=m.group(9), mat2=m.group(10).strip().lower(), mat2qty=m.group(11))
    wiki.setdefault((out, None), wiki[key])

def wiki_for(outname, mat1name):
    return wiki.get((outname.lower(), mat1name.lower())) or wiki.get((outname.lower(), None))

def primary(inp):
    # first non-feather, non-bowstring, non-crossbow-string input
    for q, i, n in inp:
        if i in (314, 1777, 9438, 53088): continue
        return (q, i, n)
    return inp[0] if inp else (0, 0, "")

def find_cache(out_id, prim_id):
    best = None
    for r in cache:
        if r["out"] != out_id: continue
        ids = [i for _, i, _ in r["inp"]]
        if prim_id in ids: return r
        if best is None: best = r
    return best

lines = []
lines.append("| Current recipe (label) | Product | Field | Current | Wiki | Cache (950) | Wiki page | Severity |")
lines.append("|---|---|---|---|---|---|---|---|")
matched_cache_ids = set()
for c in cur:
    oq, oid, oname = c["out"][0]
    pq, pid, pname = primary(c["inp"])
    r = find_cache(oid, pid)
    w = wiki_for(oname, pname)
    page = w["page"].replace("_", " ") if w else "-"
    if r is None:
        lines.append("| %s | %s | (no cache record) | - | - | - | %s | note |" % (c["label"], oname, page))
        continue
    matched_cache_ids.add(r["id"])
    cb = batch_xp(r)
    wx = w["xp"] if w else "?"
    wl = w["lvl"] if w else "?"
    wt = w["ticks"] if w else "?"
    issues = []
    if c["lvl"] != r["lvl"]:
        issues.append(("level", str(c["lvl"]), wl, str(r["lvl"]), "high"))
    if abs(c["xp"] - cb) > 0.051:
        issues.append(("base XP per batch", "%g" % c["xp"], wx, "%g (param2697=%g%s)" % (cb, r["xp"], " x%d items" % r["qty"] if r["peritem"] else " per batch"), "high"))
    if oq != r["qty"]:
        issues.append(("output quantity", str(oq), (w["outqty"] if w else "?"), str(r["qty"]), "high"))
    # input quantities: cache inputs are per unit record (1x) with qty outputs; current uses batch quantities
    cache_in = {i: q for q, i, _ in r["inp"]}
    for q, i, n in c["inp"]:
        if i in cache_in:
            exp = cache_in[i] * (r["qty"] if r["peritem"] or r["qty"] > 1 and i != pid else 1)
        # ammo: the cache records 1 head + 1 shaft per arrow; batches of qty
        else:
            exp = None
        if i == 314 and r["alts"]:
            exp = r["alts"][0][1][0][0] * (r["qty"] if r["peritem"] else 1)
        if i in (1777,) and r["alts"]:
            exp = 1
        if exp is not None and exp != q:
            issues.append(("input quantity of %s" % n, str(q), "?", str(exp), "high"))
    # tools
    ct = set(c["tools"]); rt = set(t for t, _ in r["tools"])
    if ct != rt:
        issues.append(("tool", str(sorted(ct)), "-", str(sorted(rt)), "medium"))
    # ticks
    try:
        wt_i = int(wt)
        if c["delay"] + 1 != wt_i:
            issues.append(("ticks per batch", str(c["delay"] + 1), str(wt_i), "(not in cache)", "medium"))
    except ValueError:
        pass
    # alternatives
    if any(s == 14981 or s == 14982 for s, _ in r["alts"]) and not any(i in (10087, 10088, 10089, 10090, 10091, 11525) for _, i, _ in c["inp"]):
        issues.append(("feather alternatives", "feather 314 only", "any feather", "struct %d: feather, yellow/red/blue/stripy/orange/wimpy feather" % r["alts"][0][0], "low"))
    if any(s == 43672 for s, _ in r["alts"]):
        issues.append(("bowstring alternatives", "bowstring 1777 only", "bowstring or fungal bowstring", "struct 43672: 1777 or 53088", "low"))
    if r["sec"]:
        issues.append(("secondary requirement", "none", "quest/unlock", "param2641=%d param2646=%d" % (r["sec"], r["req"]), "medium"))
    for f, cv, wv, kv, sev in issues:
        lines.append("| %s | %s (%d) | %s | %s | %s | %s | %s | %s |" % (c["label"], oname, oid, f, cv, wv, kv, page, sev))
open(D + r"\inaccuracies.md", "w", encoding="utf-8").write("\n".join(lines) + "\n")

# ---- missing content ----
skip_names = ("scrimshaw", "protean", "Broken dishes", "Enchantment", "Pernix", "Bow of the Last Guardian", "Sana", "Tortle", "Wooden spear", "Draconic", "Masterwork", "shavings", "Composite wood", "Hollowed", "Strengthened", "Waxed", "Mk. ", "(martial)", "Blisterwood", "Death Lotus", "Elite Death", "Eldritch", "staff (inert)", "wand (inert)", "orb (inert)", "Kebbit bolts", "Enhanced grappling", "Havensilver", "Stalker", "Black stone", "Splintering", "Deathspore", "dinarrow", "Dinarrow", "Jas ", "Ful arrow", "Wen arrow", "Bik arrow", "Tempered fungal", "Fungal bowstring", "Bundle of bamboo", "Sagaie", "Bolas")
miss = []
for r in cache:
    if r["id"] in matched_cache_ids: continue
    if r["xp"] < 0: continue
    if any(s.lower() in r["name"].lower() for s in skip_names): continue
    miss.append(r)
ml = ["| Display id | Product (output id) | Cache level | Cache base XP per batch | Batch output | Inputs per batch | Tools | Alternatives | Gate (2641/2646) | Wiki page |", "|---|---|---|---|---|---|---|---|---|---|"]
for r in miss:
    pq, pid, pname = primary(r["inp"])
    w = wiki_for(r["outname"], pname)
    page = w["page"].replace("_", " ") if w else r["outname"]
    inp = ", ".join("%dx %s (%d)" % (q * (r["qty"] if r["peritem"] else 1), n, i) for q, i, n in r["inp"])
    alts = "; ".join("struct %d: %s" % (s, ", ".join("%dx %s (%d)" % (q * (r["qty"] if r["peritem"] else 1), n, i) for q, i, n in items)) for s, items in r["alts"])
    tools = ", ".join("%s (%d)" % (n, t) for t, n in r["tools"])
    gate = ("2641=%d 2646=%d" % (r["sec"], r["req"])) if r["sec"] else "none"
    ml.append("| %d | %s (%d) | %d | %g%s | %dx | %s | %s | %s | %s | %s |" % (r["id"], r["outname"], r["out"], r["lvl"], batch_xp(r), " (%g per item)" % r["xp"] if r["peritem"] else "", r["qty"], inp, tools, alts, gate, page))
open(D + r"\missing.md", "w", encoding="utf-8").write("\n".join(ml) + "\n")
print("current", len(cur), "cache", len(cache), "matched", len(matched_cache_ids), "missing rows", len(miss))
