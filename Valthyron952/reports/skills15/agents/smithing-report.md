# Smithing - SKILLS15 report (agent "smithing", 4-5 Oct 2026)

Branch `b/smithing` in `temp/skills15/wt/smithing` (base master 58a416f; 10 commits 3006251..8b0dbce, `git log master..b/smithing`:
3006251, 415e2a3, be95c16, 0814721, 0706d88, dcbe8aa, a044592, 93ad997, ba29031 (Skills11Acceptance ticks the WorldTasksManager for
the pour), 8b0dbce (dart tip levels pinned, fix round 5 Oct)). **Final HEAD: 8b0dbce**, worktree clean.
Audit: `temp/skills15/status/smithing-audit.md` (sections 1-7 + backlog check, "fixed" column filled). Probes: `temp/skills15/probes/smithing/`
(SmithSpecialDump.java + special-dump*.txt = cache production params of every special row; SmithStations.java + anvils.tsv + bf.tsv = map
scan of anvils/forges and the Blast Furnace; objparams.py; StoveForms.java = stove/dispenser models, recolours and loc animations;
MusicRegions.java = regional-list music names; SmeltCount.java = smelting roster size) and `temp/skills15/probes/SkillFx.java` (frame
sounds). Wiki pages in the shared cache `temp/skills15/wiki/` (fetched 4-5 Oct 2026): Smithing, Pay-to-play Smithing training, Heat,
Blast Furnace, Transcript:Blast Furnace Foreman, Have a Blast, Artisans' Workshop, Artisans' Workshop Reward Shop (+ stock template),
Ceremonial sword, Transcript:Egil, Transcript:Lige Tonweight, Work on Your Artisan (I/II), Orthen furnace core, Furnace Core, Amulet of
the expert, Dragon platebody, Barbarian anvil, Tri-Anvil, Fremennik Anvil, Kethsian anvil, the special-product item pages.

## 1. What changed (item -> before -> after -> evidence -> test)

