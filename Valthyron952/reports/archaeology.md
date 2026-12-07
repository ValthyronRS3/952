# Archaeology — fourth-pass implementation (skill 27)

Worktree `temp/skills4/wt/archaeology`, branch `skill/archaeology`, baseline `c1c2df5`.
Specification: `reports/archaeology-audit.md` (same branch). This file records what was actually
built, the evidence behind every number, the exact commands run, the persistence layout and the
approximations that remain.

Source of truth: the RS3 RuneScape Wiki for mechanics and rates; the read-only 950 cache for every
identity and for every number the cache stores (restoration level/XP/inputs, material levels,
screening level gates, mattock level gates). Where the two disagree the cache value is used and both
are recorded.

---

## 1. Summary

| Content | Third pass | Fourth pass | Evidence |
| --- | --- | --- | --- |
| Excavation hotspots | 2 | **86** (87 object ids), levels 1–120, 71 distinct levels | `resources/native950/archaeology-hotspots-950.tsv` |
| Restorable artefacts | 3 | **242**, levels 1–120 | every 950 item with `2640=28 2641=64 2646=1 2696=28 2698=0` |
| Materials | 4 | **47** | every 950 item with `770=27` that is not a mattock/pickaxe |
| Material caches | 0 | **64** cache objects + 11 depleted shells, 263 map placements | `Material cache (<material>)` objects |
| Screening (soil) | 0 | **8** soils | every 950 item with `2640=28 2641=64 2646=2 2696=28` |
| Chronotes / donation bin | 0 | **226** artefact values, `Donate` / `Donate all` | `resources/native950/archaeology-artefacts-950.tsv` |
| Material storage containers | 0 | 4 objects (117403, 117404, 125134, 129017) | cache options `Store`/`Deposit all`/`Configure` |
| Survey | 0 | hotspots and caches | cache option 4 `Survey` |
| Cache pins | 0 own | **906** (693 item, 192 object, 20 npc, 1 sequence) | `resources/native950/archaeology-fourthpass-950.properties` |
| Hotspot world placement | 2 hand-placed | **87** anchors beside real material caches; 86 spawn (§3.8) | `resources/native950/archaeology-placements-950.tsv` |
| Dev route | none | `;;nxt archaeology`, `;;nxt digsite` | `Native950DevelopmentCommands` |

---

## 2. Files

### New (owned by this skill)

| File | Role |
| --- | --- |
| `game/com/rs/game/player/client/Native950ArchaeologyAssets.java` | own pin loader (item 19/8, object 16/8, npc 18/7, sequence 20/7); unknown keys fall back to the third-pass shared bindings so each identity keeps one owner |
| `game/com/rs/game/player/client/Native950ArchaeologyData.java` | hotspot / material / material-cache / soil / placement tables, reloaded when the cache store changes |
| `resources/native950/archaeology-fourthpass-950.properties` | 906 SHA-256 pins |
| `resources/native950/archaeology-hotspots-950.tsv` | 86 hotspot rows |
| `resources/native950/archaeology-materials-950.tsv` | 47 materials in saved-slot order |
| `resources/native950/archaeology-artefacts-950.tsv` | 226 restored artefact → base chronote value |
| `resources/native950/archaeology-placements-950.tsv` | 87 hotspot spawn anchors |
| `tools/ArchaeologyPinProbe.java` | generates the pin file from the read-only cache |
| `tools/ArchaeologySummaryProbe.java` | prints every runtime table size (used for §1) |
| `tools/archaeology_build_data.py` | wiki + probe output → hotspot/material/chronote TSVs |
| `tools/archaeology_build_placements.py` | map probe + hotspot table → placement anchors |
| `reports/archaeology-unresolved.txt` | every hotspot row that could not be fully resolved |

### Changed

