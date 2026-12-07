<!-- skills11p2 smithing report, 29 Sep 2026 -->
# SKILLS11 PASS 2 - Smithing (29 Sep 2026)

Branch q2/smithing, head 0013fe9, in temp/skills11p2. The baseline is f15ca7d, which equals the live Valthyron952 tree including
pass 1. The branch was merged into temp/skills11p2/repo master and synced to Valthyron952. It was not deployed.
Pass overview: protocol-analysis/skills11p2-pass-2026-09-29.md.

## Coordinator review and merge notes
- Verdict: ACCEPTED. I checked the glorious bar against the wiki (Glorious bar), and it matches: 1,001 folds in sets of 60,
  at any anvil except Ashdale's, made from concentrated, then enriched, then immaculate alloy bars.
- Merge:
  - FeatureState tags 146 and 147 were unioned next to herblore's 151.
  - The spawns.json rows (Ordan 2564, Foreman 2553) were unioned.
  - As the agent asked, the smelting counter in Native950ProductionThirdPassAcceptance was raised from 17 to 21 at merge. That
    program still stops earlier, at its known crafting-count line.
- Merged gate: JUnit OK 3,338 tests in 367 suites (baseline 3,260 / 355); acceptance 305/349 - the 44 failures are all on the baseline known-failing list with identical first errors, Native950CursePrayerAcceptance now passes (off the list), and all 22 Native950<Skill>Skills11/Skills11P2 acceptances pass (master 6a75cd4).

---

# SKILLS11 PASS 2 - Smithing report (29 Sep 2026)

Branch `q2/smithing` (worktree `temp/skills11p2/wt/smithing`), base master `f15ca7d`. Gold standard: the current RS3 wiki, pages
re-fetched 29 Sep into `temp/skills11p2/wiki`. Every id was checked by name in `dumps/items.txt`, `npcs.txt`, `objects.txt` (2721)
and pinned (SHA-256) or name-checked at runtime against the cache.

## Implemented (with wiki citations)

### 1. Masterwork chain (P1) - `Native950SmithingMasterwork` (new) + roster `smithing-recipes-skills11p2-950.json` (23 rows)
Wiki: Smithing#Masterwork armour, Masterwork equipment, and the item page of every step.
- **Alloy bars at any furnace**, from backpack + metal bank, 99 Smithing, 10 XP, 4 ticks each (Concentrated/Enriched/Immaculate alloy
  bar pages): concentrated = 1 each of the 10 core bars bronze..elder rune; enriched = 5 concentrated; immaculate = 10 enriched.
  **Primed glorious bar** = 1 glorious + 100 primal bars, 110, 10 XP (Primed glorious bar). No double bars (the modified helmet
  rule of 14 Jan 2019; alloy bars have no double-bar level). Appended to `Native950Smelting.recipes()` (17 -> 21 rows).
- **Folding** (Partially folded alloy bar, Glorious bar): immaculate bar on an anvil (or clicking the anvil while holding a partially
  folded bar) folds it in sets of 60, 2 ticks and 1 XP per fold; 1,001 folds (17 sets, 1,001 XP) -> glorious bar. The fold count
  lives on the item (charges + UUID, like the unfinished smithing item, so it banks/saves); examine
  "This Partially folded alloy bar has been folded N times". Not affected by heat or progress boosts.
- **Anvil projects** through the existing unfinished-item engine: masterwork melee plate (glorious bar, 10,000 progress, 10 XP),
  curved plate (10,000/10), untempered piece (10,000/10), masterwork armour piece (1,000/10), masterwork rivets (steel bar -> 10,
  300 progress, 75 XP), masterwork melee armour trim (elder rune bar + malevolent essence + praesulic essence (melee), 1,000/100),
  trimmed helm/gloves/boots/platebody/platelegs (piece + 2/1/1/5/3 trims, 200/100/100/500/300 XP), armour spikes (alloy)
  (1,000 spikes + concentrated alloy bar, 100 progress, 100 XP), and the masterwork 2h sword chain (pommel, unwrapped grip, cross
  guard centre piece, quillon, sword trim, unfinished blade, cross guard, hilt, shaped blade, unsharpened blade, masterwork 2h sword;
  110 Smithing, 10 XP each, sword 200 XP). All values are the wiki's and match the cache params (dump tool
  `tools/Native950SmithingSkills11P2AssetDump.java` aborts on any mismatch; 47066 metal-bank amounts are reconciled against the wiki
  inputs). Masterwork heat: masterwork materials have no core-metal bonuses (Heat: "any core metal item (but not masterwork)") -
  cold start at an anvil, base 10, cap 300+3S+3F, 6-tick reheat.
