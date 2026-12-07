# Melee combat (Attack 0, Strength 2, Defence 1, Constitution 3) — fourth skill pass, revision 950

Implementation report for the audit in `reports/melee-audit.md`. Paths are relative to the worktree
(`temp/skills4/wt/melee`). Engine damage/health units are one tenth of displayed RS3 life points
throughout ("engine HP"); the client multiplies by ten.

## 0. Sources

### Wiki (RS3, `https://runescape.wiki`), cached under `temp/skills4/wiki/melee/`

| Page (revision) | Used for |
| --- | --- |
| `Hit chance` | `H = Aff × a / d` capped at 100 %, `f(x) = x³/1250 + 4x + 40` (rounded down), weapon tier bonus `2.5 f(t)`, armour rating `armour + f(Defence)`, the 1.5×/0.8× wrong-class equipment penalty, PvM damage potential (scale by H, miss below 1 %) |
| `Affinity` / `Hit chance` §Monster affinity | 90 specific weakness, 70 weak class, 60 neutral, 50 strong class; necromancy always takes the middle value |
| `Combat Stats` §Formulae | damage = Weapon + Skill bonus + Strength bonus; the nine skill coefficients (2.5/3.125/3.75 main, 1.25/1.5625/1.875 off, 3.75/4.6875/5.625 two-hand) and the H (1/0.5/1.5) and S (1/1.2/1.5) multipliers; hybrid nerf `−(1.5A + 0.8B)` |
| `Equipment tier` | weapon accuracy `t³/500 + 10t + 100`, weapon damage 9.6t/12.25t/14.9t, armour value per slot, tank-armour life points 10t/15t/15t/5t/5t and `35(t−69)` shields |
| `Auto-attack` (oldid 36881722, before the 2 March 2026 removal) | an auto-attack deals 20 %–100 % of that hand's loadout damage (0 %→20 % floor added 4 March 2024) |
| `Legacy Mode` (oldid 36565122) | a Legacy auto-attack hits for at most 230 % of loadout damage and at least 33 % of that maximum |
| `Attack rate` (oldid 36444256) | 4/5/6-tick families; confirmed against cache param 14 |
| `Attack range` | melee range 1 includes the diagonals; halberd-type range 2 |
| `Weapon/Melee weapons` (oldid 36925015), `Off-hand weapons`, `Dual wielding` | weapon families, handedness, the "<Metal> off hand <type>" naming, both hands attack when dual wielding |
| `Experience` §Combat experience — **both the current page and the 1 December 2024 revision 36592652** (`Experience_old_2025.wikitext`) | Constitution is always 25 % of a kill's experience, 75 % is split equally among the selected skills; the current page adds "50 combat experience per 1,000 life points" |
| `Constitution` §Training | Constitution experience = `experience × 0.33`, truncated to the nearest tenth |
| `Attack` §Combat | "Experience is only gained when the player slays an enemy" |
| `Settings` (18 July 2016 patch) | per-skill Attack/Strength/Defence combat XP checkboxes; the last one cannot be cleared |
| `Module:Infobox Monster` (current and the 17 November 2024 revision 36579898) | `standard_hp_to_xp_mod = 20`, i.e. the displayed `experience` of a monster defaults to life points / 20 |
| `Pickaxes`, `Hatchets` | pickaxes hit "the same speed and damage as barehanded"; hatchets are wielded by Attack level |
| December 2024 revisions of `Chicken`, `Cow`, `Goblin`, `Giant rat`, `Man`, `Hill giant`, `Skeleton`, `Minotaur`, `Hobgoblin`, `Giant spider`, `Moss giant`, `Ice warrior`, `Ice giant`, `Rock crab`, `Ghoul`, `Ankou`, `Cyclops`, `Fire giant`, `Hellhound`, `Abyssal demon`, `TzHaar-Xil` (cached as `<Name>_2024.wikitext`) | life points, Defence level, armour and combat experience of every training-guide creature |
| `Abyssal demon` infobox | `aff_weakness 90`, `aff_magic 70`, `aff_melee 60`, `aff_ranged 50` — the key evidence for the affinity slot order |

