# Native 950 ribbons and management menus

Updated 2026-09-22. This implementation is contained in 950RevTest; 950OpenSource is unchanged. See HANDOFF-RIBBONS-2026-09-22.md for the installed build, live checks and remaining work.

## Implemented UI and services

| Ribbon | Current coverage |
| --- | --- |
| Hero | Native Summary with actual stats; Skills/skill guides; Loadout with checked inventory/equipment actions; Achievements browser and saved tracker/path preferences. |
| Customizations | Current 5,342-row Wardrobe catalog and model previews; Head/List initial view; slot/outfit filtering; checked Hide/Clear/Revert/Apply; native Appearance/Hairdresser; 375 animation previews, 826 titles, 482 pet previews. Only actual free/owned selections apply. The 29 skilling pets use existing unlocks and real follower lifecycle. |
| Powers | Thirteen native ability/spell/prayer HUD surfaces and management pages are initialized from current cache scripts. Existing implemented abilities, autocast and spells retain checked backend actions and drag sources. |
| Adventures | Current quest and minigame catalogs; Beasts' 58 bosses, 48 shared collection logs, saved authoritative kill/drop records, boss achievement navigation, Pin/Favourite and Activity Tracker; current UTC calendar. |
| Community | Native Friends/Ignore/PM; local Friends Chat join/leave/roster/speech/setup/ranks/kick; persistent local clans with creation/invitation/membership/ranks/settings/guest chat; session-local groups with activity details, invite/accept/ready/leave/leader succession, confirmed leadership transfer/removal, real health bars and chat. Native chat pop-outs and filters are wired. |
| RuneMetrics | Native Summary, XP/combat/wealth rows, Add/Hide/Remove/Reset, graph feed, recent drop/loot views; real XP/combat/item observations; persisted bounded counters/history and row preferences. |
| Settings/Notes | Existing settings pages retained. Native Notes stores up to 30 notes (50 CP1252 characters each), with Add/Edit/Colour/Delete and save/relogin support. Notes also appears in Community Social and its HUD pop-out. |
| Other HUD | Skills, Backpack, Equipment, chats, compass, minimap, logout/Quick Options retain existing routes. New pop-out wrappers receive usable initial geometry and are restored after management pages close. |

One management owner handles page selection, close/Escape, displacement and restoration of HUD interfaces. Current cache hashes pin every new script/component binding. Native dynamic child IDs are decoded using the current grouped-child rules rather than old 910 indices.

## Honest limits

UI availability does not mean every content backend has been implemented. Unsupported abilities still report that their action is unavailable. Paid/earned cosmetics remain locked unless supported ownership proves an unlock; no purchases, keepsake transactions or arbitrary entitlements are fabricated. Some multi-phase boss kill aliases, collection counter aliases and canonical achievement progress still require content work.

The Marketplace, retail polls/events, daily challenges, group matchmaking/instanced encounter launch and LootShare/CoinShare have no complete local backend. Their pages/actions give accurate unavailable or empty states. Groups last for the session; clans are durable. Existing quest gameplay is separate from browsing the current quest catalog.

RuneMetrics values use cache item values, not GE market prices; histories are bounded to 32 distinct drop/loot IDs. Unknown ETA is absent. Graph history is native session history; row pinning is client-local. New pop-out initial geometry is set at login; comprehensive saved layout editing is separate work. Notes drag-sort is not implemented. Generic Hero achievement pinning still needs a verified filtered-row mapping; selected-boss Pin/Favourite and tracker actions are supported. Modern chat filter icons use native per-window state; they must not be confused with global server delivery preferences.

## Persistence and verification

Existing character save envelopes remain the sole player-state writer: tag25 Notes, tag26 boss records, tag27 customizations, tag28v3 Metrics, tag29v2 Friends Chat preferences, tag30 tracker, tag31 clan session preferences; chat filters extend tag15 to v2. Older versions remain readable. Shared clan membership is stored atomically in the clans directory beside the configured modern-player directory, so offline membership changes cannot be undone by a stale character save.

Implementation reports and isolated cache/transport tests are under Valthyron952/reports. These distinguish packet-level evidence from rendered-client verification. See the handoff for final combined test results and the verified runtime state.
