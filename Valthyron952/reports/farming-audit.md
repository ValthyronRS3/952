# Farming — fourth-pass gap audit (950RevTest, skill id 19)

Worktree `temp/skills4/wt/farming`, branch `skill/farming`, baseline `c1c2df5`.
This stage produced **probes and reports only**; no gameplay code was changed.

Sources of truth used throughout:

* **Wiki (RS3)** — pages listed in §0.6. The single most authoritative table is the wiki's own
  `bucket('infobox_seed')` dataset (the data `Module:Farming yield calculator` reads), captured at
  `reports/farming-wiki-seedbucket.tsv` (147 seeds). Where the prose `Seeds` page disagrees with it,
  the bucket / per-seed `{{Infobox Seed}}` wins (§1.4).
* **950 cache** — `dumps/items.txt`, `dumps/objects.txt`, and probe output committed under `reports/`.
  Where the cache and wiki disagree on a number the cache stores, the cache is retail for r950 and
  both values are recorded.

---

## 0. Inventory of what exists today

### 0.1 Code

| File | Lines | Role |
|---|---|---|
| `game/com/rs/game/player/client/Native950Farming.java` | 118 | The entire live Farming implementation: crop table load, plot state, varbit publishing, rake / plant / compost / clear / harvest actions, `PatchAction` base class, `verifyCacheBindings()`. |
| `game/com/rs/game/player/client/Native950FarmingConstructionAssets.java` | 13 | SHA-256 pin store + TSV row reader, shared with Construction. Index/shift map: object 16/8, item 19/8, sequence 20/7, struct 22/5, **varp = index 2 archive 60**, **varbit = index 2 archive 69**. |
| `game/com/rs/game/player/FarmingManager.java` | 1405 | Original 910 implementation. **Dead** — its object entry point `FarmingManager.isFarming(WorldObject,Item,int)` has **no caller anywhere in `game/`, `content/` or `npc/`**, and `Native950Interactions` intercepts every patch object. Still referenced by `content/.../lunar/impl/{CurePlant,FertileSoil,RemoteFarm}.java`, `Woodcutting.java`, `Commands.java`, `HarmonyPillarManager.java`. Useful only as a reference table (§0.5). |
| `game/com/rs/game/player/client/Native950SkillProgress.java` | 88 | Owns the saved-plot bytes (§0.4). |
| `game/com/rs/game/player/client/Native950FarmingConstructionAcceptance.java` | 28 | Acceptance: every crop planted/harvested, compost ranks, cancellation, full backpack. |
| `game/com/rs/game/player/client/Native950FarmingRoutingAcceptance.java` | 176 | Acceptance: encrypted Rake / Use-seed / Harvest frames, varp publication, morph-id routing. |
| `tests/modern947/Native950FarmingStateTest.java` | 39 | JUnit: bounded harvest rolls, legacy flower saves, compost ranks, snapshot validation. |

Router hooks (all in `Native950Interactions.java`, four lines total):
`774` `accepts`, `827` `handle`, `1401` `acceptsItem → mode 5`, `1446` `use`, `1764` morph-id → base object.
`Native950Session.java:245` calls `Native950Farming.refresh(player)` every 10 ticks (6 s) and on rebuild.

### 0.2 Data

`resources/native950/farming-patches-950.tsv` — **19 rows**, `objectId \t familyType`:

| family type | patch object ids | count |
|---|---|---|
| 0 allotment | 8550 8551 8552 8553 8554 8555 8556 8557 | 8 |
| 2 hops | 8173 8174 8175 8176 | 4 |
| 3 flower | 7847 7848 7849 7850 | 4 |
| 6 herb | 8150 8151 8152 | 3 |

Note 8153 (Canifis herb patch) is **absent** although its three sibling herb patches are present.

`resources/native950/farming-crops-950.tsv` — **35 rows**,
`seed \t type \t level \t produce \t plantXp \t harvestXp \t growMinutes \t seedsNeeded \t varbitStart \t varbitStages`:

* allotment (7): potato 5318, onion 5319, cabbage 5324, tomato 5322, sweetcorn 5320, strawberry 5323, watermelon 5321
* herb (16): guam 5291 … torstol 5304, fellstalk 21621, wergali 14870
* flower (6): marigold 5096, rosemary 5097, nasturtium 5098, woad 5099, limpwurt 5100, butterfly 28265
* hops (7): barley 5305, hammerstone 5307, asgarnian 5308, jute 5306, yanillian 5309, krandorian 5310, wildblood 5311

`resources/native950/farming-construction-assets-950.properties` — 194 `item.*`, 240 `object.*`, 19 `varbit.*`,
5 `varp.*`, plus sequence/struct pins, shared with Construction. **Do not edit; add a new file (§5.6).**

### 0.3 Mechanics actually implemented today

| Mechanic | Current behaviour |
|---|---|
| Raking | Item 5341 or patch option while `!cleared`. One 2-tick action → 3 × Weeds (6055) and a flat **12 Farming XP**. No per-weed roll. |
| Planting | `Use seed on patch` or the `Native950ProductionMenu` choice list. Requires tool **5325** in backpack or toolbelt, level check, `seedsNeeded` seeds consumed atomically via `Native950Skilling.exchange`, animation 2291, 1-tick delay, then `plantXp`. |
| Growth | `Plot.plantedAt` wall-clock millis; `value(now) = start + floor(elapsed * stages / growMillis)`, clamped at `start+stages`. Continuous, **not** tied to 5-minute windows. Grows while logged out. |
| Harvest | Requires spade 952. Loop action, 2-tick period, one produce per iteration, `harvestXp` per produce, animation 2282 (herb) / 2292 (flower) / 830 (else). Stops on full backpack preserving `harvestRemaining`. |
| Harvest quantity | Rolled **once at planting time** and stored. `harvestLives(crop, level, lives, rng)`: `chance = min(75, 10 + clamp(level,1,120)/3 + (herb?5:0))` percent; loop `while(lives>0 && harvests<60){harvests++; if(rng(100) >= chance) lives--;}`. Base lives `3 + clamp(compost,0,3)`. Non-lives crops: flowers yield 1 (limpwurt 3), everything else 1. |
| Compost | Items 6032/6034/43966 → ranks 1/2/3; only upgrades, refuses downgrade/repeat; returns bucket 1925; grants **18 / 26 / 36** base XP; may be applied while growing without resetting the clock, adding the extra lives. |
| Clear | Spade 952 or option 3; drops the crop, keeps `cleared=true`. |
| Inspect | Options 2/4/5 → chat text only (no Guide interface). |
| Cancellation | `inReach` re-checked every tick: native player, not dead/locked/teleporting/walking, controller unchanged, not in combat (`Native950Thieving.underCombat`), plot unchanged (`same()`), tool still held. |
| Varbit publication | `refresh(Player)` recomputes every one of the 19 patch varbits, then `forceSendVar` for each changed (or all, on first login) of the 5 parent varps. |

