# SKILLS11 - Construction report (28 Sep 2026)

Branch `q/construction` (worktree `temp/skills11/wt/construction`), base 9158f99, head **4946eb5** (8 commits).
Wiki (current RS3) is the reference for every value; pages fetched 28 Sep 2026 into `temp/skills11/wiki/`.

## Implemented

### 1. Fort Forinthry building (P1) - `Native950ConstructionFort`, module `Native950BSysFortForinthry` (id 165)
Wiki: "Fort Forinthry" (Constructing, Buildings, Eternal reinforcement, Lodestone, Side gate, Fortifications),
"Template:Workshop/Town Hall/Chapel/Command Centre/Kitchen/Guardhouse/Grove/Ranger's Workroom/Botanist's Workbench tiers",
"Fort Forinthry/Walls and gates", "Fort Forinthry blueprints", "Construction hotspot", "Optimal Construction hotspot",
"Perfect Build (status)", "Eternal reinforcement", "Eastern border wall", "Fort Forinthry lodestone".

- The fort IS in the 950.1 map as multilocs (probe `tools/skills11/ConstructionFortMapProbe.java`): blueprints table
  125059 @3287,3555; each building's scenery on one varbit (0 unbuilt, 1..3 tier): Workshop 52502, Town Hall 52505,
  Chapel 52503, Command Centre 52504, Kitchen 33400, Guardhouse 52822, Grove 52991, Ranger's Workroom 53028, Botanist's
  Workbench 54486; walls/gates 52506..52517 (in cache enum 16783 order), lodestone 52518, side gate 52993, eastern border
  wall 52996. Every Construction hotspot is its own multiloc/varbit (0 hidden, 1 = 125060, 2 = 125061 optimal).
  The server now keeps a per-player fort (feature tag 135) and publishes these varbits (login + every change), so the
  player sees their own fort exactly like retail's per-player multilocs.
- 43 blueprints in `resources/native950/construction-fort-950.tsv` (27 building tiers, 12 walls/gates + eastern border
  wall, lodestone, side gate, eternal reinforcement). Level, XP, materials and progress are the wiki's and are
  re-verified against the cache at test time (item params 2645 level, 2697 XP x10, 8760 progress, 2655/2665 inputs and
  alt structs 2675/2676 read from cache index 22). All 43 rows match the cache.
- "Check plans" (chat menu: Buildings / Fortifications / Miscellaneous, then confirm) starts a blueprint: materials taken
  (noted or unnoted, unnoted first), no XP, hotspots shown with one optimal. Only one blueprint at a time; scrap from the
  table (no refund). Previous tier required; Workshop tier 1 first; built walls/lodestone/side gate leave the table;
  building tiers repeatable for XP; eternal reinforcement needs a tier-3 building and picks a random tier-3 site.
  Level check uses the boosted level (wiki: boosts allowed).
- Building ("Build" on a hotspot, hammer + saw/crystal saw in pack or toolbelt): a batch every 3 ticks (1.8 s);
  progress 5 per batch (cache 8760 / wiki batches: walls 800/160, lodestone 250/50, eternal 5600/1120), optimal 7
  (+40%). XP = 80% spread over progress + 20% on the last batch, multiplied by (1 + 3% per 5% Perfect Build + Workshop
  5/10/15%) x constructor's outfit. Perfect Build starts at 100% (+60%), kept at the optimal hotspot, depleted at a
  regular one. The optimal hotspot moves every ~30 s (50 ticks). Completion sets the building varbit to the tier.
- The Workshop sawmill is multiloc 125240 (-> 125052); `Native950Sawmill` now resolves it, so the fort's own sawmill
  makes planks/refined planks in the live map. (Stonecutter 125053 and woodworking bench 125054 are plain map objects
  at 3287,3549 / 3282,3550 - they were already routed.)
- Command Centre: building it sets varbit 52504, which the existing ports code already waits for (the fort Ports table
  appears).

