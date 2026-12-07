# BOSSAUTH `elite` - report (Temple of Aminishi, Dragonkin Laboratory, The Shadow Reef)

Agent `elite`, 4 Oct 2026. Branch `b/elite` (base master cc911e5), worktree `temp/bossauth/wt/elite`.
Commits: a967e78 (Seiryu), 3969c02 (Black Stone Dragon, Verak, Astellarn), 0608735 (Ambassador, Taraket, Leviathan, reef
Seiryu), 1a25861 (Sanctum Guardian, Masuta, reactions, bars, entry prompts, auto maxima, JUnit), bacb40f (music), 391cbf7
(headbar preview command, boss tracks after defeat) - see `git log master..b/elite`.

## 1. Summary
- All nine bosses now speak their **transcript lines** (data: `bosses/<key>/lines.tsv`, every row cited with page + revid;
  helper `Native950BossEliteDungeonsLines`), in the transcripts' channel (overhead + chatbox, transcript colours); ten
  **invented** lines/messages were removed (list in 3.4).
- Final-boss mechanics fixed against the current wiki: Seiryu (breath safe strip, hands outliving the knock-down, climb
  damage landing in one tick, the black hand's shadow pool, Talk-to), Black Stone Dragon (20 s spiral, no 260k cap during a
  spiral, solo cycle, random anima bomb, hand-slam lines and orthogonal melee, three cache-proven sequences), Ambassador
  (random fragment quote, one final rotation in phase 2, monologues, death monologue).
- Other bosses: Verak Lith speed 6 and 4,000 autos, Astellarn pulsar head-count damage, Taraket 3,000 autos, Leviathan
  pools bind, Sanctum Guardian / Masuta lines, ability reactions; entry prompts in the elite-dungeon select-option format;
  a run whose Seiryu was freed is no longer resumed.
- **Music**: the Temple's four sections and every ED1-3 fight now play the tracks their music-track pages place there
  (Seiryu: The Shackled Serpent, Chaos of Corruption while knocked down, Seiryu's Deliverance after the first knock-down;
  black stone dragon: The Shackled Aberration, A Malice Unleashed once the hands are destroyed; ...); the Ambassador's death
  clears the playing track for his monologue while the other bosses' tracks play on after their defeat (data
  `bosses/<key>/music.tsv`, logic `Native950BossEliteDungeonsMusic`).
- The two INFERRED headbars can be previewed live inside a run: `;;nxt boss elitefx flames|hole`
  (`Native950BossEliteDungeonsPreview`).
- Tests: 3 new authenticity acceptances (49 scenarios, 133 checks) + 2 JUnit classes (11 tests); every changed behaviour
  fails on master (see 5).
- One shared-file insertion: a single marked line in `Native950Session` (the region-music source asks the elite-dungeon
  music first; section 7).

(Gate results: section 6.)

## 2. Evidence base
Wiki (fetched 4 Oct 2026 through the API, revids): Seiryu the Azure Serpent 37156458; Transcript:Seiryu the Azure Serpent
36577426; Temple of Aminishi/Strategies 37172844; Temple of Aminishi 37184804; The Sanctum Guardian 37158902 (+Transcript
36577415); Masuta the Ascended 37158901 (+Transcript 36577421); Black crystal 37143084; Shadow enigma 37144473; Black hand
37144683; Black stone dragon 37152310 (+Transcript 35271332); Dragonkin Laboratory/Strategies 37150811; Astellarn 37152305
(+Transcript 36581821); Verak Lith 37160711 (+Transcript 36581824); The Ambassador 37173523 (+Transcript 36177739); The Shadow
Reef/Strategies 37195067; Crassian Leviathan 37158903; Taraket the Necromancer 37160770 (+Transcript 36048699); Unstable black
hole 37143281; Crassian ritual keeper 37142184; Sinister fragment 37144466; Elite Dungeons 37184718; Story mode 37069238;
Transcript:The Zamorakian Undercity (entry-prompt format); Grouping System 37180297.
Music (track pages: unlock text, infobox `map` pin, cache `id`): Call to Seiryu 36628025, The Acolyte's Accord 37054648, The
Azure Caverns 37054649, Blackstone Shadows 37054650, The Sacred Steward 36628029, Masuta the Ascended (music track) 36678054,
The Shackled Serpent 36678066, Chaos of Corruption 37087208, Seiryu's Deliverance 37062827, Astral Conflict 36678027, Regal
Tremors 36678060, The Shackled Aberration 36678065, A Malice Unleashed 36802185, Beast of the Undercurrents 36678030,
Hydrothanatic 36740013, Blackstone Summons 36678037; List of boss music 36998475; Jingles 37184331; ED2 section tracks
Blackstone Scales 36678035, The Fire Burns 36628041, Kerapac's Curse 36994776, Latent Menace 36678048, Mantle Depths
36678053; ED3 pelagic tracks Epipelagic 37054653, Mesopelagic 37054655, Bathypelagic 37054651, Dracopelagic 36628061,
Abyssopelagic 37054652, Hadopelagic 37054654; Dragonkin Laboratory 37184890; The Shadow Reef 37184722.

