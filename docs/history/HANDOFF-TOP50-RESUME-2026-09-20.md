SUPERSEDED RELEASE NOTE: Read HANDOFF-TOP50-CONTINUATION-2026-09-20.md first for the later 0C4760 release, public chat, Witch's Potion, fairy rings, outline fix and current runtime. The historical report below remains as evidence for the prior release.

# TOP50 continuation - 20 September 2026

## Read first

Continue <project>\ROADMAP-TOP50.txt. The full roadmap is NOT complete; ROADMAP-TOP50-IMPLEMENTATION.md records actual scope and remaining work. Entry49 explicitly says DO NOT ATTEMPT. 950OpenSource was not changed.

This pass is built, tested, deployed and visually checked within the bounds below. No source work or test jobs remain in progress. The user has explicitly authorized local game login/account creation and project server/client restarts. UI tests used existing z/z; primary x/x was untouched. Do not re-ask authentication permission for this local test client.

IMPORTANT environment issue: ordinary sandbox project reads returned stale snapshots that omitted current agent edits and runtime log contents. Use exec_command sandbox_permissions=require_escalated for current project reads, writes, builds and process scripts. Workdir must explicitly be 950RevTest; default cwd remains AstraNXT. Preserve CRLF. No scratch checkout was copied over the live tree.

## Deployed release and runtime

- Jar: OpenNXT/runtime/lib/valthyron-952-1.0-UNTRACKED.jar
- SHA256: 35303E7F87BA562B70E702E0E1EB54AFCAD9753DD027DAD60ACE8AEDC00AFDEF
- Final shared suite: 1,978 tests, zero failures/errors, two existing skips. Build log logs/build-valthyron952.log.
- Lobby overrides rebuilt and cache preflight passed. Paired cache: OpenRS2 2691,950.1,2026-09-07 16:45:24.
- Final cleanup restart: server PID30492; Vulkan client PID7868. Client visually confirmed at empty login form. These are observations at handoff; verify pid records before future actions.
- Temporary Hairdresser used for testing disappeared on restart. z disconnected and saved before stop. Final pre-restart log preserved as logs/top50-final-live-2026-09-20.log.
- Use Stop-950Test.ps1, Start-950Server.ps1 -Valthyron, Start-950Client.ps1. The stop script checks recorded workspace, process creation timestamp, executable and classpath.

## Implemented this pass

### Native social basics (#33)

Current950 inputs/outputs were derived from the original client and paired Huffman table, with independently reproducible protocol/UI evidence under protocol-analysis and tools/verify_950_social*.py. Main helpers Native950SocialState, Social, SocialSession, SocialUi and SocialActions are under Valthyron952/game/com/rs/game/player/client.

400 friends/400 ignores, temporary session-only ignores, online presence, Private On/Friends/Off, PM send/echo, recipient privacy and ignore enforcement, and recipient trade policy are implemented. Canonical account names remain stable on wire despite display aliases. PMs validate CP1252 length, escape markup, refuse controls, respect mute/rate limits and use bounded message IDs. All actions are tied to the exact live channel/world thread.

Optional feature tag15 persists social state within11208 bytes. Unknown fields/economic sections survive; malformed bounded social data falls back to Private/Trade Off. Native Community > Social opens the actual friends/ignore page and its name input modes and delete confirmation. Quantity inputs explicitly retire social prompt ownership, preventing late callbacks from closing replacement input. Last-friend deletion needs script4552 reset plus124 redraw because current cache125 returns early; Ignore redraw128. No remount or list-mode change.

Shared three-session ISAAC acceptance:4370 checks,35 inputs,1423 decoded frames, logs/top50-social-redraw-shared.log. Signed-in checks on the earlier B2B build passed Friends add/remove, last-row redraw, delete confirmation, Ignore add/remove and prompt Escape. Temporary Q entries were removed. PM delivery is automated-acceptance verified, not visually claimed. Final shared release contains these changes unchanged.

Public chat broadcast, channels, clans and cross-world routing are still pending. Concrete next route: Native950Interactions.typed(PublicChatAction) currently handles commands but sends noncommands to unhandled. A decoder already exists. Derive current outbound public-chat/update contracts before binding it; do not invent opcodes.

### Hairdresser (#35)

NPC598 Hair-cut(one-based option3) opens native Appearance1311 at1448:3. Authored Falador row2946,3379,0 already exists.95 ordinary hair/beard styles and25 colours, detached head preview, Apply/Revert/cancel and existing save codec. No new appearance schema. Paid/unlock/store and dual-colour styles are excluded.

Native script6466 pads3 children but creates2 per row; first-unused allocation overshoots, so actual child slots are within[3i,3i+2], not always3i. All three slots are armed/decoded while preserving catalogue/gender/op/item guards. Generator proves35037 ordered/filter cases. Literal Long173:7 and Short195:16 now pass native inputs and live preview.

