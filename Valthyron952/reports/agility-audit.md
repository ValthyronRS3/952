# Agility audit (fourth skill pass, revision 950)

Branch `skill/agility`, baseline `c1c2df5`. Audit stage only: no gameplay code was changed. Probe sources are under `tools/agility/` and their filtered output under `reports/agility-audit-probes/`.

Commands used (Git Bash, `source <project>/temp/skills4/tools.sh`):

```
s4_compile agility                                                     # exit 0 (full baseline compile)
s4_probe agility tools/agility/AgilityScenery950Probe.java AgilityScenery950Probe [AREA]   # course scenery scan
s4_probe agility tools/agility/AgilityShortcut950Probe.java AgilityShortcut950Probe        # shortcut scenery scan
s4_probe agility tools/agility/AgilityAnimation950Probe.java AgilityAnimation950Probe      # sequence/BAS/NPC/item existence
```

Baseline acceptance (`temp/skills4/baseline-acceptance-batch.json`): `Native950AgilityAcceptance` exit 0, 26 routed clicks / 788 frames; `Native950AgilityCoursesTest` 4 tests pass. Agility does not own any of the seven stale toolbelt acceptance programs.

## 1. Current implementation inventory

### 1.1 Native950 layer (what a 950 client can actually use)

| File | Role |
|---|---|
| `game/com/rs/game/player/client/Native950Agility.java` | Gnome basic course (7 stages), pin verification (`bas`/`object`/`sequence` keys only), render overrides 155/157/295, `handles/approach/start/complete`, `CourseAction` (ActionManager action, lock, walk or 2-tick teleport, cancel-safe return to entry). |
| `game/com/rs/game/player/client/Native950AgilityCourses.java` | Data table `OBSTACLES` (19 rows) for basic Barbarian Outpost and Wilderness, `WALK/CLIMB/STONES` movements, `complete()` reward logic, second `CourseAction`. |
| `resources/native950/agility-assets-950.properties` | 40 SHA-256 pins: 13 sequences, 3 BAS, 24 objects. |
| `game/com/rs/game/player/client/Native950Interactions.java` lines 788/840/963 | Router: `skillOption` → `Native950Agility.handles(object,option)` (option 1 only); approach uses `Native950Agility.approach` as a `FixedTileStrategy`; `processSkillApproach` calls `Native950Agility.start`. |
| `Native950DevelopmentCommands.java` | `;;nxt agility` → 2474,3437,0; `;;nxt barbarian` → 2552,3561,0; `;;nxt wilderness` → 2998,3915,0. |
| `Native950AgilityAcceptance.java` | Encrypted-click acceptance for all 7 Gnome stages + 19 expanded rows, level gates 29/51, cancellation, unrelated teleport. |
| `tests/modern947/Native950AgilityCoursesTest.java` | Ordered-wall bonus, skipped/repeated refusal, Wilderness totals (asserts 2880 per lap), reverse passage cleanup. |

Gnome basic course as implemented (`Native950Agility.step/complete`), all option 1:

| Stage | Object (id @ x,y,plane type/rot) | Option | Entry → end | XP awarded today (level L) |
|---|---|---|---|---|
| 0 | Log balance 69526 @ 2474,3435,0 22/0 | Walk-across | 2474,3436 → 2474,3429 | 17+L |
| 1 | Obstacle net 69383 @ 2471/2473/2475,3425,0 10/0 | Climb-over | x,3426 → x,3423,1 | 17+L |
| 2 | Tree branch 69508 @ 2473,3421,1 10/0 | Climb | 2473,3423,1 → 2473,3420,2 | 12+L |
| 3 | Balancing rope 2312 @ 2478,3420,2 / 4059 @ 2479..2482 22/1 | Walk-on | 2477 ↔ 2483,3420,2 | 17+L forward; 12+L reverse (clears lap) |
| 4 | Tree branch 69507 @ 2487,3420,2 10/0 | Climb-down | 2486,3420,2 → 2487,3421,0 | 12+L |
| 5 | Obstacle net 69384 @ 2483/2485/2487,3426,0 10/2 | Climb-over | x,3425 → x,3428 | 17+L |
| 6 | Obstacle pipe 69378 @ 2483 / 69377 @ 2487, y 3431/3435, 10/2 | Squeeze-through | 3430 → 3437 (or reverse) | 90 if ordered lap (stage 5 first, forward); else 12 |

Lap state: temporary attribute `GnomeCourse` (910 `GnomeAgility.get/set/removeGnomeStage`); `Player.addLapsRan()` (transient, not persisted). No level gate (correct: level 1). No failure.

Barbarian/Wilderness rows (`Native950AgilityCourses.OBSTACLES`, index: id @ x,y,p type/rot, option, course/stage, level, entry→end, movement/render/anim/duration):

| # | Row | Level | XP today |
|---|---|---|---|
| 0/1 | Obstacle pipe 20210 @ 2552,3559,0 10/1 "Squeeze through", both directions | 35 in / 1 out | 0 |
| 2/3 | Rope swing 43526 @ 2551 and 2552,3550,0 10/0 "Swing-on" (stage 0) | 35 | 80 |
| 4 | Log balance 43595 @ 2550,3546,0 22/3 "Walk-across" (stage 1) | 35 | 80 |
| 5 | Obstacle net 20211 @ 2538,3545,0 10/3 "Climb over" (stage 2) → plane 1 | 35 | 80 |
| 6 | Balancing ledge 2302 @ 2535,3547,1 22/1 "Walk-across" (stage 3) | 35 | 80 |
| 7/8 | Ladder 3205 (down, stage -2) / 1747 (up) @ 2532,3545 | 1 / 35 | 0 |
| 9/10 | Crumbling wall 1948 @ 2537 and 2542,3553,0 10/2 "Climb-over" (stages 4, 5) | 35 | 80 each; +300 lap on the second wall when ordered |
| 11/12 | Gate 65365 @ 2998,3916,0 (in) / 65367 @ 2997,3930,0 (out) "Open" | 52 / 1 | 0 |
| 13/14 | Obstacle pipe 65362 @ 3004,3938 (stage 0) / 3004,3948 (return) "Squeeze-through" | 52 / 1 | 220 / 0 |
| 15 | Ropeswing 64696 @ 3005,3952,0 10/2 "Swing-on" (stage 1) | 52 | 220 |
| 16 | Stepping stone 64699 @ 3001,3960,0 22/0 "Cross" (stage 2), hops 3002→2996 | 52 | 220 |
| 17 | Log balance 64698 @ 3001,3945,0 22/3 "Walk-across" (stage 3) | 52 | 220 |
| 18 | Cliffside 65734 @ 2993,3936,0 10/1 "Climb" (stage 4) | 52 | 2000 lap only when ordered (else 0) |

