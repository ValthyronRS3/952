# TOP50 #4 Potions - audit (stream `potions`, 20 September 2026)

Baseline e92f813. Audit row #4: "Drink" routes to `Pots` with exact-item/controller/metadata guards;
the 286 `Pots` definitions were never verified value by value. This audit compares every family the
fourth-pass Herblore table can brew (`resources/native950/herblore-doses-950.tsv`, 224 dose ladders
derived by exact name from `dumps/items.txt`) and every id `Native950Potions` admits (394) against the
RS3 wiki. Engine scales: life points are RS3/10 (`getMaxHitpoints()` = level x 10, so a wiki "1,000
life points" is 100 here); prayer points are 1:1 (max = Prayer level x 10); Summoning points are the
skill level (RS3 points / 10); run energy 0-100; native adrenaline is `Native950Abilities` 0..1000
(tenths of a percent).

Sources (raw wikitext cached under `temp/top50/wiki/potions/`): `Potions`, `Temporary skill boost`,
`Overload`, `Prayer renewal`, `Antifire`, `Super antifire`, `Extended super antifire`, `Antipoison`,
`Super antipoison`, `Antipoison+`, `Antipoison++`, `Sanfew serum`, `Saradomin brew`, `Super Saradomin
brew`, `Zamorak brew`, `Super Zamorak brew`, `Restore potion`, `Super restore`, `Prayer potion`,
`Super prayer`, `Extreme prayer`, `Energy potion`, `Super energy`, `Summoning potion`, `Summoning
renewal`, `Adrenaline potion`, `Super adrenaline potion`, `Adrenaline renewal potion`,
`Replenishment potion`, `Enhanced replenishment potion`, `Guthix rest`, `Super Guthix rest`, `Magic
essence`, `Stamina potion`, `Combat potion`, every `<skill> potion` / `Super <skill>` / `Extreme
<skill>` page, every combination-potion page (Grand/Supreme/Super melee/Super warmaster's/Extreme
brawler's, battlemage's, sharpshooter's, warmaster's/Wyrmfire/Brightfire/Holy, Searing, Elder
overload (+salve), Overload salve, Supreme overload (+salve), Aggroverload, Holy aggroverload,
Spiritual prayer, Perfect plus, Super prayer renewal), `Potion flask`, `Vial`, `Tick manipulation`,
`Module:Prayer restore comparison`, `Template:Extreme Skilling Potion Boost Table`.

Conventions the wiki states and this audit applies everywhere:
- Boosts are `floor(base level x percentage) + flat` on the BASE level (`Temporary skill boost`:
  "The skill boost rounds down"; every `Combat Potion Boost Table` is indexed by base level).
- "Temporary boosts do not stack ... only the higher boost counts" (same page).
- Boosts decay one level per minute; drained levels recover one per minute; Rapid Restore doubles
  the recovery; overload variants resist decay by reapplying every 15 s.
- Drinking: "Food and potions can normally be consumed once every 3 ticks" (`Tick manipulation`).
- "Untradeable potions no longer have a Herblore level requirement to drink" (`Potions`, 22 July 2014).
- `Vial`: drinking all doses "obtain[s] an empty vial". `Potion flask`: "automatically destroyed once
  emptied". Combination potions live in crystal flasks that break the same way.
- `Potions` update history, 13 November 2023: "Persistent potion effects (e.g. overloads) no longer
  clear on death." The 950 cache is 2024-era, so this applies.
- `Prayer renewal`: "The effect timer depletes while logged out." - timed effects are real-time and
  survive relogin with the elapsed time deducted.

## 1. Existing `Pots` families that Herblore brews - wiki vs current

Verdict key: OK = matches; FIX = wrong value corrected in this pass; NOTE = deviation kept and stated.

| Family (Pots enum) | Wiki effect | Current `Pots` | Verdict |
| --- | --- | --- | --- |
| Attack/Strength/Defence/Ranging/Magic (+flasks) | 8% + 1 | 8% + 1 (corrected earlier) | OK, but re-sip while more boosted lowered the level (`min(current,base)+boost`); FIX to "higher boost counts" |
| Necromancy potion | 8% + 1 | not in Pots | ADD |
| Combat potion (+flask) | 8% + 1 to Attack and Strength | 4 + 10% | FIX |
| Super attack/strength/defence/ranging/magic (+flasks) | 12% + 2 | 5 + 15% (A/S/D), 4 + 10% (Ranged), flat +12 (Magic) | FIX |
| Super necromancy | 12% + 2 | not in Pots | ADD |
| Extreme attack/strength/defence/ranging/magic (+flasks) | 15% + 3 | 5 + 22% (A/S/D), 4 + floor(level/5.2) (Ranged), flat +19 (Magic) | FIX |
| Extreme necromancy | 15% + 3 | not in Pots | ADD |
| Grand attack/strength/defence/ranging/magic (crystal) | 14% + 2 | 5 + 20% | FIX |
| Supreme attack/strength/defence/ranging/magic (crystal) | 16% + 4 | 7 + 22%, flat +23 (Magic) | FIX |
| Super melee | 12% + 2 to A/S/D | 5 + 18% | FIX |
| Super warmaster's | 12% + 2 to A/S/D/Magic/Ranged (NOT Necromancy: "Extreme warmaster's potion" states the series "was also not updated to boost the Necromancy skill" - corrected by the verification pass, this row originally read "and Necromancy") | `(int)(level*1.12)+2` and the skill list is A,S,D,Magic,D (Defence twice, no Ranged) | FIX |
| Extreme brawler's / battlemage's / sharpshooter's / warmaster's | 15% + 3 (warmaster: the five combat skills, NOT Necromancy - corrected by the verification pass, this row originally read "incl. Necromancy") | 5 + 22%; Magic flat +9 | FIX |
| Overload (+flask) | 15% + 3 to A/S/D/R/M/Necromancy for 6 min, reapplied every 15 s; no drink damage post-EoC ("holdover"); warning ~15 s before "The effects of overload are about to wear off." then "...have worn off, and you feel normal again."; survives death | 5 + 22% (A/S/D), 5 + 15% (Magic), 4 + floor(level/5.2) (Ranged), no Necromancy; 5 x 100 damage on drink, "> 500 life points" gate, heals 500 on expiry, warning at 30 s, cleared on death | FIX (formula, Necromancy, damage, heal, warning, death) |
| Supreme overload | 16% + 4, same mechanics | 7 + 22% (A/S/D), 5 + 10-20% Magic, 6 + floor(level/5.2) Ranged | FIX |
| Holy overload | overload + prayer renewal | overload numbers as above + instant 30% prayer (not on the wiki) + renewal 1 pt/tick | FIX |
| Searing overload | overload + super antifire 6 min | overload numbers as above; antifire 6 min OK | FIX (overload part) |
| Overload salve | overload + super prayer renewal (instant 2.5L+70, 4.7L+130.5 over 6 min) + super antifire + antipoison 6 min (the recipe's super antipoison; the 5 min 46 s in this row was the 910 server's own number and is not on the wiki - corrected by the verification pass) | overload numbers; 30% instant prayer; renewal 1/tick; antifire OK; poison immunity 6 min | FIX |
| Supreme overload salve | 16% + 4 + prayer instant 3.5L+70 and 4.7L+130.5 over 6 min + super antifire + antipoison 6 min (see the row above) | supreme numbers; 30% instant; renewal 1/tick for 600 ticks; poison 6 min | FIX |
| Elder overload / Elder overload salve | 17% + 5 (salve adds the supreme-salve extras) | not in Pots | ADD |
| Aggroverload / Holy aggroverload | overload (+renewal) + aggression 6 min | not in Pots | ADD |
| Saradomin brew (+flask) | heals 1,000 LP (100 here), may overheal 1,000 above max; Defence +4% + 1; Attack/Strength/Magic/Ranged/Necromancy -(4% + 1) | heals 15% + 20 with 15% overheal; Defence +25%; others x0.90; no Necromancy | FIX |
| Super Saradomin brew (+flask) | heals 1,300 (130 here) with 1,300 overheal; Defence +6% + 1; others -(4% + 1) | 20.5% + 30 heal; Defence +30%; others x0.90 | FIX |
| Zamorak brew (+flask) | Attack/Strength +8% + 1; Defence -(8% + 1); remaining LP -12%; prayer +0.8L + 20; cannot kill | A/S/D OK; LP drain uses MAX life points and can kill (sendDeath); no prayer restore | FIX |
| Super Zamorak brew (+flask) | A/S/R/M/Necromancy +12% + 2; Defence -(8% + 2); LP -(20 + 8% of max) (2 + 8% here); no prayer | boosts OK but no Necromancy; Defence -(12% + 2); LP -10% max and can kill | FIX |
| Restore potion (+flask) | restores Attack/Strength/Defence/Constitution/Ranged/Magic/Necromancy by 30% + 10 up to base | 33%, no flat, wrong skill list (Attack, Strength, Magic, Ranged, PRAYER level) | FIX |
| Super restore (+flask) | all skills 25% + 8 up to base; prayer 2.5L + 80; Summoning 25% + 8 | 33% no flat on 20 skills; prayer 3.3L | FIX |
| Sanfew serum (+flask) | super restore + antipoison (3 min); prayer 3L + 40 | 33% no flat; prayer 3.3L; poison 3 min OK | FIX |
| Prayer potion (+flask) | 2.5L + 70 | 2.5L + 70 | OK |
| Super prayer (+flask) | 3.5L + 70 | 3.43L + 70 | FIX |
| Extreme prayer | 5L + 70 | not in Pots | ADD |
| Prayer renewal (+flask) | 4.3L + 120 points spread over 6 min (545 at 99; the `Potions` table's "4 x level + 120" disagrees with the comparison module the page itself renders; the module value is used); re-sip refreshes the timer; timer depletes while logged out | flat 1 point per tick for 601 ticks (601 points at any level) | FIX |
| Super prayer renewal | 2.5L + 70 instant + 4.7L + 130.5 over 6 min | 30% instant + 1/tick | FIX |
| Brightfire | prayer renewal + super antifire 6 min | 30% instant + 1/tick + antifire OK | FIX (renewal part) |
| Summoning potion (+flask) | 70 + 25% of max points (7 + 25% levels here) and 15 special move points | OK | OK |
| Energy / Super energy (+flasks) | +20% / +40% run energy | OK | OK |
| Agility / Fishing (+flasks) | +3 | +3 | OK |
| Antipoison (+flask) | cures, immunity 3 min | 86 s; "extended from 1 to 3" perk text | FIX (180 s) |
| Super antipoison (+flask) | 6 min | 346 s | FIX (360 s) |
| Antipoison+ (+flask) | 9 min | 518 s | FIX (540 s) |
| Antipoison++ (+flask) | 12 min | 720 s | OK; but every antipoison overwrote a longer active immunity ("Can no longer apply a weaker anti-poison effect if a stronger effect is already active", 12 Dec 2016) - FIX |
| Antifire (+flask) | partial resistance 6 min; warning "Your resistance to dragonfire is about to run out." ~15 s before, "has run out." at expiry | 360 s OK; warning task fires at 300 s / 360 s ("about to run out" a full minute early); text non-retail; message says "5 mins" | FIX (messages) |
| Super antifire (+flask), Wyrmfire | full immunity 6 min | 360 s OK; same warning defect | FIX (messages) |
| Extended super antifire | 12 min | not in Pots | ADD |
| Adrenaline potion (`RECOVER_SPECIAL`, +flask) | +25% adrenaline, once every 120 s, refused at full adrenaline | 25% of the LEGACY special-attack bar (not native adrenaline), 60 s cooldown | FIX |
| Replenishment | adrenaline 25% + super restore; shares the 120 s cooldown | restore/prayer OK; 60 s cooldown; legacy special bar | FIX |
| Aggression potion (+flask) | 6 min | 601 ticks | OK |
| Juju / perfect juju families | CORRECTION (implementation pass): `reports/herblore.md` 3.3 lists the juju and perfect juju potions among the brewed rows, so they are in scope; their effects are the legacy `JujuPotionManager` timers, which a native player did not even have (NPE, see the implementation report 4.2); the last dose returns the juju vial 19996 ("Juju vial": "made by drinking or emptying juju potions"), not the TSV's 229; the four juju flasks (wiki "Scentless flask" and siblings) were absent | juju vials admitted, effects legacy, flasks absent | FIX (hydrate manager, add flasks) |
| Beer / wine / Dungeoneering potions | not Herblore-brewed | - | out of scope |

## 2. Brewable families absent from `Pots` (394 admitted ids do not cover them)

| Family (vial + flask ids from the dose TSV, names verified in `dumps/items.txt`) | Wiki effect | Decision |
| --- | --- | --- |
| Necromancy / Super necromancy / Extreme necromancy | 8%+1 / 12%+2 / 15%+3 | ADD |
| Hunter / Super hunter / Extreme hunter | +3 / +5 / XP ladder, see the divination row | ADD |
| Crafting, Fletching, Archaeology | +3 | ADD |
| Cooking / Super cooking | +3 / +5 | ADD |
| Mining / Super mining, Woodcutting / Super woodcutting, Super fishing | +3 / +5 | ADD |
| Divination / Super divination / Extreme divination | +3 / +5 / XP ladder (+1 per 150,000 total XP to +17; the "15%+3" originally written in this and the three rows below is not the wiki value - corrected by the verification pass) | ADD |
| Invention / Super invention / Extreme invention | +3 / +5 / XP ladder, see the divination row | ADD |
| Runecrafting / Super runecrafting / Extreme runecrafting | +3 / +5 / XP ladder, see the divination row | ADD |
| Magic essence | Magic 8% + 1 | ADD |
| Extended super antifire | 12 min immunity | ADD |
| Extreme prayer | 5L + 70 | ADD |
| Super adrenaline | +30% adrenaline, 120 s | ADD |
| Adrenaline renewal | +4% per tick for 10 ticks (40%), triggers the 120 s cooldown, refused at full | ADD (10-tick task) |
| Enhanced replenishment | super restore + 30% adrenaline, 120 s cooldown | ADD |
| Spiritual prayer | prayer potion + summoning potion | ADD |
| Guthix rest / Super Guthix rest | cure poison, ~30 s immunity, heal 500/650 (50/65 here) with the same overheal at full health, +5% run energy (rest only); super has a 30 s cooldown | ADD |
| Elder overload / Elder overload salve | 17% + 5 (+ salve extras) | ADD |
| Aggroverload / Holy aggroverload | overload + aggression (+ renewal) | ADD |
| Stamina | Agility +6 and run energy restored to 100% every 3 s for 6 min | DEFER: needs a new persisted per-player timer driving run energy; not modelled |
| Summoning renewal | 545 Summoning points and 60 special-move points over 6 min at level 99 (formula not stated per level) | DEFER: per-level formula unstated; timer not modelled |
| Extreme cooking | +1 per 150,000 Cooking XP (max +17) reapplied every 15 s for 6 min | DEFER: overload-style reapply timer for a non-combat stat; not modelled |
| Harvest, Charming, Camouflage, Spirit attraction, Perfect plus | farming mega-produce, charm drops, minimap dot, spirit collection, Daemonheim-only | OUT OF REACH: no native system to attach the effect to; not admitted (an inert Drink would consume without effect) |
| Weapon poison (+, ++, +++) | weapon poison | OUT OF SCOPE (#22 blocked) |
| Guthix balance | used ON vampyres, not a drink effect | OUT OF SCOPE |

## 3. Containers, doses, delay, level requirements

| Mechanic | Wiki | Current | Verdict |
| --- | --- | --- | --- |
| Vial dose chain 4->3->2->1->empty vial 229 | yes | yes (corrected earlier) | OK, extended to every added family |
| Potion flask 6..1 then destroyed | yes | `deleteItem` on the last dose | OK, now tested |
| Crystal (combination) flask 6..1 then destroyed | yes | same path | OK, now tested |
| One dose per click, exact 950 ids | - | `Pots.pot` re-reads the slot and steps `getIdForDoses` | OK |
| Drink delay | 3 ticks | `addPotDelay(1075)` = 2 ticks | FIX (1,500 ms wall-clock gate: tick 2 at 1,200 ms refused, tick 3 at 1,800 ms accepted) |
| Level requirement to drink | none | none | OK |
| Replayed input | - | second click inside the delay refused | tested |

## 4. Timers, persistence, death

| Effect | Wiki | Current | Plan |
| --- | --- | --- | --- |
| Overload family | 6 min, reapply 15 s, survives death, real-time timer | ticks in `Player.overloadDelay`/`supremeOverloadDelay`; cleared by `reset()` on death and by the tick's `isDead()`; not saved | persist as an absolute expiry + tier in feature tag **17**; native death keeps the effect |
| Prayer renewal | 6 min, timer depletes while logged out, no points while logged out | ticks in `prayerRenewalDelay`; cleared on death; not saved | persist expiry + dose total in tag 17 |
| Antifire / super antifire / antipoison | 6/6/3..12 min | wall-clock fields `fireImmune`, `superAntiFire`, `poisonImmune`; zeroed by `reset()` on death; not saved | persist the absolute expiries in tag 17 |
| Adrenaline potion cooldown | 120 s debuff | temporary attribute | persist expiry in tag 17 |
| Aggression | pauses on forced logout | ticks | not persisted (wiki says the timer pauses; left transient, stated) |

Feature tag 17 is the next free tag (1-16 allocated). The record is one bounded 54-byte block:
version, overload expiry + tier, renewal expiry + total, antifire, super antifire, poison immunity,
adrenaline cooldown (all absolute epoch milliseconds, 0 = none). Unknown or malformed bytes drop only
this field. This is stated so merges can renumber.

## 5. Combat integration

- `Native950MeleeCombat` reads `getSkills().getLevel(...)` for Strength and `Native950CombatPrayer.level`
  (which starts from `getLevel`) for Attack and Defence, so boosted and drained levels are what native
  combat uses. Prayer/ability requirements use `getLevelForXp` (correct: a boost does not unlock).
- Decay: `World.addRestoreSkillsTask` steps every boosted stat down and every drained stat up one level
  per 100 ticks (60 s), doubled by Rapid Restore, skipping Summoning and Invention - this is the wiki's
  decay/recovery rule. Overload re-boosts every 25 ticks restore the boost.
- Dragonfire: only legacy 910 NPC combat scripts (`KingBlackDragonCombat`, `DragonstoneDragonCombat`,
  `Combat.getProtectMessage`) read the antifire fields. No native dragonfire source exists in this
  tree, so antifire is proven at state level (`Combat.getProtectMessage`) only.
- Prayer renewal feeds `Prayer.restorePrayer`, which is the prayer-point store the native prayer book
  drains (`Native950PrayerBook` -> `Prayer`).
- Adrenaline is `Native950Abilities` state for native players; the legacy `CombatDefinitions` special
  bar `RECOVER_SPECIAL` fed is not what native abilities read - hence the FIX above.

## 6. Defects summary (priority order)

1. Overload family formulas, Necromancy omission, drink damage/gate, death clearing (proven runtime gaps).
2. Super/extreme/grand/supreme/combination boost formulas; brews; restores; prayer restores; renewal.
3. Antipoison durations and the weaker-overwrites-stronger bug; antifire warning cadence.
4. Adrenaline potions bound to the legacy special bar, 60 s cooldown.
5. Drink delay 2 ticks instead of 3.
6. Timed effects lost on relogin (no save field) and on death.
7. 35 brewable families with no Drink effect at all.

## 7. Out of reach / deferred (see section 2)

Stamina, Summoning renewal and Extreme cooking need new timed per-player effects that no native system
drives yet; Harvest, Charming, Camouflage, Spirit attraction and Perfect plus need systems (farming
produce mutation, charm drops, minimap dot, spirits, Daemonheim) that are not native; weapon poison is
#22. None of these are admitted, so the Drink option refuses instead of consuming a dose for nothing.
