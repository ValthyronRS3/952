# West / Varrock quest dialogue comparison — 29 September 2026

## Sources and method

Compared the native dialogue classes with the RS3 Wiki, not the Old School Wiki. Substantial dialogue text was transformed from the transcript snapshots already supplied in this workspace under `temp/quests100/wiki/`. Public read-only MediaWiki API requests on 29 September verified that the five supplied quest snapshots below still match the live transcript text exactly after trimming surrounding whitespace. No new bulk transcript was imported.

| Quest | Live RS3 Wiki revision | Supplied snapshot | Result |
| --- | ---: | --- | --- |
| [Druidic Ritual](https://runescape.wiki/w/Transcript:Druidic_Ritual) | 36850672 | `Transcript_Druidic_Ritual.wikitext` | Expanded abbreviated native dialogue |
| [Vampyre Slayer](https://runescape.wiki/w/Transcript:Vampyre_Slayer) | 37179230 | `Transcript_Vampyre_Slayer.wikitext` | Expanded dialogue and corrected state-dependent branches |
| [Imp Catcher](https://runescape.wiki/w/Transcript:Imp_Catcher) | 36998345 | `Transcript_Imp_Catcher.wikitext` | Already substantially transcribed; no production change |
| [The Knight's Sword](https://runescape.wiki/w/Transcript:The_Knight%27s_Sword) | 37098018 | `Transcript_The_Knight's_Sword.wikitext` | Already substantially transcribed; no production change |
| [Let Them Eat Pie](https://runescape.wiki/w/Transcript:Let_Them_Eat_Pie) | 37158116 | `Transcript_Let_Them_Eat_Pie.wikitext` | Already substantially transcribed; no production change |

Also inspected live [Goblin Diplomacy](https://runescape.wiki/w/Transcript:Goblin_Diplomacy), revision 36706882, for speaker attribution. Its supplied native wording contains multiple speakers combined into a single Bentnoze page.

The three already scripted classes were checked by comparing long string literals with the supplied quest transcripts. Remaining differences resolve to the separate supplied Wizard Grayzag, Message from Mizgog, Squire Asrol and Thurgo transcripts, removed wiki `sic` markers, and explicitly local transaction or unsupported-state messages. Their existing narrated cutscene and presentation limitations remain documented in `Valthyron952/reports/quests100/`.

## Changes

### Druidic Ritual

- Restored Kaqemeex's opening topics and quest explanation, including the optional Guthix explanation, head-priest discussion, personal-name conversation, and stone-circle history.
- Restored player replies and kept each speaker on its own native speech page.
- Replaced Sanfew's abbreviated ingredient descriptions with the supplied transcript's living-water, wandering-wyrmwood, stone-fish and reminder passages.
- Expanded the narrated ritual with the actual Kaqemeex / Sanfew exchanges, including Sanfew's interruption. Corrected the reward-notes explanation to Kaqemeex.
- Kept the existing accept, ingredient, vial, ritual-state, XP and reward transactions. Added explicit continuation/option shape validation for the expanded pages.

### Vampyre Slayer

- Restored Morgan's opening interruption and backstory, the distinct answer to asking why he cannot save the village, the refusal response, and the complete Harlow introduction and directions.
- Restored Harlow's initial branches, including the refusal and insulting alternatives. His beer-request progress is now recorded after the request is actually delivered, rather than as soon as he is clicked.
- Restored Harlow's equipment and combat lesson, including garlic guidance, equipment handover narration, and the instruction to report success to Morgan.
- Corrected Morgan's equipment report to use player speech and the separate fully equipped branch. Garlic advice is conditional on missing garlic instead of being repeated unconditionally.
- Restored the kill report, Morgan's completed-quest greeting, and Harlow's completed-quest exchange.
- Kept the existing atomic beer-for-equipment transaction, stake/hammer replacement, combat, lamp, rewards, and controller/session protection.

### Goblin Diplomacy

Separated the opening greeting and the orange/blue armour verdicts into their correct speakers: Wartface gives the dismissal and the requests for blue/brown armour; Bentnoze gives his own colour objections. Added the brief Grubfoot call-and-response to the existing narrated changing-room sequences. Existing text was split and reassigned, with only short additional verified lines from the live source. The local broader quest script and final brown-armour scene remain abbreviated. `Native950GoblinDiplomacyAcceptance`'s continuation helper was updated separately from the services agent's Aggie/Wyson test block.

## Verification

Updated `Native950DruidicRitualAcceptance` and `Native950VampyreSlayerAcceptance` to continue every NPC/player/narration page through encrypted input rather than assuming one abbreviated page per logical step. Added coverage for Kaqemeex's lore returning without starting the quest, Harlow's refusal leaving the beer request unset, and Morgan's fully equipped branch. The root agent owns combined compilation and execution of these acceptance suites and records final results in the consolidated audit.

The combined build and JUnit suites passed. Executed through `tools/dialogue/Test-NpcDialogues.ps1 -SkipBuild`:

| Acceptance | Result |
| --- | --- |
| Druidic Ritual | PASS: 562 checks, 167 encrypted inputs, 11,862 decoded frames, 16 in-memory save/relog rounds |
| Vampyre Slayer | PASS: 604 checks, 209 encrypted inputs, 14,033 decoded frames, 19 in-memory save/relog rounds |
| Goblin Diplomacy | PASS after final cleanup build: 760 checks, 225 encrypted inputs, 15,465 decoded frames, 22 in-memory save/relog rounds |

The initial Goblin run identified only a test-helper integration issue: services' player-speech pages use native interface 1191. The continuation helper was corrected, recompiled in the final combined build, and the full Goblin suite passed on rerun. No production correction was needed for that failure. Logs are in `protocol-analysis/npc-dialogue-validation-2026-09-29/`.

Peer-reviewed the services agent's Wyson quantity prompt and root routing integration. Found that the ordinary dialogue-continuation path cleared its NPC ownership after opening the prompt; root corrected this to retain the NPC while the dye-maker count input is active. The prompt consumes its ownership before attempting the exchange, and the shared quest exchange rechecks controller/session/dialogue/inventory state after callbacks.

## Remaining limits

This is not a claim that every branch of every quest is now identical to retail. Druidic Ritual retains the existing all-three-ingredients atomic handover, narrated scene, and Sanfew-driven continuation/reward transaction; it does not implement a new physical cutscene or partial ingredient handovers. Its vial handover remains tied to accepting Sanfew's briefing. Vampyre Slayer retains automatic lost-equipment replacement on a subsequent Harlow talk, the existing bartender service, local capacity/error and owed-reward recovery messages, and the existing lamp picker. Optional post-quest branches beyond the restored greetings remain incomplete. These gameplay and presentation limits were preserved rather than inventing new mechanics or cache bindings.

The cache was read-only. No deployment, restart, cache edit, or player-save modification was performed by this work.
