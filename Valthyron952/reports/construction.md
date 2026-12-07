# Construction — fourth pass (revision 950)

Worktree `temp/skills4/wt/construction`, branch `skill/construction`, baseline `c1c2df5`.
Specification: `reports/construction-audit.md` (same worktree). This report records what was built, the
evidence for every value, the exact commands that were run, the persistence change, and every remaining
gap and local approximation.

Every number below is either decoded from the read-only 950 cache by a probe under `tools/`, or taken
from a named RS3 wiki page fetched with `s4_wiki` into `temp/skills4/wiki/construction/`.

---

## 1. Headline result

| | Baseline `c1c2df5` | This branch |
| --- | --- | --- |
| Construction products implemented | 45 | **651** of the 705 category-22 rows in the cache |
| — furniture | 45 | **597** |
| — planks / refined planks / timber frames / masonry | 0 | **11 / 11 / 11 / 1** |
| — protean plank bands | 0 | **20** |
| Highest reachable level band | 64 (Mahogany dresser) | **118** (Eternal gilded throne) |
| Rows at level 71+ | 0 | **200** |
| Source of furniture XP | 910 `HouseConstants.HObject` enum | wiki `Infobox Recipe`, re-checked against cache `2697` where the cache has one |
| Stations | 13704–13708 only | 139147/139586 furniture workbenches, 138127/138128/138129 POH benches, 139148/125052 sawmills, 125054 woodworking bench, 125053 stonecutter, legacy 13704–13708 |
| Plank making | none | 11 rows at a sawmill, 6 plank-selling NPCs, Barlak bone exchange |
| Mechanics | flat 3-tick loop, no nails, no boosts | cache `5446` build time + the plank-type speed milestones, nail bending, crystal saw / sculpting chisel, workbench level caps, furniture-plan unlocks |
| Construction level cap | 99 | **120** (the cap the 950 cache itself states — see §3) |
| Cache pins owned by this skill | 0 | 943 (`914` item, `14` object, `7` npc, `7` struct, `1` sequence) |

Level-band coverage of the shipped table (rows per band 1-10 … 111-120):
`101, 36, 42, 71, 60, 46, 95, 79, 50, 30, 32, 9`. Every band from 1 to 120 is populated; the
`Construction training#Fastest experience` progression items are all present (Crude wooden chair 61929,
Wooden bookcase 61951, Wooden round table 62547, Wooden long table 62545, Oak larder 61977, Teak long
table 62557, Mahogany long table 62565, Basic potion cauldron 62407, Eternal round table 62583, Eternal
long table 62581).

---

## 2. Files

### New, owned by this skill

| File | Contents |
| --- | --- |
| `game/com/rs/game/player/client/Native950ConstructionTables.java` | the product table: level/ticks/inputs/tools/alt-structs from the cache, XP from the TSV, the nail `stat_random` curve, the build-speed milestones, the hidden-boost calculation, the plan index |
| `game/com/rs/game/player/client/Native950ConstructionAction.java` | the Construction production loop: level-gated speed, nail bending, the requirement-only level boost |
| `game/com/rs/game/player/client/Native950ConstructionAssets.java` | SHA-256 cache pins and TSV reading for this skill only |
| `game/com/rs/game/player/client/Native950ConstructionPlans.java` | learned furniture plans, bounded and validated |
| `game/com/rs/game/player/client/Native950Sawmill.java` | plank / refined plank / timber frame / stone wall segment stations |
| `game/com/rs/game/player/client/Native950PlankSeller.java` | sawmill operators, plank makers, Bill and Barlak |
| `game/com/rs/game/player/client/Native950ConstructionFourthPassAcceptance.java` | the new acceptance program |
| `tests/modern947/Native950ConstructionTableTest.java` | JUnit for the pure logic and the shipped data files |
| `resources/native950/construction-fourthpass-950.tsv` | 651 rows: `itemId, family, xp, xpSource, name[, wikiTicks]` |
| `resources/native950/construction-plans-950.tsv` | 77 `planItemId → productItemId` unlock rows |
| `resources/native950/construction-fourthpass-950.properties` | 943 SHA-256 pins |
| `tools/Native950Construction*Probe.java`, `tools/build-construction-table.awk` | the read-only probes that produced every number here |
| `reports/construction-audit.md`, `reports/construction-cache-vs-wiki-950.tsv`, `reports/construction-wiki-furniture-recipes.tsv`, `reports/probe/*` | audit and evidence |

### Shared files, minimally edited

