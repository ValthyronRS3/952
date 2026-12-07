# Current housing UI and placement protocol (950)

The paired September 2026 client/cache contains the July 2026 housing rework. This implementation uses those interfaces and preview engine, not the revision 910 hotspot/room menu.

## Evidence and reproducibility

Run `python -B tools/generate_950_housing_ui.py` from the project root to independently verify the generated cache pins, UI hooks and native executable spans. Add `--write` only when intentionally regenerating metadata after an audited binding change. Evidence is saved in `protocol-analysis/housing-ui-950-evidence.json`; all current housing scripts are also decoded in `protocol-analysis/housing-scripts-950.txt`.

Paired original WIN64 SHA256: `fc7492548627a4068e88a7a45ba4f0be93004adf246bb4b174b24ae588768b36`.

| Interface | Function | Mount | Native row identity |
|---|---|---|---|
| 1511 | Homestead public list | 1477:735, wrapper732 | component6 child0..19 = frozen estate name |
| 1665 | House / Homestead controls and preview controls | 1477:290, wrapper288 / minigame17 | Buttons22/24/26/28/30/32/37/39 |
| 1512 | Furniture / room building catalog | 1477:640, wrapper638 / HUD overlay | component16 child = DB370 key or DB369 room kind |
| 1516 | Furniture Construction | 1477:726, wrapper724 / large central1047 | component25 child = DB370 key |
| 1518 | Furniture Storage | 1477:726, wrapper724 / large central1047 | component12 child = DB370 key; component18 child = backpack slot |

Homestead1511 publishes string varcs8452..8471 before native script20836 builds the list. Rows are bound to an immutable server name snapshot, with privacy checked again on entry. Search uses the shared native text prompt. Wizard22673 provides creation, nearby invitation/acceptance, permanent-name confirmation, privacy, membership, free plots and leaving. The live estate centre shows varcstrings8434..8439 in controls1665; only crossing plot/owner boundaries refreshes controls.

Storage uses container1004, whose current cache capacity is750. Search, category icons, filters, sorting, details and recipe display run through the native interface scripts. Server IF events admit only identified rows and supported economic options. Storage requests resolve native keys to item IDs; they never treat display order as an inventory slot.

The selected server item/room is session state. Placement opcode128 contains no item identity and cannot create an item or room without that prior admitted selection. The service rechecks owner/build mode, floor, collision, costs, storage and capacity at commit time. Move/removal targets are immutable saved placement IDs, not client-provided loc identities. Withdraw-X is tied to the live storage interface, house revision, item ID and original backpack slot when depositing. Closing the UI cancels it. Withdraw as notes uses native varp160 and scripts8866/1487; only reciprocal cache-certified note links are accepted, and depositing notes always restores their base furniture identity.

## Native mouse placement

* Client opcode128, fixed5: byte(rotation+128), packed coordinate bytes16/24/0/8. Sender `0x1401c3bc0`; descriptor computed from client table base `0x140e942e0` +128*16 = `0x140e94ae0`. The descriptor is runtime-initialized, so its static PE contents are not opcode evidence.
* Server216, fixed14, reader `0x140110030`: LE32 callback script; byte(enabled-128); LE32 minimum coordinate; byte(-rotation); BE32 maximum coordinate.
* Server135, variable byte length, reader `0x140110290`: byte(offsetX+127), byte(offsetY+127+128); object ID bytes8/0/24/16; byte(128-(shape*4+rotation)). Shape bit7 requests an additional transform payload; the writer refuses such shapes.
* Server131, fixed0, reader `0x140142ee0`: clears preview objects.

Callback20787 colors the preview; script20776 installs/removes viewport left-click and wheel-rotation callbacks; script20721 switches the House Controls pane to Place/Rotate/Return to Storage/Cancel. Server12917/12918 hold plot bounds,12919/12920 hover/fixed anchor. Bit61207 is doorway-snapped room placement and must remain0 for free plot placement. Rooms and furniture preview use the same native object-vector rotation engine.

## Tutorial and limitations

61434 is the current quest stage, completed at100. Before completion, native script12957 deliberately filters the furniture catalog to key261, tutorial chair61880/loc138056. The ordinary chair61929 is a different row and must not be substituted. Server tutorial stages are translated by `Native950HousingTutorial.nativeStage` rather than unlocking the full catalog on ownership alone.

Advanced Settings opens the actual Gameplay > Skills & XP > Construction page: DB31 row1296/category3 and row1311/category34, interface365:19. Setting slots12544 and12546..12548 control house locking, storage hiding, continuous placement (native inverted bit61096), and automatic catalogue expansion. Preferences persist in the housing state. Native continuous placement repeats the admitted furniture selection while stored items remain, then retires the preview; every placement still revalidates custody and geometry.

