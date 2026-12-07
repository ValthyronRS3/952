# Magic (skill 6) — fourth-pass implementation (950RevTest)

Branch `skill/magic`, baseline `c1c2df5`. The branch begins with a merge of `skill/melee`
(`2714fd7`, "merge skill/melee into skill/magic (shared combat loop)") because Magic builds on the
combat loop, weapon tables, hit-chance formulas and version-5 save byte that branch rewrote. The
merge was clean — the only conflict was an untracked `.gitignore` identical to melee's — and
`s4_compile magic` was clean immediately after it.

Everything below is the 950 cache's own data unless it is explicitly marked as a wiki number or an
approximation. Every id the runtime binds is SHA-256 pinned in
`resources/native950/magic-fourthpass-950.properties` (478 pins) and re-checked at start-up by
`Native950Magic.verifyCacheBindings()`, which `Native950CachePreflight` now calls.

---

## 1. Sources

### Wiki (RuneScape Wiki, RS3; wikitext cached under `temp/skills4/wiki/magic/`)

Magic, Magic training, Free-to-play Magic training, Pay-to-play Magic training, Standard spells,
Combat spells, Elemental spells, Air/Water/Earth/Fire spells, Strike/Bolt/Blast/Wave/Surge spells,
the twenty elemental spell pages, Ability damage, Auto-attack, Hit chance, Affinity, Equipment
tier, Legacy Mode, Weapon/Magic weapons, Staff, Battlestaff, Staff of air, Air battlestaff, Mystic
air staff, Armadyl battlestaff, Elemental staves, Combination runes, Runes, Alchemy spells, Low
Level Alchemy, High Level Alchemy, Superheat Item, Lvl-1 … Lvl-6 Enchant, Enchantment spells,
Enchant Crossbow Bolt, Charge Air/Water/Earth/Fire Orb, Bones to Bananas, Bones to Peaches, Ring of
Fortune, Amulet of glory, Teleport spells, Varrock/Lumbridge/Falador/Camelot/Taverley/Ardougne/
Watchtower/Trollheim/Ape Atoll Teleport, Confuse, Weaken, Curse, Vulnerability, Enfeeble, Stagger,
Bind (spell), Snare, Entangle, Teleport Block, Slayer Dart, Divine Storm, Storm of Armadyl, Crumble
Undead, Experience, Constitution, Obelisk of Air/Water/Earth/Fire.

### Cache (read-only 950 flat store)

`tools/MagicFourthPassProbe.java` (committed, run with
`s4_probe magic tools/MagicFourthPassProbe.java MagicFourthPassProbe`) regenerates every table and
every pin from the cache. Audit-stage probe sources and their raw decoded output remain under
`reports/magic-audit-evidence/`.

---

## 2. What the tables hold

