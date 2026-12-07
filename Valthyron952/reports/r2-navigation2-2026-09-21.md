# TOP50 #1 Generic object navigation - round 2 (stream navigation2, 2026-09-21)

Baseline `bf168e8` (merged master after the tier 1-2 pass), branch `r2/navigation2`, worktree
`temp/top50/wt/navigation2`. Specification: `temp/top50/prompts/navigation2.md`, the previous pass's
report `reports/top50-navigation-2026-09-20.md` (its "What remains refused, and why" and
"Verification (adversarial)" sections) and `temp/top50/AGENT-BRIEF.md`.

User instruction for this round: no new quest content. Nothing below implements, starts or advances a
quest. **Two later corrections, in order:** the adversarial verification found that the geometric
mirror rule had wired three Gu'Tanoth cave passages and an "Underground Pass" pair with no gate at
all, and recorded it as the one unresolved HIGH item; the round-2 follow-up (last section of this
report, "Round 2 verification follow-up") then resolved it - the three caves turned out to be the
Skavid caves, which retail gates on a held ITEM, the Underground Pass pair turned out to be a false
pair (a West Ardougne bedroom ladder), and the requirement column gained a `quest:` term that READS
the quest owner's existing registry without implementing anything. Where a section below contradicts
that last section, the last section is what shipped.

## Headline

| | baseline `bf168e8` | this round | after the verification fix | after the round-2 follow-up |
|---|---|---|---|---|
| `object-navigation-950.tsv` rows | 154 | 328 | 329 | **306** |
| distinct object ids in the table | 124 | 244 | 245 | **224** |
| object / item / quest pins | 124 / 0 / 0 | 245 / 1 / 0 | 246 / 1 / 0 | **220 / 1 / 4** |
| rows carrying a gate | 0 | 7 (5 skill, 2 item) | 7 | **17** (5 skill, 8 item, 4 quest) |
| acceptance | 63 checks, 57 encrypted passages | 88 / 79 | 89 / 80 | **105 checks, 91 encrypted passages** |

