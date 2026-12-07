# Farming RS3-wiki pass (2026-09-26)

Request: "a comprehensive pass on the farming skill ensuring it matches the current rs3 wiki and has all features
implemented correctly." Scratch repo `temp/farming/repo` (baseline 4d74789 = live Valthyron952), branch `q/farming`.
Audit: `farming-wiki-audit-2026-09-26.md`. Wiki pages cached in `temp/farming/wiki/`, seed dataset
`bucket('infobox_seed')` in `temp/farming/data/seedbucket.json`. XP is 1x wiki XP throughout.

## Already matching

- 68 of 77 crop rows equal the wiki seed bucket in every field; the other 9 differ only in how "no produce" is spelled.
- Every low/high pair equals `Module:SkillUtils/SeedData`; StatRandom and ChanceToSave follow Farming#Determining yield.
- Growth windows, compost XP/lives, watering, plant cure and pruning, flower adjacency, flower harvester ranks
  (35/55/65), scarecrow, the shared compost mound, and tool-leprechaun storage caps.

## Fixed (wiki value or rule differed)

| What | Before | Now | Source |
|---|---|---|---|
| Disease | an uncured crop died on the next window | stays diseased until cured, grows again from the next window after a cure; saves holding a dead crop can still clear it | Farming update history, 7 Nov 2022 |
| Disease on the final growth window | never (local exemption) | possible, like every other window | Farming#Disease |
| Harvest lives | the whole harvest rolled once at planting | new plots store their lives (flag bit 21) and roll on every harvest with the current level and modifiers; plots saved before the pass keep their old predetermined count | Farming#Low/high pairs, #Full formulation |
| Low/high modifiers | only the larger of secateurs/amulet; ring did nothing alone | additive: secateurs +10/+10, amulet +0/+8, Ring of Whispers +1/+1 | Magic secateurs (trivia), Amulet of nature, Ring of Whispers (6 May 2025 update). Farming#Modifiers still describes the pre-2025 rule; the item pages win |
| Harvest XP below the crop's level | awarded | withheld (check-health XP still awarded) | Farming, "Temporary boosts" notes |
| Seedling XP | 1.0 for sowing | 1.2 for the trees whose Infobox Seed says potXP 1.2 (1 for ciku/guarana/carambola); watering stays 1.0 | Oak seedling, Infobox Seed potXP (cache 2697 says 1.0) |
| Flower harvester | marigold/rosemary/nasturtium only | also starbloom | Flower harvester: "and textiles (e.g. starbloom flowers)" |
| Willow | produced nothing | branches after the check | Willow branch |
| Chopping a farmed tree | set a flag, no logs | see "Added" | Farming#Trees |

## Added

- **Crops of the 120 update** in existing patches: dragonfruit, golden dragonfruit, avocado, mango, lychee, ciku,
  guarana, carambola (values from their Infobox Seed; morph bands decoded from the 950 cache).
