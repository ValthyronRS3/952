# TOP50 #9 Combat abilities and adrenaline - stream audit (20 September 2026)

Stream `abilities`, worktree `temp/top50/wt/abilities`, baseline e92f813. This audit compares the
implemented Anticipation/Punish routes against the audit row, the original goal ("no ability bar,
no adrenaline, no thresholds or ultimates, no Revolution") and the current cache/wiki, before any
implementation.

## What exists at baseline

- `Native950Abilities` (Anticipation, Powers Defence 1880:1 and sidebar 1449:1): session-owned
  adrenaline (varp 679, 0..1000), 41-tick cooldown, 17-tick 10% reduction/stun immunity, shared
  3-tick activation gate (`globalUntil`), death reset and life-sign resurrection hooks.
- `Native950OffensiveAbilities` (Punish, Powers Melee 1450:3 child 9): queued request consumed only
  in `Native950MeleeCombat.afterMovement` at a due attack with identity/equipment/reach rechecks,
  2026 logarithmic ability-damage base, 110-130% window, 2.5x below half life points, 90/1000 gain,
  40-tick cooldown, one Bloodlust stack per cast (capped at 4, never spent).
- Acceptances: `Native950AbilitiesAcceptance` (368 checks/35 inputs) and
  `Native950OffensiveAbilitiesAcceptance` (1232 checks/21 inputs); JUnit
  `Native950OffensiveAbilitiesTest` (13 arithmetic tests).
- The action bar 1430 is attached at login by `Native950StatsUi` (slot key 1003 -> 1477:70) and its
  four vitals bars read varps; nothing publishes slot contents and no 1430 button or drag input is
  routed (it falls through to the generic "Interface action" log line).

## (a) Defects in the current implementation

1. **No out-of-combat adrenaline drain.** The wiki (Adrenaline, lead section) drains 5% every 2
   ticks once the player has been out of combat for 10 seconds; the session keeps adrenaline
   forever while logged in.
2. **No adrenaline cost model.** Only basic gain exists; enhanced (25%/0%) and ultimate (60%/100%)
   costs and requirements are absent, so thresholds/ultimates cannot be represented.
3. **No ability contract.** Punish's numbers (window, execute, cooldown, gain, level) are literals
   spread over `Native950OffensiveAbilities.damage/consume/ready`; Anticipation's are literals in
   `Native950Abilities`. Identity is a hard-coded enum child (9 and 1). Nothing can be added
   without copying the whole class.
4. **NPCs cannot be stunned by the native loop.** `Native950MeleeCombat.afterMovement` gates the
   creature's swing on `retaliating`, reach, `nextAttack` and `!player.isDead()` only; a stunned
   creature keeps attacking. Binds (freeze) are already respected by the follow path.
5. **Bloodlust is write-only.** Stacks accrue but no ability spends them, so the "lifecycle" the
   audit names does not exist beyond a counter.
6. **Action bar unrouted.** 1430 slot clicks arrive as ordinary IF_BUTTON1 on 1430:66+13(k-1)
   (see evidence below) and are ignored; drags (client opcode 12) are rejected as "Unsupported item
   drag"; slot contents (varps 739+k / 823+k) are never written, so the client draws an empty bar.

## (b) Missing content the framework can support

Cache evidence (read-only probes, `temp/top50/out/abilities-probe-src/actionbar_probe.py`):

- **Action bar 1430** (271 components): fourteen slot groups at a stride of 13 starting at 62.
  Slot k (1..14): `Use` sprite 66+13(k-1) (op1, mask 0x200002, `onDragComplete 7001`), drop
  container 65+13(k-1) (mask 0x200000), redraw hook 70+13(k-1) `5899(k,1003,...)`, icon host
  71+13(k-1) `9524`. Root 61: `onLoad 6986(1430)`, `onVarpTransmit 11810(1430)` [varp 10160],
  `onInvTransmit 11634(1430)` [inv 94]. Script 11797(bar,slot) returns the slot's (type varbit,
  id varbit, item varp): bar 1 slots 1..12 -> varbits 1747+2(k-1) / 1748+2(k-1) and varps
  823+(k-1); slots 13/14 -> varbits 22337..22340 and varps 4429/4430. Varbit 1747 = varp 739
  bits 17..23 (type), 1748 = varp 739 bits 4..16 (id); 22337/22338 = varp 4415. The 910 engine's
  `ActionBar.sendShortcutVar` writes the same varp families (739+12*bar+index, 823+12*bar+index,
  4415/4429 for slots 13-14), so the structural hint holds with the bit layout corrected for 950.
  Script 6995 (slot draw) switch 1 maps the type code to the ability enum: 1 -> 10147 (melee),
  3 -> 6736 (Defence), 4 -> 6737 (Constitution), 5 -> 6738 (Ranged), 6 -> 6740 (Magic), 7 ->
  prayer, 17 -> 16973 (Necromancy); script 5889 agrees. Bar lock is varbit 1892 (varp 682 bit 4,
  read by 6997) and the bar number is varbit 1893 (varp 10160 bits 0..4, read by 11800).
- **Slot activation**: 1430:66+13(k-1) has op1 "Use" and no onOp hook, so the click is the
  native IF_BUTTON1 (opcode 18, 9 bytes) with slot -1/item -1. Op 10 on the same sprite is
  "Customise keybind" (6997). No separate keyboard packet exists in the derived 950 client table
  (`Native950Actions`); the 910 engine received keybind presses as the same IF_BUTTON packet.
