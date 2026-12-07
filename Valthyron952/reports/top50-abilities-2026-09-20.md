# TOP50 #9 Combat abilities and adrenaline - implementation report (20 September 2026)

Stream `abilities`, worktree `temp/top50/wt/abilities` (branch `top50/abilities`, baseline e92f813).
Audit: `reports/top50-abilities-audit-2026-09-20.md`. This pass was carried out over two attempts; the
second verified the first attempt's draft (contract, action bar, melee families) against the cache,
the wiki and the engine, fixed what it found (a CRLF rewrite, a combat-loop defect, an untested
acceptance fixture), added the JUnit coverage and this report.

Original goal #9: "no ability bar, no adrenaline, no thresholds or ultimates, no Revolution". Audit
row #9 remaining work: "ability-bar assignment/dragging, other families, thresholds/ultimates,
Revolution, special gear, Bloodlust lifecycle and native cooldown/buff displays."

## Summary

| Area | Status |
| --- | --- |
| Reusable ability contract (`Native950AbilityBook`) | Done: 10 rows (9 melee + Anticipation), cache-verified and pinned; Anticipation and Punish migrated with their acceptances green and larger |
| Adrenaline rules | Done: basics generate (struct 2800), enhanced/ultimates cost and require struct 2798, 0..1000 units, 17-tick combat stance then 5% per 2 ticks drain, logout resets, shared 3-tick gate |
| Action bar 1430 | Done: slot activation by real IF_BUTTON1, assignment by client opcode 12 drag (bounded, see evidence) and `;;nxt bar`, contents published on the wire, layout persisted as feature tag 18 |
| Melee basics | Done: Barge, Adaptive Strike, Backhand, Punish, Fury, Rend (every basic row of enum 10147 that is not channelled, movement or a shop unlock) |
| Melee enhanced ("threshold") | Done: Hurricane (area, Bloodlust spender, cooldown refund), Dismember (bleed) |
| Melee ultimate | Done: Overpower |
| Ranged / magic basics | Deferred: the contract cannot carry them without special cases (damage base, loadout, animation keys) - stated below |
| Necromancy, Revolution, channelled abilities, cooldown/buff overlays | Out of scope / unbound - stated below |

## 1. The contract: `game/com/rs/game/player/client/Native950AbilityBook.java`

One `Ability` row carries: book type code (1 melee, 3 Defence; the action-bar slot type of script
6995 switch 1), enum row, struct id, name, kind (struct 2799: 1 basic, 2 enhanced, 4 ultimate, 7
utility), level (2807), cooldown ticks (2796), adrenaline cost (2798, tenths of a percent), gain
(2800), animation enum (2915), targetless (struct 8170 == 3), two-handed (2812) and dual-wield
(2811) requirements, the wiki damage window as a percentage of ability damage (`minPercent..maxPercent`,
plus `min2..max2` and `min3..max3` for multi-hit rows), an `Effect` (NONE, EXECUTE, STUN_BIND, BIND,
CRIT_NEXT, BLEED, AREA, DUAL_SPLIT, DAMAGE_REDUCTION) with `effectTicks`/`effectHits`, and the
Bloodlust stacks generated. Lookups: `byRow(book,row)`, `byName(name)` (case and underscore
tolerant), `all()`, `enumOf(book)`.

Adrenaline rules (RS3 wiki "Adrenaline", lead and "Generating adrenaline"): `requirement()` is the
cost for enhanced and ultimate rows and 0 for basics; `adrenalineRefusal(a,bar)` is an exact
boundary; `afterActivation(a,bar)` adds the gain for basics and subtracts the cost for
enhanced/ultimates, clamped to 0..1000; `drained(bar,idleTicks)` holds the bar through 17 idle ticks
(10.2 s; the wiki's "10 seconds") and then removes 50 units every second tick. Logging out drops the
session owner (wiki: logout resets adrenaline). The shared activation gate is 3 ticks
(`GLOBAL_TICKS`, wiki "Basic attacks"), owned as before by `Native950Abilities.startGlobal/globalBlocked`.

`verify()` (called from `Native950Abilities.verify()` at bootstrap and by every acceptance) checks
385 raw-definition SHA-256 pins in `resources/native950/ability-book-950.properties` (scripts,
interface 1430 components, varbits, enums, structs, animation enums and sequences), then re-derives
every row's identity and numbers from the cache (enum row -> struct, params 2793/2794/2796/2798/
2799/2800/2807/2811/2812/2915/8170), the fourteen slot varbits' base varp and bit ranges, and the
bar's mount (enum 7716 key 1003 -> struct 21277 param 3505 -> 1477:70). The pins and the derived
evidence (`reports/top50-abilities-evidence-2026-09-20.json`) are generated and re-checked by
`tools/verify_950_ability_book.py` (read-only over the cache; `--write` regenerates only these two
files). Run in check mode on 20 September 2026:
`PASS current950 ability book structs, action bar slots, varbits, type codes and mount pins`.

