"""Curate the RS3 wiki NPC map pins into a harvest TSV for WorldTableGenerator.

Every gate here is wiki-side or dump-side. The cache-side gates (strict decode, transform,
model, size, name drift, SHA-256 pin, map square, collision) belong to the Java generator,
which reads the installed 950 cache.

Output columns (the generator's input contract):
    area  npcId  x  y  plane  wikiName  cacheName  page  mapid
"""
import collections
import json
import os
import re
import sys

import common

HERE = os.path.dirname(os.path.abspath(__file__))

# 512x512-tile blocks (8x8 map squares). The area name is derived from the tile, never asserted:
# `world-<x>>9>-<y>>9>`. Its only job is to split the harvest into table files; the runtime
# behaviour of a row does not depend on which file it is in.
BLOCK = 9

# Curation: pages whose pins are event, holiday, quest-instance or minigame-only furniture. A pin
# on such a page has no persistent tile in the open world even when the page has no removal date.
CURATE_TITLE = re.compile(
    r"(christmas|hallowe|easter|valentine|anniversar|birthday|jubilee|"
    r"april fools|treasure hunter|beta|future|historical|cutscene|"
    r"\(historical\)|\(cutscene\)|\(future\)|\(beta\))", re.I)


def nm(s):
    s = (s or "").strip()
    if s.endswith(")") and "(" in s:
        s = s[: s.rindex("(")].strip()
    return s.lower()


