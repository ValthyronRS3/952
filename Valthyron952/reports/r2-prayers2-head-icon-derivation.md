# The 950 head-icon player-update block (mask 0x800)

Stream `prayers2`, 21 September 2026. Source: the isolated original WIN64 revision 950 executable
`OpenNXT/data/clients/950/win64/original/rs2client.exe`, SHA-256
`fc7492548627a4068e88a7a45ba4f0be93004adf246bb4b174b24ae588768b36`, read with
`tools/dis950.py` (read-only; the binary is never written).

This completes the item `protocol-analysis/player-masks-950-derived.md` left open: "Arbitrary raw
masks and the legacy raw head-icon API still throw." The 947 candidate mask `0x1000` is refuted,
the real block is bit 11 (`0x800`), and its layout, transform and sink are derived below.

## Reproducing

```
python -B tools/dis950.py func  0x14012c900 --max 12000     # the PLAYER_INFO mask parser
python -B tools/dis950.py range 0x14012ce9e 0x60            # bit 12, the 947 candidate
python -B tools/dis950.py range 0x14012d859 0x100           # bit 11, the head-icon block
python -B tools/dis950.py func  0x14012bdd0 --max 400       # the icon sink
python -B tools/dis950.py func  0x140136e10 --max 120       # the big-smart reader
python -B tools/dis950.py bytes 0x140b5fe90 0x60            # the transform-selector table
python -B tools/dis950.py range 0x14010ddf0 0x60            # the body-copy variant selector
python -B tools/dis950.py xrefs 0x14012bdd0                 # the two callers
python -B tools/dis950.py range 0x14012b6e0 0x90            # the actor constructor
```

## 1. Every mask bit the parser tests, in consumption order

The parser is one function, `0x14012C900`..`0x14012F9B5`. Its eighteen `bt`/`test` tests on the
mask in `r15`, in address order (which is the order the client consumes the blocks):

| # | test | bit | block |
|---|---|---|---|
| 1 | `bt r15, 0x1a` @`14012c9b0` | 0x4000000 | spotanims (already derived) |
| 2 | `bt r15, 8` @`14012cb63` | 0x100 | not derived |
| 3 | `bt r15, 0x14` @`14012cb93` | 0x100000 | not derived |
| 4 | `test r15b, 8` @`14012cbc3` | 0x8 | animation (already derived) |
| 5 | `bt r15, 0x17` @`14012cdf9` | 0x800000 | not derived |
| 6 | `test r15b,r15b` + `js` @`14012ce2d` | 0x80 | face entity (already derived) |
| 7 | `bt r15, 0xc` @`14012ce9e` | **0x1000** | reads a u16 and an i32 and **discards both** |
| 8 | `bt r15, 0x18` @`14012ceee` | 0x1000000 | byte-for-byte the same dead shape |
| 9 | `bt r15, 0x13` @`14012cf41` | 0x80000 | not derived |
| 10 | `test r15b, 0x40` @`14012d136` | 0x40 | hits and hitbars (already derived) |
| 11 | `bt r15, 0xb` @`14012d859` | **0x800** | **head icons** |
| 12 | `bt r15, 0x16` @`14012d94e` | 0x400000 | overhead text (already derived) |
| 13 | `test r15b, 0x20` @`14012dc31` | 0x20 | appearance (already derived) |
| 14 | `test r15b, 1` @`14012dd96` | 0x1 | forced movement (already derived) |
| 15 | `bt r15, 0x11` @`14012df05` | 0x20000 | not derived |
| 16 | `bt r15, 0x15` @`14012e0da` | 0x200000 | colour overlay (already derived) |
| 17 | `bt r15, 0x10` @`14012e26c` | 0x10000 | three u16s, all discarded |
| 18 | `bt r15, 0x19` @`14012e2ab` | 0x2000000 | a second bar-like list |

The ten previously derived blocks appear at positions 1, 4, 6, 10, 12, 13, 14, 16 and later, in
exactly the order `Native950PlayerMasks.encode` already writes them, which is an independent
confirmation that this listing is the client's consumption order.

## 2. The 947 candidate 0x1000 is refuted

```
14012ce9e  bt       r15, 0xc
14012cea3  jae      0x14012cee3          ; skip
14012cea5  lea      rcx, [rsp + 0x70]
14012ceaa  call     0x14010d970          ; u16 reader   -> result discarded
14012ceaf  lea      rcx, [rsp + 0x70]
14012ceb4  call     0x14010dd10          ; i32 reader   -> result discarded
14012ceb9..14012cedf                     ; advance the transform-script cursor only
14012cee3  ...                           ; next bit
```

Nothing in the block reaches a sink: both reader results are dropped and the only state written is
the transform-script cursor. Bit 24 (`0x1000000`) at `0x14012CEEE` is the identical shape, and bit
16 (`0x10000`) at `0x14012E26C` reads three u16s and drops them all. None of the three can carry a
head icon, so the 947 mapping is wrong for 950 and `Native950PlayerMasks.headIcons(byte[])` keeps
throwing, now with that reason.