| File | Rows | Where each column comes from |
| --- | --- | --- |
| `resources/native950/magic-spells-950.tsv` | 74 standard-spellbook spells | enum **6740** (spell slot → struct; the struct id is exactly the wiki's `Infobox Spell \|id=`), then struct params 2794 name, 2871 book, 5542 category, 2880 type, 2807 level, 2809 members, 2873 element, 2874 autocast, 2796 cooldown ticks, 2877 base damage ×10, 2879 damage scale cap, 2891 cast XP ×10, 2898-2912 rune counts, 2914/2919 cast sequences, 2920 graphic, 2875/2876/2913 target flags, 2941 packed arrival tile, **2872** basic-ladder flag, 2883/2884 bind flag and creature hold ticks, 2886/8115 curse flag and duration |
| `resources/native950/magic-bolts-950.tsv` | 22 Enchant Crossbow Bolt recipes | enum **6761** (eleven ordinary products) plus every item whose params carry production category/skill 4 (Magic) and a name ending "bolts (e)" — the eleven bakriminel rows; level 2645, XP ×10 2697, output count 2653, inputs 2655+n / 2665+n |
| `resources/native950/magic-enchanting-950.tsv` | 49 jewellery rows | base→product from the wiki **Enchantment spells** table; every id present and named in `dumps/items.txt` and pinned. The cache groups the bases by item param 4800 (11359-11365, 11949-11951, 6628, 5228, 8604, 6242) but stores **no** product link, so the mapping itself is the wiki's |
| `resources/native950/magic-bones-950.tsv` | 10 bones | every unnoted bone with a Bury option whose Prayer value (item param 238) is at most big bones' 150 — the cache form of "any bones up to and including big bones" (Bones to Bananas, 4 November 2019 update) |
| `resources/native950/magic-tablets-950.tsv` | 43 lectern tablets | enum **8083** (49 lectern products); every row carries production category and skill 2640/2696 = **4**, which enum **681** — the cache's own category-to-skill map, the one `RS3SkillsDialogue` already reads — sends to skill **6 Magic**. Level 2645, XP ×10 2697 and the soft clay plus runes of 2655+n / 2665+n. The six Menaphos district rows carry no 2696/2697 and are excluded |
| `resources/native950/magic-lecterns-950.tsv` | 36 objects | every 950 object named exactly "Lectern" |
| `resources/native950/magic-fourthpass-950.properties` | 478 pins | SHA-256 of the raw definition bytes: item 19/8, object 16/8, sequence 20/7, enum 17/8, struct 22/5 |

`verifyCacheBindings()` re-reads every struct against the TSV (level, book, type, damage, scale cap,
XP, all fifteen rune counts, the 2872/2883/2884/2886/8115 flags and the packed teleport tile), checks
that every elemental spell still deals exactly 9.6 × its own level, and cross-checks the second
pass's five-row air ladder in `Native950AutoSpells`.

---

## 3. Combat

### 3.1 All twenty elemental spells (audit A1, B1)

`Native950AutoSpells`' five hard-coded air rows are gone as the source of truth;
`Native950Magic.elementalSpells()` reads all twenty Strike-to-Surge rows out of the cache. The
discriminator is the cache's own flag **param 2872** together with 2874 (autocast) and 2877 (damage).
Among the combat spells that deal damage, 2872 is set on exactly those twenty rows and on no other —
Slayer Dart (14767), Divine Storm (14777), Storm of Armadyl (14790) and Crumble Undead (51273) are
combat spells with an element and the same 9.6-per-level damage but omit it, and they carry special
weapon, quest or undead requirements this pass does not model. **Correction (verify stage):** the
cache *also* sets 2872 on the nine damage-less curses and binds (Confuse, Weaken, Curse, Bind, Snare,
Vulnerability, Enfeeble, Entangle, Stagger) and on three skilling rows (Bones to Bananas, Low and
High Level Alchemy), so 2872 alone is not the discriminator; `Spell.elemental()` has always ANDed it
with `type == 0 && autocast == 1 && element in 1..4 && damage10 > 0`, which selects exactly the
twenty. The earlier "and nothing else" wording in this report, in `Native950Magic.Spell.basic` and in
the `magic-spells-950.tsv` header was wrong and has been corrected; the code was not.

Selection (audit B2): `Native950MagicUtility.autocastChoices` lists every elemental spell the Magic
level unlocks plus a "Strongest air spell available" row. It is reached by using an elemental or
combination rune on another elemental rune (or on a magic weapon in the backpack), and by
`;;nxt spells`. With no selection, or with a selection the level no longer allows, `selected()`
falls back to the strongest spell of the selected element, air by default — the second pass's
behaviour, widened to four elements.

### 3.2 Rune costs, staves and combination runes (audit A4, A5, B3)

`Native950Magic.cost(player, spell)` builds the bill and returns null when the backpack cannot pay:

1. non-elemental runes (mind, body, chaos, death, blood, soul, astral, nature, cosmic, law, armadyl)
   must be held outright;
2. the elemental part drops every element the wielded weapon supplies — item params **972** air,
   **973** water, **974** earth, **975** fire, so the mud (973+974), lava (974+975), steam (973+975)
   and Elemental (972+973+974+975) staves each drop more than one;
3. the remainder is paid from pure runes first and combination runes second, and a combination rune
   pays one of *each* of its two elements in one item, so a single mist rune (4695) casts Water
   Strike. Combination runes: 4695 mist air+water, 4696 dust air+earth, 4697 smoke air+fire, 4698 mud
   water+earth, 4694 steam water+fire, 4699 lava earth+fire (Combination runes).

One `Native950Skilling.exchange` removes the whole bill; a cast that cannot pay removes nothing.

### 3.3 Magic weapon tier and accuracy (audit A3, B4)

Magic weapons carry **no** param 23 and no param 3267; they store their weapon accuracy in item
**param 3**, and the tier is the one behind it on the wiki curve
`accuracy = t³/500 + 10t + 100` (Equipment tier), which `Native950MeleeFormulas.tierFromAccuracy`
already inverts. Verified against the wiki infoboxes: Staff of air 150 → tier 5, Air battlestaff 454
→ 30, Mystic air staff 628 → 40, Armadyl battlestaff 1783 → 77, Masterwork staff 3100 → 100. Before
this pass every basic staff resolved to tier 1, capping a new player's spell damage at 9.6 life
points for ever.

### 3.4 Damage and hit chance (audit A6, A7 — both re-checked after the melee merge)

The audit filed these as "documented approximation" and "out of scope (system)" because the old loop
had only the classic RS2 formula and the NPC profile had no magic data. The melee merge changed
both, so Magic now uses the same retail contract:

* `Native950Magic.damageScale(spell, level, tier) = max(1, min(min(Magic level, spell 2879), weapon
  tier))` — "Like ranged ammunition, spell damage caps at the level of your weapon" (Elemental
  spells). Identical to the second pass's `Native950AutoSpells.damageTier`, so that test still holds.
* Spell contribution = 9.6 life points per scaled level, 14.4 two-handed (Ability damage:
  `AD_2h` uses 14.4·min(t,s) where `AD_mh` uses 9.6·min(t,s)).
* Loadout damage = that plus `Native950MeleeFormulas.skillBonus(Magic level, hand, weapon speed)`,
  the same Combat Stats term the melee loadout uses.
* Accuracy = `Native950MeleeFormulas.accuracy(Magic level, weapon param 3, 0)`.
* Hit chance = `Affinity × accuracy / armour rating` with `Native950MeleeFormulas.CLASS_MAGIC`
  affinity from NPC params 2848/26/2849-2852, and armour rating from the creature's param 2865 and
  Defence level — the melee branch's `Native950NpcCombatProfile` fields. Magic no longer rolls
  against a creature's **melee** defence bonus.
* The roll is `Native950MeleeFormulas.rollEngineDamage(..., LEGACY_AUTO_ATTACKS)`, the same Legacy
  Combat Mode window (2.3× loadout damage, 33 % floor) melee uses.

Shared-file cost: two added lines in `Native950MeleeCombat.afterMovement` (an
`else if (style == MAGIC)` branch calling `Native950Magic.rollDamage`).

### 3.5 Combat experience (re-checked after the melee merge)

The melee branch moved melee to retail on-kill experience (LP/20 split among the selected skills
plus `floor(xp × 3.3)/10` Constitution) and left every other style on the 910 per-hit split. Magic
now shares that model: `Native950CombatExperience.paysOnKill(style)` returns true for MELEE and
MAGIC, `awardMeleeKill` resolves the killer's equipped weapon and splits the pool over
`getMagicCombatExperienceGain()` (Magic and Defence) instead of the melee trio when it is a magic
weapon, and a landed magic hit alone pays nothing — "Experience is only gained when the player slays
an enemy" (Attack, Combat). Elemental spells still pay **no** base cast experience (wiki `exp = 0`,
no 2891 in the cache).

