# BIG8 - Finish Invention - report (27 Sep 2026)

Branch `q/invention` (worktree `temp/big8/wt/invention`, off 0e1613f). Not deployed, not merged.
Rules source: current RS3 wiki; ids from the 950 cache. XP 1x.

## 1. What was built

### 1.1 Gizmo creation from the 950 cache (wiki "Perks", "Calculator:Perks", "Gizmo", "Ancient gizmos", "Materials")
- **Key finding:** the 950 cache already holds the current perk-generation data. DB table 8 (index 2 group 41) =
  85 perks with rank rows `(rank, threshold, cost, ancientOnly)`, column 6 = two-slot, column 8 = "helpful perk"
  (level-20 x1.1); DB table 4 = 83 materials with per-gizmo-type `(perk, base, roll)`, category and unlocking
  blueprint. A probe cross-check against the wiki calculator's data file (MediaWiki:Gadget-perkcalc-data.js)
  found **0 differences**.
- `Native950InventionPerkData` decodes those rows (a robust DB-row decoder that honours opcode 4 = table id).
  `Native950InventionPerkRoll` is the wiki's documented algorithm: budget = 5 (6 ancient) rolls of
  random(0, floor(lvl/2)+20) floored at the level; per-slot base+random(0,roll) (x0.8 for non-ancient materials in
  an ancient gizmo); rank by threshold (ancient-only ranks only in ancient gizmos); the game's alternating
  quicksort; walk back taking perks whose cost < remaining budget; two-slot perks clear the second.
  Monte Carlo vs wiki-quoted probabilities: P6AS1 59.6% (wiki 59.53%), P5E1 1.51% (wiki 1.5%), P6E1 45.5% (45.81%).
- The 910 `perkGenerationData.json` is no longer used: it still rolled perks the wiki lists as removed and lacked
  Eruptive, Scraps, Careless, Explosive, Oblivious, Wild Runes, Preservationist, Hasty, Naturalist, all ancient
  ranks and 7 materials.
- `Native950InventionGizmos` rewritten on top: ancient shells 50176/50178/50180 -> 50177/50179/50181 with nine
  slots (level 85 + Ancient gizmos blueprint 153), ancient-only materials refused in normal shells, material
  blueprint gate (DB column 9, e.g. Knightly components need blueprint 34), junk allowed (no perks, 0 XP), per-slot
  XP from the wiki Materials table for all 82 materials (`invention-material-xp-950.tsv`, fixes Crystal parts
  337 -> 337.5), failure consumes nothing and pays nothing.
- Tradeable blueprint items 'Ancient gizmos' / 'Ancient tools' / 'XP Capacitor' (50109/50112/50115): "Study"
  unlocks the discovery project (wiki item pages); until then the workbench does not offer those three projects.

### 1.2 Perk effects (each perk's wiki page; x1.1 on level-20 items for the flagged perks)
Perks only count on worn, charge-pack-powered augmented items (main hand, body, off-hand, legs); highest rank wins.
`Native950InventionPerks` (query), `Native950InventionCombatPerks`, `Native950InventionToolPerks`, `Native950InventionWise`.
- Damage: Precise (+1.5%R of max to the minimum, not DoTs), Eruptive (ability damage x(1+0.005R)), Equilibrium
  (+6%+2%R ability damage, no criticals, lasting 30 s after unequip), Biting (+2%R crit), Demon/Dragon/Undead Slayer
  (+7%, bleeds included; 932 NPC ids from the wiki `susceptible_to` field, `invention-slayer-perk-npcs-950.tsv`),
  Genocidal (floor(5(1-A/A0)x10)/10 %), Ruthless (0.5%R per stack, 5 stacks, 20 s), Spendthrift (R% chance of +R%
  damage for 1 coin per extra LP, inventory then pouch), Ultimatums (x(1.03+0.01R) on ultimates), Lunging
  (x(1.1+0.03R) Combust/Dismember), Flanking (+40%R on Backhand/Impact/Binding Shot/Soul Strike vs a target not
  facing the player), Crackling (every 60 s, 50%R ability damage), Aftershock (per 50,000 damage, <=1 per 6 s,
  3x3 around the target, 24%-39.6% ability damage x R in 0.4% steps, 100% accuracy).
- Defence: Absorbative (20% chance, -5%R), Lucky (0.5%R, hit -> 1 with the wiki message), Devoted 3%R / Enhanced
  Devoted 4.5%R (Devotion for 3 s), Crystal Shield (10% chance, 10 s storing 5%R, 30 s absorbing pool, 1 min cd,
  wiki messages), Venomblood (regular poison refused).
