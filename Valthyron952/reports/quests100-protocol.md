# quests100 protocol pass - quest presentation on the 950 client (23 Sep 2026)

Agent `protocol`, branch `q/protocol`. Scope: ROUTERS.md §17-21 and "P3 - protocol research": the presentation
features the 100 quests want and this port had never verified on the 950 client. Rule: ship only what is
proven from the 950 client; document the rest as NOT VERIFIED (narrate instead).

Quest-author summary: `notes/QUEST-PRESENTATION-950.md`. Code: `Native950QuestPresentation`. Proof:
`Native950QuestPresentationAcceptance` - **PASS, 38,158 checks** (below; after the verification fixes of §12).

## 0. Result

| # | Feature | Status | Wire | 950 parser / sink | Independent lines of evidence |
|---|---|---|---|---|---|
| 1 | Chatbox item box ("You find a key" + model) | **SHIPPED** | IF_OPENSUB 1189 + IF_SETTEXT 1189:3 + RUNCLIENTSCRIPT **3449**(obj, zoom) + Continue 1189:20 | CS2 3449 -> if_setobject handler 0x1401e0fe0 -> 0x1401d0c40; if_setmodelzoom 0x1401e3920 -> 0x1401d2bd0 | cache interface 1189 layout; script 3449 decoded; CS2 op handlers disassembled; 1186 shape parallel; all opcodes already verified |
| 2 | Hint arrow NPC / player / tile / clear | **SHIPPED** | **HINT_ARROW 98**, 14 B | 0x1400fa0a0 (arrow records at [client+0x198f0]+0x90+0x2c*slot) | field walk = 14; 919 HINT_ARROW (op 124) parser same structure; legacy 910 `sendHintIcon` field-for-field; routed: the NPC arrow carries the index NPC_INFO gave the client, the player arrow the index a decoded PLAYER_INFO frame added the target at (§12) |
| 3a | Sound effect | **SHIPPED** | **VORBIS_SOUND 54** (19 binds the same parser), 10 B | 0x14010ac20 -> 0x1403e8e00 -> 0x1403e90e0 | field walk = 10; 919 SYNTH/VORBIS_SOUND share one parser too (shape 0.711); legacy 910 `sendVorbisSound` with id widened u16 -> int; client CS2 sound op 0x5e9 uses the same function with the same 5 arguments |
| 3b | Voice line | **SHIPPED** | **VORBIS_SPEECH_SOUND 44**, 8 B | 0x1400f0580 -> 0x1403e90e0 | field walk = 8; 919 VORBIS_SPEECH_SOUND (shape 0.631); legacy `sendVorbisSpeachSound`, id widened |
| 3c | Jingles by id | **SHIPPED** (existing verified route) | MUSIC 107 via `sendNative950Jingle` | - | 127 quest jingle archives from the RS3 wiki File: pages, pinned |
| 3d | Music unlock by name | **SHIPPED** | none (server state + message) | - | enum 1345/1351, same pins as `Native950RegionMusicCatalog` |
| 4a | Camera move-to | **SHIPPED** | **CAM_MOVETO 90**, 6 B | 0x140109fd0 -> 0x14011aa30 | field walk = 6; 919 CAM_MOVETO calls the matching camera function (vtable slot pairing, the 7th argument `[rsp+0x30]=1`); legacy `sendCameraPos`; the 919 shape scores for 90/52 are inverted and not used (§5) |
| 4b | Camera look-at | **SHIPPED** | **CAM_LOOKAT 52**, 6 B | 0x140109e80 -> 0x14011abf0 | same |
| 4c | Camera reset | **SHIPPED** | **CAM_RESET 72**, 0 B | 0x14010a1d0 -> 0x14011ada0 | 919 CAM_RESET (shape 0.706): same call with the player's camera setting byte |
| 4d | Camera shake / stop shake | NOT VERIFIED | op 27 (6 B) | 0x140109cf0 -> controller vtable +0x60 | byte positions derived; argument meanings not |
| 5a | Tile spot animation | **SHIPPED** | UPDATE_ZONE_PARTIAL_FOLLOWS + **MAP_ANIM 14**, 11 B | 0x140114d40 -> 0x1401280b0 / 0x140128800 | field walk = 11; zone globals; 919 MAP_ANIM (shape 0.424, same structure); shares the spot-effect constructor 0x1403bad30 with the verified entity spotanim mask, so the id space is the same |
| 5b | Loc animation | **SHIPPED** | UPDATE_ZONE_PARTIAL_FOLLOWS + **LOC_ANIM 75**, 7 B | 0x140114450 -> loc-op record +0x60 | field walk = 7; zone globals; 919 LOC_ANIM (7 B, same field set); the loc-op record's +0x60 is -1 in LOC_ADD_CHANGE/LOC_DEL and the 4-byte id here |
| 5c | NPC ForceMovement | NOT VERIFIED (adapter) | NPC mask bit 14 | `Native950NpcMasks.Update.forceMovement` | writer derived earlier; no engine adapter |
| 6 | Fade to black/in, minimap flag, other interface models | NOT VERIFIED | - | - | see §7 |

Nothing existing changed behaviour: the 910 senders stay NO-OP/STRICT (asserted by the acceptance), the
legacy `Native950Dialogues.open(1189)` bridge still refuses, and every new `ServerPacket` constant is a new
opcode no existing writer used.

## 1. Sources and method