- **Instant anvil rows** (forge UI paths verified): lined piece (armour piece + leather, 10 XP, 2 ticks), unfinished helm/body/legs/
  gloves/boots (2/5/3/1/1 lined pieces, 20/50/30/10/10 XP, 5 ticks), final masterwork pieces from the unfinished riveted pieces
  (200/500/300/100/100 XP, 10/25/15/5/5 ticks from the helm/platebody pages).
- **Riveting** ("Apply Rivets" backpack option): one rivet every 5 ticks, 1 XP each (20 XP for the helm's 20 rivets), 20/50/30/10/10
  rivets (120 for a set), via the partially riveted piece (count on the item).
- **Gates**: It Should Have Been Called Aetherium = the five elder rune +5 armour pieces made (tracked on completion, FeatureState tag
  146); per the achievement page "the process can proceed as far as unfinished masterwork melee pieces", so only the final pieces,
  trims and trimmed pieces are gated (trimming also needs While Guthix Sleeps - coded as one predicate, open while quest 145 is not
  native). The masterwork 2h sword needs It Still Should Have Been Called Aetherium (primal +5 set). Sword parts obey
  "You may only work on one masterwork piece at a time."
- **Metal-bank rows**: the 8 cache rows with 2642=62 and 47066 inputs are the 6 masterwork 2h sword parts (now admitted, bars
  drawn from the metal bank) and the 2 masterwork staff parts (58480/58484), which Runecrafting's `Native950RunecraftingMasterwork`
  already builds - left there to avoid a duplicate.

### 2. Artisans' Workshop, current content (P1) - `Native950SmithingWorkshop` (new)
Wiki: Artisans' Workshop, Respect (Artisans' Workshop), Burst pipe, Artisans' Workshop Reward Shop (stock template), Luminite injector.
- **Respect**: 1% per 10,000 XP of a smithing item completed inside the workshop (x3035-3063, y3332-3348), awarded on completion,
  capped at 100% (extra lost; green message), +5% with the Falador shield 4; masterwork components give none. FeatureState tag 147.
- **Burst pipes**: the six pipe multilocs 113228..113253 (varbits 43053-43058; forms pipe / burst / luminite pipe / luminite burst)
  burst per player (session only, as the wiki says). Mend: 50 Smithing (boostable), 2 x base Smithing level XP, +50 with Repair
  expert, +20% with the Brooch of the Gods; ~1/23 of 1% respect per pipe; Quick repairs halves the mend time.
- **Egil's Rewards** (NPC 129 "Rewards"): Quick repairs 5%, Repair expert 15%, Solemn Smith I-V 20/40/60/80/100% (+1% burial-set XP
  each, applied in the project's total XP), luminite injector 100%, random unowned blacksmith's outfit piece 50%.
- **Luminite injector** "Activate" inside the workshop: +5 minutes of a world buff (reset on restart), +1 base progress per swing
  inside the workshop; pipes redraw in their luminite form.
- Burial equipment already existed (burial anvils 113268 are in the workshop).
- NOT built: ceremonial swords (a separate minigame interface - plan, 16 hammer buttons, scoring), the cosmetic outfit unlocks,
  cannon upgrades, Sword Polishing Kit/Ceremonial Swordsmith/Sword Orders (they only affect ceremonial swords). The basement and
  track rails are historical (7 Jan 2019) and were not built.

### 3. Blast Furnace extras (P2) - `Native950BlastFurnace` (smithing-owned)
Wiki: Blast Furnace (Broken parts, Experience table), Ordan, Blast Furnace Foreman.
- Other-skill XP: Agility 2 XP/s pedalling (3.6 per 3-tick cycle), Strength 4 XP/s pumping (2.4/tick), Firemaking 5 XP per load.
- Drive belt / cogs break while pedalling, pipes while pumping (world-shared broken forms 9103/9105/9117/9121 spawned over
  9102/9104/9116/9120); a broken belt does not move ore and the furnace does not heat; "Repair" needs 30 Crafting and a hammer and
  gives 50 Crafting XP.
- The fee (2,500 / 1,250 with ring of charos (a)) is now paid to the Blast Furnace Foreman (Talk to), no longer taken at the belt
  (pass-1 bug vs the Foreman page). Ordan (2564) unnotes ores up to runite for free (item on NPC). Ordan and the Foreman were not
  spawned: appended to `data/npcs/spawns.json` at the wiki pins (1936,4966) / (1944,4958).

