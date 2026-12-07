# spawns3 audit - #14 world item spawns, the last of #8 (round 3, 21 September 2026)

Branch `r3/spawns3`, baseline `6761b31`, worktree `temp/top50/wt/spawns3`. The specification is the
remaining-work sections of `reports/top50-spawns-2026-09-20.md` (section 9) and
`reports/r2-npcwiki-2026-09-21.md` (sections 6 and 9). Everything below is measured on this tree
before any code was changed; the commands are named so each number can be re-derived.

---

## 1. The 87 excluded rows are in the wiki's Havenhythe frame, and this cache holds those squares

**Settled: yes, the squares exist, under a frame shift of exactly (-704, -1792) - eleven map squares
west and twenty-eight south.** Three independent measurements agree, and the method is the one the
npcwiki stream used for NPC pins (`tools/npcwiki/MapFrameProbe.java`, `AnachroniaFrameProbe.java`).

`tools/spawns3/HavenhytheFrameProbe.java` (new), run against the read-only cache:

```
raw wiki canvas x 4096..4607 y 3072..3583: map squares present 1 of 64 -> 64,50
NPC pins on the wiki canvas: 107, of which 106 name an id the shipped havenhythe table also places
top offset votes (shipped tile - wiki pin tile):
   (-704,-1792) votes=106
   (-700,-1781) votes=3        <- and four more ties at 3 votes
object pins on the wiki canvas: 296
raw wiki coordinates                       pins=296 onMapSquare=1   exactObjectHit=0   (0.0%)
shifted by (-704,-1792) <- voted           pins=296 onMapSquare=296 exactObjectHit=278 (93.9%)
...the other 24 offsets of the +-2 map-square sweep: 0.0% each, 187-296 pins on a map square
```