* **950 client**: `OpenNXT/data/clients/950/win64/original/rs2client.exe`, SHA-256
  `fc7492548627a4068e88a7a45ba4f0be93004adf246bb4b174b24ae588768b36` (`Native950Protocol.ORIGINAL_CLIENT_SHA256`),
  read with `tools/dis950.py` (read-only). The deployed `client/rs2client.exe` (SHA-256 `9ce771772b86...7696`) differs
  from it in 1,303 bytes: **1** in the PE section table (file offset 0x228 = VA 0x140000228, the `.text` section
  header's VirtualSize, 0x7f3c40 -> 0x7f3cc6, grown to cover the patch code appended at 0x1407f4c40; the PE checksum
  field at 0x170 is 0xd422ac in both), **102** in `.text` 0x1406dc78b..0x1407f4cc2 (five runs: 0x1406dc78b, 0x1406dc8f9,
  0x1406dca2d, 0x140796ea0 and the appended 0x1407f4c40..0x1407f4cc2) and **1,200** in `.rdata` 0x140b75c21..0x140b7612f
  (two runs, 0x140b75c21..0x140b7601e and 0x140b76030..0x140b7612f) - the connection/RSA patches. **No function or
  constant used below lies in those ranges** (every address this report cites was checked against them), so every
  derivation holds for the client the user runs. Neither binary was run or written.
* **919 client** (names as leads only): `AstraNXT/archive919/rs2client.exe`, SHA-256 `c9f91640...a3e7`, with the upstream
  OpenNXT name table `AstraNXT/OpenNXT/data/prot/919/serverProtNames.toml` (195 names, community-derived).
  `tools/quests100/protocol/handlers919.py` recovers the 919 handlers (919 binds `std::function`s with
  `lea rdx,[descriptor+8]`; 185 of 195 bound) and ranks 950 handlers by normalised instruction shape
  (`handlers919-vs-950.txt/.json`). Sanity anchors: 919 IF_SETTEXT -> 950 115, MIDI_SONG -> 107 (MUSIC), OBJ_COUNT -> 70,
  MAP_PROJANIM -> 114 and MAP_PROJANIM_HALFSQ -> 154 (the round-2 derivation) all come out on top. A shape score is a lead;
  every row used below is then walked in the 950 parser.
* **Legacy 910 encoder**: `core/com/rs/network/packet/PacketDispatcher.java` (field order and widths the 910 server wrote
  for the same packets).
* **950 client scripts**: complete round-3 decoder (`Valthyron952/tools/death2/cs2_decode_950.py`),
  `tools/quests100/protocol/cs2_all.py` (decode all 21,098 scripts once, search pushed ints). CS2 opcode names are 947 ids;
  their 950 handlers from `Valthyron952/reports/r3-decoder3-cs2-registry-950.tsv` and the proven 947->950 map in
  `Valthyron952/reports/ui-scripts-950-evidence.json`.
* **OpenNXT 950 prot** (`OpenNXT/data/prot/950`) names only the 19 lobby/UI packets already in `Native950Protocol`; no help here.

## 2. The chatbox item box (priority 1)

**Interface 1189** (cache, 21 components, all pinned `3.1189.0..20`):

| comp | type | what |
|---|---|---|
| 1 | layer | onLoad `8420(1189:0, 1189:1, -1, -1, "", 23001, 1006)` - the same dialogue-box hook 1186:1 carries (1006 = the "Dialogue Box" slot) |
| 3 | text 111x55 | default "You have just been handed this item!" |
| 4 -> 6 -> **7** | model, 64x64, modelZoom 400 | the single-item model |
| 5 | sprite 12561 | the glow behind it |
| 8 | sprite (none) | the target of server-invoked script 3375; unused here |
| 10 (hidden) -> 12, 14 | models | the two-item layout |
| **16** | layer 80x20, optionMask 1 | the Continue button (children 17-19 onLoad 11645) |
| **20** | layer, optionMask 1, pauseText "Continue", onLoad `5584(1189:16, ...)` | the Continue target |

This is exactly the message box 1186's shape (1186:4 button, 1186:8 pause component with `5584(1186:4)`), which
`Native950Dialogues` already answers at 1186:8. So the item box's Continue is **1189:20** and its button 1189:16.

**How the model gets there - script 3449** (pinned `12.3449.0`). Decoded:

```
iload 0 ; push 0 ; push 77922311 (1189:7) ; 0x3c0      -> if_setobject(arg0, 0, 1189:7)
iload 1 ; push 77922311 (1189:7)          ; 0x233      -> if_setmodelzoom(arg1, 1189:7)
return
```

No client script gosubs 3449 (searched all 21,098); it takes arguments only and targets one fixed component - the
shape of a server-invoked script, like 2374 (NPC chathead) which `Native950Dialogues` already runs. Script 3375 is its
sprite sibling (`(arg0, arg1, 0, 0, 1189:8)` into CS2 op 0x55, the five-argument shape of a position setter; not used).

* **0x3c0 = if_setobject.** 947 0x3c0 -> 950 0x2f (179/179 script pairs). Registry handler 0x1401e0fe0 wraps lambda
  0x1401d1020, which calls **0x1401d0c40**: pops `num` then `obj` from the int stack (0x1401d0c92..0x1401d0cba); obj -1
  clears (vtable +0xb8 with -1, 0x1401d0e0b); otherwise looks the obj type up and stores obj (vtable +0xb8), num (+0xc8),
  copies the obj's 2D view angles (+0x2d8/+0x2da/+0x2dc) and zoom: `+0x1ac = zoom2d(+0x2d6) * 32 / width`
  (0x1401d0f36..0x1401d0f68, width = +0x1b0 if positive else +0x5c). The obj decoder writes opcode 4 (zoom2d) to
  +0x2d6 (0x14036ec29) and opcode 5 to +0x2d8 (0x14036ec5a), so these are the item's inventory-view fields.
