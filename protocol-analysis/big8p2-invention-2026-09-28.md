# BIG8P2 - Finish Invention (pass 2) - report (28 Sep 2026)

Branch `q/invention` in `temp/big8p2/wt/invention` (base 8746a91, 15 commits, head 0d600f1).
Everything is native-950 code in new `Native950Invention*` files plus one-line marked hooks (`BIG8P2 invention`)
in shared files. XP is exactly 1x wiki. Quest gates that are not native stay ungated (as the native rings/trees).

## 1. What was built (wiki pages cited per item)

### 1.1 Retail interfaces bound (replacing chatbox menus)
- **Gizmo creation board 1712** (wiki "Gizmo", "Perks"): add/drag/remove/swap/clear materials, live perk preview
  (script 12188), Create/Repeat, result panel (12192) / refusal (12195), 5- and 9-slot (ancient) shells. The client
  data it needs is now sent natively: material counts (varps 5997.. keyed by material DB id, script 12054),
  discovered-blueprint bitsets (varps 5981/5982/5983/6633/7249/12212, script 12059), board varps 5988 + 6079..6087.
- **Materials 1709** (Invention skill icon op 1 / "View stored components") and **Perks 1713** ("Check perks" on a
  built gizmo).
- **Technology trees 467 (tasks) and 1762 (tree)** (wiki "Technology tree", "Dwarven/Cave goblin technology tree"):
  tasks from DB table 10 via enum 863 (parts / components / devices), currencies, purchases, tier flags, the
  15-blueprint discovery gate, noticeboards 102692-102694. Save tag 77.
- UI hashes pinned in `resources/native950/invention/invention-ui-950.properties` (`Native950InventionUiPins`).

### 1.2 Invention Guild and machines (wiki "Invention Guild", "Machines", each machine page)
- Guild entrance multiloc 100850 (varbit 30233 = 1 "Invention guild"), exit 100937, bank chest 100955, parts bin,
  noticeboards; tutorial-complete varbit 30223 = 105 for players with Invention.
- Machines: 3 generators + 10 machines (auto disassembler, tanner, plank maker, herb cleaner / potion, alchemiser,
  ...) with power/capacity/charges, hourly processing including offline catch-up (<= 1440 h), hotspot varbits
  37589/37597..37601, generator 37593. Save tag 78. Build/Manage/Modify/Remove are chatbox menus.

### 1.3 Devices
- **Manufactured skilling tools** (wiki "Pyro-matic", "Hammer-tron", "Binding rod", "Pickpocketing bag",
  "Fishing rod-o-matic"): wield conversion from "(new)", Convert, charge-pack drain, item XP (Firemaking/RC 6.5%,
  Smithing 7.8%, Thieving 3.2%).
- **Spring cleaner** (wiki "Spring cleaner", "Calculator:Spring cleaner"): research (floor(creation XP x 0.75) x
  1/2/3/4 bonus XP, one spring each), dismantle to bank (70/72/74/75%, partial keeps the core, failure leaves the
  drop and uses no spring, "unable to find enough space in your bank"), high alch of salvage (2000+, wiki coin
  table, counts to upgrades), disassembly of salvage (3000+, no spring, no upgrade progress), springs/tight springs
  (one charge each, cap 250,000), cumulative upgrades 200/600/1,800/4,000/10,000 performed on the carried cleaner,
  "Quick upgrade", pocket slot from the 2000, noted drops only at the 9001, red "Springs left" at <= 10.
  74 research rows in `resources/native950/invention/spring-cleaner-950.tsv`. Hooks after the drop cleaners in the
  native kill loot and boss floor loot.
- **Native bonus experience** (wiki "Bonus experience"): per-skill pools (cap 100,000,000) drawn by every ordinary
  award (doubling it until spent) in the native `Skills` XP path.
- **Gizmo bags** (wiki "Small/Medium/Large gizmo bag"): 10/15/20 gizmos, exact item state (perks, ranks, UUID)
  kept per player so an upgraded or re-made bag keeps its contents; Open lists and withdraws, gizmo-on-bag deposits.
