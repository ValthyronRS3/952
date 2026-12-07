# Vorago - BOSS AV pass report (av-vorago, branch q/av-vorago, 28 Sep 2026)

## 1. Summary
Vorago now plays cache ids for every attack, special, telegraph, projectile, phase transition, add and finish, in normal
and hard mode and in every weekly rotation (Ceiling collapse, Scopulus, Vitalis, Green bomb, TeamSplit, The End), plus
the phase-four waterfall and stone clones, the final-platform pushes and both mauls. The retail "Bring him down!" bar
(interface 1413, varc 2770) is shown through the shared foundation's HUD-overlay route. All roles are data
(`resources/native950/bosses/vorago/fx.properties` -> `presentation.tsv` rows with evidence), verified against the
running cache at startup (`Native950BVoragoVisuals.verify()` from `verifyCacheBindings`), and previewable live with
`;;nxt boss voragofx <role> | list | seq <id> | spot <id> | clear`.

Counts: 25 CACHE-PROVEN ids (22 fx roles = 13 boss-ability-guide sequences incl. the stone clone's 18015 + 9 guide spot
animations; the destroy-form stand 20361; the clone block 18025 (param 2918); the bar interface 1413 with its scripts),
54 INFERRED fx roles wired (3 of them low: scopulusRise, scopulusRiseGfx, edgeFall), 12 UNBOUND candidates
allow-listed for preview only, 1 foreign id deliberately not wired (4047).

Commits on q/av-vorago: 8a10b54 (roles, root cause 1, wiring), 487c84b (teleport quarantine, acceptance), b2f9d77
(Scopulus rise), 6b398a3 (merge foundation aec371a), c06ad2f (Bring him down! bar), dc37889 (player landings,
LIMITATIONS). Foundation consumed: AUDIO/HUD/BAR `aec371a` (IFACE overlay used; SOUND/HUD/BAR/BUFF not needed - see 6).

## 2. Why "nothing shows" (root causes, all fixed)
Diagnosed with a real headless fight (encrypted input, real ticks, decoded frames; `out/av-vorago-scratch/VgDiag*.java`):
the ids the port queued DID reach the wire (no presentation refusals, no hook failures). The fight still looked bare because:
1. **Player-skeleton block sequence.** `profiles.tsv` gave Vorago 17182/17183/17184/14416 `blockAnim=20338`. 20338 is a
   PLAYER sequence (first frame's skeleton = 0; the 910 plays it on players knocked back by the landing/The End's arm;
   910 combatDefs has `defenceAnim -1` for Vorago). `Native950MeleeCombat` plays the block sequence on every damaging hit
   with no guard, so in a real fight (a hit most ticks) Vorago's own attack sequences were replaced by a sequence his
   model cannot play (VgDiag2: NPC_INFO 20338 on every hit tick). Fixed: -1; `verify()` now rejects any profile sequence
   of a Vorago form that is not on his skeleton 3855 (and Scopulus/Vitalis rows not on 3856).
2. **Never queued.** Only ~10 of the fight's ~60 visuals were wired: no launch spots, no bomb impacts on the ground, no
   gravity / vitalis / green-bounce flights, no jump or landing spots, no floor collapse, no player fall/landing, no
   Bring him down!, no jump-on, no maul effects, The End played one sequence per corner, the waterfall played its blast
   sequence at the start. Fixed: every role below.
3. **Projectiles landing before the damage.** Every projectile used `Geometry.DEFAULT` (lands ~22 client cycles after
   launch) while the damage lands 2-5 ticks later. Fixed: `Native950BVoragoVisuals.landing()` shapes each flight to end
   exactly on its impact tick (asserted on the wire: blue 90, red 120, ground blue 60, vitalis 150, green 30+90 via the
   mist, purple 60, gravity 60 cycles).