* **0x233 = set model zoom.** 947 0x233 -> 950 0x63 (38/38). Handler 0x1401e3920 -> lambda 0x1401d2bd0: requires a model
  component (type check `cmp al,4`), pops one int into **+0x1ac** - the field if_setobject just computed.

So `RUNCLIENTSCRIPT 3449(itemId, zoom)` puts the item's model on 1189:7 at `zoom`. **Default zoom** =
`zoom2d * 32 / 64` (`defaultItemZoom`): the value if_setobject computes for this 64-wide IF3 component, i.e. the
client's own presentation before 3449 overrides it. *Inference:* that +0x1b0/+0x5c are "object width"/"component width"
(the classic RS2 rule); an explicit zoom overload exists if a live check disagrees.

**Written by** `Native950Dialogues.item(itemId, zoom, continue, text)` (new; the raw `open(int)` bridge still refuses 1189,
so the legacy `sendItemDialogue` path does not change): IF_OPENSUB(1477:750, 1189), IF_SETHIDE(1477:747, false), script
1364, IF_SETTEXT(1189:3), RUNCLIENTSCRIPT 3449, IF_SETHIDE(1189:16/20). `refusal()` answers 1189 at component 20.
Quest API: `Native950QuestScript.item(id, text)` step, `Native950QuestPresentation.itemDialogue(player, id, text)`;
`Native950QuestTestFixture.cont()` answers 1189:20.

**Not derived (still refused):** the IF_SETOBJECT/IF_SETMODEL/IF_SETNPCHEAD/IF_SETANIM *server packets*. The 919
shape search gave no candidate above 0.26 for any of them, and the item box does not need one.

## 3. HINT_ARROW - opcode 98, size 14 (priority 2)

Parser **0x1400fa0a0** (dispatch 0x140108280). Field walk, cursor followed:

| bytes | read | meaning |
|---|---|---|
| b0 | u8 @0x1400fa0d0 | `type = b0 & 0x1f`, `slot = b0 >> 5` (0..7). The slot's two arrow objects ([client+0x198f0]+0x10/+0x50 + slot*8) are released first (0x1400fa0e9..0x1400fa13d) |
| - | | **type 0: return** (0x1400fa13f) - the clear |
| b1 | u8 @0x1400fa1a0 | arrow sprite index; must be below the frame count of a lazily loaded client sprite resource (0x14030fe80, `cmp r13d,[rdx+8]`), else the arrow is dropped |
| **type 1 (NPC) / 10 (player)** | | 0x1400fa1d3 / 0x1400fa1dc |
| b2..b3 | BE u16 @0x1400fa315 | target index -> record +0x10 |
| b4..b5 | BE u16 @0x1400fa331 | -> record +0x14 (not otherwise derived; legacy 910 wrote 2500, "how often the arrow flashes") |
| b6..b9 | skipped (0x1400fa345 `lea r8,[rdx+4]`) | |
| **type 2..6 (tile)** | | 2 centre (+0x100,+0x100), 3 west (0,+0x100), 4 east (+0x200,+0x100), 5 south (+0x100,0), 6 north (+0x100,+0x200) fine offsets (0x1400fa1fa..0x1400fa247) |
| b2 | u8 @0x1400fa20b | plane |
| b3..b4 | BE u16 @0x1400fa25a | x tile -> `x << 9` + offset |
| b5..b6 | BE u16 @0x1400fa27b | y tile -> `y << 9` + offset |
| b7 | u8 @0x1400fa29d | height `<< 3` |
| b8..b9 | BE u16 @0x1400fa2d6 | -> record +0x28 (legacy: minimap range, -1 = infinite) |
| **all** b10..b13 | int @0x1400fa351, byte-swapped to **BE** | model (-1 none) -> record +0xc |

Stored as a 0x2c-byte record at `[client+0x198f0] + 0x90 + slot*0x2c` (0x1400fa38d..0x1400fa3e9). Total 14 = the
descriptor. The **919** parser for its HINT_ARROW (op 124, size 14, 0x1400f3f30) has the same skeleton: `b0>>5`/`&0x1f`,
the sprite-count check, `cmp 1 / cmp 0xa / 2..6`, the same five tile offsets, a BE int. The **910** encoder
(`PacketDispatcher.sendHintIcon`) writes exactly this layout (14 bytes, `targetType & 0x1f | index << 5`, arrowType,
short index + short 2500 + skip 4 / plane, x, y, height, short -1, int model). Three independent lines agree.

Writer choices: sprite 0 (always below a non-empty frame count), model -1, quest slot 0, legacy 2500 / 0xFFFF in the two
under-derived u16s (same packet, same field position as the 910 server used).

## 4. Sounds, jingles, music (priority 3)

