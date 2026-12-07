# Invention — fourth-pass audit (skill 26, cap 120)

Worktree `temp/skills4/wt/invention`, branch `skill/invention`, baseline `c1c2df5`.
This is the **audit stage only**: no gameplay change is made here. Everything below is either read out of
the 950 cache by probe, read out of the shipped source, or cited to a RuneScape Wiki page.

Probe sources committed under `tools/`:
* `tools/Native950InventionAuditProbe.java` — products / blueprints / materials / DB rows / item params / objects.
* `tools/Native950InventionGapProbe.java` — table revalidation, decoder-contract sweep, manufacture TSV, DB columns, enum sizes.

Filtered probe output committed under `reports/`:
* `reports/invention-probe-products-nonaugment.txt` (150 lines) — every non-augment Invention product with cache level/XP/inputs.
* `reports/invention-probe-blueprints-materials.txt` (332 lines) — enum 10743 (159 blueprints) and enum 10742 (83 materials), all DB columns.
* `reports/invention-probe-items-objects.txt` (96 lines) — item params of interest and the 9 `Inventor's workbench` objects.
* `reports/invention-gap-probe.txt` (386 lines) — disassembly-table revalidation, the 265-row decoder sweep, DB columns, enum sizes.
* `reports/invention-cache-manufacture.tsv` (149 rows) — machine-readable manufacture table.
* `reports/invention-wiki-blueprints.tsv` (159 rows) — wiki discovery level + perfect XP per blueprint.

Commands used (Git Bash, `source temp/skills4/tools.sh`):
```
s4_probe invention .../tools/Native950InventionAuditProbe.java com.rs.game.player.client.Native950InventionAuditProbe all
s4_probe invention .../tools/Native950InventionGapProbe.java   com.rs.game.player.client.Native950InventionGapProbe all
s4_probe invention .../tools/Native950InventionGapProbe.java   com.rs.game.player.client.Native950InventionGapProbe tsv
```

---

## 0. Exhaustive inventory of what exists today

### 0.1 Live code path (the only one a 950 client can reach)

| File | Role |
|---|---|
| `game/com/rs/game/player/client/Native950Invention.java` (114 lines) | Owner. Disassembly table load + roll, component pouch state, 8 manufacture recipes decoded from item params, workbench menu, `verifyCacheBindings()`. |
| `game/com/rs/game/player/client/Native950InventionResearch.java` (83) | The nine junk-chance-reduction researches (the only "discovery" implemented). |
| `game/com/rs/game/player/client/Native950InventionUi.java` (43) | Binds the native backpack Invention pouch (DB row 1012, component hash `(1473<<16)\|9` slot 1, varbit 30224, scripts 16554/16557/16558/16564). |
| `game/com/rs/game/player/client/Native950InventionAssets.java` (22) | SHA-256 pin reader over `resources/native950/invention-archaeology-assets-950.properties` (10,984 pins). |
| `resources/native950/invention-disassembly-950.json` (4.16 MB) | 10,844 ordinary disassembly rows carried over from 910 `data/items/itemsDisassembleData.json`, identity-matched to 950 item ids/names. |
| `game/com/rs/game/player/client/Native950InventionRoutingAcceptance.java` (245) | Encrypted-route acceptance: approach, disassemble, quantity, noted stacks, stale instances, manufacture, all nine researches, cancellation. |
| `game/com/rs/game/player/client/Native950InventionArchaeologyAcceptance.java` (124, 34 `require`s) | Gameplay acceptance for all 8 recipes + disassembly + Archaeology. |
| `game/com/rs/game/player/client/Native950InventionPlacementAcceptance.java` (5) | Idempotent region population. |
| `tests/modern947/Native950InventionTest.java` (44) | 10 unit tests: material caps, overflow, save round-trip shape, junk slot 82, guaranteed vs weighted components, research reduction. |

Hooks: `Native950Interactions:789/833` (workbench option), `:1185-1188` (pouch click),
`:1403/1448` (approach mode 7), `:1605-1610` (drag item onto pouch);
`Native950World:549` (`populateRegion`); `Native950SkillProgress:47-52` (save/restore);
`Native950CachePreflight:54` (`verifyCacheBindings`).

### 0.2 Exactly what is supported today

**Access gate** — `Native950Invention.requirement()`: `getLevelForXp` ≥ 80 in Crafting, Divination and Smithing.
Matches the wiki `Disassemble` infobox (`skill2..4lvl = 80`). No tutorial, no guild, no `inventor's tools` check.

**Workbench** — six pinned object ids `{100873, 100874, 100875, 100876, 125056, 125057}`, name-checked
`"Inventor's workbench"`, `transforms == null`; accepted options are `Discover` and `Manufacture` (ops 1..5).
One object is placed by `populateRegion(11829)`: **100874 at 2970,3406,0** (near the Falador lodestone).

**Disassembly** — `DisassembleAction`:
* source: workbench menu, the backpack Invention pouch menu, or dragging an item onto the pouch;
* `baseItem()` resolves noted → base via `certTemplateId/certId` and rejects lend/bind/shard aliases;
* per action consumes `requiredQuantity` of the item, batch-capped at `Math.min(60, amount)`;
* roll: `chance >= 1` components are awarded outright (junk-independent); the rest form a weighted pool;
  `materialCount` rolls, each first testing `random.nextDouble()*100 < junk`;
* junk = `base × MULTIPLIERS[researchTier]`, `MULTIPLIERS = {1, .99, .97, .95, .93, .91, .88, .86, .83, .80}`;
* caps: 100,000 per material, 2,000,000,000 for junk (slot 82); overflow is discarded, not re-rolled;
* XP: `data.getXp()` from the JSON, straight to `Skills.addXp(INVENTION, ...)`;
* animation 27997; **delay 3 ticks**; refuses while walking/teleporting/locked/dead/in combat, and on
  controller change, origin change or action replacement.

**Analyse** — `Native950Invention.analyse()`: prints required quantity, material-roll count, base junk %,
post-research junk %, and the flat list of possible material names.

**Manufacture** — `ManufactureAction` over exactly **8** recipes hard-listed in `PRODUCTS`:

| id | product | cache level | cache Inv XP | secondary | materials |
|---|---|---|---|---|---|
| 36389 | Charge pack | 1 | 420.0 | — | 100 Simple, 100 Cover |
| 36725 | Augmentor | 2 | 495.0 | 100.0 Divination | 45 Base, 45 Tensile, 45 Flexible, 8 Enhancing, 7 Powerful + energy |
| 36390 | Divine charge | 4 | 220.0 | 80.0 Divination | 20 Simple + energy |
| 36721 | Armour gizmo shell | 16 | 550.0 | 50.0 Crafting | 10 Deflecting, 5 Crafted, 2 Protective |
| 36723 | Tool gizmo shell | 22 | 550.0 | 50.0 Crafting | 10 Head, 5 Crafted, 2 Precise |
| 36730 | Equipment siphon | 27 | 300.0 | — | 50 Simple, 5 Dextrous, 5 Precious |
| 36719 | Weapon gizmo shell | 3 | 550.0 | 50.0 Crafting | 10 Blade, 5 Crafted, 2 Strong |
| 41073 | Divine charge (empty) | 101 | 120.0 | — | 20 Simple |

Decoder contract (`decode()`): `param 2640 == 27 && param 2696 == 27`; level `2645` ∈ 1..120;
quantity `2653` ∈ 1..1000; inputs `2655+i`/`2665+i` with `item == 36365` meaning "material", the material
identified by `param 5456+i` (the material DB row's column 0) through `InventionDefinitions.getMaterialIndex`;
alternate-ingredient struct at `2675` (for Augmentor/Divine charge this is struct **32945**, the divine
energies); secondary XP accepted only for param-skill `26` (Divination) and `11` (Crafting).
**Delay a fixed 3 ticks**, animation 27997, XP `param 2697 / 10` awarded once per action.

**Research (the only discovery)** — `Native950InventionResearch`: DB rows 262..270, SHA-256 pinned, level
read from **column 9** (950 moved it from the 910 column 8). Levels `{34, 49, 64, 69, 78, 83, 91, 95, 105}`.
A 4-tick `Study` action awards `InventionManager.getBluePrintXpForLevel(level) × 0.2` — i.e. the wiki's
**Poor** optimisation only. Tier is level-gated on `getLevel` (boostable), sequential, once each.

**Persistence** — `Native950SkillProgress` nested version 3: 128 material ints + 1 research-tier byte,
bounded and defensively copied. No blueprint flags, no augmented-item state, no charge pack.

### 0.3 910 code present but NOT reachable from a 950 client

`game/com/rs/game/player/InventionManager.java` (2,322 lines) is instantiated for every login
(`LoginManager:256/456/959`) and its *passive* getters are called by `Entity`, `CombatDefinitions`,
`ActionBar`, `Equipment`, `Bank`, `Item`, `ChargesManagerNew` for perks and divine charges.
Its *active* surfaces all drive 910 interfaces:

* discovery puzzle, blueprint list, analysis, gizmo material board, check-perks → interface **1708**
  with child **1530** (`setInterface(false, 1708, 71, 1530)`), plus `1712`, and scripts
  2734, 9727, 12060, 12116, 12121, 12128, 12130, 12131, 12138, 12142, 12146, 12170, 12171, 12173,
  12188, 12192, 12199.
* `resources/native950/ui-bindings-950.json → reassignedInterfaces.invention_910` records that **3/1530
  in the 950 cache is a neighbourhood-invite popup, not the Invention interface**, and that emitting it is
  blocked in both resolvers. So every 910 Invention screen is dead in 950.

Data that *is* usable from the 910 side without any interface:
* `InventionManager.getBluePrintXpForLevel(level)` — a level → discovery XP table (65 branches).
* `InventionData.getLevelForXp(int)` — the augmented-item level thresholds (1160, 2607, 5176, 8285, 11760, …).
* `InventionDefinitions.getMaterialsProb(level, gizmoType, int[5])` + `selectRandomPerk(...)` — the complete
  perk-roll maths.
* `data/perkGenerationData.json` (102 KB) — 76 material rows (`compId`, `name`, `xp`, `weaponPerks`,
  `armourPerks`, `toolPerks`, each `{perkId, base, roll}`) and the perk rank/threshold table.
* `content/.../invention/{Disassemble, Manufacture, JunkRefiner, InventionConstants, InventionData}.java`
  (1,227 lines) and `dialogue/impl/InventionManufactureD.java` — 910 action wrappers, all interface-bound.

---

## 1. Cache facts established by probe (use these, not guesses)

1. **Param-space skill ids are not engine `Skills` ids.** Confirmed against wiki recipe infoboxes:
   `4 = Magic`, `7 = Prayer`, `11 = Crafting`, `14 = Smithing`, `26 = Divination`, `27 = Invention`,
   `28 = Archaeology`. (Book switcher `4:4.5` ↔ wiki "Magic 4.5"; Auto-sanctifier `7:250` ↔ "Prayer 250";
   Junk refiner `14:100` ↔ "Smithing 100"; gizmo shell `11:50` ↔ "Crafting 50".)
2. **Param 5446 is the manufacture tick delay.** Values 2/3/4/5 (absent on the 15 Protean-cog rows).
   Verified against the wiki `ticks =` field on 12 recipes; 10 agree exactly
   (gizmo shells 5, junk refiner 5, equipment siphon 3, mining accumulator 5, soul-in-a-box 5,
   kinetic cyclone 3, tight spring 3, mechanised chinchompa 5, enchanted notepaper 4, auto-sanctifier 3);
   two wiki values disagree (Book switcher cache 4 / wiki 3, Pogo stick cache 5 / wiki 3) — cache wins.
3. **Manufacture XP is per unit; the action awards XP × output quantity (param 2653).**
   Tight spring cache 5.0 × 20 = wiki 100; Mechanised chinchompa 143.0 × 50 = wiki 7,150;
   Enchanted notepaper 10.0 × 20 = wiki 200.
4. **A type-63 requirement stores the blueprint's DB column-0 id in `2645+i`; id 0 ("Gizmo") is legal.**
   `InventionDefinitions.getBluePrintIndex(c0)` maps it to the enum-10743 index.
5. **Discovery XP is NOT in the cache.** DB columns 0..31 were dumped for 14 blueprint rows: the only
   numeric columns are c0 (blueprint id), c5/c6 (sprite/unlock), c7 (kind: 0 research, 1 material,
   2 device, 3 machine), c9 (**level**), c12 (prerequisite blueprint id), c13/c14/c15 (tech-tree/currency),
   c16 (a shop price: 2000/2500/4000/425000). Discovery XP must ship as a data file from the wiki.
6. **Enum sizes**: 10742 materials = **83** (Junk at index 82), 10743 blueprints = **159**,
   10744 = 31, 11269 = 15 (not augmented products — it is unrelated food ids), 10866 = 1 (xp-table map).
7. **Nine `Inventor's workbench` objects exist**, not six:
   `100873 Discover, 100874 Manufacture, 100875 Discover, 100876 Manufacture, 105544 (no options),
   125056 Discover, 125057 Manufacture, 133383 Discover, 133384 Manufacture`.
8. **Divine energies**: struct 32945 holds only 10 of the wiki's 14
   (Incandescent 29324×225, Luminous 29323×350, Radiant 29322×400, Brilliant 29321×450, Lustrous 29320×550,
   Vibrant 29319×650, Gleaming 29318×700, Sparkling 29317×800, Glowing 29316×850, Bright 29315×900).
   Missing from the struct: **Pale 29313×2000, Flickering 29314×1000, Elder 31312×500, Ancestral 38622×100**.
9. **250 items pass the current decoder's core contract** (`2640==27 && 2696==27`, level/qty/XP/material
   sane); 15 more are refused only because of an unhandled secondary-XP skill. **8 are registered.**
   Excluding the ~66 `Augmented <x>` rows, **149 distinct manufacture rows** remain, of which **97 are
   blueprint-gated** and resolve to **83 distinct products** spread across every level band 1–118.
