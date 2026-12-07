# Interface layout login integration

The Kotlin handoff now restores the authenticated character's saved layout variables in the existing login serverperm chunk, before the game response and any native interface onLoad. It verifies the current layout cache pins before login success, loads the projection once per login channel, uses the agreed Java helper to merge partial metadata masks into the normal new-character baseline, and retains explicit saved zero values. The same projection supplies visibility for already mounted core panels.

`Native950Ribbon.initialization` now preserves saved geometry and docking. Its previous unconditional position writes and `standalonePanels` resets would overwrite the restored layout, then copy those defaults back into active preset8. The saved path retains ribbon actor/click setup while skipping those resets. Any nonempty saved layout map selects that path: native upload14 is a delta stream and need not repeat the unchanged initialized marker2912.

Changed production files:

- `OpenNXT/src/main/kotlin/com/opennxt/net/login/Valthyron952Handoff.kt`
- `OpenNXT/src/main/kotlin/com/opennxt/net/login/LoginServerHandler.kt`
- `OpenNXT/src/main/kotlin/com/opennxt/net/login/Native950InterfaceBootstrap.kt`
- `OpenNXT/src/main/kotlin/com/opennxt/net/login/Native950Ribbon.kt`

Backups are under `backups/layout-pass-20260929/login`. No production build output, deployed classes, cache or client was changed.

Java API agreed with the implementation owner:

- `savedVarcs(Native950Save)` returns the validated saved layout projection; null/new/opaque future state yields an empty map.
- `overlay(Map<Integer,Integer> baseline, Map<Integer,Integer> saved)` mutates the baseline with approved whole words and partial metadata masks.
- `savedVisibility(Map<Integer,Integer> saved,int layoutSlot)` returns nullable Boolean for an actually saved active8 visibility word.

The exact active8 visibility mapping is generated from CS8709 into `tools/layout-pass/active-visibility.tsv`:90 slots, all using bit31 of their current packed word. The generator verifies branch targets, the eight writes per slot, and current VARBIT definitions. The bootstrap applies these overrides only to its existing core mounts; service-owned or transient panels are not opened by a saved visibility claim.

Final validation: isolated Kotlin compile of all four changed production files plus run-orb and `LayoutLoginProbe` against the **real new Java helper/protocol classes** passed, exit0; the probe passed28 checks. Tests cover saved shown/hidden state, explicit hidden core panels, unchanged mount ownership, rejection of a saved claim over the Slayer service, default first-login behavior, and absence of geometry/docking clobbers for saved characters. Reproducible runner `tools/layout-pass/Test-LayoutLogin.ps1` writes only isolated `kotlin-classes` and logs. Final logs: `kotlin-full-build.log`, `kotlin-probe.log`. A final repeat after adding restoration-time cache-pin verification also passed.

Editor findings sent to the Java implementation owner: capture live scratch first with8702(-1,9), then open1475; its onLoad8748→2462 sets edit-mode3477 and applies scratch9. CS8754(0,1) saves and exits;8754(0,0) cancels. Native preset loader8741(8) restores active8 without leaving the editor and is suitable for Reset all changes. Both8754 branches emit asynchronous client close-modal opcode5, which must be consumed as the expected editor close so it cannot cancel a save or close a newly opened Settings window. The current cache button actors are close1475:20,Settings36,Reset45, and actual save notification48 with custom-preset child6/7/12/13.

Limit: packet-policy validation does not observe live native rendering. Arbitrary unopened UI services and importing another player's layout remain outside this bounded login integration.

Permanent-owner follow-up (source frozen for coordinated Java validation):

- Added `Native950PersistentHudLayouts` with 43 explicit existing native owner bindings, verified against enum7716 params3505/3503 and applied only when the exact face is mounted at its expected parent. It restores final shown/hidden state after all Session bootstrap owners finish. It never opens a window or replaces an owner. The supported legacy skills face320 is accepted at the same verified slot as1466.
- Included six core panels, Skills, the main action bar, Prayers, Emotes, Music, all13 docked Powers faces, all14 existing ribbon/chat/metrics faces, Grouping, Activity Tracker, buff/debuff bars and XP popups.
- Preserved pre-onLoad geometry by suppressing fresh-login geometry/docking/8707/8708 recipes when a saved layout projection exists in HudPanels, Grouping, ActivityTracker, opt-in StatsUi geometry, XP popups and the equipment bootstrap. Equipment container initialization and actor events still run. XP popups now explicitly register their already-mounted native owner.
- Added `Native950InterfaceLayouts.savedVarcs(Player)` with the same filtering and opaque-future behavior as the save overload. Partial uploads remain valid without requiring the whole-layout initialization marker.
- Expanded `Native950InterfaceLayoutsAcceptance` to use the actual six core mounts and equipment recipe, assert first-login defaults, then assert all43 permanent owners' saved visibility on a real Session relogin, absence of geometry-overwrite scripts, and retained equipment container setup. Results are to be recorded after the coordinated build.

Additional production changes: `Native950PersistentHudLayouts.java` (new), `Native950InterfaceLayouts.java` (overload only), `Native950HudPanels.java`, `Native950Grouping.java`, `Native950ActivityTracker.java`, `Native950StatsUi.java`, `Native950XpDrops.java`. Parent integration: one Session.ready restore call and one equipment-bootstrap predicate in Interactions. Acceptance changed in `Native950InterfaceLayoutsAcceptance.java`. Backups are in `backups/layout-pass-20260929/permanent-hud`.

Precise remaining boundary: all925 verified layout words (90 native slot layouts plus preset metadata) are persisted and republished, including the four custom preset banks and native dimension/alignment/visibility fields. Only the43 currently implemented permanent panel owners receive server visibility restoration. Unsupported permanent services (for example an unimplemented extra action-bar face), unopened management pages, bank/dialogue screens and encounter-owned HUDs do not become open solely because their layout says visible; they retain their geometry data for their normal owner lifecycle. This change does not implement new panel services or another player's interface sharing. Visual validation in a running native client remains separate from encrypted packet/Session acceptance.
