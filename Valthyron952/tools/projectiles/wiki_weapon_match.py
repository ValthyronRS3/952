#!/usr/bin/env python3
"""Stream projectiles, round 3: which creature does the wiki name a projectile-carrying weapon for?

The 950 cache publishes a projectile graphic id on 752 NAMED items, in parameter 2940
(ProjectileSourceScan.java). It publishes none on any NPC definition. So the only way a creature
can inherit a cache-published id without anyone guessing is if an independent source says which
named weapon or ammunition that creature attacks with - and the RS3 wiki does that, in prose.

This sweep is that join, over every creature that carries an authored attackProjectile:

  1. take the set of item names that carry parameter 2940, stripped of the (p)/(p+)/(b) suffixes;
  2. for each creature's wiki page, read only the PROSE (everything before the Drops and Update
     history sections - a drop table says what a creature drops, never what it fires);
  3. report every creature whose prose names one of those items, and whether the projectile that
     item publishes equals the number the authored combatDefs.json row already carries.

A creature reaches the shipped table only on a MATCH: three sources, none of them guessed.

Usage: python wiki_weapon_match.py <carriers.tsv> <wiki-dir> <combatDefs.json> <npcs.txt> [out.txt]
Writes only the file named on the command line.
"""
import collections
import json
import os
import re
import sys

SUFFIX = re.compile(r"\s*\((p\+*|b|e|i|deg|broken|class \d)\)\s*$")
SECTIONS = ("==Drops==", "== Drops ==", "===Drops===", "==Update history==")


def carriers(path):
    """item name (lowercased, suffix stripped) -> the projectile ids items of that name publish."""
    names = collections.defaultdict(set)
    with open(path, encoding="iso-8859-1") as handle:
        for line in handle:
            if line.startswith("#") or line.startswith("kind"):
                continue
            parts = line.rstrip("\n").split("\t")
            if len(parts) < 4 or parts[0] != "item":
                continue
            name = parts[2].strip().lower()
            if not name or name == "-":
                continue
            value = int(parts[3])
            names[name].add(value)
            names[SUFFIX.sub("", name).strip()].add(value)
    return names


def authored(defs_path, names_path):
    """creature name -> the projectile ids its authored combatDefs rows carry."""
    npc_names = {}
    with open(names_path, encoding="utf-8", errors="replace") as handle:
        for line in handle:
            parts = line.rstrip("\n").split("\t")
            if len(parts) >= 2 and parts[0].isdigit():
                npc_names[int(parts[0])] = parts[1]
    rows = collections.defaultdict(set)
    with open(defs_path, encoding="utf-8", errors="replace") as handle:
        for entry in json.load(handle):
            combat = entry.get("combatDefinition") or {}
            projectile = combat.get("attackProjectile", -1)
            if projectile and projectile > 0:
                rows[npc_names.get(entry["npcId"], "?")].add(projectile)
    return rows


def prose(text):
    cut = len(text)
    for marker in SECTIONS:
        index = text.find(marker)
        if index != -1:
            cut = min(cut, index)
    return text[:cut].lower()


def main():
    items = carriers(sys.argv[1])
    wiki_dir = sys.argv[2]
    rows = authored(sys.argv[3], sys.argv[4])
    out = open(sys.argv[5], "w", encoding="iso-8859-1") if len(sys.argv) > 5 else sys.stdout
    out.write("# stream projectiles round 3: creature wiki prose joined to the 950 cache's own\n")
    out.write("# parameter-2940 carriers. MATCH = the wiki names an item whose published projectile\n")
    out.write("# is the number the authored combatDefs row already carries.\n")
    matches = 0
    for page in sorted(os.listdir(wiki_dir)):
        if not page.endswith(".wikitext"):
            continue
        title = page[: -len(".wikitext")].replace("_", " ")
        legacy = rows.get(title)
        if not legacy:
            continue
        with open(os.path.join(wiki_dir, page), encoding="utf-8", errors="replace") as handle:
            body = prose(handle.read())
        found = set()
        for name, values in items.items():
            if len(name) < 6:
                continue          # too short to be a distinctive item name in running prose
            if re.search(r"\[\[%s" % re.escape(name), body) or re.search(r"\b%s\b" % re.escape(name), body):
                found |= values
        agreed = sorted(found & legacy)
        if agreed:
            matches += 1
        out.write("%-6s %-30s authored=%-12s wikiNamedItems=%-26s agreed=%s\n"
                  % ("MATCH" if agreed else "", title[:30], sorted(legacy), sorted(found)[:8], agreed))
    out.write("# creatures with an authored projectile: %d; creatures where the wiki names a\n"
              % len(rows))
    out.write("# carrying item and the two numbers agree: %d\n" % matches)
    if out is not sys.stdout:
        out.close()
    print("matches:", matches)


if __name__ == "__main__":
    main()
