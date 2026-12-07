# TOP50 #1 Generic object navigation - round 3 audit (stream navigation3, 2026-09-21)

Baseline `6761b31`, branch `r3/navigation3`, worktree `temp/top50/wt/navigation3`.
Specification: `temp/top50/prompts/navigation3.md`, the "What remains refused, and why" section of
`reports/r2-navigation2-2026-09-21.md`, and `temp/top50/AGENT-BRIEF.md`.

Quest content is out of scope this round at the user's instruction. The six quest-gated passages the
requirement column deliberately refuses (`31002`, `31012`, `42219`, `50552`, `111940`, `103520`) are
left exactly as they are.

## What is actually shipped at the baseline

| | value | how it was measured |
|---|---|---|
| `resources/native950/object-navigation-950.tsv` | 306 rows (308 lines, 2 comments) | `wc -l` |
| object pins / item pins / quest pins | 225 / 2 / 4 | `grep -c` on the properties file |
| validator rejects | 53, reasons unchanged from round 2 | `reports/probes/navigation-validate-rejects.txt` |

The prompt's figures (328 rows, 245 object pins) are the round-2 *mid-pass* numbers; the round-2
follow-up removed 31 false pairs and added 7 Skavid rows, which is what shipped. Everything below is
measured against the shipped 306-row table.

## (a) Defects found

### A1. The map scan's option list is incomplete, and three of the four "unplaceable" two-ended shortcuts are placed

`tools/navigation/NavigationWorldScan.java` only records a placement when the definition carries one
of 34 hand-written navigation verbs. The new census
(`tools/navigation/NavigationOptionCensus.java`, run over all 10,332 regions and 13,728,025
placements) finds **848 distinct option strings**, and the traversal verbs missing from that list
include `Jump-over` (1,786 placements), `Cross` (831), `Push-through` (3,396), `Pass` (788),
`Step-onto` (848), `Swing-to` (138), `Squeeze-past` (18), `Traverse` (126) and `Grapple` (211).

That is why round 2 reported that `82605`, `47237`, `9294` and `75463` "have no 950 map placement
carrying a navigation option at all". Re-scanned with the census's own vocabulary
(`tools/navigation/NavigationTraversalScan.java`, 59,639 placements against the old scan's 48,348):

| legacy id | 950 map | option | verdict |
|---|---|---|---|
| `82605 Plank` | @3416,3546,2 and @3416,3549,2 (Slayer Tower) | `Cross` | **already wired, by the Agility owner** - `resources/native950/agility-shortcuts-950.tsv` holds both directions at Agility 71, and `Native950Interactions` consults `Native950Agility.handles` *before* this table |
| `9294 Strange floor` | @2879,9813,0 (Yanille Agility dungeon) | `Jump-over` | **already wired by the Agility owner**, both directions, Agility 80 |
| `75463 Deep chasm` | @2872,5276,0 (God Wars Dungeon) | `Cross` | **not wired by anybody** - this stream's work |
| `47237` | no placement, in the widened scan either | - | genuinely absent from the 950 map |

So the roadmap item "the table has no 'which side am I on' concept" is half answered already: the
Agility shortcut table has carried an `entry tile -> destination tile` pair per direction since the
tier-1 pass. What is missing is the same concept in *this* table, for the one crossing the Agility
owner does not claim.

### A2. `NavigationValidate`'s approach rule cannot express a crossing

`75463` is a 1x1 object at 2872,5276 with **no free tile anywhere around its footprint on plane 0**
(`NavigationValidate survey 75463,2872,5276,0`). The two ends are 2872,5280 and 2872,5272, four
tiles away on either side, and `NavigationTileMap` confirms they are separate components (the route
between them comes back `alternative=true`). The validator's approach rule demands a tile within two
of the footprint, so the row cannot be expressed at all today, and the table's key
(id/x/y/plane/option) cannot hold two rows for one placement.

### A3. A whole class of "still remaining" placements is not live world content at all

The round-2 remainder counts treat every placement with `x < 8192` as live world. That filter misses
the map's *other* template bands. Of the 115 placements of `40917 Tent [Enter]`, 113 sit on a regular
128-tile lattice in the 3951-4970 / 4114-4920 band; all 72 placements of `15810 Hole [Enter]` are a
6x6x2 grid of holes two tiles apart inside a single region; `119969 Balcony stairs` is four
placements repeated at 64- and 640-tile offsets. Counting those as "navigation this table owes the
player" overstates the remaining work. This audit does not shrink the denominator by eye: the round
adds a region-duplication measurement and reports both numbers.

## (b) Missing content the framework can support

1. **The Deep chasm crossing** (`75463`, God Wars Dungeon). RS3 wiki *Deep chasm*:
   `{{Object map|objectname=Deep chasm|objectid=75463|mapID=15|x=2872|y=5276}}`, "used to enter and
   exit Armadyl's Eyrie", "requiring 70 Ranged, which cannot be boosted". The non-boostable reading
   is exactly what the requirement column already does (`getLevelForXp`). Needs: two rows on one
   placement, chosen by which side the player is on.
2. **Closed lids with no opened variant** (39 placements). Round 2 searched +/-6 ids for a
   **same-named** definition with a Climb option. The prompt asks whether the cache carries the
   opened variant under a *different* name; that has not been tested.
3. **Enter/Exit, ground `Climb-down` and trapdoor placements with no mirrored partner.** The mirror
   heuristic is exhausted. The remaining evidence sources are the RS3 wiki's own scenery
   `{{Object map}}` / location `{{Map}}` coordinates, and the 910 engine's curated tables (already
   harvested).

## (c) Out of reach, and why

- `47237` (Agility 90): no placement in the 950 map under any option verb. Nothing to key a row on.
- `82605`, `9294`: placed, but owned and already answered by `Native950Agility`. Wiring them here
  would be dead code at best and a double claim at worst.
- The quest-gated six, by this round's instruction.
- `52860 Mysterious entrance`: unchanged, belongs to the Dungeoneering owner.
- The 287 transform bases whose varbit another owner writes: unchanged.
- The 13 destinations the 950 map contradicts: unchanged.

## Plan, in the prompt's own order

1. Two-ended crossings: the capability, then `75463`; state plainly that two of the four ids are
   already live under the Agility owner and one is unplaced.
2. Closed lids: a widened, differently-named opened-variant search with a reportable answer.
3. Enter/Exit and `Climb-down`: measure the template-copy share honestly, then close what wiki
   evidence supports.
4. `Walk-up`/`Walk-down`: confirm or refute round 2's reading of the 13 refusals.

Everything new goes through `NavigationValidate` unchanged in its existing checks, and every
pre-existing acceptance stays green.
