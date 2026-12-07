# Woodcutting - RS3 wiki authenticity pass (25 Sep 2026)

Compared the native Woodcutting implementation with the current RS3 wiki (pages fetched 25 Sep 2026 into
`temp/woodcutting/wiki/`: Woodcutting, Module:SkillUtils/TreeData, Hatchets, Bird's nests, each tree's infobox, and the
boost items' pages). Backup of every pre-existing file changed: `backups/woodcutting-20260925/`.

## Already matching the wiki (verified, unchanged)

- Success formula (low/high chance, ratio, level interpolation, 4-tick attempts) and every tree's level, XP, chance, ratio
  and fell chance against Module:SkillUtils/TreeData.
- Respawn times against each tree's infobox (oak/willow/teak/maple/acadia/arctic pine/eucalyptus/mahogany/magic 13.2 s,
  yew 15 s, creeping ivy 33 s, choking ivy 38.4 s, eternal magic 119.4 s, elder 10 min regrow).
- Hatchet cutting power: taken from cache param 485, which already includes the 13 April 2026 Aura Overhaul
  ("Lumberjack's aura ... folded directly into your hatchets": mithril-rune +5%, orikalkum-bane +10%, Imcando and higher
  +15%; e.g. bane 900 x 1.1 = 990). The wiki Mechanics text ("100 to 1130") predates that patch.
- Bird's nest type split (seeds 63.5% / ring 32.5% / eggs 4%) against the wiki's measured ranges (63-64 / 32-33 / 4).

## Fixed or added

| Item | Before | Now | Source |
|---|---|---|---|
| Normal tree respawn | 60-100 ticks | 59-98 ticks (35.4-58.8 s) | Tree infobox |
| Hollow tree bark XP | 275 replaced the cut's 82.5 | 82.5 + 275 (= the 357.x total) | Hollow tree infobox xp1/xp2; Woodcutting page |
| Inferno adze burn | any Firemaking level | needs unboosted 92 Firemaking | Inferno adze |
| Success buffs | none | sentinel full set x1.05 (nature's x1.07), Ring of Whispers x1.03, Sana's fyrtorch x1.06, each on the high chance with a floor; Beaver +2 invisible levels via the wiki familiarChanceBuff formula | Woodcutting "Buffs"; item pages |
| Lumberjack outfit | no XP bonus | 1% per piece + 1% set (5%); sentinel pieces count for their slot | Lumberjack outfit; sentinel outfits |
| Seer's headband | no effect | tier 1: 2 logs from normal trees (no extra XP); tier 2-4: XP for both, +10 XP per maple log | Seer's headband |
| Sana's fyrtorch extra log | none | 20% extra log with XP | Sana's fyrtorch |
| Bird's nest chance | base only | +5% sentinel / +7% nature's, +20% Brooch of the Gods | Bird's nests "Obtaining" |

New: `Native950WoodcuttingBoosts` (every boost item id is checked against its 950 cache name before it counts),
`Native950WoodcuttingRates.roll(..., multipliers, familiarLevels)`, JUnit `Native950WoodcuttingBoostsTest` (wiki yew
example), and a `boosts()` stage in `Native950WoodcuttingAcceptance` (a real chop with Seer's headband 4 + three lumberjack
pieces gives 2 logs and 2 x 25 x 1.03 base XP).

## Verification

- `Native950WoodcuttingAcceptance`: PASS (18 families, 216 verified locs, 20 hatchets, ~28k checks incl. the new stage).
- JUnit: 2,773 tests / 293 suites, 0 failures.
- 27 related acceptance programs (skilling, toolbelt, tutorial, firemaking, fletching, invention, farming, familiars,
  pets, equipment, canoes): 25 pass; the 2 failures (FamiliarCombat, FarmingRouting) are pre-existing baseline failures.

## Not done (with reason)

- Trees with no native implementation: Blisterwood (quest), Cursed magic (Spirit Realm), Bloodwood (log-to-dust and
  bakriminel bolt rule), Crystal trees (moving tree + geodes), Jade roots, Golden bamboo (Uncharted Isles), Overgrown idols.
- Honed perk (no native Invention perks), skillchompas and tree-shaking scrimshaws (charge/activation systems absent),
  sentinel auto-burn toggle, juju/perfect juju potions, Guam incense, strung rabbit foot and Woodcutting cape nest bonus
  (wiki: "unknown amount"), Grove auto-pickup, eternal magic Perfect Cuts / Lumberjack's Intuition.
- Approximations kept: base nest chance 1/256 (wiki silent), hollow bark chance 1/3, egg split even; lumberjack "if owned"
  inheritance for sentinel outfits is modelled as "worn".
