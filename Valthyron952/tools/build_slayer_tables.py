"""Build the Slayer runtime tables under resources/native950/ from committed evidence.

Run from the worktree root:
    python tools/build_slayer_tables.py

Inputs (all committed):
    reports/slayer-audit-evidence/slayer-categories-r6.tsv       cache sweep (round 6, tools/npccombat/SlayerSweepProbe.java):
                                                                 npcId, name, combat, param50, ..., idSafe, profile, ..., tablePlaced
    reports/slayer-audit-evidence/slayer-categories.tsv          the fourth-pass sweep, used only when the r6 sweep is absent
    reports/slayer-audit-evidence/slayer-categories-enum1563.tsv cache enum 1563: categoryId -> name
    reports/slayer-audit-evidence/wiki-monster-infoboxes.tsv     RS3 {{Infobox Monster}} per npc id
    reports/slayer-audit-evidence/wiki-monster-infoboxes-r6.tsv  round-6 re-reads (npccombat), same columns
    reports/slayer-audit-evidence/wiki-monster-byname.tsv        (wiki name, combat level) -> slayxp
    reports/slayer-audit-evidence/wiki-master-assignments.tsv    Module:Slayer assignments/<Master>

Outputs:
    resources/native950/slayer-categories-950.tsv
    resources/native950/slayer-monsters-950.tsv
    resources/native950/slayer-assignments-950.tsv
    resources/native950/slayer-masters-950.tsv
    resources/native950/slayer-gear-950.tsv
"""
import os
import re
import sys

EV = "reports/slayer-audit-evidence"
OUT = "resources/native950"

# ---------------------------------------------------------------- masters ---
# Source: RS3 [[Slayer Masters]] and [[Template:Slayer masters table]] (per task / 10th / 50th points,
# combat and Slayer requirements, map pins). NPC ids and SHA-256 identities: reports/.../masters.tsv.
# enabled=0 rows are parsed and validated but never offer assignments.
MASTERS = [
    # npcId, name,        combat, slayer, points, x,    y,    plane, spawn, enabled, quest
    (8461, "Turael", 0, 0, 0, 2890, 3548, 0, 1, 1, ""),
    (8462, "Spria", 0, 0, 0, 2890, 3548, 0, 0, 1, ""),
    (1597, "Vannaka", 30, 0, 2, 3146, 9913, 0, 0, 1, ""),
    (8464, "Mazchna", 50, 0, 4, 3512, 3509, 0, 1, 1, ""),
    (8465, "Achtryn", 50, 0, 4, 3512, 3509, 0, 0, 1, ""),
    (1598, "Chaeldar", 75, 0, 10, 2444, 4431, 0, 1, 1, "Lost City"),
    (7780, "Sumona", 90, 35, 12, 3358, 2993, 0, 0, 1, "Smoking Kills"),
    (8466, "Duradel", 100, 50, 15, 2869, 2982, 1, 0, 1, "Shilo Village"),
    (8467, "Lapalok", 100, 50, 15, 2869, 2982, 1, 0, 1, "Shilo Village"),
    (9085, "Kuradal", 110, 75, 18, 0, 0, 0, 0, 1, "Barbarian Training"),
    (20112, "Morvran", 120, 85, 20, 2194, 3327, 0, 1, 1, "Plague's End"),
    (26558, "Laniakea", 120, 90, 22, 3924, 4274, 0, 1, 1, ""),
    (6537, "Mandrith", 120, 95, 22, 3051, 3953, 0, 0, 1, ""),
    # Jacquelyn is the retail free-to-play master (RS3 wiki Jacquelyn: Lumbridge, 1 point per task).
    # Round 6 (npccombat): NPC 27734 is placed by the pinned Lumbridge wiki table, which is its identity
    # (Native950PlacedIdentities), so the row is enabled. addSpawn=0: the Lumbridge table places her.
    (27734, "Jacquelyn", 0, 0, 1, 3221, 3221, 0, 0, 1, ""),
    # The Raptor exists (13955/15474) but the cache definition has no Get-task/Rewards menu option,
    # so no master interaction can be routed to him.
    (13955, "The Raptor", 35, 10, 18, 3290, 3540, 0, 0, 0, "Unwelcome Guests"),
]
MASTER_MODULE = {"Turael": "Turael", "Spria": "Turael", "Vannaka": "Vannaka", "Mazchna": "Mazchna",
                 "Achtryn": "Mazchna", "Chaeldar": "Chaeldar", "Sumona": "Sumona", "Duradel": "Duradel",
                 "Lapalok": "Duradel", "Kuradal": "Kuradal", "Morvran": "Morvran", "Laniakea": "Laniakea",
                 "Mandrith": "Mandrith", "Jacquelyn": "Jacquelyn", "The Raptor": "The Raptor"}

