# v-kezalam - VISUALS pass report (Kezalam, the Wanderer; module 147, key `kezalam`)

Branch `q/v-kezalam` (worktree `temp/bosses10/wt/v-kezalam`), base = merged master 1538029 + `q/int-sanctum` 605e0cb
(fast-forward). Commits: d0ba331 (wiring), 4fc9ff3 (visuals acceptance + buff varp + scarab/telegraph fixes), d78d62a
(JUnit + LIMITATIONS), plus the report commit. Scratch evidence: `temp/bosses10/scratch-v-kezalam/` (probes KezVis1-9,
cache dumps `dump/*.tsv`, `an*.py`, `mbox.py` RT7 model bounds, `sw.py` CS2 switch tables, `models/*.bin`).

## 1. What changed on screen

Before: two auto-attack sequences and a generic "cast" on every special, one siphon sequence, four flat quads re-sent every
2 ticks as telegraphs (with wrong sizes: 8211-8215 are 1/3/5/7/9 tiles, not 3/5/7/10), a death sequence, and nothing on the
adds or the buff bars. Now: every attack and phase has its own Kezalam sequence from her skeleton; every Sanctum Blast square
is drawn once with a Sanctum telegraph spot of the right size whose own sequence fades exactly on the damage tick; the
scarabs block, die and wind up before exploding; destroyed obelisks crumble; the siphon channel is kept up while she is
immune; both sweeps animate; and Divine Protection / Recently Resurrected / Resurrection Sickness appear on the native
buff/debuff bars with their stack count and timers. Every wired sequence also brings its own cache sound table (her voice,
footsteps, slams), so the fight is no longer silent.

## 2. Evidence (how the ids were tied to the fight)

1. **Typed params.** No ANIMATION/SPOTANIM-typed param exists on 31100/31113, the obelisks 31101/31102, the scarab 31097,
   the shards 31090-31095 or the Beasts struct 50089 (types read from index 2 group 11 opcode 101 for every param they
   carry). 9012/9013 (type 209) are the NM/HM kill-count varbits 55732/55733 (read by the log scripts 6732/11286/13304...);
   9114-9117 (type 93) are shared by every modern boss and are not visual. Typed SPOTANIM params 2920/2933/2940 exist on
   Sanctum sequences, but only on Nakatra's cast 36049 (8181 cast / 8182 projectile / 8183 impact) - not Kezalam's.
   **Client scripts** are the typed evidence for the buffs: 11077 (buff-bar stack switch) case 50063 returns varp 11774;
   4252 (duration writer) and 11073 (buff variable) have matching cases for 50064 and 50065 (the same route as Berserk).
2. **Skeleton.** Sequence opcode 25 names an index-56 keyframe set whose header is `version, u16 skeleton, u32 length`.
   Render 4760 (Kezalam) stand 36025 -> set 1998 -> skeleton 5194. Every sequence in the cache on skeleton 5194:
   34997-35007 (an older dark-beast block), 35165 (Dark beast 29943, render 4664), **36025-36039 (Kezalam)** and 36095-36109
   (the same fifteen keyframe sets again, carrying the dark-beast sound tables on 1992/2003/1997/walk/run). Kezalam's race is
   "Dark beast" on the wiki. Only 36025-36039 are used; `Native950BKezalamVisuals.verify()` re-checks at startup that every
   `boss.*` sequence sits on the stand's skeleton and passes `compatibleWithRender(4760, seq)`.
3. **Allocation + timing.** Sequence lengths (30 cycles per tick) and each sequence's own opcode-13 sound table (sound id and
   cycle) were matched to the wiki timings. Telegraph models were measured from their RT7 vertex bounds (index 47): family
   8227-8296 = models 134002-134010 (squares 1-9 tiles) and 134001 (11 tiles) x sequences 36140-36146 (30/60/60/90/90/120/120
   cycles). Kezalam's lead times are 4 ticks (NM), 3 (HM) and 2 (line) = 120/90/60 cycles, and the base variant
   36141/36143/36145 is the only one with an 11x11 square at 120 cycles (Graaah), so it is hers.