**VORBIS_SOUND - opcode 54 (and 19), size 10.** Both descriptors bind the one parser **0x14010ac20**:
b0..b3 int with the LE-host byte swap (0x14010ac5b..0x14010ac7b) = **BE int id**; b4 u8 loops (edi); b5..b6 BE u16 delay;
b7 u8 volume; b8..b9 BE u16 rate - into 0x1403e8e00 -> core player **0x1403e90e0** (channel constant 6). Total 10.
In 919 SYNTH_SOUND and VORBIS_SOUND also share one parser (0x140104970), matching 950 54/19 at 0.711. The 910 encoder
wrote `short id, byte 1, short delay, byte volume, short 256` - the same order with the id widened to an int, the
widening this revision applies to ids elsewhere. The client's own CS2 sound command (950 op 0x224 / 947 0x5e9, handler
0x140094d60) calls the same 0x1403e8e00 with five arguments `(id, 1, 0, volume, rate)`, e.g. `(6185, 1, 0, 100, 350)` in
script 943.

**VORBIS_SPEECH_SOUND - opcode 44, size 8.** Parser **0x1400f0580**: BE int id, u8 loops, BE u16 delay, u8 volume ->
0x1403e90e0 (channel constant 8). 919 VORBIS_SPEECH_SOUND (0.631); legacy `sendVorbisSpeachSound` (id widened).

**Sound ids.** Index 14 is dense (60,065 archives), so "is an archive" (what `sound()`/`voice()` check) is a range check,
not identity. Meaning comes from evidence: the RS3 wiki's Bucket `sound_id` has **3,347** rows (`File:<name>.ogg` ->
id), all present in index 14; most are voice lines. The acceptance's sample `File:RARGH!.ogg` = 2986 is pinned
(`sound.2986`).

**Jingles.** Already verified route: `Native950PacketDispatcher.sendNative950Jingle` (MUSIC 107, index-40 archive).
The wiki "Jingles" page, section "Quest jingles", links 127 `File:` pages; each carries
`{{Non-free music track|type=jingle|unlisted|id=N}}`. All 127 archives exist in index 40 and are pinned
(`jingle.<id>`, raw container hash as `Native950LevelUp`/`Native950QuestR6Pins`); table
`resources/native950/quest-jingles-950.tsv`. **Quest Complete 1 = 8695, Quest Complete 2 = 13892, Quest Complete 3 = 21096**
(the R6 pin). This closes the "id per difficulty" half of ROUTERS P2 item 20; *which* jingle a difficulty plays is still
only "usually/sometimes" on the wiki, so `Native950QuestR6Pins.playCompletionJingle` is unchanged.

**Music unlock.** `unlockMusic(player, name)`: enum 1345 (names) / 1351 (archives), pinned with the same hashes
`Native950RegionMusicCatalog` uses (`17.5.65`, `17.5.71`); the acceptance proves the name resolves to the same track id
the region catalogue plays in Lumbridge.

## 5. Camera (priority 4)

The camera lives in the scene object `[client+0x19898]` - the same object whose +0x698/+0x69c scene base
UPDATE_ZONE_PARTIAL_FOLLOWS (0x140141040) reads, so local camera tiles use the zone writers' origin
`((chunk - 16) << 3)`. `handlers919`-style scan of all 221 parsers for `+0x19898` gives the camera family:
6, 18, 27, 52, 53, 56, 72, 90, 106, 110, 221 (plus the zone/scene loaders 2, 5, 49, 51, 63, 96, 209).

| 950 | 919 counterpart | call | notes |
|---|---|---|---|
| 6 (1 B) | CAM2_ENABLE (0.923) | 0x14011ada0(bool b0==1) | not shipped |
| **72 (0 B)** | CAM_RESET (0.706) | 0x14011ada0(player setting byte `[[client+0x18d68]+0x240]+0xd8`) | shipped |
| 106 (0 B) | CAM_SMOOTHRESET (0.850) | 0x14011af20 | identified, not shipped |
| **90 (6 B)** | CAM_MOVETO | **0x14011aa30** | shipped |
| **52 (6 B)** | CAM_LOOKAT | **0x14011abf0** | shipped |
| 56 (4 B) | CAM_FORCEANGLE (func shape 0.51) | 0x14011a910(two LE u16) | not shipped |
| 53 (4 B) | CAM_REMOVEROOF | writes +0x678/+0x67c from a packed tile hash | not shipped |
| 27 (6 B) | CAM_SHAKE | controller [scene+0x2a0] vtable +0x60 | **not verified** (below) |
| 18 (-2) | CAMERA_UPDATE (0.565) | 0x14034db20 | not shipped |

**Which of 90/52 is move-to.** The 919 functions are ordered forceangle 0x140036940 < moveto 0x140036a90 < lookat
0x140036c30 < reset 0x140036dd0 < smoothreset 0x140036f40; the 950 ones 0x14011a910 < 0x14011aa30 < 0x14011abf0 <
0x14011ada0 < 0x14011af20 (function-shape scores forceangle 0.51, reset 0.72, smoothreset 0.85). The decisive test is
the controller slots: 919 moveto sets vtable +0x20 and re-syncs +0x28 with 100 in mode 6, lookat the reverse; 950
0x14011aa30 sets +0x28 and re-syncs +0x30 (0x14011abc0), 0x14011abf0 sets +0x30 and re-syncs +0x28 (0x14011ad79) - one
inserted virtual, same pairing - and both the 919 move-to parser and 950 op 90 pass the extra argument `[rsp+0x30]=1`,
which only the move-to function reads: 919 0x140036a90 and 950 0x14011aa30 take a 7th argument (`movzx eax, byte
[rsp+0xb0]` at 919 0x140036b72 / 950 0x14011ab38, forwarded to the +0x20 / +0x28 call) while 919 0x140036c30 and 950
0x14011abf0 hard-code 1 there (950: `mov byte [rsp+0x30], 1` at 0x14011ad01 before the +0x30 call). The 919 op 7
parser 0x1401054d0 sets `[rsp+0x30]=1` at 0x1401055ae and calls 0x140036a90 at 0x1401055fa; op 62 (0x140105640) calls
0x140036c30 at 0x140105775. **The instruction-shape scores are no evidence
for this pair - they point the other way:** `handlers919.py CAM_MOVETO CAM_LOOKAT` ranks 950 op **52** first for 919
CAM_MOVETO (0.205; op 90 scores 0.164, outside its top four) and ranks 90 and 52 level for CAM_LOOKAT (0.183 each).
The 90 = move-to / 52 = look-at assignment rests only on the 7th-argument and vtable-slot pairing above plus the 919
name table (which names 919 op 7 CAM_MOVETO and op 62 CAM_LOOKAT).

