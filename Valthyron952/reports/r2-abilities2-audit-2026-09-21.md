# Round 2 stream `abilities2` - audit of #9 Combat abilities and adrenaline (21 September 2026)

Worktree `temp/top50/wt/abilities2`, branch `r2/abilities2`, baseline **bf168e8**.
Specification: section 9 ("Remaining work, out of reach, local approximations") of
`reports/top50-abilities-2026-09-20.md`, plus the round-2 prompt. Quests are out of scope this round.

Every claim below is derived from the paired 950 cache with `temp/top50/out/abilities2-probe-src/`
(`AbilityEnumDump.java`, `cs2dump.py`, `cs2sw.py`, `comp1430.py`, `scanvar.py`, `scanstr.py`,
`varbits.py`, all read-only) or from the RS3 wiki pages cached under `temp/top50/wiki/abilities/`.

## (a) Defects in the delivered scope

1. **`Native950OffensiveAbilities` is melee-only by construction.** `queue`/`consume` read
   `Skills.ATTACK` for the level gate, `Native950MeleeLoadout.of(p)` for the hand requirement,
   `Native950MeleeCombat.offensiveTarget` only admits `gear.melee!=null`, the damage base is the
   Strength form of the Ability-damage formula and the animation key is the melee weapon's
   `Native950MeleeWeapons.Profile.struct`. The type codes 5 (Ranged) and 6 (Magic) exist in
   `Native950AbilityBook` but nothing can carry a row of either.
2. **`Native950MeleeCombat.abilityHit` hard-codes `Hit.HitLook.MELEE_DAMAGE` and credits
   `Native950CombatStyles.MELEE`.** A ranged or magic ability's secondary hits would be painted and
   paid as melee.
3. **`areaTargets` measures from the player only, at a fixed one-tile radius.** Ricochet (5 tiles
   from the *target*) and Dragon Breath (a 3x3 around the *target*) cannot be expressed.
4. **The previous pass recorded varbits 27168/27169 as "combat-mode varbits, semantics unverified".
   They are not combat mode in the sense assumed.** Both are single bits of the settings varp 3680
   (27168 = bit 20, 27169 = bit 21, decoded from index 2 group 69). Script 9953 gates on them with
   the client's own strings: `getvarbit 27168 == 1` yields "Action unavailable in Classic Combat
   Mode.", `getvarbit 27169 == 1` yields "Action unavailable in Classic Interface Mode." So
   **27168 is the Classic (Legacy) combat-mode flag** and **27169 is the Classic interface-mode
   flag**. Script 8111 agrees: when 27168 is 1 it hides 1430:254, 1430:61 and 1430:268 (the whole
   action bar), and 27169 shifts the bar's width by 14 px. Neither varbit distinguishes Full manual
   from Revolution, because Revolution is server-side behaviour, not a client display state.
5. **The previous pass recorded slot cooldown shading as "drawn client-side from varcs/varbits whose
   ids were never derived".** That is wrong in a recoverable way: 1430 component `71+13(k-1)` carries
   `onLoad = [9524, <self>, 2, -1]`, and script 9524 then 9525 takes the *third argument* as the
   progress value. 9525 returns immediately when it is `<= 0`, skips the arc when it is `> 100`, and
   stores it in varc 3996 as the animation target that script 9526 walks varc 3995 up to, testing
   `== 100` for "complete". The varcs 3994/3995/3996 are the client's own scratch state; the value is
   supplied by whoever runs the script. So the overlay is a **server-runnable CS2 call**, not an
   underived varbit.

## (b) Missing content the framework can support

1. **Ranged basics.** Enum 6738 rows present in this cache (dumped with full struct params):
   1 Piercing Shot (14663, lvl 13, cd 5t, +90, anim 10112, 8170=1), 2 Binding Shot (14664, lvl 31,
   cd 25t, +90, anim 6714, 8170=1), 5 Ricochet (14668, lvl 67, cd 17t, +90, anim 10113, 8170=2),
   11 Galeshot (52799, lvl 58, cd 34t, +90, anim 10143). **Fragmentation Shot is not a row of enum
   6738 in this cache** - like Sever/Havoc/Kick for melee it did not survive Combat Style
   Modernisation, so it is a documented absence, not a deferral.
2. **Magic basics.** Enum 6740 combat rows (category param 5542=7): 3 Impact (14727, lvl 31, cd 25t,
   +90, anim 10089, 8170=1), 4 Chain (14728, lvl 51, cd 17t, +90, anim 10090, 8170=2), 5 Combust
   (14729, lvl 38, cd 30t, +90, anim 10085, 8170=1, 5335=1), 6 Dragon Breath (14730, lvl 19, cd 12t,
   +90, anim 6735, 8170=4), 165 Sonic Wave (19342, lvl 6, cd 25t, +90, 8170=1), 166 Concentrated
   Blast (19343, channelled: 2801=1). **Wrack is not a row of enum 6740 in this cache** - same
   documented absence.
