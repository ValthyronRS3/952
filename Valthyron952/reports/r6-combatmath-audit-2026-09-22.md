# r6 combatmath - audit (2026-09-22)

Stream: `combatmath` (round 6, priority 2). Worktree `temp/top50/wt/r6-combatmath`, branch `r6/combatmath`,
baseline `029136b`. Goals #9, #10, #5, #11; live defects D3 (roll half), D4, D8, D9, D12.
Written before any implementation. Every number below was re-derived in this worktree against the 950
cache (probes under `temp/top50/out/r6-combatmath-probe-src/`) and the RS3 wiki (raw wikitext cached in
`temp/top50/wiki/r6-combatmath/`), not copied from the survey.

## 0. Sources re-verified for this audit

| Question | Evidence | Result |
|---|---|---|
| Which combat mode does the player have, and how does the client record it? | `Native950ActionBar` (tag 18 byte `mode`), cache component `1430:256` ops (`iface-index-950.json`), `ui-bindings-950.json` `legacy_combat_mode` | The gear sprite 1430:256 carries ops 7 "Combat Mode: Full manual", 8 "Combat Mode: Revolution", 9 "Combat Mode: Classic" (cache op strings). Each arrives as an ordinary IF_BUTTON; the server stores the mode in feature tag 18 and publishes varbit 27168 (varp 3680 bit 20) = 1 for Classic. The client does not write the mode itself; the server owns it. So the mode IS observable: `Native950ActionBar.mode(p)`. |
| What era is the cache in? | Cache label "Combat Mode: **Classic**"; r5 `Native950AdrenalineMeter.verifyCacheBindings` (Basic Attack rows in melee/ranged/magic books, thresholds removed) | Post-2 March 2026 Combat Style Modernisation. Wiki "Classic Modes" update history, 2 March 2026: "Legacy Combat Mode: has been renamed to Classic". |
| What does Classic (formerly Legacy) mode do in this era? | Wiki `Legacy Mode` (redirects to `Classic Modes`), section Combat, and its 2 March 2026 update history | "You will automatically use the relevant basic attack during combat, which uses the normally calculated ability damage stat"; "No other abilities can be used"; "While an ability (the basic attack) is used, you do not gain adrenaline from it"; 2 Mar 2026: "Classic Combat Mode always uses the basic attack of the style, rather than auto-attacks. The unique damage bonus and damage range of legacy combat mode was removed - it now uses the regular ability damage stat. Weapon speed was removed, so attacks always fire every 3 ticks." The 230 % Legacy window is documented under "Legacy Combat Mode (historical)". |
| Basic attack numbers | Wiki `Basic attacks`, `Attack (ability)`, `Ranged (ability)`, `Magic (ability)` | Fixed 1.8 s (3-tick) global cooldown; +9 % adrenaline; melee Attack 110-130 % AD, 1 Bloodlust stack, "can be used when unarmed"; Ranged 90-110 % AD; Magic 90-110 % AD. |
| Ability damage | Wiki `Ability damage` | AD_mh = floor(2.5 f(L)) + floor(9.6 min(t,c) + b); AD_2h = floor(2.5 f(L)) + floor(1.25 f(L)) + floor(14.4 min(t,c) + 1.5 b); f(L) = 145 ln(1 + 0.6 L/145)/ln 1.6. |
| Critical strikes | Wiki `Critical strike` | "Abilities and attacks have a 10% base critical strike chance"; damage 10 % at level 1 rising 5 % per 10 levels to 50 % at 90 (the engine's `criticalMultiplier` already matches). |
| NPC -> player hit chance | Wiki `Hit chance` (H = Aff x a / d, capped at 100 %; d = armour + f(Defence)), `Affinity` (player affinity is the armour-weighted average of 50/60/70 by armour class; nothing worn = 60, "In the Combat Style Modernisation update, the default affinity values were increased from 45-55-65 to 50-60-70") | The engine instead uses the RS2 roll (`Native950MeleeCombat.java:513-515`). |
| NPC accuracy param | Probe `R6CmParamProbe`/`R6CmParamProbe2` vs wiki infoboxes | param **29 = melee accuracy** (Man 7873 = 120 = wiki `acc_melee9`; Giant spider 60 = 268 = `acc_melee3`), param **4 = ranged accuracy** (Giant spider 60 = 368 = `acc_ranged3`; 59 = 20 = `acc_ranged1`), param **3 = magic accuracy** (Dark wizard 172 = 281 = `acc_magic1`, 174 = 157 = `acc_magic2`). Dark wizards carry no param 29 at all, so the survey's "param 29 for every style" is wrong for magic and ranged creatures. |
| Player armour param | Probe: Bronze full helm 1155 = 300, platebody 1117 = 345, platelegs 1075 = 330, kiteshield 1189 = 300; classes 2821/2822/2823 | param 2870 is armour x10 (0.5 f(5) = 30.05 helm, 0.575 f(5) = 34.6 body - wiki `Equipment tier` slot factors). Class params 2821 melee, 2822 ranged, 2823 magic, 2824 hybrid, 8897 necromancy. |
| Melee weapon tiers | Probe `R6CmTierProbe` | 2,608 melee weapons resolve; 2,385 have an accuracy on the tier curve; all 223 others have accuracy 0 (pickaxes, boxing gloves, broken chaotics, rubber chicken) - i.e. weapon tier 0, which the AD formula handles like bare hands. |

## 1. Defects (proven in code, ranked by what a player meets first)

1. **D4 - Legacy 230 % window on every ordinary swing, all modes.** `Native950MeleeLoadout.LEGACY_AUTO_ATTACKS = true`
   (`Native950MeleeLoadout.java:19`) is read by the melee (`:88`), ranged (`Native950RangedLoadout.java:118`) and magic
   (`Native950Magic.java:399`) swing, and by `Native950CombatStyles.Profile.maxHit` (`:169`). The damage is 33-100 % of
   2.3 x the pre-2026 "Combat Stats" loadout damage, at the weapon's own param-14 speed (`Native950MeleeCombat.java:418`,
   4-6 ticks). The class comment ("This server has no abilities, adrenaline or action bar") is stale. Neither the
   window nor the cadence depends on the player's combat mode, and in this cache era even Classic mode no longer uses
   it. Consequence at Strength 1 with a Bronze 2h vs Man 7873: 73-222 LP per swing (log 160/190) instead of the basic
   attack's 16-19 LP. Abilities (2026 AD) therefore hit ~10x weaker than a swing.