- **Special patches placed in the 950 map** (15 patch objects, 5 new parent varps in `ui-bindings-950.json`):
  spirit trees (Port Sarim, Etceteria, Brimhaven, Manor Farm; 1/2/3/4 trees at 83/86/89/114, quest parts ungated;
  the grown tree's Talk to / Teleport opens the spirit tree network through `Native950SpiritTrees.usePlanted`),
  elder tree (Prifddinas; chopped for elder logs with the natural elder's 5-minute window / 10-minute regrow),
  money tree (Manor Farm; weedless, no compost; 3 cash bags, 60,000 check XP with the first pick, then it vanishes),
  crystal tree (Prifddinas; 50,000 XP to plant, one blossom per UTC day from the day after planting, doubled by
  Tirannwn quiver 4, Chop down clears it), evil turnip (Draynor Manor), Taverley potato patch (potatoes only, disease
  free; Let Them Eat Pie now sees the crop), Wilderness limpwurt flower patch, Trollheim herb patch (disease free),
  and Herblore Habitat vine flower (watering), vine herb (harvest lives) and vine bush patches.
- **Weeds** regrow one per 5-minute window on a raked, empty patch; raking pulls only what has regrown.
- **Farmed trees**: chopped with a hatchet for logs and Woodcutting XP (the Woodcutting family's rates, bird's nests,
  felling chance); the stump regrows on the Woodcutting respawn while the player stays logged in, otherwise stays a
  stump; digging it up rolls Farming level against low 64 / high 255 for one set of roots (a second 5%/10% with the
  tree/master farmer outfit). Willow branches: none at the check, one per 5 minutes, at most six, cut with secateurs.
- **Growth items**: supreme growth potions by crop type (universal on anything), ultra-growth potion (two stages, once
  per tree, a dose per use), patch bombs and liquid patch bombs (whole patch noted with every bonus, 75-product cap).
- **Payments**: every listed item (the spirit tree's three), noted payments accepted, tree/master farmer discount;
  the gardeners' "Pay" option (`Native950FarmingGardeners`: protect a patch within 12 tiles, or remove a grown tree
  for 200 coins from the backpack or money pouch).
- **`Native950FarmingBoosts`**: farmer's outfit (6%, inherited by worn elite pieces), crop/master life save and
  auto-water and herb auto-clean (with the Herblore cleaning XP), tree/master bonus produce, Falador shield 2+ (+10%
  on the Falador allotment), Ring of Whispers invisible levels, giant ent and wolpertinger, juju and perfect juju
  farming potions (harmony moss chances from the 6 May 2025 notes), modified farmer's hat seed saving, farming urns
  (with Teleport urn / Check level routed in `Native950Interactions`).
- **Farming capes** in the skillcape catalogue (8 variants; catalogue now 56 capes / 59 pins): 5% chance per harvest
  to take the whole remaining crop at once, noted; the master cape treats a newly planted patch with supercompost.

## Verification (commands run from `temp/farming`, `source tools.sh`)

| Command | Result |
|---|---|
| `q_run farming com.rs.game.player.client.Native950FarmingWikiPassAcceptance` | PASS, 605 checks (disease, lives, modifiers, weeds, new crops, special patches, trees, growth items, payments, boosts) |
| `q_run farming ...Native950FarmingFourthPassAcceptance` | PASS: 100 crops, 74 patches, 2,307 checks, XP rate 1.0 |
| `q_run farming ...Native950FarmingConstructionAcceptance` | PASS: 100 crops |
| `q_run farming ...Native950FarmingExtrasAcceptance`, `...Native950SkillcapePerksAcceptance` | PASS |
| `q_test farming Native950FarmingStateTest Native950BindingsTest` | OK (30 tests) |
| `bash gate.sh junit` on `q_compile_full farming` | OK (2,785 tests), same count as baseline |
| `bash gate.sh accept` (13 related programs) | 11 PASS; `Native950FarmingRoutingAcceptance` fails at the same pre-existing Construction "Make5" assertion as baseline (identical log); `Native950CookingWikiPass` is not a runnable program (my mistake in the list) |
| `bash gate.sh accept --all` | 195 of 219 PASS; all 24 failures also fail in the previous merged gate (temp/fmcook/out/gate-merged), none new |
| `q_check_eol farming` | 0 rewritten files |

Assertions changed because the wiki changed: fourth-pass "Uncured crop did not die" -> stays diseased; starbloom now
takes the flower harvester rank; oak seedling XP 1.0 -> 1.2; the state test's crop count 77 -> 100 and its bounds
for the instant crystal tree and multi-day trees; poison-ivy-only immunity -> plus evil turnip, money and crystal trees.

## Not done, with reasons

- **Disease probability**: still the 910 precedent (1/8, 1/15, 1/41, 1/81 by compost); no wiki page publishes it.
  Watering "greatly reduces" the risk; the port still suppresses it fully for the watered window.
- **Plant power, Bountiful Harvest, Speedy Growth** (Garden of Kharid unlocks), **brassica primer** (Farming requests),
  **scroll of life** (Daemonheim rewards), **sprinkler MK1**, **herb protector**, **farmer's catalyst fragment**,
  **Pharm Ecology**: each needs an unlock/reward system this port lacks.
- **Tool leprechaun paid auto-compost** (500/1,500/2,500 coins, up to 60,000 uses): needs a persisted charge counter;
  not added without a save-format change. The master cape's free supercompost is in.
- **Rapid Growth, Fertile Soil, Cure Plant, Remote Farm** (Lunar spells): Magic, not Farming code.
- **Achievement-gated immunities** and doubled produce (Morytania, Underworld, Wilderness, Desert): no achievements.
- **Jade vine, vile blooms, Arc berry planter, Wushanko mushrooms, harmony pillars, POF, Anachronia dinosaur farm,
  Het's Oasis, Garden of Tranquillity, Kelda hops, blindweed, Dungeoneering farming**: combat spawns, other activity
  systems, or quest-only patches that are not on the surface map.
- **Approximations**: the five vine herbs share the generic "Vine herbs" morphs; the band-to-herb order follows the
  seed levels (erzille, argway, ugune, shengo, samaden). The stump regrow time uses the Woodcutting respawn. Player
  grown spirit trees are travel sources, not destinations. Guide/Configure still print text. Wendlewick harvest XP
  stays 0 (unpublished). The rake always succeeds (the level-based success rate is unpublished). Giant ent and
  wolpertinger effects are implemented but not exercised by an acceptance (the fixture cannot summon familiars).