Cache (950 build 2721): Beasts structs 40570-40572 / 40945-40947 / 4555-4557; Beasts attack guides (param 4832 name, 4835
sequence) 25715..28886 (full list in `status/elite-audit.md`); render compatibility via BossIdFacts; headbar configs 2/72
decoded (opcode 7 = fill sprite, 8 = background), sprites rendered; collision map of the Seiryu platform (FloorMapProbe);
music: every track name resolves through the cache's music enum 1345 to its track id and through the music rows
(Native950MusicUi) to its index-40 archive (Call to Seiryu 1442/36074, The Acolyte's Accord 1441/36468, The Azure Caverns
1446/36530, Blackstone Shadows 1445/35997, The Sacred Steward 1444/36657, Masuta the Ascended 1443/36177, The Shackled
Serpent 1447/36712, Chaos of Corruption 1449/36099, Seiryu's Deliverance 1450/36362, Astral Conflict 1452/36887, Regal
Tremors 1456/37160, The Shackled Aberration 1459/37431, A Malice Unleashed 1458/36806, Beast of the Undercurrents
1477/39006, Hydrothanatic 1476/39263, Blackstone Summons 1482/39060; the track ids equal each page's infobox `id`). The
instances' source regions resolve no regional track (probe), so without this pass the elite dungeons were silent.

Channel rule for lines (3.1): `{{RSChat}}` = overhead; `{{RSFont|Name: text|colour=...}}` = chatbox. ED2 transcripts state
the lines appear "both as overhead chat messages as well as entries in the chat box"; the Ambassador's patch notes (8 Apr
2019: "taunt messages will no longer override his chat") show his lines are overhead too. ED1/ED3 named lines are therefore
sent overhead + chatbox (the chatbox half is the transcript itself; the overhead half is INFERRED from the ED2 statement and
the 2019 patch note). Masuta's `{{RSChat}}` lines (Pulverise, ability reactions) stay overhead only.

## 3. Per boss: item -> before -> after -> evidence -> test
Test names: T = Native950BTempleOfAminishiAuthenticityAcceptance, L = Native950BDragonkinLaboratoryAuthenticityAcceptance,
R = Native950BTheShadowReefAuthenticityAcceptance, J = Native950BossEliteDungeonsLinesTest (JUnit).

