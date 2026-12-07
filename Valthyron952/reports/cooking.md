# Cooking (skill 7) — fourth-pass implementation report

Date: 2026-09-14. Worktree `temp/skills4/wt/cooking`, branch `skill/cooking`, baseline `c1c2df5`.
Specification: `reports/cooking-audit.md` (this pass's audit). Probe sources and their outputs from the
audit stage remain under `reports/cooking-audit-probes/`; the new pin generator is `tools/CookingPinDump.java`.

## 1. Sources

### Wiki (RS3, `https://runescape.wiki`, raw wikitext cached under `temp/skills4/wiki/cooking/`, 202 pages)
Cooking, Cooking/Level up table, Free-to-play and Pay-to-play Cooking training, Calculator:Cooking,
Module:Skill calc/Cooking/data, Cooking burn (Cooking#Burning), Burnt food, **Skilling success chance**,
Food, Eating, Life points, Constitution, Range, Fire, Bonfire, Cooking range (Lumbridge Castle),
Cooking gauntlets, Cooking cape, Pie, Pizza, Cake, Stew, Curry, Uncooked stew/curry, Baked potato and
every potato topping, Wine, Jug of wine, Jug of bad wine, Unfermented wine, Brewing, Dairy churn,
Pot of cream, Pat of butter, Cheese, Cheese wheel, Chocolate bar, Kebab, Ugthanki kebab, Pitta bread,
Sweetcorn, Cooked sweetcorn, Nettle tea, Bread, and the individual item pages for every fish, meat,
pie, pizza, cake, topping and jellyfish named below. Every page in that list was already fetched and
line-checked during the audit stage; section 3 cites the page behind each value.

### Cache (read-only 950 flat cache, `<project>\cache`)
- `dumps/items.txt` and `dumps/objects.txt` for every id named here.
- `reports/cooking-audit-probes/items-cat16.txt` — all 451 un-noted items with production category
  `2640=16` or output category `2696=16`, with `2645` level, `2653` count, `2655..2664`/`2665..2674`
  inputs, `2675..2684` alternative structs and `2697` experience x10.
- `reports/cooking-audit-probes/objects-cook.txt` — all 342 objects with a `Cook*`/`Churn` option and
  their exact option spellings.
- `reports/cooking-audit-probes/scene.txt` — the natural stations in the free-to-play surface.
- `tools/CookingPinDump.java` — regenerates `resources/native950/cooking-fourthpass-950.properties`
  (336 items, 26 objects, 1 sequence, 8 structs, SHA-256 of the raw record).

## 2. What was built

### 2.1 New data files (owned by Cooking, all under `resources/native950/`)
| File | Contents |
|---|---|
| `cooking-fourthpass-950.properties` | SHA-256 pins: `item.<id>` (index 19 shift 8), `object.<id>` (16/8), `sequence.897` (20/7), `struct.<id>` (22/5). 371 pins. |
| `cooking-foods-950.tsv` | 87 station-cooked rows: raw, product, burnt, station (`any`/`range`/`fire`), wiki ticks, the five burn-stop levels (range / gauntlets / fire / fire+gauntlets / Lumbridge), extra outputs, and how the row is checked against the cache record. **Level and base XP are deliberately not stored**: they are read from the cache production record of the product (`2645`, `2697`), so the table can never drift from the cache. |
| `cooking-churn-950.tsv` | The 6 dairy-churn rows (record item, input, real product, returned vessel, 8 ticks). |
| `cooking-heal-950.tsv` | 113 eating rows in wiki life points, with the leftover/next-portion id, the eating delay, percent-of-maximum healing (ugthanki kebab) and overheal (rocktail, sailfish, tiger shark, sweetcorn). |

### 2.2 New classes
- `Native950CookingAssets` — pin verification for all six record kinds, the TSV reader, and
  `verifyCacheBindings()` (registered in `Native950CachePreflight`), which re-hashes every pin at
  startup and refuses to boot if any 950 record changed.
- `Native950CookingTable` — the immutable row/churn model, station classification (`Kind.RANGE`,
  `Kind.FIRE`, `Kind.LUMBRIDGE` for object 114), gauntlet/cape detection and the burn model.
- `Native950CookingRecipes` — 62 new no-station preparation recipes built straight from the cache
  records, appended through `Native950ProductionRecipes.appendTo` so the existing item-on-item router
  and the native Make-X grid find them with no router change.
- `Native950Churning` — the dairy churn action (object option `Churn`, or milk/cream/butter used on a
  churn), on the existing `ActionManager`/`Native950ProductionAction` boundary.
- `Native950CookingItems` — cheese-wheel slicing and wine fermentation, both using the wiki
  skilling-success chart.
- `Native950CookingFood` — the wiki healing table.
- `Native950CookingFourthPassAcceptance` — the new acceptance program.

### 2.3 Rewritten
- `Native950Cooking` is now table-driven end to end (admission, menus, station rule, burn chance,
  cadence, outputs, experience). `Native950Baking` is reduced to a compatibility view over the three
  baked rows so `Native950ProductionThirdPassAcceptance` keeps its meaning; bread, plain pizza and cake
  are ordinary table rows now.

### 2.4 Shared files touched (one line or one branch each)
| File | Edit |
|---|---|
| `Native950Interactions.java` | `skillOption`: `|| Native950Churning.accepts(object,option)`. `processSkillApproach`: one `else if` opening the churn menu. `itemOnObjectMode`: churn input → new mode 10. `completeItemOnObject`: `mode==10` → churn menu. The existing cooking item-on-object branch now calls `Native950Cooking.choices(...)` (a raw item can have more than one product, e.g. raw beef → cooked meat or sinew). `backpack`: one branch for `Slice`/`Slice-all`. |
| `Native950Production.java` | One line in `itemPinned`: fall back to `Native950CookingAssets.item(id)` when `production-assets-950.properties` has no pin (that file was not edited). |
| `Native950ProductionRecipes.java` | One line appending `Native950CookingRecipes.appendTo(rows)`. |
| `Native950ProductionAction.java` | One line calling `Native950CookingItems.produced(player,recipe)` after a completed batch, so making unfermented wine restarts the fermentation timer. |
| `Native950CachePreflight.java` | One line registering `Native950CookingAssets.verifyCacheBindings()`. |
| `Native950DevelopmentCommands.java` | Two `;;nxt` destinations plus the help string. |
| `content/.../actions/Cooking.java` | A `productId` field and a fifth constructor parameter so the native journey can name one exact product. |
| `Native950Food.java` | Admits and values a food from `cooking-heal-950.tsv` when it has a row, and falls back to the 910 `Foods.Food` enum otherwise. |
| `Native950ProductionThirdPassAcceptance.java` | Expected ordinary recipe count 276 → 338. |
| `Native950FishingCookingAcceptance.java` | The stale tool-less assertion repaired (see 6.1). |

All twelve pre-existing files keep their original CRLF line endings and their original formatting; the
whole-file diffs are 1–13 lines each.

## 3. Values, with the wiki citation and the cache evidence

### 3.1 The 0.4 Cooking experience multiplier is removed
**Stated plainly: the inherited local `xp * 0.4` multiplier has been deleted.** It lived in
`Native950Cooking.Journey.cook` (and in the menu preview), in `Native950Baking.foods` and — removed
during the verify stage — on the legacy 910 branch of `content/.../actions/Cooking.java`
(`processWithDelay`, "your nerf after boosts"). That branch is unreachable for a native950 player
(every `isNative950()` call site delegates to the Journey) but it is the same nerf, so it is gone
from every path. Re-checked in the second verify stage: `grep -rn "0\.4" game content` finds no
Cooking multiplier left anywhere — the only remaining `0.4` strings in `Native950Cooking*` are the
doc comments and the acceptance assertion that proves the multiplier is *not* applied. Every other
site that awards Cooking experience was read: `Native950Cooking.Journey.cook` and
`Native950Cooking.choice` (base, +10% on a player-lit fire), `Native950Baking` (a view over the same
rows), `Native950CookingRecipes`/`Native950ProductionAction` (cache `2697`), `Native950Churning`
(cache `2697`), `Native950CookingItems` (4 per cheese wedge, 200 per fermented jug),
`content/.../actions/Cooking.java` (legacy, now un-nerfed), `content/.../actions/SinewCooking.java`
(dead: no call site anywhere in the tree), `magic/lunar/impl/BakePie.java` (unported lunar spell,
910 `Cookables` values, never nerfed) and the lamp/effigy/Dungeoneering awards, which are not
Cooking training. None of them carries a multiplier. Every
completed cook now calls `player.getSkills().addXp(Skills.COOKING, row.xp)` where `row.xp` is
`cache param 2697 / 10`, which equals the wiki base value exactly. Examples (wiki page / cache `2697`):

| Food | Old awarded base | New base | Wiki page | Cache |
|---|---|---|---|---|
| Shrimps 315 | 12 | 30 | Cooking | `2697=300` |
| Bread 2309 | 16 | 40 | Bread | `2697=400` |
| Plain pizza 2289 | 57.2 | 143 | Plain pizza | `2697=1430` |
| Cake 1891 | 72 | 180 | Cake | `2697=1800` |
| Shark 385 | 84 | 210 | Shark | `2697=2100` |
| Sailfish 42251 | (not implemented) | 270 | Sailfish | `2697=2700` |

The account rate inside `Skills.applyExperienceRate` is untouched; the acceptance proves the awarded
delta equals the delta of a direct `addXp(COOKING, row.xp)` at the same state, and that it is *not*
the delta of `addXp(COOKING, row.xp * 0.4)`.

### 3.2 Experience and level corrections that came with the cache-backed table
| Item | Before | Now | Source |
|---|---|---|---|
| Great white shark 34729 | 500 XP | 212 | Great white shark; cache `2697=2120` |
| Rocktail 15272 | level 92 | 93 | Rocktail; cache `2645=93` |
| Raw karambwan 3142 | level 1, stop 120 | level 30, stop 99 (93 with gauntlets), 5 ticks | Cooked karambwan; cache `2645=30`, `2697=1900` |
| Ugthanki meat 1861 | 30 XP | 40 | Ugthanki meat; cache `2697=400` |
| Cooked chompy 2878 | 140 XP from raw chompy | 100 XP from skewered chompy 7230, fire only, iron spit returned | Cooked chompy; cache `2655=7230`, `2697=1000` |
| Sea turtle / manta ray | 212 / 216 | unchanged (cache 212/216; the Sea turtle infobox prints 211.3, the Manta ray infobox prints 216 — the cache stores tenths, so 212 is the retail value for this revision and manta ray agrees exactly) | Sea turtle, Manta ray |
| Poorly-cooked bird meat 23060 | 30 XP | 30 (cache `2697=300`); the wiki infobox says **20**. Cache wins per the brief; the wiki value is recorded here | Poorly-cooked bird meat |
| Chilli con carne 7062 | 25 XP | 25 (cache `2697=250`); the wiki infobox says **0** ("granting no Cooking experience"). Cache wins per the brief | Chilli con carne, Spicy sauce |

### 3.3 Burn-stop levels, per station
The burn curve is still the linear interpolation the earlier passes used (55% on a fire, 50% on a
range at the level requirement, falling to zero), but it is now anchored on the **wiki burn-stop level
of that exact station**, with four extra columns. Values come from `{{Infobox Recipe}}`
(`noburnlevel`, `gauntlets`, `fireburn`, `firegaunt`, `cookmatic`), cross-checked against
`Cooking/Level up table` and the `Cooking gauntlets` page.

Highlights (all in `cooking-foods-950.tsv`): trout 49 (46 Lumbridge), cod 49 range / 51 fire,
sardine 37, tuna 63, rainbow fish 64, cave eel 74 (burnt cave eel corrected from the unnamed 5006 to
**5002**), lobster 74 / 64 gauntlets / 73 Lumbridge (before: a flat 64, which was the gauntlet value),
swordfish 86 / 80 gauntlets (before: 81), monkfish 90 range / 87 range+gauntlets / 92 fire /
90 fire+gauntlets, catfish 86 range / 83 gauntlets / 87 fire+gauntlets (the wiki publishes no plain-fire value, so the
range value is reused), fishcake 62 (before: never),
redberry pie 45, meat pie 53, mud/apple pie 63, garden pie 68, fish pie 74, admiral pie 94 (before:
all pies never stopped), bread 37 (34 Lumbridge), plain pizza 68, cake 74 (71 Lumbridge) — the last
two were a local 99 placeholder. Shark, great white shark, giant crayfish, cavefish and rocktail no
longer stop at 94 by themselves: per the Cooking gauntlets page they **never** stop without gauntlets
and stop at 94 with them. Desert sole 81, beltfish/green blubber 90, blue blubber 98, tiger shark and
sailfish 99, cooked karambwan 93 are gauntlet-only stops as well.

Lumbridge Castle's "Cook-o-Matic 25" (object **114**) now has its own column: shrimps 30, sardine 34,
bread 34, herring 38, mackerel 42, redberry pie 42, cod 46, trout 46, pike 50, meat pie 50, salmon 55,
stew 55, cake 71, lobster 73 (Cooking range (Lumbridge Castle) and the item infoboxes' `cookmatic`).

Cooking gauntlets **775** and any Cooking cape (**9801 / 9802 / 10658 / 31288**) are read from the
equipment container; the cape prevents burning outright (Cooking#Preventing burning).

### 3.4 Cadence
Every row carries the wiki `{{Infobox Recipe}} ticks` value: 4 for fish, meat, pies, bread, pitta,
cake, stew, curry, nettle tea and sweetcorn; 5 for cooked karambwan, cooked rabbit, crab meat, baked
potato, plain pizza, scrambled egg, fried onions and fried mushrooms and the four spit meats; 3 for
the oomlie wrap; 8 per churn item (Dairy churn: "4.8 seconds (8 game ticks) each"); 1 per cheese
wedge. The engine's `ActionManager` waits the returned delay and *then* processes, so an N-tick
cadence is returned as `N-1`; the acceptance measures the real four-tick period for shrimps.

### 3.5 Stations
`isCookOption` now accepts all five retail spellings — `Cook`, `Cook-at`, `Cook at`, `Cook-on`,
`Cook on` — and `isCookingObject` admits any loaded, non-transforming object that carries one of them,
instead of the five hard-coded names. Measured against `objects-cook.txt` (161 objects use `Cook at`,
74 `Cook-at`, 16 `Cook`, 12 `Cook on`), this brings in the **Al Kharid range 76295** (a standard
free-to-play station that did not work at all), the eternal fires **2732**, the cooking pot **2727**,
the bonfires **43897/43898**, the **Cooks' Guild range 21285**, ovens, clay ovens, campfires,
fireplaces, the firepit and the sulphur pit. Fire-vs-range classification drives both the range-only
rule and the hotter fire burn base.

Bonfires: cooking on a **player-lit fire** (`Native950Firemaking.isFireObject`, ids 70755..70769)
pays 10% more Cooking experience (Bonfire#Cooking boost). Eternal fires and every other station pay
the base value, which is what the wiki says.

### 3.6 New cookable rows (everything below is new content, not a correction)
Fish: minnow 30075, davio 51304, desert sole 40293, catfish 40295, ghostly sole 55300, beltfish 40297,
green blubber jellyfish 42258, giant crayfish 60682, tiger shark 21521, blue blubber jellyfish 42267,
sailfish 42251 — i.e. the whole 52→99 pay-to-play training path the guide describes.
Meat: cooked meat from raw wolf 23058, raw pawya 12535 and raw yak 10816 (struct 14965), poorly-cooked
bird 23060 and beast meat 23062, thin/lean/fat snail meat, sinew 9436 (range only, struct 14692), and
the four spit meats (roast rabbit 7223, roast bird 9980, roast beast 9988, cooked chompy 2878) which
are fire-only and return the iron spit 7225.
Other: cooked sweetcorn 5988, stew 2003, curry 2011, scrambled egg 7078 (range only), fried onions
7084, fried mushrooms 7082, nettle tea 4239, pitta bread 1865, wilder pie 39889, and cooked rabbit
3228 now cooks on a range as well as a fire (Cooked rabbit infobox facility "Range, Fire").

### 3.7 Preparation recipes (item-on-item, 62 new rows, all from cache records)
Pie fillings for mud, garden, fish, admiral, wild and summer pies (7164..7216); pizza toppings
(meat 2293 from cooked meat or chicken, anchovy 2297, pineapple 2301 from a ring or chunks, banana
44446); the stew chain 1997 → 2001 → stew and 2009 → curry (spice 2007 x1 or curry leaf 5970 x3);
all six baked-potato toppings; all eleven bowl toppings (chopped garlic, spicy sauce, chilli con
carne, uncooked egg, egg and tomato, chopped onion, chopped tomato, sliced mushrooms, mushroom &
onion, chopped tuna, tuna and corn); the kebab chain (onion & tomato 1875, kebab mix 1881, ugthanki
kebab 1885) and pitta dough 1863 (returning the empty pot and the exact empty water container);
chocolate dust 1975 and chocolate cake 1897; pineapple rings (4 per pineapple) and chunks; sliced
banana; nettle-water 4237; unfermented wine 1995.

### 3.8 Dairy churn
Objects with a `Churn` option (2096, 10093, 10094, 12011, 25720, 34800, 35931, 85093, 133382 — the
same list as the Dairy churn infobox, plus 133382 which the 950 cache adds) now route through
`skillOption`/`processSkillApproach` and through item-on-object. Six rows, all cache-priced:
bucket of milk 1927 → pot of cream 2130 (21 / 18 XP), pat of butter 6697 (38 / 40.5), cheese wheel
18789 (48 / 64); pot of cream → butter (38 / 22.5) or wheel (48 / 46); butter → wheel (48 / 23.5).
Milk returns the empty bucket 1925; cream and butter are consumed whole. 8 ticks each, no failure.
The hidden record items 25634/25635/25636 carry the cream/butter recipes but have no `2989` real
output, so the TSV maps them to the real products 6697/18789.

### 3.9 Cheese wheel slicing
Backpack options `Slice` / `Slice-all` on cheese wheel 18789, needing a knife 946 in the backpack or
on the tool belt, one tick per wedge, 4 Cooking experience and one cheese 1985 per wedge. The wheel
has three lives and each wedge rolls the Cheese wheel page's inverted chart
(low 40, high 175, requirement 48) through the wiki skilling-success formula
`interpolate(level) = low + floor((high-low)*(level-1)/98)`, `chance = interpolate/255.0001`; the
wedge costs a life when the roll fails. That gives about five wedges at level 48 and about ten on
average at 99, matching the page's "around 5 at 48, up to 30 at 99".

### 3.10 Wine
Grapes 1987 + jug of water 1937 → unfermented wine 1995 (level 35, 1 XP, cache record). Every batch
restarts a 26-tick timer (Jug of wine: "When making multiple, time begins after last unfermented wine
is brewed"); when it fires, each unfermented jug in the backpack rolls independently with low 48 /
high 352 at requirement 35 and becomes either a jug of wine 1993 (+200 Cooking XP) or a jug of bad
wine 1991. `interpolate(48,352,68) = 255`, i.e. the chart itself produces the wiki's level-68 stop —
the acceptance proves twenty jugs at 35 produce some bad wine and ten jugs at 68 produce none.

### 3.11 Eating
`cooking-heal-950.tsv` now supplies the healing value, the leftover item and the delay for 113
foods, in wiki life points (the engine stores one hit point per ten life points). This corrects
roughly eighty inherited values — for example shrimps 30 → 20, cod 70 → 45, cave eel 80 → 95,
lava eel 70 → 106, cavefish 200 → 220, great white shark 250 → 210, chilli con carne 140 → 27,
fried mushrooms 50 → 115, tuna and corn 130 → 167, stew 110 → 62, summer pie 110 → 118 — and adds
every new food (desert sole 1450, catfish 1500, beltfish and ghostly sole 1650, giant crayfish 2150,
tiger shark 2375 with up to 1000 of overheal, sailfish 2400 with 10% overheal, sweetcorn 200 plus 10%
of maximum, both jellyfish as three bites through their portion items, roast rabbit 320, the wilder
pie, pot of cream, cheese, chocolate bar). Pies are eaten in 0.6 s per bite (Food: "Eating one piece
of pie only takes 0.6 seconds"), everything else in 1.8 s — the previous rule keyed on the word
"half" in the name, which also caught pizza halves. Ugthanki kebab heals 25% of maximum life points
capped at 1750. Rocktail and sailfish overheal by 10% of maximum. Half a fish pie 7190 is now
reachable: the 910 `Foods.Food` enum gives both the full and half fish pie the id 7188, so the half
had no row at all.

## 4. Commands run and their results

```
source <project>/temp/skills4/tools.sh

s4_probe cooking .../tools/CookingPinDump.java CookingPinDump <out.properties>
  -> item pins: 335, object pins: 26, sequence pins: 1, struct pins: 8; no MISSING, no UNNAMED

s4_probe cooking .../CookingTableProbe.java CookingTableProbe
  -> rows=87, churns=6, verifyCacheBindings OK (every TSV row accepted, none dropped)

s4_probe cooking .../CookingRecipeProbe.java CookingRecipeProbe
  -> prepare rows=79 (17 pre-existing + 62 new), every one reported OK by Native950Production.verified

s4_probe cooking .../CookingTileProbe.java / CookingTileProbe2
  -> walkable dev-command tiles: 3226,3293 beside churn 35931; 3267,3185 beside Al Kharid range 76295

s4_compile cooking                       -> exit 0, zero errors
s4_run cooking com.rs.game.player.client.Native950CookingFourthPassAcceptance  -> PASS (11 PASS lines)
s4_run cooking com.rs.game.player.client.Native950FishingCookingAcceptance     -> PASS
s4_run cooking com.rs.game.player.client.Native950ProductionThirdPassAcceptance-> PASS
s4_test cooking Native950CookingTableTest Native950FishingCookingTest \
                Native950FoodTest Native950ProductionFeedbackTest              -> OK (30 tests)
```

`Native950CookingFourthPassAcceptance` asserts, against the real cache on an embedded channel:
87 rows match the cache level and XP records; all five Cook option spellings and the natural stations
76295 / 2732 / 43897 / 21285 / 24283 / 12269 route; all 87 rows cook at their own station and are
refused at the wrong one; the awarded experience is the base value and not 40% of it, a player fire
pays 10% more and a burnt item pays nothing; 200 lobsters at level 74 never burn, sharks still burn at
99 without gauntlets and never burn at 94 with them, the cape stops burning and the Lumbridge range
stops lobster at 73 while an ordinary range does not; the four-tick cadence; all six churn rows with
the bucket returned, a full-backpack refusal and stale-object cancellation; cheese slicing (level
gate, belt knife, 4 XP per wedge, the wheel used up); wine fermentation (nothing at 25 ticks,
everything at 26, 200 XP per good jug, no bad wine at 68); the new healing values, the three-bite
jellyfish and the pie bite; walking cancellation and full-backpack safety for the two-output cake.

## 5. Persistence

**No persistence change.** No new `Native950SkillProgress` bytes, no save-format change, no player
file written or migrated. Two pieces of state are deliberately transient, in
`player.getTemporaryAttributtes()`:
- the remaining lives of the cheese wheel being sliced (`native950.cooking.cheeseLives`);
- the wine fermentation batch token (`native950.cooking.wineBatch`).

Local limits that follow: logging out mid-wheel gives that wheel three fresh lives, and logging out
before the 26-tick fermentation leaves the jugs unfermented (they ferment on the next batch, or never
if none is made). Both are stated here rather than hidden; adding a version-5 save block for them was
judged not worth the merge cost for two short-lived counters.

## 6. Regressions handled

### 6.1 The stale acceptance assertion named in the brief
`Native950FishingCookingAcceptance` line 48 asserted that fishing must fail with no tool, which the
later tool-belt milestone broke (the belt supplies a small net). Repaired by emptying the belt for
exactly that scenario (`Native950Toolbelt.state(player).clear()`) and restoring it immediately after
(`Native950Toolbelt.restore(player,new int[0])`). No gameplay was changed and every other assertion in
the program is untouched. The program now exits 0.

### 6.2 Counts and tests updated for real behaviour changes
- `Native950ProductionThirdPassAcceptance`: ordinary recipe count 276 → 338 (62 new Cooking
  preparation rows). That program's existing loop then exercises each of them with a real one-batch
  transaction, and it passes.
- `Native950FishingCookingTest`: the burn and cadence assertions were rewritten against
  `Native950CookingTable` rows. The old cadence assertion (3/2/1 ticks by level margin) is wrong per
  the wiki, which publishes a fixed per-food tick count, so it was replaced rather than preserved.
  The endpoints it did test (55% on a fire, 50% on a range at the requirement, zero at the stop level,
  lava eel never burning, shark improving with level) are all still asserted, plus gauntlets, cape and
  the Lumbridge range.
- `Native950ProductionFeedbackTest`: the range-only assertion now tests the `Station` column directly.
- The pre-existing cooking count in `Native950FishingCookingAcceptance` (`>= 40`) rose from 44 to 48.

## 7. Local approximations, stated plainly

1. **Burn curve shape.** The wiki publishes a `{{Skilling success chart}}` (low/high) for only a
   handful of foods (cooked chicken 128/512, chompy 200/254, jubbly 190/244, jug of wine 48/352,
   nettle tea 78/412, ugthanki kebab 118/492, cheese wheel 40/175). For every other food it publishes
   only the level at which burning stops. The linear interpolation from 55%/50% at the requirement to
   0% at the published stop level is therefore an approximation of the real `stat_random` curve; only
   its two endpoints are wiki-exact. The wine and cheese rolls, which do have published charts, use
   the real formula.
2. **Foods that never stop burning.** Shark, sea turtle, manta ray, the jellyfish, sailfish, the wild
   and summer pies and the rest keep a residual chance: the same linear curve is drawn towards a
   virtual stop level of 100 and floored at 1% (`NEVER_STOP_VIRTUAL_LEVEL`, `NEVER_STOP_FLOOR`). The
   wiki gives no number for these; 1% at 99+ is this port's choice, not a retail value.
3. **Cooking cape.** Modelled as "never burns". The Cooking cape page does name three exceptions —
   foods with a 100% burn rate (raw chompy cooked directly on a fire, raw oomlie) and, through a
   bug, raw jubbly. None of those three is a row in this table (the chompy and oomlie rows cook the
   already-skewered/wrapped items 7230 and 2341, and jubbly is not implemented), so the exceptions
   are unreachable here rather than unmodelled; if raw chompy/oomlie/jubbly rows are ever added they
   need a per-row "the cape does not help" flag.
4. **Beltfish experience.** The wiki says 180 on a range and 165 on a fire ("the only fish to provide
   less exp over a fire"). The 950 cache stores a single record at 165, so 165 is used at every
   station, per the brief's cache-wins rule. The wiki's 180 is recorded here as the override candidate.
5. **Cooked oomlie wrap.** The Cooking page table says 110 experience, the item's
   `{{Infobox Recipe}}` says 36.5 and the cache record says 30. The cache value is used, per the
   brief's cache-wins rule; both wiki numbers are recorded here.
6. **Wiki-vs-wiki healing conflicts** are resolved in favour of the item page, and both values are
   kept in the TSV note column: stew 625 (Cooking page table: 500), cooked jubbly 1025 (820), tuna and
   corn 1675 (the Cooked sweetcorn page: 1340), pot of cream 200 (10), lava eel 1325 (1,060),
   roast rabbit 400 (320), cooked fishcake 875 (700), pike 500 (400).
7. **Quest gates in the cache are ignored**, as in every earlier pass: karambwanji, cooked karambwan,
   lava eel, cooked crab meat and cooked fishcake carry `2641=62` (Tai Bwo Wannai Trio / Heroes' Quest
   / Recipe for Disaster) and the four spit meats carry `2641=17`. They were already reachable before
   this pass and stay reachable; the quest system is not ported.
8. **Poison karambwan.** The cache has two records from raw karambwan 3142: poison karambwan 3146 at
   level 1 for 80 experience (the pre-quest result) and cooked karambwan 3144 at level 30 for 190.
   A raw item can only map to one product per station here, so the level-30 record — the cache's
   primary one and the one the previous pass already used — is the row; the level-1 poison variant is
   not modelled because it depends on quest state.
9. **Baron shark 19947 → 19948.** Corrected twice. The implementation stage produced an ordinary
   shark on success and a *Baron shark* on a burn (inverted); the first verify stage fixed the
   products but wrote `via = -385`, claiming the 950 cache holds no production record for the baron
   shark. That claim was wrong — `reports/cooking-audit-probes/items-cat16.txt` line 297 and a fresh
   probe both show item **19948** carrying `2640=16 2645=80 2655=19947 2697=2100`. The row is now an
   ordinary `via = 0` row, so its raw input is validated against the cache record like every other
   row, and its level (80) and experience (210) come from its own record instead of shark 385.
   Products: **Baron shark 19948** on success, **Burnt shark 387** on a burn (Baron shark
   `{{Infobox Recipe}}`: `output1 = Baron shark`, `output1alt = Burnt shark`, `noburnlevel = No`).
   It was excluded before this pass; it now works. The gauntlet stop 94 is the only borrowed value —
   the Baron shark infobox publishes none, so shark's is reused. The `via < 0` alias form stays in
   the loader and the TSV header for a future product the cache does not price, but no row uses it.
10. **Knife requirement on four single-material records.** Chocolate dust, sliced banana, pineapple
    rings and pineapple chunks store no tool param in the cache, but the wiki requires a knife (or a
    pestle and mortar for chocolate). Knife 946 is required, so that the item-on-item pairing has two
    identities; the pestle alternative is not offered.
11. **Chopped tuna 7086** requires no tool, following the cache; the wiki says a knife is needed.
12. **Topping bowls are not returned** when a topping is added to a potato or a pizza. Both the cache
    record and the wiki `{{Infobox Recipe}}` list a single output (e.g. Chilli potato:
    `output1 = Chilli potato`), so the bowl is consumed.
13. **Ugthanki kebab has no failure roll.** The wiki gives low 118 / high 492 with a smelling kebab
    1883 on failure. The recipe is registered through the shared production path, which has no hook
    for a failed output, so the kebab always succeeds. Modelling it needs its own action.
14. **Karambwanji burns into burnt karambwan 3148**, as the previous pass had it; the Karambwanji
    infobox names "Ashes" instead.
15. **Constitution scaling of healing is not reproduced**, matching the rest of this port. The Food
    page's 2 March 2026 update ("Food now restores its full listed value regardless of Constitution
    level") is what is implemented.
16. **Wiki-vs-wiki burn-stop conflicts.** The Cooking page's own table and the item
    `{{Infobox Recipe}}` disagree for several foods (sardine 38/37, trout 50/49, cod 52/49,
    rainbow fish 60/64, cooked slimy eel 58/60, catfish 89/86, monkfish 92/90, cooked karambwan
    Never/99). The infobox is the source the wiki's own `Cooking/Burn level` table is generated
    from, so the infobox value is used everywhere and the table value is recorded in the TSV note.
17. **Cooked fishcake station.** Its infobox says `facility = Range`; the row is registered as `any`,
    as the previous pass had it, because the Cooking page and the 910 table both allow a fire.
18. **Nettle tea burn reduction.** The Nettle tea page says brewing "is not affected by burn
    reduction effects" and that a fire has the same chance as a range. This port applies the ordinary
    station/gauntlet/cape model to it, so a Cooking cape prevents the boil-over and a fire is
    slightly worse. Modelling the exception needs a per-row flag.
19. **Cheese wheel yield.** The implemented chart (low 40, high 175, requirement 48, inverted)
    reproduces the Cheese wheel page's "around 5 [wedges] on average with level 48" exactly
    (5.1 expected wedges); at 99 it yields about 9.6, while the same page's prose estimates
    "roughly 730 wedges per 27-wheel inventory" (about 27 per wheel). The published chart is
    followed; that prose figure is not reproduced.
20. **Cooked crab meat** heals 420 in one bite, per the Cooking page table. The item page instead
    describes five portions of 105 life points each; the portion items are not modelled.
21. **Healing is truncated to whole engine hit points.** The engine stores one hit point per ten
    life points, so a wiki value that is not a multiple of ten loses the remainder: fish pie heals
    58 hit points (580 lp) for a published 587, wild pie 106 for 1,062, summer pie 118 for 1,187,
    plain pizza 43 for 437, cake 33 for 333. This is the engine's granularity, not a table choice,
    and it applies to the inherited 910 values in exactly the same way.
22. **Lumbridge "Cook-o-Matic 25" coverage is only as wide as the published `cookmatic` numbers.**
    The Cooking range (Lumbridge Castle) page lists anchovies, crayfish, chicken, the red meats
    (beef/rat/bear/yak) and the thin/lean/fat snails among the foods with a reduced burn rate, but
    no infobox publishes a `cookmatic` level for any of them, so they get no Lumbridge column and
    therefore no bonus here. In the other direction, cod (46), mackerel (42) and lobster (73) carry
    a `cookmatic` value in their infoboxes while the range page's own list omits lobster; the
    infobox is followed, as everywhere else in this table.
23. **The Cooking gauntlets page's table disagrees with two infoboxes.** It gives catfish
    "Never / 83" on a range and "Never / 87" on a fire, where the Catfish infobox gives
    `noburnlevel = 86`, `gauntlets = 83`, `firegaunt = 87`; and it gives blue blubber jellyfish
    "Never / 97" where the infobox gives `gauntlets = 98`. The infobox wins in both cases, as in
    approximation 16, so catfish stops at 86 without gauntlets and blue blubber at 98 with them.
24. **Jug of wine 1993 has no eating row.** It heals 875 life points and lowers Attack by 2 (Jug of
    wine); the Attack drain has no hook on the wiki heal table, so the jug keeps whatever the 910
    `Foods.Food` enum gives it rather than being moved into `cooking-heal-950.tsv`.

## 8. Remaining gaps

### Not built, in reach of a later pass
- **Skewering** (iron spit 7225 + raw rabbit/bird/beast/chompy → 7224/9984/9992/7230). The 950 cache
  has no production record for the skewered items, so the combination would have to be invented. The
  four spit *cooking* rows are implemented and work if the player already holds skewered meat.
- **Bacon 28640..28648 and pork pie 28656** (`2641=61`, Bringing Home the Bacon) and the **dinosaur
  meats 47950..47982** (Anachronia). Data-only rows; left out as quest/region content.
- **Nettle tea poured into a cup** (4239 → 4242) and the milk variants 4240/4243.
- **Cup/urn charging, `Foods.Food` effects** for garden/fish/admiral/wild/summer pies (the boosts come
  from the 910 enum and were not revisited).

### Out of reach (flagged in the audit, unchanged)
Portable range 31042, rocktail soup 26313 and sailfish soup 42254 (cooking station 81736 is unnamed in
the 950 scene), Arc/Anachronia foods, cooking urns 20354.., the Bake Pie lunar spell, cheesecakes and
cream cheeses (Chef's Assistant gate), brewing and gnome cooking, Daemonheim foods, clan citadel and
Stealing Creation cooking, protean food, the Fort Forinthry kitchen and every account/perk burn
modifier, and the exact skilling-success curves the wiki does not publish.

## 9. Player-facing routes

- Object option `Cook` / `Cook-at` / `Cook at` / `Cook-on` / `Cook on` on any station, and raw food
  used on a station, both open the Make-X menu with every product that raw item can become there.
- Object option `Churn` on a dairy churn, and milk/cream/butter used on a churn, open the churn menu.
- `Slice` / `Slice-all` on a cheese wheel in the backpack.
- Every preparation recipe is reached by using one material on the other, through the existing
  1370/1371 grid.
- `;;nxt cook` (unchanged, Lumbridge range 114), **`;;nxt churn`** (3226,3293 beside churn 35931 on
  the Lumbridge farm) and **`;;nxt alkharid`** (3267,3185 beside range 76295). Both new tiles were
  probe-checked for walkability and adjacency. `;;item`, `;;obj`, `;;npc` are unchanged.

## 10. Verify-stage corrections (adversarial pass, commit after `c6d061d`)

Independent re-fetch of the wiki found eight values that were wrong or that silently contradicted a
published number. All eight are fixed in the data/code and are covered by the acceptance run:

| What | Was | Now | Source |
|---|---|---|---|
| Baron shark row | product = ordinary shark 385, burn = **Baron shark 19948** (inverted: a burn handed the player the cooked fish) | product = Baron shark 19948, burn = Burnt shark 387 (the `via < 0` alias this stage introduced was withdrawn in the second verify stage, see 11) | Baron shark `{{Infobox Recipe}}` |
| Roast rabbit 7223, roast bird meat 9980, roast beast meat 9988 | never stop burning (1% floor) | stop at 99 | each item's `noburnlevel = 99` |
| Cooked chompy 2878 | never stops burning | stops at 99 | Cooking page table (the fire infobox publishes none) |
| Catfish fire columns | stopFire 87 / stopFire+gauntlets 83 | stopFire 86 (= range, unpublished) / stopFire+gauntlets 87 | `firegaunt` is defined by `Module:Infobox Recipe` as "stop burning on a fire **with cooking gauntlets**" |
| Cooked slimy eel stop | 58 (Cooking page table) | 60 (infobox), table value kept in the note | Cooked slimy eel `{{Infobox Recipe}}` |
| Lava eel healing | 1,060 | 1,325 | Lava eel item page (the report's own "item page wins" rule) |
| Roast rabbit healing | 320 | 400 | Roast rabbit item page |
| Cooked fishcake healing | 450 (an inherited 910 value matching neither wiki page) | 875 | Cooked fishcake item page |

Also in the verify stage:
- `content/.../actions/Cooking.java` line 338 lost its `* 0.4` (see 3.1).
- `Native950CookingAssets.verifyCacheBindings()` now compares the loaded row counts with the number
  of lines in each TSV, so a row the loader drops silently fails the boot check instead of vanishing.
- `Native950CookingTable.Row` gained a `record` field (the production record a row reads its level
  and XP from) and the foods TSV gained the `via < 0` alias form; the acceptance checks level/XP
  drift against `row.record`.
- Counts corrected in this report: 62 (not 61) new preparation recipes, 79 (not 78) "Prepare" rows,
  336 item pins / 371 pins in total.

## 11. Second verify-stage corrections (adversarial pass after `d9ffab9`)

The whole table was re-checked mechanically against a fresh fetch of the RS wiki: every one of the
87 rows' product page `{{Infobox Recipe}}` (level, base experience, ticks, `noburnlevel`,
`gauntlets`, `fireburn`, `firegaunt`, `cookmatic`) compared against the values the loader actually
produces from the cache, and every heal row compared against its item page. 75 station-cooked
products, 43 preparation recipes and 91 heal rows were compared this way. What that found:

| What | Was | Now | Source |
|---|---|---|---|
| Redberry pie 2325 / 2333 | 100 lp per bite | **125** | Redberry pie ("restores 250 in total, 2 bites each healing for 125") |
| Meat pie 2327 / 2331 | 200 | **250** | Meat pie ("each half heals 250 life points") |
| Apple pie 2323 / 2335 | 300 | **375** | Apple pie ("Eating half an apple pie heals 375") |
| Fish pie 7188 / 7190 | 470 | **587** | Fish pie ("1,174 in two bites, 587 per each bite") |
| Admiral pie 7198 / 7200 | 700 | **875** | Admiral pie ("1,750 at maximum in two bites, 875 per bite") |
| Wild pie 7208 / 7210 | 850 | **1,062** | Wild pie ("Each slice heals 1,062, 2,124 for the whole pie") |
| Spicy sauce 7072 | 225 | **200** | Spicy sauce ("It heals 200 life points") |
| Egg and tomato 7064 | 575 | **460** | Egg and tomato ("It heals 460 life points") |
| Baron shark row `via` | `-385` (alias; skipped the raw-input check) | `0` — the cache *does* hold record 19948 | `items-cat16.txt` line 297 and a fresh probe |

The six pie corrections are one systematic inherited error: each of those six was carried over from
the 910 `Foods.Food` enum at exactly 0.8 of the published value, while garden pie (425), summer pie
(1,187) and wilder pie (1,100) had already been rewritten from the wiki and were right. They are the
only rows of the 91 that disagreed with their item page.

Everything else in section 3 held up. The remaining disagreements found are wiki-internal, are
resolved the same way as the rest of the table (infobox wins) and are now written down as
approximations 21–24: the Lumbridge `cookmatic` coverage, the Cooking gauntlets page's catfish and
blue blubber rows, the whole-hit-point truncation of healing, and the jug of wine's missing heal row.
Two cache-vs-wiki experience disagreements that were not recorded before are now in 3.2:
poorly-cooked bird meat (cache 30, wiki 20) and chilli con carne (cache 25, wiki 0).

The acceptance program gained eight per-bite heal assertions (`eat(2325,12)` … `eat(7064,46)`) so
the corrected pie and bowl values cannot drift back.
