# Ranged (skill 4) — fourth-pass implementation, revision 950

Implementation date: 2026-09-14. Worktree `temp/skills4/wt/ranged`, branch `skill/ranged`, baseline `c1c2df5`.
Specification: `reports/ranged-audit.md` (same worktree), whose evidence tables are unchanged and still apply.

## 0. The Melee merge this pass builds on

`skill/melee` was merged into this branch first (`aa5c299`, no conflicts, `s4_compile ranged` exit 0). It replaced
the shared combat loop's arithmetic, so several audit findings were re-checked before any Ranged code was written:

| Audit item | Status after the merge |
| --- | --- |
| **A20 / B12** "combat XP is RS2 0.4 per life point, not the wiki 0.05" | Melee moved **melee** to the wiki rule (life points / 20 on the kill, `floor(xp x 3.3)/10` Constitution, split over the selected skills) in `Native950MeleeFormulas.killExperience`. Ranged was still on the old per-hit `damage/2.5`, so this pass moved Ranged onto the same rule. See §4. |
| **A21** "accuracy and damage are the classic `4 + tier` bonuses" | Melee replaced the classic roll with retail `H = Affinity x accuracy / armour rating` and Legacy-Mode auto-attack damage (`Native950MeleeFormulas`) for melee weapons only. Ranged now uses the same class with the ranged cache parameters, so A21 is **fixed**, not deferred. See §3. |
| **A24** "ranged armour contributes classic crush defence only" | The player's own accuracy and damage now read cache params 2870 (armour rating) and 643 (ranged damage bonus) through `Native950MeleeGear`. The **NPC-versus-player** roll still uses the classic sum, exactly as melee left it. See §8. |
| A2 speed clamp, A16/A22 stat-less rows | Unaffected by the merge; fixed here. |

The merge also brought `Native950CombatSettings` (a saved combat-XP/auto-retaliate byte, save version 5),
`Native950MeleeGear`, `Native950MeleeWeapons`, `Native950MeleeLoadout` and the 2,608-row melee weapon table.
Ranged reuses `Native950MeleeFormulas` and `Native950MeleeGear` rather than duplicating them.

## 1. Sources

RuneScape Wiki pages relied on for a value or a rule in this pass (raw wikitext cached under
`temp/skills4/wiki/ranged/`): Ranged; Weapon/Ranged weapons; Bows; Crossbow; Off-hand crossbow;
Chargebow (bow type); Chargebow; Kayle's chargebow; Quickbow; Gravite chargebow; Crystal bow; Attuned crystal bow;
Zaryte bow; Decimation; Seren godbow; Bow of the Last Guardian; Dark bow; Magic shortbow; Shortbow; Longbow;
Ogre bow; Ogre composite bow; Ogre arrow; Brutal arrows; Coral crossbow; Coral bolts; Hunters' crossbow;
Kebbit bolts; Dorgeshuun crossbow; Zanik's crossbow; Bone bolts; Hand cannon; Hand cannon shot;
Blisterwood stake-thrower crossbow; Karil's crossbow; Karil's pistol crossbow; Bolt rack; Wyvern spines;
Bakriminel bolts; Arrows; Bolts; Thrown weapons; Darts; Throwing knives; Throwing axes; Javelins;
Chinchompa (weapon); Chinchompa; Red chinchompa; Black chinchompa; Mechanised chinchompa; Bone blowpipe;
Crystal chakram; Shadow glaive; Vanquish (ranged); Sunspear (ranged); Gravite knife; Salamander; Green salamander;
Black salamander; Guam tar; Ava's attractor; Ava's accumulator; Ava's alerter; Weapon poison; Ammunition slot;
Attack range; Attack rate; Dual wielding; Equipment tier; **Hit chance**; Affinity; Combat Stats; Legacy Mode;
Auto-attack; Experience (Combat experience); Constitution; **Skilling success chance** (`stat_random`);
Free-to-play Ranged training; Pay-to-play Ranged training; Armour/Ranged armour.

Cache: the read-only 950 cache at `cache/`, read through `ItemDefinitions` and index 22 structs. All cache evidence
in this report was produced by `tools/RangedFourthPassProbe.java` and the three audit-stage probes in `tools/ranged/`.

## 2. Data files (new, Ranged-owned)

| File | Rows | Content |
| --- | --- | --- |
| `resources/native950/ranged-weapons-950.tsv` | 795 | Every base ranged weapon row of the cache: id, name, hand (main/off/two), weapon struct, family, attack rate (param 14), attack range (param 13), damage tier (param 23 else the Ranged requirement), accuracy (param 4), damage (param 643), projectile (param 2940), attack/block sequences and the STAT/level requirement pairs. Cert, lent, bound, shard and legacy poisoned rows excluded. |
| `resources/native950/ranged-ammunition-950.tsv` | 246 | Every base slot-13 ammunition row: kind (arrow/bolt/other from the cache name), tier, damage (param 643), projectile (param 2940), param 31 and requirements. |
| `resources/native950/ranged-ammunition-rules-950.tsv` | 14 `family`, 35 `only`, 20 `restrict`, 9 `recover` | The wiki knowledge the cache does not carry: the kind of rows whose name does not say it, the exclusive weapon/ammunition pairs, and the recovery exceptions. Every line cites its wiki page. |
| `resources/native950/ranged-fourthpass-950.properties` | 1,044 `item.`, 10 `struct.`, 9 `sequence.` | SHA-256 of the raw definition of every id in the two tables plus the three Ava's devices, the ten ranged weapon structs and their nine attack/block sequences. Index shifts: item 19/8, struct 22/5, sequence 20/7. |

