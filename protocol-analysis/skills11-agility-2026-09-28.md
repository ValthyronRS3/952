# SKILLS11 - Agility report (branch q/agility, 28 Sep 2026)

Final commit: see the last line of `status/agility.md`. Worktree `temp/skills11/wt/agility`, baseline 9158f99.
Everything below was checked against the current RS3 wiki (raw wikitext in `temp/skills11/wiki/`, fetched 28 Sep 2026).

## 1. Implemented (with wiki source)

### Ape Atoll Agility Course (course 10) - wiki "Ape Atoll Agility Course"
- Six obstacles, rows in `resources/native950/agility-courses-skills11-950.tsv`: stepping stone 12568 (45), tropical tree
  12570 (45), monkeybars 12573 on plane 2 (45), skull slope 95626 (65), rope 12578 (105), tropical tree 12618 Climb-down
  (105) + lap bonus 205 = **615** per ordered lap.
- 48 Agility, **not boostable**; boosted-below-48 message "This is a seriously difficult course. Potions won't help you get
  around!" (wiki Trivia). Worn **ninja monkey greegree (4025) or small (4024)** required: "Only the stealthy and agile monkey
  can use this!" (Trivia). Monkey Madness gate coded (`questGateOpen`, key 73) - inactive because the quest is not native.
- Failures until 70 ("Players will stop failing the obstacles at level 70"): tree fall -> start bank, monkey bars/rope ->
  tropical-tree island, skull slope -> slide back (retry), lap cleared on a fall (wiki obstacle table).

### Werewolf Agility Course (course 11) - wiki "Werewolf Agility Course"
- 5 stepping stones x 18, 3 hurdle rows x 27 (three hurdle pieces per row), pipe 22 (three pipes), skull slope 35 (three
  placements), deathslide 258 (three zip-line objects) = **486**; Agility Trainer (NPC 1664, Give-Stick) **264** = **750**.
- The Agility Boss throws a stick (item 4179) when the first stone is jumped: a player-owned native ground item in the room
  after the pipes that disappears after 90 s ("After 90 seconds ... it will disappear"); one stick at a time.
- Deathslide is the only failable obstacle; never fails at 80 Agility + 80 Strength + <= 2 kg (wiki, Mod Ash); a fall pays
  180/160/140 (wiki note); no headgear except nimble headwear (wiki Strategies).
- Entrance: the trapdoor's Open stays object navigation (5131 -> 5132); the opened trapdoor's **Climb-down** is an Agility
  row carrying the ring of charos rule (4202/6465), coded but inactive until Creature of Fenkenstrain (key 26) is native
  (the table row exists, the class has not landed).

### Agility Pyramid (course 12) - wiki "Agility Pyramid" #Obstacles/#Course/#Reward
- 43 rows over the five levels (planes 1-3 of the pyramid and the upper pyramid stored at 3040,4693 planes 2-3):
  low walls 11, ledges 55, planks 57, gap cross 57, gap jump 25, stairs 0, climbing rocks 0, doorway 700; the five
  **stone blocks (18)** and two **pyramid blocks (0)** are floor triggers (`Native950AgilitySkills11.BLOCKS`).
  Level totals 271 / 248 / 148 / 90 / 743 = **1,500** per ascent (asserted end-to-end in the acceptance).
- Falls: stone block roll-down 60 LP, low wall slip 40 LP (stay), ledge/plank fall 100 LP, gaps 80 LP, pyramid block 80 LP;
  falls drop the player to the level below.
- Climbing rocks give one **pyramid top** (6970) per ascent; "You find nothing at the top of the pyramid." until the player
  leaves through the doorway; the doorway records the ascent as a lap.
- **Simon Templeton** (3123, Talk-to) pays **1,000 coins** per top.

### Brimhaven Agility Arena (course 13) - wiki "Brimhaven Agility Arena", "Agility Arena Ticket Exchange"
- **Cap'n Izzy No-Beard** (437, Pay): 200 coins admits one trip down the ladder (3617 Climb-Down is an Agility row);
  Rocking Out free entry coded (key 139), inactive (quest not native).
- 63 clickable obstacle rows between the 25 platforms at wiki XP/level: low wall 8, rope swing 20, log balance 12,
  balancing ledge 16, plank 6, pillar 18, monkey bars 14, balancing rope 10, hand holds 22 (level 20).
- Planks: lanes whose far plank is the cracked variant (3570/3571) always break (the map holds 6 unsafe lane-rows,
  matching "occasionally two of the three planks are safe").
- 14 walk-over hazard corridors: floor spikes 24 (20), pressure pads 26 (20), blades 0, spinning blades 28 (40), darts
  30 (40, fail lowers Agility by 2); a fail throws the player back to the platform they came from with at least 20 LP
  damage; the Agility cape does not save the blade.
