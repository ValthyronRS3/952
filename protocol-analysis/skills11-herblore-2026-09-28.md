# SKILLS11 - Herblore wiki-authenticity pass (28 Sep 2026)

Branch `q/herblore` (worktree `temp/skills11/wt/herblore`), baseline 9158f99, head 69f3fe1 (7 commits).
The current RS3 wiki is the reference for every value below (pages fetched 28 Sep 2026 into `temp/skills11/wiki`).

## Brief vs the code/wiki (corrections)
- **Juju potions were not missing.** Every juju and perfect juju recipe (19998.., 20004.., 32757.., 35739) was already a
  row of `herblore-recipes-950.tsv` and the potions are drinkable through `Pots`/`JujuPotionManager` (TOP50 potions pass).
  The real gap was the juju *effects* in the native gathering skills; that is what this pass built (mining, fishing).
  Woodcutting juju/perfect juju already live in the shared `Woodcutting.java`; farming juju in `Native950FarmingBoosts`.
- **Weapon poison is a buff, not poisoned weapon ids** (wiki "Weapon poison": "Previous to the addition of Evolution of
  Combat, Weapon poison was applied directly to specific weapons. It is now a buff on the player..."). The brief's
  "poisoned item ids by name / cleaning cloth" is historical; built as the buff.

## Implemented (with wiki sources)
1. **Weapon poison application** - `Native950WeaponPoison`
   - Backpack **Apply** (cache option 1 of weapon poison (1-4), +, ++, +++ and their flasks) consumes one dose (vial
     returned, flask shatters) and grants **Poisonous** (buff struct 14901, shown via `Native950BuffBar.driveBoss`).
   - Durations (Poisonous (status)): tier 1 weapon poison 2.5 min (250 ticks), + 5 min, ++ 10 min, +++ 12 min.
   - On every direct hit on a creature (basic swing, projectile landing, ability hit; not DoT hits): 12.5% (1/8) chance
     (Poisonous (status), Poison) to poison a susceptible creature (the Necromancy pass's cache-pinned table).
     Poisoning/re-poisoning deals a poison hit at once and renews 18 hits every 9.6 s (16 ticks) (Poison; "This deals
     poison damage on the first application and renews the poison duration").
   - Damage (Poison, Weapon poison section + tier table): ability damage x (20/25/30/35% for tiers 1-4) x U(65%,130%),
     unrefreshed hits lose 1.5 / 3 percentage points per hit; table values 13-26%, 16.25-32.5%, 19.5-39%, 22.75-45.5%
     asserted in JUnit.
2. **Barbarian mixes** (Barbarian mix, Template:Barbarian Potions table) - 26 cache records added as rows (group `mix`)
   of the cache-driven Herblore table, levels/XP read from the cache and equal to the wiki table (Attack mix 4/8 ...
   Zamorak mix 85/58; Antipoison mix 1.2 XP). Roe-or-caviar struct 14977 is honoured (both work for roe mixes; caviar-only
   mixes take caviar). `Native950HerbloreMixes`: **Drink** = the base potion's own `Pots` effect (looked up via the two-dose
   potion the record consumes) + 300 LP (roe mixes, energy, combat) or 600 LP (caviar mixes); (2) -> (1) -> vial;
   **Empty** -> vial ("If the player drinks all doses or empties the potion, it will become a regular empty vial").
   Barbarian Training is not native: ungated (the requirement is not enforced anywhere; noted below).
3. **NPC decanting** - `Native950HerbloreDecanting` (Decanting; Transcript:Bob Barter (herbs); Transcript:Zahur)
   - Bob Barter (herbs) 6524, Rhobert Dail (herbs) 19919, Rhodri Dail 21506, Granny Rowan 26135 "Decant": the retail
     "Decanting Options" (Decant vials -> "How many doses do you want to decant into?" One..Four; Decant flasks; Convert
     vials to flasks; Convert flasks to vials). Teplin Macagan 3404: flask options only. Zahur 3037: right-click
     1dose/2dose/3dose-potions, vials only, her own lines.
   - Whole-backpack arithmetic per ladder, unnoted and noted separately ("they can only decant noted and unnoted variants
     with themselves"); emptied vials/juju vials handed back; missing vials supplied at 2 coins each (transcripts); flasks
     combine to 6 and emptied flasks are taken; vials->flasks needs the player's empty flasks (noted or unnoted) and hands
     the vials back; flasks->vials gives **noted** 4-dose vials ("decants as many potions as he can to noted vials").
     Juju ladders (mining/cooking/farming/woodcutting/fishing/hunter + the 4 god juju) use the juju vial 19996. No XP.
   - All transcript refusals ("Sorry, I can't do anything with those potions.", money, inventory full, flask lines).
4. **Herblore boosts** - `Native950HerbloreBoosts`
   - Botanist's outfit (25190-25194): +1% Herblore XP per piece, +6% for the set (modified mask counts as the mask).
   - Modified botanist's mask 34923: 5% duplicate potion to the bank, no XP.
   - Portable well: item 31044 **Deploy** -> object 89770 for 5 minutes; **Take Vials** fills free slots with vials of
     water; **Mix Potions** attunes the well (9x9) and opens every makeable potion; potions/bombs/powerbursts/unfinished
     +10% XP and 5% extra potion to the bank with the wiki message; no extra for crystal-flask combinations; no bonus for
     cleaning.
   - Scroll of cleansing 19890 **Read** (49 Herblore + 49 Dungeoneering): unlocks Wasteless Herblore (saved in
     FeatureState tag **150**); 10% chance to save a secondary (never the first ingredient; random one; whole amount) with
     the wiki message; unlock message per wiki.
   - Herblore cape (9774/9775/34266/34267) **Activate** (backpack or worn): cleans every grimy herb the player can clean,
     no XP (Template:Skill cape perks).
5. **Juju effects in gathering skills** - `Native950HerbloreJuju`
   - Juju / perfect juju mining: 10% chance per ore-receiving swing of that ore's stone spirit.
   - Juju fishing: 1/3 chance a raw shark becomes a raw baron shark (19947).
   - Perfect juju fishing: +10% catch chance (1100/1000 high-chance multiplier, same model as the outfit's).

## Ids (all verified by name in dumps/items|npcs|objects.txt, 2721)
Weapon poison 25485-25491, + 25493-25499, ++ 25501-25507, +++ 49115-49121, flasks 25509-25543, 48626-48636; buff struct
14901 "Poisonous". Mixes (2)/(1): 11429/11431 ... 11521/11523, 27496/27498, 27500/27502; roe 11324, caviar 11326, struct
14977. NPCs 6524, 19919, 21506, 3037, 3404, 26135; vial 229/230, juju vial 19996/19997, potion flask 23191/23192, coins 995.
Botanist 25190-25194, modified mask 34923, scroll 19890, portable well 31044 / object 89770, capes 9774, 9775, 34266,
34267, raw shark 383, raw baron shark 19947, stone spirits (Mining.java table, e.g. copper 44799).

## Shared-file insertions (all marked `// SKILLS11 herblore:`)
- `Native950Interactions.java`: backpack item option hook (before the powerburst Drink branch); NPC handles-list term +
  NPC dispatch line (before PlankSeller); worn-option hook (before SkillcapeBoost); skill-object accepts term + dispatch
  branch (before PortableCrafter).
- `Native950MeleeCombat.java`: `Native950WeaponPoison.onHit` after the Necromancy onDamage call in the two player-strike
  bodies, and in `abilityHit` for non-DoT hits (3 lines).
- `Native950World.java`: one phase line `weaponpoison` after `necromancy`.
- `Native950Production.java`: one line in `Recipe.complete` after the secondary XP (Herblore only).
- `Native950FeatureState.java`: tag 150 validation line (before the boss-state line).
- `Native950Fishing.java`: one line after the catch message; `Native950FishingBoosts.highMultipliers`: array 2->3 + one row.
- `content/.../mining/Mining.java`: one line after the stone-spirit consumption block.
- Own files touched: `Native950Herblore.java` (verify call), `Native950HerbloreAssets.java` (group `mix`),
  `resources/native950/herblore-recipes-950.tsv` (+26 rows), `herblore-fourthpass-950.properties` (+30 pins).
- **Shared counter**: `Native950ProductionThirdPassAcceptance` herblore recipes 278 -> **304** (+26 mixes). That program
  still fails on the known, unrelated "Expected443 crafting recipes, got 725" line (same as baseline).

## Save tags
FeatureState tag **150** (herblore range 150-154): one byte of flags, bit 0 = Wasteless Herblore; validated in
`Native950FeatureState.decode` (a corrupt field is dropped alone). No module id used.

## Tests
- New `Native950HerbloreSkills11Acceptance` (encrypted item/NPC/object/dialogue input, real cache, pinned rolls): **PASS,
  68 checks** - mix make (level gate, 8 / 25 XP exact), mix drink (+30/+60 engine HP, boosts, vial), Empty; weapon poison
  Apply on potion/flask/+++ (ids, tiers, durations, expiry); creature poisoned by a hit, first poison hit immediate,
  second after exactly 16 ticks with the exact tier-1 damage; Bob Barter vials (fee), noted (fee, not-enough-money),
  4-dose (vials back), Zahur 3-dose (uses carried vial), flasks combine, vials->flasks, flasks->noted vials, no XP;
  botanist 2 pieces (+2%) and set (+6%); scroll gate + unlock + saved roe; cape clean-all; portable well deploy/Take
  Vials/Mix (+10% = 8.8 XP, extra potion banked); juju mining spirit, juju fishing baron shark, perfect juju fishing
  multiplier. Would fail on master (none of these routes exist there).
- New JUnit `Native950HerbloreSkills11Test` (5 tests: mix heal/level/XP vs the wiki table, poison tier table, tag 150
  validation, boost constants).
- JUnit gate on the full build: **OK (3192 tests)** (baseline 3187 + 5 new; 345 suites).
- Acceptances (gate, full build): PASS - HerbloreSkills11, Herblore, Potions, Powerbursts, WitchsPotion, QJunglePotion,
  FishingCooking, Mining, MiningFourthPass, Melee, MeleeExpansion, CombatImpacts, CombatMath, CombatPresentation,
  CombatStyles, CombatTools, NecromancyAbility, Leprechaun, CraftingWikiPass, CookingFourthPass (20/21).
  ProductionThirdPass FAIL = known-failing (crafting count 443 vs 725, unchanged; my herblore counter line passes).
- `q_check_eol herblore`: 0 rewritten files. `q_compile_full herblore`: OK.

## Approximations (wiki silent)
- Applying a weapon poison while another tier is active replaces it with the new tier's full duration.
- Poison damage is credited like other damage of the player's current style (wiki: Necromancy training says weapon
  poison does not count for Necromancy XP - not separated).
- Decanting fee is a flat 2 coins per supplied vial (the wiki says "2 coins or its GE price, whichever is more").
- Messages without a wiki text: scroll already read, modified mask duplicate, juju baron shark catch line.
- The poison 9.6 s interval is 16 ticks counted from the tick after the proc.

## Still missing vs the wiki (not built)
- Scroll of cleansing's 1-in-8 one-tick speed-up (the shared production action has no per-step cadence hook).
- Perfect juju mining's stamina refill on stone-spirit use (Mining stamina is private to the legacy action).
- Juju cooking potion on baked potato / juju gumbo; juju hunter already handled by D&D jadinkos.
- Weapon poison: cinderbane gloves tier +1, poison on boss-framework creatures via the ability path (boss fights route
  abilities through `Native950BossCombat`; the basic-strike hook covers both bodies), Poisonous not persisted over
  logout, not cleared on death/duel.
- NPC decanting: barbarian mixes, powerbursts, ogre flasks, calquat kegs, perfect juju exclusion (they are not in the
  ladders so they are simply not decanted), "throw vials away" toggle, Clan representative (War's Retreat: cache 31383
  has only Talk to), As a First Resort gate for flasks (quest not native: predicate `asAFirstResort` returns true),
  Granny Rowan's Fort requirement. Teplin/Bob spawn positions: Bob Barter (herbs) has no spawn at the GE pin
  (3148,3498) in spawns.json (only legacy spots) - not added (spawns owned by the coordinator; see LIVE checks).
- Barbarian Training gate for mixes (Barbarian Training not native: ungated); manual decanting of mixes.
- Herblore master cape batch overloads (records 48967/49016/49041/55960.. need the 120 cape unlock), Herblore Habitat,
  Flash Powder Factory (botanist's outfit source), Herby Werby, quest-only potions (Relicym's balm, Serum 207, Goblin
  potion, Sanfew serum chain, Guthix balance) - quests not native.

## LIVE checks for the user (dev commands)
- `;;item 25485` then Apply; attack a man/goblin: green poison hitsplats; Poisonous buff on the buff bar.
- `;;nxt level 15 85` (Herblore), `;;item 123` + `;;item 11324` -> use -> Attack mix (8 XP); drink it at low LP.
- `;;npc 6524` (Bob Barter) with mixed-dose potions + coins -> "Decant" option; `;;npc 3037` for Zahur's dose options.
- `;;item 31044` Deploy, click "Mix Potions"; `;;item 19890` Read (needs 49 Herblore + 49 Dungeoneering); `;;item 9774`
  Activate with grimy herbs.
- `;;item 20003` drink, mine copper: occasional copper stone spirits.
