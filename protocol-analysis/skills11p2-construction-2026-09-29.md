<!-- skills11p2 construction report, 29 Sep 2026 -->
# SKILLS11 PASS 2 - Construction (29 Sep 2026)

Branch q2/construction, head 91134b4, in temp/skills11p2. The baseline is f15ca7d, which equals the live Valthyron952 tree including
pass 1. The branch was merged into temp/skills11p2/repo master and synced to Valthyron952. It was not deployed.
Pass overview: protocol-analysis/skills11p2-pass-2026-09-29.md.

## Coordinator review and merge notes
- Verdict: ACCEPTED. I checked the cape perks against Template:Skill cape perks, and they match:
  - The Construction cape has a 5% chance to save any plank type at Construction Contracts, the furniture workbench and the
    portable workbench.
  - The master cape makes planks in 1 tick and has a 7% save chance.
- Merge: this branch flipped the EOL of 6 untouched lines (through pedit), which caused the 5 conflict hunks in Interactions.
  They were resolved by keeping the base bytes, and the remaining flips were repaired in the EOL commit. No content was lost.
- Merged gate: JUnit OK 3,338 tests in 367 suites (baseline 3,260 / 355); acceptance 305/349 - the 44 failures are all on the baseline known-failing list with identical first errors, Native950CursePrayerAcceptance now passes (off the list), and all 22 Native950<Skill>Skills11/Skills11P2 acceptances pass (master 6a75cd4).

---

# SKILLS11 PASS 2 - Construction report (29 Sep 2026)

Branch `q2/construction` (worktree `temp/skills11p2/wt/construction`), base f15ca7d. Wiki pages re-fetched 29 Sep 2026 into
`temp/skills11p2/wiki/` (tier templates, Fort Forinthry, Town Hall (Fort Forinthry), Kitchen, Ranger's Workroom, Grove,
Botanist's Workbench, Command Centre, Construction cape, Template:Skill cape perks, Construction Contracts, Construction
contract enhancer, Master constructor's outfit, Plank box, Portable sawmill, Perfect Build (status), Small prismatic fallen
star, Module:Lamp, Player-owned house). Map/cache evidence: `tools/skills11p2/FortAmenityProbe.java`, `FortNpcProbe.java`,
`VarbitProbe.java`, `ItemOpsProbe.java` (read-only probes).

## Implemented

