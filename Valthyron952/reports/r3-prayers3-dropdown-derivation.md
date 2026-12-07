# The quick-prayer preset name drop-down, re-derived (2026-09-21, stream `prayers3`)

Round 2 (`reports/r2-prayers2-2026-09-21.md` section 7) concluded that the preset editor's name
drop-down cannot produce a server packet, because no component of 1477:891..902 or 1477:822 carries
an op in this cache. **That inference is wrong**, and this note replaces it. The conclusion - no
pick packet may be bound - survives, but for a different and much more specific reason, and the
work that would be needed to bind one is now named precisely.

Client binary: `OpenNXT/data/clients/950/win64/original/rs2client.exe`, SHA-256
`fc7492548627a4068e88a7a45ba4f0be93004adf246bb4b174b24ae588768b36`. Scripts decoded with
`tools/prayer/decode_prayer_scripts.py` (the saved 947 -> 950 opcode map in
`protocol-analysis/ui-scripts-950-evidence.json`); disassembly with the project tree's
`<project>\tools\dis950.py` (it is not part of the worktree's `tools/`).

## 1. Why the round-2 premise does not hold

The rows of this drop-down are not cache components. Script **10435** (index 12, 4,236 bytes,
sha256 `1f10e812ba7a6e57618540858d94d812eda2160ec1c4581145180b7cd6d02233`) creates them and gives
them their op at run time:

```
035e iload 12          ; the row container
0511 push  (0, 5)      ; component type
035e iload 12
07b2  0                ; its current child count
0691  1                ; cc_create(container, type, index)
...
0511 push  (0, 1)
0511 push  (2, 'Select')
083c  1                ; cc_setop(op 1, "Select")      <- runtime, not the cache
0511 push  (0, 13126)
035e iload 11
0883  0
0511 push  (2, 'ii')
006a  1                ; cc_setonop(client script 13126, ...)
```

**Provenance of the three mnemonics, corrected by the verify pass.** `HANDOFF-950.md` does NOT
record any of them; that citation was wrong. Of the three, only **`0x83c cc_setop`** has a recorded
meaning anywhere in either project: the 947 name table in
`C:\Users\developer\Desktop\AstraNXT\OpenNXT\tools\dump_native947_cs2.py`
(`NAMES = {... 0x83c:'cc_setop', 0x550:'cc_setobject', ...}`), and the printed opcodes are 947
opcodes, because `verify_950_ui_scripts.decode` translates each 950 opcode back through the saved
map before printing (947 `0x83c` is 950 `0x819`, support 1213/1213). `0x691` (as `cc_create`),
`0x006a` (as `cc_setonop`) and `0x109` (as `cc_find`) are **this pass's own reading of the operand
shape**, not recorded meanings - consistent with the listing (a container, a component type, the
container's current child count, then `0691 1`), but not independently attested.

The conclusion does not rest on them. What matters is `0x83c cc_setop`, which IS attested, and
which the listing applies to `push (0, 1)` + `push (2, 'Select')` while the list is open: a
component that carries no op in the cache can therefore carry op 1 while the list is open, and "no
static op" proves nothing at all about the pick. Nothing below section 3 depends on any CS2
mnemonic at all - section 3 is the client binary itself.

## 2. The chain, corrected

| Step | What it is |
|---|---|
| 1890:23 / 1890:99 | the name field of the create form and of the edit form. Op "Select", **no hook of their own** |
| 1890:55 / 1890:97 | their sibling containers, whose **onLoadHook** is `[10423, 1890:22, 1890:23, 8657, "Select a name", 0]` and `[10423, 1890:98, 1890:99, 8657, "Edit preset name", 0]` |
| 10423 -> 10427 -> 10431 -> 3376 | 3376 is the generic drop-down builder. It gives the field op 1 **"View options"** (`0x113`/`0x83c`) and hooks `10434` on it with `cc_setonop`/`if_setonop` (`0x006a`) |
| 10434 -> 10435 | renders the open list |
| 10435 | picks one of three root sets by a layout switch and fills them |
| 13126 | the per-row "Select" hook: `cc_find` then one further call, all client side |

The three root sets, from the literals at the head of 10435:

| Layout | base | labels | rows | others |
|---|---|---|---|---|
| A | 1477:891 | 1477:896 | **1477:897** | 895, 893, 892, 902, 894 |
| B | 906:159 | 906:164 | **906:165** | 163, 161, 160, 166, 162 |
| C | 744:361 | 744:366 | **744:367** | 365, 363, 362, 368, 364 |

Per iteration of the row loop, 10435 creates **one type-4 (text) child under the label container**
unconditionally, and then, under the row container, **zero to three type-5 children**: an
"Expand/Collapse" overlay when the row is a category head (`i30 != -1`), the "Select" overlay when
the row is selectable (`i21 == 1`), and a status graphic when `i31 != -1`. Those three flags come
out of scripts `13129` and `10454`, which this pass could not evaluate for this drop-down's
arguments.

The pick itself is recorded client-side: 10435 writes `setvar 1211904`, `1212160` and `1212416`
(varps 4734, 4735 and 4736 - operand is `id << 8`) and deletes the list again with `cc_deleteall`.

## 3. What actually decides whether a click becomes a packet

The interface-action dispatcher, disassembled:

```
1401a97f6  mov  r15d, [rbp+0x148]        ; slot
1401a97fd  mov  r12d, [rbp+0x140]        ; component hash
1401a9804  mov  rdx, rdi
1401a9807  mov  rcx, r14
1401a980a  call 0x1401a1070              ; look the acting component up
1401a980f  mov  ecx, r13d                ; the option index, 1..10
1401a9812  mov  edx, [rax]               ; its event mask
1401a9814  shr  edx, cl
1401a9816  test dl, 1
1401a9819  je   0x1401a992e              ; bit clear -> NO packet is written at all
...
1401a98d2  je   0x1401a98f9              ; the std::string at component+0x158 is empty
1401a98f2  call 0x1401a9bd0              ;   non-empty: the other, string-carrying writer
1401a98f9  lea  eax, [r13-1]; cmp eax, 9 ; option 1..10
1401a990f  lea  rdx, [rip+0x9ba2ea]      ; = 0x140b63c00, the 10 IF_BUTTON descriptors
1401a9929  call 0x1401a9980              ; the IF_BUTTON writer
```

`0x1401a1070` is a two-level hash-map lookup: the outer map is keyed by
`(interface << 16) | component` (the u16s at the menu record's +0x18 and +0x1a, with 0xFFFF read as
-1) over the bucket array at `[obj+0x118]` sized `[obj+0x120]`; the inner map is keyed by the
**sub-slot** (the u16 at +0x1c) over `[node+0x10]`/`[node+0x18]`. The value's first int is the
event mask.

That is the same table the server writes. `Native950Packets.interfaceEvents` (IF_SETEVENTS, opcode
24) is parsed at `0x140107970`, which reads the mask, the last slot, the first slot and the
component hash and hands them to `0x1401a0d90` - and `0x1401a0d90` walks `[r13+0x118]` and
`[r13+0x120]`, then the inner `[rcx+0x10]`/`[rcx+0x18]`, exactly as the reader does.

**Conclusion.** A "Select" click on a drop-down row would reach the server as an ordinary IF_BUTTON
carrying the row container's hash (1477:897, or 906:165 / 744:367) and the dynamic child's index as
the big-endian u16 slot - **if and only if the server has unlocked option 1 over that sub-slot
range with IF_SETEVENTS**. Nothing about it is client-refused; it is simply not unlocked.

## 4. Exactly what is missing

1. **The sub-slot to enum-row mapping.** The slot the client reports is the index of a dynamically
   created child of the row container, and 10435 creates between zero and three of them per row. It
   equals the enum 8657 row only if every row is a plain selectable leaf with no status graphic,
   which is what scripts 13129 and 10454 decide. Evaluating them for this drop-down's actual
   arguments needs a CS2 interpreter; reading the listings is not enough, because 10435's own
   parameters arrive through two event placeholders (`-2147483645`, `-2147483643`) whose runtime
   values this pass did not resolve.
2. **Evidence that retail unlocks that range.** None was found. The pick may legitimately never
   leave the client: the three varps 4734/4735/4736 are written client-side, and the name could be
   carried by the create/save button's own packet instead.

Binding a listener on an unverified sub-slot meaning would silently give a preset the wrong name,
which is worse than the present behaviour of always taking name slot 1. So no range is unlocked and
no packet is bound. The inert 1477:822 branch in `Native950QuickPrayers` is kept as a bounded guard
(only while the editor is open with a pick pending, and the slot validated against enum 8657) with
this derivation recorded beside it.

## 5. What a future pass would do

Write a small CS2 interpreter for the decoded opcode set - the arithmetic, branch, switch, enum and
`cc_*` opcodes are already named - run 10435 with the quick-prayer arguments against this cache, and
read off how many children it creates under 1477:897 and in what order. If the answer is one per
row, the server can unlock op 1 on 1477:897 / 906:165 / 744:367 over slots 0..(rows-1) while the
editor is open and accept the pick as an ordinary IF_BUTTON; the whole route would then be two
already-verified packets and a derived index, with no guess left in it.
