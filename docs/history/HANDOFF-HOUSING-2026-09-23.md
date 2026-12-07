# Housing implementation handoff — 23 September 2026

## Checkpoint and live state

Workspace: `<project>`. This implements the **July 2026 housing rework** from current Wiki and the paired950 cache, separately from revision910 hotspot/room mechanics. Read `HOUSING-950.md` for the player guide.

**Final combined build is deployed and live-checked.** Full Gradle suite:2678 tests,0 failures,0 errors,2 skipped,275 suites. Runtime SHA256:`B0802C7919E19DF8FB1B3E47E217F0FCF3B63C45C0BA33F8617A6DE419D33059`. Lobby overrides rebuilt after jar deployment; startup cache preflight passed. Server PID5248 is running; disposable h closed cleanly and Vulkan client PID20240 reopened at login. Consult launcher identity records for current processes, not these historical PIDs.

Live checks by root: native House Controls, catalogue and Furniture Storage render; native mouse chair placement, Move op5, Square room placement and doorway lesson advanced disposable `h` through tutorial stages7–11; Alfred then displayed the quest-complete interface with 1Quest Point,250Construction XP lamp,supplies,painting and housing/teleport access; the native Construction settings page renders cleanly. Disposable `z` independently reached stage3. These are separate live fixtures, not a claim that one character traversed all stages; automated acceptance covers the complete tutorial. Main account `x` was not changed; `950OpenSource` is unchanged. Automated tests use disposable actors and temporary stores.

The solid-green world defect was traced to copied legacy upper-plane terrain with full opaque overlays at ground height. Solo houses now use the actual modern Homestead north plot, preserving each source plane. A second visual defect was traced to loc137494: its mesh is a vertical half-wall, not a floor. DB369.col16, initially mislabeled roof, actually selects a flat room mesh (Square enum12208 -> loc137533). The correction now renders one current room-floor mesh on the room's own plane, using the saved floorStyle key and the stairs variant where applicable. `Room.floorModels` replaces the misleading `roof` name. Scene acceptance passes1450 checks including actual OB3 mesh geometry. Root confirmed the terrain fix live. A subsequent missing-floor defect was traced to shared Region.java: List.remove used WorldTile coordinate-only equality, so replacing a corner wall deleted the whole-room floor at the same tile. The region ledger now removes the exact object identity selected by layer. The new48-check ObjectLayers regression covers every spawn/remove overload, and Scene1450 checks include actual LOC_ADD_CHANGE publication for all room floors. Root has now confirmed the systemic floor fix live. Procedural grass tufts still pierce the floor. The Window model correction is now verified on screen: mode1 uses loc138992 with an actual opening/frame, while mode2 uses solid-wall loc138989. No speculative height or graphics workaround was added. No roof binding is claimed.

## Architecture and integration

Unless stated otherwise, classes are under `Valthyron952/game/com/rs/game/player/client`.

| Area | Owner classes and contract |
|---|---|
| Character custody | `Native950HousingState`: immutable version1 feature33; ownership, tutorial, rooms, furniture placements, storage, access, preferences and service counters. |
| Transactions | `Native950Housing`: owner/build/reach/geometry checks, prepare scene and inventory/coin changes, validate saved revision before commit, deposit/withdraw including reciprocal certified notes, room/furniture edits, access and guests. |
| Tutorial | `Native950HousingTutorial`: Alfred/estate agent, free plot/four junk pieces, current logs/planks/chair, placement/movement/room/door lesson and one-time rewards. Quest370/definition532. |
| Native UI | `Native950HousingUi`:1665 controls,1512 catalogue,1516 Construction,1518 Storage, admitted selections and native mouse preview/rotation. `Native950HousingCommunityUi`: wizard22673,1511 public list/search, guarded prompts and plot-boundary controls. |
| Current cache | `Native950HousingCatalog`, `Native950Construction`:608 furniture definitions,12 room shapes, exact item/loc/shape/footprints, level caps and workbench recipes. |
| Scenes | `Native950Instances`, `Native950HousingScene`, `Native950Homesteads`: private/shared multi-square scenes, same palette for client terrain and collision, prepared generation checks, actual Homestead hub/five contiguous plots, guests and ordinary checkpoint return tiles. |
| Membership | `Native950HomesteadsStore`: atomic checksummed registry for names, members, privacy and plot numbers. Personal layouts remain solely in character state; offline profiles are read-only. |
| Facilities | `Native950HousingFurniture`, `Native950HousingCauldron`, `Native950HousingBurners`, `Native950HousingTravel`; existing potion engine/timers gained stored-dose/renewal support. |
| House Teleport | `Native950HousingTeleport`, `Native950HouseSpellBindings`: one journey for main Magic book, popouts and manual actionbar use, with paid/free unlock, rune/controller checks, inside/outside preference and teleport restrictions. |

