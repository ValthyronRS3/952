# r6 combatmath - RS3 damage and accuracy on both sides (2026-09-22)

Stream `combatmath`, round 6, priority 2. Worktree `temp/top50/wt/r6-combatmath`, branch `r6/combatmath`,
baseline `029136b`. Goals #9, #10, #5, #11. Live defects D3 (roll half), D4, D8, D9, D12.
Audit: `reports/r6-combatmath-audit-2026-09-22.md` (committed before any implementation, ac17ed6).

Paths below are relative to the worktree. Wiki raw text is cached in `temp/top50/wiki/r6-combatmath/`;
probe sources are in `tools/r6-combatmath/`; run logs are in `temp/top50/out/r6-combatmath-logs/`.

---

## 0. The one decision to read first: what "Legacy mode" means for this cache

The prompt asked for "Legacy mode -> the wiki's Legacy auto-attack; every other mode -> the Basic Attack".
The mode itself IS observable and is now what the loop reads (section 2). But the wiki's own Legacy page
says the Legacy auto-attack no longer exists in the era of this cache, and the cache proves the era:

- The 950 cache's own action-bar menu (component 1430:256, ops 7/8/9) reads **"Combat Mode: Full manual",
  "Combat Mode: Revolution", "Combat Mode: Classic"** (`iface-index-950.json`). "Legacy Combat Mode: has been
  renamed to Classic" is an entry of the **2 March 2026** update (wiki `Classic Modes`, update history), the
  same Combat Style Modernisation whose Basic Attack rows round 5 found in this cache
  (`Native950AdrenalineMeter.verifyCacheBindings`).
- Wiki `Legacy Mode` redirects to `Classic Modes`, whose Combat section says: "You will automatically use the
  relevant basic attack during combat, which uses the normally calculated ability damage stat"; "No other
  abilities can be used"; "While an ability (the basic attack) is used, you do not gain adrenaline from it";
  and, 2 March 2026: "Classic Combat Mode always uses the basic attack of the style, rather than
  auto-attacks. The unique damage bonus and damage range of legacy combat mode was removed - it now uses the
  regular ability damage stat. Weapon speed was removed, so attacks always fire every 3 ticks." The 230 %
  window survives only under "Legacy Combat Mode (historical)".
- Wiki `Auto-attack` (marked Deleted content): "With the combat style modernisation update in March 2026,
  auto-attacks were removed from the game and replaced by basic attacks".

So, following R6-BRIEF's rule (the cache-era behaviour where the cache proves it), **Classic mode keeps
everything that still distinguishes it - no adrenaline, no Bloodlust, no other abilities (refused since round
2), the client's divide-by-ten view (varbit 27168) - and uses the basic attack at regular ability damage
every 3 ticks**. The Legacy 230 % window is gone from every live path in every mode. This deviates from the
literal wording of the prompt; the evidence above is why, and it is a one-method change
(`Native950BasicAttack.damage`) if the user prefers the historical window for Classic.

---

## 1. What was implemented

| # | Item | Before (029136b) | Now | Where |
|---|---|---|---|---|
| 1 | D4: ordinary swing = the style's 2026 basic attack, in every combat mode | Legacy window 33-100 % of 2.3 x pre-2026 loadout damage, at weapon param-14 speed (4-6 ticks), all modes | Attack 110-130 %, Ranged/Magic 90-110 % of `Native950AbilityLoadout.base`, x damage potential x prayer (x1.75 Berserk melee), 10 % base critical, every 3 ticks | `Native950BasicAttack` (new), `Native950MeleeCombat` 413-460 |
| 2 | D4: payment by the player's own mode | 9 % adrenaline per swing in every mode | Full manual / Revolution: round 5's single 9 % (still once per 1.8 s) + 1 Bloodlust (melee); Classic: nothing | `Native950BasicAttack.cast` |
| 3 | D4: off-hand | a second swing on the off-hand's own rate and Legacy roll | inside the one basic attack (AD_mh + AD_oh); dual-wield thrown weapons alternate hands for the unit spent | `Native950MeleeCombat` (off-hand block removed), `Native950BasicAttack.firingHand` |
| 4 | D8 + LP resolution: every hit rolled in LP, rounded probabilistically | `floor(LP/10)` everywhere; bare hands at Strength 1 always 0 | `Native950CombatUnits.engine(LP, u)`: floor + 1 with probability = remainder (E = LP/10 exactly) for swings, ability hits, bleeds/burns, NPC hits and the generic-path swing | `Native950CombatUnits`, `Native950OffensiveAbilities.hit/bleedHit`, `Native950MeleeCombat` |
| 5 | D3 (roll half): NPC hits in LP | exact rows 0..max in 10-LP steps; legacy rows 0/100/200 LP steps (Man: 0 or 100) | 0..`npcMaxHitLifePoints` LP uniform, rounded (Man: any of 0..100) | `Native950MeleeCombat` 511, `Native950CombatUnits.npcMaxHitLifePoints` |
| 6 | D12: NPC -> player hit chance | RS2 roll: (910 attack+9) x (param29/10+64) vs (Def+8) x (2009scape crushDef+64), for every style | H = Aff_player x a_npc / (worn armour + f(Defence incl. prayer levels)), capped at 100 % | `Native950CombatUnits.npcHitChance` |
| 7 | 2009scape crushDef out of the live path | `RS2BonusDatabase.lookup2009scape` on every loadout build (every tick) | Loadout.defenceBonus = worn RS3 armour; no 2009scape table read in combat | `Native950MeleeGear`, `Native950CombatStyles.loadout`, `Native950MeleeCombat.loadout` |
| 8 | D9: unarmed/gear refusal said before the target check | unarmed mid-fight: "Attack a nearby creature before using Adaptive Strike." | "Adaptive Strike needs a melee weapon: you are unarmed."; Berserk out of combat no longer refused for "needs a supported melee weapon" | `Native950OffensiveAbilities.queue/castSelf/gearRefusal`, `Native950MeleeCombat.weaponLoadout` |
| 9 | Melee ability gear gate widened | 141-row plain-metal roster | a weapon the melee resolver accepts with a weapon tier + unmodified worn items (the contract ranged/magic already used) | `Native950OffensiveAbilities.gearRefusal/equipmentAllowed` |
| 10 | Ability queueing during the global cooldown (action bar only) | a bar press during the 1.8 s gate was dropped silently | queued and cast when the gate opens | `Native950OffensiveAbilities.queue` |
| 11 | AD_2h floor order | floor(9.6m+b)+floor(4.8m+b/2): Bronze 2h at Str 1 = 17 | wiki floor(14.4 m + 1.5 b): 18 | `Native950OffensiveAbilities.baseDamage` |
| 12 | `Native950MagicFourthPassAcceptance` "A tampered autocast spell id was accepted" | failing since round 5 | passes; the TEST was wrong (section 6) | acceptance only |
| 13 | Settings > Gameplay combat-mode rows | 365:19 slots 10240/10241/10242/15872 answered "This combat mode is not available yet on the local server." | they set the same mode as the cog menu (the Legacy-options row 15872 toggles Classic) | `Native950Settings` (one block), `Native950ActionBar.selectMode` |

