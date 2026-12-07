# Round 4, stream `actionbar` - audit before implementation (21 September 2026)

Worktree `temp/top50/wt/actionbar`, branch `r4/actionbar`, baseline **5700e96**.
Live report: *"there is no way to drag abilities to the action bar. the abilities do not appear in
the mini windows. they appear in the powers window but you still can not drag them there. I do not
think the adrenaline meter is filling either."*
Session capture: `temp/top50/live-session-2026-09-21.log` (outside the worktree, read only).

Everything below was derived from the 950 cache in this pass. The probes are committed under
`tools/` and every number is reproducible with `t5_probe actionbar <probe> <main>`.

## 0. Baseline

`Native950AbilityBarAcceptance` (12,990 checks), `Native950AbilitiesAcceptance` (606) and
`Native950OffensiveAbilitiesAcceptance` (1,502) all PASS at 5700e96 - while the feature does not
work in the live game. That is the point of this round: the acceptances drive the drag packet
themselves, so they can never observe that the client is unable to *start* a drag.

## 1. The drag: proven cause

### 1a. The action bar's own components are already armed by the cache

`tools/ActionBarMaskProbe.java` decodes every component of 1430, 1436, 1670-1673 and the Powers
surfaces and prints its authored event mask.

| Component | Authored mask | Meaning |
| --- | --- | --- |
| `1430:65+13k` (drop host, k = 0..13) | `0x200000` | bit 21 only, no ops |
| `1430:66+13k` ("Use" sprite) | `0x200002` | bit 21 + op 1 "Use", `onDragComplete [7001, self, +5, +6]` |
| `1430:256` (gear) | `0x2003fe` | bit 21 + ops 1..9 ("Action Bar Settings", "Auto-setup Action Bar", "Clear Action Bar", "Share Action Bar", "---", "Combat Settings", the three combat modes) |
| `1436:20+13k`, `1670:21+13k`, `1671:19+13k`, `1672:16+13k`, `1673:15+13k` | `0x200002` | the same slot family on the menu bar and the four extra bars |
| `1436:5` ("Trashcan", ops "Help"/"Clear-all") | `0x200006` | bit 21 on a pure **drop target** |

The server sends **no** `IF_SETEVENTS` for 1430 at all, so those authored masks are what the live
client is using. The bar end of the drag is therefore already correct.

### 1b. The Powers ability rows are armed by the server, and the mask it sends has no drag bit

`tools/PowersLayoutProbe.java`: interfaces **1449, 1450, 1456, 1459 and 1880 have twelve authored
components each and not one of them carries an event mask, an op, a drag field or a drag hook.**
The ability rows are dynamic children the client creates from `onLoad [8422, a, b, c, page]` on
1449:6 / 1450:11 / 1456:6 / 1459:6 / 1880:6, and 8422 -> 8423 resolves the grid to
1449:1, 1450:3, 1456:1, 1459:1 and 1880:1 - which is exactly what `Native950Abilities.GRID` and
`Native950OffensiveAbilities.PAGE_GRID` already use.

A dynamic child has no authored mask, so its entire mask comes from the server's `IF_SETEVENTS`.
Today the server sends:

```
Native950Abilities.bootstrap/opened : interfaceEvents(1449|1880, 1, 0, 263, 0)
                                      interfaceEvents(1449|1880, 1, ANTICIPATION, ANTICIPATION, 2)
Native950OffensiveAbilities.opened  : interfaceEvents(page, grid, 0, 263, 0)
                                      interfaceEvents(page, grid, a.row, a.row, 2)   per registered row
```

`2` is bit 1 - op 1 and nothing else. **Bit 21 is absent, so the client can never begin a drag from
a Powers row.** That is the whole of the live symptom "you still can not drag them there", and it is
the same shape as `HANDOFF-950.md` live test 2 (no event mask over the component the rows live
under).

### 1c. Bit 21 is the drag bit; bits 18..20 are the drag parent depth