### 0.4 Saved-plot format (must stay compatible)

`Native950SkillProgress.encode()` writes version **4**. The Farming block sits after
invention(128×int), archaeology(64×int), excavation(2×int), dungeonTokens(int), dungeonCompletions(int),
interrupted(byte), and is:

```
int    count                      (0 .. 256)
repeat count times:
  int  objectId                   (must be a key of farming-patches-950.tsv)
  int  x            (0 .. 16383)
  int  y            (0 .. 16383)
  int  plane        (0 .. 3)
  int  seedId       (0 = empty, else a key of farming-crops-950.tsv)
  long plantedAt    (epoch millis, >0 and < 4102444800000 when seeded)
  byte cleared      (0/1)
  int  compost      (0 .. 3)
  int  harvestRemaining (0 .. 60; 1..maximumYield() when seeded)
```

then research(byte), boonBits(short), familiar[0], familiar[1], toolbelt size(short)+ids.
`decode()` accepts versions 1–4. Validation is `Native950Farming.valid(Plot)`; duplicate `objectId`
keys are rejected; the map key is `Integer.toString(objectId)`, i.e. **one plot per patch object id**
(correct — every loc of a patch shares one varbit).

### 0.5 The 910 `FarmingManager` reference (not live)

Contains families ALLOTMENT/TREES/HOPS/FLOWERS/FRUIT_TREES/BUSHES/HERBS/COMPOST/MUSHROOMS/BELLADONNA,
`SpotInfo` (47 patch objects), `ProductInfo` (61 crops), disease odds `1/(7+1)` per cycle with
watered/compost/super/ultra bonuses, `HARVEST_AMOUNTS`, pruning/curing/check-health/watering handlers.
Its XP numbers are 910-era and several are wrong for r950 (e.g. ranarr plant 27, tree plant 300).
**Use it for shape, never for numbers.**

### 0.6 Wiki pages consulted (cached under `temp/skills4/wiki/farming/`)

`Farming`, `Farming/Level up table`, `Farming training`, `Farming/Patch locations`, `Seeds`,
`Module:SkillUtils/SeedData`, `Module:SkillUtils/HarvestBuffs`, `Module:Farming harvest chart`,
`Module:Farming yield calculator`, `infobox_seed` bucket query, `Allotment patch`, `Flower patch`,
`Herb patch`, `Herb patch (Wilderness)`, `Herb patch (Trollheim)`, `Hops patch`, `Bush patch`,
`Tree patch`, `Fruit tree patch`, `Cactus patch`, `Mushroom patch`, `Nightshade patch`,
`Calquat patch`, `Elder tree patch`, `Spirit tree patch`, `Money tree patch`, `Crystal tree patch`,
`Evil turnip patch`, `Jade vine patch`, `Vine patch`, `Compost`, `Supercompost`, `Ultracompost`,
`Compost bin`, `Weeds`, `Rake`, `Spade`, `Seed dibber`, `Secateurs`, `Magic secateurs`,
`Watering can`, `Plant pot`, `Plant pot (empty)`, `Plant cure`, `Scarecrow`, `Sapling`, `Seedling`,
`Growth stages`, `Tool leprechaun`, `Farmer`, `Gardener`, `G.A.G.`, `Elstan`, `Dantaera`, `Kragen`,
`Lyra`, `Crop farmer outfit`, `Master farmer outfit`, `Amulet of nature`, `Ring of whispers`,
`Juju farming potion`, `Gout tuber`, plus the individual `* seed` / `* (Farming)` pages.

---

## 1. Retail mechanics the wiki documents (reference for §2/§3)

### 1.1 Growth cycles — [Farming#Growth cycles](https://runescape.wiki/w/Farming)

Growth happens only inside **5-minute growth-stage windows** whose period is the crop's
`cycle_length` (5/10/20/40/80/160/320/640 minutes), all aligned to **midnight UTC**. A crop needs
`cycle` such windows. A player-side "growth tick" fires every 500 game ticks (5 min) and is **reset on
login / logout / world hop**; a crop advances on the first growth tick that lands in a window.
Weeds and seedlings grow on any growth tick (effective 5-minute cycle).

### 1.2 Harvest lives and the low/high pair — [Farming#Harvest lives](https://runescape.wiki/w/Farming)

Only **allotment, herb, hops and cave-nightshade** patches use harvest lives. Base 3 lives,
`+1 compost / +2 supercompost / +3 ultracompost`; herb plant-power multi-seed adds `+2/+5/+9/+12`
for 2/4/7/10 seeds. Every harvest action yields produce; it loses a life only when the roll misses:

```
level     = min(farmingLevel, 99)                       // >99 does NOT help
statRandom = floor(low  * (99 - level) / 98)
           + floor(high * (level - 1)  / 98)            // low/high already multiplied by modifiers
chanceToSave = (statRandom + 1) / 256
roll d256 in [0,255];  roll <= statRandom  =>  keep the life
```

Modifiers multiply low and high before the interpolation, floored: magic secateurs +10 %,
amulet of nature +5 % (allotments only), ring of whispers +3 %; crop/master farmer outfit instead
give a flat 5 %/10 % chance to preserve a life that would otherwise be lost.
The per-crop low/high pairs live in `Module:SkillUtils/SeedData` and are reproduced in
`reports/farming-wiki-seedbucket.tsv` columns `low`/`high`; e.g. potato 101/180, guam 25/80,
fellstalk 15/90, reed and godly grapevine 1/1.

### 1.3 Disease, cure and protection — [Farming#Disease](https://runescape.wiki/w/Farming)

Instead of advancing a stage, a crop may become diseased; it then cannot advance until cured and
still loses that cycle. A diseased crop left uncured dies on the next cycle (cache has explicit
`Dead <crop>` morphs with `Clear` / `Revive` options).

* Cure: **plant cure 6036** for herb/flower/allotment/hops/nightshade/cactus/mushroom/jade-vine/vine-herb;
  **secateurs 5329 (or magic 7409) "Prune"** for trees and bushes.
