# Herblore (fourth skill pass, revision 950) — implementation report

Worktree `temp/skills4/wt/herblore`, branch `skill/herblore`, baseline `c1c2df5`.
The specification is `reports/herblore-audit.md` in this worktree; this file records what was built, the
evidence for every value, the exact commands run and every approximation that remains.

## 1. Summary

The whole Herblore table now comes out of the 950 cache instead of the 910 `HerbCleaning.Herbs`,
`Herblore.Ingredients` and `Herblore.RawIngredient` enums. The server served **143** Herblore rows at the
baseline, 25 of which carried wrong levels, wrong experience values or wrong products; it now serves **278**
(plus the unchanged four tar rows are part of that count, and one chocolate-grinding row is filed under
Cooking exactly as the cache files it). Manual decanting, filling vials at a water source and a
`;;nxt herblore` route were added on top.

| Area | Baseline | Now |
| --- | --- | --- |
| Herblore rows in `Native950Production.recipes()` | 143 | 278 |
| Herb cleaning | 23 rows, marrentill/tarromin swapped | 24 rows, every level/XP from the cache record |
| Unfinished potions | 18 rows at level 1 / 0 XP | 34 rows at the herb's level / 1 XP |
| Standard potions | 61 rows, 10 wrong | 111 rows |
| Combination potions | none | 35 (crystal-flask family, empty vials returned) |
| Bombs / powerbursts / adrenaline renewal | none | 9 / 18 / 6, with the improved-recipe variants and their leftover vials |
| Primal fruit pulp and extract | none | 8 crush rows + 3 extract rows |
| Grinding / powders | 18 rows at 0 XP | 19 + 6 at the cache's 1–50 XP, 1-tick cadence |
| Manual decanting | none | 202 dose ladders (87 vial, 83 flask, 32 crystal) |
| Vial filling at a water source | none | 23 pinned water sources |
| Cache identities pinned by this skill | 0 | 1395 (1363 item, 23 object, 7 struct, 2 sequence) |

## 2. Sources

### Wiki (RS3, cached under `temp/skills4/wiki/herblore/`)

Herblore; Herblore/Level up table; Herblore training; Calculator:Herblore; Calculator:Herblore/Production
costs; Module:Skill calc/Herblore; **Module:Skill calc/Herblore/data** (the complete production table: every
clean/unfinished/standard/combination/bomb/powerburst/primal/adrenaline/tar/grinding row with level, XP,
materials and `production_ticks`); Potion; Potions; Unfinished potion; Unfinished potions; Herb; Herbs;
Grimy herb; Cleaning herbs; Grinding; Secondary ingredient; Combination potion; Combination potions; Potion
flask; Crystal flask; Flask; **Decanting**; Overload; Extreme potion; Super potion; Aggression potion;
Prayer renewal; Adrenaline renewal potion; Elder overload potion; Supreme overload potion; Primal extract;
Primal fruit pulp; Pestle and mortar; **Vial of water**; **Water source**; Coconut milk; Silver dust; Poison
bomb; Sticky bomb; Powerburst of feats; Template:Poison bomb/creation; Template:Sticky bomb/creation;
Template:Vulnerability bomb/creation; Template:Powerburst of feats/creation; Template:Powerburst of
vitality/creation; Template:Adrenaline renewal potion/creation; Template:Primal extract/creation; Guthix
balance; Deployable herb burner; Powder of burials; Anchovy paste; Softened fungal shafts; Duckspeak potion;
Neem oil; Super fishing explosive; Vial of stench; Herblore Experience table. Added for the vial-return
follow-up (§7 entry 13): **Powerburst vial**; **Bomb vial**; Bomb (Herblore); Powerburst of opportunity;
Powerburst of vitality; Powerburst of masterstroke; Powerburst of sorcery; Powerburst of acceleration;
Stamina potion.

### Cache (read-only, `<project>\cache`)

Every level, experience value, ingredient, alternative-ingredient struct, tool and output quantity is read
back out of the item record at load time. Params used, all confirmed by probe: `2640` production category
(9 Herblore, 16 Cooking), `2641`/`2646` secondary requirement (skill id below 29, or 62 with an unlock
index, or 64 for bank ingredient sets), `2645` level, `2650..2652` tools, `2653` output count, `2655..2664`
inputs with `2665..2674` amounts, `2675..2684` alternative-ingredient structs (`2655+n`/`2665+n` inside),
`2696` experience skill, `2697` base XP ×10, `2698`/`2699` a secondary skill and its XP ×10, `2989` the real
output of an "improved recipe"/"alternate recipe" record.

