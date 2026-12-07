# REBUILD_REGION on 950 - derivation and elimination trail (stream `instancing`, 21 September 2026)

`Native950PacketDispatcher.sendDynamicMapRegion` refused with "REBUILD_REGION unverified". That
refusal is now lifted: **server opcode 5, descriptor size -2, is the 950 dynamic-map-region
packet**, and its whole body - the 14-byte header and the chunk palette bit stream - is derived
from the client binary instruction by instruction below.

Binary: `OpenNXT/data/clients/950/win64/original/rs2client.exe`, SHA-256
`fc7492548627a4068e88a7a45ba4f0be93004adf246bb4b174b24ae588768b36`
(`Native950Protocol.ORIGINAL_CLIENT_SHA256`). Every address is a 950 virtual address. All work was
read-only; no binary, cache or server was modified.

Method copied from `reports/r2-combat2-projanim-evidence.md` (MAP_PROJANIM) and
`reports/r2-prayers2-head-icon-derivation.md`: find the family by the globals and entry points the
already-verified sibling writes, then walk the cursor.

## 1. What was eliminated first

* **Name anchors.** `OpenNXT/data/prot/950/serverProtNames.toml` carries 19 names, and the only
  map-related one is `63 = "REBUILD_NORMAL"`. `protocol-analysis/server-map-review.csv` names nine
  947 packets, none of them a dynamic region. `tools/match950.py` therefore has nothing to score
  against. **Eliminated: both 947-to-950 name-mapping routes.**
* **Strings.** `dis950.py str rebuild` gives 0 hits; `str dynamic` gives only CS2 command names and
  the MSVC/GLEW runtime; `str mapsquare` gives 0. The release build keeps no packet names.
  **Eliminated: symbol/string recovery.**
* **Linear pattern scan.** `tools/instancing/shift_scan.py --shifts 0xe,0x18` over `.text` returned
  no window - capstone linear disassembly desynchronises on this image's interleaved data (the same
  scan also fails to see `mov ecx,[rax+0x6a0]` at `0x1400f6fc5`, which certainly exists).
  **Eliminated: whole-image instruction pattern matching.** Only the basic-block walker
  (`dis950.py func`) is trustworthy here, which is why every claim below comes from one.

## 2. The route that worked: the scene-loader family

`REBUILD_NORMAL` (opcode 63, parser `0x1400f6e10`) ends by handing the map manager
(`[ctx+0x199d0]`) a bounding box of map squares: `call 0x1402fdae0` at `0x1400f70e5`.
`dis950.py xrefs 0x1402fdae0` gives **three** callers, and `tools/instancing/scene_family_scan.py
--calls 0x1402fdae0` shows only opcode 63 among the 221 registered handlers reaches it.

The decisive step is one level down. Both map entry points construct the same scene object:
`dis950.py xrefs 0x1402ff360` gives exactly **two** callers -

```
call 1402fdbaf -> 1402ff360      inside 0x1402fdae0   (REBUILD_NORMAL's loader)
call 1402fddd8 -> 1402ff360      inside 0x1402fdce0   (a second, distinct loader)
```

and `dis950.py xrefs 0x1402fdce0` gives exactly **one** caller: `call 1400f6bfa`, which sits inside
`0x1400f6750` - the registered parser of **server opcode 5**, size -2, in the same compilation unit
as `REBUILD_NORMAL`. That is a one-candidate result reached without any assumption about
registration order.

The two loaders differ in exactly the way a static and a dynamic scene must differ. Both fill the
same argument slots of `0x1402ff360`:

| slot | REBUILD_NORMAL (`0x1402fdae0`) | opcode 5 (`0x1402fdce0`) |
|---|---|---|
| map-source ref | the area's map source (`rdx` from the parser) | an all-zero local pair |
| chunk-palette ref | an all-zero local pair | the parsed palette |
| scene kind | constant **3** (`0x1402fdb87`) | the packet's own byte (`0x1402fddac`) |

The scene stores them at `+0x10118/+0x10120` (map source), `+0xa4188/+0xa4190` (palette) and
`+0xa4198` (kind) - see `0x1402ff488`, `0x1402ff6f5..0x1402ff703`, `0x1402ff721`. The reload path
at `0x14011b2df` picks between them on exactly that test: `cmp qword [rcx+0x10120], 0; je` means
re-apply the stored palette with kind 5 (`0x14011b3a6`), otherwise reload the map source.

**Opcode 5 is the packet that builds a scene out of a chunk palette instead of the world map.**

## 3. The header: a 14-byte field walk of `0x1400f6750`

`rbx` is the frame object, `[rbx+0x10]` the data pointer, `[rbx+0x18]` the byte cursor. Every
cursor advance was followed.