# ------------------------------------------------------------------- gear ---
# categoryId -> (protective item ids, finishing item ids, message)
# Protective: worn or held equipment retail requires before the creature may be fought.
# Finishing:  item that must be carried to land the killing blow.
# Item ids and their real cache Slayer level requirements: reports/slayer-audit-evidence/items.tsv.
# Slayer helmet 13263 / masked earmuffs 13277 substitute for earmuffs, face mask, nose peg,
# spiny helmet and witchwood icon only ([[Slayer helmet]]); never for the mirror shield.
HELM = [13263, 13277]
GEAR = [
    (38, "Banshees", [4166] + HELM, [], "You need earmuffs or a Slayer helmet to fight banshees."),
    (41, "Aberrant spectres", [4168] + HELM, [], "You need a nose peg or a Slayer helmet to fight aberrant spectres."),
    (49, "Dust devils", [4164] + HELM, [], "You need a face mask or a Slayer helmet to fight dust devils."),
    (61, "Wall beasts", [4551] + HELM, [], "You need a spiny helmet or a Slayer helmet to fight wall beasts."),
    (80, "Cave horrors", [8923] + HELM, [], "You need a witchwood icon or a Slayer helmet to fight cave horrors."),
    (43, "Basilisks", [4156], [], "You need a mirror shield to fight basilisks."),
    (44, "Cockatrice", [4156], [], "You need a mirror shield to fight cockatrices."),
    (69, "Fever spiders", [6720], [], "You need slayer gloves to fight fever spiders."),
    (73, "Killerwatts", [7159], [], "You need insulated boots to fight killerwatts."),
    (70, "Harpie bug swarms", [7053], [], "You need a lit bug lantern to fight harpie bug swarms."),
    (111, "Gelatinous abominations", [23035], [], "You need spiked gauntlets to fight gelatinous abominations."),
    (87, "Molanisks", [10952], [], "You need a slayer bell to lure molanisks."),
    (92, "Warped tortoises", [11749, 32644], [], "You need a crystal chime to fight warped tortoises."),
    (93, "Warped terrorbirds", [11749, 32644], [], "You need a crystal chime to fight warped terrorbirds."),
    (36, "Turoth", [4158, 13290, 4160, 13280], [], "Only leaf-bladed weapons or broad ammunition can harm a turoth."),
    (45, "Kurask", [4158, 13290, 4160, 13280], [], "Only leaf-bladed weapons or broad ammunition can harm a kurask."),
    (46, "Gargoyles", [], [4162], "You need a rock hammer to finish off a gargoyle."),
    (68, "Desert lizards", [], [6696, 34961], "You need an ice cooler to finish off a desert lizard."),
    (51, "Rockslugs", [], [4161, 34960], "You need a bag of salt to finish off a rock slug."),
    (74, "Mutated zygomites", [], [7421, 7422, 7423, 7424, 7425, 7426, 7427, 7428, 7429, 7430, 7431, 34962],
     "You need fungicide spray to finish off a mutated zygomite."),
]
# Rockslugs is spelled "Rock slugs" in Module:Slayer assignments/*.
CATEGORY_ALIASES = {"rock slugs": 51}


def rows(path, skip_header=True):
    out = []
    with open(path, encoding="utf-8") as f:
        for i, line in enumerate(f):
            if not line.strip() or line.startswith("#"):
                continue
            if skip_header and i == 0:
                continue
            out.append(line.rstrip("\n").split("\t"))
    return out