Evidence files committed beside this report: `reports/herblore-cache-950.tsv` (all 420 category-9 records),
`reports/herblore-wiki-calc-rows.tsv` (296 rows of the wiki data module), `reports/herblore-struct-probe-950.txt`,
`reports/herblore-fruit-probe-950.txt`, `reports/herblore-doseid-probe-950.txt`,
`reports/herblore-dose-chains-950.tsv`, `reports/herblore-live-rows-950.txt` (the 143 baseline rows),
`reports/herblore-vial-probe-950.txt` (every param of the 33 bomb/powerburst/renewal records beside records
whose vial return is already known, plus the backpack options and containers of every item they name), and
the probe sources under `reports/probes/`.

## 3. What was built

### 3.1 New files owned by Herblore

| File | Content |
| --- | --- |
| `resources/native950/herblore-recipes-950.tsv` | 275 admitted production records: `record, group, delay, pick, outCount, returns, variantOf, level, xp, note`. Level and XP are a snapshot the loader re-checks against the cache; a changed cache drops the row instead of serving a stale number. |
| `resources/native950/herblore-doses-950.tsv` | 202 dose ladders: `family, container, cap, empty, ids(dose 1..cap)`. |
| `resources/native950/herblore-water-950.tsv` | 23 water sources: `object, name, exampleX, exampleY`, from a scene scan of the paired map. |
| `resources/native950/herblore-fourthpass-950.properties` | SHA-256 of every cache definition the three tables depend on: 1363 `item.` (index 19 shift 8), 23 `object.` (16/8), 7 `struct.` (22/5), 2 `sequence.` (20/7). |
| `game/com/rs/game/player/client/Native950HerbloreAssets.java` | Pin loader and the record reader (categories, secondary skill, struct families, tools, output counts, returned vials, improved-recipe variants). |
| `game/com/rs/game/player/client/Native950Herblore.java` | Builds the rows, `active()`, `appendTo()`, `preferred()` (improved-recipe selection by level) and `verifyCacheBindings()`. |
| `game/com/rs/game/player/client/Native950HerbloreDoses.java` | Dose arithmetic: combine, split, fill a potion flask, `Empty`. |
| `game/com/rs/game/player/client/Native950HerbloreWater.java` | Water sources and the cache's own `Vial of water` conversion record. |
| `game/com/rs/game/player/client/Native950HerbloreAssetDump.java` | Development tool that regenerates all three tables and the pin file from the cache. |
| `game/com/rs/game/player/client/Native950HerbloreAcceptance.java` | The acceptance program (see §6). |
| `tests/modern947/Native950HerbloreTablesTest.java` | 21 JUnit 4 tests over the tables and the pure dose arithmetic. |

### 3.2 Inaccuracies fixed (audit section A)

Every one of these is now read from the cache record rather than from a 910 enum, so the table cannot drift
back. Cache evidence is the record's own params; the wiki page is the audit's citation.

| # | Was | Is | Cache evidence |
| --- | --- | --- | --- |
| A1 | Clean marrentill level 5 / 3.8 XP | level 9 / 5 XP | `251: 2645=9 2697=50` |
| A2 | Clean tarromin level 11 / 5 XP | level 5 / 3.8 XP | `253: 2645=5 2697=38` |
| A3 | 18 water unfinished potions at level 1 / 0 XP | the herb's level / 1 XP (harralander 18, torstol 75, fellstalk 91 …) | `2645` = herb level, `2697=10` |
| A4 | Antipoison+/++ and Weapon poison+/++ unfinished at level 1 / 0 XP | 68 / 73 / 79 / 82, 1 XP | `5942/5936/5951/5939: 2645`, `2697=10` |
| A5 | Redberries + guam unf → **Super ranging potion** | Ranging potion (3) 27506, level 3 / 30 XP | `27506: 2655=91 2656=1951 2645=3 2697=300` |
| A6 | Antipoison level 5 / 37.5 XP | level 13 / 50 XP | `175: 2645=13 2697=500` |
| A7 | Strength potion level 12 / 50 XP | level 7 / 40 XP | `115: 2645=7 2697=400` |
| A8 | Defence potion also from ranarr unf + white berries | only marrentill unf + bear fur | `133: 2655=93 2656=948` |
| A9–A12 | Direct antipoison+/++ shortcut rows; 3-dose products | the coconut-milk chain only, 4-dose products 5943 / 5952 | `5943: 2655=5942 2656=6049`, `5952: 2645=79 2697=1775` |
| A13 | Crafting potion from Frogspawn gumbo | from Frog spawn 5004, level 42 / 95 XP | `14840: 2656=5004 2645=42 2697=950` |
| A14–A16 | Legacy weapon poison ids 187 / 5937 / 5940 | current 25487 / 25495 / 25503 | `25487: 2655=105 2656=241 2645=60 2697=1375` |
| A17–A19 | 21 extra "super/extreme/super prayer from a 4-, 2- or 1-dose potion" rows | only the 3-dose recipes the cache carries | only `15305/15309/15313/15317/15321/15325/15329` exist |
| A20 | Wyvern bones ground to 6810 for 0 XP | ground to 49123 Ground wyvern bones for 1 XP (6810 stays an accepted alternative for super prayer through struct 36663) | `49123: 2655=6812 2697=10` |
| A21 | Nine grinds at 0 XP | 1 XP each | `235/10111/9018/6693/9736/241/8865/9082/9594: 2697=10` |
| A22 | Chocolate grind, 0 Herblore XP | 1 **Cooking** XP, still on the Herblore `Grind` route | `1975: 2640=16 2696=16 2697=10` |
| A23 | Grinding every 2 ticks | every tick | `Module:Skill calc/Herblore/data production_ticks.grinding=1` |
| A24 | Shards of Armadyl ground 1 → 1 | 1 → 8 | `21774: 2653=8` |
| A25 | Four grind rows with no `2640=9` record (charcoal, rune shards, fishing bait, diamond root) | dropped | no Herblore record in the cache |

