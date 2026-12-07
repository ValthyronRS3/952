# Cooking - RS3 wiki authenticity pass (26 Sep 2026)

Compared native Cooking (fourth pass, `reports/cooking.md`) with the current wiki: the Bucket `recipe` rows for
Cooking (596, `temp/fmcook/cookwiki/recipes.json`), every Infobox Recipe behind a table row, the Cooking, Burnt food,
Cooking range (Lumbridge Castle), Cooking cape, Sous chef's outfit, Modified sous chef's toque, Portable range, Brooch
of the Gods, Urns and Skilling success chance pages, and every page that embeds `Template:Skilling success chart`.
Full audit table: `temp/fmcook/cooking-audit.md`. Branch `q/cooking` (worktree `temp/fmcook/wt/cooking`).

## Already matching (verified by script, `cookwiki/cross2.py` -> `cookwiki/cross-after.txt`)

- 78 of the 87 fourth-pass station rows: level, XP, ticks, noburnlevel, gauntlets, fireburn, firegaunt and cookmatic
  equal the Bucket/Infobox value wherever the wiki publishes one (ghostly sole, poorly-cooked beast meat, sweetcorn,
  nettle tea and fishcake ticks and the summer pie/baked potato stop levels are unpublished).
- Every fourth-pass preparation row except chilli con carne (level and XP) and all 6 dairy-churn rows (level, XP, 8 ticks); cheese wheel slicing
  (Bucket: 5 cheese for 20 XP at 48 = 4 XP per wedge) and jug of wine (35, 200 XP).
- Healing: every one of the 113 fourth-pass heal values appears next to "heal"/"life points" on its item page
  (automated, `cookwiki/heal-names.txt`); the portion items take their parent page's value.
- Cooking cape perk ("prevents all food from burning", 8 variants in the skillcape catalogue), cooking gauntlets,
  bonfire +10%, Ramsay, cooking potions (potions pass), station cadence T-1 (measured 4 ticks for shrimps).

## Fixed (the wiki wins over the cache and over earlier approximations)

| What | Was | Now | Page |
|---|---|---|---|
| Beltfish | 165 XP everywhere (cache) | 180 on a range, 165 on a fire | Beltfish (infobox switch) |
| Sea turtle | 212 (cache) | 211.3 | Sea turtle |
| Cooked oomlie wrap | 30 (cache) | 36.5 | Cooked oomlie wrap (Cooking page table says 110 - item page wins) |
| Poorly-cooked bird meat | 30 (cache) | 20 | Poorly-cooked bird meat |
| Chilli con carne | 25 (cache) | 0, plus the spicy sauce + minced meat recipe | Chilli con carne |
| Thin/lean/fat snail meat | 4 ticks, no Lumbridge stop | 5 ticks, cook-o-matic 44/47/53 | the three item infoboxes |
| Stew, cooked fishcake | range or fire | range only | Stew / Cooked fishcake infobox `facility = Range` (the Cooking page prose also allows stew on a fire: wiki-vs-wiki, item page wins) |
| Cooked chicken burn | linear approximation | chart 128/512 (`stat_random`) | Cooked chicken |
| Nettle tea burn | linear, gauntlets/cape/Lumbridge applied | chart 78/412, same on a fire, no burn-reduction effects | Nettle tea |
| Cooked chompy (skewered) burn | stop 99 | chart 200/254 (never certain without the cape) | Cooked chompy |
| Shrimps / bread / stew on a range | linear | charts 128/512, 118/492, 68/392 | `User:Gaz Lloyd/sandbox/statrandoms` (Jagex-sourced, not mainspace; each reproduces the published stop 34/37/58) |
| Preparation cadence | measured 3 ticks per item on master (delay 2) | wiki ticks, returned as T-1: 1 for pizza base, anchovy/banana pizza, nettle-water, wines, chocolate dust, fruit cuts; 3 for meat pizza; 2 otherwise | each Infobox Recipe `ticks` |
| Lumbridge Castle range | usable by anyone | requires Cook's Assistant (native) | Cooking range (Lumbridge Castle): "requires completion of the Cook's Assistant quest" |

An interpolated chart value of 255 or more counts as certain (that is where the published stop levels sit, e.g.
nettle tea 255 at 53, 251 at 52); the leftover 1-in-2,550,001 is not modelled.

## Added

