# MAP_PROJANIM on 950 - derivation and elimination trail (stream `combat2`, 21 September 2026)

The previous pass (`reports/top50-combatdata-2026-09-20.md`, Part B.2) refused to emit a projectile
because "no verified `MAP_PROJANIM` opcode/layout anywhere in the read-only sources". That refusal
was correct for the sources it searched (`OpenNXT/src/main/kotlin`, `protocol-analysis/*.md|json`,
`Native950Protocol`, `tools/`), all of which only *restate* that the packet is unverified.

This pass attacked it as a protocol problem against the client binary itself, the same way
`IF_SETEVENTS` was resolved on 2026-09-10 (see `protocol-analysis/opcode-match-947-to-950.txt`,
"RESOLVED 2026-09-10 by direct identification"). **The opcode and the full 20-byte field walk are
now derived.** Emission is still refused, but for a different and much narrower reason: the
*graphic id*, not the packet. See "What is still refused" at the end.

Binary: `OpenNXT/data/clients/950/win64/original/rs2client.exe`,
SHA-256 `fc7492548627a4068e88a7a45ba4f0be93004adf246bb4b174b24ae588768b36`
(`Native950Protocol.ORIGINAL_CLIENT_SHA256`). Every address below is a 950 virtual address.
All work was read-only; no binary, cache or server was modified.

## 1. Why registration order and shape matching could not find it

* `protocol-analysis/server-map-review.csv` carries a `name947` for **nine** rows only
  (IF_OPENSUB, PLAYER_INFO, REBUILD_NORMAL, IF_OPENTOP, IF_SETHIDE, RUNCLIENTSCRIPT,
  WORLDLIST_FETCH_REPLY, SERVER_TICK_END, NO_TIMEOUT). The other 214 rows are anonymous.
* `AstraNXT/OpenNXT/data/prot/947/generated/native947-3/verified/verifiedNames.toml` - the table
  `tools/match950.py` scores against - has **26 named 947 packets** and **no projectile entry**.
* So there is no 947 name anchor for MAP_PROJANIM: `match950.py` cannot be pointed at it, and
  registration-order alignment has nothing to align. **Eliminated: both of the existing 947->950
  mapping routes.**
* String search over the binary is also dead: `dis950.py str projanim` -> 0 hits; `str proj` -> 6
  hits, all of them GLSL/renderer strings ("ReprojectionRT_A", "uCausticsViewProjMatrix", ...) and
  one build path. **Eliminated: symbol/string recovery.** The release build carries no packet names.

## 2. The route that worked: the zone-packet family

`Native950Protocol` already has six verified *zone* packets - `UPDATE_ZONE_PARTIAL_FOLLOWS(96)`,
`LOC_ADD_CHANGE(11)`, `LOC_DEL(26)`, `OBJ_ADD(51)`, `OBJ_DEL(109)`, `OBJ_COUNT(70)`. In this
protocol family every zone packet addresses a tile *relative to a zone base* that
`UPDATE_ZONE_PARTIAL_FOLLOWS` sets. A projectile is a zone packet, so it must read that same base.

`UPDATE_ZONE_PARTIAL_FOLLOWS` parser `0x140141040` writes exactly three globals:

| write site | next VA | rip disp | target | meaning |
|---|---|---|---|---|
| `0x14014106c mov [rip+0xb2d896], ecx` | `0x140141072` | `0xb2d896` | **`0x140C6E908`** | zoneY (`[r8+0x69c] + 8*sbyte`) |
| `0x140141095 mov [rip+0xb2d869], ecx` | `0x14014109b` | `0xb2d869` | **`0x140C6E904`** | zoneX (`[r8+0x698] + 8*(-sbyte)`) |
| `0x1401410b5 mov [rip+0xb2d845], eax` | `0x1401410bb` | `0xb2d845` | **`0x140C6E900`** | plane (`byte+0x80`) |

`tools/combat2/zone_family_scan.py` then walks the basic blocks of all **221** registered handler
`parserTarget`s in `protocol-analysis/950-native.json` and reports every parser that rip-references
one of those three globals. Result - **18 handlers**, i.e. the whole zone family, and nothing else:

```
opcode size parser      insns  zonefields
  2     3  0x140112c00   310  plane,zoneX,zoneY
 11    -1  0x1401130b0   318  plane,zoneX,zoneY   LOC_ADD_CHANGE (already verified)
 14    11  0x140114d40   170  plane,zoneX,zoneY
 26     2  0x140113f30   301  plane,zoneX,zoneY   LOC_DEL (already verified)
 49    -2  0x140140ea0    77  plane,zoneX,zoneY
 51     6  0x140140b80    74  plane,zoneX,zoneY   OBJ_ADD (already verified)
 70     8  0x140115020   100  plane,zoneX,zoneY   OBJ_COUNT (already verified)
 75     7  0x140114450   176  plane,zoneX,zoneY
 96     3  0x140141040    31  plane,zoneX,zoneY   UPDATE_ZONE_PARTIAL_FOLLOWS (already verified)
104    -1  0x1401135e0   583  plane,zoneX,zoneY
109     4  0x140140ab0    37  plane,zoneX,zoneY   OBJ_DEL (already verified)
114    20  0x140114720   173  plane,zoneX,zoneY   <- MAP_PROJANIM
144    -1  0x140115720   185  plane,zoneX,zoneY
154    21  0x140114a40   170  plane,zoneX,zoneY
164    10  0x140115190   167  plane,zoneX,zoneY
169    28  0x140115a10   210  plane,zoneX,zoneY
188    14  0x140116190   189  plane,zoneX,zoneY
196    29  0x140115db0   224  plane,zoneX,zoneY
```

That is a **12-candidate** shortlist from 223 opcodes, reached without a single assumption about
registration order. Opcode 114 is not claimed by any entry of `Native950Protocol.ServerPacket`.

## 3. Narrowing 12 to 4: the shared creator

