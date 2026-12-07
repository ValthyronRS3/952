# TOP50 #1 Generic object navigation - round 3 (stream navigation3, 2026-09-21)

Baseline `6761b31`, branch `r3/navigation3`, worktree `temp/top50/wt/navigation3`.
Specification: `temp/top50/prompts/navigation3.md`, the "What remains refused, and why" section of
`reports/r2-navigation2-2026-09-21.md`, and `temp/top50/AGENT-BRIEF.md`.
The round's audit is `reports/r3-navigation3-audit-2026-09-21.md`, committed before any implementation.

Quest content is out of scope this round at the user's instruction. Nothing below implements, starts
or advances a quest, and the six quest-gated passages the requirement column deliberately refuses
(`31002`, `31012`, `42219`, `50552`, `111940`, `103520`) are untouched.

## Headline

| | baseline `6761b31` | this round |
|---|---|---|
| `object-navigation-950.tsv` rows | 306 | **313** |
| kinds | 122 UP / 113 DOWN / 42 ENTER / 17 EXIT / 7 OPEN / 5 CLOSE | **122 / 114 / 45 / 20 / 7 / 5** |
| rows carrying a gate | 17 | **18** (6 skill, 8 item, 4 quest) |
| object / item / quest pins | 225 / 2 / 4 | **231 / 2 / 4** |
| validator rejects | 53 | 56 (the 3 new ones are duplicate keys, i.e. a curated row winning) |
| `Native950ObjectDestinationsAcceptance` | 105 checks, 91 passages | **122 checks, 104 passages** |
| JUnit `Native950ObjectDestinationsTest` | 7 tests | **9 tests** |

> **Corrected by the adversarial verification.** The round as first committed shipped 315 rows and 233
> pins: it also wired Brimhaven Dungeon's entrance (`5083`) and the Shilo Village gem-mine hole into
> the Gemstone cavern (`106646`), both of which retail gates on terms the requirement column cannot
> evaluate. Both rows were removed; see "Verification (adversarial)" at the end of this report.

Every one of the 306 baseline rows is still present, unchanged, and was re-derived from the committed
candidate files: the control run below regenerates the baseline table, its pin file and its reject
list **byte-for-byte** before anything new is added.

## The finding this round turns on

`tools/navigation/NavigationWorldScan.java` - the scan every earlier round derived its rows and its
"remaining work" figures from - records a placement only when the definition carries one of **34
hand-written navigation verbs**. The new census `tools/navigation/NavigationOptionCensus.java`, run
over all 10,332 regions and 13,728,025 placements, finds **848 distinct option strings** on placed
objects. Missing from that list of 34, among others:

| option | definitions | placements |
|---|---|---|
| `Push-through` | 1 | 3,396 |
| `Jump-over` | 20 | 1,786 |
| `Step-onto` | 18 | 848 |
| `Cross` | 117 | 831 |
| `Pass` | 78 | 788 |
| `Grapple` | 32 | 211 |
| `Swing-to` | 8 | 138 |
| `Traverse` | 59 | 126 |
| `Squeeze-past` | 6 | 18 |

`tools/navigation/NavigationTraversalScan.java` re-scans the map with the census's own vocabulary
(a strict superset: 59,639 placements against the old scan's 48,348) into a NEW file, so the
committed `navigation-map-scan-950.tsv.gz` that every shipped row was derived from stays exactly what
it was. Two of this round's three deliveries come straight out of that file.

## 1. Two-ended crossings (prompt item 3)

**The prompt's premise was half stale, and the stale half is worth stating plainly.** Re-checked
against the widened scan and against the other owners' tables:

| id | 950 map | verdict |
|---|---|---|
| `82605 Plank [Cross]` @3416,3546,2 and @3416,3549,2 (Slayer Tower) | placed | **already wired, by the Agility owner.** `resources/native950/agility-shortcuts-950.tsv` holds both directions at Agility 71 with entry tile -> destination tile per direction, and `Native950Interactions` consults `Native950Agility.handles` *before* this table. A row here would be dead code and a double claim. |
| `9294 Strange floor [Jump-over]` @2879,9813,0 (Yanille Agility dungeon) | placed | **already wired by the Agility owner**, both directions, Agility 80 |
| `47237` (Agility 90) | **no placement at all**, under any option verb | nothing to key a row on |
| `75463 Deep chasm [Cross]` @2872,5276,0 (God Wars Dungeon) | placed, claimed by nobody | **wired here** |

So the "which side am I on" concept already existed - in the Agility shortcut table - for two of the
four. What did not exist is the same concept in *this* table, for the one crossing Agility does not
own. It exists now.

### The capability

A crossing is **two rows on one placement and one option**, each naming the bank it starts from as
its approach tile; the player's own position picks the side
(`Native950ObjectDestinations.Table.find(object, option, player)` takes the row whose approach tile
is nearest). The same tile is what `approach(player, object, option)` walks the player to and what
`reachable()` then insists they stand on, so the three agree by construction. With no player the
lookup returns the first row, exactly as before crossings existed, so `accepts()` and every existing
call site behave identically.

Both the cacheless runtime parser and `NavigationValidate` enforce the invariants, and the validator
proves the geometric ones against the 950 map:

- exactly two sides, each naming an explicit approach tile;
- the two banks at least 3 tiles apart, so "nearest approach" can never be a coin toss;
- each side arrives at the *other* side's bank (that is what makes it one crossing, not two
  contradictory rows);
- the object stands between the two banks;
- **no ordinary walking route from one bank to the other** - the check that separates navigation from
  decoration.

A crossing is refused **whole**, so half of one never ships. The candidate column that marks a row as
a crossing side is **explicit** (a 17th candidate column, the literal word `crossing`): inferring a
crossing from two rows sharing a placement turned all **81** ordinary duplicate candidates in the
pipeline into refused crossings, which is why the flag exists. The shipped table itself needs no new
column - two rows on one placement *are* the crossing, and the runtime re-checks the invariants at
load time.

### The crossing that shipped

`75463 Deep chasm` @2872,5276,0, God Wars Dungeon.

- RS3 wiki **Deep chasm**: `{{Object map|objectname=Deep chasm|objectid=75463|mapID=15|x=2872|y=5276}}`
  - the exact 950 placement - "used to enter and exit [[Armadyl's Eyrie]]", and "To cross the deep
  chasm, the player throw an object onto the gong, requiring 70 [[Ranged]], which cannot be boosted."
- RS3 wiki **Armadyl's Eyrie** and **God Wars Dungeon**: "Requires: 70 Ranged (cannot be boosted)".
  The requirement column reads base levels (`getLevelForXp`), which is exactly "cannot be boosted".
