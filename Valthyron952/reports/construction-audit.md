# Construction — fourth-pass gap audit (revision 950)

Worktree `temp/skills4/wt/construction`, branch `skill/construction`, baseline `c1c2df5`.
Every number below is either (a) decoded from the read-only 950 cache by a probe under `tools/`, or
(b) taken from a named RS3 wiki page. Where the two disagree the cache value is the retail value for
this revision (shared brief rule) and both are recorded.

Evidence files committed with this report:

| File | Contents |
| --- | --- |
| `reports/construction-cache-vs-wiki-950.tsv` | master table: all 705 cache Construction products (id, level, XP, ticks, plan flag, tools, inputs, alt structs, SHA-256) joined to the wiki recipe (page, level, XP, ticks, materials) |
| `reports/construction-wiki-furniture-recipes.tsv` | 602 `Infobox Recipe` rows extracted from the 680 pages of `Category:Furniture` |
| `reports/probe/construction-fourthpass-probe.log` | raw output of `tools/Native950ConstructionFourthPassProbe.java` |
| `reports/probe/construction-currentrows-probe.log` | the 45 shipped rows, port value vs cache value, from `tools/Native950ConstructionCurrentRowsProbe.java` |
| `reports/probe/construction-xpsearch-probe.log` | exhaustive enum/struct/param search for a cache home for furniture XP |
| `reports/probe/construction-cache-bindings.txt` | station objects, plank NPCs, sequences, structs and the tablet enum with SHA-256 pins |

---

## 0. The flatpack / POH-rework question — settled

A previous attempt reported, unverified, that "flatpacks are deleted content post-July-2026 POH rework".
That is **half right, and the half that is wrong changes the whole plan.**

**What the live wiki says.** `Flatpack` carries `{{Deleted content|Flatpacks|plural=yes|update=[[Update:Player
Owned Housing Rework Out Now!]]}}`. `Update:Player Owned Housing Rework Out Now!` is dated **13 July 2026**
and is also the 120-Construction update. `Workbench space` is now a redirect to `Workbench space (historical)`.

**What the 950 cache actually contains.** The cache is **post-rework**, not the 2024-era snapshot the shared
brief assumes. Proof:

| Evidence | Value in the 950 cache | Wiki |
| --- | --- | --- |
| `grep -ic flatpack dumps/items.txt` | **0** — no item is named `(flatpack)` | flatpacks deleted |
| item 61929 `Crude wooden chair` | present, production category 22, level 1, `Plank x2` + nail struct 33785, noted form 61930 | `Crude wooden chair`: `release = 13 July 2026`, `id = 61929` |
| object 139147 `Furniture workbench` [Construct] @ 2941,3229 (Rimmington, loaded in map data) | present | `Furniture workbench`: `release1 = 13 July 2026`, `id1 = 139147` |
| object 139146 `Furniture storage` [Open, Deposit all] @ 2939,3220 | present | post-rework storage |
| object 139148 `Sawmill` [Cut plank] @ 2942,3219 | present | `Sawmill`: `release3 = 13 July 2026`, `id3 = 139148` |
| object 139151 `House portal` options `[Enter house, Visit a friend's house, Homestead centre, Visit homestead]` | present | homesteads are a rework feature |
| item 63190 `Eternal plank` level 95, 40 XP; 62583 `Eternal round table` level 106; 62581 `Eternal long table` level 110; 62003 `Gold sink` level 115 | present | 120 Construction |

**Conclusion.** Flatpacks are gone from retail *and* from this cache. The items the port builds today
(61929…62113) are **not flatpacks** — they are the post-rework *furniture* items introduced on 13 July 2026.
`Native950Construction` labels every recipe `"Flatpack: <name>"`, cites the flatpack calculator in the
third-pass report, and enforces the *historical* `Workbench space` tier caps. The identities it uses are
current; the naming, the XP source and the station policy are pre-rework. There is **no conflict** between
wiki and cache to resolve here: both describe the same post-rework system, and the port is the outlier.

**Where furniture XP lives — answered.** It is **not in the cache**. `tools/Native950ConstructionXpSearchProbe.java`
scanned every item param on all 705 category-22 products, all 8,677 populated enums and all 35,607 populated
structs:

* Param `2697` (base XP ×10) is present on only **99 of 705** products — the plank, refined-plank, frame,
  Fort Forinthry and protean rows. All **606 furniture items carry no XP param at all** (61929's complete
  param set is `23, 31, 1397, 2195, 2640, 2645, 2650, 2651, 2655, 2665, 2676, 2696, 5417, 5446` — no value
  equal to 58 or 580).
* No enum is keyed by a furniture item id. The only enum that *mentions* furniture ids is 12974 (28 entries,
  a display list, no XP). The single struct hit (2675) is the unrelated "Orange stall".

So post-rework furniture XP must come from a **new server-side table sourced from the wiki**. The port
currently takes it from the 910-era `HouseConstants.HObject` enum, which is pre-rework data and wrong on
8 of the 45 shipped rows (section A).

---

## 1. What is implemented today (exhaustive)

### 1.1 `game/com/rs/game/player/client/Native950Construction.java` (21 lines)

