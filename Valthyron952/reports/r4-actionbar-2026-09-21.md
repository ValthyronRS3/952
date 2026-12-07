# Round 4, stream `actionbar` - the action bar drag, the bar slots, adrenaline and keybinds (21 September 2026)

Worktree `temp/top50/wt/actionbar`, branch `r4/actionbar`, baseline **5700e96**.
Audit committed first: `reports/r4-actionbar-audit-2026-09-21.md` (commit `f028a3c`).
Live report this round answers:

> "there is no way to drag abilities to the action bar. the abilities do not appear in the mini
> windows. they appear in the powers window but you still can not drag them there. I do not think
> the adrenaline meter is filling either."

A passing acceptance is not evidence here: all three ability acceptances passed at 5700e96 while the
feature did not work, because they drive the drag packet themselves and can never observe that the
client is unable to *start* a drag. Every claim below therefore names the cache evidence behind it,
and section 7 says exactly what the client must send or draw for each item to be true in the live
game.

## Summary

| Item | Verdict |
| --- | --- |
| 1. Why no drag started | **Found and fixed.** The Powers ability rows are dynamic children with no authored mask, and the server armed them with option 1 and no drag bit, so the client had nothing to pick up |
| 2. What the client does on a drop | **Decoded, and it is not a packet**: script 11793 writes varp `739+slot` itself. Whether opcode 12 is *also* sent is the one live question left |
| 3. Empty bar slots | **Two routes added**, both from the cache's own menu: "Auto-setup Action Bar" and "Clear Action Bar" |
| 4. Adrenaline publication (b) | **Already correct** - varp 679, bound and driven. The user saw item (a) |
| 5. Adrenaline from auto-attacks (a) | **Still refused.** No number invented |
| 6. Keybinds | **No server route exists or is needed**; the precondition is option 1 on the slot, now restated on the wire |
| 7. "Mini windows" | **One of the three readings acted on, not proven**: the docked Powers panel is now built from its own onLoad hook, the same way the large window already was. Whether that was the emptiness the user meant, and whether the client was not already running that hook itself, is live-test step 4 |

Persistence: **unchanged**. No new feature tag; the bar still saves under the existing tag 18 and its
layout version is untouched.

## 1. The drag: cause, evidence, fix

### The cause

`tools/PowersLayoutProbe.java` (new, committed): interfaces **1449, 1450, 1456, 1459 and 1880 author
twelve components each and not one carries an event mask, an option, a drag field or a drag hook.**
The ability rows are dynamic children the client creates from each page's own onLoad hook
(`1449:6 [8422, 1449:7, 1449:8, 1449:11, 12]`, `1450:11 [... , 1]`, `1456:6 [... , 2]`,
`1459:6 [... , 3]`, `1880:6 [... , 5]`), and 8422 -> 8423 resolves the content grid to
**1449:1, 1450:3, 1456:1, 1459:1 and 1880:1** - the exact components `Native950Abilities.GRID` and
`Native950OffensiveAbilities.PAGE_GRID` already address, so the grid ids were never the problem.

A dynamic child has no authored mask, so its entire mask is whatever `IF_SETEVENTS` the server sent.
Before this round the server sent `2`, which is option 1 and nothing else:

```
interfaceEvents(page, grid, 0, 263, 0);                       // clear every row
interfaceEvents(page, grid, a.row, a.row, 2);                 // per supported row: op 1 only
```

**Bit 21 - drag - was absent, so the client could not begin a drag from any Powers row.** That is the
whole of "you still can not drag them there", and it is the same shape as `HANDOFF-950.md` live test
2, where a prayer row that sent nothing turned out to have no event mask over the component the rows
live under.

### The mask layout, derived not assumed

`tools/ActionBarMaskProbe.java` and `tools/DragMaskScanProbe.java` (both new) over all 104,285
components of the cache:

* bits 1..10 are options 1..10 - `IComponentSettings.unlockedSlot(slot)` reads `settings >> (1+slot)`;
* bits 11..17 are the use-on window - `IComponentDefinitions.getTargetMask` reads `mask >> 11 & 0x7f`;
* **bits 18..20 are the drag parent depth.** Above bit 17 the cache only ever uses bits 18,19,20,21,22
  and 24, in twelve patterns, and bits 18..20 only ever appear as a small number (1,2,3,4,6). This
  project's own Invention pass recorded the confirming case in `HANDOFF-950.md`: *"Inventory drag
  parent depth 3 reaches backpack root (item->1473:5->1473:2->1473:0), mask 0x6d37fe"* - and
  `0x6d37fe` is ops 1..10, use-on bits 12/13/16, **bits 18|19 = 3**, **bit 21** - and **bit 22**,
  which this decomposition originally left out (correction from verification). Bit 22 is a second
  single-bit flag in the client's own accessor set and the action bar drag family never uses it,
  so the exemplar is weaker than it reads: see the verification section for the stronger evidence.
