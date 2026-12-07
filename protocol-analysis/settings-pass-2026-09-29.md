# Gameplay settings pass — 29 September 2026

The current cache's Gameplay menu now has a shared, per-character preference store, authenticated native input routes and login restoration. Server consumers were added for combat, skills, item drops, shop warnings, aid permissions and typed notifications. This is a substantial settings pass, not a claim that every retail subsystem or visible control is complete.

## Scope and evidence

The read-only OpenRS2 2721 build950.1 inventory contains **563 placements / 550 unique setting definitions**. `tools/settings-pass/inventory.py` follows the cache's actual menu enums and DB rows. `catalog.py` derives raw variable domains, checkbox inversion, enum keys and slider bounds from current structs and CS2 getters. It records **391 generic bound placements / 379 unique definitions**; other rows include headings, client-local controls, separately owned combat/housing actions and unresolved systems. Those numbers count bindings, not independently proven visual effects.

Detailed evidence, Wiki revisions and limitations:

- [Interfaces and camera](settings-interfaces-camera-2026-09-29.md)
- [Combat and action bar](settings-combat-2026-09-29.md)
- [Drops, inventory, warnings and social](settings-drops-social-2026-09-29.md)
- Cache inventory and reproducible scripts: `tools/settings-pass/`

## Shared behavior

`Native950GameSettings` stores a versioned, bounded feature block (tag240/version1) in the existing character profile. Unknown setting entries survive edits; unknown or malformed blocks are preserved and refuse mutation. Aliases share their native variable. Existing combat, fishing and virtual-level owners remain authoritative where appropriate. Login restores gameplay consumers before publishing the saved controls. Unsaved camera VARCs keep the client's own valid initial values.

The native routes cover checkbox actions, opcode124 dropdown values, row-then-offset sliders, row-then-palette-index colours, and the three native amount controls. Values are validated against actual enum keys, ranges and varbit widths. Input requires the current channel and mounted Gameplay interface. Deferred inputs are single-use, expire, and reject intervening preference changes. Closing the page cancels pending input. Dropdown event masks include the native value-notification bit, including action-bar binding fields.

Colour preferences store a palette **index**; RGB is resolved by the native client. Numeric warnings publish direct native VARP packets because the legacy packet facade rejects those newer IDs. Loot-beam Turn Off validates all fifteen style controls and commits one preference block before publishing; cosmetic ownership is never granted by selection.

The compound preferences translate dropdown keys into both PvP target flags, the pet/legendary-pet option enums, and both client chat-font profiles. Publishing a target preference does not implement missing PvP gameplay. The saved font choice applies consistently to both verified platform-dependent fields; their platform labels were not guessed. Other-player animation customisation visibility uses its cache-proven bit60439.

## Skills and notifications

- Virtual levels update the engine's actual display preference and restore on login.
- Sedimentary, igneous and metamorphic geode preferences gate real Mining drops; metamorphic also depends on igneous eligibility.
- Mining stamina visibility controls the existing hitbar. The prior visible default is preserved for migrated characters.
- Bare-handed Fishing changes the authoritative active flag but cannot bypass Otto's training. Great white shark preferences preserve and require the Aquarium unlock.
- Ritual repair can restrict work to depleted or highlighted components, including required and alteration glyphs. The filter reconstructs the selected ritual from saved focus after reconnecting. Migrated characters retain partial repairs, with the menu showing the same default. Repair and clear-site warnings use the existing native Yes/No menu; confirmation checks the site snapshot, location and active ritual before mutation.
- Eligible ritual output can go directly to focus storage; unavailable storage falls through to the existing chest/backpack/ground path.
- Typed broadcasts consult per-scope notification preferences. Self achievements and system announcements remain visible. Hero-item broadcasts are distinct from other drops, so their global preference does not suppress unrelated pets. Demon Raid notices consume their own setting.

These settings follow the [Wiki Skills & XP categories](https://runescape.wiki/w/Settings/Skills_%26_XP) and the current cache's raw-value inversion, rather than treating every checked box as raw1. Only existing event producers were connected; preferences do not create absent retail events.

## Verification

Final coordinated validation is recorded in `settings-pass-validation-2026-09-29/`. The reproducible runner is `tools/settings-pass/Test-SettingsPass.ps1`. It builds with Java8 and runs cache-backed native acceptances with Java25. Native probes exercise actual encrypted input, engine transactions, outgoing packets and profile replay; they do not certify a rendered live-client screenshot or audible playback.

Final result: **630 JUnit tests across 120 suites passed**, **16 native acceptance suites passed**, and the **packaged-jar cache preflight passed**. The five new native settings suites cover 1,061 shared/skill checks, 63 combat checks, 16,280 interface/camera checks, 96 drop/social checks and 129 compound-control checks. Existing regressions cover action-bar combat/drag/save, the boss approach loop, area loot, potions, social sessions, 255 shop identities, Necromancy, Mining, Fishing/Cooking and 107 production recipes.

The broad run exposed obsolete fixture assumptions: version3 and threshold bit8 are now valid action-bar state, repeated queued clicks cancel, the Combat Settings gear opens the native page, and a queued ability can wait through a channel. Those assertions now test the intended new behavior. The shop transaction fixture explicitly raises warning thresholds; the dedicated new suite tests confirmation/decline/stale quotes at the normal thresholds. The production fixture's old 443 count and dialogue-only Construction path were updated against the independently evidenced 725-row Crafting table and native interface1516. Shared fixture behavior was preserved. The root ritual test was corrected to construct a complete ritual site and use actual storable necroplasm.

Final artifact: `Valthyron952/build/libs/valthyron-952-1.0-UNTRACKED.jar`, **36,021,767 bytes**, SHA256 `FA0CE198D38471CA4CBBAAC6F43CF4BBA1825446F221F2BC1575EFFCCEA79714`. Built29September2026 at19:59 America/Chicago. `artifact.json`, `junit-summary.json`, `acceptance-summary.json`, individual logs and `packaged-cache-preflight.log` retain the evidence. No deployment or server restart was performed.

## Remaining work

- **Queued separately:** save and restore complete interface layouts, including Edit Mode, packed presets, positions, sizes and window-size behavior. See `work-queue-2026-09-29.json`, task4.
- Additional action-bar HUDs, presets11–18, incoming sharing and mobile bar ownership need full implementations beyond saved menu values. Unsupported additional-bar choices explicitly refuse.
- Doomsayer settings are gated warning counters, not arbitrary booleans. Their counter-backed gameplay producers and re-enabling flow need a separate pass.
- Website RuneMetrics publication, activity-tracker event producers, interface sharing and several unimplemented social/gameplay services remain unavailable. Existing local RuneMetrics metrics are preserved.
- Ground loot-beam and stack-popup **rendering is unverified**. Threshold/style values, unlock checks and atomic Turn Off work, but no unproved graphic IDs or packet flags were invented.
- Custom loot material classification covers actual cache metadata and implemented production recipes; it is not an exhaustive retail classification table.
- Some ritual display controls depend on a dedicated native ritual scene/UI that the current server does not implement. Manual Regenerate activation/presentation and some targetless ability queue paths remain as documented in the combat report.

The pass does not deploy or restart the server. The final local jar must be deployed through the project's normal build/deploy sequence before a live session uses it.
