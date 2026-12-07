# v-hermod - Hermod, the Spirit of War: VISUALS pass report (bosses10, module 145, 27 Sep 2026)

Branch `q/v-hermod` (worktree temp/bosses10/wt/v-hermod), base merged master 1538029 + `q/int-um` (97407f6) merged first.
Commits: 5e97cb2 (first wiring + visuals acceptance), 9704933 (head: basic re-derived from the action marker, evidence text,
LIMITATIONS). This report and status/v-hermod.md live outside the repo. Scratch probes and outputs: temp/bosses10/out/v-hermod-scratch
(Vh*.java, logs/, neg.sh).

## 1. What changed in the fight
- Basic Necromancy attack now plays **20943** (was 20831, which the cache marks as the idle fidget of Hermod's non-combat
  render). Its hit lands **2 ticks** after the cast starts (was 1): the cast releases at 1.73-1.90 t, so a +1 hitsplat showed
  before the visible release. This is the only timing change (APX-hermod-1 revised in attacks.tsv / LIMITATIONS.md).
- Obliterate plays **21654** (unchanged), and now also sends the green-smoke tile graphic **7833** on the aimed tile on the
  wind-up tick and the impact tile graphic **7835** on the same tile on the damage tick (+3, unchanged).
- The summon plays **21652** (was 20943).
- Death stays **21650** (profile deathAnim, deathTicks 7).
- Armoured phantoms swing **37372** on every hit (were silent).
- New dev preview: `;;nxt boss hermodfx <spot> [tile]` (local connections only, like every `;;nxt` command) plays one of
  Hermod's presentation.tsv spotanims on the Hermod of your instance, or with `tile` on your own tile. Unlisted ids are refused.

## 2. Visual table
Grades: CACHE-PROVEN / INFERRED / UNBOUND. Nothing here is CACHE-PROVEN: no Hermod NPC, struct (instance 47799, Beasts 48463,
its enum 7184 -> struct 47461 "No tactics available."), enum or client script carries an ANIMATION/SPOTANIM typed value (full
param-type sweep + CS2 literal search; every CS2 hit on these numbers is a coincidental int).

| attack / phase | id(s) | grade | evidence | preview |
|---|---|---|---|---|
| basic Necromancy attack | SEQ 20943 on Hermod, tick T; hit T+2 | INFERRED | On skeleton 5215 (render 4698, compatible). One of only five Hermod sequences with the action marker, sequence opcode 24 = 178. All 8 cache-proven Raksha attacks carry opcode 24; stand, walk and fidgets never do. No sword-swing sound; its own sounds 56534-56541 play at 1.73 / 1.90 / 2.73 t. 4.0 t fits the 5-tick cycle. Herman's 25070 copies its timing to the cycle (steps at 14/45/105/113 vs 15/43/106/113). | `;;npcanim 20943 Hermod` |
| Obliterate wind-up + smash | SEQ 21654 on Hermod, tick T | INFERRED | Action-marked, 5.0 t (= the attack cycle). Sword-swing family 56514-56519 at 0.33 t (draw back) and 2.87 t (smash): "slowly draw back his sword and then smash it down". The impact at +3 t matches the smash. Herman's 25165 is also 5.0 t. | `;;npcanim 21654 Hermod` |
| Obliterate green smoke (location marker) | SPOT 7833, MAP_ANIM on the aimed tile, tick T | INFERRED | Model 132361 is in Hermod's model block 132358-132361, a green (HSL 0x6f57) floor-level particle carrier. Seq 21655 is on Hermod's effect rig 5231 (frame set 33129, same batch as 33127-33130). 4.0 t covers the 3 ticks to impact. Wiki Strategies rev 36409985: "The location of the attack is indicated by green smoke on the ground" (later revs call it "unreliable": particle setting). | `;;nxt boss hermodfx 7833 tile` |
| Obliterate impact | SPOT 7835, MAP_ANIM on the same tile, tick T+3 (damage tick) | INFERRED | Model 132360 (same green floor particle carrier), seq 21658 on rig 5231, frame set 33127, 2.0 t. | `;;nxt boss hermodfx 7835 tile` |
| summon (two armoured phantoms) | SEQ 21652 on Hermod, summon tick | INFERRED (strong) | Action-marked, 2.0 t. Its first sound (cycle 1) is family 56425-56427, the sound the player's Conjure animation 35502 opens with. 35502 is the typed p2914 ANIMATION of the Conjure Skeleton Warrior / Putrid Zombie / Vengeful Ghost / Phantom Guardian / Undead Army structs 48302 / 48304 / 48306 / 31820 / 33965: Hermod "conjures" his phantoms. | `;;npcanim 21652 Hermod` |
| death | SEQ 21650 (profiles.tsv deathAnim, played by the framework), death tick; hidden after 7 ticks | INFERRED | Action-marked, 7.0 t = deathTicks 7. Its own sound family 56520-56532 (4 distinct groups at 1.13 / 2.77 / 3.10 / 5.10 t). | `;;npcanim 21650 Hermod` |
| armoured phantom melee | SEQ 37372 on the phantom, every hit tick | INFERRED (cache weapon family) | Struct 14930 (two-handed sword family) p2914 typed ANIMATION = 37372. Its p2955 (render) = 2692 = Armoured phantom (Hermod) 30164's render. Armoured phantom 30025, with the same drawn models as 30164, carries p2816 = 14930. render=2692:37372 compatible. Wiki "Armoured phantom": "auto-attacks utilise halberd/two-handed sword animations". | `;;npcanim 37372 phantom` |

