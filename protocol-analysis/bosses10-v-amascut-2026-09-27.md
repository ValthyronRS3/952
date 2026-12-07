# Amascut, the Devourer - VISUALS pass report (27 Sep 2026)

Branch `q/v-amascut` (worktree temp/bosses10/wt/v-amascut, base merged master 1538029), module 143, key `amascut`.
Role table: `resources/native950/bosses/amascut/visuals.tsv` (read by `Native950BAmascutVisuals`); allow-list rows:
`presentation.tsv` (+34 SEQ/SPOT/PROJ rows with sha256 pins). Scratch probes and outputs: temp/bosses10/out/v-amascut-scratch.

## 1. Evidence found (and not found)
- **No typed reference.** Every param of Amascut 18879/32060, 17206/17207, all minions/adds (19274-19279, 22679-22691, 23175,
  32056-32063, 32217), the beasts/instance/pet structs (52079, 51838, 52077/52078) and their enums (9012, 7484, 8867, 8957,
  8951), all 80k structs and 200k enums (ANIMATION/SPOTANIM-typed values in her id ranges) and all CS2 scripts were swept:
  nothing names an Amascut attack sequence or effect. Params 9012/9013 are type 209 (var refs to the kill varbits
  58187/58188), 9114-9117 type 93 (unknown, shared with Mhekarnahz/Vermyx). Model (index 7) and legacy-frame (index 0)
  archives are not in the server cache, so no geometry/colour check is possible.
- **Skeleton.** Render 4807 stand 36857 -> keyframe set 2247 (index 56, bytes 1-2 = skeleton) -> skeleton 5286. A full scan of
  all 38,084 sequences finds exactly 24 on 5286: 36857-36880. Render 4808 (the defeated Amascut 17206) stands in 36879, which
  shares keyframe set 2240 with 36878 -> 36878 is the kneel. Shadow of Amascut render 4805 -> skeleton 5285 (36845-36856);
  Amaskitty 5287 (36881-36887; its 36887 mirrors 36865's three sounds and 36886 mirrors 36862's release sound).
- **Timing/sound fingerprints.** Each sequence's own sound table (opcode 13; sound id = value >> 8; 58605-58665 is her block)
  gives impact frames: 36864 hits at cycles 24/52/102 (two single slashes, then two together = rapid swipes); 36865 three
  different hit sounds at 134/196/256 (2-tick gaps = tri-colour); 36867 three identical at 133/194/256 (one style x3 = triple
  attack); 36866 start sound 58628 then first impact at 130 (crushing soul at 4 ticks); 36862/36863 the 3-tick auto pair.
- **Effect block.** Spotanims 8559-8638 (+8766-8774) carry models 136982-137061 (the block of Tumeken's light 137004, the tear
  137058, the engulfing shadow 137059) and projectile rigs (skeleton 5073, 1-tick loop) / impact rigs (skeleton 5257, 2 ticks).
  G1 8561/8563/8566 + impacts 8562/8564/8565 are the only rigs with Amascut-block sounds (58665/58661): three coloured pairs.
- **Minions.** Feline guard akh = render 3625 + model 119435 = 910 Feline akh 24600 (910 row 27636/27635/27637); scarab akhs =
  render 4042 + models 119187/119184 = 910 Scarab akh 24601 (death 30699); Modest crocodile demon = render 3825 + model 114232 =
  Dagannoth Rex (29367 attack, 29368 death); all four are 910=950 identical definitions (npc-combat-animations-950.properties).
  Devoured ranger 22690 param 2816 = struct 14940, struct param 2914 = 37462 (typed chain; compatibleWithRender(2691) true).

