# Shield of Arrav (QUESTS100 pilot wave)

| | |
|---|---|
| Quest | Shield of Arrav (F2P, Novice, 1 QP; the 13 February 2017 rework: one player joins both gangs) |
| Catalogue key / definition | 15 / 63, varp 2738 {started 1, completed 7} |
| Module | `game/com/rs/game/player/client/Native950QShieldOfArrav.java` (state, hooks, transactions) + `Native950QShieldOfArravScripts.java` (conversations) |
| Pins | `resources/native950/quest-15-950.properties` (24 pins: definition, varp 2738, enum 2252, 8 NPCs, 7 items, 6 objects) |
| Acceptance | `Native950QShieldOfArravAcceptance.java` (kit) + JUnit `tests/modern947/Native950QShieldOfArravTest.java` |
| Branch / worktree | `q/shield-of-arrav` / `temp/quests100/wt/shield-of-arrav` (off master b5f9144) |
| Commit | see `git -C temp/quests100/wt/shield-of-arrav log -1` (the final report commit); verification fixes round 1 in cd757e1 and the report commit after it; round 2 (acceptance only) in the last commit |
| Sources | RS3 wiki `Shield of Arrav`, `Shield of Arrav/Quick guide`, `Transcript:Shield of Arrav`, `Transcript:The Shield of Arrav book`, `Transcript:Intel report`, `Transcript:Charlie the Tramp`, `Transcript:Jonny the beard`, `Transcript:Baraek`, `Transcript:Katrine`, `Transcript:Historian Minas`, `Historian Minas`, `Antique lamp (Kudos)`, item pages (book, report, both halves, crossbow, restored shield), `Jonny the beard`, `Weaponsmaster`, `Phoenix Gang Hideout`, `Bookcase (The Shield of Arrav book)` - all read 23 Sep 2026 |

## PASS lines

Pasted verbatim from `temp/quests100/out/shield-of-arrav-fix2-run1.log` (round 2; run 2, `shield-of-arrav-fix2-run2.log`, prints the
byte-identical line):

```
PASS Shield of Arrav: 1693 checks, 460 encrypted inputs, 26 in-memory save/relog rounds, 345 dialogue lines, 6 negative controls; Reldo's chooser + Accept, the bookcase (full backpack, forged op), the book, Baraek's bribe (no coins, veto, walk-away) and post-bribe menu, the hideout ladder, the locked Phoenix door (stranger, and Black Arm member during and after the quest), Straven, Jonny killed 3 times by an unboosted level-1 fighter through native combat (3 x 900-tick rounds) + his private intel report (none while one is owned or after the quest), the member door, the walk through the sanctum's three doors to the chest, the stash ladder gate (stranger and Black Arm member), the two world-spawn crossbows, Charlie's 10 coins (the Quick guide's option), 5+5 (pouch then backpack) and 4+6 split (vetoed, then paid), Charlie's Standard dialogue before and after the quest, Katrine's ordinary lines before Charlie, Katrine, the Black Arm door, staircase and cupboard, the fused shield, King Roald paying 1,200 coins for the shield (backpack full but for its slot) and, staged again, owing them under a veto then paying on a claim, 0 -> 1 QP, allegiance switching both ways (both gang doors follow it), a relog after every stage, 6 malformed rows
JUnit Native950QShieldOfArravTest: OK (4 tests)
```

Round 1's line (`out/shield-of-arrav-fix1-run1.log`) was the same program before the round-2 checks: 1628 checks, 446 encrypted inputs.