## 3. The real block: bit 11 (0x800)

```
14012d859  bt       r15, 0xb
14012d85e  jae      0x14012d93c
14012d864  lea      rax, [rip + 0xa32656]   ; -> .rdata 0x140B5FEC1, transform-script cursor
14012d86b  mov      qword ptr [rbp - 0x68], rax
14012d86f  mov      rax, rbx
14012d872  inc      rbx                      ; one length byte
14012d879  movzx    ecx, byte ptr [r8 + rax]
14012d87e  neg      cl                       ; length = (-wire) & 0xFF
14012d880  je       0x14012d93c              ; zero length skips the whole block
14012d89e  lea      r8d, [r13 + 5]
14012d8a2  call     0x1400aa860              ; allocate the body buffer
14012d8b3  call     0x14010ddf0              ; body copy, variant from the script byte
14012d8bf  call     0x14012bdd0              ; the icon sink
14012d901..14012d914                         ; cache the raw body in the player slot (+0x60/+0x70/+0x78)
```

`0x140B5FEC1` holds **0x03**. The variant table in `0x14010DDF0` is: 0 plain copy (`0x14010DF09`),
1 reversed (`0x14010DEBE`), 2 forward with `add cl, 0x80` (`0x14010DE7C`, the add at
`0x14010DEA4`), 3 reversed with `add cl, 0x80` (`0x14010DE30`, descending destination at
`0x14010DE50`..`0x14010DE6B`). The same helper and the same table were already proved by the
appearance block, whose script byte at `0x140B5FEC9` is 0x02; that byte is visible in the same
dump, which is how the address arithmetic here is checked.

So the server writes:

| Field | Wire |
|---|---|
| length | `(-length) & 0xFF`, never zero |
| body | the decoded body **backwards**, each byte `b ^ 0x80` |

## 4. The body, from the sink at 0x14012BDD0

```
14012bde9  call     0x14002a3f0           ; current time -> rsi
14012bdf0  lea      rcx, [r12 + 0x10]     ; body base
14012bdff  lea      r14, [r12 + 0x18]     ; body cursor
14012be08  lea      ebx, [rbp + 1]        ; slot bit, 1
14012be0b  cmp      qword ptr [r12 + 8], rax
14012be18  movzx    eax, byte ptr [rcx]   ; body[0] = presence mask
14012be12  mov      qword ptr [r14], rbx  ; cursor = 1
14012be32  lea      r11, [rdi + 0x1100]   ; the actor's icon records
14012be39  mov      r13d, 8               ; EIGHT slots
14012be48  test     eax, ebx              ; slot present?
14012be5d  movzx    ebp, byte ptr [rax + rcx]   ; file, plain byte
14012be68  movzx    eax, word ptr [rdx + rcx]   ; sprite group, BIG-endian u16
14012be7f  cmp      edi, 0xffff
14012be85  cmove    edi, r8d                    ; 0xFFFF means -1
14012be89  call     0x140136e10                 ; big-smart 1 -> flags
14012be94  call     0x140136e10                 ; big-smart 2 -> fade-in duration
14012be9f  call     0x140136e10                 ; big-smart 3 -> fade-out duration
14012beac  call     0x140136e10                 ; big-smart 4 -> compare key
14012bf9e  add      r11, 0x38                   ; 56 bytes per record
14012bfa2  rol      ebx, 1                      ; next slot bit
14012bfaa  sub      r13, 1
14012bfae  jne      0x14012be48
```

`0x140136E10` is a big-smart reader: one byte at or below 0x7F means a BE u16, otherwise a BE u32
with bit 31 cleared. So the body is:

```
byte  presence mask, bit i = slot i is present
per present slot, in slot order:
  byte      file inside the sprite group
  u16 BE    sprite group, 0xFFFF meaning -1
  bigsmart  flags
  bigsmart  fade-in duration
  bigsmart  fade-out duration
  bigsmart  compare key
```

The four trailing big-smarts are new relative to the 910 body. Their sinks are readable: `test
r9b, 1` at `0x14012BEDF` takes the fade-in path (`0x1400CF560` and an end time of
`fadeIn + now`), `test byte [r11-0x28], 2` at `0x14012BF2F` takes the fade-out path on removal,
and the fourth value is only ever compared and stored. With flags zero the client falls to
`0x14012BF1B`, which writes alpha `0x3F800000` (1.0f) and no timer - a plain, always-on icon.
`Native950PlayerMasks` therefore writes all four as zero (two bytes each) and claims nothing else.

## 5. Corroboration that this is the head-icon block, not something else

1. **Bit**: 910's `LocalPlayerUpdate.appendUpdateBlock` uses mask **0x800** for the icons block,
   the same bit.