- Legacy `ObjectHandler.java:1395-1406` crosses between 2872,5280 and 2872,5272 and gates only the
  way in. The wiki's `mapID=15` is the 950 cache's own world-map area 15, `godwars` /
  "God Wars Dungeon", whose rectangle 2816..2943 x 5184..5375 contains the placement (section 3).
- The 950 map: the chasm is 1x1 with **no free tile anywhere around its footprint on plane 0**
  (`NavigationValidate survey`), the banks are 2872,5280 and 2872,5272, and `NavigationTileMap`
  reports the route between them as `alternative=true`, i.e. no walking route. That is why the
  ordinary approach rule (a tile within two of the footprint) could not express this row at all.

Shipped as two rows: north bank -> 2872,5272 gated `skill:ranged:70`, south bank -> 2872,5280
ungated, because leaving is never gated.

**Negative controls, run not asserted** (`t5_probe ... NavigationValidate validate negative-crossings.tsv`):
the Seers'-area stile `112215 @2670,3356,0 Climb over`, whose two sides ARE joined by ordinary floor,
is refused with "the two banks are joined by ordinary walkable floor, so this object is decoration
and not a crossing"; a lone side is refused with "a crossing needs exactly two sides, found 1".
`DONE kept=0 rejected=3`.

### What the crossing concept does NOT unlock

Of the 52 legacy sites whose destination the harvest rejected as "relative or conditional", **the
overwhelming majority compute the destination from the player's own tile** - `player.getX() + 2`,
`player.transform(0, ±8, 0)`, `player.getX() == 3474 ? 3473 : 3474` - a one- or two-tile hop over a
fence, battlement, marsh or low wall. That is an obstacle hop, not a pair of banks, and forcing it
into a two-bank row would be a guess. `75463` is the only fixed two-bank crossing among them, and the
rest stay with the obstacle owners.

## 2. Five passages that were ONE-WAY, now round trips (and two that stay shut)

The widened scan's second payoff. A systematic check of the shipped table found **27 movement rows
whose destination has no validated way back**; a player who used them was stranded until a teleport.
Five are now closed, each proven in **both** directions in the same acceptance run. Two more
entrances the scan revealed are **not** wired, because retail gates them on terms this table cannot
evaluate - see "Two entrances that stay shut" below and the verification section at the end.

| new row | evidence | the shipped row it completes |
|---|---|---|
| `32069 Tunnel [Pass through]` @2646,9377,0 -> 2631,2997,0 | legacy `ObjectHandler.java:2594` gives that exact destination; the id was invisible because `Pass through` is not in the old scan's option list, so the harvest recorded "no 950 map placement carrying a navigation option" | `3379 Cave entrance [Enter]` @2629,2998,0 -> 2646,9378,0 |
| `32068 Tunnel [Pass through]` @2647,9377,0 -> 2631,2997,0 | the second tile of the SAME two-tile mouth: same name, type, rotation and option on the adjacent tile. **Stated inference, not a citation** | as above |
| `100255 Dark Tunnel [Enter]` @3353,3148,0 -> 5160,7590,0 | the shipped legacy row's own `source` column already names `Dark Tunnel@3353,3148` as its partner; it is the only navigation object at that arrival. (Verification added two citations the row did not have: legacy `ObjectHandler.java:2282` gives this exact destination, and the RS3 wiki *Dark Tunnel* infobox carries `id1=100255 x:3353,y:3148` and `id2=100254 mapID=687 x:5160,y:7591`) | `100254 Dark Tunnel [Exit]` @5160,7591,0 -> 3352,3148,0 |
| `64359 Vine [Climb-down]` @4652,5388,1 -> 4651,5387,0 | the 950 map places it beside the shipped row's own arrival tile | `64362 Vine [Climb-up]` @4652,5387,0 |
| `97054 Adamant dragon dungeon [Enter]` @2682,9478,0 -> 4511,6044,0 (explicit approach 2681,9477) | the shipped row's `source` names `Adamant dragon dungeon` as its partner; only navigation object at that arrival. (Verification note: the legacy engine also has its own `97054` handler at `ObjectHandler.java:2842` whose destination `4512,6045,0` IS a free tile in the 950 map; the shipped arrival is the map-derived tile beside the partner instead, and the row's `source` should have said so) | `97055 Stairs [Ascend]` @4511,6045,0 |

Each arrival and approach tile was computed from the 950 map by the same code the automatic passes
use, and each pair had to survive `NavigationPairDiscover`'s existing disagreement check against the
curated row (within 6 tiles) and then `NavigationValidate` in full.

### Two entrances that stay shut

The same scan revealed two more entrances, and the adversarial verification removed both after the
round first shipped them ungated. Each one is now clicked for real in the acceptance and refused:

| refused entrance | what retail charges for it |
|---|---|
| `5083 Dungeon entrance [Enter]` @2743,3153,0 (Brimhaven Dungeon) | RS3 wiki *Dungeon entrance (Brimhaven Dungeon)*, `objectid=5083 x=2743 y=3153`: it "is guarded by [[Saniboch]], who charges an entry fee of 875 coins (or none if the player has [[Karamja gloves 3]] or [[Karamja gloves 4\|4]])". A fee paid through an NPC dialogue is not a term the requirement column can evaluate, and this port has no Saniboch. The shipped `77421 Exit [Leave]` is still driven, so nothing is stranded. |
| `106646 Hole [Climb down]` @2838,9398,0 (Shilo Village gem mine -> Gemstone cavern) | RS3 wiki *Gemstone cavern*: the player "must speak to [[Kelhar]]", who allows access only with a gemstone dragons Slayer assignment or a payment in uncut dragonstones/onyxes/incomplete hydrixes, and "must also have their [[Karamja gloves 3]] (or higher), either equipped or in the backpack, to descend into the dungeon". The legacy engine gates the same hole (`ObjectHandler.java:1915-1930`, `getGemstoneKC`, the `KelharD` dialogue), so the shipped row bypassed both retail and the port's own gate. The shipped `106645 Exit [Climb up]` is still driven. |

`5083` is left entirely unclaimed; `106646` falls back to `Native950ObjectNavigation`'s same-tile
rule, which answers a ground-level `Climb down` with "That passage leads underground, and its
destination is not wired up yet." - a refusal with a message, not a movement.

**Fails before the fix, run and not merely asserted.** With the pre-round-3 table and pins restored,
the acceptance runs 101 PASS lines and stops at
`IllegalStateException: the tunnel back out (new: 'Pass through' was not in the old scan's option list): not claimed`
(`temp/top50/out/navigation3-work/r3-fails-before.log`). The shipped table was restored immediately
and the full run re-verified.

