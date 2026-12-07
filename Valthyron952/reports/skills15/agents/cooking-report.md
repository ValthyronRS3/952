# SKILLS15 Cooking report (agent "cooking", 4-5 Oct 2026)

Branch `b/cooking` in `temp/skills15/wt/cooking` (base master 58a416f; 14 commits, `git log master..b/cooking`, HEAD e1444b9).
Audit: `status/cooking-audit.md`. Work files (probes, wiki cross-reference, logs): `status/cooking-work/`.
Evidence: RS3 wiki pages fetched 4 Oct 2026 into `temp/skills15/wiki/` (page names cited per row), the Bucket `recipe` rows for
Cooking (601 rows), the 950 cache (item production params 2640/2645/2655/2665/2697/2698/2699, object definitions and map
placements, sequences via the SkillFx probe), `dumps/{items,npcs,objects}.txt` for every id by name.

## 1. What changed (item -> before -> after -> evidence -> test)

| Item | Before | After | Evidence (page / section / quote) | Ids + grade | Test |
|---|---|---|---|---|---|
| Karambwanji burn | burnt karambwan 3148, generic line | Ashes 592 + "You accidentally burn the karambwanji to ashes." | Karambwanji: "When a karambwanji is burnt, it becomes ashes ... "You accidentally burn the karambwanji to ashes."" | 592 CACHE-PROVEN | S15 accept burnResults; JUnit burnLines |
| Burning cooked meat on purpose | "You deliberately burn the cooked meat." (Witch's Potion route) / "You successfully cook the food." (menu route) | "You deliberately burn the nicely cooked meat." on both routes, 0 XP | Burnt meat: 'displaying the chatbox message "You deliberately burn the nicely cooked meat"' | 2142/2146 | burnResults, stationRules |
| Skewered chompy failure | Burnt chompy 7226, 0 XP | Ruined chompy 2880 + 2.5 XP, iron spit back | Cooked chompy: "If you fail, you get a ruined chompy and 2.5 Cooking experience instead."; Burnt chompy: "an unobtainable variant" | 2880 | burnResults |
| Raw chompy cooked directly | burnt chompy 7226 | ruined chompy 2880 (always) | Ruined chompy: "the result of accidentally burning a raw chompy" | 2880 | table |
| Range-only food on a fire | "You do not have materials for that action." / "Use a cooking range to bake this food." | "You can't cook that on a fire." | Fire (trivia): 'giving players the error message "You can't cook that on a fire."' | - | stationRules, gnomeCrunchies |
| Fort Forinthry kitchen tier 2 | burn chance x 0.97 | chart low/high x103/100 floored (shrimps 128/512 -> 131/527); x0.97 kept only for foods without a chart (APPROX) | Cooking, Preventing burning: "reduces burn chance by 3%, by increasing the low and high values ... subject to integer rounding" | - | stationRules; JUnit fortKitchen...; Construction acceptance assertion updated |
| Cook-o-Matic 25 list | no reduction for anchovies, crayfish, chicken, red meats, turkey | stop-3 (31) APPROX | Cooking range (Lumbridge Castle): lists those foods; no cookmatic level published | 114 | stationRules |
| Gnome cooking (headline) | missing | moulds (dough + tray/tin/mould), bake on a range/gnome cooker (30 XP, instant, one item), "Prepare" opens cache Make-X 9742/9741/9743 (crunchy 30 / batta 40 / bowl 50 XP, gnome spice kept), heat to unfinished (tool back) or Toad batta 82 / Tangled toads' legs 105, finish with equa/spice/dust/cream (40-110 XP), burnt crunchies/batta/gnomebowl with "Empty Tray/Tin/Bowl", chart 118/492 (no burn from 38), cocktails: shaker "Mix-cocktail" Make-X 9740 (30 XP), "Pour" with garnish + glass (shaker back), Drunk Dragon/Chocolate Saturday "Add-ingreds" + range heat, extra spicy crunchies | Gnome cooking (all sections, chart); each dish/step page (Toad crunchies "for 100 Cooking experience", Half baked crunchy "skill1exp = 30", Unfinished toad crunchy output2 Crunchy tray, Tangled toads' legs "granting 50 Cooking experience" / 105, Fruit Blast output2 Cocktail shaker, Drunk Dragon "Heat ... at a range") | items 2165/2164/2166/2171, 2199-2259, 9478-9584, 2048-2092, 52781 CACHE-PROVEN (names + production records); cookers 69020 (map) | gnomeCrunchies, gnomeBatta, cocktails |
| Gnome cooking tutorials | missing | Aluft Gianne snr. (850) and Blurberry (848) conversations line for line, kits handed out, 100-dough voucher; gate: food needs Aluft's training started, cocktails Blurberry's (tag 336) | Transcript:Aluft Gianne snr.; Transcript:Blurberry; Gnome cooking: "available to members who have completed Aluft Gianne snr. and Blurberry's tutorials" | NPCs placed by world-4-6 (2449,3501,1 / 2480,3490,1) | training, aluftHandIn |
| Gnome Restaurant | missing | Gianne Jnr (16900) transcript, easy (6 min) / hard (11 min) orders to the wiki's 39 customers, 5-minute refusal waits, Aluft aloft box "Check", delivery XP = the dish's total, credits 1/3, reward token at 12 credits ("Activate": "You have made your order, please be patient while the gnome finds you.", 1 food per 12 credits up to 10), easy tips coins 2-500, hard tips table, sous chef's pieces (tag 337) | Gnome Restaurant (How to play, Possible destinations, Rewards, Experience); Transcript:Gianne Jnr; Reward token (Gnome Restaurant); Aluft aloft box | 9477, 9474, customers verified by name | restaurant |
| Brewing (headline) | missing | Keldagrim (7494, varbit 80) and Port Phasmatys (7495, varbit 81) vats per player; "Brew" opens cache Make-X 10817 (each ale and its "(m)" The Stuff record); brew XP (record 2697: 9/10) and drain XP (record 2699, e.g. Asgarnian ale 248); 3 x 640-minute boundaries (The Stuff: 3..16); outcomes 6/106/16 of 128 (82/30/16 with The Stuff); valve "Turn" (early: "Are you sure you want to drain the vat?"); barrels 7431/7432 (varbits 82/83, dose-indexed forms); 8 beer glasses or calquat kegs (4 doses); "Drain"/"Check"; apple barrel 7403 (Make-X 10816) and apple mush "Empty"; Blandebir/Metarialus yeast (25 coins / 5 ecto-tokens, "Fill all your pots", "You can not afford that."); Metarialus placed at 3680,9958,0 (tag 335, module sys:cooking 203) | Brewing (process, mechanics, outcomes table); Fermenting vat (forms, examine lines, Steps); Valve/Barrel (brewing); Apple barrel; ale pages ("9 experience is awarded upon brewing", "248 experience is awarded upon draining"); Transcript:Blandebir / Metarialus | 7494/7495/7431/7432/7442/7443/7403, varbits 80-83, all ale/keg items CACHE-PROVEN; Wendlewick 136756 LIMIT | brewing, relogBrewing, appleBarrel, brewers; JUnit brewing* |
| Drinking ales/kegs/cocktails | no native Drink for ales or cocktails | heal + boosts + drains from each item page, keg doses step down to the empty keg | e.g. Asgarnian ale: "heals 240 life points ... boosts the Strength skill by 2 + 1% ... decreases the Attack skill by 2 + 5%"; Cider (keg): "the exact same effects as drinking a glass" | drink sequences 18000/18003 (the potions' own) | eating; JUnit drinks |
| Raw bacon stacking | refused (same-item pair) | two of a size open cache Make-X 7552 (24/34/44/54, 1 XP) | Raw bacon stack: "made by combining two raw bacon, requiring 24 Cooking" | 28635-28639 | extras |
| Cream cheeses, biscuits, cheesecakes | missing | 4 churn rows (32-45, 80-110 XP, 8 ticks, bucket back), biscuit dough (32, 1 XP), biscuits on a range (32, 100 XP, stop 68), 6 cheesecakes with a cake tin (32-57, 170-220 XP) | Cream cheese / Vanilla / Chocolate / Strawberry cream cheese; Biscuits; Biscuit dough; Cheesecake; Bacon cheesecake | 47383-47431 | extras |
| Great maki / gunkan | missing | Make-X 9964 "Sushi" (84/150, 91/180) | Great maki; Great gunkan | 34734/34736 | extras |
| Primal feast courses | missing | starter/main/dessert at a range (99, 800 XP, 5 ticks), feast (115, 1000 XP, 7 ticks) | Primal starter/main course/dessert/feast | 48682-48688 | extras |
| Cooked pekin / undead pekin | missing | range or fire, 91, 30 XP, 4 ticks, burnt/cremated | Cooked pekin; Cooked undead pekin | 38581/38584 | extras (row) |
| Ogre spit-roast | missing | raw chompy (30, 140 XP, 9 ticks, chart 200/254, ruined + 2.5 XP) and raw jubbly (41, 160 XP, chart 190/244, cape does not help) on the free spits 6895 (varbit 10469 forms) | Ogre spit-roast; Cooked chompy (Ogre spit-roast switch); Cooked jubbly | 6895 + varbit 10469 CACHE-PROVEN | spitRoast |
| Heal rows | none for gnome food, pekin, cream cheese | item-page values (toad crunchies 500 ... tangled toads' legs 1,500, pekin 200, cream cheese 200) | each item page | - | eating |
| Cooking urn teleport | no animation | per-tier "(full)" urn sequences 6794/6795/7126/7133/8629/36814 | SkillFx: each holds that tier's full urn in the left hand (50 frames, 2,300 ms) - crafting audit D13 request | CACHE-PROVEN | bonfireAndUrns |
| Bonfire +10% | (existing) | confirmed: player-made fires only, permanent bonfires none | Bonfire: "Player-made bonfires will also provide a +10% boost to Cooking" | 43897 (permanent) | bonfireAndUrns |
| Category-less outputs | chat "How many batches?" menu | act at once: skewers, spider on stick, chocolatey milk (one per use), always-burn station rows (whole backpack) | the 950 cache has no Make-X category for these outputs (CookUi probe: 9 of 273 outputs) | - | stationRules |
| Stackable food eaten raw (magnetic minnow 42241, biscuits 47385) - fishing request | "Eating that item is not available yet." (Native950Food admits only un-stackable items held one per slot) | one eaten from the stack: 100 LP / 200 LP, ordinary food rules (state, boss status, food delay, controller gate), eat sequence 18001 (18002 in combat), "You eat the magnetic minnow." / "It heals some health." (Native950CookingFood.eatStackable, routed by one marked line before the generic Eat); the shared Native950FoodHealBonuses hook applies, so the Let Them Eat Pie pouch of expensive spices (+50 LP) gives the wiki's 150 / 250 LP | Magnetic minnow: "They are a stackable fish, and can be eaten without cooking to heal 100 life points each"; Biscuits: "They can be eaten to restore 200 life points" | 42241, 47385 CACHE-PROVEN (SHA pins; stackable + option 1 "Eat" asserted at run time); sequences 18001/18002 CACHE-PROVEN (pins equal Native950Food's SHA-256 checks) | eating (8 checks); negative: Native950Food refuses the stack on master |
| Spider carcass 6291 on skewer stick 6305 (achievement test) | Native950AchievementSmallCookingAcceptance pinned a chat quantity menu ("Encrypted item pair opens assembly") | the pair skewers one spider at once; the test expects the closed menu and still proves a refused pair (controller) makes nothing | Spider on stick (raw): "use the stick with the spider carcass"; cache: no production record (param 2640, cookaudit-cache.tsv - only the cooked 6297 has one) and no Make-X category (catalog generated from enum master 7056) for 6293 | - | Native950AchievementSmallCookingAcceptance PASS 14 checks (cooking-work/achievement-small-cooking-1.log) |

## 2. APPROX rows (wiki silent)

- Generic chat lines kept: "You attempt to cook the food...", "You successfully cook the food.", "Oops! You accidentally burn the
  food." (no page publishes them); also used by gnome range steps and the spit-roast.
- Cook-o-Matic 25 stop levels for anchovies, crayfish, chicken, red meats, turkey: the published stop minus 3 (31).
- Fort kitchen for foods without a published chart: burn chance x 0.97.
- Cooked pekin / undead pekin: "noburnlevel = No" -> never stop burning (linear model with the residual floor).
- Gnome cooking gate: the wiki says "completed" the tutorials; the tutorials hand out dishes to cook, so the gate opens when
  the respective training has begun (Aluft for food, Blurberry for cocktails); refusal wording local.
- Gnome cooking: messages for missing ingredients / tool / level.
- Brewing: The Stuff's 3..16 boundaries uniform; the per-player farming offset not modelled (epoch-aligned like native
  Farming); emptied buckets/pot come back when brewing (documented only for cider: "output2 = Bucket"); vat/barrel/valve
  refusal lines; barrel fill every 3 ticks; Mead/Wendlewick ale vat varbit values follow the mixture/ferment/ferment/done/
  mature pattern of the other brews (their multiloc rows exist; examine lines partly published); apple mush 0 XP (Bucket row),
  2 ticks.
