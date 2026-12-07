# Divination — fourth-pass audit (skill 25)

Worktree `temp/skills4/wt/divination`, branch `skill/divination`, baseline `c1c2df5`.
Audit stage only: this document and the probe/data artefacts beside it. No gameplay change is made here.

## 0. Method and evidence

| Evidence | Where |
|---|---|
| Cached wikitext (37 pages) | `temp/skills4/wiki/divination/*.wikitext` |
| Full 950 Divination product catalogue decoded from item production params (`2640 == 26`) | `reports/divination-cache-category26-950.tsv` (368 rows incl. noted duplicates) |
| The 13 native weave grids cross-referenced against those params | `reports/divination-weave-grids-950.txt` |
| Rendered wiki transmutation calculator | `reports/divination-wiki-transmutation-table.txt` |
| Fourth-pass verification probe output (colony rifts, NPCs, 105 SHA-256 pins) | `reports/divination-fourthpass-probe.log` |
| Earlier-attempt probe output (rift family, elder tier, recipes) | `reports/divination-audit-probe.log` |
| Probe sources | `tools/DivinationFourthPassProbe.java`, `tools/DivinationAuditProbe.java`, `tools/DivinationCacheProbe.java`, `tools/DivinationRiftScanProbe.java`, `tools/DivinationRiftTransformProbe.java`, `tools/DivinationSceneProbe.java` |

Commands used (Git Bash, `source temp/skills4/tools.sh`):

```
s4_probe divination <worktree>/tools/DivinationFourthPassProbe.java DivinationFourthPassProbe   # exit 0
s4_wiki divination "<Page>"                                                                     # 37 pages cached
```

`temp/skills4/out/divination` already held a valid full compile (`divination-compile.log` → `exit=0`); the probes were compiled on top of it rather than recompiling.

