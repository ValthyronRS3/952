# Plague City (QUESTS100 pilot wave)

| | |
|---|---|
| Quest | Plague City (members, Novice, 1 QP, Elf (Prifddinas) series 1) |
| Catalogue key / definition | 83 / 58, varp 2386 {started 1, completed 29} |
| Module | `game/com/rs/game/player/client/Native950QPlagueCity.java` (+ `Native950QPlagueCityDialogue.java`) |
| Pins | `resources/native950/quest-83-950.properties` (80 pins, QuestPinGen; round 1 added the Plague's End multi-NPCs 19596/19603, varbit 23201 and the route's ladder/door/staircase) |
| Acceptance | `Native950QPlagueCityAcceptance.java`; JUnit `tests/modern947/Native950QPlagueCityTest.java` |
| Branch | `q/plague-city` (worktree `temp/quests100/wt/plague-city`), base master b5f9144; fixes: see "Verification fixes (round 1)" and "(round 2)" |
| Sources | RS3 wiki `Plague City`, `Plague City/Quick guide`, `Transcript:Plague City`, plus the NPC/item/scenery pages named below, read 23 Sep 2026 |

## Step table (Quick guide order)

| # | Quick-guide step | Implementation | Acceptance proof (real inputs) |
|---|---|---|---|
| 1 | Talk to Edmond (What's happened to her? / Accept) | garden Edmond 714, transcript "A Father's Concern", `Native950QuestScript.accept` | decline, requirement gate (Cooking 99 pushed), walked-away answer refused, Not Right Now, Accept -> stage 1 on the wire, replayed Accept refused, relog |
| 2 | Talk to Alrena, give the dwellberries | Alrena 710; berries -> gas mask in one `Native950QuestExchange` (stage 1 -> 2); item boxes 1189 | no-berries lines, a walk-off before the hand-over (replay refused, nothing moved), `vetoDeletes` keeps berries and stage, then the exchange; relog |
| 3 | Pick up the picture from the table | the world item spawn 1510 at 2576,3334 (`data/items/worldSpawns.json`, live) | encrypted ground Take |
| 4 | Talk to Edmond | "Good stuff, now for the digging..." (2 -> 3) | stage 3 |
| 5 | Equip the gas mask | generic Wear | `item(GAS_MASK, "Wear")` before the pipe |
| 6 | 4 buckets of water on the mud patch | item-on-object on the mud patches 2531 (and 2532's 11418 form): bucket of water -> bucket per exchange, stages 3,4,5,6 -> 7; transcript messages | each bucket through item-on-object, messages, bucket counts, a relog after two, "You see no reason..." before the start and after the fourth |
| 7 | Dig the mud patch | object Dig on 2531 or the spade's backpack Dig next to the patch; before stage 7 the spade box "The ground is rather hard."; at 7 the soil crumbles: stage 8, the player lands at 2518,9759, varbits 11264/11266 = 1, The Cellar Dwellers unlocked, Edmond's sewer lines | both Dig routes refused before 7, a forged dug-hole click refused, the dig into the sewer, varbits on the wire, the garden Edmond hidden and the sewer Edmond shown (also per viewer: a stage-0 player sees the opposite), relog; Climb-down on the dug hole (11417) and Climb on the mud pile 2533 both ways |
| 8 | Try the grill on the pipe | 11422 drawn as 11423 "Grill" (Open): "The grill is too secure..." (flag GRILL_TRIED); the pipe says "There is a grill blocking your way." | both messages, flag on the row, Edmond's rope line |
| 9 | Use a rope on the grill, talk to Edmond | rope on the grill OR on the pipe behind it (the main wiki page: "use a rope on the pipe") consumed (8 -> 9, varbit 11268 = 1, ropes drawn), item box; any other item on the patch, pipe, grill, mud pile, barrel, wardrobe or manhole: "Nothing interesting happens."; Edmond "Alright, let's get to it..." starts a `Native950QuestScene`: "1...", "2...", "3...", "Pull!" (player overhead chat), the grill goes (9 -> 10, 11268 = 2), "Whew!" (Edmond), then his Jethick directions | a real walk from the landing to the grill; a bucket on the pipe, a spade on the grill, a rope on the mud pile, and (round 2) a spade on Alrena's wardrobe closed and open, the small key on the plague-house barrel from 2535,3268, a bucket on the square's manhole closed and open from 2529,3304 (encrypted opcode 90 from the reached tile: "Nothing interesting happens.", item kept, nothing opened or climbed); rope item-on-object, the rope multiloc form on the wire, relog, the scene active for its beats, the player's "1...", "2...", "3...", "Pull!" read from the 950 PLAYER_INFO mask block of each tick, Edmond's "Whew!" in NPC_INFO, stage 10 only after them (negative control), the grill form gone, a forged grill click refused afterwards, relog; rope on the pipe staged at 8 after the quest |
| 10 | Climb the pipe with the gas mask on | Climb-up 2542: without the mask Edmond's "I can't let you enter the city without your gasmask on."; with it "You climb up through the sewer pipe." -> 2529,3304 (10 -> 11). After the quest the mask is still needed until Biohazard (key 21) is complete (RS3 wiki Pipe / Gas mask): a plain refusal line | both, position checked, relog; post-quest: refused without the mask, climbs with it, climbs without it once Biohazard reads complete |
| 11 | Use the picture on Jethick, accept the book | Jethick 19644 (Talk-to form of multi-NPC 725): picture item box, Rehnisons' lines, the errand menu; book produced (11 -> 12) | no-picture lines, "So who's in charge", item-on-NPC with a full backpack (refused, nothing changes), then the book; replay refused; the "already has the book" branch; relog |
| 12 | Talk to Martha or Ted in their house | Rehnison door 2537 (quest-gated): "Go away. We don't want any.", with the book Ted lets the player in (book consumed, 12 -> 13); Ted/Martha lines (13 -> 14) | door refused at stage 0, the book at the door, player inside, both parents, Billy's line, relog |
| 13 | Go up and talk to Milli | Milli 724 (14 -> 15), later lines; claimed from 13 (round 2): upstairs before her parents she answers with the transcript's "Talking to Milli again" lines, no stage change | at 13 (round 2): the ladder walked and climbed, Milli from 2530,3330: "Have you found Elena yet?" / "No, I'm still looking." / "I hope you find her. She was nice.", no story, stage stays 13, the ladder back down; at 14: the ladder 34394 walked and climbed (real walk to 2528,3333, Climb-up), Milli talked to from the tile the walk reached, story, repeat line, the ladder 34396 back down, Ted's "Any luck" line, relog |
| 14 | Try the plague-house door with the X | doors 35991 at 2533,3273 / 2540,3273 (quest-gated, never swung for everyone): black-cross message, mourner lines; first attempt after Milli (15 -> 16) shows the menu | refused at stage 0 (message + mourner line), the menu with "But I think a kidnap victim..." / "I want to check anyway." and the clearance lines, a second attempt without the menu, relog |
| 15 | Clerk: "Who is through that door?", "This is urgent though!" | Clerk 713, full menu tree; urgent (16 -> 17) with Bravek's line | walked from the plague house to the Civic Office (real walk, the double door 2548 opened), the clerk talked to across his table from 2526,3317, the menu labels, the urgent route, the follow-up line, relog |
| 16 | Climb the stairs, enter the east room | Bravek's door 2528 (plane 1): before 17 Bravek's "Go away, I'm busy!..." + "The door won't open."; from 17 the player passes | the staircase 34498 walked and climbed, Bravek's door refused (a staged unannounced row), then passed (position), relog |
| 17 | Bravek: "This is really important though!", "Do you know what's in the cure?" | Bravek 711 (the 2536,3314 copy), full menu tree; the scruffy note (17 -> 18); Read shows the note's text | note given, Read, relog |
| 18 | Chocolate dust + bucket of milk, then snape grass | item-on-item: dust + milk -> chocolatey milk (Cooking 4, 0 XP, RS3 wiki recipe), chocolatey milk + snape grass -> hangover cure; Alrena's ingredient lines hand a pestle and mortar | Cooking 3 refused, both combinations, Alrena's pestle item box |
| 19 | Give Bravek the cure, "They won't listen to me!" | cure consumed (18 -> 19), "Grruurgh!" overhead, item box, favour tree; warrant (19 -> 20) | `vetoDeletes` keeps the cure (and no "Grruurgh!"), the hand-over with Bravek's "Grruurgh!" in NPC_INFO, relog mid-favour, the "Thanks again" re-entry, the warrant, replay refused, post-warrant lines, relog |
| 20 | Enter the house with the black Xs | the door with the warrant: mourner lines, the two mourners' overhead lines, "You wait until the mourner's back is turned and sneak into the building." (20 -> 21); also the warrant used on a door mourner (wiki main page: "the mourner guarding the east door"; Warrant: "the nearby mourner"): the door is the one that mourner guards (2534,3273 and 2530,3274 -> west, 2539,3273 -> east), the player may stand on any side of him | door route in the walkthrough with both mourners' overheads in NPC_INFO; the mourner route staged at 20 for the east mourner from its west and north, the west mourner from its east, the third mourner from its east and north (5 cases, each: lines, sneak message, overheads, the right door's inside tile); a mourner away from the house does not take the warrant; position inside, relog |
| 21 | Search the barrel for a small key | barrel 2530 at 2534,3268 (only that one; the Varrock sewer barrel shares the id) | the barrel searched from 2535,3268 after a real walk from the door, key found, second search nothing, relog |
| 22 | Down the stairs, open the gate, talk to Elena | spooky stairs 2522 (generic navigation row); cell door 2526: locked without the key (Elena's transcript lines), "You unlock the door." with it (21 -> 22), Elena 3215 in the cell (22 -> 23, varbit 11265 = 1: she disappears and Elena 3209 appears at home) | the spooky stairs 2522 walked and used (-> 2536,9671), the cell door from the walk, locked door + Elena's lines + menu, the stairs 2523 back up and the barrel again for the key, down again, the unlock, Elena's lines, visibility of both Elenas, relog |
| 23 | Re-enter the manhole, talk to Edmond | manhole 2543 Open -> 2544 (shared, 60 s, like `Native950ObjectDestinations` OPEN rows), Climb-down -> 2514,9740; Edmond's reward line, `Native950QuestRewards.complete` (23 -> 29, 11264 = 0) | out of the cell, up the spooky stairs 2523, the west door from inside, a walk to the square, the manhole opened and climbed, a walk to Edmond (2517,9756) and Talk-to from there; full backpack: completed with the reward owed and the completion screen's owed line; relog; claim at the garden Edmond (scroll + 2,425 Mining XP) exactly once |
| - | Post-quest | Edmond (round 2: a replacement scroll whenever none is in the backpack and none was read, as the transcript words it; a second scroll read explodes into ashes), Alrena, Ted/Martha, Milli; A magic scroll "Read" sets SCROLL_READ | all lines; the scroll in the backpack: no menu; lost: "No problem." gives nothing, then replaced; banked: replaced too (2 owned, 0 Mining XP); read one (Ardougne Teleport learnt), the withdrawn one explodes into ashes; no menu once read; no second reward, relog |

## Stage mapping (varp 2386; the cache attaches no morph to it)

| Value | Meaning | Value | Meaning |
|---|---|---|---|
| 0 | not started | 13 | book returned, inside the Rehnisons' |
| 1 | accepted: dwellberries for Alrena | 14 | parents told: Milli upstairs |
| 2 | gas mask made | 15 | Milli told of the boarded-up house |
| 3 | Edmond's plan: soften the soil | 16 | tried the plague-house door (clearance) |
| 4, 5, 6 | 1, 2, 3 buckets poured | 17 | clerk announced the player to Bravek |
| 7 | soil soft | 18 | Bravek's scruffy note |
| 8 | in the sewer (flag 1 = grill tried) | 19 | hangover cured |
| 9 | rope tied | 20 | warrant |
| 10 | grill pulled off | 21 | inside the plague house |
| 11 | in West Ardougne | 22 | cell unlocked |
| 12 | Jethick's book | 23 | Elena freed |
| | | 29 | complete (flag 2 = scroll read; bit 30 DELIVERED) |

Values are monotonic inside [1, 29] (chosen: the cache pins none). **Sub-state is the cache's own, on varp 2387** (no
other quest's state variable), published as single VARBIT packets in `extraVars`:

| Varbit (bits of 2387) | Drives (cache) | Published |
|---|---|---|
| 11264 (0) | multi-NPC 3213 -> Edmond 714 at 0 (garden), 3214 -> 714 at 1 (sewer) | 1 for stages 8..28 |
| 11265 (1) | 715 -> Elena 3215 at 0 (cell), 335 -> Elena 3209 at 1 (home) | 1 from 23 |
| 11266 (2) | multiloc 2532 -> mud patch 11418 at 0, dug hole 11417 at 1 | 1 from 8 |
| 11268 (4-5) | multiloc 11422 -> grill 11423 at 0/1, gone at 2; ropes 11419/11420/11421 | 1 at 9, 2 from 10 |

A malformed row publishes the started value and all four varbits 0 (JUnit and K).

## Ids (name-verified in dumps and the cache, all pinned; `verifyMore` re-checks names, labels, multi tables)

NPCs: Edmond 714 (multis 3213/3214), Alrena 710, Plague's End multi-NPCs 19596 (varbit 23201: 1 -> 3209) and 19603 (2 -> 3209), Jethick 19644 (multi 725, varbit 23205), Ted Rehnison 19642 and Martha
Rehnison 19643 (multis 721/722, varbit 23203), Milli Rehnison 724, Billy Rehnison 723, Clerk 713, Bravek 711, Elena 3215
(multi 715) and 3209 (multi 335), Mourner 8953 (chathead; no options), the option-less stand-ins 19606/19607/19608.
Items: dwellberries 2126, gas mask 1506 (head slot), picture 1510, bucket 1925, bucket of water 1929, spade 952, rope 954,
book 1509, a scruffy note 1508, chocolate dust 1975, bucket of milk 1927, chocolatey milk 1977, snape grass 231, hangover
cure 1504, warrant 1503, a small key 1507, a magic scroll 1505, pestle and mortar 233, ashes 592.
Objects (placements from the 950 map, `tools/quests100/PlagueCityMapProbe.java`): mud patch 2531 (2566,3331 / 2566,3333),
multiloc 2532 (2566,3332) -> 11418/11417, mud pile 2533 (2519,9759), pipe 2542 (2514,9737), grill multiloc 11422
(2514,9739) -> 11423, ropes 11419-11421, manhole 2543/2544 (2529,3303 and 2516,3322), wardrobe 2524/2525 (2574,3335),
doors 2537 (2531,3328), 2528 (2533,3315,1), 35991 (2533,3273 and 2540,3273), 2526 (2539,9672), barrel 2530 (2534,3268),
spooky stairs 2522/2523; the route's generic scenery (ObjectNavigation's, pinned and name-checked because the acceptance walks it): ladders 34394/34396 (2527,3333,0/1), the Civic Office door 2548 (2526,3310) and staircase 34498 (2528,3316). Varbits 11264-11266, 11268, 23203, 23205, 23201; varp 2387; music track "The Cellar Dwellers" = 342.

## NPC placement

Standing (city table, used as is): Edmond 714 (garden), Alrena 710, Milli 724, Billy 723, Clerk 713, Bravek 711, Elena
3209 (home). Placed by this module (`spawns()`, 5 rows, proven exactly once + idempotent + `liveWorld`):
Jethick 19644 at 2540,3305, Ted 19642 at 2531,3331, Martha 19643 at 2531,3333 (the wiki pins of the multi-NPCs
725/721/722, whose varbit-0 children are these Talk-to forms), Edmond 714 in the sewer at 2517,9757 (shown only while
varbit 11264 = 1; the wiki gives no sewer pin: the free tile beside the landing), Elena 3215 in the cell at 2541,9672
(the wiki's "Basement" pin of multi 715; shown only while 11265 = 0).
Per-viewer `visible()` also reproduces the cache tables for the standing NPCs and hides the city table's copies that
cannot be right: the garden Edmond while 11264 = 1; Elena 3209 at home while 11265 = 0; the option-less 19606/19607/19608
standing on the same pins (a player could not talk to them); Elena 3215 on the surface stairs (2536,3270, the wiki's
surface-mapped pin, blocked tile); the second Edmond (2566,3334) and second Bravek (2535,3314,1) (two wiki pins each); and (round 1) the city table's Elena 3209 at 2529,3292 and 2549,3317, which are the RS3 wiki's "During Plague's End" pins of the multi-NPCs 19596/19603: the cache draws them only at varbit 23201 = 1/2, which nothing in this port sets, so they are hidden for every viewer (when Plague's End lands, its module should own them).

## Rewards

1 QP (definition), 2,425 Mining XP and A magic scroll through `Native950QuestRewards.complete` (give-or-pend; the owed
reward is claimed at the garden Edmond), the gas mask (already the player's), the completion screen from params
7818/7823. The Cellar Dwellers is unlocked on landing in the sewer (`Native950QuestPresentation.unlockMusic`). Reading the
scroll sets SCROLL_READ (`Native950QPlagueCity.ardougneTeleportUnlocked`; RS3 wiki Ardougne Teleport: "In order to unlock
the spell, players must read a magic scroll"). West Ardougne access = the pipe (gas mask worn until Biohazard) and the
manhole route.

## Limitations (honest)

- **Ardougne Teleport and the Ardougne teletab are not gated.** `Native950MagicTeleports.QUEST_GATED`
  (`Native950MagicTeleports.java:42`) does list struct 14768 "Ardougne Teleport" (probe
  `tools/quests100/PlagueCityTeleportProbe.java`), but the list only labels the chooser row "[quest unlock not modelled]"
  (`:73`); `start()` never refuses it. So the reward line "Ardougne Teleport spell" changes nothing in-game yet, and the
  RS3 wiki's "Ability to make and use an Ardougne teletab" (item 8011, made at a lectern) is not gated either. The gate
  is a shared edit left for the coordinator: refuse 14768 unless `Native950QPlagueCity.ardougneTeleportUnlocked(player)`
  (package-private static, same package; true once the completed row carries SCROLL_READ), and the same for making or
  breaking tablet 8011.
- **APPROXIMATED text with no wiki quote**: the wardrobe search ("You find a gas mask."), "Nothing interesting happens.",
  the post-quest pipe refusal ("You need to wear a gas mask to enter West Ardougne."; the wiki quotes only Edmond's line,
  and he has gone home), the warrant shown to a mourner after the warrant left the backpack mid-conversation ("You need
  the warrant in your backpack to show it."),
  the backpack-space line, the Cooking-level line, and the scroll's second message (worded after the RS3 wiki's quote of
  the Watchtower spell scroll) and its explosion line. The chocolatey milk / hangover cure combinations are silent.
- **Cutscenes**: the fades around the grill pull and the pipe climb are NARRATE-INSTEAD features and are omitted; the pull
  is the player's/Edmond's overhead chat plus the grill vanishing (varbit), inside a `Native950QuestScene`. No camera.
- **West Ardougne entries**: only the pipe and the manhole. After the quest the pipe needs the worn gas mask until
  Biohazard (catalogue key 21) reads complete. No other entry (the wall gate, its mourner "Oi!" line) is handled here.
- **Not implemented flavour**: the head mourner and the talkable mourners (the city table stands option-less 8953s and an
  attack-only 17551), East Ardougne mourner lines, the recruiter, priest, citizens, Carla, Nurse Sarah.
- Two Alrena variants exist for the same stage in the transcript; one is used per stage. The pestle and mortar is handed
  over only while the player holds none (the tool belt's own copy does not count).

## Shared edits

None. Only new files: the module, its dialogue class, the pin file, the acceptance, the JUnit test, six read-only probes
under `tools/quests100/` (map, clip, definitions, music, round-1 walks, teleport structs) and this report.

## Tests

After fix round 2 (branch head):

```
q_compile plague-city && q_run plague-city com.rs.game.player.client.Native950QPlagueCityAcceptance
PASS Plague City: 2060 checks, 468 encrypted inputs, 29 in-memory save/relog rounds, 274 dialogue lines, 8 negative controls; Edmond (decline, requirement gate, Accept), Alrena's mask with a veto, the picture, 4 buckets + dig into the sewer (varbits 11264/11266), grill + rope + the pull scene (11268; 1... 2... 3... Pull! and Whew! on the wire), mask-gated pipe, Jethick's book with a full backpack and a banked book, the Rehnisons' door, Milli before her parents, Ted/Martha, the ladder up to Milli and down, the plague-house clearance, the Civic Office walked (door, staircase, Bravek's door refused then passed) + clerk, note + cure (Cooking 4, Grruurgh!) + warrant, the mourners' argument, the barrel key, spooky stairs down/up, Elena's cell (11265), the plague-house exit, manhole, the sewer walk to Edmond, owed then claimed reward, 0 -> 1 QP, post-quest lines, NPC ownership at 0 and complete, Plague's End Elenas hidden, lost and banked scrolls replaced, Ardougne Teleport scroll, a second scroll to ashes, the post-quest pipe (mask until Biohazard), rope on the pipe, other items on the wardrobe/barrel/manholes, the warrant on 3 mourners from 5 sides, 6 malformed rows, relog after every stage
q_test plague-city Native950QPlagueCityTest            -> OK (3 tests)
q_compile_full plague-city                            -> full compile OK (out/plague-city-full removed afterwards)
gate.sh accept --tree <abs wt> --classes <abs out/plague-city-full> --label plague-city-r2 (this one, QuestModules, QuestPipeline,
  QuestSeam, Quests, QuestCompletion)                -> 6 passed, 0 failed (the same PASS line on the full build)
7 round-2 mutants (see "Verification fixes (round 2)")  -> 7 FAIL against the final acceptance
q_check_eol plague-city                               -> --- 0 rewritten file(s) found
```

After fix round 1 (full build `out/plague-city-full`):

```
q_compile plague-city && q_run plague-city com.rs.game.player.client.Native950QPlagueCityAcceptance
PASS Plague City: 1934 checks, 441 encrypted inputs, 29 in-memory save/relog rounds, 264 dialogue lines, 8 negative controls; Edmond (decline, requirement gate, Accept), Alrena's mask with a veto, the picture, 4 buckets + dig into the sewer (varbits 11264/11266), grill + rope + the pull scene (11268; 1... 2... 3... Pull! and Whew! on the wire), mask-gated pipe, Jethick's book with a full backpack and a banked book, the Rehnisons' door, Ted/Martha, the ladder up to Milli and down, the plague-house clearance, the Civic Office walked (door, staircase, Bravek's door refused then passed) + clerk, note + cure (Cooking 4, Grruurgh!) + warrant, the mourners' argument, the barrel key, spooky stairs down/up, Elena's cell (11265), the plague-house exit, manhole, the sewer walk to Edmond, owed then claimed reward, 0 -> 1 QP, post-quest lines, NPC ownership at 0 and complete, Plague's End Elenas hidden, lost scroll, Ardougne Teleport scroll, the post-quest pipe (mask until Biohazard), rope on the pipe, the warrant on 3 mourners from 5 sides, 6 malformed rows, relog after every stage
q_test plague-city Native950QPlagueCityTest            -> OK (3 tests)
q_compile_full plague-city                            -> full compile OK
gate.sh accept --tree <abs wt> --classes <abs out/plague-city-full> (15 acceptances: this one, QuestPipeline, QuestModules,
  QuestSeam, QuestHelpers, QuestKitSelfTest, Quests, QuestCompletion, QuestPresentation, GertrudesCatKit,
  ErnestTheChicken, ObjectNavigation, ObjectDestinations, CityPopulation, WorldSpawns) -> 15 passed, 0 failed
  (QuestPipeline: "11 registered quests ... 2 staged by devComplete: the housing tutorial and 1 landed table modules")
gate.sh junit --classes <abs out/plague-city-full>   -> OK (2706 tests, 279 suites; master baseline OK (2678 tests))
14 mutants (one per defect, see "Verification fixes (round 1)") -> 14 FAIL against the final acceptance
q_check_eol plague-city                               -> --- 0 rewritten file(s) found
```

Round 0 (before the fixes): `PASS Plague City: 1551 checks, 366 encrypted inputs, 29 in-memory save/relog rounds, 245
dialogue lines, 8 negative controls; ...`, the same 15-acceptance gate 15/15, JUnit OK (2706 tests; master baseline 2678).

## Friction (for the coordinator, before the next 90 quests)

1. **Kit `cont()` breaks on an item box**: `Native950QuestAcceptanceKit.java:654` sets `lastComponent = face == 1186 ? 8 : 15`,
   so on 1189 it expects 1189:15 while the fixture (and the client) answer 1189:20 - the decode check fails. Every quest
   using `Native950QuestScript.item(...)` (which QUEST-PRESENTATION recommends) hits it. Fix: `face == 1189 ? 20`.
2. **Kit `dialogue()`/`talk()` stop silently at an item box**: `Native950QuestAcceptanceKit.java:641` continues only
   1184/1191/1186, so a conversation with an item box ends the loop mid-script and the next expectation fails far away.
3. **Item-box text is not in the transcript**: the pump (`Native950QuestAcceptanceKit.java:1112`) records 1184:10,
   1191:10 and 1186:3 only; the item box text is IF_SETTEXT 1189:3. My acceptance works around 1-3 with its own
   `talk/after/expectBoxes` helpers (`respond(1189, 20, -1)` + `f.text(1189, 3)`).
4. **No way to click a door from a chosen side**: `Native950QuestTestFixture.approach` (`:192`) stands on the first
   in-reach tile of a fixed scan, which for a door on a tile's south edge (plague house 35991) is the inside tile, so
   `object(door, "Open")` tests the exit, never the entry. Workaround: a real `walkTo` onto the side tile, then the raw
   `f.objectClick` + a decoded-action check. Suggest `k.objectFrom(o, label, tile)`.
5. **`use(item, object)` sends the map id for a multiloc** (`Native950QuestTestFixture.java:235-240`, kit `:744`), not the
   drawn child the client sends (unlike `object()`), so a module's `matches()` is never exercised by item-on-multiloc.
6. **Dialogue answers never tick**: a player moved inside a dialogue act (`setNextWorldTile`) is still on the old tile
   until the next tick; worth one line in QUEST-TESTING's settling section.
7. **The Ardougne city table** (Native950CityPopulations "ardougne" rows) stands the option-less ambient ids 19606/19607/19608
   on the pins of multi-NPCs 721/722/725 (their Talk-to children are 19642/19643/19644), Elena 3215 on the surface stairs
   2536,3270 (a surface-mapped wiki pin; the NPC belongs at 2541,9672 in the basement), and Edmond/Bravek twice (two wiki
   pins each), and (found by the round-1 verifier) Elena 3209 at 2529,3292 and 2549,3317: those are the wiki's "During
   Plague's End" pins of the multi-NPCs 19596/19603, drawn by the cache only at varbit 23201 = 1/2, so the table stood a
   free, talkable Elena in West Ardougne during the whole kidnapping. Worked around per viewer in this module; the table
   itself should be fixed. The same "pick the first id of the wiki's id list / every pin of the map" pattern probably
   affects other quests' NPCs (the mourners 8953 are option-less too): a table row whose wiki pin carries a quest caption
   ("During ...") should be checked against the multi-NPC that pin belongs to.
8. **The dossier/`quest-morphs.json` miss sub-state varps**: Plague City's visible state is entirely on varp 2387
   (varbits 11264-11268 driving multi-NPCs 3213/3214/715/335 and multilocs 2532/11419-11422), which the survey did not
   list because it scans only the quest variable. A scan of `catalogue-support/all-morphs.tsv` for varps adjacent to the
   quest variable (or for the multi-NPC/loc ids near the quest's NPC pins) would have surfaced it immediately.
9. **Region music**: `Native950RegionMusicCatalog` has no track for the Ardougne sewer (region 10136), so the wiki's quest
   track is unlocked by the module; other quests with underground areas will meet the same gap.
10. **Tool belt seeds** a spade and a pestle and mortar for every native player (`Native950Toolbelt.state`), which makes
    "bring a spade" steps trivially satisfied; fine for RS3, but worth knowing when writing refusals.

Added in fix round 1:

11. **Acceptances cannot walk after a ladder, stairs or `useStairs` door**: `Player.lock(ticks)` is wall-clock
    (`Player.java:4604-4606`, `lockDelay = now + ticks * 600`) while fixture ticks take a few ms, so the kit's
    `walkTo` refuses the next walk ("the session would accept this walk (not locked...)",
    `Native950QuestAcceptanceKit.java:549`) although the live server would accept it. That is why round 0 teleported
    over every traversal. My acceptance's `settle` sleeps the real remainder (at most about 1.2 s per climb). Fix in the
    kit: a fixture clock the lock reads, or `f.run` unlocking once the scheduled ticks have passed.
12. **The kit's `settle = 3` (`Native950QuestAcceptanceKit.java:95`) is too short for a walked object click**: the object
    answers the tick AFTER the router's walk arrives (spooky stairs from 2535,3269: arrive on tick 3, lock on tick 4,
    teleport on tick 5). `object()` only works because `approach` (`Native950QuestTestFixture.java:192`) places the
    player next to it first. Suggest `k.objectFrom(o, label, x, y)`: real walk, click, tick until two idle ticks.
13. **No overhead-chat capture, and the fixture hides the player's**: the pump (`Native950QuestAcceptanceKit.java:1102`)
    records no forced chat. NPC forced chat does reach NPC_INFO on `f.sync()` (the fixture never resets NPC masks, so a
    line persists across later syncs until `npc.resetMasks()`). The player's never does: `Native950QuestTestFixture.run`
    (`:69-75`) runs the quest tick (`Native950QuestNpcs.worldTick`, where scenes set ForceTalk) AFTER the player's update
    and then `player.resetMasks()`, and emits no PLAYER_INFO, so a scene's player beats are invisible to every
    acceptance. My acceptance reads them from `Native950PlayerMasks.encode(Native950EntityMasks.playerMasks(p).build())`
    inside `f.worldTick(before, after)` (the live phase order). Suggest `k.expectOverhead(entity, text)` built on the same.
14. **Chat/transcript marks only move on kit-level inputs**: `step()` (`Native950QuestAcceptanceKit.java:524`) is private;
    `at()`, `stage()`, `mark()` and the raw fixture senders (`f.useItemOnNpc`, `f.objectClick`, `f.npcClick`) leave the
    marks where the last kit input put them, so in a loop of staged cases `expectMessage` can be satisfied by an EARLIER
    case's line (my first warrant loop did exactly that; now each case starts with a zero-step `walkTo`). Suggest making
    `at()` and `stage()` call `step()`, or exposing it.
15. **Generic navigation lands the Civic Office Climb-down on a blocked tile**: `Native950ObjectNavigation.java:345`
    (same-tile rule) puts the player who used staircase 34499 (2528,3316,1) from its east front 2530,3316,1 onto
    2530,3316,0, the suit-of-armour tile (36287) in the side room east of the stairs, not the hall the stairs came from
    (2527,3316). The player can step off east/south and open the side-room door 34807, so it is not a trap, but it is not
    retail. An `object-navigation-950.tsv` row (34499 Climb-down -> the staircase's foot on the hall side) would fix it.
    Not worked around here (the Quick guide does not need to come back down; the acceptance stages the refused-door case
    instead).
16. **Magic teleport gate**: `Native950MagicTeleports.QUEST_GATED` (`:42`) already lists 14768 Ardougne Teleport but only
    labels it (`:73`); nothing refuses the cast. Now that Plague City exists, gate 14768 on
    `Native950QPlagueCity.ardougneTeleportUnlocked(player)` (and tablet 8011's making/breaking). The round-1 verifier
    read the list as "does not include Ardougne Teleport"; it does, see `tools/quests100/PlagueCityTeleportProbe.java`.
17. **Gate paths must be absolute**: `gate.sh accept --classes out/<name>-full` (relative, run from `temp/quests100`)
    fails every class with "Could not find or load main class"; the brief's example does not say the paths must be
    absolute.
18. **The session scratchpad is shared between concurrent agents**: generic names in it (`mutants.py`,
    `report_tests.py`) were overwritten by other quests' agents (let-them-eat-pie, pirates-treasure) while this round
    ran; a script run from there could have rewritten another quest's report. Agents should use a per-quest subfolder
    (this round moved to `scratchpad/pc-r1/`); worth one line in AGENT-BRIEF.

Added in fix round 2:

19. **The transcript fallback is silent for NPCs it has no row for**: a module that claims a quest NPC only from some
    stage leaves the earlier stages to `Native950Transcripts`, and `resources/native950/npc-transcripts-950.tsv` has no
    row for many quest NPCs (here "Milli Rehnison"), so the click answers nothing at all. Worth a pitfall line in
    QUEST-AUTHORING: claim every quest NPC for every stage the player can reach it at (or check the TSV has a row).
20. **`use(item, object)` always teleports**: `Native950QuestAcceptanceKit.java:745` calls `f.approach(o)` before the
    encrypted opcode 90, so an item used on an object inside a building (the plague-house barrel) cannot be sent from the
    tile the player actually reached. The acceptance adds `useHere` (a zero-step real walk to start the step, raw
    `f.useItemOnObject`, decoded check, settle); a kit `useFrom(item, o, x, y)` would serve every quest.

## Verification fixes (round 1)

Every finding was reproduced (the walk probe and a first acceptance run for the traversal lock; for the others a
mutant that puts the old code back into the fixed build), fixed, and covered by the acceptance. Each mutant below re-introduces one defect into the fixed build (the mutated file compiled in front of
`out/plague-city`) and was run against the extended acceptance.

| # | Finding (severity) | Outcome | Acceptance proof / mutant result |
|---|---|---|---|
| 1, 6 | Free, talkable Elena 3209 copies at 2529,3292 and 2549,3317 during the kidnapping (major, reported twice) | **Fixed.** `visible()` hides both: they are the wiki's Plague's End pins of multi-NPCs 19596/19603, drawn only at varbit 23201 = 1/2 (tables verified in `verifyMore`; 19596/19603/23201 pinned). Reported in friction 7. | At stage 0 and after completion: from 2 tiles away a mourner beside each copy IS sent (non-vacuous) while the copy is NOT sent or clickable; at stage 11 from the square likewise. Mutant `elena_copies`: FAIL "NPC 3209 at 2529,3292 sent to kit83's client = false, got true". |
| 2, 7 | The warrant on a door mourner silently fails from most tiles and always on the third mourner (major / minor) | **Fixed.** The door is the one the used mourner guards (`mournerDoor`: 2534,3273 and 2530,3274 -> west, 2539,3273 -> east); the act accepts a player beside the mourner or beside the door (the guard's own reach); a warrant that left the backpack mid-conversation is answered in chat instead of silence. | 5 staged cases, encrypted item-on-NPC: the east mourner from its west (2538,3273, the verifier's failing tile) and north, the west mourner from its east (2535,3273), the third mourner from its east (2531,3274) and north (2530,3275): lines, sneak message, both mourners' overheads in NPC_INFO, stage 21, the right door's inside tile; a far mourner (2526,3279) does not take the warrant. Mutants `warrant_player_x` FAIL (no sneak message, silent), `near_door_only` FAIL, `third_mourner_dropped` FAIL. |
| 3, 10 | Rope on the pipe (the main wiki page's wording) and other items on the quest's objects hit the development refusal (minor, twice) | **Fixed.** A rope on the pipe ties it to the grill exactly like the grill route; any other item on the mud patches, the patch multiloc, the pipe, the grill (while drawn), the mud pile, the Plague City barrel, Alrena's wardrobe and the two manholes answers "Nothing interesting happens." | Rope on the pipe staged at stage 8: item box, stage 9, varbit 11268 = 1; a second rope on the pipe at 9: "Nothing interesting happens."; a rope on the mud patch at 0, a bucket on the pipe, a spade on the grill, a rope on the mud pile at 8. Mutants `rope_pipe` FAIL (no item box), `other_items` FAIL ("Using Rope on Mud patch has not been ported yet."). |
| 4 | Ardougne Teleport/teletab not enforced; no gas mask needed on the pipe after the quest (minor) | **Pipe fixed** (the worn mask is required after the quest until Biohazard, key 21, reads complete; a plain APPROXIMATED refusal line). **Teleport and teletab: left for the coordinator** (friction 16; limitation rewritten, teletab added). The verifier's "QUEST_GATED does not include Ardougne Teleport" is corrected: it does, but only as a label. | Post-quest: mask removed -> refused, stays in the sewer; worn -> climbs; Biohazard marked complete (kit stand-in) -> climbs without it. Mutant `mask_after` FAIL. |
| 5 | The acceptance teleports over every traversal; the kit cannot walk after ladders/stairs (minor) | **Fixed in the acceptance; kit friction reported** (11, 12). | Real walks + encrypted clicks from the reached tile: the dig landing to the grill; the Rehnisons' ladder 34394 up to Milli (talked to from 2530,3330) and 34396 back down; the plague house to the Civic Office on foot, double door 2548, the clerk across his table, staircase 34498, Bravek's door; the barrel, spooky stairs 2522 down, the cell door, 2523 up, the barrel again, down, the unlock, Elena from the cell tile, out of the cell, up, the west door from inside, the walk to the square, the manhole, the walk to Edmond. The down staircase 34499 is wrong in generic navigation (friction 15), so the refused Bravek door is a staged case. |
| 8 | NPC claim boundaries untested (minor) | **Fixed in the acceptance.** | Stage 0: Alrena, the Clerk, Bravek, Jethick, Ted, Martha, Milli, the sewer Edmond and the cell Elena are claimed neither by the module nor by any module (`Native950QuestHooks.handlesNpc`); the garden Edmond is. Completed: the Clerk, Jethick, the sewer Edmond and the cell Elena are not. Mutants `clerk_claim` FAIL, `alrena_bravek_claim` FAIL. |
| 9 | Scene overheads never asserted (minor) | **Fixed in the acceptance; kit friction reported** (13). | The player's "1...", "2...", "3...", "Pull!" from the encoded PLAYER_INFO mask block of each tick; Edmond's "Whew!", Bravek's "Grruurgh!" (and none under the veto), the mourners' "Hay... I got someone here with a warrant from Bravek, what should we do?" / "Well you can't let them in..." as NUL-terminated CP1252 in NPC_INFO. Mutants `no_pull_beat`, `no_whew`, `no_grruurgh`, `no_mourner_talk`: all FAIL. |
| 11 | Jethick hands out another book when the first is banked (minor) | **Fixed.** Both checks use `Native950QuestExchange.owns`. | The book banked at stage 12: Jethick's "You were supposed to be returning a book..." and no errand; exactly one book owned. Mutant `jethick_backpack_only` FAIL. |

All 14 mutants fail the final extended acceptance; the unmutated build passes it.

## Verification fixes (round 2)

Each finding was reproduced first: the extended acceptance was run against a build with the old line put back (the mutant
files compiled in front of `out/plague-city`, runner `scratchpad/pc-r2/mutants.sh`), then fixed and re-run clean.

| # | Finding (severity) | Outcome | Acceptance proof / mutant result |
|---|---|---|---|
| 1 | Talking to Milli at stage 13 (RETURNED) does nothing (minor) | **Fixed.** Reproduced: `claims` took Milli only from PARENTS (`Native950QPlagueCityDialogue.java:61`), and `resources/native950/npc-transcripts-950.tsv` has no "Milli Rehnison" row (only "Millie Miller"), so the `Native950Transcripts` fallback said nothing. Milli is now claimed from RETURNED; at 13 `milliScript` plays the transcript's "Talking to Milli again" lines ("Have you found Elena yet?" / "No, I'm still looking." / "I hope you find her. She was nice.") with no stage change. The story still needs stage 14 (her parents first), as the transcript orders it. | At stage 13, right after Ted lets the player in: the ladder 34394 walked and climbed, Milli talked to from 2530,3330 (real walk, encrypted Talk-to): exactly those three lines, no "Your parents say", the conversation ends, stage stays 13; the ladder 34396 back down, then Ted -> 14 and Milli's story as before. Mutant `milli_parents` (the old `s >= PARENTS`): FAIL "Talk to 724 from 2530,3330 opens a conversation". |
| 2 | "Any other item on the barrel, wardrobe and manholes" was claimed but not tested (minor) | **Fixed in the acceptance** (the module already behaved as the report said). | Encrypted item-on-object (opcode 90, decoded and checked): a spade on Alrena's wardrobe 2524 and on the opened wardrobe 2525 (no mask found, spade kept); the small key on the barrel 2530 at 2534,3268 from 2535,3268 (key kept, stage 21); a bucket on the square's manhole 2543 at 2529,3303 from 2529,3304 (bucket kept, the manhole still closed, the player not moved) and on the opened manhole 2544 (not climbed). Mutants: the verifier's M9 `items_barrel_wardrobe_manhole` FAIL ("Using Spade on Wardrobe has not been ported yet."), and each object alone: `items_wardrobe` FAIL, `items_barrel` FAIL ("Using A small key on Barrel has not been ported yet."), `items_manhole` FAIL ("Using Bucket on Manhole has not been ported yet."). |
| 3 | Edmond refused a replacement scroll when one was only in the bank (minor) | **Fixed, as the transcript words it.** Edmond's menu is skipped only when the scroll was read (SCROLL_READ) or is in the backpack (`p.getInventory().getNumberOf(MAGIC_SCROLL) > 0`); both the offer and the exchange's re-check use the backpack, no longer `Native950QuestExchange.owns`. A banked scroll therefore gets another one (RS3 wiki A magic scroll: "an infinite amount"), and the ashes branch (a scroll read after the first) is now reachable in ordinary play. | The claimed scroll in the backpack: no menu. Lost: "No problem." gives nothing, then "Do you have any more of those scrolls?" gives one. Banked: another one (2 owned, 0 Mining XP). In the backpack again: no menu. Read: Ardougne Teleport learnt. The banked one withdrawn and read: "The scroll explodes, leaving behind a pile of ashes.", ashes 1, no "You memorise". Read: no menu with no scroll left. Mutants `scroll_owns` (the offer counts the bank) FAIL: menu not offered; `scroll_guard_owns` (the exchange's re-check counts the bank) FAIL: "backpack holds 1 x 1505, got 0". |

All 7 round-2 mutants fail the final acceptance; the unmutated build passes it (2060 checks, 468 encrypted inputs).

## Time spent

About 1 h 45 min (15:00-16:45): survey of ids, map placements and the varp 2387 varbits 35 min, module and dialogue
25 min, acceptance and its iterations 25 min, regression gates and report 20 min. The 15-acceptance gate ran on the full
build before the last small change (the backpack-space line is now sent only when the backpack is full); the quest
acceptance, the full compile and the EOL check were rerun after it.

Fix round 1: about 2 h 20 min (18:10-20:30): reproduction and walk/tile probes 35 min, module and dialogue fixes 15 min,
acceptance extension and its iterations 45 min, 14 mutants, full compile, gates and report 45 min.

Fix round 2: about 35 min: reproduction by mutants and the three fixes 10 min, acceptance extension 10 min, 7 mutants,
full compile, 6-acceptance gate, JUnit and report 15 min.