Item 10 is not in the prompt's list; it is the direct consequence of item 1 and is explained in section 4.3.

---

## 2. Where the combat mode comes from (D4)

- The client does not write the mode itself. Component **1430:256** (the action bar cog) carries ops
  7 "Combat Mode: Full manual", 8 "Combat Mode: Revolution", 9 "Combat Mode: Classic" (option mask
  0x2003FE, no client onOp hook), which arrive as ordinary IF_BUTTON opcodes 49/66/31. Round 2 already routed
  them to `Native950ActionBar.settings -> setMode`, which stores the mode in feature tag 18 (saved) and
  publishes varbit 27168 (varp 3680 bit 20) = 1 for Classic; client scripts 9953/8111 then refuse action-bar
  input and hide the bar. `;;nxt bar mode <full|revolution|classic>` sets the same state.
- The Settings interface is the other place a player picks the mode: Gameplay page rows 365:19 slots 10240,
  10241, 10242 (structs 41598 "Full Manual", 41599 "Revolution Combat Mode", 6371 "Classic Combat Mode",
  each flagged 7537 = 1 "waits for a server response" - `protocol-analysis/pending-settings-950.json`,
  `tools/r6-combatmath/R6CmSettingsProbe.java`) and the Legacy-options row 15872 (struct 6371 again). The
  server armed them (IF_SETEVENTS mask 2) but answered every click with "This combat mode is not available
  yet". They now call the same `setMode`; the client redraws its rows with script 2929 as before. Limit: the
  client var behind the Full manual / Revolution checkmarks was not derived, so the page may keep showing the
  old tick for those two while the chat line and the loop follow the new mode (Classic has varbit 27168).
- The combat loop now reads `Native950ActionBar.classic(player)`. A player with no action-bar owner reads as
  Full manual - the non-Legacy model, as the prompt required when the mode cannot be observed.
- No new save state: the mode was already persisted on tag 18. **PERSISTENCE_CHANGED: no.**