| File | Edit |
| --- | --- |
| `game/com/rs/game/player/client/Native950Interactions.java` | five one-line branches: `Native950Sawmill.handles` in the object admission, the sawmill approach, `acceptsItem` mode 10, `Native950PlankSeller.handles` in `npcSkill`/`processNpcSkillApproach`, and the backpack `Learn`/`Convert` route |
| `game/com/rs/game/player/client/Native950Production.java` | two additive overloads, `refusal(Player,int)` and `complete(Player,int)`, taking an *effective* level so a hidden requirement-only boost can be applied; the no-argument forms delegate with the player's own level, so nothing else changes |
| `game/com/rs/game/player/client/Native950ProductionAction.java` | `protected int effectiveLevel(Player)`, `protected boolean complete(Player)`, `protected int delay(Player)` hooks; `reported` widened to `protected` |
| `game/com/rs/game/player/client/Native950SkillProgress.java` | the version-5 learned-plan block, appended last (§7) |
| `content/com/rs/game/player/content/InterfaceManager.java` | `getNative950ProductionMenu()` accessor for the two-level material menu |
| `game/com/rs/game/player/client/Native950DevelopmentCommands.java` | `;;nxt construction` and its help line |
| `game/com/rs/game/player/Skills.java` | **one value**: `LEVEL_CAP[22]` 99 → 120 (§3) |
| `game/com/rs/game/player/client/Native950FarmingConstructionAcceptance.java` | repaired for the widened table (§8) |
| `game/com/rs/game/player/client/Native950ProductionThirdPassAcceptance.java` | mixed-nail assertion repaired for nail bending (§8) |
| `tests/modern947/Native950SkillModelTest.java` | the Construction cap, re-decoded from the cache (§3) |
| `tests/modern947/Native950SkillProgressTest.java` | save fixtures now count forward from the start of the block, so any appended version-5 block leaves them correct (§7) |

No change to `Skills.addXp`, the experience rates, `ActionManager`, `Native950Skilling`, `Native950SaveStore`,
the cache, any other skill's pin file or TSV, or `data/`.

---

## 3. The Construction level cap is 120 in this cache, not 99

This is the one cross-skill finding of the pass and it gates everything above level 99.

`Skills.LEVEL_CAP[22]` was `99`, and `tests/modern947/Native950SkillModelTest` asserted that value as
"the cap from each stat definition (28/9 opcode 1), cross-checked against enum 10865". Both were wrong
for this cache. Evidence (`tools/Native950ConstructionStatDefProbe.java`,
`tools/Native950ConstructionCapProbe.java`, output in `reports/probe/construction-levelcap-probe.log`):

* Flat index **28 group 9 file 0** holds one record per stat. Entry 22 is `16 00 78 03 14`:
  stat `0x16` = 22 Construction, cap `0x0078` = **120**.
  Decoding all 29 records reproduces the port's array exactly on the other 28 ids, so the parse is not
  in doubt: only Construction disagrees.
* **Enum 10865** (21 entries) maps `22 → 120`. The eight stats absent from the enum default to 99 and
  match the port. So the enum and the stat table agree with each other and disagree with the port.
* The cache also *contains* the content that needs the cap: 62583 Eternal round table level 106, 62581
  Eternal long table level 110, 62003 Gold sink level 115, 62615 Eternal gilded throne level **118**.
  With the cap at 99 those 200 rows could never be reached by any account.

Change made: `LEVEL_CAP[22] = 120`, with the raw bytes quoted in a comment beside it, and the test's
`CACHE_CAP[22]`, its 99/110/120 tally (9/8/12 → **8/8/13**) and its two "raised"/"unchanged" lists
updated to match. `getLevelCap` is a data constant; `addXp`, the XP curve, the rates and every other
part of the skill pipeline are untouched.

**Merge note.** If another branch also edits `LEVEL_CAP`, keep both corrections — this one changes only
index 22.

---

## 4. Where every value comes from

### 4.1 Levels, materials, tools, alternative materials, output count

Straight from the cache at load time, never from the TSV: `2645` level, `2655+n`/`2665+n` inputs,
`2675+n` alternative-ingredient structs, `2650..2652` tools, `2653` output count. A row whose product,
input, tool or struct is not SHA-256 pinned is dropped rather than approximated
(`Native950ConstructionTables.build`).

### 4.2 Experience

* **Planks, refined planks, timber frames, the stone wall segment and protean planks** carry cache param
  `2697` (base XP × 10). Those 43 rows are marked `cache` in the TSV and are **re-verified against the
  cache at load time** — a row whose TSV value has drifted from `2697/10` is rejected, not used.
* **The 597 furniture rows carry no XP param at all.** `tools/Native950ConstructionXpSearchProbe.java`
  scanned every item param on all 705 category-22 products, all 8,677 populated enums and all 35,607
  populated structs and found no cache home for post-rework furniture XP
  (`reports/probe/construction-xpsearch-probe.log`). Their XP is the wiki `Infobox Recipe` `skill1exp`
  from the 680 pages of `Category:Furniture`, extracted into
  `reports/construction-wiki-furniture-recipes.tsv` and joined to the cache in
  `reports/construction-cache-vs-wiki-950.tsv`. Those rows are marked `wiki`.

