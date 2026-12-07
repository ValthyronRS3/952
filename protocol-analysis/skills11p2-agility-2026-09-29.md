<!-- skills11p2 agility report, 29 Sep 2026 -->
# SKILLS11 PASS 2 - Agility (29 Sep 2026)

Branch q2/agility, head eb4fed1, in temp/skills11p2. The baseline is f15ca7d, which equals the live Valthyron952 tree including
pass 1. The branch was merged into temp/skills11p2/repo master and synced to Valthyron952. It was not deployed.
Pass overview: protocol-analysis/skills11p2-pass-2026-09-29.md.

## Coordinator review and merge notes
- Verdict: ACCEPTED. I checked the Dorgesh-Kaan course against the wiki (Dorgesh-Kaan Agility Course), and it matches:
  - 380 Agility XP per route traversal.
  - Delivery XP of 4,740, 1,142, or 2,370 + 571, depending on routes.
  - 5,500 XP per Agility-route lap.
- Merge: the spawns.json row (Turgall 5779) was unioned. The per-line EOL of Native950Agility and Native950AgilityCourses was
  repaired, with no content change.
- Native950AgilityProgress.SLOTS is a compile-time constant that is inlined into other classes. The merged gate therefore ran on
  a full compile (q_base).
- Merged gate: JUnit OK 3,338 tests in 367 suites (baseline 3,260 / 355); acceptance 305/349 - the 44 failures are all on the baseline known-failing list with identical first errors, Native950CursePrayerAcceptance now passes (off the list), and all 22 Native950<Skill>Skills11/Skills11P2 acceptances pass (master 6a75cd4).

---

# SKILLS11 PASS 2 - Agility report (branch q2/agility, 29 Sep 2026)

Worktree `temp/skills11p2/wt/agility`, base master f15ca7d, final commit: last line of `status/agility.md`.
All values were checked against the current RS3 wiki (raw wikitext re-fetched 29 Sep 2026 into `temp/skills11p2/wiki`).
Every new id was checked by name in `dumps/*.txt` (cache 2721) and SHA-256 pinned in `agility-fourthpass-950.properties`.

## 1. Pass-1 follow-ups (P1)

### 1.1 Pins (brief item 1) - DONE b6ce331 (+ later commits)
Pass 1 added 96 object/sequence/bas/item/NPC ids without pins. `tools/agility/skills11p2/P2Pins.java` scans every
`agility-*.tsv` (object, render, animation, varbit child) plus the ids the pass-1 classes use (items 4024/4025/4179/6970/
4202/6465/14936/14938/2996-3000/14854/13849/9419/34368/42453, NPCs 162/607/1661/1664/3123/437/1055, sequences 5713/5748,
objects 3608/3581/5131) and prints the missing pins; every name was verified in the dumps. Pass-2 ids were pinned the same
way (58 more: pass-2 shortcut objects and varbits 9547, Dorgesh-Kaan objects/NPC/items, serenity post, musician, toys).
`Native950Agility.verifyCacheBindings` now verifies all of them; the acceptance samples 23.

### 1.2 The three pass-1 wiki conflicts - re-decided (d610751)
Revision history checked with the wiki API: in all three cases the obstacle's own "Agility info" infobox was corrected
AFTER the value the "Shortcuts" table still shows, so the infobox wins:
| obstacle | Shortcuts table | infobox (newer) | used now |
|---|---|---|---|
| Stepping Stone (Edgeville Dungeon) 127964/127966 | 20 (unchanged in every revision since at least Dec 2024) | 7.5 (corrected 20 -> 7.5 on 6 Nov 2024; DropLog-backed page) | **7.5** |
| Stepping stone (Shilo Village) 10536 | 1.5 (since 2021) | 1.3 (edited 14 Oct 2025) | **1.3** |
| Grapple column 251 | 15 (since 2021) | 0 (edited 25 Feb 2024) | **0** |
Same rule applied to the new rows: Cliffside (Trollheim/Wilderness) infobox 8 XP (Oct 2022) vs table 0 -> 8; Wall (Falador)
jump-down level 4 (infobox `level2`).