### Cache probes (read-only `cache/`)

| Probe | Output | Purpose |
| --- | --- | --- |
| `tools/MeleeFourthPassProbe.java` | `resources/native950/melee-weapons-950.tsv`, `melee-armour-950.tsv`, `melee-fourthpass-950.properties` | generates the three shipped data files straight from the cache |
| `temp/skills4/out/melee-probe-src/AffinityProbe.java` | stdout | 11,991 NPC definitions scanned, 4,534 with affinity params, 293 distinct `(26, 2848, 2849..2852)` combinations — proves the affinity slots are role-ordered, not style-ordered |
| `temp/skills4/out/melee-probe-src/ClassProbe.java` | stdout | surveyed the armour-class flags; param 2824 was first read as necromancy armour and is actually the **hybrid** class (§3a.2) |
| `temp/skills4/out/melee-probe-src/GuideNpcProbe.java` | stdout | armour (2865), accuracy (29), max hit (641), weakness (2848) and class (26) of every training-guide creature, used to match each NPC id to its wiki version |
| `temp/skills4/out/melee-probe-src/MeleeProbe.java` (audit stage) | `temp/skills4/out/melee-probe-out/*.tsv` | the original 2,959-row weapon/armour/struct survey |

## 1. What was implemented

### 1.1 New classes

| File | Role |
| --- | --- |
| `game/com/rs/game/player/client/Native950MeleeFormulas.java` | pure RS3 arithmetic: level bonus, weapon accuracy, armour rating, affinity, hit chance with damage potential, loadout damage, the auto-attack window, kill experience, tank life points and the tier inverses. No cache, no engine. |
| `game/com/rs/game/player/client/Native950MeleeWeapons.java` | generic melee weapon recognition from the cache (2,608 base rows) plus `verifyCacheBindings()` |
| `game/com/rs/game/player/client/Native950MeleeGear.java` | armour, strength bonus, prayer bonus, wrong-class penalty, life point bonus and the off-hand weapon over the nineteen worn slots |
| `game/com/rs/game/player/client/Native950MeleeLoadout.java` | one swing's contract: both hands, the gear summary and the boosted levels, with accuracy/hit chance/loadout damage/roll |
| `game/com/rs/game/player/client/Native950MeleeAssets.java` | the shipped TSV tables and the SHA-256 pin store |
| `game/com/rs/game/player/client/Native950MeleeTrainingNpcs.java` | wiki life points and Defence levels for the guide creatures, matched by cache armour |
| `game/com/rs/game/player/client/Native950CombatSettings.java` | the combat-experience selection and auto-retaliate switch as one saved byte |
| `game/com/rs/game/player/client/Native950MeleeFourthPassAcceptance.java` | the new acceptance program (144 checks) |
| `tests/modern947/Native950MeleeFormulasTest.java` | 19 JUnit tests over the pure arithmetic and the save round trip |
| `tools/MeleeFourthPassProbe.java` | the data generator |

### 1.2 Data files (all generated, never hand-typed)

| File | Rows | Notes |
| --- | --- | --- |
| `resources/native950/melee-weapons-950.tsv` | 2,608 | every base melee weapon row the runtime resolver accepts: id, name, hand, struct, speed (14), range (13), accuracy (3267), damage (641), attack type, attack/block sequence, requirements. Cert, lent, bound and shard copies are excluded by construction, which is audit item **A23**: 45405/45409/45413/13765/45841/44846 are lent copies, not base weapons. 6 struct-less and 8 staff-like (struct 2853 = 1) rows are refused. |
| `resources/native950/melee-armour-950.tsv` | 4,110 | every base worn non-weapon row with a combat contribution: slot, combat class (2821/2822/2823/2824), tier (4596), armour (2870), strength (641), life points (1326), prayer (2946) |
| `resources/native950/melee-training-npcs-950.tsv` | 49 | wiki life points, Defence level and armour for 24 creature families |
| `resources/native950/melee-fourthpass-950.properties` | 6,804 | `item.<id>` (2,608 weapons + 4,110 worn rows), `struct.<id>` (17), `sequence.<id>` (19), `npc.<id>` (50) |

