# Zemouregal & Vorkath - VISUALS pass report (agent `v-vorkath`, module 151, key `zemouregal-vorkath`)

Branch `q/v-vorkath` in `temp/bosses10/wt/v-vorkath` (base merged master 1538029), commits e0876fd, c3e6778. First pass: `status/vorkath-report.md`.
Scratch evidence (probes, decoded clips, sequence/spot census): `temp/bosses10/status/v-vorkath-scratch/` (`Vv*.java`, `clipparse.py`,
`rigmotion.py`, `seqs.tsv` = every 950 sequence with its skeleton, `spots.tsv` = every spotanim with model/sequence/skeleton).

## 1. Summary
Every Vorkath and Zemouregal attack now animates on the tick it starts and lands on the tick its animation delivers it: 9 Vorkath
sequences (auto, Zonal Ice Breath, dragonfire, pools, the turn on Zemouregal, Ice Barrage take-off / barrage return / shot-down
return, phase-4 fly-off), 7 Zemouregal ability sequences with their cast / impact / projectile effects, the ice spikes (marked then
erupting, two sets), Zemouregal's bone spikes, the purple / green pools (appear, renewed loop, vanish), the undead giant's
attack / block / death and the skeleton / zombie minions' block / death. The Ice Barrage is now a real flight: Vorkath takes off
(visible, untargetable), is hidden from every viewer while away, and comes back with the barrage flight or the shot-down fall.
Approximated tick timings were re-cut to the animations (`APX-zv-visuals`). Every id is an evidence-carrying `presentation.tsv`
row whose note names its role (`role=vorkath.auto; INFERRED ...`); the scripts ask for roles, never literal ids.
Nothing is CACHE-PROVEN in the brief's sense (no typed param names these roles); all wired ids are INFERRED and listed with a
preview command below. The one typed animation param on the bosses (Zemouregal p9202 = 35670) is on the wrong rig and stays UNBOUND.

## 2. Evidence method
1. **Typed params** (census of every param of 30690/30691/30692/31011, minions 30664-30689, their structs): only Zemouregal carries
   typed values - p9202 ANIMATION = 35670, p9012/p9013 type 209 = 16831890/16831891 (sound refs, index 14 groups 54674/54675).
   35670 runs on skeleton 5234, the Necromancy **effect** rig used only by spotanims (player cast/impact effects 7853+), and no
   spotanim plays it; Zemouregal's render uses framebase 3185 - so it is not wired (UNBOUND, role unknown).
2. **Skeleton compatibility, decoded from the cache.** Legacy sequences: first frame in index 48, framebase = bytes 1-2. Animaya
   sequences (opcode 25 = clip id): index 56 group clip file 0 = `u8 version, u16 skeleton, u32 duration, u8, u16 curveCount`, then
   curves `u8 type, signed smart bone, u8 channel (1-3 rotation, 4-6 translation, 7-9 scale), u16 keyframes + 4 bytes, keyframes of
   22 bytes (i16 time, f32 value, 4 f32 tangents)` - the parser walks every Vorkath/minion clip exactly to its last byte
   (`clipparse.py`). Vorkath render 4738 -> stand 35609 -> clip 1881 -> **skeleton 5241**, which animates exactly 25 sequences
   (35609-35612, 35690-35703, 35810-35816). Zemouregal render 3401 -> stand 25993 -> **framebase 3185** (283 sequences; the new ones
   are 35655-35664). Undead giant 4734 -> 5240 (35613-35622), skeletons 4681 -> 5207, zombies 4685 -> 5208.
3. **Role by motion**: the body bone's (bone 1) vertical/forward translation through each Vorkath clip (`rigmotion.py`): idle 1068;
   35699 rises to ~2900 (hover) and dives to 796 (slam); 35702/35703 end airborne and leaving (take-offs); 35700 starts at 26704
   high and 31162 away, hovers ~9000 then lands (barrage return); 35701 starts in the sky, crashes to 554 (below standing) and gets
   up (shot down); 35611/35811 are lying poses, 35810 collapses, 35612/35816 rise from lying; 35693-35698 stay grounded.
   Minions: the only clip whose body drops to the ground and stays = death; 30-cycle recoils = block.