| Aspect | Current behaviour | Source |
| --- | --- | --- |
| Recipe set | 45 rows, from `resources/native950/construction-furniture-950.tsv` (`HObject name` → cache item id) | TSV |
| Admission filter | item param `2640 == 22`, `2645` level in 1…120, every input item pinned, every alt struct pinned | cache |
| Level | cache param `2645` | cache (correct) |
| **XP** | `HObject.getXP()` — the 910 enum | **910 source, not wiki/cache** |
| Inputs | cache `2655+n` / `2665+n` | cache (correct) |
| Alternative inputs | cache `2675+n` struct; the *selected* grade is the one that appears in `HObject.getRequirements()` — always steel nails 1539; `withAlternatives` then admits every grade in the struct with the same amount | cache + 910 |
| Tools | hard-coded `2347` hammer, `8794` saw (cache `2650`/`2651` agree) | correct |
| Animation | hard-coded `3683` | 910 build animation, unverified for 950 |
| Delay | hard-coded **3 ticks** for every row | local approximation |
| Output | 1× the product item | correct |
| Station admission | `isStation`: object pinned, type 0…22, no transform, size 1…8×1…8, and `(id 13704…13708 or name == "Furniture workbench")` | mixed |
| Option admission | `handles`: option text `"Construct"` or `"Work-at"` | see A-12 |
| Tier cap | `workbenchLimit`: 13704→20, 13705→40, 13706→60, 13707→80, 13708→99; anything else → 120 | historical `Workbench space` |
| Reach | `Native950Mining.current/inReach`, no pending walk, not teleported | correct |
| Menu | `Native950ProductionMenu.openChoices("Construct furniture", …)`, rows filtered to recipes holding a non-nail input | correct |
| Startup check | `verifyCacheBindings()` asserts exactly **45** recipes | brittle |

### 1.2 Data

* `resources/native950/construction-furniture-950.tsv` — 45 lines, `HOBJECT_NAME<TAB>itemId`.
* `resources/native950/farming-construction-assets-950.properties` — 472 pins shared with Farming:
  194 `item.`, 240 `object.`, 6 `sequence.`, 5 `struct.`, 19 `varbit.`, 5 `varp.`.
  Construction-relevant object pins: **13704–13708, 139147, 139586** only.
  Alt-struct pins: the seven nail structs the shipped rows use.

### 1.3 Routing

* `Native950Interactions:789` — `Native950Construction.handles(object, option)` admits the object option.
* `Native950Interactions:828` — opens the production menu on the approach.
* `Native950Interactions:1402/1447` — `acceptsItem` → mode 6, so *use plank/nail/hammer/saw on the station* opens the same menu.
* No `npcSkill` route for any plank NPC; no `;;nxt` teleport for Rimmington or any Construction site.

### 1.4 Tests

* `Native950FarmingConstructionAcceptance` — drives all 45 rows (start, output, materials consumed, tools retained, XP increased). **Passes at baseline** (`baseline-acceptance-batch.json`, exit 0, 12 s).
* `Native950FarmingRoutingAcceptance` — encrypted 950 routing through the menu. **Passes at baseline** (exit 0, 14 s).
* `Native950ProductionThirdPassAcceptance` — mixed-nail batch counting on 61929, and the 13704 level-20 tier gate.
* No JUnit test covers Construction tables.

### 1.5 Inherited 910 code that is **not** reachable from the Native950 layer

* `content/.../construction/HouseConstants.java` (666 lines, `HObject`/`Room`/`Builds` enums) — only `HObject` level/XP/requirements are read.
* `content/.../construction/House.java` (1,623 lines) — POH build mode, rooms, servants, portals. Unreferenced by Native950.
* `content/.../construction/TabletMaking.java` (295 lines) — lectern tablet making. Unreferenced.
* `content/com/rs/game/activites/Sawmill.java` (235 lines) — **entirely commented out**; no plank making exists anywhere.
* `game/.../controllers/HouseController.java`, dialogues `EstateAgent`, `HousePortal`, `CreateRoomD`, `RemoveRoomD`, `PortalChamberD`, `ClimbHouseStairsD`, `WeaponsRackD`, `ConstructionGuide` — all 910 POH plumbing, unreachable.
* `content/.../skillingcontracts/impl/ConstructionContractList.java` — driven only from `House.java`.
* `content/.../dungeoneering/skills/construction/` — Dungeoneering-internal, out of scope.

---

## 2. What retail requires (wiki, levels 1–120)

Pages relied on (all fetched with `s4_wiki` into `temp/skills4/wiki/construction/`):
`Construction`, `Construction/Level up table`, `Construction training`, `Furniture`, `Module:Furniture list`,
`Flatpack`, `Update:Player Owned Housing Rework Out Now!`, `Workbench`, `Furniture workbench`,
`Wooden workbench`, `Steel framed workbench`, `Reinforced steel framed workbench`, `Workbench space`,
`Plank`, `Oak plank`…`Eternal plank`, `Refined planks`…`Refined Elder planks`, `Wooden frame`…`Elder frame`,
`Stone wall segment`, `Sawmill`, `Template:Sawmill facility`, `Sawmill operator`, `Plank maker`, `Bill`,
`Portable sawmill`, `Nails`, `Steel nails`, `Calculator:Construction/Plank making`,
`Calculator:Construction/Flatpacks`, `Player-owned house`, `Furniture storage`, `Furniture plans`,
`Magic tablet`, `Lectern`, `Barlak`, `Construction contract`, `Fort Forinthry`, `Protean plank`,
`Crude wooden chair`, `Oak larder`, `Wooden long table`, `Eternal long table`, `Basic potion cauldron`,
plus the 680 pages of `Category:Furniture` fetched in bulk.

### 2.1 The ordinary 1–120 progression (`Construction training#Fastest experience`)

