# npcwiki audit - world NPC coverage from the RS3 wiki (round 2, 21 September 2026)

Baseline `bf168e8`. Worktree `temp/top50/wt/npcwiki`, branch `r2/npcwiki`.

Goal: the user's words - *"the whole game world used to be covered with npcs that were referenced
from the rs3 wiki ... we need to get all of the npc spawns back."* The sibling stream `npcworld`
wires the eleven existing overlay classes into the region drain; this stream owns the coverage
those tables do not have.

## 1. Measured state before any change

### 1.1 The legacy file and the id-validity gate

`tools/npcwiki/SpawnVerdictProbe.java` walks every row of `data/npcs/spawns.json` through the same
question `Native950World.spawnRegion` asks (`Native950IdValidity.verdict`). Run:

```
t5_probe npcwiki tools/npcwiki/SpawnVerdictProbe.java SpawnVerdictProbe reports/r2-npcwiki-spawn-verdicts.tsv
```

```
spawns.json: 9096 rows over 469 regions, 2397 distinct ids
safe (spawnable) rows: 7711 (84.8% of the file)

verdict          rows   pct   distinctIds
missing          1139  12.5%       417
renamed            41   0.5%        19
repurposed        189   2.1%       103
restyled           52   0.6%         4
same             7659  84.2%      1848
unverifiable       16   0.2%         6
```

**This refutes the brief's premise.** The stream prompt states "only about 37% survive
`Native950IdValidity`". The measurement is **84.8%** of rows (7,711 of 9,096), and 77.3% of
distinct ids (1,852 of 2,397). The refused remainder is 1,385 rows over 545 ids, and it is
dominated by two ids alone: 5077 (311 placements) and 5078 (98 placements), both `missing`.
The per-id table is committed at `reports/r2-npcwiki-spawn-verdicts.tsv`.

The gate is therefore **not** the main reason the world looks empty. The remap table is still
worth building - 1,385 lost placements is a real hole, and a `repurposed` id is exactly the case
that would otherwise put the wrong creature on the tile - but it is a 15% problem, not a 63% one.

### 1.2 What the whole world actually has

| source | regions with at least one row | rows |
|---|---|---|
| `data/npcs/spawns.json` (legacy, gated) | 469 | 9,096 (7,711 pass the gate) |
| the 44 shipped wiki overlay areas | 286 | 5,177 |
| map squares that exist in the installed 950 cache | **10,333** | - |

`tools/npcplace/MapCoverageProbe.java` reports `map squares present=10333 rx 1..226 ry 0..198`.
Counting distinct regions, the union of both populated sources touches well under a tenth of the
squares the cache holds. Many of the rest are instance templates, Dungeoneering and player-owned
house space that never carry a static population, so that ratio is a ceiling, not a target - but
the countryside, the roads, the wilderness and most caves genuinely have nothing.

### 1.3 The overlays are still dead code

`grep -rn "Native950Cities\."` over `game/ content/ npc/ core/ tests/` finds **no caller outside
the class itself**, and the same holds for the ten per-city classes' `populateRegion`. The server
does pass the flags (`Start-950Server.ps1` line 39 passes `-Dvalthyron952.cities=true` and every
per-city flag), so the tables load and verify and then nothing places them. That is `npcworld`'s
fix and this stream does not touch `Native950World.drainSpawnRegions`.

## 2. Defects and gaps this stream owns

(a) **Defects**

1. The stream brief's coverage figure (37%) is wrong; anything built on it would have been aimed
   at the wrong hole. Corrected above and re-stated in the final report.
2. `Native950Cities.suppresses` is a **region-level full takeover**: any region a table covers
   refuses every legacy row in that region. That is defensible for a dense city table (Varrock's
   214 rows replace the legacy rows of the same streets) and is actively harmful for a sparse
   countryside table, where three wiki pins would delete forty legacy rows from the same region.
   New areas added by this stream must therefore be **supplements**, not takeovers.

(b) **Missing content the framework supports**

3. 1,385 legacy placements are refused for an id reason. Where the 910 name resolves to a current
   950 id confirmed by the wiki infobox, the row can be rescued through a checked-in remap table
   rather than by loosening the gate.
4. The RS3 wiki's `coordinates` bucket publishes 26,214 NPC map pins. The 44 shipped areas account
   for 4,347 of them. The rest is the uncovered world.

(c) **Out of reach, and why**

5. Pins on map ids whose frame this pass cannot evidence. The wiki draws pins on per-map-id
   frames; most carry raw world tiles (the shipped Taverley Dungeon rows land exactly on mapid-17
   pins, GWD on mapid 15) but at least one known map does not - `ModernAreaTableGenerator` records
   `real = wiki + (1536,-1920)` for Anachronia. A pin whose frame is unproven must not be placed:
   a wrong-frame tile can still be a legal walkable tile somewhere else entirely. Only map ids on
   which the earlier verified harvest lands exactly are trusted here; the rest are counted and
   reported, not shipped.
6. Instanced content (`REBUILD_REGION` refused as unverified) and quest instances.
7. Wander behaviour beyond the existing `wanderRadius` 0..8 contract; the wiki publishes pins, not
   patrol routes.

## 3. Plan

1. Probe + verdict table (done, committed with this audit).
2. Remap table `resources/native950/npc-remap-950.tsv`, SHA-256 pinned, legacy id -> 950 id with
   the wiki citation and both cache names. Unresolvable ids stay refused and are counted.
3. Harvest the uncovered world from the `coordinates` bucket: tiles from the pins, identity from
   the infobox (`npc_id` / `infobox_monster`), name re-checked against `dumps/npcs.txt` and the
   decoded 950 definition, `removal_date` respected, emitted as `<area>-npcs-950.tsv` +
   `.properties` pairs in the exact format `Native950Cities` already loads.
4. Validate every row against the live cache (square exists, plane, range, collision, duplicates,
   tiles already claimed) and report rejects by reason.
5. Acceptance driving two new-table regions to a native player's viewport, plus JUnit for the
   remap table and the row validator.
