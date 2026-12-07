# Flesh-hatcher Mhekarnahz - VISUALS pass report (v-mhekarnahz, module 144)

Branch `q/v-mhekarnahz` (worktree `temp/bosses10/wt/v-mhekarnahz`, base merged master 1538029). Key `flesh-hatcher-mhekarnahz`.
New: `Native950BFleshHatcherMhekarnahzVisuals` (ids, timing, geometry, the three attack routines) and
`Native950BFleshHatcherMhekarnahzVisualsAcceptance`. Changed (own files): encounter, minion, module (dev subcommand),
first-pass acceptance (two geometry/timing adjustments), JUnit test, `presentation.tsv` (+16 rows), `profiles.tsv`, `attacks.tsv`,
`LIMITATIONS.md`. Shared: one marked insertion in `Native950BossPresentation` (section 4).
Probes and raw outputs: `temp/bosses10/out/v-mhekarnahz-scratch/` (`src/Vm*.java`, `scan1.txt`, `spot1.txt`, `spot2.txt`,
`fbspots.txt`, `mesh1.txt`, `snd1.txt`, `refs1.txt`, `presrows.txt`).

## 1. How the ids were tied to the boss (evidence)

**Skeleton (stronger than `compatibleWithRender`).** A 950 animaya sequence stores in SeqType opcode 25 the archive of its
keyframe set in cache index 56; that file starts `[version u8][framebase u16][end cycle u32]` (end cycle = the sequence's
length, checked on every sequence below). The boss render 4834 publishes idle `loopAnimations [3320]`, walk 35086, run 35085;
its keyframe sets 1638/1635 are on framebase **5202**. A scan of all 38,084 sequences finds exactly 19 on 5202:
3313-3316, 3318-3320, 35084-35086 (the 2022 Iris stalker-pet set: BAS 316 of Iris 29645 and of the Flesh-hatchling pet) and
**37205-37213** (keyframe sets 2397-2405, allocated with the 8 Dec 2025 release; 37207 is the defeated render 4835's stand).
`compatibleWithRender(4834, x)` is vacuous here (render 4834 has no stand sequence, so it returns true for anything) - the
framebase test is the real proof. The Warped Seeker 32509 is the boss model 138070 on the same render 4834. The warped flesh sac
(render 4579, model 123742) is on framebase 5152 = the 2021 Croesus energy-fungus/slime-mould set 34441-34444.

**Spot animations.** The release allocated models 138069-138072, 138176-138185 (arena locs 134734-134742, portals) and
**138186-138195**, used by spot animations **8908-8919** (the only spots on those models). Roles by family:
- 8909/8910 use sequence 37001 (framebase 5073) - the sequence of the spots other sequences name as their *projectile*
  (sequence param 2940: 8849, 8851-8853): projectiles.
- 8912 uses 35451 - the sequence of the spots sequences name as *impact* graphic (param 2933: 7854, 7858, 7860, 8407-8417, 8866).
- 8913-8919 are fills of the generic floor-telegraph family (framebase 5259, spots 8227-8344: generic square models 134001-134010
  and strips 133985-134000 at 1-10 tick fills). OB3 vertex bounds (index 47, 512 units per tile) give each shape:
  138191 (8918) = **11x11 ring whose inner edge (+-1280) is the 5x5 footprint**; 138192 (8919) = **17x17 ring round an 11x11
  hole**; 138193/138194 (8916/8917) = **3x17 strips**; 134002 (8914/8915) = the generic **1x1**; 138195 (8913) = 21x21 filled.
  All five used fills last 150 cycles = **5 ticks** (the telegraph time of every special).
- 8908 = model 138069 (the sac model's bounds +3 vertices, recoloured by the spot) on the energy-fungus burst sequence 34446.

**Roles within the block** come from sequence length and the sequence's own sound frames (sound ids 59013-59066, the release's
block; one-off sounds vs 3-4 random variants): cast 37211 (2 t, release at cycle 29), marker throw 37213 (2 t, 28/33), fireball
throw 37208 (3 t, cycle 27), slam 37210 (5 t = the fill, impact at cycle 83), summon 37206 (3 t, four one-off sounds), death
37209 (6 t, five successive impacts, then the corpse pose 37207). No typed param, struct, enum or script names any of these
(`refs1.txt`: the only enum "hits" are struct lists and trig/XP tables), so every role is INFERRED.

**MAP_ANIM angle.** Byte b7 of MAP_ANIM (950 client 0x140114e02 `movzx`, 0x140114e47 `mulss` [0x140bbffc8] = pi,
0x140114e58 `mulss` [0x140bbfce0] = 0.25): radians = b7 * pi/4. Angle 2 turns a 3x17 strip east-west.

**Ability bar.** NPC params 9114-9117 (ScriptVarType 93) = 44/43/46/45 = headbar definitions 2/72 43-46 on dedicated sprites
34020-34030 (also on Amascut and Vermyx): CACHE-PROVEN ids, not wireable (section 3).

## 2. Every visual

Grades: CACHE-PROVEN / INFERRED / UNBOUND (VISUALS-BRIEF). Preview: stand within 12 tiles; `;;npcanim <seq> <name>` plays a raw
sequence on the nearest live NPC of that name; `;;nxt boss mhek <attack>` (new, module-registered) fires that attack of **your
own** fight now with all its visuals (jump down the ledge first; not during the minion phase).

| attack / phase | id(s) | when | grade | evidence | preview |
|---|---|---|---|---|---|
| idle / walk / run (boss, seeker, pet) | 3320 / 35086 / 35085 | client, render 4834 | CACHE-PROVEN | render 4834 | stand by the boss |
| defeated corpse pose | 37207 | client, render 4835 | CACHE-PROVEN | render 4835 stand | loot platform |
| auto: cast | SEQ 37211 | attack tick | INFERRED | skeleton 5202, block 2397-2405, 2 t, release cycle 29 | `;;npcanim 37211 Flesh-hatcher`, `;;nxt boss mhek auto` |
| auto: "ball of yellow light" | PROJ 8909 | launched attack tick (delay 29), lands cycle <= 60 = damage tick (+2) | INFERRED | release spot block, projectile family 37001 | `;;nxt boss mhek auto` |
| auto: impact on the player | SPOT 8912 | damage tick | INFERRED | release spot block, impact family 35451 | `;;nxt boss mhek auto` |
| square: marker throw | SEQ 37213 | attack tick | INFERRED | skeleton 5202, 2 t | `;;npcanim 37213 Flesh-hatcher`, `;;nxt boss mhek square` |
| square: "thin blue projectile" | PROJ 8910 | attack tick -> player's tile | INFERRED | projectile family | `;;nxt boss mhek square` |
| square: 3x3 floor telegraph | SPOT 8914 x9 (one per tile) | attack tick, 5-tick fill | INFERRED | 1x1 model 134002 + 5-tick fill, in the release block | `;;nxt boss mhek square` |
| square: "massive fireball" throw | SEQ 37208 + PROJ 8909 | damage tick - 2 (release cycle 27, lands on the damage tick) | INFERRED | skeleton 5202, 3 t | `;;npcanim 37208 Flesh-hatcher`, `;;nxt boss mhek square` |
| square: blast | SPOT 8911 (tile) | damage tick, telegraph centre | INFERRED (weakest) | release block, model 138190 | `;;nxt boss mhek square` |
| inner telegraph | SPOT 8918 at the boss centre | zone tick, 5-tick fill | INFERRED | 11x11 ring round the footprint = "a square around the boss" | `;;nxt boss mhek inner` |
| middle telegraph | SPOT 8919 at the boss centre | zone tick | INFERRED | 17x17 ring = "a ring around the middle of the arena" | `;;nxt boss mhek middle` |
| outer telegraph | SPOT 8916 W/E (angle 0) + 8917 S/N (angle 2), 10 tiles out | zone tick | INFERRED | 3x17 strips = the arena sides between its corner blocks, "All peripheral edges" | `;;nxt boss mhek outer` |
| zone slam | SEQ 37210 | zone tick + 2 (impact frame on the damage tick) | INFERRED | skeleton 5202, 5 t, impact cycle 83 | `;;npcanim 37210 Flesh-hatcher`, `;;nxt boss mhek series` |
| minion summon | SEQ 37206 | summon tick | INFERRED | skeleton 5202, 3 t, one-off sounds | `;;npcanim 37206 Flesh-hatcher`, `;;nxt boss mhek minions` |
| sac -> Warped Seeker | SPOT 8908 (tile, per sac) | transform tick | INFERRED | sac-model burst on the fungus burst sequence | `;;nxt boss mhek minions`, wait ~10 s |
| Warped Seeker magic | SEQ 37211 + PROJ 8909 + SPOT 8912 | as the auto | INFERRED | same model 138070 / render 4834 as the boss | `;;npcanim 37211 Warped Seeker` |
| death (boss, seeker) | SEQ 37209 (profiles.tsv deathAnim) | killing tick; player moved after 6 ticks | INFERRED | skeleton 5202, 6 t | `;;npcanim 37209 Flesh-hatcher` |
| shouts | ForceTalk (first pass) | as before | wiki transcript | - | - |

Delivery of tile graphics and projectiles is **members-only** (the fight's roster + participants): several solo-together copies
share one arena, so each player sees only their own copy's telegraphs, as with the per-viewer boss NPCs.

## 3. What stays UNBOUND / LIMIT, and why

| item | status | why / preview |
|---|---|---|
| 37205 (1 t, silent), 37212 (2 t, silent, opcode-2 loop offset 60) | UNBOUND | on skeleton 5202 in the release block, role unknown (hit reaction? immune loop?); the framework has no hit hook for ability damage. `;;npcanim 37205 Flesh-hatcher`, `;;npcanim 37212 Flesh-hatcher` |
| 3313-3316, 3318, 3319, 35084 | UNBOUND | the Iris pet set on the same skeleton (3318 = 12-tick emote); not the boss's release block. `;;npcanim 3318 Flesh-hatcher` |
| 8913 (21x21 filled, 4 t), 8915 (1x1, 6 t) | UNBOUND | release-block fills with no role that fits the published mechanics |
| sac sequences 34441 / 34443 (skeleton 5152) | UNBOUND (LIMIT L1) | Croesus energy-fungus set; spawn vs death cannot be told apart. `;;npcanim 34441 Warped flesh`, `;;npcanim 34443 Warped flesh` |
| ability bar above the boss | LIMIT L2 (pending ledger) | ids CACHE-PROVEN (headbars 43-46) but `Native950Hitbars` admits only bars 0/3/4; a new headbar block needs a live-ledger entry |
| sac blue timer bar, yellow arrows, floor guide marker | LIMIT L2 | no cache id found |
| sounds | client-side | the wired sequences carry their own sound frames (59013-59066); the server sends no separate sound |

## 4. Shared-file insertion (marked `// BOSSES10-VIS mhekarnahz:`)

`Native950BossPresentation` +18 lines (CRLF kept): `memberTileGraphic(battle, tile, spot, angle)` - allow-listed spot as MAP_ANIM
to the battle's roster + participants only, with the angle byte b7 (0-7); `memberProjectile(npc, tile, graphic, geometry)` - the
same for MAP_PROJANIM from the NPC's face coordinate; `members(battle)`. Nothing existing changed; the allow-list is the same
(`allows(key, kind, id)`), so nothing is loosened. My files call them directly as `Native950BossPresentation.*` (a documented
facade); `Native950BossFight` (a mixed-EOL file) is untouched.

**Foundation gaps found (not patched):**
1. `Native950BossPresentation.GRAPHICS` is a `WeakHashMap<Graphics, Mark>` but `Graphics` has value `equals/hashCode`: the same
   spot queued on 2+ entities in one tick keeps one mark, so all but the last are refused as `spotanim` (seen when three sacs
   hatch together; worked around with a tile graphic). Fix: identity-keyed map or a list of marks per value.
2. `tileGraphic`/`projectile` broadcast to every viewer and `at(tile)` is null when battles overlap - any solo-together arena
   refuses tile graphics once two players fight (the new battle-scoped methods avoid it).

## 5. Mechanics touched to match the drawn telegraphs (own data, APPROXIMATED rows updated)

- `APX-mhek-zones`: middle ring 4-7 -> **4-6**, outer "8+" -> the **four 3x17 side strips** (7-9 on one axis, within 6 on the
  other; `const:outerMaxDistance 9`), so the damage is exactly what the cache telegraph models draw (JUnit + acceptance prove it).
- `APX-mhek-death`: corpse-platform move 3 -> **6 ticks** (the death sequence length); Warped Seeker deathTicks 2 -> 6.
- First-pass acceptance: the outer "stand in" tile 2582,6168 (inside a corner wall block, outside every drawn telegraph) -> 2582,6177;
  the kill waits 7 ticks (6-tick death) before the platform checks.

## 6. Tests and results (27 Sep 2026)

| gate | result |
|---|---|
| `q_compile_full v-mhekarnahz` | OK |
| `Native950BFleshHatcherMhekarnahzVisualsAcceptance` (new) | **PASS, 67 checks** (3 runs: vis4, gate, vis5) - cache facts (skeleton of every sequence, sequence lengths, projectile/impact families, telegraph shapes from model bounds, 5-tick fills); on the wire with two players' copies sharing the arena: auto (cast on the attack tick, orb from the boss centre to the player with delay 29 / end <= 60, hit and PLAYER_INFO impact on tick +2 only), square (marker + nine 1x1 fills = exactly the 3x3, throw + fireball at +3 arriving by cycle 60, blast and hit at +5), series (each zone's pieces, spot ids and MAP_ANIM angles at the boss centre / 10 tiles out; drawn tiles == damaged tiles for all three zones; slam at +2; damage at +5 only where drawn), minions (summon, one burst per sac tile on the hatch tick, seeker cast + orb from the seeker), no refusals, death sequence on the killing tick and the platform move after 6 ticks, the other player's client receiving none of it |
| `Native950BFleshHatcherMhekarnahzAcceptance` | PASS, 116 checks |
| BossSeam / BossData / BossRoster / BossRewards / BossWorld | PASS / PASS / PASS / PASS / PASS |
| `Native950BFleshHatcherMhekarnahzTest` | OK (11 tests; new `telegraphPiecesCoverExactlyTheirZone`, rewritten zone partition 96/168/204) |
| JUnit gate (`gate.sh junit`, tree = worktree) | **OK (3106 tests)** = merged-master 3,105 + 1 new |
| negative control | the branch's visuals acceptance compiled and run against master (repo 1538029 + out/base): **every visual scenario FAILS by name** - auto-attack (no cast 37211), square telegraph (no 37213), telegraph series (no telegraph drawn), minions (no summon 37206), death (no 37209); log `out/v-mhekarnahz-negctl.log` |
| `q_check_eol v-mhekarnahz` | 0 rewritten files |

## 7. Live checks (the user's client)

1. `;;nxt boss mhek auto` (fight started): the boss plays 37211 and a yellow orb flies to you, bursting on you as the hit lands.
   If the motion looks wrong, compare `;;npcanim 37213`, `37208`, `37205`, `37212` on the boss.
2. `;;nxt boss mhek square`: a thin (blue) projectile to your tile, a 3x3 of filling tiles under you, a big throw ~2 ticks
   before the hit, a blast in the middle. If 8914 x9 looks like nine separate squares where one 3x3 is expected, the generic
   3x3 5-tick fill is spot 8783 (not in the release block).
3. `;;nxt boss mhek inner` / `middle` / `outer`: an 11x11 ring round the boss, a 17x17 ring, four edge strips (the south and
   north strips must lie east-west - that is the MAP_ANIM angle byte); the boss slams as the fill completes.
4. `;;nxt boss mhek minions`: summon motion, three sacs; after ~10 s each bursts and becomes a small Mhekarnahz that casts.
5. Kill the boss: 37209 collapse for 6 ticks, then the corpse platform.
6. With a second player fighting at the same time: neither sees the other's telegraphs or orbs.
7. Sequence sounds: the animations should carry the boss's own sounds (client-side).

## 8. Gate log
| gate | result | log |
|---|---|---|
| `q_compile_full v-mhekarnahz` | OK (final rebuild after the last commit) | out/v-mhekarnahz-full |
| `gate.sh junit` | OK (3106 tests) | out/gate-v-mhekarnahz/junit.log |
| `gate.sh accept` (7 programs) | Visuals PASS 67, Mhekarnahz PASS 116, BossSeam, BossData, BossRoster, BossRewards, BossWorld PASS | out/gate-v-mhekarnahz-acc |
| `gate.sh accept` final (2 programs, rebuilt classes) | Visuals PASS, Mhekarnahz PASS | out/gate-v-mhekarnahz-final |
| negative control (master 1538029 + out/base) | Visuals acceptance FAILS: 5 of 5 visual scenarios by name | out/v-mhekarnahz-negctl.log |
| `q_check_eol v-mhekarnahz` | 0 rewritten files | - |