| Band | Item | Cache id | Level | XP | Materials (cache) | Shipped? |
| --- | --- | --- | --- | --- | --- | --- |
| 1–3 | quest *There's No Place Like Home…* (250 XP) | — | — | 250 | — | n/a |
| 3–6 | Crude wooden chair | 61929 | 1 | 58 | Plank ×2 + nails ×2 (struct 33785) | yes (XP wrong) |
| 6–14 | Wooden bookcase | 61951 | 6 | 115 | Plank ×4 + nails ×4 (33787) | yes |
| 14–16 | Wooden round table | **62547** | 14 | 172 | Plank ×6 + nails ×6 (53297) | **no** |
| 16–33 | Wooden long table | **62545** | 16 | 228 | Plank ×8 + nails ×8 (53298) | **no** |
| 33–56 | Oak larder | 61977 | 33 | 480 | Oak plank ×8 | yes |
| 56–72 | Teak long table | **62557** | 56 | 720 | Teak plank ×8 | **no** |
| 72–80 / 99–106 | Mahogany long table | **62565** | 72 | 1,120 | Mahogany plank ×8 | **no** |
| 80–106 | Basic potion cauldron | **62407** | 80 | 2,618 | Bane bar ×5, Blood rune ×25, Eye of newt ×1 (plan-gated, param 4135=1) | **no** |
| 106–110 | Eternal round table | **62583** | 106 | 3,120 | Eternal plank ×6 | **no** |
| 110–120 | Eternal long table | **62581** | 110 | 4,160 | Eternal plank ×8 | **no** |

The port therefore has **no retail method at all above level 70**: the highest shipped rows are Mahogany
bench (57) and Marble fireplace / Mahogany dresser (63/64), and even those are dead ends.

### 2.2 Plank making — completely absent

Object `139148 Sawmill` [Cut plank] at **2942,3219 (Rimmington, verified loaded in 950 map data)** and
`125052 Sawmill` [Process planks] (Fort Forinthry). Free, 2 ticks per plank, awards Construction XP.
The 11 rows are fully cache-backed (`2697` matches the wiki exactly on every row):

| Plank | id | Level | XP (cache 2697/10 = wiki) | Logs | Ticks (5446 = wiki) |
| --- | --- | --- | --- | --- | --- |
| Plank | 960 | 1 | 3 | Logs 1511 | 2 |
| Oak plank | 8778 | 10 | 4.5 | Oak logs 1521 | 2 |
| Willow plank | 54860 | 20 | 6.5 | Willow logs 1519 | 2 |
| Teak plank | 8780 | 30 | 9 | Teak logs 6333 | 2 |
| Maple plank | 54862 | 40 | 12 | Maple logs 1517 | 2 |
| Acadia plank | 54864 | 50 | 15.5 | Acadia logs 40285 | 2 |
| Mahogany plank | 8782 | 60 | 19.5 | Mahogany logs 6332 | 2 |
| Yew plank | 54866 | 70 | 24 | Yew logs 1515 | 2 |
| Magic plank | 54868 | 80 | 29 | Magic logs 1513 | 2 |
| Elder plank | 54870 | 90 | 34.5 | Elder logs 29556 | 2 |
| Eternal plank | 63190 | 95 | 40 | Eternal magic logs 58250 | 2 |

Refined planks (×4 planks → 1, 4 ticks, levels 1/10/20/30/40/50/60/70/80/90, XP 12/18/26/36/48/62/78/96/116/138)
and frames (×3 refined → 1, 12 ticks, XP 54/81/117/162/216/279/351/432/522/621) are equally cache-backed
and equally absent. `Stone wall segment` 54460: level 1, 40 XP, Limestone brick ×4, 4 ticks.

**The native Make-X grid for plank making is already bound**: `resources/native950/production-ui-catalog-950.properties`
category **13148** lists exactly `960,8778,54860,8780,54862,54864,8782,54866,54868,54870,63190`, and
category **16796** adds the refined planks, **16804** the frames, **16799** the stone wall segment.
No new interface work is needed for plank making.

### 2.3 Sawmill operator NPCs (logs + coins → planks, instant, whole backpack)

All present and named in the cache with a `Buy plank` option:
`4250 Sawmill operator` (Varrock lumber yard), `20309 Sawmill operator` (Prifddinas, 2172,3339 plane 1 —
map probe confirms the region loads), `18560 Plank maker` (Rimmington, 2954,3231), `22674 Plank maker`,
`42`/`5152 Bill` (Fort Forinthry).
Fees (`Template:Sawmill facility`): Logs 100, Oak 250, Willow 250, Teak 500, Maple 500, Acadia 500,
Mahogany 1,500, Yew 2,000, Magic 3,500, Elder 5,000, Eternal magic 6,000.
Special teak / special mahogany logs (×2) convert up to 27 logs free.

### 2.4 Nail mechanics (`Nails#Construction use`) — not modelled

* Only **plank** (960) furniture needs nails; oak/teak/mahogany do not. 28 of the 607 furniture rows carry a
  nail struct: 33784 (×1), 33785 (×2), 33786 (×3), 33787 (×4), 53296 (×5), 53297 (×6), 53298 (×8).
  Grades: steel 1539, bronze 4819, iron 4820, black 4821, mithril 4822, adamant 4823, rune 4824.
* Each nail rolls a `stat_random`; on failure the nail is destroyed ("You accidentally bend a nail."), up to
  10 consecutive bends, the 11th use is guaranteed. Success resets the counter.
* Per-grade success curve (low→high over levels 1→99, out of 255; bend = failure):
  bronze 64/200, iron 96/300, steel 128/400, black 144/450, mithril 160/500, adamant 192/600, rune 224/700.
  (Values >255 clamp, i.e. rune nails stop bending at ~level 8; bronze never stops.)
  The identical formula already exists in the engine: `Native950Fishing.catchRoll` —
  `low + (min(max(level,1),99)-1)*(high-low)/98`, clamped to 1…255.
