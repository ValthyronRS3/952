# Raksha, the Shadow Colossus - VISUALS pass report (bosses10, module 149, branch q/v-raksha)

## 1. Summary
Raksha now plays cache ids for every auto-attack style, every special and telegraph, the projectiles (each landing on
its damage tick), the floor telegraphs (bomb target arrows, falling rocks, anima clouds, energy waves), the phase
transitions, break-free, death and subdued states, his adds (pools, shadow manifestation, shadow energy orbs) and the lair
scenery (Shackles, shadow anima cranes, Security gate). The Inner power buff shows on the buff bar with its countdown.
All ids are data (`resources/native950/bosses/raksha/fx.properties` -> `presentation.tsv` rows with evidence), so a role
can be rebound after the live check without a code change; `;;nxt boss rakshafx <role>` previews any role live.

Counts: 12 CACHE-PROVEN ids (7 guide attacks: 7 NPC sequences + 5 spot animations; plus the Shackles' own idle and
the Inner power buff struct), 38 INFERRED ids wired, 4 UNBOUND (listed with preview commands), LIMIT rows updated in
`LIMITATIONS.md`.

Commits on q/v-raksha: 115f8ee (roles wired), 61762d8 (visuals acceptance, duo spot marks), 0a69bd9 (JUnit,
LIMITATIONS), e1f4747 (rakshafx previews in the acceptance).

Reusable method for the other bosses: an animaya sequence's skeleton is the u16 at bytes 1-2 of its index-56 file
(`Native950BRakshaFight.skeleton(seq)`); the boss ability guide lives at Beasts struct p4831 -> enum -> structs with
typed p4835/p4836/p4837; animaya file ids and sound ids follow alphabetical asset names.

## 2. Evidence (strongest first)
1. **Typed params - the 950 boss ability guide (CACHE-PROVEN).** Raksha's Beasts struct 45051 carries p4831 = enum
   16126 -> structs 45038, 28887-28892, 28930-28932. Their params are typed by the cache itself: p4835 ANIMATION (the
   NPC sequence), p4836 ANIMATION + p4837 MODEL (the effect). Each (p4836, p4837) pair names exactly one spotanim.
   Raksha's NPC definitions carry no ANIMATION/SPOTANIM-typed param (full scan of 27340-27365 with ParamType opcode 101).
2. **Skeleton + render compatibility.** A 950 animaya sequence's keyframe file (cache index 56, file `modernInt25`)
   starts `u8 version, u16 base, u32 duration`. Raksha's render 4494 stand 33697 -> base 5100. A full-cache census
   finds exactly 26 sequences on base 5100: 33697-33721 and 33723 - the complete candidate set (33722/33724 are on the
   Shackles' base 5059; 33739-33743 on the pool/crane base 5103; the dome 33757-33759 on base 5102; the manifestation
   uses the Feral Dinosaur render 4390, base 5010, set 32782-32789). `Native950BRakshaFight.verifyFx()` re-proves every
   bound NPC sequence's skeleton at startup (`verifyCacheBindings`).
3. **Timing.** The guide pairs prove the method: the effect's frame timing equals the NPC sequence's length including
   its loop tail (bomb 150/150; bombardment 90/90 with a 30-cycle tail; stomp 150/150 with a 90-cycle tail; detonation
   60/60). The same match assigns spot 8 to the magic auto 33703 (150) and 7401/7402 to the siphon 33714/33715.
   Wiki durations match too: the cloud 7407 lasts 1,500 cycles = 30 s ("dissipate about 30 seconds"), 7408 lasts 300
   cycles = the 6-second bomb stun, the death 33700 lasts 390 cycles = 13 ticks.
4. **Allocation order.** Raksha's animaya file ids and his sound ids are allocated in alphabetical asset-name order -
   consistent with every guide anchor (bomb 722 < bombardment 723 < charge 724 < detonation 726 < ... < stomp 738 <
   tail sweep 739; second batch chain-break 740 < chained idle 741 < death 742 < death idle 743 < idle 744 < run 745 <
   walk 746; sounds: ... magic 49331 < melee 49340 < crane drip 49346 < range 49372 < ... < siphon 49393 < stomp 49394 <
   tail 49398 < walk 49403). This names melee/ranged/siphon/anchor/stomp end.
5. **Client scripts.** Buff structs 45033-45036 and the boss HUD struct 45037 (overlay interface 1181); script 11073 has
   a case for Inner power 45036 (varc 6869 countdown), 11077 cases for 45035/45036 (stack varps 9667/9668).
