# Current housing rules and implementation evidence - 23 September 2026

## Source baseline

The live rework shipped **13 July 2026**, alongside 120 Construction. Public search results still exposed March articles describing an upcoming release; those are not the implementation specification. Current RuneScape Wiki pages were fetched through its public parse API, preserving wikitext, revision and timestamp. The paired game cache is revision950 from September2026. Wiki changes after that cache date must not be mistaken for cache-supported UI/content.

Snapshot folder: `../temp/housing2026/wiki/`; revision manifest: `manifest.json`. Key revisions: Player-owned house37182554 (2026-09-21), Build mode37182811 (2026-09-22), Homestead37182938 (2026-09-22), Furniture storage37173576 (2026-09-08), Furniture workbench37174022 (2026-09-09). Later targeted snapshots also cover facilities, tutorial transcripts and House Teleport.

Primary references: [Player-owned house](https://runescape.wiki/w/Player-owned_house), [2026 Construction update](https://runescape.wiki/w/2026_Construction_update), [release announcement](https://runescape.wiki/w/Update:Player_Owned_Housing_Rework_Out_Now!), [Build mode](https://runescape.wiki/w/Build_mode), [Furniture](https://runescape.wiki/w/Furniture), [Furniture storage](https://runescape.wiki/w/Furniture_storage), [Furniture workbench](https://runescape.wiki/w/Furniture_workbench), [Homestead](https://runescape.wiki/w/Homestead).

## Reworked rules to preserve

Acquisition follows There's No Place Like Home..., with Alfred Stonemason and the Rimmington housing facilities. The tutorial must progress through actual cleanup/building/crafting/placement actions. Historical 1,000-coin house-purchase and legacy hotspot tutorials are not the current acquisition flow. Tutorial-specific logs/planks/chair and reward data were checked against the current transcript and cache; root owns `Native950HousingTutorial`.

A personal plot is48x48tiles. Rooms have freely selectable native shapes and positions; furniture is crafted at a furniture workbench, stored and freely placed inside/outside according to its placement restrictions. Removing/moving furniture returns or preserves the item; repeated expensive construction/destruction is no longer the core training loop. Old fixed room functions/hotspots, basements/dungeons and hired servants should not be presented as supported by this rework. Old layouts were not preserved on retail; converted furniture moved to storage.

Room caps at Construction1/30/60/90/120 are5/10/15/20/25. Furniture caps at1/20/35/50/65/80/95/110/115 are25/50/75/100/150/200/300/400/500. Floors unlock at1/30/70. The Wiki marks the starting room cap as needing in-game confirmation. Room coin costs are not refunded. Separate rooms require a two-tile gap. Stairs generate a corresponding upper room and charge for it when needed. Second-floor rooms require a matching supporting room; first-floor rooms can use beams. Upper exterior doorways cannot remain open. [Build mode](https://runescape.wiki/w/Build_mode#Build_limits).

Homesteads join up to five players' plots into a shared space. Members can freely walk between homes and use eligible facilities. Joining/leaving must preserve each owner's personal house. Public homesteads allow visitors. This is an actual shared estate, not just a menu that switches unrelated instances. Root/scene agent own durable membership, physical layout, privacy, invites and scene transitions. [Homestead](https://runescape.wiki/w/Homestead).

## Paired-cache catalog and UI evidence

`Native950HousingCatalog` exports608 furniture definitions and12 room shapes, verified against1,836 raw DB/item/loc SHA-256 pins. Resources: `native950/housing-furniture-950.tsv`, `housing-rooms-950.tsv`, `housing-catalog-950.properties`; exporter: `tools/Native950HousingCatalogProbe.java`. No legacy910 room layout IDs are transplanted.

Furniture preserves native key, inventory item, loc, shape/layer, footprint, category/subcategory, grouping limit, recipe level, outdoors-only flag and tutorial marker. DB room geometry: c14 inclusive floor rectangles; c9 wall segments; c10 diagonals; c11/12/13 corners; c15 doorways; c16 room-floor model enums; c17 stairs. Rotation follows DynamicRegion's clockwise transform. The room coordinate frame can exceed occupied tiles, such as a narrow central hallway. The existing construction recipe pass maps594 of597 craftable records to placed furniture; pedestal items63494/63496/63498 lacked a verified placement binding and were not guessed.

Native UI includes1512 build catalog,1516 workbench,1518 storage,1665 controls and1511 homestead list. UI/storage agent owns those routes and their tests. No dedicated house-style/floor-style interface was found after all decoded interfaces and21,098 client scripts were scanned; theme selection must use verified native controls or explicit server choices, not a fabricated client interface ID.

The live floor investigation corrected a mistaken initial interpretation of c16 as roof enums: square enum12208/style0 resolves loc137533/model145075, a flat8x8 mesh with Y[-2,0]. The earlier assumed tile loc137494/model144816 is a vertical half-wall and must not be used as flooring. Scene agent owns the corrected rendering. Cosmetic wall-style mapping remains unverified; a floor enum cannot be claimed to change wall materials. Exhaustive structure0..61999, enum and DB scans did not establish a separate wall-style map.

## Furniture services implemented

`Native950HousingFurniture` validates the actual placed object/owner before service access. Placed construction workbenches open the native construction interface. Cooking ranges use the existing Cooking flow; sinks fill vials; larders provide their supported foods. Ordinary and god altars restore Prayer; the small obelisk restores Summoning, and Altar of War restores both and heals the familiar. Altar of War cooldown reset and crystal of power are not implemented. Bone offering uses the current altar multiplier and reevaluates burner eligibility for each offer rather than retaining an expired bonus. [Altar furniture](https://runescape.wiki/w/Altar_(furniture)), [Altars](https://runescape.wiki/w/Altars).

`Native950HousingCauldron` implements saved per-placement potion identity/doses, maximum250doses and the placement cap of five cauldrons. Basic/bubbling/arcane duration limits are12/30/60minutes. It resolves noted/unnoted dose chains through current Herblore data, consumes only the actual supplied doses and returns full noted bottles plus a partial remainder when emptied. Ten overload doses can supply60minutes. Filled cauldrons refuse removal, preventing hidden/orphaned stock. Saved timers support up to62minutes for later incense integration; continuous potion renewal uses the underlying six-minute cycle.27 effect families are admitted from39 recognized families where the engine has an actual effect implementation. Unsupported juju/aggression effects explicitly refuse. Guest drinking/filling is owner-only until a durable two-character custody transaction exists; no finite owner stock is silently debited by an unsaved guest mutation. Lantadyme-incense duration extension remains unimplemented. [Potion cauldron](https://runescape.wiki/w/Potion_cauldron), [Arcane potion cauldron](https://runescape.wiki/w/Arcane_potion_cauldron).

`Native950HousingTravel` implements portal nexus configuration and jewellery boxes using160 facility pins plus43 destination rows in `native950/housing-nexus-950.tsv` and `housing-facilities-950.properties`. Nexus attunement costs1,000 casts of the destination spell, permanently unlocks that destination until explicitly removed, and removal warns that rune costs are forfeited. Alternative destinations share their relevant paid unlock; the two paid Varrock variants permit the third without a second duplicate payment. Destination ordering and the default destination are persisted through the server-backed configuration menu. Quest gates use current quest definitions. Unsupported achievement/Livid/Mazcab/Anachronia requirements refuse before charging; Marigold Farm's unverified alternate arrival is also blocked. [Portal nexus](https://runescape.wiki/w/Portal_nexus).

Jewellery tiers contain16/30/40 destinations with inherited lower-tier entries. All40 menu entries exist,39 have sourced map coordinates. Tarn's Lair explicitly refuses because its Wiki coordinates are local to an unverified instance. Current quest requirements, Wilderness confirmation and per-visitor saved last destination are enforced. A bounded two-tile free-ground search handles blocked map pins; the actual-cache Het's Oasis test required this. The other38 accepted destinations have not all been traversed on-screen. [Jewellery box](https://runescape.wiki/w/Jewellery_box).

`Native950HousingBurners` consumes clean marrentill and requires tinderbox590 (toolbelt allowed), switches the real object to its lit loc, saves expiry and clears the visual on expiry. Each active burner adds50percentage points, at most two; gilded plus two gives350%totalXP. Prayer cape/hooded cape substitutes for lighting. Current pages establish a minimum130second lifetime but did not establish the reworked proximity rule or full random duration. The implementation therefore uses an explicit conservative fixed130second lifetime, counting up to two on the same plot/floor. Exact randomized duration/proximity and immediate extinguishing when the last visitor leaves remain refinements. Guest lighting is deferred until two-character material/state custody is atomic. Expired/removed counters are bounded/cleaned; an expired visible burner never grants an XP bonus. [Incense burners](https://runescape.wiki/w/Incense_burners_(furniture)), [Gilded altar](https://runescape.wiki/w/Gilded_altar).

Other visible furniture must not claim a functional gameplay service when no implementation exists. Storage is distinct from furniture placement storage; costume storage, pet/menagerie, achievement displays and ornamental features require their own verified behavior if not covered by root's service implementation. Consult the final project handoff for the consolidated remaining list.

## House Teleport and native input routing

Before Construction50 plus tutorial completion, the normal-book spell requires Magic40 and one air, earth and law rune, awarding30MagicXP. After the unlock it is free, Magic1, works on all spellbooks, awards noXP and is usable during ability GCD. [House Teleport](https://runescape.wiki/w/House_Teleport).

Root's `Native950HousingTeleport` prepares the destination before rune custody, checks house/scene revision again before commit and uses the existing three-tick teleport journey. Paid struct14760 and free53305 both enter the owner's personal plot or homestead. Combat is allowed; teleblock and Wilderness above20 still prohibit the cast. Logout checkpoints return to the ordinary outside house portal.

`Native950HouseSpellBindings` verifies Magic enum6740 rows36/264 against those structures. It connects main Powers1459:1, all Magic HUD surfaces1461/1884/1885/1887/1886 and manual action-bar clicks/hotkeys. Both rows retain native op1 plus drag-source masks after broad UI initialization clears, including the scripts' inclusive final row264. Popout op2 does not cast. Mounted-source and callback/channel/controller identity are rechecked before starting the shared journey.

Action bars retain their existing `(type6, enum row)` representation and feature18 version1/version2 formats. The save version is unchanged; unrelated unknown rows remain invalid. These spells are intentionally absent from `Native950AbilityBook`, so Revolution cannot cast them and cooldown overlays remain clear. A real combat regression verifies Revolution skips a first-slot House Teleport and queues the following Punish ability.

## Durable character-save regression

`tests/modern947/Native950HousingSaveTest.java` exercises the real atomic `.950` writer/reader with750 storage entries,25 rooms,500 furniture placements and128 service counters with64-character keys, alongside charged inventory,600 bank slots, equipment, skills, money pouch, quest state, notes, death escrow, music and64KiB unknown future feature data. Capacities measured: house21,923bytes, feature extension89,156bytes, skill progress90,261bytes, whole character96,029bytes. Two writes after reload are byte-identical.

This exposed a genuine fail-open path: `Native950FeatureState` rejected bad housing but `Native950SkillProgress` swallowed the IOException and could discard the entire feature extension. `Native950FeatureState.CustodyException` and its strict `decodeSaved` path now reject malformed/truncated feature metadata, unsupported envelope version, duplicate tags, impossible lengths and housing corruption. SkillProgress propagates that custody exception; older absent extensions and documented non-economic legacy recovery remain readable. Nine corruption scenarios verify load failure and protective-save failure without changing a byte of the original recoverable file. The existing permissive standalone feature decoder remains available for its historical non-economic callers.

## Verification and evidence paths

- Facilities and potion formulas:25 JUnit tests; `../temp/housing2026/facilities-junit.txt`.
- Actual-cache cauldron/services:19 checks; `facilities-acceptance.txt`.
- Actual-cache nexus/jewellery/burners:23 checks; `travel-acceptance.txt`.
- Existing potion engine regression:78 checks with16 encrypted inputs and16,449 decoded frames; `potions-regression.txt`.
- Save regression:75 JUnit tests including10 new housing capacity/corruption tests; `save-regression.txt`.
- House spell routes:47 checks and27 encrypted clicks/drags; `bar-acceptance.txt`. Covers paid/free main routes, all HUD drag masks, op2 suppression, successful popout op1, stale/replaced mounts, forged source/item/grid/row refusal, slot swapping, actual character save/relogin, republished row264 varps, GCD, teleblock/controller refusal and real Revolution skipping teleports.
- Existing offensive ability and action-bar event regression:40 JUnit tests; `bar-regression-junit.txt`.

These are isolated acceptance executions using read-only paired cache, embedded encrypted transport and temporary test profiles. They do not by themselves establish every furniture service or every destination's visual fidelity. Native UI/scene/homestead and tutorial verification results are owned by the other task agents and consolidated in the final handoff.

Focused run command from Valthyron952 after a full build: `java -Xmx2g -cp "resources;<contents of build/runtime-classpath.txt>" com.rs.game.player.client.Native950HouseSpellBindingsAcceptance ..\cache`. The live classpath is generated by the build; do not substitute the old910 project. Isolated development compilations used `../temp/housing2026/bar-classes` before that classpath. Wiki research snapshots and exporters remain read-only evidence sources.


## Arrival dropdown live diagnosis (23 September, 08:00)

Actual client input confirmed opcode124, face365:19, slot12545 and its selected flag are correct. A Portal-to-House click emits value1/deselected then value0/selected; the saved preference changed and closing/reopening displayed House. The stale immediate display came from invoking whole-page script2929 in the same update batch as varbit1552. It rebuilt the dropdown from the previous client value.

`arrivalSetting` now publishes the persisted preference then invokes the cache-native lazy dropdown population script5181 with explicit `(365:19,12545,41743,0,committedValue)`; helper7909 selects that value without issuing another change notification. It does not rebuild unrelated controls or depend on the client applying the varbit before the script. Input guards and encoding remain unchanged. The temporary Settings diagnostic log is removed.

The current-cache housing UI acceptance now passes **175 checks**, including byte-exact outgoing native acknowledgements for both House and Portal and absence of the stale whole-page redraw. Evidence: `../temp/housing2026/arrival-acceptance.txt`. The independent UI manifest now pins **423 assets**, including helper7909. The correction is deployed; immediate House-to-Portal and Portal-to-House redraws were verified on the final build.

Static audit separately verified that this Vulkan client's selection router and sender are at0x1401a9180 and0x1401a9e40, whereas the standard binary uses0x1401a91c0 and0x1401a9e80. The wire protocol and bit24 event gate match. A temporary diagnostic hook mistakenly used standard RVAs against Vulkan and caused the12:50UTC diagnostic crash; it was detached, its script disabled, and no client file was altered. No further native hooks are needed for this fix.


## Free House Teleport visibility and completion publication

Live post-quest testing exposed a concrete publication omission: `HousingTutorial.publish` updated server-only VarsManager state, while its custom completion screen bypassed the shared quest completion sender. The server knew stage11/free eligibility, but the client still read pre-completion varbit61434 and displayed the paid40Magic/rune tooltip. It now uses `Native950QuestRegistry.sendState` after setting the verified quest state; this sends the actual base varp and1297Quest Points. There is no recursive publish call.

Cache script690 explicitly checks free53305 versus paid14760 using script16260 (`varbit61434>=100`) and Construction base level50. Free53305 is level1, all-books2871=3, no rune parameters, sprite36134; paid14760 has level40 and sprite36133. Native8426 sorts by `level*265+enumRow`: free row264 has key529, after level0 lodestone/seasonal teleports and before South Feldip Hills10/Taverley19/Varrock25. It is not at the bottom with high-level teleports. No extra unlock var was invented.

The isolated current-cache UI suite now passes **175 checks**, including both latest placement-input cases and two new real-wire completion assertions: outside-house Alfred completion emits stage100 in the cache-derived base varp and earned Quest Points without opening a journal or re-entering the house. The correction is deployed; the fresh client displayed the free green House Teleport and native row264 cast successfully into the saved house.


## Final deployed checkpoint and remaining scope

Runtime SHA-256: `B0802C7919E19DF8FB1B3E47E217F0FCF3B63C45C0BA33F8617A6DE419D33059`. Parent reports the combined build passed **2,678 tests,0 failures,0 errors,2 skipped across275 suites**. Source and resource changes are frozen at this checkpoint; final bounded live QA is still in progress.

Root verified the room-floor fix and native tutorial stages7–11 on disposable h, including chair placement/Move, Square room, doorway lesson and Alfred's quest-complete rewards screen. Early stages0–3 were separately tested on z; this is not a claim of one uninterrupted character walkthrough. Procedural grass tufts remain visible through floors. The corrected Window model mapping, immediate House/Portal arrival display and unlocked free House Teleport have now passed final visual checks. Native row264 cast into the persisted house; an overlapping Square preview was rejected without moving h. Stairs, upper floors, all destination arrivals and the complete multiplayer homestead UI flow are not yet all verified on screen.

This remains a first implementation.608 placed definitions does not mean608 implemented furniture services. Repair benches, costume/pet/trophy storage, lecterns, crystal of power, spirit trees/fairy rings, Altar of War cooldown reset and several gated effects remain unsupported. Shared finite cauldron/burner custody is restricted to the live owner; offline houses remain viewable without mutating an absent owner's saved resources. No cosmetic wall-theme map or roof renderer is claimed. See the explicit service counts and approximations above rather than treating this checkpoint as full retail parity.
