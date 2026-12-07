# Round 5, stream `retaliate` - audit before implementing (22 September 2026)

Worktree `temp/top50/wt/retaliate`, branch `r5/retaliate`, baseline **0e1d522**.
Live report: *"the auto retaliate toggle on my UI does not seem to change anything, my character
auto retaliates no matter what I toggle."*

Everything below was derived read-only from `<project>\cache` and from the
live capture `temp/top50/live-session-2026-09-22.log`. No engine source was changed for this file.

## 0. Method note - the cache the decoder reads

`tools/verify_950_ui_scripts.py` imports OpenNXT's `inspect_native947_interface_slots`, whose `FLAT`
path defaults to the **947** cache unless `OPENNXT_CACHE_PATH` names the 950 one. Every number in
this audit was produced with `OPENNXT_CACHE_PATH=<project>\cache`; the 947
numbering for the same family is two components lower (947 puts the retaliate button at 1430:54/56/57,
950 at 1430:56/58/59). Component ids below are 950 ids, which is what the client sends.

## 1. What the player is actually clicking

Interface **1430** (the action bar / HUD strip, mount 1477:70) carries the auto-retaliate button as
four components under the 143x30 container 1430:55:

| component | what the cache says |
| --- | --- |
| 1430:55 | container, 143x30 |
| **1430:56** | type 5 sprite, `graphic 18617`, `varpTransmit [462]`, `onVarpTransmit [8130, self]` |
| 1430:57 | "Toggle Special Attack", `varpTransmit [679]` - the adrenaline button, not ours |
| 1430:58 | hover host, `onMouseRepeat [8799, "Toggle Auto-Retaliate", self, ...]` |
| **1430:59** | type 5 sprite 18853, **`optionMask 2`, `ops ["Toggle"]`**, `onOp [8129, 93716536]` |

`93716536 = (1430 << 16) | 56`, i.e. 1430:59's click handler redraws 1430:56.

**The click already reaches the server.** The live capture's only action-bar input is

```
live-session-2026-09-22.log:959  [Valthyron952] Interface action 1430:59 option=1 slot=-1 item=-1
```

logged by `Native950Interactions.button` (line 1635) *after* every registered handler declined it.
It arrives in the middle of a fight, two lines before the player dies. So this is a **routing**
defect, not a binding defect: the cache authors the option mask itself, the client submits IF_BUTTON1,
and no server route consumes it.

## 2. What the client does on its own

```
script 8129 (1430:59 onOp)          script 8131 (the redraw)
  gosub 15532 ; if 1 -> return        local0 = "Auto-retaliate disabled"
  if varp462 == 1 -> varp462 = 0      local1..3 = 18617 / 18853 / 18854
  else            -> varp462 = 1      if varp462 != 1 ->
  gosub 8131 (redraw), 9877             local0 = "Auto-retaliate enabled"
                                        local1..3 = 18618 / 20253 / 20254
                                      draw local1 on 1430:56, local2/3 on 1430:59,
                                      tooltip local0 on 1430:58
```

So the client flips **player varp 462** locally and redraws from it. That is exactly why the button
looks like it did something while the server kept retaliating.

`script 9877` does the same for the Legacy panel (1503:52 text "Auto Retaliate (On)/(Off)") and
`script 9876` is 1503:50's own onOp, an identical local flip of varp 462.

## 3. Polarity: varp 462 == 0 is ON

This is the one number that could silently invert the fix, so it was settled from the cache rather
than assumed.

1. **The branch convention.** In script 1741 (the run orb) `0x647` with operand 1 followed by an
   unconditional `0x713` forms a four-way dispatch over varc 119 with the constants **1, 0, 3, 4** -
   exactly the documented values of varp 463 ("0 walk, 1 run, 3 rest, 4", mirrored into varc 119 by
   script 1315, `resources/native950/ui-bindings-950.json` -> `run_toggle`). The arm reached for
   value **0** assigns sprites **18819** and **18807**, which are precisely the *static* graphics the
   cache gives 1465:19 and 1465:16. Both facts hold only if `0x647` branches **on equality** with
   `pc = index + 1 + operand`. Under the opposite reading the 3 and 4 arms are unreachable.
2. **`0x412` is its complement.** Over all **21,098** decodable 950 scripts, `0x647` forms **205**
   three-or-more-constant dispatch chains on one variable and `0x412` forms **zero**; and 63.1% of
   `0x412`'s comparisons are against **-1** (the `x != -1` guard idiom) against 8.1% for `0x647`,
   while the ordered-comparison opcodes `0x454`, `0x3f2`, `0x73d`, `0xab` are at 0.0-2.2%.
   (`temp/top50/out/retaliate-probe-src` scripts; reproduced in section 6.)
