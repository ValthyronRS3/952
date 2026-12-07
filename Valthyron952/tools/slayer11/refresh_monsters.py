"""SKILLS11 slayer (28 Sep 2026): refresh resources/native950/slayer-monsters-950.tsv from the CURRENT
RS3 wiki (Bucket infobox_monster, every row) and the 2721 cache family sweep.

Usage (worktree root):
  python tools/slayer11/refresh_monsters.py <fam.txt from SlayerFamilySweepProbe> <infobox_monster_all.json> [--write]

Rules (the wiki wins every contradiction):
  1. wiki-id      an {{Infobox Monster}} version lists this npc id and publishes slayxp -> its slaylvl/slayxp
                  (a version whose combat level equals the cache level is preferred; the most common XP among
                  those versions wins, then page order).
  2. kept         no infobox version for the id publishes slayxp: the previous row is kept unchanged.
  3. wiki-name-level  (ids new in cache 2721 only) same name and combat level on any infobox with slayxp.
  4. category-min (new ids only) the lowest Slayer level of the family, 0 XP (the wiki documents none).
"""
import collections, json, sys

TABLE = "resources/native950/slayer-monsters-950.tsv"

def main():
    fam_path, wiki_path = sys.argv[1], sys.argv[2]
    write = "--write" in sys.argv
    raw = open(TABLE, "rb").read().decode("utf-8")
    eol = "\r\n" if "\r\n" in raw else "\n"
    header, table = [], collections.OrderedDict()
    for line in raw.split(eol):
        if not line: continue
        if line.startswith("#"): header.append(line); continue
        p = line.split("\t"); table[int(p[0])] = p
    fam = {}
    for line in open(fam_path, encoding="utf-8", errors="replace"):
        p = line.rstrip("\n").split("\t")
        if p[0] != "FAM": continue
        fam[int(p[1])] = (p[2], int(p[3]), int(p[4]))
    cats = set(int(l.split("	")[0]) for l in open("resources/native950/slayer-categories-950.tsv", encoding="utf-8")
               if l.strip() and not l.startswith("#"))
    # a family id outside cache enum 1563 (e.g. 16384, 2147483647 sentinels) is not a Slayer category
    for i in list(fam):
        if fam[i][2] not in cats:
            if i in table: fam[i] = (fam[i][0], fam[i][1], int(table[i][2]))
            else: del fam[i]
    wiki = json.load(open(wiki_path, encoding="utf-8"))
    byid = collections.defaultdict(list)
    byname = collections.defaultdict(list)
    for r in wiki:
        if r.get("slayer_experience") is None: continue
        for i in (r.get("id") or []): byid[i].append(r)
        byname[(r.get("name") or "").lower(), r.get("combat_level")].append(r)
    out = collections.OrderedDict()
    stats = collections.Counter(); changes = []
    ids = sorted(set(table) | set(i for i, f in fam.items() if f[0] != "null"))
    for i in ids:
        name, cl, cat = fam.get(i, (table[i][1] if i in table else None, None, int(table[i][2]) if i in table else None))
        if name is None or name == "null": continue
        old = table.get(i)
        rows = byid.get(i, [])
        pick = None
        if rows:
            same = [r for r in rows if r.get("combat_level") == cl] or rows
            xs = collections.Counter(round(float(r["slayer_experience"]) * 10) for r in same)
            best = xs.most_common(1)[0][0]
            pick = next(r for r in same if round(float(r["slayer_experience"]) * 10) == best)
        if pick is not None:
            lvl = pick.get("slayer_level") or 1
            row = [str(i), name, str(cat), str(max(1, min(120, lvl))), str(best), "wiki-id"]
        elif old is not None:
            row = list(old); row[1] = name; row[2] = str(cat)
        else:
            cand = byname.get((name.lower(), cl), [])
            if cand:
                r = cand[0]
                row = [str(i), name, str(cat), str(max(1, r.get("slayer_level") or 1)),
                       str(round(float(r["slayer_experience"]) * 10)), "wiki-name-level"]
            else:
                row = [str(i), name, str(cat), "", "0", "category-min"]
        out[i] = row
    # category-min levels for new rows
    mins = {}
    for r in out.values():
        if r[3]: mins[r[2]] = min(mins.get(r[2], 999), int(r[3]))
    for r in out.values():
        if not r[3]: r[3] = str(mins.get(r[2], 1) if mins.get(r[2], 999) != 999 else 1)
    for i, r in out.items():
        o = table.get(i)
        if o is None: stats["added"] += 1; changes.append("ADD\t" + "\t".join(r))
        elif o[3:5] != r[3:5] or o[2] != r[2]:
            stats["changed"] += 1; changes.append("CHG\t%s\t%s\tlvl %s->%s\txp10 %s->%s\t%s->%s" % (i, r[1], o[3], r[3], o[4], r[4], o[5], r[5]))
        else: stats["same"] += 1
        stats["src:" + r[5].split("+")[0]] += 1
    for c in changes: print(c)
    print("STATS", dict(stats))
    if write:
        hdr = [h for h in header]
        hdr.insert(1, "# SKILLS11 slayer (28 Sep 2026): refreshed from the CURRENT RS3 wiki Bucket infobox_monster and the 2721 cache")
        hdr.insert(2, "# family sweep by tools/slayer11/refresh_monsters.py (rules in its docstring); rows the wiki is silent on are kept.")
        text = eol.join(hdr + ["\t".join(r) for r in out.values()]) + eol
        open(TABLE, "wb").write(text.encode("utf-8"))

main()