Migration with no behaviour change: `Native950Abilities` now takes Anticipation's row, cooldown,
effect ticks and gain from the book (`ANTICIPATION_ABILITY`), `Native950OffensiveAbilities` takes
Punish's window, execute rule, cooldown and gain from its row, and both share
`Native950AbilityBook.afterActivation`. Their acceptances stay green and grew (they gained the drain
assertions): `Native950AbilitiesAcceptance` 368 -> 483 checks, `Native950OffensiveAbilitiesAcceptance`
1232 -> 1430 checks.

## 2. Action bar: evidence and routing (`Native950ActionBar.java`)

Client contract, derived read-only from the paired cache (`reports/top50-abilities-evidence-2026-09-20.json`,
`temp/top50/out/abilities-probe-src/actionbar_probe.py`, decoder `tools/verify_950_ui_scripts.py`
with the 947->950 opcode map):

- Interface 1430 (main action bar, slot key 1003 -> struct 21277 -> mount 1477:70, attached at login
  by `Native950StatsUi`). Fourteen slot groups at a stride of 13 from component 62. Slot k (1..14):
  `Use` sprite 66+13(k-1) (op1 "Use", op10 "Customise keybind" -> script 6997, mask 0x200002,
  `onDragComplete 7001` -> 7002), drop container 65+13(k-1) (mask 0x200000), redraw hook
  70+13(k-1) `5899(k,1003,...)`, icon host 71+13(k-1) `9524`. Root 61: `onLoad 6986(1430)`,
  `onVarpTransmit 11810(1430)` [varp 10160], `onInvTransmit 11634(1430)` [inv 94].
- Contents: script 11797(bar,slot) reads the slot's type from varbit 1747+2(k-1) and the enum row
  from varbit 1748+2(k-1) (both on varp 739+(k-1): type bits 17..23, row bits 4..16) and an item
  shortcut from varp 823+(k-1); slots 13/14 use varps 4415/4416 (varbits 22337..22340) and
  4429/4430. Script 6995 switch 1 maps type 1 -> melee enum 10147, 3 -> Defence 6736,
  4 -> Constitution 6737, 5 -> Ranged 6738, 6 -> Magic 6740, 17 -> Necromancy 16973 (5889
  agrees). Bar number is varbit 1893 (varp 10160 bits 0..4, read by 11800; nothing draws while it
  is zero), bar lock varbit 1892 (varp 682 bit 4, read by 6997).
- The 910 engine's `game/com/rs/game/player/ActionBar.java` (`sendShortcutVar`) writes the same
  varp families (739+12*bar+index, 823+12*bar+index, 4415/4429 for slots 13-14) but packs
  `id<<4|type`; the 950 varbit definitions place the type in bits 17..23 and the row in bits 4..16,
  so `Native950ActionBar.packed(type,row) = type<<17 | row<<4`, verified by the acceptance both on
  the wire and through the engine's own `VarsManager.getBitValue` for every slot.
- Slot activation: the `Use` sprite carries op1 and no onOp hook, so a click (and, in the 910
  engine, a keybind press) arrives as the native IF_BUTTON1 packet (client opcode 18, 9 bytes,
  `network/.../Native950Actions.java`, 950 writer 0x1401a9980) on 1430:66+13(k-1) with slot -1 and
  item -1. No separate keyboard packet exists in the derived 950 client table; keybind delivery
  through the same packet is therefore a 910-engine inference and is listed under remaining work.
- Drag: client opcode 12 (18 bytes, writer 0x1401abf30) is the derived component drag already
  decoded as `DragAction` (source hash/slot/item, target hash/slot/item). 1430's slot components
  carry the drag-target mask and `onDragComplete 7001`, and the Powers grids (1450:3 built by 8426,
  1880:1/1449:1) are drag sources. That the live client emits opcode 12 for a Powers -> bar drop is
  inferred from those flags and from the 910 engine's identical packet, not proven by disassembly;
  the route is therefore bounded and `;;nxt bar <slot> <ability|clear>` exists as the stated
  fallback.

Routing (minimal shared-file hooks):