`dis950.py xrefs 0x140127860` - the pooled "scene effect" constructor (element stride `0x1d0`,
linked into the scene's per-frame list, forwards to `0x140132610`) - has **six** callers:

```
call 1400ef0b6 -> 140127860      (not a packet handler)
call 1400efae9 -> 140127860      (not a packet handler)
call 140114a0c -> 140127860      inside 0x140114720  = opcode 114
call 140114d12 -> 140127860      inside 0x140114a40  = opcode 154
call 140115d8c -> 140127860      inside 0x140115a10  = opcode 169
call 140116165 -> 140127860      inside 0x140115db0  = opcode 196
```

So only **four** zone packets construct this object: 114, 154, 169, 196. The remaining eight
(2, 14, 49, 75, 104, 144, 164, 188) are **eliminated**: they do not build it. Opcode 14 in
particular goes to a *different* pair of sinks, `0x1401280b0` (add) and `0x140128800` (remove),
chosen by `cmp ebx, -1` on its graphic field - the classic MAP_ANIM "spot animation at a tile,
id -1 clears it" shape. Opcode 14 is therefore the tile spot-animation packet, not the projectile
(this is the packet `Native950PacketDispatcher.sendGraphics` refuses as
"entity/tile spotanim opcode unverified"; it is a lead for a later pass, not resolved here).

## 4. Opcode 114: the complete field walk

Disassembly of `0x140114720`. `rdx` is the frame object; `[rdx+0x18]` the read cursor,
`[rdx+0x10]` (`r10`) the data pointer. Every cursor advance was followed, so the byte count is
derived, not assumed - and it lands **exactly on the descriptor size 20** from
`protocol-analysis/950-server-sizes.toml`.

| bytes | width / transform | site | what the parser does with it |
|---|---|---|---|
| b0 | u8 | `0x140114757` | `(b0>>7)` kept as a flag (passed as a byte argument); `(b0>>3)&7` + zoneX; `b0&7` + zoneY |
| b1 | **s8** | `0x14011478a` | added to the source X -> destination X |
| b2 | **s8** | `0x1401147a1` | added to the source Y -> destination Y |
| b3..b5 | **BE u24** | `0x1401147bc..0x1401147d6` | `((b3<<8\|b4)<<8)\|b5`, passed through untouched |
| b6..b7 | **BE u16** | `0x1401147e2` (`rol dx,8` under the host-endian check `cmp eax,0x3020100`) | `cmp r14d,0xffff; je` at `0x140114893` -> **0xFFFF aborts the whole packet** |
| b8 | **s8** | `0x140114802` | `<<4` before the call (start height, 1/16 tile units) |
| b9 | **s8** | `0x14011480f` | `<<4` before the call (end height) |
| b10..b11 | BE u16 | `0x140114818` | passed as the 3rd argument of the creator |
| b12..b13 | BE u16 | `0x14011483a` | passed as the 4th argument of the creator |
| b14 | u8, **0xFF -> -1** | `0x140114860` (`cmp edi,0xff; cmove edi,-1`) | forwarded; `0x14013271f` turns the -1 into a float default |
| b15..b16 | BE u16 | `0x140114877` | `lea ecx,[r15*4]` - multiplied by four before the call |
| b17..b19 | 3 bytes | `0x14011488b lea rax,[r8+3]` | cursor advanced, **never read** |

`1+1+1+3+2+1+1+2+2+1+2+3 = 20`. The body then converts the source and destination tiles to fine
world coordinates in floats (`cvtdq2ps` / `addss` / `mulss` at `0x1401148a0..0x14011491a`) and calls
`0x140127860`, which allocates the effect and links it into the scene.

### Cross-check against the legacy encoder

`core/com/rs/network/packet/PacketDispatcher.sendProjectileProperNew` (the 910-era Valthyron
encoder this port inherited) writes, in order:

```
byte  ((x&7)<<3)|(y&7)      byte deltaX      byte deltaY
short lockOn                short gfxId
byte  startHeight           byte endHeight
short startTime             short endTime
byte  angle                 short slope      short 0   // "new"
```

18 bytes, and **every field lines up with the 950 walk in the same order**, with exactly two
differences: the 4th field is 3 bytes instead of 2, and the trailing filler is 3 bytes instead of 2.
Widening an id field from BE u16 to BE u24 is the documented 947->950 change for this revision
(`UPDATE_INV_FULL` "item field widened to BE u24 at 0x1400fd131", `OBJ_ADD` "item LE u24"). Twelve
fields in the right order, the right signedness, the right scaling (height x16, slope x4) and the
right total length is not a coincidence: **opcode 114, size 20, is the 950 MAP_PROJANIM.**

The name is the conventional one from the meaning, like `NO_TIMEOUT` and `UPDATE_REBOOT_TIMER`;
no symbol survives in the binary.

### Which of the two id fields is the graphic (inference, not proof)

The u24 (b3..b5) is read as a lock-on/target reference and the u16 (b6..b7) as the spot-animation
id, because:

1. Opcode 14, the tile spot-animation packet, carries its graphic as a **BE u16 whose 0xFFFF means
   -1** (`0x140114daf cmp ebx,0xffff; cmove ebx,-1`). Opcode 114's u16 has the identical sentinel.
2. Only the u16 carries an abort sentinel. "No graphic" must cancel the effect; "no lock-on" must
   not - a projectile with no lock-on still flies to the destination tile, which is why the legacy
   encoder writes `0` there rather than a sentinel.
3. Opcode 154 (size 21, the same family) carries **two** BE u24 fields and still only one u16 with a
   sentinel - consistent with two entity references and one graphic, not with two graphics.

This ordering (lock-on then graphic) is also the legacy order. It is labelled an inference because
no single instruction proves it; the byte offsets and widths above are proven.

### The other three family members (leads, not resolved)

* **154** (21 B): `b0` packs *half-tile* offsets (`b0>>4` and `b0&0xf` added to `zone*2`), `b1` is a
  flag byte whose bit 1 selects whether a later byte is multiplied by four, then s8 dX, s8 dY,
  **two** BE u24s, a BE u16, ... Reads as the entity-to-entity variant.
* **169** (28 B) starts byte-for-byte like 114 (`b0` bit 7 flag, `>>3`/`&7` offsets, s8 dX, s8 dY,
  BE u24, BE u16, ...) and then carries eight more bytes - an extended variant.
* **196** (29 B) is the fourth caller.

## 5. What is still refused, and why

* **No projectile is emitted by this stream.** `Native950PacketDispatcher.sendProjectile`,
  `sendStillProjectile`, `sendTestProjectile`, `sendStillProjectileNew` and
  `sendProjectileProperNew` stay STRICT, deliberately: the 119 `attackProjectile` ids in
  `data/npcs/combatDefs.json` are **910-era ids**. Lifting the refusal would send those ids to a 950
  client, where the same number is some other effect. That is exactly the invented-id failure the
  brief forbids, and it is worse than drawing nothing.
* The blocker is now the **graphic id**, not the packet. A creature's projectile graphic cannot be
  verified today: the 950 cache's spot-animation definitions are unnamed (unlike items/NPCs/objects,
  which `dumps/*.txt` names), the RS3 wiki does not publish graphic ids, and no NPC definition param
  found by `tools/combatdata/NpcParamDumpProbe.java` carries one. Round 2 turned that last clause
  from "none found" into a measured negative over the whole revision - see section 5a. Until one
  creature's projectile graphic can be tied to a 950 id by evidence, there is nothing legitimate to
  put in the field.