| File | Change |
| --- | --- |
| `game/com/rs/game/player/client/Native950Archaeology.java` | rewritten: table-driven hotspots, wiki excavation model, material caches, screening, chronotes, Survey, version-5 state. CRLF preserved. |
| `game/com/rs/game/player/client/Native950SkillProgress.java` | **shared**: one new field triple, one constructor overload, one `capture`/`restore` pair and one clearly delimited version-5 block at the end of `encode()`/`decode()` |
| `game/com/rs/game/player/client/Native950Interactions.java` | **shared**: the existing Archaeology branch now also routes `Survey`, material caches, `Deposit all` and the donation bin; `itemOnObjectMode` also accepts the storage containers |
| `game/com/rs/game/player/client/Native950DevelopmentCommands.java` | **shared**: two new `;;nxt` destinations and the help line |
| `game/com/rs/game/player/client/Native950WorldAcceptance.java` | **shared**: `Native950Archaeology.site(...)` → `isExcavation(...)` (the enum it used is gone) |
| `game/com/rs/game/player/client/Native950InventionRoutingAcceptance.java` | **shared**: the routed Store/Restore step now seeds its materials instead of relying on a fixed number of excavation attempts (materials are no longer guaranteed per attempt) |
| `game/com/rs/game/player/client/Native950InventionArchaeologyAcceptance.java` | extended: every restoration row, the excavation model, caches, screening, donation, Survey, storage containers and the version-5 save round trip |
| `tests/modern947/Native950ArchaeologyTest.java` | rewritten for the new formulas (12 tests) |
| `tests/modern947/Native950SkillProgressTest.java` | version-5 tail offsets plus a new round-trip/bounds test |

`Skills.java`, `Player.java`, `Native950Production*.java`, `Native950Toolbelt.java`,
`ui-bindings-950.json` and `invention-archaeology-assets-950.properties` are **untouched**.

---

## 3. Mechanics implemented, with citations

### 3.1 Excavation (audit A1–A11, B3–B5, B8)

| Value | Implementation | Source |
| --- | --- | --- |
| Cycle | 4 ticks (`EXCAVATION_TICKS`) | `Module:Skill_calc/Archaeology/data` `p.tick = 4` |
| Progress per attempt | the mattock's **precision**, subtracted from the hotspot's `hitpoints` on **every** completed attempt | `Module:Archaeology Hotspot Calculator Module`: `ggained = havg/(e/precision)` — artefacts per hour is attempts ÷ (hitpoints ÷ precision), i.e. one precision "hit" per attempt |
| Material chance | `0.21 + focus × 0.0111`, as `2100 + 111×focus` in ten-thousandths | same module, line `local s = 0.21 + focus*0.0111`; `f = havg * s` is the material count |
| Success XP | the hotspot's `successxp`, paid when a material is found | same module, `q = n*f*a…` with `a = hotspot.successxp` |
| Failure XP | the hotspot's `failxp`, paid when no material is found | same module, `l = havg * z * d` with `z = 1-s`, `d = hotspot.failxp` |
| Artefact | granted when remaining progress reaches 0, then the hotspot resets to full; pays `artefactxp` | `Excavation hotspots`; module `i = ggained * b` |
| Soil | independent 14% roll per attempt for the hotspot's own soil id | `p.soilprobability = 0.14` — "independent of success/failure chances" |
| Uncover XP | the hotspot's own `uncoverxp` column, paid **once** per hotspot. `artefactxp / 2` on 79 of the 86 rows; the other 7 carry the value their page actually prints, which the wiki rounds (Administratum 65 vs 63, Cultist footlocker 66 vs 65.5, Prodromoi 85 vs 85.5) or contradicts (Gravitron research debris prints 646 = the *full* artefact XP, Aughra remains 618.5 vs 608.5) | each hotspot page's "Uncovering the hotspots yields a one-time reward of N Archaeology experience"; `Centurion remains` (40, artefactxp 80) |
| Artefact selection | weighted table with wiki bad-luck mitigation: weight `>> (occurrences in the last five artefacts)`, floor 1 | `Archaeology#Artefacts` ("half as likely… last five earned artefacts") |
| Animation | `Animation(830)`, pinned | no Archaeology-specific sequence identified in the 950 cache (audit C11) |

This corrects **A1** (100% → 21%+focus), **A2** (fail XP now paid), **A3/A4** (per-hotspot
`successxp`/`artefactxp` replace `level×2`/`level×5`), **A5** (real hitpoints and precision damage),
**A6** (3 → 4 ticks), **A7** (soil), **A8** (focus), **A9** (weighted tables), **A10** (bad-luck
mitigation) and the Survey half of **A11**.

