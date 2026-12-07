# Fletching (skill 9) — fourth-pass audit, 2026-09-13

Worktree `temp/skills4/wt/fletching`, branch `skill/fletching`, baseline `c1c2df5`. Audit stage only: no gameplay code was changed. Probe sources and the generated evidence tables live under `reports/fletching-audit/` in this worktree (copies of `temp/skills4/out/fletching-probe-src/` plus the re-run dumps `cache-records-raw.txt`, `cache-records-main.txt` and `current-recipes.txt` produced during this audit; all numbers below were re-derived from those re-runs, not copied from an earlier draft).

## 0. Summary

* The current native Fletching registry is the 2017-era `Fletchables` enum (94 rows) plus 12 cache-driven bolt-tip rows. Every enum row was compared with the paired 950 cache production records (param family 2640..2698/2989) and with the current RuneScape Wiki. **The 950 cache is post "Mid-Game Rebalance" (20 July 2026)**: items are named `Shaft`, `Headless shaft`, `Longbow (unstrung)`, acadia/orikalkum/necronium/bane/elder-rune crossbow parts exist, and levels/XP match the wiki as it stands today. The enum rows are pre-rebalance private-server values: **83 of the 94 enum rows carry a wrong level and/or wrong base XP, 6 shaft rows (oak, willow, maple, yew, magic, elder) carry wrong output quantities, and 54 of the 106 recipes (every knife-carving, bolt/dart-feathering and bolt-tip row) use the wrong tick timing** (recount of table A.2: 83 / 6 / 54). Only the 12 bolt-tip rows and the gem-bolt/pearl/topaz/barbed/ruby/diamond/dragon/onyx/opal/silver rows are right on level and XP.
* The 950 cache holds **652 production records with category 19 (Fletching)**; after removing noted variants and the 91 Dungeoneering records, **344 in-scope records** remain (`reports/fletching-audit/cache-records-main.txt`). The current registry covers 108 of them (106 recipes); **236 are not exposed**. Of those, **137 are ordinary or unlock-gated retail recipes that the existing `Native950Production.Recipe` path can carry as data rows** (section 5): acadia bows, teak/acadia/elder stocks, teak/acadia/mahogany shafts, all off-hand and 2h crossbows, orikalkum→elder rune crossbows/arrows/bolts, dark arrows, elder and eternal magic shafts, all wood boxes, 100–105 eternal magic/primal bows, crossbows, ammunition and the inert wand/orb/staff, bakriminel bolts, ascension/ascendri bolts, mithril grapple, kebbit bolts, sagaie/bolas, dinarrows and the Anachronia arrows, ogre/brutal/broad ammunition, ogre composite bow, blurite off-hand/2h. The reader needs three small fixes (alias XP, per-item XP flag, missing-XP records) plus alternative-struct and gate support. The remaining 99 records are retail systems out of reach (section 6).
* Out of reach (unbound UI or systems): eternal magic/primal Mk.1–5 upgrades and martial sacrifice (unfinished fletching item + fletching workbench progress), masterwork bow, scrimshaw (player-owned port), Death Lotus darts, blisterwood (quest), bakriminel proximity rule (bloodwood tree in the Wilderness), portable fletcher bonuses, crystal knife/beaver tool substitutes, dungeoneering fletching.

## 1. Current implementation inventory (what exists today)

### 1.1 Code paths on the native (950) client

| Surface | File | Behaviour today |
|---|---|---|
| Recipe registry | `game/com/rs/game/player/client/Native950Production.java` (`recipes()` lines 176–197) | Iterates `Fletchables.values()`; skips `getSelected()==17754`, names starting `BROAD_`, containing `BANE`, starting `SAG`, `BOLAS`, `BAKR`, `ASCEN`. For every product index builds `Recipe("Fletch <ENUM> <i>", FLETCHING, level[i], xp[i]*amount, anim, delay=1, inputs, outputs, tools)`. Amount rules come from `Fletching.getAmountProduced` (15 shafts for logs 1511, 30 oak, 45 willow, 60 maple, 75 yew, 90 magic, 105 elder; 15 for headless/arrows; 10 for bolts/darts; 1 otherwise). Knife rows pass the knife as a tool (tool belt accepted), everything else consumes `selected × amount`. |
| Cache-driven rows | `game/com/rs/game/player/client/Native950ProductionRecipes.java` line 18–22 | `Cut bolt tips` for 45, 9187, 46, 9188, 9189, 9190, 9191, 9192, 9193, 9194, 31867 through `Native950CraftingAssets.product(...)` (animation 886, delay 2, chisel 1755) plus a hand-built oyster-pearls (413 → 24×46) row copied from the single-pearl record. |
| Cache reader | `game/com/rs/game/player/client/Native950CraftingAssets.java` `product()` lines 48–84 | Reads 2640 (category 19 = Fletching), 2641 must be 0, 2989 real output, 2645 level, 2653 output count, **2697 base XP×10 from the *output* item**, 2655..2664/2665..2674 inputs, 2675..2684 alternative structs (picks exactly one `preferred` item instead of registering alternatives), 2650..2652 tools. Rejects any record with a secondary requirement (2641≠0), any record whose output lacks 2697 (`xp<0` → null; affects the 0-XP bakriminel/sagaie shaft records), and any item/struct that is not pinned in **`crafting-summoning-assets-950.properties`** (`item()`/`pin()` read that file only, so Fletching rows added through this reader cannot be pinned in a Fletching-owned file without a Fletching-owned reader). |
| Recipe execution | `Native950Production.Recipe` (`refusal`, `complete`), `Native950ProductionAction` | Level, tool (backpack or tool belt via `Native950Toolbelt.has`), material and space checks before an atomic `Native950Skilling.exchange`; `Skills.addXp(skill, xp)` per completed batch; `processWithDelay` returns `recipe.delay`; `ActionManager` adds the delay and decrements per tick, so **delay d = one batch every d+1 ticks**. Animation `recipe.animation` (−1 = none) set per completion. Cancellation on walk/teleport/lock via `Recipe.ready`. |
| Routing | `Native950Interactions.itemOnItem` (line 1359) → `Native950Production.pair(a,b)`; backpack option (line 1548–1556) → `Native950Production.inventoryRecipes(item, option)` for options Craft/Fletch/String/Tip/Feather (any Fletching recipe using the item as an ingredient); `Clean` handled separately. | Knife+logs, logs "Fletch", shaft "Feather", headless "Tip", unstrung "String", crossbow string on unstrung crossbow, limbs on stock, feathers on unf bolts/dart tips, tips on bolts all reach the menu today. |
| Menu | `Native950ProductionMenu.open()` → native 1370/1371 Make-X (`Native950ProductionUiCatalog`, `production-ui-catalog-950.properties`) with fallback 1188 dialogue | `match()` requires the catalog display's output (2989) to equal the recipe output and every 2655.. material of the display to be a recipe input/tool; quantity bound `min(60, materials)`. Fletching categories present in the catalog: 6947 Normal Wood, 6949 Oak, 6950 Willow, 6951 Teak, 6952 Maple, 13276 Acadia, 6953 Mahogany, 6954 Yew, 6955 Magic, 7994 Elder, 6533 Eternal Magic, 6948 Achey, 6957 Other; 6960 Join Crossbows, 6959 String Crossbows; 13202 Feather Arrows, 6967 Feather Bolts, 6968 Feather Darts; 11348 Tip Core Metal Arrows, 11350 Tip Other Arrows, 11349 Tip Ogre Arrows, 13193 Tip Gem Bolts, 13195 Tip Other Bolts, 11727 Tip Bakriminel Bolts, 13201 Other Ammo; 6961 Bolt Tips; 6969 (bakriminel shafts/bolts). |
| Pins | `resources/native950/production-assets-950.properties` | 396 item pins, 38 sequence pins (363, 364, 886, 897, 6671–6677, 19516, 22774–22783, 24938–24940, 24943, 24945–24958), structs 14969/14972. `Native950Production.verified()` refuses unpinned items/sequences. All 106 current Fletching recipes verify (`CurrentFletchingProbe`: `TOTAL fletching recipes=106 unverified=0`). |
| Dev commands | `Native950DevelopmentCommands` | `;;item`, `;;nxt level 9 <lvl>`, `;;nxt skilling`. No Fletching-specific teleport. |
| Tools | `toolbelt-950.json` | Knife 946 and chisel 1755 are tool-belt items. |
| Acceptance | `Native950ProductionAcceptance` (knife+logs Make-5, headless/bronze arrows 15-batches), `Native950ProductionUiAcceptance` (native Make-X, oak shafts alias 34672, arrow tipping 60-cap), `Native950ProductionThirdPassAcceptance` (sapphire bolt tips) | Baseline results on this worktree (compiled with `s4_compile fletching`): `Native950ProductionUiAcceptance` PASS (102 ticks), `Native950ProductionThirdPassAcceptance` PASS (613 ticks), `Native950ProductionTest` OK (9 tests). **`Native950ProductionAcceptance` FAILS at baseline** with `Make5 must stop after three logs and retain knife`: its first check drives the retired 1188 choice path (`f.choose(0);f.choose(1)`) while the native Make-X now opens for knife+logs. This is a pre-existing regression the implementation must repair (drive the native grid like the UI acceptance does). |
| Unit tests | `tests/modern947/Native950ProductionTest.java` | `originalFletchingBatchAndRecipeLevelsAreRetained` pins the wrong values (`Fletch REGULAR_BOW 0` = 15 shafts for **12 XP**; the wiki/cache value is 5). Must be rewritten with the audited numbers. |

### 1.2 Original 910 classes still compiled but not on the native path

`content/com/rs/game/player/actions/fletching/Fletching.java` (old `Action` with portable-fletcher 10% log save, karate-fletch cosmetic, Master Fledger perk, 1.1× portable XP), `FletchingRs3Dialogue.java` (910 interface 1370 category ids), `BoltTipFletching.java`/`defs/BoltTips.java` (old gem→tip table with Crafting-sized XP, superseded by the third pass), `quickshaft/*`, `CMLFletching.java`, `Bamboo.java`, `ProteanFletching.java`, `DungeoneeringFletching*.java`, dialogues `FletchingD`, `BoltTipFletchingD`, `FletchOnyxD`, `FletchHydrixD`. None of these is reached from `Native950Interactions`; they only matter as the source of `Fletchables` (levels/XP/animations) consumed by `Native950Production`.

### 1.3 Mechanics summary (current)

* Success is deterministic (no fail/burn mechanic exists in retail Fletching either).
* Every batch: delay 1 (2 ticks) for all enum rows, delay 2 (3 ticks) for bolt tips; initial `setActionDelay(1)`.
* XP per batch = enum `xp[i] × amount`; base XP is passed to `Skills.addXp` unmodified (correct pipeline).
* Quantity: Make-X 1..60 batches, rechecked per completion; 15 shafts/arrows, 10 bolts/darts per batch (retail semantics for those families are right).
* Only feather 314 and bowstring 1777 are accepted; the cache alternative structs (any coloured feather; fungal bowstring) are ignored.
* No quest/unlock gates are modelled; the enum simply omits broad/bane/bakriminel/ascension/sagaie/bolas rows.

## 2. Retail content enumerated from the wiki

Wiki pages fetched with `s4_wiki fletching "<Page>"` into `temp/skills4/wiki/fletching/` (248 files) and parsed with `reports/fletching-audit/wiki_recipes.py` (every `{{Infobox Recipe}}`/`{{Feather recipes}}` with a Fletching skill requirement → `wiki-recipes.txt`, 190 recipe rows). Pages relied on:

Fletching; Fletching/Level up table; Fletching/Experience table; Pay-to-play Fletching training; Free-to-play Fletching training; Calculator:Fletching; Calculator:Fletching/Gems to bolt tips; Bows; Shieldbow (bow type); Longbow (bow type); Shortbow (bow type); Shaft; Headless shaft; Elder shaft; Elder headless shaft; Eternal magic shaft; Eternal magic headless shaft; Arrows; Arrowheads; Bolts; Unfeathered bolts; Bolt tips; Darts; Dart tip; Javelins; Bowstring; Fungal bowstring; Crossbow string; Crossbow stock; Crossbow limbs; Crossbow; Off-hand crossbow; Feather; Ogre arrow; Ogre arrow shaft; Flighted ogre arrow; Wolf bone arrowheads; Brutal arrows; Bronze/Black/Rune brutal; Ogre composite bow; Broad arrow; Broad arrowheads; Broad-tipped bolts; Bakriminel bolts; Bakriminel bolt shafts; Opal/Hydrix bakriminel bolts; Ascension bolts; Ascendri bolts; Bane arrows; Kebbit bolts; Long kebbit bolts; Mithril grapple; Mithril grapple (unf); Sagaie; Bolas; Bundle of bamboo; Wood box; Oak/Elder/Eternal magic wood box; Portable fletcher; Beaver; Fletching workbench; Unfinished fletching item; Bloodwood tree; Masterwork bow; Log shavings; Death Lotus dart; Royal crossbow; Stalker arrow; Dark arrow; Dark arrowheads; and the per-item pages for every unstrung/strung bow (normal→eternal magic), every stock (wooden→eternal magic), every unstrung/strung/off-hand/2h crossbow (bronze→primal, blurite), every arrow (bronze→elder rune, dragon, dark, primal), every bolt (bronze→elder rune, silver, blurite, gem-tipped, primal), every bolt tip, every dart and off-hand dart.

