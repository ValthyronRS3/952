# Mining - SKILLS15 report (agent "mining", 4-5 Oct 2026)

Branch `b/mining` in `temp/skills15/wt/mining` (base master 58a416f; 6 commits b80ab58..bb73cab, see `git log master..b/mining`).
Audit: `temp/skills15/status/mining-audit.md`. Evidence files: `temp/skills15/probes/mining/` (whole-map sweep scan1/scan2.tsv,
lfm-area.txt, facts1.txt, hitmarks.txt, pickaxe-seqs.txt, pins-new.txt, wiki GIF frames in img/, Bucket JSON clue_*.json and
deathspore.json). Wiki pages: shared cache `temp/skills15/wiki/` (fetched 4 Oct 2026).

## 1. What changed (item -> before -> after -> evidence -> test)

| item | before | after | evidence (wiki page / section / quote; cache ids + grade) | test |
|---|---|---|---|---|
| Critical swing presentation | chat line `<col=f2490c>Critical swing!` | hitmark 243 on the miner; chat line removed | Mining "Critical swing": "A popup occurs whenever a critical swing is hit"; Settings patch 21 Jan 2019 "turn off Mining hitsplats for Critical Swings and Rockertunities"; config 2/46 #243 text "Critical swing!" (PT/FR/DE 244-246) CACHE-PROVEN; wiki Critical_Swing.gif frames show it beside the miner | Skills15Acceptance "critical swing hitmark 243" (decoded type 243 from `Native950Hits` per viewer) |
| Rockertunity swing presentation | invented chat "Rockertunity! Your swing hits for N times the damage." | hitmark 239 "x%1 damage!" with the multiplier | config 2/46 #239 "x%1 damage!" CACHE-PROVEN; wiki "Rockertunity multiplier hitsplat.png" = "x6 damage!" | Skills15Acceptance "rockertunity ... hitmark 239" (type 239, value = multiplier) |
| Mining hitsplats toggle | n/a | Settings struct 4124 (varbit 27189, inverted) hides both | wiki Settings/Skills & XP/Mining "Mining hitsplats - Display the critical and multiplier hitsplats when mining"; game-settings-950.tsv row 12289 | Skills15Acceptance (setting off -> no 243) |
| Rockertunity highlight | chat line with a compass direction (invented) | owner-only spot 7164 (1x1) / 7165 (2x2) on the rock, re-sent every 2 ticks while it lasts | wiki File:Rockertunity.gif (dense pale-yellow particle cloud + glints); spot 7164 model 74210 -> emitter 3885 colour ffff99, 7165 -> emitter 3886; seq 32534. INFERRED (content match, not named) | Skills15Acceptance (MAP_ANIM 7164/7165 on the rock tile, re-sent) |
| Rockertunity "leaves the area" | never cleared | cleared beyond 16 squares / other plane | Mining "Rockertunities": "only disappear when the player starts mining that rock, leaves the area or starts mining a different type of rock" (16 = APPROX) | Skills15Acceptance (walk 25 squares away -> inactive) |
| Swing sparks | legacy-only `World.sendGraphics(7169/7168)` (never reached native players) | every native swing: 7168/7169 green at full stamina, 7166/7167 near-white at partial, none at empty | wiki Full_stamina.gif (green sparks), "1 - 99 percent stamina.gif" (white sparks); emitters 3888 (00cc33/00ff00) and 3887 (99ffff/ccffff); seq 32537 (300 ms). INFERRED. Admitted via 6 rows of zone-effects-950.tsv | Skills15Acceptance (MAP_ANIM 7168 first swing, 7166 next) |
| Prospect | "You examine the rock for ores...." + `lock(5)` + delayed one-line chat (pre-2011) | instant, no lock: "This is a Copper rock. Level requirement : 1, Hitpoints : 40, Hardness : 0, XP Multiplier : 66" | Prospecting: "prospecting was reintroduced, now displaying the level requirement, hitpoints, hardness, and XP multiplier"; File:Prospect tooltip.png (multiplier shown x100: runite 76) | Skills15Acceptance + JUnit prospectText; FourthPass/Sandstone assertions inverted (they pinned the pre-2019 lock) |
| Havensilver rock | not a rock row (placed in the 2721 map, unminable) | level 1, hp 40, hardness 0, x0.66 -> havensilver ore 60295; quest predicate "Hearts of Sanguine" (not native: open) | Havensilver rock infobox "|level = 1 |hardness = 0 |hp = 40 |multiplier = 0.66"; objects 136445-136447 placed at Highweald Ruins | Skills15Acceptance (XP = damage x 0.66 x 0.4 exactly, ore) + JUnit |
| Meteorite | not a row | 85 / 125 / 600 / x0.94 -> meteorite chunk 59757; clues m20 h50 e2970 m30; "Stellar Born" gate (open) | Meteorite infobox; Bucket dropsline; objects 134031-134033 on Zolarea (4879-4926, 5459-5494, plane 1) | Skills15Acceptance (84 refused with "You need a Mining level of 85 to mine this rock.", chunk) |
| Solid crystal | not a row | 75 / 105 / 800 / x0.80 -> crystal fragment 35442; +1 maximum fragment per crystal / attuned crystal armour piece; "The Light Within" gate (open) | Solid crystal infobox and "increases the maximum number of crystal fragments players can obtain per successful cut by one for each pieces worn"; 113000-113003 x182 on Tarddiad | Skills15Acceptance (5 pieces -> 6 fragments at the maximum roll) |
| Moulding Varrock / Lumbridge guards | not rows | regular 88 / 140 / 1800 / x0.82 -> calcified fungus 52317; enriched 92 / 225 / 1900 / x0.84 -> enriched fungus 52319 for 150 ticks; depleted form | Moulding Varrock guard ("estimated" values, "Enriched nodes now remain active for 90 seconds"); 121759/62/65/68 placed (Croesus Front), enriched 121760/63/66/69, depleted 121758/61/64/67 | Skills15Acceptance (fungus, enrich transform, 91 refused, enriched fungus) + JUnit |
| Sealed clue scrolls while mining | none | per-ore roll over 22,500,000 with each rock page's rates; soft cap 25; honours the loot clue settings | rock pages "Secondary" (Bucket `dropsline`, Drop type mining): e.g. copper easy 70/225,000 + medium 30/225,000, runite 50/40/10, primal/platinum hard 60/225,000 + elite 3,960 + master 40 per 22,500,000; Sealed clue scroll "soft cap of 25" | Skills15Acceptance (pinned roll -> easy clue; cap 25) + JUnit rate boundaries |
| Tagga's corehammer deathspore arrow tips | none | per-ore 1-92/1,000 with quantity ranges per rock | Bucket dropsline "Deathspore arrow tips" (e.g. runite 36/1,000 x3-5, primal 90/1,000 x9-11) | Skills15Acceptance (copper with the corehammer) |
| Lava Flow Mine crust | unrouted legacy action (65-80 random XP) | ordinary Mining row: 68 / 105 / hp 65,000 / x0.78, non-core (base crit only, no geodes, no rockertunities), stamina applies, no item; XP x(150 - flow)/100 | Crust infobox; Lava Flow Mine "Experience gained is proportional to the flow in that segment" (50% 100 ... 100% 50); Crust "Geodes cannot be found while mining crust"; 112989-112991 x384 placed | Skills15Acceptance (XP = damage x 0.78 x 0.4 at the blockage, x0.5 at 100%, no item) |
| LFM flow | none | 4 channels (crust columns) x 8 segments, one 50% blockage, +10% per segment, 100% elsewhere; moves every 400-700 ticks with a chat message | Lava Flow Mine "anywhere between 4 to 7 minutes", "The segments next to the one with 50% flow will have 60% flow" and the "Finding the blockage" table | JUnit lavaFlowSegmentsAndExperienceScale (matches the wiki table row "blockage 5: segment 5 50%, segment 4 60%") |
| LFM steam gauges | none | 64 multi-locs 57033 (children 57034/57035 "Check") report their segment's flow | object defs (facts1.txt); flow rule above | Skills15Acceptance (encrypted Check on the clicked child id) |
| Foreman Jaak | not spawned, no dialogue | spawned at the wiki pin 2179,5664; "Get to work! There's a blockage in channel X." + the transcript's topics; de-gilds a gilded pickaxe used on him | Transcript:Foreman Jaak (verbatim lines); npc 13395 | Skills15Acceptance (greeting names the channel; de-gilding) |
| Liquid Gold Nymph | none | crust bar (hp 65,000) full -> "A Liquid Gold Nymph rises out of the lava as you mine." (#ffd700); owner-only NPC 14, 5 minutes, gone on logout; suit in order boots, gloves, helmet, trousers, top (unowned pieces only); then 2,500 XP or gilding (backpack via item-on-NPC, or the tool belt pickaxe); refusals for crystal and other items | Liquid Gold Nymph (+ Transcript lines verbatim); Golden mining suit order; gilded 20780-20786 | Skills15Acceptance (bar saved over relog, nymph visible to the owner only, boots, 2,500 XP, bronze -> gilded) |
| Nymph bar persistence | n/a | feature tag 320 v1 (13 bytes: progress + last boiler repair epoch ms) | "Hopping worlds does not reset the mining bar" | Skills15Acceptance (relog keeps the bar) |
| LFM boilers | none | random breakages while players are inside (57186 -> 57187 Repair/Inspect), Smithing 70-90 boostable, hammer or tool belt, 150L - 7500 Smithing XP, one repair per hour | Boiler (Lava Flow Mine); Lava Flow Mine "Boiler breakages" | Skills15Acceptance (89 refused, 6,000 XP at 90, hour limit) + JUnit 150L-7500 |
| LFM entrance / exit | listed unrouted (navigation attribution 56990/56989) | Keldagrim Entrance 56990 -> inside 2178,5663; Exit 56989 -> 2938,10196; "King of the Dwarves" gate (open until native) | Lava Flow Mine "Getting there"; cache placements | Skills15Acceptance (both directions) |
| Area music | none for these regions | LFM "Go with the Flow" (964), Zolarea (1606), Tarddiad "Worlds Apart" (1277), Highweald Forest (1612), Croesus Front "The Graveyard" (1549) | each location's infobox `music =`; names exist in music-ui-950.tsv | Skills15Acceptance (region 8792 -> 964) + MusicCheck probe |
| Dev commands | - | `;;nxt mining lfm / keldagrim / meteorite / crystal / havensilver / fungus / porcelain / fx <7164-7172> / hitsplat` | - | manual |

## 2. Audited and found AUTHENTIC (no change)
Core rock table (level, durability, hardness, XP multiplier for all 25 core rocks), crit/rockertunity/double-ore/geode thresholds
(re-diffed row by row against the 4 Oct wiki), damage formula, stamina capacities/multipliers, crit bonus table, gem rocks,
misc rocks, pickaxe table and Equipped > belt > backpack order, geode chances/types, ore boxes and stone spirits, juju,
golden suit / Varrock armour / golem outfits / corehammer / Ring of Whispers / Brooch / glory / luck rings / insignia,
cape perk, Rocky pet, urns, shooting stars (BIG8 D&D), Seren stones (corrupted ore has no porter category and no ore-box
spirit, so the 2016 "juju and porter no longer work at Seren stones" rule already holds). Frame sounds: all 34 pickaxe swing
sequences carry 37026/35859/36191/5662 with index-14 archives present (pickaxe-seqs.txt); no explicit server sound needed.

## 3. APPROX rows (wiki silent), all marked `// APPROX (wiki silent)` in code
1. Rockertunity "area" radius: 16 squares (scene view distance).
2. Solid crystal extra fragments: uniform over 1..(1 + pieces) (wiki gives only the raised maximum).
3. Moulding guard enrich chance 1/10 per gather, deplete 1/20, depleted time 50 ticks (wiki: "occasionally ... enriched ... or
   temporarily deplete"; only the 90 s enriched duration is published).
4. Copper/tin deathspore quantity (wiki "Unknown") = 1.
5. LFM geometry: channel A = west column pair, segment 1 = south; the wiki's segment table is direction-free.
6. LFM texts not published: flow-change message "The flow of lava in the mine has changed.", gauge "The gauge shows the lava
   flowing at N% of its normal rate.", boiler break/inspect/repair lines (the wiki only says "a red message").
7. Boiler break rate: mean one per 4,200 ticks while players are inside (wiki "about every 1 hour and 10 minutes" {{fact}}).
8. Nymph spawn tile: a free tile beside the miner.
9. LFM crust XP combines the infobox multiplier (0.78, the prospect tooltip value) with the flow table as a scale
   x(150 - flow)/100; at level 99 + Strength 99 + titan this reproduces the wiki's "around 100,000 per hour" maximum.

## 4. LIMIT rows (not built, with reason)
| item | reason |
|---|---|
| Prospect tooltip surface | no cache interface or client script carries the tooltip strings (ifacetext/cs2scan searches); the five fields are sent as one game message |
| Empty-stamina swing effect | not identified (7170-7172 are red/white/yellow emitters with seq 32628, no evidence which, if any, is mining) |
| Possessed pickaxe + Dwarven ancestor spirit (+10% LFM XP for 10 min) | npc 842 / 14492 have no authored native combat row (`Native950NpcCombatCatalog.inspectRunningCache` -> "missing authored combat row", probes/mining/CombatProbe.java); the combat tables belong to the combat pass (REQUEST in status/mining.md) |
| TzHaar hero / lava monster | the wiki says the buff "no longer has any apparent effect" (gems removed in 2019; crust gives no geodes) |
| Lava geyser + imcando fragments | needs Birthright of the Dwarves (not native) and water-spell combat on npc 18289 |
| Liquid Gold Nymph hum, Jaak/nymph chatheads animation | no sound id published; dialogue uses the standard native chat faces |
| Strange rocks / golden rocks (statue system), crust sealed clues | the Shattered Heart host system is absent; the crust clue rate is not published |
| Gem rock (Tai Bwo Wannai) | 112890-112892 not placed (minigame-spawned by Tai Bwo Wannai Cleanup) |
| Essence vein / deposit / large deposit (65/85/105) | 140915/140923/140931 exist but are not placed in the 2721 map |
| Salty / Alaea crablets | NPC rocks on the Uncharted Isles (out of scope) |
| Scrimshaws (rock-crushing / gem-finding), pontifex rings, Asciatops/Scimitops totems, Starfury outfit | items/systems not native |
| Varrock armour "medium New Varrock tasks" doubling | achievement not native (unchanged) |
| Dwarven army axe lapis lazuli | wiki gives no rate |

## 5. Shared-file insertions (all marked `// SKILLS15 mining:`)
| file | insertion |
|---|---|
| Native950BossHitDisplay.java | enum Kind += MINING_CRITICAL, MINING_ROCKERTUNITY (display kinds only) |
| Native950Hits.java | raw value for the two mining kinds; type mapping via Native950MiningHitsplats.type (2 lines) |
| Native950BossModuleTable.java | row `{200,"sys:mining","Native950BSysMining",0}` (reserved id 200, budget 0) |
| Native950DevelopmentCommands.java | one line: `;;nxt mining <site>` delegates to Native950MiningSkills15.dev |
| Native950RegionMusicCatalog.java | one line: Native950MiningSkills15.areaMusic(region) before the boss-area lookup |
| resources/native950/zone-effects-950.tsv | 6 SPOT rows 7164-7169 appended with cache evidence |
Mining-owned files changed: Mining.java (content), Native950Mining, Native950MiningData, Native950Rockertunities, two mining
acceptances, MiningDataTest. New: Native950BSysMining, Native950MiningEffects, Native950MiningHitsplats, Native950MiningLavaFlow,
Native950MiningLavaFlowBoilers, Native950MiningSkills15, Native950MiningSkills15Acceptance, Native950MiningSkills15Test,
mining-skills15-rocks-950.tsv, mining-skills15-950.properties (89 SHA-256 pins), mining-skills15-presentation-950.properties
(17 pins: npcs, spots, hitmarks 239/243, emitters 3885-3888). Feature tag 320 used (range 320-324); tags 321-324 unused.
No FRAMEWORK CHANGE.

## 6. Tests
- NEW `Native950MiningSkills15Acceptance`: 83 checks PASS (10 scenarios; real encrypted object/NPC/item inputs, real ticks,
  every roll pinned; decoded hitmark types, MAP_ANIM frames, IF_SETTEXT dialogue lines, a real save/relog through the codec).
  Negative control (compiled against out/base = master, `out/mining-neg.txt`): all 11 scenarios FAIL by name.
- NEW JUnit `Native950MiningSkills15Test` (8 tests): rows vs infoboxes, enriched-by-id, clue rate boundaries, flow table,
  boiler XP, gilding pairs, prospect text, quest predicates.
- CHANGED: `Native950MiningFourthPassAcceptance` and `Native950MiningSandstoneAcceptance` asserted the pre-2019 Prospect lock
  (`isLocked()`); now they assert it is gone (the wiki says Prospect is instant). `Native950MiningDataTest` row count 47 -> 52.
- Gates: see section 8.

## 7. What still differs from the wiki
The LIMIT rows above; INFERRED spot ids (7164-7169) need a live look; the prospect tooltip is a chat line; the LFM's
possessed-pickaxe XP boost is absent.

## 8. Gates
- `q_compile_full mining`: OK (out/mining-full, 5 Oct).
- `junit-gate.sh` (label mining-junit): 3,785 run (baseline 3,777 + 8 new), 6 failures = the baseline set (City populations x2,
  Bindings x4); log out/gate-mining-junit/junit.log.
- `gate.sh accept` (label mining, frozen out/mining-full): 18 PASS / 2 FAIL of 20 - Native950MiningSkills15, MiningFourthPass,
  Mining, MiningJuju, MiningSandstone, MiningDwarven, OreBoxStorage, OreBoxTooltip, Production, Skilling, SkillGuide,
  ZoneEffectsRoute, AchievementKillCounters, AchievementMining, GeodeAuthenticity, DivinationMiningLocations, Toolbelt,
  CollectorsInsignia PASS; OreBoxWide and BossSeam FAIL with first errors identical to known-failing-acceptances.txt
  ("Empty truncated spirits 200000"; "boss Thrower#test:boss-thrower.standing failed and was isolated").
- Earlier focused runs also PASS: AchievementGeodes 98, CrystalGeode 10, AchievementShootingStar 118.
- `q_check_eol mining`: 0 rewritten files.

## 9. Live checks for the user
- `;;nxt level 14 99` (Mining) / `;;nxt level 2 99` (Strength) as needed.
- Hitsplats + sparks: `;;nxt mining` (Varrock east mine) and mine copper: "Critical swing!" appears above you on crits, green
  sparks while stamina is full, white once it drops; the rockertunity rock glows with a pale-yellow cloud; mining it shows "x5
  damage!" (x4..x6). Settings > Skills & XP > Mining > "Mining hitsplats" off hides them. Preview ids: `;;nxt mining fx 7164`
  (... 7169) and `;;nxt mining hitsplat`.
- Prospect any rock: one line with Level requirement / Hitpoints / Hardness / XP Multiplier, no freeze.
- Lava Flow Mine: `;;nxt mining keldagrim` then click the Entrance (or `;;nxt mining lfm`); talk to Foreman Jaak (channel
  letter), Check a steam gauge, mine crust at the 50% segment (XP per swing ~damage x 0.31), wait for the blue bar to fill
  (or keep mining ~65,000 damage) -> the Liquid Gold Nymph; Talk-to for the boots; music "Go with the Flow". Boilers break at
  random (a red message); Repair with a hammer at Smithing 70-90.
- `;;nxt mining meteorite` (85), `crystal` (75; wear crystal armour), `havensilver` (1), `fungus` (88 / enriched 92), `porcelain`.