- **Drag**: client opcode 12 (18 bytes, writer 0x1401abf30) is the derived component-drag packet
  already decoded as `DragAction`; 1430's slot containers carry the drag-target mask and
  `onDragComplete 7001 -> 7002`, and the Powers grid 1450:3 children are built by script 8426 with
  the `Activate` op. The trigger of opcode 12 for a Powers->bar drop is inferred from those flags
  and from the 910 engine's handling of the same packet (PacketRepository switchComponents), not
  proven by disassembly; the route is therefore bounded and a `;;nxt bar` fallback is provided.
- **Melee enum 10147 (2026 Combat Style Modernisation cache)** rows: 1 Barge (65, 34t, +9%),
  2 Adaptive Strike (7, 9t, +12%), 3 Backhand (31, 25t, +9%), 4 Flurry (45, 34t, -25%, dual,
  channelled), 5 Overpower (15, 50t, -60%, ultimate), 6 Meteor Strike (90, 100t, -60%), 7 Dive
  (utility), 8 Dismember (50, 40t, 0%, enhanced bleed), 9 Punish, 10 Fury (21, 25t, +9%),
  11 Assault (3, 10t, -25%, channelled), 12 Hurricane (37, 34t, -25%, two-handed area),
  13 Berserk (76, 100t, -100%, self), 14 Pulverise (71, 100t, -60%), 15 Chaos Roar (codex),
  16 Rend (18, 17t, +9%), 29 Bladed Dive (shop unlock), 100 Basic Attack. Struct params: 2794
  name, 2796 cooldown ticks, 2798 cost (tenths of a percent), 2799 type (1 basic, 2 enhanced,
  4 ultimate, 7 utility), 2800 gain, 2807 level, 2809 targetless, 2811 dual-wield, 2812
  two-handed, 2915 animation enum. **Sever, Havoc, Kick, Cleave, Smash, Slice, Quake and
  Slaughter named in the task are not rows of this cache's enum**: the wiki's Combat Style
  Modernisation page (2 March 2026) removed Slice/Havoc/Smash/Sever/Quake/Kick, folded
  Cleave+Decimate into Adaptive Strike and made Slaughter/Massacre recasts of Dismember.
- Wiki damage ranges (current pages): Backhand 95-105% + 3-tick stun/bind; Barge 75-95% +
  11-tick bind; Fury 110-130% + 25% crit chance on the next melee attack; Rend 135-165% +2
  Bloodlust; Adaptive Strike 120-140% (two hits of 60-75% dual-wielded); Punish 110-130% x2.5
  below half; Dismember 8 bleed hits of 25-35% every 2 ticks healing 4%; Hurricane 135-165% then
  155-185% to the target and up to 9 creatures in a 3x3, -5 ticks cooldown per creature hit,
  4 Bloodlust -> third hit 75-95%; Overpower 520-570% for 60% adrenaline.
- Adrenaline (wiki): basics generate (struct 2800); enhanced abilities cost 2798 and need that
  much; ultimates cost 60-100%; after 10 seconds out of combat drain 5% every 2 ticks; logout
  resets. Global cooldown 3 ticks (already shared).
- Persistence: no ability feature tag exists; the next free tag is **17** (bar layout).

## (c) Out of reach and why

- **Ranged and magic basics**: their ability-damage bases need the ammunition/spell tier and the
  ranged/magic bonus sums (Ability damage page) which the current loadouts do not expose as
  tiers, their animation enums are unpinned, and enum 6738/6740 rows would need their own
  identity pins. They stay deferred unless the melee contract proves reusable without special
  cases; the registry accepts them structurally.
- **Necromancy, Revolution, Full-manual/Classic mode switching** (1430:256 menu ops): out of
  scope; Revolution needs the client's combat-mode varbits (27168/27169 read by 8111) whose
  semantics are unverified.
- **Channelled abilities** (Flurry, Assault): multi-tick channels that follow movement are not
  modelled by the single-swing queue; deferred with reasons.
- **Codex/shop unlocks** (Chaos Roar, Bladed Dive), **movement abilities** (Barge's 10-tile
  charge, Dive), **Berserk/Meteor Strike/Pulverise** (self buffs and charge-up animations need
  buff overlays/varbits that are unbound), **Dismember recasts** (Slaughter/Massacre stages).
- **Cooldown/buff overlays**: 1430 slot cooldown drawing is client-side from scripts 9524/7009
  reading varcs/varbits whose ids were not derived; they remain unbound (icons and contents are
  published, cooldown shading is not).
- **Keybind proof**: no key packet; live keyboard verification is pending.
- **Instanced areas, PvP, special gear procs**: unchanged from the previous report.

## Plan (priority order)

1. Contract: `Native950AbilityBook` registry + adrenaline rules + pins; migrate Anticipation and
   Punish onto it with unchanged acceptances (adrenaline drain is added as the wiki rule and the
   existing acceptances gain explicit drain assertions rather than losing checks).
2. Action bar: `Native950ActionBar` (slot publish, IF_BUTTON1 activation, bounded drag, `;;nxt bar`,
   feature tag 17 persistence, bootstrap on login).
3. Melee families through the same consume path: Backhand, Barge (bind only), Fury, Rend,
   Adaptive Strike, Dismember (bleed), Hurricane (enhanced, area), Overpower (ultimate);
   Bloodlust spend on Hurricane; NPC stun gating in the combat loop.
4. Tests: `Native950AbilityBarAcceptance`, extended offensive acceptance and JUnit; regressions.
5. Report `reports/top50-abilities-2026-09-20.md`.