- Biscuit dough returns the empty pot (as every other pot-of-flour dough).
- Drinks: "You drink the X." line; empty beer glass / calquat keg / cocktail glass afterwards; Wizard's mind bomb (m) heals the
  Brewing table's 370 (its item page says 240); Pigswill's 30 summoning points not restored.
- Gnome Restaurant: easy dishes = crunchies, battas and the four training cocktails; rarity words -> weights 64/16/4/1; a sous
  chef's piece on 1 in 8 hard deliveries; coin tip uniform 2-500; token food: a drink 1 in 4; box/expiry/hand-over lines;
  Hazelmere left out (his pin names no NPC id).
- Spit-roast: the finished form shows for 2 ticks; player sequence 897.
- Direct (category-less) preparations: one per use.
- Stackable food: the ordinary eat lines ("You eat the X.", "It heals some health.") and the 1,800 ms food delay of every other
  non-pie food; the wiki publishes neither for minnows or biscuits.

## 3. LIMIT rows

- Cooking sound: sequences 897 (used everywhere), 896, 883 carry no frame sounds (SkillFx); no 950 evidence ties a sound id
  to cooking, so no explicit sound is sent (never invent an id).
- No 950 sequence holds a cocktail shaker or cooking apples (seqscan of every sequence's hand items) - shaking, pouring and
  mushing play no animation; the barrel fill uses 2285 (left hand = beer glass, INFERRED, preview `;;anim 2285`).
- Wendlewick brewery (vat 136756, valve 136745, apple barrel) and Havenhythe foods (claret crab, hogfish, Bog 'n' Hog stew):
  the region is not in the 950 map.
- Livid Farm "Reduce the Fish I Burn!" wish: Livid Farm is not native.
- Quest-only cooking (Kelda stout, RFD fishcake chain, dwarven rock cake, cake of guidance, poison detection potions, fresh
  monkfish, vile fish, swamp paste, dog's dinner): quests not native.
- Bake Pie (Lunar spell) belongs to Magic (parked by the coordinator).
- Fire "Use" chat choice (Cook food / Add logs) left with Firemaking (forwarded).
- Gate predicates open because the unlock is not native: Chef's Assistant (cream cheese/biscuits/cheesecakes), Aquarium sushi
  perk, Big Chompy Bird Hunting and Recipe for Disaster (spit-roast), Bringing Home the Bacon (61/198 records use the
  existing quest gate).

## 4. Shared-file insertions (marker `// SKILLS15 cooking:`)

| File | Insertion |
|---|---|
| Native950Interactions.java (item on object, mode 1) | `if(Native950Cooking.useOnStation(player,object,action.sourceItemId())){observeInventory();return;}` |
| Native950Interactions.java (item on item) | `if(Native950CookingSkills15.pair(...)){...Native950CookingSkills15.use(...)...}` after the juju pair |
| Native950BossModuleTable.java | row `{203,"sys:cooking","Native950BSysCooking",0}` (append-only, budget 0) |
| Native950WitchsPotion.java | the deliberate-burn chat line = the wiki's |
| Native950ConstructionSkills11P2Acceptance.java | the kitchen tier-2 assertion now expects the chart-value mechanism (the x0.97 it pinned was inauthentic) |
| Native950Interactions.java (inventory option, before the generic Eat) | `if ("Eat".equalsIgnoreCase(itemOption) && Native950CookingFood.stackable(action.itemId())) {...eatStackable...}` (keeps the player's walk like ordinary eating) |
| Native950AchievementSmallCookingAcceptance.java | the spider assembly check expects the direct skewering instead of a quantity menu (the cache has no production record/Make-X category for 6293; wiki: "use the stick with the spider carcass") |

New feature tags: 335 (brewing vats/barrels), 336 (gnome training), 337 (Gnome Restaurant). Their decoders drop a corrupt or
unknown field to the empty state themselves (no Native950FeatureState hook was needed). Module id 203 (`sys:cooking`) routes the
breweries, the brewers, the tutors, Gianne Jnr and the customers (only while an order and the dish are held), the spit-roasts,
the drinks, the box and the token.

New files: Native950CookingGnome, Native950CookingGnomeTraining, Native950CookingGnomeRestaurant, Native950CookingBrewing,
Native950CookingDrinks, Native950CookingSpitRoast, Native950CookingSkills15 (hub: bacon, cheesecakes, sushi, primal, direct
actions), Native950BSysCooking, Native950CookingSkills15Acceptance, tests/modern947/Native950CookingSkills15Test.
Changed own files: Native950Cooking, Native950CookingTable, Native950CookingBoosts, Native950CookingItems, Native950CookingRecipes,
Native950CookingWikiPass, Native950CookingFourthPassAcceptance (churn count 6 -> 10), cooking-foods/churn/heal tsv, pins.

## 5. Tests and gates (final, HEAD e1444b9, 5 Oct 2026)

- `Native950CookingSkills15Acceptance` PASS, 158 checks (real encrypted input, real ticks, RNG/clock pinned via seams; log
  `status/cooking-work/skills15-accept-21.log`, and again inside the gate below). The 8 checks added on resume: both stackable
  foods are stackable Eat items in the 950 cache, one eaten from a stack of three heals 100 / 200 LP and leaves two, sequence 18001
  shows, a second bite inside the food delay is refused.
- Negative control (the acceptance compiled alone against master's classes `out/base`, run with the branch's resources on the
  classpath): FAILS at its first behaviour check - "a burnt karambwanji is Ashes (592), not a burnt karambwan (3 ashes, 0 burnt
  karambwan)" (the ashes id is data in the branch's foods table; master lacks the pinned burn-roll seam, so only 3 of 5 burned);
  the stackable checks also fail on master by construction (`Native950Food` refuses stackable rows, the Interactions route does
  not exist there). Logs `status/cooking-work/negative-control.log` (4 Oct) and `negative-control-2.log` (5 Oct).
- `Native950AchievementSmallCookingAcceptance` PASS 14 checks after the expectation change (section 1; reg2 had it failing with
  "Encrypted item pair opens assembly" - the only regression of this branch, fixed on resume).
- JUnit `Native950CookingSkills15Test` (6 tests) + `Native950CookingTableTest` OK.
- Regression gate `cooking-reg3` (`status/cooking-work/regress3.sh` -> `regress3.log`; logs `out/gate-cooking-reg3/`): full compile
  OK (`out/cooking-full`), 34 passed / 4 failed of 38 programs (cooking, production, skilling, skill guide, construction,
  achievements, Witch's Potion, Cook's Assistant, firemaking, water filling, tutorial island, zone effects, crafting routing...).
  `cmp_known.py` vs `out/known-failing-acceptances.txt`: PASS=32 NOW-PASS=1 KNOWN=2 KNOWN-DIFF=2 NEW-FAIL=0 MISSING=0.
  NOW-PASS: `Native950CookingFourthPassAcceptance` (known-list row "Slice-all never used up the wheel" passes on this branch).
  KNOWN (same first error): `Native950CulinaromancerAcceptance` ("real portal enters local quest realm"),
  `Native950QLetThemEatPieAcceptance` ("Take picked up 1 x 313 (Fishing bait)"). KNOWN-DIFF: `Native950LevelUpAcceptance` -
  the same error, the known list stores it truncated; `Native950ProductionThirdPassAcceptance` - its stale recipe counter
  (`require(ordinary==369 ...)`, already 383 on master) reads 416 here because this branch adds 33 Cooking preparation rows
  (fletching's branch moves it to 399; the coordinator re-derives the constant after the merge - not changed here to avoid a
  three-way conflict on a number).
- JUnit gate `cooking-junit3` (`out/gate-cooking-junit3/junit.log`): 436 suites, 3,783 run, 6 failures = exactly the baseline
  (Native950CityPopulationsTest x2, Native950BindingsTest x4); the +6 tests are Native950CookingSkills15Test.
- `q_compile_full cooking` OK; `q_check_eol cooking` 0 rewritten files; `git status --short` empty at HEAD e1444b9.

## 6. Still differs from the wiki (and why)

Everything in sections 2 and 3. Additionally: the Gnome Restaurant customers are only deliverable where the NPC is placed in the
world (the overlay populations place most Stronghold customers; distant ones depend on their regions' tables); the brewery wait
is real time (3 x 640 minutes), so a live check of a finished brew needs that wait.

## 7. Live checks (dev commands)

- Gnome cooking: `;;tele 2449 3503 1` (Grand Tree, 2nd floor). Talk to Aluft Gianne snr. -> "Ok, I'll give it a go."; talk again
  for the toad crunchies kit. Gianne dough + crunchy tray, then use the raw crunchies on a gnome cooker (2447,3510). Half baked
  crunchy -> "Prepare" (Make-X), cook the half made crunchy, add equa leaves. Blurberry at `;;tele 2480 3491 1`; shaker
  "Mix-cocktail", then "Pour". `;;nxt level` to set Cooking; items: `;;item 2171 10`, `;;item 2152 10`, `;;item 2128 10`.
- Gnome Restaurant: finish both trainings (or deliver their dishes), then talk to Gianne Jnr (2439,3502,1).
- Brewing: `;;tele 2916 10193 1` (Keldagrim, Laughing Miner) or `;;tele 3680 9959 0` (Port Phasmatys brewery). `;;item 1929 2`,
  `;;item 6008 2`, `;;item 5996 4`, `;;item 5767 1` (+ `;;item 8988 1` The Stuff); click the vat ("Brew"), then the valve after
  3 x 640 minutes; `;;item 1919 8` or `;;item 5769 2` on the barrel. Apple barrel: `;;item 1955 4`, `;;item 1925 1`.
- Spit-roast: `;;tele 2446 3057 0`, `;;item 2876 1` on the spit.
- Urns: `;;item 20354 1` -> "Teleport urn" (sequence 6794).
- Karambwanji: `;;item 3150 5` on a range at low level -> ashes and the wiki line.
- Stackable food: `;;item 42241 5` (magnetic minnow) and `;;item 47385 5` (biscuits) -> Eat: one leaves the stack, 100 / 200 LP,
  the eat animation; a second click within 1.8 s is refused.
- Spider on stick: `;;item 6291 1`, `;;item 6305 1`, use one on the other -> raw spider on stick at once (no quantity menu).