- 24 ticket dispensers: one active per 59-second window (hint arrow sent on the active one), first tag starts a run
  ("You get tickets by tagging more than one pillar in a row. Tag the next pillar!"), the next active dispenser tagged
  inside its window gives an **Agility Arena ticket** (2996); Karamja gloves 4 25% double tickets; Karamja gloves 2/3/4
  +10% obstacle and ticket XP.
- **Pirate Jackie the Fruit** (1055, Trade): 1/10/100/1,000 tickets -> 240/2,480/28,000/320,000 Agility XP
  (264/2,728/30,800/352,000 with Karamja gloves 2+), toadflax 1, wergali 5, snapdragon 10, pirate hook (left) 800.

### Shortcut census - wiki "Shortcuts" (List of current shortcuts) + each obstacle's infobox
78 new crossing rows (`resources/native950/agility-shortcuts-skills11-950.tsv`), 29 wiki shortcuts newly covered:
Brimhaven Dungeon stepping stones (12, 7.5), Edgeville Dungeon stepping stones (15, 20), Watchtower trellis (18, 1),
Brimhaven Dungeon entrance pipe (22, 8.5), Eagles' Peak rocks (25, 1), Oo'glog rock passage (29), Shilo Village stepping
stone (32, 1.5), Tree Gnome Stronghold tree (37), Trollheim easy/medium/advanced/hard cliffsides (41/43/44/47, 8 each - the
wiki pages give distinct ids 9303-9306, which resolves the fourth-pass ambiguity), Dwarven Mine crevice (42), Fremennik Slayer
Dungeon crevice (43), Tirannwn log balances (45, both logs), Yanille Agility dungeon pipe (49, 7.5), Taverley stepping stones
(52), Ectofuntus weathered wall (58, Jump-down 9308 and Jump-up 9307), Yanille dungeon pile of rubble (67, 5.5, both caves),
Asgarnian Ice Dungeon crumbling wall (72), Polypore Dungeon gaps (73), Shilo Village tunnel (74), Kuradal's Dungeon low walls
(86, 6) and gap (90, 6), Port Phasmatys low wall (92), and the mithril-grapple shortcuts River Lum strong trees (8/37 Ranged/
19 Strength), Obelisk of Water grapple column (36/39/22, 15 XP), Yanille wall (39/21/38, grapple up + jump down), Karamja
strong trees (53/42/21); grapple rule: enhanced grappling hook, or a mithril grapple (9419/34368) with a crossbow equipped.
Also the two end logs (9322/9324) of the existing Fremennik log balance.
**Coverage**: the wiki table has 76 rows; 48 are now native (16 fourth-pass shortcuts + stiles, Gnome river stile and GE
tunnel from worldnav + 29 new), 28 are not (section 6).

