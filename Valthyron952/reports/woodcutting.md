# Woodcutting — fourth skill pass (revision 950)

Implementation report for the audit in `reports/woodcutting-audit.md`. Every path below is relative
to the worktree `temp/skills4/wt/woodcutting`. Branch `skill/woodcutting`, baseline `c1c2df5`.

---

## 1. Sources

### Wiki (RS3, `https://runescape.wiki/w/<Title>`)

Woodcutting, Woodcutting/Level up table, Woodcutting#Mechanics, Module:SkillUtils,
Module:SkillUtils/TreeData, Module:SkillUtils/HatchetData, Hatchets, Tree, Dead tree, Evergreen,
Oak, Willow, Teak, Maple Tree, Hollow tree, Achey Tree, Acadia tree, Arctic Pine, Eucalyptus tree,
Mahogany, Choking ivy, Creeping ivy, Yew, Magic tree, Elder tree, Bamboo (tree), Eternal magic tree,
Tree stump, Bird's nests, Bird's nest (seeds), Bird's nest (ring), Template:Obtaining bird's nests,
Wood box, Template:Wood box types, Inferno adze, Dragon hatchet, Crystal hatchet, Imcando hatchet,
Logs. Raw wikitext is cached under `temp/skills4/wiki/woodcutting/`. Each number is cited beside its
row in section 3 and in the header comment of the table file that carries it.

### Cache (read-only `<project>\cache`)

* Audit-stage probes and their decoded output: `reports/woodcutting-probe/` (`WoodcuttingAuditProbe.java`,
  `LocTypeProbe.java`, `items-950.txt`, `objects-choppable-950.txt`, `objects-candidates-950.txt`,
  `transform-parents-950.txt`, `map-placements-950.txt`, `map-main-surface-950.txt`,
  `sequences-950.txt`, `varbits-950.txt`).
* New pin generator: `tools/Native950WoodcuttingPinProbe.java` (hashes the raw definition bytes and
  prints `<kind>.<id>=<sha256>` lines). It produced `resources/native950/woodcutting-fourthpass-950.properties`
  (401 pins + varp 3881 = 402 entries: 272 objects, 79 items, 40 sequences, 10 varbits, 1 varp).
  *Honesty note (verify stage):* the **varp** row is a weak pin. Every varp file in index 2 archive 60
  of this cache hashes to the same value — `varp.3881` here carries the identical
  `08adc6c8…b73df` that `farming-construction-assets-950.properties` already records for varps
  12/13/14/16/23 — so it proves the archive is present, not which varp it is. The elder binding's
  real identity check is the varbit: `verifyCacheBindings()` decodes each of 20594…20603 and
  requires `bit.baseVar == 3881`, and those ten varbit files do hash distinctly.
* Name lists cross-checked against `dumps/objects.txt` and `dumps/items.txt`.

---

## 2. What was built

### 2.1 New skill-owned data (`resources/native950/`)

| File | Content |
|---|---|
| `woodcutting-trees-950.tsv` | 18 tree families: level, XP×10, wiki `chance`×10000, `ratio`×10000, fell/256, respawn min/max ticks, log id, nest flag, option text, flags. |
| `woodcutting-tree-objects-950.tsv` | 216 rows, one per choppable loc id actually placed in the shipped 950 map, with its family, its stump loc, plus the cache name and footprint for re-verification. |
| `woodcutting-elder-950.tsv` | The ten placed elder-tree transform parents (87512…87530), their varbit (20594…20603) and their two children (87508 full / 87509 branchless). |
| `woodcutting-hatchets-950.tsv` | 20 hatchets: level (item param 771), cutting power (485), default chop sequence (8827), Lumberjack override (8835), belt flag, proficiency level/bonus. |
| `woodcutting-nests-950.tsv` | Bird's nest type weights, the seeds table (per 1000) and the ring table (per 100), plus each egg nest's fixed Search reward. |
| `woodcutting-woodboxes-950.tsv` | 11 wood boxes: level (2645), highest storable tree level (8836), base capacity, named log (2655). |
| `woodcutting-fourthpass-950.properties` | SHA-256 pins for every id above. `woodcutting-assets-950.properties` (third pass) is untouched. |

### 2.2 New classes (`game/com/rs/game/player/client/`)

* `Native950WoodcuttingAssets` — pin loader (`item` 19/8, `object` 16/8, `sequence` 20/7,
  `varbit` index 2 archive 69, `varp` index 2 archive 60) and TSV reader.
* `Native950WoodcuttingTables` — the family / loc / elder / hatchet / nest / wood box tables and
  their cache re-verification (`verify()`).
* `Native950WoodcuttingRates` — the wiki success mechanic in pure integer arithmetic.
* `Native950ElderTrees` — per-character elder-tree window and varbit publication.
* `Native950WoodcuttingItems` — bird's nest drop/Search tables, wood box fill/inspect/empty, the
  item entries for logs, bark, nests and boxes, and the version-5 save snapshot.
* `Native950WoodcuttingAcceptance` — the new acceptance program.

### 2.3 Changed files

