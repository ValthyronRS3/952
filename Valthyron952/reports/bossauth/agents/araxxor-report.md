# araxxor - BOSSAUTH final report (4 Oct 2026)

Bosses: **Araxxor/Araxxi** (`araxxor`), **The Magister** (`the-magister`), **Corporeal Beast** (`corporeal-beast`).
Branch `b/araxxor` (worktree `temp/bossauth/wt/araxxor`), base master `cc911e5`, head `71e0a63` (13 commits, all with
EOL-preserving edits). Work list with every audited row: `status/araxxor-audit.md` (final verdict table at its end).

## Gates ("Done means")
| gate | result | log |
|---|---|---|
| `q_compile_full araxxor` | OK (out/araxxor-full) | - |
| JUnit (`junit-gate.sh`, as the coordinator asked) | 3,734 run, **6 failures = the baseline 6** (Native950CityPopulationsTest x2, Native950BindingsTest x4); 427 suites (+3 new, +8 tests) | `out/gate-araxxor-junit/junit.log` |
| My acceptances | Native950BAraxxorAuthenticityAcceptance 61, Native950BTheMagisterAuthenticityAcceptance 38, Native950BCorporealBeastAuthenticityAcceptance 43, Native950BAraxxorAcceptance 110, Native950BAraxxorVisualsAcceptance 76, Native950BossMagisterAcceptance 32, Native950BossCorpChaosAcceptance 28, Native950ClassicBossPresentationAcceptance 2026, Native950AchievementsAcceptance 28244, Native950BossApproachAcceptance (uses 8133) - **all PASS** | `out/gate-araxxor/` |
| Framework acceptances | Native950BossDataAcceptance, Native950BossRosterAcceptance, Native950BossRewardsAcceptance, Native950BossWorldAcceptance, Native950BossInstanceWindowAcceptance **PASS**; Native950BossSeamAcceptance keeps its known first error (`boss Thrower#test:boss-thrower.standing failed and was isolated`) | `out/gate-araxxor/` |
| Known-failing, touches Corp | Native950AchievementSoloEntryAcceptance keeps its known first error (`FAIL after 0`) | `out/gate-araxxor/` |
| Extra (shared music rows) | Native950MusicUiAcceptance PASS; Native950RegionMusicCatalogTest PASS (census updated, below) | `out/gate-araxxor-extra/` |
| `q_check_eol araxxor` | **0** rewritten files | - |
| Committed | everything; no test artefacts | `git -C wt/araxxor log cc911e5..HEAD` |

## Sources (current revisions, 4 Oct 2026)
Araxxor 37182351 · Araxxi 37195256 · Araxxi/Strategies 37145092 · Transcript:Araxxor 36269341 · Transcript:Araxxi 36238855 ·
Highly acidic spider 37145417 · Araxyte pet 36751016 · Araxyte pheromone 37118234 · Webbed entrance 37117604 · Webbed Feat
36627519 · Cocooned corpse 36408672 · Araxyte Hive 37124430 · Broken ramp 35700688 · The Magister 37156439 · The
Magister/Strategies 37171351 · Transcript:The Magister 36812471 · Soul drained 36253657 · Corrupted (status) 37149510 · The
Magister's Lesson 36628000 · Corporeal Beast 37153250 · Corporeal Beast/Strategies 37037765 · Dark energy core 37141198 · Gem
drop table 36827234 · Template:DropsLineEffigy 37167588 · Bucket `sound_id` (4 Oct) · 950 cache boss ability guide (Beasts
struct p4831 -> enum -> structs p4832 name / p4833 text / p4835-p4836 sequences / p4837 model): Araxxor 24975 -> enum 9786,
Corp 28645 -> enum 9791, Magister 37612 -> enum 12861.

Grades: **CP** = CACHE-PROVEN, **INF** = INFERRED, **APX** = APPROXIMATED (flagged in data), **LIMIT** = engine/client cannot.
Test column: `AA#n` Native950BAraxxorAuthenticityAcceptance check n, `MA#n` Native950BTheMagisterAuthenticityAcceptance, `CA#n`
Native950BCorporealBeastAuthenticityAcceptance (numbers as printed in the final gate logs).

---------------------------------------------------------------------------------------------------------------------