4. **Teleport quarantine.** A teleported NPC is removed from every viewer's list on the tick its teleport is applied and
   re-added the tick after (`Native950NpcInfo`); any sequence/spot queued before the re-add is lost. The port teleported
   Vorago on the landing tick of every jump-smash (the landing never showed), for the waterfall even when already in the
   centre (he vanished and lost the charge), and ONE TILE PER PUSH on the final platform (he blinked out for a tick on
   every damaging hit and lost that tick's attack sequence). Fixed: the descent teleport is queued a tick early and the
   landing rides the re-add tick; no teleport when already home; pushes are single NPC walk steps (asserted: 7/7 walk
   steps, 0 removals, in phases 5, 10 and 11).

## 3. Evidence (strongest first)
1. **Boss ability guide (CACHE-PROVEN).** Beasts struct 28659 p4831 -> enum 9805 -> structs 30712-32141; typed params
   p4834 NPC, p4835 ANIMATION, p4836 ANIMATION + p4837 MODEL (exactly one spot animation per pair): Melee Swipe 20355;
   Explosive bomb 20371 + 20372/86775 (= spot 4022); Magic Bomb 20356 + 20357/86780 (4015); Jump-Smash 20365 +
   20366/86779 (4019); Destroy Tank 20363 + 20364/86777 (4018); Target Link 20319 + 20320/86784 (4011); Destroy Phase
   20361; Ceiling rotation 20369 + 20370/86780 (4021, "fire a projectile at the sky"); Scopulus 20339 / Enrage 20344;
   Summon Vitalii 20328 + 20329/86774 (4026); Vitalii 20378; Gas Bomb 20356 + 20357/89920 (4268); Teamsplit 20322;
   The end 25434; Waterfall 20323 + 20324/86781 (4013); Stone clones NPC 17158 18015. Bring Him Down! and Finale: -1.
2. **Skeletons.** A legacy sequence's first frame (cache index 48, bytes 1-2): Vorago 3855 (render 2871 stand 20316;
   lobby face render 2875 stand 20333), Scopulus/Vitalis 3856 (renders 2872/2873), the bomb/effect rig 3857, players 0.
   Every bound NPC/player sequence is re-checked at startup.