4. **910 corroboration** (scarab only): combatDefs 24593/24601 (render 4042, same models as 31097) = attack 30698 /
   block 30697 / death 30699; 36040 is a re-authored copy of 30698's frames allocated right after Kezalam's block.

## 3. Every visual

| attack / phase | id(s) | grade | evidence | preview |
|---|---|---|---|---|
| Magic auto (range) | SEQ 36028 | INFERRED | skeleton 5194, 90 c; first after stand/walk/run; set 1992 = block B's dark-beast attack table; release sound 52275 @48 before the 2-tick flight | `;;npcanim 36028 Kezalam` |
| Melee auto | SEQ 36031 | INFERRED | 90 c; wind-up 57328 @7, strike 57330 @43, no release | `;;npcanim 36031 Kezalam` |
| Sanctum Blast scattered "Dhaaarken" | SEQ 36033 | INFERRED | 150 c (HM repeat 5 t later restarts it); yell @16, slam @37 | `;;nxt boss kezalamfx boss.blast.scattered` |
| Targeted "Kyaaa"/"Hrrrr" | SEQ 36032 | INFERRED | 90 c single yell @19, fits the 6 (HM 5) tick spacing | `;;nxt boss kezalamfx boss.blast.targeted` |
| Targeted "Graaah" (on herself, no delay) | SEQ 36039 | INFERRED | 60 c: yell @2, stomp @5, blast @8 | `;;nxt boss kezalamfx boss.blast.graaah` |
| Line "Paiiin" | SEQ 36029 | INFERRED | 210 c = 7 t = the line's own length; the 5 Aug 2024 fix (animation cut short by a missing attack delay) | `;;nxt boss kezalamfx boss.line` |
| Moonstone Prison + Soul Bomb | SEQ 36038 | INFERRED | 130 c: voice @9, slam @37 while the 3-tick bar fills | `;;nxt boss kezalamfx boss.prison` |
| Unstable Scarabs (summon) | SEQ 36036 | INFERRED | 150 c: nine stomps, voice, blast @101 | `;;nxt boss kezalamfx boss.scarabs` |
| Obelisk siphon (immune channel) | SEQ 36037, replayed every 11 t | INFERRED | 330 c, the longest; one charge sound @13 only | `;;nxt boss kezalamfx boss.siphon` |
| Siphon timeout sweep 1 / 2 | SEQ 36034 / 36035 | INFERRED | the only pair with identical sound tables (roar @2, blast @70, slam @86): "once in each direction"; each starts 3 t before its blast | `;;nxt boss kezalamfx boss.sweep.first` / `.second` |
| Death | SEQ 36030 (profiles deathAnim) | INFERRED | 240 c = deathTicks 8; death cry 57321 (only use), body fall 24999 @200; block B plays set 1997 with the dark-beast death table | `;;npcanim 36030 Kezalam` |
| Line telegraph (3x3, 2 t) | SPOT 8239 | INFERRED | model 134004 = 3x3, seq 36141 = 60 c | `;;nxt boss kezalamfx tele.3.2` |
| Hrrrr / Kyaaa+scattered / Graaah (NM, 4 t) | SPOT 8281 / 8283 / 8286 | INFERRED | models 134006 (5x5) / 134008 (7x7) / 134001 (11x11), seq 36145 = 120 c | `;;nxt boss kezalamfx tele.5.4` / `tele.7.4` / `tele.10.4` |
| Same, hard mode (3 t) | SPOT 8261 / 8263 / 8266 | INFERRED | same models, seq 36143 = 90 c | `;;nxt boss kezalamfx tele.5.3` / `tele.7.3` / `tele.10.3` |
| Volatile scarab wind-up (2 t before the explosion) | SEQ 36040 | INFERRED | frames of the 910 scarab attack 30698; allocated after Kezalam's block; 52 c | `;;nxt boss kezalamfx scarab.explode` |
| Scarab hit (once susceptible) | SEQ 30697 | INFERRED | 910 combatDefs defenceAnim (24593/24601), render 4042 family | `;;npcanim 30697 Volatile scarab` |
| Scarab death | SEQ 30699 (profiles deathAnim, deathTicks 8) | INFERRED | 910 combatDefs deathAnim (24593/24601), render 4042 family | `;;npcanim 30699 Volatile scarab` |
| Obelisk destroyed | SEQ 35994 (profiles deathAnim, deathTicks 3) | INFERRED | the obelisk render 4755's only other sequence (frames 33369 next to the stand's 33368), 69 c, sounds 57405/57406/57409 | `;;npcanim 35994 Moonstone Obelisk` |
| Divine Protection (3 stacks) | buff struct 50063 + varp 11774 | CACHE-PROVEN | struct "Divine Protection" (8110 stack flag); script 11077 case 50063 reads varp 11774 | shown after the ledge jump; `;;nxt boss kezalamfx buff.divine` |
| Recently Resurrected (5 t) | buff struct 50064 | CACHE-PROVEN | struct name + 8112 timer; 4252/11073 cases share its var | a normal-mode revive |
| Resurrection Sickness (20 t) | debuff struct 50065 | CACHE-PROVEN | struct name, 8109 = 1 debuff, 8112 timer; 4252/11073 cases | a normal-mode revive |

