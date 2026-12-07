# Death Plateau (quests100, pilot wave)

| | |
|---|---|
| Quest | Death Plateau (catalogue key 29, definition 140, varbit 10848: started 5, completed 65; Novice, free-to-play, 1 QP) |
| Module | `game/com/rs/game/player/client/Native950QDeathPlateau.java` (+ `Native950QDeathPlateauTalk` dialogue, `Native950QDeathPlateauEncounter` overlook instance and The Map, `Native950QDeathPlateauLamps` reward lamps) |
| Pins | `resources/native950/quest-29-950.properties` (63 pins) |
| Acceptance | `Native950QDeathPlateauAcceptance` (kit); JUnit `tests/modern947/Native950QDeathPlateauTest` |
| Branch / commit | `q/death-plateau` (see `git log master..q/death-plateau`; last commit carries this report) |
| Sources | RS3 wiki `Death Plateau`, `Death Plateau/Quick guide`, `Transcript:Death Plateau`, `Transcript:Commander Denulth`, `Transcript:Dunstan`, `Transcript:Ambush Commander`, `Supply and Demand`, `Reward lamp`, `Supplies`, `The Map`, `Sabbot`, `Sabbot's cave`, `Tunnel (Death Plateau)`, `Map:Tunnel (Death Plateau)`, `Tremble`, `Climbing boots`, `Rabbit sandwich`, `Freda`, `Transcript:Freda`, `Archer (Burthorpe)`, `Transcript:Archer (Burthorpe)`; Bucket `coordinates` pins; read 23 Sep 2026 (round-1 and round-2 fixes the same day) |
| Shared edits | none (only new files) |

## Step table (Quick guide order)

| # | Quick-guide step | Implementation | Acceptance check |
|---|---|---|---|
| 1 | Talk to Commander Denulth, "Do you have any quests for me?", Accept | Denulth's whole conversation (he has no ordinary transcript), the offer lines, `Native950QuestScript.accept` (Not Right Now path and "What is this place?"), stage 5 | Freda's and Dunstan's ordinary (TSV) conversations at 0, neither claimed; Not Right Now keeps 0; the cache requirement gate refuses (skill pushed into the catalogue row); a walked-away answer is refused; Accept -> 5 on the wire; the replayed Accept is refused; relog |
| 2 | Enter Sabbot's cave, talk to Sabbot, "I've been sent to look for a route..." | Cave entrance 34395 (2857,3578) Enter -> 2269,4752 in the cave; exit 67568 back to 2859,3576; Sabbot's route talk (all the "Fine!" lines), stage 10 at its end | cave entrance and exit through real clicks; pre-quest Sabbot plays his ordinary transcript; a walked-away answer mid-talk changes nothing, and so does one sent after the player was moved out of reach with the talk still open; stage 10; relog |
| 3 | Follow the path west to Freda | Freda's survey request, the climbing boots (18788) in one exchange, stage 15; full backpack: her "no space" lines, stage kept | full backpack first (stage 10, no boots), then boots + item box; relog |
| 4 | Home Teleport; Dunstan adds spikes | Dunstan's menu (with his ordinary anvil/repair/nothing lines): all held climbing boots -> spiked boots 3107 (the wiki's "you will lose both pairs"), stage 30; boots lost: Freda gives another pair only when none is owned; spiked boots lost: Dunstan's spare pair; at 30 Dunstan always answers: greeting, the spare pair only without spiked boots, then his stage-30 menu ("Can you put some spikes on my climbing boots?" -> the iron-bar refusal, anvil, nothing) | Wear refusals for both boots; boots on Sabbot message; lost boots replaced once; Dunstan -> 30 + item box; lost spiked boots replaced, then the stage-30 menu, both spike answers, the iron-bar variant, anvil; relog |
| 5 | Bring the spiked boots to Freda | every pair of spiked boots carried (Transcript "With the spiked boots": "removes=all spiked boots") -> survey 23084 in one exchange, stage 35 (also by using the boots on her) | a controller veto keeps boots and stage; the hand-over with two pairs held takes both + item box; Dunstan's ordinary conversation at 35; relog |
| 6 | Read the survey | "Read" -> the player's line, stage 40; varbit 10849 = 1 (rock wall "Mine"); Sabbot's own reading of it is the transcript's alternative | stale wall form 67564 refused while 67563 is drawn; negative control; Read -> 40 and form 67564; lost survey replaced by Freda; Sabbot's reading path (from stage 35) also gives 40; relog |
| 7 | Mine the wall west of Sabbot | Mine on the multiloc 67562 (form 67564): the player's best pickaxe (tool belt/backpack/worn, `Native950Mining.bestPickaxe`) and its verified swing sequence, three swings, stage 45, varbit 10849 = 2 (the cache's collapsing "Gap" form) then 3 ("Cavern"), Sabbot's complaint | Denulth's tool-belt pickaxe line; Mine -> 45, form 67565 then 67566; relog republishes 3 |
| 8 | Proceed through the cavern's obstacles and climb the cliffside | Cavern Enter: first time Sabbot's four rabbit sandwiches (exchange) and lines, then 3405,4283,2 in the tunnel; the sandwiches are edible (425 LP); tunnel obstacles from the 950 map (table below), 48 Agility XP for the route, each of its six paying crossings once, in the route's direction | sandwiches once; cavern exit back and a second entry without a hand-out; a sandwich eaten (+42 engine HP, one per food delay); seven obstacles in wiki order, each walked to (opcode 88), clicked, landed, plus the reverse cliff at the start, the first gap back and forth and the last cliff down and up again (all paying nothing); no walk route joins the two sides of any; 48 base XP in total through `Skills.addXp` (reference player); relog |
| 9 | Exit through the cliffside hole; The Map approaches, "Prepare to die, troll!" | Cliffside hole 67569 at 45-55: the overlook instance (map chunks 354-357 x 448-453, NPC-free), stage 45 -> 50 when the cutscene starts (an overlook that cannot be built leaves 45: "Nothing stirs. Try again in a moment."), Tremble unlocked, scene mode + camera over the plateau, the player's lines, The Map's "'ullo.", his menu; "Prepare to die, troll!" or "Err, I've got to be going now." -> 55, 15100 replaced by 15101 (ForceTalk "I eat you up!"), which attacks the player from the instance tick once the player stands inside with no teleport pending (also after re-entry at 55) | first with every free map square held: "Nothing stirs", no instance, the stage and quest varbit 10848 still 45, no cutscene lines or Tremble; then instance entered; varbit 50 on the wire; one CAM_MOVETO + CAM_LOOKAT, CAM_RESET at the menu; scene active then ended; The Map's lore branches; logout inside at 50 and 55 (session order: quest hooks, instance) saves the real ledge; the real rocks' line at 50; top entrance back into the tunnel; a new overlook with the right Map form; an answer sent after being moved out of his reach (menu still open) angers nobody; replayed answer refused; after anger and after re-entry a hit from 15101 lands (world ticks without HP refill) and no combat refusal reaches the chat; an applyHit death inside -> the hub, square released, stage 55 kept, the hole works again; relogs |
| 10 | Kill The Map | 15101 with `bossProfile` (cache params 641/14/29/2865/26/2848, wiki 2,050 LP, attack/defence 7, melee); credited once as the owner's instance NPC -> 60; 3 ticks later the player is returned to the real ledge (2854,3617) and says "I think that takes care of him..." | `kit.kill` through the native combat owner; stage 60; the return and the line; the square released; the stage-60 rocks message; the top entrance works; relog |
| 11 | Home Teleport, talk to Denulth (cutscene) | Denulth's report lines, the ambush narrated (fade -> box line), his three closing lines, `Native950QuestRewards.complete` with 3 reward lamps 23085 (give-or-pend) | completion screen (title, "1 Quest Point<br>3 reward lamps (100 XP each)<br>Talk to Denulth for a repeatable delivery task"), Quest Complete 3, achievement line, varp 1297, lamps; relog |