- Adrenaline/abilities: Impatient (9%R +3% on basic abilities/attacks), Invigorating (+5%R on basic attacks, after
  Impatient), Relentless (1%R no adrenaline cost, 30 s lockout), Mobile (Surge/Escape/Dive/Bladed Dive/Barge/
  Greater Barge cooldown halved), Reflexes (Anticipation cooldown/duration halved), Clear Headed (+2/3/5/6 ticks,
  no damage reduction), Preparation (16->19/22/24/26 ticks, cooldown x(1+0.15R)), Turtling (Barricade duration and
  cooldown x(1+0.1R)), Brief Respite (Rejuvenate cooldown -5%R), Bulwark (Debilitate +max(R, floor(t 0.06R))
  ticks, no damage), Shield Bashing (Debilitate x(1+0.15R)).
- Utility: Wise (+1%R of base XP, 50,000 per UTC day, **save tag 75**), Looting (25%, 5 min cd, wiki drop list),
  Scavenging (R% chance of R uncommon materials, 1% of those rare, into the pouch), Hoarding (+1 kept with Protect
  Item, not in PvP areas), Trophy-taker's (3%R zero kills with XP, 2%R two kills, not on the last kill).
- Gathering tools (mining/woodcutting/fishing): Honed (woodcutting/fishing chance x(1+2%R); mining 2%R extra ore),
  Furnace (5%R consume for double XP; mining: no progress, double XP), Polishing (3%R tier-up, wiki table ->
  `invention-polishing-950.tsv`, XP of the original), Refined (5%R tree survives depletion), Imp Souled (3%R bank /
  metal bank for 30 prayer), Scraps (+1 log when felled), Careless (+2%R damage, stamina +R), Explosive (core rocks
  +20%, no rockertunities), Fortune (0.5%R doubled into the bank), Prosper (1/1280 wc/fish, 1/2560 mining per XP
  drop, 15 s lockout, wiki tier split), Brassican (50% cabbage each minute).

### 1.3 Disassembly (wiki "Disassemble", Bucket `disassembly`)
- `invention-disassembly-wiki-950.json`: **12,419 cache items** (10,912 joined page -> infobox item id -> exact
  cache name, items the wiki marks not disassembleable dropped; +1,507 old duplicate cache ids that the 910 table
  already treated as disassemblable, by exact name when all wiki rows of that name agree). Replaces the 910 row
  wherever present (~3,200 items the 910 table never had; ~2,000 rows corrected, e.g. rune platebody 8 -> 20
  materials). 910 table stays the fallback.
- Specials: 100% specials always; "sometimes" specials are one roll across them (crystal equipment 85/15/15).
- Invention master cape (36356/36358): uncommon/rare weights x1.2.
- Augmented items: materials x2/x3/x4 at levels 3/6/9, no junk from level 4, extra uncommon at 7, gizmos back 50%
  from 2 and always from 8, XP = base + {9,000..540,000} x (3T-40)/200; augmentor destroyed.
- Built gizmos can be disassembled (wiki "gizmo" category, 3 materials).

### 1.4 Devices / item XP
- Gizmo dissolver (choose one gizmo, destroyed), equipment dissolver (item destroyed, gizmos back, no XP),
  equipment separator (level 15+, all gizmos back, saved 25%/50% at 17/19), augmentation dissolver (ordinary item
  back, gizmos and XP lost), crystal tool siphon (crystal tools only, tier 90: level 12 = 621,000 XP).
- Item XP formula for every gathering skill (28.8% Archaeology, 11.8% Fishing/Mining/Woodcutting, 6.5% Firemaking,
  7.8% Smithing, 3.2% Thieving); augmented Tavia's fishing rod / dragon harpoon now drain charge and gain item XP.
- **Bug fixed:** the equipment siphon required blueprint id 72 (Lightbulb hat) instead of 69 (Equipment siphon).

## 2. Save tags
- 75 = Wise daily tally (version, UTC epoch day, tenths granted). Absent/corrupt -> fresh day.
- 76 = studied ancient blueprint items (version, 3 bits). Absent -> none studied; already-discovered blueprints keep
  working. (Charge pack stays on its pre-existing tag 8.) Gizmo perks/item XP ride on the item as before.