Retail ordinary training (per wiki, levels 1–110): shafts from every log (1/10/20/30/40/50/60/70/80/90, 15..60 per log, 5..22.5 XP); headless shafts 1 (15 per action, 15 XP); shortbows/longbows normal 1/5, oak 10/15, willow 20/25, maple 40/45, acadia 50/55, yew 70/75, magic 80/85, elder 90/95, eternal magic 100/105 (carving XP = stringing XP except eternal magic 90/50 and 106/58.5); stocks wooden 3, oak 13, willow 23, teak 33, maple 43, acadia 53, mahogany 63, yew 73, magic 83, elder 93, eternal magic 103; crossbows joined (stock+limbs, 2× stock XP) and strung (crossbow string, stock XP) at the stock level, each with main-hand, off-hand and 2h variants, plus blurite 16 (quest) and dragon 63 (200/100 XP); arrows bronze 1, iron 10, steel 20, mithril 30, adamant 40, rune 50, orikalkum/dragon 60, necronium/dark 70, bane 80, elder rune 90, primal 100 (15 per action, 1.3..20 XP each); bolts bronze 3, iron 13, blurite 16, steel 23, mithril 33, adamant/silver 43, rune 53, orikalkum 63, necronium 73, bane 83, elder rune 93, primal 103 (10 per action) and gem tipping opal 11, jade 26, pearl 41, topaz 48, barbed 51, sapphire 56, emerald 58, ruby 63, diamond 65, dragonstone 71, onyx 73, ascendri 80, bakriminel 89–99; bolt tips 11..80 (12 per gem, onyx 24, hydrix 36, pearl 6/24); darts bronze 11, iron 22, steel 37, mithril 52, adamant 67, rune 81, dragon 95 with off-hand twins; ogre arrows 5, brutals 7..77 (6 per action), broad arrows 52/bolts 55 (Slayer unlock); wood boxes 1..100 (6 logs each); mithril grapple 59; ascension bolts 90; javelins are **not** fletchable in RS3 (drop/shop only, `Javelins` page).

Timing (wiki `ticks` fields, `Pay-to-play Fletching training` general notes): knife carving of shafts/bows/stocks 3 ticks; stringing bows and crossbows 2; joining stock+limbs 2; feathering shafts 2; tipping arrows 2; feathering bolts and darts 1; gem-tipping bolts 2; bolt tips 4; wood boxes 4; ogre shafts/flighted/ogre arrows/brutals 2; bakriminel 2; ascension 2. Make-X caps at 60 batches (`Headless shaft`).

## 3. Cache decoding (950 identities and numbers)

Probe `reports/fletching-audit/FletchingProbe.java` (run: `s4_probe fletching <path>/FletchingProbe.java FletchingProbe 19`) scanned every item definition with param `2640 == 19`: 652 records, 435 after removing noted variants, 344 outside Dungeoneering (`fletching-records-clean.txt`, `main.txt`, `dung.txt`). Findings the implementation must rely on:

1. **Category/aliases.** Real products carry their own record (`2989` absent). Shafts from higher logs are alias records whose `2989` points at 52: 34672 oak (lvl 10, 20 shafts, 7.5 XP), 34673 willow (20/25/10), 63267 teak (30/30/11.2), 34674 maple (40/35/12.5), 41378 acadia (50/40/13.7), 63268 mahogany (60/45/15), 34675 yew (70/50/17.5), 34676 magic (80/55/20), 34677 elder (90/60/22.5). **The alias record carries its own `2697`** (e.g. 34672: `2696=19 2697=75`); the output item 52 has `2697=50`. `Native950CraftingAssets.product` reads the output item's 2697, so it would report 5 XP for every log tier — the reader must prefer `d.getCSOpcode(2697, reward2697)`.
2. **Per-item vs per-batch XP.** `2697` is per *batch* on records without param `2686` (shafts, elder/eternal shafts, bows, stocks, crossbows, bolt tips, wolf bone arrowheads, kebbit bolts, wood boxes) and per *item* on records with `2686` (headless shafts, arrows, bolts, gem/bakriminel bolts, darts, ogre/brutal/broad arrows, sagaie, grapple). Verified against the wiki for every family (`reports/fletching-audit/audit_tables.py`). Batch XP = `2697/10 × (2686 present ? 2653 : 1)`.
3. **Inputs are per unit** (`2665..=1`) on per-item records; batch consumption = `amount × 2653` (15 heads + 15 headless shafts, 10 unf bolts + 10 feathers, 6 flighted + 6 nails). On per-batch records inputs are already per batch (1 log → 15 shafts; 6 logs → wood box).
4. **Alternative structs**: 14981 = one feather of {314, 10090, 10088, 10089, 10087, 10091, 11525}; 14982 = four feathers per ogre shaft (same set); 43672 = {1777 Bowstring, 53088 Fungal bowstring}. The reader needs a `preferred` item to admit a struct (pass 314 / 1777).
5. **Secondary gates**: `2641=61 2646=8` on blurite crossbows/bolts and jade bolts (The Knight's Sword); `2641=62 2646=44` ogre shafts/flighted/ogre arrows/wolf bone arrowheads (Big Chompy Bird Hunting); `2641=62 2646=7` brutal arrows (Zogre Flesh Eaters); `2641=62 2646=6` ogre composite bow; `2641=62 2646=50` broad arrows/bolts (Slayer unlock); `2641=62 2646=5` Dungeoneering; `2641=64` eternal magic/primal Mk upgrades (workbench progress); `2641=17` fletch-and-burn protean. The current reader rejects all of these; `Native950SmithingAssets` already shows the pattern of admitting a specific `2641/2646` pair.
6. **Tools**: 946 knife on every carving record and wood box; 1755 chisel on bolt tips and wolf bone arrowheads; none on stringing/feathering/tipping. Both tools are tool-belt items.
7. **Quantities**: 15 shafts (52), 20/25/30/35/40/45/50/55/60 by log, 15 elder shafts (47549), 30 eternal magic shafts (58101); 15 headless/arrows; 10 bolts/darts; 6 ogre/brutal; 4 ogre shafts and wolf bone heads; 12 gem tips (onyx 24, hydrix 36, pearl 6, pearls 24); 1 bow/stock/crossbow/box.
8. **Dumps cross-check**: all 318 in-scope ids appear in `dumps/items.txt` under the expected names (`not in dumps: []`, `reports/fletching-audit/pins-needed.txt`). Stations: bloodwood tree objects 4135/18493/19153/24263, portable fletcher objects 106598/106599, achey trees 2023/29088–29090, spinning wheels 2644 etc., NPC Hickton 575, Beaver 6808/9475. `Fletching workbench` objects exist in the 950 object dump: 114907, 125717, 125718, 128564, 131891, 131892, 131893 (plus generic `Workbench` ids 540/609/610/3402/...); they are only required for the martial Mk.5 upgrades (section 6).
9. **Wiki vs cache disagreements (cache wins, both recorded):** none for levels/quantities of ordinary content. XP: `Elder shaft` item page says 20 XP, the `Fletching` page and cache say 22.5; `Fletching` page lists Primal arrow 9.8 each, item page and cache say 20 each; `Black brutal` item page says 6.4 total, cache 6.4 per arrow (38.4 per 6) and the `Fletching` page 1.1 each — inconsistent wiki, cache value used; `Ogre arrow shaft` page says 6.4 per log (1.6 per shaft), cache stores 1.6 with no per-item flag → 1.6 per log by the cache rule (record both; quest-gated, low priority); `Flighted ogre arrow` needs **4 feathers per shaft** (struct 14982 amount 4; the wiki infobox lists 6 feathers per 6 shafts — the cache value 24 per batch is used).

## 4. (A) Inaccuracies

Legend: *Current* = value produced by `Native950Production` today (probe `CurrentFletchingProbe`), *Wiki* = `{{Infobox Recipe}}` of the cited page, *Cache* = 950 record (per batch). Severity: high = wrong level/XP/quantity for a normal 1–99 method; medium = timing, tool or gate; low = alternative material.

### A.1 Structural inaccuracies (apply to whole families)

| Item/method | Current | Wiki | Cache | Wiki page | Severity |
|---|---|---|---|---|---|
| Shaft yield/level/XP per log tier | 15/30/45/60/75/90/105 shafts at level 1 for every log, 0.8 XP/shaft | 15/20/25/30/35/40/45/50/55/60 shafts at levels 1/10/20/30/40/50/60/70/80/90, 5..22.5 XP per log | identical to wiki (52, 34672, 34673, 63267, 34674, 41378, 63268, 34675, 34676, 34677) | Shaft | high |
| XP source for enum rows | 2017 enum values (see A.2: 80 rows off) | current values | param 2697 (+2686 per-item flag) | Fletching | high |
| Knife carving timing | 2 ticks per bow/stock/shaft batch (delay 1) | 3 ticks | n/a | Shaft, Shortbow (unstrung), Wooden stock | medium |
| Bolt/dart feathering timing | 2 ticks (delay 1) | 1 tick | n/a | Bronze bolts, Bronze dart | medium |
| Bolt-tip cutting timing | 3 ticks (delay 2) | 4 ticks | n/a | Opal bolt tips … Hydrix bolt tips | medium |
| Feather alternatives | only 314 accepted for headless shafts, bolts, darts | any feather (yellow 10090, red 10088, blue 10089, stripy 10087, orange 10091, wimpy 11525) | struct 14981 | Feather, Headless shaft | low |
| Bowstring alternatives | only 1777 | bowstring or fungal bowstring 53088 | struct 43672 | Bowstring, Fungal bowstring | low |
| Quest/unlock gates | none modelled; gated rows (blurite, ogre, brutal, broad) either exposed ungated (blurite, jade) or omitted | blurite: The Knight's Sword; ogre: Big Chompy Bird Hunting; brutal: Zogre Flesh Eaters; broad: 300 Slayer points | 2641/2646 pairs listed in §3.5 | Blurite crossbow, Ogre arrow, Brutal arrows, Broad arrow | medium |
| Crossbow joining/stringing animation | −1 for stock+limbs; 6671–6677 for stringing | player animates (Crossbow string page gif) | sequences pinned 6671–6677 | Crossbow string | low |
| Oyster pearls row | hand-built copy of the single-pearl record | 24 tips, 3.2 XP, level 41 | real record 25480 (`2989`=46) exists and should replace the copy | Pearl bolt tips | low |
| `Native950ProductionTest.originalFletchingBatchAndRecipeLevelsAreRetained` | asserts 12 XP for 15 shafts | 5 XP | 5 XP | Shaft | high (test must change) |
| `Native950ProductionAcceptance` first check | drives retired 1188 path → fails at baseline | n/a | n/a | — | high (repair) |

### A.2 Row-level differences (generated by `audit_tables.py`; one line per differing field)

| Current recipe (label) | Product | Field | Current | Wiki | Cache (950) | Wiki page | Severity |
|---|---|---|---|---|---|---|---|
| Fletch REGULAR_BOW 0 | Shaft (52) | base XP per batch | 12 | 5 | 5 (param2697=5 per batch) | Shaft | high |
| Fletch REGULAR_BOW 0 | Shaft (52) | ticks per batch | 2 | 3 | (not in cache) | Shaft | medium |
| Fletch REGULAR_BOW 1 | Shortbow (unstrung) (50) | level | 5 | 1 | 1 | Shortbow (unstrung) | high |
| Fletch REGULAR_BOW 1 | Shortbow (unstrung) (50) | base XP per batch | 9 | 5.0 | 5 (param2697=5 per batch) | Shortbow (unstrung) | high |
| Fletch REGULAR_BOW 1 | Shortbow (unstrung) (50) | ticks per batch | 2 | 3 | (not in cache) | Shortbow (unstrung) | medium |
| Fletch REGULAR_BOW 2 | Longbow (unstrung) (48) | level | 10 | 5 | 5 | Longbow (unstrung) | high |
| Fletch REGULAR_BOW 2 | Longbow (unstrung) (48) | base XP per batch | 12 | 7.5 | 7.5 (param2697=7.5 per batch) | Longbow (unstrung) | high |
| Fletch REGULAR_BOW 2 | Longbow (unstrung) (48) | ticks per batch | 2 | 3 | (not in cache) | Longbow (unstrung) | medium |
| Fletch REGULAR_BOW 3 | Wooden stock (9440) | level | 9 | 3 | 3 | Wooden stock | high |
| Fletch REGULAR_BOW 3 | Wooden stock (9440) | base XP per batch | 6 | 4.0 | 4 (param2697=4 per batch) | Wooden stock | high |
| Fletch REGULAR_BOW 3 | Wooden stock (9440) | ticks per batch | 2 | 3 | (not in cache) | Wooden stock | medium |
| Fletch OAK_BOW 0 | Shaft (52) | level | 1 | 10 | 10 | Shaft | high |
| Fletch OAK_BOW 0 | Shaft (52) | base XP per batch | 24 | 7.5 | 7.5 (param2697=7.5 per batch) | Shaft | high |
| Fletch OAK_BOW 0 | Shaft (52) | output quantity | 30 | 20 | 20 | Shaft | high |
| Fletch OAK_BOW 0 | Shaft (52) | ticks per batch | 2 | 3 | (not in cache) | Shaft | medium |
| Fletch OAK_BOW 1 | Oak shortbow (unstrung) (54) | level | 20 | 10 | 10 | Oak shortbow (unstrung) | high |
| Fletch OAK_BOW 1 | Oak shortbow (unstrung) (54) | base XP per batch | 16.5 | 10 | 10 (param2697=10 per batch) | Oak shortbow (unstrung) | high |
| Fletch OAK_BOW 1 | Oak shortbow (unstrung) (54) | ticks per batch | 2 | 3 | (not in cache) | Oak shortbow (unstrung) | medium |
| Fletch OAK_BOW 2 | Oak longbow (unstrung) (56) | level | 25 | 15 | 15 | Oak longbow (unstrung) | high |
| Fletch OAK_BOW 2 | Oak longbow (unstrung) (56) | base XP per batch | 25 | 14.7 | 14.7 (param2697=14.7 per batch) | Oak longbow (unstrung) | high |
| Fletch OAK_BOW 2 | Oak longbow (unstrung) (56) | ticks per batch | 2 | 3 | (not in cache) | Oak longbow (unstrung) | medium |
| Fletch OAK_BOW 3 | Oak stock (9442) | level | 24 | 13 | 13 | Oak stock | high |
| Fletch OAK_BOW 3 | Oak stock (9442) | base XP per batch | 16 | 8.0 | 8 (param2697=8 per batch) | Oak stock | high |
| Fletch OAK_BOW 3 | Oak stock (9442) | ticks per batch | 2 | 3 | (not in cache) | Oak stock | medium |
| Fletch MAHOGANY_STOCK 0 | Mahogany stock (9450) | level | 61 | 63 | 63 | Mahogany stock | high |
| Fletch MAHOGANY_STOCK 0 | Mahogany stock (9450) | base XP per batch | 41 | 43.5 | 43.5 (param2697=43.5 per batch) | Mahogany stock | high |
| Fletch MAHOGANY_STOCK 0 | Mahogany stock (9450) | ticks per batch | 2 | 3 | (not in cache) | Mahogany stock | medium |
| Fletch WILLOW_BOW 0 | Shaft (52) | level | 1 | 20 | 20 | Shaft | high |
| Fletch WILLOW_BOW 0 | Shaft (52) | base XP per batch | 36 | 10 | 10 (param2697=10 per batch) | Shaft | high |
| Fletch WILLOW_BOW 0 | Shaft (52) | output quantity | 45 | 25 | 25 | Shaft | high |
| Fletch WILLOW_BOW 0 | Shaft (52) | ticks per batch | 2 | 3 | (not in cache) | Shaft | medium |
| Fletch WILLOW_BOW 1 | Willow shortbow (unstrung) (60) | level | 35 | 20 | 20 | Willow shortbow (unstrung) | high |
| Fletch WILLOW_BOW 1 | Willow shortbow (unstrung) (60) | base XP per batch | 38.3 | 16.5 | 16.5 (param2697=16.5 per batch) | Willow shortbow (unstrung) | high |
| Fletch WILLOW_BOW 1 | Willow shortbow (unstrung) (60) | ticks per batch | 2 | 3 | (not in cache) | Willow shortbow (unstrung) | medium |
| Fletch WILLOW_BOW 2 | Willow longbow (unstrung) (58) | level | 40 | 25 | 25 | Willow longbow (unstrung) | high |
| Fletch WILLOW_BOW 2 | Willow longbow (unstrung) (58) | base XP per batch | 45.5 | 25 | 25 (param2697=25 per batch) | Willow longbow (unstrung) | high |
| Fletch WILLOW_BOW 2 | Willow longbow (unstrung) (58) | ticks per batch | 2 | 3 | (not in cache) | Willow longbow (unstrung) | medium |
| Fletch WILLOW_BOW 3 | Willow stock (9444) | level | 39 | 23 | 23 | Willow stock | high |
| Fletch WILLOW_BOW 3 | Willow stock (9444) | base XP per batch | 22 | 14.0 | 14 (param2697=14 per batch) | Willow stock | high |
| Fletch WILLOW_BOW 3 | Willow stock (9444) | ticks per batch | 2 | 3 | (not in cache) | Willow stock | medium |
| Fletch MAPLE_BOW 0 | Shaft (52) | level | 1 | 40 | 40 | Shaft | high |
| Fletch MAPLE_BOW 0 | Shaft (52) | base XP per batch | 48 | 12.5 | 12.5 (param2697=12.5 per batch) | Shaft | high |
| Fletch MAPLE_BOW 0 | Shaft (52) | output quantity | 60 | 35 | 35 | Shaft | high |
| Fletch MAPLE_BOW 0 | Shaft (52) | ticks per batch | 2 | 3 | (not in cache) | Shaft | medium |
| Fletch MAPLE_BOW 1 | Maple shortbow (unstrung) (64) | level | 50 | 40 | 40 | Maple shortbow (unstrung) | high |
| Fletch MAPLE_BOW 1 | Maple shortbow (unstrung) (64) | base XP per batch | 60 | 41.5 | 41.5 (param2697=41.5 per batch) | Maple shortbow (unstrung) | high |
| Fletch MAPLE_BOW 1 | Maple shortbow (unstrung) (64) | ticks per batch | 2 | 3 | (not in cache) | Maple shortbow (unstrung) | medium |
| Fletch MAPLE_BOW 2 | Maple longbow (unstrung) (62) | level | 55 | 45 | 45 | Maple longbow (unstrung) | high |
| Fletch MAPLE_BOW 2 | Maple longbow (unstrung) (62) | base XP per batch | 70.3 | 46.0 | 46 (param2697=46 per batch) | Maple longbow (unstrung) | high |
| Fletch MAPLE_BOW 2 | Maple longbow (unstrung) (62) | ticks per batch | 2 | 3 | (not in cache) | Maple longbow (unstrung) | medium |
| Fletch MAPLE_BOW 3 | Maple stock (9448) | level | 54 | 43 | 43 | Maple stock | high |
| Fletch MAPLE_BOW 3 | Maple stock (9448) | base XP per batch | 32 | 29.0 | 29 (param2697=29 per batch) | Maple stock | high |
| Fletch MAPLE_BOW 3 | Maple stock (9448) | ticks per batch | 2 | 3 | (not in cache) | Maple stock | medium |
| Fletch YEW_BOW 0 | Shaft (52) | level | 1 | 70 | 70 | Shaft | high |
| Fletch YEW_BOW 0 | Shaft (52) | base XP per batch | 60 | 17.5 | 17.5 (param2697=17.5 per batch) | Shaft | high |
| Fletch YEW_BOW 0 | Shaft (52) | output quantity | 75 | 50 | 50 | Shaft | high |
| Fletch YEW_BOW 0 | Shaft (52) | ticks per batch | 2 | 3 | (not in cache) | Shaft | medium |
| Fletch YEW_BOW 1 | Yew shortbow (unstrung) (68) | level | 65 | 70 | 70 | Yew shortbow (unstrung) | high |
| Fletch YEW_BOW 1 | Yew shortbow (unstrung) (68) | base XP per batch | 97.5 | 75.0 | 75 (param2697=75 per batch) | Yew shortbow (unstrung) | high |
| Fletch YEW_BOW 1 | Yew shortbow (unstrung) (68) | ticks per batch | 2 | 3 | (not in cache) | Yew shortbow (unstrung) | medium |
| Fletch YEW_BOW 2 | Yew longbow (unstrung) (66) | level | 70 | 75 | 75 | Yew longbow (unstrung) | high |
| Fletch YEW_BOW 2 | Yew longbow (unstrung) (66) | base XP per batch | 105 | 80.0 | 80 (param2697=80 per batch) | Yew longbow (unstrung) | high |
| Fletch YEW_BOW 2 | Yew longbow (unstrung) (66) | ticks per batch | 2 | 3 | (not in cache) | Yew longbow (unstrung) | medium |
| Fletch YEW_BOW 3 | Yew stock (9452) | level | 69 | 73 | 73 | Yew stock | high |
| Fletch YEW_BOW 3 | Yew stock (9452) | base XP per batch | 50 | 51.0 | 51 (param2697=51 per batch) | Yew stock | high |
| Fletch YEW_BOW 3 | Yew stock (9452) | ticks per batch | 2 | 3 | (not in cache) | Yew stock | medium |
| Fletch MAGIC_BOW 0 | Shaft (52) | level | 1 | 80 | 80 | Shaft | high |
| Fletch MAGIC_BOW 0 | Shaft (52) | base XP per batch | 72 | 20 | 20 (param2697=20 per batch) | Shaft | high |
| Fletch MAGIC_BOW 0 | Shaft (52) | output quantity | 90 | 55 | 55 | Shaft | high |
| Fletch MAGIC_BOW 0 | Shaft (52) | ticks per batch | 2 | 3 | (not in cache) | Shaft | medium |
| Fletch MAGIC_BOW 1 | Magic shortbow (unstrung) (72) | base XP per batch | 163.25 | 83.3 | 83.3 (param2697=83.3 per batch) | Magic shortbow (unstrung) | high |
| Fletch MAGIC_BOW 1 | Magic shortbow (unstrung) (72) | ticks per batch | 2 | 3 | (not in cache) | Magic shortbow (unstrung) | medium |
| Fletch MAGIC_BOW 2 | Magic longbow (unstrung) (70) | base XP per batch | 161.5 | 91.5 | 91.5 (param2697=91.5 per batch) | Magic longbow (unstrung) | high |
| Fletch MAGIC_BOW 2 | Magic longbow (unstrung) (70) | ticks per batch | 2 | 3 | (not in cache) | Magic longbow (unstrung) | medium |
| Fletch MAGIC_BOW 3 | Magic stock (25483) | level | 92 | 83 | 83 | Magic stock | high |
| Fletch MAGIC_BOW 3 | Magic stock (25483) | base XP per batch | 100 | 57.0 | 57 (param2697=57 per batch) | Magic stock | high |
| Fletch MAGIC_BOW 3 | Magic stock (25483) | ticks per batch | 2 | 3 | (not in cache) | Magic stock | medium |
| Fletch ELDER_BOW 0 | Shaft (52) | level | 1 | 90 | 90 | Shaft | high |
| Fletch ELDER_BOW 0 | Shaft (52) | base XP per batch | 84 | 22.5 | 22.5 (param2697=22.5 per batch) | Shaft | high |
| Fletch ELDER_BOW 0 | Shaft (52) | output quantity | 105 | 60 | 60 | Shaft | high |
| Fletch ELDER_BOW 0 | Shaft (52) | ticks per batch | 2 | 3 | (not in cache) | Shaft | medium |
| Fletch ELDER_BOW 1 | Elder shortbow (unstrung) (29736) | base XP per batch | 211.2 | 101.2 | 101.2 (param2697=101.2 per batch) | Elder shortbow (unstrung) | high |
| Fletch ELDER_BOW 1 | Elder shortbow (unstrung) (29736) | ticks per batch | 2 | 3 | (not in cache) | Elder shortbow (unstrung) | medium |
| Fletch ELDER_BOW 2 | Elder longbow (unstrung) (29734) | base XP per batch | 226.4 | 116.4 | 116.4 (param2697=116.4 per batch) | Elder longbow (unstrung) | high |
| Fletch ELDER_BOW 2 | Elder longbow (unstrung) (29734) | ticks per batch | 2 | 3 | (not in cache) | Elder longbow (unstrung) | medium |
| Fletch STRUNG_SHORT_BOW 0 | Shortbow (841) | level | 5 | 1 | 1 | Shortbow | high |
| Fletch STRUNG_SHORT_BOW 0 | Shortbow (841) | base XP per batch | 7 | 5 | 5 (param2697=5 per batch) | Shortbow | high |
| Fletch STRUNG_SHORT_BOW 0 | Shortbow (841) | bowstring alternatives | bowstring 1777 only | bowstring or fungal bowstring | struct 43672: 1777 or 53088 | Shortbow | low |
| Fletch STRUNG_LONG_BOW 0 | Longbow (839) | level | 10 | 5 | 5 | Longbow | high |
| Fletch STRUNG_LONG_BOW 0 | Longbow (839) | base XP per batch | 12 | 7.5 | 7.5 (param2697=7.5 per batch) | Longbow | high |
| Fletch STRUNG_LONG_BOW 0 | Longbow (839) | bowstring alternatives | bowstring 1777 only | bowstring or fungal bowstring | struct 43672: 1777 or 53088 | Longbow | low |
| Fletch STRUNG_OAK_SHORT_BOW 0 | Oak shortbow (843) | level | 20 | 10 | 10 | Oak shortbow | high |
| Fletch STRUNG_OAK_SHORT_BOW 0 | Oak shortbow (843) | base XP per batch | 22.5 | 10 | 10 (param2697=10 per batch) | Oak shortbow | high |
| Fletch STRUNG_OAK_SHORT_BOW 0 | Oak shortbow (843) | bowstring alternatives | bowstring 1777 only | bowstring or fungal bowstring | struct 43672: 1777 or 53088 | Oak shortbow | low |
| Fletch STRUNG_OAK_LONG_BOW 0 | Oak longbow (845) | level | 25 | 15 | 15 | Oak longbow | high |
| Fletch STRUNG_OAK_LONG_BOW 0 | Oak longbow (845) | base XP per batch | 30 | 14.7 | 14.7 (param2697=14.7 per batch) | Oak longbow | high |
| Fletch STRUNG_OAK_LONG_BOW 0 | Oak longbow (845) | bowstring alternatives | bowstring 1777 only | bowstring or fungal bowstring | struct 43672: 1777 or 53088 | Oak longbow | low |
| Fletch STRUNG_WILLOW_SHORT_BOW 0 | Willow shortbow (849) | level | 35 | 20 | 20 | Willow shortbow | high |
| Fletch STRUNG_WILLOW_SHORT_BOW 0 | Willow shortbow (849) | base XP per batch | 43.3 | 16.5 | 16.5 (param2697=16.5 per batch) | Willow shortbow | high |
| Fletch STRUNG_WILLOW_SHORT_BOW 0 | Willow shortbow (849) | bowstring alternatives | bowstring 1777 only | bowstring or fungal bowstring | struct 43672: 1777 or 53088 | Willow shortbow | low |
| Fletch STRUNG_WILLOW_LONG_BOW 0 | Willow longbow (847) | level | 40 | 25 | 25 | Willow longbow | high |
| Fletch STRUNG_WILLOW_LONG_BOW 0 | Willow longbow (847) | base XP per batch | 51.5 | 25 | 25 (param2697=25 per batch) | Willow longbow | high |
| Fletch STRUNG_WILLOW_LONG_BOW 0 | Willow longbow (847) | bowstring alternatives | bowstring 1777 only | bowstring or fungal bowstring | struct 43672: 1777 or 53088 | Willow longbow | low |
| Fletch STRUNG_MAPLE_SHORT_BOW 0 | Maple shortbow (853) | level | 50 | 40 | 40 | Maple shortbow | high |
| Fletch STRUNG_MAPLE_SHORT_BOW 0 | Maple shortbow (853) | base XP per batch | 60 | 41.5 | 41.5 (param2697=41.5 per batch) | Maple shortbow | high |
| Fletch STRUNG_MAPLE_SHORT_BOW 0 | Maple shortbow (853) | bowstring alternatives | bowstring 1777 only | bowstring or fungal bowstring | struct 43672: 1777 or 53088 | Maple shortbow | low |
| Fletch STRUNG_MAPLE_LONG_BOW 0 | Maple longbow (851) | level | 55 | 45 | 45 | Maple longbow | high |
| Fletch STRUNG_MAPLE_LONG_BOW 0 | Maple longbow (851) | base XP per batch | 78.3 | 46 | 46 (param2697=46 per batch) | Maple longbow | high |
| Fletch STRUNG_MAPLE_LONG_BOW 0 | Maple longbow (851) | bowstring alternatives | bowstring 1777 only | bowstring or fungal bowstring | struct 43672: 1777 or 53088 | Maple longbow | low |
| Fletch STRUNG_YEW_SHORT_BOW 0 | Yew shortbow (857) | level | 65 | 70 | 70 | Yew shortbow | high |
| Fletch STRUNG_YEW_SHORT_BOW 0 | Yew shortbow (857) | base XP per batch | 87.5 | 75 | 75 (param2697=75 per batch) | Yew shortbow | high |
| Fletch STRUNG_YEW_SHORT_BOW 0 | Yew shortbow (857) | bowstring alternatives | bowstring 1777 only | bowstring or fungal bowstring | struct 43672: 1777 or 53088 | Yew shortbow | low |
| Fletch STRUNG_YEW_LONG_BOW 0 | Yew longbow (855) | level | 70 | 75 | 75 | Yew longbow | high |
| Fletch STRUNG_YEW_LONG_BOW 0 | Yew longbow (855) | base XP per batch | 95 | 80.0 | 80 (param2697=80 per batch) | Yew longbow | high |
| Fletch STRUNG_YEW_LONG_BOW 0 | Yew longbow (855) | bowstring alternatives | bowstring 1777 only | bowstring or fungal bowstring | struct 43672: 1777 or 53088 | Yew longbow | low |
| Fletch STRUNG_MAGIC_SHORT_BOW 0 | Magic shortbow (861) | base XP per batch | 113.25 | 83.3 | 83.3 (param2697=83.3 per batch) | Magic shortbow | high |
| Fletch STRUNG_MAGIC_SHORT_BOW 0 | Magic shortbow (861) | bowstring alternatives | bowstring 1777 only | bowstring or fungal bowstring | struct 43672: 1777 or 53088 | Magic shortbow | low |
| Fletch STRUNG_MAGIC_LONG_BOW 0 | Magic longbow (859) | base XP per batch | 121.5 | 91.5 | 91.5 (param2697=91.5 per batch) | Magic longbow | high |
| Fletch STRUNG_MAGIC_LONG_BOW 0 | Magic longbow (859) | bowstring alternatives | bowstring 1777 only | bowstring or fungal bowstring | struct 43672: 1777 or 53088 | Magic longbow | low |
| Fletch STRUNG_ELDER_SHORT_BOW 0 | Elder shortbow (29614) | base XP per batch | 151.2 | 101.2 | 101.2 (param2697=101.2 per batch) | Elder shortbow | high |
| Fletch STRUNG_ELDER_SHORT_BOW 0 | Elder shortbow (29614) | bowstring alternatives | bowstring 1777 only | bowstring or fungal bowstring | struct 43672: 1777 or 53088 | Elder shortbow | low |
| Fletch STRUNG_ELDER_LONG_BOW 0 | Elder longbow (29611) | base XP per batch | 166.4 | 116.4 | 116.4 (param2697=116.4 per batch) | Elder longbow | high |
| Fletch STRUNG_ELDER_LONG_BOW 0 | Elder longbow (29611) | bowstring alternatives | bowstring 1777 only | bowstring or fungal bowstring | struct 43672: 1777 or 53088 | Elder longbow | low |
| Fletch U_BRONZE_CBOW 0 | Bronze crossbow (unstrung) (9454) | level | 9 | 3 | 3 | Bronze crossbow (unstrung) | high |
| Fletch U_BRONZE_CBOW 0 | Bronze crossbow (unstrung) (9454) | base XP per batch | 6 | 8 | 8 (param2697=8 per batch) | Bronze crossbow (unstrung) | high |
| Fletch U_IRON_CBOW 0 | Iron crossbow (unstrung) (9457) | level | 39 | 13 | 13 | Iron crossbow (unstrung) | high |
| Fletch U_IRON_CBOW 0 | Iron crossbow (unstrung) (9457) | base XP per batch | 22 | 16 | 16 (param2697=16 per batch) | Iron crossbow (unstrung) | high |
| Fletch U_BLURITE_CBOW 0 | Blurite crossbow (unstrung) (9456) | level | 24 | 16 | 16 | Blurite crossbow (unstrung) | high |
| Fletch U_BLURITE_CBOW 0 | Blurite crossbow (unstrung) (9456) | secondary requirement | none | quest/unlock | param2641=61 param2646=8 | Blurite crossbow (unstrung) | medium |
| Fletch U_STEEL_CBOW 0 | Steel crossbow (unstrung) (9459) | level | 46 | 23 | 23 | Steel crossbow (unstrung) | high |
| Fletch U_STEEL_CBOW 0 | Steel crossbow (unstrung) (9459) | base XP per batch | 27 | 28 | 28 (param2697=28 per batch) | Steel crossbow (unstrung) | high |
| Fletch U_MITHRIL_CBOW 0 | Mithril crossbow (unstrung) (9461) | level | 54 | 33 | 33 | Mithril crossbow (unstrung) | high |
| Fletch U_MITHRIL_CBOW 0 | Mithril crossbow (unstrung) (9461) | base XP per batch | 32 | 42 | 42 (param2697=42 per batch) | Mithril crossbow (unstrung) | high |
| Fletch U_ADAMANT_CBOW 0 | Adamant crossbow (unstrung) (9463) | level | 61 | 43 | 43 | Adamant crossbow (unstrung) | high |
| Fletch U_ADAMANT_CBOW 0 | Adamant crossbow (unstrung) (9463) | base XP per batch | 41 | 58 | 58 (param2697=58 per batch) | Adamant crossbow (unstrung) | high |
| Fletch U_RUNITE_CBOW 0 | Rune crossbow (unstrung) (9465) | level | 69 | 53 | 53 | Rune crossbow (unstrung) | high |
| Fletch U_RUNITE_CBOW 0 | Rune crossbow (unstrung) (9465) | base XP per batch | 50 | 71 | 71 (param2697=71 per batch) | Rune crossbow (unstrung) | high |
| Fletch U_DRAGON_CBOW 0 | Dragon crossbow (unstrung) (25478) | level | 94 | 63 | 63 | Dragon crossbow (unstrung) | high |
| Fletch BRONZE_CBOW 0 | Bronze crossbow (9174) | level | 9 | 3 | 3 | Bronze crossbow | high |
| Fletch BRONZE_CBOW 0 | Bronze crossbow (9174) | base XP per batch | 6 | 4.0 | 4 (param2697=4 per batch) | Bronze crossbow | high |
| Fletch IRON_CBOW 0 | Iron crossbow (9177) | level | 39 | 13 | 13 | Iron crossbow | high |
| Fletch IRON_CBOW 0 | Iron crossbow (9177) | base XP per batch | 22 | 8.0 | 8 (param2697=8 per batch) | Iron crossbow | high |
| Fletch STEEL_CBOW 0 | Steel crossbow (9179) | level | 46 | 23 | 23 | Steel crossbow | high |
| Fletch STEEL_CBOW 0 | Steel crossbow (9179) | base XP per batch | 27 | 14.0 | 14 (param2697=14 per batch) | Steel crossbow | high |
| Fletch BLURITE_CBOW 0 | Blurite crossbow (9176) | level | 24 | 16 | 16 | Blurite crossbow | high |
| Fletch BLURITE_CBOW 0 | Blurite crossbow (9176) | base XP per batch | 16 | 27.9 | 27.9 (param2697=27.9 per batch) | Blurite crossbow | high |
| Fletch BLURITE_CBOW 0 | Blurite crossbow (9176) | secondary requirement | none | quest/unlock | param2641=61 param2646=8 | Blurite crossbow | medium |
| Fletch MITHRIL_CBOW 0 | Mithril crossbow (9181) | level | 52 | 33 | 33 | Mithril crossbow | high |
| Fletch MITHRIL_CBOW 0 | Mithril crossbow (9181) | base XP per batch | 32 | 21 | 21 (param2697=21 per batch) | Mithril crossbow | high |
| Fletch ADAMANT_CBOW 0 | Adamant crossbow (9183) | level | 61 | 43 | 43 | Adamant crossbow | high |
| Fletch ADAMANT_CBOW 0 | Adamant crossbow (9183) | base XP per batch | 41 | 29 | 29 (param2697=29 per batch) | Adamant crossbow | high |
| Fletch RUNITE_CBOW 0 | Rune crossbow (9185) | level | 69 | 53 | 53 | Rune crossbow | high |
| Fletch RUNITE_CBOW 0 | Rune crossbow (9185) | base XP per batch | 50 | 35.5 | 35.5 (param2697=35.5 per batch) | Rune crossbow | high |
| Fletch DRAGON_CBOW 0 | Dragon crossbow (25917) | level | 94 | 63 | 63 | Dragon crossbow | high |
| Fletch HEADLESS_ARROWS 0 | Headless shaft (53) | feather alternatives | feather 314 only | any feather | struct 14981: feather, yellow/red/blue/stripy/orange/wimpy feather | Headless shaft | low |
| Fletch BRONZE_ARROWS 0 | Bronze arrow (882) | base XP per batch | 6 | 19.5 | 19.5 (param2697=1.3 x15 items) | Bronze arrow | high |
| Fletch IRON_ARROWS 0 | Iron arrow (884) | level | 15 | 10 | 10 | Iron arrow | high |
| Fletch IRON_ARROWS 0 | Iron arrow (884) | base XP per batch | 57 | 37.5 | 37.5 (param2697=2.5 x15 items) | Iron arrow | high |
| Fletch STEEL_ARROWS 0 | Steel arrow (886) | level | 30 | 20 | 20 | Steel arrow | high |
| Fletch STEEL_ARROWS 0 | Steel arrow (886) | base XP per batch | 94.5 | 75 | 75 (param2697=5 x15 items) | Steel arrow | high |
| Fletch MITHRIL_ARROWS 0 | Mithril arrow (888) | level | 45 | 30 | 30 | Mithril arrow | high |
| Fletch MITHRIL_ARROWS 0 | Mithril arrow (888) | base XP per batch | 132 | 112.5 | 112.5 (param2697=7.5 x15 items) | Mithril arrow | high |
| Fletch ADAMANT_ARROWS 0 | Adamant arrow (890) | level | 60 | 40 | 40 | Adamant arrow | high |
| Fletch ADAMANT_ARROWS 0 | Adamant arrow (890) | base XP per batch | 169.5 | 150 | 150 (param2697=10 x15 items) | Adamant arrow | high |
| Fletch FRAGMENT_ARROWS 0 | Fragment arrows (28464) | base XP per batch | 75 | 7.5 | 7.5 (param2697=0.5 x15 items) | Fragment arrows | high |
| Fletch RUNITE_ARROWS 0 | Rune arrow (892) | level | 75 | 50 | 50 | Rune arrow | high |
| Fletch RUNITE_ARROWS 0 | Rune arrow (892) | base XP per batch | 207 | 187.5 | 187.5 (param2697=12.5 x15 items) | Rune arrow | high |
| Fletch DRAGON_ARROWS 0 | Dragon arrow (11212) | level | 90 | 60 | 60 | Dragon arrow | high |
| Fletch DRAGON_ARROWS 0 | Dragon arrow (11212) | base XP per batch | 244.5 | 225 | 225 (param2697=15 x15 items) | Dragon arrow | high |
| Fletch BRONZE_BOLT 0 | Bronze bolts (877) | level | 9 | 3 | 3 | Bronze bolts | high |
| Fletch BRONZE_BOLT 0 | Bronze bolts (877) | ticks per batch | 2 | 1 | (not in cache) | Bronze bolts | medium |
| Fletch BRONZE_BOLT 0 | Bronze bolts (877) | feather alternatives | feather 314 only | any feather | struct 14981: feather, yellow/red/blue/stripy/orange/wimpy feather | Bronze bolts | low |
| Fletch IRON_BOLT 0 | Iron bolts (9140) | level | 39 | 13 | 13 | Iron bolts | high |
| Fletch IRON_BOLT 0 | Iron bolts (9140) | ticks per batch | 2 | 1 | (not in cache) | Iron bolts | medium |
| Fletch IRON_BOLT 0 | Iron bolts (9140) | feather alternatives | feather 314 only | any feather | struct 14981: feather, yellow/red/blue/stripy/orange/wimpy feather | Iron bolts | low |
| Fletch STEEL_BOLT 0 | Steel bolts (9141) | level | 46 | 23 | 23 | Steel bolts | high |
| Fletch STEEL_BOLT 0 | Steel bolts (9141) | ticks per batch | 2 | 1 | (not in cache) | Steel bolts | medium |
| Fletch STEEL_BOLT 0 | Steel bolts (9141) | feather alternatives | feather 314 only | any feather | struct 14981: feather, yellow/red/blue/stripy/orange/wimpy feather | Steel bolts | low |
| Fletch MITHRIL_BOLT 0 | Mithril bolts (9142) | level | 54 | 33 | 33 | Mithril bolts | high |
| Fletch MITHRIL_BOLT 0 | Mithril bolts (9142) | ticks per batch | 2 | 1 | (not in cache) | Mithril bolts | medium |
| Fletch MITHRIL_BOLT 0 | Mithril bolts (9142) | feather alternatives | feather 314 only | any feather | struct 14981: feather, yellow/red/blue/stripy/orange/wimpy feather | Mithril bolts | low |
| Fletch ADAMANT_BOLT 0 | Adamant bolts (9143) | level | 61 | 43 | 43 | Adamant bolts | high |
| Fletch ADAMANT_BOLT 0 | Adamant bolts (9143) | ticks per batch | 2 | 1 | (not in cache) | Adamant bolts | medium |
| Fletch ADAMANT_BOLT 0 | Adamant bolts (9143) | feather alternatives | feather 314 only | any feather | struct 14981: feather, yellow/red/blue/stripy/orange/wimpy feather | Adamant bolts | low |
| Fletch RUNITE_BOLT 0 | Rune bolts (9144) | level | 69 | 53 | 53 | Rune bolts | high |
| Fletch RUNITE_BOLT 0 | Rune bolts (9144) | ticks per batch | 2 | 1 | (not in cache) | Rune bolts | medium |
| Fletch RUNITE_BOLT 0 | Rune bolts (9144) | feather alternatives | feather 314 only | any feather | struct 14981: feather, yellow/red/blue/stripy/orange/wimpy feather | Rune bolts | low |
| Fletch BLURITE_BOLTS 0 | Blurite bolts (9139) | level | 24 | 16 | 16 | Blurite bolts | high |
| Fletch BLURITE_BOLTS 0 | Blurite bolts (9139) | base XP per batch | 10 | 15 | 15 (param2697=1.5 x10 items) | Blurite bolts | high |
| Fletch BLURITE_BOLTS 0 | Blurite bolts (9139) | ticks per batch | 2 | 1 | (not in cache) | Blurite bolts | medium |
| Fletch BLURITE_BOLTS 0 | Blurite bolts (9139) | feather alternatives | feather 314 only | any feather | struct 14981: feather, yellow/red/blue/stripy/orange/wimpy feather | Blurite bolts | low |
| Fletch BLURITE_BOLTS 0 | Blurite bolts (9139) | secondary requirement | none | quest/unlock | param2641=61 param2646=8 | Blurite bolts | medium |
| Fletch JADE_BOLTS 0 | Jade bolts (9335) | secondary requirement | none | quest/unlock | param2641=61 param2646=8 | Jade bolts | medium |
| Fletch SILVER_BOLTS 0 | Silver bolts (9145) | ticks per batch | 2 | 1 | (not in cache) | Silver bolts | medium |
| Fletch SILVER_BOLTS 0 | Silver bolts (9145) | feather alternatives | feather 314 only | any feather | struct 14981: feather, yellow/red/blue/stripy/orange/wimpy feather | Silver bolts | low |
| Fletch SAPPHIRE_BOLTS 0 | Sapphire bolts (9337) | base XP per batch | 24 | 47.0 | 47 (param2697=4.7 x10 items) | Sapphire bolts | high |
| Fletch EMERALD_BOLTS 0 | Emerald bolts (9338) | base XP per batch | 47 | 55.0 | 55 (param2697=5.5 x10 items) | Emerald bolts | high |
| Fletch FRAGMENT_BOLTS 0 | Fragment bolts (28463) | base XP per batch | 50 | 5 | 5 (param2697=0.5 x10 items) | Fragment bolts | high |
| Fletch BRONZE_DART 0 | Bronze dart (806) | level | 1 | 11 | 11 | Bronze dart | high |
| Fletch BRONZE_DART 0 | Bronze dart (806) | base XP per batch | 8 | 18 | 18 (param2697=1.8 x10 items) | Bronze dart | high |
| Fletch BRONZE_DART 0 | Bronze dart (806) | ticks per batch | 2 | 1 | (not in cache) | Bronze dart | medium |
| Fletch BRONZE_DART 0 | Bronze dart (806) | feather alternatives | feather 314 only | any feather | struct 14981: feather, yellow/red/blue/stripy/orange/wimpy feather | Bronze dart | low |
| Fletch IRON_DART 0 | Iron dart (807) | base XP per batch | 10 | 38.0 | 38 (param2697=3.8 x10 items) | Iron dart | high |
| Fletch IRON_DART 0 | Iron dart (807) | ticks per batch | 2 | 1 | (not in cache) | Iron dart | medium |
| Fletch IRON_DART 0 | Iron dart (807) | feather alternatives | feather 314 only | any feather | struct 14981: feather, yellow/red/blue/stripy/orange/wimpy feather | Iron dart | low |
| Fletch STEEL_DART 0 | Steel dart (808) | base XP per batch | 17 | 75.0 | 75 (param2697=7.5 x10 items) | Steel dart | high |
| Fletch STEEL_DART 0 | Steel dart (808) | ticks per batch | 2 | 1 | (not in cache) | Steel dart | medium |
| Fletch STEEL_DART 0 | Steel dart (808) | feather alternatives | feather 314 only | any feather | struct 14981: feather, yellow/red/blue/stripy/orange/wimpy feather | Steel dart | low |
| Fletch MITHRIL_DART 0 | Mithril dart (809) | base XP per batch | 40 | 112.0 | 112 (param2697=11.2 x10 items) | Mithril dart | high |
| Fletch MITHRIL_DART 0 | Mithril dart (809) | ticks per batch | 2 | 1 | (not in cache) | Mithril dart | medium |
| Fletch MITHRIL_DART 0 | Mithril dart (809) | feather alternatives | feather 314 only | any feather | struct 14981: feather, yellow/red/blue/stripy/orange/wimpy feather | Mithril dart | low |
| Fletch ADAMANT_DART 0 | Adamant dart (810) | base XP per batch | 56 | 150.0 | 150 (param2697=15 x10 items) | Adamant dart | high |
| Fletch ADAMANT_DART 0 | Adamant dart (810) | ticks per batch | 2 | 1 | (not in cache) | Adamant dart | medium |
| Fletch ADAMANT_DART 0 | Adamant dart (810) | feather alternatives | feather 314 only | any feather | struct 14981: feather, yellow/red/blue/stripy/orange/wimpy feather | Adamant dart | low |
| Fletch RUNITE_DART 0 | Rune dart (811) | base XP per batch | 82 | 188.0 | 188 (param2697=18.8 x10 items) | Rune dart | high |
| Fletch RUNITE_DART 0 | Rune dart (811) | ticks per batch | 2 | 1 | (not in cache) | Rune dart | medium |
| Fletch RUNITE_DART 0 | Rune dart (811) | feather alternatives | feather 314 only | any feather | struct 14981: feather, yellow/red/blue/stripy/orange/wimpy feather | Rune dart | low |
| Fletch DRAGON_DART 0 | Dragon dart (11230) | base XP per batch | 104 | 250.0 | 250 (param2697=25 x10 items) | Dragon dart | high |
| Fletch DRAGON_DART 0 | Dragon dart (11230) | ticks per batch | 2 | 1 | (not in cache) | Dragon dart | medium |
| Fletch DRAGON_DART 0 | Dragon dart (11230) | feather alternatives | feather 314 only | any feather | struct 14981: feather, yellow/red/blue/stripy/orange/wimpy feather | Dragon dart | low |
| Cut bolt tips: Opal bolt tips | Opal bolt tips (45) | ticks per batch | 3 | 4 | (not in cache) | Opal bolt tips | medium |
| Cut bolt tips: Jade bolt tips | Jade bolt tips (9187) | ticks per batch | 3 | 4 | (not in cache) | Jade bolt tips | medium |
| Cut bolt tips: Pearl bolt tips | Pearl bolt tips (46) | ticks per batch | 3 | 4 | (not in cache) | Pearl bolt tips | medium |
| Cut bolt tips: Sapphire bolt tips | Sapphire bolt tips (9189) | ticks per batch | 3 | 4 | (not in cache) | Sapphire bolt tips | medium |
| Cut bolt tips: Emerald bolt tips | Emerald bolt tips (9190) | ticks per batch | 3 | 4 | (not in cache) | Emerald bolt tips | medium |
| Cut bolt tips: Ruby bolt tips | Ruby bolt tips (9191) | ticks per batch | 3 | 4 | (not in cache) | Ruby bolt tips | medium |
| Cut bolt tips: Diamond bolt tips | Diamond bolt tips (9192) | ticks per batch | 3 | 4 | (not in cache) | Diamond bolt tips | medium |
| Cut bolt tips: Dragonstone bolt tips | Dragonstone bolt tips (9193) | ticks per batch | 3 | 4 | (not in cache) | Dragonstone bolt tips | medium |
| Cut bolt tips: Onyx bolt tips | Onyx bolt tips (9194) | ticks per batch | 3 | 4 | (not in cache) | Onyx bolt tips | medium |
| Cut bolt tips: Hydrix bolt tips | Hydrix bolt tips (31867) | ticks per batch | 3 | 4 | (not in cache) | Hydrix bolt tips | medium |
| Cut bolt tips: oyster pearls | Pearl bolt tips (46) | ticks per batch | 3 | 4 | (not in cache) | Pearl bolt tips | medium |


## 5. (B) Missing content the framework can carry

Every row below is a real 950 record with category `2640=19` (re-run of `FletchingProbe`, `reports/fletching-audit/cache-records-main.txt`); every id resolves in `dumps/items.txt` under the name shown. *Level* and *XP* are the cache values (`2645`, `2697/10`, times `2653` when `2686` is present); the cited wiki page carries the same numbers unless a "wiki:" note says otherwise. *Ticks* is the wiki `ticks` field of the cited page (the cache stores no timing). Feasibility: **data** = a row on the existing `Native950Production.Recipe`/Make-X path once the cache reader fixes of section 7 exist; **code** = the same row plus a gate predicate (quest state / Slayer unlock); **system** = see section 6. Priority: **high** = part of a normal 1–99 progression, **medium** = ordinary but optional (off-hand/2h duplicates, storage boxes, 100–105 band, unlock-gated), **low** = specialist ammunition.

### 5.1 Ordinary training rows (priority high)

| # | Item | 950 record → output | Level | Base XP per batch | Batch / inputs | Tools | Ticks | Wiki page | Feasibility | Priority |
|---|---|---|---|---|---|---|---|---|---|---|
| 1 | Shafts from teak logs | 63267 → 52 Shaft | 30 | 11.2 | 30 shafts ← 1× Teak logs 6333 | Knife 946 | 3 | Shaft | data | high |
| 2 | Shafts from acadia logs | 41378 → 52 | 50 | 13.7 | 40 shafts ← 1× Acadia logs 40285 | Knife | 3 | Shaft | data | high |
| 3 | Shafts from mahogany logs | 63268 → 52 | 60 | 15 | 45 shafts ← 1× Mahogany logs 6332 | Knife | 3 | Shaft | data | high |
| 4 | Teak stock | 9446 | 33 | 21 | 1 ← 1× Teak logs 6333 | Knife | 3 | Teak stock | data | high |
| 5 | Acadia stock | 63369 | 53 | 35.5 | 1 ← 1× Acadia logs 40285 | Knife | 3 | Acadia stock | data | high |
| 6 | Elder stock | 63371 | 93 | 71.5 | 1 ← 1× Elder logs 29556 | Knife | 3 | Elder stock | data | high |
| 7 | Acadia shortbow (unstrung) | 63405 | 50 | 50 | 1 ← 1× Acadia logs | Knife | 3 | Acadia shortbow (unstrung) | data | high |
| 8 | Acadia longbow (unstrung) | 63401 | 55 | 58.3 | 1 ← 1× Acadia logs | Knife | 3 | Acadia longbow (unstrung) | data | high |
| 9 | Acadia shortbow | 63339 | 50 | 50 | 1 ← 1× 63405 + 1× Bowstring 1777 / Fungal bowstring 53088 (struct 43672) | — | 2 | Acadia shortbow | data | high |
| 10 | Acadia longbow | 63327 | 55 | 58.3 | 1 ← 1× 63401 + bowstring (43672) | — | 2 | Acadia longbow | data | high |
| 11 | Orikalkum crossbow (unstrung) | 63373 | 63 | 87 | 1 ← 1× Mahogany stock 9450 + 1× Orikalkum limbs 63361 | — | 2 | Orikalkum crossbow (unstrung) | data | high |
| 12 | Necronium crossbow (unstrung) | 63375 | 73 | 102 | 1 ← 1× Yew stock 9452 + 1× Necronium limbs 63363 | — | 2 | Necronium crossbow (unstrung) | data | high |
| 13 | Bane crossbow (unstrung) | 63377 | 83 | 114 | 1 ← 1× Magic stock 25483 + 1× Bane limbs 63365 | — | 2 | Bane crossbow (unstrung) | data | high |
| 14 | Elder crossbow (unstrung) | 63379 | 93 | 143 | 1 ← 1× Elder stock 63371 + 1× Elder rune limbs 63367 | — | 2 | Elder crossbow (unstrung) | data | high |
| 15 | Orikalkum crossbow | 63309 | 63 | 43.5 | 1 ← 1× 63373 + 1× Crossbow string 9438 | — | 2 | Orikalkum crossbow | data | high |
| 16 | Necronium crossbow | 63311 | 73 | 51 | 1 ← 1× 63375 + 1× 9438 | — | 2 | Necronium crossbow | data | high |
| 17 | Bane crossbow | 63313 | 83 | 57 | 1 ← 1× 63377 + 1× 9438 | — | 2 | Bane crossbow | data | high |
| 18 | Elder crossbow | 63315 | 93 | 71.5 | 1 ← 1× 63379 + 1× 9438 | — | 2 | Elder crossbow | data | high |
| 19 | Orikalkum arrow | 63269 | 60 | 225 (15 × 15) | 15 ← 15× Orikalkum arrowheads 63381 + 15× Headless shaft 53 | — | 2 | Orikalkum arrow | data | high |
| 20 | Necronium arrow | 63274 | 70 | 243 (16.2 × 15) | 15 ← 15× 63386 + 15× 53 | — | 2 | Necronium arrow | data | high |
| 21 | Bane arrow | 63279 | 80 | 262.5 (17.5 × 15) | 15 ← 15× 63391 + 15× 53 | — | 2 | Bane arrow | data | high |
| 22 | Elder rune arrow | 63284 | 90 | 280.5 (18.7 × 15) | 15 ← 15× 63396 + 15× 53 | — | 2 | Elder rune arrow | data | high |
| 23 | Dark arrow | 29617 | 70 | 262.5 (17.5 × 15) | 15 ← 15× Dark arrowheads 29729 + 15× 53 | — | 2 | Dark arrow | data | high |
| 24 | Orikalkum bolts | 63289 | 63 | 112 (11.2 × 10) | 10 ← 10× Orikalkum bolts (unf) 63341 + 10× feather (struct 14981) | — | 1 | Orikalkum bolts | data | high |
| 25 | Necronium bolts | 63294 | 73 | 125 (12.5 × 10) | 10 ← 10× 63346 + 10× feather | — | 1 | Necronium bolts | data | high |
| 26 | Bane bolts | 63299 | 83 | 137 (13.7 × 10) | 10 ← 10× 63351 + 10× feather | — | 1 | Bane bolts | data | high |
| 27 | Elder rune bolts | 63304 | 93 | 150 (15 × 10) | 10 ← 10× 63356 + 10× feather | — | 1 | Elder rune bolts | data | high |
| 28 | Elder shaft | 47549 | 90 | 22.5 (wiki item page: 20; `Fletching` page and cache: 22.5) | 15 ← 1× Elder logs 29556 | Knife | 3 | Elder shaft | data | high |
| 29 | Elder headless shaft | 47554 | 90 | 15 (1.0 × 15) | 15 ← 15× Elder shaft 47549 + 15× feather (14981) | — | 2 | Elder headless shaft | data | high |

### 5.2 Ordinary but optional rows (priority medium)

| # | Item | 950 record → output | Level | Base XP per batch | Batch / inputs | Tools | Ticks | Wiki page | Feasibility | Priority |
|---|---|---|---|---|---|---|---|---|---|---|
| 30–36 | Off-hand bronze/iron/steel/mithril/adamant/rune/dragon crossbow | 25881 / 25883 / 25885 / 25887 / 25889 / 25891 / 25894 | 3 / 13 / 23 / 33 / 43 / 53 / 63 | 4 / 8 / 14 / 21 / 29 / 35.5 / 100 | 1 ← 1× unstrung (9454 / 9457 / 9459 / 9461 / 9463 / 9465 / 25478) + 1× Crossbow string 9438 | — | 2 | Off-hand bronze crossbow … Off-hand dragon crossbow | data | medium |
| 37–43 | Bronze/iron/steel/mithril/adamant/rune/dragon 2h crossbow | 25919 / 25921 / 25923 / 25925 / 25927 / 25929 / 25932 | 3 / 13 / 23 / 33 / 43 / 53 / 63 | 4 / 8 / 14 / 21 / 29 / 35.5 / 100 | as 30–36 | — | 2 | Bronze 2h crossbow … Dragon 2h crossbow | data | medium |
| 44–47 | Off-hand orikalkum/necronium/bane/elder crossbow | 63331 / 63333 / 63335 / 63337 | 63 / 73 / 83 / 93 | 43.5 / 51 / 57 / 71.5 | 1 ← 1× unstrung (63373 / 63375 / 63377 / 63379) + 1× 9438 | — | 2 | Off-hand orikalkum crossbow … | data | medium |
| 48–51 | Orikalkum/necronium/bane/elder 2h crossbow | 63317 / 63319 / 63321 / 63323 | 63 / 73 / 83 / 93 | 43.5 / 51 / 57 / 71.5 | as 44–47 | — | 2 | Orikalkum 2h crossbow … | data | medium |
| 52–58 | Off-hand bronze/iron/steel/mithril/adamant/rune/dragon dart | 25909 / 25910 / 25911 / 25913 / 25914 / 25915 / 25916 | 11 / 22 / 37 / 52 / 67 / 81 / 95 | 18 / 38 / 75 / 112 / 150 / 188 / 250 (1.8 … 25 × 10) | 10 ← 10× dart tip (819 / 820 / 821 / 822 / 823 / 824 / 11232) + 10× feather (14981) | — | 1 | Off-hand bronze dart … | data | medium |
| 59 | Wood box | 54895 | 1 | 10 | 1 ← 6× Logs 1511 | Knife | 4 | Wood box | data (the box's log-storage behaviour is not part of this row) | medium |
| 60–68 | Oak / willow / teak / maple / acadia / mahogany / yew / magic / elder wood box | 54897 / 54899 / 54901 / 54903 / 54905 / 54907 / 54909 / 54911 / 54913 | 10 / 20 / 30 / 40 / 50 / 60 / 70 / 80 / 90 | 20 / 33 / 58 / 83 / 100 / 123 / 150 / 166 / 202 | 1 ← 6× tier logs (1521 / 1519 / 6333 / 1517 / 40285 / 6332 / 1515 / 1513 / 29556) + 1× previous box | Knife | 4 | Oak wood box … Elder wood box | data | medium |
| 69 | Eternal magic wood box | 58253 | 100 | 242 | 1 ← 6× Eternal magic logs 58250 + 1× Elder wood box 54913 | Knife | 4 | Eternal magic wood box | data | medium |
| 70 | Pearl bolt tips from oyster pearls | 25480 → 46 | 41 | 3.2 | 24 tips ← 1× Oyster pearls 413 | Chisel 1755 | 4 | Pearl bolt tips | data (replaces the hand-built copy) | medium |
| 71 | Eternal magic shaft | 58101 | 100 | 25 | 30 ← 1× Eternal magic logs 58250 | Knife | 3 | Eternal magic shaft | data | medium |
| 72 | Eternal magic headless shaft | 58106 | 100 | 18 (1.2 × 15) | 15 ← 15× 58101 + 15× feather (14981) | — | 2 | Eternal magic headless shaft | data | medium |
| 73 | Eternal magic shortbow (unstrung) | 58099 | 100 | 90 | 1 ← 1× 58250 | Knife | 3 | Eternal magic shortbow (unstrung) | data | medium |
| 74 | Eternal magic longbow (unstrung) | 63403 | 105 | 106 | 1 ← 1× 58250 | Knife | 3 | Eternal magic longbow (unstrung) | data | medium |
| 75 | Eternal magic shortbow | 58064 | 100 | 50 | 1 ← 1× 58099 + bowstring (43672) | — | 2 | Eternal magic shortbow | data | medium |
| 76 | Eternal magic longbow | 63329 | 105 | 58.5 | 1 ← 1× 63403 + bowstring (43672) | — | 2 | Eternal magic longbow | data | medium |
| 77 | Eternal magic stock | 58090 | 103 | 102 | 1 ← 1× 58250 | Knife | 3 | Eternal magic stock | data | medium |
| 78 | Primal crossbow (unstrung) | 58092 | 103 | 90 | 1 ← 1× Eternal magic stock 58090 + 1× Primal limbs 58088 | — | 2 | Primal crossbow (unstrung) | data | medium |
| 79–81 | Primal crossbow / off-hand / 2h | 58046 / 58055 / 63325 | 103 | 45 | 1 ← 1× 58092 + 1× 9438 | — | 2 | Primal crossbow, Off-hand primal crossbow, Primal 2h crossbow | data | medium |
| 82 | Primal arrow | 58036 | 100 | 300 (20 × 15; the `Fletching` page table says 9.8 each — item page and cache say 20) | 15 ← 15× Primal arrowheads 58094 + 15× Eternal magic headless shaft 58106 | — | 2 | Primal arrow | data | medium |
| 83 | Primal bolts | 58041 | 103 | 162 (16.2 × 10) | 10 ← 10× Primal bolts (unf) 58083 + 10× feather (14981) | — | 1 | Primal bolts | data | medium |
| 84 | Eternal magic wand (inert) | 58505 | 100 | 90 | 1 ← 1× 58250 | Knife | 3 | Eternal magic wand (inert) | data | medium |
| 85 | Eternal magic orb (inert) | 58516 | 100 | 90 | 1 ← 1× 58250 | Knife | 3 | Eternal magic orb (inert) | data | medium |
| 86 | Eternal magic staff (inert) | 58494 | 100 | 185 | 1 ← 2× 58250 | Knife | 3 | Eternal magic staff (inert) | data | medium |
| 87 | Broad arrow | 4160 | 52 | 225 (15 × 15) | 15 ← 15× Broad arrowheads 13278 + 15× Headless shaft 53 | — | 2 | Broad arrow | code — gate `2641=62 2646=50`: 300 Slayer points after Smoking Kills (`Broad arrow`); needs a persisted unlock flag and a purchase route on the existing Slayer points (`Native950Slayer.spend`) | medium |
| 88 | Broad-tipped bolts | 13280 | 55 | 30 (3 × 10) | 10 ← 10× Unfinished broad bolts 13279 + 10× feather (14981) | — | 1 | Broad-tipped bolts | code — same unlock as 87 | medium |
| 89 | Blurite 2h crossbow | 44365 | 16 | 8 | 1 ← 1× Blurite crossbow (unstrung) 9456 + 1× 9438 | — | 2 | Blurite 2h crossbow | code — gate `2641=61 2646=8` The Knight's Sword (`Native950Quests.state`) | medium |
| 90 | Off-hand blurite crossbow | 44366 | 16 | 8 | as 89 | — | 2 | Off-hand blurite crossbow | code — same gate | medium |

### 5.3 Specialist ammunition (priority low)

| # | Item | 950 record → output | Level | Base XP per batch | Batch / inputs | Tools | Ticks | Wiki page | Feasibility | Priority |
|---|---|---|---|---|---|---|---|---|---|---|
| 91 | Mithril grapple (unf) | 9418 | 59 | 11 | 1 ← 1× Mithril bolts 9142 + 1× Mithril grapple tip 9416 | — | 2 | Mithril grapple (unf) | data (the finished grapple 9419 = unf + rope has **no** cache record; see 6) | low |
| 92 | Bakriminel bolt shafts | 24122 | 93 | 0 (no `2697`; wiki 0) | 10 ← 1× Bloodwood logs 24121 | — | 3 | Bakriminel bolt shafts | data (reader must accept a missing `2697` as 0 XP) | low |
| 93 | Bakriminel bolts | 24116 | 93 | 130 (13 × 10) | 10 ← 10× 24122 + 10× Bakriminel bolt tips 24127 | — | 2 | Bakriminel bolts | data; the retail "must be done near the bloodwood tree" rule (objects 4135/18493/19153/24263/95872/98690) is a location check the implementation may add as `code` or state as an approximation | low |
| 94–104 | Opal / sapphire / jade / pearl / emerald / red topaz / ruby / diamond / dragonstone / onyx / hydrix bakriminel bolts | 41634 / 41639 / 41644 / 41649 / 41654 / 41659 / 41664 / 41669 / 41674 / 41679 / 41684 | 89 / 90 / 91 / 92 / 93 / 94 / 95 / 96 / 97 / 98 / 99 | 114 / 115 / 116 / 117 / 118 / 119 / 120 / 121 / 124 / 125 / 126 (11.4 … 12.6 × 10) | 10 ← 10× Bakriminel bolts 24116 + 10× gem tips (45 / 9189 / 9187 / 46 / 9190 / 9188 / 9191 / 9192 / 9193 / 9194 / 31867) | — | 2 | Opal bakriminel bolts … Hydrix bakriminel bolts | data | low |
| 105 | Ascension bolts | 28465 | 90 | 200 (20 × 10) | 10 ← 10× Ascension shard 28436 | — | 2 | Ascension bolts | data | low |
| 106 | Ascendri bolts | 31868 | 80 | 106 (10.6 × 10) | 10 ← 10× Ascension bolts 28465 + 10× Hydrix bolt tips 31867 | — | 2 | Ascendri bolts | data | low |
| 107 | Kebbit bolts | 10158 | 32 | 5 | 6 ← 1× Kebbit spike 10105 | wiki: Chisel (cache lists no tool; add chisel 1755 as the wiki tool) | 3 | Kebbit bolts | data | low |
| 108 | Long kebbit bolts | 10159 | 83 | 7.9 | 6 ← 1× Long kebbit spike 10107 | as 107 | 3 | Long kebbit bolts | data | low |
| 109 | Sagaie shaft | 21353 | 83 | 0 (no `2697`; wiki 0.0) | 5 ← 1× Hardened straight root 21351 | — | 3 | Sagaie shaft | data | low |
| 110 | Sagaie | 21364 | 83 | 200 (40 × 5) | 5 ← 5× Sagaie shaft 21353 + 5× Mutated vine 21358 | — | 1 | Sagaie | data | low |
| 111 | Bolas | 21365 | 87 | 50 | 1 ← 2× Excrescence 21359 + 1× Mutated vine 21358 | — | 3 | Bolas | data | low |
| 112 | Ogre arrow shaft | 2864 | 5 | 1.6 per log (cache, no `2686`; wiki item page 6.4 per log = 1.6 per shaft — record both, cache used) | 4 ← 1× Achey tree logs 2862 | Knife | 2 | Ogre arrow shaft | code — gate `2641=62 2646=44` Big Chompy Bird Hunting | low |
| 113 | Wolf bone arrowheads | 2861 | 5 | 2.5 | 4 ← 1× Wolf bones 2859 | Chisel | 2 | Wolf bone arrowheads | code — same gate | low |
| 114 | Flighted ogre arrow | 2865 | 5 | 5.4 (0.9 × 6) | 6 ← 6× Ogre arrow shaft 2864 + 24× feather (struct 14982: 4 per shaft; the wiki infobox lists 6 feathers — cache used) | — | 2 | Flighted ogre arrow | code — same gate | low |
| 115 | Ogre arrow | 2866 | 5 | 6 (1 × 6) | 6 ← 6× Flighted ogre arrow 2865 + 6× Wolf bone arrowheads 2861 | — | 2 | Ogre arrow | code — same gate | low |
| 116–122 | Bronze / iron / steel / black / mithril / adamant / rune brutal | 4773 / 4778 / 4783 / 4788 / 4793 / 4798 / 4803 | 7 / 18 / 33 / 38 / 49 / 62 / 77 | 8.4 / 15.6 / 30.6 / 38.4 / 45 / 60.6 / 75 (1.4 / 2.6 / 5.1 / 6.4 / 7.5 / 10.1 / 12.5 × 6; the `Fletching` page lists black brutal as 1.1 each — item page and cache say 6.4) | 6 ← 6× Flighted ogre arrow 2865 + 6× nails (4819 / 4820 / 1539 / 4821 / 4822 / 4823 / 4824) | — | 2 | Bronze brutal … Rune brutal, Brutal arrows | code — gate `2641=62 2646=7` Zogre Flesh Eaters | low |
| 123 | Unstrung ogre composite bow | 4825 | 30 | 45 | 1 ← 1× Achey tree logs 2862 + 1× Wolf bones 2859 | Knife | 3 | Ogre composite bow | code — gate `2641=62 2646=6` | low |
| 124 | Ogre composite bow | 4827 | 30 | 45 | 1 ← 1× 4825 + bowstring (43672) | — | 2 | Ogre composite bow | code — same gate | low |
| 125 | Headless dinarrow | 53033 | 95 | 15 (1 × 15) | 15 ← 15× Tempered fungal shaft 53083 + 15× Dinosaur 'propellant' 53073 | — | 2 | Headless dinarrow | data (materials come from Anachronia; see 6) | low |
| 126 | Dinarrow | 53038 | 95 | 300 (20 × 15) | 15 ← 15× Sharp shell shard 53093 + 15× Headless dinarrow 53033 | — | 2 | Dinarrow | data | low |
| 127 | Splintering arrows | 52289 | 95 | 300 (20 × 15) | 15 ← 15× Splintering arrow tips 52284 + 15× Elder headless shaft 47554 | — | 2 | Splintering arrows | data | low |
| 128 | Deathspore arrows | 52299 | 95 | 300 (20 × 15) | 15 ← 15× Deathspore arrow tips 52294 + 15× 47554 | — | 2 | Deathspore arrows | data | low |
| 129 | Stalker arrow | 41575 | 95 | 262.5 (17.5 × 15) | 15 ← 15× Dark arrow 29617 + 15× Stalker essence 41589 | — | 2 | Stalker arrow | data | low |
| 130–133 | Jas dragonbane / Ful / Wen / Bik arrow | 53043 / 53055 / 53060 / 53065 | 95 | 285 (19 × 15) | 15 ← 15× Dinarrow 53038 + 45× resonant anima (structs 43648 / 43649 / 43666 / 43667: tradeable 51804 / 51810 / 51808 / 51806 or untradeable 51805 / 51811 / 51809 / 51807, 3 per arrow) | — | 7 | Jas dragonbane arrow | data (alternative struct with two anima variants) | low |
| 134 | Bundle of bamboo | 37744 | 96 | 100 | 1 ← 5× Bamboo 37770 **or** 2× Golden bamboo 37771 (struct 14696, no fixed input) | — | 3 | Bundle of bamboo | data (reader must accept a record whose only input is an alternative struct with differing amounts) | low |
| 135 | Tortle trap | 37775 | 96 | 100 | as 134 | — | 3 (wiki gives no ticks; use 3 as for 134) | Tortle trap | data | low |
| 136 | Wooden spear | 47944 | 1 | 10 | 1 ← 1× Jungle logs 47942 | — | 4 | Wooden spear | data | low |
| 137 | Eldritch crossbow | 47470 | 96 | 600 | 1 ← 1× Eldritch crossbow limb 47490 + 1× stock 47492 + 1× mechanism 47494 | — | wiki: none | Eldritch crossbow | data | low |

### 5.4 Cross-cutting data additions (apply to existing rows)

| # | What | Cache evidence | Wiki page | Feasibility | Priority |
|---|---|---|---|---|---|
| 138 | Any feather for headless shafts, bolts, darts, elder/eternal headless shafts, broad bolts, primal bolts | struct 14981 = {314, 10090, 10088, 10089, 10087, 10091, 11525} ×1 per unit; struct 14982 = the same set ×4 (flighted ogre arrows) | Feather, Headless shaft | data (`Recipe.withAlternatives`) | low |
| 139 | Fungal bowstring as an alternative to bowstring on every bow stringing row (normal → eternal magic, ogre composite) | struct 43672 = {1777, 53088} | Bowstring, Fungal bowstring | data (`Recipe.withAlternatives`) | low |
| 140 | Router must consult alternatives | `Native950Production.matchesPair`/`matchesInventory` only scan `consumed`; `usesInput` already handles alternatives | — | code (one-line change each) | low |
| 141 | Per-family tick timing | wiki `ticks`: knife carving 3, wood boxes 4, bolt tips 4, stringing/joining/feathering shafts/tipping arrows/gem bolts 2, feathering bolts and darts 1, sagaie 1, wooden spear 4, Jas-family arrows 7 | Shaft, Wood box, Opal bolt tips, Shortbow, Bronze bolts, Bronze dart, … | data (`Recipe.delay` = ticks − 1) | medium |

Count: rows 1–137 cover 137 distinct cache records (families are numbered inclusively, e.g. 30–36 is seven records); rows 138–141 are cross-cutting changes to existing rows.

## 6. (C) Out of reach — retail systems flagged, not built

| Retail content | 950 evidence | Concrete blocker |
|---|---|---|
| Eternal magic shortbow Mk.1–5 and (martial); primal crossbow Mk.1–5 and (martial); off-hand primal crossbow Mk.1–5 and (martial) | 58066–58072, 58048–58054, 58057–58063; `2641=64 2646=25`; XP 1,700 → 33,600 per upgrade | Retail consumes the materials into an **unfinished fletching item** that is worked in 20-progress batches every 4 ticks (`Unfinished fletching item`), and the martial step needs a **fletching workbench** (objects 114907, 125717, 125718, 128564, 131891–131893; `Fletching workbench`). Needs a progress-carrying item state and an object interaction that the production surfaces do not model. `system`. |
| Masterwork bow (110) | 58113 / 58114 / 58223 Masterwork bow, 58117 Waxed masterwork string, 58145 Composite wood cylinder, 58148 / 58149 bow limbs, 58130–58140 shavings; all `2641=62 2646=321`, level 110 | Multi-stage workbench project with shavings, glue and string steps (`Masterwork bow`, `Log shavings`); gated by unlock 321. `system`. |
| Scrimshaw (all 30 records 26283–26310, 33892–33914, 38823–38832, 43175–43179; 4,000 XP each) | `2641=62 2646=51…177` | Player-owned port workshop and ancient-bones materials (`Scrimshaw`). `system`. |
| Death Lotus darts, Elite Death Lotus darts (main/off-hand) | 30574 / 30575 / 43068 / 43069; `2646=90` | Player-owned port unlock (`Death Lotus dart`). `system`. |
| Blisterwood staff/polearm/stakes/wand/orb/sickles/stock/stake-thrower crossbow, blisterwood shaft | 21580–21582, 28575, 35691–35703, 37259; `2646=45 / 135 / 142` | Quest content (The Branches of Darkmeyer, River of Blood) with quest-only logs (`Blisterwood shaft`). `system`. |
| Black stone arrows | 47501; `2646=202`; 92, 189 XP | Quest unlock (Curse of the Black Stone series); materials from the Ambassador. `system`. |
| Havensilver bolt / +1 / +2 | 60312 / 60317 / 60322; `2646=327`; unf bolts 60307 are a Smithing record (`2640=14`) | Sanctum of Rebirth unlock chain; the base bolts depend on the new-content Smithing record. `system`. |
| Draconic shards | 60538; `2646=324`; 120 per Draconic visage | Unlock 324 (Sanctum/Dragonkin content). `system`. |
| Fungal bowstring and tempered fungal shaft | 53088 (82, 75.2 XP, 5 shafts at a spinning wheel, category 10652 "Spinning Wheel – Fletching"); 53083 (record reads 1 fungal bowstring → 1 shaft, 196.1 XP, options 'Flight'/'Grind') | Tempered fungal shafts come from zygomite carestyling on Anachronia (Hunter); the 53083 record is not a training recipe and the bowstring needs the spinning-wheel route owned by Crafting. Flag; the bowstring row is `code` if Crafting's `Spin` menu accepts Fletching rows later. |
| Protean logs (fletch / fletch & burn, unstable) | 34529 / 34531 / 56650 / 56651; XP 0 in the cache, `2641=17` for fletch-and-burn | Protean XP is computed per level outside the record; the burn variant needs Firemaking interplay. `system`. |
| Dungeoneering fletching (91 records, `2646=5`) | `reports/fletching-audit/dung.txt` | Dungeon instancing. `system`. |
| Enhanced grappling hook | 42453; no Fletching XP (`rewardType 0`) | Not a Fletching training record. |
| Pernix's quiver, Bow of the Last Guardian, Enchantment of dispelling, Sana's fyrtorch, Broken dishes | 52495 (99, 1,000 XP), 53338 (95, 2,000), 53357 (80, 2,000), 52246 (80, 10,000), 41469 (0 XP) | Boss-drop or quest assemblies, not training. |
| Birdhouses (normal → eternal) | 60706–60726: `2640=11` Crafting level 5–100, secondary Fletching `2641=19 2646=10…`, XP `2697` Crafting + `2699` Fletching 5 each | Crafting-primary Hunter-system item (`Birdhouse`); belongs to the Crafting/Hunter owners. |
| Mithril grapple (finished) | 9419 carries no production params; wiki: unf + rope, 1 tick | No cache record → building it would invent a row. Leave the unf step (row 91) only. |
| Portable fletcher | objects 106598–106600 | 5-minute deployable station with 10 % material save / 1.1× XP (`Portable fletcher`); deployment/timer system. |
| Crystal knife, beaver familiar, Wergali incense, arrow proficiency (batches of 30 at 104), Master Fledger/karate-fletch perks | wiki `Fletching`, `Pay-to-play Fletching training` | Familiar/incense/level-104 proficiency modifiers are outside the record data; `2653` does not encode the level-104 batch size. Not modelled; state as approximation. |
| Bakriminel proximity rule | `Bakriminel bolts` line 27 | Requires a "near a bloodwood tree" location test; optional `code` (see row 93). |

## 7. (D) Prioritised implementation plan

### 7.1 Order of work

1. **Cache-driven Fletching reader and pins (data foundation; unblocks everything).** New `game/com/rs/game/player/client/Native950FletchingAssets.java` (copy the structure of `Native950CraftingAssets.product`, reading its own pin file) with these differences: (a) base XP = `d.getCSOpcode(2697, reward.getCSOpcode(2697,-1))` so alias records (34672…34677, 41378, 63267, 63268) keep their own XP; (b) when the record carries `2686`, XP per batch = `2697/10 × 2653` and every `2655..` input amount is multiplied by `2653`; (c) a missing `2697` is 0 XP, not a rejection; (d) every `2675..2684` struct is registered through `Recipe.withAlternatives(canonical, others…)` (canonical = first struct entry; amounts taken from the struct, e.g. 4 feathers per ogre shaft) instead of choosing one preferred item, and a record whose only input is a struct (bundle of bamboo) becomes one alternative family; (e) an explicit `Gate` argument (`2641/2646` pair) admits gated records and returns the pair so the recipe can be wrapped; (f) delay and animation are supplied per row from the table in 7.2. New pin file `resources/native950/fletching-fourthpass-950.properties` generated by a new probe `tools/Native950FletchingAssetDump.java` (same SHA-256 method as `tools/Native950ProductionThirdPassAssetDump.java`: item index 19 shift 8, struct 22 shift 5, sequence 20 shift 7), containing the 232 item ids listed in 7.4, structs 14981, 14982, 43672, 14696, 43648, 43649, 43666, 43667, and re-pinning the sequences it uses (24938, 24939, 24940, 24943, 24945–24958, 6671–6677, 19516, 886) so `verifyCacheBindings()` in the new class is self-contained. Hook: one line in `game/com/rs/tools/modern/Native950CachePreflight.java` (`Native950FletchingAssets.verifyCacheBindings();`).
2. **Row registry.** New `resources/native950/fletching-recipes-950.tsv` (`display_id`, `family`, `delay`, `animation`, `gate`, `priority`, `wiki_page`) and new `Native950FletchingRecipes.java` that reads it and returns `Recipe` rows; one-line hook in `Native950ProductionRecipes.appendTo` (`rows.addAll(Native950FletchingRecipes.rows());`). In `Native950Production.recipes()` change the `Fletchables` loop to `continue` for every enum row whose product is supplied by the TSV (all 94 are; the loop then contributes nothing for Fletching, which fixes every A.2 inaccuracy at once) and drop the 11 `Cut bolt tips` ids and the hand-built oyster-pearls row from `Native950ProductionRecipes` in favour of TSV rows for 45, 9187, 46, 25480, 9188–9194, 31867 (same `product()` numbers, delay 3). Labels become `Fletch: <output name>` (rename the label filter in `Native950ProductionTest`).
3. **Gates.** Add an optional gate to `Native950Production.Recipe` in the same style as `withAlternatives`: `withGate(java.util.function.Function<Player,String> refusal)` storing a single field, and one added line at the top of `refusal(Player)` (`if(gate!=null){String g=gate.apply(player);if(g!=null)return g;}`). Gate providers in new `Native950FletchingGates.java`: `2641=61 2646=8` and `2641=62 2646=44 / 7 / 6` → completed/started state of The Knight's Sword, Big Chompy Bird Hunting, Zogre Flesh Eaters via `Native950Quests` (its `state(q)` returns 0/1/2 from the legacy quest manager; wire the three catalog keys); `2641=62 2646=50` → a persisted "broad ammunition unlocked" flag bought for 300 Slayer points through `Native950Slayer.spend(300)` from a new `;;nxt fletching unlock` dev route and, if the Slayer owner exposes a reward menu, that menu. Everything else with `2641≠0` stays excluded (section 6).
4. **Timing and animations (7.2).** `Recipe.delay = ticks − 1` (delay 0 is accepted by the constructor and by `Native950ProductionAction.processWithDelay`, giving one batch per tick for bolt/dart feathering). Animations: knife rows reuse the pinned family already used for the same wood (24938 normal/elder, 24940 oak/mahogany, 24943 willow/maple/yew, 24939 magic); acadia and eternal magic carving reuse 24943 / 24939 respectively and teak 24940 (stated approximation: the wiki has no sequence ids); stringing reuses 24945–24951 (short) / 24952–24958 (long) by tier with acadia → the maple pair and eternal magic → the elder pair (approximation); crossbow stringing keeps 6671–6677, joining −1, feathering/tipping 19516, bolt tips 886.
5. **Router.** `Native950Production.matchesPair` and `matchesInventory`: use `r.usesInput(id)` instead of scanning `consumed` so yellow/red/blue/stripy/orange/wimpy feathers and fungal bowstring open the menu; `Native950ProductionMenu.match` already matches on the catalog display's `2655..` materials and every new display is present in `production-ui-catalog-950.properties` (categories 6947–6955, 13276, 7994, 6533, 6948, 6960, 6959, 11345–11347, 13202, 6967, 6968, 11348–11350, 13193, 13195, 11727, 6961, 6957, 6969, 13201).
6. **Dev commands.** `;;nxt fletching` → supply knife, 5 acadia logs, 5 elder logs, crossbow string, orikalkum limbs and headless shafts for a quick check (no teleport is required: fletching has no station; if the Catherby anchor used by `Native950FishingCookingAcceptance` exists in `Native950DevelopmentCommands`, add `;;nxt fletching tele` next to Hickton 575).
7. **Repair `Native950ProductionAcceptance`** first check: knife-on-logs now opens the native 1370/1371 grid (`Native950ProductionMenu.open` → `openChoices`), so its 1188 `choose()` responses select nothing; drive the grid exactly as `Native950ProductionUiAcceptance.select(f,52)` + `nativeButton(1371,20,…)` quantity 5 + `response(1370,30)` do, keep every other assertion, and empty the tool belt (`Native950Toolbelt` state map) in any tool-less scenario. Update `Native950ProductionTest.originalFletchingBatchAndRecipeLevelsAreRetained` to the cache numbers (15 shafts for 5 XP, bronze arrows 15+15 → 15 for 19.5 XP).
8. **Acceptance and unit tests (7.3).**
9. **Reports**: `reports/fletching.md`.

### 7.2 Timing/animation table used by the TSV

| Family | Rows | Ticks (wiki) | `delay` | Animation |
|---|---|---|---|---|
| Knife carving: shafts, bows (unstrung), stocks, ogre shafts, composite bow, inert wand/orb/staff | 1–8, 28, 71, 73–74, 77, 84–86, 112, 123 and the 32 existing carving rows | 3 | 2 | per-wood pinned knife sequence (24938/24940/24943/24939) |
| Wood boxes | 59–69 | 4 | 3 | 24938 family by wood |
| Bolt tips (chisel) | 70 and the 11 existing tip rows | 4 | 3 | 886 |
| Stringing bows, joining/stringing crossbows, feathering shafts, tipping arrows, gem/bakriminel/ascension bolts, grapple | 9–23, 29–51, 72, 75–76, 78–83, 87, 89–90, 93–106, 113–115, 116–122, 124–129 | 2 | 1 | 24945–24958 (bows), 6671–6677 (crossbow stringing), −1 (joining), 19516 (ammunition) |
| Feathering bolts and darts, sagaie | 24–27, 52–58, 83, 88, 110 | 1 | 0 | 19516 |
| Kebbit bolts, sagaie shaft, bolas, bundle of bamboo, tortle trap | 107–109, 111, 134–135 | 3 | 2 | 886 (kebbit, chisel) / 19516 |
| Wooden spear | 136 | 4 | 3 | 24938 |
| Jas / Ful / Wen / Bik arrows | 130–133 | 7 | 6 | 19516 |

### 7.3 Acceptance checks to add (`Native950FletchingFourthPassAcceptance`, Fixture pattern of `Native950ProductionUiAcceptance`)

1. Level gates: teak shafts refused at 29 and accepted at 30 (30 shafts, +11.2 XP, 3 ticks per batch); acadia shortbow (unstrung) at 50; elder stock at 93; eternal magic shaft at 100 (30 per log, 25 XP).
2. Alias XP: oak logs → 20 shafts for 7.5 XP (regression of the reader fix), mahogany → 45 for 15.
3. Stringing with alternatives: acadia longbow (unstrung) + bowstring → 63327 (+58.3); the same with fungal bowstring 53088 only; menu opens from either string.
4. Crossbow chain: elder stock + elder rune limbs → 63379 (+143), then 63379 + crossbow string → 63315 / 63337 / 63323 through the String Crossbows category, each +71.5, 2 ticks.
5. Ammunition 15/10 semantics: orikalkum arrowheads ×15 + headless ×15 → 15 orikalkum arrows for 225 XP; bane bolts (unf) ×10 + yellow feathers ×10 → 10 bane bolts for 137 XP, one batch per tick; off-hand rune darts 10 for 188; dark arrows 262.5.
6. Wood boxes: 6 logs → wood box (10 XP, 4 ticks); oak box consumes the wood box.
7. Broad arrows: refused with "learn how to fletch broad arrows" before the unlock, accepted after `Native950FletchingGates.unlockBroad` (300 points deducted), flag survives a `Native950SkillProgress` encode/decode round-trip.
8. Blurite 2h crossbow refused without The Knight's Sword state and accepted after the quest state is set in the fixture.
9. Timing: measure ticks between consecutive batches for a carving row (3), a stringing row (2) and a bolt row (1).
10. Make-X cap 60 batches for headless shafts with 1,000 shafts and feathers; full-backpack stop for an unstackable product (stocks) with a clear refusal; walking cancels a carving action without consuming the log; XP after each batch equals the cache base XP to 0.01.
11. Unit tests (`tests/modern947/Native950FletchingTest.java`): per-item vs per-batch XP rule on synthetic records, alias XP preference, alternative registration from structs, delay table, gate persistence round-trip, TSV parse (every display id in the TSV verifies and has a catalog category).
12. Regression runs: `Native950ProductionAcceptance` (repaired), `Native950ProductionUiAcceptance`, `Native950ProductionThirdPassAcceptance`, `Native950ProductionTest`, full `s4_compile fletching`.

### 7.4 Pins needed (`fletching-fourthpass-950.properties`)

232 item ids (all present in `dumps/items.txt`): 45 46 52 53 314 413 819 820 821 822 823 824 946 1511 1513 1515 1517 1519 1521 1539 1755 1777 2859 2861 2862 2864 2865 2866 4160 4773 4778 4783 4788 4793 4798 4803 4819 4820 4821 4822 4823 4824 4825 4827 6332 6333 9142 9187 9188 9189 9190 9191 9192 9193 9194 9416 9418 9438 9446 9450 9452 9454 9456 9457 9459 9461 9463 9465 10087 10088 10089 10090 10091 10105 10107 10158 10159 11232 11525 13278 13279 13280 21351 21353 21358 21359 21364 21365 24116 24122 24127 25478 25480 25483 25881 25883 25885 25887 25889 25891 25894 25909 25910 25911 25913 25914 25915 25916 25919 25921 25923 25925 25927 25929 25932 28436 28465 29556 29617 29729 31867 31868 37744 37770 37771 37775 40285 41378 41575 41589 41634 41639 41644 41649 41654 41659 41664 41669 41674 41679 41684 44365 44366 47549 47554 47942 47944 52284 52289 52294 52299 53033 53038 53073 53083 53088 53093 54895 54897 54899 54901 54903 54905 54907 54909 54911 54913 58036 58041 58046 58055 58064 58083 58088 58090 58092 58094 58099 58101 58106 58250 58253 58494 58505 58516 63267 63268 63269 63274 63279 63284 63289 63294 63299 63304 63309 63311 63313 63315 63317 63319 63321 63323 63325 63327 63329 63331 63333 63335 63337 63339 63341 63346 63351 63356 63361 63363 63365 63367 63369 63371 63373 63375 63377 63379 63381 63386 63391 63396 63401 63403 63405 — plus the 94 existing enum products/inputs already pinned in `production-assets-950.properties` (re-pin them in the new file if the reader is made self-contained; never edit the shared file), the Jas-family inputs 51804–51811 and 47470/47490/47492/47494 if rows 130–133 and 137 are built, structs 14981 14982 43672 14696 43648 43649 43666 43667, sequences 886 6671–6677 19516 24938 24939 24940 24943 24945–24958.

### 7.5 Persistence

One byte appended to the version ≥ 5 block at the end of `Native950SkillProgress.encode()/decode()`: bit 0 = broad ammunition unlocked (Slayer 300-point purchase). Bounded (masked to the single defined bit on decode); versions 1–4 read as 0.

### 7.6 Wiki/cache disagreements to record in `reports/fletching.md`

Elder shaft XP (item page 20 / `Fletching` page and cache 22.5 — cache used); Primal arrow XP (`Fletching` page 9.8 each / item page and cache 20 — cache used); Black brutal (`Fletching` page 1.1 each / item page 6.4 total / cache 6.4 per arrow — cache used); Ogre arrow shaft (item page 6.4 per log / cache 1.6 per log with no per-item flag — cache used, low priority quest content); Flighted ogre arrow feathers (wiki 6 per 6 shafts / cache struct 14982 = 4 per shaft — cache used); Kebbit bolts tool (wiki chisel / cache none — wiki tool added); `Fletching/Level up table` still lists pre-rebalance levels (bronze bolts 9, longbow 10, iron arrows 15) while the item pages and the cache carry the 20 July 2026 values — item pages and cache used.

## 8. Wiki pages relied on

Fletching; Fletching/Level up table; Fletching/Experience table; Pay-to-play Fletching training; Free-to-play Fletching training; Calculator:Fletching; Calculator:Fletching/Gems to bolt tips; Bows; Bow; Shortbow (bow type); Longbow (bow type); Shieldbow (bow type); Shaft; Arrow shaft; Headless shaft; Headless arrow; Elder shaft; Elder headless shaft; Eternal magic shaft; Eternal magic headless shaft; Arrows; Arrow; Arrowheads; Arrowhead; Bolts; Bolt; Unfeathered bolts; Bolt tips; Gem bolt tips; Darts; Dart; Dart tip; Javelins; Javelin; Bowstring; Bow string; Fungal bowstring; Crossbow string; Crossbow stock; Crossbow limbs; Crossbow; Off-hand crossbow; Feather; Ogre arrow; Ogre arrow shaft; Flighted ogre arrow; Wolf bone arrowheads; Brutal arrows; Bronze brutal … Rune brutal; Ogre composite bow; Broad arrow; Broad arrows; Broad arrowheads; Broad-tipped bolts; Broad bolts; Bakriminel bolts; Bakriminel bolt shafts; Opal bakriminel bolts … Hydrix bakriminel bolts; Ascension bolts; Ascendri bolts; Bane arrows; Bane arrow; Kebbit bolts; Long kebbit bolts; Mithril grapple; Mithril grapple (unf); Sagaie; Sagaie shaft; Bolas; Bundle of bamboo; Tortle trap; Wood box; Oak wood box … Elder wood box; Eternal magic wood box; Portable fletcher; Beaver; Fletching workbench; Unfinished fletching item; Bloodwood tree; Masterwork bow; Log shavings; Death Lotus dart; Royal crossbow; Stalker arrow; Dark arrow; Dark arrowheads; Dinarrow; Headless dinarrow; Tempered fungal shaft; Splintering arrows; Deathspore arrows; Black stone arrows; Jas dragonbane arrow; Havensilver bolt +1; Draconic shards; Blisterwood shaft; Blisterwood stake-thrower crossbow; Eldritch crossbow; Wooden spear; Eternal magic wand (inert); Eternal magic orb (inert); Eternal magic staff (inert); Birdhouse; Wooden stock; Oak stock … Eternal magic stock; every unstrung/strung shortbow and longbow page (normal → eternal magic); every unstrung/strung/off-hand/2h crossbow page (bronze → primal, blurite, dragon); every arrow page (bronze → elder rune, dragon, dark, primal, fragment); every bolt page (bronze → elder rune, silver, blurite, gem-tipped, primal, fragment); every bolt-tip page; every dart and off-hand dart page. Raw wikitext for all of them is cached under `temp/skills4/wiki/fletching/` (fetched with `s4_wiki fletching "<Page>"`).

## 9. Evidence files (`reports/fletching-audit/`)

* `FletchingProbe.java` — dumps every item whose `2640` equals the requested category (run: `s4_probe fletching <path>/FletchingProbe.java FletchingProbe 19`); output re-run for this audit in `cache-records-raw.txt` (652 records).
* `clean_records.py` — removes noted variants and Dungeoneering records and marks each record HAVE/MISSING against `current-recipes.txt`; output `cache-records-main.txt` (344 in scope: 108 HAVE, 236 MISSING).
* `CurrentFletchingProbe.java` — lists the 106 recipes the baseline registry exposes with verification state; output `current-recipes.txt` (`TOTAL fletching recipes=106 unverified=0`).
* `ParamProbe.java`, `DisplayParamProbe.java` — raw param dumps used for the birdhouse (`2640=11`, `2641=19`), shavings (`2646=321`), havensilver (`2646=327`), fungal shaft and alias-shaft findings quoted above.
* `wiki_recipes.py` → `wiki-recipes.txt` — every `{{Infobox Recipe}}`/`{{Feather recipes}}` with a Fletching requirement parsed from the cached wiki pages (232 rows).
* `audit_tables.py` → `inaccuracies-generated.md` (source of table A.2) and `missing-generated.md` (earlier generated missing table; superseded by section 5).
* `dung.txt` — the 91 Dungeoneering records excluded from scope.
