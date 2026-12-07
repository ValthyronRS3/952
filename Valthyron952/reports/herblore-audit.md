# Herblore audit (fourth skill pass, revision 950)

Audit stage only: no gameplay change is made here. Worktree `temp/skills4/wt/herblore`, baseline `c1c2df5`.

Evidence committed next to this report (all under `reports/`):

| File | Content |
| --- | --- |
| `herblore-cache-950.tsv` | every item whose production category param `2640` is 9 (Herblore): 420 records sorted by level with level, output count, XP, inputs, alternative structs, tools, flags, plus the 10 alternative structs (`HerbloreCacheProbe`) |
| `herblore-live-rows-950.txt` | the 143 Herblore rows the server admits today through `Native950Production.recipes()` (`HerbloreLiveRecipesProbe`; re-run in this stage: `herblore rows=143 live=143`) |
| `herblore-wiki-calc-rows.tsv` | the 296 rows parsed from `Module:Skill calc/Herblore/data` |
| `herblore-fruit-probe-950.txt` | params of the primal fruits, vials, flasks, dusts and every record that outputs Primal fruit pulp or consumes a fruit (`HerbloreFruitProbe`) |
| `herblore-struct-probe-950.txt` | decoded alternative structs 36711, 25676, 36663, 41120, 18798, 19271, 44638, 14977, 36925, 36927 (`HerbloreStructProbe`) |
| `herblore-doseid-probe-950.txt` | options/params of the competing same-name potion ids (`HerbloreDoseIdProbe`) |
| `herblore-dose-chains-950.tsv` | 224 dose chains (vial 1-4, flask 1-6, crystal 1-6) derived by exact name from `dumps/items.txt`; ids referenced by a Herblore record are starred, 24 families carry competing ids (see 4.5) |
| `probes/*.java` | the five probe sources (run with `s4_probe herblore <file> <Main>`; `HerbloreLiveRecipesProbe` is in package `com.rs.game.player.client`) |

## 1. What is implemented today (exhaustive inventory)

Entry points (all through the native router `Native950Interactions`):

| Surface | Code path | Behaviour |
| --- | --- | --- |
| Backpack `Clean` on a grimy herb | `Native950Interactions.backpack()` line 1531 -> `Native950Production.cleaning(id)` (line 139) -> `Native950ProductionAction(recipe,1)` | One herb per click; `start()` sets action delay 1 so the herb completes on the following tick; animation -1; herb level gate; XP from `HerbCleaning.Herbs` |
| Item on item | `Native950Interactions` line 1376 `Native950Production.pair(a,b)` -> `Native950ProductionMenu.open` (Make-X 1/5/10/all on the native 1370/1371 grid) -> `Native950ProductionAction` | Level, materials, tools (backpack or tool belt) and space are re-checked before every completion; atomic `Native950Skilling.exchange`; `Skills.addXp(HERBLORE, xp)`; animation 363; `delay=1` |
| Backpack `Grind`/`Powder`/`Mix`/`Make` | `backpack()` line 1553 `Native950Production.inventoryRecipes(id,option)` (`matchesInventory`: `Clean ` / `Grind ` / `Mix ` label prefixes) | Same action; grinding animation 364, `delay=1`, tool 233 pestle and mortar retained |
| Herb tars | `Native950ProductionRecipes.appendTo` line 17 -> `Native950CraftingAssets.product("Mix tar",10142..10145,HERBLORE,363,delay 2,pestle 233)` | Cache-read level/XP/inputs; 15 swamp tar + 1 herb -> 15 tar per batch |

Cadence: `Native950ProductionAction.processWithDelay` returns `recipe.delay` and `ActionManager.process` decrements `actionDelay` before running the next completion, so a row with `delay=N` completes every `N+1` ticks (delay 1 = 2 ticks, delay 2 = 3 ticks, delay 0 = every tick); the first completion always lands on the second tick after `start()`.

