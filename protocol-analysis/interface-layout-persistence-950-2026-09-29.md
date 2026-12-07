# Native interface layout persistence research — 2026-09-29

Read-only preparation for the user's queued interface-position/setup save and restore task. This report does **not** claim layout persistence is implemented. The only production edit during this investigation was the separately authorized Slayer-wrapper visibility correction in the current Settings task. No client/cache files, login code, server protocol or character save schema were changed.

## Verified current protocol

Client build950.1 SHA256: `fc7492548627a4068e88a7a45ba4f0be93004adf246bb4b174b24ae588768b36`; paired read-only cache is OpenRS2 2721.

| Item | Exact evidence | Consequence |
|---|---|---|
| Client upload | Opcode14, descriptor`140e943c0`, registration`14000a830`, size`-2`; sender`140154780` | Add a typed current input; legacy NIS_VAR_PACKET71 is not this revision |
| Upload header | Sender reserves BEu16 payload length, then one final-chunk byte | Framing consumes the size prefix; input decoder receives final flag then records |
| Record key | `140154c25..c54` writes BEu16 ID | IDs are unsigned16; no transformed short |
| Record value | `140154c59..c7e` resolves the current VARC definition, then invokes its type codec | This is a typed stream, not an unrestricted assumption that every record has six bytes |
| Integer codec | `1403f2eb0` verifies variant type0, byte-swaps the int and writes four bytes; vtable`140b7c570`, member+0x20 | Approved integer layout records have BEi32 values; retain definition checks and reject unsupported types |
| Domain | Sender resolves resource context+`0x208`; `1402ab6b0` selects the same loader for current VARC domain global`140c8d5d8`; native VARC packet119 resolves that global | IDs address VARCs, not character VARPs, account unlocks, or arbitrary gameplay values |
| Final flag | `140154d2b..38` sets1 only after the outgoing record index reaches the upload-vector count | Stage deltas across chunks; do not interpret each packet as a full layout snapshot |
| Server acknowledgement | Opcode136, size0, descriptor`140e97970`, current binding`140111424`→parser`140141630` | Add an empty typed server packet; legacy acknowledgement148 is wrong |
| ACK effect | Native136 compares sent index at world+`0x76e0` with vector at`0x76c8`; when complete it clears the vector and resets the index | Acknowledge an accepted completed upload, after persistence succeeds; do not ACK partial sequences |
| Upload scheduling | World tick`1401489d8` calls sender on worldowner+`0x7620` in game state30; sender compares a timer at+`0xa0` and applies a1000ms interval | Test immediate Save/Logout and disconnect timing; current server-side receipt cannot recover edits never uploaded |

Raw native spans, registration data, hashes and disassembly are in `tools/layout-pass/protocol-proof.json`, `client14-0x1401547b3.txt`, `zero-handlers.txt`, `varc-reader.txt`, `domain-lookup.txt`, `integer-codec-candidates.txt`, `integer-codec-vtable.txt` and `integer-codec-registration.txt`. Native selector`1403f2d10` maps type0 to codec global`140c8d650`; registration`1402aab70..84` installs the verified integer vtable there. The cache definition's type field must still be bound through its current decoder during implementation; do not replace a typed reader with a generic arbitrary-ID integer map.

`Native950Actions` already decodes current window-report opcode9: display-mode byte, BEu16 width, BEu16 height, final unknown flag. Its source explicitly treats the report as telemetry. Do not guess a meaning for the final byte or force saved pixel sizes onto another display.

## Native controls and preset semantics

The current Edit Mode interface is1475, mounted on root1477:693. Existing legacy `InterfaceManager.openEditMode` uses that attachment but its facade VARC3477 write is not admitted through the current native path. Current Settings intentionally reports the pending service until this task is implemented.

Current component decoding was independently checked through production `IComponentDefinitions` against the read-only cache (`LayoutComponentProbe.java`, exit0, `components-native.txt`). No retained partial decode occurred in the eight requested components.

| Control | Current path |
|---|---|
| Edit Mode load | CS8748 initializes the native editor and calls CS8751(1); actual opening must supply the mode state and event permissions |
| Save layout To |1475:41, type16; callback20510 updates transient VARC8373, then selects the current saved name |
| Save layout As |1475:42, type16; callback20511 updates transient VARC8374 |
| Save & Exit |1475:43 onOp20512 creates a dynamic child on1475:48 using the selected preset ID, then invokes ordinary interface option1 |
| Actual server save notification |1475:48, option1, child6/7/12/13; handling component43 alone misses this callback |
| Reset all changes |1475:45, option1; no direct local reset callback in the current component |
| Settings |1475:36, option1 |

