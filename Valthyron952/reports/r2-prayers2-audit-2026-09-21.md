# TOP50 #5 Prayers - round 2 audit (2026-09-21, stream `prayers2`)

Worktree `temp/top50/wt/prayers2`, branch `r2/prayers2`, baseline `bf168e8`. Specification: section 8
("What remains refused or out of reach") of `reports/top50-prayers-2026-09-20.md`. Everything that
report lists as delivered was re-read and must stay green.

## 0. Starting state

`git -C <worktree> status --porcelain` was empty and `git log --oneline bf168e8..HEAD` showed no
commits: no colleague draft to inherit this round.

## 1. Cache and binary evidence gathered before any code was written

New probe `tools/prayer/PrayerIconProbe.java` (read-only, this stream's) and the read-only
disassembler `tools/dis950.py` against
`OpenNXT/data/clients/950/win64/original/rs2client.exe`
(SHA-256 `fc7492548627a4068e88a7a45ba4f0be93004adf246bb4b174b24ae588768b36`).

### (a) The player head-icon update block IS derivable

`protocol-analysis/player-masks-950-derived.md` lists ten derived blocks and names the 947
head-icon candidate mask `0x1000` as unconfirmed. Disassembling the whole PLAYER_INFO mask parser
`0x14012C900..0x14012F9B5` shows eighteen bit tests, in this consumption order:

| # | test | bit | block |
|---|---|---|---|
| 1 | `bt r15, 0x1a` @`14012c9b0` | 0x4000000 | spotanims (derived) |
| 2 | `bt r15, 8` @`14012cb63` | 0x100 | not derived |
| 3 | `bt r15, 0x14` @`14012cb93` | 0x100000 | not derived |
| 4 | `test r15b, 8` @`14012cbc3` | 0x8 | animation (derived) |
| 5 | `bt r15, 0x17` @`14012cdf9` | 0x800000 | not derived |
| 6 | `test r15b,r15b`+`js` @`14012ce2d` | 0x80 | face entity (derived) |
| 7 | `bt r15, 0xc` @`14012ce9e` | **0x1000** | reads a u16 and an i32 and **discards both** - no sink |
| 8 | `bt r15, 0x18` @`14012ceee` | 0x1000000 | same shape, also discarded |
| 9 | `bt r15, 0x13` @`14012cf41` | 0x80000 | not derived |
| 10 | `test r15b, 0x40` @`14012d136` | 0x40 | hits/hitbars (derived) |
| 11 | `bt r15, 0xb` @`14012d859` | **0x800** | **head icons** (see below) |
| 12 | `bt r15, 0x16` @`14012d94e` | 0x400000 | overhead text (derived) |
| 13 | `test r15b, 0x20` @`14012dc31` | 0x20 | appearance (derived) |
| 14 | `test r15b, 1` @`14012dd96` | 0x1 | force movement (derived) |
| 15 | `bt r15, 0x11` @`14012df05` | 0x20000 | not derived |
| 16 | `bt r15, 0x15` @`14012e0da` | 0x200000 | colour overlay (derived) |
| 17 | `bt r15, 0x10` @`14012e26c` | 0x10000 | three u16s, discarded |
| 18 | `bt r15, 0x19` @`14012e2ab` | 0x2000000 | a second bar-like list |

**The 947 candidate `0x1000` is eliminated**: the 950 block behind bit 12 reads a 16-bit value
(`0x14010d970`) and a 32-bit value (`0x14010dd10`) and passes neither to any sink. Bit 24
(`0x1000000`) is byte-for-byte the same dead shape and is eliminated with it. Bit 16 (`0x10000`)
reads three u16s and drops them, so it is eliminated too.

**Bit 11 (`0x800`) is the head-icon block.** Evidence, all independent:

1. `0x14012d879`: one length byte read as `neg cl`; zero length skips the block.
2. `0x14012d864 lea rax,[rip+0xa32656]` sets the transform-script cursor to `.rdata 0x140B5FEC1`,
   which holds **0x03**. `0x14010ddf0` selects 0 = plain copy, 1 = reversed, 2 = forward +0x80,
   3 = reversed +0x80 (the same helper and the same selector convention the appearance derivation
   already proved with the literal 0x02 at `0x140B5FEC9`). So the body is **reversed and biased**.
3. The decoded body goes to `0x14012bdd0`, whose loop is `r13d = 8` iterations with `rol ebx,1`:
   **byte 0 is an 8-bit presence mask**, and each present slot reads a plain byte, then a
   big-endian u16 where `0xFFFF` means -1, then four big-smarts (`0x140136e10`: one byte <= 0x7F
   means BE u16, otherwise BE u32 with bit 31 cleared).
4. The same routine stores the raw body in the per-player slot at `[player+0x60..0x78]`, and
   `0x14012fc60` replays it into `0x14012bdd0` when the player re-enters view - the client-side half
   of the 910 server's `cachedIconsHashes` scheme.
5. The 910 server in this tree writes exactly that shape: `LocalPlayerUpdate.applyIconsMask` sends
   `byte128(length) + body` under mask **0x800**, and `GlobalPlayerUpdater.generateIconsData`
   builds the body as `byte mask` then, per icon, `byte fileId` + `short spriteId`.
   `LocalNPCUpdate.applyIconMask` writes **eight** slots.
6. The actor object's constructor at `0x14012b721` (`lea rax,[rdi+0x10d0]`, count 8) allocates the
   eight 0x38-byte icon records the sink writes.

Fields 3..6 of each record (the four big-smarts) are new relative to the 910 body. Their sinks are
readable: field 3 is a flag word (`test r9b,1` picks a fade-in path, `test byte [r11-0x28],2` a
fade-out path on removal), field 4 a fade-in duration added to the current time, field 5 a
fade-out duration, field 6 an unclassified compare key. With field 3 = 0 the client takes
`0x14012bf1b`, which sets alpha `0x3f800000` (1.0f) and no timer - a plain, always-on icon. The
encoder therefore sends four zero big-smarts and says so.

### (b) Sprite group 440 is the head-icon sheet in the 950 cache

`PrayerIconProbe icons` reads NPC-definition opcode 102 for all 33,000+ definitions (the two
arrays were parsed and thrown away; they are now fields). 450 definitions carry a record:

```
sprite group 11:    3 npcs, highest file 1
sprite group 439:   8 npcs, highest file 0   (skull, matches the 910 HeadIcon(439, skullId))
sprite group 440: 428 npcs, highest file 28  (prayer/curse overheads)
sprite group 23771: 11 npcs, highest file 12
```

`PrayerIconProbe iconmap 440` gives the per-file users. The file ids the cache actually uses are
0,1,2,6,11,12,13,14,19,20,21,22,23,24,25,26,27,28 - and **3,4,5,7,8,9,10,15,16,17,18 are used by
no creature at all**. The 910 index table in `Prayer.getPrayerHeadIcon` assigns exactly those
unused ids to the prayers no creature has (3 Retribution, 4 Smite, 5 Redemption, 7..10 the
Protect-from-Summoning combinations, 15..18 the Deflect-Summoning combinations) and the used ids
to the ones creatures do have (0/1/2 protect melee/ranged/magic, 12/13/14 deflect
melee/magic/ranged). Files 0, 1 and 2 are further corroborated by two separate creatures that
exist as consecutive melee/ranged/magic variants - Sigmund 1733/1734/1735 and H.A.M. agent Walton
2469/2470/2471 - which take files 0/1/2 in that order. (Verification note: a third triple named
here originally, Sigmund 3717/3718/3719, takes files 0/1/1 in this cache and corroborates
nothing.)

### (c) Every prayer-catalogue row, from the cache

`PrayerIconProbe necro` prints struct id, tier structure, Prayer level, extra skill requirement and
preset bit for all 28 normal rows and all 45 curse rows. Each Necromancy row's struct id matches the
`id` field of its RS3 wiki infobox exactly (48369 Protect from Necromancy, 48368 Sanctity, 50228
Eclipsed Soul, 50077 Divine Rage, 48370/48371 Sap Necromancy, 48372 Deflect Necromancy,
48373/48374 Leech Necromancy, 48375 Sorrow, 48376 Ruination), so the wiki numbers and the cache
rows are the same objects. Decay and Hand of Judgement are TIERED (levels 10/28/46), so their
catalogue ROWS hold the base structs 48364 and 48360 and the wiki's 48365/48361 are those bases'
tier-one variants (param 2964); every other new row is a single struct. `hasRequiredLevel` already reads the
level and the refusal string from the struct, so no level is hard-coded anywhere.

## 2. Defects and gaps found

| id | severity | finding |
|---|---|---|
| A | high | No native player ever sends a head icon. `Native950PlayerMasks.headIcons` throws by design and nothing in `Native950EntityMasks` sources one. Derivable - section 1(a). |
| B | high | Thirteen prayer rows have no engine number and are refused by name: normal Decay, Hand of Judgement, Protect from Necromancy, Sanctity, Eclipsed Soul, Divine Rage; curses Sap/Leech Necromancy Attack/Strength, Deflect Necromancy, Sorrow, Ruination. The combat layer already has `Native950CombatStyles.NECROMANCY = 3` and the skill, so all but Eclipsed Soul can be hosted. |
| C | medium | `Prayer.buffs` is `int[2][7]` and `Entity.prayerDebuffs` entries are `Integer[7]`: there is no Necromancy accuracy or damage slot for B to write into. |
| D | medium | `Native950QuickPrayers` encodes a preset's prayers in five bytes (40 bits). The curse book will have 45 engine prayers after B, so the preset layout needs a sixth byte and a version bump. |
| E | medium | Codex prayers Malevolence/Desolation/Affliction have their effects but `Prayer.codexPrayers` is only ever set by `refreshCodexPrayers` for rights 2; there is no native unlock route, so an ordinary player can never use them. Divine Rage and Eclipsed Soul are codex prayers too and would arrive in the same locked state. |
| F | medium | Divine Rage is additive with other damage prayers (wiki), but `refreshStaticPrayerBuffs` is a chain of exclusive ternaries with no additive term. |
| G | low | `Superheat Form` and `Chronicle Attraction` are allowed with no effect although `Native950Woodcutting`, `Native950Smelting` and `Native950Divination`'s chronicle escape all exist in this tree. |
| H | low | The previous report lists Sap/Leech Adrenaline as implementable "now that `Native950Abilities` has a real adrenaline bar". The wiki refutes that for PvM: Leech Adrenaline "does not work on monsters (even ones that *can* use abilities, such as Cadarn rangers)" and Sap Adrenaline "does not work on monsters, as they have no adrenaline to drain". The correct outcome is a cited refusal, not an invented PvM effect. |
| I | low | The preset editor's name drop-down pick (client script 10423 into 10427) still has no verified 950 packet. |

## 3. Out of reach, with the reason

- **Eclipsed Soul** (+4% critical strike chance, heal 10% max life points over six seconds on a
  critical strike): the native combat layer has no critical-strike concept to hang a chance or a
  trigger on. Refused by name, as now.
- **Smite**, **Sap Adrenaline**, **Leech Adrenaline**, **Leech Run Energy**, **Soul Link**,
  **Teamwork Protection**: player-versus-player or multi-player only; #30 (PvP) is not implemented.
  Each is refused with its wiki sentence in the report.
- **Light Form / Dark Form**: spell-effect chances are not modelled.
- **Fortitude**: no published effect magnitudes.
- PvP variants of every value.
- Live rendering. Nothing in this pass has been seen by the real client; the head icon in
  particular is proved only from independently decoded frames.

## 4. Plan, in priority order

1. B + C: Necromancy engine numbers, stat slots, drain rates, effects, grouping (defects B, C).
2. D: preset layout version 2 with six prayer bytes, old records still decoding.
3. A: the head-icon block, encoder, bridge and per-viewer suppression.
4. F, E: Divine Rage additive term; the codex unlock route.
5. G: Superheat Form and Chronicle Attraction against their existing hosts.
6. H, I: cited refusals and the CS2 derivation attempt for the name pick.
