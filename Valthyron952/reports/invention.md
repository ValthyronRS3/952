# Invention — fourth pass (skill 26, cap 120)

Worktree `temp/skills4/wt/invention`, branch `skill/invention`, baseline `c1c2df5`.
Specification: `reports/invention-audit.md` (the audit stage of this same pass, commit `0f1c7fa`, verified complete
before implementation started — sections 0–7, 22 inaccuracies, 22 missing items, 9 out-of-reach items).

Everything below is either read out of the read-only 950 cache by probe, read out of the shipped source, or cited
to a RuneScape Wiki page. Nothing was invented; every approximation is named in §7.

---

## 1. What this pass changed, in one table

| Audit item | Status | Where |
|---|---|---|
| A1 blueprint gate on manufacture | **fixed** | `Native950Invention.ManufactureAction.refusal`, `choices()` |
| A2 only 9 of 159 blueprints | **fixed** | `Native950InventionBlueprints`, `Native950InventionDiscovery` |
| A3/A4/A5/A6 broken `getBluePrintXpForLevel` | **fixed by replacement** | `resources/native950/invention-blueprints-950.tsv` |
| A7 only the Poor optimisation tier | **fixed** | six-tier board in `Native950InventionDiscovery` |
| A8 910 optimisation scored by wrong-slot count | **fixed** | `Project.score()` = Σ rank differences |
| A9 manufacture XP ignored output quantity | **fixed** | `ManufactureAction.processWithDelay` |
| A10 fixed 3-tick manufacture delay | **fixed** | param `5446` per recipe |
| A11 3-tick disassembly | **fixed** | `DISASSEMBLE_TICKS = 2` |
| A12 secondary XP only for skills 26/11 | **fixed** | `Native950Invention.engineSkill` (4, 7, 11, 14, 26, 27, 28) |
| A13 6 of 9 workbench objects | **fixed** | `STATIONS` now 8 (105544 has no options and stays out) |
| A14 10 of 14 divine energies | **fixed** | `resources/native950/invention-energies-950.tsv` |
| A15 junk reduction rounding | **fixed** | `Native950InventionResearch.effectiveJunk` truncates to 3 decimals |
| A16 junk roll precision | **documented approximation** | §7 |
| A17 "sometimes" specials roll separately | **documented approximation** | §7 |
| A18 Analyse ordering/wording | **fixed** | `Native950Invention.analyse` + `label()` |
| A19 disassembly refused in combat | **documented, deliberate** | §7 |
| A20 `inventor's tools` not required | **documented, deliberate** | §7 |
| A21 manufacture level unboostable | **documented, deliberate**; discovery *is* boostable | §7 |
| A22 restricted areas | **partly fixed** | Wilderness refusal; the other four areas have no ported predicate |
| B1 discovery for all 159 blueprints | **done** | `Native950InventionDiscovery` |
| B2 the other 75 manufacture products | **done** (8 → 83) | `resources/native950/invention-manufacture-950.tsv` |
| B3 junk refiner | **done** | `Native950InventionRefiner` |
| B4 gizmo creation | **done except the perk payload** | `Native950InventionGizmos`, blocker in §7 |
| B5 augmentation / item XP / siphon | **deferred** | §8 |
| B6 discovery XP as a data file | **done** | `invention-blueprints-950.tsv` |
| B7 `;;nxt invention` | **done** | `Native950DevelopmentCommands` |
| B8 workbench 133383/133384 | **done** | pinned + in `STATIONS` |
| B9 four missing energies | **done** | pinned TSV |
| B10 Analyse wording | **done** | see A18 |
| B11 charge pack as a device | **deferred** | §8 |
| B12 dissolvers/separator *effects* | **deferred**; their manufacture is registered | §8 |
| B13 perk effects | **deferred** | §8 |
| B14 level-20 outfit-piece rows | **done** — 9 exist in the 950 cache (Gemstone golem, Rune ethereal, Shark, Camouflage, Divination, Dungeoneering, Master farmer, Woodcutting/Sentinel, Trapper) and all 9 are registered | manufacture TSV |
| B15 protean cogs | **deferred, deliberately** | §8 |
| B16 restricted areas | **partly done** | see A22 |
| B17–B22 | **deferred** | §8 |

---

## 2. Sources

### Wiki (RS3, `https://runescape.wiki`), cached under `temp/skills4/wiki/invention/`

Blueprints; Discovery; Disassemble; Analyse; Junk; Junk chance; Materials; Manufacture; Device/Devices; Gizmo;
Weapon/Armour/Tool gizmo shell; Perks; Invention; Invention training; Invention/Level up table; Invention workbench;
Junk refiner; Refined components; Divine charge; Divine charge (empty); Divine energy; Charge pack; Equipment siphon;
Equipment/Gizmo/Augmentation dissolver; Equipment separator; Augmentation; Augmentor; Equipment level; Item level;
Tight spring; Mechanised chinchompa; Enchanted notepaper; Book switcher; Auto-sanctifier; Mining accumulator;
Fishing rod-o-matic; Pyro-matic; Hammer-tron; Pogo stick; Soul-in-a-box; Kinetic cyclone; Spring cleaner;
Enchantment of flames; Dark Facet of Grace; Golem framework; Small crate (historic components); Calculator:Invention;
Calculator:Disassembly by category; Module:Disassemble.

### 950 cache (read-only, by probe)

* `tools/Native950InventionAuditProbe.java`, `tools/Native950InventionGapProbe.java` — audit-stage probes (kept).
* `tools/Native950InventionDataProbe.java` — **new**: generates the three pinned tables and the pin file, and fails
  closed on any join or cross-check mismatch.

---

## 3. Data shipped, with the evidence for every value