Wiki pages relied on: [Divination](https://runescape.wiki/w/Divination),
[Template:Divination rift locations](https://runescape.wiki/w/Template:Divination_rift_locations),
[Divination training](https://runescape.wiki/w/Divination_training),
[Divination/Level up table](https://runescape.wiki/w/Divination/Level_up_table),
[Divine energy](https://runescape.wiki/w/Divine_energy),
[Memory](https://runescape.wiki/w/Memory),
[Wisps](https://runescape.wiki/w/Wisps), [Spring (Divination)](https://runescape.wiki/w/Spring_(Divination)),
[Energy rift](https://runescape.wiki/w/Energy_rift),
[Elder wisp](https://runescape.wiki/w/Elder_wisp), [Pale wisp](https://runescape.wiki/w/Pale_wisp),
[Flickering wisp](https://runescape.wiki/w/Flickering_wisp), [Bright wisp](https://runescape.wiki/w/Bright_wisp),
[Glowing wisp](https://runescape.wiki/w/Glowing_wisp), [Sparkling wisp](https://runescape.wiki/w/Sparkling_wisp),
[Gleaming wisp](https://runescape.wiki/w/Gleaming_wisp), [Incandescent wisp](https://runescape.wiki/w/Incandescent_wisp),
[Pale memory](https://runescape.wiki/w/Pale_memory), [Flickering memory](https://runescape.wiki/w/Flickering_memory),
[Bright memory](https://runescape.wiki/w/Bright_memory), [Glowing memory](https://runescape.wiki/w/Glowing_memory),
[Sparkling memory](https://runescape.wiki/w/Sparkling_memory), [Elder memory](https://runescape.wiki/w/Elder_memory),
[Elder energy](https://runescape.wiki/w/Elder_energy),
[Boon](https://runescape.wiki/w/Boon), [Portent](https://runescape.wiki/w/Portent), [Sign](https://runescape.wiki/w/Sign),
[Divine location](https://runescape.wiki/w/Divine_location),
[Module:Calculator Divination/Transmutation](https://runescape.wiki/w/Module:Calculator_Divination/Transmutation),
[Calculator:Divination](https://runescape.wiki/w/Calculator:Divination),
[Green charm](https://runescape.wiki/w/Green_charm), [Raw seerfish](https://runescape.wiki/w/Raw_seerfish),
[Chronicle fragment](https://runescape.wiki/w/Chronicle_fragment), [Guthixian Cache](https://runescape.wiki/w/Guthixian_Cache),
[Hall of Memories](https://runescape.wiki/w/Hall_of_Memories), [Divine location](https://runescape.wiki/w/Divine_location).

---

## 1. Exhaustive inventory of what exists today

### 1.1 Files

| File | Lines | Role |
|---|---:|---|
| `game/com/rs/game/player/client/Native950Divination.java` | 208 | the whole native surface: wisp admission, harvest journey, rift admission, convert journey, boon weaving |
| `game/com/rs/game/player/client/Native950RunecraftingDivinationAssets.java` | 29 | SHA-256 pin reader shared with Runecrafting |
| `game/com/rs/game/player/client/Native950RunecraftingDivinationAcceptance.java` | 178 | acceptance program (Runecrafting + Divination) |
| `content/com/rs/game/player/actions/divination/DivinationHarvest.java` | 303 | original 910 action; native route enters through `HarvestJourney`, the rest is dead on 950 |
| `content/com/rs/game/player/actions/divination/DivinationConvert.java` | 237 | original action + the XP/energy formulas the native route calls |
| `content/com/rs/game/player/actions/divination/WispInfo.java` | 84 | 12 wisp tiers |
| `content/com/rs/game/player/actions/divination/MemoryInfo.java` | 45 | 12 memory tiers + conversion XP |
| `content/com/rs/game/player/actions/divination/Wisp.java` | 112 | NPC subclass with wisp→spring transform and a life timer — **never reached on the 950 route** |
| `content/com/rs/game/player/actions/divination/DivinationTransmute.java` | 452 | 100+ row legacy weave table — **unreachable on 950** |
| `content/com/rs/game/player/actions/divination/DivineObject.java` + `impl/*` (6 files) | 263+ | divine-location placement/harvest — **unreachable on 950** |
| `game/com/rs/game/player/dialogue/impl/DivinationTransmuteD.java` | 50 | legacy `SkillsDialogue` weave picker — unbound on 950 |
| `game/com/rs/game/player/dialogue/impl/skillingteleports/DivinationTeleportsD.java` | 100 | legacy colony teleport dialogue — unbound on 950 |
| `resources/native950/runecrafting-divination-assets-950.properties` | 174 | shared pin file (Runecrafting + Divination) |
| `tests/modern947/Native950DivinationBoonsTest.java`, `Native950DivinationHarvestPauseTest.java`, `Native950RunecraftingDivinationTest.java` | 74 | JUnit |

### 1.2 Router bindings (`Native950Interactions.java`)

| Line | Binding |
|---|---|
| 786 | object skill option admitted when `Native950Divination.isRift(object) && (option==1 || option==2)` |
| 859–861 | option 2 → `productionMenu.openChoices("Convert memories", conversionChoices(...))`; option 1 → `startConvert(player, object, player.getConvertMode())` |
| 883, 927–929 | NPC option → `isHarvestable(npc, option)` → `startHarvest` |
| 1500–1502 | backpack `Weave` on divine energy → `productionMenu.openChoices("Divination boons", weaveChoices(...))` |

Nothing else in the skill is routed. `Native950DevelopmentCommands` has **no** divination entry (`;;nxt` offers banker/cook/combat/skilling/agility/barbarian/wilderness/slayer/effects/clear/bar/force/status only).

### 1.3 Every supported tier, id, level, XP, quantity, timing and formula

**Wisp tiers (`WispInfo`, 12 tiers)** — all NPC ids verified `same` in `id-validity-950.json` and pinned:

| Tier | Level | Wisp | Enriched wisp | Spring | Enriched spring | Energy | Memory | Enriched memory | Harvest XP |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| Pale | 1 | 18150 | 18150 (none) | 18173 | 18173 | 29313 | 29384 | 29384 (none) | 1 |
| Flickering | 10 | 18151 | 18152 | 18174 | 18175 | 29314 | 29385 | 29396 | 2 |
| Bright | 20 | 18153 | 18154 | 18176 | 18177 | 29315 | 29386 | 29397 | 3 |
| Glowing | 30 | 18155 | 18156 | 18178 | 18179 | 29316 | 29387 | 29398 | 4 |
| Sparkling | 40 | 18157 | 18158 | 18180 | 18181 | 29317 | 29388 | 29399 | 5 |
| Gleaming | 50 | 18159 | 18160 | 18182 | 18183 | 29318 | 29389 | 29400 | 6 |
| Vibrant | 60 | 18161 | 18162 | 18184 | 18185 | 29319 | 29390 | 29401 | 7 |
| Lustrous | 70 | 18163 | 18164 | 18186 | 18187 | 29320 | 29391 | 29402 | 8 |
| Brilliant | 80 | 18165 | 18166 | 18188 | 18189 | 29321 | 29392 | 29403 | 9 |
| Radiant | 85 | 18167 | 18168 | 18190 | 18191 | 29322 | 29393 | 29404 | 10 |
| Luminous | 90 | 18169 | 18170 | 18192 | 18193 | 29323 | 29394 | 29405 | 11 |
| Incandescent | 95 | 18171 | 18172 | 18194 | 18195 | 29324 | 29395 | 29406 | 12 |

All 12 id groups and levels are correct against `dumps/npcs.txt`, `dumps/items.txt` and the probe (`reports/divination-fourthpass-probe.log` § C).

**Harvest mechanics in use** (`Native950Divination.HarvestJourney` + `DivinationHarvest` statics):

* Delay 3 ticks per harvest (`return 3`), animation sequence `21231`, graphics `4235` (normal) / `4236` (enriched).
* Energy per harvest `ordinaryEnergyAmount(level)` = `level>=75 ? 3 : level>=55 ? 2 : 1`.
* Memory chance `ordinaryMemoryChance` = `min(92, 62 + (level − tierLevel)/2)` percent.
* Enriched chance `ordinaryEnrichedChance` = `min(60, 3 + (level − tierLevel)/4)` percent; forced true when the NPC id is the tier's enriched wisp/spring.
* XP = `info.getHarvestXp() × (enriched ? 2 : 1)`.
* Atomic `Native950Skilling.giveItems`; refuses when the exact `{energy, memory}` pair will not fit.
* Cancellation: pending walk step, teleport, combat (`Native950Thieving.underCombat`), non-stationary, controller change, moved player, NPC finished/moved/retyped, out of collision-aware reach, stopped action.
* Wisp wander is leased to 0 during harvest and restored on release (`HARVEST_PAUSES`, weak keys).

**Conversion mechanics in use** (`ConvertJourney` + `DivinationConvert` statics):

* Delay 1 tick per memory; animation `21232`/graphics `4239` for energy mode, `21234`/`4240` otherwise.
* `ENRICHED_XP_MULT = 2.0`, `MORE_XP_MULT = 1.25`, `BOON_MULT = 1.1`; energy cost for enhanced mode 5 (normal memory) / 10 (enriched).
* `CONVERT_TO_ENERGY` XP = `1 × (boon ? 1.1 : 1)`.
* Energy yield `ordinaryEnergyRate(info, level, enriched, boon)` = `ENERGY_CONVERSION_RATES[tier][clamp(level − tierLevel)] × (enriched ? 1.5 : 1) × (boon ? 1.1 : 1)`, then `floor + Bernoulli(frac)`, minimum 1. The 12×(5…10) rate table is hand-written in `DivinationConvert` (values 1.5 → 5.2).
* Selection order: enhanced mode scans enriched tiers first (tier order), then normal; other modes scan tier order.
* Atomic `Native950Skilling.exchange`.

**Boons** — 11 of the 12 retail boons, all decoded from the cache at runtime (level `2645`, cost `2665`, XP `2697/10`, alternatives via struct `2675` → `2655..2664`):

| Boon item | Level | Energy cost | Accepted energies | XP |
|---|---:|---:|---|---:|
| 29373 Boon of flickering energy | 10 | 100 | 29313, 29314 | 3.0 |
| 29374 Boon of bright energy | 20 | 300 | 29314, 29315 | 5.0 |
| 29375 Boon of glowing energy | 30 | 500 | 29315, 29316 | 7.0 |
| 29376 Boon of sparkling energy | 40 | 600 | 29316, 29317 | 9.0 |
| 29377 Boon of gleaming energy | 50 | 800 | 29317, 29318 | 11.0 |
| 29378 Boon of vibrant energy | 60 | 1000 | 29318, 29319 | 13.0 |
| 29379 Boon of lustrous energy | 70 | 1250 | 29319, 29320 | 15.0 |
| 29380 Boon of brilliant energy | 80 | 1500 | 29320, **31312**, 29321 | 17.0 |
| 29381 Boon of radiant energy | 85 | 1750 | 29321, 29322 | 19.0 |
| 29382 Boon of luminous energy | 90 | 2000 | 29322, 29323 | 21.0 |
| 29383 Boon of incandescent energy | 95 | 2250 | 29323, 29324 | 23.0 |

All eleven match the wiki boon table exactly (level, amount, energy choices, XP). Persistence is a 12-slot `boolean[]` on `Player` (`BOON_SLOTS = 12`, index 0 unused).

**Rift** — a single object identity: `isRift` requires `id == 87306`, `transforms == null`, name `"Energy rift"`, `options[0] == "Convert memories"`, sequences 21232/21234 and graphics 4239/4240 pinned. `verifyCacheBindings()` checks a synthetic `WorldObject(87306, 10, 0, 3217, 3258, 0)`.

**Pins in `runecrafting-divination-assets-950.properties`** (Divination share): npc 18150–18195 (46), item 29313–29324, 29373–29383, 29384–29406, 31312, object 87306, struct 22975–22985, sequence 21231–21235, graphic 4235/4236/4239/4240.

**World data** — `data/npcs/spawns.json` spawns all 12 base wisps at the correct retail colonies (9 pale, 5 flickering, 6 each for the rest). No springs, no enriched wisps, no elder wisps.

**Acceptance coverage today** (`Native950RunecraftingDivinationAcceptance`): 12 tiers × identity/level gate/harvest/XP/stale-NPC, 12 tiers × 3 convert modes × consumption/XP/energy policy, enriched 10-energy cost, no-energy fallback, walk/full-bag/overflow/movement refusals, stopped-callback and combat/controller safety, 11 boons × 23 energy alternatives, duplicate/level/cost gates.

---

## 2. (A) Inaccuracies

Severity: **critical** = the retail method does not work at all; **high** = wrong numbers or a missing core mechanic; **medium**; **low** = cosmetic or edge.

| # | Item / method | Current value | Wiki value | Cache value | Wiki page | Severity |
|---|---|---|---|---|---|---|
| A1 | Energy rift admission | `isRift` accepts **only object 87306 with `transforms == null`** → only the pale colony (3120,3215) has a working rift; the other 11 colonies and the Elder Halls are dead | "There is an energy rift present at every wisp colony"; ids `2571, 87306, 2572, 87307, 2573, 87308, 2574, 87309, 16535, 87310, 66522, 89975, 90107` | 11 colonies place **object 2571** (2×2, varbit 52328, `transforms[0] = 87306`, fallback 87306); Elder Halls places **66522** (6×6, `transforms[0] = 89975` "Energy rift", same 5 options). Verified per colony in `reports/divination-fourthpass-probe.log` § B | Energy rift | **critical** |
| A2 | Backpack `Weave` menu | Offers boons only (11 rows) | Weave opens the tier's product grid: transmutations, portents, signs, mementos, locators, boon | 13 native grids already in `resources/native950/production-ui-catalog-950.properties` — categories **7814–7825** (pale→incandescent) and **3300** (elder), 107 distinct products; every product carries `2640 = 26` level/XP/input params | Divination#Transmutation | **critical** |
| A3 | Energy per harvest | `level>=75 ? 3 : level>=55 ? 2 : 1` | **1–3 at levels 1–44, 2–3 at 45–74, 3 at 75+** (Divination#Divine energy; Spring update history 16 Feb 2026; Pale/Flickering/Sparkling/Gleaming wisp drop notes). The stale *Divine energy#Harvesting* section still says 1/2/3 at 55/75 — the value the code has | not cache-stored | Divination, Spring (Divination) | high |
| A4 | Harvest XP, pale…sparkling | 1, 2, 3, 4, 5 | **1.3, 2.3, 3.5, 4.6, 5.5** on the per-wisp pages (post 16 Feb 2026 "Early-Game Rebalance"); `Template:Divination rift locations` still shows 1/2/3/4/5 | not cache-stored | Pale/Flickering/Bright/Glowing/Sparkling wisp | medium (wiki-internal conflict — see §2.1) |
| A5 | Memory conversion XP, pale…sparkling | 3, 4, 5, 7, 12 | **4, 4.6, 5.6, 7.7, 13** (memory pages, post-rebalance); Memory and rift-locations tables still show 3/4/5/7/12 | not cache-stored | Pale/Flickering/Bright/Glowing/Sparkling memory | medium (same conflict) |
| A6 | Memory→energy yield | Hand-written 12×(5…10) `ENERGY_CONVERSION_RATES` table scaling with `level − tierLevel`, reaching base 5.2 → **8.58 energy** with enriched×1.5 and boon×1.1 for incandescent | "Base amount for regular memories is **1–2 energy** for each memory converted, which increases to **up to 5 at a time** for incandescent energy with the boon active. Converting enriched memories yields 50% more energy." Level is *not* a stated input | not cache-stored | Divination#Converting, Energy rift | high |
| A7 | Memory (non-crit) chance | `min(92, 62 + (level − tierLevel)/2)` % — invented | "a good but not 100% chance" (no number published) | not cache-stored | Divination#Harvesting | medium (approximation, must stay declared) |
| A8 | Enriched (critical) chance | `min(60, 3 + (level − tierLevel)/4)` %, hard-capped at 60, can never exceed 100 | "The critical chance can go over 100%. At 150% … one enriched memory and a 50% chance to get another." Documented level milestones: **39 → +2%, 59 → +4%, 79 → +7%, 99 → +10%** (highest only). Neither the >100% behaviour nor the milestones exist in code | not cache-stored | Divination#Critical chance and enriched memories, Divination/Level up table | high |
| A9 | Wisp → spring | Native route harvests the **wisp NPC in place**; the wisp never becomes a spring, never depletes, never respawns. `Wisp.harvest()` (which does transform, with a `random(90,140)`-tick life) is only called from the legacy `NPCHandler` | "left-clicking the wisp to 'Harvest', at which point it will **turn into the corresponding spring**". Spring duration **60 s base**, **+15 s per additional player up to +75 s**, **+30 s once** with Divination cape / Ethereal Connection; max 2 min 45 s | Spring NPC ids 18173–18195 / 13616 / 13627 exist, all verdict `same` in `id-validity-950.json`, all have option `Harvest` | Spring (Divination), Wisps, Pale wisp | high |
| A10 | Wisp wander radius | `Wisp` sets random-walk 1–2; harvest leases it to 0 | "Wisps will now only wander up to **five tiles** away from the rift" (enriched wisps have a larger radius) | not cache-stored | Wisps (4 May 2021 update) | low |
| A11 | Rift options 3/4/5 | `skillOption` admits only options 1–2; Empower / Check power / Progress are dropped | Rift menu is `Convert memories, Configure, Empower, Check power, Progress` — Empower takes chronicle fragments, Progress shows the 800-memory Guthixian Cache counter | Cache options on 87306 / 89975 confirm all five (probe § A) | Energy rift | medium |
| A12 | Conversion mode labels | "Convert to energy" / "Convert to experience" / "Use energy for more experience" | Retail names: **Experience**, **Enhanced experience**, **Energy** | – | Divination training#Rift configuration | low |
| A13 | Conversion selection order | Normal memories scanned in **tier order** | "The normal memories will be converted to experience **by order in the inventory regardless of tier**" (enriched-first applies only in enhanced mode) | – | Energy rift | low |
| A14 | Boon of elder energy | Absent; `BOON_SLOTS = 12` has no elder slot and `boonRecipes()` hard-codes `29372+index` for index 1..11 | Level 75, 1 375 Lustrous **or** Elder energy, 16 XP | Item **31325**: `2645 = 75`, `2665 = 1375`, `2697 = 160`, struct **27832** = `{31312×1375, 29320×1375}` | Divination#Boons | medium |
| A15 | Legacy transmutation table numbers (`DivinationTransmute.Transmutations`) | Stale in ~25 rows | see §2.2 | see §2.2 | Module:Calculator Divination/Transmutation | high *(only matters once the weave menu is wired — the table is unreachable today)* |
| A16 | `itemEntry` catalogue range | `29313–29324`, `31312`, `29384–29406` | – | Boons 29373–29383, elder memory 31326, enriched elder memory 31327, and every weave product are absent from the native item catalogue | – | low |
| A17 | `verifyCacheBindings` rift probe | Asserts `isRift(new WorldObject(87306,10,0,3217,3258,0))` — a synthetic tile in Varrock, not a real placement | – | The only real 87306 placement is 3120,3215 | – | low |

### 2.1 The February 2026 "Early-Game Rebalance" conflict (A3/A4/A5)

The wiki contradicts itself on the five lowest tiers. Both readings are on the modern wiki today:

| Tier | Harvest XP (rift-locations template) | Harvest XP (per-wisp page) | Convert XP (Memory table) | Convert XP (per-memory page) |
|---|---:|---:|---:|---:|
| Pale | 1 | 1.3 | 3 | 4 (prose) / 3 (infobox) |
| Flickering | 2 | 2.3 | 4 | 4.6 |
| Bright | 3 | 3.5 | 5 | 5.6 |
| Glowing | 4 | 4.6 | 7 | 7.7 |
| Sparkling | 5 | 5.5 | 12 | 13 |
| Gleaming … Incandescent | 6 … 12 | 6 … 12 (agree) | 19 … 45 | 19 … 45 (agree) |

The cause is documented: *Spring (Divination)* update history, **Patch Notes: Early-Game Rebalance, 16 February 2026** — "Experience when gathering from pale, flickering, bright, glowing, and sparkling wisps and converting those memories increased", in the same patch that changed energy-per-harvest to 1–3 / 2–3 / 3. The rift-locations template and the Memory table were not updated; the per-wisp and per-memory pages were.

**Recommendation:** apply the post-rebalance set as **one coherent data change** (A3 + A4 + A5 together) so the implementation is internally consistent, and state in `reports/divination.md` that the rift-locations template still shows the pre-rebalance numbers. Do **not** mix (e.g. new energy bands with old XP). Every ×1.25 "enhanced experience" and ×1.1 boon relation still holds under the new numbers: 4×1.25 = 5 ✓, 4.6×1.25 = 5.75 → 5.7 ✓, 5.6×1.25 = 7 ✓, 13×1.25 = 16.25 → 16.2 ✓ (the wiki truncates the displayed decimal).

Note the rev-950 cache is a 2024 cache and pre-dates this patch; the patch changed no cache-stored value, so no cache evidence can arbitrate. The current code matches the pre-rebalance state exactly and is not "wrong" in a 2024 sense — this is a deliberate choice the implementer must record either way.

### 2.2 Legacy transmutation table vs the 950 cache and the wiki calculator (A15)

Every row below is `cache item param 2645 / 2697 / 2655../2665..` (see `reports/divination-cache-category26-950.tsv`) against `DivinationTransmute.Transmutations`. The cache and the wiki calculator agree on all of them; the legacy enum is stale, mostly because it predates the Mining & Smithing rework.

| Product | Legacy enum | Wiki calculator | 950 cache | Verdict |
|---|---|---|---|---|
| Iron ore 440 | L17, 2 flickering, 3 copper/tin | L15, 2 Flickering, 5 Copper **or** 5 Tin, 3.7 | L15, xp 3.7, `29314×2`, struct 22974 `{436×5, 438×5}` | level + amount wrong |
| Raw trout 335 | L16, 2 flickering, 3 of anchovies/crayfish/sardine/shrimps | L16, 5 of each, 3.6 | L16, xp 3.6, `29314×2`, struct 22973 `{327×5, 13435×5, 321×5, 317×5}` | amount wrong |
| Coal 453 | L29, 2 bright, 3 iron | L24, 2 Bright, 5 Iron, 6.0 | L24, xp 6.0, `29315×2 440×5` | level + amount wrong |
| Mithril ore 447 | **L63, 2 vibrant, 3 coal** | L37, 2 Glowing, 5 Coal, 13.3 | L37, xp 13.3, `29316×2 453×5` | level, energy tier, amount all wrong |
| Raw tuna 359 | L36, 2 glowing, 4 trout | L36, 5 Raw trout, 7.7 | L36, xp 7.7, `29316×2 335×5` | amount wrong |
| Adamantite ore 449 | **L76, 2 lustrous, 3 mithril** | L48, 2 Sparkling, 3 Mithril, 15.7 | L48, xp 15.7, `29317×2 447×3` | level + energy tier wrong |
| Raw bass 363 | L46, 2 sparkling, 3 tuna | L46, 5 Raw tuna, 9.6 | L46, xp 9.6, `29317×2 359×5` | amount wrong |
| Runite ore 451 | **L96, 10 incandescent, 6 adamantite** | L55, 3 Gleaming, 3 Adamantite **or** 3 Luminite, 23.2 | L55, xp 23.2, `29318×3`, struct 29242 `{449×3, 44820×3}` | level, tier, amounts, alternatives all wrong |
| Raw monkfish 7944 | L66, 2 vibrant, 3 bass | L66, 3 Vibrant, 4 Raw bass, 13.7 | L66, xp 13.7, `29319×3 363×4` | amounts wrong |
| Green charm 12159 | L64, 25 vibrant + 20 gold charm → 10, xp 13.4 | L64, 250 Vibrant + 20 Gold charm → 10 Green charm, **134.0** | L64, `out2653 = 10`, `29319×25 12158×2`, xp 13.4 **per unit** | XP off by ×10; energy amount off by ×10 (see §2.3) |
| Crimson charm 12160 | L74, 75 lustrous + 30 green → 10, xp 15.4 | L74, 750 Lustrous + 30 Green charm → 10, **154.0** | L74, `out = 10`, `29320×75 12159×3`, xp 15.4 per unit | same ×10 issue |
| Blue charm 12163 | L84, 150 brilliant + 20 crimson → 10, xp 17.4 | L84, 1500 Brilliant + 20 Crimson → 10, **174.0** | L84, `out = 10`, `29321×150 12160×2`, xp 17.4 per unit | same ×10 issue |
| Silver 442, Uncut emerald 1621, Uncut ruby 1619, Uncut diamond 1617, Uncut dragonstone 1631, Gold ore 444, Oak 1521, Willow 1519, Maple 1517, Yew 1515, Magic 1513, Uncut onyx 6571, Aviansie talons/Demon horn/Icyene feather/Vampyre fangs | — | — | — | **correct in the legacy enum** |
| Missing entirely from the enum | — | Luminite 44820 (L43), Orichalcite 44822 (L62), Drakolith 44824 (L65), Necrite 44826 (L71), Phasmatite 44828 (L77), Banite 21778 (L86), Light animica 44830 (L97), Dark animica 44832 (L95), Raw shark 383 (L76), Raw sea turtle 395 (L82), Raw cavefish 15264 (L87), Raw manta ray 389 (L93), Raw rocktail 15270 (L98), Uncut moonstone 56398 (L91), Broken/Fragile/Spirit/Robust/Powerful memento 55623/55625/55627/55629/55631, Inferior/Poor/Good/Superior locator 15005–15008, Sign of runic protection 58459, Sign of the porter VII 51490, Eldritch crossbow parts 47490/47492/47494, Staff of Armadyl parts 51776/51779/51782, Ancient hilt family 52505/52507/52509, Last Guardian's bow family 53332/53334/53336 | all present with `2640 = 26` params | — |
| In the enum but **removed from retail** | all 29 `DIVINE_LOCATIONS` rows, `31080–31088` divine bubbles, `31310/31311` simulacra | "Due to an update, Divine Locations **can no longer be made** but can still be used" | none of them appears in any of the 13 native weave grids | must not be re-added as creatable |

### 2.3 Cache decoding hazard: `param 2653` (output count)

`2653` interacts with the input amounts **inconsistently between families**, confirmed against `{{Infobox Recipe}}` on the wiki:

* **Charms** (12159/12160/12163): `out2653 = 10`, and inputs *and* XP are stored **per single output**. Green charm cache `29319×25, 12158×2, xp 13.4` × 10 = 250 Vibrant + 20 Gold charm → 10 Green charm, 134 XP = wiki exactly.
* **The Arc** (38591–38598): `out2653 = 10`, and inputs and XP are stored as **totals**. Raw seerfish cache `37762×20, 38622×2, xp 204.0` = wiki exactly (20 Raw tarpon, 2 Ancestral → 10 Raw seerfish, 204 XP) — *not* ×10.

An implementation must therefore validate each `out2653 > 1` row against the wiki calculator row rather than applying a blanket multiply. Only those two families have `out2653 > 1`.

---

## 3. (B) Missing content

Feasibility: **data** = rows/table entries on an existing code path; **code** = moderate new logic on existing bound surfaces; **system** = needs unbound UI, instancing or a large subsystem.
Priority: **high** = needed for a normal 1–99 progression; **medium**; **low**.

| # | Missing content | Detail and cache/wiki evidence | Feasibility | Priority |
|---|---|---|---|---|
| B1 | **12 of the 13 energy rifts** | Accept object **2571** (and the Elder Halls **66522**) by resolving `transforms[transform]` the way `Native950Farming.definition()` already does, and require the resolved id to be a pinned rift (87306 / 89975). Varbit 52328 (base var 12688, bits 0–13) is the Guthixian-Cache state; at its default 0 the transform is 87306/89975. Colony rift tiles verified by probe: 3006,3401 · 3302,3395 · 2734,3412 · 2768,3598 · 2889,3046 · 2421,2863 · 3467,3538 · 3404,3293 · 3804,3551 · 3314,2657 · 2281,3047 · 4273,6318 (elder) | **code** (small) | **high** |
| B2 | **Full weave / transmutation menu** | The 13 native Make-X grids already exist in `production-ui-catalog-950.properties` (7814–7825, 3300) and cover 107 products. `Native950ProductionMenu.openChoices` selects a native grid automatically when the offered `Recipe`s map to a category, and otherwise paginates a dialogue list. The recipe rows can be read generically from the cache exactly as `Native950CraftingAssets.product()` does (params 2640/2645/2653/2655../2665../2675../2697), with `type = 26`. Row list: `reports/divination-weave-grids-950.txt` | **data + code** (one asset reader + one registry, modelled on `Native950CraftingAssets.product`) | **high** |
| B3 | Wisp → spring transformation with a retail duration | Spring NPC ids all exist and are `same`-verdict, so `setNextNPCTransformation` is publishable by `Native950NpcViewport`. Retail: 60 s base, +15 s per extra interacting player (max +75 s), +30 s once for a Divination cape / Ethereal Connection holder, then the spring expires and the wisp respawns | **code** | **high** |
| B4 | Elder tier (level 75) | Wisp **13614**, enriched wisp **13615**, spring **13616**, enriched spring **13627** (all `Harvest`, sizes 1/2/1/2, verdict `same`); **31312** Elder energy, **31326** Elder memory, **31327** Enriched elder memory; harvest **8.5 XP** (17 enriched), convert **33.5** (67 enriched), always 3 energy. Colony: Elder Halls, `mapID 663`, rift 66522 at 4273,6318 → 89975. 13 wiki wisp spawn tiles: (4282,6311) (4271,6317) (4284,6322) (4281,6316) (4279,6319) (4277,6313) (4282,6313) (4276,6328) (4269,6324) (4268,6311) (4266,6324) (4269,6320) (4275,6317). No spawns exist in `data/npcs/spawns.json` | **data + code** (new tier outside the 12-entry `WispInfo`/`MemoryInfo` ordinals; `Fate of the Gods` gate is not modelled — see C3) | medium |
| B5 | Boon of elder energy (31325) | Level 75, 1375 Lustrous or Elder, 16 XP, struct 27832. Needs a 13th boon slot; `BOON_SLOTS` must grow without disturbing the existing ordinals 0–11 | **data + code** (small) | medium |
| B6 | Post-rebalance XP / energy numbers (A3/A4/A5) | One coherent table change | **data** | medium |
| B7 | Wiki-accurate memory→energy yield | Replace the invented level-scaled table with base 1–2 (rising to ~3 for incandescent), ×1.5 enriched, ×1.1 boon, capped so incandescent+boon+enriched reaches but does not exceed 5 | **data** | medium |
| B8 | Critical-chance level milestones and >100% crit | 39 → +2%, 59 → +4%, 79 → +7%, 99 → +10% (highest only); crit above 100% yields `floor(crit/100)` enriched memories plus a Bernoulli roll for the remainder; enriched wisps/springs are +100% | **code** (small) | medium |
| B9 | `;;nxt divination [tier]` teleports | No divination entry exists. Proposed standing tiles beside each rift (from `DivinationTeleportsD` and the probe placements): pale 3122,3213 · flickering 3004,3403 · bright 3300,3397 · glowing 2732,3414 · sparkling 2766,3600 · gleaming 2887,3048 · vibrant 2419,2865 · lustrous 3465,3540 · brilliant 3402,3295 · radiant 3802,3553 · luminous 3312,2659 · incandescent 2279,3049 · elder 4275,6317 | **data + code** (small) | medium |
| B10 | Chronicle fragments and rift Empower | Fragment NPCs **18204/18205** (`Capture`), items **29293** / **51489** (`Offer-1/Offer-All/Offer-X`). Spawn chance per gathering action; capture gives Hunter XP = 10 × Hunter level; capture within 6 s upgrades to enhanced. Offering to a rift charges it **3.33 %** (regular) / **6.66 %** (enhanced); 30 / 15 fill it | **code** (fragment spawn + Empower on rift option 3) | medium |
| B11 | Enriched wisp spawn on a fully empowered rift | Retail cadence since 4 May 2021: full empowerment spawns the tier's enriched wisp (ids already known, B4 table above) and grants Memory Overflow for 10 min; an un-harvested enriched wisp despawns after 2 min; re-empowering while one is alive spawns nothing | **code** (depends on B10) | medium |
| B12 | Memory Overflow buff | +1 base energy from deposited memories, +5 % XP from deposited memories, +10 % crit near springs, 10 min, re-triggerable | **code** (depends on B10/B11) | low |
| B13 | Rift "Check power" and "Progress" options | Options 4 and 5; Progress reports the cumulative 800-memory Guthixian Cache counter | **code** (small, needs the counter from B14) | low |
| B14 | 800-memory cumulative rift counter | Shared across all rifts; at 800 the rift transforms to 93489 / 93495 ("Enter cache"). Both objects and the varbit are pinnable | **code** (counter + varbit) — the cache itself is C1 | low |
| B15 | Chronicle hand-in to May Stormbrewer (18198, `Offer chronicles`, spawned at the pale colony) | 75 % of the normal fragment XP; XP scales with Divination level | **code** (dialogue) | low |
| B16 | Cursed-energy conversion | `29313…29324` each have a recipe `37941 (Cursed energy) ×100 → 150/140/…/40 energy`, level 1–95, 1 XP; also `38622 Ancestral energy` `37941×100 → 15` | **data** (rows on B2) | low |
| B17 | Divination urns | `40768/40776/40784/40792/40800/59133` (empty, Crafting cat 11, levels 3/16/38/56/82/108) and the full variants `40770/40778/40786/40794/40802/59137` granting 21/35/50/80/190/324.5 Divination XP per teleport. Crafting owns the urn *making*; Divination owns the fill-on-harvest and teleport XP | **code** | low |
| B18 | Divination outfits / skillchompas / auras / vacuum | `DivinationHarvest` still contains the 910 implementations (outfits 35963–35982, chompas 31595–31598/40995, vacuum 41083, aura and donor-perk hooks) but the native `HarvestJourney` never consults them | **code** | low |
| B19 | Convert-mode persistence and labels | `player.getConvertMode()` drives the left-click; retail persists the chosen mode and names the modes Experience / Enhanced experience / Energy (A12) | **data + code** (small) | low |

---

## 4. (C) Out of reach — blockers

| # | Content | Concrete blocker |
|---|---|---|
| C1 | **Guthixian Cache** (D&D, 35 Divination, 800-memory entry, 100 points) | Instanced minigame area plus a dedicated points/timer HUD. No instancing subsystem and no bound cache interface; `ui-bindings-950.json` has no entry. Only the rift-side trigger (B13/B14) is reachable. |
| C2 | **Hall of Memories** (70+, the highest-rate alternative method) and memory-storage bots | Whole instanced area with its own interfaces and a reward-bot unlock chain. Out of scope for a data/code pass. |
| C3 | **Elder Halls quest gate** | The Elder wisps require *Fate of the Gods*. The port has no quest-state model for it, and the Elder Halls are reached through the World Gate (unbound travel). Elder harvesting can be exposed for testing through `;;nxt divination elder` + `;;obj`, but a retail-accurate gate is not implementable here. |
| C4 | **The Arc wisps** — Positive/Negative energy (90) and Ancestral energy (95) springs | Uncharted Isles / Islands That Once Were Turtles are procedurally generated instanced islands. The Arc *transmutation* rows (38591–38598, `2640 = 26`) are reachable as weave data (B2); the springs are not. |
| C5 | **Divine locations** (29294–29312, 31080–31088, 31310/31311) | Retail removed creation ("Divine Locations can no longer be made"), and none of them appears in any of the 13 native weave grids. They also need player-placed world objects, a daily per-account resource budget and cross-player sharing. Flag as removed content; do not re-add. |
| C6 | **Prism of dowsing / fading memory / Memorial to Guthix benefits** | Depend on Archaeology's Memorial to Guthix subsystem and on player-placed prisms. Out of scope. |
| C7 | **Sign / portent activation effects** (auto-resurrect, item protection, porter teleport-to-bank, respite gravestone) | Making them is data (B2); *activating* them needs death mechanics, gravestone timers and bank-teleport hooks across other systems. Craft them; do not claim the effects. |
| C8 | **Willow skilling pet, Divination cape perk, engrams, Senntisten crystals, Gate of Elidinis shard cleansing** | Each needs a separate subsystem (pet system, cape perks, quest content, Elidinis area). |
| C9 | **Multi-player spring duration extension** (+15 s per additional player, max +75 s) | Needs multi-player interaction accounting on an NPC; single-player base duration (B3) is implementable, the sharing bonus is only meaningful with several players and cannot be verified in the single-player acceptance harness. Implement the accounting, state that it is untested beyond a synthetic second player. |
| C10 | **Protean memories** (37363–37375, 56663–56676) and **Memory shard** (39488) weave rows | Treasure Hunter / Daemonheim currencies with no acquisition path in this port. The recipes exist in the cache; they would be unreachable rows. |

---

## 5. (D) Prioritised implementation plan

### Step 1 — Every colony's energy rift works (fixes A1, delivers B1)  · priority 1

* **New file** `game/com/rs/game/player/client/Native950DivinationAssets.java` — a Divination-owned pin reader (copy `Native950RunecraftingDivinationAssets`, add the `varbit` kind reading `Cache.STORE.getIndexes()[2].getFile(69, id)` as `Native950FarmingConstructionAssets` does). Do **not** edit the shared Runecrafting pin file.
* **New file** `resources/native950/divination-fourthpass-950.properties` — paste the pin lines from `reports/divination-fourthpass-probe.log` § F. Minimum for this step: `object.2571`, `object.2572`, `object.2573`, `object.2574`, `object.16535`, `object.66522`, `object.87306`, `object.89975`, `object.93489`, `object.93495`, `varbit.52328`.
* **Edit** `Native950Divination.isRift` — keep the existing 87306 branch, add: when `d.transforms != null && d.configFileId == 52328`, resolve `transforms[varbitValue]` (bounds-checked, exactly as `Native950Farming.definition()` resolves a patch) and accept only when the resolved id is a pinned rift whose name is `"Energy rift"` and whose `options[0]` is `"Convert memories"`. Expose the resolved `ObjectDefinitions` so `Native950Mining.inReach` still sizes correctly (2571 is 2×2, 66522 is 6×6 — the base definitions already carry the right sizes, so `inReach` needs no change).
* **Edit** `Native950Divination.verifyCacheBindings` — replace the synthetic Varrock tile with the 13 real colony rift tiles listed in B1, asserting each resolves to a rift.
* **Acceptance:** extend `Native950RunecraftingDivinationAcceptance` with a loop over the 13 colony rift ids/tiles asserting `isRift` and `startConvert` succeed for 2571 and 66522, and that a non-rift transform object is refused.

### Step 2 — The native weave menu (fixes A2/A15, delivers B2, B5, B16)  · priority 2

* **New file** `game/com/rs/game/player/client/Native950DivinationProducts.java` — a cache reader modelled on `Native950CraftingAssets.product(...)`: for a product id require `2640 == 26`, read `2645` level, `2697/10` XP, `2653` output count, `2655+n`/`2665+n` inputs, `2675+n` → struct alternatives at `2655+k`, and build a `Native950Production.Recipe` with `withAlternatives(...)`. Two deviations from the Crafting reader that must be handled explicitly:
  * do **not** require `2641 == 0` (boons and portents set 2641/2642 sub-categories); gate membership on the weave-grid category instead;
  * honour §2.3 — treat `out2653 > 1` as a per-unit multiplier for `12159/12160/12163` and as a total for `38591–38598`; assert each against the expected value at load so a wrong reading fails loudly.
* **New file** `resources/native950/divination-weave-950.tsv` — the row set, keyed by weave energy id and product id, taken verbatim from `reports/divination-weave-grids-950.txt` (13 grids, 107 products; drop `36390` Divine charge, which belongs to Invention). Include the cursed-energy rows (B16) for `29313–29324` and `38622`.
* **Edit** `Native950Divination.weaveChoices` — return the tier's full product list (boons plus everything else), so `Native950ProductionMenu.openChoices` can pick the native grid 7814–7825 / 3300; keep the existing `WeaveBoon` action for boon rows and route the rest through `Native950ProductionAction`.
* **Edit** `Native950Divination` boon handling — add the elder slot (31325). Keep ordinals 0–11 exactly as they are and append index 12; `validateBoons` must keep accepting length-12 arrays from old snapshots and default the new slot to false. **Persistence:** if the new slot is saved, add it as a delimited block at the END of `Native950SkillProgress.encode()/decode()` guarded by `version >= 5` (one byte: elder boon flag), per the shared-file rules; document the exact byte in `reports/divination.md`.
* **Edit** `Native950Divination.itemEntry` — extend the id ranges to include 29373–29383, 31325–31327 and every weave product (A16).
* Pins: all 94 product item pins from `reports/divination-fourthpass-probe.log` § F, plus the alternative structs `22971, 22973, 22974, 22975–22985, 27832, 28269–28272, 29242, 31688, 41664, 42738–42741, 49187–49189, 51051–51058`.
* **Acceptance:** a new `Native950DivinationWeaveAcceptance` (or a new section in the existing program) that, for every row: gates on level, refuses with missing inputs, consumes exactly the cache inputs (including each alternative), produces exactly `2653` outputs and awards exactly `2697/10` XP; plus full-backpack, overflow, cancellation and stale-selection refusals.

### Step 3 — Harvest shape: springs, tiers and numbers (fixes A3–A9, delivers B3, B6, B7, B8)  · priority 3

* **Edit** `Native950Divination.HarvestJourney.start` — on the first harvest of a wisp, `setNextNPCTransformation(info.getSpringNpcId())` (or the enriched spring id) and start a 100-tick (60 s) spring life; on expiry transform back to the wisp id and reset. Both id families are verdict `same` so `Native950NpcViewport` will publish them. Multi-player extension (+15 s each, max +75 s; +30 s once for a cape holder) goes in the same lease record that already holds `HARVEST_PAUSES`.
* **Edit** `DivinationHarvest.ordinaryEnergyAmount` → `1–3` at 1–44, `2–3` at 45–74, `3` at 75+.
* **Edit** `WispInfo.getHarvestXp` → per-tier values 1.3 / 2.3 / 3.5 / 4.6 / 5.5 / 6 / 7 / 8 / 9 / 10 / 11 / 12 (it currently returns `ordinal()+1`, so the signature must become `double`).
* **Edit** `MemoryInfo` XP → 4 / 4.6 / 5.6 / 7.7 / 13 / 19 / 25 / 32 / 35 / 38 / 42 / 45 (`int` → `double`).
* **Edit** `DivinationConvert.ENERGY_CONVERSION_RATES` → replace the level-indexed table with a single per-tier base in 1–2 (rising to ~3 at incandescent) so that incandescent + boon + enriched lands on 5 and no tier exceeds it.
* **Edit** `DivinationHarvest.ordinaryEnrichedChance` → add the 39/59/79/99 milestones (+2/+4/+7/+10 %, highest only), remove the 60 % cap, and let `HarvestJourney.harvest` grant `floor(crit/100)` enriched memories plus one Bernoulli roll on the remainder; enriched wisp/spring contributes +100 %.
* Keep `ordinaryMemoryChance` as-is but rename it to make the approximation explicit and record it in `reports/divination.md` (the wiki publishes no number).
* Set the wisp wander radius to 5 (A10) where `Wisp` currently calls `setRandomWalk(1|2)`.
* **Acceptance:** spring transformation and expiry, energy quantity bands at levels 44/45/74/75, XP per tier, enriched multiplier, crit >100 % producing two memories, and a JUnit test in `tests/modern947` for the pure XP/energy/crit tables.

### Step 4 — Elder tier and colony travel (delivers B4, B9)  · priority 4

* Extend the tier model with Elder (level 75, wisp 13614 / enriched 13615 / spring 13616 / enriched spring 13627, energy 31312, memory 31326, enriched memory 31327, harvest 8.5 / 17, convert 33.5 / 67, always 3 energy). Because `WispInfo`/`MemoryInfo` ordinals are load-bearing for the boon array and for saved snapshots, **append** Elder rather than inserting it at its level position, and sort by level only for display.
* Add spawns for the 13 Elder Halls tiles listed in B4 to a **new** `resources/native950/divination-elder-spawns-950.tsv` read by the Divination bootstrap — do not edit `data/npcs/spawns.json` (shared).
* Add `;;nxt divination [pale|flickering|…|elder]` to `Native950DevelopmentCommands` (one new `case` in the existing switch plus one line in the help string) with the tiles in B9.
* Pins: `npc.13614`, `npc.13615`, `npc.13616`, `npc.13627`, `item.31312` (already pinned), `item.31325`, `item.31326`, `item.31327`.
* **Acceptance:** elder harvest/convert/boon at level 75 driven from a diagnostic NPC, and a `;;nxt divination` smoke test per colony.

### Step 5 — Chronicles, empowerment and enriched wisps (delivers B10, B11, B12, B13, B15)  · priority 5

* Rift option 3 (Empower) accepts `29293`/`51489` from the backpack, adding 3.33 % / 6.66 % to a per-rift charge; option 4 (Check power) reports it. At 100 % spawn the tier's enriched wisp with a 2-minute idle despawn and grant the 10-minute Memory Overflow effect (+1 base energy on conversion, +5 % conversion XP, +10 % crit).
* Chronicle fragment NPC spawn on gathering actions (18204/18205, `Capture`), Hunter XP = 10 × Hunter level, 6-second enhanced window.
* May Stormbrewer (18198) `Offer chronicles` dialogue at 75 % XP.
* **Edit** `Native950Interactions` line 786 to admit rift options 3 and 4 (one condition change), and line 859 to dispatch them.
* Pins: `npc.18204`, `npc.18205`, `npc.18198`, `item.29293`, `item.51489`.
* **Acceptance:** empower to 100 % with 30 regular / 15 enhanced fragments, enriched wisp spawn, enriched-guaranteed memory, Memory Overflow effect on the next conversion, despawn after 2 minutes, and refusal to spawn a second enriched wisp while one is alive.

### Step 6 — Trimmings (delivers B14, B17, B18, B19; A11–A13, A16, A17)  · priority 6

* Cumulative 800-memory rift counter + `Progress` option (B14); stop short of the cache itself (C1) and say so.
* Divination urn fill and teleport XP (B17).
* Wire the existing outfit / skillchompa / aura / vacuum bonuses from `DivinationHarvest` into `HarvestJourney` (B18).
* Rename the three conversion choices to Experience / Enhanced experience / Energy and persist the selected mode (A12, B19); convert normal memories in inventory order (A13).

### Files the plan touches

| Kind | Path |
|---|---|
| New | `game/com/rs/game/player/client/Native950DivinationAssets.java` |
| New | `game/com/rs/game/player/client/Native950DivinationProducts.java` |
| New | `game/com/rs/game/player/client/Native950DivinationWeaveAcceptance.java` |
| New | `resources/native950/divination-fourthpass-950.properties` (pins) |
| New | `resources/native950/divination-weave-950.tsv` (weave rows) |
| New | `resources/native950/divination-elder-spawns-950.tsv` |
| New | `tests/modern947/Native950DivinationTablesTest.java` |
| Edit (own) | `game/com/rs/game/player/client/Native950Divination.java` |
| Edit (own) | `game/com/rs/game/player/client/Native950RunecraftingDivinationAcceptance.java` |
| Edit (own) | `content/com/rs/game/player/actions/divination/WispInfo.java`, `MemoryInfo.java`, `DivinationHarvest.java`, `DivinationConvert.java`, `Wisp.java` |
| Edit (shared — keep minimal) | `game/com/rs/game/player/client/Native950Interactions.java` (rift options 3/4; ~2 lines), `Native950DevelopmentCommands.java` (one `case` + help line), `Native950SkillProgress.java` (version-5 tail block, 1 byte) |
| Do not touch | `resources/native950/runecrafting-divination-assets-950.properties` (shared with Runecrafting), `data/npcs/spawns.json`, `Skills.java` |

### Acceptance checks to add (summary)

1. 13 colony rifts admitted (2571 ×11, 87306 ×1, 66522 ×1); non-rift transform refused.
2. Every weave row: level gate, missing-input refusal, exact input consumption incl. each alternative, exact output count, exact XP, full-backpack/overflow/cancellation safety.
3. Elder boon (31325) unlock, cost, alternatives (31312 / 29320), duplicate refusal; 12-slot legacy snapshot still loads.
4. Spring transformation, expiry, respawn; harvest cannot continue on an expired spring.
5. Energy quantity at levels 44/45/74/75; harvest XP per tier; memory XP per tier; enhanced ×1.25; boon ×1.1; enriched ×2.
6. Crit above 100 % yields two enriched memories; milestone bonuses at 39/59/79/99.
7. Elder tier harvest/convert at level 75; level-74 refusal.
8. Rift empowerment to 100 %, enriched wisp spawn, guaranteed enriched memory, Memory Overflow, 2-minute despawn.
9. `verifyCacheBindings()` passes against all new pins with the real colony tiles.
10. Regression: the whole existing `Native950RunecraftingDivinationAcceptance` body, plus `Native950DivinationBoonsTest`, `Native950DivinationHarvestPauseTest`, `Native950RunecraftingDivinationTest`.

---

## 6. Counts

* **Inaccuracies (A): 17** (2 critical, 4 high, 6 medium, 5 low) — plus 25 stale rows itemised in §2.2 under A15.
* **Missing content (B): 19** (3 high, 8 medium, 8 low) — the largest single item is B2, ~94 weave products on an already-bound native surface.
* **Out of reach (C): 10.**