Shared-file cost: one changed line in `Native950MeleeCombat.afterMovement` (`meleeStyle` now asks
`Native950CombatExperience.paysOnKill`), one changed line and one added helper plus an eight-line
branch in `Native950CombatExperience`.

`Native950MagicFourthPassAcceptance.cursesAndBinds` now asserts this path directly: with a staff of
air equipped one kill pays Magic, Defence and Constitution and pays **nothing** to Attack or
Strength; a landed magic hit that does not kill pays nothing at all; and the same kill with no magic
weapon still pays the melee trio and no Magic.

#### 3.5.1 Cross-branch merge prescription (verify stage) — MANDATORY

Four branches now rewrite this one path and they do **not** agree. `git merge-tree` confirms a hard
content conflict in `Native950CombatExperience.java` **and** in `Native950MeleeCombat.java` between
every pair of magic / ranged / necromancy. What each branch has:

| branch | `Fighter` ledger | credit call | death dispatch | kill entry | `award()` early-return |
| --- | --- | --- | --- | --- | --- |
| melee (already in `master`) | `Map<Player,Integer> meleeDamage` | `credit(p, dmg)` | `rewards.kill(p,npc,hp,dmg)` | `awardMeleeKill` | `MELEE` |
| magic (this branch) | same as melee | same | same | `awardMeleeKill`, which re-reads the **equipped weapon** to decide "was this magic?" | `paysOnKill(style)` = `MELEE\|MAGIC` |
| ranged | `Map<Player,int[4]> creditedDamage`, keyed by style 0..3 | `credit(p, style, dmg)` | `rewards.kill(p,npc,hp,dmg[style],style)` | `awardKill(..., style)`, which **returns early for anything but MELEE and RANGED** | `MELEE\|RANGED` |
| necromancy | `meleeDamage` **plus** `necromancyDamage` | `credit` / `creditNecromancy` | `rewards.kill` + `rewards.necromancyKill` | `awardMeleeKill` + separate `awardNecromancyKill` | `MELEE\|NECROMANCY` |

They can coexist only if the merge unifies them deliberately. Taking any two guards verbatim breaks:

* magic's `award()` guard (`MELEE|MAGIC`) with ranged's `awardKill(RANGED)` → **Ranged pays twice**,
  once per landed hit through `CombatDefinitions.giveXp` and again on the kill.
* ranged's `award()` guard (`MELEE|RANGED`) with magic's kill branch → **Magic pays twice**, per hit
  through `giveXp` and again on the kill.
* necromancy's `award()` guard (`MELEE|NECROMANCY`) with ranged's `awardKill`, which rejects
  `NECROMANCY` outright → **Necromancy pays nothing at all**. This is the likeliest accident,
  because dropping necromancy's `rewards.necromancyKill` hook in favour of ranged's `Rewards`
  interface leaves the per-hit path already switched off.

What the merge must do:

1. **Keep ranged's ledger.** `Map<Player,int[4]> creditedDamage` with `credit(player, style, damage)`
   is already dimensioned and bounds-checked for all four styles, and ranged's `Loadout.style()`
   already returns `profile.style` for the generic path — `MAGIC` for a staff, `NECROMANCY` for a
   necromancy weapon. Delete magic's single `meleeDamage` map and necromancy's two-map version.
2. **Keep ranged's `awardKill(player, target, maxEngineHp, damageEngine, style)`** as the only kill
   entry point, with `awardMeleeKill` retained as the four-argument delegate (`Native950RewardsAcceptance`
   and `Native950CombatExperienceTest` still call it) and `awardNecromancyKill` retained as a delegate
   to `awardKill(..., NECROMANCY)` (`Native950NecromancyAcceptance` and `Native950CombatStylesAcceptance`
   call it).
3. **Widen ranged's style guard from two styles to four**, and key both the selection array and the
   skill mapping off the style rather than off the equipped weapon:
   `MELEE` → `getMeleeCombatExperienceGain()` (boolean[3]) → Attack/Strength/Defence;
   `RANGED` → `getRangedCombatExperienceGain()` (boolean[2]) → Ranged/Defence;
   `MAGIC` → `getMagicCombatExperienceGain()` (boolean[2], verified: index 0 Magic, index 1 Defence);
   `NECROMANCY` → the whole pool to `Skills.NECROMANCY`, **unsplit** — necromancy's own reason is that
   the Necromancy/Defence part of the combat-settings interface is not bound. Do not route Necromancy
   through the Ranged selection array.
4. **Pay Constitution exactly once.** All four branches call
   `addXp(HITPOINTS, Native950MeleeFormulas.constitutionExperience(pool))`; the merged method must
   contain exactly one such call, before the style split.
5. **`paysOnKill()` and the `award()` guard must name the identical set.** Once all four styles pay on
   the kill, `award()` has no reachable `giveXp`/`addXp` for any style that also reaches `awardKill`;
   keep it only for the unknown-profile fallback, or delete it with its callers.
