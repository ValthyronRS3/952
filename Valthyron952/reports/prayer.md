# Prayer (skill 5) — fourth-pass implementation

Worktree `temp/skills4/wt/prayer`, branch `skill/prayer`, baseline `c1c2df5`.
Specification: `reports/prayer-audit.md` (audit table) and `reports/prayer-audit-cache-evidence.md`
(raw probe output: item params, object options/sizes/transforms, scene placements, SHA-256 pins).

Everything below is driven by two new data files and four new classes; the 910 `Burying.Bone`,
`AshScattering.AshesData`, `BonesOnAltar` and `Ectofuntus` classes are untouched and still serve 910
clients. The XP pipeline (`Skills.addXp`), the inventory transaction owner (`Native950Skilling`), the
action loop (`Native950ProductionAction`) and the save store are unchanged owners.

## 1. Sources

- RuneScape Wiki (RS3), fetched as raw wikitext into `temp/skills4/wiki/prayer/` (138 pages). The pages
  each number comes from are named inline in § 3 and are listed in `reports/prayer-audit.md` § 2.
- The 950 cache, read-only, through `tools/prayer/PrayerAuditProbe.java`,
  `tools/prayer/PrayerAuditExtraProbe.java` and `tools/prayer/PrayerFourthPassProbe.java`
  (`pins`, `rows`, `clip`, `map` modes). Every number the cache stores was transcribed from probe
  output, never from memory.
- `dumps/items.txt`, `dumps/objects.txt`, `dumps/npcs.txt` for the exhaustive name scan in
  `reports/prayer-audit.md` § 3.

Rule applied throughout (per the brief): where the wiki and the cache disagree on a number the cache
stores, the cache value is used and both are recorded.

## 2. New and changed files

| File | What it is |
|---|---|
| `resources/native950/prayer-remains-950.tsv` | 58 rows: `id kind xp10 bonemeal altar ecto powder dungeon name`. `xp10` is item param 238 (base Prayer XP × 10). |
| `resources/native950/prayer-altars-950.tsv` | 25 altar rows + 4 multi-loc parent rows. |
| `resources/native950/prayer-fourthpass-950.properties` | 150 SHA-256 pins: 91 items, 41 objects, 10 sequences, 3 graphics, 4 varbits, 1 NPC (format=1, revision=950). |
| `game/.../Native950PrayerRemains.java` | Remains table loader + per-row cache verification. |
| `game/.../Native950PrayerAltars.java` | Altar table loader, multi-loc child resolution, offering percent, maximum points. |
| `game/.../Native950PrayerAssets.java` | Pin/decode helper shared by the three new tables. |
| `game/.../Native950PrayerState.java` | Bounded saved Prayer state (see § 6). |
| `game/.../Native950Ectofuntus.java` | Slime, grinder, worship, ecto-tokens. |
| `game/.../Native950Prayer.java` | Rewritten to read the tables; adds powder of burials and cremation. |
| `game/.../Native950PrayerFourthPassAcceptance.java` | New acceptance program (§ 7). |
| `tests/modern947/Native950PrayerTablesTest.java` | New JUnit cover for the pure logic (§ 7). |
| `tools/prayer/PrayerFourthPassProbe.java` | The probe that generates the pins and the TSV values. |

Shared files touched, one line or one branch each: `Native950Interactions.java` (router hooks),
`Native950SkillProgress.java` (version-5 block, § 6), `Native950DevelopmentCommands.java` (test
routes), `com/rs/tools/modern/Native950CachePreflight.java` (one call),
`tests/modern947/Native950SkillProgressTest.java` (two offsets made start-relative, § 7),
`tests/modern947/Native950PrayerTest.java` (four asserted values).

## 3. Changes, with the evidence for each value

### 3.1 Remains table (audit A1–A11, B1)

`Native950PrayerRemains` admits a row only when the pinned item definition still decodes strictly,
carries no cert/lend/bind/shard template (so every noted id stays refused), has the expected
`Bury`/`Scatter` as inventory option 1, and — this is the load-bearing check — its cache param 238
still equals the TSV `xp10`. The one exception is Colossal bone 60333, which has no param 238; it uses
the wiki value and is the only id `verified()` lets through without a stored number.