**CAM_MOVETO, opcode 90** (0x140109fd0): b0,b1 -> `z = ((b0<<8) | (b1-128 & 0xff)) * 4` (0x14010a07f..0x14010a096);
b2 -> local **y** (+0x69c); b3 -> local **x** (+0x698); b4 -> `(b4+128)&0xff` = 6th argument; b5 -> `(128-b5)&0xff` =
5th argument; call 0x14011aa30(scene, x<<9|+0x100, y<<9|+0x100, z, a5, a6, 1). 0x14011aa30 adds the ground height at
the tile (0x14011b480) to z and returns false when the tile is not in the scene.

**CAM_LOOKAT, opcode 52** (0x140109e80): b0..b1 BE u16 `z/4`; b2 -> local x `(128-b2)&0xff`; b3 -> local y
`(b3+128)&0xff`; b4 -> 6th argument `(-b4)&0xff`; b5 -> 5th argument plain; call 0x14011abf0.

**The two speed arguments.** Slot 5 = speed, slot 6 = acceleration: in mode 6 the client itself re-aims the other half of
the camera with **100** in slot 6 (0x14011aba6, 0x14011ad5f), the RS2 "acceleration >= 100 jumps" rule; the legacy
content's `(speed 4..12, 0)` pairs map to (speed, acceleration). The slot positions are proven; "100 = jump" is the
convention the literal corroborates, not a traced behaviour.

**CAM_SHAKE (27) is not shipped.** 0x140109cf0 reads b0 `-b`, b1 `+128`, b2 `128-b`, b3 `-b`, b4..b5 LE u16 and calls
`[scene+0x2a0]` vtable +0x60 (919: +0x58 on +0x2b8) with (b0, b3, b2, u16, b1). Which argument is the axis, amplitude,
frequency or duration was not derived (the controller's shake method sits behind an embedded vtable whose class was not
recovered), and a legacy `(3, 25, 50, 25, 50)` call cannot be mapped onto those slots without it.

## 6. Tile spot animation and loc animation (priority 5)

**MAP_ANIM, opcode 14, size 11** (0x140114d40, the round-2 "opcode 14 lead"): b0 -> `x = (b0>>4)&7 + zoneX`
(global 0x140C6E904), `y = b0&7 + zoneY` (0x140C6E908); b1..b2 BE u16 spotanim, **0xFFFF -> -1** (0x140114daf) -> remove
0x140128800 at the tile, else add 0x1401280b0; b3..b4 BE **signed** i16 height added to the ground height (0x140114f97);
b5..b6 BE u16 = 15-bit delay + flag bit 15; b7 u8 angle (scaled float); b8..b10 skipped (`lea rax,[rcx+3]`). Total 11.
919 MAP_ANIM (op 23, 0x140030fd0) has the same field set. **Id space**: the add sink builds the effect through
**0x1403bad30**, the constructor the verified entity spotanim path also reaches (mask 0x4000000 -> 0x140128720 ->
0x1401284b0 -> 0x140127e80 -> 0x140139520 -> 0x1403bad30 at 0x1401396d3), so a tile graphic id is a spotanim id and
`Native950PlayerEffects.isVerifiedGraphic` (the 910/950 identity table) is the right gate. The acceptance uses 86 and
refuses 9000 (not in the table).

**LOC_ANIM, opcode 75, size 7** (0x140114450): b0 `-b` -> shape `(v>>2)&0x1f`, rotation `v&3`, bit 7 = extended
transform (left clear); b1..b4 -> `b3<<24 | b4<<16 | b1<<8 | b2` = sequence id -> loc-op record **+0x60**; b5 `-b` ->
record +0x64; b6 `-b` -> offset byte `(x<<4)|y` + zone globals. Total 7. The record type is the one LOC_ADD_CHANGE (11)
and LOC_DEL (26) queue (vtables 0x140B5C028/0x140B5E500, queue 0x14011e5a0 on [client+0x19908]); both of those write
**-1 to +0x60** (0x1401132b1, 0x1401140e5) - "no animation" - and LOC_ADD_CHANGE writes the loc id to +0x4c, which 75
writes -1 ("keep the loc"). 919 LOC_ANIM (op 19, 7 B, 0x1400307f0) reads the same field set (shape byte with >>2/&3/>>7,
a 4-byte id, an extra byte to +0x64, an offset byte). The legacy 910 `sendObjectAnimation` is the tile-hash variant
(LOC_ANIM_SPECIFIC, 10 B) - not used. The acceptance animates a real map loc (Crow 89477 at 3245,3199) with the
sequence its own definition carries (23469); the Cauldron 692 / sequence 479 pair is pinned as the documented example.