## 3. Shared files touched (one-line / local delegations, EOL preserved, q_check_eol = 0)
Skills (Wise), Native950AbilityLoadout (ability-damage multiplier + Precise striker), Native950OffensiveAbilities
(Precise minimum in hitLifePoints), Native950EclipsedSoul (crit bonus), Native950RangedMagicAbilityExpansion
(outgoing + Mobile), Native950AbilityExpansion (ability multiplier, Relentless/Impatient/Invigorating, Mobile),
Native950Abilities (basic-attack gain, Reflexes/Clear Headed), Native950DefensiveAbilities (incoming perks,
ability durations, Debilitate damage, ActionBar shows the real cooldown), Native950BossDamage (Venomblood),
Native950MeleeCombat + Native950BossCombat (kill hook beside Devotion's), Native950DeathProtection (Hoarding),
Native950Slayer (Trophy-taker's), Native950Fishing / FishingTables (+fishing pins: augmented Tavia's rod), Native950
MeleeAbilityExpansion (Dive/Bladed Dive Mobile), Native950WoodcuttingBoosts (Honed), content Mining/Woodcutting
(tool perks). Invention-owned: ChargePack (tick driver), InventionExperience, InventionTools, EquipmentSiphon.

## 4. Tests
- New `Native950InventionPerksAcceptance` PASS (58,357 checks): cache perk tables, wiki roll frequencies, ancient
  9-slot build, blueprint items, every combat/defence/adrenaline/ability perk, Crackling/Aftershock through a real
  registered encounter, Wise cap + day reset, tool perks incl. fishing and Prosper, wiki disassembly, augmented
  disassembly, all devices, crystal siphon.
- JUnit `Native950InventionTest` updated (910 remap test replaced by quicksort/budget/ladder/Genocidal/Prosper
  tests): 25 OK. Full JUnit gate on the final commit: 2,961 run, 1 failure = the known QuestSaveCapacityTest
  fixture (96 KiB envelope) that the coordinator fixed on master after this branch was cut. `Native950BossContractsTest` initially flagged the kill hook inside the
  H32-contracted Rewards.death line; the hook was moved beside Devotion's kill hook and the test passes.
- Acceptance gate on the final commit (60 programs): 48 PASS, 12 FAIL. All Invention* PASS, FishingCooking, FourFeatures, Mining(4th), Woodcutting,
  Defensive, Slayer, Death*, Boss*, MeleeExpansion, Necromancy*, RangedMagicAbility, KBD, Powerbursts, Prayer4th,
  Potions ... PASS. Failing: Adrenaline, CombatData, CombatRows, CursePrayer, DeathLedger, MeleeFourthPass, Ranged,
  StarterCombat - **each fails identically on master** (gate-invmaster run) - plus the brief's known baseline
  failures Abilities, AbilityBar, FamiliarCombat, OffensiveAbilities.

## 5. Not built / differs from the wiki (honest list)
- Perks with no native mechanic to hook: Glow Worm (no darkness system), Energising (accuracy is folded into hit
  chance per style; no clean additive hook), Taunting (Provoke retargets the player per NPC), Charitable,
  Naturalist, Oblivious, Wild Runes, Pyromaniac/Rapid/Tinker/Breakdown (no augmented firemaking/smithing tools
  are usable natively), Hasty/Preservationist and all mattock perks + mattock item XP (Archaeology is being reworked
  by the archaeology agent; `Native950InventionToolPerks`/`Native950InventionExperience.skilling` are ready to be
  called from excavation), Flanking's stun removal, Brief Respite's reduced healing, Mysterious/Talking/Hallucinogenic
  (cosmetic).
- Crackling/Aftershock damage use the ability-damage stat of the current loadout; PvP halves are not modelled.
- Spendthrift's coin order is inventory then pouch (wiki); the perk message is sent on every activation.
- Devices not built: spring cleaner and other drop-cleaner devices, gizmo bags, XP capacitor, mechanised siphon,
  auto-screener, and every machine (Invention Guild machine room/UI unbound). Tech-tree gating (15 blueprints) is
  still over-permissive. Disassembly restricted areas: only the Wilderness.
- Old gizmos built before this pass with perk id 4 were "Equilibrium" in the 910 table; the cache names id 4
  Eruptive (Equilibrium is 76), so such gizmos now act as Eruptive.
- Imp Souled/Fortune bank ores to the bank when the metal bank refuses them (Fortune always uses the bank).
- Aftershock counts all direct damage including its own and Crackling's hits.

## 6. Needs a LIVE client check
- Gizmo board menus (production menu, up to 83 material rows) incl. ancient shells and the Study option.
- Device item-on-item dialogues (gizmo dissolver slot choice, separator/dissolver confirms, crystal siphon).
- Anticipation/Barricade/Preparation cooldown bars with Reflexes/Turtling/Preparation (ActionBar now receives the
  real cooldown for defence abilities).
- Fishing with an augmented Tavia's rod wielded (new substitute id 42278).