Inaccuracies fixed (old native value → new value; the new value is both the cache param 238 ÷ 10 and
the wiki figure):

| Item | Was | Now | Wiki page |
|---|---|---|---|
| Bones 526 | 5 | 4.5 | Bones |
| Bat bones 530 | 6 | 5.3 | Bat bones |
| Wolf bones 2859 | 8 | 4.5 | Wolf bones |
| Airut bones 30209 | 132 | 132.5 | Airut bones |
| Impious ashes 20264 | 25 | 4 | Impious ashes |
| Accursed ashes 20266 | 50 | 12.5 | Accursed ashes |
| Infernal ashes 20268 | 130 | 62.5 | Infernal ashes |
| Infernal ashes 22312 (Daemonheim copy) | 130, surface item | 62.5, `dungeon=1` | Infernal ashes |
| Tortured ashes | only 32945 (Daemonheim copy) at 160 | surface **33260** at 90; 32945 kept at 62.5 as a dungeon copy | Tortured ashes |
| Searing ashes 34159 | 230 | 200 | Searing ashes |
| Frost dragon bones | only 18830 (Daemonheim copy) | surface **18832** at 180; 18830 kept at 180 as a dungeon copy | Frost dragon bones |

Rows added (base XP = cache param 238 ÷ 10 unless noted): 528 Burnt bones 4.5, 3183 Monkey bones 5,
3123 Shaikahan bones 25, 4812 Zogre bones 22.5, 4830 Fayrg bones 84, 4832 Raurg bones 96, 14793 Ourg
bones (Graardor) 140, 10976 Long bone 15, 10977 Curved bone 15, 18832 Frost dragon bones 180, 33260
Tortured ashes 90, 48075 Dinosaur bones 170, 51858 Dragonkin bones 160, 3179/3180/3181/3182 monkey
bones 16/18/18/20, 3185/3186/3187 zombie/skeletal monkey bones 5/5/3, 3130/3133 marinated jogre bones
18/17, 3128/3129/3131/3132 pasty jogre bones 17/16/16/16, 15410 Ancient bones 200, 60333 Colossal bone
400 (wiki only), 41058 Bone of convention 500, 23031/23032 Morningstar's / Magic stick's bones 257,
and the six Daemonheim copies 17670/17672/17674/17676/22308/22310.

Cache-vs-wiki disagreements, cache used, both recorded:
- Bearded gorilla bones 3182: cache 20.0, wiki "Bearded gorilla bones" 18.
- Marinated jogre bones (bad) 3133: cache 17.0, wiki 18.
- Pasty jogre bones 3128/3129/3131/3132: cache 17/16/16/16, the wiki gives no number.
- Bone of convention 41058: cache 500.0 and the wiki page also says 500. The audit's first draft said
  "50, wiki gives none" — that was wrong and is corrected in `reports/prayer-audit.md`.
- Colossal bone 60333: no cache param; wiki "Colossal bone" 400 is used. Stated as an approximation.

Per-row capability columns, from the wiki: `altar=0, ecto=0, powder=0` for Ancient bones 15410 and
Colossal bone 60333 (wiki: neither may be offered, ground or cremated); `ecto=0` for Bone of
convention 41058 (wiki "Bone of convention": grinding it is disabled); `dungeon=1` rows are buryable
but never accepted at a surface altar, the Ectofuntus or a fire (the Dungeoneering altar's ×4 belongs
to that skill). Ashes never take the powder of burials (wiki "Powder of burials": bones only).

Excluded ids are unchanged from the audit's § 3 scan and are asserted by the acceptance program:
noted variants (cert template 799), `Destroy`/`Convert`/`Grind`-only remains, Herblore grinds, and
quest bones with no param 238. 19 of them are checked explicitly.

### 3.2 Altars (audit A13, A14, B2, B3)

`isAltar` is now a table lookup instead of the three hard-coded ids. A row is admitted only when the
pinned object definition still decodes with the table's size, has no transforms, and carries the
table's `Pray at` / `Pray` / `Pray-at` option (and `Offer` when the row offers). 25 altars:

- Ordinary 150 % offering, recharge to level × 10: 409, 24343, 19145, 34616, 39842, 86344, 66822
  (3×1), 63207 (1×2), 18254 (1×3), 102033, 107738, 20377, 94047, 93069, 8749, 36972, 67372, 127764,
  61 and 78228. Sizes and options are quoted from the probe in `reports/prayer-audit-cache-evidence.md`.
