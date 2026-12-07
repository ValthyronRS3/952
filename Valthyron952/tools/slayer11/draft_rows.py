"""SKILLS11 slayer: join SlayerRowDraftProbe cache facts with the RS3 wiki Bucket infobox_monster
row of the same id and print a draft npccombat-rows-950.tsv line plus every disagreement.
Usage: python draft_rows.py <probe-output> [cache-json]"""
import json, os, subprocess, sys, urllib.parse

FIELDS = ['page_name','page_name_sub','id','name','combat_level','life_points','attack_level','ranged_level',
          'magic_level','defence_level','melee_max_hit','ranged_max_hit','magic_max_hit','is_aggressive',
          'primary_attack_style','slayer_level','slayer_experience','armour','attack_rate','melee_accuracy',
          'ranged_accuracy','magic_accuracy','combat_experience']

def bucket(npc_id, cache):
    key = str(npc_id)
    if key in cache: return cache[key]
    q = "bucket('infobox_monster').select(%s).where('id',%d).run()" % (",".join("'%s'" % f for f in FIELDS), npc_id)
    url = "https://runescape.wiki/api.php?action=bucket&format=json&query=" + urllib.parse.quote(q)
    out = subprocess.run(["curl", "-s", url], capture_output=True, text=True).stdout
    rows = json.loads(out).get("bucket", [])
    cache[key] = rows
    return rows

def main():
    probe = sys.argv[1]
    cpath = sys.argv[2] if len(sys.argv) > 2 else os.path.join(os.path.dirname(probe), "bucket-cache.json")
    cache = json.load(open(cpath)) if os.path.exists(cpath) else {}
    for line in open(probe, encoding="utf-8", errors="replace"):
        if not line.startswith("ID\t"): continue
        p = line.rstrip("\n").split("\t")
        if len(p) < 5: continue
        nid = int(p[1]); name = p[2]; cl = int(p[3])
        kv = dict(x.split("=", 1) for x in p[4:] if "=" in x)
        c26 = kv.get("p26")
        if c26 in (None, "null"):
            print("SKIP\t%d\t%s\tno class26" % (nid, name)); continue
        c26 = int(c26)
        dmg = {1: "MELEE", 2: "RANGE", 3: "MAGE"}[c26]
        accp = {1: "29", 2: "4", 3: "3"}[c26]
        store = {1: "641", 2: "643", 3: "965"}[c26]
        acc = kv.get("p" + accp); st = kv.get("p" + store)
        rows = bucket(nid, cache)
        json.dump(cache, open(cpath, "w"))
        if not rows:
            print("NOWIKI\t%d\t%s\tcl%d" % (nid, name, cl)); continue
        # prefer the version whose combat level matches the cache
        best = [r for r in rows if r.get("combat_level") == cl] or rows
        w = best[0]
        issues = []
        if len(best) > 1: issues.append("multi:" + "|".join(r["page_name_sub"] for r in best))
        if acc in (None, "null"): issues.append("no accuracy param " + accp)
        if st in (None, "null"): issues.append("no store " + store)
        if w.get("combat_level") != cl: issues.append("wiki cl %s" % w.get("combat_level"))
        wmax = {1: w.get("melee_max_hit"), 2: w.get("ranged_max_hit"), 3: w.get("magic_max_hit")}[c26]
        if st not in (None, "null") and wmax is not None and int(st) // 10 != wmax: issues.append("wiki max %s cache %s" % (wmax, int(st)//10))
        if str(w.get("armour")) != kv.get("p2865"): issues.append("wiki armour %s cache %s" % (w.get("armour"), kv.get("p2865")))
        if str(w.get("attack_rate")) != kv.get("p14"): issues.append("wiki speed %s cache %s" % (w.get("attack_rate"), kv.get("p14")))
        lvl = {1: w.get("attack_level"), 2: w.get("ranged_level"), 3: w.get("magic_level")}[c26]
        reach = "MELEE" if c26 == 1 else dmg
        lp = w.get("life_points")
        aggr = "yes" if str(w.get("is_aggressive")).lower() == "true" else "no"
        def n(v): return str(v if v not in (None, "") else 1)
        row = [str(nid), name, str(cl), reach, dmg, str(lp), str(int(st)//10 if st not in (None,"null") else wmax),
               store, n(w.get("attack_level")), n(w.get("ranged_level")), n(w.get("magic_level")), n(w.get("defence_level")),
               accp, str(acc), kv.get("p2865"), kv.get("p14"), str(c26), aggr, w["page_name_sub"]]
        print("ROW\t" + "\t".join(row) + "\t" + ("; ".join(issues)))
        print("   wiki: lvl=%s slay=%s/%s xp=%s style=%s" % (lvl, w.get("slayer_level"), w.get("slayer_experience"), w.get("combat_experience"), w.get("primary_attack_style")))

main()
