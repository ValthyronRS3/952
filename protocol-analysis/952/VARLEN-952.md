# 952 variable-length server packets: findings

Method: focused diff of the 950 and 952 parsers (addresses and large game-state offsets ignored), plus
emulation with structured payloads where the code changed.

| Packet | 950 -> 952 opcode | Result |
|---|---|---|
| RUNCLIENTSCRIPT | 35 -> 26 | unchanged (only an internal logging id differs; type loop identical) |
| IF_SETTEXT | 115 -> 43 | CHANGED: component hash is now little-endian (950 big-endian); text unchanged |
| CLIENT_SETVARCSTR_SMALL | 30 -> 25 | CHANGED: id is plain big-endian (950: BE with +128 on low byte); then string |
| CLIENT_SETVARCSTR_LARGE | 81 -> 105 | CHANGED: id first, little-endian with +128 on low byte, then string (950: string, then plain LE id) |
| MESSAGE_GAME | 33 -> 24 | unchanged |
| UPDATE_INV_FULL | 9 -> 97 | unchanged wire layout (emulated, identical fields) |
| UPDATE_INV_PARTIAL | 50 -> 30 | unchanged wire layout (emulated, identical fields) |
| WORLDLIST_FETCH_REPLY | 129 -> 131 | unchanged |
| MESSAGE_PUBLIC | 89 -> 64 | unchanged |
| PLAYER_OPTION | 99 -> 17 | unchanged |
| UPDATE_FRIENDLIST / IGNORELIST | 3 -> 27 / 10 -> 69 | unchanged |
| MESSAGE_PRIVATE / _ECHO | 78 -> 37 / 15 -> 101 | unchanged |
| UPDATE_FRIENDS_CHAT, MESSAGE_FRIENDS_CHAT | 29 -> 62, 60 -> 93 | unchanged |
| CLANCHANNEL_FULL, CLANSETTINGS_FULL, MESSAGE_CLANCHANNEL | 64 -> 88, 66 -> 39, 22 -> 57 | unchanged |
| PLAYER_GROUP_FULL, PLAYER_GROUP_MEMBER_VARS | 210 -> 177, 140 -> 219 | unchanged |
| TELEMETRY_GRID_FULL / VALUES | 185 -> 209 / 130 -> 225 | unchanged |
| PLAYER_APPEARANCE_PREVIEW | 163 -> 201 | unchanged |
| ENVIRONMENT_OVERRIDE | 209 -> 173 | unchanged |
| REBUILD_NORMAL | 63 -> 66 | CHANGED header (see below); initial player block still to check |
| PLAYER_INFO | 36 -> 85 | packet parser unchanged; decoders: 4 of 5 identical, NPC-side check pending |
| NPC_INFO | 80 -> 109 | CHANGED: bit-field read order in the NPC update routine differs (same widths) |
| LOC_ADD_CHANGE, REBUILD_REGION, HOUSING_PREVIEW_LOC | 11 -> 19, 5 -> 33, 135 -> 206 | changed code, to decode |

REBUILD_NORMAL 18-byte header, 950 -> 952:
- npcBits: b3 (+128) -> b0 (neg)
- chunkY: b0..b1 BE, +128 low -> b3..b4 LE plain (b4 high)
- chunkX: b6..b7 BE plain -> b5..b6 BE, +128 low
- mapSize (=5): b2 -> b7
- unused: b4..b5 -> b1..b2
- areaType b8..b9 and hashes b10..b17: same positions

## NPC_INFO addition record (decoded)

950: index16, dy[npcBits], immediate1, facing3, type16, plane2, mask1, dx[npcBits]
952: index16, dy[npcBits], type16, immediate1, dx[npcBits], facing3, mask1, plane2
(roles identified from each value's destination: same stack slots, the type's virtual call, the
facing's x pi/4 conversion, the mask flag's ==1 test.) Retained-NPC reader 0x14011f8b0 -> 0x1403f5400 and
per-NPC selector reader 0x14011fb90 -> 0x1403f56e0 are identical.

## PLAYER_INFO

Dispatcher 0x140143660 -> 0x140422f70. Local-player movement reader 0x140125b10 -> 0x140406ff0 identical;
initial-scene reader 0x140125570 -> 0x140406a00 reads 30 then 20 bits as before (register changes only);
0x140125160/0x140125200 -> 0x1404065f0/0x140406690 identical.

