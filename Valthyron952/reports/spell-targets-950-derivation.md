# Magic HUD spell targeting on 950 - client derivation (SKILLS11P2 magic, 29 Sep 2026)

Client: `OpenNXT/data/clients/950/win64/original/rs2client.exe`, SHA-256
`fc7492548627a4068e88a7a45ba4f0be93004adf246bb4b174b24ae588768b36` (the binary every address in
`Native950Actions` refers to; `client/rs2client.exe` hashes differently and was not used). Tool: `tools/dis950.py`
(capstone). Descriptor of opcode N = `0x140e942e0 + 16*N`.

## How a spell becomes a selection
- Component op index 10 (`cmp r14,0xa` at `0x1401a5ebc`, taken branch `0x1401a5f35`) calls the selection setter
  `0x14019f3e0`, which stores the source hash (`+0x25c`), slot (`+0x260`), item (`+0x264`) and
  `(events >>> 11) & 0x7f` as the target mask (`+0x21c`, at `0x14019f4e8`). No packet is sent for the selection.
- The server's part is the IF_SETEVENTS target bits of the row. Bits: 11 ground item, 12 NPC, 13 object, 14 player,
  15 self, 16 component (the 910 `sendIComponentSettings(1461, ..., 8617038)` carried 11-14 and 16).
- Proven by the binary: the by-name player caller `0x14020117e..0x14020122b` tests mask `0x18`, then `0x10` when the
  index is the local player's and `0x08` otherwise, before calling the player-target sender.

## Opcode 102 = selected component on a PLAYER (size 12)
Sender `0x1400e6a60` (`lea rax,[descriptor 102]` at `0x1400e6a94`). Thunks `0x14010b560` (`[[menu+8]+0x48]`, the
player entity's index, the field the player-option writer `0x1400e65d0` sends) and `0x14010b510` (the local player's
index `[[client+0x19fa8]+0x48]`). After sending, the walk is skipped for the local player (`0x1400e6cfc`) and otherwise
the index is looked up in the player list `[client+0x19950]` - the list the player-option dispatcher `0x1400e6790`
uses (its jump table yields descriptors 20.. = player options).

| bytes | field | writer |
|---|---|---|
| 0 | -modifier | `0x1400e6ad1 neg dl` |
| 1..2 | player index, BE, low +128 | `0x1400e6ae5`, `0x1400e6af7` |
| 3..4 | selected slot, BE, low +128 | `0x1400e6b26`, `0x1400e6b31` |
| 5..7 | selected item, BE u24 | `0x1400e6b65`, `0x1400e6b7e`, r8b |
| 8..11 | selected hash as [h>>8, h, h>>24, h>>16] | `0x1400e6bb9..0x1400e6c0c` |

## Opcode 112 = selected component on a GROUND ITEM (size 17)
Sender `0x1400e5d80` (`lea rax,[descriptor 112]` at `0x1400e5db4`), thunk `0x14010b8c0`. Entity fields match the
ground-item option writer `0x1400e5ad9`: x `+0x4c`, y `+0x50`, item `+0x48`.

| bytes | field | writer |
|---|---|---|
| 0..1 | x, LE u16 | `0x1400e5dde`, `0x1400e5df4` |
| 2 | -(modifier \| flag2) | `0x1400e5e39`, `0x1400e5e40` |
| 3..4 | selected slot, BE, low +128 | `0x1400e5e5c`, `0x1400e5e67` |
| 5..7 | selected item, LE u24 | `0x1400e5ea4..0x1400e5ed5` |
| 8..9 | y, BE u16 | `0x1400e5edd` + host-order swap |
| 10..13 | selected hash, BE i32 | `0x1400e5f3c bswap` |
| 14..16 | ground item as [i>>8, i>>16, i] | `0x1400e5f5f..0x1400e5f9a` |

Fixtures: `tests/modern947/Native950SpellTargetFramesTest.java`. Server: `Native950Actions.ItemOnGroundItemAction` /
`ItemOnPlayerAction`, dispatched by `Native950SpellTargets`.
