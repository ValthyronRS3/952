# Native950 Powers and Customizations ribbon pass â€” 2026-09-22

The empty ability popouts were mounted without replaying their native book loader. Customizations also lacked its required mode state and page-specific handlers. Native950PowersUi and Native950CustomizationsUi now attach those current-cache surfaces to the existing checked backends. Root owns shared lifecycle integration, native renderer changes, the combined build, deployment, and final visual verification.

## Powers

The helper mounts and initializes thirteen authored HUD surfaces from enum7716 and each interface's exact8422 onLoad arguments. Existing player layout and tab linking are preserved. The same loader is replayed for large Powers management pages; Melee1450 uses components0/1/7 rather than the other books'7/8/11. Implemented abilities have their correct drag-source events. HUD casts and drags retain the actual originating face, validate its current mount and player/channel state, and delegate to the existing checked ability backend. The Defence popout1883 can activate Anticipation; inactive/stale surfaces cannot. Magic spell HUD clicks route actual elemental autocast, teleports, or current NPC targets through existing spell services. Cache entries without a combat backend remain visibly available but return a clear unsupported-action message.

## Customizations

- **Wardrobe1843** mounts1841/1840 and the eight native secondary panels. The950 catalog is DB table163: field0 is the cosmetic action ID, field4 is the actual OBJ, field31 is the older STRUCT. Script13181 ->18205 dispatches1843:183 with slot=cosmetic ID. The generated5342-row table replaces removed910 enum2542/8464 assumptions. Selecting a valid piece or linked outfit previews validated gender-specific cached models. Real equipment and bonuses remain unchanged. Unowned cosmetics cannot be applied. Hide equipment, per-slot Hide/Clear/Revert, Clear all and Apply are functional, with bounded persisted hide preferences.
- **Appearance** reuses the existing Hairdresser's verified95 styles/25 colours and detached Apply flow when opened from the ribbon, without requiring a nearby NPC. The NPC path still checks proximity and passed its existing acceptance suite.
- **Animations** populates the375-entry cache catalog and uses current2716(struct, auxiliary) ->18274 for animated previews. No paid animation entitlements are fabricated; applying an unowned override says it is locked.
- **Titles** populates826 entries, filters native categories, previews title text, supports gender and Revert, and applies only actual cache-free entries. Script2476's native default plus entitlement fields establish clear-title11176 and free-title14538 (title88). Other earned titles remain locked rather than being silently granted. An unset preference preserves any preexisting earned title; changing only wardrobe settings cannot clear it.
- **Pets** populates482 authored pet previews. Native NPC param5051 and Send home/5898 identify29 skilling follower profiles; ownership comes from Native950SkillingPets. Current script10881 + entitlement4744 derives the UI ownership bitmap, published without changing unrelated unlocks. Actual unlocked pets can be called, followed, recalled when distant, dismissed, and restored on next login. Familiar/controller restrictions are respected. Logout removes the world NPC while retaining the saved choice. Other players cannot dismiss someone else's companion.

Title choice, hidden equipment slots and active pet use reserved feature tag27, version1,14 bytes. Whole-envelope capture is checked before mutation; existing save infrastructure remains the only durable writer. No player account file was written by isolated acceptance. Defaults preserve earlier progress and title state.

## Native model protocol evidence

The paired950 original client's SHA256 is fc7492548627a4068e88a7a45ba4f0be93004adf246bb4b174b24ae588768b36.

IF_SETPLAYERMODEL_SELF is opcode101, fixed4 bytes, parser0x140107070. Its component hash reads `(b2<<24)|(b3<<16)|(b0<<8)|b1`, exactly Writer.intV1. It takes the local player index and emits model type5, matching working CS2 normalized079b/native0299 handler0x1401e3740 ->0x1401d2970. This is used with the existing163 detached appearance preview; no guessed indexed-player model is used. The extended preview writer receives final visible equipment IDs and body-kit suppression bits derived only from visible gear. Tests independently assert101's exact literal packet bytes and163's gear/body layout.

## Verification

- verify_950_ribbon_powers_custom.py: PASS,18763 SHA256-pinned cache assets; exact5342 DB rows,826 titles,375 animations,482 pet previews,29 follower unlock mappings. Re-run without --write to check; --write only regenerates derived resources/evidence, never cache data.
- Native950RibbonPowersCustomAcceptance: PASS **87 checks /31 encrypted950 operations**. Exercises actual transport/router, all thirteen mounts, Anticipation, stale-owner rejection, wardrobe DB cosmetic1576 -> actual item49227 on the decoded163 wire, preserved real weapon, unowned Apply rejection, Hide/Clear/Revert/Apply, preexisting title preservation, free and earned title gates, animation preview, token-earned Dojo Mojo Call/Dismiss/follower/logout/restore, and stale closed actions. Report: ribbons-powers-custom-acceptance-2026-09-22.txt.
- Native950HairdresserAcceptance regression: PASS **1258 checks /309 encrypted operations**,95 styles,25 colours,95 appearance save round trips. Report: ribbons-hairdresser-regression-2026-09-22.txt.
- Native950WardrobePreviewTest adds three packet tests. Root reported all2494 JUnit tests passed before the final catalog/title additions; root will run the combined final build again.
- Root visually confirmed the Melee HUD popout is populated and the large Powers management page renders. Remaining live visual review, particularly the latest Wardrobe model preview and owned pet/title selection, belongs to the root's deployment cycle.

