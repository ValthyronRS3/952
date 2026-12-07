# SKILLS15 Farming report (4 Oct 2026)

Agent "farming", worktree `temp/skills15/wt/farming`, branch `b/farming` (off master 58a416f). Audit:
`status/farming-audit.md`. Evidence files: `temp/skills15/out/farming-data/` (fresh seed bucket, 2721 patch census, morph
dumps, map placements, pin generation, SkillFx output, negative control). Wiki pages fetched 4 Oct 2026 into
`temp/skills15/wiki`. XP stays 1x wiki XP.

## Changes (item -> before -> after -> evidence -> test)

| # | Item | Before | After | Evidence (wiki page / section / quote; cache ids + grade) | Test |
|---|---|---|---|---|---|
| 1 | Raking | every rake attempt succeeded | each attempt rolls StatRandom(180, 255, level) x 10000 / 2550001; fails repeat until 3 successes | [[Weeds]] "Raking patch chance" (Jagex data) `low1=180 high1=255`, "up to 3 successes and any number of fails"; [[Module:Skilling success chart]] `stat_random` | S15 raking (4), JUnit rakingChanceFollowsTheJagexPair |
| 2 | Weed with a full backpack | raking stopped ("You need room for the weeds") | the weed falls to the floor, the patch clears | [[Weeds]] "succeeding will give 1 weed (to your inventory or the floor)" | S15 raking; Composting acceptance check rewritten (see Tests) |
| 3 | Willow "Gather-Branches" | fell through to Inspect | cuts the grown branches | cache: grown willow morphs op5 "Gather-Branches" (CACHE-PROVEN); [[Willow branch]] | S15 gather branches (2) |
| 4 | Patch "Guide" (op4 on every patch morph) | printed the Inspect text (chat substitute) | opens Hero > Skills on Farming; herb patches preset the Herbs filter (others their own category) | [[Farming]] 6 May 2025 "will consistently open the Farming skillguide with the 'Herbs' filter active"; client scripts 5682/5683/12842 read varc 6484 when varc 6483 = 21 (CACHE-PROVEN), enum 5421[21] = 5438 {2 Allotments, 3 Hops, 4 Trees, 5 Fruit Trees, 6 Bushes, 7 Flowers, 8 Herbs, 9 Special} (CACHE-PROVEN; non-herb mapping INFERRED by name) | S15 guide (4) |
| 5 | Compost/supercompost/ultracompost sequence | 830 (spade) | 2283 | 2283 holds 1925 bucket, 31 frames (CACHE-PROVEN hand item; no frame sound) | S15 animations |
| 6 | Sapling planting sequence | 2291 (seed dibber) | 2272 | 2272 holds 5325 gardening trowel (CACHE-PROVEN); [[Farming#Equipment]] "Gardening trowel ... planting trees" | S15 animations |
| 7 | Filling a plant pot | 832, 3 ticks, any patch | 2272, 6 ticks, only a patch that does not need weeding | [[Plant pot]] recipe "ticks = 6", "use the empty plant pot on any patch that does not need weeding" | S15 animations (2) |
| 8 | Check health of fruit trees and bushes | 2-tick delay | immediate | [[Farming]] history 18 Jul 2016 "Removed the delay when checking the health of a fruit tree", 16 Sep 2019 "Removed a short delay when checking berry bushes" | S15 check health (XP by tick 2; master tick 4) |
| 9 | Nightshade patch crops without gloves | picked normally | 20 poison damage (2 engine hit points, POISON_DAMAGE hitsplat) instead of a harvest; Samid's / Santa / mime gloves, Hati paws, Fist of Guthix gloves, regen bracelet unsafe | [[Nightshade patch]] / [[Mourning lily (Farming)]] "Players must pick nightshade with gloves equipped, or they will be hit for 20 poison damage instead of harvesting" | S15 nightshade (3) |
| 10 | Vine frames | grapevines planted on a bare hops patch | 5 planks of one kind (plank, oak, willow, teak, maple, acadia, mahogany, yew, magic, elder) + hammer + Construction 60 on an empty raked hops patch build the frame (75 Construction XP, 3 ticks, sequence 3683); grapevines / godly grapevines need it, nothing else grows on it; clearing or harvesting grapes keeps it; Clear on the frame removes it; compost allowed; frame keeps the patch weed-free | [[Vine frame]] intro + Creation (10 recipes, `ticks = 3`, `skill1exp = 75`); 6 May 2025 "When clearing grapevines or godly grapevines, the frame will no longer be removed"; hops morph 64 = 84372 "Vine frame" (CACHE-PROVEN); 3683 holds 2347 hammer, frame sound 3642 (CACHE-PROVEN) | S15 vine frame (7), JUnit vineFramePlotRules |
| 11 | Havenhythe patches | absent | Globin Village nightshade patch 141112 (3959,1380; varbit 62014/varp 12780) and Linbog Village mushroom patch 141143 (3875,1480; varbit 62017/varp 13712) | [[Nightshade patch]], [[Mushroom patch]]; census + LocFind (CACHE-PROVEN: morph tables identical to 7572 / 8337) | S15 havenhythe (4) |
| 12 | Bogwart spore (Mushroom, 69) | absent | crop 64003: 6 x 40 min, 5 picks of 1 bogwart (63990), sundry growth potion | [[Bogwart spore]] (28 Sep 2026), [[Bogwart (Farming)]] "they yield 5 bogwart mushrooms"; morphs 85-100 = 141127-141142 (CACHE-PROVEN) | S15 havenhythe |
| 13 | Mourning lily seed (Nightshade, 96) | absent | crop 64002: 7 x 80 min, 3 harvest lives, leafy growth potion, no gardener | [[Mourning lily seed]]; morphs 17-32 = 141113-141126 (CACHE-PROVEN) | S15 havenhythe |
| 14 | Achievement-reward protections | none | Morytania legs 2+ (Canifis mushrooms), Underworld Grimoire 3+ (City of Um mushrooms), Desert amulet 3+ (Al Kharid, Het's Oasis, Menaphos cacti, + double cactus spines / potato cacti), Wilderness sword 3+ (Wilderness herb patch), Morytania legs 4 (double mushrooms) - owned worn, carried or banked | bucket('infobox_seed').protections_json item rows; [[Mushroom patch]] "After having claimed the Underworld Grimoire 3 ..."; [[Farming]] Cactus/Mushroom sections | S15 protections (4) |
| 15 | Seedlings | sowing and watering only worked by using items on a patch | seed on a filled plant pot (trowel carried) anywhere = seedling + potXP; seedling op1 "Water" / can on seedling = watered seedling + 1.0 XP; op4 "Salvage seed" on seedlings and saplings: low 64 / high 191 roll, always a filled pot back, seed + potXP on success | [[Plant pot]], [[Oak seedling]] (recipe ticks 0, 1.2 XP), [[Oak seedling (w)]] (1.0 XP), {{Seed salvaging success}} (Jagex data); cache ops of 5358 "Water"/"Salvage seed" (CACHE-PROVEN) | S15 seedlings (4), JUnit salvageChanceFollowsTheJagexPair |
| 16 | Farming urn teleport | no animation | per-tier sequences 30959/30960/30961/30962/30963 and exquisite 36818 | crafting agent's D13 request; SkillFx: each holds its own "(full)" urn 40810/40818/40826/40834/40842/59147 in the left hand, 2,300 ms, no frame sound (CACHE-PROVEN) | S15 urn teleports (6) |
| 17 | Gardeners' Pay | only a single "Pay" (a chat menu of patches); the allotment gardeners' "Pay (North-West)/(South-East)", "Pay (North)/(South)" were not handled at all | every Pay option names its patch; transcript lines for empty / grown / already paid / no items; "Pay [n] [items]?" Yes / Yes, and don't ask again / No; tree gardeners: unchecked tree "I think you should claim the XP ...", checked tree "Pay 200 gp to have the tree chopped down?" | [[Transcript:Elstan]], [[Transcript:Garth]], [[Transcript:Heskel]] "Pay"; cache NPC options (NpcOps probe) | S15 gardeners (8) |
| 18 | Gardeners' Talk to | not handled | transcript menu: look after my crops (allotment: which allotment), chop my tree down (200 gp), Farming advice (17 random lines), FT3 weeding service (stop/keep weeded), sell me something (shop), that's all | [[Transcript:Elstan]] / [[Transcript:Heskel]] "Talk to", [[Transcript:Group of Advanced Gardeners]] | S15 gardeners |
| 19 | No weeds option | absent | "Can you keep my farming patches weeded please?" keeps every empty patch weeded (A Fairy Tale III is not native, so the one quest predicate stays open); saved in tag 350 | [[Weeds]] "No weeds option", transcripts | S15 gardeners (2) |
| 20 | Tree removal by a gardener | trees and fruit trees, grown or diseased, "The gardener removes the tree for you." | trees only, grown and checked, "The gardener obligingly removes your tree." | [[Transcript:Heskel]] | S15 gardeners, WikiPass |
| 21 | Save codec (FRAMEWORK) | `Native950SkillProgress.V5.farmingPlots` zeroed any plot flags above bit 22 -> every planted Plant Power herb lost its tier, lives flag, stage and protection at logout | mask = `Native950Farming.FLAG_LIMIT` (bits 0-26) | see FRAMEWORK CHANGE | S15 relog codec (2, real save codec), JUnit versionFiveFlagsKeepPlantPowerAndFrame |

## APPROX rows (wiki silent)

| Value | Approximation | Where |
|---|---|---|
| Bogwart plant / harvest XP | 136.5 / 72.9: linear interpolation by level between bittercap (53: 61.5 / 57.7) and morchella (74: 160 / 77.7) | farming-crops-950.tsv row 64003 (Infobox Seed plantXP/harvestXP blank) |
| Mourning lily plant / harvest XP | 138.7 / 502.9: cave nightshade's 91 / 330 scaled by level (96/63) | row 64002 |
| Mourning lily low/high pair | 120/180 (cave nightshade; Module:SkillUtils/SeedData has no row) | row 64002 |
| Bogwart picks | 5 picks x 1 (the cache's 5 pick morphs 91-95 and "yield 5 bogwart"); the Infobox's `harvestAction = 6` cannot be shown by the morph table | row 64002/64003, stages tsv |
| Bogwart zygomite drop | the generic mushroom 1/50 Gloomshroom zygomite applies (bogwart's crop_json lists no zygomite) | `Native950Farming.harvest` |
| Gardener price wording | "[number] [items]" written as count + lower-case cache name ("2 compost") | `Native950FarmingGardeners.price` |
| Nightshade poison, frame-refusal, salvage, sowing messages | no published chat text; short descriptive lines | `Native950FarmingSkills15` |
| Achievement predicates | the earned reward item (worn, carried or banked) stands in for the achievement set (not native) | `Native950FarmingSkills15.earnedImmunity/yieldMultiplier` |
| Bogolin Dichromacy (Havenhythe patches) | not a native achievement: the one predicate stays open | `Native950FarmingSkills15.bogolinDichromacy` |
| Unchanged earlier APPROX | disease probability 1/8, 1/15, 1/41, 1/81 (910 precedent); watering suppresses that window's roll ("greatly reduce"); Inspect texts | `Native950Farming` |

## LIMIT rows

- No frame sounds on 2283 (compost), 2272 (trowel), 2293 (watering), 2280/2281/2282/2292 (harvests), urn teleports; no
  explicit sound id is evidenced for them, so none is sent.
- No spot animations / loc animations are evidenced for farming actions (patch morph objects carry no `objectAnimation`;
  patch bombs, potions and compost have no cached effect binding): nothing is sent through tile or loc effects.
- Jade vine, vile blooms (Anachronia fertile soil), harmony pillars, Kelda hops, blindweed, Garden of Tranquillity,
  Unferth's patch, Miscellania flax/herbs, brassica primer / Farming requests, scroll of life, sprinkler MK1, farmer's
  catalyst fragment: other activity, combat or quest systems (unchanged from 26 Sep).
- Per-player growth-tick offset: wall-clock windows are used.
- The gardener "show an item" compost/supercompost lines and the patch Inspect texts are not modelled exactly.
- Seed-on-patch sowing (an earlier convenience) still works alongside the authentic backpack path.

## Shared-file insertions

| File | Marker / change |
|---|---|
| `content/com/rs/game/player/content/InterfaceManager.java` | `getNative950SkillGuide()` getter, `// SKILLS15 farming:` (one line) |
| `game/com/rs/game/player/client/Native950Interactions.java` | backpack item-option hook `Native950FarmingSkills15.handlesItem/item`, `// SKILLS15 farming: seedling Water / Salvage seed` (one line after the sand-seed hook) |
| `game/com/rs/game/player/client/Native950SkillProgress.java` | FRAMEWORK CHANGE: farming flags mask `0x7FFFFF` -> `Native950Farming.FLAG_LIMIT`, comment updated (`// SKILLS15 farming: FRAMEWORK FIX`) |
| `resources/native950/ui-bindings-950.json` | four vars appended at the end of `vars`: `farming_patch_141112`, `farming_state_12780`, `farming_patch_141143`, `farming_state_13712` (notes "SKILLS15 farming") - the varp writer refuses undeclared varps |

Farming-owned files changed: `Native950Farming`, `Native950FarmingBoosts`, `Native950FarmingGardeners`,
`Native950FarmingSupplies` (inline pair hook), new `Native950FarmingSkills15`, `Native950FarmingSkills15Acceptance`,
acceptances FourthPass / Construction / Composting, tests `Native950FarmingStateTest`, new `Native950FarmingSkills15Test`,
`farming-crops-950.tsv`, `farming-stages-950.tsv`, `farming-patches-950.tsv`, `farming-fourthpass-950.properties` (40 pins).
New save tag: 350 (gardener choices). Module id 206 unused.

## FRAMEWORK CHANGE

`Native950SkillProgress.V5.farmingPlots` validated plot flags with `0x7FFFFF` (bits 0-22). The 29 Sep Plant Power work
stores the planted tier in bits 23-25, so every Plant Power herb's whole flags word and cycle time were zeroed when the
character was saved (tier, LIVES flag, stage, watered/protected/checked) - the plot then re-grew from `plantedAt` as a
plain predetermined-harvest row. The mask is now `Native950Farming.FLAG_LIMIT` (bits 0-26, bit 26 = vine frame).
Proof: `Native950FarmingSkills15Acceptance` "relog codec" (real `Native950SaveStore` encode/decode through
`Native950QuestTestFixture.relog`: tier 4, lives, stage 2, protection and a vine frame survive; master aborts with
"Invalid or duplicate saved farming patch" when the frame row is restored, and its codec zeroes the Plant Power row) and
JUnit `Native950FarmingSkills15Test.versionFiveFlagsKeepPlantPowerAndFrame` (bit 27 still fails closed).

## Tests

| Test | Result |
|---|---|
| `Native950FarmingSkills15Acceptance` (new; encrypted object / item / NPC / dialogue input, real ticks, RNG pinned by reflection) | PASS, 59 checks |
| Negative control: the same class compiled against master `out/base` with master resources | FAIL, 32 of 41 recorded checks (several sections abort on master: frames, Havenhythe, gardeners, codec) - `out/farming-data/negative-control.txt` |
| Farming batch on `out/farming-full` (`gate.sh accept --label farming`, 44 programs incl. Production, Skilling, SkillGuide, SkillcapePerks, ConstructionFourthPass, UrnsLifecycle) | 41 PASS; FamilyTree, GardenOutfit, SandSeed fail with their known first errors (unchanged) |
| JUnit `Native950FarmingSkills15Test` (new, 4), `Native950FarmingStateTest`, `Native950SkillProgressTest` | OK (37 tests) |
| Full JUnit gate (`junit-gate.sh` on `out/farming-full`, label farming-junit) | 3,781 run (baseline 3,777 + 4 new), the same 6 known failures (City populations x2, Bindings x4). The 4 Bindings failures now list 76 table problems instead of 73: the three new ui-bindings vars (varbits 62014/62017, varp 13712) are reported "absent from 2/69 / 2/60" exactly like the existing `inspect_bit_*` rows - the test's verification cache predates the 2721 Havenhythe additions, while the live varp writer refuses undeclared varps (the declarations are required) |
| `q_check_eol farming` | 0 rewritten files |

Changed tests (the behaviour they pinned was not the wiki's):
- `Native950FarmingFourthPassAcceptance`: grapevines are planted on a built frame; nightshade crops are harvested with
  leather gloves.
- `Native950FarmingConstructionAcceptance`: the same frame rule; its catalogue gains leather gloves for the fixture.
- `Native950FarmingCompostingAcceptance`: "No compost charge when full inventory prevents clearing" -> a full backpack no
  longer prevents clearing (weed to the floor), so the paid ultracompost is spent (rake roll pinned).
- `Native950FarmingStateTest`: crop count 100 -> 102.

## Still different from the wiki (and why)

Disease odds and watering strength are unpublished; Inspect texts are unpublished; bogwart / mourning lily XP and the
mourning lily low/high pair are unpublished (APPROX above); achievement sets are not native (reward items stand in);
LIMIT systems listed above. Patch-based sowing remains as an extra path.

## Live checks (dev commands)

- Raking / Guide / compost: `;;tele 3052 3305` (Falador allotment), `;;item 5341`, rake at low `;;nxt` Farming levels
  (misses show the rake animation without a weed); right-click a herb patch "Guide" -> Skills page on Farming, Herbs
  filter; `;;item 6032` on an empty patch -> bucket-pouring animation.
- Vine frame: `;;tele 3229 3315` (Lumbridge hops), `;;item 960 5`, `;;item 2347`, Construction 60, use planks on the
  raked patch, then `;;item 58882 4` + seed dibber.
- Nightshade: `;;tele 3086 3352`, plant/harvest cave nightshade with and without `;;item 1059` worn.
- Havenhythe: `;;tele 3958 1380` (Globin Village nightshade patch, `;;item 64002`), `;;tele 3874 1479` (Linbog mushroom
  patch, `;;item 64003`).
- Seedlings: `;;item 5312`, `;;item 5354`, `;;item 5325`, use acorn on the pot; seedling "Water"; sapling "Salvage seed".
- Gardeners: Elstan at the Falador allotment - "Pay (North-West)", "Talk to" (weeding service); Heskel (Falador park tree)
  with a checked oak - "Pay" (200 gp removal).
- Urns: `;;item 40810` (cracked farming urn (full)) "Teleport urn".