The other 22 one-way rows stay one-way (20 in the round as first committed, plus the two whose
entrance the verification removed above), and the reasons are individually recorded: eight are
same-tile ladder/staircase pairs that `Native950ObjectNavigation`'s same-tile rule already answers
(the detector does not know about that rule); four are Runecrafting altar ruins and Abyss rifts, a
family this table deliberately excludes; three belong to Dungeoneering (`52872`/`52860`, `48683`);
`103559`'s partner `103520` is one of the controller-owned refusals this round leaves alone;
`31002`'s surface partner `31012` has no placement; `2408` and `20524` have no candidate return
object at their arrival at all.

## 3. Closed lids: does the cache carry the opened variant under a different name? (prompt item 2)

**Answer: no.** `tools/navigation/NavigationLidVariants.java` widens every condition round 2 used -
the id window from +/-6 to **+/-32**, the name from "identical" to any name (and reports the
relation), the option from Climb-down to **any** enter/descend/ascend/exit verb (round 2's
down-only test is itself wrong for an underground lid, whose opened variant carries `Climb-up`) -
and lists every candidate with whether it is placed in the map.

Result over the 62 closed-lid placements carrying `Open`
(`reports/probes/navigation-lid-variants-950.tsv`):

```
DONE lidDefinitions=30 lidPlacements=62 resolvedStrict=12/25 resolvedWide=3/14 ambiguous=6/6 noCandidate=9/17
```

Every one of the three "resolved-wide" hits - the only ones the widened name rule found that the
strict rule did not - is a **false positive**:

| closed lid | the only unplaced differently-named candidate |
|---|---|
| `100 Trapdoor` (11 placements) | `101 Ladder [Climb-up]` |
| `4174 Trapdoor` (2) | `4150 Soul Altar [Exit]` |
| `36920 Trapdoor` (1) | `36945 Ladder [Climb up]` |
| `2444 Trapdoor` (1) | `2447 Tree [Climb-up]` and `2448 Tree [Climb-down]` |
| `95833 Sealed manhole` (1) | `95845 Red barrier [Enter]`, `95847 Orange barrier [Enter]` |

A Ladder, a Tree, a Soul Altar and two coloured barriers are not opened trapdoors. **Every genuine
opened variant in this cache shares its closed lid's exact name**, which is what the round-2 rule
already assumed; widening the name only adds noise. The one real ambiguity is genuine and
unresolvable from the cache: `5799`-`5802` (the four Ape Atoll dungeon lids at plane 1, one per
rotation) each see the same four candidates `5803`-`5806`, all four `Trapdoor [Climb-down|Close]`,
same footprint, same clip, indistinguishable. Nothing in the cache says which opened lid belongs to
which closed one.

**And the variant is not the binding constraint anyway.** Of the 37 closed-lid placements with no
resolved variant, only **5** have any ascender within 12 tiles of their mirrored tile, and three of
those five are three different `100 Trapdoor` placements competing for the same `104424 Ladder`, so
they cannot all be mutually nearest. Resolving every variant in the cache would close at most 5 of
the 37 placements; the other 32 have no other end to point at.

The same probe answers the prompt's `9142` case concretely. The RS3 wiki's *Trapdoor (Champions'
Arena)* page names the whole family - `10558` @3190,3355 closed, `10559` the opened variant, `9142`
@3189,9764 in the basement - so the descent is wireable. **The return is not**: `9142` is a closed
lid with `Open` and the cache carries no opened variant for it under any name, so the way back up
cannot be expressed, and a one-way trapdoor into a basement strands the player. Refused, for that
reason, rather than shipped half-built.

## 4. What is actually left, placement by placement (prompt items 1, 2 and 5)

The earlier rounds' remaining-work figures treat every placement with `x < 8192` as somewhere a
player can stand. Two measurements say otherwise, and both are now committed probes.

### 4a. The client's own world map

`tools/navigation/NavigationWorldMapAreas.java` decodes cache **index 23, archive 0** - the 950
client's world-map area list. 771 files, **all 771** decode exactly, consuming each file to the byte.
The header is the layout the engine's existing `com.rs.cache.loaders.WorldMap` and
`WorldMapDefinitions` already read - map name, area name, origin tile, an int, three bytes - and
those two stop there; **the section list after it (a count, then that many `1 + 8*2`-byte records) is
this probe's own derivation, not a documented layout.** Its elimination trail, re-run by the
verification: index 23 has five archives, and sampling 40 files of each decodes 40 exactly under this
layout in archive 0 against 2, 0, 0 and 0 in archives 1-4, so archive 0 is chosen and named in the
output; all 771 of its files then consume to the byte, and the probe refuses to emit sections from a
file it did not consume exactly, so a layout that was wrong would show as `exact=0` rather than as
silently wrong geography. 1,552 sections, each an axis-aligned rectangle of world tiles.

Three independent confirmations that this really is the world map: area file **15** is `godwars` /
"God Wars Dungeon" with the rectangle 2816..2943 x 5184..5375, and the RS3 wiki's *Deep chasm*
infobox carries `mapID=15` for a placement inside it - **the wiki's `mapID` is this cache file id**;
area file **687** is `hlm_ripper_demons` / "Ripper Demons", 5120..5183 x 7552..7615, and the wiki's
*Dark Tunnel* infobox carries `mapID=687` for its `x:5160,y:7591` placement inside that rectangle
(found by the verification, on this round's own new row); and area file 0 is `ardougne_underground`,
whose rectangle contains the Ardougne sewer rows the table already ships.

A map square no area covers is usually not a place: it is a template the engine copies into an
instance when a dungeon, a minigame or a cutscene starts. *Usually, not always - the verification
found that the Gemstone cavern, live content this round's own acceptance walks a player through, has
no world-map area either. What the decode measures is world-map coverage; "nobody can stand there"
is the inference drawn from it.*

### 4b. Regions that are copies of other regions

`tools/navigation/NavigationRegionCopies.java` hashes each region's sorted object layout (local tile,
plane, id, type, rotation). Of 10,332 regions, 8,204 hold objects, **3,755 distinct layouts** and
**4,449 copy regions**. Identical layouts do not prove which region is the template, but they do
prove a destination table would be answering the same placement many times over.

### 4c. The attribution

`tools/navigation/NavigationRemainingAttribution.java` joins those two labels and a third - the RS3
wiki page for the object id, harvested once from the wiki's Bucket API
(`bucket('infobox_scenery').select('page_name','object_id')`, 25,296 id/page pairs, committed as
`reports/probes/navigation-wiki-scenery-ids.tsv`) - onto **every** placement of the three families
the roadmap counts that the table does not answer. Output:
`reports/probes/navigation-remaining-attribution-950.tsv`, one line per placement.

| family | placements | answered | unanswered, **off the world map** | unanswered, on the world map |
|---|---|---|---|---|
| Enter/Exit (doors, gates, portcullises and portals removed) | 1,991 | 35 | **1,126** | 830 |
| ground-level Climb-down / Climb down / Descend | 429 | 56 | **233** | 140 |
| Trapdoor / Manhole / Hatch | 162 | 8 | **98** | 56 |