This replaced the 910 `HouseConstants.HObject` enum, which was wrong on 8 of the 45 shipped rows
(audit A-1…A-8: Crude wooden chair 66→**58**, Oak armchair 180→**135**, Teak armchair 180→**195**,
Mahogany armchair 280→**310**, Marble fireplace 500→**1,000**, Mahogany dresser 261→**281**,
Teak clock 142→**202**, Teak shelves 2 930→**330**). `HouseConstants` is no longer read by the
Native950 layer at all.

Recorded wiki/cache conflict (audit A-10): `Oak chair` 61933 is level **15** on the wiki and level
**19** in cache param `2645`. The cache value is used, per the shared brief.

### 4.3 Build time

Cache param `5446` where present — 10 ticks for plank-built furniture, 5 for the rest, 2/4/12 for
planks/refined planks/frames, matching the wiki exactly on the 33 rows where the wiki states a number.
Twenty-one rows have no `5446` at all (the 20 protean bands and 54460 Stone wall segment); for those and
only those the TSV's sixth column carries the wiki's own `ticks` field (8 and 4). A row with neither is
**rejected**, so no duration is invented.

On top of that, `Construction training#Method overview`'s level-gated milestones
(`Native950ConstructionTables.delay`): 20 % then 50 % faster at level 20/60 for plank, 50/70 for oak,
60/80 for teak, 85/99 for mahogany; eternal planks and every non-furniture family have no milestone.

**Engine convention, corrected at merge round 2.** This section previously said that the shared
`ActionManager` makes a recipe with delay *d* repeat every *d+1* ticks, that this was "true of every
production recipe in this engine (Cooking, Smithing, Fletching included)" and that the acceptance
therefore asserts `d+1`. **The second half of that was wrong.** Cooking, Smithing and Fletching already
return *T-1* for an intended cadence of *T*, and `tools/Native950TickConventionProbe.java` measured the
convention directly against the real `Player.processEntity()` loop: `return 0` gives a gap of 1 tick,
1 gives 2, 2 gives 3, 3 gives 4, 4 gives 5 and 5 gives 6. Returning the intended cadence verbatim, as
Construction did, made every build one tick (20-25%) slower than retail.

Construction now returns `Native950Skilling.cadence(T)` = *T-1* like every other skill, and the
acceptance asserts the observed spacing **is** the intended cadence.

### 4.4 Nails (`Nails#Construction use`)

* Grades, lowest first, exactly as retail draws the top-left-most stack:
  bronze 4819, iron 4820, steel 1539, black 4821, mithril 4822, adamant 4823, rune 4824.
* Per-grade `stat_random` low/high out of 255:
  64/200, 96/300, 128/400, 144/450, 160/500, 192/600, 224/700, interpolated
  `low + (clamp(level,1,99)-1)·(high-low)/98` — the same shape as the engine's existing
  `Native950Fishing.catchRoll`. Bronze never stops bending; every other grade eventually cannot.
* A bent nail is destroyed and another drawn; the eleventh consecutive bend is a guaranteed success.
* Only plank furniture needs nails. 28 of the shipped rows carry a nail struct (33784 ×1, 33785 ×2,
  33786 ×3, 33787 ×4, 53296 ×5, 53297 ×6, 53298 ×8), all seven pinned.
* Running out mid-build stops the action with "You don't have enough nails left.", no product and no XP.

**Local approximation:** the bends for one piece are rolled *before* the exchange and the nails they
destroy are consumed inside the same atomic transaction as the planks. Retail destroys the nails it has
already drawn before it stops; this port destroys none unless the whole piece completes. The difference
is only visible when a player runs out of nails part-way through one piece, and it is in the player's
favour. It is done this way because the brief requires atomic inventory exchanges.

### 4.5 Stations and their level caps (`Furniture workbench`, `Wooden workbench`, `Workbench space`)

| Object | Name and option | Cap |
| --- | --- | --- |
| 139147, 139586 | Furniture workbench `[Construct]` | none (120) |
| 138127 | Wooden workbench `[Work at, …, Move]` | 20 |
| 138128 | Steel framed workbench `[Work at, …, Move]` | 60 |
| 138129 | Reinforced steel framed workbench `[Work at, …, Move]` | none (120) |
| 13704–13708 | Workbench `[Work-at, …]` | 20/40/60/80/99, historical — kept so the third-pass routes still pass |
| 139148 | Sawmill `[Cut plank]` (Rimmington 2942,3219) | planks |
| 125052 | Sawmill `[Process planks]` (Fort Forinthry) | planks and refined planks |
| 125054 | Woodworking bench `[Construct frames]` | timber frames |
| 125053 | Stonecutter `[Cut stone]` | stone wall segments |

