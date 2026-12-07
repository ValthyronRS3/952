# TOP50 #1 Generic object navigation - audit (stream navigation, 2026-09-20)

Baseline e92f813. Audited against `ROADMAP-TOP50-AUDIT-2026-09-20.md` row #1, `HANDOFF-950.md`
"Five system gaps" item 3, the original goal text, the 950 cache/map and the RS3 wiki.

## What is implemented today

`game/com/rs/game/player/client/Native950ObjectNavigation.java` is claimed LAST in
`Native950Interactions.skillOption`, so every other owner keeps priority. It claims by option NAME:

| Option | Placement | Mechanics |
|---|---|---|
| Open / Close / Go-through / Walk-through | wall types 0 and 9 only | `ObjectHandler.handleGate` (two leaves), else `handleDoor` (60 s reset) |
| Climb-up / Climb up / Ascend | any | `Player.useStairs` to the player's own tile on plane+1 (ladder emote 828, pinned) |
| Climb-down / Climb down / Descend | any, plane > 0 only | same tile on plane-1; plane 0 refused "not wired up yet" |
| Climb | any | native 1188 choice dialogue, then the same-tile rule |

`Native950ObjectTransitions` adds two exact, pinned Um cave links (126997 at 1135,1707,1 <->
126998 at 1155,2024,0) with explicit approach and arrival tiles; the router uses its approach as a
`FixedTileStrategy` target.

Existing proofs: `Native950ObjectNavigationAcceptance` (real Lumbridge door 12348, gate pair
12349/12350, plane-change primitive, bounds), `Native950WorldNavigationAcceptance` (encrypted bare
Climb choice/cancel/stale ladder), `Native950UmCaveAcceptance` (both Um links by encrypted clicks).

## (a) Defects found

1. **Every underground passage is refused.** A `Climb-down` at plane 0 (trapdoors, cave ladders,
   the Ectofuntus trapdoor, the Lumbridge kitchen trapdoor, the Varrock manhole) returns "That
   passage leads underground, and its destination is not wired up yet." Enter/Exit outside the two
   Um links falls through to "That object action is not available yet".
2. **Trapdoors and manholes cannot be opened.** Their `Open` sits on a scenery placement (type 22
   or 10), so the wall-only door rule refuses it (correctly - it is not a door), and nothing else
   swaps the closed object for its opened variant (5267 -> 5268, 881 -> 882, 26933 -> 26934).
3. **Same-tile plane changes are wrong where the two ends of a staircase sit on different tiles**
   (Al Kharid palace 76538 at 3299,3155 vs 76537 at 3300,3160; Ectofuntus 37454 at 3666,3518 vs
   5281 at 3666,3521; Draynor Manor 47364 vs 47657; Rimmington 71902/71903) and where retail
   answers with a fixed arrival tile (Lumbridge castle, Varrock palace, Falador castle).
4. **"Climb top floor" / "Climb bottom floor"** (Lumbridge castle 36773/36775, 36776/36778) are
   not navigation options in the name switch and are refused.
5. The 359 curated 910 `ObjectHandler` landmark destinations were never harvested or validated
   against the 950 map; several of them point at tiles that no longer exist or are clipped.

## (b) Missing content the framework can support

- A validated destination table (object id + placement + option -> arrival tile/plane, or an
  open/close swap), loaded from `resources/native950/object-navigation-950.tsv`, SHA-256 pinned in
  `object-navigation-950.properties` (`navigation-950.properties` already belongs to the ribbon
  menu catalogue, so the stream's files are named `object-navigation-950.*`).
- Harvest of the legacy `ObjectHandler.handleOption1` fixed-tile cases (`useStairs`/`setNextWorldTile`
  with literal tiles), each validated: definition name + option present in the 950 cache, the
  object actually placed at a tile in the 950 map with a navigation option, destination tile free
  at the destination plane, an approach tile that reaches the object.
- Hand-added passages with wiki/map evidence: Lumbridge castle (both spiral staircases on all
  three floors, top/bottom-floor shortcuts, kitchen trapdoor <-> cellar ladder, roof ladders),
  Ectofuntus (Open+Climb-down trapdoor, basement ladder back up, grinder staircase both ways, all
  three basement stair pairs), Varrock manhole (Open, Climb down, Close) <-> sewer ladder, Varrock
  palace and Falador castle staircases (legacy rows re-validated), Dwarven Mine from Falador and
  from Ice Mountain, Draynor Manor staircase and bedroom ladder <-> dungeon ladder, Al Kharid
  palace, Rimmington, Karamja volcano rocks/rope, TzHaar City Enter/Exit, Edgeville trapdoor
  (Open+Climb-down+Close) <-> dungeon ladder, Keldagrim and Chaos-tunnel Enter/Exit pairs.
- Routing: table rows claimed inside `Native950ObjectNavigation` before the generic same-tile rule
  (still after every other handler), explicit approach tiles for clipped ground decorations
  (type 22 trapdoors route to the exact tile, which the decoration flag blocks), open/close swaps
  through the same temporary spawn/remove primitives `handleDoor` uses.

## (c) Out of reach, and why

- **Objects whose navigation option only exists in a varbit state.** The Lumbridge Swamp Caves
  "Dark hole" (rope required) has no option on its base definition in the 950 cache, so the map
  scan does not see it; per-player transform routing is #50's territory. Documented, not wired.
- **Gated passages** (Slayer-level barriers, quest doors, controller-owned instance entrances,
  Agility-level shortcuts): the legacy blocks carry the gate in code; the table has no requirement
  column, so these rows are rejected at harvest and listed in the report rather than wired
  unconditionally.
- **The Wizards' Tower** has no staircase in RS3 (teleport beam, wiki "Wizards' Tower"): nothing
  to wire.
- **Taverley Dungeon return steps**: the 950 map region 11673 carries no Climb-up object near the
  legacy 2884,9798 arrival (only obstacle pipes, doors and a resource-dungeon entrance), so only the
  surface Steps 66991 -> 2885,9795,0 is wired; the way back is not derivable from this cache.
- **Bare `Climb` on a table row** keeps the existing two-option dialogue with the same-tile rule;
  a table-driven choice would need per-option destinations that the legacy data does not carry.
- **Animations**: only the pinned ladder emote 828 is used (name contains "ladder"); the legacy
  827/833/4853 emotes are recorded in the row citations but not played (unverified in 950).
- **Enter/Exit at large**: ~2,059 definitions carry Enter/Exit; only rows with a validated fixed
  other side are wired. The rest remain refused by design.