Integration includes Session, Interactions, NPC/object/item routing, Settings/InterfaceManager, Powers/OffensiveAbilities/ActionBar, quest registry, startup NPC populations, death/logout and instance cleanup. Do not restore legacy House decoding or independent inventory/storage saves. Client coordinate placement never supplies an authoritative item identity.

## Saves, backup and restart ownership

Launcher character path is `players\modern950\players`. Housing is feature33 in each atomic `.950` profile, alongside inventory, bank, coins, quests and other features. Bounds:750 stored types,25 rooms,500 furniture,128 service counters; housing field32KiB, total feature envelope96KiB. Missing historical housing means unowned/empty. Invalid housing or malformed enclosing feature metadata **fails loading and retains the original profile**.

The full-house test exposed an older swallowed IOException in `Native950SkillProgress`; `Native950FeatureState.decodeSaved` now propagates custody failures. Do not revert this when changing optional-tail compatibility. This guarantee is tested at the housing/feature boundary; it does not claim arbitrary corruption of every historical skill field is now recoverable.

Homestead membership is `players\modern950\homesteads\homesteads950.dat` with `.bak` on replacement. It contains no duplicate furniture layouts. Back up/restore the **whole `players` tree together**, including homesteads and existing economy ledgers. Log characters out, let checkpoints complete, stop the project-owned processes and then snapshot. Never replace live registry/profile files. Instance checkpoints substitute ordinary return coordinates; private-owner departure evacuates guests, while shared scenes survive other occupants.

Pre-housing baseline: `backups/housing-before-20260923-063019` (players, prior runtime jar, settings and client-source). Later complete snapshots: `backups/housing-final-20260923-073311` and `backups/housing-tested-20260923-080632` (the latter includes h after tutorial completion and the prior runtime before final corrections). Main x checksum remains C6248F8E967FC0AE7B8F675DFB29A70BA150459F0999F3CD177EE7B22D969A51. An older runtime may reject larger modern feature blocks: rollback matching runtime **and complete saved-state snapshot**, not just the jar. Use `logs/*.pid.json` and launcher identity checks, not historical PIDs. `HANDOFF-950.md` will contain the final runtime hash/status.

## Cache and protocol facts to preserve