`handles()` now accepts `Construct`, `Work at` and `Work-at` (audit A-12). The option strings are the
cache's own (`reports/probe/construction-cache-bindings.txt`).

`tools/Native950ConstructionMapProbe.java` confirms that 139147 (2941,3229), 139148 (2942,3219),
139146 Furniture storage (2939,3220) and 139151 House portal (2937,3221) are present in the 950 **map
data** at Rimmington. The Fort Forinthry site (3281,3550) contains **none** of 125052/125053/125054 in
this cache's map data, so the refined-plank, frame and masonry families are only reachable by spawning
the object with `;;obj` — stated as a gap in §9.

### 4.6 Hidden boosts (`Furniture workbench`)

Crystal saw 9625 **+3** (backpack or equipped); the Prifddinas crystal saw 32633/32634 **+5** but only
when equipped, and not cumulative with the ordinary saw; a sculpting chisel 26573–26576/32271 adds **+1**
on top, giving +4 or +6. The boost is applied to the level *requirement* only — never to the experience
and never to the build speed — and only to the FURNITURE family, through the new
`Native950ProductionAction.effectiveLevel` hook.

### 4.7 Plank making and the plank sellers

| Plank | id | Level | XP (cache `2697`/10 = wiki) | Log | Fee at an operator (`Template:Sawmill facility`) |
| --- | --- | --- | --- | --- | --- |
| Plank | 960 | 1 | 3 | Logs 1511 | 100 |
| Oak plank | 8778 | 10 | 4.5 | Oak logs 1521 | 250 |
| Willow plank | 54860 | 20 | 6.5 | Willow logs 1519 | 250 |
| Teak plank | 8780 | 30 | 9 | Teak logs 6333 | 500 |
| Maple plank | 54862 | 40 | 12 | Maple logs 1517 | 500 |
| Acadia plank | 54864 | 50 | 15.5 | Acadia logs 40285 | 500 |
| Mahogany plank | 8782 | 60 | 19.5 | Mahogany logs 6332 | 1,500 |
| Yew plank | 54866 | 70 | 24 | Yew logs 1515 | 2,000 |
| Magic plank | 54868 | 80 | 29 | Magic logs 1513 | 3,500 |
| Elder plank | 54870 | 90 | 34.5 | Elder logs 29556 | 5,000 |
| Eternal plank | 63190 | 95 | 40 | Eternal magic logs 58250 | 6,000 |

Refined planks (×4 planks → 1, 4 ticks) and timber frames (×3 refined → 1, 12 ticks) are equally
cache-backed, as is Stone wall segment 54460 (Limestone brick ×4, level 1, 40 XP).

NPC routes (`tools/Native950ConstructionNpcProbe.java` for the option strings):

* `Buy plank` on **4250** Sawmill operator (Varrock lumber yard, spawned at 3302,3492), **20309**
  Sawmill operator (Prifddinas, spawned at 2172,3339 plane 1), **18560** and **22674** Plank maker.
  The whole backpack of one log type converts at once for the fee per log, with **no Construction level
  requirement and no experience**.
* **42 / 5152 Bill** carry only `Talk to` in this cache, not `Buy plank`, so the same conversion list is
  offered from `Talk to` for those two ids.
* **5828 Barlak** (`Talk to`): Long bone 10976 → 1,000 gp + **1,550** Construction XP, Curved bone 10977
  → 2,000 gp + **2,250**, from level 30.

Two recorded wiki self-conflicts, resolved in the player's *dis*favour and stated rather than hidden:

1. `Plank`'s operator `Infobox Recipe` carries `skill1exp = 3`, but `Sawmill` says only the free
   Rimmington sawmill "awards a small amount of experience" and `Calculator:Construction/Plank making`'s
   operator table has no XP column. **Implemented: operators award no XP.**
2. `Construction` says the long bone gives 1,500 XP; `Barlak`'s own store table says 1,550. There is no
   cache value. **Implemented: 1,550**, from the more specific page.

### 4.8 Furniture plans

56 unnoted `Furniture plans: …` items exist in the cache, each with a `Learn` inventory option
(`tools/Native950ConstructionOptionProbe.java`). `resources/native950/construction-plans-950.tsv` maps
77 plan→product pairs. `Learn` consumes the plan and permanently unlocks its furniture; a locked product
is hidden from the build menu and refused by `start`. The learned set is the only Construction state that
has to survive a logout (§7).

### 4.9 Protean planks

