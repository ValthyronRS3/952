# Mining audit (fourth skill pass, revision 950) — skill id 14

Worktree: `temp/skills4/wt/mining` (branch `skill/mining`, baseline `c1c2df5`). Audit stage only: no gameplay code was changed. Four read-only probes under `tools/` produced the cache evidence in `reports/mining-audit-evidence/`; every wiki page cited was fetched with `s4_wiki mining "<Page>"` into `temp/skills4/wiki/mining/` (113 pages cached; the ones relied on are listed in §2 and §6).

Conventions: "current" = what the native 950 path does today (`Native950Mining` + the native branch of `Mining`); "legacy" = the original 910 branch that native players never execute. Severity: **high** = wrong numbers/mechanics on a normal 1–99 route, **medium** = wrong on a secondary route or a visible mechanic, **low** = cosmetic or niche. Where two wiki pages disagree both values are recorded; where the cache stores a number (pickaxe levels via param 750, ore box Smithing levels via 2645) the cache value is quoted next to the wiki value.

---

## 1. Current implementation inventory (exhaustive)

### 1.1 Entry points and routing
| Surface | File | Behaviour today |
|---|---|---|
| Object option `Mine` (option 1) | `game/com/rs/game/player/client/Native950Interactions.java` `skillOption` line 780, dispatch line 842 (`pendingSkillOption` is available there) | `"Mine".equalsIgnoreCase(name) && Native950Mining.isRock(object)` → collision approach → `Native950Mining.start(player, object)` → `player.getActionManager().setAction(new Mining(rock, type))`. |
| Object option `Prospect` (option 4 on every rock object) | – | **Not routed** for native players (`skillOption` only admits the `Mine` name). |
| Backpack options on ore boxes (`Fill`, `Empty`, `Inspect`, `View metal bank`), geodes (`Open`, `Open-all`) | `Native950Interactions.backpack()` line 1463 | **Not routed**: the method falls through Light/tool-belt/Divination/Familiars/Dungeoneering/Eat/Drop/Bury branches and rejects everything else. `OreBox.java` is only called from the legacy `Mining.addOre`. The router gate `Native950InventoryMenu.usesOrdinaryOperations` admits all ore boxes (category 4448), geodes (4450) and stone spirits (4449) — `mining-gate-950.tsv`. |
| Stone spirits | legacy `Mining.addOre` only | Not consumed natively (`processNativeWithDelay` never calls `getStoneSpiritId`). |
| Item catalog | `Native950ItemCatalog.withCurrentCache` line 59 → `Native950Mining.itemEntry(id)` | Supplies equip slot 3/`Wield` for the 13 pickaxes and a `Drop` entry for the 35 `ORES_AND_GEMS`; refuses stackable items (`item.isStackable()` → null) and every other id. `checkNative` refuses a rock whose ore has no entry ("That rock is not available for mining yet"), so any new output (corrupted ore 32262 stackable, essence 1436/7936, limestone 3211, lapis 21345, primal ores, platinum) is currently unreachable even if a rock row existed. |
| Tool belt | `Native950Toolbelt.skillSupported` line 68 | A pickaxe is belt-addable only if it is in `Native950Mining.PICKAXES` with a verified item pin and paired sequence. `Native950ToolbeltAcceptance` line 34 asserts `bestPickaxe(p).itemId == 1265` for the default belt. |
| Dev command | `Native950DevelopmentCommands.java` `case "skilling"` (lines 96–110) | Gives bronze hatchet 1351, tinderbox 590, bronze pickaxe 1265 and teleports to 3217,3258 (Lumbridge). No `;;nxt` mining-site teleports; the legacy `MiningTeleportsD` dialogue is not reachable natively. |

### 1.2 Rock admission (`Native950Mining.definition`)
Requires `Cache.isFlatReadOnly()`, placed shape 10 or 11 (`Native950Scenery.isHarvestableShape`), a loaded definition with no transforms, footprint 1..16, an option literally equal to `Mine`, and a **name switch**:

| Cache name → `RockDefinitions` (level, xp, ore, baseTime, randomTime, emptySpot→224, respawn, oreLife, orePercentage) | level | XP field | ore | base time | respawn (ticks) | ore life |
|---|---|---|---|---|---|---|
| `clay rock` → CLAY | 1 | 5 | 434 | 7 | 5 | 3 |
| `soft clay rock` → SOFT_CLAY | 1 | 5 | 1761 | 7 | 5 | 3 |
| `copper rock` → Copper_Ore | 1 | 17.5 | 436 | 7 | 5 | 1 |
| `tin rock` → Tin_Ore | 1 | 17.5 | 438 | 7 | 5 | 1 |
| `iron rock` → Iron_Ore | 10 | 35 | 440 | 10 | 5 | 5 |
| `silver rock` → Silver_Ore | 20 | 40 | 442 | 15 | 5 | 5 |
| `coal rock` → Coal_Ore | 20 | 50 | 453 | 20 | 5 | 5 |
| `sandstone rock` → Sandstone_Ore | 35 | 30 | 6971 (+random weight) | 15 | 5 | 5 |
| `gold rock` → Gold_Ore | 40 | 60 | 444 | 25 | 10 | 5 |
| `mithril rock` → Mithril_Ore | 30 | 80 | 447 | 30 | 20 | 6 |
| `adamantite rock` → Adamant_Ore | 40 | 95 | 449 | 35 | 25 | 7 |
| `luminite rock` → LUMINITE_ORE | 40 | 761.7 | 44820 | 30 | -1 | -1 |
| `granite rock` → Granite_Ore | 45 | 50 | 6979 (+random weight) | 20 | 5 | 5 |
| `runite rock` → Runite_Ore | 50 | 125 | 451 | 40 | 40 | 8 |
| `orichalcite rock` → ORICHALCITE_ORE | 60 | 761.7 | 44822 | 30 | -1 | -1 |
| `drakolith rock` → DRAKOLITH_ORE | 60 | 761.7 | 44824 | 30 | -1 | -1 |
| `phasmatite rock` → PHASMATITE_ORE | 70 | 761.7 | 44828 | 30 | -1 | -1 |
| `necrite rock` → NECRITE_ORE | 70 | 761.7 | 44826 | 30 | -1 | -1 |
| `banite rock` → BANE_ORE | 80 | 90 | 21778 | 45 | 40 | 2 |
| `light animica rock` → LIGHT_ORE | 90 | 761.7 | 44830 | 10 | -1 | -1 |
| `dark animica rock` → DARK_ORE | 90 | 761.7 | 44832 | 10 | -1 | -1 |
| `gem rock`, `common gem rock`, `uncommon gem rock`, `precious gem rock`, `rare gem rock` → GEM_ROCK | 40 | 125 | 1625 (random gem) | 40 | 45 | 1 |

`RockDefinitions` (`content/com/rs/game/player/actions/mining/defs/RockDefinitions.java`) maps every `emptySpot != -1` to object 224 "Rock" in its constructor. The `xp` field only feeds the fallback XP multiplier below. Names not in the switch — limestone, mineral deposit, the five veins, concentrated deposits, Seren stone, rune essence, Prifddinas gem rock, the ten primal rocks, platinum, porcelain clay, havensilver, blurite, shadow animica, meteorite — are refused. `LRC_Coal_Ore`(77), `LRC_Gold_Ore`(80), `SEREN_STONE`(89, 296.7 xp, empty 92716→224, respawn 200, life 50), `Red_Sandstone`, `DZ_*`, `CRYSTAL_SANDSTONE`, `Donor_Ore`, `Protean_Ore` exist in the enum but are unreachable natively.

### 1.3 Pickaxes (`Native950Mining.PICKAXES`, 13 rows, pinned in `resources/native950/mining-assets-950.properties`)
| item | level | "tier" (used as damage AND penetration) | sequence |
|---|---|---|---|
| 44834 Pickaxe of earth and song | 90 | 90 | 32618 |
| 45642 Elder rune pickaxe | 90 | 90 | 32610 |
| 45154 Bane pickaxe | 80 | 80 | 32606 |
| 32646 Crystal pickaxe | 70 | 70 | 32614 |
| 46372 Necronium pickaxe | 70 | 70 | 32602 |
| 15259 Dragon pickaxe | 60 | 60 | 32588 |
| 13661 Inferno adze | 60 | 60 | 10222 |
| 45548 Rune pickaxe | 50 | 50 | 32566 |
| 45521 Adamant pickaxe | 40 | 40 | 32562 |
| 45494 Mithril pickaxe | 30 | 30 | 32558 |
| 45467 Steel pickaxe | 20 | 20 | 32552 |
| 1267 Iron pickaxe | 10 | 10 | 32548 |
| 1265 Bronze pickaxe | 1 | 1 | 32540 |

Selection (`bestPickaxe`): first row in this order whose level ≤ `getLevelForXp(MINING)` and that is in the backpack, wielded, or in `Native950Toolbelt`; admitted only if the item pin verifies and the pinned sequence's `leftHandItem/rightHandItem` equals the item id (`animation()`). Obsolete 1269/1271/1273/1275 are refused (cache: `Convert`-only, slot −1).