- **Mechanised siphon** (wiki "Mechanised siphon"): 50 + 50 siphons, level 4-20, per-type toggles, backpack or
  pocket, auto-siphon exactly at the chosen level from the item-XP owner (the manual siphon's XP and keep rules).
- **XP Capacitor 5000** (wiki "XP Capacitor 5000"): Activate -> charging (half of all item XP stored, maxed items
  still fill it, one charging capacitor), 100,000 -> charged, Activate -> used (double item XP until empty, maxed
  items do not drain, "Your XP capacitor runs out of charge and breaks down in your hands."). Charges on the item.
- **Urn enhancer** (+25% urn teleport XP for 20 charge-pack charges, wiki message), **auto-sanctifier** (3.5x
  bury/scatter and bonecrusher, 50 charges, pocket or backpack, Dragon Rider amulet / Prayer brawling gloves
  cancel without using charges, powder of burials still uses charges), **enchanted notepaper** (item on notepaper
  notes every identical item, one sheet each), **portable fairy ring** (10 charges, codes of the native network,
  Teleport to Zanaris, crumbles at 0), **spirit tree re-rooter** (10 charges, native spirit tree destinations),
  **herb protector** (growing herb patch cannot be diseased), **soul-in-a-box** (distracting soul NPC 22208 for a
  minute at 1/30 divine charge, +2% pickpocket within 10 tiles, stacks like gloves of silence), **calorie bomb**
  (fill with 5 fish; deploy heals self 120% / 4 allies within 2 squares 100% of the wiki table, monsters 5%;
  2-minute deploy and 1-minute heal limits; wiki LP / 10 = native LP), **B.A.N.K. Stander** (3.33% per 10 ticks
  beside a bank booth/chest/counter, breaks into 5 x 25 common parts excl. crystal + 4 uncommon excl. refined + 1%
  a rare), **mining / fishing / woodcutting accumulators** (1% per critical swing / failed catch / failed chop with
  a charged pack, full at 100%, Study for 2,500 XP).

### 1.4 Perks with new hooks (wiki page of each perk)
Energising (accuracy), Taunting, Flanking (stun removal), Brief Respite (healing part), Charitable, Pyromaniac,
Tinker, Rapid, Careless, Breakdown (not on bars), Wild Runes, Polishing (runecrafting), Oblivious, Prosper.
910 perk id 4 needs no migration: "Eruptive (formerly Equilibrium)" is the same id (retail rename 4 Mar 2024).

### 1.5 Disassembly restricted areas (wiki "Disassemble")
Active Daemonheim run, PvP Wilderness, Barrows crypt region (55,151), Castle Wars (37,48), essence mine (45,75).
Uses the dungeoneering agent's `Native950Dungeoneering.interrupted(p)` for the Daemonheim run.

## 2. Save tags (feature state; old saves load - absent or unreadable data is a fresh state)
- 77 technology trees; 78 machines; 79 device state (version byte + length-prefixed sections: spring cleaner,
  bonus XP pools, gizmo bag contents, mechanised siphon). 75/76 are pass 1's (unchanged).
- Per-item charges (capacitor, sanctifier, travel devices, accumulators, B.A.N.K. Stander) use the item's own
  charge count, saved by `Native950ItemState`.

## 3. Shared files touched (local one-line insertions marked `// BIG8P2 invention`, EOL preserved, q_check_eol 0)
Native950Interactions (button / drag / close-modal / tick / object accept+use routes), Native950ActionRouter (guild
bank chest whitelist), Skills (bonus-XP draw), Native950Loot + Native950BossLoot (spring cleaner after the drop
cleaners), Native950Firemaking, Native950SmithingAction, Native950Production (smithing devices), Native950Runecrafting,
Native950Thieving (Oblivious, soul-in-a-box), Native950AbilityLoadout (Energising), Native950DefensiveAbilities
(Taunting, Brief Respite), Native950OffensiveAbilities (Flanking), Native950Urns (urn enhancer), Native950Prayer and
Native950DropCleaners (auto-sanctifier), Native950Farming (herb protector), Native950Fishing and content Mining /
Woodcutting (accumulators). Invention-owned pass-1 files extended: Native950ChargePack (spendSeconds/spendCharges,
device tick), Native950InventionItems/Experience/Discovery/Gizmos/Disassembly/ToolPerks/CombatPerks.

## 4. Tests (real encrypted client input through the session router, real ticks, RNG pinned where random)
New acceptances (all PASS; all FAIL on master, where the classes/behaviour do not exist):
- Native950InventionScreensAcceptance (1712 board, 1709, 1713)
- Native950InventionDevicesAcceptance (skilling devices + perks)
- Native950InventionGuildAcceptance (guild, machines, tech trees)
- Native950InventionSpringCleanerAcceptance (58 checks; real adamant dragon kill through the native loot path)
- Native950InventionPocketDevicesAcceptance (60 checks; gizmo bags, mechanised siphon, capacitor)
- Native950InventionSupportDevicesAcceptance (58 checks; urn enhancer, soul, sanctifier, notepaper, herb protector,
  calorie bomb, B.A.N.K. Stander, accumulators, fairy ring, re-rooter)
Gates: see section 7 (JUnit and acceptance results of the final build).

## 5. Not built / differs from the wiki
- **Discovery screen 1708** not bound (the chatbox optimisation board from pass 1 remains): its blueprint list is
  computed by the client from quest, Hall of Guthix reputation, reward-shop and ancient-study state the native
  server does not publish, so the retail list would disagree with native availability. Decode notes are in
  `status/invention.md`.
- **Check invention 1711** not bindable: script 12199 reads per-item object vars that native does not send.
- **Machine screens 1901/1598, spring cleaner 1615, gizmo bag 1900, mechanised siphon 1899**: chatbox menus
  (1899 is varbit-driven - 37573..37579 - and is the next candidate).
- Devices not built: divine-o-matic vacuum (energy-to-charge rates unpublished), potion reservoir (needs potion
  timer auto-drink), teleportation compactor, combat dummy MKII, electrified trap, kinetic cyclone / Oldak coil
  (no native cannon), sprinkler MK1, furniture depacker, whetstone (no native repair system), book switcher (only
  the standard spellbook is native), Dungeoneering lock melter (dungeoneering agent), auto-screener (archaeology
  excavation code, other agent), monkey mind-control helmet (retail: no current use), pogo stick (cosmetic).
  Mechanised chinchompa is wieldable through the native equipment path (red-chinchompa type).
- Perks not built: Glow Worm (no native darkness/light system), Naturalist (its buffs belong to D&D systems),
  Hasty/Preservationist (archaeology agent), cosmetic perks.
- Approximations: spring cleaner modes per category (not per item), partial/full dismantle split 50/50 (unpublished);
  accumulators 1% per event for mining/fishing (published for woodcutting only); herb protector applied to a growing
  herb and consumed on application; B.A.N.K. Stander "bank" = adjacent bank booth/chest/counter; Drorkar/Oldak are
  not spawned (tech-tree specialisation at the noticeboard).
- New game messages without a wiki transcript were kept minimal and factual (e.g. capacitor full, sanctifier empty,
  accumulator full, B.A.N.K. Stander breakdown, calorie bomb deploy).

## 6. LIVE checks needed (real client)
- Gizmo board 1712 drag/drop feel, perk preview text, result panel; 1709/1713 layout at wrapper sizes.
- Tech tree 1762/467 cells and purchase flow; guild door multiloc showing "Invention guild".
- Spring cleaner filtered/unfiltered messages and colours; bonus XP visible in the XP counter.
- Distracting soul NPC 22208 appearance; calorie bomb heal splats; portable fairy ring code chooser.
- Machine hotspot models by varbit in the guild machine room.

## 7. Gate results
- `q_compile_full invention`: OK (head 0d600f1).
- JUnit gate: OK (3132 tests) on the b42f587 build; re-run on head 0d600f1: OK (3132 tests), no new failures.
- Acceptance gate on the b42f587 build, 42 of 42 PASS: the six new acceptances, the six pass-1 Invention acceptances
  (Perks, Items, Routing, FourthPass, Placement, Archaeology) and every related skill/loot acceptance whose code has
  a hook (Firemaking, Smithing, RunecraftingDivination, RunecraftingMasterwork, ThievingFourthPass, ThievingHunter,
  FishingCooking, Woodcutting, Mining, MiningFourthPass, Prayer, PrayerFourthPass, CraftingWikiPass (urns),
  FarmingFourthPass, FarmingWikiPass, FarmingExtras, DropCleaners, Drops, BossRewards, BossKingBlackDragon,
  Defensive, Production, ProductionSecondPass, Skilling, SkillingPet, XpLamps, FairyRings, Worldnav, AreaLoot,
  RangedMagicAbility). Re-run of the 12 Invention acceptances + Drops + BossRewards on head 0d600f1: 14 of 14 PASS.
- Known-failing acceptances touched by the combat hooks (OffensiveAbilities, Abilities, CursePrayer, DeathLedger,
  MeleeFourthPass, Ranged) fail with the identical first assertion on master and on this branch (no new failure).
- New acceptances on master: all 6 FAIL (the classes and behaviour do not exist there).
- `q_check_eol invention`: 0 rewritten files; a per-line EOL audit against the base (scratch `eolcheck.py`) found and
  restored four Native950Interactions lines an earlier edit had turned from LF to CRLF (commit 8567135): now 0.