Post-quest (param 7823 "Talk to Denulth for a repeatable delivery task", the Supply and Demand achievement's content): Denulth's
post-quest menu, lost quest lamps replaced (rubbed ones never), the five supply runs (crate 23091+n from Denulth at combat level
10/12/14/16/18, delivered to the Ambush Commander for three 180 XP lamps 23086+n, varbit 10857 = runs, the outpost multilocs
67580-67586 follow it), lost run lamps replaced by the Ambush Commander; Freda's post-quest conversation with "Can I buy some
Climbing boots?" (12 coins, only while none are owned); climbing boots wearable; the two ambush archers' lines. Covered: lamp rub
(100 XP Attack), a lost lamp replaced exactly once, run 1 delivered (varbit 10857 = 1), a run lamp rubbed (180 XP Magic), post-quest
Denulth/Sabbot/Freda/archer lines, Freda's boots (short of coins, no room, bought with the item box, refused while owned), the boots
worn.

### Tunnel obstacles (950 map, planes 2 -> 1 -> 2; stand tiles from a walkable-component probe of the map)

| Obstacle (id, tile) | Option | From -> to | XP (base, once, route direction only; flag bit) |
|---|---|---|---|
| Cliffside 67674 (3406,4281,2) | Jump-down | 3406,4282,2 -> 3406,4279,1 | 0 |
| Gap 67676 (3421,4280,1) | Squeeze-through | 3420,4280 <-> 3422,4280 | 8 (bit 17) |
| Crevice 67678 (3434,4276,1) | Jump | 3434,4278 <-> 3434,4274 | 8 (bit 18) |
| Rope swing 67752 (3432,4261,1) | Swing-on | 3435,4261 <-> 3429,4261 | 8 (bit 19) |
| Stepping stones 67679 (3421,4260,1) / (3417,4260,1) | Jump | 3423,4260 -> 3415,4260 / back | 8 (bit 20) / 0 |
| Gap 67676 (3417,4253,1) | Squeeze-through | 3417,4254 <-> 3417,4252 | 8 (bit 21) |
| Cliffside 67570 (3422,4237,1) | Climb | 3421,4238,1 -> 3425,4238,2 | 8 (bit 22) |
| reverse cliffs 67570 (3405,4280,1), 67674 (3423,4239,2); ledge pair 67570 (3438,4268,1) / 67674 (3439,4270,2) | Climb / Jump-down | as the map joins them | 0 |

## Stage mapping (varbit 10848)

| Value | Meaning | Morph evidence |
|---|---|---|
| 0 | not started | multi-NPC 15095 draws Sabbot 15096 |
| 5 | started: talk to Sabbot | 15095 -> 15096 |
| 10 | Sabbot helped: see Freda | 15095 -> 15096 |
| 15 | Freda's climbing boots | 15095 -> 15096 |
| 30 | boots spiked | 15095 -> 15096 |
| 35 | survey received | 15095 -> 15096 |
| 40 | survey understood (wall minable) | 15095 -> 15096; varbit 10849 = 1 |
| 45 | wall mined, tunnel open | 15095 -> 15096; varbit 10849 = 3 |
| 50 | met The Map (written when the cliffside-hole cutscene starts) | 15095 -> 15096 |
| 55 | The Map angry | 15095 -> 15096 |
| 60 | The Map killed | 15095 -> 15096 |
| 65 | complete | 15095 hidden; 15097 -> Sabbot 15098 (tunnel), 15104 -> Ambush Commander 15106, 15102/15103 -> Archer 15105; locs 67574/67576/67578 -> 67575/67577/67579 |

15095 draws Sabbot only at 0,5,10,15,30,...,60 (hidden at 1-4, 6-9, 11-14, 16-29, 31-34 ...). The eleven resting values are
exactly the eleven quest states; 20 and 25 hide Sabbot (and the three stage locs) and are never written (the transcript has no
Sabbot lines in the boots phases, consistent with RS3 using them for transitions, but a resting stage at 20/25 would make Sabbot
vanish while he is still needed). The tables are read from the cache and checked in `verifyMore`.

Sub-state: varbit 10849 (bits 7-9, rock wall: 0 "Rock wall", 1 "Rock Wall" Mine, 2 "Gap" collapsing with its own loc animation
16022, 3 "Cavern" Enter) is derived from the stage (2 only for the collapse, closed after Sabbot's lines or on the next quiet tick,
3 again on login); varbit 10857 (bits 29-31) = supply runs 0-5. Flags (bits 0-22): bit 0 sandwiches handed over (stages 45-65),
bits 1-2 quest lamps rubbed, bits 3-5 runs, bits 7-16 lamps rubbed per run (2 bits each), all only at 65; bits 17-22 the tunnel
route's six paying crossings (stages 45-65). Bit 30 is the framework's DELIVERED.

## Ids (all verified by name in `dumps/*.txt` and in `verifyMore`, bytes pinned)

NPCs: 1060 Commander Denulth, 1082 Dunstan, 15095/15097/15102/15103/15104 multi-NPCs (tables checked), 15096 Sabbot, 15098 Sabbot,
15099 Freda, 15100 The Map (Talk to), 15101 The Map (Attack), 15105 Archer, 15106 Ambush Commander.
Items: 18788 Climbing boots (Wear), 3107 Spiked boots (Wear), 23084 Survey (Read), 23065 Rabbit sandwich (Eat), 23085-23090 Reward
lamp (Rub), 23091-23095 Supplies (Destroy), 2351 Iron bar, 995 Coins. Sequences 18001/18002 (the ordinary eat animations; the same
bytes `Native950Food` hashes).
Objects: 34395 Cave entrance, 67568 Sabbot's cave (Exit), 67562 multiloc on varbit 10849 = [67563 Rock wall, 67564 Rock Wall (Mine),
67565 Gap, 67566 Cavern (Enter)], 67567 Cavern (Exit), 67569 Cliffside hole (Exit), 67570 Cliffside (Climb), 67674 Cliffside
(Jump-down), 67676 Gap, 67678 Crevice, 67679 Stepping stones, 67752 Rope swing, 67572 Cave entrance (Enter), 3748 Rocks (Climb),
stage locs 67574/67576/67578 and outpost locs 67580-67586 (multiloc tables pinned).
Varbits: 10848 (quest), 10849, 10857 (all on varp 2337; layouts checked). Sequences: only the player's own pickaxe sequence
(`Native950Mining.animation`, verified there). Music: "Tremble" (enum 1345, through `Native950QuestPresentation.unlockMusic`).