**1,457 of the remaining placements - 59% - are on map squares no world-map area covers.** For most
of them that is a good reason to refuse - they are instance and cutscene templates - but it is an
inference, not a measurement: the verification found a counterexample in this round's own work (the
Gemstone cavern at 2970,8976, live 2017 content, is off the world map), so "off-map" is a strong
prior, not proof that nobody can stand there.

Of the 1,026 that the client does draw, the top owners are named, not guessed:

| unanswered placements | world-map area | whose content it is |
|---|---|---|
| 269 | RuneScape Surface | the real overworld: the only genuine target set left |
| 112 | Clan Citadel | all 112 are `40917 Tent [Enter]` in per-clan citadel plots |
| 72 | Easter 2007 | one holiday-event region holding a 6x6x2 grid of `15810 Hole [Enter]` |
| 59 | Lair of Tarn Razorlor | a quest dungeon |
| 27 | Senntisten | `119969 Balcony stairs`, `121925 Chain`, `122056 Chains` |
| 25 | Firemakers' Caves | a minigame |
| 17 | Mage Training Arena | a minigame (`10782 Exit Teleport`) |
| 15 | Sewer | |
| 14 | Meiyerditch Tunnels / Myreque Hideout | quest content |
| 14 | Guthixian ruins | |
| 11 | Kalphite Hive | |
| 10 each | Burthorpe, North Falador, Barbarian Assault lobby | |

181 areas in all; the full list is at the end of the attribution file.

