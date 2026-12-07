# Zamorak, Lord of Chaos - BOSSES10 VISUALS report (agent `v-zamorak`, module 152, key `zamorak`)

Branch `q/v-zamorak` (worktree `temp/bosses10/wt/v-zamorak`, base merged master 1538029). Commits 4e75938 (wiring),
b7ff013 (acceptance), b569efd (preview checks, LIMITATIONS) + the report commit. Probes and logs:
`temp/bosses10/out/v-zamorak-scratch/` (ZvScan, ZvRefs, ZvSound, ZvSoundUse, ZvSpotBySeq, ZvRenderNpcs, ZvParamType;
scan1/scan2/refs1 outputs; vis*.log, neg.log).

## 1. What changed

- New `Native950BZamorakVisuals` (own file): every id with its evidence, facade-only helpers (`f.animate`, `f.graphic`,
  `f.projectile`), projectile geometry that lands on the damage tick, and the live-check preview
  `;;nxt boss zamorakfx <role>` (registered from the module's static initialiser; visuals only, no damage; unlisted ids
  are refused by the facade).
- Wired into `Native950BZamorakFight` (autos, defeat), `...Mechanics` (Flames, Tomb, Cage, Decimate + release, Rune of
  Destruction, pad siphon, phase-7 fireballs / charge / rune projectiles / stumble / recover / slam / blasts),
  `...Adds` (demon attack/block/death, channeller block).
- Data: 48 new `presentation.tsv` rows (SEQ/SPOT/PROJ, sha256-pinned, evidence `a`, note carries the grade);
  `profiles.tsv` 29295 attackAnim 18269 (engine swing), deathTicks 23762 = 11 (34913 is 330 cycles) and 25086 = 5 (34828
  is 150 cycles); `attacks.tsv` `const:cageBarrage1..3Ticks` = 5/6/8 (the Cage barrage now lands on seq 34905's three
  barrage frames instead of "2 ticks apart"; APX-zamorak-5 updated). `LIMITATIONS.md` updated (APX-zamorak-1/5, new
  APX-zamorak-20 projectile heights, visuals LIMIT rewritten).

## 2. How the ids were found (strongest evidence first)

1. **Typed params / structs.** Tactics structs of enum 11982 (Beasts 46290 p4831), param 4835 typed ANIMATION: 26 -> 34903,
   3439 -> 34904, 3705 -> 34905, 524 and 3708 -> 34910, 3523 -> 34911; struct 46257 -> 34894 (dormant idle) and 34936
   (rune-symbol sequence). Chaos witch channeller 29295: NPC p2816 = weapon struct 14938 -> p2914 18269 / p2917 18292
   (ANIMATION). NPC param 2098 (ANIMATION) is the death slot (every value in the cache has loop offset 1) and param 3325
   (SPOTANIM) its effect: Chronozon 14550/17342 - render 4630, the Chaos Demon's render - carries 34828 / 7661. A full
   reverse-reference sweep (every struct, enum, NPC, item and sequence param) found no other typed reference to Zamorak's
   sequences or spots (`refs1.txt`); sequence 34846's SPOTANIM params 2920/2940 = 7691/7692 are a player-side animation of
   unknown role.