| File | Change |
|---|---|
| `game/…/Native950Woodcutting.java` | CRLF line endings restored (the file is natively 100 % CRLF; an accidental whole-file normalisation to LF had inflated the diff to 339/143 — it is now 209/13, which is the real change). Loc-id admission (`row`), transform-parent (elder) resolution, wall-loc reach for the ivy families, `bestHatchet`, the default chop animation, `beltSupported`, extended `itemEntry`, `verifyCacheBindings()`. Old signatures (`isTree`, `start`, `definition(WorldObject)`, `definition(String,String[])`, `current`, `inReach`, `bestAxe`, `animation(AxeDef)`, `validStump(TreeDefinitions)`, `itemEntry`) all kept. |
| `content/…/woodcutting/Woodcutting.java` | Native branch only: row-driven level/XP/produce/felling/respawn/stump, wiki roll, bird's nest roll on every attempt, hollow-tree bark, inferno-adze burn, elder cycle, eternal-magic timed life. The legacy 910 branch is untouched apart from three `if (player.isNative950())` guards on the old elder helpers. |
| `content/…/woodcutting/AxeDef.java`, `WoodcuttingDefinitions.java` (`HatchetDefinitions`) | Hatchet levels and cutting powers corrected to the wiki/cache values (audit A12, A13). Line endings preserved byte-for-byte: both files are natively **mixed** CRLF/LF (AxeDef 19 CR / 55 LF, WoodcuttingDefinitions 134 CR / 152 LF at the baseline), and the head blobs keep that mix (AxeDef 21/57 — the two added comment lines only; WoodcuttingDefinitions 134/152 unchanged), so `git diff` reports only 13/11 and 9/9 changed lines. |
| `game/…/Native950Interactions.java` | Three lines: `skillOption` now asks `Native950Woodcutting.accepts(player,object,option)` (covers `Chop down`, `Chop`, `Cut down` and the elder parents); the dispatch uses `isTree(player,object)`; one backpack branch for nest/wood box options and one wood-box `Empty` branch placed before the `bankOpen` rejection. |
| `game/…/Native950Toolbelt.java` | One line: the hatchet row now asks `Native950Woodcutting.beltSupported(id)`. |
| `game/…/Native950SkillProgress.java` | Version 5 with a clearly delimited trailing wood box block (section 5). |
| `game/…/Native950DevelopmentCommands.java` | `;;nxt woodcutting <spot>` with 17 destinations, all sampled from real map placements. |
| `resources/native950/ui-bindings-950.json` | One entry: varp 3881 declared so the elder-tree varbits reach the client. |
| `game/…/Native950SkillingAcceptance.java` | Baseline repair: the tool-less scenario now empties the tool belt too (section 6). |
| `tests/modern947/Native950SkillProgressTest.java` | One line: the hard-coded tail offset now accounts for the version-5 trailing short. |

---

## 3. Audit items: what changed, with evidence

### 3.1 Inaccuracies (audit section A)