* **bit 21 is drag participation**, and it is the only high bit the whole action-bar drag family uses:

| Component | Authored mask | Role |
| --- | --- | --- |
| `1430:65+13k` | `0x200000` | drop host, no options |
| `1430:66+13k` | `0x200002` | "Use" sprite, `onDragComplete [7001, self, +5, +6]` |
| `1430:256` | `0x2003fe` | the gear sprite: ops 1..9 and the bar's own move handle |
| `1436:5` | `0x200006` | the action bar menu's "Trashcan" - a pure drop target |
| `1436:20+13k`, `1670:21+13k`, `1671:19+13k`, `1672:16+13k`, `1673:15+13k` | `0x200002` | the same slot family on the menu bar and the four extra bars |

The action bar end was therefore already correct: the server sends no `IF_SETEVENTS` for 1430 at all,
so those authored masks are what the live client uses.

`tools/Cs2LiteralScanProbe.java` also re-ran the CS2 corpus with the **950** opcode numbers
(`PUSH` is `0x0334` on this revision, `push_var` `0x05d7`, `pop_var` `0x03e5`; the normalised
disassembly prints the 947 numbers, which is what made a first scan with `0x0511` return nothing).

### The fix

`game/com/rs/game/player/client/Native950ActionBarEvents.java` (new, stream-owned) holds the masks,
their provenance and the oracle. The three call sites now send `POWERS_ROW_EVENTS = 0x200002` -
option 1 **and** bit 21, byte for byte the constant the cache itself puts on the slot the row is
dropped onto - for every registered row, and `0` for every other row so the client cannot pick up a
row this server would refuse and draw an icon nobody agreed to.

It also restates `0x200000` / `0x200002` over the fourteen slots of 1430 at bootstrap
(`Native950ActionBarEvents.armBar`). Those values are identical to the authored ones, so this cannot
grant the client anything the cache did not; it puts the contract on the wire where the acceptance
can read it, and it keeps the bar armed if another stream narrows 1430 later in a session. The order
is safe: `Native950Session` runs `interactions.bootstrap()` (which attaches 1430 through
`Native950StatsUi.openPanels`) before `Native950Abilities.bootstrap`.

## 2. What the client does after a successful drop - decoded, and it is not a packet

`1430:66+13k.onDragComplete` is `[7001, self, +5, +6]`. Decoded with
`tools/verify_950_ui_scripts.py --dump`:

```
7001 -> 7002 -> 7972 -> 11790 -> 11793
11786(interface)     -> root slot key     1430->1003, 1670->1032, 1671->1033, 1672->1034,
                                          1673->1035, 1924->1043, 1925->1044, 1436->1003
11799(root slot key) -> interface         the inverse
7974(interface,slot) -> "Use" sprite hash literals 93716546 = 1430:66, 93716559 = 1430:79, ...
                                          plus 1436:20+13k, 1670:21+13k, 1671:19+13k
11792(bar,slot)      -> (varp 739+slot, varp 823+slot) for bar 1; (751+,835+) for bar 2;
                                          (4415/4416, 4429/4430) for slots 13/14
11793                -> pop_var  into exactly those two varps
11790 -> 7680 -> 7686                     redraw
```

`7974`'s literals are an independent cache confirmation of `FIRST_USE = 66`, `STRIDE = 13` and the
sibling bars, and `11792`'s are of `Native950ActionBar.VARP` / `ITEM_VARP`.

**So on a completed drop the client writes the slot varp itself and draws the icon from its own
write. Nothing in that chain talks to the server.** Whether the client *also* emits client opcode 12
(IF_BUTTOND, size 18, decoded byte for byte in `Native950Actions.decodeDrag` from the 950 writer at
`0x1401abf30`) cannot be settled headlessly, and the live capture cannot settle it either because no
drag ever started. It is stated as a live-test question, not guessed - and the server handles it
either way:

* if opcode 12 **does** arrive, `Native950ActionBar.drag` assigns the slot and republishes it, and the
  client and server agree;
* if it does **not**, the client will draw an icon the server does not know about. Before this round
  clicking that slot did nothing at all, silently. Now `Native950ActionBar.handle` says *"That action
  bar slot is empty. Drag an ability from the Powers book, or use ;;nxt bar N &lt;ability&gt;."* and
  republishes the server's view of the slot, which makes the desync visible and self-healing and
  turns one live click into a definite answer.

## 3. The empty bar slots

The slots were empty because nothing was assigned: the server publishes `packed 0` and item `-1` for
all fourteen at bootstrap, and the only assignment routes were the (dead) drag and `;;nxt bar`.