## NPC placement

| NPC | Decision |
|---|---|
| Commander Denulth 1060 (2918,3561), Dunstan 1082 (2926,3551), Freda 15099 (2820,3556) | standing (city populations), used |
| Sabbot 15098 (3403,4284,2, post-quest, in the tunnel) | standing (city world-scattered), used; drawn only at 65 (15097's table) |
| Sabbot 15096 in his cave | placed once at the wiki pin 2270,4759 (Bucket `coordinates`, NPC ID 15096), drawn per viewer by 15095's table |
| Sabbot 15096 at 2858,3577 and 2892,10086 (910 `spawns.json`) | not where RS3 has him (outside the cave entrance, wander 5; near Eadgar): never drawn by this module's `visible` hook; no second copy is authored near them. Coordinator: consider dropping these two spawn rows |
| Ambush Commander 15106 | placed once at the wiki pin 2853,3614 (pin names 15104, the multi-NPC); drawn only at 65 |
| Archers 15105 (x2 at the ambush point) | placed once each at 2852,3613 and 2854,3614, drawn only at 65 per viewer (the multi-NPCs 15102/15103). The wiki has no pin ("Archer (Burthorpe)" trivia: "the two archers by the Ambush Commander"); the tiles are the 910 `spawns.json` rows for 15102/15103, from the triple (commander 2853,3615) whose archer tiles do not collide with the commander's wiki pin 2853,3614. Rows use dedupe radius 0 (the default 8 would merge the second archer into the first) |
| The Map 15100/15101 | private: the only NPC of the player's own overlook instance |

## Rewards

1 quest point (cache; varp 1297), 3 reward lamps 23085 (100 XP each in any skill, the lamp's own Rub), 4 rabbit sandwiches during
the quest (edible: 425 LP each), 48 Agility XP for the tunnel route (once), Tremble unlocked at the overlook, the repeatable supply
runs (15 lamps x 180 XP), climbing boots wearable and sold by Freda for 12 coins. Completion through
`Native950QuestRewards.complete` (owed with a full backpack, claimed from Denulth exactly once; the owed line on the screen).

## Limitations (honest)

- Tunnel obstacles: the 950 sequences for these one-off obstacles are unknown, so the player faces the far side and is moved there
  a tick later with no animation (no guessed id). No failure rolls or damage: the wiki says only "You may take some damage", with no
  rates; the three rock ladders 67571 in the pits (reachable only by failing) are not handled. The 48 XP total is split evenly over
  the route's six crossings (8 each, the Death Plateau cliffside shortcut's value) - the per-obstacle split is an inference, and so
  is paying each crossing only once, in the route's direction ("You also in total will receive 48 Agility experience"; retail
  repeat-XP rules are not documented). An XP-locked player earns nothing and keeps the crossing unpaid. The rope swing and stepping
  stones also work in reverse (retail direction rules unknown).