### 3.3 Content added (audit section B)

All of it is driven by the same cache reader, so every number below is the cache's.

* **Cleaning and unfinished** — clean arbuck 48243→48211 (77 / 13.5) and arbuck potion (unf) 48241
  (77 / 1.2); coconut milk 5935; magic essence (unf) 9019; the juju unfinished chain; the Magic vial of
  water 30363 is accepted everywhere the plain Vial of water 227 is, through struct 25676.
* **Standard potions** — 111 rows, including the whole necromancy chain (Necromancy 55310 at 11,
  Super necromancy 55318 at 79 with five congealed blood, Ground miasma rune 55697, Extreme necromancy 55326
  at 93), every skilling potion (divination, woodcutting, mining, runecrafting, cooking, fishing, invention,
  hunter and their super/extreme tiers), stamina, extended super antifire, harvest, archaeology, summoning
  renewal, spirit attraction, the juju and perfect juju potions, the five whirligig powders, anchovy paste,
  softened fungal shafts and **Overload 15333** (96 / 1000 XP, six extreme potions plus a clean torstol,
  five empty vials returned).
* **Combination potions** — 35 crystal-flask rows from Grand strength (75) to Spiritual prayer (110),
  including Supreme overload, the three overload salves, Aggroverload, Holy aggroverload with its three
  routes, Perfect plus and the two elder overloads. Each consumes the crystal flask and hands back one
  empty `Vial` per 4-dose vial it consumed (`Module:Skill calc/Herblore/data remaining_vial`).
* **Bombs, powerbursts and adrenaline renewal** — 9 + 18 + 6 records including the "improved recipe"
  variants. `Native950Herblore.preferred` offers only the highest-level variant a player qualifies for, so
  a level-103 player making poison bombs gets the 2-tick recipe that needs one poison slime, exactly as the
  item page describes. Each row hands back the vials it does not reuse (§7 entry 13): 2 per poison bomb,
  1 per sticky or vulnerability bomb, 1–3 per powerburst and 1 per adrenaline renewal made from a super
  adrenaline potion.
* **Primal** — the `Crush` option on the eight primal fruits (a Cooking-category record with a Herblore
  requirement and a second award: 90 Cooking + 90 Herblore, 25 Cooking XP + 10 Herblore XP, per-fruit yields
  4–8 from the wiki), primal extract 48962 and its improved yields of 2 and 3 at 102 and 112.
* **Alternative-ingredient families** — every `2675+i` struct becomes a real interchangeable family instead
  of one preferred id: 25676 {Vial of water, Magic vial of water}, 19271 (4 beads), 18798 (7 cockatrice-family
  eggs), 41120 (4 wools for the Runecrafting potion), 36663 {Wyvern bonemeal, Ground wyvern bones}, 44638
  (7 sediments ×5 for the Archaeology potion), 36711 (the 8 primal fruits).

### 3.4 Manual decanting (audit section 4.5)

`Native950HerbloreDoses` implements the rules of the wiki's **Decanting**, **Potion flask** and
**Combination potions** pages:

* Using a partly used potion on another of the same kind moves `min(source, cap − target)` doses into the
  target: four in a vial, six in a potion flask or crystal flask. A full target takes nothing and answers
  with the retail message "You can not combine those two items." (a 2-dose on a 4-dose); a full source
  donating to a partly used one produces exactly the "swap" the wiki describes.
* An emptied vial becomes `Vial` 229; an emptied potion flask or crystal flask shatters (both carry no
  `Empty` option in the cache, and Crystal flask says "crystal flasks break once they have been emptied").
* Using a potion on an empty `Vial` splits it — 4 → 2+2, 3 → 2+1, 2 → 1+1; using the empty vial on the
  potion instead is refused with the same retail message.
* An empty `Potion flask` 23191 used on a vial potion is filled to six doses from that vial and, greedily,
  from the other whole vials of the same potion in the backpack; one `Vial` comes back per vial consumed.
