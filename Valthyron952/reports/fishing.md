# Fishing (skill 10) — fourth-pass implementation, revision 950

Worktree `temp/skills4/wt/fishing`, branch `skill/fishing`, baseline `c1c2df5`.
The audit this implements is `reports/fishing-audit.md`; its item numbers (A1…A17, B1…B25) are used throughout.
Wiki citations are RS3 (`https://runescape.wiki`); the raw wikitext is cached under `temp/skills4/wiki/fishing/`.

## 1. Sources

**Wiki.** The two load-bearing pages are **Module:Fishing chance calculator/data** (every level, base XP, lowchance,
highchance, `delay`, `is_gws_toggle` and `is_menaphos` flag) and **Module:Fishing chance calculator** (the formula, the
clamps, the rolling attempt order and the tool-multiplier groups). Site-to-NPC-id attribution comes from the
`{{Infobox NPC}} npcid` field of each spot page and the tiles from their `{{FishingSpotLocLine}}` location tables:
Fishing spot (small fishing net, bait) / (lure, bait) / (cage, harpoon) / (big fishing net, harpoon) / (crayfish) /
(Karambwan) / (Holy Lake) / (frog spawn, eels) / (slimy eels) / (lava eels) / (Meiyerditch Dungeon) / (Menaphos) /
(Otto's Grotto) / (Piscatoris Fishing Colony) / (Hemenster), Cavefish shoal, Rocktail shoal, Minnow (fishing spot),
Prifddinas Waterfall Fishing. Mechanics and equipment come from **Fishing**, **Fishing/Level up table**,
**Fishing spot**, **Barbarian Fishing**, **Otto Godblessed**, **Karambwan vessel (full)**, **Fishing rod-o-matic**,
**Crystal fishing rod**, **Tavia's fishing rod**, **Dragon harpoon**, **Barb-tail harpoon**, **Small/Big cast net**,
**Oily fishing rod**, and the individual `Raw <fish>` item pages. Section 2 of the audit lists the full fetch set.

**Cache.** `tools/FishingPinProbe.java` decodes and SHA-256-hashes every id this skill uses and writes
`resources/native950/fishing-fourthpass-950.properties`. Re-running it on the selected 950 cache reproduces the
committed file byte for byte (§5). Its printed table (name, menu options, `Native950IdValidity` verdict, stackability,
equip slot) is the cache evidence quoted below; it is also the evidence behind `reports/fishing-audit/cache-probe-950.tsv`
and `cache-probe2-950.tsv` from the audit stage.

## 2. What this pass added

### 2.1 New files (all owned by this skill)

| File | Contents |
| --- | --- |
| `resources/native950/fishing-fish-950.tsv` | 45 catch rows: key, item, level, base XP, lowchance, highchance, side-skill requirements/XP, great-white toggle flag, wiki page. |
| `resources/native950/fishing-spots-950.tsv` | 134 method rows keyed by (spot NPC id, menu slot) across 80 distinct spot NPCs: tool role, tool item, animation, cadence, bait alternatives in priority order with the fish each unlocks, the bare-handed fish list, the bait container returned on a catch, a `nomatic` flag, the site and the wiki page. |
| `resources/native950/fishing-spawns-950.tsv` | 159 extra natural spot tiles over 46 NPC ids and 40 regions, each a wiki location-table coordinate. |
| `resources/native950/fishing-fourthpass-950.properties` | 82 `npc.`, 75 `item.` and 6 `sequence.` SHA-256 pins. |
| `game/com/rs/game/player/client/Native950FishingTables.java` | Loader, identity (`pinnedSpot`, `verifiedSpot`, `verifiedOtto`), tool substitution and bonuses, saved flags, spawn merge, `verifyCacheBindings()`. |
| `game/com/rs/game/player/client/Native950BarbarianFishingDialogue.java` | Otto Godblessed's Barbarian Training conversation. |
| `tests/modern947/Native950FishingTablesTest.java` | JUnit cover for the tables, the curve, the orders, the tool rules and the saved byte. |
| `tools/gen-fishing-spots-tsv.py`, `tools/gen-fishing-spawns-tsv.py` | The generators that produced the two large TSVs, so the wiki-to-row mapping is reviewable. |

### 2.2 Inaccuracies fixed (audit section A)

| # | Was | Now | Evidence |
| --- | --- | --- | --- |
| A1 | NPC 6267 `[Cage]` gave **raw lobster** (40, 90 XP, 6/95) with a lobster pot | crayfish cage 13431 → **raw crayfish** 13435, level 1, 10 XP, 200/256, no bait, 4 ticks. Also added at Taverley and west of Sinclair Mansion (§2.4) | Fishing spot (crayfish) `npcid = 6267,6996,7862,7863,14907`; Raw crayfish; chance module row `crayfish`. Probe: 6267/7862/7863/14907 menu `[Cage]`, verdict SAME. Lobster is the `[Cage,-,Harpoon]` family (312, 321, 324 …). This was the only cage spot in the Lumbridge spawn scope, so level 1-20 training was simply wrong before. |
| A2 | NPC 329 `Bait` gave pike **and cavefish** (level 85) | pike only | Fishing spot (lure, bait); Raw cavefish comes only from a Cavefish shoal (8841). |
| A3 | NPC 1405 `Net`→sea turtle, `Harpoon`→manta ray | 1405/1406 are the Ape Atoll `[Net,-,Harpoon]` pair: big net (mackerel … bass) and harpoon (shark) | Fishing spot (big fishing net, harpoon) `npcid` list; probe 1405/1406 menu `[Net,-,Harpoon]` SAME. Sea turtle and manta ray come only from the Fishing Trawler or the deep-sea magical spot, neither of which is reachable (§4); the acceptance program and the JUnit test both assert that **no** table row can yield 395 or 389. |
| A4 | Big net gave mackerel, cod, bass, seaweed, oyster, attempted lowest-first | the module's eight rows in the module's order: leather boots 1061, seaweed 401, leather gloves 1059, mackerel 353, oyster 407, casket 405, cod 341, bass 363 | Module:Fishing chance calculator/data, group `Big net`; the module's `rollingChance` loop iterates the data order, so the data order *is* the attempt order. Casket/gloves/boots pins are new. |
| A5 | Net/Harpoon `Harpoon` gave shark only | shark, then **great white shark** (80, 130 XP, 3/40) when the player's toggle is on | module rows `shark` then `great white shark` with `is_gws_toggle = true`; item 34727 SAME. |
| A6 | NPC 1178 was a dedicated great-white spot | row deleted; 1178 is one of the three karambwan `[Bait]` spots | Fishing spot (Karambwan) `npcid = 1176,1177,1178`; probe 1178 menu `[Bait]`. |
| A7 | NPC 6996 `[Cage]` was the karambwan spot, tool = empty vessel 3157, no bait | karambwan is 1176/1177/1178 `Bait` with the **full** vessel 3159; each catch consumes the loaded vessel and hands back the empty one. 6996 is not admitted at all | Fishing spot (Karambwan); Karambwan vessel (full) `id = 3159`; probe 6996 menu `[Cage]`, verdict REPURPOSED. |
| A8 | Prifddinas urchins used a fishing rod **plus bait 313** on a "Lure" option | fishing rod, **no bait**, menu option `Catch` | Prifddinas Waterfall Fishing; probe 21778/21779/21780 menu `[Catch]`. |
| A9 | catch roll clamped the level to 99 | boosted level used unclamped | module `jagexInterpolation(hi, lo, level + virtual_levels)` — no clamp. |
| A10 | catch roll floored at 1 and capped at 255 | clamped to 0..256 | module clamps the chance to `[0,1]`: a 256 interpolation is a certainty, and the negative lowchance rows (magical spot −11) are genuinely impossible at low level. This is the one place the pass deliberately changed an earlier pass's number; the unit test assertion moved from 255 to 256 with a comment. |
| A14 | duplicate `Fish.CAVE_FISH` / `Fish.CAVEFISH` | one row (`CAVE_FISH` removed; `DivineFishing` already referenced `CAVEFISH`) | Raw cavefish. |
| A17 | acceptance asserted fishing must fail with an empty **backpack** | the scenario now empties the tool **belt** too before asserting refusal, then restores it | the belt seeds small net 303 (`toolbelt-950.json`, `default:true`); brief §"Known stale acceptance programs". |

A11 (the belt seeding the barbarian rod) is left alone — `toolbelt-950.json` belongs to another skill, and the method is
gated by the saved "Otto has taught me" flag instead, which is the retail gate that matters. A12, A13, A15, A16 are
carried forward: see §4.

### 2.3 Method coverage (audit section B)

Everything below is one table row plus, where needed, one code path. All 134 rows are admitted by the real cache.

- **B1 crayfish** — 6267/7862/7863/14907 `Cage`, level 1. New tiles at Taverley and west of Sinclair Mansion.
- **B2 the four standard families on every wiki-attributed id** — `[Net,-,Bait]` 316, 319, 320, 323, 325, 326, 327, 330,
  1331, 2724, 4908, 7045; `[Lure,-,Bait]` 309, 310, 311, 314, 315, 317, 318, 328, 329, 927, 1189, 1190, 3019, 26461,
  26462; `[Cage,-,Harpoon]` 312, 321, 324, 1332, 1399, 3804, 5470, 7046, 26458, 26459, 26460; `[Net,-,Harpoon]` 313, 322,
  1333, 1405, 1406, 3574, 3575, 5471, 7044, 20104, 26463. Every one of these ids probes SAME with exactly that menu.
- **B3 rainbow fish** (38, 80 XP, 8/64) — a Lure option now has two bait modes: stripy feather 10087 first (rainbow
  fish), ordinary feather 314 second (salmon, trout). Holding stripy feathers therefore changes what you catch, which is
  the retail behaviour; the priority order is a local decision and is asserted in both test layers.
- **B4 big-net incidentals** — see A4.
- **B5 great white shark** — see A5; the toggle is bit 3 of the saved flag byte, switched with `;;nxt fishing gws`
  (retail uses the settings menu, which is not a bound interface).
- **B6 Piscatoris 3848** — `Net` = monkfish (62, 120 XP, 48/90, 5 ticks), `Harpoon` = swordfish/tuna. The 910 roster id
  952 keeps its `Net` row.
- **B7 karambwanji at Holy Lake 1174** — `Net`, karambwanji (5, 5 XP, 100/250) then shrimps; "yield karambwanji and,
  occasionally, shrimps" (Fishing spot (Holy Lake)).
- **B8 karambwan** — `Native950Fishing.loadsVessel`/`loadVessel` hooked into `Native950Interactions.itemOnItem`:
  karambwanji 3150 on empty vessel 3157 (either order) → full vessel 3159, one atomic `Native950Skilling.exchange`,
  refused below Fishing 65. The spot rows 1176/1177/1178 require 3159, consume it and return 3157 with the fish.
- **B9 shoals** — cavefish 8841 and rocktail 8842 keep their rows (5 ticks); `;;nxt fishing lrc` reaches them.
- **B10 Barbarian Fishing** — spot 2722 `Use-rod`, barbarian rod 11323, leaping trout/salmon/sturgeon with the wiki's
  bait priority (fishing bait 313 → feathers 314 → fish offcuts 11334 → caviar 11326 → roe 11324) and the Strength and
  Agility requirements and XP on each catch (48/15/15 → 50+5+5, 58/30/30 → 70+6+6, 70/45/45 → 80+7+7). Unlocked by
  talking to Otto Godblessed 2725, who also hands the rod over.
- **B11 bare-handed fishing** — once Otto has taught it and it is switched on, every Harpoon option swaps its fish list
  for the bare-handed one (tuna 55/35 Str +8, swordfish 70/50 +10, shark 96/76 +11) and requires no harpoon at all.
  Revert through Otto or `;;nxt fishing barehand`.
- **B12 Menaphos** — 24571-24574 `Bait`: beltfish 72/92, catfish 60/85, desert sole 52/60.
- **B13 frog spawn and eels** — 2067/2068/5748/5749 `Net` (frog spawn 33/75, swamp weed 33/1) and `Bait`
  (slimy eel 28/65 then cave eel 38/80, the module's data order for the `Cave eel` spot group); Meiyerditch 7636
  slot 3 `Bait` the same.
- **B14 slimy eels** — 1236/1237/1238 `Bait` in Mort Myre.
- **B15 lava eels** — 800 and 15020 `Bait` with the oily fishing rod 1585 (53, 60 XP, 5 ticks).
- **B16 minnow** — 19298 `Fish` with a fishing rod, no bait (1, 12 XP, 200/256).
- **B17 Prifddinas urchins** — 21778/21779/21780 `Catch`, rod, no bait, 93/95/97 for 310/330/350 XP.
- **B20 wielded tools (partial)** — a row's tool may be substituted by anything in its module group that the player
  holds in the backpack, on the belt **or equipped**, with the wiki highchance multiplier applied as
  `floor(high × m)`: Tavia's rod 42276 (1.14), crystal fishing rod 35719/35720 and augmented 36959 (1.08), dragon
  harpoon 60101/60103 (1.09), fishing rod-o-matic 36953 (1.03), enhanced 50153 (1.04), plus the no-bonus barb-tail
  harpoon 10129 (level 35), the clay harpoons 14109/14101/29664/29656 (level 40) and the off-hand cast nets 20891/20892
  (big net level 16). The rod-o-matics substitute across every group ("can be used to fish in most fishing spots when
  wielded") except where the wiki says otherwise — slimy eel spots and lava eels carry a `nomatic` flag.
- **B22 Fishing Guild** — the guild door is not ported, so `;;nxt fishing guild` itself refuses below Fishing 68 and says so.

### 2.4 Natural spawns

`resources/native950/fishing-spawns-950.tsv` adds the wiki tiles for the sites the 910 roster has no row for:
crayfish at Taverley and Sinclair; Catherby 320/321/322; Fishing Guild 312/313; Rellekka 1331/1332/1333; Lumbridge
Swamp 4908; Barbarian Outpost 2724; Fishing Platform 316; north of Seers' Village 315; west of the Fishing Guild 310;
north of the Chaos Druid Tower 311; east of the Observatory 927; Shilo Village 317; Entrana 318; Elf Camp 1189/1190/20104;
Miscellania 1399; Jatizso 5470/5471; Burgh de Rott 3574/3575; Ape Atoll 1405; Piscatoris 3848; Otto's Grotto 2722 and
Otto Godblessed 2725; Menaphos 24571/24572/24573; the frog spawn, eel, Mort Myre, lava eel, Meiyerditch, Ashdale and
karambwan spots. Nothing is removed from `data/npcs/spawns.json`, and the deliberately unadmitted 6996 rows stay unadmitted.

Three one-line hooks carry them, each guarded by this skill's own identity check:

- `Native950World.spawnRegion` merges the rows (`Native950FishingTables.withFishingSpawns`), accepts a non-`isSafe`
  verdict only when `pinnedSpot` holds, and waives the clear-tile rule only for table spot ids — fishing spots stand in
  water, which is never a free floor tile, so the ordinary rule would refuse every one of them.
- `Native950SkillNpcPopulation.candidate/verified` admit table spot ids and Otto outside the Lumbridge scope.
- `NPCSpawnsDataParser.native950Row` is a public factory for the existing row type (one method, no behaviour change).

### 2.5 Identity, and why the repurposed ids are safe

`Native950IdValidity` compares 950 definitions with the 910 data by name. Seven wiki-attributed spot ids fail that
comparison: 1176/1177 (910 "Fish" → 950 "Fishing spot"), 1178 (renamed), 19298 ("Fishing spot" → "Minnow") and
21778-21780 ("Lure" → "Catch"). `Native950FishingTables.pinnedSpot` replaces the name comparison with stronger
evidence for these and only these: the raw definition must still hash to its SHA-256 pin **and** every table row for
that id must still find its exact option text in its menu slot. An id with no table row, or whose option text has
moved, still fails — 6996 (REPURPOSED, and the wrong site anyway), 22344 and the unverifiable post-910 ids are never
admitted, which both test layers assert.

## 3. Persistence

One unsigned byte is appended at the **end** of `Native950SkillProgress.encode()`, after every version-4 field, and the
format version becomes **5**. Versions 1-4 still decode (the byte is absent and reads as 0).

```
version 5 tail (1 byte, after the version-4 toolbelt block)
  fishingFlags  u8   bit0 barbarian rod learned
                     bit1 bare-handed fishing learned
                     bit2 bare-handed fishing active
                     bit3 great white shark toggle
                     bits 4-7 must be zero, otherwise IOException
```

`Native950SkillProgress.capture` reads it from `Native950FishingTables.flags(player)` and `restore` writes it back
through `restoreFlags`; `validateFlags` refuses anything outside the four bits, both on decode and on construction.
No player file is written or migrated by this pass.

## 4. Remaining gaps and local approximations (stated plainly)

**Deliberate approximations.**

- *Bait priority at a Lure spot.* The wiki says stripy feathers catch rainbow fish but does not state what happens when
  a player carries both kinds. This port prefers stripy feathers. Stated here because it is a choice, not a citation.
- *Karambwan theft.* The wiki says a karambwan may steal the karambwanji without being caught. The rate is undocumented,
  so it is **not implemented** rather than invented: a failed attempt here leaves the loaded vessel alone.
- *Bare-handed animation.* The 910 bare-handed sequence family (6704-6711) is present in the cache but has not been
  visually verified, so bare-handed catches reuse the pinned harpoon sequence 618. Cosmetic only.
- *Otto hands over the barbarian rod.* Retail has the player search the bed in Otto's cabin; no bed object is bound, so
  Otto gives the rod in conversation.
- *Site-to-id attribution.* The wiki lists crayfish ids (6267, 7862, 7863, 14907) and Menaphos ids (24571-24574) per
  page, not per tile. One SAME id is used per site and the TSV comment says so.
- *Raw lava eel XP.* The item page says 60, the chance module still says 30. 60 is implemented, citing the item page;
  both numbers are recorded here.
- *Shrimp and crayfish catch rates.* Update:Road to Restoration (6 February 2026) says these were reduced "to match
  other fish at the low levels", but the chance module still publishes 48/256 and 200/256 and the cache stores no catch
  rates, so the module values are what is implemented.
- *Great white shark and bare-handed toggles.* Retail puts both in the settings menu under Fishing. That interface is
  not bound, so they are reachable through Otto (bare-handed) and `;;nxt fishing gws|barehand`.
- *Quest gates.* Piscatoris, Shilo, Karambwan, Menaphos, Meiyerditch, lava eels, Prifddinas access, Barbarian Training
  as a quest and the Fishing Guild door are not ported. The mechanics are reachable through `;;nxt fishing <site>`,
  `;;nxt fishing kit` and `;;item`, and the guild teleport re-applies the level 68 requirement itself.

**Not implemented (audit items carried forward).**

- A12/B18 spot relocation (retail moves a spot to a nearby square on average every 4 min 12 s). The native journey still
  treats a moved spot as a cancellation; adding movement needs a scheduler decision this pass does not own.
- A13/B19 the Agility double catch for tuna (35), swordfish (50) and shark (76). The wiki documents that it happens but
  not how often, so nothing was invented.
- B21 shark/fury shark outfits, familiars, perfect juju, skillchompas and the Ring of Whispers; B24 outfit XP and urns.
  These need equipment/familiar surfaces this skill does not own.
- B23 floating crystals 21628 (Tarddiad, The Light Within): the crystal fragment item id was never confirmed by probe.
- B25 raw davio 51306, raw giant crayfish 60684 and raw ghostly sole 55302 / spot 30285: the items exist in the cache but
  Davendale, Havenhythe and the City of Um have no reachable area in this port.
- Section C of the audit is unchanged and unbuilt: the Deep Sea Fishing hub (its own map id 704 with no world
  coordinates), the Fishing Trawler, the Arc, Croesus, Fish Flingers, the Giant Oyster, Crystallise and the retail
  settings toggles.

## 5. Commands and results

All run from Git Bash with `source <project>/temp/skills4/tools.sh`.

```
s4_compile fishing                                                  -> exit 0, no errors
s4_probe fishing <wt>/tools/FishingPinProbe.java \
    com.rs.game.player.client.FishingPinProbe <regen.properties>    -> exit 0
diff resources/native950/fishing-fourthpass-950.properties <regen>  -> identical (pins reproduce on this cache)
s4_run fishing com.rs.game.player.client.Native950FishingCookingAcceptance   -> exit 0
s4_test fishing Native950FishingTablesTest Native950FishingCookingTest \
        Native950SkillNpcPopulationTest                             -> OK (17 tests)
JUnitCore modern947.Native950SkillProgressTest                      -> OK (11 tests)
s4_run fishing com.rs.game.player.client.Native950WorldAcceptance   -> exit 0
s4_run fishing com.rs.game.player.client.Native950NpcSkillsAcceptance -> exit 0
```

`Native950FishingCookingAcceptance` prints, in order:

```
PASS: fourth-pass Fishing tables match the wiki catch table, attempt order, bait priority and spot identity
PASS: stopped fishing callback, controller change and combat cannot grant catches or XP
PASS: 134 fishing methods, 45 cooking recipes admitted by actual950 assets
      (45 catches, 134 spot rows, 159 spawn rows in 40 regions)
PASS: crayfish, big net, great white toggle, bare-handed, barbarian rod, karambwan vessel, Menaphos,
      Piscatoris, Prifddinas, minnow, shoals and wielded tool substitutes
PASS: version-5 Fishing flag byte captures, encodes, decodes, restores and stays bounded
PASS: paired950 Fishing/Cooking assets, originalActionManager catches/consumption/XP,
      no-tool/bait/level/full-bag checks, cooking full-bag exchange and scene cancellation
```

It drives a real catch on the crayfish, big-net, toggled great white, bare-handed, barbarian-rod, karambwan, Menaphos,
Piscatoris, Prifddinas, Ashdale and cavefish methods; asserts the refusals (no tool anywhere including an emptied belt,
no bait, below the Fishing level, below the Strength/Agility requirement, full backpack, rod-o-matic at a slimy eel
spot); asserts the wielded crystal rod is accepted in the fly rod's place; and round-trips the version-5 flag byte.

**Regressions.** All 47 acceptance programs under `game/com/rs/game/player/client/Native950*Acceptance.java` were run
on this branch. 41 pass. The six failures are exactly the six the brief already records as failing on the unchanged
baseline (`temp/skills4/baseline-acceptance-batch.json`), with their original messages, and all belong to other skills:

| Program | Message (identical to the baseline) |
| --- | --- |
| `Native950CraftingRoutingAcceptance` | Needle/leather menu and first thread reel |
| `Native950MiningAcceptance` | No-pickaxe rock yielded ore |
| `Native950ProductionAcceptance` | Make5 must stop after three logs and retain knife |
| `Native950ProductionSecondPassAcceptance` | Make-all stringing … full-backpack |
| `Native950SkillingAcceptance` | No-tool tree yielded a log |
| `Native950SmithingAcceptance` | Missing hammer accepted |

The seventh baseline failure, `Native950FishingCookingAcceptance`, is this skill's and now passes.
`Native950InventionRoutingAcceptance` failed once in a batch that was sharing the machine with a second JVM and
passes on its own (it is a tick-budget test: `f.run(14)` around the restoration bench); it is not affected by anything
here, since it runs with `SPAWNS_PROPERTY=false` and never uses item-on-item.

`Native950CachePreflight` also runs clean (`s4_run fishing com.rs.tools.modern.Native950CachePreflight` -> exit 0),
which is the entry point that calls `Native950FishingTables.verifyCacheBindings()`.

## 6. Shared files touched, and how little

| File | Edit |
| --- | --- |
| `content/com/rs/game/player/actions/Fishing.java` | A native-row constructor and the 910 enum corrections (A1, A2, A3, A6, A7, A8, A14); the legacy branch is otherwise untouched. |
| `game/com/rs/game/player/client/Native950Interactions.java` | Otto added to the `npcSkill` chain plus a four-line dialogue branch; a three-line `itemOnItem` branch for the karambwan vessel. |
| `game/com/rs/game/player/client/Native950World.java` | One merged-row line, one verdict override, one clear-tile override. |
| `game/com/rs/game/player/client/Native950SkillNpcPopulation.java` | Spot ids and Otto added to `candidate`; two guarded lines at the top of `verified`. |
| `game/com/rs/game/player/client/Native950SkillProgress.java` | Version 5: one field, one constructor overload, one encode byte, one decode block. |
| `game/com/rs/game/player/client/Native950DevelopmentCommands.java` | `;;nxt fishing <site> | kit | gws | barehand | status` and one word in the help line. |
| `game/com/rs/tools/modern/Native950CachePreflight.java` | One `verifyCacheBindings()` call. |
| `game/com/rs/utils/data/parsers/npcs/NPCSpawnsDataParser.java` | One public factory for the existing row type. |
| `game/com/rs/game/player/client/Native950WorldAcceptance.java`, `Native950NpcSkillsAcceptance.java` | Their spawn mirrors follow the owner's new rules and audit the Fishing population as its own bucket, so both stay exact. |
| `tests/modern947/Native950SkillNpcPopulationTest.java`, `Native950SkillProgressTest.java`, `Native950FishingCookingTest.java` | Three assertions moved by the new candidates, the version-5 byte and the 256 cap; each carries a comment saying why. |

## 7. Test routes

```
;;nxt fishing                      list the sites
;;nxt fishing draynor | crayfish | lumbridge | barbvillage | catherby | musa | guild | rellekka | lrc
;;nxt fishing otto | piscatoris | menaphos | karambwan | holylake | swampcaves | mortmyre | lavaeels
;;nxt fishing ashdale | prif
;;nxt fishing kit                  fishing bait, feathers, stripy feathers, living minerals, fish offcuts,
                                   karambwanji, an empty karambwan vessel and an oily fishing rod
;;nxt fishing gws | barehand       the two toggles retail keeps in the settings menu
;;nxt fishing status               table sizes, admitted rows and the current saved flags
;;nxt level 10 <level>             raise Fishing; ;;nxt level 4 / 17 for Strength / Agility
```

`;;npc <id>`, `;;item <id> [n]` and `;;obj` are unchanged and still reach every spot and tool by hand.

## 8. Verification pass (adversarial review)

Independent re-fetch of Module:Fishing chance calculator (+/data), Fishing, Barbarian Fishing, every
`Fishing spot (...)` page, Otto Godblessed, Prifddinas Waterfall Fishing, Raw lava eel, Fishing rod-o-matic,
Crystal fishing rod, Tavia's fishing rod, Dragon harpoon, Barb-tail harpoon, Small/Big cast net and
Karambwan vessel (full). Findings and repairs made in this pass:

- **Attempt order at the cave/slimy eel Bait option (fixed).** `Module:Fishing chance calculator/data` defines
  the `Cave eel` spot group as *slimy eel* (level 28) then *cave eel* (level 38), and `Fishing#Mechanics`
  states that the defined order is the attempt order ("anchovies are defined first. Thus you will first attempt
  to roll anchovies..."). The table had them reversed on 2067/2068/5748/5749 slot 3 and 7636 slot 3, which
  over-produced cave eels above level 38. The five rows and `tools/gen-fishing-spots-tsv.py` now carry
  `313:SLIMY_EEL,CAVE_EEL`.
- **Duplicate natural spawns (fixed, second verification pass).** Five of the 159 wiki tiles are tiles the 910
  `data/npcs/spawns.json` roster already carries for the *same* spot id - Meiyerditch 7636 at (3618,9736),
  (3620,9732), (3624,9736), (3625,9738) and the karambwan spot 1177 at (2912,3119). Because fourth-pass Fishing
  spots are now `Native950SkillNpcPopulation` candidates, both rows passed every gate and stood two identical
  spots on one square (the whole Meiyerditch site was doubled). `Native950FishingTables.withFishingSpawns` now
  skips a table row whose exact (npc, x, y, plane) the region's 910 rows already hold; a probe over all 65,536
  regions reports 0 duplicate merged rows afterwards (5 before). The TSV keeps all 159 wiki tiles.
- **Side-skill refusal message (fixed, second verification pass).** When the only thing stopping a catch was the
  Strength/Agility requirement - a barbarian rod at Fishing 48 with Strength 1, or a bare-handed harpoon spot -
  the refusal still read "You need a Fishing level of 48 to fish here", blaming a level the player already had.
  `Native950Fishing.Journey.resolve` now recognises that case and quotes the easiest fish at the spot instead:
  "You need Strength 15 and Agility 15 to catch anything here", "You need Strength 35 to catch anything here".
  Behaviour is unchanged - the attempt was and is refused - and both test layers still assert the refusal.
- **Line endings (fixed).** Nine pre-existing files (`Fishing.java`, `Native950Fishing.java`,
  `Native950FishingCookingAcceptance.java`, `Native950NpcSkillsAcceptance.java`, `Native950SkillProgress.java`,
  `Native950WorldAcceptance.java`, `Native950FishingCookingTest.java`, `Native950SkillNpcPopulationTest.java`,
  `Native950SkillProgressTest.java`) had been rewritten from CRLF to LF, so git showed every line as changed.
  They are back on CRLF; the diff against `c1c2df5` is now content-only, which matters because
  `Native950SkillProgress`, its test and the two spawn mirrors are exactly the files the other branches touch.

Confirmed independently, no change needed:

- The 255 -> 256 cap. `Module:Fishing chance calculator` line 269 reads
  `newRollingChance = (1-rollingChance) * math.max(math.min(rawchance/256, 1), 0)`: the chance is clamped to
  `[0,1]`, so a 256 interpolation is a certainty and a negative lowchance is genuinely impossible.
  `Fishing#Mechanics` settles it independently: "At level 99 with no other buffs, anchovies are exactly 50%
  successful, then shrimp are 100% successful", which only holds if 256 is reachable. A brute-force comparison
  of the old and the new roll over all 45 rows and levels 1-120 confirms the scope: **at levels 1-99 the only
  rows that move are the three whose highchance is 256** (shrimps, crayfish, minnow) and only at level 99, from
  255 to 256. Every change above level 99 comes from A9 (the boosted level is no longer clamped to 99), not from
  the cap. The low clamp moving from 1 to 0 is inert for every implemented row: none of them interpolates below
  1 at any level (only the unimplemented deep-sea rows have a negative lowchance), which is why the acceptance
  program exercises that branch with a synthetic `(-11, 59)` pair.
- All 159 spawn tiles are real: 158 match an `x:<n>,y:<n>` entry in the `{{FishingSpotLocLine}}` table of the
  page the row cites; the last one, Otto himself, matches `{{NPC map|npcid=2725|x=2501|y=3487}}` on
  Otto Godblessed. A collision probe over the live 950 map reports 157/159 tiles blocked (they are water,
  which is why the clear-tile rule is waived), 156/159 with at least one standable adjacent tile, and 159/159
  passing `verifiedSpot`/`verifiedOtto` against the pins and live menus. Three tiles - 927 (2461,3150),
  1399 (2576,3850) and 318 (2845,3356) - have no standable neighbour on this map and will spawn a spot nobody
  can reach; every one of those three sites keeps other, reachable tiles, so no site is lost.
- Versions 1-5 of the nested block all decode after the version-5 tail (probe: v1/v2/v3/v4 streams decode with
  `fishingFlags = 0`; all sixteen legal flag values round-trip; `0x10` and `0xFF` raise `IOException`;
  version 6 is refused). No player file is written or migrated.
- Every pinned id exists in `dumps/items.txt` and `dumps/npcs.txt` under the name the code assumes (75 items,
  82 NPCs, 6 sequences; zero misses). Re-running `tools/FishingPinProbe.java` reproduces
  `fishing-fourthpass-950.properties` byte for byte.
- Independent re-verification (second pass): a probe that reads `NPCDefinitions` directly, without going through
  any of this skill's code, confirms all **134** (npc, slot, option) rows still match the live 950 menu text
  exactly (0 mismatches); a machine comparison of all 45 catch rows against a fresh copy of
  `Module:Fishing chance calculator/data` matches on level, base XP, lowchance and highchance for 41 of the 42
  rows the module names (the 42nd is the documented lava-eel XP), with the three bare-handed rows taken from
  Barbarian Fishing; and re-running `tools/gen-fishing-spots-tsv.py` and `gen-fishing-spawns-tsv.py` reproduces
  both committed TSVs byte for byte (134 and 159 rows).
- Independent re-verification (second pass): 59 of the item ids the tables use match the `|id =` field of their
  own wiki page; the site each spot id is attributed to matches the inline `<!--site-->id` comments in the
  `npcid` list of the page the row cites, for all 80 ids; all 159 spawn tiles match an `x:<n>,y:<n>` entry (or,
  for Otto, the `{{NPC map}}` coordinates) on the cited page. The `is_menaphos` 1.1 multiplier the chance module
  applies unconditionally is **not** implemented on purpose: `Fishing#Buffs` identifies it as Tier 8 Menaphos
  Port district reputation, a buff the player earns, and that reputation is not ported.

After the duplicate-spawn repair the counters move by exactly the five removed rows:
`Native950WorldAcceptance` reports `spawns[regions=97,rows=635,spawned=569,...]` (was 640/574) and
`Native950NpcSkillsAcceptance` 443 source rows / 429 clear spawns (was 448/434). Re-run on the repaired branch:
`s4_compile fishing` exit 0; `Native950FishingTablesTest`+`Native950FishingCookingTest`+
`Native950SkillNpcPopulationTest` OK (17 tests); `modern947.Native950SkillProgressTest` OK (11 tests);
`Native950FishingCookingAcceptance`, `Native950WorldAcceptance`, `Native950NpcSkillsAcceptance` and
`Native950CachePreflight` all exit 0; the full 47-program acceptance sweep is 41 pass / 6 fail, and the six are
exactly the six other skills' baseline failures.