- The survey's own interface is not decoded: Read shows only the player's line; Sabbot's "Survey interface pops up" is omitted.
- Cutscenes: the cliffside-hole scene uses the verified camera packets (not yet seen rendered live) and scene mode; The Map does not
  walk up (he stands two tiles away). Denulth's ambush cutscene is narrated ("Everything goes black...", "The Imperial Guard
  ambushes the trolls.") because fades are not verified; his three closing lines play before the completion screen (the
  transcript has them after "Quest complete!", but the completion closes the conversation).
- The Map's attack rotation (uppercut x4, double slam, charge special when out of reach) is not expressible in a one-style profile:
  he fights with his cache max hit/speed/accuracy and the wiki life points; his 910 fallback drop table rolls inside the instance.
- Reward lamps 23085-23090 carry no XP/skill params in the cache: version 1 is taken as the quest's lamp (100 XP) and 2-6 as runs
  1-5 (180 XP), by the wiki's order; skills are a paged dialogue menu (as every quest lamp here), Invention only once unlocked.
- Supply runs: Denulth's refusal below the trip's combat level is a plain game message (the wiki gives the levels, not his line).
  Dunstan's post-quest spiking with an iron bar and his sled lines are not implemented (outside this quest). At stage 30 his
  "Yes, but I still want them." plays the quest transcript's iron-bar refusal; with an iron bar held it plays Transcript:Dunstan's
  "has an iron bar but not the climbing boots" line (Dunstan kept the climbing boots) - that condition is taken from his
  post-quest transcript.
- Denulth's "How goes your fight with the trolls?": after Troll Stronghold his attack-by-night lines; otherwise, when a Troll
  Stronghold module is registered and claims Denulth for this player, its own conversation runs (the transcript's "see Troll
  Stronghold"); otherwise the vantage-point lines. Denulth is claimed at every stage (he has no TSV transcript; this module holds
  his whole ordinary conversation), so no `topic()` is defined: when Troll Stronghold also claims him the shared chooser labels
  this entry with the cache name "Death Plateau". **Note for the Troll Stronghold author**: claim Denulth only for your own
  lines, and read `Native950QDeathPlateauTalk.fightNews` - it hands the fight question to your module while you claim him.
- Freda's post-quest store ("opens=Freda's Boots", also "See full range of stock." and the 75,000-coin rock climbing boots): this
  build has no store table for her, so every branch ends with the transcript owner's honest "Freda's shop is not available yet."
  The 12-coin purchase itself is the transcript's dialogue branch (`Native950TranscriptActions.buy`: backpack coins first, then
  the money pouch); "already owned" counts the backpack, bank and worn boots. The two-item picture of "You purchase the climbing
  boots." shows the boots only (the item box draws one item).
- Rabbit sandwiches are eaten by this module only because `resources/native950/cooking-heal-950.tsv` has no row for 23065 (see
  Friction); the claim steps aside by itself (`Native950Food.supports`) once the food table admits it.