6. Wiki text (Strategies revid 37179725) only as corroboration: "lunging and biting ... launching spikes ... a shadow
   ball of energy", "marked by green arrows similar to Detonate's" (Detonate's marker 3539 = 12 frames / 30 cycles,
   exactly the shape of Raksha's 7410), "a blue dome surrounds him".

## 3. Every visual
Preview commands run in a live solo instance (`;;nxt boss raksha tp`, gate "Enter", solo); `;;nxt boss rakshafx list`
prints the roles. `;;npcanim <seq> Raksha` also works for NPC sequences.

| attack / phase | what plays | id(s) | grade | evidence | preview |
|---|---|---|---|---|---|
| Tail sweep | NPC sequence; effect on Raksha (slot 0) + second layer (slot 1) | 33706; 7393; 7394 | P; P; I | guide struct 28888 (p4835/p4836 33729/p4837 120920); 7394 = model 120922 + seq 33696 with frame timings identical to 33729 | `rakshafx tailSweep`, `tailSweepGfx`, `tailSweepGfx2` |
| Trampling charge | NPC sequence | 33708 | P | guide struct 28889 | `rakshafx charge` |
| Shadow bomb | NPC sequence + launch spot on Raksha | 33720; 7405 | P; P | guide struct 28890 (33738/120913) | `rakshafx bomb`, `bombLaunch` |
| Shadow bomb | orb projectile to the marked tile (lands on the damage tick, 90 cycles) | 7406 | I | identical definition to the orb loop 7390, allocated with 7404/7405 | `rakshafx bombProjectile` |
| Shadow bomb | target arrows on the tile, re-sent every tick of the 3-tick flight | 7410 | I | 12 frames / 30 cycles = Detonate marker 3539's shape; wiki "green arrows similar to Detonate's" | `rakshafx bombTarget` |
| Shadow bomb | impact + anima cloud on the landing tile | 7400; 7407 | I; I | 7400 = copy of the orb impact 7391; 7407 = 1,500 cycles = 30 s cloud | `rakshafx bombImpact`, `bombCloud` |
| Shadow bomb | stun effect on a stunned player | 7408 | I | 300 cycles = the 6 s stun | `rakshafx bombStun` |
| Shadow bombardment | NPC sequence + looping launch spot (cleared as the last bomb lands) | 33718; 7404 | P; P | guide struct 28891 (33737/120913) | `rakshafx bombardment`, `bombardmentLaunch`, `clear` |
| Magic auto | NPC sequence, launch spot, projectile (60 cycles), impact on the target | 33703; 8; 7390; 7391 | I | skeleton 5100; spot 8 (orb model 120913) = 150 cycles = 33703; spots 8/7390/7391 = seqs 33725-33727 allocated together; wiki "shadow ball" | `rakshafx magic`, `magicLaunch`, `magicProjectile`, `magicImpact` |
| Ranged auto | NPC sequence, spike projectile (60 cycles) | 33705; 7392 | I | skeleton 5100, replyMode 1 auto group, sound order "range"; 7392 = 8-cycle loop allocated after the magic trio | `rakshafx ranged`, `rangedProjectile` |
| Melee auto | NPC sequence | 33702 | I | skeleton 5100, replyMode 1, sound order "melee" | `rakshafx melee` |
| Energy waves | siphon start, loop (+ spot 7401), end (+ spot 7402); a shockwave on Raksha's tile per wave | 33713; 33714+7401; 33715+7402; 7403 | I | order "siphon" (sound 49393), exact loop-tail match 33714/7401 and 33715/7402; 7403 = model copy-size of Telos shockwave 96019 and the only other user of its frame archive 24664 is Telos shockwave 4869 | `rakshafx siphon`, `siphonLoop`, `siphonEnd`, `siphonGfx`, `siphonEndGfx`, `waveGfx` |
| Colossal stomp | NPC sequence + looping dust; stomp end clears it | 33709+7395; 33710 | P; I | guide struct 28930 (33730/120920); 33710 shares the stomp sounds, order "stomp end" < "stomp loop" | `rakshafx stomp`, `stompGfx`, `stompEnd` |
| Colossal stomp rocks | falling rock for the 3-tick telegraph, dust on impact | 7399; 7396 | I-low | 7399 = 90 cycles (hold 25, fall 40, rest 22) = the rock telegraph; 7396 = the stomp dust model 120920 | `rakshafx rockFall`, `rockImpact` |
| Mind flay | NPC sequence; effect on each player | 33711; 7398 | P; I-low | guide struct 28931; 7398 one-shot 120 cycles with sound 49310 (order "flay") | `rakshafx mindFlay`, `flayGfx` |
| Shadow energy orbs | burst on expel and when they explode | 7409 | I | model 94588 of the shadow-energy model block (orb NPC 27356 = 94559), Raksha seq 33755 | `rakshafx orbGfx` |
| Shadow anchor (manifestation) | NPC sequence (2 ticks before the first phase-3 auto) | 33719 | I | skeleton 5100, first attack asset (order "anchor" < "bomb") | `rakshafx anchor` |
| Shadow manifestation | attack; frenzy; death | 32785; 32786; 32788 | I | Feral Dinosaur set 32782-32789 of render 4390 (base 5010): 90-cycle prio 35 attack, 210-cycle prio 40 special, 150-cycle prio 45 hold-frame death | `rakshafx manifestAttack`, `manifestFrenzy` |
| Shadow anima pools | death; cranes drip as pools appear | 33741; LOC 33743 | I | pool base 5103, sound 49260; crane base 5103 (same as the pools), 360 cycles, 20 drip sounds | `rakshafx craneDrip` |
| Shadow detonation | NPC sequence + dome; dome loop after 2 ticks; dome break on shatter or blast | 33712+7413; 7411; 7412 | P; I; I | guide struct 28932 (33759/120841); 7411/7412 = the dome's own base-5102 loop/hold sequences | `rakshafx detonation`, `domeGfx`, `domeLoopGfx`, `domeBreakGfx` |
| Break free | NPC sequence on the shackled form; Shackles loc break | 33723; LOC 33724 | I | 240 cycles each; order "chain break" < "chained idle"; 33724 on the Shackles base 5059 | `rakshafx breakFree`, `shacklesBreak` |
| Re-shackled | Shackles loc idle restored | LOC 33722 | P (loc definition anim) | Shackles 118562 own animation | `rakshafx shacklesIdle` |
| Phase 4 | gate opens / closes; trapped roar at "NO! RELEASE ME!" | LOC 33744 / 33745; 33716 | I; I-low | gate base 5043 (idle 33746), order close < idle < open; 33716 order between range and siphon | `rakshafx gateOpen`, `gateClose`, `trapped` |
| Death | death sequence; subdued form after 13 ticks (death idle 33701) | 33700 | I | priority 45 = subdued idle, 390 cycles, order death < death idle | `rakshafx death` |
| Inner power | buff bar entry + 30 s countdown | struct 45036 | P (client scripts) | 10624 toggle, 11073 case -> varc 6869 written by 4252 | walk onto shattered anima in phase 4 |