* The backpack `Empty` caption (cache operation 4, native option 7) pours a vial potion away and returns
  the vial.

The ladders are derived from the cache by name and by backpack options: an ordinary vial carries `Empty` in
operation slot 4, a flask or crystal flask carries none. Where two ids share a name the one an admitted
Herblore record produces or consumes wins, then the one with a real `Drink`/`Apply` caption, then the lowest
id — which is the rule the audit derived in section 4.5 and drops the Daemonheim 5-dose copies
(14207..14285, no `Empty`), the `Destroy`-flavoured 34397..34403 copies and the bank ingredient-set records.
Decanting awards no experience, schedules no action and is one atomic
`Native950Skilling.exchange`; it runs only where neither the production nor the crafting table claims the
item pair, so no existing routing changes.

### 3.5 Filling vials at a water source (audit section 4.6)

An empty `Vial` has no backpack option in 950, so the only surface is item-on-object. `Native950HerbloreWater`
admits scenery whose cache name is one of the wiki's water sources (fountain, sink, well, water pump, water
trough, water barrel, tap, geyser, water pool) and which carries the `Fill` option the paired map gives every
one of them. The census found 23 such ids on the surface, among them Fountain 96497–96500 at the Grand
Exchange, Fountain 36781 and Sink 45299 in Lumbridge, Water trough 14352 and Water barrel 14353 at the
Lumbridge farm, Fountain 24161/24214 in Varrock, Water pump 11661 and Fountain 99779 in Falador, Well 26945
in Edgeville and Well 66664 / Sink 67063 / Water Trough 67270 in Taverley and Burthorpe. The conversion
itself is the cache's own record: `227 Vial of water` is a Cooking-category production whose single input is
`229 Vial` (`2640=16 2645=1 2655=229`), no experience, one vial per tick, matching the wiki's Vial of water
creation infobox. The Make-X menu opens on the water source so 1/5/10/all work.

### 3.6 Development route

`;;nxt herblore` moves the player beside the water source the census found nearest the shared development
landing tile (3217,3258) and explains the route: fill vials, clean herbs with their `Clean` option, mix
potions by using two ingredients on each other, decant by using two potions of one kind on each other.
`;;item`, `;;obj` and `;;npc` are unchanged.

## 4. Shared files touched (all minimal, local edits)

| File | Edit |
| --- | --- |
| `Native950Production.java` | `Recipe` gained an optional secondary skill requirement and award (`withSecondary`, checked in `refusal`, paid in `complete`) for the primal fruit crush; `matchesInventory` accepts the `Crush` caption; the three 910 Herblore enum loops are skipped when `Native950Herblore.active()` and `Native950Herblore.appendTo(rows)` supplies the table instead; `itemPinned`/`verified` fall back to this skill's own pin file. |
| `Native950ProductionMenu.java` | one line: the offered rows pass through `Native950Herblore.preferred(player, recipes)` so only the improved recipe a player has unlocked is shown. |
| `Native950Interactions.java` | three additions: `itemOnItem` tries `Native950HerbloreDoses.use` when no production or crafting recipe claims the pair; `backpack` handles the `Empty` caption for dose-ladder items; `itemOnObjectMode`/`completeItemOnObject` gained mode 10 for a vial on a water source. |
| `Native950CachePreflight.java` | one line: `Native950Herblore.verifyCacheBindings()`. |
| `Native950DevelopmentCommands.java` | the `herblore` case and the help line. |
| `Native950ProductionAcceptance.java` | the chocolate-grind assertion now expects Cooking experience instead of none, because 950 files that record under Cooking (`2640=16 2696=16`). |
| `Native950ProductionThirdPassAcceptance.java` | the "exactly 276 recipes" assertion became "134 non-Herblore + 278 Herblore", and the "every new row" loop selects its rows by label instead of by an index range that the larger table invalidated. |

No change to `Skills.java`, the scheduler, `ActionManager`, `Native950Skilling`'s transaction or the XP
pipeline. Base XP passed to `addXp` is the cache's `2697`/10 (and `2699`/10 for the pulp's Herblore award).

## 5. Persistence

**No persistence change.** No new bytes in `Native950SkillProgress`, no new save section, no version bump.
Combination recipes are treated as always unlocked rather than stored as a bit set (see §7).

## 6. Commands run and results

All from Git Bash after `source <project>/temp/skills4/tools.sh`.

```
s4_compile herblore                                              -> exit 0, zero errors
s4_run herblore com.rs.game.player.client.Native950HerbloreAssetDump <resources/native950>
                                                                 -> rows=275 pins=1395 skipped=193
                                                                    doses: ladders=202 skipped=170
                                                                    water: sources=23
s4_run herblore com.rs.game.player.client.Native950HerbloreAcceptance   -> PASS (exit 0)
s4_test herblore Native950HerbloreTablesTest Native950ProductionTest \
        Native950ProductionFeedbackTest Native950ProductionAlternativesTest \
        Native950SkillingContainersTest                          -> OK (53 tests)
bash temp/skills4/check-eol.sh herblore                          -> 0 normalised file(s) found
```