## Remaining scope limits

This does not invent marketplace purchases, arbitrary cosmetic unlocks, unsupported combat abilities, keepsake item transactions, paid recolouring, or a cosmetic entitlement service. Those need separate actual ownership/content implementations. The native catalog/filter/preview surfaces now work, and existing authoritative free/owned choices have checked server actions. The character's original equipment remains the source of combat stats and requirements even when its display is hidden.

## Files

New: Native950PowersUi, Native950CustomizationsUi, Native950CustomizationPetProbe, Native950RibbonPowersCustomAcceptance, Native950WardrobePreviewTest; tools/verify_950_ribbon_powers_custom.py and optional read-only tools/Native950WardrobeProbe.java; resources/native950/customization-{pets,pet-unlocks,wardrobe}-950.tsv; resources/native950/ribbon-powers-custom-950.properties; protocol-analysis/ribbon-powers-custom-950-evidence.json.

Changed exclusive helpers: Native950Abilities, Native950OffensiveAbilities, Native950ActionBar, Native950Hairdresser. Originals are in implementation-backup/2026-09-22-ribbons-powers-custom. Shared wiring and native protocol/appearance methods were changed by root, not by this feature agent.


## Native wardrobe availability follow-up

The native offline account catalog originally contained only empty outfit presets. Cache13250 permits availability mask10 for ordinary clients, while18216 combines ownership/purchasability sets; mask74 explicitly removes only that availability filter. The adapter now initializes Head/List view and calls native13170 with the authored category/slot/weapon/source masks and availability74. This exposes locked entries for preview; Apply still refuses every unowned cosmetic and cannot alter equipment or combat stats. Outfits and the native Slot popup repeat the same bounded filter; Search, sort and view mode remain native. Empty preset child4 loading overlays are hidden because no presets have been saved. No cache archive, native client binary, rights bit or entitlement bitmap is altered.

Acceptance updated:269 checks/34 encrypted950 operations, including initial Head, Outfits, Slot→Legs, exact13170 signature and masks, actual cosmetic preview, and unowned Apply refusal. Powers/Customization fingerprints:18779 assets. The real client rendering remains for root's next deployment check.


## Live rendering follow-up (pending deployment)

The first live catalogue still displayed blank cards. Further tracing corrects the view flag: varc bit35134=1 is the twenty-row compact list;0 is the eight-model grid. Faces1832-1839 serve arbitrary catalogue cards, not only presets, so the earlier blanket loader hiding was removed. Interface1843:0 has a deferred onLoad13151 that resets6371 and reruns the ordinary retail availability filter. A bounded owned-state initialization now reapplies layout13163, Head13169 and filter13170 once after three game ticks; user catalogue input cancels the delayed initialization, and closed/replaced pages cannot receive it. No repeating UI reset occurs.

The current cache contains696 Head rows (689 with the visible default), so the native all-availability query should produce entries. This hypothesis and rendering still need the next real-client check; encrypted acceptance verifies only packet ordering/contracts. Latest acceptance passes287 checks/34 encrypted operations. Two temporary header diagnostics report native Outfits/Slot packet shapes for the live follow-up.


## Live Wardrobe confirmation and blank tab (2026-09-22 final follow-up)

Root live check confirms that delayed Head/List initialization now populates native hat names, Hide Head and preview. Animations also populated and previewed. Root continues broader cosmetic selection testing.

Unnamed first Customisations tab: cache struct21149, referenced by menu32482 param3448, empty name3455 and hide-when-disabled5327=1. Script8186 still draws hidden-marked tabs when8284 reports enabled; menu1/page1 availability uses disable varbit29610 (VARP3711 bit6). Bootstrap now sets29610=1 so native tab layout removes and compacts that slot, leaving the five real tabs unchanged. The prior910 CosmeticsManager independently used the same flag, but this implementation is pinned to actual950 scripts and definition.

Updated independent verifier:18785assets. Isolated Powers/Customisations encrypted acceptance:PASS288checks,34operations, including unnamed-tab disable state. No shared navigation hook changed.

## Final rendered tab verification

PASS in deployed final Vulkan client: unnamed leading tab is gone and five real tabs compact correctly. Wardrobe Head list and character model still populate. Earlier live checks also verified the pointed-hat preview, Headbutt animation preview, Titles/Pets catalogs and unowned pet Apply refusal.