**NPC ForceMovement**: the NPC mask writer exists (`Native950NpcMasks.Update.forceMovement`, bit 14, derived in
round 2) but no engine adapter sets it from `NPC.setNextForceMovement`, and adding one touches the shared entity-mask
pipeline - not cheap; NOT VERIFIED for quests.

## 7. Other quest needs checked (priority 6) - all NOT VERIFIED

* **Fade to black / fade in.** Interfaces **120** and **170** exist; component 0 is a model with onLoad **732** / **733**,
  which pick fade animation 1377/2114/2116 (120) or 1378/2115/2117 (170) by varbit 16230 and `if_setanim` it on 120:0 /
  170:0. The legacy 910 mount (window component 36) does not exist in 950's root 1477; enum 7716 (the root's slot table,
  dumped with each struct's param 3493 name and 3503/3505 mounts) has no fade slot. The root-level full-size layers it
  does not name (1477:27, 882, 903, 909, 911, 921, 922, 923) carry no fade evidence; where scripts reveal one it is
  something else (909: the skill tooltips of scripts 547/548/3349). Mount point not derived.
* **Minimap flag / minimap toggle.** 919 SET_MAP_FLAG (size 10) best-matches 950 op 110 (0.237) - a 10-byte packet of
  scene-relative coordinates and an int that calls an interface-manager routine (0x1400ceaf0) - not a classic flag;
  op 221 (1 B) writes scene +0x6b0. Leads only; the 910 `sendMinimapFlag`/`sendMiniMapStatus`/`sendBlackOut` stay NO-OP.
* **Speech stop** (op 76, 0 B, 919 VORBIS_SPEECH_STOP 0.900) and **area sound** (op 164, 10 B, zone family, 919
  SOUND_AREA 0.618, calls 0x1403e90e0 at 0x1401153b3): identified, not shipped.

## 8. What changed in the tree

* `Native950Protocol.ServerPacket`: HINT_ARROW(98,14), CAM_MOVETO(90,6), CAM_LOOKAT(52,6), CAM_RESET(72,0),
  MAP_ANIM(14,11), LOC_ANIM(75,7), VORBIS_SOUND(54,10), VORBIS_SPEECH_SOUND(44,8) - appended; none collides
  (`Native950VarWireTest`), none is in its forbidden list, sizes equal the extracted 950 table.
* `Native950QuestPresentation` (new): builders + player API; 155 pins in three groups (§12): `verifyItemBoxBindings()`
  (1189 + 3449, 22), `verifyAudioBindings()` (127 jingles + enums 1345/1351, 129), the acceptance samples (4);
  `verifyCacheBindings()` checks all three.
* `Native950Dialogues`: `item(...)` (verifies only the item-box group) and `ITEM_BOX`; `open()`'s body moved into a private `mount()` unchanged;
  `refusal()` target for 1189 is 20. `supports()` unchanged.
* `Native950QuestScript`: `item(id, text)` step; `run()` accepts 1189:20 for it.
* `Native950QuestTestFixture.cont()`: answers 1189:20.
* `resources/native950/quest-presentation-950.properties` (155 pins), `quest-jingles-950.tsv` (127 rows).
* Tools: `tools/quests100/protocol/{handlers919.py, handlers919-vs-950.{txt,json}, cs2_all.py, QuestPresentationPinProbe.java}`.

## 9. Acceptance

`Native950QuestPresentationAcceptance` (`q_run protocol com.rs.game.player.client.Native950QuestPresentationAcceptance`):

```
PASS quest presentation: 38158 checks, 6 encrypted inputs; 155 cache pins in 3 groups (item box 22 / audio 129 /
samples 4; a tampered jingle pin fails only the audio group, a tampered 1189 pin only the item box; opening the item box
hashed only its own group); HINT_ARROW/CAM_MOVETO/CAM_LOOKAT/CAM_RESET/MAP_ANIM/LOC_ANIM/VORBIS_SOUND/VORBIS_SPEECH_SOUND
decoded by the 950 parser arithmetic (literal vectors + 2,000 random round trips each); item box 1189 reached from a
quest script and answered only by 1189:20 (wrong component, stale-after-walk and replay refused); hint arrow on an NPC
in view / on a second player at the index this client's PLAYER_INFO added it at (index 5 @3241,3205) / tile / clear,
camera, tile graphic 86, loc animation (Crow 89477 @3245,3199 seq 23469), sound, voice, pinned jingle and music unlock
read back from decrypted frames; graphic 9000 and a non-sequence refused with no viewer in range too; 910
camera/hint/sound/graphic senders still silent
```

* Part 1: each packet's bytes are decoded by an independent transcription of the 950 parser arithmetic (not the encoder
  inverted), against hand-worked literal vectors (e.g. CAM_MOVETO(52,60,5000,4,0) = `04623c34807c`, LOC_ANIM(3,5,10,1,479) =
  `d701df000000cb`) and 2,000 random round trips each; out-of-range input is refused.
