# NPC dialogue authenticity pass — 29 September 2026

This pass compares the native NPC dialogue routes with RS3 Wiki transcripts and the installed read-only OpenRS2 **2721 / build 950.1** cache. Three GPT-6 Astra agents worked on separate quest and service groups while the main agent corrected shared transcript routing and rendering and integrated the results.

## Catalogue and sources

The shipped catalogue contains **1,862 conversations, 26,266 rows, 909 branching conversations, 434 guarded conversations and 245 identity-specific keys**. These are structural counts, not a claim that every conversation has been freshly checked against the Wiki or that every quest branch is supported. The reproducible [catalogue census](npc-dialogue-validation-2026-09-29/catalogue.tsv) and [summary](npc-dialogue-validation-2026-09-29/catalogue-summary.json) were produced by `tools/dialogue/Audit-NpcDialogues.ps1`.

Existing full transcript snapshots supplied with the project were used for the dialogue transformations. Fresh Wiki reads verify the sources; the specialist reports identify any partial or locally worded sections. In particular, the saved [Bob](https://runescape.wiki/w/Transcript:Bob), [Hairdresser](https://runescape.wiki/w/Transcript:Hairdresser), [Cap'n Hand](https://runescape.wiki/w/Transcript:Cap%27n_Hand), [Captain of the Guard](https://runescape.wiki/w/Transcript:Captain_of_the_Guard) and [Scribe](https://runescape.wiki/w/Transcript:Scribe) snapshots match their current Wiki revisions after trimming. Revision IDs, timestamps and snapshot paths are recorded in [source verification](npc-dialogue-validation-2026-09-29/wiki-revisions.json).

A broader [43-NPC source comparison](npc-dialogue-source-comparison-2026-09-29.json) also found every supplied snapshot unchanged against the live Wiki. That sample includes 25 transcripts with conditional branches and six with historical sections: fresh source text alone does not establish correct game-state routing. Imp Catcher, The Knight's Sword and Let Them Eat Pie were separately compared with their current sources; their already scripted conversations were left intact.

## Changes

- **Bob's Talk option reaches his supplied RS3 transcript.** The older handler previously substituted a private-server repair/skilling-supplies menu. The new ID-, name-, menu- and definition-hash-verified claim affects Talk only. His transcript's trading branch opens his native shop; direct Trade and Repair-all retain their owners.
- **Gender alternatives render in either source order.** The old renderer assumed every bracketed slash pair meant male/female. This reversed forms written female/male and selected cape/quest variants using appearance. The replacement recognises the supported gender pairs in either order, preserves unrelated state alternatives and personalises option labels and menu titles as well as speech. The census records all 212 slash-alternative occurrences for review.
- **Early quest conversations gain supported branches and proper speaker pages.** Fred and Hetty receive their help, flavour and progress trees; the Cook's ingredient directions are separated into transcript pages; Father Aereck, Father Urhney and the ghost respond to the supported quest and amulet states. Kaqemeex, Sanfew, Morgan and Dr Harlow receive source-backed conversational branches and speaker sequences.
- **Goblin Diplomacy uses the correct speakers** for the greeting and orange/blue armour verdicts, with the supported Grubfoot responses separated from the changing-room narration.
- **Service dialogue follows the supported Wiki flows.** Aggie's general conversation leads into dye questions and confirmation. Wyson's Talk route supports haggling, while his direct purchase uses a quantity prompt at the documented direct price. Banker and Otto dialogue receive targeted corrections. Transactions remain guarded by the existing inventory exchange mechanisms.
- **Numeric purchases retain their NPC owner.** Walking away, losing the NPC, cancelling the prompt, inventory changes or stale/replayed input cannot continue a pending Wyson purchase. The input also participates in the existing modal exclusions.

Detailed source comparisons, implementation boundaries and tests:

- [Lumbridge and nearby quests](npc-dialogue-lumbridge-2026-09-29.md)
- [Western and Varrock quests](npc-dialogue-west-2026-09-29.md)
- [NPC services](npc-dialogue-services-2026-09-29.md)

## Validation

The combined validation is run with `tools/dialogue/Test-NpcDialogues.ps1`. It uses the project's Java 8 build wrapper and isolated Java 25 acceptance processes against the read-only current cache. No listener or live player save is needed.

**Final result: 287 regression tests passed across 46 suites, with zero failures, errors or skips. All ten current-cache acceptance programs passed. The full cache preflight passed.**

| Acceptance | Checks/assertions | Result |
| --- | ---: | --- |
| Shared transcript routes, Bob and personalisation | 3,688 | PASS |
| Native dialogue menus and input validation | 2,340 | PASS |
| NPC services | 138 | PASS |
| Cook's Assistant | 259 | PASS |
| Sheep Shearer | 344 | PASS |
| Witch's Potion | 244 | PASS |
| The Restless Ghost | 207 | PASS |
| Druidic Ritual | 562 | PASS |
| Vampyre Slayer | 604 | PASS |
| Goblin Diplomacy | 760 | PASS |

The acceptance programs exercise actual encrypted inputs, speaker/menu packets, cache identities, quest progress, cancellation and exactly-once exchanges/rewards. Quest suites also cover in-memory save/relogin. See [JUnit summary](npc-dialogue-validation-2026-09-29/junit-summary.json), [build log](npc-dialogue-validation-2026-09-29/build.log) and [cache preflight](npc-dialogue-validation-2026-09-29/cache-preflight.log); the same directory contains all ten acceptance logs.

The final engine is `Valthyron952/build/libs/valthyron-952-1.0-UNTRACKED.jar`, **35,746,270 bytes**, SHA-256 `dd9727949b1fd0894e9daba34410f539e95d7f4d6b925b2bdb2a172d3a20bd43`. The changed classes and dialogue claim resource were checked inside the archive; see [package metadata](npc-dialogue-validation-2026-09-29/package.json). It has not been copied into the running server.

## Live checks and limits

Check the expanded conversations in the client for page layout, chatheads and pacing. Try accepting and declining quests, returning with no/some/all requested items, cancelling during help branches, and revisiting completed quests. Test Bob's Talk and Trade separately, Aggie's dye confirmation, and both Wyson's haggling and direct quantity purchase.

This pass does not establish complete retail dialogue parity across the entire catalogue. Unimplemented quest branches, unsupported transcript state substitutions and narrated sequences are identified in the detailed reports. Unrelated slash alternatives are preserved instead of being guessed from character appearance. The running server has not been deployed or restarted.