Mask reader 0x14012c900 -> 0x14040eec0 (header helper 0x14012c880 -> 0x14040ee40): CHANGED. 952 tests 20
mask bits in a different order and with different bit numbers. Block matching still in progress. Confident
so far (identical or near-identical block code): 950 0x1000 -> 952 0x20000, 950 0x10000 -> 952 0x100000.

## PLAYER_INFO update masks (952)

Header (reader 0x14012c880 -> 0x14040ee40): same structure, extension markers moved
950 0x10 / 0x8000 / 0x40000  ->  952 0x4 / 0x800 / 0x400000.

Consumption order (24 blocks each):
950: 4000000 100 100000 8 800000 80 1000 1000000 80000 40 800 400000 20 1 20000 200000 10000 2000000 8000000 200 400 2 4 2000
952: 8000000 400 40 1 20 200 8 20000 800000 40000 80 2000 80000 100 1000000 10000 8000 100000 2 4000 2000000 4000000 10 200000

Engine blocks, 950 bit -> 952 bit, layout:
| Block | 950 | 952 | Layout change |
|---|---|---|---|
| SPOTANIM_LIST | 0x4000000 | 0x8000000 | same helpers; list body BE u16 ids in both (structured check pending) |
| ANIMATION | 0x8 | 0x1 | same, except the delay byte (b14) is now negated |
| FACE_ENTITY | 0x80 | 0x8 | 950 LE u24 (b2 = type byte); 952 b0 = type/high, b1 = low, b2 = mid |
| FACE_ANGLE | 0x2 | 0x80 | 950 14-bit angle BE; 952 LE |
| FORCE_MOVEMENT | 0x1 | 0x2 | same 12 bytes; transforms b0 128- -> +128, b1 plain -> +128, b2 neg -> +128, b3 +128, b4 neg -> plain, b5 128-, b6..7 u16 BE low byte plain -> +128; direction b10..11 BE -> LE |
| HEAD_ICONS | 0x800 | 0x8000 | count byte then blob; 950 blob bytes +128, 952 plain |
| COLOUR_OVERLAY | 0x200000 | 0x10000 | two u16 fields swapped (950 b6..7 -> 952 b4..5; 950 b4..5 (+128 low) -> 952 b6..7 plain); b0..b3 pending |
| APPEARANCE | 0x20 | 0x20 | same helpers; blob layout check pending |
| HITS | 0x40 | 0x40 | likely; check pending |
| FORCE_TALK / FORCE_TALK_LOCAL | 0x400000 / 0x400 | 0x200000 / 0x200 (assignment pending) | text blocks; structured check pending |

### Player mask blocks: completed

| Block | 950 bit -> 952 bit | 952 layout vs 950 |
|---|---|---|
| HITS | 0x40 -> 0x40 | hit count +128 -> plain; hits (type, damage, delay smarts) unchanged; hitbar count -n -> 128-n; per bar: id/cycle/delay unchanged, percent1 neg -> +128, percent2 128- -> plain, size unchanged, quantity1 +128 -> 128-, quantity2 unread in both |
| APPEARANCE | 0x20 -> 0x20 | length byte +128 -> plain; body bytes no longer +128 (send raw body); body decoder identical (only struct offsets) |
| SPOTANIM_LIST | 0x4000000 -> 0x8000000 | counts plain (unchanged), removal ids BE u16 unchanged; per addition: slot 128- (same), id ushortle128 (same), packed i32 intle -> intv2-style (16-bit halves swapped: [v>>16, v>>24, v, v>>8]), rotation plain (same), offsets medium [lo,mid,hi] -> [hi,lo,mid] |
| COLOUR_OVERLAY | 0x200000 -> 0x10000 | hue plain -> 128-, saturation 128- -> neg, lightness plain -> neg, strength 128- (same), delay ushortle128 -> BE, duration BE (same) |
| FORCE_TALK | 0x400000 -> 0x200000 | text + flags byte, unchanged |
| FORCE_TALK_LOCAL | 0x400 -> 0x200 | text, unchanged |
| FACE_ANGLE | 0x2 -> 0x80 | u16 BE -> LE (script code 0 -> 1) |