Ten level bands (55168–55177, levels 1/10/20/30/40/50/60/70/80/90, XP 20/35/50/70/95/140/180/230/280/340
from cache `2697`) and the unstable set 56719–56728 at exactly ×1.1. Reached from the cache's own
`Convert` inventory option on 30037 / 56718; no station and no tools.

**Wiki-faithful behaviour, stated:** since the 24 July 2023 redesign a protean plank "produce[s] no
output other than XP" (`Protean plank`, update history), so the recipes here produce **no item** — the
cache still names a product item per band and that name is kept as the row's identity only. The same
page's body says 8 ticks per plank while its 2023 update note says 7; the body's **8** is used. The page
also carries a `{{Bugged|…|disabled}}` banner saying protean planks cannot currently be used at all after
the POH rework; this port keeps them working, which is a deliberate deviation in the player's favour.

---

## 5. Menu surface

The retail "Furniture Construction" interface is **not bound** in this cache: `ui-bindings-950.json` has
no entry for it, the production UI catalog has no category containing any furniture item id, and the
exhaustive enum scan found furniture ids in exactly one 28-entry display enum. The bound dialogue shows
three rows at a time, and a player carrying planks can match ~150 rows.

Local substitute (skill-owned, no change to `Native950ProductionMenu`): `Native950Construction.choices`
groups the buildable rows by their primary cache material (the first non-nail input) and opens a menu of
material groups; choosing one opens the rows inside it. A single group is opened directly, so a player
carrying one kind of plank still sees the recipes immediately. Stated as a deviation, not a fix.

Plank making needs no interface work: production UI catalog category **13148** already lists exactly the
11 plank ids, **16796** the refined planks, **16804** the frames and **16799** the stone wall segment.

---

## 6. Routing

* `Native950Interactions.skillOption` / `processSkillApproach`: `Native950Sawmill.handles` beside the
  existing `Native950Construction.handles`; the approach opens "Process materials".
* `itemOnObject`: new mode 10 for a sawmill (`Native950Sawmill.acceptsItem`), so *use logs on the sawmill*
  works; Construction keeps mode 6.
* `npcSkill` / `processNpcSkillApproach`: `Native950PlankSeller.handles` first, opening the conversion or
  bone list.
* `backpack`: `Native950Construction.handlesItem` routes the cache's `Learn` (furniture plans) and
  `Convert` (protean planks) options.
* `;;nxt construction` moves to 2941,3228 — directly south of the Rimmington furniture workbench, nine
  tiles north of the sawmill. The tile is verified walkable by `tools/Native950ConstructionTileProbe.java`.
  `;;item`, `;;obj`, `;;npc` and the other `;;nxt` routes are unchanged.

---

## 7. Persistence

`Native950SkillProgress` now writes **version 5**. Versions 1–4 still decode, and a version-4 profile
loads with an empty learned-plan set.

The new block is appended **last**, after the version-4 toolbelt block, and is delimited in the source by
`// --- Construction fourth pass (version 5 block, appended last) ---`:

```
encode() tail, after the toolbelt block:
  u16  learnedPlanCount        0 .. 128 (Native950ConstructionPlans.MAX_PLANS)
  i32  learnedPlanItemId       x learnedPlanCount, strictly ascending, no duplicates
```

Exactly `2 + 4·n` bytes, at most **514**, inside the existing `MAX_BYTES = 12288` cap. `decode` reads the
block only when `version >= 5`, rejects a count above 128 with an `IOException`, and
`Native950ConstructionPlans.validateSnapshot` rejects an unsorted, duplicated or oversized list outright
rather than repairing it. `capture`/`restore` are wired through `Native950SkillProgress`. No player file
was written or migrated.

**Merge note.** Other branches have also claimed version 5. This block is appended at the very end of
`encode()` and read last in `decode()`, so consolidating the version-5 layout only requires fixing the
order of the appended blocks; nothing before the toolbelt block moved. While consolidating, note that
`tests/modern947/Native950SkillProgressTest` no longer indexes the encoded array backwards from the end —
this branch changed `bytes.length - 13` to a forward offset constant (`RESEARCH_OFFSET`,
`TOOLBELT_LENGTH_OFFSET`) so that appending further blocks cannot silently move those fixtures onto the
wrong field.

---

## 8. Tests

### 8.1 Commands and results