`Native950MeleeWeapons.verifyCacheBindings()` and `Native950MeleeTrainingNpcs.verifyCacheBindings()`
check every pin and re-read every row's parameters from the live cache; both run from
`game/com/rs/tools/modern/Native950CachePreflight.java`.

### 1.3 Audit items closed

| Item | What was wrong | What it is now | Evidence |
| --- | --- | --- | --- |
| **A1** | combat pool = `damage/2.5` per hit = 40 XP per 1,000 LP | `LP/20` = 50 XP per 1,000 life points for the whole kill | Experience §Combat experience; `Module:Infobox Monster` `standard_hp_to_xp_mod = 20`; every sampled December-2024 monster page (chicken 250→12.5, cow 1,000→50, rock crab 8,400→420, fire giant 6,700→335, hellhound 3,300→165, abyssal demon 8,500→425) |
| **A2** | Constitution = `damage/7.5` | `⌊experience × 3.3⌋ / 10`, i.e. 25 % of the grand total | Constitution §Training; Experience |
| **A3** | paid per damaging hit | paid once when the creature dies, in proportion to the life points each player removed; a landed hit pays nothing; the ledger is cleared when the creature resets or respawns. Every melee style takes the ledger, including the handful of melee weapons the cache resolver refuses (lent and bound copies, which fall through to the RS2 branch), so their kills still pay | Attack §Combat ("only gained when the player slays an enemy"); Experience |
| **A4/A5/A7** | RS2 roll `(level+11)(bonus+64)` vs `(def+9)(armour/10+64)` | `H = Aff × (⌊f(Attack)⌋ + weapon accuracy − penalty) / (armour + ⌊f(Defence)⌋)`, capped at 100 %, then PvM damage potential (damage × H, total miss below 1 %) | Hit chance; cache params 3267, 2865, 2848, 2849–2852, 26 |
| **A6** | `⌊0.5 + (Str+8)(strBonus+64)/640⌋` old HP × 10, uniform 0..max | loadout damage = weapon (641) + skill bonus + scaled strength bonus, rolled over the Legacy auto-attack window (33 %–230 %) and scaled by damage potential | Combat Stats §Damage; Equipment tier; Legacy Mode |
| **A8/B1/B2/B3** | 4 hard-coded weapon ids plus a `4 + tier` approximation | every wearable row with melee-weapon class 2825 in a hand slot, a decodable struct 686 and a stab/slash/crush type resolves generically; 2,608 base rows are pinned and regression-checked | `melee-weapons-950.tsv` |
| **A9/B5** | off-hand refused or silently ignored | the shield slot's melee weapon (defenders included) runs its own attack rate and its own hit splat at half weapon damage, 1.25L/1.5625L/1.875L skill bonus and ×0.5 strength bonus | Dual wielding; Off-hand weapons; acceptance "dual wielding" |
| **A10/B13** | cardinal adjacency only | melee range 1 also covers the four diagonal squares; halberd-type weapons (param 13 = 2) strike two squares away through `clipedProjectile` | Attack range; `Native950MeleeReach.canReachAdjacent`/`diagonalContact` |
| **A12/B8** | no equipment strength bonus outside the 4-id path | Σ param 641/10 over every non-weapon slot, scaled by handedness and speed; prayer bonus (2946) read through for the Prayer skill | Combat Stats §Damage; acceptance checks Bandos chestplate 26.2, warrior ring 22.5, fire cape 26.2 |
| **A13/B10** | worn life point bonus always 0 | explicit param 1326, else the tank-armour slot formula on the tier (param 4596, else inverted from param 2870); applied on equip, unequip and attach through `Equipment.setEquipmentHpIncrease` | Equipment tier §Armour life points bonus; rune full helm +500 LP, Torva platebody +1,125 LP, rune kiteshield 0 (tier < 70) |
| **A14/B14** | no wrong-class penalty | −1.5 × ranged-class armour (2822) and −0.8 × magic-class armour (2823) in the helm, torso, legs, feet, hands and off-hand slots; hybrid armour (2824) and class-less armour are exempt | Hit chance §Equipment penalty ("excluding hybrid class"); param 2824 identified as the **hybrid** class in §3a.2 |
| **A15/A16/B12** | transient, reset every login, no control | one saved byte (bits 0–2 Attack/Strength/Defence XP, bit 3 auto-retaliate), persisted in skill-progress version 5, driven by `;;nxt combatxp attack\|strength\|defence\|all` and `;;nxt retaliate on\|off`; the selection can never be emptied | Settings (18 July 2016) |
| **A17/B16** | authored life points and Defence disagreed with the wiki (chicken 300 LP, cow 1,500, hill giant 3,200 / Def 32, rock crab 2,550 / Def 51, ice warrior 5,900 / Def 39) | `melee-training-npcs-950.tsv` supplies the wiki values for 49 NPC ids across 24 families, each matched to its wiki version by param 2865 and only applied while the live definition still reports that armour | December 2024 monster revisions |
| **A19/A20/A21** | already correct | confirmed: speed from param 14 (Saradomin sword 5, pickaxes absent → 4), requirements from the six 749..760 pairs re-checked per swing, unarmed is 4 ticks/crush with no weapon accuracy or damage | — |
| **A22** | `Native950CombatExperienceTest` asserted the old `/2.5`, `/7.5` ratios | rewritten for the kill model (11 tests), plus 19 new formula/persistence tests | — |
| **B4** | two-handed semantics absent | two-handed rows take the cache's already-scaled damage (641), the 3.75L/4.6875L/5.625L skill bonus and ×1.5 strength bonus, and suppress any off-hand attack | acceptance "handedness" |
| **B6/B7** | — | `Native950MeleeFormulas` with 19 JUnit tests over the wiki's own worked examples | — |
| **B11** | — | per-fighter melee damage ledger → on-kill award per contributor | — |
| **B15** | — | `tierFromAccuracy` (exact inverse of `t³/500+10t+100`) and `tierFromArmour` (slot factors 0.5 head/shield, 0.575 torso, 0.55 legs, 0.125 hands/feet of f(t)), used for the life point bonus and diagnostics only — accuracy and damage always come from the cache values | — |
| **B18/B19/B20** | — | acceptance program, pin file and both tables, above | — |

