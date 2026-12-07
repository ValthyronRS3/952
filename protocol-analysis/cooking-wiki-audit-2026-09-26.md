# Cooking - RS3 wiki audit (26 Sep 2026)

Worktree `temp/fmcook/wt/cooking`, branch `q/cooking`, baseline `d8e5964`.
Sources (fetched 26 Sep 2026):
- Bucket `recipe` where `uses_skill = Cooking`: 596 rows -> `temp/fmcook/cookwiki/recipes.json`, flattened in
  `cookwiki/recipes-flat.tsv` (level, XP, ticks, facility, noburnlevel, gauntlets, fireburn, firegaunt, cookmatic, quest).
- Raw wikitext (shared cache `temp/fmcook/wiki/`): Cooking, Burnt food, Cooking range (Lumbridge Castle), Cooking cape,
  Template:Skill cape perks, Cooking master cape, Cooking gauntlets, Sous chef's outfit, Modified sous chef's toque,
  Portable range, Brooch of the Gods, Urns, Cooking urn, Skilling success chance, Gnome cooking, Wine of Zamorak,
  Unfermented wine of Zamorak, Nettle tea, Cooked chompy, Cooked jubbly, Raw oomlie, Stew, Beltfish, Shark, Swordfish,
  Bass, every new food's item page, and the 118 item pages behind `cooking-heal-950.tsv`.
- `api.php?action=query&list=embeddedin&eititle=Template:Skilling success chart` (410 pages) to find every published
  skilling-success chart, then each Cooking one; parsed HTML of Lobster (no chart).
- Machine comparison: `cookwiki/cross2.py` over a dump of the loaded tables (`cookwiki/probe/CookDump.java`)
  -> `cookwiki/cross.txt` (before) and `cookwiki/cross-after.txt` (after).

Status legend: MATCH / WRONG (value fixed) / MISSING (feature; built unless marked "not done") / OUT-OF-REACH.

## Station-cooked rows (87 fourth-pass rows)

| Item(s) | Status | Detail |
|---|---|---|
| 78 of 87 rows: level, XP, ticks, noburnlevel, gauntlets, fireburn, firegaunt, cookmatic | MATCH | Bucket/infobox equal to the loaded row wherever the wiki publishes the value |
| Beltfish | WRONG | Wiki 180 XP on a range, 165 on a fire (Beltfish infobox switch); cache stores 165 at every station. Now 180/165 (new `fireXp` column) |
| Sea turtle | WRONG | Infobox 211.3, cache 212 -> 211.3 |
| Cooked oomlie wrap | WRONG | Infobox 36.5 (Cooking page table 110, cache 30) -> 36.5 (item page wins) |
| Poorly-cooked bird meat | WRONG | Infobox 20, cache 30 -> 20 |
| Thin/lean/fat snail meat | WRONG | Infobox ticks 5 (table had 4); cookmatic 44/47/53 were missing -> added |
| Stew | WRONG | Infobox facility "Range"; row allowed a fire (Cooking page prose allows a fire - wiki-vs-wiki conflict, item page wins) -> range only |
| Cooked fishcake | WRONG | Infobox facility "Range"; row allowed a fire -> range only |
| Ghostly sole, poorly-cooked beast meat, cooked sweetcorn, nettle tea, cooked fishcake ticks | MATCH (unpublished) | Bucket ticks "?" - the 4-tick default is kept |
| Summer pie, baked potato stop level | MATCH (unpublished) | noburnlevel "Unknown" |
| Blue blubber jellyfish gauntlets 98 | MATCH | value carries a footnote ref only |

## Burn curves

| Item | Status | Detail |
|---|---|---|
| Cooked chicken | WRONG (approximation replaced) | Cooked chicken page publishes a chart low 128 / high 512; now exact `stat_random` on every station |
| Nettle tea | WRONG | Chart 78/412 and "Cooking on a fire has the same success chance as a range; it is not affected by burn reduction effects" -> chart + `noreduce` flag (gauntlets, cape and Lumbridge ignored). Fourth-pass approximation 18 closed |
| Cooked chompy (skewered, fire) | WRONG | Chart 200/254 (never reaches certainty: 254/255 at 99) replaces the "stop 99" row |
| Shrimps, bread, stew | MISSING (published outside mainspace) | `User:Gaz Lloyd/sandbox/statrandoms` holds Jagex-sourced (DropLogProject jagex=yes) range charts 128/512, 118/492, 68/392. Each reproduces the published stop level exactly (34, 37, 58). Used on ranges; fire keeps the linear model |
| Cooked jubbly, stuffed snake, burnt jogre bones, gnome food (118/492), ugthanki kebab, jug of wine, cheese wheel | n/a here | charts exist; jubbly/snake/jogre/gnome food are not implemented (quest/minigame content); wine/cheese already used their charts |
| Every other food | MATCH (unpublished) | No chart on the item page, raw item page or parsed HTML (checked Lobster parsed HTML; embeddedin list has no other Cooking food); the linear stop-level model stays and is labelled an approximation |
| Cooking cape exceptions | MISSING | "no effect on foods that have a 100% burn rate, such as Raw chompy cooked directly on a fire, or raw oomlie" -> the two always-burn rows now exist and ignore the cape (`always,capefails`) |

