#!/usr/bin/env python3
"""Join the combat2 cache probe against the RS3 wiki infobox_monster bucket rows and emit the
per-row correction table, its definition pins and the refusal list.

A wiki row is applied to an NPC only when the join is unambiguous AND the live cache corroborates
it, so a stale or wrong-version bucket row cannot silently rewrite a creature:

  1. exactly one infobox row in the cached bucket claims that npc id (the pin ids inside wiki map
     tables can be stale; identity is taken from the infobox);
  2. the row's `armour` equals the definition's cache param 2865 - the same guard
     Native950MeleeTrainingNpcs already uses, because the wiki field and the cache param are the
     same number - and the row's `combat_level` equals the definition's combat level;
  3. the corrected field is present, in range, and actually differs from what ships today.

Per-field rules beyond that:

  * life points  - the wiki figure. The cache stores none, so the wiki is the only source.
  * attack style - applied only in the RANGE/MAGE -> MELEE direction. The profile's style selects
    the attack REACH (MELEE 1 tile, otherwise 7). Demoting a ranged/magic row the wiki calls melee
    only ever shortens the reach, so it is safe; promoting a melee row would hand, say, a giant
    spider a seven-tile reach, and nothing publishes a per-creature reach. The other direction is
    handled by the damage type below and never by the style column.
  * damage type - round 2: the combat-triangle damage type, split off from the reach. The wiki's
    `primary_attack_style` is a DAMAGE TYPE, not a reach: RS3 giant spiders and scorpions deal
    Ranged-typed damage and ghosts deal Magic-typed damage while all of them still walk up and
    bite. It is applied to a melee-reach row only when the cache's OWN combat class (param 26:
    1 melee, 2 ranged, 3 magic) types the creature the same way - two independent sources, the same
    bar the melee maximum hit has to clear - and only when the authored Ranged/Magic level the
    promoted type would select is positive, so a promotion can never drop a creature's combat row.
    The reach stays exactly what shipped and is listed as the remaining approximation.
  * aggressive   - the wiki flag.
  * melee max hit - the engine value is taken from the cache's own melee max-hit store (param 641,
    life points x10) and only when the wiki's melee max hit independently corroborates it to the
    wiki's own rounding. Two sources agreeing is the bar; neither alone is enough, and there is
    never a blanket rescale.
  * neverTolerant - the creatures the wiki's Aggressiveness page names as never becoming tolerant
    (or never without an item this engine does not model), matched by exact cache name.

Everything that fails a rule is written to the refusal list with the reason, never guessed.

Usage: build_rows.py <probe.tsv> <bucket.json> <out.tsv> <out.properties> <out-refused.tsv>
                     <out-damagetype.tsv>
"""
import json
import sys

STYLES = {"melee": "MELEE", "ranged": "RANGE", "magic": "MAGE"}
# Cache param 26, the definition's own combat class. Values seen on this revision's NPC
# definitions; 17 (necromancy) has no engine style and is never a corroboration.
COMBAT_CLASS = {1: "MELEE", 2: "RANGE", 3: "MAGE"}
# The wiki's per-type maximum-hit field and the cache's max-hit store for each damage type.
TYPED_MAX = {"RANGE": ("ranged_max_hit", "p643"), "MAGE": ("magic_max_hit", "p965")}
# The authored npcstats.json level a promoted damage type would make the creature attack with.
TYPED_LEVEL = {"RANGE": "rng", "MAGE": "mag"}

# Exact cache names of the creatures the RS3 wiki "Aggressiveness" page places in
# "That never become tolerant", or in "With items" (which says those monsters "will never become
# tolerant of a player after a period of time" without the required item - an item this engine does
# not model, so they are never tolerant here). Prefix match on the cache name, case-insensitive.
NEVER_TOLERANT = [
    ("Edimmu", "Aggressiveness#That never become tolerant"),
    ("Exiled kalphite", "Aggressiveness#That never become tolerant"),
    ("Tormented demon", "Aggressiveness#That never become tolerant"),
    ("Warped terrorbird", "Aggressiveness#That never become tolerant"),
    ("Revenant ", "Aggressiveness#With items"),
    ("Vyrewatch", "Aggressiveness#With items"),
    ("Vyrelord", "Aggressiveness#With items"),
    ("Vyrelady", "Aggressiveness#With items"),
    # Living rock creatures are deliberately NOT here. The same "With items" paragraph opens
    # "Without the required items, all monsters listed here will never become tolerant of a player
    # after a period of time, EXCEPT FOR LIVING ROCK CREATURES", so without a magic golem or shark
    # outfit they still go docile on the ordinary timer. Flagging them never-tolerant would invert
    # the one creature the wiki singles out (verify-fix, 21 September 2026).
    # Ape Atoll, named by the Ape Atoll page's own creature links (greegree not modelled).
    ("Monkey Guard", "Ape Atoll"),
    ("Monkey guard", "Ape Atoll"),
    ("Monkey Archer", "Ape Atoll"),
    ("Monkey Zombie", "Ape Atoll"),
    ("Monkey knife fighter", "Ape Atoll"),
    ("Padulah", "Ape Atoll"),
]


