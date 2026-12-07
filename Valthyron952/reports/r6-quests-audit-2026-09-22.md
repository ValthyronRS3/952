# Round 6 stream `quests` - audit (22 September 2026)

Branch `r6/quests`, worktree `temp/top50/wt/r6-quests`, baseline `029136b`. Goals #13 (multi-stage quests),
#12 (quest registry) and #46 (completion scroll). Paths are relative to the worktree root. Evidence logs are
under `temp/top50/out/r6-quests-*` and `temp/top50/wiki/r6-quests/` (wiki pages fetched on 22 Sep 2026,
re-read rather than taken from the survey).

## 0. Baseline run (029136b, before any change)

| Program | Result on 029136b |
| --- | --- |
| Native950WitchsPotionAcceptance | **FAIL** at line 61: `expected owned options` (the encrypted Trade on Betty opens her real shop, not a dialogue) |
| Native950CooksAssistantAcceptance | PASS 252 |
| Native950DruidicRitualAcceptance | PASS 431 |
| Native950SheepShearerAcceptance | PASS 274 |
| Native950RestlessGhostAcceptance | PASS 201 |
| Native950GoblinDiplomacyAcceptance | PASS 562 |
| Native950VampyreSlayerAcceptance | PASS 470 |
| Native950QuestCompletionAcceptance | PASS 260 |
| Native950QuestsAcceptance | PASS (362 quests) |
| Native950QuestIngredientsAcceptance | PASS |

Logs: `temp/top50/out/r6-quests-logs/baseline-*.log`.

## (a) Defects

| # | Defect | Evidence | Player-facing |
| --- | --- | --- | --- |
| A1 | `Native950WitchsPotionAcceptance` stops at line 61 (Trade on Betty is expected to open a quest dialogue). Lines 62-148 (reburning, cauldron, completion, rewards, save/relog) have not executed for five rounds. | baseline log above | no (test) |
| A2 | Dead code: `Native950WitchsPotion.handlesNpc` claims Betty's option 3 "Trade", but `Native950Interactions.processNpcSkillApproach` routes `Native950Shops.handles` first, so the Witch's Potion Trade branch is unreachable. | `Native950Interactions.java:1329` before `:1364` | no |
| A3 | No shared completion pipeline. Seven quests each open scroll 859 with their own markup; quest points reach the client only from three of them (`GoblinDiplomacy.publish`, `VampyreSlayer.publish`, `RestlessGhost.publish` write varp 1297). Cook's Assistant and Druidic Ritual only set varp 1297 in the server's `VarsManager` (never sent), and Cook's `publish` never sends varp 2492 either, so the client's quest-point counter and quest list stay stale until the journal is reopened or the player relogs. | `Native950CooksAssistant.publish`, `Native950DruidicRitual.set` | **yes** |
| A4 | No quest-complete jingle. Wiki `Jingles`: "Quest Complete 3 - usually plays on Beginner or Easy level quests"; `File:Quest Complete 3.ogg` = `{{Non-free music track|type=jingle|id=21096}}`. | wiki | yes |
| A5 | Chat line: only Cook's Assistant prints one, locally worded (`<col=ffcc66>Congratulations! You have completed Cook's Assistant.</col>`). Retail prints the quest achievement line, `{{RSFontAchievement}}` = `Congratulations! You have completed: '<name>' - <description>` (Transcript:Ernest the Chicken, Transcript:Gertrude's Cat; descriptions from each `<quest> (achievement)` infobox: "Complete this quest." / "Complete this miniquest."). | wiki | yes |
| A6 | Completion screen is 859, authored for the Davendale tutorial (survey). Retail candidates 1244 and 277/380 are undecided. | survey `quests-scroll-probe.log` | yes (cosmetic) |
| A7 | Quest NPCs Veronica, Professor Oddenstein, Gertrude, Shilop, Wilough and Fluffs reach only the transcript fallback (wrong or unconditional sections: Gertrude's post-quest kitten menu, Veronica's 2018 Halloween event, a one-line Oddenstein stub) or nothing. The Fluffs row at Gertrude's house (7742 at 3148,3411, Varrock table) is shown to every player, although the cache places her there through multi-NPC 7744, visible only at varp 2175 = 5 or 6. The Draynor Manor chicken (288, Draynor table) is shown after completion, although multi-NPC 3290 hides it at varp 2183 >= 3. | NPC probe below | yes |
| A8 | The grimy-key door (131 at 3107,3368, a wall placement with "Open") is swung open by generic navigation for anyone, so the Ernest the Chicken key would be pointless. | `Native950ObjectNavigation.kind` | yes (once Ernest exists) |

## (b) Missing content the framework supports

### Ernest the Chicken (key 5, definition 15, varp 2183 {started 1, completed 3}, 4 QP, Novice)

Wiki (`Ernest the Chicken`, `/Quick guide`, `Transcript:Ernest the Chicken`), re-read 22 Sep:
- Start: Veronica (285) south of the manor gates; accept screen then "Thank you, thank you...". Stage 1.
- Top floor: Professor Oddenstein (286, 3110,3367 plane 2); "I'm looking for a guy called Ernest." -> stage 2 (the cache's
  multi-NPC 3290 shows the chicken 288 at varp 0..2 and hides it at 3; 3289 shows human Ernest 287 at 3).
- Pressure gauge: fish food (world spawn 272 at 3107,3356,1) + poison (273 at 3100,3364,0) -> poisoned fish food 274;
  use on the fountain (153 at 3087,3334, 3x3, "Search"), then Search -> gauge 271. Searching first: "Something in the
  water bites you." and 10 damage (Fountain (Draynor Manor) page).
- Rubber tube: Search the compost heap (152 at 3085,3360) with a spade -> grimy key 275; the door (131) "The door is
  locked." without it; tube is world spawn 276 at 3112,3368.
- Oil can: candle sconce (47404 at 3097,3360) -> secret passage; ladder 133 -> basement (existing navigation row);
  levers A-F are varbits 9724-9729 (varp 2184 bits 1-6), doors 1-9 are varbits 9730-9738 (varp 2186 bits 0-8; value 1
  gives the door its "Open" option). The wiki cheat sheet and the `IQ-Testing Room.png` map fix the door numbering:
  1=144 (3108,9758), 2=2373 (3105,9760), 3=145 (3102,9758), 4=140 (3100,9760), 5=143 (3097,9763), 6=138 (3100,9765),
  7=137 (3105,9765), 8=2374 (3102,9763), 9=141 (3100,9755). Lever 160 (3096,3357) opens the wall back.
- Finish: Oddenstein takes the three parts; rewards 3,000 coins, 10 eggs, 300 feathers, 4 QP (quest page and cache
  param 7823 "3,000 coins<br>10 eggs<br>300 feathers" agree).

### Gertrude's Cat (key 52, definition 138, varp 2175 {started 1, completed 6}, 1 QP, Novice)

Wiki (`Gertrude's Cat`, `/Quick guide`, `Transcript:Gertrude's Cat`, `Map:Gertrude's Cat`), re-read 22 Sep. The
Lumber Yard version was removed on 13 February 2023; the 950 cache carries the new west-Varrock version:
- Stages from the cache's own multi-NPCs: 759 (hideout Fluffs) shows 7742 at varp 2175 = 2, 3, 4; 7744 (home Fluffs)
  at 5, 6. So 1 = accepted, 2 = paid the boys, 3 = milk, 4 = doogle sardine, 5 = kittens reunited, 6 = rewarded.
