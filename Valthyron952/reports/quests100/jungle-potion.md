# Jungle Potion (QUESTS100 pilot wave)

| | |
|---|---|
| Quest | Jungle Potion (members, Novice, 1 QP) |
| Catalogue key / definition | 66 / 59 (varp 2484, started 1, completed 12) |
| Module | `game/com/rs/game/player/client/Native950QJunglePotion.java` (row already in `Native950QuestModuleTable`) |
| Acceptance | `game/com/rs/game/player/client/Native950QJunglePotionAcceptance.java` |
| JUnit | `tests/modern947/Native950QJunglePotionTest.java` |
| Pins | `resources/native950/quest-66-950.properties` (75 pins, `tools/quest/QuestPinGen.java`; round 2 added the 30 villager NPCs 2504-2533, varp 3139 and varbits 16203-16212) |
| Probes | `tools/quests100/JunglePotionProbe.java` (items/NPCs/objects/production records/map), `tools/quests100/JunglePotionWallProbe.java` (reachable cavern walls), `tools/quests100/JunglePotionVillagerProbe.java` (round 2: villager multi-NPCs and their varbits) |
| Branch / worktree | `q/jungle-potion` / `temp/quests100/wt/jungle-potion` (base `b5f9144`) |
| Sources | RS3 wiki `Jungle Potion`, `Jungle Potion/Quick guide`, `Transcript:Jungle Potion`, `Transcript:Trufitus`, `Map:Jungle Potion`, `Map:Pothole Dungeon`, the object/item/NPC pages (all read 23 Sep 2026) |

## Result

```
PASS Jungle Potion: 1284 checks, 266 encrypted inputs, 18 in-memory save/relog rounds, 179 dialogue lines, 9 negative controls; opening branches, Not Right Now, Herblore 3 gate, Accept; five herbs searched (before/after asked, full backpack), cleaned (level 3 + client quest gate), refused grimy/missing/non-wall, handed over (veto, replay); 'Other items' on Trufitus; Pothole Dungeon both ways, a jogre killed, a picked wall regrowing (a stale Search of the old wall id refused); reward held at stage 11 with a full backpack; 0 -> 1 QP, 775 Herblore XP lamp; post-quest Trufitus, Imiago and the ten Tai Bwo Wannai villagers per viewer (hidden at stage 0, 9 and for a stranger, drawn once complete, lamp owed or not), herb collection coins; the uninterrupted last hand-over completing in one conversation; a vetoed lamp owed, kept over a relog, refused with a full backpack, claimed once; Jungle Potion steps aside for a later Trufitus quest once nothing is owed; 4 malformed rows; every negative control is a real input for a skipped step
```

(Round 1 of verification added the uninterrupted completion, the owed-lamp claim, Trufitus's "Other items" lines, the
hand-off to later Trufitus quests and nine real-input negative controls; see "Verification fixes (round 1)" below. Round 2
hid the ten Tai Bwo Wannai villagers until the quest is complete and made the picked-wall stale input a real one; see
"Verification fixes (round 2)".)

## Stage mapping (varp 2484)

The cache pins the odd values: the clean herbs carry a production record whose second requirement is type 62 with ids
25-29 (params 2641/2646); the client's requirement check (script 7106 -> script 7163, decoded with
`Valthyron952/tools/death2/cs2_decode_950.py`) answers those ids as `varp 2484 >= 1 / 3 / 5 / 7 / 9`. So those are the
stages at which Trufitus has asked for each herb (the client lets you clean it from then on). No other client script
reads varp 2484. Multi-NPC 871 (Imiago) is drawn at 12-13. The even values and 11 are chosen inside the range, monotonic.

| Value | Meaning | Evidence |
|---|---|---|
| 0 | not started | - |
| 1 | asked for snake weed (cache started value) | catalogue var row; script 7163 id 25: `varp 2484 >= 1` |
| 2 | snake weed found (first vine search) | chosen (between 1 and 3) |
| 3 | snake weed given, asked for ardrigal | script 7163 id 26: `>= 3` |
| 4 | ardrigal found | chosen |
| 5 | asked for sito foil | id 27: `>= 5` |
| 6 | sito foil found | chosen |
| 7 | asked for volencia moss | id 28: `>= 7` |
| 8 | volencia moss found | chosen |
| 9 | asked for rogue's purse | id 29: `>= 9` |
| 10 | rogue's purse found on a cavern wall (the wiki's "it must be from the walls") | chosen |
| 11 | all five herbs returned; the lamp waits for a free backpack space (Transcript: "Talking to Trufitus again if the conversation was interrupted") | chosen |
| 12 | complete; Imiago drawn | cache completed value; multi-NPC 871 `12-13 -> 8041` |