### Agile legs / agile top - wiki "Agile legs", "Agile top", "Gunnjorn"
- Perfect laps (no failed obstacle in the lap) of the advanced Gnome / advanced Barbarian courses are counted separately;
  at 250 the wiki message ("You've completed 250 perfect laps! Speak to a gnome trainer for your reward." / "... Speak to
  Gunnjorn to collect your reward.") is sent. Gnome trainer (162) / **Gunnjorn (607, now spawned at 2540,3548)** "Can I
  talk about rewards?" gives the legs (14938) / top (14936), or the wiki's "There's no reward for you just yet. Your lap
  count is only N. It's 250 successful laps or no reward."; free to reclaim when lost.

### Experience modifiers - wiki "Nimble outfit", "Brawling gloves (Agility)", "Agility" #Useful equipment
- Nimble outfit +1% per piece, +6% for all five (silverhawk boots count as the boots); brawling gloves (Agility) x1.5,
  multiplicative, 439 uses then the gloves crumble. Applied to every native Agility course/shortcut award
  (`Native950AgilityBoosts.award`, also the basic Gnome course and the Hefin light creature).

### Resting - wiki "Energy"
- Run orb **Toggle Rest** (950 cache 1465:15 ops ["Toggle Run","Toggle Rest"], op 2) starts `Native950AgilityRest`:
  `Player.isResting()` true (varp 463 = 3), rest recovery rate already in `Native950RunEnergy` (0:35 -> 0:15).
- Engine fix: `Player.restoreRunEnergy` capped recovery at 1% per tick, so resting (4%/tick at 99) and walking at high
  levels ran slower than the wiki; now a `while` loop. Acceptance: 40% in 10 ticks resting vs 11% standing at 99.

## 2. Ids / values used (all checked by name in dumps/*.txt, cache 2721)
Items: 4024/4025 ninja monkey greegrees, 4179 Stick, 6970 Pyramid top, 4202/6465 Ring of charos (a), 14936/14938 agile
top/legs, 36890-36894 nimble, 30920-30924 silverhawk boots, 13849 brawling gloves (Agility), 2996 Agility Arena ticket,
2997 Pirate hook (left), 2998 toadflax, 14854 wergali, 3000 snapdragon, 11138/11140/19754/42474-42476 Karamja gloves 2-4,
9419/34368 mithril grapple, 42453 enhanced grappling hook, 9174 bronze crossbow (test only).
NPCs: 162 Gnome trainer, 607 Gunnjorn, 1661 Agility Boss, 1664 Agility Trainer [Give-Stick], 3123 Simon Templeton,
437 Cap'n Izzy No-Beard [Pay], 1055 Pirate Jackie the Fruit [Trade].
Objects: every row's id/x/y/plane/type/rotation is in the two TSV files; found with `tools/agility/skills11/S11ShortcutScan`,
`S11Maps`, `S11Objects` against the 2721 map.

## 3. Shared-file insertions (all marked `// SKILLS11 agility:`)
- `Native950Interactions.java` (+3 lines): `Native950AgilitySkills11.tick(player)` in afterMovement; NPC claim
  `|| Native950AgilitySkills11.handlesNpc(npc,option)` in npcSkill; one dispatch line before `Native950NpcAnswers`.
- `Native950ActionRouter.java` (1 line): run orb op 2 -> `Native950AgilityRest.toggle`.
- `Player.java` (1 line): `if` -> `while` in `restoreRunEnergy`.
- `Native950SkillProgress.java` (2 lines): agility block writes `Native950AgilityProgress.encodedSlots(...)` slots (9 unless a
  new slot is non-zero, so legacy saves stay byte-identical; decode already accepted up to 32 slots).
- `Native950DevelopmentCommands.java` (+4 lines): `;;nxt apeatoll | werewolf | pyramid | brimhaven` (help text not edited).
- `data/npcs/spawns.json`: 3 rows appended (607 @2540,3548; 1664 @3528,9867; 1661 @3537,9872).
- `tests/modern947/Native950ActionRouterTest.java`: run orb op 2 is now Toggle Rest (accepted, rests, no 910 call).
- Agility-owned files edited: Native950Agility, Native950AgilityCourses, Native950AgilityFailure (modes PASS_REDUCED=7,
  FALL=8), Native950AgilityProgress (SLOTS 9 -> 16), Native950AgilityFourthPassAcceptance (grapple for the new rows),
  tests Native950AgilityCoursesTest (skips the SKILLS11 shortcut rows). New: Native950AgilitySkills11, Native950AgilityArena,
  Native950AgilityBoosts, Native950AgilityRest, Native950AgilitySkills11Acceptance, tests Native950AgilitySkills11TablesTest,
  the two TSVs, tools/agility/skills11/*.
- Save tags: **no FeatureState tag used** (130-134 untouched). The lap-counter block gained slots 10-12 (course laps),
  13/14 (perfect advanced laps), 15 (brawling glove uses) - backward compatible both ways.
- No shared acceptance counters changed.

## 4. Tests and results
- `Native950AgilitySkills11Acceptance` **PASS** (encrypted clicks, real ticks, route finder): 78 new shortcut crossings at wiki
  XP + level gate + grapple refusals; Ape Atoll 615, unboostable 48, greegree, waterfall fall; Werewolf 486 + 264 = 750,
  stick drop/take/give, headgear rule, 180/160/140 fall, 80/80/2kg rule; Pyramid 1,500 ascent incl. 5 stone blocks, top,
  Simon 1,000, one top per ascent, ledge fall to the level below; Brimhaven fee, 56 safe crossings (796 XP), cracked plank,
  floor spikes 24/level 20 push-back, dispensers first tag/ticket/no double tag, exchange 240/264; agile legs after a routed
  250th perfect advanced Gnome lap; nimble 6% / brawling 50%; Toggle Rest recovery. Fails on master (nothing exists there).
- `Native950AgilityFourthPassAcceptance` **PASS** (now drives 87 shortcut objects / 124 directions), `Native950AgilityAcceptance`
  **PASS**, `Native950VitalsAcceptance` PASS, `Native950WorldSpawnsAcceptance` PASS, `Native950DiagnosticSpawnsAcceptance`
  PASS, `Native950QImpCatcherAcceptance` (run orb) PASS, `Native950DndAcceptance` (Pit lap hook) PASS,
  `Native950ArchaeologyPass2Acceptance` PASS. `Native950NavigationAcceptance` and `Native950ObjectDestinationsAcceptance` FAIL
  with exactly the baseline (known-failing) messages.
- JUnit gate against `out/agility-full`: **OK 3197 tests** (baseline 3187 + 10 new in Native950AgilitySkills11TablesTest).
- `q_check_eol agility`: 0 rewritten files.

## 5. Approximations (wiki silent) - marked `APPROX` in code
1. Failure curves: Ape Atoll ramp 75% at 48 -> 100% at 70 (70 is wiki); Werewolf deathslide ramp 60 -> 80 capped at 97%
   unless the wiki's 80/80/2 kg rule holds; Pyramid ramp 30 -> 75 (no published no-fail level); Brimhaven obstacles map the
   wiki's words (very low .. high) to 95/90/85/80/75/70% at the obstacle level rising to 100% at 99.
2. Damage: Ape Atoll falls use the engine pit formula floor(lp/7.75)+8; deathslide fall 30% of current LP ("over 300" on the
   wiki); arena 10% of current LP, minimum 20 (the minimum is wiki).
3. Deathslide fall XP 180/160/140 drawn evenly (the wiki does not give odds; it depends on where the player falls).
4. Fall landing tiles (Ape Atoll start bank 2757,2746; pyramid "level below" = that level's arrival tile).
5. Level-2 pyramid stone block trigger tile (no block scenery on that level in this map).
6. Active arena dispenser order: a fixed pseudo-random sequence that never repeats the previous pillar.
7. Arena hazards are position triggers; blade/pad timing cycles are not animated (blade: 100% when running, 50% walking).
8. Ticket exchange awards the lamp XP directly: the "(Agility Arena)" lamp items are not in the 2721 cache.
9. Animations for new rows reuse pinned/legacy sequences (828, 741, 751, 2586, 3378, 4853, rest 5713/5748) - not visually
   verified in the 950 client; the Ape Atoll monkey appearance is not applied (no server path writes the NPC morph).
10. Pyramid "top taken" and werewolf stick/lap state are transient (a relog can re-offer a top).
11. Brawling glove uses are per player (lap-counter slot 15), not per glove item.
12. Wiki conflicts: Edgeville Dungeon stepping stones 20 XP (Shortcuts table) vs 7.5 (object page); Shilo stepping stone 1.5
    vs 1.3; grapple column 15 vs 0 - the Shortcuts table value is used (same rule as the fourth pass).

## 6. Still missing vs the wiki (and why)
- Shortcuts not built (28 table rows): Lumbridge Swamp Caves / Mos Le'Harmless stones (level-less, not agility-gated),
  Falador wall grapple (17051/17052 not found near the wiki spot), Exiled Kalphite Hive tunnel (varbit object), Draynor
  railing 130321, Edgeville-Varrock sewer pipe 29370 and Turtles crumbling wall 19024 (not found at the wiki coordinates in
  this map), Catherby grapple rocks (landing tile unclear), Agility Pyramid cliff rope (no id), Zanaris jutting walls 46/66
  (which placement is which level is not stated), Grotworm Lair, Lava moat, Kalphite Hive tunnels 55/79 (which tunnel is
  which), GWD boulder (its Squeeze past is option 2; the course engine routes option 1 only) and GWD handholds/rocky wall,
  Monastery of Ascension 60/70/80/90, Trollheim-Wilderness cliffside, Observatory plant (varbit object), Paterdomus broken
  Saradomin statue (both sides blocked in the collision map), Poison Waste rock, Dorgesh-Kaan pylon, Gemstone cavern crevice.
- Penguin Agility Course: only the first stepping stones / snow jumps are placed in the 2721 map (21121-21124 stones carry
  no option; no icicles/ice objects) - not buildable. Dorgesh-Kaan course (Death to the Dorgeshuun, light source, cogs/levers)
  and Bandos course (quest instance): not built.
- Werewolf Skullball, Gnome Ball, serenity posts, clockwork suits, Hefin velocity/Voice of Seren: not built.
- Hidey-holes for grapples, Collector's insignia, Silverhawk feathers, Toadflax incense, Infernal Puzzle Box glove bonus,
  musicians (Listen-to), Menaphos reputation for pyramid tops, the pyramid "leave without the top" warning: not built.
- Pins: the new object/sequence ids were not added to `agility-fourthpass-950.properties` (cache drift is caught by the
  acceptances' shape/option checks instead).

## 7. Live checks for the user (dev commands)
- `;;nxt apeatoll` then `;;item 4025` and wield it; `;;nxt level 16 48`: run the six obstacles, expect 615 per lap.
- `;;nxt werewolf` (level 60): Open + Climb-down the trapdoor, jump the stones (a stick is thrown into the room past the
  pipes), take it, finish with the deathslide (no helmet), Give-Stick to the Agility Trainer: 750 per lap.
- `;;nxt pyramid` (level 30): climb to the top, take the pyramid top, leave by the doorway (700), Talk-to Simon Templeton
  for 1,000 coins.
- `;;nxt brimhaven` with 200 coins: Pay Cap'n Izzy, Climb-Down, follow the arrow, tag two consecutive pillars for a ticket,
  Trade with Pirate Jackie outside.
- Right-click the run orb -> Toggle Rest: energy should refill in ~15 s at 99 Agility.
- Check the new animations visually (section 5 item 9).