- Gertrude (780, 3151,3410) accept; Shilop (781, 3221,3434) / Wilough (783, 3221,3435) take 100 coins; Fluffs upstairs in
  the abandoned house (wiki map polygon 3185-3190 x 3412-3416, plane 1; ladder 24354/24355 at 3187,3415).
- Bucket of milk (1927) -> bucket (1925); doogle leaves (1573, five world spawns south of the house) on raw sardine
  (327) -> doogle sardine (1552); Fluffs eats it.
- Jiggling crate: varbit 9677 (varp 2176 bits 0-2) picks the crate: 1 -> 110054 (3194,3411), 2 -> 110055 (3196,3411),
  3/4/5 -> 110056 (3194,3414); Search gives three little kittens (13236); use on Fluffs -> she runs home.
- Gertrude with four free spaces: Cooking XP lamp 41352 (1,525 XP, "Cooking XP lamp (Gertrude's Cat)"), a random pet
  kitten (1555-1560, `Cat` page: "players get a kitten of a random colour"), chocolate cake 1897, stew 2003, 1 QP.

### Completion pipeline

`Native950QuestRegistry.complete(player, key)`: send the quest's own vars and varp 1297, open the completion screen with
the cache quest name, play Quest Complete 3 (pinned), print the achievement chat line. Migrate all seven quests.

## (c) Out of reach or deliberately not built (reason)

- Cutscenes: Ernest's transformation and Fluffs running home are narrated (no verified cutscene/camera packets).
- Kitten as a follower that grows (feed/stroke) and the ring-of-charos kitten picker: pets have no native follower
  (#38) and the picker interface is unbound; the kitten is delivered as the backpack item.
- Draynor Manor front door one-way rule and the first-entry sign prompt: the inside refusal text is unpublished and the
  "first time" flag has no cache varbit; generic navigation keeps today's behaviour.
- The level-11 skeleton that attacks when the tube is taken: the placed Skeleton 3291 exists; no forced aggression.
- Door conditions for lever states the wiki's solution never visits are unpublished (see the implementation report
  for the derived rule).
- Completion interface 1244 vs 277/380: decode if time remains.