### 2. Construction Contracts (P1) - `Native950ConstructionContracts`
Wiki: "Construction Contracts" (Gameplay, Material and plank types, XP reward, Locations, Furniture), "Construction
contract", "Contract credits", "Estate Agents Shop", "Estate agent".
- Estate agents 4247 and 20105: "Contracts" and "Shop" options (routed through module 165; Talk/Redecorate stay with the
  housing code). Level 40 (unboosted, wiki). A contract names one of the 11 contractees and 5 pieces (APPROX count - the
  wiki's XP and credit examples add up to five); contract item 50916 given ("Read" shows the contract).
- The 182 contract hotspots are the 950 map's "... space" multilocs (form 1 has "Repair"), resolved from the wiki's own
  map pins (`tools/skills11/ConstructionContractSpotProbe.java`) into `resources/native950/construction-contracts-950.tsv`.
  Large vs small beds: large when the replaced furniture is 2x2+, which reproduces the wiki's large-bed list exactly.
- Repair: five level options (40 plank, 50 oak, 60 teak, 70 mahogany, 100 eternal); wiki furniture table (planks,
  nails of any one grade, candles/cloth/steel bars, stove bars by tier); nails bend on the existing Construction curve;
  time = bar ticks (99/49/33/24/24, 49/33/24/19/19 with the full master constructor's outfit) + 2 ticks per nail.
  XP per piece = planks x (28/60/90/140/520) + 0.75 per nail + candle 5 then 2.5 + cloth 15 + bar XP.
  Completion: 15,000 + 0/200/500/1,000/5,000 per piece; credits 0.2/0.4/0.6/1/1 per piece rounded down; cap 60,000.
- Estate Agents Shop (chat menu): plank box 50, upgrade 1 150, upgrade 2 300, master constructor's pieces 250 each.
- Credits/contract saved in feature tag 136.

### 3. Plank box (P2) - `Native950ConstructionPlankBox` (item 51022, tag 137)
Wiki "Plank box": 11 plank types, 25 / 50 / 100 each; Fill / Remove / Inspect; contents persist off the item (destroy +
reclaim keeps planks); used automatically by contract repairs after the backpack's own planks.

### 4. Portable sawmill (P2) - `Native950ConstructionPortableSawmill` (item 31043, scenery 89769)
Wiki "Portable sawmill": Deploy (5 minutes), "Make Planks" converts logs at 90% of the operator's fee (90, 225, 225, 450,
450, 450, 1,350, 1,800, 3,150, 4,500, 5,400).

### 5. Constructor's outfit / sculpting chisel XP (P2) - `Native950ConstructionOutfit`
Wiki "Constructor's outfit" (Skill outfit: 1% per piece + 1% set = 6%), "Master constructor's outfit" (inherits),
"Sculpting chisel" (+1% equipped, additive). Applied to fort building, contracts, and furniture/plank rows
(`Native950ConstructionAction`).

## Retail interfaces
None newly bound: the blueprint table, contract repair options and Estate Agents Shop use chat option menus
(`Native950PofDialogue`, 1188). The scenery itself is all retail (the map's multilocs driven by their own varbits).

## Shared-file insertions (all marked `// SKILLS11 construction:`)
- `Native950BossModuleTable.java`: 1 row `{165,"sys:fort-forinthry","Native950BSysFortForinthry",0}` (budget 0;
  `Native950BossContractsTest` OK 37).
- `Native950FeatureState.java`: 3 validation lines in `decode` (tags 135, 136, 137; a corrupt field is dropped alone).
- Construction-owned files edited: `Native950Sawmill` (multiloc station id), `Native950PlankSeller` (conversions()
  accessor), `Native950ConstructionAction` (outfit bonus). No other shared file touched (login, ticks, NPC/object/item
  routing all go through the module).

## Save tags
135 fort (built tiers by site key, active blueprint, progress, Perfect Build), 136 contracts (credits, completed count,
active contract + per-piece plank tier), 137 plank box (upgrades, 11 counts). All versioned, bounded, validated.

## Tests
- `Native950ConstructionSkills11Acceptance` (new): **PASS** - 1,702 checks, 1,438 engine ticks: all 43 fort rows vs cache,
  module 165, fort sawmill multiloc, refusals, Workshop T1 via the real table menu (exact debit of 4 loose + 4 noted
  frames and 6 segments, no XP on start, 6 hotspots/1 optimal, 115 batches every 3 ticks, XP = 2,304 x 1.6), Town Hall
  T1 (one regular batch exact, rest at optimal, XP exact incl. Workshop +5%), Front gate, lodestone, scrap, tag-135 save
  round trip + republish; contracts: 11 contractees / 182 hotspots vs cache, reward arithmetic (wiki examples),
  estate-agent routing, level 39/40 gate, shop + plank box (25/50/100, fill/remove/inspect), Aggie's contract end-to-end
  with mahogany (plank box used for piece 1, exact XP incl. 20,000 reward, 5 credits, item returned), outfit 6%, tags
  136/137 save round trip; portable sawmill deploy + convert (3 oak logs, 675 coins). Fails on master (classes absent).
- `tests/modern947/Native950ConstructionFortTest` (new): OK 6 (every building tier vs wiki template, walls/gates, border
  wall, lodestone, side gate, eternal, material totals vs the Fort page's table, XP formula, state round trip).
- JUnit gate against `out/construction-full`: **OK (3193 tests)** (baseline 3187 + 6 new).
- Related acceptances: 13/13 PASS - ConstructionSkills11, ConstructionFourthPass, FarmingConstruction, HousingPoh,
  HousingCommunityUi, HousingGeometry, HousingInstance, HousingScene, HousingTeleport, HousingUi, PortsPass2, Lodestones,
  QuestPipeline.
- `q_check_eol construction`: 0 rewritten files. `q_compile_full`: OK.

## Approximations (APPROX, wiki silent)
1. Wall/gate hotspots grouped to the nearest wall section (the cache names no link); rear gate, south wall 2 and
   south-west wall end up with a single hotspot (no optimal).
2. Perfect Build decays 1% per regular-hotspot batch (rate unpublished).
3. Fort XP multipliers combine additively (Perfect Build + Workshop) and multiply by the outfit.
4. Optimal hotspot moves every 50 ticks ("about 30 seconds").
5. Build animation 3683 (the furniture code's retained 910 id).
6. Contracts have 5 pieces; the cache's single "Shelf space" name makes every shelf the 4-plank "Shelf" (the wiki's
   6-plank "Shelves" row is unreachable); rune bar XP = adamant's 9 (the wiki cell is empty).
7. Master constructor's outfit inherits the 6% when worn (ownership of the standard set is not tracked).

## Still missing vs the wiki (and why)
- Fort building benefits other than the Workshop XP bonus and the Command Centre varbit: Town Hall rested XP, Chapel
  altar 200/250/300% offerings + burners + prayer-book swap (the fort altar 124893 -> 124844/114831/112124.. needs a
  multi-child multiloc parent in the Prayer altar table - Prayer-owned `prayer-altars-950.tsv`/`Native950PrayerAltars`;
  coordinator/Prayer follow-up), Kitchen cooking bonuses, Guardhouse slayer bonuses (combat engine), Grove trees/log
  piles, Ranger's Workroom fletching bonuses, Botanist's Workbench (Granny Rowan), lodestone network unlock, Zoe seasons.
  The workshop amenities (anvils/forges/furnace/inventor's & archaeologist's workbenches, bank chest) are multilocs that
  the smithing/invention/bank handlers do not resolve yet.
- Quest gates (New Foundations, Murder on the Border, Unwelcome Guests, Dead and Buried, Ancient Awakening): coded in
  `Native950ConstructionFort.questGate`, open (quests not native).
- Retail blueprint / contract / shop interfaces (chat menus instead); Perfect Build buff icon (34898) not sent.
- Contract enhancer (52141) doubling, NPC Contact / master-outfit teleports, the master outfit's instant-finish chance,
  contractee dialogue, Charos's Desperate Times gate, Baby Yaga's House pet / golden & strange rocks from contracts.
- Plank box use by furniture workbenches, sawmill refining and hops-patch frames (needs `Native950Production` recipe
  refusal changes - shared); "Fill from bank".
- God Statues (a D&D with Copernicus' scaffolding interface), Sacred clay hammer (Stealing Creation reward), Strange
  rocks (Shattered Heart statue system, absent for every skill) - not built.
- Special teak/mahogany logs at the sawmill, POH furniture functions (bookcases, menagerie, aquarium, costume room,
  combat dummy, armour repair stand), house styles/roofs - unchanged from big8p2-poh.

## Live checks for the user (after merge + deploy)
- `;;tele 3287 3553 0`, `;;nxt level construction 99` (or low levels), `;;item 54452 8` + `;;item 54460 6` + hammer
  2347 + saw 8794: "Check plans" on the blueprints table -> Buildings -> Workshop (Tier 1) -> Start; hotspots appear
  around the workshop (one glowing); Build until the Workshop appears. Try the Workshop sawmill (Process planks).
- Estate agent (Varrock `;;tele 3240 3476 0`): Contracts at level 40+, read the contract, go to the house, Repair the
  highlighted spaces with planks/nails/candles/cloth; Shop for the plank box.
- `;;item 31043 1` + logs + coins: Deploy, Make Planks.