* `Native950Protocol.ServerPacket.MAP_PROJANIM(114, 20)` is added with the evidence above so the
  derivation is where the next agent will look, but **no writer exists for it**.

## 5a. The graphic id: a measured negative, not a guess (round 2 follow-up)

The remaining blocker is one number per creature. Round 2 asked the cache the question the way
param 641 was asked - by measurement over the whole revision, not by pattern-matching one creature.

`tools/combat2/ProjectileParamScan.java` walks **every** NPC definition on this cache, keeps the
**7,822** that carry an `Attack` menu option, and records every `clientScriptData` key on them -
**119 distinct parameters** - split by the definition's own combat class (param 26: melee 4,508,
ranged 1,187, magic 1,678, necromancy 34). Output: `reports/r2-combat2-projectile-param-scan.tsv`.

A parameter that really held an attack projectile would be carried by the ranged and the magic
creatures and be **absent from the melee ones**. Nothing in the table behaves that way:

* the base rate of ranged+magic among classed attackable definitions is **38.9%**, and no parameter
  with a meaningful population departs from it. The most ranged/magic-skewed parameters are 5851 and
  5853 at 68.8% - over 32 definitions, with the **constant** values 5 and 0, so they are flags, not
  ids. The largest skewed population is 2817 (335 definitions, 53.1%), whose values run 6,748 to
  17,435: more than a third are outside the graphic index entirely;
* every parameter the previous pass already identified - 14, 26, 29, 641, 643, 965, 2848-2852, 2865 -
  is carried by **more melee creatures than ranged and magic ones together**, which is what a
  parameter shared by all combatants looks like;
* there is no parameter that only ranged creatures have, and none that only magic creatures have.

The scan also closes off the temptation to validate the eleven authored 910-era `attackProjectile`
ids by resolution. `GraphicDefinitions.getGraphicDefinitions(id)` returns a non-null object for
**every** id below the index size (9,264) - the `resolvesToGraphic` column equals `inGraphicRange`
on all 119 parameters. The graphic index therefore carries **no validity signal at all**: a stale
910 id landing "on a valid definition" is not evidence of anything, which is exactly the
animation-family trap the brief forbids.

**Where the next attempt should start.** Not in the NPC definitions - that question is now answered
no. The remaining untried sources are (a) a client-side capture of a live retail projectile for one
named creature, (b) the encounter/instance scripts, if any 950 CS2 script is found that issues a
projectile for a named creature, and (c) an RS3 wiki page or Module that publishes a graphic id,
which none found so far does.

## 6. Reproducing this

```
t5_probe combat2 tools/combat2/ProjectileParamScan.java \
    com.rs.game.player.client.ProjectileParamScan <out.tsv>   # the parameter/class scan above
python tools/combat2/zone_family_scan.py                       # the 18-handler zone family
python <950RevTest>/tools/dis950.py func 0x140114720           # the opcode 114 field walk
python <950RevTest>/tools/dis950.py func 0x140114d40           # opcode 14, the tile spot animation
python <950RevTest>/tools/dis950.py xrefs 0x140127860          # the four family members
python <950RevTest>/tools/dis950.py drefs 0x140C6E908          # zone-base readers
```

`zone_family_scan.py` imports `dis950.py` from the project's own `tools/` directory and reads
`protocol-analysis/950-native.json` and `950-server-sizes.toml`. It writes nothing.
