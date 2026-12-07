# v-nakatra - Nakatra, Devourer Eternal VISUALS pass (bosses10, module 148, key `nakatra`)

Branch `q/v-nakatra` (worktree `temp/bosses10/wt/v-nakatra`), base: merged master 1538029 + `q/int-sanctum` 605e0cb (fast-forward).
Commits: e8b3fe8 (wiring), cb5f3ac (visuals acceptance), 0cf7299 (live-check command), d9eec43 (LIMITATIONS). Probes and
their outputs: `temp/bosses10/scratch-v-nakatra/` (VnRender, VnFrames, VnSeqRange, VnPose, VnPoseScan, VnChain, VnOverlap,
VnSpots, VnSpotRaw, VnSnd, VnMesh (copied from v-mhekarnahz's VmMesh), VnLocs, pkg/VnPins, cs2find/cs2switch).

## 1. Summary
Before this pass Nakatra fought with no animation at all: chat lines, messages and the cache floor glyphs only.
She now has an animation for every attack. Soulfire, Crosswave, Hieroglyphs and Shockwave draw floor telegraphs whose
footprint is exactly the damage area, laid down on the tick the telegraph starts. Autos, Obliterate and Barrage show an
impact flash on the damage tick, and the Shockwave has a burst on Nakatra. The Barrage charge ends on the damage tick,
and she plays a disoriented loop and a recovery after Barrage. Nefthys, the gorilla and feline akhs, the volatile scarab
and the Avatar of Amascut animate too.
Everything is decoded from the encrypted wire in `Native950BNakatraVisualsAcceptance`: PASS, 150 checks. The acceptance
fails by name at the first wire check on master and on `q/int-sanctum`.

## 2. How the ids were found (evidence)
- **Nakatra's skeleton does not narrow anything.** Her stand 35988 (render 4754) is a legacy frame sequence on framebase 0.
  That is the shared humanoid/player base: frame archives are in index 48 and each frame's bytes 1-2 name its framebase in
  index 1. `compatibleWithRender(4754, x)` is true for every base-0 sequence.
- **Pose identity (the binding).** A whole-cache scan compared the first and last frame of every sequence with Nakatra's
  stand frames, byte for byte (`VnPoseScan`). Exactly eleven sequences start or end on her idle frame 0: 35989 35990 35991
  35992 35999 36001 36002 36003 36004 36054 36055. 36000 repeats frames 12-23 of 35999.
  - All of them are in her frame-archive block 33344-33357, next to her stand's 33349, and use sounds 57383-57400.
  - Nothing else in the cache begins or ends in her pose, so they are hers (cache-proven). Which attack each one plays is
    INFERRED.
- **Shapes (VnChain/VnOverlap).**
  - 35999 rises from idle into a loop from frame 12, 36000 is that loop, and 36001 leaves the loop back to idle in 2 ticks.
    That is a charge, a hold and a release.
  - 36054 goes from idle into a loop held from frame 20 (priority 5, silent). 36055 returns to idle in 1 tick.
  - 35992, 36002, 36003 and 36004 share one timing array: 5 ticks, four different motions.
  - 35997 and 35998 are one motion at 6 and 4 ticks. Their pose is not linked to her idle or to anything else, so they are
    UNBOUND.
- **Sound link.** 35991 plays sound 57322. So does 36049, the player's *Soulfire* special from Nakatra's own drop, the Roar
  of Awakening (wiki "Soulfire"). That makes 35991 her Soulfire cast.
- **Floor telegraphs (VnSpots/VnSpotRaw/VnMesh).** The Sanctum's telegraph spotanims are flat floor models animated on
  skeleton 5259. Decoded bounds:
  - strips 1, 3, 5 and 9 tiles wide by 27 long (133995, 133997, 133998, 133999);
  - concentric squares 3, 9, 15, 21 and 27 tiles across (133988, 133989, 133985, 133986, 133987).

  Nakatra's arena is 27x27: a 3x3 grid of 9x9 squares, with the shockwave rings at Chebyshev 0-1, 2-4, 5-7, 8-10 and
  11-13. The strips and squares fit it exactly, centred on a tile. Their sequences last 3 ticks (36150/36158/36178) or 4
  ticks (36162-36167, 36179). Those are the wiki delays from telegraph to damage: soulfire 3, hieroglyph and shockwave 4,
  hard-mode hieroglyph 3.
  - The spotanim definitions have no rotation opcode. The 28-byte variants add only a recolour or retexture.
  - The MAP_ANIM angle byte is unresearched, so an east-west lane is drawn as a row of squares of the lane's width.
- **Her spotanims.** Among all spotanim sequences, only two carry sounds from her block 57383-57400 (`VnSnd`):
  - 8210 (sequence 36051, sound 57397): a 12-tile emitter lasting 4 ticks;
  - 8220 (sequence 36112, sound 57392): a 1x1 flash lasting 0.7 ticks.
- **Minions.**
  - Gorilla (render 3626, framebase 3060) and feline (render 3625, framebase 3743) sequences are pose-linked to their own
    stands. Roles follow their priority: 20 for the attack, 45 plus a held last frame for the death.
  - Nefthys (render 4758) is animaya. Keyframe sets 1988 and 1973 sit on skeleton 5107, her stand's (index 56 bytes 1-2).
  - Avatar 35995 and 35996 are Sanctum-era sequences pose-linked to the avatar's stand 27651.
  - Volatile scarab 36040 is the Sanctum-block copy of scarab sequence 30698: same frame archive, same sound.

## 3. Visual table
Grades: CACHE-PROVEN, INFERRED (wired) and UNBOUND. Every wired id is a `presentation.tsv` row with SHA-256 pin and
evidence a.

`;;npcanim <seq> <name>` plays a sequence on the nearest matching NPC within 12 tiles. `;;nxt boss nakatra-step <step>`
makes Nakatra perform that rotation step at her next action in your fight: auto, soulfire, obliterate,
soulfire_scarabs, hieroglyphs2, obliterate_soulfire, hieroglyphs3, nefthys, crosswave, devour, shockwave. It is
local-only, like every `;;nxt` command.

### 3.1 Nakatra's animations and graphics
Every sequence in this table is cache-proven as hers by pose identity; the role and grade column gives the role inferred
for it.

| attack / phase | id(s) | role and grade | evidence | timing on the wire (acceptance) | preview |
|---|---|---|---|---|---|
| Magic auto | seq 35989 | INFERRED role | 5.0 t, idle to idle, sound 57395 | launch tick | `;;npcanim 35989 Nakatra` / `;;nxt boss nakatra-step auto` |
| Ranged auto | seq 36004 | INFERRED role | 5.0 t, idle to idle, sound 57400 | launch tick (after the style switch) | `;;npcanim 36004 Nakatra` |
| Auto / Obliterate / Barrage impact | spot 8220 on the player | INFERRED | 1x1 flash, sound 57392 of her block | the damage tick (auto: launch+1; Obliterate: tick 7; Barrage: tick 8) | `;;nxt boss nakatra-step obliterate` |
| Soulfire Waves, Soulfire + Scarabs, Crosswave (cast) | seq 35991 | INFERRED role | sound 57322 = the player's Soulfire special | cast tick | `;;npcanim 35991 Nakatra` / `nakatra-step soulfire` |
| Soulfire lane telegraph, north-south | spot 8324 (9x27), 8322 (3x27) | INFERRED | strip models 133999/133997, 3-tick sequence 36150 | cast tick; damage 3 ticks later | `nakatra-step soulfire` (stand north or south of her) |
| Soulfire lane telegraph, east-west | spot 8336 (9x9) x3, 8334 (3x3) x9 | INFERRED | 3-tick squares 133989/133988 | cast tick; damage 3 later (acceptance) | `nakatra-step soulfire` (stand east or west) |
| Hard-mode second wave | same, drawn at +3 | INFERRED | - | +3, damage +6 | hard mode `nakatra-step soulfire` |
| Crosswave telegraph | spot 8334 x33 | INFERRED | 3-tick 3x3 | cast tick; damage 3 later | `nakatra-step crosswave` |
| Sanctum Hieroglyphs (cast) | seq 35992 | INFERRED role | 5.0 t, idle to idle, sound 57399 | cast tick | `;;npcanim 35992 Nakatra` / `nakatra-step hieroglyphs2` |
| Hieroglyph squares | spot 8341 (hard mode 8336) on each exploding 9x9 | INFERRED | 9x9 model, 4-tick (3-tick) sequence | each grid on the previous grid's burst tick; damage 4 (3) later | `nakatra-step hieroglyphs2` |
| Obliterate | seq 35999 then 36001 at +5 | INFERRED role | charge, loop and release; the release ends on tick 7 | 35999 on "Prepare for death...", 36001 on tick 5, impact 8220 and hit on tick 7 | `nakatra-step obliterate` |
| Sanctum Shockwave (cast + burst) | seq 36002 + spot 8210 on Nakatra | INFERRED | 5.0 t, two sounds for two bursts; 12-tile emitter with her sound | cast tick | `;;npcanim 36002 Nakatra` / `nakatra-step shockwave` |
| Shockwave squares | spot 8340, 8341, 8342, 8343, 8344 at the centre | INFERRED | 3/9/15/21/27 squares, 4-tick sequences | ring k on tick 2k and 14+2k (hard mode spacing 1); damage 4 later | `nakatra-step shockwave` |
| Summon / Heal Nefthys | seq 35990 | INFERRED role | 2.0 t call from idle, sound 57383 | cast tick | `;;npcanim 35990 Nakatra` / `nakatra-step nefthys` |
| Shadowsands Devour | seq 36003 | INFERRED role | 5.0 t ending at idle, sound 57400 | drag tick | `;;npcanim 36003 Nakatra` / `nakatra-step devour` |
| Barrage charge | seq 35999 at return+1, 36001 at +6 | INFERRED role | the returning player's client first sees her one tick after the return | the release ends with the six hits and impact 8220 on +8 | phase 4 run |
| Disoriented 19 t (hard mode 9 t) | seq 36054 then 36055 | INFERRED role | idle into a held loop (priority 5), then a 1-tick recovery | 36054 on the Barrage tick, 36055 on stun-1 | `;;npcanim 36054 Nakatra` |
| Death | - | UNBOUND | no idle-linked death sequence; 35997/35998 are unlinked | - | - |
| Auto projectile | - | UNBOUND | no projectile-shaped spotanim carries her sounds. 8182-8206 belong to the player's Soulfire special (8181-8183 are its params 2920/2933/2940) or to Kezalam-band sounds 57417/57418 | - | - |
| Phase channels (P2 "The Sanctum is mine to control", P3 shield) | - | UNBOUND | no dedicated sequence; P2 goes straight into the hieroglyph cast | - | - |

### 3.2 Minion animations

| NPC and action | id(s) | grade | evidence | timing on the wire (acceptance) | preview |
|---|---|---|---|---|---|
| Nefthys melee | seq 36042 | INFERRED role, skeleton cache-proven | skeleton 5107, 2.5 t | on its hit | `;;npcanim 36042 Nefthys` |
| Nefthys howl complete ("RAAR!") | seq 36045 | INFERRED role | skeleton 5107, 5.0 t, three sounds | on the howl tick | `;;npcanim 36045 Nefthys` |
| Gorilla akh attack / death | seq 27686 / 27687 (profile deathAnim, deathTicks 5) | INFERRED role, pose-linked | priority 20; priority 45 with a held last frame | attack on its hit (death not exercised) | `;;npcanim 27686 gorilla` |
| Feline akh attack / death | seq 27636 / 27637 (profile deathAnim) | INFERRED role, pose-linked | same rules | attack on its hit; death on the death tick | `;;npcanim 27636 feline` |
| Volatile scarab akh explosion | seq 36040 | INFERRED | Sanctum copy of scarab 30698 | explosion tick | `;;npcanim 36040 scarab` |
| Avatar devours (50 ticks) | seq 35995, then 35996 at +6 | INFERRED role, pose-linked | frames 0-21 rise in 2.8 t, then a held loop | 3 ticks before the instant kill | `;;npcanim 35995 Avatar` |

All sequences above carry their own sound tables, so the client plays those sounds with the animation. The framework's
`sound()` stays refused.

## 4. What stays UNBOUND or LIMIT
- Death animation, auto projectiles and phase-transition channels: see the UNBOUND rows in the tables above.
- Soulfire wave motion. The lanes are telegraphed, but the fire travelling down them is not. The 1x27 strip 8321/8315 is
  a candidate wave front but is not wired.
- East-west strips. There is no rotated telegraph model and the MAP_ANIM angle byte is not researched, so east-west lanes
  are rows of squares.
- Obliterate's gold screen tint: `playerTint` is refused (pending ledger).
- Adrenaline, howl and charge bars: `bar` is refused. Lead: Nakatra and Nefthys carry params 9114-9117 (type 93) =
  44/43/46/45, the same values as Amascut, Mhekarnahz and Vermyx.
- Buff icons and the Soul Split head icon: no evidence, framework LIMIT.
- Wall hieroglyphs. The 16 wall glyph locs 130681-130696 share one geometry, and which squares a glyph lights is encoded
  in its texture. The safe squares stay random (APX) and no wall glyph is placed.
- Soul storm Release / soul fragment Recover despawns (27650 / 27645): these candidates exist, but the first-pass logic
  removes the NPCs immediately.
- Nefthys spawn/death (36046 / 36048): no reasoning ties either role to either id.
- Scarab death / healer charge, gorilla and feline block animations (27685 / 27635): not wired.
- 35997 / 35998: in her block but not pose-linked. This is the negative control of the acceptance's allow-list check.

## 5. Mechanics touched (own files only, flagged)
- Soulfire centre variant: the small side lanes are now 3 wide (0..2, 24..26), not 4. That is the width of the cache's
  3 x 27 soulfire strip, so the drawn lane is the burning lane. APX row updated in `LIMITATIONS.md`.
- Crosswave damage is now the union of the 33 drawn 3x3 squares. Before, it was 3-wide bands and diagonals; the widths
  were APX either way.
- Barrage: the charge animation starts one tick after the return. The damage timing is unchanged (8 ticks).
- The avatar's devour starts 3 ticks before the instant kill. A solo wipe removes the avatar on the kill tick, so an
  animation started then never reaches the client. The kill timing is unchanged (50 ticks).
- `Native950BNakatraFight.forced`: one forced rotation step, for the live-check command. Nothing sets it outside
  `;;nxt boss nakatra-step`.

## 6. Shared-file insertions
None. `Native950BossDevCommand.register("nakatra-step", ...)` is called from `Native950BNakatraVisuals`, a new own file,
which is the registration route that class documents. No framework file, allow-list or LIVE-LEDGER entry changed.

## 7. Tests and results
- `q_compile_full v-nakatra`: OK.
- JUnit `Native950BNakatraTest`: 18/18. New tests:
  - telegraph coverage equals the damage tiles for every soulfire variant and orientation, the hieroglyph grids, the
    shockwave rings and the crosswave;
  - every visual id is a pinned evidence-a presentation row.
- JUnit gate (`gate.sh junit`, label v-nakatra-junit, out/v-nakatra-full): OK (3110 tests, 331 suites) = int-sanctum's 3105 + 5 new.
- `Native950BNakatraVisualsAcceptance`: PASS, 150 checks (`out/v-nakatra-logs/visuals10.log`; gate log in
  `out/gate-v-nakatra-final/`).
  - **Part A** re-derives the evidence at run time: pose identity, render compatibility, the charge channel, the sound
    links, and each telegraph's model size in tiles and its sequence length.
  - **Part B** plays a real fight: an encrypted gap crossing, then real ticks. It covers the natural opening (two magic
    autos with impact on the landing tick, Soulfire with the exact east-west lane telegraph and damage 3 ticks later),
    Hieroglyphs (grids 4 ticks apart, burst where drawn), Obliterate (charge, release on tick 5, impact and hit on tick 7),
    Crosswave (through `;;nxt boss nakatra-step`: 33 squares, damage 3 later) and Shockwave (cast and burst, the ten
    squares on ticks 0-8 and 14-22, damage 4 later, ranged autos).
  - The minion scenarios cover the scarab explosion and Nefthys (call, howl, swipe with hit).
  - Phase 4 covers the Devour cast, the gorilla attack with hit and Release (encrypted) with a feline attack. It also
    covers the feline death, Recover (encrypted), the Barrage charge at return+1 with the release 2 before the hits and
    the impact, and the disoriented loop and recovery on tick 18. The last scenario is the avatar devour 3 ticks before
    the kill.
  - Controls: no presentation refusal at four checkpoints, and an unlisted sequence 35997 is refused and never queued.
- Negative control. The same acceptance was compiled and run against:
  - master `out/base` (1538029): FAIL at "auto 1 (magic): Nakatra's NPC_INFO carries sequence 35989 on the launch tick";
    80 cache checks pass first (`out/v-nakatra-logs/negative-master.log`);
  - `q/int-sanctum`: the same failure (`negative-int-sanctum.log`).
- `Native950BNakatraAcceptance` PASS 124. `Native950BKezalamAcceptance` PASS. BossSeam, BossData, BossRoster,
  BossRewards and BossWorld PASS.
- `q_check_eol v-nakatra`: 0 rewritten files.

## 8. LIVE checks (the user's client)
1. `;;npcanim` each Nakatra sequence at her. Check each one looks like its role, especially:
   - which of 35989 and 36004 is magic and which is ranged;
   - that 36054 reads as "disoriented";
   - 36002 versus 36003 for Shockwave and Devour.
2. `nakatra-step soulfire`, standing north or south of her and then east or west. Check the strips and squares sit on the
   burning lanes and look like the RS3 telegraph. Also check 8324/8322 are oriented north-south.
3. `nakatra-step hieroglyphs2 / shockwave / crosswave`. Check the squares cover the 9x9 grids, the rings and the arms.
4. Impact 8220 on autos, Obliterate and Barrage, and the 8210 burst on the shockwave.
5. Minions: the Nefthys swipe and howl; gorilla and feline attacks and deaths; the volatile explosion; the avatar's
   devour.
6. Hard mode (31111 is size 1 in the cache): the same sequences on the small model, the 3-tick hieroglyph squares 8336 and
   the second soulfire wave.

To reach her: the Sanctum run (Enter, start a run, Kezalam, "Continue to Nakatra's arena", Cross the gap);
`;;nxt boss nakatra tp` goes to the outside tile.

## 9. Gate results (final full build, HEAD d9eec43)
| gate | result | log |
|---|---|---|
| `q_compile_full v-nakatra` | OK | out/v-nakatra-full |
| JUnit gate | OK (3110 tests, 331 suites) | out/gate-v-nakatra-junit/junit.log |
| Native950BNakatraVisualsAcceptance | PASS 150 checks | out/gate-v-nakatra-final/ |
| Native950BNakatraAcceptance | PASS 124 checks | out/gate-v-nakatra-final/ |
| Native950BKezalamAcceptance | PASS | out/gate-v-nakatra-final/ |
| BossSeam / BossData / BossRoster / BossRewards / BossWorld | PASS | out/gate-v-nakatra-final/ |
| negative control (master out/base; q/int-sanctum) | FAIL at the first wire check, as intended | out/v-nakatra-logs/negative-*.log |
| `q_check_eol v-nakatra` | 0 rewritten files | - |