6. **`Native950MeleeCombat`'s ledger predicate must name that same set** —
   `gear.melee != null || gear.ranged != null || (gear.profile != null && Native950CombatExperience.paysOnKill(gear.profile.style))`.
   Magic's `meleeStyle` branch and necromancy's `creditNecromancy` branch both disappear.
7. **Drop magic's equipped-weapon sniff.** With a style-keyed ledger the style that dealt the damage
   is already recorded, so re-reading `player.getEquipment().getWeaponId()` at the moment of death is
   both unnecessary and wrong: it mis-attributes a kill whose damage came from more than one style,
   and it silently pays the melee trio for magic damage if the staff is unequipped before the kill.
8. **Re-run afterwards** `Native950CombatStylesAcceptance`, `Native950MeleeAcceptance`,
   `Native950MeleeFourthPassAcceptance`, `Native950MagicFourthPassAcceptance`, ranged's and
   necromancy's acceptances, `Native950RewardsAcceptance` and `Native950CombatExperienceTest`.
   Together they are the double-pay / zero-pay regression suite; §3.5's new block is Magic's share of it.

### 3.6 Curses and binds (audit B12, B13)

`Native950MagicTargetSpells` casts the six curses (Confuse 1, Weaken 11, Curse 19, Vulnerability 66,
Enfeeble 73, Stagger 80) and three binds (Bind 20, Snare 50, Entangle 79) at a creature. The surface
is the spell's own rune used on the NPC (mind for Confuse, body for Weaken, chaos for Curse, nature
for the binds, soul for the level 66-80 pair), which the router already delivers as an item-on-NPC
action and which previously always rejected. Level, rune bill and experience come from the struct
(Confuse 13, Weaken 21, Curse 29, Bind 30, Snare 60, Vulnerability 76, Enfeeble 83, Entangle 89,
Stagger 90 — param 2891/10). Binds hold the creature for **param 2884** ticks — 20, 30 and 40, which
are the 12, 18 and 24 seconds the spell descriptions quote — through `Entity.addFreezeDelay`, which
the native loop's follow step already honours. Range is 8 tiles (the magic weapon attack range in the
cache) and a creature that is already held cannot be re-bound. Teleport Block is excluded: it is a
player-only spell.

---

## 4. Skilling spells

All of them are ordinary `Native950Production.Recipe` rows on the existing `ActionManager`, so the
level gate, the atomic inventory exchange, the experience and the cancellation rules are shared with
every other skill. `Native950MagicUtility.Cast` adds the spell animation, the graphic, the wiki cast
rate and a re-check of the wielded staff before every repeat, plus a second skill's level gate and
experience where a spell needs one.

| Spell | Level | Runes (cache) | Base XP | Ticks | Surface |
| --- | --- | --- | --- | --- | --- |
| Low Level Alchemy | 21 | 3 fire, 1 nature | 31 (wiki) | 3 | nature rune on the item |
| High Level Alchemy | 55 | 5 fire, 1 nature | 65 (wiki) | 5 (`{{ticks\|5}}`) | nature rune on the item |
| Superheat Item | 43 | 4 fire, 1 nature | 53 Magic (wiki) + the furnace Smithing XP | 3 ("can be cast every 3 ticks") | nature rune on the ore |
| Lvl-1 Enchant | 7 | 1 water, 1 cosmic | 17.5 (wiki) | 2 | cosmic rune on the jewellery |
| Lvl-2 Enchant | 27 | 3 air, 1 cosmic | 37 | 2 | " |
| Lvl-3 Enchant | 49 | 5 fire, 1 cosmic | 59 | 2 | " |
| Lvl-4 Enchant | 57 | 10 earth, 1 cosmic | 67 | 2 | " |
| Lvl-5 Enchant | 68 | 15 water, 15 earth, 1 cosmic | 78 | 2 | " |
| Lvl-6 Enchant | 87 | 20 earth, 20 fire, 1 cosmic | 97 | 2 | " |
| Enchant Crossbow Bolt | 4-99 | per gem (cache) | 9 … 131.6 (cache 2697/10) | 2 | cosmic rune on the base bolts |
| Bones to Bananas | 15 | 2 water, 2 earth, 1 nature | 25 (wiki) | one cast | nature rune on a bone |
| Bones to Peaches | 60 | 4 water, 4 earth, 2 nature | 35.5 (wiki) | one cast | " |
| Charge Water/Earth/Fire/Air Orb | 56/60/63/66 | 30 element + 3 cosmic + orb | 66/70/73/76 (cache, orb param 2697/10) | 2 | unpowered orb on the obelisk |

**Alchemy coins (audit A13, A14).** High Level Alchemy pays `floor(value × 0.6)` and Low Level
Alchemy `floor(value × 0.4)` of `ItemDefinitions.value` (opcode 12), into the **backpack** as coins,
in the same transaction that removes the item — not the old `EconomyPrices` tiers into the money
pouch. Verified equal to the wiki infobox value for Battlestaff 1391 = 7000 → 4200/2800, Rune
platebody 45543 = 4168 → 2500/1667 and Dragon scimitar 4587 = 100000 → 60000/40000. Refused: coins
995, anything whose computed coins would be zero (which excludes the retired Mining-and-Smithing
shells such as 1127, value 1, no params), lent/bound/shard template rows, anything
`ItemConstants.isTradeable` rejects, and the runes the cast itself needs. Noted items alch one unit
per cast and take the base item's value, because `ItemDefinitions.toNote()` copies it.

**Superheat (audit A15, A16).** The Magic side is 53 XP per cast, not the legacy 200; the Smithing
side is the live furnace row from `Native950Smelting.recipes()` — bronze 1.0, iron 2.0 with two ore,
steel 3.0, … elder rune 26.0 — not the 910 constants. The furnace's Smithing level still gates the
bar, and the runes are never consumed when it does not.