- 2640 Edgeville Monastery: level × 10 **+ 20** (wiki "Altar (Edgeville Monastery)").
- 3521 Altar of nature, Nature Grotto: level × 10 **+ 20**, no Offer; its option is spelled `Pray-at`
  in the cache (wiki "Altar of nature": "boosts prayer points by 20"). Probed and pinned in this pass.
- 122374 Wilderness Chaos Temple: 150 % **+ 50 % per completed Wilderness achievement tier**
  (wiki "Prayer" § Training). No achievement system is ported, so the tier is the bounded saved value
  set by `;;nxt wildtier <0-4>`, default 0.
- 47120 Altar of Zaros, Senntisten: recharge to level × 10 × 1.15, no Offer (wiki "Altar of Zaros").
- 114748 Altar of War: recharge Prayer **and** Summoning points, no Offer (wiki "Altar of War").

Multi-loc parents, resolved so the client's clicked child id matches the scene's parent loc
(one line in `Native950Interactions.findObject` beside `Native950Farming.matches`):
118321 → 36972 (varbit 48412), 35400 → 409 (varbit 15809), 67369 → 67372 (varbit 13376),
10638 → 127764 (varbit 11915). The transforms array, the `configFileId` and the varbit pin are all
re-checked before the child is accepted; the native server never sets these four varbits, so index 0
(the default child) resolves.

A14 is fixed: an altar that boosts beyond the normal maximum (2640, 3521, 47120) says "You boost your
prayer points." even when the bar is already full, as the wiki describes. The same "already full"
short-circuit also has to let the Altar of War through while Summoning alone is drained, since that
altar restores both pools (wiki "Altar of War"); `recharge` therefore tests the Summoning deficit as
well as the boost before it turns a player away, and the acceptance program drains a trained
Summoning level (not the default level 1, where the check would be vacuous) to prove both halves.

Offering is a `Native950Production.Recipe` with the base × percent / 100 experience, animation 896,
3 ticks, consuming exactly one unnoted item per completion, driven by the existing
`Native950ProductionAction` with an `environment()` that re-checks the same altar is still there and
in reach. Both entry points work: the `Offer` object option (menu) and `Use <bones> on altar`
(`itemOnObjectMode` 9, quantity 10000).

### 3.3 Ectofuntus (audit A15, B4)

New `Native950Ectofuntus`, routed through the existing router surfaces only.

- **Slime** (`Use slime` on Pool of Slime 17119): one bucket of slime 4286 into the backpack per tick,
  animation 4471, until the backpack is full. No empty bucket is needed (wiki "Bucket of slime":
  "Buckets are now automatically generated when gathering slime").
- **Grinding** (`Fill` on hopper 11162, or `Wind` on bone grinder 11163): one bone in, its matching pot
  of bonemeal out, as an atomic production recipe — no empty pot, and nothing can be stranded inside
  the machine, which is why there is no saved hopper/bin content. `Settings` (option 3) toggles the
  retail auto mode (whole backpack vs one bone); `Status` (option 2) and the bin's `Empty` report
  state. Grinding awards no experience. 30 bone → bonemeal pairs, every pot id verified unnoted with
  param 2240 = 1 in the evidence file. Param 2240 alone is **not** a bonemeal flag (it is also set on
  Bucket of slime 4286, Ground wyvern bones 49123 and Damaged dinosaur bones 56881/56882), so the
  table is an explicit id list.
- **Worship** (`Worship` on Ectofuntus 5282, or use bonemeal/demonic ashes on it): one bonemeal **or**
  one demonic ash plus one bucket of slime per cycle, **400 %** of the base experience, animation 1651,
  4 ticks, +5 unclaimed ecto-tokens. Nothing is returned (wiki "Ectofuntus"). Demonic ashes need no
  grinding step. The loop refuses to start, and stops mid-run, when the token bank would overflow.
- **Ecto-tokens**: banked in the saved state (cap 2,555 = 511 worships, wiki "Ectofuntus") and handed
  over as item 4278 by a Ghost disciple 1686 (`Talk to`/`Collect`, routed through `npcSkill`).