### 1. SHARED capability: fort amenity multilocs -> existing handlers (`Native950ConstructionFortAmenities`)
The fort's amenities are multilocs on their building's tier varbit. A per-player *view* (the drawn child at the multiloc's
tile/type/rotation, cached so identity checks hold) is handed to the unchanged existing handlers:
Workshop anvils 125049->125135 (Smith / Open smithing interface), forges 125050->125136, furnace 125048->125137 (Smelt),
inventor's workbenches 125044->125056 / 125045->125057, archaeologist's workbench 125046->125133, material storage
125047 (varbit 52595, set to 1 with Workshop tier 1 - APPROX form), bank chests 125239 (Workshop), 125023 (Town Hall, mud
125039 until built), 124899 (Chapel), 125198 (Kitchen, 134035), 125720 (Ranger's); Kitchen range 125195->125205; Ranger's
spinning wheel 125721->125722. Wiki: Template:Workshop/Town Hall/Chapel/Kitchen/Ranger's Workroom tiers. The chapel altar is
not touched (Prayer's). The Workshop sawmill keeps pass 1's route.

### 2. Construction cape (`Native950ConstructionCape`)
Wiki "Construction cape" + Template:Skill cape perks. Estate agents' "Shop" lists "Construction cape and hood" at 99
(99,000; 92,000 with ring of charos (a)/(a)(i); trimmed 9790 with a second 99) and the master cape at 120 (120,000).
Perk: 5% to save one plank per action (message "Your skillcape allows you to save a plank.") in Construction Contracts
repairs and at the furniture workbench; master cape: 7% and planks in 1 tick instead of 2 (PLANK family rows). Family ids
9789, 9790, 34276, 34277, 34615-34618, 31275, 53775, 53811, 53840 verified by cache param 277 + 99/120 requirement.
APPROX: master cape's 7% replaces the 5% everywhere.

### 3. Fort building benefits (`Native950ConstructionFortBenefits`)
- **Town Hall** (Template:Town Hall tiers, "Town Hall (Fort Forinthry)"): rested experience - 1 per 15 min logged out
  (uninterrupted, per logout), tier points per 3 min (300 ticks) skilling in the fort, caps 500/1,000/1,500; Aster (29809,
  pin 3302,3571) "Bonus" trades all rested XP at once into bonus XP = floor(R*S/100, 0.1), S = small prismatic fallen star
  (small lamp x 1.2, Module:Lamp) through the existing bonus-XP pool; Copperpot the banker (29815, pin 3303,3546); bank chest.
  Saved in **feature tag 138** (version 1, validated in Native950FeatureState.decode).
- **Kitchen** (Template:Kitchen tiers; area 3312-3319 x 3566-3573): T2 burn chance x0.97, T3 +5% base Cooking XP (not
  protean) for anything cooked inside the Kitchen; range + bank chest (amenities).
- **Ranger's Workroom** (Template:Ranger's Workroom tiers; area 3287-3292 x 3532-3541): T1 2% resource save, 1% extra arrow
  shafts; T2 1% extra ammo/headless arrows (full XP), 2% strung bows (stringing XP); T3 +5% base Fletching XP; bank chest +
  spinning wheel.
- **Grove** (Template:Grove tiers): T1 Log Pile (125570->125466 "Deposit Logs") banks every log stack.
- **Botanist's Workbench**: Granny Rowan 26135 (pin 3296,3568) placed and shown with the building; her Decant is the
  existing Herblore decanting service.
- **Command Centre** (Template:Command Centre tiers): voyage success +3/6/10% (APPROX: points on each bar, cap 100), research
  chronote cost -3% (T2), research speed +3% (T3).
- **Workshop** T3: +25% machine power (APPROX: the generator allotment when building machines).
- Fort NPCs are placed once by module 165 (`populateRegion`) and hidden per player until their building exists (`visible`).

### 4. Master constructor's outfit (`Native950ConstructionMasterOutfit`)
Wiki "Master constructor's outfit" set effects: hat worn options Teleport / Quick teleport / Configure (current contract,
8 house portals, 5 estate agents at the wiki teleport-map coordinates), Boost (+3 Construction), Make planks (operator fee).
Contract instant finish, message "Your constructor's outfit allows you to quickly finish the repairs." - APPROX 5% chance.

### 5. Plank box at the furniture workbench (`Native950ConstructionAction`)
Wiki "Plank box": planks in the box are used automatically, backpack planks first.

## Pass-1 bugs found and fixed
- Town Hall/Kitchen hotspots: wiki "Town Hall (Fort Forinthry)" = six hotspots, "Kitchen" = three at (3313,3564),
  (3315,3564), (3319,3567). Pass 1 had Town Hall 4 / Kitchen 5 (125084 @3311,3571 and 125085 @3311,3566 are inside the Town
  Hall area). Fixed in `construction-fort-950.tsv`; asserted in the P2 acceptance.
- Sweep with no mismatch: all 43 fort rows vs fresh templates (level/XP/materials; progress = wiki batches incl. Kitchen
  240/396/700); contract bar ticks 99/49/33/24/24 (49/33/24/19/19), credits 0.2/0.4/0.6/1/1, plank XP 28/60/90/140/520,
  bar/cloth/candle/nail XP, 15,000 + 0/200/500/1,000/5,000 reward; plank box 25/50/100 and 50/150/300 credits; portable
  sawmill 90% fees; outfit 6%. APPROXes re-checked (5 pieces, Perfect Build decay 1%/batch, optimal hotspot 50 ticks):
  the pages are still silent, kept.

## Shared-file insertions (all marked `// SKILLS11P2 construction:`)
- `Native950Interactions`: findObject (1 line, amenity view), validBank (1), bank-chest open (1), master hat worn option (1).
- `Native950Mining.current`, `Native950Woodcutting.current`: 1 line each (amenity views/copies).
- `Native950FeatureState.decode`: tag 138 validation (1).
- `Native950Cooking`: experience() and Journey.burnChance() wrapped (Kitchen).
- `Native950FletchingPerks.produced`: 1 call (Ranger's Workroom).
- `Native950Port.send`: 1 line (voyage bonus). `Native950ArchaeologyResearch`: speedPercent and cost (2 lines).
- `Native950InventionMachines.buildRefusal`: power check (1 line).
- Construction-owned files edited: Native950ConstructionAction, Native950ConstructionContracts, Native950ConstructionFort,
  Native950BSysFortForinthry (module 165: npcIds, populateRegion, visible, Aster, log pile), construction-fort-950.tsv.
- Module table unchanged (165 reused). No spawns.json edit (NPCs placed by the module).

## Save tags
138 = Town Hall rested experience {version 1, points u16 <= 1500, loggedOut long, skilling ticks u16 < 300}. 139 unused.

## Tests
- `Native950ConstructionSkills11P2Acceptance` (new, encrypted input through Native950QuestTestFixture): **PASS 123 checks**
  - amenities (anvil/forge/furnace open the smithing screen, inventor's workbench reaches Invention, Workshop/Town Hall/
  Ranger's bank chests open the bank, Town Hall chest refused while mud, Kitchen range opens cooking, views die with the
  building), cape sale/perks (pinned rolls), Town Hall rested XP (offline, caps, fort skilling, Aster trade-in, tag-138
  save round trip), Kitchen, Ranger's Workroom, Grove log pile (encrypted click), fort NPC placement/visibility + Aster
  encrypted Bonus, Command Centre, Workshop power, master outfit, plank box at the workbench, the hotspot fix. Fails on
  master (classes absent).
- JUnit: `tests/modern947/Native950ConstructionFortBenefitsTest` (new, 9 tests) + FortTest: OK 15.
- Gates (against out/construction-full, full compile OK): **JUnit OK 3269 tests, 356 suites** (baseline 3260/355 + 9 new,
  no new failures). Acceptance gate **32/32 PASS**: ConstructionSkills11P2, ConstructionSkills11, ConstructionFourthPass,
  HousingPoh, HousingUi, Smithing, ForgeUi, SmithingSkills11, MetalBank, CookingFourthPass, FishingCooking, CooksAssistant,
  FletchingFourthPass, Woodcutting, Mining, MiningFourthPass, Ports, PortsPass2, ArchaeologyPass2, ArchaeologyWikiPass,
  InventionArchaeology, InventionRouting, InventionGuild, Bank, BankUiPass2, FarmingConstruction, Lodestones,
  HerbloreSkills11, Herblore, Arc, BossSeam, Dnd. q_check_eol: 0 rewritten files. Pass-1 assertions unchanged.

## Still missing vs the wiki (and why)
- Guardhouse (slayer-task damage, execute, elite monster spawns, ushabti capture): no plain modifier the engine reads -
  engine work (combat internals not owned).
- Kitchen: spiderwebs never failing (no native web-slash system), sink, Rodney's Independent Trading Co, soup station.
- Ranger's Workroom: fletching workbench, target, Wisdom of Anima toggles.
- Grove: trees/ivy/elder tree (woodcutting table rows + cache pins would be needed), fairy ring BJP (fairy-ring node
  table), tree patch, wood boxes, nest rewards, Imcando fragments.
- Botanist's Workbench T2/T3 (Granny Rowan stock, vials, overload preparation): the workbench is Herblore's.
- Town Hall: Zoe seasons (varbit 52519 values unmapped), Aster's Change title.
- Workshop T2 remote machine management.
- Contract enhancer (item discontinued; no reward-enhancer charge system), Baby Yaga's House pet / golden & strange
  rocks, contractee dialogue, Charos's Desperate Times gate.
- Plank box "Fill from bank" (bank-side backpack op not routed), sawmill refining and hops patch use.
- Retail blueprint/contract/shop interfaces (chat menus kept), Perfect Build buff icon.
- POH furniture functions (post-13 July 2026 rework = new furniture system; big8p2-poh scope), sacred clay hammer, house
  styles, special logs.
- Master outfit: "House" teleport destination, Otot portal, Rimmington estate agent (no plain coordinates on the page);
  quick-teleport choice is session-only.

## Approximations
Kitchen burn x0.97 (relative); fort bounds 3264-3372 x 3517-3580 for "skilling in the fort"; "skilling" = XP gain within 10
ticks; small-star XP uses the lamp table rounded to 0.1 before x1.2; workroom save applies to every Fletching recipe, chat
lines unpublished; voyage bonus as points per bar; Workshop +25% on the generator allotment; master cape 7% replaces 5%;
master outfit instant finish 5%; material storage container form 1; fort NPCs are world NPCs hidden per player.
Pass-1 APPROXes unchanged (see pass-1 report).

## Live checks for the user (after merge + deploy)
- `;;tele 3281 3558 0`, build the Workshop tier 1 (pass-1 flow) then Smith at an anvil, Smelt at the furnace, Use the bank chest.
- Town Hall tier 1: log out 30+ min, log in, talk to Aster (3302,3571) "Bonus"; Copperpot at 3303,3546.
- Kitchen tier 3: cook inside the Kitchen at the range; Ranger's Workroom: fletch arrow shafts inside it.
- `;;nxt level construction 99`, estate agent Shop -> Construction cape; wear it and do a contract.