| Feature | Detail |
|---|---|
| 30 station rows | big bass/swordfish/shark, poison karambwan, raw oomlie and raw chompy cooked directly (always burn, no XP, the cape does not help - Cooking cape trivia), cooked undead chicken/meat, cooked turkey, bacon x5, pork pie, 9 dinosaur meats (stops 80/94/99, gauntlets 77/87/94), giant chinchompa/kebbit meat (99, 420 XP), apex sinew x2, burnt meat on purpose |
| 24 preparation rows | skewering (iron spit + rabbit/bird/beast/chompy: 16/11/21/30, 0 XP), cup of tea (nettle), milky nettle tea, cup of milky tea (2 routes), porcelain cups x2, chocolatey milk, minced meat (knife), chilli con carne from minced meat, 7 fruit cuts, uncooked pork pie, 3 unfermented god wines |
| God wine fermentation | 30 ticks after the first jug, each unfermented god wine becomes the wine for 200 XP, no failure (Wine of Zamorak) |
| `Native950CookingBoosts` | Sous chef's outfit 1% per piece + 1% set (gauntlets count as mitts when the mitts are owned); modified sous chef's toque (counts as the toque, 5% duplicate food to the bank); portable range (Deploy from the backpack for 5 minutes, +21% XP, 5% duplicate, 10% with the Brooch of the Gods, banked or dropped if the bank is full); cooking urns (6 tiers: a fifth of base XP, food-level limits, fill 2,000-11,230, teleport 400-2,807.5 XP via "Teleport urn", "Check level", leftover into the next urn, fill level persisted in the urn's item charges - no save-format change) |
| New heal rows | bacon family 300-1100, pork pie 1350, dinosaur meats 1400/1800/2200, giant chinchompa 2700 / kebbit 2800 with 15% overheal, undead chicken/meat and turkey 200, minced meat 225 (bowl back) |
| Record quest gates | a row whose record carries 2641=61/<quest> is refused until that quest is complete, via `Native950FletchingGates.gate` - live only for quests that are native (none of the Cooking ones today, so bacon/pork pie stay open) |

Station experience = wiki base x station (bonfire 1.1, portable range 1.21) x (1 + outfit %); urns and the pet use the
base value only. How the outfit combines with the station bonus is not published; multiplicative is an assumption.

## Verification

Commands (Git Bash, `source <project>/temp/fmcook/tools.sh`):

- `q_compile cooking` -> OK; `q_compile_full cooking` -> "full compile OK into out/cooking-full".
- `q_run cooking com.rs.game.player.client.Native950CookingFourthPassAcceptance` -> PASS: all 11 fourth-pass stages
  (now 116 rows) plus the new `wikiPass` stage (`Native950CookingWikiPass`): wiki XP through real cooks (beltfish
  180 on a range, 165 x 1.1 on a player fire), snail/stew/fishcake values, 30 new rows' level/XP, every chart,
  raw oomlie burning with a cape, the Cook's Assistant gate on range 114 (refused, then cooks after completion),
  measured cadence (bacon 2, snail 5, pie shell 2, pizza base 1, meat pizza 3 ticks), skewers, teas, chocolatey
  milk, minced meat, chilli con carne 0 XP, god wine fermentation, outfit +6% on a real cook, duplicate rolls and
  banking, portable range deployed from the backpack and cooking for +21%, urns (fill, level limit, full at 2,000,
  leftover, teleport 400 XP, persisted state) and eating the new foods.
- `q_run cooking ...Native950FishingCookingAcceptance` -> PASS; `...Native950CooksAssistantAcceptance` -> PASS (252 assertions).
- `...Native950ProductionThirdPassAcceptance` -> FAIL, pre-existing: the stale counter is recomputed (340 on master
  d8e5964 + 24 new Cooking preparation rows = 364; "Prepare" rows 83 + 24 = 107) and the program now stops later, at
  "Construction did not switch adamant to rune nails per batch" - the same failure master gives with only the
  counter corrected (reproduced with master classes). The 107-row one-batch loop it cannot reach was run separately
  (`cookwiki/probe/PrepLoop.java`): exercised=107 failed=0.
- `q_test cooking Native950CookingTableTest Native950FishingCookingTest Native950FoodTest Native950ProductionFeedbackTest
  Native950CooksAssistantTest Native950CookAdmissionTest` -> OK (67 tests), 7 new tests in Native950CookingTableTest.
- `bash gate.sh junit --tree <wt> --classes out/cooking-full --label cooking-junit` -> OK (2780 tests) (baseline 2773).
- `bash gate.sh accept --parallel 4 --tree <wt> --classes out/cooking-full --label cooking-accept --all` -> 194 passed,
  24 failed of 218. All 24 failures are in the baseline failure list (`out/baseline-gate.txt`, 25 failures); no new
  failure. Native950QDemonSlayerAcceptance, which failed at baseline, passes in this run.
- `q_check_eol cooking` -> 0 rewritten files.

## Not done (with reason)

- Gnome cooking (crunchies, battas, gnomebowls, cocktails, ~60 recipes): gated by the Gnome Restaurant tutorials
  (minigame not native) and ~50 recipes have no cache record; left for a follow-up (all Bucket rows are saved).
- Brewing (vats, kegs, The Stuff, chef's delight): 2-5 day vat timers need a persisted per-player vat store; the save
  schema may not change.
- Raw bacon stacking (two of the same item): the shared item-on-item router refuses same-id pairs.
- Great maki/gunkan (unrecognised gate 62/130, Deep Sea hub), rocktail/sailfish/shark soup and Arc food (stations not
  placed), primal feast chain, cooked pekin, blueberry pie/caramel (event items), jubbly/stuffed snake/jogre bones and
  the RFD fishcake chain, cheesecakes (Chef's Assistant), cooked chompy on the ogre spit-roast (BCBH), Daemonheim and
  Stealing Creation cooking, Bake Pie.
- Portable range "Extend existing"; urn enhancer, bank auto-teleport, the 10-urn limit and Brooch urn storage.
- Fort Forinthry kitchen (-3% burn), Livid Farm wish; Lumbridge bonus for foods with no published cookmatic value.
- Approximations kept: the linear burn model for foods with no published chart; giant meats / turkey stop levels
  (unpublished); jug of wine attack drain; giant kebbit meat's in-combat heal reduction; gauntlets-as-mitts ownership
  read from backpack, bank and worn items only.