Objects, NPC and animations are pinned and re-verified at startup:
5282 (4×4 `Worship`), 11162 (`Fill`), 11163 (`Wind/Status/Settings`), 11164 (`Empty`),
17119 (`Use slime`), sequences 1649/1651/4471, npc 1686, items 4286/4278.

### 3.4 Powder of burials (audit B5)

`Scatter` on powder of burials 52805 (option 1 in the cache) starts a 30-minute buff that stacks to
60 minutes and awards 0.5 Prayer XP for the scatter itself. While it runs, **bury** awards 350 % of
the base — bones only. Scattered ashes and altar offerings are untouched, as the wiki says
("Powder of burials": bury only, not ashes, not altars). The expiry is saved (§ 6) and is clamped on
both write and read.

### 3.5 Cremation (audit B5)

Using a table bone on a player-made fire (`Native950Firemaking.isFireObject`, cache name `Fire`,
option 5 `Use`) burns it for **250 % Prayer** and **200 % Firemaking** of the bury base, 4 ticks per
bone, through a new `itemOnObjectMode` 11 branch. Below Firemaking 19 an attempt can fail: the wiki
success chart is low 200 / high 512 out of 256, implemented as
`p = (200 + 312 × (L − 1) / 98) / 256`, clamped at 1, which reaches certainty at exactly level 19.
A failed attempt keeps the bone and awards nothing. Retail unlocks cremation with a rare ghost drop,
which is not ported: the local unlock is `;;nxt cremation` and it is saved. Ashes, Ancient bones,
the Colossal bone and Daemonheim copies are refused.

### 3.6 Dev routes

`;;nxt prayer` (Varrock church), `lumbridgechurch`, `chaosaltar`, `ecto`, `ectogrinder`, `slime`,
`cremation` (toggles the local unlock) and `;;nxt wildtier <0-4>`. Each teleport tile is an unclipped
tile beside the object it names.

## 4. Startup verification

`Native950Prayer.verifyCacheBindings()` now verifies, and is called from the shared
`com.rs.tools.modern.Native950CachePreflight` (one added line) as well as from
`Native950ProductionSecondPassAcceptance` and the new acceptance program:

1. every key in `prayer-fourthpass-950.properties` still hashes to its pinned value;
2. every one of the 58 remains rows still decodes with its expected option **and** its param 238;
3. every altar row and every multi-loc parent (transforms[0], `configFileId`, varbit pin);
4. the Ectofuntus objects, items, animations and the Ghost disciple;
5. the third pass's own `prayer-assets-950.properties` altars and animations, unchanged.

## 5. Local approximations (stated plainly)

| Thing | What was done | Why |
|---|---|---|
| Offering cadence | 3 ticks per offering | The wiki publishes ~1,900 offerings/hour at a bank-adjacent altar (≈3.2 ticks), not a tick count. |
| Worship cadence | 4 ticks per worship | The wiki publishes up to ~1,300 worships/hour, not a tick count. |
| Grinder cadence | 3 ticks per bone | No published value. |
| Slime cadence | 1 bucket per tick | No published value; the wiki only says filling was made "slightly faster". The 910 `SlimeBucket` action used one per two ticks. |
| Wilderness achievement tier | Saved local value, default 0, set by `;;nxt wildtier` | No achievement/task system exists in this port. |
| Cremation unlock | Saved local flag, set by `;;nxt cremation` | Retail unlocks it with a rare ghost drop; no drop-table content. |
| Colossal bone 60333 | Wiki 400 | The cache stores no param 238 for it; it is the only row `verified()` admits without one. |
| Bearded gorilla 20 / marinated (bad) 17 / pasty jogre 16–17 | Cache values | The cache stores the number, so per the brief the cache wins; the wiki figures are recorded above. |
| Altar spot animation | Not sent | `Native950PacketDispatcher.sendGraphics` is strict-unverified for tile/entity spotanims (audit C6). Player animation 896 only. |
| Ectofuntus stairs, trapdoor, ladder and weathered wall | Not implemented; `;;nxt ecto`, `ectogrinder` and `slime` reach all three levels | The native layer has no object navigation (no `Climb-up`/`Climb-down` handler exists anywhere in `Native950*`); building one for the Ectofuntus alone would be a new shared subsystem, not a local Prayer change. |

