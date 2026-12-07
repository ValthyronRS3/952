# TOP50 #2 - IF1/component decoder and CS2 tooling: audit (20 September 2026)

Stream `decoder`, worktree `temp/top50/wt/decoder`, baseline e92f813. Audit row #2 states:
104,142 of 104,285 components complete (all 467 type-10), CS2 evidence covering 20,918 of 21,098
scripts, 143 specialised components and "unsupported scripts" remaining, plus the uninvestigated
script 6793 desync (315 instructions decoded against a 159-instruction footer).

Everything below was measured read-only against `cache/` (950) and `C:\Users\developer\Desktop\rs3cache\cache`
(947) with the project-root `tools/verify_950_components.py` / `verify_950_ui_scripts.py` decoders and
short Python probes; no server, client or cache was touched.

## A. Defects and gaps found

### A1. The 143 incomplete components are exactly five native widget types, and their record boundaries are recoverable

`IComponentDefinitions.decode` throws `Unsupported component type` for types 11, 12, 13, 15 and 16
before the option mask, so the whole late record (options, cs2 hooks, transmit lists) is lost:

| format:type | count | interfaces (examples) |
|---|---|---|
| 11:11 | 48 | 24, 488, 590, 828, 853, 907, 915, 981 (14), 1055, 1056, 1143, 1264, 1302 (6), 1361, 1397, 1438, 1442, 1443, 1475, 1479, 1494, 1495, 1499, 1511 |
| 9:11 | 6 | 280, 635, 997 (2), 1026 (2) |
| 11:12 | 16 | 190 (4), 862 (2), 914, 915, 1223, 1224, 1475, 1512, 1783 (4) |
| 11:13 | 8 | 105, 365, 707, 1401, 1442, 1475, 1479, 1498 |
| 11:15 | 53 | 485 (2), 590, 631, 760 (5), 828, 853, 959, 981, 1023 (3), 1082 (5), 1120, 1147 (3), 1154, 1278, 1288, 1290 (7), 1320 (4), 1329 (4), 1337, 1340 (4), 1438, 1485, 1802 (2), 1851 |
| 9:15 | 4 | 300, 635, 997, 1804 |
| 11:16 | 8 | 590 (2), 744, 862, 1438 (2), 1475 (2) |

Method: for every one of the 143 records the bytes after the 19-byte common header were searched
for the unique offset at which the **known common tail** (24-bit option mask, option-key table,
opBase, menu mask/options, pause text, drag fields, target verb and cursors, mouse-over cursor,
int/string params, 25 typed hooks, 5 transmit lists) parses and consumes the record exactly.
Result: one consistent split per type across every record of that type, always ending with the
same 6-byte version-9/11 extension the other non-layer/non-sprite types carry:

- type 11: 6 opaque bytes (`00000000 xx yy`), then the 6-byte extension (`ffffffff 0000`). 54/54.
- type 15: 10 opaque bytes (an int, a byte, two shorts, a byte - e.g. `00002710 08 00b0 00b0 01`;
  the two shorts may be counts but that is not established - 828:6 and 853:6 carry 176/176 at
  width 16/0 - and they stay opaque), then the extension. 57/57. Records with hooks parse them
  after the block: 590:12 onLoad 18270, onVarpTransmit 18271 and a three-entry varp transmit list
  (461, 11456, 11471); 1438:13 onLoad 18270.