2. **D12 - NPC -> player accuracy is the RS2 roll with 2009scape crush defence.** `Native950MeleeCombat.java:513-515`:
   `Rs2CombatFormula.roll(npcEffectiveLevel(910 attack level), param29/10)` against `roll(effective Defence, gear.defenceBonus)`,
   where `defenceBonus` is the sum of each worn item's 2009scape `crushDef` (`Native950MeleeGear.classicDefence`,
   `Native950CombatStyles.loadout`), used for melee, ranged AND magic creatures; every `loadouts.get` (every tick in
   combat) runs the `RS2BonusDatabase` lookup. RS3 uses H = Aff x a / d. Worked: Man 7873 vs Defence 1, nothing worn:
   engine 68.3 %; RS3 60 x 120 / (100 x 44) = 164 % -> 100 %.
3. **D3 (roll half) - NPC hits are rolled in 10-LP units, legacy rows in 100-LP units.** `Native950MeleeCombat.java:525-526`:
   exact rows roll `0..maxHit` engine HP (10-LP steps); legacy rows roll `scaleDamageForValthyron(damage(maxHit/10))` =
   0/100/200 ... LP. Man 7873 (legacy row, authored 10): 0 or 100 LP. The data half (Man max 8 LP) belongs to
   `npccombat`; this stream owns the roll and the one accessor both halves meet at.
4. **D8 - every sub-10-LP hit is floored to 0.** `Native950MeleeFormulas.rollEngineDamage:189`,
   `Native950OffensiveAbilities.hit:514` and `bleedHit:517` all `floor(LP/10)`. Unarmed at Strength 1 can never damage
   anything; every ability hit loses up to 9.99 LP (on average 4.5 LP) per hit.
5. **D9 - unarmed ability press says "Attack a nearby creature".** `Native950OffensiveAbilities.queue:281-282`: the
   target check runs before the gear check, and `Native950MeleeCombat.offensiveTarget:185` returns null when
   `Native950AbilityLoadout.of` is null (bare hands: `tierFromAccuracy(0) = -1`, `Native950AbilityLoadout.java:75`).
   Same root in `castSelf` (Berserk): its loadout comes from `combat.abilityLoadout(p)`, which is null whenever the
   player is not already fighting, so an ARMED player casting Berserk out of combat is told it "needs a supported
   melee weapon".
6. **Melee ability gear gate is a 141-row roster.** `gearRefusal` (`:209-210`) requires every worn item to be in
   `offensive-ability-equipment-950.tsv` (141 plain-metal rows) - any other armour or weapon refuses every melee
   ability, while ranged and magic only require unmodified items.
7. **AD_2h floor grouping.** `Native950OffensiveAbilities.baseDamage:495` computes floor(9.6 m + b) + floor(4.8 m + 0.5 b)
   where the wiki has floor(14.4 m + 1.5 b): Bronze 2h at Strength 1 = 17 instead of the wiki's 18.
8. **Off-hand swings run separately at the off-hand's own speed** (`Native950MeleeCombat.java:477-504`). In the basic
   attack model the off-hand is part of AD (AD_mh + AD_oh) and "Main- and off-hand weapons deal the same damage ... The
   animation alternates which weapon deals the damage" (Classic Modes, 2 March 2026); a separate off-hand hit would
   double count it.
