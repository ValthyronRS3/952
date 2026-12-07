# Fletching (skill 9) — fourth-pass implementation, 2026-09-14

Worktree `temp/skills4/wt/fletching`, branch `skill/fletching`, baseline `c1c2df5`.
Specification: `reports/fletching-audit.md` (same worktree). Audit evidence: `reports/fletching-audit/`.

## 1. What changed, in one paragraph

Every Fletching row on the native (950) client now comes from the 950 production records
(param `2640 == 19`) instead of the 2017 `Fletchables` enum. The enum carried pre-rebalance levels,
base XP and shaft yields (15 shafts for 12 XP where the record and the wiki say 5), so all 106 rows
the third pass exposed (94 enum rows plus the 12 cache-driven bolt-tip rows, see `fletching-audit.md`
§0) were replaced, and 136 records that had no row at all were added, for
**242 rows** covering shafts, headless shafts, every unstrung/strung shortbow and longbow from normal
to eternal magic, every stock, every crossbow (join + main-hand/off-hand/2h string, bronze → primal
and blurite), every arrow (bronze → elder rune, dragon, dark, primal, fragment, broad, ogre, brutal,
dinarrow family), every bolt (metal, silver, gem-tipped, bakriminel, ascension/ascendri, broad,
kebbit), every dart and off-hand dart, all twelve bolt-tip cuts, the eleven wood boxes, the inert
eternal magic wand/orb/staff, sagaie/bolas, the mithril grapple stage, wooden spear, bundle of
bamboo/tortle trap and the eldritch crossbow.

## 2. Sources

* **Wiki (RS3, `https://runescape.wiki`)** — raw wikitext cached under `temp/skills4/wiki/fletching/`
  (248 pages, fetched with `s4_wiki fletching "<Page>"`). The pages relied on are listed in
  `reports/fletching-audit.md` §8; the ones that carry a number used here are cited per family in §4.
  The parsed table is `reports/fletching-audit/wiki-recipes.txt` (207 `{{Infobox Recipe}}`/
  `{{Feather recipes}}` rows as committed; see §4 for the recount).
* **950 cache** — `reports/fletching-audit/cache-records-raw.txt` (652 records with `2640=19`) and
  `cache-records-main.txt` (344 in scope), produced by `reports/fletching-audit/FletchingProbe.java`.
* **Dumps** — `dumps/items.txt` for every id used (all 365 pinned items resolve there).

## 3. Files

New, owned by this skill:

| File | Purpose |
|---|---|
| `game/com/rs/game/player/client/Native950FletchingAssets.java` | Cache reader for Fletching records + this skill's SHA-256 pin file + `verifyCacheBindings()` |
| `game/com/rs/game/player/client/Native950FletchingRecipes.java` | TSV-driven registry; parses the table, builds and caches the 242 `Native950Production.Recipe` rows |
| `game/com/rs/game/player/client/Native950FletchingGates.java` | Secondary-requirement (`2641`/`2646`) handling, broad-ammunition unlock, persistence helpers |
| `game/com/rs/game/player/client/Native950FletchingFourthPassAcceptance.java` | Acceptance program |
| `resources/native950/fletching-recipes-950.tsv` | Row table (display id, ticks, animation, gate pair, extra tools, output override, note) |
| `resources/native950/fletching-fourthpass-950.properties` | 365 item, 8 struct and 27 sequence pins |
| `tests/modern947/Native950FletchingTest.java` | JUnit: table shape, tick families, gate pairs, unlock bits, version-5 round trip, `;;nxt fletching` |
| `tools/fletching_rows.py` | Generates the TSV from the cache dump (families + wiki tick overrides) |
| `tools/Native950FletchingAssetDump.java` | Generates the pin file from the TSV against the mounted cache |
| `tools/FletchingRegistryProbe.java` | Prints the built registry for diffing against cache and wiki |

Shared files, minimal local edits only:

| File | Edit |
|---|---|
| `Native950Production.java` | `Recipe.gate` field + `withGate`/`gated()`/`alternativeIds()`; one line in `refusal()`; `matchesPair`/`matchesInventory` now use `usesInput` so interchangeable materials open the menu; `verified()` accepts this skill's pin file for Fletching rows; `itemEntry()` accepts this skill's pins; the `Fletchables` loop is guarded by `Native950FletchingRecipes.ownsFletchables()` |
| `Native950ProductionRecipes.java` | The 11 `Cut bolt tips` rows and the hand-built oyster-pearl row are replaced by one `rows.addAll(Native950FletchingRecipes.rows())` |
| `Native950SkillProgress.java` | Version 5: one appended byte, one new constructor, `capture`/`restore` wiring (see §7) |
| `Player.java` | `native950FletchingUnlocks` field + getter/setter (bounded by `UNLOCK_MASK`) |
| `Native950SlayerDialogue.java` | One reward option: "Learn broad ammunition fletching (300 points)" |
| `Native950DevelopmentCommands.java` | `;;nxt fletching` bench kit (no teleport: Fletching has no station) |
| `com/rs/tools/modern/Native950CachePreflight.java` | One line: `Native950FletchingAssets.verifyCacheBindings();` |
| `Native950ProductionAcceptance.java` | Repaired (pre-existing baseline failure, see §8) |
| `Native950ProductionUiAcceptance.java` | Oak shafts 30 → 20 (the wiki/cache value) |
| `Native950ProductionThirdPassAcceptance.java` | Recipe count 276 → 412; the "every new row" loop now selects the third-pass rows by label instead of by a fixed index, and asserts it still exercises exactly 21 of them |
| `tests/modern947/Native950ProductionTest.java` | The enum-value assertion became "no Fletching row comes from the enum" |
| `tests/modern947/Native950SkillProgressTest.java` | Two byte offsets moved by the version-5 byte |

## 4. How a row is built, and the evidence per value

`Native950FletchingAssets.product(display, output, animation, delay, gateType, gateId, extraTools)`
reads one record and produces one `Recipe`. The rules, and why each one exists:

1. **Category.** `2640` must be 19. **Secondary requirement.** `2641`/`2646` must equal exactly the
   pair the TSV row declares, so a gated record can never be registered as an ungated one.