What the client must send for this to be true: the IF_BUTTON op on 1430:256 (verified in round 2 and by
`Native950AbilityBarAcceptance`) or on 365:19 (armed by the server's IF_SETEVENTS mask 2 on the Gameplay page);
what it must draw: the client's own Classic view from varbit 27168. For the damage and hit-chance changes the
client only has to draw the hitsplats and the LP orb it already draws (x10 of engine HP); for D9 it has to
send the action-bar slot's IF_BUTTON1 (1430:66+13k, the input the user already sees working).

---

## 3. The numbers, with citations

### 3.1 Basic attack (player -> creature)

- Cadence: "All basic attacks operate on a fixed 1.8 second global cooldown" (`Basic attacks`) = 3 ticks;
  Classic: "attacks always fire every 3 ticks" (`Classic Modes`, 2 March 2026).
- Window: `Attack (ability)` "110%-130% ability damage ... Generates 1 Bloodlust stack ... It can be used when
  unarmed"; `Ranged (ability)` and `Magic (ability)` "90%-110% ability damage".
- Ability damage: `Ability damage`, AD_mh = floor(2.5 f(L)) + floor(9.6 min(t,c) + b), AD_oh = floor(AD_mh'/2),
  AD_2h = floor(2.5 f(L)) + floor(1.25 f(L)) + floor(14.4 min(t,c) + 1.5 b), f(L) = 145 ln(1+0.6L/145)/ln 1.6.
  Bare hands: tier 0, so AD = floor(2.5 f(S)) + floor(b) (3 at Strength 1). All 223 resolved melee weapons off
  the tier curve have accuracy 0 (`R6CmTierProbe`: 2,608 resolved, 2,385 on the curve) and take tier 0 too.
- Damage potential: `Hit chance` ("damage is scaled accordingly ... under 1% hit chance, they will miss all").
- Critical: `Critical strike` "Abilities and attacks have a 10% base critical strike chance" (damage 10 % at
  level 1 ... 50 % at 90 - the existing `criticalMultiplier`); Fury's "+25% ... next Melee attack" (`Fury`) and
  Eclipsed Soul's 4 % apply to a basic attack that is that next attack.
- Berserk x1.75 on melee, applied before rounding (`Berserk`).
- Payment: `Basic attacks` "generate 9% adrenaline per cast"; `Classic Modes` "you do not gain adrenaline
  from it"; `Bloodlust` "Activating any basic Melee ability ... grants 1 stack", doubled under Berserk; its
  29 June 2026 entry "Bloodlust stacks are now disabled during classic combat mode".

Distribution probe (`tools/r6-combatmath/R6CmDistributionProbe.java`, 20,000 seeded rolls each, real cache
profiles, the live character Attack 10 / Strength 1 / Defence 1; `reports/r6-combatmath-distribution-probe.txt`):

| Swing | AD | H | LP window (x crit) | observed mean LP | formula mean | shown |
|---|---|---|---|---|---|---|
| Bronze 2h vs Man 7873 | 18 | 0.802 | 15.89-20.65 | 17.496 | 17.504 | 10 LP 25.5 %, 20 LP 74.4 %, 30 LP 0.1 % |
| Bronze 2h vs Goblin 12355 | 18 | 0.821 | 16.26-21.14 | 17.919 | 17.920 | 10/20/30 |
| Bronze 2h vs Guard 5920 | 18 | 0.338 | 6.70-8.71 | 7.376 | 7.379 | 0 or 10 |
| Bare hands vs Man | 3 | 0.279 | 0.92-1.20 | 1.015 | 1.015 | 10 LP on 10.2 % of punches |
| Bare hands vs Goblin | 3 | 0.286 | 0.94-1.23 | 1.039 | 1.039 | 10 LP on 10.4 % |
| Bare hands vs Guard | 3 | 0.118 | 0.39-0.50 | 0.428 | 0.428 | 10 LP on 4.3 % |

Before: the same Bronze 2h swing was 71-217 LP every 6 ticks (live log 160/190); bare hands always 0.

### 3.2 Creature -> player

- `Hit chance`: "H = Aff x a / d ... capped at 100%", d = armour + f(Defence), f(x) = x^3/1250 + 4x + 40.
- `Affinity`, "Player affinity and style bonus": melee armour 60/50/70, ranged 70/60/50, magic 50/70/60 against
  melee/ranged/magic, hybrid/Necromancy 60, weighted by each piece's armour; "wearing purely hybrid gear (or
  nothing) ... your affinity is 60" (the Combat Style Modernisation raised the defaults "from 45-55-65 to
  50-60-70"). The `Hit chance` page still says "neutral affinity is still 55"; the Affinity page's note is the
  newer statement and is followed.
- Defence including prayer levels: `Native950CombatPrayer.level(player, DEFENCE)` (Piety & co. "+8 Defence
  levels", Fortitude +15 %).
- NPC accuracy by damage type, verified by probe against wiki infoboxes (`R6CmParamProbe`, `R6CmParamProbe2`):
  **param 29 melee** (Man 7873 = 120 = `acc_melee9`; Giant spider 60 = 268 = `acc_melee3`), **param 4 ranged**
  (Giant spider 60 = 368 = `acc_ranged3`, 59 = 20 = `acc_ranged1`), **param 3 magic** (Dark wizard 172 = 281 =
  `acc_magic1`, 174 = 157 = `acc_magic2`). The survey's "param 29 for every style" was wrong: dark wizards carry
  no param 29 at all.
- Item armour: **param 2870 = armour x 10** (Bronze full helm 300 = 0.5 f(5) x 10, platebody 345 = 0.575 f(5) x 10,
  `Equipment tier`), classes 2821/2822/2823/2824/8897.
- Creatures still hit or miss a player (only the player's own attacks use damage potential - `Hit chance`,
  "the damage potential system that PvM uses" for the player's abilities); a landing is uniform 0..max LP.

Probe: Man 7873 on the live character (no armour, Defence 1): a = 120, d = 44, **H = 1.000** (RS3) against the
baseline RS2 roll's **0.683**; 20,000 landings mean 50.1 LP (formula 50.0), every 10-LP step from 0 to 100
occurring, 100 LP on 5.4 % of landings (baseline: 50 % of accurate swings). The same Man against Defence 40 in a
bronze helm, body and legs (armour 97.5, d = 348): **H = 0.207** - armour and Defence now matter.

Catalogue census (1,926 admitted profiles: 1,359 melee, 237 ranged, 330 magic damage type): accuracy from the
damage type's own param for **1,865**, from param 29 for 8, and from the fallback round(2.5 f(attack level)) for
**53** (e.g. Pheasant, Possessed pickaxe, TzHaar-Mej/Xil - listed in the probe output). The fallback reproduces
the cache where it can be checked (Man attack 2 -> 120 = param 29; Guard attack 18 -> 292 = param 29) and is
counted as a local approximation.

### 3.3 LP -> engine rounding

`Native950CombatUnits.engine(lp, u)` = floor(lp/10) + (u < frac ? 1 : 0). JUnit
`Native950CombatUnitsTest.probabilisticRoundingHasAnExactExpectedValue` checks the mean over 20,000 rolls for
eight amounts (0.9 ... 786.5 LP) within 5 sigma and that only the two neighbours occur. The `Rolls` seam gains
`round()` (default 1.0 = the old floor, so pinned test rolls keep their numbers; the live rolls draw it) and
`hits(double)` (default routed through `accurate(long,long)` so a test roll that forces hits/misses still does).

---

## 4. Design notes and local approximations (stated, not hidden)

### 4.1 `Native950CombatUnits.npcMaxHitLifePoints` - the merge contract with `npccombat`
The ONE method every native NPC hit reads its maximum from. On this branch it returns today's value: an exact
row maxHit x 10 LP; a legacy row the classic ceiling (maxHit/10) x 100 LP (Man 7873: 100 LP). The prompt described
today's legacy value as "maxHit*10"; the census shows 175 of the 343 legacy rows have a maxHit that is not a
multiple of 10, for which maxHit*10 would RAISE their ceiling and mean (Chicken 15 -> 150 LP instead of today's
100). The method keeps the true current ceiling so no creature's maximum or mean moves on this branch; only the
resolution below it does. After `npccombat` merges, the integrator changes ONLY this body to
`int wiki = profile.maxHitLifePoints(); if (wiki >= 0) return wiki;` followed by today's fallback (javadoc
carries the snippet). `Native950NpcCombatCatalog.java` was not edited.

### 4.2 Approximations
- **Curse drains on a creature's accuracy stat.** The wiki publishes Sap/Leech/Turmoil drains in levels; an RS3
  creature's accuracy is a stored stat. The drained levels remove f(L) - f(L - drain) from it (the level
  contribution in the player formula a = f(level) + weapon). `Native950CombatPrayer.npcAccuracyLevel` and
  the curse acceptance are unchanged.
- **Class-less armour** (a worn piece with param 2870 but none of 2821-2824/8897) is weighted as neutral 60;
  the wiki's weighted average names only the five classes.
- **Accuracy fallback** for the 53 creatures the cache gives no accuracy (section 3.2 census).
- **Dual-wield thrown weapons** alternate the hand whose unit is spent ("The animation alternates which weapon
  deals the damage", Classic Modes); an empty off-hand stack yields its turn to the main hand.
- **Basic-attack animation**: each weapon's verified struct-686 sequence (2914), as before; no new sequence was
  guessed.

### 4.3 Why ability queueing during the global cooldown was added
With the basic attack firing the tick the 1.8 s gate opens, a bar press after an ability arrived either while
the gate was shut (silently dropped) or after the basic attack had already taken the opening - so two abilities
could never follow each other in Full manual. `Ability queueing` (wiki): "Trying to trigger an ability on
cooldown will set it to activate once ready ... queue an ability during global cooldown ... such that it is cast
after global cooldown", and "can only occur by clicking/pressing an ability on an action bar". Action-bar
presses now queue during the global cooldown; the Powers book keeps refusing (checked by the existing
`Native950OffensiveAbilitiesAcceptance` "Punish cannot bypass defensive global gate"). Queueing an ability that
is on its OWN cooldown is not implemented (deferred).

### 4.4 Fury and the basic attack
Fury's buff is for "your next Melee attack" (`Fury`), and a basic attack is a melee attack, so a basic attack
that is the next hit spends it. The ability-bar acceptance now casts Rend during Fury's global cooldown so it is
that next hit (section 5.2).

---

## 5. Tests

### 5.1 Regressions that FAIL on 029136b and PASS here

`game/com/rs/game/player/client/Native950CombatMathAcceptance.java` - the live fight through a real encrypted
transport and the router: an encrypted NPC "Attack" click (opcode 60-family) on Man 7873, encrypted IF_BUTTON ops
8/9/7/2 on 1430:256 (Revolution, Classic, Full manual, Auto-setup), encrypted Settings clicks (1477:8, 1477:714,
365:19 slots 10242/10241/10240) and encrypted action-bar slot presses (Adaptive Strike, Berserk), the
production combat loop with seeded live-like rolls, real engine ticks. It uses only APIs that existed at the
baseline, so the same source was compiled against the baseline classes and run there with
`-Dcombatmath.reportAll=true` (lists every failed check). Commands: the baseline classes are the snapshot of a
`t5_compile` of 029136b (`temp/top50/out/r6-combatmath-base`), the acceptance compiled against them into
`r6-combatmath-basetest`, run with the baseline `resources/` exported by `git archive 029136b`.

Baseline output (`reports/r6-combatmath-baseline-regression.txt`, exit 1, "30 of 1493 combat-math checks failed"):
```
FAIL: Full manual: the basic attack fires every 3 ticks, swings on ticks [1, 7, 13, 19, 25]
FAIL: Full manual: a Strength-1 Bronze 2h swing is at most 30 LP ..., saw [17, 15, 18, 7, 10] engine HP
FAIL: Revolution: ... swings on ticks [1, 7, 13, 19, 25]
FAIL: Classic: the basic attack at regular ability damage, never the Legacy 230% window, saw [7, 21, 16, 8, 15]
FAIL: Classic: the basic attack pays NO adrenaline, saw [90, 90, 90, 90, 90]
FAIL: about one Strength-1 punch in ten shows 10 LP ..., saw 0 of 75
FAIL: the Man's RS3 hit chance on Defence 1 with no armour is 60 x 120 / 44 -> 100%, saw 68 of 98 ...
FAIL: Man landings are rolled in life points (0-100 LP), not 0-or-100: [0, 10]
FAIL: at most one Man landing in five shows the 100-LP maximum, saw 39 of 98
FAIL: an unarmed press names the missing weapon, not the target [messages: Attack a nearby creature before using Adaptive Strike.]
FAIL: a Bronze 2h with a leather body (no roster row) queues Adaptive Strike [messages: Adaptive Strike currently supports plain metal weapons and armour.]
FAIL: the Settings row 'Classic Combat Mode' selects Classic [messages: This combat mode is not available yet on the local server.]
FAIL: the Settings row 'Revolution Combat Mode' selects Revolution [messages: This combat mode is not available yet on the local server.]
FAIL: the Settings row 'Full Manual' selects Full manual [messages: This combat mode is not available yet on the local server.]
FAIL: an armed player out of combat can cast Berserk [messages: Berserk needs a supported melee weapon.]
```
Branch output (`reports/r6-combatmath-branch-regression.txt`, exit 0):
```
STATS Full manual swings [1, 2, 2, 1, 2, 2, 2, 1, 2, 2] on ticks [1, 4, 7, ..., 28], adrenaline [90 x 10]
STATS Revolution swings [2, 2, 1, 1, 2, 2, 2, 2, 1, 2]; Classic swings [2, 2, 2, 2, 2, 2, 2, 2, 2, 1], adrenaline [0 x 10]
STATS unarmed: 7 of 100 punches showed 10 LP
STATS Man: 98 of 98 swings accurate; landings (engine HP) [0..10 every step], 6 of 98 at 100 LP
PASS combat math: 1598 checks, 13 encrypted inputs, 366 decoded encrypted frames ...
```
`Native950MagicFourthPassAcceptance`: 029136b "A tampered autocast spell id was accepted"
(`temp/top50/out/r6-combatmath-base-MagicFourthPass.log`); branch PASS 167 checks.

### 5.2 Existing expectations updated explicitly (never loosened)

| Program / test | Check | Was | Now (citation) |
|---|---|---|---|
| Native950MeleeFourthPassAcceptance | two-handed cadence | every 6 ticks (rune 2h), 5 (Saradomin sword) | every 3 ticks for both (Basic attacks; Classic Modes) |
| Native950MeleeFourthPassAcceptance | dual wielding | two splats, main + off-hand Legacy rolls | ONE splat, AD_mh + AD_oh = 625 + 312 = 937 (independently computed from the Ability damage formula) x 130 % x H |
| Native950MeleeFourthPassAcceptance | experience-on-kill loop | 60 ticks | 240 ticks: the Strength-1 bronze dagger's basic attack is 15.6 LP (1 engine) per 3 ticks, 55 swings for the goblin; the XP assertions are unchanged |
| Native950MeleeAcceptance | lifecycle fixture | Attack/Strength 20 | also Constitution >= 20 (never lowered): the fixture creature always hits its maximum; "never killed" unchanged |
| Native950RangedAcceptance | attack rates | shortbow 5, crossbow 4, 2h crossbow 6, dark bow 12 ticks | cache param 14 still read and asserted, and every one fires every 3 ticks |
| Native950RangedAcceptance | dual crossbows | two splats, two bolts | one Ranged basic attack (AD_mh + AD_oh at the ammunition tier, 110 % x H), one bolt |
| Native950RangedAcceptance | dual thrown | run(12), each hand on its own rate | run(15): alternating hands on ticks 1/4/7/10/13, both stacks empty, every dart on the floor |
| Native950RangedAcceptance | arrow recovery | 3 shots / 3 arrows in 11 ticks | 4 shots / 4 arrows (ticks 1, 4, 7, 10) |
| Native950RangedAcceptance | collector fixture fired | a hit on tick 11 | all four shots counted over the run |
| Native950AbilityBarAcceptance | Bloodlust after each cast | fixed totals 1/2/3/4, Berserk 4 and 6, Hurricane 0, Overpower 0 | exact deltas from the moment the cast is paid (the basic attacks between casts bank stacks: Attack (ability)); Hurricane spends 4, Overpower adds 0 |
| Native950AbilityBarAcceptance | Rend after Fury | Rend clicked after idle(3) | Rend clicked during Fury's global cooldown (Ability queueing), so it is Fury's "next Melee attack" |
| Native950AbilityBarAcceptance | land()/landMax() | scripted rolls could be left over | start from an empty scripted-roll queue (a basic attack now draws two units: window + critical) |
| Native950CombatDataAcceptance | player's own swing on the dinosaurs | Attack/Strength 1 | 99 for the units part only: at level 1 the basic attack is under one unit and the client draws the 458 block splat, not the type-0 splat the transcription checks |
| Native950NpcAttackAnimations / NpcDrawnWeapons | block animation when hit | Attack/Strength 1 | 10 (the live character's Attack): at level 1 a Bronze 2h basic attack on a guard is 8 LP -> 0, and a 0 hit plays no block |
| Native950DeathLedger / DeathPath | smallest creature landing | damage(max) = 1 | 10 LP = one engine unit (creature hits are rolled in LP) |
| Native950OffensiveAbilitiesAcceptance | dragon dagger 1215 | refused (roster) | admitted by the widened gate; the charged-copy refusal is unchanged |
| Native950MagicFourthPassAcceptance | tampered autocast | offset counted back from the tail | offset located by diffing two encodings (section 6) |
| Native950AdrenalineAcceptance | LIMIT text only | "still swings at the weapon's own attack rate" | corrected; no assertion changed |
| Native950MeleeFormulasTest (JUnit) | auto-attack windows / rollEngineDamage | Legacy 230 %/33 %, EoC 20-100 % | the basic-attack windows (110-130, 90-110, 3 ticks) and hitLifePoints/engine rounding |
| Native950OffensiveAbilitiesTest (JUnit) | 2h floor order | 832 | 833 (wiki AD_2h floors the weapon term once) |
| Native950CombatStylesTest (JUnit) | NPC retaliation | damage(max) = 1 (old-HP unit) | the creature lands its 100 LP (LP roll); the 90 HP expectation is unchanged |

### 5.3 Runs (final tree)

- `t5_compile r6-combatmath`: ok. `t5_check_eol r6-combatmath`: `--- 0 rewritten file(s) found` (three files
  that MSYS `sed -i` had turned to LF were restored by `t5_fix_eol`, commit 2827948, content unchanged).
- Acceptance batch (`temp/top50/out/r6-combatmath-logs/final1-summary.txt`): see the final message; every
  combat acceptance passes. Three programs fail IDENTICALLY on 029136b (run there too, same message, same line):
  `Native950InventionFourthPassAcceptance` ("Version-5 Invention block is not u16(20) + 20 bits + u8 progress",
  Invention #25), `Native950WitchsPotionAcceptance` ("expected owned options", line 61, the quests stream's
  item) and `Native950SettingsSmoke` ("Social session is not ready").
- JUnit (`t5_test`, 26 classes, 282 tests): OK - Native950CombatUnitsTest (new), MeleeFormulas, MeleeCombat,
  OffensiveAbilities, CombatStyles, CombatData, MeleeSafety, MeleeFootprintIntegration, Adrenaline, ChargePack,
  InventionExperience, FamiliarCombat, CombatPrayer, RangedFormulas, Magic, CombatExperience, CombatInput,
  CombatSecondPass, MeleeEquipment, NpcCombatProfile, CombatRowCorrections, NpcCombatAnimations, Prayer,
  PrayerRoundThree, MeleeReach, MeleeRendering.

---

## 6. `Native950MagicFourthPassAcceptance`: the test was wrong, not the code

The check found the autocast field by counting back from the END of the encoded skill-progress record
("Necromancy (17 + slot bytes), Slayer (5), the money pouch (4) and the quest row count (1)"). Round 5 appended a
**Music** block (`u16 count + count x s32`, `Native950SkillProgress.V5.encode` line 386) after the quests, so the
count was two bytes short, the test overwrote a Necromancy byte, and the decode rightly kept the valid Fire Bolt.
The code is correct against the client contract: the saved value is a spell struct id and
`Native950MagicProgress.validate` drops anything that is not an elemental spell struct (the same test's next
check, "A skilling spell passed autocast validation", confirms it). The test now captures two encodings that
differ only in the autocast spell (Fire Bolt 14758 vs Water Strike 14741), requires exactly one offset where the
big-endian ints are 14758/14741, and tampers that field - an appended block can no longer move the target
silently.

---

## 7. Cache pins

`resources/native950/combatmath-950.properties` (generated by `tools/r6-combatmath/R6CmPinProbe.java`, SHA-256 of
the raw index-18 NPC / index-19 item bytes), verified by `Native950CombatUnits.verifyCacheBindings()` - called
from `Native950MeleeCombat.register` before any creature is admitted - which also re-reads the proving values:
npc.7873 Man (29 = 120), npc.5920 Guard (29 = 292), npc.60 Giant spider (29 = 268, 4 = 368), npc.174 Dark wizard
(3 = 157), item.1155 Bronze full helm (2870 = 300, 2821), item.1129 Leather body (2870 = 345, 2822), item.577
Wizard robe top (2870 = 345, 2823). Names verified in `dumps/npcs.txt` / `dumps/items.txt`.

---

## 8. Shared files touched

- `Native950MeleeCombat.java` (owned region 400-530 plus four one-line/local additions): the swing and NPC roll
  (now ~413-515); one line in `register(NPC)` (pin verification); `weaponLoadout` beside `abilityLoadout`
  (~196); the two `Loadout` constructions in `loadout(Player)` (~842-850); the `Rolls` interface/`LiveRolls`
  (~895-915). The `vitals` region (respawn/death 285-300, 797-831) and the tolerance check are untouched;
  `damage()` (skillingfix's hook point) is untouched.
- No file on R6-BRIEF's shared list other than `Native950MeleeCombat` was edited (`Native950Interactions`,
  router, world, bootstrap, catalogue untouched). `Native950Settings.java` (not on the list) got one local block
  at the pending combat-mode rows (~74-88).

---

## 9. DEFERRED (with reasons)

- **Wiki NPC max hits (Man 8 LP etc.)** - data owned by `npccombat`; one-line switch in
  `Native950CombatUnits.npcMaxHitLifePoints` after both merge. Until then a Man still lands up to 100 LP (now
  spread 0-100, 5 % at 100).
- **Engine unit migration to 1 LP** - XL; hitsplats still show multiples of 10 LP.
- **Necromancy basic attack on ability damage** - the generic profile path keeps its RS2 roll (now LP-resolved)
  and its weapon speed; it needs a Necromancy weapon-tier/bonus resolver (survey item 10).
- **Classic mode Special Attack Energy** (+10 % per 30 s) and weapon special attacks - no native special
  attacks exist.
- **Queueing an ability that is on its own cooldown** (only the global-cooldown half of Ability queueing is
  implemented).
- **Dark bow/Gloomfire "Darkfang" (basic attack hits twice at 45-55 %)** - one 90-110 % hit is used.
- **Familiar hits, deflect/reflect, Soul Split and heals** are still floored to 10 LP (outside this stream's list:
  player swings, ability hits, bleeds, NPC hits).
- **Hit-chance affinity modifiers** (Claws of Guthix, Sunder, Bandos book) - no native source applies them.

---

## LIVE TEST STEPS

Character: the live one (Attack 10, Strength 1, Defence 1). Stand in Lumbridge near the Men (e.g. 3222,3218).
Each step stands alone; if one fails, carry on with the next.

1. **Swing size and speed.** Wield the Bronze 2h, make sure the cog menu of the action bar says Full manual
   (right-click the cog, choose "Combat Mode: Full manual"), attack a Man and watch 10 of your hitsplats.
   Fixed: a splat every ~1.8 s showing 10 or 20 (rarely 30); the Man takes several hits to die.
   Broken: 160-190-sized splats every ~3.6 s, the Man dies in one hit.
2. **Adrenaline per swing.** In the same fight watch the adrenaline bar. Fixed: +9 % on each of your swings.
   Broken: no change, or two steps per swing.
3. **Classic mode.** Right-click the cog, choose "Combat Mode: Classic", keep fighting 10 swings, then choose
   "Combat Mode: Full manual" again while still fighting. Fixed: in Classic the swings still come every ~1.8 s
   (the Classic view shows them divided by ten, i.e. 1-2), and on switching back the adrenaline bar has not
   grown during the Classic swings. Broken: slower swings of 16-19 (Classic view) and the bar grew.
4. **Bare hands.** Unequip the 2h and fight a Man for about 20 punches. Fixed: most punches show 0 but a few
   show 10. Broken: every punch shows 0.
5. **Unarmed ability press.** Still unarmed and fighting, press Adaptive Strike on the action bar.
   Fixed: chat says "Adaptive Strike needs a melee weapon: you are unarmed." Broken: "Attack a nearby creature
   before using Adaptive Strike."
6. **Wider gear gate.** Wear a leather body with the Bronze 2h, fight a Man, press Adaptive Strike.
   Fixed: it fires (one bigger splat, +12 % adrenaline). Broken: "Adaptive Strike currently supports plain metal
   weapons and armour."
7. **Two abilities back to back.** With the Bronze 2h, let three ordinary swings build 27 % adrenaline, press
   Adaptive Strike, and while it is still animating (within the 1.8 s pause) press Assault (Attack 3, 25 %).
   Fixed: Assault starts on the very next 1.8 s beat with no ordinary swing in between. Broken: the press is
   ignored, or an ordinary swing always comes first.
8. **The Man's hits.** Watch 20 of the Man's hits on you (no armour). Fixed on this branch alone: the values
   are spread over 0-100 (0, 10, 20 ... 100), and about one in twenty is 100; after the npccombat merge none is
   above 10. Broken: every landed hit is exactly 0 or 100, about half of them 100.
9. **Armour matters.** Put on a bronze full helm, platebody and platelegs and fight a Man at Defence 1, then
   (if you have the levels) at a higher Defence. Fixed: noticeably more 0 splats / misses from the Man as armour
   and Defence rise. Broken: armour makes little or no difference.
10. **Settings page.** Open Settings (the cog at the top of the screen or Escape), go to the Gameplay tab, and in
    the combat mode section click "Classic Combat Mode", then "Full Manual". Fixed: chat says "Combat mode:
    Classic." then "Combat mode: Full manual." (the checkmarks for Full manual/Revolution may not redraw - see
    section 2). Broken: "This combat mode is not available yet on the local server."

---

## Verification (adversarial)

Verifier pass, 22 September 2026, on branch `r6/combatmath` at d09a007 against baseline `029136b`. The verifier
re-ran every run below; nothing is copied from the implementation's logs. The wiki pages were fetched fresh
(`?action=raw`), not read from the stream's cache.

One detached scratch worktree, `wt/r6v-combatmath-base`, was used three ways and then removed:
- 029136b plus the new acceptance;
- d09a007 plus a trial merge of `r6/npccombat`;
- that merge plus the integrator's one-line `npcMaxHitLifePoints` switch.

### Spot checks (48)

| # | Claim | Verdict | Evidence |
|---|---|---|---|
| 1 | 1430:256 ops 7/8/9 read "Combat Mode: Full manual / Revolution / Classic"; op 2 is "Auto-setup Action Bar" | CONFIRMED | `temp/top50/r6/survey/iface-index-950.json`, ops list of component 256 |
| 2 | Classic Modes: the basic attack uses "the normally calculated ability damage stat"; "you do not gain adrenaline from it"; 2 Mar 2026: "renamed to Classic", "attacks always fire every 3 ticks" | CONFIRMED | fresh `Classic_Modes` lines 42, 55, 120, 124; the 230 % window appears only under "Legacy Combat Mode (historical)" (line 70) |
| 3 | Auto-attack: removed in March 2026 and replaced by basic attacks | CONFIRMED | fresh `Auto-attack` line 6 |
| 4 | Basic attacks: fixed 1.8 s global cooldown, 9 % adrenaline | CONFIRMED | fresh `Basic_attacks` lines 1, 7 |
| 5 | Attack (ability): 110-130 %, 1 Bloodlust, usable unarmed | CONFIRMED | fresh `Attack_(ability)` infobox and body |
| 6 | Ranged (ability) and Magic (ability): 90-110 % | CONFIRMED | fresh pages, lines 19 and 16 |
| 7 | AD_mh / AD_oh / AD_2h, and f(level) = 145 ln(1+0.6L/145)/ln 1.6 | CONFIRMED | fresh `Ability_damage` lines 30, 52-54; `baseDamage` matches |
| 8 | AD_2h floor fix: Bronze 2h at Strength 1 = 18 (was 17) | CONFIRMED | f(1) = 1.274, so floor(3.18) + floor(1.59) + floor(14.4) = 3 + 1 + 14 = 18 |
| 9 | 10 % base critical strike chance | CONFIRMED | fresh `Critical_strike` line 10 |
| 10 | Berserk: x1.75 melee damage; basic attacks give 2x Bloodlust | CONFIRMED | fresh `Berserk` lines 17, 20 |
| 11 | Fury: +25 % crit chance on the next melee attack | CONFIRMED | fresh `Fury` lines 18, 27 |
| 12 | Bloodlust is disabled in Classic (29 June 2026) | CONFIRMED | fresh `Bloodlust` line 50 |
| 13 | Hit chance H = Aff x a / d, capped at 100 %; f(x) = x^3/1250 + 4x + 40; d rounded down | CONFIRMED | fresh `Hit_chance` lines 31, 39, 104, 314 |
| 14 | Player affinity is the armour-weighted 50/60/70; nothing worn = 60 | CONFIRMED | fresh `Affinity` lines 22, 79-85 and the note at 91. The Hit chance page's "55" is the figure from before the Combat Style Modernisation, as the report says |
| 15 | Man 7873 is wiki variant 9: acc_melee 120, max_melee 8 | CONFIRMED | fresh `Man` lines 155, 195, 270 |
| 16 | NPC param 29 = melee accuracy (Man 120, Guard 292, Giant spider 60 = 268) | CONFIRMED | verifier probe `VerifyCmProbe` |
| 17 | NPC param 4 = ranged accuracy (Giant spider 60 = 368, 59 = 20) | CONFIRMED | probe; wiki acc_ranged3 = 368, acc_ranged1 = 20 |
| 18 | NPC param 3 = magic accuracy (Dark wizard 172 = 281, 174 = 157); dark wizards have no param 29 | CONFIRMED | probe; wiki acc_magic1/2 |
| 19 | Item param 2870 = armour x10 (helm 300, platebody 345, legs 330); classes 2821/2822/2823 | CONFIRMED | probe on 1155, 1117, 1075, 1129, 577 |
| 20 | Census: param 29 on 7,378 NPCs, param 4 on 4,629, param 3 on 5,013 | CONFIRMED | `R6CmParamProbe` re-run |
| 21 | 2,608 melee weapons resolve: 2,385 on the tier curve, 223 with accuracy 0 | CONFIRMED | `R6CmTierProbe` re-run |
| 22 | Ids match names: 7873 Man, 5920 Guard, 60 Giant spider, 174 Dark wizard, 1155, 1129, 577, 1307 | CONFIRMED | `dumps/npcs.txt`, `dumps/items.txt` |
| 23 | The 7 SHA-256 pins are verified at startup, before any creature is admitted | CONFIRMED | `register(NPC)` calls `verifyCacheBindings`; every acceptance ran with `-Dvalthyron.native.verifyCache=true` and passed |
| 24 | The new acceptance fails on 029136b, "30 of 1493 checks" | CONFIRMED | verifier re-run on a 029136b worktree with `-Dcombatmath.reportAll=true`: the same 30 FAIL lines (30 of 1494 after the verify-fix below) |
| 25 | The new acceptance passes on the branch | CONFIRMED | 1598 checks (1599 after the verify-fix), exit 0 |
| 26 | The acceptance drives real encrypted input through the router | CONFIRMED | ISAAC-encrypted bytes into `Native950GameTransport`, then `Native950Interactions.handle`; NPC option, IF_BUTTON and action-bar clicks; real engine ticks |
| 27 | MagicFourthPass fails on 029136b with "A tampered autocast spell id was accepted" | CONFIRMED | verifier re-run on 029136b, same message |
| 28 | Root cause: a Music block was appended after the quests | CONFIRMED | `Native950SkillProgress.V5.encode` lines 386-387; the test now finds the field by diffing two encodings |
| 29 | MagicFourthPass passes on the branch | CONFIRMED | re-run |
| 30 | All 37 listed acceptances pass | CONFIRMED | verifier batch. DiagnosticSpawns, Necromancy, Potions, PrayerBook and Familiar were also run and pass |
| 31 | InventionFourthPass, WitchsPotion and SettingsSmoke fail identically on 029136b | CONFIRMED | re-run on 029136b: the same three messages |
| 32 | JUnit: 282 tests in 26 classes OK | CONFIRMED | re-run. The ActionBarEvents, Necromancy, PendingSettings, SettingsIntegration and Settings tests were also run: OK (56) |
| 33 | `npcMaxHitLifePoints` keeps today's maxima and means | CONFIRMED | exact rows: maxHit x 10 LP. Legacy rows: scale(maxHit/10) x 10 LP. The Man stays at 100 LP with an unchanged 50-LP mean |
| 34 | Merge contract: the one-line body switch is all the integrator needs | CONFIRMED | trial merge with `r6/npccombat` was clean; the javadoc snippet compiled; the Man's maximum became 8 LP; CombatMath acceptance PASS |
| 35 | `Native950NpcCombatCatalog` untouched | CONFIRMED | not in the diff |
| 36 | Shared-file edits stay in the owned region of `Native950MeleeCombat` | CONFIRMED | hunks at 84, 193, 413-515, 839-850 and 895-915; none overlaps the `r6/vitals` or `r6/skillingfix` hunks |
| 37 | Other branches do not use the removed APIs (`LEGACY_AUTO_ATTACKS`, `rollDamage`, `classicDefence`, `rollEngineDamage`) | CONFIRMED | grep of every other r6 branch diff |
| 38 | Distribution probe: Bronze 2h vs Man, mean 17.496 LP against a formula of 17.504 | CONFIRMED | 18 x 1.20 x 0.802 x 1.01 = 17.50 |
| 39 | Bare hands vs Man: 1.015 LP (AD 3, H 0.279) | CONFIRMED | 3 x 1.2 x 0.279 x 1.01 = 1.014. H is the 2h's H scaled by the accuracy ratio f(10)/(f(10) + 2.5 f(5)) = 80/230 |
| 40 | Man vs Defence 40 in bronze helm, body and legs: d = 348, H = 0.207 | CONFIRMED | d = 97.5 + floor(f(40) = 251.2); H = 60 x 120 / 34,800 |
| 41 | Settings rows 365:19 slots 10240/10241/10242/15872 are structs 41598/41599/6371/6371 | CONFIRMED | `protocol-analysis/pending-settings-950.json`. `isPendingCheckbox` admits only those four slots, so no unrelated row can change the mode |
| 42 | The Powers book still refuses during the global cooldown | CONFIRMED | the check "Punish cannot bypass defensive global gate" (face 1450) passes |
| 43 | Ability queueing: action bar only, during the global cooldown | CONFIRMED | fresh `Ability_queueing` lines 4, 7. A queued request lives 8 ticks, longer than the 3-tick gate |
| 44 | Unarmed: "most melee abilities cannot be used unarmed" | CONFIRMED | fresh `Unarmed` line 5 |
| 45 | No persistence change | CONFIRMED | no save class in the diff |
| 46 | Existing expectations were changed to new cited values, not loosened | CONFIRMED | every diff read: cadences are now pinned to 3 ticks, dual wield to one exact AD_mh + AD_oh hit, Bloodlust to exact deltas |
| 47 | `t5_check_eol` shows 0 rewritten files and no stray line-ending change | REFUTED (minor) | the check passed, but line 126 of `Native950Abilities.java` had gone from LF to CRLF. That is a whitespace-only diff line and a merge-conflict risk. Restored |
| 48 | The regression stays valid after the planned merge (npccombat first, then combatmath) | REFUTED | on the trial merge the acceptance FAILED: "Man landings are rolled in life points (0-100 LP), not 0-or-100: [0, 1]". npccombat makes the Man an exact 10-LP row, and the check pinned this branch's 100-LP maximum. Fixed |

CHECKED 48, REFUTED 2.

### Symptom check (what the real client must show)

- **D4 (Legacy swing, 160-190 every 3.6 s): GONE.**
  - The hitsplat path (`damage()` -> engine hit, drawn x10 by the client) is the one that drew 160-190 before. It is now fed 1-2 engine units every 3 ticks.
  - The combat mode comes from the server-owned tag 18. The cog IF_BUTTON ops the user already uses set it.
  - Classic uses the client's own divide-by-ten view (varbit 27168).
- **D8 (bare hands never hit): GONE.** About one punch in ten is one engine unit, drawn as a 10 splat.
- **D9 (an unarmed press says "Attack a nearby creature"): GONE.** The action-bar IF_BUTTON1 reaches `queue`, which now sends the weapon refusal before the target check. An encrypted press proves it. Adaptive Strike must be on the bar.
- **D12 (RS2 roll; armour barely matters): GONE.** The server computes H = Aff x a / d. The client only draws the result, a hit or a 0/block splat.
- **D3, roll half (the Man lands only 0 or 100): GONE.** Landings are spread over the LP range.
- **D3, data half (the Man hits 100; the wiki maximum is 8): NOT GONE on this branch alone.**
  - About 5 % of the Man's hits are 100 LP.
  - The Man's mean per swing rises from about 34 to 50 LP, because H against Defence 1 is now 100 %.
  - It goes away once `r6/npccombat` is merged first, as planned: the trial merge gives a 10-LP maximum, and the integrator's switch gives 8 LP.
  - **This branch must not ship before npccombat.**

### Fixes made (commits starting `combatmath: verify-fix:`)

1. `Native950CombatMathAcceptance`: the Man-landing checks now take the maximum from the tree.
   - They read it through `Native950CombatUnits.npcMaxHitLifePoints`, by reflection, so the same source still compiles and fails on 029136b.
   - No landing may exceed the maximum.
   - With a maximum of 50 LP or more, the original checks apply: at least five distinct landings, and at most one in five at the maximum.
   - With a smaller maximum, the mean must be exactly maxLP/20 engine HP.
   - The LIMIT line prints the tree's real maximum.
   - Results: branch PASS (1599 checks); trial merge with npccombat PASS (maximum 10 LP); that merge plus the integrator's switch PASS (maximum 8 LP); 029136b still fails the same 30 checks.
2. `Native950Abilities.java`: the one line that had become CRLF has its baseline LF again. The file's diff is now the comment change only.

### Unresolved

- HIGH: none that blocks the merge in the planned order. Merged before `r6/npccombat`, this branch would make Men hit harder than today (see D3 above).
- LOW:
  - The Settings page may not redraw the Full manual / Revolution ticks, because the client var behind them was not derived.
  - Settings row 15872 un-toggles Classic back to Full manual, not to the previous mode.
  - The wiki's Ability queueing toggle is not modelled: queueing is always on. Pressing a queued ability again does not cancel it.
  - `offensive-ability-equipment-950.tsv` is no longer read by live code (a dead resource).
  - The Necromancy / generic-path swing keeps its weapon speed and the RS2 roll (deferred by the stream).
  - Invention per-hit XP and familiars now see 3-tick swings. Their numbers were not re-derived against the wiki.

### LIVE TEST STEPS (verification rewrite; these replace the list above)

Test the MERGED build, with npccombat merged before combatmath. Character: Attack 10, Strength 1, Defence 1, standing near the Lumbridge Men.

Before every step, right-click the action-bar cog and choose "Combat Mode: Full manual", so an earlier step cannot leave you in Classic. If Adaptive Strike or Assault is not on your bar, right-click the cog and choose "Auto-setup Action Bar".

1. **Swing size and speed.** Wield the Bronze 2h, attack a Man and watch 10 of your hitsplats.
   - Fixed: a splat about every 1.8 s, each 10 or 20 (rarely 30). The Man takes several hits.
   - Broken: 160-190 about every 3.6 s, or a one-hit kill.
2. **Adrenaline.** In the same fight, watch the adrenaline bar.
   - Fixed: +9 % on each swing.
   - Broken: no change, or two steps per swing.
3. **Classic mode.** Note your adrenaline %. Choose "Combat Mode: Classic" and let 10 swings land. Then choose "Combat Mode: Full manual".
   - Fixed: in Classic, splats still come about every 1.8 s and read 1-2 (Classic's divide-by-ten view). Back in Full manual, the bar shows the % you noted.
   - Broken: slow splats reading 16-19, or the bar grew.
4. **Bare hands.** Unequip the 2h and punch a Man about 20 times.
   - Fixed: most splats are 0, but 1-3 show 10.
   - Broken: every splat is 0.
5. **Unarmed ability.** Still unarmed and fighting, press Adaptive Strike on the bar.
   - Fixed: chat says "Adaptive Strike needs a melee weapon: you are unarmed."
   - Broken: chat says "Attack a nearby creature before using Adaptive Strike."
6. **Wider gear gate.** Wear a leather body and wield the Bronze 2h. Attack a Man and press Adaptive Strike.
   - Fixed: it fires (its own animation and a bigger splat).
   - Broken: "Adaptive Strike currently supports plain metal weapons and armour."
7. **Queueing.** In a fight, reach 25 % or more adrenaline. Press Adaptive Strike, then press Assault within a second.
   - Fixed: Assault's channel starts on the next 1.8 s beat, with no ordinary swing between.
   - Broken: the Assault press is ignored, or an ordinary swing comes first.
8. **The Man's hits.** Wear no armour and count 20 of the Man's splats on you.
   - Fixed, merged build: every splat is 0 or 10, roughly half of them 10, never 100.
   - Fixed, combatmath alone: splats spread over 0-100, about 1 in 20 at 100.
   - Broken: only 0 or 100, about 4 in 10 at 100.
9. **Armour matters.** Put on a bronze full helm, platebody and platelegs, and count 20 more Man splats.
   - Fixed: clearly fewer 10s than in step 8, about a quarter instead of about half (hit chance 51 % instead of 100 %).
   - Broken: the same share as in step 8.
10. **Settings page.** Open Settings > Gameplay. In the combat-mode section, click "Classic Combat Mode", then "Full Manual".
    - Fixed: chat shows "Combat mode: Classic." then "Combat mode: Full manual." The ticks may not redraw.
    - Broken: "This combat mode is not available yet on the local server."