def main():
    cats = {int(r[0]): r[1] for r in rows(os.path.join(EV, "slayer-categories-enum1563.tsv"), False)}
    byname = {(r[0], r[1]): r[2] for r in rows(os.path.join(EV, "wiki-monster-byname.tsv"))}
    wiki = {}
    page_levels = {}
    for r in rows(os.path.join(EV, "wiki-monster-infoboxes.tsv")):
        wiki[int(r[0])] = r
        if r[5] and r[2]:
            page_levels.setdefault(r[7], []).append((float(r[2]), r[5], r[4]))
    # Round 6 (npccombat): the infobox lines re-read for the creatures that stream authored native
    # combat rows for (tools/npccombat/wiki_infobox.py over temp/top50/wiki/r6-npccombat). A fresh
    # read wins where it names a Slayer XP or where the fourth-pass file has no row for the id
    # (the Lumbridge goblins 11232-11240 are versions of the page "Goblin (Lumbridge)").
    r6_infobox = os.path.join(EV, "wiki-monster-infoboxes-r6.tsv")
    if os.path.exists(r6_infobox):
        for r in rows(r6_infobox):
            npc = int(r[0])
            if npc not in wiki or r[5]:
                wiki[npc] = r
            if r[5] and r[2]:
                page_levels.setdefault(r[7], []).append((float(r[2]), r[5], r[4]))
    r6 = os.path.join(EV, "slayer-categories-r6.tsv")
    sweep = rows(r6 if os.path.exists(r6) else os.path.join(EV, "slayer-categories.tsv"))

    def page_of(name):
        return re.sub(r"[^A-Za-z0-9_.-]", "_", name.replace(" ", "_")) + ".wikitext"

    # ---- monsters -----------------------------------------------------
    monsters = []
    by_category_levels = {}
    for r in sweep:
        npc, name, combat, cat, style, safe, profile = int(r[0]), r[1], r[2], r[3], r[4], r[5], r[6]
        placed = len(r) > 10 and r[10] == "true"
        # Round 6 (npccombat): no `profile == "true"` filter. The fourth pass kept only creatures its
        # melee-only catalogue admitted, and the table was never regenerated when ranged and magic
        # combat landed (#10), which left 61 assignable families with no creature at all. The
        # identity filter stays: the 910 comparison OR a pinned wiki table that places the id.
        if not cat or not (safe == "true" or placed):
            continue
        cid = int(cat)
        if cid not in cats:
            continue
        w = wiki.get(npc)
        lvl, xp, src = "", "", ""
        if w and w[5]:
            lvl, xp, src = w[4], w[5], "wiki-id"
        elif (name.lower(), combat) in byname:
            xp, src = byname[(name.lower(), combat)], "wiki-name-level"
            lvl = (wiki.get(npc) or ["", "", "", "", ""])[4]
        else:
            cand = page_levels.get(page_of(name))
            if cand:
                target = float(combat) if combat.replace(".", "").isdigit() else 0.0
                best = min(cand, key=lambda c: abs(c[0] - target))
                xp, lvl, src = best[1], best[2], "wiki-variant-cl%g" % best[0]
        if not lvl and w:
            lvl = w[4]
        monsters.append([npc, name, cid, lvl, xp, src])
        if lvl:
            by_category_levels.setdefault(cid, []).append(int(float(lvl)))

    out = []
    stats = {"wiki-id": 0, "wiki-name-level": 0, "variant": 0, "category-min": 0, "none": 0}
    for npc, name, cid, lvl, xp, src in monsters:
        if not lvl:
            known = by_category_levels.get(cid)
            if known:
                lvl = str(min(known))
                src = (src + "+category-min") if src else "category-min"
                stats["category-min"] += 1
            else:
                lvl = "1"
        level = max(1, int(float(lvl)))
        xp10 = int(round(float(xp) * 10)) if xp else 0
        if src.startswith("wiki-id"):
            stats["wiki-id"] += 1
        elif src.startswith("wiki-name-level"):
            stats["wiki-name-level"] += 1
        elif src.startswith("wiki-variant"):
            stats["variant"] += 1
        elif not xp:
            stats["none"] += 1
        out.append((npc, name, cid, level, xp10, src or "none"))

    write(os.path.join(OUT, "slayer-monsters-950.tsv"),
          "# Slayer monster table, revision 950. Generated by tools/build_slayer_tables.py.",
          "# npcId\tcacheName\tcategoryId\tslayerLevel\tbaseXpTimes10\txpSource",
          "# npcId/cacheName/categoryId: 950 cache (NPC definition name and client-script param 50).",
          "# slayerLevel/baseXpTimes10: RS3 wiki {{Infobox Monster}} slaylvl/slayxp (x10, integer).",
          "# xpSource=wiki-id exact id match; wiki-name-level same name+combat level; wiki-variant-clN",
          "# nearest documented variant on the same wiki page; none = the wiki documents no Slayer XP.",
          ["%d\t%s\t%d\t%d\t%d\t%s" % m for m in sorted(out)])
    print("monsters:", len(out), stats)

    # ---- categories ---------------------------------------------------
    write(os.path.join(OUT, "slayer-categories-950.tsv"),
          "# 950 cache enum 1563 (Slayer category id -> display name). Do not edit by hand.",
          "# categoryId\tname",
          None, None, None,
          ["%d\t%s" % (k, v) for k, v in sorted(cats.items())])

    # ---- assignments --------------------------------------------------
    asg = rows(os.path.join(EV, "wiki-master-assignments.tsv"))
    by_module = {}
    for r in asg:
        cid = int(r[2])
        if cid <= 0:
            cid = CATEGORY_ALIASES.get(r[1].strip().lower(), -1)
        if cid <= 0:
            print("  UNMATCHED CATEGORY", r[1], "for", r[0]); continue
        by_module.setdefault(r[0], []).append((cid, r[1], int(r[3]), int(r[4]), int(r[5]), int(r[6]), int(r[7]), r[8]))
    lines = []
    for npcId, name, _c, _s, _p, _x, _y, _z, _sp, enabled, _q in MASTERS:
        mod = MASTER_MODULE[name]
        for cid, cname, weight, lo, hi, creq, sreq, other in sorted(by_module.get(mod, [])):
            if weight <= 0 or lo <= 0 or hi < lo or hi > 10000:
                print("  DROPPED", name, cname, weight, lo, hi); continue
            quest = "1" if other else "0"
            lines.append("%d\t%d\t%s\t%d\t%d\t%d\t%d\t%d\t%s" % (npcId, cid, cats.get(cid, cname), weight, lo, hi, creq, sreq, quest))
    write(os.path.join(OUT, "slayer-assignments-950.tsv"),
          "# Retail Slayer assignment tables, revision 950. Generated by tools/build_slayer_tables.py",
          "# from RS3 Module:Slayer assignments/<Master>. Disciples share their master's module",
          "# (Spria=Turael, Achtryn=Mazchna, Lapalok=Duradel).",
          "# masterNpcId\tcategoryId\tcategoryName\tweight\tminAmount\tmaxAmount\tcombatReq\tslayerReq\tquestGated",
          None, None,
          lines)
    print("assignments:", len(lines))

    # ---- masters ------------------------------------------------------
    write(os.path.join(OUT, "slayer-masters-950.tsv"),
          "# Slayer masters, revision 950. Requirements and points: RS3 [[Slayer Masters]] /",
          "# [[Template:Slayer masters table]]. NPC ids and identities: reports/slayer-audit-evidence/masters.tsv.",
          "# 10th task pays points*5, 50th task points*15 ([[Slayer points]]).",
          "# npcId\tname\tcombatReq\tslayerReq\tpointsPerTask\tspawnX\tspawnY\tspawnPlane\taddSpawn\tenabled\tquest",
          None, None,
          ["%d\t%s\t%d\t%d\t%d\t%d\t%d\t%d\t%d\t%d\t%s" % m for m in MASTERS])

    # ---- gear ---------------------------------------------------------
    write(os.path.join(OUT, "slayer-gear-950.tsv"),
          "# Slayer equipment gates by cache category. Item ids and their real cache Slayer level",
          "# requirements: reports/slayer-audit-evidence/items.tsv. Wiki: [[Slayer equipment]], [[Slayer helmet]].",
          "# categoryId\tcategoryName\tprotectiveItemIds\tfinishItemIds\tmessage",
          None, None, None,
          ["%d\t%s\t%s\t%s\t%s" % (c, n, ",".join(map(str, p)) or "-", ",".join(map(str, f)) or "-", m)
           for c, n, p, f, m in sorted(GEAR)])
    print("gear:", len(GEAR))


def write(path, *parts):
    body = parts[-1]
    header = [p for p in parts[:-1] if p]
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        for h in header:
            f.write(h + "\n")
        for line in body:
            f.write(line + "\n")
    print("wrote", path, len(body), "rows")


main()