### 1.4 Per-swing mechanics (native branch of `content/com/rs/game/player/actions/mining/Mining.java`)
* Cadence: `SWING_DELAY = 4` ticks (3 with a legacy skillchompa, `getMiningDelay`). Animation re-sent every `animationDelay(seq)` ticks (1200 ms → 2 ticks).
* Damage (`rollMiningDamage`, lines 393–431): `tier = pickaxe.tier`; `random(max(2,tier/2) .. max(min+1, tier*1.5))` + `max(0, mining − rockLevel)/4` + `strength/20`; if `hardness > 0 && tier < hardness` multiply by `max(0.10, tier/hardness)`; × aura accuracy, × 1.10 donor "Master Miner" perk, × 1.07 golem outfit; critical (`getCriticalChance`: 10 %, core rocks 15 % at rockLevel+3, 20 % at rockLevel+8) adds `getCriticalSwingBonus(level)` (table 5…105, identical to the wiki table); × stamina multiplier (1.0 / 0.9 / 0.2); `max(1, min(damage, durability))`.
* Durability (`getRockDurability`): copper/tin/clay/soft clay 40; iron 120; coal 140; mithril 240; adamantite/luminite 380; runite 600; orichalcite/drakolith 1000; necrite/phasmatite 1300; banite 1700; animica 2000; LRC coal 500; LRC gold 750; gem rock 80; Seren 1500; otherwise `max(80, baseTime*8)` → silver 120, sandstone 120, gold 200, granite 160.
* Hardness (`getRockHardness`): iron 5, coal 15, mithril 30, adamantite/luminite 50, runite 75, orichalcite/drakolith 105, necrite/phasmatite 140, banite 180, animica 225; **everything else 0**.
* XP multiplier (`getRockXpMultiplier`): copper/tin 0.66, iron 0.68, coal 0.70, mithril 0.72, adamantite/luminite 0.74, runite 0.76, orichalcite/drakolith 0.78, necrite/phasmatite 0.80, banite 0.82, animica 0.84; others `max(0.25, xp/max(100,durability))` → clay 0.25, soft clay 0.25, silver 0.33, sandstone 0.25, gold 0.30, granite 0.31, gem rock 1.25.
* XP per swing (line 960) = `damage × multiplier × 0.4 × miningSuit(1.01 per golden mining suit piece + 1.01 set, ×1.07 golem outfit) × masterMinerperk(1.25 donor)` → `Skills.addXp(MINING, xp)`.
* Stamina (`Native950Mining.staminaCapacity/staminaMultiplier`): unlock 15; base 30/40/50/60/70/80/90/100/110 at 15/19/26/33/46/57/67/71/88 plus visible Agility level (clamped 1..255); −10 per swing; refilled on every new click (action restart); multiplier 1.0 at full, 0.9 partial, 0.2 empty; yellow bar hidden below 15; capacity change on level-up keeps spent stamina.
* Yield per completed durability (lines 966–1003): 1 ore (`getOreBaseQuantity`; 5 for LRC rows, unreachable); double-ore roll `getDoubleOreChance`: core rocks only, `overLevel ≥ 2` → 5 %, 10 % only banite (≥ +6) and animica (≥ +8). Gem rock (`rollGemId`): uniform 1/8 over {1625,1627,1629,1623,1621,1619,1617,1631}, plus 1/2500 onyx 6571 on objects 112998/112999. Sandstone: `6971 + getRandom(3)*2` (1/4 each of 1/2/5/10 kg); granite `6979 + getRandom(2)*2` (1/3 each).
* Depletion: `canDeplete()` = non-core rocks with an empty id (clay, soft clay, silver, gold, sandstone, granite, gem rock): `player.oresLeft = random(1..oreLife)`; at 0 the rock is replaced by object 224 for `respawnDelay × 600 ms` and the action stops. Core rocks never deplete.
* Progress carry-over: `MiningProgress` temporary attribute keyed on exact object id/type/rotation/x/y/plane + definition; restored on re-click of the same object only.
* Inventory: `Native950Skilling.hasSpace/giveItem` (containers handle stackables); full backpack stops before consumption; bonus ore degrades to 1 when a single slot remains.
* Gauges: `MiningHitBar.stamina/progress` (bar types 7/49) via `Native950Mining.progress`, removed on stop.
* Cancellation: `checkNative` each tick — definition match, `current(rock)` (region object identity), dead/finished/locked, `inReach` (rotation-aware footprint adjacency + zero-length `ObjectStrategy` route + no walk steps); controller/combat via `ActionManager`.
* Not present natively: rockertunities, geodes (`rollGeode` is legacy-only), stone spirits, ore-box autofill/options, prospect, veins, Seren stones, essence, primal rocks, dwarven army axe, gilded/+N/imcando/orikalkum/sacred-clay/primal/life-and-death pickaxes, augmented pickaxes, ore-box persistence.

### 1.5 Data, pins, tests, acceptance
* Pins: `resources/native950/mining-assets-950.properties` — 17 sequences (incl. unused 12190, 25062, 32603, 32611), 13 current + 4 obsolete pickaxe items, 35 ore/gem items (`ORES_AND_GEMS`), object 224.
* `content/com/rs/game/player/content/items/OreBox.java`: tiers 44779…44797 with capacity levels 7/18/29/37/41/55/66/72/85/95 (silver/gold fixed 100, `BASE_CAPACITY` 100 + 20), 34 storable items (17 ores + 17 spirits, silver/gold flagged fixed), contents in `Player.oreBoxContents` (**not** captured by any `Native950Save*`/`Native950SkillProgress` field — grep finds only `Player.java`), legacy-only; no primal box 57172, no primal/platinum items.
* Tests: `tests/modern947/Native950MiningTest.java` (8 tests: name admission, 13-pickaxe order, RockDefinitions levels/ores, stamina), `Native950MiningBarsTest.java` (4).
* Acceptance: `Native950MiningAcceptance` — Lumbridge copper 113146/113148 arrival, cancellation, pickaxe/hand bindings, level-1 vs level-15 gauges, iron level refusal, clay yield → object-224 depletion → respawn, save capture. **Stale at baseline** (`baseline-acceptance-batch.json`: exit 1): line 125 `require(!hasSkillWorking() && inventoryAmount(436)==0, "No-pickaxe rock yielded ore")` fails because the tool belt now supplies a bronze pickaxe.
* Prior reports: `protocol-analysis/mining-repair-950.md`, `mining-arrival-950.md`, `skills-secondpass-gathering.md` (stamina fix; "not a claim of full retail Mining formula parity"), `skills-thirdpass-gathering.md` (no mining changes).

---

## 2. Retail reference (wiki, fetched and cached)

