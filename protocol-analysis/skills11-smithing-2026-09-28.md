# SKILLS11 - Smithing wiki pass report (28 Sep 2026)

Branch `q/smithing` (worktree `temp/skills11/wt/smithing`), base `9158f99`. Gold standard: current RS3 wiki
(raw pages in `temp/skills11/wiki`, fetched 28 Sep 2026). Every id was checked by name in `dumps/items.txt`,
`dumps/objects.txt` and `dumps/npcs.txt` (2721 dumps) and is re-checked at runtime against the cache name.

## Implemented (with wiki citations)

1. **Metal bank <-> Smithing: the 24 metal-bank rows** - [Smithing#Upgrading smithed equipment](https://runescape.wiki/w/Smithing)
   ("bring the previous version ... along with the needed bars in the inventory or metal bank"; cumulative bar table).
   The cache stores these rows' bars as `47066 "Metal bank object" x N`; the new dump tool
   `tools/Native950SmithingSkills11AssetDump.java` resolves N to the family bar via the 7806 base chain and writes
   `resources/native950/smithing-recipes-skills11-950.json` (24 rows) + `smithing-skills11-950.properties` (51 SHA-256 pins).
   `Native950SmithingAssets.valid` re-verifies each row against the cache at startup (47066 -> row bar).
   Rows: bane 2h +4 (32) / platebody +4 (40); necronium 2h greataxe +4 (32) / platebody +4 (40); elder rune longsword,
   off-hand longsword, pickaxe, full helm, round shield +5 (32), 2h +4 (32) / +5 (64), platelegs +5 (48), platebody +4 (40)
   / +5 (80); primal full helm, kiteshield, pickaxe, warhammer, off-hand warhammer +5 (32), platebody +4 (40) / +5 (80),
   platelegs +5 (48), 2h +4 (32) / +5 (64). Spot-checked on the item pages: Elder rune platebody + 5 (80 bars, 8,000
   progress, 80,000 XP), Primal 2h sword + 4 (32 bars, 6,160 progress, 44,800 XP), Necronium platebody + 4 (40 bars,
   5,600 progress, 20,000 XP). Bars come from the backpack first, then the metal bank (existing `withMetalBank`).
   The 8 masterwork rows that also use 47066 carry the 2642=62 achievement gate and are NOT admitted (see Still missing).
   Forge UI controls 37:21/22 (metal bank deposit/withdraw) were already shown and working (Native950ForgeUiAcceptance).
2. **Unfinished smithing item 47068 as a persistent item** - [Unfinished smithing item](https://runescape.wiki/w/Unfinished_smithing_item),
   [Smithing#Experience and progress values](https://runescape.wiki/w/Smithing).
   - Begin Project consumes one output's materials (backpack, then metal bank) into one 47068 per output
     (`Native950Smithing.beginProjects`). Forge: full heat + "Your unfinished item is at full heat: [Item]. Use the anvil.";
     anvil: full heat past the metal's creation-at-full-heat level, else cold.
   - The project (product, heat, progress, Smithing-cape flag) lives on the item's own per-instance state (charges word +
     instance UUID, `Native950SmithingUnfinished`), which `Native950ItemState` already saves/banks/withdraws - so it survives
     logout and banking with **no player-file format change**. Old saves are unaffected.
   - The FIRST unfinished item in the backpack is worked; when complete it is replaced by the product and the next one is
     worked ("When an unfinished item is completed, the next unfinished item in the backpack will be worked on").
   - Experience is paid per strike, proportional to progress ("Upon each strike ... experience is gained. The amount of
     experience gained is uniform"), on a cumulative tenths schedule so a project always totals its exact wiki XP
     (burial set total includes the +5% of Burial equipment).
   - Temporary boosts: below the item's level the strike makes half progress and no XP (Smithing "Temporary boosts").
   - Examine gives the wiki's format ("An unfinished [item]. Heat: n/n (n%). Progress: n/n (n%) XP remaining: n").
   - Using 47068 on an anvil works it; on a forge heats it (update history 18 Feb 2019). Clicking Smith on an anvil with an
     unfinished item resumes it (as before). Reheat heats the first item for the forge's roster.
3. **Double bar chance** - [Smithing#Double bar chance](https://runescape.wiki/w/Smithing): 10% at the per-metal level
   (bronze 9, iron 19, steel 27, mithril 38, adamant 47, rune 57, orikalkum 62, necronium 74, bane 81, elder rune 92,
   primal 103; silver/gold/platinum none), extra bars straight to the metal bank, no extra XP, messages
   "You manage to make 1 extra bar! It has been sent to your metal bank." / primal "You manage to make 5 extra bars!
   They've been sent to your metal bank.". Modified blacksmith's helmet +1%; Varrock armour 4/3/2/1% on its metal tiers
   ([Template:Varrock armour](https://runescape.wiki/w/Template:Varrock_armour)).
4. **Beneficial equipment** (Smithing "Beneficial equipment"; `Native950SmithingBoosts`):
   - [Blacksmith's outfit](https://runescape.wiki/w/Blacksmith%27s_outfit): 1% per piece + 1% set (6%), smelting gauntlets
     count as the gloves; applies to forging strikes and smelting. Blacksmith's top = highest owned Varrock armour tier.
   - Smelting gauntlets (or blacksmith's gloves with gauntlets owned): smelted bars deposited into the metal bank
     ([Metal bank](https://runescape.wiki/w/Metal_bank): "bars are not automatically deposited ... unless smelting gauntlets are worn").
   - Varrock armour double progress per strike (4/3/2/1%), crystal hammer +1% double progress on core metals.
   - [Smithing cape](https://runescape.wiki/w/Smithing_cape) perk: reheating arms "+5 base progress" for the next strike
     (added before the heat multiplier: "BaseProgress(10 + 5 + 5 + 1 + 1) * HeatValue(2.0)").
   - [Smithing autoheater](https://runescape.wiki/w/Smithing_autoheater) 47069 (and advanced 47871, treated as the basic
     device): at 0% heat, 5 coal (metal bank first, then backpack) restores 30% heat.
   - [Ring of forging](https://runescape.wiki/w/Ring_of_forging) 2568: iron bar from 1 iron ore; 140 charges on the
     ACCOUNT (FeatureState tag 145), the ring worn on the 140th disintegrates.
5. **Blast Furnace** - [Blast Furnace](https://runescape.wiki/w/Blast_Furnace), new `Native950BlastFurnace` on the real
   Keldagrim map objects (probe `tools/skills11/BlastFurnaceScan.java`): conveyor belt 9100 (Put-ore-on), pedals 9097,
   coke 9088 (spade -> spadeful of coke 6448), stove 9085 (Refuel), pump 9090, temperature gauge 9089 (Read), sink 9143
   (Fill), bar dispenser multiloc 9092 via varbit 3622 (9093 Search / 9094 pouring / 9095 Cool / 9096 Take).
   Steel/mithril/adamant/rune from their primary ore only (NO coal/luminite - the brief's "half coal" is not the current
   wiki rule), XP 17.5/30/37.5/50 per bar, 28 ore per player, the 28-bars-in-dispenser refusal message, 60 Smithing
   (non-boostable) or 2,500 coins for 10 minutes (1,250 with ring of charos (a)), Firemaking/Strength/Agility 30 for
   stove/pump/pedals, red zone burns 20% of max life points and stops the pump, bars cooled with a bucket of water.

## Values / ids
Unfinished smithing item 47068; metal-bank placeholder 47066; autoheaters 47069/47871; ring of forging 2568; smelting
gauntlets 776; blacksmith's helmet/top/apron/boots/gloves 25195/25196/25197/25198/25199; modified blacksmith's helmet
32280; Varrock armour 1-4 11756/11757/11758/19757 (+42485-42488); Smithing cape 9795/9796 + hooded 34280; crystal hammer
32640/32641; coal 453; iron ore 440; Blast Furnace ids above, spade 952, bucket 1925, bucket of water 1929, coins 995,
ring of charos (a) 6465, ores 440/447/449/451 -> bars 2353/2359/2361/2363.

## Retail interfaces
No new interface bound. The forge/furnace screen (interface 37) and metal bank (487/858) were already native; the 24 new
rows appear in its existing upgrade grid (+4/+5 buttons). Blast Furnace uses object options and chat messages (the
retail bar-stock interface and the Foreman's plan are not bound).

## Shared-file insertions (all marked `// SKILLS11 smithing:`)
- `Native950Interactions.java`: +1 line skillOption (`Native950BlastFurnace.accepts`), +1 line dispatch
  (`Native950BlastFurnace.use`), +1 line findObject multiloc (`Native950BlastFurnace.matches`), +1 line item-on-object mode 4
  for 47068 on a forge, mode-4 dispatch wrapped with `Native950Smithing.useItem`, +1 line inventory examine for 47068.
- `Native950FeatureState.java`: +1 line decode validation for tag 145.
- `Native950MetalBank.java` (smithing-owned): new `credit`/`debit` methods (marked).
- Smithing-owned files changed: Native950Smithing, SmithingAction (rewritten), SmithingProject (rewritten),
  SmithingReheat, SmithingAssets, SmithingMetals, Smelting, smithing-metals-950.tsv (comment only).
- Acceptance counters: `Native950ForgeUiAcceptance` anvil choices CORE_ROWS+57 -> CORE_ROWS+57+24 (marked);
  `Native950Smithing.ROW_COUNT` 872 -> 896 (constant, used by Forge UI/Smithing acceptances).
  `Native950ProductionThirdPassAcceptance` needed no counter change (no smithing counter there).

## Save tags
FeatureState **tag 145** = ring of forging account charges (version byte 1 + charges used 1-139; absent = 0; a corrupt
field is dropped alone). Unfinished items use existing per-item state (no tag). Tags 146-149 and module id 167 unused.

## Tests
- NEW `Native950SmithingSkills11Acceptance`: PASS (metal-bank elder rune platebody +5 = 80 banked bars + 80,000 XP; two
  rune platebodies through a mid-project `Native950SaveStore` encode/decode relog = exactly 2,400 XP, 8.8 XP first strike,
  examine text; double bars rune/primal with pinned RNG + messages; ring of forging charges/disintegration; outfit 6%;
  gauntlet deposit; cape +5; autoheater; Blast Furnace full loop, fee, red zone). Fails on master (row count 872, no
  47068 flow, no double bars/Blast Furnace classes).
- `Native950SmithingAcceptance`: PASS (updated to the unfinished-item semantics: cancelling keeps the unfinished item,
  roster 896, primal rows 66, bars beyond 20 go to the metal bank in the fixture).
- `Native950ForgeUiAcceptance` PASS, `Native950SmeltingAcceptance` PASS, `Native950MetalBankAcceptance` PASS,
  `Native950CraftingRoutingAcceptance` PASS, `Native950QTheKnightsSwordAcceptance` PASS, `Native950TutorialAcceptance` PASS.
  `Native950ProductionThirdPassAcceptance` fails exactly as on master (known-failing: crafting count 443 vs 725).
- JUnit: `Native950SmithingActionTest` rewritten - the 11 old engine-loop cases (built on the removed session-only
  project and a cache-less fixture that cannot resolve roster rows) are replaced by 4 new table/state tests (unfinished
  item state round trip incl. the charge-overwrite trap, per-strike XP sums, cape/superheat progress, boost + Blast Furnace
  tables); the loop behaviour is covered by the two acceptances above. Class: OK 10 tests.
  JUnit gate: see "Gate results" below.

## Still missing vs the wiki (and why)
- **Artisans' Workshop**: ceremonial swords (design chance, forge/trough/grind minigame), burst pipes (instanced objects),
  respect (1%/10k XP) and Egil's reward shop (Solemn Smith, outfit pieces, luminite injector +1 progress) - not built:
  needs a reward-shop NPC/UI and per-player instanced objects; too large for this pass. **Track rails are not on the
  current wiki** (historical) and were not built.
- **Masterwork armour chain** (alloy bars -> glorious bar -> plates ... riveted pieces) and **trimmed masterwork**; the 8
  47066 masterwork weapon rows (2642=62) and **alloy armour spikes** depend on it. Not built (large multi-item chain).
- Blast Furnace: drive belt/pipe/cog breakage + Crafting repairs (50 XP), coke burning while idle, the Foreman's fee
  dialogue and plan, Ordan unnoting, run-energy drain from pedalling, team play (state is per player, session-only).
- Unfinished item destroyed on death (DeathLedger is engine/death code; known-failing acceptance) - not wired.
- Scroll of efficiency, Orthen furnace core, luminite injectors, powerburst/juju interplay beyond the existing hooks,
  Superheat Item reheating (Magic owns spells), tuned bane, Stealing Creation, Dungeoneering smithing.
- Advanced autoheater "overheat" mode (60% for 50 coal) - treated as the basic autoheater.

## Approximations (APPROX, wiki silent)
- Autoheater and ring-of-forging-disintegration message texts.
- Varrock armour/helmet extra double-bar chances apply even below the metal's 10% milestone (wiki only says they
  "further increase" the chance).
- Double progress rolls (Varrock armour + crystal hammer) are one additive roll, independent of the Invention Rapid/Tinker roll.
- Blast Furnace gauge model (0-100, green 60, red 80; +10/+6/+3 per pump tick by stove fill; 1 coke per 3 pump ticks;
  cools fully when pumping stops; one 3-tick pedal cycle); fee is charged at the belt instead of by the Foreman.
- Base-11 x1.6/x1.3 rounding (unchanged from the fourth pass).

## LIVE checks for the user
- `;;nxt smithing` (anvil 113258, forge 113259, furnace 113261 near 3229,3254): Begin Project -> an "Unfinished smithing item" appears in the
  backpack, the bars are gone; XP ticks up on every strike; log out mid-project and back in -> examine the item, progress
  kept; use it on the forge to reheat.
- Put 80 elder rune bars in the metal bank (anvil "Deposit-all"), hold an elder rune platebody + 4, open the anvil, pick
  the +5 upgrade -> Begin Project.
- Smelt rune bars at 57+ Smithing and watch for the green double-bar message; wear smelting gauntlets -> bars go to the
  metal bank. Wear a ring of forging and smelt iron bars from 1 ore each.
- Blast Furnace: Keldagrim (1940,4960): Put-ore-on the conveyor belt, Pedal, collect coke with spades, Refuel the stove,
  Operate the pump until the bars pour, Fill a bucket at the sink, Cool then Take at the dispenser.

## Gate results (full build out/smithing-full, commit a35f9af)
- `q_compile_full smithing`: OK. `q_check_eol smithing`: 0 rewritten files (edited lines keep master EOLs).
- JUnit gate: **OK (3180 tests, 344 suites)**. Baseline 3187: -11 old engine-loop cases in Native950SmithingActionTest
  (session-only project API removed) +4 new cases = -7; no failures.
- Acceptance gate: Native950SmithingSkills11Acceptance, Native950SmithingAcceptance, Native950SmeltingAcceptance,
  Native950ForgeUiAcceptance, Native950MetalBankAcceptance, Native950CraftingRoutingAcceptance: **6/6 PASS**.
  Also run via q_run: Native950QTheKnightsSwordAcceptance PASS, Native950TutorialAcceptance PASS,
  Native950ProductionThirdPassAcceptance fails as on master (known list).