* Part 2: one native player on the real ISAAC transport and router. A `Native950QuestScript` line, then its `item(952,...)`
  step, reached by an encrypted Continue: IF_OPENSUB 1189 in 1477:750, IF_SETTEXT 1189:3, RUNCLIENTSCRIPT 3449(952,
  zoom), 1189:16/20 shown; 1189:15 and 1184:15 refused; 1189:20 runs the next step; a replay and a stale answer after
  walking away are refused; `open(1189)` still throws. Father Aereck placed and synchronised, then `hintArrow` carries the
  index the NPC view gave this client; a second native player (world index 5) admitted into the viewer's PLAYER_INFO by
  the live encoder on the same encrypted channel, the decrypted frame walked pass by pass, and `hintArrow(player, other)`
  carries exactly the index that frame added it at; tile arrow and clear; camera move/look/reset with the scene-origin
  local tiles and a refused out-of-scene tile; zone + MAP_ANIM for graphic 86, 9000 refused (also with nobody in
  range); zone + LOC_ANIM on a real map loc, a non-sequence refused (also with nobody in range); sound,
  voice, Quest Complete 1 on the MUSIC route, an unpinned jingle refused, a music unlock by name with its message.
* Part 3: `sendCameraShake/StopCameraShake/CameraLook/CameraPos/ResetCamera/HintIcon/VorbisSound/MusicEffect/
  MiniMapStatus/BlackOut` on the native dispatcher still produce **zero** frames.

Gates (full compile `q_compile_full protocol` OK, classes `out/protocol-full`):

* `gate.sh junit`: **OK (2678 tests)**, 275 suites - identical to the master baseline (`out/gate-baseline/junit.log`),
  including `Native950VarWireTest` (no duplicate or forbidden opcode, sizes equal the extracted 950 table).