- The two "pop-up" warnings of the transcript (the boots' Wear refusals, the stage-60 rocks) are not a verified 950 interface: the
  rocks' line is a red game message only, the Wear refusals a game message.
- Ambush archers: which archer says which of the two ambush-point conversations is not recorded; the store-room one stands on
  2852,3613.
- A death inside the overlook by a non-melee path (applyHit -> `Player.sendDeath`) recovers at the hub like any other such death,
  but Death's office is not offered for it: `Native950Death.respawned` runs while the player is still inside the instance and
  `Native950DeathsOffice.onRespawn` returns for a player in an instance (the escrow itself is committed as usual).
- Freda's "His is the one in the middle" is kept verbatim (the wiki notes it is outdated). "I'd sill like" corrected to "still".
- Stage 50 is written when the cliffside-hole cutscene starts (the first tick the player stands inside the overlook). A player
  who logs out in the single tick between the hole and that landing keeps stage 45 and is saved on the real ledge (the
  instance's return tile), where the top entrance still gives the transcript's "far too early" line at 45; they come back the
  long way (Sabbot's cave, the cavern, the tunnel) and the cutscene plays then. Nothing is lost, the route is just longer.

## Verification fixes (round 1)

Every finding was confirmed on the pre-fix code path (the verifier's evidence matches the code), fixed, and covered by new
acceptance checks. Mutation runs: for ten of the fixes the pre-fix behaviour was put back in a throwaway build
(`Q_OUT=dpmut-*`, the source restored with `git checkout` right after the compile) and the new acceptance run against it; nine
fail as they must, the tenth is explained in row 10.

| # | Finding (severity) | Outcome | Acceptance coverage / mutant |
|---|---|---|---|
| 1 | Climbing boots never wearable, even after the quest (major) | **Fixed.** `equipRefusal` refuses 18788 only while the row is malformed or below 65 ("cannot be equipped before completing it"). | After completion the boots are bought from Freda and worn through the real Wear option, no refusal in chat. Mutant (always refuse): FAIL "item 18788 (Climbing boots) is worn". |
| 2 | Freda's "Can I buy some Climbing boots?" gives nothing (minor) | **Fixed.** Freda is claimed at 65 with Transcript:Freda's post-quest conversation; "Buy standard boots for 12gp.": owned -> her store; no room -> "Sorry, you don't have anywhere to put these."; short -> red "You can not afford that." + her line; else 12 coins (backpack, then pouch) for the boots in one transaction (`Native950TranscriptActions.buy`) and the item box. "opens=Freda's Boots" ends in the honest "Freda's shop is not available yet." (no store table; Limitations). | Short of coins, full backpack, bought (item box, coins 0), refused while owned. Mutant (Freda unclaimed at 65): FAIL (the TSV conversation offers no purchase). |
| 3, 12 | Rocks by the top cave silent / generic climb menu before 60 (minor, x2) | **Fixed.** The rocks (real and the overlook copy) are claimed at stages 0-60: the player's "That looks dangerous..." line before 60, the red message at 60; 65 is left to the Troll Country owner. The transcript's warning pop-up is narrated by the red message only (not a verified interface). | Line at 0 (no "Which way would you like to climb?" menu, not climbed) and at 50 on the real ledge; message at 60. Mutant (claim only at 60): FAIL (the generic climb menu appeared). |
| 4, 11 | Tunnel Agility XP unbounded; off-route cliffs pay (minor, x2) | **Fixed.** Only the route's six crossings pay 8 base XP, each once and only in the route's direction (flag bits 17-22, stages 45-65); the reverse climb, the dead-end ledge, reverse crossings and repeats pay 0; an XP-locked player keeps the bit clear. | The reverse cliff at the start (0 XP), the first gap back and forth, the last cliff down and up again: 48 base XP in total (reference player). Mutant (pay every crossing): FAIL "Agility gained 168.0 XP, got 224.0". |
| 5 | Ambush archers not placed; "no tile anywhere" wrong (minor) | **Fixed.** Two Archer 15105 at the 910 rows' tiles 2852,3613 and 2854,3614 (the triple not colliding with the commander's wiki pin), dedupe radius 0, drawn per viewer at 65 only (15102/15103's table), with Transcript:Archer (Burthorpe)'s two ambush-point conversations. | Population 4 then 0; exactly two archers on their tiles; hidden at 0 and from a stage-0 stranger at 65, drawn for the player at 65; both archers' lines. |
| 6 | Dunstan's stage-30 dialogue stops early (minor) | **Fixed.** At 30 Dunstan is always answered: "Hi! What can I do for you?", the spare pair only without spiked boots, then the stage-30 menu ("Can you put some spikes on my climbing boots?" -> the Icelands lines -> "Yes, but I still want them." (iron-bar refusal; with an iron bar held, Transcript:Dunstan's "I don't have them on me.") / "Oh okay, I'll leave them thanks." -> "Anything else before I get on with my work?" -> the menu again; anvil; "Nothing, thanks."). | The spare pair then the menu; both spike answers and the loop back; the iron-bar variant; anvil; nothing. |
| 7 | Rabbit sandwiches cannot be eaten (major) | **Fixed (workaround in own files).** The module claims Eat on 23065 while `Native950Food.supports(23065)` is false: 425 LP (42 engine units), `Native950Food`'s readiness and refusal lines, the 1.8 s food delay, eat sequence 18001 (18002 in combat; pinned), its two chat lines, the exact clicked slot consumed through the native container transaction. The real gap is a missing row in `cooking-heal-950.tsv` (Friction 13); the claim steps aside by itself once the row exists. | HP 300 -> 342, 4 -> 3 sandwiches, both chat lines; a second bite inside the delay refused. Mutant (no claim): FAIL "backpack holds 3 x 23065, got 4". |
| 8 | The angry Map never attacks after re-entry at 55 (major) | **Fixed.** `provoke` moved out of `exitHole`/`anger` into the instance tick: it is tried once the owner stands inside, alive, unlocked, with no teleport pending, silently retried until the combat owner accepts it; no refusal text reaches the chat. | After anger and after re-entry at 55: world ticks in the combat phase order without the kit's HP refill, the player not attacking -> a hit whose source is 15101 lands; no "cannot attack you" anywhere in chat. Mutant (never provoke): FAIL "the angered Map attacks the player". |
| 9 | Non-melee death in the overlook strands the player (minor) | **Fixed.** `onPlayerDeath` no longer drops the encounter: it marks it (camera reset, pending return and provoke cleared) and never moves the player; the instance tick sends an owner whom the death left inside (alive, unlocked, no teleport pending: the applyHit path) to `Native950Death.hub`, like that path does outside an instance; the sweep then releases the square. The melee death path is unchanged (it respawns at the hub itself). Class comment corrected. | A safe applyHit death at 55 inside the overlook: recovers at the hub (3221,3219), square released, encounter gone, stage 55 kept, the hole builds the angry overlook again. Mutant (forget on death, the old code): FAIL "... recovers at the hub, at [86, 97, 0]" (stranded in the instance). |
| 10 | Walk-away test does not exercise the module's guards (minor) | **Fixed, with a finding.** A `displace` helper moves the player server-side without the walk input that closes conversations. For NPC conversations the answer is then refused by the ROUTER's own reach check (`Native950Interactions.dialogueNpcAvailable`, :660-667: "the conversation's NPC is gone or out of reach"), so the verifier's mutation (Talk guard -> true) survives by design: the router already guards every NPC-opened conversation, the module guard is a second layer. The module's own guard is the only one for conversations the router holds no NPC for (object/item-started): the acceptance now opens Sabbot's sandwich hand-over from the cavern, displaces the player, and continues. | Displaced answers on Sabbot's route talk and The Map's "Prepare to die, troll!" change nothing (router refusal); displaced Continue on the cavern hand-over changes nothing (module guard). Mutant (Talk guard -> true): PASS - explained above; mutant (cavern guard -> true): FAIL "backpack holds 0 x 23065, got 4". |
| 13 | Freda takes every spiked boot (minor) | **Reverted in round 2** (the finding went against the wiki: Transcript "With the spiked boots" says "removes=all spiked boots"). Freda now takes every pair carried again, see round 2 row 1. | See round 2. |
| 14 | Denulth claimed with no topic; post-quest menu duplicates Troll Stronghold (minor) | **Coordinated.** Denulth keeps being claimed (no TSV transcript: this module holds his whole ordinary conversation, pre-quest to post-quest), so `topic()` stays null and a Troll Stronghold claim gets the chooser's cache-name label "Death Plateau" (no invented label). "How goes your fight with the trolls?" now plays the night lines after Troll Stronghold, hands the conversation to a registered Troll Stronghold module that claims Denulth (the transcript's "see Troll Stronghold"), and otherwise the vantage-point lines. Note for the Troll Stronghold author in Limitations. | The vantage-point line post-quest (Troll Stronghold not registered in this branch). |

## Verification fixes (round 2)

Every finding was reproduced on the round-1 code before it was fixed. Each new acceptance check was run against a mutant of
the pre-fix code (`Q_OUT=dpr2-m*`, built from `git show HEAD~1:<file>` or a one-line `sed`, the source restored with
`git checkout` straight after the compile, out dirs removed afterwards). All four mutants fail.

| # | Finding (severity) | Outcome | Acceptance coverage / mutant |
|---|---|---|---|
| 1 | Round-1 fix #13 goes against the wiki: Freda should take ALL spiked boots (minor) | **Confirmed and fixed.** Transcript:Death Plateau "With the spiked boots" (wiki cache `Transcript_Death_Plateau.wikitext:398`) says `{{Tact|removes=all [[spiked boots]]}}`. Round 1 took one pair without checking the wiki. `fredaHandover` now counts the pairs carried (`held`) and swaps them all (`copies(SPIKED_BOOTS, n)`) for the survey in one exchange. The guard needs `held == n`, the same rule as Dunstan's "you will lose both pairs". | With two pairs carried, both go and the survey arrives (item box), stage 35. Mutant m1 (the round-1 one-pair code): FAIL "backpack holds 0 x 3107 (Spiked boots), got 1". |
| 2 | The acceptance missed claims on Freda or Dunstan outside the quest's stages (minor) | **Confirmed (acceptance gap; the module's claims were right) and covered.** New helpers `ordinaryFreda` and `ordinaryDunstan` talk through the real Talk-to input. At stage 0 Freda plays her TSV "Before Death Plateau" conversation ("Hello!" / "Well hello there!..." / the menu Who are you? / Aren't you afraid...? / That's all, thanks., with no quest option), and Dunstan plays his TSV conversation ("Hi! Did you want something?", then his repair line, with no spikes menu). Dunstan's ordinary conversation is also checked at 35 and 65. A sweep over every resting stage (0-65) checks `handlesNpc`: Freda exactly from 5, Dunstan exactly at 15 and 30. | Mutant m2 (Freda claimed from 0): FAIL "Talk to 15099 opens a conversation" (the stage-0 talk is empty). Mutant m3 (Dunstan claimed from 15 on): FAIL at stage 35, where the transcript shows the quest's "Can you put some fresh spikes..." menu. |
| 3 | The Map's cutscene and the Tremble unlock are lost if the overlook cannot be built at 45 (minor) | **Confirmed and fixed.** `exitHole` no longer writes stage 50. `cutscene()` writes 45 -> 50 as it starts (only from 45), so stage 50, the camera scene, the player's lines and `unlockMusic("Tremble")` always happen together. A failed build answers "Nothing stirs. Try again in a moment." and leaves 45, so the next exit plays the cutscene. | New helper `squaresExhausted` holds every map square the allocator could hand out. It uses the same test as `Native950Instances.allocate`: the region range, no cache map group, no `MapBuilder` region, not already held. The hole Exit then sends the real input, and the player gets "Nothing stirs", no instance or encounter, stays by the hole, the stage and quest varbit 10848 stay at 45, and there is no "Will you look at that" line and no "Tremble" chat. The helper frees exactly those squares, and the next Exit plays the full cutscene (camera frames, Tremble, stage 50). Mutant m4 (the round-1 encounter): FAIL "quest 29 at stage 45, got 50". |