### 1.4 Shared-file edits (kept minimal and local)

| File | Edit |
| --- | --- |
| `Native950MeleeCombat.java` | `loadout(Player)` now builds a `Native950MeleeLoadout` for melee weapons and bare hands and falls through to `Native950CombatStyles.loadout` for every other class; the player swing block gained an `if (gear.melee != null)` branch (the RS2 block is untouched in the `else`); a second block runs the off-hand on its own `nextOffhand` timer; `playerReach` routes melee through the new `Access.meleeReach`; `Fighter` gained a bounded melee damage ledger credited on each landed melee hit and paid out in `npcDied`; `Rolls` gained a `default double unit()` and `Rewards` a `default void kill(...)`, so every existing implementor still compiles unchanged; `attach` refreshes the worn life point bonus. |
| `Native950CombatExperience.java` | added `awardMeleeKill(...)`; `award(...)` returns immediately for the melee style (a landed melee hit is worth nothing on its own). Ranged, magic and necromancy are byte-for-byte unchanged. |
| `Native950CombatStyles.java` | two words: `struct(byte[])` and `sequence(int)` widened from `private` to package-private so the melee resolver can reuse the same struct reader. No behaviour change. |
| `Native950NpcCombatProfile.java` | new fields `cacheArmour`, `cacheAccuracy`, `combatClass`, `weaknessType` and `affinities()` behind a new constructor; the two existing constructors still work. |
| `Native950NpcCombatCatalog.java` | reads params 26 and 2848–2852 (refusing malformed ones the same way the existing parameters are refused) and applies the wiki life point / Defence row when one matches. |
| `Native950MeleeReach.java` | added `canReachAdjacent` and `diagonalContact`; `canReach` is unchanged and still used for the NPC side. |
| `Native950SkillProgress.java` | version 4 → 5 with one appended byte; `decode` accepts versions 1–5 and defaults the byte for 1–4. |
| `Native950EquipmentActions.java` | one line in `commit`: refresh the worn life point bonus. |
| `Native950DevelopmentCommands.java` | two new `;;nxt` commands plus the help line. |
| `Native950CachePreflight.java` | two `verifyCacheBindings()` calls and the summary line. |