Arrival location is the authored native dropdown at365:19 slot12545, enum14572 House0 / Portal1, gettervarbit1552. This uses **client124 fixed11**, independently traced from sender1401a9e80 and event51 list router1401a91c0: value bytes8/0/24/16, slotBE16, component hashLE32, byte(128-selectedFlag). The notification gate is IF_SETEVENTS **bit24**, not an ordinary option mask. The handler admits selected0/1 only on the live Gameplay page, ignores deselections, and remembers counter teleport_portal. The shared House Teleport service consumes this preference for inside/outside arrival. Ordinary settings pages and unrelated component values cannot change it.

Live Portal-to-House input emitted value1/deselected then value0/selected with the correct mount, and closing/reopening displayed the persisted House setting. The stale immediate display was caused by script2929 rebuilding the page before its new varbit1552 became visible. Arrival acknowledgements now invoke5181(365:19,12545,41743,0,committedValue); its pinned7909 helper selects explicitly without another notification. Both House and Portal acknowledgement arguments are checked, and neither emits the stale full-page redraw. The temporary Settings trace is removed. The Vulkan equivalents of the verified standard sender/router are0x1401a9e40 and0x1401a9180; do not reuse standard RVAs for native diagnostics.

`Native950HousingInput` admits placement then suppresses ordinary world-walk companion packets within that same session input batch. Placement cancels queued movement even when rejected, covering reverse arrival order; Alt-only walking and minimap movement stay enabled. Twelve encrypted placement/walk cases and two actual quest-output checks bring UI acceptance to175 checks. Across separate input batches the current WALK packet cannot perfectly distinguish unrelated ordinary clicks from Alt walking (it transports bit2; Alt is bit1), so this remains a documented boundary.

Room-management uses the existing native options menu; no dedicated modern room-management face was identified during this pass. Theme/floor asset bindings remain separate from the real native construction/storage/building windows. New theme/floor or other advanced controls require validated cache/Wiki bindings before adding them.

House Teleport now includes the cache's last spell row: enum6740 row36 paid14760 and row264 free53305. Both Powers scripts8423/8426 use opcode073d, **i <= 264**, so there are265 dynamic rows. The earlier oracle ignored that inclusive predicate and incorrectly stopped at263. The corrected oracle verifies the comparison itself, and the spell helper reapplies click/drag events after broad Powers row clears.

## Verification

`modern950.Native950HousingWireTest`: 10 literal-fixture and malformed-input tests pass independently of the production encoding helpers. Includes native opcodes, exact14/7/0-byte payloads, coordinate extrema, invalid rotation and transform/offset rejection. The new component-value transport has4 independent literal/malformed tests. The focused native wire, general action decoder, Powers events and Settings lifecycle suite passes52 JUnit tests. The cache binding generator verifies423 assets. `Native950HousingUiAcceptance` passes175 checks with real cache, ISAAC-framed input, server service and native scene: storage/X/notes, selection/preview/place/move/remove, room cost, forged/stale input, full current tutorial, tutorial junk retrieval after completion, native Advanced Settings/checks/dropdown, continuous placement and serialized custody. `Native950HousingCommunityUiAcceptance` passes34 checks covering encrypted wizard text/confirmation, native list/search/visit, privacy changes, prompt cleanup and plot control transitions. Renderer and full economic/instance acceptance are covered by the companion housing service and scene tests. Root live-verified controls/catalogue/storage, the Construction page, and tutorial stages7–11 on h, including Room Shapes, doorway editing and Alfred's quest-complete reward screen. Early stages0–3 were checked on z separately. Final deployed live check passed: House->Portal->House redraws immediately without reopening; an overlapping Square placement is rejected without moving h. The free House Teleport is visible with no rune requirements and its native row264 casts successfully. Tutorial.publish now sends the quest registry state after updating server memory so the client receives61434=100 outside the house. Final full suite:2678 tests,0 failures,0 errors,2 skipped,275 suites.


### Live tutorial category correction

The client deliberately suppresses category changes at native tutorial stages30,40,45: the switch is not an allow-list. Category handler20805 and helper14328 return early for those stages. Thus the server must publish the lesson category. Internal stages9–10 now publish varp12904 with category62 and subcategory127; stages6–8 publish category63. Interface1512:5 observes12904 and runs20744, which copies server varbits61211/61212 to local61226/61227 and redraws the category rail and DB369 room grid. The page is restored correctly when Build Mode reopens. A native click blocked by the tutorial no longer switches only the server's interpretation of the grid.

The isolated regression now verifies both outgoing12904 and20744, reopening, and a blocked All Furniture click before the encrypted Square selection. Live Move op5 was verified on tutorial chair138056 and advanced the lesson; hitting the narrow back slat rather than the chair seat initially returned only Walk Here and was not a menu/loc-op failure.