Per-hotspot numbers (level, successxp, failxp, artefactxp, uncoverxp, hitpoints, soil, weighted
material and artefact tables) come from `Module:Skill_calc/Archaeology/data` through the audit-stage
join `reports/archaeology-hotspot-join.tsv`; every object id, material id, artefact id and soil id
in the table is a pinned 950 cache identity and rows whose ids fail the pin are dropped at load.

Worked example (asserted in the acceptance program): Centurion remains — level 1, hitpoints 25,
successxp 8.0, failxp 1.0, artefactxp 80.0, uncoverxp 40.0, soil Senntisten soil 49516, materials
Imperial iron 49444 / Purpleheart wood 49445, artefact Centurion's dress sword (damaged) 49741. A
bronze mattock (precision 5) needs exactly five attempts per artefact; a rune mattock (precision 30)
needs one.

### 3.2 Mattocks (audit A18, B8, B21)

`PRECISION` and `FOCUS` are the full wiki `Mattocks` table:

```
bronze 5/0  iron 10/1  steel 15/1  mithril 20/2  adamant 25/2  rune 30/3  orikalkum 40/3
necronium 50/4  bane 60/5  elder rune 70/6  dragon 50/4  crystal 60/5  imcando 70/6
Mattock of Time and Space 80/7  Guildmaster Tony's 85/9
```

Four identities from the audit's B21 were added: 49534 (the second Bronze mattock), 49582/49583
(Augmented Mattock of Time and Space, precision/focus copied from the unaugmented 49581 per the wiki
"Augmentation" section) and 59630 Pickaxe of the Ages (wiki precision 80; focus is not documented, so
it uses the level-99 focus 7 — stated here as a local approximation). Every mattock still has to pass
the cache params `770 == 27` and `level >= 771`.

**A18/B22 needs no change**: `Native950Toolbelt` already refuses a belt slot when
`player level < variant level`, and `resources/native950/toolbelt-950.json` already carries
`skill 27` and the correct level for all fourteen belted mattocks.

### 3.3 Restoration (audit A12, B1, B2)