Preset IDs6,7,12,13 are Custom1..4 (enum10781 maps0..3 to these IDs; enum10780 supplies labels). Active live arrangement is preset8. Scratch9/10/19 share temporary client state. Built-in layouts are read through enum7709 and cache scripts, not persisted as custom snapshots. Custom names use enum6629 codes, including PC/Laptop/Bossing/PvM/skills/styles; they are not arbitrary player text. Sharing/importing another player's layouts is a separate service and should not accidentally become enabled by this work.

CS8705 receives native layout changes, captures geometry into scratch via8707, and outside Edit Mode updates active8 via8708/8709. CS8702 copies between layout banks and performs native canvas-relative adjustment through8710/8711; CS8387 applies native bounds and minimum dimensions before positioning. Preserve this native behavior; a server that individually rewrites absolute coordinates after every resize will fight it.

CS8709 writes90 supported layout keys across five permanent banks: active8 and four custom banks. Each key has eight fields distributed across two words: x,y,width,height clamped0..4095; two relationship/attachment values encoded with+1 to reserve zero; visible state; and a final clamped alpha-related flag. CS8707 obtains visibility through native IF_GETHIDE and the final flag through normalized0285/current0687 (widget+0x8c inverse-alpha getter). Keep packed fields intact instead of inventing a new coordinate or docking format. Enum7717's four additional keys are1042 Combat Information,1043 Mobile Action Bar,1044 Mobile Revo Bar and1048 Inventory Drag Options; their wrappers belong to mobile UI276/1924. `final-checks.txt` records the exact structures and confirms every serialized key is present in the enum.

The full script census also found the exact native commit/reset function: **CS8754 has two integer arguments**, with arg0 unused and arg1 selecting save1/cancel0. Save1 calls8702(9,selected8373),8702(9,8),19719(selected8373,name8374), then stores last-preset8372. Both branches leave editor mode, relock its windows and invoke normalized0784/current0400, whose native handler`1401fafe0`→`1401a0570` emits the already identified close-modal opcode5. Cancel0 reapplies active8 through8884/8885. Thus server save notification1475:48 can call8754(0,1) after validating ownership and the selected preset child; cancel/reset semantics must use the intended verified branch. `script-references.json`, `cs8754.txt`, `final-checks.txt` and `native-layout-commit.txt` capture this path. This close operation does **not** prove a serverperm upload flush.

## Persistent layout variables

`packed-layout-vars.json` contains all3,600 current domain2 VARBIT definitions used by CS8709. These map to **900** integer VARC words. Every word has current definition raw bytes`030004020700`. The exact definitions are pinned by hash in `layout-allowlist-candidate.json`.

The candidate allowlist contains **925** words after adding script-proven metadata:

| Metadata | VARCs | Evidence |
|---|---|---|
| Source mode + initialized flag |2912(active8),3295(6),3380(7),5215(12),5352(13); only mask0x3f | CS2257,8699,8700,8703; bits0..4 mode and bit5 initialized |
| Per-bank action-bar-related flag |6965(active),6967/6968/6969/6970(custom); only mask1 | CS15999 copies current bit34074 for layout key1003 |
| Active canvas dimensions |8267,8268 | CS15999 captures current native dimensions |
| Custom1 name/dimensions |8269,8270,8271 | CS19718/19,19720/21,15999 |
| Custom2 name/dimensions |8272,8273,8274 | Same scripts |
| Custom3 name/dimensions |8275,8276,8277 | Same scripts |
| Custom4 name/dimensions |8278,8279,8280 | Same scripts |
| Last selected custom preset |8372 | CS8748 reads and validates against enum10781 |

Do not persist transient selection8373/8374, temporary3478..3481, scratch2999/3000, or edit mode3477 as a login state. Metadata analysis is in `layout-metadata.json/txt`. CS19689..19691 read server VARPs12035 and12038..12047 for imported/shared layout metadata; those are **not** client VARCs and are excluded from the upload allowlist.

The allowlist is deliberately a research candidate. It must be supplemented only by demonstrated persistent setup controls. Do not accept all ushort IDs merely because the payload parser can decode them. A word with a partial mask must merge only its layout bits, preserving unrelated current settings. Explicit saved zero values must survive; removing a zero entry then overlaying static nonzero defaults on login would resurrect an old arrangement.

## Existing source gaps