The cache offers two server-routable ways in, and neither is invented: `1430:256` carries ops
**2 "Auto-setup Action Bar"** and **3 "Clear Action Bar"** inside its authored option mask `0x2003fe`,
and the component has no client-side `onOp` hook, so both arrive as ordinary IF_BUTTONs (options 2
and 3 are client opcodes 122 and 89 of `Native950Actions.INTERFACE_OPCODES`). `Native950ActionBar`
now routes both alongside the three combat modes it already handled.

**Auto-setup**: fills the bar from slot 1 with every registered row of the wielded weapon's own book
and of the Defence book whose level the player meets, basics first, then thresholds, then ultimates.
The *set* of rows is not invented - it is exactly what `Native950AbilityBook` already registers and
what `;;nxt bar` already accepted. **The ordering inside a kind (level ascending, then enum row) is
this server's own**: retail's auto-setup ordering is not published anywhere this pass could read, and
it is recorded here rather than presented as retail. Clear empties all fourteen slots. Both persist
through the existing tag 18 and republish every slot on the wire.

## 4. Adrenaline

**(b) Publication - already correct, and the user was seeing (a).** `tools/BarKeysAdrenalineProbe.java`
shows varp **679** is the adrenaline varp: it is the `varpTransmit` list of `1430:57`, `1503:17`,
`1616:2/5/8`, `1923:67/73` and `640:7/10`, with onVarpTransmit scripts 8121, 9874, 11344, 6051, 6047,
4580 and 12555; sixteen CS2 sites read it (`tools/Cs2LiteralScanProbe.java`), and
`resources/native950/ui-bindings-950.json` already binds it as `adrenaline`, varp, max 1000 with the
note *"script 8125 reads it for 1430:55 against a literal maximum of 1000"*.
`Native950Abilities.refresh` writes that varp on every change, and the acceptance now asserts the
value on the wire in both directions (450 then 0). So the meter is bound and driven.

**(a) Ordinary auto-attacks generating adrenaline - refused again, no number invented.** The cache row
for the 2026 "Basic Attack" ability carries no adrenaline gain; three previous rounds refused to
invent one and this round does not either. With an empty bar (section 3) and no gain from
auto-attacks there was nothing to move the meter, which is what the user saw. Once an ability is on
the bar, a basic generates its own cache-stated gain and the meter moves; that is the live check in
section 7.

## 5. Keybinds

There is **no `IF_SETOPKEY` server packet in the verified 950 table** (`ServerPacket` has
IF_OPENTOP, IF_SETEVENTS, IF_SETPLAYERHEAD, IF_SETHIDE, IF_CLOSESUB, IF_OPENSUB and IF_SETTEXT and no
op-key frame), and `1430:65/66/70/71` author no option keys (`hasOptionKeys` false, no key-rate
record) - `tools/BarKeysAdrenalineProbe.java`. The client therefore owns the key map, and a keybind
press can only reach the server as **option 1 on `1430:66+13k`**, byte for byte the same IF_BUTTON a
click produces, which `Native950ActionBar.handle` already routes. The server-side precondition is
that option 1 is enabled on that component; the cache authors it and this round restates it on the
wire, which the acceptance now asserts. Nothing further can be routed without inventing a frame, and
none was invented.

## 6. "The abilities do not appear in the mini windows"

Three readings; what was done to each:

1. **The docked Powers panel (1449 at 1477:268).** Enum 7716 key **39** is the mount
   `Native950Abilities.verify()` already pins for that panel, and 8423's own case for 1449 is page 39
   - so 1449 is the docked panel and 1880 the large window, which matches "they appear in the powers
   window" exactly. `Native950Abilities.bootstrap` opened 1449 but never built it, while
   `opened()` has always run 8422 by hand for 1880. Bootstrap now **replays 1449:6's own onLoad hook**,
   `8422(1449:7, 1449:8, 1449:11, 12)` - the four arguments read straight out of the component, not
   chosen - so a panel the client never built is no longer left empty. Asserted on the wire.
2. **The four extra action bars 1670-1673.** They read their bar numbers from varbits 29138..29141
   (script 11789), which this server never publishes, so they are empty by construction.
   **Out of scope this round** and stated as such.
3. **The bar slots themselves.** Section 3.

The live test asks which one the user meant, with one click each.

## 7. What the client must send or draw for each item to be true in the live game