2. **Shape**: 910's `GlobalPlayerUpdater.generateIconsData` writes `byte mask` then, per icon,
   `byte fileId` and `short spriteId`; 910's `LocalNPCUpdate.applyIconMask` writes **eight** slots.
   The 950 sink loops exactly eight times behind a presence mask and reads a file byte then a
   BE u16 group.
3. **Framing**: 910 writes `byte128(length) + body` for the same block; 950 reads a length byte
   and then that many bytes.
4. **Caching**: the sink's caller stores the raw body in the per-player slot and `0x14012FC60`
   replays it into the same sink when the player re-enters view - the client half of 910's
   `cachedIconsHashes` per-viewer scheme. `xrefs 0x14012bdd0` shows exactly those two callers.
5. **Storage**: the actor constructor at `0x14012B721` (`lea rax,[rdi+0x10d0]`, count 8) allocates
   eight records of the 0x38 bytes the sink writes.

## 6. Which sprite group and file

`tools/prayer/PrayerIconProbe.java icons` reads opcode 102 of every NPC definition in this cache
(the two arrays were parsed and discarded before this pass; they are now fields on
`NPCDefinitions`). 450 definitions carry a record:

| sprite group | definitions | highest file | first user |
|---|---|---|---|
| 11 | 3 | 1 | Seasinger Umi (18807) |
| 439 | 8 | 0 | Bandit Brawler (195) |
| **440** | **428** | **28** | Kalphite Queen (1158), file 6 |
| 23771 | 11 | 12 | Trainee adventurer (22324) |

440 is the prayer/curse overhead sheet and 439 the skull, the same two groups the 910 code names
(`new HeadIcon(440, prayerIcon)`, `new HeadIcon(439, player.getSkullId())`). Both are SHA-256
pinned in `resources/native950/prayers-r2-950.properties` and re-hashed by
`Native950PrayerIcons.verifyCacheBindings()`.

`PrayerIconProbe iconmap 440` gives the per-file users. The file ids this cache actually uses are
0, 1, 2, 6, 11, 12, 13, 14, 19, 20, 21, 22, 23, 24, 25, 26, 27 and 28; **3, 4, 5, 7, 8, 9, 10 and
15, 16, 17, 18 are used by no creature at all**. The retained 910 index table
(`Prayer.getPrayerHeadIcon`) assigns exactly those unused ids to the prayers no creature has
(3 Retribution, 4 Smite, 5 Redemption, 7..10 the Protect-from-Summoning combinations, 15..18 the
Deflect-Summoning combinations) and the used ids to the ones creatures do have (0/1/2 Protect from
Melee/Ranged/Magic, 12/13/14 Deflect Melee/Magic/Ranged). Files 0, 1 and 2 are further
corroborated by **two** creatures that exist as consecutive melee/ranged/magic variants and take
files 0/1/2 in that order: Sigmund 1733/1734/1735 and H.A.M. agent Walton 2469/2470/2471. A third
candidate named in the first draft of this section, Sigmund 3717/3718/3719, does **not**: this
cache gives it files 0/1/**1**, so it corroborates file 2 not at all. All three facts are asserted
by `Native950PrayerIconAcceptance.bindings` so the claim cannot drift back.

**Not claimed.** Nothing here identifies which file is Protect from Necromancy or Deflect
Necromancy. The cache does use files 6 and 22..24 that this table never emits (Kalphite Queen and
the Runebound behemoth set), but no evidence ties any of them to the Necromancy overheads, so
`Prayer.getPrayerHeadIcon()` keeps returning -1 for a player using only those and no icon is sent.

## 7. Wire vectors

One icon, sprite group 440 file 0 (Protect from Melee):

```
body   01 00 01 b8 00 00 00 00 00 00 00 00          (12 bytes)
block  10 08 f4 80 80 80 80 80 80 80 80 38 81 80 81
       ^^^^^ header: 0x800 | 0x10 byte-2 marker, little-endian
             ^^ length (-12) & 0xFF
                ^^ ... body reversed, every byte ^ 0x80
```

No icons (the clearing form):

```
body   00
block  10 08 ff 80
```

A skull in slot 0 and Deflect Melee in slot 1:

```
body   03 01 01 b7 00 00 00 00 00 00 00 00 0d 01 b8 00 00 00 00 00 00 00 00
```

The scene frame a viewer is admitted with combines the empty icon set with the appearance in one
block, header `30 08` (0x800 | 0x20 | the 0x10 marker), which is what
`Native950PrayerIconAcceptance` asserts byte for byte off the ciphered transport.

## 8. What is still not proven

- Nothing here has been seen rendered by the real client.
- The four trailing big-smarts are only ever sent as zero. Their non-zero behaviour is described
  from the sink but not exercised.
- The Necromancy overhead files, as section 6 says.
- Bits 0x100, 0x100000, 0x800000, 0x80000, 0x20000 and 0x2000000 remain underived; this pass only
  eliminated 0x1000, 0x1000000 and 0x10000 as no-ops.