10. **Material index remap 910 → 950**: identity for 0..74 (910 index 65 "Ancient components" is the same
    material 950 calls "Third-age components"); 910 Junk 75 → 950 **82**; 950 indices 75..81
    (Historic, Classic, Timeworn, Vintage, Offcut, Manufactured, Ecliptic) have **no** 910 perk row.

### Disassembly table revalidation (`reports/invention-gap-probe.txt`)

Re-checked all 10,844 rows against the wiki formulae with the wiki's **truncate-to-one-decimal** rounding
(the earlier probe truncated to two decimals and so under-reported agreement):

```
rows=10844 batched(req>1)=439
junkLinear(L<75)=8731  junkCurve(75..89)=1150  junkZero(L>=90)=962  junkUnmatched=1
xpGoodG10=4622  xpNormalG1=5896  xpUnmatched=325  weightsSumTo1=7684
```
* `J = 100 − 1.1L` (L<75), the 75–89 lookup table, and `J = 0` (L≥90) reproduce **10,843 of 10,844** junk values.
* `x = max(trunc₁(0.03 × L × g), 0.1)` with g ∈ {1, 10} reproduces **10,519 of 10,844** XP values exactly.
  Every one of the 325 "unmatched" rows has `junk = 0`, where the junk curve cannot pin down L (any L ≥ 90
  gives 0); their XP is consistent with L = 93/94/96 etc. (e.g. Overload (4) xp 2.8 = trunc₁(0.03×94)).
  **No row was found that contradicts the wiki formulae.**
* 7,684 of 10,844 component lists sum to weight 1.0; the rest legitimately do not (the wiki documents
  salvage at 98 and gizmos at 245).