`tools/DragMaskScanProbe.java` sweeps all 104,285 components of the cache. Above the seven-bit
use-on window (bits 11..17, which `IComponentDefinitions.getTargetMask` reads as `mask >> 11 & 0x7f`)
only bits 18, 19, 20, 21, 22 and 24 ever occur, in twelve distinct patterns:

```
0x200000 x560   0x240000 x96   0xc0000 x46   0x40000 x35   0x400000 x9   0x1000000 x10
0x100000 x1     0x80000 x20    0x280000 x11  0x600000 x28  0x180000 x1   0x640000 x1
```

Bits 18..20 only ever appear as a small unsigned number (1,2,3,4,6) and bit 21 is the single bit the
whole action-bar drag family uses on both ends. This project's own independent finding agrees:
`HANDOFF-950.md` (Invention pass) records *"Inventory drag parent depth 3 reaches backpack root
(item->1473:5->1473:2->1473:0), mask 0x6d37fe"* - and `0x6d37fe` is ops 1..10, use-on bits 12/13/16,
**bits 18|19 = depth 3** and **bit 21**. A drag source three containers deep needs a depth; an
action-bar slot, which is dragged as itself, carries depth 0 and bit 21. A Powers row is a direct
dynamic child of the grid, so it wants depth 0 and bit 21 as well - i.e. `0x200002` with op 1, the
identical constant the cache itself puts on `1430:66+13k`.

No CS2 script can do this instead of the server: there is no `if_setevents` in the CS2 operation set
of this revision (the whole opcode registry is in `reports/r3-decoder3-cs2-registry-950.tsv`) and
interfaces 1449/1450/1456/1459/1880 author nothing.

### 1d. What the client does once the drop lands - fully decoded, and it is *not* a packet

The chain is `1430:66+13k.onDragComplete` -> **7001** -> **7002** -> 7972 -> **11790** -> **11793**,
decoded with `tools/verify_950_ui_scripts.py --dump`:

* `11786(interface) -> root slot key` (1430 -> 1003, 1670 -> 1032, 1671 -> 1033, 1672 -> 1034,
  1673 -> 1035, 1924/1925 -> 1043/1044, 1436 -> 1003);
* `11799(slot key) -> interface` (the inverse);
* `7974(interface, slot) -> the "Use" sprite hash` - its literals are 93716546 = **1430:66**,
  93716559 = 1430:79 ... i.e. `66 + 13k`, plus 1436:20+13k, 1670:21+13k and 1671:19+13k. This is an
  independent cache confirmation of `FIRST_USE=66`, `STRIDE=13` and the sibling bars;
* `11792(bar number, slot) -> (varp 739+slot, varp 823+slot)` for bar 1, `(751+slot, 835+slot)` for
  bar 2 ... and `(4415/4416, 4429/4430)` for slots 13/14 - the exact varps
  `Native950ActionBar.VARP` / `ITEM_VARP` already publish;
* **`11793` writes them with CS2 `pop_var`** and `11790` then calls `7680 -> 7686` to redraw.

So on a successful drop **the client writes varp 739+k and 823+k itself and draws the icon from its
own write.** Nothing in that chain talks to the server. Whether the client *also* emits client
opcode 12 (IF_BUTTOND, size 18, already decoded byte for byte in `Native950Actions.decodeDrag` from
the 950 writer at 0x1401abf30) is the one question a headless test cannot answer, and the live
capture cannot answer it either because no drag ever started. This is stated as a live-test question,
not guessed.

**Consequence that must be handled either way:** if opcode 12 does not arrive, the client will draw
an icon the server does not know about, and clicking that slot will silently do nothing, because
`Native950ActionBar.handle` reads the server's own `State.type[slot]` and returns without a word when
it is 0. That silence is a defect in its own right.

## 2. "The abilities do not appear in the mini windows"

Three candidate readings, and what the cache says about each:

1. **The bar slots are empty.** They are empty because nothing is assigned: the server publishes
   `packed 0` and item `-1` for all fourteen slots at bootstrap, and the only assignment routes are
   the drag (dead, section 1) and `;;nxt bar`. The cache offers a server-routable fix that is not a
   guess: `1430:256` op 2 is **"Auto-setup Action Bar"** and op 3 is **"Clear Action Bar"**, both
   already inside the option mask `0x2003fe`, both with no client-side `onOp` hook, so both reach the
   server as ordinary IF_BUTTONs (options 2 and 3 = client opcodes 122 and 89). Neither is routed
   today - `Native950ActionBar.settings` only handles options 7/8/9.
2. **The extra "mini" action bars 1670-1673.** They read bar numbers from varbits 29138..29141
   (script 11789), which the server never publishes, so they stay empty. Out of scope this round and
   recorded as such.
3. **The docked Powers panel 1449 versus the large Powers window 1880.** 8423 gives 1449 its own page
   (grid 1449:1) distinct from 1880 (grid 1880:1); the server already sets events on both. Nothing in
   the cache makes the server responsible for *drawing* either, so an empty 1449 would be a client
   page/category question, not a server one. Recorded, not guessed at.

The live test in the report asks the user which of these three they meant, with one click each.

## 3. Adrenaline

Two separate things, as the prompt requires.

**(b) Publication - already correct.** `tools/BarKeysAdrenalineProbe.java` shows varp **679** is the
adrenaline varp: it is the transmit list of `1430:57`, `1503:17`, `1616:2/5/8`, `1923:67/73` and
`640:7/10`, with `onVarpTransmit` scripts 8121/9874/11344/6051/6047/4580/12555, and sixteen CS2 sites
read it (`tools/Cs2LiteralScanProbe.java`, with the 950 opcode numbers - `push_var` is 0x05d7 on this
revision, not the 947 0x01ca). `resources/native950/ui-bindings-950.json` already binds it
(`adrenaline`, varp, max 1000). `Native950Abilities.refresh` writes exactly that varp on every change.
So the meter is bound and driven; it is **not** the defect.

**(a) Generation from ordinary auto-attacks - still refused.** The 2026 "Basic Attack" row carries no
adrenaline gain in this cache and three rounds have refused to invent one. Nothing in this round
changes that, and no number is guessed. What the user saw is almost certainly this: with no ability
on the bar (section 2) and no gain from auto-attacks, there is nothing to move the meter.

## 4. Keybinds

There is **no** `IF_SETOPKEY` server packet in the verified 950 table
(`Native950Protocol.ServerPacket` has IF_OPENTOP/IF_SETEVENTS/IF_SETPLAYERHEAD/IF_SETHIDE/
IF_CLOSESUB/IF_OPENSUB/IF_SETTEXT and no op-key frame), and `1430:65/66/70/71` author no option keys
(`hasOptionKeys` false, no key-rate record). The client therefore owns the key map, and a keybind
press can only reach the server as **op 1 on `1430:66+13k`** - byte for byte the same IF_BUTTON a
click produces, which `Native950ActionBar.handle` already routes. The server-side precondition is
that op 1 is enabled on that component; the cache authors it, and this round also restates it on the
wire so the acceptance can prove it. Nothing else can be routed without inventing a frame.

## 5. Plan

| # | Item | Kind |
| --- | --- | --- |
| A | Arm the Powers rows with `0x200002` (op 1 + drag) instead of `2` on all five surfaces | defect |
| B | Restate the cache's own `0x200000` / `0x200002` over the fourteen bar slots so the contract is on the wire and provable | defect |
| C | Pin every component the fix depends on in `resources/native950/actionbar-950.properties` and re-derive the masks at startup | proof |
| D | Route `1430:256` op 2 "Auto-setup Action Bar" and op 3 "Clear Action Bar" | missing content |
| E | Stop `handle()` from silently ignoring a click on a slot the server believes is empty: say so and republish the slot, which makes a missing opcode 12 visible instead of mysterious | defect |
| F | Acceptance: assert the emitted IF_SETEVENTS masks (fails before A/B), the new menu ops, and the adrenaline varp on the wire | proof |

Out of reach this round, stated plainly: the extra bars 1670-1673; whether the live client emits
opcode 12 after a drop; auto-attack adrenaline gain (refused, no cache value); interface 1449's page
content.