`recipes()` no longer uses a hard-coded id list. It scans every pinned 950 item and accepts the row
when `2640=28` (Archaeology production), `2641=64` (restoration subcategory), `2646=1`, `2696=28`
and `2698=0`, taking level from `2645`, XP from `2697/10` and inputs from `2655..2664` / `2665..2674`.
That yields **242** rows spanning levels 1–120 (the audit's expected count). The cache holds 245 such
items; the three extras are the *noted* templates of rows already present (49966 Spear of
Annihilation, 57023 Balarak's sash brush, 57034 Skeka's hypnowand, each `base=` a kept id), rejected
by `Native950ArchaeologyAssets.item`'s cert/lend/bind/shard-template filter, so no content is lost.
Input items are no longer
required to be known materials, so rows that consume an ordinary item (for example
49631 Avian song-egg player, which needs a Diamond 1601) are now available.

The restoration menu lists only rows the player's level allows **and** whose non-material inputs
(the damaged artefact) are in the backpack — 242 rows would not fit the production menu. That is a
presentation choice, not a gameplay gate: `startRestore` still accepts any cache row.

`MATERIAL_IDS` became `resources/native950/archaeology-materials-950.tsv`, 47 rows, slots 0–3
unchanged (`49444, 49445, 49460, 49514`) so every existing saved store keeps its meaning. The loader
refuses to start if slot 0 or slot 3 moves, if a slot is missing, or if a material's cache name or
`771` level no longer matches the file. `MATERIAL_SLOTS` stays 64 and the saved `archaeology int[64]`
is unchanged, so **no save migration is needed for materials**.

Cache-vs-wiki disagreement recorded by the audit (**A20**): item 61740 *Ninbaradari mural* has
`2645 = 82` in the 950 cache against 88 on the wiki. The cache wins; the implementation reads 82.

### 3.4 Material caches (audit B12)

`Material cache (<material>)` objects are resolved at runtime by name against the material table, so
no hand-written id list exists: **64** cache objects resolve, with 11 `Material cache (depleted)`
shells. Excavating one rolls the same `0.21 + focus × 0.0111` material chance and yields exactly one
material, **never** an artefact (wiki `Material caches`: caches "do not contain artefacts").

Experience: the wiki `Archaeology training` page says a cache's "experience given won't match that of
excavation hotspots, because no artefacts can be found at caches" — so caches do pay the per-attempt
experience, but no per-cache rates are published anywhere. Each cache therefore borrows the
`successxp`/`failxp` and the soil of the **lowest-level hotspot that yields the same material**, and
pays no artefact experience. That is a stated approximation (§6). Soil uses the same independent 14%
roll; the wiki's "caches in non-dig-site areas do not yield any soil" cannot be evaluated because the
950 object definitions do not mark which placements are inside a dig site.

Level gate is the material's own cache param `771`. Depletion follows the wiki ("cannot
deplete on the first two gathering actions", then deplete like a tree): after the second successful
gather there is a 1/8 chance per attempt of replacing the cache with the nearest lower depleted shell
for 60–120 ticks via `World.spawnTemporaryObjectWithReplacement`. The 1/8 rate and the 60–120 tick
respawn are **local approximations**: the wiki documents neither.

The 950 map already places **263** material caches, so these need no spawning.

### 3.5 Soil and screening (audit A7, B5, B6, B7, C1)

The eight screening rows are read from the cache exactly like restorations
(`2640=28 2641=64 2646=2 2696=28`): 49516 Senntisten soil (level 1), 49517 Ancient gravel (5),
49521 Fiery brimstone (20), 49519 Saltwater mud (42), 61709 Mossy peat (52), 49523 Aerated
sediment (70), 50696 Volcanic ash (73), 49525 Earthen clay (76).

The cache stores **0 XP** for seven of the eight (only Senntisten soil carries `2697=10`), because
retail screening XP is level-banded and computed by script. The wiki `Screening` bands are used
instead: **1 / 3 / 5 / 12 / 20 XP at levels 1 / 38 / 71 / 93 / 111**, 3 ticks per soil.

Material yield uses the wiki `Screening#Formula`:
`stat_random = 10000 × floor(31 + (level-1)(high-31)/98)` with `high` = 75 (≤37), 88 (38–70),
105 (71–92), 140 (93–110), 194 (111+), rolled against `0 ≤ r < 2,550,000`; nothing is produced when
`stat_random < r`. On a yield, a 1/1000 roll gives an artefact from a random eligible hotspot for
that soil (subject to the same bad-luck mitigation), otherwise a material from that hotspot's
weighted table. **Exactly one such roll per heap of soil**, as `Screening#Formula` describes it
(`SCREEN_ROLLS = 1`). An earlier draft ran two rolls on the theory that item param `2646 = 2` was a
roll count; a census of every `2640 = 28` item refutes that (`2646` is 1 on all 245 restorations,
2 on all 8 soils, 40 on *Wingsuit v1* and 67 on *Ring of Kayazu*), so it is a recipe discriminator
and must not multiply the yield. Eligible hotspots are those
whose soil matches and whose level the player has, matching the wiki rule that screening returns
materials "that your level (when screening) allows and that come from the same dig site as the soil".

**Surface deviation (audit C1):** object 115418 "Screening station" has **no menu options at all** in
the 950 object definitions, and `ui-bindings-950.json` binds no Archaeology interface. Screening is
therefore offered through the Archaeologist's workbench and the material storage containers, and the
station itself remains inert. This is recorded as a deviation, not a fix.

### 3.6 Chronotes and the museum donation bin (audit B15)

`resources/native950/archaeology-artefacts-950.tsv` maps 226 restored artefact item ids to their base
chronote value (wiki `Artefacts` table, joined to cache ids by name). The museum donation bin 115423
accepts `Donate` (one artefact) and `Donate all`, paying **40%** of the base value in chronotes
(item 49430), rounded down — wiki `Museum donation bin`: "40% of the base chronote value that would
otherwise have been received had the artefact been given to a collector". The exchange is atomic and
refuses when there is no room for the chronotes.

Six wiki artefacts could not be matched to a 950 restored item by name and have no chronote value;
they simply cannot be donated.

### 3.7 Survey, storage containers and the dev route (audit A11, B14, B23)

* `Survey` (cache option 4) on a hotspot prints its level, remaining progress, dig site, materials,
  artefacts and soil as chat text; on a material cache it prints the material and states that caches
  never hold artefacts. Retail opens a client popup that is not bound (audit C9).
* Material storage containers 117403, 117404, 125134, 129017 (`Store`, `Deposit all`, `Configure`)
  now open the same store/withdraw/screen/restore menu as the workbench. The retail container's own
  grid and its 25→40 distinct-material cap stay out of reach (audit C3/A19); the store is still the
  existing 64-slot array.
* `;;nxt archaeology` → 3356,3394 (beside the map's own Archaeology Campus workbench at 3355,3393,
  with the donation bin at 3350,3401 and the screening station at 3378,3383 nearby).
  `;;nxt digsite` → 3363,3392, beside the two Campus excavation hotspots.
  `;;item`, `;;obj`, `;;npc` and every other `;;nxt` destination are unchanged.

### 3.8 World placement (audit A15, B13)

`temp/skills4/out/archaeology-map-probe.txt` shows the 950 map contains **no** excavation-hotspot
placements at all (263 material caches, 17 support objects, 4 "Mystery remains" and nothing else).
Hotspots are therefore spawned, one per row, from `archaeology-placements-950.tsv`.

The anchor rule is **material consistency**: each hotspot is anchored beside a real 950 map placement
of a material cache for one of its own materials, preferring the most dig-site-specific material
first and then staying in regions that dig site has already used. Region 13365 (the Archaeology
Campus teaching microsite) is excluded from the generic pool so unrelated dig-site hotspots do not
land on the Campus lawn. The runtime then does the existing radial free-tile search from the anchor,
so the map chooses the exact tile.

Two exceptions preserve earlier behaviour: Centurion remains stays at 3363,3393 and Venator remains
keeps a Campus spawn at 3363,3384 (region 13365) so `Native950WorldAcceptance`'s public-station
check and the third pass's starter route keep working; Venator remains is **also** spawned at its
Kharid-et anchor. 87 placement rows across 26 regions.

**Measured result (verify stage).** `Native950Archaeology.PLACEMENT_RADIUS` is the search radius
*and* the repeat-check window (the same constant, so a spawn can only land inside the window the
idempotence check scans and re-loading a region can never duplicate a hotspot). At the implementation
commit it was 10 (window 12) and **four rows silently failed** to find a free tile — Destroyed golem,
Goblin trainee remains, Cathedral debris and the Kharid-et Venator anchor — leaving three hotspots
with no world placement at all. Raised to **24**: **86 of the 87 rows now spawn**, all 86 hotspots
are reachable, and a probe over all 26 regions reports **zero** overlaps with existing scenery and
zero hotspot-on-hotspot overlaps (footprint plus a one-tile walkable margin, checked against the
region's own objects in all four slots), with `populateRegion` run twice per region to confirm
idempotence. Displacement from the anchor is ≤ 4 tiles for 63 rows and ≤ 17 for the rest (worst:
Goblin trainee remains 17, Destroyed golem 13, Cathedral debris 12), all inside their own dig site.
The one remaining failure is the **Kharid-et Venator remains anchor (region 9590, 2430,7601)**: that
spot has only 18 walkable tiles within radius 24 and no legal footprint at all, so that duplicate row
never spawns. Venator remains is unaffected in play because its Campus placement succeeds.

This is an approximation and is stated as one: the wiki's exact dig-site coordinates are not in the
950 map, so "beside a cache of its own material at its own dig site" is the closest defensible rule
available from cache evidence alone.

---

## 4. Persistence

`Native950SkillProgress` now writes **version 5** and still decodes versions 1–4 byte for byte
(including the fixed `excavation int[2]`). The new bytes are appended at the very end of `encode()`,
after the toolbelt section, and are read only when `version >= 5`:

```
--- BEGIN Archaeology fourth pass (branch skill/archaeology), version>=5 only ---
u16  hotspotPairs        0..512, always even   // per-hotspot remaining progress
     repeated hotspotPairs/2 times:
       s32 objectId              1..200000
       s32 remainingHitpoints    0..1000000, clamped to that hotspot's hitpoints on restore
u8   artefactHistoryCount 0..5                 // bad-luck mitigation, newest first
     repeated artefactHistoryCount times:
       s32 damagedArtefactItemId 1..65534
u16  uncoveredCount       0..256               // hotspots whose one-off uncover XP was paid
     repeated uncoveredCount times:
       s32 hotspotObjectId       1..200000
--- END Archaeology fourth pass ---
```

Total for an empty block: **5 bytes** (`00 00`, `00`, `00 00`). Every count is bounded on decode and
every value is bounded again in `Native950Archaeology.validateHotspots` /
`validateArtefactHistory` / `validateUncovered`, which the `Native950SkillProgress` constructor calls,
so a malformed section throws before any state is written. On restore, an object id that is not a
known hotspot is dropped and `remainingHitpoints` is clamped to that hotspot's hitpoints.

`restoreHotspots` replaces the **whole** table (hotspots absent from the snapshot go back to full
progress), so it is applied only when the version-5 section is non-empty; that keeps a version-1–4
save's legacy `excavation int[2]` counters meaningful. Those counters are still produced and consumed:
`excavationProgress` derives them from the real remaining progress of 116393/117101 scaled to the old
caps (10 and 32), and `restoreExcavationProgress` converts them back. With no cache loaded (unit
tests) they fall back to the original `native950.archaeology.progress.*` attributes, so the third
pass's save tests are unchanged.

Nothing else about the save format changed; no player file was written or migrated.

---

## 5. Commands and results

```
source <project>/temp/skills4/tools.sh

# data generation (audit-stage probe output + wiki tables -> runtime TSVs)
python tools/archaeology_build_data.py       temp/skills4/out .
    hotspots: 86 rows / materials: 47 rows / chronotes: 226 rows (6 wiki artefacts unmatched)
    unresolved: 16
python tools/archaeology_build_placements.py temp/skills4/out .
    placements: 87 rows in 26 regions

# pins
s4_probe archaeology tools/ArchaeologyPinProbe.java ArchaeologyPinProbe <worktree>
    pins=906 items=693 objects=192 npcs=20

# runtime table sizes + verifyCacheBindings
s4_probe archaeology tools/ArchaeologySummaryProbe.java ArchaeologySummaryProbe
    verifyCacheBindings: OK
    hotspots=86  materials=47  materialCaches=64  depletedCacheShells=11
    screeningSoils=8  restorations=242  chronoteRows=226  placements=87
    hotspotLevels=1..120 distinct=71

s4_compile archaeology                      -> 0 errors
bash temp/skills4/check-eol.sh archaeology  -> 0 rewritten file(s) found
```

### Acceptance

```
s4_run archaeology com.rs.game.player.client.Native950InventionArchaeologyAcceptance
PASS: 242 cache restoration rows, levels 1-120, exact level gate and atomic material consumption
PASS: 11 cache restoration recipes across every level band combine backpack and storage, ...
PASS: actual 950 mattock requirements/strongest backpack/equipped priority, wiki focus table,
      bronze 5 vs rune 30 precision damage, legacy version-4 progress conversion, blue gauge
      removal and movement cancellation
PASS: 4-tick cycle, precision damage arithmetic, one-off uncover XP, artefact grant/reset/history,
      soil drops and the level gate
PASS: material cache identity, material level gate, material/soil yield with borrowed hotspot XP,
      no artefacts, and Survey
PASS: eight cache screening rows, level gates and the 1/3/5/12/20 XP bands
PASS: museum donation bin pays 40% of the wiki chronote value and refuses an empty backpack
PASS: Survey, material storage containers and the version-5 hotspot/artefact/uncover save round trip
PASS: eight manufacture recipes, every cache restoration row, ordinary 910 disassembly, component
      storage, full-backpack excavation resume, level 1 tutorial, level/tool/cancellation/distance guards
PASS: 8 Invention and 242 Archaeology recipes; 4592 original engine ticks, 5603 decoded native
      frames, 442 stat updates. No account save, listener, or authentication.
```

The whole 47-program acceptance batch from `temp/skills4/baseline-acceptance-batch.json` was run
against this branch. 40 pass and exactly the seven that already fail on the unchanged baseline still
fail; there are no new failures. Notable ones affected by this branch:

```
Native950WorldAcceptance              PASS (both public Archaeology plots still placed exactly once)
Native950InventionPlacementAcceptance PASS (region 13365 still spawns exactly the 2 Campus hotspots)
Native950InventionRoutingAcceptance   PASS (routed Excavate -> Store -> Restore, 250 pinned recipes)
Native950ToolbeltAcceptance           PASS
com.rs.tools.modern.Native950CachePreflight  PASS (calls verifyCacheBindings)
```

The seven acceptance programs that already fail on the unchanged baseline
(`Native950CraftingRoutingAcceptance`, `Native950FishingCookingAcceptance`,
`Native950MiningAcceptance`, `Native950ProductionAcceptance`,
`Native950ProductionSecondPassAcceptance`, `Native950SkillingAcceptance`,
`Native950SmithingAcceptance`) belong to other skills and are untouched.

### Unit tests

```
s4_test archaeology Native950ArchaeologyTest                -> OK (12 tests)
javac+JUnitCore modern947.Native950SkillProgressTest        -> OK (12 tests)
```

`Native950ArchaeologyTest` covers: material store isolation and validation, append-only material
slots, the wiki precision/focus table, `0.21 + focus × 0.0111`, the screening XP bands and the
`stat_random` formula, cumulative-weight table selection, bad-luck mitigation halving, version-5
section bounds, the legacy counter bounds and the blue progress-gauge channel.
`Native950SkillProgressTest` adds a version-5 round trip through `Native950SaveStore`, an unchanged
version-4 read and rejection of an oversized Archaeology section.

---

## 6. What was not built, and why

### Dropped rows

`reports/archaeology-unresolved.txt` lists all 16 unresolved lines (some are name variants of the
same page). Against `Module:Skill_calc/Archaeology/data`'s 93 hotspot entries, exactly **eight** are
not in the runtime table; a further group of event/clue hotspots is not in that module at all:

* **Mystery remains, Fort debris, Barricade, Forum entrance, Runic debris, Standing stone debris,
  Blood altar** — event/clue-scroll hotspots that `Module:Skill_calc/Archaeology/data` does not list
  as trainable rows at all, and/or that have no cache object id.
* **Lunar wheel debris, Arbour rubble, Weaver's hut debris, Shrine debris, Cauldron debris,
  Blood altar (excavation hotspot), Dragonkin remains, Orthen rubble** — the eight
  `Module:Skill_calc/Archaeology/data` rows with **no usable `hitpoints`**. Corrected after
  verification: their *rendered* pages **do** publish success and failure experience (the infobox
  "Excavation experience — Material / Nothing" cells, e.g. Cauldron debris 39.3 / 4.3, Orthen rubble
  56.5 / 6.2); only `hitpoints` is absent — `? (edit)` on the six Moonrise rows and a placeholder `0`
  on Dragonkin remains and Orthen rubble. Without hitpoints the whole excavation model (progress,
  precision damage, artefact cadence) is undefined. The module has a fallback estimate for level > 19
  (`e = 17500/(1+25×1.035^(-2(level-20)))+3000`), but inventing rates was judged worse than omitting
  eight rows. Levels 1–120 are fully covered without them (71 distinct levels).

The runtime table therefore holds exactly the 85 fully-specified module rows plus Centurion remains
(level 1, hitpoints 25, 8/1/80, uncover 40 — taken from its own page, since the calculator module has
no entry for the tutorial hotspot) = **86**.

### Deferred systems (audit section 5)

| Audit | Item | Status |
| --- | --- | --- |
| C1 | Retail screening interface | screening exposed through the workbench/containers instead; object 115418 has no options in the 950 cache |
| C2 / B16 | Collections and the 79-collection log | **not built.** The 16 collector NPCs and their menu option 5 exist, and `reports/archaeology-wiki-collections.tsv` holds the data, but the collection log, per-collection reward screens and the collector dialogue tree are unbound; the donation bin now provides the chronote route instead |
| C3 / A19 | Material storage container grid, 25→40 distinct cap | unbound; the 64-slot store and the production menu remain |
| C4 | Relics and relic powers | unbound mastery screen, monolith objects, per-relic effects |
| C5 | Qualifications | 26931 offers `Check qualifications`; the screen and its upgrades are unbound |
| C6 | Mysteries and research | unbound |
| C7 | Ancient Summoning / Ancient Invention / artefact weapons | gated behind C4/C5 |
| C8 / B25 | Sift Soil (Lunar 91) and Auto-screener v1.080 | the cache rows exist; the Lunar spellbook is not a bound surface and the auto-screener needs an Invention discovery |
| C9 | Uncover popup | replaced by chat text; the uncover XP is paid on the first completed excavation of a hotspot instead of on a soil cover, because the 950 map places no soil covers and the cache carries no cover→hotspot link |
| C10 / B18 | Tetracompass digs and ancient caskets | needs a clue/instancing subsystem; the 49956 assembly recipe is an ordinary cache row and is available through the workbench |
| C11 | Dedicated excavation animation | `830` (generic digging) retained and pinned |
| C12 | Dig-site travel network | `;;nxt archaeology` / `;;nxt digsite` are the substitute |
| B17 | Archaeological soil box 49538 | not built |
| B19 | Balarak's sash brush equip effect | the level-103 recipe is an ordinary cache row and works; the +5% success/precision equip effect is not modelled |
| B20 | Consumable buffs (49946–49949) | not built |
| B26 | Time sprites | not built |
| A16 | Centurion remains "tutorial only" | **deliberately not enforced**: there is no Archaeology tutorial in this port, so gating the level-1 hotspot would remove the only level-1 excavation |
| A17 | Centurion duplicate artefact entry | fixed — the table now holds one artefact (49741) |
| A21 | Restoration cycle length | still 3 ticks, still undocumented on the wiki; unchanged local value |

### Local approximations, stated plainly

1. **Hotspot placement** — anchored beside a real material cache of one of the hotspot's own
   materials (§3.8). The 950 map holds no hotspot placements and the wiki's coordinates are not
   derivable from the cache.
2. **Material-cache depletion** — 1/8 per attempt after the first two successful gathers, 60–120 tick
   respawn. The wiki documents the behaviour ("deplete like trees", "the higher level the cache the
   longer it takes to respawn") but no numbers; the respawn does **not** scale with level.
3. ~~**Pickaxe of the Ages focus**~~ — **not an approximation.** `{{Infobox mattock}}` on
   `Pickaxe of the Ages` publishes `precision = 80` and `focus = 7`; the implemented 80/7 is the wiki
   value.
4. **Augmented Mattock of Time and Space (49582/49583)** — precision 80 / focus 7, copied from the
   unaugmented 49581 per the wiki's statement that augmentation does not change the tool stats.
5. **Restoration menu filtering** — only rows at or below the player's level whose damaged artefact is
   carried are listed (242 rows will not fit the production menu). No gameplay gate was added.
6. **Uncover XP timing** — paid on the first completed excavation attempt at a hotspot rather than on
   uncovering a soil cover (§3.5/C9).
7. **Material-cache experience and soil** — borrowed from the lowest-level hotspot that yields the
   same material, because the wiki says caches pay experience but publishes no per-cache rates
   (§3.4). Soil is rolled at the same 14% everywhere, since the cache definitions do not say which
   placements sit inside a dig site.
8. **Restoration delay** — 3 ticks per artefact, inherited from the third pass, undocumented.
9. **Eight hotspot rows omitted** for missing wiki rates (above) rather than estimated.

---

## 7. Wiki pages relied on

Archaeology · Archaeology/Level up table · Archaeology training · Archaeology skill guide ·
Excavation hotspots · Excavating · Dig sites · Kharid-et Dig Site · Everlight Dig Site ·
Infernal Source Dig Site · Stormguard Citadel Dig Site · Warforge Dig Site · Orthen Dig Site ·
Senntisten Dig Site · Daemonheim Dig Site · Archaeology Guild excavation site · Mattocks ·
Pickaxe of the Ages · Artefacts · Materials (Archaeology) · Material caches ·
Material storage container · Soil · Screening · Sift Soil · Chronotes · Museum donation bin ·
Screening station · Archaeology collections · Relics · Qualifications · Auto-screener v1.080 ·
Archaeological soil box · Tetracompass piece · Ancient casket · Centurion remains · Venator remains ·
and the ~190 per-hotspot and per-artefact pages cached under `temp/skills4/wiki/archaeology/`.

Data modules: `Module:Skill_calc/Archaeology/data`,
`Module:Archaeology Hotspot Calculator Module`, `Module:Hotspot artefacts`,
`Module:Infobox Archaeology Excavation hotspot`, `Calculator:Archaeology`,
`Calculator:Archaeology/Restoring artefacts`.