### 1.3 Value re-check (20+ values, fresh pages) - all pass-1 values still match
Ape Atoll 45/45/45/65/105/105 + 205 = 615, level 48 unboostable, no fails from 70; Werewolf 5x18, 3x27, 22, 35, 258 (fall
180/160/140), stick 264 = 750; Agility Arena Ticket Exchange 240/2,480/28,000/320,000 (264/2,728/30,800/352,000 with Karamja
gloves); arena fee 200; agile top/legs 250 perfect laps and the Gunnjorn message; nimble +1%/piece, +6% set; brawling gloves
x1.5, 439 uses; Energy rest 0:35 -> 0:15, musician 0:25 -> 0:15, walking 1:15 -> 0:55. New gaps found and handled below:
Simon Templeton pays 10,000 with the elite Desert achievements and 200 Menaphos reputation; the "leave without the top"
warning (Agility Pyramid #Update history).

## 2. Shortcut census remainder (brief item 3) - 6baae6e
`resources/native950/agility-shortcuts-skills11p2-950.tsv` (57 routed crossings, 44 object placements), found with
`P2Find` (every placement of the wiki infobox ids anywhere in the 950 map), `S11ShortcutScan` and `S11Maps`:
| wiki row | object(s) @ tile | level / XP |
|---|---|---|
| Wall (Falador) grapple + jump | 213 @3006,3395 / 214 @3005,3392 (Grapple, Ranged 19, Strength 37), 17051/17052 plane 1 (Jump) | 11 / 0, jump 4 / 0 |
| Rocks (Catherby) grapple, one way east Catherby -> Taverley | 17042 @2869,3429 from 2862,3428 (Ranged 35, Strength 35; Fishing Contest gate coded) | 32 / 0 |
| Stepping stone (Lumbridge Swamp Caves) | 78599 @3221,9554, 78597 @3206,9572 | none (1) / 3 |
| Stepping stone (Mos Le'Harmless) | 112526 @3713,2970 [Cross] | none (1) / 0 |
| Draynor Manor railing (table row; the linked "Broken railing" page is the Daemonheim object) | 37703 @3083,3353 [Squeeze-through] | 28 / 0 |
| Jutting wall (Zanaris) west / east | 12127 @2400,4403 (46), @2408,4395 and @2415,4402 (66) - "The eastern shortcuts requires 66" | 46 / 10, 66 / 10 |
| Lava moat (Red Dragon Isle) | 73657 @3194,3800 | 54 / 0 |
| Tunnel (Kalphite Hive) 55 / 79 | 20419 @3427,9504 / 20420 @3434,9495 (wiki map groups 55/79) | 55 / 0, 79 / 0 |
| Boulder (God Wars Dungeon) - **option 2** [Lift, Squeeze past] | 35390 @2907,3709 | 60 / 0 |
| Rocky handholds (GWD/Wilderness) | 26323/26324 @2928,3758/2927,3760, 26328/26327 @2943,3768/2949,3767 (Troll Stronghold gate coded) | 60 / 0 |
| Shortcut (Monastery of Ascension) 60/70/80/90 | 84715 plane 1: 1065/1067,652; 1096,626/628; 1131/1136,611; 1150/1152,688-690 and 1177-1179,652/654 | 60/10, 70/15, 80/20, 90/25 |
| Cliffside (Trollheim/Wilderness), one way | 34889 @2931,3680 then 34878 @2951,3681 (Troll Stronghold started, coded) | 64 / 8 (first climb) |
| Plant (shortcut), Observatory | 615 @2438,3200, varbit 9547 published as child 617 [Squeeze-past] (Prisoner of Glouphrie started, coded) | 64 / 0 |
| Broken Saradomin statue (Paterdomus) | 102085 @3426,3480, 3422,3480 <-> 3436,3480; **Priest in Peril is native: eastbound enforced** | 65 / 0 |
| Crevice (Gemstone cavern) | 106643 @2975,8979 <-> 106644 @3006,9009 | 94 / 0 |
| Pylon (Dorgesh-Kaan) | built as the Dorgesh-Kaan grapple route (section 3) | 80 (+80 R/S) / 18 |
Found **already native elsewhere** (not duplicated): Tunnel (Exiled Kalphite Hive) + rubble = `Native950BKalphiteKing`;
Shortcut (Grotworm Lair) = `Native950BQueenBlackDragon` (same landing tiles my probe found); Rocky wall (GWD) and the
boulder's Lift = `Native950BSysGwd1Dungeon`.
**Coverage: 72 of the wiki's 76 table rows are now native** (pass 1: 48).

**Option-N routing (brief item 3)**: `Native950AgilityCourses.handles(o, option)` matches a row against the label of the
clicked option on the drawn definition, `select` accepts any option, `Native950Agility.handles` claims option > 1 rows. The GWD
boulder's Squeeze past (option 2, opcode 48) now runs through the Agility engine; the boss module keeps Lift (one marked
edit, section 7).

## 3. Dorgesh-Kaan Agility Course (brief item 4) - 86d3745
Wiki "Dorgesh-Kaan Agility Course", "Turgall", "Pylon (Dorgesh-Kaan Agility Course)". Course 17, rows in
`agility-dorgeshkaan-skills11p2-950.tsv`, logic in `Native950AgilityDorgeshKaan`:
- 80 Agility; Death to the Dorgeshuun (key 28) gate coded, open (not native).
- Agility Course Route, 8 obstacles each way on plane 3: walk-across cable 60, swing cable 50, swing-across ladder 60, swing
  cable 50, squeeze-past jutting wall 20, squeeze-through tunnel 20, walk-across cable 60, swing-across ladder 60 = **380**.
- Ranged Grapple Route: pylons 22664 x3, **18 Agility out / 36 back + 18 Ranged + 18 Strength each**; 80 Ranged/Strength,
  crossbow + mithril grapple or enhanced grappling hook; mithril grapple breaks 1/25 (Mod Ash quote on the page).
- Turgall (NPC 5779, spawned at the wiki NPC-map tile 2741,5241 plane 2; Talk to / Help) gives the spanner (10975) and
  requests one heavy part (power box 10993 / lever 10991 / cog 10983, boiler 22635) and one delicate part (capacitor 10989 /
  fuse 10985 / meter 10987, console 22634) from the south-west generator; a request stays until delivered (lap slots 18/19).
- Heavy parts must return by the Agility route, delicate by grapple (refused otherwise). Delivery: **4,740 Agility** (Agility
  both ways), **1,142 Ranged** (grapple both ways), **2,370 Agility + 571 Ranged** mixed. Agility lap = 380 + 380 + 4,740 =
  **5,500**; grapple lap = 162 Agility, **1,250 Ranged**, 108 Strength (wiki totals, asserted end-to-end).
- Cable/ladder falls drop to the lower level for 100 LP and destroy a carried part.
- Stairs 22608/22609/22650/22651 are course rows (no XP) linking Turgall's room and the generator to the course.

## 4. Activities and details (P2)
- **Musicians** (Energy #Musicians) - 8ac76e3: every "Musician" NPC's "Listen to"/"Listen-to" starts the rest action with the
  musician flag; `Player.restoreRunEnergy` passes it to `Native950RunEnergy` (25 s at level 1 -> 15 s at 99). Asserted: 24%
  vs 17% resting in 10 ticks at level 1.
- **Serenity posts** (Serenity posts; Agility #Serenity posts) - 8ac76e3: 6 posts 93115 (plane 1), 75 Agility, Plague's End
  (204) gate coded; poses Bow/Crane/Lotus/Ward; **9.9 (level 75) - 19.3 (99) XP every 2 ticks when matching Lady Hefin, a tenth
  otherwise**, base level. Pose chosen from the chat menu (click the post again to change).
- **Toy mouse / clockwork suit** (Toy mouse, Clockwork suit) - aa5a31c: Wind/Release (7767 -> 7769, 10595 -> 10596), released
  NPC 3597 / 5446 [Pick-up]; mouse **3 XP** (chart 60/250), suit **12.5 XP at level 30, paid even on a failed catch**
  (chart 180/250).
- **Silverhawk feathers** (Silverhawk feathers, Silverhawk boots #Mechanics) - aa5a31c: Charge boots (1 feather = 1 charge, max
  1,000); a minute of running in the boots spends a charge for floor(10% of a small XP lamp) (121 at level 50).
- **Collector's insignia** (#Effects) - dcf9103: +10% (charged) / +5% (uncharged) on lap bonuses of every native course (incl.
  the basic Gnome 65), 0.5% charge per activation (200 activations). Ape Atoll lap with it: 410 + 225.5.
- **Agility Pyramid** - dcf9103: the doorway warns once when leaving an ascent without the top ("A warning will now appear
  when attempting to leave ... without claiming the Pyramid top reward"); Simon pays 10,000 per top when the elite Desert
  achievements predicate is true (no native achievement diaries: stays 1,000).
- **Agility cape** (Agility cape, Agility master cape) - 24169c2: Cap'n Izzy No-Beard "Talk to" sells cape + hood for
  **99,000 (92,000 with a ring of charos (a) 6465 or (a)(i) 15016)** at 99 (trimmed cape 9772 with more than one 99) and the
  **master cape 31277 for 120,000** (cache requirement = virtual 120). The perk already existed (`Native950SkillcapePerks`).
- Dev commands: `;;nxt dorgeshkaan`, `;;nxt serenity`.

## 5. P3
- **Penguin Agility Course - pass-1 finding corrected**: the course IS in the 2721 map, on plane 1: gate 21172 @2652,4039,
  stepping stones 21126-21133 [Jump] @2631-2635,4057-4065, ice 21148-21156 [Cross] @2664-2666,4069-4077, icicles 21134
  [Tread-softly] @2644-2662,4079-4084 (pass 1 only looked at plane 0). Not built this pass (brief: re-verify only); needs the
  clockwork suit worn + Cold War gate; 900 XP per lap (wiki).
- **Bandos's Throne Room Agility Course**: its scenery is in the map (statues 42586/42588/42589/42591, ledge 42609 @2343,4250,
  spear 42623 @2349,4242, throne 42610 @2349,4241 plane 1; a second partial copy at y 4267-4283) but its entrances (Bandos
  throne room sphere, strange box after The Chosen Commander) are not native - not built.

## 6. Still missing vs the wiki (honest list)
- Shortcut rows (4 of 76): Pipe (Edgeville Dungeon/Varrock Sewers) 29370 (no placement anywhere in the 2721 map); Rope
  (Agility Pyramid) (no wiki page/id); Crumbling wall (Turtles) 19024 @2283,11455 (placed, but the collision map shows no
  separation to cross); Rock (Poison Waste) (a field of varbit rocks 91972-91975, not built).
- **Werewolf Skullball** not built: the 30 goal objects (5146/5147/5148, ten 3-tile goals at 3554-3576, 9863-9912) and the
  NPCs (Skullball 1659 [Tap, Kick, Shoot, Show-Goal], Skullball Boss 1660, Trainer 1662) exist, but the 11th/final goal and the
  ball-spawn holes could not be placed from the wiki. **Gnome Ball** not built (gnome baller AI). Manual Auto-cycle not checked.
- Toadflax incense sticks: the wiki effect (12.5% per stack, max 50% chance to avoid an Agility failure) needs the incense
  "Light/Overload" buff system, which does not exist natively (Firemaking only makes the sticks) - not built.
- Menaphos reputation (200 per pyramid top), elite Desert achievements, Voice of Seren/Hefin velocity, the Infernal Puzzle Box
  glove bonus, grapple hidey-holes, Dorgesh-Kaan darkness insects, retro-cape toggle: no native system - not built.
- Silverhawk boots skilling/ultimate-ability drains; insignia recharges.

## 7. Shared-file insertions (all marked `// SKILLS11P2 agility:`)
- `Native950Interactions.java` (+1 line): backpack option hook `Native950AgilityToys.handlesItem/item` before the
  "special item menu" rejection.
- `Player.java` (1 line changed): `restoreRunEnergy` passes `Native950AgilityRest.listening(this)` instead of `false`.
- `Native950BSysGwd1Dungeon.java` (1 inline condition): the boulder's option 2 is claimed only when
  `!Native950Agility.handles(o,2)`, so Squeeze past goes to the Agility row; Lift unchanged.
- `Native950DevelopmentCommands.java` (+2 lines): `dorgeshkaan`, `serenity` teleports.
- `data/npcs/spawns.json`: 1 row appended (Turgall 5779 @2741,5241,2).
- Agility-owned files edited: Native950Agility (option-N claim, generator/serenity dispatch, insignia on the Gnome lap),
  Native950AgilityCourses (handles(o,option), new tables, DORGESH_KAAN course, insignia on lap bonus, plant varbit publish),
  Native950AgilitySkills11 (P2/DK/musician/toy/cape dispatch, grapple levels, pyramid warning, Simon price),
  Native950AgilityProgress (SLOTS 16 -> 24), Native950AgilityRest (musicians), Native950AgilityFourthPassAcceptance (skips
  the pass-2 rows, driven by the P2 acceptance), tests Native950AgilityCoursesTest (skips pass-2 rows) and
  Native950AgilitySkills11TablesTest (conflict values; SLOTS 24).
- New: Native950AgilitySkills11P2, Native950AgilityDorgeshKaan, Native950AgilitySerenity, Native950AgilityToys,
  Native950AgilityCape, Native950AgilitySkills11P2Acceptance, tests/modern947/Native950AgilitySkills11P2Test, the two TSVs,
  tools/agility/skills11p2/*.
- Save format: **no FeatureState tag used** (130-134 untouched). The lap-counter block (SkillProgress v5 agility field, up to 32
  slots) grew 16 -> 24 slots: 17 Dorgesh-Kaan deliveries, 18/19 Turgall's requests, 20 silverhawk charges, 21 insignia
  activations (16, 22, 23 spare). Saves that use none of them are byte-identical; old saves decode with zeros.
- No shared acceptance counters changed.

## 8. Tests and results (final build `out/agility-full`)
- `Native950AgilitySkills11P2Acceptance` **PASS** (encrypted clicks, real ticks, route finder; fails on master - none of the
  rows/classes exist): 23 pins; conflicts 7.5 / 1.3 / 0 driven; all 57 pass-2 crossings at wiki level/XP (470 XP), 2 on
  option 2 (GWD boulder), Priest in Peril refusal then crossing, level-93 refusal at the 94 crevice; Dorgesh-Kaan Agility lap
  5,500 and grapple lap 162 A / 1,250 R / 108 S walked with the route finder (no relocation), heavy part refused on the
  grapple, fall to plane 0 for 100 LP with the part destroyed, grapple break, level 79 refused; musicians 24% vs rest 17%;
  serenity 9.9/0.99 per 2 ticks at 75, 19.3 at 99, level 74 refused; toy mouse 3, clockwork suit 12.5 (failed and successful
  catch, level 29 refused); silverhawk charge + running drain; insignia Ape Atoll lap 635.5; pyramid warning; Agility cape
  99,000 / 92,000 with charos (a), level 98 refused.
- `Native950AgilitySkills11Acceptance` PASS, `Native950AgilityAcceptance` PASS, `Native950AgilityFourthPassAcceptance` PASS
  (46 pre-pass-2 shortcut crossings).
- `q_check_eol agility`: 0 rewritten files.

## 9. Final gate (commit eb4fed1, out/agility-full)
- `q_compile_full agility` OK; JUnit gate **OK 3268 tests, 356 suites** (baseline 3260 / 355; +8 in Native950AgilitySkills11P2Test).
- Acceptances (gate.sh accept, 14 programs): PASS - Native950AgilitySkills11P2Acceptance, Native950AgilitySkills11Acceptance,
  Native950AgilityAcceptance, Native950AgilityFourthPassAcceptance, Native950DiagnosticSpawnsAcceptance, Native950VitalsAcceptance,
  Native950BGwd1Acceptance, Native950SkillcapePerksAcceptance, Native950BossSeamAcceptance, Native950QImpCatcherAcceptance,
  Native950DndAcceptance, Native950WorldSpawnsAcceptance. FAIL (both on the known-failing list, first error identical to
  out/gate-baseline): Native950ObjectDestinationsAcceptance ("crossed back out of the Eyrie with 1 Ranged"),
  Native950NavigationAcceptance ("Repeat tab click remounted content").

## 10. Approximations (wiki silent) - marked APPROX in code
1. Dorgesh-Kaan: success 95% at 80 -> 100% at 99 ("uncommon even at the minimum level"); fall landing = nearest free plane-0
   tile under the obstacle; the generator gives the requested part; Turgall's lines are local text; darkness not modelled.
2. Serenity posts: XP linear between 9.9 (75) and 19.3 (99); Lady Hefin changes pose every 16 ticks; no pose animations.
3. Toys: a released toy stops after 30 s (then picked up without XP); the mouse pays its 3 XP per attempt like the suit.
4. Silverhawk charges and insignia activations are per player, not per item; only the running drain is wired.
5. Trollheim-Wilderness cliffside: 8 XP on the first climb, 0 on the second; one-way rows route a player on the far side to
   the entrance instead of the wiki's refusal message ("Climbing up here does not look safe.").
6. Shortcut animations reuse pinned sequences (741, 828, 844, 2586, 3378, renders 155/295) - not visually verified.
7. Collector's insignia applies to lap bonuses (the wiki says "experience from Agility course laps").

## 11. Live checks for the user
- `;;nxt dorgeshkaan` (80 Agility; for the grapple route 80 Ranged/Strength, a crossbow and a mithril grapple): Help Turgall,
  climb the stairs, run the cables/ladders to the south-west, take the part from the boiler, come back, Help Turgall: 5,500
  Agility per Agility-route lap.
- `;;nxt serenity` (75 Agility): Balance on a post, pick the pose Lady Hefin announces: 9.9-19.3 XP every 2 ticks.
- GWD boulder: right-click "Squeeze past" (60 Agility) - the Agility engine now handles it.
- Paterdomus statue east of Varrock (65 Agility): refused until Priest in Peril is complete.
- Right-click a musician -> Listen to; Cap'n Izzy -> Talk to at 99 Agility.
- Check the shortcut animations visually (section 10 item 6).