2. **Level** = `2645`. **Batch size** = `2653`. **Materials** = `2655..2664` / `2665..2674`.
   **Tools** = `2650..2652` (plus the TSV's `extra_tools`).
3. **Base XP** = `2697/10`, read **from the record first** and only then from the reward item.
   This is the fix for the alias "Arrow shaft" records: 34672 carries `2697=75` while item 52 carries
   `2697=50`, so oak logs are 7.5 XP and normal logs are 5 XP (wiki: *Shaft*). The third-pass reader
   (`Native950CraftingAssets.product`) read the reward item and would report 5 XP for every tier.
4. **Per-item records.** A record carrying param `2686` stores XP *per produced item* and input
   amounts *per produced item*; both are multiplied by `2653`. Verified against the wiki for every
   family: bronze arrow `2697=13`, `2653=15` → 15 arrows from 15 heads + 15 headless shafts for
   19.5 XP (wiki: *Bronze arrow*, 19.5); bronze bolts `2697=5`, `2653=10` → 5 XP (wiki: *Bronze
   bolts*); sagaie `2697=400`, `2653=5` → 200 XP (wiki: *Sagaie*).
5. **Missing XP is zero, not a rejection.** Bakriminel bolt shafts (24122) and sagaie shafts (21353)
   carry no `2697` at all; the wiki lists 0 XP for both.
6. **Alternative structs** `2675..2684` become real interchangeable families through
   `Recipe.withAlternatives`: struct 14981 = {314 Feather, 10090 Yellow, 10088 Red, 10089 Blue,
   10087 Stripy, 10091 Orange, 11525 Wimpy} (wiki: *Feather*, *Headless shaft*); struct 14982 = the
   same set at 4 per ogre shaft; struct 43672 = {1777 Bowstring, 53088 Fungal bowstring}
   (wiki: *Bowstring*, *Fungal bowstring*); structs 43648/43649/43666/43667 = the tradeable and
   untradeable resonant anima for the Jas/Ful/Wen/Bik arrows.
7. **Output.** `2989` when present (the alias shaft records point at item 52). The single record with
   no `2989` and a display-only product is 25480: it is named "Pearl bolt tips" like item 46 but has
   value 1, no GE category param 2195 and no inventory option, while item 46 has value 12, GE
   category 11 and the "Tip" option. The TSV's `output` column supplies 46, so oyster pearls give
   24 real pearl bolt tips (wiki: *Pearl bolt tips*). A sweep of all 242 outputs found no other
   record with a same-named sibling.

Cross-checks that were actually run:

* **Registry vs cache.** All 242 rows compared field by field against `cache-records-raw.txt`
  (level, base XP including the per-item rule, output id and quantity, every input amount including
  struct canonicals, the alternative sets, and the tool list): **0 mismatches**.
* **Registry vs wiki.** Recounted during the verification pass, because the counts first written
  here were taken from an intermediate parse and were wrong. `wiki-recipes.txt` as committed holds
  **207** recipe rows (not 204). Matching each by product name *and* batch size against the built
  registry: **203 matched, 4 unmatched**; of the 203, **197 agree on level and base XP and 6 differ**.
  Two of the six are the level-1 / 0-XP "Leon fletches it for 20 coins" variants of *Kebbit bolts*
  and *Long kebbit bolts*, which are deliberately excluded (§9.8), so the **genuine wiki/cache
  disagreements are the four in §6**: Elder shaft, Black brutal, Ogre arrow shaft, Orikalkum
  crossbow. The 4 unmatched rows are *Death Lotus dart*, *Masterwork bow*, the finished
  *Mithril grapple* and one duplicate variant — all in the §9 "not built" list.
  `wiki-recipes.txt` is also a stale snapshot: the page cache grew to 266 files afterwards.
  Re-parsing it today yields **231** rows → 220 matched (211 agree, 9 differ), 11 unmatched.
  The five extra "differ" rows are second wiki variants the 950 cache does not carry at all
  (the 315 XP *Dinarrow* recipe and the 15-anima / 1.5 XP *Jas dragonbane arrow* recipe; the cache
  holds only the 45-anima, 285 XP record), and all 11 unmatched rows are in §9 as not built.

### Timing

The cache stores no timing, so `ticks` comes from the wiki `ticks` field of the cited page and the
engine delay is `ticks - 1` (`Native950ProductionAction.processWithDelay` returns `delay`, and
`ActionManager` adds one tick). Families and citations:

| Family | Ticks | Wiki page checked |
|---|---|---|
| Knife carving: shafts, unstrung bows, stocks, inert wand/orb/staff, composite bow | 3 | Shaft, Shortbow (unstrung), Wooden stock, Elder shaft, Eternal magic shaft |
| Wood boxes | 4 | Wood box |
| Bolt tips (chisel) | 4 | Opal bolt tips |
| Kebbit bolts, sagaie shafts, bolas, bundle of bamboo, tortle trap, bakriminel bolt shafts | 3 | Kebbit bolts, Sagaie shaft, Bolas, Bundle of bamboo, Bakriminel bolt shafts |
| Wooden spear | 4 | Wooden spear |
| Stringing bows, joining/stringing crossbows, feathering shafts, tipping arrows, gem/bakriminel/ascension bolts, ogre/brutal, grapple | 2 | Shortbow, Bronze crossbow, Bronze crossbow (unstrung), Headless shaft, Bronze arrow, Opal bolts, Ogre arrow, Bronze brutal, Ascension bolts, Bakriminel bolts, Mithril grapple (unf), Wolf bone arrowheads, Ogre arrow shaft |
| Feathering bolts and darts, sagaie | 1 | Bronze bolts, Bronze dart, Broad-tipped bolts, Sagaie |
| Jas / Ful / Wen / Bik arrows | 7 | Jas dragonbane arrow |

Two rows needed an explicit override because the family rule would get them wrong: ogre arrow shafts
are 2 ticks despite using a knife, and bakriminel bolt shafts are 3 ticks without one — both from the
wiki `ticks` field of their own pages.

### Animations

`-1` for joining a stock and limbs (no player animation), 886 for chisel rows, 19516 for feathering
and tipping, 6671–6677 for crossbow stringing, 24938/24940/24943/24939 for knife carving by wood and
24945–24951 / 24952–24958 for short/long bow stringing — all of them sequences the 910 `Fletchables`
enum already used for the same family, re-pinned in this skill's file.

## 5. Interactions and UI

No new interface was bound. Rows reach the player through the existing router:

* `Native950Interactions.itemOnItem` → `Native950Production.pair` (knife on logs, bowstring on an
  unstrung bow, limbs on a stock, crossbow string on an unstrung crossbow, feathers on unfinished
  bolts/dart tips/shafts, heads on headless shafts, gem tips on bolts).
* The backpack options **Fletch / String / Tip / Feather / Craft** →
  `Native950Production.inventoryRecipes`.
* Both matchers now ask `Recipe.usesInput`, so a yellow/red/blue/stripy/orange/wimpy feather or a
  fungal bowstring opens the same menu as the plain one (previously only 314 and 1777 did).
* Presentation is the native 1370/1371 Make-X grid through `Native950ProductionMenu`. 241 of the 242
  display ids already have a cell in `production-ui-catalog-950.properties`; the exceptions are the
  wooden spear (47944, in no category) and the oyster-pearl row (its cell 25480 is a different id
  from its product 46, which `Native950ProductionMenu.match` will not map). Both fall back to the
  existing 1188 dialogue, which is the surface the third pass used for the same oyster-pearl row.
* `;;nxt fletching` supplies a bench kit (knife, chisel, normal/acadia/elder logs, feathers, headless
  shafts, crossbow string, elder rune limbs, broad arrowheads) and grants the broad unlock locally.
  No teleport was added: Fletching has no station in retail.

## 6. Wiki/cache disagreements (cache used unless stated)

| Item | Wiki | Cache (950) | Used |
|---|---|---|---|
| Elder shaft | item page 20 XP; the `Fletching` page says 22.5 | `2697=225` per batch → 22.5 | cache |
| Primal arrow | `Fletching` page 9.8 each; item page 20 each | `2697=200` with `2686` → 300 per 15 | cache |
| Black brutal | `Fletching` page 1.1 each; item page 6.4 total | `2697=64` with `2686` → 38.4 per 6 | cache |
| Ogre arrow shaft | item page 6.4 per log | `2697=16`, no `2686` → 1.6 per log | cache |
| Orikalkum crossbow | 43.0 | `2697=435` → 43.5 | cache |
| Flighted ogre arrow | infobox lists 6 feathers per 6 shafts | struct 14982 = 4 feathers per shaft → 24 per batch | cache |
| Kebbit bolts / Long kebbit bolts | tool: chisel | record stores no tool | wiki (chisel 1755 added through the TSV's `extra_tools`) |
| `Fletching/Level up table` | still lists pre-rebalance levels (bronze bolts 9, longbow 10, iron arrows 15) | item pages and records carry the 20 July 2026 values | cache + item pages |

## 7. Persistence

`Native950SkillProgress` moves to **version 5**. The only change is one byte appended at the very end
of `encode()`, after the version-4 toolbelt section:

```
... version 4 layout ...
u16 toolbeltLength, then toolbeltLength * i32 tool ids     (version >= 4)
u8  fletchingUnlocks                                        (version >= 5)   <-- new
```

`fletchingUnlocks` is masked to `Native950FletchingGates.UNLOCK_MASK` on both encode and decode, so
only bit 0 (broad ammunition) can ever be stored or restored; versions 1–4 still decode and read the
field as 0. `capture` reads it from the character through `Native950FletchingGates.unlocks(player)`
and `restore` writes it back. On the character itself it is one `int` field on `Player`
(`getNative950FletchingUnlocks` / `setNative950FletchingUnlocks`, also masked).

The unlock is bought in game from a Slayer master: the Rewards page gained "Learn broad ammunition
fletching (300 points)", which calls `Native950FletchingGates.buyBroadAmmunition` — it refuses when
the player is not next to a master, when the unlock is already owned, and when the 300 points are not
there, and it spends the points only after all three checks pass. No player file was written or
migrated by any of this work.

## 8. Tests and exact results

```
source <project>/temp/skills4/tools.sh

s4_compile fletching
  -> exit 0, no output (zero errors/warnings)

s4_run fletching com.rs.game.player.client.Native950FletchingFourthPassAcceptance
  PASS: 242 pinned cache-driven Fletching rows, none from the 2017 enum
  PASS: ten shaft tiers with wiki levels, yields and XP; level gate, 3-tick carving and alias XP
  PASS: acadia/elder/eternal bow and stock rows, bowstring or fungal bowstring, 2-tick stringing
  PASS: stock+limbs joining and main-hand/off-hand/2h stringing at the record's level and XP
  PASS: 15/10-per-action ammunition with per-item XP, any feather, off-hand darts and 4-tick bolt tips
  PASS: the eleven wood boxes upgrade in sequence at 4 ticks per box
  PASS: broad ammunition is bought, persisted and rechecked; four quest requirements stay documented
  PASS: 60-batch bound, full-backpack stop, walking cancellation and retained materials
  PASS: all 242 Fletching rows complete one real atomic batch and keep their tool
  PASS: fourth-pass Fletching, 242 cache-driven rows on the real router and ActionManager

s4_run fletching com.rs.game.player.client.Native950ProductionAcceptance          -> PASS (412 pinned recipes, 132 ticks, 780 frames)
s4_run fletching com.rs.game.player.client.Native950ProductionUiAcceptance        -> PASS (102 ticks, 600 frames)
s4_run fletching com.rs.game.player.client.Native950ProductionThirdPassAcceptance -> PASS (457 ticks, 1084 frames)
s4_run fletching com.rs.game.player.client.Native950ForgeUiAcceptance             -> PASS
s4_run fletching com.rs.game.player.client.Native950SlayerAcceptance              -> PASS
s4_run fletching com.rs.game.player.client.Native950ToolbeltAcceptance            -> PASS
s4_run fletching com.rs.game.player.client.Native950InventionRoutingAcceptance    -> PASS

s4_test fletching Native950FletchingTest Native950ProductionTest  -> OK (19 tests)
modern947.Native950SkillProgressTest (run with the same javac/JUnit line, package modern947)
                                                                  -> OK (11 tests)
```

The acceptance program covers, on the real cache and the real encrypted router: all ten shaft tiers
(level, yield, base XP, knife), the 29/30 teak level gate including "a refused action consumes
nothing", alias XP for oak and mahogany, eternal magic shafts, acadia/elder/eternal bows and stocks,
stringing with either bowstring, the elder crossbow chain into main-hand/off-hand/2h, per-item
ammunition semantics with any feather, off-hand darts, bolt tips, the wood-box upgrade chain,
the broad unlock (refusal → purchase → completion → snapshot → encode/decode → restore), the 60-batch
Make-X bound, a full-backpack carve of 27 stocks, walking cancellation, measured tick cadence for six
families (3/2/2/1/1/4), and one real atomic batch for **every** one of the 242 rows.

### Pre-existing failures

* `Native950ProductionAcceptance` **failed at the baseline** (`logs/fourthpass-Native950ProductionAcceptance.log`:
  "Make5 must stop after three logs and retain knife") because its first check drove the retired 1188
  choice page while knife-on-logs opens the native grid. Repaired: the fixture gained the same
  native-aware `choose` the UI acceptance already had, plus an explicit `select(output)`; every other
  assertion in the program is unchanged. It now passes.
* `Native950ProductionSecondPassAcceptance` still fails with exactly its baseline message
  ("Make-all stringing failed full-backpack replacement"). That check is Crafting's gold-amulet
  stringing (`1673` + `1759` → `1692`) through `Native950Crafting.pair`; it is untouched by this
  branch and belongs to the Crafting owner.

## 9. Remaining gaps and every approximation, stated plainly

Approximations in what was built:

1. **Timing is wiki-sourced, not cache-sourced.** The 950 records store no tick cost. The eldritch
   crossbow has no `ticks` field on its wiki page at all; it uses 2, the value of every other
   assembly row.
2. **Animations for woods the 910 enum never had** (teak, acadia, eternal magic) reuse the nearest
   pinned family (teak → the oak sequence 24940, acadia → 24943, eternal magic → the magic/elder
   sequences). There is no cache evidence tying a sequence to these woods; every sequence used is
   pinned, but the choice is an approximation.
3. **Four secondary requirements are registered but not enforced**: `61/8` The Knight's Sword
   (blurite crossbows/bolts, jade bolts), `62/44` Big Chompy Bird Hunting (ogre chain), `62/7` Zogre
   Flesh Eaters (brutal arrows), `62/6` (ogre composite bow). This engine implements three quests in
   total (`QuestManager.Quests`: Peril of Ice Mountain, Nomad's Requiem, King's Ransom), none of them
   these, so a quest predicate would make the content unreachable rather than gated — and the third
   pass already exposed blurite and jade bolts ungated. `Native950FletchingGates.unenforced()` lists
   the four pairs, and the unit test pins that list.
4. **Golden bamboo is not selectable.** Struct 14696 offers 5 Bamboo *or* 2 Golden bamboo;
   `Recipe.withAlternatives` swaps ids at a fixed amount and cannot express a different amount per
   member, so *Bundle of bamboo* and *Tortle trap* take 5 Bamboo only.
5. **Bakriminel bolts have no proximity rule.** Retail requires being near a bloodwood tree
   (objects 4135 / 18493 / 19153 / 24263); the row is unconditional here.
6. **Two rows fall back to the 1188 dialogue** instead of the native grid: the wooden spear (no
   catalog cell exists) and the oyster-pearl bolt tips (its catalog cell id differs from its product).
7. **Kebbit bolts use the wiki's chisel**, which the record does not store.
8. **The level-1 "Leon fletches it" kebbit records (25601, 25602)** are excluded: they consume coins
   and are an NPC service, not a training recipe.
9. XP is passed to `Skills.addXp` as the record's base value; the account rate is applied inside
   `Skills` and was not touched.

Retail content deliberately not built (audit §6, unchanged):

eternal magic / primal Mk.1–5 and (martial) upgrades (need the unfinished-fletching-item progress
model and a fletching workbench object interaction); masterwork bow and log shavings; scrimshaw (30
records, player-owned port); Death Lotus darts; blisterwood (quest logs); black stone arrows;
havensilver bolts; draconic shards; protean logs (fletch and fletch-and-burn); the 91 Dungeoneering
records; the finished mithril grapple (9419 carries no production record at all — only the unf stage
is built); portable fletcher; crystal knife, beaver, Wergali incense, Master Fledger and the level-104
arrow proficiency batch size; fungal bowstring *production* (a spinning-wheel record owned by
Crafting — it is accepted as a material here, not made here); birdhouses (Crafting-primary).

## 10. Commands used

```
python tools/fletching_rows.py                                   # regenerates the TSV from the cache dump
s4_probe fletching tools/Native950FletchingAssetDump.java Native950FletchingAssetDump <tsv> \
  | grep -E "^(#|item\.|struct\.|sequence\.)" > resources/native950/fletching-fourthpass-950.properties
s4_probe fletching tools/FletchingRegistryProbe.java FletchingRegistryProbe   # registry dump for diffing
s4_compile fletching
s4_run fletching com.rs.game.player.client.Native950FletchingFourthPassAcceptance
s4_test fletching Native950FletchingTest Native950ProductionTest
```

The pin file is generated, never hand-edited: 365 items, 8 structs (14696, 14981, 14982, 43648,
43649, 43666, 43667, 43672) and 27 sequences, each the SHA-256 of the raw definition bytes
(item index 19 shift 8, struct index 22 shift 5, sequence index 20 shift 7).
`Native950FletchingAssets.verifyCacheBindings()` re-hashes every entry and is called from
`Native950CachePreflight`; `Native950Production.verified()` refuses any Fletching row whose
materials, alternatives, product, tools or animation are not in that file.

## 11. Verification pass (adversarial review)

An independent verification pass re-derived every row straight from the cache params with its own
probe and re-fetched the wiki pages. It confirmed **0 registry/cache mismatches over all 242 rows**
(level, base XP including the `2686` per-item rule, output id and quantity, every input amount
including struct canonicals, the alternative sets, tools, delay and animation), confirmed the
proxy evidence for record 25480 (value 1 vs item 46's 12, no GE category param 2195, no inventory
option, no `2989`), confirmed that `QuestManager.Quests` holds only Peril of Ice Mountain, Nomad's
Requiem and King's Ransom and that the baseline `Fletchables` enum already exposed blurite
crossbows/bolts and jade bolts ungated (so enforcing `61/8` would remove existing content), and
re-ran the acceptance programs and unit tests. It fixed two defects:

1. **Line endings.** The fourth-pass edits had rewritten eight shared files from CRLF to LF
   (`Native950DevelopmentCommands`, `Native950ProductionAcceptance`,
   `Native950ProductionThirdPassAcceptance`, `Native950ProductionUiAcceptance`,
   `Native950SkillProgress`, `Native950CachePreflight` and the two shared tests), so every line of
   each counted as changed and would have conflicted with all 25 sibling branches. CRLF was
   restored; the real diff of those files is now 15/45/9/3/21/1/15/6 lines.
2. **A stale acceptance claim.** `Native950ProductionThirdPassAcceptance` still printed
   "all33 new ordinary recipes" after the loop was narrowed to the tar/preparation rows. It now
   counts what it exercises, prints the real number and asserts it is 21, so the filter can never
   silently exercise nothing.

The §4 wiki cross-check counts were also recounted and corrected (see §4).