```
source <project>/temp/skills4/tools.sh
s4_compile construction                                   # zero errors, zero warnings printed
s4_run construction com.rs.game.player.client.Native950ConstructionFourthPassAcceptance
  -> PASS Construction fourth pass: 651 table rows (597 furniture), 772 engine ticks, 1291 checks.
s4_run construction com.rs.game.player.client.Native950FarmingConstructionAcceptance
  -> PASS Farming/Construction: 36 crops, 597 furniture recipes, 11001 engine ticks, 18142 checks.
s4_run construction com.rs.game.player.client.Native950FarmingRoutingAcceptance
  -> PASS ... 633 pinned additional recipes, 220 engine ticks, 404 decoded encrypted 950 frames
s4_run construction com.rs.game.player.client.Native950ProductionThirdPassAcceptance
  -> PASS: all 33 new ordinary recipes ... mixed-nail construction, workbench limits and smelting timing
s4_run construction com.rs.tools.modern.Native950CachePreflight
  -> PASS 950 cache preflight  (all 943 Construction pins re-hashed against the cache)
s4_test construction Native950ConstructionTableTest                      -> OK (10 tests)
JUnitCore modern947.Native950SkillModelTest modern947.Native950SkillProgressTest
  modern947.Native950SaveStoreTest modern947.Native950DevelopmentCommandsTest
  modern947.Native950ActionsTest modern947.Native950ActionRouterTest modern947.Native950BindingsTest
  com.rs.game.player.client.Native950ProductionTest
  com.rs.game.player.client.Native950ProductionAlternativesTest
  com.rs.game.player.client.Native950SkillLevelCommandTest
  com.rs.game.player.client.Native950DevelopmentCommandWireTest
  com.rs.game.player.client.Native950ConstructionTableTest
  com.rs.game.player.client.Native950CacheItemsTest                       -> OK (148 tests)
```

Note that `s4_test` prefixes `com.rs.game.player.client.` to every name, so the `modern947`-package
tests above have to be run through `org.junit.runner.JUnitCore` directly.

All 48 `Native950*Acceptance` mains in the worktree were then run: **41 pass, 7 fail**, and the 7 are
exactly the 7 pre-existing baseline failures listed in the shared brief and in
`temp/skills4/baseline-acceptance-batch.json` — `Native950CraftingRoutingAcceptance`,
`Native950FishingCookingAcceptance`, `Native950MiningAcceptance`, `Native950ProductionAcceptance`,
`Native950ProductionSecondPassAcceptance`, `Native950SkillingAcceptance`,
`Native950SmithingAcceptance`, each still failing on its own "tool-less scenario must also empty the
toolbelt" assertion, none of them owned by Construction and none of them touched here. No program that
passed at the baseline fails on this branch.

### 8.2 What the new acceptance program asserts

`Native950ConstructionFourthPassAcceptance` (1,291 checks) measures the account's experience multiplier
once from a row whose XP the cache itself states, then asserts exact XP everywhere. It covers:

* all 11 plank rows: under-level attempt produces neither plank nor XP; at level, three logs → three
  planks, exact cache XP, and the observed loop is the cache's 2 ticks;
* refined planks (4 ticks), timber frames (12 ticks) and the stone wall segment (4 ticks, wiki), with each
  bench refusing the other families' recipes;
* the speed milestones both as a pure function and end to end — an observed 10/8/5-tick loop at levels
  1/20/60 for a plank piece;
* the four current workbench caps plus the two legacy ones; a level-33 piece is refused at 138127 with no
  XP and accepted at 138129;
* the nail curve for all seven grades; lowest grade drawn first with every grade in the backpack; bending
  actually destroying bronze nails over ten level-1 builds; one nail short aborting with no XP and no
  materials consumed; non-plank furniture needing no nails;
* the crystal saw unlocking a piece three levels early and changing the XP by nothing, the chisel adding
  +1, and the Prifddinas saw counting only when equipped;
* a plan-gated piece hidden from the menu and refused until `Learn`, `Learn` consuming the plan, a
  duplicate `Learn` refused, and the learned set round-tripping through the version-5 save block;
* protean conversion awarding exactly the cache XP and producing no item, with higher bands not offered;
* the operator converting a full backpack for the exact fee with no XP, a partial conversion when coins
  run short, refusals with no logs and with no coins, and all 11 fees;
* Barlak's level-30 gate, both bone prices and both XP values;
* the two-level material menu: one material opens the recipes directly, two materials open a group step
  that names each material and its row count, an empty backpack offers nothing and a distant station
  offers nothing;
* cancellation: `forceStop`, walking out of reach, and a stale unspawned station.

### 8.3 Repairs to pre-existing tests

* `Native950FarmingConstructionAcceptance` drove all 45 rows and asserted `amount(2347)==1 &&
  amount(8794)==1` after every build. With 597 rows it now asserts each recipe's *own* tools survive,
  stocks a nail input with the worst-case bend buffer and asserts at least the required amount was
  consumed, learns a plan-gated row's plan after first proving it is refused, runs at level 120 so the
  rows above 99 are exercised, and puts the hammer and saw on the tool belt for the two cache rows
  (62219 Vault door, 62599 Ornate jewellery box) whose materials need every backpack slot. Every other
  assertion in the program is unchanged.