Re-run for the vial-return follow-up (§7 entry 13), same tooling:

```
s4_probe herblore reports/probes/HerbloreVialProbe.java HerbloreVialProbe
                                                                 -> reports/herblore-vial-probe-950.txt
s4_run herblore com.rs.game.player.client.Native950HerbloreAssetDump <resources/native950>
                                                                 -> rows=275 pins=1395 skipped=193; only the
                                                                    30 returns cells changed, the dose, water
                                                                    and pin files are byte-identical
s4_compile herblore                                              -> exit 0, zero errors
s4_run herblore com.rs.game.player.client.Native950HerbloreAcceptance   -> PASS (exit 0)
s4_test herblore Native950HerbloreTablesTest ... (five classes)  -> OK (53 tests)
s4_run herblore com.rs.game.player.client.Native950ProductionThirdPassAcceptance -> PASS
s4_probe herblore reports/probes/HerbloreLegacyBlockProbe.java ... -> PASS
bash temp/skills4/check-eol.sh herblore                          -> 0 normalised file(s) found
```

### 6.1 Acceptance program

`Native950HerbloreAcceptance` (`game/com/rs/game/player/client/Native950HerbloreAcceptance.java`) prints:

```
PASS: every audited level, experience value, product identity and dropped row (A1-A25)
PASS: 278 cache-driven Herblore rows each completed a real material exchange with their tools and experience
PASS: Clean option level gate and base experience through the native backpack route
PASS: herb cleaning stays one herb per click
PASS: wiki production cadence (herb/grind 1, standard 2, bomb 3, improved bomb 2 ticks)
PASS: improved-recipe selection by level for bombs, powerbursts and primal extract
PASS: combination potions consume the crystal flask and hand back every empty vial
PASS: all 33 bomb, powerburst and adrenaline-renewal rows hand back their leftover vials in the exchange
PASS: returned vials are counted before the exchange, and a full backpack refuses without losing an ingredient
PASS: overload consumes six extreme potions and a clean torstol atomically for 1000 base XP
PASS: necromancy potion chain (11 -> 79 -> 93) including the ground miasma rune grind
PASS: struct alternatives (four wools, wyvern bonemeal or ground bones, magic vial of water)
PASS: Crush option on a primal fruit awards both 10 Herblore and 25 Cooking base XP at level 90/90
PASS: primal extract yields 1/2/3 at levels 90/102/112
PASS: a batch is refused while its output has no room, before any consumption
PASS: walking cancels a Make-all batch after the completed steps only
PASS: manual decanting (combine, refuse a full target, split, fill a flask, merge flasks and crystal flasks, Empty)
PASS: an empty vial used on a pinned water source fills one vial of water per tick for no experience
PASS: Herblore experience reaches the existing character save snapshot
PASS: Herblore fourth pass; no account file, listener or authentication.
```

Every one of the 278 rows is driven through a real `Native950ProductionAction` on the original
`ActionManager`: the level is set to the row's own requirement (and to the secondary requirement where there
is one), the exact materials and tools are given, the batch is started, the outputs are counted, the tools
are checked to still be there and the experience is checked to have risen.

The two vial lines cover §7 entry 13. The first walks all 33 bomb, powerburst and adrenaline-renewal rows
(selected by product, level and, for the two adrenaline-renewal routes, by the potion they start from),
asserts the row's declared `returnedVials` against the number derived in that entry and then runs the real
exchange and counts the empty vials that actually land in the backpack, including the three rows whose
answer is 0. The second fills the backpack to 28 items around a powerburst of acceleration — it frees three
slots and needs four, because of its three returned vials — and requires the batch to be refused with every
ingredient and no experience taken, then to complete exactly once a single slot is freed.

### 6.2 Regression batch

| Program | Result | Note |
| --- | --- | --- |
| `Native950HerbloreAcceptance` | PASS | new |
| `Native950ProductionThirdPassAcceptance` | PASS | count assertion repaired |
| `Native950ProductionUiAcceptance` | PASS | |
| `Native950CraftingSummoningAcceptance` | PASS | |
| `Native950FarmingRoutingAcceptance` | PASS | |
| `Native950ProductionAcceptance` | FAIL — "Make5 must stop after three logs and retain knife" | identical to the baseline failure recorded in `temp/skills4/baseline-acceptance-batch.json`; a Fletching assertion, not Herblore's |
| `Native950ProductionSecondPassAcceptance` | FAIL — "Make-all stringing failed full-backpack replacement" | identical to the baseline |
| `Native950CraftingRoutingAcceptance` | FAIL — "Needle/leather menu and first thread reel" | identical to the baseline |
| `Native950SkillingAcceptance` | FAIL — "No-tool tree yielded a log" | identical to the baseline |

