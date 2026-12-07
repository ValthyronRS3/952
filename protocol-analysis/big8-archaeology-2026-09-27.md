# BIG8 - Finish Archaeology: report (27 Sep 2026)

Branch `q/archaeology` (worktree `temp/big8/wt/archaeology`), base 0e1613f. Save tags 80-84. Not merged, not deployed.
Authority: the current RS3 wiki (pages fetched 27 Sep 2026 into `temp/big8/wiki`); every id is a 950 cache id.

## What was already there (audit)
The fourth pass had the core loop: 86 table-driven hotspots with the wiki excavation model, 47 materials, 242 cache
restorations, 64 material caches, screening via the workbench menu, 40% donation bin, Survey, hotspot placements,
material storage UIs (477/660). Missing: everything after "restore the artefact" - collections, qualifications,
Guild shop, soil box, consumables, outfits, time sprites, relics, research, tetracompass, and restoration/screening
ran at 4 ticks instead of the wiki's 6 s / 1.8 s.

## Built (with wiki citations)
| Feature | Wiki source | Where |
| --- | --- | --- |
| 79 collections, 14 collectors (option 5 "Archaeology collection"): per-artefact chronotes, completion bonus (page `collectionCompletionChronotesBonus`, Velucia's 1.25x included), first-time + recurring rewards (recurring on every completion), 1/n reward groups, tetracompass pieces in order left/right/dial/needle, collection log per collector | Collections, Chronotes, each collection page | `Native950ArchaeologyCollections`, `resources/native950/archaeology-collections-950.tsv` (`tools/archaeology_collections_build.py`) |
| Qualifications Intern..Guildmaster (Reiniger "Check qualifications"): level, The Discoverer 25/250/500/1000, The Restorer 25/250/500/1000, Collectors Assemble 1/5/20/25, The Researcher -/24/72/168 h | Qualifications + achievement pages | `Native950ArchaeologyGuild` |
| Archaeology Guild Shop (Ezreal "Shop"): free soil box, manual/monocle/tarpaulin/tea, Archaeology teleport, timeworn tincture, certificates, archaeologist's + master outfits, energised meteorite shard; unlocks: soil box 100/250/500, material storage 35/40/45, mattock precision +2 x4, workbench storage 125/175/225, extra relic loadout, auto-screener blueprint flag | Archaeology Guild Shop | `Native950ArchaeologyGuild` |
| Soil box Fill/Empty/Inspect (50 base), screening straight from the box | Archaeological soil box | `Native950ArchaeologyItems` |
| Buffs: manual (x1.1 success), monocle (+20% base precision), tarpaulin (x1.1 soil), tea (+50% hotspot XP); 20 min, 30 in full master outfit, 60 min cap | item pages, Archaeology#Untradable consumables | `Native950ArchaeologyItems`, `Native950ArchaeologyBoosts` |
| Outfits: 1/2/3/4/6% XP; master full set +7% success & base precision, restore 8 ticks (base 10), screen 2 ticks (base 3), x1.07 screening yield | Archaeologist's outfit, Master archaeologist's outfit, Module:Skill_calc/Archaeology/data | `Native950ArchaeologyBoosts`, `Native950Archaeology` |
| Time sprites + Sprite Focus: +2%/attempt (+1 cape), -2% elsewhere, -1%/4 ticks idle; +10%/+20% XP, +10% precision at 40%; 100% hit x2/3/4/5 (+1 Brooch of the Gods) with guaranteed material, back to 60% | Time sprite | `Native950ArchaeologyTimeSprites`; hotspots now spawn as groups of 3 spots |
| Relic powers: 33 powers, Offer relic, harness (energy x20 chronotes), unharness, 2/3/4 loadouts, 80% switch cost, energy limit 150/+100/+150/+100/+150. Effects wired: Flow State, Inspire Love/Effort/Genius/Awe (+2% XP via the native Skills path), Endurance (no run drain), Pouch Protector | Relic powers, Chronotes (2025 presets) | `Native950ArchaeologyRelics`; monolith 116440 spawned (wiki map 3360,3380; lands at 3369,3373) |
| Research (research notes 116437): general expeditions 1-24 h to 8 dig sites, exact XP table and 5M/5.25M/5.5M cost, hours count for The Researcher; special research Mysterious Monolith: Existence/Architecture/Symbology | Research, special research pages | `Native950ArchaeologyResearch` |
| Tetracompass: Power at the monolith, Observe (direction/distance), Excavate at one of 71 wiki locations (~60 ticks) -> ancient casket; casket loot per wiki tables (3-5 artefacts, 4-6 material rolls x100, 2-4 supplies, 1-2 tomes, elite/master clue, keys, one misc) | Tetracompass (powered)(/Locations), Ancient casket | `Native950ArchaeologyTetracompass`, `archaeology-tetracompass-950.tsv`, `archaeology-casket-950.tsv` (`tools/archaeology_casket_build.py`) |
| Material storage capacity 30/35/40/45 types (tutorial materials excluded), varbit 47022 = purchased tier | Material storage container | `Native950MaterialTransfer` (2 lines), `Native950ArchaeologyGuild.capacityFull` |
| Workbench damaged-artefact storage, restore straight from storage | Archaeologist's workbench#Storage | `Native950ArchaeologyWorkbench` |
| Materials cart "Deposit materials" (noted too; overflow to bank) | Materials cart | `Native950ArchaeologyCart` |
| Moonrise Dig Site: 6 hotspots (Lunar wheel debris 52 ... Blood altar 88), anchored beside the map's Moonrise caches | hotspot pages, data module | hotspots/placements TSV rows + 6 object pins |
| Travel: journal Teleport (Campus), Archaeology teleport (dig site or collector, single use), dig sites map View (free) | Archaeology#Travel, Archaeology teleport, Master archaeologist's outfit map | `Native950ArchaeologyTravel` |
| Master cape 5-15% head start; Archaeology cape +1% focus; Balarak's sash brush 5% success/precision + 10% extra material | Archaeology, Time sprite, data module sashbrush | `Native950ArchaeologyBoosts` |

## Save tags (Native950FeatureState, write-through, no shared save hook)
80 progress (rank, counters, shop tiers, tetra order, special research bits) - 81 collections (wikiId, mask,
completions) - 82 soil box + buff timers - 83 relics (unlocked mask, 4 loadouts, active) - 84 research in flight,
tetracompass target, workbench storage. Missing/corrupt tags decode to defaults (fresh Intern); covered by tests.

## Shared files touched (minimal insertions)
`Native950Interactions.java` (4 lines: npcSkill predicate, NPC dispatch before DialogueClaims, backpack item hook,
Archaeology object branch now tries `Native950ArchaeologyHooks.object` first), `Skills.java` (1 line, Inspire),
`Player.java` (1 line, Endurance), `Native950RunecraftingPouches.java` (1 line, Pouch Protector),
`Native950MaterialTransfer.java` (capacity + varbit). EOL preserved (q_check_eol 0).

## Tests
- `Native950ArchaeologyWikiPassAcceptance` PASS, 424 checks (collections, qualifications, shop, soil box, buffs,
  outfits, 10-tick restore measured, relics + effects, research, time sprites, tetracompass/casket, storage cap, cart,
  NPC/item routing, Moonrise excavation, travel, workbench storage, tags 80-84 round trip).
- JUnit `Native950ArchaeologyStateTest` 7/7; full JUnit gate 2965 run, 1 failure = `Native950QuestSaveCapacityTest`,
  which fails identically on master (envelope enlarged by the coordinator).
- Existing: InventionArchaeology, ArchaeologyStorage, MaterialTransfer, InventionPlacement, InventionRouting, Toolbelt,
  DivinationFourthPass, MiningFourthPass, Mining, RunecraftingDivination, RunecraftingMasterwork, SkillingPet,
  Skillingfix, Skilling all PASS. World and ProductionThirdPass fail identically on master (checked).

## Differences from the wiki / not built (honest list)
- **Mysteries (52) not built.** The Mystery Solver line of the qualifications is waived (same standing rule as
  teleports ungated until quests exist), and Mysterious City's +150 energy is granted at level 120.
- Relic effects NOT wired: Font of Life, Berserker's Fury, Hungry Like the Wolf, Shadow's Grace, Blessing of Het,
  Death Ward, Fury of the Small, Persistent Rage, Heightened Senses, Conservation of Energy, Unexpected Diplomacy,
  Nexus Mod, Pharm Ecology, Always Adze, Sticky Fingers, Deathless, Divine Conversion, Bait and Switch, Death Note,
  Abyssal Link, Slayer Introspection, the four luck powers, Spirit Weaver (unlock/harness works; `active()` is the query).
- Research: no individual researchers/team bonuses, no material/artefact returns (wiki gives no quantities or rates),
  only the three monolith special researches.
- Moonrise hitpoints are the wiki calculator's own fallback estimate (the wiki publishes none).
- Time sprite movement rate (1 in 10 per attempt at its spot) is local; sprite is announced in chat (no verified
  spot-animation surface, same as rockertunities).
- Tetracompass: one target per player; direction by chat; casket rows with blank wiki rarity omitted (15 Moonrise
  artefacts, 5 materials); crystal triskelion fragments random rather than in order.
- Chooser menus replace the retail collection, shop, relic, research and dig-site-map interfaces.
- Not built: Fixate spell, master hat teleports, cape "Relic powers" at banks, signs of the porter, auto-screener
  behaviour (blueprint flag only), pickpocketed consumables, Archaeology potion/soil tea boosts, replica art rewards
  (POH), qualification titles and Reiniger's tea reward, cache soil only at dig sites.
- The Archaeology Guild shop charges chronotes from the backpack (no native chronote currency pouch).

## Needs a LIVE client check
- Collector/Reiniger/Ezreal option routing (option 5 / 3) and the chooser pages with long lists (shop, relics).
- Varbit 47022 = storage tier in the material storage interface 660 (tier 0 may grey out 15 materials).
- Monolith spawn at 3369,3373 (anchor 3360,3380 was blocked), spot groups at dig sites (no overlaps expected;
  radial free-tile search), Moonrise placements, dig-site teleport landings (esp. Lowse plane 2, Jacques plane 2).
- Soil box / buff item options not interrupting excavation.