## Friction (pilot notes for the coordinator)

1. **Kit: item boxes.** `Native950QuestAcceptanceKit.dialogue()` (Native950QuestAcceptanceKit.java:636-649) stops at the item box
   1189 and `cont()` (:653-656) decodes it as 1189:15 while the fixture answers 1189:20 (Native950QuestTestFixture.java:259-263),
   so any `Native950QuestScript.item(...)` page breaks `talk(...)`. The transcript (`pump()`, :1112) records only 1184/1191/1186,
   so an item box's text cannot be asserted. Worked around in the acceptance (`through`, `itemBox` helpers).
2. **Kit: object side.** `object()`/`objectAs()` always re-place the player with `f.approach` (Native950QuestTestFixture.java:192-205,
   first free adjacent tile scanning from the south-west), so a two-sided obstacle (gap, crevice) is clicked from whichever side the
   scan finds first - my crevice jump first went the wrong way. Worked around: walk (opcode 88) + the fixture's encrypted object click
   with the decoded action checked. A kit `objectFrom(o, label, standTile)` would help every agility-style quest.
3. **Kit: relog and instances.** `relog()` (:1073) runs neither `Native950QuestHooks.onLogout` nor `Native950Instances.onLogout`, and
   the fixture saves the live position (Native950QuestTestFixture.java:280) instead of `Native950Instances.savedPositionOf` like
   `Native950Interactions.saveSnapshot` - a relog inside an instance would save an instance tile. The fixture's `run()` (:69) never
   calls `Native950Instances.sweep` (the session does, Native950Session.java:307). The acceptance calls the session's logout order
   itself before relogging inside the overlook, and `sweep` once.
4. **Kit: XP.** `expectXp` compares raw XP, but training XP through `Skills.addXp` is multiplied by the account rate and the custom
   3.5x/7x curve (Skills.java:486), so wiki XP cannot be asserted directly; I used a second fixture player as the reference. An
   `expectTrainingXp(skill, base)` would remove the guesswork. (Quest lamps use `addNative950RewardXp`, unscaled.)
5. **Kit transcript: box pages** are recorded with the chatbox's `<p=1>` prefix ("box: <p=1>Everything goes black..."), so
   `expectTranscript("box: ...")` never matches (Native950QuestAcceptanceKit.java:1112).