Wilderness XP is multiplied by 1.03 when item 13849 (Brawling gloves (Agility)) is worn in the Wilderness (`WildernessCourseAgility.increasedExperience`). Rope swings are 2-tick teleports (no force movement), stepping stones are one teleport per stone with animation 741. Nothing fails, nothing deals damage, no juju tickets/aura/contracts/achievements are touched in the native path.

### 1.2 Run energy (`Player.java`)

- `drainRunEnergy()` (line 2452), called from `Entity.processMovement` once per running tick: `rate = 0.3 + weight*0.0027` energy per tick, no Agility term.
- `restoreRunEnergy()` (line 5766), once per tick when not running: `rate = 0.26877 + agilityLevel*0.00477` energy per tick.
- `isResting` flag exists (line 791) but nothing in the native layer sets it; no musician/rest rates.

### 1.3 Original 910 classes present but NOT reachable from the 950 client

`content/com/rs/game/player/content/agility/`: `GnomeAgility` (advanced route: climbUpTree 60 XP lvl 85, RunGnomeBoard 30, swings 60/0/0, JumpDown 1205 lap), `BarbarianOutpostAgility` (advanced: 80 per obstacle + 1415 lap, lvl 90), `ApeAtollAgility` (lvl 48, XP 15/25/35/45/22/55/36, old coordinates), `PrifddinasAgilityCourse` (Hefin, lvl 77, tiles 2178..2190,3400..3455; XP via `exp` per level band + Adventurer's/GWD2 handholds), `BurthopeAgility` (old map coordinates 2912..2919,3552..3562 which no longer match the 950 scenery), `AgilityPyramid`, `activites/BrimhavenAgility`, `AgilityManager` (reflective shortcut loader reading `build/classes/...`, three pyramid shortcuts) and `dialogue/impl/skillingteleports/AgilityTeleportsD`. None of these are routed by `Native950Interactions`; they are reference material only, and their XP values are pre-2016/pre-2026 numbers.

### 1.4 Cache identities verified for the current implementation

All 24 pinned objects were re-found by the scenery probe at the pinned coordinates/shapes (`reports/agility-audit-probes/scenery-probe.log`, GNOME/BARBARIAN/WILDERNESS blocks). Object definitions carry no Agility level/XP parameters: `ObjectDefinitions` reads opcode 249 (params) and discards it, and the wiki is therefore the only source of level/XP numbers for scenery obstacles (no cache-vs-wiki conflict is possible for these values). All 13 pinned sequences and 3 BAS records exist with the durations listed in section 5.

## 2. Retail content (RS3 wiki, fetched 2026-09-13, cached under `temp/skills4/wiki/agility/`)

Pages relied on: Agility, Agility/Level up table, Agility training, Agility course, Gnome Stronghold Agility Course (+/Obstacles), Barbarian Outpost Agility Course (+/Basic, /Advanced), Wilderness Agility Course (+/Obstacles), Ape Atoll Agility Course (+/Obstacles), Werewolf Agility Course, Hefin Agility Course (+/Obstacles), Anachronia Agility Course (+ /Beginner northern, /Beginner southern, /Novice northern, /Novice southern, /Advanced northern, /Advanced southern, /Eastern), Het's Oasis Agility Course (+/Obstacles), Burthorpe Agility Course (+/Obstacles), Bandos's Throne Room Agility Course, Dorgesh-Kaan Agility Course, Penguin Agility Course (+/Obstacles), Agility Pyramid, Brimhaven Agility Arena, Energy, Shortcuts (via the Agility page tables), Module:Skilling success chart, Brawling gloves (Agility), Wilderness sword 2, Nimble outfit, Toadflax incense sticks, Perfect juju agility potion, Agile legs/Agile top, Serenity posts, Werewolf Skullball, The Empty Throne Room, Silverhawk boots.

Training progression per the wiki (Agility training "Summary" plus course pages; the training page is flagged outdated for the 2026 mid-game rebalance, the course pages carry the current numbers):

| Levels | Retail method | XP/lap (course page) | Status here |
|---|---|---|---|
| 1-25 | Gnome Stronghold (or Burthorpe) | 130 (139.2) | Gnome present with wrong XP; Burthorpe missing |
| 25-30 | Werewolf Skullball (activity) | - | missing (system) |
| 30-50 | Clockwork suits / Anachronia beginner sections | 300 (A) / 344 (G) per section | missing |
| 30 | Agility Pyramid, Penguin course (alternatives) | 1,500 / 900 | missing |
| 35 | Barbarian Outpost basic | 350 (+10 pipe) | present with wrong XP |
| 48 | Ape Atoll | 615 | missing |
| 50-52 | Anachronia novice sections | 694 (B) / 650 (F) | missing |
| 52-60 | Wilderness course | 571.4 (+15 gate) | present with wrong XP/levels |
| 60-65 | Bandos's Throne Room / Werewolf course | 585 / 750 | missing (Bandos out of reach) |
| 65-70 | Het's Oasis | 2,045 | missing |
| 70-77 | Anachronia advanced sections | 1,300 (C/E) | missing |
| 77-80 | Hefin | 1,200-2,000 by level band | missing |
| 80-85 | Dorgesh-Kaan | 2,375 (agility route twice) | out of reach |
| 85-99 | Advanced Gnome | 1,800.5 | missing |
| 85-99+ | Island-wide Anachronia | 28,000 | missing |
| 90-99 | Advanced Barbarian | 2,000 | missing |

Failure model (wiki): Gnome basic, Burthorpe (only log/low wall at the very lowest levels, no damage), Hefin, entry pipes/gates and ladders cannot fail. Anachronia: every obstacle shares one success roll (Skilling success chart low 200, high 240, req 30; damage 5% of current LP; obstacle still passed and XP still given). Bandos: low 225/high 255 (ourg jump 16/240). Success chart formula (Module:Skilling success chart): `chance = (floor(low*(99-level)/98) + floor(high*(level-1)/98)) / 255`. Barbarian: rope swing, log, ledge fail with damage, no-fail at 93. Wilderness: rope, stones (third stone only), log fail; damage `floor(LP/7.75)+8` (pit) or `floor(LP/5.8125)+8` (stones), skulled `floor(LP*0.15)+10` / `floor(LP*0.2)+10`; no-fail at 99. Ape Atoll: every obstacle can fail, no-fail at 70 (course page; level-up table says 75). Advanced Gnome: only the signpost fails, no-fail at 89, obstacle still passed but no lap credit. Advanced Barbarian: several can fail, no-fail at 93. Werewolf: only the zip line (weight- and Strength-dependent, never at 80/80 and <2 kg). Het's Oasis: any obstacle; failure still traverses, gives 1 XP and -1% of the lap bonus per fail; no-fail at 94. Failure preventers: Agility cape perk (100%), toadflax incense 12.5% per potency.

Run energy (Energy page): running from 100% lasts ~1:26 at level 1 and ~2:00 at level 99 (each level adds about one game tick); weight efficiency `E = 0.92^(W/10)`; recovery 0-100 in 1:15 (level 1) to 55 s (level 99) walking/standing, 35 s → 15 s resting, 25 s → 15 s listening to a musician; weight does not affect recovery; auto-run re-enables at 40%.

## A. Inaccuracies

Severity: high = wrong XP/level on a live course or a formula every player hits; medium = mechanic missing on a live course; low = cosmetic/edge.

| # | Item / method | Current value | Wiki value | Cache value | Wiki page | Severity |
|---|---|---|---|---|---|---|
| A1 | Gnome log balance / both nets / balancing rope XP | 17+level each | 10 each | n/a (no params) | Gnome Stronghold Agility Course/Obstacles | high |
| A2 | Gnome tree branch up / down XP | 12+level each | 7.5 each | n/a | same | high |
| A3 | Gnome obstacle pipe + lap bonus | 12 + 90 lap (ordered) | 10 + 65 lap; 130 per lap total | n/a | same | high |
| A4 | Gnome reverse rope / reverse pipe | 12+level / 12 XP awarded | not a course obstacle; wiki lists forward direction only and states obstacles cannot be done backwards ("impossible to climb down ... going up") | n/a | Gnome Stronghold Agility Course (Trivia) | medium |
| A5 | Barbarian rope swing / log / net / ledge / walls XP | 80 each | 40 / 30 / 15 / 40 / 22.5 / 22.5 | n/a | Barbarian Outpost Agility Course/Basic | high |
| A6 | Barbarian lap bonus | 300 | 180 (350 per lap total) | n/a | same | high |
| A7 | Barbarian entry pipe XP | 0 | 10 (level 35, boostable) | n/a | Barbarian Outpost Agility Course | medium |
| A8 | Barbarian rope swing / log / ledge failure | cannot fail | can fail with damage; rope/ledge failure returns to the start of that obstacle (ladder up from the pit); no-fail from 93 | n/a | same | medium |
| A9 | Wilderness pipe / rope / stones / log XP | 220 each | 12.5 / 20 / 20 / 20 | n/a | Wilderness Agility Course/Obstacles | high |
| A10 | Wilderness cliff lap bonus | 2000 | 498.9 (571.4 per lap total) | n/a | same | high |
| A11 | Wilderness entry gate | 0 XP, level 52 | 15 XP on crossing the ridge, level 52 | n/a | Wilderness Agility Course | medium |
| A12 | Wilderness obstacle pipe level | 52 | 49 | n/a | same | medium |
| A13 | Wilderness XP modifier | ×1.03 when item 13849 worn in the Wilderness | Brawling gloves (Agility) give +50% (75% with Infernal Puzzle Box) anywhere, 439 charges, one per XP drop; the Wilderness-specific bonus is +5% on the lap bonus for Wilderness sword 2+ (item 37905/37906/37907) equipped or in the backpack | items 13849, 37905-37907 exist | Brawling gloves (Agility); Wilderness Agility Course | medium |
| A14 | Wilderness fail mechanics | none | rope/log fail → pit (ladder 14758 @ 3005,3963 back up) with damage floor(LP/7.75)+8; third stepping stone fail floor(LP/5.8125)+8 (no pit); skulled variants; no-fail at 99; lap bonus requires every obstacle passed in order after a fail | n/a | Wilderness Agility Course/Obstacles | medium |
| A15 | Run-energy drain | 0.3 + 0.0027·weight per running tick, no Agility term (≈200 s from 100% at 0 kg) | 100% lasts ≈86 s at level 1 → ≈120 s at 99 (about +1 tick per level), scaled by `0.92^(weight/10)` | n/a | Energy | high |
| A16 | Run-energy recovery | 0.26877 + 0.00477·level per tick (≈220 s 0→100 at level 1, ≈81 s at 99) | 75 s at level 1 → 55 s at 99 walking/standing (≈0.8 → 1.09 per tick); resting 35 → 15 s; musician 25 → 15 s; weight has no effect | n/a | Energy | high |
| A17 | Auto-run re-enable | not implemented natively | run re-enables automatically at 40% energy | n/a | Energy | low |
| A18 | Lap counter (`Player.lapsRan`) | transient, lost on logout | retail keeps per-course counts (250 laps → agile legs/top; Anachronia guard records) | n/a | Agile legs; Agile top; Anachronia Agility Course | low |
| A19 | `Native950AgilityCoursesTest.wildernessRetainsOriginalFourObstacleAndCompletionRewards` | asserts 2880 XP per lap | must assert 571.4 (+ sword bonus variants) | - | Wilderness Agility Course/Obstacles | (test follows A9/A10) |
| A20 | Burthorpe course in `BurthopeAgility` (910) | coordinates 2912..2919, 3552..3562; XP 5/2/5/3/10/20/20 | course scenery is at 2910..2921, 3570..3578 in the 950 map; XP 9.2 each + 74.8 | ids in section 5.3 | Burthorpe Agility Course/Obstacles | (not live; recorded so it is not reused) |

## B. Missing content

Feasibility: data = rows on the existing `Native950AgilityCourses` table/loader; code = new logic on the existing Action/Interactions surfaces; system = needs an unbound interface, NPC morphs, instancing or a large subsystem. Priority: high = needed for a normal 1-99 progression per the wiki training guide, medium = a listed alternative for a level band, low = optional.

| # | Content | Wiki values | Cache evidence (950) | Feasibility | Priority | Notes |
|---|---|---|---|---|---|---|
| B1 | Course failure engine | success chart `(floor(low*(99-L)/98)+floor(high*(L-1)/98))/255`; per-course damage rules in section 2; failure preventers: Agility cape perk (items 9771/9772/10648 worn), toadflax incense 12.5%/potency (item 47704) | items verified | code | high | One roll helper shared by every course; damage applied with the `Native950Thieving` hit pattern (`setHitpoints`, `getNextHits().add(new Hit(...))`, `refreshHitPoints`). Wiki gives explicit low/high only for Anachronia (200/240) and Bandos; for Barbarian (no-fail 93), Wilderness (no-fail 99), Ape Atoll (no-fail 70), Adv Gnome (no-fail 89), Adv Barbarian (no-fail 93), Het's (no-fail 94) the report proposes a linear ramp from the course level to the stated no-fail level and states it as a local approximation. |
| B2 | Run energy per wiki | drain so that 100% lasts 143 ticks at level 1 and 200 at 99 (linear), ÷ `0.92^(W/10)`; recovery 100/125 per tick at level 1 → 100/92 at 99; rest 100/58 → 100/25; musician 100/42 → 100/25; re-enable run at 40% | none needed | code | high | Replace the two `Player` rate lines with calls into a new `Native950RunEnergy` helper (one-line edits); rest/musician need the rest emote surface (see C). |
| B3 | Burthorpe Agility Course (level 1) | 7 obstacles 9.2 XP each + 74.8 lap = 139.2; log beam / low wall can fail at the lowest levels without damage | Log beam 66894 @ 2917,3578,0 10/2 5x1 "Walk"; Wall 66912 @ 2913,3578,0 10/0 "Climb-up"; Balancing ledge 66909 @ 2910,3572,1 and 2910,3574,1 22/2 "Walk-across"; Obstacle low wall 66902 @ 2911,3570,1 10/0 3x1 "Climb-over"; Rope swing 66904 @ 2912,3573,1 10/2 "Swing-on"; Monkey bars 66897 @ 2914,3575,1 and 2920,3575,1 10/1 2x1 "Swing-across"; Ledge 66910 @ 2921,3575,1 10/1 "Jump-down" (also placed at 2921,3575,0) | data | high | Natural F2P level-1 course; add `;;nxt burthorpe` at 2918,3579,0. |
| B4 | Advanced Gnome Stronghold (level 85) | after the first three basic obstacles: Climb-up tree 220, Run-across signpost 220 (only failable; no-fail 89; a fail still passes but gives no lap credit, pauses and costs some LP), Swing-to pole 220, Jump-over barrier 220, lap bonus 893; 1,800.5 per lap; entry requires 85 but a lapsed boost may finish the lap | Tree 69506 @ 2472,3419,2 10/0 "Climb-up"; Signpost 69514 @ 2478,3417,3 type 0 rot 1 "Run-across"; Pole 43529 @ 2483..2488,3425,3 10/0 "Swing-to" (six placements, three swing positions); Barrier 69389 @ 2485,3433,3 type 0 rot 1 "Jump-over" | data + code | high | 910 tiles: tree → x,3420,3; signpost run 2477,3418,3 → 2484,3418,3; swings x,3421 → x,3425 → x,3429 → x,3432 (plane 3); jump down to 2485,3436,0. Force movement available through `Native950ForceMovement.plan` (native mask exists). Sequences 828, 2922, 11784/11785/11789, 2923/2924 all present. |
| B5 | Advanced Barbarian Outpost (level 90) | rope 40, log 30, Run-up wall 150, Climb-up wall 150, Fire spring device 150, Cross balance beam 150, Jump-over gap 150, Slide-down roof 152, lap 1,028; 2,000 per lap; failable, no-fail at 93 | Wall 43533 @ 2538,3541,0 10/2 "Run-up"; Wall 43597 @ 2537,3546,2 type 0 "Climb-up"; Spring device 43587 @ 2532,3544,3 10/2 3x3 "Fire"; Balance beam 43527 @ 2534,3553,3 10/0 "Cross"; Gap 43531 @ 2537,3553,3 10/1 "Jump-over"; Roof 43532 @ 2540,3552..3554,2 10/3 "Slide-down" | data + code | high | 910 tiles: wall run → 2538,3545,2; climb → 2536,3546,3; spring → 2532,3553,3; beam → 2536,3553,3 (BAS 330 exists); gap → 2538,3553,2; roof → 2541,y,1 → 2544,y,0. Sequences 10492/10493, 10023/11794, 4189/11819, 16079, 2586/2588, 11792/11790/11791 present. |
| B6 | Anachronia Agility Course (30/50/70/85) | 22 XP per obstacle; section bonus 168 (A,G) / 518 (B,F) / 1,124 (C,E) / 1,500 (D) in either direction; island lap 21,736 → 28,000 total; success 200-240/255 shared, fail = 5% current LP, obstacle still passed; repeating an obstacle does not reset progress; 10 codex pages (47925) per full lap, 1-4 uncommon per obstacle | 52 obstacles 113687..113738 (+ second Cave entrance placement) listed in section 5.6; all option 1 | data + code | high | The wiki's main 30-52 and 85-99 method. Section membership from the id order: G 113687-113694, F 113695-113700, E 113701-113708, D 113709-113716, C 113717-113724, B 113725-113732, A 113733-113738. Base camp bank chest 113739 (varbit 44269) @ 5465,2343. `;;nxt anachronia` at 5424,2350,0 (section A start "cliff face north of base camp" = 113738 @ 5428,2384). Lap-record guards are not spawned; lap timer/records are C-class. |
| B7 | Het's Oasis Agility Course (65) | 16 obstacles: palm 75, palm 0, rope ladder 75, gap 65, stone pillar 70, rock wall 90, palm 75, small gap 50, medium gap 60, palm 75, collapsed walls 70, large rocks 60, ledge 65, gap 90, ledge 65, large rock 30 + lap 1,030 = 2,045; any obstacle can fail → still traversed, 1 XP, -1% of the lap bonus per fail; no-fail at 94; statue of Het +10% (system) | Fallen palm tree 122444 (varbit 50890 child of 122443 @ 3339,3242,0), 122462 @ 3369,3223,0 6x1, 122451 @ 3364,3237,0, 122450 @ 3364,3241,0, 122458 @ 3391,3239,0 "Run across"; Rope ladder 122453 (varbit 50891 child of 122452 @ 3367,3236,0) "Climb up"; Gap 122454 @ 3368,3236,1 "Jump over"; Stone pillar 122456 @ 3376,3236,1 "Climb down"; Rock wall 122457 @ 3385,3242,0 4x1 "Walk across"; Small gap 122460 (varbit 50892 child of 122459 @ 3390,3226,0) "Hop over"; Medium gap 122461 @ 3381,3223,0 2x1 "Leap over"; Collapsed walls 122464 (varbit 50893 child of 122463 @ 3349,3223,0) "Jump across"; Large rocks 122465 @ 3329,3223,0 "Climb up"; Ledge 122466 @ 3329,3226,0 "Climb up"; Gap 122467 @ 3327,3232,0 "Jump over"; Ledge 122468 @ 3329,3240,0 "Climb down"; Large rock 122469 @ 3330,3242,0 "Climb down"; Wall 122361 @ 3350,3225,0 "Climb up" (statue access) | data + code | high | Four obstacles are varbit children of "Fallen masonry" (50890-50893, state 1 = usable); the port must send those varbits as cleared (the wiki allows clearing before the quest, 10 Mining XP each) or mark them cleared on first click. `;;nxt hets` at 3340,3243,0 (western palm). |
| B8 | Hefin Agility Course (77, not boostable) | 6 obstacles: Leap across walkway, Traverse cliff, Scale cathedral, Vault roof, Slide down zip-line, Merge with light creature; never fails; XP per obstacle / lap bonus / total by level: 77: 80/720/1,200; 82: 93.33/840/1,400; 87: 106.66/960/1,600; 92: 120/1,080/1,800; 97: 133.33/1,200/2,000 (Voice of Seren ×1.2 = system) | Walkway 94050 @ 2176,3403,1 10/0 5x4 "Leap across"; Cliff 94051 @ 2179,3420,1 3x3 "Traverse"; Cathedral 94055 @ 2170,3438,1 3x3 "Scale"; Roof 94056 @ 2178,3447,2 3x3 "Vault"; Zip line 94057 @ 2188,3442,2 3x3 "Slide down"; Light creature NPC 2021/2022 (no spawn row in `data/npcs/spawns.json`); window shortcut 94053 (varbit 25927 child of 94052 @ 2172,3436,1) "Leap through" | data + code | high | 910 destinations: 2180,3419,1 → 2171,3437,1 → 2177,3448,2 → 2187,3443,2 → 2176,3400,1; sequences 24587/25011/25014/25015/25016 present. The light-creature finish needs an NPC spawn + `npcSkill` hook (one line in `Native950Interactions.npcSkill`). Velocity bar, shortcut spawning and Voice of Seren are system. |
| B9 | Werewolf Agility Course (60, Creature of Fenkenstrain + ring of charos) | stepping stones 5×18 = 90; hurdles 3×27 = 81; pipe 22; take stick (item 4179, thrown by the Agility Boss when the first stone is jumped, despawns after 90 s); skull slope 35; zip line 258 (180/160/140 if falling early; only failable obstacle, weight/Strength based, never at 80/80 and ≤2 kg, no helmet); Give-stick to the Agility Trainer 264; 750 per lap | Stepping stone 35996 @ 3538,9875 / 3538,9877 / 3540,9877 / 3540,9879 / 3540,9881 (plane 0) "Jump-to"; Hurdle 5135/5133/5134 rows at y 9893, 9896, 9899 (x 3537/3539/3542) "Jump"; Pipe 5152 @ 3538/3541/3544, y 9905 and 9908 "Squeeze-through"; Skull slope 5136 @ 3532,9909..9911 "Climb-up"; Zip line 5140 @ 3527,9910, 5141 @ 3529,9910, 5139 @ 3528,9911 "Teeth-grip" (state object 28321 varbit 15101); exit Ladder 5130 @ 3549,9864; NPCs Agility Boss 1661, Agility Trainer 1663/1664, Werewolf 1665 (none spawned); items Stick 4179 (also 9702), Ring of charos 4202/6465 | code | medium | Needs ground-item drop of the stick, an NPC `Give-stick` interaction and the quest gate replaced by a ring-of-charos worn/carried check (state as approximation). Zip-line landing tile must be probed. |
| B10 | Ape Atoll Agility Course (48, not boostable, Monkey Madness, ninja greegree) | stepping stone 45, tropical tree 45, monkey bars 45, skull slope 65, rope 105, climb-down tree 105, lap 205 = 615; every obstacle failable with damage, no-fail 70 | Stepping stone 12568 @ 2754,2742,0 22/3 "Jump-to"; Tropical tree 12570 @ 2752,2741,0 10/3 "Climb"; Monkeybars 12575 @ 2747,2741,2 / 12573 @ 2752,2741,2 "Swing Across"; Skull slope 95626 @ 2744,2741,0 10/2 3x1 "Climb-up"; Rope 12578 @ 2752,2731,0 4x1 "Swing"; Tropical tree 12618 @ 2757,2734,0 "Climb-down" (vines 12622 plane 1 are the failure descent); greegrees 4024/4025; Hollow log 52644 (varbit 9956) | code (system for the monkey morph) | medium | The native appearance encoder has an npc-morph slot (`Native950Appearance` slot-0 escape) but no server-side path sets it; enforcing the greegree as a wielded-item check without the visual morph is possible and must be recorded as an approximation. 910 tiles/BAS 739/744/760 and sequences 1381/1382/1392 present. |
| B11 | Agility shortcuts (data) | levels/XP from the Agility page shortcut table | see section 5.7 (ids for 27 normal + 6 grapple shortcuts found) | data | medium | New `Native950AgilityShortcuts` table reusing the course `CourseAction` (WALK/CLIMB), XP per wiki, fail chance/damage where the wiki says "chance of taking a small amount of damage" (no numbers: state as approximation or make them non-failing). |
| B12 | Wilderness sword lap bonus | +5% on the 498.9 cliff bonus (523.8) with sword 2+ equipped or in the backpack | items 37905/37906/37907 | data | low | Replaces the wrong glove multiplier (A13). |
| B13 | Brawling gloves (Agility) | +50% Agility XP per drop, 439 charges, degrade to dust; +75% with Infernal Puzzle Box tier 4 (system) | item 13849 (Wear/Check Charges) | code | low | Charge count needs bounded persistence (version-5 block). XP modifiers are applied outside `Skills.addXp` base XP; keep base XP unchanged and add the bonus as a separate `addXp` call flagged as bonus, or defer. |
| B14 | Agile legs / agile top rewards | 250 successful laps of the advanced Gnome / advanced Barbarian course, claimed from a gnome trainer (162) / Gunnjorn (607) | items 14938 / 14936; NPC 162 spawned around the Gnome course; 607 not spawned | code | low | Needs persisted per-course lap counters (Persistence section). |
| B15 | Nimble outfit | +1% per piece, +1% set (6%) | items 36890-36894 | code | low | XP modifier; same caveat as B13. |
| B16 | Perfect juju agility potion | Hefin shortcut chance for 1 h | item 32791 | system | low | Depends on Hefin shortcut spawning (system). |
| B17 | Agility Pyramid (30) | stone block 18 ×5, low wall 11 ×5, ledge 55 ×4, plank 57 ×2, gap cross 57 ×3, gap jump 25 ×6, doorway 700 (with pyramid top 6970 sold for 1,000 to Simon Templeton), 1,500 per lap; failable; desert heat | Stairs 10857/10858, Gap 10859 (Jump) / 10861-10864, 10882-10885 (Cross), Ledge 10860, 10886-10889 (Cross), Low wall 10865, Plank 10867/10868, varbit objects 10872/10873 (4949), 10877 (4950), 10878 (4951), 10879 (4952) in 3335..3380 × 2825..2905 planes 0-3 | code | low | Not in the wiki training path; large route (5 floors); desert heat is a separate system. |
| B18 | Penguin Agility Course (30, Cold War, clockwork suit) | crusher 0, climb stone 120, jump stones 150, icicles 4×55, ice 220, gate 190, 900 per lap | Ice steps 21095, Stepping Stone 21120 (Climb) / 21126-21133 (Jump), Icicles 21134 (Tread-softly), Ice 21148-21156 (Cross), Snow jump 21142/21143, Gate 21172; varbit objects 21089-21091, 21245-21248, 43280-43284 | system | low | Requires the clockwork-suit penguin morph and the Cold War quest state. |
| B19 | Brimhaven Agility Arena | pillar-tag minigame, tickets → XP; obstacle XP 6-30 | Balancing rope 3551, Log balance 3553/3557, Balancing ledge 3559/3561, Monkey bars 3564, Low wall 3565, Rope swing 3566, Plank 3570-3572, Pillar 3578, Hand holds 3583, Climbing rope 3610 (underground 2755..2815 × 9525..9585) | system | low | Ticket dispenser/arrow interface not bound. |
| B20 | Werewolf Skullball (25-30), clockwork suits (30-50), serenity posts (75+, objects 93115 "Balance on" at 2193..2199 × 3391/3403 plane 1), Empty Throne Room auto-cycles (65+), Balthazar's circus, spirit/charming moths | see Agility training | - | system | low | Interfaces/quests/minigames not bound (see C). |

## C. Out of reach (concrete blockers)

| Item | Blocker |
|---|---|
| Bandos's Throne Room Agility Course (60) | Throne room is a quest instance (The Chosen Commander); no statue/ledge/spear scenery in the static 950 map (probe of Yu'biusk 2150..2260 × 4220..4310 found only the strange box 27654 and portal); needs crossbow + mithril grapple mechanics and Ranged/Strength XP split. |
| Dorgesh-Kaan Agility Course (80) | Death to the Dorgeshuun quest state, light-source darkness damage, Turgall part-fetch dialogue, grapple route; only varbit-driven generator objects (22978..23041) were found in 2690..2760 × 5250..5385; obstacle ids not identified. |
| Hefin velocity bar, shortcut spawning, Voice of Seren, Prayer XP share | Unbound course interface (velocity/timer), world-state Voice of Seren clock. |
| Anachronia lap records/timer via guards, Roar of Osseous, base-camp Spa bonus, totem/essential-oil drops | Guard NPCs not spawned, world event state, base-camp construction system. |
| Het's Oasis crocodile shortcuts, Statue of Het +10% | Timed spawning objects (varbit 50750 statue states) and repair minigame. |
| Ape Atoll monkey morph (visual) | No server-side path writes the appearance npc-morph slot; greegree transformation is a separate system. |
| Penguin course, Werewolf Skullball, clockwork suits, Balthazar's circus, The Pit / talent scout, Brimhaven Arena tickets, Empty Throne Room auto-cycles, serenity post poses | Quest gates (Cold War, Creature of Fenkenstrain), minigame/pose interfaces and instanced areas that are not bound in `ui-bindings-950.json`. |
| Silverhawk boots passive XP, Infernal Puzzle Box tier for brawling gloves, clan avatar/other generic multipliers | Cross-skill systems owned elsewhere (`Skills` account rate; Slayer/Invention). |
| Resting / musician energy recovery rates | Rest emote and musician NPC surfaces are not native-bound; the rates are recorded in B2 for when `isResting` is driven natively. |
| Object-level cache numbers | Object definitions discard params (opcode 249), so no cache-side Agility level/XP exists to cross-check; wiki values stand. |