| # | Item | Was | Now | Evidence |
|---|---|---|---|---|
| A1–A8 | Oak/willow/teak/maple/mahogany/yew/magic/elder levels and XP | 15/30/35/45/50/60/175, 75/250, elder 325 | 10, 20, 30, 40, 60, 70/187.5, 80/365, elder 425 | `woodcutting-trees-950.tsv`; wiki Module:SkillUtils/TreeData + each tree page; wood-spirit item param 7832 (54916=10, 54917=20, 54918=30, 54919=40, 54921=60, 54922=70, 54923=80) corroborates the levels |
| A9 | Elder trees unreachable (admission rejected `transforms != null`) | never choppable | reachable through the ten placed parents | `Native950Woodcutting.row` + `Native950ElderTrees`; probe `transform-parents-950.txt` (87512→[87508,87509], varbit 20594) and `map-main-surface-950.txt` |
| A10 | Success formula (doubles, `/255`, level capped at 99) | approximated | the wiki integer formula in 1/10000 units, `(roll+1)/2560000`, `Math.floorDiv`, level to 120 | `Native950WoodcuttingRates`; 15 published fixtures asserted in both the acceptance and `Native950WoodcuttingTablesTest` |
| A11 | Tree base chance / ratio | Tree 80/2.0, oak 45, willow 30, teak 30, maple 16, mahogany 16, ivy 14, magic 3/3.5, elder 3/3.5, bamboo 18 | 64/31250, 32, 16, 15, 12.5, 9.5, ivy 7/18500, magic 3/31250, elder 2.5/31250, bamboo 9/15000 | TreeData module; `woodcutting-trees-950.tsv` |
| A12 | Hatchet power | mithril 400, adamant 500, rune 600, dragon 700, adze 700, crystal 800 | 420, 525, 630, 800, 800, 910 | item param 485 in `items-950.txt`; identical to HatchetData |
| A13 | Legacy hatchet levels | steel 6, black 11, mithril 21, adamant 31, rune 41, dragon/adze 61, crystal 71 | 20, 25, 30, 40, 50, 60, 70 (iron 10) | item param 771; wiki Hatchets |
| A14 | Normal tree respawn | 8 ticks (4.8 s) | 60–100 ticks (36–60 s), rolled per depletion | `Tree` page body ("The tree respawns between 36–60 seconds, randomly"). The `Tree` infobox `time` field disagrees, giving 35.4–58.8 s (59–98 ticks); the body's clean tick range is used and the disagreement is recorded |
| A15 | Oak/willow/teak/maple/mahogany respawn | 9 / 30.6 / 30.6 / 43.2 / 43.2 s | 22 ticks (13.2 s) each | each tree infobox |
| A16 | Yew / magic respawn | 56.4 / 72.6 s | 25 ticks (15 s) / 22 ticks (13.2 s) | Yew, Magic tree infoboxes (the magic-tree body text still says "3 minutes"; the infobox value is used — stated approximation) |
| A17 | Stump identity and footprint | 1341 under 3×3 oaks and yews, 31057 under 2×2 maples, 12733 under 1×1 dead trees | per-loc stump with a matching footprint (oak 38731→38736, 38732→38739; yew 38755→38758; teak 9036→9037; maple 51843→54766; mahogany 70075→70080…; acadia 109001→109002…; arctic pine 70057→70059; eucalyptus 70066→70067, 70068→70070, 70071→70073; magic 63176→63179; eternal 131907→131908; evergreen 54787→57931, 54778→54783; creeping ivy →137018/137019; choking ivy →46319/46321/46323/46325, 66675/66677/66679) | `objects-candidates-950.txt` sizes; `Native950WoodcuttingTables.verify()` refuses any stump whose footprint differs from its tree |
| A18 | Elder stump / respawn | stump 37824, 150-tick respawn, fell 0 | no stump: the per-character varbit flips to the branchless child 87509 for ten minutes | wiki Elder tree; `Native950ElderTrees` |
| A19 | Chop animation | the cosmetic Lumberjack override (param 8835) on every swing | the hatchet's own default chop sequence (param 8827) | `items-950.txt`; `Native950Woodcutting.animation(Hatchet)` re-checks 8827 against the pinned sequence |
| A20 | Toolbelt hatchets | only the ten `AxeDef` ids | every beltable hatchet row (adds 58073, 58075, 58077, 54890, 58079, 58244, 58081, 58247) | `toolbelt-950.json` row base 1351; `Native950Toolbelt.skillSupported` → `beltSupported` |
| A21 | Ivy unreachable | `IVY` row existed but ivy locs are wall shapes and required a log item | choking ivy (68 / 332.5) and creeping ivy (35 / 162.5) chop for XP with no item | `Native950Woodcutting.shapeAllowed` + `wallReach`; acceptance chops the real Varrock-palace ivy |
| A22 | Bamboo | 90 / 202.5, base 18 / ratio 3.125, 30-tick respawn | 90 / 202.5, chance 9 / ratio 15000, fell 8 | TreeData |
| A23 | Legacy bird's nest drop (2 % per log, ring never awarded) | legacy only | the native path has its own nest roll on every attempt with the full type/seed/ring tables | `Native950WoodcuttingItems`; the legacy `BirdNests` helper is untouched |
| A24 | Cursed magic XP | 250 | not implemented (quest instance, audit section C) | — |

### 3.2 Missing content (audit section B)

| # | Item | Status |
|---|---|---|
| B1 | Data-driven tree table | done — 18 families × 216 locs |
| B2 | Wiki success formula | done — `Native950WoodcuttingRates`, 4-tick cadence kept |
| B3 | Elder trees through the transform parents | done — parents 87512…87530, varbits 20594…20603, 5 min active / 10 min regrow |
| B4 | Acadia (50 / 80 / 40285, option `Cut down`) | done — locs 109001/109003/109005/109007 |
| B5 | Choking ivy (68 / 332.5, no logs, 38.4 s) | done — locs 470/670/673/675, 46318–46324, 66674–66678, 86561–86564, 92444 |
| B6 | Creeping ivy (35 / 162.5, 33 s) | done — locs 137012…137017 |
| B7 | Arctic pine (54 / 145 / 10810) | done — loc 70057 |
| B8 | Eucalyptus (58 / 165 / 12581) | done — locs 70066/70068/70071 |
| B9 | Achey tree (1 / 25 / 2862, option `Chop`) | done — locs 2023/69554/69556 |
| B10 | Hollow tree (45 / 82.5, bark 3239 + 275 XP) | done — locs 2289/4060, bark on a secondary roll (approximation, section 7) |
| B11 | Dying / swamp / extra "Tree" and "Dead tree" ids | done — 107 normal-tree locs and every dead/dying/swamp loc that is placed in the map |
| B12 | New hatchet tiers | done — orikalkum, necronium, bane, imcando, elder rune, ember and glade, primal, bloom and blight, dwarven army axe, blessed hatchet, plus the level-106 proficiency step |
| B13 | Inferno adze auto-burn | done — 1/3 of successful logs are incinerated for the log's Firemaking base XP instead of being kept; never on ivy or bark |
| B14 | Bird's nests in the native path | done — a roll on every attempt for the nest-dropping families, a two-minute private ground item, `Search` / `Search-all` with the wiki seed and ring tables |
| B15 | Wood boxes | done — 11 tiers, `Fill` / `Inspect` in the backpack, `Empty` only with a bank open, per-log capacity + 10 per milestone level, 30 item types, saved in the version-5 block |
| B16 | Eternal magic tree (100 / 635 / 58250) | done except the client UI — the tree's shared five-minute life is tracked per tile and then leaves stump 131908 for 199 ticks (119.4 s). The on-tree progress bar and the `Identify` option are not bound |
| B17 | Bamboo | done — loc 104007, stump 104008 |
| B18 | Prifddinas magic/yew/ivy (plane 1) | done — locs 92440, 92442, 92444 |
| B19 | `;;nxt woodcutting` teleports | done — 17 spots |
| B20 | Skillchompas | not implemented (audit priority low; not ordinary training) |
| B21 | Lumberjack outfit XP | not implemented — an XP multiplier would break the brief's "base XP passed to `addXp` must equal the wiki base XP" rule; the legacy `Woodcutting.woodcuttingSet` helper is untouched |
| B22 | Special teak / mahogany logs | not implemented — the wiki gives no rate |