P = CACHE-PROVEN, I = INFERRED (wired). `rakshafx` = `;;nxt boss rakshafx`.

## 4. UNBOUND and why
| id | why | live preview |
|---|---|---|
| 33704 | base 5100, replyMode 1 like the autos, 90 cycles, no sound; allocation puts it between magic and melee (second melee "lunge"?) - one role per style is wired | `;;nxt boss rakshafx seq 33704` |
| 33707 | base 5100, charge sounds + footsteps, 60-cycle loop: the charge run - the charge is an instant reposition, so a run loop would run in place | `;;nxt boss rakshafx seq 33707` |
| 33717 | base 5100, 90 cycles, no sound; role not derived | `;;nxt boss rakshafx seq 33717` |
| 7397 | the looping mind-flay effect (model 120916, 52-cycle loop tail): a looping spot on a player cannot be ended safely (slot order) | not allow-listed |

## 5. LIMIT (see `LIMITATIONS.md`)
- NPC force movement (charge run, walk to the energy-wave centre, the phase-4 charge onto the grate) - instant
  repositions (pending ledger R9). A teleported NPC reaches the players' NPC list a tick later, so the phase-4 charge
  sequence is not shown; the trapped roar two ticks later is.
- Boss HUD overlay 1181 (struct 45037), the dome's life-point display and the detonation charge bar above Raksha:
  `Native950BossHud` is C0 and `bar()` is unsupported (DECISIONS #5).
- Inner power stack count (script 11077 -> varp 9668): the ALLOW_LIST id binding table does not declare varp 9668, so
  `Native950BossPresentation.var` would be dropped; only the icon and countdown are shown. Shadow infused power/hide and
  Siphoned energy (45034/45033/45035) belong to Raksha's target panel.
- Voice lines / Keeper audio: the facade refuses sounds (sequence-embedded sounds play with their sequences).

## 6. Timing changes (my boss files only)
- `profiles.tsv`: deathAnim/deathTicks 27352 = 33700/13 (the subdued form arrives when the death ends), 27354 pool =
  33741/3, 27355 manifestation = 32788/5.
- `attacks.tsv` `const:waveDelay` = 6 (APX-raksha-20): the waves follow the 180-cycle siphon sequence ("siphons health
  from the pools and then sends out energy waves"); waves at +6, +8, ..., +14, the 90 % reduction until +15.
- APX-raksha-21 projectile heights (110 -> 31, bombs to 0), APX-raksha-22 the anchor sequence plays 2 ticks before the
  first phase-3 auto when a manifestation is summoned.
- Stomp end plays one tick before the last rock lands so it never overwrites the next attack's sequence.
- Everything else keeps the first-pass damage ticks; projectiles are shaped to land on them
  (`landing()`: leave ticks-1 ticks later and fly one tick with the presentation's own `delay + distance*30/(speed/10)`).

## 7. Shared-file insertions (all marked `// BOSSES10-VIS raksha:`)
1. `Native950BossPresentation.graphic`: `spotanim == -1` on a battle member queues a slot clear (no id admitted) - ends
   the looping cache spots (bombardment launch 7404, stomp dust 7395). The allow-list is not loosened.
2. `Native950BossPresentation` GRAPHICS marks: `Map<Graphics,List<Mark>>` + identity check over the list. `Graphics`
   has value equality, so the same spot queued on two players in one tick (duo magic impact, bomb stun, mind flay) kept
   only the last mark and the first player's spot was refused (`effects=15` in the first-pass duo run, now `{}`).
3. `Native950BuffBar.DRIVEN`: `45036 -> {SIDE_BUFF, ROUTE_DURATION}` (verified by its own `verifyCacheBindings`: side,
   sort keys, timer flag 8112, name).

## 8. Tests
| test | result |
|---|---|
| `Native950BRakshaVisualsAcceptance` (new, 69 checks: decoded NPC_INFO sequence/spot blocks, PLAYER_INFO spots, MAP_PROJANIM graphic + end cycle = damage tick, MAP_ANIM, LOC_ANIM, RUNCLIENTSCRIPT 10624/4252; solo + duo; the rakshafx previews) | PASS (3 consecutive runs of the final version) |
| `Native950BRakshaAcceptance` (first pass, 64 checks; subdued wait updated for the 13-tick death) | PASS |
| `Native950BRakshaTest` (13: + projectile landing for every offset/telegraph, role table) | OK |
| BossSeam, BossData, BossRoster, BossRewards, BossWorld (gate.sh accept, branch full build) | all PASS |
| regression subset for the shared presentation change: Araxxor, Kalphite King/Queen, Legiones, QBD, Telos, KBD, Magister, Mole, Corp/Chaos, Bork, Demon Flash Mob, Zamorak, Dagannoth Kings, GWD1 | 15/15 PASS |
| negative control: the visuals acceptance on master classes + master resources | FAILS by assertion at its first visual check ("break free: NPC_INFO carries sequence 33723 on the wake tick"; master binds nothing) |
| JUnit gate (gate.sh junit, all 331 suites, branch full build) | OK (3,107 tests = merged-master 3,105 + 2 new Raksha tests) |
| `q_compile_full v-raksha` (final tree, out/v-raksha-final-full) | OK |
| `q_check_eol v-raksha` | 0 rewritten |

## 9. LIVE checks needed (in the user's client)
1. `;;nxt boss rakshafx magic|ranged|melee` - do the three autos look like "shadow ball / spikes / lunge-bite"? If ranged
   and melee are swapped, swap `melee`/`ranged` in fx.properties (33702/33705). Also try `seq 33704` (second melee?).
2. `siphon`, `siphonLoop`, `siphonEnd` + `siphonGfx`, `waveGfx` - energy waves; `anchor`, `trapped`, `stompEnd`.
3. `bombTarget` (arrows), `rockFall`, `rockImpact`, `bombStun`, `flayGfx`, `orbGfx`, `bombCloud` on your tile / you.
4. `domeGfx` then `domeLoopGfx` then `domeBreakGfx`; `breakFree` + `shacklesBreak` on the shackled form, `shacklesIdle`.
5. `gateOpen` / `gateClose` on the Security gate, `craneDrip` on the four cranes.
6. `manifestAttack`/`manifestFrenzy` in phase 3; the pool death when a pool is destroyed; `death` (33700) on Raksha.
7. Projectile heights (APX-raksha-21) and whether a looping spot really loops on this client (7404, 7395, 7411, 7401).