Category static parent hooks do not fire from authored dynamic Select child0. Exact category inputs now invoke7492(category), preserving pending appearance and search. Search is cache-owned through15000/15001/15004/15005; no duplicate server text handler.1294 assets are pinned. Revert resets selection varcs1964..66, clears overlay196 and hides Apply/Revert when no changes remain. Transaction ownership, distance/equipment/controller/stale checks remain enforced.

Final shared actual-cache acceptance:1155 checks,305 encrypted inputs,95 styles,25 colours,95 save rounds, logs/top50-hairdresser-category-final-shared.log. Final live build verified: Short blue appearance persisted through fresh login; Beards/Hairstyles/All change list; pending Long hair survives category changes; typing long filters normally, query persists when changing to Beards, filtered Long beard previews correctly; Clear restores list; Revert restores saved Short/clean-shaven and hides dirty controls. Previous deployed checks also verified Mohawk, colours, Apply and X cancellation. No exhaustive visual review of all95 styles is claimed.

Remaining cosmetic issue: after selecting Long beard from Search and clearing the query, the yellow outline appeared on Medium beard while the correct Long beard model remained. Revert clears it. Record this as outline polish; do not confuse it with the fixed semantic style-slot routing.

### Sheep Shearer (#13)

Native950SheepShearer/Dialogue implement current2026 white-wool miniquest:20 ordinary unnoted balls1759,300CraftingXP,60coins,0QP, separate once-only1940coin revisit payment. Fred758 at3206,3290,0; sheep8876 Shearoption1, wool1737, shears1735/toolbelt, shared20tick12second regrowth. Actual castle wheel5707 at3209,3212,plane1 Spinoption2 uses existing production.

Existing quest key263/definition173/varp2163 persists stages1..21 and bonusflag1, including partial hand-ins. Controller/reentrancy/exact-item/typed/space/coin/stale guards ensure atomic rewards. No guessed shearing animation or shorn model is enabled; achievement awards await#17. Shared acceptance274checks/106inputs/5021frames/26save rounds passes, logs/top50-sheep-shearer-shared-acceptance.log. Live quest rendering has not been checked.

### Shared NPC identity fixes

NPC inherits coordinate equality from WorldTile. Native950NpcViewport.nearbyNpcs now uses identity-backed deduplication, preserving distinct actors on the same tile while suppressing repeated references. Native950World tick roster now uses reference identity for contains/indexOf/lastIndexOf/remove(Object), preventing removal/failed admission of B from deleting co-located A. Real region/viewport/tick tests proved failures before and pass after. Independent audit found no missed production bulk-removal callers. Details in reports/native950-npc-identity-2026-09-20.md. All changes are included in shared1978 and final jar.

## Other regression checks

All ran using the shared build/runtime-classpath.txt and actual cache, disposable profiles:

- Trade5231checks/83inputs/1616frames, Bank104inputs/4904frames, MoneyPouch398frames: logs/top50-sept20-Native950*Acceptance.log.
- Druidic Ritual262checks, Cook252assertions, Quest catalogue362definitions: logs/top50-druidic-shared-regression.log, top50-cooks-shared-regression.log, top50-quests-shared-regression.log.
- Social and Hairdresser detailed report files contain focused unit/negative callback tests and red-before/green-after logs. Do not rerun the whole suite without new code/failure/risk.

## Backup and integrity

Rollback directory implementation-backup/2026-09-20-social-hair-sheep-083131 includes the old jar, lobby classes and all modern950 saves. Original Sept19 jar SHA256 CC40A3834E1DAC834053119AC86923F220EEB31F986C354D18A62EA0B5E6B239.

Primary x profile players/modern950/players/2d711642b726b04401627ca9fbac32f5c8530fb1903cc4db02258717921a4881.950 remained byte-identical to backup through final UI checks: SHA256 C0EA28D066F5D0E9E0D6DB62657C0697BF7A6CC23F85ABD862259153E3BBA951. Test z appearance changed intentionally; do not restore old whole-player directories over current saves.

## Build and UI notes

Build: Build-Valthyron952.ps1 -Tasks @('test','jar','writeRuntimeClasspath'). JDK8 compiler runtime C:\Program Files\Eclipse Adoptium\jdk-8.0.472.8-hotspot; launcher uses Java25. After project server stop, copy built jar from Valthyron952/build/libs to OpenNXT/runtime/lib, Build-950Lobby.ps1, then start server/client.

Computer Use skill uses deferred mcp__node_repl__js with @oai/sky. Native cua_repl is disabled. Select returned windows; one input then refresh/inspect per cell. Native client ignores sky.type_text for chat; press individual keys. Up rotates camera rather than recalling commands. Client close causes expected unusable-window capture error; select the new returned window after relaunch. Do not touch unrelated desktop apps.

## Next work

Continue the ledger's incomplete entries, with bounded real implementations rather than declaring an entry finished because a legacy class exists. Public chat routing is the nearest social follow-up. Broader outstanding projects include achievements, individual minigames, POH/dynamic rebuild regions, GE, PvP and additional quests/content; see all50 rows. Hairdresser outline polish remains as noted, and Sheep Shearer merits a visual playthrough. Keep#49 excluded. Preserve primary account progress and the established typed-item/save/transaction guards.