## New station rows (Bucket recipes the table did not have)

| Rows | Status | Detail |
|---|---|---|
| Big bass / big swordfish / big shark -> bass/swordfish/shark | MISSING -> built | second infobox on Bass/Swordfish/Shark; cache records list only the normal raw fish, so the rows borrow the record (`via = -id`) |
| Poison karambwan | MISSING -> built | level 1, 80 XP, stop 99 (the product without Tai Bwo Wannai Trio; the quest is not native so cooked karambwan stays open too) |
| Raw oomlie / raw chompy cooked directly | MISSING -> built | always burn, no XP, cape does not help; oomlie gives the wiki message |
| Cooked undead chicken / undead meat / turkey | MISSING -> built | 30 XP, stop 34 (turkey stop unpublished: chicken's 34 used) |
| Bacon, bacon stack/pile/heap/mound, pork pie | MISSING -> built | infobox levels/XP/2 ticks/stop 49; pork pie 74/210/stop 94 range; record gate 2641=61/198 (Bringing Home the Bacon) is enforced automatically only if that quest becomes native - left open now |
| 9 dinosaur meats | MISSING -> built | levels 75/81/89, stops 80/94/99, gauntlets 77/87/94, burnt meat (saur/tops/rex) |
| Giant chinchompa / giant kebbit meat, apex sinew | MISSING -> built | 99 / 420 XP; apex sinew 90 / 20 XP at a range; stop level unpublished (treated as never) |
| Burnt meat from cooked meat | MISSING -> built | level 1, 0 XP (Burnt meat infobox; cape trivia) |
| Cooked chompy from raw chompy on the ogre spit-roast | OUT-OF-REACH | needs the spit-roast object route and Big Chompy Bird Hunting (not native) |
| Cooked jubbly, stuffed snake, marinated/pasty jogre bones | OUT-OF-REACH | Recipe for Disaster / Tai Bwo Wannai Trio partial-quest content, not native |
| Cooked pekin / undead pekin | not done | Arc/holiday item whose Eat option is option 4; low value |
| Blueberry pie, bottle of caramel | not done | limited-event items (Destroy option) |
| Rocktail soup, sailfish soup, shark soup, Arc gumbo, fish/wobbegong oil | OUT-OF-REACH | Deep Sea Fishing hub / The Arc stations not placed natively |
| Primal starter/main/dessert/feast, primal fruit pulp | not done | Anachronia farming produce chain; multi-ingredient range dishes |
| Daemonheim fish and potatoes | OUT-OF-REACH | Dungeoneering-only |
| Food (class 1-5), Creation kiln | OUT-OF-REACH | Stealing Creation |

## Preparation (item-on-item)

| Item(s) | Status | Detail |
|---|---|---|
| Fourth-pass prep rows: level and XP | MATCH | all except chilli con carne |
| Chilli con carne | WRONG | Infobox 0 XP (both recipes); cache 25 -> 0. Second recipe (spicy sauce + minced meat) added |
| Tick cadence of every prep row | WRONG | measured 3 ticks per item on master (delay 2) for rows the wiki gives 2 ticks; now T-1 per wiki ticks: pizza base / anchovy & banana pizza / nettle-water / unfermented wine / chocolate dust / fruit cuts 1, meat pizza 3, the rest 2 |
| Skewering (iron spit + raw rabbit/bird meat/beast/chompy) | MISSING -> built | levels 16/11/21/30, 0 XP (no cache record; hand-authored) |
| Cup of tea (nettle), milky nettle tea, cup of milky tea (2 routes), porcelain cups | MISSING -> built | wiki levels 20, XP 0/1 |
| Minced meat, chocolatey milk | MISSING -> built | minced meat needs a knife (infobox tool) |
| Orange/lemon/lime chunks and slices, watermelon slice | MISSING -> built | knife, level 1, 1 XP |
| Uncooked pork pie | MISSING -> built | cache record |
| God wines (unfermented wine of Zamorak/Guthix/Saradomin) + fermentation | MISSING -> built | 92 Cooking, 1 XP, then "After 30 ticks ... since the first unfermented wine was brewed" -> wine, 200 XP, no failure |
| Raw bacon stacking (2 raw bacon -> stack ...) | not done | same-item pairs are not routable by the shared item-on-item router; the cooking rows for the stacks exist |
| Great maki / great gunkan | not done | records carry an unrecognised gate 2641=62/130; Deep Sea hub content |
| Gnome cooking (crunchies, battas, gnomebowls, cocktails; ~60 recipes) | not done | needs the Gnome Restaurant tutorials (minigame, not native) and ~50 hand-authored recipes with no cache record; side method, left for a follow-up |
| Cheesecakes / cream cheeses / biscuits | OUT-OF-REACH | Chef's Assistant partial completion, quest not native |
| RFD fishcake chain (ground cod/kelp/crab, breadcrumbs) | OUT-OF-REACH | Recipe for Disaster partial completion |

## Dairy, cheese, wine

| Item | Status | Detail |
|---|---|---|
| 6 churn rows | MATCH | Bucket level/XP/8 ticks equal |
| Cheese from a cheese wheel | MATCH | Bucket: 5 cheese, 48, 20 XP = 4 XP per wedge x 5 at level 48; chart 40/175 |
| Jug of wine / bad wine | MATCH | 35, 200 XP, chart 48/352 |
| Jug of wine healing / attack drain | not done | fourth-pass approximation 24, unchanged |

## Boosts, perks, stations

| Item | Status | Detail |
|---|---|---|
| Cooking cape (8 variants), perk "prevents all food from burning" | MATCH | exceptions now modelled (see burn curves) |
| Cooking gauntlets | MATCH | stop levels per infobox |
| Sous chef's outfit | MISSING -> built | 1% per piece + 1% set (6%); gauntlets count as the mitts if the mitts are owned (backpack/bank/worn) |
| Modified sous chef's toque | MISSING -> built | counts as the toque; 5% duplicate food, banked, no XP |
| Portable range | MISSING -> built | Deploy from the backpack (5 minutes), +21% XP, 5% duplicate (10% with Brooch of the Gods), banked (dropped if the bank is full). "Extend existing" not done |
| Brooch of the Gods | MISSING -> built (Cooking part) | doubles the portable range effect; other brooch effects belong to other skills |
| Bonfire +10% | MATCH | |
| Cooking urns (6 tiers) | MISSING -> built | a fifth of base XP, tier food-level limits, 2,000..11,230 fill, 400..2,807.5 teleport XP, leftover to the next urn; fill level persisted in the urn's item charges. Bank auto-teleport, 10-urn limit, urn enhancer and Brooch urn storage not done |
| Lumbridge Castle range (Cook-o-Matic 25) | WRONG | "requires completion of the Cook's Assistant quest" - Cook's Assistant is native, the gate existed (`Native950CooksAssistant.mayUseStation`) but Cooking never called it -> enforced |
| Cook-o-Matic coverage for anchovies, crayfish, chicken, red meats, turkey | MATCH (unpublished) | listed on the range page, no `cookmatic` number published |
| Ramsay pet | MATCH | skilling-pet roll on base XP |
| Cooking/super/extreme cooking potions, spicy stew, chef's delight | MATCH / n/a | potions are implemented by the potions pass and raise the level Cooking reads; chef's delight is brewing (out of reach) |
| Familiars, auras | MATCH (none) | the Cooking page's boost table lists none |
| Fort Forinthry tier-2 kitchen (-3% burn), Livid Farm wish, Winter Weekend | OUT-OF-REACH | Fort / Livid Farm not placed; the event is not live |
| Brewing (breweries, vats, kegs, The Stuff) | OUT-OF-REACH | vats ferment over 2-5 days of real time: needs a persisted per-player vat store and the save schema may not change |
| Bake Pie (lunar spell) | OUT-OF-REACH | Lunar spellbook not ported |

## Tick cadence (T vs T-1)

Measured, not assumed (`temp/fmcook/cookwiki/probe/PrepCadence.java` on master classes):
station cooking already returns T-1 (fourth-pass shrimps cadence stage: 4 ticks); churn 8, cheese 1, correct.
Preparation rows on master: delay 2 -> 3 ticks per item for pie shell, pizza base, meat pizza and chopped onion
(wiki 2, 1, 3, 2). Fixed to T-1; the wikiPass stage measures 2 / 1 / 3 and bacon 2, snail 5.

## Healing

All 113 fourth-pass heal rows: the table value appears next to "heal"/"life points" on the item page
(`temp/fmcook/cookwiki/heal-names.txt`, automated check); the only rows without a match are portion items
(half pies, pizza halves, cake slices, jellyfish bites) whose values come from the parent item's page, which matched.
New rows added from their item pages: bacon family, pork pie, dinosaur meats, giant chinchompa/kebbit meat,
undead chicken/meat, turkey, minced meat.

## Quest gates

| Gate | Status |
|---|---|
| Cook's Assistant -> Lumbridge range | enforced (native) |
| 2641=61 on a record (e.g. bacon 61/198 Bringing Home the Bacon) | enforced via `Native950FletchingGates.gate` if the quest is native; none of the Cooking ones is -> open |
| 2641=62 (karambwan, crab meat, fishcake: Tai Bwo Wannai Trio / Recipe for Disaster; spit meats) | open, as before |
| Family Crest (cooking gauntlets), Big Chompy Bird Hunting, Chef's Assistant, Ghosts Ahoy | not native -> open / not modelled |
