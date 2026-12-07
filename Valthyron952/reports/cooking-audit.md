# Cooking (skill 7) — fourth-pass audit report

Date: 2026-09-13. Worktree `temp/skills4/wt/cooking`, branch `skill/cooking`, baseline `c1c2df5`.
Audit stage only: no gameplay code was changed. Probe sources and their outputs are committed under
`reports/cooking-audit-probes/` (`CookingCacheProbe.java`, `CookingSceneProbe.java`, `parse_calc.py`,
`parse_infobox.py`, `crosscheck.py`, `items-cat16.txt`, `objects-cook.txt`, `scene.txt`, `calc.tsv`,
`infobox.tsv`); working copies also live under `temp/skills4/out/cooking-probe-src/`. Run a probe with
`s4_probe cooking reports/cooking-audit-probes/CookingCacheProbe.java CookingCacheProbe`.

This revision re-verified an earlier draft of the report line by line against the code, the cached
wikitext and the probe outputs; every number below was re-checked, and the corrections made to the
draft are listed at the end of section 0.

## 0. Sources

Wiki pages fetched with `s4_wiki cooking` (raw wikitext, cached under `temp/skills4/wiki/cooking/`):
Cooking, Cooking/Level up table, Cooking training (disambig) -> Free-to-play Cooking training,
Pay-to-play Cooking training, Calculator:Cooking, Module:Skill calc/Cooking/data (283 calculator
rows), Template:Cooking table, Cooking burn (-> Cooking#Burning), Burnt food, Skilling success chance,
Food, Eating, Life points, Constitution, Range, Fire, Bonfire, Cooking range (Lumbridge Castle),
Portable range, Cooking gauntlets, Cooking cape, Pie, Pizza, Cake, Stew, Curry, Spicy stew, Uncooked
stew, Uncooked curry, Incomplete stew, Baked potato, Wine (disambig), Jug of wine, Jug of bad wine,
Unfermented wine, Brewing, Dairy churn, Pot of cream, Pat of butter, Cheese, Cheese (item), Cheese
wheel, Chocolate (-> Chocolate bar), Chocolatey milk, Chocolate milk, Kebab, Ugthanki kebab, Ugthanki
kebab (smelling), Kebab mix, Chopped onion, Onion & tomato, Ugthanki meat, Pitta bread, Sweetcorn,
Cooked sweetcorn, Nettle tea, Nettle-water, Cup of tea, Bread, Bread dough, Pastry dough, Pizza base,
Pie shell, Uncooked cake, Uncooked pizza, Chocolate cake, Slice of cake, Plain/Meat/Anchovy/Pineapple
pizza, Redberry/Meat/Apple/Mud/Garden/Fish/Admiral/Wild/Summer/Pork pie, Half a meat pie, Potato with
butter, Potato with cheese, Chilli potato, Egg potato, Mushroom potato, Mushroom and onion potato, Tuna
potato, Spicy sauce, Chilli con carne, Scrambled egg, Egg and tomato, Fried onions, Fried mushrooms,
Mushroom & onion, Tuna and corn, Cooked meat, Cooked chicken, Cooked rabbit, Roast rabbit, Roast bird
meat, Roast beast meat, Cooked chompy, Cooked jubbly, Cooked crab meat, Cooked oomlie wrap, Raw oomlie,
Oomlie wrap, Spider on stick, Thin/Lean/Fat snail, Cooked karambwan, Poison karambwan, Karambwanji,
Lava eel, Cave eel, Slimy eel, Rainbow fish, Shrimps, Crayfish, Anchovies, Sardine, Herring, Mackerel,
Trout, Cod, Pike, Salmon, Tuna, Lobster, Bass, Swordfish, Monkfish, Shark, Sea turtle, Great white
shark, Cavefish, Manta ray, Rocktail, Rocktail soup, Sailfish, Sailfish soup, Tiger shark, Desert sole,
Catfish, Beltfish, Ghostly sole, Giant crayfish, Green/Blue blubber jellyfish, Minnow, Davio, Sinew,
Bacon, Raw bacon, Bacon stack, Cooked fishcake, Fishcake, Toad crunchies, Rabbit sandwich, Cheesecake,
Cooking urn, Wobbegong oil, Fish oil, Poorly-cooked bird meat, Gnome spice, Raw potato, Seasoned
sardine, Fruit blast, Pineapple punch.

Cache evidence: `dumps/items.txt` / `objects.txt` name lists (every id named in this report was looked
up there by id); `CookingCacheProbe` (all items with production category param `2640=16` or output
category `2696=16`, with `2645` level, `2653` count, `2655..2664`/`2665..2674` inputs, `2675..2684`
alternative structs decoded through `RS3GeneralRequirementMap`, `2650..2652` tools, `2697` XP x10,
`2641/2642` + `2646/2647` secondary requirements, `2989` real output; all objects with a `Cook*`/`Churn`
option and their exact option spellings); `CookingSceneProbe` (scene objects in the F2P surface
x 2760..3400, y 3130..3560).

Code read: `game/.../client/Native950Cooking.java`, `Native950Baking.java`, `Native950Food.java`,
`Native950FishingCookingAssets.java`, `Native950FishingCookingAcceptance.java`,
`Native950ProductionRecipes.java`, `Native950CraftingAssets.product`, `Native950Production.java`
(Recipe/pair/recipes/verified/itemPinned), `Native950ProductionMenu.java`, `Native950ProductionAction.java`,
`Native950Interactions.java` (skillOption line 781, processSkillApproach cooking branch 864..878,
itemOnObjectMode 1399..1440, itemOnItem 1376, backpack 1463..), `Native950Firemaking.isFireObject`,
`Native950DevelopmentCommands` (`;;nxt cook` -> 3208,3215), `content/.../actions/Cooking.java`
(Cookables enum, isBurned, getCookingTickDelay, increasedExperience), `CookingRs3Dialogue.java`,
`content/.../content/Foods.java` (Food enum), `Skills.addXp`, `Entity.heal`,
`resources/native950/fishing-cooking-assets-950.properties`, `com/rs/tools/modern/Native950CachePreflight`,
tests `Native950FishingCookingTest`, `Native950FoodTest`, `Native950CookAdmissionTest` (Cook NPC
dialogue only), and the prior reports `protocol-analysis/fishing-cooking-port-950.md`,
`skills-secondpass-production.md`, `skills-thirdpass-production.md`,
`temp/skills4/baseline-acceptance-batch.json` + `logs/fourthpass-Native950FishingCookingAcceptance.log`.

Corrections made to the earlier draft during re-verification: (1) stew is `facility = Range` in its
infobox while Cooking#How to cook says stew also cooks on an open fire — recorded as a conflict instead
of "range or fire"; (2) the Lumbridge-range ("Cook-o-Matic 25") stop levels exist for 14 foods as the
`cookmatic` infobox parameter, not just lobster; (3) beltfish has two wiki XP values (180 range /
165 fire, cache 165); (4) cheese slicing awards 4 XP per wedge with a three-life roll; (5) the router's
`isCookOption` rejects the `Cook at` / `Cook on` spellings used by the Al Kharid range 76295, eternal
fires 2732 and bonfires 43897/43898; (6) oomlie wrap stop levels 40 range / 44 fire and the Catfish /
green blubber page-vs-infobox disagreements were added; (7) sailfish overheal, tuna-and-corn 1675 vs
1340, jug of wine 875 vs 700, stew 625 vs 500, jubbly 1025 vs 820 healing conflicts were recorded.

## 1. Current implementation inventory (what exists today)

### 1.1 Entry points and routing
- Object option: `Native950Interactions.skillOption` (line 781) accepts an object option only when
  `Native950Cooking.isCookOption(name)` (exactly `Cook`, `Cook-at` or `Cook-on`) **and**
  `Native950Cooking.isCookingObject(object)`: definition name exactly `fire`, `cooking fire`, `range`,
  `cooking range` or `stove` with such an option, or a player fire (`Native950Firemaking.isFireObject`:
  name `Fire`, option 5 = `Use`, pinned objects 70755..70769). Consequences measured against
  `objects-cook.txt`: Lumbridge range 114 (`Cook-at`), Varrock/Catherby/Falador ranges 24283/24284/
  45319/99813/103705/71899 (`Cook-at`), stove 12269 and range 9682 route; the **Al Kharid range 76295
  (`Cook at`), eternal fires 2732 (`Cook at`), cooking pot 2727 (`Cook at`), bonfires 43897/43898
  (`Cook on`), Cooks' Guild range 21285 (name mismatch), fireplaces/campfires/ovens/clay ovens/firepit
  12286/sulphur pit 9374 do not route** (cache option spellings: 161 objects `Cook at`, 74 `Cook-at`,
  16 `Cook`, 12 `Cook on`, 5 `Cook-fish`).
- Approach completes into `openCooking` -> `Native950ProductionMenu.openChoices("Choose food to cook",
  Native950Cooking.choices)`; on a player fire with raw food a two-way choice `Cook food` / `Add logs`
  is shown first (line 865..873).
- Item on object: `itemOnObjectMode==1` when `isCookingObject(object) && Native950Cooking.supportsRaw(itemId)`;
  opens a single-choice menu for that raw item (line 1406/1439).
- Item on item: `Native950Production.pair(a,b)` (line 1376) over `Native950Production.recipes()`
  (+`Native950ProductionRecipes.appendTo`) opens the 1370/1371 production grid; this is how the
  "Prepare" food rows below are reached. `Native950Production.verified` requires every consumed/
  produced/tool id to be pinned in `production-assets-950.properties` (`itemPinned`, index 19 shift 8).
- Backpack item options go through `Native950Interactions.backpack` (line 1463): equipment, `Light`,
  toolbelt add, Divination weaving and the generic ordinary-operation branches; no `Slice`/`Grind`
  cooking branch exists.
- No handler exists for `Churn` (dairy churn objects), wine fermentation, spit-roast, cooking station,
  bonfire XP bonus, portable range, or cheese slicing.

### 1.2 Cook action (fish, meat, pies, potato) — `Native950Cooking` + original `Cooking.Cookables`
- Data: the 910 `Cookables` enum, 53 rows (raw item, level, burn-stop level, XP, burnt item, product,
  spit/fireOnly/cookingStation flags; full table in Appendix A). Admitted only when raw, product and (if
  burnable) burnt item are SHA-256 pinned in `fishing-cooking-assets-950.properties` and sequence 897 is
  pinned: `Native950Cooking.supports` excludes spit-roast rows (RAW_BIRD_MEAT, RAW_BEAST_MEAT, RAW_JUBBLY),
  cooking-station rows (ROCKTAIL_SOUP), BARON_SHARK, POISON_KARAMBWAN, and RAW_CAVE_EEL (burnt id 5006 is
  `<unnamed>` in 950; the real burnt cave eel is **5002**). Acceptance asserts >= 40 admitted.
- Station rule: `needsRange` = all `*_PIE` rows and RAW_POTATO refuse fires ("Use a cooking range to bake
  this food"); `fireOnly` rows (RAW_RABBIT, RAW_CHOMPY) refuse ranges. `isFire` = definition name
  contains "fire".
- Journey: one item per completion; `process` re-checks origin tile, movement, force movement, object
  still present (`Native950Woodcutting.current`) and reach; level gate; raw in backpack.
- Burn: `burnChance = base - base*(level-req)/(stop-req)`, `base = 55` on fires, `50` on ranges, 0 at/above
  `stop`; no gauntlets, no cape, no Lumbridge-range bonus. (The original 910 `Cooking.isBurned` applied
  `-5` stop level for gauntlets 775; the native Journey does not.)
- Timing: `delay = clamp(3 - (level-req)/4, 1, 3)` ticks per item; start has no initial delay.
- XP: `player.getSkills().addXp(COOKING, cook.getXp()*0.4)` — an inherited **0.4 multiplier** applied
  before the account rate (`Skills.applyExperienceRate`); the menu preview also shows `xp*0.4`.
- Exchange: `Native950Skilling.exchange(raw x1 -> product|burnt x1)` atomically; full backpack allowed
  one-for-one.
- Messages: "You attempt to cook the food...", "At your current Cooking level, some of this food may burn.",
  "You successfully cook the food." / "Oops! You accidentally burn the food."; animation 897.
- Quantity 1..10000 from the production menu.

### 1.3 Baking — `Native950Baking` (range only)
- Rows: bread dough 2307 -> bread 2309 (burnt 2311, stop 37), uncooked pizza 2287 -> plain pizza 2289
  (burnt 2305, local stop 99), uncooked cake 1889 -> cake 1891 + cake tin 1887 (burnt 1903 + tin, local stop 99).
- Level/XP read from the cache record through `Native950CraftingAssets.product("Bake", id, COOKING, 897, 3)`
  (cache 2697: bread 40, pizza 143, cake 180) then multiplied by **0.4** (16 / 57.2 / 72).
- Burn: `50*(stop-level)/(stop-req)` capped 50, no station difference; fixed 3 ticks; refuses objects
  whose name contains "fire".

### 1.4 Food preparation rows — `Native950ProductionRecipes` (item-on-item, no station)
- Doughs 2307/1953/2283 from pot of flour 1933 + jug/bucket/bowl of water (struct 14969 = 1937/1929/1921),
  returning empty pot 1931 + the empty vessel 1935/1925/1923 (`addReturns`); pie shell 2315; uncooked
  berry/apple/meat pie 2321/2317/2319 (meat or chicken via struct 14972); incomplete pizza 2285, uncooked
  pizza 2287; uncooked cake 1889 (returns 1931 + 1925). Level/XP from cache (all 1 XP), 2-tick
  `Native950ProductionAction`, no animation. 17 rows. `Native950CraftingAssets.product` (line 55) rejects
  any record with `2641!=0` or `2698!=0`.

### 1.5 Eating — `Native950Food`
- Only the `ORDINARY` subset of the 910 `Foods.Food` enum is admitted (~100 rows), item must be
  unstackable with `Eat` as option 1, sequences 18001/18002 pinned. Heal = `Food.getHeal(player)*10`
  engine LP (engine max LP = Constitution level x 10, so one engine unit = 10 wiki LP and the enum
  value is wiki LP / 100). Delay 1800 ms, or 800 ms when the item name contains "half"; action delay
  +3 ticks; portion items (pies/cakes/pizzas) replace the clicked slot; bowls (1923) and pie dishes
  (2313) come back through `Food.newId`. Karambwan 3144 uses the separate `karamDelay`.

### 1.6 Assets / pins
- `fishing-cooking-assets-950.properties`: 145 items, 15 NPCs, 7 sequences (618..622, 897, 1193). Every
  cooked/raw/burnt id in the Cookables table is pinned, plus 35721..35723, 15263, 26313, 19947/19948.
  Reader `Native950FishingCookingAssets.verified(kind,id)` (item 19/8, npc 18/7, sequence 20/7).
- Baking/preparation items are pinned in `crafting-summoning-assets-950.properties` (read by
  `Native950CraftingAssets`) and `production-assets-950.properties` (read by `Native950Production.verified`).
- `Native950CachePreflight` registers `verifyCacheBindings()` for Quests, Beasts, Minigames, Toolbelt,
  ProductionMenu, ForgeUi, Runecrafting, Divination, Thieving, Hunter — no cooking entry (pins are
  verified lazily per id today).

### 1.7 Tests / acceptance / dev routes
- `Native950FishingCookingAcceptance`: admission counts, full-bag one-for-one cook of shrimps on fire
  70755, quantity, removed-fire cancellation, save capture. **Baseline exit code 1**: line 48
  `require(!Native950Fishing.start(player,npc,1),"Fishing started without tool")` is the stale
  toolbelt assertion named in the agent brief (the belt now supplies a small net); the program is shared
  with Fishing, so the Cooking implementation must repair it only by emptying the toolbelt in that
  scenario (`Native950Toolbelt`) if the Fishing branch has not already done so, keeping every other
  assertion.
- `Native950ProductionThirdPassAcceptance` (baseline exit 0): dough/cake preparation, bread bake on range
  9682, cake tin return, full-cake refusal, walking cancellation.
- `Native950FishingCookingTest` (chance/cadence bounds), `Native950FoodTest` (eat slot/heal/delay/gates).
- `;;nxt cook` teleports to 3208,3215 (beside Lumbridge range **114** at 3212,3215,0). Existing `;;nxt`
  names: barbarian, wilderness, slayer, agility, banker, cook, combat, skilling, effects, clear, bar,
  force, status.

## 2. Retail reference (wiki + 950 cache)

### 2.1 Cache production records (retail for revision 950)
`CookingCacheProbe` found 451 unnoted items with category 16. The cooked item carries the recipe:
`2655`=raw input, `2645`=level, `2697`=XP x10. (id name: level / XP) 315 Shrimps 1/30, 319 Anchovies
1/30, 325 Sardine 1/40, 347 Herring 5/50, 355 Mackerel 10/60, 333 Trout 15/70, 339 Cod 18/75, 351 Pike
20/80, 329 Salmon 25/90, 3381 Cooked slimy eel 28/95, 361 Tuna 30/100, 10136 Rainbow fish 35/110, 5003
Cave eel 38/115, 379 Lobster 40/120, 365 Bass 43/130, 373 Swordfish 45/140, 40293 Desert sole 52/142.5,
2149 Lava eel 53/30, 40295 Catfish 60/145, 7946 Monkfish 62/150, 55300 Ghostly sole 66/160, 40297 Beltfish
72/165, 42258 Green blubber jellyfish 72/165, 385 Shark 80/210, 397 Sea turtle 82/212, 34729 Great white
shark 84/212, 60682 Giant crayfish 86/212, 15266 Cavefish 88/214, 391 Manta ray 91/216, 15272 Rocktail
93/225, 21521 Tiger shark 95/230, 42267 Blue blubber jellyfish 95/235, 42251 Sailfish 99/270, 30075 Minnow
1/15, 51304 Davio 1/18, 13433 Crayfish 1/30, 3151 Karambwanji 1/10 (2641=62/2646=47), 3144 Cooked
karambwan 30/190 (2641=62/2646=24), 3146 Poison karambwan 1/80 (from raw karambwan 3142, no secondary
gate), 2142 Cooked meat 1/30 (struct 14965 = raw beef 2132, rat 2134, wolf 23058, bear 2136, pawya 12535,
yak 10816), 2140 Cooked chicken 1/30, 3228 Cooked rabbit 1/30 (input 3226, no station gate), 1861
Ugthanki meat 1/40, 3369/3371/3373 snail meat 12/70, 17/80, 22/95, 2878 Cooked chompy 30/100 (input 7230
skewered chompy, 2641=17/2646=20), 7223 Roast rabbit 16/72 (input 7224 skewered rabbit, 2641=17/2646=20),
9980 Roast bird meat 11/62 (input 9984, 2641=17), 9988 Roast beast meat 21/82 (input 9992, 2641=17),
23060 Poorly-cooked bird meat 1/30 (from 9978) and 23062 Poorly-cooked beast meat 1/30 (from 9986),
7521 Cooked crab meat 21/100 (2641=62/2646=31), 7530 Cooked fishcake 31/100 (2641=62/2646=23), 2343
Cooked oomlie wrap 50/**30** (wiki 110 in the Cooking page table; the item page infobox has no exp
value), 28640..28648 bacon 14/68, 24/88, 34/108, 44/135, 54/158 (2641=61/2646=198), 47950.. dinosaur
meats 75/150, 81/155-170, 89/215.
Pies: 2325 Redberry 10/78, 2327 Meat 20/110, 7170 Mud 29/128, 2323 Apple 30/130, 7178 Garden 34/138,
7188 Fish 47/164, 7198 Admiral 70/210, 28656 Pork 74/210 (2641=61), 7208 Wild 85/240, 39889 Wilder 90/250,
7218 Summer 95/260; part pies 7164..7216 (1 XP each step, inputs per cache).
Bread/pizza/cake: 2309 Bread 1/40, 1865 Pitta bread 58/40 (pitta dough 1863 level 58 from flour + struct
14969 water), 2289 Plain pizza 35/143, 2293 Meat pizza 45/26 (plain pizza + struct 14972 meat/chicken),
2297 Anchovy pizza 55/39 (+319), 2301 Pineapple pizza 65/52 (struct 14974 ring 2118 / chunks 2116), 44446
Banana pizza 85/89, 1891 Cake 40/180, 1897 Chocolate cake 50/30 (cake + struct 14971 bar 1973 / dust 1975).
Stew/curry: 1997 Incomplete stew 25/1 (bowl of water 1921 + raw potato 1942), 2001 Uncooked stew 25/1
(+ struct 14972 meat/chicken), 2003 Stew 25/117, 2009 Uncooked curry 60/1 (uncooked stew + struct 14973
spice 2007 x1 / curry leaf 5970 x3), 2011 Curry 60/280.
Potatoes: 6701 Baked potato 7/15, 6703 Potato with butter 39/40 (6701+6697), 7054 Chilli potato 41/15
(6703+7062), 6705 Potato with cheese 47/40 (+1985), 7056 Egg potato 51/45 (+7064), 7058 Mushroom potato
64/55 (+7066), 7060 Tuna potato 68/10 (+7068). Toppings: 7074 Chopped garlic 1/1 (bowl 1923 + garlic
1550), 7072 Spicy sauce 9/25 (+gnome spice 2169), 7062 Chilli con carne 9/25 (+cooked meat 2142), 7076
Uncooked egg 1/1 (bowl + egg 1944), 7078 Scrambled egg 13/50 (cooked from 7076), 7064 Egg and tomato
23/50 (+1982), 1871 Chopped onion 1/1 (bowl + onion 1957), 7084 Fried onions 42/60 (cooked from 1871),
7080 Sliced mushrooms 1/1 (bowl + bittercap 6004), 7082 Fried mushrooms 46/60 (cooked from 7080), 7066
Mushroom & onion 57/120 (7082+7084), 7086 Chopped tuna 1/1 (bowl + tuna 361; the cache lists no knife
tool, the wiki says a knife is needed), 7068 Tuna and corn 67/204 (7086 + cooked sweetcorn 5988), 5988
Cooked sweetcorn 28/104 (from 5986).
Dairy (churn): 2130 Pot of cream 21/18 (bucket of milk 1927), 6697 Pat of butter 38/40.5 (from milk) and
alt record item 25634 "Pat of butter" 38/22.5 (from cream 2130), 18789 Cheese wheel 48/64 (from milk),
alt records 25635 48/46 (from cream), 25636 48/23.5 (from butter 6697). 25634..25636 are separate
hidden record items without a `2989` real-output param; the real products are 6697/18789. 1985 Cheese
has no production record (wheels are sliced with the `Slice`/`Slice-all` item options of 18789).
Wine: 1995 Unfermented wine 35/1 (jug of water 1937 + grapes 1987); 1993 Jug of wine / 1991 Jug of bad
wine have no production record (fermentation is a timer).
Kebab: 1869 Chopped tomato (bowl + tomato 1982), 1871 Chopped onion, 1875 Onion & tomato (1871+1982),
1881 Kebab mix (1875 + ugthanki meat 1861), 1885 Ugthanki kebab 1/40 (pitta bread 1865 + kebab mix 1881;
failed result 1883 "Ugthanki kebab" = the smelling kebab, wiki id 1883), all preparation steps 1 XP.
Other: 1975 Chocolate dust 1/1 (from bar 1973), 1977 Chocolatey milk (no XP record), 4237 Nettle-water
1/1 (bowl of water + nettles 4241), 4239 Nettle tea 20/52, 9436 Sinew 1/3 (struct 14692 = beef 2132, wolf
23058, bear 2136, yak 10816, ugthanki 1859), 7515 Breadcrumbs 1/1 (bread), 2118 Pineapple ring 1/1 with
`2653=4` (struct 14975 = pineapple 2114 / 1851) and 2116 Pineapple chunks 1/1, 3162 Sliced banana 1/1
(banana 1963), 26313 Rocktail soup 93/500 (2641=62, spices 26318), 42254 Sailfish soup 99/600, 34734
Great maki 84/150, 34736 Great gunkan 91/180, 48682..48688 primal courses/feast 99/800 and 115/1000,
53121..53127 protean food, 20354.. cooking urns.
Secondary-requirement params `2641/2642` with `2646/2647` (quest/other gate) appear on: karambwan(ji),
crab meat, fishcake, lava eel, bacon family, pork pie, roast rabbit/bird/beast/chompy (2641=17),
cheesecakes, cream cheeses, Daemonheim foods, great maki/gunkan, rocktail/sailfish soup. The existing
`Native950CraftingAssets.product` reader rejects any record with `2641!=0`.

### 2.2 Cooking stations in the 950 cache and scene
Objects with a Cook option (`objects-cook.txt`, 342 objects; exact option spelling in brackets): ranges
`114` Cooking range [Cook-at, 2x1], `2728` Range [Cook at], `5275` Cooking range, `9682` Range [Cook-at,
1x2], `14919`, `16702/16703`, `22713/22714`, `24283` Range [Cook-at, 2x1], `24284` Range [Cook-at, 1x2],
`25730`, `33500`, `34495`, `34546`, `34565` Cooking range, `36973`, `37629`, `40110`, `41264`, `43081`,
`44078`, `45319` Range [Cook-at, 2x1], `49035`, `52576`, `71899` Range [Cook-at, 2x1], `76295` Range
[**Cook at**, 2x1], `99813` Range [Cook-at, 1x2], `103705` Range [Cook-at, 1x2], `114163`, `21285` Cooks'
Guild range [Cook, 2x1], `10377`/`21302` Clay oven [Cook-at], `24313`, `67060/67061` Oven [Cook-at],
`12269` Stove [Cook-at, 1x2], `17131` Gnome cooker, `49961..53316` "Cooking range (lit)" [Cook at;
fort/portable-style family], `12286` Firepit [Add-root, Cook-at, 2x2], `2727` Cooking pot [Cook at].
Fires with Cook: `2732`, `4265`, `4266`, `4766`, `5499`, `9072`, `10433`, `11404..11406`, `20000/20001`,
`25465`, `27297`, `29139`, `32099`, `77906` (all "Fire", option 2 `Cook-at`/`Cook at` = eternal fires),
`49940..49949` Fire [Cook at, Add logs], `2724/2725/2726/8712/9439/33498/40195` Fireplace [Cook at],
`28486` Warm campfire, `66892`/`70855` Campfire [Cook-at], `67635` Fire pit, `9374` Sulphur pit [Cook-at],
`43897` Bonfire [Add logs to, **Cook on**, Configure] / `43898` Bonfire [Cook on, Add logs to, Configure],
`70755..70759` Fire (option 5 `Use`; player fires). Dairy churns: `2096`, `10093`, `10094`, `12011`,
`25720`, `34800`, `35931`, `85093`, `133382` (option 1 `Churn`), matching the wiki Dairy churn infobox
id list (plus 133382). Spit roast `4267` [Cook-at, 2x1]. `81736` Cooking Station and `11363` (the 910
iron-spit object) are `<unnamed>`/ports-only.
Scene (`CookingSceneProbe`, plane 0 unless noted): Lumbridge castle range **114 @ 3212,3215** (beside the
`;;nxt cook` tile 3208,3215); Al Kharid range 76295 @ 3269,3185 and 3292,3202; Varrock ranges 24283 @
3219,3388 / 3236,3382 / 3237,3403 / 3237,3409 / 3156,3410 / 3160,3427 / 3188,3352, 24284 @ 3229,3402;
Cooks' Guild 24283 @ 3143,3453,1 and 3145,3453,1; Edgeville/Doris 24283 @ 3069,3514,1; Falador 99813 @
2967,3331 / 2971,3328 / 2988,3365 / 3039,3367 / 3052,3356; Rimmington 103705 @ 3019,3237; Draynor
Manor/Port Sarim 71899 @ 2970,3213; Catherby range 45319 @ 2796,3451; Barbarian Village eternal fires
2732 @ 3078,3445 and 3079,3445; churns 35931 @ 3226,3294 and 3205,3288 (Lumbridge farms), 85093 @
3246,3350 (Gower farm) and 3026,3289, 10093 @ 2918,3324 (Makeover Mage), 10094 @ 3148,3450,1 (Cooks'
Guild), 133382 @ 2945,3278.

### 2.3 Wiki burn-stop levels (range / with gauntlets / fire / fire+gauntlets / Lumbridge range)
From `{{Infobox Recipe}}` (`noburnlevel`, `gauntlets`, `fireburn`, `firegaunt`, `cookmatic`), the
Cooking gauntlets page table, the Cooking page fish/meat tables and the level-up table (parsed with the
level key; all four sources agree unless a disagreement is noted).
Minnow 19; Davio 20; Karambwanji 28; Crayfish 34 (calculator noBurn 32; P2P guide 33 for shrimps);
Shrimps 34; Anchovies 34; Cooked meat/chicken/rabbit/poorly-cooked bird 34; Sardine 37 (Cooking page
table 38); Bread 37; Pitta bread 37; Oomlie wrap 40 range / 44 fire; Herring 41; Mackerel 45; Redberry
pie 45; Thin snail 47; Spider on stick 48; Scrambled egg 48; Bacon family 49; Trout 49 (page table 50);
Cod 49 range / 51 fire (page table 52); Lean snail 50; Pike 53; Meat pie 53; Sweetcorn 53; Nettle tea
53; Fat snail 56; Salmon 58; Stew 58; Slimy eel 58 (level-up table 60); Cooked crab meat 62; Fishcake
62; Mud pie 63; Apple pie 63; Tuna 63 (910 table 65); Rainbow fish 64 (page table 60); Garden pie 68;
Plain pizza 68; Jug of wine 68 (bad wine stops); Cave eel 74; Lobster 74 / 64 gauntlets; Cake 74; Fish
pie 74; Curry 74; Fried onions 77; Bass 79; Swordfish 86 / 80 gauntlets; Catfish 86 range / 87 fire, 83
gauntlets (Cooking page fish table says 89); Fried mushrooms 90; Monkfish 90 range / 87 range+gauntlets /
92 fire / 90 fire+gauntlets; Admiral pie 94; Pork pie 94; Cooked karambwan 99 / 93 gauntlets; Poison
karambwan 99 (Cooking page table 20); Roast bird/rabbit/beast, chompy 99. Never (range) without
gauntlets: Ugthanki meat, Jubbly, Shark (94 gauntlets), Sea turtle, Great white shark (94), Giant
crayfish (94), Cavefish (94), Manta ray, Rocktail (94), Desert sole (81 on the item/gauntlets pages; 83
on the Cooking page table), Beltfish (90), Green blubber (90 infobox and gauntlets page; 87 on the
Cooking page table), Tiger shark (99), Blue blubber (98 infobox; 97 level-up table and P2P guide),
Sailfish (99), Wild pie, dinosaur meats (80/77, 94/87, 99/94); Summer pie, Ghostly sole (P2P guide "95",
citation needed) and Baked potato: unknown/never listed (potato burns on fires always).
Lumbridge Castle range (`cookmatic`): Shrimps 30, Sardine 34, Bread 34, Herring 38, Mackerel 42,
Redberry pie 42, Cod 46, Trout 46, Pike 50, Meat pie 50, Salmon 55, Stew 55, Cake 71, Lobster 73. The
Cooking range (Lumbridge Castle) page also lists anchovies, chicken, crayfish, snails, red meats, turkey
as benefitting without a number.
Only a few foods publish `{{Skilling success chart}}` low/high values: cooked chicken low 128 / high 512;
cooked chompy 200/254 (req 30); jubbly 190/244; jug of wine 48/352 (req 35); nettle tea 78/412; ugthanki
kebab 118/492 (req 1); toad crunchies 118/492; cheese wheel life loss 40/175 (req 48, inverted). All
other foods only publish the stop level, so a level-interpolated model anchored on the stop levels
remains the honest approximation (Cooking#Details: "The chance to successfully cook or burn food is a
skilling success chance roll").

### 2.4 Wiki timing
`{{Infobox Recipe}} ticks`: 4 ticks per item for fish, meat, pies, bread, pitta bread, cake, stew, curry,
nettle tea, poison karambwan; 5 for cooked karambwan, cooked rabbit, cooked crab meat, roast (spit) meats,
baked potato, plain pizza, scrambled egg, fried onions/mushrooms; 2 for bacon; 3 for oomlie wrap; 8 per
churn item (Dairy churn: "All dairy items take 4.8 seconds (8 game ticks) each to churn"); 1 per cheese
slice; 1–2 for no-station combinations (toppings, pizza toppings, potato toppings, doughs 2, pizza base
1, mushroom & onion 2); wine 1 to squeeze + 26 to ferment ("When making multiple, time begins after last
unfermented wine is brewed"; prose says "ten seconds"). Bonfires give +10% Cooking XP (player-lit only;
eternal fires and the Prifddinas/Menaphos/Yeti Town bonfires give base XP; Lobster page: 120 range / 132
bonfire); portable range +21% and 5% double food (not in scope).

### 2.5 Wiki healing (life points; engine LP = wiki/10)
Fish: minnow 150, shrimps/crayfish/anchovies/sardine/herring 200, mackerel 250, karambwanji 200 (Cooking
page table; 30 on older text), trout 375, cod 450, pike 500 (Cooking page table 400), salmon 625, slimy
eel 700, tuna 750, cooked karambwan 750, rainbow fish 875, cave eel 950, lava eel 1060, lobster 1200, bass
1300, swordfish 1400, desert sole 1450, catfish 1500, monkfish 1600, beltfish 1650, ghostly sole 1650,
green blubber 500 x 3 bites (portions 42260 2/3, 42262 1/3), shark 2000, sea turtle 2050, great white
2100, giant crayfish 2150, cavefish 2200, manta ray 2275, rocktail 2300 (+10% of max overheal), tiger
shark 2375 (up to 1000 over max), blue blubber 750 x 3 (portions 42269/42271), sailfish 2400 (+10% of
max overheal). Meat: cooked meat/chicken/rabbit/ugthanki/roast bird 200, bacon 300, roast rabbit 320,
spider 400, crab meat 420, roast beast 420, chompy 750, jubbly 820 (Cooking page table; item page 1025),
oomlie wrap 1125, snails 300/425/550. Bread 200; pies per bite: redberry 100, meat 200, apple 300, garden
425, fish 470, admiral 700, wild 850, wilder 1100, summer 1187, pork pie 1080 total; stew 500 (Cooking
page table; item page 625), curry 1500; pizzas per half: plain 437, meat 562, anchovy 687, pineapple 812,
banana 900; cake 333 per slice, chocolate cake 416; toppings: spicy sauce 225, chilli con carne 275,
scrambled egg 325, egg and tomato 575, fried onions 1050, fried mushrooms 1150, mushroom & onion 1425,
tuna and corn 1675 (item page and Cooking page table; the Cooked sweetcorn page says 1340); potatoes:
baked 200, butter 975, chilli 1250, cheese 1175, egg 1375, mushroom 2000, tuna 2125; cooked sweetcorn
200 + 10% of max LP; pot of cream 10 (Cooking page) / 200 (item page); cheese 200; chocolate bar/
chocolatey milk 200; ugthanki kebab 25% of max LP (max 1750), smelling kebab usually 0; jug of wine 875
(item page; Cooking page table 700; -2 Attack); nettle tea 500 (Cooking page 30). Food page: "Eating one
piece of pie only takes 0.6 seconds as opposed to other foods, which normally take 1.8 seconds"; Eating
page: "Most foods take 3 ticks to eat; exceptions are purple sweets and pies". Food page update history:
"Food now restores its full listed value regardless of Constitution level" (2 March 2026); the 2024-era
Constitution scaling is not reproduced today either, so listed values are used as-is.

## 3. (A) Inaccuracies

Severity: **high** = wrong XP/level/gate on a normal training path; **medium** = wrong mechanic
noticeably off retail; **low** = cosmetic or rare.

| Item / method | Current value | Wiki value | 950 cache value | Wiki page | Severity |
|---|---|---|---|---|---|
| All Cook rows: XP multiplier | `xp*0.4` in `Native950Cooking.choice/Journey.cook` and `Native950Baking` (bread 16, pizza 57.2, cake 72, shrimps 12, shark 84) | base XP = table value (bread 40, plain pizza 143, cake 180, shrimps 30, shark 210) | 2697/10 identical to wiki | Cooking, Bread, Plain pizza, Cake | high — **remove the 0.4 multiplier; pass wiki/cache base XP to `Skills.addXp`** |
| Great white shark XP | 500 | 212 | 212 | Great white shark | high |
| Raw karambwan level / burn-stop | level 1, stop 120 | level 30 (Tai Bwo Wannai Trio), stop 99 / 93 gauntlets, 5 ticks | 2645=30 (+secondary 2641=62/2646=24) | Cooked karambwan | high |
| Poison karambwan row | raw item 3146 -> 3144 (poison karambwan into cooked karambwan, 80 XP) | Poison karambwan 3146 is the *product* of raw karambwan 3142 at level 1 for 80 XP (before the quest), stop 99; cooked karambwan 3144 is the level-30 product | 3146: 2655=3142, 2645=1, 2697=800 | Poison karambwan | medium (row is excluded today; mapping is wrong) |
| Rocktail level | 92 | 93 | 93 | Rocktail | high |
| Ugthanki meat XP | 30 | 40 | 40 | Ugthanki meat | medium |
| Cooked chompy XP | 140 (spit value) | 140 on ogre spit-roast; 100 for skewered chompy on a fire | 100 (input 7230 skewered chompy, not raw 2876) | Cooked chompy | low (fire-only row uses the raw item; retail needs an iron spit) |
| Sea turtle / manta ray XP | 212 / 216 | 211.3 / 216.3 | 212 / 216 (x10 storage) | Sea turtle, Manta ray | low (keep cache) |
| Pies burn-stop | 100 for all pies (never stop) | redberry 45, meat 53, mud 63, apple 63, garden 68, fish 74, admiral 94, wild never, summer unknown | – | Cooking/Level up table, pie pages | high |
| Raw potato burn-stop | 120 | not listed (burns on fire always; range only) | – | Baked potato | low |
| Fishcake burn-stop | 100 | 62 | – | Cooked fishcake | medium |
| Lobster burn-stop | 64 (this is the gauntlet value) | 74 range, 64 gauntlets, 73 Lumbridge range | – | Lobster, Cooking gauntlets | high |
| Swordfish burn-stop | 81 | 86 range, 80 gauntlets | – | Swordfish | high |
| Cave eel burn-stop / burnt id | 40; burnt 5006 (`<unnamed>` -> row excluded) | 74; burnt cave eel | 5002 = Burnt cave eel | Cave eel | medium |
| Trout / Cod / Tuna / Sardine / Rainbow / Slimy eel burn-stop | 50 / 52 / 65 / 38 / 60 / 58 | 49 / 49 range 51 fire / 63 / 37 / 64 / 58 (level-up 60) | – | Level up table, item pages | medium |
| Monkfish burn-stop | 90 (both stations) | 90 range, 92 fire, 87/90 with gauntlets | – | Monkfish | medium |
| Shark, GWS, cavefish, rocktail burn-stop | 94 (both stations, no gauntlets) | never without gauntlets; 94 with gauntlets | – | Cooking gauntlets | high |
| Sea turtle / manta ray burn-stop | 120 | never | – | Cooking | low (equivalent) |
| Jubbly burn-stop | 49 | never | – | Cooking (meat table) | low (spit row) |
| Cooking gauntlets 775 | ignored by native Journey (910 `isBurned` used stop-5) | per-fish table: lobster 64, swordfish 80, monkfish 87 range/90 fire, shark/GWS/giant crayfish/cavefish/rocktail 94, desert sole 81, catfish 83/87, beltfish/green blubber 90, tiger shark/sailfish 99, blue blubber 98, karambwan 93 | item 775 exists in 950 | Cooking gauntlets | high |
| Cooking cape 9801/9802/10658, master cape 31288 | no effect | "completely prevents burning the majority of food" | items exist | Cooking#Preventing burning, Cooking cape | medium |
| Lumbridge range 114 (`Cook-o-Matic 25`) | ordinary range | lower stop levels for 14 foods (`cookmatic`: shrimps 30, sardine 34, bread 34, herring 38, mackerel 42, redberry pie 42, cod 46, trout 46, pike 50, meat pie 50, salmon 55, stew 55, cake 71, lobster 73) | object 114 | item infoboxes, Cooking range (Lumbridge Castle) | medium |
| Burn chance model | linear 50% (range) / 55% (fire) at requirement -> 0 at stop | skilling-success interpolation; only stop levels published for most foods; chicken low 128/high 512 | – | Cooking#Burning, Skilling success chance | medium (keep linear, but per-station stop levels) |
| Cook cadence | 1–3 ticks by level margin | 4 ticks per item (5 for karambwan, rabbit, crab, potato, plain pizza, scrambled egg, fried onions/mushrooms; 2 bacon; 3 oomlie) | – | item infoboxes `ticks` | medium |
| Bake cadence | 3 ticks | bread 4, cake 4, plain pizza 5, pitta 4 | – | Bread, Cake, Plain pizza, Pitta bread | low |
| Bread / pizza / cake burn-stop | 37 / 99 / 99 | 37 / 68 / 74 | – | Bread, Plain pizza, Cake | high (pizza, cake) |
| Bonfire XP | none | +10% Cooking XP on player-lit fires | – | Bonfire#Cooking boost | medium |
| Cook option spelling | `isCookOption` accepts only `Cook`, `Cook-at`, `Cook-on` | every station with a Cook option is usable | 161 objects use `Cook at`, 12 `Cook on`: Al Kharid range 76295, eternal fires 2732, cooking pot 2727, bonfires 43897/43898 are unusable today | Range, Fire#Eternal fires, Bonfire | high (Al Kharid range is a standard F2P station) |
| Fire/range eligibility list | only names `fire`, `cooking fire`, `range`, `cooking range`, `stove` | eternal fires, fireplaces, campfires, clay ovens, ovens, Cooks' Guild range (`Cook`), sulphur pit, firepit, bonfires all cook | see 2.2 | Fire#Eternal fires, Range | medium |
| Range-only foods | pies + raw potato only (Cookables) | Range page: raw potato, uncooked pies, uncooked pizza, uncooked cake, sinew; infobox `facility = Range` also for bread, pitta bread, scrambled egg, stew (Cooking#How to cook says stew also cooks on a fire — conflict) | – | Range, Cooking#How to cook, Scrambled egg, Stew | medium (bread/pizza/cake already range-only via Baking) |
| Beltfish XP | (not implemented) | 180 on a range, 165 on a fire ("only fish to provide less exp over a fire") | 165 (single record) | Beltfish, Cooking page fish table | medium (store both; cache 165 is the retail record, wiki range value 180 recorded as the override candidate) |
| Chilli con carne XP | (not implemented) | 0 (infobox), 50 (Cooking page table), level 11 (level-up table) | 25, level 9 | Chilli con carne | low (use cache) |
| Cheese wheel slicing | (not implemented) | 4 XP per wedge, ~5 wedges at 48 rising to up to 30 at 99, three "lives" per wheel | 18789 options `Slice`, `Slice-all` | Cheese wheel, Cheese | medium |
| Eat delay | 1800 ms; 800 ms if name contains "half" (half pizzas too) | 1.8 s standard; pies 0.6 s per bite (both halves); pizza halves 1.8 s | – | Food, Eating | low |
| Heal values (engine LP = wiki/10) | shrimps 30 (wiki 20), anchovies 10 (20), sardine 30 (20), herring 50 (20), mackerel 60 (25), trout 70 (37.5), cod 70 (45), pike 80 (50), salmon 90 (62.5), tuna 100 (75), karambwan 180 (75), slimy eel 70-80 (70), rainbow 110 (87.5), cave eel 80-90 (95), lava eel 70-80 (106), cavefish 200 (220), GWS 250 (210), rocktail 230+extra 100 (230, +10% max), chicken/meat 30 (20), rabbit 50 (20), roast rabbit 70 (32), roast bird 60 (20), crab 100 (42), roast beast 80 (42), chompy 100 (75), jubbly 150 (82), oomlie 140 (112.5), pies per bite redberry 50 (10) meat 60 (20) apple 70 (30) garden 60 (42.5) fish 60 (47) admiral 80 (70) wild 110 (85) summer 110 (118.7), stew 110 (50), curry 190 (150), pizza halves 70/80/90/110 (43.7/56.2/68.7/81.2), spicy sauce 20 (22.5), chilli con carne 140 (27.5), scrambled egg 50 (32.5), egg&tomato 80 (57.5), fried onions 90 (105), mushroom&onion 110 (142.5), fried mushrooms 50 (115), tuna&corn 130 (167.5), baked potato 40 (20), butter potato 140 (97.5), chilli potato 140 (125), cheese potato 160 (117.5), egg potato 160 (137.5), mushroom potato 200 (200), tuna potato 240 (212.5), cake slice 40 (33.3), choc slice 40 (41.6), bread 50 (20), snails 50-60/80/80-90 (30/42.5/55), cheese 20 (20), chocolate bar 30 (20) | see 2.5 | – | Food, Cooking tables, item pages | medium |
| Lobster/swordfish/monkfish/shark heal | 120/140/160/200 | 120/140/160/200 | – | Food | (correct) |
| Cook admission of spit foods | RAW_RABBIT/RAW_CHOMPY marked `fireOnly` with the raw item | retail: cooked rabbit 3228 from raw rabbit on fire **or** range (34 stop, 5 ticks); roast rabbit 7223 needs skewered rabbit 7224 (iron spit 7225) on a fire; chompy needs skewered chompy 7230 or an ogre spit | 3228: 2655=3226 no station gate; 7223: 2655=7224 | Cooked rabbit, Roast rabbit, Cooked chompy | medium |
| Karambwanji burnt id | 3148 Burnt karambwan | infobox alt "Ashes" (Karambwanji) | 3148 exists | Karambwanji | low |
| Oomlie wrap | (Cookables has no row) | 50 / 110 XP (Cooking page) / stop 40 range, 44 fire / 3 ticks | 2343: 50 / 30 XP (cache) | Cooked oomlie wrap | low (quest content; record only) |
| `available()` in menus | lists Cookables + Baking only | retail Make-X lists every cookable raw in the backpack | – | Cooking#How to cook | (fixed by B rows) |

## 4. (B) Missing content

Feasibility: **data** = rows on existing code paths; **code** = moderate new logic on existing surfaces;
**system** = needs unbound UI/instancing/large subsystem. Priority: **high** = needed for a normal 1–99
progression per the training guides (P2P: 1–15 shrimps/anchovies/chicken, 15–28 trout, 28–52 sweetcorn,
52–80 desert sole, 66–80 ghostly sole, 80–90 beltfish, 90–93 shark, 93–95 rocktail, 95–99 blue blubber,
99+ sailfish; F2P: crayfish/shrimps, trout/salmon, tuna, churn at 38, wine at 35, lobster 40, swordfish
45; alternates: chocolate cakes, curry, yak meat); **medium**; **low**.

| What | Feasibility | Priority | Notes (ids, wiki values, cache values) |
|---|---|---|---|
| Cooked sweetcorn 5988 from sweetcorn 5986: level 28, 104 XP, stop 53, burnt 5990, range or fire | data | high | P2P guide 28–52 method; cache 2645=28, 2697=1040 |
| Desert sole 40293 (raw 40287, burnt 40299): 52 / 142.5 XP / never (81 gauntlets) / heals 1450 | data | high | P2P guide 52–80 method; cache 52/1425 |
| Ghostly sole 55300 (raw 55302, burnt 55304): 66 / 160 / unknown (P2P guide 95) / heals 1650 | data | medium | cache 66/1600 |
| Catfish 40295 (raw 40289, burnt 40300): 60 / 145 / 86 range 87 fire (83 gauntlets) / heals 1500 | data | medium | cache 60/1450 |
| Beltfish 40297 (raw 40291, burnt 40301): 72 / 165 fire, 180 range (wiki) / never (90 gauntlets) / heals 1650 | data | high | P2P guide 80–90; cache 72/1650 (see section 3) |
| Green blubber jellyfish 42258 (raw 42256, burnt 42264): 72 / 165 / never (90) / 3 bites of 500 (42260, 42262) | data | medium | cache 72/1650 |
| Blue blubber jellyfish 42267 (raw 42265, burnt 42273): 95 / 235 / never (98; 97 per level-up) / 3 x 750 (42269, 42271) | data | high | P2P guide 95–99; cache 95/2350 |
| Tiger shark 21521 (raw 21520, burnt 21522): 95 / 230 / never (99) / heals 2375 (+1000 over max) | data | medium | cache 95/2300 |
| Sailfish 42251 (raw 42249, burnt 42253): 99 / 270 / never (99) / heals 2400 (+10% max) | data | high | P2P guide 99+; cache 99/2700 |
| Giant crayfish 60682 (raw 60684, burnt 60686): 86 / 212 / never (94) / heals 2150 | data | low | cache 86/2120 |
| Minnow 30075 (raw 30076, burnt 30077): 1 / 15 / 19 / 150; Davio 51304 (raw 51306, burnt 51308): 1 / 18 / 20 / 200 | data | low | cache 1/150, 1/180 |
| Cooked meat from raw yak 10816, raw wolf 23058, raw pawya 12535 (struct 14965) | data | medium | P2P alternate "yak meat" method; cache struct 14965 |
| Poorly-cooked bird meat 23060 from raw bird meat 9978 / poorly-cooked beast meat 23062 from 9986 on fire or range: 1 / 30 (wiki 20) / 34 | data | low | cache 1/300 |
| Cooked rabbit 3228 on a range as well as a fire (drop the `fireOnly` flag), 5 ticks | data | medium | Cooked rabbit infobox facility "Range, Fire" |
| Roast rabbit 7223 (skewered rabbit 7224), roast bird 9980 (9984), roast beast 9988 (9992), cooked chompy 2878 (7230): fire only, returns iron spit 7225; skewering = iron spit + raw meat (item-on-item, 0 XP) | code | low | cache rows carry `2641=17/2646=20` (unknown secondary gate; wiki lists no quest for rabbit/bird/beast) — register the four rows as data with a fire-only + spit-return output, admission by id list |
| Snails 3369/3371/3373 from thin/lean/fat snail 3363/3365/3367: 12/70, 17/80, 22/95; stop 47/50/56; burnt 3375 | data | low | cache matches |
| Bacon 28640..28648 from raw bacon 28635..28639: 14/68, 24/88, 34/108, 44/135, 54/158; stop 49; burnt 28650..28654; 2 ticks | data (quest-gated in cache 2641=61) | low | Bringing Home the Bacon quest; list as data but keep excluded unless quest gating is ignored |
| Pork pie 28656 (uncooked 28655 = pie shell + 3 bacon): 74 / 210 / 94 | data | low | quest-gated (2641=61) |
| Wilder pie 39889 (raw 39887; half 39891): 90 / 250 / 2 x 1100 | data | low | cache 90/2500 |
| Dinosaur meats 47950/47954/47958 (75, 150 XP), 47962/47966/47970 (81; 155/160/170), 47974/47978/47982 (89; 215); burnt 47984 "Burnt meat" and variants | data | low | Anachronia hunting; cache matches wiki |
| Dairy churn (objects 2096, 10093, 10094, 12011, 25720, 34800, 35931, 85093, 133382; option `Churn`): bucket of milk 1927 -> pot of cream 2130 (21, 18 XP) / pat of butter 6697 (38, 40.5) / cheese wheel 18789 (48, 64); pot of cream -> butter (22.5) / cheese wheel (46); butter -> cheese wheel (23.5); returns empty bucket 1925 for milk (cream pot/butter are consumed); 8 ticks each; no failure | code | high | F2P guide level 38 method; cache records 2130, 6697/25634, 18789/25635/25636; churn is a new object family for the router |
| Cheese 1985 by slicing cheese wheel 18789 with a knife 946 (item options `Slice`/`Slice-all`, 1 tick per slice): 4 XP per wedge; each wheel has 3 lives and each wedge rolls a life-loss chance (low 40 / high 175, req 48, inverted): ~5 wedges average at 48, up to 30 at 99 | code | medium | Cheese wheel page chart; item option, not a station |
| Jug of wine: grapes 1987 + jug of water 1937 -> unfermented wine 1995 (35, 1 XP); 26 ticks after the last squeeze every unfermented jug rolls low 48 / high 352 (req 35) independently: success -> jug of wine 1993 (+200 XP), fail -> jug of bad wine 1991 (0 XP); stop failing at 68; burn-prevention effects do not apply; urns not filled | code | high | F2P guide "extremely fast"; fermentation timer per backpack batch must be bounded and not persisted across logout unless a save block is added |
| Ugthanki kebab chain: bowl 1923 + onion 1957 -> chopped onion 1871; + tomato 1982 -> onion & tomato 1875; + ugthanki meat 1861 -> kebab mix 1881; pitta bread 1865 + kebab mix -> ugthanki kebab 1885 (1 level, 40 XP, success low 118 / high 492 -> fail gives smelling kebab 1883); pitta dough 1863 from flour + water at 58 -> pitta bread 1865 on range (40 XP, stop 37, burnt 1867, 4 ticks); ugthanki meat 1861 from raw 1859 (1, 40 XP, never burns) | data + code | medium | Kebab, Ugthanki kebab, Ugthanki kebab (smelling), Pitta bread; cache rows all present |
| Chocolate cake 1897 = cake 1891 + chocolate bar 1973 or dust 1975 (50, 30 XP, no station); chocolate dust from bar with knife 946 or pestle 233 (1 XP) | data | high | P2P alternate route (chocolate cakes); cache struct 14971 |
| Pizza toppings: plain pizza 2289 + cooked meat 2142/chicken 2140 -> meat pizza 2293 (45, 26 XP); + anchovies 319 -> anchovy pizza 2297 (55, 39); + pineapple ring 2118 / chunks 2116 -> pineapple pizza 2301 (65, 52); pineapple 2114 -> 4 rings (2653=4) or chunks with knife (1 XP); banana pizza 44446 (85, 89: + sliced banana 3162, nuts 12130, curry leaf 5970, cooked chicken) | data | high | Pizza page; cache matches (structs 14972, 14974, 14975) |
| Stew chain: bowl of water 1921 + raw potato 1942 -> incomplete stew 1997 (25); + cooked meat/chicken (struct 14972) -> uncooked stew 2001; cook -> stew 2003 (25, 117 XP, stop 58 / 55 Lumbridge, burnt 2005, 4 ticks; infobox facility Range, Cooking#How to cook says fire too — accept both, record); curry: uncooked stew + spice 2007 or 3 curry leaves 5970 -> uncooked curry 2009 (60); cook -> curry 2011 (60, 280, stop 74, burnt 2013, range or fire) | data | high | Stew, Curry, Uncooked stew/curry; F2P/P2P tables; the 910 Cookables has no stew/curry rows at all |
| Baked potato toppings: baked potato 6701 + pat of butter 6697 -> 6703 (39, 40 XP); + chilli con carne 7062 -> 7054 (41, 15); + cheese 1985 -> 6705 (47, 40); + egg and tomato 7064 -> 7056 (51, 45); + mushroom & onion 7066 -> 7058 (64, 55); + tuna and corn 7068 -> 7060 (68, 10); topping bowl returned as empty bowl 1923 (local assumption: wiki text only says "combine"; cache lists the single output) | data | high | potato pages; cache matches |
| Topping bowls: bowl + garlic 1550 -> chopped garlic 7074 (1); + gnome spice 2169 -> spicy sauce 7072 (9, 25); + cooked meat -> chilli con carne 7062 (9 in cache / 11 on the level-up table, 25 XP in cache; wiki infobox 0); bowl + egg 1944 -> uncooked egg 7076 -> scrambled egg 7078 (13, 50, stop 48, burnt 7090, **range only**, 5 ticks); + tomato -> egg and tomato 7064 (23, 50); bowl + onion -> chopped onion 1871 -> fried onions 7084 (42, 60, stop 77, burnt 7092, range or fire, 5 ticks); bowl + bittercap 6004 -> sliced mushrooms 7080 -> fried mushrooms 7082 (46, 60, stop 90, burnt 7094, range or fire, 5 ticks); fried mushrooms + fried onions -> mushroom & onion 7066 (57, 120 cache; the Fried mushrooms page prose says no XP); bowl + tuna 361 -> chopped tuna 7086 (knife 946 needed per wiki, cache lists no tool); + cooked sweetcorn -> tuna and corn 7068 (67, 204) | data | high | topping pages; all cache rows present |
| Pies missing from preparation: mud pie parts 7164/7166/7168 (pie shell + compost 6032, + bucket of water 1929, + clay 434; 29), garden 7172/7174/7176 (+ tomato, onion, cabbage 1965; 34), fish 7182/7184/7186 (+ trout 333, cod 339, raw potato; 47), admiral 7192/7194/7196 (+ salmon 329, tuna 361, raw potato; 70), wild 7202/7204/7206 (+ raw bear 2136, raw chompy 2876, raw rabbit 3226; 85), summer 7212/7214/7216 (+ strawberry 5504, watermelon 5982, cooking apple 1955; 95); each step 1 XP | data | medium | Pie page; cooking of the finished raw pies is already in Cookables |
| Nettle tea: bowl of water + nettles 4241 -> nettle-water 4237 (1); cook on range/fire -> nettle tea 4239 (20, 52 XP, stop 53, roll low 78 / high 412; burnt result = empty bowl per infobox alt); pour into empty cup 1980 -> cup of tea 4242; milk variants 4240/4243 | data | low | Nettle tea |
| Sinew 9436 from raw beef/wolf/bear/yak/ugthanki on a range only (1, 3 XP, 4 ticks) | data | low | Sinew, Range; struct 14692 |
| Bonfire +10% XP when cooking on a player-lit fire (70755 family); eternal fires give base XP | code | medium | Bonfire#Cooking boost |
| Cooking gauntlets 775: use the per-fish gauntlet stop level (table in 2.3) | data + code | high | Cooking gauntlets |
| Cooking cape 9801/9802/10658 and master cape 31288 equipped: never burn (except raw chompy/oomlie) | code | medium | Cooking cape |
| Lumbridge range 114: `cookmatic` stop levels for 14 foods (2.3) | data | medium | item infoboxes, Cooking range (Lumbridge Castle) |
| Station eligibility expansion: accept every object whose definition has a `Cook`/`Cook-at`/`Cook at`/`Cook-on`/`Cook on` option (see 2.2), classify fire-type (name contains fire/campfire/fireplace/firepit/sulphur/bonfire) vs range-type (range/oven/stove/cooker/clay oven/cooking pot) for the range-only rule and fire burn levels; pin the natural ids used by acceptance (114, 76295, 24283, 24284, 99813, 45319, 2732, 43897/43898, 12269, 21285) | code | high | Range, Fire |
| Cadence: 4 ticks default; per-row override (5 for karambwan/rabbit/crab/potato/plain pizza/scrambled egg/fried onions/mushrooms, 2 bacon, 3 oomlie wrap, 8 churn, 1 cheese slice) | data | medium | infobox `ticks` |
| Eating rows for new foods: sweetcorn 5988 (200 + 10% max LP), desert sole 40293 (1450), catfish 40295 (1500), beltfish 40297 (1650), ghostly sole 55300 (1650), giant crayfish 60682 (2150), tiger shark 21521 (2375, overheal 1000), sailfish 42251 (2400, +10% max), jellyfish 42258 (3 bites 500 -> 42260 -> 42262) / 42267 (3 x 750 -> 42269 -> 42271), minnow 30075 (150), davio 51304 (200), ugthanki kebab 1885 (25% max LP, cap 1750), smelling kebab 1883 (0), ugthanki meat 1861 (200), poorly-cooked bird meat 23060 (200), bacon family, pork pie 28656 (1080 total), wilder pie 39889 (2 x 1100 -> half 39891), dinosaur meats (2700-2800), pot of cream 2130, chocolatey milk 1977, roast rabbit 7223 (320), banana pizza 44446 (2 x 900) | data | high (top fish) / low (rest) | Food, item pages |
| Heal table correction for all existing ordinary rows (engine amount = wiki LP / 10, rounding down) | data | medium | 2.5 |
| Eat delay: pies 0.6 s per bite, everything else 1.8 s (pizza halves 1.8 s) | data | low | Food, Eating |
| `;;nxt cooking` teleports: Lumbridge range (already `;;nxt cook`), Lumbridge farm churn 35931 @ 3226,3294, Al Kharid range 76295 @ 3269,3185, Cooks' Guild 24283 @ 3143,3453,1 | data | medium | scene probe |
| Repair the stale `Native950FishingCookingAcceptance` "Fishing started without tool" assertion (empty the toolbelt in that scenario) | code | high (baseline exit 1) | agent brief; shared with Fishing — smallest possible edit |

## 5. (C) Out of reach (flagged, not to be built)

| What | Blocker |
|---|---|
| Portable range 31042 (+21% XP, 5% double food to bank) | portable skilling station deployment/timer subsystem is not ported; no object family bound |
| Rocktail soup 26313 / sailfish soup 42254 (cooking station 81736 at the player-owned port / Fort Forinthry) | needs ports/fort content and spices 26318; object 81736 is `<unnamed>` in the 950 scene, quest/secondary gate 2641=62 |
| Arc gumbo 37749, shark soup 37752, fish oil, wobbegong oil, great maki 34734 / gunkan 34736, primal feast 48682..48688 | Arc/Anachronia/uncharted-isles content, currencies and gates; primal needs 115 boosted level and extreme cooking potions |
| Cooking urns 20354..59128 | urn charging/teleport UI and Crafting urn creation not bound |
| Bake Pie lunar spell (never-burn pies) | no bound spellbook interface (`BakePie.java` exists for 910 UI only) |
| Cheesecakes 47387..47417, cream cheeses 47425..47431, biscuits, chocolatey milk cheeses | Chef's Assistant quest gate (2641=62/2646=195-198) |
| Bacon family, pork pie, pigswill (2641=61/2646=198) | Bringing Home the Bacon quest gate; keep excluded unless the implementation deliberately ignores cache quest gates |
| Cooked karambwan at level 30 / Karambwanji (2641=62) | Tai Bwo Wannai Trio quest knowledge; the level-1 poison karambwan (80 XP) can be supported as ordinary data |
| Cooked crab meat, fishcake, lava eel (2641=62) | Recipe for Disaster / Heroes' Quest gates |
| Spit-roast rows for jubbly (2641), ogre spit-roast 4267 for chompy 140 XP | quest (Skrach Uglogwee / Big Chompy Bird Hunting) and ogre spit objects not in ordinary scope |
| Brewing (ales/ciders, calquat kegs), gnome cooking (crunchies/battas/bowls/cocktails) | fermenting vat objects, multi-day timers, Gnome Restaurant unlocks |
| Daemonheim foods 18093..18177 / 25570..25589 | Dungeoneering floors |
| Clan citadel cooking plot, Stealing Creation food, protean food 53121..53127, effigies | minigame/instance/treasure-hunter subsystems |
| Fort Forinthry kitchen (-3% burn), Winter Weekend, Livid Farm wish, Milky Milky cow perk, avatar/outfit/urn enhancer bonuses, dwarven army axe, Cook-o-Matic manual quest states | account/perk systems not ported |
| Exact skilling-success low/high burn curves for foods without a published chart | wiki does not publish them; keep the level-interpolated model and say so |

## 6. (D) Prioritised implementation plan

Persistence: none. No new `Native950SkillProgress` bytes are proposed; the wine fermentation batch is
transient (documented local limit: logging out before resolution leaves the jugs unfermented).

### 6.1 Data files to create (`resources/native950/`, all new, owned by Cooking)
1. `cooking-foods-950.tsv` — one row per station-cooked product: `raw, product, burnt, level, xp,
   rangeXp(optional override, beltfish 180), stopRange, stopGauntlets, stopFire, stopFireGauntlets,
   stopLumbridge, station(any|range|fire), ticks, extraOutputs(e.g. 1887 for cake; 7225 for spit meats),
   note`. Rows: every fish/meat/pie/bread/pitta/pizza/cake/potato/stew/curry/scrambled egg/fried
   onions/fried mushrooms/nettle tea/sweetcorn/snail/sinew/poison karambwan/poorly-cooked meat row from
   sections 2.1–2.3 (values = cache 2645/2697, stops = wiki 2.3, `cookmatic` column from 2.3).
   "Never" stops are encoded as 0 (= never stops); unknown as 0 with a note.
2. `cooking-combines-950.tsv` — no-station combinations: doughs are already in
   `Native950ProductionRecipes`; add pizza toppings, chocolate cake/dust, potato toppings (with the bowl
   1923 return output), topping bowls (chopped garlic/spicy sauce/chilli con carne/uncooked egg/egg and
   tomato/chopped onion/sliced mushrooms/mushroom & onion/chopped tuna [tool 946]/tuna and corn),
   incomplete/uncooked stew and uncooked curry, remaining part pies (mud/garden/fish/admiral/wild/
   summer), kebab chain (kebab final step with the 118/492 roll and 1883 failure), nettle-water,
   pineapple ring x4/chunks, sliced banana, skewering (iron spit 7225 + raw rabbit/bird/beast/chompy ->
   7224/9984/9992/7230). Columns: `label, level, xp, inputs(id:n;...), outputs(id:n;...), tools, ticks,
   roll(low/high or -)`. Keep cache level/XP; where the wiki says 0 XP and the cache says 25 (chilli con
   carne) use cache and record it.
3. `cooking-churn-950.tsv` — churn products: `input, output, level, xp, returns(1925 for milk), ticks(8)`
   (6 rows: milk->cream 21/18, milk->butter 38/40.5, milk->wheel 48/64, cream->butter 38/22.5,
   cream->wheel 48/46, butter->wheel 48/23.5).
4. `cooking-wine-950.properties` or a section in the pin file: `wine.ferment.ticks=26`, `wine.low=48`,
   `wine.high=352`, `wine.req=35`, `wine.stop=68`, `wine.xp=200`; `cheese.low=40`, `cheese.high=175`,
   `cheese.req=48`, `cheese.lives=3`, `cheese.xpPerWedge=4`.
5. `cooking-heal-950.tsv` — `item, healLp(wiki), portionOutput, bites, delayMs, special(sweetcorn|kebab|
   overheal:n|overhealPercent:10)` for every ordinary edible product in 2.5 (existing ORDINARY rows +
   new foods).
6. `cooking-fourthpass-950.properties` — SHA-256 pins for every new id: items (raw/cooked/burnt fish
   above, 5986/5988/5990, 40287..40301, 55300/55302/55304, 42249..42273, 21520..21522, 60682/60684/
   60686, 30075..30077, 51304..51308, 10816, 23058, 12535, 23060/23062, 3363..3375, 1997/2001/2003/
   2005/2007/2009/2011/2013/5970, 1550/2169/7074/7072/7062/7076/7078/7090/1944/7064/1871/7084/7092/
   6004/7080/7082/7094/7066/7086/7068/946, 6697/6703/6705/7054/7056/7058/7060/1985/2130/18789/1927/
   1925/25634/25635/25636, 1987/1995/1993/1991, 1863/1865/1867/1869/1875/1881/1883/1885/1861/1859,
   1973/1975/1897, 2293/2297/2301/2118/2116/2114/44446/3162/12130, 7164..7216 parts + 6032/434/1965/
   5504/5982/1955, 4237/4239/4241/1980/4242, 9436, 7224/7225/9984/9992/7230/7223/9980/9988/2878,
   5002, 3142/3146, 775/9801/9802/10658/31288), objects (114, 76295, 24283, 24284, 99813, 45319, 2732,
   43897, 43898, 12269, 21285, 35931, 85093, 10093, 10094, 133382, 2096, 12011, 25720, 34800, 4267),
   sequences (897; add the churn/wine/eat sequences only after a probe confirms their ids — none are
   assumed here), structs 14965, 14969, 14971, 14972, 14973, 14974, 14975, 14692. Generate with a probe
   modelled on `tools/Native950ProductionThirdPassAssetDump.java` (item index 19 shift 8, object 16/8,
   sequence 20/7, struct 22/5) and verify at startup through a new
   `Native950CookingAssets.verifyCacheBindings()`.

### 6.2 Code (files/classes to touch)
1. **New `Native950CookingAssets`** (pins + TSV loaders; same pattern as
   `Native950FishingCookingAssets`) and **`Native950CookingTable`** (immutable rows from
   `cooking-foods-950.tsv`, replacing `Cookables` as the source of levels/XP/stops while keeping
   `Cookables`/`Cooking` as the ActionManager owner). `Native950Cooking.supports/available/choice/start`
   read the table; `Journey` gains: station classification (fire vs range vs Lumbridge 114), gauntlets
   775 and cape 9801/9802/10658/31288 checks, bonfire +10% XP when `Native950Firemaking.isFireObject`,
   per-row ticks (4 default; initial delay = ticks), extra outputs (cake tin, iron spit), and **base XP
   without the 0.4 multiplier** (`addXp(COOKING, row.xp)`; menu preview shows the same value). Keep the
   linear burn model but drive it by the per-station stop level (`chance = 50%*(stop-level)/(stop-req)`
   on ranges, fire adds +5 points as today; stop 0 = never stops: chance floors at a documented minimum
   once `level >= 99`, stated as an approximation in the report).
2. **`Native950Baking`**: fold bread/pizza/cake/pitta into the table (range-only flag, stops 37/68/74/37,
   Lumbridge 34/-/71/-, 4/5/4/4 ticks, tin return) and delete the 0.4 multiplier; keep the class as a
   thin adapter or retire it.
3. **`Native950Cooking.isCookOption/isCookingObject`**: accept `Cook`, `Cook-at`, `Cook at`, `Cook-on`,
   `Cook on` (case-insensitive, hyphen or space) and any object definition carrying one; classify by
   name (fire-type vs range-type); keep the pinned-id guard for the natural stations used by tests;
   bonfires 43897/43898 (`Cook on`) count as player fires only when lit by a player (otherwise base XP).
4. **`Native950Interactions`**: one-line additions — `skillOption` (line 781): `|| ("Churn".equalsIgnoreCase(name)
   && Native950Churning.isChurn(object))`; `processSkillApproach` (after line 864): `else if (Native950Churning.isChurn(object))
   productionMenu.openChoices("Churn", Native950Churning.choices(player, object));`; `itemOnObjectMode`
   (line 1406): churn inputs -> new mode 10; `completeItemOnObject`: mode 10 -> churn choice; `backpack`
   (line 1463 block): one branch `if (Native950Cooking.isSliceOption(itemOption, action.itemId()))`.
   Item-on-item needs no router change: register the combine rows through
   `Native950ProductionRecipes.appendTo` (new `Native950CookingRecipes.appendTo(rows)` called at its
   end) so `Native950Production.pair` finds them; pins for those items must also be readable by
   `Native950Production.verified` — add a one-line fallback in `Native950Production.itemPinned` (line
   232) to consult `Native950CookingAssets` when the production file has no pin (do not edit
   `production-assets-950.properties`).
5. **New `Native950Churning`** (Action on the ActionManager: 8 ticks per item, atomic exchange milk ->
   product + bucket, level gate, bucket-space check before consumption, cancellation on movement/removed
   object; menu offers cream/butter/cheese wheel for milk, butter/cheese for cream, cheese for butter).
6. **New `Native950Wine`**: item-on-item grapes+jug of water -> unfermented wine (1 XP) through the
   production path; a bounded per-player fermentation tracker (`Native950Wine.schedule(player,count)`,
   26 ticks after the last squeeze, resolved on the player's own tick via an existing per-player process
   hook — not a new scheduler) that converts every unfermented wine in the backpack with an independent
   roll (low 48/high 352, req 35, stop 68) into 1993 (+200 XP each) or 1991; if the player logs out
   before resolution the jugs stay unfermented (documented local limit; no save block).
7. **Cheese slicing**: inventory options `Slice`/`Slice-all` on 18789 with knife 946/toolbelt, 1 tick
   per wedge: each wedge gives cheese 1985 + 4 XP and rolls the life-loss chart (low 40/high 175, req 48,
   inverted); the wheel is consumed after three lost lives — implement in `Native950Cooking` via the
   `backpack` router branch above.
8. **`Native950Food`**: replace the `ORDINARY` heal source with `cooking-heal-950.tsv` (engine amount =
   LP/10), add the new items, sweetcorn (`200 + 10% max LP`), kebab (`25% max LP` cap 1750), overheal
   for rocktail/sailfish (+10% max) and tiger shark (+1000) via the `extra` argument, pie 0.6 s delay,
   three-bite jellyfish portions; keep the existing gates.
9. **Dev commands**: `;;nxt cooking` = Lumbridge range (existing `cook` tile), `;;nxt churn` = 3227,3294
   beside churn 35931 (verify a clear tile by probe before use), `;;nxt alkharidrange` = beside 76295 @
   3269,3185.
10. **`Native950CachePreflight`** (and `Native950Bootstrap` if it lists verifiers): register
    `Native950CookingAssets.verifyCacheBindings()` next to the existing entries (line 25..43).
11. **`Native950FishingCookingAcceptance`** line 48: make the no-tool fishing scenario also empty the
    toolbelt (`Native950Toolbelt`) before asserting, unless the Fishing branch already did.

### 6.3 Acceptance checks to add (`Native950CookingFourthPassAcceptance`, Fixture pattern from
`Native950FishingCookingAcceptance` / `Native950ProductionThirdPassAcceptance.station`)
- Every `cooking-foods-950.tsv` row cooks once at level 99 on the correct station type and refuses the
  wrong one (bread/cake/pizza/pies/potato/scrambled egg/sinew on fire 70755 -> refused; rabbit on range
  -> ok); Al Kharid range 76295 (`Cook at`) and eternal fire 2732 (`Cook at`) route through
  `skillOption`.
- XP per success equals the TSV base XP exactly (no 0.4), through `Skills.addXp` (compare against
  `applyExperienceRate`); burnt result gives 0 XP.
- Burn: at `stop` level and above no burns in 200 attempts on a range; with gauntlets 775 lobster at 64,
  swordfish at 80, shark at 94 never burn; without gauntlets shark at 99 can still burn; cape 9801
  never burns; Lumbridge range 114 lobster at 73 and trout at 46 never burn while range 24283 at the
  same level can.
- Cadence: shrimps at level 99 complete every 4 ticks (rabbit 5, churn 8, cheese 1).
- Bonfire: same fish on a player fire gives +10% XP vs range 114; eternal fire 2732 gives base XP.
- Churn: milk -> cream/butter/cheese wheel with bucket returned; full backpack of milk refuses the
  extra bucket before consuming; removed churn cancels; 8-tick cadence.
- Wine: 14 unfermented jugs resolve 26 ticks after the last squeeze into wine/bad wine with 200 XP per
  good jug and none per bad; level 68 never gives bad wine; walking during fermentation does not cancel.
- Cheese: at 48 a wheel yields at least 1 wedge and 4 XP each; at 99 the wheel never yields more than
  30 wedges; knife from the toolbelt suffices.
- Combines: each `cooking-combines-950.tsv` row once (bowls/tin/spit returned; tuna needs knife;
  pineapple gives 4 rings; chocolate cake from bar and from dust; kebab at level 1 can yield 1883).
- Eating: every new food heals the TSV LP/10, sweetcorn 200 + 10% max, kebab 25%, jellyfish three bites,
  sailfish overheal, pie halves 0.6 s, karambwan combo-eat delay retained.
- Cancellation/full-bag: walking, controller change, combat, stale object and full backpack for cake
  (tin) and churn (bucket) leave inputs untouched.
- Unit tests (`tests/modern947/Native950CookingTableTest`): TSV parse/immutability, burn interpolation
  bounds per station (range/fire/gauntlets/Lumbridge), wine and cheese roll bounds, heal conversion
  rounding, every pinned id present in the dumps.

### 6.4 Ordering
1. Data + pins + `Native950CookingTable` + 0.4 removal + stops/gauntlets/cape/station classification +
   `Cook at`/`Cook on` option spellings (fixes every high-severity inaccuracy and the fish/meat/pie/
   stew/curry/sweetcorn/potato rows).
2. Combines (toppings, pizzas, chocolate cake, stew/curry chain, part pies, kebab, nettle) via
   `Native950CookingRecipes`.
3. Churn action + `;;nxt churn`; wine fermentation; cheese slicing.
4. Food heal table + new eat rows; eat delays.
5. Bonfire bonus; Lumbridge `cookmatic` stops; cadence overrides.
6. Acceptance program, stale-assertion repair, unit tests, `reports/cooking.md`.

## Appendix A — Cookables cross-check (current 910 table vs wiki infobox vs 950 cache), generated by crosscheck.py

| Cookables row | raw id | product id (name) | current lvl / burn-stop / XP | wiki lvl / XP / no-burn range / gauntlets / fire | cache 2645 lvl / 2697 XP | flags |
|---|---|---|---|---|---|---|
| RAW_MEAT | 2132 Raw beef | 2142 Cooked meat (burnt 2146 Burnt meat) | 1 / 34 / 30 | 1 / 30 / 34 / - / - | 1 / 30.0 |  |
| RAW_RAT_MEAT | 2134 Raw rat meat | 2142 Cooked meat (burnt 2146 Burnt meat) | 1 / 34 / 30 | 1 / 30 / 34 / - / - | 1 / 30.0 |  |
| RAW_BEAR_MEAT | 2136 Raw bear meat | 2142 Cooked meat (burnt 2146 Burnt meat) | 1 / 34 / 30 | 1 / 30 / 34 / - / - | 1 / 30.0 |  |
| RAW_CHICKEN | 2138 Raw chicken | 2140 Cooked chicken (burnt 2144 Burnt chicken) | 1 / 34 / 30 | (no infobox cached) | 1 / 30.0 |  |
| RAW_UGTHANKI_MEAT | 1859 Raw ugthanki meat | 1861 Ugthanki meat (burnt 2146 Burnt meat) | 1 / 120 / 30 | 1 / 40 / No / - / - | 1 / 40.0 |  |
| RAW_RABBIT | 3226 Raw rabbit | 3228 Cooked rabbit (burnt 7222 Burnt rabbit) | 1 / 34 / 30 | 1 / 30 / 34 / - / - | 1 / 30.0 | fireOnly |
| RAW_BIRD_MEAT | 9978 Raw bird meat | 9980 Roast bird meat (burnt 9982 Burnt bird meat) | 11 / 99 / 62 | 11 / 62 / 99 / - / - | 11 / 62.0 | cache secondary req 2641=17/2646=20, spit |
| RAW_CRAB_MEAT | 7518 Crab meat | 7521 Cooked crab meat (burnt 7520 Burnt crab meat) | 21 / 62 / 100 | 21 / 100 / 62 / - / - | 21 / 100.0 | cache secondary req 2641=62/2646=31 |
| RAW_BEAST_MEAT | 9986 Raw beast meat | 9988 Roast beast meat (burnt 9990 Burnt beast meat) | 21 / 99 / 82 | 21 / 82 / 99 / - / - | 21 / 82.0 | cache secondary req 2641=17/2646=20, spit |
| RAW_CHOMPY | 2876 Raw chompy | 2878 Cooked chompy (burnt 2880 Ruined chompy) | 30 / 99 / 140 | 30 / 100 / - / - / - | 30 / 100.0 | cache secondary req 2641=17/2646=20, fireOnly |
| RAW_JUBBLY | 7566 Raw jubbly | 7568 Cooked jubbly (burnt 7570 Burnt jubbly) | 41 / 49 / 160 | 41 / 160 / {{Unknown}} / - / - | (none) | spit |
| RAW_CRAYFISH | 13435 Raw crayfish | 13433 Crayfish (burnt 13437 Burnt crayfish) | 1 / 34 / 30 | 1 / 30 / 34 / - / - | 1 / 30.0 |  |
| RAW_SHRIMP | 317 Raw shrimps | 315 Shrimps (burnt 7954 Burnt shrimp) | 1 / 34 / 30 | 1 / 30 / 34 / - / - | 1 / 30.0 |  |
| RAW_KARAMBWANJI | 3150 Raw karambwanji | 3151 Karambwanji (burnt 3148 Burnt karambwan) | 1 / 28 / 10 | 1 / 10 / 28 / - / - | 1 / 10.0 | cache secondary req 2641=62/2646=47 |
| RAW_KARAMBWAN | 3142 Raw karambwan | 3144 Cooked karambwan (burnt 3148 Burnt karambwan) | 1 / 120 / 190 | 30 / 190 / 99 / 93 / - | 30 / 190.0 | cache secondary req 2641=62/2646=24 |
| RAW_SARDINE | 327 Raw sardine | 325 Sardine (burnt 323 Burnt fish) | 1 / 38 / 40 | 1 / 40 / 37 / - / - | 1 / 40.0 |  |
| RAW_ANCHOVIES | 321 Raw anchovies | 319 Anchovies (burnt 323 Burnt fish) | 1 / 34 / 30 | 1 / 30 / 34 / - / - | 1 / 30.0 |  |
| POISON_KARAMBWAN | 3146 Poison karambwan | 3144 Cooked karambwan (burnt 3148 Burnt karambwan) | 1 / 20 / 80 | 30 / 190 / 99 / 93 / - | 30 / 190.0 | cache secondary req 2641=62/2646=24 |
| RAW_HERRING | 345 Raw herring | 347 Herring (burnt 357 Burnt fish) | 5 / 41 / 50 | 5 / 50 / 41 / - / - | 5 / 50.0 |  |
| RAW_MACKEREL | 353 Raw mackerel | 355 Mackerel (burnt 357 Burnt fish) | 10 / 45 / 60 | 10 / 60 / 45 / - / - | 10 / 60.0 |  |
| RAW_TROUT | 335 Raw trout | 333 Trout (burnt 343 Burnt fish) | 15 / 50 / 70 | 15 / 70 / 49 / - / - | 15 / 70.0 |  |
| RAW_COD | 341 Raw cod | 339 Cod (burnt 343 Burnt fish) | 18 / 52 / 75 | 18 / 75 / 49 / - / 51 | 18 / 75.0 |  |
| RAW_PIKE | 349 Raw pike | 351 Pike (burnt 343 Burnt fish) | 20 / 53 / 80 | 20 / 80 / 53 / - / - | 20 / 80.0 |  |
| RAW_SALMON | 331 Raw salmon | 329 Salmon (burnt 343 Burnt fish) | 25 / 58 / 90 | 25 / 90 / 58 / - / - | 25 / 90.0 |  |
| RAW_SLIMY_EEL | 3379 Slimy eel | 3381 Cooked slimy eel (burnt 3383 Burnt eel) | 28 / 58 / 95 | (no infobox cached) | 28 / 95.0 |  |
| RAW_TUNA | 359 Raw tuna | 361 Tuna (burnt 367 Burnt fish) | 30 / 65 / 100 | 30 / 100 / 63 / - / - | 30 / 100.0 |  |
| RAW_RAINBOW_FISH | 10138 Raw rainbow fish | 10136 Rainbow fish (burnt 10140 Burnt rainbow fish) | 35 / 60 / 110 | 35 / 110 / 64 / - / - | 35 / 110.0 |  |
| RAW_CAVE_EEL | 5001 Raw cave eel | 5003 Cave eel (burnt 5006 <unnamed>) | 38 / 40 / 115 | 38 / 115 / 74 / - / - | 38 / 115.0 |  |
| RAW_LOBSTER | 377 Raw lobster | 379 Lobster (burnt 381 Burnt lobster) | 40 / 64 / 120 | 40 / 120 / 74 / 64 / - | 40 / 120.0 |  |
| RAW_BASS | 363 Raw bass | 365 Bass (burnt 367 Burnt fish) | 43 / 79 / 130 | 43 / 130 / 79 / - / - | 43 / 130.0 |  |
| RAW_SWORDFISH | 371 Raw swordfish | 373 Swordfish (burnt 375 Burnt swordfish) | 45 / 81 / 140 | 45 / 140 / 86 / 80 / - | 45 / 140.0 |  |
| RAW_LAVA_EEL | 2148 Raw lava eel | 2149 Lava eel (burnt -1 -) | 53 / 53 / 30 | 53 / 30 / - / - / - | 53 / 30.0 | cache secondary req 2641=62/2646=48 |
| RAW_MONKFISH | 7944 Raw monkfish | 7946 Monkfish (burnt 7948 Burnt monkfish) | 62 / 90 / 150 | 62 / 150 / 90 / 87 / 92 | 62 / 150.0 |  |
| RAW_SHARK | 383 Raw shark | 385 Shark (burnt 387 Burnt shark) | 80 / 94 / 210 | 80 / 210 / No / 94 / - | 80 / 210.0 |  |
| BARON_SHARK | 19947 Raw baron shark | 385 Shark (burnt 19948 Baron shark) | 80 / 94 / 210 | 80 / 210 / No / 94 / - | 80 / 210.0 |  |
| GREAT_WHITE_RAW_SHARK | 34727 Raw great white shark | 34729 Great white shark (burnt 34731 Burnt great white shark) | 84 / 94 / 500 | 84 / 212 / No / 94 / - | 84 / 212.0 |  |
| RAW_SEA_TURTLE | 395 Raw sea turtle | 397 Sea turtle (burnt 399 Burnt sea turtle) | 82 / 120 / 212 | 82 / 211.3 / No / - / - | 82 / 212.0 |  |
| RAW_CAVEFISH | 15264 Raw cavefish | 15266 Cavefish (burnt 15268 Burnt cavefish) | 88 / 94 / 214 | 88 / 214 / No / 94 / - | 88 / 214.0 |  |
| RAW_MANTA_RAY | 389 Raw manta ray | 391 Manta ray (burnt 393 Burnt manta ray) | 91 / 120 / 216 | 91 / 216 / No / - / - | 91 / 216.0 |  |
| RAW_ROCKTAIL | 15270 Raw rocktail | 15272 Rocktail (burnt 15274 Burnt rocktail) | 92 / 94 / 225 | 93 / 225 / No / 94 / - | 93 / 225.0 |  |
| RAW_REDBERRY_PIE | 2321 Uncooked berry pie | 2325 Redberry pie (burnt 2329 Burnt pie) | 10 / 100 / 78 | 10 / 78 / 45 / - / - | 10 / 78.0 |  |
| RAW_MEAT_PIE | 2319 Uncooked meat pie | 2327 Meat pie (burnt 2329 Burnt pie) | 20 / 100 / 110 | 20 / 110 / 53 / - / - | 20 / 110.0 |  |
| RAW_MUD_PIE | 7168 Raw mud pie | 7170 Mud pie (burnt 2329 Burnt pie) | 29 / 100 / 128 | 29 / 128 / 63 / - / - | 29 / 128.0 |  |
| RAW_APPLE_PIE | 2317 Uncooked apple pie | 2323 Apple pie (burnt 2329 Burnt pie) | 30 / 100 / 130 | 30 / 130 / 63 / - / - | 30 / 130.0 |  |
| RAW_GARDEN_PIE | 7176 Raw garden pie | 7178 Garden pie (burnt 2329 Burnt pie) | 34 / 100 / 138 | 34 / 138 / 68 / - / - | 34 / 138.0 |  |
| RAW_FISH_PIE | 7186 Raw fish pie | 7188 Fish pie (burnt 2329 Burnt pie) | 47 / 100 / 164 | 47 / 164 / 74 / - / - | 47 / 164.0 |  |
| RAW_ADMIRAL_PIE | 7196 Raw admiral pie | 7198 Admiral pie (burnt 2329 Burnt pie) | 70 / 100 / 210 | 70 / 210 / 94 / - / - | 70 / 210.0 |  |
| RAW_WILD_PIE | 7206 Raw wild pie | 7208 Wild pie (burnt 2329 Burnt pie) | 85 / 100 / 240 | 85 / 240 / No / - / - | 85 / 240.0 |  |
| RAW_SUMMER_PIE | 7216 Raw summer pie | 7218 Summer pie (burnt 2329 Burnt pie) | 95 / 100 / 260 | 95 / 260 / {{Unknown}} / - / - | 95 / 260.0 |  |
| RAW_FISHCAKE | 7529 Raw fishcake | 7530 Cooked fishcake (burnt 7531 Burnt fishcake) | 31 / 100 / 100 | 31 / 100 / 62 / - / - | 31 / 100.0 | cache secondary req 2641=62/2646=23 |
| RAW_POTATO | 1942 Raw potato | 6701 Baked potato (burnt 6699 Burnt potato) | 7 / 120 / 15 | 7 / 15.0 / {{Unknown}} / - / - | 7 / 15.0 |  |
| ROCKTAIL_SOUP | 15272 Rocktail | 26313 Rocktail soup (burnt -1 -) | 93 / 1 / 500 | 93 / 500 / - / - / - | 93 / 500.0 | cache secondary req 2641=62/2646=62, cookingStation |

## Appendix B — probe sources and outputs

Copied under `reports/cooking-audit-probes/`: `CookingCacheProbe.java` (item/object param scan), `CookingSceneProbe.java` (scene stations), `parse_calc.py`/`calc.tsv` (wiki calculator module rows), `parse_infobox.py`/`infobox.tsv` (wiki Infobox Recipe rows), `crosscheck.py`, `items-cat16.txt` (unnoted category-16 items with params), `objects-cook.txt` (objects with Cook/Churn options), `scene.txt` (natural stations in the F2P surface). Run a probe with `s4_probe cooking <file> <Main>`.
