# Ribbon UI implementation handoff

Workspace: `<project>`. Work stayed here; 950OpenSource was not updated. User authorized local client login and feature testing. Main account x was not used; disposable z/z was used for rendered checks.

## Scope and implementation

See `RIBBON-MENUS-950.md` for the capability table and limitations. This pass adds current-cache bindings and real local state for Customizations, Powers HUDs, Beasts collection/achievement surfaces, Activity Tracker, Community chats/clans/groups, RuneMetrics and Notes. Existing R7a gameplay fixes remain present. Do not describe every retail content backend as implemented merely because its native panel opens.

- Customizations: current DB163 wardrobe, native preview/load ordering, checked Apply/Hide/Clear/Revert, animation/title/pet catalogs, actual unlocked skilling followers, Hairdresser styles/colors. No synthetic paid ownership. The unnamed leading tab is disabled through its cache-defined varbit29610.
- Powers: 13 native ability/spell/prayer HUD faces initialized, management pages retain existing gameplay actions and drag sources. Unsupported abilities still return an accurate refusal.
- Beasts: 58 bosses, 48 collection logs, native656 logs and selected-boss achievements, actual kills/drops and persistent tracker/favourite preferences. Generic achievement click-to-pin still requires a proven filtered dynamic-row mapping; selected-boss pinning is implemented.
- Social: local Friends Chat; durable shared clans; ephemeral groups with current activity catalog, invitation/ready/leave, checked leader transfer/removal and real HP snapshots. Native display identity must match appearance byte-for-byte: raw username unless a display name was explicitly chosen. Capitalizing names breaks native self/leader lookup.
- Notes: tag25, 30 notes x50 CP1252 characters; grouped-child slots are0 then4096+256*n. The native colour popup belongs at1477:788 with wrapper787, not916. Use current cache literal hash derivation, never eyeball decimal packed hashes.
- Metrics: real XP/combat/kill/death/item observations, full185 and delta130 telemetry, checked Add/Hide/Remove/Reset, actual native graph feed, tag28v3 backward-compatible. Values are cache base values, not market prices; recent item histories are bounded.
- Calendar: current UTC week; one delayed native initialization; no fabricated retail event cards. Vote/Challenges/Event pages show accurate empty/unavailable states.

## Critical integration

Native950Interactions owns management callbacks and routes helpers. Native950Session owns bootstrap/ticks/close. Native950HudPanels mounts hidden native pop-outs and provides initial geometry. Native950World constructs the shared local Social service and configured clan store. Native950Protocol/Packets include appearance101, telemetry185/130, FC29/60, Clan64/66/22, Group210/140; >=128 outgoing opcodes require the existing two-byte frame support.

Normal player save envelopes remain the sole per-player writer: tags25Notes,26BossRecords,27Customizations,28v3Metrics,29v2FC,30Tracker,31Clan preferences; tag15v2 chat filters. Shared clan authority is atomic/checksummed `players/modern950/clans/clans950.dat` beside the configured players directory. Missing save-path configuration uses an in-memory store for tests; relative configured paths are rejected. Do not replay stale per-player clan membership into the shared store.

## Rendered checks

Verified in the real Vulkan client: login/World1, native small Melee/Magic ability windows and Powers page; Hairdresser; Wardrobe populated Head list and selected pointed-hat preview; Animations Headbutt preview; Titles/Pets catalogs and DragonWolf preview with unowned Apply refusal; saved Notes text across restart; Clan create/settings and corrected roster after reconnect; Clan chat pop-out and self-message delivery; Group activity details, online roster, leader controls, Ready toggle; Beasts collection logs for Amascut/CommanderZilyana; selected-boss Pin appears in ActivityTracker and opens correct Hero achievement list without earlier category overlap; RuneMetrics default rows/AddAttack/HideAttack; Vote empty state; QuickOptions stays open and logout works.