Flags are always 0 (bit 30 DELIVERED at 12 is the framework's). `legal(stage, flags)` = `flags == 0 && 0 <= stage <= 12`.

## Quick guide steps

| # | Quick guide step | Implementation | Acceptance (section) |
|---|---|---|---|
| 1 | Talk to Trufitus in his house NE of Tai Bwo Wannai; options 3, 1, Accept | `interactNpc` -> `Native950QuestScript` with the full opening of Transcript:Jungle Potion (bwana/peace/proposition branches, Tai Bwo Wannai, where is everyone, Goodbye), `accept(...)` -> registry gate (Herblore 3) -> stage 1 | D: every branch, Not Right Now, the Herblore 1 refusal, a walked-away Accept, the real Accept, a replayed answer, relog |
| 2 | Search a marshy jungle vine (SW) for grimy snake weed | `useObject` on 2575 option 1: nothing before stage 1 ("Unfortunately, you find nothing of interest."), then "You search the vine..." + item box 1189 with the herb (exchange; the first one sets stage 2); full backpack -> "You find a herb, but have no place..." | C (before start), 1 (full backpack, found, a second herb) |
| 3 | Clean the herb | "Clean" claimed for 1525/1527/1529/1531/1533 -> `Native950ProductionAction` with the clean herb's own cache record (Herblore 3, 2.5 XP) gated like the client (script 7163) | 1 (level 2 refused, quest gate refused for ardrigal at stage 2, level 3 cleans: XP through `Skills.addXp`) |
| 4 | Give Trufitus the clean snake weed ("Of course!") | per-herb menu "Of course! / What's the clue again? / Farewell."; clean herb -> exchange (herb out, next stage) -> item box "You give the snake weed to Trufitus." + his lines; grimy -> "I don't recognise that grimy herb, bwana."; none -> "Please don't try to deceive me..." (back to the menu for snake weed, as the transcript) | 1 (deceive, grimy, clue, veto keeps herb + stage, hand-over, replayed "Of course!" refused) |
| 5 | Palm trees NE: grimy ardrigal; clean; give | palm 2577 (asked at 3, "You find nothing of significance." before) | C/1 (before asked), 2 (skip-the-search negative control, clue returns to the menu, hand-over) |
| 6 | Scorched earth S: grimy sito foil; clean; give | 2579 (asked at 5) | C, 3 |
| 7 | Rocks in the mine SE: grimy volencia moss; clean; give | 2581 (asked at 7) | 4 |
| 8 | Search the rocks by the shore, "Yes, I'll enter the cave." | 2584 option 1: box "You search the rocks and find an entrance into some caves." -> menu "Would you like to enter the caves?" -> Yes: box, then `useStairs(-1, 2826,9522)`; No: "You decide to stay where you are!" | 5 (both answers, arrival tile) |
| 9 | (Optional) kill a jogre | the Pothole Dungeon's 12 jogres placed (see NPC placement); ordinary native combat | 5 (`kill` through the native combat owner) |
| 10 | Search a fungus covered Cavern wall for grimy rogue's purse | 32106 option 1 (asked at 9, stage 10 on the first); the wall becomes Fungus pattern 32107 for 100 ticks (`World.spawnTemporaryObjectWithReplacement`, the Archaeology depletion path) | C (before), 5 (found; the picked wall published to the client as LOC_ADD 32107 via `Native950ObjectsView`, a stale Search of the old wall id 32106 on the picked tile refused with herb and stage unchanged, regrown after 100 ticks and re-published, a real Search then finds a second herb) |
| 11 | Clean; climb out | hand holds 2585 "Climb": "You climb the rocks to get back out." + `useStairs(-1, 2824,3120)` | 5 |
| 12 | Give Trufitus the clean rogue's purse; quest complete | accepted only at stage 10, i.e. after a cavern wall has been searched (at stage 9 any clean rogue's purse gets the "deceive" line; the proof is the wall search, not the herb itself - see Limitations); exchange -> stage 11 -> his three lines -> free slot ? `Native950QuestRewards.complete` (lamp 39920) : "To complete Jungle Potion, you need a free space in your backpack." (stage stays 11); talking again at 11 replays "Most excellent, bwana! ..." and retries | 5 (a purse before any wall search refused: negative control), "D: the Quick guide's own last step" (wall searched, herb cleaned, handed over, quest completed in the same conversation: stage 12 + DELIVERED, lamp, completion screen), H (interrupted after the hand-over, relog, full backpack held at 11 with the message and no reward: negative control, relog), I (completion screen "1 Quest Point<br>775 Herblore XP lamp", Quest Complete 3, achievement line, lamp rubbed for 775 Herblore XP, relog with QP), H-owed (a vetoed lamp owed, relog, full-backpack claim refused, claimed once) |

## Ids (all verified by name in `dumps/*.txt` / the cache and pinned in `quest-66-950.properties`)