### 3.3 Out of reach (audit section C) — documented, not built

Golden bamboo (generated Uncharted Isles), crystal tree (world-timer rotation + instances), cursed
magic tree (Spirit Realm), blisterwood and bloodwood (quest varbits), overgrown idols and jungle
vines (vine state machine), the whole Woodcutters' Grove tier system (bird's nest+ / Imcando
fragments / wood spirits from nests / auto-pickup), the eternal magic progress bar and
Lumberjack's Intuition, and every optional buff system (perks, auras, sentinel outfits, scrimshaws,
Brooch of the Gods, Ring of Whispers, beaver familiar, juju potions, urns, Seer's headband, incense).
The wiki formulas for those modifiers are recorded in `reports/woodcutting-audit.md` section 2.1 for
whoever ports them.

---

## 4. The success mechanic as implemented

`Native950WoodcuttingRates`, exactly as `Module:SkillUtils` documents it:

```
chop  = family.chance10000                      (tree chance × 10000)
low   = chop + floorDiv(floorDiv(chop,2) × (max(100,power) − 100), 100)
high  = floorDiv(low × family.ratio10000, 10000)
roll  = floorDiv(low × (99 − level), 98) + floorDiv(high × (level − 1), 98)
P     = min(1, (roll + 1) / 2 560 000)
```

* `level` is the visible (boosted) Woodcutting level and is **not** capped at 99 — above 99 the first
  term goes negative, so every division is a true floor (`Math.floorDiv`), not Java's truncation.
  Truncation would have produced 764191 instead of the published 764190 for the level-110 fixture.
  Woodcutting's own maximum is **110** (`Woodcutting`: "Maximum level increased from 99 to 110";
  `Woodcutting/Level up table`: `maxlevel = 110`), not 120. `Native950WoodcuttingRates.roll` clamps
  the *visible* level to 1..120 purely as a defensive ceiling so that a boost above the 110 cap still
  scales instead of overflowing; the clamp never binds at any reachable level.
* `power` is item param 485, plus 20 for primal and bloom-and-blight at level 106 (wiki: Hatchets).
* Attempt cadence is four ticks for every tree, unchanged.
* All fifteen recomputed fixtures from the audit (`reports/woodcutting-audit.md` D3) are asserted in
  `Native950WoodcuttingTablesTest.wikiSuccessFormulaMatchesEveryPublishedFixture` and again in the
  acceptance program.

---

## 5. Persistence

`Native950SkillProgress` now writes **version 5**. Versions 1–4 still decode unchanged; the new
block is appended at the very end of `encode()` and read at the very end of `decode()`, delimited by
`--- version 5, fourth skill pass: Woodcutting wood boxes ---` comments.

Exact bytes appended after the version-4 toolbelt block:

```
u16  length        the number of ints that follow (0 when no box holds anything; refused above 4096)
i32 × length       a flat list, repeated per non-empty wood box:
                     i32 boxId        must be one of the 11 rows of woodcutting-woodboxes-950.tsv,
                                      strictly ascending
                     i32 typeCount    1..30 (the retail limit of stored item types)
                     typeCount × ( i32 itemId, i32 amount )
                                      itemId strictly ascending and storable in that box
                                      (a log whose family level < the box's param 8836, or a
                                      bird's nest); amount 1..baseCapacity+110
```

`Native950WoodcuttingItems.validateSnapshot` enforces every bound and throws
`IllegalArgumentException` on anything it could not have written (the same contract, and the same
unchecked exception type, as the version-4 `Native950Toolbelt.validateSnapshot` it sits beside);
`capture`/`restore` were extended with one call each. The `null`/empty snapshot returns immediately
**before** the table lookup, deliberately: `Native950SkillProgress.EMPTY` validates an empty array
during its own class initialisation and every version 1-4 save decodes to one, so consulting
`Native950WoodcuttingTables` on that path would have made the whole save subsystem depend on this
skill's TSV resources loading.