* Prevention: compost tiers, **watering** (allotment/flower/hops only, watering can 5331–5340, magic 18682),
  **payment to the G.A.G. gardener** (cactus, tree, fruit tree, bush, allotment, hops, spirit tree,
  jade vine, calquat, elder, vine herb, vine bush — *not* herb, *not* flower, *not* mushroom/nightshade),
  and **adjacent fully-grown flowers** for allotments.
* Flower protection table: marigold (2) → potato/onion/tomato; rosemary (11) → cabbage;
  scarecrow (23) → sweetcorn (birds); nasturtium (24) → watermelon; white lily (52) → all allotments;
  starbloom (100) → all allotments.
* Immune: evil turnip, Trollheim herb, poison ivy bush, harmony pillar, money tree; Canifis/City-of-Um
  mushroom and Wilderness herb and desert cacti after the relevant achievements; Pharm Ecology relic
  (81 Archaeology) makes all herb/vine-herb/mushroom patches immune.
* The wiki does **not** publish the numeric per-cycle disease probability.

### 1.4 Where the wiki disagrees with itself

The prose `Seeds` page is stale in places; `{{Infobox Seed}}` on each seed page (and therefore the
bucket) is current. Confirmed divergences: ranarr plant XP 27 (Seeds) vs **21.5** (infobox+bucket);
arbuck plant 185 vs **150**; asgarnian plant 10.9 vs **10.5**; starbloom plant 440 vs **463**;
wergali harvest 52.8 vs **51.5**; acorn check 467.3 vs **467.5**; mango/ciku/guarana/carambola
plant vs check transposed. Both extractions are committed
(`reports/farming-wiki-seeds.tsv`, `reports/farming-wiki-seedbucket.tsv`) — **use the bucket file**.

---

## 2. (A) Inaccuracies

Severity: **high** = wrong XP/level/quantity a player sees every action; **medium** = wrong timing or
tool identity; **low** = cosmetic or rounding.