4. **Role by sound table** (each sequence's opcode-13 table, frame -> sound id): Zemouregal's 35655-35664 play the very sounds of
   the player's Necromancy abilities whose ability structs name the player sequences (48297 p2914 Finger of Death 35458 = sound
   56439 = 35657; Soul Sap 56456; Soul Strike 56459; Death Skulls 56431; Volley 56480; Blood Siphon 56411/56416; basic 56402).
   Vorkath: 57042 charge + 57040/57041 exhale in the breath clips (35695/35696/35697, and inside 35699), 57080 wing beats while
   hovering, 57030 feet/landing thumps, 57063 the ballista impact in 35701 - which also gives the in-animation event ticks.
5. **Allocation**: Vorkath's effect spotanims 8085-8114 (rigs 5246-5248, models 131826-131852), Zemouregal's 8030-8084 (Zemouregal-
   colour copies of the player Necromancy effects: same sequences, recoloured models 131221-131240 / 131858-131870).
6. **Wiki GIF lengths** (corroboration only, via the imageinfo API): auto 2.71 s, Spikes 11.71 s, Dragon Breath 5.91 s, Pools 5.88 s,
   Zemouregal Attack 5.70 s, Ice Barrage fail 7.92 s / succeed 8.71 s.

## 3. Every visual
Preview: sequences on any NPC with `;;npcanim <seq> Vorkath|Zemouregal|Undead giant` (within 12 tiles); inside a live boss phase
`;;nxt boss zvvis <role>` replays a role on its natural target and `;;nxt boss zvvis spot <id> [vorkath|zemouregal|me|tile]` shows any
listed spot (including the preview-only candidates). All grades INFERRED (wired).

