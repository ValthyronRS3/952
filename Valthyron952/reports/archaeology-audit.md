# Archaeology — fourth-pass gap audit (skill 27)

Worktree `temp/skills4/wt/archaeology`, branch `skill/archaeology`, baseline `c1c2df5`.
Audit stage only: probes, derived data files and this report. No gameplay changes.

Source of truth: the RS3 RuneScape Wiki for mechanics, the read-only 950 cache for identities and
for any number the cache stores (levels, XP, recipe inputs). Where the two disagree, both are
recorded and the cache value is treated as the revision-950 retail value.

---

## 0. Method and evidence

| Artefact | Path | What it is |
| --- | --- | --- |
| Probe 1 | `tools/ArchaeologyCacheProbe.java` | wiki name → 950 id resolution for hotspots, artefacts, materials, soils, damaged items, mattocks, support scenery, NPCs |
| Probe 2 | `tools/ArchaeologyGapProbe.java` | hotspot names the calculator module omits, soil "Uncover" covers, support scenery, collector NPCs, soil/consumable items, index-22 struct scan |
| Probe 3 | `tools/ArchaeologyRecipeProbe.java` | **every** 950 item with production category `2640=28`, plus every item carrying Archaeology requirement params `770=27`/`771` |
| Probe 4 | `tools/ArchaeologyMapProbe.java` | which Archaeology scenery the loaded 950 map actually places, and where |
| Join | `tools/archaeology_join.py` | wiki hotspot data × cache object ids → `reports/archaeology-hotspot-join.tsv` |
| Wiki parse | `tools/archaeology_wiki_data.py` | `Module:Skill_calc/Archaeology/data` (raw Lua) → the four `archaeology-wiki-*.tsv` files |
| Probe output | `reports/archaeology-gap-probe.txt`, `reports/archaeology-recipe-probe.txt`, `reports/archaeology-map-probe.txt` | filtered probe output committed with this report |
| Wiki cache | `temp/skills4/wiki/archaeology/*.wikitext` (≈190 pages) | raw wikitext fetched with `s4_wiki` |

Commands used (Git Bash, after `source temp/skills4/tools.sh`):

```
s4_probe archaeology .../tools/ArchaeologyGapProbe.java    ArchaeologyGapProbe    > out/archaeology-gap-probe.txt
s4_probe archaeology .../tools/ArchaeologyRecipeProbe.java ArchaeologyRecipeProbe > out/archaeology-recipe-probe.txt
s4_probe archaeology .../tools/ArchaeologyMapProbe.java    ArchaeologyMapProbe 0 255 > out/archaeology-map-probe.txt
python tools/archaeology_join.py out/archaeology-objects-probe.txt \
    reports/archaeology-wiki-hotspots.tsv wiki/archaeology-hotspots-parsed.tsv \
    reports/archaeology-hotspot-join.tsv
```

The existing full compile in `temp/skills4/out/archaeology` (4,556 classes) was reused for all probes;
no probe opens a listener, authenticates, writes an account file or touches the cache.

---

## 1. What is implemented today (exhaustive)

### 1.1 Files

| File | Role |
| --- | --- |
| `game/com/rs/game/player/client/Native950Archaeology.java` | the whole skill — 135 dense lines. There is no 910 action or definition class to delegate to; Archaeology did not exist in the 910 source. |
| `game/com/rs/game/player/client/Native950Interactions.java` | router hooks at lines 790, 834–837, 1404, 1450 |
| `game/com/rs/game/player/client/Native950SkillProgress.java` | persistence (lines 10, 30–31, 44, 48–53, 58, 71) |
| `game/com/rs/game/player/client/Native950Toolbelt.java` | line 70 admits mattocks to the tool belt |
| `game/com/rs/game/player/client/Native950World.java` | line 548 calls `populateRegion` |
| `game/com/rs/tools/modern/Native950CachePreflight.java` | line 55 calls `verifyCacheBindings()` |
| `game/com/rs/game/player/client/Native950InventionArchaeologyAcceptance.java` | shared Invention/Archaeology acceptance program (124 lines) |
| `tests/modern947/Native950ArchaeologyTest.java` | 8 JUnit tests |
| `resources/native950/invention-archaeology-assets-950.properties` | shared pin file: 10,882 `item.`, 10 `object.`, 2 `sequence.`, 1 `struct.`, 1 `enum.`, 83 `invention.` |

There is **no** `Native950Archaeology*` TSV/JSON data file and **no** Archaeology dev command or
`;;nxt` destination. `resources/native950/ui-bindings-950.json` contains no Archaeology surface.

### 1.2 Content actually supported

**Excavation hotspots — 2 of ~101.**

| Site enum | Object | Name check | Level | Materials (id ×count) | Artefacts | Saved progress cap |
| --- | --- | --- | --- | --- | --- | --- |
| `CENTURION` | 116393 | "Centurion remains" | 1 | 49444 Imperial iron ×5, 49445 Purpleheart wood ×5 | `first`=49741, `second`=49741 (same id twice) | 10 |
| `VENATOR` | 117101 | "Venator remains" | 5 | 49460 Third Age iron ×16, 49514 Zarosian insignia ×16 | 49921 Venator dagger (damaged), 49923 Venator light crossbow (damaged) | 32 |

**Materials — 4 of 46.** `MATERIAL_IDS = {49444, 49445, 49460, 49514}`. The array is the stable saved
slot mapping (append-only); the saved store itself is `int[64]` (`MATERIAL_SLOTS = 64`).

