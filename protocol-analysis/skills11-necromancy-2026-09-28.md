# Necromancy - SKILLS11 wiki-authenticity pass (28 Sep 2026)

Branch `q/necromancy` (worktree `temp/skills11/wt/necromancy`), base 9158f99, head **c57c523** (5 commits).
The current RS3 wiki is the reference for every value; pages cited inline below.

## Implemented

### 1. Ritual disturbances (P1, audit B-8) - `Native950NecromancyDisturbances`
Wiki: *Rituals#Ritual disturbances*; *Wandering soul*; *Sparkling glyph*; *Shambling horror*; *Corrupt glyph*;
*Soul storm*; *Defile*; *Module:Lamp* + *Module:Lamp/data*; *Glyphs*.
- **Opportunities**: every 12 progress ticks, first at elapsed 13 (odd-length ritual) or 12 (even). This reproduces
  the wiki table exactly (33 -> 20, 8; 39 -> 26, 14, 2; 58 -> 46..10; 70 -> 58..10; 83 -> 70..10 remaining) and its
  10 % Speed column (29/35/52/63/74: opportunities stay at the same elapsed tick, the "(-2)" one is lost).
- **Roll**: chance = attraction / 301 capped at 1 (wiki: guaranteed at >= 301 %; below that APPROX); event = random
  1..min(attraction, cap) with cap 200 lesser / 500 greater / uncapped powerful (wiki's cited data), bands 1-100
  wandering soul or sparkling glyph, 101-200 shambling horror, 201-300 corrupt glyphs, 301-500 soul storm, 500+ defile.
- **Soul attraction** = base 100 (APPROX, wiki silent) + glyph attraction (Multiply 20/40/60, Attraction 50/100/150,
  Protection 20/40/60, Speed 30/60/90 - *Glyphs*) x1.2 with the **alteration necklace** 56412, + 80 with the
  **Ring of Kayazu** 61760 (*Ring of Kayazu*: additive +80 %, 20 % chance to double item rewards excl. moonstones).
- **Creatures** (cache ids verified by name, SHA-pinned): sparkling glyph 30492 (Restore / Check durability),
  wandering soul 30493 (Dismiss), shambling horror 30494 (Sever link), corrupt glyphs 30495/30496/30497
  (Deactivate, in order 1-2-3), soul storm 30498 -> 30499 for the final stage (Dissipate / Check durability),
  defile 30500 (Siphon, size 3).
- **Lifetimes** (wiki, game ticks): 25 / 15 / 25 / 28 / 3 x 8 / 33; Protection glyphs lengthen them +20/40/60 %.
- **Experience** = floor(lamp_xps[level] x m x 10) / 10 with the pages' Um multipliers 0.2856, 0.2856, 0.5714, 0.857,
  1.1428 (three equal drops, one per stage), 1.4284. E.g. level 99: 2,533.8 / 5,069.5 / 7,603.3 / 3 x 3,379.6 /
  12,672.9. Underworld Grimoire 1-4 (pocket) +3/6/9/12 %.
- **Rewards**: the pages' drop tables (bones/mementos/necroplasm/...; defile's x/20 rates exactly) to the ritual chest;
  the Necromancer's tome of experience to the backpack or floor; uncut moonstone tertiary.
- **Mechanics**: interacting pauses the ritual, the platform continues it; wandering soul / horror crawl across the
  site; horror: click it (green smoke message names the spot), then pick the spot (chat menu), wrong spots can be
  retried; soul storm: each stage once, item only on the last; defile: siphon progress, purple smoke resets progress
  3 ticks later unless re-selected; all disturbances vanish when the ritual ends.

### 2. Ritual table audit + Miscellaneous rituals (P1)
Wiki: *Rituals*, *Template:Communion/Ensoul/Essence/Necroplasm/Ectoplasm Ritual*, *Lesser lost things*,
*Powerful lost things*, *Ensoul spectral lens* (Infobox Ritual ticks/xp).
- The 50 existing rows re-checked (spot-asserted in the acceptance; ink/candle/bar cache records match the wiki
  recipe infoboxes: regular/greater/powerful ink 21/44/60 xp at 20/60/90, candles 10.5/22).