### 4. Other
- **Advanced smithing autoheater overheat mode** ("Change mode"): 50 coal -> 60% heat (pass-1 treated it as the basic device - bug).
- **Scroll of efficiency** ("Read", 55 Smithing + 55 Dungeoneering, consumed): each bar in the recipe 2% refund (2.5% with the
  Orthen furnace core worn) on completing an anvil project, wiki message, to the metal bank.
- **Armour spikes in combat** (`Native950SmithingSpikes`): typeless damage = current Smithing level, x2 with a shield, x1.5 floored with
  a defender, alloy spikes 10% chance of 100-1000%; spikes in backpack or ammo slot; melee weapons only; melee (param 2821) torso and
  legs; adjacent attacker; one spike per activation; hit or blocked.
- **Unfinished item on death**: verified the existing kept-on-death rule (`never`) destroys it; acceptance check added.

## Pass-1 bugs found and fixed
- Advanced autoheater had no overheat mode (wiki: 50 coal -> 60%).
- Blast Furnace fee was charged at the conveyor belt; the wiki's Foreman takes it.
- Pass-1 re-checks that held (29 Sep pages): double bar levels/messages, Varrock armour tiers, BF bar XP 17.5/30/37.5/50, 60 Smithing /
  2,500 coins / 10 minutes, ring of forging 140 charges, smelting/heat tables, metal-bank row bars/XP (the dump tool re-verified them).

## Values / ids
Alloy bars 45984/45986/45988, partially folded 45990, glorious 45991, primed glorious 57444, primal bar 57435, plate chain
45993/45995/45997/45999, lined 46001, rivets 46003, unfinished/partially riveted/riveted/final pieces in `Native950SmithingMasterwork.PIECES`,
trim 46036, trimmed 46038/46043/46048/46053/46058, essences 46032/46034, leather 1741, armour spikes 47071/47872, sword parts
57446-57455/57462 (+ gold bar 2357, 57440/57442/57458/57461), elder +5 set 45680/45742/45711/45835/45804, primal +5 set
57290/57352/57383/57259/57228, scroll 19670, Orthen furnace core 50806 (off-hand), luminite injector 44837, advanced autoheater
47871, Falador shield 4 19749, Brooch of the Gods 50462, blacksmith's helmet add-on 32276, Egil 129, Ordan 2564, Foreman 2553,
workshop pipes 113228-113257, BF parts 9102-9105/9116/9117/9120/9121.

## Retail interfaces
The forge/furnace screen (interface 37) now offers every masterwork product and alloy bar through the cache UI enums (paths verified
in the acceptance). Egil's shop and the Foreman use the chat choice menu (the retail reward-shop interface is not bound).

## Shared-file insertions (all marked `// SKILLS11P2 smithing:`)
- `Native950Interactions.java`: backpack examine line (fold/rivet counts); backpack option line (Apply Rivets / Read / Change mode /
  Activate); NPC-claim chain line + dispatch line (`Native950SmithingWorkshop.handlesNpc/interactNpc`: Egil Rewards + Foreman);
  item-on-NPC line (`Native950BlastFurnace.ordan`).