The fourth column is the adversarial verification's one data fix: the Monastery of Ascension exit
`84724`, whose absence left the newly wired entrance one-way. The fifth is the round-2 follow-up,
which **removed 31 rows** (19 false pairs the mirror rule had wired through buildings' own ladders),
**added 7** (the four Skavid caves the wiki documents and three of their exits) and **gated 10 more**.
Both are detailed in their own sections at the end.

Every one of the baseline's 154 rows is still present, byte-for-byte in columns 1-15 and with its
`source` unchanged; only the new `requirement` column was inserted before `source`. That was checked
mechanically after every regeneration (`missing 0 changed 0`).

## 1. Enter/Exit at large

### What the 14,681 number actually is

The previous report's headline ("14,681 placements of 1,063 definitions carrying Enter/Exit; the
table answers 20") is arithmetically right but badly overstates the missing navigation, and this
round's first result is the breakdown. Recomputed from the committed map scan
(`reports/probes/navigation-map-scan-950.tsv.gz`):

| slice of the 14,681 | placements | note |
|---|---|---|
| doors, gates, portcullises (wall types 0-3/9, or the name says door/gate/portcullis) | 11,839 | their "Enter" walks *through*; `handleDoor`/the door owners answer these, a destination table must not. 6,484 of them are the ten Daemonheim dungeon-door definitions (50342-50348, 53948/53949, 55762/55763), owned by Dungeoneering. |
| portals (non-door, name contains "portal") | 851 | teleport interfaces, minigame and Dungeoneering home portals - a different family. |
| instanced copies at x >= 8192 | 964 | the map's own instance band, never the live world. |
| **the real remainder** | **1,027** | 524 definitions. |

Of that real remainder the table answered **15** at baseline and answers **31** now. Counting the
same way the previous report did (every Enter/Exit placement, doors included) the figure is 20 -> 36.

### How the new destinations were found

Three evidence rules, implemented in the new committed probe
`tools/navigation/NavigationPairDiscover.java`. Nothing is emitted that the rule does not support,
and every emitted row still has to survive `NavigationValidate`.

1. **The underground mirror band.** The 950 map lays a dungeon, cellar or cave out at its surface
   entrance's own x and its y + 6400. This is measured, not assumed: the surface/underground rows the
   previous pass hand-validated from the wiki land on +6400 (Lumbridge cellar +6400, Falador +6400,
   Ice Mountain +6400, Edgeville +6400, Taverley -1, Varrock +8, Karamja +2). A surface descender is
   paired with an underground ascender only when each is the other's *nearest* within 12 tiles.
   Doors, gates, portcullises and portals are excluded, and so are teleport families whose other end
   the map does not lay out under them (Runecrafting altar ruins, altars, obelisks, fairy rings,
   spirit trees, lodestones) - without that exclusion the rule wrongly paired the Mind altar ruins at
   2981,3513 with an unrelated ladder three tiles from its mirror.
   Beyond 3 tiles the pair must additionally survive an **isolation check**: a bounded flood fill from
   the arrival tile must reach exactly one ascender, i.e. the "small cave interior whose only exit
   object points back" case the prompt names. A crowded component with a distant partner is refused.
2. **`Walk-up`/`Walk-down` plane pairs** (section 2 below).
3. **A cited wiki coordinate** (section 2, the Varrock Museum).

**Independent corroboration of rule 1.** Run against the legacy-curated Mining Guild and Dwarven Mine
ladders, the rule reproduces five hand-curated 910 destinations exactly, with no knowledge of them:
6226 @3019,9738 -> 3019,3337; @3018,9739 -> 3017,3339; @3020,9739 -> 3021,3339; @3019,9740 ->
3019,3341; @3019,9850 -> 3018,3450. Those five rows already existed in the table with those exact
tiles, harvested from `ObjectHandler.java`.

**A discovered pair never overrides a curated row.** The probe reads the baseline table and compares:
where the curated destination agrees with the mirror's (within 6 tiles) the curated row simply wins
the duplicate contest and the *other* side of the pair is still new information; where it disagrees,
the mirror correspondence is what is wrong and the **whole pair is refused**, so half a pair is never
wired alone. That rule refused **five** of the twelve refused pairs (the other seven failed the
isolation or free-tile check); corrected here by the adversarial verification, which counted the
`REFUSE` lines in `reports/probes/navigation-pair-discovery-diagnostics.txt`:

- `47643 Stairs @3115,3356,0` <-> `32015 Ladder @3117,9754,0`: the table already sends 32015 to
  3092,3361 (the Draynor Manor bedroom). The RS3 wiki "Draynor Manor" article says the eastern
  ground-floor staircase leads to *Count Draynor's* small basement, a different room from the
  bedroom ladder's "main dungeon" - so 47643 is not 32015's partner and stays refused.
- `133 Ladder @3092,3362,0` <-> `164 Stairs @3080,9772,0`; `104526 Stone Column @3069,3857,0` <->
  `32015 @3069,10256,0`; `1765 Ladder @3017,3849,0` <-> `104525 Rock @3018,10249,0` (the curated
  Wilderness cross-link, from both ends); and `7434 Trapdoor @3681,3498,0` <-> `5262 Stairs
  @3689,9887,2`, all refused the same way.
- `36772 Ladder @3207,3223,3` (the Lumbridge castle roof ladder) <-> `29355 @3209,9616,0` (the
  Lumbridge cellar ladder) is nonsense the mirror geometry suggests because both sit near x 3208, but
  it was **not** the curated-row check that caught it: the diagnostics record it as `UNPAIRED`,
  rejected by the mutual-nearest rule because 29355's own nearest surface descender is the Lumbridge
  kitchen trapdoor 36687. (The earlier wording credited the wrong mechanism.)

### Result

`# mirror pass: mutual pairs=105 emitted rows=196 pairs refused=12`, plus 4 `Walk-up`/`Walk-down`
plane pairs and 1 wiki pair: **98 pairs, 206 candidate rows**, of which 40 were dropped by the
validator as duplicates of curated rows and the rest kept. Every accepted and refused pair, and 87
descenders whose mirror-nearest ascender was not mutually nearest, are listed with reasons in
`reports/probes/navigation-pair-discovery-diagnostics.txt`; the emitted candidates are
`reports/probes/navigation-pair-candidates.tsv`.

**Placements closed and remaining** (denominator = every placement of that family in the 950 map):

| family | placements | answered before | answered now | remaining |
|---|---|---|---|---|
| Enter/Exit, doors and portals and instance copies removed | 1,027 | 15 | **31** | 996 |
| Enter/Exit counted the old way (all 14,681) | 14,681 | 20 | **36** | 14,645 |
| ground-level `Climb-down`/`Climb down`/`Descend` | 429 | 16 | **55** | 374 |
| `Walk-up`/`Walk-down` | 64 (26 outside the instance band) | 1 | **13** | 13 real placements |
| Trapdoor/Manhole | 203 (101 outside the instance band) | 5 | **13** | 88 real placements |

The 996 Enter/Exit placements still refused are refused for the same reason as before: the cache
stores no destination for them, no mirrored partner is mutually nearest, and no wiki coordinate was
found. They keep the existing game message rather than a guess.

## 2. Walk-up / Walk-down stairs

26 of the 64 placements are outside the instance band. **13 are now wired** (1 before).

- **Plane pairs** (the probe's second rule: an up placement paired with a down placement one or two
  planes higher, each the other's nearest within 8 tiles): `1730/1731` @2768,4682/4683 planes 1<->2;
  `24672/24673` @2898,3370/3368 planes 0<->1; `77506/77507` @2635,9512/9510 planes 0<->2;
  `77508/77509` @2648,9592 / 2644,9593 planes 0<->2.
- **Mirror pairs**: `2522/2523` Spooky stairs @2536,3268 <-> @2536,9672; `74864` (already wired).
- **Wiki pair**: `24428 Stairs Walk-down @3255,3451,0` <-> `24427 Stairs Walk-up @1758,4959,0`, the
  **Varrock Museum** and its Natural History basement. Evidence: the RS3 wiki "Varrock Museum"
  infobox carries `map1 = {{Map|mtype=square|x=3259|y=3449}}` for the ground floor and
  `map2 = {{Map|mapID=-1|x=1759|y=4962}}` for the Basement, and those are the only two placements of
  that stair family in either region. This one could not come from the mirror rule: the basement sits
  at 1759,4962, nowhere near 3255,9851, which is why its row's kind is `ENTER`/`EXIT` and not
  `DOWN`/`UP` (see "kinds" below). Fetched wikitext:
  `temp/top50/wiki/navigation2/Varrock_Museum.wikitext`.

**Still refused (13 placements).** `4919` (@2428,7787 and @3452,3243), `4923` (@2790,4589), `4971`
(x2), `4972` (x2), `4973` (x2), `2523` (@2335,4645), `47643` (@3115,3356), and the second
`24427/24428` pair (@1310,6751 / @1249,6758). The 4919-4973 set belongs to one multi-level mine laid
out side by side at plane 0 around x 2660-2830, y 4400-4620 (its lift, large-door and ladder
furniture is ids 4937-4970). That dungeon's *ladder* pairs sit at a clean +64 x offset
(4967@2732,4529 <-> 4968@2796,4529; @2725,4486 <-> @2789,4486; @2696,4497 <-> @2760,4497), but the
`Walk` stairs do not sit at that offset, and the RS3 wiki has no coordinates for the area because it
is not live RS3 content. A guess there would teleport players into the wrong level, so they stay
refused. The second 24427/24428 pair sits in a copy of Varrock (ids 24349-24381 furniture) at
1240-1310, 6720-6760, i.e. a cutscene/instance area with no wiki coordinates; refused.

## 3. Trapdoors and manholes

**5 -> 13** answered placements; 88 of the 101 non-instance placements remain.

The single biggest cause of the old number was a **defect in the scan-side filter, found and fixed
this round**: the "is this a door?" test matched any name containing `door`, and **"Trapdoor"
contains "door"**. Every trapdoor was therefore excluded from pairing. With that fixed the mirror
rule closes:

- `881 Manhole @2632,3294,0` (Ardougne) Open -> 882 Climb down -> 2631,9694,0 -> Close, with the
  return `32015 Ladder @2632,9694,0`. This is a *second placement of the same id* as the Varrock
  manhole already in the table, which is exactly why rows are keyed by placement.
- `6434 Trapdoor @3118,3244,0` and `@3084,3272,0` Open -> `6435` Climb-down, with the return
  `26518 Ladder @3118,9643,0`. 6435 carries **no Close option in this cache**, so those two sets have
  no `CLOSE` row: the opened variant reverts on its own 60 s timer and a Close click is correctly not
  claimed. The JUnit invariant was tightened to match ("Close rows are a subset of Open rows, and
  every Open row has the movement row that makes opening worth anything") instead of the old
  "every Open has its Close", which is not true of this cache.
- `9472 Trapdoor @3008,3150,0` <-> `32015 @3008,9550,0`; `36691` (x2) <-> `83645`;
  `47160` <-> `47156`; `53693 Hatchway @3013,3517,0` <-> `41383`; `5131 @3543,3462,0` Open/Climb/Close
  <-> `5130`; `26933`/`36687` (already wired, re-derived and agreeing).

Opened variants are discovered, not assumed: the same name, the same footprint, a Climb option, no
map placement of its own, and the **only** such definition within 6 ids. 23 closed-lid placements
resolved a variant, 39 did not (4 were refused for having more than one candidate; the rest have no
same-named Climb-carrying neighbour at all) - those are listed in the diagnostics and stay refused.

## 4. Gated passages - the new `requirement` column

`object-navigation-950.tsv` gained a 16th column, `requirement`, before `source` (17 columns now).
Syntax: `+`-joined terms, each `skill:<name>:<level>` or `item:<id>:<count>`. Anything else - a quest
state, a controller, a varbit somebody else owns - is **refused by both the validator and the runtime
parser**, so a gate the engine cannot evaluate can never ship as a row that silently lets everybody
through. Evaluation lives in `Native950ObjectDestinations.Requirement` and runs in `use()` after the
reach check and before anything moves; skills are read as base levels (`getLevelForXp`), items as
*held* in the inventory and never consumed. The base-level read matches the legacy Mining Guild
handler (`ObjectHandler.java:4283`, `getLevelForXp`) but is **stricter than the legacy Monastery of
Ascension handler** (`ObjectHandler.java:2577`, `getSkills().getLevel()`), which accepted a boosted
Slayer level; the table has no per-row "boostable" flag, so the stricter read is used for both rather
than a guessed one. (Corrected here by the adversarial verification; the earlier wording claimed the
column read levels "exactly as the legacy handler for the same site read it", which is false for
84702.)

Of the 18 legacy sites the previous pass rejected at harvest for being gated, **3 are now wired**:

| site | gate | destination | evidence |
|---|---|---|---|
| `2113 Ladder` @3019,3338 / 3018,3339 / 3019,3340 / 3020,3339 (4 placements, the Mining Guild ladder's four quadrant objects) | `skill:mining:60` | per placement, beside the matching `6226` ladder (3019,9737 / 3017,9739 / 3019,9741 / 3021,9739) | legacy `ObjectHandler.java:4287`; RS3 wiki **Mining Guild** ("requires level 60 Mining to enter", `{{Map|x=3020|y=3339}}`) |
| `84702 Ascension dungeon` @2498,2886,0 | `skill:slayer:81` | 1095,579,1 | legacy `ObjectHandler.java:2581`; RS3 wiki **Monastery of Ascension** ("players must have a Slayer level of 81 or higher", `{{Map|mapID=28|x=2500|y=2887}}`) |
| the Lumbridge Swamp dark hole (section 5) | `item:954:1` | 3169,9573,0 | RS3 wiki **Lumbridge Swamp Caves** |

The other 15 stay refused, each for a stated reason:

- **No 950 map placement carrying a navigation option at all**, so there is nothing to key a row on:
  `100850` (Invention guild, Divination/Smithing/Crafting 80), `38815` (Woodcutting 37 / Mining 45 /
  Summoning 23 / Firemaking 47 / Prayer 55), `82605` (Agility 71), `47237` (Agility 90), `9294`
  (Agility 80), `75463` (Ranged 70), `31012`.
- **Two-ended shortcuts**: `82605`, `47237`, `9294`, `75463` also compute their destination from which
  side of the object the player stands on. A table row is keyed by placement + option and has no side
  dimension, so even with a map placement they could not be expressed.
- **Quest-gated**: `31002`/`31012` (Peril of Ice Mountain completion) and `42219` (sets a Nomad's
  Requiem stage). Excluded by this round's instruction and by the rule against wiring a gate the
  stream cannot evaluate.
- **Controller-owned**: `50552` (starts the Kalaboss controller), `111940`, `103520`.
- **`52860 Mysterious entrance` @3296,3306,0**: the legacy handler gates it on Mining 75, but the RS3
  wiki says "Mysterious Entrance" objects are **resource dungeon** entrances gated on *Dungeoneering*
  ("It requires a Dungeoneering level of at least 45 to enter" - wiki, Mining Guild). The legacy gate
  is wrong for this revision and the object belongs to the Dungeoneering owner, so it stays where it
  is rather than being wired with either number.

## 5. Varbit-state entrances

**Answer: yes, the transform routing can expose them, and the Lumbridge Swamp dark hole is now
wired.** The mechanism already existed for other owners: the client sends the *transformed child* id
in an object click, and `Native950Interactions.findObject` resolves it back to the map object through
a chain of `matches(object, id, player)` predicates (canoes, farming patches, prayer, agility,
thieving chests). This stream added one term to that chain and the table side to go with it.

**Inventory first.** The new committed probe `tools/navigation/NavigationTransformScan.java` walks all
10,332 map regions and reports every placement whose base definition carries **no** navigation option
but which transforms into a child that does - exactly the placements the option scan cannot see.
Result (`reports/probes/navigation-transform-states-950.tsv.gz`): **288 base definitions, 915
placements, 2,199 base/child rows; 284 selected by a varbit, 4 by a varp.** Almost all of them are
quest, minigame or instanced content whose variable another owner sets: Tomb doors (varbits
5117-5120, 96 placements), the Prifddinas-band Doorways (varbits 12654-12661), Beam, Rupert, boss
portals. A navigation table cannot legitimately claim those, because a passage is only available when
its owner has set the state, and this stream neither owns nor writes those varbits.

**Wired: the roadmap's own example.** Base `91021` at **3163,3166,0** is unnamed with no options and
is selected by varbit 4291; it transforms to `5947 "Dark hole under tree" [Climb down]` (value 0) and
`91020 "Dark hole under tree" [Climb-down]` (fallback). The RS3 wiki "Lumbridge Swamp Caves" infobox
gives `{{Map|mtype=square|x=3163|y=3166}}` and says "a rope is required to descend into the dark hole
under the tree". The return is `78630 Climbing rope @3169,9572,0`, the only navigation object in the
mirrored cave. Three validated rows were added (5947 and 91020 down, 78630 back up), the two downward
rows gated `item:954:1`.

Runtime changes, all inside this stream's own class except one line:
- `Native950ObjectDestinations.row()` falls back to the base's transform children when the base
  carries no option at that index, and looks the row up by *child id at the base's placement*.
- `Native950ObjectDestinations.matches(object, id, player)` accepts only ids the table names at that
  exact placement, so it widens nothing unvalidated.
- One added line in `Native950Interactions.findObject` (the whole shared-file change this round).
- `NavigationValidate` now requires that a row whose `mapId` differs from its `id` really is one of
  the map original's own transforms (`map original 91021 does not transform into <id>` otherwise).

**Stated approximation.** Retail ties the rope once and records it in varbit 4291. This
implementation requires the rope to be **held** every time, never consumes it and never writes the
varbit, because writing a varbit this stream does not own and consuming an item for a passage would
need persistence this stream deliberately did not take. Both transform states are wired, so the
passage works whatever value the varbit holds.

## Kinds, and why some `Walk-down` rows are `ENTER`

`UP`/`DOWN` in the table mean what the runtime and the validator check: a plane change, or the
y +/- 6400 underground band. A passage that crosses to another part of the map at the same plane -
the Varrock Museum basement at 1759,4962 - is `ENTER`/`EXIT` however its option is spelled. Table
kinds now: 135 UP, 127 DOWN, 40 ENTER, 14 EXIT, 7 OPEN, 5 CLOSE.

## Validator changes

- Optional 16th candidate column `requirement`, validated for syntax, skill name, level range, item
  id (a named item definition must exist) and count; accepted item ids are pinned as `item.<id>`.
- The explicit-approach rule is now **footprint-aware**: a tile within two of the object's *footprint*
  rather than of its origin corner. A five-tile cave mouth has no free tile within two of its corner,
  and the old rule rejected three otherwise-valid rows. The cacheless runtime parser, which cannot
  know the footprint, keeps a wider sanity bound (8 tiles) and is documented as such.
- A row whose `mapId` differs from its `id` must be either the same-named same-footprint opened
  variant (as before) or a genuine transform child of the map original (new).
- The sealed-pocket check the previous pass's verifier added is unchanged and still fires: the 13
  validation rejects are **exactly the same 13** as the baseline (`reports/probes/navigation-validate-rejects.txt`),
  including the `2020 Dead tree` sealed pocket.

## Files

New (stream-owned): `tools/navigation/NavigationPairDiscover.java`,
`tools/navigation/NavigationTransformScan.java`,
`reports/probes/navigation-pair-candidates.tsv`,
`reports/probes/navigation-pair-discovery-diagnostics.txt`,
`reports/probes/navigation-gated-candidates.tsv`,
`reports/probes/navigation-manual-pairs.tsv`,
`reports/probes/navigation-transform-states-950.tsv.gz`, this report.

Modified (stream-owned): `resources/native950/object-navigation-950.tsv` (154 -> 328 rows, then 329
after the verification fix; every line also gained the new empty `requirement` column, so the diff is
whole-file - it is a generated file owned by this stream),
`resources/native950/object-navigation-950.properties` (245 -> 246 object pins,
1 item pin, new `table.sha256`), `reports/probes/navigation-validate-rejects.txt`,
`tools/navigation/NavigationValidate.java`,
`game/com/rs/game/player/client/Native950ObjectDestinations.java`,
`game/com/rs/game/player/client/Native950ObjectDestinationsAcceptance.java`,
`tests/modern947/Native950ObjectDestinationsTest.java`.

**Shared files: one line.** `game/com/rs/game/player/client/Native950Interactions.java` - a single
added term in `findObject`'s id-resolution chain. Nothing else shared was touched; the line the
previous pass added in `object()` and the `Native950CachePreflight` hook are unchanged.

**Persistence: none.** No feature tag taken, no saved state added. The table is static resource data
and the rope gate reads the live inventory.

## Commands and results

```
source <project>/temp/top50/tools.sh
t5_probe navigation2 tools/navigation/NavigationPairDiscover.java NavigationPairDiscover <scan> <cand> <diag> <baseline-table> <manual-pairs>
   -> DONE mirrorRows=196 planePairRows=8 manualPairRows=2   (105 mutual mirror pairs, 12 refused; 4 plane pairs; 1 wiki pair)
t5_probe navigation2 tools/navigation/NavigationTransformScan.java NavigationTransformScan <out>
   -> DONE regions=10332 errors=1 transformBasesWithNavigationChildren=288 rows=2199
t5_probe navigation2 tools/navigation/NavigationValidate.java NavigationValidate validate <hand+legacy+gated+pair candidates> <table> <pins> <rejects>
   -> DONE kept=328 rejected=53 pinned=245        (53 = 40 duplicates of curated rows + the same 13 legacy rejects as the baseline)
   -> re-run by the verification with the 84724 candidate appended: DONE kept=329 rejected=53 pinned=246
t5_compile navigation2                                                            -> exit 0, no errors
t5_test navigation2 Native950ObjectDestinationsTest                               -> OK (7 tests)
t5_test navigation2 Native950ObjectDestinationsTest Native950ActionRouterTest Native950BindingsTest \
        Native950ObjectClippingTest Native950ObjectPacketsTest Native950ObjectsViewTest  -> OK (71 tests)
t5_run navigation2 com.rs.game.player.client.Native950ObjectDestinationsAcceptance
   -> PASS: 88 checks, 79 real-map passages driven by encrypted object clicks ...; exit 0
   -> after the verification fix: PASS: 89 checks, 80 real-map passages ...; exit 0
t5_run navigation2 com.rs.game.player.client.Native950ObjectNavigationAcceptance      -> PASS (12 checks); exit 0
t5_run navigation2 com.rs.game.player.client.Native950WorldNavigationAcceptance       -> PASS; exit 0
t5_run navigation2 com.rs.game.player.client.Native950UmCaveAcceptance                -> PASS; exit 0
t5_run navigation2 com.rs.game.player.client.Native950NavigationAcceptance            -> PASS; exit 0
t5_run navigation2 com.rs.game.player.client.Native950AgilityAcceptance               -> PASS; exit 0
t5_run navigation2 com.rs.game.player.client.Native950DungeoneeringRoutingAcceptance  -> PASS; exit 0
t5_run navigation2 com.rs.game.player.client.Native950MiningAcceptance                -> PASS; exit 0
t5_run navigation2 com.rs.game.player.client.Native950FarmingRoutingAcceptance        -> PASS; exit 0
t5_run navigation2 com.rs.game.player.client.Native950CanoesAcceptance                -> PASS; exit 0
t5_run navigation2 com.rs.game.player.client.Native950FairyRingsAcceptance            -> PASS; exit 0
t5_run navigation2 com.rs.game.player.client.Native950MapAreasAcceptance              -> PASS; exit 0
t5_check_eol navigation2                                                              -> --- 0 rewritten file(s) found
```
Logs under `temp/top50/out/navigation2-work/`.

## Proof: what the acceptance now drives

`Native950ObjectDestinationsAcceptance` keeps all 57 baseline passages and adds 22, every one an
ISAAC-ciphered object click through `Native950Interactions` from the shared production `Fixture`, with
real `RouteFinder` walks and engine ticks:

| | passage | what it proves |
|---|---|---|
| 58-61 | Ardougne manhole `881 @2632,3294` Open -> `882` Climb down -> 2631,9694 -> Close, and `32015 @2632,9694` back up | a *second placement* of an id the table already answers elsewhere; placement keying works |
| 62-64 | Draynor trapdoor `6434 @3118,3244` Open -> `6435` Climb-down -> 3117,9643, `26518` back up; Close is asserted **not** claimed | an opened variant with no Close option in the cache |
| 65-66 | `9472 @3008,3150` Climb-down -> 3009,9550 and `32015 @3008,9550` back | a plain mirror pair |
| 67-68 | `2810 Cave entrance @2527,3011` Enter -> 2522,9411 and `2822 Cave exit` Leave -> 2529,3012 | Enter/Exit with no plane change at either end |
| 69-72 | `24672/24673` "Walk up"/"Walk down" planes 0<->1, `1730/1731` planes 1<->2; `kind()` is asserted `NONE` for "Walk up" first | the name-driven rule genuinely cannot answer these |
| 73-74 | Varrock Museum `24428 @3255,3451` -> 1758,4958 and `24427 @1758,4959` -> 3258,3453 | the wiki-sourced pair |
| 75-77 | Mining Guild `2113 @3020,3339` travelled at 60 Mining and `6226` back; Ascension `84702` entered at 81 Slayer, and (added by the verification) `84724` exited again to 2500,2887. Two *refusals* are checked beside them (59 Mining, 80 Slayer) and counted as checks, not passages | the gate is evaluated before anything moves, the row is claimed either way, and the gated entrance is not a one-way trip |
| 78-79 | Lumbridge Swamp dark hole: the base `91021` is asserted option-less and **not** answerable by an id-keyed row; the click is sent with the transform child id `5947`; refused without a rope (a check); travels to 3169,9573 with one held; the rope is asserted **not consumed**; `78630 Climbing rope` back to 3164,3169 | transform routing plus the item gate |

Guards re-proved unchanged: unclaimed Enter refused with a message, wrong-plane click refused,
staircase removed mid-walk, trapdoor replaced mid-walk, and the direct-call reach/lock/plane/option
refusals.

**Fails before the fix (run, not asserted).** The baseline's 154 rows were re-expressed in the new
17-column shape (empty `requirement`, `table.sha256` recomputed) and installed in place of the
shipped table; the acceptance then runs every one of the 57 pre-existing passages and stops at the
first new one:
`IllegalStateException: Ardougne manhole Open (second placement of id 881): Open not claimed`
(`temp/top50/out/navigation2-work/fails-before.log`). The shipped table was restored immediately and
the full run re-verified.

JUnit: `Native950ObjectDestinationsTest` grew from 5 to 7 tests - the malformed-shape list now covers
the requirement column (`skill:mining` with two parts, `quest:...`, `controller:...`, an unknown
skill, level 0 and 121, item id 0, item count 0, a requirement on an open/close row), a positive
parse/round-trip test for `skill:` + `item:` terms, and a shipped-table invariant that every gate that
ships is one of the two evaluable kinds and sits on a movement row.

## What remains refused, and why (superseding the previous report's list)

- **996 Enter/Exit placements** outside the door/portal/instance slices: no mirrored partner is
  mutually nearest, no wiki coordinate found. 11,839 door-like and 851 portal placements are not this
  table's business at all, and 964 are instance copies.
- **374 ground-level Climb-down placements** and **88 trapdoor/manhole placements**: same reason,
  plus 39 closed lids with no resolvable opened variant.
- **13 `Walk-up`/`Walk-down` placements**: the side-by-side multi-level mine at 2660-2830/4400-4620
  (not live RS3 content, no wiki coordinates) and a Varrock cutscene copy.
- **Quest and controller gates**: `31002`/`31012` (Peril of Ice Mountain), `42219`, `50552`,
  `111940`, `103520`. Excluded by this round's instruction; the requirement column deliberately
  refuses a `quest:` term rather than pretending to evaluate it.
- **Two-ended Agility shortcuts** (`82605`, `47237`, `9294`, `75463`): the table has no "which side
  am I on" dimension, and none of them has a 950 map placement carrying a navigation option anyway.
- **`52860`**: the legacy Mining-75 gate contradicts the RS3 wiki's Dungeoneering gate for resource
  dungeons; left with the Dungeoneering owner.
- **287 of the 288 transform bases** (914 of the 915 placements - only one of base `91021`'s three
  placements is the wiki-confirmed Lumbridge Swamp one): their varbit is owned by quest, minigame or
  instance content that this stream does not write.
- **The 13 destinations the 950 map contradicts** (unchanged from the baseline, listed in
  `reports/probes/navigation-validate-rejects.txt`).
- **Animations**: still only the pinned ladder emote 828; staircases move silently. Unchanged.

## Local approximations, stated

- The rope gate is *held, not consumed*, and varbit 4291 is never written (see section 5).
- The mirror rule's evidence is geometric. It is corroborated on five independently curated legacy
  destinations and cross-checked against the curated table for contradictions, but a pair whose two
  ends really are 12 tiles apart at the mirror *and* whose arrival component holds exactly one
  ascender could in principle still be wrong. Every such row carries its rule and its measured
  distance in the `source` column, so any row can be audited or removed individually.
- **The mirror rule also knows nothing about retail area gates, and it wired some.** Found by the
  adversarial verification (`2810`/`2822`, `2804`/`2821`, `2806`/`2818` around Gu'Tanoth and
  `34396`/`3214` at West Ardougne), recorded there as the one unresolved HIGH item, and **resolved by
  the round-2 follow-up below**: the Gu'Tanoth caves are the Skavid caves and now carry the Skavid map
  (`item:2376:1`) the wiki states, `2804`/`2821` was a mis-pairing the wiki's own destination table
  refutes, and `34396`/`3214` was a false pair (a West Ardougne house ladder) that is now removed and
  cannot be re-created. See "Round 2 verification follow-up".
- The Lumbridge castle roof-ladder reach gap the previous pass documented (UNRESOLVED_LOW, row
  `36772`) is unchanged.
- Arrival is proven at the movement/plane level. "Frame level" means only that the fixture saw the
  server emit something after each passage: the acceptance's own summary prints the kinds it actually
  saw, and that set is `[SERVER_TICK_END]`. No arrival-specific frame is asserted, the map-rebuild
  packet for a plane change is still not captured by the fixture's tick loop, and client rendering of
  a new plane remains a manual check. (Wording tightened by the adversarial verification.)
- Opened trapdoors still revert after 60 s, exactly as `handleDoor` does.

## Out of this stream

The user's message for this round also reports NPC spawns missing across the world and a shopkeeper
facing bug (the character keeps facing the shopkeeper while walking away after a trade). Neither is
object navigation: the first belongs to the spawns stream (#14/#15) and the second to the shop and
dialogue owners, which reset `setNextFaceEntity`. This stream's only facing call is
`player.faceObject(object)` when a trapdoor is opened, which sets a direction rather than an entity
lock and is released as soon as the player moves.


## Verification (adversarial)

Second agent, same worktree, branch `r2/navigation2`, baseline `bf168e8`. The working tree was clean
and all seven implement commits were present before this section was written. Every number below was
re-derived independently: a throwaway probe (`VerifyNav`, deliberately kept out of the worktree)
re-validated every shipped row against the cache and the map without using `NavigationValidate`; the
four cited wiki pages were re-fetched from `runescape.wiki` rather than read from the stream's own
wiki cache; and every acceptance and JUnit program was re-run here.

### Spot-checks

| # | claim | verdict | evidence |
|---|---|---|---|
| 1 | table has 328 rows, all 17 columns | CONFIRMED | `awk` over the shipped TSV: `rows=328`, `cols 17: 328` |
| 2 | kinds are 135 UP / 127 DOWN / 40 ENTER / 14 EXIT / 7 OPEN / 5 CLOSE | CONFIRMED | column 9 histogram, exact match |
| 3 | all 154 baseline rows survive byte-for-byte in columns 1-15 + `source` | CONFIRMED | new table with column 16 removed, sorted, `comm` against the `bf168e8` table: 0 lines missing |
| 4 | 7 rows carry a gate (5 skill, 2 item) | CONFIRMED | 4x `skill:mining:60` (2113), 1x `skill:slayer:81` (84702), 2x `item:954:1` (5947, 91020) |
| 5 | 245 object pins + 1 item pin, 244 distinct table ids | CONFIRMED | pin-file counts; the 245th pin is the transform base 91021, which no row's `id` column names |
| 6 | `table.sha256` matches the shipped table | CONFIRMED | `tr -d '\r' < table` hashes to `fe7c2e66...f002a08`, the pinned value, and `tableBytes()` strips CR the same way |
| 7 | every pinned object definition hashes to its pin | CONFIRMED | `VerifyNav` re-hashed index 16 for all 245 ids: 0 mismatches, 0 unused pins, 0 unpinned ids |
| 8 | every row's `name` matches the cache definition | CONFIRMED | `VerifyNav`, 328/328 |
| 9 | every row's `option` exists on that definition | CONFIRMED | `VerifyNav`, 328/328 |
| 10 | every row sits on a real map placement with the row's type and rotation, and none is a spawned object | CONFIRMED | `VerifyNav` read the region slots directly, 328/328 |
| 11 | every movement destination is a free floor tile | CONFIRMED | `VerifyNav` via `World.isFloorFree`, 316 movement rows |
| 12 | no destination is a sealed pocket | CONFIRMED | `VerifyNav` free-cardinal-neighbour check, 316/316 |
| 13 | UP rows go up and DOWN rows go down | CONFIRMED | `VerifyNav` re-applied the plane / y-3000 / y+3000 rule |
| 14 | OPEN/CLOSE `replace` ids are same-named same-footprint variants, OPEN's variant carries a Climb option, CLOSE restores the map original | CONFIRMED | `VerifyNav`, all 12 open/close rows |
| 15 | the two transform rows really are transforms of the map original | CONFIRMED | `VerifyNav`: the map holds 91021, the rows name 5947 and 91020, both members of `91021.transforms` |
| 16 | approach tiles are free and inside the runtime's own bound | CONFIRMED | 12 approach rows; the largest offsets are dx=3/dy=4 and dx=1/dy=6, both under the parser's 8 |
| 17 | "Trapdoor contains door" was a real scan defect, not a presentation of one | CONFIRMED | that fix is what produces the 881@2632,3294, 6434/6435 and 9472 rows; without it no trapdoor can pair at all |
| 18 | `6435` carries no `Close` in this cache, which is why the Open/Close JUnit invariant was relaxed | CONFIRMED | the cache options for 6435 are `Climb-down` and four empties - the reason is real, not a convenience |
| 19 | `91021` is unnamed, option-less, 3x3 and varbit-selected, and transforms to 5947/91020 | CONFIRMED | cache: `name='null' size=3x3 opts=[empty] transforms=[5947, 91020] configFileId=4291` |
| 20 | `5947` and `91020` are both "Dark hole under tree" with the base's 3x3 footprint | CONFIRMED | cache definitions |
| 21 | `78630` is "Climbing rope" with a `Climb` option | CONFIRMED | cache definition |
| 22 | item `954` is a Rope | CONFIRMED | `ItemDefinitions.getItemDefinitions(954).getName()` returns `Rope` |
| 23 | RS3 wiki Lumbridge Swamp Caves gives the map square 3163,3166 and requires a rope | CONFIRMED | re-fetched wikitext: the `{{Map|mtype=square|x=3163|y=3166}}` template is verbatim, and "a rope is required to descend into the dark hole under the tree" |
| 24 | RS3 wiki Varrock Museum gives `map1` 3259,3449 and `map2` `mapID=-1` 1759,4962 | CONFIRMED | re-fetched wikitext, both templates verbatim |
| 25 | RS3 wiki Mining Guild gives level 60 Mining and the map square 3020,3339 | CONFIRMED | re-fetched wikitext: "requires level 60 Mining to enter"; the map template also carries `caption=Entrance to the Mining Guild` |
| 26 | RS3 wiki Monastery of Ascension gives Slayer 81 and `mapID=28` 2500,2887 | CONFIRMED | re-fetched wikitext |
| 27 | legacy `ObjectHandler` gates the Mining Guild ladder on Mining 60 | CONFIRMED | line 4283, `getLevelForXp(Skills.MINING) < 60` |
| 28 | the requirement column reads skills "exactly as the legacy handler for the same site read it" | **REFUTED** | line 2577 gates 84702 on `getSkills().getLevel(Skills.SLAYER)`, the BOOSTED level, while the new column always reads the base level. Fixed as wording in the class javadoc and in section 4; the stricter read is kept deliberately and the divergence is now stated |
| 29 | the mirror rule independently reproduces five curated 910 destinations | CONFIRMED | the five `6226` duplicate rejects carry exactly the destinations the curated rows hold: 3019,3337 / 3017,3339 / 3021,3339 / 3019,3341 / 3018,3450 |
| 30 | the validator still rejects exactly the baseline's 13 legacy rows | CONFIRMED | in the diff of `navigation-validate-rejects.txt` the first 13 REJECT lines are unchanged context; all 40 new lines are `duplicate key` |
| 31 | `DONE kept=328 rejected=53 pinned=245` | CONFIRMED, and reproducible | re-running `NavigationValidate` on the committed candidate set regenerates the shipped TSV and properties file **byte-for-byte** |
| 32 | the transform scan found 288 bases / 2199 rows / 284 varbit / 4 varp / 915 placements | CONFIRMED | all five recomputed from the committed `navigation-transform-states-950.tsv.gz` |
| 33 | the map scan holds 14,681 Enter/Exit placements of 1,063 definitions | CONFIRMED | recomputed from `navigation-map-scan-950.tsv.gz`, exact |
| 34 | the slice split is 11,839 door-like / 851 portal / 964 instance / 1,027 remainder | CONFIRMED with minor variance | an independent re-derivation of the same rules gives 11,871 / 851 / 946 / 1,013. The 1.4% difference lies in the door test's wording and moves the report's own "still remaining" figure the conservative way, so nothing is overstated |
| 35 | ground-level Climb-down family = 429 placements, 55 answered | CONFIRMED | exact, recomputed |
| 36 | Walk-up/Walk-down family = 26 non-instance placements, 13 answered | CONFIRMED | exact, recomputed |
| 37 | trapdoor/manhole family = 101 non-instance placements, 13 answered | CONFIRMED | exact, recomputed |
| 38 | the acceptance drives real ISAAC-ciphered object clicks, not helper calls | CONFIRMED | `Fixture.object()` writes `(opcode + clientCipher)` plus the object's y, id and x onto the embedded channel; the transform passage is sent with the CHILD id 5947 and resolved server-side |
| 39 | `Native950ObjectDestinationsAcceptance` PASS, 88 checks / 79 passages | CONFIRMED | re-run here, exit 0, identical counts |
| 40 | the "fails before the fix" demonstration was actually run | CONFIRMED | `temp/top50/out/navigation2-work/fails-before.log` holds 58 PASS lines and then `IllegalStateException: Ardougne manhole Open (second placement of id 881): Open not claimed` |
| 41 | eleven neighbouring acceptance programs pass | CONFIRMED | all re-run here, all exit 0 |
| 42 | JUnit: 7 tests in `Native950ObjectDestinationsTest`, 71 combined | CONFIRMED | re-run here, `OK (71 tests)` |
| 43 | the shared-file change is exactly one added line | CONFIRMED | `git diff bf168e8..HEAD -- Native950Interactions.java` is a single insertion, one extra term in `findObject`'s id-resolution chain |
| 44 | `matches()` widens nothing unvalidated | CONFIRMED | it demands a different id, membership of the base's own `transforms`, and a table row at that exact placement; only 91021's Lumbridge Swamp placement qualifies |
| 45 | the gate runs after the reach check and before anything moves | CONFIRMED | the order in `use()`, and the acceptance's `refused()` asserts the player is still on the same tile after a real click |
| 46 | the rope is held, never consumed | CONFIRMED | `containsItem` only; the acceptance asserts the rope is still in the backpack after the passage |
| 47 | no persistence was taken | CONFIRMED | the diff touches no save, feature-tag or player-state file |
| 48 | "Nothing below wires a quest, a quest gate or a controller-owned passage" | **REFUTED** | see fix 2 below |
| 49 | the acceptance's `Brimhaven cave entrance` label | **REFUTED** | 2527,3011 is Gu'Tanoth: the arrival at 2522,9411 carries `Cave nightshade (114922)` and the surface carries the Watchtower rope-bridge supports and rockslides. Brimhaven is 200 tiles away. Label corrected |
| 50 | "arrival is proven at the movement/plane and frame level" | **REFUTED as an overstatement** | the acceptance's own summary prints `frames seen after passages: [SERVER_TICK_END]`; no arrival-specific frame is asserted. Wording tightened |
| 51 | the newly wired passages all have a way back | **REFUTED** | see fix 1 below |
| 52 | apart from that one, every new row round-trips | CONFIRMED | of the 26 one-way descenders in the shipped table, all 26 are pre-existing legacy rows; every mirror, plane, wiki and transform pair added this round has a validated return |

### Fixes made here

1. **The Ascension dungeon had no exit (data + acceptance).** `84702 Enter @2498,2886,0 -> 1095,579,1`
   was wired with its Slayer 81 gate, but the return was not. The 950 map places
   `84724 Ascension dungeon [Exit] @1095,578,1` and the legacy handler (`ObjectHandler.java:2583`)
   sends it to `2500,2887,0`, the tile beside the entrance; the RS3 wiki agrees ("The dungeon is on
   one level, with the entrance and exit at the most southwestern point"). `84724` is the only
   navigation object in region 4361 and `1095,579` - the tile the Enter lands on - is its only free
   tile with a zero-length route to it, so a native player who entered was stranded until a teleport.
   Added as one validated row through the same `NavigationValidate` run (`kept=329 rejected=53
   pinned=246`; the 53 rejects are unchanged) and driven end to end by a new encrypted click.
   **Fails before the fix, run and not merely asserted:** with the pre-fix table and pins restored the
   acceptance stops at `Monastery of Ascension Exit back beside the entrance (ungated, legacy row):
   not claimed` (`temp/top50/out/navigation2-work/fails-before-ascension.log`).
2. **Wrongly claimed quest-free (report + acceptance LIMIT).** The report's opening sentence said
   "Nothing below wires a quest, a quest gate or a controller-owned passage". No row carries a
   `quest:` requirement - that part is true and the validator enforces it - but the geometric mirror
   rule has no notion of a quest gate, and it wired three Gu'Tanoth cave pairs (`2810/2822`,
   `2804/2821`, `2806/2818`) whose retail entry needs partial Watchtower completion, plus a pair
   arriving inside the Underground Pass, all with no gate at all. Corrected in the opening paragraph,
   listed with its cache and wiki evidence under "Local approximations, stated", and stated in the
   acceptance's own LIMIT line so the PASS output no longer implies otherwise.
3. **The legacy-parity claim for the gate's level read** (javadoc + section 4), as spot-check 28.
4. **The `Brimhaven` mislabel** (acceptance), corrected to Gu'Tanoth with the ungated caveat in the
   label itself, so the PASS line describes what actually passed.
5. **The "frame level" overstatement** (report), as spot-check 50.

### Unresolved

- **HIGH: the three Gu'Tanoth cave pairs and the Underground Pass pair are wired with no gate.**
  Gating them properly needs a `quest:` requirement kind evaluated against the quest stream's state,
  which this round's instruction excludes; deleting them instead is a judgement call for the goal
  owner, so they are documented rather than removed. Nothing else in the table is known to be
  quest-gated, but the mirror rule cannot rule it out either: only a per-location wiki pass over the
  156 mirror rows could, and that was out of proportion to this verification.
  **RESOLVED** by "Round 2 verification follow-up" below: gated, corrected, removed, and the
  per-location pass done over every mirror row against the wiki's own `Category:Quest locations`.
- LOW: the validator's footprint-aware approach rule can in principle accept an approach further from
  the row's origin corner than the runtime parser's 8-tile sanity bound, for an object more than 7
  tiles wide. No shipped row is near that (the largest offset is 6), so it is a latent inconsistency
  rather than a live defect.
- LOW: the runtime parser's approach bound was widened from 2 to 8, so a hand-corrupted table row now
  passes a weaker load-time check than before. The `table.sha256` pin is what actually guards the
  shipped file, and it verifies.
- LOW, carried over unchanged: the `36772` Lumbridge roof-ladder reach gap, the 13 destinations the
  950 map contradicts, and the absence of a captured map-rebuild packet for a plane change.

## Round 2 verification follow-up (implement agent, same worktree, same branch)

This section answers the one **unresolved HIGH** item the adversarial verification left: three
Gu'Tanoth cave pairs and an "Underground Pass" pair wired with no gate, plus its own caveat that the
mirror rule "cannot rule out" other quest-gated rows. All of it is resolved below - by evidence, not
by deletion where deletion would have thrown away a real passage. Everything is data and tooling in
this stream plus one engine file; no shared file was touched by this pass.

### 1. The three "Gu'Tanoth ogre caves" are the Skavid caves, and their gate is an item

The verification identified the area correctly and the dungeon wrongly. The arrivals
(`2521,9411`, `2504,9442`, `2532,9470`) all sit inside the **Skavid caves**, not the Ogre Enclave:
`Map:Skavid caves` centres on `2528,9442` and pins the mad skavid at `2523,9411`, the scared skavid at
`2499,9433` and cave nightshade at `2532,9468` and `2526,9414`; `Map:Ogre Enclave` is a different band
entirely (`2565-2620, 9409-9468`) and no row in this table reaches it.

That matters, because the two dungeons have different gates. The Ogre Enclave needs Watchtower
progress, which nothing here can express - but **`Cave entrance (Skavid caves)`** states the rule for
the caves this table actually wires: *"They provide access to the Skavid caves, however a Skavid map
is required to enter, otherwise the player will become confused and end up lost outside one of the
other caves."* A held item is exactly what the requirement column already evaluates.

The same page carries the retail destination table, entrance by entrance, which replaces the
geometric guess with a citation and closes four more caves at the same time:

| entrance | wiki destination | exit object there | shipped row |
|---|---|---|---|
| `2805 @2560,3022` | `2497,9418` | `2817` | Enter -> `2498,9418`, `item:2376:1` (new) |
| `2806 @2522,3068` | `2532,9470` | `2818` | Enter -> `2532,9469`, `item:2376:1` (was ungated) |
| `2807 @2539,3052` | `2518,9456` | `2819` | Enter -> `2518,9455`, `item:2376:1` (new) |
| `2808 @2552,3052` | `2497,9451` | `2820` | Enter -> `2498,9451`, `item:2376:1` (new) |
| `2809 @2553,3033` | `2504,9442` | `2821` | Enter -> `2504,9441`, `item:2376:1` (new) |
| `2810 @2527,3011` | `2521,9411` | `2822` | Enter -> `2522,9411`, `item:2376:1` (was ungated) |

The wiki's own ids (`Cave exit (Skavid caves)`: `2817 @2497,9418 ... 2822 @2521,9411`) match the 950
map placement for placement. Two of the six pairs are the ones the mirror rule had already found, and
their destinations agree with the wiki to within the arrival-tile offset - which is the strongest
independent check this stream has produced on the mirror rule itself.

**`2804 Cave entrance @2504,3037` is refuted by the same table.** The 950 map places seven cave
entrances around Gu'Tanoth; the wiki documents six ("There are six of them in total") and assigns
`2504,9442` - the arrival the mirror rule had given `2804` - to entrance **`2809 @2553,3033`**. So the
`2804`/`2821` pair was a mis-pairing: `2821`'s Leave row now returns to `2552,3033` beside `2809`, and
`2804` has no destination evidence at all and is **not wired**.

Stated approximations for these twelve rows:
- The six **Leave** rows are the inverse of the wiki's entrance table. The page says only that an exit
  puts you "outside one of the cave entrances"; the inverse is the self-consistent reading and the 950
  map's own mirror geometry independently agrees for two of the six. The other four could in retail
  come out at a different cave mouth in the same cluster.
- Retail **shuffles** a mapless player to the next cave entrance clockwise instead of refusing. The
  table has no "requirement unmet -> move somewhere else" concept, so the passage refuses with
  "You need a skavid map to use this passage." That is stricter than retail, never looser.
- The caves are a **dark area** where insects damage a player without a light source. That is damage,
  not an entry gate, and is not this stream's.
- The Skavid map is a Watchtower item, so on this server (no Watchtower) the caves are shut - which is
  what retail does to a player who has not got the map.

### 2. `34396 @2506,3313,1` / `3214 @2497,9714` was a false pair, and its whole class is now impossible

`34396 Ladder @2506,3313,1 Climb-down` is not a cave mouth. The 950 map places **`34394 Ladder
"Climb-up"` at the same tile on plane 0**, and five identical West Ardougne houses stand in a row
(`2506,3308`, `2506,3313`, `2506,3318`, `2507,3315`, `2507,3319`), each with the plane-0/plane-1 ladder
pair and a set of drawers upstairs. `Native950ObjectNavigation`'s same-tile rule already answers that
click correctly - and because the table is consulted **before** the same-tile rule, the row did not
merely add a wrong destination, it **replaced working behaviour with a teleport into the Underground
Pass**. That is the one live regression this round introduced, and it is now gone.

Two independent guards were added so the class cannot come back:

- **`NavigationPairDiscover`** refuses a pair outright when either end has a same-tile climb partner
  one plane away in the direction it travels (`buildingLadder`). It fired on **19 pairs**, every one
  of them a building's own ladder or staircase: `69271`, `69550`, `34396`, `34398`, `34872`, `34287`,
  `1746`, `66797`, `67360`, `24359`, `108803`, `63592`, `82485`, `12906`, `18001`, `18106`, `4778`,
  `5262`, `1750`. Each refusal names the partner object and option in
  `reports/probes/navigation-pair-discovery-diagnostics.txt`.
- **`NavigationValidate`** rejects such a row even if it is hand-written, but only when the row also
  crosses the underground mirror band (`|destY - y| > 3000`): a building ladder cannot legitimately
  lead into the y+6400 band. Landmark staircases that move a few tiles AND a plane - Lumbridge Castle,
  the Ectofuntus basement - are untouched.

**Fails before the fix, actually run.** The two pre-fix rows were fed back through the validator with
three shipped rows as controls
(`temp/top50/out/navigation2-work/r2-fails-before-candidates.tsv` -> `...-rejects.txt`):

```
DONE kept=3 rejected=2 pinned=3
REJECT the map places Ladder 34394 "Climb-up" at the same tile on plane 0, so this placement is a
       building's own ladder that the same-tile rule already answers :: 34396 Ladder 2506 3313 1 ...
REJECT the map places Ladder 12907 "Climb-up" at the same tile on plane 0, ...  :: 12906 Ladder 3491 3244 1 ...
kept: 36774 @3204,3207,1 (same-tile partner, no mirror band)   36772 @3207,3223,3   6226 @3020,9739,0
```

### 3. A `quest:` requirement term that reads state instead of inventing it

The previous pass refused a `quest:` term "rather than pretending to evaluate it". It no longer has to
pretend: **`Native950QuestRegistry.status(player, key)`** already answers 0/1/2 for *every* catalogue
key - this port's own state where a quest is implemented, the 910 `QuestManager` where only a legacy
quest exists, and not-started otherwise. So the column gained

```
quest:<catalogue key>:<1 started | 2 complete>
```

evaluated through that registry and nothing else. This **does not implement, start or advance any
quest** and takes no save tag; it only stops the table handing out an area retail locks. Where the
quest owner has not implemented the quest the status is 0 and the passage is simply shut - which is
what retail does to a player who has not started it - and the passage opens by itself the day the
quest is registered. Keys are taken from the cache by name (`tools/navigation/NavigationQuestKeys.java`
over quest enum 2252), verified by `NavigationValidate` against `Native950QuestCatalog`, and SHA-256
pinned as `quest.<key>` (index 2, archive 35) exactly like an object or an item.

Four rows carry one:

| row | gate | evidence |
|---|---|---|
| `6841 Stairs @2485,3042,0` Climb-down (Jiggig Dungeon) | `quest:25:1` Zogre Flesh Eaters started | wiki *Jiggig*: "The dungeon inside can only be entered during and after the Zogre Flesh Eaters quest"; the page's map square (`x=2471,y=3047`, 50x28) contains the placement |
| `53693 Hatchway @3013,3517,0` Enter (Black Knight Workshop) | `quest:173:1` A Void Dance started | wiki *Black Knight Workshop*: "can only be entered during the quest A Void Dance via the hatchway to the south of the fortress"; map `x=3014,y=3518,r=5` |
| `15116 Ladder @2509,3846,0` Climb-down (Miscellania dungeon) | `quest:91:1` Royal Trouble started | wiki *Miscellania and Etceteria dungeon*: "It can be accessed during and after the Royal Trouble quest"; map pin `x:2509,y:3846` is this exact placement |
| `31002 Ladder @2996,9846,0` Climb-up (power station) | `quest:136:2` Perils of Ice Mountain complete | legacy `ObjectHandler.java:4269` gates this id on `completedQuest(PERIL_OF_ICE_MONTAINS)` and sends it to `2998,3452,0`; wiki *Perils of Ice Mountain* reward: "Permission to use the power station ladder" |

Only the way IN carries the gate; the way out of each dungeon is deliberately ungated, and the
acceptance asserts that for the Jiggig pair. `31002` is the one legacy site the harvest had rejected
for being quest-gated that could be recovered: catalogue key 136 is the same quest the 910
`QuestManager` tracks, so **both branches of a quest gate are driven for real** in the acceptance -
refused before the quest, travelled after `completeQuest2(PERIL_OF_ICE_MONTAINS)`. Its surface partner
`31012` has no placement in the 950 map, so only the way out of the mine is wired; that is stated in
the row's own `source`.

The other quest-gated legacy sites (`42219`, `50552`, `111940`, `103520`, `31012`) stay refused: their
legacy blocks gate on controllers or on state this table cannot read, and `31012` is not placed.

### 4. The per-location pass the verification said it had not done

Every geometric-mirror row in the shipped table was screened against the RS3 wiki's own
`Category:Quest locations`: 137 pages
(`api.php?action=query&list=categorymembers&cmtitle=Category:Quest locations&cmlimit=500`), their
wikitext fetched in batches of 40, 94 of which carry a `{{Map}}` coordinate. A row is flagged when
either end is within 40 tiles of one of those coordinates. Result: **127 mirror rows screened, 60
flagged across 20 locations**, every one adjudicated against the sentence the page actually states.
The full screen and the adjudication are committed as
`reports/probes/navigation-quest-location-screen.tsv`. Summary:

- **Gated, now wired with their gate**: Jiggig, Black Knight Workshop, Miscellania and Etceteria
  dungeon (section 3), and the Skavid caves by item (section 1).
- **Explicitly not gated**: Temple of Ikov ("Players do not need to have started the Temple of Ikov
  quest to enter it"), Troll Stronghold (only the *secret* entrance needs the quest, and that is a
  different object), Phoenix Gang Hideout, Eadgar's cave, The Skullery, Gnome Maze, Black Arm Gang
  Hideout (the locked room is a door inside, not the ladder).
- **Gate is upstream, not on the passage**: Harmony Island and Mos Le'Harmless - the boat that reaches
  the island is gated, the cave mouth on it is not. Gu'Tanoth's own city gates are NPC-guarded and
  belong to the NPC owner, exactly as before.
- **Far-away coincidences** (26-36 tiles, different object): Handelmort Mansion, Mourner tunnels,
  Movario's base, Sanguinesti region, Silvarea quarry.
- **Two documented residuals, deliberately not gated**: *Clock Tower Dungeon* ("Players must start the
  quest before they can access zones 1 and 2") - the page gives no per-entrance coordinate and the
  zone polygons are not per-placement, so the table cannot tell which of the four wired surface
  ladders is in which zone, and gating all four would close passages retail leaves open; and
  *Elemental Workshop* ("The workshop can be first accessed during the Elemental Workshop I quest"),
  which states when the place is first found rather than a rule the staircase enforces. Both are
  named as residuals rather than guessed at.

The screen's scope is stated honestly: it covers quest-*locations* the wiki categorises as such. It
would not catch a passage gated by something the wiki records only on an object page, and it is a
40-tile proximity test, not a proof.

### 5. What changed, and what it cost

| | before this pass | after |
|---|---|---|
| table rows | 329 | 306 |
| geometric-mirror rows | 163 | 127 |
| rows with a gate | 7 | 17 |
| object / item / quest pins | 246 / 1 / 0 | 220 / 1 / 4 |
| acceptance | 89 checks, 80 passages | 105 checks, 91 passages |
| validator rejects | 53 (unchanged reasons) | 53 (unchanged reasons) |

The 31 removed rows are listed in full in the diagnostics; they are 19 building-ladder false pairs
(both halves, where both halves were shipped) plus the `2804`/`2821` mis-pairing. No row that any
acceptance drives was removed, and the four other navigation acceptances are unchanged and green.

### 6. Commands (round-2 follow-up)

```
t5_probe navigation2 tools/navigation/NavigationQuestKeys.java NavigationQuestKeys zogre "void dance" "royal trouble" peril watchtower
   -> key=23 Clock Tower | key=25 Zogre Flesh Eaters | key=91 Royal Trouble | key=114 Underground Pass
      key=116 Watchtower | key=136 Perils of Ice Mountain | key=173 A Void Dance   (each with its definition id and SHA-256)
t5_probe navigation2 tools/navigation/NavigationPairDiscover.java NavigationPairDiscover <scan> <cand> <diag> <baseline-table> <manual-pairs>
   -> DONE mirrorRows=154 planePairRows=8 manualPairRows=20
      (105 mutual mirror pairs, 33 refused - 19 of them the new building-ladder rule, 6 claimed by a cited wiki pair)
cat navigation-hand-candidates.tsv navigation-legacy-candidates.tsv navigation-gated-candidates.tsv <pair-candidates> > all-candidates.tsv
t5_probe navigation2 tools/navigation/NavigationValidate.java NavigationValidate validate <all-candidates> <table> <pins> <rejects>
   -> DONE kept=306 rejected=53 pinned=225        (the 53 reject reasons are identical to the previous run)
t5_probe ... NavigationValidate validate r2-fails-before-candidates.tsv ...   -> DONE kept=3 rejected=2 (the two pre-fix rows)
t5_run navigation2 com.rs.game.player.client.Native950ObjectDestinationsAcceptance
   -> PASS: 105 checks, 91 real-map passages driven by encrypted object clicks; exit 0
   -> against the PRE-FIX table+pins: exit 1, "Skavid cave entrance refused without the Skavid map: the row was not even claimed"
      (temp/top50/out/navigation2-work/r2-fails-before-acceptance.log)
t5_run navigation2 com.rs.game.player.client.Native950ObjectNavigationAcceptance      -> PASS (13 checks); exit 0
t5_run navigation2 com.rs.game.player.client.Native950WorldNavigationAcceptance       -> PASS; exit 0
t5_run navigation2 com.rs.game.player.client.Native950UmCaveAcceptance                -> PASS; exit 0
t5_run navigation2 com.rs.game.player.client.Native950NavigationAcceptance            -> PASS; exit 0
t5_run navigation2 com.rs.game.player.client.Native950AgilityAcceptance               -> PASS; exit 0
t5_run navigation2 com.rs.game.player.client.Native950DungeoneeringRoutingAcceptance  -> PASS; exit 0
t5_run navigation2 com.rs.game.player.client.Native950MiningAcceptance                -> PASS; exit 0
t5_run navigation2 com.rs.game.player.client.Native950FarmingRoutingAcceptance        -> PASS; exit 0
t5_run navigation2 com.rs.game.player.client.Native950CanoesAcceptance                -> PASS; exit 0
t5_run navigation2 com.rs.game.player.client.Native950FairyRingsAcceptance            -> PASS; exit 0
t5_run navigation2 com.rs.game.player.client.Native950MapAreasAcceptance              -> PASS; exit 0
t5_test navigation2 Native950ObjectDestinationsTest                                   -> OK (7 tests)
t5_compile navigation2                                                                -> exit 0
t5_check_eol navigation2                                                              -> --- 0 rewritten file(s) found
```

### 7. Files touched by the follow-up

Engine (stream-owned): `game/com/rs/game/player/client/Native950ObjectDestinations.java` (the
`quest:` term, its pin verification, javadoc),
`game/com/rs/game/player/client/Native950ObjectDestinationsAcceptance.java` (the Skavid and quest-gate
sections, a walking variant of the refusal helper, corrected PASS/LIMIT text).
Tools: `tools/navigation/NavigationValidate.java`, `tools/navigation/NavigationPairDiscover.java`,
`tools/navigation/NavigationQuestKeys.java` (new).
Data: `resources/native950/object-navigation-950.tsv`, `resources/native950/object-navigation-950.properties`,
`reports/probes/navigation-manual-pairs.tsv`, `reports/probes/navigation-gated-candidates.tsv`,
`reports/probes/navigation-legacy-candidates.tsv`, `reports/probes/navigation-pair-candidates.tsv`,
`reports/probes/navigation-pair-discovery-diagnostics.txt`, `reports/probes/navigation-validate-rejects.txt`,
`reports/probes/navigation-quest-location-screen.tsv` (new).
Tests: `tests/modern947/Native950ObjectDestinationsTest.java`.

**No shared file was touched by this pass** (the single `Native950Interactions.java` line from the
earlier round is unchanged). **No persistence**: no feature tag, no saved state; the quest gate reads
the quest owner's live registry and writes nothing.

### 8. Residual, stated

- **Clock Tower Dungeon** and **Elemental Workshop**, above: a stated requirement that this table
  cannot place on a particular entrance. Left ungated deliberately, because gating them would close
  passages retail leaves open.
- A quest gate can express only *started* or *complete*. Where retail's bar is a mid-quest step (the
  Ogre Enclave's "partial completion", which this table does not reach anyway) the term would be an
  approximation, so no row uses it that way.
- The Skavid Leave rows are the inverse of the wiki's entrance table (section 1), and retail's
  confusion-shuffle for a mapless player is refused rather than reproduced.
- `2804 Cave entrance @2504,3037` remains unwired: the 950 map places it, the wiki does not document
  it, and no destination evidence exists.
- Everything the adversarial verification listed as LOW is unchanged, except that the mirror rule now
  has one more independent corroboration (two of the six Skavid pairs) and one more falsification
  (the 19 building ladders), both of which are in the diagnostics.