- Added (on the Um pedestal's own transforms 52843/52844/131617): **Lesser lost things** (25, 2 Elemental I +
  1 Change I + 2 Commune I, lost keepsakes 57068 -> retrieved lost items (lesser) 57069 + 3 ecto, 500 xp, 80 ticks),
  **Powerful lost things** (95, 4 Elemental III + 3 Change III + 4 Commune III, -> 57070 + 15 ecto, 8,500 xp, 166
  ticks), **Ensoul spectral lens** (80, 3 Elemental II + 2 Change II + 1 Change I, 57871 -> 57873 + 7 ecto, 3,600 xp,
  140 ticks, output never multiplied - APPROX, mirrors the wiki's statement for Ensoul moonstone).
  Table 50 -> 53 rows (`verifyCacheBindings`, `Native950NecromancyAcceptance` count updated 50 -> 53).
- Not added (wiki: quest-only / one-off, not repeatable content): Ensoul trumpet, Empower vessel, Soulfarer,
  Kili Row lesser ensoul, makeshift communion, Powerful ritual of severance; Ensoul moonstone (needs Ramarno's
  pickaxe/hatchet flow, which is not built).

### 3. Ritual chest + focus storage (P1, audit B-7) - `Native950NecromancyStorage`, feature tag **140**
Wiki: *Ritual chest*; *Focus storage*; *Rituals#Focus objects*.
- Ritual chest: 24 slots (stackable = 1 slot, unstackable = 1 slot per item); ritual AND disturbance output goes to
  the chest, then backpack, then ground. "Open" lists the contents (take one row / take everything; multiple
  unstackables come out noted).
- Focus storage: 20 stacks, only the wiki's valid items (50 ids, verified by name), noted or unnoted; "Store" =
  deposit all / withdraw N (one -> unnoted, several -> noted); a ritual takes its focus from the storage when the
  backpack has none, with the wiki's "how much is left" message; the next focus is placed automatically after a ritual
  when one is still available (Rituals update history 14 Aug 2023).
- Saved as feature tag 140 (version byte + bounded rows); decode validation in `Native950FeatureState` treats it as
  item custody (CustodyException, like boss reward containers). Round trip asserted.
- Both open the native chat menu, not a retail container interface (cache evidence for binding not established).

### 4. Crafted-once wield rule (P2, audit B-5/A-3) - `Native950NecromancyCrafted`, feature tag **141**
Wiki: *Death guard*, *Skull lantern* ("must first have crafted that tier themselves"), *Deathwarden robe armour*
("You must have crafted this item at least once in order to wear it."), *Deathdealer robe armour* ("You need to have
crafted this item at least once in order to wear it.").
- Gated set = every soul-forge upgrade output (71 cache records); crafting at the soul forge records the id; the
  equip boundary (`Native950EquipmentActions.equip`) refuses with the wiki message. Base tier 10 set is ungated.

### 5. Talents (P2, audit B-10) - `Native950NecromancyTalents`
Wiki: *Talents*, *Template:Talents*, *Spirit Pact I/III*. Tier level/souls/previous-tier/points were already modelled
(and the XP table and Spirit Pact 10/20/30 ticks = 6/12/18 s are correct). Added the per-talent levels (Skeleton 2,
Threads 44, Scythe 62, Greater Bone Shield 73, Life Transfer 76, Darkness 86, Split Soul 92, Undead Army 99) and quest
predicates (Threads -> Rune Mythos; Greater Bone Shield/Life Transfer/Darkness/Invoke Death -> Tomes of the Warlock;
Split Soul -> The Temple at Senntisten). None of those quests is native (their module classes have not landed), so
per the standing rule the predicate returns "done" until they are.

### 6. Um troll cave (P2) - `Native950NecromancyCave`
Wiki: *City of Um troll cave*, *Large cave opening (City of Um)*. 126997 "Enter" (4x4 at 1135,1707,1) -> 1158,2025,0;
126998 "Enter" (3x3 at 1155,2024,0) -> 1134,1708,1; 126999 (Trollgrav) refuses ("guarded by Seradoomin"). The 14
ghostly trolls moved inside the cave (region 4639, plane 0, clear size-2 footprints from the collision probe).

### 7. Deathshead moth (wiki extra) - `Native950NecromancyMoth`, tag 141
Wiki: *Deathshead moth*. Chance of a moth after a ritual; "Catch" uses the wiki's Hunter curve (low 180, high 255) with
automatic retries; XP 6n / 16n / 22n (1-29 / 30-79 / 80-120; 136,410 total), capped at 2,640; one moth per Necromancy
level, 120 max; count saved.

### 8. Beneficial ritual items (wiki extra) - `Native950NecromancyRitualGear`
Wiki: *Rituals#Beneficial ritual items*. Ritualist's outfit +1 %/piece +1 % set (ritual XP), modified ritualist's mask
5 % focus kept, Underworld Grimoire disturbance XP +3/6/9/12 % and necroplasm +5/10/15 % (G2-4), alteration necklace
x1.2 on all alteration effects (output, speed, protection, attraction), Ring of Kayazu.

### Ritual pause semantics (wiki Rituals#Performing the ritual)
Only "Quit ritual" and leaving the area (or logging out) end a ritual; any other interruption pauses it; the platform
continues it.

## Ids / values used
Items: 55633 tome, 56398 uncut moonstone, 57068-57070 lost keepsakes/retrieved lost items, 57871/57873 spectral lens,
56758 soul beacon, 56412 alteration necklace, 61760 Ring of Kayazu, 55675-55678 grimoires, 57696-57701 ritualist's
outfit, 55596/55597 greater/powerful ghostly ink, 55637 greater flaming skull (item), 55599-55601 necroplasm, mementos
55623-55631. Objects: 52843, 52844, 131617 (pedestal transforms of 127375), 126997-126999, 127317, 127318.
NPCs: 30419, 30492-30500. New SHA pins appended to `necromancy-fourthpass-950.properties` (16 lines, marked block).

## Shared-file insertions (all marked `// SKILLS11 necromancy:`)
- `Native950FeatureState.java` decode: +2 lines (tag 140 custody validation, tag 141 drop-alone validation).
- `Native950EquipmentActions.java` equip: +2 lines after the quest refusal (crafted-once refusal).
- Necromancy-owned files edited: `Native950Necromancy.java` (routing: focus storage, cave, disturbance/moth NPCs,
  new pedestal ids, forge completion hook, logout), `Native950Rituals.java` (pause/resume, attraction, chest
  output, focus storage, gear), `Native950NecromancyAbilityExpansion.java` (+1 line in `learn`),
  `necromancy-rituals-950.tsv` (+3 rows, optional 14th column), `necromancy-spawns-950.tsv` (troll rows moved
  inside), `Native950NecromancyAcceptance.java` (row count 50 -> 53; output now asserted in the chest; overflow test
  fills the chest first).
- No shared counters changed. No spawns.json/map json edits. No module id used.

## Save tags
140 = ritual chest + focus storage (custody). 141 = moths caught + crafted-once item ids. 142-144 unused.

## Tests (exact results)
- `q_compile_full necromancy`: OK.
- JUnit gate (`gate.sh junit`, full build): **OK (3198 tests)**, 345 suites (baseline 3187 + 11 new in
  `tests/modern947/Native950NecromancySkills11Test.java`).
- Acceptances (`gate.sh accept`): **Native950NecromancySkills11Acceptance PASS (202 checks)**,
  Native950NecromancyAcceptance PASS (166), Native950NecromancyAbilityAcceptance PASS (155),
  Native950EquipmentAcceptance PASS, Native950CosmeticEquipmentAcceptance PASS, Native950EquipmentAppearanceAcceptance
  PASS, Native950BankTabsAcceptance PASS, Native950DeathRulesAcceptance PASS, Native950BossRewardsAcceptance PASS;
  Native950FamiliarCombatAcceptance FAIL = on the known-failing list (unrelated "eighth tick" assertion).
- The new acceptance fails on master (no disturbance/storage/moth/cave classes, 50 ritual rows).
- `q_check_eol`: 1 flagged file, `Native950Rituals.java` "mixed(3/696) -> mixed(3/820)": the file's 3 original CRLF
  lines are preserved byte-exact; the checker flags any line-count change in a mixed file. Not a rewrite.

## Approximations (APPROX - wiki silent)
- Base soul attraction 100 %; disturbance chance below 301 % = attraction/301.
- Wandering soul vs sparkling glyph 50/50 inside the 1-100 band; equal weights where drop tables give no rarity;
  uncut moonstone 1/100 ("Rare").
- Ritual-site spot tiles (retail spawns per-player spot creatures whose layout is not in the cache); the shambling
  horror's spot choice is a chat menu; corrupt glyph number = id order 30495/30496/30497; soul storm stage 3 = 30499.
- Defile: 8 progress steps of 2 ticks, 25 % smoke chance per step; wrong corrupt-glyph click has no effect.
- Moth: 10 % chance after a ritual, 100-tick lifetime, retry every 3 ticks.
- Spectral lens output fixed at 1 regardless of Multiply glyphs.
- Cave arrival tiles; troll tiles inside the cave.

## Still missing vs the wiki (and why)
- Ritual selection / chest / focus-storage / talent-tree retail interfaces (native chat menus instead).
- Ungael ritual site (Requiem for a Dragon not native), Ungael XP/durability variants.
- Necromancy cape / imp soul in a box glyph attunement, token of the lost, unfinished business, pumpkin masks,
  Zorgoth's ring upgrade, Lupe's daily grimoire supplies, grimoire auto-bone-to-storage, "output to focus storage"
  setting.
- Ensoul moonstone (needs Ramarno's tool flow); quest-only rituals.
- Spectral lens slayer-helmet restriction (helmet Necromancy benefit state is Slayer's); Smoking Kills gate (not native).
- Kili's tier tasks gating the upgrade recipes (Kili Row not native) - crafting remains gated on levels only.
- Crafted-once rule for augmented copies and via bank-preset equip paths (only the main equip boundary is hooked).
- Ritual/soul-forge animations, Deathwarden nexus, conjure attack sequences (no cache evidence - P3, not attempted).
- Engine: Necromancy/Defence XP split, action-bar internals (combat adoption owns them).

## Live checks for the user (after merge + deploy)
1. `;;nxt` to the Um ritual site (or City of Um lodestone). Draw 3 Attraction glyphs at level 107+ (or use lower-tier
   Attraction/Speed glyphs) and run any ritual: chat shows "A ... has appeared on the ritual site!"; click the
   creature (ritual pauses), then "Start ritual"/continue on the platform.
2. Click the ritual chest after a ritual: output is listed there (24 slots); the focus storage "Store" deposits bones.
3. Try to wield a tier 20 death guard bought/spawned (`;;item 55504`) - refused with the wiki message; craft one at the
   soul forge and it wields.
4. Walk south-east of the Um bank to the large cave opening, "Enter" - you arrive inside with the ghostly trolls;
   the inner opening leads back out.
5. After some rituals a deathshead moth may appear by the platform; "Catch" it (6 xp for the first).

## Coordinator note (merge, 28 Sep)
The troll cave Enter on 126997/126998 is handed back to the existing `Native950ObjectTransitions` link (arrival 1160,2026 / 1133,1707, route-to-approach; `Native950UmCaveAcceptance`). The branch had re-routed it through `Native950NecromancyCave` with APPROX tiles, which broke UmCave and ObjectDestinations. `Native950NecromancyCave` now claims only the Trollgrav refusal (126999); `Native950NecromancySkills11Acceptance.cave()` was updated to match and passes.