## A. Araxxor / Araxxi

| # | item | before (cc911e5) | after (b/araxxor) | evidence | test |
|---|---|---|---|---|---|
| A1 | cleave enrage | +5% on every cleave, +5%/minion | +5% +5%/minion **only when >=1 minion is cleaved**; minions reached within 4 squares of his body | Araxxi/Strategies 37145092 Enrage: "Letting Araxxor cleave his minions (5% rage plus 5% rage for each minion cleaved)"; Cleave: "The range of cleave is four squares against spider minions" | AA#12-#15 |
| A2 | egg bomb enrage | +1 + every target (incl. minions) on every bomb | +1% +1%/egg **only when eggs are destroyed** | Strategies: "1% rage plus 1% rage for each egg destroyed" | AA#17 |
| A3 | egg bomb targets | uncapped | at most 5 valid targets (attacks.tsv `eggBombTargets`) | Strategies Egg bomb: "The explosive can hit up to five targets around the player" | code + cited constant (no dedicated check) |
| A4 | where eggs land | around the target | three eggs within 1..3 squares of Araxxor (ring APX) | "Spiders drop three eggs on the ground near Araxxor" | AA#16 |
| A5 | darkness-path phase 2 | no specials at all | egg bombs from the ceiling (burn-spawn sequence 24085, CP guide enum 9786) | Strategies Darkness: "He also uses the egg bomb attack" | AA#21 |
| A6 | acidic spider speed | 1 or 4 tiles/tick | walk 1 or run 2, random | "it can move at walk or run speed, and the speed it has is random" | AA#51 |
| A7 | placed spiders move (**bug**) | battle-placed acidic / highly acidic spiders were never movable: no chase, a Lure did nothing | `enableNative950Movement()` on both | "Araxxor will spawn an acidic spider that will move towards you" | AA#52, AA#30-#31 |
| A8 | acidic spider fuse end | harmless | 32,000 hard typeless to a target within 1 square (range APX) | "once the bar has filled yellow the spider will detonate, dealing 32,000 hard typeless damage to the player if they are in range"; guide struct 30567 | AA#53-#54 |
| A9 | highly acidic absorption | absorbed when beside him | only when led **under** Araxxor | Strategies Highly acidic: "leading them under Araxxor" | AA#29, AA#31 |
| A10 | acid held at phase 3 | discarded | returns to the pool (more phase-3 spiders) | Highly acidic spider: "any leftover acid from the pool that was not drained onto the barrier will be sent into the respective amount of spiders" | Native950BAraxxorAcceptance (changed, below) |
| A11 | phase-3 minion cadence | 1 per 2 ticks (phase 2: 1 per tick) | phase 2 = phase 3, 1 per tick (interval APX) | Araxxor UH 1 Oct 2018: "will now spawn faster when on phase 2. This now works the same as it does whilst Araxxor is on phase 3" | AA#26 |
| A12 | noxious fumes | missing | after Araxxor moves on: hard typeless hits +250 each, start 5 ticks / every 2 ticks (APX), transcript line once, none after the jump | Strategies Phase 2 (Acid path): "The damage increases by 250 each time it hits you"; Transcript: "The acid in the area becomes noxious and you start to gag - move on quickly!" | AA#57, #58, #60 |
| A13 | Cowardice | missing | 10 ticks unable to attack -> the spiders above hit 100 LP and drain 10% run energy (numbers APX) | guide struct 33557: "If Araxxor cannot attack his target for too long, the spiders above will hurt them for him, draining their run energy." | AA#33 |
| A14 | Araxxi special priority | acid/minions forced, darkness only by chance, standard uniform | path specials first, acid > minions > darkness, never consecutive; cleave 2 : web 1 : cocoon 1 (APX) | Strategies "Araxxi's special attacks": path specials before the others; "Araxxi will most commonly use the cleave attack" | AA#39, AA#41 |
| A15 | Araxxi acid batch | uniform 25/50/75 | 1:2:1 (APX) | "Araxxi can absorb between 25 to 75 units of acid ... most commonly does so in batches of 50 units" | AA#40 |
| A16 | +20% enrage per kill | at Araxxi's death | on the first Search of her corpse | Strategies: "With each kill the enrage goes up by 20% (after Araxxi's corpse is looted)" | AA#45-#46 |
| A17 | Gavin pet condition | phase 3 only | lethal mirrorback reflection in phase 2 or 3 | Araxyte pet: "In either phase 2 or phase 3" | AA#55 |
| A18 | pet rate | 1000 - gain (Araxxi's acid enrage not counted) | 1000 - (enrage - start enrage), floor 500 | Araxyte pet: "For every 1% enrage that Araxxi gains, the denominator decreases by 1, to cap at a drop rate of 1/500" | Native950BAraxxorFormulasTest |
| A19 | reflection overflow (**bug**) | web-shield/mirrorback reflection could exceed 1,000,000 and throw (hook isolated - seen in the master negative control) | clamped to the attack range | engine invariant | AA#61 |
| A20 | texts | "putric", "can no longer heal", invented "You set the web alight." and "The hive's current open paths are ..."; no wall / bind / den / pheromone lines | "Araxxi unleashes a putrid acid wave!", "The spiders above run out of energy to heal Araxxor.", "Dodging the attack causes Araxxor to smash into the wall, damaging it considerably!", "Araxxor doesn't damage the wall after hitting you so much.", "You've been prevented from moving.", "You enter the den. Alone.", "Araxxor can smell the pheromone in your inventory..." | Transcript:Araxxor / Transcript:Araxxi; Araxyte pheromone | AA#9, #10, #19, #23, #24, #34, #35, #38, #42, #43 |
| A21 | Cocooned corpse Check | invented open-paths text | "If you were to guess, this looks like the victim number N to whatever lurks in the cave below." (deaths that UTC day, in memory) + the last words by rotation ("I died covered in acid and spiders." 1+2 / "I died in a dark acid pool." 2+3 / "I died in the dark, covered in spiders." 1+3) | Cocooned corpse 36408672; Araxyte Hive 37124430: "tells players how many have died against Araxxor that day" | AA#4-#6 |
| A22 | Ironman | not enforced | public encounter refused (text APX: "Ironman accounts must enter a private encounter.") | Webbed entrance UH 12 Jul 2021 | AA#7 |
| A23 | music | silence (no catalogue rows for the hive) | Webbed Feat (track 1224, archive 5921) in regions 18017/18018/18273/18274 | Webbed Feat 36627519: "simply entering the lair suffices"; catalogue enums 1345/1351 (CP) | AA#2 |

Unchanged and re-verified AUTHENTIC: LP/levels/defence/armour/affinities, accuracy and auto max with enrage, duo start enrage,
cleave 4,000 typeless, cocoon, darkness steps/cap, charge outcomes, heal pool, Araxxi soft cap and 25k rules, adrenaline drain,
mirrorback/web shield, pulsing heal, ranged poison without the poisoned message (Strategies: "The You have been poisoned!
message does not appear"), boss bar 1181 + encounter interface 1515 (AV pass), drop tables. Full list: audit sections A1-A6.

## B. The Magister

| # | item | before | after | evidence | test |
|---|---|---|---|---|---|
| B1 | voice-over | none | the 10 lines play VORBIS_SPEECH 43234 (spawn), 43232/43231/43210 (phases), 43211, 43230, 43223, 43218, 43225, 43212 (voice.tsv) - **INF** | UH 18 Mar 2019 "Voice Over has been added"; Bucket `sound_id`: `File:The Magister - <line>.ogg` = id (all present in index 14, none is a frame sound of his sequences) | MA#7, #9, #10, #12, #14, #17, #22, #25, #28, #31 |
| B2 | Soul siphon sequence | 18394 (a player Asphyxiate) | 30915 **CP** | guide struct 40359 "Life drain" p4835 = 30915 (frame base 0 = his skeleton) | MA#18 |
| B3 | Shadow step effect | none | spot 6710 **CP** | guide struct 40356 p4836 = seq 30805, whose only spot is 6710 | MA#8 |
| B4 | siphon interrupt | melee thresholds only | + melee ultimates (Overpower, Massacre, Meteor strike, Pulverise ...) | guide struct 40359: "using a melee threshold or ultimate ability against him" | MA#19 |
| B5 | debuff bar | none | Soul drained (buff struct 23175) while drained; Corrupted (23174) with its number = corruption % (varbit 36217) **CP** | wiki Infobox Buff ids 23175 / 23174 = the 950 structs (param 2794 names identical); script 11077 case 23174 -> getvarbit 36217 | MA#11, MA#13 |
| B6 | music | silence (region 8811 had no track) | The Magister's Lesson (1396, archive 33658) | The Magister's Lesson 36628000: "unlocked during the boss fight with the Magister" | MA#5 |
| B7 | journals | missing | The Magister's Journals #1-#5, 1/10, in order (next not owned) | The Magister Drops (tertiary) | MA#35 |
| B8 | triskelion | missing | Crystal triskelion fragments 1-3, 1/2,000, in order | Drops: DropsLineTriskelion rarity 1/2000 | MA#36 |
| B9 | effigy | missing | Starved ancient effigy at the level-899 rate 1/223, lower per owned stage | Template:DropsLineEffigy 37167588: 1/floor(45000000/floor(level/2)^2), four owned 1/floor(floor(45000000*100/(100-(20*4)))/floor(level/2)^2), level cap 1000, none below 20 | MA#37, Native950BTheMagisterFormulasTest |

Re-verified AUTHENTIC: stats, phases, Unstable mixture, Restore me!, Siphon/Resonance, soul drain stacks/obelisk, corrupted
obelisk 600 + 4%, corruption caps, akhs, Shadow step stun/barge, Slayer/key/solo/grave rules, the ten forced-chat lines, boss
bar struct 1606, Power blast/Unstable mixture sequences, main/unique/charm/pet drops (audit B1-B6).

## C. Corporeal Beast

| # | item | before | after | evidence | test |
|---|---|---|---|---|---|
| C1 | melee animation | 10057 only | 10057 or 10058 (guide names 10058) **CP** | guide struct 30618 "Melee attack" p4835 = 10058 | CA#6 |
| C2 | magic animation | 10058 (a melee swing, wrong sound 33074) on high-damage / drain | 10410 on every magic attack **CP** | guide structs 30619/30620 p4835 = 10410 | CA#9-#10 |
| C3 | devour | silent heal | its own action: 10053 + spot 1737 **CP**, the familiar's LP heals him | guide struct 30621 "Devour": 10053 + effect seq 10054 / model 41118 (= spot 1737) | CA#13-#16 |
| C4 | sub-orbs | up to 5 (invalid tiles skipped) | exactly five, re-drawn until on free floor | Strategies 37037765: "it will shatter into five smaller orbs which rebound" | CA#20, CA#27 (master 3/0) |
| C5 | sub-orb landing | 1806 played on the Beast when a core spawned | 1806 on each sub-orb tile on landing (INF: 910 usage, model 41112) | legacy role; 950 definition pinned | CA#21-#22 |
| C6 | core chance | (players+1)/40 flat | (players+1)/40 x (1 + missing LP fraction) (shape APX) | Dark energy core 37141198: "dependent on how many players are in the room and how fast the Beast is losing health"; guide struct 30623: "As the Corporeal Beast's life points drop, there is a greater chance he will spawn a dark core" | CA#30-#31, Native950BCorporealBeastFormulasTest |
| C7 | sigils | 4 rows inside the main roll | independent 1/256 table, then one of four (1/1024 each) | Corporeal Beast Drops: "There is a 1/256 chance of hitting the sigil drop table ... 1/1024 for a specific sigil" | CA#39 |
| C8 | gem drop table | that 10/512 slot dropped nothing | the Gem drop table rolled 10 times | "There is a 10/512 chance of rolling the gem drop table, whereupon its contents are rolled 10 times." (Gem drop table 36827234) | CA#35 |
| C9 | charms | none | 13 charms, gold 238.524 / green 119.262 / crimson 238.525 / blue 381.638 per 1000 | Drops CharmDropTable quantity = 13 | CA#40 |
| C10 | effigy | none | level-785 rate 1/292 | DropsLineEffigy level=785 | CA#41 |

Own `drops.tsv` (corp-main 32 rows in 512ths, corp-sigils, corp-tertiary head 1/500, corp-gems) + `drops.properties` pins
(identical to the global pins) + `charms.properties`; the loot policy is set by the encounter (public and private battles).
Re-verified AUTHENTIC: stats, spear/hasta rule, 25% prayer block, high-damage 4,500, core damage/heal/poison, core after a
5,000 hit, one core at a time, Ashes from the core (C6.4 corrected), no stomp, Ironman private, boss bar 4914, kill timer,
music Bane of Summer, projectiles 1823/1824/1825/1828.

---------------------------------------------------------------------------------------------------------------------

## APPROXIMATED rows (all flagged in data)
| key | value | why |
|---|---|---|
| APX-araxxor-egg-ring (`eggDropRing` 3) | eggs within 3 squares of his body | "near Araxxor" |
| APX-araxxor-minion-interval (`minionSpawnInterval` 1) | 1 tick in phases 2 and 3 | patch says equal, no number |
| APX-araxxor-blast-range (`acidicSpiderBlastRadius` 1) | 1 square | "if they are in range" |
| APX-araxxor-fumes-delay / -interval (5 / 2 ticks) | fumes start / cadence | "shortly after", no timings (the +250 step is published) |
| APX-araxxor-cowardice (10 ticks, 100 LP, 10% run energy) | Cowardice | guide text has no numbers |
| APX-araxxor-araxxi-weights (2:1:1) | Araxxi standard specials | "most commonly" |
| APX-araxxor-acid-batches (1:2:1) | Araxxi acid batch | "most commonly ... 50" |
| text | "Ironman accounts must enter a private encounter."; "There is already a fight in progress." (pre-existing) | no transcript |
| corpse counter | deaths that UTC day, in memory | "that day"; reset rule unpublished |
| Magister "after reading" | journals: next one not yet owned (collection log counts) | no native book-read state |
| Magister effigy stages | n = owned stages 18778-18781 | the kit answers ownership per id |
| APX-corp-core / APX-corp-core-life | (players+1)/40 x (1 + missing LP) | inputs named, formula unpublished |
| APX-corp-orbs (spread 3) | rebound tiles within 3 | "rebound", no radius |
| pre-existing APX rows kept | APX-cleave-delay, -bomb-flight, -spider-fuse, -dark-cadence, -sludge-base; APX-magister-flight/-power/-shadow/-siphon/-akh-cache/-scheduler/-geometry; APX-corp-selection/-stat-drain | see LIMITATIONS.md |

## LIMIT rows
- Araxxor: camera sequences (charge, Araxxi takeover), player cocoon transmog, Araxxor hidden on the ceiling, charge force
  movement (all pending ledgers, unchanged from the AV pass); no cache effect ids for noxious fumes / Cowardice (nothing shown);
  reward interface for Araxxi's corpse is a chat menu (DECISIONS addendum 8); the corpse's pet-skin requirement lines
  (Araxyte Hive: "tells players who have obtained the Araxyte pet what achievements they need") are not implemented - no
  transcript gives the text; Venomblood vs the boss poison DoT; luck tiers.
- Magister: Soul drained's stack number - script 11077 case 23175 computes it from the client's Constitution base - current
  level, and the engine models the drain as a max-LP reduction (HPReduction), so the entry shows no number; the Unstable
  mixture countdown bar (native hitbar adapter admits only standard bars); Menaphos reputation (no native system).
- Corp: "Peek in" camera; clue scrolls and the Mimic token (no native hard/elite/master trails); the melee prayer drain of guide
  struct 30618 (no numbers, not added); wandering (frequency unknown).

## Shared / framework insertions (all marked `// BOSSAUTH araxxor:`)
1. `game/com/rs/game/Region.java` `getMusicNames`: `case 18017/18018/18273/18274 -> "Webbed Feat"`, `case 8811 -> "The Magister's
   Lesson"` (additive; no other region changes).
2. `tests/modern947/Native950RegionMusicCatalogTest.java` census: 315/307/241 -> **320/312/243** (the five new regions and two
   archives). **Merge note:** any other branch that adds region music rows must add its own delta to these three numbers.
No FRAMEWORK CHANGE: no `Native950Boss*`/combat/packet file was modified (both bug fixes are in my encounter).

## Tests added / changed
| test | kind | result | negative control (master cc911e5 classes + resources, `-Dbossauth.soft=true`) |
|---|---|---|---|
| Native950BAraxxorAuthenticityAcceptance (new) | acceptance, 61 checks | PASS | **32/61 fail** (`status/araxxor-neg-araxxor.log`) |
| Native950BTheMagisterAuthenticityAcceptance (new) | acceptance, 38 checks | PASS | **19/38 fail** (`status/araxxor-neg-magister.log`) |
| Native950BCorporealBeastAuthenticityAcceptance (new) | acceptance, 43 checks | PASS | **10/43 fail** (`status/araxxor-neg-corp.log`) |
| Native950BAraxxorFormulasTest / Native950BTheMagisterFormulasTest / Native950BCorporealBeastFormulasTest (new) | JUnit, 2 + 3 + 3 tests | PASS | helpers exist only on the branch (master formulas: `1000 - gain`, no effigy, flat core chance) |
| Native950BAraxxorAcceptance (changed) | its acid-path check pinned held acid being discarded at phase 3 (inauthentic, A10): now snapshots pool + held before the jump and adds `heldAtExit>0 && acidLeft == pool + held` | PASS 110 | - |
| Native950RegionMusicCatalogTest (changed) | census numbers, see above | PASS | - |
The master runs pass every check that does not depend on a change (setup, unchanged mechanics), so each failing check maps to
one change; the lists are in the logs.

## What still differs from the wiki, and why
Every APPROXIMATED and LIMIT row above. In short: unpublished numbers (fume/cowardice/minion timings, Araxxi weights, core
formula, rebound spread, Magister special damage/frequencies) are flagged estimates; the corpse's pet-requirement lines, the
vial countdown bar, Soul drained's number, cameras, transmogs, Menaphos reputation, clues/Mimic and the reward interface need
systems or evidence that do not exist natively.

## Live-check list (the user)
- Araxxor: `;;nxt boss araxxor tp` (then `status`, `kc`, `reset`). Entering the hive plays **Webbed Feat**. Check the Cocooned
  corpse: victim count + last words for today's paths. Public entry alone: "You enter the den. Alone."; with an Araxyte
  pheromone: the smell line; an Ironman is refused the public fight. Darkness path: egg bombs from the ceiling, wall lines after
  a wrong / missing dodge. Acid path: acidic spiders chase at walk/run speed and blast when the bar fills next to you; Lure a
  highly acidic spider under Araxxor; after the ramp degrades stay on it: noxious fumes 25/50/75... and the gag line once.
  Phase 3: stand out of reach ~6 s -> Cowardice hit + run energy drop; heal-pool line. Araxxi: stand under her landing ->
  "You've been prevented from moving."; at 25k the putrid acid line; `;;nxt boss araxxor status` shows +20% only after Search.
  Previews: `;;nxt boss araxxorfx list | <role> | seq 24085 | icons | bar acid`.
- The Magister: `;;nxt boss the-magister tp`, enter the First Gate (music **The Magister's Lesson**), use a Key to the Crossing on
  the obelisk. Hear every line voiced (spawn, phases, "Dodge this!", "Stand still!" when adjacent, "Restore me!", ...); Shadow
  step from range shows spot 6710; "Your sacrifice allows me to live!" plays 30915 - interrupt it with Overpower or Assault;
  debuff bar: Soul drained in phase 2, Corrupted with a number in phase 3 (INF voice ids: confirm the audio matches the text).
- Corporeal Beast: `;;nxt boss corporeal-beast tp`. Melee swings 10057/10058, every magic attack 10410; summon a beast of burden
  -> devour animation 10053 + spot 1737; step off the multi-hit orb's tile -> five sub-orbs, each splashing 1806 on its tile
  (INF placement); cores appear more often as he drops; drops: sigils on top of a main drop, ten gem-table rolls on an empty
  main slot, 13 charms.

## Commits
94d8b00 Araxxor/Araxxi mechanics + texts · d35b091 Magister voice/animations/drops, Corp animations/orbs/core/drops, music
rows · b7f1a33 movable spiders + Araxxor acceptance · 2e15664 soft mode + reflection clamp · 077170f Magister acceptance ·
9532813 Corp acceptance · e574455 formula helpers + JUnit · 5d6ce67 Magister debuff entries · ecd2aa9 music census ·
eb6f583 / 71e0a63 LIMITATIONS.
