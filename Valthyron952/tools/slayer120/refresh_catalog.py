"""Refresh Slayer catalog from the 2026-10-03 RS3 Wiki and read-only cache evidence.

Run from Valthyron952: python tools/slayer120/refresh_catalog.py [--write]
The previous table is retained where the wiki is silent. New NPCs require a
cache family, or an exact wiki id/name/combat match and a wiki Slayer category.
Missing XP remains zero, never estimated from life points. Zero-weight wiki
assignments are reported rather than turned into randomly assignable tasks.
"""
import collections
import json
from pathlib import Path
import re
import sys

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "resources/native950"
EV = ROOT / "tools/slayer11/evidence"
DATE = "2026-10-03"
MASTERS = {"Turael": [8461, 8462], "Mazchna": [8464, 8465], "Vannaka": [1597],
           "Chaeldar": [1598], "Sumona": [7780], "Duradel": [8466, 8467], "Kuradal": [9085],
           "Morvran": [20112], "Laniakea": [26558], "Mandrith": [6537], "Jacquelyn": [27734],
           "The_Raptor": [13955]}


def table(name):
    return [line.split("\t") for line in (OUT / name).read_text(encoding="utf-8-sig").splitlines()
            if line and not line.startswith("#")]


def emit(name, headers, rows):
    text = "\n".join(headers + ["\t".join(map(str, row)) for row in rows]) + "\n"
    if "--write" in sys.argv:
        (OUT / name).write_bytes(text.encode("utf-8"))