Final deployed-build checks also PASS in the real Vulkan client on disposable account z:
- Notes Colour replaces the spinner with the four-colour palette; selecting green changes the saved note and closes the palette. Edit replaces the text and preserves its colour. Edit currently opens a blank replacement-text prompt, not a prefilled text editor. Add and save/relogin were verified earlier. Delete and grouped slots have automated coverage; Delete was not rechecked visually in this final run.
- Friends Chat and Clan rows reconnect with the exact lowercase appearance identity, owner key and World 1. FC owner header matches the native identity. Clan chat pop-out self-delivery was verified earlier.
- Group creation draws the actual 1000/1000 life-point bar, online portrait and leader star. The same values remain correct when restored to the HUD pop-out. Encrypted two-session acceptance separately covers damage updates, leadership transfer/removal and member reindexing.
- Calendar opens at 21 Sep 2026 through 27 Sep 2026 with no template Entry cards; Next Week changes to 28 Sep through 4 Oct, and Today returns to the current week.
- Customizations has exactly the five real tabs (Wardrobe, Animations, Appearance, Titles, Pets), without the unnamed leading slot. Wardrobe still initializes the populated Head list and character model.
- Quick Options remains open and its confirmed Logout ends the test session cleanly.

Do not interpret packet-level acceptance tests as rendered-client proof. Not every catalog entry or every multi-player interaction was manually clicked.

## Final build and runtime

Combined Gradle result: 2,528 tests across 258 suites, zero failures, zero errors, two skipped. Paired-cache preflight PASS. Build/runtime jar SHA256: 3FFB7DD415355730A96EA53B2B0DAC87B55478ABB65151569DF801919BCEDCC0. Final read-only javap/hash audit confirmed Grouping.tick integration and the group-member live-vars writer in the deployed jar.

Server PID 14104 remains running. The z test session was logged out and client PID 22708 was reopened at login for the user. Verify current logs/server.pid.json and logs/client.pid.json before operating on processes; these IDs are only this handoff's snapshot. No main-account x item or cosmetic ownership edits were made; no synthetic paid entitlement was granted. The standalone 950OpenSource was outside this pass.

The z test account retains one green note with text r, its one-member clan and Friends Chat, and the prior Amascut tracker preference. Groups are session-only and were released on logout.

## Build and recovery

Use PowerShell in the workspace. Java source uses ISO-8859-1/CRLF; docs UTF-8. `Build-Valthyron952.ps1 -Tasks @('test','jar','writeRuntimeClasspath')` uses the configured JDK8. After clean test logout: Stop-950Test.ps1; copy Valthyron952/build/libs/valthyron-952-1.0-UNTRACKED.jar to OpenNXT/runtime/lib; Build-950Lobby.ps1; Start-950Server.ps1; Start-950Client.ps1. Runtime is JDK25. Start checks paired-cache preflight. Local logout currently deliberately terminates the test client as a development stand-in for return-to-lobby.

Original pre-pass backup: `implementation-backup/2026-09-22-ribbon-pass-212225`; pointer `temp/ribbon-pass-backup.txt`. Do not revert later user or agent changes with that backup wholesale. Logs: logs/server.out.log,server.err.log,cache-preflight.log,build-valthyron952.log. Process metadata: logs/server.pid.json,client.pid.json. Stop script verifies executable/root/creation time; never kill arbitrary Java/client processes.

## Evidence

Reports under Valthyron952/reports: ribbons-powers-customizations-2026-09-22.md, ribbons-metrics-rows-2026-09-22.md, ribbons-community-pages-2026-09-22.md, ribbons-calendar-postload-2026-09-22.md, r8-community-notes-2026-09-22.md and r8-clan-followup-2026-09-22.txt. Group native-reader derivation: protocol-analysis/grouping-950-evidence.md. Paired cache fingerprints and independent tools verify the bound definitions/scripts; meaningful encrypted-input acceptances exercise permission, stale-state, persistence and packet semantics.

## Known content limits

Marketplace purchases/keepsakes, retail polls/events, daily challenge gameplay, group matchmaking/instance launch and LootShare/CoinShare have no complete local service. Group membership is session-only; clan membership is durable. Some boss phase aliases and achievement progress require content work. Notes drag sorting and comprehensive saved layout editing are separate work. Metrics unknown ETA is absent; row pins and graph sampling history are native session state. Some cosmetics can preview but cannot apply without supported ownership. Quests catalog visibility is separate from quest gameplay.