## 6. Persistence

One clearly delimited block appended at the **end** of `Native950SkillProgress.encode()` and read at
the end of `decode()`, guarded by `version >= 5`; versions 1–4 still decode and default the block.
The version int written by `encode()` is now 5.

Exact bytes, in order, **12 bytes total**, immediately after the version-4 toolbelt block:

| Offset from the end | Type | Field | Range / validation |
|---|---|---|---|
| −12 | `u8` | flags: bit 0 = bone-grinder auto, bit 1 = cremation unlocked | any other bit set → the whole block decodes to defaults |
| −11 | `u16` (big endian) | unclaimed ecto-tokens | 0 … 2,555 |
| −9 | `s64` (big endian) | powder of burials expiry, epoch milliseconds | 0 (inactive) or ≤ now + 3,600,000 |
| −1 | `u8` | Wilderness achievement tier | 0 … 4 |

`Native950PrayerState.validateSnapshot` enforces every range. `decode()` reads the block through
`Native950PrayerState.decodeSaved`, which never throws, so a corrupt or hand-edited Prayer block can
never make an account unloadable — an `IOException` here would fail the whole `SKILL_PROGRESS`
section and with it the entire profile (`Native950SaveStore.decode` has no per-section fallback), not
just the Prayer fields. `decodeSaved` repairs as narrowly as it can: the powder expiry is the only
saved value whose bound depends on the clock (`<= now + 1 h`), so a host clock that steps backwards
— an NTP correction, a resumed VM — can push an otherwise ordinary save out of range; that one field
is then cleared and the banked ecto-tokens, the cremation unlock, the grinder setting and the
Wilderness tier survive. Only a block that is still invalid with the timer cleared is genuinely
corrupt, and only that one decodes to the all-zero default (asserted by
`corruptSavedPrayerBytesDecodeToDefaultsInsteadOfFailingTheProfile` and
`aClockSkewedPowderTimerIsDroppedWithoutDiscardingBankedTokens`). `capture()`/`restore()` carry the
same five values and `snapshot()` drops an already expired powder timer. Nothing else in the save
changed, no player file was written or migrated, and the block is at the end so the merge step can
consolidate it with the other branches' version-5 additions.

Note for the merge: `tests/modern947/Native950SkillProgressTest.java` addressed the research byte and
the toolbelt length by counting **backwards** from the end of the buffer, which any appended version-5
block breaks. Those two offsets are now computed forwards from the start of the encoding
(`RESEARCH = 4 + 512 + 256 + 8 + 4 + 4 + 1 + 4`, `TOOLBELT_LENGTH = RESEARCH + 11`), so they stay
correct however many version-5 blocks are appended.

## 7. Testing — exact commands and results

```
source <project>/temp/skills4/tools.sh
s4_compile prayer                                                        -> exit 0, no output (zero errors)
s4_run prayer com.rs.game.player.client.Native950PrayerFourthPassAcceptance
s4_run prayer com.rs.game.player.client.Native950PrayerAcceptance
s4_run prayer com.rs.tools.modern.Native950CachePreflight
s4_test prayer Native950PrayerTest Native950PrayerTablesTest             -> OK (21 tests)
```

`Native950PrayerFourthPassAcceptance` (new, 698 engine ticks, 1,295 decoded encrypted 950 frames):

```
PASS: 58 cache-verified remains at their 950 base experience, 19 excluded ids refused, encrypted Bury/Scatter menu
PASS: altar table admission, recharge (level x10, +20, +15%, Summoning), 150% offering, Chaos Temple tiers 0/4, multi-loc child click and cancellation
PASS: slime loop, grinder settings/status, bone to bonemeal, 400% worship with bonemeal and demonic ashes, missing-slime refusal and ecto-token collection
PASS: cremation unlock gate, refusals and the 250% Prayer / 200% Firemaking split
PASS: powder of burials 350% on bury only, unchanged ashes and altar offerings
PASS: fourth-pass Prayer routes, 698 ticks, 1295 decoded encrypted950 frames; no account write, listener or authentication.
```