* Retail picks the **top-left-most** nail stack in the backpack (effectively lowest grade first);
  running out mid-build aborts with "You don't have enough nails left."

### 2.5 Build time (`Construction training#Method overview`) — not modelled

Base: **10 ticks** per plank-based piece of furniture (cache param `5446` = 10 on 335 furniture rows);
**5 ticks** for the non-plank pieces (`5446` = 5 on 271 rows). Level-gated speed bonus:

| Plank type | 20 % faster (→ 8 ticks) | 50 % faster (→ 5 ticks) |
| --- | --- | --- |
| Plank | level 20 | level 60 |
| Oak plank | level 50 | level 70 |
| Teak plank | level 60 | level 80 |
| Mahogany plank | level 85 | level 99 |
| Eternal plank | none | none |

`5446` is confirmed as the tick count by the 33 plank/refined/frame rows where the wiki `ticks` field and
`5446` agree exactly (2 / 4 / 12). On furniture the per-page `ticks` field is editor-entered and
inconsistent (4, 5, 6 and 10 all appear against a cache value of 5 or 10); the training guide's "10 ticks"
statement matches the cache, so the cache is authoritative.

### 2.6 Station policy

| Station | Cache id | Max furniture level | Source |
| --- | --- | --- | --- |
| Furniture workbench (Rimmington 2941,3229) | 139147 | **no limit** | `Furniture workbench` |
| Furniture workbench (Lumbridge, Leagues) | 139586 | no limit | same |
| Wooden workbench (POH) | 138127 [Work at, Move] | **20** | `Furniture workbench`, `Wooden workbench` |
| Steel framed workbench (POH) | 138128 [Work at, Move] | **60** | `Furniture workbench` |
| Reinforced steel framed workbench (POH) | 138129 [Work at, Move] | **unlimited** | `Furniture workbench` |
| Workbench 13704–13708 [Work-at] | — | **historical** | `Workbench space` → `Workbench space (historical)` |

Invisible boosts at a furniture workbench: crystal saw 9625 **+3**, `Crystal saw (Prifddinas)` **+5**
(not cumulative, Prifddinas wins), plus sculpting chisel (26573–26576, 32271) **+1** on top → +4 / +6.
These stack with tea and spicy stew.

### 2.7 Other retail Construction XP