| bytes | width | site | what the parser does with it |
|---|---|---|---|
| b0..b1 | **LE u16, no bias** | `0x1400f67a1..0x1400f67b0` | minus `[ctx+0x6a0]/16`, `<<3`, stored at `[rbp-0x35]` - scene base **Y** (`[world+0x69c]`, `0x1400f6c98`) |
| b2 | - | cursor only (`0x1400f67b3`) | **never read** |
| b3 | u8, **plain** | `0x1400f67bb` | NPC index-offset bit width, into `[0x19930+0xc0e8]` (`0x1400f686f`) |
| b4 | u8 | `0x1400f67c8` | map size; **anything but 5 aborts the packet** (`0x1400f683b`) |
| b5 | u8 | `0x1400f67d9` | scene kind: `0x81,0x82,0x83,0x84` map to 4,5,6,7 (`0x1400f6804..0x1400f6834`); **any other value aborts** |
| b6..b7 | **LE u16, no bias** | `0x1400f67e2..0x1400f67f8` | minus `[ctx+0x6a0]/16`, `<<3`, stored at `[rbp-0x39]` - scene base **X** (`[world+0x698]`) |
| b8..b9 | **BE u16** | `0x1400f68ba` (`rol cx,8`) | `<<3` gives the palette origin in tiles; `>>6` gives the first map square (`0x1402fdd2e`) |
| b10..b11 | **BE u16** | `0x1400f68d6` (`rol dx,8`) | the same for Y (`0x1402fdd2a`) |
| b12 | u8 | `0x1400f68f9` | palette width in chunks; also `/8` for the last map square X |
| b13 | u8 | `0x1400f690a` | palette height in chunks; also `/8` for the last map square Y |

`1+1+1+1+1+1+1+1+2+2+2+1+1` counts 14 bytes and the next read is the bit stream, so the header
length is derived, not assumed.

The scene-base arithmetic is byte-for-byte the same as `REBUILD_NORMAL`'s
(`0x1400f6fc5..0x1400f6fe2` against `0x1400f687f..0x1400f689e`), and the pair is written to the same
two globals the whole zone-packet family reads (`[world+0x698]` is X, `[world+0x69c]` is Y), so
**zone packets, ground items and objects keep working unchanged inside an instance**.

Three fields differ from `REBUILD_NORMAL` and are easy to get wrong:

* `REBUILD_NORMAL` reads its two chunk fields **big-endian** (`rol dx,8` at `0x1400f6ebf`, and the
  byte pair at `0x1400f6e60` with `-0x80` on the low byte). Opcode 5 reads both **little-endian
  with no bias**.
* `REBUILD_NORMAL` biases NPC bits by `+0x80` (`0x1400f6e9c add al,0x80`). Opcode 5 does not.
* `REBUILD_NORMAL` carries `areaType` (BE u16) and two BE u32 square hashes after the chunk fields.
  Opcode 5 carries **none of them** - its square bounds come from b8..b13 instead.

### The scene kind (b5)

`[world+0x694]` is set to 3 for a static scene (`0x14011b1d6`, called from `0x1400f7174` with
`edx=3`) and to b5's mapped value 4..7 for a dynamic one (`0x1400f6cb5`), and copied to `+0x3c` on
both entity lists. The parser branches on it once, at `0x1400f6b92`:
`lea eax,[rsi-4]; test eax,0xfffffffd; je full-construct` - so **4 and 6 always construct a fresh
scene**, while 5 and 7 re-apply the palette to an existing scene when there is one (`0x140300ae0`,
the same entry the internal reload uses with a hard-coded 5). This stream emits **`0x81`, kind 4**,
the always-construct value. *What distinguishes 4 from 6, and 5 from 7, is not determined*; nothing
in the parser or the two loaders tests that bit, so it is read further downstream. Recorded as an
open question rather than guessed at.

## 4. The chunk palette

After the header the parser allocates a small-vector of 4 elements (`0x1400f6958..0x1400f699c`:
inline storage `0x60` bytes, element stride `0x18`) and runs a 4-deep loop
(`[rbp-0x41] = 4` at `0x1400f6800`, decremented at `0x1400f6b32`):

```
bitPos = byteCursor * 8                       (0x1400f69a0)
for plane in 0..3:                            (0x1400f69c0 .. 0x1400f6b37)
    resize inner vector to b12                (0x1400f6a92, count r12 = b12)
    for x in 0 .. b12-1:                      (0x1400f6aa2 .. 0x1400f6b28)
        resize innermost vector to b13        (0x1400f6ac2, count r14 = b13)
        for y in 0 .. b13-1:                  (0x1400f6ae0 .. 0x1400f6b1e)
            if readBits(1) == 1:  entry = readBits(26)     (0x1400f6ae9 / 0x1400f6afa)
            else:                 entry = -1               (0x1400f6b14)
byteCursor = (bitPos + 7) / 8                 (0x1400f6b3d..0x1400f6b67)
```