**Enchanting (audit A8-A12).** The legacy `enchantLevel * 10` experience, the three-fire Lvl-3 cost
and the Ring-of-stone product are all superseded: the products come from the wiki Enchantment spells
table (onyx ring → **Ring of Fortune 39808**) and the costs from the struct, over 49 rows covering
gold, silver (opal/jade/topaz), lapis lazuli, moonstone, hydrix and alchemical onyx/hydrix. The
enchant structs carry no cast sequence or graphic, so the 910 engine's pair is kept and pinned -
levels 1-2 sequence 719 graphic 114, 3-4 720/115, 5 721/116, 6 721/452 - with the 910 branch for
levels 3 and 4 written correctly (its `enchantLevel == 3 && enchantLevel == 4` could never fire,
audit A11).

**Bones (audit A17, A18, corrected).** The audit gave Bananas a narrower bone list than Peaches. The
wiki is explicit that they share one: "Bones to Peaches and Bones to Bananas can now be used to
convert any bones up to and including big bones", and both cache descriptions say "all bones, up to
big bones". Both spells therefore convert the same ten rows, in one cast, for one rune bill; dragon,
zogre, ourg and dagannoth bones (param 238 > 150) are untouched.

**Charge orbs (audit B11).** `itemOnObjectMode` mode 10. The four obelisks are the objects the 950
map actually places, read by the audit's region probe: **2152** air at 3088,3569,0; **2151** water at
2844,3422,0; **29415** earth at 3085,9933,0; **74862** fire at 2819,9828,0. The legacy id **2153** is
in the definitions but placed nowhere and is deliberately **not** bound. Level and experience come
from the produced orb's own params 2645/2697.

**Lectern tablet making (handed over from the Construction branch; not in the original audit).** The
49 lectern records of enum 8083 all carry production category `2640 = 4`, and enum 681 — the cache's
own production-category-to-skill map, the one `RS3SkillsDialogue` already reads — sends category 4 to
skill **6 Magic** (category 22 is Construction), so tablet making is a Magic method. 43 of the 49
carry a Magic level (2645), Magic experience (2697 ×10) and a materials list (2655+n / 2665+n) that
always begins with soft clay 1761: Varrock teleport 25/35, Lumbridge 31/41, Camelot 45/55.5, Bones to
bananas 15/25, Lvl-1 to Lvl-6 enchant 7/13.2 … 87/72.8, the Ancient tablets Paddewwa 54/64 to
Ghorrock 96/106 and the Lunar tablets Moonclan 69/66 to Trollheim farm 92/101. The six Menaphos
district rows (40259-40264) carry no 2696/2697 — they are reputation unlocks — and are excluded.

The surface is soft clay used on a lectern (`itemOnObjectMode` mode 11), which runs the record as an
ordinary production recipe with the 910 lectern animation 3652. Two gaps are labelled rather than
faked: the server has no player-owned house, so all 36 objects named "Lectern" are accepted and a
house lectern cannot be told from scenery; and params 2641-2644 with values 2646-2649 are extra
requirement type/value pairs (the lectern tier, and on the Ancient and Lunar rows their spellbook
quest) that this pass does not decode, so those rows are offered with a
"[lectern or quest unlock not modelled]" label. `;;obj 13642` spawns a lectern for testing.

**Enchant Crossbow Bolt (audit B14).** All 22 rows, ten bolts per cast (`min(10, held)`, so a stack
of seven enchants seven). The bakriminel rows 89-99 are the only standard-book skilling experience
above Lvl-6 Enchant.

---

## 5. Teleports (audit A23, B9, B10)

`Native950MagicTeleports` casts the standard-book law-rune teleports. Level, rune bill, arrival tile
(param 2941, `plane << 28 | x << 14 | y`) and experience (2891/10) are the cache's; the animation
pair 8939/8941 with graphics 1576/1577 is the standard-book teleport and is verified present. The
timeline is rise → three ticks → arrive, which is the wiki's "fastest possible cast speed is once per
1.8 seconds"; the player is locked for the trip, the runes are paid **at the departure** and the
experience on arrival, and the arrival tile must be free.

Offered: South Feldip Hills 10, Taverley 19, Varrock 25, Wendlewick 28, Lumbridge 31, Falador 37,
Camelot 45, Ardougne 51, Watchtower 58, Trollheim 61, God Wars Dungeon 61, Ape Atoll 64 (+1 banana,
per the wiki), plus the area teleports the cache carries a tile for. Excluded outright: Tele-other
Lumbridge/Falador/Camelot (need a second player with Accept Aid) and House Teleport (needs a house).

Surface: law rune on another rune or on a magic weapon in the backpack, and `;;nxt teleports`.

---

## 6. Persistence

Version 5 of `Native950SkillProgress` now ends with two blocks, both guarded by `version >= 5` and
both read only when the version says so, so versions 1-4 still decode unchanged:

```
... version-4 toolbelt block ...
byte  combatSettings   (melee: bit0 Attack XP, bit1 Strength XP, bit2 Defence XP, bit3 auto-retaliate)
int   autocastSpell    (magic: the selected elemental spell's standard-book struct id, or -1)
```

The magic int is four bytes appended after melee's byte. On decode anything that is not `-1` or one
of the twenty elemental struct ids of `magic-spells-950.tsv` is **dropped to `-1` and logged**;
no exception ever escapes the version-5 region, and every other field of the same profile is kept.
`Native950MagicProgress.validate` applies the same bound again in the constructor. `capture` reads
`Native950Magic.autocast(player)`, `restore` calls `setAutocast`. Nothing else is saved. No player
file was written or migrated.