Timing (asserted on the wire): autos, yells and specials animate on their start tick; scattered/Kyaaa/Hrrrr squares appear
2 ticks after the yell, Graaah and the first line pair on the yell tick, each line pair one tick apart; every telegraph is
sent once and its sequence lasts until the landing tick; the siphon sequence starts on the phase tick and is replayed on
its 11th tick; sweep 1 on the timeout tick and sweep 2 with the first blast 3 ticks later; the scarab wind-up 2 ticks before
the explosion; the obelisk and Kezalam death sequences on the death tick; buffs on the revive tick, removed exactly 5 / 20
ticks later.

## 4. What stays UNBOUND and why

- Magic auto projectile/impact: nothing in the cache links a projectile or impact spot to Kezalam (the only typed
  cast/projectile/impact params in the Sanctum are Nakatra's 36049), and no other Sanctum spot has a projectile rig with a
  timing match.
- Soul Bomb falling star: no cache link (8216-8218 are static-sequence spots with no reference), and the facade's projectile
  geometry (at most 30 cycles per tile of horizontal travel) cannot draw an 11-tick vertical fall.
- Obelisk siphon beam, the sweep wave (the wiki: "without any floor telegraphing"), blast impact flashes (8211-8215 have no
  link), shard spawn/break: no cache link.
- Adrenaline bar and the obelisk timer bar at the top of the interface (boss HUD 1490 route not derived, DECISIONS #5), the
  prison's blue bar and the scarab charge bars: bars and overlays are refused by the facade (LIMIT).
- Sounds: the facade refuses sound ids; the sequences' own sound tables play instead.

## 5. Fight-behaviour changes made for the visuals (flagged)

- **Line attack delay** (`const:lineAttackDelayTicks` = 7, APX-kezalam-line-delay, quote from the Kezalam page update
  history rev 37170886): after the line the next action waits 7 ticks instead of 5, so the 7-tick line sequence is not cut.
- Telegraphs are sent once (not every 2 ticks); a zero-delay telegraph (Graaah, the first line pair) goes out on the message
  tick instead of the next one; scattered squares whose centre lies past the floor edge are drawn from the edge tile.
- Scarab deathTicks 2 -> 8 and obelisk deathTicks 2 -> 3 so their death sequences finish before the corpse is hidden
  (hide timing only; the explosion, heal and phase logic are unchanged).
- The Divine Protection chatbox line stays; the buff bars are now shown as well.

## 6. Shared-file insertions

- `game/com/rs/game/player/client/Native950BuffBar.java` (marked `// BOSSES10-VIS kezalam:`), CRLF preserved:
  1. three `DRIVEN` rows: 50063 (buff, no timer), 50064 (buff, duration route), 50065 (debuff, duration route) - each
     re-verified by the existing `verifyCacheBindings()` (side, sort keys, timer flag, name);
  2. `divineProtection(Player, int)`: writes varp 11774 and shows/clears 50063, exactly like the Bloodlust stack path
     (the facade's `var()` goes through the UI binding allow-list, which does not declare 11774).
- No other shared file. Own files: `C/Native950BKezalam{,Encounter,Adds,Sanctum,Visuals,VisualsAcceptance}.java`,
  `T/Native950BKezalamVisualsTest.java`, `R/bosses/kezalam/{visuals.tsv, presentation.tsv, pins.properties,
  profiles.tsv, attacks.tsv, LIMITATIONS.md}`.

## 7. Tests and results

- `q_compile_full v-kezalam`: OK.
- JUnit gate (`gate.sh junit`, label v-kezalam): OK (3110 tests; merged master 3105 + the 5 of `Native950BKezalamVisualsTest`).
- `Native950BKezalamVisualsAcceptance` (new): **PASS, 207 checks**, 13 scenarios - decodes NPC_INFO animation blocks,
  MAP_ANIM after UPDATE_ZONE_PARTIAL_FOLLOWS (spot id and tile), RUNCLIENTSCRIPT 10624/4252 arguments and VARP_SMALL/LARGE,
  all from the encrypted frames of a real session; also asserts no `presentation:` refusal in the whole fight.
- **Negative control** (the acceptance compiled against master's classes `out/base` and run with master's resources):
  FAIL, 10 of 13 scenarios fail by name (buffs, scattered telegraphs, targeted, line, prison, scarabs, siphon, sweeps,
  revive buffs, hard-mode telegraphs); the 3 that pass on master are the auto attacks and the death sequence (first-pass
  ids, now evidenced and kept) and hygiene. Log: `temp/bosses10/out/v-kezalam-logs/negative.log`.
- `Native950BKezalamAcceptance`: PASS 278 checks (unit 0.9 and `-Dkezalam.unit=0.1`); `Native950BNakatraAcceptance`: PASS 124.
- Boss-framework acceptances BossSeam, BossData, BossRoster, BossRewards, BossWorld: PASS. Buff-bar dependents
  Firemaking, NecromancyAbility, CombatPresentation: PASS; AbilityBar fails exactly as on merged master (known-failing list,
  "unregistered Defence row leaves the slot alone").
- `q_check_eol v-kezalam`: 0 rewritten files.
- Logs: `temp/bosses10/out/v-kezalam-logs/`, `temp/bosses10/out/gate-v-kezalam/`.

## 8. LIVE checks (user)

| check | how |
|---|---|
| Each Kezalam sequence looks like its role (magic cast, melee swipe, yells, line, prison, scarab summon, siphon, both sweeps, death) - remap in `visuals.tsv` if one is swapped | inside an instance: `;;nxt boss kezalamfx list`, then `;;nxt boss kezalamfx boss.<role>`; or `;;npcanim 360xx Kezalam` |
| Telegraph squares: size and colour read as the Sanctum Blast warning, fade as the blast lands; if the base variant looks wrong, the alternative family is seqs 36142/36144/36146 (e.g. spots 8251/8253, 8271/8273, 8291/8293; switching needs the visuals.tsv id plus a presentation.tsv row and pin) | `;;nxt boss kezalamfx tele.7.4` (centred on your tile), then fight |
| Graaah 11x11 vs the wiki's 10x10 | stand within 2 tiles when a targeted blast fires |
| Scarab wind-up 36040 / block 30697 / death 30699, obelisk crumble 35994 | Unstable Scarabs; destroy an obelisk in the siphon |
| Buff bars: Divine Protection shows "3" after the ledge jump, drops per revive; Recently Resurrected / Resurrection Sickness countdowns | normal-mode run, die to a Soul Bomb |
| The line attack's 7-tick delay feels right in the rotation | phase 2/3 |

## 9. Final gate numbers (HEAD d78d62a)

- `q_compile_full v-kezalam`: OK (out/v-kezalam-full).
- JUnit gate: **OK (3110 tests)**, 332 suites = merged master / int-sanctum 3105 + 5 new (`Native950BKezalamVisualsTest`).
- Acceptance gate (full build): BossSeam, BossData, BossRoster, BossRewards, BossWorld, BKezalam, BKezalamVisuals,
  BNakatra, Firemaking, NecromancyAbility, CombatPresentation PASS; AbilityBar FAIL (pre-existing, identical on merged master).
- `q_check_eol v-kezalam`: 0 rewritten files.