- Native catalogue/storage slots are DB370.col0 furniture keys, not item IDs or displayed order. Rooms use DB369.col0 kind. Container1004 has750 entries. Native search/sort/filter/scroll remain client-authored.
- Client128/fixed5 placement: rotation+128, then packed coordinate bytes16/24/0/8. Prior server selection is required. Server216/fixed14 sets bounds/callback,135/byte-length supplies ghost locs,131/empty clears them. Exact native spans and literal tests are in the UI report.
- Native quest varbit61434 reaches100 only at completion. Earlier stages deliberately filter catalogue/storage to key261, tutorial chair61880; normal chair61929 is distinct. Other deposited items remain saved; post-completion junk withdrawal is tested.
- Advanced Settings is actual Gameplay > Skills & XP > Construction,365:19, DB31 category34. Checkbox slots12544/12546..12548 save lock/hide/continuous/expand; native continuous bit61096 is inverted. Continuous placement reselects only while actual stored copies remain.
- Arrival dropdown slot12545 uses enum14572 House0/Portal1 and varbit1552. Client124/fixed11: selected value bytes8/0/24/16, slotBE16, hashLE32,128-selectedFlag. **IF event bit24**, not an ordinary button option, admits the change. `Native950ComponentValueActions` and Session routing are implemented. Settings checks live Gameplay/mount/value; deselections, foreign slots and late inputs cannot alter counter`teleport_portal`. Immediate acknowledgements use script5181 with explicit committed value rather than script2929, avoiding stale same-batch varbit reads.
- `Native950HousingInput` suppresses ordinary world-walk companion packets after an admitted native128 placement within the same session input batch. Placement also cancels an already queued route, including rejected placements. Alt-only walking (no128) and minimap walking remain enabled. The latest175-check UI acceptance adds12 encrypted placement/walk cases. Across separate network batches, the WALK protocol cannot reliably distinguish unrelated ordinary clicks from Alt walking: it sends input-mask bit2 while Alt is bit1. This remains an explicit boundary of the guard.
- Magic enum6740 row36=paid14760, row264=free53305. Scripts8423/8426 compare `i <=264`: **265 rows**. Previous oracle excluded264 by ignoring the comparison. Corrected `Native950PowersRows`, PowersUi bounds and oracle validate the inclusive predicate; spell masks are reapplied after broad clears.
- House Teleport actionbar data uses existing `(type6,enum row)` in feature18, preserving v1/v2 layouts. Revolution never auto-casts these manual entries. Before unlock: normal book/Magic40/one air-earth-law/30XP. After Construction50 + tutorial: all books/no runes/0XP/GCD-independent.
- Public list1511 publishes strings8452..8471 before script20836. Selection resolves a frozen name snapshot and rechecks privacy. Centre strings8434..8439 and scene-owner/Construction counts update when crossing plot boundaries, not on steady per-tick rebuilds.

## Sources and generated evidence

Read:

- `Valthyron952/reports/housing-current-rules-2026-09-23.md` — current Wiki/cache rules, facilities, recipes, persistence and spell bindings.
- `Valthyron952/reports/housing-ui-950-bindings.md` — interfaces, script hooks, native placement/dropdown protocol and tests.
- `Valthyron952/reports/housing-instances-2026-09-23.md` — terrain, room meshes, Homesteads, lifecycle and teleports; check its final floor-fix update.