It buries or scatters **every** row of the table once and asserts the awarded experience equals the
row's base times the account rate measured from one known bury (the rate and the non-combat/combat
curve stay inside `Skills`), checks the animation and the ash spot animation per row, refuses a repeat
inside the one-tick lock, refuses 19 excluded ids, and drives two rows through the real encrypted
backpack menu. It then places each altar kind on test tiles and checks recharge totals, the 150 %
offering, Chaos Temple tiers 0 and 4, `Use`-on-altar, walking-away cancellation, a removed altar and a
multi-loc child click (36972 on scene parent 118321). It runs a full Ectofuntus cycle and the
cremation and powder paths. `Skills.isCombatSkill` counts PRAYER, so the engine applies its 7.0 curve
to Prayer and 3.5 to Firemaking; the program measures the Prayer rate and asserts the Firemaking half
of a cremation at exactly half of it. The base handed to `addXp` is the wiki value in both cases.

`Native950PrayerAcceptance` (pre-existing, unchanged): `PASS: 21 actual 950 bone/ash definitions,
original XP, atomic consumption, native animation/effects and healthy framed channel. Custom dust,
notes and fire ashes refused.`

`Native950CachePreflight`: `PASS 950 cache preflight: ...` (now also verifying the Prayer bindings).

JUnit, `OK (21 tests)`:
- `Native950PrayerTest` (7, pre-existing): consumption + XP, the one-tick repeat lock, the ash effect,
  stale claims, death/logout/teleport, missing transaction owner, controller veto, refused ids. Two of
  its assertions now also state the new values (Impious ashes 4, Bones 4.5) beside the untouched 910
  enum values (25 and 5), which is the audit's A1/A5 fix made explicit.
- `Native950PrayerTablesTest` (14, new): table well-formedness and uniqueness; every corrected and
  added base XP; the 150 % / 350 % / 400 % / 350 % / 250 % / 200 % multipliers; bonemeal mapping;
  the altar table's behaviour per kind; multi-loc parents; Wilderness tiers 0–4 and their bounds;
  recharge totals at levels 70 and 99; the cremation success chart (200/256 at level 1, < 1 at 18,
  1.0 from 19, monotonic); powder/token/flag bounds; and the version-5 block — its exact 12 bytes,
  a full round trip through `capture`/`encode`/`decode`/`restore`, a version-4 stream still decoding
  with Prayer defaults, a corrupt tier byte decoding to defaults instead of failing, and a
  clock-skewed powder timer being dropped on its own without discarding the banked ecto-tokens.

## 10. Verification pass (adversarial review of `900c1e7`)

Two defects were found and fixed on top of `900c1e7`; every spot-check of the tables against the wiki
and the cache held.

| Defect | Fix |
|---|---|
| `Native950Prayer.recharge` returned "You already have full Prayer points." at the **Altar of War** whenever Prayer points were full, so a player with a drained Summoning pool got nothing. The pre-existing acceptance check could not see it: it drained Summoning from the default level 1 to 1, so "drained" and "restored" were the same number. | The "already full" short-circuit now also tests the Summoning deficit, and `restoreSummoning()` is driven from that one value. The acceptance program trains Summoning to 50 first, asserts an ordinary altar leaves it alone, and asserts the Altar of War restores it both with empty and with full Prayer points. Reverting the guard makes the program fail. |
| The version-5 block defaulted **all five** saved fields whenever any one of them was out of range. The powder expiry is the only field whose bound depends on the clock, so a backwards clock step could silently discard up to 2,555 banked ecto-tokens, the cremation unlock and the Wilderness tier along with it. | `Native950PrayerState.decodeSaved` clears the timer alone and re-validates; only a block that is still invalid without it decodes to the all-zero default. `Native950SkillProgress.decode` now calls that instead of catching the exception itself (one line shorter than before). Defaulting rather than throwing is kept, and is the right choice: `Native950SaveStore.decode` has no per-section fallback, so an `IOException` from this block would make the whole profile — inventory, bank, skills, appearance — unloadable, which is what the Dungeoneering fields do today. |

Regression runs (all exit 0): `Native950ExitUiAcceptance`, `Native950InventionRoutingAcceptance`,
`Native950SlayerAcceptance`, `Native950ToolbeltAcceptance`, `Native950FarmingConstructionAcceptance`
— these are the programs that touch `Native950SkillProgress`, `Native950SaveStore` or the router paths
this pass changed. `modern947.Native950SkillProgressTest` (run directly, since `s4_test` assumes the
`com.rs.game.player.client` package): `OK (11 tests)` after the offset repair described in § 6.

