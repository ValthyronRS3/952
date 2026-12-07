# Kerapac, the bound - VISUALS pass report (v-kerapac, module 146, branch `q/v-kerapac`)

## 1. Summary
The first pass left Kerapac visually bare ("no cache evidence ties a sequence to an attack"). This pass found that evidence in
the 950 cache and wired it through the boss presentation facade only:

- **CACHE-PROVEN**: Kerapac's own Beasts struct lists his attacks with ANIMATION-typed params - Shatter 34198, Jumping Slam
  34193, Lightning Strike 34197 and the hard-mode Overcharge 34201 (+ its effect sequence 34218, whose only spot animation is
  7497).
- **INFERRED** (wired, live check listed): auto-attack 34192, entrance 34186, death 34189, phase transition 34199, normal
  phase-4 enrage 34200, rooted strikes 34190 - all on Kerapac's own skeleton 5007 inside his sequence block 34184-34201;
  the slam impact tile graphic 7487; the Lightning Strike wall bolts 7500 (= the unnamed bolt NPC 28071's model + sequence).
- The echoes (28070 replays, HM phase-4 28076) play the same sequences (same render 4538 / skeleton).
- New proof: `Native950BKerapacVisualsAcceptance` (68 checks, decoded wire, tick-exact), negative control on master: all 25
  visual checks fail, every mechanics check still passes. `Native950BKerapacVisualsTest` (JUnit, 3 tests).
- A live-check helper `;;nxt boss kerapacfx auto|shatter|slam|lightning|phase` (local connections only) starts an attack in
  the caller's own fight.

Commits on `q/v-kerapac` (base master 1538029): 0f101ea, c8836e9, e75a835, **1de3162 (head)**. Report and status live in
`temp/bosses10/status/` (outside the repo); scratch probes in `temp/bosses10/out/v-kerapac-scratch/`.

## 2. How the ids were found (evidence method)
1. **Typed params** (strongest). `NPC 28069` is the `p1347` of Beasts struct **45455** (also instance struct 45397 `p4829`);
   45455 `p4831` = enum **16425** = structs 45410..45417, Kerapac's Beasts "ability guide" (name `p4832`, text `p4833`).
   Params 4835/4836 are ScriptVarType 6 (ANIMATION), 4837 MODEL, 4834 NPC (ParamType table, index 2 group 11). The guide's
   "Show Attack" button (cs2 script 11060 -> 11061) plays `p4835` on the boss model and `p4836` on a second model:
   | struct | name | p4835 | p4836 |
   |---|---|---|---|
   | 45412 | Shatter | 34198 | - |
   | 45413 | Jumping slam | 34193 | - |
   | 45414 | Lightning strike | 34197 | - |
   | 45415 | Hard Mode - Overcharge | 34201 | 34218 |
   | 45410/45411/45416/45417 | Kerapac / Time-threads / Fury / Echoes | - | - (45417 p4834 = NPC 28076) |
   The npc params themselves carry nothing else visual (8693 is an AREA, the r4 census slot s2890:2535 = 27982 is the generic
   struct 1 shared by every Man/Woman).
2. **Skeleton**. A 950 animaya sequence stores its clip id in opcode 25 (`modernInt25`); that clip is **index 56** archive
   `k25`, and its bytes 1-2 are the **index-1 base (skeleton)** id. Checked on known sets: Kerapac's render 4538 stand 34184
   and walk 34185 are both base 5007; the pet Kerry's render 4553 set (34206-34214) is base 5136. Every sequence on base 5007
   (52) was enumerated: 32664/32665, 33485-33521, 33750/33751 (earlier dragonkin: Kerapac quest forms, Vicendithas, Nodon
   NPCs), **34184-34201 (Kerapac's block; renders 4538 and 4552)**, 34224-34238 (the Nodon Front dragonkin, render
   4554/4555), 37138/37139/37156/37157. `Native950BKerapacVisuals.verify()` re-derives the guide chain and the skeleton of
   every wired sequence at startup (module `verifyCacheBindings`).
3. **Block + timing + sounds** for roles the guide does not name. The Kerapac block has Nodon twins made at the same time
   (same frame counts): 34189/34230 (150 frames), 34190/34231 (90), 34191/34232 (90, both silent), 34192/34233 (90). Sound
   effects embedded in the sequences are split into Kerapac's own blocks (50512-50534, 50640-50657) and shared ones.
   Durations in client cycles (30 per tick). The wiki GIF metadata (API imageinfo) was used as corroboration only.
4. **Spot animations**: the release's effect block is spot 7486-7510, models 123001-123017 (after Kerapac's models
   122866-122887); geometry and colour read from the RT7 models (vertex bbox, HSL16 colours). Player-side effects of the same
   update were excluded by typed params: 7498 (seq 34205 `p2920`, left hand = Fractured Staff of Armadyl 51772: Instability)
   and 7495 (seq 34215 `p2920`: Greater Concentrated Blast). 7503/7509 use a sequence inside the Nodon block (34236) and
   7504-7510 follow it (Nodon Front soldiers' effects).

## 3. Every visual
| attack / phase | id(s) | grade | evidence | where / tick | live preview |
|---|---|---|---|---|---|
| Shatter (Kerapac + replaying echoes 28070) | seq 34198 | CACHE-PROVEN | struct 45412 p4835 | on the shout tick (echo: the tick it appears, same tick) | `;;nxt boss kerapacfx shatter`, `;;npcanim 34198 Kerapac` |
| Jumping Slam leap (Kerapac, slam echoes, HM personal echoes) | seq 34193 | CACHE-PROVEN | struct 45413 p4835 | each launch tick | `;;nxt boss kerapacfx slam`, `;;npcanim 34193 Kerapac` |
| Lightning Strike channel | seq 34197 | CACHE-PROVEN | struct 45414 p4835 | on the shout tick | `;;nxt boss kerapacfx lightning`, `;;npcanim 34197 Kerapac` |
| Hard phase 4 Overcharge | seq 34201 + spot 7497 | CACHE-PROVEN | struct 45415 p4835/p4836; 7497 is the only spot with seq 34218 (model 123002) | the tick phase 3 ends (hard) | hard mode, `;;nxt boss kerapacfx phase` x3 |
| Magic auto-attack (Kerapac, HM phase-4 echoes 28076) | seq 34192 | INFERRED | skeleton 5007, block; 3 ticks; Kerapac cast sounds 50640/50512 + the Shatter's staff sounds 10653/26211/26209; twin of Nodon 34233 | launch tick; the hit lands 2 ticks later | `;;nxt boss kerapacfx auto`, `;;npcanim 34192 Kerapac` |
| Entrance (leaps into the arena) | seq 34186 | INFERRED | skeleton 5007, block; 12 ticks; the walk cycle's wing sounds then landing footfalls; wiki Entrance.gif 8.69 s | the first frame that shows him | enter the colosseum, `;;npcanim 34186 Kerapac` |
| Death (Kerapac, HM echoes) | seq 34189 | INFERRED | skeleton 5007, block; 5 ticks; twin of Nodon 34230; dragonkin death sounds 48300/48301 | killing tick (profiles.tsv `deathAnim`, `deathTicks` 5) | kill him, `;;npcanim 34189 Kerapac` |
| Phase 1->2, 2->3 (the Needle) | seq 34199 | INFERRED | skeleton 5007, block; 12 ticks; time sounds 49596/49597 shared with the Shatter's draw-back | the tick the phase ends | `;;nxt boss kerapacfx phase`, `;;npcanim 34199 Kerapac` |
| Normal phase 4 (Staff of Armadyl) | seq 34200 | INFERRED | skeleton 5007, block; 8 ticks; Needle sound 49596 then the lightning family 4978x | the tick phase 3 ends (normal) | `;;nxt boss kerapacfx phase` x3, `;;npcanim 34200 Kerapac` |
| Rooted strikes | seq 34190 | INFERRED | skeleton 5007, block; 3 ticks; twin of the Nodon melee swing 34231 (step + heavy footfall) | every strike tick (with its hit) | `;;nxt boss kerapacfx slam` and stay next to him, `;;npcanim 34190 Kerapac` |
| Jumping Slam impact (7x7) | spot 7487 (tile graphic) | INFERRED | model 123012: bright flash 2 tiles, scale 300 = ~5 tiles, one 15-cycle frame (seq 34246, the last of the effect batch; reused later as a generic flash) | landing = damage tick, centred on his 3x3 | `;;nxt boss kerapacfx slam` |
| Lightning Strike walls | spot 7500 (tile graphics along the front, every 3rd tile, every tick) | INFERRED | NPC 28071 (unnamed, no options, inside Kerapac's NPC block 28068-28077) = model 123005 (2-tile lightning bolt) + render 4574 whose only sequence is the looping 34222; spot 7500 is exactly model 123005 + seq 34222 (scale 250). The NPC itself cannot be placed (the framework's diagnostic creator refuses a nameless definition) | the tick the wall appears and every step after, on the damaging band's front row | `;;nxt boss kerapacfx lightning`; `;;npc 28071` is refused (no name) |

APPROXIMATED added: **APX-kerapac-entrance** (`attacks.tsv const:entranceTicks` = 12): he begins attacking when the
entrance sequence (360 frames) has played ("Use a vulnerability bomb on Kerapac after the animation ends"). Before this he
attacked 2 ticks after landing, which would have cut the entrance.

Engine fact found on the way: a **spawned (fighting)** NPC first appears on the NPC_INFO of the tick after its spawn, so the
entrance is queued one tick after `attached()`; a **placed** echo appears on its placement tick and animates at once (both
proven on the wire, including an echo placed by the live rotation inside the combat pass).

## 4. What stays UNBOUND, and why
- **Projectiles** - Kerapac's auto-attack, the Shatter's charge toward the player and its "green projectiles" drawn back,
  the HM phase-4 echoes' shots. No param/script names a projectile for Kerapac. The candidates in the effect block are
  ambiguous: green/gold twins of one lightning-bolt model (7489/7490 green + 7491 gold on seq 34203; 7494 green / 7492 gold
  on seq 7031; 7500 green / 7501 gold on seq 34222), static orbs 7507/7508 (red, 123003/123004 - probably Nodon Front),
  7486 (a looping effect floating 1.2-4.7 tiles up, seq 34202 - a channel glow?), 7496 (a 7-tile sky plane at 7-8 tiles, seq
  31928), 7499 (a complex gold/white model, seq 18108), 7502 (a single green triangle). The green/gold twins may be
  Kerapac vs Echo (the golden echo) or Needle vs Staff of Armadyl; without a naming source they are not wired. To identify one
  live, the id would first need a presentation row (the facade refuses unlisted ids).
- **Candidate sequences not wired**: 34191 (90 frames, silent, twin of the Nodon silent 34232 - a block; the boss framework
  never plays a block for a boss NPC, so it is not needed), 34194 (8 ticks), 34195 (1-tick held pose), 34196 (4.3 ticks) -
  roles unresolved (root pose? Shatter draw-back?). Preview any of them with `;;npcanim <id> Kerapac`.
- **Dive continuity**: the slam's landing is a server teleport, so the client removes Kerapac at the launch spot and re-adds
  him (standing) on the landing tile the next tick; NPC force movement is behind the verified-flag gate (pending ledger).
- **Long sequences cut**: transition 34199 (12 t) / enrage 34200 (8 t) vs the 5-tick APPROXIMATED transition; the 16-tick
  Overcharge is cut by his phase-4 attacks and his east-edge teleport.
- **HUD**: boss health bar, Kerapac's Fury buff icon, the Warp Time extra action button - BAR/BUFF/IFACE are refused by the
  presentation framework (DECISIONS #5, pending ledger). **Sounds**: SOUND refused; the wired sequences carry their own
  sound effects, which the client plays with them.
- Player clones (model 121926 is a flat 1-tile quad; their weapon-struct attack sequences would have no skeleton to move),
  the golden echo tint (tints pending ledger), the tear's open/close (it keeps its own idle, render 2986).

## 5. Shared-file insertions
None. Changed files are Kerapac's own: `Native950BKerapac.java` (+2 lines: register the preview command, call
`Native950BKerapacVisuals.verify()`), `Native950BKerapacEncounter.java`, `Native950BKerapacTimeThreads.java`, new
`Native950BKerapacVisuals.java`, new `Native950BKerapacVisualsAcceptance.java`, new `tests/modern947/Native950BKerapacVisualsTest.java`,
and `resources/native950/bosses/kerapac/{attacks.tsv, pins.properties, presentation.tsv, profiles.tsv, LIMITATIONS.md}`.
The preview uses the framework's existing `Native950BossDevCommand.register` hook. The presentation allow-list machinery is
untouched (13 new Kerapac rows, all evidence `a`).

## 6. Tests and gates
(see section 8 for the numbers of the final gate run)
- `Native950BKerapacVisualsAcceptance` - one encrypted session, gateway + mode reply, real ticks. Decoders written in the
  test: NPC_INFO bit reader (retained selectors + addition records), the NPC animation block (4 x smart2or4null + delay),
  the NPC spot record, zone-addressed MAP_ANIM. Asserted: entrance on the NPC_INFO that adds 28069; first auto exactly 12
  ticks later, the hit 2 ticks after the cast; Shatter/Slam/Lightning on their shout/launch ticks; the slam impact only on
  the landing tick, centred on the 3x3 landing body, the stun on the same tick; rooted strike sequence on the tick its hit
  lands; the wall's bolts on the band's front the tick it appears, one tile further the next tick, and on the player's row
  on the exact tick the lightning hits; transitions 34199 x2 and 34200; the phase-2 echo (forced and live rotation) added
  and animating with Kerapac on the same tick; death 34189; hard mode 34199 x2, Overcharge 34201 + spot 7497 on one tick,
  the three phase-4 echoes casting 34192, a restrained echo's death 34189; the preview command; no presentation refusals.
- Negative control: the same source compiled against master (out/base) with `-Dkerapac.visuals.soft=true` reports
  **25 of 67 checks FAILED - exactly the 25 visual checks** (including the preview command, absent on master); all
  mechanics checks pass
  (`out/v-kerapac-scratch/negative-control-master.log`).
- `Native950BKerapacVisualsTest` (JUnit): bolts always on the damaging band, visual gaps, the graded id table.

## 7. How to check it in game
`;;nxt boss kerapac tp` -> Colosseum gateway -> Enter -> Normal/Hard -> run to the drain. Watch the entrance, then use
`;;nxt boss kerapacfx auto|shatter|slam|lightning|phase` (phase repeatedly reaches phase 4: enrage in normal mode, Overcharge
in hard mode). `;;npcanim <seq> Kerapac` replays any sequence on him (including the unbound candidates 34191, 34194-34196).

## 8. Gate results (27 Sep, head of q/v-kerapac)
| gate | result |
|---|---|
| `q_compile_full v-kerapac` | OK (out/v-kerapac-full) |
| JUnit gate (`gate.sh junit`, out/gate-v-kerapac) | **OK (3,108 tests)**, 332 suites = merged-master baseline 3,105 + 3 new (`Native950BKerapacVisualsTest`) |
| `Native950BKerapacVisualsAcceptance` | PASS (68 checks) |
| `Native950BKerapacAcceptance` (first pass) | PASS (110 checks) |
| BossSeam / BossData / BossRoster / BossRewards / BossWorld | PASS / PASS / PASS / PASS / PASS |
| negative control (acceptance compiled against master out/base, soft mode) | FAILS: 25 of 67 checks = every visual check |
| `q_check_eol v-kerapac` | 0 rewritten files |

## 9. Live checks for the user
| what to look at | how | if it looks wrong |
|---|---|---|
| entrance leap (34186) as he appears, then 12 ticks before his first attack | enter, run to the drain | swap `SEQ_ENTRANCE`; candidates 34194/34196/34199 |
| auto-attack cast (34192) | `;;nxt boss kerapacfx auto` | candidates 34190/34191 |
| Shatter staff raise/slam (34198) | `;;nxt boss kerapacfx shatter` | cache-proven role |
| Jumping Slam (34193), impact flash 7487 on the landing, rooted strikes (34190) | `;;nxt boss kerapacfx slam`, stay beside him | impact: other flash candidates in section 4 |
| Lightning Strike channel (34197) + bolts 7500 sweeping with the wall | `;;nxt boss kerapacfx lightning` | bolt candidates 7494 (green) / 7493 (gold giant) |
| transitions 34199 (phases 2-3), 34200 (normal phase 4), Overcharge 34201 + 7497 (hard phase 4) | `;;nxt boss kerapacfx phase` (repeat) | swap `SEQ_TRANSITION`/`SEQ_ENRAGE` |
| death (34189) | kill him (or a hard phase-4 echo) | candidate 34194 |
| any unbound candidate sequence | `;;npcanim <id> Kerapac` (34191, 34194, 34195, 34196) | - |
All ids live in `Native950BKerapacVisuals` (one line each) plus their `presentation.tsv` / `pins.properties` rows.
