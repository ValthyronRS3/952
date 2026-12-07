# v-rasial - VISUALS pass report: Rasial, the First Necromancer (module 150, key `rasial`)

Branch `q/v-rasial` (worktree temp/bosses10/wt/v-rasial), base merged master 1538029 + `q/int-um` 97407f6 (fast-forward).
Commits: 9abc2fe (wiring, rows, shared fix, preview), 6d20abc (visuals acceptance), 7e3c967 (JUnit), eaf61ef (scenario
isolation). Probes and raw survey: temp/bosses10/scratch-v-rasial/ (VrSurvey -> seq.tsv / spot.tsv with every typed
ANIMATION/SPOTANIM reference from NPCs, items, structs, enums, BAS slots, spotanims and sequences).

## 1. What the cache says about Rasial (the short version)

- Rasial 30165 is drawn on the **player rig**: BAS 2687 (the generic modern humanoid BAS, also used by Ahrim/Karil/Guthan,
  Seren warrior, Het ...), stand 37632 = animaya clip 2706 whose header skeleton is 0 (the player skeleton). He wears the
  Omni guard worn model 129116 and lantern model 129125. No typed ANIMATION/SPOTANIM param on him (only p2955 = BAS).
- **His own body set exists and is legacy-frame.** 35632-35644 are copies of the player's Necromancy ability sequences
  (same frames, same base sound) each with one extra sound, unreferenced by any config (server-sent): 35632 auto (35449),
  35633 second basic (35452), 35634 lantern auto (35454), 35635 Finger of Death (35458), 35636 Touch of Death (35456),
  35637 Soul Sap (35461), 35638 Soul Strike (35466), 35639 Volley of Souls (35469), 35640/35641 Shadow Step (copies of the
  Magister's struct 40356 "Shadow step" 30790 and 30791/30793), 35642 Dive (copy of 25777), 35643 Spectral Scythe (35489),
  35644 conjure (35502). The parallel set 35655-35664 is on legacy skeleton 3185 = Zemouregal's BAS 3401, and Zemouregal's
  own typed NPC param p9202=35670 points into the graphic block that follows it - that proves the "NPC copy of the player
  abilities + its graphic block" pattern; the skeleton-0 set is the player-rig necromancer's, i.e. Rasial's (INFERRED).
- Every one of them is a legacy frame set (frame base 0) and `compatibleWithRender(2687, seq)` is **false** (animaya stand
  37632). There is no animaya copy of any necromancy ability in the cache (all 580 animaya skeleton-0 sequences checked,
  the 187 unreferenced ones by sound/param). So, per the brief, **Rasial plays no body animation** (UNBOUND, section 4).
- **His graphic block is 8030-8064** (INFERRED): 8030-8042 use sequences 35645-35653 (skeleton 5234, right after his body
  set, exactly as Zemouregal's 8065-8084 use 35665-35673 after his), 8044-8064 re-skin the player's ability graphics
  (same sequences, new models 131221-131240). Roles come from model identity with the player's graphics whose roles the
  cache types: sequence params p2920 = caster spot, p2933 = target spot, p2940 = projectile (e.g. struct 48296 "Touch of
  Death" p2920 7859 / p2933 7860; 35469 Volley p2933 7879 / p2940 7880; 48311 Spectral Scythe -> 35489 p2920 7893).
- His adds use exactly the BAS of the player's conjure spirits (30166/30265 = 4703, 30167/30266 = 4707, 30168/30267 =
  3284), so the ids this server already ships for the player's conjures (Native950ConjurePresentation,
  combat-presentation-950.properties pins) are render- and skeleton-compatible for them.

## 2. Every wired visual

Timing: casters go on Rasial on the attack tick; impacts go on the player through the hit's onLand, i.e. on the damage
tick (and only if the hit lands on a player still in the fight). All ids are presentation.tsv rows (evidence `a`, sha256
pinned, graded note). Preview: `;;nxt boss rasialfx <set>` (new, replays the set on your live Rasial through the facade,
no damage; caster next tick, impact the attack's telegraph later) and `;;npcanim <seq> <name>` for add sequences.

| attack / state | id(s) | grade | evidence | preview |
|---|---|---|---|---|
| Necromancy auto (cast) | SPOT 8030 on Rasial | INFERRED | his block, seq 35645 (58 c); model 130451 = auto caster 7853 (p2920 of 35449 and of his 35632) | `;;nxt boss rasialfx auto` |
| Necromancy auto (hit, +1 tick) | SPOT 7854 on player | CACHE-PROVEN role | typed p2933 of 35449 (Omni guard struct 48358 p2914) and of 35632 | same |
| Death Spark discharge (7th auto) | SPOT 8031 / SPOT 7856 (+1) | INFERRED / INFERRED | 8031: his block, model 130450 = 7855 = p2920 of his 35633 (copy of the second basic 35452); 7856 = target half of the 7855/7856 pair (model 130450 + target seq 35451, as 7853/7854, 7857/7858) | `rasialfx spark` |
| Touch of Death | SPOT 8033 / SPOT 7860 (+1) | INFERRED / CACHE-PROVEN role | 8033: his block (35649, 60 c), model 130413 = 7859; 7860 = struct 48296 p2933 | `rasialfx touch` |
| Soul Sap | SPOT 8035 / SPOT 8046 (+1) | INFERRED / INFERRED | 8035: his block (35651), model 131230 = his 8045 on 35462 (Soul Sap caster seq of 48298 p2920 7863); 8046: his model on 35463 = 48298 p2933 7864's target seq | `rasialfx sap` |
| Finger of Death | SPOT 8034 / SPOT 7862 (+2) | INFERRED / CACHE-PROVEN role | 8034: his block (35650, 90 c), model 130414 = 7861; 7862 = struct 48297 p2933 | `rasialfx finger` |
| Phase-4 Death Spark autos | SPOT 8034 / SPOT 7862 (+1) | INFERRED | Strategies: "While he appears to use a Finger of Death animation, he only launches auto-attacks" (APX-visual: the FoD look) | `rasialfx finger` |
| Volley of Souls | PROJ 8062 (launch 20 cycles, heights 40->31, speed fitted per distance so the decoded flight ends on the 2-tick telegraph), five hits land with it; SPOT 8061 on player | INFERRED | his block: 8062 = his model on 35464 = 35469 p2940 7880's projectile seq; 8061 = his model on 35471 = 35469 p2933 7879's seq | `rasialfx volley` |
| Spectral Scythe | SPOT 7893 on Rasial | CACHE-PROVEN role | struct 48311 (Spectral Scythe, first cast) p2914 35489 -> p2920 7893; also p2920 of his 35643; wiki "use the level 1 Spectral Scythe ability" | `rasialfx scythe` |
| Conjure (Rise, my minions!) | SPOT 8042 on Rasial | INFERRED | his block (35648), model 131222 = his 8063 on the conjure seq 35503 (p2920 7899 of 35502/35644) | `rasialfx conjure` |
| Skeleton warrior 30166 rises | SEQ 35216 + SPOT 7815 | INFERRED | BAS 4703 = player skeleton spirit 30265's; animaya skeleton 5207 = stand 35213; shipped conjure SPAWN / SPAWN_GFX | `;;npcanim 35216 Skeleton warrior` |
| Skeleton warrior swing | SEQ 35204 (90 c in a 4-tick cycle) | INFERRED | skeleton 5207; shipped conjure skeleton attack | `;;npcanim 35204 Skeleton warrior` |
| Skeleton warrior death | SEQ 35206 (profiles.tsv deathAnim, deathTicks 6 = 180 c) + SPOT 7811 | INFERRED | skeleton 5207; shipped conjure EXIT / EXIT_GFX (7811's seq 35209 sits in the skeleton's set) | `;;npcanim 35206 Skeleton warrior` |
| Putrid zombie 30167 rises | SEQ 35256 + SPOT 7819 | INFERRED | BAS 4707 = zombie spirit 30266's; skeleton 5208 = stand 35252; shipped conjure SPAWN / SPAWN_GFX | `;;npcanim 35256 Putrid zombie` |
| Putrid zombie swing | SEQ 35249 (90 c in a 5-tick cycle) | INFERRED | skeleton 5208; shipped conjure zombie attack | `;;npcanim 35249 Putrid zombie` |
| Putrid zombie death | SEQ 35251 (deathAnim, deathTicks 5 = 150 c) | INFERRED | skeleton 5208; shipped conjure zombie EXIT | `;;npcanim 35251 Putrid zombie` |
| Ghost-wall ghost 30168 appears | SEQ 24724 | INFERRED | BAS 3284 = ghost spirit 30267's; legacy skeleton 4259 = stand 24718; shipped conjure ghost SPAWN | `;;npcanim 24724 Ghost` |
| Ghost fades (lifetime or blocked) | SEQ 24727 (deathAnim, deathTicks 2 = 60 c) + SPOT 5187 | INFERRED (5187 is also 910=950 verified) | skeleton 4259; shipped conjure ghost EXIT / EXIT_GFX; the ghost now dies with its sequence instead of vanishing | `;;npcanim 24727 Ghost` |

## 3. Behaviour changes (presentation only)
- Ghost-wall ghosts leave the wall (no more contact) and die through `battle.kill(npc, true)` so the fade sequence plays;
  before they were removed instantly. Adds' deathTicks follow their death sequence length (6 / 5 / 2 ticks).
- No damage, timing, target or mechanic changed: the existing Native950BRasialAcceptance still passes unchanged (67).

## 4. UNBOUND (not wired) and why
| visual | candidate ids | why |
|---|---|---|
| Rasial's attack/cast/dive/shadow-step animations | 35632-35644 (map in section 1) | legacy frame base 0 on animaya BAS 2687: `compatibleWithRender` false; the brief forbids wiring. Evidence they may render anyway (live check): the quest Rasial 30171 (same body models) walks with legacy base-0 18020 under BAS 2699; players holding his Omni guard (model 129116, BAS 2687) attack with legacy 35449; Rise of the Six (older pass) already animates its brothers with legacy base-0 sequences (Native950RotsEncounter `f.animate(21925)` ...) and Ahrim 18538 / Guthan 18542 / Karil 18543 are BAS 2687 - if those have been seen animating live, that is the same case. If `;;npcanim 35632 Rasial` renders cleanly, a BAS-2687/base-0 gate exception would unlock the whole set. |
| Rasial death / defeated | none found | no death clip in his set or block |
| Dive, Shadow Step, phase-4 teleport graphics | none found | nothing in 8030-8064 fits; the Magister's shadow-step spot 6710 is his, not Rasial's |
| Volley five-soul launch | 8037-8041 (his seq 35653) | needs five simultaneous spotanim slots on Rasial; the engine Entity has four (the fifth overwrites slot 4) |
| Residual-soul orbit per stack | 8048-8052 | a persistent per-stack effect; one-shot 150-cycle spots cannot show a stack count within four slots |
| Lantern auto, Soul Strike, extra projectiles, second conjure graphic | 8032, 8036/8053-8055, 8044/8047, 8063/8064 | not in the wiki's attack list, or role unproven |
| Phase-4 necrotic-explosion floor shadows | none proven (7940-7958 are unreferenced animaya spots near the necromancy block, role unknown) | no cache link or timing match; damage (one always on the player's tile) is unchanged - LIMIT |
| Soul obelisk charge / spawn / death | 7963/7964/7965 (models 130564-130566 next to the obelisk model 130563, the cast/projectile/impact spell sequences 12576-12578) | model adjacency only; the obelisk's BAS 4720 is a generic spin (skeleton 4759) with no obelisk-specific clips |
| Obelisk charge bar, boss HUD, Death Spark / Necrosis / Residual Soul icons | buff structs 47801 / 47806 / 47807 (sprites 30128 / 30101 / 30123) and 48350 / 48333 / 48334 | BAR / BUFF / IFACE kinds are refused by the framework (DECISIONS #5, standard hitbar); wiki: "the Death Spark icon below his boss health bar" - LIMIT |
| Sounds | his extra voice sounds live in the gated legacy set | SOUND is refused by the framework - LIMIT |
| Add block/flinch | 35212/35224 (skeleton, 30 c), zombie 30 c clips | roles unproven |

## 5. Shared-file insertions
One, marked `// BOSSES10-VIS rasial:` in `Native950BossPresentation.java` (allowsGraphic + new private `heldInBattle`,
lines 94-102): the spot allow-list keyed its marks in a WeakHashMap by `Graphics`, whose equals/hashCode are by value, so
an equal spotanim queued by one battle on several entities in the same tick kept only the last entity's mark and every
other copy was refused on the wire (two skeleton warriors rising together, two dying together). allowsGraphic now also
admits the exact queued instance when one of the same battle's NPCs/participants holds it. No id is admitted that the
battle did not queue under its own allow-listed row. Proof: with the fix reverted the visuals acceptance fails
"7815 on both skeleton warriors (1)" and "no presentation refusals {spotanim=4}". Other agents with same-tick adds
(clones, walls, waves) benefit.
The preview command registers through the existing `Native950BossDevCommand.register` from Native950BRasial (no edit).

## 6. Tests and results (27 Sep)
| gate | result |
|---|---|
| q_compile_full v-rasial (HEAD eaf61ef, out/v-rasial-final-full) | OK; Visuals + Rasial acceptances re-run on it: PASS 120 / 67 |
| JUnit gate (--classes out/v-rasial-full) | OK (3107 tests: the int-um 3105 + the 2 new), no new failures |
| Native950BRasialVisualsAcceptance (new) | PASS, 120 checks, 16 isolated scenarios |
| Native950BRasialAcceptance | PASS (67) |
| Native950BHermodAcceptance (shared doorway) | PASS |
| BossSeam / BossData / BossRoster / BossRewards / BossWorld | PASS |
| Native950BRasialTest (JUnit, +2 tests) | OK (9 tests) |
| q_check_eol v-rasial | 0 rewritten |
| negative control: visuals acceptance on the pre-visuals base q/int-um 97407f6 | FAIL: 14 of 16 scenarios (all visual ones); the 2 invariants (cache facts, gated set absent) pass there too |
| negative control: this branch with the shared fix reverted | FAIL: 2 scenarios (equal spots on two skeletons; refusals) |

The visuals acceptance: real session, encrypted doorway Enter + dialogue 1188 choice, real ticks, RNG pinned (.1: the
"near" pool picks the scythe, damage stays > 0). It decrypts every server frame and matches NPC_INFO spotanim records,
NPC_INFO animation blocks and PLAYER_INFO spotanim records against bytes encoded in the test from the 950 field walks
(not the mask builders), and decodes MAP_PROJANIM fields (graphic, heights, launch/end cycles). Per attack: caster spot on
the attack tick, no impact and no damage before the damage tick, damage + impact spot on it (Finger of Death: 2 ticks;
Volley: decoded flight end 56 cycles -> 2 ticks). Adds: rise (two skeletons in one tick), swing on the exact tick the
add's attack timer advances, death; ghost wall: 7 appears and 7 fades; phase 4: adds die with their sequences, Death
Spark autos with the Finger of Death look. Also: the render gate refuses all 15 gated sequences and accepts all 8 wired
add sequences, each wired sequence is on its stand's skeleton (index 56 clip header / index 48 frame base read
independently), the adds share BAS with the conjure spirits, none of the gated sequences ever appears on the wire, no
presentation refusals, no isolated hooks, and the preview command replays a set without damage.

## 7. Live checks (please)
1. `;;nxt boss rasial tp`, Chamber doorway -> Enter -> Rasial. Watch his autos: a necrotic flash at his hand (8030) and
   a hit flash on you a tick later (7854); every seventh auto a different flash (8031/7856). Touch of Death / Soul Sap /
   Finger of Death show their own flashes (8033/7860, 8035/8046, 8034/7862). Each can be replayed with
   `;;nxt boss rasialfx auto|spark|touch|sap|finger|volley|scythe|conjure` while in the fight.
2. Phase 2 volley ("This is true power!"): a soul projectile (8062) should leave him and arrive exactly when the five
   hits land, with 8061 on you. If it arrives visibly early/late, the heights/speed need tuning (INFERRED geometry).
3. "Rise, my minions!": 8042 on him; the skeletons should rise (35216 + 7815), swing a sword (35204), crumble on death
   (35206 + 7811); the phase-3 zombie rises (35256 + 7819), swings (35249), dies (35251). If a swing looks like the
   wrong motion, `;;npcanim 35203 Skeleton warrior` / `35218` / `35219` are the other attack-length candidates.
4. Phase 3 ghost wall: ghosts should fade in (24724) and fade out (24727 + 5187) at the end of their walk.
5. The big one: stand near Rasial and type `;;npcanim 35632 Rasial` (his auto), then 35636 (Touch of Death), 35635
   (Finger of Death), 35643 (scythe), 35644 (conjure), 35642 (dive), 35640 (shadow step). If they play cleanly on his
   model, tell us: the whole body set can then be wired behind a BAS-2687 legacy-frame exception.