### 1.5 Persistence

`Native950SkillProgress` version **5** appends exactly one byte after the version-4 toolbelt block:

```
[u8 combatSettings]   bit0 Attack XP, bit1 Strength XP, bit2 Defence XP, bit3 auto-retaliate
```

`decode` still reads versions 1–4 and substitutes `0b1111` (all three melee skills, auto-retaliate on)
when the byte is absent. On decode the byte is validated: unknown bits are dropped and an empty skill
selection falls back to all three, so a corrupt save can never produce an unreachable state.
`capture`/`restore` call `Native950CombatSettings.snapshot`/`restore`, which copy to and from the
existing transient `CombatDefinitions` arrays. No player file was written or migrated.

## 2. Commands and results

```
source <project>/temp/skills4/tools.sh

s4_probe melee .../tools/MeleeFourthPassProbe.java MeleeFourthPassProbe <resources/native950>
  -> weapons=2608 armour=4110 structs=17 sequences=19 npcs=50 pins=6804
     refusedNoStruct=6 refusedType=8

s4_compile melee                                  -> exit 0, no output (zero errors)

s4_test melee Native950MeleeFormulasTest Native950CombatExperienceTest Native950MeleeCombatTest
  -> OK (55 tests)

s4_run melee com.rs.tools.modern.Native950CachePreflight
  -> PASS 950 cache preflight: ... melee weapon/armour tables, training creatures, ...

s4_run melee com.rs.game.player.client.Native950MeleeFourthPassAcceptance
  -> PASS weapon table: 2608 pinned base rows (1196 main hand, 670 off hand, 742 two handed,
       97 reach 2) all resolve from the cache
  -> PASS training creatures: 49 wiki life point and Defence rows applied
  -> PASS refusals / unarmed and pickaxes / worn gear / armour life points / hit chance /
       loadout damage / level gates / two handed / dual wielding / handedness / reach /
       combat experience / experience selection / hit presentation / combat settings
  -> PASS melee fourth pass: 144 actual-cache checks.

s4_run melee com.rs.game.player.client.Native950MeleeAcceptance        -> 11 PASS lines
s4_run melee com.rs.game.player.client.Native950CombatStylesAcceptance -> PASS (69 checks)
s4_run melee com.rs.game.player.client.Native950SlayerAcceptance       -> PASS
s4_run melee com.rs.game.player.client.Native950RewardsAcceptance      -> PASS
s4_run melee com.rs.game.player.client.Native950BeastsAcceptance       -> PASS
s4_run melee com.rs.game.player.client.Native950CosmeticEquipmentAcceptance -> PASS
Regression batch (Dungeoneering, NpcSkills, Minigames, Quests, World, DiagnosticSpawns, Prayer,
Equipment, EquipmentAppearance, Toolbelt, Implings)                    -> all exit 0
```

### Worked numbers the acceptance program prints

* Chicken (250 life points, armour 110, Defence 1, weak to fire): bronze dagger at Attack 1 gives
  `a = f(1) + 150 = 194`, `d = 110 + f(1) = 154`, affinity 60 (melee against a melee creature),
  `H = 75.58 %`.
* Abyssal demon: `d = 1,608 + f(70) = 2,202`; a slash weapon takes affinity 90, a stab weapon 60 —
  exactly the wiki infobox's `aff_weakness 90` / `aff_melee 60`.
* Rune scimitar at Strength 50: loadout damage 605.0 life points; rune off hand scimitar 302.5;
  rune defender 182.5; rune 2h sword 1,398.75.
* Dual wielding a rune scimitar and its off hand at Attack 99 / Strength 50 against an ice warrior:
  139 and 69 engine HP in the same tick, each on its own 4-tick timer.
* Goblin (550 life points): a full kill pays 27.5 combat experience — 9.166… to each of Attack,
  Strength and Defence — plus 9.0 Constitution, once, at death.