def read_tsv(path):
    with open(path, encoding="utf-8") as f:
        head = f.readline().rstrip("\n").split("\t")
        return [dict(zip(head, line.rstrip("\n").split("\t"))) for line in f if line.strip()]


def num(value):
    if value is None or isinstance(value, bool):
        return None
    if isinstance(value, (int, float)):
        return int(value)
    text = str(value).replace(",", "").strip()
    try:
        return int(text)
    except ValueError:
        return None


def corroboration(param, wiki_max):
    """How the cache's own max-hit store for a promoted damage type stands against the wiki's."""
    if param is None:
        return "the cache publishes no max-hit store for this damage type"
    if wiki_max is None or wiki_max <= 0:
        return "the wiki publishes no maximum for this damage type"
    if wiki_max not in (param // 10, (param + 5) // 10):
        return ("cache %d life points vs wiki %d; the cache is retail for this revision"
                % (param // 10, wiki_max))
    if param < 100:
        return ("both sources say %d life points, under the engine's 10-life-point damage unit"
                % wiki_max)
    return "both sources say %d life points" % wiki_max


def never_tolerant(name):
    lowered = name.strip().lower()
    for prefix, page in NEVER_TOLERANT:
        if lowered.startswith(prefix.strip().lower()):
            return page
    return ""


def main():
    probe, bucket_path, out_tsv, out_pins, out_refused, out_damage = sys.argv[1:7]
    rows = read_tsv(probe)
    bucket = json.load(open(bucket_path, encoding="utf-8"))
    out, pins, refused, damage = [], [], [], []
    counts = {}

    def bump(key):
        counts[key] = counts.get(key, 0) + 1

    def refuse(row, reason):
        refused.append((row["id"], row["name"], reason))
        bump(reason)

    for row in rows:
        npc_id = int(row["id"])
        tolerance_page = never_tolerant(row["name"])
        entries = bucket.get(str(npc_id)) or []
        wiki = entries[0] if len(entries) == 1 else None
        armour_cache, level_cache = num(row["p2865"]), num(row["level"])
        life_field = style_field = aggr_field = melee_field = param_field = ""
        damage_field = class_field = ""
        page = ""

        if wiki is None:
            refuse(row, "no infobox row" if not entries
                   else "ambiguous: several infobox versions claim this id")
        else:
            armour_wiki, level_wiki = num(wiki.get("armour")), num(wiki.get("combat_level"))
            page = wiki.get("page_name_sub") or wiki.get("page_name") or ""
            if armour_cache is None or armour_wiki is None or armour_cache != armour_wiki:
                refuse(row, "cache armour param does not corroborate the wiki row")
                page = ""
            elif level_cache is None or level_wiki is None or level_cache != level_wiki:
                refuse(row, "cache combat level does not corroborate the wiki row")
                page = ""
            elif not page:
                refuse(row, "infobox row has no page name")
            else:
                life = num(wiki.get("life_points"))
                if life is not None and 10 <= life <= 100000000 and life // 10 != num(row["hpEngine"]):
                    life_field = str(life)
                    bump("lifePoints corrected")

                primary = (wiki.get("primary_attack_style") or "").strip().lower()
                if primary in STYLES and STYLES[primary] != row["rowStyle"]:
                    if STYLES[primary] == "MELEE":
                        style_field = "MELEE"
                        bump("style corrected to MELEE")
                    else:
                        wanted = STYLES[primary]
                        cache_class = num(row["p26"])
                        typed_level = num(row[TYPED_LEVEL[wanted]])
                        if COMBAT_CLASS.get(cache_class) != wanted:
                            refuse(row, "damage type: the wiki types the damage %s but the cache's own "
                                        "combat class (param 26) types it %s, so the two sources do "
                                        "not agree"
                                        % (primary, (COMBAT_CLASS.get(cache_class) or "nothing").lower()))
                        elif not typed_level or typed_level <= 0:
                            refuse(row, "damage type: the wiki and cache param 26 both type the damage "
                                        "%s, but the authored %s level is zero and the promotion would "
                                        "drop the creature's combat row" % (primary, primary))
                        else:
                            damage_field, class_field = wanted, str(cache_class)
                            bump("damage type corrected")
                            wiki_key, param_key = TYPED_MAX[wanted]
                            typed_wiki, typed_param = num(wiki.get(wiki_key)), num(row[param_key])
                            damage.append([row["id"], row["name"], page, wanted, str(cache_class),
                                           "" if typed_param is None else str(typed_param),
                                           "" if typed_wiki is None else str(typed_wiki),
                                           corroboration(typed_param, typed_wiki),
                                           row["maxHitEngine"], row["exactMaxHit"]])

                aggr = (wiki.get("is_aggressive") or "").strip().lower()
                if aggr in ("true", "false") and aggr != row["aggressive"]:
                    aggr_field = aggr
                    bump("aggressive corrected")

                style_now = style_field or row["rowStyle"]
                if style_now == "MELEE" and row["exactMaxHit"] == "false":
                    melee_wiki, param = num(wiki.get("melee_max_hit")), num(row["p641"])
                    if melee_wiki is None or melee_wiki <= 0 or param is None:
                        refuse(row, "melee max hit: no usable wiki figure or cache param 641")
                    elif melee_wiki not in (param // 10, (param + 5) // 10):
                        refuse(row, "melee max hit: cache param 641 and the wiki figure disagree")
                    elif param < 100:
                        # Both sources exist and agree, but the figure is under the engine's damage
                        # unit (one engine HP = 10 life points), so taking it would floor to nothing
                        # and disarm the creature. The authored engine figure stands and is larger
                        # than retail; counted separately so the report cannot call this "no source".
                        refuse(row, "melee max hit: wiki and cache agree on %d life points, under the "
                                    "engine's 10-life-point damage unit, so the authored figure stands"
                                    % melee_wiki)
                    elif param // 100 != num(row["maxHitEngine"]):
                        melee_field, param_field = str(melee_wiki), str(param)
                        bump("melee max hit corrected")

        if tolerance_page:
            bump("never tolerant")
        if not (life_field or style_field or aggr_field or melee_field or tolerance_page
                or damage_field):
            bump("no correction")
            continue
        out.append([str(npc_id), row["name"], row["rowStyle"], life_field, style_field, aggr_field,
                    melee_field, param_field,
                    # No corroborated wiki row means nothing to guard on: the row carries only the
                    # never-tolerant flag and match(...) must refuse it for every combat field.
                    "-1" if (not page or armour_cache is None) else str(armour_cache),
                    "-1" if (not page or level_cache is None) else str(level_cache),
                    page or "-", tolerance_page, damage_field, class_field])
        pins.append("npc.%d=%s" % (npc_id, row["sha256"]))
        bump("rows emitted")

    with open(out_tsv, "w", encoding="utf-8", newline="\n") as f:
        f.write("# combat2: per-row RS3 wiki corrections for the admitted combatDefs.json rows.\n")
        f.write("# A row is applied only while the live definition still reports the armour rating\n")
        f.write("# (param 2865) and combat level that corroborated its wiki row; otherwise the\n")
        f.write("# authored values stand. An empty column means no correction for that field.\n")
        f.write("#   lifePoints  displayed life points (engine HP x10)\n")
        f.write("#   style       RANGE/MAGE -> MELEE only (the profile style also picks the reach)\n")
        f.write("#   aggressive  true/false\n")
        f.write("#   meleeMaxHit the wiki figure; param641 the cache store that must still equal it\n")
        f.write("#   tolerance   wiki page placing this creature in the never-tolerant set, or empty\n")
        f.write("#   damageType  RANGE/MAGE: the combat-triangle damage type, split off from the\n")
        f.write("#               reach, applied only when the cache's own combat class agrees;\n")
        f.write("#               combatClass is that param 26 value and must still be present\n")
        f.write("id\tname\trowStyle\tlifePoints\tstyle\taggressive\tmeleeMaxHit\tparam641"
                "\tarmour\tlevel\twikiPage\ttolerance\tdamageType\tcombatClass\n")
        for line in out:
            f.write("\t".join(line) + "\n")
    with open(out_pins, "w", encoding="utf-8", newline="\n") as f:
        f.write("# SHA-256 of each corrected NPC's raw index-18 definition (stream combat2).\n")
        for line in pins:
            f.write(line + "\n")
    with open(out_refused, "w", encoding="utf-8", newline="\n") as f:
        f.write("id\tname\treason\n")
        for npc_id, name, reason in refused:
            f.write("%s\t%s\t%s\n" % (npc_id, name, reason))
    with open(out_damage, "w", encoding="utf-8", newline="\n") as f:
        f.write("# combat2 round 2: every melee-reach row whose damage type the wiki AND the cache's\n")
        f.write("# own combat class (param 26) both type ranged or magic. The reach is unchanged.\n")
        f.write("# typedParam is the cache max-hit store for that damage type (643 ranged, 965\n")
        f.write("# magic) and typedWikiMaxHit the wiki's figure for it; maxHitBefore/exactBefore are\n")
        f.write("# what the creature carried before this stream's corrections.\n")
        f.write("id\tname\twikiPage\tdamageType\tparam26\ttypedParam\ttypedWikiMaxHit"
                "\tcorroboration\tmaxHitBefore\texactBefore\n")
        for line in damage:
            f.write("\t".join(line) + "\n")
    for key in sorted(counts):
        print("%-72s %d" % (key, counts[key]))
    print("%-72s %d" % ("rows in probe", len(rows)))


main()