3. Therefore script 8131's `varp462 != 1 -> "Auto-retaliate enabled"` means **462 == 0 is ON,
   462 == 1 is OFF**. For a variable whose binding declares `maxValue 1` the `< 1` reading gives the
   same answer, so only `0x412 == equal` could invert it, and (2) rules that out.

This agrees with the existing note in `resources/native950/ui-bindings-950.json` (`auto_retaliate`:
"1 means auto-retaliate OFF") and with the legacy writer `CombatDefinitions.refreshAutoRelatie()`
(`sendConfig(462, autoRetaliate ? 0 : 1)`), which is therefore reusable unchanged.

## 4. Server side

`Native950CombatSettings` stores auto-retaliate as **bit 3** of one saved byte
(`AUTO_RETALIATE = 8`), persisted inside the native skill progress (`Native950SkillProgress`
field F2, `combatSettings`) and restored by `Native950SkillProgress.restore`. The single consumer is
`Native950MeleeCombat` line 533:

```java
if(!fighter.attacking && !fighter.outOfSupplies && player.getCombatDefinitions().isAutoRetaliate()
        && !player.getActionManager().hasSkillWorking() && !player.hasWalkSteps()
        && player.getRouteEvent()==null)fighter.attacking=true;
```

That is the **only** place the player is made to fight back: every other `retaliating=true` in the
file is the creature's own state, and the two `attacking=true` sites (lines 225/230) are the player's
explicit attack. So the gate itself is correct and needs no change - it is simply never given a
`false` to act on, because the default is on and nothing routes the toggle.

### Defects

- **D1 (the reported bug).** No route consumes 1430:59 op 1, so the toggle never changes server
  state. Proven by the live log, not inferred.
- **D2.** The server never publishes varp 462, so at login the client draws whatever its own varp
  defaults to (0 = on) regardless of the saved bit. A player who had turned retaliate off with
  `;;nxt retaliate off` relogs to a button that says "enabled" while the server holds "disabled",
  and the first click then toggles them into *agreement* rather than changing anything - which is
  indistinguishable from D1 from the chair.
- **D3.** `;;nxt retaliate on|off` changes the bit and publishes nothing, so the button goes stale.
- **D4.** The other five cache-authored retaliate controls (1503:50, 1503:51, 1616:10 op 2,
  1923:12, 1923:74) are unrouted too. 1616:10 op 2 and 1923:74 carry **no** client `onOp`, so for
  those the server is the only thing that can move the state at all.

## 5. Combat experience selection - what the cache actually has

The prompt asks whether the same evidence covers the combat-experience selection. It does not, and
the reason is specific:

- The only surface in this cache is the **Legacy Mode** combat panel, interface **1503**:
  components 37 / 41 / 45 (`ops ["Select"]`, tooltips "Gain Strength XP in combat.",
  "Gain Defence XP in combat.") whose sprites call script **9880** with an index 0/1/2.
- Script 9880 switches on the equipped weapon's class (params 2825 / 2826 / 2827 / 8898) and then
  reads **bit `index`** of one of four varbits: **1906** (varp 627 bits 0..3), **1907** (bits 4..5),
  **1908** (bits 6..7), **53220** (bits 30..31). So retail's model is *a bitmask per weapon class*,
  not the flat "Attack/Strength/Defence + Ranged/Ranged-Defence" selection
  `Native950CombatSettings` stores.
- Interface 1503 is **not mounted** for a native 950 player: nothing in the Native950 layer opens it
  (the HUD is 1430 on root 1477), so its "Select" buttons are unreachable in the deployed build.
- Interface **1945**, the window behind 1430:256 op 6 "Combat Settings", is the **Revolution action
  bar** window (1945:17 "Revolution Action Bar:", 1945:20 `varpTransmit [10160]`), exactly as
  `reports/r3-abilities3-2026-09-21.md` section 7 recorded. It holds no experience selection.

Binding the experience selection would therefore mean mounting a Legacy-Mode panel this tree does
not mount and inventing a mapping from a flat five-bit server selection onto a per-weapon-class
bitmask. **Refused**, with those ids recorded so a later pass can start from them.

## 6. Plan

1. New `Native950AutoRetaliate`, owning varp 462 and every cache-authored retaliate op, SHA-pinned
   in a new `resources/native950/retaliate-950.properties`.
2. Two one-line hooks in `Native950Interactions`: the router (`button`) and `bootstrap` (login
   publish). No other shared file is touched.
3. `;;nxt retaliate` and `;;nxt combatxp` publish through the same method.
4. An acceptance that drives real encrypted IF_BUTTON1 frames, asserts the emitted VARP_SMALL, and
   runs real combat ticks with retaliate on and off; plus a relogin round trip.