`Native950RangedWeapons.verifyCacheBindings()` verifies all 1,063 pins, re-reads both tables against the live cache
(name, class flag, struct, accuracy, damage, rate, range; ammunition slot, projectile, damage), re-resolves every row
through the runtime resolver and cross-checks the resolved profile field by field, and checks that every id named by
the hand-written rules is still in one of the two rosters. It is called from `Native950CachePreflight` next to
`Native950MeleeWeapons.verifyCacheBindings()` (one added line). Measured cost: 1.8 s once per cache.

## 3. Weapons, ammunition and the retail formulas

### 3.1 Generic recognition (`Native950RangedWeapons`)

No item allow-list. A wearable base row is a ranged weapon when it carries param 2826 = 1, sits in the main-hand or
off-hand slot, has a decodable weapon struct (param 686) with a strictly decodable attack and block sequence, and
states an attack rate, an attack range and a damage tier. The **weapon struct id is the family**, and it maps one to
one onto the wiki's weapon groups:

| Struct | Family | Wiki group | Rows |
| --- | --- | --- | --- |
| 14939 | `arrow` — needs arrows | Bows, longbows, shieldbows | 204 |
| 14940 | `charge` — supplies its own ammunition | Chargebow (bow type) | 59 |
| 14941 / 14942 | `bolt` — needs bolts | One- and two-handed crossbows (and the salamanders, hand cannon, stake-thrower) | 368 |
| 14943-14946 stackable | `thrown` — is its own ammunition | Darts, knives, throwing axes, javelins | 117 |
| 14943-14946 non-stackable, 31925 | `powered` — consumes nothing | Chakrams, glaives, Vanquish, Sunspear, bone blowpipes | 43 |
| 14947 | `chinchompa` | Chinchompa (weapon) | 4 |

Structs 14939 and 14940 have identical bytes (sha256 `c7b94740...`); the family is the struct *id* the item points at,
which is why the chargebow list matches the wiki's exactly (Chargebow, Kayle's chargebow, Quickbow, Gravite chargebow,
Crystal bow, Attuned crystal bow, Zaryte bow, Decimation, Seren godbow, Hellfire bow, Hoardstalker longbow and the
augmented/dyed variants) and why the Bow of the Last Guardian — which carries its own projectile 1066 but is struct
14939 — correctly still needs arrows (`Bow of the Last Guardian`, `style = Arrow`).

Both hands are profiled: 230 main-hand, 205 off-hand and 360 two-handed rows. The audit's A13 "248 off-hand rows are
silently inert" is closed.

### 3.2 Values taken from the cache, not invented

* accuracy = item param 4. Verified against the wiki tier curve: Decimation (tier 87) 2287 = `round(87^3/500 + 870 + 100)`.
* damage = item param 643, tenths of a life point, already including the two-handed 1.5x (Decimation 15986 = 12.25 x 87 x 1.5 x 10).
* attack rate = param 14, clamped 1..20 (was `min(10, …)`, which silently made the **Dark bow** and Gloomfire bow 10 ticks; both are 12, "Slowest" — `Attack rate`). **A2 fixed.**
* attack range = param 13 (darts 4, knives/javelins 5, blowpipes 6, crossbows/shortbows 7, stake-thrower 8, longbows/chinchompas 9).
* damage tier = param 23, else the item's Ranged requirement.
* The cache is authoritative where it disagrees with the wiki's tier column (steel knife 5 vs 20, chinchompas 50 vs 45/55/65, Dragon throwing axe 50 vs 60, Elder longbow 80 vs 90, Bane 2h 75 vs 80, stake-thrower 50 vs 70, kebbit bolts 20 vs 50, bronze ammunition 1 vs 5 — audit A18/A19). Both values are recorded there; nothing was overridden.

### 3.3 Rows that are not weapons — A16/A22 fixed

A row without an attack rate, an attack range or a damage tier is refused: Rainbow Bow 40993, the two removed
Decimation rows 24456/25438, Decimation 25435 (not equipable). Previously they profiled at tier 1 with invented
defaults. Legacy poisoned `(p)`/`(p+)`/`(p++)` thrown weapons (45 rows) are refused too.

The same guard also catches **Gravite knife 36877 / Off-hand gravite knife 36879**: both carry a range (4), a tier
(55), an accuracy and a damage in the 950 cache but **no param 14 at all**, so they are refused rather than admitted
as `powered` rows (verify stage: this report previously listed them as accepted). They are Dungeoneering rewards, not
ordinary training content; admitting them would mean inventing an attack rate, which the pass does not do.