Pages relied on: **Mining** (sections Core mechanics, Rocks, Miscellaneous rocks, Gem rocks, Pickaxes, Damage (mechanic), Stamina, Rockertunities, Critical swing, Experience/Rock XP Multipliers, Double ore chance, Geodes, Ore boxes, Bottled stone spirits, Update history), **Template:Mining/Core rocks**, **Module:MiningPicks/Data**, **Template:Geode Chance**, **Mining/Level up table** (`maxlevel = 110`), **Pay-to-play Mining training**, **Free-to-play Mining training**, **Pickaxes**, **Ores**, **Rocks**, **Ore boxes**, **Stone spirits**, **Geode**, **Sedimentary geode**, **Igneous geode**, **Metamorphic geode**, rock pages **Copper/Tin/Iron/Coal/Mithril/Adamantite/Luminite/Runite/Orichalcite/Drakolith/Necrite/Phasmatite/Banite/Light animica/Dark animica rock**, **Novite rock**, **Clay rock**, **Soft clay rock**, **Silver rock**, **Gold rock**, **Sandstone rock**, **Mineral deposit**, **Granite rock**, **Limestone rock**, **Common/Uncommon/Precious/Rare/Prifddinas gem rock**, **Gem rock**, **Rune essence (rock)**, **Seren stone**, **Concentrated coal deposit**, **Concentrated gold deposit**, **Living Rock Caverns**, **Platinum rock**, **Porcelain clay rock**, **Havensilver rock**, **Shadow animica rock**, **Meteorite**, **Stone slab vein**, **Coal/Mithril/Luminite/Drakolith/Phasmatite vein**, **Dwarven army axe**, **Clan pickaxe**, **Primal pickaxe**, **Bronze…Elder rune pickaxe**, **Crystal/Imcando/Dragon/Gilded dragon pickaxe**, **Pickaxe of Earth and Song**, **Mining Guild**, **Lava Flow Mine**, **Sea salt**, **Alaea sea salt**, **Salt** ("salt" mining = the Salty/Alaea crablet NPCs on Uncharted Isles), **Stamina**, **Rockertunity** (redirect to Mining#Rockertunities), **Ore box** (redirect to Ore boxes).

### 2.1 Damage formula (Mining#Damage (mechanic), #Stamina, #Rockertunities, #Critical swing, #Experience)
`Damage per swing = MiningLevel + floor(Strength/10) + roll(pickMin..pickMax) + CritBonus(if crit) + min(Penetration − Hardness, 0)`; visible and invisible boosts to Mining and Strength apply; a swing cannot exceed 100 % of durability (excess above the cap is lost, excess below it carries to the next ore); swings every 4 ticks; stamina multiplier ×1.00 / ×0.90 / ×0.20 (100 % / 1–99 % / 0 %) from level 15, −10 per swing, refilled on click, base 30 +10 at 19/26/33/46/57/67/71/88 plus 1 per Agility level (visible boosts count). Wiki examples (Mining 30, Strength 30): bronze on mithril 6–10, mithril pickaxe on mithril 48–78, mithril pickaxe on copper capped 40. Rockertunity swing: random roll replaced by `floor(avg)`, whole swing ×4 (×5/×6 at rock-specific levels; concentrated coal always ×4; non-core rocks that give no core ore have none), crit applies inside the multiplier, cooldown 24–36 s after the hit (runs while not mining), spawns on a same-type rock ≤ 6 squares away, never on the rock being mined, per player, disappears when the player mines it, leaves the area or mines a different rock type. Crit: base 10 %, 15 % at 59, 20 % at 85, plus rock-specific +5/+10 % (stacking; e.g. runite at 60 = 25 %); bonus table 5(1) 10(3) 15(9) 20(11) 25(17) 30(22) 35(24) 40(32) 45(34) 50(43) 55(44) 60(52) 65(59) 70(61) 75(65) 80(74) 85(79) 90(84) 95(87) 100(99) 105(105) — applies to non-core rocks too. XP = `Damage × RockMultiplier × 0.4` **per swing**. Progress is kept "provided they resume mining the same type of rock". "Mining rocks do not deplete."

### 2.2 Core rocks (Template:Mining/Core rocks; thresholds from the Mining page tables and Template:Geode Chance)
| rock | lvl | dur | hard | mult | ore item | crit +5/+10 | rockert ×5/×6 | double 5 %/10 % | geode 5/10/15 % (type) |
|---|---|---|---|---|---|---|---|---|---|
| Copper / Tin | 1 | 40 | 0 | 0.66 | 436 / 438 | 2 / 8 | 6 / – | 4 / 5 | **5** / 8 / – (sedimentary; geodes need level 5) |
| Iron | 10 | 120 | 5 | 0.68 | 440 | 12 / – | 14 / – | 13 / – | 10 / 12 / – |
| Coal | 20 | 140 | 15 | 0.70 | 453 | 25 / – | 21 / – | 27 / – | 20 / 25 / – |
| Mithril | 30 | 240 | 30 | 0.72 | 447 | 31 / 35 | 38 / – | 36 / – | 30 / 31 / 35 |
| Adamantite / Luminite | 40 | 380 | 50 | 0.74 | 449 / 44820 | 45 / 48 | 47 / – | 49 / – | 40 / 45 / 48 |
| Runite | 50 | 600 | 75 | 0.76 | 451 | 56 / 58 | 54 / – | 53 / – | 50 / 56 / 58 |
| Orichalcite / Drakolith | 60 | 1,000 | 105 | 0.78 | 44822 / 44824 | 64 / – | 68 / – | 62 / – | 60 / 64 / – (igneous, 1 % metamorphic) |
| Necrite / Phasmatite | 70 | 1,300 | 140 | 0.80 | 44826 / 44828 | 75 / – | 73 / 77 | 76 / – | 70 / 75 / – |
| Banite | 80 | 1,700 | 180 | 0.82 | 21778 | 81 / – | 89 / – | 82 / 86 | 80 / 81 / – |
| Light / Dark animica | 90 | 2,000 | 225 | 0.84 | 44830 / 44832 | 91 / 97 | 94 / 96 | 92 / 98 | 90 / 91 / 97 |
| Novite / Bathus / Marmaros / Kratonium / Fractite / Zephyrium / Argonite / Katagon / Gorgonite / Promethium | 100 | 3,000 | 275 | 0.86 | 57175 / 57177 / 57179 / 57181 / 57183 / 57185 / 57187 / 57189 / 57191 / 57193 | 104 / 109 | 101 / 106 | 103 / 107 | 100 / 108 / – (igneous) |

### 2.3 Non-core rocks (Mining#Miscellaneous rocks, #Gem rocks, rock pages `{{Infobox ores}}`; no crit/rockertunity/double/geode levelling; geode base 5 %; no rockertunities except concentrated coal)
| rock | lvl | dur | hard | mult | output |
|---|---|---|---|---|---|
| Clay rock | 1 | 50 | 0 | 0.66 | 434 Clay |
| Rune essence rock | 1 (pure at 30) | 50 | 0 | 0.66 | **4 ×** 1436 Rune essence, or 4 × 7936 Pure essence at Mining ≥ 30 (Rune essence (rock): `qty = 4`; Level up table members30) |
| Havensilver rock | 1 | 40 | 0 | 0.66 | 60295 (Havenhythe; no placed instance found) |
| Limestone rock | 10 | 150 | 5 | 0.68 | 3211 |
| Silver rock | 20 | 140 | 15 | 0.70 | 442 |
| Gold rock | 40 | 200 | 50 | 0.74 | 444 |
| Granite rock | 45 | 400 | 50 | 0.74 | 6979 (500g) 33 %, 6981 (2kg) 33 %, 6983 (5kg) 34 % |
| Sandstone rock (Desert quarry) | 35 | 150 | 30 | 0.72 | 6971/6973/6975/6977 1/4 each |
| Mineral deposit (Menaphos) | 50 | 150 | 75 | 0.76 | same sandstone split |
| Concentrated coal deposit | 70 | 500 | 140 | 0.80 | 5 × 453; igneous geode 10 % from 70 (coal levelling applies to geodes only); rockertunity always ×4; no crit/double levelling |
| Concentrated gold deposit | 80 | 750 | **180 (Concentrated gold deposit page) / 185 (Mining#Miscellaneous rocks table)** | 0.82 | 5 × 444; non-core, no rockertunity (gives no core ore) |
| Soft clay rock (Ithell) | 75 | 75 | 0 | 0.66 | 1761 |
| Seren stone | 89 | 2,000 | 140 | 1.2 | 32262 Corrupted ore (stackable); no stamina drain (update history 2020: HP raised 1500→2000 when stamina drain was removed), no rockertunities |
| Common gem rock | 1 (full table 16) | 50 | 0 | 0.66 | 21345 lapis lazuli 25 %, 1625 opal 30 %, 1627 jade 25 % (≥13), 1629 red topaz 20 % (≥16); locked gems' weight is redistributed ("higher if mining level isn't high enough") |
| Uncommon gem rock | 20 (34) | 140 | 15 | 0.70 | 1623 sapphire 50 %, 1621 emerald 30 % (≥27), 1619 ruby 20 % (≥34) |
| Precious gem rock | 25 (43) | 380 | 50 | 0.74 | 1621 emerald 50 %, 1619 ruby 30 % (≥30), 1617 diamond 20 % (≥43) |
| Rare gem rock | 23 (55) | 1,300 | 140 | 0.80 | 1621 10 %, 1619 45 % (≥29), 1617 35 % (≥38), 1631 dragonstone 10 % (≥55) |
| Prifddinas gem rock | 75 | 1,150 | 140 | 0.80 | 1623 220/996, 1621 230/996, 1619 240/996, 1617 190/996, 1631 116/996; **no onyx** (removed 11 March 2019) |
| Porcelain clay rock | 102 | 1,800 | 275 | 0.86 (regular); "Enhanced" version 0.88 with qty 2 | 58997 Soft porcelain clay |
| Platinum rock | 104 | 1,900 | 275 | 0.86 | 59207 |
| Meteorite | 85 | 600 | 125 | 0.94 | 35012 (Stellar Born D&D) |
| Shadow animica rock | 1 | 150 | 65 | 0.84 | Underworld quest area |
| Stone slab vein | 40 | 490 | 62 | 0.74 | stone slab (TokTz-Ket-Dill) |
| Red sandstone / Crystal-flecked sandstone | 81 | 650–700 / 750–800 | 180 | – | 23194 / 32847 (daily-capped, no stamina) |
| Salty / Alaea crablets | 90 / 97 | 800 | 185 | – | 37772 / 37773 (NPCs on Uncharted Isles, no stamina) |

Vein versions (Mining Guild resource dungeon: coal/mithril/luminite/drakolith/phasmatite vein pages are version 2 of the rock pages with the same infobox) have the same stats as the rock.

### 2.4 Pickaxes (Module:MiningPicks/Data — level, damage min–max / penetration)
Bronze 1: 3–7/0 · Dwarven army axe 1: 3–7/0 · Iron 10: 5–15/5 (+1: 6–16) · Steel 20: 10–30/15 (+1: 11–31) · Mithril 30: 15–45/30 (+1 16–46, +2 17–47) · Adamant 40: 20–60/50 (+1 21–61, +2 22–62) · Sacred clay / Volatile clay 50: 25–75/75 · Rune 50: 25–75/75 (+1 26–76, +2 27–77, +3 28–78) · Inferno adze 50: 28–78/75 · Orikalkum 60: 30–90/105 (+1 31–91, +2 32–92, +3 33–93) · Dragon 60: 33–93/105 · Necronium 70: 35–105/140 (+1…+4: 36–106 … 39–109) · Crystal 70: 39–109/140 · Bane 80: 40–120/180 (+1…+4: 41–121 … 44–124) · Imcando 80: 44–124/180 · Elder rune 90: 45–135/225 (+1…+5: 46–136 … 50–140) · Earth and song 90: 50–140/225 · Primal 100: 50–150/275 (+1…+5: 51–151 … 55–155) · Life and death 100: 55–160/275. Order of use: **Equipped > Tool belt > Inventory** (Mining#Pickaxes); augmented pickaxes cannot go on the tool belt. Gilded pickaxes have the stats of their base tier (Gilded dragon pickaxe page). Clan pickaxe: tier 1, Clan Citadel battlefield only (Clan pickaxe page) — not ordinary training.

### 2.5 Items that assist (Mining#Ore boxes, Ore boxes, Stone spirits, Geode pages, Dwarven army axe)
Ore boxes store 100 of each ore up to the box tier; +20 at Mining 7 (copper/tin), 18 (iron), 29 (coal; steel box also stores silver), 37 (mithril), 41 (adamantite/luminite; adamant box also stores gold), 55 (runite), 66 (orichalcite/drakolith), 72 (necrite/phasmatite), 85 (banite), 95 (animica), 102 (primal ores; primal box also stores platinum); silver/gold/platinum fixed 100; +20 "Everything Is Oresome" (90) and +10 "Everything Is Still Oresome" (100) achievements. Shared inventory across boxes; contents carry over on upgrade; mined ore autofills the box ("No longer autofill noted ores" — update history); stone spirits can be stored in boxes of the same or higher tier; `Fill`/`Empty` (ore or stone spirits — item params 1264/1265)/`Inspect`/`View metal bank` options. Stone spirits: when an ore of the matching type is gained, one spirit is consumed for +1 ore, no extra XP; if the base yield is more than one (concentrated deposits give 5) that many spirits are used; a double-ore roll still consumes only one spirit (3 ore total); inventory stack is consumed before the ore-box stack; primal spirit shared by all primal ores; platinum spirit for platinum. Geodes: base 5 % per ore gained (levelling table §2.2; copper/tin geodes need level 5), sedimentary for rocks < 60, igneous ≥ 60 with a 1 % metamorphic replacement; `Open`/`Open-all` ("Open all now correctly interrupts the Mining action"). Sedimentary loot (/200): spirit shards 100, opal 40, jade 25, red topaz 15, sapphire 10, emerald 5, ruby 3, diamond 2. Igneous (/100): spirit shards 50, opal 5, jade 6, red topaz 7, sapphire 8, emerald 9, ruby 8, diamond 5, dragonstone 2. Metamorphic: strange rock + golden rock always, then 1/14 each of: starved ancient effigy, first-age coin, sealed clue (elite 99/1400, master 1/1400), 25–75 banite spirits, 10–30 light animica / dark animica / primal spirits, 100–300 corrupted ore, 1–10 concentrated alloy bars (noted), enriched alloy bar, 25–50 hydrix bolt tips, onyx dust 5–15 (9/140) / uncut onyx (1/140), dragon equipment 1/336 each. Dwarven army axe: +3 fixed XP per strike; chance of uncut lapis lazuli 21345 from copper/tin (no rate on the page); no `Add to tool belt` option (cache).

### 2.6 Training bands (Pay-to-play / Free-to-play Mining training, Level up table)
1–10 copper/tin · 10–20 iron · 20–30 coal · 30–40 mithril · 40–50 adamantite/luminite · 50–60 runite · 60–70 orichalcite/drakolith · 70–80 phasmatite/necrite · 80–89 banite · 89–97+ corrupted ore (Seren stones) · 90–97 light/dark animica · 97–99+ alaea crablets (Arc, daily) · 100+ primal rocks (Daemonheim peninsula). F2P: 50–99 runite; shooting stars (D&D). Alternatives: Shooting Star, Cabbage Facepunch, Stealing Creation, Barbarian Assault, Daeyalt, Menaphos worker district, Solid crystal. Level-up table unlocks confirm every threshold in §2.2 (e.g. 4/5 copper double ore, 6 copper rockertunity, 7 ore box, 13 jade, 16 red topaz, 19/26/33 stamina, 27 emerald from uncommon, 30 pure essence, 34 ruby from uncommon, 35 sandstone). Mining's cap on this wiki is **110**.

---

## 3. Cache evidence (revision 950)

Probes (compile+run with `s4_probe mining tools/<file> com.rs.game.player.client.<Class> [args]`): `tools/Native950MiningAuditProbe.java` (all objects with a Mine/Prospect option, candidate items with params, sequences whose held item is a pickaxe, SHA-256 pins), `tools/Native950MiningStructProbe.java` (structs referenced by item params), `tools/Native950MiningRockMapProbe.java` (placed objects by name with shape and tiles; 1,195 + 325 regions), `tools/Native950MiningGateProbe.java` (router gate `usesOrdinaryOperations`, item category/stackability/options for every item the plan routes, object size/clip for every rock family the plan admits). Outputs: `reports/mining-audit-evidence/mining-objects-950.tsv` (808 rows), `mining-items-950.tsv` (190), `mining-sequences-950.tsv` (332), `mining-rock-map-950.tsv`, `mining-rock-map2-950.tsv`, `mining-gate-950.tsv`, `mining-pins-candidate.properties` (1,315 candidate pins; not loaded by the runtime).

### 3.1 Rock objects (all static, no transforms; options `[Mine, null, null, Prospect, null]`) with placed shapes and sample tiles
| rock | object ids (index 16) | size | placed shape | sample tiles (x,y,plane) |
|---|---|---|---|---|
| Copper rock | 113026–113028, 113086–113088, 113146–113148, 114183–114184 | 1×1 | 10/11 | 3229,3148 (Lumbridge swamp) · 2965,3234 (Rimmington) · 3030,9809 (Dwarven Mine) |
| Tin rock | 113029–113031, 113089–113091, 113149–113151, 114185–114187 | 1×1 | 10/11 | 2967,3239 · 3022,9798 |
| Iron rock | 113038–113040, 113098–113100, 113158–113160 | 1×1 | 10/11 | 3182,3370 area (Varrock SW) · 2725,3690 · 2338,3642 |
| Coal rock | 112911–112912, 113041–113043, 113101–113103, 113161–113163, 113173–113175, 113212–113214 | 1×1 | 10/11 | 2219,3318,1 (Prifddinas) · 2401,10231 |
| Coal vein | 112917–112920 | 1×1 clip 2 | **0** (wall) | 2712–2722,4486–4492 (Mining Guild resource dungeon) |
| Mithril rock | 112925–112926, 113050–113052, 113110–113112, 113170–113172, 113218–113220 | 1×1 | 10/11 | 1701,5298,1 (Menaphos) · 2392,10196 |
| Mithril vein | 112928–112931 | 1×1 | **0** | 2805–2808,4576–4581 |
| Adamantite rock | 112941–112942, 113053–113055, 113113–113115, 113176–113178, 113224–113226 | 1×1 | 10/11 | 2226,3333,1 (Prifddinas) |
| Luminite rock | 113056–113058, 113116–113118, 113179–113181 | 1×1 | 10/11 | 2469,3253 · 3040,9762 (Dwarven luminite mine) |
| Luminite vein | 112943–112946 | 1×1 | **0** | 2775–2782,4589–4595 |
| Runite rock | 112963–112964, 113065–113067, 113125–113127, 113188–113190 | 1×1 | 10/11 | 2219,3331,1 · 2438,9896 |
| Orichalcite rock | 113068–113070, 113128–113130, 113191–113193 | 1×1 | 10/11 | 3014,3596 (Wilderness lvl 9) |
| Drakolith rock | 113071–113073, 113131–113133, 113194–113196 | 1×1 | 10/11 | 2375,3850 · 2844,3036 (Karamja) |
| Drakolith vein | 112967–112970 | 1×1 | (wall; not in sweep) | Mining Guild resource dungeon |
| Necrite rock | 113206–113208 | 1×1 | 10/11 | 3022–3036,3790–3800 (Wilderness hobgoblin mine) |
| Phasmatite rock | 113077–113079, 113137–113139, 113200–113202 | 1×1 | 10/11 | 3047–3069,3888–3897 |
| Phasmatite vein | 112992–112995 | 1×1 | **0** | 2767–2771,4590–4595 |
| Banite rock | 113080–113082, 113140–113142, 113203–113205 | 1×1 | 10/11 | 2713–2740,3872–3882 (Pirates' Hideout mine) · 2424,10185 |
| Light animica rock | 113017–113019, 130764–130766 | 1×1 | 10/11 | 2277–2280,3156–3163 (Lletya) · 3310–3315,2974–2978 |
| Dark animica rock | 113020–113022 | 1×1 | 10 | 5613–5619,2170–2175 (Anachronia) |
| Novite / Bathus / Marmaros / Kratonium / Fractite / Zephyrium / Argonite / Katagon / Gorgonite / Promethium rock | 130767–130769 / 130770–130772 / 130773–130775 / 130776–130778 / 130779–130781 / 130782–130784 / 130785–130787 / 130788–130790 / 130791–130793 / 130794–130796 and 130797–130826 (second set, 3 per metal in the same order) | 1×1 | 10/11 | Daemonheim peninsula 3391–3506, 3634–3773 (novite 3440,3641; promethium 3400,3756; bathus 3475,3665) |
| Clay rock | 113032–113034, 113092–113094, 113152–113154 | 1×1 | 10/11 | 3081–3083,3398–3400 · 2698–2700,9905–9908 |
| Soft clay rock | 112996–112997 | 1×1 | 10 | 2144–2147,3347–3350,1 (Ithell) |
| Silver rock | 113044–113046, 113104–113106, 113164–113166, 113215–113217 | 1×1 | 10/11 | 2904–2907,3346–3348 · 2601–2608,3224–3231 |
| Gold rock | 113059–113061, 113119–113121, 113182–113184, 113221–113223 | 1×1 | 10/11 | 2730–2735,3221–3225 · 2981,3238 |
| Sandstone rock | 112935–112937 | 1×1 | 10 | 3163–3180,2903–2915 (Desert quarry) |
| Granite rock | 112955–112957 | 1×1 | 10 | 3163–3173,2903–2919 |
| Mineral deposit | 112966 | 3×2 | 10/11 | 3152–3191,2741–2811 (Menaphos) |
| Limestone rock | 112893–112895 | 1×1 | 10/11 | 2321–2328,3264–3273 (Limestone mine, Arandar) |
| Common gem rock | 113035–113037, 113095–113097, 113155–113157 | 1×1 | 10/11 | 3295–3304,3310–3312 (Al Kharid) |
| Uncommon gem rock | 113047–113049, 113107–113109, 113167–113169 | 1×1 | 10 | 3296–3302,3314–3317 (Al Kharid) |
| Precious gem rock | 113062–113064, 113122–113124, 113185–113187 | 1×1 | 10/11 | 2822–2824,2998–3001 (Shilo) · 2827–2836,9385–9395 |
| Rare gem rock | 113074–113076, 113134–113136, 113197–113199 | 1×1 | 11 | 2358–2359,10323–10326,2 (Lunar Isle mine) |
| Prifddinas gem rock | 112998–112999 | 1×1 | 10 | 2237–2239,3318–3321,1 |
| Gem rock (generic `Gem rock`) | 112890–112892 | – | – | not placed in sweep |
| Concentrated coal deposit / gold deposit | 113009 / 113010 | 3×2 | 10 | LRC 3615–3690,5090–5125 / 3629–3677,5075–5160 |
| Seren stone | 113016 | 1×1 | 10 | 2219–2223,3300–3302,1 |
| Rune essence | 2491 (5×5, clip 2), 16684 (3×3, clip 0) | | 10 | 2891–2927,4812–4848 (essence mine) · 2336,10338,2 (Lunar) |
| Platinum rock | 133400–133405, 133412–133414 (wiki lists 133400–133402, 133412, 133414) | 1×1 | 10 | 2333–2337,3639–3646 · 3459–3461,3136–3140 |
| Porcelain clay rock | 133406–133408 | – | – | not placed in sweeps |
| Havensilver rock | 136445–136447 | – | – | not placed in sweeps (Havenhythe) |
| Shadow animica rock | 123215–123220 | – | – | not placed in sweeps |
| Meteorite | 134031–134033 (`Crashed star` 112899–112907, 131939–131940) | – | – | D&D spawns, not static |
| Blurite rock | 112896–112898 | 1×1 | 10/11 | 3050–3066,9564–9581 (quest) |
| Red sandstone / Crystal-flecked sandstone | 67969–67973 / 112696–112700 | – | – | Oo'glog / Prifddinas (daily) |
| Rubble (Lava Flow Mine) 112908–112910, 112971–112988; Crust 112989–112991 | – | – | – | Lava Flow Mine (quest) |

Object 224 "Rock" (current depleted stand-in) is an unrelated static object; no rock above has a transform or depleted variant. The 2491 essence rock (5×5) and 3×2 deposits fit the existing footprint limit (≤ 16).

### 3.2 Items (index 19; params 749/750 = skill/level requirement, 770/771 = use skill/level on ores; `mining-items-950.tsv`, `mining-gate-950.tsv`)
* Pickaxes (level from param 750, confirms wiki): 1265 (1), 21340 Dwarven army axe (1, options `Wield`/`Inspect`/`Destroy`, **no** `Add to tool belt`), 1267 (10), 45952 Iron +1 (10), 45467 Steel (20), 47063 Steel +1 (20), 45494 Mithril (30), 46288/46291 +1/+2 (30), 45521 Adamant (40), 45069/45072 +1/+2 (40), 45548 Rune (50), 46942/46945/46948 +1/+2/+3 (50), 14107/29662 Sacred clay and 14099/29654 Volatile clay (50; options `Gain xp`/`Wield`/`Revert`/`drop` — Stealing Creation reward), 13661 Inferno adze (no Mining param: 749=11 Firemaking 750=92, 770=8 Woodcutting 771=60), 46578 Orikalkum (60), 46581/46584/46587 +1/+2/+3 (60), 15259 Dragon (60), 20780–20786 Gilded bronze/iron/steel/adamant/mithril/rune/dragon (1/10/20/40/30/50/60; param 1097 names the base item), 46372 Necronium (70), 46374/46376/46378/46380 +1…+4, 32646 Crystal (70), 45154 Bane (80), 45156/45158/45160/45162 +1…+4, 29522 Imcando (80), 45642 Elder rune (90), 45644/45646/45648/45650/45652 +1…+5, 44834 Earth and song (90), 57391 Primal (100), 57393/57395/57397/57399/57401 +1…+5, 57195 Life and death (100), 21405 Clan pickaxe (1; `Wield`/`Discard`; battlefield-only). Augmented: 36537, 36539, 36541, 44835, 57196, 36547 (options `Wield`/`Check`/`Change type`/`Disassemble`). All slot 3, `Wield` option, unstackable, no cert/lend/bind templates, category 67 (adze/army axe 35). Obsolete 1269/1271/1273/1275: `Convert` only, slot −1.
* Ore boxes (`Fill, Empty, Inspect, View metal bank, drop`; category 4448; `usesOrdinaryOperations` = true; param 2645 = Smithing level, 2655 = previous box, 7801 = smithing progress, 1264/1265 = "Empty - ore"/"Empty - stone spirits"): 44779 bronze (1), 44781 iron (10), 44783 steel (20), 44785 mithril (30), 44787 adamant (40), 44789 rune (50), 44791 orikalkum (60), 44793 necronium (70), 44795 bane (80), 44797 elder rune (90), **57172 primal (100, previous 44797)**.
* Stone spirits (stackable; category 4449; `usesOrdinaryOperations` = true; param 7797 = rock-type index): 44799 copper(1), 44800 tin(2), 44801 iron(20), 44804 coal(30), 44802 silver(31), 44805 mithril(40), 44807 adamantite(50), 44806 luminite(51), 44803 gold(52), 44808 runite(60), 44809 orichalcite(70), 44810 drakolith(71), 44811 necrite(80), 44812 phasmatite(81), 44813 banite(90), 44814 light animica(100), 44815 dark animica(101), 57174 primal(139), 59209 platinum(140).
* Geodes (stackable; category 4450; `usesOrdinaryOperations` = true; options `Open, Open-all`; param 1264 = Open): 44816 sedimentary, 44817 igneous, 44818 metamorphic.
* Ores/products (all `usesOrdinaryOperations` = true): 434 clay, 1761 soft clay, 436/438/440/442/444/447/449/451/453, 44820, 44822, 44824, 44826, 44828, 21778, 44830, 44832, 57175…57193 (odd ids) primal ores (category 91), 59207 platinum, 58997 soft porcelain clay, 3211 limestone (`Craft`), 6971/6973/6975/6977 sandstone, 6979/6981/6983 granite, 1436 rune essence (**unstackable**), 7936 pure essence (unstackable, `Chisel`), 32262 corrupted ore (**stackable**), 21345 uncut lapis lazuli (`Craft`), 1625 opal, 1627 jade, 1629 red topaz, 1623 sapphire, 1621 emerald, 1619 ruby, 1617 diamond, 1631 dragonstone, 6571 onyx, 60295 havensilver ore. Item params carry no durability/hardness (params 7796/7800/8521 resolve to unrelated structs — struct probe); rock stats come from the wiki.
* Sequences (index 20, 1200 ms mining swing, held item named): 1265→32540, 21340→32556, 1267→32548, 45467→32552, 45494→32558, 45521→32562, 45548→32566, 14107→32580, 14099→32582, 29662→32584, 29654→32586, 15259→32588, 20780→32542, 20781→32550, 20782→32554, 20784→32560, 20783→32564, 20785→32568, 20786→32592, 29522→32594, 46578→32598, 46587 (+3)→32599, 46372→32602, 46380 (+4)→32603, 45154→32606, 45162 (+4)→32607, 45642→32610, 45652 (+5)→32611, 32646→32614, 44834→32618, 36537→32590, 36539→32616, 36541→32596, 44835→32620, 57391→36187, 57401 (+5)→36188, 57195→36191, 21405→32544. **No sequence names any intermediate +N item** (45952, 47063, 46288/46291, 45069/45072, 46942–46948, 46581/46584, 46374–46378, 45156–45160, 45644–45650, 57393–57399 — verified against `mining-sequences-950.tsv`); their family's base (+0) or top (+max) sequence names a different item id, so `Native950Mining.animation()`'s strict `heldItem == itemId` check must accept a family-member id for those rows. Inferno adze keeps 10222 (4390 ms, no 1200 ms family member).

### 3.3 Native packet capabilities relevant to the plan (`Native950PacketDispatcher`)
`sendGraphics` (line 783) and `sendObjectAnimation` (line 799) are **strict/unverified** (throw under `-Dvalthyron.native.verifyCache=true`, dropped otherwise); `sendHintIcon` (line 738) is a **no-op**; `sendGameMessage`/`sendMessage` are verified. `World.sendGraphics` does not exist (only `World.sendObjectAnimation`). Consequence: no per-player rock highlight or tile spot-animation is available for rockertunities; the only bounded marker is a chat message naming the rock's position.

---

## A. Inaccuracies (current native behaviour vs retail)

| # | Item / mechanic | Current value | Wiki value | Cache value | Wiki page | Severity |
|---|---|---|---|---|---|---|
| A1 | Damage-per-swing formula | `rand(tier/2..tier×1.5) + max(0,Mining−rockLvl)/4 + Str/20`, hardness as ratio `×max(0.10, tier/hardness)` | `Mining + floor(Str/10) + rand(pickMin..pickMax) + crit + min(pen−hardness,0)`; wiki examples Mining 30/Str 30: bronze on mithril 6–10, mithril pick on mithril 48–78 | – | Mining#Damage (mechanic) | high |
| A2 | Pickaxe damage / penetration | one "tier" number (1,10,…,90) used as both damage and penetration | per-pickaxe min/max/pen (§2.4) | levels confirmed by param 750 | Module:MiningPicks/Data | high |
| A3 | Inferno adze mining level / stats | 60 (tier 60) | 50, 28–78, pen 75 | no Mining param (749=11/750=92, 770=8/771=60) | Module:MiningPicks/Data, Pickaxes | medium |
| A4 | Pickaxe priority | best tier anywhere (backpack, weapon, belt) | Equipped > Tool belt > Inventory | – | Mining#Pickaxes | low |
| A5 | Critical chance | 10 %; core rocks 15 % at rockLvl+3, 20 % at rockLvl+8; non-core fixed 10 % | base 10 % → 15 % (59) → 20 % (85) for all rocks, plus rock-specific +5/+10 % at the §2.2 thresholds | – | Mining#Critical swing chance | medium |
| A6 | Double-ore chance thresholds | core: overLevel ≥ 2 → 5 %; 10 % only banite ≥ +6 / animica ≥ +8 | per rock (§2.2), e.g. copper 4/5, iron 13, coal 27, mithril 36, adamantite 49, runite 53, orichalcite 62, necrite 76, banite 82/86, animica 92/98 | – | Mining#Double ore chance | medium |
| A7 | XP multiplier, non-core rocks | clay 0.25, soft clay 0.25, silver 0.33, gold 0.30, sandstone 0.25, granite 0.31, gem rock 1.25 | clay 0.66, soft clay 0.66, silver 0.70, gold 0.74, sandstone 0.72, granite 0.74, common 0.66 / uncommon 0.70 / precious 0.74 / rare 0.80 gem | – | Mining#Rock XP Multipliers, rock pages | high |
| A8 | Durability, non-core rocks | clay 40, soft clay 40, silver 120, sandstone 120, granite 160, gem rock 80, Seren 1500 | clay 50, soft clay 75, silver 140, sandstone 150, granite 400, common 50 / uncommon 140 / precious 380 / rare 1300 / Prifddinas 1150, Seren 2000 | – | Mining#Miscellaneous rocks, rock pages, Seren stone | medium |
| A9 | Hardness, non-core rocks | 0 for silver, gold, sandstone, granite, gem rocks, LRC | silver 15, gold 50, sandstone 30 (mineral deposit 75), granite 50, uncommon 15, precious 50, rare/Prifddinas 140, conc. coal 140, conc. gold 180 (page) / 185 (Mining table) | – | same | medium |
| A10 | Gem rock level gate | 40 for common/uncommon/precious/rare gem rock | common 1, uncommon 20, rare 23, precious 25, Prifddinas 75 | objects 113035…, 113047…, 113074…, 113062…, 112998 | Common/Uncommon/Rare/Precious/Prifddinas gem rock | high (common gem rock is level-1 F2P content) |
| A11 | Gem rock yield | uniform 1/8 over opal…dragonstone for every gem rock; onyx 1/2500 at Prifddinas; no lapis lazuli | per-rock weighted tables with level unlocks (§2.3); no onyx on the Prifddinas table since 11 March 2019; lapis lazuli 21345 25 % on common | 21345 present | gem rock pages | high |
| A12 | Soft clay rock level / durability | 1 / 40 | 75 / 75 | 112996–112997 | Soft clay rock | medium |
| A13 | Depletion of clay/soft clay/silver/gold/sandstone/granite/gem rocks | deplete after 1..oreLife ores, replaced by object 224 "Rock" for 5–45 ticks | "Mining rocks do not deplete" | no transforms / depleted variant; 224 is unrelated scenery | Mining#Rocks | medium |
| A14 | Progress carry-over | only when re-clicking the identical object | kept when resuming the same **type** of rock (needed for rockertunities) | – | Mining#Damage (mechanic) | medium |
| A15 | XP scaling | ×1.25 donor "Master Miner" perk and ×1.10 damage perk applied on the native path | not retail; base XP must equal `damage × mult × 0.4` | – | Mining#Experience; brief rule | medium |
| A16 | Concentrated coal deposit level | 77 (`LRC_Coal_Ore`, unreachable natively) | 70 | 113009 | Concentrated coal deposit | low (until routed) |
| A17 | Legacy `MiningBase.PickaxeDefinitions` / `Pickaxe.java` levels | legacy only (92/80/70/90 for earth-and-song/bane/necronium/elder rune) | 90/80/70/90 | 750 = 90/80/70/90 | Pickaxes | none (legacy) |
| A18 | Sandstone/granite weight split | sandstone 1/4 each, granite 1/3 each | sandstone 1/4 each; granite 33/33/34 | – | Sandstone rock, Granite rock | low (granite 1/3 vs 34 % for 5 kg) |
| A19 | Stamina | matches wiki (unlock 15, milestones, Agility, −10, 1.0/0.9/0.2, refill on click) | – | – | Mining#Stamina | accurate |
| A20 | Critical bonus table, core-rock durability/hardness/XP multipliers, 4-tick cadence, 100 % cap, core rocks never deplete, stackable-safe give | match wiki | – | – | Mining | accurate |

---

## B. Missing content (framework can support)

Feasibility: **data** = rows on existing code paths; **code** = moderate new logic on existing surfaces; **system** = unbound UI / instancing / large subsystem. Priority: **high** = needed for a normal 1–99 progression, **medium**, **low**.

| # | What | Feasibility | Priority | Notes (ids, wiki page) |
|---|---|---|---|---|
| B1 | Retail damage formula with per-pickaxe min/max/penetration and subtractive hardness | code | high | replaces `rollMiningDamage`; Mining#Damage, Module:MiningPicks/Data |
| B2 | Rockertunities (spawn on same-type rock ≤ 6 tiles, per player, ×4/×5/×6 by level, avg-roll, 24–36 s cooldown, applies to the first swing on the chosen rock, crit inside the multiplier, concentrated coal always ×4) | code | high | server-side selection + chat message only: no highlight is possible (§3.3, C1). Mining#Rockertunities |
| B3 | Rock-specific critical thresholds and base 15 %/20 % at 59/85 (base applies to non-core rocks too) | data | high | Mining#Critical swing chance |
| B4 | Rock-specific double-ore thresholds | data | high | Mining#Double ore chance |
| B5 | Correct non-core rock stats: clay, soft clay, silver, gold, sandstone, mineral deposit, granite, limestone (new), gem rocks | data | high | §2.3 |
| B6 | Limestone rock (level 10, 150/5, 0.68 → 3211) | data | medium | objects 112893–112895 at 2321–2328,3264–3273 |
| B7 | Mineral deposit (level 50, 150/75, 0.76, sandstone split) | data | low | object 112966 (Menaphos, quest-gated area in retail; map present) |
| B8 | Gem rock families: common (1), uncommon (20), precious (25), rare (23), Prifddinas (75) with weighted, level-gated gem tables incl. lapis lazuli 21345 and weight redistribution for locked gems | data + code (gated weights) | high | objects §3.1; gem rock pages |
| B9 | Rune essence rock: 4 × 1436 at level 1, 4 × 7936 at ≥ 30, 50/0, 0.66 | data + code (quantity 4, item swap at 30, multi-item give via `Native950Skilling.giveItems`) | medium | object 2491 (essence mine 2891–2927,4812–4848) and 16684; needs an access route (retail: Aubury/Sedridor/Cromperty teleports — a `;;nxt essence` teleport is the bounded substitute) |
| B10 | Concentrated coal/gold deposits (70/80, 500/750, 140/180-or-185, 0.80/0.82, 5 ore, igneous geode from 70, ×4 rockertunity for coal only, non-core) | data | medium | 113009/113010 in LRC 3615–3690,5075–5160; `;;nxt lrc` teleport; the coal-deposit geode chance uses the coal thresholds (Template:Geode Chance footnote) |
| B11 | Seren stones (89, 2000/140, 1.2, stackable 32262, no stamina drain, no rockertunity) | data + code (stamina exemption, stackable output admission) | high for 89–99 (best retail XP band) | 113016 at 2219–2223,3300–3302 plane 1; retail requires Plague's End — expose without quest gate and say so |
| B12 | Primal rocks (10 names, level 100, 3000/275, 0.86, ores 57175…57193, thresholds 101/103/104/106/107/108/109) | data | medium (100–110 band) | objects 130767–130826 at Daemonheim peninsula; Primal ore box 57172 (Mining 102 capacity), primal stone spirit 57174, primal pickaxe 57391 (+1…+5), pickaxe of life and death 57195 |
| B13 | Platinum rock (104, 1900/275, 0.86 → 59207, platinum spirit 59209, fixed 100 in ore box) | data | low | 133400–133414 at 2333–2337,3639–3646 and 3459–3461,3136–3140 |
| B14 | Porcelain clay rock (102, 1800/275, 0.86 → 58997) | data | low | 133406–133408; no placed instance found in sweeps (report location before binding); "Enhanced" 0.88/qty 2 variant is a separate rock — leave out |
| B15 | Veins (coal/mithril/luminite/drakolith/phasmatite, Mining Guild resource dungeon 2767–2808,4576–4595) | code | low | placed shape **0** (wall); `Native950Scenery.isHarvestableShape` admits only 10/11 — add a mining-specific admission for shape 0 with wall-adjacent reach, same stats as the rock |
| B16 | Pickaxe table expansion: dwarven army axe 21340 (no tool belt); gilded 20780–20786; +N variants (45952, 47063, 46288, 46291, 45069, 45072, 46942, 46945, 46948, 46581, 46584, 46587, 46374, 46376, 46378, 46380, 45156, 45158, 45160, 45162, 45644, 45646, 45648, 45650, 45652, 57393…57401); sacred/volatile clay 14107/14099/29662/29654 (50; wield/mine only — their `Gain xp`/`Revert` options stay unported); imcando 29522 (80); orikalkum 46578 (60); primal 57391 (100); life and death 57195 (100). Clan pickaxe 21405 excluded (battlefield-only). | data + small code (family-sequence check) | high (orikalkum/imcando/+N are ordinary smithed progression) | §3.2 sequences |
| B17 | Augmented pickaxes 36537/36539/36541/44835/57196 (and 36547 adze) as tools with base stats | code | low | Invention-owned item data; only if `Native950Invention` exposes augmented weapon identity |
| B18 | Ore boxes natively: `Fill`/`Empty` (ore, stone spirits)/`Inspect` backpack options, autofill of mined ore before the backpack, shared contents, capacity levels incl. primal 102, silver/gold/platinum fixed 100, one usable box at a time | code (routing + persistence) | high (retail AFK loop) | `OreBox.java` logic reusable; `View metal bank` needs the Smithing metal bank (C3); persistence: see §D2.6 |
| B19 | Stone spirits: consume one matching spirit per ore gain (+1 ore, no XP); 5 for concentrated deposits; one per gain even on double ore; inventory stack before box stack; primal spirit shared | code | medium | items §3.2 |
| B20 | Geodes: per-rock chance table, sedimentary/igneous (+1 % metamorphic) on ore gain; `Open`/`Open-all` with the loot tables in §2.5 (metamorphic: strange rock + golden rock always, then a bounded subset of the 1/14 list — spirits, corrupted ore, uncut onyx/onyx dust, and only rows whose items exist as ordinary items; clue/effigy/dragon rows only if those systems exist natively) | code | medium | 44816/44817/44818 |
| B21 | Prospect option (option 4): message with rock name, level, durability, hardness, XP multiplier | code | low | all rock objects carry `Prospect` |
| B22 | Progress carry-over by rock type (not object identity) | code | medium | needed by B2 |
| B23 | `;;nxt` teleports for natural sites: `mining` (Varrock SE 3285,3365), `iron` (Varrock SW 3182,3370), `alkharid` (3300,3312 gem rocks/silver/gold), `quarry` (3170,2910 sandstone/granite), `shilo` (2823,2999), `limestone` (2325,3268), `lrc` (3650,5110), `essence` (2910,4830), `prif` (2220,3300,1 Seren/runite/adamant), `banite` (2725,3877), `necrite` (3028,3795), `orichalcite` (3015,3594), `animica` (2278,3160), `darkanimica` (5615,2172), `primal` (3440,3641), `lunar` (2358,10324,2), `guilddungeon` (2790,4590) | data | medium | coordinates from `mining-rock-map-950.tsv` |
| B24 | Dwarven army axe extras (fixed +3 XP per swing; lapis lazuli chance on copper/tin) | code | low | Dwarven army axe page states no rate for the lapis chance; implement only the +3 XP unless the rate is sourced |
| B25 | Ore box "Everything Is Oresome" +20 / +10 | system (achievements) | low | out of reach; keep 100/120 |
| B26 | Golem outfit / mining suit XP boosts already present; magic golem outfit +1 rockertunity tier | code | low | only after B2 |
| B27 | Item-catalog admission of the new outputs: stackable corrupted ore 32262, geodes, spirits, essence 1436/7936, limestone 3211, lapis 21345, primal ores, platinum 59207, porcelain clay 58997 (`Native950Mining.itemEntry` must stop refusing stackables for these and `checkNative`'s `itemEntry(oreId)` gate must accept them) | code | high (blocks B9, B11, B12, B19, B20) | `mining-gate-950.tsv`: all pass `usesOrdinaryOperations` |
| B28 | Repair the stale baseline fixture `Native950MiningAcceptance` line 125 ("No-pickaxe rock yielded ore"): the tool-less scenario must also empty the tool belt (`Native950Toolbelt`) before asserting no ore | test | high (required by the brief) | `baseline-acceptance-batch.json` exit 1 |
| B29 | Tool-belt hook for the expanded pickaxe table: `Native950Toolbelt.skillSupported` line 68 iterates `Native950Mining.PICKAXES`; the new table must keep that accessor (or the line changes to the new lookup) so belt admission and `Native950ToolbeltAcceptance` (`bestPickaxe(p).itemId == 1265`) keep working; augmented/army axe rows are not belt-addable (no cache option) | code | high | – |

---

## C. Out of reach (flag, do not build)

| What | Concrete blocker |
|---|---|
| C1 Rockertunity **visual** highlight | RS3 highlights the rock client-side (varbit/cs2-driven glow). `Native950PacketDispatcher.sendGraphics` and `sendObjectAnimation` are strict/unverified, `sendHintIcon` is a no-op, and no binding evidence exists in `resources/native950/ui-bindings-950.json` or `protocol-analysis/*`. Server-side selection + chat message ("A rockertunity has appeared on the <rock> to the <direction>") is the bounded substitute; the real glow needs cache evidence (spot-anim opcode or the rockertunity varbit) first. |
| C2 Prospect tooltip UI | retail shows a tooltip interface; unbound. Chat message substitute (B21). |
| C3 "View metal bank" / emptying ore box into the metal bank | no native metal bank surface exists (grep of `Native950*` finds none); Smithing's forge owns bars. Leave `View metal bank` unrouted (reject with a message); `Empty` returns items to the backpack. |
| C4 Salty/Alaea crablets (90/97, best 97–99 XP) | NPC "rocks" on Uncharted Isles: needs The Arc, Impressing the Locals, island instancing and daily caps. |
| C5 Corrupted-ore smelting, Ithell hour, Voice of Seren harmonised rocks, Trahaearn clan bonuses | Prifddinas clan-hour systems and quest gates (Plague's End). Seren stones themselves are in reach (B11). |
| C6 Shooting Stars, Lava Flow Mine, Red/crystal-flecked sandstone dailies, Meteorite (Stellar Born), Cabbage Facepunch, Stealing Creation (incl. sacred/volatile clay `Gain xp`/`Revert`), Barbarian Assault, Daeyalt, Blurite, Stone slab vein, Rubium, Elemental ore, Underworld/shadow animica rock, Havensilver (Havenhythe), Porcelain clay location, Solid crystal, Menaphos worker district | D&D/minigame/quest content or areas with no placed instance found (`mining-rock-map*.tsv`). |
| C7 Achievement capacity bonuses, Mining cape perk, Varrock armour, Honed/Furnace perks, juju potions (incl. stamina refill on spirit use), urns, scrimshaws, Rocky pet, Brooch of the Gods | Achievement, perk and consumable systems not present natively. |
| C8 Augmented tools (if `Native950Invention` cannot expose the augmented base item) | see B17. |
| C9 Rare gem rock at Lunar Isle (quest: Lunar Diplomacy) and Kal'gerion resource dungeon; precious gem rock in the Al Kharid resource dungeon (75 Dungeoneering) | map objects exist (2358,10324,2; 2827–2836,9385–9395) but the retail route is quest/dungeon gated; `;;nxt lunar` is the only bounded access. Shilo Village precious gem rocks (2822–2824,2998–3001) are the ordinary surface route. |
| C10 Clan pickaxe 21405 | Clan Citadel battlefield item (Clan pickaxe page); not a Gielinor training tool. |
| C11 Metamorphic geode rows needing other systems (starved ancient effigy, first-age coin, sealed clues, concentrated/enriched alloy bars, hydrix bolt tips, dragon equipment) | those systems/items are not native ordinary items here; the bounded subset in B20 is stated in the implementation report. |

---

## D. Prioritised implementation plan

### D1. New data files (owned by Mining; never edit other skills' files)
1. `resources/native950/mining-rocks-950.tsv` — one row per rock family: `key, cacheName(s) (lower-case, `|`-separated, veins included), level, durability, hardness, xpMultiplier, core(Y/N), outputSpec (itemId | GEMS:<gemKey> | ESSENCE), quantity, crit5, crit10, rock5, rock6, double5, double10, geode5, geode10, geode15, geodeType(S/I/-), staminaExempt(Y/N), rockertunity(Y/N)`. Rows: copper, tin, iron, coal, mithril, adamantite, luminite, runite, orichalcite, drakolith, necrite, phasmatite, banite, light animica, dark animica, 10 primal rocks, clay, soft clay, silver, gold, sandstone rock, mineral deposit, granite, limestone, common/uncommon/precious/rare/prifddinas gem rock, rune essence (two-level output), concentrated coal (rockertunity Y, fixed ×4), concentrated gold (hardness 180 per its page; record 185 alt in the file comment), seren stone, platinum, porcelain clay; vein names map to their rock. Values exactly as §2.2/§2.3.
2. `resources/native950/mining-gems-950.tsv` — `rockKey, itemId, weight, unlockLevel` (common: 21345/25/1, 1625/30/1, 1627/25/13, 1629/20/16; uncommon: 1623/50/20, 1621/30/27, 1619/20/34; precious: 1621/50/25, 1619/30/30, 1617/20/43; rare: 1621/10/23, 1619/45/29, 1617/35/38, 1631/10/55; prifddinas: 1623/220, 1621/230, 1619/240, 1617/190, 1631/116 all level 75; granite 6979/33, 6981/33, 6983/34; sandstone 6971/6973/6975/6977 25 each). Locked rows are dropped and the remaining weights renormalised.
3. `resources/native950/mining-pickaxes-950.tsv` — `itemId, name, level, min, max, penetration, sequenceId, familyBaseItem, toolbelt(Y/N)` for every row in B16 plus the current 13 (adze 50/28/78/75/10222). Family sequence map: +N rows point at the base item's 1200 ms sequence (bane +1…+3 → 32606, +4 → 32607; necronium +1…+3 → 32602, +4 → 32603; elder rune +1…+4 → 32610, +5 → 32611; primal +1…+4 → 36187, +5 → 36188; orikalkum +1/+2 → 32598, +3 → 32599; iron +1 → 32548; steel +1 → 32552; mithril +1/+2 → 32558; adamant +1/+2 → 32562; rune +1…+3 → 32566; gilded → their own 32542/32550/32554/32560/32564/32568/32592).
4. `resources/native950/mining-oreboxes-950.tsv` — `boxItem, smithingLevel, maxTierIndex, prevBox` (44779…44797, 57172) and `resources/native950/mining-orebox-items-950.tsv` — `itemId, tierIndex, capacityLevel, fixed100(Y/N)` for ores and spirits incl. 57175…57193 + 57174 (tier 10, level 102), 59207/59209 (tier 10, fixed 100), 442/44802 (tier 2 fixed), 444/44803 (tier 4 fixed).
5. `resources/native950/mining-geodes-950.tsv` — `geodeItem, rewardItem, minQty, maxQty, weight` (sedimentary /200 and igneous /100 rows from §2.5; metamorphic: the two always-rows plus the bounded 1/14 subset).
6. `resources/native950/mining-fourthpass-950.properties` — SHA-256 pins for every id in the tables above: items (index 19, shift 8), objects (16/8) for every rock id in §3.1 that a row references, sequences (20/7) per pickaxe row, generated by extending `tools/Native950MiningAuditProbe.java` (candidate values already in `reports/mining-audit-evidence/mining-pins-candidate.properties`). Verify at startup from a new `Native950MiningData.verifyCacheBindings()` (called from `Native950Mining` static init and one added line in `com/rs/tools/modern/Native950CachePreflight.java` next to the other `verifyCacheBindings()` calls, lines 25–48); keep `mining-assets-950.properties` untouched.

### D2. Code (files/classes to touch)
1. **New `Native950MiningData.java`**: loads the five TSVs and the pin file; exposes `rock(String cacheName)`, `pickaxe(int itemId)`, `gemTable(key)`, `oreBox(...)`, `geodeTable(...)`, `verifyCacheBindings()`. Pure lookups are unit-testable without the cache.
2. **`Native950Mining.java`**: `definition()` looks up the rock table by lower-case cache name (veins included) instead of the name switch, returning a rock row (keep a `RockDefinitions` shim only where `Mining` still needs the enum — prefer passing the row); admission extends to placed shape 0 for vein rows only (own check, do not widen `Native950Scenery.isHarvestableShape`); `PICKAXES` becomes the loaded table (keep the `PickaxeDef` type with added `min/max/penetration/familyBase/toolbelt` so `Native950Toolbelt.skillSupported` line 68 and `Native950ToolbeltAcceptance` keep compiling); `animation()` accepts `sequence.leftHandItem ∈ {itemId, familyBase, familyTop}`; `bestPickaxe` order Equipped > Tool belt > Inventory, highest usable within each group; `itemEntry()` admits the stackable outputs (spirits, geodes, corrupted ore) with `Drop`, and the ore-box/geode ids so equipment/catalog resolution stays consistent; add `prospect(player, rock)`.
3. **`Mining.java` native branch** (`checkNative`, `processNativeWithDelay`, `rollMiningDamage`): retail formula `Mining + floor(Str/10) + rand(min..max) + crit + min(pen−hard,0)`, ×stamina, ×4–×6 rockertunity with `floor(avg)` roll, `max(1, min(damage, durability))`; crit chance = base(10/15/20 at 59/85) + rock threshold (0 for non-core); double ore, geode roll, stone-spirit consumption and ore-box autofill on each ore gain; quantity 4 for essence (`giveItems`), 5 for concentrated deposits; stackable give for corrupted ore; stamina exemption for Seren stones (no yellow bar, no drain); no depletion for any rock (remove the object-224 path for native players; `validEmptyRock` no longer required); progress keyed by rock **key** (type) instead of object identity; remove `miningSuit`/`masterMinerperk` from the native XP line so `Skills.addXp(MINING, damage × mult × 0.4)` receives base XP; keep all cancellation/reach/full-backpack rules.
4. **New `Native950Rockertunities.java`**: per-player state in temporary attributes (`rockKey, targetObject (id/x/y/plane), cooldownUntilTick`); on the first swing on a core rock (and after cooldown while mining) pick a same-key rock ≤ 6 tiles that is not the current one (region object scan); message "A rockertunity has appeared: <rock name> to the <compass direction>"; when the player starts mining that object apply the multiplier to the first swing, clear, set cooldown 24–36 s (40–60 ticks); clear on rock-type change or when the player is > 6 tiles from the target. No visual (C1).
5. **`Native950Interactions.java`** (minimal): `skillOption` line 780 add `|| ("Prospect".equalsIgnoreCase(name) && Native950Mining.isRock(object))`; dispatch line 842 becomes `if (pendingSkillOption == 4) Native950Mining.prospect(player, object); else Native950Mining.start(player, object);`. In `backpack()` (line 1463) add, after the tool-belt branch, `if (Native950OreBox.handles(action.itemId(), itemOption)) { walking(); …; Native950OreBox.item(player, containers, action.slot(), action.itemId(), itemOption); observeInventory(); return; }` and the same for `Native950Geodes.handles` (`Open`, `Open-all`). `Empty` opens a two-option `Native950Dialogues` choice ("Empty - ore"/"Empty - stone spirits"); `View metal bank` rejects with a message (C3).
6. **New `Native950OreBox.java` / `Native950Geodes.java`**: wrap `OreBox.java` capacity logic (extended by the TSV: primal tier, platinum, capacity 102) and `Native950Skilling.exchange` for atomic fill/empty/open; `Open-all` interrupts the mining action (update history).
7. **`Native950DevelopmentCommands.java`**: add the `;;nxt` teleports of B23 (one `case` each in the switch after line 82; give a pickaxe only via existing `skilling`).
8. **`Native950SkillProgress.java`** — ore-box contents for native players (Persistence below): `decode` line 69 currently rejects `version > 4`; widen to `> 5`, `encode` line 58 writes `5`, and a block guarded by `version>=5` reads the ore-box map; `capture`/`restore` call `Native950OreBox.snapshot/restore`.
9. **`Native950MiningAcceptance.java`**: repair the stale fixture (B28) — empty the tool belt in the no-pickaxe scenario — and update the clay fixture to non-depletion; keep every other assertion.

### D3. Acceptance checks to add (`Native950MiningAcceptance` new fixtures or `Native950MiningFourthPassAcceptance`)
* Level/tool gates: common gem rock at level 1 with bronze (Al Kharid 3300,3312) yields lapis/opal only; jade appears ≥ 13; uncommon gem rock refused < 20; rare/precious/Prifddinas levels; limestone at 10; Seren stone refused < 89; primal refused < 100.
* Pickaxe rows: every row in `mining-pickaxes-950.tsv` has a verified item pin and a sequence whose held item is in its family; a +N variant animates; an equipped lower-tier pickaxe wins over a better backpack pickaxe; adze admitted at 50; dwarven army axe admitted at 1 from the backpack and refused by `Native950Toolbelt.add`.
* Formula: with Mining 30 / Strength 30 / mithril pickaxe on a mithril rock the per-swing damage is within 48–78 at full stamina (43–70 partial, 9–15 empty); bronze on mithril 6–10; crit adds the table bonus; a swing never exceeds durability; XP per swing equals `damage × 0.72 × 0.4` with no donor multiplier.
* Rockertunity: after the first swing a same-type rock ≤ 6 tiles is chosen and a message sent; clicking it applies ×4 (avg roll) once; cooldown 24–36 s; progress carries between two mithril rocks.
* Yield: clay/silver/gold/sandstone/granite/gem rocks never deplete (object never replaced); sandstone weight split; granite split; essence gives 4 (pure at 30); concentrated coal gives 5 and igneous geodes; Seren stone gives stackable corrupted ore with the stamina bar hidden and unchanged.
* Ore box: bronze box autofills copper/tin to 100 (120 at Mining 7), refuses iron; `Fill`/`Empty`/`Inspect`; two boxes refused; `View metal bank` rejected; save round-trip of contents (version 5 block) via `Native950PlayerBinder.capture`.
* Stone spirit: one 44801 consumed per iron ore gained, +1 ore, XP unchanged; 5 × 44804 on concentrated coal; primal spirit on any primal rock.
* Geode: forced roll yields 44816 on coal / 44817 on orichalcite; `Open` consumes one and gives a table item; `Open-all` stops the mining action; full backpack stops before consumption.
* Prospect: option 4 on copper prints level 1 / durability 40 / hardness 0 / 0.66 without starting the action.
* Regression: existing `Native950MiningAcceptance` fixtures (arrival, cancellation, gauges, iron refusal, repaired no-pickaxe, clay without depletion) and `Native950ToolbeltAcceptance` still pass.
* JUnit: table loading and pin verification (`Native950MiningDataTest`), formula (`Native950MiningFormulaTest`: wiki examples above, crit thresholds, double-ore/geode thresholds per rock), gem weight renormalisation, rockertunity multiplier levels, save block round-trip and bounds.

### D4. Order of work
1. Data files + pins + `Native950MiningData` loader + catalog admission (B1 prerequisites, B3–B5, B8, B16, B27, B29) and the stale-fixture repair (B28). 2. Formula/crit/double/geode/stone-spirit/no-depletion/progress-by-type in `Mining.java` (A1–A15, A18). 3. Ore box routing + persistence (B18). 4. Rockertunities (B2, B22). 5. Essence/concentrated/Seren/primal/limestone/platinum rows and teleports (B6–B13, B23). 6. Prospect, geode opening, veins, dwarven army axe (B15, B20, B21, B24). 7. Acceptance + JUnit + `reports/mining.md`.

### Persistence (proposed version-5 block, to be documented in `reports/mining.md` when built)
Appended at the END of `Native950SkillProgress.encode()` after the tool-belt list, read only when `version >= 5`: `unsigned short count` (≤ 64), then `count ×` (`int itemId`, `unsigned short amount`); `itemId` must be a row of `mining-orebox-items-950.tsv` and `amount ≤ 150`, otherwise the entry is skipped; duplicates keep the first. Versions 1–4 decode unchanged with an empty map. Source of truth in memory: `Player.oreBoxContents` (existing `OreBox` map), captured/restored through `Native950OreBox.snapshot/restore`.

---

## 6. Evidence and commands
* Wiki fetch: `s4_wiki mining "<Page>"` for every page in §2 (cached under `temp/skills4/wiki/mining/`).
* Probes: `s4_probe mining tools/Native950MiningAuditProbe.java com.rs.game.player.client.Native950MiningAuditProbe <cache> reports/mining-audit-evidence`, `… Native950MiningStructProbe`, `… Native950MiningRockMapProbe`, `s4_probe mining tools/Native950MiningGateProbe.java com.rs.game.player.client.Native950MiningGateProbe` (output saved to `reports/mining-audit-evidence/mining-gate-950.tsv`).
* Dump checks: every item/object id named in §3 was matched by id in `dumps/items.txt` / `dumps/objects.txt` (names as listed).
* Baseline: `temp/skills4/baseline-acceptance-batch.json` → `Native950MiningAcceptance` exit 1 (stale tool-less fixture, B28).