6. **Instances and combat.** `Native950Instances.Instance.spawn(id, source, profile)` (Native950Instances.java:273-281) returns an NPC
   even when `Native950MeleeCombat.register` silently refused it for an unclear footprint (Native950MeleeCombat.java:96); the
   first sign was `kill()` failing. Size-2 bosses need a clear 2x2 at the source tile; returning null (or logging) would save time.
7. **Guides.** QUEST-AUTHORING section 7 covers reward lamps only with cache params; RS3 "Reward lamp" items (23085-23090, likely others)
   carry none, so each quest rebuilds a fixed-XP any-skill lamp; a shared helper (`Native950QuestLamps.rubFixed(p, slot, id, xp, skills)`)
   would help. `legalRow` needs the cache catalogue (Native950QuestBase.java:76 -> completed()), so a JUnit rules test can call only
   `legal`.
8. **Data.** Two `spawns.json` Sabbot 15096 rows (2858,3577 and 2892,10086) contradict the wiki; hidden by this module's `visible`.
   The startup line "Toolbelt default tools are unverified ... starting every belt on this cache empty"
   (content/com/rs/game/player/content/Toolbelt.java:95) is misleading on a native player: `Native950Toolbelt` seeds the pickaxe and
   `bestPickaxe` finds it.
9. **Tooling.** Editing with a Windows Python in text mode silently turns a file CRLF (it happened to my own new module file between two commits; `q_check_eol` caught it). A `q_edit`-style helper or a note to open files with `newline=""` would help. `gate.sh --classes` needs an absolute path (a relative one fails every class with "Could not find or load main
   class" because the gate `cd`s into the tree first).

Added in verification round 1:

10. **Guide vs death placement (misleading).** notes/QUEST-AUTHORING-950.md:118 says of `onPlayerDeath` "never move the player (the
    hub respawn follows)". For an applyHit death (`Player.sendDeath`) inside a `Native950Instances` square the hub respawn does NOT
    follow: `Native950Death.respawnTile` returns null for a player in an instance (Native950Death.java:122), so the player stands up
    where they fell, and `Native950DeathsOffice.onRespawn` returns for a player in an instance (Native950DeathsOffice.java:367), so
    the office is skipped too. The guide should say: an instance quest must place such a death itself (this module does it from its
    instance tick, after the death sequence, never inside the hook); the office gap needs a foundation decision.
11. **Kit: combat never lets the NPC be observed.** `kill()` refills the player's HP every tick
    (Native950QuestAcceptanceKit.java:820), so an acceptance built on it passes whether or not the boss ever attacks (the verifier's
    mutation proved it). A kit `fight(npc, ticks)` without the refill that reports hits taken would help every boss quest. Trap for
    whoever writes it: the combat owner writes NPC hit masks straight into `getNextHits()` in `afterMovement`
    (Native950MeleeCombat.java:691) and the fixture's `worldTick` resets masks at its end (Native950QuestTestFixture.java:86), so
    hits must be read inside the `afterPlayerMovement` runnable, after `combat.afterMovement()` (my first attempt read them before
    it and saw nothing). The acceptance's `mapAttacks` helper does this.
12. **Kit: stale-input obligation only tests the router.** `walkAway()` (Native950QuestAcceptanceKit.java:853) closes the
    conversation through the router's walk path, and `at()`/`f.move` do the same (`input.walking()`,
    Native950QuestTestFixture.java:160), so no kit call can move the player while a script stays open: a module with no reach guard
    at all passes F. A kit `displace(tile)` (server-side move, conversation kept) would make F test the module; the acceptance's
    `displace` helper is 3 lines.
13. **Data: missing food row.** `resources/native950/cooking-heal-950.tsv` has no row for the rabbit sandwich 23065 (wiki: heals 425
    LP, Cooking 8, also a monster drop), so every sandwich in the game is "Eating that item is not available yet." The right fix is
    one row `23065	425	0	0	0	0	0	1800	Rabbit sandwich` in that table (a shared file, so not done here); this module's own Eat claim
    steps aside automatically once `Native950Food.supports(23065)` is true.
14. **Spawns: dedupe radius.** `Native950QuestSpawns.at(id, x, y, plane)` dedupes on 8 tiles (Native950QuestSpawns.java:56): two
    NPCs of one id a few tiles apart (the two ambush archers) silently become one unless the long form with radius 0 is used. The
    kit's `expectPlacedOnce` (3-tile radius) cannot assert such a pair either. Worth a line in QUEST-AUTHORING section 6.
15. **Tooling: `sed -i` in Git Bash rewrote a CRLF file as LF** (my acceptance, a one-token edit). `q_check_eol` would have caught
    it; `git ls-files --eol` after every scripted edit is the cheap check. Mutation runs are slow: `Q_OUT=<label> q_compile` of the
    5 changed files took about 90 s per mutant here (slot waits), so nine mutants cost about 15 minutes of builds before any run.
16. **Missing store.** Freda's post-quest store "Freda's Boots" (climbing boots 12, rock climbing boots 75,000) has no store table;
    `Native950TranscriptActions.shop` answers "Freda's shop is not available yet." (honest, but a store row would complete it).
17. **Tooling: the scratchpad is shared by concurrent agents.** Every agent of this workflow gets the same scratchpad path; another
    quest's agent overwrote my `scratchpad/mut/mutate.py` (and uses names like `acc1.log`, `mut-m7.log`) between two of my calls,
    so a mutation script there could have edited the wrong worktree. The brief should tell agents to use `scratchpad/<name>/`.

Added in verification round 2:

18. **Process: a verifier finding that contradicted the wiki was accepted as-is.** Round-1 finding #13 ("Freda takes every
    spiked boot") was implemented without re-reading the transcript, whose `{{Tact|removes=all [[spiked boots]]}}` says the
    opposite. Fix agents should check every faithfulness finding against the wiki before changing behaviour, and verifier
    briefs should ask for a wiki citation (page:line) on every faithfulness finding. Otherwise two rounds can undo each other.