3. **Spot families (FAM) and timing (TIME).** Each bomb is one model with the rig's launch 20357 / flight loop 20358 /
   impact 20359: blue 86780 = 4015/4016/4017, red 86775 = 4022/4023/4024, green 89920 = 4268/4269/4270, purple 101206 =
   5326; vitalis orb 86774 = 4026/4027/4028; jump 86779 = 4019/4020 (4020's 20368 90 = land 20367 90); gravity 86785 =
   4029/4030; shadow 86695 = 4025 (210 cycles = the falling-rock loc 84963's own 20373, 210) / 4037. NPC sequence N pairs
   with spot sequence N+1 of equal length (guide-proven for 20356/57, 20363/64, 20365/66, 20369/70, 20371/72, 20319/20).
   Player/NPC pairs of equal length: jump-on 20311/20376/4032 (510), maul 20387/4035 (420), hard maul 25433/25432 (690),
   death 20352 611 ~ 4036 608.
4. **Scenery.** Loc definitions carry their own sequences: gravity field 84959 (20330), falling rock 84963 (20373,
   non-solid), debris 84962 (20375, solid), floor cracks 84869/84871/84873 (20345-20347, non-solid), bombs 95042-95044.
5. **Client scripts (UI).** Interface 1413 component 4 "Bring him down!": onLoad 7726 / onTimer 7727 read the var
   reference 0x020AD200 (domain 2 = client var, id 2770) and scale 0..200 onto a 445-px bar (scripts pinned by sha).
6. **910 port (corroboration only).** The inherited 910 Vorago uses the same ids in the same roles (bombs, jumps, floor
   crack grid, fall/land, bring-him-down 20394+index, maul 4036, knockback 20338 on players).
7. Wiki (Vorago/Strategies, Hard mode, Transcript:Vorago): "the magic damage is registered one tick after the explosion
   animation starts", the melee swipe "is overridden by the magic attack animation", the blue bomb between smashes 2 and
   3 "has no animation", "A shadow appears where the rock will land", the End's 3.6 s / 4.8 s arm cycle, quotes.

## 4. Every visual
P = CACHE-PROVEN, I = INFERRED (wired, live-check listed), I- = INFERRED (low). `fx` = `;;nxt boss voragofx`.

| attack / phase | what plays (tick) | id(s) | grade | evidence | preview |
|---|---|---|---|---|---|
| Lobby face talk | face sequence on Talk-to | 20335 | I | skeleton 3855, face sound block 36180-36185 | `fx faceTalk` |
| Entry | players land in the arena on their arrival tick; Vorago lands on his addition | 20401; 20367 + 4020 | I | 910 entry sequence; jump family | `fx fallLand`, `fx land`, `fx landGfx` |
| Magic bomb | cast + launch spot; flight lands at +3; explosion spot on the target at +3; damage +4 | 20356 + 4015; 4016; 4017 | P; I; I | guide 30714; FAM | `fx magic`, `magicLaunch`, `magicProjectile`, `magicImpact` |
| Melee swipe | 20355 - overridden by the magic cast when both fire (wiki); plays alone on the stone-clone summon | 20355 | P | guide 30713 | `fx melee` |
| Explosive bomb | cast + launch; red flight +4; non-homing blue to the ground +2 with MAP_ANIM 4017; red burst on the target + 3522 on its tile at +4 | 20371 + 4022; 4023; 4016/4017; 4024 + 3522 | P; I; I; I | guide 30715; FAM; 910 | `fx explosive`, `explosiveLaunch`, `explosiveProjectile`, `explosiveImpact`, `explosion` |
| Hard welcome bomb | explosive set two ticks after the arrival | as above | P/I | wiki hard mode | as above |
| Destroy tank | smash + spot at 0/2/8/10/16; the blue bomb between smashes 2 and 3 flies without a cast | 20363 + 4018 | P | guide 30718 | `fx destroyTank`, `destroyTankGfx` |
| Target link | Vorago raises his hand; link spot on each linked player | 20319 + 4011; 4012 | P; I | guide 30719; FAM | `fx targetLink`, `targetLinkGfx`, `linkedGfx` |
| Jump-smash (x3) | take-off + jump spot + landing shadow; descend +2 (teleport); land + spot on the re-add (+4); players under him knocked back | 20365 + 4019 + 4037; 20367 + 4020; 20338 | P; I; I | guide 30717; FAM; 910 | `fx jump`, `jumpGfx`, `jumpShadow`, `land`, `landGfx`, `knockback` |
| Floor gives way | 3x3 grid of crack locs; players fall; players land on the next floor; Vorago crashes down | 84869/84871/84873; 20402; 20401; 20367 + 4020 | I | 910 grid + loc sequences 20345-20347 | `fx crackCentre`, `crackEdge`, `crackCorner`, `fall`, `fallLand` |
| Gravity field | field loc (own sequence 20330); fired field flies into Vorago (60 cycles) and bursts on him | 84959; 4029; 4030 | I | FAM (86785) + 910 | `fx gravityProjectile`, `gravityImpact` |
| Bring him down! | collapse when the 2nd field lands; players pull (progress sixths); bar interface 1413 + varc 2770 0..200; pulled into the floor + players let go; bar closes | 20382; 20394-20399; 1413/varc 2770; 20383 + 20400 | I; I; P; I | 910 + held item 28625; scripts 7726/7727 | `fx bringDown`, `bringDown0..5`, `pulledDown`, `letGo` |
| Destroy phase / get up | destroy form stand; gets up | 17184 (stand 20361); 20362 | P; I | guide 30722; 910 | `fx getUp` |
| Jump on his back | player 17-tick jump-on (holding the piece), Vorago reacts, piece spot; the jumper dismounts when it ends | 20311; 20376 + 4032 | I | TIME 510 + held 28600 | `fx jumpOn`, `jumpedOn`, `jumpedOnGfx` |
| Ceiling collapse | cast + sky projectile spot + shadow (0); falling rock loc (+3..+10); Vorago jumps (+7) and lands (+10/+11); debris (+10); victims knocked back | 20369 + 4021 + 4025; 84963; 20365/20367; 84962 | P; I; I; - | guide 30724; TIME 210 = 210 | `fx ceiling`, `ceilingGfx`, `ceilingShadow`, `fallingRock` |
| Carried rocks (phase 4) | shadow, rock falls at +3, debris +10 | 4025; 84963 | I | as above | as above |
| Scopulus | rise on addition; attack/block/death; the partner's enrage | 20350 + 4034; 20342/20343/20341; 20344 | I-; profile; P | skeleton 3856 elimination; guide 30727 | `fx scopulusRise`, `scopulusRiseGfx`, `scopulusEnrage` |
| Vitalis orb | cast + launch; shockwave lands +5 and bursts on the tile and on each catcher; vitalii rise | 20328 + 4026; 4027; 4028; 20381 | P; I; I; I | guide 30728; FAM; 910 | `fx vitalis`, `vitalisLaunch`, `vitalisProjectile`, `vitalisImpact`, `vitalisSpawn` |
| Green bomb | cast + launch; to the mist square (1 tick) then to the target (3); every bounce flies to the next target; burst on each target; mist loc 87322 | 20356 + 4268; 4269; 4270 | P; I; I | guide 30730; FAM | `fx greenLaunch`, `greenProjectile`, `greenImpact` |
| TeamSplit | charge; explosion after 13 (hard 10) ticks; boxes 88882/87328 | 20322; 20323 + 4013 | P; P-pair | guide 30732 / 30733 | `fx charge`, `blast`, `blastGfx` |
| The End | raise arms; slam (+7) "The end!"; per corner: left arm (13+14k) + hold (+3), right arm closes (21/35/49) + hold (+1), flung players knocked back; stand up (+63) and release the remaining bombs (magic + explosive flights from Vorago; tagged bombs fly from their corner) | 25434; 25435; 25436/25437; 25438/25439; 20338; 25440 | P; I | guide 32140; skeleton + 910 order | `fx theEnd`, `theEndSlam`, `theEndLeftArm`, ... `theEndRelease` |
| Vitalis (purple) bombs | flight to each target (60 cycles); detonation on the target | 5326; 3522 | I | FAM (101206 + 20358); 910 | `fx purpleProjectile`, `explosion` |
| Waterfall | charge in the centre (no teleport when already there); waterfall loc 84967; blast after 17 (hard 13) ticks | 20322; 20323 + 4013 | I; P | 910; guide 30733 | `fx charge`, `blast`, `blastGfx` |
| Stone clones | Vorago swipes; each clone rises; clone attacks/block | 20355; 18015; 37374/37463/18269 / 18025 | P; P; profile / P | wiki + guide 30734; param 2918 | `fx melee`, `cloneSpawn` |
| Final platform | pushes are walk steps (east in 5/10, west in 11); platform-edge fall | walk; 4040 | -; I- | 910 | `fx edgeFall` |
| Maul | player swing + maul spot; Vorago mauled + death spot; he stays for the 21-tick sequence | 20387 + 4035; 20352 + 4036 | I | held 28606 + TIME; 910 | `fx maul`, `maulGfx`, `maulDeath`, `deathGfx` |
| Hard first maul | player 25433; Vorago leaps (teleport) and plays 25432 + "Enough! ..." on his re-addition; busy for its 23 ticks | 25433; 25432 | I | TIME 690/690 | `fx hardMaulPlayer`, `hardMaul` |

Live checks run in a live instance: `;;nxt boss vorago tp`, the Cave entrance, challenge; `;;nxt boss voragofx list`.

## 5. UNBOUND and why
| id | why | live preview |
|---|---|---|
| seq 20318 | skeleton 3855, 30 cycles, no sound; role not derived (not in the render; 910 had no block sequence) | `fx seq 20318` |
| seq 20334 | skeleton 3855, lobby-face sound block (36185); probably a face reaction; role not derived | `fx seq 20334` |
| seq 20349 + spot 4033 | 90/90 pair on Vorago (4033 model 86783 shares 4034's model): probably Vorago summoning the Scopuli, but the Scopuli spawn on the phase-start tick, when Vorago's re-add carries his landing | `fx seq 20349`, `fx spot 4033` |
| seq 20360 | skeleton 3855, 132 cycles, sound 35966; role not derived | `fx seq 20360` |
| spots 4014, 4031 | Vorago block (models 86697 / 86778); roles not derived | `fx spot 4014`, `fx spot 4031` |
| spots 4038/4039 + player 20388/20389/20390 | equal-length player/spot pairs in the block (40/44/56 cycles): push-back candidates | `fx seq 20389`, `fx spot 4038` |
| climbing sequences | the lobby gaps/walls/squeeze teleport without animation: the 910 agility sequences 15456/15457/15461 are generic player sequences with no evidence tier (a/b/c) tying them to Vorago | - |
| spot 4047 (not wired) | the 910 used it for the vitalis landing, but its sequence 20438 belongs to the Vorago shard NPC (17397/17398, skeleton 3866) | - |

## 6. Audio and UI
- **Audio:** every Vorago sound in the 950 cache is a sequence/spot frame sound (Vorago block 35963-35995, face block
  36180-36185) and plays client-side with the now-correct sequences: e.g. melee 35973, smash 35971, jump 35965, ceiling
  35982, charge 35977, collapse 35975/35986, get up 35993, walk 35992, launches 35989/35988, impacts 35984, link
  35972/35967, vitalis 35970/35987, gravity 35963/35974, landing 35994, death 35980, falling rock 35979, floor crack
  35964, Scopulus enrage 35991, deaths 35985, the blast spot 32054, player landing/knockback/maul sounds. Root causes 1
  and 4 silenced these too. Unreferenced ids in those blocks (35968, 35969, 35976, 35981, 35996-36000, 36181, 36183,
  36184) have no names or roles, so no SOUND rows were added (the foundation's `sound()` is unused for Vorago).
- **UI:** the retail "Bring him down!" bar (IFACE row 1413 via the foundation's HUD Overlays slot 1477:640, varc 2770
  per click, closed when full or on transition). Vorago has NO boss-bar struct (param 8849) in the 950 cache - retail
  shows only the client's target panel - and no buff structs, so no HUD/BUFF rows.
- **Not shown (LIMIT):** first-person camera during Bring him down! (CAM unsupported); the explosive-vitalis player
  transform, its counter and blue/orange headbar (PLAYER_TRANSFORM unsupported, no interface/headbar evidence);
  TeamSplit player colours (PLAYER_TINT pending ledger); on-screen warning overlays (the native dispatcher degrades
  `sendOverlayMessage` to chat); homing lock-on (the 24-bit lock-on reference is not derived: red/purple bombs fly to the
  tile at launch); Vorago's slide is a walk step, not force movement (NPC force movement pending ledger).

## 7. Timing changes (my boss files only)
Jump-smashes at 0/6/12 (were 0/5/11) with the descent teleport at +2 so the +3 damage is computed at the landing tile
(the old code measured it from the take-off position); ceiling: shadow 0, rock +3..+10, jump +7, descend +9, land
+10/+11; waterfall charge at the start and blast at the end (was the blast sequence at the start); The End arm cycle as
section 4; hard first maul busy for the 23-tick 25432; maul death keeps Vorago 21 ticks (was 8); a destroy-tank smash with
no current target falls back to the nearest player (the first smash was skipped right after a phase change); the jumper
stays on Vorago's back for the 17-tick jump-on before being set beside him (910 behaviour); players land (20401) on the
tick their teleport applies; tagged/released explosive bombs damage when their 2-tick flight lands (was instant).

## 8. Shared insertions
None in shared files. All changes are in Vorago's own files (`Native950BVorago*.java`, `resources/native950/bosses/vorago/*`,
`tests/modern947/Native950BVoragoVisualsTest.java`); two comment blocks in the encounter are marked `// BOSSAV av-vorago:`.
The foundation merge (aec371a) brings av-telos's marked insertions.

## 9. Tests
| test | result |
|---|---|
| `Native950BVoragoVisualsAcceptance` (new, 159 checks: real encrypted Borehole entry, lobby gaps, Talk-to/challenge, Attack, climb, jump-on, gravity field clicks, Bring him down! clicks, item option "Finish him!", real ticks, RNG pinned `scripted(.9)`; decoded NPC_INFO sequence/spot blocks + an independent retained-list model (additions, teleport removals, walk steps), PLAYER_INFO sequence/spot blocks, MAP_PROJANIM graphic + landing cycle, MAP_ANIM, LOC_ADD_CHANGE, IF_OPENSUB/IF_CLOSESUB, CLIENT_SETVARC; the `voragofx` previews; normal mode + hard mode phases 1-11, every weekly rotation) | PASS (gate run on the final full build, and a dev run of the same code) |
| negative control: the same program on master classes + master resources | FAILS at its first visual check (check 7: the phase-one landing); in soft mode 75 of 142 checks fail on master, incl. root cause 1 (20338 on Vorago), every projectile landing, the jump landings, the floor collapse, the pushes (teleport removals, 0 walk steps), the maul |
| `Native950BVoragoVisualsTest` (new JUnit, 3: landing geometry for every offset -20..20 and 1..6 ticks, guide role table + height ranges, blockAnim -1) | OK |
| JUnit gate (gate.sh junit, all 336 suites, branch full build) | OK (3,135 tests = master 3,132 + 3 new) |
| `Native950BVoragoAcceptance` (first-pass suite, the Vorago entry of final-native-suite-classes.txt) | FAIL at check 31 "native component pickup" - identical to master (known-failing list); with only that pickup bypassed (scratch copy `out/av-vorago-scratch/patched/VgPatchedVoragoAcceptance.java`) its remaining checks (normal kill, all eleven hard phases, practice, duo/public/death/grave lifecycle) PASS on this branch: 101 checks |
| BossSeam, BossData, BossRoster, BossRewards, BossWorld (gate.sh accept, branch full build) | all PASS |
| `Native950AvFoundationAcceptance` (merged foundation) | PASS |
| `q_compile_full av-vorago` | OK |
| `q_check_eol av-vorago` | 0 rewritten |

## 10. LIVE checks needed (in the user's client)
1. Phase 1: `;;nxt boss voragofx magic|explosive|melee` and the bombs in a real fight - launch spot on his hand, flight,
   the explosion on you (blue) / on you + the tile (red); the ground blue bomb.
2. `fx jump`, `jumpGfx`, `jumpShadow`, `land`, `landGfx`; in a fight, the three jump-smashes, the floor cracking
   (`crackCentre/Edge/Corner`) and the fall/landing (`fall`, `fallLand`).
3. Phase 2: `destroyTank(+Gfx)`, `targetLink(+Gfx)`, `linkedGfx`, `gravityProjectile`, `gravityImpact`, `bringDown`,
   `bringDown0..5`, `pulledDown`, `letGo`, `getUp`; the Bring him down! bar at the top of the screen (fills per click).
4. Specials: `ceiling`, `ceilingGfx`, `ceilingShadow`, `fallingRock`; `vitalis`, `vitalisLaunch`, `vitalisProjectile`,
   `vitalisImpact`, `vitalisSpawn`; `greenLaunch`, `greenProjectile`, `greenImpact`; `charge`, `blast`, `blastGfx`;
   `theEnd..theEndRelease`; `purpleProjectile`, `explosion`; `scopulusRise(+Gfx)` (INFERRED low - if wrong, set
   `scopulusRise=-1` / `scopulusRiseGfx=-1` and try `seq 20349` + `spot 4033` on Vorago as the summon); `cloneSpawn`.
5. Finale: the pushes should look like Vorago stepping back (no blink); `maul`, `maulGfx`, `maulDeath`, `deathGfx`;
   hard: `hardMaulPlayer`, `hardMaul`; `edgeFall`.
6. UNBOUND previews (section 5) to bind remaining roles.
7. Projectile heights (fx.properties `*Height`, legacy units): raise/lower if the bombs fly too low/high.