**Mattocks — 15, with correct wiki precision.** `MATTOCKS = {49539, 49542, 49545, 49548, 49551,
49554, 49557, 49560, 49562, 49564, 49566, 49571, 49574, 49581, 49584}`,
`PRECISION = {5,10,15,20,25,30,40,50,60,70,50,60,70,80,85}`, names matched against the cache.
`usableMattock` additionally requires the cache params `770 == Skills.ARCHAEOLOGY (27)` and
`771 > 0`, and the player's level ≥ `771`. `mattock(p)` prefers the equipped weapon, then the
strongest usable backpack mattock, then the tool belt.

**Restorations — 3 of 242.** `recipes()` reads a hard-coded `int[]{49742, 49922, 49924}` and accepts
each only when `2640==28 && 2641==64 && 2646==1 && 2696==28 && 2698==0`, every input after the first
is a known `MATERIAL_IDS` entry, `2645>0` and `2697>=0`. Result: `Recipe(level = 2645,
xp = 2697/10, delay 3 ticks)`.

| Product | Level | XP | Inputs |
| --- | --- | --- | --- |
| 49742 Centurion's dress sword | 1 | 250.0 | 49741 ×1, 49444 ×5, 49445 ×5 |
| 49922 Venator dagger | 5 | 305.1 | 49921 ×1, 49460 ×16, 49514 ×12 |
| 49924 Venator light crossbow | 5 | 305.1 | 49923 ×1, 49460 ×12, 49514 ×16 |

**Stations — 2 workbenches.** `isStation` accepts objects 115421 and 125133 named
"Archaeologist's workbench", with options `Restore` / `Store`.

**Mechanics in use.**

| Mechanic | Current implementation |
| --- | --- |
| Excavation cycle | `processWithDelay` returns `3` → one attempt every 3 ticks |
| Success/failure | none — every attempt yields an item |
| XP per attempt | `addXp(ARCHAEOLOGY, discovery ? site.level*5.0 : site.level*2.0)` → Centurion 2.0/5.0, Venator 10.0/25.0 |
| Discovery progress | `advanceProgress = min(total, progress + precision/5)`; `total = leftCount+rightCount`; reset to 0 when the artefact is granted |
| Progress bar | `MiningHitBar.progress(progress*100/total)`, removed on stop; blue channel type 49 |
| Material choice | `Utils.random(2)==0 ? left : right`, quantity 1 |
| Artefact choice | `Utils.random(2)==0 ? first : second`, quantity 1 |
| Soil | not implemented |
| Animation | `Animation(830)` (generic digging; pinned as `sequence.830`) |
| Cancellation | `reach()` requires native player, stationary, `getNextWalkDirection()==-1`, not teleported, object still current and in reach; `process` also re-checks origin tile, controller identity and `Native950Thieving.underCombat` |
| Full backpack | stops with "Your backpack is full…" before XP |
| Material storage | `storeMaterials` (atomic `Native950Skilling.exchange`), `showMaterials`, `withdrawMaterials` (binary-searches the largest amount that fits) |
| Restoration | `RestorationPlan` spends carried materials first, then the saved store; single `exchange`; re-validated every batch item; 3 ticks each |
| Menu | `Native950ProductionMenu.openChoices("Archaeology workbench", …)` — store / view / per-material withdraw / one row per recipe |
| World placement | `populateRegion(13365)` spawns 116393 near 3363,3393 and 117101 near 3363,3384 by radial free-tile search |
| Cache verification | `verifyCacheBindings()` asserts sequence 830, both site objects, stations 115421/125133, `recipes().size()==3`, levels 1 and 5, and `recipes().get(1).xp == 305.1` |

**Persistence.** `Native950SkillProgress` version 4 writes `invention int[128]`, `archaeology
int[64]` (the material store), then `excavation int[2]` (one saved progress counter per
`SAVED_EXCAVATIONS` entry, validated to `0..leftCount+rightCount`). The excavation array length is
**fixed at 2** in `decode()`; more saved hotspots require a version-5 block at the end.

**Tests today.** `Native950ArchaeologyTest`: store independence, negative/wrong-shape rejection,
append-only material slots, `backpackInputs`, precision→progress steps for 4 mattocks,
unrecognised-tool rejection, and progress-gauge isolation. `Native950InventionArchaeologyAcceptance`
drives all 3 restorations (pure-store and mixed-source), mattock progression, full-backpack
excavation resume, the level-1 tutorial dig, and level/tool/cancellation guards.

---

## 2. Retail content, levels 1–120 (wiki)

| Category | Retail count | Implemented |
| --- | --- | --- |
| Dig sites | 9 (Kharid-et, Infernal Source, Everlight, Stormguard Citadel, Warforge, Senntisten, Orthen, Daemonheim, Moonrise) + the Archaeology Guild tutorial site | 0 (both hotspots are hand-placed in region 13365) |
| Excavation hotspots | 101 documented; 93 in the calculator's trainable table | 2 |
| Damaged → restored artefacts | 231 on the wiki; **242** production rows in the 950 cache | 3 |
| Materials | 46 | 4 |
| Soils | 8 screenable (+ Scorched sand) | 0 |
| Mattocks | 15 (+ Pickaxe of the Ages, + augmented Mattock of Time and Space) | 15 |
| Collections | 79 | 0 |
| Collector NPCs | 16 carry the `Archaeology collection` option in 950 | 0 |
| Material caches | 263+ placements already in the 950 map | 0 |

Level coverage of the 242 cache restoration rows is complete enough for a 1→120 progression:
at least one row exists at levels 1, 5, 12, 17, 20, 24, 25, 29, 30, 36, 42, 45, 47, 48, 50, 51, 52,
56, 58, 59, then **every** level from 60 to 120 (full histogram in
`reports/archaeology-recipe-probe.txt`).