19. **Kit: no obligation or helper for claim boundaries.** Obligation C (notes/QUEST-TESTING-950.md:78) checks stage 0 on
    the NPC you talk to. Nothing asks for a quest NPC's ordinary behaviour at the stages outside the module's claim: before
    its first stage, between stages, or after the quest. So a module claiming Freda or Dunstan at every stage passed (the
    verifier's mutant). A kit `expectOrdinary(npc, firstTranscriptLine...)` (Talk-to through the router, the
    TSV owner's lines, no quest option) and `expectClaims(npc, stagesClaimed...)` (sweeps `handlesNpc` over the module's
    resting stages and restores the row) would give every quest this check cheaply. This acceptance's `ordinaryFreda` /
    `ordinaryDunstan` and the resting-stage sweep are about 15 lines.
20. **Instances: no test seam for "the square cannot be built".** Every instance quest has a failure branch in
    `Native950QuestInstances.enter` (it throws `IllegalStateException` "No contiguous free map squares..."
    (Native950Instances.java:646), and also when the player already belongs to an instance, :334). The only way to reach
    the no-square branch is to fill the private `BY_REGION` map and read `MIN/MAX_REGION_*` (Native950Instances.java:65-72) by
    reflection, which this acceptance's `squaresExhausted` does using the allocator's own free-square test (:637-651). A
    package-private `Native950Instances.holdFreeSquares(Runnable)` (or a kit `instancesFull(Runnable)`) would let every
    instance quest prove its retry path. The two causes also throw the same exception type, so callers cannot tell them apart.
21. **Guide: when to write an instance quest's stage.** QUEST-AUTHORING has no rule for this. Writing the stage before
    `Native950QuestInstances.enter` succeeds, or before the content the stage stands for has played, loses that content for
    good on a failed build (finding 3). Suggested rule: write the stage in the same step as the content it records (here, the
    cutscene's first tick), never before the instance exists.

## Test commands and results

```
source <project>/temp/quests100/tools.sh
q_compile death-plateau && q_run death-plateau com.rs.game.player.client.Native950QDeathPlateauAcceptance
```
PASS line (latest run, after the round-2 fixes):
```
PASS Death Plateau: 1853 checks, 612 encrypted inputs, 23 in-memory save/relog rounds, 497 dialogue lines, 5 negative controls; Sabbot, the Ambush Commander and his two archers placed once, the 910 Sabbot copies hidden, per-viewer stage NPCs; the rocks by the top entrance (player's line at 0 and 50, message at 60); Not Right Now, requirement gate, walked-away, displaced (guard) and replayed answers, Accept; Sabbot's route talk, Freda (full backpack, item on Freda), boot refusals, lost boots/spiked boots/survey replaced, Dunstan (and his stage-30 menu), Freda and Dunstan unclaimed outside their stages (ordinary TSV talk at 0, Dunstan at 35 and 65; claims checked at every resting stage), the survey hand-over taking every pair carried (veto), reading it and Sabbot's reading, a stale wall form refused, mining with the tool-belt pickaxe, the collapse (varbit 10849 0->1->2->3), sandwiches (eaten: 425 LP, food delay), seven tunnel obstacles in wiki order for 48 base Agility XP in total (reverse and repeated crossings pay nothing; no walk route across any), a hole exit with every free map square held (stage kept at 45, no cutscene), the overlook instance (camera, scene, Tremble), logout/relog inside it at 50 and 55, both ways to anger The Map, The Map attacking after anger and after re-entry, an applyHit death inside it (hub, square released), his kill through native combat and the automatic return, completion 0 -> 1 QP with 3 reward lamps, post-quest lines, the archers' lines, Freda's 12-coin climbing boots (short, no room, bought, owned) worn after the quest, a rubbed and a replaced lamp, a supply run (varbit 10857 = 1, 180 XP lamps), the lamps owed with a full backpack and claimed once, 7 malformed rows, a relog after every stage
```
- `q_test death-plateau Native950QDeathPlateauTest`: OK (5 tests).
- `q_compile_full death-plateau`: full compile OK (out dir removed afterwards).
- Round 2, `gate.sh accept --tree <wt> --classes <abs>/out/death-plateau-full --parallel 3 --all`: 182 passed, 22 failed of 204. All 22
  also fail in `out/gate-baseline` (master), so none is a regression (AbilityBar, ActivityTracker, Adrenaline, Beasts, DeathLedger,
  DialogueRoutes, FamiliarCombat, FarmingRouting, the six GrandExchange*, Grouping, LifeSigns, Navigation, OffensiveAbilities,
  ProductionThirdPass, Reach, SessionAdmission, SystemsUi). Every quest acceptance passes: Native950QDeathPlateauAcceptance,
  QuestPipeline, QuestModules, QuestSeam, QuestHelpers, QuestKitSelfTest, Quests, QuestCompletion, GertrudesCatKit, ErnestTheChicken.
- Round 1: `gate.sh junit --tree <wt> --classes <abs>/out/death-plateau-full`: OK (2708 tests, 279 suites). Not re-run in round 2,
  because round 2 changed only this quest's own module and acceptance files, and its JUnit test is covered by `q_test` above.
- Mutants: round 1, 10 built, 9 killed, 1 survivor explained (the router's own conversation reach check); round 2, 4 built,
  4 killed (see "Verification fixes (round 2)").
- `q_check_eol death-plateau` (after `git add -A`): --- 0 rewritten file(s) found.

Time spent: about 2 hours (research and map probes 45 min, module 40 min, acceptance and fixes 35 min); verification round 1 about
1 h 45 min (fixes 40 min, acceptance 30 min, mutants and gates 35 min); verification round 2 about 1 h 10 min (fixes and
acceptance 30 min, mutants 10 min, full gate 25 min, report 5 min).