Conclusion: **the shipped 10,844-row table is sound and should be kept as the disassembly source of truth.**
Wiki: [Junk#Calculation](https://runescape.wiki/w/Junk), [Disassemble#Item goodness](https://runescape.wiki/w/Disassemble).

---

## 2. (A) Inaccuracies

| # | Item / method | Current value | Wiki value | Cache value | Wiki page | Severity |
|---|---|---|---|---|---|---|
| A1 | Manufacture: blueprint gate | none — any of the 8 `PRODUCTS` can be made at level | must **discover the blueprint first**; discovery is the second-largest XP source (10.8M XP over levels 1–118) | requirement type `63` on 97 of 149 rows | [Blueprints](https://runescape.wiki/w/Blueprints), [Invention training#Discovery](https://runescape.wiki/w/Invention_training) | **high** |
| A2 | Discovery: only 9 of 159 blueprints exist | only junk-chance-reduction 1–9 | 159 blueprints, levels 1–118 | enum 10743 size 159 | [Blueprints](https://runescape.wiki/w/Blueprints) | **high** |
| A3 | `InventionManager.getBluePrintXpForLevel` — **missing levels** | returns **0** for levels 67, 79, 82, 85, 88, 103, 106 | 21,500 / 73,531.6 / 86,325.8 / 21,000 (+42,500 for Ancient gizmos) / 104,973.7 / 90,000 / 42,500 | levels confirmed in enum 10743 c9 | [Blueprints](https://runescape.wiki/w/Blueprints) | **high** |
| A4 | `getBluePrintXpForLevel` — **wrong values** at 24 and 27 | 1,541.00 (copied from level 22) | 1,945.2 (L24) and 2,675.8 (L27) | — | [Blueprints](https://runescape.wiki/w/Blueprints) | **high** |
| A5 | `getBluePrintXpForLevel` — decimal drift on 35 further levels | e.g. 4→107.00, 8→161.00, 16→628.00, 20→1198.10, 34→5446.00, 55→23779.00, 91→121584.00, 118→262680.00 | 107.8, 161.2, 628.8, 1198.0, 5446.3, 23780.0, 121584.7, 262680.1 | — | [Blueprints](https://runescape.wiki/w/Blueprints) | medium |
| A6 | Discovery XP is not level-only | table is keyed purely on level | 5 blueprints override the level value: Augmented mattock 800.0 (level 22 ≠ 1541.0), Ancient gizmos 42,500 (level 85 ≠ 21,000), Ancient enhanced tools 65,000 (level 93 ≠ 129,127.8), Vintage components 66,000 (level 94 ≠ 133,008.4), XP capacitor 42,500 (level 106) | — | [Blueprints](https://runescape.wiki/w/Blueprints) | medium |
| A7 | Discovery optimisation | only the "Poor" 20 % branch exists (`getBluePrintXpForLevel(level) × .2`) | six tiers: Poor 20 %, Satisfactory 40 %, Good 60 %, **Very good 70 %**, Excellent 80 %, Perfect 100 % | — | [Discovery](https://runescape.wiki/w/Discovery) | medium |
| A8 | 910 optimisation branch (dead code, but the model to copy) | `n==5→0, n==4→.4, n==3→.6, n==2→.8, else 1.0` keyed on *count of wrong slots*; no 70 % tier | scored by the **sum of rank differences** (0 Perfect, 2 Excellent, 4 Very good, 6 Good, 8 Satisfactory, 10/12 Poor), not by how many slots are wrong | — | [Discovery](https://runescape.wiki/w/Discovery) | medium |
| A9 | Manufacture XP vs output quantity | `addXp(inventionXp)` once, ignoring `quantity` | XP × output quantity | param 2697/10 is per unit, 2653 is the count | [Tight spring](https://runescape.wiki/w/Tight_spring), [Mechanised chinchompa](https://runescape.wiki/w/Mechanised_chinchompa), [Enchanted notepaper](https://runescape.wiki/w/Enchanted_notepaper) | medium (harmless today — all 8 shipped rows are qty 1 — **blocking** for expansion) |
| A10 | Manufacture delay | fixed **3 ticks** for every recipe | 3, 4 or 5 ticks depending on the recipe | **param 5446** (2/3/4/5) | per-recipe `ticks =` fields, e.g. [Weapon gizmo shell](https://runescape.wiki/w/Weapon_gizmo_shell) (5) | medium |
| A11 | Disassembly delay | **3 ticks** per batch | "Disassembly takes 2 ticks per batch, giving an absolute maximum of 3,000 sets per hour" | — | [Disassemble](https://runescape.wiki/w/Disassemble) | medium |
| A12 | Secondary-XP decoding | only param-skill 26 and 11 accepted; anything else makes `decode()` return **null**, discarding the whole recipe | Magic (4), Prayer (7), Smithing (14), Archaeology (28) also occur | 15 products refused for this reason alone (Junk refiner, Pogo stick, Book switcher, Soul-in-a-box, Urn enhancer, Sprinkler MK1, Kinetic cyclone, Calorie bomb, Oldak coil, Auto-sanctifier, Enchanted notepaper, …) | recipe infoboxes | medium |
| A13 | Workbench object set | 6 ids pinned | — | **9** `Inventor's workbench` objects exist; `133383` (Discover) and `133384` (Manufacture) are unhandled, `105544` has no options | [Inventor's workbench](https://runescape.wiki/w/Inventor%27s_workbench) | medium |
| A14 | Divine charge / Augmentor energy choice | the 10 energies in struct 32945 | 14 energies | Pale 29313×2000, Flickering 29314×1000, Elder 31312×500, Ancestral 38622×100 are absent from the struct | [Divine charge](https://runescape.wiki/w/Divine_charge) | low |
| A15 | Junk reduction rounding | `base × multiplier`, full precision | `Ĵ = ⌊J × g(r) × 1000⌋ ÷ 1000` | — | [Junk#Calculation](https://runescape.wiki/w/Junk) | low |
| A16 | Junk roll precision | `random.nextDouble()*100 < junk` | "All disassembly-related rolls are rolled out of 1,000,000" | — | [Disassemble](https://runescape.wiki/w/Disassemble) | low (distribution-equivalent; record as an approximation) |
| A17 | "Sometimes" special materials | every `chance < 1` component is folded into the one weighted pool | specials roll **separately** and are unaffected by junk chance; a *chance* special is capped at 1 per disassembly | — | [Disassemble#Special materials](https://runescape.wiki/w/Disassemble) | low (the 910 row shape cannot express it; document it) |
| A18 | `Analyse` output | junk %, roll count, flat material list | must show specials first, then materials in decreasing probability, labelled **often** (>20 %), **sometimes** (5–20 %), **rarely** (<5 %) | — | [Analyse](https://runescape.wiki/w/Analyse), [Disassemble#Analyse ability](https://runescape.wiki/w/Disassemble) | low |
| A19 | Disassembly while in combat | refused (`p.isUnderCombat()`) | "Disassemble can be used while in combat, without interrupting the attacks" | — | [Disassemble](https://runescape.wiki/w/Disassemble) | low (deliberate cancellation safety — keep, but state it) |
| A20 | `inventor's tools` | not required | required (tool-belt item 36367, granted by the tutorial) | item 36367 `Inventor's tools` exists | [Disassemble](https://runescape.wiki/w/Disassemble) | low |
| A21 | Manufacture level check | `getLevelForXp` (unboostable) | super/extreme invention potions boost manufacture and discovery (discovery up to +17) | — | [Invention training#Discovery](https://runescape.wiki/w/Invention_training) | low (research already uses the boostable `getLevel`) |
| A22 | Restricted-area rule | none | Disassemble is blocked in Daemonheim, PvP-flagged Wilderness, underwater, Barrows crypt, Barbarian Assault | — | [Disassemble#Limitations](https://runescape.wiki/w/Disassemble) | low |

**Checked and found correct** (do not "fix"): the 80/80/80 Crafting-Divination-Smithing gate; the 60-batch
disassembly cap; the 100,000 / 2,000,000,000 material caps and the "overflow is lost, not re-rolled" rule;
junk at material index 82; the nine junk-reduction levels `{34,49,64,69,78,83,91,95,105}` and the
multiplier sequence `{1,.99,.97,.95,.93,.91,.88,.86,.83,.80}`; guaranteed components bypassing the junk
roll; noted-stack disassembly; the elite XP curve and the 120 cap for skill 26; and the cache level/XP of
all 8 shipped recipes (Charge pack 1/420, Augmentor 2/495+100 Div, Divine charge 4/220+80 Div, gizmo
shells 3·16·22/550+50 Crafting, Equipment siphon 27/300, Divine charge (empty) 101/120) — each matches
its wiki recipe infobox.

---

## 3. (B) Missing content, with feasibility and priority

Feasibility key: **data** = new rows on code paths that already exist; **code** = moderate new logic on
an already-bound surface; **system** = needs an unbound interface, instancing, or a large subsystem.

### B-high — needed for a normal 1→120 progression

| # | Missing | Feasibility | Notes |
|---|---|---|---|
| B1 | **Blueprint discovery for all 159 blueprints** — level, prerequisite, kind, one-time XP, persisted "discovered" flags | **code** + **data** | Every input exists: enum 10743 gives level (c9), prerequisite (c12) and kind (c7); `reports/invention-wiki-blueprints.tsv` gives the per-blueprint perfect XP. `Native950InventionResearch` already proves the Discover-option → `Native950ProductionMenu` → timed `Action` → one-shot unlock shape; generalise it from 9 rows to 159. Needs 159 persisted bits (20 bytes) in `Native950SkillProgress`. **This is the single biggest missing XP source in the skill.** |
| B2 | **The other 75 blueprint-gated manufacture products** (83 distinct exist, 8 shipped) | **data** (+ small **code** for A9/A10/A12) | `reports/invention-cache-manufacture.tsv` is the complete table. Level bands covered: 1–10 ×5, 11–20 ×12, 21–30 ×10, 41–50 ×6, 51–60 ×6, 61–70 ×8, 71–80 ×2, 81–90 ×9, 91–100 ×11, 101–110 ×7, 111–120 ×7. Replace the hard-coded `PRODUCTS` array with a cache sweep filtered by a pinned id allow-list. |
| B3 | **Junk refiner operation** (item 36388 / 39659, inventory options `Refine` / `Check`) | **code** | Wiki: 10 Invention XP per set of junk converted, 5 ticks per set, refiner explodes after a level-dependent number of refined components (9 below level 22, up to 20 at level 120+). Cache row 36375 "Refined components" (level 5, 10.0 XP, input 100 Junk) is the per-set recipe. Surface is bound: the backpack item-option router (`Native950Interactions.backpack`) already dispatches named options (see the `Native950Divination.isWeavable` branch at `:1500`). Wiki: [Junk refiner](https://runescape.wiki/w/Junk_refiner), [Refined components](https://runescape.wiki/w/Refined_components). |
| B4 | **Gizmo creation** (Add materials on 36719/36721/36723 → up to 5 material slots → perks → gizmo 36720/36722/36724) | **code** | The maths already exists and needs no interface: `InventionDefinitions.getMaterialsProb(level, gizmoType, int[5])` + `selectRandomPerk`, with `data/perkGenerationData.json`. XP = Σ of each consumed material's `xp` (Simple 20, Base/Blade/… 25, Crafted/Plated/… 30, Precise…Subtle 300–320, Crystal 337, Undead 2250, Noxious/Rumbling/Ascended 2500). Material cost per slot: 5 for a *part* (DB c7 == 2), 1 for a *component*. Bound surface: the shells' own inventory option 1 "Add materials" → `Native950ProductionMenu.openChoices`. **Requires the 910→950 material remap in fact 10.** Wiki: [Gizmo](https://runescape.wiki/w/Gizmo), [Invention training#Creating gizmos](https://runescape.wiki/w/Invention_training). |
| B5 | **Augmentation + item XP + Equipment siphon + Disassemble-augmented** — the retail main-line from level 4 to 120 | **code** (augment/siphon) + **system** (per-hit item XP) | Item-XP thresholds (1160, 2607, 5176, 8285, 11760, 15835, 21152, 28761, 40120, 57095, 81960, 117397, 166496, 232755, 320080, 432785, 575592, …) and the disassembly/siphon XP ladders (disassembly 0, 9000, 27000, 54000, 108000, 144000, 198000, 270000, 378000, then 540000 for levels 10–20; siphon 9000 from level 4 … 540000 from level 12) are in `Template:Equipment level`, scaled by `(3·Tier − 40)/200`. `InventionData.getLevelForXp` already holds the same thresholds. The **augment** step is item-on-item (Augmentor on item), and `Native950Interactions.itemOnItem` (`:1359`) already has a recipe-pair dispatch to extend. The **siphon** step is likewise item-on-item. What is `system` is granting item XP per hit / per gathering action: it needs hooks in the combat and gathering paths (`InventionManager.processCombatXp` / `processSkillXp` show the 910 shape: 9 % of base combat XP for 2H, 4.5 % for 1H/shield/body/legs; 11.8 % for Fishing/Mining/Woodcutting, 6.5 % Firemaking, 7.8 % Smithing, 3.2 % Thieving, 28.8 % Archaeology). Wiki: [Augmentation](https://runescape.wiki/w/Augmentation), [Equipment level](https://runescape.wiki/w/Equipment_level), [Equipment siphon](https://runescape.wiki/w/Equipment_siphon). |
| B6 | **Correct discovery XP table as a shipped data file** | **data** | 159 rows in `reports/invention-wiki-blueprints.tsv` (level + perfect XP + blueprint name). Fixes A3/A4/A5/A6 in one place without touching the 910 `InventionManager`. |
| B7 | **`;;nxt invention` teleport** to the placed workbench (2970, 3406, 0) | **code** (one line) | No Invention destination exists in `Native950DevelopmentCommands`. |

### B-medium

| # | Missing | Feasibility | Notes |
|---|---|---|---|
| B8 | Workbench ids 133383 / 133384 | **data** | Add to `STATIONS`, pin, keep the `"Inventor's workbench"` + `transforms == null` identity check. |
| B9 | The 4 missing divine energies (Pale 29313×2000, Flickering 29314×1000, Elder 31312×500, Ancestral 38622×100) | **data** | Struct 32945 is capped at 10 slots; add a pinned TSV for the remainder. |
| B10 | Analyse "often / sometimes / rarely" + specials-first ordering | **code** (small) | Derive from the JSON `chance` values; thresholds are on the [Disassemble](https://runescape.wiki/w/Disassemble) page. |
| B11 | Charge pack (36389) as a real tool-belt device, divine-charge storage, charge drain | **code** | `InventionManager` already carries `divineCharges`, `CHARGES_PER_DIVINE_CHARGE = 3000`, max-charge research and `getDrainReductionModifier()`; `Item.java:189-191` already publishes varbits 37521/37522/37523. Needs a 950 add-to-toolbelt route and persisted charge state. Wiki: [Charge pack](https://runescape.wiki/w/Charge_pack). |
| B12 | Gizmo dissolver / Equipment dissolver / Augmentation dissolver / Equipment separator | **code** | Item-on-item, same surface as B5; the 910 `disolveGizmo` / `dissolveEquipment` / `seperateEquipment` bodies hold the consumption probabilities (separator consumed at 75 % below item level 17, 50 % at 19+; siphon consumed below item level 13, 50 % at 13–15, never at 16+). |
| B13 | Perk effects in combat/skilling | **data + code** | `Entity`, `CombatDefinitions`, `ActionBar` already query `hasPerk(...)`; once gizmos exist and are installed, a subset of perks activates for free. Scope must be bounded to the perks those call sites already read. |
| B14 | The 12 "outfit piece" rows at level 20 (Gemstone golem / Rune ethereal / Shark / Camouflage / Divination / Dungeoneering / Master farmer / Sentinel / Trapper) | **data** | 1.0 Inv XP each, input 3,600 fragments; the fragment items are drops from other skills and may not exist yet — register the recipes and let the material gate do the work. |
| B15 | Protean cogs (12 rows, level-banded XP 108/180/234/288/360/432 and the Unstable variants) | **data** | No blueprint, no tick param; a Treasure-Hunter consumable, not core training — register only if the team wants it. |
| B16 | Restricted-area rule for Disassemble (A22) | **code** (small) | Controller-based check. |

### B-low

| # | Missing | Feasibility |
|---|---|---|
| B17 | The 9 **machines** (Simple/Large/Jumbo generator, Auto disassembler ×2, Alchemiser ×2, hide tanners, potion producers, plank makers) | **system** — needs the machine-room instance and its interface |
| B18 | Tech trees / specialisation at level 40, 12-hourly tasks, tech-tree currency | **system** |
| B19 | Invention tutorial, Invention Guild travel, Doc dialogue, `bag of materials` native screen | **system** |
| B20 | Auto-disassembler machine, Spring cleaner drop conversion, Urn enhancer / Soul-in-a-box / Sprinkler / Kinetic cyclone / Oldak coil *effects* | **system** (manufacture of the item is B2 **data**; its gameplay effect is separate) |
| B21 | Ancient Invention: 9-slot ancient gizmos, ancient materials' perk rows (Historic 50 XP, Classic 500, Timeworn 3500, Vintage 3500) | **code** — but only after B4; 950 material indices 75–81 have no 910 perk data at all |
| B22 | Malcolm pet, Invention cape/master cape, achievements | **data/code**, cosmetic |

---

## 4. (C) Out of reach at this pass — with the concrete blocker

| # | Retail feature | Blocker |
|---|---|---|
| C1 | The **discovery optimisation puzzle** (5-material selection + ordering minigame) | The 910 client screen is interface **1708 child 1530**. `resources/native950/ui-bindings-950.json → reassignedInterfaces.invention_910` records that 3/1530 in the 950 cache is a *neighbourhood-invite popup* (7 components, Accept file 3 / Decline file 6) and that emitting it is blocked in both resolvers. No 950 replacement group has been identified. **Mitigation available now:** award the wiki's Poor 20 % automatically (already done) or expose a bounded "choose an optimisation attempt" flow through `Native950ProductionMenu`; either way the discovery *unlock* and its XP (B1) do not need the puzzle. |
| C2 | The native **gizmo material board** (drag 5 materials, live perk preview, "Prototype"/repeat buttons) | Same 1708/1712 family plus scripts 12116–12199, none verified in 950. A bounded five-pick flow through the already-bound production menu is the substitute (B4). |
| C3 | The native **Bag of materials** screen | Only the *pouch* is bound (`Native950InventionUi`: DB row 1012, hash `(1473<<16)\|9`, varbit 30224, scripts 16554/16557/16558/16564). The materials grid itself is unbound; today `showMaterials()` prints chat lines. |
| C4 | **Machines** (generators, alchemisers, plank makers, hide tanners, potion producers, auto-disassemblers) | Requires the Invention Guild machine room as an instance plus its placement/fuel interface. Nothing in `ui-bindings-950.json` covers it. |
| C5 | **Tech trees / specialisation** | Needs the tech-tree interface, a 12-hour task generator and two currencies; also gates 14 of the 159 blueprints (DB c13/c14/c15). |
| C6 | **Invention tutorial and Invention Guild** | Quest-style content: Doc's dialogue chain, guild interior travel, and the tool-belt grants (charge pack, bag of materials, inventor's tools). The public workbench at 2970,3406 exists precisely to work around this. |
| C7 | **Per-hit augmented-item XP** | Needs hooks inside the combat damage path and every gathering action; `InventionManager.processCombatXp`/`processSkillXp` exist but are only called from 910 entry points. This is the one part of B5 that is a subsystem, not a recipe. |
| C8 | **Equipment/charge framework for augmented items** | `Equipment:325/464/485/488/491` and `ChargesManagerNew` already reference `InventionManager`, but whether the 950 equipment path drives them has not been verified; augmented items also carry `InventionData` on the `Item`, which `Native950SaveStore` does not persist. |
| C9 | Shattered Worlds / ED3 / Effigy Incubator training routes | Separate minigames and D&Ds. |

---

## 5. (D) Prioritised implementation plan

Each step names the files to touch, the new data files, the pins and the acceptance checks.
Steps 1–4 are the ones that actually change a 1→120 progression; do them in order.

### D1 — Correct the numbers already in play (fixes A9, A10, A11, A12, A15, A18; low risk)
* `game/com/rs/game/player/client/Native950Invention.java`
  * `decode()`: read `param 5446` into the recipe as `ticks` (default 3 when absent, clamp 2..5);
    accept secondary-XP param-skills `4 → Skills.MAGIC`, `7 → Skills.PRAYER`, `11 → Skills.CRAFTING`,
    `14 → Skills.SMITHING`, `26 → Skills.DIVINATION`, `28 → Skills.ARCHAEOLOGY` instead of returning `null`;
    keep returning `null` for anything unknown.
  * `ManufactureAction.processWithDelay`: award `inventionXp × r.quantity` (and each secondary XP × quantity);
    return `r.ticks` instead of the literal `3`.
  * `DisassembleAction.processWithDelay`: return **2**.
  * `analyse()`: order specials first then by descending chance, and label each
    `often` (>20 %) / `sometimes` (5–20 %) / `rarely` (<5 %).
* `game/com/rs/game/player/client/Native950InventionResearch.java`
  * `effectiveJunk`: `Math.floor(base * multiplier(tier) * 1000.0) / 1000.0`.
* `tests/modern947/Native950InventionTest.java`: add `junkReductionTruncatesToThreeDecimals`
  (50.5 × 0.83 → 41.915, and a case that actually truncates), `manufactureXpScalesWithQuantity`,
  `tickDelayComesFromParam5446`.
* Acceptance (`Native950InventionArchaeologyAcceptance`): assert a 2-tick disassembly cadence and that a
  qty-20 recipe pays 20× the per-unit XP.

### D2 — Expand manufacture from 8 rows to the full cache table (B2, B8, B9, B14; fixes A13, A14)
* New pinned allow-list `resources/native950/invention-manufacture-950.tsv` — one row per product id with
  `itemId, name, invLevel, qty, invXpPerUnit, secondarySkillParam, secondaryXpPerUnit, blueprintId, ticks`,
  seeded from `reports/invention-cache-manufacture.tsv` (149 rows; ship the 97 blueprint-gated ones first).
  Every id must also get an `item.<id>=<sha256>` line in a **new** `resources/native950/invention-fourthpass-950.properties`
  (never edit `invention-archaeology-assets-950.properties`).
* New pinned `resources/native950/invention-energies-950.tsv` for the 4 energies missing from struct 32945.
* `Native950Invention.java`: replace `PRODUCTS` with a load of that TSV; keep `decode()` as the *verifier*
  (the TSV declares the expected level/XP/qty/ticks and `decode()` must reproduce them, else the row is dropped).
  Extend `STATIONS` to `{100873, 100874, 100875, 100876, 125056, 125057, 133383, 133384}`.
  Extend `verifyCacheBindings()`: recipe count equals the TSV row count, every TSV number equals its decoded
  cache value, the 8 extra station ids resolve, and `disassembly(1513)/disassembly(1205)` still resolve.
* `Native950InventionAssets.itemEntry` already feeds `Native950ItemCatalog` through
  `Native950Invention.itemEntries()`, so new products get backpack menus for free — but verify.
* Because `choices()` will now list ~100 entries, filter the workbench menu to the recipes whose blueprint
  is discovered (after D3) and whose level is met, plus a "show all" entry.
* Acceptance: extend `Native950InventionArchaeologyAcceptance` with one manufacture per level band
  (1–10, 11–20, 21–30, 41–50, 51–60, 61–70, 71–80, 81–90, 91–100, 101–110, 111–120) asserting exact XP,
  exact material deduction, output count, level refusal one level below, and a full-backpack refusal that
  destroys nothing.

### D3 — Blueprint discovery for all 159 blueprints (B1, B6; fixes A1, A2, A3, A4, A5, A6, A7)
* New `resources/native950/invention-blueprints-950.tsv`: `enumIndex, dbRow, blueprintId(c0), kind(c7),
  level(c9), prerequisiteId(c12), perfectXp, name` — 159 rows, XP from `reports/invention-wiki-blueprints.tsv`,
  everything else read back from enum 10743 and SHA-256 pinned (`struct`/DB row 2/41/<row>, shift 5 — confirm
  against `Native950InventionResearch`'s existing `getIndexes()[2].getFile(41, row)` reader, which is the
  one already proven for rows 262–270).
* New `game/com/rs/game/player/client/Native950InventionDiscovery.java` (owned by this skill):
  generalises `Native950InventionResearch` — `discovered(Player)` → `boolean[159]`, `choices(Player, station)`
  listing every blueprint whose level (`getLevel`, boostable, per the wiki) and prerequisite are satisfied
  and which is not yet discovered, and a timed `Study` action awarding `perfectXp × optimisationFraction`.
  Ship the **Poor** fraction (0.20) by default and expose the six wiki tiers as a constant table
  `{0.20, 0.40, 0.60, 0.70, 0.80, 1.00}` so a later pass can add the puzzle without changing the XP source.
  Keep `Native950InventionResearch` as a thin delegate for the nine junk rows so its existing acceptance
  assertions keep passing, and keep its junk-tier state as today.
* `Native950SkillProgress`: append a **version ≥ 5** block at the end of `encode()`/`decode()` —
  `20 bytes` of discovered-blueprint bits (159 bits, bit *i* = enum index *i*), validated against the
  loaded table size and rejected if any bit above 158 is set; `capture`/`restore` wired to
  `Native950InventionDiscovery`. Versions 1–4 default the block to all-zero. Document the exact bytes in
  the implementation report under a "Persistence" heading.
* `Native950Invention.ManufactureAction.refusal`: add "You have not discovered the blueprint for that yet."
  when the recipe's `blueprintId >= 0` and the bit is clear.
* Acceptance: discover a level-1 blueprint and assert exactly `200.0 × 0.20`; assert the prerequisite chain
  (Gizmo requires Charge pack, Augmented armour requires Augmentor, junk reduction 2 requires 1); assert a
  blueprint cannot be discovered twice; assert manufacture is refused before discovery and allowed after;
  assert a save round-trip preserves all 159 bits.
* Unit tests: full 159-row table load, every level in 1..118 present, no zero-XP row, prerequisite ids all
  resolve, save-bit round-trip, out-of-range restore rejected.

### D4 — Junk refiner and gizmo creation (B3, B4)
* `Native950Interactions.backpack` (`:1488-1503`): add two branches beside the existing
  `Native950Divination.isWeavable` branch — one for the junk refiner's `Refine`/`Check` options
  (ids 36388 / 39659), one for the gizmo shells' `Add materials` option (36719 / 36721 / 36723).
  Keep each addition to a single `if` with no surrounding reformatting.
* New `game/com/rs/game/player/client/Native950InventionGizmos.java`:
  * `MATERIAL_REMAP_910_TO_950`: identity 0..74, 75 → 82, and "no perk data" for 950 indices 75..81
    (Historic, Classic, Timeworn, Vintage, Offcut, Manufactured, Ecliptic). Assert at startup that
    `perkGenerationData` row *n*'s name equals `InventionDefinitions.getMaterialName(remap(n))` for all 76
    rows, treating 910 "Ancient components" ↔ 950 "Third-age components" as the one sanctioned rename.
  * Five-slot pick flow through `Native950ProductionMenu.openChoices` (pick slot 1..5 from the materials the
    player actually owns, then "Build"); cost 5 per *part* (DB column 7 == 2) and 1 per *component*;
    XP = Σ of the consumed materials' `xp`; perks via `InventionDefinitions.getMaterialsProb` +
    `selectRandomPerk`; output `36720 + gizmoType*2` carrying `InventionData`.
  * Refuse cleanly when the shell is gone, materials changed, or `selectRandomPerk` returns nothing
    (retail consumes nothing in that case).
* New `game/com/rs/game/player/client/Native950InventionRefiner.java`: 5-tick sets, 100 junk → 1 refined
  component, 10 Invention XP per set, capacity `min(9 + …, 20)` scaled by Invention level per the wiki,
  refiner destroyed when exhausted.
* Acceptance: build one gizmo of each type asserting exact material deduction, exact XP and a non-null
  `InventionData`; refine a full refiner asserting 10 XP per set, correct refined-component count and the
  refiner's destruction; assert a partially-filled shell with insufficient materials consumes nothing.

### D5 — Augmentation, siphon and dissolvers (B5, B12) — only if D1–D4 land cleanly
* `Native950Interactions.itemOnItem` (`:1374-1379`): add an `Native950InventionAugment.pair(a, b)` lookup
  beside the existing `Native950Production.pair` / `Native950Crafting.pair` calls.
* New `game/com/rs/game/player/client/Native950InventionAugment.java`: augmentor + item → augmented item
  (50 Invention XP, per [Augmentor](https://runescape.wiki/w/Augmentor)), gated by the relevant research
  blueprint (weapons level 2, body/shield 16, tools 22, legs 45); siphon and the three dissolvers;
  item-level table from `InventionData.getLevelForXp` and the disassembly/siphon XP ladders from
  `Template:Equipment level` scaled by `(3·Tier − 40)/200`.
* Item XP accrual is **C7** and stays out of scope unless the combat/gathering hooks are agreed separately;
  without it, augmented items stay at level 1 and the feature is a stub. Say so plainly in the report.

### D6 — Test-route and documentation chores (B7, B16, A19–A22)
* `Native950DevelopmentCommands`: add `;;nxt invention` → 2970, 3406, 0.
* `Native950Invention.DisassembleAction`: add the restricted-area refusal (A22) as a controller check.
* State A16, A17, A19 and A21 in `reports/invention.md` as deliberate, named approximations.

### Pins required
* `resources/native950/invention-fourthpass-950.properties` — `item.<id>` for every newly registered
  manufacture product, every physical input item, the 4 extra divine energies, the gizmo shells/gizmos
  and the junk refiners; `object.133383`, `object.133384`; `struct.<id>` for any new alternate-ingredient
  struct; DB rows 2/41/<row> for all 159 blueprints (reuse `Native950InventionResearch`'s proven reader).
* `Native950Invention.verifyCacheBindings()` must fail closed on every one, and
  `Native950CachePreflight` already calls it (`:54`).

### Acceptance programs to extend / add
1. `Native950InventionArchaeologyAcceptance` — per-band manufacture, 2-tick disassembly, qty-scaled XP.
2. `Native950InventionRoutingAcceptance` — the Discover menu now lists blueprints; assert the encrypted
   route for discover → unlock → manufacture-now-allowed, and that a stale Discover response grants nothing.
3. **New** `Native950InventionDiscoveryAcceptance` — all 159 rows: level gate, prerequisite gate,
   exactly-once XP, cancellation, save round-trip.
4. **New** `Native950InventionGizmoAcceptance` — gizmo build ×3 types, junk refiner, material remap assertions.
5. `tests/modern947/Native950InventionTest.java` — table loads, formula truncation, quantity scaling,
   discovery-bit persistence, 910→950 material remap.

---

## 6. Counts

* **Inaccuracies (A): 22** — 4 high, 9 medium, 9 low.
* **Missing (B): 22 items** — 7 high, 9 medium, 6 low; by feasibility 6 data, 10 code, 6 system
  (two entries are mixed and counted by their dominant half).
* **Out of reach (C): 9**, each with a named blocker.

## 7. Wiki pages relied on

Invention; Invention/Level up table; Invention training; Invention tutorial; Invention Guild; Blueprints;
Discovery; Disassemble; Analyse; Junk; Materials; Manufactured components; Devices; Gizmo; Weapon gizmo shell;
Armour gizmo shell; Tool gizmo shell; Weapon gizmo; Armour gizmo; Tool gizmo; Perks; Augmentation; Augmentor;
Augmented item maximum level; Equipment level; Equipment siphon; Equipment dissolver; Equipment separator;
Gizmo dissolver; Junk refiner; Refined components; Charge pack; Charge drain reduction; Maximum charge
improvement; Divine charge; Divine charge (empty); Divine energy; Template:Equipment level;
Calculator:Invention; Calculator:Disassembly by category; Module:Disassemble; Module:Disassemble/data;
Historic components; Classic components; Timeworn components; Vintage components; Tight spring;
Mechanised chinchompa; Enchanted notepaper; Book switcher; Auto-sanctifier; Mining accumulator;
Fishing rod-o-matic; Pyro-matic; Hammer-tron; Pogo stick; Soul-in-a-box; Kinetic cyclone; Spring cleaner.
All cached under `temp/skills4/wiki/invention/`.