Recipe sources (`Native950Production.recipes()`, lines 181-216): `HerbCleaning.Herbs` (23 rows, lines 181-182), `Herblore.Ingredients` (two-item rows only, lines 197-210; EVIL_*, HARMONY_MOSS, CHOPPED_ONION, juju vine rows, STARFLOWER, CRUSHED_GORAK_CLAW, RUBIUM, PHARMAKOS_BERRIES, SHRUNK_OGLEROOT skipped; SWAMP_TAR and multi-potion TORSTOL rows skipped), `Herblore.RawIngredient` (grinding, lines 212-216; sq'irk/urchin skipped), plus the four tar rows. A row is only live when every item id is SHA-256 pinned in `resources/native950/production-assets-950.properties` (`Native950Production.verified`, `itemPinned` -> `pin("item",id,19,8)`; the properties file holds 456 `item.` pins). The live probe shows **143 Herblore rows, all 143 verified**: 23 cleaning, 96 mixes, 18 grinds, 4 tars (complete list in section 1.1).

Formula/mechanic summary: no success/fail roll (Herblore has none in retail either); XP = enum value passed unchanged to `Skills.addXp`; Make-all bound = `maximumByMaterials`; quantity bounded 1..10000; cancellation on movement/combat/controller via `Recipe.ready` + `ActionManager`. No portable well, botanist outfit, scroll of cleansing, juju/perfect juju XP bonuses on the native path (these live only in the 910 `Herblore` action, which the native client never reaches).

910 classes present but **not reachable from the native router**: `Herblore` (Action, overload/torstol path, portable/cleansing bonuses), `HerbloreRs3Dialogue` (910 Make-X dialogue over enum maps 6838/6839/6841..6847/9470), `HerbloreD`, `AutoUnfPotion(D)`, `CombinePotions`/`CrystalFlask.CrystalPot` (27 combination rows whose XP values differ from the wiki - see 4.4), `PotionDecanting`/`FlaskDecanting` (dose logic over `Pots.Pot`), `Herbicide`. `Native950Interactions` has no `Drink`, `Empty`, decant, vial-filling or water-source branch; `itemOnObjectMode` (line 1399) returns 0 for a vial on a fountain/sink.

Dev commands: no `;;nxt herblore` teleport exists (`Native950DevelopmentCommands` offers banker/cook/combat/skilling/agility/barbarian/wilderness/slayer/effects/clear/bar/force/status). Acceptance coverage: `Native950ProductionAcceptance` lines 78-86 (guam clean at level 3, guam unf, attack potion, chocolate grind asserting **zero Herblore XP** with pestle retained), `Native950ProductionThirdPassAcceptance` (tar rows; line 32 asserts `Native950Production.recipes().size()==276` and line 54 iterates rows 243..). Unit tests: `Native950ProductionTest`, `Native950ProductionFeedbackTest`, `Native950ProductionAlternativesTest` (no Herblore-specific assertions).

### 1.1 Live rows today (from `HerbloreLiveRecipesProbe`)

Cleaning (level/XP as served): guam 1/2.5, **marrentill 5/3.8**, **tarromin 11/5.0**, harralander 20/6.3, ranarr 25/7.5, toadflax 30/8, spirit weed 35/7.8, irit 40/8.8, wergali 41/9.5, avantoe 48/10, kwuarm 54/11.3, snapdragon 59/11.8, cadantine 65/12.5, lantadyme 67/13.1, dwarf weed 70/13.8, torstol 75/15, fellstalk 91/16.8, erzille 54/10, argway 56/11.6, ugune 55/11.5, shengo 57/11.7, samaden 58/11.7, bloodweed 57/11.5.

Unfinished (all **level 1, 0 XP**): guam 91, marrentill 93, tarromin 95, harralander 97, ranarr 99, fellstalk 21628, toadflax 3002, spirit weed 12181, wergali 14856, irit 101, avantoe 103, kwuarm 105, snapdragon 3004, cadantine 107, lantadyme 2483, dwarf weed 109, torstol 111, bloodweed 37973; coconut-milk unfinished 5942/5951/5936/5939 also level 1 / 0 XP.

Standard mixes (product: level/XP): Attack 121 1/25; **Super ranging 169 from redberries+guam unf 3/30**; Magic 27514 5/35 (4 beads); **Antipoison 175 5/37.5**; **Strength 115 12/50**; Defence 133 9/45 (bear fur) **and 30/75 (ranarr unf + white berries)**; Guthix rest 4419 18/59.5; Restore 127 22/62.5; Blamish oil 1582 25/80; Energy 3010 26/67.5; Agility 3034 34/80; Combat 9741 36/84; Prayer 139 38/87.5; Summoning 12142 40/92 (cockatrice egg only); **Crafting 14840 from Frogspawn gumbo 10961 40/92** and from Frog spawn 5004 42/95; Super attack 145 45/100; Super antipoison 181 48/106.3; Fishing 151 50/112.5; Super energy 3018 52/117.5; Hunter 10000 53/120; Super strength 157 55/125; Luck 37963 57/123.5; Fletching 14848 58/132; **Weapon poison 187 (legacy id) 60/137.5**; Super restore 3026 63/142.5; Super defence 163 66/150; **Antipoison+ 5945 (3-dose id) 68/155, also directly from toadflax unf**; Antifire 2454 69/157.5; Super ranging 169 72/162.5; **Weapon poison+ 5937 (legacy id) 73/165**; Super magic 3042 76/172.5; Zamorak brew 189 78/175; **Antipoison++ 5954 (3-dose id) 79/177.5, also directly from irit unf**; Saradomin brew 6687 81/180; **Weapon poison++ 5940 (legacy id) 82/190**; Aggression 37969 82/185; Adrenaline 15301 84/200; **Super antifire 15304..15307 from antifire (4)/(3)/(2)/(1) 85/210**; **Extreme attack 15308..15311 (4/3/2/1) 88/220**, **Extreme strength 15312..15315 89/230**, **Extreme defence 15316..15319 90/240**, **Extreme magic 15320..15323 91/250**, **Extreme ranging 15324..15327 92/260 (5 grenwall spikes)**; Super Saradomin brew 28193 93/180; Super Zamorak brew 28201 93/180; Super Guthix rest 28209 93/59.5; Prayer renewal 21632 94/190; **Super prayer 15328..15331 from prayer potion (4/3/2/1) + wyvern bonemeal 94/270**.

Grinding (all level 1, **0 XP**, pestle 233 retained): unicorn horn->235, chocolate bar->1975, kebbit teeth->10111, gorak claws->9018, bird's nest (empty) 5075->6693, desert goat horn->9736, blue dragon scale->241, charcoal->704, rune shards->6467, ashes->8865, poison karambwan->3152, suqah tooth->9082, fishing bait->12129, diamond root->14704, black mushroom->4622, mud rune->9594, shards of Armadyl 21776->21774 (x1), **wyvern bones 6812->6810 wyvern bonemeal**.

Tars: guam 19/30, marrentill 31/42.5, tarromin 39/55, harralander 44/72.5; 15 swamp tar + 1 herb -> 15 tar, 3 ticks.

## 2. Retail content (wiki) and current-cache evidence

Wiki pages consulted (all cached under `temp/skills4/wiki/herblore/`): Herblore; Herblore/Level up table; Herblore training; Calculator:Herblore; Calculator:Herblore/Production costs; Module:Skill calc/Herblore; **Module:Skill calc/Herblore/data** (the complete table: production ticks, every clean/unfinished/standard/combination/bomb/powerburst/primal/adrenaline/tar/grinding/barbarian/juju/burner row with level, XP, materials); Potion; Potions; Unfinished potion; Unfinished potions; Herb; Herbs; Grimy herb; Cleaning herbs; Grinding; Secondary ingredient; Combination potion; Combination potions; Potion flask; Crystal flask; Flask; Decanting; Overload; Extreme potion; Super potion; Aggression potion; Prayer renewal; Adrenaline renewal potion; Elder overload potion; Supreme overload potion; Primal extract; Primal fruit pulp; Pestle and mortar; Vial of water; Water source; Coconut milk; Silver dust; Poison bomb; Sticky bomb; Powerburst of feats; Template:Poison bomb/creation; Template:Sticky bomb/creation; Template:Vulnerability bomb/creation; Template:Powerburst of feats/creation; Template:Powerburst of vitality/creation; Template:Adrenaline renewal potion/creation; Template:Primal extract/creation; Guthix balance; Deployable herb burner; Powder of burials; Anchovy paste; Softened fungal shafts; Duckspeak potion; Neem oil; Super fishing explosive; Vial of stench; Herblore Experience table.

Retail timing (`Module:Skill calc/Herblore/data` `production_ticks`): herb cleaning 1 tick; unfinished, standard, combination, primal, primal_pulp, adrenaline 2 ticks; tar, bomb, powerburst 3 ticks; grinding 1 tick (Anchovy paste / Powder pages: 1 tick); vial filling 1 tick (Vial of water page). The item creation templates refine the bomb/powerburst family: base recipe **3 ticks**, first improved recipe (+2 levels, identical inputs) **2 ticks**, second improved recipe (+4 levels, reduced inputs) **2 ticks** (Poison bomb line 27: "At level 101 Herblore the recipe is improved, which reduces the time taken to make the bomb. At level 103 it is further improved, reducing the number of poison slime required from 2 to 1 and the dosage of the required potion from 4 to 3"; Sticky bomb 103/105; Powerburst of feats 116/118; Adrenaline renewal 117/119). The Adrenaline renewal creation template lists 3 ticks for the base recipe while the module's `adrenaline` category says 2 - record both, use the item template (3/2/2). Retail has no success/failure roll.

Training-guide bands (Herblore training, "Fastest methods"): 1-19 quests; 9-12 attack potions; 12-26 strength; 26-38 energy; 38-55 prayer; 55-63 super strength; 63-72 super restore; 72-81 super ranging; 81-88 saradomin brew; 88-96 extreme attack/strength/defence/magic/ranging and extreme necromancy (super necromancy (3) + ground miasma rune); 96-99 overload; 99-101 poison bombs; 101-107 sticky bombs; 107-118 vulnerability bombs; 118-120 powerburst of feats. Other methods: harralander tar (19+, Lunar Diplomacy), primal extracts, combination potions.

Cache decoding facts (probe): every Herblore product carries `2640=9`, `2645` level, `2697` base XP x10 (on the output), `2653` output count when >1, `2655..2664`/`2665..2674` inputs, `2675..2684` alternative structs (`2655+n` inside), `2650` tool; `2989` names the real output for "improved recipe"/"batch"/"alternate recipe" records. Struct contents (`herblore-struct-probe-950.txt`): **25676 = {227 Vial of water, 30363 Magic vial of water}** on every water-vial unfinished potion; 19271 = 4 beads (Magic potion); 18798 = 7 cockatrice-family eggs (Summoning); 41120 = 4 wools (Runecrafting); 36663 = {6810 Wyvern bonemeal, 49123 Ground wyvern bones} (Super prayer); 44638 = 7 sediments x5 (Archaeology potion); 14977 = {roe, caviar} (barbarian mixes); **36711 = the 8 primal fruits {48578 Avocado, 48586 Carambola, 48584 Ciku, 48771 Dragonfruit, 48773 Golden dragonfruit, 48588 Guarana, 48582 Lychee, 48580 Mango} x1**. Secondary requirement params: `2641` < 29 is a skill id with `2646` its level (48966 Primal fruit pulp: `2641=9 2646=90`; 48680 Blessed flask: `2641=11 2646=96`), `2641=62` + `2646=<index>` is a quest/unlock index (existing readers reject `2641!=0`; `Native950SmithingAssets` accepts exactly `62/187`), `2641=64` marks the bank-side "ingredient set" records, `2641=61 2646=132` sits on the Crafting flask records (23191/32843). `2698/2699` are a secondary XP skill and its XP x10 (48966: `2698=9 2699=100` = 10 Herblore XP beside `2697=250` = 25 Cooking XP). Unlock indices seen: 5 Daemonheim, 22/23 ingredient sets, 25..29 Jungle Potion herbs, 30 Barbarian Training mixes, 42 Zogre Flesh Eaters, 73 Land of the Goblins, 75 Shades of Mort'ton, 91 Legends' Quest, 96 Blessed flask, 99..124 and 207..211 Meilyr combination recipes, 134 One Small Favour (Guthix rest / Super Guthix rest), 143/144 Ivandis serums, 227..231 newer unlocks (holy aggroverload, summoning renewal, archaeology potion, spirit attraction, powerburst of opportunity). Cleaning records live on the clean herb (`2655` = grimy id); grimy herbs carry the `Clean` option (index 0) and no params; the primal fruits carry a `Crush` option (index 0); Vial 229 has no backpack option (filling must be item-on-object); potions carry `Drink`/`Empty` (weapon poisons `Apply`/`Empty`).

**Primal fruit pulp resolved** (draft question): 48966 is a *Cooking*-category record (`2640=16 2645=90 2675=36711 2696=16 2697=250`) with the Herblore secondary requirement/XP above; no `2653`, so the per-fruit yield comes from the wiki (Primal fruit pulp creation infoboxes, 2 ticks, 90 Cooking + 90 Herblore, 25 Cooking XP + 10 Herblore XP per fruit): Ciku 4, Avocado 5, Guarana 5, Carambola 6, Mango 6, Dragonfruit 7, Lychee 7, Golden dragonfruit 8. Records 48897..48904 (`2640=21`, level 17, struct 3692x = fruit + noted fruit) are the Farming harvest records, not production.

Wiki vs cache disagreements found (cache value is retail for this revision; both recorded): Harralander potion (unfinished) level **wiki 20 / cache 18** (`97: 2645=18`); Extreme sharpshooter's potion **wiki 91 / cache 92** (`33090: 2645=92`); Primal extract improved yields (wiki: 2 and 3 extracts at 102/112; cache rows 48964/48965 consume 2/3 vials, `2653` absent -> treat as the wiki multiplier and say so); Guthix balance (wiki: after starting In Aid of the Myreque, 50 XP in one 2-tick step; cache: two unflagged records 7652 unf 22/25 XP + 7660 (4) 22/25 XP); Adrenaline renewal base ticks (template 3 / module 2).

## 3. (A) Inaccuracies

Severity: S = severe (wrong product or level gate that breaks progression), H = high, M = medium, L = low. 910 source lines: `content/com/rs/game/player/actions/herblore/HerbCleaning.java` 61/63, `Herblore.java` 567 (REDBERRIES), 590, 592, 600, 615, 629, 631, 641, 649, 657.

| # | Item / method | Current value | Wiki value | Cache value (950) | Wiki page | Sev |
| --- | --- | --- | --- | --- | --- | --- |
| A1 | Clean marrentill 201->251 | level 5, 3.8 XP | level 9, 5 XP | 251: 2645=9, 2697=50 | Herbs; Module:Skill calc/Herblore/data | H |
| A2 | Clean tarromin 203->253 | level 11, 5 XP | level 5, 3.8 XP | 253: 2645=5, 2697=38 | Herbs; data module | H |
| A3 | All 18 water unfinished potions (91,93,95,97,99,101,103,105,107,109,111,2483,3002,3004,12181,14856,21628,37973) | level 1, 0 XP | herb level (1,9,5,20,25,40,48,54,65,70,75,67,30,59,35,41,91,57), 1 XP | 2645 = herb level (harralander 18), 2697=10 | Unfinished potions; data module | H |
| A4 | Antipoison+ (unf) 5942 / Weapon poison+ (unf) 5936 / Antipoison++ (unf) 5951 / Weapon poison++ (unf) 5939 | level 1, 0 XP | 68/73/79/82, 1 XP | 2645=68/73/79/82, 2697=10 | Unfinished potions | M |
| A5 | Redberries 1951 + Guam potion (unf) 91 | -> **Super ranging potion (3) 169**, level 3, 30 XP | Ranging potion (3), level 3, 30 XP | 27506 Ranging potion (3): 2655=91 2656=1951 2645=3 2697=300 | Potions; data module | S |
| A6 | Unicorn horn dust 235 + Marrentill (unf) 93 -> Antipoison (3) 175 | level 5, 37.5 XP | level 13, 50 XP | 175: 2645=13 2697=500 | Potions | H |
| A7 | Limpwurt root 225 + Tarromin (unf) 95 -> Strength potion (3) 115 | level 12, 50 XP | level 7, 40 XP | 115: 2645=7 2697=400 | Potions | H |
| A8 | White berries 239 + Ranarr (unf) 99 -> Defence potion (3) 133 | level 30, 75 XP row exists | no such recipe (Defence potion = Marrentill unf + Bear fur, 9, 45) | 133: 2655=93 2656=948 only | Potions | H |
| A9 | Yew roots 6049 + Toadflax (unf) 3002 -> Antipoison+ | direct shortcut row, level 68 | no such recipe (needs Antipoison+ (unf) from coconut milk) | none | Potions | M |
| A10 | Antipoison+ (unf) 5942 + Yew roots -> output | 5945 Antipoison+ (3) | Antipoison+ (4) | 5943: 2655=5942 2656=6049 2645=68 2697=1550 | Potions | M |
| A11 | Magic roots 6051 + Irit (unf) 101 -> Antipoison++ | direct shortcut row, level 79 | no such recipe | none | Potions | M |
| A12 | Antipoison++ (unf) 5951 + Magic roots -> output | 5954 Antipoison++ (3) | Antipoison++ (4) | 5952: 2645=79 2697=1775 | Potions | M |
| A13 | Frogspawn gumbo 10961 + Wergali (unf) -> Crafting potion | level 40, 92 XP row | no such recipe (Frog spawn 5004, 42, 95 - also present) | 14840: 2656=5004 2645=42 2697=950 | Potions | M |
| A14 | Weapon poison (3) output | 187 (legacy 2003 item, no production record) | Weapon poison (3) current item | 25487: 2655=105 2656=241 2645=60 2697=1375 | Potions | M |
| A15 | Weapon poison+ (3) output | 5937 (legacy) | current item | 25495: 2655=5936 2656=223 2645=73 2697=1650 | Potions | M |
| A16 | Weapon poison++ (3) output | 5940 (legacy) | current item | 25503: 2655=5939 2656=6018 2645=82 2697=1900 | Potions | M |
| A17 | Super antifire from Antifire (4)/(2)/(1) -> 15304/15306/15307 | 3 extra dose rows, 210 XP each | only Antifire (3) + Phoenix feather -> Super antifire (3) | 15305 only (2655=2454 2656=4621) | Potions; Super potion | M |
| A18 | Extreme attack/strength/defence/magic/ranging from super (4)/(2)/(1) | 15 extra dose rows (full XP per row) | only 3-dose super -> 3-dose extreme | 15309/15313/15317/15321/15325 only | Extreme potion; Overload | M |
| A19 | Super prayer from Prayer potion (4)/(2)/(1) -> 15328/15330/15331 | 3 extra dose rows | only Prayer potion (3) + ground wyvern bones/bonemeal -> Super prayer (3) | 15329: 2655=139 + struct 36663 {6810, 49123} | Potions | M |
| A20 | Wyvern bones 6812 grind | -> 6810 Wyvern bonemeal | -> Ground wyvern bones, 1 XP | 49123: 2655=6812 2697=10 (6810 remains an accepted alternative for super prayer) | Potions; data module (grinding) | M |
| A21 | Grinding XP (unicorn horn, kebbit teeth, gorak claws, bird's nest, goat horn, blue dragon scale, ashes, suqah tooth, mud rune) | 0 XP | 1 XP | 235/10111/9018/6693/9736/241/8865/9082/9594: 2697=10 | Pestle and mortar; data module (grinding) | M |
| A22 | Chocolate bar grind | 0 Herblore XP | 1 XP (wiki lists under Herblore grinding) | 1975: **2640=16 (Cooking category)**, 2697=10 -> record; keep 0 Herblore XP unless the implementer chooses Cooking 1 XP (acceptance line 86 asserts Herblore XP unchanged) | data module | L |
| A23 | Grinding cadence | one grind per 2 ticks (`delay=1`) | 1 tick | n/a | data module `production_ticks.grinding=1` | L |
| A24 | Shards of Armadyl 21776 grind | 1 -> 1 Dust of Armadyl | 1 -> 8 | 21774: 2653=8 2697=10 | data module | L |
| A25 | Charcoal->704, Rune shards->6467, Fishing bait->12129, Diamond root->14704 grinds | rows exist, 0 XP | not Herblore grinding rows | no `2640=9` record | data module | L (retain at 0 XP or drop; unverifiable by cache) |
| A26 | Guthix rest 4419 / Super Guthix rest 28209 | unrestricted | One Small Favour required | 2641=62 2646=134 | Herblore/Level up table (18) | L (policy; see C) |
| A27 | Cleaning enum "Clean" via `Native950ProductionAction(recipe,1)` | 1 herb/click, next tick | 1 herb/click, 1 tick | n/a | Herbs; data module | ok (no change) |
| A28 | Tar rows | no quest gate | Lunar Diplomacy required (Herblore training) | no `2641` flag on 10142..10145 | Herblore training (Harralander tar) | L (record only; cache carries no gate) |
| A29 | Harralander (unf) level once A3 is fixed | - | 20 | 18 | Unfinished potions | use 18, note wiki 20 |
| A30 | Standard-potion cadence | `delay=1` = 2 ticks | 2 ticks | n/a | data module | ok (no change) |

Everything else in section 1.1 (attack, magic beads, defence via bear fur, restore, blamish oil, energy, agility, combat, prayer, summoning via cockatrice egg, crafting via frog spawn, super attack/antipoison/energy/strength/restore/defence/ranging/magic, fishing, hunter, luck, fletching, antifire, zamorak/saradomin brews and their super variants, adrenaline, aggression, prayer renewal, extreme 3-dose rows, super antifire 3-dose row, super prayer 3-dose row, tars) matches the wiki and the cache level/XP exactly.

## 4. (B) Missing content

Feasibility: `data` = rows on the existing production path; `code` = moderate new logic on existing surfaces; `system` = unbound UI / instancing / large subsystem. Priority: high = needed for a normal 1-99(120) progression, medium, low. Level/XP are wiki values confirmed by the cache unless noted. Every id below resolves to the named item in `dumps/items.txt` (checked in this stage).

### 4.1 Cleaning and unfinished potions

| What | Ids (950) | Level / XP | Feas. | Pri. | Notes |
| --- | --- | --- | --- | --- | --- |
| Clean arbuck | 48243 -> 48211 | 77 / 13.5 | data | medium | needed by stamina, extended super antifire, harvest, aggroverload, adrenaline renewal; 48243 carries `Clean` |
| Arbuck potion (unf) | 48211 + water -> 48241 | 77 / 1.2 | data | medium | struct 25676 |
| Coconut milk | Vial 229 + Coconut 5976 -> 5935 | 1 / 1 | data | medium | item-on-item; feeds the +/++ poison and antipoison chains (wiki "Coconut milk": half coconut; cache uses 5976) |
| Magic essence (unf) | Star flower 9017 + water -> 9019 | 57 / 1 | data | low | wiki: after A Fairy Tale II; cache carries no flag |
| Magic vial of water alternative | 30363 as alternative to 227 in every unfinished potion | - | data | low | `Recipe.withAlternatives(227,30363)`; 30363 is stackable |

### 4.2 Standard potions (all `data`: two-item rows, item-on-item, 2 ticks)

| Product | Inputs | Level / XP | Pri. |
| --- | --- | --- | --- |
| Necromancy potion (3) 55310 | Marrentill (unf) 93 + Cadava berries 753 | 11 / 50 | high |
| Divination potion (3) 44047 | Spirit weed (unf) 12181 + Rabbit foot 10134 | 43 / 97.5 | medium |
| Woodcutting potion (3) 52428 | Avantoe (unf) 103 + Timber fungus 52313 | 49 / 107.5 | medium |
| Mining potion (3) 52436 | Avantoe (unf) 103 + Calcified fungus 52317 | 51 / 115 | medium |
| Runecrafting potion (3) 44055 | Wergali (unf) 14856 + struct 41120 wool {43975, 43977, 43979, 43981} | 54 / 122.5 | medium (needs alternative family, see plan) |
| Cooking potion (3) 48994 | Harralander (unf) 97 + Swordfish 373 | 55 / 125 | medium |
| Magic essence (3) 9022 | 9019 + Gorak claw powder 9018 | 57 / 130 | low |
| Super hunter (3) 44095 | Hunter potion (3) 10000 + Rabbit teeth 43985 | 64 / 145 | medium |
| Camouflage potion (3) 37957 | Bloodweed (unf) 37973 + Black salamander 10148 | 65 / 150 | low |
| Super divination (3) 44071 | 44047 + Zygomite fruit 43983 | 70 / 160 | medium |
| Super woodcutting (3) 52444 | 52428 + Enriched timber fungus 52315 | 71 / 161 | medium |
| Super mining (3) 52452 | 52436 + Enriched calcified fungus 52319 | 74 / 167.5 | medium |
| Super fishing (3) 52420 | Fishing potion (3) 151 + Enriched fungal algae 52323 | 75 / 170 | medium |
| Super runecrafting (3) 44079 | 44055 + Yak milk 43989 | 75 / 170 | medium |
| Invention potion (3) 44063 | Snapdragon (unf) 3004 + Chinchompa residue 43973 | 77 / 175 | medium |
| Stamina potion (3) 48223 | Super energy (3) 3018 + Arbuck (unf) 48241 | 77 / 175 | medium |
| Enhanced luck potion 39820 | Luck potion 37963 + 6x Onyx bolt tips 9194 | 77 / 178 | low |
| Archaeology potion (3) 50853 | Avantoe (unf) + 5x struct 44638 {49517,49519,49521,49523,49525,50696,61709} | 78 / 175 | low (`code`: cache flag 2641=62/2646=229) |
| Super cooking (3) 49002 | 48994 + Zygomite fruit 43983 | 79 / 177.5 | medium |
| Super necromancy (3) 55318 | Spirit weed (unf) 12181 + 5x Congealed blood 37227 | 79 / 177.5 | high (overload chain) |
| Extreme hunter (3) 44127 | 44095 + Bull horns 43993 | 80 / 180 | low |
| Super adrenaline (3) 39214 | Adrenaline (3) 15301 + Adrenaline crystal 39067 | 87 / 200 | low |
| Super invention (3) 44087 | 44063 + Spider fangs 43987 | 87 / 220 | medium |
| Summoning renewal (3) 50845 | Spirit weed (unf) + Tombshroom 48711 | 88 / 220 | low (`code`: flag 2646=228) |
| Extreme divination (3) 44103 | 44071 + Yak tuft 43991 | 89 / 230 | low |
| Extended super antifire (3) 48215 | Super antifire (3) 15305 + Clean arbuck 48211 | 90 / 210 | medium |
| Extreme runecrafting (3) 44111 | 44079 + Spider venom 43997 | 91 / 250 | low |
| Ground miasma rune 55697 | Miasma rune 55340 (stackable, `Grind` option), pestle | 1 / 1 | high (extreme necromancy) |
| Extreme necromancy (3) 55326 | 55318 + Ground miasma rune 55697 | 93 / 265 | high |
| Extreme invention (3) 44119 | 44087 + Mycelial webbing 43995 | 95 / 300 | low |
| Harvest potion (3) 48970 | Primal extract 48962 + Clean arbuck + Watermelon 5982 | 95 / 300 | low |
| **Overload (3) 15333** | Extreme attack (3) 15309 + strength 15313 + defence 15317 + magic 15321 + ranging 15325 + necromancy 55326 + Clean torstol 269 | 96 / 1000 | high (96-99 method) |
| Summoning potion egg alternatives | struct 18798 {12111,12113,12115,12117,12119,12121} beside 12109 | 40 / 92 | low |
| Super prayer via Ground wyvern bones 49123 | struct 36663 | 94 / 270 | medium |
| Crushed dragonstone 37914 grind | Dragonstone 1615 (`Grind` option), pestle | 1 / 1 | low (luck potion input) |
| Guthix balance (unf) 7652 / Guthix balance (4) 7660 | Restore potion (4) 2430 + Garlic 1550; then 7652 + Silver dust 7650 | 22 / 25 + 25 (wiki 50 total) | low: cache rows carry no flag; wiki requires starting In Aid of the Myreque; Silver dust needs the Ectofuntus grinder (see C) |
| Ground ashes 8865 XP / Ground tooth 9082 XP | existing grinds | 1 / 1 | (covered by A21) |

### 4.3 Level 90-120 content

| Product | Inputs | Level / XP / ticks | Feas. | Pri. |
| --- | --- | --- | --- | --- |
| Primal fruit pulp 48966 (`Crush` option on the fruit) | one fruit of struct 36711 -> Ciku 4, Avocado 5, Guarana 5, Carambola 6, Mango 6, Dragonfruit 7, Lychee 7, Golden dragonfruit 8 pulp | 90 Cooking + 90 Herblore / 25 Cooking XP + 10 Herblore XP / 2 | code (Cooking-category record `2640=16` with Herblore secondary `2641=9 2646=90 2698=9 2699=100`; per-fruit yield from the wiki because `2653` is absent; two `addXp` calls) | medium (input to every 99+ recipe) |
| Primal extract 48962 | Vial 229 + Primal fruit pulp 48966 | 90 / 145 / 2 | data | medium |
| Primal extract improved yield 48964 / 48965 (`2989`=48962) | 2 / 3 vials + 1 pulp -> 2 / 3 extracts (wiki `output1qty`; cache `2653` absent) | 102 / 145, 112 / 145 | data | low |
| Adrenaline crystal 39067 | Inert adrenaline crystal 48575 + Spark chitin 48923 + Primal extract | 93 / 10 | data | low |
| Weapon poison+++ (3) 49117 | Weapon poison++ (3) 25503 + Poison slime 48921 + Primal extract | 100 / 700 | data | low |
| Charming potion (3) 48986 | Primal extract + 4x gold 12158 / green 12159 / crimson 12160 / blue 12163 charm + Spark chitin | 102 / 1000 | data | low |
| Extreme cooking (3) 49010 | Super cooking (3) 49002 + Primal extract + Beak snot 48925 | 104 / 800 | data | low |
| Extreme prayer (3) 48978 | Primal extract + Super prayer (3) 15329 + Spark chitin | 117 / 1200 | data | low |
| Adrenaline renewal (4) 49079 | Primal extract + Super adrenaline (4) 39212 + 2x Bottled dinosaur roar 48926 + Clean arbuck; improved 49109 at 117 (same inputs, 2 ticks); 49110 at 119 (1 roar, Super adrenaline (3) 39214, 2 ticks); via Enhanced replenishment (6) 39230: 51048/51049/51050, 1243.7 XP | 115 / 1700 / 3 (template; module says 2) | data | low |
| Spirit attraction (3) 50861 | Primal extract + Enhanced luck 39820 + Timeworn tincture 50803 | 116 / 1100 | code (flag 230) | low |
| Poison bomb 48954 | Bomb vial 48961 + Primal extract + Clean irit 259 + 2x Poison slime 48921 + Weapon poison++ (4) 25501 | 99 / 950 / 3 | data | medium (99-101 guide method) |
| Poison bomb improved 48955 (`2989`=48954) | same inputs | 101 / 950 / **2** | data | medium |
| Poison bomb second improvement 48956 | 1 slime + Weapon poison++ (3) 25503 | 103 / 950 / 2 | data | medium |
| Sticky bomb 48957 / 48958 / 48959 | Bomb vial + Primal extract + 2x Beak snot 48925 + 2x Dinosaur claws 48922 + Clean cadantine 265; 48958 same inputs; 48959: 1 snot + 1 claws | 101 / 1000 / 3; 103 / 2; 105 / 2 | data | medium (101-107) |
| Vulnerability bomb 48951 / 48952 / 48953 | Bomb vial + Primal extract + 5x Soul rune 566 + 5x Chaos rune 562 + 2x Bottled dinosaur roar + Clean dwarf weed 267; 48952 same; 48953: 3+3+1 | 103 / 1100 / 3; 105 / 2; 107 / 2 | data | medium (107-118) |
| Powerburst of vitality (4) 49095 / 49113 / 49114 | Powerburst vial 48960 + Primal extract + 2x Poison slime + Saradomin brew (4) 6685 + Rocktail 15272; 49113 same; 49114: 1 slime, brew (3) 6687 | 105 / 1150 / 3; 107 / 2; 109 / 2 | data | low |
| Powerburst of masterstroke (4) 49087 / 49111 / 49112 | vial + extract + 3x Runite stone spirit 44808 + 3x Necrite stone spirit 44811 + 2x roar; 49111 same; 49112: 2+2+1 | 108 / 1350 / 3; 110 / 2; 112 / 2 | data | low |
| Powerburst of sorcery (4) 49063 / 49105 / 49106 | vial + extract + Super runecrafting (4) 44077 + 5x Blood rune 565 + 2x Beak snot; 49105 same; 49106: (3) 44079, 3 runes, 1 snot | 109 / 1400 / 3; 111 / 2; 113 / 2 | data | low |
| Powerburst of acceleration (4) 49055 / 49103 / 49104 | vial + extract + Stamina (4) 48221 + Energy (4) 3008 + 2x Spark chitin; 49103 same; 49104: (3) 48223, (3) 3010, 1 chitin | 111 / 1500 / 3; 113 / 2; 115 / 2 | data | low |
| Powerburst of feats (4) 49071 / 49107 / 49108 | vial + extract + Clean snapdragon 3000 + Summoning potion (4) 12140 + 2x roar; 49107 same; 49108: (3) 12142, 1 roar | 114 / 1600 / 3; 116 / 2; 118 / 2 | data | medium (118-120 guide method) |
| Powerburst of opportunity (4) 50880 / 50888 / 50889 | vial + extract + 2x Dinosaur claws + Phasmatite 44828 + Third Age iron 49460; 50888 same; 50889: 1 claws | 103 / 1050 / 3; 105 / 2; 107 / 2 | code (flag 231) | low |
| Batch of overload 48967 / supreme 49016 / elder 49041 (4x/3x/4x inputs, 4000/1800/3400 XP, 8 ticks) | wiki `cape120_required`; cache flag 2646=210 | 96 / 98 / 106 | system | low (see C) |

Improved-recipe rule (wiki Level up table lines 101-119 "Unlock improved recipe ..." and the item pages): the three records of a bomb/powerburst/adrenaline renewal family share one product (`2989` names it); the server must admit the highest-level variant the player qualifies for so that the cadence drops from 3 to 2 ticks at +2 levels and the inputs shrink at +4 levels. They are not optional extras - a 103+ player making poison bombs in retail always uses the reduced recipe.

### 4.4 Combination potions (crystal flask 32843; product is a 6-dose flask; 2 ticks; feasibility `code`, priority medium for the grand/supreme/elder family)

All carry cache flag `2641=62` with a per-recipe unlock index (Meilyr recipe shop). Retail requires buying the recipe; this server has no recipe shop on the native path, so the reader must accept these flags under an explicit local policy (see plan D4). Empty vials are returned for every consumed 4-dose vial (wiki `remaining_vial`), so outputs = flask + N x Vial 229 and space must be checked for both.

| Product (6) | Inputs (all 4-dose vials unless stated) | Level / XP (wiki; cache agrees unless noted) | Flag |
| --- | --- | --- | --- |
| Grand strength 32958 | Super strength 2440 + Strength 113 | 75 / 123.8 | 99 |
| Grand ranging 32970 | Super ranging 2444 + Ranging 27504 | 76 / 144.4 | 100 |
| Grand magic 32982 | Super magic 3040 + Magic 27512 | 77 / 155.7 | 101 |
| Grand attack 32994 | Super attack 2436 + Attack 2428 | 78 / 93.8 | 102 |
| Grand defence 33006 | Super defence 2442 + Defence 2432 | 79 / 146.3 | 103 |
| Super melee 33018 | Super attack + strength + defence | 81 / 281.3 | 104 |
| Super warmaster's 33030 | Super attack + strength + defence + ranging 2444 + magic 3040 | 85 / 500 | 105 |
| Replenishment 33042 | Adrenaline 15300 + Super restore 3024 | 87 / 256.9 | 106 |
| Wyrmfire 33054 | Super antifire 15304 + Antifire 2452 | 89 / 275.7 | 107 |
| Enhanced replenishment 39230 | Replenishment (6) 33042 + Adrenaline crystal 39067 (no flask) | 90 / 256.9 | none |
| Extreme brawler's 33066 | Extreme attack 15308 + strength 15312 + defence 15316 | 91 / 367.5 | 108 |
| Extreme battlemage's 33078 | Extreme magic 15320 + defence 15316 | 91 / 367.5 | 109 |
| Extreme sharpshooter's 33090 | Extreme ranging 15324 + defence 15316 | wiki 91, **cache 92** / 367.5 | 110 |
| Extreme warmaster's 33102 | Extreme attack + strength + defence + ranging + magic | 93 / 500 | 111 |
| Supreme strength 33114 / attack 33126 / defence 33138 / magic 33150 / ranging 33162 | Extreme X + Super X | 93 / 266.3, 240, 292.5, 316.9, 217.5 | 112..116 |
| Brightfire 33174 | Prayer renewal 21630 + Super antifire 15304 | 94 / 300 | 117 |
| Super prayer renewal 33186 | Prayer renewal 21630 + Prayer potion 2434 | 96 / 208.2 | 118 |
| Aggroverload 48239 | Overload 15332 + Clean arbuck 48211 + Aggression 37971 | 96 / 325 | 207 |
| Overload salve 33198 | Overload + Super antifire + Antifire + Prayer renewal + Prayer potion + Super antipoison 2448 | 97 / 500 | 119 |
| Holy overload 33246 | Overload + Prayer renewal | 97 / 350 | 123 |
| Searing overload 33258 | Overload + Super antifire | 97 / 350 | 124 |
| Supreme overload 33210 | Overload + Super attack + strength + defence + ranging + magic + Super necromancy (4) 55316 | 98 / 600 | 120 |
| Holy aggroverload 50877 | (a) flask + Overload + Aggression + Prayer renewal + Spider venom 43997, 600 XP (50879, `2989`); (b) Aggroverload (6) + Prayer renewal + venom, 275; (c) Holy overload (6) + Aggression + venom, 250 (50909) | 98 | 227 |
| Supreme overload salve 33222 | Supreme overload (6) + Super antifire + Antifire + Prayer renewal + Prayer potion + Super antipoison | 99 / 700 | 121 |
| Perfect plus 33234 | Overload + Harmony moss 32947 + Crystal tree blossom 32270 | 99 / 1000 | 122 |
| Elder overload 49039 | Supreme overload (6) + Primal extract + Clean fellstalk 21624 (no flask) | 106 / 850 | 209 |
| Elder overload salve 49052 | Supreme overload salve (6) + Primal extract + Clean fellstalk, 900 XP; or Elder overload (6) + the five potions, 750 XP (49054, `2989`) | 107 | 211 |
| Spiritual prayer 49027 | flask + Primal extract + Prayer potion 2434 + Summoning potion 12140 | 110 / 850 | 208 |

The 910 `CrystalFlask.CrystalPot` table (`content/.../herblore/CrystalFlask.java` lines 9-61) must not be reused: 14 of its rows disagree with the wiki/cache - super melee 200 (281.3), super warmaster's 250 (500), replenishment 250 (256.9), enhanced replenishment 280 (256.9), wyrmfire 260 (275.7), extreme brawler's 290 (367.5), extreme warmaster's 300 (500), extreme sharpshooter's/battlemage's level 93 / 300 XP (92-91 / 367.5), supreme attack/defence/magic/ranging 267 (240/292.5/316.9/217.5), overload salve 400 (500), supreme overload 450 (600, and it omits Super necromancy (4) 55316), supreme overload salve 600 (700), perfect plus 600 (1000).

### 4.5 Dose semantics, decanting, containers (feasibility `code`)

| What | Retail rule (Decanting; Potion flask; Combination potions) | Pri. |
| --- | --- | --- |
| Manual combining | Using a partly used potion on another of the same kind moves doses into the target up to 4 (vial), 6 (flask); an emptied vial becomes Vial 229, an emptied flask/crystal flask shatters. Combination potions combine the same way (one crystal flask breaks). | medium |
| Splitting | A 4-dose potion used on an empty Vial 229 becomes two 2-dose potions; the reverse (vial on potion) is refused ("You can not combine those two items") (Decanting, line 220). | low |
| Filling potion flasks | Potion flask 23191 used on vials of the same potion takes doses until it holds 6 (needs two vials for 4+2); vials cannot be decanted into a partly filled flask; flasks with <=4 doses can be decanted back to vials by NPCs only. | medium |
| Empty option | `Empty` on a potion returns Vial 229 (flasks: destroyed). | low |
| NPC decanting | Bob Barter (herbs) 6524, Zahur 3037, Teplin Macagan 3404, Rhodri Dail 21506 decant whole backpacks to 1/2/3/4 doses (flasks after As a First Resort; Zahur only 1-3 doses). | low |
| Dose chains | `reports/herblore-dose-chains-950.tsv` lists 224 chains (vial (1)..(4), flask (1)..(6), crystal (1)..(6)) derived by exact name. 24 families carry a second id with the same name; the probe (`herblore-doseid-probe-950.txt`) classifies them: 14209..14285 copies have `Drink` but no `Empty` and no production record (minigame/Daemonheim copies - drop); 34397..34403 `Strength potion` carry `Destroy` (drop); 25569 `Strength potion (4)` is a shop/reward record (`2989=113`, drop); 55959..55967 are the ingredient-set records (`2641=64`, drop); 50879/50909, 49054, 51048..51050 are alternate-recipe records whose `2989` names the real item. Rule: keep the id that a Herblore production record produces or consumes (starred in the TSV), otherwise the lowest id whose options are `Drink`/`Empty` (or `Apply`/`Empty` for weapon poison); the 910 `Pots.Pot` table must not be reused (stale weapon poison / ranging ids). Every id used must be pinned. | medium |

### 4.6 Vial of water

`Vial` 229 used on a water source (sinks, fountains, water pumps, water barrels, wells, geysers, the Ardougne tap; wiki "Water source") fills `Vial of water` 227, 1 tick each, 0 XP (Vial of water creation infobox: facility "Water source", Cooking 1, 0 XP; the cache marks 227 as a Cooking-category production from 229: `2640=16 2645=1 2655=229`). Vial 229 has no backpack option, so the only surface is item-on-object. Feasibility `code`: new `itemOnObjectMode` branch + a pinned water-source object list read from the paired scene. Candidate names in `dumps/objects.txt`: Fountain 80 ids (e.g. 153, 879, 880), Sink 68 ids (873, 874, 4063 ...), Water pump 11661/61331/124871..124873, Pump 9090/100657, Waterpump 3460/6827/34577, Well 65 ids (878, 884 ...), Geyser 8 ids, Water pool 6 ids, Water barrel 22 ids, Tap 4176/4482/83752 - the implementer must confirm by scene probe which of these stand at the Grand Exchange fountain, Lumbridge sink, Falador pump and Taverley, and pin only those. Priority medium (players otherwise depend on `;;item 227`).

### 4.7 Juju potions (Herblore Habitat) - feasibility `data`, priority low

Cache rows exist without flags: juju unfinished (Juju vial of water 19994 + clean erzille/ugune/argway/shengo/samaden -> 19998/19999/20000/20001/20002, 54-58, 1 XP); Juju hunter 20024 (54/123), Scentless 20028 (59/135), Juju farming 20012 (64/146), Juju cooking 20008 (67/152), Juju fishing 20020 (70/158), Juju woodcutting 20016 (71/160), Juju mining 20004 (74/168), Saradomin's blessing 20032 / Guthix's gift 20036 / Zamorak's favour 20040 (75/179); Perfect juju woodcutting 32757 (75/120), farming 32765 (77/109.5), mining 32773 (80/126), smithing 32781 (82/92.3), agility 32789 (85/101.3), prayer 32797 (87/127.5), herblore 32805 (90/127.5), dungeoneering 32813 (91/127.5), fishing 35739 (92/127.5, 10x Harmony dust 35727); Harmony dust from crystal urchins 35721/35722/35723 (10/7/5 per dust, 59/1). Vines, juju vials and urchins come from the unported Herblore Habitat, so these are low priority but purely data rows.

### 4.8 Other unflagged Herblore records on the wiki (feasibility `data`, priority low)

| Product | Inputs | Level / XP / ticks | Wiki page |
| --- | --- | --- | --- |
| Powder of defence 52801 / protection 52802 / item protection 52803 / pulverising 52804 / burials 52805 | 15x whirligig shell 52795 / 52796 / 52797 / 52798 / 52799 | 1 / 10 / 1 (no tool in the cache record) | Powder of burials |
| Powder of penance 52806 | 1x Dazzling whirligig shell 52800 | 1 / 50 / 1 | Powder of burials |
| Anchovy paste 11266 | Anchovies 319, pestle and mortar (wiki; cache record has no `2650`) | 1 / 1 / 1 | Anchovy paste |
| Softened fungal shafts 57021 (x20) | 200x Tempered fungal shaft 53083 + 20x Onyx dust 42954 | 1 / 1 / 1 | Softened fungal shafts |

## 5. (C) Out of reach (flagged, not to be built)

| Item | Blocker |
| --- | --- |
| Tai Bwo Wannai herbs (snake weed 1525/1526, ardrigal 1527/1528, sito foil 1529/1530, volencia moss 1531/1532, rogue's purse 1533/1534), Snakeweed/Ardrigal mixtures, Rogue's purse (unf) 4840, Relicym's balm 4844, Bravery potion 739 (unflagged but built on Ardrigal mixture 738, flag 91) | cache `2641=62 2646=25..29/42/91` (Jungle Potion / Zogre Flesh Eaters / Legends' Quest); no native binding of these quest indices |
| Serum 207 3410 (75), Goblin potion 11810 (73), Sanfew serum chain 10911/10919/10927 (42), Super/Extreme Guthix balance 37257/37273 (143/144, need Ivandis's serum 37252 tool) | quest indices as above |
| Silver dust 7650 (cache: Silver bar 2355 -> Silver dust, 1 XP) | needs the Ectofuntus bone grinder station (not ported); the Guthix balance rows in 4.2 therefore only work with `;;item 7650` |
| Guthix rest 4419 / Super Guthix rest 28209 | `2646=134` One Small Favour; currently live - decide policy in the implementation (recommended: keep, documented as a quest-gate approximation, since removing working content helps nobody) |
| Barbarian mixes (26 rows, 2-dose potion + roe/caviar struct 14977) | `2646=30` Barbarian Training progress flag |
| Daemonheim herbs/potions (17494..17628), Dungeoneering vial 17490/17492 | `2646=5`, Dungeoneering-only items and floors |
| Batch of overload / supreme overload / elder overload (48967, 49016, 49041; 8 ticks, 4x/3x/4x inputs) | wiki: 120 Herblore cape required; cache flag 210; no cape-perk system |
| Overload ingredient set / "(unfinished)" bank records 55953..55967 (`2641=64`) | bank-side ingredient sets; not backpack production |
| Blessed flask 48680 | `2641=11 2646=96` (Crafting 96) + 500 positive energy etc.; not Herblore training |
| Protean shakes 53130..53141 / unstable 56679..56690 | promotional consumables, `2640=9` but not ordinary training |
| Deployable herb burner 35907 (wiki calc `burner` rows: clean herb -> 10x cleaning XP, 1 herb per 7 ticks) | needs a deployable placed object plus item-on-object on it; event/Diango item, not ordinary training |
| Telekinetic grinding / Humidify vial filling (wiki calc `telekinetic_grind`, `humidify`) | Magic spellbook (unbound), owned by Magic |
| Juju vial of water 19994 / Dungeoneering vial of water | Herblore Habitat vine water / Daemonheim only |
| Duckspeak potion 58819 (Duck food 49318 + water, 10 XP) | Duck Quest reward |
| Neem oil 22444, Super fishing explosive 12633, Vial of stench 18661 | quest items (level-up table); no `2640=9` record in the cache |
| Portable well (+10% XP, extra potion), botanist's outfit / modified mask, scroll of cleansing, perfect juju herblore, Meilyr hour, Herblore cape "clean all" perk, torstol incense | boosts, not base mechanics; the brief fixes base XP only |
| Herbicide, Herby Werby, Dream of Iaia apothecary, Stealing Creation potions, ancient effigies | Dungeoneering reward / D&D / instanced areas |
| NPC flask decanting rules that depend on As a First Resort | quest flag |

## 6. (D) Prioritised implementation plan

### D1. New data and pin files (owned by Herblore)

1. `resources/native950/herblore-recipes-950.tsv` - one row per admitted product record: `record` (cache item id of the record), `product` (real output, `2989` resolved), `group` (`clean|unfinished|standard|grind|tar|combination|bomb|powerburst|primal|pulp|adrenaline|coconut|powder`), `label` (must keep the `Clean `, `Grind `, `Mix ` prefixes the router's `matchesInventory`/`cleaning()` rely on), `delay` ticks (clean 0 [1-per-click], grind 0, powder 0, mix 1, combination 1, primal 1, pulp 1, tar 2, bomb/powerburst base 2, improved variants 1, adrenaline renewal base 2 / improved 1), `variantOf` (base record for the improved rows; the loader keeps, per product, only the highest-level variant whose level the player meets), `alternatives` per struct (e.g. `25676:227,30363`; `36711:` the eight fruits), `tools`, `returned` (combination rows: `229 x N`), `outputCount` (pulp 4..8 per fruit, primal extract 1/2/3, Dust of Armadyl 8, tars 15, softened shafts 20), `unlockPolicy` (`quest:<index>` rows excluded; `recipe:<index>` combination rows admitted), `secondary` (pulp: `cooking:90:25` so the reader gates on Cooking 90 and awards 25 Cooking XP beside 10 Herblore XP), `wikiXp`/`wikiLevel` columns for rows where the cache disagrees (harralander unf 18/20, sharpshooter 92/91, primal yields, Guthix balance). Populate from `reports/herblore-cache-950.tsv`.
2. `resources/native950/herblore-doses-950.tsv` - dose chains `family, container(vial|flask|crystal), id1..idN` taken from `reports/herblore-dose-chains-950.tsv` after applying the disambiguation rule in 4.5, for decanting.
3. `resources/native950/herblore-fourthpass-950.properties` - SHA-256 pins for every id the rows/chains use: items (index 19, shift 8), structs 25676, 19271, 18798, 41120, 36663, 44638, 36711 (index 22, shift 5), sequences 363/364 (re-pin here so the file is self-contained), water-source objects (index 16, shift 8) and decanting NPCs 6524/3037 (index 18, shift 7) if D5/D6 are built. Generate with a new `game/com/rs/game/player/client/Native950HerbloreAssetDump.java` modelled on `tools/Native950ProductionThirdPassAssetDump.java`.

### D2. New classes

4. `Native950HerbloreAssets` - pin loader (`pin(kind,id,index,shift)` / `verifyAll()` copied from `Native950CraftingAssets`, reading the new properties file) and a Herblore-specific product reader: like `Native950CraftingAssets.product` but (a) turns every `2675+i` struct into a full `Recipe.withAlternatives` family (all members pinned) instead of one preferred item, (b) accepts `2641=62` only when the TSV row says `recipe:<index>` (combination unlocks) and never for `quest:` indices, (c) accepts the Cooking-category pulp record (`2640=16`, `2641=9`) only for the `pulp` group and awards its `2698/2699` secondary XP, (d) applies `2653`/`2989` and the TSV `outputCount`, (e) appends returned vials for combination rows and checks space for them, (f) uses the TSV `delay`, (g) resolves `variantOf` groups per player level, (h) rejects noted/lent/charged ids exactly as today.
5. `Native950HerbloreRecipes` - builds the rows from the TSV and exposes `appendTo(List<Recipe>)`; also `static boolean active()`.
6. `Native950PotionDecanting` (D5) and the water-source helper (D6) if built.

### D3. Minimal hooks in shared files

7. `Native950Production.recipes()`: replace the three 910-derived Herblore loops (`Herbs` lines 181-182, `Ingredients` 197-210, `RawIngredient` 212-216) by one guarded line `if(!Native950HerbloreRecipes.appendTo(rows)) { ...existing loops... }` so the stale rows (A1-A25) disappear when the cache is present and the 910 enums stay untouched for the legacy path. Keep the `Native950ProductionRecipes` tar rows (they are correct) or move them into the TSV - not both.
8. `Native950Production.pin()`/`itemPinned()` (lines 232-262): one-line fallback `|| Native950HerbloreAssets.pinned(kind,id)` so `verified()` admits ids pinned only in the Herblore file (otherwise every new row is silently dead).
9. `Native950Bootstrap`/`Native950CachePreflight`: one line calling `Native950HerbloreAssets.verifyAll()` at startup.
10. `Native950ProductionThirdPassAcceptance` line 32 asserts exactly 276 recipes and line 54 iterates rows 243..; after the Herblore rows are replaced the count changes - change the equality to compute the expected count from the non-Herblore rows (or a `>=` bound) with a one-line edit and record the new number.
11. `Native950Interactions.backpack()`: the fruit `Crush` option and the `Grind` option on stackable Miasma rune 55340 / Dragonstone 1615 must reach `inventoryRecipes` (extend `matchesInventory` with `crush` -> `Grind `/`Crush ` labels, one line).
12. Primal pulp awards Cooking XP: call `Skills.addXp(Skills.COOKING, 25)` beside the Herblore XP inside the same completion (no change to `Skills.java`).

### D4. Local policies to state in `reports/herblore.md`

- Combination recipes are treated as unlocked (retail: Meilyr recipe shop / Daemonheim pages); alternatively gate them behind a `;;herblore unlock` dev command persisted as a bit set at the end of `Native950SkillProgress` (version>=5, bounded 64 bits) - only if the implementer wants persistence; otherwise document "always unlocked".
- Quest-gated records stay excluded (except the already-live Guthix rest pair, documented); Guthix balance rows (unflagged in the cache, quest on the wiki) follow the same documented approximation if added.
- Harralander (unf) uses cache level 18 (wiki 20); Extreme sharpshooter's uses cache 92 (wiki 91); primal extract improved yields output 2/3 extracts per the wiki because the cache row omits `2653`; primal pulp yields per fruit come from the wiki; adrenaline renewal base cadence 3 ticks (item template) rather than the module's 2.
- Chocolate dust stays a Cooking-category grind (0 Herblore XP) or awards 1 Cooking XP - state which (acceptance line 86 asserts Herblore XP unchanged either way).

### D5. Decanting (code, medium)

13. In `Native950Interactions.itemOnItem` (line 1376), before the recipe pair lookup, call `Native950PotionDecanting.tryDecant(player, sourceSlot, targetSlot)`; it recognises two members of one dose chain (vial->vial, flask->flask, vial->empty potion flask 23191, crystal (n)->crystal (m)) and 4-dose->empty vial splitting, moves doses (cap 4/6), returns Vial 229 or removes the emptied flask, refreshes the two slots through the existing container transaction, no XP. `Empty` backpack option -> vial back (flask destroyed). Optional NPC menu on Bob Barter 6524 / Zahur 3037 through `Native950Dialogues` offering 1/2/3/4-dose whole-backpack decanting (needs npc pins).

### D6. Vial filling (code, medium)

14. `itemOnObjectMode` (line 1399): `if(itemId==229&&Native950HerbloreWater.isSource(object))return <new mode>` -> a `Native950ProductionAction` over a `Fill: Vial of water` recipe (229 -> 227, delay 0, no XP, no animation or the retail 1-tick fill), object identity rechecked each completion. Water-source object ids must come from a scene probe of the paired 950 map (Grand Exchange fountain, Taverley, Falador pump, Lumbridge sink) and be pinned; do not hard-code names.

### D7. Dev commands

15. `;;nxt herblore` -> Taverley near Jatix 14854 / Kaqemeex 455 (coordinates read from the paired scene by probe, as the Prayer altars were); `;;herblore unlock` only if D4 persistence is chosen.

### D8. Acceptance and unit tests

16. New `game/com/rs/game/player/client/Native950HerbloreAcceptance.java` (Fixture copied from `Native950ProductionAcceptance`: `give/use/choose/run/level/xp/amount/hasStat/require`), checking at least: clean tarromin at level 5 gives 3.8 XP and marrentill is refused below 9; guam unf gives 1 XP and torstol unf is refused below 75; redberries + guam unf yields 27506 (not 169); antipoison at 13 / 50 XP; strength at 7 / 40; the 4-dose super->extreme rows are gone (use 2436+261 -> menu empty); every new standard row once (level gate, materials, 2-tick cadence, XP), including necromancy 55310, super necromancy 55318 (5 congealed blood consumed), ground miasma rune grind (1 XP, pestle retained, 1-tick cadence), extreme necromancy 55326, overload 15333 (all seven inputs consumed atomically, 1000 XP, refused when one is missing), a combination potion (grand strength: flask + two 4-dose vials -> 32958 + 2x 229, refused with a full backpack before consumption), poison bomb at 99 (3-tick cadence, 2 slime + (4) consumed), at 101 (2-tick cadence, same inputs) and at 103 (1 slime + (3)), primal pulp (avocado `Crush` -> 5 pulp, 10 Herblore + 25 Cooking XP, refused below 90 Cooking or 90 Herblore), primal extract (145 XP; improved yield 2 at 102), runecrafting potion wool alternatives, super prayer with 49123, cancellation by walking mid-batch, decanting (2+3 -> 4+1, flask fill 4+2 -> flask (6), crystal 1+4 -> 5 with one flask consumed, 4-dose on vial -> 2+2), vial on a pinned water source.
17. `tests/modern947/Native950HerbloreTablesTest.java` (JUnit 4): TSV parses, no duplicate product/inputs pair, every row's level within 1..120 and XP >= 0, sentinel values (A1-A7, overload inputs, combination returns, bomb variant selection by level), dose-chain parser round trips, decant arithmetic (pure function), and that no row references an id absent from the pin file.
18. Re-run `Native950ProductionAcceptance`, `Native950ProductionThirdPassAcceptance` (after D3 step 10), `Native950CraftingSummoningAcceptance`, and `Native950ProductionTest`/`FeedbackTest`/`AlternativesTest` for regressions; full `s4_compile herblore` before the final commit.

### D9. Suggested order

1. D1 probe + pin file + TSV (data for A1-A25 and all `data` rows of 4.1-4.3, 4.7, 4.8). 2. D2/D3 reader, hook, pin fallback, count assertion, `Crush` routing. 3. Acceptance for the standard chains and overload. 4. Combination potions (D4 policy) + returned vials. 5. Bombs/powerbursts with improved variants, primal pulp/extract, adrenaline rows. 6. Decanting (D5). 7. Vial filling + `;;nxt herblore` (D6/D7). 8. Juju and 4.8 rows if time permits. 9. Report `reports/herblore.md` with every approximation from D4 stated.

## 7. Persistence

None required by this audit. If the optional combination-recipe unlock bit set is chosen, it must be appended at the end of `Native950SkillProgress.encode()/decode()` guarded by `version>=5` as an 8-byte bounded block and documented under this heading in `reports/herblore.md`.