1. **Two independent wiki harvests agree.** 106 of the 107 NPC pins the npcwiki harvest read off the
   wiki's Havenhythe map name an id that the already-shipped `resources/native950/havenhythe-npcs-950.tsv`
   (harvested a pass earlier, in this game's own frame) also places, and 106 of those 106 differ by
   the *same* constant (-704,-1792). Adam 20510 wiki 4185,3364 vs shipped 3481,1572; Anya 32678 wiki
   4304,3171 vs shipped 3600,1379; Banker Nathan 32533 wiki 4177,3336 vs shipped 3473,1544.
2. **The cache's own scenery agrees.** The exact-object test that scores the ordinary surface map at
   73.0% and a wrong-frame map at 0-2% scores these 296 object pins at **93.9%** once shifted, and
   **0.0%** raw or at any of the 24 neighbouring map-square offsets. The offset is a sharp, unique peak.
3. **The offset is map-square aligned**: -704 = -11x64, -1792 = -28x64, exactly like the Anachronia
   frame `Native950ModernAreas` already carries (`real = wiki + (1536,-1920)`).

All 87 rows lie inside that canvas; shifted they occupy x 3402..3742, y 1326..1702 over the same 22
regions' worth of squares, which is the box the shipped `havenhythe` NPC table already stands in
(x 3387..3761, y 1355..1667). **None of the 87 lies inside map square 64,50** - the one square of the
canvas this cache does hold at raw coordinates - so the correction is unambiguous for every row.

Consequence if implemented: 87 rows over 40 item ids (Seaweed 26, Bones 5, Pie dish 5, Empty pot 4,
Fishing bait 4, Burnt bones 3, Bucket 3, Burnt meat 3, Tali's mattock, Tali's brush, Kaleb's travel
journal I and II, Bronze mattock, Butterfly net, Marigolds, Red onion ...) stop being refused with
`collision unavailable`. Every one of the 40 ids is already SHA-256 pinned in
`resources/native950/world-spawns-950.properties`; no new item identity is introduced.

## 2. The 19 unreachable adjacent-only rows: the previous round's hypothesis is refuted

The spawns report guessed "most sit on tiles whose only collision bit is `FLOORDECO_BLOCKSWALK` ...
which points at the decoded floor decoration". Measured with `tools/spawns3/UnreachableSpawnProbe.java`
(new) over all 19 tiles:

| measurement | result |
|---|---|
| tiles carrying a type-22 floor-decoration object at all | **0 of 19** |
| tiles carrying a type-22 object with `clipType == 1` (the only floor-deco the decoder clips) | **0 of 19** |
| tiles whose 0x40000 bit therefore comes from the map square's own tile setting | 17 of 19 |
| tiles that carry no 0x40000 bit at all (the two beer glasses, mask `0x40000100` - the counter's own `OBJ` bit) | 2 of 19 |

`Region.clip` only ever calls `RegionMap.addFloor` for a type-22 object when
`ObjectDefinitions.getClipType() == 1`; the *same* 0x40000 bit is set for every tile whose map-settings
byte has bit 0x1 (`Region.loadMapSettings`, "for each tile with `mapSettings & 0x1`, addFloor"). The
17 tiles that carry the bit are the second producer, not the first; the other two never carry it.
**The floor-decoration decode is not involved anywhere.**

The coordinates are not wrong either: they are the wiki's own, verbatim. `Seaweed`'s
"North-western shores of Karamja (seven spawns)" line lists `2755,3017`; its "Karamja volcano" line
lists `2864,3195`; its Entrana line lists `2803,3336` and `2805,3332`; `Snape grass`'s Waterbirth
Island line lists `2532,3762` (one of 27 tiles, the other 26 of which are walkable here).

What they actually are, from `tools/spawns3/RegionClipRenderProbe.java` (new; renders a region's
plane-0 collision as ASCII):

* **13 rows stand in a settings-blocked mass with no object on the tile.** Region 11055 rendered
  around `2755,3017` is the Karamja coastline: a solid `~` mass filling the west of the square with
  the shore three tiles east of the spawn. The blocked mass is **the sea**. Same for the Entrana and
  Waterbirth rows. Two of them (`2679,3741`, `2856,3231`) have **no free tile within six tiles in any
  direction**, so no reach rule of any radius could ever admit them.
* **4-6 rows stand on furniture.** `2795,3165` carries object `594 Table` (type 10, 2x1, clipType 2)
  and the render shows a 4x3 solid block - a pub counter - so both beer glasses are two tiles from
  the nearest free tile although 34 free tiles lie within three.

So the honest verdict is **neither the decode nor the coordinates**: it is 2026-wiki-tile versus
2024-cache-map drift on individual tiles (26 of 27 Waterbirth tiles, 21 of 26 Seaweed tiles are
fine), plus items standing in the middle of multi-tile furniture.

Two real defects were found while settling it:

1. **The measurement is wrong at region edges.** `WorldSpawnsPinProbe` loads each spawn region but
   not its neighbours, and `World.getMask` returns -1 for an unloaded region, so a walkable neighbour
   one tile across a region boundary counts as blocked. `3008,3448` (Tinderbox) sits on x = 47*64,
   the western edge of its square, and its whole west column reads -1. The 19 figure is therefore an
   upper bound until the neighbours are loaded.
2. **The one-step reach rule is narrower than retail.** The wiki's own `Wine of Zamorak` update note
   records players taking the wine from "the other side of the table" ("This only worked on the exact
   spot where the wine respawns, the other side of the table did not cause you to be hurt"), i.e. an
   item standing on a piece of scenery is taken from any side of that scenery, not only from a tile
   one step from the item. The shipped rule stops at one step.

## 3. Per-item respawn rates: the wiki publishes four, for six of the 1,007 rows

`{{ItemSpawnLine}}` has **no** respawn parameter (`Template:ItemSpawnLine/doc`: name, loc, mem,
requirements, mapID, plane, coordinates), and `Item spawns` only says "The rate at which an item
reappears is dependent on the item ... white berries [are] very fast ... the sapphire spawn in level
46 Wilderness [is] very slow". The numbers are in prose on the item pages. Searching the category
itself (`action=query&list=search&srsearch=incategory:"Items that have spawns" insource:...`,
44 + 17 + 9 hits cached under `temp/top50/wiki/spawns3/`) and reading every one of the 35 pages that
both mentions a respawn and names an item this table places gives exactly four published values that
cite a spawn line the table holds:

| item | tile(s) | wiki value | page and wording |
|---|---|---|---|
| Snape grass 231 | 2906,3297 / 2907,3295 / 2917,3274 (plane 0) | 10 s | `Snape grass`: "The snape grass in Hobgoblin Peninsula location spawns every 10 seconds." |
| Papyrus 970 | 2724,3367,0 | 45 s | `Papyrus`: "It also spawns every 45 seconds on the desk in Radimus Erkle's office" (= the Legends' Guild spawn line) |
| Wooden shield 1171 | 3204,3515,0 | 29 s | `Wooden shield`: "found north of the Varrock city wall where it respawns every 29 seconds" (its only spawn line) |
| Grapes 1987 | 3144,3450,2 | 45 s | `Grapes`: "two respawning locations: in the Phoenix Gang Hideout (every 43.5 seconds) and in the Cooks' Guild (every 45 seconds)" |

Refused on purpose, with the reason:

* **Grapes' 43.5 s** belongs to the Phoenix Gang Hideout spawn (`mapID=31`, 3237,9761), a line the
  surface-only harvest never took; the table's single Grapes row is the Cooks' Guild one.
* **Vial 229** "The respawn rate is two every two minutes" cites Frincos's Entrana store and a
  Mort'ton house; the page's only `ItemSpawnLine` and all eight table rows are elsewhere.
* **Jug 1935** "The average spawn time is about 45 seconds" is hedged and cites no spawn line.
* **Cheese 1985** (55 s) and **Tinderbox 590** (9 min 10 s) are *shop restock* rates, not spawns.
* **Washing bowl 2964** "respawns almost instantly" and **Brooch** "does not have a respawn time"
  publish no number.

Everything else keeps the engine's forever-item timer, `RESPAWN_TICKS` = 100 ticks = 60 s, exactly as
the previous round justified it.

## 4. The legacy-row identity hole, re-measured

`reports/r2-npcwiki-remap-refusals.tsv` on this tree: the remap shipped 23 rows rescuing 85 of the
1,385 refused legacy placements; 1,300 stay refused. The reasons, and how much headroom each leaves:

| placements | ids | reason | headroom |
|---|---|---|---|
| 1,140 | 416 | no named 910 definition to say what the creature was | **none by the stated method** - the 950 cache has no usable definition either, and identity may not come from a map pin |
| 96 | 64 | a wiki overlay table already places this character | none - rescuing would double the character |
| 37 | 19 | ambiguous: several 950 ids carry the name | the attackable set |
| 23 | 15 | no 950 cache id carries the 910 name or its modern wiki name | the attackable set |
| 10 | 4 | the wiki records the creature as removed | deliberate |
| 2 | 1 | an overlay row already stands this creature on the legacy tile | none |

So the honest ceiling for this round is about **61 placements over 35 ids**, not hundreds. Two ids,
5077 (311 placements) and 5078 (98), are 409 of the 1,140 on their own and are nameless in both caches.

## 5. Coverage

`reports/r2-npcwiki-2026-09-21.md` section 6 measured 946 of 10,333 map squares (9.2%) carrying at
least one NPC source after round 2, with the caveat that a large share of the 10,333 are instance
templates, Dungeoneering floors, houses and arenas that never carry a static population and that the
share was not measured. Re-measuring that, counting the overlay tables, the 43 countryside tables and
the legacy channel together, and naming the biggest empty areas, is work item 4 and is done in the
implementation pass.

---

## Plan, in priority order

1. Declare and **verify** the Havenhythe wiki frame in `Native950WorldSpawns`, pinned against the
   installed cache (map-square hashes plus the assertion that the raw tiles have no map square at
   all), and seed the 87 rows. Regression that fails before the change.
2. Correct the reach measurement (load neighbour regions) and widen the reach rule to the footprint
   of the scenery an item stands on, citing the wiki's own table note; re-measure the unreachable set.
3. Ship the four published per-item respawn rates as a pinned, cited table; default unchanged.
4. Re-measure coverage and name the biggest empty areas.
5. Attack the ~61-placement remap headroom with the infobox-only method, adding only what four-way
   evidence supports and counting the rest with reasons.
