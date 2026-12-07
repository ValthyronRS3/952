# SKILLS15 - Herblore report (4-5 Oct 2026)

Branch `b/herblore` (worktree `temp/skills15/wt/herblore`), base 66d08c2 + merged master 58a416f. Audit:
`status/herblore-audit.md`; data and probes: `status/herblore-data/` (Bucket `recipe` rows for Herblore, 599, fetched 4 Oct;
probes HerbParams / HerbDefs / HerbEnums / HerbPins / HerbRows / HerbMapObj, run against the read-only 950 cache).

## Summary of the audit
The Herblore recipe table was already right: every one of the 332 admitted cache rows matches the current wiki level, XP and
ingredients (the four differences are wiki self-conflicts settled by the cache and a second wiki source - Guthix balance 25 per
step, Harralander potion (unfinished) level 18, Super cooking potion 177.5, adrenaline renewal 1,243). What was missing was the
Fort Forinthry Herblore content (Botanist's Workbench, all of Granny Rowan's tiers and services), the regional/perk four-dose
sources, Zahur's herb cleaning, a few recipes without a cache production record, the Dig Site mixing XP, and some chat-menu
substitutes for the retail decanting window.

## Changes (item -> before -> after -> evidence -> test)

| item | before | after | evidence (wiki page / section / quote; cache ids + grade) | test |
|---|---|---|---|---|
| Botanist's workbench "Mix potions" | object did nothing | Make-X with every makeable potion; tier 3 also lists the finishing proxies 55959-55967 | Botanist's Workbench, Scenery `options = Mix potions, Take vials`; multiloc 127675 at 3294,3568, varbit 54486 -> 127596/127595/127594 (CACHE-PROVEN, HerbDefs/HerbMapObj) | Skills15Acceptance "workbench Mix potions" |
| Workbench "Take vials" (tier 2+) | nothing | amount prompt 1418/1469, then 0-28 vials of water limited by free space | Loot: "Vial of water 0-28 ... The chosen amount is given, restricted by free backpack space" | "Take vials 5", "tier 1 workbench has no Take vials" |
| Finishing Granny Rowan's unfinished overloads | not built | rows 55959-55967 (overload 1,000 XP, salve 500, supreme 600, supreme salve 700, elder 850, elder salve 750; batches 55960/55963/55966 5/4/5 from 4/3/4 with the master cape, 4,000/1,800/3,400 XP); only at the tier 3 workbench | Overload (3) (unfinished): "granting the normal 1,000 Herblore experience"; Herblore master cape: "can all be finished in batches, of the same amounts"; records 55959-55967 param 2655 = the unfinished potion, 2697 XP, 3860 batch count (CACHE-PROVEN) | "Overload (3) finished at the workbench", "5 overloads for 4,000 XP", "away from the workbench the finishing row refuses" |
| Bonuses on workbench finishing | n/a | botanist's amulet and factory 3-piece: no effect; scroll of cleansing: no effect; portable well copy only for basic overloads; outfit XP and modified mask apply | Overload (3) (unfinished) bullets: "The botanist's amulet and factory outfit's three-piece bonus have no effect", "The scroll of cleansing and other ingredient-saving bonuses have no effect"; Botanist's Workbench: "(duplication only applies to basic overloads)" | "three-dose: amulet and outfit have no effect", "the botanist's amulet keeps its charges" |
| Granny Rowan "Prepare potions" | NPC 26137 never placed | Transcript dialogue then native Make-X (root enum 5524, names 5525 "Potions"/"Combination Potions", categories 5526/5527); records 55953-55958 consume NOTED inputs, give stackable unfinished potions, 0 XP, ticks 0; boostable level | Transcript:Granny Rowan "Make-X interface ... opens with item with the highest Herblore requirement selected, or overload (3) (unf) if the player doesn't have materials"; Overload (3) (unfinished) "All ingredients must be noted", `skill1exp = 0`, `skill1boostable = Yes`; update 23 Oct 2023 "will now only utilise noted items"; enums 5524-5527 (CACHE-PROVEN) | "native Make-X root 5524 ... selected without materials", "two Overload (3) (unfinished) from the noted sets; the unnoted extreme kept", "preparation gives no experience", "a boost to 106 qualifies" |
| Granny Rowan tier forms | 26135 only, shown from tier 1 | 26135 (tier 1) / 26136 (tier 2, + Trade) / 26137 (tier 3, + Prepare potions) placed on her pin, each viewer sees the form of their tier | Granny Rowan infobox options1-3; multi-NPC 26134 varbit 54486 -> 26135/26136/26137 (CACHE-PROVEN) | "tier 1: 26135 only" ... "tier 3: 26137 only" |
| Granny Rowan Talk-to + introduction | no handler | Transcript introduction (stage saved in feature tag 355), then the services menu (decant / trade / prepare / what do you do here); workbench before the introduction: "Over here, dearie! ..." | Botanist's Workbench: "players must talk with Granny Rowan, ask guard captain Sofía about her, and return to Granny Rowan"; Transcript:Granny Rowan | "first conversation: met", "introduction complete", "survives a relog (feature tag 355)", "workbench before the introduction" |
| Granny Rowan's Supplies | not routed | store 3550: 12 wiki rows (vial 70 @5, vial pack 42 @250, vial of water 140 @10, ... redberries 70 @3) with seven-day caps | Granny Rowan's Supplies, Stock + Dailyscape Overhaul 16 Mar 2026 caps; merchants 26136/26137 pinned | "tier 2 Trade opens Granny Rowan's Supplies (store 3550)"; ShopBatch2DataTest / EconomyDataTest counts |
| Granny Rowan "Combine jellyfish" | missing | Decanting Options row: partially eaten blubber jellyfish combined (thirds) | Transcript:Granny Rowan, Decant -> "Combine jellyfish"; Green blubber jellyfish "You can "decant" partially eaten jellyfish with ... Granny Rowan" | "Combine jellyfish: 2/3 + 1/3 + 1/3 -> one whole + 1/3" |
| Decanting Options window | chatbox option menu | retail 720 "Select an option" window titled "Decanting Options" (ends with Cancel); dose question one 4-row chat menu; every NPC reply on the NPC's chathead (was a chat message) | Transcript:Bob Barter (herbs): "(The following is shown in an interface titled "Decanting Options":)"; Transcript:Granny Rowan "(... interface titled "SELECT AN OPTION")"; interface 720 (CACHE-PROVEN window, INFERRED use for decanting) | Skills11Acceptance / Skills11P2AcceptanceMore drive the 720 window; Skills15 "Zahur's reply on his chathead" |
| Morytania legs 4 | none | 20% prayer renewal (4) while in Morytania | Factory outfit Set bonus notes: "20% chance of making prayer renewal (4) instead of 3-dose"; Herblore Useful items "while mixing them in Morytania" | encrypted item-on-item + Make-X in Canifis; 20% boundary 1999/2000; outside Morytania / no legs |
| Desert amulet 4 | none | 20% super antifire (4) in the desert | Factory outfit notes; Herblore Useful items "while in the desert" | desert / boundary / outside |
| Envenomed (Varanusaur farm perk) | perk enum only | 10% 4-dose antipoison/super/+/++ and weapon poison/+/++/+++ | Template:Anachronia Dinosaur Farm totem perks "10% chance to make 4 doses ... Also works on ... weapon poison++ and super antipoison" | Envenomed hit / 10% boundary / variants |
| Underworld Grimoire | none | 10%: any grimoire -> necromancy (4), G2/G3 -> super necromancy (4), G3 -> extreme necromancy (4), worn in the City of Um; owning G4 removes both limits | Necromancy potion / Super necromancy / Extreme necromancy pages; Underworld Set Tasks - Elite | six grimoire checks |
| Four-dose order | outfit, then amulet | outfit -> regional/perk source -> botanist's amulet (charge only spent when the amulet triggers) | Factory outfit: "the outfit will trigger first and the amulet will trigger last" | "the legs trigger before the amulet: no charge spent", "legs miss: the amulet triggers last" |
| Zahur Talk-to + herb cleaning | only the n-dose decant options | Transcript conversation; "Please clean all my herbs." 200 coins per herb, no XP, "You can not afford that." when short; a grimy herb used on Zahur is cleaned for 200 | Transcript:Zahur; Herbs "Zahur ... will clean it for 200 coins" | four Zahur checks |
| Bob Barter (herbs) Talk-to | no handler | Transcript conversation; "Tell me what I can do with empty vials?" -> Keep / Throw the vial away sets the drinking setting 41563 | Transcript:Bob Barter (herbs) "You will no longer receive an empty vial when finishing the last dose of a potion."; game setting struct 41563 / varbit 26774 (CACHE-PROVEN, game-settings-950.tsv) | "Throw the vial away sets ...", "the last dose leaves no empty vial" |
| The Dig Site mixed chemicals XP | 0 XP (quest native, mixing gated at 10) | Mixed chemicals (step 1) and (step 2) 2.5 XP each; compound 7.5 unchanged | Mixed chemicals (step 1)/(step 2) Creation `skill1exp = 2.5` | QTheDigSiteAcceptance `expectXp(HERBLORE,2.5/5/12.5)` |
| Imp repellent chain | not built | sieve + 8 anchovy paste + vial -> anchovy oil (no skill); anchovy oil + any of 12 flowers -> imp repellent, Herblore 1, 5 XP | Imp repellent Creation (12 versions), Anchovy oil Creation (`skill = no`, `mat1qty = 8`, tool Sieve) | "sieve on 8 anchovy paste ...", "red flowers on anchovy oil: imp repellent, 5 Herblore XP" |
| Troll potion | not built | dried thistle "Grind" (pestle, no skill) -> ground thistle; + ranarr potion (unfinished) -> troll potion, 31 / 77.5 XP; Eadgar's Ruse not native -> ungated, gate coded as one predicate | Troll potion Creation; Ground thistle (`skill = No`, tool Pestle and mortar) | "dried thistle Grind", "troll potion: 77.5 Herblore XP" |
| Completeness table | 565 rows | 599 rows: 34 new wiki rows classified (Ruined potion x29 + Vial of oil x2 = Hearts of Sanguine quest, 3 Daemonheim necromancy potions); 9 unfinished-overload finishing rows ADMITTED to 55959-55967; 6 Granny Rowan rows, 3 Dig Site rows, 12 imp repellent rows, troll potion SERVED | Bucket recipe 4 Oct | JUnit Native950HerbloreSkills11P2Test (599 rows, 332 admitted) |