* `gate.sh accept` over the 33 acceptances that touch dialogues or the quest fixture: 27 PASS, including this one and
  Cook's Assistant, Druidic Ritual, Ernest the Chicken, Gertrude's Cat, Goblin Diplomacy, Restless Ghost, Sheep Shearer,
  Vampyre Slayer, Witch's Potion, DialogueFix, Transcripts, Tutorial. The 6 reported failures are **identical to the
  master baseline** logs: DeathLedger ("A full feature checkpoint was charged..."), DialogueRoutes ("A distant Exchange
  did not open the item-sets page..."), QuestPipeline ("every registered quest is covered..."), Reach ("Collect on the
  booth..."), and GrandExchangeBanker / Grouping, which print "GE banker PASS" / "Grouping PASS" not at the start of a
  line and so are counted as failures by the gate script at baseline too. No regression.
* After the verification fixes (§12), the **full** gate was run (label `protocol-fix`, `out/gate-protocol-fix/`): junit
  **OK (2678 tests)**, 275 suites, as the baseline; `gate.sh accept --all` **175 of 198 PASS**. The 23 failures are the
  23 the master baseline (`out/gate-baseline/`) fails, each with the same first failure line (AbilityBar, ActivityTracker,
  Adrenaline, Beasts, DeathLedger, DialogueRoutes, FamiliarCombat, FarmingRouting, the six GrandExchange* and Grouping
  counted as failures by the gate's line-start rule, LifeSigns, Navigation, OffensiveAbilities, ProductionThirdPass,
  QuestPipeline, Reach, SessionAdmission, SystemsUi); the only difference from the baseline is this branch's new
  QuestPresentation acceptance, which passes. No regression.

## 10. Reproduce

```
python tools/dis950.py func 0x1400fa0a0 --max 400      # HINT_ARROW
python tools/dis950.py func 0x140109fd0                # CAM_MOVETO     (0x140109e80 CAM_LOOKAT, 0x14010a1d0 CAM_RESET)
python tools/dis950.py func 0x14011aa30                # move-to camera function (0x14011abf0 look-at)
python tools/dis950.py func 0x140114d40 --max 300      # MAP_ANIM       (0x140114450 LOC_ANIM)
python tools/dis950.py func 0x14010ac20                # VORBIS_SOUND   (0x1400f0580 speech)
python tools/dis950.py func 0x1401d0c40 --max 600      # CS2 if_setobject body; 0x1401d2bd0 model zoom
python tools/quests100/protocol/handlers919.py HINT_ARROW CAM_MOVETO ...      # 919 leads
python tools/quests100/protocol/client_diff950.py      # original vs deployed client: every differing run by section/VA
python tools/quests100/protocol/cs2_all.py build <pkl>; ... refs <pkl> 77922311; ... show 3449
q_probe protocol tools/quests100/protocol/QuestPresentationPinProbe.java QuestPresentationPinProbe pins \
    resources/native950/quest-jingles-950.tsv resources/native950/quest-presentation-950.properties
```

## 11. Open

* Live rendering of every shipped primitive (the notes list what to look at). The item box default zoom is the one
  inference that a live look settles.
* CAM_SHAKE argument meanings; the fade mount; NPC force-movement adapter; the IF_SET* model packets.

## 12. Verification fixes (adversarial review, 23 Sep 2026)

Four minor findings; each was reproduced before it was fixed, and each fix has a check that fails without it.

| # | Finding | Reproduced | Outcome |
|---|---|---|---|
| 1 | The report did not say its own shape matcher ranks the CAM_MOVETO/CAM_LOOKAT pair the other way round | Yes: `python tools/quests100/protocol/handlers919.py CAM_MOVETO CAM_LOOKAT` ranks 950 op **52** first for 919 CAM_MOVETO (0.205; op 90 scores 0.164, rank 8 of 221 unfiltered) and 90/52 level for CAM_LOOKAT (0.183 each) | **Fixed (report).** §5 now says the shape scores are inverted and are not evidence; the 90 = move-to assignment rests only on the 7th-argument and vtable-slot pairing plus the 919 name table. The pairing was re-checked by disassembly on both sides: 919 op 7 parser 0x1401054d0 sets `[rsp+0x30]=1` (0x1401055ae) and calls 0x140036a90 (0x1401055fa), which reads the byte at `[rsp+0xb0]` (0x140036b72) into its +0x20 call; op 62 calls 0x140036c30 (0x140105775). 950 0x14011aa30 reads `[rsp+0xb0]` (0x14011ab38) into +0x28; 0x14011abf0 writes a literal 1 (0x14011ad01) before +0x30. §0 row 4a points to it. No code change. |
| 2 | The broadcast `tileGraphic(tile, g)` / `locAnim(loc, seq)` skipped id validation when nobody saw the tile | Yes: with zero viewers graphic 9000 returned 0. Negative control: with the new checks removed, the acceptance fails `accepted unverified graphic 9000 with no viewer in range` | **Fixed.** `requireGraphic`/`requireSequence` run at the top of both broadcast methods (and before the null check in per-viewer `locAnim`). Acceptance `world()`: on a tile 400 tiles outside the scene, graphic 86 reaches 0 viewers, 9000 is refused, the loc's own sequence reaches 0 viewers, 999,999 is refused (also with a null loc), and no frame is written. |
| 3 | The item box depended on all 155 pins, including 127 unrelated jingle archives | Yes: `Native950Dialogues.item` called `verifyCacheBindings()`. Negative control: restoring that call fails `opening the item box hashed its own 22 pins and none of the jingle, music or sample pins` | **Fixed.** `Native950QuestPresentation.PinGroup`: ITEM_BOX (3.1189.0..20 + 12.3449.0 = 22) verified by `verifyItemBoxBindings()`, which is all `item()` calls; AUDIO (127 `jingle.*` + 17.5.65/17.5.71 = 129) by `verifyAudioBindings()`, called by `jingle`, `jingles`, `jingleName`, `trackId`, `unlockMusic`; SAMPLES (sound.2986, 19.3.184, 16.2.180, 20.3.95 = 4) only by `verifyCacheBindings()`, which checks all three for the acceptance. The pin file is unchanged. Acceptance `pinGroups()`: group sizes, every pin in exactly one group, ITEM_BOX is exactly 1189's 21 components + 3449, every group matches the cache, a tampered `jingle.8695` fails only AUDIO, a tampered `3.1189.7` only ITEM_BOX, a tampered `20.3.95` only SAMPLES; routed: no group is verified before the item box opens and only ITEM_BOX after it. |
| 4a | Player hint arrow marked SHIPPED but only round-tripped at byte level | Yes: `hintArrows()` routed NPC, tile and clear only | **Fixed (routed check added).** `playerArrow()`: a second native player at world index 5 (not adjacent to the viewer's 1, so its add follows a skip run) is admitted into the viewer's PLAYER_INFO by the live encoder `Native950EntityFrames` on the fixture's encrypted channel. The decrypted frame is walked by an independent pass decoder (`admittedPlayers`: pass 1 local forms, pass 4 external skip runs and type-0 adds, as the GPI reader 0x140125b10 walks an admission frame) and adds exactly index 5, with the 6-bit x/y of 3241,3205 and its mask bit; the player-interaction gate agrees; `hintArrow(viewer, other)` then sends type 10 with index 5, and the clear follows. What the client does with a type-10 index (its player-array lookup) is still the 919/910 inference, the same standing the NPC arrow has. |
| 4b | §1's diff ranges were wrong | Yes, with one correction: the extra byte at 0x140000228 is **not** the PE checksum (file offset 0x170, 0xd422ac in both binaries) but the `.text` section header's VirtualSize, 0x7f3c40 -> 0x7f3cc6, grown to cover the patch code appended at 0x1407f4c40; `.rdata` runs to 0x140b7612f | **Fixed (report).** §1 gives 1 header + 102 `.text` + 1,200 `.rdata` = 1,303 bytes with every run. New `tools/quests100/protocol/client_diff950.py` prints them. Every address this report cites was re-checked against the corrected ranges: none falls inside (only the range bounds themselves matched). The conclusion stands. |

Acceptance after the fixes: **PASS, 38,158 checks** (was 38,119), 6 encrypted inputs.

Gates after the fixes (full compile `q_compile_full protocol` OK into `out/protocol-full`; label `protocol-fix`): junit
**OK (2678 tests)**, 275 suites, identical to `out/gate-baseline/junit.log`; `gate.sh accept --all` **175/198 PASS**, the 23
failures identical to the baseline (same classes, same first failure line), the new QuestPresentation acceptance the only
difference. Line endings: every file touched keeps its convention (byte-exact check; `Native950Protocol.java` stays CRLF,
the rest LF) - see the open note on `q_check_eol` below.

*Tooling note (not a code finding):* `q_check_eol` cannot tell LF from CRLF when run through this agent's Git Bash - a
3-line LF probe and a 3-line CRLF probe both give `grep -c $'\r$'` = 3 inside `$(...)` and 0 outside - so it can flag
nothing on a pre-existing file and it false-flags a new file that has uncommitted edits (it did so here, "LF->CRLF", for
the two new Java files that are LF). The EOL proof for this branch is a byte count with Python instead.