`0x1400fef30` is the bit reader: it takes `{frame*, int bitPos}` and a bit count and walks
most-significant-bit-first out of the byte stream (`0x1400fef90` masks the low bits left in the
current byte and shifts the remainder left, then `0x1400feff5` shifts the tail down) - that is
exactly `OutputStream.writeBits`. The literal `0x19` at `0x1400f6af3` (`lea edx,[rax+0x19]` with
`rax == 1`) is what makes the payload **26** bits.

The consumer decodes each entry at `0x140316033`, inside `0x140315e80`:

```
140316038  shr eax, 0x18      /  14031603e and eax, 3        -> plane      (bits 25..24)
140316041  shr ecx, 1         /  140316047 and cl, 3         -> rotation   (bits  2..1)
140316050  shr r13d, 3        /  140316058 and r13d, 0x7ff   -> chunk Y    (bits 13..3)
140316054  shr r12d, 0xe      /  140316063 and r12d, 0x3ff   -> chunk X    (bits 23..14)
```

and then `shr r13d,3 / shr r12d,3` turns them into the source map square, which it looks up by the
key `(squareY<<16)|squareX` (`0x14031607f..0x14031608d`). 10 bits of chunk X and 11 of chunk Y are
exactly 7 and 8 bits of map square - the shape of the RS world. `-1` is the skip value
(`0x14031602a cmp ecx,-1; je`).

So an entry is

```
(plane << 24) | (sourceChunkX << 14) | (sourceChunkY << 3) | (rotation << 1)
```

with bit 0 and bits 26..31 unused, which is **the same 26-bit word the engine's own 910 encoder
already writes** (`core/com/rs/network/packet/PacketDispatcher.sendDynamicMapRegion`, the
`isUsingNXT()` branch). That branch also writes a 14-byte header, and its **last six bytes - base
chunk X (BE u16), base chunk Y (BE u16), width, height - are identical to the derived ones**. Only
its first eight bytes are in a different order and use different transforms, which is the
documented shape of the 947-to-950 change for this packet family (`REBUILD_NORMAL` was reordered
the same way). Twelve independent facts agreeing - loop nesting, bit widths, field order inside the
word, the skip sentinel, the header tail, the total length - is not a coincidence.

### Indexing

`0x140300ae0` walks the scene's square bounds and, per square, calls `0x140315e80` with
`minSquareX*8` and `minSquareY*8`. That function reads
`palette[plane][(squareChunkX - minChunkX) + i - 1][(squareChunkY - minChunkY) + j - 1]` for a 10x10
window per square (`cmp edi,0xa` at `0x140316151`, inner counter `0xa` at `0x140315f2b`),
bounds-checking every index against the vector sizes and skipping what falls outside. So the
palette is addressed in **absolute chunk space anchored at `(b8..b9, b10..b11)`**, and because the
square index is `chunk >> 3`, those two fields must be **multiples of 8** or the whole palette
shifts under the square it belongs to.

The square bounds the scene stores are `min = base/8` and `max = min + count/8` inclusive
(`0x1402fdd31..0x1402fdd51`, `0x1402ff5c0..0x1402ff5e2`), so a one-square palette
(`width = height = 8`) makes the client walk a 2x2 block of squares and find entries in the first.

## 5. The optional login prefix

Both parsers begin with the same three instructions (`0x1400f6775..0x1400f678c` and
`0x1400f6e34..0x1400f6e4b`): if `[ctx+0x198b8 + 0x49]` is non-zero, `call 0x140125570` runs first,
and both clear that byte on success (`0x1400f6d59`, `0x1400f7189`). `0x140125570` sets
`bitPos = byteCursor*8` from the frame it is handed and reads 30 bits (`mov edx,0x1e` at
`0x1401255b0`) - the local player's tile hash, i.e. the initial PLAYER_INFO bit stream that
`Native950PlayerInfo.initialScene` already writes in front of a `REBUILD_NORMAL` scene header.

**So REBUILD_REGION takes the same optional 5,119-byte player bit stream in front of its header,
under the same first-scene gate.** This stream does not use it (the fixture and the live session
both log in on a static scene and enter the instance afterwards), but the shape is recorded because
a future "log in inside an instance" needs it and would otherwise mis-frame.

## 6. Reproducing this

```
python tools/instancing/scene_family_scan.py --calls 0x1402fdae0   # only opcode 63 reaches it
python <950RevTest>/tools/dis950.py xrefs 0x1402ff360              # the two scene loaders
python <950RevTest>/tools/dis950.py xrefs 0x1402fdce0              # gives 0x1400f6bfa, inside opcode 5
python <950RevTest>/tools/dis950.py func  0x1400f6750              # the opcode 5 field walk
python <950RevTest>/tools/dis950.py func  0x140315e80              # the 26-bit entry decode
python <950RevTest>/tools/dis950.py func  0x1400fef30              # the MSB-first bit reader
python <950RevTest>/tools/dis950.py func  0x140125570              # the optional 30-bit prefix
```

`scene_family_scan.py` imports `dis950.py` from the project's own `tools/` directory and reads
`protocol-analysis/950-native.json` and `950-server-sizes.toml`. It writes nothing.
