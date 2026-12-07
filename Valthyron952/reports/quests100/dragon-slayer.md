# Dragon Slayer (QUESTS100 pilot wave)

| | |
|---|---|
| Quest | Dragon Slayer, catalogue key 4, definition 66, varp 2268 (started 1, completed 10), 2 QP, 33 QP required |
| Module | `game/com/rs/game/player/client/Native950QDragonSlayer.java` (state, hooks, objects, combat, voyage) + `Native950QDragonSlayerTalk.java` (conversations) |
| Pins | `resources/native950/quest-4-950.properties` (91 pins: 30 NPCs, 25 items, 31 objects, varbit 10415, sequence 828, the definition, varp 2268, enum 2252) |
| Tests | `Native950QDragonSlayerAcceptance.java` (kit walkthrough), `tests/modern947/Native950QDragonSlayerTest.java` (JUnit rules) |
| Branch / commit | `q/dragon-slayer`, head at the end of this pass (see `git log master..q/dragon-slayer`) |
| Sources | RS3 wiki `Dragon Slayer`, `Dragon Slayer/Quick guide`, `Transcript:Dragon Slayer`, `Transcript:Guildmaster`, `Transcript:Oziach`, `Transcript:Duke Horacio`, `Transcript:Ned`, `Transcript:Oracle`, `Melzar's Maze`, `Tower entrance (Melzar's Maze)`, the NPC/item/scenery pages (keys, map parts, lamps, Elvarg, Wall (Dragon Slayer), Wall (Elvarg's lair), Damaged deck, Magic door, chests), `Dragonfire`, `Rune platebody` - read 23 Sep 2026 |

## Key survey finding: Melzar's Maze was moved underground

The wiki's update history: *"19 January 2026 - Melzar's Maze has been graphically updated and moved underground."* The 950
cache has the rework: the surface site (2923-2940, 3240-3258) now holds only the **Tower entrance** (135620, `Enter`), and a
whole-cache loc scan (`tools/quests100/dragonslayer/DsLocScan.java`) found the reworked floors underground at x 2890-2913,
y 9573-9595 on planes 0-2 (red doors 2596 on plane 0, orange 2597 on plane 1, yellow 2598 on plane 2, the maze door 2595,
the exit door 2602, ladders 1746/1747/1752/1754/117943, the basement ladder 2605) and the **unchanged** old basement at
x 2921-2941, y 9639-9659 (blue 2599, magenta 2600, green 2601, exit doors 32968, chest 2603, ladders 32015/25038). The
reworked floors are the old surface floors shifted by exactly **(-30, +6335)**: under that shift the wiki's old monster pins
fall into the reworked rooms and the old ground-floor ladders line up with the basement ladders (2605 -> the zombie room
2933,9641; 1754 at 2895,9586 <-> 32015 at 2924,9650; 1754 at 2910,9593 <-> 32015 at 2939,9657). The Quick guide's route was
verified on the reworked map with a walk-reachability probe
(`DsReachProbe`, `DsLayoutProbe`): north-west red door -> ladder 2899,9592 up; orange door second from the north on the
east wall (2902,9589) -> ladder 2905,9590 up; south-western yellow door (2895,9585) -> ladders 2911,9576 and 2908,9576 down
-> ladder 2605 down to the zombies. The acceptance walks every leg of it with real encrypted walks.

**The walkway outside the maze (verification round 1).** The tower corridor (2924,9584) also leads north around the maze's
walls to a walkway at x 2895-2913, y 9594-9597 (`DsFixProbe` reach map), which holds the old castle's outside **trapdoor**
25214 (2899,9594) and outside **ladder** 1752 (2896,9594). The transcript's "Outside of Melzar's maze" lines apply there:
"That trapdoor can only be opened from below." and "The ladder is broken. You can't climb it." - neither is a way in. The
trapdoor's old partner, basement ladder 25038 (2928,9658), stands in the corridor behind the zombie room's brown exit door
(unreachable from the chest room) and climbs up onto the walkway at 2899,9595 (the trapdoor's own tile is blocked): the
wiki's "brown escape door down the hallway ... to get out of the building". From the walkway none of the maze's ladders or
doors can be reached (`DsFixProbe`: 1754 x2, 2605, the red door 2596 and the exit door 2602 all "steps -1").

**The maze's one-way structure (verification round 2).** Besides the coloured doors, the floors hold ordinary doors (1530)
and three kinds of ladder: 1746 (`Climb down`, model 1215), 1747 and 117943 (`Climb up`, model 1208) and 1752 (`Climb up`,
model **1183** - a different model from every working ladder, the same loc type as the transcript's broken outside ladder).
Every 1752 stands under a 1746 of the floor above, i.e. it is the landing of a descent: the Quick guide's own descent
(2911,9576 on the first floor, 2908,9576 on the ground floor) and the "send them back" routes (the ground floor's 2900,9576;
the first floor's 2901,9594, 2900,9581, 2905,9579, 2909,9591, 2908,9583). Left to the generic same-tile climb
(`Native950ObjectNavigation.climb`, which trusts a partner on the plane above) they led back up past the doors: the ghost
room reached the skeletons without an orange key (the verifier's routes 2 and 3). All nine 1752 in the maze box are now the
broken ladder ("The ladder is broken. You can't climb it."), and the ordinary door 1530 at 2906,9592 on the first floor -
between the corridor behind the northernmost orange door and the right orange room - is locked ("This door is securely
locked."). With both, the room graph (`tools/quests100/dragonslayer/DsMazeGraphProbe.java`: walk components per plane, every
passage as the module or the generic owner routes it) is exactly the wiki's "Only one door leads players to the next
floor; the rest will send them back": wrong red doors lead back to the hall, the three wrong orange doors up to the second
floor's hub room and from there only down onto the south-west landing and into the ghost room, the three wrong yellow doors
down to the first floor's east rooms and back up into the skeleton room; no coloured door can be bypassed without its key.
(The first floor's north room keeps its `Climb-down` ladder 25045 onto the outside walkway - an exit, left to the generic owner.)

## Step table (Quick guide order -> implementation -> acceptance)

| # | Quick guide step | Implementation | Acceptance (all real encrypted inputs) |
|---|---|---|---|
| 1 | Talk to the Guildmaster, "Can I have a quest?", Accept | `guildmasterTalk` stage 0; `Native950QuestScript.accept` (cache gate: 33 QP) -> 1 | QP refusal (`expectRequirementRefusal`), Not Right Now, walk-away + rawChoose rejected, Accept -> 1, replayed Accept rejected, relog |
| 2 | Oziach: platebody -> Guildmaster told me -> give me a quest -> "A dragon, that sounds like fun." | `oziachTalk` stage 1 (the detective branch incl. the Murder Mystery line) -> 2 | detective + "not a hero" branch leaves 1 (negative control), the quest branch -> 2, Trade refused with the transcript line, relog |
| 3 | Back to the Guildmaster: I talked to Oziach, route, Melzar/Thalzar/Lozar, ship, protection, get going | `crandor()` menus exactly as the transcript links them; each answer sets its TOLD flag; the maze key only without one in the backpack (full backpack -> "Ask me about Melzar's map piece again...") -> 3 | full backpack refuses the key (stage 3, TOLD_MELZAR); **out of order** at stage 3 with only TOLD_MELZAR: Klarense "I'd like to buy her."/"Yep, sounds good." with 2,000 coins, the Duke's full shield branch, the Oracle's topic and Oziach are all tried through real conversations and change nothing (stage, flags, coins, no shield, `expectNoReward`); then the key item box (1189) and every topic -> all five TOLD flags, relog |
| 4 | Melzar's Maze: tower entrance, maze door with the key | `Tower entrance` -> corridor 2924,9584; maze door 2595 needs the maze key from outside ("This door is securely locked." / "You use the key and the door opens."), free from inside; the side is taken from where the player stands, including the tiles the item-on-object walk ends on beside the door (`sideOf`) | **keyless on the walkway**: trapdoor "That trapdoor can only be opened from below.", ladder 1752 "The ladder is broken. You can't climb it.", ladders 1754 x2 / 2605, the NW red door and the exit door clicked from the walkway are all refused by the router and the player stays put, no map part; refused without the key, through with it (Open), out from inside, then the key **used** from 2914,9586 (walk ends on 2912,9585) -> through |
| 5 | Kill the zombie rat with the long tail, red key, north-west door, ladder up | rat 6088 placed in the reworked hall; the red key comes from drops-950.tsv's ALWAYS row (the quest adds a key only when the table did not); coloured doors need their own key in both directions and use it up ("The key disintegrates as it unlocks the door."); wrong key -> "Nothing interesting happens." | **keyless in the hall** (round 2): the ordinary door 1530 at 2899,9578 and the landing's broken ladder 2900,9576 refused, row and items unchanged; spare keys through the middle (wrong) red door and back, NW door refused without a key, `kill(rat)` + Take, a yellow key refused on a red door, the red key **used from 2900,9586** (walk ends on 2897,9588, along the wall) -> through the NW door, generic ladder up (Native950ObjectNavigation) |
| 6 | Hooded ghost -> orange key -> second door from the north on the east wall -> ladder | ghost 6094 on plane 1; orange door 2902,9589; every 1752 in the maze is the broken ladder and the corridor door 1530 at 2906,9592 is locked (round 2, above) | **keyless in the ghost room** (round 2, the verifier's routes 3 and 2): through the ordinary doors to the north room and the south-west landing, their ladders 2901,9594 / 2900,9581 refused, still on plane 1, row and items unchanged; `kill(ghost)`, Take; **a wrong orange door** (route 4, a spare key): the south door -> ladder up -> hub room -> down into the northernmost door's corridor -> its door into the right room "This door is securely locked." -> up and down onto the landing -> back in the ghost room; then the right door, the locked door refused from the right room's side too, ladder up |
| 7 | Skeleton with the round shield -> yellow key -> south-western door -> climb down to the zombies | skeleton 6091 on plane 2 (moved one tile into the reachable room, below); yellow door 2895,9585; ladders down (one way: their landings are broken ladders); 2605 -> 2933,9641 | `kill(skeleton)`, Take; **keyless** (round 2): the east door and ladder down to the first floor's east rooms, their three broken ladders refused, the east ladder back up; door, two ladders down with the landing ladders (2911,9576 and 2908,9576) refused behind the player, 2605 -> zombie room |
| 8 | Zombies -> blue key -> blue door; Melzar -> magenta key; lesser demon -> green key | 6099 (weaker) blue, 753 magenta, 6101 green: not in drops-950.tsv, dropped by the quest's kill hook (private) | three kills through native combat, three doors |
| 9 | Open the chest, search for the map part | chest 2603 `Open` swaps to 2604 for 60 s (the engine's own open/close pattern), `Search` gives Map part (Melzar) with the item box; `Close` | stale "closed" click refused, Search -> part, second Search finds nothing, the escape ladder 25038 refused from the chest room; exit: chest-room ladder -> exit room, one-way exit door, maze door from inside, stone stairs out; the escape route: the zombie room's brown door -> corridor -> ladder 25038 -> walkway 2899,9595, where the trapdoor still refuses |
| 10 | Oracle: "I seek a piece of the map to the island of Crandor." | Oracle topic (after TOLD_THALZAR) plays the riddle, sets ORACLE | chooser entry -> riddle, flag |
| 11 | Use the bomb, silk, cage/pot and unfired bowl on the magic door | each item consumed with its transcript line, one flag each; all four -> "The door opens..." and the player is moved in; `Open` without them -> "You can't see any way to open the door."; out freely | Open refused, then the items **used from 3046,9838** (three tiles west; the walk ends on 3049,9839 beside the door's south tile): a vetoed removal keeps item and flags, four items (relog in the middle), through |
| 12 | Open the chest (inscription), search for the second part | chest 2587 `Open` -> 2588 + the inscription box; `Search` -> Map part (Thalzar) | inscription, Search -> part; two parts combined -> "You still need one more piece of map." |
| 13 | Wormbrain: pay 10,000 coins (or kill him for the dropped part) | Wormbrain conversation at stages 3-6 (all transcript branches); 10,000 coins through `Native950TravelPayment.pay` (the controller's pouch gate, the pouch first and the rest from the backpack's coins, one transaction) with the part added in the same backpack commit; kill hook drops the part privately with "Wormbrain drops a map piece on the floor." | generals' lore topic; purchase refused without coins; the kill hook on a test-placed Wormbrain (see Limitations) -> part + Take; then the purchase paid 6,000 from the pouch + 4,000 from the backpack |
| 14 | Use a map part on another | three parts -> Crandor map with the item box | combine -> map, parts gone |
| 15 | Duke Horacio: shield dialogue | Duke topic after TOLD_SHIELD (and post-quest); "Oh, no dragon in particular" refuses; the full branch hands the shield (item box) and the two warning lines | both branches |
| 16 | Buy the Lady Lumbridge from Klarense (2,000 coins) | Klarense's full menu (seaworthy, Crandor, damaged, buy, never mind, looping back as the transcript says), only after the Guildmaster's ship topic (TOLD_SHIP); 2,000 coins through `Native950TravelPayment.pay` (pouch first, then backpack), then -> 4 | refused without coins, bought -> 4, Jenkins' lines and "back to shore" (dock), relog |
| 17 | Repair the damaged deck (3 planks, 90 steel nails, hammer or tool belt) | deck multiloc 103732 (varbit 10415: 0 = 102904 Damaged deck, 1 = 102907 Repaired deck) published per player; one Repair consumes 3 planks + 90 nails -> 5 | missing items refused, vetoed removal keeps everything, repair -> 5 and varbit 1 on the wire, the stale damaged form refused, relog republishes the varbit |
| 18 | Ned in Draynor: "You're a sailor? Could you take me to Crandor?" | Ned topic; ship not bought/not fixed -> NED_ASKED; fixed + map in bank -> 6 ("The map's in the bank..."); map in the backpack -> handed over (item box) -> 7 | first ask at stage 4, map in the bank -> 6, relog, map handed -> 7, ship Ned appears (6082 table), relog |
| 19 | Board the ship, talk to Ned: "Yes, let's go!" | the narrated voyage (scene + the transcript's 20 lines; Qacts as boxes); the crash commits 8 and moves the player to Crandor's beach | "No, I'm not quite ready yet.", the voyage transcript, stage 8 on the wire, Crandor Ned visible, Jenkins hidden (748 table), deck damaged again, Klarense's washed-up lines, a second repair (REPAIRED_AGAIN) and a second voyage |
| 20 | Up the path, climb down the hole | the existing navigation row (Hole 25154 -> 2834,9657); at stage 8, arriving at the lair's entry narrates the transcript's "Entering the dungeon: Camera shows Elvarg moving forward." as the box line "Elvarg moves forward." (once per descent; playerTick) | `object(hole, "Enter")`, the box line; after the quest the same descent shows no reveal |
| 21 | Open the shortcut wall south of the short wall | Wall 2606: from the lair side at stage 8+ "You found a secret door." / "You remember where the secret door is for future reference." -> SECRET_DOOR, then both ways | through and back, flag, relog |
| 22 | Climb over the wall of spikes and kill Elvarg (dragonfire protection) | Wall 25161 -> "You climb over the low wall." and the owner's private Elvarg (742, cache combat params, wiki 21,000 LP, attack/defence 45); dragonfire (below); death -> 9 and "You cut off Elvarg's head as proof of your victory!" + Elvarg's head | private Elvarg invisible to a second viewer, unprotected dragonfire message + Attack drained, shield worn -> "You manage to resist some of the dragonfire.", relog mid-fight re-raises her, `kill(elvarg)` through native combat, head, wall now refused, relog |
| 23 | Take Elvarg's head to Oziach | "Have ye slayed that dragon yet?" -> "Yes, I have!" (+ the head lines when carried); fewer than 3 free spaces -> the transcript's red line and nothing happens; else `Native950QuestRewards.complete` (give-or-pend) -> 10; then every Elvarg's head in the backpack and the bank is removed (wiki, 7 March 2022; also at login once complete), and when the completion scroll closes Oziach offers the transcript's menu "Can I buy a rune platebody now, please?" (Oziach's Armour) / "Thank you." -> "Yer welcome." | full backpack refused, completion screen (title, exact reward lines, no Quest Complete 3: Experienced), the menu after the scroll + "Yer welcome.", 2 lamps + rune platebody, no head owned anywhere, lamp rub = 18,650 Strength XP, relog QP; the owed-reward run completes with the head only in the bank (no "I have its head here.") and that banked head is gone too |
| - | After the quest: back to Crandor | Without the secret passage: Draynor Ned's "How did you get back from Crandor?" / "Can you take me back to Crandor again?" -> "Aye, that I could..." (Transcript:Ned), Klarense's washed-up lines, the deck repaired again at stage 10 (REPAIRED_AGAIN, deck varbit 1) and ship Ned sails; the voyage keeps stage 10 and DELIVERED and uses up the repair; the passage can still be found from the lair side. With the passage: Ned's "cursed" lines, the repair box line, Klarense's "Hey, that's my ship!" | both conversations, the repair at 10 + relog (varbit 1), the voyage to the beach with `expectNoReward`, the passage found at stage 10, Klarense's post-passage line |

## Stage mapping (varp 2268)

| Value | Meaning | Evidence |
|---|---|---|
| 0 | not started | cache |
| 1 | accepted (go to Oziach) | cache started value |
| 2 | Oziach set the task | chosen (monotonic; no morph) |
| 3 | the Guildmaster briefed you: map parts, ship, shield hunted from here | chosen |
| 4 | Lady Lumbridge bought | chosen |
| 5 | deck repaired | chosen; deck varbit 10415 = 1 at 5-7 |
| 6 | Ned agreed and asked for the map | chosen (the transcript's "Ned has asked you for the map" state) |
| 7 | Ned has the map and waits on the ship | multi-NPC 6082 (ship Ned) shown at 7-10 |
| 8 | shipwrecked on Crandor | multi-NPC 6083 (Crandor Ned) shown at 8-10; 748 (Jenkins) hidden from 8 |
| 9 | Elvarg slain | chosen |
| 10 | complete | cache completed value |

Flags (bits 0-12): TOLD_MELZAR, TOLD_THALZAR, TOLD_LOZAR, TOLD_SHIP (Klarense sells), TOLD_SHIELD (the Duke's option),
ORACLE, DOOR_BOMB/SILK/CAGE/BOWL (the magic door), NED_ASKED, REPAIRED_AGAIN (8-10: the ship repaired again after the
wreck, until the next voyage), SECRET_DOOR (8-10).
`legal()` accepts exactly those per stage; REPAIRED_AGAIN and SECRET_DOOR are exclusive (finding the passage clears the
second repair). JUnit `Native950QDragonSlayerTest` pins the table; the acceptance proves six malformed rows.

## Ids used (verified by name in `dumps/*.txt`, pinned, re-checked by name/menu/table in `verifyMore`)

NPCs: Guildmaster 198, Oziach 747, Duke Horacio 741, Oracle 746, Klarense 744, Wormbrain 745, Ned 918 (Draynor, and the
city population's Ned on the ship), Ned 4475 (6082/6083's child), Captain Ned 6084 (voyage chathead), Cabin boy Jenkins 6085
(748's child), Elvarg 742, Melzar the Mad 753, Zombie rat 6088/6089/6090, Skeleton 6091/6093, Ghost 6094-6098, Zombie
6099/6100, Lesser demon 6101, General Bentnoze 4493, General Wartface 4494; multi-NPCs 6082, 6083, 748 (tables pinned).
Items: Map part 1535 (Melzar), 1536 (Lozar), 1537 (Thalzar), Crandor map 1538, Steel nails 1539, Anti-dragon shield 1540, Maze
key 1542, Key 1543-1548 (red, orange, yellow, blue, magenta, green - wiki infoboxes), Bowl (unfired) 1791, Wizard's mind bomb
1907, Lobster pot 301, Crayfish cage 13431, Silk 950, Plank 960, Hammer 2347, Elvarg's head 11279, Rune platebody **45543**
(the current one; 1127 is the Convert-only legacy item), Strength XP lamp 41350 / Defence XP lamp 41351 (param 58 = 186,500,
124 = 40, 4242 = Strength/Defence), Coins 995.
Objects: Tower entrance 135620, Stone stairs 135619, Door 2595, Red/Orange/Yellow/Blue/Magenta/Green door 2596-2601, Exit door
2602 and 32968, Chest 2603/2604, Ladder 2605, Ladder 1754/32015/25038, Trapdoor 25214, Magic door 25115, Chest 2587/2588, deck
multiloc 103732 (varbit 10415 -> 102904 Damaged deck / 102907 Repaired deck), Wall 25161 (Climb-over), Wall 2606 (Open),
Hole 25154, generic maze ladders 1746/1747, the broken Ladder 1752 ("Ladder", "Climb up"; pinned in round 1; since round 2
every 1752 in the maze box, nine placements), the locked corridor Door 1530 at 2906,9592,1 ("Door", "Open"; pinned in round 2,
`16.5.250`).
Varbit 10415 = varp 2269 bit 10. Sequence 828 (the ladder emote the navigation
code already verifies).

## NPC placement

- **Standing, used as is** (`liveWorld` + `expectPlacedOnce`): Guildmaster, Oziach, Duke Horacio (spawns.json), Oracle,
  Klarense, Wormbrain, Draynor Ned, the generals, Jenkins and Ned on the Lady Lumbridge (Port Sarim city table).
- **Per-viewer rules on standing NPCs**: the city table's Ned 918 on the ship is drawn only at varp 2268 = 7-10 (multi-NPC
  6082's table) and Jenkins 6085 only at 0-7 (748's table); the lair's spawns.json Elvarg (742 at 2851,9634) is hidden from
  everyone and refused as a target - the quest fight is the owner's private Elvarg. The world-5-6 table's 13 pre-rework
  maze creatures on the surface beside the tower (zombie rats 6088-6090 on plane 0, ghosts 6094-6098 on plane 1, skeletons
  6091/6093 on plane 2, x 2915-2945, y 3235-3265) are hidden from everyone (`staleSurfaceMazeCreature`), which also makes
  them neither targets nor attackers (`Native950MeleeCombat` checks `Native950QuestNpcs.visible`); the rows themselves should
  still be deleted by the coordinator (Friction 8).
- **Placed by `spawns()`** (18 rows, idempotent): the maze creatures in the reworked maze (the wiki's old pins moved by the
  rework shift; basement pins unchanged): rats 6088 (2900,9587), 6089 x2, 6090 x2 (one pin 2901,9584 is a blocked tile ->
  2902,9585); ghosts 6094-6098 on plane 1; skeletons 6091 (old pin 2893,9586 lies outside the reachable room -> 2894,9586)
  and 6093 x2 on plane 2; zombies 6099/6100, Melzar 753, lesser demon 6101 at their basement pins; Ned 4475 on Crandor
  (6083's pin 2849,3235 is a wreck tile -> 2849,3236) shown at 8-10.
- **Private**: Elvarg (tag 0 of key 4), re-raised when the owner is back in the arena after a relog or death.

## Rewards

Params 7818/7819/7823 on the completion screen ("2 Quest Points<br>18,650 Strength XP lamp<br>18,650 Defence XP lamp<br>A rune
platebody<br>Anti-dragon shield<br>Access to Crandor, Melzar's Maze and the dragon crest on herald capes"); items: Strength
XP lamp 41350, Defence XP lamp 41351 (rubbed through the foundation's lamp routing: 18,650 XP, level 40), Rune platebody
45543 - in one give-or-pend exchange (a vetoed exchange leaves them owed; Oziach hands them over later, exactly once). The
anti-dragon shield is the Duke's during the quest (and again post-quest: "Of course. Now you've slain Elvarg..."). Unlocks
expressed: Oziach's Armour opens after completion (Trade, "Can I buy a rune platebody now, please?", and the same option in
the menu right after the completion scroll); access to Crandor through the Karamja secret passage once found, or else by
repairing and sailing the Lady Lumbridge again (round 1); Elvarg's head is removed from the backpack and bank on completion; Melzar's Maze stays open to anyone with a maze key; the post-quest Guildmaster hands out another key.

## Dragonfire (APPROXIMATED)

Native combat has no NPC special-attack hook, so Elvarg's breath is the module's `playerTick` while the owner is in the arena
with her: every 8th tick, every 4th when the player keeps out of melee range (the wiki: melee range reduces the frequency; no
source gives the cadence). Damage/messages from the wiki: shield -> up to 1,000 LP "You manage to resist some of the
dragonfire."; no protection -> up to 1,500 LP "You are horribly burned by the dragonfire!" plus a drain (a tenth of each
combat stat's base level and of the prayer points per breath - the wiki only says "very swiftly until they are 1 and 0");
antifire + shield or super antifire -> 0; antifire alone -> up to 900; Protect from Magic + shield -> up to 499. Applied with
`applyHit` (the native scripted-damage path). No breath animation/graphic is sent (none verified). Her ordinary attacks are
native melee with the cache's own combat params (641 = 720 LP max hit); the wiki's primary style is ranged, which would
need a projectile row this revision does not verify.

## Limitations (honest)

1. **Cutscenes narrated**: the voyage (Elvarg circling, the fire, Jenkins burning, the crash) is box lines; the lair's
   reveal ("Camera shows Elvarg moving forward.") is the box line "Elvarg moves forward." on arriving at the lair's entry
   at stage 8 - no camera move, because the lair's Elvarg is the owner's private one, raised only when the player climbs
   the wall, so a camera pointed at her would show an empty arena. No fade. The "cut off the head" cutscene is its chat
   line. A later voyage (after the wreck, also after the quest) replays the same narration. Retail opens the Quest
   Overview for Accept/Not Right Now (foundation-wide APPROXIMATED).
2. **Wormbrain's kill route is not available live**: the jailed Wormbrain (745) has no native combat row ("missing authored
   combat row"), and Telekinetic Grab/area loot are not routed. The quest's kill hook is implemented and proved on a
   test-placed Wormbrain with an explicit wiki profile; the 10,000-coin route works live.
3. **Maze destinations inferred**: the cache stores no destination for the tower entrance, the stone stairs, 2605, the
   ground-floor Climb-down ladders or the basement Climb-up ladders; they use the rework shift (above) or, for the
   tower/stairs, the corridor beside the stairs (2924,9584) and the free tile beside the tower (2938,3246). The escape
   ladder 25038 lands on the walkway at 2899,9595, beside its old partner, the trapdoor (which only answers with the
   transcript's refusal). The floors' working same-tile ladders (1746/1747/117943/25045) are the generic navigation owner's.
   **Round 2, also inferred**: the eight in-maze Ladder 1752 answer like the outside one ("The ladder is broken. You can't
   climb it." - the transcript records the line only for the outside ladder; they are the same loc type, model 1183 unlike
   the working ladders' 1208), and the ordinary door 1530 at 2906,9592 on the first floor is locked from both sides. No
   source names these two choices; they are the smallest ones that make the cache's floors behave as the wiki describes
   ("Only one door leads players to the next floor; the rest will send them back"; the Quick guide's "climb down until you
   get to the zombies"), checked by `DsMazeGraphProbe`. The alternative - sending the wrong rooms' ladders back to the
   ground floor - would invent destinations the cache does not hold.
4. **Wording not in any transcript** (marked in code): coloured doors without their key reuse the maze door's "This door is
   securely locked."; exit doors from the wrong side the same, and the locked corridor door 1530 (round 2); an empty chest "You search the chest but find nothing of
   interest."; missing repair materials, too few coins for the ship or the map piece (chat lines); "Nothing interesting
   happens." for the wall of spikes after Elvarg and wrong keys; the post-quest Guildmaster with a full backpack
   ("You don't have enough inventory space for the key.", a chat line - Transcript:Guildmaster has no such branch).
5. **Not implemented**: "Study" on the map parts/Crandor map (an interface this revision does not verify - the option falls
   to the router's refusal); Melzar's notes on the bookshelves and the wardrobe lines; the ghosts' ghostspeak lines; Captain
   Tobias/Lorris' and Ahab's Crandor lines; Wormbrain's "Give the poor goblin a break." refusal; Oziach's lamp reclaim and the
   draconic visage/dragonfire shield branches; achievements (Cran Door's Secret, Are You The Keymaster?); herald cape crest.
6. Square-shield skeletons (6092) are not placed (no native combat row); the three other skeletons are.
7. Post-quest Draynor Ned: his menu after "How did you get back from Crandor?" offers "Can you take me back to Crandor
   again?" and "No thanks Ned, I don't need any." (both from Transcript:Ned); the third option, "Yes, I would like some
   rope." (his rope sale), is left to his own conversation (the chooser's "Talk about something else.").
8. The wiki is not consistent about reaching Crandor after the quest: `Elvarg's lair` calls the passage "the only way to
   reach Crandor after the completion of the quest", while Transcript:Ned ("If the secret passage has not been opened:
   Aye, that I could...") and `Crandor` ("Sail from Port Sarim to Crandor on the Lady Lumbridge. This is only available if
   the player has not unlocked the secret passage.") keep the ship. The module follows the latter two (the more specific
   pages): without the passage the ship is repaired and sailed again after the quest.

## Shared edits

None. Only new files: the two module classes, the acceptance, the JUnit test, the pin file, survey probes under
`tools/quests100/dragonslayer/`, this report.

## Test commands and results

```
source <project>/temp/quests100/tools.sh
q_compile dragon-slayer && q_run dragon-slayer com.rs.game.player.client.Native950QDragonSlayerAcceptance
PASS Dragon Slayer: 2455 checks, 670 encrypted inputs, 26 in-memory save/relog rounds, 436 dialogue lines, 4 negative controls; 33-QP gate, Accept, Oziach, the briefing (maze key held back by a full backpack), out-of-order Klarense/Duke/Oracle/Oziach refused before their briefing, the walkway outside the maze refused to a keyless player (trapdoor only from below, broken ladder, maze ladders and doors unreachable), Melzar's Maze through the reworked floors and basement with every coloured key dropped by its creature and used on its door (keys and door items used from 2-3 tiles away), no keyless way past a coloured door (the hall's, the ghost room's and the skeleton room's ordinary doors lead only to broken ladders: all 9 Ladder 1752 refused by real clicks), a wrong orange door leads back to the ghost room (the corridor door into the right room locked from both sides), the brown-door escape ladder onto the walkway, the Oracle's riddle and Thalzar's door, Wormbrain's map piece (the kill hook on a test-placed Wormbrain, then 10,000 coins split pouch/backpack), the Crandor map, the Duke's shield, the Lady Lumbridge bought and repaired (varbit 10415), Ned and the map, the narrated voyage and lair reveal, the Karamja secret door, dragonfire, Elvarg killed through native combat, 34 -> 36 QP, Oziach's post-completion menu, the head gone from backpack and bank, owed-and-claimed rewards, post-quest lines and Oziach's Armour, the post-quest voyage without the passage, 6 malformed rows
q_probe dragon-slayer .../tools/quests100/dragonslayer/DsMazeGraphProbe.java com.rs.game.player.client.DsMazeGraphProbe
PASS maze graph: one door per floor leads on, every wrong door and every broken ladder sends the player back, no keyless route past a coloured door
   (on the pre-round-2 module: FAIL maze graph: 13 failure(s) - 8 unclaimed 1752, the ghost room reaches the skeletons, all three wrong orange doors lead on)
Verifier probe out/dragon-slayer-vr-src/DsVrBypassProbe.java (routes 2, 3, 4): pre-round-2 module -> all three reach 2895,9586,2 (reproduced);
   this module -> route 2 stops at the broken ladder (2899,9581,1), route 3 stays on plane 1 (ends 2895,9586,1: the probe does not assert the
   plane), route 4 stops at the locked door (2905,9593,1)
Mutation runs (verification round 2; module mutated, compiled into out/dragon-slayer-mut, run, restored - md5 identical):
   ladders1     (only the outside 1752 broken, the round-1 rule)    -> acceptance FAIL at :150 (the hall landing's ladder); graph FAIL (8 x 1752 unclaimed, ...)
   ghostladders (1752 at 2901,9594,1 and 2900,9581,1 working)       -> acceptance FAIL at :177 (route 3's ladder); graph FAIL 7 (ghost room reaches 2C, 3 wrong orange doors lead on)
   lockeddoor   (door 1530 at 2906,9592,1 left to the generic owner) -> acceptance FAIL at :195 (route 4's locked door); graph FAIL 3 (all 3 wrong orange doors lead on)
Mutation runs (verification round 1, table below): trapdoor, toldguards, mazekey, exacttile, norepair10, keephead -> all 6 FAIL
q_test dragon-slayer Native950QDragonSlayerTest          -> OK (3 tests)
q_compile_full dragon-slayer                              -> full compile OK (out/dragon-slayer-full removed afterwards)
gate.sh accept (19 related acceptances, --classes out/dragon-slayer-full, label dragon-slayer-r2): 18 PASS; Native950DialogueRoutesAcceptance FAIL
   "A distant Exchange did not open the item-sets page after the walk" - identical in out/gate-baseline (pre-existing, GE clerks)
   PASS: QDragonSlayer, QuestPipeline, Quests, QuestModules, QuestSeam, QuestKitSelfTest, QuestHelpers, Clues, Transcripts,
   EconomyRegression, GoblinDiplomacy, ObjectDestinations, ObjectNavigation, DiagnosticSpawns, Worldnav, CityPopulation,
   GertrudesCatKit, ErnestTheChicken
gate.sh junit (whole tree, --classes out/dragon-slayer-full, label dragon-slayer-r2): OK (2706 tests), 279 suites (incl. Native950QDragonSlayerTest)
q_check_eol dragon-slayer                                 -> --- 0 rewritten file(s) found
```
(Round 0, before verification: PASS with 1689 checks; round 1: PASS with 2084 checks; gates 18/19 PASS with the same pre-existing DialogueRoutes failure and junit OK (2706 tests) each time.)

## Friction (for the coordinator, before the next 90 quests)

1. **Kit: a wall door can only be tried from one side.** `object()`, `objectAs()` and `use(item, object)` all call
   `f.approach(o)` (`Native950QuestAcceptanceKit.java:675, 687, 745`), which stands on the first free in-reach tile of its scan
   (`Native950QuestTestFixture.java:192-205`); for a wall door that is whichever side comes first (dx from -1), so a
   quest door cannot be clicked from the side the story needs. Workaround here: reflection on the kit's private `step()` and
   the raw fixture's `objectClick/useItemOnObject` sent from the tile the player walked to (`walkTo`). Suggest
   `objectFrom(o, label)` / `useFrom(item, o)` that keep the player where they stand.
2. **Kit: item boxes (1189) break `cont()`/`dialogue()`.** `cont()` records component 15 for any non-1186 face
   (`:654`) while the fixture answers 1189 on 20 (`Native950QuestTestFixture.java:262`), so the decoded check fails;
   `dialogue()` stops at 1189 (`:641`); the transcript never records item-box text (`:1110-1113`). Every quest that uses
   `Native950QuestScript.item(...)` (the presentation guide's recommended way) hits this. Workaround: `itemBox(k)` helper.
3. **Kit: `box:` lines carry `<p=1>`**, so `expectLine("box: X")` / `expectTranscript("box: X")` never match
   (`:1112`, the message box text is prefixed); the notes imply the prefix form works.
4. **Kit/fixture: wall-clock locks.** `Player.lock(ticks)` is wall clock (`Player.java:4604-4605`); every door/ladder/stair
   move (`useStairs`, incl. the foundation's `Native950QuestDoors.pass`) locks the player 600 ms per tick, and `walkTo`
   (`:549`), backpack options (`EquipmentActions:140`) and the quest's own `ready()` checks refuse until real time passes;
   only kit calls that `move()` unlock. Workaround: sleep until `!isLocked()` before those inputs.
5. **Kit: shops are not loaded** (`main` never calls `ShopsDataParser.init()`, `:136-140`): any Trade/shop step in a quest
   acceptance fails silently; the live server loads them at boot.
6. **Kit: `tick()` never runs the native combat owner** (`Native950QuestTestFixture.run`, `:69-75`), so creatures killed with
   `kill()` never respawn outside `kill()`; a "kill it again" step has to copy the kit's world-phase loop with reflection on
   `Native950World.npcs`. I avoided it; a `respawn()`/`worldTicks(n)` kit call would help.
7. **Kit: the shared chooser is invisible to the author.** Whether `topic()` produces a chooser depends on
   `Native950Transcripts.has(n)` (`Native950QuestHooks.java:249-256`), which a quest author cannot see; `talk(n, label...)`
   then fails either way. Suggest a kit `topic(n, label, choices...)` (mine: open, choose the label only if the chooser is up).
8. **Stale world data (not mine to edit):** `resources/native950/world-5-6-npcs-950.tsv` lines 357-361, 728-730, 833-837
   still place Melzar's Maze ghosts, skeletons and zombie rats at the pre-rework surface coordinates (planes 1-2 floating over
   open ground since 19 Jan 2026) - delete them. The Port Sarim table (`portsarim-npcs-950.tsv:77`) places Ned 918 on the
   Lady Lumbridge for everyone (the cache's ship Ned is multi-NPC 6082, varp 2268 = 7-10); spawns.json keeps a public
   Elvarg in her lair (entry at `data/npcs/spawns.json:19671`). My module hides both per viewer.
9. **Combat catalogue gaps**: no native combat row for Wormbrain 745 or Skeleton 6092; Elvarg 742 is refused ("special attack
   style requires an encounter script") - `Native950QuestKills.bossProfile` handles the boss, but the jailed Wormbrain
   cannot be fought at all.
10. **Guide gaps**: (a) `drops-950.tsv` already carries some quest drops as ALWAYS rows (the red/orange/yellow maze keys), and
    `Native950Loot` runs before `onNpcDeath`, so a quest that "adds its drop" in `onNpcDeath` doubles it - QUEST-AUTHORING
    should say "check drops-950.tsv first" (I check the floor before dropping). (b) A module that declares its own
    `say(...)`/`item(...)` helper silently shadows the static imports of `Native950QuestScript` (JLS shadowing) - worth a line
    in the pitfalls. (c) There is no NPC-to-player damage/special hook (dragonfire, breath attacks): quests will each invent
    a `playerTick` breath like this one.
11. **Tooling**: `gate.sh` needs absolute `--tree/--classes` (it `cd`s into the tree; relative paths give "Could not find or
    load main class" for every class).

Added in verification round 1:

12. **Router: item-on-object ignores the module's stand tile.** Option clicks walk to `Native950QuestHooks.approach`
    (`Native950Interactions.java:1627`), but item-on-object always walks with `ObjectStrategy(target)` (`:2228`), which for a
    wall door may end on the tile *along* the wall (2897,9588 for a door on 2897,9589) and for a 3-tile door on any tile
    beside it. A module that checks `p.matches(sideTile)` (as `Native950QuestDoors.other/pass` do) then silently ignores the
    Quick guide's own "use the key on the door". Fixed inside the module with `Native950QDragonSlayer.sideOf` (accept any
    tile where `ObjectStrategy` reports 0 steps, name the side by the door's half-plane); suggest routing item-on-object
    through `Native950QuestHooks.approach` too, or moving a `sideOf` into `Native950QuestDoors`.
13. **Kit: `use(item, object)` settles too early for a walk.** `settle = 3` (`Native950QuestAcceptanceKit.java:95`), but the
    router runs the pending use one tick after the final step is published (`Native950Interactions.java:1232`), so a use
    from 2-3 tiles away lands after `use()` returned; worse, `vetoDeletes(() -> use(...))` from a distance removes the veto
    controller before the use lands and tests nothing. Suggest `use()`/`object()` tick until the router's pending approach
    has resolved.
14. **Kit: only `expectFails` counts as a negative control** (`:863-866`), so the PASS line's "N negative controls" says
    nothing about real out-of-order inputs (obligation K). Suggest a kit `attempt(npc, labels...)` (mine is in the
    acceptance) plus an `expectUnchanged()` snapshot that counts, and a gate mode that re-runs an acceptance against a
    mutated module (see "Mutation runs" below - a pass that survives a removed guard is not a proof).
15. **`Native950QuestRewards.complete` cannot consume items** in the completion exchange (`Native950QuestRewards.java:57`):
    a quest item that disappears on completion (Elvarg's head) has to be removed after the commit.
16. **No hook when the completion scroll closes** (`Native950QuestCompletion.handle`, `:56`, closes it silently): the
    transcript's post-completion menu has to poll in `playerTick` (`THANKS`).
17. **No bank-item removal in `Native950Containers`** (only `removeBankPlaceholders`, `:825`): removing a quest item from
    the bank means rebuilding `bankTabs[0]` in the module (done here the same way the placeholder sweep does it).
18. **Guide gap: quest payments.** `Native950TravelPayment.pay` (`:11`, pouch first + backpack in one transaction with the
    controller's pouch gate; its `extraRemoval` predicate can also `tx.add` the bought item) is the right helper, but
    QUEST-AUTHORING does not name it and `Native950GertrudesCat.java:375-378` shows the all-backpack-or-all-pouch pattern
    this module had copied.

Added in verification round 2:

19. **Generic navigation silently shortcuts a quest's gated area.** Any `Climb up` underground climbs when the plane above
    holds some climb object within the partner radius (`Native950ObjectNavigation.java:343`, `hasPartner` `:228`), and any
    ordinary door opens (`:254`), so a key/door puzzle (Melzar's Maze: nine one-way landings, one decoy door) is bypassable
    by every ladder/door the module did not know to claim - and nothing in the kit or guides looks for it. Suggest a
    QUEST-AUTHORING pitfall ("a quest area gated by keys or doors: claim or refuse every generic door/ladder inside it, and
    prove the room graph") and promoting `tools/quests100/dragonslayer/DsMazeGraphProbe.java` (walk components per plane +
    the module's claims + the generic owner's rules -> reachability per key set) into a kit helper, e.g.
    `k.expectNoRoute(fromTile, toTile, keysAllowed)`.
20. **Kit: no "through this door" helper; opened doors move.** The generic owner opens a door by spawning the open leaf on
    the neighbouring tile (`ObjectHandler.java:7325-7343`) for 60 s, so `k.object(1530, x, y, p)` stops finding it and a
    test that goes back through must check `Native950QuestReach.current(door)` first (my `through()` helper in the
    acceptance). Suggest `k.through(door, fromTile, toTile)`.
21. **Tooling: `q_compile` names the wrong out dir with `Q_OUT`** (`tools.sh:94` echoes `out/$name`, not the label) - it
    looks as if a mutation build overwrote the owner's classes. Also a `q_mutate <name> <label> <perl-subst>` wrapper
    (mutate, compile into `out/<label>`, restore, md5-check, run the acceptance) would make the Friction-14 mutation proofs
    one line each; this round used a scratch script doing exactly that.
22. **Kit counting again (Friction 14):** this round added about 370 checks and 58 real inputs of refusals (nine broken
    ladders, the locked door from both sides, a wrong door's round trip), yet the PASS line still reports "4 negative
    controls".
23. **Tooling: Git Bash `sed -i` drops the CRs of a CRLF file** (a one-word `s/../../` on this report rewrote every line;
    `q_check_eol` caught it, `perl -pi -e 's/\r?\n/\r\n/'` restored it). AGENT-BRIEF warns about "careless `sed -i`" but
    not that any `sed -i` does this here; suggest saying "never `sed -i` a CRLF file".

## Verification fixes (round 2)

| # | Finding (severity) | Outcome |
|---|---|---|
| 1 | The ghost and orange-key step can be skipped: ordinary doors (1530) and ladders (1752) connect the ghost room to the skeleton room (major) | **Fixed.** Reproduced: the verifier's `DsVrBypassProbe` routes 2 and 3 on the pre-fix module (built into a throwaway out dir) reach 2895,9586,2 with 0 orange keys, and `DsMazeGraphProbe` on it reports the ghost room reaching the skeleton room. The cause was the one the verifier named: only the outside 1752 was claimed. Every Ladder 1752 in the maze box (nine placements, each under a 1746 of the floor above; model 1183, not the working ladders' 1208) is now the broken ladder with the transcript's "The ladder is broken. You can't climb it." (`brokenLadder`, `mazeFloors`). Component map re-run (`DsMazeGraphProbe`, PASS): the ghost room reaches only the NW red room, the walkway, the north room and the south-west landing; the skeleton room is reached only through the second orange door. Acceptance (real walks, door and ladder clicks): the hall's landing ladder, routes 3 and 2 (the north room's and the landing's ladders; player stays on plane 1, stage/flags unchanged, items unchanged via `expectNoReward`), the skeleton room's east rooms (three ladders), and the Quick guide's two descent landings behind the player - all nine 1752 refused. Mutations `ladders1` and `ghostladders` make the acceptance FAIL (:150, :177) and the graph probe FAIL. |
| 2 | Any orange door leads to the next floor; the wiki says only one does (minor) | **Fixed.** Reproduced: route 4 on the pre-fix module reaches the skeleton room through the south (wrong) orange door; the graph probe shows all three wrong orange doors leading on (over the second floor's hub room into the northernmost door's corridor N, then the ordinary door 1530 at 2906,9592 into the right room M). That door is now locked from both sides ("This door is securely locked.", `lockedDoor`; Door 1530 pinned, 91 pins, `verifyMore` checks "Door"/"Open"). The choice (a locked door rather than invented ladder destinations) and its inferred wording are in Limitations 3 and 4. Graph probe: each red/orange/yellow door checked - only the Quick guide's door leads on; the wrong orange doors lead up to the hub and back down into the ghost room ("send them back"). Acceptance: route 4 with a spare key (setup) - wrong south door, ladder up, hub, down into the corridor, the locked door refused, up, down onto the landing, back in the ghost room with the stage unchanged; the locked door refused again from the right room. Mutation `lockeddoor` -> acceptance FAIL at :195, graph FAIL (3 wrong orange doors lead on). |

## Verification fixes (round 1)

| # | Finding (severity) | Outcome |
|---|---|---|
| 1, 9 | Melzar's Maze skipped through the outside trapdoor (critical, reported twice) | **Fixed.** Reproduced with `DsFixProbe` (walkway reach map; trapdoor reachable from the corridor in 6 steps) and by the acceptance under mutation `trapdoor` (below). The TRAPDOOR row is gone from `CLIMBS`; 25214 answers "That trapdoor can only be opened from below." and never moves the player. The partner ladder 25038 (reachable only from the corridor behind the zombie room's brown exit door, not from the chest room - so both verifiers' observations hold) now climbs up onto the walkway at 2899,9595, outside the maze. Acceptance: a keyless stage-3 player on the walkway tries the trapdoor, the broken ladder, ladders 1754 x2 and 2605, the NW red door and the exit door (all refused, player stays, no map part, `expectNoReward`); 25038 is refused from the chest room; the escape route (brown door -> 25038 -> walkway) and the trapdoor refused again from there. |
| 2, 11 | After the quest, no way back to Crandor without the passage; report called the wiki silent (major) | **Fixed.** REPAIRED_AGAIN is now legal at 8-10 (exclusive with SECRET_DOOR); the deck can be repaired again at 9/10, ship Ned sails, the voyage keeps stage 10 and DELIVERED; the passage can still be found from the lair side after the quest (Crandor trivia). Draynor Ned's post-quest conversation added (both branches); Klarense's "Hey, that's my ship!" only after the passage (the transcript's tcond). The report's Limitation 7 is replaced by the wiki conflict (Limitation 8) with both sources. Acceptance section I (staged completed row without the passage): Ned, Klarense, ship Ned, repair at 10 + relog, voyage (`expectNoReward`), passage found at stage 10. |
| 3, 12 | Negative controls trivial; acceptance passes with the bypass and with missing guards (major) | **Fixed.** Real out-of-order attempts through the router: Klarense's purchase, the Duke's shield branch and the Oracle's riddle before their briefing topics, Oziach at stage 3, the whole walkway set (row 1), items from a distance (row 10). **Mutation runs** (each applied to the module, compiled into a throwaway out dir, run, reverted; sources byte-identical afterwards by md5): `trapdoor` (old CLIMBS row + no refusal) -> FAIL at :126 "chat line 'That trapdoor can only be opened from below.' ..., got [You climb down the ladder.]"; `toldguards` (the verifier's mutant: TOLD_SHIP/TOLD_SHIELD removed from the Klarense/Duke claims and the buy/shield guards) -> FAIL at :108 "quest 4 at stage 3, got 4"; `mazekey` (no key check on the maze door) -> FAIL at :138 "'This door is securely locked.' ..., got [You use the key and the door opens.]"; `exacttile` (door sides only on the exact tiles, the old behaviour) -> FAIL at :144; `norepair10` (the old stage-8-only repair) -> FAIL at :359; `keephead` (no head removal) -> FAIL at :327 "backpack+worn+bank hold 0 x 11279, got 1". The PASS line still counts 4 `expectFails` (kit counting, Friction 14). |
| 4, 13 | Elvarg's head not removed at completion (minor) | **Fixed.** `discardHeads` removes every head from the backpack (inventory owner) and the bank after the completion commit, and at login once complete. Acceptance: `expectOwned(ELVARG_HEAD, 0)` after completion, and the owed-reward run completes with the head only in the bank (no "I have its head here.") and that head is gone. |
| 5 | Lair reveal claimed but absent (minor) | **Fixed.** Arriving at the lair's entry at stage 8 shows the box line "Elvarg moves forward." (the transcript's stage direction; no camera - reason in Limitation 1); the report now says exactly that. Acceptance: the box after the hole at stage 8, none after the quest. |
| 6 | Broken outside ladder 1752 lifted the player into the plane-1 void (minor) | **Fixed.** 1752 at 2896,9594 is claimed ("Ladder"/"Climb up" checked in `verifyMore`, pinned: 90 pins) and answers "The ladder is broken. You can't climb it."; acceptance: clicked from the walkway, the player stays on plane 0. |
| 7, 14 | Transcript lines missing/replaced (minor) | **Fixed:** (1) Oziach's post-completion menu ("Can I buy a rune platebody now, please?" -> Oziach's Armour / "Thank you." -> "Yer welcome.") once the scroll closes; (2) Klarense's washed-up opening from stage 8 on while the ship is damaged; (3) the post-quest Guildmaster's full-backpack refusal is now a chat line, marked as not from the transcript (Limitation 4), acceptance covers it and the "Of course! Here you go." hand-over; (4) Draynor Ned's post-quest lines. |
| 8 | Pre-rework maze creatures on the surface (minor) | **Fixed in the module** (hidden from every viewer, so inert for combat); acceptance: all 13 rows found in the live world and not drawn. The rows should still be deleted from `world-5-6-npcs-950.tsv` (Friction 8). |
| 10 | Item-on-door only from one exact tile (major) | **Fixed** (`sideOf`, Friction 12). Reproduced with `DsFixProbe` (the walk ends on 2897,9588 / 2912,9585 / 3049,9839) and mutation `exacttile`. Acceptance: the red key from 2900,9586, the maze key from 2914,9586 and the magic-door items from 3046,9838 (incl. the vetoed removal), all real item-on-object inputs. |
| 15 | Money-pouch payments skip the pouch gate, cannot split (minor) | **Fixed.** Ship and map piece are paid through `Native950TravelPayment.pay` (pouch first, then backpack coins, one transaction, `processMoneyPouch` gate; the map piece is added in the same commit). Acceptance: Wormbrain paid with 6,000 in the pouch + 4,000 in the backpack. |

## Time spent

About 3 hours (survey of the reworked maze and the quest's scenery ~1 h, module and conversations ~50 min, acceptance and
fixes ~1 h, regression gates and report ~20 min). Verification round 1: about 1.5 hours (walkway/door probe and fixes ~35 min,
post-quest access, head, menu, payment ~25 min, acceptance controls and six mutation runs ~20 min, gates and report ~10 min).
Verification round 2: about 1 hour (reproduction and the maze's room graph ~25 min, fix and acceptance routes ~15 min,
three mutation runs, gates and report ~20 min).