- `Native950FeatureState.java`: 2 decode-validation lines (tags 146, 147).
- `Native950MeleeCombat.java`: 1 line in `damage()` (`Native950SmithingSpikes.attacked`).
- `data/npcs/spawns.json`: 2 appended rows (Ordan, Foreman).
- Smithing-owned files changed: Native950Smithing, SmithingAssets, SmithingAction, SmithingProject, SmithingBoosts, Smelting,
  BlastFurnace, ForgeUi (`pathForProduct`: a product with 7804 but no 7806 base - the masterwork steps - is a grid product, not an
  upgrade step). Acceptances adjusted (marked): Native950SmeltingAcceptance (17 -> 17+4 rows, loops the first 17),
  Native950SmithingAcceptance (Aetherium flags set before the atomic loop; unbankable spikes go to the backpack), pass-1
  Native950SmithingSkills11Acceptance (roster 896 -> 919, BF rng pinned, fee paid to the Foreman). Reheat / unfinished-item API signatures unchanged (Magic's Superheat).
- Counters: `Native950Smithing.ROW_COUNT` 896 -> 919; anvil choices +35 in `Native950SmithingAcceptance` and `Native950ForgeUiAcceptance`
  (marked); `Native950Smelting.recipes()` 17 -> 21 - `Native950ProductionThirdPassAcceptance` line 61 still says 17, but that program
  already fails earlier (line 40, crafting 443) on master, so its first error is unchanged; the coordinator should bump it to 21.

## Save tags
- **146**: version 1 + int flags (bits 0-4 elder +5 pieces, 5-9 primal +5 pieces, 10 scroll of efficiency read, 11 overheat mode).
- **147**: version 1 + respect (XP-equivalents 0-1,000,000) + unlock bits (Quick repairs, Repair expert, Solemn Smith I-V).
Both validated in `Native950FeatureState.decode` (a corrupt field is dropped alone). Fold/rivet counts use per-item state (no tag).
Module id 167 unused.

## Tests
- NEW `Native950SmithingSkills11P2Acceptance`: PASS (11 scenarios: roster vs wiki + UI paths; alloy bars; folding 1,001 XP; plate
  10 XP; lined/unfinished/rivets/Aetherium gate/final/trimmed; primed glorious + pommel metal-bank row; scroll/Orthen/overheat;
  workshop respect/pipes/rewards/Solemn/injector; Blast Furnace extras; death; armour spikes). Fails on master (no classes/rows).
- NEW JUnit `Native950SmithingSkills11P2Test` (6 tests). JUnit gate: **OK 3266 tests, 356 suites** (baseline 3260/355, +6/+1).
- Gate (full build out/smithing-full, commit 0013fe9): `q_compile_full` OK, `q_check_eol` 0 rewritten files.
  JUnit gate OK 3266 tests / 356 suites. Acceptances PASS: Native950SmithingSkills11P2Acceptance, Native950SmithingSkills11Acceptance,
  Native950SmithingAcceptance, Native950SmeltingAcceptance, Native950ForgeUiAcceptance, Native950MetalBankAcceptance,
  Native950CraftingRoutingAcceptance, Native950DefensiveAcceptance, Native950MeleeAcceptance, Native950WorldSpawnsAcceptance (timed out
  once under full machine load, PASS on rerun), Native950QTheKnightsSwordAcceptance, Native950TutorialAcceptance. Known failing with
  the SAME first error as baseline: Native950ProductionThirdPassAcceptance (crafting 443 vs 725), Native950WorldAcceptance (NPC 20112),
  Native950MeleeFourthPassAcceptance (100-life-point hit bytes).

## Still missing vs the wiki (and why)
- Ceremonial swords (minigame UI), cosmetic outfit unlocks, cannon upgrades, respect enhancer, Work on Your Artisan achievements.
- Masterwork 2h sword steps outside Smithing (whetstone sharpening, wrapped grip, moonstone), Spear of Annihilation, masterwork bow,
  custom-fit/augmented/spiked trimmed armour, repairing broken masterwork.
- Orthen furnace core: only its scroll-of-efficiency effect (Superheat Form prayer cost = Prayer; Breakdown Furnace Core buff = Invention).
- Blast Furnace team play (furnace contents are per player): "1 XP per bar loaded by others"; run-energy drain from pedalling; the
  Foreman's plan diagram and blast fusion hammer shop.
- Armour spikes: the "every 2 ticks, up to 8 enemies" cadence is approximated as one activation per enemy attack.
- Dungeoneering smithing, Stealing Creation, tuned bane ore (P3).

## Approximations (APPROX, wiki silent)
Masterwork heat (no bonuses); burst chance 20% per completed workshop item; mend 4 ticks (2 with Quick repairs); pipe respect 1/23 %;
100%-respect, injector, pipe, Ordan, Foreman, belt/pipe and autoheater-mode message texts; BF break chances 2%/pedal cycle, 1%/pump
tick; scroll refunds go to the metal bank; workshop bounds from the wiki map square.

## LIVE checks for the user
- `;;tele 3043 3336` (Artisans' Workshop): smith at the anvils, watch respect via Egil's "Rewards" (title shows %), mend a burst pipe
  (steaming), buy Repair expert, activate a luminite injector.
- Any furnace with 99 Smithing and one of each core bar in the metal bank: smelt a concentrated alloy bar; 10 enriched -> immaculate;
  use it on an anvil to fold (60 per click, examine shows the count).
- Anvil with a glorious bar: Masterwork melee plate (10,000 progress). Unfinished masterwork piece: "Apply Rivets" with rivets.
- Keldagrim Blast Furnace (1940,4960): talk to the Foreman below 60 Smithing; use noted ore on Ordan; repair the drive belt when it breaks.