**Verify-stage correction.** This field originally threw `IOException("Invalid autocast spell.")`.
`Native950SaveStore.decode` has **no per-section fallback**, so that exception propagated out of
`Native950SkillProgress.decode` and failed the WHOLE profile — inventory, bank, skills and
appearance — over one bad int. `temp/skills4/SCHEMA-V5.md` records the merged tree's policy as
field-granular defaulting, never an exception; this field now follows it, and
`Native950MagicFourthPassAcceptance.persistence` asserts that a tampered id is dropped alone while
melee's `combatSettings` byte in the same block survives.

**Merge note.** `SCHEMA-V5.md` fixes the consolidated layout as four fixed-width blocks (Fletching,
melee, Prayer, Runecrafting) followed by four length-prefixed ones (Dungeoneering, Mining, Summoning,
Woodcutting last). Magic was not in merge round 1, so its `int autocastSpell` must be appended
**after** the Woodcutting block — not inserted into the fixed-width section, which would move every
length-prefixed block and invalidate the offsets asserted in `Native950SkillProgressTest`.

`tests/modern947/Native950SkillProgressTest` addressed two fields by counting **back** from the end
of the encoding, which any version-5 addition moves; both are now computed forward from the head
(`NESTED_RESEARCH`), so the assertions survive the merge of the other branches' version-5 blocks too.

---

## 7. Shared files touched (kept minimal for the three-way combat merge)