def main():
    cats = {int(key): name for key, name in re.findall(r"(?:\{|, )(\d+)=([^,}]+)",
            (EV / f"cache2721-enum1563-{DATE}.txt").read_text())}
    assert len(cats) == 183 and cats[196] == "Sanguine werewolves" and cats[197] == "Ravenous strigoi"
    names = {name.lower(): cid for cid, name in cats.items()}
    names["rock slugs"] = names["rockslugs"]
    fam = {}
    for line in (EV / "cache2721-slayer-families.txt").read_text().splitlines():
        p = line.split("\t")
        if p[0] == "FAM" and p[2] != "null" and int(p[4]) in cats:
            fam[int(p[1])] = (p[2], int(p[3]), int(p[4]))
    wiki = json.loads((EV / f"wiki-infobox-monster-bucket-{DATE}.json").read_text(encoding="utf-8-sig"))
    byid, byname = collections.defaultdict(list), collections.defaultdict(list)
    for row in wiki:
        for npc in row.get("id", []):
            byid[npc].append(row)
        byname[row.get("name", "").lower(), row.get("combat_level")].append(row)
    old = {int(row[0]): row for row in table("slayer-monsters-950.tsv")}
    monsters = dict(old)
    for npc, (name, combat, category) in sorted(fam.items()):
        rows = [row for row in byid[npc] if row.get("slayer_experience") is not None]
        source = "wiki-id"
        if not rows and npc not in old:
            rows = [row for row in byname[name.lower(), combat] if row.get("slayer_experience") is not None]
            source = "wiki-name-level"
        if rows:
            rows = [row for row in rows if row.get("combat_level") == combat] or rows
            most_common = collections.Counter(round(row["slayer_experience"] * 10) for row in rows).most_common(1)[0][0]
            pick = next(row for row in rows if round(row["slayer_experience"] * 10) == most_common)
            monsters[npc] = [str(npc), name, str(category), str(max(1, pick.get("slayer_level") or 1)),
                             str(most_common), source]
        elif npc not in old:
            documented_levels = [row.get("slayer_level") for row in byid[npc] if row.get("slayer_level")]
            level = min(documented_levels) if documented_levels else min(
                [int(row[3]) for row in old.values() if int(row[2]) == category] or [1])
            monsters[npc] = [str(npc), name, str(category), str(level), "0",
                             "wiki-id-level-no-xp" if documented_levels else "category-min"]

    # Some real monsters have no cache param50; use exact cache identity and the
    # wiki's explicit task category, never a guessed name/family substring.
    cache_probe = (EV / f"cache2721-missing-wiki-monsters-{DATE}.txt").read_text()
    cache_probe += (EV / f"cache2721-level-only-monsters-{DATE}.txt").read_text()
    for npc, name, combat, options in re.findall(r"^(\d+)\t([^\t]+)\tcb=(\d+)\tsize=\d+\topts=(.*)$", cache_probe, re.M):
        npc, combat = int(npc), int(combat)
        if npc in monsters or "Attack" not in options.split("|"):
            continue
        matches = [row for row in byid[npc] if row.get("name", "").lower() == name.lower()
                   and row.get("combat_level") == combat
                   and (row.get("slayer_experience", 0) > 0 or row.get("slayer_level", 1) > 1)
                   and any(c.lower() in names for c in row.get("slayer_category", []))]
        if len({(row.get("slayer_level") or 1, row.get("slayer_experience")) for row in matches}) != 1:
            continue
        pick = matches[0]
        category = next(names[c.lower()] for c in pick["slayer_category"] if c.lower() in names)
        monsters[npc] = [str(npc), name, str(category), str(max(1, pick.get("slayer_level") or 1)),
                         str(round(pick.get("slayer_experience", 0) * 10)),
                         "wiki-id-category" if pick.get("slayer_experience") is not None else "wiki-id-category-no-xp"]

    # Nonassignable quests, encounters and guild targets still require Slayer
    # levels. Keep them separate: a level requirement does not grant a task or XP.
    level_only = {}
    for npc, name, combat, options in re.findall(r"^(\d+)\t([^\t]+)\tcb=(\d+)\tsize=\d+\topts=(.*)$", cache_probe, re.M):
        npc, combat = int(npc), int(combat)
        if npc in monsters or "Attack" not in options.split("|"):
            continue
        matches = [row for row in byid[npc] if row.get("name", "").lower() == name.lower()
                   and row.get("combat_level") == combat and row.get("slayer_level", 1) > 1]
        if len({row["slayer_level"] for row in matches}) == 1:
            pick = matches[0]
            level_only[npc] = [npc, name, pick["slayer_level"], pick["page_name_sub"]]

    assignments, skipped = [], []
    for master, ids in MASTERS.items():
        text = (EV / f"modules-{DATE}" / f"mod_{master}.lua").read_text(encoding="utf-8-sig")
        for task, body in re.findall(r'\["((?:[^"\\]|\\.)+)"\]\s*=\s*\{(.*?)\n\t\},?', text, re.S):
            task = task.replace("\\'", "'")
            cid = names.get(task.lower())
            nums = {key: int(value) for key, value in re.findall(r"\b(min|max|weight|combat|slayer)\s*=\s*(\d+)", body)}
            if cid is None or not all(key in nums for key in ("min", "max", "weight")):
                raise ValueError(f"Unmapped assignment {master}/{task}")
            if nums["weight"] == 0:
                skipped.append([master, cid, task, nums])
                continue
            other = re.search(r'''other\s*=\s*(['"])((?:\\.|(?!\1).)*)\1''', body)
            gated = int(bool(other and other.group(2).strip()))
            for master_id in ids:
                assignments.append([str(master_id), str(cid), cats[cid], str(nums["weight"]), str(nums["min"]),
                                    str(nums["max"]), str(nums.get("combat", 0)), str(nums.get("slayer", 0)), str(gated)])

    # Explicit wiki task credit covers both cached-family and supplemental NPCs.
    assignable = {int(row[1]) for row in assignments}
    credits = {}
    for row in wiki:
        for category in row.get("slayer_category", []):
            cid = names.get(category.lower())
            if cid not in assignable:
                continue
            for npc in row.get("id", []):
                if npc in monsters and int(monsters[npc][2]) != cid:
                    credits.setdefault((cid, npc), row["page_name_sub"])
    # Preserve older mappings to cached NPCs outside the monster metadata table.
    for cid, npc, page in table("slayer-task-credit-950.tsv"):
        credits.setdefault((int(cid), int(npc)), page)

    additions = [row for npc, row in sorted(monsters.items()) if npc not in old]
    changes = [[npc, old[npc][3:5], row[3:5]] for npc, row in sorted(monsters.items())
               if npc in old and old[npc][3:5] != row[3:5]]
    previous_asg = {(r[0], r[1]): r for r in table("slayer-assignments-950.tsv")}
    changed_asg = [r for r in assignments if previous_asg.get((r[0], r[1])) != r]
    report = dict(wiki_variants=len(wiki), categories=len(cats), monsters=len(monsters),
                  assignments=len(assignments), credits=len(credits), level_only_requirements=len(level_only), added_monsters=additions,
                  changed_monsters=changes, changed_assignments=changed_asg, zero_weight_assignments=skipped)
    print(json.dumps(report, indent=2))
    if "--write" in sys.argv:
        (EV / f"catalog-refresh-{DATE}.json").write_text(json.dumps(report, indent=2) + "\n")
    emit("slayer-categories-950.tsv", ["# Cache enum 1563 verified 2026-10-03; generated by tools/slayer120/refresh_catalog.py.",
         "# categoryId\tname"], sorted(cats.items()))
    emit("slayer-monsters-950.tsv", ["# RS3 Wiki infobox_monster and cache family sweep; refreshed 2026-10-03.",
         "# Generated by tools/slayer120/refresh_catalog.py. Missing wiki XP stays zero; existing undocumented rows retained.",
         "# wiki-id-category: exact cache/wiki ID, name and combat; task category supplied by wiki because cache has no family.",
         "# npcId\tcacheName\tcategoryId\tslayerLevel\tbaseXpTimes10\txpSource"], [r for _, r in sorted(monsters.items())])
    if changed_asg or len(assignments) != len(previous_asg):
        emit("slayer-assignments-950.tsv", ["# RS3 Wiki Module:Slayer assignments/<Master>, fetched 2026-10-03.",
             "# Generated by tools/slayer120/refresh_catalog.py. Zero-weight wiki placeholders are excluded.",
             "# masterNpcId\tcategoryId\tcategoryName\tweight\tminAmount\tmaxAmount\tcombatReq\tslayerReq\tquestGated"], assignments)
    emit("slayer-task-credit-950.tsv", ["# Extra task credit from RS3 Wiki infobox_monster slayer_category, refreshed 2026-10-03.",
         "# Generated by tools/slayer120/refresh_catalog.py. Own catalog/cache family always credits.",
         "# taskCategory\tnpcId\twikiPage"], [(cid, npc, page) for (cid, npc), page in sorted(credits.items())])
    emit("slayer-level-requirements-950.tsv", ["# Nonassignable encounters: exact Wiki/cache ID, name and combat matches, 2026-10-03.",
         "# Generated by tools/slayer120/refresh_catalog.py. Requirements only; no task categories or Slayer XP are granted.",
         "# npcId\tcacheName\tslayerLevel\twikiPage"], [r for _, r in sorted(level_only.items())])


if __name__ == "__main__":
    main()