### 3.1 Seiryu the Azure Serpent (final boss, ED1)
| item | before | after | evidence | test |
|---|---|---|---|---|
| First-encounter lines | overhead "YOU ARRIVE EXACTLY AS FORSEEN." only | one of the two 4-line sets, overhead + chatbox (#33CCFF name, #99FF99 text), 10 ticks apart (APPROX spacing) | Transcript:Seiryu 36577426 "First encounter" | T seiryu.first-encounter |
| Losing control (knock-down) | "Is...this...Aminishi?" only | one of the three pairs | Transcript "Losing control"; Strategies: phase signified by "Is...this...Aminishi?, Who are...you? or What is...this?" | T seiryu.knock-down |
| Regaining control (wake) | "THE BLACK CRYSTALS GIVE ME A REASON TO BE!" only | one of the four sets | Transcript "Regaining control" | T seiryu.regaining-control |
| Freeing | invented "You...freed me. Be wary. Do not wander to your death." | the 12-line monologue (unknown-condition branch chosen at random, APPROX) | Transcript "Freeing Seiryu" | T seiryu.freeing |
| Talk-to freed Seiryu | not handled | "Seiryu is already communicating telepathically..." while speaking, then "Seiryu acknowledges you gratefully as he slowly recovers." | Transcript "Speaking to Seiryu after freeing him" | T seiryu.freeing |
| Feather | overhead ACHOOOO! | overhead + chatbox | Transcript | T seiryu.freeing, Native950AchievementSeiryuAcceptance |
| Deep breath safe strip | source rows <= 9002 safe (7 rows) | rows <= 8998 safe: edge row 8995 + 3 (attacks.tsv breathSafeRows) | Strategies "No damage is incurred from this attack if the player stands a maximum of 3 spaces north from the southern edge of the platform"; edge row 8995 from the cache collision map | T seiryu.deep breath |
| Shadow hands at the knock-down | erased | keep moving until they dissipate | Strategies "Do not attempt to jump onto Seiryu's shackles until all shadow hands dissipate" | T seiryu.knock-down |
| Damage while climbing | landed during the climb | held and applied on the landing tick (also when the wake interrupts the climb) | Strategies "players can take damage while jumping and any damage taken will be incurred in one tick" | T seiryu.damage taken while climbing |
| Black hand + shadow pool at ~30 s | absent | at each enigma wave (50 / 126 ticks after the knock-down) a shadow pool round the portal (4743,9014) damages players within 1 tile for 8 ticks, 1,800 hard typeless/tick (APX-temple-of-aminishi-1..3); pool spot 6977 (CACHE-PROVEN Seiryu pool spot) | Strategies "Roughly 30 seconds after being knocked out, a black hand will appear from the platform, generating a shadow pool around it which deals damage to anyone standing nearby" | T seiryu.black hand portal pool |
| Black crystals drop nothing | (already none) | verified | Black crystal UH 6 Jul 2026 | T seiryu.destroyed black crystals |
| Freed-Seiryu run on re-entry | resumed | "Continue my run." refuses it ("You have no Aminishi run to resume."); Normal/Story start fresh | Temple of Aminishi Trivia: "the old run is immediately discarded" | T entry |
| Kept (verified AUTHENTIC) | LP 7.5M/3.75M, 300k/150k knock-down, crystals 100k+50k/player, Gaze 3,000, breath 8,000 + red message, Grasping Hands after the first breath + red message, 140-tick wake, 6 s stun+bind, 4-5 s climb, enigma waves/heal, HUD struct 40396, loot (scales, pet 1/300-1/1500 thresholds 60/200/300 rolled first, horns 1/50) | | Seiryu page 37156458 | existing acceptances |

### 3.2 Black Stone Dragon (final boss, ED2)
| item | before | after | evidence | test |
|---|---|---|---|---|
| Lines | "GET. OUT. OF. ME."/"The shadow overwhelms!" + "SHOW ME THE LIGHT!" overhead; invented "The shadows converge!" | initiation (5, second line = the first target's name), hands (4), each hand destroyed (1 of 4), all hands (3), anima bomb (1 of 2), 6 rampage lines one per landing, "SHOW ME THE LIGHT!", death "Thank...you."; overhead + chatbox | Transcript:Black stone dragon 35271332; Strategies "After the sixth phrase ... I could be FREE of it myself!, the dragon will fly around two more times without any dialogue" | L bsd.opening, bsd.black hands, bsd.outrage, bsd.shadow anima bomb |
| Ability reactions | none | Corruption Shot/Blast, Smoke Tendrils, Rapid Fire, Fury/Mutated Fury, Sever (once per use, APX cooldown) | Transcript "Using ..." sections | L bsd.ability reaction |
| Animations | Outrage 32171 only | Dragonbreath 32100, Gemstone Shards 32161, Shadowfire Spiral 32161 - CACHE-PROVEN (guides 28046/28047/28105 param 4835; render 4274 compatible; Native950EliteBossVisuals re-verifies guide, skeleton and embedded sounds at runtime) | cache | L bsd.dragonbreath..., bsd.shadowfire spiral; Native950EliteBossVisualsAcceptance (wire) |
| Invented messages | "Black dragonfire gathers around your position.", "Gemstone shards are aimed at your position!" | removed (not on any wiki page) | Strategies / transcript silent | L bsd.dragonbreath... |
| Shadowfire Spiral length | 20 ticks (12 s) | 33 ticks = 20 s (attacks.tsv spiralTicks) | Strategies (solo) "The boss will then be locked in place for 20 seconds while the Shadowfire Spiral mechanic is going on." | L bsd.shadowfire spiral |
| 260k cap during a spiral | capped | damage below 260k counts while the spiral runs; outrage waits for the spiral's end | Strategies "she won't phase until the attack is over should she fall below 260,000 health, making it a perfect opportunity to deal additional damage well beyond the health cap" | L bsd.damage passes the 260k cap |
| Phase-3 cycle | 13 steps for everyone | group 13 (3A Spiral 3A Bomb 3A Breath Shards); solo 17 (+ 3A Bomb) | Strategies group vs solo sections | L bsd.solo phase-3 cycle |
| Shadow Anima Bomb target | the target's tile | a random part of the room (second explosion 6 tiles away, APPROX) | "targeting a random section of the room"; solo "the location is fairly random" | L bsd.shadow anima bomb (2 players) |
| Black hands: small-hand lines | from every hand every 12 ticks | one line from the slamming hand with each slam, pathing past the player | "These attacks are always accompanied by the dragon shaking and sending shadow energy to nearby hands, which emits a line of smaller shadow hands" | L bsd.black hands |
| Black hands: melee | absent | orthogonal neighbours are meleed at speed 4 for the infobox max_melee 0 ("negligible") | "attack with melee against anyone standing next to them, but not diagonally"; Black hand infobox | L bsd.black hands |
| Auto-attack maxima | 1,368 (cache placeholder) | melee 4,000, ranged/magic 3,000 (APX-dragonkin-laboratory-4/5) | "can hit over 4,000 damage, while her magic and ranged hit around 3,000" | L bsd.auto-attacks |
| Kept (verified) | LP 650k, phase-1 rotation, 520k hands (80,000, not scaled), shards 5,000 + heal + adrenaline 0 + 15 s debuff, outrage 4,500 lines, HUD 40152, loot (bones, codex 1/83-1/166-1/250, energy weights, pet, secondary table, head 1/50) | | BSD page 37152310 | existing acceptances |

### 3.3 The Ambassador (final boss, ED3)
| item | before | after | evidence | test |
|---|---|---|---|---|
| Opening monologue | none | the 6 "Phase 1" lines at the fight start | Transcript:The Ambassador 36177739 | R ambassador.opening |
| Fragment quote | always "BEHOLD HIS GLORY!" | one of the four quotes | Strategies "One of the following quotes is said"; Transcript "One is spoken randomly" | R ambassador.fragment quote |
| Phase 2 | no line; flames/holes repeated forever | "You should surrender...now." at 550k; one final phase-1 rotation (barring the fragments), then no further phase-1 mechanics | Transcript; solo Strategies "The Ambassador will use one final attack rotation from phase 1 during this phase (barring the fragments)" | R ambassador.phase 2 (2 scenarios) |
| Phase 3 | invented "Fall now and be forgotten!" | the four phase-3 lines | Transcript "Phase 3" | R ambassador.phase 3 |
| Onslaught line | "[name]. Fall now and be forgotten." overhead | "[name]. Fall now, and be forgotten." overhead + chatbox | Transcript "Black energy barrage" | R ambassador.onslaught |
| Death monologue | none | one of the two 4-line sets | Transcript "Death" | R ambassador.death |
| Ability reactions | none | Greater Flurry/Fury/Barge, Dragon Breath, Blood/Shadow Tendrils, Rapid Fire | Transcript | R ambassador.ability reaction |
| Black Stone Flames telegraph | invented "A shadow flame is gathering beneath you!" | a filling headbar (type 6, INFERRED blue bar) over the target for the 6-tick telegraph | "causing a blue bar to appear over the selected player. When filled, a 5x5 patch of shadow flame will appear" | R ambassador.black stone flames |
| Unstable black hole | no bar | a filling headbar (type 5, INFERRED) over each hole | Unstable black hole "spawn with an adrenaline bar appear above them, which fills up within a few seconds" | R ambassador.unstable black holes |
| Kept (verified) | 1M LP, autos (6th magic/melee, line melee after 2 ticks), mechanic order, beam 80 ticks/6,500, fragments 10k*(players+1), pulses 9,000 ~13 ticks, holes 500k + stun, keepers 2/3/4 at 1 LP, Seiryu heal + 12 hands 30,000 + 2,500/orb + black orbs 200-300, onslaught every 10 autos, HUD 4413, loot (ECB 1/55-1/111-1/166 with piece order, urn thresholds, elite chest 14/15 + ultra 1/15) | | Ambassador page 37173523 | existing acceptances |

### 3.4 Other bosses and the run
| boss | item | before | after | evidence | test |
|---|---|---|---|---|---|
| Sanctum Guardian | lines | "Reeeek! Outsiders!" overhead; invented "Burn! Burn!" | start (5), below 75% (5), below 25% (2), overhead + chatbox (#FF3300) | Transcript:The Sanctum Guardian 36577415 | T guardian.transcript lines |
| Sanctum Guardian | flames telegraph | invented "Black stone flames are gathering beneath you!" | headbar 6 (INFERRED) emptying over the 10-tick telegraph | "causing a bar to appear over them. When the bar empties, shadow flames appear" | T guardian.black stone flames |
| Masuta | lines | invented "The waves shall crash upon you!", "You cannot stop the tide!" | phase 1 (5), phase 2 (6), "These waters will choke you where you stand!", death; Asphyxiate/Snipe/Hurricane reactions overhead | Transcript:Masuta the Ascended 36577421 | T masuta.transcript lines |
| Astellarn | lines | "The cosmic pathways open to me." overhead | initiation (6), phase shift (2), 180,000 (6), 50,000 (6), death, unsynced taunts (1 of 2), Dragon Breath reaction | Transcript:Astellarn 36581821; Strategies (200,000 line) | L astellarn.transcript lines, bsd.ability reaction |
| Astellarn | pulsar damage | 900 x players in the arena (trio 2,700) | by the dungeon's head count (incl. players outside the fight): solo 900, trio 2,200, duo 1,550 (APX-dragonkin-laboratory-1) | "scaled with the number of people in the dungeon (including players outside of the fight). In trio encounters it will deal up to 2200"; solo "around 900" | L astellarn.pulsar |
| Verak Lith | attack speed | 4 | 6 (profile) | infobox speed = 6 | L verak.attack speed |
| Verak Lith | autos | 1,368 | 4,000 | "Both attacks can deal up to 4,000 damage." | L verak.auto-attacks |
| Verak Lith | lines | "...flesh from your bones." overhead | initiation (4), vortex "Let the flames melt the flesh from your bone.", death | Transcript:Verak Lith 36581824 | L verak.attack speed |
| Crassian Leviathan | Ambassador's monologue | none | one of four monologues (chatbox) when the fight starts | Transcript:The Ambassador "Summoning the Crassian Leviathan" | R leviathan.monologue |
| Crassian Leviathan | poison pools | stun 11 ticks | stun + bind 11 ticks | "They will also stun and bind the player for 6.6 seconds." | R leviathan.poison pools |
| Taraket | lines | three lines overhead | start (1 of 2 pairs), rift (1 of 3), swiftness (1 of 2), absorb, crystal (1 of 3), third 200k, wall (1 of 2), defeat (1 of 2); Bladed Dive/Barge, Needle Strike, Tsunami reactions | Transcript:Taraket 36048699 | R taraket.transcript lines, taraket.ability reaction |
| Taraket | standard attacks | 1,368 | 3,000 | "dealing up to 3,000 damage" | R taraket.standard attacks |
| Seiryu (Reef) | Talk-to after the Ambassador | invented "Seiryu senses that the black crystals have fallen silent." / "Seiryu awakens the power within your black stone crystal." | "Seiryu nods at you graciously and with great relief." + one of 8 variants; with the inert crystal "Seiryu activates your inert black stone crystal!" + 2 lines | Transcript:Seiryu "Speaking to Seiryu after defeating the Ambassador" | R seiryu.after the Ambassador |
| Run | entry prompt | title "Temple of Aminishi", options "Start a new normal run." ... "Stay outside." | "WOULD YOU LIKE TO ENTER THE TEMPLE OF AMINISHI?" (likewise THE DRAGONKIN LABORATORY / THE SHADOW REEF), "Normal mode", "Story mode", "Not now" (option positions unchanged) | INFERRED: Transcript:The Zamorakian Undercity gives the elite-dungeon entry prompt ("WOULD YOU LIKE TO ENTER THE ZAMORAKIAN UNDERCITY?" Normal mode / Story mode / Enrage mode / Not now); cache display names "The Temple of Aminishi" etc. (CS2 3869); no dedicated entry interface exists in the cache (interface-text and CS2 string scans) | T entry |

Invented text removed (10): Seiryu "You...freed me. Be wary. Do not wander to your death.", BSD "The shadows converge!",
"Black dragonfire gathers around your position.", "Gemstone shards are aimed at your position!", Ambassador "Fall now and
be forgotten!" (phase 3), "A shadow flame is gathering beneath you!", Sanctum Guardian "Burn! Burn!", "Black stone flames
are gathering beneath you!", Masuta "The waves shall crash upon you!", "You cannot stop the tide!" (+ the two reef-Seiryu
talk messages).

### 3.5 Music (all three dungeons)
The session's region-music source is re-evaluated every tick; for a member of an elite-dungeon run it now returns the track
of the boss room they stand in while its fight runs or after the boss's defeat (only the Ambassador's death clears the
track), else of the Temple section they stand in, else the regional fallback (none in these instances). Tracks unlock in the music player as they play (existing
`Native950MusicPlayer.unlock`), matching the pages' "unlocked during the fight with ...".

| area | before | after (track, archive) | evidence (page: text / map pin) | test |
|---|---|---|---|---|
| Temple section I (plane 0, room 1) | silence | Call to Seiryu (36074) | "unlocked in the first room in the Temple of Aminishi" | T music.temple sections |
| Temple section II (room 2) | silence | The Acolyte's Accord (36468) | "unlocked on the second section"; pin 4744,9198,1 | T music.temple sections |
| Temple section III (room 3) | silence | The Azure Caverns (36530) | "unlocked on the third section"; pin 4577,9095,1 | T music.temple sections |
| Temple section IV (room 4) | silence | Blackstone Shadows (35997) | "unlocked on the fourth section"; pin 4642,9213,1 | T music.temple sections |
| Sanctum Guardian fight | silence | The Sacred Steward (36657) | "during the fight with The Sanctum Guardian"; pin 4743,9140 | T music.boss tracks |
| Masuta fight | silence | Masuta the Ascended (36177) | "during the boss fight with Masuta the Ascended" | T music.boss tracks |
| Seiryu fight, until the first knock-down | silence | The Shackled Serpent (36712) | "during the boss fight with Seiryu"; List of boss music | T music.Seiryu fight |
| Seiryu knocked down | silence | Chaos of Corruption (36099), APX-temple-of-aminishi-5 | its page places it in the Seiryu fight (UH 6 Jul 2026 "now correctly unlocks while fighting Seiryu"); the moment is the one fight state no other track names | T music.Seiryu fight |
| Seiryu after the first knock-down | silence | Seiryu's Deliverance (36362) | "will unlock in the second phase of the fight after being knocked down from Seiryu's manacles for the first time" | T music.Seiryu fight |
| Astellarn fight | silence | Astral Conflict (36887) | "during the fight against Astellarn" | L music.boss tracks |
| Verak Lith fight | silence | Regal Tremors (37160) | "during the fight against Verak Lith" | L music.boss tracks |
| Black stone dragon, phases 1-2 (hands included) | silence | The Shackled Aberration (37431) | "during the first phase of the fight" | L music.boss tracks |
| Black stone dragon after all hands | silence | A Malice Unleashed (36806) | "after destroying all the black hands" | L music.boss tracks |
| Crassian Leviathan fight | silence | Beast of the Undercurrents (39006) | "during the fight with The Crassian Leviathan"; pin 5474,9106,2 | R music.boss tracks |
| Taraket fight | silence | Hydrothanatic (39263) | "during the Taraket the Necromancer boss fight"; pin 5285,9124,1 | R music.boss tracks |
| Ambassador fight | silence | Blackstone Summons (39060) | "during the fight with The Ambassador"; pin 5414,9190,1 | R music.boss tracks |
| Defeat of the other eight bosses | n/a | the boss's track keeps playing while the player stays in its room (Seiryu freed: Seiryu's Deliverance; the dragon: A Malice Unleashed) | the Ambassador's trivia singles him out as the boss whose defeat clears the track; their defeat jingle is unnamed (LIMIT 4.2) | T/L/R music.boss tracks (Guardian, dragon, Taraket kills) |
| Ambassador's death | n/a | the playing track is cleared (MUSIC -1), no jingle | The Ambassador trivia: "the only boss from the first three elite dungeons to not play a jingle upon defeat. Instead, the current track that is playing is cleared in order for him to deliver his dying monologue." | R music.boss tracks |