def main():
    # The stream's own previously generated blocks are NOT 'already shipped': a regeneration
    # must see the same world the first run saw.
    tiles, _ = common.existing_tables(include_world=False)
    pins = common.npc_pins()
    infobox = common.page_infobox_ids()
    removed = common.removed_pages()
    byid, _ = common.dumps_npcs()

    # A map id is trusted to carry REAL WORLD TILES on either of two pieces of evidence.
    #
    # 1. The earlier, independently verified harvest already landed rows exactly on its pins
    #    (>= 5 exact (id,x,y,plane) matches with a shipped overlay table).
    # 2. The installed 950 cache agrees with the map's own SCENERY pins: tools/npcwiki/MapFrameProbe
    #    looks up every `Object ID: n` pin of that map in the decoded landscape and >= 60% of at
    #    least 20 of them stand on exactly that object. The surface map itself scores 73%, so 60%
    #    is below the frame that is true by construction; a map drawn in another frame scores 0-2%.
    evidence = collections.Counter()
    for p in pins:
        if (p["pinId"], p["x"], p["y"], p["plane"]) in tiles:
            evidence[p["mapid"]] += 1
    trusted = {m for m, n in evidence.items() if n >= 5 and m is not None and m >= 0}
    frames = os.path.join(common.WT, "reports", "r2-npcwiki-map-frames.tsv")
    for line in open(frames, encoding="utf-8"):
        if line.startswith("#"):
            continue
        c = line.rstrip("\n").split("\t")
        if len(c) != 6:
            continue
        if int(c[1]) >= 20 and float(c[5]) >= 60.0:
            try:
                trusted.add(int(c[0]))
            except ValueError:
                pass

    claimed = {(x, y, pl) for (_, x, y, pl) in tiles}
    shipped_rows = set(tiles)
    legacy = {(int(r["npcId"]), r["location"]["x"], r["location"]["y"], r["location"]["z"])
              for r in common.spawns_json()}
    legacy_tiles = collections.defaultdict(set)
    for i, x, y, pl in legacy:
        legacy_tiles[(x, y, pl)].add(i)

    gates = collections.Counter()
    seen = set()
    kept = []
    for p in pins:
        def drop(reason):
            gates[reason] += 1

        if p["mapid"] not in trusted:
            drop("map id frame not evidenced by the earlier verified harvest")
            continue
        if (p["pinId"], p["x"], p["y"], p["plane"]) in shipped_rows:
            drop("already a shipped overlay row")
            continue
        if (p["x"], p["y"], p["plane"]) in claimed:
            drop("tile already claimed by a shipped overlay table")
            continue
        if p["page"] in removed:
            drop("wiki removal_date on the page")
            continue
        if CURATE_TITLE.search(p["page"] or "") or CURATE_TITLE.search(p["pinName"] or ""):
            drop("curated out: event / historical / instance page")
            continue
        ids = infobox.get(p["page"])
        if not ids:
            drop("page publishes no infobox NPC id")
            continue
        if p["pinId"] not in ids:
            drop("pin id not published by the page infobox (stale pin)")
            continue
        cache = byid.get(p["pinId"])
        if not cache or cache == "<unnamed>":
            drop("no named 950 definition for the id")
            continue
        wiki_names = {nm(p["page"])}
        if p["pinName"]:
            wiki_names.add(nm(p["pinName"]))
        if nm(cache) not in wiki_names:
            drop("950 cache name does not match the wiki name")
            continue
        if not (0 <= p["plane"] <= 3) or not (1 <= p["x"] <= 16383) or not (1 <= p["y"] <= 16383):
            drop("tile outside the 950 wire range")
            continue
        if (p["pinId"], p["x"], p["y"], p["plane"]) in legacy:
            drop("the legacy spawns.json already places this creature on this tile")
            continue
        key = (p["pinId"], p["x"], p["y"], p["plane"])
        if key in seen:
            drop("duplicate pin")
            continue
        seen.add(key)
        area = "world-%d-%d" % (p["x"] >> BLOCK, p["y"] >> BLOCK)
        kept.append({
            "area": area, "npcId": p["pinId"], "x": p["x"], "y": p["y"], "plane": p["plane"],
            "wikiName": p["pinName"] or p["page"], "cacheName": cache, "page": p["page"],
            "mapid": p["mapid"],
        })

    # A 512x512 block holding a handful of rows is not worth a table file of its own: every
    # block under MIN_BLOCK_ROWS is collected into one "world-scattered" file. No row changes -
    # the area name only decides which file a row is written to.
    MIN_BLOCK_ROWS = 20
    sizes = collections.Counter(r["area"] for r in kept)
    scattered = {a for a, n in sizes.items() if n < MIN_BLOCK_ROWS}
    for r in kept:
        if r["area"] in scattered:
            r["area"] = "world-scattered"

    print("trusted map ids:", sorted(trusted))
    print("pins read: %d" % len(pins))
    for k, v in gates.most_common():
        print("  dropped %-58s %6d" % (k, v))
    print("kept: %d" % len(kept))

    per_area = collections.Counter(r["area"] for r in kept)
    print("areas: %d" % len(per_area))
    for a, n in sorted(per_area.items()):
        print("   %-14s %5d" % (a, n))

    out = os.path.join(HERE, "harvest.tsv")
    with open(out, "w", encoding="utf-8", newline="\n") as fh:
        fh.write("# area\tnpcId\tx\ty\tplane\twikiName\tcacheName\tpage\tmapid\n")
        for r in sorted(kept, key=lambda r: (r["area"], r["cacheName"], r["x"], r["y"], r["plane"])):
            fh.write("%s\t%d\t%d\t%d\t%d\t%s\t%s\t%s\t%s\n" % (
                r["area"], r["npcId"], r["x"], r["y"], r["plane"],
                r["wikiName"].replace("\t", " "), r["cacheName"].replace("\t", " "),
                r["page"].replace("\t", " "), r["mapid"]))
    print("wrote", out)

    json.dump({k: v for k, v in gates.items()},
              open(os.path.join(HERE, "harvest-gates.json"), "w", encoding="utf-8"), indent=1)

    # What places each area covers, straight from the pins - reported, never asserted.
    places = collections.defaultdict(collections.Counter)
    for r in kept:
        places[r["area"]][r["page"]] += 1
    json.dump({a: [p for p, _ in c.most_common(8)] for a, c in places.items()},
              open(os.path.join(HERE, "harvest-places.json"), "w", encoding="utf-8"), indent=1)


if __name__ == "__main__":
    sys.exit(main())
