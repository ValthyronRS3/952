# Lumbridge and nearby native NPC dialogue audit — 2026-09-29

Scope: the native Cook, Fred the Farmer, Hetty, Father Aereck, Father Urhney and restless ghost conversations. Source files are under `Valthyron952/game/com/rs/game/player/client`. These changes do not deploy the server, edit the cache, change rewards or introduce new persisted quest stages.

## Evidence

Read the existing, supplied transcript snapshots and checked their complete normalized text against fresh read-only RS3 Wiki `action=raw` responses on 2026-09-29. Equality was case-sensitive after CRLF normalization and trimming trailing whitespace:

| Supplied snapshot under `temp/quests100/wiki` | Live source | Characters | Exact match |
| --- | --- | ---: | --- |
| `Transcript_Cook's_Assistant.wikitext` | [Cook's Assistant transcript](https://runescape.wiki/w/Transcript:Cook%27s_Assistant) | 19,723 | Yes |
| `Transcript_Sheep_Shearer_(miniquest).wikitext` | [Sheep Shearer transcript](https://runescape.wiki/w/Transcript:Sheep_Shearer_(miniquest)) | 15,218 | Yes |
| `Transcript_Witch's_Potion_(miniquest).wikitext` | [Witch's Potion transcript](https://runescape.wiki/w/Transcript:Witch%27s_Potion_(miniquest)) | 4,631 | Yes |

Also read the supplied `temp/top50/wiki/dialogue3/transcripts/{Father Aereck,Father Urhney,Restless ghost}.wikitext` NPC snapshots and live [The Restless Ghost quest transcript](https://runescape.wiki/w/Transcript:The_Restless_Ghost). The latter was used to verify branch conditions and story facts. Its previously absent full quest text was not imported. The quest-specific Restless Ghost summaries remain locally worded; this is a partial fidelity improvement, not an exact full transcript port.

The web browsing endpoint could not retrieve these transcript pages; authorized read-only PowerShell HTTP requests succeeded. No new downloaded transcript file was introduced.

## Changes

### Cook — `Native950CookDialogue.java`

Existing current white-ingredient quest wording already matched the supplied and live transcript. The ingredient help had compressed multiple NPC turns into one page. It now retains the transcript's two flour pages, three milk pages and two egg pages, returning to the ingredient menu only after the final turn. No reward, handover, refusal or post-quest manual behavior changes.

### Hetty — `Native950WitchsPotionDialogue.java`

Replaced the short local introduction/help/progress script with the supplied current miniquest conversation: witch/work/leave introduction, work explanation, acceptance/refusal, four independent ingredient questions that return to the help menu, distinct no-ingredient/some-ingredient/all-ingredient progress branches, the handover and brewing narration, ready-cauldron reminder and the three-turn post-miniquest conversation. Player speech and narration use their proper native interfaces. A handover occurs only after Hetty requests the ingredients; the existing atomic transaction still decides whether the brewing narration may be shown.

The guarded Betty eye-of-newt purchase shortcut is unchanged and remains local service dialogue. Actual cauldron interaction/completion is outside this dialogue class and remains unchanged. The supplied/live transcript attributes the ingredient question to Hetty; that documented speaker attribution is retained rather than silently corrected.

### Fred — `Native950SheepShearerDialogue.java`

Restored the supplied current white-wool work explanation, acceptance/refusal, shearing/spinning tutorials, The Thing branch, separate reminder questions, partial delivery narration and post-completion bonus exchange. The progress menu now offers a delivery only when acceptable ordinary balls of wool are present; otherwise it offers the remaining quantity and distinguishes unspun wool from having no wool. The second, already-paid repeat greeting remains local because the supplied transcript does not document that repeat.

The existing atomic wool transaction still commits the final 60 coins and 300 Crafting XP together. Final conversation precedes that commit and the completion screen opens immediately after success, preserving cancellation safety. The separate 1,940-coin bonus transaction remains unchanged. The supplied current transcript has inconsistent compass directions for the castle wheel; the existing supported location south-west of the placed Fred is retained consistently. Non-quest killing/lost topics and item-on-Fred routes are not added by this class.

### Aereck, Urhney and the ghost — `Native950RestlessGhostDialogue.java`

Corrected Aereck's progress response to distinguish Urhney not yet visited, amulet received, missing skull learned, skull carried, skull banked and skull lost. Corrected the ghost's story: the warlock attacked it while it was mining south of the graveyard; the old invented claim about seeing the thief head toward the mine is removed. A carried skull now prompts returning it to the coffin instead of continuing to search for it.

Urhney's supplied greeting and replacement dialogue now distinguish an amulet on the player, in the bank and genuinely lost. The existing replacement service remains responsible for ownership checks and the original quest transition. An unequipped amulet produces untranslated ghost speech and a player reminder instead of having the ghost itself explain the equipment rule. Helping the translated ghost is now a choice; declining does not reveal the skull location or advance the quest.

Existing dialogue/channel/controller/NPC/location checks are retained. New Hetty and Fred speech/menu transitions validate the expected reply interface and exact rendered option count.

## Validation

Updated existing acceptance classes, rather than introducing a second fixture framework:

- `Native950CooksAssistantAcceptance`: asserts the 2/3/2 ingredient-help page counts and menu returns.
- `Native950SheepShearerAcceptance`: follows the restored intro/bonus/delivery sequence; asserts start gating, The Thing lore, and both reminder loops leave progress unchanged.
- `Native950WitchsPotionAcceptance`: follows the restored intro and handover; asserts all four ingredient questions return to the menu, player/NPC speaker surfaces, no-ingredients progress, and no early start.
- `Native950RestlessGhostAcceptance`: asserts declining help leaves stage 2 intact and accepting advances through the existing skull-learning guard.

The existing tests continue to exercise encrypted native input, full inventory, notes/metadata rejection, callback mutation/veto/reentrancy, stale movement replies, save/relogin, quest points and exact rewards. The root agent's shared build/JUnit run passed. All four acceptances then passed through `tools/dialogue/Test-NpcDialogues.ps1 -SkipBuild` on 2026-09-29. Logs are in `protocol-analysis/npc-dialogue-validation-2026-09-29/`.

- Cook: 259 assertions.
- Sheep Shearer: 344 checks, 160 encrypted inputs, 17,960 decoded frames and 26 save/relogin rounds.
- Witch's Potion: 244 checks, 127 encrypted inputs, 6,528 decoded frames and 8 save/relogin rounds.
- The Restless Ghost: 207 checks, 103 encrypted inputs, 9,366 decoded frames and 13 save/relogin rounds.

## Wider source freshness audit

A separate single MediaWiki API request checked 43 notable ordinary NPC transcript pages against the latest existing supplied snapshot for each NPC. All 43 matched exactly after newline normalization/trim: zero changed sources and zero unavailable pages. Only revision IDs, timestamps, file paths, character counts and match/risk flags were saved in `protocol-analysis/npc-dialogue-source-comparison-2026-09-29.json`; no fresh full transcript text was saved.

The set includes Hans, Duke Horacio, Bob, Doric, Aubury, Horvik, Lowe, Zaff, Thessalia, Wydin, Scavvo, Ellis, Wise Old Man, Pikkupstix, Grand Exchange clerk/Tutor, Gillie Groats, Millie Miller, Hairdresser, Aggie, Ned, Diango, Morgan, Sir Amik Varze, Reldo, Gertrude, Father Aereck, Father Urhney, restless ghost, Betty, Hetty, Captain Tobias, Redbeard Frank, Brian, Rommik, Wayne, Cassie, Murphy, Tanner, Oziach, Makeover Mage, Shopkeeper and Shop assistant.

Twenty-five of these transcripts contain conditional branches. Six explicitly contain historical sections: Duke Horacio, Millie Miller, Aggie, Ned, Father Aereck and Father Urhney. Exact source freshness does not establish that every runtime condition or historical-section exclusion is correct; those still need the catalogue guards and runtime acceptance coverage. No current changed-source discrepancy was found in this sample.

## Limits

Quest Overview acceptance is still represented by the existing native dialogue choice pair, because this port has no armed overview accept button. Restless Ghost remains condensed and does not implement all RS3 flavor branches. No graphical client rendering was exercised by the headless acceptance programs. Cache provenance remains the configured read-only cache 2721/build 950.1.