* `Native950ProductionThirdPassAcceptance`'s mixed-nail batch used bronze then rune nails; bronze bends at
  level 99 (success 200/256), so the batch-for-batch switch is no longer exact with that grade. The
  scenario now uses adamant then rune, both of which never bend at level 99, keeping the assertion's
  intent — and its level-20 workbench-cap assertion — exactly as they were.
* `Native950SkillProgressTest` indexed the encoded block backwards from the end (`bytes.length - 13`),
  which the appended version-5 block moved onto the wrong field. It now uses forward offsets.
* `Native950SkillModelTest` — the Construction cap, see §3.

---

## 9. Remaining gaps

### Not built, and why (audit section C, unchanged)

* **C-1 Player-owned houses**, the point of the skill: needs a per-player instanced region built on the
  post-rework free-placement grid (the 910 `House.java` room grid is the pre-rework design), the
  **build-mode client interface**, which is unbound, per-player furniture placement persistence far
  beyond a bounded save block, and `Furniture storage` (139146) as a second container with its own
  interface. None of the four exists. Everything this pass built is therefore "make the furniture", not
  "place the furniture".
* **C-2 Furniture storage**, **C-3 Homesteads**, **C-4 the Furniture Construction interface** — all
  blocked on unbound interfaces (§5).
* **C-5 Construction Contracts** (level 40, estate agents 4247/20105 `Contracts`) — a full D&D.
* **C-6 Fort Forinthry building** — the 43 building/wall/gate rows and 63411 Eternal reinforcement are
  fully decoded and cache-XP-backed, but need a per-player fort instance and the quest gates. Their data
  is ready in `reports/construction-cache-vs-wiki-950.tsv` if the system ever lands.
* **C-7 Plank Make spell** (unbound spellbook, and a Magic method), **C-8 portable sawmill / plank maker
  machine**, **C-9 plank box** (a second container), **C-10 special teak/mahogany logs** (needs its own
  dialogue tree on top of the operator route), **C-11 God Statues / Dream of Iaia / Shifting Tombs / harp
  tuning**, **C-12 constructor's outfit bonuses** (the equipment-bonus pipeline lives in `Skills`, which
  the brief forbids changing).
* **C-13 Tablet making at a lectern** is *not* a Construction method: every entry of the lectern enum 8083
  has production category `2640 = 4` (Magic), with Magic levels and Magic XP in `2697`. It belongs to the
  Magic audit. `content/.../construction/TabletMaking.java` remains unreferenced.

### Cache rows deliberately not shipped (54 of 705)

| Count | Rows | Reason |
| --- | --- | --- |
| 44 | Fort Forinthry buildings, walls, gates, the lodestone and 63411 Eternal reinforcement | C-6; cache XP is decoded and recorded, the system is out of reach |
| 9 | 33769 Toy royal battleship, 62389 Wintumber tree, 62391 Chinchompa gravestone, 62671 Miscellania table, 62983 Wizard's tower sandcastle, 63037 Player-owned house diorama, 63646 Guthixian house portal, 63648 Guthixian torch, 63650 Guthixian grandmaster portal nexus | the wiki page exists but its `skill1exp` is **empty** (or, for the battleship, a `33.1–4436.0` range); excluded rather than guessed |
| 1 | 61880 Crude wooden chair (from 63212 Plank, from 63211 Logs) | a parallel quest/tutorial item set with no noted forms, duplicating 61929 |

The audit's B-14 ("57 furniture rows have no wiki XP yet") is now closed for **48 of the 57**. Their
experience lives on per-variant wiki pages (`Light cobblestone path (curved)`, `Cobweb (ceiling 3)`,
`Orange candles (4 candles 1)`, `House portal (marble)`, `Rune display case (catalytic)`,
`Candelabra (iron)`, `Granite farm wall (crumbling 2)`, `Stacked ceramic flower pots (level 10)`, …).
Each cache id was matched to its page by the **cache level and the cache material list**, never by
ordering: the six two-brick light cobblestone paths all cost 40 XP and the five-brick one costs 100, all
eight cobwebs cost 6, all four granite farm walls cost 1, each candle row's level and candle count is
unique, each House portal is identified by its plank or marble, each Rune display case by its rune set,
and each Candelabra by its bar. Nothing was assigned on a guess.

### Stations present in the cache but absent from the map

`tools/Native950ConstructionMapProbe.java` found none of 125052 / 125053 / 125054 at Fort Forinthry
(3281,3550) in this cache's map data, and only 4250 and 20309 of the seven plank NPCs appear in
`data/npcs/spawns.json`. So the refined-plank, timber-frame and stone-wall-segment families and the
18560/22674/42/5152/5828 NPC routes are implemented and tested but only reachable in a running world via
`;;obj 125052` / `;;npc 18560`. Placing them is a world-data change, not a skill change.