| item | before | after | evidence (wiki page / section / quote; cache ids + grade) | test |
|---|---|---|---|---|
| Ordinary anvils under other names | Tri-Anvil 22725, Fremennik Anvil 113271, Kethsian anvil 112739 and the Fremennik 113272 / Kethsian 112740 / Barbarian 113270 forges did nothing (`stationKind` accepted only the names "Anvil"/"Burial Anvil") | all six are ordinary stations | Tri-Anvil: "functionally identical to a standard anvil"; Fremennik Anvil: "nearly functionally identical to standard anvils"; loc defs carry Smith + Open smithing interface and no station param 7803; client script 7163 tables list them (CACHE-PROVEN by name, dumps/objects.txt) | Skills15Acceptance (real Tri-Anvil dagger project) |
| Barbarian anvil 113269 (param 7803 = 2) | not a station | makes spears and hastae only | Barbarian anvil: "No other item can be smithed on this type of anvil"; Bronze spear infobox "barbarian anvil"; gates Tai Bwo Wannai Trio + Barbarian Smithing as one open predicate | Skills15Acceptance |
| Dragonkin anvil 40200 (7803 = 4, Ancient Cavern) | not a station | dragon platebody 14479 (90, 2,000 XP, 4 parts + blast fusion hammer 14478), pickaxe of earth and song, hatchet of ember and glade | Dragon platebody: Dragonkin anvil, blast fusion hammer "1,000,000 coins" from the Foreman, While Guthix Sleeps (open predicate); cache production params 2645/2697/2655.. | CoreAcceptance ("Dragon Forge") |
| Special products shown by interface 37 but refused ("not available at this station yet") | 43 roster rows missing | roster gate 7 rows from `smithing-recipes-skills15-950.json` (43 rows, cache params): dart tips 819-824, blurite sword/off-hand/limbs/bolts (unf), obsidian armour x9 (26124-26140), tuned bane x12 (45321-45398), spears/hastae x12 | Bronze dart tip: "15 Smithing experience, requiring 100 progress ... yielding 50" (The Tourist Trap); Blurite sword: "smithing one blurite bar, granting 40" (The Knight's Sword); Obsidian platebody: "smithing five obsidian bars, requiring 80 Smithing" (The Brink of Extinction); Abyssal bane 2h sword: "bane two hand sword + 4 and two abyssal whips to an anvil" 8,000 XP; Heat: non-core materials take no material bonus ("any core metal item (but not masterwork)"; "Tuned bane swords and shields are not affected") | Skills15Acceptance 141 checks (every row made on an encrypted session; XP/progress/inputs vs cache) |
| Instant anvil rows | missing | godsword blade 11690 (80, 100 XP), dragon sq shield 1187 (60, 75 XP), dragonfire shield/ward/deflector/shroud (90, 2,000 XP), arcane/divine/elysian/spectral spirit shields (85, 1,800 XP), malevolent helm/cuirass/greaves (91/93/92) with each infobox's tick count | item infoboxes (anvil, ticks 2/5/8/6); cache params; ids verified by name | Skills15Acceptance |
| Blurite / obsidian bars | not smeltable | two smelting rows (cache params; 23 smelting recipes) | Smithing "Smelting bars"; cache 2645/2697 | SmeltingAcceptance (17+4+2), ThirdPass constant 23 (probe SmeltCount: 23) |
| Blast Furnace team play | one furnace per player (another player's pedals/pump did nothing) | shared machinery (`Shared FURNACE`: coke, temperature, workers); anyone pedalling moves everyone's belt ore; green pours every pot; other recent workers get 1 Smithing XP per bar | Blast Furnace "Experience": "1 xp/bar loaded (by any other person)"; Foreman: "everyone working the furnace will get a bit of experience at smithing whenever anyone smelts ore in it"; "The Blast Furnace is more efficient when used by a team" | BfAcceptance (two real native players, encrypted) |
| Pedalling run energy | none | drain floor((99 - Agility) / 20)% per cycle (APPROX) | "Pedalling drains run energy for those with lower Agility levels" | BfAcceptance (3% at 30, 0 at 99) |
| Dispenser varbit 3622 and Bar Stock counts | legacy `VarsManager.setVarBit` (id-map dependent, not on the native wire) | native VARBIT_LARGE frames for 3622 (0 empty / 1 pouring / 2 hot / 3 cool) and 3629-3632 | cache multiloc 9092 -> 9093 Search / 9094 pouring / 9095 Cool / 9096 Take (varbit 3622, CACHE-PROVEN); interface 28 script 2041 reads varbits 3629-3632 | BfAcceptance (decoded VARBIT frames) |
| Dispenser pouring | smelt went straight to hot | varbit 3622 = 1 (form 9094, the loc's own animation 2440, 14 frames) for 3 ticks (APPROX), then hot | cache: 9094 "Bar dispenser" objectAnimation [2440] (StoveForms; CACHE-PROVEN); wiki: "The molten metal pours into the bar dispenser" step | BfAcceptance, Skills11Acceptance (changed pin) |
| Dispenser "Take" | chat text "The bar dispenser holds: ..." | interface 28 "Blast Furnace Bar Stock" (Take 1 / Take All) | cache interface 28 (components 0-13, 21 Close; script 2041) | BfAcceptance (IF_OPENSUB 1477/28, Take All gives the bars, counts reset on the wire) |
| Temperature gauge "Read" | chat text | interface 30 with the low-fuel indicator (model 2) / broken-pipe indicator (model 3) + the chat reading | cache interface 30; wiki "The gauge will also indicate when the stove needs more coke or if a part has broken" | BfAcceptance (IF_SETHIDE frames) |
| Blast Furnace Foreman | two-line chat menu | Transcript conversation (native dialogue pages): plan interface 29 with the blinking crosses, "Pay 2,500 coins" from the money pouch (1,250 with charos (a)), blast fusion hammer 1,000,000 and trade-in | Transcript:Blast Furnace Foreman ("Diagram of the Blast Furnace Plan appears, and the cross beside the stove blinks"); Blast Furnace "2,500 coins ... 10 minutes"; Dragon platebody / Foreman "Stock" | BfAcceptance |
| Stove grate colour | the map's 9085 never changed | world-shared loc 9085 / 9086 / 9087 by coke (0-2 / 3-11 / 12+), spawned over the map object (LOC_ADD_CHANGE to every scene), a click naming a stale form still reaches the stove | Blast Furnace "Stove": "The colour of the grate on top of the stove indicates the amount of coke" Cold 0-2 / Warm 3-11 / Hot 12+; "until the colour of the three lines on top of the stove is red"; cache: the three "Stove|Refuel" locs share model 9049, 9085 recolours 5958 -> 7975 (dark), 9086 base orange, 9087 -> 3005 (red) - CACHE-PROVEN order | BfAcceptance (objects view publishes objectAdd 9087, 9086, restore 9085; stale 9087 click routes) |
| Stove burns coke | only while pumping | one spadeful per 5 ticks whether pumped or not (APPROX rate), WorldTask until empty | Blast Furnace "Stove": "constantly burns through them whether the pumps are being operated or not" | BfAcceptance (burns down during pumping and with nobody pumping) |
| Blast Furnace music | none (regional list has no name for square 7757) | "Have a Blast" (325) via `Native950RegionMusicCatalog` | Blast Furnace infobox `music = Have a Blast`; track page "This track unlocks during Blast Furnace." (number 325; music-ui-950.tsv row 325) | BfAcceptance (catalogue lookup 7757) |
| Artisans' Workshop reward shop rows | 9 of 22 rows functional; Ceremonial Swordsmith I-V, Sword Orders, Polishing Kit, Golden/Royale/Restocking Cannon, Necturion/Invictum/Aetherium shown locked, no backend | all 22 rows purchasable on the native 1594 shop; unlock flags on tag 325 | Reward Shop stock template (30% per Swordsmith tier, 100% Sword Orders, 1% Polishing Kit 35023, 50/100/100% cannons, 100% outfits) | WorkshopAcceptance 35 checks |
| Egil | only "Rewards" handled | Transcript:Egil conversation: welcome, ceremonial sword explanation, "Can you rate my sword?", "Can I change my cannon?" (cannon exchange), luminite injector, rewards | Transcript:Egil | WorkshopAcceptance |
| Ceremonial swords D&D | none | Lige Tonweight 8936 appears after a workshop product (chance scales with progress, +10% Sword Orders), one design 20559-20564 at a time, interface 1074 with the cache dent sprites (script 1093), Hard/Medium/Soft/Careful hits, cooldown, shatter unless a polishing kit, Egil's rating XP (+20% perfect, +1%/tier, +20% Brooch of the Gods), one-off 5,000 / 15,000 XP, outfit piece 1/100 (1/25 perfect), perfect iron..rune sword offer | Ceremonial sword ("Whenever the player finishes smithing any item in the workshop ... there is a chance for Lige Tonweight to appear"; hit table Hard 0-5 / Medium 0-3 / Soft 0-2 / Careful 1; "A dent larger than 8 for the tip of the sword or 6 for the rest of the sword shatters the sword"); Transcript:Lige Tonweight; training page "+20% experience from smithing ceremonial swords" | WorkshopAcceptance (encrypted interface 1074 input) |
| Work on Your Artisan I / II | not tracked | achievements 2875 (16 rewards) / 2876 (3 outfits) through `Native950AchievementSources` | achievement pages | WorkshopAcceptance |
| Orthen furnace core: Superheat Form | drained prayer | drains no prayer while the core 50806 is worn | Orthen furnace core "Smithing": Superheat Form "does not drain prayer points" | CoreAcceptance |
| Orthen furnace core: Breakdown | nothing | Furnace Core buff (struct 44878) +5% Smithing XP for 5 minutes, refreshed by the next Breakdown | Furnace Core: "If the Breakdown perk activates, the player gains the Furnace Core status effect ... lasts for 5 minutes" | CoreAcceptance |
| Amulet of the expert 59233 / 59235 | nothing | +20% burial progress (floored, before Tinker's doubling), one charge per action, 250 charges, used form after the first charge | Amulet of the expert: "consume one charge per action and grant 20% extra progress (rounded down)"; "When new, the amulet has 250 charges" | CoreAcceptance |
| Smithing acceptance counters | pinned to the old roster | +43 rows (Smithing/Armour/Skills11/Skills11P2), +2 smelting rows (Smelting, ThirdPass 21 -> 23), tag-147 validation bit moved to 19 (bits 7-18 are reward unlocks now) | - | re-run PASS |
| Dart tip levels 819-824 (fix round, verifier's spot-check) | json rows 1/10/20/30/40/50 from cache param 2645, undocumented against the item pages' "skill1lvl = 20" | unchanged values, now pinned: wiki "Dart tip" table = cache 2645 (see section 11 for the contradiction and the decision); code comment in `Native950SmithingSkills15.questFor` | Dart tip "Smithing Level" column: Bronze 1, Iron 10, Steel 20, Mithril 30, Adamant 40, Rune 50; The Tourist Trap requirements "{{Skillreq|Smithing|20}}"; cache 2645 = 1/10/20/30/40/50 (probes/smithing/special-dump2.txt, CACHE-PROVEN by name) | Skills15Acceptance +6 checks "Dart tip <id> level <n> (wiki Dart tip table = cache param 2645)" (141 -> 147) |

## 2. Audited and found AUTHENTIC (no change)
Smelting levels/XP/inputs for the 14 core bars (cache params = wiki), smelting speed 5/4/3 ticks and Superheat Form -1, double bar
10% + modified helmet + Varrock armour, ring of forging, smelting gauntlets + metal bank, heat cap 300+3S+3F and the material bonus,
reheat 6/4/2 ticks, extra base progress per metal, upgrade tiers 80-160% and burial half progress / +5% sets, temporary boosts, armour
spikes 500/700 XP and the 2-tick 8-enemy cadence (`Native950SmithingSpikes.Burst`), Superheat Item 33% in 2 ticks, autoheater 30% /
advanced 60%, cape perk, Smithy pet, urns, blacksmith's outfit, brawling gloves, juju, crystal hammer, scroll of efficiency, Varrock
armour, Rapid/Tinker/Careless/Fortune/Breakdown, the masterwork chain (23 rows), interface 37 forge UI + heat/progress hit bars, anvil
seq 22143 (frame sounds 3190/12 on frames 8 and 20), reheat 24976 (526/525/527), smelt 32626 (35812/140) - all CACHE-PROVEN with
archives present (audit section 7). Respect 1%/10k XP, burst pipes, Falador shield, the 9 original reward rows.

## 3. APPROX rows (wiki silent), each marked `APPROX` in code
Blast Furnace (`Native950BlastFurnace`): the gauge only moves while pumped (+10/+6/+3 per tick on hot/warm/cold, green 60, red 80 on
0-100), full cooling when pumping stops, one 3-tick pedal cycle, coke burn 1 spadeful / 5 ticks (wiki: constant, rate silent), pouring
form 3 ticks, worker window 1 minute, break chances 2% per pedal cycle / 1% per pump tick (wiki "occasionally"), pedal run-energy drain
floor((99 - Agility) / 20)%, the unpublished chat texts (breaks, repairs, "You cool the bars down.", Ordan's lines), the Foreman's fee
lines with the charos discount (Transcript silent). Artisans' Workshop (`Native950SmithingWorkshop`, `...Skills15Swords`): pipe burst 1/23%
per pipe, mend 4 ticks halved by Quick repairs, 20% mend chance, the respect-spend text, ceremonial order chance (one design per 50,000
progress on average, +10% with Sword Orders), pattern shapes and cooldowns I-V (within the wiki's 22-39), sword XP 20 x level x (1 + 0.1 x
(pattern - 1)) (bronze half), typical-hit chance 50% at 1 rising to 100% at 99, scoring beyond the published table, Lige waits one minute,
Egil's missing transcript lines. Orthen core (`...Skills15Core`): the core only has to be worn while the curse is active (wiki: equipped
before activating); at 0 charges the amulet is removed with a message. Special rows (`...Skills15`): the tick counts of the two
Dragonkin tool rows where the infobox is silent (2 and 6).

## 4. LIMIT rows (not built, with reason)
| item | reason |
|---|---|
| Temperature gauge needle (interface 30 model 4) | no var/script drives the dial in this cache; it needs a model animation packet the 950 protocol has not derived - the reading stays a chat line |
| Artisans' Workshop music "Metalwork" (949) | the music catalogue is per 64x64 square; 12084 is Falador east ("Fanfare", incl. the east bank) |
| Necturion / Invictum / Aetherium outfit display | wardrobe override display not native (unlock flags are) |
| Respect enhancer | no native Motherlode Maw enhancer charge store (Wythien) |
| Ceremonial sword tutorial | retail plays an instanced tutorial; its text boxes are shown as message pages |
| Augmented tool inputs for the Dragonkin tool rows | plain imcando/crystal tools only |

## 5. Shared-file insertions (all marked `// SKILLS15 smithing`, one line each)
| file | insertion |
|---|---|
| `Native950FeatureState` | tag 325 validation (`Native950SmithingSkills15Swords.validSaved`) |
| `Native950AchievementSources` | smithing sync also runs `Native950SmithingSkills15.achievements(p)` (Work on Your Artisan I/II) |
| `Native950InventionSkillDevices` | Breakdown hook -> `Native950SmithingSkills15Core.breakdown(p)` (Furnace Core buff) |
| `Native950PrayerForms.freeDrain` | Superheat Form free with the Orthen furnace core worn |
| `Native950RegionMusicCatalog.lookup` | `Native950BlastFurnace.areaMusic(regionId)` -> "Have a Blast" for square 7757 |
| `Native950ProductionThirdPassAcceptance` | smelting roster constant 21 -> 23 (+ blurite/obsidian) |
New save tag: 325 (ceremonial sword orders / one-off bonuses / reward unlock flags). Module id 201 unused. Merge note: the music
catalogue line sits next to mining's and fishing's insertions (union; keep all three); FeatureState/AchievementSources lines are
additive.

## 6. Tests added / changed and results
- NEW `Native950SmithingSkills15Acceptance` (147 checks, 44 encrypted inputs; 141 + the 6 dart-tip level pins of the fix round),
  `Native950SmithingSkills15BfAcceptance` (27 checks, 23 inputs, two real players; stove forms via a `Native950ObjectsView` comparing
  exact `objectAdd` frames), `Native950SmithingSkills15WorkshopAcceptance` (35 checks, 64 inputs), `Native950SmithingSkills15CoreAcceptance`
  (19 checks). All PASS on `out/smithing-full` built from 8b0dbce (section 9).
- CHANGED: `Native950SmithingAcceptance`, `Native950SmithingArmourAcceptance`, `Native950SmithingSkills11Acceptance`,
  `Native950SmithingSkills11P2Acceptance`, `Native950SmeltingAcceptance` (roster/smelting counters), `Native950ProductionThirdPassAcceptance`
  (23), `Native950SmithingSkills11P2Acceptance` tag-147 validation byte (bit 19 instead of 11; bits 7-18 are now reward unlocks),
  `Native950SmithingSkills11Acceptance` expects the dispenser's pouring form before the hot form (the old instant-HOT pin skipped the
  cache's form 9094; wiki Blast Furnace "The molten metal pours into the bar dispenser").
- Negative control (final, fix round; `out/smithing-neg.txt`, per-program logs `out/smithing-logs/neg-<Class>.log`, javac log
  `out/smithing-logs/neg-javac-8b0dbce.log`): the four NEW acceptance sources compiled alone against `out/base` (master 58a416f) with
  `-cp out/base;wt/smithing/resources;$Q_CP`: javac exit 1, 83 errors (Skills15Acceptance 10, BfAcceptance 23, CoreAcceptance 9,
  WorkshopAcceptance 41 - branch-only classes `Native950SmithingSkills15`/`Swords`/`Ui`/`Core`/`Foreman` and branch-only members
  `Native950BlastFurnace.FURNACE/pedalDrain/POUR_TICKS/BURN_TICKS/stoveForm`, `Native950SmithingWorkshop.SWORD_POLISHING_KIT/GOLDEN_CANNON/
  ROYALE_CANNON`). So the classes built at 8b0dbce (`out/smithing-full`) were placed over `out/base` (`Q_OUT=smithing-neg q_run smithing`,
  every other class master's) and each program FAILS on master, exit 1, first failing check: Skills15Acceptance "Roster 928 + 43 SKILLS15
  rows"; BfAcceptance "B's pedalling moves A's ore into the pot (shared belt)"; WorkshopAcceptance "Pending reward 7"; CoreAcceptance
  "Orthen furnace core: Superheat Form drains no prayer". (The 6 dart-tip pins sit after the roster check, so on master they are never
  reached; their values are unchanged behaviour, see section 11.)
- Acceptance batch 1 (classes at a044592, `out/gate-smithing`, 93 programs: every Native950Smithing*/Smelting/ForgeUi acceptance,
  Native950ProductionAcceptance, Native950SkillingAcceptance, Native950SkillGuideAcceptance, Native950ProductionThirdPassAcceptance,
  Native950GraceAcceptance, Native950GraceSafetyAcceptance, Native950PrayerSkills11P2Acceptance, all 26 Native950Invention*Acceptance,
  the 39 Native950Achievement*Acceptance programs that reference AchievementSources/Smithing/Artisan): `cmp_known` PASS=81 NOW-PASS=1
  (IceIcy, the documented load-flaky one) KNOWN=10 (same first errors: Hammer, ThirdPass "Expected369 ... got 383", Grace
  NoSuchFileException, Invention Archaeology/MachineUi/Placement/Routing, Achievement AminishiMinis/DesertCombat/Sprite...) NEW-FAIL=1 =
  Native950SmithingSkills11Acceptance (the instant-HOT pin, fixed in 93ad997 and PASS on the side build).
- JUnit (`junit-gate.sh`, final run on HEAD 8b0dbce: `out/gate-smithing-junit-final2/junit.log`, 435 suites): 3,777 run, 6 failures =
  the baseline exactly (Native950CityPopulationsTest theHybridTakeoverReplacesOnlyTheIdentitiesTheTablesName +
  theAuthoredCeilingHoldsTheWholeCorpus; modern947.Native950BindingsTest m3SlotsInterfacesAndVarsAreBoundExactlyAsTheEvidenceStates,
  resolverPassesKnownIdsAndCountsEveryAbsentOne, unverifiedPacketMarksTheOpUnavailableInsteadOfInventingAnOpcode,
  tableLoadsFromTheClasspathAndEveryLookupResolves). The earlier run at 93ad997 (`out/gate-smithing-junit-final`) had the same numbers.
  The branch adds no JUnit suites.
- `q_check_eol smithing`: 0 rewritten files.

## 7. What still differs from the wiki and why (not done)
- Forge phoenix (NPC 27297) while smithing with the Orthen furnace core: spawn rate wiki-silent; belongs with Firemaking's fire-spirit
  family (REQUEST).
- Respect enhancer (LIMIT above); Metalwork music (LIMIT); gauge needle (LIMIT).
- Smithing rows not built: Masterwork Spear of Annihilation (prepared + final), Orthen furnace core recipe, pickaxe of life and death,
  Tagga's corehammer, the Havensilver line, meteorite cannonball (cache rows exist; lower player impact, out of time).
- Switching an existing dragonfire shield/ward/deflector/shroud between styles at the Dragonkin anvil (the four fresh rows exist).
- Augmented imcando/crystal tool inputs for the two Dragonkin tool rows.
- Masterwork custom-fit / spiked / repair were not re-verified this pass (trim is done since skills11p2).

## 8. Live-check list (dev commands)
- Blast Furnace: `;;tele 1942 4966` (plane 0). `;;item 451 5` (runite ore), `;;item 952 6` (spades), `;;item 1925` (bucket),
  `;;level 13 99`. Put-ore-on the belt, Pedal, Collect coke, Refuel: the grate turns orange after 3 spadefuls and red after 12 and
  cools back on its own (1 spadeful / 3 s); Operate the pump: the dispenser pours (animated form) then shows the hot bars; Cool with
  the bucket of water (Fill at the sink), Take opens Bar Stock (interface 28); Read the gauge (interface 30); music "Have a Blast".
  Bring a second account to see 1 XP per bar for the helper.
- Foreman (NPC 2553 beside the furnace): Talk to - plan diagram (interface 29), fee below 60 Smithing (`;;level 13 55`), blast fusion
  hammer for 1,000,000 (`;;item 995 1000000`), use the hammer on him to sell it back.
- Artisans' Workshop: `;;nxt artisans` (3055,3340). Smith burial items until Lige Tonweight appears; Talk to him for a design, Smith at
  an anvil opens the Ceremonial Sword interface 1074; Egil "Can you rate my sword?" / "Can I change my cannon?" / Rewards (all 22 rows).
- Special products: `;;nxt smithing` (Lumbridge) - dart tips, blurite (`;;item 9381`), godsword blade (`;;item 11710 3`), dragon sq
  (`;;item 2366` + `;;item 2368`), spirit shields, malevolent; Barbarian anvil (2585,3475 area, Otto's) for spears; Ancient Cavern
  Dragonkin anvil (1750,5286,1) for the dragon platebody with `;;item 14478` and the four parts 14472-14478.
- Orthen core: `;;item 50806`, wear it, Superheat Form drains nothing; Breakdown perk on the hammer grants the Furnace Core buff
  (buff bar 44878). Amulet of the expert `;;item 59233` on burial smithing (+20% progress, charges on the tooltip).

## 9. Gate numbers (final)
- Final acceptance batch (fix round, classes `out/smithing-full` built from HEAD 8b0dbce, label `smithing-final2`, logs
  `out/gate-smithing-final2/`, summary `out/gate-smithing-final2.summary`, the 93 programs of `out/gate-smithing.classes.txt`): gate.sh
  "83 passed, 10 failed of 93"; `cmp_known.py` against `out/known-failing-acceptances.txt`: **PASS=82 NOW-PASS=1 KNOWN=10 KNOWN-DIFF=0
  NEW-FAIL=0 MISSING=0**. Every smithing acceptance PASS (ForgeUi, Smelting, Smithing, Armour, Bow, BowEssence, ItemVariables, Lifecycle,
  Outfit, Protean, Skills11, Skills11P2, Skills15 147, Skills15Bf 27, Skills15Core 19, Skills15Workshop 35, WorkshopEffects, WorkshopForms,
  WorkshopUi) plus Native950ProductionAcceptance, Native950SkillingAcceptance, Native950SkillGuideAcceptance, GraceSafety,
  PrayerSkills11P2, 22 of 26 Invention programs and 38 of 39 Achievement programs. NOW-PASS: Native950AchievementIceIcyAcceptance (the
  documented load-flaky one). KNOWN (first error identical to the known list): Native950SmithingHammerAcceptance "AssertionError: native
  hammer augmentation chooser opens" (after the engine's "[Valthyron952] Write of sendConfig failed ... ClosedChannelException" line);
  Native950ProductionThirdPassAcceptance "AssertionError: Expected369 non-Herblore ordinary recipes, got 383" (master's stale
  ordinary-recipe counter; the smelting counter this branch bumped 21 -> 23 is reached only after it); Native950GraceAcceptance
  "java.nio.file.NoSuchFileException: build\grace-save-<random>" (same as master); Native950InventionArchaeologyAcceptance "Cannot provide
  30008x1"; Native950InventionMachineUiAcceptance "Bounds maintenance does not rebuild rows, reset detail/scroll state or remount
  interfaces"; Native950InventionPlacementAcceptance "Population is not idempotent"; Native950InventionRoutingAcceptance "Encrypted level1
  excavation did not produce damaged artefact"; Native950AchievementAminishiMinisAcceptance "FAIL after 0";
  Native950AchievementDesertCombatAcceptance "java.lang.ArrayIndexOutOfBoundsException: 1"; Native950AchievementReefSpecialsAcceptance
  "FAIL after 0". (The earlier `out/gate-smithing-final` batch at 93ad997 had one real failure, Skills11Acceptance "The pour ..." - its
  fixture did not tick the WorldTasksManager for the pour - fixed in ba29031; PASS in final2.)
- q_compile_full smithing on HEAD 8b0dbce: exit 0 (`out/smithing-logs/compile-full-8b0dbce.log`, 2 javac warnings from master's
  Native950QWolfWhistleAcceptance Unsafe use).
- Negative control run (`out/smithing-neg.txt`, classes 8b0dbce over master 58a416f): 4 of 4 FAIL on master, exit 1 - Skills15Acceptance
  "Roster 928 + 43 SKILLS15 rows"; BfAcceptance "B's pedalling moves A's ore into the pot (shared belt)"; WorkshopAcceptance "Pending reward
  7"; CoreAcceptance "Orthen furnace core: Superheat Form drains no prayer" (javac against master: 83 errors, section 6).
- JUnit final: 3,777 / 6 baseline (above). EOL: 0.

## 10. REQUESTS to other agents
- firemaking: the Furnace Core buff is shared - call `Native950SmithingSkills15Core.grant(p)` on Pyromaniac (Orthen core worn) and add
  5% Firemaking XP while `Native950SmithingSkills15Core.active(p)`; forge phoenix spawns (NPC 27297) belong with the fire spirits.
- fletching / runecrafting / crafting: amulet of the expert charges are the item's charges (59233 new = 250, 59235 used); reuse
  `Native950SmithingSkills15Core.amulet/charges` for martial / ascended / adorned progress.

## 11. Wiki contradiction: dart tip Smithing levels (fix round, 5 Oct 2026)
The verifier's spot-check: json row Bronze dart tip 819 has level 1 (cache param 2645 = 1; Iron 820 = 10) while the item page says
20. The wiki pages contradict each other (all fetched 5 Oct 2026 into `temp/skills15/wiki/`):
- `Dart tip` (overview table, column "[[Smithing]] Level"): Bronze **1**, Iron **10**, Steel 20, Mithril 30, Adamant 40, Rune 50 -
  identical to cache param 2645 of items 819-824 (`probes/smithing/special-dump2.txt` lines 23-28: `2645=1`, `2645=10`, `2645=20`,
  `2645=30`, `2645=40`, `2645=50`).
- `Bronze dart tip` Infobox Recipe `skill1lvl = 20`, prose "'''Bronze dart tips''' are made from a [[bronze bar]] at level 20
  [[Smithing]]"; `Iron dart tip` `skill1lvl = 20`, "made with one [[iron bar]] at level 20 [[Smithing]]"; `Steel dart tip`
  `skill1lvl = 20`; Mithril 30 / Adamant 40 / Rune 50 (these four agree with the table).
- The 20 on the bronze and iron pages is The Tourist Trap's own requirement (`The Tourist Trap` infobox requirements:
  `{{Skillreq|Smithing|20}}`, `{{Skillreq|Fletching|10}}`; `Dart tip`: "They can only be smithed after completing [[The Tourist Trap]]
  quest") folded into the recipe level. The `Smithing` skill page has no dart tip table.
Decision (brief: the Smithing page / Dart tip table value wins when pages contradict): the rows keep **1 / 10 / 20 / 30 / 40 / 50** (=
cache 2645); the quest gate `Native950SmithingSkills15.questFor` (one predicate, enforced once The Tourist Trap is native) carries the
effective 20. No json change; the decision is in a code comment above `questFor` and pinned by 6 new checks in
`Native950SmithingSkills15Acceptance.roster()` ("Dart tip 819 level 1 (wiki Dart tip table = cache param 2645)" ... 824 level 50), which
compare both the loaded row and the live cache param. Live check: `;;level 13 1`, `;;item 2349 1`, `;;item 2347 1`, Smith at an anvil:
Bronze dart tip is makeable at level 1 (quest not native: open); `;;level 13 9` leaves Iron dart tip (10) greyed in interface 37.