`Native950ProductionSecondPassAcceptance` still fails at the same place as the baseline
(`Make-all stringing failed full-backpack replacement`, line 35), one of the seven stale programs the
brief lists; it is Crafting's toolbelt assertion, not Prayer's, so it was not changed here. Its Prayer
assertions sit after that failure and therefore never run — the new acceptance program covers the same
routes (Offer menu, `Use` on altar, `Pray at`, cancellation, removed station) independently.

Line endings: `bash temp/skills4/check-eol.sh prayer` prints `0 rewritten file(s) found` before every
commit; all pre-existing CRLF files were edited in place.

## 8. Remaining gaps

Nothing from audit § A or § B is left unimplemented except the low-priority rows below; § C was
documented, not built, as the brief requires.

| Item | Status | Reason |
|---|---|---|
| Ectofuntus stairs / trapdoor / ladder / weathered wall (Agility 58) | not built | No native object-navigation handler exists at all; dev teleports reach every level. |
| Cleansing crystals 32615 (75 Prayer, 9,800 XP over 2 min) | not built | Needs the Corrupted Seren Stone object in the Hefin cathedral, which is outside the scanned scene areas; it was never probed, and no id may be guessed. |
| Ashes → incense sticks (7 Firemaking recipes with Prayer XP) | not built | Firemaking owns that production path; the ash ids and Prayer XP are listed in the audit § B5 for that owner. |
| Bonecrusher, Ectoplasmator, Dungeoneering necklaces, First age outfit, Dragon Rider amulet | not built | Equipment/drop effects; needs a verified equipment-effect port. |
| Powder of pulverising 52804 (grind all at once) | not built | Low priority; the grinder's auto mode already grinds a whole backpack. |
| Prayer book, curses, drain rates and prayer effects | not built (audit C1) | The 950 interfaces 1458/1457/1890 exist in cache index 3 but the engine's `IComponentDefinitions` decoder throws `IllegalStateException: if1` on them, `ui-bindings-950.json` has no prayer-book component or cs2 evidence, and nothing routes prayer-button packets. Enums 6759/6760 give names, levels and tiers and are ready for whoever binds the book; drain rates must come from the wiki because struct params 8114/8115 are not drain values. |
| POH chapel altars / burners, Fort Forinthry chapel tiers | not built (audit C2, C3) | House instancing and Fort construction subsystems do not exist. |
| Wilderness achievement tiers, Seers +20 headband, Falador elite Zaros altar 55340, Morytania tasks | not built (audit C4) | No achievement/task-set system; the chaos altar exposes the tier as saved local state instead. |
| Prayer urns, Dungeoneering ×4 altars, GWD altars, Soul Wars / Pest Control XP | not built (audit C7, C9) | Other skills' or unported minigame subsystems; no native urn pipeline exists. |
| Prayer-restoring potions | not built (audit C8) | Herblore/consumables owner. |

## 9. Commits

```
75ecd66 prayer: fourth-pass audit report, cache evidence and audit probe
583713c prayer: audit second sitting - dump scan exclusions, Morningstar/Magic stick 257 XP fix, urns, extra probe
979db7b prayer: keep worktree .gitignore untracked
c420a25 prayer: cache-verified remains/altar tables, Ectofuntus, powder of burials, cremation, dev routes
6170a69 prayer: restore baseline line endings on 1 file(s)
d1d7d9e prayer: keep the cache-less unit-test offering route working and assert the 950 base XP
05b9fb9 prayer: make the shared skill-progress offsets start-relative
01a8a5c prayer: JUnit cover for the tables, cremation chart, bounded state and the version-5 block
33b2de6 prayer: fourth-pass acceptance covering every remains row, altar kind, the Ectofuntus, cremation and the powder
e86fc67 prayer: acceptance cover for Use-on-altar and a removed altar
1c41aae prayer: verify the Prayer cache bindings in the shared 950 preflight
5f9cd48 prayer: add the Nature Grotto altar (+20 points, Pray-at spelling)
```
