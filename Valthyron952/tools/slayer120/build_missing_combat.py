"""Fill missing basic Slayer combat rows only when current Wiki and paired-cache facts agree.

Usage: python tools/slayer120/build_missing_combat.py <coverage.json> <wiki.json> <audit-dir> [--write]
Run from the Valthyron952 directory. Bosses/mixed-style encounters and conflicting or
undocumented variants remain explicit refusals; existing combat rows are never replaced.
"""
import collections
import json
from pathlib import Path
import sys

# Wiki encounter review: a numeric infobox match does not implement these mandatory behaviours.
ENCOUNTER_REVIEW = {
    1128: "Twig is owned by the Troll Stronghold encounter",
    14100: "Vyrewatch guard requires the vyre weapon-immunity rules",
    19875: "Iorwerth scout kneels instead of dying and uses abilities",
}
ENCOUNTER_REVIEW.update({npc_id: "Undead troll aggression depends on worn quest disguises"
                         for npc_id in range(8377, 8393)})


def main():
    facts_path, wiki_path, audit_path = map(Path, sys.argv[1:4])
    facts = json.loads(facts_path.read_text(encoding="utf-8"))
    wiki = json.loads(wiki_path.read_text(encoding="utf-8"))
    by_id = collections.defaultdict(list)
    for entry in wiki:
        for npc_id in entry.get("id") or []:
            by_id[npc_id].append(entry)
    table = Path("resources/native950/npccombat-rows-950.tsv")
    pins = Path("resources/native950/npccombat-950.properties")
    existing = {int(line.split("\t")[0]) for line in table.read_text(encoding="utf-8").splitlines()
                if line and not line.startswith("#")}
    authored = [line.split("\t") for line in table.read_text(encoding="utf-8").splitlines()
                if line and not line.startswith("#")]
    additions, bindings, audit = [], [], []
    for fact in facts:
        if fact["supported"] or fact["id"] in existing:
            continue
        npc_id = fact["id"]
        accepted = []
        reasons = set()
        if npc_id in ENCOUNTER_REVIEW:
            reasons.add(ENCOUNTER_REVIEW[npc_id])
        elif fact["name"].lower().startswith(("vyrewatch", "vyrelord", "vyrelady")):
            reasons.add("vyre weapon-immunity review required")
        elif fact.get("transform") or fact.get("refusal") == "special attack style requires an encounter script":
            reasons.add("encounter or resolved form required")
        else:
            for entry in by_id[npc_id]:
                issues = []
                params = fact.get("params") or {}
                damage = params.get("26")
                style = {1: "melee", 2: "ranged", 3: "magic"}.get(damage)
                # Deliberately require a single documented primary style. Basic rows do not implement specials.
                if not style or entry.get("primary_attack_style") != style:
                    issues.append("wiki/cache style mismatch")
                if entry.get("combat_level") != fact["combat_level"]:
                    issues.append("combat level mismatch")
                if (entry.get("name") or "").lower() != fact["name"].lower():
                    issues.append("identity name mismatch")
                if entry.get("combat_level", 0) >= 200:
                    issues.append("encounter review required")
                lp = entry.get("life_points")
                if not isinstance(lp, int) or lp < 10 or lp % 10:
                    issues.append("invalid or missing life points")
                for key in ("attack_level", "ranged_level", "magic_level", "defence_level"):
                    if not isinstance(entry.get(key), int) or entry[key] < 1:
                        issues.append("invalid or missing " + key)
                if entry.get("is_aggressive") not in ("true", "false"):
                    issues.append("undocumented aggression")
                accuracy_param = {1: 29, 2: 4, 3: 3}.get(damage)
                max_store = {1: 641, 2: 643, 3: 965}.get(damage)
                for field, param in (("attack_rate", 14), ("armour", 2865),
                                     (str(style) + "_accuracy", accuracy_param)):
                    if entry.get(field) is None or entry.get(field) != params.get(str(param)):
                        issues.append(field + " mismatch or missing")
                maximum = entry.get(str(style) + "_max_hit")
                cached_maximum = params.get(str(max_store))
                if not isinstance(maximum, int) or maximum < 1 or not isinstance(cached_maximum, int) or cached_maximum // 10 != maximum:
                    issues.append("max hit mismatch or missing")
                reach = {1: "MELEE", 2: "RANGE", 3: "MAGE"}.get(damage)
                # Damage type alone does not establish range: some spiders bite for ranged damage.
                # Retain an authored reach, or the unambiguous reach of an already authored same-name,
                # same-level sibling. Otherwise require a dedicated encounter/range review.
                if damage in (2, 3):
                    inherited = fact.get("inherited_style")
                    siblings = {r[3] for r in authored if r[1].lower() == fact["name"].lower()
                                and int(r[2]) == fact["combat_level"] and r[4] == reach}
                    if inherited in ("MELEE", reach):
                        reach = inherited
                    elif len(siblings) == 1:
                        reach = next(iter(siblings))
                    else:
                        issues.append("undocumented attack reach")
                if issues:
                    reasons.update(issues)
                    continue
                damage_name = {1: "MELEE", 2: "RANGE", 3: "MAGE"}[damage]
                row = [npc_id, fact["name"], fact["combat_level"], reach, damage_name, lp, maximum, max_store,
                       entry["attack_level"], entry["ranged_level"], entry["magic_level"], entry["defence_level"],
                       accuracy_param, params[str(accuracy_param)], params["2865"], params["14"], damage,
                       "yes" if entry["is_aggressive"] == "true" else "no", entry["page_name_sub"],
                       "Slayer120 2026-10-03: exact wiki id and cache combat parameters"]
                accepted.append(row)
        unique = {tuple(row[:18]) for row in accepted}
        if len(unique) == 1:
            additions.append("\t".join(map(str, accepted[0])))
            bindings.append("npc.%d=%s" % (npc_id, fact["sha256"]))
            status = "added"
        else:
            status = "; ".join(sorted(reasons)) if reasons else "wiki id missing or ambiguous"
        audit.append({"id": npc_id, "name": fact["name"], "status": status})
    audit_path.mkdir(parents=True, exist_ok=True)
    (audit_path / "combat-row-audit.json").write_text(json.dumps(audit, indent=2) + "\n", encoding="utf-8")
    (audit_path / "combat-row-additions.tsv").write_text("\n".join(additions) + "\n", encoding="utf-8")
    if "--write" in sys.argv:
        for path, lines in ((table, additions), (pins, bindings)):
            if not lines:
                continue
            original = path.read_bytes()
            eol = b"\r\n" if b"\r\n" in original else b"\n"
            content = eol.join(line.encode("utf-8") for line in lines) + eol
            path.write_bytes(original.rstrip(b"\r\n") + eol + b"# Slayer120: current RS3 Wiki and paired-cache verified additions, 2026-10-03." + eol + content)
    print("Matched %d missing combat variants; %d unresolved (see audit)." % (len(additions), len(audit) - len(additions)))


if __name__ == "__main__":
    main()