The four failures are four of the seven programs the shared brief lists as already failing on the unchanged
baseline because of the toolbelt milestone. None of the failing assertions is Herblore's, and the failure
messages are byte-identical to the baseline logs under `logs/fourthpass-*.log`, so nothing here is a
regression. **They were deliberately not repaired**: each failing assertion belongs to Fletching, Crafting
or Woodcutting, and those branches are expected to repair their own, so an edit here would only create a
merge conflict.

`Native950ProductionAcceptance` fails at line 48, before its Herblore block at lines 78–90 ever runs, so
that block was replayed separately by `reports/probes/HerbloreLegacyBlockProbe.java`
(`s4_probe herblore reports/probes/HerbloreLegacyBlockProbe.java com.rs.game.player.client.HerbloreLegacyBlockProbe`),
which prints `PASS: Native950ProductionAcceptance Herblore block (lines 78-90) holds with the fourth-pass
table`. The fourth-pass edit to that program is therefore verified even though the program as a whole cannot
reach it yet.

### 6.3 Unit tests

`tests/modern947/Native950HerbloreTablesTest.java`, 22 tests, no cache and no world: the recipe table parses
and every row is inside the loader's contract; the cadence of every row matches the wiki's
`production_ticks`; improved-recipe rows name a real base of the same group, above it in level and with the
same experience; the eight primal fruit yields; only the documented rows override the cache's output count;
only potion rows hand back empty vials (overload 5, grand strength 2, overload salve 6, supreme overload
salve 5, perfect plus 1, weapon poison+++ 1, adrenaline crystal 1, attack potion 0); **every one of the 33
bomb, powerburst and adrenaline-renewal rows declares the leftover count §7 entry 13 derives** (poison bomb
2, the other bombs 1, opportunity and masterstroke 1, vitality/sorcery/feats 2, acceleration 3, renewal from
super adrenaline 1, renewal from enhanced replenishment 0), and the family is asserted to still hold exactly
33 rows so none can be left without a decision; the audited levels and
experience values are in the table; every record, alternative, dose id and water-source id is pinned and
every pin is a SHA-256; the dose ladders are complete and no item is in two of them; every flask ladder has
the vial ladder it is filled from; the dose arithmetic reproduces the wiki's own examples (a 2-dose on a
4-dose moves nothing, a 4-dose on a 2-dose looks like a swap, 4 → 2+2, 3 → 2+1, 2 → 1+1); only dose pairs are
claimed by the decanter; the water census has distinct ids and real tiles; and the secondary-skill contract
gates, pays and survives an alternative family.

## 7. Local policies and approximations (stated plainly)

1. **Combination recipes are always unlocked.** Retail sells each of the 35 recipes in the Meilyr recipe
   shop and the cache marks them `2641=62` with an unlock index (99..124, 207..211). This port has no recipe
   shop on the native path, so the reader admits `recipe:` unlock indices and refuses `quest:` ones. No
   persistence was added for per-player unlocks.
2. **Quest-gated records stay excluded**: unlock indices 5 (Daemonheim), 22/23 (ingredient sets), 25..29
   (Jungle Potion), 30 (Barbarian Training), 42 (Zogre Flesh Eaters), 73 (Land of the Goblins), 75 (Shades
   of Mort'ton), 91 (Legends' Quest), 96 (Blessed flask), 143/144 (Ivandis serums) and 210 (the 120-cape
   batch recipes). The already-live Guthix rest pair (`2646=134`, One Small Favour) was kept rather than
   removed, and the Guthix balance rows carry no flag in the cache at all although the wiki requires
   starting In Aid of the Myreque — both are documented quest-gate approximations.
3. **Harralander potion (unfinished)** uses the cache's level **18**; the wiki says 20. Cache wins per the
   brief, both recorded.
4. **Extreme sharpshooter's potion** uses the cache's level **92**; the wiki says 91.
5. **Primal extract improved yields** output 2 and 3 extracts at 102 and 112 from the wiki's `output1qty`;
   the cache rows 48964/48965 consume 2 and 3 vials but omit `2653`.
6. **Primal fruit pulp yields** (Ciku 4, Avocado 5, Guarana 5, Carambola 6, Mango 6, Dragonfruit 7,
   Lychee 7, Golden dragonfruit 8) come from the wiki creation infoboxes; the single cache record 48966
   carries no `2653`.
7. **Adrenaline renewal cadence** follows the item creation template (3 ticks base, 2 for both improved
   recipes) rather than the data module's `adrenaline = 2`.
8. **Chocolate grinding** stays on the Herblore `Grind` route because the wiki lists it under Herblore
   grinding, but it awards **1 Cooking XP**, because 950 files the record under Cooking
   (`2640=16 2696=16 2697=10`). It is the one row in the table whose skill is not Herblore.
