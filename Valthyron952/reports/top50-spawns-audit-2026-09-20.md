# TOP50 stream "spawns" (#14 World item spawns, #15 quest ingredients / egg chain) - audit, 2026-09-20

Worktree `temp/top50/wt/spawns`, branch `top50/spawns`, baseline `e92f813`. Paths are project-relative to the
Valthyron952 source subset unless stated.

## 1. What exists at the baseline

| Piece | State |
|---|---|
| `data/items/worldSpawns.json` | 1,007 rows `{itemId,x,y,plane}`, 192 distinct item ids, 178 regions (harvested from the wiki's `{{ItemSpawnLine}}` blocks, 950-name-resolved under `temp/skills4/npcpass/probes/items/`). No name column. |
| `game/com/rs/game/player/client/Native950WorldSpawns.java` | Loads the file, buckets rows by region, `populateRegion(regionId)` drops one `World.permanentlyAddGroundItem` per row once per JVM (`seeded` set). |
| `tools/npcplace/WorldSpawnsProbe.java` | The ONLY caller of `populateRegion` (audit finding #2). |
| `Native950World.drainSpawnRegions()` (line 668) | Calls 15 populators per announced region; `Native950WorldSpawns` is not among them. |
| `Native950QuestIngredients`, `Native950IngredientGuides`, `Native950CooksAssistant` | Cow milking (objects 137442/137443), wheat (15506), hopper/controls/flour bin, Millie/Gillie, the Cook's dialogue and rewards - all acceptance-tested with encrypted inputs, but the egg is always `f.give(EGG)`. |

`Native950WorldSpawnsDrainRegression` (this branch) reproduces the gap against the baseline classes:
`FAIL: region drain produced no native floor items for region 12851 (native eggs at wiki tiles: 0/3, region pile size 0)`.

## 2. Defects found by tracing the native ground-item path

1. **Unwired population** (the audited gap): `drainSpawnRegions` never calls `Native950WorldSpawns.populateRegion`.
2. **A legacy insertion is invisible AND unpickable natively even if it were wired.** `Native950GroundItemsView.publish`
   skips any `FloorItem` with `!item.isNative950()`, and `Native950GroundPickup.take` refuses it too.
   `World.permanentlyAddGroundItem` builds `new FloorItem(item, tile, null, false, false)`; with a null owner the
   `native950` flag stays false (only `FloorItem.markNative950()` sets it, as `World` does for native fire ashes at
   line 1708). The legacy `player.getPackets().sendGroundItem` broadcast inside `permanentlyAddGroundItem` is a
   `noop` in `Native950PacketDispatcher` (line 832) by design: the session's `Native950GroundItemsView.refresh`
   republishes Region storage once per tick after all mutations (`Native950Session.tickFrame`, line 302).
   So the fix is in the world layer: mark each spawn native and public (`setPublicTransferAllowed(true)` - a world
   spawn has no owner, and the wiki's definition is "free for any player to take") - no new packet.
3. **No respawn.** `permanentlyAddGroundItem` makes a type-0 floor item; after a native pickup
   `Native950GroundPickup.take` removes the identity from the Region pile and nothing re-adds it. The engine's only
   respawning kind is the deprecated `addGroundItemForever` (type 2), whose pickup path re-adds after
   `WorldTasksManager.schedule(..., 100)` = 100 ticks = 60 s (`World.java` ~2049/2086/2137); the `FloorItem` comment
   says "reappears 30sec" but the code schedules 100 ticks. The native pickup does not run that legacy branch.
   The wiki ("Item spawns"): "an exact location at which a specific item appears at regular intervals ... The rate
   at which an item reappears is dependent on the item"; no per-item number is published for eggs. Decision: keep
   the engine's 100-tick timer for every spawn and state it.
4. **290 of 1,007 rows sit on tiles that are not walkable** (probe `WorldSpawnsAuditProbe`, masks from the real 950
   collision maps): 115 on solid objects (tables, crates, drawers, counters), 88 on floor-decoration/blocked floor,
   and 87 whose region has no decoded collision at all (`getMask == -1`: 22 void map squares with both index-5 world
   files absent, which `Region.loadNative950RegionMap` fills with -1 at stage 2; all in x 4106-4446 / y 3118-3494 -
   Anachronia; e.g. Tali's mattock, Kaleb's journals). Among the blocked-but-mapped rows are the roadmap's own
   flagship item, **Bronze dagger 1205 at 3213,3216 plane 1 on Sigmund's drawers** (wiki "Bronze dagger": "In
   Sigmund's room on the second floor of Lumbridge Castle"), and **Empty pot 1931 at 3167,3310 on the mill table**
   (wiki "Cook's Assistant": "An empty pot can be found on the table on the ground floor of the Mill"). The native
   Take route (`Native950Interactions.groundItem`) routes with `findAlternative=false` and `take()` requires
   `player.matches(tile)`, so those items would be shown but never takeable ("You cannot reach that item").
5. **Region lifecycle**: `Region.unloadMap()` nulls `objects`/`map` but keeps `groundItems`; `World.regions` is never
   cleared; `Native950World.clearNativeNpcs()` re-arms announcements (`Region.rearmNative950Spawns`) so every region
   is re-announced on the next login. Therefore a per-JVM `seeded` set is the correct idempotency key (re-seeding on
   re-announcement would duplicate the pile), and no reload path drops the items. `MapBuilder` has a commented-out
   `groundItems.clear()` only.
6. **Data validation**: all 192 ids decode with a real name (`Native950CacheItems.entry`), no duplicate rows, planes
   0-3, but nothing verifies identity at runtime (no pin file) and nothing excludes a bad row without throwing.

## 3. Missing content the framework can support (implemented in this stream)

- Wire `Native950WorldSpawns.populateRegion` into `drainSpawnRegions` and `Native950WorldSpawns.worldTick` into
  `Native950World.worldTick` (two one-line hooks on the world thread).
- Native/public stamping of every spawn; per-row cache identity (SHA-256 pins for all 192 ids in
  `resources/native950/world-spawns-950.properties`), structural validation at load, collision-availability check
  at seed time; excluded rows logged with counts, never thrown.
- Respawn 100 ticks after the pile no longer holds the item (identity poll each world tick), through the same
  placement path, idempotent across re-announcement.
- Adjacent Take for items on non-walkable tiles (tables, drawers, floor decoration): route with the engine's own
  alternative-route finder, accept a final tile within one step that has no wall between it and the item, and
  mirror the same rule in `Native950GroundPickup.take`. Ordinary (walkable) tiles keep the exact-tile rule, so
  player drops and NPC drops are unchanged.
- Proof: `Native950WorldSpawnsAcceptance` (real region entry through the spawn listener and real world ticks,
  decoded OBJ_ADD/OBJ_DEL frames, encrypted OPOBJ3 Take, replayed/stale Take, full backpack, second viewer,
  respawn cadence with both direct ticks and the live world thread, leave/return and re-announce without
  duplicates, thread confinement, the Lumbridge dagger adjacent pickup) and the whole natural Cook's Assistant
  chain from an empty backpack: bucket spawn -> real dairy cow -> egg spawn -> real wheat -> hopper/controls ->
  empty-pot spawn on the mill table -> flour bin -> Cook -> quest complete.

## 4. Out of reach / deliberately not built

- The 87 Anachronia rows: their regions have no decoded collision map in this engine (`getMask == -1`), so neither
  walking nor routing exists there; they are excluded with a logged reason, not seeded blind.
- Per-item respawn rates: the wiki gives no numbers for these items; one engine timer (100 ticks) is kept and named.
- The Zanaris egg spawns (2450,4473 / 2454,4473, "Lost City" requirement) are absent from the harvested file
  (the harvest kept `mapID=28` surface lines only); not added by hand - the file's provenance is the harvest.
- Membership/quest requirements on spawn lines (e.g. Entrana "no combat equipment") are not enforced: this world
  has no membership gate and the requirement text is free-form.
- Loot beams, "Light" on spawned logs, and ownership timers do not apply: spawns are public from the first frame.