## 4. APPROXIMATED and LIMIT rows
### 4.1 APPROXIMATED (new in this pass; data rows carry the approval ids)
| id | value | why |
|---|---|---|
| APX-temple-of-aminishi-1 | portal pool lasts 8 ticks | wiki gives the pool, not its duration |
| APX-temple-of-aminishi-2 | portal pool radius 1 (3x3) | "deals damage to anyone standing nearby" |
| APX-temple-of-aminishi-3 | 1,800 hard typeless per tick | the Black Stone Tendrils pool's published starting damage |
| APX-temple-of-aminishi-4 / -dragonkin-laboratory-3 / -the-shadow-reef-1 | ability reaction at most once per 10 ticks per ability | transcripts give the reactions, not how often |
| APX-dragonkin-laboratory-1 | duo pulsar 1,550 | solo 900 and trio 2,200 published; duo interpolated |
| APX-dragonkin-laboratory-2 | Astellarn unsynced taunt at most once per 10 ticks | frequency unpublished |
| APX-dragonkin-laboratory-4/5 | BSD melee 4,000, ranged/magic 3,000 | "over 4,000" / "around 3,000" |
| lines.tsv delays | 5 ticks between lines (Seiryu 10 = the legacy 6 s; reef Seiryu talk 4) | spacing unpublished |
| Seiryu freeing monologue | condition #1 / #2 chosen at random | the transcript marks the condition "Unknown" |
| Taraket chat name colour | #4286F4 (the Ambassador's) | not given |
| Entry prompt wording | ED4 format, "Continue my run." / "Join another player's run." kept | trilogy prompt undocumented |
| APX-temple-of-aminishi-5 | Seiryu music split: The Shackled Serpent until the first knock-down, Chaos of Corruption while he is down | the Shackled Serpent / Chaos pages say only "during the boss fight"; Seiryu's Deliverance's page fixes the second phase |