## 2. Every visual (attack/phase -> id -> grade -> evidence -> preview)
Preview: `;;npcanim <seq> Amascut` (nearest Amascut within 12 tiles) or `;;nxt boss amascutfx <role>` inside an Amascut
instance (new subcommand; plays the role's sequence on the boss/minion, spot on you, projectile boss -> you).
| attack / phase | wired | id(s) | grade | evidence | preview |
|---|---|---|---|---|---|
| magic auto | seq on start tick; orb per player launched with the 1.5-tick release, lands on the damage tick (+3); impact on each player | 36862; PROJ 8576; SPOT 8579 | INFERRED | 5286; 3 t; release sound 58629 @54; G2 rig pair | `;;npcanim 36862 Amascut`, `;;nxt boss amascutfx boss.auto.magic.proj` |
| melee auto + ricochet | seq; instant hit; green spike from the tank to each player within 10, lands +1 | 36863; PROJ 8585 | INFERRED | 5286; 3 t; impact sound 58622 @36; G4 rig | `;;npcanim 36863 Amascut` |
| rapid swipes | seq; hits +1, +2, +3 (second set together) | 36864 | INFERRED | hit sounds @24/52/102 | `;;npcanim 36864 Amascut` |
| tri-colour | seq; each orb launched 2 ticks before its hit (+4/+6/+8), impact of its colour | 36865; PROJ 8561/8563/8566; SPOT 8562/8564/8565 | INFERRED (colour->style order unverified) | 3 distinct hits 2 ticks apart; G1 = 3 pairs | `;;npcanim 36865 Amascut`, `;;nxt boss amascutfx boss.tri.proj.magic` (.melee/.ranged) |
| scarab summon | seq | 36868 | INFERRED | fourth 10-tick special; cry @22 | `;;npcanim 36868 Amascut` |
| crushing soul | seq; orb from above (height 127 -> 0) launched +2, lands +4; impact on each victim | 36866; PROJ 8581; SPOT 8584 | INFERRED | start 58628, impact @130; G3 rig pair | `;;npcanim 36866 Amascut`, `;;nxt boss amascutfx boss.crush.proj` |
| triple attack | seq; hits +4/+6/+8 | 36867 | INFERRED | 3 identical hits @133/194/256 | `;;npcanim 36867 Amascut` |
| stun drag | seq the tick after the drag (the team is in view then), with the first rapid hit | 36880 | INFERRED | 5 t, 3 body sounds | `;;npcanim 36880 Amascut` |
| P2/P4 channel | seq on the phase tick and again 3 ticks after each recovery | 36860 | INFERRED | held pose (loop start 60) | `;;npcanim 36860 Amascut` |
| stagger / recovery | seq on EURGH / Ugh... | 36873 / 36869 | INFERRED | vocal family 58643/58644 | `;;npcanim 36873 Amascut`, `;;npcanim 36869 Amascut` |
| P5 snuff | seq | 36876 | INFERRED | orb release sound 58629 @17 | `;;npcanim 36876 Amascut` |
| P5 God of Destruction | seq on each assault | 36875 | INFERRED | wind-up 58615 @87, release 58629 @214 | `;;npcanim 36875 Amascut` |
| death | profiles.tsv deathAnim (the defeated 17206 then continues it) | 36878 | INFERRED | keyframe set 2240 shared with 36879 | `;;npcanim 36878 Amascut` |
| defeated | render stand (client-side) | 36879 | CACHE-PROVEN | render 4808 of NPC 17206 | - |
| Shadow of Amascut (EM P6) | leap / melee / held pose while its bar charges | 36845 / 36856 / 36853 | INFERRED | skeleton 5285 | `;;npcanim 36845 Shadow` etc. |
| Feline guard akh | profile attack / death | 27636 / 27637 | INFERRED (910 row, same render+model) | 24600 row | `;;npcanim 27636 Feline guard` |
| explosive scarab | flip on subdue | 30699 | INFERRED | 24601 death | `;;npcanim 30699 Explosive scarab` |
| Modest crocodile demon | melee attack / death (deathTicks 6) | 29367 / 29368 | INFERRED | Rex render + model | `;;npcanim 29367 crocodile` |
| Devoured ranger | profile attack | 37462 | CACHE-PROVEN | 2816 -> 14940 -> 2914 | `;;npcanim 37462 Devoured ranger` |

## 3. UNBOUND and why
Scarab cracks (candidates: impact spots 8580-8605 on seq 36932, locs 133424-133426), P5 green lines (candidates: the four 50-tick
loops 8588/8593/8595/8597), the snuff projectile, fragment/altar light beams (8613-8625), Tumeken's reform, soul-obelisk blasts,
EM hieroglyphs/shockwaves/soulfire (the hieroglyph glyph locs belong to Nakatra's block), gorilla (render 3134 shares no 910
row), salawa (910 row carries -1), chainwarden and devoured mage (18321 fails the animaya render gate), chains, crocodile ranged
and water attacks, boss block/flinch (36858/36859 unassigned), skybox colours, amber haze, unique-reward particles (no scene or
particle block), adrenaline bar and blue/green timer bars (the framework refuses BAR; boss-hud pre-step, DECISIONS #5), buff
icons, sounds (the framework refuses SOUND). All are LIMIT rows in LIMITATIONS.md.

## 4. Behaviour changes (all APPROXIMATED timings, now aligned with the sequences they play)
attacks.tsv: Magic orb telegraph 2 -> 3 (the orb leaves the hand at cycle ~54); Tri-colour orb 3 -> 4 (first hit frame at 4.5 t).
Code: rapid swipes land +1/+2/+3 (was 0/0/+2/+2); triple attack +4/+6/+8 (was +4/+5/+6, now the triGap 2); the stun-drag
sequence starts one tick after the drag. Bug fix found by the acceptance: phase 5 no longer starts a God of Destruction assault
(voice line + sequence) on the killing tick, which replaced the death sequence.

## 5. Shared-file insertions
None. New files: Native950BAmascutVisuals.java, Native950BAmascutVisualsAcceptance.java, tests/modern947/Native950BAmascutVisualsTest.java,
visuals.tsv. Edited (own boss files only): Native950BAmascut (subcommand registration + verify), -Encounter, -Prisons, -Finale,
-Add, presentation.tsv, profiles.tsv, attacks.tsv, LIMITATIONS.md. `;;nxt boss amascutfx` uses the existing
`Native950BossDevCommand.register` seam.

## 6. Tests and results
| gate | result |
|---|---|
| `q_compile_full v-amascut` (final tree) | OK |
| JUnit gate (`gate.sh junit`, label v-amascut) | OK (3,111 tests = merged master 3,105 + 6 new) |
| `Native950BAmascutVisualsTest` (new, 6) + `Native950BAmascutTest` (9) | OK (15) |
| `Native950BAmascutVisualsAcceptance` (new) | PASS, 188 checks; also PASS with `-Damascut.unit=0.3` and `0.8` |
| `Native950BAmascutAcceptance` (first pass) | PASS, 155 checks (also units 0.3 / 0.8) |
| BossSeam / BossData / BossRoster / BossRewards / BossWorld acceptances | PASS |
| negative control: the visuals acceptance compiled and run against master's out/base + master resources | FAILS at its first visual check ("tick 48: the magic auto plays 36862 on its start tick") |
| `q_check_eol v-amascut` | 0 rewritten |

The visuals acceptance: two real sessions enter through the Golden Palace doors (encrypted inputs), the whole phase-1 rotation
runs on real ticks, and every frame each client decrypts is decoded in the test itself (NPC_INFO bit-3 animation blocks,
20-byte MAP_PROJANIM, PLAYER_INFO spotanim records); both players are topped up before each tick so a drop is a landed hit.
Asserted per attack: the sequence on the start tick; each projectile's decoded end time arriving in the damage tick; the impact
spot on the damage tick and not before; the damage on those ticks (swipes +1/+2/+3 and none on the start tick, tri-colour
+4/+6/+8 with three different orb/impact pairs, triple +4/+6/+8 and none at +5, crush +4 from height 127, magic +3 on both
players, ricochet +1 on the second player). Then: the channel on the phase-2 tick, stagger, recovery and the return to the
channel, the stun drag (tank seen dragged in front of her), feline attack/death, crocodile melee/death, the explosive scarab
flip, the devoured ranger's shot, the phase-5 snuff and assault, no assault on the killing tick, the death sequence and the
kneeling 17206, and `;;nxt boss amascutfx` replaying a sequence, a spot and a projectile.

## 7. Needs a LIVE check (the user's client)
Every INFERRED row above. Fastest route: `;;nxt boss amascut tp`, enter the Golden Palace (Private encounter, normal mode),
stand near Amascut and type `;;nxt boss amascutfx list`, then `;;nxt boss amascutfx <role>` per role (or `;;npcanim <seq>
Amascut`). Watch in particular:
1. The body sequences on her model (all 24 are on her own skeleton, so they will play; the question is the ROLE): does 36862
   throw with the left hand, 36863 swipe with the right, 36864 slash twice then double, 36865 raise three orbs, 36866 / 36867 /
   36868 look like crushing soul / triple attack / scarab summon? If two are swapped, swap the ids in visuals.tsv (one line each).
2. The tri-colour orb colours: magic should be blue, melee red, ranged green (RS3 convention). If the colours are in another
   order, reorder boss.tri.proj.* / boss.tri.impact.* in visuals.tsv.
3. The magic orb (8576), ricochet spike (8585) and crushing soul (8581/8584): right shape and colour (green), arriving as the
   hit splat shows.
4. The kill: Amascut sinks to her knees (36878) and the kneeling Amascut continues without a jump.
5. Minions: Feline guard akh, Modest crocodile demon, explosive scarab flip and the devoured ranger's bow draw.

## 8. Commits
2ea61f0 (role table, rows, hooks, visuals acceptance), 39c7927 (JUnit, seed property), 813129b (LIMITATIONS), 83106c5
(acceptance drives `;;nxt boss amascutfx`; preview message) = HEAD. The report and status files live in temp/bosses10/status (outside the repo).