Read-helper selector codes (shared by both clients; engine NpcMasks notes agree): byte 0 plain, 1 +128, 2 neg,
3 128-; u16 0 BE, 1 LE, 2 ushort128, 3 ushortle128; i32 0 BE, 1 LE, 2 intv1, 3 intv2.

## NPC_INFO update masks (952)

Mask parser 0x1401205e0 -> 0x1403f6170, header 0x140120540 -> 0x1403f60d0.
Header markers 950 0x10 / 0x2000 / 0x800000 / 0x8000000 -> 952 0x2 / 0x100 / 0x200000 / 0x20000000.
Blocks matched by emulated byte consumption + script-read signatures (and code similarity):

| Block | 950 -> 952 | Layout |
|---|---|---|
| say | 0x40 -> 0x20 | text, unchanged |
| name | 0x40000 -> 0x40000 | text, unchanged |
| transform | 0x4 -> 0x4 | smart2or4null, unchanged |
| animation | 0x8 -> 0x1 | ids unchanged; delay plain -> +128 |
| bodyModels | 0x400 -> 0x80000 | flags +128 -> neg; count 128-n and ids unchanged |
| faceCoordinate | 0x80 -> 0x8 | x u16 BE -> LE; y u16 LE -> ushortle128 |
| forceMovement | 0x4000 -> 0x8000 | bytes: b0 neg->+128, b1 neg->plain, b2 plain, b3 plain->neg, b4 neg->128-, b5 plain->neg; shorts LE,LE,LE -> LE,BE,ushort128 |
| colourTint | 0x10000000 -> 0x40000000 | hue +128 -> plain, saturation +128 -> neg, luminance plain -> neg, opacity plain (same); short1 BE (same), short2 BE -> ushortle128 |
| faceEntity | 0x2 -> 0x10 | medium [mid, high, low] -> little-endian [low, mid, high] |
| metrics | 0x80000 -> 0x10000 | count plain (same); per entry: index +128 -> neg, current intLE -> intv2, maximum medium high/low/mid -> little-endian |
| spotanims | 0x1000000 -> 0x80000000 | removal count plain + BE ids (same); add count +128 -> 128-; slot plain -> 128-; id ushort128 -> BE; packed intv2 (same); rotation 128- -> neg; offsets medium [mid,high,low] (same) |
| hits | 0x20 -> 0x80 | hit count neg -> 128-; hits unchanged; bar count plain -> +128; percent1 +128 -> plain; percent2 neg -> 128-; size, quantity1 unchanged |

Selector codes for 24-bit (medium) reads: 1 = little-endian [lo, mid, hi], 2 = [hi, lo, mid], 3 = [mid, hi, lo].
Validation: the emulator's logged 950 selector sequences reproduce the engine's documented 950 tables
(NPC spotanims 01 00 02 03 03 03 incl. the count byte, NPC metrics 01 01 02).

## Zone / object packets (952)

| Packet | 950 -> 952 opcode | 952 layout vs 950 |
|---|---|---|
| LOC_ADD_CHANGE | 11 -> 19 | offset plain -> neg; object id [id>>16, id>>24, id, id>>8] -> little-endian; info +128 -> plain; optional transform block unchanged (helper identical) |
| LOC_DEL | 26 -> 83 | [128-offset, info+128] -> [128-info, offset] |
| LOC_ANIM | 75 -> 40 | info b0 neg -> b0 +128; tile offset b6 neg -> b1 128-; second byte field b5 neg -> b2 neg; animation id b1..b4 -> b3..b6 (same byte permutation) |
| OBJ_ADD | 51 -> 123 | see remap_server_fixed.json |
| OBJ_DEL | 109 -> 125 | [128-offset, id lo, id mid, id hi] -> [offset, id mid, id hi, id lo] (layout match confirms the opcode pairing) |
| OBJ_COUNT | 70 -> 185 | unchanged: offset, id BE24, old amount BE16, new amount BE16 (layout match confirms the opcode pairing) |

Still open on the server side: UPDATE_GE_OFFER (84 -> 53), HOUSING_PREVIEW_SETUP (216 -> 204),
REBUILD_REGION (5 -> 33), HOUSING_PREVIEW_LOC (135 -> 206).