Wiki snapshots/revision metadata: `temp/housing2026/wiki/manifest.json` plus `.wikitext` files. Main references: [Player-owned house](https://runescape.wiki/w/Player-owned_house), [Build mode](https://runescape.wiki/w/Build_mode), [tutorial](https://runescape.wiki/w/There%27s_No_Place_Like_Home...), [Homestead](https://runescape.wiki/w/Homestead), [Furniture storage](https://runescape.wiki/w/Furniture_storage), [House Teleport](https://runescape.wiki/w/House_Teleport). Specialist sources and coordinates are in the rules report.

Resources under `Valthyron952/resources/native950`:

- `housing-furniture-950.tsv`, `housing-rooms-950.tsv`, `housing-catalog-950.properties`:608 furniture/12 shapes/1836 pins. Strict raw DB decoder handles newer column type209 that the old general DBRow reader silently misses.
- `housing-ui-950.properties`:423 pins. Oracle `tools/generate_950_housing_ui.py`; JSON `protocol-analysis/housing-ui-950-evidence.json`; decoded `housing-scripts-950.txt`.
- `housing-facilities-950.properties`, `housing-nexus-950.tsv`:160 facility pins/destinations.
- `housing-entrances-950.properties`: verified portal/NPC/quest bindings.
- Powers oracle `Valthyron952/tools/powers_row_slots.py` and `reports/r5-abardrag-round2-powers-slot-derivation.txt`.

Audited original950 WIN64 SHA256: `fc7492548627a4068e88a7a45ba4f0be93004adf246bb4b174b24ae588768b36`. Do not regenerate pins merely to suppress changed definitions; re-audit them.

## Validation checkpoint

Suites overlap: **do not sum these into a unique total**. Final combined Gradle result:2678 tests,0 failures,0 errors,2 skipped across275 suites.

| Coverage | Latest passing result |
|---|---:|
| UI/tutorial/storage/X/notes/placement/preferences/dropdown/custody |175 checks |
| Homestead wizard/list/search/privacy/plot controls |34 checks |
| Native128/preview/124 fixtures, Actions, Powers events, Settings lifecycle |52 JUnit |
| Housing UI generator |423 pins |
| Scene/current assets/terrain/actual floor meshes and actual object publication |1450 checks |
| Shared Region object-layer replacement/removal |48 real-cache checks |
| Existing native instance transport regression |31 checks /1164 encrypted frames /2 semantic actions |
| Shared housing instance regression |27 checks |
| Full-footprint geometry |23 checks |
| Homestead multi-square/offline-owner/registry |49 checks |
| House Teleport inside/outside and guards |26 checks |
| Retained encrypted instance regression |31 checks/1154 frames |
| Cauldron actual-cache acceptance |19 checks |
| Nexus/jewellery/burner/altar travel |23 checks |
| Facilities/formulas |25 JUnit |
| Retained potion regression |78 checks |
| Full atomic profile/corruption regressions |75 JUnit, including10 new housing-save tests |
| Main book/popout/actionbar bindings |47 checks/27 encrypted inputs |
| Existing offensive/events regressions |40 JUnit |

Popout tests include op1 cast, op2 ignored and a controller replacing the mount during authorization. Save test max fixture:750 stored types/25 rooms/500 placements/128 counters;21,923-byte house,89,156-byte feature envelope,96,029-byte profile; two atomic writes round-trip. Correctly checksummed corrupt housing/envelope fixtures cannot silently lose custody or overwrite the original.

Facilities/save/bar evidence is under `temp/housing2026/*-acceptance.txt`, `*-regression.txt`, `*-junit.txt`. Instance reports are under `Valthyron952/reports`. Tool-only acceptance sources under `Valthyron952/tools` require isolated javac; game acceptance classes are built with main output. All use disposable characters/stores.

### Live tutorial category correction

Native20805/14328 intentionally block category clicks during tutorial stages30/40/45. The server had always initialized All Furniture, leaving the room lesson visually stuck on the chair even though its server category flag changed. HousingUi now publishes Room Shapes62 in12904 for internal stages9–10 and All Furniture63 for6–8, using1512:5/20744 to refresh the grid and restoring the proper category when Build Mode reopens. Native blocked clicks cannot desynchronize server selection type from the displayed rows. The UI acceptance175 includes emitted var/redraw checks. Root has now selected native Room Shapes, placed a Square room, and completed the doorway lesson live. Root then completed Alfred's dialogue and verified the native quest-complete rewards screen; h is now stage11.

## Build and launch reproduction

From the project root, stop the current server before deploying:

```powershell
.\Build-Valthyron952.ps1 -Tasks @('test','jar','writeRuntimeClasspath') -Deploy
.\Build-950Lobby.ps1
.\Start-950Server.ps1 -Valthyron
.\Start-950Client.ps1 -Vulkan
```

The offline wrapper builds with JDK8; the server uses configured JDK25. Lobby overrides compile **after** deploying the engine jar. `writeRuntimeClasspath` is verified in build.gradle. Full content is enabled by the launcher. Startup cache preflight must pass. Use `.\Stop-950Test.ps1` for identity-checked project processes; never blanket-kill Java/client processes. Logs: `logs/server.out.log`, `server.err.log`, `cache-preflight.log`, `build-valthyron952.log`, `*.pid.json`.

Read-only audit and disposable acceptance:

```powershell
& 'C:\Users\developer\Desktop\AstraNXT\.venv\Scripts\python.exe' -B tools/generate_950_housing_ui.py
& 'C:\Users\developer\Desktop\AstraNXT\.venv\Scripts\python.exe' -B Valthyron952/tools/powers_row_slots.py
$housingCp = 'Valthyron952/resources;' + (Get-Content Valthyron952/build/runtime-classpath.txt -Raw).Trim()
& 'C:\Program Files\Eclipse Adoptium\jdk-8.0.472.8-hotspot\bin\java.exe' -Xmx2g -cp $housingCp com.rs.game.player.client.Native950HousingUiAcceptance "$PWD\cache"
```

Other main classes taking the cache argument: `Native950HousingCommunityUiAcceptance`, `Native950HousingSceneAcceptance`, `Native950HousingGeometryAcceptance`, `Native950HomesteadsAcceptance`, `Native950HousingTeleportAcceptance`, `Native950HouseSpellBindingsAcceptance`. Do not run Gradle clean/full compile concurrently with targeted compiles/tests that consume its classes.

In game: `;;tele 2952 3228` reaches Alfred; `;;nxt house`, `;;nxt house build`, `;;nxt house leave`, `;;nxt house status` are diagnostic entry points, not tutorial/ownership grants. Prefer the normal tutorial end-to-end. `Valthyron952/tools/instancing/HousingFixtureAccount.java` exists for disposable live fixtures; inspect its name guards and never target `x`.

## Remaining live checks and fidelity limits

1. Room-floor, Region layer-identity and Window doorway fixes are live-verified on the final build. Two rooms and the placed chair survived restart; actual window opening/frame renders correctly. Procedural grass tufts remain visible through floors. Continue checking rotations, diagonal trim, stairs and upper floors; collision tests alone missed the original opaque canopy.
2. Tutorial stages7–11 are live-verified on disposable h, including native placement/Move, Square room, doorway lesson and Alfred's quest-complete rewards screen. Early stages0–3 were separately verified on z; automated acceptance covers the whole tutorial. Continue checking filters, wheel rotation, repeat placement, storage hide/expand, Deposit/Withdraw-X/notes.
3. Final live checks passed: main Magic book displays the unlocked green House Teleport with no rune requirements, and native row264 casts successfully into h's restored house. Tutorial.publish now calls QuestRegistry.sendState after server-memory updates; previously61434=100 was never sent on completion outside the house. Immediate Arrival changes House->Portal->House display correctly without reopening. Script5181/7909 receives the committed value, avoiding stale script2929 rebuilds. An overlapping Square preview was rejected with "That room would overlap another room" and h remained at96,90,0 after several ticks; the same-batch placement/walk guard is live-verified. Popout/actionbar variants and saved slots have automated coverage; further manual checks remain useful.
4. Live-test two-member named Homestead/public search/privacy/neighbouring plots/owner logout/guest return. Automated registry, scene and UI coverage passes; the complete multiplayer UI flow has not been manually traversed.
5. Specialist furniture is intentionally partial: repair benches, costume/pet/trophy storage, lecterns, crystal of power, spirit trees/fairy rings, War cooldown reset and some unlock effects are not implemented. Several nexus achievement/minigame gates refuse before charging. Two jewellery arrivals remain withheld pending verified coordinates; refer to the rules report.
6. Cosmetic wall/floor theme mapping remains unverified. Do not infer matching materials from a single mesh enum or charge for an invented cosmetic swap. Room editing uses the existing native options dialogue; no dedicated room-editor interface was verified.
7. Burners use fixed130-second minimum duration and same-plot/same-floor proximity capped at two as explicit approximations. Exact random lifetime/proximity and incense-cauldron duration extension need refinement. Cross-owner burner/cauldron custody is deferred; offline facilities requiring live owner mutation refuse.
8. Homestead invitations use a five-minute local expiry because Wiki establishes limited time without a precise duration. Membership and plot swaps become visible when the shared scene unloads, retaining scene identity for occupants.

This is a substantial first implementation, not complete retail parity. Keep the explicit unsupported facilities and pending live rendering checks visible in the final status.