## 3. UNBOUND and why
| what | candidates | why not wired | preview |
|---|---|---|---|
| spawn / reform | SEQ 21651 (7.0 t, action-marked) + SPOT 7836 on Hermod | 7836 (mesh 130500, about 2.8 tiles square = Hermod's footprint, seq 21657 inside Hermod's block) holds 4.87 t and then bursts. The burst lines up with 21651's slam (sword swing 4.70 t, sound 4.93 t). Playing it needs Hermod to hold still for 7 ticks after each spawn, which the wiki does not publish. Without that hold, the first basic cuts the animation after one tick. | `;;npcanim 21651 Hermod`, `;;nxt boss hermodfx 7836` |
| basic projectile / impact | SPOT 7834 (1-tick 2-frame loop on the smoke's particle model) | Its role is unproven. No projectile-shaped model is in Hermod's block, and 7833/7835 serve Obliterate. | `;;nxt boss hermodfx 7834` (and `tile`) |
| death graphic | SPOT 8122 (7.0 t), 7836 | Both are 7 t. 8122 comes from a later batch (seq 35752, frame set 33299) with no published role. | `;;nxt boss hermodfx 8122` |
| unassigned effects | SPOT 7837 (model 130372, frame set 33130 next to 7833's), 8123 (2.0 t, later batch) | no role evidence | `;;nxt boss hermodfx 7837` / `8123` |
| unassigned sequences | 21653 (3.0 t, no action marker), 20831 (render-4697 idle fidget), 35745 (1 t, silent, later) | not attack sequences | `;;npcanim 21653 Hermod` |
| summon graphic, phantom spawn graphic | - | none identified | - |
| phantom block / death | 18293 (2h block) | 18293 is a legacy sequence; the phantom's animaya stand 37643 cannot play it (compatibleWithRender false). No death source exists for the human rig. | - |
| boss HUD / bars / buff icons / "Immune" splat | - | No Hermod struct, enum or script names an interface. The framework refuses bar / overlay / sound and new hitmarks (LIMIT, pending ledger). Sounds come only from the sequences' own sound tables. | - |
| 7832 | - | Not Hermod's: skeleton 5214 batch with Solace's seqs 2820-2832 | refused by hermodfx |

## 4. Files (own boss files only)
- `C/Native950BHermodEncounter.java`: role constants (basic 20943, Obliterate 21654 + 7833/7835, summon 21652, phantom 37372).
  The smoke/impact tile graphics go through `f.tileGraphic`. The impact is scheduled with `battle.after(telegraphTicks)` on
  the damage tick. The phantom plays `a.animate(37372)` before `a.hit`.
- `C/Native950BHermod.java`: `hermodfx` preview subcommand, registered once per JVM through `Native950BossDevCommand.register`.
  This is the framework's existing stream hook, so no shared file was edited. Everything goes through the allow-listed facade.
- `R/bosses/hermod/presentation.tsv`: SEQ 20943, 21654, 21652, 21650, 37372; SPOT 7833, 7835 (fight) and 7834, 7836, 7837,
  8122, 8123 (preview only); LOC 127143. Every row has evidence (a) and a sha256 matching pins.properties. The unused
  first-pass row 20831 was dropped.
- `R/bosses/hermod/pins.properties`: 30 pins, adding 30025, structs 14930 / 48302, seqs 20943 / 21652 / 37372 / 35502 and the
  seven spots.
- `R/bosses/hermod/profiles.tsv`: attackAnim 20943 (Hermod), 37372 (phantom).
- `R/bosses/hermod/attacks.tsv`: Necromancy telegraphTicks 1 -> 2 (APX-hermod-1).
- `R/bosses/hermod/LIMITATIONS.md`: APX-hermod-1 / APX-hermod-8 and the LIMIT rows rewritten.
- `C/Native950BHermodVisualsAcceptance.java` (new).

Shared-file insertions: **none** (no `// BOSSES10-VIS` marker needed).

## 5. Tests and gates
- `Native950BHermodVisualsAcceptance`: **PASS, 52 checks, 9 scenarios**. Real encrypted doorway click, dialogue reply and
  NPC Attack option; real ticks; every frame decrypted. Animation blocks (4 x smart2or4 + delay), spotanim records and
  MAP_ANIM tiles (zone header + offsets) are decoded with encoders transcribed in the test. It asserts: 20943 on each of the
  four opening basics' ticks with the hit two ticks later (never earlier); 21654 + MAP_ANIM 7833 on the wind-up tick at the
  aimed tile; MAP_ANIM 7835 on the same tile exactly 3 ticks later, on the tick the standing player is damaged; 21652 on the
  summon tick; every phantom 37372 tick is a phantom damage tick; 21650 on the death tick; zero presentation refusals in the
  battle; `hermodfx` puts 7836 on Hermod's NPC_INFO and 7833 on the player's tile, and refuses 7832.
- Negative control (the acceptance compiled alone against master's out/base + master resources; out/v-hermod-scratch/neg.sh):
  **5 scenarios FAIL by name on master**, each on its visual assertion: "module registered; every visual id ..." (SEQ 21652
  unlisted), "basic attack: 20943 ..." (master plays 20831), "Obliterate: ... smoke 7833 ..." (no MAP_ANIM), "summon: 21652
  ..." (master plays 20943), "hermodfx preview ..." (no such subcommand). The death and refusal checks pass on master too:
  21650 was already the death animation.
- `Native950BHermodAcceptance` (first pass + int-um): PASS, 73 checks.
- JUnit `Native950BHermodTest`: 10/10 OK.
- Gates (27 Sep, head 9704933): `q_compile_full v-hermod` OK. JUnit gate (`gate.sh junit`, label v-hermod) **OK (3105
  tests)**, 331 suites, no new failures (same count as int-um). Acceptance gate (label v-hermod): **8/8 PASS**:
  Native950BHermodVisualsAcceptance, Native950BHermodAcceptance, Native950BRasialAcceptance (shared doorway), BossSeam,
  BossData, BossRoster, BossRewards, BossWorld. `q_check_eol v-hermod`: 0 rewritten files.

## 6. Live checks for the user
Reach the fight with `;;nxt boss hermod tp`, then the Chamber doorway "Enter" -> Hermod. Run each preview within 12 tiles
of Hermod (or a phantom).
| check | expected | command to preview / swap |
|---|---|---|
| basic attack looks like a necromantic cast, and the hitsplat follows its release | 20943, hit +2 t | `;;npcanim 20943 Hermod`; if wrong, compare `;;npcanim 21653 Hermod` and `;;npcanim 21651 Hermod` |
| Obliterate draws the sword back and smashes on the 3rd tick | 21654 | `;;npcanim 21654 Hermod` |
| green smoke appears on your tile when he winds up; a burst on the smash | 7833 then 7835 | `;;nxt boss hermodfx 7833 tile`, `;;nxt boss hermodfx 7835 tile` |
| summon looks like a conjure | 21652 | `;;npcanim 21652 Hermod` |
| death | 21650 | `;;npcanim 21650 Hermod` |
| phantoms swing a two-handed sword | 37372 | `;;npcanim 37372 phantom` |
| candidates to identify (spawn? death effect? projectile?) | 21651 + 7836; 8122; 7834; 7837; 8123 | `;;npcanim 21651 Hermod` + `;;nxt boss hermodfx 7836`; `;;nxt boss hermodfx 8122` / `7834` / `7837` / `8123` (add `tile` to see it on the floor) |
If a role is wrong, change one constant in `Native950BHermodEncounter` (SEQ_* / SPOT_*) and the matching presentation row.
Every candidate id is already pinned and allow-listed.

## 7. Method notes (for the next agent)
- RT7 models (index 47) are 512 units per tile: the phantom's head top is at y=795. The vertex count is a LE u16 at byte 13,
  and vertices are LE short triples from byte 17. Hermod's effect models 132358-132361 are 3-vertex (or 9-vertex) particle
  carriers about 0.75 tile wide; each emitter record is a 16-bit reference (bytes ef/f0/f1/f2/f3 80) followed by
  float positions (the particle definition it points at was not decoded).
- Sequence opcode 24 (the first byte of the record) marks attack/action sequences: Raksha 168 on all eight guide-proven
  attacks, Hermod 178, player two-handed sword 183. Stand, walk and fidgets never carry it. This is a cheap test for "is this
  sequence an attack".
- Animaya clip ids and sound ids are allocated in asset-name order (v-raksha). Hermod's sound families were used for role
  reasoning: 56514-56519 sword swing, 56520-56532 death, 56543-56547 armour/footsteps, 56550-56572 the pet.
