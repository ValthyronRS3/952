# Woodcutting - SKILLS15 report (agent "woodcutting", 4-5 Oct 2026)

Branch `b/woodcutting` (worktree `temp/skills15/wt/woodcutting`, master 58a416f merged). Commits f7c415d, d96b71d, 57c885d,
898f4eb, 6d9c7eb, de400db, 42c0f1f, 815a6da (WIP checkpoint at the coordinator's pause), 724836d (Grove elder, final HEAD).
Audit: `status/woodcutting-audit.md`. Wiki pages: shared cache `temp/skills15/wiki/` (fetched 4-5 Oct 2026). Cache: 950.1 /
OpenRS2 2721; every new id pinned (SHA-256) in `resources/native950/woodcutting-fourthpass-950.properties` and checked by name.

New code: `Native950WoodcuttingSkills15` (texts, drops, nests, multilocs, gates, Blisterwood), `...Skills15Eternal`
(Perfect Cuts, Lumberjack's Intuition, sharpening stone, enchanted nests), `...Skills15Bloodwood`, `...Skills15Idols`,
`Native950BSysWoodcutting` (sys module 205), data `woodcutting-skills15-{drops,nests,eternal}-950.tsv`, tools
`Native950WoodcuttingSkills15{LocScan,ItemProbe,FxScan,BuffProbe}.java`. Save tags used: 345 (Imcando nest sequence),
346 (sharpening stone expiry), 347 (bloodwood felled timers).

## 1. Changes (before -> after, evidence, ids + grade, test)

| Item | Before | After | Evidence (wiki page / section / quote) | Ids, grade | Test |
|---|---|---|---|---|---|
| Swing line | "You swing your hatchet at the tree..." | "You swing your hatchet at the tree." | Transcript:Teak "Beginning to chop" | - | S15 stage1 |
| Level gate | chat "You need a woodcutting level of N to chop down this tree." | chat "You need Woodcutting level N." + warning pop-up | Transcript:Eternal magic tree "Chop down": "You need Woodcutting level 100." + Pop-up warning | CS1211 compact pop-up (CACHE-PROVEN, gathering-popups pins) | S15 stage1 |
| Full backpack | "Inventory full. To make more room..." chop continued until next attempt | player stops; "Your backpack is too full to hold anything more." + warning pop-up | same transcript "Running out of backpack space" | CS1211 | S15 stage1 |
| Achey tree | fell 96/256 (`approxFell`) | falls after its one log | Woodcutting "General overview": "Achey trees only provide one log per tree" | - | S15 stage1 |
| Blessed hatchet | power 420 (mithril, param 485) | effective power 100 (param kept, 10th tsv column) | Woodcutting "Mechanics" notes: "The blessed hatchet is equivalent to a bronze hatchet"; Hatchets: "Cutting power" 1 | 10491 | S15 stage2, TablesTest |
| Equal-power hatchets | belt bronze shadowed carried army axe/blessed | wielded > backpack > belt on ties | Woodcutting update history 19 May 2009: "try to use the axe/pickaxe you're currently wielding" | - | S15 stage2 |
| Hawthorn's hatchet, sacred/volatile clay hatchets | absent | rows: 100/1300 (+20 at 106), 50/630 | Hatchets "Augmentable"; Module:SkillUtils/HatchetData | 63871 (+augmented 63873 pinned for Invention), 14108/29663/14100/29655; seqs 38233/12338/12324/12325 CACHE-PROVEN (param 8827) | TablesTest |
| Unrouted placed trees | 215 of 502 choppable map locs routed | +54 locs: Havenhythe oaks (10 ids, 48 placements), achey 29088/29089, jungle trees 2887/2889/2890/4818/4820 (no army axe), "Dead tree covered in snow" 42893, Grove children | Oak/Jungle Tree/Dead tree covered in snow pages; Woodcutting Mechanics "jungle trees ... equivalent to the normal tree"; Jungle Tree "A dwarven army axe cannot be used" | LocScan output | S15 stage3 |
| Woodcutters' Grove trees | multiloc parents 125502-125533, 61190-61193 unchoppable | the child the player's own varbit shows is chopped (tree/oak/willow/yew/ivy by Grove tier) | Template:Grove tiers | varbits 52991/52992/40098-40101 CACHE-PROVEN (loc defs) | S15 stage4 |
| Fenmoor (Havenhythe Part II, 28 Sep 2026) | absent | Chima moss 62 / 86 XP (item 63892, not a wood box item), Chimera tree 72 / 195 XP (7 log types), Fenn ivy 103 / 410 XP; gate Heralds of Crimson (partial) | Chima moss (scenery), Chimera tree, Fenn ivy infoboxes/"Woodcutting info"; Fenmoor "Partial completion of Heralds of Crimson is required" | 140888-140892, 141152-141159 | S15 stage3 |
| Blisterwood Tree | absent | multiloc 61321 -> 61325 (varbit 11039: 0 unhealthy, 1 healthy, 2 repairing); 76 / 265 XP, chance 4, fell 64, 21 s repair, no nests; gate The Branches of Darkmeyer (not native: ungated) | Blisterwood Tree: "requires level 76 Woodcutting and gives 265 Woodcutting experience", "time = 21 seconds", "Bird nests are not dropped" | 61321/61324/61325, item 21600 | S15 stage8 |
| Bloodwood trees | absent | nine per-player multilocs (70001-70006, 94314, 114334, 141107), 85 / 320 XP, chance 12, 25% fell, six-hour regrowth (tag 347), per-tree requirement predicate, logs crumble away from the tree | Bloodwood tree: "each log gained having a 25% chance to fell the tree", "six hour waiting period", "instanced for the player"; Bloodwood logs crumble line | varbits 1701-1706/25865/45318/62012 | S15 stage9 |
| Overgrown idols | absent | Karamja + Anachronia groups: vines 5/10/15 cuts, idol 25 (inner ring first), 315 XP each, cleared form 111308/114103 for 2:24, one of five buffs (5 or 15 min) | Overgrown idol "Boosts"; buff pages 40032-40036 | buff structs CACHE-PROVEN by name (BuffProbe) | S15 stage10 |
| Branching crystal | absent | Tarddiad 98535, 80 / 160 XP, 1-2 crystal fragments, gate The Light Within | Branching crystal; TreeData | 98535/98536, 35442 | S15 stage3 |
| Woodcutters' Grove elder tree | the fort multiloc 125533 at 3377,3543 was not choppable (only the ten 87512-87530 parents on varp 3881 were elders) | at Grove tier 3 (fort varbit 52992 = 3) the full elder 125584 chops for 425 XP / elder logs 29556; the per-player five-minute window then shows form 4 (branchless 125585) for the ten-minute regrow and returns to 3; below tier 3 (varbit 0-2) not choppable; login form stays the fort's (`ElderTrees.refresh` skips it) | Elder tree lead: "players will obtain 425 experience per log"; "Locations" row loc Woodcutters' Grove, "Tier 3 of the Grove"; update history 19 June 2023 "Increased Woodcutting experience from 325 to 425."; "Hints and tips": "elder trees take five minutes to cut down and ten minutes to regrow" | 125533 (unnamed transform parent, configFileId 52992), 125584/125585 "Elder tree" (transforms[3]/[4]), varbit 52992 = varp 10897 bits 4-7 CACHE-PROVEN (loc defs + `Native950ConstructionFort.ELDER_TREE`) | S15 stage11, TablesTest (11 elders) |
| Sealed clue scrolls | none | per tree page table out of 30,000,000 (1/3,000 total), soft cap 25 per tier, skilling-clue setting | tree pages "Clue scrolls" (e.g. Yew easy 20/300000 ... master 20/30000000); Sealed clue scroll (easy): "Woodcutting (1/3,000)", "soft cap of 25" | 42006-42010 | S15 stage2 |
| Special teak/mahogany log | none | 2/100 instead of the log, transcript line | Teak/Mahogany "Special teak log|rarity=2/100"; Transcript:Teak | 15289/15290 | S15 stage2 |
| Wooden knot + army axe | none | 1/6 knot (+25 XP) on normal trees, +3 XP per normal/oak log | Wooden knot: "one in six chance", "25 experience ... 53 experience total"; Transcript:Dwarven army axe Inspect "+3 XP when ... woodcutting ... normal and oak logs" | 21343, 21340 | S15 stage2 (53 XP) |
| Splintering arrow tips | none | per tree rate/quantity with Sana's fyrtorch, multiplied by logs, none when burned | each tree page; Sana's fyrtorch "Arrow tips will not be rewarded if the logs are being immediately burned" | 52284 | S15 stage2 |
| Bird's nest messages | always "You find a bird's nest." | green line by destination: feet / backpack / bank / wood box | Template:Obtaining bird's nests | - | S15 stage5 |
| Tier 3 Grove nests | old table at every tier | Bird's nest+ (seeds/ring), wood spirit nests, eggs incl. raven, Imcando fragment nests in sequence (tag 345) | Module:Data/Bird's nest+ (7,379), Module:Data/Bird's nest+ (seeds)/(ring)/(wood spirits); nests loot table "Dropped in sequence" | 54872-54889, 11966 | S15 stage5 (encrypted Search) |
| Nest search lines | "You need a free backpack slot to search that nest." | "You don't have enough space in your inventory to do that.", "You have run out of nests to search.", enchanted "You open the bird's nest and find: N x Item", money tree seed line | Transcript:Enchanted bird's nest; Bird's nest (seeds) | - | S15 stage5/7 |
| Perfect Cuts | none | +5% base XP (100-108) / +10% (109-110), guaranteed log | Eternal magic tree "Perfect Cuts" | - | S15 stage7 (666.75) |
| Lumberjack's Intuition | none | leaves on a side the player is not using (3 tiles), 30 s buff from a leaf tile, 5/6% XP, 3/4% nests, 1/2% enchanted nests, guaranteed nest inside 9 s + line, first swing Perfect Cut, ends on another tree | Lumberjack's Intuition (Infobox Buff id 29054) | buff 29054 CACHE-PROVEN; leaves spot 8439 INFERRED | S15 stage7 (MAP_ANIM frames) |
| Sharpening stone | none | "Sharpen axe": +5% Perfect Cut, 20 min stacking to 60, warning dialogue at >= 40 min, saved (tag 346) | Sharpening stone; Transcript:Sharpening stone | 58257, buff 29049 CACHE-PROVEN | S15 stage7 (encrypted) |
| Enchanted bird's nest | none | drop line + contents table | Enchanted bird's nest; Module:Data/Enchanted bird's nest (1,178) | 58241 + 29 rewards pinned | S15 stage7 |
| Identify (eternal) | chat line | the transcript's pop-up (values #5FC707) | Transcript:Eternal magic tree "Identify" | CS1211 | S15 stage6 |
| Branch message | "You find a perfect eternal magic branch." | "You find an eternal magic tree branch." (green) | same transcript | - | S15 stage6 |
| Crystal tree Look at | "leans slightly towards" | "leans slightly toward" | Crystal tree | - | text |

## 2. APPROX rows (wiki silent)
- Creeping ivy chance/ratio = choking ivy's (7 / 1.85) (pre-existing); Fenn ivy and chima moss the same; chimera tree yew's (6 / 3.125); fell 32/256 for all three (`approxChance,approxFell` flags).
- Achey respawn 60-100 ticks (pre-existing); hollow bark 1/3 (pre-existing); base nest chance 1/256 per attempt (pre-existing).
- Chimera log type: uniform over the seven "Common" logs.
- Jungle tree respawn = normal tree's.
- Clue/tip quantity rows with an empty `quantity=` (dead tree, evergreen, dying, jungle, achey) use 1; Mahogany "6-4" read as 4-6.
- Tier 3 Grove: after all four Imcando nests the fragment band rerolls among the other tier 3 nests.
- Perfect Cut base chance 5%; leaves 1/50 attempts, visible 15 ticks; Intuition buff counted on the player's chop clock.
- Enchanted nest multi-quantity non-stackables are given noted.
- Bloodwood: logs crumble beyond 10 tiles ("generally just a few steps away"); regrowth is wall-clock (offline counts).
- Idols: vine success uses the idol's chance 4; an untouched group resets 5 min after its first vine; buff timer wall-clock, not saved.
- Branching crystal fell 32/256, respawn 22 ticks.

## 3. LIMIT rows
- Petrified root/bark/wood (Fenmoor 65/85/105): definitions exist (140837-140865) but NOT placed in the 2721 map (LocScan).
- Woodcutting cape and strung rabbit foot nest bonus: "unknown amount" (Template:Obtaining bird's nests).
- Oaken key / forgotten painting pieces (Havenhythe): no published rates.
- Eternal magic tree regeneration while unattended, the bar above the tree: rate unpublished / no loc head-bar route found.
- Skillchompas (1.01-1.05) need the Hunter consumable charge system; Imperial district reputation (acadia +10%) and Farming
  reputation (Manor Farm bloodwood) - no native reputation systems; the Manor Farm tree is ungated.
- Attuned bird's nests (hatchet of bloom and blight creation), bird whistle / imbued bird feed buffs, Lumberjack's courage use:
  the items drop from enchanted nests but their effects are not built.
- Havenhythe eternal magic trees 137002/137004/137006 (Heedi's sapling after The Lute of Love): not routed.
- Jade roots (two-stage chop + collect), cursed magic tree (Spirit Realm logs that transform), golden bamboo (instanced
  Uncharted Isles): not built this pass.
- Sounds: log-received, nest-landing and Lumberjack's Intuition sounds have no wiki/cache evidence -> UNBOUND, not sent.
- Buff countdowns (29054/29049/40032-40036): bar entry is CACHE-PROVEN (struct name/side/timer params); whether CS4252 has
  a countdown case for them is unverified (INFERRED) - the entry shows, the countdown may not.
- Sentinel helm Configure remains a chat menu (no retail UI identified).

## 4. Presentation ids
| Id | Kind | Use | Grade | Preview |
|---|---|---|---|---|
| 12322, 2847, 880, 878, 876, 874, 872, 870, 12323, 36534, 36519, 25170, 36459, 35354, 36489, 36474, 36549, 36504, 35346, 873, 38233, 12338, 12324, 12325 | seq | chop (item param 8827); frame sound 2216 on frames 12/22/34/46/60 (+8/11) | CACHE-PROVEN (SkillFx) | `q_probe ... SkillFx seq=12322` |
| 8439 | spot (MAP_ANIM, own viewer) | Lumberjack's Intuition falling leaves | INFERRED (model 135303 / seq 36561, 110-update model block beside the tree's 135354-135357) | `;;tele 2330 3586`, chop until leaves |
| 29054, 29049, 40032-40036 | buff struct | Intuition, sharpening stone, idol buffs | CACHE-PROVEN (BuffProbe names) | buff bar |
| 1211 | client script | compact centred pop-ups | CACHE-PROVEN (existing pins) | level gate |
| 11039, 1701-1706, 25865, 45318, 62012, 52991, 52992, 40098-40101 | varbits | per-player trees | CACHE-PROVEN (loc defs) | - |

## 5. Shared-file insertions
- `Native950BossModuleTable.java`: row `{205,"sys:woodcutting","Native950BSysWoodcutting",0}` (`// SKILLS15 woodcutting:`).
- `resources/native950/zone-effects-950.tsv`: `SPOT 8439 woodcutting` row (appended).
- `resources/native950/invention-tools-950.properties`: pins item.63871, item.63873, sequence.38233 (comment `# SKILLS15 woodcutting`)
  - Invention's augmented-hatchet contract requires every table hatchet's augmented form to be pinned.
- `Native950CrystalTrees.java`: one string ("toward"). `Native950WoodcuttingMasterwork.java`: one message (marked).
- Grove elder (5 Oct): no new shared-file edit. `Native950ElderTrees` (woodcutting-owned) calls the fort's existing package-private
  `Native950ConstructionFort.varbit(player, varbit, value)` for the shared elder because varp 10897 is outside the legacy binding
  table (`VarsManager.sendVarBit` -> "Dropped sendConfig(10897, ...)": the client would keep the full tree); `Native950ConstructionFort`
  itself is unchanged, and `Native950ElderTrees.refresh` leaves the fort's login value alone.
- Woodcutting-owned files changed: content `Woodcutting.java` (all `// SKILLS15 woodcutting:`), `Native950Woodcutting`,
  `...Tables`, `...Items`, `...Box`, `...Boosts`, tsv/properties tables.
- No FRAMEWORK CHANGE; no edits to PacketDispatcher/Packets/Protocol.

## 6. Tests
- New `Native950WoodcuttingSkills15Acceptance`: 230 checks PASS at 724836d (real encrypted Chop/Identify/Search/Sharpen through
  Native950QuestTestFixture, MAP_ANIM frame decode for the leaves, VARP frame decode for the Grove elder's varp 10897, pinned
  RNG); stage 11 (Grove elder, 13 checks) added 5 Oct: mapped parent 125533 at 3377,3543, not choppable at varbit 52992 = 0,
  resolves 125584 (90 / 425 XP) at 3, encrypted chop = 425.0 XP + one elder log 29556, depletion -> varbit 4 and a VARP_SMALL
  frame carrying form 4, not choppable while regrowing, regrow -> varbit 3 and a frame carrying form 3.
- Negative control (`Q_OUT=woodcutting-neg`: the acceptance class alone compiled, run against out/base = master classes with the
  branch's resources). At 42c0f1f it failed at stage 1 "Level gate chat line is the transcript's" (old scratchpad wc/neg.log).
  At 724836d (log `temp/skills15/out/woodcutting-neg.log`) it fails before stage 1 in `verifyCacheBindings`:
  `IllegalStateException: Elder tree parent 125533 changed` - master's elder parser only knows forms 0/1 and rejects the Grove
  elder row, so the acceptance cannot pass on master.
- Changed existing tests (behaviour they pinned changed): `Native950WoodcuttingTablesTest` (new families/hatchets; blessed
  hatchet effective power 100; `everyElderParentDrivesOneVarbitAndTwoChildren` now expects 11 elders and pins the Grove row
  52992 / 125584 / 125585 / 3 / 4 / 10897), `Native950WoodcuttingAcceptance` (family/hatchet counts 30/25), `...BoxTooltipAcceptance`
  (legacy-overflow fixture now skips non-box produce: chima moss, bloodwood logs, crystal fragments are not wood box items),
  `...TimedAcceptance` and `...LevelXpAcceptance` (pin the new SKILLS15 RNG so Perfect Cut/leaves/clue rolls do not perturb
  their exact-XP checks).
- Gates at 42c0f1f: q_compile_full OK; JUnit 3,777 run / the same 6 baseline failures (City populations x2, Bindings x4); acceptances:
  every woodcutting acceptance + Production, Skilling, SkillGuide, CrystalTree/Geode, Fletching wood box/shavings, Gathering
  gloves/popups, Invention, Achievements, ZoneEffectsRoute, Mining, Smelting, Tutorial, WorldSkillObjects... PASS (49/49
  except Native950AchievementProvisionsAcceptance - known failing, identical first error). `q_check_eol woodcutting`: 0.
- Gates at the final HEAD 724836d (5 Oct 2026): `q_compile_full woodcutting` OK (out/woodcutting-full); JUnit
  (`junit-gate.sh`, log `out/gate-woodcutting-junit/junit.log`): 435 suites, 3,777 run / 6 failures = exactly the baseline
  (Native950CityPopulationsTest x2, modern947.Native950BindingsTest x4; the branch adds acceptance programs, no JUnit methods);
  acceptance gate `gate-woodcutting4` (`out/gate-woodcutting4.summary`, logs `out/gate-woodcutting4/`): 24/24 PASS = the 13
  woodcutting acceptances (Skills15 230 checks, Woodcutting, Box, BoxTooltip, Dwarven, Juju, LevelXp, Masterwork, Outfit,
  Scrimshaw, ScrimshawTooltip, Spirits, Timed) + Production, Skilling, SkillGuide, CrystalTree, FletchingWoodBox, InventionPerks
  + the fort programs that publish varbit 52992 (ConstructionSkills11, ConstructionFourthPass, FortPrebuilt) + AchievementElder,
  AchievementForestry; `cmp_known.py`: PASS=24 NOW-PASS=0 KNOWN=0 KNOWN-DIFF=0 NEW-FAIL=0. `q_check_eol woodcutting`: 0 rewritten.

## 7. Still differs from the wiki
See the LIMIT list; plus: Guam/cadantine incense effects (REQUEST to firemaking), skillchompas, the Woodcutting cape perk,
unattended eternal regeneration, jade roots, cursed magic tree, golden bamboo, Heedi's Havenhythe eternal trees.

## 8. Live checks (`;;nxt level`, `;;item id`, `;;tele x y`)
- Havenhythe oak: `;;tele 3488 1380` chop an oak (oaks absent before).
- Fenmoor: `;;tele 3875 1427` chima moss (62), `;;tele 3880 1404` chimera tree (72), `;;tele 3930 1432` Fenn ivy (103).
- Grove: `;;tele 3360 3544` (Fort prebuilt shows tier 3): normal/oak/willow/yew/ivy trees chop.
- Grove elder: `;;tele 3376 3545` (Fort prebuilt = tier 3, level 90+): the 5x5 elder east of the Grove chops for 425 XP; after
  five minutes of chopping it turns branchless (form 4) for ten minutes, then regrows (form 3). Unbuilt Grove: not choppable.
- Blisterwood: `;;tele 3636 3370`; bloodwood: `;;tele 3226 3611` (Chaos Temple), walk away with logs -> crumble line.
- Idols: `;;tele 2931 3029`; chop a light vine then the inner ring and the idol -> buff on the bar.
- Eternal magic: `;;tele 2330 3586`, level 100+; watch for falling leaves (8439, INFERRED) and step under them.
- `;;item 58257` sharpening stone -> Sharpen axe; `;;item 21340` dwarven army axe on a normal tree -> wooden knot.
- Level gate: chop a yew below 70 -> chat + red pop-up; fill the backpack while chopping -> stop + pop-up.
- `;;item 63871` Hawthorn's hatchet; Branching crystal `;;tele 3973 6504`.