### Repairs to pre-existing programs

The audit's "keep the earlier passes working" rule required five repairs, all of them consequences
of the new (correct) damage and life point numbers rather than gameplay changes:

* `Native950MeleeAcceptance.fightAndRespawn` — the tick budget rose from 105 to 220 and the probe is
  given Attack/Strength 20 (it previously only raised Strength, and only for creatures above 100
  engine HP). Retail hit chance divides by the target's armour rating, so an Attack-1 probe with a
  bronze sword can no longer finish a giant rat before the rat finishes it. Its "approach before
  swinging" assertion now also accepts a diagonal contact, because melee range 1 includes diagonals.
  Every other assertion is unchanged.
* `Native950SlayerAcceptance` — the probe is given Attack 20 (it had Strength 20 only) and its
  combat loop bound rose from 100 to 200 ticks, for the same reason.
* `Native950RewardsAcceptance` — the one XP-renderer check now calls `awardMeleeKill` for a full
  goblin instead of `awardMelee` for a single hit, because a landed melee hit no longer pays.
* `Native950CosmeticEquipmentAcceptance` — its "neutral melee" check asserted
  `attackBonus == strengthBonus == defenceBonus == 0` for a bare-handed player. Melee accuracy and
  damage now include the player's own level bonus, so the check compares the loadout against the
  bare-handed loadout captured before the cosmetic is worn and additionally asserts that the worn
  summary contributes no armour, strength, penalty, life points or prayer bonus — a stronger
  statement of the same intent.
* `Native950CombatExperienceTest` — rewritten for the kill model (audit item A22).

`Native950MeleeCombatTest` (25 tests) needed no change at all: its fixture loadout carries no melee
profile, so it still exercises the RS2 branch that non-melee styles use.

## 3. Corrections to the audit

Three numbers in `reports/melee-audit.md` did not survive verification and the implementation
follows the cache/wiki instead:

1. **Affinity for a non-weakness melee attack.** The audit proposed 70 whenever param 2848 is a melee
   type. The abyssal demon's wiki infobox reads `aff_melee = 60` (and `aff_magic = 70`), its own
   trivia section says the demon "is actually weak to magic … their affinity being higher against
   magic than against melee attacks other than slashing", and `AffinityProbe` shows the four slots
   are role-ordered for every one of the 293 distinct combinations in the cache. Implemented as:
   weakness match → 2849 (90), otherwise the combat triangle against the creature's own class
   (param 26) → 2850 (70) / 2851 (60) / 2852 (50).
2. **Rune 2h sword loadout damage** is 1,117.5 + 5.625 × 50 = **1,398.75** at Strength 50, not the
   audit's 1,305.0; the audit applied the two-handed *fastest* coefficient to a 6-tick weapon.
3. **Rune defender is a 4-tick weapon** (param 14 = 4), not 5.

### 3a. Corrections made by the verify stage

The verify stage re-fetched every page above and refuted three of the implementation's own claims:

1. **Skeleton (level 15) has 550 life points, not 2,100.** The `Skeleton` infobox keys life points by
   version: `id1 = 90, 5332-5334` is version 1 (Level 15) with `lifepoints1 = 550`, `defence1 = 11`,
   `armour1 = 213`; 2,100 is `lifepoints6`, the **level-58** skeleton (`id6 = 93, 5341`, armour 668).
   Cache NPC 90 reports armour 213 and max hit 440, so it is the level-15 row. The audit's original
   550 was right and correction 3 above was half wrong; `melee-training-npcs-950.tsv` now says 550.