* **Barlak** (npc 5828, Dorgesh-Kaan): Long bone 10976 → 1,000 gp + **1,550** Construction XP; Curved bone
  10977 → 2,000 gp + **2,250** XP. Requires level 30 and owning a POH. (Note: `Construction` says 1,500 for
  the long bone, `Barlak`'s store table says 1,550 — wiki self-conflict, no cache value.)
* **Protean planks** (30037): 10 furniture items 55168–55177, levels 1/10/20/30/40/50/60/70/80/90,
  XP **20/35/50/70/95/140/180/230/280/340** (cache 2697, no wiki page). Unstable protean plank 56718
  gives 56719–56728 at exactly ×1.1 XP. One plank each, no tools, no station param.
* **Fort Forinthry** buildings (43 cache rows, e.g. Workshop T1 2,304 XP → Command centre T3 264,960 XP),
  walls and gates — all cache-backed with `2697`.
* **Harp tuning** (Prifddinas): 50 XP per 10 % tuned, level 75.
* **God Statues**, **Dream of Iaia**, **Shifting Tombs**, quest rewards — D&D / minigame sources.

### 2.8 Tablet making — **not a Construction method**

Enum 8083 (the lectern tablet list, 49 entries, e.g. 40260 Imperial district teleport … 50562 Trollheim farm
teleport) was decoded: every entry has production category `2640 = **4** (Magic)`, with Magic levels 1–92 and
Magic XP in `2697`. Tablet making at a lectern awards **Magic** XP, not Construction XP (`Magic tablet`,
`Lectern`). It belongs to the Magic skill's audit, not this one. Out of scope, recorded for the record.

---

## A. Inaccuracies (what is shipped and wrong)

Severity: **high** = wrong XP/level/material reaching a player; **medium** = wrong policy or timing;
**low** = cosmetic or brittle.

| # | Item / method | Current value (port) | Wiki value | Cache value | Wiki page | Sev |
| --- | --- | --- | --- | --- | --- | --- |
| A-1 | Crude wooden chair 61929 XP | **66** (`HObject`) | **58** | none (no 2697) | `Crude wooden chair` | high |
| A-2 | Oak armchair 61935 XP | **180** | **135** | none | `Oak armchair` | high |
| A-3 | Teak armchair 61939 XP | **180** | **195** | none | `Teak armchair` | high |
| A-4 | Mahogany armchair 61943 XP | **280** | **310** | none | `Mahogany armchair` | high |
| A-5 | Marble fireplace 61949 XP | **500** | **1,000** | none | `Marble fireplace` | high |
| A-6 | Mahogany dresser 62073 XP | **261** | **281** | none | `Mahogany dresser` | high |
| A-7 | Teak clock 62079 XP | **142** | **202** | none | `Teak clock` | high |
| A-8 | Teak shelves 2 61995 XP | **930** | **330** | none | `Teak shelves 2` | high |
| A-9 | XP source for *all 45* rows | 910 `HouseConstants.HObject` enum (pre-rework) | post-rework `Infobox Recipe` `skill1exp` | no XP param exists on any furniture item | §0 | high |
| A-10 | Oak chair 61933 level | 19 (cache) | **15** | **19** | `Oak chair` | low — cache wins, record both |
| A-11 | Build time, all 45 rows | flat **3 ticks** | 10 ticks base (plank furniture) | `5446` = 10 or 5 | `Construction training#Method overview` | medium |
| A-12 | `handles()` option text | `"Construct"` or `"Work-at"` | current POH benches use `"Work at"` (space) | 138127/8/9 options = `[Work at, …, Move]` | `Wooden workbench` | medium |
| A-13 | Workbench tier caps | 13704→20, 13705→40, 13706→60, 13707→80, 13708→99 | those objects are **historical**; current caps are 138127→20, 138128→60, 138129→unlimited | 13704–13708 still exist but are unplaced legacy | `Workbench space` (redirects to historical), `Furniture workbench` | medium |
| A-14 | Station recognition | only 13704–13708 + name "Furniture workbench" | 139147/139586 furniture workbenches **and** 138127/138128/138129 POH benches | 138127–138129 not pinned | `Furniture workbench` | medium |
| A-15 | Recipe label | `"Flatpack: <name>"`, menu title "Construct furniture" | flatpacks are deleted content; these are *furniture* | no `(flatpack)` item exists in cache | `Flatpack`, `Furniture` | low |
| A-16 | Nail grade selection | first grade with enough, else the most-held | top-left-most stack (lowest grade first) | struct lists steel first, then bronze…rune | `Nails` | medium |
| A-17 | Nail bending | none — nails never break | `stat_random` per nail, up to 10 consecutive bends | not in cache | `Nails#Construction use` | medium |
| A-18 | Crystal saw / sculpting chisel | not applied | +3 (or +5 Prifddinas), +1 chisel, → +4/+6 at a furniture workbench | items 9625/32633/32634, 26573–26576, 32271 present | `Furniture workbench` | medium |
| A-19 | Speed milestones | none | 20 %/50 % faster at plank-type-specific levels | — | `Construction training` | medium |
| A-20 | `verifyCacheBindings()` | `recipes().size() != 45` throws | — | — | — | low (blocks any expansion) |
| A-21 | Wooden shelves 2 61983 materials | cache `Plank ×3 + Soft clay ×6` (correct); `HObject` says clay ×3 | `Plank x3; Steel nails x3; Soft clay x6` | Soft clay ×6 | `Wooden shelves 2` | low (already correct, `HObject` is stale) |
| A-22 | Build animation | hard-coded 3683 for every row | not documented per item | no animation param on category-22 items | — | low (approximation, keep and state it) |

37 of the 45 shipped rows happen to agree with the wiki on XP; they are still unsourced, because they come
from a pre-rework enum that was never reconciled with the post-rework table.

---

## B. Missing content

Feasibility: **data** = new rows on code paths that already exist; **code** = moderate new logic on an
existing surface; **system** = needs an unbound interface, instancing or a large subsystem.
Priority: **high** = needed for a normal 1→120 progression; **medium**; **low**.

| # | Content | Cache evidence | Feasibility | Priority |
| --- | --- | --- | --- | --- |
| B-1 | **562 missing furniture items** (607 furniture rows in cache − 45 shipped). 550 of the 607 have a wiki XP already extracted into `construction-cache-vs-wiki-950.tsv`. By level band the port ships 6/94, 8/31, 8/37, 6/67, 9/57, 6/42, 2/90 for bands 1-10…61-70 and **0 of 189** for 71–120. | all 705 decoded, SHA-256 in the master TSV | **data** (new TSV + read XP from it instead of `HObject`) | **high** |
| B-2 | The whole top-end progression: Wooden round table 62547, Wooden long table 62545, Teak long table 62557, Mahogany long table 62565, Eternal round table 62583, Eternal long table 62581 | levels 14/16/56/72/106/110, inputs decoded | **data** | **high** |
| B-3 | **Plank making at a sawmill** — 11 plank rows at object 139148 (Rimmington 2942,3219) and 125052 (Fort Forinthry). Free, 2 ticks, cache XP. Make-X grid category 13148 already bound. | §2.2 | **code** (new station + option `"Cut plank"` / `"Process planks"`) | **high** |
| B-4 | **Refined planks (10) + frames (10) + Stone wall segment** at the Fort Forinthry sawmill / woodworking bench. Cache XP; grid categories 16796/16804/16799 already bound. | §2.2 | **data + code** | medium |
| B-5 | **Sawmill operator NPCs** — `Buy plank` on 4250 / 20309 / 18560 / 22674 / 42 / 5152, logs + fee → planks, instant, whole backpack, no level gate | §2.3 | **code** (`npcSkill` route + coin charge + dialogue) | **high** |
| B-6 | **Nail bending** with the per-grade `stat_random` curve, 10-bend cap, lowest-grade-first selection | §2.4 | **code** (formula already exists in `Native950Fishing.catchRoll`) | medium |
| B-7 | **Per-item build time** from cache `5446` plus the 20 %/50 % plank-type speed milestones | §2.5 | **code** (pass `5446` into `Recipe.delay`, add a milestone table) | medium |
| B-8 | **Correct station set and caps**: add 138127/138128/138129 (caps 20/60/∞) and accept `"Work at"`; retire 13704–13708 caps | §2.6 | **code** + 3 new object pins | medium |
| B-9 | **Protean plank furniture** — 55168–55177 and unstable 56719–56728, cache XP, one plank each, no station | 20 rows in master TSV | **data** | medium |
| B-10 | **Crystal saw / sculpting chisel invisible boost** at the furniture workbench | items present | **code** | medium |
| B-11 | **Barlak** long/curved bone exchange (npc 5828, items 10976/10977, 1,550 / 2,250 XP, level 30) | ids confirmed in dumps | **code** (dialogue + XP) | low |
| B-12 | **Fort Forinthry buildings** — 43 cache rows with `2697` (Workshop/Town hall/Chapel/Command centre/Kitchen/Guardhouse/Grove cabin/Ranger's Workroom/Botanist's Workbench T1–T3, walls, gates, lodestone) | all decoded | **system** (fort instancing, quest gates, per-player fort state) | low |
| B-13 | **Furniture plans gating** — 56 `Furniture plans: …` items unlock ~66 furniture pieces; the cache flags only 6 products (`4135 = 1`: 61881/61883/61885/61887 House portal, 62407 Basic potion cauldron, 63646 Guthixian house portal) | dumps + probe | **data** for the 6 flagged; **code + persistence** for the wiki-documented set | medium |
| B-14 | **57 furniture rows have no wiki XP yet** (decorative variants: candles, cobwebs, cobblestone paths, granite farm walls, stacked flower pots, plus House portal, Rune display case, PoH diorama, Wizard's tower sandcastle, Wintumber tree, Chinchompa gravestone, Candelabra, Toy royal battleship). Their pages exist under suffixed titles and must be fetched individually. | master TSV, `wikiXp` empty | **data** (one more wiki fetch pass) | low |
| B-15 | **`;;nxt` teleport** to Rimmington (2941,3229 furniture workbench / 2942,3219 sawmill) and Fort Forinthry (3281,3550) | map probe confirms both regions load | **code** (one row in `Native950DevelopmentCommands`) | low |

---

## C. Out of reach (flag, do not build)

| # | Retail feature | Concrete blocker |
| --- | --- | --- |
| C-1 | **Player-owned houses** (the whole point of the skill) | Needs (a) a per-player instanced region built from the post-rework free-placement grid — the 910 `House.java`/`MapBuilder` room grid is the *pre-rework* room system and does not match the 2026 design; (b) the **build-mode** client interface, which is unbound — no entry in `resources/native950/ui-bindings-950.json` and no production-catalog category contains any furniture id; (c) per-player persistent furniture placement (position, rotation, plane) far beyond the bounded version-5 save block the brief allows; (d) `Furniture storage` (object 139146) as a second, separate container with its own interface. None of the four exists. |
| C-2 | **Furniture storage deposit/withdraw** | Object 139146 is present and pinned-able, but its `Open` interface is unbound; there is no container surface to attach it to. Without C-1 it has no purpose. |
| C-3 | **Homesteads** (`House portal` 139151 options `Homestead centre` / `Visit homestead`) | Multi-player shared instancing on top of C-1. |
| C-4 | **The "Furniture Construction" interface** named on `Furniture workbench` | Not in `ui-bindings-950.json`; the production UI catalog has **no category containing a furniture item id**, and the exhaustive enum scan found furniture ids in exactly one 28-entry display enum. The existing 3-row `Native950ProductionMenu` dialogue is the only available surface, and it pages 3 rows at a time — with ~150 matching rows when a player holds planks that is 50 pages. Mitigation in D-6, not a fix. |
| C-5 | **Construction Contracts** (level 40, `Construction contract` 50916, estate agents 4247/20105 with a `Contracts` option) | A full D&D: contract generation, travel to ~dozens of NPC houses, per-house hotspot state, credit shop. `ConstructionContractList` exists but is driven only from `House.java` (C-1). |
| C-6 | **Fort Forinthry building and upgrading** | Per-player fort instance, `New Foundations` and the Fort Forinthry quest series as gates, building state persistence, `Stonemason` 28957 `Contribute resources`. The 43 recipes are decoded and cache-XP-backed, so the *data* is ready if the system ever lands. |
| C-7 | **Plank Make spell** (Magic 86, 90 Magic XP, 15 earth + 1 nature + 2 astral + 70 gp) | Spellbook UI is unbound; also a Magic-skill method. |
| C-8 | **Portable sawmill** 89769 `Make Planks` and `Plank maker (machine)` / `high capacity plank maker` | Portables spawning/decay and Invention machines are separate subsystems. |
| C-9 | **Plank box** 51022 (planks usable from the box as if in the backpack) | Needs a second inventory-like container bound to an interface; obtained from Construction Contracts (C-5). |
| C-10 | **Special teak / special mahogany log** free conversion (2 logs → up to 27 conversions) | Depends on the sawmill-operator dialogue (B-5) plus a two-item exchange branch; reasonable follow-up once B-5 exists, but needs its own dialogue tree. |
| C-11 | **God Statues, Dream of Iaia, Shifting Tombs, harp tuning** | Separate D&Ds / minigames / a Prifddinas Crafting activity. |
| C-12 | **Constructor's / Master constructor's outfit XP and level boosts** | Equipment-bonus pipeline lives in `Skills`, which the brief forbids changing. |
| C-13 | **Tablet making at a lectern** | Awards **Magic** XP (enum 8083 entries are all production category 4). Not a Construction method — reassign to the Magic audit. |

---

## D. Prioritised implementation plan

Every step names the files to touch, the data to add, the pins required and the acceptance checks to add.
Nothing here changes `Skills.java`, the scheduler, or any other skill's data file.

### D-1 (highest) — Re-base furniture on a wiki-sourced XP table

*Why first:* it fixes all 8 wrong XP values, removes the last dependency on the pre-rework `HObject` enum,
and is the precondition for adding any new row.

* **New data file** `resources/native950/construction-furniture-fourthpass-950.tsv`, one row per furniture
  item: `itemId  name  level  xp  ticks  nailStructId  wikiPage`. Seed it from
  `reports/construction-cache-vs-wiki-950.tsv` (columns `itemId`, `cacheName`, `cacheLevel`, `wikiXp`,
  `cacheTicks5446`, `cacheAltStructs`, `wikiPage`). Level, ticks, inputs, tools and alt structs stay read
  from the cache at load time; **only XP** comes from the TSV, because no cache field carries it.
* **New pin file** `resources/native950/construction-fourthpass-950.properties` — `item.<id>=<sha256>` for
  every new product and input, `object.<id>` for 139148, 138127, 138128, 138129, 125052,
  `npc.<id>` for 4250, 20309, 18560, 22674, 42, 5152, `struct.<id>` for 33784, 53296, 53297, 53298 (33785,
  33786, 33787 are already pinned). SHA-256 values are already in
  `reports/probe/construction-fourthpass-probe.log` (item index 19 shift 8, object 16/8, npc 18/7,
  struct 22/5). Do **not** edit `farming-construction-assets-950.properties`.
* **Edit** `game/com/rs/game/player/client/Native950Construction.java`:
  * drop the `HouseConstants.HObject` import and the `HObject.valueOf(row[0])` lookup;
  * read XP from the new TSV, reject a row whose XP is absent or outside 1…100000;
  * resolve the nail alternative from the struct directly (canonical = lowest-grade entry, alternatives =
    every entry with the same amount) instead of intersecting with `HObject.getRequirements()`;
  * change the label from `"Flatpack: "` to `"Furniture: "` (A-15);
  * replace the `size() != 45` assertion with `size() >= <new count>` plus a spot check of three known rows
    (61929 level 1 / 58 XP, 61977 level 33 / 480 XP, 62581 level 110 / 4,160 XP) (A-20).
* **Keep** `construction-furniture-950.tsv` in place so the merge is conflict-free; the new reader supersedes it.
* **Acceptance** (extend `Native950FarmingConstructionAcceptance`): for each of A-1…A-8, build one item and
  assert the exact XP delta; assert the recipe count and the three spot-checked rows.
* **JUnit** (new `tests/modern947/Native950ConstructionTableTest.java`): every TSV row parses, ids are
  unique and ascending, level 1…120, XP > 0, no row references an unpinned struct.

### D-2 — Add the full furniture set (562 new rows)

* Extend the D-1 TSV to all 550 furniture rows that have a wiki XP; leave the 57 of B-14 out until their
  pages are fetched (record the exclusion in the report).
* Priority order inside the file is irrelevant at runtime, but verify the band coverage afterwards:
  every 10-level band from 1 to 120 must have at least one row, and the `Construction training`
  progression items of §2.1 must all be present.
* **Acceptance**: assert that for each band 1-10 … 111-120 at least one recipe exists, and that the ten
  named progression items resolve with the exact level and XP of §2.1.

### D-3 — Plank making at a sawmill (new station, new recipe family)

* **New class** `game/com/rs/game/player/client/Native950Sawmill.java` (owned by this skill), modelled on
  `Native950Construction`: `isStation` accepts objects 139148 and 125052 (pinned); `handles` accepts option
  text `"Cut plank"` and `"Process planks"`; recipes are built straight from the cache for the 11 plank ids
  (`2645` level, `2697/10` XP, `2655/2665` log input, `5446` = 2 ticks, no tools).
* **Hook** one line each in `Native950Interactions` at the existing `skillOption` admission (`:789`),
  the approach dispatch (`:828`) and `itemOnObject` (`:1402`/`:1447`) — same shape as the Construction lines,
  so the merge stays local.
* The native Make-X grid needs no work: catalog category **13148** already lists exactly these 11 ids.
* **Acceptance** (new `Native950ConstructionFourthPassAcceptance`): make one plank of each of the 11 types,
  assert level gate, log consumed, plank produced, exact XP, and that the action is a 2-tick loop;
  assert an under-level attempt produces neither item nor XP; assert cancellation on walking.

### D-4 — Sawmill operator NPCs (`Buy plank`)

* **New class** `Native950PlankSeller.java`: NPC ids 4250, 20309, 18560, 22674, 42, 5152; option `Buy plank`;
  a dialogue offering each plank type the player is carrying logs for; charges the §2.3 fee per log from
  coins 995; converts the whole backpack at once (0 ticks); **no Construction level requirement and no XP**.
  *Recorded conflict:* `Plank`'s operator `Infobox Recipe` carries `skill1exp = 3`, but `Sawmill` states
  "Unlike most other methods, converting logs to planks via this sawmill is free, and awards a small amount
  of experience", and `Calculator:Construction/Plank making`'s operator table has no XP column. The no-XP
  reading is implemented; state this in the final report.
* **Hook**: one branch in `Native950Interactions.npcSkill` / `processNpcSkillApproach`.
* **Acceptance**: 28 logs + enough coins → 28 planks, coins debited by 28 × fee, no XP; insufficient coins
  converts only what is affordable and says so; no logs → refusal message.

### D-5 — Timing, stations and nails (mechanics pass)

* **Build time**: pass the cache `5446` value into `Recipe.delay` instead of the hard-coded 3, and apply the
  §2.5 milestone table (a small static `int[][]` keyed by the row's primary plank input id → {level20, level50}).
  Rounding: 10 → 8 at the 20 % milestone, 10 → 5 at the 50 % milestone; non-plank rows stay at their `5446` value.
* **Stations**: add 138127/138128/138129 to `isStation`, accept option `"Work at"` as well as `"Work-at"`,
  and replace `workbenchLimit` with 138127→20, 138128→60, 138129→Integer.MAX, 139147/139586→Integer.MAX,
  13704–13708 → keep the historical caps but mark them legacy in a comment.
* **Nails**: new `Native950ConstructionNails` helper —
  `success(level, grade) = clamp(low + (min(max(level,1),99)-1)*(high-low)/98, 1, 255)` with the §2.4
  low/high pairs (reuse the shape of `Native950Fishing.catchRoll`); on failure destroy one nail, emit
  "You accidentally bend a nail.", increment a per-action counter, force success on the 11th consecutive
  bend, reset on success; select the lowest-grade stack the player holds; abort the action with
  "You don't have enough nails left." when the stack empties. Consumption must stay inside the existing
  atomic exchange — reserve the worst case before committing XP, never award XP for a bent nail.
* **Boosts**: crystal saw 9625 / 32633 / 32634 → +3 (or +5 for the Prifddinas variant, not cumulative),
  sculpting chisel 26573–26576 / 32271 → +1 on top, applied only to the *level check* at a furniture
  workbench, never to XP.
* **Acceptance**: assert 10/8/5-tick completion at levels 1 / 20 / 60 for a plank row; assert a level-20-cap
  refusal at 138127 and success at 138129; assert a bronze-nail run at level 1 destroys nails and still
  completes; assert the 11th consecutive bend succeeds; assert running out of nails aborts with no XP;
  assert a crystal saw lets a level-`n-3` player build an `n` item and that XP is unchanged.

### D-6 — Menu usability for ~600 rows

The 3-row `Native950ProductionMenu` dialogue cannot present 600 recipes. Without touching the shared menu:
add a **material pre-filter** in `Native950Construction.choices` — group by the row's primary material
(plank / oak / teak / mahogany / eternal / steel bar / limestone brick / marble / soft clay / bolt of cloth /
other) and open a first dialogue of material groups, then the recipes inside the chosen group, capped at a
documented maximum per group. Keep the existing "use item on station" path opening the group that item
belongs to. This is a local change in the skill-owned class, not in `Native950ProductionMenu`.
State it in the final report as a deliberate local deviation from the unbound retail interface (C-4).

### D-7 — Secondary content

* Protean furniture (B-9): 20 cache-XP rows, no station — expose through the backpack `Use` route
  (`Native950Interactions.backpack`), one `Native950Production.Recipe` each.
* Barlak (B-11): dialogue on npc 5828, level 30 gate, 10976 → 1,000 gp + 1,550 XP, 10977 → 2,000 gp + 2,250 XP.
* Refined planks and frames (B-4): 21 more cache-XP rows on the Fort Forinthry sawmill/woodworking bench.
* `;;nxt construction` (B-15): teleport to 2941,3229 (furniture workbench, sawmill and plank maker all within
  15 tiles) with a second target at 3281,3550.
* B-14: one more wiki fetch pass for the 57 suffixed-title decorative pages, then add their rows.

### D-8 — Regression gate before the final commit

* `s4_compile construction` (full).
* `s4_run construction com.rs.game.player.client.Native950FarmingConstructionAcceptance` — must still pass
  with the widened recipe count.
* `s4_run construction com.rs.game.player.client.Native950FarmingRoutingAcceptance`.
* `s4_run construction com.rs.game.player.client.Native950ProductionThirdPassAcceptance` — note that its
  two Construction assertions must be updated in place, not deleted: the mixed-nail count on 61929 stays,
  and the "wooden workbench ignored level 20 limit" check must move from 13704 to 138127 (A-13/B-8).
* `s4_run construction com.rs.game.player.client.Native950ConstructionFourthPassAcceptance` (new).
* `s4_test construction Native950ConstructionTableTest` (new).

---

## Summary counts

* **Inaccuracies (A): 22** — 8 wrong XP values reaching players, 1 recorded wiki/cache level conflict,
  13 policy/timing/mechanic errors.
* **Missing content (B): 15 entries**, covering **562 missing furniture recipes**, 11 plank rows,
  21 refined-plank/frame rows, 20 protean rows, 6 NPC plank sellers, and the nail, timing, station,
  boost and plan-gate mechanics. Of the 705 Construction products in the cache the port ships **45 (6.4 %)**,
  and **0 of the 189 at level 71 or above**.
* **Out of reach (C): 13** — headed by the entire player-owned house system (unbound build-mode interface,
  no instancing, no placement persistence), Construction Contracts and Fort Forinthry.

## Local approximations this plan knowingly keeps

1. Furniture XP has **no cache source** and is taken from the wiki recipe tables; 57 decorative rows have no
   wiki XP yet and are excluded rather than guessed.
2. Build animation 3683 is retained from the 910 port; no cache param on a category-22 item identifies it.
3. Cache param `5446` is treated as the tick count. It is proven correct on the 33 plank/refined/frame rows
   where the wiki agrees exactly; on furniture the per-page `ticks` field disagrees (4/5/6 vs 5/10) and the
   `Construction training` guide's "10 ticks" statement is taken as confirming the cache.
4. Sawmill-operator plank buying awards no XP (see D-4 for the recorded wiki self-conflict).
5. The material-group pre-menu of D-6 is a local substitute for the unbound retail Furniture Construction
   interface.
6. Furniture-plan gating is implemented only for the 6 products the cache flags with `4135 = 1`; the wider
   wiki-documented plan set needs persistence that is out of scope for this pass.