9. **Potion flask filling** consumes whole vials only, largest dose first, and never past six doses. Retail
   opens a quantity dialogue for the same operation; a vial that would overflow the flask is left alone
   rather than partly poured. Vials are never poured into an already-filled flask, which is the retail rule.
10. **Juju vials, powerburst vials, Daemonheim vials, ogre flasks and calquat kegs are not decantable**
    here: their empty container is not a `Vial` and the cache does not link the potion to it. The potions
    themselves are still made and drunk; only the dose arithmetic is withheld.
11. **The water-source batch is bound to standing still.** The object is re-checked when the batch starts
    and `Recipe.ready` cancels the batch on movement, combat or a controller change, but the object is not
    re-read on every completion; this port has no scenery that disappears under a standing player.
12. **Herb tars** are still served by `Native950ProductionRecipes` (they were already correct) and are not
    in the Herblore TSV, to avoid two owners for one row. They carry no Lunar Diplomacy gate because the
    cache records 10142..10145 carry none.
13. **Bombs, powerbursts and adrenaline renewal now hand back their leftover vials** (resolved; this entry
    used to record the gap). The verify pass left all 33 rows at `returns = 0` because
    `Module:Skill calc/Herblore/data` looked self-inconsistent: Poison bomb and Powerburst of feats consume
    the same shape of materials (a container vial, a primal extract and one 4-dose vial potion) yet are given
    `remaining_vial` 2 and 1. The number is now derived per row instead of copied, from three facts that are
    each cited below, and the module's own value is quoted beside it.

    **The rule.** A completed batch hands back one `Vial` 229 for every *vial-borne* ingredient it consumes,
    minus one if the product itself sits in a `Vial`. "Vial-borne" is decided by the container, not by the
    dose suffix: a primal extract counts (its creation infobox makes it from a plain **Vial**, and item 48962
    carries the `Empty` caption in operation slot 4 — `reports/herblore-vial-probe-950.txt`), a 1–4-dose vial
    potion counts, a 6-dose potion or crystal flask does not (it shatters), and a **powerburst potion does
    not**: its container is a **Powerburst vial**, which is why its own recipe names one as an ingredient and
    why "decanting NPCs will provide powerburst vials … when decanting powerburst potions" (*Powerburst
    vial*; `{{Price per dose|vial=powerburst}}` on every powerburst page). A **Bomb vial** is likewise not a
    `Vial` (*Bomb vial*). This is exactly the arithmetic `Native950HerbloreAssetDump` already used for the
    standard, combination and adrenaline-crystal rows; the follow-up extends it to the three families that
    were excluded and teaches the container test about powerburst vials.

    **Why the two recipes really do differ.** They differ in what the *product* is, not in the inputs. Poison
    bomb pours a primal extract and a weapon poison++ into a bomb vial: neither vial is reused, so both come
    back (2). Powerburst of feats pours a primal extract and a summoning potion into a powerburst vial:
    neither is reused either, so both come back (2) — the module's 1 is one short. That is provable from the
    module itself: Powerburst of opportunity and Powerburst of masterstroke have the same recipe shape minus
    the second potion and are given `remaining_vial` **1**, so the module does not subtract a vial for the
    powerburst product; and Powerburst of acceleration, which names two extra potions, is given **2**, so
    extra potions do add. A recipe cannot both add a vial-borne ingredient and keep the same count.
    Adrenaline renewal is the clean control: from a super adrenaline potion it is 2 in − 1 for its own vial =
    **1**, and from a 6-dose enhanced replenishment potion (a flask that shatters) it is 1 − 1 = **0** —
    exactly the module's 1 and its absent field.

    **Sourced result, per row** (33 of 33; all 33 derived from the row's own material list, 21 of them also
    matching `remaining_vial` literally):

    | Rows | Vial-borne inputs | Product's own container | Returned | Module |
    | --- | --- | --- | --- | --- |
    | Poison bomb 48954/48955/48956 | extract + weapon poison++ | Bomb vial | **2** | 2 |
    | Sticky bomb 48957/48958/48959 | extract | Bomb vial | **1** | 1 |
    | Vulnerability bomb 48951/48952/48953 | extract | Bomb vial | **1** | 1 |
    | Opportunity 50880/50888/50889 | extract | Powerburst vial | **1** | 1 |
    | Masterstroke 49087/49111/49112 | extract | Powerburst vial | **1** | 1 |
    | Vitality 49095/49113/49114 | extract + Saradomin brew | Powerburst vial | **2** | 1 |
    | Sorcery 49063/49105/49106 | extract + super runecrafting | Powerburst vial | **2** | 1 |
    | Feats 49071/49107/49108 | extract + summoning potion | Powerburst vial | **2** | 1 |
    | Acceleration 49055/49103/49104 | extract + stamina + energy | Powerburst vial | **3** | 2 |
    | Renewal 49079/49109/49110 | extract + super adrenaline | Vial (its own) | **1** | 1 |
    | Renewal 51048/51049/51050 | extract (the replenishment flask shatters) | Vial (its own) | **0** | 0 |

    So 30 rows changed from 0 to 1–3 and 3 rows keep a 0 that is now derived rather than unexplained. The 12
    powerburst rows in the three-way disagreement are served with the derived number and the module's value
    is recorded here, the same way §7.14 already handles Supreme overload potion (7 derived, 6 in the
    module). Nothing else moved: the returned vial is simply another element of the recipe's `produced[]`,
    so it travels through the existing `Native950Skilling.canExchange`/`exchange` transaction — a full
    backpack refuses before anything is consumed (asserted in §6.1 with a powerburst of acceleration, which
    frees three slots and needs four).

    **The 950 cache carries no vial return at all.** Every param of all 33 records was dumped beside records
    whose return is already known (`reports/probes/HerbloreVialProbe.java`); the only production params
    present are the category, level, experience, inputs, amounts, the `2989` base record, `3858`/`3859`
    (improved-recipe index and display name) and `5446` (the production tick count, 3 base / 2 improved,
    matching the creation templates). No param names a returned item, so this value is wiki-derived by
    necessity, not cache-derived, and is recorded as such.

    **Two related rows were deliberately left alone**, because they are outside this entry and the wiki's
    explicit field says 0 for both: Stamina potion 48223 (a super energy potion plus an unfinished arbuck
    potion, two vials in and one out) and the four perfect juju potions 32789/32797/32805/32813 (an ordinary
    vial potion turned into a juju-vial potion, whose recipe names no container ingredient to prove the vial
    is surplus). Both would gain a vial under the rule above; neither is part of the 33 rows and neither is
    provable the way the powerburst container is, so `Native950HerbloreAssetDump` keeps them at the module's 0.