3. **The Powers Ranged and Magic pages.** `resources/native950/navigation-950.properties` gives the
   Powers menu pages: 2.1 Melee face 1450, 2.2 Ranged face 1456, 2.3 Magic face 1459, 2.5 Defensive
   face 1880. Script 8423 (called by 8422, which each page's root component runs onLoad) switches on
   the page's first component hash and stores the *grid* component: 1450:0 gives grid 1450:3 (the
   value the melee route already uses), 1456:7 gives grid **1456:1**, 1459:7 gives grid **1459:1**,
   1880:7 gives grid **1880:1** (the value the Defence route already uses). The two already-correct
   cases validate the derivation.
4. **The combat-mode menu.** Component 1430:256 carries ops
   "Action Bar Settings", "Auto-setup Action Bar", "Clear Action Bar", "Share Action Bar", "---",
   "Combat Settings", "Combat Mode: Full manual", "Combat Mode: Revolution", "Combat Mode: Classic"
   with option mask 0x2003FE (ops 1..9 enabled) and **no client-side onOp hook**, so ops 7, 8 and 9
   reach the server as ordinary IF_BUTTON7/8/9. That is the whole binding Revolution needs on the
   input side; the display side is varbit 27168 (Classic on/off) per (a)4.
5. **Revolution itself** ("Revolution automatically triggers the first available compatible ability
   on the action bar, and can access any number of slots in the bar" - Revolution). Server-side, on
   top of the existing queue.
6. **Cooldown overlays** per (a)5.

## (c) Out of reach, and why

1. **`Basic Attack`, enum row 100** (melee struct 49531, ranged struct 52795). The row exists but
   carries only `2793` (row), `2794` (name), `2799=0`, `2802` (sprite), `2806` (category), `5542`,
   `8120` (icon) and `8170=1`. It has **no `2800` adrenaline gain, no `2796` cooldown, no `2807`
   level and no `2915` animation enum** - the params every registered row is verified against.
   The client row is an action-bar icon placeholder, not an ability definition. Routing it would mean
   inventing the +9% gain, so it stays unrouted and auto-attacks keep generating no adrenaline. Both
   dumps are in `temp/top50/out/abilities2-enumdump.txt`.
2. **Channelled abilities** (melee 4 Flurry, 11 Assault; ranged 4 Snipe, 7 Rapid Fire; magic 7
   Asphyxiate, 166 Concentrated Blast; 169 Smoke Tendrils). They are marked by struct param
   `2801=1` with `8884`/`8885` hit counts, and they occupy the player for several consecutive ticks
   while the client keeps the channel bar. The native loop consumes one queued request at one due
   swing and hands the tick back; there is no channel state, no per-tick interrupt rule and no
   verified client channel frame. Not registered.
3. **Self buffs and charge-ups** (13 Berserk, 6 Meteor Strike, 14 Pulverise, magic 164 Sunshine,
   1 Runic Charge, ranged 10 Death's Swiftness, 19 Imbue: Shadows). They need the buff-bar overlay,
   which is a separate interface family that is not bound, and their effect is a multiplier on
   damage the engine has no hook for. Not registered.
4. **Movement abilities** (melee 7 Dive, 29 Bladed Dive; ranged 3 Escape; magic 2 Surge). They move
   the player along a validated path; the engine has `isNative950ForceMovementActive` but no verified
   client force-movement frame for an ability. Not registered. (Barge's own 10-tile charge is already
   documented as not modelled.)
5. **Dismember recasts (Slaughter, Massacre)** are not rows of enum 10147 at all; Dismember carries
   `8366=1` instead. Nothing to register.
6. **Necromancy** (enum 16973): explicitly out of scope.
7. **The Combat Settings sub-interface** (op 6 of 1430:256) that chooses how many bar slots
   Revolution uses and which ability kinds it triggers is a separate unbound interface. Revolution's
   slot count and kind filter therefore need a server-side default and a bounded command.

## Plan (priority order)

1. Generalise the contract: a style dimension on every row (requirement skill, loadout, ability
   damage base, animation key), so no ranged or magic row is a special case.
2. Register the ranged and magic basics of (b)1 and (b)2 with their own identity pins; add the
   multi-hit, chain and cone effect kinds the rows need.
3. Route the Powers Ranged and Magic pages and the bar slots of type 5 and 6.
4. Combat mode plus Revolution from 1430:256 ops 7/8/9 and varbit 27168.
5. Cooldown overlays through script 9524.
6. Report every absence and bound in (c) honestly.
