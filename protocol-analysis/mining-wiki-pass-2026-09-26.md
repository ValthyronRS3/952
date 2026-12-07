# Mining - RS3 wiki authenticity pass (26 Sep 2026)

The native Mining implementation (fourth pass, built from the wiki on 13 Sep 2026) was re-checked against the current
wiki. The Mining page's only change since then is a heading rename (revision diff 37159401 -> 37182505), and the core
data was independently re-verified: every core rock's level, durability and hardness (Template:Mining/Core rocks), every
rock XP multiplier, the 0.4 XP formula, the base critical chance (10/15/20% at 1/59/85), the whole critical-bonus table
(5 ... 105), the damage equation (Mining + Strength/10 + pickaxe roll + penetration penalty) and the rockertunity rules
all match. Backup of pre-existing files changed: `backups/mining-20260926/`.

## Added: worn Mining equipment (`Native950MiningBoosts`)

None of the wiki's "Equipment, items, and other boosts" rows existed natively except the Mining cape perk and the dwarven
army axe. Added, each id checked against its 950 cache name:

| Item | Effect | Source |
|---|---|---|
| Golden mining suit | +1% XP per piece, +1% set (6%); a Varrock armour counts as the top | Golden mining suit; Varrock armour history |
| Varrock armour 1-4 | double ore +4% copper/tin/iron/coal, +3% mithril/adamantite/luminite (2+), +2% runite/orichalcite/drakolith/necrite/phasmatite (3+), +1% banite/animica (4) | Mining boosts table |
| Magic golem outfit (full) | +5% critical chance, +1 rockertunity multiplier | Magic golem outfit; Mining rockertunity section |
| Tagga's corehammer | +10% critical chance, +35 critical damage | Tagga's corehammer |
| Ring of Whispers | +3 damage per swing | Mining boosts table |
| Brooch of the Gods | +1 rockertunity multiplier | Mining boosts table / rockertunity section |
| Amulet of glory | +1% geode chance | Mining boosts table |
| Collector's insignia | +2% geode (charged) / +1% (uncharged) | Mining boosts table |
| Ring of Wealth and higher luck rings | metamorphic instead of igneous geode 2% (was 1%) | Mining boosts table |

## Verification

- `Native950MiningFourthPassAcceptance`: PASS, 79 checks incl. a new `boosts` stage (cache names, every accessor with
  items in their real wear slots, and a real copper swing in the full golden suit paying exactly +6%).
- JUnit green; 24 related acceptance programs (mining, ore box, smelting, smithing, toolbelt, tutorial, invention,
  equipment, skillcape, Knight's Sword, XP lamps): 24/24 PASS.

## Not done (with reason)

- "Medium New Varrock tasks" doubling and the golem outfit's inherited golden-suit/Varrock bonuses (need achievement and
  item-history records this port lacks); scrimshaws, juju potions, urns, mining accumulator, porter signs, dinosaur-farm
  totem perks, pontifex rings (systems absent).
- Rocks still out of reach as documented by the 13 Sep audit: Havensilver (no placed instance), red / crystal-flecked
  sandstone dailies, meteorites (D&D), moulding guards, salty/alaea crablets (Uncharted Isles), shooting stars, Lava
  Flow Mine; quest gates (Plague's End, Lunar Diplomacy) remain unenforced because those quests are not native.