1. `OpenNXT/.../LoginServerHandler.kt` currently always calls `TODORefactorThisClass.populateServerpermVarcs(map)` and sends one `LoginPacket.ServerpermVarcChunk(true,map)` before handoff. Every player receives static defaults. `LoginEncoder.kt` encodes this login-stage chunk as length/final/id/value records. This stage is separate from the encrypted in-game upload14/ACK136 exchange.
2. The old `Player.iLayoutVars`, old opcode71 handler in `core/.../PacketRepository.java` and old login encoder are not the current native session save path. Their1000-entry reset behavior and wrong packet numbers must not be copied.
3. Current `Native950PacketDispatcher.sendStoreServerPermVarcs` is a counted no-op. `Native950Protocol` lacks typed ACK136 and `Native950Actions` lacks typed upload14.
4. Native admission loads the profile in `Native950World.attachOnWorld`; constructing `Native950Session` restores feature state, but session-generated writes remain held until after initial UI bootstrap. A helper that simply sends layout VARCs from its constructor therefore restores too late for initial native onLoad.
5. `Native950InterfaceBootstrap.kt` always opens fixed core panels and hides many layout wrappers. Positions and hidden/docked state must be restored coherently. Blindly persisting all previously open subinterfaces would incorrectly resurrect transient boss bars, modal shops, minigames and service-owned displays. Restore the supported persistent native layout panels, preserve transient service ownership, and let native scripts restore their geometry and docking. This investigation found the hidden Slayer wrapper673; that separate Settings issue was corrected explicitly.

## Proposed implementation sequence

1. Pin upload14, integer type codec/definition relationship and ACK136; implement a bounded typed decoder with strict final flag0/1, exact consumption, supported ID/type validation, chunk limits and no mutation on malformed input. Preserve values as signed32 packed words. Unsupported typed records must be decoded safely or the complete upload rejected; treating arbitrary unknown types as four bytes would desynchronize parsing.
2. Add a versioned layout feature state using the existing character save/atomic checkpoint infrastructure. Keep an accepted current map distinct from an in-progress upload. Merge validated chunks, commit on final, save successfully, then sendACK136. Preserve unknown future state bytes and other features. Retain the last completed snapshot on truncated/disconnected uploads. Reject cross-channel ownership and excessive accumulation.
3. Restore before any root/interface onLoad. Preferred path: expose a verified account layout projection from the authenticated handoff and overlay it onto the new-character baseline in the login serverperm chunk. Alternative: prepend saved VARC frames to the world admission burst **before** UI bootstrap, with an explicit ordering assertion. Do not publish from a constructor whose writes are held until after bootstrap.
4. Open actual1475 at1477:693 through the native interface manager. Implement its exact dynamic save notification, reset/settings actions and event masks. On the verified save actor1475:48, validate editor ownership and preset child, then run8754(0,1); it performs scratch→selected custom and active8, name/dimensions/initialized state, and native close. Use its verified cancel branch or the appropriate native reset operation for each distinct control; do not conflate Reset all changes with saving. Do not introduce replacement menus.
5. Reconcile the fixed bootstrap with saved visibility/docking for supported permanent panels. Keep server permission checks and service-owned transient windows. Let native canvas-relative scaling and clamping adapt the layout when window size or display mode changes.
6. Exercise real encrypted upload14 chunks, ACK136 bytes, native editor clicks, disconnect/logout and new sessions backed by a disposable save directory. Required cases: positions/size/docking/visibility; all four independent custom presets and names; active unsaved-to-preset layout; explicit zeros; two distinct players; malformed/truncated/oversized/unknown-ID input; future state preservation; changed canvas sizes; default first login; last edit followed immediately by Save/Logout; transient boss/modal windows remain transient.

## Remaining verification before implementation can claim completion

- Bind current cache VARC definition type/lifetime decoding to the pinned native codec selector. Existing OpenNXT's generic VAR definition decoder still reflects older field opcodes and cannot be blindly reused for raw`030004020700`.
- Distinguish Reset all changes (1475:45) from the now verified cancel-and-exit8754(0,0); verify the exact reset action before wiring it. Confirm open-mode3477/initial snapshot order and native event masks.
- Resolve upload throttling at immediate logout; a server cannot promise restoration of client changes never transmitted. Inspect the actual logout/flush order and validate it with an unmodified client or a faithful native input sequence.
- Confirm restored panel visibility and docking against live native rendering when the later implementation is ready. Current evidence is cache/native source and packet behavior, not a live screenshot assertion.

## Reproducible evidence

Read-only scripts and outputs live under `tools/layout-pass/`. Important entry points: `cache-trace.py`, `layout-inspect.py`, `layout-vars.py`, `layout-metadata.py`, `layout-allowlist.py`, `protocol-proof.py`, `LayoutComponentProbe.java`, `op-functions.py`, `integer-codec-candidates.py`, and `script-references.py`. Native executable access uses `tools/dis950.py`; script decoding uses the full current950 registry and operand widths. Research outputs do not alter production resources or builds.