| Kind | Id | Name / fact |
|---|---|---|
| NPC | 740 | Trufitus ("Talk to" at slot 1) |
| NPC | 871 | multi-NPC, varp 2484, forms 12-13 -> 8041 (all others hidden) |
| NPC | 8041 | Imiago ("Talk to" at slot 3) |
| NPC | 113, 3449, 3450 | Jogre, level 57, "Attack" at slot 2 |
| NPC | 2504 + 3i (i = 0..9) | the ten villager multi-NPCs (unnamed), varbit 16203 + i, 9 forms: 0 -> hidden, 1 -> 2505 + 3i, 2-7 -> 2506 + 3i, fallback hidden |
| NPC | 2505/2506, 2508/2509, 2511/2512, 2514/2515, 2517/2518, 2520/2521, 2523/2524, 2526/2527, 2529/2530, 2532/2533 | Sharimika, Mamma Bufetta, Layleen, Karaday, Safta Doc, Gabooty (also Trade-Co-op, Trade-Drinks), Fanellaman, Jagbakoba, Murcaily, Rionasta (also Send-parcel); "Talk to" at slot 1 |
| Varbit | 16203-16212 | varp 3139, bits 3i..3i+2 (villager i); nothing in the engine writes varp 3139 |
| Item | 1525/1527/1529/1531/1533 | Grimy snake weed / ardrigal / sito foil / volencia moss / rogue's purse (option 1 "Clean") |
| Item | 1526/1528/1530/1532/1534 | Clean ...; production record params 2640=9 (Herblore), 2645=3, 2696=9, 2697=25 (2.5 XP), 2655=grimy id, 2665=1, 2641=62, 2646=25..29 |
| Item | 39920 | Herblore XP lamp: Rub, param 58=7750 (775 XP), 4242=15 (Herblore), 124=3 |
| Object | 2575 / 2576 | Marshy jungle vine (Search) / picked form |
| Object | 2577 / 2578 | Palm tree (Search) / without ardrigal |
| Object | 2579 / 2580 | Scorched earth (Search) / non-interactive |
| Object | 2581 / 2582 | Rock (Search) / without volencia moss |
| Object | 2584 | Rocks (Search) at 2824,3118 - the Pothole Dungeon entrance |
| Object | 2585 | Hand holds (Climb) at 2827,9522 |
| Object | 32106 / 32107 | Fungus covered Cavern wall (Search, 21 walls on the map) / Fungus pattern |
| Script | 7106, 7163 | the client's production requirement check (type 62 -> varp 2484 thresholds) |
| Varp | 2484 | the quest variable (pinned by `quest=66`) |

Map placements read from the cache map (probe): vines at the 20 wiki tiles, scorched earth 2784,3067 / 2789,3047 /
2790,3049 / 2791,3047, rocks 2850,3035 / 2851,3033 / 2851,3036, palms 2864,3118 / 2870,3115 / 2873,3116 /
2877,3120 / 2878,3115, the 21 walls and 6 fungus patterns at the wiki's tiles.

## NPC placement