### 2.1 Excavation mechanics (wiki)

From `Module:Skill_calc/Archaeology/data` and `Module:Archaeology Hotspot Calculator Module`:

| Constant | Value | Source |
| --- | --- | --- |
| Ticks per excavation attempt | `p.tick = 4` | Module:Skill_calc/Archaeology/data |
| Base success probability | `p.successprobability = 0.21` | ibid. |
| Success chance with focus | `s = 0.21 + focus * 0.0111` | Module:Archaeology Hotspot Calculator Module |
| Soil probability | `p.soilprobability = 0.14`, independent of success/failure | Module:Skill_calc/Archaeology/data |
| Damage per successful hit | the mattock's `Precision` value, applied to the hotspot's `hitpoints` | ibid. ("Precision, or 'damage', is never variable") |
| Time-sprite precision multipliers | ×2 at levels 1–42, ×3 at 43–81, ×4 at 82–100, ×5 at 101+, ×6 with Brooch of the Gods | ibid. |
| Crit bonus levels | `{1, 43, 82, 101}` → `{2, 3, 4, 5}` | ibid. |
| Sash brush | success ×1.05, precision ×1.05, double-material 1.1, chronal-focus proc 0.05 | ibid. |
| Consumable buffs | tea ×1.5 XP, monocle ×1.2 precision, master outfit ×1.07 precision, manual +10% materials, tarpaulin +10% soil | Archaeology |

Per-hotspot the wiki gives `level`, `successxp`, `failxp`, `artefactxp`, `hitpoints`, the initial
soil type, a weighted material table and a weighted artefact table — all 93 rows are in
`reports/archaeology-wiki-hotspots.tsv`, joined to cache object ids in
`reports/archaeology-hotspot-join.tsv`.

Derived rule verified across the parsed hotspot pages: **uncover (Survey) XP = artefactxp / 2**
(Centurion 80→40, Venator 70→35, Legionary 104→52, Lodge bar storage 112→56, Lodge art storage
116→58; 84 pages carry the field).

Artefact selection uses bad-luck mitigation: "Each time the player receives one kind of damaged
artefact, they are half as likely to receive that same kind again… keeps track of the player's last
five earned artefacts" (Archaeology).

### 2.2 Mattocks (wiki `Mattocks`, cache `770`/`771`)

| Mattock | Item | Cache level (771) | Wiki precision | Wiki focus |
| --- | --- | --- | --- | --- |
| Bronze | 49539 | 1 | 5 | 0 |
| Iron | 49542 | 10 | 10 | 1 |
| Steel | 49545 | 20 | 15 | 1 |
| Mithril | 49548 | 30 | 20 | 2 |
| Adamant | 49551 | 40 | 25 | 2 |
| Rune | 49554 | 50 | 30 | 3 |
| Orikalkum | 49557 | 60 | 40 | 3 |
| Dragon | 49566 | 60 | 50 | 4 |
| Necronium | 49560 | 70 | 50 | 4 |
| Crystal | 49571 | 70 | 60 | 5 |
| Bane | 49562 | 80 | 60 | 5 |
| Imcando | 49574 | 80 | 70 | 6 |
| Elder rune | 49564 | 90 | 70 | 6 |
| Mattock of Time and Space | 49581 | 99 | 80 | 7 |
| Guildmaster Tony's | 49584 | 99 | 85 | 9 |

Every precision value in the implementation matches the wiki. **Focus is stored nowhere** in the
implementation, which is why the 21%-base success formula cannot be applied yet.

Additional cache identities not in the implementation: `49534` (a second "Bronze mattock"),
`48445`/`48446` "Golden mattock" (cosmetic overrides, no 770/771), `49582`/`49583` Augmented Mattock
of Time and Space (`770=27 771=99`), `59630` Pickaxe of the Ages (`770=27 771=1`, wiki precision 80,
Catalyst League), `57022` Balarak's sash brush (off-hand, cache recipe level 103, 36,666.6 XP).

### 2.3 Screening (wiki `Screening`, `Sift Soil`)

Retail screening turns one soil into materials (and rarely artefacts) at the screening station,
3 ticks per soil. The 950 cache carries this as a first-class production family:

| Recipe item | Soil consumed | Level (2645) | Output count (2646) | XP (2697/10) |
| --- | --- | --- | --- | --- |
| 49527 Senntisten soil | 49516 | 1 | 2 | 1.0 |
| 49528 Ancient gravel | 49517 | 5 | 2 | 0 |
| 49530 Fiery brimstone | 49521 | 20 | 2 | 0 |
| 49529 Saltwater mud | 49519 | 42 | 2 | 0 |
| 61711 Mossy peat | 61709 | 52 | 2 | 0 |
| 49531 Aerated sediment | 49523 | 70 | 2 | 0 |
| 50698 Volcanic ash | 50696 | 73 | 2 | 0 |
| 49532 Earthen clay | 49525 | 76 | 2 | 0 |

A parallel family with no subcategory and a secondary reward of **93 XP in production category 4**
(`50547`, `50548`, `50549`, `50550`, `50551`, `50699`, `61712`, plus `58319` Scorched sand) is the
**Sift Soil** Lunar spell: category 4 was identified as Magic by probing every `2696` value
(`2696=4` → Fire orb, Water orb, Amulet of glory = enchanting), and the wiki confirms Sift Soil is a
level-91 Magic Lunar spell awarding exactly 93 Magic XP (`Sift Soil`).

