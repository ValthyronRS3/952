# The 950 client's drag gate, disassembled (stream `abardrag`, 22 September 2026)

Binary: `OpenNXT/data/clients/950/win64/original/rs2client.exe`, SHA-256
`fc7492548627a4068e88a7a45ba4f0be93004adf246bb4b174b24ae588768b36`
(`Native950Protocol.ORIGINAL_CLIENT_SHA256`), read with `tools/dis950.py`. Read-only; no binary,
cache or server was written. Every address is a 950 virtual address.

Round 4 changed the Powers ability rows from event mask `2` to `0x200002` on the reasoning that
**bit 21 is the drag bit**, derived by analogy with this engine's own 910-era `Bank.java` and
`Inventory.java`. The build shipped and the drag still did not start. This pass answers the
question from the client instead.

## Reproducing

```
python -B tools/dis950.py func  0x140107970            # IF_SETEVENTS parser
python -B tools/dis950.py func  0x1401a0d90            # where the packet's mask is stored
python -B tools/dis950.py func  0x1401a1070            # the effective-mask accessor
python -B tools/dis950.py xrefs 0x1401a1070            # all 21 readers of an event mask
python -B tools/dis950.py range 0x1401aa710 0x160      # begin drag
python -B tools/dis950.py range 0x1401a4e60 0x1f0      # the hover handler and the drop-target gate
python -B tools/dis950.py range 0x1401ab880 0x120      # resolve the drag root
python -B tools/dis950.py range 0x1401aaac0 0xa0       # the drag release handler
python -B tools/dis950.py range 0x1401abe30 0x400      # the opcode 12 writer
```

## 1. Where a component's event mask comes from

`IF_SETEVENTS` (server opcode 24, size 12) is parsed at `0x140107970` and hands its five fields to
`0x1401a0d90`. That function walks `fromSlot..toSlot` and, per slot, stores a **pair of ints** into a
two-level hash map hanging off the interface manager at `+0x110/+0x118/+0x120`: the outer key is the
component hash `(interface << 16) | component`, the inner key is the dynamic slot, and the record is

```
entry+0  slot key
entry+4  the event mask          <- IF_SETEVENTS writes this (7th argument = 0)
entry+8  a second int            <- the other parser at 0x14010791b writes this (7th argument = 1)
```

`0x1401a1070` is the accessor every consumer uses. It looks the pair up by
`([inst+0x18] << 16) | [inst+0x1a]` then by `[inst+0x1c]` (the instance's interface id, component id
and dynamic slot; `0xFFFF` folds to `-1`), and **returns a pointer whose first int is the effective
mask**. When there is no entry it falls back to `[inst+0x140]`, the component's own authored value,
and when that is empty (`0` and `-1`) to a static default at `0x140C824D0`.

Two consequences, both load-bearing:

* the server's `IF_SETEVENTS` **replaces** a component's mask for that (hash, slot); it does not
  merge with the authored one;
* `xrefs 0x1401a0d90` returns **exactly two callers**, both packet parsers. **No CS2 opcode writes
  this map**, so for a dynamic child - which has no authored mask of its own - the server's
  `IF_SETEVENTS` is the whole mask. That is why the Powers rows are entirely the server's problem.

## 2. Every bit the client tests, from the 21 readers of `0x1401a1070`

| Call site | Test | Bit(s) | What the code does next |
| --- | --- | --- | --- |
| `0x14016a74d` | `lea ecx,[op+1]; shr edx,cl; test dl,1` | option `n` = bit `n+1` | suppresses the menu entry |
| `0x14019fc88`, `0x1401a980a` | same shape | option bit | the click/menu path |
| `0x1401699b3` | `shr ecx,0x16; test cl,1` | 22 | a second single-bit flag |
| `0x14019f723` | `test dword [rax],0x3f800` | 11..17 | the use-on window |
| `0x1401d1797` | `shr edx,0xb; and edx,0x7f` | 11..17 | the use-on window |
| `0x1401a4fe9` | `shr ecx,0x15; test cl,1` | **21** | **stores the component as the drop target at `[state+0x2b8]/[state+0x2c0]`** |
| **`0x1401aa780`** | `test ecx,0x1c0000` / `shr ecx,0x17; test cl,1` | **18..20 or 23** | **begins the drag** |
| `0x1401ab8fe` | `shr eax,0x17; test al,1` | 23 | resolves the drag root |
| `0x1401a8849` | `shr ecx,0x17; test cl,1` | 23 | (same family) |
| `0x1401a565e`, `0x1401a7bc5`, `0x1401a7f31`, `0x1401a80ee`, `0x1401a9023`, `0x1401a91e5`, `0x1401ae3b8` | `test byte [rax+3],1` | 24 | not derived |
| `0x1401a4234`, `0x1401ae763` | `cmp dword [rax],0` | any | "is this component interactive at all" |