| NPC | Decision | Evidence |
|---|---|---|
| Trufitus 740 | standing (cities/taibwowannai, 2809,3086); used, not placed | `npc_where.py Trufitus`; acceptance `liveWorld` + `expectPlacedOnce` |
| Imiago 8041 | standing (cities/taibwowannai, 2795,3104) as the concrete child of multi-NPC 871; the module's `visible` hook hides him for every viewer below stage 12, as the cache does | acceptance: hidden before the quest, drawn after it, still hidden for a second (stage 0) viewer beside him |
| The ten villagers (Sharimika 2505 at 2794,3076,1; Mamma Bufetta 2508 2794,3076; Layleen 2511 2786,3074,1; Karaday 2514 2799,3084; Safta Doc 2517 2790,3100; Gabooty 2520 2794,3065; Fanellaman 2523 2759,3096; Jagbakoba 2526 2799,3047; Murcaily 2529 2816,3083; Rionasta 2532 2782,3094) | standing (cities/taibwowannai) as the form-1 children of multi-NPCs 2504-2531; used, not placed. The module lists both children of each (20 ids) in `npcIds()` and its `visible` hook hides them (id offset + Tai Bwo Wannai box 2740-2830 x 3030-3115, O(1)) for every viewer until the quest is complete (stage 12, lamp owed or delivered), as the cache does at varp 3139 = 0. The box keeps the same ids placed elsewhere (ShopSafety's Gabooty at Lumbridge) out of the rule | acceptance B: each stands exactly once; C: each hidden (not in NPC_INFO, not clickable) for the stage-0 player standing beside it; stage 9 (rewound): Rionasta hidden; owed lamp: Gabooty drawn; J: each drawn for the completed player and hidden for a stage-0 stranger beside it |
| 12 jogres | missing from the live world (spawn index: none in the Pothole Dungeon); placed by `spawns()` from the wiki's Jogre LocLine (map 13), converted by (+2560, +9407) - the offset the same map gives the cavern walls, whose world tiles are in the cache (map 13 (271.5, 83) = wall at 2831,9490); wander 5 like the city tables' Karamja jogres; dedupe radius 2 | acceptance B: exactly 12, second pass 0, then the live drain places none and each stands once; one killed through native combat |

## Rewards

* 1 quest point (cache definition, varp 1297), completion screen lines = cache params 7818-7823: `775 Herblore XP lamp`.
* Herblore XP lamp 39920 (listed in `itemIds()`, routed to `Native950QuestLamps`: 775 Herblore XP, minimum level 3).
* Imiago (the calquat gardener, "Access to a gardener for calquat trees") is drawn only after completion. The gardener's
  protection itself is NOT gated: it is paid through the calquat patch, which does not check this quest (see Limitations).
* The herb collection (Transcript:Trufitus): after the quest a clean quest herb used on Trufitus is swapped for 1-4 coins.
* The villagers return (wiki Tai Bwo Wannai: "Very few villagers appear until after players have completed Jungle Potion"):
  the ten villagers above, among them Gabooty (his two stores) and Rionasta ("Access to use Rionasta for parcel service"),
  are drawn and clickable only once the quest is complete. The parcel service itself does not exist (see Limitations).
* Given with a free slot only (wiki); a controller veto at completion leaves it owed, shown on the completion screen
  ("Make room in your backpack, then collect your lamp from Trufitus."), and Trufitus hands it over exactly once
  (`Native950QuestRewards.claim`; proved in the acceptance's owed section).

## Limitations (honest)

* **Calquat protection is not gated by Jungle Potion.** Wiki (Imiago): "After completing Jungle Potion, players can pay him
  eight poison ivy berries and he will keep the calquat tree free from disease." In this engine the gardener is paid
  through the patch, not through Imiago: `Native950Farming.choices` offers "Pay gardener (8 x Poison ivy berries)" on
  the calquat patch (object 7807, crop row 5290 `protectPayment 6018:8`, `Native950FarmingPatches.gardenerProtects`
  includes CALQUAT) and `Native950Farming.protect` performs it, neither checking any quest. So a player without the quest
  can pay a gardener who is hidden from them. `Native950Farming` is a shared file outside this module; the fix belongs
  to the coordinator (see Friction 12: a per-patch "gardener available" predicate quest modules can answer would let
  this module gate patch 7807 on varp 2484 = 12).
* The hardwood grove needs no Jungle Potion: its doors (9038 at 2817,3083 and 9039 at 2817,3084, options Open /
  Quick-pay(100)) exist and the generic door handler opens them for anyone, and the wiki's Hardwood grove page says "The
  Jungle Potion quest is not required to enter the Hardwood grove." The 100-trading-stick fee is outside this quest.
  Tai Bwo Wannai Cleanup does not exist in this engine. Rionasta (2532) stands at 2782,3094 (the wiki's post-quest hut);
  the cache does not gate him on varp 2484 but on varp 3139 (multi-NPC 2531, varbit 16212: 0 hides him), and so from
  round 2 the module draws him, like the other nine villagers of that varp, only once Jungle Potion is complete. His
  parcel service ("Send-parcel", slot 3) is not implemented anywhere in the engine, so that listed reward is only his
  presence. The module does not write varp 3139: the client is sent the concrete children, never the multi-NPCs, so the
  server-side `visible` hook is the whole gate (as for Imiago). Values 2-7 of those varbits (the second child of each
  villager; neither the wiki nor the engine says what sets them) are not used.
  Music unlocks are the region music owner's, not this module's.
* **The rogue's purse check is the stage, not the herb.** The wiki says a rogue's purse from Shades of Mort'ton, the Grand
  Exchange or a drop cannot be used: "It must be from the walls." The engine cannot tag an item with where it came
  from, so the proof is the wall search (stage 10): before any wall has been searched every clean rogue's purse is
  refused; after a wall has been searched any clean rogue's purse is taken (e.g. one bought after the wall herb was
  dropped).
* Only the cavern wall depletes (the wiki gives its 100-tick regrowth). The other four objects have "picked" forms in the
  cache (2576/2578/2580/2582) but the wiki gives no rule for them, so they stay searchable.
* No search/climb animations and silent dungeon moves (`useStairs(-1, ...)`): no verified sequence for these.
* The dungeon arrival (2826,9522, beside the hand holds) and surface exit (2824,3120, north of the entrance rocks) are
  chosen free tiles; the wiki gives none.
* The transcript's warning pop-ups ("Unfortunately, you find nothing of interest.", "To complete Jungle Potion, you need a
  free space in your backpack.") are game messages only (no verified pop-up interface).
* Start refusal uses the shared gate's wording ("You need level 3 Herblore before you can start Jungle Potion.") rather
  than the transcript's "You do not meet the requirements to start : 'Jungle Potion'." plus its warning pop-up
  (foundation-wide, `Native950QuestRequirements.java:99-104`; left to the coordinator, Friction 10).
* Accept is the foundation's Accept/Not Right Now menu (retail opens the Quest Overview; APPROXIMATED in the foundation).
* The cleaning refusal before Trufitus asks ("You need to make further progress in Jungle Potion before you can clean
  this herb.") is local wording; the gate itself is the client's (script 7163).
* A rogue's purse handed over before any wall has been searched gets the "Please don't try to deceive me" line: the wiki
  only says it is refused, not with which words.
* A clean quest herb used on Trufitus before completion opens the same conversation as Talk to (the wiki documents only
  the post-quest collection and "Other items"). Any other item used on him (a grimy quest herb, the lamp...) gets
  Transcript:Trufitus "Other items": the game message "You hand over the item." and his "I'm sorry Bwana but I just
  don't have a use for that!"; nothing is taken. This claim yields to any other module that claims that item on
  Trufitus (Shilo Village shows him its finds).
* Post-quest Trufitus uses the "Before talking to Timfraku" lines (Tai Bwo Wannai Trio is not implemented, so the "After
  talking to Timfraku" line is not reachable). **Hand-off:** Transcript:Jungle Potion sends his post-quest dialogue to Tai
  Bwo Wannai Trio, and Shilo Village also talks through him. At stage 12 with the lamp delivered this module claims his
  Talk-to only while no other module claims it; once Tai Bwo Wannai Trio or Shilo Village claims him, Jungle Potion steps
  aside (no permanent "Jungle Potion" chooser entry), and the chooser's "Talk about something else." still plays his
  ordinary transcript, which is the same four post-quest lines (`npc-transcripts-950.tsv` rows "Trufitus"). While the lamp
  is still owed Jungle Potion keeps its entry. Those modules should record the same hand-off in their reports.
* Achievements (Jungle Potion achievement, "It's a Jungle Ogre", Karamja diary) are not implemented by this module.
* The female "bwana" line is implemented but the acceptance drives a male character.
* Production XP goes through `Skills.addXp`, i.e. the server's 3.5x non-combat rate (the lamp's 775 is exact).

## Shared edits

None. Only new files: the module, its acceptance, the JUnit test, the pin file, two probes and this report.

## Tests

| Command | Result |
|---|---|
| `q_compile jungle-potion && q_run jungle-potion com.rs.game.player.client.Native950QJunglePotionAcceptance` | PASS (line above), ~23 s; round 2: PASS, 1284 checks, ~28 s |
| `q_test jungle-potion Native950QJunglePotionTest` | OK (4 tests; round 2 re-run OK) |
| `q_compile_full jungle-potion` | full compile OK (round 1: re-run, OK; round 2: re-run, OK) |
| `gate.sh accept --tree <abs wt> --classes <abs out>/jungle-potion-full` on Native950QJunglePotionAcceptance, QuestPipeline, QuestModules, QuestHelpers, QuestSeam, Quests, QuestKitSelfTest, GertrudesCatKit, ErnestTheChicken, CityPopulation, Herblore, Production | 12 passed, 0 failed (round 1 re-run: 12 passed, 0 failed; round 2, label `jungle-potion-r2`, plus ShopSafety: 13 passed, 0 failed) |
| `gate.sh junit --classes out/jungle-potion-full` | OK (2707 tests, 279 suites; master baseline 2678); round 1 re-run (absolute paths): OK (2707 tests, 279 suites); round 2 re-run: OK (2707 tests, 279 suites) |
| Mutants (module edited, acceptance re-run, then reverted): rogue's purse accepted from anywhere; Imiago always drawn; searching ignores the asked stage | all three FAIL the acceptance at the matching check |
| Round 1 mutants (`Q_OUT=jp-mut`, module edited, reverted with `git checkout`): M8 last hand-over does not finish; M1 owed lamp never claimed; Other items not claimed; JP never yields; JP yields even while the lamp is owed; rogue's purse accepted from anywhere | all six FAIL: "quest 66 at stage 12, got 11"; "chat line 'You need 1 free backpack space to collect your reward.' ... got []"; "chat line 'You hand over the item.' ... got [Using Grimy snake weed on Trufitus has not been ported yet.]"; "transcript line 'menu: Select an option. \| A later quest \| Talk about something else.' ... got [menu: Select an option. \| Jungle Potion \| A later quest ...]"; "menu [A later quest, Talk about something else.] has no 'Jungle Potion'"; "negative control: a rogue's purse handed over before any cavern wall is searched was not detected" |
| Round 2 mutants (`Q_OUT=jp-mut`, reverted with `git checkout`): villager rule removed from `visible`; villagers always hidden | both FAIL: "NPC 2505 at 2794,3076 sent to kit66's client = false, got true"; "... = true, got false" |
| `q_check_eol jungle-potion` | 0 rewritten files (round 2: 0) |

## Friction (for the coordinator, pilot wave)

1. **Kit `cont()` cannot answer the item box.** `Native950QuestAcceptanceKit.java:654` sets `lastComponent = face == 1186 ? 8 : 15`,
   so for face 1189 the fixture sends 1189:20 (right) but `decodedDialogue` then asserts component 15 and fails; `dialogue()`
   (`:641`) stops at an item box; `pump()` (`:1112`) never records 1189:3 text in the transcript. Every search/hand-over
   box in this quest needed the workaround `expectFace(1189).expectText(1189, 3, text).respond(1189, 20, -1)`. Fix: treat 1189
   like the other continue faces (component 20) and record "item: <text>". `notes/QUEST-PRESENTATION-950.md:18` says "the
   fixture's cont() answers it", which is true only for the raw fixture.
2. **"box:" transcript pages carry the engine's `<p=1>` prefix** (`Dialogue.sendDialogue`): `expectTranscript("box: ...")`
   must include it. Not in QUEST-TESTING-950.md gotchas; strip it in `pump()` or document it.
3. **Production XP is multiplied.** `Skills.java:487` (`levelXpMultiplier`: 3.5 non-combat, 7.0 combat) applies to every
   production/skilling action, so `expectXp` of a cache XP value fails (2.5 -> 8.75). Worth a line in QUEST-TESTING-950.md
   (lamps via `addNative950RewardXp` are exact).
4. **The template wipes real skill requirements.** `notes/Native950QTemplateAcceptance.java:47` does
   `finally { q.skills.clear(); }` after pushing a fake requirement; for a quest that has its own skill requirement (Jungle
   Potion: Herblore 3) this deletes it from the catalogue for the rest of the run. Remove only the added row.
5. **World-object changes are invisible to the kit.** The fixture never runs the session's object view
   (`Native950Session.java:326`, `objects.refresh(player)`), so LOC frames of a depleted/replaced loc are not in `f.frames`.
   I built a local `Native950ObjectsView` in the acceptance to prove the LOC_ADD. A kit `expectLoc(tile, id)` would help
   every quest with depleting scenery or opened doors.
6. **The dossier's blocker was wrong in a useful way.** "Grimy quest herbs have no cleaning code" - the cache DOES have
   the cleaning records (params 2640-2697) plus a quest requirement (type 62, ids decoded by client script 7163 as
   per-quest var thresholds); `Native950HerbloreAssets` simply did not admit them. A generic type-62 decoder in the
   production tables would give every quest-locked recipe its client gate; here the module builds the recipe itself.
   Script 7163 is also a good source of intermediate stage values for other quests (a switch of requirement id -> varp/varbit
   threshold).
7. **Default spawn dedupe radius 8** (`Native950QuestSpawns.java:56`) silently drops same-id monster rows closer than 8
   tiles (dungeon populations); the long form with a small radius is needed. Worth a note in QUEST-AUTHORING section 6.
8. **Concrete children of quest-gated multi-NPCs stand for everyone.** The city tables placed Imiago 8041 (child of 871,
   hidden until varp 2484 = 12) unconditionally; the module's `visible` hook fixes it for this quest, but other city rows
   may be children of other quests' multi-NPCs. A survey (city rows whose id appears as a multi-NPC child in
   `quest-morphs.json`) would find them.
9. **Wiki dungeon maps use map-local coordinates** (Jogre LocLine `mapID=13`): convert with an offset derived from an
   object whose world tile the cache map confirms. A table of mapID offsets in `understand/SPAWNS.md` would save time.
10. Shared gate wording differs from the RS3 transcript ("You do not meet the requirements to start : '<Quest>'.",
    `Native950QuestRequirements.java:99-104`).
11. Tooling: `q_compile` prints "into out/<name>" even with `Q_OUT` set (`tools.sh:94`); the JUnit gate took about 16 minutes
    under machine load (the test javac is not slot-limited but competes with ~12 agents).
12. **(round 1) Farming has no quest hook for gardeners.** `Native950Farming.java:314-315` offers "Pay gardener" and
    `:460-469` (`protect`) performs it with no quest check, so a quest-gated gardener (Imiago: calquat after Jungle Potion)
    cannot be gated from a module. A generic per-patch "gardener available" predicate (e.g. a `Native950QuestHooks` query
    that modules answer for a patch object id) would let this module gate calquat patch 7807 on varp 2484 = 12; other
    quest-gated gardeners probably have the same gap.
13. **(round 1) `gate.sh` needs absolute paths.** `gate.sh:19` puts `--classes` on the classpath as given and `:49` runs java
    after `cd "$TREE"`, so the relative form AGENT-BRIEF shows (`--classes out/<name>-full`, run from `temp/quests100`)
    fails every acceptance with "Could not find or load main class". Resolve both paths to absolute in gate.sh (or say so
    in the brief).
14. **(round 1) No "fallback" claim for shared NPCs.** A quest that keeps an NPC's post-quest lines but should give way to a
    later quest (Trufitus: Jungle Potion -> Tai Bwo Wannai Trio, Shilo Village) has no foundation way to say "claim only
    when nobody else does". This module asks `Native950QuestHooks.handlesNpc` / `acceptsItemOnNpc` itself behind a
    thread-local re-entrancy guard (`Native950QJunglePotion.java:195-206`, `:222`). A module-level priority (e.g. `default
    boolean fallbackClaim(Player, NPC)` consulted only when no primary module claims) would make this generic and cheaper.
15. **(round 1) Owed-reward testing notes for QUEST-TESTING-950.md.** `k.vetoAdds(() -> k.talk(npc))` plus
    `Native950QuestAcceptanceKit.rewardsOwed` drive the owed path well, but `talk()`/`open()` fail ("opens a conversation")
    when the claim's first step is an `act` that ends the script (a full-backpack claim), so `npc(n, "Talk to")` is needed
    there. `Native950QuestRewards.java:69` says "You do not have enough room for your reward" for a controller veto too,
    even when the backpack has room.
16. **(round 2) The dossier's morph table only covers the quest's own variable.** `understand/quest-morphs.json` lists the
    multi-NPCs driven by varp 2484 (Imiago 871) but not the ten Tai Bwo Wannai villagers (multi-NPCs 2504-2531, varbits
    16203-16212 on varp 3139), which no quest definition names but which the wiki ties to Jungle Potion. Nothing in the engine
    writes varp 3139, and `cities/taibwowannai` places their form-1 children for everyone, so they stood in the "empty"
    village before the quest. Friction 8's survey should cover every multi-NPC whose value 0 hides it and whose child a city
    table places (`catalogue-support/all-morphs.tsv` rows with `0:-1` joined to `npc-spawn-index.tsv`), not only quest
    variables, and the dossiers should list the ones inside a quest's area.
17. **(round 2) Stale-input checks on a replaced loc must send the OLD id.** `k.objectAs(tile, option, newId)` on an option-less
    replacement is refused whatever the module does (32107 has no options and is in no module's `objectIds()`; gotcha 16:
    a refusal proves only that something refused), so it proves
    nothing; `k.objectAs(replacement, option, oldId)` is the stale click a client that has not yet drawn the LOC_ADD sends,
    and `Native950Interactions.findObject` refuses it because it resolves the tile's effective slot. Worth one sentence
    beside gotcha 16 in `notes/QUEST-TESTING-950.md`.
18. **(round 2) `q_wiki` is slow in a loop.** Ten short NPC pages took over two minutes sequentially (about 12-15 s each);
    a batched `api.php?action=query&prop=revisions&titles=A|B|...` fetch in `tools.sh` would make surveys of a village's NPCs
    cheap.

## Verification fixes (round 1)

| # | Finding (severity) | Outcome |
|---|---|---|
| 1 | Calquat gardener payable without Jungle Potion; report silent (minor) | **Confirmed, documented.** Read `Native950Farming.java:314-315` / `:460-469` and crop row 5290 (`protectPayment 6018:8`): no quest check anywhere. `Native950Farming` is a shared farming file, so no edit here; Rewards now says the protection is not gated, Limitations has the full line, Friction 12 asks for a generic per-patch gardener predicate. Nothing for the acceptance to catch until that hook exists. |
| 2 | Wrong reason for not gating the hardwood grove (minor) | **Fixed (report).** Re-read the wiki: Hardwood grove "The Jungle Potion quest is not required to enter the Hardwood grove."; Rionasta "After Jungle Potion, he moves into the hut..." and `npc_where` places 2532 at 2782,3094 for everyone (no multi-NPC on varp 2484 but 871). The Limitations line now says the grove and its doors exist and open generically, need no Jungle Potion (fee out of scope), Cleanup is absent, Rionasta stands but has no parcel service. |
| 3 | Rogue's purse from anywhere accepted after any wall search; report overstated (minor) | **Confirmed, documented as an approximation** (the engine cannot tag an item's origin; the proof is the wall search, stage 10). Step-table row 12 and a new Limitations line now match the code. The stage-9 refusal is now a real-input negative control ("a rogue's purse handed over before any cavern wall is searched"), and the MROGUE mutant (accept at any stage) fails it. |
| 4 | Trufitus's "Other items" lines missing (minor) | **Fixed.** `acceptsItemOnNpc` claims any item on Trufitus (clean quest herbs keep their own branches) unless another module claims that item on him; `useItemOnNpc` sends "You hand over the item." and plays "I'm sorry Bwana but I just don't have a use for that!", taking nothing. Acceptance: a grimy snake weed during the quest and the lamp after it (message, line, item kept, no reward). The MOTHER mutant (claim removed) fails with the router's "Using Grimy snake weed on Trufitus has not been ported yet." |
| 5 | Start refusal uses the foundation's wording (minor, disclosed) | **Left to the coordinator** (foundation-wide, `Native950QuestRequirements.java:99-104`); Limitations and Friction 10 keep it disclosed. |
| 6 | Uninterrupted last hand-over never run; mutant M8 passed (major) | **Fixed.** New acceptance section "D: the Quick guide's own last step": stage 9 -> Search a cavern wall -> Clean -> "Of course!" -> item box -> his three lines -> stage 12 + DELIVERED, lamp in the backpack, purse gone, completion screen "1 Quest Point<br>775 Herblore XP lamp" with QP. Re-ran M8 (`join(out, finish(p, n))` -> `out`): FAIL "quest 66 at stage 12, got 11". |
| 7 | Owed-lamp claim never exercised; mutant M1 passed (minor) | **Fixed.** New section: stage 11 + `vetoAdds` Talk-to -> stage 12 flags 0, no lamp, the refusal message, completion screen with the owed line, `rewardsOwed`; relog keeps it owed; a full backpack -> "You need 1 free backpack space to collect your reward." and nothing changes; then the claim (through the shared chooser, see 9) -> DELIVERED, one lamp; two further Talk-tos give nothing more. Re-ran M1: FAIL "chat line 'You need 1 free backpack space to collect your reward.' ... got []". |
| 8 | Three vacuous negative controls (minor) | **Fixed.** All nine `expectFails` now send a real input for a skipped or premature step and assert the forbidden outcome: Accept after walking away; snake weed hand-over before a vine search; a palm searched before ardrigal is asked; ardrigal cleaned before it is asked; the ardrigal hand-over without a palm search (kept); the volencia moss hand-over before a rock search; a cavern wall searched at stage 7; a rogue's purse before any wall search; completion with no free backpack space. PASS line: "9 negative controls ... every negative control is a real input for a skipped step". |
| 9 | Trufitus's Talk-to claimed forever after the quest (minor) | **Fixed in the module.** At stage 12 with the lamp delivered, `handlesNpc` claims only when no other module claims his Talk-to (thread-local re-entrancy guard around `Native950QuestHooks.handlesNpc`); while the lamp is owed it keeps claiming. Acceptance registers a test-only "later quest" module (`registerTestModule`) that claims Trufitus: while owed the chooser shows "Jungle Potion \| A later quest \| Talk about something else." and the Jungle Potion entry pays the lamp; once delivered the chooser is "A later quest \| Talk about something else." (no Jungle Potion entry), the later quest's own item reaches it instead of "Other items", and "Talk about something else." still plays his post-quest lines. Correction to the evidence: Trufitus DOES have ordinary transcript rows (`npc-transcripts-950.tsv` rows "Trufitus", the same four post-quest lines), which is why the chooser has the "Talk about something else." entry. Mutants MYIELD (never yield) and MOWED (yield while owed) both FAIL. Tai Bwo Wannai Trio / Shilo Village should record this hand-off. |

Round 1 results: acceptance PASS (1210 checks at the time), `q_test Native950QJunglePotionTest` OK (4 tests),
`q_compile_full` OK, the 12-acceptance regression gate 12/0, the JUnit gate OK (2707 tests), six round-1 mutants all
caught, `q_check_eol` 0.

## Verification fixes (round 2)

| # | Finding (severity) | Outcome |
|---|---|---|
| 1 | Tai Bwo Wannai villagers visible before Jungle Potion; the report's Rionasta reason misleading (minor) | **Confirmed, fixed in the module.** Probe `tools/quests100/JunglePotionVillagerProbe.java` against the cache: multi-NPC 2504 + 3i (i = 0..9) has varbit 16203 + i, varp -1, 9 forms `[-1, 2505+3i, 2506+3i x6, -1]`; varbit 16203 + i is varp 3139 bits 3i..3i+2. Nothing in the engine writes varp 3139 and `cities/taibwowannai` places the ten form-1 children for everyone (npc_where). Wiki read for all ten: Gabooty ("In order to see him, players need to have completed the quest Jungle Potion"), Murcaily ("not visible until completing the Jungle Potion quest") and Rionasta ("After Jungle Potion, he moves into the hut") say it of themselves; the other seven pages are silent, but Tai Bwo Wannai says "Very few villagers appear until after players have completed Jungle Potion", the cache hides all ten the same way, and every one of their transcripts (`npc-transcripts-950.tsv`) opens with "thanks for helping out Trufitus commune with the gods Bwana. We've been able to return to the village thanks to your help." So all ten are hidden. `npcIds()` now lists both children of each (20 ids); `visible` hides a child inside the village box (2740-2830 x 3030-3115, id offset + box, O(1)) for every viewer until `finished(viewer)` (stage 12, lamp owed or delivered), as it already did for Imiago; the box keeps ShopSafety's Gabooty at Lumbridge unaffected. `verifyMore` checks each multi-NPC's varbit, forms and varbit bits and each child's name and Talk to; the pin file adds NPCs 2504-2533, varp 3139 and varbits 16203-16212 (34 -> 75 pins; the 34 old pins unchanged). Acceptance: B each villager stands exactly once (regions 11055/11056/11312 via `liveWorld`); C each hidden (not in NPC_INFO, not clickable) for the stage-0 player beside it; stage 9 (rewound) Rionasta hidden; owed lamp Gabooty drawn; J each drawn for the completed player and hidden for a stage-0 stranger beside it. Mutants: villager rule removed -> FAIL "NPC 2505 at 2794,3076 sent to kit66's client = false, got true"; villagers always hidden -> FAIL "NPC 2505 at 2794,3076 sent to kit66's client = true, got false". Report: the Rionasta sentence is corrected (Limitations), the Rewards list the villagers' return, the NPC placement and Ids tables list the ten. Rionasta's parcel service itself is still not implemented anywhere (Limitations). |
| 2 | Stale-input check on the picked cavern wall proves nothing (minor) | **Confirmed, fixed in the acceptance.** The check now sends the old wall id on the picked tile, `k.objectAs(pattern, 1, FUNGUS_WALL).expectRejected().expectItem(GRIMY_ROGUES_PURSE, 1).expectStage(ROGUES_PURSE_FOUND)`, and it passes: the router refuses it (`Native950Interactions.findObject` resolves the tile's effective slot, 32107). The real Search of the regrown wall afterwards stays the positive control (the same encrypted click, then accepted: a second herb). No module mutant can reach this check (the router refuses before the module), so the positive control is its proof of teeth; the depletion itself is guarded by the LOC_ADD 32107 check and the 32107 lookup. Friction 17 asks for the gotcha note. |

Round 2 results: acceptance PASS (1284 checks, line above), `q_test Native950QJunglePotionTest` OK (4 tests),
`q_compile_full` OK, the regression gate 13/0 (the 12 above plus ShopSafety, which places Gabooty 2520 at Lumbridge),
the JUnit gate OK (2707 tests, 279 suites, label `jungle-potion-r2`), both round-2 mutants caught, `q_check_eol` 0.

## Time spent

About 2 hours (reading/survey 40 min, cache/script decoding 20 min, module 30 min, acceptance and gates 30 min).
Verification round 1: about 1 hour.
Verification round 2: about 45 minutes.