2. **Item param 2824 is hybrid (all-class) armour, not necromancy armour.** The four armour-class
   flags are mutually exclusive in the cache, and the 1,131 rows carrying 2824 are the canonical
   hybrid sets — Void knight armour, Dragon Rider armour, anti-dragon shield, mirror shield,
   Culinaromancer's gloves, Klank's gauntlets — each with an all-equal style bonus (2866/2867/2868 =
   60/60/60, or the single param 2869 = 60). Real necromancy armour (Deathwarden hood/robes/gloves/
   boots, items 55341-55354) carries **none** of 2821/2822/2823/2824, so this cache has no
   necromancy armour flag at all. Two consequences, both now fixed:
   * the wrong-class accuracy penalty no longer touches 2824 — "Wearing armour of the wrong class,
     **excluding hybrid class**, will negatively impact hit chance" (Hit chance §Equipment penalty);
   * hybrid armour no longer receives the tank life point bonus — `Equipment tier` §Armour tier
     penalty gives hybrid armour armour value `t-15`, damage bonus 0 and **life point bonus 0**.
   Necromancy armour therefore reads as class-less and is neutral in both, which is the only
   cache-supported behaviour.
3. **Only the main hand contributes to accuracy when dual wielding** (`Dual wielding`). The off-hand
   swing used the off-hand's own param 3267; it now takes the main hand's accuracy value while
   keeping its own attack type for the weakness affinity. Matched pairs are unaffected; a mixed pair
   (drygore rapier + rune defender) now rolls the off-hand at accuracy 2,458 rather than 850.

## 4. Remaining gaps and local approximations — stated plainly

1. **Legacy auto-attack damage is the model.** This server has no abilities, adrenaline or action
   bar, which is exactly retail's Legacy Combat Mode, so auto-attacks roll 33 %–230 % of loadout
   damage (`Legacy Mode` §Combat). The Evolution-of-Combat window (20 %–100 %, `Auto-attack`,
   4 March 2024) is implemented alongside it and selected by the constant
   `Native950MeleeLoadout.LEGACY_AUTO_ATTACKS`; flipping it to `false` switches the whole loop.
   Both are wiki numbers for this cache's era; the choice between them is a local judgement.
2. **NPC retaliation keeps the RS2 roll** (audit A11/B9). The parent instruction for this pass was
   that NPC retaliation stays as is, so the creature→player roll still uses
   `Rs2CombatFormula.roll(effectiveDefence, classicDefenceSum)` with the 2009scape defence table,
   and the player's *retail* armour rating (Σ param 2870/10 + f(Defence)) is computed and exposed on
   `Native950MeleeLoadout.armourRating()` but is not yet fed to that roll. Feeding it in requires
   porting the creature side too (NPC accuracy from param 29, player affinity from the style bonuses
   2866–2868), which is another workstream. Until then the NPC-side hit chance is not retail.
3. **The kill experience rate is the wiki's uniform rule, and a few creatures deviate from it.**
   `Module:Infobox Monster` defaults a monster's combat experience to `⌊10·LP/20⌋/10`
   (`standard_hp_to_xp_mod = 20`) but also accepts explicit `experience` and `xpmod` values, and
   categorises the monsters that use them as "Monsters that provide modified combat experience".
   Among this skill's 24 guide families exactly one deviates: **giant spider (level 33, NPC 60)**
   lists `experience = 225.0` against `lifepoints = 3900`, where `LP/20` is 195. Every other
   sampled family matches `LP/20` exactly (chicken 12.5, man 7.5, giant rat 72.5, cyclops 205,
   fire giant 335, hellhound 165, TzHaar-Xil 155, rock crab 420, abyssal demon 425, giant spider
   level 29 157.5). `melee-training-npcs-950.tsv` carries life points, Defence and armour only, so
   the implementation pays `LP/20` for the level-33 giant spider too: **195 instead of 225**. This
   is the single known per-creature deviation and would need an experience-override column to fix.
   (The `Abyssal demon` patch note "now give 425 instead of 661 combat experience" is **not** a 2026
   note: it is already present in the 27 November 2024 revision, whose infobox also reads
   `experience = 425.0`. Abyssal demons therefore paid 425 throughout this cache's era and there is
   no divergence for them — an earlier draft of this report misdated that note.)
4. **Creature life points and Defence** come from the wiki for the 49 ids in
   `melee-training-npcs-950.tsv` and from the authored `combatDefs.json`/`npcstats.json` rows for
   everything else; the cache stores neither. A creature outside the table therefore still trains at
   the authored rate. Attack level and max hit always stay authored.