The XP the cache stores for screening is 0 for every soil except Senntisten, because screening XP is
level-banded and computed by script, not by recipe. The wiki gives the bands:
**1 XP (level 1), 3 XP (38+), 5 XP (71+), 12 XP (93+), 20 XP (111+)**, 3 ticks per soil
(2 with the master archaeologist's outfit or Sift Soil, 1 with both).

Material-yield formula (wiki `Screening#Formula`):
`stat_random = m × floor(31 + (level-1) × (high-31) / 98)` with `m = 10000` (10700 with the master
outfit) and `high` = 75 (≤37), 88 (38–70), 105 (71–92), 140 (93–110), 194 (111+); roll
`0 ≤ r < 2,550,000`; if `stat_random < r` nothing is produced. Otherwise a 1/1000 roll gives an
artefact from a random eligible hotspot for that soil, else a material from that hotspot's weighted
material table.

### 2.4 Cache support scenery and NPCs

| Purpose | 950 ids | Options |
| --- | --- | --- |
| Archaeologist's workbench | 115421, 125133 | `Restore`, `Store` |
| Archaeologist's workbench (inert) | 118958 | none |
| Material storage container | 117403, 117404, 125134, 129017 | `Store`, `Deposit all`, `Configure` |
| Material storage container (inert) | 116438 (`Store` only), 118959, 132092 | — |
| Screening station | 115418 | **none — no option at all** |
| Museum donation bin | 115423 | `Donate`, `Donate all` |
| Dig sites map | 116436 | `View` |
| Soil covers (`Uncover`) | 116392 Senntisten soil, 117099 / 121153 Ancient gravel, 116659 Saltwater mud, 116815 Fiery brimstone, 117200 Aerated sediment, 117363 Earthen clay, 119073 / 130305 Volcanic ash, 137424 Mossy peat, 117924 Soil, 129956 Fertile soil | `Uncover` |
| Material caches | 60+ distinct ids (`Material cache (<material>)`), plus `Material cache (depleted)` replacements 116374, 116382, 116394–116397 | `Excavate`, `Survey` |
| Collector NPCs (`Archaeology collection`, menu option 5) | 1923/1925 Eblis, 2253/2567/11569 Wise Old Man, 4493 General Bentnoze, 4494 General Wartface, 5930 Art Critic Jacques, 7051 Chief Tess, 17136 Soran, 22345 Artiefax, 26406 Giles, 26843 Velucia, 26920 Isaura, 26921 Lowse, 26922 Sir Atcha, 26925 Xephos, 27287 Sharrigan | `Talk to` … `Archaeology collection` |
| Qualifications | 26931 Acting Guildmaster Reiniger | `Check qualifications` |
| Guild shop | 26932 Matty Ock | `Trade` |
| Consumables | 49946 Material manual, 49947 Hi-spec monocle, 49948 Tarpaulin sheet, 49949 Archaeologist's tea | `Read`/`Wear`/`Place`/`Drink` |
| Currency / misc | 49424 & 49430 Chronotes (stackable), 49538 Archaeological soil box, 49952–49955 Tetracompass pieces, 49956 Tetracompass (unpowered, level-50 recipe, 2,065 XP), 49957 Tetracompass (powered), 49958 Ancient casket, 50161/50245 Auto-screener v1.080 | — |

### 2.5 What the 950 cache does *not* contain

An index-22 scan of all 35,607 non-empty structs found **no** struct describing an excavation
hotspot (the only 5 hits were unrelated Tombstone cosmetics). This engine's `ObjectDefinitions` has
no client-script parameter table at all, so hotspot level / XP / hitpoints / drop tables are **not**
readable from the cache and must come from a wiki-sourced data file.

---

## 3. (A) Inaccuracies

Severity: **high** = wrong XP, wrong rate or a missing core mechanic that changes progression;
**medium** = wrong model or missing surface with a working fallback; **low** = cosmetic or edge case.

| # | Item / method | Current value | Wiki value | Cache value | Wiki page | Sev |
| --- | --- | --- | --- | --- | --- | --- |
| A1 | Excavation success chance | 100% — every attempt yields an item | `0.21 + focus × 0.0111` base | — | Module:Archaeology Hotspot Calculator Module; Module:Skill_calc/Archaeology/data | high |
| A2 | Failed-attempt XP | no failure state, so never awarded | per hotspot `failxp` (Centurion 1.0, Venator 0.7) | — | Excavation hotspots; Centurion remains; Venator remains | high |
| A3 | Successful-attempt XP | `level × 2.0` → Centurion 2.0, Venator 10.0 | Centurion 8.0, Venator 6.3 (per-hotspot `successxp`) | — | Centurion remains; Venator remains | high |
| A4 | Artefact (bar complete) XP | `level × 5.0` → Centurion 5.0, Venator 25.0 | Centurion 80.0, Venator 70.0 (`artefactxp`) | — | Centurion remains; Venator remains | high |
| A5 | Discovery progress ("hitpoints") | Centurion 10, Venator 32 units; `+precision/5` per dig | Centurion 25, Venator 1235; **−precision** per successful hit | — | Excavation hotspots; Module:Skill_calc/Archaeology/data | high |
| A6 | Excavation cycle length | 3 ticks | 4 ticks (`p.tick = 4`) | — | Module:Skill_calc/Archaeology/data | medium |
| A7 | Soil | never dropped | 14% independent chance per attempt; Centurion → Senntisten soil, Venator → Ancient gravel | items 49516, 49517 exist | Archaeology#Soils; Screening | high |
| A8 | Mattock focus | not modelled (no field) | 0,1,1,2,2,3,3,4,4,5,5,6,6,7,9 — drives the success formula | — | Mattocks; Module:Skill_calc/Archaeology/data | high |
| A9 | Material drop model | strict 50/50 between two ids, always granted | weighted per-hotspot table rolled only on success (Centurion 1/2 + 1/2; Venator 1/2 + 1/2) | — | Centurion remains; Venator remains; Materials (Archaeology) | medium |
| A10 | Artefact selection | uniform `random(2)` | equal base chance **with bad-luck mitigation** halving a repeat across the last five artefacts | — | Archaeology#Artefacts | medium |
| A11 | Uncover / Survey | neither option handled | hotspots start as a soil-named cover with `Uncover`; uncovering awards `artefactxp / 2`; `Survey` opens the level/loot popup | cover objects 116392, 117099, 116659, 116815, 117200, 117363, 119073, 121153, 130305, 137424, 117924 | Excavating; Centurion remains; Venator remains | medium |
| A12 | Restoration coverage | 3 hard-coded product ids | 231 restorable artefacts | **242** items with `2640=28, 2641=64, 2646=1` | Artefacts | high |
| A13 | Material coverage | 4 ids in `MATERIAL_IDS` | 46 materials | all 46 carry `770=27` and a level in `771` | Materials (Archaeology) | high |
| A14 | Hotspot coverage | 2 sites | 101 hotspots (93 trainable) | 176 objects carry an `Excavate` option | Excavation hotspots | high |
| A15 | Hotspot placement | `populateRegion(13365)` spawns both beside the Archaeology Campus at 3363,3393 and 3363,3384 | Centurion remains is at 3388,3394; Venator remains is at Kharid-et | the map already places the Campus workbench (3355,3393), donation bin (3350,3401), screening station (3378,3383) and dig-sites map (3327,3373) | Centurion remains; Kharid-et Dig Site | medium |
| A16 | Centurion remains availability | always excavatable | tutorial only — "cannot be excavated after completing the tutorial" | — | Centurion remains | low |
| A17 | Centurion artefact table | `first = second = 49741` (same id twice) | one artefact only (Centurion's dress sword, "Always") | — | Centurion remains | low |
| A18 | Tool-belt mattock rule | any mattock with precision > 0 may be belted (`Native950Toolbelt` line 70) | cannot belt a mattock above your level; belting steel-or-better returns the previous one | — | Archaeology#Mattocks | low |
| A19 | Material storage capacity | 64 slots, no gate | 25 distinct materials, upgradable to 40 via Qualifications | — | Archaeology#Materials; Material storage container; Qualifications | low |
| A20 | Ninbaradari mural restoration level | not implemented | 88 | **82** (`2645`) on item 61740 — cache wins for revision 950 | Artefacts | low |
| A21 | Restoration cycle length | 3 ticks per artefact | not documented | — | — | low (unverified local value; state it, do not change blindly) |
| A22 | Excavation animation | `Animation(830)` — generic digging | a dedicated excavation animation exists in retail | 830 is pinned and verified; no Archaeology-specific sequence identified | Excavating | low |

Verified-correct and **not** to be changed: all 15 mattock precision values, all 15 mattock cache
level gates, the three implemented restoration levels/XP/inputs, the material and artefact item ids
of both implemented sites, and the blue progress-gauge channel. Cross-checking the wiki artefact
table against the cache over all 231 resolved artefacts found **zero XP mismatches** and exactly one
level mismatch (A20).

---

## 4. (B) Missing content

Feasibility: **data** = rows on code paths that already exist; **code** = moderate new logic on
existing surfaces; **system** = needs an unbound interface, instancing or a large subsystem.
Priority: **high** = needed for a normal 1→99/120 progression.

| # | Missing content | Detail | Feas. | Pri. |
| --- | --- | --- | --- | --- |
| B1 | 239 more restoration recipes | The cache already describes every one. `recipes()` needs its hard-coded id list replaced by the full set and `materialSlot` must resolve all 46 materials, not 4. Levels 1–120 are covered. This is the skill's main XP source. | data | high |
| B2 | 42 more materials | `MATERIAL_IDS` extended **by appending** 42 ids (49446…61707). `MATERIAL_SLOTS` is already 64 and `archaeology int[64]` already persists, so no save change is needed. Each material's gathering level is in cache `771`. | data | high |
| B3 | ~91 more excavation hotspots | One row per hotspot: object id, level, successxp, failxp, artefactxp, hitpoints, soil id, weighted material ids, weighted artefact ids. All values are in `reports/archaeology-hotspot-join.tsv`; the object ids are cache-verified. Needs the `Site` enum replaced by a TSV-driven table. | data + code | high |
| B4 | Retail success/failure model | 4-tick attempts, `0.21 + focus×0.0111` success, `successxp`/`failxp`, precision subtracted from `hitpoints`, artefact at 0. Replaces `advanceProgress`. | code | high |
| B5 | Soil drops | 14% independent roll per attempt for the hotspot's soil id. 8 soil items exist and are unpinned. | code | high |
| B6 | Screening at the screening station | 8 cache recipes (soil → 2 materials). Level-banded XP 1/3/5/12/20 at 1/38/71/93/111, 3 ticks. **Object 115418 has no options**, so the interaction must be exposed another way (see C1). | data + code | high |
| B7 | Material-yield formula for screening | `stat_random` formula in §2.3, the 1/1000 artefact roll and the per-soil eligible-hotspot list. | code | medium |
| B8 | Mattock focus values | 15 values, one new array beside `PRECISION`. Required by B4. | data | high |
| B9 | Uncover / Survey | `Uncover` on the 11 soil-cover objects reveals the hotspot and awards `artefactxp/2` once; `Survey` reports level and loot as chat text. | code | medium |
| B10 | Artefact bad-luck mitigation | Track the last five artefacts and halve the weight of a repeat. Needs 5 saved slots (version-5 block). | code | medium |
| B11 | Per-hotspot saved progress | `excavation int[2]` cannot hold ~93 hotspots. Needs a bounded version-5 block. | code | high |
| B12 | Material caches | 263+ already placed in the map with `Excavate`/`Survey`. Each yields one material (+ soil at dig sites) and depletes to `Material cache (depleted)` like a tree. | data + code | medium |
| B13 | Real dig-site hotspot placement | The map places the support scenery but not the hotspots (see §5). Hotspots must be spawned per dig site from a coordinate table, the way `populateRegion` already spawns two. | data + code | high |
| B14 | Material storage container objects | 117403, 117404, 125134, 129017 carry `Store`, `Deposit all`, `Configure` — a real surface for the existing store/withdraw code, independent of the workbench. | data | medium |
| B15 | Chronotes and the museum donation bin | 115423 `Donate` / `Donate all`; chronote value per artefact is already in `reports/archaeology-wiki-artefacts.tsv`; bin pays 40% of collector value. Chronotes item 49424/49430 is stackable. | code | medium |
| B16 | Collections and collectors | 79 collections, 16 collector NPCs with menu option 5 already in 950. A dialogue-driven hand-in is reachable; the real collection log is not (C2). | data + code | medium |
| B17 | Archaeological soil box (49538) | `Fill` / `Empty` / `Inspect`; holds 50–500 soil by guild level; its contents are screened too. | code | medium |
| B18 | Tetracompass | Pieces 49952–49955 → 49956 (level 50, 2,065 XP, + 5 materials ×30), then 49957 powered with `Excavate`. The unpowered assembly is an ordinary cache recipe. | data | low |
| B19 | Balarak's sash brush (57022) | Cache recipe level 103, 36,666.6 XP; in use it is an off-hand giving +5% success and +5% precision. The recipe is data; the equip effect is code. | data + code | low |
| B20 | Consumable buffs | 49946 manual (+10% materials), 49947 monocle (×1.2 precision), 49948 tarpaulin (+10% soil), 49949 tea (×1.5 XP); 20 min each (30 with the master outfit). | code | low |
| B21 | Missing mattock identities | 49534 (second Bronze mattock), 49582/49583 augmented MoTaS, 59630 Pickaxe of the Ages (precision 80, level 1). | data | low |
| B22 | Tool-belt mattock rule | Refuse belting a mattock above the player's level; return the previous mattock when a better one is belted. | code | low |
| B23 | `;;nxt archaeology` teleport | No dev route exists. Campus workbench 3355,3393 (region 13365) and screening station 3378,3383 (13364) are real map coordinates. | data | medium |
| B24 | Pins for the new identities | 229 restored artefacts, 221 damaged artefacts, 44 materials, 21 soils and every new hotspot/cache/cover object are **unpinned** today. | data | high |
| B25 | Auto-screener v1.080 (50161) | An Invention level-67 recipe (`2640=27`); converts gathered soil to a material from the current hotspot only, never artefacts. | code | low |
| B26 | Time sprites | Per-hotspot sprite with precision multipliers ×2/×3/×4/×5 by level band and XP boosts ×1.1/×1.2. | code | low |

---

## 5. (C) Out of reach — blockers

| # | Item | Concrete blocker |
| --- | --- | --- |
| C1 | Retail screening interface | Object 115418 "Screening station" has **no menu options at all** in the 950 object definitions (`reports/archaeology-gap-probe.txt`, support-scenery section), and `resources/native950/ui-bindings-950.json` binds no Archaeology component. The retail screening screen is a client interface that is not bound. Workaround: expose screening through `Native950ProductionMenu.openChoices` from the workbench (115421/125133) or the material storage container (117403/117404/125134/129017), and say so. |
| C2 | Collection log / collectors' interface | The 16 collector NPCs exist and carry menu option 5, but the collection log interface (79 collections, per-collection reward screens) is unbound. Only a `Native950Dialogues` hand-in with chat feedback is reachable. |
| C3 | Material storage container interface | The retail container has its own grid with a 25→40 distinct-material cap and `Configure`. Unbound; the existing production-menu list is the only surface. |
| C4 | Relics and the relic power interface | `Relics`, `Relic powers` — a mastery/loadout screen with no binding; also needs monolith objects and per-relic combat/skilling effects. Out of scope for ordinary training. |
| C5 | Qualifications | 26931 offers `Check qualifications`, but the qualification screen and its material-storage/soil-box upgrades are unbound. |
| C6 | Mysteries and research | `Research`, `Mysteries` — researcher NPCs, timed research jobs and a research interface; no binding. |
| C7 | Ancient Summoning / Ancient Invention / potion recipes / artefact weapons | Reward systems gated behind relics, qualifications and other skills' unbound surfaces. |
| C8 | Sift Soil spell | The cache rows exist (`50547`…, `61712`, `58319`) and the spell is Lunar 91 with 93 Magic XP, but the Lunar spellbook is not a bound surface in this port. |
| C9 | Excavation hotspot popup on uncover | Retail opens a client popup listing the hotspot's level and loot. Unbound; replace with chat text. |
| C10 | Tetracompass dig / Ancient caskets | 49957 `Observe`/`Excavate` drives a map-clue flow with per-dig-site instanced digs; 49958 caskets roll a reward table. Needs a clue/instancing subsystem. |
| C11 | Dedicated excavation animation | No Archaeology-specific sequence was identified in the 950 cache; the generic digging `830` remains, pinned and verified. |
| C12 | Dig-site travel network | `Traveller's station` and the dig-sites map (116436 `View`) drive an unbound travel interface. `;;nxt` destinations are the practical substitute. |

---

## 6. (D) Prioritised implementation plan

### D1 — Cache-driven restorations (highest XP impact)

*Files:* `game/com/rs/game/player/client/Native950Archaeology.java`;
new `resources/native950/archaeology-fourthpass-950.properties` (pins);
new `resources/native950/archaeology-materials-950.tsv`.

1. Append the 42 missing material ids to `MATERIAL_IDS` **after** the existing four (49444, 49445,
   49460, 49514) so every saved store keeps its slot meaning. Full ordered list with cache levels is
   in `reports/archaeology-recipe-probe.txt` (`archaeology-level-params` section).
2. Replace the hard-coded `int[]{49742,49922,49924}` in `recipes()` with a scan driven by a new TSV
   of the 242 cache product ids (or an id range filter validated by the same `2640/2641/2646/2696`
   checks already present). Keep every existing param guard; keep XP as `2697/10`.
3. Pin every new item in a **new** file `resources/native950/archaeology-fourthpass-950.properties`
   (`item.<id>=<sha256>`, index 19 shift 8). 229 restored + 221 damaged + 44 materials + 21 soils are
   unpinned today — the exact id lists are in `/tmp`-free form in
   `reports/archaeology-recipe-probe.txt`.
4. Relax `verifyCacheBindings()`'s `recipes().size()!=3` assertion to assert the new expected count
   and re-assert the three known rows (level 1 / level 5 / 305.1 XP) so the existing guarantee holds.

*Acceptance:* extend `Native950InventionArchaeologyAcceptance` to restore one artefact per decade
band (levels 1, 12, 24, 36, 48, 60, 72, 84, 96, 108, 120), asserting exact level gate, exact input
consumption from store and backpack, exact `2697/10` XP, full-backpack refusal and cancellation.

### D2 — Retail excavation model

*Files:* `Native950Archaeology.java`; new `resources/native950/archaeology-hotspots-950.tsv`.

1. Replace the `Site` enum with a TSV-backed table: `objectId, name, level, successxp, failxp,
   artefactxp, hitpoints, soilItemId, materialId:weight;…, artefactId:weight;…`. Seed it from
   `reports/archaeology-hotspot-join.tsv` (93 trainable rows with cache-verified object ids).
2. Add a `FOCUS` array beside `PRECISION` (0,1,1,2,2,3,3,4,4,5,5,6,6,7,9).
3. Rewrite `processWithDelay`: 4-tick cycle; roll success at `0.21 + focus*0.0111`; on success
   subtract the mattock's full precision from remaining hitpoints, award `successxp`, and roll the
   weighted material table; on failure award `failxp` only; independently roll 14% for the soil item;
   when hitpoints reach 0 award `artefactxp`, grant a weighted artefact and reset.
4. Replace `advanceProgress` with hitpoint arithmetic and keep `progressBar` driven by
   `(hitpoints - remaining) * 100 / hitpoints`. Keep the existing reach/controller/combat/full-bag
   guards and the "no XP without a completed action" rule verbatim.
5. Keep `Animation(830)` and record it as an approximation (C11).

*Acceptance:* deterministic-seed tests that a bronze mattock needs `ceil(25/5)=5` successful hits on
Centurion remains; that fail attempts award `failxp` and no item; that soil appears at roughly 14%
over a large sample; that XP totals match `successxp × successes + failxp × failures + artefactxp`.

### D3 — Persistence for many hotspots (version 5)

*Files:* `Native950SkillProgress.java`, `Native950Archaeology.java`,
`tests/modern947/Native950SkillProgressTest.java`.

Keep `decode()` reading versions 1–4 exactly as today (including the fixed `excavation int[2]`).
Add, **at the very end** of `encode()` and guarded by `version >= 5`:

```
short  hotspotCount          (0..256)                      // per-hotspot remaining hitpoints
  repeated: int objectId, int remainingHitpoints           // remaining bounded 0..hitpoints
byte   artefactHistoryCount  (0..5)                        // bad-luck mitigation, B10
  repeated: int artefactItemId
short  uncoveredCount        (0..256)                      // hotspots already uncovered, B9
  repeated: int objectId
```

Bump the written version to 5, add `capture`/`restore` calls, and validate every field on decode
(unknown object ids dropped, remaining clamped to that hotspot's hitpoints). Describe these exact
bytes under a "Persistence" heading in the final report — the merge step consolidates all
version-5 additions.

### D4 — Soil and screening

*Files:* `Native950Archaeology.java`; `resources/native950/archaeology-soils-950.tsv`;
`Native950Interactions.java` (one branch).

1. Soil items 49516, 49517, 49519, 49521, 49523, 49525, 50696, 61709 pinned; dropped by D2 step 3.
2. Add the 8 screening recipes as `Native950Production.Recipe`s decoded from the cache exactly like
   restorations (`2640=28, 2641=64, 2646=2`), 3 ticks each.
3. XP is **not** in the cache: award the level band 1/3/5/12/20 at levels 1/38/71/93/111.
4. Implement the wiki `stat_random` yield formula and the 1/1000 artefact roll against the eligible
   hotspot list for that soil.
5. Surface: because 115418 has no options (C1), add screening rows to the existing workbench
   `choices(...)` menu and to the material storage containers 117403/117404/125134/129017. Record the
   deviation.

*Acceptance:* screening at levels 1/38/71/93/111 awards 1/3/5/12/20 XP; the level gate refuses a soil
above the player's level; a full backpack stops cleanly; nothing is consumed on refusal.

### D5 — Real placement, caches, uncover/survey, dev route

*Files:* `Native950Archaeology.java` (`populateRegion`), `Native950World.java` (no change needed —
the call already exists), `Native950DevelopmentCommands.java`, new
`resources/native950/archaeology-placements-950.tsv`.

1. Spawn hotspots at their real dig-site coordinates per region, reusing the existing radial
   free-tile `place()` helper only as a fallback. The map already provides the workbenches
   (3355,3393 in 13365 and 15 more), the donation bin (3350,3401), the screening station
   (3378,3383 in 13364) and the dig-sites map (3327,3373 in 13108) — do not respawn those.
2. Register `Excavate` on the material-cache objects already present in the map (263+ placements) with
   depletion to the matching `Material cache (depleted)` id and a level-scaled respawn.
3. Handle `Uncover` on the 11 soil-cover objects (award `artefactxp/2` once, recorded in the version-5
   block) and `Survey` (option 4) as chat text listing level, materials and artefacts.
4. Add `;;nxt archaeology` → 3355,3393 (Campus workbench) and `;;nxt digsite <name>` for the nine
   sites; keep `;;item`, `;;obj`, `;;npc` working.

### D6 — Chronotes, donation bin, collections

*Files:* new `Native950ArchaeologyCollections.java`; one `npcSkill` line in
`Native950Interactions.java`; `resources/native950/archaeology-collections-950.tsv`.

1. Give restored artefacts a chronote value from `reports/archaeology-wiki-artefacts.tsv`.
2. Museum donation bin 115423 `Donate` / `Donate all` → 40% of collector value in chronotes
   (item 49424/49430, stackable).
3. Route collector NPC option 5 (16 ids listed in §2.4) through `npcSkill`/`processNpcSkillApproach`
   into a `Native950Dialogues` hand-in that accepts the collection's artefacts and pays chronotes.
   The real collection log stays out of reach (C2).

### D7 — Polish

Tool-belt mattock rule (B22), the three missing mattock identities (B21), the material-storage
25/40 distinct-material cap (B19/A19), Centurion remains' tutorial-only gate (A16) and its duplicate
artefact entry (A17), and the consumable buffs (B20).

### Acceptance checks to add

Extend `Native950InventionArchaeologyAcceptance` (keep every existing assertion) and add
`Native950ArchaeologyTest` cases for:

- one restoration per decade band, exact cache level/XP/inputs, mixed store+backpack sourcing;
- the 4-tick cycle, the 21%+focus success roll, `successxp`/`failxp`/`artefactxp` totals, and
  hitpoint arithmetic per mattock tier;
- 14% soil roll and the correct soil id per hotspot;
- screening level bands 1/3/5/12/20 and the level gate per soil;
- uncover awards `artefactxp/2` exactly once and persists across a save round-trip;
- version-5 save round-trip, including reading a version-4 save unchanged;
- material-cache depletion and respawn;
- cancellation safety on every new action (walking, combat, controller change, stale object);
- `MATERIAL_IDS` slot stability: the first four ids keep slots 0–3.

### Pins needed

A new `resources/native950/archaeology-fourthpass-950.properties` (never edit the shared
`invention-archaeology-assets-950.properties`) with, at minimum:

| Kind | Count | Notes |
| --- | --- | --- |
| `item.` restored artefacts | 229 | of 242; 49742, 49922, 49924 are already pinned |
| `item.` damaged artefacts | 221 | of 223 |
| `item.` materials | 44 | of 46 |
| `item.` soils | 21 | all |
| `item.` screening/other recipe products | 17 | 8 station + 8 Sift Soil + Scorched sand |
| `item.` mattock/tool additions | 4 | 49534, 49582, 49583, 59630 |
| `item.` consumables/currency | ~12 | 49424, 49430, 49538, 49946–49949, 49952–49958 |
| `object.` hotspots | ~95 | every trainable hotspot object id |
| `object.` soil covers | 11 | 116392, 116659, 116815, 117099, 117200, 117363, 117924, 119073, 121153, 130305, 137424 |
| `object.` material caches | 60+ | plus the `(depleted)` replacements |
| `object.` support | 8 | 115418, 115423, 116436, 116438, 117403, 117404, 125134, 129017 |
| `npc.` collectors | 16 | if the pin file supports an `npc.` kind (index 18, shift 7) |

---

## 7. Wiki pages relied on

Archaeology · Archaeology/Level up table · Archaeology training · Archaeology tutorial ·
Excavation hotspots · Dig sites · Kharid-et Dig Site · Everlight Dig Site · Infernal Source Dig Site ·
Stormguard Citadel Dig Site · Warforge Dig Site · Orthen Dig Site · Senntisten Dig Site ·
Archaeology Guild · Archaeology Guild Shop · Archaeology Guild excavation site · Mattocks ·
Artefacts · Materials (Archaeology) · Material caches · Material storage container · Soil ·
Screening · Sift Soil · Chronotes · Collections · Relics · Relic powers · Research · Mysteries ·
Qualifications · Time sprite · Museum donation bin · Screening station · Auto-screener v1.080 ·
Archaeological soil box · Tetracompass piece · Ancient casket · Sign of the porter ·
Pickaxe of the Ages · Centurion remains · Venator remains · Legionary remains ·
Lodge bar storage · Lodge art storage · and the ~140 remaining per-hotspot pages cached under
`temp/skills4/wiki/archaeology/`.

Data modules: `Module:Skill_calc/Archaeology/data`, `Module:Archaeology Hotspot Calculator Module`,
`Module:Infobox Archaeology Excavation hotspot`, `Module:Hotspot artefacts`,
`Calculator:Archaeology`, `Calculator:Archaeology/Restoring artefacts`.