| Item | What must happen on the client | How this change makes it happen |
| --- | --- | --- |
| A drag can start from a Powers row | the row's event mask must carry bit 21 | the server now sends `0x200002` on every registered row of 1449:1, 1450:3, 1456:1, 1459:1 and 1880:1 instead of `2` |
| The drop is accepted by a bar slot | `1430:65+13k` / `1430:66+13k` must carry bit 21 | the cache authors it; the server now restates the identical mask so it cannot be narrowed |
| The icon appears in the slot | the client runs `7001 -> ... -> 11793`, writing varp `739+slot` itself | nothing is required of the server; the icon is the client's own write |
| The **server** learns the assignment | client opcode 12 (IF_BUTTOND) must arrive | already decoded and routed (`Native950ActionBar.drag`). **If it does not arrive, clicking the new icon now produces the message in section 2 instead of silence** - that is the diagnostic |
| Clicking or keybinding a slot activates the ability | IF_BUTTON option 1 on `1430:66+13k` | already routed; option 1 is authored and now restated |
| The adrenaline meter moves | the client must receive varp 679 | already sent on every change; asserted on the wire |
| The bar fills without any drag | IF_BUTTON option 2 on `1430:256` | newly routed as "Auto-setup Action Bar" |

## 8. Cache pins

`resources/native950/actionbar-950.properties` (new, stream-owned; generated by
`tools/ActionBarPinProbe.java`) pins the SHA-256 of the raw definition bytes of all 28 slot
components of 1430, the gear sprite 1430:256, the five Powers grids and their five loader
components, and scripts 7001, 7002, 7974, 11790, 11792 and 11793 - **45 pins** plus the
`revision=950` line.
`Native950ActionBarEvents.verifyCacheBindings()` - reached from the existing
`Native950Abilities.verify()`, so no new startup hook - re-hashes every pin **and** re-derives the
live facts rather than trusting the hash alone: every slot's two masks, every slot's
`onDragComplete` script id, the gear sprite's nine option strings in order and its absence of a
client `onOp` hook, that each Powers page still authors twelve components and that its grid still
authors **no** events (which is what makes the server's mask the operative one), and that 1449:6
still loads through 8422 with those four arguments. A cache that changed any of it refuses the bar
instead of arming the wrong component.

## 9. Tests

```
t5_compile actionbar                                                       -> ok
t5_run actionbar com.rs.game.player.client.Native950AbilityBarAcceptance   -> PASS, 13,905 checks,
        95 encrypted inputs, 3,604 decoded encrypted frames (12,990 checks at baseline)
t5_run actionbar com.rs.game.player.client.Native950AbilitiesAcceptance    -> PASS
t5_run actionbar com.rs.game.player.client.Native950OffensiveAbilitiesAcceptance -> PASS
t5_test actionbar Native950ActionBarEventsTest                             -> OK (7 tests)
t5_test actionbar Native950OffensiveAbilitiesTest Native950ActionRouterTest Native950ActionsTest
                                                                           -> OK (68 tests)
check-eol (baseline 5700e96, branch r4/actionbar)                          -> 0 rewritten
```

**The new acceptance checks fail before the fix**, which was verified three times by reverting one
change at a time and re-running:

| Reverted | First failure |
| --- | --- |
| the 1449 loader replay | `bootstrap replays the docked Powers panel's own onLoad hook 8422(1449:7,1449:8,1449:11,12)` |
| `armBar` | `slot 1 drop host armed with the cache's own 0x200000` |
| `POWERS_ROW_EVENTS` back to `2` **at the call sites** | `the docked Powers panel arms only Anticipation, with option 1 and the drag bit` |
| the **constant** `POWERS_ROW_EVENTS` set to `2` | originally nothing in the acceptance: its wire checks compared the frame to the very constant that produced it, so only `Native950ActionBarEventsTest` caught it (2 failures). Verification added the literal-mask check `the masks this round sends are the cache's own 0x200000/0x200002, not a symbol that can drift`, so the acceptance now fails too |

What the acceptance now proves, beyond the baseline: the twenty-eight slot masks on the wire; the
1449 loader arguments; that every registered Melee row of 1450:3 is armed with option 1 and the drag
bit while an unregistered row (Dive, row 7) is never armed at all; the same for Anticipation on both
Powers surfaces; "Clear Action Bar" emptying and republishing all fourteen slots; "Auto-setup Action
Bar" filling from slot 1 with rows of the right books, within the player's levels, in
basic/threshold/ultimate order, each published on the wire; the empty-slot message and republication;
and adrenaline on varp 679 in both directions.

## 10. Live test - exactly what to click and what to look for

**Ordering note (added by verification).** The original order put the drag first, which made steps
3, 5 and 6 unreachable if the drag still did not start - the one outcome the whole round is about.
Auto-setup does not depend on the drag, so it goes first and unblocks everything else. Step 3 is new:
it is the cheapest test of whether the server's IF_SETEVENTS reaches the Powers rows *at all*, which
is the largest residual risk in this change and has never been checked live (the session capture
contains no interface action on 1449, 1450 or 1880 of any kind).

1. **Right-click the gear icon at the end of the action bar and choose "Auto-setup Action Bar".**
   Expected: the bar fills with the abilities you qualify for, and they are still there after a
   relog. "Clear Action Bar" on the same menu empties it. *This route does not use the drag at all,
   so it works even if everything below fails - do it first so the rest of the test has something on
   the bar.*
2. **Click a filled slot on the bar.** Expected: the ability activates. If it does nothing, say so.
3. **Open the Powers book and left-click an ability row there** (not a drag - an ordinary click).
   Expected: it activates, exactly as the bar slot does. **This is the discriminating step.** The
   server has been sending option 1 on those rows since round 2 and it has never once been confirmed
   live. If the click does nothing, the server's IF_SETEVENTS is not reaching the rows at all - the
   component or slot range is wrong - and adding the drag bit to that same frame cannot help either;
   that is then the next thing to derive, not the mask.
4. **Open the Powers book in the DOCKED panel (not the big window).** Expected: the ability rows are
   drawn there now. *If it is still empty, say so - that means reading 1 of section 6 is wrong and
   the panel needs its page/category (8423 gives 1449 page 39, 1880 page 8), which is unchased.*
5. **Drag an ability from the Powers book onto an action bar slot.** Expected: the drag now *starts*
   - the icon follows the cursor - and lands in the slot. This is the headline fix, and "the icon
   never leaves the book" is the answer that refutes it. Please report which happened either way.
6. **If, and only if, step 5 worked: click the slot you just dropped onto.** Two outcomes, both
   informative:
   * the ability activates -> client opcode 12 arrived, the drag is complete end to end;
   * you get *"That action bar slot is empty. Drag an ability from the Powers book, or use
     `;;nxt bar N <ability>`."* and the icon disappears -> the client did **not** send opcode 12 and
     does the assignment purely locally (section 2). Either answer settles the last unknown.
7. **Attack something with an ability on the bar and watch the adrenaline meter.** Expected: using a
   basic raises it and a threshold/ultimate spends it. **Ordinary auto-attacks will still not raise
   it** - that is the deliberate refusal in section 4(a), not a bug to report again. If the meter
   does not move even when a basic is used, that is new information and worth reporting.
8. **Press the keybind for a filled slot** (whatever key the client's Controls screen shows for
   action bar slot 1). Expected: the same activation as clicking it. If a click works and the key
   does not, say so - that would mean the client is not synthesising option 1 and there is nothing
   server-side to change without new evidence.

## 11. Remaining, stated plainly

* Whether the live client emits opcode 12 after a drop onto the bar. Decoded chain says the client
  assigns locally; step 6 of section 10 settles it in one click. If it does not arrive, the honest next step
  is a server-owned assignment route (Auto-setup already exists) or reading the client's drag-release
  path in the binary - not a guessed packet.
* Adrenaline from ordinary auto-attacks: refused for the fourth time, no number invented.
* The four extra action bars 1670-1673 (bar-number varbits 29138..29141) are unpublished and empty.
* Interface 1449's page content if step 4 of section 10 still shows nothing: 8423 gives it page 39 while the large
  window gets page 8, and that difference has not been chased.
* `1430:256` options 1 "Action Bar Settings", 4 "Share Action Bar" and 6 "Combat Settings" remain
  unbound, as does the Combat Settings window 1945 (round 3 established it chooses a bar *number*).
* The empty-slot message is deliberately chatty because it is the diagnostic for step 6 of the live
  test. Once the opcode-12 question is settled it can go back to being silent; retail says nothing
  when an empty slot is clicked.
* A first CS2 corpus scan for event-mask literals used the **947** PUSH opcode (`0x0511`) against 950
  script bytes and returned a false zero. `tools/Cs2LiteralScanProbe.java` is the corrected one
  (`PUSH` is `0x0334` on this revision); the wrong probe was deleted rather than left to be believed.

## Verification (adversarial)

Independent pass over commit `53d7656` from baseline `5700e96`. Every cache number below was
re-derived from the 950 cache by a fresh probe or a fresh CS2 disassembly written for this pass, not
read out of the implementation report, and every acceptance and JUnit count below was re-run. The
live capture `temp/top50/live-session-2026-09-21.log` was re-read in full rather than taken from the
report.

### Spot checks

| # | Claim | Verdict | Evidence |
| --- | --- | --- | --- |
| 1 | `1430:65+13k` (k=0..13) authors `0x200000` | CONFIRMED | fresh component probe over 1430: 65,78,91,...,234 all `0x200000`, type 0, no ops |
| 2 | `1430:66+13k` authors `0x200002` with op "Use" | CONFIRMED | same probe: 66,79,...,235 all `0x200002`, type 5, `ops=[Use]` |
| 3 | `1430:66+13k.onDragComplete` is `[7001, self, +5, +6]` | CONFIRMED | raw hook is `[7001, -2147483645, -2147483643, -2147483642]`, i.e. MIN+3, MIN+5, MIN+6; the report's shorthand is accurate |
| 4 | `1430:256` authors `0x2003fe` | CONFIRMED | probe |
| 5 | `1430:256`'s nine option strings, in order | CONFIRMED | probe prints them verbatim, matching `MENU_OPS` exactly |
| 6 | `1430:256` carries no client-side `onOp` hook | CONFIRMED | probe prints no `onOpt=` for it |
| 7 | `1436:5` is the "Trashcan", mask `0x200006` | CONFIRMED | probe: `opBase='Trashcan' ops=[Help, Clear-all] mask=0x200006` |
| 8 | `1436:20+13k` is the same slot family with `onDragComplete 7001` | CONFIRMED | probe |
| 9 | 1449, 1450, 1456, 1459 and 1880 author exactly twelve components each | CONFIRMED | probe |
| 10 | Not one of those sixty components carries a mask, an op or a drag hook | CONFIRMED | probe prints `mask=0x0`, no ops and no drag fields for all sixty |
| 11 | `1449:6` onLoad is `[8422, 1449:7, 1449:8, 1449:11, 12]` | CONFIRMED | probe: `[8422, 94961671, 94961672, 94961675, 12]` |
| 12 | `1880:6` onLoad is the same shape with page arg 5, which `opened()` already replays | CONFIRMED | probe: `[8422, 123207687, 123207688, 123207691, 5]`, identical to the existing `runClientScript(8422,...,5)` |
| 13 | 1450/1456/1459 loaders carry page args 1/2/3 | CONFIRMED | probe (1450's loader sits on 1450:11 and its first three arguments are 1450:0/1/7, not the 7/8/11 of the others; the report's `[... , 1]` elides that, harmlessly) |
| 14 | 8422 is a trampoline into 8423 | CONFIRMED | fresh disassembly: `iload 0..3; gosub 8423; return` |
| 15 | 8423 resolves 1449 to grid **1449:1**, page 39 | CONFIRMED | disassembly instructions 407-421: `push 94961665 -> istore 5`, `push 39 -> istore 9` |
| 16 | 8423 resolves 1880 to grid **1880:1**, page 8 | CONFIRMED | instructions 225-238: `push 123207681`, `push 8` |
| 17 | 8423 resolves 1450 to **1450:3** and 1456 to **1456:1** | CONFIRMED | instructions 21 and 38 - so `Native950Abilities.GRID` and `PAGE_GRID` really are the components the dynamic rows live under |
| 18 | The whole-cache high-bit census: twelve patterns over 104,285 components | CONFIRMED | an independent scan reproduces every count exactly (`0x200000` x560, `0x240000` x96, `0xc0000` x46, `0x400000` x9, `0x600000` x28, ...) |
| 19 | Bits 18..20 are a three-bit field and bits 21 and 22 are two separate one-bit flags | CONFIRMED, on better evidence than the report gives | the client's own `IComponentSettings` accessors decode, past their obfuscated shift constants, to `method1887 = (settings & 0x1f873d) >> 18`, `method1879 = bit 21`, `method1885 = bit 22` and `method1888 = (settings >> 11) & 0x7f`. The layout is the client's own, not an inference |
| 20 | "bit 21 is the drag bit" | CONFIRMED to the standard available, but the report cites the weakest evidence for it | the decisive in-repo evidence, which the report does not mention, is this engine's own 910-era code: `game/com/rs/game/player/Bank.java:1073,1077,1079,1080` and `game/com/rs/game/player/Inventory.java:694` arm bank and inventory slots with exactly `2097152` = `1 << 21` and nothing else - the classic "make these slots draggable" call - and `game/com/rs/game/player/client/Native950InventoryMenu.java:16` builds its mask as `... (3 << 18) | (1 << 21) | (1 << 22); // grid -> panel -> backpack root, drag target, Use target`. Bit 21 is the drag bit and bit 22 is the use-on target flag, which is why the action bar family never carries it. **Not disassembled from the 950 client**: recorded below as the one residual risk |
| 21 | `0x6d37fe` is "ops 1..10, use-on 12/13/16, bits 18\|19 = 3 and bit 21" | REFUTED (wording) | `0x6d37fe & 0x400000 != 0`: it also carries bit 22, which the decomposition omitted, and that omission hid the residual risk. FIXED in section 1 |
| 22 | The server sent no `IF_SETEVENTS` for 1430 at all before this round | CONFIRMED | `git grep "interfaceEvents(1430"` at 5700e96 returns nothing; the `FACE` hits all belong to other classes' own interfaces |
| 23 | varp 679 is bound as `adrenaline` in `ui-bindings-950.json` | CONFIRMED | `/vars/adrenaline/id = 679` |
| 24 | varp 679 was never rejected by the binding writer in the live session | CONFIRMED | the session's rejected ids are varps 711-718, 722, 895, 1038, 1039, 3561-3563, 3596, 10348, varc 2360 and varbits 1899/38915; 679 is not among them |
| 25 | Options 2 and 3 arrive as client opcodes 122 and 89 | CONFIRMED | `Native950Actions.INTERFACE_OPCODES = {18,122,89,100,81,126,49,66,31,59}` |
| 26 | Options 7/8/9 are opcodes 49/66/31 | CONFIRMED | same table |
| 27 | "basics, then thresholds, then ultimates" is the order `autoSetup` walks | CONFIRMED | `BASIC=1, ENHANCED=2, ULTIMATE=4`; `UTILITY=7` is declared but no registered row uses it, so nothing is silently dropped |
| 28 | Bootstrap order: 1430 is attached before `armBar` runs | CONFIRMED | `Native950Session:163` `interactions.bootstrap()` precedes `:176` `Native950Abilities.bootstrap`, which calls `Native950ActionBar.bootstrap` -> `armBar` |
| 29 | The pin file's key convention matches existing pin files | CONFIRMED | `iface.<face>.<component>` / `script.<id>` as in `buff-bar-950.properties` and `death2-950.properties`; indexes 3 and 12 resolve |
| 30 | "48 pins" | REFUTED | the file holds **45** pins plus `revision=950` (29 for 1430, 10 for the Powers surfaces, 6 scripts). The report's prose was already right; only the count was wrong. FIXED in section 8 |
| 31 | `verifyCacheBindings()` is reached from the existing `Native950Abilities.verify()` | CONFIRMED | code, and every acceptance run below ran under `-Dvalthyron.native.verifyCache=true` |
| 32 | The live session contains only these action-bar interface actions | CONFIRMED | capture lines 956, 1016, 1022, 1034, 1037, 1343: 1430:59, 1430:18 option 1 x3, 1430:18 option 2, 1430:57 (the report says option 1 twice; there are three, which changes nothing) |
| 33 | No client opcode 12 and no slot activation arrived | CONFIRMED | the capture's unhandled input opcodes are 2, 14, 25, 28, 33, 35, 38, 54, 65, 115 and 125 - 12 is not among them, and no `1430:66+13k` action appears anywhere |
| 34 | Clicking a Powers ability row is known to work | NEW FINDING, not checked by the implementation | the capture contains **no** interface action on 1449, 1450, 1456, 1459 or 1880 of any kind. Option 1 on a Powers row has been sent since round 2 and has never once been confirmed live, so "the server's mask reaches the rows" is assumed, not known. Added as live-test step 3 |
| 35 | The grid-child arming pattern itself works live in this build | CONFIRMED (elsewhere) | the same session shows `Interface action 1890:38 option=1 slot=13`, a dynamic grid child delivering its slot, so `interfaceEvents(face, grid, row, row, mask)` is a live-proven shape |
| 36 | `t5_compile actionbar` succeeds | CONFIRMED | exit 0, twice |
| 37 | `Native950AbilityBarAcceptance` PASS, 13,905 checks / 95 inputs / 3,604 frames | CONFIRMED, with a caveat | re-run and reproduced exactly on the first run. Four further runs then alternated between **13,906/3,604** and **13,903/3,603** (one check added by verification), so the figure is not deterministic to the unit - one frame's worth of per-frame checks moves with tick alignment. Quote it as a range, not a constant |
| 38 | `Native950AbilitiesAcceptance` PASS, 780 checks | CONFIRMED | re-run |
| 39 | `Native950OffensiveAbilitiesAcceptance` PASS, 1,589 checks | CONFIRMED | re-run |
| 40 | Baseline counts 12,990 / 606 / 1,502 | CONFIRMED | the four changed files were checked out at 5700e96, compiled and all three programs re-run: exactly 12,990, 606 and 1,502 |
| 41 | `Native950ActionBarEventsTest` OK, 7 tests | CONFIRMED | re-run |
| 42 | 75 tests in the combined JUnit run | CONFIRMED | re-run: `OK (75 tests)` |
| 43 | "reverting the 1449 loader replay" fails the loader check | CONFIRMED | observed directly: with the baseline `Native950Abilities` class in the output directory the acceptance aborts on `bootstrap replays the docked Powers panel's own onLoad hook 8422(1449:7,1449:8,1449:11,12)` |
| 44 | "reverting `armBar`" fails the slot-mask check | CONFIRMED by construction | `f.events(...)` returns null and the check compares it against a non-null constant |
| 45 | "putting `POWERS_ROW_EVENTS` back to 2 fails the Powers-row check" | **REFUTED** | setting the constant to 2 and rebuilding left the acceptance **PASSING with the identical 13,905 checks**, because its wire checks compare the emitted frame to the very constant that produced it. Only `Native950ActionBarEventsTest` caught the revert (2 failures). FIXED: a literal-mask check was added to the acceptance, and repeating the experiment now aborts it on `the masks this round sends are the cache's own 0x200000/0x200002, not a symbol that can drift` |
| 46 | `f.click` / `f.drag` drive real encrypted inputs | CONFIRMED | both build a raw `ByteBuf`, `writeInbound` it and assert exactly one action crosses the encrypted transport |
| 47 | The javadoc on `Native950ActionBar.settings` | REFUTED | it still said "Ops 7/8/9 ... Every other op of that menu is unbound" after ops 2 and 3 were routed. FIXED |
| 48 | Shared files untouched | CONFIRMED | the diff touches only `Native950Abilities`, `Native950OffensiveAbilities`, `Native950ActionBar`, `Native950AbilityBarAcceptance`, the new `Native950ActionBarEvents`, the new pin file, the new JUnit test, six probes and two reports |
| 49 | Persistence unchanged, no new feature tag | CONFIRMED | `autoSetup`/`clearAll` go through the existing `persist()` under tag 18; no envelope, field or layout version touched |
| 50 | EOL: 0 rewritten | CONFIRMED | run with `BASE=5700e96` against `r4/actionbar`; the four pre-existing files keep their own conventions (two CRLF, two LF) |
| 51 | The live-test steps distinguish fixed from broken | **REFUTED in part** | steps 3, 5 and 6 were all downstream of step 2, so a drag that still failed to start would have left the opcode-12 question, the adrenaline question and the keybind question all untested in one live session - and step 2 is exactly the step most likely to fail. FIXED: section 10 is rewritten, Auto-setup first because it needs no drag, a new discriminating step 3 (click an ability row in the Powers book), then the drag |
| 52 | "the docked Powers panel ... the server opened it but never built it" | UNPROVEN, softened | an `onLoad` hook is normally run by the client when the component loads, and the report offers no evidence that 1449:6's hook does not fire on its own, so the replay may be redundant. It mirrors what `opened()` already does for 1880 and is harmless, but it is a candidate fix, not a demonstrated one. The summary row and live-test step 4 now say so |

Checked 52; refuted 6 (rows 21, 30, 45, 47, 51, 52); all six fixed here.

### Fixes made in verification

* `Native950AbilityBarAcceptance`: a literal-mask check, so the emitted masks are pinned to the
  cache's own `0x200000`/`0x200002` and cannot follow a drifting symbol. The named revert now fails
  the acceptance, which is what section 9 claimed all along.
* `Native950ActionBar`: the stale javadoc on `settings()`.
* This report: the `0x6d37fe` decomposition (bit 22), the pin count (45, not 48), the revert table,
  the "mini windows" summary row, and section 10 rewritten as described above.

### Does the live symptom actually go away?

* **"There is no way to drag abilities to the action bar."** The causal chain is complete and every
  link has now been checked independently: the rows are dynamic children, so the server owns their
  whole mask; the server addresses the right grid component (8423 says 1449:1 / 1450:3 / 1880:1); the
  mask it sent carried no bit 21; and the cache's own action bar drag family - source, drop host and
  trashcan - carries bit 21 and nothing above it. The one link that is derived rather than
  disassembled is "bit 21 is the drag bit", and it rests on this engine's own bank and inventory drag
  calls using exactly `1 << 21`. That is the best evidence obtainable without reading
  `rs2client.exe`, and it is strong, but it is not proof: if the 950 client also requires bit 22
  (which the inventory mask carries and the action bar does not), the drag still will not start.
  **Likely fixed, not proven** - and live-test steps 3 and 5 settle it.
* **The empty bar slots.** Independent of the drag question, "Auto-setup Action Bar" fills the bar
  through a route that needs no drag at all, proven on the wire. That part will work.
* **"The abilities do not appear in the mini windows."** Not established - see row 52.
* **Adrenaline.** Publication is real and bound; generation from ordinary auto-attacks is still
  deliberately absent, so the user will still see a meter that does not move while auto-attacking.
  That is a knowing refusal, stated as such, not a fix.

### Unresolved after verification

* Whether bit 21 alone enables a drag *source* in the 950 client. If the live test refutes the fix,
  the next evidence is the client binary's component-settings reader, not another cache inference.
* Whether client opcode 12 reaches the server after a drop (unchanged from the implementation).
* Whether the docked panel 1449 needed its loader replayed at all (row 52).
* Auto-attack adrenaline: refused, no number invented.
