# Modern housing scenes and homesteads — 23 September 2026

## Implemented

- Native950Instances now owns private and shared multi-square instances. The same chunk palette drives client rebuilds and server collision; prepared sibling RegionMaps never clip into published world regions. Private-owner exit/logout evacuates guests; shared homesteads persist while any visitor remains. Checkpoints always substitute an ordinary return tile. Prepared transactions reject replaced scene generations before custody changes.
- Native950HousingScene renders exact current DB369 room masks, walls, door modes, floor geometry, stairs and floor-mesh data, and current furniture loc IDs/shapes. Catalog geometry is rotated in the same clockwise convention as dynamic maps. Authored furniture identity is revalidated against the actual live WorldObject, including lit burner transforms.
- Modern shared homestead source: world base3968,2048, size192x192 (nine map squares). Five contiguous48x48 plot origins are4056,2184;4104,2120;4056,2056;3992,2080;3984,2144. The real hub, portal, paths and surrounding landscape are copied from this cache. All five plots are reachable on foot; entering a neighboring plot does not teleport the player.
- Durable, checksummed atomic homestead membership registry in a sibling `homesteads` directory of OPENNXT_PLAYER_SAVE_PATH. Five-member cap, invitations, permanent unique name, privacy/public visiting, founder succession, unassigned-plot swaps and free membership departure. Personal furniture/rooms remain solely in the character housing state; offline profiles are read-only, never edited or replaced by proxy players. Offline room rendering and owner Construction-derived limits work.
- House Teleport service: current paid14760 and free53305 contracts, three-tick channel, rune and controller revalidation before scene publication, emergency combat casting, teleblock/Wilderness restrictions and portal checkpoint. Root owns final spellbook/action-bar adapter work.
- Main Housing geometry now tests full room/furniture footprints. Removing rooms stores intersecting furniture even if its anchor is outside; moving spanning furniture is refused before mutation; upper-floor support uses full masks; edit-time unsupported occupants relocate safely to the entry.

## Live renderer defect and fix

The original solo test used repeated old POH source chunk241,632 and copied plane1 into every upper destination plane. A read-only terrain probe proved plane1 has overlay276 on all64 tiles at explicitheight30, exactly the ground height; planes2/3 likewise contain full overlays275/277. Collision alone did not reveal these opaque rendering surfaces. The live client showed a fully green scene.

Solo houses now copy the actual modern north Homestead plot, contiguous source chunks507,273 through512,278, preserving each actual source plane. This terrain is ground underlay462 with height53, and its upper planes have no painted terrain. A regression decodes source terrain and rejects upper-plane overlays/underlays. The parent agent confirmed the modern terrain fix in the live client: world and character render normally.

Clearing actual plot locs exposed a separate legacy Region.spawnObject behavior: any removal marker at the same anchor restored that original instead of spawning the new requested loc. Native950InstanceRegion.spawnPreparedReplacement removes that undo marker before installing a new object. Housing overlays use this scoped method; unrelated ordinary world spawning is unchanged.

## Floor renderer correction

A second live check showed parallel low walls inside each room. Loc137494 supports shape22 but is a vertical half-wall, not a floor: OB3 model144816 has bounds X[-257,-176], Y[1,565], Z[-256,256]. Shape22 alone was insufficient evidence. The DB369 column16 was also initially mislabeled as roof; its enum actually selects a whole-room floor (Square enum12208 style0 selects loc137533/model145075, flat Y[-2,0], 8x8 horizontal extent).

Each room now places exactly one current-cache floor mesh at its own occupied plane and the DB-provided anchor, with the separate staircase-opening variant when selected. The erroneous per-tile half-walls and duplicate elevated flat floor were removed. Catalog and probe terminology use floorModels. All12 room shapes �4 rotations prove that the actual primary OB3 mesh bounds, loc centering and native clockwise rotation agree with the room footprint. No separate roof binding is claimed.

## Co-located object layer fix

The live client subsequently showed bare grass despite the correct floor loc. This was not a graphics preference or a missing material: loc 137533 references material 11133, whose diffuse texture 19013 is brown wood. The floor was actually deleted before publication. WorldObject inherits WorldTile.equals, which compares only coordinates. Region.spawnObject selected the old wall correctly by its layer, but List.remove(oldWall) then removed the first coordinate-equal record: the floor. The old wall also remained in the ledger.

All Region spawn/removal overloads now remove the exact identity already selected by tile, plane, and layer. Original-object removal markers use the same rule, including the prepared instance replacement helper. This is a systemic object-ledger correction, not a floor-specific workaround. A new 48-check real-cache acceptance covers co-located walls, decorations, furniture, and floors through all overloads. Every room shape now also checks that its floor survives preparation, is authoritative in its layer, and produces the actual LOC_ADD_CHANGE payload. The parent confirmed the final fix live: wood flooring is visible, furniture persists, and duplicate wall records are gone.

## Doorway appearance correction

Cache mesh inspection proved the semantic Window and Solid wall modes were bound in reverse. Loc 138989 has model 144914, a solid full-height rectangle. Loc 138992 has model 144915 with the window aperture, plus model 144701 for the window detail. The scene now maps saved mode 1 (Window) to 138992 and saved mode 2 (Solid wall) to 138989. A regression tests actual facade triangles at eye height and at the side jamb; it does not rely only on loc names or internal consistency.

## Verification

Latest isolated current-cache acceptance results:

- Housing scene:1450 checks (all12 room shapes ×4 rotations, actual upper-plane terrain, contiguous palette plane identity, exactly one native floor mesh per room, actual OB3 flatness and rotated model bounds matching all12 room footprints, all608 furniture bindings, door mode clipping, native previews, Alfred lifecycle and stale preparations).
- Housing geometry:23 checks (full-footprint custody/support, clockwise movement, tutorial ground-floor rule, owner and guest relocation).
- Homesteads:49 checks (five plots reachable on foot, invitations/privacy/naming, live members, saved offline plots and level, stale preparations, checksums, lifecycle and instance release isolation).
- House Teleport:26 checks before final route adapters (real action ticks, exact rune bill, free spell on alternate book, controller re-entry, combat, teleblock/Wilderness, homestead and return portal, paid/free exterior preference, inside-to-exterior cleanup).
- Object layers:48 checks across every Region spawn/removal overload.
- Shared housing instance lifecycle:27 checks.
- Existing native instance encrypted acceptance:31 checks,1164 encrypted frames and two encrypted actions after the multi-square infrastructure change.

These fixtures create disposable actors and isolated temporary profile/registry files; they do not modify live character profiles. Parent runs the final full build and live checks.

## Explicit remaining fidelity limits

- Some procedural grass detail from the copied natural plot still protrudes through the ground-floor mesh in the live client. The correct wood floor and cache-provided height remain intact. No verified per-room terrain-detail suppression mechanism has been identified; no global graphics change or guessed floor elevation is applied.

- Wall/floor material styles beyond the default lack a verified current-cache label-to-loc mapping. No guessed cosmetic charges or fallback mappings were introduced.
- Detailed diagonal corner trim appearance needs live comparison; exact masks and diagonal wall geometry are present.
- Five-minute invitation expiry is a documented local policy because the available current Wiki says limited time without an exact interval.
- New membership and plot swaps take effect when the shared scene next unloads, preserving live-scene identity for remaining guests.
- Offline homes are rendered from read-only saves. Facilities requiring mutation of an offline owner's state must refuse until that owner is online; no unsaved fake Player is created.