Pre-existing approximations kept (unchanged, see the audit): Seiryu rotation order, tendril ramp/cap, hand minimum 2,500,
enigma scaling with platform players, BSD 520k "greatly reduced" as a cap, 8 outrage landings (group text; the solo text
says 7), spiral heal cadence, Ambassador melee range (melee distance; the solo text says "within two tiles"), keeper wave
interval, Ambassador flame ramp, hole timer/radius, absorb message wording, pulse 9,000 fixed, Leviathan breath 6,000
(infobox max_spec; the strategy says "6,000-7,000"), Masuta levitation x0.1, Pulverise 4,000, room-mob rotations.

### 4.2 LIMIT
| item | why |
|---|---|
| Voice-over (the Ambassador, Taraket) | the cache's speech archives are unnamed: no evidence maps a line to a VORBIS_SPEECH id |
| BSD skybox darkening, screen shake on shards/hand slams | presentation refuses SCENE and CAM (no protocol evidence) |
| Shadow Anima Bomb "shows as magic damage" | the framework refuses a magic look on a TYPELESS hit (`Native950BossAttack.looksAgree`) - framework decision |
| ED1 black hand model | the ED1 hand has no id (wiki NPC infobox id empty); candidate 26069 belongs to the ED3 block |
| Black hand slam / projectile visuals (BSD) | no proven sequence/projectile ids |
| Masuta ground animations | the Beasts guide sequences fit only the levitating render 2987, not ground render 3966 |
| ED2 section music (Blackstone Scales, The Fire Burns, Kerapac's Curse, Latent Menace, Mantle Depths) | the pages say only "unlocked at the Dragonkin Laboratory" (The Fire Burns: "only ... by entering the dungeon solo"); their map pins are the dungeon overview (map 10001 at 160,160) or lie outside the dungeon (3368,3890 entrance; 4155,4395 Kerapac's quest fight): no area to place them in |
| ED3 pelagic section music (Epipelagic, Mesopelagic, Bathypelagic, Dracopelagic, Abyssopelagic, Hadopelagic) | placed only per section, two tracks each: section I (Epi + Meso share one pin, 5490,9050,3), section II (Bathypelagic; Dracopelagic "just before the area with Taraket"), section III (Abyssopelagic "just before the area containing The Ambassador", pin 5500,9220; Hadopelagic pin 5470,9228 - the pins put Hadopelagic nearer the Ambassador than the text allows). The engine plays one regional track per area and no page gives the split: not placed (a live recording would settle it) |
| Chaos of Corruption for the black stone dragon and the Ambassador | only List of boss music names it for them; the dragon's own page lists two tracks covering every phase (shackled until the hands fall, unleashed after) and nothing says when the Ambassador would play it |
| Defeat jingle of the other ED1-3 bosses | the Ambassador's trivia implies they play one, but no page (incl. Jingles 37184331) names it: none is played |
| Grouping System | "Join another player's run." remains the stand-in |
| Taraket's Greater Dazing Shot reaction | needs the target's Puncture stack count |
| Defensive-ability counterplay (Freedom vs stun/bind, Resonance etc.) | framework-wide LIMIT (defensives not native) |
| INFERRED headbars 6 (flames) and 5 (black holes) | chosen by sprite colour (headbar 6 = blue fill sprite 12239 on 12238, the wiki's "blue bar"; headbar 5 = amber 11515 on 11514 for the hole's "adrenaline bar"); no cache param ties a bar to these NPCs: verify live with `;;nxt boss elitefx flames|hole` |