2. **Skeleton.** Animaya keyframe sets (SeqType opcode 25 -> index 56 file 0, bytes 1-2) give the skeleton: Zamorak's
   render 4639 stand 34891 is skeleton **5186**, and the whole cache has exactly **25** sequences on it, 34891..34915
   (render 4632's 34894 included). Chaos Demon render 4630 stand 29876 = skeleton **5183** (29876, 34821..34828). Nothing
   outside those sets was considered for those NPCs; `compatibleWithRender` holds for all of them.
3. **Allocation + timing.** The Zamorak FX batch: spot models 126187..126211 animated by legacy frame archives
   33019..33044 created in model order, spot ids 7686..7747, spot sequences 34920..34944 allocated straight after the
   skeleton block. Spots whose sequence length equals a Zamorak sequence were matched to it: 7719/7720/7721..7725 =
   241/210/330,180,60,30,60 cycles against 34903/34910/34905..34909 (same order), 7745..7747 = 330/240 loop/60 against
   34913..34915, 7729 (120, looping) against Decimate 34911 (120, looping). The two auto families: 7711..7713 (skeletal
   spikes, skeleton 5189) and 7715..7717 (fireball model 126210), both 120/90/60 cycles = the two auto triples, each with a
   30-cycle projectile (7714 on the projectile skeleton 5134, 7718 looping).
   Caveat: the spike models 125802/125804 sit in the NPC model range right after the ED4 hellhound's 125799/125801; their
   sequences 34916..34919 were allocated after Zamorak's block, come in Zamorak's three auto speeds, and no NPC render uses
   skeleton 5189 - so they are taken as Zamorak's, but this is the weakest family link (live check 1).
4. **Sounds** (sequence sound tables, sound ids = value >> 8, cache index 14 JAGA headers): the autos' sound families
   55343..55345 / 55349..55351, the Cage's burst 55352 and barrage 55354 (shared by 34906/34907/34908), the demon rig's legacy
   families (4427..4430 attack = legacy demon attacks 14380/14392/16990; 4419..4431 hit; 4421/4441 death = 16988/20692).
5. Client scripts: the boss HUD (struct 46256) and buff structs (41787/41788/41806/41807) are script-driven but not bound
   by the framework (section 4).

## 3. Visual table

Preview: `;;nxt boss zamorak tp`, enter (chest Teleport / entrance), kill the six channellers (`;;god` helps), stand within
15 tiles of Zamorak (NPC view distance), then `;;nxt boss zamorakfx <role>`; any sequence on Zamorak also with
`;;npcanim <seq> Zamorak` (works for unlisted candidates too).

| attack / phase | ids | grade | evidence | preview |
|---|---|---|---|---|
| dormant idle (NPC 23164) | seq 34894 | CACHE-PROVEN | render 4632 stand; struct 46257 p4835 | automatic (render) |
| magic auto (left-hand fireball) cadence 5+ / 4 / 3- | seq 34899 / 34900 / 34901, hand spot 7715 / 7716 / 7717, projectile 7718 | INFERRED | skeleton 5186; fireball family 126210 (120/90/60 + 30-cycle projectile); allocation and set order; longer sound family | `zamorakfx magic [cadence]` |
| ranged auto (right-hand spikes) | seq 34896 / 34897 / 34898, hand spot 7711 / 7712 / 7713, projectile 7714 | INFERRED | skeleton 5186; spike family 125802..125804 (skeleton 5189 120/90/60, projectile skeleton 5134) | `zamorakfx ranged [cadence]` |
| auto timing | launch on the variant's sound frame (magic 25/18/11, ranged 39/21/18 cycles), arrival <= 59 cycles, hit on tick +2 | derived | sequence sound frames; geometry speed per distance | acceptance-asserted |
| Flames of Zamorak + last-stand slam | seq 34910, spots 7720 + 7686 | seq CACHE-PROVEN (structs 524/3708); spots INFERRED | 7720/7686 sequences 210 cycles = 34910; 7686 priority 40 = 34910's | `zamorakfx flames` |
| Infernal Tomb | seq 34904, spot 7709; player's rune symbol 7733..7743 (first pass) | seq CACHE-PROVEN (3439); 7709 INFERRED; symbols CACHE-PROVEN (46257) | 7709 = 180 cycles = 34904 | `zamorakfx tomb` |
| Adrenaline Cage (tactics "Chaos blast") | seq 34905, spot 7721; barrage lands ticks 5/6/8 | seq CACHE-PROVEN (3705); 7721 INFERRED | 7721 = 330 = 34905; barrage = 34905 sound frames 141/194/235 | `zamorakfx cage` |
| Decimate channel (and phase-7 world-ending charge) | seq 34911, spots 7729 + 7728 | seq CACHE-PROVEN (3523; charge role INFERRED); spots INFERRED | 7729 120 looping = 34911; 7728 22-tick loop, same sphere model 126194 | `zamorakfx decimate` |
| Decimate released ("FEEL THE RAGE OF A GOD") | seq 34912, spot 7696 | INFERRED | priority 40 over 35, roar 54950; 7696 = sphere model burst | `zamorakfx release` |
| Rune of Destruction | seq 34903, spot 7719 | seq CACHE-PROVEN (26); 7719 INFERRED | 7719 241 cycles ~ 34903 240 | `zamorakfx destruction` |
| rune pad charged: siphon | seq 34895 + the pad's symbol one-shot (7734..7744, seq 34937) on Zamorak; pad symbol tile graphic (first pass) | INFERRED | 34895 = 140 cycles = 34937; 4.67 t within the 5-tick pause | `zamorakfx siphon <1-6>` |
| phase-7 magic attacks | 34899 + 7715 + 7718 | INFERRED | as the magic auto | `zamorakfx magic 5` |
| phase-7 runes to disrupt fly to Zamorak | projectiles 7733/7735/7737/7739/7741/7743 (rune -> Zamorak), then the symbol on him | ids CACHE-PROVEN (46257), projectile role INFERRED | wiki "runes will fly towards Zamorak" | in the fight |
| phase-7 stumble (severed) | seq 34914 (loops), spot 7746 | INFERRED | priority-45 trio; 240 looping = 7746 240 looping | `zamorakfx stumble` |
| phase-7 recover (2 ticks before the slam) | seq 34915, spot 7747 | INFERRED | 60 = 60, same model 126205 as 7746 | `zamorakfx recover` |
| phase-7 blast of energy (100%) | seq 34906, spot 7722 | INFERRED | chaos-blast cut; Cage burst sound; 7722 180 = 180 | `zamorakfx blast` |
| phase-7 four blasts (25-50%) | seq 34907, spot 7723 (each, 2 ticks apart) | INFERRED | Cage barrage sound; 7723 60 = 60 | `zamorakfx smallblast` |
| blasts end | seq 34909, spot 7725 | INFERRED | silent 60; 7725 60 | `zamorakfx blastend` |
| defeat (phase 6 or 7 kill) | seq 34913, spot 7745; NPC hides after 11 ticks | INFERRED | priority 45, 330 cycles, one-off sound 55378; 7745 330 | `zamorakfx defeat` |
| Chaos Demon claw | seq 34824 | INFERRED | skeleton 5183; legacy demon attack sound family | `zamorakfx demon attack` |
| Chaos Demon hit | seq 34823 | INFERRED | skeleton 5183; legacy demon hit sound family, 30 cycles | `zamorakfx demon block` |
| Chaos Demon death | seq 34828 + spot 7661; hides after 5 ticks | CACHE-PROVEN on the same render (Chronozon p2098/p3325) | both 150 cycles, loop offset 1; death sound family | `zamorakfx demon death` |
| chaos witch channeller 29295 attack / hit | 18269 (profile attackAnim, engine swing) / 18292 (facade) | CACHE-PROVEN | p2816 -> struct 14938 p2914/p2917; compatibleWithRender(2699) | `;;npcanim 18269 Chaos witch`, `;;npcanim 18292 Chaos witch` |

## 4. UNBOUND / LIMIT (and why)

- **Floor telegraphs**: black-flame line, Rune of Destruction markings and rotating sludge, the Cage circle/arrows, chaos
  traps, pad charging and the green beam, the Tomb's "red crackles": no cache link to a role. Unused batch spots 7710 (1 t),
  7724 (30 cycles, the 34908 twin), 7726 (30), 7727 (60), 7730 (90, generic impact sound 37208), 7731/7732 (90/30) are the
  candidates (auto impacts on the player are among them); left unlisted, preview with `;;npcanim` is not possible for spots.
- **Sequences 34902** (120 cycles, sound 55346 between the two auto families: melee or a phase-7 variant) and **34908**
  (30-cycle blast): no role evidence. `;;npcanim 34902 Zamorak`.
- **Transitions**: HEED MY CALL, last-stand start (drag to Infernus), fight start (the engage) - no sequence left for them.
- **Infernus witch 25650, Lifeweaver 29229, Protector 29230** (render 2687, animaya): their weapon struct 14938 is
  legacy-frame and `compatibleWithRender` refuses it; no animaya sequence is linked. Channeller deaths: none.
- **Player-side**: Realm Movement (extra action button unbound; 34846 + 7691/7692 are the likely candidates by their typed
  params but the role is unproven), the green signature spores.
- **Boss HUD** (struct 46256: name, 300,000 LP, thresholds 84/68/52/36/20, bar colour 16725815): `Native950BossHud` is a
  no-op (DECISIONS #5). **Buff icons** (Choking 41787, Inner Chaos 41788, Flames of Zamorak 41806, Shrouded in flames
  41807): would need `Native950BuffBar.DRIVEN` rows + buff-bar pins (shared) and the 11077 stack variables - not done.
- **Sounds**: no SOUND primitive; the wired sequences carry their own sound tables (client-side).
- **View distance**: NPC_INFO sends NPCs within 15 tiles (`Native950NpcInfo.DEFAULT_VIEW_DISTANCE`); pads are 20+ tiles from
  Zamorak, so a player on a pad does not see his visuals (framework).

## 5. Shared-file insertions

None. Only own files: `Native950BZamorak*.java`, `resources/native950/bosses/zamorak/*`; the dev subcommand is registered
through the existing `Native950BossDevCommand.register` API from the module's own file.

## 6. Tests and results

- `q_compile_full v-zamorak`: OK. `q_check_eol v-zamorak`: 0 rewritten files.
- `Native950BZamorakVisualsAcceptance` (new): PASS, 106 checks. Real encrypted session, production ticks, decrypted
  frames: every wired row allow-listed and pinned; channeller 18269 swing and 18292 flinch; both autos (sequence of the
  cadence variant, hand spot, MAP_PROJANIM leaving on the release frame and arriving by cycle 59, player hit exactly two
  ticks later); preview command (flames on the wire, no damage; unlisted 7730 refused); pad siphon (seen by a second
  player next to Zamorak); Flames, Tomb (+ PLAYER_INFO symbol), Cage (barrage on ticks 5/6/8, nothing between), Decimate
  (+ release on the launch tick), Rune of Destruction; phase 7: fireball, charge, one rune projectile per rune to disrupt,
  demon claw on its hit tick, demon flinch, demon death + 7661, stumble on the sever tick, recover 2 ticks before the slam,
  slam, big blast, four small blasts, blasts end; defeat on the killing tick.
- Negative control: the same program compiled against master (out/base + master resources): FAIL, 6 of 6 visual scenarios
  (`out/v-zamorak-scratch/neg.log`).
- Gate accept (full classes of HEAD b569efd, label v-zamorak-final): Native950BZamorakVisualsAcceptance,
  Native950BZamorakAcceptance, BossSeam, BossData, BossRoster, BossRewards, BossWorld - 7/7 PASS.
- JUnit gate (full classes): OK (3105 tests, 331 suites) = the merged-master baseline; no new failures.

## 7. Live checks (user's client)

Every INFERRED row above, with its preview command; in particular: (1) magic vs ranged - if the fireball leaves the RIGHT
hand in `zamorakfx magic`, swap SEQ_MAGIC/SEQ_RANGED in `Native950BZamorakVisuals`; (2) the hand spots and projectiles
line up with the throw (release frames) and the projectile heights (APX-zamorak-20); (3) the body effects 7686/7696/7709/
7719..7729/7745..7747 appear on Zamorak (not offset); (4) 34913 reads as the defeat, 34914/34915 as stumble/recover; (5) the
demon's 34823/34824/34828 + 7661; (6) the channeller's legacy 18269/18292 render on its model.