5. **Degradable weapons never degrade** and charges are ignored (necronium, bane, elder rune, primal,
   crystal); `Native950EquipmentActions` already refuses charged and attributed stacks, so a
   degradable weapon is wielded at full stats forever.
6. **Defenders are plain off-hand weapons.** Their retail passives (1/15 parry, the accuracy buff
   after a block) need a buff system that does not exist.
7. **Special attacks, abilities and adrenaline** (params 4332–4334) are not implemented; the
   dragon scimitar, whip, godswords and Saradomin sword fight as ordinary weapons.
8. **Prayers, potions, auras and relics** are absent; the formulas take boosted levels
   (`Skills.getLevel`), so they will work unchanged once those skills provide boosts.
9. **Weapons with no attack rate** (193 melee rows, mostly pickaxes and cosmetics) default to 4 ticks,
   the client's own default. Pickaxes additionally carry accuracy 0 and damage 0 in the cache, so
   they already fight exactly like bare hands, as the wiki says.
10. **Halberd reach 2** uses the existing projectile clip test rather than retail object passability,
    so "hits over small obstacles" is approximated by "has line of sight".
11. **The retail Combat XP interface is not bound** (audit C2). `resources/native950/ui-bindings-950.json`
    has no settings surface, so the selection and auto-retaliate are driven by `;;nxt combatxp …`
    and `;;nxt retaliate …` and persisted instead.
12. **Hybrid and class-less armour are neutral** in the accuracy penalty and carry no life point
    bonus, as the wiki states ("Wearing armour of the wrong class, excluding hybrid class";
    `Equipment tier` §Armour tier penalty, hybrid life point bonus 0). Hybrid pieces are the ones
    flagged by param 2824 (§3a.2). Necromancy armour carries no class flag in this cache, so it is
    neutral too — retail would penalise it at 0.8×, but nothing in the cache identifies it.
13. **No new `;;nxt` teleports** (audit B17). `;;nxt combat` already walks the player beside an
    admitted creature through `trainingTile()`; the audit's rule was not to invent tiles, and no
    collision probe was run for the other guide areas.
14. **PvP is out of scope** (audit C7): the loop is single-target PvE only.
15. **Non-melee guide creatures stay refused** (audit C5): troll chuckers, flesh crawlers and the
    demon families attack with ranged or magic, which `Native950NpcCombatCatalog` does not admit.
16. **The March 2026 combat rework is deliberately not implemented** (audit C10): no basic-attack
    global cooldown and no logarithmic level bonus. Both post-date this cache. (The live `Attack
    rate` page now describes that rework — "all players attack every 3 ticks" — which is why the
    20 June 2024 revision and the cache's own param 14 are the sources used here.)
17. **Ten rows store attack range 0** (Blisterwood polearm 21582/33669, Sunspear (melee) 37263 and
    its augmented forms, Vanquish (melee) 44176, Challenger lance 53760-53763). The resolver clamps
    range to at least 1, so they fight as ordinary range-1 melee weapons and the TSV records 1.
18. **One row is a 3-tick weapon**: Annihilation (25437), param 14 = 3. It is taken from the cache
    as-is and uses the "fastest" damage coefficients; no other melee row is faster than 4 ticks.

## 5. Level 1–99 coverage

Every metal family from bronze (tier 5, Attack 1) through iron, steel, black, white, mithril,
adamant, rune, dragon, orikalkum, necronium, bane, elder rune and primal, with each family's
"+N" smithed upgrades, off-hands, defenders, hastae, spears, halberds, hatchets and pickaxes, plus
the common non-metal weapons (whips, granite, obsidian, dragon claws, barrows, godswords, the
Saradomin sword, the Zamorakian spear, leaf-bladed, crystal, gravite, chaotic, drygore, the noxious
scythe, the Dragon Rider lance, khopeshes, masterwork and primal) resolve generically from the
cache — 2,608 pinned base rows, 1,224 main hand, 604 off hand, 780 two handed, 99 with reach 2.
Armour covers the same Defence bands (4,110 pinned worn rows). On the creature side the guide
monsters for every band from chickens and cows up to abyssal demons are admitted with their wiki
life points, Defence, armour, weakness and affinities.