- type 12: 33 fixed bytes, a bigsmart (`7fff` = -1 or `00cf` = font 207, a real text font in this
  cache with 619 type-4 uses, its eighth most common), one byte, a **string** ("Show Locked",
  "Show Completed", "Suggest to
  temporarily mute this player", ...), 10 fixed bytes, extension. 16/16; the split moves with the
  string length exactly.
- type 13: 39 fixed bytes, bigsmart, byte, string (empty in all 8), 86 fixed bytes, extension. 8/8.
- type 16: 5 fixed bytes, an int count n, n bytes, a short count m, m ints, 87 fixed bytes,
  bigsmart, byte, string (empty in all 8), 86 fixed bytes, extension. n = m = 0 in five records
  (194 bytes including the extension) and n = m = 10 in three (244 bytes: 1438:18, 1438:19,
  1475:41); the 50-byte
  difference is exactly the two counted arrays. 8/8. (A single array of ten 5-byte entries fits the
  same bytes; the two-count reading is used because the second count equals the first in all three.)

Cross-checks: 125 of the 143 records are byte-identical in the 947 cache under the same type
numbers (947 has 53 type-11 (47 format-11 + 6 format-9), 15 type-12, 5 type-13, 57 type-15 (53 + 4)
and 8 type-16 records), so these are not new 950 layouts; 11 were re-authored from ordinary types
(0, 4 or 5 in 947), 1 (1475:42) is type 16 in both caches with different bytes, and 6 do not exist
in 947.
No independent description of these widget types exists in `protocol-analysis/*` or the OpenNXT
sources (searched for component/widget type names); the evidence is internal consistency (exact
consumption at a unique split, per-type constant lengths, string-length-driven splits) plus the
option strings and hooks that become readable (e.g. 190:17 ops "Select", onLoad 10642 with the
tooltip string; 105:225 hook string `event_text`; 1026:3 onLoad 16791).

Field meanings inside the blocks are NOT inferred beyond the string/font motif; the Java decoder
will keep them as bounded opaque byte arrays plus the decoded label, exactly like
`nativeTextButtonPrefix` for type 10.

**Correction added on resume (independent re-derivation):** "unique offset" above is exact for
101 of the 143 records (all type 11, 12 and 13; 18 of 57 type 15; 5 of 8 type 16). For the other
42 a second split also consumes the record exactly: 39 type-15 records whose 10-byte block is
almost all zeros also parse with a 0-byte block, and 3 type-16 records (862:3, 1475:41, 1475:42)
also parse with a block 8 bytes shorter. The layouts stand because a type has no length field
and must use one constant, and only the committed constants satisfy every record of the type;
in addition all 54 type-11 and 57 type-15 blocks are followed by the `ffffffff0000` extension
that 9,741 other format-9/11 records carry, which the shorter type-15 parse would consume as an
opBase string. See the implementation report, section 1.

### A2. CS2: 180 undecodable 950 scripts are unmapped opcodes, and 100 undecodable 947 scripts are unknown operand widths

All 180 failures are `unmapped opcode` (first unmapped op: 0x6ee in 38 scripts, 0x3d4 in 28,
0x782 in 21, 0x3b1 in 15, ...). Root cause chain:

1. The 947 reader's width table (FOUR/THREE) is incomplete: 100 of 20,577 947 scripts fail their
   own footer check (`bad boundary/count`). Solving the widths of the 26 opcodes that never appear
   in an exactly-decoding 947 script against the footer instruction counts (widths tried 1/2/3/4/8,
   accepting only a unique solution, iterating) fixes 17 opcodes: nine take 4-byte operands
   (0xf6, 0x18b, 0x24d, 0x40b, 0x447, 0x4d0, 0x68b, 0x6bb, 0x790) and eight 1-byte
   (0x155, 0x1b0, 0x2ba, 0x411, 0x4c3, 0x4ec, 0x5fa, 0x8a6). 947 then decodes 20,576/20,577; the
   last script (2162) has two unknown opcodes and two exact solutions (0x6d0 = 4 either way, 0x21
   ambiguous 1/4).
2. Because those 947 scripts never decoded, they never seeded the 947->950 opcode map, so their
   950 counterparts' opcodes stayed unmapped. Re-running the exact operand/metadata pairing with
   the new widths yields further one-to-one mappings with 100% agreement (19 when this audit was
   written; the finished tool adds 22, e.g. 0x4d0 -> 0x6ee 250/250, 0x447 -> 0x782 108/108,
   0x6bb -> 0x3d4 103/103, 0x528 -> 0x3b1 25/25 - see the implementation report, section 2).
3. Solving 950 widths from 950 footers directly resolves 55 unmapped opcodes (46 one-byte, 9
   four-byte - the same nine 4-byte ops as in 947); 35 of them are 950-only (no exact 947 pair).
4. That leaves 28 scripts. For a single-occurrence opcode the footer count alone cannot separate
   width 1 from width 4: opcode 0x0000 is a real mapped 950 opcode (947 0x6fd, one-byte operand),
   so a wrong 4-byte width re-synchronises by reading the two leading zero bytes of the next 4-byte
   operand (`istore`, `iload`, ...) as opcode 0. Positional alignment with the 947 counterpart
   (same instruction count, every other opcode equal through the map) decides width 1 for 18 of
   them and their shared opcodes cover 3 more; 7 scripts (2162, 3503, 7909, 13281, 15232, 15322,
   15340) have changed programs and stay ambiguous.

The nine 4-byte opcodes are consistent with the long-typed family the brief expected (long
locals/branches take 4-byte operands like their int counterparts); no opcode *names* can be
established for them from this project's evidence and none will be invented.

### A3. Script 6793: root cause reproduced

With the saved 947->950 opcode map and 4-byte varbit operands, 6793 decodes to exactly 159
instructions with the code boundary met (this is what the current verifier asserts). Applying the
947 width table to the raw 950 opcode numbers with no opcode map - which is what the retired
947-era `tools/cs2_950_dis.py` did - yields **exactly 315 instructions with the boundary still met
(958/958)**, so only the footer count caught it; the varbit width (3 or 4) does not change that
number because the 950 varbit opcodes are not in the 947 THREE set. Using only the correct 950
push opcode (0x334) gives 261. The desync was therefore a decoder defect (missing 950 opcode
table), already resolved by the mapped decoder; it is not a different encoding. The self-check
will keep 6793 = 159 as a regression fixture.

## B. Missing content the framework can support (to implement in this stream)

1. `IComponentDefinitions.decode`: layouts for types 11, 12, 13, 15, 16 (formats 9 and 11), with
   bounded opaque blocks, the decoded label string and font, and the existing `decodeIncomplete`
   behaviour for anything that still does not consume its record.
2. `tools/verify_950_components.py` (worktree copy): the same layouts as an independent Python
   oracle, new fixtures for each type, strict assertion 104,285/104,285, evidence JSON regenerated
   under `reports/`.
3. `tools/verify_950_ui_scripts.py` (worktree copy): 947 width table for the 17 solved opcodes,
   950 width table with per-opcode evidence (footer-solved, positional), extended map, a
   `--self-check` mode (decoded count vs footer for every 950 script, 6793 pinned at 159), evidence
   JSON and self-check output regenerated under `reports/`.
4. JUnit on synthetic records (cacheless) for each new type and truncation, and a cache-backed
   `Native950ComponentDecoderAcceptance` that runs the strict audit and asserts the counts.

## C. Out of reach / not attempted

- Semantics of the opaque bytes in the five native widget types and of the ~55 newly width-solved
  950 opcodes: no client-side description exists in this project; naming them would be guesswork.
- The 7 CS2 scripts whose single unknown opcode is ambiguous between 1 and 4 bytes and whose 947
  program changed: reported as unresolved with their feasible widths, not decoded by assumption.
- A decoded interface is still not an implemented backend (audit row caveat); this stream changes
  tooling and evidence only, no gameplay routing.
