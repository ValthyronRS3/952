# Crafting - SKILLS15 report (5 Oct 2026)

Branch `b/crafting` (worktree `temp/skills15/wt/crafting`, merged master 58a416f). Final HEAD: see section 5.
Audit (work list, every row graded): `status/crafting-audit.md`. Log: `status/crafting.md`. Research data: `status/crafting-work/`
(rows.tsv = 726 admitted rows, cmp2.txt = wiki Bucket join, seqall.tsv = whole sequence index with hand items and frame sounds,
probes/*.java, negative-control.txt, gate summaries).

Method in one line: the fresh wiki Bucket `recipe` dump (1,651 Crafting rows) was joined BY ITEM ID to every admitted server
row (697 OK by id, the 37 mismatches explained in audit A1-A6); every presentation id comes from the 950 sequence index, graded
CACHE-PROVEN when the sequence's own hand item IS the crafted material/tool; gates were decoded from client script 7163/7167.

## 1. What changed (item -> before -> after -> evidence -> test)

| Item | Before | After | Evidence (wiki / cache, grade) | Test |
|---|---|---|---|---|
| Gem cutting sequences (sapphire..onyx, hydrix, moonstone) | 8 of 11 gems played the wrong gem's sequence (opal 22774 = sapphire, diamond 22780 = red topaz, ...) | per-gem: 22774 sapphire, 22775 emerald, 22776 ruby, 22777 diamond, 22778 opal, 22779 jade, 22780 red topaz, 22781 dragonstone, 22782 onyx, 24309 hydrix, 35753 moonstone | 950 sequence definitions: left hand = that cut gem (1607, 1605, 1603, 1601, 1609, 1611, 1613, 1615, 6573, 31855, 56400), right hand 30907 chisel model - CACHE-PROVEN; pinned in `crafting-skills15-950.properties` | Skills15Acceptance "gem cutting plays the sequence that holds that gem" (PLAYER_INFO sequence per tick); JUnit `everyGemRowHasOneRegularAndAtMostOneCrystalSequence` |
| Crystal chisel gem cutting | regular chisel animation | 25121..25127 (sapphire..hydrix), 72/74/75 (opal/jade/topaz), 35754 (moonstone) when the crystal chisel is the active tool | sequences hold the gem + 32642 crystal chisel - CACHE-PROVEN | Skills15Acceptance "crystal chisel gem sequence" |
| Lapis lazuli cut | 22774 (sapphire) | 22783 | 22783 holds the block's generic gem model 30908 - INFERRED | same scenario (table) |
| Faceting (noxious/ascended sapphire, chaos-infused moonstone), bow grip sockets, pure essence fragments, draconic plate | no animation (-1) | 36434/36436/36196, 36435/36437, 36643, 37840 | hand items = the material in work (e.g. 36643 L=7936 pure essence; 37840 L=60539 masterwork ranged plate) - CACHE-PROVEN | PRODUCT_SEQUENCE table covered by the gem scenario's table check + JUnit |
| Snelms | -1 | 1280 | 1280 L=3345 blamish myre shell, gem-cut frameset 13749 - CACHE-PROVEN for the two myre snelms; the other 7 shells INFERRED (same action, only the myre hand model exists) | Skills15Acceptance "snelm chisel sequence" |
| Limestone brick / granite / sandstone | -1 | 1309 / 11146 / 3102 | 1309 L=3211 limestone CACHE-PROVEN; 11146 L=7004 chisel R=6983 granite (5kg) CACHE-PROVEN (2kg INFERRED); 3102 INFERRED (chisel, frameset 12273 beside granite's 12272) | table + JUnit |
| Light orb | 884 (glassblowing) | 25759 | L=10980 empty light orb, R=10981 cave goblin wire - CACHE-PROVEN | table |
| Urn rune adding | -1 | per-urn sequence (smithing 6384-6387/32525, fishing 6474/6475/6769/6770/6789, cooking 8649-8691, woodcutting 10279-10281/10828/29603, mining 11420-11448, prayer 4567/4569/4578, divination 30954-30958, farming 30964-30968, hunter 30974-30978, runecrafting 30984-30988, exquisite 36815..36831) | each holds "<urn> (no rune)" + rune model 20427, frame sound 3599 - CACHE-PROVEN (exquisite RC 36827 INFERRED) | Skills15Acceptance "urn rune adding sequence"; JUnit `urnTablesNameEachUrnOnce` |
| Urn teleport | no animation | per-urn "(full)" sequence, 2,300 ms (mining 10829-10831/10947/11419, smithing 4580/6380-6382/32524, fishing 6394/6463/6471-6473, woodcutting 8713-8730/29602, prayer 4292/4541/4542, divination 30949-30953, hunter 30969-30973, runecrafting 30979-30983, exquisite 36816..36830) | hand item = that full urn - CACHE-PROVEN; `Native950Urns` marked insertion; cooking/farming urns are a REQUEST (their code) | Skills15Acceptance "urn teleport sequence" |
| Robust glass machine | native MachineAction had no player animation; legacy sent 25041 to both machines through the dropped route | player 8528 (red sandstone), 25120 (crystal-flecked sandstone); LOC_ANIM 8527 Oo'glog machine, 25041 Prifddinas machine via `Native950QuestPresentation.locAnim` | 8528 L=23194 red sandstone R=23193 robust glass CACHE-PROVEN; loc anims INFERRED (frameset adjacency to each loc's idle 7907/25040, shared machine sounds 10513-10524) | Skills15Acceptance "robust glass machine player + loc sequences" (LOC_ANIM frames) |
| Blurite keystone gate | level 99 + The Knight's Sword | plus true skill mastery: every skill at virtual 120 (XP >= level-120 XP on that skill's curve) | wiki Blurite keystone: "a player must have [[True skill mastery|level 120]] in all skills, including virtual levels" | Skills15Acceptance "blurite keystone true skill mastery"; JUnit `trueSkillMasteryNeedsVirtual120EverywhereOnEachSkillsOwnCurve` |
| Milestone capes 10..90 | unenforced (unlock 62/10..18) | every non-elite skill at the tier's base level | wiki Milestone capes: "earned each time all of a member's skill levels, excluding elite skills (Invention), reach a multiple of 10"; client script 7167 / enum 681 semantics | Skills15Acceptance "milestone cape gate"; JUnit `milestoneUnlocksTenToEighteenAreCapesTenToNinety` |
| Fremennik round shield | absent | row at the woodcutting stump (object 21305, "Cut-wood", cache Make-X list 7047): Woodcutting 54, Crafting 1, 34 Crafting XP, 3 ticks, hammer; 2 arctic pine logs + bronze nails + rope | wiki Fremennik round shield infobox; quest "Partially completed The Fremennik Isles" is not native -> ungated predicate | Skills15Acceptance "Fremennik round shield at the woodcutting stump" |
| Broodoo shields (blue/green/orange) | absent | "Make-Shield" on the tribal mask: Crafting 35, 100 XP, mask + 2 snakeskin + 8 nails (any metal) | wiki Broodoo shield (blue); sequences 2409/2410/2411 hold shield + hammer - CACHE-PROVEN | Skills15Acceptance "broodoo shield Make-Shield" |
| Darkmeyer outfit repair x4 | absent | "Fix" on the ripped piece: Crafting 64, 0 XP, needle, thread consumed, 1 tick | wiki Darkmeyer boots infobox | Skills15Acceptance "darkmeyer Fix" |
| Crafting cape / hood / master cape sale | no Crafting skillcape seller | Master Crafter (805) Talk-to at 99 Crafting: cape + hood 99,000 (92,000 with ring of charos (a)/(ai)), master cape 120,000 at virtual 120; module `sys:crafting` 208 (`Native950BSysCrafting`, no state) | wiki Master Crafter: "sells the Crafting cape and hood ... for 99,000 coins (or at 'half price' of only 92,000 coins while wearing the ring of charos (a) ...), as well as the Crafting master cape for 120,000 coins" | Skills15Acceptance "Master Crafter cape sale" |
| Crafting Guild Supplies (Almost Master Crafters 2732/2733) | NPCs not routed to any store | own store 2200 "Crafting Guild Supplies" with Rommik's 11 rows (Chisel x10 .. Bracelet mould x10, Thread x1000), both merchants routed (Trade slot 3), pins 18.21.44/45 | wiki Crafting Guild Supplies: owner Almost Master Crafter, "It is run by Almost Master Crafters", Stock: "This store shares stock with Rommik's Crafty Supplies"; wiki Almost Master Crafter: shop = Crafting Guild Supplies, ids 2732/2733 | Skills15Acceptance "Crafting Guild Supplies route" (route, name, 11 rows row-for-row against 2134, real encrypted Trade click opens key 2200); JUnit ShopBatch2DataTest / EconomyDataTest censuses |
| Ithell harmonium harps | 910 legacy PrifddinasHarp (3 dust + 80 XP every 15 ticks) unreachable natively | `Native950CraftingHarp` via `Native950Prifddinas.object`: 75 Crafting, 80 XP + 1 harmonic dust per successful note, roll every 5 ticks on the success chart (80/180 at 100% in tune, -10 per 10% detune, RS3 interpolation), detune roll 40% (20% with artificer's measure) only on a miss, forced stop at 100% out of tune, tuning 75 Construction / 50 XP per 10% / 5 ticks; varbit 25951 | wiki Harp + Module:Skilling success chart (quotes in the class javadoc) | Skills15Acceptance "Ithell harmonium harp"; JUnit harp interpolation/chart tests; PrifddinasAcceptance tune check corrected |
| Products with no cache Make-X list (41) | chat "How many batches?" substitute | a lone choice with no category crafts once directly (client has no list to show) | master category enum 7056 lists none of them (probe UiCov15/EnumFind15) | Skills15Acceptance "direct craft without a Make-X list"; CraftingNecklaceAcceptance updated |
| Wiki tools | chisel/needle/mould missing on some rows | chisel on snelms/crab/limestone, needle on studded coif, ring mould on ring of slaying | item infobox recipes | WikiPassAcceptance still PASS |
| Chima bowstring at the spinning wheel | absent | row (Fletching agent's request, Spin list 7046) | wiki Chima bowstring | Skills15Acceptance "chima bowstring at the spinning wheel" |
| Audit C1 (platinum jewellery / keystone Make-X) | audit said "WRONG: append category 0" | corrected: their retail path is the forge interface 37 (smelt side) - `Native950ForgeUi.pathForProduct` resolves 59214/59219/59224/59229/59236 to material row 15470, grid 103, slots 1/3/5/7/9 and 53872 to row 6766 (probe ForgePath15, 5 Oct) | cache enums 2530/2531 walked by the forge UI | none needed (existing forge acceptances) |

Recipe count: 726 -> 735 (`Native950Crafting.EXPECTED_RECIPES`).

## 2. APPROX / LIMIT rows
| Row | Why |
|---|---|
| Crafting Guild Supplies stock pool | APPROX: store 2200 carries Rommik's rows but its per-player shelf is separate from store 2134's; the wiki's "shares stock" (one pool) would need a shelf alias in `Native950ShopStock` (shop framework, not touched). |
| 0-tick actions (Blessings restore, Book of Death, eternal magic glue, soft wood block) | LIMIT: engine cadence floor is 1 tick (audit A6). |
| Moonstone jewellery gate (62/317), Book of Death gate (62/157) | LIMIT: Mystical Moonstone achievement / 500 reaper points are not native (A8/A9). |
| Lapis lazuli 22783, sandstone 3102, granite 2kg 11146, non-myre snelms 1280, exquisite RC urn 36827 | INFERRED ids (listed above); preview: `;;item 21346` + chisel, `;;item 6971`, `;;item 3329`. |
| Robust glass machine loc animations 8527/25041 | INFERRED (frameset adjacency + shared machine sounds). |
| Spinning wheel / potter's wheel 896, loom 883, pottery oven 32626, furnace 32626 | APPROXIMATED: no 950 sequence carries a hand item tying it to these stations (D19-D22). |
| Station loc animations (wheel, loom, oven, furnace) | none exist in the cache for these locs (furnaces play their own idle); nothing to send (D23). |
| Lunar armour / Suqah leather | LIMIT: quest-instance content of non-native Lunar Diplomacy; the wiki says it cannot be crafted after the quest (B5). |
| POH heraldry rows, master crafter custom-fit, exalted essence, Stealing Creation / quest-instance items | not built (B6, B8, B9, B10) - listed for their owners. |
| Harp presentation 25021/25022/25023/25034 | INFERRED (same ids the 910 code used; loc frameset 25853 beside the Prifddinas machine's). |
| Explicit Crafting sound effects | none: the wiki sound-id bucket names no Crafting SFX; frame sounds come with the wired sequences (E1/E2). |
| Voice of Seren (harp) | not native; the artificer's measure bonus is honoured. |

## 3. Shared-file insertions (all marked `// SKILLS15 crafting:`)
| File | Marker / what |
|---|---|
| `Native950Interactions.java` | two one-line hooks: `Native950CraftingSkills15.direct(...)` (no Make-X list -> craft once) in the inventory and item-on-item paths |
| `Native950Production.java` | `Recipe.withAnimation(int)` (copy with another player sequence, keeps every extra field) |
| `Native950Urns.java` | per-urn "(full)" teleport sequence |
| `Native950BossModuleTable.java` | row `{208,"sys:crafting","Native950BSysCrafting",0}` at the END of the table |
| `Native950Prifddinas.java` | one line: harp objects delegate to `Native950CraftingHarp.use` |
| `Native950Crafting.java` / `Native950CraftingAction.java` / `Native950CraftingAssets.java` / `Native950CraftingWikiPass.java` | (crafting-owned) SKILLS15 apply/verify hooks, sequence selection, pins file, `added()` recognises re-animated wiki copies, "Make-Shield"/"Fix" option names, "Stump" station kind |
| `content/.../crafting/RobustGlass.java` (legacy) | sequences 8528 / 8527 corrected (comment) |
| `data/items/shops.json` | new store 2200 "Crafting Guild Supplies" at the end of the array; 2732/2733 removed from store 2134's npcIds/merchants |
| `resources/native950/shops-950.json` | route row Almost Master Crafter -> 2200 (note field carries the marker) at the END |
| `resources/native950/shops3-950.properties` | pins 18.21.44 / 18.21.45 (commented SKILLS15 crafting) |
| `resources/native950/crafting-wikipass-950.tsv` | ring of slaying row: tool 1592 ring mould |
| `resources/native950/crafting-fourthpass-950.tsv` | wiki tools (chisel/needle) on 13 rows |
| `tests/modern947/Native950ShopBatch2DataTest.java` | store census 197 -> 198, rows +11, merchants 260 / pins 1439 (both already counted 2732/2733) |
| `tests/modern947/Native950EconomyDataTest.java` | routed-row census +11 |
| `Native950ShopSafetyAcceptance.java` | routed-merchant census 240 -> 243 (master already sells 241: Hank 8864 was never pinned; +2 Almost Master Crafters) - see section 5 |

No FRAMEWORK CHANGE.

## 4. Tests added / changed
- NEW `Native950CraftingSkills15Acceptance` (16 scenarios, 84 checks, real encrypted input through `Native950QuestTestFixture`): PASS on the branch.
  Negative control (`out/crafting-neg2/Native950CraftingSkills15Acceptance.log`, 5 Oct; earlier run in `status/crafting-work/negative-control.txt`):
  the acceptance compiled alone against `out/base` and run on master's data/resources -> all 16 scenarios FAIL
  (gem/chisel/urn/machine sequences absent, rows absent, gates open, no cape sale, "both Almost Master Crafters route to Crafting Guild
  Supplies (store 2200)" fails, harp/Skills15 classes absent).
- NEW `tests/modern947/Native950CraftingSkills15Test` (6 tests: harp interpolation and chart rows, true skill mastery per curve, milestone tiers, gem/urn tables).
- CHANGED `Native950PrifddinasAcceptance`: the tune check pinned an instant, ungated tune; wiki Harp: 75 Construction, "Retuning takes 5 ticks", 50 XP per 10% -> 150 XP after 6 ticks. PASS.
- CHANGED `Native950CraftingNecklaceAcceptance`: it pinned the chat "How many batches?" substitute for tooth Craft / thread-on-tooth; no cache Make-X list names the necklace, so they craft directly. PASS (15 checks).
- CHANGED `Native950CraftingSummoningAcceptance`: skips SKILLS15 rows (covered by the SKILLS15 acceptance); recipe count via `EXPECTED_RECIPES`. PASS.
- CHANGED censuses: `Native950ShopBatch2DataTest`, `Native950EconomyDataTest`, `Native950ShopSafetyAcceptance` (above).

## 5. Gates (final HEAD 74c52e3, 5 Oct 2026)
- `q_compile_full crafting` OK -> `out/crafting-full` (built at 6db4871; the only later commit, 74c52e3, changes `tests/modern947/Native950EconomyDataTest.java` -
  `git diff 6db4871..74c52e3 -- game content npc core network api resources data` is empty, so the acceptance classes/data are those of the final HEAD).
- Acceptance gate, the 64 programs of `status/crafting-work/gate-list.txt` (`--parallel 3`, logs `out/gate-crafting/`, summary
  `status/crafting-work/gate-accept-6db4871.txt`): **56 PASS, 8 FAIL**. `cmp_known.py` (CMP_SUMMARY): PASS=56 KNOWN=7 KNOWN-DIFF=1 NEW-FAIL=0.
  - KNOWN (same first error as master): CraftingFungal ("Exact one piece..."), ProductionThirdPass (369 vs 383 recipes), WeeklyShop ("live midnight adds 1000 of 7000"),
    BossSeam, DialogueRoutes, Brooch (temp file), QuestModules (102 rows).
  - KNOWN-DIFF `Native950ShopSafetyAcceptance`: master's first error is its stale routed-merchant census ("240 stores sold ... bought 241", log
    `out/crafting-basegate/Native950ShopSafetyAcceptance.log` = master classes + master data, 5 Oct). My two routed merchants would have moved that
    number to 243, so the census was re-derived (240 -> 243) and the program now runs on to the next assertion, "the first cycle of a new UTC day puts
    the whole store back to base". That assertion fails on master too: master's own acceptance with only its census corrected to its own 241, compiled against
    `out/base` and run on master data, stops at the same line (`out/crafting-basegate/Native950ShopSafetyAcceptance-census241.log`). It is the shop
    daily-restock defect the KNOWN WeeklyShop failure also shows; not caused by this branch. Everything before it (260 routed merchants opened from their real menu
    slots incl. 2732/2733 -> store 2200, "dialogue and Trade name the same retail store", 243 first-row purchases + 17 specialist/cape stores) passes.
  - 27 of the 28 Crafting/Tailoring/Urns programs PASS (CraftingFungal is KNOWN-failing on master with the same first error), plus
    Production/ProductionUi/SecondPass/Alias/Portables/Ordinals, Skilling, SkillGuide, Prifddinas, Economy, EconomyRegression, ShopFacing, AchievementShops etc.
- JUnit gate (`junit-gate.sh`, 436 suites, log `out/gate-crafting-junit/junit.log`, summary `status/crafting-work/gate-junit-74c52e3.txt`):
  **3,783 run, 6 failures** = the baseline six (City populations x2, Bindings x4); baseline 3,777 + my 6 `Native950CraftingSkills15Test` tests.
  (The first run at 6db4871, `out/gate-crafting-junit-6db4871/`, had a 7th failure: the EconomyDataTest row census - fixed in 74c52e3.)
- `q_check_eol crafting`: 0 rewritten files. `git status --short`: clean.
- Negative control: `out/crafting-neg2/Native950CraftingSkills15Acceptance.log` - 16 of 16 scenarios FAIL against master (section 4).
- Earlier gate at 1383a91 (04:58, `out/gate-crafting-0458-1383a91/`, summary `status/crafting-work/gate-accept.txt`): 54/64 with 2 NEW-FAIL
  (CraftingNecklace, CraftingSummoning) and the ShopSafety 2732 KNOWN-DIFF - all three resolved above.

## 6. What still differs from the wiki and why
- Crafting Guild Supplies has its own shelf (wiki: one pool with Rommik's) - needs a shop-framework shelf alias.
- 0-tick products run at 1 tick; moonstone / Book of Death unlocks ungated (their systems are not native); 33 quest gates stay open until those quests become native (`gate()` re-reads `Native950QuestRegistry.implemented`).
- Spinning/potter's wheel, loom, oven use the generic 896/883/32626 sequences (no 950 hand-item evidence for anything better).
- Not built: POH heraldry (Construction-owned objects), masterwork custom-fit (needs the charge system), exalted essence (essence processor), Lunar armour, Stealing Creation clay, quest-instance items, Crafting contracts (legacy `CraftingContractList`, no native contracts system), Voice of Seren.
- Cooking/farming urn teleport sequences are those agents' code (REQUEST relayed).

## 7. Live checks (dev commands)
1. `;;tele 2935 3280` (Crafting Guild) - Trade on either Almost Master Crafter: shop titled "Crafting Guild Supplies", 11 rows (Chisel x10 first, Thread x1000). Rommik (Rimmington) still opens "Rommik's Crafty Supplies".
2. Crafting Guild, Master Crafter (805): at 99 Crafting Talk-to offers the cape + hood (99,000; 92,000 wearing ring of charos (a)); at virtual 120 the master cape (120,000); below 99 the ordinary conversation.
3. `;;item 1623 5`, `;;item 1755` -> cut: each gem shows its own gem in hand (sapphire 22774 ... diamond 22777; opal `;;item 1625` 22778). With `;;item 32642` (crystal chisel) the 25121.. variants.
4. `;;item 20272` (cracked smithing urn (no rune)) + `;;item 561`: add-rune plays 6384 with the urn + rune in hand; fill an urn and teleport it: the "(full)" sequence (mining 10829 ...).
5. `;;item 3345` (blamish myre shell) + chisel -> snelm 1280; `;;item 3211` limestone -> 1309; `;;item 6983` granite -> 11146.
6. `;;item 6335` (tribal mask) + 2 snakeskin `;;item 6289 2` + 8 iron nails `;;item 4820 8` -> "Make-Shield" (Crafting 35, 100 XP, 2409). Ripped darkmeyer piece + needle + thread -> "Fix" (Crafting 64).
7. Neitiznot woodcutting stump (21305): "Cut-wood" with 2 arctic pine logs `;;item 10810 2`, bronze nails, rope, hammer -> Fremennik round shield (Woodcutting 54).
8. Oo'glog robust glass machine with red sandstone (`;;item 23194 28`): player 8528 and the machine animates (8527); Prifddinas machine with crystal-flecked sandstone: 25120 / 25041.
9. `;;tele 2129 3335 1` (Ithell harp): Play at 75 Crafting - 80 XP + harmonic dust per note every 5 ticks, detune messages per 10%, forced stop at 100%; Tune needs 75 Construction, 5 ticks, 50 XP per 10%.
10. Blurite keystone (53872) refused below virtual 120 everywhere; milestone cape (10) refused while any non-Invention skill is below 10.

## 8. REQUESTS (open)
- Cooking / Farming: urn teleport sequences for their urns (cooking 6794/6795/7126/7133/8629, exquisite 36814; farming 30959-30963, exquisite 36818) - CACHE-PROVEN per-urn "(full)" hand-item sequences (audit D13).
- POH owner: heraldry Crafting rows (helmet pluming stand / shield easel / banner stand).
- Smithing's request (amulet of the expert 59233 for adorned progress via `Native950SmithingSkills15Core`): NOT done - that class is on b/smithing only; nothing to hook on this branch.

## 9. Merge notes
- `Native950BossModuleTable`: row 208 appended at the end (union with fishing's 200/202 etc.).
- `Native950Interactions`: two one-line SKILLS15 hooks (union).
- `Native950Production.Recipe.withAnimation` (new method; union).
- `data/items/shops.json` / `shops-950.json`: store 2200 appended at the end of both arrays - if another branch also appends a store with key 2200, renumber mine (2200 and its iron clone 3200 are free on master).
- Census constants re-derived: ShopBatch2DataTest (198 stores, rows +11), EconomyDataTest (rows +11), ShopSafety 243 merchants - re-derive again after merging any branch that adds stores/merchants.
- `Native950Crafting.EXPECTED_RECIPES = 735`; `Native950ProductionThirdPassAcceptance` is KNOWN-failing on master (369 vs 383 recipes) and on this branch its first error stays the same assertion.