Verified by probe against this build: versions 1, 2, 3 and 4 all decode with their excavation,
toolbelt and dungeon fields intact and an empty wood box block, and re-encode as version 5; version
0 and version 6 are refused; and 21 malformed or hostile version-5 shapes are all rejected —
truncated header, truncated contents, unknown/negative/zero box id, descending or duplicate box ids,
`typeCount` of 0, negative, 31, `Integer.MAX_VALUE` and `Integer.MIN_VALUE`, `amount` of 0, negative,
over `maximumCapacity()` and `Integer.MAX_VALUE`, a non-storable item, a log above the box tier,
descending or duplicate item ids, a negative item id, a 685-int block (one over the validator bound)
and a 4096-int block (the decoder's own ceiling), plus a 65535-int length field which the decoder
refuses before allocating. An empty backpack of boxes costs two bytes. No player file was written or
migrated. Elder-tree and eternal-magic timers are deliberately **not** persisted (the wiki says the
elder regrow is tracked in logged-in time only), so they reset on logout — stated in section 7.

---

## 6. Tests and exact commands

All commands were run from `temp/skills4/wt/woodcutting` after
`source <project>/temp/skills4/tools.sh`.

| Command | Result |
|---|---|
| `s4_compile woodcutting` | exit 0, zero errors |
| `s4_run woodcutting com.rs.game.player.client.Native950WoodcuttingAcceptance` | **PASS** — `PASS Woodcutting: 18 families, 216 verified locs, 20 hatchets, <n> checks.` The check count is run-dependent (the live chops loop until a random success), e.g. 26331 / 26973 on two consecutive runs; the three leading figures are the fixed ones. |
| `s4_run woodcutting com.rs.game.player.client.Native950SkillingAcceptance` | **PASS** (fails on the unchanged baseline — repaired, see below) |
| `s4_run woodcutting com.rs.game.player.client.Native950ToolbeltAcceptance` | **PASS** — 58 checks |
| `s4_run woodcutting com.rs.game.player.client.Native950ThievingHunterAcceptance` | **PASS** (uses `Native950Woodcutting.current`) |
| `s4_run woodcutting com.rs.game.player.client.Native950FishingCookingAcceptance` | FAIL at `Fishing started without tool` — the pre-existing baseline failure owned by Fishing, unchanged |
| `s4_run woodcutting com.rs.game.player.client.Native950MiningAcceptance` | FAIL at `No-pickaxe rock yielded ore` — pre-existing baseline failure owned by Mining, unchanged |
| `s4_run woodcutting com.rs.game.player.client.Native950ProductionAcceptance` | FAIL at `Make5 must stop after three logs and retain knife` — pre-existing baseline failure owned by Production, unchanged |
| `s4_test woodcutting Native950WoodcuttingTest Native950WoodcuttingTablesTest` | **OK (18 tests)** |
| `modern947.Native950SkillProgressTest` (run directly; it is in package `modern947`, which `s4_test` cannot address) | **OK (11 tests)** |
| `modern947.{Native950BindingsTest, Native950BootstrapTest, Native950DevelopmentCommandsTest, Native950StatsUiTest, Native950ClassScanTest}` | 46/47 OK. The single failure is `Native950ClassScanTest.getClassesLoadsEveryScannedNameOnce` ("duplicate class from the directory and jar passes: `com.rs.game.npc.combat.impl.AbbysalTitanCombat`"), an artefact of running the scan against the `out/woodcutting` directory while a jar is also on the classpath — unrelated to Woodcutting |

### 6.1 Verify stage — independently re-run after the two corrections in section 7 (17/17b)

| Command | Result |
|---|---|
| `s4_compile woodcutting` | exit 0, zero errors |
| `s4_run woodcutting …Native950WoodcuttingAcceptance` | **PASS** — `18 families, 216 verified locs, 20 hatchets, 26316 checks` |
| `s4_run woodcutting …Native950SkillingAcceptance` | **PASS** (baseline `exitCode 1` in `temp/skills4/baseline-acceptance-batch.json`; repaired) |
| `s4_run woodcutting …Native950ToolbeltAcceptance` | **PASS** — 58 checks |
| `s4_test woodcutting Native950WoodcuttingTest Native950WoodcuttingTablesTest` | **OK (18 tests)** |
| `modern947.{Native950SkillProgressTest, Native950SaveStoreTest, Native950SkillModelTest, Native950DevelopmentCommandsTest, Native950BindingsTest, Native950ActionRouterTest}` | **OK (99 tests)** |
| `s4_test woodcutting Native950DevelopmentCommandWireTest` | **OK (2 tests)** |
| `s4_run woodcutting …Native950ThievingHunterAcceptance` | **PASS** (uses `Native950Woodcutting.current`) |
| `s4_run woodcutting …Native950{FishingCooking, Mining, Production}Acceptance` | FAIL at `Fishing started without tool` / `No-pickaxe rock yielded ore` / `Make5 must stop after three logs and retain knife` — byte-for-byte the brief's known-stale baseline failures (`exitCode 1` for all three in `baseline-acceptance-batch.json`), owned by Fishing, Mining and Production; nothing in this branch changed them |
| `bash temp/skills4/check-eol.sh woodcutting` | `0 rewritten file(s) found` |

Two independent verify-stage probes (sources under `temp/skills4/out/woodcutting-probe-src/`, not committed):

* `WcVerifyProbe` re-reads the six TSVs straight off disk and re-checks them against the cache:
  all 20 hatchets (name + params 771/485/8827/8835), all 11 wood boxes (name + 2645/8836/2655),
  all 10 elder parents (`transforms`, `configFileId`, `baseVar` 3881, bits 0..9) and all 216 loc
  rows (name, `sizeX`x`sizeY`, `transforms == null`, stump loaded with a matching footprint).
  **0 mismatches.** It also confirmed that no stump id in the table is itself admitted as a
  choppable loc (the 46 distinct stump ids and the 216 tree ids are disjoint).
* `WcHostileProbe` throws 44 adversarial shapes at the version-5 block: 30 at
  `validateSnapshot` (685- and 4096-int arrays, negative / zero / `MIN_VALUE` / `MAX_VALUE` /
  unknown box ids, descending and duplicate box ids, `typeCount` 0 / negative / 31 /
  `MAX_VALUE` / `MIN_VALUE`, three truncation shapes, `amount` 0 / negative / `MAX_VALUE` /
  one over `maximumCapacity()`, negative item id, non-storable item, a log above the box tier,
  descending and duplicate item ids) and 14 at the decoder (u16 lengths 65535 / 4097 / 4096 / 700,
  well-formed 700- and 4096-int payloads, versions 0 / 6 / -1). **Every one refused, none
  overflowed**, and `validateSnapshot` was confirmed to return a defensive copy. The 15 wiki
  formula fixtures were also recomputed outside Java, straight from `Module:SkillUtils`; all 15
  matched, and the truncating-division variant of the level-110 fixture gives 764191 instead of
  764190, which is the concrete reason `Math.floorDiv` is required.

### Baseline repair (`Native950SkillingAcceptance`)

The brief's known-stale assertion `"No-tool tree yielded a log"` failed because the toolbelt milestone
supplies a free bronze hatchet. The scenario now clears the belt (`Native950Toolbelt.state(player).clear()`)
before the tool-less chop and restores it afterwards (`Native950Toolbelt.restore(player,new int[0])`,
re-checked with `Native950Toolbelt.has(player,1351)`). No gameplay was changed and every other
assertion in that program is untouched.

### What the new acceptance program covers

Static (no world): family count and the wiki level/XP of all 16 named families, every level band from
1 to 100 having a family, all 216 loc rows loading with a matching cache name and footprint, every
stump footprint equal to its tree's, the wood box capacity curve, and the 15 formula fixtures.

Live (embedded channel, original ActionManager, engine ticks): the free belt hatchet at level 1; tier
selection by cutting power at 60/70/100 with the level gates and the level-106 proficiency; the default
chop sequence and belt admission of all 20 hatchets; one complete encrypted `Chop down` → collision
approach → logs → wiki XP → correct stump → ≥55-tick respawn → stale-object refusal → walking
cancellation with no XP → full-backpack refusal on a real map tree; then, for oak, willow, teak, maple,
acadia (`Cut down`), arctic pine, eucalyptus, mahogany, yew, magic, bamboo, eternal magic, achey
(`Chop`), hollow and creeping ivy: admission, option routing, the level gate one level below the
requirement, and a live chop asserting the wiki XP and the expected produce (or no item for ivy);
choking ivy on the real Varrock-palace wall loc; the elder tree through parent 87528 with varbit 20602
flipping to the branchless child, the refusal while regrowing and the return to the full tree; the
bird's nest tables, the ground drop and the `Search` exchange; wood box fill/capacity/inspect and the
bank-only empty; and the version-5 save round trip with two rejected invalid snapshots.

---

## 7. Approximations and local decisions — stated plainly

1. **Bird's nest base rate — 1/256 per chop attempt.** The wiki documents the modifiers but never
   the base rate. 1/256 is the long-standing community figure; it is a single constant
   (`Native950WoodcuttingItems.NEST_DENOMINATOR`). The *timing* is wiki-verified: a nest "may
   randomly fall out next to the player on any chop attempt (successful or not)"
   (`Template:Obtaining bird's nests`), which is why `rollNest` runs before the success branch, and
   it "disappear[s] after 2 minutes" (`NEST_GROUND_SECONDS = 120`).
1b. **Which families drop nests is a data choice, not a wiki citation.** `woodcutting-trees-950.tsv`
   sets `nests = 0` for `tree`, `achey` and `bamboo` and `nests = 1` for the other fifteen. The wiki
   only says "most trees or ivy" and defers the list to an SMW drop-sources listing that the raw
   wikitext and the `action=ask` API do not expose; the per-tree `DropsLineWC` tables on `Tree` and
   `Oak` list no nest at all, so they cannot settle it either. Excluding the normal tree in
   particular is unverified and should be re-checked against a rendered drop-sources listing.
2. **Bird's nest type split — 635 / 325 / 40 per 1000 (seeds / ring / egg).** The `Bird's nests` page
   renders this as a client-side `DataTable` that neither the raw wikitext nor the parse API exposes,
   and the backend was unreachable (HTTP 502) during the audit. The seeds table (per 1000) and the
   ring table (per 100) *are* verified from the raw drop rows.
3. **Egg-nest colour split — even thirds** (13/13/14 per 1000). Not documented anywhere.
4. **Hollow-tree bark — 1/3 of successful cuts** give bark 3239 and 275 XP instead of 82.5. The wiki
   gives no rate: the `Hollow tree` page says a cut "will either give 82.5 experience, or bark and
   275 experience … The former is much more common", and the drop row rarity for `Bark` is
   "Uncommon" — so the *no-bark* 82.5 XP outcome is the common one and bark is the rarer of the two.
   1/3 respects that ordering but is only a guess at its size; "Uncommon" suggests bark is in fact
   rarer than 1/3. The XP value 275 comes from the `Hollow tree` page (the `Woodcutting` page says
   357.7 — both are recorded, the item page value is used).
5. **Inferno adze burn — 1/3 of successful logs** ("roughly 30 %", `Woodcutting#Types of hatchets`).
   The Firemaking XP awarded is the log's own base XP from the Firemaking `Log` table, unmodified.
6. **Unstated respawns.** Achey, hollow and bamboo have no published respawn time; they reuse their
   family's value (normal-tree 36–60 s for achey, 13.2 s for hollow and bamboo) and are marked
   `approxRespawn` in `woodcutting-trees-950.tsv`. Achey also has `fell = -1` in TreeData
   ("the standard tree felling mechanic does not apply") with nothing else documented, so it uses the
   normal-tree 96/256 felling roll — marked `approxFell`.
7. **Magic tree respawn.** 13.2 s from the infobox is used; the page body still says "3 minutes".
8. **Stump pairings.** Wiki- or transform-verified: oak 38736/38739, yew 38758, teak 9037 (transform
   82058), maple 54766, evergreen 54783/57931, arctic pine 70059, eternal magic 131908, creeping ivy
   137018/137019, choking ivy 46319/46321/46323/46325 and 66675/66677/66679. Size-matched only
   (documented guesses): the generic 1×1/2×2/3×3 Tree stumps 1341/12733/54783 for unlisted normal,
   dead, dying and swamp trees; 1342 for the 2×2 achey trees; 46319 for the Falador, Varrock-palace
   and Prifddinas choking ivy; 66675 for Prifddinas "Ivy" 92444; 70062/70065/79814/69140/47595/47597/
   47599/47601 for their adjacent-id trees. Every one of them is still refused at startup unless its
   footprint matches its tree's exactly.
9. **Elder and eternal-magic timers are not persisted — and this is more generous than retail.**
   The elder five-minute window and ten-minute regrow live in temporary attributes and reset on
   logout, as in the third pass. The wiki is explicit that retail does *not* do this: "This is
   tracked through in-game time, so lobbying or logging out will not advance the timer" (`Elder
   tree`) — retail preserves the remaining regrow across a logout, whereas this port discards it, so
   a character can refresh an elder tree by logging out. Persisting it was dropped from the plan and
   is the honest gap; it needs a version-5 field of its own. The eternal magic tree's shared
   five-minute life is keyed by tile in a static map inside `Native950Woodcutting` and is likewise not
   persisted; its on-tree progress bar and `Identify` option are client UI with no bound interface.
10. **Access gates are not enforced.** The Fremennik Isles (arctic pine), Hardwood Grove trading
    sticks, Menaphos reputation and the Prifddinas city gate are not checked; the trees are choppable
    wherever the map places them.
11. **Blessed hatchet power.** The wiki lists it as power tier 1 (100); the 950 cache says param
    485 = 420. Per the brief, the cache value is retail for this revision and is what the table uses.
    Both are recorded here.
12. **Wall-loc reach.** The engine's `ObjectStrategy` targets a wall decoration's own tile, which
    `Native950Mining.inReach` can never satisfy (it requires "adjacent but not on the loc"). A narrow
    relaxation in `Native950Woodcutting.wallReach` lets the ivy families be chopped from a tile within
    one square whose route completes with length 0 and is not an alternative. It applies only to loc
    types 0–9 whose table row is `choking_ivy` or `creeping_ivy`; nothing else changed.
13. **Sacred / volatile clay hatchets (14108 / 14100 / 29663 / 29655) are not in the hatchet table.**
    Their Lumberjack sequence 17095 and default sequences 12324/12325 were not covered by the audit's
    sequence probe, so they could not be pinned; they are Stealing Creation minigame rewards and not
    ordinary training. Everything else in the audit's hatchet list is present.
14. **The empty bird's nest `Grind` option is left to the production/Herblore registry** — item 6693's
    params (`2640=9` Herblore, `2645=1`, `2655=5075`, `2697=10`) make it that skill's recipe, and this
    port does not award Herblore XP from Woodcutting code.
15. **The legacy 910 `TreeDefinitions` enum keeps its 2019 numbers.** Only the native path is
    reachable in this port, and the enum is shared outside this package by
    `game/com/rs/game/player/FarmingManager.java` (grown tree patches, via
    `TreeDefinitions.valueOf(...)` and `TreeDefinitions.FRUIT_TREES`),
    `core/com/rs/network/packet/impl/ObjectHandler.java` (the legacy object router) and
    `game/com/rs/game/player/bots/lumbridge/LumbridgeIronmanData.java`, so changing it would alter
    another skill's harvest values and collide at merge time. (Dungeoneering and Divination were
    named here in an earlier draft but in fact declare their *own* enums —
    `DungeoneeringTreeDefinitions` and the nested one in `DivineWoodcutting` — and are unaffected
    either way.) The corrected values live in `woodcutting-trees-950.tsv`; the enum is used by the
    native path only as a legacy label (`Native950Woodcutting.legacy`) and for one message-text
    choice (`TreeDefinitions.IVY == definitions` in `Woodcutting.start`) — no number from it is read
    on a native chop: level, XP, chance, ratio, felling, respawn and stump all come from the loc row,
    and `getWoodcuttingDelay` is a constant 4. The hatchet enums (`AxeDef`, `HatchetDefinitions`)
    *were* corrected. `AxeDef` is read only by this skill and two legacy D&D/quest chop actions
    (`eviltree/action/ChopAction`, `root_of_evil/ChopCarcassAction`). `HatchetDefinitions` is not
    exclusively ours: rows 10–20 (the Daemonheim hatchets, untouched) are read by Dungeoneering
    (`DungeonController`, `DungeoneeringToolbelt`, `FlowerRootsRoom`, `DungeoneeringWoodcutting`,
    all via `getHatchetDefinitions(player, true)`), and rows 0–9 — the surface hatchets whose levels
    this pass corrected — are also read by Divination's `DivineWoodcutting` via
    `getHatchetDefinitions(player, false)`. That is a deliberate, wiki/cache-correct change to a
    shared enum: a divine tree now needs the retail hatchet level (iron 10 rather than 1, rune 50
    rather than 41, and so on). No Dungeoneering row changed.
16. **Wood box stock is per box, not shared.** Retail: "Multiple wood boxes can be owned, but they
    all share the same stock of logs" (`Wood box`), and a bank empty deposits the whole shared
    stock. This port keys the stored contents by box id, so two boxes are two independent pools and
    `Empty` banks only the clicked box's. The version-5 block is shaped the same way; a shared-stock
    model would change that layout.
17. **`Fill` is not gated on a Woodcutting level.** *(Corrected by the verify stage.)* The
    implementation originally refused `Fill` below Woodcutting level ≥ item param 2645, but param
    2645 is the *Fletching* production level for creating the box (1/10/20/…/100) and the `Wood box`
    page documents no Woodcutting requirement to *use* one — only the tier limit in param 8836. The
    gate (and its wrong-skill message) was removed; only the per-type capacity still scales with the
    Woodcutting level.
17b. **Param 8836 is an exclusive ceiling, not an inclusive one.** *(Corrected by the verify stage.)*
    `storable()` originally read `family.level <= box.maxTreeLevel`, which let every box hold the
    next tier's logs (willow in the oak box, mahogany in the acadia box). `Template:Wood box types`
    refutes that: the basic Wood box has 8836 = 10 yet stores only Logs and Achey tree logs (level
    1), and the two multi-log rows settle the reading — the acadia box (60) holds exactly acadia 50,
    arctic pine 54 and eucalyptus 58, and the yew box (80) holds yew 70 and blisterwood 76. A strict
    `<` reproduces every row of that table and is what is implemented now.
18. **Bird's nests are storable unconditionally.** Retail only allows nests (and wood spirits and
    crystal geodes) in a wood box once the `Grove` has been upgraded, and only "bird's nests with
    items in them" — this port also accepts the empty nest 5075. The Grove tier system is audit
    section C (out of reach).
19. **Magic wood box base capacity 150.** `Template:Wood box types` is self-inconsistent for this
    row: its "Initial" cell says 160, but its "Level benefit" (260) and "Maximum" (290) cells, and
    the clean +10-per-tier progression of every other row, all imply 150. 150 is used.
20. **Creeping ivy borrows the Ivy row's chance and ratio (7 / 18500).** *(Added by the verify
    stage.)* `Creeping ivy` gives its level (35), XP (162.5), 33 s respawn and loc/stump ids, but
    `Module:SkillUtils/TreeData` has no creeping-ivy entry — only the level-68 `Ivy` row. The success
    chance and ratio are therefore assumed from the choking-ivy family. The audit records this
    (section 2.1, "not in TreeData; treat as Ivy family"); it belongs here too.
21. **Bamboo (37770) is storable in the Elder wood box.** *(Added by the verify stage.)*
    `Template:Wood box types` lists no box for bamboo at all. With the corrected `<` rule, its family
    level of 90 puts it under the elder box's ceiling of 100. Harmless but not wiki-backed.
22. **The seeds table omits the Money tree seed.** Its `Bird's nest (seeds)` drop row is rarity
    "Very rare" with no fraction, so it has no weight to give; the other fourteen rows sum to exactly
    1000/1000.
23. **A dropped nest is private for two minutes and then public for one more.** The wiki says the
    nest "will disappear after two minutes". `World.addGroundItem(..., hiddenTime = 120 s, type 0)`
    uses the engine's default 60 s public tail (the same call shape `Native950Firemaking` uses), so
    the nest turns public at 2 minutes and is removed at 3 rather than vanishing at 2.

---

## 8. Remaining gaps

* Audit C items (quest/instance/Grove/buff systems) — flagged, not built, listed in section 3.3.
* B20 skillchompas, B21 lumberjack outfit XP, B22 special teak/mahogany logs, A24 cursed magic tree.
* The eternal magic tree's progress bar, `Identify` option and Lumberjack's Intuition side effect
  need client interfaces that `ui-bindings-950.json` does not declare and that no cache evidence in
  `protocol-analysis/` covers.
* Wood boxes can only be emptied while the bank interface is open; a deposit box is not a bound
  surface in this port. Box *creation* is a Fletching recipe and stays with that skill (`;;item 54895`
  and friends for testing).
* `Native950ElderTrees.refresh(Player)` exists for a login/region resync but is not wired into the
  bootstrap: the default varp value 0 already shows full elder trees, and the per-character cycle
  never survives a logout, so there is nothing to resend at login today.