(The round-0 report pasted a PASS line that had been edited by hand - "the two world-spawn crossbows" where the program printed "two
private crossbows". The summary string itself now says "the two world-spawn crossbows" and the line above is the program's output.)

Gate (`gate.sh accept --tree <abs>/wt/shield-of-arrav --classes <abs>/out/shield-of-arrav-full --label shield-of-arrav-fix1 --parallel 3 <10 classes>`):
10 passed, 0 failed of 10 - Native950QShieldOfArravAcceptance, Native950QuestPipelineAcceptance ("11 registered quests ... 1 landed table
module": this one, staged by `completedState()`), Native950QuestModulesAcceptance, Native950QuestSeamAcceptance,
Native950QuestHelpersAcceptance, Native950QuestKitSelfTestAcceptance, Native950QuestsAcceptance, Native950CityPopulationAcceptance,
Native950GertrudesCatKitAcceptance, Native950QuestCompletionAcceptance. JUnit gate: OK (2707 tests, 279 suites, this quest's 4 included). `q_compile_full`: OK. `q_check_eol`: 0 rewritten files.

## Step table (Quick guide order)

| # | Quick guide step | Implementation | Acceptance |
|---|---|---|---|
| 1 | Talk to Reldo, "I'm in search of a quest.", Accept | Reldo (2661) claimed at stage 0 with the topic "I'm in search of a quest." (shared chooser); `accept(...)` -> registry gate -> stage 1 | D: chooser labels, Not Right Now lines, requirement refusal (a skill pushed into the catalogue row), walked-away answer refused, Accept -> 1 on the wire, replayed Accept refused, relog |
| 2 | Search the centre bookcase for the book | Bookcase 2402 @3212,3493 option 2 "Search": no room -> transcript box; else book 757 in one exchange + "Aha!" + item box; owned anywhere -> "You already own..." item box; stage 0/7 -> "A large collection of books." | full backpack refused, forged op1 rejected, positive Search, second Search, pre-quest and post-quest lines |
| 3 | Read the book | Book "Read": the eight book pages as message boxes; at stage 1 -> 2 and "I should show this book to Reldo..." | every page order, stage 2 on the wire, negative control, relog; Reldo's "Did you find the book? / Try reading it." with the book unread |
| 4 | Reldo: "Do you know where I can find the Phoenix Gang?" | stage 2 -> 3 inside the conversation, "Remind me again" afterwards | transcript lines, stage 3, relog |
| 5 | Baraek: "Can you tell me where...", "Alright. Have 10 gold coins.", "Thanks!" | Baraek (547) topic; bribery menu rebuilt on every return (row 1 is "I haven't got that much." or "Alright..." by the backpack's and pouch's coins together); 10 coins (backpack first, then the pouch) in one exchange with stage 4; "You're really bad at giving directions." continues to the post-bribe menu ("Remind me..." -> the directions again; "Can you sell me some furs?" -> Baraek's ordinary conversation; "Farewell.") | no-coins row, "richer"/"bribery" loops, controller veto keeps coins+stage, walked-away answer rejected, pay -> stage 4 and 0 coins, the complaint -> post-bribe menu -> "Remind me..." -> directions -> complaint -> "Farewell.", the furs row hands over ("Yeah, sure. They're 20 gold coins each."), "Remind me..." topic, relog |
| 6 | Phoenix Gang Hideout, climb down the ladder | existing navigation row 24363 -> 3243,9783 (not this module) | ladder input lands underground |
| 7 | Straven: "I know who you are!", "I'd like to offer you my services." | Straven (644) owned at stages 4-7 (his whole conversation incl. the ordinary rows); stage 4 -> 5 after his instructions | locked Phoenix door first ("This door is securely locked." + box), "Why not?" loop, the exact menu, stage 5, relog, "I haven't managed to find the report yet..." |
| 8 | Kill Jonny the beard | Jonny (645) is the standing city NPC; the module registers his wiki combat row (see Limitations/Friction); kill through the native combat owner | encrypted Attack by an unboosted, unarmed level-1 character (levels and weapon asserted before the kill), the kit's 900-tick combat loop (up to 4 rounds; 1 round was enough for every kill in every run) |
| 9 | Take the intel report | `onNpcDeath` -> `creditOnce` -> a private ground report at the corpse tile for the killer, stages 1-5 and only while no report is owned (wiki: "Only dropped during the Shield of Arrav quest") | Take succeeds; Read shows the report; a second (spawned) Jonny killed while the report is owned drops none; post-quest kill of a test Jonny drops none |
| 10 | Return to Straven | stage 5, report in backpack -> exactSlot exchange consumes it with stage 6; bank-only -> "Let me go get it." | transcript + item box "You hand over the report...", stage 6 flags 0, report gone, negative control, relog |
| 11 | Search the chest (SW corner) | Phoenix door 2397 passes a Phoenix-current member (QuestDoors, no shared swing: "The door automatically opens for you."); chest 2403 "Open" -> "You search the chest." + half 763 once | door from Straven's side (real walk + encrypted Open); then a real walk to the chest with no kit teleport: the chest is not a direct route from the door while the sanctum is shut (checked), so the three ordinary doors 24381 (3249,9774 / 3250,9770 / 3238,9767) are clicked from where the player stands, each ticked until it has swung open, and the chest's Open is clicked from beyond the last one: the router walks the player beside it and the conversation opens (full backpack line); item box, "The chest is empty." + "I'm already carrying this half", relog, exit through the door; the door refuses a Black-Arm-current member (after Katrine's initiation, and again after the quest) and opens for a post-quest Phoenix member |
| 12 | Weapon stash: ladder up, two crossbows | stash ladder 106460 @3252,3384 claimed only while the player is NOT a Phoenix-current member (Weaponsmaster: "Only members of the Phoenix Gang are allowed up here..."); members climb through the ordinary navigation; the two crossbows are the existing world item spawns (worldSpawns.json 3243,3383,1 and 3245,3385,1 = the wiki tiles) | refusal at stage 5 (still on plane 0), climb at stage 6, both Takes, Weaponsmaster's ordinary transcript ("Hello, fellow Phoenix!"), relog, climb down; after Katrine's initiation (Black Arm current) the ladder and the Weaponsmaster refuse again |
| 13 | Charlie: "Do you know where I can find the Black Arm Gang hideout?", "That sounds fair. (Pay 10 gold.)" | Charlie (641) owned at every stage: the quest's five-row menu at stage 6 (four rows at 4-5), his Standard dialogue before (0-3) and after (7) the quest; 10 coins from the backpack and pouch together in one exchange, or 5+5 (HALF_PAID survives a walk-away/relog) | the Quick guide's own path: no coins -> "Oh, wait..."; Katrine not yet claimed (her ordinary lines); 10 coins in the backpack -> "That sounds fair. (Pay 10 gold.)" -> the location line, {6, CHARLIE}, 0 coins, pouch untouched, relog, "Short memory, eh?". Staged back to {6, 0}: 5 from the pouch, "gutter-scum" loop, walk-away at HALF_PAID, relog, 5 from the backpack -> CHARLIE and back to his first menu; staged again: 4 in the backpack + 6 in the pouch, vetoed (nothing taken, stage kept), then paid (both emptied) |
| 14 | Katrine: the join conversation, "No problem. I'll get you two phoenix crossbows." | Katrine (642) owned once Charlie told; every branch of the transcript incl. loops -> KATRINE_TASK | Black Arm door refused first; "What sort of business?", sources, hints loop, "Sounds a little tricky" loop, the task |
| 15 | Give Katrine the crossbows | two crossbows in the backpack -> one exchange -> BLACK_ARM + CURRENT_BLACK_ARM; one -> "I have one..."; none -> directions | one-crossbow branch, the hand-in item box, flags, crossbows gone, relog |
| 16 | North door, staircase, cupboard | Black Arm door 2399 passes a Black-Arm-current member ("You hear heavy bolts..."); staircase is ordinary navigation; cupboard 2400 "Open" -> half 765 once | door, staircase to plane 1, full backpack line, item box, "The cupboard is bare." + "I'm already carrying...", relog |
| 17 | Use one half on the other | item-on-item 763/765 at stage 6 -> restored shield 11164 + item box; otherwise "Nothing interesting happens." | fuse, post-quest refusal |
| 18 | King Roald: "Talk about the Shield of Arrav." | King Roald (648) topic while halves/shield are carried at stage 6 or the reward is owed; halves only -> "cannot accept it in its current state"; shield -> item box + lines -> `finish`: the shield in and 1,200 coins out in one exchange with {7, flags \| DELIVERED}; only when the coins cannot be added, the shield is taken with {7, flags} and the coins are owed | broken-shield lines; the ordinary hand-in with the backpack full but for the shield's slot: {7, done \| DELIVERED}, +1,200 coins, no "not enough room" line, nothing owed, `expectCompleted(qp, "1 Quest Point<br>1,200 coins")`, relog, King Roald no longer claimed; then staged back to {6, done} with the shield: the controller-veto hand-in (shield taken, coins owed, the owed line on the screen), relog, full-backpack claim refused, claim pays 1,200 coins, QP 0 -> 1 on varp 1297 |

Post-quest (I/J): King Roald no longer claimed; Straven as a Black Arm member: "Black Arm dog!" + Join Gang (Yes switches to Phoenix);
the Phoenix door then opens for me and the Black Arm door refuses; Katrine "You've got some guts coming here, Phoenix guy!" (No keeps,
Yes switches back); member chat; the Phoenix door then refuses me again;
Charlie's Standard dialogue after the quest (the Black Arm row -> "Short memory, eh?" and "...and don't tell her I sent you...", the
Phoenix row, "Get a job!"); bookcase "A large collection of books."; halves no longer fuse; no second reward (`expectNoReward`). K:
malformed rows {8,0}, {3,CHARLIE}, {6,32}, {6,HALF_PAID|CHARLIE}, {6,BLACK_ARM|CHARLIE}, {7,HALF_PAID} follow the shared policy.

## Stage mapping

The cache gives only {started 1, completed 7}: no multi-NPC/multiloc reads varp 2738 (`quest-morphs.json`: no morphs), and the only
client scripts reading it (4035, 5200, 8232, decoded with `tools/death2/cs2_decode_950.py`) test `>= 7` and `> 0 && < 7`. The
intermediate values are this port's, monotonic in Quick guide order:

| value | meaning | flags allowed |
|---|---|---|
| 0 | not started | 0 |
| 1 | accepted from Reldo | 0 |
| 2 | read the book | 0 |
| 3 | Reldo sent me to Baraek | 0 |
| 4 | Baraek paid (hideout known) | 0 |
| 5 | Straven's task | 0 |
| 6 | joined the Phoenix Gang (the Black Arm branch lives in flags) | HALF_PAID 1, CHARLIE 2, KATRINE_TASK 4, BLACK_ARM 8, CURRENT_BLACK_ARM 16, each implying the previous; HALF_PAID only without CHARLIE |
| 7 | completed (King Roald) | the same gang bits minus HALF_PAID (allegiance survives completion; Heroes' Quest reads it) + DELIVERED |

`completedState()` = {7, CHARLIE|KATRINE_TASK|BLACK_ARM|CURRENT_BLACK_ARM|DELIVERED} (the Quick guide's end: Black Arm current).

## Ids used (all verified by name in dumps and pinned)

| Kind | Ids |
|---|---|
| NPCs | Reldo 2661, Baraek 547, Straven 644, Jonny the beard 645, Charlie the Tramp 641, Katrine 642, Weaponsmaster 643, King Roald 648 (names, "Talk to", no transforms checked in `verifyMore`; Jonny's "Attack", level 1 and combat params 14=4, 29=110, 2865=110, 26=1, 641=48) |
| Items | The Shield of Arrav book 757, Intel report 761, Broken shield 763 (right, Phoenix chest) / 765 (left, Black Arm cupboard) per the wiki infobox ids, Phoenix crossbow 767, Restored shield 11164, Coins 995 |
| Objects | Bookcase 2402 @3212,3493,0 (op2 Search), Chest 2403 @3235,9761,0 (Open), Cupboard 2400 @3189,3385,1 (Open), Door 2397 @3247,9779,0 (Phoenix, rot 1), Door 2399 @3185,3388,0 (Black Arm, rot 3), Ladder 106460 @3252,3384,0 (Climb up) - map survey `tools/quests100/ArravObjectSurvey.java`. The acceptance also clicks the ordinary sanctum doors 24381 (3249,9774 / 3250,9770 / 3238,9767), which the module does not touch (ObjectNavigation swings them) |
| Definition params | 6852 = 995 / 6864 = 1200 (reward coins), 887 = 995 / 949 = 20 (items needed), 7814 / 7816 text, 7818-7823 empty (all checked) |

## NPC placement

Nothing is authored (`spawns()` is empty): all eight NPCs already stand in the live world (npc-spawn-index: city tables
`varrock`, `cities/world-6-19` for Straven underground). The acceptance proves it with `liveWorld` run twice and
`expectPlacedOnce` for each. The two crossbows are also already placed (world item spawns), so the module places none.

## Rewards

1 QP (from the definition, varp 1297) and 1,200 coins (wiki; cache params 6852 x 6864). The completion screen line is "1,200
coins" (`rewards()` override: the definition's text params are empty). King Roald takes the restored shield and pays in the same
exchange (proved with the backpack full but for the shield's slot); only if the coins cannot be added (proved with a controller veto:
the shield's freed slot means a full backpack alone never blocks it) the shield is taken with the completed stage and the coins are
owed and claimed from him. The members-only Historian Minas kudos + antique lamp is not implemented (see Limitations).

## Limitations (honest)

- **Chooser instead of the NPC's first menu** for Reldo, Baraek and King Roald (foundation design, APPROXIMATED in the scripts).
  `{{Tact|initial}}` after a quest topic ends the conversation rather than re-showing the chooser.
- **Baraek's "Can you sell me some furs?"** in the post-bribe menu (quest=no) hands over to Baraek's ordinary conversation, the one
  the chooser's "Talk about something else." plays (the router's transcript table: "Can you sell me some furs?" / "Yeah, sure. They're
  20 gold coins each."). The fur trade itself is not this quest's and is not implemented here.
- **Books**: the book and the intel report are read as message-box pages; the RS3 book interface is not verified on 950.
- **"Join Gang" pop-up** is a message box + a No/Yes menu; the red door lines' warning pop-ups are a message box.
- **Accept menu** stays the foundation's approximation (retail opens the Quest Overview).
- **Chest and cupboard** are shared scenery without a quest multiloc; retail's Open -> open-chest (2404) / open-cupboard (2401,
  Search/Close) swap would change the object for every player, so "Open" performs the transcript's search directly.
- **Charlie's Black Arm row** appears once the player has joined the Phoenix Gang (stage 6); the transcript gives no condition. The
  quest page says "If you talk with Charlie the Tramp and he doesn't give you the location of the hideout, you will need to talk to
  Straven again", but the Quick guide goes from the two crossbows straight to Charlie ("Ask him what's down the alley", option 3
  "Do you know where I can find the Black Arm Gang hideout?") with no Straven question, so a gate on asking Straven would refuse a
  player who follows the Quick guide. The port keeps the Quick guide's reading. "What's in it for me?" gives the Black Arm offer under
  the same condition.
- **Charlie's Standard dialogue**: Transcript:Charlie the Tramp marks one row "(Only before Shield of Arrav)" and two "(Only after
  Shield of Arrav)". The port shows the "before" menu at stages 0-3 (before Baraek, whose directions the quest menu's Phoenix row
  refers to), the quest menu at 4-6 and the "after" menu at 7; which menu stages 1-3 show is not stated by the wiki.
- **Jonny the beard's combat**: the world's data row for 645 has attack level 0 and is refused by the combat catalogue; the module
  registers the wiki Infobox Monster row (level 1, 100 LP, max 4, attack/defence 1) through the ordinary catalogue resolver for the
  standing Jonny only when nothing else supports him. The round-0 report said a level-1 unarmed player lands "about one hit in 30"
  and the acceptance boosted Attack/Strength to 20; that was wrong. Measured now with no boost (`out/shield-of-arrav-fix1-run1.log`):
  the level-1 player landed 10 of 173, 10 of 102 and 10 of 115 swings (1 in 10 to 1 in 17), each for 1 of Jonny's 10 engine hit
  points, and every kill finished inside the kit's first 900-tick round. Jonny landed 28, 16 and 20 damage in those fights (the kit
  heals the player every tick; unhealed, a level-1 player with 100 would still survive).
- **Historian Minas** (members: 5 kudos + a 1,000 XP antique lamp) is not implemented. The Varrock Museum kudos system does not exist
  here. The lamp cannot be handed out faithfully either: the cache holds three identical "Antique lamp" items 11185, 11186 and 11187
  (probe `tools/quests100/ArravMinasProbe.java`: Rub/Destroy, param 58 = 10,000 = 1,000 XP, 124 = 20, 59 = 1), while the wiki's
  infobox lists 11186-11188 (11188 is 100,000 / level 50 in the cache). Nothing in the cache says which of them is Shield of Arrav's,
  and `Native950QuestLamps.isRewardLamp` refuses all three (no fixed skill in 4242 and no choice flag; they carry 59 = 1 instead), so
  even a listed id would not be routed. Minas's museum conversation is also shared by about 20 quests. See Friction 14-15.
- Jonny's "Talk to" is claimed at every stage for the transcript's "Jonny the beard is not
  interested in talking." (the TSV transcript under his name is the New Varrock one).

## Shared edits

None. Every change is a new file owned by this quest.

## Verification fixes (round 1)

The verifier's 13 findings (several were reported twice by the two verifiers; they are grouped). Every fix was re-run through the
acceptance, and each new check was proved to catch its bug by a source mutation (compiled into a throwaway `out/soa-mut`, run, then
reverted with `git checkout`; logs `temp/quests100/out/shield-of-arrav-fix1-M<n>.log`).

| Finding | Outcome |
|---|---|
| (major, x2) The ordinary King Roald completion (shield in, 1,200 coins out in one exchange) was never tested; only the veto/owed path ran | **Fixed in the acceptance.** Step 12 now hands in the shield with the backpack full but for its slot and asserts {7, done\|DELIVERED}, +1,200 coins, no "not enough room" line, nothing owed and `expectCompleted(qp, "1 Quest Point<br>1,200 coins")`; the veto/owed/claim run is kept as step 12b after staging the row back to {6, done}. Mutation M2 (`delivered = false && ...`, the verifier's own) now fails: "quest flags 1073741854, got 30". |
| (major) Charlie's Quick-guide option "That sounds fair. (Pay 10 gold.)" was only driven without coins | **Fixed in the acceptance.** Step 8 now drives the Quick guide's options with 10 coins in the backpack: the location line, {6, CHARLIE}, 0 coins, the pouch untouched, relog, "Short memory, eh?". The 5+5 path is kept as step 8b (staged back to {6, 0}). Mutation M1 (`paid = false && q.pay(...)`, the verifier's own) now fails on the missing location line. |
| (minor) Baraek's "You're really bad at giving directions." ended the conversation instead of `{{Tact|continue|postbribe-baraek}}` | **Fixed.** The complaint now continues to the post-bribe menu ("Remind me where I can find the Phoenix Gang." -> the directions again; "Can you sell me some furs?" -> Baraek's ordinary conversation; "Farewell."). The acceptance walks complaint -> menu -> Remind -> directions -> complaint -> Farewell and the furs hand-over. Mutation M4 (the menu removed) fails: "menu [Remind me ..., Can you sell me some furs?, Farewell.], got [You're really bad at giving directions., Thanks!]". |
| (minor, x2) Charlie outside stages 4-6 fell back to the transcript TSV (wiki annotations in the labels, no post-quest Black Arm row) | **Fixed.** Charlie is claimed at every valid stage: stages 0-3 play the Standard dialogue with "Sorry, I haven't got any money." ("Thanks anyway."), stage 7 the Standard dialogue with the Black Arm row ("Short memory, eh?" + "...and don't tell her I sent you...") and the Phoenix row; stages 4-6 keep the quest menu. The acceptance checks both menus exactly (section C and post-quest I). Mutation M5 (the old 4-6 claim) fails on "(Only before Shield of Arrav) Sorry, ...". The TSV rows themselves (`npc-transcripts-950.tsv:3759-3760`) are shared data and stay listed in Friction 10. Also fixed while there: after the second five coins the transcript returns to Charlie's first menu (`{{Tact|initial}}`), which the script now does. |
| (minor, x2) The PASS line said "two private crossbows" and the report's pasted line was edited | **Fixed.** The summary string now says "the two world-spawn crossbows"; the PASS line above is pasted verbatim from the run log. |
| (minor) The Jonny kill was boosted to Attack/Strength 20 on a wrong "1 in 30" claim | **Fixed.** No boost: `killAtLevel1` asserts an unarmed character at its XP levels (level 1 for the first kill) and repeats the kit's 900-tick loop at most 4 times; every kill needed 1 round. The "1 in 30" statement is corrected in Limitations with the measured counts. |
| (minor) The members-only Historian Minas reward (5 kudos, antique lamp) is missing | **Kept documented, not implemented.** New evidence (probe `tools/quests100/ArravMinasProbe.java`): the three candidate lamps 11185-11187 are identical in the cache and not routable by `Native950QuestLamps` (no 4242, no choice flag; param 59 = 1), and the wiki's ids disagree with the cache, so no specific lamp can be pinned; the kudos system does not exist. See Limitations and Friction 14-15. |
| (minor) The coin check needed the whole price in one place (backpack stack or pouch) | **Fixed.** `canPay` counts the backpack's ordinary coins plus the pouch; `pay` takes the backpack's coins first and the rest from the pouch in one `Native950QuestExchange` step, with the pouch-unchanged guard at the commit. Step 8c: 4 in the backpack + 6 in the pouch is refused under `vetoDeletes` (backpack 4, pouch 6, stage kept) and then paid (both emptied, CHARLIE). Mutation M3 (the old either/or `canPay`) fails on the missing location line. |
| (minor) Claim conditions and refusals without a test: (a) Black-Arm-current member at the stash ladder/Weaponsmaster, (b) Katrine at {6,0}, (c) no second report while one is owned, (d) the walk from the Phoenix door to the chest | **Fixed in the acceptance.** (a) after Katrine's initiation the stash ladder refuses (still plane 0) and the Weaponsmaster plays the refusal, not "Hello, fellow Phoenix!" - mutation M7 (ladder claimed only before stage 6) fails; (b) at {6, 0} `handlesNpc` is false and Katrine plays her ordinary "What is this place?" lines with no Black Arm row; (c) a second Jonny killed while the report is owned drops none - mutation M6 (the owns check removed) fails: "no second intel report while I own one"; (d) the chest is reached by a real walk: route check that it is not directly reachable, the three doors 24381 clicked from where the player stands (each ticked until it swung open), then the chest clicked from beyond the last door; the router walks the player beside it and the conversation opens. |
| (minor) Charlie's Black Arm row needs only stage 6; the wiki says to ask Straven first | **Kept, with evidence.** The Quick guide goes from the crossbows straight to Charlie (option 3, then "That sounds fair. (Pay 10 gold.)") with no Straven question, so requiring one would refuse a Quick-guide player; the quest page's sentence reads as a fallback. Documented in Limitations. |

## Verification fixes (round 2)

One finding. The module is unchanged (the gate at `Native950QShieldOfArrav.java:251`, `phoenixCurrent(p)`, was right); the gap was in
the acceptance, which is extended. Each mutation below was compiled into a throwaway `out/soa-mut<X>` (`Q_OUT=soa-mut<X> q_compile`,
then `Q_OUT=... q_run`), the module reverted with `git checkout` after the builds, and the throwaway out dirs deleted afterwards.

| Finding | Outcome |
|---|---|
| (minor) The Phoenix door's allegiance gate has no negative control: with the member argument changed to `valid(p) && stage(p) >= PHOENIX` (a Black Arm member passes) the acceptance still passed | **Reproduced, then fixed in the acceptance.** Reproduced: that same mutation (A) with the round-1 acceptance printed the full PASS line (`out/shield-of-arrav-fix2-reproA.log`, as in the verifier's `shield-of-arrav-vr-mutA.log`). Added three checks: (1) section 9, right after the Black-Arm-current Weaponsmaster refusal: down the hideout ladder (encrypted Climb-down), `door(k, phoenixDoor, PHOENIX_OUT, 3247,9781)`, expect "This door is securely locked.", no "The door automatically opens for you.", still on `PHOENIX_OUT`; the warning box continued; back up the ladder. (2) Post-quest, after Straven's "Yes" (Phoenix current, stage 7): the Phoenix door opens and the player walks back out through it. (3) Post-quest, after Katrine's "Yes" (Black Arm current again): down the ladder, the Phoenix door refuses again, back up. Mutation A now fails at check 1: "chat line 'This door is securely locked.' since the step, got [The door automatically opens for you.]" (`Native950QShieldOfArravAcceptance.java:298`, `out/shield-of-arrav-fix2-mutA.log`). Two more mutations prove the post-quest checks: C `phoenixCurrent(p) \|\| (valid(p) && stage(p) == COMPLETE)` (a completed Black Arm member passes) fails at `:381` with the same message (`fix2-mutC.log`); D `phoenixCurrent(p) && stage(p) < COMPLETE` (a completed Phoenix member is refused) fails at `:368`: "chat line 'The door automatically opens for you.' ... got [<col=eb2f2f>This door is securely locked.</col>]" (`fix2-mutD.log`). The unmutated tree passes twice (`fix2-run1.log`, `fix2-run2.log`, the same PASS line: 1693 checks, 460 encrypted inputs, up from 1628/446). The summary string now says "the locked Phoenix door (stranger, and Black Arm member during and after the quest)" and "(both gang doors follow it)". |

Round 2 commands and results: `q_compile shield-of-arrav` OK; `q_run ... Native950QShieldOfArravAcceptance` PASS x2 (above); `q_test
shield-of-arrav Native950QShieldOfArravTest` OK (4 tests, `fix2-junit.log`); `q_compile_full shield-of-arrav` OK (`fix2-full.log`; the
`-full` dir deleted afterwards); `q_check_eol shield-of-arrav` 0 rewritten files. The gate was not re-run: only the acceptance changed, and
it is the gate's only Shield of Arrav class (the round-1 gate result for the other nine classes stands).

## Friction (for the coordinator, before the next 90 quests)

1. **Kit cannot continue item boxes** - `Native950QuestAcceptanceKit.java:641` (`dialogue()` treats only 1184/1191/1186 as
   continue faces and breaks at 1189) and `:654` (`cont()` records component 15 for anything but 1186, so a 1189 Continue - which
   the fixture sends as 1189:20 - fails the decode check). Every quest using `Native950QuestScript.item(...)` (the guides recommend
   it) cannot use `talk()`/`dialogue()`/`cont()` past an item box. Workaround here: `through()` in the acceptance calls `k.f.cont()`.
2. **Kit transcript skips item boxes and keeps message-box markup** - `Native950QuestAcceptanceKit.java:1112` records only
   1184/1191/1186 (no 1189:3 text), and message boxes arrive as `box: <p=1>text`, so `expectTranscript("box: X")` (QUEST-TESTING
   gotcha 4's own convention) never matches. Strip `<p=N>` and record `item: <1189:3>` in `pump()`.
3. **Kit `object()` teleports to the first free in-reach tile** - `Native950QuestTestFixture.java:192` (`approach(WorldObject)`),
   which for a gated wall door is usually the inner side, so a "locked door" check through `k.object(door, "Open")` proves nothing,
   and a walk to an object behind other doors is never proved. Needed: a "click from where I stand" variant that ticks until the
   router has walked the player there (here `door()` and `walkClick()` in the acceptance do it by hand).
4. **Wall-clock locks after ladders/stairs/quest doors** - `Native950Interactions.java:455-458` refuses the next world click
   ("You cannot move to that interaction right now") while `Player.lock` (wall clock, `useStairs`) runs; the kit's settle ticks do
   not wait for it. A `k.waitUnlocked()` would help; QUEST-TESTING gotcha 1 mentions only the completion screen.
5. **Jonny the beard cannot be fought in the live world** - `data/npcs/npcstats.json:4358` (npcId 645) has attackLevel 0, so
   `Native950NpcCombatCatalog` (`:137-140`) refuses him ("invalid authored combat stats"). Proper fix: one row for 645 in
   `resources/native950/npccombat-rows-950.tsv` (+ its pin); the module's `jonnyProfile()`/`populateRegion` then becomes a no-op.
   Other quest kill targets in the 100 may hit the same data hole - worth a sweep of `combat unavailable` log lines per target.
6. **No quest-drop hook**: dossier said one was needed; `onNpcDeath` + `Native950QuestGroundItems.spawnPrivate` worked, but the
   killer-private drop tile rule (`getCoordFaceX(size)`) is copied from `Native950Loot`; a `Native950QuestKills.dropPrivate(killer, npc, id)` would stop drift.
7. **No coin-payment helper** (backpack + money pouch): Gertrude (`Native950GertrudesCat.java:371`) and this quest each hand-roll it,
   and the first version here (like Gertrude's) required the whole price in one place - a verifier finding. This quest's
   `Native950QShieldOfArrav.pay` (backpack first, then the pouch, one exchange, pouch-unchanged guard) is a candidate for
   `Native950QuestExchange.pay(p, amount, state, guard, commit)`; Gertrude's `coins()`/pay still has the one-place rule.
8. **`Native950QuestRewards.complete` cannot consume a hand-in** (`Native950QuestRewards.java:57`): a quest that completes on
   handing an item over (the restored shield) must re-implement complete(). Suggest a `consumed` overload.
9. **Reward text**: `Native950QuestBase.rewards` (`:166`) reads only params 7818-7823; this definition's reward is in 6852/6864
   (item id x amount) with empty text params, so the screen shows no reward line unless the module overrides it. Other coin/item
   reward quests will show the same gap - a fallback on 6852-6858 x 6864/7705 would fix it in one place.
10. **Transcript TSV data** (`resources/native950/npc-transcripts-950.tsv`): wiki annotations leak into option labels for Charlie
    (`:3759-3760`, "(Only before Shield of Arrav) ..."; this module now owns Charlie at every valid stage, so the rows only show for a
    malformed saved row, but other quests' NPCs may carry the same `''(Only ...)''` labels - worth a sweep for `(Only ` in the TSV);
    the "Jonny the beard" key plays the New Varrock (Dimension of Disaster) Ping/Pong lines (`:10556-10559`) for the Varrock Jonny;
    the Weaponsmaster rows name the speaker "Weaponmaster" (`:20636`).
11. **Item spawns are not in the survey**: `data/items/worldSpawns.json` already places quest items (both phoenix crossbows at
    the wiki tiles); the dossier/spawn index covers NPCs only, so I first duplicated them privately. An `item_where.py` would help.
12. **Shared scratchpad**: all agents of this wave share one scratchpad directory, and a fixed log name (`run1.log`) was
    overwritten by another agent mid-read. AGENT-BRIEF should tell agents to log under `out/<name>-*.log`.
13. **`gate.sh` needs absolute paths** - `gate.sh:19` turns `--classes`/`--tree` into Windows paths as given and `gate.sh:49` then
    runs java after `cd "$TREE"`, so a relative `--classes out/<name>-full` (the form AGENT-BRIEF's tooling block suggests, and the
    one this report's round 0 wrote down) makes every class fail with "Could not find or load main class" (10 of 10 FAIL in the first
    round-1 gate run). Resolve both with `realpath` in the script, or say "absolute" in AGENT-BRIEF.
14. **"Any skill" antique lamps are not routable** - `Native950QuestLamps.isRewardLamp` (`Native950QuestLamps.java:70`) needs a
    fixed skill (4242) or a choice flag (4018...); the Varrock Museum lamps 11185-11187 carry neither (param 59 = 1, 1,000 XP at
    level 20). Museum/quest rewards that hand these out (Shield of Arrav, Merlin's Crystal, Making History per the wiki) need
    `isRewardLamp` to accept 59 = 1 as "any skill at or above param 124".
15. **Historian Minas needs one owner** - his "I have some information that might be of use in your displays." conversation hands
    out kudos/lamps for about 20 quests (Demon Slayer, Rune Mysteries, Shield of Arrav, ...; `Historian Minas` quest list). If each
    quest module claims him with its own topic the chooser fills up with near-identical rows; a single Varrock Museum module (plus a
    kudos counter) should own it.
16. **Kit `kill()` has one 900-tick round and no retry** (`Native950QuestAcceptanceKit.java:812`): an honest level-1 kill of a weak
    target usually fits, but a slow one throws. `killAtLevel1()` in this acceptance loops on the kit's own "encrypted Attack killed"
    failure; a `kill(n, rounds)` and a hit/miss count in the kit would make "no boost" kills routine.
17. **Kit `step()` is private** (`Native950QuestAcceptanceKit.java:524`): acceptance-side clicks (the door/walk helpers above) cannot
    start a new "since the step" window, so `expectTranscript`/`expectMessage` after them look back to the previous kit click. A
    package-private `k.step()` (or the variant in item 3) would fix it.
18. **No checklist line for "both outcomes of every gate"** (round 2) - `notes/QUEST-TESTING-950.md:200-205` asks for one
    `expectFails` negative control and for refusals, but not that every condition the module tests (stage, flag, allegiance, item
    owned) is driven to both outcomes. This quest tested the Black Arm door's allegiance refusal but not the Phoenix door's, and a
    verifier's one-line mutation passed. Suggested checklist line: "for each gate in your module, one input that passes and one that is
    refused for each state that differs (here: stranger, Phoenix, Black Arm; during and after the quest)"; and the self-check that
    found it: flip the condition in the source, `Q_OUT=<name>-mut q_compile` + `q_run`, expect a FAIL, `git checkout` the source.
19. **`q_compile` prints the wrong out dir under `Q_OUT`** - `tools.sh:94` echoes `into out/$name` even when `Q_OUT` redirects the
    build (the classes do land in `out/$Q_OUT`, checked). Harmless but confusing during mutation runs; print `$(q_out "$name")`.
    (`q_compile_full`'s message at `tools.sh:107` has the same pattern.)

## Test commands and results

```
source <project>/temp/quests100/tools.sh
q_compile shield-of-arrav                                      # [q] compiled 3 changed file(s)
q_run shield-of-arrav com.rs.game.player.client.Native950QShieldOfArravAcceptance   # PASS (above), 3 consecutive runs PASS (out/shield-of-arrav-fix1-run{1,2,3}.log)
q_test shield-of-arrav Native950QShieldOfArravTest             # OK (4 tests)
mutations M1-M7 (Q_OUT=soa-mut q_compile / q_run, reverted after each)   # all 7 FAIL the acceptance (out/shield-of-arrav-fix1-M{1..7}.log)
q_compile_full shield-of-arrav                                 # [q] full compile OK
H=<project>/temp/quests100
bash $H/gate.sh accept --tree $H/wt/shield-of-arrav --classes $H/out/shield-of-arrav-full --label shield-of-arrav-fix1 --parallel 3 <10 classes>   # 10 passed, 0 failed
bash $H/gate.sh junit  --tree $H/wt/shield-of-arrav --classes $H/out/shield-of-arrav-full --label shield-of-arrav-fix1                          # OK (2707 tests), 279 suites
q_check_eol shield-of-arrav                                    # --- 0 rewritten file(s) found
# round 2 (acceptance extended; module unchanged)
q_compile shield-of-arrav; q_run ... Native950QShieldOfArravAcceptance      # PASS x2 (out/shield-of-arrav-fix2-run{1,2}.log, 1693 checks)
mutations A, C, D (Q_OUT=soa-mut<X> q_compile / q_run; module reverted)   # A PASSed the round-1 acceptance (fix2-reproA.log); A, C, D all FAIL now (fix2-mut{A,C,D}.log)
q_test shield-of-arrav Native950QShieldOfArravTest             # OK (4 tests)
q_compile_full shield-of-arrav                                 # [q] full compile OK (out dir deleted afterwards)
q_check_eol shield-of-arrav                                    # --- 0 rewritten file(s) found
```

## Time spent

Round 0: about 3 hours (survey of map objects/NPCs/combat data ~45 min, module + scripts ~1 h, acceptance and fixes ~1 h, gates +
report ~20 min). Verification fixes round 1: about 1 hour 15 minutes (reading the findings and wiki ~20 min, fixes + acceptance ~30
min, mutations and gates ~15 min, report ~10 min). Verification fixes round 2: about 30 minutes (reproduction, three acceptance
checks, three mutations and two clean runs ~20 min, report ~10 min).
