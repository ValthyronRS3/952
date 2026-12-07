# telos report - Telos, the Warden / Gregorovic / TzTok-Jad (BOSSAUTH, 4 Oct 2026)

Agent `telos`. Branch `b/telos` (base master cc911e5), worktree `temp/bossauth/wt/telos`, 13 commits a2bfd0d..f1ba311.
Audit: `status/telos-audit.md`. Status/REQUESTS: `status/telos.md`. Per-row citations (page/section/revid/quote/grade) are
also kept next to the data: `resources/native950/bosses/{telos,gregorovic,tztok-jad}/authenticity.tsv` (not read by code).
Logs: `out/gate-telos-final/` (acceptances), `out/gate-telos-junit-final/` (JUnit), `out/telos-logs/` (runs, negative controls).

## 0. Gates (final code)

| gate | result |
|---|---|
| `q_compile_full telos` | OK |
| JUnit (`junit-gate.sh`, 425 suites) | 3,729 run, 6 failures = the baseline six (CityPopulations x2, Bindings x4); +3 new tests, all PASS |
| Acceptances (`gate.sh accept`, 29 programs, `out/gate-telos-final`) | 28 PASS + Seam (known); the three authenticity acceptances re-run at HEAD f1ba311 PASS (`out/gate-telos-final-head`) |
| `Native950BossSeamAcceptance` | keeps its known first error (`boss Thrower#test:boss-thrower.standing failed and was isolated`) |
| `q_check_eol telos` | 0 rewritten files |
| Negative controls (each new acceptance compiled against `out/base`, run with master resources) | Telos 24 of 25 scenarios FAIL by name; Gregorovic 6 of 7; TzTok-Jad 4 of 4 - the two that pass on master are deliberate regression guards (below) |

Grades: AUTHENTIC (current wiki), CACHE-PROVEN (950 cache, pinned), INFERRED (cache evidence, live check wanted),
APPROXIMATED (the wiki publishes no number; ours is flagged), LIMIT (engine/client cannot show it faithfully).
Wiki sources fetched 4 Oct 2026: S = Telos, the Warden/Strategies (revid 37083799); T = Telos, the Warden (37182354);
TT = Transcript:Telos, the Warden (36517329). Test column: TA = Native950BTelosAuthenticityAcceptance scenario number,
GA = Native950BGregorovicAuthenticityAcceptance, JA = Native950BTztokJadAuthenticityAcceptance.

## 1. Telos, the Warden (`telos`)