## 5. Tests
New: T = Native950BTempleOfAminishiAuthenticityAcceptance (16 scenarios, 49 checks), L =
Native950BDragonkinLaboratoryAuthenticityAcceptance (15, 44), R = Native950BTheShadowReefAuthenticityAcceptance (18, 40),
J = Native950BossEliteDungeonsLinesTest (6 JUnit) + Native950BossEliteDungeonsMusicTest (5 JUnit). Changed existing tests:
none. The acceptances drive real encrypted sessions and real runs (entrance door, mode reply, Attack clicks) and read the
client's frames (NPC_INFO overhead text, chat, headbars, MUSIC archives).

Negative control (`temp/bossauth/out/elite-neg.sh <Class>`: the acceptance compiled against master's out/base and run with
master's resources - no branch class, no branch data):

| acceptance | branch | master |
|---|---|---|
| T | 16/16 PASS | 15 FAIL, 1 PASS ("destroyed black crystals drop nothing" - verifies already-correct behaviour) |
| L | 15/15 PASS | 15/15 FAIL |
| R | 18/18 PASS | 18/18 FAIL |
| J (both classes) | 11/11 PASS | do not compile on master (the tables and helpers are new) |

Music on master: "got none" for every ED1/ED2 fight and section, "got -1" (silence) for the reef fights; the preview
command answers "No registered boss module matches "elitefx"".
Logs: `temp/bossauth/out/elite-logs/*.after.log` (branch, final sources), `*.neg4.log` (master, final sources).

## 6. Gates
All on the final commit 391cbf7 unless stated.
- `q_compile_full elite`: OK (the final build went to `out/elite-final-full` with `Q_OUT=elite-final`; the bacb40f build
  `out/elite-full` also compiled OK). Both gates below ran on `out/elite-final-full`.
- Acceptance gate (`gate.sh accept --parallel 4 --tree wt/elite --classes out/elite-final-full --label elite-final`, logs
  `temp/bossauth/out/gate-elite-final/`): 31 programs, **29 PASS, 2 FAIL - both known master failures with the identical
  first error** (`known-failing-acceptances.txt`): Native950BossSeamAcceptance ("boss Thrower#test:boss-thrower.standing
  failed and was isolated" - the expected first error) and Native950LevelUpAcceptance ("A level-less grant printed ...").
  PASS: the three authenticity acceptances, Native950BossAminishi / Laboratory / ShadowReef / ShadowReefLoot /
  EliteBossVisuals, Native950Achievement{Seiryu, AminishiMastery, AminishiSpeed, Trilogy, Laboratory, LaboratoryMastery,
  LaboratoryMinis, EliteSpeed, EliteDungeonKills, KillCounters, EliteChecklists, ReefMastery, Leviathan}, Native950
  AchievementsAcceptance, framework Native950Boss{Data, Roster, Rewards, World, InstanceWindow}Acceptance, and the music
  regressions Native950MusicUiAcceptance / Native950PofAcceptance (the session's region-music path). The same 31 on the
  bacb40f build (`gate-elite`): identical result.
- The four acceptances that need an existing output directory as a second argument (REQUEST 3): Native950Achievement
  Ambassador (173 checks), ReefSpecials (311), Taraket (157), AminishiMinis (354): all PASS with a scratch directory, on the final build
  (and on master, per REQUEST 3).
- JUnit gate on the final build (`junit-gate.sh wt/elite out/elite-final-full elite-final-junit` - the coordinator's
  step-for-step `gate.sh junit` with a one-process class listing, because the shell listing loop stalled for over an hour
  under load; log `temp/bossauth/out/gate-elite-final-junit/junit.log`): 426 suites, **3,737 run, 6 failures** = the
  master baseline's 3,726 + my 11 new tests, and exactly the baseline's 6 failures (Native950CityPopulationsTest x2,
  Native950BindingsTest x4). No new failure.
- `q_check_eol elite`: 0 rewritten files; `git diff --ignore-cr-at-eol` shows no line-ending-only change anywhere on the
  branch (Native950Session keeps its mixed CRLF/LF lines).
- Everything is committed on `b/elite` (working tree clean); nothing merged, the live tree/server/gradle untouched.

## 7. Shared / framework insertions
One line, marked:
- `game/com/rs/game/player/client/Native950Session.java` line 159 (session constructor, the region-music source):
  `region -> Native950BossEliteDungeonsMusic.track(player, Native950Pof.seasonalMusic(player,musicCatalog.lookup(region))), // BOSSAUTH elite: ...`
  Outside an elite-dungeon run `track` returns its argument unchanged (JUnit `outsideARunTheRegionalTrackStays`; it never
  throws into the tick). The file's mixed line endings are preserved (the one line keeps its CRLF; no other line touched).

Files changed (all elite-dungeon family unless stated): `Native950BTempleOfAminishi`, `Native950AminishiSeiryu`,
`Native950AminishiGuardian`, `Native950AminishiMasuta`, `Native950SeiryuFeather`, `Native950BDragonkinLaboratory`,
`Native950LaboratoryDragon`, `Native950LaboratoryVerak`, `Native950LaboratoryAstellarn`, `Native950EliteBossVisuals`,
`Native950BTheShadowReef`, `Native950ShadowReefBoss`, `Native950ShadowReefAmbassador`, `Native950ShadowReefLeviathan`,
`Native950ShadowReefTaraket`, `Native950ShadowReefRun`; new `Native950BossEliteDungeonsLines`,
`Native950BossEliteDungeonsMusic`, `Native950BossEliteDungeonsPreview` (registered by a static line in the owned
`Native950BTempleOfAminishi`); data `bosses/{temple-of-aminishi,dragonkin-laboratory,the-shadow-reef}/` (new
`lines.tsv`, `attacks.tsv`, `music.tsv`; `presentation.tsv` BAR/SEQ rows); the new tests; shared: `Native950Session` (one
line, above). Ownership note: `Native950Laboratory*` and `Native950EliteBossVisuals` are not named in the brief's row but are
ED-only (no other owner).

## 8. Live-check list
Dev commands (local connection only): `;;nxt boss temple-of-aminishi tp|status|kc|reset`, `;;nxt boss dragonkin-laboratory
tp|status|kc|reset`, `;;nxt boss the-shadow-reef tp|status|kc|reset` (tp = the module's dev tile at the entrance; status =
live runs; kc = kill counts; reset = the player's saved rows of that key). Enter through the entrance and pick "Normal mode".
INFERRED-id previews (inside a run): `;;nxt boss elitefx flames` (headbar 6: Temple = the Sanctum Guardian's bar emptying
over 10 ticks, Reef = the Ambassador's filling over 6), `;;nxt boss elitefx hole` (Reef: headbar 5 filling over 15 ticks).

| # | where | do | expect |
|---|---|---|---|
| 1 | any ED entrance | click the entrance | "WOULD YOU LIKE TO ENTER THE TEMPLE OF AMINISHI?" (THE DRAGONKIN LABORATORY / THE SHADOW REEF): Continue my run. / Normal mode / Story mode / Join another player's run. / Not now; after freeing Seiryu, "Continue my run." answers "You have no Aminishi run to resume." |
| 2 | Temple sections | walk from the entrance room through sections II-IV | music Call to Seiryu -> The Acolyte's Accord -> The Azure Caverns -> Blackstone Shadows (each unlocks in the music player) |
| 3 | Sanctum Guardian | fight to 25% | 5 start lines, the 75% and 25% lines overhead + chatbox (name #FF3300); flames: a bar over the target that empties, then the 5x5 flames - **INFERRED headbar 6** (`;;nxt boss elitefx flames`): confirm it is the wiki's bar; no "Burn! Burn!"; music The Sacred Steward |
| 4 | Masuta | fight both phases; use Asphyxiate / Snipe / Hurricane | phase-1 and phase-2 lines, "These waters will choke you where you stand!", overhead reactions; music Masuta the Ascended |
| 5 | Seiryu | fight to the knock-down, climb, wake, free him | 4-line first set; Deep breath spares rows up to 3 north of the platform's south edge; knock-down pair + music Chaos of Corruption; ~30 s later a shadow pool round the portal hurts players beside it; hits taken while climbing land together on landing; wake lines + music Seiryu's Deliverance; freeing monologue, Talk-to replies, feather "ACHOOOO!" in the chatbox |
| 6 | Astellarn | fight solo, then as a trio | initiation lines, 200,000 / 180,000 / 50,000 lines, death line; pulsar ~900 solo, 2,200 trio (one member may stay outside); music Astral Conflict |
| 7 | Verak Lith | fight | auto every 6 ticks, up to ~4,000; "Let the flames melt the flesh from your bone."; music Regal Tremors |
| 8 | Black stone dragon | fight through hands, outrage and the end | second initiation line is your name; Dragonbreath 32100, Gemstone Shards 32161 and Shadowfire Spiral 32161 animations (CACHE-PROVEN) with their embedded sounds; spiral lasts 20 s and damage goes below 260k during it; anima bomb lands on a random part of the room; each hand slam sends one line of small hands; orthogonal neighbours of a hand are meleed; six rampage lines then "SHOW ME THE LIGHT!"; music The Shackled Aberration, then A Malice Unleashed once the four hands die; "Thank...you." |
| 9 | Crassian Leviathan | start the fight | one Ambassador monologue in the chatbox; poison pools stun and bind; music Beast of the Undercurrents |
| 10 | Taraket | fight | opening pair, rift / swiftness / absorb / crystal / wall / defeat lines, Tsunami reaction; standard hits up to ~3,000; music Hydrothanatic |
| 11 | The Ambassador | fight to the end | 6-line opening monologue; one of four fragment quotes; Black Stone Flames: a filling bar over the target - **INFERRED headbar 6** (`;;nxt boss elitefx flames`); unstable black holes carry a filling bar - **INFERRED headbar 5** (`;;nxt boss elitefx hole`); 550k line and one final phase-1 rotation; phase-3 lines; "[name]. Fall now, and be forgotten."; music Blackstone Summons; on death the music stops (no jingle) for the death monologue |
| 12 | reef Seiryu | Talk-to after the Ambassador, then with an inert black stone crystal | "Seiryu nods at you graciously and with great relief." + a variant; "Seiryu activates your inert black stone crystal!" + 2 lines |
| 13 | after kills | `;;nxt boss <key> kc`, `;;nxt boss <key> reset` | counts rise per kill; reset clears the saved rows |

## 9. Remaining differences (not as on the wiki, or not yet verified)
- **LIMIT** (4.2): voice-over lines, skybox/camera effects, the anima bomb's magic-looking typeless hitsplat (framework),
  the ED1 black hand model, BSD hand-slam/projectile visuals, Masuta's ground animations, the ED2/ED3 section music,
  Chaos of Corruption outside the Seiryu fight, the other bosses' defeat jingle, the Grouping System, Taraket's Greater
  Dazing Shot reaction, defensive-ability counterplay.
- **APPROXIMATED** (4.1 + the pre-existing list): durations, frequencies and damage the wiki does not publish.
- **INFERRED, to confirm live** (section 8): headbars 6 and 5; the overhead half of the ED1/ED3 named lines (the ED2
  transcripts say the lines appear both overhead and in the chatbox; the 2019 Ambassador patch note implies his are
  overhead); the entry-prompt wording (ED4 format); the Seiryu music split
  (APX-temple-of-aminishi-5); the boss track playing on in the room after a defeat (read from the Ambassador's trivia).
- **Not re-audited in this pass** (after the brief's priority order): the dungeons' room mobs and minibosses beyond the
  existing code; the non-final bosses' drop tables (the three final bosses' loot was verified, 3.1-3.3 "Kept" rows); Story
  mode beyond the existing halved LP/damage.
