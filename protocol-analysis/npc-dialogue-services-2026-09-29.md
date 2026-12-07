# NPC service dialogue audit — 2026-09-29

This pass changes the native 950 service conversations for Aggie, Wyson the gardener, Otto Godblessed, and the ordinary banker. It preserves the existing atomic dye/trade owners and the bank services. It does not claim every conversation of these NPCs is implemented.

## Evidence

The existing user-provided transcript snapshots in `temp/top50/wiki/dialogue/transcripts/` were used for wording transformations. A read-only public RuneScape Wiki API request on 2026-09-29 revalidated all four snapshots: their text matches the live revision content exactly after newline normalization. The response is retained at `temp/npc-dialogue-services-20260929/wiki-live.json`.

| Transcript | Live revision | Last revision timestamp (UTC) | SHA-256 of supplied snapshot |
| --- | --- | --- | --- |
| [Aggie](https://runescape.wiki/w/Transcript:Aggie?oldid=36870661) | 36870661 | 2025-11-18 01:13:58 | `2575828138f9a49aa5b22b20e04017130a9edda26a5d76e447a3e1833a3a1b92` |
| [Wyson the gardener](https://runescape.wiki/w/Transcript:Wyson_the_gardener?oldid=36438075) | 36438075 | 2024-06-12 11:05:31 | `934ed65750db18237f258c2be96da72f93ceca37a3bb2679f9c0f3902d93ec87` |
| [Otto Godblessed](https://runescape.wiki/w/Transcript:Otto_Godblessed?oldid=37080913) | 37080913 | 2026-06-27 06:01:57 | `63d6146388e3e8fe7a50188e1c79210ede765156961699d9a22300d07e8205ec` |
| [Banker](https://runescape.wiki/w/Transcript:Banker?oldid=37076006) | 37076006 | 2026-06-21 08:34:47 | `43736d10b940bb61eb5a32878a2618dc325c9f70d64db52fe6675b81d69c82e5` |

Browser search/open initially returned robots or cache errors. The successful API request fetched public transcript data only and made no external writes. No OSRS or Classic transcript was used as an RS3 wording source.

## Native reachability and changes

### Aggie — NPC 922, Draynor Village

`Native950DyeMakers` already owns Talk to in slot 1 and Make-dyes in slot 3, after verifying the paired-cache identity and position bounds. `Native950Interactions` and the quest adapter route this NPC to `Native950DyeMakersDialogue` before the transcript fallback. Previously both options only offered a locally worded immediate purchase menu, hiding her general conversation entirely.

The dialogue now restores the greeting, witch/professor conversation, cauldron question, Vampyre Slayer branch, More menu, dye-making explanation, colour requirements, purchase confirmation, ingredient locations, refusal responses, other-colours loop, and goodbye response. The Vampyre Slayer congratulations use the implemented quest's completed status. Purchase narration uses the message box; player and NPC speech use their own chatheads. Asking for requirements or ingredient locations does not buy a dye.

All three confirmed dye purchases still call the unchanged `makeDye` atomic exchange. The existing prices and ingredient amounts remain three redberries/two onions/two woad leaves plus five coins. The current Wiki transcript itself contradicts its spoken five-coin price by listing 25 coins in the action annotations. This pass keeps the established five-coin service, records the discrepancy, and does not infer a price change from inconsistent evidence.

Not covered: construction contracts, Land of the Goblins whitefish/goblin-mail service, using the dye book, and historical/event-specific dialogue. The Make-dyes shortcut enters the colour selection directly; the transcript documents the full Talk to tree but not a separate Make-dyes flow.

### Wyson the gardener — NPC 36, Falador Park

`Native950DyeMakers` owns Talk to in slot 1 and Buy woad leaves in slot 4 with the same native identity, reachability, controller, and atomic-exchange checks.

Talk to now uses the source greeting and woad topic, then the five documented haggling responses. Five and ten coins are refused. Fifteen coins still buy one leaf and twenty buy two. The resulting spoken responses, player thanks, and narration follow the source.

The direct Buy option previously presented the discounted Talk transaction. It now opens the documented quantity prompt at **25 coins per leaf**. The Tell me your price conversation reaches the same prompt. `buyWoadBulk` uses `Native950QuestExchange` to debit and deliver atomically; positive quantities are bounded before multiplication to prevent integer overflow.

The prompt belongs to its dialogue instance, original NPC/tile, player/channel/controller, player origin, and inventory snapshot. It is consumed before executing a trade. Walking, Escape, NPC loss, dialogue replacement, inventory changes, and controller changes invalidate the pending purchase. Root integrated its Count/Pause routing, input availability guards, and retention of the NPC owner while the numeric input replaces the speech surface.

Not covered: Giant Mole advice, bird-nest exchanges, Falador task reward variants, and flower-bed conversation. Only the already owned woad service and the associated departure branch are offered; this pass does not promise unimplemented mole trades.

### Otto Godblessed — NPC 2725, Otto's Grotto

`Native950Fishing.handlesOtto` verifies the native identity and Talk to option; its existing `nearOtto` check gates this conversation. The source-backed fishing-style choice now displays the player's request, Otto's response, and the documented system message when toggling the existing bare-handed flag. The departure branch uses separate player/NPC pages. Channel, controller, NPC anchor, and current-dialogue ownership are rechecked before replies can change flags.

The supplied/current transcript only records post-training conversation. The existing teaching implementation and direct rod handout are retained as informational message boxes instead of being attributed to invented Otto speech. Training summaries are **not** claimed as exact transcript text. Missing books, spirits discussion, other Barbarian Training disciplines, and retrieving the rod from the bed remain outside this change.

### Ordinary bankers

`Native950Bankers` delegates ordinary Talk to to `dialogue/impl/Banker.java`; NPC-specific transcript claims such as Banker Nathan remain separate. The native greeting now matches the source punctuation. The existing four service options and ordinary bank explanation already matched the supplied transcript and remain intact. Bank, PIN settings, and collection callbacks are unchanged, as is legacy-player behavior.

Special branches for elven banks, Etceteria, Menaphos restrictions, event clues, and the pending-Grand-Exchange-items notice are not newly implemented here. They must not be inferred from the ordinary banker correction.

## Verification

Production files: `Native950DyeMakersDialogue.java`, `Native950DyeMakers.java`, `Native950BarbarianFishingDialogue.java`, and `dialogue/impl/Banker.java`. Root owns the corresponding changes to `Native950Interactions.java`.

`Native950GoblinDiplomacyAcceptance`'s Aggie/Wyson service block was updated to follow the actual new speaker pages and confirmation menus. Its quest routes and state expectations remain with the quest workstream.

The new `Native950DialogueServicesAcceptance` uses the real native transport and encrypted NPC/dialogue/count/pause inputs. It covers haggling prices, bulk pricing, replay, invalid/overflow quantities, walking and Escape, inventory/controller replacement, atomic controller veto/mutation, full backpacks, Talk-to-bulk NPC despawn, Aggie's requirements/hints versus confirmed purchases, general conversation reachability, and Otto's wrong-surface/stale style-change replies. It runs only in a disposable in-memory world against the read-only paired cache and writes no accounts.

Final service probe: **PASS — 138 checks and 142 encrypted inputs**, including controller replacement from inside each of the three transaction callbacks, which now also retires the invalidated old dialogue. Run with `tools/dialogue/Test-NpcDialogues.ps1 -SkipBuild -Probes @('Native950DialogueServicesAcceptance')` after the coordinator's successful final compilation and focused JUnit run. The complete log is `protocol-analysis/npc-dialogue-validation-2026-09-29/Native950DialogueServicesAcceptance.log`.

The disposable Otto fixture uses a nearby current passable floor tile because the historical fishing overlay anchor is on collision. Full-region production placement intentionally permits NPCs on scenery/counter tiles; this fixture adjustment is not a claim of a production placement defect or validation of Otto's original standing tile.

No server was restarted or deployed and no cache was edited by this service workstream.