| # | Item / method | Current value | Wiki value | Cache value | Wiki page | Severity |
|---|---|---|---|---|---|---|
| A1 | Planting tool | `5325` treated as the seed dibber (`plant()` `PatchAction(o,a,5325,2291,1)`; `acceptsItem` accepts 5325) | Seeds are planted with the **seed dibber 5343**; the **gardening trowel 5325** only fills plant pots and plants tree saplings | item 5325 name = `Gardening trowel`; item 5343 name = `Seed dibber` (`reports/farming-items-probe.txt`) | [Seed dibber](https://runescape.wiki/w/Seed_dibber), [Farming#Tool belt](https://runescape.wiki/w/Farming) | high |
| A2 | Ultracompost XP | `compostExperience(43966) = 36` | **34** | – | [Ultracompost](https://runescape.wiki/w/Ultracompost) (`skill1exp = 34`) | high |
| A3 | Ranarr plant XP | `27.0` | **21.5** | – | [Ranarr seed](https://runescape.wiki/w/Ranarr_seed) `plantXP = 21.5` | high |
| A4 | Asgarnian plant XP | `10.9` | **10.5** | – | [Asgarnian seed](https://runescape.wiki/w/Asgarnian_seed) | medium |
| A5 | Avantoe plant XP | `54.4` | **54.5** | – | [Avantoe seed](https://runescape.wiki/w/Avantoe_seed) | low |
| A6 | Wergali harvest XP | `52.8` | **51.5** (plant XP is 52.8) | – | [Wergali seed](https://runescape.wiki/w/Wergali_seed) | medium |
| A7 | Hops seeds per patch | `3` for every hops crop | **4** for barley, hammerstone, asgarnian, yanillian, krandorian, wildblood, grapevine, reed, godly grapevine; **3** only for jute | – | [Seeds#Hops](https://runescape.wiki/w/Seeds), bucket `seed_amount` | high |
| A8 | Wildblood growth time | `70` min over 8 varbit steps | **8 × 10 min = 80 min** | varbit band 38–46 has 8 growth steps, confirming cycle=8 | [Wildblood seed](https://runescape.wiki/w/Wildblood_seed) | medium |
| A9 | Flower yield | 1 produce (limpwurt special-cased to 3) | **3** produce for marigold, rosemary, nasturtium, woad, limpwurt, butterfly, starbloom (`yield_per_harvest = 3`, rising to 6/9/12 with flower-harvester ranks 35/55/65) | – | [Seeds#Flowers](https://runescape.wiki/w/Seeds) | high |
| A10 | Flower harvest XP granularity | limpwurt only: `harvestXp/3` per root (40 × 3); every other flower: full XP for 1 produce | The whole XP is granted **once** for the single harvest action that yields all flowers | – | [Farming#Harvest lives](https://runescape.wiki/w/Farming) (flowers have predetermined yields, one harvest action) | medium |
| A11 | Harvest-life save chance | `min(75, 10 + level/3 + (herb ? 5 : 0))` % — flat, level-only, family-only | `(floor(low·(99−L)/98) + floor(high·(L−1)/98) + 1) / 256` with per-crop low/high and `L = min(level,99)` | – | [Farming#Low/high pairs](https://runescape.wiki/w/Farming), [Module:SkillUtils/SeedData](https://runescape.wiki/w/Module:SkillUtils/SeedData) | high |
| A12 | Harvest quantity model | rolled once at **planting**, stored as `harvestRemaining` | rolled per harvest action, so a level gained mid-harvest or secateurs picked up mid-harvest changes later rolls | – | as A11 | medium |
| A13 | Growth timing | continuous: stage = `floor(elapsed·stages/growMillis)` from an arbitrary plant time | discrete 5-minute growth-stage windows aligned to midnight UTC, one advance per window, growth ticks reset on login/logout/hop | – | [Farming#Growth cycles](https://runescape.wiki/w/Farming) | medium |
| A14 | Raking | one action → 3 weeds + flat 12 XP | up to 3 successes, **4 XP per weed**, each success a level-dependent roll, failures repeat | patch varbit weed band is 3 discrete steps (`[0-2]` rake, `[3]` cleared) for every family | [Weeds](https://runescape.wiki/w/Weeds) | medium |
| A15 | Canifis herb patch missing | 8153 not in `farming-patches-950.tsv` although 8150/8151/8152 are | Canifis has a herb patch | object 8153 loaded, varbit 127, varp 23 bits 24–31, 3 locs at 3605,3529 | [Farming/Patch locations](https://runescape.wiki/w/Farming/Patch_locations) | high |
| A16 | `acceptsItem` whitelist | seeds, 5341 rake, 5325, 952 spade, 6032/6034/43966 compost | must also accept seed dibber 5343, plant cure 6036, secateurs 5329 / magic secateurs 7409, watering cans 5331–5340 + magic 18682, scarecrow 6059, saplings, plant pots | all ids present and named in the cache (`reports/farming-items-probe.txt`) | [Farming#Equipment](https://runescape.wiki/w/Farming) | medium |
| A17 | Compost applicability | refused once the crop is fully grown | compost may be applied to an empty, weeded patch **before or after** planting; it is meaningless once harvesting starts but that is not a stated rule | – | [Compost](https://runescape.wiki/w/Compost) | low |
| A18 | Inspect/Guide options | options 2/4/5 all print the same chat line | option 2 is `Inspect`, option 4 is `Guide` (the Farming guide interface), option 5 is `Configure` on herb patches only | base morph options decoded in `reports/patch-morphs-compact.txt` (e.g. 8150 value 3 = `[null, Inspect, null, Guide, Configure]`) | [Farming](https://runescape.wiki/w/Farming) | low |
| A19 | Harvest animations | 2282 herb, 2292 flower, 830 everything else | per-family: 2282 herb pick, 2292 flower pick, 2280 fruit pick, 2281 bush pick, 2286 magic-secateurs pick, 830 spade | sequences exist in cache (`FarmingManager` constants are 910-verified ids) | [Farming](https://runescape.wiki/w/Farming) | low |
| A20 | Max harvest bound | `MAX_HARVEST = 60` hard cap, and `maximumYield()=3` for non-lives crops | yield above the minimum is theoretically unbounded; non-lives crops are bounded by `max_harvest_action × yield_per_harvest` (e.g. bush 4, fruit tree 6, calquat 6, cactus 3, mushroom 6/9) | – | [Farming#Harvest lives](https://runescape.wiki/w/Farming) | low |

Values verified as **correct** today (do not "fix"): potato/onion/cabbage/tomato/sweetcorn/strawberry/
watermelon levels, XP and 40/40/40/40/60/60/80-minute times; all other herb levels and XP; every
flower plant XP and harvest XP; barley/hammerstone/jute/yanillian/krandorian levels, XP and times;
compost 18 and supercompost 26 XP; base lives 3 + 1/2/3 per compost tier; the allotment/hops/herb
choice of lives-based yield; rake weed count 3 and total 12 XP; every `varbitStart`/`varbitStages`
pair in `farming-crops-950.tsv` (each was re-checked against the decoded morph bands in
`reports/patch-morphs-compact.txt`).

---

## 3. (B) Missing content

Feasibility: **data** = new rows on the existing code paths; **code** = moderate new logic on
existing surfaces; **system** = needs an unbound interface, instancing or a large subsystem.
Priority: **high** = needed for a normal 1-99 progression, then medium, low.

### 3.1 Missing crops in families that already work

All ids below were confirmed present and named in the 950 cache
(`reports/farming-items-probe.txt`, `dumps/items.txt`) and every varbit band was decoded from
`reports/patch-morphs-compact.txt`.

| Crop | Seed | Lvl | Produce | Cycles | Varbit band (patch) | Feas. | Prio |
|---|---|---|---|---|---|---|---|
| Gout tuber (herb) | 6311 | 29 | Goutweed 3261 | 4 × 20 | 192–195 growing, 196–197 `Pick`, 198–200 diseased, 201–203 dead (8150) | data | high |
| Spirit weed (herb) | 12176 | 36 | Grimy spirit weed 12174 | 4 × 20 | 204–207 growing, 208–210 `Pick`, 211–213 diseased (8150) | data | high |
| Arbuck (herb) | 48201 | 77 | Grimy arbuck 48243 | 4 × 20 | 179–182 growing, 183–185 `Pick`, 186–188 diseased (8150) | data | high |
| Bloodweed (herb) | 37952 | 57 | Grimy bloodweed 37975 | 4 × 20 | Wilderness patch 104327 only | data | medium |
| Wendlewick (hops) | 60670 | 11 | Wendlewick hops 60664 | 5 × 10 | watered 139 then 125–128, unwatered 132 then 181–184, ready 253–255, diseased 200–203 (8173) | data | medium |
| Grapevine (hops) | 58882 | 49 | Grapes 1987 | 4 × 20 | watered 67 then 110–112, unwatered 131 then 174–176, ready 217–220, diseased 117–119 (8173) | data | medium |
| Reed (hops) | 28263 | 78 | Toad egg sac 28312 / swamp tar / green salamander | 4 × 20 | watered 66 then 80–82, unwatered 130 then 144–146, ready 208–210, dead 163–165 (8173) | data+code | medium |
| Godly grapevine (hops) | 28264 | 95 | Grapes of Guthix 28309 / Saradomin 28310 / Zamorak 28308 | 4 × 20 | watered 65 then 72–74, unwatered 129 then 136–138, ready 189–196, diseased 89–91, dead 153–155 (8173) | data+code | low |
| Snape grass (allotment) | 28262 | 80 | Snape grass 231 | 5 × 40 | watered 65 then 145–148, unwatered 129, ready 81–83, diseased 168–171 (8550) | data | high |
| Sunchoke (allotment) | 28261 | 87 | XP only (`crop = Experience`) | 5 × 40 | watered 66 then 152–155, unwatered 130, ready 88, diseased 177–180 (8550) | data+code | medium |
| Fly trap (allotment) | 28260 | 93 | XP only | 5 × 40 | watered 64 then 138–141, unwatered 128 then 202–205, ready 74, diseased 159–162 (8550) | data+code | medium |
| White lily (flower) | 14589 | 52 | Ashes 592 | 4 × 40 | 37–40 growing (no `Water` option — lilies cannot be watered), 41 `Pick` (7847) | data | high |
| Starbloom (flower) | 58976 | 100 | Starbloom flower 58971 | 4 × 5 | 47–50 growing, 51 `Pick` (7847) | data | medium |
| Scarecrow (flower patch) | 6059 | 23 | protects sweetcorn from birds | placed, not grown | 33–35 `Rake`, 36 placed (7847) | code | medium |

### 3.2 Missing patch families (no code path at all)

Each row is one new `familyType` in `farming-patches-950.tsv` plus crop rows. Every patch object,
its varbit and its parent varp were verified in the 950 cache (`reports/patch-scan.txt`) and every
world location exists (`reports/world-scan.txt`).

| Family | Patch objects (verified) | Mechanics it needs | Feas. | Prio |
|---|---|---|---|---|
| **Tree** | 8388 Taverley `2884,3462`, 8389 Falador `3003,3372`, 8390 Varrock `3228,3458`, 8391 Lumbridge `3192,3230`, 19147 Gnome Stronghold `2435,3414`, 93288 Prifddinas `2234,3300` p1, 125581 `3355,3544`, 136781 `3500,1410` | plant-pot → seedling → watered seedling → sapling chain; plant sapling with the **trowel**; **check-health** stage (one large XP award); chop-down → stump → `Clear` with spade; disease cured by **pruning with secateurs**; gardener payment | code | high |
| **Fruit tree** | 7962 Gnome Stronghold `2475,3445`, 7963 Tree Gnome Village `2489,3179`, 7964 Brimhaven `2764,3212`, 7965 Catherby `2860,3433`, 28919 Lletya `2345,3162`, 94323 Prifddinas `2218,3435` p1, 56667 `2946,2912`, 136764 `3501,1416` | as trees, plus 6 pickable fruits that **regrow every 40 min** (`regrow=40`), `Pick-<fruit>` option | code | high |
| **Bush** | 7577 Champions' Guild `3181,3357`, 7578 Rimmington `2941,3257`, 7579 Etceteria `2591,3863`, 7580 South Ardougne `2617,3225`, 93285 Prifddinas `2246,3387` p1 | check-health, 4 `Pick from` harvests regrowing every 20 min, prune to cure | code | high |
| **Cactus** | 7771 Al Kharid `3315,3202`, 109546 Menaphos `3172,2762`, 114470 `5469,2557`, 122609 Het's Oasis `3343,3205` | check-health, 3 picks regrowing every 20 min, plant cure | code | medium |
| **Mushroom** | 8337 Canifis `3451,3472`, 52703 `2479,4184`, 95074 `2226,3131`, 127259 City of Um `1165,1785` p1 | 6/9 picks, no gardener protection, plant cure | code | medium |
| **Belladonna / nightshade** | 7572 Draynor Manor `3085,3354` | lives-based (`harvest_life = 3`, low 120 / high 180), plant cure, no protection | data | medium |
| **Calquat** | 7807 Tai Bwo Wannai `2795,3100` | check-health, 6 fruit picks regrowing every 40 min, prune | code | medium |
| **Potato patch (F2P)** | 66572 Taverley `2890,3468` | potato-only allotment variant, 11 morphs | data | low |
| **Elder tree** | 93367 Prifddinas `2270,3387` p1 | tree family, 12 × 320 min, seed 31437 / sapling 32294 | code | low |
| **Spirit tree** | 8338 Port Sarim `3059,3257`, 8382 Etceteria `2612,3857`, 8383 Brimhaven `2801,3202`, 114572 `2270,3387`-area | tree family, 12 × 320 min, seed 5317 / sapling 5375; a grown spirit tree is a transport node (out of scope) | code | low |
| **Money tree** | 114528 Ardougne `2663,3357` | 4 × 640 min, level 119, disease-immune | code | low |
| **Crystal tree** | 92722 Prifddinas `2218,3349` p1 | 1 cycle, level 94, quest-gated | system | low |
| **Evil turnip** | 23760 Draynor Manor `3085,3367` | quest content, disease-immune | system | low |
| **Jade vine** | 27197 Ardougne `2629,3314` | quest content, own tending minigame | system | low |
| **Vine flower / herb / bush** | 56685 / 56682, 56683 / 56562 | Herblore Habitat, needs juju potions and the Habitat subsystem | system | low |
| **Kelda hops** | 8877 | quest content | system | low |
| **Wilderness / special herb** | 104327 (Wilderness), 18816 (Trollheim), 12230 (Varrock est.), 41339, 136765, 136763, 134120, 136786, 136787, 21950 | extra herb/flower/allotment locations, ordinary mechanics | data | medium |

### 3.3 Missing mechanics

| Mechanic | What retail does | Feas. | Prio |
|---|---|---|---|
| **Disease + death** | roll instead of a stage advance; diseased morph blocks growth; uncured → dead morph with `Clear`/`Revive` | code | high |
| **Plant cure 6036** | cures herb/flower/allotment/hops/nightshade/cactus/mushroom | code | high |
| **Secateurs pruning 5329 / 7409** | cures diseased trees and bushes | code | high |
| **Watering 5331–5340, 18682** | allotment/flower/hops only; suppresses disease for one cycle; watered morph band is `+64` in the allotment/hops/flower varbits | code | high |
| **Check-health stage** | trees, fruit trees, bushes, cacti, calquat: a single `Check-health` action grants the big XP (e.g. acorn 467.5, magic seed 13768.3, palm 10150.1, calquat 12096) | code | high |
| **Gardener protection payments** | pay the G.A.G. NPC produce per plant (payments in `reports/farming-wiki-seedbucket.tsv` `protections`); NPCs Elstan 2323, Dantaera 2324, Kragen 2325, Lyra 2326, Garth 2330, Ellena 2331, Vasquen 2333, Rhonen 2334, Dreven 2335, Taria 2336, Rhazien 2337, Alain 2339, Heskel 2340, Treznor 2341, Fayeth 2342, Bolongo 2343, Gileth 2344 — all present (`reports/defs.txt`) | code | high |
| **Flower adjacency protection** | fully grown marigold/rosemary/nasturtium/lily/starbloom in the flower patch beside an allotment blocks that allotment's disease; scarecrow blocks sweetcorn birds | code | medium |
| **Seed dibber as the planting tool** | see A1 | data | high |
| **Plant pot chain** | empty pot 5350 → trowel on patch → pot of soil 5354/5356 → tree seed → seedling (5358–5363, 5480–5487, 48693/48695/48697) → watering can → watered seedling (5364–5369, 5488–5495) → sapling (5370–5375, 5496–5503, 48705/48707/48709) after a growth tick; the cache stores the whole recipe chain under production category **21** (param 2640=21, level 2645, tool 2650=5325, input 2656, XP 2697=10 → 1.0 XP) — see `reports/farming-items-probe.txt` SAPLINGS section | code | high |
| **Tool leprechaun** | NPCs 3021/3121/4965 (`Exchange`, `Note produce`, `Compost`) — tool storage, produce noting, compost sale | system | medium |
| **Compost bins** | 7836–7839, 66577; rot weeds/produce into compost/supercompost over ~1 h | code | medium |
| **Magic secateurs 7409** | +10 % to low and high; works from backpack, equipment or toolbelt | code | medium |
| **Amulet of nature / ring of whispers** | +5 % (allotments) / +3 % to low and high | code | low |
| **Crop / master farmer outfit** | flat 5 %/10 % chance to preserve a life; master outfit auto-waters | code | low |
| **Flower harvester ranks** | flower yield 3→6→9→12 at Farming 35/55/65 | data | medium |
| **Plant power (multi-seed herbs)** | plant 2/4/7/10 herb seeds for +2/+5/+9/+12 lives; herb patch base morph already exposes a `Configure` option (value 3 of varbit 124) | code | low |
| **Regrowth** | bushes/fruit trees/cacti/calquat refill their picks every `regrow` minutes (5/20/40/80) | code | high (with §3.2) |
| **Level-dependent rake roll** | see A14 | code | low |
| **`;;nxt farming` teleport** | no Farming destination in `Native950DevelopmentCommands` | code | medium |

---

## 4. (C) Out of reach, with the concrete blocker

| Item | Blocker |
|---|---|
| Farming **Guide** interface (patch option 4) and the herb-patch **Configure** interface (option 5) | No component binding in `resources/native950/ui-bindings-950.json` and no evidence in `protocol-analysis/*`. Expose the same information through `Native950ProductionMenu.openChoices` / chat until a binding is proven from cache scripts. |
| Exact per-cycle **disease probability** | Not published by the wiki and not stored in the cache. Any number is an approximation; the 910 value (1/8 per cycle, improved by watering/compost) is the only precedent. **Must be declared as a local approximation in the implementation report.** |
| **Player-owned farm** (Manor Farm, Anachronia Dinosaur Farm), animal breeding, `Disease` (animal) | Whole subsystem: pens, animal state machine, Granny Potterington shop, farmers' market. Not a patch mechanic. |
| **Herblore Habitat** vine patches (56562, 56682, 56683, 56685) | Requires juju farming potions, the Habitat region controller and Hunter integration. |
| **Crystal tree (92722)**, **jade vine (27197)**, **evil turnip (23760)**, **Kelda hops (8877)**, **white/red/pink rose, delphinium, snowdrop, vine (9174/9175/9176/9232/9209)** | Quest-locked content with bespoke per-quest handlers; no quest engine for them in this port. |
| **Spirit tree transport network** | A grown spirit tree is a teleport node needing the transport interface; grow/check-health alone is buildable, the network is not. |
| **Seedicide, Rapid Growth, Fertile Soil, Cure Plant, Remote Farm, patch bombs, growth potions** | Need the spellbook / Invention-device / consumable-effect surfaces, none of which are bound for Native950. |
| **Vinesweeper, Livid Farm, Giant Oyster, beehives, supply runs** | Separate minigames. |
| **Farming contracts** (`content/.../skillingcontracts/impl/FarmingContractList.java`) | Needs the contract interface and NPC dialogue tree; the 910 list is present but unrouted. |
| **Wishing well bush (level 96)** | No `Wishing well fruit` item in `dumps/items.txt`; content postdates this cache. |
| **Levels above 120 / elite outfits, Brains pet** | Out of scope for ordinary 1-99 training. |

---

## 5. (D) Prioritised implementation plan

### 5.1 Step 1 — correct what exists (all of §2)

**Files:** `resources/native950/farming-crops-950.tsv`, `farming-patches-950.tsv`,
`game/com/rs/game/player/client/Native950Farming.java`.

1. Change the planting tool from 5325 to **5343** in `plant()` and add 5343 to `acceptsItem`
   (A1). Keep 5325 accepted only for the plant-pot / sapling path added in step 3.
2. `compostExperience(43966)` → **34** (A2).
3. Fix crop XP: ranarr `27.0 → 21.5`, asgarnian `10.9 → 10.5`, avantoe `54.4 → 54.5`,
   wergali harvest `52.8 → 51.5` (A3–A6).
4. Add a per-crop **seed amount** correction: hops = 4 seeds except jute = 3 (A7).
   The `seeds` column already exists in the TSV — only the values change.
5. Wildblood `growMinutes 70 → 80` (A8).
6. Flower yield: give every flower `yield_per_harvest = 3` and grant the harvest XP **once**
   for the whole pick (A9, A10). This makes limpwurt's special case disappear; keep
   `maximumYield()` accepting the old saved value 3 so existing saves still validate.
7. Add `8153	6` to `farming-patches-950.tsv` (A15) and pin object 8153 + varbit 127 (§5.6). Its
   parent `varp.23` is **already pinned**, so only two new lines are needed:
   `object.8153=cd5112df0d510347fe525ce198bff1ef9aca10fc35a3729f01288480cb60fbd6`,
   `varbit.127=ea5999570ded15c9c2bd9d83d4ef879035971bb07a35c361bf41e70f5c7f9ac2`.
   Note `item.5343` (seed dibber) is **already pinned** too, so A1 is a pure code change;
   `item.5329`, `item.7409`, `item.6036` and `item.6059` are **not** pinned and must be added.
8. Replace `harvestLives` with the retail formula (A11):

   ```java
   static int statRandom(int low, int high, int level) {
       int l = Math.max(1, Math.min(99, level));
       return (int)(((long) low * (99 - l)) / 98) + (int)(((long) high * (l - 1)) / 98);
   }
   // chanceToSave numerator, out of 256
   ```
   `low`/`high` become two new columns on the crop row (values in
   `reports/farming-wiki-seedbucket.tsv`). Apply magic-secateurs +10 % by flooring
   `low`/`high` before the interpolation. Keep the existing "roll once at planting" model
   (A12) — it is the only model compatible with the saved-plot format — but document it.
9. Raking: award **4 XP per weed** over three 2-tick iterations instead of a flat 12, so the total
   is unchanged but the granularity matches (A14). Optional: add the level-dependent success roll.

*Acceptance to add:* a `Native950FarmingFourthPassAcceptance` case per changed row asserting the
new XP, seed count and growth minutes, plus a JUnit `statRandom` table test pinned to the worked
example on the wiki (potato, level 50 → 140; level 99 → 180; guam level 99 → 80).

### 5.2 Step 2 — fill in the existing families (§3.1)

**Files:** `farming-crops-950.tsv` (14 new rows), a new
`resources/native950/farming-fourthpass-950.properties` for the new pins.

Add gout tuber, spirit weed, arbuck, bloodweed, wendlewick, grapevine, reed, godly grapevine,
snape grass, sunchoke, fly trap, white lily, starbloom, and the scarecrow placement.
Sunchoke / fly trap / prickly pear / barberry have `crop = Experience`: the harvest action grants XP
and no item — add a sentinel `produce = 0` meaning "XP only" in `Native950Farming.harvest`.
Reed and godly grapevine have a produce **table** — add an optional `produceAlternatives` column.

Add the extra patch locations from §3.2's last row as new rows of `farming-patches-950.tsv`
(12230, 18816, 41339, 104327, 21950, 66572, 134120, 136763, 136765, 136786, 136787).

### 5.3 Step 3 — new families and the mechanics they need (§3.2, §3.3)

New class **`Native950FarmingPatches.java`** (owned by this skill, one-line hooks only) holding:

* a `Family` enum with `usesLives`, `hasCheckHealth`, `canWater`, `cureItem`
  (plant cure vs secateurs), `gardenerProtects`, `maxPicks`, `regrowMinutes`;
* the varbit band table per family (already decoded in `reports/patch-morphs-compact.txt`) —
  emit it as a new TSV `resources/native950/farming-stages-950.tsv` with
  `patchFamily \t seed \t healthyStart \t growthSteps \t readyValue \t wateredOffset \t diseasedStart \t deadStart \t checkValue \t stumpValue`;
* the plant-pot → seedling → watered seedling → sapling chain, read from the cache's
  production category 21 params rather than hand-written (`2645` level, `2650` tool,
  `2656` input, `2697` XP×10; decoded rows already in `reports/farming-items-probe.txt`).

Order of work, by training value:

1. **Trees** (15/30/45/60/75) and the plant-pot chain — the backbone of 15-99 tree runs.
2. **Fruit trees** (27–68) with regrowth.
3. **Bushes** (10–70) with regrowth.
4. **Disease / cure / watering / gardener payment** — shared by everything above.
5. **Cactus, mushroom, calquat, belladonna**.
6. **Elder, spirit, money tree** (low priority, same tree code path).

### 5.4 Step 4 — supporting surfaces

* `Native950Interactions`: no new hook needed — `isPatch`/`accepts`/`handle`/`acceptsItem`/`use`
  already cover every option and item-on-object; only the whitelists inside `Native950Farming`
  change (A16).
* `Native950DevelopmentCommands`: add `case "farming":` moving to the Falador hub
  `3052,3313` (allotments 8550/8551, flower 7847 at `3054,3307`, herb 8150 at `3058,3311`,
  compost bin 7836) and supply rake 5341, dibber 5343, spade 952, trowel 5325, secateurs 5329,
  watering can 5340 and a handful of seeds; extend the help line. Consider `;;nxt trees`
  → `2884,3462` (tree 8388) and `;;nxt fruit` → `2475,3445` (fruit tree 7962).
* Gardener dialogue: reuse `Native950Dialogues`; the "Pay" NPC option already exists on every
  farmer NPC (`reports/defs.txt`), so `Native950Interactions.npcSkill` can route option 1/4 to a
  payment handler. No new interface needed.
* Guide / Configure options stay as chat text (§4).

### 5.5 Saved-plot compatibility strategy

The existing 9-field plot record **must keep its exact byte layout** and keep decoding under
versions 1–4. Extend as follows:

* Keep `objectId, x, y, plane, seedId, plantedAt, cleared, compost, harvestRemaining` unchanged and
  in the same order. New patch families and crops only add legal values to `objectId`/`seedId`,
  which `valid(Plot)` already gates through the TSVs — old saves stay valid.
* New per-plot state (disease flag, watered flag, dead flag, picks remaining, last regrow time,
  protection paid, check-health done) goes into **one new `int flags` + one new `long nextRegrowAt`
  appended at the END of each plot record**, written only when `version >= 5`, and read as
  `flags = 0, nextRegrowAt = 0` for versions 1–4. Bit layout to document in the implementation report:

  ```
  bit 0    diseased
  bit 1    dead
  bit 2    watered (this cycle)
  bit 3    protected (gardener paid)
  bit 4    checkHealthDone
  bits 5-11  picksRemaining (0..63)
  bits 12-15 reserved (0)
  ```
* Bump the header `out.writeInt(4)` → `5` and widen `decode`'s guard to `version<1||version>5`,
  keeping every existing field read in place. Per the shared-file rule, add the new bytes as a
  clearly delimited block and describe them under a "Persistence" heading in `reports/farming.md`;
  the merge step consolidates all version-5 additions.
* `MAX_PLOTS` stays 256; raise nothing else. `MAX_HARVEST` 60 stays the cap for lives crops and the
  `valid()` upper bound for `harvestRemaining`; `picksRemaining` is bounded separately at 63.
* `Native950FarmingStateTest` must gain a round-trip test proving a version-4 byte array still
  decodes and that a version-5 array with flags set round-trips.

### 5.6 Pins

Create **`resources/native950/farming-fourthpass-950.properties`** (never edit
`farming-construction-assets-950.properties`, which Construction shares). Pin, with the SHA-256 of
the raw definition bytes:

* every new **item**: seeds 6311 12176 37952 48201 60670 58882 28263 28264 28262 28261 28260 14589
  58976 5101–5106 28266 48716 48717 48718 5312–5316 31437 5283–5289 48767 48768 48769 5280 28258
  28259 48763 48764 5282 21620 48765 48766 5281 5290 5317 48770; saplings/seedlings 5350 5354 5356
  5358–5375 5480–5503 32294 48693 48695 48697 48705 48707 48709; produce 3261 12174 37975 48243
  60664 1987 28312 28308 28309 28310 231 592 58971 1951 753 2126 247 239 6018 48578 48580 48582
  6043 6045 6047 6049 6051 5933 29556 1521 1519 1517 1515 1513 1955 1963 2108 5970 2114 5972 5974
  6016 3138 48771 48773 6004 21622 48711 48712 2398 5980; tools 5343 5329 7409 5331–5340 18682 6036
  6059 1929.
* every new **object**: the patch bases from §3.2 plus the morph ids they transform to (the probe
  prints the id ranges per band).
* every new **varbit** and its parent **varp** (`reports/patch-scan.txt` lists both for all 57
  patch bases; index 2 / archive 69 for varbits, archive 60 for varps).
* Regenerate with `tools/Native950FarmingFourthPassProbe.java`, which already prints
  `sha=` for items and `objectSha=/varbitSha=/varpSha=` for patches.

`Native950Farming.verifyCacheBindings()` must call the new pin file's `verify()` in addition to
`Native950FarmingConstructionAssets.verify()`, and must keep the existing
`isPatch(new WorldObject(id,10,0,3217,3257,0))` loop over every patch id.

### 5.7 Acceptance checks to add

Extend `Native950FarmingConstructionAcceptance` (keep every existing assertion) and add
`Native950FarmingFourthPassAcceptance`:

1. Every crop in `farming-crops-950.tsv`: level gate refuses below, consumes exactly `seeds` seeds,
   grants exactly `plantXp`, stores the right seed, produces the right morph, harvests exactly the
   saved roll of the right produce with exactly `harvestXp` each, and empties the patch.
2. Seed dibber: planting fails with no 5343 in backpack **and an emptied toolbelt**, succeeds with
   either; the trowel 5325 alone must not plant in a patch.
3. `statRandom` table: potato low 101/high 180 at levels 1/50/99 → 101/140/180; guam 25/80 at 99 → 80;
   with magic secateurs 7409 held, potato at 50 → 154 (wiki worked example).
4. Compost: 18/26/34 XP, bucket returned, upgrade-only, clock preserved, lives added, repeat refused.
5. Watering: a watering can with charges decrements, sets the watered morph (`+64` band), and clears
   after one growth cycle; watering a herb patch is refused.
6. Disease: force the diseased flag, assert the diseased morph, assert growth is blocked, assert
   plant cure 6036 clears it on an allotment and is refused on a tree, assert secateurs 5329 clears
   a diseased tree/bush and is refused on an allotment, assert an uncured crop transitions to the
   dead morph and that `Clear` empties the patch with no XP.
7. Trees: plant pot → soil → seed → seedling → water → sapling → tree patch; check-health grants the
   full check XP exactly once; chopping leaves a stump; `Clear` with a spade empties the patch.
8. Fruit tree / bush / cactus / calquat regrowth: pick to zero, advance the clock by `regrow`
   minutes, assert the picks refill and never exceed `maxPicks`.
9. Gardener payment: paying the correct produce sets the protected flag, wrong produce is refused,
   protected crops never become diseased, and herb/flower patches refuse payment.
10. Save round-trip: a version-4 byte array still decodes; a version-5 array with every flag bit and
    `picksRemaining` round-trips through `encode`/`decode`/`restore`/`capture` unchanged.
11. Regression: run `Native950FarmingRoutingAcceptance` and `Native950FarmingStateTest` unchanged.

### 5.8 Suggested commit order

1. §5.1 corrections + tests (small, high value, no format change).
2. §5.2 new rows for existing families + pins.
3. §5.5 save-format version 5 (isolated, testable alone).
4. §3.3 disease / cure / water / protection on the four existing families.
5. Trees + plant-pot chain, then fruit trees, then bushes.
6. Cactus / mushroom / calquat / belladonna.
7. `;;nxt farming`, extra patch locations, low-priority families.

---

## 6. Committed artefacts

| Path | What |
|---|---|
| `tools/Native950FarmingFourthPassProbe.java` | Consolidated cache probe: item rows with Farming level (param 770=19 / 771), production params and SHA pins; patch rows with varbit/varp/bit-range/morph count and SHA pins; `stages <id>` mode grouping a patch's morph bands. |
| `tools/FarmingPatchScan.java`, `tools/FarmingWorldScan.java`, `tools/FarmingDefProbe.java` | Patch/varbit scan, world-location scan, NPC/object definition dump. |
| `tools/farming_seeds_extract.py` | Parses the wiki `Seeds` page into a per-seed TSV (family, level, protection, cycles, XP, produce). |
| `tools/farming_bucket_to_tsv.py` | Flattens the wiki `infobox_seed` bucket JSON, joined with `Module:SkillUtils/SeedData` low/high pairs. |
| `reports/farming-items-probe.txt` | 260 probe rows: every candidate seed, sapling, seedling, produce and tool with its 950 name, stackability, cache Farming level and SHA-256 pin. |
| `reports/patch-scan.txt` | 57 patch base objects with varbit, parent varp, bit range, morph count, size and first morph name. |
| `reports/patch-morphs-compact.txt` | The decoded varbit → morph bands for every patch base: growth, watered, ready, diseased, dead, check-health and stump values per crop. |
| `reports/world-scan.txt` | 993 real world locations of every farming patch object, with region ids. |
| `reports/farming-patch-locations.tsv` | One row per patch object: total loc count, up to four **surface** coordinates (the rest are instanced copies), and every region the object appears in. |
| `reports/farming-patches-probe.txt` | The `patches` probe run: all 79 candidate patch bases load, with object/varbit/varp SHA-256 pins ready to paste. Two spot checks (`object.8550`, `varbit.52`, `varp.12`) reproduce the values already in `farming-construction-assets-950.properties` byte for byte, confirming the hashing method. |
| `reports/defs.txt` | Farmer/gardener/tool-leprechaun NPC definitions with their `Pay` options. |
| `reports/farming-wiki-seedbucket.tsv` | **Primary retail dataset** — 147 seeds: level, patch, seed amount, cycles × cycle length, plant/harvest/check XP, harvest lives, max harvest actions, yield per harvest, regrow, low/high pair, crop, tree root, protections. |
| `reports/farming-wiki-seeds.tsv` | Secondary extraction from the wiki `Seeds` prose page (91 rows), kept for cross-checking. |

Reproduce the probes with:

```
source <project>/temp/skills4/tools.sh
s4_probe farming <project>/temp/skills4/wt/farming/tools/Native950FarmingFourthPassProbe.java \
    Native950FarmingFourthPassProbe items
s4_probe farming .../Native950FarmingFourthPassProbe.java Native950FarmingFourthPassProbe patches
s4_probe farming .../Native950FarmingFourthPassProbe.java Native950FarmingFourthPassProbe stages 8550
```

**Counts: 20 inaccuracies (A1-A20); 14 missing crops + 17 missing patch families + 19 missing
mechanics = 50 missing items; 11 out-of-reach items.**
