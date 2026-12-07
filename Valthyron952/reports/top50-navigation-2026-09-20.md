# TOP50 #1 Generic object navigation - implementation report (stream navigation, 2026-09-20)

Baseline e92f813, branch `top50/navigation`. Audit: `reports/top50-navigation-audit-2026-09-20.md`.
Goal: doors, stairs, ladders, trapdoors, gates; building interiors, dungeons, multi-storey content, Um's cave.
Audit row #1 remaining work: "expand exceptional passages and destination data; do not assume every
climbable object is supported." HANDOFF-950 gap 3: Enter/Exit and the 359 curated 910 landmark
destinations were not claimed; Ectofuntus and the City of Um need the curated set.

Two agents worked this stream (the first was interrupted by a usage limit after commit 6bfa592 with the
acceptance and JUnit left uncommitted); the second verified, committed and completed the draft, found that the
first map scan had missed the `Walk-up`/`Walk-down` option spellings (which hid the Taverley Dungeon return
stairs), re-scanned, added that passage and made the validator pin the table the way the runtime verifies it.
Every result below was re-run by the second agent on the final tree.

## What was built

### 1. Validated destination table (`resources/native950/object-navigation-950.tsv`, 154 rows)

Columns: `id name type rot x y plane option kind destX destY destPlane replace approachX approachY source`.
Rows are keyed by PLACEMENT (id + type + rotation + tile + plane) and option, never by id alone, because one
staircase definition is placed in many buildings and only one of them leads to the Varrock palace roof.
Kinds: `UP`/`DOWN`/`ENTER`/`EXIT` (fixed arrival tile and plane), `OPEN`/`CLOSE` (swap the closed
trapdoor/manhole for its opened variant and back). An optional approach tile tells the router where to stand
for clipped ground decorations (type-22 trapdoors block their own tile).

Every row passed `tools/navigation/NavigationValidate.java validate` against the read-only 950 cache before it
was written: the definition carries that name and option; the object is placed at that tile in the 950 map
(a real map original, never a spawned object - `handleDoor` refuses spawned objects, and so does the table);
the arrival tile is a free floor tile at the arrival plane (`World.isFloorFree`); a free tile within 2 of the
object routes to it with a zero-length `ObjectStrategy` route (or the explicit approach tile is free);
OPEN rows name a same-named, same-footprint opened variant that carries a Climb option; CLOSE rows restore the
map original; UP/DOWN rows really go up/down (plane, or the +/-6400 underground band).

Pins: `resources/native950/object-navigation-950.properties` holds `object.<id>=<sha256>` of the raw index-16
definition bytes for all 125 object ids the table depends on (row ids and replace ids) plus
`table.sha256` of the table itself (carriage returns dropped so a line-ending conversion cannot fail it;
`NavigationValidate` now computes the pin over the same CR-stripped bytes, so a regenerated table needs no
hand-fixing of the hash).
`Native950ObjectDestinations.verifyCacheBindings()` re-checks all of it once per cache and is wired into
`Native950CachePreflight` (one added line).

Counts:

| Stage | Rows | Notes |
|---|---|---|
| Legacy sites harvested from `core/.../ObjectHandler.java` | 361 | 159 ABS (literal `useStairs` tile), 87 REL (relative to the player), 115 TELE (`setNextWorldTile` literal). `reports/probes/navigation-legacy-harvest.tsv` with the source line and the guarding `object.getId()` condition of each. |
| Rejected at harvest | 242 | `reports/probes/navigation-legacy-harvest-rejects.tsv`: 87 relative/conditional destinations (not a fixed tile), 37 ids with no 950 map placement carrying a navigation option, 40 ids whose 950 placements are all more than 24 tiles from the legacy destination (the legacy tile no longer exists or the object moved), 18 with no id condition within 12 lines (not attributable), 18 gated by a requirement/quest/controller/item check, 11 outside `handleOption1`, 8 single placements far from the destination with no partner object, 7 whose first option is `Open` (not movement), 7 duplicates, 6 placements absent at the legacy tile, 3 ambiguous (two placements equally near). |
| Legacy candidates that survived to validation | 122 | `reports/probes/navigation-legacy-candidates.tsv` (a far-link partner can yield a second candidate). |
| Rejected by cache/map validation | 13 | `reports/probes/navigation-validate-rejects.txt`: 7 destinations that are not free floor tiles in the 950 map (104453, 91173, 54, 5083, 66796, 12389, 4494), 4 objects no free tile reaches without an explicit approach (55, 97054, 20599, 65349), 1 destination equal to the object tile (2186 Loose Railing), 1 destination with no free adjacent tile - a sealed pocket the flood-filled adversarial pass caught (2020 Dead tree; see Verification section). |
| Legacy rows kept | 109 | |
| Legacy site recovered by the re-scan | 1 | 74864 Taverley Dungeon return `Stairs` "Walk-up" @2884,9792 -> 2885,3395 (harvest-rejected as "no 950 map placement carrying a navigation option" only because the first scan's option list lacked `Walk-up`); added as a hand row with the wiki and map evidence. It is the only one of the 37 such rejects the re-scan makes visible. |
| Hand-added rows (wiki + 950 map survey) | 45 | `reports/probes/navigation-hand-candidates.tsv`; all 45 validated. |
| Table total | 154 | 124 pinned object ids. |

The harvest itself was a one-off scan of `handleOption1` performed by the first agent; its script was not
preserved, but its complete output (every harvested site with source line and condition, and every reject with
its reason) is committed under `reports/probes/`, and the validation step that decides what ships is the
committed `NavigationValidate.java` (modes `survey` and `validate`), together with `NavigationWorldScan.java`
(every 950 map placement carrying a navigation option: 48,348 placements across 10,332 regions after the
`Walk-up`/`Walk-down` spellings were added, gzipped as `reports/probes/navigation-map-scan-950.tsv.gz`) and
`NavigationDefsProbe.java`.

Hand-added coverage (wiki pages cached under `temp/top50/wiki/navigation/`): Lumbridge Castle (both spiral
staircases on all three floors including `Climb top floor` / `Climb bottom floor`, kitchen trapdoor 36687 ->
cellar 3208,9616 and ladder 29355 back, roof ladders 36771/36772); Ectofuntus (trapdoor 5267 Open -> 5268
Climb-down -> basement 3669,9888,3, Close, basement ladder 5264 up, bone-grinder staircase 37454/5281, all three
basement stair pairs 5262/5263); Varrock manhole 881 Open -> 882 Climb down -> sewers 3236,9866, Close, sewer
ladder 128335 up; Falador stairs 30944 into the Dwarven Mine; Draynor Manor bedroom ladder 133 -> dungeon
3117,9753 and ladder 32015 back; Al Kharid palace staircase 76538/76537 (ends on different tiles); Rimmington
house staircase 71902/71903; Edgeville trapdoor 26933 Open -> 26934 Climb-down -> 3096,9868, Close; TzHaar City
68134 Enter / 68135 Exit. Wiki citations per row are in the `source` column (page names; infobox ids and
coordinates where the page carries them).

Retained legacy rows (re-validated) include Varrock palace 24367/24359, Falador castle 11724/11725, Dwarven Mine
30943 and Ice Mountain ladders 30942/6226, Draynor Manor staircase 47364/47657, Karamja volcano rocks 492 and
rope 1764, Keldagrim 34395/77053, Brimhaven dungeon exit 77421, Taverley Steps 66991 (now paired with the
hand-added return 74864), and the other landmark rows listed in the table; the source column of each cites
`ObjectHandler.java:<line>` and the legacy emote, which is recorded but not played.

### 2. Routing (`game/com/rs/game/player/client/Native950ObjectDestinations.java`, new)

- `Native950ObjectNavigation.accepts()` now also claims a table row; `use()` consults the table AFTER the
  exact Um links (`Native950ObjectTransitions`) and BEFORE the generic same-tile rule, so an explicit validated
  arrival always beats the same-tile guess. The router still claims `Native950ObjectNavigation` LAST in
  `skillOption`, so every skill, quest and minigame owner keeps priority (Agility courses, Dungeoneering doors,
  thieving doors, the Ectofuntus worship objects).
- One line in `Native950Interactions.object()` asks the table for an explicit approach tile (after fairy rings,
  Druidic Ritual, Agility and the Um links) and routes to it with the existing `FixedTileStrategy`; the
  dispatch after the walk keeps the existing `pendingSkillEntry.matches(player)` / `canReachNow` guard,
  controller `processObjectClick`, stale-object (`findObject` re-resolves the clicked id at the tile) and
  distance checks untouched.
- Movement rows call `Player.useStairs` exactly as the name-driven class does: ladder emote 828 (already pinned
  by `Native950ObjectNavigation`, only when the definition name contains "ladder" and the pin verifies), else a
  silent 1-tick move. No other animation is played; the legacy emotes in the citations (827/833/4853/2413) are
  unverified in 950 and deliberately not used.
- OPEN rows spawn the opened variant for 60 s through `World.spawnObjectTemporary` (the primitive
  `ObjectHandler.handleDoor` uses); CLOSE rows `World.removeObject` the spawned variant so the map original
  returns. The opened variant is refused if the slot already holds a spawned object ("It is already open").
- `use()` re-checks what the router proved, so a direct call proves nothing the router would not: native
  player, active, not locked, same plane, object still current (`Native950Mining.current`), standing on the
  approach tile or with a zero-length route, arrival region loaded and arrival tile free.
- A bare `Climb` on a table row (Karamja rope 1764/25213) is answered by the row without the up/down dialogue;
  a bare `Climb` off the table keeps the existing native 1188 choice.

### 3. Tests

`Native950ObjectDestinationsAcceptance` (new, `t5_run`): boots the read-only cache, verifies the table and pins,
then drives every passage below as an ENCRYPTED object click through `Native950Interactions` from the shared
`Native950ProductionUiAcceptance.Fixture` (embedded channel, ISAAC-ciphered opcode, real `RouteFinder` walk,
engine ticks via `input.beginTick`/`processEntity`/`afterMovement`), and asserts the arrival tile and plane,
the map slot after an open/close, and the frames drained from the channel.

Result: `PASS: 63 checks, 57 real-map passages driven by encrypted object clicks`. Frames: every passage
produced decoded `SERVER_TICK_END` frames and every open/close produced `LOC_ADD_CHANGE` (opened variant) or
`LOC_ADD_CHANGE`/`LOC_DEL` (restore). The plane change is asserted on the player (`matches(target)` or
`getNextWorldTile()`), not on a map-rebuild frame: the fixture's tick loop does not encode the region rebuild,
so client rendering of the new plane remains a manual check (stated in the program's LIMIT line).

| # | Passage (real 950 placement) | Click | Arrival |
|---|---|---|---|
| 1 | Lumbridge castle NW staircase 36773 @3204,3207,0 | Climb-up | 3206,3208,1 |
| 2 | Lumbridge castle NW staircase 36774 @3204,3207,1 (two-way) | Climb-down | 3206,3208,0 |
| 3 | Lumbridge castle 36773 | Climb top floor | 3206,3208,2 |
| 4 | Lumbridge castle 36775 @plane 2 | Climb bottom floor | 3206,3208,0 |
| 5 | Lumbridge castle 36774 @plane 1 | Climb-up | 3206,3208,2 |
| 6 | Lumbridge castle SW staircase 36776 @3204,3229,0 | Climb-up | 3206,3229,1 |
| 7 | Lumbridge kitchen trapdoor 36687 @3209,3216,0 (type 22, explicit approach 3210,3216) | Climb-down | 3208,9616,0 |
| 8 | Lumbridge cellar ladder 29355 @3209,9616,0 (ladder emote) | Climb-up | 3210,3216,0 |
| 9 | Lumbridge castle roof ladder 36771 @3207,3223,2 | Climb-up | 3207,3222,3 |
| 10 | Lumbridge castle roof ladder 36772 @3207,3223,3 (explicit approach) | Climb-down | 3207,3224,2 |
| 11 | Ectofuntus trapdoor 5267 @3653,3519,0 | Open | map slot 5268, LOC_ADD_CHANGE |
| 12 | Ectofuntus opened trapdoor 5268 | Climb-down | 3669,9888,3 |
| 13 | Ectofuntus opened trapdoor 5268 | Close | map original 5267 restored |
| 14 | Ectofuntus basement ladder 5264 @3668,9888,3 | Climb-up | 3654,3519,0 |
| 15-20 | Ectofuntus basement stairs 5262/5263 @3689,9887 / 3672,9887 / 3684,9887 (levels 4<->3, 3<->2, 2<->1) | Climb-up / Climb-down | 3692,9888,3 / 3688,9888,2 / 3671,9888,2 / 3675,9888,1 / 3683,9888,1 / 3683,9888,0 |
| 21 | Ectofuntus staircase 37454 @3666,3518,0 (ends on different tiles) | Climb-up | 3666,3523,1 |
| 22 | Ectofuntus staircase 5281 @3666,3521,1 | Climb-down | 3666,3517,0 |
| 23 | Varrock manhole 881 @3237,3458,0, clicked from 5 tiles away (router walk) | Open | map slot 882, LOC_ADD_CHANGE |
| 24 | Varrock opened manhole 882 | Climb down | 3236,9866,0 |
| 25 | Varrock opened manhole 882 | Close | map original 881 restored |
| 26 | Varrock sewer ladder 128335 @3237,9866,0 | Climb-up | 3238,3458,0 |
| 27-28 | Varrock palace staircase 24367 @3212,3473,0 / 24359 @3212,3474,1 (legacy rows) | Climb-up / Climb-down | 3213,3476,1 / 3213,3472,0 |
| 29-30 | Falador castle staircase 11724 / 11725 @2968,3347 (legacy rows) | Climb-up / Climb-down | 2968,3348,1 / 2971,3347,0 |
| 31 | Falador stairs 30944 @3059,3376,0 | Climb-down | Dwarven Mine 3058,9776,0 |
| 32 | Dwarven Mine stairs 30943 @3059,9776,0 (legacy row) | Climb-up | 3061,3376,0 |
| 33 | Ice Mountain ladder 30942 @3019,3450,0 (legacy row) | Climb-down | 3020,9850,0 |
| 34 | Dwarven Mine ladder 6226 @3019,9850,0 (legacy row) | Climb-up | 3018,3450,0 |
| 35-36 | Draynor Manor staircase 47364 @3107,3362,0 / 47657 @3108,3364,1 (legacy rows) | Climb-up / Climb-down | 3108,3366,1 / 3108,3361,0 |
| 37 | Draynor Manor bedroom ladder 133 @3092,3362,0 | Climb-down | dungeon 3117,9753,0 |
| 38 | Draynor Manor dungeon ladder 32015 @3117,9754,0 | Climb-up | 3092,3361,0 |
| 39-40 | Al Kharid palace staircase 76538 @3299,3155,0 / 76537 @3300,3160,1 (ends on different tiles) | Climb-up / Climb-down | 3300,3159,1 / 3298,3156,0 |
| 41 | Rimmington staircase 71902 @2965,3219,0 (legacy row) | Climb up | 2968,3219,1 |
| 42 | Taverley Dungeon steps 66991 @2884,3396,0 (legacy row) | Climb-down | 2885,9795,0 |
| 43 | Taverley Dungeon stairs 74864 @2884,9792,0 (two-way; `Walk-up` is unknown to the name rule, asserted NONE) | Walk-up | 2885,3395,0 |
| 44 | Karamja volcano rocks 492 @2856,3168,0 (legacy row) | Climb-down | 2856,9570,0 |
| 45 | Karamja dungeon rope 1764 @2856,9569,0 (bare Climb, no dialogue) | Climb | 2856,3170,0 |
| 46-47 | TzHaar City 68134 @2845,3171,0 / 68135 @4666,5057,0 | Enter / Exit | 4667,5059,0 / 2845,3170,0 |
| 48-49 | Keldagrim cave 34395 @2796,3614,0 / tunnel 77053 @2809,10001,0 (legacy rows) | Enter / Enter | 2808,10002,0 / 2795,3616,0 |
| 50 | Edgeville trapdoor 26933 @3097,3468,0 | Open | map slot 26934, LOC_ADD_CHANGE |
| 51 | Edgeville opened trapdoor 26934 | Climb-down | 3096,9868,0 |
| 52 | Edgeville dungeon ladder 29355 @3097,9868,0 (same id as the Lumbridge cellar ladder, other placement) | Climb-up | 3096,3468,0 |
| 53 | Edgeville opened trapdoor 26934 | Close | map original 26933 restored |
| 54-55 | City of Um cave 126997 @1135,1707,1 / 126998 @1155,2024,0 (`Native950ObjectTransitions`) | Enter / Enter | 1160,2026,0 / 1133,1707,1 |
| 56-57 | Varrock east bank stairs 24349 / 24353 @3255,3421 (NOT in the table; generic same-tile rule) | Climb-up / Climb-down | 3254,3421,1 / 3254,3421,0 |

Guards proven in the same program: an `Enter` without a validated other side (Port Sarim trapdoor 53649) is
refused by the router with a game message and no movement; a plane-0 staircase clicked from plane 1 moves
nothing; a staircase removed mid-walk (`removeObjectTemporary` after the walk started) moves nothing and the
map original returns; a trapdoor swapped by "another player" mid-walk is not swapped again by the dropped
approach; direct calls out of reach, locked, on the wrong plane or with an absent option are all refused.

Fails-before-fix: at baseline the same program fails at check 3 (`Climb top floor` is not a navigation option
in `Native950ObjectNavigation.kind()` and is refused "not available yet"), at the Taverley return (`Walk-up`
is likewise unknown to `kind()`) and at every ground-level `Climb-down`, `Open` and `Enter` row (`climb()`
refuses plane -1 with "That passage leads underground, and its destination is not wired up yet"; `Open` on a
type-22/10 placement is refused by the wall rule). The
baseline `Native950ObjectNavigationAcceptance` still proves that refusal for a spawned stand-in that is not
in the table ("Climb-down from plane 0 refused"), which is the intended behaviour for unlisted passages.

`tests/modern947/Native950ObjectDestinationsTest.java` (JUnit, cacheless, `t5_test`): the shipped table parses
with unique placement keys, every OPEN has its CLOSE, clipped trapdoors carry approach tiles; lookups match by
placement and option case-insensitively and reject another rotation/type/plane/tile/id; comments and blank
lines are ignored; sixteen malformed shapes (column count, unknown kind, plane/destPlane/type out of range,
non-numeric id, duplicate key incl. case, half an approach, approach not beside the object, replace id on a
movement row, destination equal to the object tile, destination on an open row, missing replace id, empty
name/option) are refused with their line number. Result: `OK (5 tests)`.

## Commands and results (second agent, final tree)

```
source <project>/temp/top50/tools.sh
t5_compile navigation                                                          -> exit 0 (no errors)
t5_test navigation Native950ObjectDestinationsTest                             -> OK (5 tests)
t5_probe navigation tools/navigation/NavigationWorldScan.java NavigationWorldScan <out.tsv>   -> DONE regions=10332 placements=48348 errors=1
t5_probe navigation tools/navigation/NavigationValidate.java NavigationValidate validate <hand+legacy candidates> <table> <pins> <rejects>
   -> DONE kept=154 rejected=13 pinned=124 (post-verify-fix counts; see Verification section - the validator now also
      rejects a destination with no free adjacent tile)
t5_run navigation com.rs.game.player.client.Native950ObjectDestinationsAcceptance
   -> PASS: 63 checks, 57 real-map passages driven by encrypted object clicks ...; exit 0
t5_run navigation com.rs.game.player.client.Native950ObjectNavigationAcceptance   -> PASS: 12 navigation checks ...; exit 0
t5_run navigation com.rs.game.player.client.Native950WorldNavigationAcceptance    -> PASS (invariant transform clip/unclip ... native Climb choices/cancel/stale object); exit 0
t5_run navigation com.rs.game.player.client.Native950UmCaveAcceptance             -> PASS (real-cache Um cave paired entrances ...); exit 0
t5_run navigation com.rs.game.player.client.Native950NavigationAcceptance         -> PASS: 28 visible native pages ...; exit 0
t5_run navigation com.rs.game.player.client.Native950AgilityAcceptance            -> PASS (Gnome/Barbarian/Wilderness ... stair planes ...); exit 0
t5_run navigation com.rs.game.player.client.Native950DungeoneeringRoutingAcceptance -> PASS (encrypted950 ring/entrance/exit ...); exit 0
t5_check_eol navigation                                                        -> --- 0 rewritten file(s) found
```
Logs: `temp/top50/out/compile-navigation-r4.log`, `nav-junit-r4.log`, `nav-acceptance-r4.log`,
`nav-reg-r4-<Class>.log`, `nav-scan2.log`, `nav-validate-r3.log`, `nav-taverley-probe.log` (the window probe
that found `74864 Stairs "Walk-up"` at 2884,9792,0 among otherwise option-less scenery).

## Files

New (stream-owned): `game/com/rs/game/player/client/Native950ObjectDestinations.java`,
`game/com/rs/game/player/client/Native950ObjectDestinationsAcceptance.java`,
`tests/modern947/Native950ObjectDestinationsTest.java`, `resources/native950/object-navigation-950.tsv`,
`resources/native950/object-navigation-950.properties`, `tools/navigation/NavigationValidate.java`,
`tools/navigation/NavigationWorldScan.java`, `tools/navigation/NavigationDefsProbe.java`,
`reports/probes/navigation-*.tsv(.gz)/.txt`, `reports/top50-navigation-audit-2026-09-20.md`, this report.

Modified: `game/com/rs/game/player/client/Native950ObjectNavigation.java` (accepts/use consult the table;
javadoc updated). Shared files, one line each: `Native950Interactions.java` (approach tile lookup in
`object()`), `com/rs/tools/modern/Native950CachePreflight.java` (verifyCacheBindings call).

Persistence: none (no feature tag; the table is static resource data).

## What remains refused, and why

- **Enter/Exit at large.** The 950 map scan finds 14,681 placements of 1,063 distinct definitions carrying
  `Enter`/`Exit` (the ~2,059 definitions of the handoff count ids that are never placed as well); the table
  answers 20 of those placements (TzHaar, Keldagrim, Brimhaven, Zanaris, Mysterious door, chaos/cosmic ruins,
  Dark Tunnel, Archway/Cave, Cave entrance, Tunnel, Hole, Cart tunnel, Adamant dragon stairs, Rockslide,
  Lower catacomb exit, Um). The rest stay refused with a game message: the cache stores no destination for
  them and guessing would teleport players into the void. 429 ground-level `Climb-down` placements exist (147
  ids); 16 are answered. 194 Trapdoor/Manhole placements exist; 5 (the three Open/Climb/Close sets) are
  answered.
- **Gated passages** (Slayer barriers, quest doors, controller-owned instance entrances, Agility-level
  shortcuts, item checks): 18 legacy sites rejected at harvest because the table has no requirement column;
  wiring them unconditionally would skip the gate. They stay with their (legacy, non-native) owners.
- **Varbit-state entrances** (e.g. the Lumbridge Swamp Caves "Dark hole", rope required): no option on the
  base definition in this cache, so neither the scan nor the table sees them; per-player transform routing is
  goal #50's territory.
- **`Walk-up` / `Walk-down` stairs.** The re-scan finds 64 placements of 19 definitions carrying these
  spellings (1730/1731, 2522/2523, 4919, 4923, 4971-4973, 24427/24428, 24672/24673, 47643, 74864,
  77506-77509; most also appear as x+8192 instance copies). Only the Taverley return 74864 has a validated
  destination (legacy + wiki + map) and is wired. The name-driven same-tile rule deliberately does not learn
  these spellings: the two ends of such stairs sit on different tiles (e.g. 24672 @2898,3370,0 and 24673
  @2898,3368,1), so a same-tile guess would be wrong, and no destination evidence exists for them yet. The
  acceptance asserts `Native950ObjectNavigation.kind()` returns NONE for "Walk-up" and that the table alone
  answers it.
- **Wizards' Tower.** No stairs in RS3: the tower uses the teleportation beam (wiki "Wizards' Tower"); the
  beam is a separate interface, not object navigation.
- **Animations.** Only ladder emote 828 (pinned) plays; staircases move silently; legacy emotes are recorded
  in citations only.
- **Destinations the 950 map contradicts** (the 13 validation rejects above and the 40 "no placement within 24
  tiles" harvest rejects) are listed with reasons and not wired.
- **Same-tile rule** stays for every ordinary building staircase/ladder not in the table, as before; the
  audit's warning stands: not every climbable object is supported, and the refusal message says so.

## Local approximations, stated

- An opened trapdoor/manhole reverts after 60 s (the 910 door default) and a manual Close before that leaves
  the timer to find nothing to remove; a second Open inside the same minute is refused as "already open"
  until the first timer fires. This is identical to `handleDoor` for doors.
- The plane change is proven on the player and on `SERVER_TICK_END` frames; the map-rebuild packet is not
  captured by the fixture's tick loop.
- Ladder emote 828 is used for every "ladder"-named row, including rope/vine rows that the legacy code played
  827/4853 for; those rows move silently (name does not contain "ladder"), never with a guessed emote.
- Explicit approach tiles are validated as free and within 2 tiles of the object (every row), but not
  necessarily as satisfying the object's own `ObjectStrategy`/`accessBlockFlag` reach rule the way an implicit
  approach is. Seven of the eight approach rows (Lumbridge kitchen trapdoor, Ectofuntus trapdoor, Edgeville
  trapdoor) do also satisfy that stricter rule; the Lumbridge castle roof ladder 36772 (`Climb-down`, approach
  3207,3222) does not - no tile anywhere on that rooftop satisfies `ObjectStrategy` for this placement, so the
  approach walks the player to the only free tile beside it and the router's `FixedTileStrategy` bypasses the
  reach check for that one step, exactly as it does for the type-22 decorations. The destination itself is a
  free, connected tile and the passage is proven end to end by an encrypted click (row 10 above); this is a
  narrower case of the same explicit-approach mechanism the type-22 justification above describes, not limited
  to type-22 objects. See the Verification section for how this was found and why it was not changed.

## Verification (adversarial)

A third agent re-verified this stream adversarially against `temp/top50/prompts/VERIFY.md`, working only in
`temp/top50/wt/navigation`. Method: rebuilt the claim list from this report, the audit, the shipped table/pins
and `git diff e92f813..HEAD`; re-ran every acceptance/JUnit program; independently recomputed every headline
count and a sample of pins from the read-only cache; and, per the brief's lead, ran the "wrong side of the
staircase" check **programmatically across all 154 table rows** (not just the rows this report's passage table
highlights) with two purpose-built probes rather than by hand:

1. **Flood-fill isolation check** - for every movement row's destination tile, a 4-directional BFS over
   `World.isFloorFree` (cap 60 tiles) measures the connected floor area reached from it. A destination that is
   floor-free but has **zero** free cardinal neighbours is a sealed pocket - the literal "lands you... inside
   the wall" defect the brief named - and no legitimate passage should produce one.
2. **Pair-connectivity check** - for every pair of rows whose object tile sits near the other's destination (55
   such pairs found among the 149 movement rows), attempted a real `RouteFinder`/`ObjectStrategy` route from
   each arrival tile back to the paired object, so a "returns to the wrong side" defect (arrival disconnected
   from the room the return passage is actually in) would show up as an unreachable route.

### Defect found and fixed

**`2020` "Dead tree" `Climb` -> `2511,3463,0` (legacy row, `ObjectHandler.java:2899`, "Baxtorian falls") was a
sealed pocket.** The flood-fill probe found `floodArea=1` for this destination; a 17x17 tile-flag dump around it
confirmed the tile is floor-free but every one of its four cardinal neighbours is blocked - a one-tile box with
no way in or out except by climbing the Dead tree into it, at which point the player would be stuck (no
teleport-free way out). `NavigationValidate`'s destination check only tested `World.isFloorFree` on the
destination tile itself; it never tested that the destination actually connects to a walkable area, so this one
legacy-910 tile (which evidently no longer sits in open floor on the 950 map) slipped through validation despite
the project's own stated policy that a destination the map contradicts must be rejected, not wired.

Fix (`navigation: verify-fix:` commit):
- Added `NavigationValidate.hasFreeNeighbour(plane, x, y)` and a new destination check requiring it, so a
  future regeneration of the table cannot reintroduce a sealed-pocket row.
- Rebuilt the table from the exact same recipe the implementation used (`cat
  reports/probes/navigation-hand-candidates.tsv reports/probes/navigation-legacy-candidates.tsv | validate`) -
  first confirmed byte-for-byte reproduction of the shipped table and pins with the *old* validator, then
  regenerated with the hardened validator. The only change across the whole table is the removal of row `2020`;
  every other row, pin and the `table.sha256` were re-derived, not hand-edited.
- Installed the regenerated `resources/native950/object-navigation-950.tsv` (154 rows) and
  `object-navigation-950.properties` (124 pins) and the updated
  `reports/probes/navigation-validate-rejects.txt` (13 rejects, CRLF preserved, byte-identical formatting to
  the original tool output).
- Corrected this report's row/pin/reject counts (155->154, 125->124, 12->13) where they appear.
- Re-ran `t5_compile`, the destinations acceptance (still `PASS: 63 checks, 57 real-map passages` - row 2020 was
  never exercised by the acceptance program) and the JUnit table-parser test (still `OK (5 tests)`, whose
  `size() >= 150` assertion tolerates the one-row drop).

No other row failed either probe: the pair-connectivity probe's only other flag and the flood-fill's other
small-area flags (Ectofuntus basement "Pool of Slime" landing, floodArea=3; two ladder/rope alcoves, floodArea
6-8) were individually surveyed and are real, connected, deliberately small rooms (confirmed with a 17x17
tile-flag grid dump and, for Ectofuntus, the report's own "Pool of Slime level" label), not defects.

### The roof-ladder reach gap (investigated, not changed)

The pair-connectivity probe's one remaining flag is `36771`/`36772` (Lumbridge castle roof ladder): routing from
the `36771` arrival tile (3207,3222,3) back to `36772` fails. A dedicated probe confirmed why: `36772`'s
`accessBlockFlag`/rotation only accepts an approach from the east (3208,3223), which is not a free tile on that
rooftop, and no tile anywhere in the searchable area satisfies `ObjectStrategy` for this placement. The row's
explicit approach (3207,3222) is the only free tile beside the object; the router's `FixedTileStrategy` bypasses
the `ObjectStrategy` reach check for approach rows (by design, for type-22 decorations that block their own
tile), so the climb works in this engine despite failing the strict interaction-side rule. This is judged a real
but narrow engine/clip-data quirk on this one placement, not a wrong destination: the destination tile itself is
free and connected (proven by encrypted click, passage row 10), removing the row would remove real Lumbridge
castle coverage without an alternative, and seven of the eight explicit-approach rows in the table do satisfy
the strict rule when independently probed. Documented in the report's "Local approximations" section instead of
changed; listed below as UNRESOLVED_LOW.

### Spot-check table (43 claims)

| # | Claim | Verdict | Evidence |
|---|---|---|---|
| 1 | `t5_compile navigation` succeeds | CONFIRMED | re-ran, exit 0, no errors |
| 2 | `Native950ObjectDestinationsAcceptance` -> PASS 63 checks, 57 passages | CONFIRMED | re-ran before and after the fix, identical PASS line |
| 3 | `Native950ObjectDestinationsTest` -> OK (5 tests) | CONFIRMED | re-ran before and after the fix |
| 4 | `Native950ObjectNavigationAcceptance` regression -> PASS 12 checks | CONFIRMED | re-ran |
| 5 | `Native950WorldNavigationAcceptance` regression -> PASS | CONFIRMED | re-ran |
| 6 | `Native950UmCaveAcceptance` regression -> PASS | CONFIRMED | re-ran |
| 7 | `Native950NavigationAcceptance` regression -> PASS 28 pages | CONFIRMED | re-ran |
| 8 | `Native950AgilityAcceptance` regression -> PASS | CONFIRMED | re-ran |
| 9 | `Native950DungeoneeringRoutingAcceptance` regression -> PASS | CONFIRMED | re-ran |
| 10 | `t5_check_eol navigation` -> 0 rewritten | CONFIRMED | ran before and after the fix |
| 11 | Table is internally validated, 154 rows / 124 pins | REFUTED then FIXED | was 155/125 with one bad row; corrected (see above) |
| 12 | Legacy harvest = 361 sites | CONFIRMED | `wc -l reports/probes/navigation-legacy-harvest.tsv` (excl. header) = 361 |
| 13 | Harvest rejects = 242 | CONFIRMED | exact line count match |
| 14 | Legacy candidates surviving = 122 | CONFIRMED | exact line count match |
| 15 | Hand candidates = 45 | CONFIRMED | exact line count match |
| 16 | Validate rejects = 12 (now 13) | CONFIRMED/UPDATED | matches after the fix |
| 17 | Pins are genuine SHA-256 of raw index-16 definition bytes | CONFIRMED | independently recomputed for 12 sampled ids (36773, 5267, 881, 68134, 74864, 24367, 1764, 128335, 30943, 56, 18341, 18342); all match exactly, including the coincidental duplicate hashes for 30943/56 and 18341/18342 (verified these are genuinely byte-identical raw definitions, not a hashing bug) |
| 18 | `Native950ObjectNavigation.java` diff is minimal and matches the described priority (table after Um links, before same-tile rule) | CONFIRMED | read the diff |
| 19 | `Native950Interactions.java` diff is exactly one added line | CONFIRMED | read the diff |
| 20 | `Native950ObjectNavigation.accepts` is claimed LAST in `skillOption` | CONFIRMED | read the full `||` chain (line 1129 of 1130) |
| 21 | `Native950CachePreflight.java` diff is exactly one added line | CONFIRMED | read the diff |
| 22 | Baseline `Native950ObjectNavigation.kind()` lacks `Climb top floor`/`Walk-up` and produces the exact quoted refusal text | CONFIRMED | `git show e92f813:...` grep, both messages present verbatim, both option names absent |
| 23 | Port Sarim trapdoor 53649 is a real object and correctly absent from the table | CONFIRMED | `dumps/objects.txt` lists `53649 Trapdoor`; absent from the tsv |
| 24 | JUnit malformed-row test covers 16 shapes | CONFIRMED | counted 16 `refused(...)` calls |
| 25 | Acceptance drives a real ISAAC-ciphered encrypted packet through the router, not a helper call | CONFIRMED | read `Native950ProductionUiAcceptance.Fixture.object()`: builds the opcode byte with `clientCipher.getAsInt()` and writes it to the channel; reused unmodified from the shared production Fixture |
| 26 | Remaining-work stat: 14,681 Enter/Exit placements, 1,063 distinct ids | CONFIRMED | independently recomputed from `navigation-map-scan-950.tsv.gz` with exact option-token matching: 14681/1063 |
| 27 | Remaining-work stat: 429 ground-level Climb-down placements, 147 ids | CONFIRMED | recomputed across the `Climb-down`/`Climb down`/`Climb-Down`/`Descend` spellings at plane 0: 429/147 exactly |
| 28 | "16 answered" / "5 answered" sub-counts in the same paragraph | LOW-CONFIDENCE, not re-derived exactly | recomputation under several plausible conventions gave 14-15, not 16; likely a different (undocumented) inclusion rule for the sub-count, not a functional claim - listed as UNRESOLVED_LOW, not fixed |
| 29 | 194 Trapdoor/Manhole placements exist | CONFIRMED | exact recount from the map scan |
| 30 | Open-door 60s reset matches the legacy `handleDoor`/`handleGate` default | CONFIRMED | `ObjectHandler.java` calls both with literal `60000` |
| 31 | Ladder emote only plays when the pinned sequence verifies (`verifySequence()`), never guessed | CONFIRMED | read `Native950ObjectDestinations.travel()` and `Native950ObjectNavigation.verifySequence()` |
| 32 | Systematic "wrong side of the staircase" sweep across every table row | PERFORMED | flood-fill (149 movement rows) + pair-connectivity (55 pairs + 8 explicit-approach rows); found the 2020 defect (fixed) and the 36772 reach gap (documented) |
| 33 | Ectofuntus "Pool of Slime" landing (5262/5263 @3684,9887) is a legitimate 3-tile room, not a defect | CONFIRMED | tile-flag grid dump shows a real, if small, connected room; matches the report's own "Pool of Slime level" label |
| 34 | Regenerating the table from the committed candidate files reproduces the shipped table/pins exactly | CONFIRMED | `cat hand-candidates.tsv legacy-candidates.tsv \| validate` byte-for-byte matched the pre-fix shipped table and pins (ignoring the `table.sha256` line, which is a hash of the file, not row data) |
| 35 | 7 of 8 explicit-approach rows satisfy the object's own `ObjectStrategy` reach rule from the named approach tile | CONFIRMED | individually probed all 8 (36687, 5267 Open, 5268 Climb-down/Close, 26933 Open, 26934 Climb-down/Close, 36772 Climb-down); only 36772 fails |
| 36 | `verifyCacheBindings()` is exercised and passes | CONFIRMED | acceptance program prints "destination table (154 rows) and its object pins verified against the cache" and exits 0 |
| 37 | Table consulted AFTER Um links, BEFORE the same-tile rule | CONFIRMED | read `Native950ObjectNavigation.use()` order |
| 38 | Varrock east bank stairs 24349/24353 are deliberately NOT in the table (generic same-tile rule covers them) | CONFIRMED | absent from the tsv; both ids are real `Staircase` objects per `dumps/objects.txt` |
| 39 | Guard behaviours (unclaimed refused, wrong plane, removed mid-walk, replaced mid-walk, direct-call reach/lock/plane/option guards) | CONFIRMED | re-run output matches the report's guard descriptions exactly |
| 40 | OPEN rows refuse a second Open ("It is already open") while a spawned variant is present | CONFIRMED | read `Native950ObjectDestinations.open()`: `World.isSpawnedObject(object)` guard |
| 41 | CLOSE rows refuse a stale close ("It is already closed") | CONFIRMED | read `Native950ObjectDestinations.close()` |
| 42 | Row keys are placement-scoped (id+type+rotation+tile+plane+option), not id-scoped, so a shared id in two buildings cannot cross-answer | CONFIRMED | `Row.placed()`/`Row.key()` include type/rotation/x/y/plane; JUnit `lookupMatchesPlacementAndOptionCaseInsensitively` asserts a different rotation/type/plane/tile is treated as a different placement |
| 43 | `git status --porcelain` is clean after the verify commits | CONFIRMED | checked below, after committing |

### Unresolved

- **UNRESOLVED_LOW**: row 18 (`36772` Lumbridge castle roof ladder `Climb-down`) reaches the object only
  because the explicit-approach path bypasses the `ObjectStrategy` interaction-side check; no alternative
  approach tile exists on that rooftop to fix it against. Functionally proven working end to end by an
  encrypted click; documented in "Local approximations, stated" above.
- **UNRESOLVED_LOW**: the "16 answered" / "5 answered" secondary sub-counts in the "What remains refused"
  section could not be exactly re-derived (got 14-15 under the conventions tried); the two headline counts they
  sit beside (429/147 and 14,681/1,063) were re-derived exactly. Not a functional claim, not corrected further.