| # | item | before (master) | after (b/telos) | evidence | test |
|---|---|---|---|---|---|
| T1 | So Much Power timing | fired at any attack once the bar filled (mid auto run), then hidden auto + 3 | only at a special slot; the rotation index is kept; hidden auto + 2 autos, then the displaced special | S Attacks (Bomb) / Attack rotation / High damage bomb: "overrides the next special attack in line when the bar is filled" - AUTHENTIC | TA3 |
| T2 | Phase 3 Spec Skip | only after the 10-auto start | once, in the first rotation, before Uppercut, whatever the first special | S Attack rotation note: "In Phase 3, they are encountered in the first rotation of the phase regardless of the first special attack, though it is only encountered once." | TA4, TA5 (TA6 guard) |
| T3 | Phase 4 skip | unreachable | 3 autos, skip, 3 autos, Hold Still - only when the skip was phase 3's last mechanic | S note: "In Phase 4, the special attack skip is only encountered if the skip was also the last encountered mechanic in Phase 3." | TA7 |
| T4 | Hold Still timing | smash on the cast tick, stomp tick 5, 6-tick special | smash + stun/bind tick 3, stomp aimed tick 6, lands tick 8, next auto after 9 ticks | cache seq 28935 frame sounds: smash 5445 at 81 cycles (2.70 t), jump 14810 at 194 c, land 5094 at 232 c (7.73 t), 271 c long - INFERRED | TA8; Native950BTelosVisualsAcceptance (stomp spot now tick 8) |
| T5 | Stomp prayer disable | `disablePrayers(9)`: every prayer closed for 9 ticks, no debuff | protection prayers / deflect curses closed and blocked 8 ticks (4.8 s); debuff 37423 on the buff bar | S Attacks (Stun): "disable any overhead protection prayers/curses for 5 seconds if struck"; status page Protection prayers and deflection curses disabled (36991144), Telos row: "for 4.8 seconds"; struct 37423 "You are unable to use overhead protection prayers and deflection curses." - AUTHENTIC / CACHE-PROVEN | TA9 |
| T6 | Uppercut aim | aimed where the player stood at the shout | aim re-taken when the marker appears (tick 3), damage tick 6 | S Attacks (Uppercut): "on the correct tick, which is 1 tick after the overhead dialogue disappears" - INFERRED | TA10 |
| T7 | Tendril drag | dragged anyone farther than 1 tile | drags only a player beyond the equipped weapon's maximum range; "always attackable with melee" only while dragged; tendril loc falls back to the player tile at the arena edge (crash fix) | T Update history 16 Jan 2017: "Telos will now drag players into melee distance when casting tendrils if they're outside the max range of their equipped weapon." | TA11 |
| T8 | Red stream on Telos | +30% on auto-attacks only | +30% on every Telos attack (autos, uppercut, smash, stomp, So Much Power, barrage, shockwave, weak bomb) | S Phase 3: "its attacks deal 30% more damage" | TA12 (shockwave 2,000 -> 2,600) |
| T9 | Magic barrage accuracy | never missed (`Accuracy.ALWAYS`) | rolled at affinity 100 (hit chance 2,577 / armour rating); a miss becomes a second unavoidable hit at 50% | S Phase 2: "with sufficient armour rating, it is possible for a hit to miss; if this happens, a second, unavoidable hit will be inflicted, which deals 50% less damage" | TA14 (Achto Teralith set) |
| T10 | Magic barrage length | shot count fixed at the cast (ceil(anima/15)), bar emptied at once | the bar pays 15 a shot every 2 ticks while it holds anima, so anima gained meanwhile (black stream) prolongs it; an empty bar fires one weak shot | S Phase 2 / Magical Onslaught: "block the black stream to prevent Telos from performing this attack indefinitely"; "If the attack is initiated and the bar is empty, only one weak projectile is launched" - rule AUTHENTIC, numbers APPROXIMATED | TA15 |
| T11 | Virus cadence | every 2 ticks (25 hits) | every tick from 2 ticks after the cast (49 hits over the 30 s); the Coursing Through You tracker counts 49 | Black virus (36246183): "every 0.6 seconds" | TA13; Native950AchievementTelosAcceptance |
| T12 | Phase 5 virus | same base as phases 2/3 | base x2 (300 a tick at 0%) | S Enrage (100%): "significantly stronger than those in phase 2 and 3" - factor APPROXIMATED | TA13 |
| T13 | Invented chat lines | virus start "Clear the ... virus ...", cleanse "The anima stream cleanses the virus.", P5 bomb overhead "You dare to challenge my power?" | removed | S (no such text); TT (no such line) | TA13, TA21 |
| T14 | Phase 4 indicator golems | three of the font's colour | one pure, one corrupt, one volcanic | S Instant-kill Bomb: "one pure, volcanic and corrupted anima-golem" | TA16 |
| T15 | Volcanic golem stun | could stun from spawn | no stun in its first 5 ticks | Volcanic anima-golem (37143229): "an initial three second period before they can successfully stun the player" | TA22 |
| T16 | Phase 5 golem sets | fixed cycle from a random start | each set = all three types in a random order, never the previous set's last type first | S Phase 5: "All three golem sets must be cycled before it can resummon them ... The golems may not be summoned back-to-back either" | TA20; JUnit golemSetsCycleEveryType... |
| T17 | Phase 5 golem message | none | "Kill the anima-golems near their respective font to charge it." | S Fonts: "a message will appear informing the player to kill the anima-golems near their respective font to charge it" - text APPROXIMATED | TA20 |
| T18 | First phase-3 drain at 3300%+ | missing | empties prayer and adrenaline when Telos has not touched the red beam | S Phase 3: "if Telos does not touch the red beam at the start of phase 3, the first drain will fully drain prayer and adrenaline" | TA18 |
| T19 | Phase 4 -> 5 | "Telos begins smashing the platform!"; necromancy stacks kept | no smash message; Necrosis and Residual Souls wiped | S Phase 5: "Necrosis and Residual Soul stacks will be completely wiped off during transition" | TA19 |
| T20 | Teleport after the kill | allowed as soon as Telos died | refused (red) and the Trove of Telos opens until Claim / Continue | T Drop mechanics: "attempting to do so beforehand will prompt the Trove of Telos interface to appear" | TA23 |
| T21 | Message colours | plain | teleport refusal and streak cap red, GOLD in #FAB402 | T Strategies `{{RSFont|A magical force prevents your teleport!|color=red}}`; T Drop mechanics streak-cap message `colour=red`; TT Reaching gold prize tier `{{Colour|#FAB402|GOLD}}` | TA23, TA25 |
| T22 | Starting-enrage message | plain "Telos enrage: N%." | red | T Update history 1 Jul 2019: "now appears in red" (text APPROXIMATED) | TA2 |
| T23 | Colourblind mode | saved preference, never applied | green stream / green virus buff entries become Blue stream 27829 / Blue virus 28853 | Roots (37182374): "replaces the green stream with the blue stream and the green virus with the blue virus"; struct names - CACHE-PROVEN (presentation.tsv BUFF rows, sha256 pinned) | TA17 |
| T24 | Music | none | "Anima" (track 1310, archive 23634) in squares 59,109 / 59,110 / 60,109 / 60,110 (lobby + arena; the instance plays its source square) | Anima (music track) (36627614): "unlocked in the Heart of Gielinor by entering the area before jumping down to the boss battle with Telos" - CACHE-PROVEN | TA1 |
| T25 | Soothsayer Sybil (npc 22890; ops Talk to / Reset enrage / Claim loot, CACHE-PROVEN) | one invented line; a custom reset prompt; Claim opened the trove | Native950BTelosSybil: the transcript verbatim - Talk to before / after fighting (every topic), Reset enrage (0%: "The great elemental slumbers. Its rage has yet to grow."; otherwise her question, both options and answers), Claim loot "You have no items to claim." | Transcript:Soothsayer Sybil (26404387); Soothsayer Sybil (37141646): "it is bugged to show nothing when used" | TA24 |

