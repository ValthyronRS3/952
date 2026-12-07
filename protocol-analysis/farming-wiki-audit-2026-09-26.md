# Farming RS3-wiki audit (2026-09-26)

Scope: everything the current RS3 wiki says Farming contains, compared with the live Valthyron952 source at baseline
4d74789 (scratch repo `temp/farming/repo`). Wiki pages fetched 26 Sep 2026 into `temp/farming/wiki/`; the full seed
dataset is `bucket('infobox_seed')` (147 rows, `temp/farming/data/seedbucket.json`), diffed by `data/compare.py`
(`data/compare.txt`). The patch census of the 950 cache is `out/patch-census.txt`; morph bands `out/stages-new.txt`.

Legend: MATCH / WRONG (value or rule fix) / MISSING (feature) / OUT-OF-REACH (reason given).

## Seed values (bucket vs `farming-crops-950.tsv`)

| Result | Rows |
|---|---|
| MATCH | 68 of the 77 existing rows: level, plant/harvest/check XP, seed count, cycles, cycle length, regrow, picks, yield, produce and payment all equal the bucket |
| MATCH (cosmetic) | 9 rows differ only in how "no produce" is spelled (trees `None`, sunchoke/fly trap/prickly pear/barberry `Experience`) |
| WRONG | willow: the bucket's produce is `Willow branch`; the port gave nothing |
| MISSING | 8 crops of the 120 update in existing patches: dragonfruit, golden dragonfruit (cactus); avocado, mango, lychee (bush); ciku, guarana, carambola (fruit tree) |
| MISSING | special patch crops placed in the 950 map: spirit tree (4 patches), elder tree, money tree, crystal tree, evil turnip, Herblore Habitat red/blue/green blossoms, erzille/argway/ugune/shengo/samaden vine herbs, lergberry/kalferberry vine bushes |
| OUT-OF-REACH | Dungeoneering farming patches (Daemonheim seeds), Arc berry planter (Tuai Leit not placed / no Arc systems), jade vine (a combat NPC grown from the patch), vile blooms on fertile soil (Anachronia combat spawns), harmony moss (harmony pillars: Prifddinas pillar system), Garden of Tranquillity, Kelda hops and blindweed (quest-only patches, not on the surface map), white tree shoots |

Low/high pairs: every existing pair matches `Module:SkillUtils/SeedData`; the vine herbs' pairs come from the same module.

## Mechanics

| Item | Result | Wiki | Note |
|---|---|---|---|
| Growth windows (5-minute windows, midnight UTC) | MATCH | Farming#Growth cycles | 320/640-minute cycles repeat every 2/4 days; epoch alignment gives the wiki's table |
| Disease kills an uncured crop | WRONG | Farming update history, 7 Nov 2022: "The contents of the patches will no longer die. Instead, the diseased patch will remain in this state until cured." | fourth pass predates the rule |
| No disease on the final growth window | WRONG | Farming#Disease: "instead of the crop advancing a growth stage" | the fourth pass called this an unsourced local choice |
| Harvest-life roll once at planting | WRONG | Farming#Low/high pairs / Full formulation: one roll per harvest action | also needed for the outfit save roll |
| Crop / master farmer life save (5% / 10%, never the last life) | MISSING | Farming#Modifiers, Crop farmer outfit | |
| Modifiers: secateurs and amulet never stack; ring useless alone | WRONG | Magic secateurs trivia, Amulet of nature, Ring of Whispers (6 May 2025 Game Jam update): additive; ring +1% alone | Farming#Modifiers table predates the update |
| Ring of Whispers +3 invisible Farming levels | MISSING | Ring of Whispers | |
| Harvest XP needs the crop's level | MISSING | Farming "Temporary boosts" notes | check-health XP does not |
| Weeds regrow on empty patches | MISSING | Farming intro, Weeds: "Weeds grow every 5 minutes" | |
| Farmed trees chopped for logs, stump regrows, dig stump for roots | MISSING (chop only set a flag) | Farming#Trees, Oak roots (dig roll low 64 / high 255) | |
| Willow branches from a checked willow | MISSING | Willow branch | |
| Seedling (pot) XP | WRONG | Oak seedling etc.: sowing grants 1.2 (Infobox Seed potXP); the 120 fruit trees 1 | cache 2697 stores 1.0 |
| Supreme growth potions / ultra-growth potion / patch bombs | MISSING | Supreme growth potions, Ultra-growth potion, Patch bomb | |
| Gardener payment: noted items, multi-item (spirit tree), outfit discount | MISSING | Farming#Payment to gardeners, Master/Tree farmer outfit | |
| Gardeners' "Pay" option, 200-coin tree removal | MISSING | update history 18 July 2022, Farming#Trees | |
| Flower harvester ranks 35/55/65, minimum 3 | MATCH | Flower harvester | starbloom ("textiles") was missing: WRONG, fixed |
| Compost 18/26/34 XP, +1/+2/+3 lives, compost before planting | MATCH | Compost pages | |
| Watering, plant cure, pruning, flower adjacency | MATCH | Farming#Disease protection | |
| Scarecrow, compost mound, tool leprechaun storage caps | MATCH | Tool leprechaun: 255/255/2,000/2,000/255/5/255/2,000 | |
| Tool leprechaun paid auto-compost (500/1,500/2,500 coins, 60,000 uses) | MISSING -> not done | Tool leprechaun | needs a persisted charge counter |
| Disease probability numbers | unpublished | none on Farming/Compost pages | 910 precedent kept, declared |
| Growth-tick per-player offset and login reset | not modelled | Farming#Growth ticks | wall-clock windows are slightly more generous |

## Boosts

| Boost | Result |
|---|---|
| Farmer's outfit 1%/piece +1% set; elite outfits inherit it | MISSING |
| Crop/master: auto-water planted hops/flowers/allotments; auto-clean herbs (+Herblore XP) | MISSING |
| Tree/master: bonus produce 5%/10% from fruit trees and bushes; payment -1/-2; extra roots 5%/10% | MISSING |
| Falador shield 2+ +10% on the Falador allotment | MISSING |
| Farming cape perk (5% instant noted harvest) and master cape (free supercompost) | MISSING (capes absent from the skillcape catalogue) |
| Farming urns (a fifth of check/harvest XP, level limits 12/30/53/72/any/any) | MISSING |
| Juju farming potion 1/3 extra herb; perfect juju harmony moss per patch | MISSING |
| Giant ent 50% +1 (cactus/fruit tree/nightshade/bush); wolpertinger double bush yield and XP | MISSING |
| Modified farmer's hat 2% seed saving | MISSING |
| Tirannwn quiver 4 double crystal blossoms | MISSING |
| Brains skilling pet | MATCH (plant/check); harvest now also rolls |
| Brassica primer, Bountiful Harvest, plant power, scroll of life, sprinkler MK1, herb protector, farmer's catalyst fragment, Pharm Ecology | OUT-OF-REACH: each needs an unlock or activity system this port does not have (Farming requests, Garden of Kharid shop, Daemonheim rewards, Invention/Archaeology) |
| Achievement-gated immunities (Morytania, Underworld, Wilderness, Desert) | OUT-OF-REACH: no achievement system |