9. **The ordinary swing is not the 2026 basic attack in two further ways:** no base 10 % critical strike ("Abilities and
   attacks have a 10% base critical strike chance") and no Bloodlust stack for the melee Attack ("Generates 1
   Bloodlust stack"). In Classic mode the engine still pays the 9 % basic-attack adrenaline, which Classic Modes says it
   must not ("you do not gain adrenaline from it").
10. **`Native950MagicFourthPassAcceptance` has failed since round 5** ("A tampered autocast spell id was accepted",
    reproduced on 029136b: `temp/top50/out/r6-combatmath-base-MagicFourthPass.log`). Root cause below (section 4).

## 2. Missing content the framework already supports

- The player's combat mode is already a saved, client-driven setting (tag 18, 1430:256 ops 7/8/9, `;;nxt bar mode`).
  Nothing in the combat loop reads it except the ability refusals.
- NPC style accuracies (params 29/4/3) and item armour/class params (2870, 2821-2824, 8897) are in the cache for
  7,378 / 4,629 / 5,013 creatures and every armour row; the profile only carries param 29.
- `Native950AbilityLoadout.base` already computes AD for melee, ranged and magic; the swing does not use it.
- A `Rolls` test seam already exists; it lacks an LP -> engine rounding sample.

## 3. Out of reach this round (and why)

- **Engine unit migration to 1 LP** - XL (saves, food, poison, prayer, hundreds of acceptances). This round rolls in LP
  and rounds probabilistically so the expected value is exact; hitsplats still show multiples of 10 LP.
- **Wiki NPC max hits (Man 8 LP, Chicken 15 LP, ...)** - data owned by `npccombat` (`Profile.maxHitLifePoints()`).
  This stream reads the max through ONE method (`Native950CombatUnits.npcMaxHitLifePoints`) that returns today's value
  on this branch; the integrator switches its body after both merge. Until then a Man still rolls up to 100 LP (but
  now uniformly 0-100 LP instead of 0-or-100).
- **Classic mode's Special Attack Energy** (+10 % per 30 s, replacing adrenaline) and special attacks - no special
  attack exists natively; out of this stream's scope.
- **Necromancy basic attack on ability damage** - the Necromancy swing uses the generic RS2 profile path; converting it
  needs a Necromancy weapon-tier/bonus resolver (survey item 10). Decided in the report whether it fits.
- **Basic-attack animations**: the loop keeps each weapon's verified param-686 struct 2914 sequence; no new sequence is
  guessed.
- **How player curse drains map onto a creature's accuracy STAT** - the wiki publishes the drains in levels and the
  RS3 accuracy stat of a creature is a cache number, not a level; any mapping is a local approximation (stated in the
  report).

## 4. `Native950MagicFourthPassAcceptance` - test or code?

`persistence()` finds the Magic block by counting back from the END of the encoded skill-progress record: "Necromancy
(17 + slot bytes), Slayer (5), the money pouch (4) and the quest row count (1)". `Native950SkillProgress.V5.encode`
(`Native950SkillProgress.java:374-387`) has since appended a **Music** block (`u16 count + count x s32`, round 5 music
playlist) after the quests. The tail count is therefore 2 bytes short, the test overwrites a byte of the Necromancy block
instead of the autocast struct, and the decode (correctly) keeps the untampered spell. The code is right: `decode`
passes the saved int through `Native950MagicProgress.validate` and drops anything that is not an elemental spell struct.
The TEST is wrong; it will locate the field from the encoding itself (diff of two encodings that differ only in the
autocast spell) so the next appended block cannot break it silently again.

## 5. Plan (priority order)

1. `Native950CombatUnits` (new, owned): probabilistic LP -> engine rounding (E[engine] = LP/10 exactly),
   `npcMaxHitLifePoints(Native950NpcCombatProfile)` (today's value; comment names the `npccombat` contract), NPC style
   accuracy (29/4/3), player armour/affinity from worn params, cache pins in `resources/native950/combatmath-950.properties`.
2. D4: the ordinary swing becomes the style's 2026 basic attack in every mode (3 ticks, Attack 110-130 % / Ranged and
   Magic 90-110 % of `Native950AbilityLoadout.base`, damage potential, prayer, Berserk, 10 % base critical, usable
   unarmed); Full manual and Revolution keep round 5's single 9 % payment and gain the Attack's Bloodlust stack; Classic
   pays no adrenaline and no Bloodlust. Off-hand folded into AD. `LEGACY_AUTO_ATTACKS` removed from every live path.
3. D12: NPC -> player H = Aff_player x a_npc / (armour + f(Defence incl. prayer levels)); 2009scape crushDef removed
   from the live path.
4. LP-resolution rounding for swings, ability hits, bleeds and NPC hits (D3 roll half, D8).
5. D9 and the widened melee gear gate; AD_2h floor fix.
6. MagicFourthPass test fix; updated expectations in every acceptance that pinned the Legacy window, weapon-speed
   cadence, off-hand swings or the RS2 roll - each named in the report.
7. Proof: a >= 10,000-roll distribution probe against the wiki formulas; regressions that fail on 029136b and pass here,
   through encrypted inputs; JUnit for the pure math.