## D. Prioritised implementation plan

1. **XP/level corrections on the three live courses (A1-A12)** — `Native950Agility.complete` and `Native950AgilityCourses.complete/OBSTACLES`: replace the level-dependent Gnome formula with 10/10/7.5/10/7.5/10/10 + 65, Barbarian 40/30/15/40/0/22.5/22.5 + 180 and pipe 10, Wilderness gate 15, pipe 12.5 (level 49), rope/stones/log 20, cliff 498.9 (+5% with Wilderness sword 2+ in inventory/equipment, replacing the glove multiplier). Reverse Gnome rope/pipe award 0 and clear lap state. Update `Native950AgilityCoursesTest` totals (Gnome 130, Barbarian 350, Wilderness 571.4 / 596.3) and add XP asserts to `Native950AgilityAcceptance`. Move the per-obstacle numbers into a new `resources/native950/agility-courses-950.tsv` (columns: course, stage, id, x, y, plane, type, rotation, option, level, xp, entry, end, movement, render, animation, duration, failLow, failHigh, failMode) read by `Native950AgilityCourses` so later courses are data rows.
2. **Failure engine (B1)** — new `Native950AgilityFailure` (pure, unit-testable): `success(level, low, high)` per the wiki chart; damage modes `PIT_7_75`, `STONES_5_8125`, `PERCENT_5`, `NONE`; skull variants; preventers (Agility cape worn, toadflax potency from a bounded transient). Wire into `CourseAction.processWithDelay` before XP; failure paths: return to entry (Barbarian net/ledge → re-do net; Wilderness pit teleport to 3005,3962,0 with ladder 14758 back up — probe landing tiles), or "pass with 1 XP" (Het's) / "pass, no lap credit" (advanced Gnome signpost) / "pass, damage only" (Anachronia). JUnit `Native950AgilityFailureTest` for the chart at levels 30/64/99 (Anachronia 200/240 → 0.784/0.862/0.941) and damage floors.
3. **Run energy (B2, A15-A17)** — new `Native950RunEnergy` with `drainPerTick(level, weightKg)` and `recoverPerTick(level, resting, musician)`; one-line hooks in `Player.drainRunEnergy`/`restoreRunEnergy`; auto-run at 40%. JUnit `Native950RunEnergyTest` (100% lasts 143 ticks at 1 / 200 at 99 at 0 kg; 10 kg → ×0.92; recovery 125 → 92 ticks).
4. **Burthorpe course (B3)** — 7 TSV rows using the ids above, `;;nxt burthorpe`, lap state key `BurthorpeCourse`; acceptance lap with collision-routed approaches; pins for objects 66894, 66912, 66909, 66902, 66904, 66897, 66910 and sequences 15811, 15765, 752/758, 15782, 751/497, 16069/16070, 7269, BAS 156/662.
5. **Advanced Gnome (B4) and advanced Barbarian (B5)** — TSV rows with level 85/90 gates, force-movement plans through `Native950ForceMovement.plan` for the signpost run, pole swings, wall run, spring device, beam, gap, roof; lap bonuses 893 / 1,028; signpost fail (pass, no lap credit, LP loss); Barbarian no-fail 93. Pins for objects 69506, 69514, 43529, 69389, 43533, 43597, 43587, 43527, 43531, 43532 and sequences 2922-2924, 11784/11785/11789, 10492/10493, 10023/11794, 4189/11819, 16079, 2586/2588, 11790-11792, BAS 330. Acceptance: full advanced laps, boost-lapse continuation, reverse refusal.
6. **Anachronia (B6)** — 52 rows + section table (`resources/native950/agility-anachronia-950.tsv`: id, section, order) with direction-agnostic section progress (bitset of the section's obstacles in the current run), section bonus on completing all obstacles of a section in either direction, island lap bonus 21,736 when all seven sections were completed in sequence, 5%-LP failure, codex pages 47925 (10 per lap guaranteed; 1-4 uncommon per obstacle — record the wiki's "Uncommon" without a numeric rate as an approximation or omit). `;;nxt anachronia`. Pins for 113687-113738 and 47925. Acceptance: section A both directions (300 XP each), section G, full-lap 28,000 with a level-85 player, level-30 refusal on 113695 (section F), damage on a forced fail.
7. **Het's Oasis (B7)** — 16 rows, varbits 50890-50893 sent as 1 on region load for native players (or on first click), fail = 1 XP + lap-bonus stack, lap bonus 1,030 × (1 − 0.01·fails) on 122469, no-fail 94. `;;nxt hets`. Pins for 122361, 122443/122444, 122450-122469 (+ children) and varbits 50890-50893 (index 14 shift 10). Acceptance: full lap 2,045, forced-fail lap 1,015 + 1 + 1,019.7.
8. **Hefin (B8)** — 5 scenery rows + light creature NPC (spawn 2021 at the course end tile 2176,3400,1 area via the native spawn list; `npcSkill` one-line hook `Native950Agility.handlesNpc`), scaled XP table by level band, level 77 not boostable (use base level), no teleport-out enforcement recorded as approximation. `;;nxt hefin` at 2176,3405,1. Pins 94050/94051/94055/94056/94057, NPC 2021 (index 18 shift 7), sequences 24587/25011/25014/25015/25016.
9. **Werewolf (B9)** — rows for stones/hurdles/pipes/slope/zip line, Agility Boss stick drop (ground item 4179, 90 s), trainer dialogue via `Native950Dialogues` "Give-stick" 264 XP, ring of charos check. `;;nxt werewolf` at 3538,9873,0. Pins for 35996, 5133-5135, 5152, 5136, 5139-5141, 5130, NPCs 1661/1663/1664, item 4179.
10. **Ape Atoll (B10)** — rows with greegree wielded check (4024/4025), fail damage + descent tiles (waterfall wash-out per wiki), no-fail 70. `;;nxt apeatoll` at 2755,2743,0.
11. **Shortcuts (B11)** — `resources/native950/agility-shortcuts-950.tsv` from section 5.7 with wiki level/XP; router entry through `Native950Agility.handles`.
12. **Rewards/persistence (B12-B15)** — sword bonus (data), per-course lap counters + agile top/legs claims, brawling-glove charges; version-5 block in `Native950SkillProgress` (see Persistence).
13. **Verification** — extend `Native950AgilityAcceptance` (keep every existing assertion) or add `Native950AgilityFourthPassAcceptance` covering every new row (approach, level gate, XP, lap bonus, fail path, cancellation mid-obstacle, unrelated teleport); `Native950CachePreflight` gains the new pin file `resources/native950/agility-fourthpass-950.properties`; `verifyCacheBindings` must learn `npc.`, `item.` and `varbit.` prefixes (indexes 18/7, 19/8, 14/10) alongside the existing `bas`/`object`/`sequence`.

### Persistence (proposed version-5 block, appended at the END of `Native950SkillProgress.encode()`/`decode()`, guarded by `version>=5`)

```
int    agilityBlockLength           (bytes that follow, for forward skipping; <= 64)
short  lapsGnomeAdvanced            (0..10000, clamp)
short  lapsBarbarianAdvanced        (0..10000)
short  lapsAnachroniaFull           (0..10000)
byte   agileRewardsClaimed          bit0 = agile legs, bit1 = agile top
short  brawlingGloveCharges         (0..439; 0 when no gloves)
```

Validation: negative or over-range values throw `IOException`; versions 1-4 decode with all fields zero. Matching `capture`/`restore` calls in the Native950 save adapters. In-progress lap/section state stays a temporary attribute (as today).

## 5. Cache evidence (950)

### 5.1 Sequences (index 20) and BAS records (index 2, file 32) — all present

828 700 ms, 751 1350, 497 1440, 753 540, 759 540, 4853 770, 10580 900, 741 350, 3378 1200, 762/763 480, 844 400, 2338 520, 2922 1200, 2923 930, 2924 600, 11784 870, 11785 600, 11789 3910, 2586 300, 2588 330, 10492 2400, 10493 900, 4189 1500, 11819 700, 16079 870, 11792 600, 11790 300, 11791 300, 10023 780, 11794 300, 9908 480, 1381 280, 1382 340, 1392 430, 24587 2360, 25011 2770, 25014 4500, 25015 3900, 25016 3000, 15811 460, 15765 2100, 752/758 540, 15782 920, 16069 570, 16070 400, 7269 560. BAS 155, 156, 157, 295, 330, 662, 739, 741, 744, 760 present.

### 5.2 NPCs and items

NPCs: Gnome trainer 162 (spawned around the Gnome course, 23 rows), Gunnjorn 607, Cap'n Izzy No-Beard 437 (spawned 2807,3191), Agility Boss 1661, Agility Trainer 1663/1664, Werewolf 1665, Light creature 2021/2022 — the last six have no spawn rows in `data/npcs/spawns.json`. Items: Stick 4179/9702, Brawling gloves (Agility) 13849, Agile top 14936, Agile legs 14938, Agility cape 9771/10648 (t 9772, hood 9773), Wilderness sword 1-4 37904-37907, Toadflax incense sticks 47704 (stackable), Nimble boots/gloves/legwear/chestpiece/headwear 36890-36894, Silverhawk boots 30920-30924, Summer pie 7218 (half 7220), Agility potion (4..1) 3032/3034/3036/3038, Agility flask (6..1) 23411.., Energy potion 3008.., Super energy 3016.., Stamina potion (4) 48221, Perfect juju agility potion (4) 32791, Ring of charos 4202 / (a) 6465, Ninja monkey greegree 4025 / small 4024, Clockwork suit 10595/10596, Mithril grapple 9419, Enhanced grappling hook 42453, Codex page 47925 (stackable), Pyramid top 6970, Strange fruit 464, Mint cake 9475, Boots of lightness 88/89.

### 5.3-5.6 Course scenery

Gnome basic/advanced, Barbarian basic/advanced, Wilderness, Burthorpe, Ape Atoll, Werewolf, Hefin, Het's Oasis: see the tables in sections 1.1 and B; complete probe lines in `reports/agility-audit-probes/scenery-probe.log`.

Anachronia obstacles (id @ x,y,plane type/rot size, option; section from id order):

```
G  113687 Temple wall     5415,2324 10/1 1x2 Traverse | 113688 Cliff face 5411,2325 10/1 1x2 | 113689 Cliff face 5408,2324 10/0 1x2 | 113690 Vines 5394,2320 10/1 1x6 Cross | 113691 Root 5368,2304 10/1 1x2 Climb over | 113692 Vines 5363,2282 10/3 1x6 Cross | 113693 Cliff face 5376,2248 10/0 1x7 | 113694 Tree 5390,2240 10/3 1x7 Jump across
F  113695 Cliff face 5437,2217 10/3 1x2 | 113696 Ruined column 5456,2180 10/0 1x3 Traverse | 113697 Ruined temple 5474,2171 10/3 1x1 | 113698 Plank 5483,2171 10/3 1x6 Cross | 113699 Ruins 5495,2171 10/3 1x7 Jump across | 113700 Ruins 5524,2182 10/3 1x3 Traverse
E  113701 Vines 5548,2214 10/2 1x6 | 113702 Vines 5548,2237 10/2 1x7 | 113703 Root 5553,2246 10/2 1x3 Traverse | 113704 Rock 5563,2272 10/3 1x2 | 113705 Bones 5577,2289 10/3 1x1 Climb over | 113706 Vines 5581,2295 10/3 1x6 | 113707 Ruins 5594,2295 10/3 1x2 Traverse | 113708 Block 5627,2287 10/3 1x2 Climb over
D  113709 Vines 5663,2288 10/3 1x6 | 113710 Vines 5674,2290 10/3 1x6 | 113711 Roots 5684,2292 10/0 1x1 Traverse | 113712 Roots 5686,2303 10/2 1x7 Jump across | 113713 Big block 5693,2317 10/3 1x2 Climb over | 113714 Sunken column 5696,2339 10/2 1x7 Jump across | 113715 Roots 5676,2363 10/1 1x2 Climb over | 113716 Vines 5655,2371 10/0 1x6
C  113717 Vines 5653,2399 10/0 1x6 | 113718 Vines 5644,2420 10/3 1x6 | 113719 Roots 5642,2425 10/0 1x6 Traverse | 113720 Ruined temple 5627,2433 10/1 1x1 | 113721 Ruined temple 5617,2433 10/1 1x5 | 113722 Ruined temple 5609,2433 10/3 1x5 | 113723 Ruined temple 5602,2433 10/3 1x3 | 113724 Cliff face 5591,2448 10/0 1x2
B  113725 Bones 5585,2452 10/1 1x6 Traverse | 113726 Spine 5575,2453 10/1 1x6 Cross | 113727 Bones 5565,2452 10/3 1x6 | 113728 Ruined temple 5537,2492 10/3 1x7 Jump across | 113729 Ruined temple 5529,2492 10/3 1x3 Climb | 113730 Ruined temple 5505,2479 10/2 1x2 | 113731 Ruined temple 5505,2469 10/2 1x7 Jump across | 113732 Ruined temple 5505,2463 10/2 1x3
A  113733 Roots 5485,2456 10/3 1x6 Cross | 113734 Cave entrance 5481,2456 10/3 and 5431,2418 10/2 Enter | 113735 Ruined temple 5431,2408 10/2 1x5 | 113736 Ruined temple 5425,2398 10/2 1x5 | 113737 Cliff face 5426,2388 10/2 1x2 | 113738 Cliff face 5428,2384 10/2 1x2
misc 113883 Tree roots 5615,2452 10/0 3x3 Climb down (Herby Werby access, not a course obstacle)
```

### 5.7 Shortcut scenery found (wiki level → id @ x,y,plane option)

```
5   Falador crumbling wall     11844 @ 2935,3355,0 Climb-over (0.5 XP, cannot fail)
13  Varrock south fence        9300 @ 3230,3331,0 Jump-over (1.5 XP)
15  Edgeville dungeon stones   127964 @ 3121,9964,0 / 127966 @ 3120,9969,0 Cross (7.5 XP)
16  Yanille underwall tunnel   9301 @ 2575,3108,0 Climb-under / 9302 @ 2575,3111,0 Climb-into (0 XP)
20  Coal truck log balance     2296 @ 2599,3477,0 and 2602,3477,0 Walk-across (8.5 XP)
21  Grand Exchange tunnel      9311 @ 3139,3516,0 / 9312 @ 3143,3514,0 Climb-into (0 XP)
22  Brimhaven dungeon pipe     77423 @ 2655,9567,0 / 2655,9572,0 Squeeze-through (8.5 XP)
25  Eagles' Peak rocks         19849 @ 2324,3497,0 / 2322,3501,0 Climb (1 XP)
26  Falador SW tunnel          9309 @ 2948,3310,0 / 9310 @ 2948,3312,0 Climb-into (0 XP)
33  Ardougne log balance       35997/35998/35999 @ 2599..2601,3336,0 Walk-across (4 XP, 2 if failed)
34  Brimhaven dungeon pipe 2   77424 @ 2698,9493,0 / 2698,9498,0 Squeeze-through (10 XP)
37  Grand Tree rocks           91251 @ 2458,3516,0 Climb-up / 91250 @ 2458,3513,0 Climb-down (0 XP)
38  Al Kharid mine rocks       76210 @ 3294,3308,0 Climb over (0 XP)
41+ Trollheim cliffsides       3803 @ 2876,3671,0 / 9305 @ 2894,3672,0 Climb (0 XP)
42  Dwarven mine crevice       5906 @ 3029,9806,0 / 3034,9806,0 Squeeze-through (0 XP)
48  Sinclair log balance       9322/9323/9324 @ 2722,3593..3595,0 Walk-across (0 XP)
60  GWD boulder                35390 @ 2907,3709,0 Lift / Squeeze past (0 XP)
61  Fremennik slayer chasm     44339 @ 2769,10002,0 Jump-across (0 XP)
65  Paterdomus statue          102085 @ 3426,3480,0 Jump (0 XP)
70  Taverley dungeon pipe      9293 @ 2887,9799,0 / 2891,9799,0 Squeeze-through (10 XP)
71  Slayer tower plank         82605 @ 3416,3546,2 / 3416,3549,2 Cross (10 XP)
80  Taverley strange floor     9294 @ 2879,9813,0 Jump-over (12.5 XP)
10  Karamja ropeswing          2322 @ 2705,3209,0 / 2323 @ 2703,3205,0 Swing-on (3 XP)
30  Karamja SE stepping stones 2333 @ 2925,2950,0 / 2335 @ 2925,2948,0 Cross (0 XP)
grapple: Strong tree 241/244 @ 3246/3256,3180,0 (lvl 8), Rocks 17042 @ 2869,3429,0 (32), Wall 215/216 @ 2556,3073/3075,0 + 17048 plane 1 Jump (39), Strong tree 244 @ 2872,3138,0 (53)
not found in the scanned boxes: Draynor Manor railing (28), River Lum stones (31), Edgeville/Varrock crevice (51), Taverley stones (52), Ectofuntus wall (58), Kuradal low wall/gap (86/90), Port Phasmatys wall (92), Falador wall grapple (11)
```

## 6. Local approximations that the implementation must state

- Fail chances for courses without a wiki success chart (Barbarian, Wilderness, Ape Atoll, advanced Gnome/Barbarian, Het's, Werewolf zip line) are linear ramps to the wiki no-fail level.
- Quest gates (Bar Crawl, Monkey Madness, Creature of Fenkenstrain, Plague's End, Eye of Het masonry) are replaced by item/level checks or auto-cleared varbits.
- Ape Atoll greegree is enforced as a wielded item without the monkey model.
- Hefin light creature is a spawned NPC with a "Merge with" option handled server-side, no velocity/timer interface.
- Anachronia codex-page "Uncommon" per-obstacle drop has no published rate; only the guaranteed 10 per lap is exact.