## 3. The begin-drag gate, byte for byte

`0x1401aa710`, reached from the hover/move handler at `0x1401a4ed0`:

```
1401aa732  cmp  qword [rdx+8], 0      ; no component -> return
1401aa73c  mov  rax, [rcx+0x288]      ; a drag is already in progress -> return
1401aa780  call 0x1401a1070           ; effective mask for (hash, slot)
1401aa785  mov  ecx, [rax]
1401aa787  test ecx, 0x1c0000         ; bits 18..20, the drag parent depth
1401aa78d  jne  0x1401aa7e4           ;   -> draggable
1401aa78f  shr  ecx, 0x17
1401aa792  test cl, 1                 ; bit 23
1401aa795  jne  0x1401aa7e4           ;   -> draggable
1401aa797  ...                        ; otherwise mark "not draggable" and abort at 0x1401aa826
1401aa846  mov  [rbx+0x288], rax      ; draggable: THIS becomes the drag source
1401aa84d  mov  [rbx+0x290], rdx
```

**Bit 21 is never consulted.** The drag begins if and only if

```
((settings >> 18) & 7) != 0   ||   ((settings >> 23) & 1) != 0
```

## 4. Bit 21 is the *drop* bit

`0x1401a4fe9`, in the same hover handler, on the component under the cursor while a drag is active:

```
1401a4fe9  call 0x1401a1070
1401a4fee  mov  ecx, [rax]
1401a4ff0  shr  ecx, 0x15             ; bit 21
1401a4ff3  test cl, 1
1401a4ff6  je   0x1401a5038           ; not a drop target
1401a5009  mov  [r14+0x2b8], rax      ; drop target
1401a5017  mov  [r14+0x2c0], rdx
```

and the opcode 12 writer reads exactly those two fields:

```
1401abe38  mov  rdx, [rcx+0x288]      ; ... 0x1401ac1bd: r15/rsi = source pair (+0x288/+0x290)
1401abe7a  mov  rdx, [r8+0x2b8]       ; ... 0x1401ac1d0: r14/rbp = target pair (+0x2b8/+0x2c0)
1401abf65  movzx eax, word [rsi+0x1c] ; source slot     -> b0..b1
1401abfaa  ... [rsi+0x18], [rsi+0x1a] ; source hash     -> b2..b5
1401ac07f  movzx eax, word [rbp+0x1c] ; target slot     -> b9..b10
1401ac0b7  ... [rbp+0x18], [rbp+0x1a] ; target hash     -> b11..b14
```

**So round 4 put the drop-target bit on the drag source.** `0x200002` on a Powers row says "you may
drop something on this row and it has one option"; it says nothing about picking the row up. The
fourteen action bar slots were right all along - `1430:65+13k = 0x200000` and
`1430:66+13k = 0x200002` are drop hosts, which is what a bar slot is.

## 5. What the depth field means, and why this pass uses bit 23 instead

`0x1401ab880` resolves the drag's *root* once the drag has begun and again on release:

```
1401ab8fe  call 0x1401a1070
1401ab907  shr  eax, 0x17
1401ab90a  test al, 1                 ; bit 23
1401ab90c  je   0x1401ab935
1401ab911  mov  byte [rbx], 1         ;   -> "rootless", out flag set, no walk
1401ab935  shr  edx, 0x12
1401ab938  and  edx, 7                ; depth
1401ab93b  jne  0x1401ab961           ;   -> walk that many parents (loop at 0x1401ab9a0,
1401ab940  ...                        ;      parent accessor 0x1401a8a50)
                                      ; depth 0 -> no root, no out flag: nothing happens
```

The walk's parent accessor `0x1401a8a50` is *not* `parentLayer`: for an instance with a dynamic slot
(`[inst+0x1e] != 0xFFFF`) it indexes the parent list, and for a static one it follows the
interface's **mount point into the hosting interface**. Running out of parents, or meeting a
component with a different dynamic slot, ends the walk in the same "rootless" state that bit 23
produces (`0x1401abaed` sets the out flag, `0x1401abb2c` sets `[state+0x2f8] = 1`).

The caller sends the packet when either output is present:

```
1401ab2cf  call 0x1401ab880
1401ab2d4  cmp  qword [rsp+0x58], 0   ; a root was found
1401ab2da  jne  0x1401ab2e5
1401ab2dc  cmp  byte [rbp+0x360], 0   ; or the drag is rootless
1401ab2e3  je   0x1401ab2ed
1401ab2e5  call 0x1401abe30           ; opcode 12
```

There is a further, weaker signal that points the same way. The per-frame input pass `0x1401a31b0`
writes `[state+0x2ee] = ([state+0x2f8] != 0)` at `0x1401a3305`, and the drag **release** handler
`0x1401aaac0` refuses to do anything unless both `[state+0x2ed]` and `[state+0x2ee]` are non-zero
(`0x1401aab04`, `0x1401aab11`). Read at face value that says a *bounded* drag never reaches the drop
handler at all. This pass does not claim that reading is complete - `0x2ed`'s only setter
(`0x1401a4311`) was not traced to a specific mouse event - but it is one more reason to prefer the
spelling that is rootless by construction.

**Therefore the mask this round sends for a Powers ability row is `(1 << 23) | 2 = 0x800002`:**
option 1 so the row can still be clicked, and bit 23 so the drag starts rootless and the drop is
hit-tested in screen coordinates - which is what a drag from the Powers book to the action bar, two
different interfaces, has to be.

**Why not a depth.** A depth is what the cache's own 211 drag sources use (`tools/DragBitCensusProbe`,
`tools/DragSourceListProbe`: depth 1 x132, 2 x31, 3 x46, 4 x1, 6 x1, and **bit 23 on none of the
104,285 components**). But every one of those is a component that is dragged *inside* its own
window - sliders, scroll handles, window move handles, and grids whose drop targets are siblings -
and the number chosen is per-UI, not a function of the tree (`tools/DragParentChainProbe`: 116:47
has depth 3 with 5 authored hops, 1708:14 depth 2 with 5, 891:35 depth 4 with 4). Nothing in the
cache authors the Powers rows or the bar slots, because those masks are the server's; the absence of
bit 23 from the cache is therefore not evidence that the client does not honour it - the client's
own begin-drag gate and root resolver both read it, in the two instructions quoted above.

## 6. The click path

`1430:66+13k` is a **child of** `1430:65+13k` (`tools/ActionBarSlotGroupProbe`: parent=1430:65,
type 5, `ops=[Use]`, mask `0x200002`), so the innermost component under the cursor over a bar slot is
the one that carries option 1. The click gate is `(mask >> (1 + option)) & 1` (`0x14016a752`), bit 1
is set, and the server already routes `IF_BUTTON1` on `1430:66+13k`. **No cache-level defect was
found in the slot click**, and the round-4 restatement of `0x200000`/`0x200002` over those components
is byte-identical to the authored values, so it cannot have broken it either.

The premise that the click is broken rests on the live capture containing no slot activation.
**Corrected by the verifier:** that capture could not have shown one in any case.
`Native950Interactions.button` prints its `Interface action ...` line only after every early handler
has declined, and `Native950Abilities.handle` -> `Native950ActionBar.handle` consumes `1430:256` and
all fourteen `1430:66+13k` Use sprites before it. The capture
(`temp/top50/live-session-2026-09-22.log`, a single boot at 05:07 ending with the player walking
through Al Kharid) is therefore **structurally blind to both the slot click and Auto-setup**; the
absence of a `1430:256` line is expected whether or not Auto-setup ran, and the earlier reading of
it - "so the capture does not cover that period" - was wrong. The one action bar input it holds is
`1430:59 option=1`, which is `1430:58`'s child "Toggle" with a client-side `onOp` hook 8129 - not a
slot, and (verifier's whole-cache scan) not auto-retaliate either. **"No slot activation arrived" is
not established by this capture**; live-test step 2 settles it in one click, and the trace line the
verifier added to `Native950ActionBar.handle` settles it in the next capture.

## 7. What is still not proven

* Nothing here has been seen in the running client. The gate, the drop bit, the packet's field
  sources and the parent walk are read off single instructions; the *rendering* of a rootless drag is
  not.
* `[state+0x2ed]`'s setter at `0x1401a4311` was not tied to a specific mouse event, so section 5's
  "a bounded drag never completes" is a reading, not a proof. It does not affect the choice made,
  which is safe under either reading.
* Bits 22 and 24 are read by the client (`0x1401699b3`, and seven sites testing `byte [rax+3]`) and
  are not derived here.
* Whether retail's server uses bit 23 or a depth for these rows cannot be known from this cache.
