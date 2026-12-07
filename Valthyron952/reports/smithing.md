# Smithing and Smelting (skill 13) — fourth-pass implementation, revision 950

Date: 14 September 2026. Worktree `temp/skills4/wt/smithing`, branch `skill/smithing`, baseline `c1c2df5`.
The specification is `reports/smithing-audit.md` in this worktree; this report records what was built against it,
with the wiki citation and cache evidence for every value, the exact commands that were run, and the gaps that remain.

## 1. Sources

Wiki (RS3, `https://runescape.wiki`), raw wikitext cached under `temp/skills4/wiki/smithing/`:
[Smithing](https://runescape.wiki/w/Smithing) (sections "Smelting speed", "Double bar chance", "Forging items",
"Upgrading smithed equipment", the heat-milestone table and the "+1 base progress per swing" table),
[Heat](https://runescape.wiki/w/Heat) ("Initial heat", "Heating", "Heat cap", "Levelling benefit", "Progress"),
[Smithing/Smithing tables](https://runescape.wiki/w/Smithing/Smithing_tables),
[Smithing/Level up table](https://runescape.wiki/w/Smithing/Level_up_table),
[Forge](https://runescape.wiki/w/Forge), [Anvil](https://runescape.wiki/w/Anvil), [Furnace](https://runescape.wiki/w/Furnace),
[Burial Anvil](https://runescape.wiki/w/Burial_Anvil), [Burial Forge](https://runescape.wiki/w/Burial_Forge),
[Burial equipment](https://runescape.wiki/w/Burial_equipment), [Adamant burial set](https://runescape.wiki/w/Adamant_burial_set),
[Rune burial full helm](https://runescape.wiki/w/Rune_burial_full_helm),
[Primal bar](https://runescape.wiki/w/Primal_bar), [Primal equipment](https://runescape.wiki/w/Primal_equipment),
[Primal full helm](https://runescape.wiki/w/Primal_full_helm), [Platinum bar](https://runescape.wiki/w/Platinum_bar),
[Silver bar](https://runescape.wiki/w/Silver_bar), [Gold bar](https://runescape.wiki/w/Gold_bar),
[Iron ingot](https://runescape.wiki/w/Iron_ingot), [Steel ingot](https://runescape.wiki/w/Steel_ingot),
[Cannonball](https://runescape.wiki/w/Cannonball), [Armour spikes](https://runescape.wiki/w/Armour_spikes),
[Unfinished smithing item](https://runescape.wiki/w/Unfinished_smithing_item),
[Pay-to-play Smithing training](https://runescape.wiki/w/Pay-to-play_Smithing_training),
[Metal bank](https://runescape.wiki/w/Metal_bank), [Ore boxes](https://runescape.wiki/w/Ore_boxes),
[Smithing autoheater](https://runescape.wiki/w/Smithing_autoheater), [Ring of forging](https://runescape.wiki/w/Ring_of_forging),
[Superheat Item](https://runescape.wiki/w/Superheat_Item), [Superheat Form](https://runescape.wiki/w/Superheat_Form).

Cache: the paired read-only flat 950 store. Every value below was read with
`tools/Native950SmithingFourthPassAssetDump.java` and the two ad-hoc probes kept under
`temp/skills4/out/smithing-probe-src/` (`SmithDiag.java` for single-item params, `SmithMapProbe.java` for the loaded map).

## 2. What was implemented

### 2.1 Retail heat and progress model (audit A1–A5, A13, B1)

New `game/com/rs/game/player/client/Native950SmithingMetals.java` loads
`resources/native950/smithing-metals-950.tsv` (one row per core metal, bronze..primal) and owns the formulas.
`Native950SmithingAction` was rewritten around it; the old private-server model (base 28, 70+ heat per strike,
heat cap 1000, x2/x1/x0.66/x0.5) is gone.

| Quantity | Value now | Source |
| --- | --- | --- |
| Strike cadence | one strike every 2 ticks | Smithing "Forging items": "the anvil is struck every 2 ticks" |
| Base progress | 10, or 11 from the metal's milestone (bronze 8, iron 13, steel 25, mithril 34, adamant 49, rune 51, orikalkum 68, necronium 72, bane 83, elder rune 99, primal 105) | Smithing "Different metals gain +1 base progress per swing at certain levels" |
| Multiplier | x2 high, x1.6 medium, x1.3 low, x1 at zero heat → 20/16/13/10 at base 10 | Heat "Progress"; Smithing heat table |
| Thresholds | thirds of the **un-bonused** cap (absolute values, so a +50/+100 bonus does not move them) | Smithing: "split into thirds of the unbonused heat ... you would still transition to medium heat at 600" |
| Heat per strike | 10, independent of the item | Heat: "Each swing depletes the remaining heat by 10" |
| Heat cap | `300 + 3 x Smithing + 3 x Firemaking + material bonus (0/50/100)` | Heat "Heat cap" |
| Material bonus levels | bronze 4/– , iron 11/15, steel 24/29, mithril 32/33, adamant 43/45, rune 52/55, orikalkum 64/66, necronium 71/79, bane 84/88, elder rune 95/97, primal 102/109 | Heat "Levelling benefit" |
| Initial heat | 0 at an anvil until the metal's creation-at-full-heat level (bronze 6, iron 16, steel 28, mithril 36, adamant 41, rune 59, orikalkum 63, necronium 76, bane 87, elder rune 98, primal 108); always full when begun at a forge | Heat "Initial heat"; Smithing "Forging items" |
| Reheat rate | the item's cap spread over 6 ticks, 4 at the 33% level and 2 at the 66% level | Smithing: "Refilling from 0-100% heat takes 6 ticks ... decreases to 4 ticks and then 2 ticks" |

The wiki also gives the explicit rate `50 + floor(Smithing/2 + Firemaking/2)` (Heat "Heating"; 160/tick at 110/110).
That expression is exactly one sixth of `300 + 3S + 3F`, so it is the same thing whenever no material bonus applies;
it is kept as `Native950SmithingMetals.basicHeatPerTick` and asserted against `unbonusedHeatCap/6` in the unit tests.
With a +50/+100 bonus the two statements disagree by a fraction of a tick, and the port follows the
"6/4/2 ticks" statement (rate = cap/ticks) so that a refill always takes the documented number of ticks.

Verified numbers (acceptance + JUnit): cap 306 at 1/1, 894 at 99/99, 960 at 110/110, 1060 for elder rune at 110/110
(the wiki's stated "any core metal item ... maximum amount of heat is 1,060"); bronze dagger (200 progress) takes
20 strikes / 40 ticks cold at level 1 and 10 strikes / 20 ticks at level 6; base progress becomes 11 at bronze level 8.

### 2.2 Forges, and the project that survives walking (audit A5, B2)

* `Native950Smithing.isForge/forgeKind` admits pinned objects named `Forge` (kind 187) and `Burial Forge` (kind 188)
  that carry a `Heat` option: 113259, 113260, 113263, 113264, 125136, 112738, 113267, 120051 (cache options dumped
  by the asset tool and reproduced in §4).
* New `Native950SmithingProject` holds the unfinished item (product, required progress, heat, cap) on the player
  session. `Native950SmithingAction` resumes a matching project instead of restarting it, so anvil → forge → anvil
  keeps progress and heat. The project is **in memory only**; it is lost on logout and is not saved.
* `Native950SmithingReheat` (new) implements the forge `Heat` option: it faces the forge, plays sequence 24976
  (inherited from the 910 port's forge reheat, present and pinned in this cache), raises heat by
  `cap / reheatTicks` per tick and stops at full heat. Verified at 6, 4 and 2 ticks.
* `Begin Project` at a forge creates the project at full heat and sends the retail message
  "Your unfinished item is at full heat: <item>. Use the anvil." (Smithing "Forging items") without starting a
  forging action; clicking an anvil then resumes it.
* Router (`Native950Interactions.processSkillApproach`, one branch): `Heat` on a forge reheats, `Smith` on an anvil
  resumes a live project, anything else opens interface 37. `Native950Smithing.accepts` now also admits
  `Open smithing interface` on anvils and forges (audit B15).

### 2.3 Roster expansion: primal, armour spikes, burial (audit A9, B5, B6, B8)

`resources/native950/smithing-recipes-fourthpass-950.json` adds **170 rows** to the third-pass 702, for a total of
**872** (`Native950Smithing.ROW_COUNT`). Generated by `tools/Native950SmithingFourthPassAssetDump.java` straight from
the cache — nothing was hand-written — and every row is re-derived from the cache again at startup by
`Native950SmithingAssets.valid()` (2640=14, 2641=62, 2646 = the row's station, 2642=0, 2698=0, tool 2650, level 2645,
progress 7801, output 2653, XP 2697/10, name, 7803 burial flag, direct inputs 2655..2664/2665..2674 and the
alternative structs 2675..2684 whose 2656/7763 must both be the family bar).

| Group | Rows | Cache evidence | Wiki check |
| --- | --- | --- | --- |
| Primal forging, level 100 | 56 | station 187, bar 57435 (2645=100, 2653=5, structs 50143..50152 = one of each surface Daemonheim ore). +0..+3 of all ten equipment types (armoured boots, gauntlets, full helm, kiteshield, platebody, platelegs, pickaxe, two-hand sword, warhammer, off-hand warhammer) = 40 rows; +4 of the eight types that stay within a backpack = 8; +5 of boots and gauntlets = 2; ore box 57172, hatchet 58081, bolts (unf) 58083, limbs 58088, arrowheads 58094, armour spikes 57389 = 6 | [Primal equipment](https://runescape.wiki/w/Primal_equipment), [Primal full helm](https://runescape.wiki/w/Primal_full_helm) (2 bars, 2,200 progress, 2,800 XP; +1 1,760 progress) and the per-bar rule 1,400 XP / 1,100 progress per bar |
| Elder rune armour spikes 47071 | 1 | level 90, 500 XP, progress 500, x1000, struct 43270 (elder rune bar), **no** 2650 tool param | [Armour spikes](https://runescape.wiki/w/Armour_spikes) |
| Burial equipment | 113 (106 pieces + 7 sets) | station 188, 7803=1; each consumes only the maximally upgraded item (44853 ← 44850, 46848 ← 46845, 45685 ← 45680 …); sets consume the five +max pieces | [Burial equipment](https://runescape.wiki/w/Burial_equipment), [Rune burial full helm](https://runescape.wiki/w/Rune_burial_full_helm) ("requires 720 progress", 1,920 XP), [Adamant burial set](https://runescape.wiki/w/Adamant_burial_set) (`skill1exp = 4080`) |

Station gating: `Native950Smithing.stationKind` returns 187 for `Anvil` and 188 for `Burial Anvil`;
`choices`/`startStation` only offer and only accept the rows whose cache station matches, so an ordinary row is
refused at a burial anvil and a burial row at an ordinary anvil ("a normal anvil and forge cannot be used",
Burial equipment).

Burial completion destroys the product — "produces experience only ... the item is automatically removed from the
inventory" (Burial equipment) — so the action exchanges the input for the burial item atomically and then removes
that item in a second bounded exchange, leaving XP only.

**Burial set +5% (a deliberate deviation from param 2697, stated plainly).** Cache 2697 for a set is the plain sum of
its five pieces (adamant 680+1700+1020+340+340 = 4,080). The wiki states a set gives "an additional 5% experience"
(Burial equipment) and the training guide quotes the primal set at 282,240 = 268,800 x 1.05. The base XP handed to
`Skills.addXp` is still the cache's 2697; the scripted 5% is added as a separate, clearly commented award in
`Native950SmithingAction.bonusXp()`. This is the only place where the port awards XP the cache does not store.

The ten primal rows whose bars come from the metal bank (`2655=47066`: +5 helm/kiteshield/pickaxe/warhammer/
off-hand warhammer, +4/+5 platebody, +5 platelegs, +4/+5 two-hand sword) and the fourteen core rows above 27 bars
are **not** admitted — see §5.

**Where the cache and the wiki disagree, the cache value is used (brief rule) and both are recorded here.**
* *Primal burial pieces.* [Burial equipment](https://runescape.wiki/w/Burial_equipment) says burial "requires half the
  progress as applying the maximum upgrade", which the cache obeys for adamant..elder rune (elder rune burial full helm
  1,600 = half of the +5 helm's 3,200). Primal deviates: only armoured boots and gauntlets use the half (880); full
  helm/kiteshield/pickaxe/warhammer/off-hand warhammer are 2,200, platelegs 3,300, two-hand sword 4,400 and platebody
  5,500 — that is the +0 base progress (1,100 per bar), not half the +5. The rows carry the cache value. The primal
  burial **set** does use the halves (10,560 = 1,760+4,400+2,640+880+880), so it is 2,200 less than the sum of its five
  pieces' own rows; adamant..elder rune sets equal that sum exactly. Set XP always equals the plain sum of the pieces.
* *Ammunition, crossbow limbs and armour spikes* do not follow the generic per-bar rule (1,400 XP / 1,100 progress per
  primal bar). The cache's lower values are what the item pages document and are what the rows use: primal
  bolts (unf) 700 XP / 550 progress ([Primal bolts (unf)](https://runescape.wiki/w/Primal_bolts_(unf))), primal
  arrowheads 700 / 550, primal armour spikes 700 / 550 ([Primal armour spikes](https://runescape.wiki/w/Primal_armour_spikes)),
  primal limbs 1,400 / 550 ([Primal limbs](https://runescape.wiki/w/Primal_limbs)) and elder rune armour spikes
  500 / 500 ([Armour spikes](https://runescape.wiki/w/Armour_spikes)). A sweep of all 759 admitted station-187 rows
  against the per-bar rule finds exactly these 30 XP and 27 progress exceptions and no others.

### 2.4 Furnace roster and smelting speed (audit A8, B3, B4, B9, B10)

`Native950Smelting.recipes()` now reads all ten ingredient structs (2675..2684, was 2675..2677) and honours the
cache's output count 2653 (was hard-coded to 1). New rows come from `resources/native950/smelting-fourthpass-950.tsv`,
which records only what the cache does not store (duration, and which non-ordinary production families to admit);
level, XP, ingredients and batch size are still read from the cache. Total 12 → **17**.

| Product | Level / XP / batch (cache) | Ingredients (cache structs) | Ticks | Wiki |
| --- | --- | --- | --- | --- |
| Primal bar 57435 | 100 / 31.0 / 5 | one each of 57175, 57177, 57179, 57181, 57183, 57185, 57187, 57189, 57191, 57193 (structs 50143..50152) | 5/4/3 at 100/101/106 | [Primal bar](https://runescape.wiki/w/Primal_bar); Smithing "Smelting speed" |
| Platinum bar 59210 | 104 / 33.0 / 1 | platinum ore 59207 (struct 51763) | 4 | [Platinum bar](https://runescape.wiki/w/Platinum_bar) infobox `ticks = 4` |
| Iron ingot 47072 | 10 / 4.0 / 1 | 5 x iron bar 2351 (struct 4125) | 2 | [Iron ingot](https://runescape.wiki/w/Iron_ingot) infobox `ticks = 2` |
| Steel ingot 47074 | 20 / 5.0 / 1 | 5 x steel bar 2353 (struct 4126) | 2 | [Steel ingot](https://runescape.wiki/w/Steel_ingot) |
| Cannonball 2 | 35 / 25.6 / 4 | steel bar 2353 (struct 43263), tool ammo mould 4, family 2641=61 at furnace 2646=34 | 7 | [Cannonball](https://runescape.wiki/w/Cannonball) infobox `ticks = 7` |

Corrected durations for existing rows: silver bar 2355 and gold bar 2357 are 4 ticks, not the old default 5
(their infoboxes give `ticks = 4`). Core-metal bars keep the 5/4/3 milestone table, now shared with the forging
milestones in `smithing-metals-950.tsv` instead of being hard-coded in `Native950Smelting`.

### 2.5 Interface and dev commands

* `Native950ForgeUi.upgraded()` gained one line: a product that already carries `7803=1` and has no `7807`
  successor (the seven burial **sets**, which sit directly in each metal's Armour grid — e.g. enum 15044 key 10 =
  45435) resolves to itself at upgrade step 50. Without it the set's own grid path produced −1.
* `Native950ForgeUi` remembers whether the station is a burial anvil/forge and defaults new material/product
  selections to upgrade step 50 there, because a burial anvil offers nothing at step 0.
* No other forge-UI data changed: `forge-ui-950.json` already contained the primal row 13879 and its five product
  enums (17607/17606/6536/6537/17608), the cannonball row 17160, the ingot rows 1487/1488, platinum 2412/15470 and
  the armour-spike enum 15068, so all 872 smithing and 17 smelting rows resolve to real cache UI paths.
* `;;nxt smithing` → 3228,3255 (Lumbridge: anvil 113258 @3229,3254, forge 113259 @3229,3257, furnace 113261
  @3226,3256) and `;;nxt artisans` → 3055,3340 (Artisans' Workshop: burial anvils 113268 @3052/3054/3056/3058,
  3338 and 3341; ordinary anvils 113262 @3041..3047, 3334/3345). Both confirmed present in the **loaded 950 map**
  by `SmithMapProbe` (output in §4), not just in the object dump.

## 3. Files

New:
* `game/com/rs/game/player/client/Native950SmithingMetals.java`
* `game/com/rs/game/player/client/Native950SmithingProject.java`
* `game/com/rs/game/player/client/Native950SmithingReheat.java`
* `resources/native950/smithing-metals-950.tsv`
* `resources/native950/smithing-recipes-fourthpass-950.json` (170 rows)
* `resources/native950/smithing-fourthpass-950.properties` (339 SHA-256 pins: 302 items, 27 structs, 9 objects, 1 sequence)
* `resources/native950/smelting-fourthpass-950.tsv`
* `tools/Native950SmithingFourthPassAssetDump.java`

Changed (skill-owned): `Native950Smithing.java`, `Native950SmithingAction.java`, `Native950SmithingAssets.java`,
`Native950Smelting.java`, `Native950SmithingAcceptance.java`, `Native950SmeltingAcceptance.java`,
`Native950ForgeUiAcceptance.java`, `tests/modern947/Native950SmithingActionTest.java`.

Changed (shared, minimal and local): `Native950Interactions.java` (one branch in `processSkillApproach`),
`Native950ForgeUi.java` (one line in `upgraded()`, one field and three assignments for burial stations),
`Native950DevelopmentCommands.java` (two `;;nxt` cases and the help line),
`Native950ProductionThirdPassAcceptance.java` (the smelting row count 12 → 17).

Pin verification: `Native950SmithingAssets` merges `smithing-assets-950.properties` and the new
`smithing-fourthpass-950.properties`, refusing to start if the two files disagree on an overlapping id (96 overlap,
0 conflicts); `Native950Smelting` merges `smelting-assets-950.properties` with the same fourth-pass file (8 overlap,
0 conflicts). `Native950Smithing.verifyCacheBindings()` (called from `Native950CachePreflight`/`Native950Bootstrap`)
verifies every pin, re-derives all 872 rows from the cache and requires sequences 22143 and 24976.

## 4. Commands and results

```
source <project>/temp/skills4/tools.sh

s4_compile smithing                                            # exit 0, no output (zero errors)

s4_probe smithing .../tools/Native950SmithingFourthPassAssetDump.java Native950SmithingFourthPassAssetDump \
        resources/native950/smithing-recipes-950.json out/smithing-fourthpass-rows.json out/smithing-fourthpass-pins.properties
  -> rows=170 primal=56 burial=113 sets=7 skipped47066=10 items=302 structs=27 objects=9 sequences=1
     skip metal-bank row 57290/57321/57347/57352/57383/57401/57424/57429/58182/58213
     smelt 57435 level=100 xp=310 qty=5 cat=0 station=0 tool=0
     smelt 59210 level=104 xp=330 qty=1 | 47072 level=10 xp=40 | 47074 level=20 xp=50
     smelt 2 level=35 xp=256 qty=4 cat=61 station=34 tool=4 stackable=true
     object 113259/113260/113263/113264/125136/112738 Forge   [Heat, Deposit-all, Withdraw-all, Open smithing interface]
     object 113267/120051 Burial Forge                        [Heat, Deposit-all, Withdraw-all, Open smithing interface]
     object 113268 Burial Anvil                               [Smith, Deposit-all, Withdraw-all, Open smithing interface]
     sequence 24976 present, sequence 22143 present

s4_probe smithing out/smithing-probe-src/SmithMapProbe.java SmithMapProbe
  -> around 3228,3255: Furnace 113261 @3226,3256; Forge 113259 @3229,3257; Anvil 113258 @3229,3254
  -> around 3055,3340: Burial Anvil 113268 x8 @3052/3054/3056/3058 x 3338/3341; Anvil 113262 x8 @3041..3047 x 3334/3345
  -> no Forge/Burial Forge/Furnace object exists within 48 tiles of the Artisans' Workshop in this map (see §5)

s4_run smithing com.rs.game.player.client.Native950SmithingAcceptance      # PASS
  PASS: per-metal heat/progress/smelting milestone table matches the wiki Heat and Smithing tables
  PASS: every admitted current-cache recipe exchanges its exact bars/base products for exact output ...
  PASS: retail initial heat, 10-heat strikes, x2/x1.6/x1.3/x1 multipliers and the +1 base progress milestone
  PASS: forge Heat reheats a live project in 6/4/2 ticks, Begin Project at a forge starts at full heat and an anvil resumes it
  PASS: burial anvil station gating, burial item destruction, burial XP and the +5% burial set bonus
  PASS: real anvil collision/options, original action cadence and heat/work, movement/removal/cancellation/level/tool guards
  PASS:872 paired950 anvil recipes ... 4062 engine ticks, 4965 encrypted native frames, 893 stat updates, 4112 gauge updates

s4_run smithing com.rs.game.player.client.Native950SmeltingAcceptance      # PASS
  PASS: all seventeen recipe identities, exact current ore quantities, output batches and post-rework ingredients
  PASS: actual furnace collision approach ... all17 furnace exchanges and XP, replacement cancels work

s4_run smithing com.rs.game.player.client.Native950ForgeUiAcceptance       # PASS
  PASS: all 872 smithing and 17 smelting recipes have real cache UI paths; 1038 encrypted response frames decoded
  PASS: native950 forge tree coverage, encrypted material/product/upgrade/quantity/Start/Close controls ...

s4_run smithing com.rs.game.player.client.Native950ProductionThirdPassAcceptance   # PASS (shared, row count updated)
s4_run smithing com.rs.game.player.client.Native950ProductionUiAcceptance          # PASS

s4_test smithing Native950SmithingActionTest                               # OK (17 tests)
s4_test smithing Native950ProductionTest Native950ProductionAlternativesTest \
        Native950ProductionFeedbackTest Native950DevelopmentCommandWireTest        # OK (24 tests)
modern947.Native950ActionRouterTest + modern947.Native950DevelopmentCommandsTest   # OK
```

Known failures that are **not** caused by this branch:
* `Native950ProductionAcceptance` — "Make5 must stop after three logs and retain knife": one of the seven stale
  toolbelt assertions listed in the shared brief, owned by the Fletching/Woodcutting roster, untouched here.
  `Native950CraftingRoutingAcceptance` ("Needle/leather menu and first thread reel") is a second such stale baseline
  failure, owned by Crafting; both are exit 1 in `temp/skills4/baseline-acceptance-batch.json`.
* `modern947.Native950ClassScanTest.getClassesLoadsEveryScannedNameOnce` — "duplicate class from the directory and
  jar passes". The `s4_test` classpath contains both `temp/skills4/out/smithing` and the baseline gradle output
  `Valthyron952/build/classes/java/main`, so every `com.rs.game.npc.combat.impl` class is scanned twice. Harness
  artefact, unrelated to smithing. **Confirmed by the verify pass:** re-running that class with the same classpath
  minus `Valthyron952/build/classes/java/main` and `Valthyron952/build/resources/main` gives `OK (4 tests)`, while the
  unmodified `s4_test` classpath fails on `com.rs.game.npc.combat.impl.AbbysalTitanCombat`. The worktree contains no
  duplicate class file of its own (`find game content npc core network api -name "*.java"` has no two sources with
  the same fully-qualified name), so the single-output gradle build is unaffected.

`Native950SmithingAcceptance` was the one baseline failure this skill owned
(`temp/skills4/baseline-acceptance-batch.json`: exit 1, "Missing hammer accepted"). It is repaired, not weakened:
the tool-less scenario now empties the belt's hammer row (`Native950Toolbelt.state(player).remove(2347)`, a
package-private test hook, restored afterwards) and first asserts the opposite direction — that with an empty
backpack but a stocked belt the anvil *does* start.

## 5. Remaining gaps and local approximations (stated plainly)

1. **Metal bank (audit C1) — not built.** Interface 146 is unbound; `Native950ForgeUi` still hides controls 37:21/22.
   Consequence: the 24 rows whose inputs include `47066 Metal bank object` are not admitted — 14 core rows
   (necronium/bane/elder rune +4 platebody and +4 two-hand sword, plus the eight elder rune +5 rows) and 10 primal
   rows (+5 full helm/kiteshield/pickaxe/warhammer/off-hand warhammer, +4 and +5 platebody, +5 platelegs, +4 and +5
   two-hand sword). Because those +5 items cannot be made, eight of the eleven primal burial pieces and the primal
   burial set are present as rows but unreachable in practice. Also unbuilt for the same reason: the 10% double-bar
   chance (Smithing "Double bar chance"), whose per-metal milestone levels are nevertheless recorded in
   `smithing-metals-950.tsv` and exposed as `Native950SmithingMetals.doubleBarLevel`.
2. **Unfinished smithing item 47068 (audit A6/A7/C2) — approximated.** Retail consumes the materials at
   Begin Project into a bankable item that carries heat and progress across logins, and pays experience uniformly
   per strike. This port keeps the third-pass atomic exchange: the bars stay in the backpack, and the whole base XP
   lands with the finished item. The heat/progress counter (`Native950SmithingProject`) is in memory only — it
   survives walking between anvil and forge inside one session and is dropped on logout. No player file changed.
3. **No Burial Forge in the loaded map.** The cache contains Burial Forge 113267/120051 with a `Heat` option and the
   code admits them, but the map regions around the Artisans' Workshop in this 950 dump contain only Burial Anvils
   (113268) and ordinary Anvils (113262) — no forge or furnace within 48 tiles at plane 0. A burial project below
   the metal's creation-at-full-heat level therefore starts cold there and cannot be reheated until such an object
   exists in the map.
4. **Cannonballs: the quest gate is not enforced.** Retail requires Dwarf Cannon; the cache row carries no 2642
   quest flag (the requirement is scripted), and the native layer has no quest state, so the row is open at level 35
   with an ammo mould. Recorded here rather than silently.
5. **Ingot alternatives.** [Iron ingot](https://runescape.wiki/w/Iron_ingot)/[Steel ingot](https://runescape.wiki/w/Steel_ingot)
   can also be smelted from a platebody; struct 4125/4126 name the alternative in their label text
   (`7762 = "Iron bar or platebody"`) but bind only the bar in 2656, so only the 5-bar form is implemented.
6. **Not implemented, low priority (audit B11–B13, B16):** smithing autoheater 47069 (pocket-slot 30% refill for 5
   coal), ring of forging 2568 (1 ore per iron bar, 140 charges — would need saved state), armour spikes (alloy)
   47872 (needs the masterwork alloy bar chain), and every bonus in audit C10 (Varrock armour, perks, powerbursts,
   the Smithing cape reheat perk, luminite injectors). Superheat Item/Form (C3/C4) remain unbound spellbook content.
7. **Out of scope, unchanged (audit C5–C9):** masterwork and trimmed masterwork, tuned bane, all quest-gated rows
   (dart tips, blurite, barbarian spears/hastae, obsidian, Elemental Workshop, dragon/godsword items, Tetsu),
   Daemonheim novite..promethium smithing (Dungeoneering's worktree), Blast Furnace, Stealing Creation, protean
   bars, smithing urns, ore-box storage (Mining's worktree).
8. **Documentation debt outside this worktree.** `protocol-analysis/smithing-port-950.md` line 7 still describes the
   old 910 heat model ("initial heat 1000 adjusted by overlevel/upgrade, progress 28 plus level/tier contribution,
   high/medium/low/cold multipliers 2/1/.66/.5") as the port's model. That file is not part of this worktree; it
   should be updated to §2.1 when the branches are merged.
9. **A live project cannot be abandoned at a `Smith`-only anvil.** Clicking `Smith` while a project is held resumes it
   (retail does the same with the unfinished item in the backpack). The legacy anvils 11497/11498/11499/17480/37316/
   50195-50203/54257-54260/81724-81727/92226/100658/103587 carry only the `Smith` option in the cache, so at those a
   player holding a project and its materials must finish the item before the interface can be opened again; the
   rework anvils (113258, 113262, 125135, 127313, 88490, 49036, 78040/1) and every forge also carry
   `Open smithing interface`, which always opens the menu. A project with missing materials or an insufficient level
   refuses the resume and falls through to the interface, so there is no dead end.
10. **Progress rounding above base 10.** Past the metal's extra-base-progress level the base is 11, and the x1.6/x1.3
   multipliers are applied in integer arithmetic (17 and 14, truncated from 17.6 and 14.3). Retail's rounding for
   base 11 is not documented on the wiki; the x2 and x1 cases (22 and 11) are exact.

## 6. Persistence

**No persistence change.** `Native950SkillProgress` `encode()`/`decode()` are untouched and still read versions 1–4;
no new saved block, no new `capture`/`restore` call, and no player file is written or migrated. The smithing project
(§5.2) lives in the player's temporary attributes for the session only, and the tool-belt state it borrows for the
tool-less acceptance check is restored immediately.

## 7. Verification pass (adversarial re-check)

An independent verify pass re-fetched [Smithing](https://runescape.wiki/w/Smithing), [Heat](https://runescape.wiki/w/Heat),
[Burial equipment](https://runescape.wiki/w/Burial_equipment), [Primal bar](https://runescape.wiki/w/Primal_bar),
[Platinum bar](https://runescape.wiki/w/Platinum_bar), [Cannonball](https://runescape.wiki/w/Cannonball),
[Silver bar](https://runescape.wiki/w/Silver_bar), [Gold bar](https://runescape.wiki/w/Gold_bar),
[Iron ingot](https://runescape.wiki/w/Iron_ingot), [Steel ingot](https://runescape.wiki/w/Steel_ingot),
[Armour spikes](https://runescape.wiki/w/Armour_spikes), [Primal full helm](https://runescape.wiki/w/Primal_full_helm),
[Primal bolts (unf)](https://runescape.wiki/w/Primal_bolts_(unf)), [Primal limbs](https://runescape.wiki/w/Primal_limbs),
[Primal arrowheads](https://runescape.wiki/w/Primal_arrowheads), [Primal armour spikes](https://runescape.wiki/w/Primal_armour_spikes),
[Primal hatchet](https://runescape.wiki/w/Primal_hatchet), [Primal ore box](https://runescape.wiki/w/Primal_ore_box),
[Rune burial full helm](https://runescape.wiki/w/Rune_burial_full_helm), [Adamant burial set](https://runescape.wiki/w/Adamant_burial_set),
[Primal burial set](https://runescape.wiki/w/Primal_burial_set), [Bronze dagger](https://runescape.wiki/w/Bronze_dagger),
[Iron arrowheads](https://runescape.wiki/w/Iron_arrowheads), [Rune bolts (unf)](https://runescape.wiki/w/Rune_bolts_(unf)),
[Iron knife](https://runescape.wiki/w/Iron_knife), [Elder rune limbs](https://runescape.wiki/w/Elder_rune_limbs) and
[Necronium limbs](https://runescape.wiki/w/Necronium_limbs) straight from the wiki API and re-derived every value:

* All 99 milestone cells of `smithing-metals-950.tsv` (11 metals x 33%/66% heating, creation at full heat, +50/+100 heat
  cap, +1 base progress, 4-tick/3-tick smelting, double-bar level) match the Heat "Levelling benefit" table and the
  Smithing "Smelting speed", "Double bar chance" and "+1 base progress per swing" tables exactly.
* `resources/native950/smithing-recipes-fourthpass-950.json` and `resources/native950/smithing-fourthpass-950.properties`
  were regenerated from the cache with `tools/Native950SmithingFourthPassAssetDump.java` and are byte-identical to the
  committed files, so no row or pin is hand-written.
* All 283 distinct item ids the new roster references (products, bars, inputs, tools) exist in
  `dumps/items.txt` under exactly the names the code asserts.
* A sweep of the whole admitted anvil roster (759 station-187 rows) against the wiki's per-bar XP and progress rules
  reproduces every value except the 30 XP / 27 progress ammunition, limb and armour-spike rows listed in §2.3, each of
  which was checked individually against its item page.
* `tools`/map: an independent map probe confirms anvil 113258 @3229,3254, forge 113259 @3229,3257 and furnace
  113261 @3226,3256 around `;;nxt smithing`, and burial anvils 113268 x8 plus anvils 113262 x8 (and no forge or
  furnace inside 48 tiles) around `;;nxt artisans` — §5.3 is accurate.
* Merge hygiene: seven files whose line endings had been rewritten CRLF -> LF were restored to CRLF, so the shared
  `Native950ProductionThirdPassAcceptance.java` is a one-line diff (was 184/184) and `Native950ForgeUiAcceptance.java`
  three lines (was 147/147). No behaviour changed; every acceptance program and test was re-run afterwards.