## Decisions where the wiki contradicts itself
- Factory outfit 3-piece: Herblore page "10% chance", Factory outfit page "Provides a 12.5% chance" - the specific page wins
  (kept 12.5%, as the skills authenticity pass had it).
- Guthix balance, Harralander potion (unfinished), Super cooking potion: unchanged (see summary; noted in the table).

## APPROX (wiki silent)
- Morytania = the existing Morytania achievement area (3400,3150)-(3839,3695) plane 0; desert = the existing desert achievement
  area; "unlocked Underworld Grimoire 4" = owns it (worn, carried or banked; the Lupe convention - no Underworld achievements
  are native).
- The regional/perk four-dose message reuses the factory outfit's "You create a larger dose of potion.".
- Refusal lines without a transcript: workbench away / tier ("You need to use a tier 3 botanist's workbench to finish this
  potion."), preparation level / missing noted sets, anchovy oil without 8 paste + vial, dried thistle without a pestle; the
  Take vials prompt text "How many vials would you like to take?".
- Zahur cleans unnoted grimy herbs only; with too few coins he cleans what the coins pay for, then refuses.
- Granny Rowan's Supplies daily addition = seven-day cap / 7 (the wiki gives caps that "accumulate over the course of seven
  days").
- Jellyfish combining works in thirds (whole = 3, 2/3, 1/3; one remainder piece); noted and unnoted separately.
- Bob Barter: the Grand Exchange tutorial counts as done (no native tutorial state).

## LIMIT
- Guard captain Sofía is not placed in the native fort, so the introduction's "ask Sofía" step is folded into Granny Rowan's
  return-visit lines ("Have you spoken to little Sofia, yet?" ... "You can stay and help manage the workbench").
- Leaf (30527) speaks in the introduction (chathead) but is not placed.
- Voice of Seren +20% combination XP in Meilyr: no Voice of Seren system natively.
- Clan representative (War's Retreat, 31635) decanting: the NPC is not spawned natively.
- Neem oil: the Polypore Dungeon (drupe vines, sprinkle targets) is not native.
- "Help me out with the prices for herbs?" (Guide Prices: Herbs interface) is not built; the option says so.
- Sound: mixing sequence 363 has no frame sounds in the 950 cache (SkillFx: `seq 363 frames=18 sounds: none`) and no
  wiki/cache evidence names a mixing sound, so none is sent; grinding 364 carries its own frame sounds (`f5:10033 f6:5972
  f7:10033 f8:5972 f9:10033`, CACHE-PROVEN, also used for the new dried thistle Grind); herb cleaning has no sequence/sound.
- Master cape batch perk still only when the cape is worn (max cape / skillcape rack not covered; pre-existing).

## Presentation ids (grades)
| id | use | grade |
|---|---|---|
| seq 363 | mixing (all potion rows incl. the new custom rows) | CACHE-PROVEN (pinned, vial in right hand) |
| seq 364 | grinding, dried thistle Grind | CACHE-PROVEN (+ frame sounds 10033/5972) |
| if 1370/1371 + enums 5524/5525/5526/5527 | Granny Rowan's Make-X | CACHE-PROVEN (enum rows = the preparation records) |
| if 1370/1371 + categories 6843/9470 | workbench finishing proxies 55959-55967 | CACHE-PROVEN (already in the catalog) |
| if 720 | Decanting Options | window CACHE-PROVEN; use INFERRED from the transcripts' window titles |
| if 1418/1469 + script 17396 | Take vials amount | CACHE-PROVEN pattern (bank/protean); text APPROX |
| NPC 26134-26137, loc 127675/127594-127597, varbit 54486 | Granny Rowan / workbench | CACHE-PROVEN |
| setting struct 41563 / varbit 26774 | drunk-vial discard | CACHE-PROVEN (game-settings-950.tsv) |
No tile or loc effect is used by Herblore (nothing went through the dropped legacy route).

## Shared-file insertions (marker `// SKILLS15 herblore:`)
- `Native950Interactions.java`: count dialogue -> `Native950HerbloreSkills15.count` (1 line); item-on-NPC walk block for a
  grimy herb on Zahur (9 lines, copy of the quest walk block); `completeItemOnNpc` Zahur line (1); item-on-item pair line (1).
- `Native950FeatureState.java`: tag 355 validation (1 line).
- `Native950ConstructionFortAmenities.java`: amenity row 127675 "Botanist's workbench" (1 line).
- `Native950ConstructionFortBenefits.java`: NPCS + NPC_IDS rows for 26136/26137; `visible()` - 26135 now `== 1` (was `>= 1`),
  26136 `== 2`, 26137 `>= 3`.
- `Native950QTheDigSite.java`: mixed chemicals XP in `combine` (1 line).
- `Native950Shops.java`: Granny Rowan's Trade waits for her introduction (1 line).
- `resources/native950/production-ui-catalog-950.properties`: `categories` += 5526,5527; two categories + four enum pins.
- `resources/native950/shops-950.json` (route 26136/26137 -> 3550) and `data/items/shops.json` (store 3550): JSON, appended
  at the end, no marker possible; `shopsfix-950.properties` (+2 NPC pins) and `shop-weekly-restock-950.properties` (+12 rows),
  each with a comment line.
- Tests: `Native950ProductionThirdPassAcceptance` herblore count 308 -> 319 (+9 workbench, +2 custom rows);
  `Native950ConstructionSkills11P2Acceptance` placed NPCs 3 -> 5; `Native950QTheDigSiteAcceptance` asserts the mixing XP;
  `Native950ShopSafetyAcceptance` sets Granny Rowan's tier/introduction before placing her, `bought==240+2`;
  `Native950ShopBatch2DataTest` (+1 store, +12 rows, +2 merchants, +2 pins) and `Native950EconomyDataTest` (+12 rows).
No FRAMEWORK CHANGE.

## Save tags / modules
Feature tag **355** (Granny Rowan introduction: version 1, stage 0-2), validated in `Native950FeatureState.decode`. No module.

## Tests
- `Native950HerbloreSkills15Acceptance` (new): **PASS, 119 checks** (four-dose sources 56, workbench + Granny Rowan 41, Zahur
  and Bob Barter 17, imp repellent / troll potion 4, bindings).
- Negative control against master (`out/herblore-neg` = the changed acceptance files compiled against `out/base`, master
  resources): `Native950QTheDigSiteAcceptance` FAILS "Herblore gained 2.5 XP, got 0.0"; `Native950HerbloreSkills11Acceptance`
  FAILS "Bob decants to eight 2-dose attack potions" (no 720 window on master); `Native950HerbloreSkills15Acceptance` does not
  compile against master (81 missing-symbol errors: none of the classes it drives exist there).
- Acceptance gate (full build `out/herblore-full`, 41 programs): 38 PASS - HerbloreSkills15, Herblore, HerbloreSkills11,
  HerbloreSkills11P2, HerbloreAmulet, HerbloreFactory, HerbloreRefund, HerbloreBag, HerbloreDoseCustody, HerbloreHabitat,
  HerbloreJujuDoses, HerbloreJujuUse, DgHerblore, FarmingHerbBag, Production, ProductionUi, ProductionSecondPass,
  ProductionOrdinals, ProductionPortables, ProductionJuju, ProductionProteans, Skilling, SkillGuide, Potions, Powerbursts,
  ConstructionSkills11, ConstructionSkills11P2, FortPrebuilt, QTheDigSite, AchievementShops, Economy, DropSocialSettings,
  AchievementProductionPlaces, AchievementRegionalChains, AchievementCrystalFlask, QJunglePotion, WitchsPotion, DndPass2.
  Known failing with the SAME first error as master: HerbicideAcceptance ("Actual Granny Farmers' Market opens"),
  ProductionThirdPassAcceptance ("Expected369 non-Herblore ordinary recipes, got 383").
  ShopSafetyAcceptance: same first error as master ("240 stores sold their first affordable row; ...") once Granny Rowan's
  merchants are set up (tier + introduction) like the Meilyr special case; before that fix the gate showed a new first error
  ("merchant shop opens 26136 ... published=false"), which is why the acceptance was touched.
- JUnit gate (`junit-gate.sh`, full build): 3,777 run, the same 6 baseline failures (City populations x2, Bindings x4); the
  changed Herblore/shop data tests pass (Native950HerbloreSkills11P2Test 599 rows / 332 admitted, ShopBatch2DataTest,
  EconomyDataTest).
- `q_compile_full herblore` OK; `q_check_eol herblore`: 0 rewritten files.

## Still different from the wiki
The LIMIT rows above; everything else in the audit's MISSING list is built.

## Live checks (dev commands)
- Fort (prebuilt fort = tier 3): `;;tele 3296 3567` - talk to Granny Rowan twice (introduction), then:
  - Prepare potions with `;;nxt level 15 120` and noted extremes `;;item 26613 4` `;;item 26617 4` `;;item 26621 4`
    `;;item 26625 4` `;;item 26629 4` `;;item 55327 4` `;;item 270 4` -> 4 Overload (3) (unfinished), no XP.
  - Workbench Mix potions -> Overload (3) proxy (1,000 XP each); wear `;;item 31278` -> "Batch of overload (3)" (5 from 4).
  - Workbench Take vials -> type 10. Trade -> Granny Rowan's Supplies. Decant -> the Decanting Options window incl.
    Combine jellyfish (`;;item 42260` `;;item 42262 2`).
- Morytania legs 4 `;;item 24137` in Canifis `;;tele 3497 3487`: `;;item 21628 20` `;;item 21622 20` mix (~20% 4-dose).
- Grimoire: wear `;;item 55675` in the City of Um `;;tele 1100 1760 1`, `;;item 93 20` (Marrentill potion (unfinished)) +
  `;;item 753 20` (cadava berries) -> necromancy potion, ~10% four-dose.
- Zahur in Nardah `;;tele 3423 2911`: Talk-to, "Please clean all my herbs." (200 coins each); use a grimy herb on her.
- Bob Barter at the GE `;;tele 3148 3497`: Talk-to -> Can you... -> empty vials -> Throw the vial away; drink a 1-dose.
- Imp repellent: `;;item 6097` `;;item 11266 8` `;;item 229` (sieve on paste), then `;;item 2462` on the anchovy oil.
- Troll potion: `;;item 3263` Grind (with `;;item 233`), `;;item 99`, use ground thistle on it (31 Herblore).
- Dig Site: during the quest, nitroglycerine + ammonium nitrate -> +2.5 Herblore XP per step.