---

## 10. Every local approximation, stated

1. **Furniture XP has no cache source.** It is the wiki `Infobox Recipe` value for all 597 furniture rows.
   The 43 plank/refined/frame/masonry/protean rows use the cache's own `2697` and are re-checked against
   it at load time.
2. **Nine decorative furniture rows are excluded** because the wiki's own `skill1exp` field is empty for
   them (or a range, for the Toy royal battleship). They are not guessed. The other 48 of the audit's
   B-14 list were recovered from per-variant wiki pages and matched by cache level and materials.
3. **Build animation 3683** is retained from the 910 port for furniture; no cache param on a category-22
   item identifies an animation, and the sawmill families have none. Two further sequence pins the
   interrupted attempt had added (11902, 11903) had no derivation and were removed rather than claimed.
4. **Cache `5446` is treated as the tick count.** It is proven correct on the 33 plank/refined/frame rows
   where the wiki states a number. On furniture the per-page `ticks` field is editor-entered and
   inconsistent (4/5/6 against a cache value of 5 or 10); the `Construction training` guide's "10 ticks"
   statement matches the cache, so the cache wins. The 21 rows with no `5446` use the wiki's field.
5. ~~**The engine repeats a *d*-tick recipe every *d+1* ticks**~~ — **withdrawn at merge round 2**
   (§4.3). The measured convention is `return T-1` for an intended cadence of *T*; Construction was one
   tick slow and is now corrected, as are crafting, woodcutting, mining, fishing, firemaking,
   runecrafting, archaeology and farming.
6. **Nail bends are pre-rolled and consumed inside one atomic exchange** (§4.4) — slightly kinder than
   retail when a player runs out of nails part-way through a piece.
7. **Sawmill-operator plank buying awards no XP**, and **Barlak's long bone gives 1,550** — the two
   recorded wiki self-conflicts of §4.7.
8. **Protean planks produce XP only** (wiki), are given 8 ticks (wiki body, against its own update note's
   7), and are kept working although the wiki marks them disabled after the POH rework.
9. **The material-group pre-menu** is a local substitute for the unbound retail interface (§5).
10. **Furniture-plan gating** covers the 77 plan→product pairs in the shipped TSV. The cache flags only
    six products with `4135 = 1`; the wider set comes from the wiki's `Furniture plans` items, which all
    carry a real `Learn` option in the cache.
11. **No quest gates are applied.** `Sawmill` states that the Rimmington variant (139148) requires
    *There's No Place Like Home...*, and `Construction training` credits that quest with the first
    250 experience; the Fort Forinthry variant explicitly does **not** need *New Foundations*. This
    port has no quest system for these, so the Rimmington sawmill is open to everyone.
12. **`;;nxt construction`** is a development teleport, not retail content.

---

## 11. Wiki pages relied on

`Construction`, `Construction/Level up table`, `Construction training`, `Furniture`, `Module:Furniture
list`, `Flatpack`, `Update:Player Owned Housing Rework Out Now!`, `Workbench`, `Furniture workbench`,
`Wooden workbench`, `Steel framed workbench`, `Reinforced steel framed workbench`, `Workbench space`,
`Plank`, `Oak plank`…`Eternal plank`, `Refined Oak planks`…`Refined Elder planks`, `Oak frame`…`Elder
frame`, `Stone wall segment`, `Stonecutter`, `Sawmill`, `Template:Sawmill facility`, `Sawmill operator`,
`Plank maker`, `Bill`, `Portable sawmill`, `Nails`, `Steel nails`, `Calculator:Construction/Plank
making`, `Calculator:Construction/Flatpacks`, `Player-owned house`, `Homestead`, `Build mode`, `Furniture
storage`, `Furniture plans`, `Crystal saw`, `Crystal saw (Prifddinas)`, `Constructor's outfit`, `Master
constructor's outfit`, `Magic tablet`, `Lectern`, `Barlak`, `Butler`, `Construction contract`, `Fort
Forinthry`, `Protean plank`, `Plank box`, `Crude wooden chair`, `Oak larder`, `Wooden long table`,
`Eternal long table`, `Basic potion cauldron`, `Oak armchair`, `Teak armchair`, `Mahogany armchair`,
`Marble fireplace`, `Mahogany dresser`, `Teak clock`, `Teak shelves 2`, `Wooden shelves 2`, `Oak chair`,
plus the 680 pages of `Category:Furniture` fetched in bulk.
All cached under `temp/skills4/wiki/construction/`.