Verified unchanged (AUTHENTIC, audit rows T1-T9, T11, T22-T23, T26-T27, T30-T31, T36-T37, T40-T41, T43, T46, T50-T51,
T55, T58, T60-T61, T63, T71, T73-T76, T82, T86, T88-T90): life points and phase floors, level 2000 + 10/%, infobox stats,
So Much Power 5,555 + 111.1 x floor(e/10), tendril heals/break/drain, phase 3 drains, streams, golem life points, Freedom
thresholds, phase 1/2/5 rotations and carry-over, font charges, unique formula (Module:Telos calculator; JUnit), pet and
trophy rates, death retention 5..75% (JUnit), streak cap 200.

## 2. Gregorovic (`gregorovic`, guest in the heart family)

| # | item | before (master) | after (b/telos) | evidence | test |
|---|---|---|---|---|---|
| G1 | Attack range | 2 from the start, yet he attacked from any distance and never closed past his ranged reach | 8 for his first two autos, then 2; he walks in himself | Gregorovic/Strategies (37168454) Overview: "When Gregorovic spawns, he possesses an attack range of 8, although he will quickly move in to an attack range of 2 after using two auto-attacks." | GA1 |
| G2 | Glaive throw area | shadow tile + east, north, north-east | shadow tile + east, south-east, south | Strategies, Glaive throw: "with the east, south-east and southern tile from the shadow also being danger zones" | GA2 |
| G3 | Spirit lines | none (retired on the same tick) | mania "Hehehahahe.", delirium "Accept the unreal.", rage "Hatred is power."; the spirit lingers 2 ticks to say it | Spirit of mania / delirium / rage (37143986 / 37143987 / 37143985) | GA3 |
| G4 | Lonely line | none | "I'm so lonely." every 10 ticks (APPROXIMATED) while nobody is in the arena and someone waits in the instance lobby | Gregorovic (37185264) Trivia | GA4 |
| G5 | Spirit of mania | random jump to the next special | attack cycle 4 -> 3 -> 2 ticks per mania spirit (step APPROXIMATED) | Spirit of mania: "increased attack rate (which will increase the frequency of his special attacks)" | GA5 |
| G6 | Poison | 910 DoT: 33-tick strikes, linear decay over minutes, no message | lasts 18 s (30 ticks) from the last application; strikes on application and every 10 s (17 ticks); filterable "You have been poisoned!"; Venomblood still negates it | Poison (37186363): "Gregorovic's poison is unique as it only lasts 18 seconds", "it strikes every 10 seconds or whenever an attack re-applies it"; Gregorovic Update history 24 Feb 2020; Venomblood (37185934) | GA6, GA7 (guard) |
| G7 | Boss timer player max | identity 2 | 1 (`identity.properties`; heart's Heart spec reads it after the merge, master hard-codes 2) | Instance (37158127): Heart generals row (rowspan 4) = 1 | metadata (no runtime reader on master) |

Verified unchanged: stats and affinities, rotation (3 autos, Trick knife, 3, Summon spirit, 3, Glaive throw), trick knife,
shadows, hard-mode Join Me, glaive damage 1,800 (infobox; the strategy text says 1,700), drops.tsv = the current revision
37185264 (pre-roll 6/256, hard 6/179; essence 1/64, hard 1/44; commons; shark 3/32; head 1/500; seals; sigil).

## 3. TzTok-Jad (`tztok-jad`, inside the shared Fight Cave waves)

| # | item | before (master) | after (b/telos) | evidence | test |
|---|---|---|---|---|---|
| J1 | Wave 1 | nothing | TzHaar-Mej-Jal (npc 2617, CACHE-PROVEN) chathead: "You're on your own now, JalYt. Prepare to fight for your life!" | Transcript:TzHaar-Mej-Jal (36342816), Fight Cave | JA1 |
| J2 | Wave 63 | plain game message | chathead: "Look out, here comes TzTok-Jad!" | same | JA2 |
| J3 | Victory | plain game message | chathead, 2 ticks after the player stands outside: "You even defeated TzTok-Jad, I am most impressed! Please accept this gift as a reward." | same | JA3 |
| J4 | Death / exit with Tokkul | nothing | chathead: "Well done in the cave, here take Tokkul as reward." | same ("After dying in the Fight Cave"; the exit case INFERRED) | JA4 |
| J5 | No Tokkul earned | nothing | chathead: "Well I suppose you tried... better luck next time." | same | - (unreachable while every reached wave pays 128) |

Verified unchanged: stats, 50-95% of max life points up to 8,000 blocked by the right prayer, styles and the melee rule,
healers at 50%, 16,064 Tokkul + fire cape, head 1/10, 128 Tokkul a wave on death, no music (Fight Cave infobox).

## 4. Every APPROXIMATED and LIMIT row

APPROXIMATED (the wiki publishes no number):
- Telos: stomp 4,255 x (1 + e/250); Hold Still smash 0..2,000 scaled; tendril player damage 300..600 scaled every 2 ticks;
  uppercut 1,000..3,010 scaled; barrage 15 anima a shot, 2-tick cadence, 500 + 300n damage, stream gain 3 a tick (a fed
  barrage lasts longer, not forever); virus 150 scaled a tick, phase 5 x2 (the 10x final hit after 30 s is AUTHENTIC);
  phase-5 golem message text; starting-enrage text; post-kill teleport refusal text (the fight's text reused); the red hex
  ff0000 (codebase convention for the wiki's "red"); auto-attacks 1,324 x (1 + e/250) (22,508 at 4000%, wiki "over
  20,000"); phase-5 virus after the rotation's 10 autos (the buff pages' "once Telos reaches 50% anima" cannot hold with 4
  anima an auto); volcanic stun chance 1/5; Sybil's seven post-fight topics on two option pages ("More..." is local; the
  950 option box draws five rows) and topics returning to the menu (INFERRED). Kept from master and listed in the audit:
  green-stream prayer drain at 1000%+ (5), font drain 20% of its maximum, pure golem growth, ceiling collapse damage and
  period, red stream spots, phase-3 bar speeds, the +3-tick first stream, wake radius 7, anti-safespot rock period, font
  knockout 15 ticks, common-loot weights and quantities.
- Gregorovic: glaive delay 4 ticks (wiki "two seconds" vs the knife-fall sounds of spot 6139 at 6.2 ticks); lonely
  interval 10 ticks; poison strength 100..400 (hard 200..800) x 1.2 per Delirium spirit and the 1-in-5 chance (910); the
  mania step; rage +20% / delirium x1.2 magnitudes.
- TzTok-Jad: attack timings (melee +1, ranged +4 with the boulder spot at +3, magic projectile +2 / hit +3; 910 - seqs
  16195/16202 carry no frame sounds to re-time against).

INFERRED: Hold Still ticks 3/6/8/9 (seq 28935), uppercut ticks 3/6, Mej-Jal's Tokkul line on leaving by the exit.

LIMIT:
- Telos: colourblind stream locs stay green (the blue stream loc ids are not identifiable in the cache); font travel is a
  teleport, not a walk/jump (the 20-tick siphon timing is pinned by the achievement acceptances and NPC force movement is
  pending); no siphon / golem refill bars (no cache link to a headbar id); overhead lines are not mirrored into the chat
  window (format unpublished); no stat recovery from 50% enrage (rates unpublished); Soothsayer Sybil is not in the world
  (her pin 3198,6961,1 is a blocked tile and the heart-owned population skips her - REQUEST); Protect from Summoning is
  closed by the stomp but the engine's re-activation lock (Prayer.usePrayer) covers only Deflect Summoning on curses.
- Gregorovic: the poison hitsplat is the typeless splat (boss TYPELESS hits only take the REGULAR look); no combat-level
  flicker (no NPC combat-level block in the 950 NPC update); no instance music yet (REQUEST below); tier-3 luck x0.99 on
  the pre-roll lives in the heart-owned Native950HeartLoot (REQUEST).
- TzTok-Jad: the TzRek-Jad egg is not rolled (rate and threshold unpublished).

## 5. Shared / framework insertions (each marked `// BOSSAUTH telos:`)

1. `game/com/rs/game/player/client/Native950BossPlayer.java` (framework, additive): `static void disableProtectionPrayers(Player p,int ticks)`
   - closes the protection prayers / deflect curses (`Prayer.closeProtectionPrayers`) and sets the existing `PrayerBlocked`
   lock for the ticks. Used only by Telos's stomp; the existing `disablePrayers` is untouched.
2. `game/com/rs/game/Region.java` `getMusicNames`: cases 15213 / 15214 / 15469 / 15470 -> "Anima".
3. `game/com/rs/game/player/client/Native950AchievementTelos.java` (Telos-only tracker, 3 lines): the virus cadence comes
   from `Native950BTelosMechanics.VIRUS_FIRST / VIRUS_EVERY / VIRUS_TICKS / VIRUS_FULL_HITS`, so Coursing Through You
   ("after taking the full damage of the virus in phase 5") needs the 49 per-tick hits (was 25 at the 2-tick cadence).
4. `game/com/rs/game/player/client/Native950BHeartVisualsAcceptance.java` (heart-owned test): one line,
   `e[0].openingAutos = 0;` in the "Gregorovic ranged 28228" scenario (a throw from 3+ tiles is one of his two opening autos).
5. `tests/modern947/Native950RegionMusicCatalogTest.java` (shared census): `315 + 4` declared, `307 + 4` resolved,
   `241 + 1` archives (the four Anima squares).
No FRAMEWORK CHANGE: no behaviour changes for any other boss.

## 6. Tests added / changed and results

| test | kind | branch | master (negative control) |
|---|---|---|---|
| Native950BTelosAuthenticityAcceptance (new) | 25 scenarios | PASS, 204 checks | 24 FAIL by name; "a Stun/Black virus/Uppercut start is 10 autos then Uppercut" PASSES - already authentic on master, kept as a guard (`out/telos-logs/negctl-telos-authenticity-master.log`) |
| Native950BGregorovicAuthenticityAcceptance (new) | 7 scenarios | PASS, 27 checks | 6 FAIL; the Venomblood guard PASSES (master's framework poison honoured it; the rewritten poison must too) (`negctl-gregorovic-authenticity-master.log`) |
| Native950BTztokJadAuthenticityAcceptance (new) | 4 scenarios | PASS, 19 checks | 4 FAIL (`JadAuth-master.log`) |
| tests/modern947/Native950BTelosAuthenticityTest (new) | 3 JUnit | PASS | - (pure rules: golem-set orders uniform over the valid ones, unique chance per Module:Telos calculator, death retention) |
| Native950BTelosVisualsAcceptance (changed) | stomp spot check at tick 8, was 5 | PASS, 119 checks | the old tick pinned the 910 estimate; 28935's landing sound is at 7.73 ticks |
| Native950BHeartVisualsAcceptance (one line) | Gregorovic opening range | PASS, 195 checks | - |
| Native950RegionMusicCatalogTest (census) | +4 / +4 / +1 | PASS | the old numbers had no Anima rows |

Final acceptance gate (`out/gate-telos-final`, classes of a184c26; f1ba311 only adds acceptance checks and was re-run in
`out/gate-telos-final-head`), all PASS unless noted:
- my bosses: Native950BTelosAuthenticityAcceptance (204 checks), Native950BGregorovicAuthenticityAcceptance (27),
  Native950BTztokJadAuthenticityAcceptance (19), Native950BTelosAcceptance (104), Native950BTelosVisualsAcceptance (119),
  Native950BTelosRewardsAcceptance (39), Native950BHeartAcceptance (132), Native950BHeartVisualsAcceptance (195),
  Native950BossWavesAcceptance (77), Native950AchievementTelosAcceptance (448), Native950AchievementTelosAnimaAcceptance (284);
- touched systems: Native950AchievementHeartSpeedAcceptance, Native950AchievementImpactAcceptance,
  Native950AchievementKillCountersAcceptance, Native950AchievementProgressionAcceptance, Native950AchievementsAcceptance,
  Native950ClassicBossPresentationAcceptance, Native950MusicUiAcceptance, Native950BossMoleAcceptance,
  Native950QuestPresentationAcceptance, Native950LunarPriorityAcceptance, Native950BRasialAcceptance (both use the prayer
  lock), Native950InventionPerksAcceptance (its helpers are reused);
- framework: Native950BossDataAcceptance, Native950BossRosterAcceptance, Native950BossRewardsAcceptance,
  Native950BossWorldAcceptance, Native950BossInstanceWindowAcceptance PASS; Native950BossSeamAcceptance FAIL with its known
  first error.
Native950AchievementTelosAcceptance failed once in between ("All25 actual virus hits followed by a genuine kill"): the
per-tick virus broke the 25-hit tracker; fixed by insertion 3 (section 5), the acceptance itself is unchanged.
JUnit (`out/gate-telos-junit-final`): 3,729 run, the six baseline failures only. An earlier run (before the census update)
showed the music census as a seventh failure; fixed by insertion 5.

## 7. What still differs from the wiki, and why

- Every LIMIT row in section 4: missing client/engine support (force movement, headbar ids, colourblind loc ids, NPC
  combat-level flicker, typeless poison splat), unpublished rates (stat recovery, TzRek-Jad, Jad timings), or files owned by
  another agent (Sybil placement, tier-3 luck, Gregorovic music hook).
- Every APPROXIMATED number in section 4 is a best estimate the wiki does not publish; each is flagged in authenticity.tsv.
- The barrage: the wiki's "indefinitely" needs the stream gain to outpace the shot cost; with the flagged 3-a-tick gain and
  15-a-shot cost a fed barrage only runs longer. Changing either number would be a guess.
- The "nothing earned" Mej-Jal line is implemented but unreachable while every reached wave pays 128 Tokkul.

## 8. REQUESTS and merge notes (coordinator)

- Gregorovic music (heart relay, item 2): Native950HeartMusic is on b/heart only. At merge add to its `trackId`
  `if ("gregorovic".equals(key)) return 1315; // BOSSAUTH telos: Gregorovic` and "gregorovic" to its `verify()` keys.
  Evidence: wiki Heart of Gielinor (37187608) "the Gregorovic music track is unlocked upon entering the boss instance";
  Gregorovic (music track) (36627599) infobox id 1315, "unlocked in the Heart of Gielinor by entering the boss battle with
  Gregorovic"; cache table music-ui-950.tsv row `1315 21334 6221 3 Gregorovic` (track 1315, archive 21334). I removed my
  own Region row for square 13166: it would also play in the public Necropolis (threshold 3278,7052, grave 3277,7053).
- Boss timer max (heart relay, item 1): done - gregorovic `timerMaxPlayers=1` (commit 3db35a4).
- heart: place Soothsayer Sybil (22890) - the pin 3198,6961,1 is blocked; 3200,6960,1 works (the module accepts her within
  2x/3y tiles of the pin).
- heart: tier-3 luck x0.99 on the Gregorovic pre-roll denominators (Native950HeartLoot).
- Census merge: vorago also edits the same three asserts (`315 + 7`, ...): sum the additions (declared 315 + 7 + 4,
  resolved 307 + 7 + 4, archives 241 + 2 + 1) plus any other branch's rows.
- Two protection-prayer-only helpers now exist: mine (`Native950BossPlayer.disableProtectionPrayers`, shared) uses
  `closeProtectionPrayers` (closes Protect from / Deflect Summoning too, which the wiki's Protection prayers list (36956324)
  counts); heart's `Native950BHeartGeneralData.disableProtection` uses `closeDamageProtectionPrayers`. Same lock; unify on
  merge if wanted.

## 9. Live-check list

Telos (`;;nxt boss telos tp|status|kc|reset`; visuals `;;nxt boss telosfx <role|list>`):
1. `;;nxt boss telos tp`: the lobby plays "Anima" (music tab unlocks it); enter at any enrage: "Telos enrage: N%." in red.
2. Phase 1: let the anima bar fill mid auto run - So Much Power waits for the next special slot.
3. Hold Still (`;;nxt boss telosfx boss.stun` replays it): smash and stun ~1.8 s after the cast, stomp ~4.8 s; a landed
   stomp drops overhead protection prayers only, with the "Protection prayers and deflection curses disabled" debuff for
   4.8 s (Thick Skin etc. stay on). Compare the smash/stomp with the animation (INFERRED ticks).
4. Uppercut: step away after the shout but before the marker - still hit; step after the marker - dodged.
5. Tendrils with a ranged weapon inside its range: no drag; outside it: dragged.
6. Phase 2 barrage in heavy armour (Achto): some shots hit for half; let Telos stand in the black stream during it - longer.
7. Viruses tick every 0.6 s; nothing in the chat when they start or are cleansed.
8. Phase 3 at 3300%+ with Telos kept off the red beams: the first drain empties prayer and adrenaline.
9. Phase 4: the three golems at each font are one pure, one corrupt, one volcanic; phase 4 -> 5 has no platform-smash line.
10. Phase 5: golem sets in shuffled orders with "Kill the anima-golems near their respective font to charge it."; the bomb
    charge has no overhead line.
11. After the kill, teleport: refused in red and the Trove of Telos opens; Claim/Continue frees teleports.
12. Colourblind (the lobby roots' colourblind toggle): the buff bar shows Blue stream / Blue virus.
13. Soothsayer Sybil (once placed): Talk to / Reset enrage / Claim loot read as the transcript.
Gregorovic (`;;nxt boss gregorovic tp|status|kc|reset`, visuals `;;nxt boss gregorovicfx <role|list>`): he throws from up to
8 tiles for two autos, then walks in to 2; glaive danger tiles are the shadow + E/SE/S; spirit lines on absorption; "I'm
so lonely." while waiting in the lobby; "You have been poisoned!" (filterable) and the poison ends after 18 s.
TzTok-Jad (`;;nxt boss tztok-jad tp|status|kc|reset`): Mej-Jal's chathead at wave 1 and wave 63, and after leaving/dying/winning.