14. **Supreme overload potion 33210 returns 7 empty vials, the wiki data module says 6.** The recipe consumes
    seven 4-dose vial potions (overload, super attack/strength/defence/ranging/magic/necromancy) into a
    crystal flask, so seven vials come back; the module's 6 predates Super necromancy joining the recipe
    (Supreme overload potion, creation infobox). Overload 15333 returns 5 rather than 6 because its own
    output is a vial.
15. **Adrenaline renewal, enhanced-replenishment route** (records 51048/51049/51050) uses the cache's
    **1243.7** base experience; the wiki data module rounds it to 1243. Cache wins per the brief; both
    recorded.
16. **Improved-recipe middle tiers come from the item creation templates, not the data module.** The module
    lists only two tiers per bomb/powerburst/renewal family (for example Poison bomb 99 and 103), while
    `Template:Poison bomb/creation`, `Template:Powerburst of feats/creation` and
    `Template:Adrenaline renewal potion/creation` document three (99 / 101 / 103, 114 / 116 / 118,
    115 / 117 / 119), which is what the cache carries and what this table serves.
17. **Perfect juju potions take 10 Harmony dust**, as the cache and the item pages say; the data module's
    `qty = 1` is wrong. No divergence in the served value, recorded only because it looks like one.

## 8. Remaining gaps

* **Out of reach, flagged not built** (unchanged from audit section C): the Tai Bwo Wannai / Jungle Potion
  herbs and their mixtures, Relicym's balm, Bravery potion, Serum 207/208, Goblin potion, the Sanfew serum
  chain, the Ivandis serums, Silver dust (needs the Ectofuntus grinder, so the Guthix balance rows only work
  with `;;item 7650`), the 26 barbarian mixes, the Daemonheim herbs and potions, the three "batch of
  overload" records (120 cape), the bank ingredient-set records, Blessed flask, protean shakes, the
  deployable herb burner, telekinetic grinding and Humidify vial filling (Magic spellbook, unbound),
  Duckspeak potion, Neem oil, Super fishing explosive and Vial of stench.
* **NPC decanting** (Bob Barter (herbs) 6524, Zahur 3037, Teplin Macagan 3404, Rhodri Dail 21506) is not
  built: it needs an NPC dialogue with per-NPC dose menus and a whole-backpack pass, and the manual
  decanting above covers the mechanic itself. Listed in the audit as low priority.
* **Boosts** are deliberately untouched, as the brief requires base XP only: portable well, botanist's
  outfit and modified mask, scroll of cleansing, perfect juju herblore, Meilyr hour, the Herblore cape
  "clean all" perk and torstol incense.
* **The object's own `Fill` option** on a water source is not routed; only using a vial on the source is.
  Filling buckets and jugs belongs to other skills.
* Four pre-existing acceptance programs still fail exactly as they do on the unchanged baseline (§6.2);
  their assertions belong to Fletching, Crafting and Woodcutting.