| File | Change |
| --- | --- |
| `Native950CombatStyles.java` | `Profile` gains `elementSupply`, `accuracy` and `twoHanded` (the old 9-argument constructor is kept as a delegate); magic tier from param 3; `costRefusal`/`consume`/`maxHit` go through `Native950Magic` |
| `Native950MeleeCombat.java` | two added lines (the `else if (MAGIC)` damage branch) and one changed line (`meleeStyle` asks `Native950CombatExperience.paysOnKill`) |
| `Native950CombatExperience.java` | `paysOnKill` helper, one changed early-return, and the magic branch inside `awardMeleeKill`. **Conflicts with ranged and with necromancy — see §3.5.1 for the mandatory resolution** |
| `Native950AutoSpells.java` | kept for the second pass's tests; rows now carry their struct id, Air Surge's scale cap corrected 99 → 100, `damageTier` unchanged in behaviour |
| `Native950Interactions.java` | four hooks: a magic branch in `itemOnItem` (placed **after** the existing crafting and production routes, so no earlier pass's combination changes), modes 10 and 11 in `itemOnObjectMode`/`completeItemOnObject`, a spell branch in `itemOnNpc` |
| `Native950DevelopmentCommands.java` | one `if` for `;;nxt spells\|teleports\|mage\|obelisk <element>` and the help line |
| `Native950SkillProgress.java` | the version-5 magic int described above |
| `Native950CachePreflight.java` | one added `verifyCacheBindings()` call |
| `InterfaceManager.java` | a three-line `getNative950ProductionMenu()` accessor |

---

## 8. Test routes

* `;;nxt mage` — supplies a staff of air and 500 of each standard rune, then moves beside a creature.
* `;;nxt spells` — opens the autocast chooser.
* `;;nxt teleports` — opens the standard teleport list.
* `;;nxt obelisk air|water|earth|fire` — moves to the obelisk tile the map places.
* `;;obj 13642` — spawns a lectern; soft clay on it opens the tablet list.
* In game: nature rune on an item/ore/bone, cosmic rune on jewellery/bolts, law rune on another rune,
  an elemental rune on another elemental rune, an unpowered orb on an obelisk, a curse's rune on a
  creature. `;;item`, `;;obj`, `;;npc`, `;;tele` and every earlier `;;nxt` route are unchanged.

---

## 9. Commands run and results

```
git -C .../wt/magic merge --no-ff -m "merge skill/melee into skill/magic (shared combat loop)" skill/melee
    -> clean (one untracked .gitignore removed first; identical content)

s4_compile magic                                            -> 0 errors
s4_probe magic tools/MagicFourthPassProbe.java MagicFourthPassProbe
    -> spells written: 74, bolt recipes written: 22, enchant rows written: 49,
       tablet recipes written: 43 (skipped 6), lectern objects written: 36, pins written: 478

s4_run magic com.rs.tools.modern.Native950CachePreflight    -> PASS (now includes the Magic bindings)
s4_run magic com.rs.game.player.client.Native950MagicFourthPassAcceptance
    -> PASS magic fourth pass: 156 actual-cache checks over 275 ticks
       (spell table, damage contract, rune costs, alchemy, superheat, enchanting, bolt enchanting,
        bones, charge orbs, lectern tablets, teleports, autocast, curses and binds, persistence)

s4_test magic Native950MagicTest                            -> OK (11 tests)
s4_test magic Native950MagicTest Native950CombatSecondPassTest Native950CombatStylesTest \
              Native950CombatExperienceTest Native950MeleeFormulasTest Native950LodestoneTeleportTest
                                                            -> OK (62 tests)
modern947.Native950SkillProgressTest + Native950SaveStoreTest (package modern947, run directly)
                                                            -> OK (40 tests)

Acceptance regression (s4_run magic ...):
  PASS  CombatStyles, Melee, MeleeFourthPass, ProductionThirdPass, Slayer, Rewards, Lodestones,
        Toolbelt, Prayer, FarmingConstruction, InventionArchaeology, Smelting, Equipment, Ui,
        World, Dungeoneering, Familiar, RunecraftingDivination, NpcSkills, ThievingHunter
  FAIL  ProductionAcceptance, ProductionSecondPassAcceptance, CraftingRoutingAcceptance
        — all three are pre-existing baseline failures (baseline-acceptance-batch.json, exitCode 1)
          caused by the toolbelt milestone, not by this branch, and none of them belongs to Magic.

bash temp/skills4/check-eol.sh magic                        -> 0 rewritten file(s) found (before every commit)
```

### Verify stage (re-run after the fixes below)

```
s4_compile magic                                            -> 0 errors
s4_run magic com.rs.game.player.client.Native950MagicFourthPassAcceptance
    -> PASS magic fourth pass: 165 actual-cache checks over 278 ticks
       (was 156; +6 on-kill Magic experience checks, +2 melee-trio regression checks,
        +1 "a bad version-5 field must not discard the rest of the block")
s4_run magic com.rs.tools.modern.Native950CachePreflight    -> PASS
s4_run magic ...CombatStylesAcceptance / MeleeAcceptance / MeleeFourthPassAcceptance
             / RewardsAcceptance                            -> PASS (all four)
s4_test magic Native950MagicTest Native950CombatSecondPassTest Native950CombatStylesTest
              Native950CombatExperienceTest Native950MeleeFormulasTest
              Native950LodestoneTeleportTest                -> OK (64 tests)
modern947.Native950SkillProgressTest + Native950SaveStoreTest -> OK (40 tests)
bash temp/skills4/check-eol.sh magic                        -> 0 rewritten file(s) found
```

Independent verify-stage cache probes (`temp/skills4/out/magic-probe-src/`):

* **Magic weapon tiers from item param 3** — staff of air/water/earth/fire 1381-1387 = 150 → tier 5,
  Battlestaff 1391 and every elemental/combination battlestaff = 454 → 30, Mystic 1401-1407 = 628 →
  40, Master wand 6914 = 1132 → 60, Staff of light 15486 = 1694 → 75, Armadyl battlestaff 21777 =
  1783 → 77, Obliteration 24457 = 3031 → 99. **No magic weapon in the sample carries param 23 at
  all**, which is why every basic staff used to resolve to tier 1.
* **Rune supply params 972-975** — air 1381 = {972}, water 1383 = {973}, earth 1385 = {974}, fire
  1387 = {975}, mud battlestaff 6562 = {973,974}, steam 11736 = {973,975}, lava 3053 = {974,975},
  Elemental battlestaff 41885 and Obliteration 24457 = all four.
* **enum 681** = `{1=0, 2=2, 3=4, 4=6, 5=1, 6=3, 7=5, ... 11=12, 16=7, 19=9, 22=22, 24=23}` —
  production category **4 maps to skill 6, Magic**, confirming the lectern handover.
* **enum 8083** has 49 entries and **all 49 carry `2640 = 4`**; the six the implementation skips
  (Menaphos district tablets 40259-40264) are exactly the six with no `2696` skill, no `2645` level
  and no `2697` experience. The 43 kept rows match `magic-tablets-950.tsv` level-for-level,
  experience-for-experience and input-for-input, and the `gated` column is exactly "the record
  carries 2641-2644".
* **Lectern placement** — a 3,110-region scan of the static map (x 1024-6463, y 2304-10303) finds
  36 placements covering 21 of the 36 ids, e.g. 18241 at 2725,3283,0; 135936 at 2951,3220,0;
  30567 at 3422,9937,0; 63599 at 3442,3174,0. The player-owned-house ids 13642-13648 are **not**
  placed anywhere, as expected for house furniture, so in a live world tablet making is reached at
  the 21 placed lecterns or through `;;obj 13642`.

---

## 10. Wiki/cache disagreements recorded

* **Fire Surge damage scale**: infobox 99, cache 2879 = 100 and the Elemental spells table 100 → 100.
* **Air Surge damage scale**: the second pass used 99; cache and wiki table say 100 → 100.
* **Confuse level**: the Magic level-up table lists 3, the infobox and cache struct say 1 → 1.
* **Enchant Crossbow Bolt experience**: Pearl cache 29.5 vs wiki 29, Red topaz cache 33.5 vs wiki 33
  (product param 2697 = 295 / 335) → cache.
* **Magic shortbow value**: cache 3600 vs wiki infobox 1600; every other sampled alchemy value agrees
  → cache, but 861 is deliberately not used as an example anywhere.
* **Obelisk of Fire**: the wiki and the legacy engine name object 2153; the 950 map places **74862**
  at 2819,9828,0 and never places 2153 → 74862 is bound, 2153 is refused.
* **Crumble Undead runes**: the wiki adds a Time rune, the struct carries only 4 air + 4 earth (plus
  flag 9235). Not implemented either way; recorded.
* **Bones to Bananas targets**: the audit's narrower list is superseded by the wiki update note and
  both cache descriptions — the two spells share one bone set.
* **Superheat Smithing side**: the wiki defers to the furnace; the 950 furnace rows (iron 2.0 with two
  ore, and so on) differ from the 910 `SuperHeating` constants → cache.
* **Legacy rune equipment** 1127/1079/1163/1201/1333/1319/1275 are retired Mining-and-Smithing shells
  (value 1, no params); the live rows are 45528-45548. Alchemy refuses the shells because their
  coin value floors to zero.

---

## 11. Local approximations, stated plainly

1. **No ability book.** Interface 1461 and the layout slots 5/33/34/35/36 (enum 7716) exist in the
   cache, but no CS2 for the spell buttons has been decoded and nothing in `ui-bindings-950.json` or
   `protocol-analysis/` describes them, so no spell can be clicked in the real spellbook. Every spell
   here is reached by using its own rune on its target inside the backpack (the only item-on-item
   hash the router accepts), on a creature, or on an obelisk, and chosen from the production menu.
   Autocast has no "Autocast" outline and no action-bar slot.
2. **Curse effects are not applied.** The cast, level gate, rune cost, animation and experience of
   Confuse, Weaken, Curse, Vulnerability, Enfeeble and Stagger are retail; the -5 %/-10 % accuracy,
   damage-dealt and damage-received changes are **not**, because the loop reads the creature's
   accuracy, armour and maximum hit from its immutable cache profile and a per-encounter debuff
   would mean new mutable state in the shared combat class. The cast prints that it is not modelled.
   Binds *are* fully applied (the freeze is engine state the loop already honours).
3. **No magic damage bonus from worn equipment.** The `b` term of the Ability damage formula is zero;
   the server has no magic equipment-bonus table. Likewise no wrong-class accuracy penalty is applied
   to a caster (`Native950MeleeGear.wrongClassPenalty` is computed for melee), which is correct for
   the normal case of a caster in magic robes and optimistic otherwise.
4. **No player-owned house.** Lectern tablet making accepts any of the 36 objects named "Lectern"
   because there is no house to place one in and no way to distinguish a house lectern from scenery,
   and the lectern-tier requirement each record carries (params 2641-2644 / 2646-2649) is not
   decoded, so those rows are offered with a label.
5. **No quest, house or minigame state.** Ardougne, Watchtower, Trollheim, God Wars Dungeon and Ape
   Atoll teleports are offered with a "[quest unlock not modelled]" label; Bones to Peaches is gated
   on level 60 only (retail also wants the Mage Training Arena unlock, cache 4030 = 12698); Dig Site
   pendant enchanting is offered although retail wants The Dig Site. Tele-other and House Teleport
   are withheld rather than faked.
6. **Post-freeze immunity.** Retail gives a creature a short immunity window after a bind expires;
   here a creature can be re-bound as soon as it is no longer frozen.
7. **Enchant Crossbow Bolt repeats in tens.** Each cast enchants `min(10, held)`; a Make-X run
   repeats the batch it was opened with, so a stack of 25 needs a second click for the last five.
8. **No spell projectiles.** Struct params 2933/2940 are decoded and stored but the native layer does
   not send projectiles, so the cast animation and the caster's graphic are all that is shown.
9. **Off-hand spells and dual wielding** are not modelled for Magic; the Ability damage `AD_mh + AD_oh`
   case never applies.
10. **Rune-spending order with a mixed backpack.** "Pure runes first, combination runes second" never
    gives a free cast and never blocks an affordable one (every element is still paid for), but with
    both kinds held it can spend one rune more than the ideal: 1 air rune + 4 mist runes casting Water
    Strike spends the air rune and one mist rune, where 1 mist rune alone would have paid both
    elements. The RuneScape Wiki (*Combination runes*) documents only that a combination rune
    "simultaneously counts as one of each type"; it does not document the client's spending order, so
    this ordering is a local choice, asserted as such in the acceptance program.
11. **Lecterns are not house furniture here.** Of the 36 objects named "Lectern", 21 are placed in
    the static 950 map and 15 — including the player-owned-house set 13642-13648 — are not placed
    anywhere, because they only ever exist inside a house instance. Soft clay works on all 36; in a
    live world only the 21 placed ones (or `;;obj 13642`) are reachable.

---

## 12. Out of reach (unchanged from the audit)

Telekinetic Grab (needs a spell-on-ground-item surface), Tele-other (needs another player with Accept
Aid), the Ancient Magicks and Lunar spellbooks and Spellbook Swap (quest state, altar switch and 30
scripted effects), magic tablets and the Alchemiser (house system), the Mage Training Arena, Slayer
Dart (Slayer 55 + a slayer staff), Storm of Armadyl (Ritual of the Mahjarrat), Polypore Strike
(polypore staff), Crumble Undead (needs an undead classification of creatures), and the Lunar
skilling spells the pay-to-play guide lists for 66-99 (Humidify, Hunter Kit, Superglass Make, String
Jewellery, Plank Make, Sift Soil). Standard-book coverage of the same bands is Charge orbs 56-66,
Lvl-5/6 Enchant 68/87, High Level Alchemy 55-99, the Surges 81-99 and bakriminel bolt enchanting
89-99.

---

## 13. Level-band coverage after this pass

1 Air Strike + Confuse · 4 Enchant Crossbow Bolt · 5/9/13 Water/Earth/Fire Strike · 7 Lvl-1 Enchant ·
10 South Feldip Hills · 11 Weaken · 15 Bones to Bananas · 17-40 the four Bolts · 19 Curse/Taverley ·
20 Bind · 21 Low Level Alchemy · 25/31/37 Varrock/Lumbridge/Falador · 27 Lvl-2 Enchant · 41-61 the
four Blasts · 43 Superheat Item · 45 Camelot · 49 Lvl-3 Enchant · 50 Snare · 51 Ardougne ·
55 High Level Alchemy · 56-66 the four Charge Orb spells · 57 Lvl-4 Enchant · 58 Watchtower ·
61 Trollheim · 62-80 the four Waves · 64 Ape Atoll · 66 Vulnerability · 68 Lvl-5 Enchant ·
73 Enfeeble · 79 Entangle · 80 Stagger · 81-99 the four Surges · 87 Lvl-6 Enchant ·
89-99 bakriminel bolt enchanting. Lectern tablet making adds a second cache-priced ladder from 7 to 96.
