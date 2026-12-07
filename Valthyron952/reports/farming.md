> 2026-09-19 update: the scarecrow, compost-bin and leprechaun limitations below describe the earlier fourth pass. Shared leprechaun storage/noting, the modern shared compost mound and independent scarecrow placement/protection are now implemented and pass actual-cache encrypted acceptances. See [the TOP50 world checkpoint](top50-world-2026-09-19.md) for exact coverage, tests and remaining limits.
# Farming — fourth-pass implementation (950RevTest, skill id 19)

Worktree `temp/skills4/wt/farming`, branch `skill/farming`, baseline `c1c2df5`.
Specification: `reports/farming-audit.md` (this branch's audit stage). Read that first; this file
records what was actually built, the evidence for every value, the exact commands and results, the
persistence change, and every gap and approximation that remains.

---

## 1. Sources

### 1.1 Wiki (RS3, `https://runescape.wiki`)

Cached wikitext under `temp/skills4/wiki/farming/`. The pages this implementation relies on, value
by value:

| Page | What it settled |
|---|---|
| [Farming](https://runescape.wiki/w/Farming) | growth cycles and the 5-minute window model (§1.1 of the audit); harvest lives and the `statRandom`/`ChanceToSave` formulas; the low/high modifier table (magic secateurs +10 % to both, amulet of nature +8 % to high only, ring of whispers +1 additive point, amulet and secateurs do not stack); disease, cure, watering, gardener payment and immunity rules; the flower-patch protection table; the flower-harvester ranks; the crop/master farmer outfit life-saving roll |
| [Seeds](https://runescape.wiki/w/Seeds) and every `<crop> seed` page | per-crop level, seed count, cycles × cycle length, plant/harvest/check XP, harvest lives, max harvest actions, yield per harvest, regrow, low/high, produce, gardener payment |
| `bucket('infobox_seed')` (the dataset `Module:Farming yield calculator` reads) | the primary table, flattened to `reports/farming-wiki-seedbucket.tsv` (147 seeds). Where the prose `Seeds` page disagrees with the per-seed `{{Infobox Seed}}`, the bucket wins (audit §1.4) |
| [Module:SkillUtils/SeedData](https://runescape.wiki/w/Module:SkillUtils/SeedData) | the low/high pairs |
| [Module:SkillUtils/HarvestBuffs](https://runescape.wiki/w/Module:SkillUtils/HarvestBuffs) | which buffs are player-owned-farm ranks rather than ordinary training (see §6) |
| [Compost](https://runescape.wiki/w/Compost), [Supercompost](https://runescape.wiki/w/Supercompost), [Ultracompost](https://runescape.wiki/w/Ultracompost) | 18 / 26 / **34** base XP and +1/+2/+3 harvest lives |
| [Seed dibber](https://runescape.wiki/w/Seed_dibber), [Gardening trowel](https://runescape.wiki/w/Gardening_trowel), [Secateurs](https://runescape.wiki/w/Secateurs), [Magic secateurs](https://runescape.wiki/w/Magic_secateurs), [Watering can](https://runescape.wiki/w/Watering_can), [Plant cure](https://runescape.wiki/w/Plant_cure), [Rake](https://runescape.wiki/w/Rake), [Spade](https://runescape.wiki/w/Spade) | the tool identities |
| [Plant pot](https://runescape.wiki/w/Plant_pot), [Sapling](https://runescape.wiki/w/Sapling), [Seedling](https://runescape.wiki/w/Seedling) | the pot → seedling → watered seedling → sapling chain |
| [Weeds](https://runescape.wiki/w/Weeds) | 4 Farming XP per weed, three weeds per patch |
| [Farming/Patch locations](https://runescape.wiki/w/Farming/Patch_locations) | which farms exist and which flower patch is adjacent to which allotments |
| the per-patch pages (`Allotment patch`, `Herb patch`, `Flower patch`, `Hops patch`, `Bush patch`, `Tree patch`, `Fruit tree patch`, `Cactus patch`, `Mushroom patch`, `Nightshade patch`, `Calquat patch`) | which families use lives, which accept a watering can, which are pruned, which a gardener will watch |

### 1.2 950 cache

`dumps/items.txt`, `dumps/objects.txt`, and the probe output committed under `reports/`:

| File | What it holds |
|---|---|
| `reports/farming-items-probe.txt` | 260 rows: every seed, sapling, seedling, produce and tool with its 950 name, stackability, cache Farming level (param 771/23) and SHA-256 |
| `reports/patch-scan.txt` | 57+ patch base objects with varbit, parent varp, bit range, morph count, size |
| `reports/patch-morphs-compact.txt` | the decoded varbit → morph bands per patch base: growth, watered, ready, diseased, dead, check-health, pick and stump values |
| `reports/world-scan.txt`, `reports/farming-patch-locations.tsv` | 993 real world locations of every patch object, with regions |
| `reports/defs.txt` | farmer / gardener / tool-leprechaun NPC definitions |
| `reports/farming-patches-probe.txt` | the object/varbit/varp SHA-256 pin run, with two spot checks that reproduce the first-pass pins byte for byte |

Probes (all committed under `tools/`, reproducible):

```
source <project>/temp/skills4/tools.sh
s4_probe farming .../tools/Native950FarmingFourthPassProbe.java Native950FarmingFourthPassProbe items
s4_probe farming .../tools/Native950FarmingFourthPassProbe.java Native950FarmingFourthPassProbe patches
s4_probe farming .../tools/Native950FarmingFourthPassProbe.java Native950FarmingFourthPassProbe stages 8550
s4_probe farming .../tools/FarmingPinProbe.java FarmingPinProbe compare
s4_probe farming .../tools/FarmingPinProbe.java FarmingPinProbe pins
```

`tools/farming_build_tables.py` regenerates `farming-crops-950.tsv` and `farming-stages-950.tsv`
from the wiki bucket plus the decoded morph bands; `tools/farming_seeds_extract.py` and
`tools/farming_bucket_to_tsv.py` produce the two wiki extractions.

---

## 2. What changed

### 2.1 Data

| File | Before | After |
|---|---|---|
| `resources/native950/farming-crops-950.tsv` | 35 rows, 10 columns | **77 rows, 23 columns**: `seed type level produce plantXp harvestXp growMinutes seeds growthValues cycles cycleMinutes checkXp low high maxPicks yieldPerPick regrowMinutes sapling seedling wateredSeedling protectPayment produceAlternatives patchFilter` |
| `resources/native950/farming-patches-950.tsv` | 19 rows, 2 columns (allotment, hops, flower, 3 herb) | **59 rows, 3 columns**: `objectId familyType neighbourFlowerPatch`, covering 11 families |
| `resources/native950/farming-stages-950.tsv` | — | **new**, 77 rows: `seed growth ready watered diseased dead check stump pickBase`, the decoded 950 morph bands per crop |
| `resources/native950/farming-fourthpass-950.properties` | — | **new**, 2 085 pins in 2 089 lines (4 header comments): 220 `item.*`, 1 781 `object.*` (patch bases and every morph they transform to), 61 `varbit.*`, 23 `varp.*`. The first-pass `farming-construction-assets-950.properties` is shared with Construction and was **not** touched |
| `resources/native950/ui-bindings-950.json` | 50 vars | **107 vars**: one contiguous insertion adding the 40 fourth-pass patch varbits and their 17 parent varps |

New crop families and rows (all 42 new rows verified against the bucket and the cache):
gout tuber, spirit weed, arbuck, bloodweed (Wilderness only), wendlewick, grapevine, reed, godly
grapevine, snape grass, sunchoke, fly trap, white lily, starbloom; the five tree crops, the seven
fruit trees, the seven bushes (redberry, cadava, dwellberry, jangerberry, whiteberry, poison ivy and
barberry), three cacti, four mushrooms, cave nightshade and calquat. Final family counts in
`farming-crops-950.tsv`: 10 allotment, 5 tree, 11 hops, 8 flower, 7 fruit tree, 7 bush, 20 herb,
4 mushroom, 1 nightshade, 3 cactus, 1 calquat = 77 rows.

### 2.2 Code

| File | Change |
|---|---|
| `game/com/rs/game/player/client/Native950Farming.java` | 118 → 651 lines. Every mechanic below |
| `game/com/rs/game/player/client/Native950FarmingPatches.java` | **new**, 223 lines. This skill's pin store, the per-family retail rules, the decoded stage bands, the flower protection table and the flower-harvester ranks |
| `game/com/rs/game/player/client/Native950FarmingFourthPassAcceptance.java` | **new**, 513 lines. The fourth-pass acceptance program |
| `game/com/rs/game/player/client/Native950SkillProgress.java` | version 4 → 5, see §4 |
| `game/com/rs/game/player/client/Native950DevelopmentCommands.java` | `;;nxt farming`, `;;nxt trees`, `;;nxt fruit` plus a supply helper |
| `game/com/rs/game/player/client/Native950FarmingConstructionAcceptance.java` | repaired for the dibber, the wider catalogue and the new families. Every original assertion is kept verbatim, but its per-crop plant/harvest loop now iterates only the harvest-life families (allotment, hops, herb) at its three stations: its `harvested == saved.harvestRemaining` assertion is meaningless for the predetermined-yield families, which `Native950FarmingFourthPassAcceptance` covers for all 77 rows instead |
| `game/com/rs/game/player/client/Native950FarmingRoutingAcceptance.java` | repaired for the dibber and for varp 23 now carrying four herb slices; added varps 10, 11 and 17 |
| `tests/modern947/Native950FarmingStateTest.java` | 9 → 17 tests |
| `tests/modern947/Native950SkillProgressTest.java` | two byte offsets repaired for the version-5 suffix, plus one new assertion |
| `tests/modern947/Native950BindingsTest.java` | the fake cache gained the 40 new farming varbit decodes |

`Native950Interactions.java` was **not** changed: `isPatch` / `accepts` / `handle` / `acceptsItem` /
`use` and the morph-id → base-object hook already cover every new option and item, so only the
whitelists inside `Native950Farming` moved.

### 2.3 Mechanics, with the evidence for each

| Mechanic | What it does now | Evidence |
|---|---|---|
| **Planting tool** | seeds are planted with the **seed dibber 5343**; the **gardening trowel 5325** plants saplings and fills plant pots | item 5325 = `Gardening trowel`, 5343 = `Seed dibber` in the cache (`reports/farming-items-probe.txt`); [Seed dibber](https://runescape.wiki/w/Seed_dibber). `toolbelt-950.json` slot 46 already carries 5343 as a default belt row |
| **Growth** | discrete windows: `next = (anchor / period + 1) * period` with `period = cycleMinutes × 60 000 ms`. Every period in use (5/10/20/40/80/160/320 min) divides a day, so epoch alignment **is** midnight-UTC alignment. Growth continues while logged out | [Farming#Growth cycles](https://runescape.wiki/w/Farming) |
| **Disease** | one roll per growth window instead of a stage advance; a diseased crop cannot advance and dies on the next window; the dead morph offers `Clear` | [Farming#Disease](https://runescape.wiki/w/Farming); the cache has explicit diseased and dead morph bands for every crop (`reports/patch-morphs-compact.txt`) |
| **Cure** | **plant cure 6036** (returns the bucket) for allotment/herb/flower/hops/nightshade/cactus/mushroom; **secateurs 5329 or magic secateurs 7409, "Prune"** for tree/fruit tree/bush/calquat. Each is refused on the other family | [Farming#Disease](https://runescape.wiki/w/Farming) |
| **Watering** | allotment, hops and flower only; watering cans 5333–5340 lose exactly one charge (5333 → empty 5331), the magic watering can 18682 is unlimited; sets the watered morph band and suppresses the disease roll for that one window, then clears | [Farming#Watering](https://runescape.wiki/w/Farming); the watered bands are `+64` on the allotment/hops/flower varbits (`reports/patch-morphs-compact.txt`) |
| **Gardener payment** | using the published payment produce on the patch pays the gardener and makes the crop immune for its life; herb, flower, mushroom and nightshade patches refuse | [Farming#Payment to gardeners](https://runescape.wiki/w/Farming); payments from the bucket's `protections` column |
| **Flower adjacency** | a fully grown marigold protects potatoes, onions and tomatoes; rosemary cabbages; nasturtium watermelons; white lily and starbloom every allotment. The adjacency is the third column of `farming-patches-950.tsv` | [Farming#Flower patch](https://runescape.wiki/w/Farming); adjacency taken from the real 950 world locations — Falador 7847 ↔ 8550/8551, Catherby 7848 ↔ 8552/8553, Ardougne 7849 ↔ 8554/8555, Morytania 7850 ↔ 8556/8557, and 136763 ↔ 136786/136787 (same region and coordinates in `reports/farming-patch-locations.tsv`) |
| **Harvest lives** | base 3 lives, +1/+2/+3 per compost tier. `statRandom = floor(low·(99−L)/98) + floor(high·(L−1)/98)` with `L = min(level, 99)`; a d256 roll `> statRandom` loses a life. Verified against the wiki's own worked example (potato at 50 → 140; with magic secateurs → 154) | [Farming#Low/high pairs](https://runescape.wiki/w/Farming), [Module:SkillUtils/SeedData](https://runescape.wiki/w/Module:SkillUtils/SeedData) |
| **Low/high modifiers** | magic secateurs 7409 (+10 % to both, from backpack, tool belt or equipment); equipped amulet of nature 6040 (+8 % to the **high** value only); the two never stack — only the larger applies; an equipped ring of whispers 39431 adds one further percentage point to whichever bonus is in force and does nothing on its own | [Farming#Modifiers](https://runescape.wiki/w/Farming). **This corrects the audit**, which said +5 % to both for the amulet and +3 % for the ring |
| **Predetermined yields** | flowers 3 per pick, bushes 4 picks, fruit trees 6, calquat 6, cactus 3, mushrooms 6/9, stinkshroom 1 × 45, tombshroom 1 × 20 | bucket `max_harvest_action` × `yield_per_harvest` |
| **Flower harvester ranks** | marigolds, rosemary and nasturtiums yield 3, **6 from Farming 35, 9 from 55, 12 from 65**; every other flower keeps its published yield | [Farming#Flower patch](https://runescape.wiki/w/Farming) ("6 are harvested per patch at level 35, 9 at level 55, and 12 at level 65") |
| **Check-health** | trees, fruit trees, bushes, cacti and calquats award their whole (large) XP once at `Check-health`, which also fills the pick counter; a second check pays nothing | bucket `check_experience`; the cache has a dedicated check morph value per crop |
| **Chop and stump** | a checked tree can be chopped, leaving the stump morph, which a spade clears | the cache stores a stump morph for every tree and fruit tree |
| **Regrowth** | bushes, fruit trees, cacti and calquats refill one pick per `regrow` window (20 or 40 min) and never exceed `maxPicks` | bucket `regrow` |
| **Raking** | three weeds, **4 Farming XP each**, one 2-tick iteration per weed; the patch clears on the third | [Weeds](https://runescape.wiki/w/Weeds); the weed band is three discrete steps on every family |
| **Compost** | 6032 / 6034 / 43966 → rank 1/2/3, **18 / 26 / 34** base XP, returns bucket 1925, upgrade-only, may be applied before or while growing without resetting the clock | [Ultracompost](https://runescape.wiki/w/Ultracompost) `skill1exp = 34` |
| **Plant-pot chain** | empty plant pot 5350 + trowel on a patch → pot of soil 5354 (no XP); tree/fruit-tree/calquat seed + pot of soil + trowel at the crop's level → seedling, **1.0 XP**; seedling + watering can → watered seedling, **1.0 XP**; the next unconditional 5-minute window promotes it to the sapling | the cache stores the whole chain under production category 21: `2640=21`, `2645=<level>`, `2650=5325`, `2656=<seed>` / `2655=<seedling> 2656=5333`, `2697=10` (XP×10 → 1.0). Decoded rows in `reports/farming-items-probe.txt`, `== SAPLINGS ==` |
| **Harvest animations** | 2282 herb, 2292 flower, 2280 fruit, 2281 bush, 830 spade | 910-verified sequence ids, all present in the 950 cache |
| **XP-only crops** | sunchoke 28261, fly trap 28260, prickly pear 28259 and barberry 28266 have `produce = 0`: the harvest action grants XP and no item | bucket `crop = Experience` |
| **Disease immunity** | poison ivy 5106 never becomes diseased | [Farming#Immunity](https://runescape.wiki/w/Farming). The article's other permanently immune crops (evil turnip, money tree, harmony pillar, Trollheim herbs) are not in this port's crop table; the achievement-gated immunities (Wilderness herbs, desert cacti, Canifis and City of Um mushrooms, the Pharm Ecology relic) need an achievement system this port does not have |
| **Produce tables** | godly grapevine 28264 rolls evenly among its three published grapes (28309 Guthix / 28310 Saradomin / 28308 Zamorak, the `produceAlternatives` column). Reed 28263 always yields its `crop1` toad egg sac 28312: the wiki's other two reed outputs (swamp tar "Common", green salamander "Rare") are rarity rows with no published rate, so inventing a split was refused | bucket `crop` field; [Reed seed](https://runescape.wiki/w/Reed_seed), [Godly grapevine seed](https://runescape.wiki/w/Godly_grapevine_seed) |
| **Varbit publication** | `refresh(Player)` recomputes all 59 patch varbits and force-sends each changed parent varp; the 17 new parents are now declared in `ui-bindings-950.json` so the allow-list resolver delivers them | every varbit is the `configFileId` of its patch object and every parent is that varbit's cache `baseVar`; both are SHA-256 pinned |

### 2.4 Shared files touched, and how minimally

* `resources/native950/ui-bindings-950.json` — **one contiguous insertion** of 57 entries (40 varbits +
  17 varps) directly after `farming_patch_8152`; nothing existing was reordered or reformatted.
  Without it the new families' varbits are rejected by the allow-list resolver
  (`[Valthyron952] UI bindings: varp 17 has no 950 binding`) and no tree, bush, cactus, mushroom,
  nightshade, calquat or fruit-tree patch could be shown to the client at all. Each entry declares
  the base varp and bit range exactly as the 950 cache decodes it (`reader.varbit(id)`), so a
  re-dumped cache that moved a varbit rejects the table instead of writing the wrong bits.
* `game/com/rs/game/player/client/Native950SkillProgress.java` — the version-5 block only (§4).
* `game/com/rs/game/player/client/Native950DevelopmentCommands.java` — three `case` labels, one
  helper method and one help line.
* `tests/modern947/Native950BindingsTest.java` — 44 lines appended to the fake cache's varbit table,
  in one block after the existing farming varbits.
* `tests/modern947/Native950SkillProgressTest.java` — two byte offsets (13 → 17 and `length-2` →
  `length-6`) that the version-5 suffix moved, plus one new assertion covering the new bytes.

`Skills.java`, `Player.java`, `Native950Interactions.java`, `Native950Production*.java`,
`Native950Bootstrap.java` and `farming-construction-assets-950.properties` were **not** modified.

---

## 3. Audit items and their outcome

### 3.1 Inaccuracies (audit §2) — all 20 fixed

A1 seed dibber 5343 · A2 ultracompost 34 · A3 ranarr 21.5 · A4 asgarnian 10.5 · A5 avantoe 54.5 ·
A6 wergali harvest 51.5 · A7 hops 4 seeds except jute 3 · A8 wildblood 8 × 10 min · A9 flowers yield
3 · A10 one XP award per flower pick · A11 retail `statRandom` · A12 documented (see §5) ·
A13 discrete growth windows · A14 4 XP per weed · A15 Canifis herb patch 8153 · A16 the full
item whitelist · A17 compost before or during growth · A18 `Inspect` now reports stage, watering,
protection, disease, picks and regrowth · A19 per-family harvest animations · A20 the pick ceiling
is the crop's own `maxPicks × yieldPerPick` (45 for stinkshroom) rather than a flat 3.

### 3.2 Missing content (audit §3)

Implemented: all 14 missing crops except the scarecrow placement; all 11 buildable patch families
(tree, fruit tree, bush, cactus, mushroom, nightshade, calquat, the F2P potato patch, and the extra
allotment/herb/flower locations); and 17 of the 19 missing mechanics — disease, plant cure,
pruning, watering, check-health, gardener payments, flower adjacency, the seed dibber, the plant-pot
chain, magic secateurs, the amulet of nature and ring of whispers, the flower-harvester ranks,
regrowth, the produce tables, the XP-only crops and `;;nxt farming`.

### 3.3 Deferred, with the reason

| Item | Priority | Why it is not built |
|---|---|---|
| Scarecrow placement (6059) | medium | The saved plot keys its state on a crop row, and a scarecrow is not a crop: it would need a crop row with no seed, no plant XP and its own morph value 36 on the flower patch, which breaks the `farming-crops-950.tsv` invariants that `valid(Plot)`, the acceptance and the unit tests rely on. The patch answers with an explicit message instead. Its only gameplay effect — keeping birds off sweetcorn — is a disease-equivalent shield that the flower adjacency already models for the other five allotment crops |
| Compost bins 7836–7839, 66577 | medium | Needs a timed multi-item container per bin plus its own varbit state; out of scope for this pass. Compost itself is fully implemented from items |
| Tool leprechaun (3021/3121/4965) | medium | Tool storage, produce noting and the compost shop need a bound storage interface; none is declared in `ui-bindings-950.json` |
| Crop / master farmer outfit life-saving roll | low | A second 5 %/10 % roll after a failed life roll (never on the last life). Needs the outfit-piece equipment set, which this skill does not own |
| Plant power (multi-seed herb patches) | low | Needs the herb patch's `Configure` interface (option 5), which has no 950 binding |
| Level-dependent rake success roll | low | The wiki publishes no rate; the XP total and weed count are already correct |
| Elder, spirit and money trees | low | Tree-family code exists; the rows were not added because a grown spirit tree is a transport node and the money tree needs level 119 content |
| Everything in audit §4 | — | Unchanged: the Farming guide and `Configure` interfaces, the player-owned farm, Herblore Habitat, quest-locked patches, the spirit-tree network, Seedicide/Rapid Growth/Fertile Soil/Cure Plant/Remote Farm, Vinesweeper and Livid Farm, farming contracts, the wishing-well bush |

---

## 4. Persistence

`Native950SkillProgress.encode()` now writes version **5**; `decode()` accepts versions **1–5**.
Versions 1–4 are read exactly as before and produce plots with `flags = 0, cycleAt = 0`, which the
growth code treats as "anchored on `plantedAt`, stage 0" — an old save simply resumes growing.

The new bytes are one clearly delimited block **appended at the very end** of `encode()`, after the
toolbelt:

```
int   count            // must equal the plot count written earlier, else the save is rejected
repeat count times, in the same order as the version-1..4 plot list:
  int  flags           // bit 0 diseased, 1 dead, 2 watered, 3 protected (gardener paid),
                       // 4 check-health done, 5 chopped,
                       // bits 6-12  picks remaining (0..127),
                       // bits 13-20 growth stage (0..255),
                       // bits 21-31 reserved, always zero
  long cycleAt         // epoch millis of the last processed growth or regrowth window; 0 when unplanted
```

Total added: `4 + 12 × plots` bytes (0 extra bytes for a character with no patches). `MAX_BYTES`
(12 288) and `MAX_PLOTS` (256) are unchanged; 256 plots cost 3 076 of those bytes.

Validation, all in `Native950Farming.valid(Plot)` and the decoder:
`(flags & ~0x1FFFFF) == 0`; `0 <= cycleAt < 4102444800000`; `stage <= crop.cycles`;
`picks <= max(1, crop.maxPicks)`; `DEAD` and `DISEASED` are never both set; an unplanted plot must
have `flags == 0 && cycleAt == 0`; the extension count must match the plot count.
Round-trips are covered by `Native950FarmingStateTest.plotStateRoundTripsThroughVersionFiveAndVersionFourStillDecodes`.

No player file was written or migrated. The merge step consolidates all version-5 additions into one
layout; this block is self-contained and order-independent within that consolidation.

**Deliberately not persisted:** the pending watered-seedling promotion window. It lives in one
bounded temporary attribute (`native950.farming.seedlings`, a single `long`). A login holding a
watered seedling re-arms the next window on the first `refresh`, so nothing is ever stranded — the
only cost is that a promotion can slip by at most one 5-minute window across a logout.

---

## 5. Local approximations, stated plainly

1. **Per-cycle disease probability.** The wiki does not publish it and the cache does not store it.
   `diseaseStrikes` uses the original 910 `FarmingManager` precedent: `1/(7+1)` per growth window,
   improved to `1/15`, `1/41` and `1/81` for compost, supercompost and ultracompost. Watering, a paid
   gardener, and an adjacent protective flower each suppress the roll entirely — those three rules
   are published ([Farming#Disease protection](https://runescape.wiki/w/Farming)); the *number* is
   not. One further rule is **also unsourced**: `advance` never diseases on the last growth window
   (`lastStage` in `Native950Farming.advance`). The article only says disease happens "instead of the
   crop advancing a growth stage", which would allow it on the final advance too; exempting that one
   window is a deliberate local choice, taken because a fully grown crop plainly cannot be diseased
   and because it keeps a crop the player is about to harvest from dying unattended.
2. **The harvest-lives roll happens once, at planting.** Retail rolls per harvest action, so a level
   gained or magic secateurs picked up mid-harvest changes later rolls (audit A12). The saved-plot
   format stores a single `harvestRemaining`, and changing that is a save-format change with no
   gameplay benefit at a fixed level. The *distribution* is exactly retail: the same `statRandom`,
   the same d256, the same loop, evaluated with the level and modifiers held at planting time.
   Compost applied later adds lives with a second correctly-parameterised roll.
3. **Wendlewick hops (60670) low/high.** `{{Infobox Seed}}` gives `harvestLife = 3` and `5 × 10`
   cycles but publishes neither a harvest XP nor a low/high pair. The pair is borrowed from jute
   (the nearest published hops crop): `low 113 / high 180`. The harvest XP is left at **0** rather
   than invented — harvesting wendlewick currently awards no XP, exactly as the wiki shows.
   Recorded in `tools/farming_build_tables.py` `OVERRIDES`.
4. **Growth-window alignment.** Retail aligns windows to midnight UTC. Every cycle length this port
   actually uses (5, 10, 20, 40, 80 and 160 minutes — see the `cycleMinutes` column of
   `farming-crops-950.tsv`) divides 86 400 000 ms exactly, so aligning on the epoch (itself a
   midnight UTC) is the same alignment. The 320-minute (spirit tree) and 640-minute (money tree)
   cycles do **not** divide a day — the wiki says the 320-minute cycle repeats only on the second
   midnight — so epoch alignment would be wrong for them; neither crop is implemented, and adding one
   would need a two-day anchor rather than `(anchor / period + 1) * period`.
5. **Growth-tick reset on login.** Retail resets the player-side growth tick on login, logout and
   world hop, which can cost a player up to one window. This port computes growth from wall-clock
   windows instead, so a logged-out character's crops advance on schedule. This is *more* generous
   than retail by at most one window per session.
6. **Gardener payment is made by using the produce on the patch**, not through an NPC dialogue tree.
   The G.A.G. NPCs exist (`reports/defs.txt`) and carry a `Pay` option, but wiring their dialogue adds
   no mechanic; the payment item, amount and effect are the published ones.
7. **`Guide` (patch option 4) and `Configure` (herb option 5)** print the same detailed status text as
   `Inspect`. Neither interface has a 950 binding (audit §4).
8. **`MAX_HARVEST = 60` still caps a lives crop's harvest.** Retail's yield above the minimum is
   unbounded (a negative binomial with no ceiling). The cap is inherited unchanged from the first
   pass and is only reachable by the best combination in the table — potatoes at 99 with ultracompost,
   magic secateurs and a ring of whispers truncate about 0.6 % of their rolls. Raising it would widen
   the saved `harvestRemaining` bound, so it was left alone.
9. **Audit correction.** The audit's §1.2 and §3.3 rows for the amulet of nature (+5 % to both) and
   the ring of whispers (+3 %) are wrong; the wiki gives +8 % to the *high* value only, no stacking
   with magic secateurs, and +1 additive percentage point for an equipped ring. The implementation
   follows the wiki. Similarly, the audit filed the flower-harvester ranks under
   `Module:SkillUtils/HarvestBuffs`, whose `farmer_flower` rows are player-owned-farm ranks; the
   ordinary 35/55/65 ranks come from the `Farming` article itself and are implemented.

---

## 6. Commands run, and their results

```
source <project>/temp/skills4/tools.sh

s4_compile farming
    -> exit 0, zero errors, zero warnings

s4_run farming com.rs.game.player.client.Native950FarmingFourthPassAcceptance
    -> PASS Farming fourth pass: 77 crops, 59 patches, 1778 checks, XP rate 3.5.
       No account save, listener or authentication.
       (The PASS is deterministic; the assertion COUNT is not - it is 1778 or 1779 depending on
       how many harvest actions the planting roll produces for the lives crops.)

s4_run farming com.rs.game.player.client.Native950FarmingConstructionAcceptance
    -> PASS Farming/Construction: 77 crops, 45 flatpacks, 4497 engine ticks, 5503 checks.
       No account save or network listener.
       (Same caveat: the tick and assertion counts move with the planting roll - 4497/5503 and
       4597/5604 were both seen - while the PASS itself is deterministic.)

s4_run farming com.rs.game.player.client.Native950FarmingRoutingAcceptance
    -> PASS actual VARP_SMALL/LARGE for all 59 crop slices and their parents; encrypted 950 morph
       Rake/seed Use/Harvest/stale-actor, distant approach, Construct/quantity menu,
       real materials/output and skill XP
    -> PASS: 122 pinned additional recipes, 220 original engine ticks, 476 decoded
       encrypted950 frames; no account file, listener or authentication

s4_test farming Native950FarmingStateTest
    -> OK (17 tests)

# these three live in package modern947, so they are run directly rather than through s4_test
java ... org.junit.runner.JUnitCore modern947.Native950SkillProgressTest
    -> OK (11 tests)
java ... org.junit.runner.JUnitCore modern947.Native950BindingsTest
    -> OK (13 tests); "UI bindings: loaded 9 slots, 11 interfaces, 107 vars, 138 scripts, 7 ops"
java ... org.junit.runner.JUnitCore modern947.Native950DevelopmentCommandsTest
    -> OK (2 tests)
java ... org.junit.runner.JUnitCore modern947.Native950DevelopmentCommandWireTest
    -> OK (2 tests)

bash <project>/temp/skills4/check-eol.sh farming
    -> --- 0 rewritten file(s) found

# Cross-skill regression sweep, because ui-bindings-950.json and Native950SkillProgress are shared:
# all 40 acceptance programs that pass on the unchanged baseline (temp/skills4/baseline-acceptance-batch.json)
# were re-run against this branch.
for m in <the 40 baseline-passing probes>; do s4_run farming com.rs.game.player.client.$m; done
    -> 40/40 exit 0. The seven programs listed as already failing at the baseline
       (Crafting routing, Fishing/Cooking, Mining, Production, Production second pass,
       Skilling, Smithing) were not run and are unchanged; none belongs to Farming.
```

That sweep also caught a flakiness this pass introduced: `Native950FarmingRoutingAcceptance` and the
full-backpack case of `Native950FarmingConstructionAcceptance` restored a ripe crop by back-dating
`plantedAt` and letting `advance` replay the windows. With disease now rolled per window, roughly a
third of runs reached the diseased morph instead of the ripe one. Both fixtures now restore the
grown, gardener-protected state explicitly; the routing program was then run five more times and the
other two three more times, all passing.

The fourth-pass acceptance covers, for **every one of the 77 crop rows**: the level gate refusing and
consuming nothing, the exact published seed count, the exact published plant XP, the stored seed, a
resolvable morph at every growth stage, the single check-health award (and that a second check pays
nothing), chop → stump → spade for trees, and a harvest that yields exactly the expected produce for
exactly the published XP per action and then empties the patch. It then covers the seed dibber with
an emptied tool belt, compost XP and the downgrade refusal, watering (charge, morph, repeat refusal,
cycle expiry, herb refusal), disease (morph, blocked growth, cure rules in both directions, death,
XP-free clear), gardener payment (underpayment refused, immunity, herb refusal), bush regrowth
(one pick per window, never above the ceiling), the whole plant-pot chain with its two 1.0 XP awards,
the flower-harvester ranks and the flower adjacency table, and the published `statRandom` values.

XP is asserted **exactly**: the account rate is measured once from the first award (it is 3.5 here)
and every later award must equal `base × rate` to within 1e-9 relative.

---

## 7. Remaining gaps

* The three low-priority tree families (elder, spirit, money) have code support but no crop rows.
* The scarecrow, compost bins and the tool leprechaun are the three medium-priority mechanics not
  built; §3.3 gives the reason for each.
* The per-cycle disease probability is the one *number* in this implementation that is not sourced,
  and the "no disease on the last growth window" rule is the one *rule* that is not (both §5.1).
* Wendlewick's harvest XP is 0 because the wiki publishes none (§5.3).
* Cutting willow branches from a fully grown farmed willow with secateurs
  ([Secateurs](https://runescape.wiki/w/Secateurs), [Willow seed](https://runescape.wiki/w/Willow_seed)
  `crop1name = Willow branch`) is not implemented: a grown tree currently only pays its Check-health
  XP and can then be chopped. The wiki publishes no XP for the cut, so no XP value was invented.
* `Guide` and `Configure` remain chat text until their interfaces are bound.
* Farming contracts (`content/.../skillingcontracts/impl/FarmingContractList.java`) remain present
  but unrouted, as at the baseline.