Of the 269 surface placements, **202 now carry the RS3 wiki page that documents the object id**, so
every one of them can be looked up by name rather than by coordinate guessing - for example
`10416 Crevice` x8 is *Crevice (Genie's Cave)*, `104423 Cave` x3 is *Cave (White Wolf Mountain)*,
`2543 Manhole` x2 is *Manhole (West Ardougne)*, `4712 Trapdoor` x2 is *Trapdoor (Marim)*. That is the
handover this stream can honestly make: the remaining work is 269 named sites, not 996 anonymous
placements.

**Why they are still refused.** For every one of them the destination is the missing fact, and there
is no scalable source for it. The cache stores no destination; the mirror rule is exhausted (round 2
took it to its limit and this round re-ran it unchanged); the wiki's scenery infoboxes give the
object's OWN coordinate, not where it leads; and the world-map record's origin tile is the area's
own anchor, not a link to its surface entrance. Closing them needs a per-location wiki reading, one
site at a time, and this round did seven of the highest-value ones (section 2) rather than guessing
at the rest. A guessed destination drops a player into the void; a named refusal does not.

## 5. `Walk-up`/`Walk-down` (prompt item 4): round 2's reading is REFUTED

Round 2 refused the 13 remaining placements as "a side-by-side multi-level mine that is not live RS3
content, plus a Varrock cutscene copy". The world-map decode contradicts the first half:

| placements | area the 950 client names |
|---|---|
| 7 (`4971` x2, `4972` x2, `4973` x2, `4923`) | **Haunted mine** |
| 1 (`2523 Spooky stairs` @2335,4645) | **Crypt** |
| 2 (`47643` @3115,3356, `4919` @3452,3243) | RuneScape Surface |
| 3 (`24427`/`24428` @1249-1310,6751-6758, `4919` @2428,7787) | off-map |

The 2660-2830 / 4400-4620 band is **not** "not live RS3 content": it is the Haunted Mine, a real RS3
quest dungeon that the client draws as its own map area, and `4919 @3452,3243` is its surface
entrance on the overworld. Round 2's *conclusion* survives - the `Walk` stairs still do not sit at
the +64 x offset the mine's ladder pairs use, so nothing in the map says which level a given
`Walk-down` leads to - but its *reason* was wrong and is corrected here. The Haunted Mine is quest
content and out of scope this round in any case; the three off-map placements sit on squares no
world-map area covers, which is measured, and are read as instance templates, which is inferred.

## 6. Files

New, stream-owned:
`tools/navigation/NavigationOptionCensus.java`, `tools/navigation/NavigationTraversalScan.java`,
`tools/navigation/NavigationTileMap.java`, `tools/navigation/NavigationLidVariants.java`,
`tools/navigation/NavigationRegionCopies.java`, `tools/navigation/NavigationWorldMapAreas.java`,
`tools/navigation/NavigationRemainingAttribution.java`,
`reports/probes/navigation-option-census-950.tsv`,
`reports/probes/navigation-traversal-scan-950.tsv.gz`,
`reports/probes/navigation-lid-variants-950.tsv`,
`reports/probes/navigation-region-copies-950.tsv.gz`,
`reports/probes/navigation-worldmap-areas-950.tsv`,
`reports/probes/navigation-wiki-scenery-ids.tsv`,
`reports/probes/navigation-remaining-attribution-950.tsv`,
`reports/probes/navigation-crossing-candidates.tsv`,
`reports/probes/navigation-r3-hand-candidates.tsv`,
`reports/r3-navigation3-audit-2026-09-21.md`, this report.

Modified, stream-owned:
`game/com/rs/game/player/client/Native950ObjectDestinations.java` (crossings: the side-selecting
lookup, the player-aware `row`/`approach`, the parse-time crossing invariants),
`game/com/rs/game/player/client/Native950ObjectDestinationsAcceptance.java`,
`tests/modern947/Native950ObjectDestinationsTest.java`,
`tools/navigation/NavigationValidate.java` (the crossing rules and the explicit `crossing` column),
`resources/native950/object-navigation-950.tsv` (306 -> 313),
`resources/native950/object-navigation-950.properties` (225 -> 231 object pins, new `table.sha256`),
`reports/probes/navigation-manual-pairs.tsv` (3 new cited pairs),
`reports/probes/navigation-pair-candidates.tsv`,
`reports/probes/navigation-pair-discovery-diagnostics.txt`,
`reports/probes/navigation-validate-rejects.txt`.

**Shared files: one line, and it is an argument, not a behaviour.**
`game/com/rs/game/player/client/Native950Interactions.java` line 1480 now calls
`Native950ObjectDestinations.approach(player, object, action.option())` instead of
`approach(object, action.option())`. The two-argument method still exists and delegates with a null
player, so nothing else changes. (The single `findObject` line round 2 added is unchanged.)

**Persistence: none.** No feature tag taken, no saved state added, no save file touched. The table is
static resource data; the Ranged gate reads the live skill.

## 7. Commands and results

```
source <project>/temp/top50/tools.sh
t5_probe navigation3 tools/navigation/NavigationOptionCensus.java NavigationOptionCensus <out>
   -> DONE regions=10332 placements=13728025 distinctOptions=848 errors=1
t5_probe navigation3 tools/navigation/NavigationTraversalScan.java NavigationTraversalScan <out>
   -> DONE regions=10332 placements=59639 errors=1        (the old scan: 48348)
t5_probe navigation3 tools/navigation/NavigationRegionCopies.java NavigationRegionCopies <out>
   -> DONE regions=10332 withObjects=8204 distinctLayouts=3755 copyRegions=4449 errors=1
t5_probe navigation3 tools/navigation/NavigationWorldMapAreas.java NavigationWorldMapAreas <out>
   -> index 23 archive 0: files=771 sampleExact=40 (archives 1-4: 2,0,0,0) -> chosen archive=0
   -> DONE files=771 exact=771 ragged=0 sectionsFromExactFiles=1552
t5_probe navigation3 tools/navigation/NavigationLidVariants.java NavigationLidVariants <scan> <out>
   -> DONE lidDefinitions=30 lidPlacements=62 resolvedStrict=12/25 resolvedWide=3/14 ambiguous=6/6 noCandidate=9/17
t5_probe navigation3 tools/navigation/NavigationValidate.java NavigationValidate survey 75463,2872,5276,0
   -> name=Deep chasm options=Cross type=10 rot=0 size=1x1; NO free tile around the footprint on plane 0
t5_probe navigation3 tools/navigation/NavigationTileMap.java NavigationTileMap 2864 5266 2880 5288 0 2872,5281,2872,5271
   -> route 2872,5281 -> 2872,5271: steps=1 alternative=true      (the banks are not connected)

CONTROL (reproducibility): validate the COMMITTED candidate files unchanged
   -> DONE kept=306 rejected=53 pinned=225
   -> the shipped table, its properties file and its reject list are regenerated BYTE-FOR-BYTE
NEGATIVE CONTROL: validate two bogus crossings
   -> DONE kept=0 rejected=3  ("joined by ordinary walkable floor"; "a crossing needs exactly two sides, found 1")

t5_probe navigation3 tools/navigation/NavigationPairDiscover.java NavigationPairDiscover <scan> <cand> <diag> <table> <manual-pairs>
   -> DONE mirrorRows=154 planePairRows=8 manualPairRows=30     (mirror and plane output unchanged, diffed)
t5_probe navigation3 tools/navigation/NavigationValidate.java NavigationValidate validate <all-candidates> <table> <pins> <rejects>
   -> DONE kept=313 rejected=56 pinned=231     (the 3 extra rejects are duplicate keys: a curated row winning)
      (as first committed this run printed kept=315 rejected=58 pinned=233; the verification removed
       the two entrances retail gates and re-ran it)
t5_probe navigation3 tools/navigation/NavigationRemainingAttribution.java NavigationRemainingAttribution ...
   -> enter-exit: placements=1991 answered=35 unansweredOffMap=1126 unansweredOnMap=830
      ground-climb-down: placements=429 answered=56 unansweredOffMap=233 unansweredOnMap=140
      trapdoor-manhole-hatch: placements=162 answered=8 unansweredOffMap=98 unansweredOnMap=56
      areas with unanswered placements: 181

t5_compile navigation3                                                                -> exit 0, no errors
t5_run navigation3 com.rs.game.player.client.Native950ObjectDestinationsAcceptance
   -> PASS: 122 checks, 104 real-map passages driven by encrypted object clicks; exit 0
   -> against the PRE-ROUND-3 table+pins: exit 1 after 101 PASS lines,
      "the tunnel back out (new: 'Pass through' was not in the old scan's option list): not claimed"
      (temp/top50/out/navigation3-work/r3-fails-before.log)
t5_run navigation3 com.rs.game.player.client.Native950ObjectNavigationAcceptance      -> PASS (12 checks); exit 0
t5_run navigation3 com.rs.game.player.client.Native950WorldNavigationAcceptance       -> PASS; exit 0
t5_run navigation3 com.rs.game.player.client.Native950UmCaveAcceptance                -> PASS; exit 0
t5_run navigation3 com.rs.game.player.client.Native950AgilityAcceptance               -> PASS (21 checks); exit 0
t5_run navigation3 com.rs.game.player.client.Native950NavigationAcceptance            -> PASS; exit 0
t5_run navigation3 com.rs.game.player.client.Native950DungeoneeringRoutingAcceptance  -> PASS; exit 0
t5_run navigation3 com.rs.game.player.client.Native950MiningAcceptance                -> PASS; exit 0
t5_run navigation3 com.rs.game.player.client.Native950FarmingRoutingAcceptance        -> PASS; exit 0
t5_run navigation3 com.rs.game.player.client.Native950CanoesAcceptance                -> PASS; exit 0
t5_run navigation3 com.rs.game.player.client.Native950FairyRingsAcceptance            -> PASS; exit 0
t5_run navigation3 com.rs.game.player.client.Native950MapAreasAcceptance              -> PASS; exit 0
t5_test navigation3 Native950ObjectDestinationsTest                                   -> OK (9 tests)
t5_test navigation3 Native950ObjectDestinationsTest Native950ActionRouterTest Native950BindingsTest \
        Native950ObjectClippingTest Native950ObjectPacketsTest Native950ObjectsViewTest -> OK (73 tests)
line-ending check (the shared script with BASE=6761b31 and branch r3/navigation3)      -> --- 0 rewritten file(s) found
```

Logs and intermediate files under `temp/top50/out/navigation3-work/`.

## 8. Proof: what the acceptance adds

`Native950ObjectDestinationsAcceptance` keeps every one of the 91 baseline passages and adds 13
passages and 2 refusals, each an ISAAC-ciphered object click through `Native950Interactions` from the
shared production `Fixture`, with real `RouteFinder` walks and engine ticks:

| | passage | what it proves |
|---|---|---|
| roundTrips | Feldip `3379 Enter` -> 2646,9378 then `32069 Pass through` -> 2631,2997, and `32068` from the second tile | a passage that was one-way is a round trip, and both tiles of a two-tile mouth answer |
| | `5083 Enter` clicked and refused, then `77421 Leave` -> 2745,3152 | the fee-guarded Brimhaven entrance stays shut and the way out still works |
| | `106646 Climb down` clicked and refused, then `106645 Climb up` -> 2838,9397 | the glove-gated Gemstone cavern hole stays shut and the way up still works |
| | `100255`/`100254`, `64362`/`64359`, `97054`/`97055`, each in and straight back out | three more round trips, one of them through an explicit approach tile |
| crossings | the chasm tile is asserted **not walkable**; the north bank and the south bank are asserted to answer **two different rows**; `approach(player,...)` is asserted to name the player's OWN bank | the side selection is real, and the router would not walk a player round to a bank that cannot be reached on foot |
| | refused at 69 Ranged (a check, nobody moves), crossed at 70 Ranged, then crossed **back out at 1 Ranged** | the gate is evaluated before anything moves and sits on the way IN only |

Guards re-proved unchanged: unclaimed Enter refused with a message, wrong-plane click refused,
staircase removed mid-walk, trapdoor replaced mid-walk, and the direct-call reach/lock/plane/option
refusals.

JUnit grew from 7 tests to 9: `twoEndedCrossingParsesAsTwoSidesOfOnePlacement` (both sides present,
distinct keys, the gate on one side only, and a player-less lookup still returning the first row) and
`malformedCrossingsAreRefused` (a second row naming no bank, banks a tile apart, sides that do not
arrive at each other, an open/close row as a crossing side).

## 9. What remains refused, and why (superseding round 2's list)

- **1,457 placements of the three families sit on map squares no world-map area covers** (830+140+56
  remain on squares an area does cover). Measured, per placement, in
  `reports/probes/navigation-remaining-attribution-950.tsv`. *Corrected by the verification: "no
  world-map area covers it" is what was measured; "the client never draws it" is an inference, and
  the Gemstone cavern (2970,8976, live 2017 content this round's own acceptance stands a player in)
  is off the world map, so the inference has at least one counterexample.*
- **1,026 unanswered placements on the world map, across 181 named areas.** 269 are on the real
  overworld and 202 of those carry the wiki page that documents them; the rest belong to named
  owners - Clan Citadel (112), a 2007 holiday event (72), Lair of Tarn Razorlor (59), Senntisten
  (27), Firemakers' Caves (25), Mage Training Arena (17) and so on. The destination is the missing
  fact in every case and there is no scalable source for it.
- **37 closed-lid placements with no resolved opened variant**, and the cache carries no
  differently-named one (section 3). Only 5 of the 37 have a mirror partner at all, so resolving the
  variants would close at most 5.
- **`9142`, the Champions' Arena basement lid**: the descent is documented by the wiki but the return
  cannot be expressed, because the cache holds no opened variant for `9142`. A one-way trapdoor into
  a basement strands the player, so neither half ships.
- **`5799`-`5802`**: four indistinguishable opened variants, no cache evidence for which belongs to
  which, and no known destination for any of the four.
- **13 `Walk-up`/`Walk-down` placements**: 7 in the Haunted Mine, 1 in the Crypt, 2 on the surface, 3
  off-map. Live content after all (round 2's reason corrected), but nothing links a given `Walk-down`
  to a given `Walk-up`, and the mine is quest content.
- **22 remaining one-way rows**, itemised in section 2.
- **`5083` (Brimhaven Dungeon) and `106646` (the Gemstone cavern hole)**: retail charges Saniboch 875
  coins for the first and demands Karamja gloves 3/4 plus Kelhar's permission for the second. Neither
  is a term the requirement column can evaluate, so both entrances stay shut and only their exits
  ship (section 2, "Two entrances that stay shut").
- **Quest and controller gates** (`31002`/`31012`, `42219`, `50552`, `111940`, `103520`): untouched,
  by this round's instruction.
- **`82605`, `9294`**: placed and answered, by the Agility owner. **`47237`**: no placement.
- **`52860`**: unchanged, Dungeoneering's.
- **287 of the 288 transform bases**: unchanged.
- **The 13 destinations the 950 map contradicts**: unchanged.
- **Animations**: still only the pinned ladder emote 828; staircases and crossings move silently.

## 10. Local approximations, stated

- `32068 Tunnel @2647,9377,0` is the one row this round wires on an **inference** rather than a
  citation: the legacy handler answers only `32069`, and `32068` is given the same destination
  because the 950 map places it as the second tile of the same two-tile mouth (same name, type,
  rotation, option, adjacent tile). It is marked as such in its own `source` column.
- `5083`'s arrival is **not** the legacy tile: `2711,9564,0` is not a free floor tile in the 950 map
  and the validator refused it, so the arrival was taken from the map beside the partner object.
  Recorded in the row's `source`.
- The crossing's "which bank am I on" is decided by **nearest approach tile**, not by a polygon. The
  validator requires the two banks to be at least 3 tiles apart and unconnected on foot, so the
  choice is unambiguous for the one crossing that ships, but the rule is a distance rule.
- The deep chasm's gate is checked as a **base** level, matching the wiki's "cannot be boosted".
  Retail also plays a gong-throwing animation; no animation is claimed here (animation-family
  compatibility is not visual proof).
- The region-copy measurement proves identical layouts, not which region is the template.
- The world-map coverage test is per **map square** (64x64), not per tile: a placement in a square an
  area only partly covers counts as on-map. That errs towards counting work as remaining.
- The wiki id/page harvest is a bulk Bucket query; a page's id list can be stale, so it is used only
  to NAME a refusal, never to derive a destination.
- Everything round 2 listed as a local approximation (the rope gate held not consumed, the mirror
  rule's geometric evidence, the Skavid `Leave` inverse, arrival proven at movement/plane level and
  not at frame level, opened trapdoors reverting after 60 s) is unchanged.

## 11. Handover

The single most useful artefact for whoever takes #1 further is
`reports/probes/navigation-remaining-attribution-950.tsv`: every placement this table still refuses,
with the world-map area it sits in, whether its region is a copy, and the RS3 wiki page that
documents its object id. The surface subset - 269 placements, 202 of them named - is the whole of the
remaining genuine work, and it is per-site wiki reading, not another heuristic.

## Verification (adversarial)

Every measurement below was **re-run** rather than read out of the report, and every wiki value was
re-fetched. Commands were run from the worktree with `t5_probe`/`t5_run`/`t5_test`; the validator and
probe outputs were diffed against the committed files byte-for-byte.

### Spot checks

| # | claim | verdict | evidence |
|---|---|---|---|
| 1 | working tree clean, six commits on `6761b31`, 29 files, no `.class`, no `data/playersaves`, no `data/modern947` | CONFIRMED | `git status --porcelain` empty; `git diff --name-only 6761b31..HEAD` |
| 2 | the baseline is 306 rows / 225 object pins (not the prompt's 328 / 245) | CONFIRMED | `git show 6761b31:...tsv \| wc -l` = 308 lines incl. 2 comments; `grep -c '^object\.'` = 225 |
| 3 | the shipped table, pin file and reject list regenerate from the committed candidate files | CONFIRMED | re-ran `NavigationValidate validate` on the six committed candidate files concatenated (hand, legacy, gated, r3-hand, crossing, pair): `DONE kept=315 rejected=58 pinned=233` as committed, all three outputs byte-identical |
| 4 | CONTROL: the round-3 validator regenerates the BASELINE table byte-for-byte | CONFIRMED | `DONE kept=306 rejected=53 pinned=225`; table, pins and rejects identical to `6761b31` |
| 5 | `table.sha256` matches the shipped table | CONFIRMED | the regenerated pin file carries the identical `table.sha256`; the runtime hashes the CR-stripped bytes (`tableBytes`) and `verifyCacheBindings` passes in every acceptance run |
| 6 | the 5 extra rejects are duplicate keys, a curated row winning | CONFIRMED | reject-file diff against `6761b31`: 5 added lines, all `REJECT duplicate key` |
| 7 | kinds 122 UP / 114 DOWN / 47 ENTER / 20 EXIT / 7 OPEN / 5 CLOSE, 18 gated rows (6 skill, 8 item, 4 quest) | CONFIRMED (before the fix below; 45 ENTER after it) | recounted from the TSV |
| 8 | RS3 wiki *Deep chasm*: `objectid=75463 mapID=15 x=2872 y=5276`, "70 Ranged, which cannot be boosted" | CONFIRMED | page re-fetched; the infobox and sentence are quoted verbatim |
| 9 | RS3 wiki *Armadyl's Eyrie*: "It requires 70 Ranged to enter", boosters barred | CONFIRMED | page re-fetched |
| 10 | the killcount retail asks for is for the boss LOBBY, not for the chasm | CONFIRMED | *Armadyl's Eyrie*: "Entering the lobby requires killing 40 or more of the Armadylean followers" - the legacy `GodWars` controller's KC test at the chasm is the port's own conflation, and the shipped row follows the wiki |
| 11 | legacy `ObjectHandler.java:1391-1406` crosses 2872,5280 <-> 2872,5272 and gates only the way in | CONFIRMED | read: `if (player.getY() >= 5280) { if (getLevelForXp(RANGE) < 70) ... useStairs(2872,5272) } else useStairs(2872,5280)` - the two shipped rows have exactly these directions and the gate on the same side |
| 12 | the chasm has no free tile around its footprint and no walking route between the banks | CONFIRMED | re-ran `NavigationTileMap 2866 5268 2878 5284 0 2872,5280,2872,5272`: 5273-5279 are solid, both banks free, `steps=0 alternative=true` |
| 13 | the crossing invariants are enforced and a bogus crossing is refused | CONFIRMED | re-ran the negative control: `DONE kept=0 rejected=3`, "the two banks are joined by ordinary walkable floor..." and "a crossing needs exactly two sides, found 1" |
| 14 | `find(object, option, player)` picks the player's own bank; with no player it returns the first row | CONFIRMED | read the code; `Native950ObjectDestinationsTest` asserts both; the acceptance asserts `approach(player,...)` names the south bank for a south-bank player |
| 15 | at most two rows can share a placement | CONFIRMED | a third row necessarily duplicates one side's `key()` (placement + approach) and is refused at parse time |
| 16 | `82605` and `9294` are already wired by the Agility owner, both directions | CONFIRMED | `agility-shortcuts-950.tsv` lines 52-55 (`82605` Cross, level 71, 3416,3546,2 and 3416,3549,2; `9294` Jump-over, level 80, 2879,9813,0), and `Native950Interactions` dispatches `Native950Agility.start` (line 1213) before `Native950ObjectNavigation` (line 1266) |
| 17 | `47237` has no placement under any option verb | CONFIRMED | `47237 Gap` exists in `dumps/objects.txt`; zero rows in the re-run traversal scan |
| 18 | all seven new object ids exist with the stated names | CONFIRMED | `dumps/objects.txt`: 3379, 5083, 32068, 32069, 64359, 64362, 75463, 77421, 97054, 97055, 100254, 100255, 106645, 106646 |
| 19 | legacy `32069 -> 2631,2997,0` | CONFIRMED | `ObjectHandler.java:2593` |
| 20 | legacy tile `2711,9564,0` is not free in the 950 map | CONFIRMED | re-ran `NavigationTileMap 2706 9558 2716 9568 0`: 2711,9564 is blocked, 2710,9563 is free |
| 21 | `100255`'s destination 5160,7590 | CONFIRMED, and better attested than the row claims | legacy `ObjectHandler.java:2282` gives that exact tile, and the RS3 wiki *Dark Tunnel* infobox carries `id1=100255 x:3353,y:3148`, `id2=100254 mapID=687 x:5160,y:7591`. Neither citation is in the row's `source`; both were added to section 2 |
| 22 | `97054`'s arrival was derived from the map | CONFIRMED but under-cited | the legacy engine has its own `97054` handler (`ObjectHandler.java:2842`, destination 4512,6045,0) and that tile IS free in the 950 map (`NavigationTileMap 4506 6040 4516 6050 0`); the shipped 4511,6044 is a different, equally valid tile beside the partner. Recorded in section 2 rather than re-cut, because changing the tile would change nothing a player can observe |
| 23 | the option census: 848 distinct options over 13,728,025 placements | CONFIRMED | re-ran `NavigationOptionCensus`: `DONE regions=10332 placements=13728025 distinctOptions=848 errors=1`, output byte-identical to the committed file |
| 24 | the traversal scan: 59,639 placements | CONFIRMED | re-ran `NavigationTraversalScan`: byte-identical to the committed `.gz` |
| 25 | "the old scan's 48,351" | REFUTED (report wording) | the committed `navigation-map-scan-950.tsv.gz` ends `DONE regions=10332 placements=48348` and holds 48,348 data lines. Corrected to 48,348 in the report and the audit |
| 26 | the world map: index 23 archive 0, 771 files, all 771 exact, 1,552 sections | CONFIRMED | re-ran `NavigationWorldMapAreas`: byte-identical output, and the archive trail printed again (sample-exact 40 / 2 / 0 / 0 / 0 for archives 0-4) |
| 27 | "the layout `com.rs.cache.loaders.WorldMap` documents" | REFUTED (report wording) | `WorldMap` and `WorldMapDefinitions` read the HEADER only and stop after the three bytes; the section list is this probe's own derivation. The report and the probe's javadoc now say so and carry the elimination trail |
| 28 | the wiki's `mapID` is the cache world-map file id | CONFIRMED, with a third data point | file 15 = `godwars` 2816..2943 x 5184..5375 (contains 2872,5276); file 687 = `hlm_ripper_demons` 5120..5183 x 7552..7615, and the wiki's *Dark Tunnel* gives `mapID=687` for 5160,7591 - a corroboration the round did not use |
| 29 | "1,457 placements sit on map squares the 950 client never draws" | REFUTED (inference, not measurement) | what is measured is that no world-map area covers them. This round's own `106646` destination (2970,8976, the Gemstone cavern, live 2017 content, stood on by the acceptance) is off the world map, so the inference has a counterexample. Wording corrected in sections 4a, 5 and 9 |
| 30 | region copies: 8,204 object-bearing regions, 3,755 layouts, 4,449 copies | CONFIRMED | committed `.gz` ends with exactly those totals, and matches the work-dir file |
| 31 | committed probe outputs match what the probes produce | REFUTED for one file | census, traversal scan, region copies and attribution are byte-identical to the work-dir runs, but `reports/probes/navigation-lid-variants-950.tsv` was an EARLIER run: it ends `resolvedWide=1/1 ambiguous=5/5 noCandidate=12/31` while the committed probe produces (and the report quotes) `resolvedWide=3/14 ambiguous=6/6 noCandidate=9/17`. Replaced with the reproducible output |
| 32 | the lid-variant negative ("no differently-named opened variant exists") | CONFIRMED | re-ran `NavigationLidVariants` against the committed traversal scan: `DONE lidDefinitions=30 lidPlacements=62 resolvedStrict=12/25 resolvedWide=3/14 ambiguous=6/6 noCandidate=9/17`; every widened hit is a Ladder, a Tree, a Soul Altar, a Portal or a coloured barrier |
| 33 | `9142` has no opened variant, so neither half ships | CONFIRMED | the refreshed file lists `9142` as `no-candidate` (its only neighbour is `9141 Ladder`) |
| 34 | `5799`-`5802` see four indistinguishable `5803`-`5806` | CONFIRMED | the refreshed file: each is `ambiguous(4 same-name, 0 other-name)`, all four candidates unplaced, identical name, `Climb-down\|Close` |
| 35 | section 3's table presents five bases as "the three resolved-wide hits" | REFUTED (presentational) | `2444` and `95833` are `ambiguous`, not `resolved-wide`, and `4174`'s candidate list includes the identically named `4173` (placed). The conclusion - no genuine differently-named opened variant - is unaffected |
| 36 | acceptance: 122 checks, 106 real-map passages, exit 0 | CONFIRMED as committed | re-run by the verifier: 122 PASS lines plus the summary, exit 0 |
| 37 | "fails before the fix", run and not merely asserted | CONFIRMED by re-run | the verifier ran the acceptance with the `6761b31` table and pins ahead of the worktree resources on the classpath: 101 PASS lines, then `IllegalStateException: the tunnel back out (new: 'Pass through' was not in the old scan's option list): not claimed`, exit 1 |
| 38 | JUnit: 9 tests in `Native950ObjectDestinationsTest`, 73 in the regression set | CONFIRMED | `t5_test navigation3 Native950ObjectDestinationsTest Native950ActionRouterTest Native950BindingsTest Native950ObjectClippingTest Native950ObjectPacketsTest Native950ObjectsViewTest` -> `OK (73 tests)` |
| 39 | the neighbouring acceptances stay green | CONFIRMED | ObjectNavigation, WorldNavigation, UmCave, Agility and Navigation acceptances all exit 0 |
| 40 | "`Native950ObjectNavigationAcceptance` -> PASS (13 checks)" | REFUTED (report wording) | it prints "12 navigation checks, 12 parsed encrypted 950 frames". Corrected to 12 |
| 41 | shared files: one line in `Native950Interactions`, an argument not a behaviour | CONFIRMED | the diff is exactly one line; `approach(WorldObject,int)` still exists and delegates with a null player |
| 42 | nothing on the login or session-admission path changed | CONFIRMED | no save, login, session, bootstrap or packet-dispatcher file appears in `git diff --name-only 6761b31..HEAD`; the table is read lazily from a resource and `verifyCacheBindings` runs on first use, not at login, so a fresh profile's wire traffic is untouched |
| 43 | persistence unchanged, no feature tag | CONFIRMED | no `Native950Save*` file touched, no tag allocated, the Ranged gate reads `getLevelForXp` live |
| 44 | `5083 Dungeon entrance` is honest navigation | **REFUTED - defect** | RS3 wiki *Dungeon entrance (Brimhaven Dungeon)* (`objectid=5083 x=2743 y=3153`, the exact shipped placement): it "is guarded by Saniboch, who charges an entry fee of 875 coins". The row let any player in for nothing. The stream's own harvested id/page file already named the object "Dungeon entrance (Brimhaven Dungeon)". Row removed |
| 45 | `106646 Hole` is honest navigation | **REFUTED - defect** | RS3 wiki *Gemstone cavern*: Kelhar's permission (a gemstone dragons assignment or a gem payment) AND "Karamja gloves 3 (or higher), either equipped or in the backpack, to descend". The legacy engine gates the same hole (`ObjectHandler.java:1915-1930`). The row let any player into a 95+ Slayer dragon cavern. Row removed |
| 46 | "27 one-way rows, 20 remain" | NOT REPRODUCIBLE (no committed detector), NOT REFUTED | the verifier's own 8-tile rule over the shipped table finds 27 movement rows with no return, which includes the eight same-tile pairs the report says its detector also mis-counts; the categories it lists are consistent |

### Fixes made

1. **`5083 Dungeon entrance` (Brimhaven Dungeon) removed** - claim 44. The candidate lines were
   removed from `navigation-manual-pairs.tsv` and `navigation-pair-candidates.tsv`, the table, pin
   file and reject list regenerated by the committed validator, and the acceptance now clicks the
   entrance for real and requires a refusal with a message and no movement.
2. **`106646 Hole` (Gemstone cavern) removed** - claim 45, the same way. The click falls through to
   `Native950ObjectNavigation`'s same-tile rule, which answers "That passage leads underground, and
   its destination is not wired up yet."; the acceptance drives that refusal through
   `refusedAfterWalk`. Both shipped exits (`77421`, `106645`) are still driven, so neither refusal
   strands anybody.
3. **`reports/probes/navigation-lid-variants-950.tsv` replaced** with the output the committed probe
   actually produces - claim 31.
4. **Report and audit corrections**: the old scan's placement count (48,348, claim 25); the
   world-map section layout described as derived, with its elimination trail (claim 27); "map squares
   the client never draws" softened to what was measured, with the counterexample (claim 29); the
   `Native950ObjectNavigationAcceptance` check count (claim 40); the headline counts, the section 2
   table, section 8's proof table and section 9's refusal list rewritten for 313 rows; the two extra
   citations for `100255` and the legacy-handler note for `97054` (claims 21, 22).

### Unresolved

- **LOW** - the one-way-row census (claim 46) is prose: no probe emits it, so the 27/22 figures
  cannot be reproduced from a committed artefact. The categories are individually checkable and the
  order of magnitude matches an independent count.
- **LOW** - "only 5 of the 37 unresolved lid placements have any ascender within 12 tiles" is also
  prose; `NavigationLidVariants` does not emit it.
- **LOW** - `32068`'s destination remains a stated inference (the round says so in the row's own
  `source`), and `97054`'s arrival differs from the legacy handler's own free tile (claim 22).
- **LOW** - everything round 2 left open is carried over unchanged.