| attack / phase | id(s) | evidence | preview |
|---|---|---|---|
| Vorkath auto (magic, all players) | SEQ 35693, hit +2 | 5241, 90 cycles grounded; ice cast sound 57043 at cycle 58 = tick 2 = the telegraph | `;;npcanim 35693 Vorkath` / `zvvis vorkath.auto` |
| Zonal Ice Breath | SEQ 35699 (13 ticks) | hover 1068->2937, exhale 57040@142, ice 57014@170, dive to 796 + thump 57030@353 | `;;npcanim 35699 Vorkath` |
| - ice spikes, first set | SPOT 8096 marked at +3, 8097 + 8098 erupting at +6 (tile) | rig 5248: 8096 seq 35712 = 90 cycles = the 3-tick telegraph; 8097 spike mesh 131846 with a 35-cycle eruption | `zvvis vorkath.icespikes.first.burst` |
| - ice spikes, second set | SPOT 8103 at +5, 8101 + 8102 at +8 | twins (8101 = 16 KB spike mesh 131844) | `zvvis vorkath.icespikes.second.burst` |
| - slam | damage at +12 (no spot) | body dive + landing thump at cycle 353 | - |
| Dragon breath | SEQ 35696 (10 ticks), hit +4 | 300-cycle grounded breath, charge 57042@8, exhale 57040@113 | `;;npcanim 35696 Vorkath` |
| Pools | SEQ 35698 (9 ticks); pools land +4 | rears up (1305) and spits, 57010@78 | `;;npcanim 35698 Vorkath` |
| - purple pools | SPOT 8093 appear -> 8094 loop (renewed every 5 ticks) -> 8095 vanish (tile) | one mesh 131837 carrying 450/150/90-cycle appear/loop/end on rig 5247 | `zvvis vorkath.pool.purple.appear` |
| - green pools (alternate sets) | SPOT 8110 -> 8111 (every 6) -> 8112 | mesh 131838 with 270/165/90 | `zvvis vorkath.pool.green.appear` |
| Turn on Zemouregal (75 % / 50 %) | SEQ 35695 (9 ticks), 10,000 at +2 | grounded breath, exhale 57040@73; faces Zemouregal | `;;npcanim 35695 Vorkath` |
| Ice Barrage take-off | SEQ 35702, hidden from +3 | ends airborne 4546 and 3380 away | `;;npcanim 35702 Vorkath` |
| Ice Barrage unanswered | SEQ 35700 on return (+12), cast +5, touchdown +8 | starts 26704 up / 31162 away, hovers ~9000 (sounds 56991@127, 57065@146), lands at cycle 230 | `;;npcanim 35700 Vorkath` |
| Ice Barrage shot down | SEQ 35701 on return, bolt +1 (10,000), crash +5, stunned to +12 | impact sound 57063@36, crash to 554 at cycle 150-180, up by 360 | `;;npcanim 35701 Vorkath` |
| Phase 4 fly-off | SEQ 35703, removed at +8 | push-off, wing beats 57024-57027, rises to 4820 and leaves | `;;npcanim 35703 Vorkath` |
| Zemouregal Necromancy | SEQ 35655 + SPOT 8067 on him; impact 7854 on the target at the hit | sound 56402 = player basic; 8067 = model 130451 (basic cast model) with 35665 (same 22 frames); 7854 = p2933 of 35632 (the block's basic copy) | `;;npcanim 35655 Zemouregal` / `zvvis zemouregal.necromancy.cast` |
| Soul Sap | SEQ 35656 + 8068; impact 8046 | sound 56456; 8068 model 131230 (Zemouregal-colour Soul Sap cast) with 35666 (28 frames); 8046 = colour copy of 7864 | `;;npcanim 35656 Zemouregal` |
| Soul Strike | SEQ 35658 + 8053; projectile 8055 landing by +1; impact 8054 | sound 56459; colour copies of struct 48299 p2920/p2940/p2933 | `zvvis zemouregal.soulstrike.projectile` |
| Volley of Souls | SEQ 35660; one soul 8062 per hit (a tick apart); impact 8061 | sound 56480; copies of 35469 p2940 / 48301 p2933 | `;;npcanim 35660 Zemouregal` |
| Finger of Death | SEQ 35657; impact 7862 | sound 56439 = struct 48297's 35458; 7862 = 48297 p2933 (no Zemouregal-colour FoD exists) | `;;npcanim 35657 Zemouregal` |
| Death Skulls | SEQ 35659 + 8080; skull 8081 flying to the target and on each bounce (lands by +2) | sound 56431; 8080 = 35667 (34 frames = 35659); 8081 = skull mesh 131858 with a 3-frame loop | `zvvis zemouregal.deathskulls.projectile` |
| Blood Siphon | SEQ 35661 + 8082 | sounds 56411/56416 = 48309's 35482; 8082 = model 130404 of 48309 p2920 | `;;npcanim 35661 Zemouregal` |
| Bone Spikes | SPOT 8065 on every player's tile at the damage tick (+4) | 37 KB mesh in Zemouregal's effect range, paired with none of his ability animations | `zvvis zemouregal.bonespikes.burst` |
| Undead giant | attack 35613, block 35618, death 35617 (death ticks 9) | rig 5240 (in the block); 35617 drops 603->132 and stays; 35618 30-cycle recoil; 35613 the family's attack motion | `;;npcanim 35617 Undead giant` |
| Skeleton minions / guards / horde | block 35212, death 35211 (death ticks 4) | rig 5207; 35211 the rig's only collapse | `;;npcanim 35211 Skeleton` |
| Zombie minions / guards / horde, empowering zombie | block 35254, death 35251 (death ticks 5) | rig 5208; 35251 collapse | `;;npcanim 35251 Zombie` |

Timings (`attacks.tsv`, `APX-zv-visuals`): iceBreathWindupTicks 3, iceSlamTicks 12, iceBreathTicks 13, dragonfireTicks 10, Dragon
breath telegraph 2 -> 4, poolsTicks 9, poolLandTicks 2 -> 4, turnHitTicks 2, turnTicks 9, takeoffTicks 3, barrageCastTicks 5,
barrageLandTicks 8, barrageTicks 9, shotDownHitTicks 1, shotDownCrashTicks 5, ballistaStunTicks 5 -> 12, fleeTicks 8. Pool loop
cadence comes from the spots' own sequence lengths at runtime. Mechanics otherwise unchanged; the second spike set is now aimed where
the players stand when it is marked (it was the first set's tiles).

## 4. UNBOUND and why
- Vorkath spots 8085-8088 (four particle models on a 6-frame loop - projectile-like), 8089 (+ identical 8090/8091, 15 KB mesh,
  180 cycles), 8099/8100/8104/8105 (270/300-cycle stages of the spike rig), 8106-8109, 8113, 8114: the auto projectile, the dragonfire
  "blue orb" and blast, the "rings of ice", the slam shockwave and the barrage impact are among them but no evidence separates the
  roles. They are allow-listed as preview-only rows (`zvvis spot <id>`), never emitted by the fight.
- 8066 (bone spikes twin), the grey bone-spike telegraph (no candidate), Zemouregal's residual souls 8069-8073 / volley souls
  8075-8079 (a persistent orbit needs continuous one-shot spots - not faithful), Touch of Death 35664 (no such server attack),
  35662/35663 (Blood Siphon part clips), 35670 (see 2.1).
- Vorkath 35694 (90-cycle, pained roar 57072 + wing beat: a hit reaction, unproven), 35697 (35696's motion with exhale 57041),
  35610 (BAS idle variant, client-driven), 35611/35811/35812-35815 (lying / downed loops), 35810 + 35816 (collapse from standing,
  rise from lying: allocated with the 11 Dec 2023 "shot down if the ballista fires just as Vorkath starts flying" change, which the
  server does not model - a ballista fired during the take-off primes the return shot instead).
- Skeleton / zombie attack swings (seven 60-90 cycle candidates per rig), ghost healer / haunting ghost (rig 4259), phantoms and
  the skeletal shielder (player skeleton; its dome around Vorkath has no identified spot).
- Ballista bolt: the ballista loc stands on plane 3 of the fort wall; the facade's projectile needs one plane.
- HUD: power meter, Empowerment buff 49071, boss bar and sounds - the facade refuses BAR/BUFF/IFACE/SOUND ("unsupported"); LIMIT.

## 5. Shared-file insertions
None. Branch diff = 13 own files: `C/Native950BZemouregalVorkath{,Fight,Vorkath,Zemouregal,Acceptance}.java` (modified),
`C/Native950BZemouregalVorkathVisuals{,Acceptance}.java` (new), `T/Native950BZemouregalVorkathVisualsTest.java` (new),
`R/bosses/zemouregal-vorkath/{presentation.tsv, pins.properties, profiles.tsv, attacks.tsv, LIMITATIONS.md}`.
Framework hooks used as designed: the module's `visible(viewer, npc)` hides Vorkath while he is away; the encounter's
`wantsIdleTicks` keeps his flight running when nobody is engaged; `Native950BossDevCommand.register("zvvis", ...)`.

## 6. Tests
| test | result |
|---|---|
| `q_compile_full v-vorkath` | OK |
| JUnit `Native950BZemouregalVorkathVisualsTest` (roles -> ids/kinds, projectile landing geometry, impact rebuild keeps the stun/bind) + `Native950BZemouregalVorkathTest` | OK (9) |
| JUnit gate (`gate.sh junit`, every suite, out/v-vorkath-full) | OK (3,108 tests, 332 suites) = merged-master 3,105 + this branch's 3 |
| `Native950BZemouregalVorkathVisualsAcceptance` (8 scenarios, real encrypted input, NPC_INFO / PLAYER_INFO / MAP_PROJANIM / MAP_ANIM decoded against independently encoded patterns, per-tick event alignment, no presentation refusals) | PASS 130 checks |
| `Native950BZemouregalVorkathAcceptance` (first pass; two waits adjusted: the turn damage +2, the fly-off +8) | PASS 76 checks |
| `gate.sh accept`: BossSeam, BossData, BossRoster, BossRewards, BossWorld + both Vorkath acceptances | 7/7 PASS (`out/v-vorkath-logs/gate-accept.txt`) |
| Negative control: the visuals acceptance compiles against master classes only (O') | master code + master data: 8/8 scenarios FAIL by name (no roles); master code + this branch's data: 7/8 FAIL (every wire scenario: no sequence/spot on the wire; only the pure-data scenario passes) - `out/v-vorkath-logs/negative*.log` |
| `q_check_eol v-vorkath` | 0 rewritten files |

## 7. Needs a LIVE check (the user's client)
Every INFERRED row above, in particular: Vorkath's take-off/return/shot-down/fly-off clips (the NPC hides for 9 ticks and must
reappear mid-air), the ice-spike and pool tile effects' scale on the ground, Zemouregal's effects on his taller model (the cast
spots were built for his rig), the skull projectile, and the giant / skeleton / zombie deaths. Commands: `;;nxt boss zvvis`,
`;;nxt boss zvvis <role>`, `;;nxt boss zvvis spot <id> tile|me|vorkath|zemouregal`, `;;npcanim <seq> <name>`.
