# Let Them Eat Pie (QUESTS100 pilot wave)

| | |
|---|---|
| Quest | Let Them Eat Pie (F2P, Novice, 1 QP) |
| Catalogue key / definition | 188 / 350, varbit 13240 (varp 2674 bits 0-5), started 5, completed 40 |
| Module | `game/com/rs/game/player/client/Native950QLetThemEatPie.java` (+ `Native950QLetThemEatPieDialogue.java`) |
| Pins | `resources/native950/quest-188-950.properties` (241 pins: 45 quest ids + 192 more ranges + 4 in round 2: Head Farmer Jones, potato seed, the Taverley potato patch 66572/66573) |
| Acceptance | `Native950QLetThemEatPieAcceptance` (kit), JUnit `tests/modern947/Native950QLetThemEatPieTest.java` |
| Branch / commit | `q/let-them-eat-pie` (off master b5f9144); round-1 fixes in 135fb1c, round-2 fixes in e4b68b6, this report in the next commit |
| Sources | RS3 wiki `Let Them Eat Pie`, `/Quick guide`, `Transcript:Let Them Eat Pie`, `Map:Let Them Eat Pie`, NPC/item pages (Foppish Pierre, Kepple, Rolo the Stout, Nails Newton, Bait barrel (Let Them Eat Pie), Expensive spices, Expensive spices (Let Them Eat Pie), Head Farmer Jones's Farming Shop, Hole (Hunter)), read 23 Sep 2026; round 2: Head Farmer Jones, Potato patch |

## Quick-guide steps

| # | Quick-guide step | Implementation | Acceptance (real input) |
|---|---|---|---|
| 1 | Talk to Nails Newton (Accept) | Nails' transcript offer, `accept(...)` menu, "Not Right Now" lines, briefing, "Asking Nails Newton" menu (looping, stage-specific "again" answer, cooking option below Cooking 10 at stages 5-10) | Talk-to, Not Right Now, requirement refusal (skill pushed into the catalogue row), walked-away answer refused, Accept (5 on the wire), replayed Accept refused, menu loop; the Cooking question offered at 5, 6, 9, 10 with Cooking 1 (answered at 5: the "bung" lines), not offered with Cooking 10 (at 5 and 10) nor at 11 |
| 2 | (Optional) fishing bait by the bait barrel / on the ground | Multiloc 114182 drawn 114181 "Search" at 5-13 (cache): 1 bait when none carried, else the transcript box. Ground bait = existing `worldSpawns` rows | barrel inert before the start (forged 114181 click refused), Search, second Search refused by the box, ground Take |
| 3 | (Optional) pick wheat | existing `Native950QuestIngredients` wheat (67266-8 "Pick") | Pick at 2891,3398 |
| 4 | Go to the watermill, climb the stairs | existing `Native950ObjectNavigation` ("Climb" -> "Climb up/down" menu) | Climb + "Climb up"/"Climb down" |
| 5 | Investigate the hopper with wheat and bait | hopper 67774: Investigate / wheat or bait on it; both go in (1 wheat + 1 bait, one exchange) -> flag HOPPER; transcript lines for bait-before-wheat, "enough maggots", "don't need any more flour" | bait without wheat refused, controls before the hopper, vetoed removal keeps both, Investigate, bait again |
| 6 | Operate hopper controls | 67775 -> flag MILLED, publishes varbit 16630 = 1 (flour bin 67770 drawn 67772 "Take-flour"); bin-full line | Operate, again (box), relog keeps the bin full on the wire |
| 7 | Go down, Take-flour | 67770 at 2893,3424 -> maggoty flour (no pot needed, per the wiki); bin back to 67771 | stale 67771 click refused, full backpack refused, Take-flour |
| 8 | Talk to Nails: maggoty pie shell | flour -> shell in one exchange, stage 6 | transcript + item box |
| 9 | (Optional) potato / crayfish | raw potato: Head Farmer Jones's store (2072) gives one free from its Free! section (existing free-sample data, `shop-free-samples-950.tsv:21`), or Mess Sergeant Ramsey's shop; crayfish: existing fishing | Jones's Trade (real NPC click) -> Take 1 on the Free! cell -> 1 raw potato, no coins; a second Take gives none; the window X closes the store; crayfish staged with `give` |
| 10 | Enter the flax field / wheat field / animal pen (cutscene) | `afterMovement` inside the three Map:Let Them Eat Pie burying polygons at stage 6 with a raw crayfish: short scene, raw -> manky crayfish, "Some time passes..." + transcript item box | walk into the flax field without a crayfish (nothing), with one; a walk just south of the pen (nothing); a walk inside the animal pen and inside the wheat field (buried each time) - real ground clicks |
| 11 | Talk to Nails | manky crayfish shown -> stage 9; without a raw potato the Head Farmer Jones line (and, with a potato crop growing in the Taverley potato patch, the transcript's two crop lines - see Limitations) | transcript incl. the Jones line, no crop lines |
| 12 | Inspect a kebbit hole with a raw potato | holes 66473/66474: Inspect claimed only at stages 5-10 (the quest's lines), raw potato on them at any stage -> stinking potato; transcript refusals | Inspect unclaimed at stage 0 (no quest line), "You don't need a stinking potato right now." at 6, Inspect with no potato ("Nothing interesting happens."), Inspect with one, potato-on-hole when not needed |
| 13 | Make the terrible pie (uncooked) | any two of shell/manky/potato with all three held at 9-10 -> flag ASSEMBLED | wrong stage refused; made at 9 (Quick-guide order) and at 10 (detour) |
| 14 | Cook it at the Pick and Lute oven (or any other range) | uncooked pie on the pub's ovens 67060/67061 or any of the 194 cache ranges (the Lumbridge range keeps Cook's Assistant's gate) -> terrible pie, flag COOKED; cooked pies refused back into the oven | pub oven at stage 9, again (refused), range 2728 south of Taverley on a staged row |
| 15 | Talk to Nails | "after cooking the terrible pie": straight to "Hey Nails, check this pie out!" -> stage 11 from 9 or 10; "after assembling (uncooked)": prettysimple, 9 -> 10; banked cooked pie: reminder + menu; every "I lost the ..." replacement | ONE talk after hole -> make -> cook (9 -> 11, no potato/bleaching lines); staged: uncooked pie at 9, lost crust at 9 (bleaching), "again" at 10, banked pie; lost manky crayfish at 9, lost stinking potato at 10 (no room, then room), lost uncooked pie at 9/ASSEMBLED, lost terrible pie at 10/ASSEMBLED+COOKED - each asserts the exact item handed back |
| 16 | Pickpocket Foppish Pierre (a lost terrible pie: one of Nails' dozen, at 11 and 13) | Pickpocket claimed only while the quest wants the spices (11, or 13 unspiced without them, not owned and not lying on the floor); runs the Thieving skill's own journey (`Native950Thieving.Journey`: chance, stun, XP, coins); its first success lifts the spices (floor when the backpack is full) -> stage 13 | full backpack (spices to the floor; a second pick while they lie there gives none), Take, lost spices re-stolen, then Pierre is the ordinary target again; the dozen-pie at 11 (no room: "make some space", then room: the terrible pie, "thick gloves" box) and at 13 |
| 17 | Spices on the pie | -> mouth-watering pie, flag SPICED; a lost spiced pie is handed back by Nails | item-on-item; lost spiced pie at 13/SPICED (no room: the "hazy" lines, then room: the same mouth-watering pie) |
| 18 | Climb the Pick and Lute spiral stairs, talk to Rolo | serving talk (stage 15); the name menu -> 20 (name in flags); Rolo's "Let's see what it tastes like..." -> the fade: the player is moved downstairs (2888,3445,0) and the countdown, WARNING box, menu and the rest play there; the end -> 25 + CARTED, the player before Nails | interrupted at the name menu by a walk + relog; name chosen; moved downstairs before "Five...four..."; relog downstairs; Rolo (still drawn at 20 with the arrogant Kepple) resumes; "I think I've had enough, thanks."; lands before Nails |
| 19 | Talk to Nails | "after giving Rolo the pie" talk: CARTED -> stage 25/0 (Rolo gone: chair and traumatised Kepple are drawn from the end of the scene) | chair + traumatised Kepple asserted right after the scene, before the talk; chest refused before the talk; relog; transcript; per-viewer visibility (a stage-0 stranger still sees Rolo) |
| 20 | Climb the stairs, open the chest, steal the seal | chest 67552 via varbit 13242 (Open -> Search/Close); first open picks the lock and takes the seal (flags SEAL_FOUND+CHEST_OPEN), or with a full backpack finds it; replacement seal; "The chest is empty."; Close; "Urgh...that smell!" on arriving upstairs | first open WITH room (seal + box), Search, Close; staged row: full-backpack first open, replacement refused with no room, stale form, Search, empty, Close; force-chat read from the tick |
| 21 | Talk to Nails: forged letter | seal -> letter (one exchange) -> stage 30; letter "Read"; lost letter replaced | transcript, Read, lost + replaced |
| 22 | Deliver the letter to Pierre | letter taken -> stage 35 (without the letter: the transcript's refusal) | both |
| 23 | Talk to Nails: complete | XP, spices and 5 meat pies; full backpack: XP now, pies/spices later (Nails' transcript lines); the pouch adds 50 life points to every bite of food while carried or worn | full backpack -> completion screen with owed line, claim in two parts; a meat pie bite heals 25+5 carried, 25+5 worn, 25 with the pouch banked; staged second completion with room -> everything at once |

## Stage mapping (varbit 13240)

The cache pins the stage set: multi-NPC 14917 (Kepple) is drawn only at 0,5,6,9,10,11,13,15,20 (14918, the arrogant Kepple) and
25,30,35,40 (14919, traumatised); multi-NPC 15081 is Rolo at 0,5,6,9-13,15,20 and his chair elsewhere; multiloc 114182 (bait barrel)
searchable at 5-13 (the wiki: no longer searchable after serving the pie). The wiki says Rolo "can no longer be found" after eating the
pie and Kepple cowers "in the aftermath", so 20 is the last value before the illness and the end of the scene writes 25:

| value | meaning | flags | morph evidence |
|---|---|---|---|
| 5 | started: make maggoty flour | HOPPER 1, MILLED 2 (MILLED -> varbit 16630 = 1, bin 67772) | barrel 114181, Kepple 14918, Rolo |
| 6 | pie shell received: bury a crayfish | - | same |
| 9 | manky crayfish shown: stinking potato | ASSEMBLED 1, COOKED 2 | same |
| 10 | potato shown ("bleaching") or uncooked pie shown: bake the pie | ASSEMBLED 1, COOKED 2 | same |
| 11 | cooked pie shown: pickpocket Pierre | - | same |
| 13 | spices stolen | SPICED 1 | last barrel value |
| 15 | pie on Rolo's table (serving talk, name menu) | - | Rolo, Kepple 14918 |
| 20 | pie named, Rolo eating (the vomit scene; resumable from Rolo) | 1-3 = the name chosen | Rolo, Kepple 14918 (last value before the illness) |
| 25 | Rolo carted away; CARTED = not yet reported to Nails; then steal the seal | CARTED 4 alone; then 0, SEAL_FOUND 2, SEAL_FOUND+CHEST_OPEN 3 (-> varbit 13242, chest 67551) | chair, Kepple 14919 |
| 30 | forged letter: deliver to Pierre | - | chair, 14919 |
| 35 | Pierre read it: tell Nails | - | chair, 14919 |
| 40 | complete | 0-5 = meat pies still owed; DELIVERED (framework) | chair, 14919 |

Values 7, 8, 12, 14, 16-19, 21-24, ... are never written (Kepple would vanish). `legal` lists exactly the rows above (JUnit).

## Ids (all pinned, names checked in `verifyMore` and dumps)

- NPCs: 15085 Nails Newton, 15081 (multi) / 15082 Rolo the Stout / 15083 Heavily reinforced chair, 14917 (multi) / 14918 / 14919 Kepple, 15086 Foppish Pierre ("Pickpocket" = option 3).
- Items: 313 Fishing bait, 1931 Empty pot, 1942 Raw potato, 1947 Wheat, 2327 Meat pie, 13435 Raw crayfish, 23071 Maggoty flour, 23072 Maggoty pie shell, 23073 Manky crayfish, 23074 Stinking potato, 23075 Terrible pie (uncooked), 23076 Terrible pie, 23077 Expensive spices (quest, Destroy only), 23078 Mouth-watering pie, 23079 Seal, 23080 Forged letter ("Read"), 23081 Expensive spices (reward, "Wear"; param 3200 "Restores 50 extra health whenever you eat a piece of food.").
- Objects (950 map): 67770 flour bin multiloc (varbit 16630 on varp 3259, 67771 empty / 67772 Take-flour) at 2893,3424,0; 67774 Hopper (Investigate) 2893,3426,1; 67775 Hopper controls (Operate) 2894,3425,1; 114182 bait barrel multiloc (114180/114181) 2907,3411,0; 67552 chest multiloc (varbit 13242, 67550 Open / 67551 Search,Close) 2895,3443,1; 66473/66474 Hole (Inspect) 2873,3488 / 2868,3475; 67060/67061 Oven (Cook-at) 2897,3443 / 2897,3440.
- Ranges ("any other range"): the 194 object definitions the Cooking skill treats as a range (loaded, not a multiloc, a Cook / Cook at / Cook on option, not a fire by name), found by `tools/quests100/pie/PieRangeScan.java` over all 140,252 definitions: 41 "Range", 110 "Cooking range (lit)", 8 "Cooking range", 9 "Oven", 8 "Cooking Station", stoves, grills, the Cooks' Guild range, the Lumbridge range (114)... Listed in `RANGES`, pinned, each re-checked in `verifyMore`, and accepted at runtime only while `Native950Cooking.isCookingObject` holds and `Native950CookingTable.kind` is not FIRE.
- Tiles: Nails 2881,3444; "standing before Nails" 2882,3444,0; "showing the player downstairs" 2888,3445,0 (Pick and Lute ground floor at the foot of the spiral stairs, free floor per `tools/quests100/pie/PieFloorMap.java`).
- Varbits: 13240 (quest), 13242 (chest, sibling bit 9 on the quest varp), 16630 (flour bin, varp 3259 bits 1-5; no other catalogue quest uses varp 3259).
- Burial areas: the three "Crayfish burying area" polygons of Map:Let Them Eat Pie.
- Round 2: NPC 14860 Head Farmer Jones (option 5 "Trade", store 2072 - its Free! section is the retail free-sample container 661:
  5318 Potato seed x3, 1942 Raw potato x1, `resources/native950/shop-free-samples-950.tsv:20-21`); item 5318 Potato seed; object
  66572, the Taverley potato patch multiloc on varbit 150 (varp 28 bits 0-3), forms 66576-66573 "Potato patch" (wiki "Potato patch":
  id1 66573, id2 66574-66576; `reports/farming-patch-locations.tsv:64` places 66572 at 2890,3466-3468). All four pinned and
  name-checked in `verifyMore` (the patch: varbit 150 and form 3 = 66573).

## NPC placement

- Standing (Taverley city table, used as is): Nails Newton 2881,3444; Foppish Pierre 2882,3423; Rolo 15082 and the chair 15083, both at 2896,3443,1 (the table places both children of multi-NPC 15081 on one tile; the module's `visible` shows each viewer exactly the child the cache table picks for their own quest value).
- Standing, used as is (round 2): Head Farmer Jones 14860 at 2889,3468 (Taverley city table) for the free raw potato; the acceptance
  asserts exactly one.
- Placed by the module: Kepple is in no table. Two `spawns()` rows at the wiki pin (plane 1, 2894,3445; free floor checked), 14918 and 14919, each `shownTo` exactly when multi-NPC 14917's table picks it. Proved placed once, idempotent, and per viewer.

## Rewards

Completion screen = params 7818 + 7823 (exact): "1 Quest Point<br>100 Cooking XP<br>150 Thieving XP<br>Pouch of expensive spices (+50 lifepoints from all food when worn or carried)<br>5 meat pies".
With six free slots everything goes in one exchange (`Native950QuestRewards.complete`, DELIVERED). With fewer, the transcript's order:
the XP is delivered, Nails says "I have some pies for you by the way...", the flags keep the 5 pies owed and the spices come back through
the post-quest "not owned anywhere" rule (the wiki: Nails replaces lost spices). Post-quest talks hand the spices, then 1-5 pies as room
allows (the transcript's "one to five"). XP locked: the framework keeps the XP owed and Nails' claim branch pays it.

The pouch's effect is implemented: while 23081 is in the backpack or worn, every bite eaten through `Native950Food.eat` restores 50
more life points (5 engine units; the item page: "does not need to be equipped ... it only needs to be in a player's backpack"). It goes
through a small generic hook (`Native950FoodHealBonuses`, see Shared edits) that the module registers once.

## Limitations (honest)

- No camera or fade packet is verified on this revision, and Rolo's vomiting sound effects are not staged: the story beats are the
  transcript's lines. The two fades are real moves inside a short narrated scene: to the Pick and Lute's ground floor (2888,3445,0)
  after Rolo's "Let's see what it tastes like...", and to "standing before Nails" (2882,3444,0) at the end. The serving fade ("Rolo is
  seated at the table; the player stands next to him") and "The player walks out of the room" are carried by the lines only. The burial
  "fades" are the transcript's "Some time passes..." message and box.
- If the downstairs half of the scene is interrupted (logout, walking out of the pub), the player is still at stage 20 and talks to Rolo
  again upstairs: he says his "Let's see what it tastes like..." line and the fade plays again. Retail's behaviour here is undocumented.
- "With potatoes growing in the nearby patch" (the transcript's player line "I have a crop of potatoes growing at the moment..." and
  Nails' "Even better. Go and check on them instead.", in both potato talks) is wired: `Native950QLetThemEatPie.potatoesGrowing`
  reads the Farming skill's saved patch rows for a live potato crop in the Taverley potato patch (66572), and the lines follow the
  Jones line (Nails' "instead" answers it). But the Farming skill does not implement that patch yet - 66572 is not a row of
  `resources/native950/farming-patches-950.tsv`, so `Native950Farming.valid` refuses any row naming it - so in game today the two
  lines cannot appear. The predicate is proven in JUnit (`potatoCropOnlyInTheTaverleyPatch`); the acceptance proves the lines are
  absent without a crop. They become live, with no change here, once Farming adds the patch (Friction 23).
- Undocumented refusals (Investigate/Inspect without the items, controls with an empty hopper, the chest after the quest) say
  "Nothing interesting happens." / "The chest is empty."; retail wording unknown. Chest "Close" is silent.
- Reused transcript lines where the transcript has none: Nails at stages 15 and 20 ("Well, if you've got the spiced pie..."); the chest
  opened after the scene but before telling Nails (the player's own "I should check back with Nails and let him know, while they cart
  Rolo away and clean up." - the wiki: "After talking to Nails, go back upstairs and steal the seal"); Nails with the cooked pie owned but
  not in the backpack ("Yea. Then bring it to me so I can have a look, ok?", then the menu). The "pomme de kebbit pie" echo is Rolo's
  (the wiki attributes it to the player, evidently a transcription slip).
- The bait barrel gives 1 fishing bait (the wiki gives no quantity; the hopper takes 1).
- Pickpocketing: the first successful pick in the quest window yields the spices (plus the Thieving skill's own coins). The quest page
  says "It may take several tries to get the expensive spices, as you may also receive 20 coins", i.e. retail can give a coins-only
  success during the quest; the wiki gives no rate (Pierre's pickpocket table lists only coins, "Always"), so no invented rate was added
  and the "several tries" come only from the skill's own failure chance.
- The historical troll-corpse lines are omitted (marked historical by the wiki).

## Shared edits

1. `game/com/rs/game/player/client/Native950Food.java` line 129: one in-place change, `player.heal(heal, extra);` ->
   `player.heal(heal + Native950FoodHealBonuses.bonus(player), extra); // QUESTS100: ...`. The bonus is added only on the heal itself,
   after the heal/extra refusal (line 126, byte-identical to master again since round 2) and the slot exchange, so a refused bite is
   unaffected; `bonus` never throws (a throwing bonus is ignored). Same line count, the 3 CRLF lines (85-87) untouched: the file stays
   `mixed(3/161)` as on master.
2. New generic class `game/com/rs/game/player/client/Native950FoodHealBonuses.java`: `register(owner, ToIntFunction<Player>)` /
   `bonus(player)`, keyed by owner, clamped 0..1000, isolated (a throwing bonus is ignored). Any quest reward with a "+N life points
   from food" effect can register there. The coordinator may prefer to move it into the foundation.

## Friction (pilot wave - for the coordinator)

1. **Kit does not handle the 1189 item box** (the presentation guide's recommended `Native950QuestScript.item`):
   `Native950QuestAcceptanceKit.java:653-655` `cont()` sets `lastComponent = face == 1186 ? 8 : 15` and then checks the decoded click as
   1189:15 while the fixture sends 1189:20 (`Native950QuestTestFixture.java:262`) -> the check fails; `dialogue()` (`:641`) breaks out of
   the loop at face 1189; `pump()` (`:1112`) never records the box text (1189:3), so `expectTranscript/expectLine` cannot see item boxes.
   Worked around in my acceptance (`pages`/`itemBox`/`box`). Fix: treat 1189 like the other faces with component 20 and record
   `(1189<<16|3)` as `item: <text>`. (Confirmed again by the round-1 verifier.)
2. **Message boxes are recorded with markup**: `box: <p=1>text` (`:1112`), so `expectTranscript("box: text")` fails; the gotcha list
   (QUEST-TESTING §5.4) does not mention it. Strip `<p=1>` or document it.
3. **Generic "Climb" stairs open a menu** ("Which way would you like to climb?" `Native950ObjectNavigation.java:369`): tests must answer
   "Climb up"/"Climb down"; worth a line in QUEST-TESTING.
4. **No pickpocket hook**: quests with a "pickpocket X for a quest item" step (this one; likely others in the 100) have no module hook
   into Thieving success. I wrapped `Native950Thieving.Journey` in my own `Action` and detected success through `Player.getTimesStolen()`
   (`Native950QLetThemEatPie.Lift`). A generic `onPickpocket(p, npc)` / extra-loot hook in `Native950Thieving.Journey.finish`
   (`Native950Thieving.java:~190`) would be cleaner.
5. **City tables place every child of a multi-NPC** (Rolo 15082 and chair 15083 on one tile, for everyone) - any quest with such an NPC
   must hide the wrong child per viewer (`visible`); worth a note in QUEST-AUTHORING §6 and a survey of other double placements.
6. **`Native950QuestExchange` refuses while the player has walk steps** (`ready` = `Native950SheepShearer.ready`, `:56-59`), so an
   exchange from `afterMovement` (area triggers) silently fails unless the player is stopped first (I call `Native950QuestScene.begin`).
   Document it in the `afterMovement` row of QUEST-AUTHORING §2.
7. **Player force-chat is invisible to the kit**: the fixture sends no PLAYER_INFO and resets masks each tick
   (`Native950QuestTestFixture.java:71-73`); I read the mask inside `f.worldTick`'s after-movement callback with `settle = 0`. A kit
   `expectForceTalk` would help.
8. **Skill XP in expectations**: ordinary skill XP is multiplied by the server rate (Pierre's 8 Thieving XP arrived as 28) while quest
   reward XP is exact; `expectXp` docs should say so.
9. **`legalRow` needs the cache** (`Native950QuestBase.java:74-77` -> `completed()` -> catalogue), so the DELIVERED rule cannot be
   unit-tested in JUnit without a cache; fine, but the authoring guide suggests JUnit for "legal rows".
10. **Runtime**: the acceptance takes ~35-50 s wall clock (liveWorld over 3 regions + 24 relogs), not the 6-10 s
    `notes/QUEST-TESTING-950.md:16` quotes (the verifier also measured CityPopulationAcceptance at 80 s).
11. ~~Data gap: `shops.json` lacks Head Farmer Jones's free raw potato~~ - **wrong** (round 2): the potato is a free sample of store
    2072 (`resources/native950/shop-free-samples-950.tsv:21`, container 661), not a `shops.json` row; see Friction 22.

Round 1 additions:

12. **No food/heal hook for reward-item effects** (the pouch's "+50 life points from all food"): quest modules cannot reach
    `Native950Food.eat`. Added the generic `Native950FoodHealBonuses` + one call in `Native950Food.java:126` (Shared edits); the
    foundation should own such a hook (other rewards with passive item effects will need the same).
13. **Object hooks are id-scoped, so "any range" means listing every range id** (`Native950QuestHooks.java:125,151` index by
    `objectIds()`): 194 ids, pinned. Other quests with "use X on a range / furnace / anvil / fire" steps will repeat this; a foundation
    station hook (item-on-cooking-station by `Native950Cooking.isCookingObject` / `Native950CookingTable.kind`) would be cheaper.
14. **A conversation cannot survive moving the player** (a cutscene fade to another floor): the router remembers the NPC the talk
    started from and refuses the next Continue once it is out of reach (`Native950Interactions.java:660-667` `dialogueNpcAvailable`,
    `:674`), and `Player.useStairs` locks the player (`Player.lock` is wall clock, `Player.java:4604`) which cancels conversations each
    tick (`Native950Interactions.java:1078`). I end Rolo's conversation, move with `setNextWorldTile` inside a `Native950QuestScene`,
    and open the downstairs conversation from a `WorldTask` once the player has arrived (`Native950QLetThemEatPieDialogue.downstairs`).
    A foundation "scene move" helper (move, then continue the script with a new guard) would save every cutscene quest this dance.
15. **`eol_check.py` flags any added line in a mixed-EOL file** (`temp/quests100/eol_check.py:11-13,24`: the style label
    `mixed(c/n)` includes the total line count): my first version of the Native950Food hook (+11 LF lines, the 3 CRLF lines
    byte-identical, `git diff` +11 -0) was reported as `master: mixed(3/161) -> now mixed(3/172)`. I reduced the shared edit to a
    one-line in-place change (which is also the smaller merge footprint). Fix: compare the CRLF count (or the set of CRLF lines).
    Related: the Edit tool rewrote that file's 3 CRLF lines to LF on a nearby edit, and `sed -i` in Git Bash strips CRs; byte-level
    Python edits are the safe way to touch mixed files.
16. **Kit setup gaps**: no bank-withdraw helper (I used `p().getBank().removeItem`), no floor-item count (the kit's `floorItem`
    returns one; I wrote `lying(k, id)`), and eating twice needs a reset of the wall-clock food delay (`Player.addFoodDelay`,
    `Player.java:2332`); a kit `eat(id)` returning the heal would help food-effect quests.
17. I confirm the verifier's tooling notes: `tools.sh:107` prints `out/$name-full` even when `Q_OUT` is set (the real directory is
    `out/$Q_OUT-full`); and the gate baseline predates the foundation. The verifier's kit notes on `pickup()` value equality with
    duplicate floor stacks and on a soft-check mode also stand (not re-measured here).
18. **`gate.sh` needs absolute `--tree`/`--classes` paths**: with the relative paths the AGENT-BRIEF's example suggests
    (`--tree <wt> --classes <out>-full`) every class fails "Could not find or load main class" (`gate.sh:19` builds the classpath
    with `cygpath -w` of the relative path, then runs from `$TREE`). Say "absolute" in the brief or resolve the paths in the script.
19. QUEST-TESTING row E should ask for one uninterrupted pass in exact Quick-guide order before any edge-case detour: the stage-9
    ordering bug fixed in round 1 was hidden because the original acceptance inserted a Nails talk between the hole and the pie.

Round 2 additions:

20. **The kit does not load the stores.** `Native950QuestAcceptanceKit.main` never runs `ShopsDataParser.init()` (the live boot does,
    `Native950Bootstrap.java:545`), so in an acceptance an NPC's Trade reaches `Native950Shops.interact` (the merchant row, the
    reach, the pins all pass) and then `ShopsDataParser.openShop` finds no viewer and returns false (`ShopsDataParser.java:100-102`)
    with no message: the store silently never opens. Found with `tools/quests100/pie/PieJonesProbe.java`. Worked around by calling
    `ShopsDataParser.init()` at the top of my acceptance. Fix: the kit's world boot should load the stores like the server does.
21. **A store opened in a test cannot be closed with `k.closeModal()`** for 1500 ms of wall clock (`Native950ShopUi.CLOSE_GRACE_MILLIS`,
    `Native950ShopUi.java:147`; the close is logged as the client settling the open), and neither the kit's teleport-approach nor an
    object click closes it. The window frame's X closes it at once: `k.button(1265, 217, 1, -1, -1)`. Worth a QUEST-TESTING line, and a
    kit `trade(npc)` / `takeFree(itemId)` helper (the Free! cells are `1265:14`, option 2 = Take 1, slot = the cell).
22. **Store data is split in two places**: paid rows in `data/items/shops.json`, free rows (wiki "sell 0") in
    `resources/native950/shop-free-samples-950.tsv` on the retail free-sample containers. Round 1 (me) and the round-1 and round-2
    verifiers all looked only at `shops.json` and concluded Head Farmer Jones's free raw potato was missing. One sentence in
    QUEST-AUTHORING ("an item a shopkeeper gives free is a free sample: check shop-free-samples-950.tsv") would prevent it.
23. **Farming lacks the Taverley potato patch** (66572, F2P, wiki "Potato patch", released with this quest): it is not a row of
    `resources/native950/farming-patches-950.tsv` although `reports/farming.md:165` lists "the F2P potato patch" as implemented
    (`reports/farming-audit.md:269,380` still plans it). This quest's "potatoes growing in the nearby patch" lines wait on it (Limitations).
24. `q_compile` with `Q_OUT` prints "compiled N changed file(s) into out/<name>" (`tools.sh:94`) though it wrote `out/<Q_OUT>` - the same
    message bug as Friction 17 for `q_compile_full`; I checked the directories by hand before trusting the mutant builds.
25. The kit's `expectMenu` compares the whole label list; skill- or item-gated options (this quest's Cooking-below-10 question; many
    quests have one) want an `expectOffered(label)` / `expectNotOffered(label)` (I wrote `offers(k, label, bool)`).
26. Friction 15 still stands (`eol_check.py` unchanged): for the round-2 verifier's readability finding I moved the bonus onto the
    heal call instead (a changed line, not an added one).

## Verification fixes (round 1)

| # | Finding (severity) | Outcome |
|---|---|---|
| 1 | After Rolo eats, stage 20 still draws him and the arrogant Kepple (major) | **Fixed.** Stages remapped: 15 = pie on the table, 20 = named + eating (the name in flags 1-3), the end of the scene writes 25 + CARTED (chair and traumatised Kepple drawn at once); Nails' "after giving Rolo the pie" talk clears CARTED. The invented stage-20 Rolo line is gone. Acceptance: chair + traumatised Kepple asserted right after the scene, before Nails; Rolo + arrogant Kepple asserted at 20; chest refused until Nails is told; malformed rows {15,1}, {20,0}, {20,4}, {25,6}. Mutant (end writes 25/0) FAILS. |
| 2 | The pouch's +50 life points from food not implemented (major) | **Fixed.** `Native950FoodHealBonuses` + one call in `Native950Food.eat`; the module registers "pouch carried or worn -> +5 engine units". Acceptance: a meat pie bite heals 25+5 carried, 25+5 worn, 25 with the pouch banked. Mutant (bonus 0) FAILS. |
| 3 | Vomit scene: the move downstairs comes after the whole exchange (minor) | **Fixed.** After Rolo's "Let's see what it tastes like..." the conversation ends, the player is moved to 2888,3445,0 inside a short narrated scene, and the countdown, WARNING box, menu and the rest open there; the final move before Nails stays. Acceptance: player downstairs with the "Five...four..." page open; relog downstairs and resume from Rolo. Mutant (no move) FAILS. |
| 4 | Wrong Nails lines for "make and cook the pie yourself" (minor) | **Fixed** with #6: at 9/10 with the pie cooked Nails goes straight to "Hey Nails, check this pie out!"; a cooked pie owned but not held gets a reminder and the menu instead of a silent end. |
| 5 | Pierre always gives the spices on the first success (minor, optional) | **Kept, stated plainly** (Limitations): no rate is sourced (Pierre's pickpocket table: coins "Always"), so no invented rate. |
| 6 | Quick-guide order at stage 9 takes two Nails talks (major) | **Fixed.** Stage 9 with an assembled pie is `bake()`'s: cooked -> "Hey Nails, check this pie out!", 9 -> 11; uncooked -> prettysimple, 9 -> 10; `everything()` counts only the three ingredients. Acceptance: one uninterrupted Quick-guide pass (hole without/with potato -> make -> pub oven -> ONE Nails talk -> 11/0, no potato or bleaching lines), then staged detours. Mutant (old routing) FAILS. |
| 7 | Acceptance never opens the chest with room first (major) | **Fixed.** The main path opens the chest with room (seal + "You pick the lock on the chest and take the seal from the chest.", 25/3); the full-backpack first open runs on a restaged row. The verifier's mutant (`() -> false && ...`) now FAILS. |
| 8 | Holes' Inspect claimed at every stage (minor) | **Fixed.** Inspect is claimed only at stages 5-10; raw potato on a hole stays claimed. Acceptance: unclaimed at 0 (no quest line), "You don't need a stinking potato right now." at 6. Mutant FAILS. |
| 9 | Spices duplicated while the first lies on the floor (minor) | **Fixed.** The pickpocket window also closes while the owner's private copy lies in the 3x3 regions around them. Acceptance: a second pick with the spices on the floor gives no spices (floor count stays 1). Mutant FAILS. |
| 10 | Only the pub's ovens cook the pie (minor) | **Fixed.** Any of the 194 cache ranges (pinned, `verifyMore`-checked, runtime `isCookingObject` + not FIRE; Lumbridge keeps Cook's Assistant's gate). Acceptance: range 2728 south of Taverley. Mutant (pub ovens only) FAILS. |
| 11 | Head Farmer Jones has no free raw potato (minor, data) | **Not changed here** (shared `data/items/shops.json`): left to the coordinator, listed in Limitations and Friction 11. |
| 12 | Spices on the first success; retail may give coins only (minor) | **Documented** (Limitations, same as #5). |
| 13 | Report claims coverage the acceptance lacks (minor) | **Fixed.** The acceptance now has the no-potato Inspect and the with-room chest open; the step table's coverage column was rewritten against the new acceptance. |
| 14 | Friction: tooling messages and baselines (minor) | **Reported** (Friction 10, 17); tools.sh and the baseline are coordinator files, not changed here. |
| 15 | Friction: kit gaps (minor) | **Reported** (Friction 1, 6, 16, 17, 19). |

Mutation check (each applied alone to the round-1 code, compiled into `out/let-them-eat-pie-mut`, then reverted): all nine FAIL the
acceptance: old stage-9 routing; pouch bonus 0; chest with-room exchange disabled; floor check removed from the pickpocket window;
hole Inspect claimed at every stage; no move downstairs; scene end writes 25/0; pub ovens only; chest open before the Nails talk.

## Verification fixes (round 2)

| # | Finding (severity) | Outcome |
|---|---|---|
| 1 | Acceptance does not cover the lost-item replacements or two of the three burial areas (minor) | **Reproduced** (none of those lines was in the acceptance; the code was right, untested). **Fixed in the acceptance**: every "I lost the ..." branch through real talks on staged rows - manky crayfish at 9 (then the potato talk 9 -> 10), stinking potato at 10 with no room then with room, uncooked pie at 9/ASSEMBLED (9 -> 10), terrible pie at 10/ASSEMBLED+COOKED (-> 11), the dozen-pie at 11 (no room: "make some space", then the "thick gloves" box) and at 13/0, the spiced pie at 13/SPICED (no room: the "hazy" lines, then the same pie), each asserting the exact item id handed back and that the wrong one is not; walks inside the animal pen (2885,3485 -> 2885,3486) and the wheat field (2893,3395 -> 2894,3395) bury a fresh crayfish, a walk just south of the pen does nothing; the Cooking-below-10 question is asserted offered at 5, 6, 9, 10 (and answered once), not offered with Cooking 10 (at 5 and 10) nor at 11. **Each of the verifier's four mutants now FAILS alone**: TERRIBLE_PIE for the lost spiced pie (acceptance :310), UNCOOKED_PIE for the dozen (:298), STINKING_POTATO for the lost crayfish (:265), pen + wheat field moved 1000 tiles east (:194). Three more of mine fail too: question always offered (:146), offered only at 5-6 (:198), no Jones line (:199). |
| 2 | "Potatoes growing in the nearby patch" lines missing, not a limitation (minor) | **Fixed as far as the engine allows.** The two lines are wired into both potato talks after the Jones line (`noPotato`), keyed to a live potato crop in the Taverley potato patch (66572, beside Head Farmer Jones - wiki "Potato patch") read from `Native950Farming.snapshot`. Farming does not implement that patch yet (not in `farming-patches-950.tsv`, so no saved row can name it), so the lines cannot appear in game today: listed under Limitations, reported as Friction 23. JUnit `potatoCropOnlyInTheTaverleyPatch` proves the predicate (a Catherby potato crop, an onion, a dead crop and a raked patch do not count; a mutant without the patch check FAILS); the acceptance asserts the lines are absent without a crop. |
| 3 | Head Farmer Jones has no free raw potato (minor, data) | **Refuted.** Store 2072's free raw potato exists as a free sample: `resources/native950/shop-free-samples-950.tsv:21` (`2072 661 40 1942 1 Raw potato`, retail container 661 whose cache stock list is exactly 5318 x3 + 1942 x1). Nothing to add to `data/items/shops.json`. The acceptance now takes it through real inputs at stage 9 (Jones's Trade -> Take 1 on Free! cell 1 -> 1 raw potato, coins unchanged; a second Take gives none; the window X closes the store) and puts that potato in the kebbit hole instead of a staged one. Round 1's Limitation and Friction 11 corrected. (Needs the store load the kit skips, Friction 20.) |
| 4 | The Native950Food edit puts a statement after an early return on one line (minor) | **Fixed another way.** `eol_check.py` still counts total lines, so instead of splitting the line the bonus moved onto the heal call: line 126 is byte-identical to master again and line 129 reads `player.heal(heal + Native950FoodHealBonuses.bonus(player), extra);` - no statement shares a line with the refusal, same line count, `q_check_eol` 0. Re-run: pouch bites 25+5 carried / worn, 25 banked (a mutant without the bonus FAILS at :432), `Native950FoodTest`, `Native950CookingFourthPassAcceptance` ("pie bites" line) PASS. |

Mutation check (round 2): nine mutants, each compiled alone into its own out dir and run (logs `temp/quests100/out/ltep-m*-accept.log`,
`ltep-m8-junit.log`), all FAIL at the intended check; their build dirs were removed afterwards.

## Test commands and results

```
source <project>/temp/quests100/tools.sh
q_compile let-them-eat-pie
q_run let-them-eat-pie com.rs.game.player.client.Native950QLetThemEatPieAcceptance     (round 2)
  -> PASS Let Them Eat Pie: 2242 checks, 710 encrypted inputs, 24 in-memory save/relog rounds, 558 dialogue lines, 6 negative controls; Nails' offer, Not Right Now, requirement gate, Accept; bait barrel + ground bait, wheat, watermill stairs, hopper (veto, wrong order), controls, flour bin (full backpack, stale form); shell; holes' Inspect unclaimed at 0 and answered at 6; Cooking-below-10 question offered at 5, 6, 9 and 10 (answered at 5), not with Cooking 10 (5, 10) nor at 11; crayfish buried by walking into the flax field, the animal pen and the wheat field (nothing just outside the pen); Head Farmer Jones's Trade: his store's one free raw potato; Quick-guide order uninterrupted (hole without and with a potato, pie made, pub oven, ONE Nails talk 9 -> 11); staged detours (uncooked pie at 9, lost crust, another range, banked pie); every lost-item replacement from Nails (manky crayfish at 9, stinking potato at 10 without then with room, uncooked pie at 9, terrible pie at 10, a dozen-pie at 11 without then with room and at 13, the spiced pie at 13 without then with room); Pierre pickpocketed via the Thieving skill (full backpack: spices to the floor, no second spices while they lie there; lost spices re-stolen; ordinary pocket after); spiced pie; Rolo scene interrupted at the name menu + relog, fade downstairs before the countdown, relog downstairs + resumed from Rolo; chair and traumatised Kepple right after the scene, chest refused until Nails is told; Kepple both forms and Rolo/chair per viewer stage (a stage-0 stranger still sees Rolo); upstairs force-chat; chest (room first, then full backpack, stale form, close); forged letter lost and replaced; completion owed-then-claimed in two parts and all-at-once; the pouch's +50 LP per bite carried and worn, none banked; 0 -> 1 QP; 11 malformed rows
  (round 1 was: PASS Let Them Eat Pie: 1873 checks, 576 encrypted inputs, 24 in-memory save/relog rounds, 453 dialogue lines, 6 negative controls; Nails' offer, Not Right Now, requirement gate, Accept; bait barrel + ground bait, wheat, watermill stairs, hopper (veto, wrong order), controls, flour bin (full backpack, stale form); shell; holes' Inspect unclaimed at 0 and answered at 6; crayfish buried by walking into the flax field; Quick-guide order uninterrupted (hole without and with a potato, pie made, pub oven, ONE Nails talk 9 -> 11); staged detours (uncooked pie at 9, lost crust, another range, banked pie); Pierre pickpocketed via the Thieving skill (full backpack: spices to the floor, no second spices while they lie there; lost spices re-stolen; ordinary pocket after); spiced pie; Rolo scene interrupted at the name menu + relog, fade downstairs before the countdown, relog downstairs + resumed from Rolo; chair and traumatised Kepple right after the scene, chest refused until Nails is told; Kepple both forms and Rolo/chair per viewer stage (a stage-0 stranger still sees Rolo); upstairs force-chat; chest (room first, then full backpack, stale form, close); forged letter lost and replaced; completion owed-then-claimed in two parts and all-at-once; the pouch's +50 LP per bite carried and worn, none banked; 0 -> 1 QP; 11 malformed rows)
q_test let-them-eat-pie Native950QLetThemEatPieTest Native950FoodTest    -> OK (13 tests; round 2 adds potatoCropOnlyInTheTaverleyPatch)
q_run let-them-eat-pie com.rs.game.player.client.Native950QuestPipelineAcceptance
  -> PASS quest completion pipeline: 488 checks over 11 registered quests (... 1 landed table modules ...)
q_run let-them-eat-pie com.rs.game.player.client.Native950QuestModulesAcceptance -> PASS quest modules: 135 checks, 59 encrypted inputs
q_run let-them-eat-pie com.rs.game.player.client.Native950QuestSeamAcceptance    -> PASS quest seam fixes: 84 checks, 56 encrypted inputs
q_run let-them-eat-pie com.rs.game.player.client.Native950CookingFourthPassAcceptance -> PASS (every line), incl. "wiki healing values, overheal foods, jellyfish portions and pie bites"
q_compile_full let-them-eat-pie                                 -> [q] full compile OK (round 2: 1 m 53 s; out dir removed afterwards)
bash gate.sh accept --tree <abs wt> --classes <abs out>/let-them-eat-pie-full --label let-them-eat-pie-r2 --parallel 5 \
     Native950QLetThemEatPieAcceptance Native950CookingFourthPassAcceptance Native950QuestPipelineAcceptance \
     Native950QuestModulesAcceptance Native950QuestSeamAcceptance    -> 5 passed, 0 failed of 5 (round 2, on the full compile)
q_check_eol let-them-eat-pie                                    -> --- 0 rewritten file(s) found
```

## Time spent

Round 0: about 1 h 5 min (15:00-16:05). Round 1 (fixes): about 1 h 5 min (17:25-18:30): reproduction and reading 20 min, fixes 20 min,
acceptance extension + mutants 15 min, report 10 min. Round 2 (fixes): about 1 h 30 min (19:19-20:50): reading and reproduction 25 min
(including finding the free-sample potato and the Farming patch gap), code + acceptance 30 min, the kit's store gap (probe) 10 min,
mutants 10 min, full compile + gate 5 min, report 10 min.
