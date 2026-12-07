# SKILLS15 - Divination report (4-5 Oct 2026)

Branch `b/divination` (worktree `temp/skills15/wt/divination`), base 66d08c2, merged master 58a416f. Audit:
`temp/skills15/status/divination-audit.md`. Wiki pages fetched 4 Oct 2026 into `temp/skills15/wiki` (plus the recipe Bucket
`bucket_recipe_divination_20261004.json`). Save tag used: **375** (new, SKILLS15 range). Module id 211: unused.

## 1. Changes (item -> before -> after -> evidence -> test)

| # | Item | Before | After | Evidence (wiki page / section / quote; cache ids + grade) | Test |
|---|---|---|---|---|---|
| 1 | Chronicle spawn rate | 1/825 (910 value) | **1/25** per harvest (Juna perk still scales it) | Divination training (intro): "Players have a 1/25 chance of spawning a chronicle fragment" | S15 acc (1), JUnit `chronicleRateIsOneInTwentyFive` |
| 2 | Memory success chance | APPROX `min(92,62+(lvl-tier)/2)` with no 2026 changes | same APPROX base **+ published deltas**: +5 pale..sparkling, +4 gleaming, +3 vibrant, +2 lustrous, +1 brilliant/radiant, +0.6 luminous, +0.5 incandescent | Divination#Update history: Early-Game Rebalance (16 Feb 2026) "+5% success"; Mid-Game Rebalance (20 Jul 2026) "Gleaming: +4.0% average success increase ... Incandescent: +0.5%" | JUnit `publishedRebalanceSuccessDeltasPerTier`, RCDiv test updated |
| 3 | Chronicle capture line | "You catch the chronicle." / "...becomes an enhanced chronicle." | "You capture the chronicle fragment and place it in your inventory." | Transcript:Chronicle fragment "Catching a chronicle" | S15 acc (1) |
| 4 | Chronicle spawn line | plain | yellow `A chronicle escapes from the spring!` | Transcript: `{{RSFont|A chronicle escapes from the spring!|colour=yellow}}` | S15 acc (1) |
| 5 | 30-fragment cap | silent | yellow "You have 30 chronicle fragments." + the three transcript message boxes; a capture at 30 shows the item box "You have already collected thirty chronicle fragments. Take them to Guthix's resting place or the divination camp to offer them for Divination XP." | Transcript:Chronicle fragment "For a total of 30 before the Memorial to Guthix tutorial" | S15 acc (1) |
| 6 | Outfit double chronicle | "Your divination outfit enables you to split..." | orange "Your elder divination set split the chronicle in two, and you catch them both." (elder); same shape for the basic sets (APPROX wording) | Transcript "With the elder divination outfit's ability" | - |
| 7 | Uncaught chronicles | stayed in the world forever | removed after 60 s (APPROX, wiki silent; the 910 lifetime) | Chronicle fragment: only "temporarily instanced" | S15 acc (1) |
| 8 | Convert with no memories | "You have no suitable memories to convert here." | "To use a crater, you will need some memories. These can be gathered from nearby wisps." + popup | Transcript:Energy rift "Without memories" | S15 acc (7) |
| 9 | Per-conversion line | none | "You convert the memory into energy." / "...into experience." / "You convert the memory and energy into an enhanced amount of experience." | Transcript:Energy rift "With memories" | S15 acc (4,6) |
| 10 | Cache-boost convert-all | none | two count lines (enriched, normal) or the enhanced combined line | Transcript:Energy rift "If Guthix cache boosts are active..." | - |
| 11 | Empower without chronicles | "You have no chronicle fragments to offer here." | "To empower a crater, you will need some chronicles. These can be captured while gathering from nearby wisps." + popup | Transcript:Energy rift "Empower" | S15 acc (7) |
| 12 | Empower confirmation | none | menu "Empower the crater with chronicles?" Yes. / No. / "Yes, and don't ask again." (saved in tag 375) | Transcript:Energy rift "With chronicle fragments" | S15 acc (7), Chronicles/Overflow acc updated |
| 13 | Check power | chat "The energy rift is N% charged. 30 chronicle..." | message box "Progress to Memory Power: N%" | Transcript:Energy rift "Check power" | S15 acc (7) |
| 14 | Progress | chat "You have converted n of the 800..." | pale: "Nothing interesting happens."; <35: player line + box "You unlock access to the Guthixian Cache at level 35 Divination."; >=35: "You need to deposit more memories before you're able to enter the rift. Progress: n / 800." + popup | Transcript:Energy rift "Progress" | S15 acc (7), DndPass2 updated |
| 15 | Cache rift progress / opening | "The energy rift widens into a portal: ..." | "A sound comes from the Energy Rift. Progress to rift opening: n/800" at 75/150/225; green "The nearby Energy Rift suddenly opens." + popup at 800 | Transcript:Energy rift "(shown at 75, 150, and 225 memories ...)" | S15 acc (7), DndPass2 updated |
| 16 | Backpack Offer-1 / Offer-All | immediate | box "Are you sure you want to offer up the chronicles instead of empowering the crater? ..." + Yes / No / "Yes, and do not ask me again." (tag 375); Offer-All "Are you sure you want to offer all your: Chronicle fragment?"; then box "As the chronicle fragments flow from you the following words float in to your mind..." | Transcript:Chronicle fragment "Offer-1" / "Offer-All" | S15 acc (8), ChronicleOffering acc updated |
| 17 | Skillchompas | ignored natively (legacy only) | wielded first, else first backpack slot; Div 31/41/51/61/71; +3/6/10/15/22.5% crit; +10% XP (success) / +5% (no memory); one consumed per harvest; seq 23793 + spring spot 3037 | Skillchompa "Skillchompa tiers" + "Mechanics"; ids 31595-31598, 40995 CACHE-PROVEN by name; seq 23793 (f14 sound 39725) / spot 3037 INFERRED (legacy 910 binding) | S15 acc (3), JUnit |
| 18 | Memory-crushing scrimshaw (38823/38825, superior 38827/38826) | none | pocket Activate/Deactivate/Check charges, 18000/24000 active ticks (cache param 3109), 15%/20% instant conversion as a regular memory, Div 70/80, "Your scrimshaw allows you to crush the memory." (cyan), no extra XP with the dowser; buff bar struct 28638 | Memory-crushing scrimshaw / Superior page | S15 acc (5), JUnit |
| 19 | Energy-gathering scrimshaw (38828/38830, superior 38832/38831) | none | 15%/20% double energy "even if a memory is not obtained", Div 80 | Energy-gathering scrimshaw / Superior page | S15 acc (5) |
| 20 | Fading memory (31713 -> 31714) | none | Activate -> 200 charges; "You already have an active fading memory." / "...in your bank."; pocket: +20% crit (1 charge/memory), +25% XP on memories converted to experience (1/2 charges), energy mode free; 1% plain chronicle (APPROX), never enhanced; at the Elder Halls rift an elder chronicle (13613) with the elder line | Fading memory ("a chronicle fragment or an elder chronicle ... Your fading memory causes a chronicle/an elder chronicle to escape from the rift! This cannot become an enhanced chronicle fragment or an enhanced elder chronicle") | S15 acc (4) |
| 21 | Memory dowser (57521) | none | off-hand Div 80: harvest from 7 squares (no walk); within 2 of a rift: auto-convert in the configured mode, +15% double memories, +15 s spring once (stacks with cape; Ethereal Connection overrides) | Memory dowser#Effect | S15 acc (6) |
| 22 | Divination fragments (41711, pouch row 2087) | none | from 70: 90-110 every 5 minutes, 1/2,500 +3,600, x2 at 99, x3 at 120 / 104,273,167 XP, x4 at 200M, none while the elder outfit is owned; unlock + gain lines verbatim | Divination fragments | S15 acc (9) |
| 23 | Spring time bar | none | NPC hitbar 49 (blue gauge) on the spring, 100% = 120 s so one harvester starts at 50% | Divination#Harvesting "a blue bar above each wisp ... begin at 50% filled"; hitbar 49 CACHE-PROVEN (pinned 2/72/49), its use for springs INFERRED | S15 acc (2), JUnit |
| 24 | Memory shard products | shard "Open" unrouted | Open -> native Make-X 1370/1371 on category **12063** (25 cards 39490-39513, 51487; param 2989 = product), 4 ticks each | Memory shard ("can be woven into divine energy products"); Bucket 25 shard recipes "ticks": "4"; enum 12063 CACHE-PROVEN (pinned) | S15 acc (10) |
| 25 | Weave timing | 2 ticks for every row, 1 tick start for boons | wiki per-recipe ticks (79 rows 4, 9 rows 3, 4 locators 1, 9 boons 10; 5 unlisted rows APPROX 4/10) in `divination-weave-ticks-950.tsv` | wiki recipe Bucket production_json "ticks" | JUnit `weaveTicksComeFromTheWikiBucket`; FourthPass/RCDiv/Headwear updated (boon now 10 ticks) |
| 26 | Weave presentation | silent (animation -1) | seq 21248 + spot 4249 (seq 21249: frame sounds 11894 f1, 39216 f19) | INFERRED: the 910 DivinationTransmute pair, equal 1180 ms durations | S15 acc (10) |
| 27 | Memory strands in the pouch | varbit 34807 sent only when 1790 opens | sent on every Memorial save | Memory strand "Up to 10,000 memory strands can be kept in the currency pouch"; currency-pouch-950.tsv row 2255 -> varbit 34807 | S15 acc (11) |
| 28 | Area music | none (region 8846 / 23130 / 16994) | "Hall of Memories" (1448), "Invaders Must Die II" (1150), "The Elder Halls" (1216) by name | Hall of Memories infobox "music = Hall of Memories"; Guthixian Cache trivia "Invaders Must Die II"; Elder Halls infobox | S15 acc (12), JUnit |
| 29 | Willow pet rolls | 4 ticks per harvest | 3 (the action's ticks) | Skilling pets "T is the amount of game ticks taken per action"; Divination#Harvesting "every 3 ticks" | - |
| 30 | Owner hooks | - | `Native950DivinationSkills15.familiarCrit / familiarEnergyMultiplier / familiarConverts / familiarDuplicates` (Summoning), `prismCrit` (Magic), `vacuumTakesEnergy` (Invention), inert until those passes | coordinator request | - |

## 2. APPROX rows (wiki silent)
- Memory success base curve (unchanged) - only the 2026 deltas are published.
- Crit base curve `3 + (lvl-tier)/4` (unchanged).
- Uncaught chronicle lifetime 60 s.
- Fading memory chronicle chance 1/100 per conversion; activation/deactivation/depletion and scrimshaw dust lines.
- Basic-set (non-elder) chronicle split line.
- Five weave rows with no Bucket ticks (boons of bright/brilliant/radiant -> 10, willow logs / raw tuna -> 4).
- Dowser reach measured as Chebyshev distance on the same plane; an under-levelled skillchompa is skipped.
- Spring bar scale (120 s = 100%) is derived from "begin at 50% filled" with the 60 s base.

## 3. LIMIT rows
- Golden rocks (Divination): the Statue of Rhiannon is not native - not dropped.
- Skilling clue scrolls from Divination/Hall: only the easy-clue economy is native; no Divination clue rate is published.
- Chronicle offer lore lines (the ten "words float into your mind" sayings): the transcript links them but gives no order.
- Guthixian Cache convert-all "unique animation": no cache binding.
- Colossi Divination (Havenhythe): not in the 2721 map.
- Daemonheim divination, Arc springs: owned by Dungeoneering / the Arc.
- Familiars (Nightmare muspah, Light creature, Waterfiend), Prism of Dowsing, Divine-o-matic vacuum: REQUESTS (hooks provided).

## 4. Shared-file insertions (marker `SKILLS15 divination`)
- `Native950Interactions`: scrimshaw tick (1), inventory option + worn option for fading memory / scrimshaws (2), rift option 3 ->
  `empowerOption` (1 replaced call), backpack Offer -> `offerOption` (1 replaced call), memory shard Open (1), `npcRoute` dowser
  reach (1).
- `Native950Hitbars`: SpringBar NPC-bar admission (1).
- `Native950RegionMusicCatalog`: `areaMusic` (1).
- `Native950DndGuthixianCache` (D&D owner absent this pass; in my backlog): progress/opening messages (3 lines), Progress ->
  `Native950DivinationSkills15.progress` (1).
- `resources/native950/production-ui-catalog-950.properties`: `categories` += 12063; category.12063.* + enum pin appended.
- Tests whose pins asserted inauthentic behaviour (updated, reason = transcript/wiki): DndPass2 (progress/opening lines),
  DivinationChronicles + Overflow (Empower confirmation), ChronicleOffering (Offer-1 confirmation), FourthPass / RCDiv /
  Headwear (boon 10 ticks), RunecraftingDivinationTest (memory chance deltas).

## 5. Tests and results
Final tree: `b/divination` **ffd9532** (code; the report/status commit follows it). `q_compile_full divination` OK (5 Oct 06:43, 2
javac warnings from pre-existing Unsafe use); `q_check_eol divination` 0 rewritten files.

### Acceptance gate (39 programs, final build `out/divination-full`)
`gate.sh accept --tree wt/divination --classes out/divination-full --label divination <39 classes>`; logs
`temp/skills15/out/gate-divination/<Class>.log`, summary `temp/skills15/out/gate-divination.summary`.
**37 PASS, 2 KNOWN, 0 NEW-FAIL, 0 KNOWN-DIFF** (`CMP_SUMMARY=out/gate-divination.summary python tools/cmp_known.py out/gate-divination
out/known-failing-acceptances.txt` -> `PASS=37 NOW-PASS=0 KNOWN=2 KNOWN-DIFF=0 NEW-FAIL=0 MISSING=0 total=39`).
- KNOWN (same first error as master): `Native950DivinationSkills11Acceptance` ("Check-recovery opens original Archivist panels after
  first recovery"), `Native950DivinationSkills11P2Acceptance` ("degradation portent consumed on the hit that crosses 50%: landed 19
  left 0 hp 496/800 con 80 avail true"; the gate's one-line summary quotes a `ClosedChannelException` write notice that the world
  thread prints while the fixture closes - cmp_known matches the assertion).
- The first 39-program run (tree 2d058d3, 06:14-06:35) was 36/39: `Native950DivinationFourthPassAcceptance` NEW-FAIL with a
  `NullPointerException` in `Dialogue.sendDialogue` - its probe player (`Player.createNative950` + EmbeddedChannel) had no native
  dialogue sink, and "Check power" is a transcript message box now. Fixed in the fixture (ffd9532: `p.setNative950Dialogues(new
  Native950Dialogues(p, channel, () -> {}))`, the pattern of the Arc/Ports/Slayer/Gliders fixtures); rerun through the same gate:
  PASS (57 s). No production code changed for it.
- Programs: Native950AchievementGathering, CurrencyPouch, DivinationBoostState, DivinationCacheActors, DivinationCacheAppearance,
  DivinationCacheBoost, DivinationCacheDevices, DivinationCacheTimers, DivinationChronicleOffering, DivinationChronicles,
  DivinationColonyTeleport, DivinationConversionUi, DivinationEchoes, DivinationEngramCharge, DivinationEngramHandIn,
  DivinationFourthPass, DivinationHallTooltip, DivinationHallUi, DivinationHeadwear, DivinationLocations, DivinationMemorialRewards,
  DivinationMemorialUi, DivinationMiningLocations, DivinationOverflow, DivinationProteans, DivinationSkills11 (known),
  DivinationSkills11P2 (known), DivinationSkills15, DndPass2, MusicUi, Potions, Production, ProductionUi, RunecraftingDivination,
  SkillGuide, Skilling, SkillingAudio, WoodcuttingScrimshaw, ZoneEffectsRoute (all `Native950...Acceptance`).

### JUnit gate
`junit-gate.sh wt/divination out/divination-full divination-junit`, log `temp/skills15/out/gate-divination-junit/junit.log`, 436 suites:
**3786 run / 6 failures** = the baseline 6 (Native950CityPopulationsTest x2, modern947.Native950BindingsTest x4) - 3,777 + my 9 new
tests, nothing else fails. Run on tree 2d058d3 (06:12) and rerun on the final tree ffd9532 (06:46): both 3786 / 6, the same six.

### New tests
- `Native950DivinationSkills15Acceptance` - **68 checks**, 12 blocks, every step a real encrypted client input through the router
  and real ticks: (1) chronicle 1/25 + Juna scaling, spawn on a real harvest, transcript capture line, 30-cap boxes, capture-at-30
  refusal, 60 s lifetime; (2) spring bar 49 at 50 % as an NPC head bar on the wire; (3) crystal skillchompa +22.5 % crit, +10 % XP, one
  consumed, seq 23793 + spot 4236 + spring spot 3037; (4) fading memory Activate/200 charges/refusal/pocket, +20 % crit, charge per
  memory, +25 % conversion XP and one charge, per-memory line, **elder chronicle at the Elder Halls rift (never enhanced)**;
  (5) energy-gathering scrimshaw (worn 38830, 15 %, activation ticks, 3 -> 6 energy) and memory-crushing (crush line, 1.3 + 4.0 XP,
  deactivate); (6) memory dowser: no walk from 3-5 squares, +15 s spring, auto-convert at the rift; (7) rift transcript: no
  memories / no chronicles lines, Empower confirmation + "don't ask again", Check power box, Progress at 99 / below 35 / pale,
  75-memory and 800 opening lines; (8) backpack Offer-1 box, option menu, flow box; (9) Divination fragments announced, 220 after
  5 minutes into the currency pouch; (10) memory shard Open -> native Make-X 12063, sign of respite I with seq 21248 + spot 4249;
  (11) strand balance on varbit 34807; (12) area music by name. Log: `out/gate-divination/Native950DivinationSkills15Acceptance.log`.
- `tests/modern947/Native950DivinationSkills15Test` - 9 JUnit tests: publishedRebalanceSuccessDeltasPerTier,
  chronicleRateIsOneInTwentyFive, fractionalCriticalChanceFollowsTheWikiRule, skillchompaTiersMatchTheWikiTable,
  scrimshawRowsMatchTheWikiPages, springBarStartsHalfFull, weaveTicksComeFromTheWikiBucket, areaMusicNamesTheWikiTracks,
  transcriptLinesAreVerbatim.

### Changed tests (their pins asserted inauthentic behaviour; reason = the cited transcript/wiki line)
- `Native950DndPass2Acceptance`: Progress / rift-opening lines (Transcript:Energy rift "Progress", "The nearby Energy Rift
  suddenly opens.").
- `Native950DivinationChroniclesAcceptance` (87 checks), `Native950DivinationOverflowAcceptance` (17): Empower now asks first
  (Transcript:Energy rift "Empower the crater with chronicles?").
- `Native950DivinationChronicleOfferingAcceptance` (54): Offer-1 confirmation box then menu (Transcript:Chronicle fragment).
- `Native950DivinationFourthPassAcceptance`, `Native950RunecraftingDivinationAcceptance`, `Native950DivinationHeadwearAcceptance`
  (51): a boon takes the wiki recipe's 10 ticks (Bucket production_json "ticks": "10"); FourthPass also gets the dialogue sink
  (above).
- `tests/modern947/Native950RunecraftingDivinationTest`: memory success chance includes the published 2026 rebalance deltas.

### Negative control (base 58a416f classes, `Q_OUT=divination-neg`)
- `Native950DivinationChroniclesAcceptance` FAILS on base: "SKILLS15 divination: Empower asks first (Transcript:Energy rift)"
  (`out/divination-neg-Native950DivinationChroniclesAcceptance.log`).
- `Native950DndPass2Acceptance` FAILS on base: "Progress: 0 / 800 (SKILLS15 divination: Transcript:Energy rift)"
  (`out/divination-neg-Native950DndPass2Acceptance.log`).
- `Native950DivinationSkills15Acceptance` does not compile on base: "package Native950DivinationSkills15 does not exist"
  (`out/divination-neg-skills15-compile.txt`).

### The paused Elder-rift block (diagnosed and kept)
Wiki support: Fading memory "There is a small chance they may spawn a chronicle fragment or an elder chronicle floating near the
player with the message: Your fading memory causes a chronicle/an elder chronicle to escape from the rift! This cannot become an
enhanced chronicle fragment or an enhanced elder chronicle even if caught within 6 seconds". The production path
(`ConvertJourney` -> `Native950DivinationSkills15.fadingConversion(..., elderRift(rift))` -> `Native950DivinationChronicles.spawnPlain(p,
true)` -> NPC 13613 "Capture") was correct; the probe `scratchpad/ElderFadingProbe.java` showed `hasMemories=false` at the Elder rift:
the test gave the elder memory while the flickering rift's Convert action was still running, and a rift keeps converting while
memories remain (Energy rift: "the rift would continue to convert memories into experience without warning"), so the elder memory was
converted at the flickering rift. Fix (2d058d3): the block stops the action first. 65 -> 68 checks.

## 6. What still differs from the wiki
- The absolute memory success / crit curves (unpublished).
- The LIMIT rows above.

## 7. Live checks (dev commands; `;;nxt level` gives 99s)
Colony stand tiles (plane 0): pale `;;tele 3122 3215`, flickering `;;tele 3005 3402`, bright `;;tele 3304 3395`, gleaming `;;tele 2891 3046`,
Elder Halls rift `;;tele 4279 6319`, Hall of Memories `;;tele 2207 9102`, Guthixian Cache (via an opened rift).
1. **Chronicle 1/25 + lines**: harvest any flickering wisp a few minutes: yellow "A chronicle escapes from the spring!" roughly every
   25 harvests (not 825); click the chronicle (18204): "You capture the chronicle fragment and place it in your inventory."; leave
   one uncaught: it vanishes after 60 s. With 29 fragments the 30th capture shows "You have 30 chronicle fragments." + three boxes; at
   30 a capture shows the item box instead.
2. **Spring bar**: harvest a wisp; a blue bar (hitbar 49) sits above the spring starting at 50 % and drains over 60 s. INFERRED use -
   confirm it looks like the retail bar.
3. **Skillchompa**: `;;item 40995 10`, wield, harvest: enriched memories far more often (+22.5 %), one chompa gone per action,
   sequence 23793 (chompa throw, its frame sound) + spot 3037 on the spring. INFERRED pair (910 binding) - confirm visually.
4. **Fading memory**: `;;item 31713`, backpack Activate -> Fading memory (a) 31714 with 200 charges (Check charges); a second
   Activate: "You already have an active fading memory."; equip (pocket); harvest: more enriched; at the rift Convert -> +25 % XP, red
   "Your fading memory causes a chronicle to escape from the rift!" about 1 in 100 conversions (APPROX). At `;;tele 4279 6319` with
   `;;item 31326` (elder memory): the escaping chronicle is an elder chronicle (13613), never enhanced when captured.
5. **Scrimshaws**: `;;item 38823` (memory-crushing) equip in the pocket, Activate (worn form 38825): cyan "Your scrimshaw allows you
   to crush the memory." on ~15 % of memories (converted at once, no extra XP with the dowser); `;;item 38828` (energy-gathering, worn
   38830): ~15 % double energy; Deactivate / Check charges on the worn item; 3 h activation time counts down only while worn+active.
6. **Memory dowser**: `;;item 57521`, equip off-hand (Div 80): click a wisp up to 7 squares away - no walking; stand within 2
   tiles of the rift: every memory converts at once in your configured mode; springs you start last 15 s longer.
7. **Rift transcript** at `;;tele 3005 3402` (rift 2571): Convert with no memories -> "To use a crater, you will need some memories..."
   + popup; Empower with none -> "To empower a crater, you will need some chronicles..." + popup; `;;item 29293 3` then Empower ->
   menu "Empower the crater with chronicles?" (Yes / No / Yes, and don't ask again); Check power -> box "Progress to Memory Power:
   10%"; Progress -> at <35 your own line + box, at 35+ "You need to deposit more memories before you're able to enter the rift.
   Progress: n / 800." + popup; pale rift (`;;tele 3122 3215`) Progress -> "Nothing interesting happens."; converting shows "You
   convert the memory into experience." per memory, "A sound comes from the Energy Rift. Progress to rift opening: 75/800" at
   75/150/225 and green "The nearby Energy Rift suddenly opens." at 800.
8. **Backpack Offer**: `;;item 29293 5`, Offer-1 -> box "Are you sure you want to offer up the chronicles instead of empowering the
   crater?..." -> Yes / No / "Yes, and do not ask me again" -> flow box; Offer-All -> "Are you sure you want to offer all your:
   Chronicle fragment?".
9. **Divination fragments**: at 70+, harvest: green "You will now start to gather divination fragments in your currency pouch..."
   once; after 5 minutes of harvesting "You have earned N divination fragments. They have been added to your currency pouch."
   (90-110, x2 at 99); open the currency pouch: Divination fragments row. None while an elder divination outfit piece is owned.
10. **Memory shards**: `;;item 39488 30`, Open -> the retail Make-X window on category 12063 (25 products); weave a sign of respite I:
    4 ticks, sequence 21248 + spot 4249 (INFERRED - confirm it is the transmute flourish). Boons now take 10 ticks (6 s), other weaves
    the wiki's 3-4.
11. **Memory strands**: `;;item 39486 50`, option 3 (add to pouch): the currency pouch shows the new balance at once (varbit 34807),
    not only after reopening it.
12. **Music**: `;;tele 2207 9102` plays "Hall of Memories"; inside a Guthixian Cache "Invaders Must Die II"; `;;tele 4279 6319` "The
    Elder Halls".
13. **Willow**: pet rolls per 3-tick harvest action (was 4).