**Correction to the audit.** The audit (A17, B11) said poisoned rows are identified by `param 31 == 1`. That is wrong.
Of the 102 base slot-13 rows with param 31 = 1, only 48 are `(p)`/`(p+)`/`(p++)` variants; the other 54 are the
Dungeoneering "(b)" arrows (15947-15990), clan arrows 22336/22337, Performance arrow 13722, Academy arrow/bolts
25968/25970, Mithril grapple 34368, the "(b)" blastbox/surgebox 19865/19866 and the two dummies — and **Kayle's
chargebow 15597 and Quickbow 23043 carry param 31 = 1 as well**. Refusing on param 31 would have broken two of the
three free-to-play chargebows. The rule implemented is the name suffix the wiki itself uses ("weapon poison is now a
buff rather than an item property", `Weapon poison`).

*Verify-stage confirmation (whole-cache scan, not just slot 13).* Param 31 is present on 17,942 of the 59,675 named
rows: value 1 on **14,494**, value 2 on 3,426, value 3 on 22 and value 0 on 75. The value-1 population is quest and
untradeable inventory — Dwarf remains 0, Toolkit 1, Nulodion's notes 3, Holy grail 19, Khazard helmet 74, Staff of
Armadyl 84, Rat's tail 300, Karamjan rum 431, Phoenix crossbow 767 — and those rows carry a `Destroy` fifth option
where the tradeable equivalents carry `drop` (Kayle's chargebow 15597 `Destroy`, Chargebow 19830 `drop`). Value 2 is a
different population again (Cooking gauntlets, Ice gloves, Silverlight, Lunar gear, Crystal saw, the four chinchompas,
the four salamanders, Ferret, Bolt pouch, Gravite chargebow), which includes plainly tradeable rows, so "untradeable"
is the right reading of value 1 but not of the parameter as a whole. Either way the audit's reading is refuted by
three orders of magnitude, and the implementer's correction stands.
`Native950RangedAcceptance` asserts both directions.

### 3.4 Ammunition compatibility — A3-A11 fixed

The cache stores no arrow/bolt discriminator and no weapon-to-ammunition link, so the runtime classifies ammunition by
its cache name and `ranged-ammunition-rules-950.tsv` carries the exceptions. A shot is legal when the weapon's `only`
list (if any) contains the round, the round's `restrict` list (if any) contains the weapon, and the kinds match.

| Rule | Ids | Wiki |
| --- | --- | --- |
| Ogre bow 2883 / Ogre composite bow 4827 fire only ogre arrow 2866 and brutal arrows 4773-4803, and nothing else fires those | `only`/`restrict` | Ogre bow: "one of two bows that can only use ogre arrows and brutal arrows" |
| Coral crossbow 24303 <-> coral bolts 24304 | `only`/`restrict` | Coral crossbow: "may only fire coral bolts" |
| Hunters' crossbow 10156 <-> kebbit bolts 10158/10159/25602 | `only`/`restrict` | Hunters' crossbow: "It fires kebbit bolts and long kebbit bolts" |
| Dorgeshuun crossbow 8880 -> bone bolts 8882, barbed 881, bronze 877, iron 9140 | `only` | Dorgeshuun crossbow, 22 August 2006: "bone bolts, barbed bolts, and all bare metal bolts up to and including iron" |
| Bone bolts 8882 only in 8880 and Zanik's crossbow 14684 (which also fires ordinary bolts) | `restrict` | Zanik's crossbow |
| Hand cannon 15241 (+ augmented 36613/36614) <-> hand cannon shot 15243 | `only`/`restrict` | Hand cannon |
| Blisterwood stake-thrower 35703 <-> blisterwood stakes (ammo) 35705 | `only`/`restrict` | Blisterwood stake-thrower crossbow: "can only fire blisterwood stakes (ammo)" |
| Salamanders 10149/10146/10147/10148 (+ augmented 36611/36612) <-> guam/marrentill/tarromin/harralander tar 10142-10145 | `only`/`restrict` | Weapon/Ranged weapons (Salamanders), Black salamander |
| Bolt racks 4740 only in the 20 Karil's rows and the tainted repriser; those weapons fire nothing else | `only`/`restrict` | Bolt rack: "used exclusively by Karil's crossbow, Karil's pistol crossbow, Karil's off-hand pistol crossbow, and the tainted repriser" |
| Brutal arrows, hand cannon shot, blisterwood stakes, wyvern spines and the four tars get an explicit `family` (their cache names carry no "arrow"/"bolt") | `family` | Brutal arrows; Wyvern spines; Hand cannon shot |

Consequences the audit called out and this closes: the hand cannon and the stake-thrower could never fire at all
(their only ammunition failed the name test) but happily fired ordinary bolts; wyvern spines and brutal arrows were
unusable anywhere; bone bolts, bolt racks, kebbit bolts and coral bolts fired from every crossbow.

### 3.5 Chargebows — A1/B1 fixed

Struct-14940 weapons never demand slot-13 ammunition ("Chargebows are a type of Ranged weapon that provide their own
internal ammunition and do not require arrows to function", `Chargebow (bow type)`). When compatible arrows *are*
equipped they are consumed like a normal bow's and the damage they add is capped at the lower of the two tiers, which
is the same page's rule. Incompatible ammunition (bolts) is ignored rather than refused.

Recorded nuance, not implemented: the 23 April 2019 patch note on that page says chargebows "will now only consume
equipped arrows that have an effect, such as bane, broad and blackstone". The page's own current body text says they
"will consume the ammo like a normal bow", which is what is implemented; effect arrows are out of scope anyway.

### 3.6 The ammunition damage cap

"If a tier 50 bow is used with tier 60 arrows, the damage added by the arrows will be tier 50" and "Arrows … do not
affect accuracy, they only add damage bonuses" (`Weapon/Ranged weapons`, Arrows). In the 950 cache ammunition damage
is **96 x the wiki tier** in param 643 units (bronze arrow 480 = tier 5, rune arrow 4800 = tier 50, primal arrow 9600 =
tier 100, bone bolts 2688 = tier 28, bolt rack 6720 = tier 70, bakriminel bolts 7200 = tier 75, broad arrow 5280 =
tier 55 — every one of these equals the wiki's tier column), so the cap is
`min(param 643, 96 x weapon tier)` — `Native950RangedFormulas.ammunitionDamage`. A shortbow (cache tier 5) with rune
arrows therefore adds 48.0 damage, not 480.0.

Verify-stage measurement, so the rule is not overstated: of the 162 slot-13 rows that carry both param 643 and
param 23, **102 satisfy `643 == 96 x param 23` exactly and 60 do not** — because for those 60 the cache's param 23
disagrees with the wiki tier that param 643 encodes (kebbit bolts 4800 = tier 50 with param 23 = 20; every bronze row
480 = tier 5 with param 23 = 1; broad arrow 5280 = tier 55 with param 23 = 50; bakriminel 7200 = tier 75 with param
23 = 80). The runtime never divides: it caps the stored param 643 at `96 x weapon tier`, so the ammunition side is
always the wiki value. The weapon side is the cache's param 23, which carries the audit's A19 differences into the
cap — a Coral crossbow (cache tier 1, wiki tier 6) caps coral bolts at 9.6 instead of 48.0, and a tier-1 Chargebow
caps bronze arrows the same way. Both are cache-faithful and recorded, not silently adjusted.

### 3.7 Accuracy, hit chance and damage

`Native950RangedLoadout` mirrors `Native950MeleeLoadout` on the same `Native950MeleeFormulas`:

* accuracy `a = f(Ranged level) + weapon accuracy (param 4) - wrong-class equipment penalty`, main hand only (`Dual wielding`).
* affinity: the weapon struct's param 2853 (**8 arrows, 9 bolts, 10 thrown**) is the same code space as the creature's weakness param 2848 — confirmed against the cache (`Goblin 1 = Air`, `Cow 3 = Earth`, `Chicken 4 = Fire`, `Abyssal demon 6 = Slash`, `Waterfiend 9 = Bolts`, `Unicorn 8 = Arrows`), each matching its wiki infobox. So a bolt weapon really does get affinity 90 against a bolt-weak creature.
* wrong-class equipment penalty from a **ranged** point of view: "wearing armour from the class you are strong against … 3/2 the item's armour stat. Wearing any other wrong style of armour … 4/5" (`Hit chance`, Equipment penalty). Ranged is strong against magic, so magic-class armour (param 2823) costs 1.5x its armour and melee-class armour (2821) 0.8x; ranged, hybrid (2824) and class-less pieces cost nothing.
* `H = Affinity x a / d`, capped at 100 %, `d = armour rating + f(Defence)`; below 1 % every attack misses.
* loadout damage = weapon damage (param 643) + capped ammunition damage + Ranged skill bonus (2.5L/3.125L/3.75L by speed class, x1.5 two handed, x0.5 off hand) + the worn ranged damage bonus (param 643 on armour) scaled by handedness and speed.
* the auto-attack rolls 33 %-230 % of loadout damage scaled by `H` — retail Legacy Combat Mode, the same window melee uses, because this server has no abilities or adrenaline.

Worked examples asserted by the acceptance program: Magic shortbow + rune arrows at Ranged 99 = 658.1 + 480.0 +
3.125 x 99 x 1.5 = 1602.1625 life points; the same arrows on a Shortbow = 43.9 + 48.0 + 464.0625; Rune crossbow (no
weapon damage of its own) + rune bolts = 480.0 + 2.5 x 99.

## 4. Experience — A20/B12 fixed

`Native950CombatExperience.awardKill(player, npc, maxEngineHp, damage, style)` now serves both Melee and Ranged.
A landed ranged hit pays nothing; on the kill each contributor takes `life points / 20` scaled by their share of the
creature's life points, Constitution takes `floor(xp x 3.3) / 10` of that, and the remainder is split evenly over the
selected entries of the original `getRangedCombatExperienceGain()` array (Ranged, Ranged+Defence)
(`Experience` Combat experience; `Constitution` Training; `Attack` Combat: "Experience is only gained when the player
slays an enemy"). Base XP still goes through `Skills.addXp`, which owns the account rate.

A goblin (550 life points in the merged wiki creature table) therefore pays 27.5 combat experience: 13.75 Ranged +
13.75 Defence + 9.0 Constitution, once, on the kill — asserted end to end by `Native950RangedAcceptance`.

Magic and Necromancy deliberately keep the earlier per-hit path (`Native950CombatExperience.award`) until their own
branches move across; this is the one remaining cross-branch item, see §9.

The generic `Native950CombatStyles` profile path also takes the on-kill ledger for MELEE and RANGED, so the handful of
rows the cache resolvers refuse (lent and bound copies) still pay their kills rather than silently paying nothing.

## 5. Dual wielding — A13/B5 fixed

An off-hand ranged weapon (slot 5) of the **same family** as the main hand fights alongside it on its own attack rate
and its own hit splat, exactly as the melee loop already does. Accuracy is the main hand's only; the off-hand's damage
is halved by `Native950MeleeFormulas.weaponDamage`/`skillBonus`/`strengthBonusScaled`; the attack range is the shorter
of the two (`Attack range`). A two-handed main hand, a melee off-hand and a mismatched family are all ignored.

**Ammunition, stated plainly as a decision:** each hand's shot spends its own unit. An off-hand crossbow takes one bolt
from the shared slot-13 stack per off-hand shot (so two shots spend two bolts), and a dual-thrown loadout takes one
from slot 3 and one from slot 5 on their own timers. The audit's B5 sketch proposed a single shared debit; the wiki
gives no explicit rule, and "one bolt per shot" is the rule `Bolt rack` and `Ammunition slot` state for a shot, so the
per-shot debit was chosen and is asserted by the acceptance program. Running the main hand dry ends the attack
("You have run out of thrown weapons."); the off-hand stack emptying does not.

## 6. Chinchompas — A14/B7 fixed

Struct-14947 rows are thrown weapons that explode. After the primary hit every other registered creature whose
footprint touches the 3x3 around the target takes 90 %-110 % of the damage, up to nine of them
(`Chinchompa (weapon)`). A splashed creature that was idle turns on the thrower; a creature already fighting another
player is never touched, and the controller's `canHit` veto is honoured per creature. One chinchompa is spent per
explosion and it is never recovered ("cannot be retrieved, even when doing no damage"). A splash kill retires only
that creature — it never runs `stop(player)` on the thrower's own encounter — and still pays its share of the on-kill
experience and its loot drop.

**Verify-stage fix: retiring a splash victim.** A splashed creature that was idle gets `fighter.target = player`
*without* an entry in the loop's one-per-player `targets` map, which broke the loop's standing invariant
(`fighter.target == p` implied `targets.get(p) == fighter`). `stop(player)` only resets the player's own `targets`
entry, so once the thrower walked away, teleported or logged out the splash victim kept `target` pointing at the
stale `Player`, kept `retaliating`, never returned home and never respawned — and each tick it re-entered the loop
and called `stop(player)` again for ever. `Native950MeleeCombat` now retires through a new private
`retire(fighter, player)`: identical to `stop(player)` when the fighter *is* the player's entry, and a direct reset
of that one fighter otherwise. The four leash/availability/follow-timeout guards in `beforeMovement` and
`afterMovement` call it instead of `stop(player)`; nothing else changed, so melee behaviour is byte-for-byte the
same. `Native950RangedAcceptance` asserts it: the splash victim engages, and is no longer engaged one tick after the
thrower leaves the world (the assertion fails on the pre-fix code).

## 7. Ammunition recovery — A12/B6 fixed

`Native950RangedShots.fate(itemId, wearsAvasDevice, unitRoll)` decides each fired unit's fate **before** the debit, so
a recovered unit is simply never removed and the equipment exchange stays atomic:

* `neverRecovered` (the four salamander tars and the four chinchompas) -> destroyed.
* otherwise a 15 % break destroys it (`Arrows`, `Bolts`).
* `alwaysRecovered` (bolt racks 4740: "automatically retrieved even without Ava's devices"; hand
  cannon shot 15243: "Shots that are not destroyed will be kept instead of dropped, even without the
  use of Ava's devices") -> returned. These two skip the **ground drop**, not the break: `Bolt rack`
  says in the same sentence that they "have a 15% chance to be destroyed with each shot, similar to
  other types of ammunition", and `Hand cannon shot` says "not destroyed" explicitly. (Verify stage
  fix: the break roll used to come after the always-recovered check, so a Karil's crossbow never
  spent a rack at all, and hand cannon shot was missing from the rule table.)
* the rest is returned when an Ava's device (10498/10499/20068) is worn in the back slot, and otherwise dropped on the tile under the creature with the same floor-item lifetimes the loot table uses.

Both numbers are recorded in code: `BREAK_CHANCE = 0.15` is the current wiki value, `BREAK_CHANCE_2024 = 0.20` is the
rule this 2024 cache shipped with (the default changed on 9 March 2026, `Arrows` update history). The 15 % wiki value
is the one in force. The Ava's level-50 passive needs Animal Magnetism quest state this server does not model, so only
a worn device collects — stated as an approximation.

## 8. Ranged armour — A24 mostly fixed

Requirements were already correct (the audit checked all 105 rows against the wiki `{{Armour tile}}` values and found
no difference). What changed is that the armour now *does* something retail: `Native950MeleeGear.summarise(player,
CLASS_RANGED)` reads param 2870 as the armour rating and param 643 as the ranged damage bonus (Robin Hood hat 10.0,
Armadyl chestplate 26.2, Sirenic hauberk 33.7, Ava's attractor/accumulator/alerter 11.2/18.7/26.2), and applies the
wrong-class penalty from the ranged point of view. The equipped ammunition's own param 643 is deliberately excluded
from that sum — it is added separately under the weapon-tier cap.

One melee-branch bug was fixed in passing: `Native950MeleeGear.lifePoints` treated "power armour" as "param 641 > 0",
which is the melee damage bonus only, so ranged power armour (Armadyl, Pernix, Sirenic, Masterwork ranged — param 643)
was being given a tank life-point bonus it does not have. It now reads 641 and 643.

*Verify stage, whole-cache scan.* The fix is right and is complete for Melee and Ranged: of 22,085 equipable rows,
3,441 carry 641 and 1,725 carry 643, and **no melee-class row (param 2821 = 1) has 641 = 0 with 643 > 0**, so no
melee piece changes value — Bandos chestplate still 0, Karil's top still 1,050, green dragonhide body still 600,
Armadyl chestplate and Sirenic hauberk now 0 as they should be.

The report previously justified stopping there with "no equipable row carries param 645, so there is no third
parameter to read". The scan confirms param 645 is indeed absent everywhere, but the conclusion was wrong: the third
damage parameter exists and is **param 965** (925 equipable rows; Virtus robe top 300 and Tectonic robe top 337,
matching Pernix 643 = 300 and Sirenic 643 = 337). Twenty magic-class rows carry a 965 damage bonus with no explicit
param 1326 and therefore still receive a tank life-point bonus they should not have (Farseer helm 400, the Skeletal
and Lunar sets, Healer hat 500). That is magic power armour, outside this skill, so it is **flagged, not fixed**: the
Magic branch owns `lifePoints` at merge and should add `|| getCSOpcode(965, 0) > 0` on its own wiki evidence. Barrows
sets are unaffected either way — Ahrim's robe top and Karil's top carry no damage parameter at all because they are
tank armour, and both correctly keep their 1,050 life points.

Still approximated: the **NPC-versus-player** roll keeps the classic `Rs2CombatFormula` against the summed 2009scape
crush defence, unchanged from the second pass and identical to what melee left. That is a shared-loop decision, not a
Ranged one.

## 9. Persistence

**Changed: yes, but within the melee branch's existing version-5 byte — no new bytes.**

`Native950SkillProgress` version 5 already appends one byte at the end of `encode()` holding the combat settings
(bit 0 Attack XP, bit 1 Strength XP, bit 2 Defence XP, bit 3 auto-retaliate). This pass uses two spare bits of that
same byte:

* **bit 4 (16)** Ranged experience selected
* **bit 5 (32)** Ranged-Defence experience selected

`Native950CombatSettings.validate` keeps only the six known bits and never lets either class's selection become empty
(`Settings`, 18 July 2016: the last selected skill cannot be cleared), so a version-5 save written before these bits
existed decodes as "both Ranged entries selected", which is retail's default, and versions 1-4 still decode to the
full default. No new field, no new byte, no layout change for the merge step. `;;nxt combatxp ranged|rangeddefence`
sets them; a selection that names only one class leaves the other class's entries alone.

## 10. Routing and dev commands

* NPC right-click **Attack** routes through the existing `Native950Interactions.WORLD_COMBAT.attack ->
  Native950MeleeCombat.attack`; no new router entry was needed, because the ranged loadout is resolved inside
  `Native950MeleeCombat.loadout(player)` (one added branch: melee, then ranged, then the generic profile).
* `;;nxt ranged` (new, one added `case` plus the help string in `Native950DevelopmentCommands`) supplies the wiki's
  free-to-play kit — Shortbow 841 + 100 bronze arrows 882, Chargebow 19830, Bronze crossbow 9174 + Off-hand bronze
  crossbow 25881 + 100 bronze bolts 877, 50 bronze darts 806 + 50 off-hand bronze darts 25909 — through the ordinary
  `Native950Skilling` inventory transaction and moves the player to the Lumbridge cow and chicken field (3253, 3266, 0)
  that `Free-to-play Ranged training` names. `;;item`, `;;npc`, `;;obj`, `;;nxt combat` and `;;nxt level 4 <level>`
  are unchanged.

## 11. Files

New, Ranged-owned:

```
game/com/rs/game/player/client/Native950RangedAssets.java        tables, rules and SHA-256 pins
game/com/rs/game/player/client/Native950RangedWeapons.java       generic weapon resolver + verifyCacheBindings
game/com/rs/game/player/client/Native950RangedAmmunition.java    ammunition resolver and compatibility
game/com/rs/game/player/client/Native950RangedFormulas.java      pure arithmetic (cap, splash, break, dual range)
game/com/rs/game/player/client/Native950RangedLoadout.java       per-swing contract, cost refusal and firing
game/com/rs/game/player/client/Native950RangedShots.java         recovery policy and the ground drop
game/com/rs/game/player/client/Native950RangedTraining.java      ;;nxt ranged kit and field
game/com/rs/game/player/client/Native950RangedAcceptance.java    acceptance program
tests/modern947/Native950RangedFormulasTest.java                 JUnit for the pure logic
tools/RangedFourthPassProbe.java                                 the table/pin generator
resources/native950/ranged-weapons-950.tsv
resources/native950/ranged-ammunition-950.tsv
resources/native950/ranged-ammunition-rules-950.tsv
resources/native950/ranged-fourthpass-950.properties
reports/ranged.md
```

Shared files, minimal local edits only:

| File | Edit |
| --- | --- |
| `Native950MeleeCombat.java` | `Loadout` gains a `ranged` field, a `style()` and a `costRefusal()`; `loadout()` gains one ranged branch; `playerReach` gains one ranged branch; the attack branch fires/consumes through the ranged loadout, credits the on-kill ledger per style and calls the chinchompa explosion; the off-hand branch handles a ranged off-hand; the damage ledger is keyed by style; one new `explode()` helper and one `groundTile()` helper. |
| `Native950CombatExperience.java` | `awardMeleeKill` delegates to a new `awardKill(..., style)` that serves Melee and Ranged; `award` no longer pays per hit for Ranged. |
| `Native950CombatSettings.java` | Two new bits (Ranged, Ranged-Defence) in the existing byte, with validation, snapshot, restore, `select` and `describe`. |
| `Native950MeleeGear.java` | New `summarise(player, attackClass)` overload (damage param 641/643, ammunition slot excluded for Ranged, combat-triangle wrong-class penalty); `lifePoints` reads param 643 as well as 641. |
| `Native950DevelopmentCommands.java` | One added `case "ranged":` and `ranged` added to the help string. |
| `com/rs/tools/modern/Native950CachePreflight.java` | One added `verifyCacheBindings()` call and the PASS line text. |
| `Native950CombatStylesAcceptance.java` | Repaired: the ammunition-exhaustion fixture now drives the production loadout and asserts no per-hit ranged reward; the final-throw XP check asserts "nothing per hit, paid on the kill". |
| `Native950MeleeFourthPassAcceptance.java`, `tests/modern947/Native950MeleeFormulasTest.java` | Repaired: the three assertions on the exact combat-settings bit values now account for bits 4 and 5. |

`bash temp/skills4/check-eol.sh ranged` prints `0 normalised file(s) found`; one accidental LF rewrite of
`Native950MeleeCombat.java` was repaired in commit `19711a6` before any further work.

## 12. Commands and results

```
git -C wt/ranged merge --no-ff skill/melee                -> aa5c299, no conflicts
s4_compile ranged                                         -> exit 0, no output (repeated before every commit)
s4_probe ranged tools/RangedFourthPassProbe.java RangedFourthPassProbe <outDir>
                                                          -> weapons=795 ammunition=246 structs=10 sequences=9 pins=1063
s4_run ranged com.rs.game.player.client.Native950RangedAcceptance
                                                          -> PASS ranged fourth pass: 189 actual-cache checks
                                                             (183 at the implement stage; the verify stage added four
                                                             bolt-rack / hand-cannon-shot break assertions and two
                                                             chinchompa splash-victim retirement assertions)
s4_run ranged com.rs.game.player.client.Native950CombatStylesAcceptance
                                                          -> PASS basic combat styles: 69 actual-cache checks
s4_run ranged com.rs.game.player.client.Native950MeleeFourthPassAcceptance
                                                          -> PASS melee fourth pass: 144 actual-cache checks
s4_run ranged com.rs.game.player.client.Native950SlayerAcceptance        -> exit 0 PASS
s4_run ranged com.rs.game.player.client.Native950RewardsAcceptance       -> exit 0 PASS
s4_run ranged com.rs.game.player.client.Native950EquipmentAcceptance     -> exit 0 PASS
s4_run ranged com.rs.game.player.client.Native950CosmeticEquipmentAcceptance -> exit 0 PASS
s4_run ranged com.rs.game.player.client.Native950BeastsAcceptance        -> exit 0 PASS
s4_run ranged com.rs.game.player.client.Native950DungeoneeringAcceptance -> exit 0 PASS
s4_run ranged com.rs.tools.modern.Native950CachePreflight                -> exit 0 PASS
s4_test ranged Native950RangedFormulasTest Native950CombatStylesTest Native950CombatExperienceTest
               Native950MeleeFormulasTest Native950MeleeCombatTest       -> OK (67 tests)
s4_test ranged <the five above> Native950CombatSecondPassTest
               Native950MeleeSafetyTest                   (verify)   -> OK (81 tests)
bash temp/skills4/check-eol.sh ranged                     -> 0 normalised file(s) found
all 49 Native950*Acceptance programs                      -> 42 exit 0; the 7 failures are exactly the
                                                             known-stale toolbelt programs the brief lists
                                                             (Crafting routing "Needle/leather menu and first
                                                             thread reel", FishingCooking "Fishing started
                                                             without tool", Mining "No-pickaxe rock yielded
                                                             ore", Production "Make5 must stop after three
                                                             logs", ProductionSecondPass "Make-all stringing",
                                                             Skilling "No-tool tree yielded a log", Smithing
                                                             "Missing hammer accepted"). Ranged owns none of
                                                             them, so none was repaired here.
```

`Native950InventionRoutingAcceptance` failed once in the first sweep on "Encrypted Restore menu/quantity failed" and
passed on three consecutive re-runs; its Archaeology restoration step is randomised and the failure is unrelated to
this branch (it touches no combat code).

The acceptance program's 183 checks cover: the weapon table and 17 spot rows; the refusals (stat-less rows, melee
weapons, armour, ammunition, poisoned variants, bound rows that must still work); the ammunition table and the 96 x
tier damage rule; 34 weapon/ammunition compatibility pairs in both directions; chargebows with an empty, a compatible
and an incompatible ammunition slot plus all ten wiki chargebows; the weakness code mapping and the `H = Aff x a / d`
formula against a real creature; loadout damage and the ammunition cap; arrows not affecting accuracy; the ranged
wrong-class penalty and the ranged equipment damage bonus; Ranged/Agility/Firemaking weapon gates and the ammunition's
own gate; the attack rates 4/5/6/12; attack ranges including the dual-wield minimum; dual wielding with a bolt count
and a thrown-stack drain; the recovery policy pure and in the loop, with and without an Ava's device; the chinchompa
explosion, its damage window, its single consumption and its level gate; the on-kill experience split and selection;
and the `;;nxt ranged` kit.

## 13. Remaining gaps, deferred items and approximations

**Deferred (audit items not built):**

* **B9 hand cannon explosion.** Not implemented; the hand cannon never explodes and is never destroyed. The exact wiki
  rule is recorded here for a later pass (`Hand cannon`, Explode chance): on an auto-attack there is a 1/5 chance to
  attempt, and the cannon explodes when `stat_random(Firemaking, 242, 254)` fails, where
  `stat_random(level, low, high) = (low + floor((high-low) x (level-1) / 98)) / 255.0001`
  (`Skilling success chance`). At Firemaking 61 that is 249/255.0001 = 97.65 % success, i.e. 0.47 % explosion per
  auto-attack. It also damages the player. The audit rated this low and explicitly allowed either choice; it was
  deferred because destroying the wielded weapon mid-swing is a shared-loop behaviour that deserves its own pass.
* **Magic and Necromancy experience** still pay per hit. Only Melee (melee branch) and Ranged (this branch) are on the
  wiki on-kill rule. This must be finished when those branches land; `awardKill` already takes a style and refuses
  anything but Melee and Ranged, so nothing is silently half-converted.

  **Verify-stage cross-branch check against `skill/necromancy` (`50f1099`).** That branch merged the same melee tip
  (`4bb061e`) and then built a *parallel* on-kill ledger for Necromancy instead of generalising melee's: a second
  `Fighter.necromancyDamage` map with `creditNecromancy(...)`, a second `Rewards.necromancyKill(...)`, a second
  `Native950CombatExperience.awardNecromancyKill(...)`, and its own edit of `award(...)`. This branch instead
  generalised the single ledger (`Fighter.creditedDamage` is `Map<Player,int[4]>` keyed by style, one
  `Rewards.kill(..., style)`, one `awardKill(..., style)`). The two designs **cannot be taken side by side verbatim**,
  but they also cannot merge silently: every hunk collides textually (the `Fighter` field and `credit`, the
  `if(actual>0){...}` dispatch in `afterMovement`, the ledger loop in `npcDied`, the `Rewards` interface line and the
  body of `award`), so git conflicts and a human resolves. What the resolution must do, exactly:

  1. Keep this branch's **single per-style ledger** (`creditedDamage` / `credit(player,style,damage)` /
     `Rewards.kill(...,style)`) and drop `necromancyDamage`, `creditNecromancy` and `Rewards.necromancyKill`.
  2. In `afterMovement`, widen the `onKill` predicate to `MELEE || RANGED || NECROMANCY` so a Necromancy hit is
     credited to the ledger instead of falling through to `rewards.hit(...)`. Leaving it out pays Necromancy nothing;
     leaving `rewards.hit(...)` reachable for a style that is also credited pays it twice.
  3. In `npcDied`, keep only this branch's per-style loop.
  4. Widen `Native950CombatExperience.awardKill` to accept `NECROMANCY` and route it to the Necromancy rule (whole
     pool to Necromancy 28, Constitution `floor(pool x 3.3)/10`, **no** selection split, since that branch documents
     the Necromancy/Defence selection interface as unbound). Keep `awardNecromancyKill` as a thin delegate so the
     necromancy branch's own tests still compile.
  5. Reduce `award(...)` to "only Magic still pays per hit": `if (style != Native950CombatStyles.MAGIC) return;`
     followed by the existing `giveXp(target, damage/2.5, damage/7.5)`. Both branches' versions of this method are
     one-sided (each excludes its own style and lets the other's through), so taking either one unchanged would
     regress the other style to the old per-hit rate — not a double payment, but the wrong number.
  6. `conjureStrike(owner, target, damage)` from the necromancy branch calls `npcDied(fighter, owner)`, which is
     signature-compatible with this branch's `npcDied(Fighter, Player)`; no change needed there. Conjure damage must
     stay out of the ledger, exactly as that branch documents.

  After that resolution every style pays exactly once: Melee, Ranged and Necromancy through the one ledger on the
  kill, Magic through `award` per hit.

  A read-only `git merge-tree skill/ranged skill/necromancy` confirms the collision set — conflicts in
  `Native950CombatExperience`, `Native950MeleeCombat`, `Native950MeleeGear` and `Native950DevelopmentCommands`, and
  clean auto-merges everywhere else (including `Native950CombatStylesAcceptance` and `Native950CachePreflight`). The
  `Native950MeleeGear` conflict is purely additive and needs no judgement: this branch widened `lifePoints` to
  `641 > 0 || 643 > 0`, that branch added `8897 == 1 && 8881 > 0` and `|| 8897 == 1` in the armour-class test; keep
  all of them. `Native950DevelopmentCommands` is two new `case` labels and two edits of the same help string.

**Out of reach, unchanged from the audit's section C:** rendered projectiles and hit delay (damage lands on the swing
tick); abilities, adrenaline and special attacks (Twin fang, Aimed Shot, Deadshot, Decimation "Locate"); enchanted-bolt,
bane, black stone, splintering and Elder God arrow effects; the deathtouched dart; equipment degradation and charges
(crystal, Zaryte, Seren, Noxious, chakrams, glaives, Sunspear, Karil's, Royal crossbow are all accepted
and never degrade; the Gravite knife is refused outright, see §3.3); the Ava's level-50 passive, the Tirannwn quiver and the bolt pouch (quest state and unbound
interfaces); the Dwarf multicannon; the Ranging Guild competition and other minigames; Dungeoneering-only weapons
inside Daemonheim; and the retail Combat XP settings interface, which is not bound on this client (`;;nxt combatxp`
stands in for it).

**Local approximations, stated plainly:**

1. Auto-attack damage uses retail **Legacy Combat Mode** (33 %-230 % of loadout damage scaled by hit chance), because
   this server has no ability bar. The EoC window (20 %-100 %) is implemented alongside it and selected by one flag.
2. The **NPC-versus-player** roll still uses the classic `Rs2CombatFormula` against the summed 2009scape crush defence.
   The player's own armour rating (param 2870) is computed and exposed by `Native950RangedLoadout.armourRating()` but
   the incoming roll does not use it yet — a shared-loop item, identical to melee.
3. **Ammunition break chance** is the current wiki 15 %; the 2024 rule this cache shipped with was 20 %. Both are
   named constants.
4. **Ava's devices** collect only while worn in the back slot; the level-50 quest passive is not modelled.
5. **Dual-wield ammunition** is debited once per shot per hand (see §5). The wiki does not state a shared-debit rule.
6. Chinchompa splash targets are limited to creatures the native loop has already registered as fighters; the wiki's
   "any nearby monster" would need the full NPC registry.
7. `Bow dummy 55744`, `Crossbow dummy 55747/55749/55751` and the seasonal launchers carry complete combat parameters in
   the cache and are therefore admitted as ordinary weapons. They are not training content; leaving them in costs
   nothing and keeps the resolver generic.