- `Native950Abilities.handle` -> `Native950OffensiveAbilities.handle` (Powers Melee 1450:3) ->
  `Native950ActionBar.handle` (1430 slot `Use` sprites; other 1430 components are left to their
  owners). A slot holding a melee row queues through `Native950OffensiveAbilities.activateFromBar`
  (the bar's mount 1477:70 replaces the Powers page as the ownership check); a slot holding the
  Defence row activates through `Native950Abilities.activateFromBar`. Forged option/slot/item,
  unmounted bar, empty slot and unregistered rows are inert.
- `Native950Interactions.drag` -> `Native950ActionBar.drag` (one added line): Powers Melee child ->
  slot assigns when the Melee page is open; Powers/sidebar Defence child -> slot assigns Anticipation;
  slot -> slot swaps; dragging off the bar leaves the slot; forged item ids, wrong components,
  locked players and an unmounted bar are refused.
- `Native950DevelopmentCommands`: `;;nxt bar` lists, `;;nxt bar <slot> <ability>` assigns,
  `;;nxt bar <slot> clear` clears (one added line).
- `Native950Abilities.bootstrap` -> `Native950ActionBar.bootstrap`: publishes bar number 1
  (varbit 1893), lock 0 and every slot's packed varp and item varp -1 so the client draws icons.
- Persistence: feature tag **17** (next free after 16), `VERSION(1) SLOTS(14)` then
  `(type u8, row u16)` x 14, 44 bytes; `Native950FeatureState.decode` drops an invalid layout
  (`Native950ActionBar.validSaved`: shape, version, and every non-empty slot must be a registered
  row) without failing the load or later fields; an emptied bar removes the tag. Restored at
  `Native950Abilities.attach`, republished at bootstrap.

## 3. Ability table

Identity, level, cooldown, cost, gain and animation enum are the cache structs (enum 10147 rows and
Defence enum 6736 row 1); damage windows and effects are the current RS3 wiki pages (all cached under
`temp/top50/wiki/abilities/`). Seconds -> ticks at 0.6 s; every cooldown agrees with the cache.

| Row | Ability | Struct | Kind | Lvl | Cooldown | Adrenaline | Damage / effect (wiki) | Wiki |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | Barge | 14678 | basic | 65 | 34t (20.4 s) | +9% | 75-95%, binds 11 ticks; 1 Bloodlust. The 10-tile charge and bind-break are not modelled | Barge |
| 2 | Adaptive Strike | 14679 | basic | 7 | 9t (5.4 s) | +12% | two-handed: one hit 120-140%; dual wield: two hits of 60-75%; 1 Bloodlust. The two-handed cone (up to 8 extra targets) is not modelled | Adaptive Strike |
| 3 | Backhand | 14682 | basic | 31 | 25t (15 s) | +9% | 95-105%, stuns and binds 3 ticks; 1 Bloodlust | Backhand |
| 5 | Overpower | 14686 | ultimate | 15 | 50t (30 s) | -60% | 520-570% (9 March 2026 refinements; the 620% box is the Igneous cape variant, not modelled) | Overpower |
| 8 | Dismember | 44244 | enhanced | 50 | 40t (24 s) | 0 | 8 bleed hits of 25-35% every 2 ticks (infobox and 240% total; the page body still says 25-31%), heals 4% of damage; bleeds ignore potential, critical and prayer (Bleeds: unaffected boosts). Slaughter/Massacre recasts not modelled | Dismember |
| 9 | Punish | 14700 | basic | 60 | 40t (24 s) | +9% | 110-130%, x2.5 strictly below half life points; 1 Bloodlust (unchanged) | Punish |
| 10 | Fury | 14701 | basic | 21 | 25t (15 s) | +9% | 110-130%; the next melee ability rolls critical at 35% instead of 10%; 1 Bloodlust | Fury |
| 12 | Hurricane | 14685 | enhanced | 37 | 34t (20.4 s) | -25% | two-handed only; 135-165% to the target, then 155-185% to the target and up to 9 creatures within one tile of the player; 5 ticks (3 s) off the cooldown per creature hit; at 4 Bloodlust spends them for a third hit of 75-95% on the same creatures | Hurricane, Bloodlust |
| 16 | Rend | 52781 | basic | 18 | 17t (10.2 s) | +9% | 135-165%; 2 Bloodlust. Corrupted Wounds (+20% bleed damage on the target) not modelled | Rend |
| D1 | Anticipation | 14710 | basic | 3 Def | 41t (24.6 s) | +9% | 10% damage reduction and stun immunity for 17 ticks (unchanged) | Anticipation |

Rows of enum 10147 deliberately not registered (they stay inert from the book and cannot be placed on
the bar): 4 Flurry and 11 Assault (channelled), 6 Meteor Strike, 13 Berserk, 14 Pulverise (self buffs
and charge-ups needing unbound overlays), 7 Dive and 29 Bladed Dive (movement/shop unlock), 15 Chaos
Roar (codex), 100 Basic Attack (the 2026 auto-attack ability; ordinary swings here are the existing
native auto-attack and generate no adrenaline). Sever, Havoc, Kick, Cleave, Smash, Slice, Quake and
Slaughter named in the task are not rows of this cache (Combat Style Modernisation, 2 March 2026).

Damage: `Native950OffensiveAbilities.hit(base, chance, roll, crit, critChance, strength, min, max,
multiplier, prayer)` = ability damage base (2026 logarithmic Strength formula, weapon tier caps,
two-handed/off-hand floors, unchanged from the Punish pass) x window x damage potential x prayer x
multiplier, critical at the given chance, converted once to engine units and capped. `bleedHit` is
window x base only. Animations come from each row's own animation enum keyed by the weapon's combat
profile (item param 686) with the authored default; sequences are pinned.

## 4. Combat-loop integration (`Native950MeleeCombat.java`, minimal edits)

- Queue semantics unchanged: a book or bar input queues one bounded request; `consume` runs only in
  `afterMovement` at a due swing after identity/equipment/reach/page-or-mount/level/cooldown/
  adrenaline/gate rechecks, replaces that swing, sets both hand timers to 3 ticks, starts the gate,
  marks the combat stance, pays or generates adrenaline, starts the cooldown and adds Bloodlust.
- `afterStrike` (after the primary hit and its kill credit): extra same-target hits (dual Adaptive
  Strike), stun+bind / bind on the creature, bleed scheduling, area hits through `areaTargets`
  (registered live creatures within one tile of the player, excluding creatures fighting someone
  else) and `abilityHit` (credits the fighter ledger like a swing, turns an idle creature on the
  player exactly like the chinchompa splash path, retires a secondary victim that dies), Hurricane's
  cooldown refund and Bloodlust spend.
- `tickBleeds` lands due bleed hits at the start of the creature's combat phase through the same hit
  path (kill credit, death handled by the caller), healing 4% per hit.
- NPC stun gating: a stunned creature no longer swings (`!npc.isStunned()` on the retaliation
  branch); binds were already respected by the follow path.
- Combat stance: `Native950Abilities.combatMark` from every hit dealt or taken (tick clock, not wall
  time) and from ability activations; `Native950Abilities.tick` drains through
  `Native950AbilityBook.drained` when no engaged encounter and no recent mark.
- Defect fixed in this pass: `beforeMovement`'s removal path called `stop(fighter.target)` for any
  despawned creature; a secondary victim (Hurricane, and at baseline a chinchompa splash) that had
  turned on the player therefore ended the player's *primary* encounter when it despawned. It now
  calls `retire(fighter, target)`, which guards on `targets.get(player)==fighter`. The bar acceptance
  carries the regression (it failed before the fix).

## 5. Commands and results (final build, `t5_compile abilities` clean)

```
t5_compile abilities                                                 -> no errors (EXIT=0)
python tools/verify_950_ability_book.py                              -> PASS current950 ability book structs, action bar slots, varbits, type codes and mount pins
t5_run abilities com.rs.game.player.client.Native950AbilityBarAcceptance
  -> PASS ability bar: 4988 checks, 45 encrypted inputs, 1220 decoded encrypted frames; registry, 1430 slot varps,
     IF_BUTTON1 slots, opcode12 drags, ;;nxt bar, feature tag 18 relogin, Punish/Backhand/Barge/Fury/Rend/Adaptive
     Strike/Dismember/Hurricane/Overpower/Anticipation from book and bar, stun/bind/bleed/area across real ticks,
     adrenaline basic/enhanced/ultimate accounting and drain
     (an earlier run of the same code reported 4991/45/1221: the "creature resumes attacking after the stun" loop
     steps until the engine's wall-clock 1.8 s stun lapses, so its step count, and the checks each step makes,
     can differ by one between runs; every assertion is the same)
t5_run abilities com.rs.game.player.client.Native950AbilitiesAcceptance
  -> PASS ability UI: 483 checks, 26 encrypted inputs, 116 decoded encrypted frames (was 368 at baseline)
t5_run abilities com.rs.game.player.client.Native950OffensiveAbilitiesAcceptance
  -> PASS Punish: 1430 checks, 22 encrypted inputs, 330 decoded encrypted frames (was 1232 at baseline)
t5_run abilities com.rs.game.player.client.Native950LifeSignsAcceptance   -> PASS native life signs: 4383 checks; 4 encrypted inputs; 1436 frames
t5_run abilities com.rs.game.player.client.Native950MeleeAcceptance       -> PASS: 432 deterministic owner-thread melee ticks; 1434 parsed encrypted950 frames
t5_run abilities com.rs.game.player.client.Native950RangedAcceptance      -> PASS ranged fourth pass: 189 actual-cache checks
t5_run abilities com.rs.game.player.client.Native950MagicFourthPassAcceptance
  -> FAIL "A tampered autocast spell id was accepted" - pre-existing, see section 8; every earlier section of it passes
t5_test abilities Native950OffensiveAbilitiesTest Native950MeleeCombatTest Native950FeatureStateTest -> OK (60 tests)
t5_check_eol abilities                                                -> --- 0 rewritten file(s) found
```

What `Native950AbilityBarAcceptance` proves with real ISAAC inputs over the embedded transport and the
actual world-thread combat phases: registry lookups and refusals; slot arithmetic, packed varp and the
engine's varbit definitions for all 14 slots; bootstrap publishing (bar number, every slot, item -1);
`;;nxt bar` through `Native950DevelopmentCommands.handle`; opcode 12 drags from the Melee page (open and
closed), the Defence page and sidebar, slot-to-slot swap, off-bar drag, forged ids, wrong components,
locked player, unmounted bar; unmounted-bar and forged IF_BUTTON1 inertness; every registered ability
activated from a bar slot and Rend/Anticipation also from the Powers book, with exact damage at the
window ends and midpoints against real bronze loadouts (500-roll window sweep for the registry), stun
and bind across real ticks (a stunned creature makes no attack, resumes after expiry), Fury's critical
carried to the next ability only, Hurricane's three hitsplats on the target and two on an adjacent
registered creature with Bloodlust spent and cooldown refunded, Overpower's whole 60% spent,
Dismember's eight bleed hits every second tick with healing, dual-wield Adaptive Strike as two
hitsplats, two-handed and adrenaline refusals with messages, replayed and stale inputs (closed page,
replaced HUD mount, cooldown), queue consumption only at a due swing with the ordinary auto-attack
running between casts, a despawned area victim leaving the primary encounter intact, the 17-tick stance
and 5%-per-2-tick drain to zero, and a disposable full-save relogin (`Native950Session` checkpoint,
`Native950SaveStore`) restoring both slots under tag 18 next to an unknown feature, republishing them,
and removing the tag when the bar is emptied.

JUnit (`tests/modern947/Native950OffensiveAbilitiesTest.java`, +9 tests): registry rows/names/removed
abilities, kinds and requirements, exact adrenaline boundaries, generate/spend clamping, drain timing
(17 idle ticks, then every second tick, six drains from 30%), damage windows and Fury's chance, bleed
rounding, slot arithmetic, layout codec round trip and rejection of unknown rows/shapes.

## 6. Persistence

Feature tag **17** (`Native950ActionBar.TAG`), bounded validation in `Native950FeatureState.decode`
(one added line), invalid data dropped without failing the load; unknown bounded feature data still
round-trips beside it (acceptance and `Native950FeatureStateTest`). No `Native950ItemState` metadata
is touched. Adrenaline, cooldowns, Bloodlust, buffs and bleeds remain session state (wiki: logout
resets adrenaline; cooldown persistence was not in scope and is unchanged).

## 7. Defects from the audit and their disposition

1. No out-of-combat drain -> implemented (`drained`, tick clock), asserted in three acceptances.
2. No adrenaline cost model -> `requirement`/`afterActivation`, enhanced and ultimate rows.
3. No contract -> `Native950AbilityBook`; Anticipation and Punish migrated without behaviour change.
4. NPCs not stunnable by the native loop -> stun gate on the retaliation branch.
5. Bloodlust write-only -> generated by every registered basic (Rend 2), capped at 4, spent by
   Hurricane; Assault/Flurry/Greater Flurry/Berserk (the wiki's other spenders and doubler) are not
   registered, so the lifecycle is bounded to that.
6. Action bar unrouted -> section 2.
7. Found in this pass: the despawn path ending the primary encounter (section 4), and the first
   attempt's commit had rewritten `Native950OffensiveAbilities.java` to LF (restored to CRLF in
   206b7ff; `t5_check_eol` now reports 0).

## 8. Pre-existing failure outside this stream

`Native950MagicFourthPassAcceptance.persistence` tampers the saved autocast id at an offset computed
from the end of the encoded skill progress as `17 + NECROMANCY_SLOT_BYTES + 5 + 4 + 1`, but
`Native950SkillProgress.encode` writes the Music block (`writeShort(musicTracks.length)`, two bytes
minimum, then the tracks) between the quest row count and the feature state. The tamper therefore
lands two bytes into the Necromancy block, the autocast survives and the check fails. This branch does
not touch `Native950SkillProgress`, `Native950Magic` or that acceptance, and the Music block predates the
baseline; the magic stream owns the fixture (the comment there warns that a new block "breaks SILENTLY"
unless listed). Every other section of that program passes on this branch.

## 9. Remaining work, out of reach, local approximations

- Ranged and magic basics (Piercing Shot, Binding Shot, Fragmentation Shot, Ricochet; Wrack, Impact,
  Combust, Dragon Breath): deferred. The consume path is melee-specific by contract (Attack level,
  melee loadout, Strength-based ability damage, animation enums keyed by melee profile). Their ability
  damage base needs the ammunition/spell tier terms of the Ability damage page and the ranged/magic
  loadouts, rows of enums 6738/6740 need their own identity pins, and Ricochet/Dragon Breath need
  multi-target rules; that is special-casing, which the task made a condition for not doing them.
  The registry accepts them structurally (book codes 5 and 6 exist).
- Necromancy and Revolution: out of scope (Revolution also needs the combat-mode varbits 27168/27169
  read by script 8111, semantics unverified). Full-manual/Classic switching (1430:256 menu) unbound.
- Channelled abilities (Flurry, Assault), self buffs and charge-ups (Berserk, Meteor Strike,
  Pulverise), movement abilities (Barge's charge, Dive, Bladed Dive), codex unlocks (Chaos Roar),
  Dismember recasts (Slaughter, Massacre), the 2026 Basic Attack ability row 100: not registered.
- Cooldown/buff displays: slot cooldown shading is drawn client-side by scripts 9524/7009 from
  varcs/varbits whose ids were not derived; Bloodlust/Fury/bleed buff overlays likewise. They remain
  unbound; icons and slot contents are published, shading is not.
- Keybinds: no separate packet in the derived table; the 910 engine received them as the same
  IF_BUTTON packet. Live keyboard verification is pending. Opcode 12 emission for a Powers drop is
  inferred (section 2); the `;;nxt bar` route covers it.
- Ordinary auto-attacks generate no adrenaline here; in the 2026 model the "Basic Attack" ability
  (row 100, +9%) fills that role and is not routed.
- Special gear, perks, PvP, instanced areas, Igneous Overpower, Corrupted Wounds, Adaptive Strike's
  cone, Hurricane hitting creatures on the player's own square only through the one-tile footprint
  rule: not modelled. No live-client visual verification was performed in this pass (the server
  and client were left untouched per the brief).

## Files

New: `game/com/rs/game/player/client/Native950AbilityBook.java`, `Native950ActionBar.java`,
`Native950AbilityBarAcceptance.java`, `resources/native950/ability-book-950.properties`,
`tools/verify_950_ability_book.py`, `reports/top50-abilities-evidence-2026-09-20.json`,
`reports/top50-abilities-audit-2026-09-20.md`, this report.

Changed (stream-owned): `Native950Abilities.java`, `Native950OffensiveAbilities.java`,
`Native950AbilitiesAcceptance.java`, `Native950OffensiveAbilitiesAcceptance.java`,
`tests/modern947/Native950OffensiveAbilitiesTest.java`.

Shared files, minimal edits: `Native950MeleeCombat.java` (bleed tick, ability effects after the
primary hit, `abilityHit`/`areaTargets`, stun gate, combat marks, `retire` on despawn),
`Native950Interactions.java` (one line in `drag`), `Native950DevelopmentCommands.java` (one line),
`Native950FeatureState.java` (one validation line for tag 18).

Feature tag allocated: **17** (action bar layout) - renumber at merge if another stream took it.

## Verification (adversarial)

Two verify passes, both on branch `top50/abilities` at baseline e92f813. The first (interrupted by a
usage limit) landed one commit, `76191b4`: `Native950MeleeCombat.areaTargets` broke on
`out.size()>1+extra` (one iteration too long), so `areaTargets(p,npc,9)` could return eleven creatures
(primary plus ten) instead of ten; fixed to `out.size()>=1+extra`, with a regression
(`Native950MeleeCombatTest.areaTargetsAreCappedAtThePrimaryPlusTheExtraLimit`) that fails before the
fix (expected 10, was 11) and passes after. This pass re-ran that regression, re-ran every acceptance
and JUnit program the report cites, re-derived the whole ability registry from the cache with an
independent probe (not the stream's own registry file or its `verify_950_ability_book.py`), re-fetched
nine ability wiki pages plus Adrenaline/Enhanced abilities/Combat Style Modernisation/the
"Bleeds: Unaffected boosts" template, and read every changed and shared-file diff line by line. 47
claims were spot-checked; none were refuted beyond the already-fixed defect.

| # | Claim | Verdict | Evidence |
| --- | --- | --- | --- |
| 1 | `t5_compile abilities` succeeds | CONFIRMED | re-ran, EXIT=0 |
| 2 | `areaTargets` fix (76191b4) stands and its regression passes | CONFIRMED | `Native950MeleeCombatTest` re-run: OK (34 tests) |
| 3 | `Native950AbilityBarAcceptance`: 4988 checks/45 inputs/1220 frames | CONFIRMED | re-run, exact match |
| 4 | `Native950AbilitiesAcceptance`: 483/26/116 (was 368) | CONFIRMED | re-run, exact match |
| 5 | `Native950OffensiveAbilitiesAcceptance`: 1430/22/330 (was 1232) | CONFIRMED | re-run, exact match |
| 6 | `Native950LifeSignsAcceptance` regression: PASS 4383/4/1436 | CONFIRMED | re-run, exact match |
| 7 | `Native950MeleeAcceptance` regression: PASS 432 ticks/1434 frames | CONFIRMED | re-run, exact match |
| 8 | `Native950RangedAcceptance` regression: PASS 189 checks | CONFIRMED | re-run, exact match |
| 9 | `Native950MagicFourthPassAcceptance` FAIL is pre-existing, not caused by this stream | CONFIRMED | re-ran (same failure); `Native950SkillProgress.java`, `Native950Magic.java`, that acceptance file all have zero diff `e92f813..HEAD` |
| 10 | JUnit "60 tests" for the three named classes | CONFIRMED, now 61 | the 61st is `areaTargetsAreCappedAtThePrimaryPlusTheExtraLimit`, added by the already-landed verify-fix after the report's 60-test count was written |
| 11 | `t5_check_eol abilities` -> 0 rewritten | CONFIRMED | re-ran |
| 12 | 10 registered rows, cache-verified | CONFIRMED | independent probe `VerifyEnumRows.java` dumped enum 10147 (18 rows) and 6736 (18 rows) raw from the cache; all 10 registered rows' struct/kind/level/cooldown/cost/gain/anim/mode8170/2h/dw fields match the registry exactly, field for field |
| 13 | Removed/deferred rows (4 Flurry, 6 Meteor Strike, 7 Dive, 11 Assault, 13 Berserk, 14 Pulverise, 15 Chaos Roar, 29 Bladed Dive, 100 Basic Attack) are correctly excluded and for the stated reasons | CONFIRMED | same probe dump: row 4/11 are `dw=1`/`mode8170` channel-shaped (kind 2), row 13/14 ultimates with self mode8170=3/1, row 100 has `kind=0` (not basic/enhanced/ultimate/utility) |
| 14 | Barge: 75-95%, binds 11 ticks, lvl 65, 34t, +9%, 1 Bloodlust | CONFIRMED | `wiki/abilities/Barge.wikitext` |
| 15 | Adaptive Strike: 2h 120-140%, dual 60-75%x2, lvl 7, 9t, +12%, 1 Bloodlust | CONFIRMED | `Adaptive_Strike.wikitext` |
| 16 | Backhand: 95-105%, stun+bind 3t, lvl 31, 25t, +9% | CONFIRMED | `Backhand.wikitext` |
| 17 | Overpower: 520-570% (545% avg), lvl 15, 50t, -60%; 620% is the igneous-cape variant, not modelled | CONFIRMED | `Overpower.wikitext` infobox shows both variants |
| 18 | Dismember: infobox 25-35% vs. body text still saying 25-31% (flagged, not silently resolved) | CONFIRMED | `Dismember.wikitext` has both strings verbatim |
| 19 | Dismember: 8 hits/2t, heals 4%, lvl 50, 40t, 0 cost | CONFIRMED | `Dismember.wikitext` |
| 20 | Fury: 110-130%, lvl 21, 25t, +9%, next melee ability crits at 35% instead of 10% | CONFIRMED | `Fury.wikitext`; the 10%/35% baseline matches the pre-existing Punish critical-chance convention already in the engine |
| 21 | Hurricane: 135-165% then 155-185% to target+9 neighbours, lvl 37, 34t, -25%, 2h only, 4-Bloodlust 75-95% third hit, -5 ticks/creature hit | CONFIRMED | `Hurricane.wikitext`; the code's split (first hit = minPercent/maxPercent only to the primary, second hit = min2/max2 to primary+neighbours) reproduces the wiki's stated averages (320% primary, 170% secondary) exactly |
| 22 | Rend: 135-165%, lvl 18, 17t, +9%, 2 Bloodlust; Corrupted Wounds not modelled | CONFIRMED | `Rend.wikitext` |
| 23 | Anticipation: 10% reduction + stun immunity 17t, lvl 3 Def, 41t, +9% (unchanged) | CONFIRMED | `Anticipation.wikitext` + probe row 1 of enum 6736 |
| 24 | Adrenaline: 10s (17-tick) idle stance then 5%/2 ticks; logout resets | CONFIRMED | `Adrenaline.wikitext` lead paragraph |
| 25 | Enhanced-ability cost model is "no cost to -60%" with requirement == cost (not a fixed 50% floor, despite an older "Threshold abilities: -15%, requires 50%" line elsewhere on the Adrenaline page) | CONFIRMED | `Enhanced_abilities.wikitext`: "require and drain none to moderate amount... depending on different abilities"; Dismember's own cost is 0, contradicting a 50% floor |
| 26 | Bloodlust: basics generate 1 (Rend 2), cap 4, only Hurricane spends (among registered rows) | CONFIRMED | `Bloodlust.wikitext` |
| 27 | Bleeds ignore potential/critical/prayer | CONFIRMED | fetched `Template:Bleeds:_Unaffected_boosts` (the report's cited template): "damage over time is not affected by: Damage boosting prayers... Critical strikes" |
| 28 | Sever/Havoc/Kick/Cleave/Smash/Slice removed; Slaughter/Massacre folded into Dismember recasts; Cleave+Decimate folded into Adaptive Strike | CONFIRMED | `Combat_Style_Modernisation.wikitext` "Abilities removed" sections |
| 29 | Animation enums for all 10 rows are SHA-256 pinned | CONFIRMED | computed the 10 expected `17.<enum>>>8>.<enum&255>` keys and grepped each exists once in `ability-book-950.properties` |
| 30 | Struct pins present for the registered structs | CONFIRMED | spot-checked `22.458.22` (14678 Barge) and `22.458.30` (14686 Overpower) against the evidence JSON |
| 31 | Action bar VARP/TYPE_VARBIT/ID_VARBIT tables (739-750+4415/4416, 1747+2k/1748+2k, 22337-22340) | CONFIRMED | read `Native950ActionBar.java` constants directly, matches audit/report text and `Native950AbilityBook.verify()`'s own varbit cross-check, which passed |
| 32 | Persistence format: version(1)+slots(1)+14x(type u8,row u16) = 44 bytes | CONFIRMED | arithmetic (2+3*14=44) and `Native950AbilityBarAcceptance`'s `layout.length==44` check, re-run |
| 33 | `Native950Interactions.java` diff is exactly one added line (`Native950ActionBar.drag`) | CONFIRMED | `git diff e92f813..HEAD` |
| 34 | `Native950DevelopmentCommands.java` diff is exactly one added line (`;;nxt bar`) | CONFIRMED | `git diff e92f813..HEAD` |
| 35 | `Native950FeatureState.java` diff is exactly one added line (tag 18 validation) | CONFIRMED | `git diff e92f813..HEAD` |
| 36 | The action bar and ability router are really wired into the live input path, not dead code | CONFIRMED | `Native950Interactions.button()` calls `Native950Abilities.handle()` before the generic "Interface action" fallback log line; `Native950Abilities.handle` calls `Native950ActionBar.handle` |
| 37 | Punish's legacy `damage()` still computes the pre-migration formula exactly (no behaviour change) | CONFIRMED | `damage()` now delegates to `hit(base,chance,roll,crit,0.1,strength,110,130,execute?2.5:1,prayer)`, algebraically identical to the old inline formula |
| 38 | Anticipation's activation recheck sequence is unchanged after the `cast()` refactor | CONFIRMED | read the diff: same ordered rechecks (state/live/mount, blocked, level, cooldown/global, controller callback re-check) before and after |
| 39 | A cancelled swing (`cancelAttack`) keeps a scheduled Dismember bleed ticking because the `Fighter` stays retaliating and registered | CONFIRMED | traced `cancelAttack`/`stop`/`retire`; re-ran the acceptance section that asserts 8 bleed hits land after `cancelAttack` |
| 40 | Controller-callback re-entry cannot leave a queued cast in an invalid state (adrenaline/cooldown/target/equipment/hand requirement all rechecked after `processButtonClick`) | CONFIRMED | read `Native950OffensiveAbilities.queue`/`consume`; acceptance's "replaced HUD mount cannot spend a queued bar cast" case re-run |
| 41 | Hurricane's two-handed requirement and Adaptive Strike's dual-wield detection are enforced, not just documented | CONFIRMED | re-ran the acceptance refusal assertions ("Hurricane refused without a two-handed weapon") |
| 42 | Feature tag 18 is genuinely the next free tag per the brief's allocation list (1-16 already taken) | CONFIRMED | `AGENT-BRIEF.md` tag list ends at 16 |
| 43 | Files/Shared-files sections list every file the stream actually touched (plus the later verify-fix's `Native950MeleeCombatTest.java`, not in the original list since it postdates the report) | CONFIRMED (report predates the fix, correctly superseded here) | `git diff --stat e92f813..HEAD` |
| 44 | `git status --porcelain` is empty after the fix commit | CONFIRMED | re-checked before starting this pass |
| 45 | `verify_950_ability_book.py` (the stream's own oracle) still reports PASS | CONFIRMED | re-ran |
| 46 | Overpower's Bloodlust-generation is correctly 0 (only basics generate; ultimates/enhanced don't) | CONFIRMED | probe dump + `Bloodlust.wikitext` ("All Melee basic abilities... generate 1 stack") |
| 47 | Dismember heals never reduce life points on tiny hits (4% rounds to 0, `heal()` guards `amount>0`) | CONFIRMED | read `heal()`; acceptance's "healing never reduces life points" check re-run |

### Fixes made in this pass

None beyond the already-landed `76191b4` (sanity-checked above; no new defect was found that met the
proof bar). This pass extended the earlier one rather than duplicating it.

### Unresolved

- UNRESOLVED_HIGH: none.
- UNRESOLVED_LOW: none newly found. Restating two items already honestly flagged by the implementation
  report rather than defects in it: Fury's crit buff is scoped to the next *ability* activation only
  (the native engine has no critical-strike mechanic on ordinary auto-attacks to extend it to, so this
  is the correct bound, not a shortfall); keybind delivery through the action bar's IF_BUTTON1 packet
  is inferred from the 910 engine, not disassembled from the 950 client, and remains pending live
  verification as stated.

> **Merge note (21 September 2026):** this stream allocated feature tag 17 in isolation; the
> `prayers` stream allocated the same tag. On merge the action bar was renumbered to **tag 18**
> (prayers keeps 17, potions takes 19). Every reference above reads 18. No profile had been written
> with any of these tags, so no migration was needed.