### 3.1 `resources/native950/invention-blueprints-950.tsv` — 159 rows

`index → dbRow → blueprintId(c0) → kind(c7) → level(c9) → prerequisiteId(c12) → perfectXp → name`

* `index`, `dbRow`, `blueprintId`, `kind`, `level`, `prerequisiteId` and `name` are **read out of the cache**
  (enum 10743 → DB rows in index 2, group 41) and re-verified at boot by
  `Native950InventionBlueprints.verifyCacheBindings()`, which also SHA-256 pins every one of the 159 DB rows.
* `perfectXp` is the only value that is **not** in the cache. The audit dumped DB columns 0..31 for fourteen
  blueprint rows and found no XP field; the value therefore ships from the wiki
  [Blueprints](https://runescape.wiki/w/Blueprints) table as the *Perfect* (100 %) award.
* The join is by exact blueprint name and is validated both ways by the generator: all 159 cache rows found a wiki
  row, all 159 wiki rows were consumed, and **the wiki level equalled the cache level (c9) for all 159 rows** — an
  independent cross-check that the wiki table is the right one for revision 950.
* This replaces `InventionManager.getBluePrintXpForLevel` for every Invention award. That 910 table returned **0**
  for levels 67/79/82/85/88/103/106, repeated level 22's value at levels 24 and 27, and drifted in the first decimal
  on 35 further levels (audit A3/A4/A5); it also cannot express the five per-blueprint overrides (audit A6), which
  the TSV carries directly: Augmented mattock 800.0 (level 22), Ancient gizmos 42,500 (85), Historic/Classic
  components 21,000 (85), Ancient enhanced tools 65,000 (93), Vintage components 66,000 (94), Timeworn components
  90,000 (103), XP capacitor 42,500 (106), Auto-screener v1.080 21,500 (67).
  `InventionManager` itself is untouched — the 910 screens that call it are dead in 950 anyway.

### 3.2 `resources/native950/invention-manufacture-950.tsv` — 83 rows

`itemId → level → quantity → inventionXp → secondarySkillParam → secondaryXp → blueprintId → ticks → name`

Every number is `decode()`-verified against the item's own params at load time; a row whose cache values no longer
match is dropped, and `verifyCacheBindings()` then fails because the recipe count no longer equals the TSV row count.

Selection rule (stated plainly, because it is a judgement call): a row is registered when it is
**(a)** production category `2640 == 27` with `2696 == 27` (the filter the retail workbench itself uses),
**(b)** not an `Augmented <x>` row (those are augmentation results, not workbench products — see §8 B5),
**(c)** not a noted duplicate (13 of the 97 candidates are `cert` items; `Native950InventionPins.item()` rejects them),
**(d)** not item 39659, the "unused" Junk refiner variant — the wiki infobox marks `id1 = 39659` *unused* and
`id2 = 36388` *used*, and
**(e)** gated by a type-`63` blueprint requirement.

Rule (e) is what separates genuine discovered-then-manufactured workbench products from the 52 remaining
category-27 rows, which are deliberately **not** registered: the 18 protean cog / unstable protean cog rows (a
Treasure Hunter consumable with no tick param, audit B15), item 36375 Refined components (that row is the junk
refiner's own conversion recipe and is used by `Native950InventionRefiner`, not by the bench), the eight
historic/classic/timeworn/vintage component crates, the six Enchantment/Dark Facet rows (wiki facility is
"Backpack", a *Combine* option on a dark onyx core — not the workbench), the Greater ability codices, the Golem
framework and The Subtle Blade / Experimental Aether Reactor (quest- and Archaeology-gated), Chop apples and the
zero-XP placeholder rows.

Level coverage of the 83 registered rows: 1–10 ×5, 11–20 ×12, 21–30 ×10, **31–40 none**, 41–50 ×6, 51–60 ×6,
61–70 ×8, 71–80 ×2, 81–90 ×9, 91–100 ×11, 101–110 ×7, 111–120 ×7. The 31–40 gap is retail: the cache has no
Invention manufacture product whose level falls in that band (discovery and disassembly cover it), and the
acceptance program asserts exactly that shape.

Worked wiki cross-checks for the three mechanics this fixes:

| Product | Cache per unit | Cache qty (2653) | Per action | Wiki |
|---|---|---|---|---|
| Tight spring (36090) | 5.0 | 20 | 100 | [Tight spring](https://runescape.wiki/w/Tight_spring) 100 |
| Mechanised chinchompa (36391) | 143.0 | 50 | 7,150 | [Mechanised chinchompa](https://runescape.wiki/w/Mechanised_chinchompa) 7,150 |
| Enchanted notepaper (43045) | 10.0 | 20 | 200 | [Enchanted notepaper](https://runescape.wiki/w/Enchanted_notepaper) 200 |

Secondary-XP param ids are not engine skill ids. `Native950Invention.engineSkill` maps
`4 → Magic, 7 → Prayer, 11 → Crafting, 14 → Smithing, 26 → Divination, 27 → Invention, 28 → Archaeology`,
confirmed against the recipe infoboxes (Book switcher `4:4.5` ↔ wiki "Magic 4.5"; Auto-sanctifier `7:250` ↔
"Prayer 250"; Junk refiner `14:100` ↔ "Smithing 100"; gizmo shell `11:50` ↔ "Crafting 50"). Before this pass any
other value made `decode()` return `null` and silently discard the whole recipe (audit A12); 15 products were lost
that way.

### 3.3 `resources/native950/invention-energies-950.tsv` — 4 rows

Struct 32945 holds only ten of the fourteen energies the wiki lists for a divine charge. The remaining four ship
pinned and are appended to any recipe whose alternate-ingredient struct is 32945:
Pale 29313 ×2000, Flickering 29314 ×1000, Elder 31312 ×500, Ancestral 38622 ×100
([Divine charge](https://runescape.wiki/w/Divine_charge) recipe list, items 1, 2, 9 and 14).

### 3.4 `resources/native950/invention-fourthpass-950.properties` — 315 pins

SHA-256 of the raw cache definition bytes, generated by `tools/Native950InventionDataProbe`:
144 `item.<id>` (index 19, group `id>>>8`, file `id&255`), 159 `blueprint.<dbRow>` (index 2, group 41, file `dbRow`),
8 `object.<id>` (index 16), 1 `struct.32945` (index 22, `id>>>5` / `id&31`), 2 `enum.<id>` (index 17, 10742 and 10743),
1 `sequence.27997` (index 20, `id>>>7` / `id&127`). Read by the new `Native950InventionPins`, which is a copy of the
third-pass reader pointed at this skill's own file — the shared
`invention-archaeology-assets-950.properties` (owned jointly with Archaeology) was **not** edited.

---

## 4. Code

New, owned by this skill:

| File | Lines | Role |
|---|---|---|
| `game/com/rs/game/player/client/Native950InventionPins.java` | 82 | fourth-pass SHA-256 pin reader |
| `game/com/rs/game/player/client/Native950InventionBlueprints.java` | 105 | the 159-row blueprint table + boot verification |
| `game/com/rs/game/player/client/Native950InventionDiscovery.java` | 263 | discovery, the optimisation board, the persisted bitset |
| `game/com/rs/game/player/client/Native950InventionRefiner.java` | 163 | junk refiner |
| `game/com/rs/game/player/client/Native950InventionGizmos.java` | 259 | five-slot gizmo board over the 910 perk maths |
| `game/com/rs/game/player/client/Native950InventionFourthPassAcceptance.java` | 570 | new acceptance program |
| `tools/Native950InventionDataProbe.java` | 190 | table/pin generator (read-only) |

Changed, owned by this skill: `Native950Invention.java` (+83/−28 net), `Native950InventionResearch.java` (+10/−4),
`Native950InventionArchaeologyAcceptance.java` (+4/−4), `Native950InventionRoutingAcceptance.java` (+18/−4),
`tests/modern947/Native950InventionTest.java` (+91).

### 4.1 Discovery

`Native950Invention.choices()` gains one entry, "Discover a blueprint", which opens
`Native950InventionDiscovery.choices()` — every blueprint whose level (`getLevel`, boostable, per
[Invention training#Discovery](https://runescape.wiki/w/Invention_training)) and prerequisite (`c12`) are satisfied
and which is not yet discovered, sorted by level then name.

Choosing one opens the **optimisation board**, which is the wiki's part-2 puzzle driven through the already-bound
production menu: five modules A–E start in a random arrangement against five hidden slot ranks, the menu offers the
ten pair swaps plus "Build", and the score is `Σ |slotRank[i] − materialRank[i]|`. Per
[Discovery](https://runescape.wiki/w/Discovery), the score maps `0 → Perfect 100 %, 2 → Excellent 80 %,
4 → Very good 70 %, 6 → Good 60 %, 8 → Satisfactory 40 %, 10 or 12 → Poor 20 %`, and "Build" runs a 4-tick study
that awards `perfectXp × fraction` and sets the bit exactly once. This replaces the 910 formula, which had no
70 % tier at all and scored by the *count of wrong slots* rather than the sum of rank differences (audit A8).

The nine junk-chance-reduction rows (enum indices 59–67) deliberately stay with `Native950InventionResearch`: they
keep the third pass's proven one-click encrypted route and its sequential tier byte, so
`Native950InventionRoutingAcceptance`'s nine-row progression still passes unchanged. They are never listed on the
discovery board, and `Native950InventionDiscovery.discovered()` mirrors them out of the research tier so the two
views can never disagree. Their XP now comes from the new table instead of the broken 910 one (still at Poor 20 %).
That asymmetry — junk research cannot be optimised, everything else can — is a compatibility choice, not retail.

### 4.2 Manufacture

`PRODUCTS` (8 hard-coded ids) is replaced by a load of the TSV; `decode()` became the verifier rather than the
source. XP is now `inventionXp × quantity` (and the secondary skill likewise), the delay is the recipe's own
param 5446, and the workbench lists only discovered products. `startManufacture` refuses an undiscovered blueprint
before anything is consumed.

### 4.3 Junk refiner

Backpack options `Refine` / `Check` on item 36388, routed through the existing named-option dispatch in
`Native950Interactions.backpack` (one `if`, beside the `Native950Divination.isWeavable` branch). 100 Junk becomes
one Refined component (950 material index 68, DB row 484) every 5 ticks for 10 Invention XP; the device breaks
after `9` components below level 22, `10` at 22–29 and one more per ten levels to a cap of `20`
([Junk refiner](https://runescape.wiki/w/Junk_refiner) "Components per level"). Level 5 is required, which is what
the cache's own conversion row (item 36375, param 2645) stores and what
[Refined components](https://runescape.wiki/w/Refined_components) shows for the 5–21 band.
`verifyCacheBindings()` re-derives the level, XP, tick delay and the 100-junk cost from that row.

### 4.4 Gizmos

Backpack option `Add materials` on shells 36719/36721/36723 opens a five-slot board through the production menu:
pick materials one at a time (only materials the player can actually pay for are offered), then "Build". A *part*
(materials DB column 7 == 2) costs 5 per slot and anything else costs 1; the XP is the sum of the filled slots'
material XP, per [Invention training#Creating gizmos](https://runescape.wiki/w/Invention_training)
("Gizmo experience is equal to the sum of the experience granted by each individual material"). The perk roll is
the original 910 `InventionDefinitions.getMaterialsProb` + `selectRandomPerk` over `data/perkGenerationData.json`,
which needs no interface.

The 910 → 950 material remap is asserted rather than assumed: for every 950 material index the 910 perk row
must carry the same name, with exactly one sanctioned rename (910 "Ancient components" ↔ 950 "Third-age
components"). Identity holds for 0..74; 950 Junk 82 maps to 910 row 75; 950 indices 75–81 (Historic, Classic,
Timeworn, Vintage, Offcut, Manufactured, Ecliptic) have no 910 perk row and are refused on the board.

Precise wording, because it matters: `Native950InventionGizmos.verifyCacheBindings()` is **not** called from
`Native950Invention.verifyCacheBindings()` / `Native950CachePreflight`, because it has to load
`data/perkGenerationData.json` and preflight is not guaranteed a data root. It is called instead at the top of
`open()` and `start()`, so it runs — and fails closed — before any gizmo board can be opened or built. That is
lazy, not boot-time; it is not bypassable. `Native950InventionRefiner.verifyCacheBindings()` *is* cache-only and
is now called from `Native950Invention.verifyCacheBindings()`, i.e. genuinely at boot.

The remap was re-verified independently at the verify stage (`tools/Native950InventionVerifyProbe remap`): all 76
910 perk rows are reachable, all 83 950 material indices resolve, and every mapped pair's names are identical
except the one sanctioned rename at index 65. Every one of the 76 per-slot XP values was also checked against its
wiki `{{Infobox Material}}` `xp` field; 75 of 76 agree exactly — see §7(13) for the one that does not.

**The one thing that does not work is the perk payload on the item** — see §7.

### 4.5 Shared files touched (5 files, 49 added lines, no reformatting)

| File | Change |
|---|---|
| `game/com/rs/game/player/client/Native950Interactions.java` | +8: two `if` branches in `backpack` for the refiner and the gizmo shells |
| `game/com/rs/game/player/client/Native950SkillProgress.java` | +34/−5: the version-5 block (§5) and one extra constructor overload |
| `game/com/rs/game/player/client/Native950DevelopmentCommands.java` | +1: `case "invention": move(player, channel, new WorldTile(2970, 3406, 0))` |
| `content/com/rs/game/player/content/InterfaceManager.java` | +3: `getNative950ProductionMenu()` beside the existing setter, so a menu choice can open the next menu |
| `resources/native950/*` | four **new** files only; no existing resource edited |

`bash temp/skills4/check-eol.sh invention` prints `0 rewritten file(s) found` (every pre-existing file is still CRLF;
the new files are LF).

---

## 5. Persistence

`Native950SkillProgress.encode()` now writes schema version **5** and appends one clearly delimited block at the
**very end**, after the toolbelt block, between the comments
`==== BEGIN version-5 block: Invention fourth pass (skill 26) ====` and `==== END ... ====`.
Ten other branches also claim version 5; this block is appended last and is self-delimiting, so the merge step can
concatenate them in any order as long as each keeps its own length prefix.

**Exact bytes — 23, always, and always the last 23 of the record:**

| Offset from the end | Bytes | Encoding | Meaning |
|---|---|---|---|
| −23 | 2 | `DataOutputStream.writeShort` — big-endian u16, always `0x00 0x14` (20) | length of the blueprint bitset |
| −21 | 20 | raw bytes | 159 discovered-blueprint bits, bit *i* = enum 10743 index *i*, **little-endian within each byte** (`bits[i>>3] |= 1 << (i&7)`) |
| −1 | 1 | `writeByte` — u8, 0..20 | junk refiner progress (components the carried device has already produced) |

Worked example: a save with only the Charge pack blueprint (enum index 0) discovered and a fresh refiner ends
`00 14 01 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00`.

Rules:
* Bits 59–67 (the nine junk-chance-reduction rows) are **always written as 0**. Those nine are owned by the
  existing version-3 `inventionResearch` byte, and `Native950InventionDiscovery.discovered()` recomputes them from
  it; writing them twice could let the two disagree.
* Bits 159–167 (the unused tail of the last byte) must be 0. `decode()` rejects the record otherwise, and so does
  `Native950InventionDiscovery.validateSnapshot`.
* A length prefix other than 20, or a refiner byte above 20, is rejected as `IOException`/`IllegalArgumentException`.
* `decode()` accepts versions 1–5. Versions 1–4 default the whole block to all-zero: no blueprints discovered and a
  fresh refiner. `Native950InventionFourthPassAcceptance.persistence` and
  `Native950InventionTest.skillProgressCarriesTheInventionBlockAcrossVersions` both re-decode a version-4 stream
  built by truncating a version-5 one, and assert exactly that.
* Nothing else was added: the discovery *board* (the in-progress optimisation arrangement) and the gizmo board are
  deliberately transient, so an interrupted puzzle is simply re-rolled on the next login. This is stated as an
  approximation in §7.
* No real player file was written or migrated by this pass.

---

## 6. Commands run, and their results

```
source <project>/temp/skills4/tools.sh

# table + pin generation (read-only; fails closed on any mismatch)
s4_probe invention .../tools/Native950InventionDataProbe.java \
         com.rs.game.player.client.Native950InventionDataProbe .../wt/invention
   -> wiki blueprint rows=159 / blueprints written=159 / manufacture rows=83 / pins=315

s4_compile invention
   -> exit 0, zero errors, zero warnings

s4_run invention com.rs.game.player.client.Native950InventionFourthPassAcceptance
   -> PASS tables / discovery / manufacture / disassembly / junk refiner / gizmos / persistence
   -> PASS: 159 blueprints and 83 manufacture recipes verified against the cache;
            188 original engine ticks, 245 decoded native frames.

s4_run invention com.rs.game.player.client.Native950InventionArchaeologyAcceptance
   -> PASS: 83 manufacture recipes, three restorations, ordinary 910 disassembly, ...
   -> PASS: 83 Invention and 3 Archaeology recipes; 1402 ticks, 1619 frames, 188 stat updates.

s4_run invention com.rs.game.player.client.Native950InventionRoutingAcceptance
   -> PASS encrypted Discover flow for all nine 950 research rows
   -> PASS encrypted 950 Invention approach -> disassemble/quantity/stale response/manufacture ...
   -> PASS: 86 pinned additional recipes, 419 ticks, 815 decoded encrypted 950 frames.

s4_run invention com.rs.game.player.client.Native950InventionPlacementAcceptance
   -> PASS: three clear permanent training objects; repeated region load did not duplicate them

s4_run invention com.rs.tools.modern.Native950CachePreflight
   -> PASS 950 cache preflight (unchanged)

s4_test invention Native950InventionTest
   -> OK (22 tests)   [13 pre-existing + 9 new]

bash temp/skills4/check-eol.sh invention
   -> 0 rewritten file(s) found
```

### 6.1 What the new acceptance program asserts

`Native950InventionFourthPassAcceptance` (570 lines, seven sections):

* **tables** — 159 blueprints with levels 1..118, non-zero XP, resolvable prerequisites, the junk block still at
  indices 59–67, the Ancient-gizmos XP override intact; 83 manufacture rows each with a real blueprint, a 2..5 tick
  delay and positive XP, covering every level band except 31–40.
* **discovery** — a new character has nothing; level 1 offers exactly the Charge pack; the Gizmo blueprint is hidden
  and refused until its prerequisite is discovered; the award is `perfectXp ×` one of the six wiki fractions; a
  second attempt is refused; one level short is refused; a cancelled study grants nothing and unlocks nothing; junk
  rows never appear; 4,000 generated boards all score an even 0..12 and reach at least four distinct optimisation
  levels.
* **manufacture** — Enchanted notepaper pays exactly `10.0 × 20` Invention and `3.0 × 20` Magic; a weapon gizmo
  shell repeats every 5 ticks and a gizmo dissolver every 3; one level short is refused and the exact level is
  accepted; an undiscovered blueprint is refused with nothing consumed; a full backpack refuses a Charge pack with
  no materials spent and no XP paid; a divine charge can be made from Pale and from Elder energy.
* **disassembly** — measured two ticks per batch; the truncated junk reduction; the Analyse wording thresholds.
* **junk refiner** — the whole components-per-level table; a level-22 device makes exactly 10 components, costs
  exactly 1,000 junk, pays exactly 100 XP and is destroyed; 99 junk and level 4 both refuse without consuming.
* **gizmos** — all three shells build, roll a non-empty perk set, deduct exactly five Simple parts per slot and pay
  exactly the summed material XP; 24 Simple parts (one short) refuses; an empty board refuses; five Connector parts
  in a *tool* shell produce no perks and therefore consume nothing.
* **persistence** — the 23-byte layout above, byte for byte, including the zeroed junk bits; a full round trip; a
  version-4 stream; and the out-of-range bit rejection.

The XP assertions are written against a rate measured from the live `Skills` engine at fixture start, so they hold
whatever the account rate is; the base values passed to `addXp` are the wiki/cache values, unchanged.

### 6.2 Regression note

`Native950InventionRoutingAcceptance` is **intermittent**, always inside its two-line **Archaeology** tail
(`Native950InventionRoutingAcceptance.java:104-106`). An earlier draft of this section reported "9 of 10 pass, and
always at the Restore assertion". The verify stage measured it properly, 35 runs of each build, and both halves of
that sentence were wrong:

| build | runs | pass | fail | `"Encrypted Store did not move backpack materials into storage"` | `"Encrypted Restore menu/quantity failed"` |
|---|---|---|---|---|---|
| this branch (`02e473c`) | 35 | 25 | **10 (29 %)** | 5 | 5 |
| clean baseline (`c1c2df5`, extracted with `git archive` and compiled separately) | 35 | 27 | **8 (23 %)** | 8 | 0 |

So: **the flakiness is pre-existing and reproduces on the untouched baseline at a statistically indistinguishable
rate** (10/35 vs 8/35, Fisher exact *p* ≈ 0.78). The attribution to the Archaeology step is confirmed, but it is
much more frequent than reported, and there are **two** failing assertions, not one — the Store assertion is the
one that fails at baseline.

The mechanism, confirmed by reading the code: `Native950Archaeology.Excavation.processWithDelay` picks the
awarded item with an **unseeded** `com.rs.utils.Utils.random(2)` between `site.left` and `site.right`. The test
excavates for a fixed `f.run(65)` (≈15 actions at the 4-tick cadence), then asserts both
`Native950Archaeology.materials(player)[0] >= 5` (Store) and that a Centurion's dress sword restores (Restore).
A run whose coin flips land short on one of the two materials legitimately fails one or the other.

None of this pass's changes is on that path: the two new `Native950Interactions.backpack` branches only match
item 36388 with `Refine`/`Check` and the three gizmo shells with `Add materials`; `Native950Invention.itemEntries()`
is not used by that program's fixture (it builds `withLegacyDrops()`); the manufacture tick change affects only
Invention recipes; and the extra work in `Native950SkillProgress.capture` is a deterministic table read.
What this pass *does* change is where in the shared `Utils.random` stream the excavation starts, which shifts
*which* of the two assertions comes up short (branch 5/5, baseline 8/0) without changing the total rate.

It is an Archaeology-owned assertion in a program this skill shares with Archaeology, and it is flaky for the merge
whether or not this branch lands. Recommend the Archaeology branch seed that step's RNG, or assert against the
materials actually stored, or excavate until a target count is reached rather than for a fixed tick budget.

### 6.3 Repaired assertions

Two assertions in this skill's own acceptance programs were repaired because the wiki says the old behaviour was
wrong, not because the test was stale:

* `Native950InventionArchaeologyAcceptance` — the recipe loop now calls `Native950InventionDiscovery.discoverAll`
  first. Every manufacture row is blueprint-gated from this pass onward (audit A1), so the loop grants the
  blueprints rather than the levels. Every other assertion is unchanged.
* `Native950InventionRoutingAcceptance` — the manufacture route now discovers the Charge pack blueprint through the
  encrypted Discover menu first, and additionally asserts that the undiscovered product is neither listed nor
  startable. It also no longer assumes `recipes().get(0)` is the Charge pack (the table is ordered by item id now);
  it looks the recipe up by product id.

This skill owns none of the seven known-stale tool-less acceptance programs listed in the brief.

---

## 7. Approximations, stated plainly

1. **Gizmo perks are rolled and reported but not attached to the item.** `Native950Containers.ordinaryResource`
   refuses any resource with `getInventionData() != null` (and `Native950PacketDispatcher` prints
   "Per-item NIS variables are not forwarded to 947 containers"), and `Native950SaveStore` does not persist
   `InventionData`. Attaching the payload behind the container's back would have produced a gizmo that cannot be
   dropped, exchanged or saved, and would have violated the brief's rule that the `Native950Skilling` transactions
   own the inventory. So the build performs the real wiki perk roll, prints the result
   ("You build a weapon gizmo: Aftershock 1, Precise 2"), records it for inspection via
   `Native950InventionGizmos.lastPerks`, charges the real materials and pays the real XP — but the item itself is an
   ordinary gizmo. This is audit **C8**; attaching the payload is a prerequisite for B13 (perk effects) and needs the
   container/save layer to gain an item-attribute channel first.
2. **The material-selection half of the discovery puzzle is not modelled.** The wiki's part 1 (pick the correct five
   of ten materials, three prototypes) needs the native board; only the ordering half is played. The five correct
   modules are assumed already on the board.
3. **A discovery board is generated per attempt, not per player.** Retail generates the perfect solution once per
   player per blueprint and keeps it forever; here it is generated when the board opens and discarded when the
   blueprint is discovered or the player logs out. It is not persisted (it is not worth save bytes).
4. **Junk rolls use a continuous `nextDouble()` against the percentage**, not the wiki's integer roll out of
   1,000,000. Distribution-equivalent: the threshold itself is already quantised to three decimals of a percent by
   the truncation this pass added, which is finer than the stored one-decimal junk chances. Audit A16.
5. **"Sometimes" special materials are folded into the one weighted pool.** The wiki rolls specials separately and
   caps a chance-special at one per disassembly; the shipped 910 row shape (a flat list of `{id, amount, chance}`)
   cannot express "special" versus "ordinary", so the distinction is lost. Audit A17 — unchanged from the third pass.
6. **Disassembly is still refused while in combat.** The wiki says it is allowed. The refusal is the third pass's
   deliberate cancellation-safety rule and removing it would need the combat path to be re-audited for interruption
   semantics; kept, and stated. Audit A19.
7. **`Inventor's tools` (item 36367) is not required.** It is a tutorial toolbelt grant and the tutorial is out of
   reach (audit C6); requiring it would make Invention unreachable. Audit A20.
8. **Manufacture uses the unboostable `getLevelForXp`; discovery uses the boostable `getLevel`.** The wiki is
   explicit that discovery is boostable (up to +17), so that one changed. For manufacture the recipe infoboxes are
   inconsistent (`skill1boostable` is blank on most Invention rows, `Yes` on a few), so the third pass's stricter
   behaviour was kept rather than guessed at. Audit A21.
9. **Only the Wilderness is blocked for disassembly, and unconditionally.** The wiki also lists Daemonheim,
   underwater, the Barrows crypt and Barbarian Assault; none of those has a ported area predicate in this tree.
   The wiki also qualifies the Wilderness rule as "when opt-in PvP is turned on", while
   `Wilderness.isAtWild(p)` blocks the whole area regardless of the PvP flag — stricter than retail, on the safe
   side. Audit A22/B16.
10. **The junk refiner's progress is player state, not item state**, for the same reason as (1): there is no
    per-item channel. A player carrying two refiners will fill one and then the other, which matches retail closely
    enough, but swapping refiners mid-way is not modelled.
11. **`ActionManager` spends one extra tick on its own delay counter**, so an action returning *n* repeats every
    *n+1* ticks. Disassembly and manufacture therefore return `ticks − 1`, which makes the *observed* cadence equal
    the wiki value (2 ticks per disassembly batch = the wiki's 3,000 sets/hour; 3/4/5 ticks per recipe from param
    5446). Note that this means the third pass's "delay 3 ticks" was in fact a 4-tick cadence. The acceptance
    program measures the cadence tick by tick rather than trusting the returned number.

    **Measured at the verify stage** by `tools/Native950TickConventionProbe`, which drives the real
    `Player.processEntity()` loop (the only caller of `ActionManager.process()`) and records the engine tick of
    every `processWithDelay` call:

    ```
    return 0 -> repeat gaps [1 1 1 1 1]      return 3 -> repeat gaps [4 4 4 4 4]
    return 1 -> repeat gaps [2 2 2 2 2]      return 4 -> repeat gaps [5 5 5 5 5]
    return 2 -> repeat gaps [3 3 3 3 3]      return 5 -> repeat gaps [6 6 6 6 6]

    real disassembly  (DISASSEMBLE_TICKS 2, returns 1) -> observed [2 2 2 ... ]   = wiki 2
    real Spring cleaner  (param 5446 = 3, returns 2)   -> observed [3 3 3 3 3]    = wiki 3
    real Charge pack     (param 5446 = 4, returns 3)   -> observed [4 4 4 4 4]
    real Weapon gizmo shell (param 5446 = 5, returns 4)-> observed [5 5 5 5 5]    = wiki 5
    ```

    The cause is mechanical: `ActionManager.process()` calls `processWithDelay` only when `actionDelay == 0`, then
    does `actionDelay += n`; the following *n* ticks are consumed by `if (actionDelay > 0) { actionDelay--; return; }`,
    so the next firing is *n+1* ticks later. This is engine-wide, not Invention-specific: **any skill that returns
    the wiki `ticks =` value unchanged runs one tick slow.** As of this pass, cooking, smithing, fletching, herblore
    and thieving also subtract one (agility is immune — it returns 0 every tick and counts internally), while
    crafting, fishing, firemaking, runecrafting, archaeology and construction still return the wiki value verbatim,
    as do woodcutting (4 for an intended 4-tick chop) and mining (`SWING_DELAY = 4`). Those are a merge-wide
    correction, not an Invention defect.
12. **Discovery XP for the nine junk-reduction rows is always Poor (20 %)**, because those rows keep the third
    pass's one-click route (§4.1). Every other blueprint can reach all six tiers.
13. **One gizmo material pays 0.5 XP too little per slot.** The per-slot material XP comes from the 910
    `data/perkGenerationData.json`, which was checked material-by-material against the wiki
    `{{Infobox Material}}` `xp` field at the verify stage: 75 of the 76 rows agree exactly, and **Crystal parts is
    337.0 in the 910 file against 337.5 on the wiki** ([Crystal parts](https://runescape.wiki/w/Crystal_parts)).
    Left uncorrected deliberately: `perkGenerationData.json` is a 102 KB shared 910 data file and rewriting it for
    a half-point would be a merge hazard out of all proportion to the error. Named here so it is not a silent
    approximation.
14. **A finished gizmo still offers "Check perks".** The 950 cache gives items 36720/36722/36724 the inventory
    options `Check perks` and `Disassemble`; neither is routed, because there are no stored perks to check
    (§7(1)). Clicking it does nothing. The perks are named in chat at build time, and the build message says
    plainly that they "cannot yet be stored on the item itself", so nothing tells a player they own a perk they
    do not — but the unrouted option is a loose end for whoever implements B13.

---

## 8. Deferred, with the concrete blocker

| Item | Blocker |
|---|---|
| **B5 augmentation, item XP, siphon, disassemble-augmented** | The augmented item must carry `InventionData` on the `Item` — the same container/save blocker as §7(1) — and granting item XP per hit needs hooks inside the combat damage path and every gathering action (audit C7). Without both, augmented items would sit at level 1 forever and the feature would be a stub. The ~66 `Augmented <x>` cache rows are therefore left unregistered; they are augmentation results, not workbench products. |
| **B11 charge pack as a real device** | Needs a 950 add-to-toolbelt route for item 36389 plus persisted charge state; `InventionManager` already has `divineCharges`, `CHARGES_PER_DIVINE_CHARGE = 3000` and the drain modifier, and `Item.java:189-191` publishes varbits 37521/37522/37523, but nothing drives them from the native path. |
| **B12 dissolver / separator effects** | Item-on-item on an augmented item; blocked with B5. Their *manufacture* is registered (36726, 36728, 36961, 41079). |
| **B13 perk effects in combat/skilling** | Needs §7(1) first: `Entity`/`CombatDefinitions`/`ActionBar` query `hasPerk(...)` on the equipped item's `InventionData`, which cannot exist yet. |
| **B15 protean cogs** | Deliberate. 18 Treasure Hunter rows with no blueprint and no tick param; not core training. Listed here so the next pass does not think they were missed. |
| **B17 machines** (generators, alchemisers, plank makers, hide tanners, potion producers, auto-disassemblers) | Needs the Invention Guild machine room as an instance plus its placement/fuel interface; nothing in `ui-bindings-950.json` covers it. Their *blueprints* are discoverable (that is the XP), the machines themselves are not buildable. |
| **B18 tech trees / specialisation** | Needs the tech-tree interface, a 12-hour task generator and two currencies. It also gates **15** blueprints via DB c13/c14/c15 (verify-stage probe `tools/Native950InventionVerifyProbe tech`: Mining/Woodcutting accumulator, Mechanised chinchompa, Corporeal and Pestiferous components, Book switcher, Auto-sanctifier, Sprinkler MK1, Kinetic cyclone, Calorie bomb, Dungeoneering lock melter, B.A.N.K. Stander, Monkey mind-control helmet, Electrified box trap, Oldak coil) — those 15 are currently discoverable without the tech-tree cost. Stated as a known over-permissiveness. (An earlier draft of this report said 14; the cache says 15.) |
| **B18b tradeable "blueprint" item unlocks** | A second, smaller over-permissiveness in the same family: the wiki gates Ancient gizmos, Ancient enhanced tools, XP capacitor and Auto-screener v1.080 behind *studying a tradeable blueprint item* (`['Ancient gizmos' blueprint]` etc.), and the level-20 Dungeoneering / Master farmer / Trapper outfit pieces behind a shop purchase. None of those items is modelled, and the four ancient rows carry no DB `c12` prerequisite, so they are discoverable on level alone. The four *materials* they unlock (Historic, Classic, Timeworn, Vintage) **are** correctly chained behind `c12 = 153` (Ancient gizmos). |
| **B19 tutorial, Invention Guild, bag-of-materials screen** | Quest-style content and an unbound interface (audit C6/C3). The public workbench at 2970,3406 and `;;nxt invention` exist to work around it. |
| **B20 device gameplay effects** (spring cleaner, urn enhancer, soul-in-a-box, sprinkler, kinetic cyclone, oldak coil, …) | Each is its own subsystem. All 83 devices can now be *made*; what they *do* when used is untouched. |
| **B21 Ancient Invention (nine-slot gizmos)** | 950 material indices 75–81 have no 910 perk row at all, and ancient gizmos need nine slots. The three ancient shells (50176/50178/50180) are manufacturable; filling them is not. |
| **B22 Malcolm pet, Invention cape, achievements** | Cosmetic. |
| **C1 the native discovery board, C2 the native gizmo board, C3 the bag-of-materials grid** | Interface 1708 child 1530 is a neighbourhood-invite popup in the 950 cache and emitting it is blocked in both resolvers (`ui-bindings-950.json → reassignedInterfaces.invention_910`). No 950 replacement group has been identified. Both mechanics are exposed through the bound production menu instead. |

---

## 9. Remaining high-priority audit items

**None.** Every audit item marked *high* is implemented: A1, A2, A3, A4 (inaccuracies) and B1, B2, B3, B4, B6, B7
(missing content). B5 is the one *B-high* row not built; the audit itself classes its decisive half as **system**
(audit C7/C8), and §8 names the blocker.

---

## 10. Files

New:
`game/com/rs/game/player/client/Native950InventionPins.java`,
`Native950InventionBlueprints.java`, `Native950InventionDiscovery.java`, `Native950InventionRefiner.java`,
`Native950InventionGizmos.java`, `Native950InventionFourthPassAcceptance.java`,
`tools/Native950InventionDataProbe.java`,
`resources/native950/invention-blueprints-950.tsv`, `invention-manufacture-950.tsv`, `invention-energies-950.tsv`,
`invention-fourthpass-950.properties`, `reports/invention.md`.

Changed (this skill): `Native950Invention.java`, `Native950InventionResearch.java`,
`Native950InventionArchaeologyAcceptance.java`, `Native950InventionRoutingAcceptance.java`,
`tests/modern947/Native950InventionTest.java`.

Changed (shared): `Native950Interactions.java` (+8), `Native950SkillProgress.java` (+34/−5),
`Native950DevelopmentCommands.java` (+1), `content/com/rs/game/player/content/InterfaceManager.java` (+3).

---

## 11. Verify stage (adversarial re-check)

Two read-only probes were added at the verify stage and are kept under `tools/`:

* `tools/Native950TickConventionProbe.java` — drives the real `Player.processEntity()` loop and measures the engine
  tick of every `Action.processWithDelay` firing, for a stub action returning 0..5 and for the real disassembly,
  manufacture and (third-pass) cooking actions. This is the evidence for §7(11). Run with
  `s4_probe invention .../tools/Native950TickConventionProbe.java com.rs.game.player.client.Native950TickConventionProbe`.
* `tools/Native950InventionVerifyProbe.java` — `remap` dumps all 83 950 material indices beside the 910 perk row
  each maps onto, with name and XP; `tech` lists the blueprints gated by DB c13/c14/c15 and those carrying a c16
  price; `options` dumps the cache inventory options of the router-dispatched items; `energy` resolves the four
  pinned energies. Needs `-Dvalthyron952.data=<data root>` for `remap` (it loads `perkGenerationData.json`).

What the verify stage changed in this branch:

| # | Finding | Action |
|---|---|---|
| 1 | `Native950InventionRefiner.verifyCacheBindings()` was never reached from `Native950CachePreflight`, so the refiner's cache row was only checked once a player clicked Refine | added the call to `Native950Invention.verifyCacheBindings()`; the gizmo verify stays lazy because it needs a data root (§4.4) |
| 2 | §8 B18 said 14 tech-tree-gated blueprints; the cache says 15 | corrected, list added; a second unmodelled gate (B18b) documented |
| 3 | §6.2 said the shared routing acceptance fails 1 run in 10, at one assertion | corrected with 35 runs of this branch and 35 of a separately compiled clean baseline: 29 % vs 23 %, two assertions, pre-existing |
| 4 | Crystal parts per-slot XP is 337.0 in the 910 data and 337.5 on the wiki | documented as §7(13); the shared 910 JSON was deliberately not rewritten |
| 5 | The Wilderness disassembly refusal is unconditional, while the wiki conditions it on opt-in PvP | documented in §7(9) |
| 6 | The finished gizmo's cache option `Check perks` is unrouted | documented in §7(14) |
| 7 | "the 910 → 950 material remap is asserted at boot" | reworded: it is asserted lazily, before any board can open — accurate and still unbypassable (§4.4) |

Independently re-verified and found correct (no change needed): the 159-row blueprint table's levels, prerequisites
and perfect-XP values including all eight per-blueprint overrides; the 83-row manufacture table's levels, per-unit
XP, output counts, secondary skills and param-5446 tick values; the discovery score-to-optimisation mapping (its
score function reproduces the wiki's exact permutation counts 1/4/12/24/35/44 over all 120 arrangements); the junk
refiner's components-per-level table and its boost-capped-at-20 rule; the 910→950 material remap (all 76 perk rows
reachable, all names identical bar the one sanctioned rename); the `Refine` / `Check` / `Add materials` option
strings against the real cache definitions; the Analyse often/sometimes/rarely thresholds; and the 23-byte
version-5 save block.
