# Divination — fourth-pass implementation (skill 25)

Worktree `temp/skills4/wt/divination`, branch `skill/divination`, baseline `c1c2df5`.
Specification: `reports/divination-audit.md` (audit stage, committed unchanged as `dfebe48`).

---

## 0. Sources

### Wiki (RS3, `https://runescape.wiki`) — cached under `temp/skills4/wiki/divination/`

| Page | Used for |
|---|---|
| [Divination](https://runescape.wiki/w/Divination) | harvesting, spring duration, critical chance, converting, boons, rift locations, chronicle fragments, Memory Overflow |
| [Divination#Divine energy](https://runescape.wiki/w/Divination) | 1–3 / 2–3 / 3 energy bands at levels 1‑44 / 45‑74 / 75+ |
| [Divination#Critical chance and enriched memories](https://runescape.wiki/w/Divination) | 39/59/79/99 → +2/+4/+7/+10 % (highest only); crit over 100 % |
| [Divination#Spring duration](https://runescape.wiki/w/Divination) | 60 s base, +15 s per extra player to +75 s, +30 s cape (not modelled) |
| [Divination#Converting](https://runescape.wiki/w/Divination) | mode names, selection order, 1–2 base energy rising to 5, ×1.5 enriched |
| [Divination#Boons](https://runescape.wiki/w/Divination) | boons are permanent unlocks; the option disappears once unlocked |
| [Pale wisp](https://runescape.wiki/w/Pale_wisp) … [Incandescent wisp](https://runescape.wiki/w/Incandescent_wisp), [Elder wisp](https://runescape.wiki/w/Elder_wisp) | per‑tier harvest XP (post‑rebalance), energy drop notes |
| [Pale memory](https://runescape.wiki/w/Pale_memory) … [Incandescent memory](https://runescape.wiki/w/Incandescent_memory), [Elder memory](https://runescape.wiki/w/Elder_memory) | per‑tier conversion XP (post‑rebalance), enhanced figures |
| [Energy rift](https://runescape.wiki/w/Energy_rift) | a rift at every colony; five‑option menu; conversion order |
| [Spring (Divination)](https://runescape.wiki/w/Spring_(Divination)) | wisp→spring transformation; 16 Feb 2026 patch history |
| [Chronicle fragment](https://runescape.wiki/w/Chronicle_fragment) | 30 / 15 fragments, enhanced 6‑second window, Hunter XP, **the full 99‑level XP table** |
| [Enriched wisp](https://runescape.wiki/w/Enriched_wisp), [Enriched memory](https://runescape.wiki/w/Enriched_memory) | enriched ids, ×2 XP, +100 % crit |
| [Module:Calculator Divination/Transmutation](https://runescape.wiki/w/Module:Calculator_Divination/Transmutation) | cross‑check of every transmutation row against the cache |
| [Boon](https://runescape.wiki/w/Boon), [Portent](https://runescape.wiki/w/Portent), [Sign](https://runescape.wiki/w/Sign), [Divine location](https://runescape.wiki/w/Divine_location), [Guthixian Cache](https://runescape.wiki/w/Guthixian_Cache), [Hall of Memories](https://runescape.wiki/w/Hall_of_Memories), [Memory Overflow](https://runescape.wiki/w/Memory_Overflow_(status)) | products, removed content, out‑of‑reach systems |

### Cache (read‑only 950)

| Artefact | Where |
|---|---|
| Fourth‑pass pin generator + weave decoder | `tools/DivinationPinProbe.java` → `temp/skills4/out/divination-pin-probe.log` |
| Colony reach‑ring tile finder | `tools/DivinationColonyTileProbe.java` |
| Audit‑stage probes (rift transforms, elder tier, NPC/item identities) | `tools/DivinationFourthPassProbe.java`, `reports/divination-fourthpass-probe.log` |
| Full category‑26 product catalogue | `reports/divination-cache-category26-950.tsv` |
| The thirteen native weave grids | `reports/divination-weave-grids-950.txt` |

---

## 1. What was implemented

### 1.1 New files

| Path | Role |
|---|---|
| `game/com/rs/game/player/client/Native950DivinationAssets.java` | Divination‑owned SHA‑256 pin reader (object/npc/item/sequence/graphic/struct/varbit) and the varbit transform resolver |
| `game/com/rs/game/player/client/Native950DivinationProducts.java` | generic category‑26 weave reader, the weave TSV, the chronicle XP table and the elder spawn table |
| `game/com/rs/game/player/client/Native950DivinationFourthPassAcceptance.java` | 11‑section acceptance program |
| `resources/native950/divination-fourthpass-950.properties` | **213 pins**: 166 item, 25 struct, 14 object, 7 npc, 1 varbit |
| `resources/native950/divination-weave-950.tsv` | **106 weave rows** across the 13 tier grids |
| `resources/native950/divination-chronicle-xp-950.tsv` | **99 rows**: Divination XP per chronicle fragment, rift and May Stormbrewer columns |
| `resources/native950/divination-elder-spawns-950.tsv` | 13 Elder Halls wisp spawn tiles |
| `tools/DivinationPinProbe.java`, `tools/DivinationColonyTileProbe.java` | probe sources |

The shared `resources/native950/runecrafting-divination-assets-950.properties` was **not** edited.

### 1.2 Audit item by audit item

| Audit | Status | What was done | Evidence |
|---|---|---|---|
| **A1 / B1** rift admission | **fixed** | `isRift` now resolves varbit‑switched scenery. `riftDefinition(WorldObject)` accepts a base record with `transforms == null` (87306) or resolves `transforms[varbit 52328 = 0]` for the clickspots, then requires name `Energy rift` and `options[0] == "Convert memories"`. All 13 colonies work (2571 ×11, 87306 pale, 66522→89975 Elder Halls); decorative 2572/2573/2574/16535 resolve to unnamed scenery and are refused | probe §A/§B; acceptance §1 |
| **A2 / B2** weave menu | **fixed** | `weaveChoices` returns the tier's whole product list; `Native950ProductionMenu.openChoices` therefore selects the native grid (7814–7825, 3300) instead of a dialogue list. 106 rows decoded generically from the cache params | acceptance §2, §2b |
| **A3 / B6** energy per harvest | **fixed** | `DivinationHarvest.ordinaryEnergyAmount(level, roll)` = 1–3 at 1‑44, 2–3 at 45‑74, always 3 at 75+ | Divination#Divine energy; unit test `energyPerHarvestFollowsTheThreeLevelBands` |
| **A4 / B6** harvest XP | **fixed** (post‑rebalance set) | `WispInfo.getHarvestXp()` → `double`: 1.3 / 2.3 / 3.5 / 4.6 / 5.5 / 6 / 7 / 8 / 9 / 10 / 11 / 12, Elder 8.5 | each wisp page; unit test |
| **A5 / B6** conversion XP | **fixed** (post‑rebalance set) | `MemoryInfo.getXp()` → `double`: 4 / 4.6 / 5.6 / 7.7 / 13 / 19 / 25 / 32 / 35 / 38 / 42 / 45, Elder 33.5 | each memory page; unit test asserts base×1.25 = the page's "with energy" figure for every tier |
| **A6 / B7** memory→energy yield | **kept, corrected in verification** | the implementation stage replaced the level‑indexed table with a flat per‑tier base; the verification stage found that every memory page publishes an explicit level‑indexed "Converting to energy" / "Conversion" table and restored it verbatim (incandescent's last row corrected from 5.2 to the published **5.05**, gleaming's ninth row from 2.85 to the published **2.8**). ×1.5 enriched and ×1.1 boon still apply; the invented cap of 5 is gone | Pale memory … Incandescent memory; unit test `conversionEnergyYieldMatchesEachMemoryPageTable` |
| **A7** memory chance | **kept, now declared** | `ordinaryMemoryChance` unchanged; its javadoc and §3 below state plainly that the wiki publishes no number |
| **A8 / B8** critical chance | **fixed** | 60 % cap removed; 39/59/79/99 milestones added (highest only); `enrichedMemories(crit, roll)` grants `crit/100` guaranteed plus one Bernoulli roll on the remainder; enriched wisp/spring adds a flat +100 % | Divination#Critical chance; unit test |
| **A9 / B3** wisp → spring | **fixed** | the first harvest transforms the wisp into its spring (`NPC.setNative950Definition`), starts a 60 s lease, and a lazy sweep reverts it and stops harvesters when it expires. +15 s per additional harvester capped at +75 s | acceptance §4 |
| **A10** wander radius | **already correct** | data‑spawned wisps already use `Native950World.DATA_WANDER_RADIUS = 5`. `Wisp.setRandomWalk(1|2)` is on the unreachable legacy path and was left alone | `Native950World.wanderRadius` |
| **A11 / B13** rift options 3–5 | **fixed** | router admits options 1–5; 3 = Empower, 4 = Check power, 5 = Progress | acceptance §6c |
| **A12** mode names | **fixed** | "Memories to Experience", "Memories and Energy to Experience", "Memories to Energy", in the wiki's order | Divination#Converting |
| **A13** selection order | **fixed** | `selectByBackpackOrder` walks slots 0‑27 in order for normal memories regardless of tier; enhanced mode still takes enriched memories first | Energy rift |
| **A14 / B5** Boon of elder energy | **added** | item 31325, level 75, 1375 Elder **or** Lustrous (struct 27832), 16 XP, appended as boon slot 12 | acceptance §3 |
| **A15** stale transmutation table | **superseded** | the legacy `DivinationTransmute.Transmutations` enum was left untouched and remains unreachable on 950; every live row now comes from the cache, so all 25 stale rows are moot. The acceptance asserts each row's level/XP/output/inputs against the cache directly | acceptance §2 |
| **A16** item catalogue | **fixed** | `itemEntry`/`itemEntries` now cover every weave product, ingredient, alternative, boon, elder item and chronicle fragment |
| **A17** synthetic rift probe | **fixed** | `verifyCacheBindings()` asserts the 13 real colony rift placements instead of a synthetic Varrock tile |
| **B4** Elder tier | **added** | `WispInfo.ELDER` / `MemoryInfo.ELDER` appended at ordinal 12 (ordinals 0‑11 untouched): wisp 13614, enriched 13615, spring 13616, enriched spring 13627, energy 31312, memory 31326, enriched 31327, level 75, harvest 8.5, convert 33.5. 13 spawn tiles placed from a skill‑owned TSV | acceptance §6, §6b |
| **B9** `;;nxt divination` | **added** | `;;nxt divination` lists the colonies, `;;nxt divination <tier>` moves to that colony's standing tile. All 13 tiles verified walkable and inside the engine's reach ring | acceptance §8 |
| **B10** chronicle fragments | **added** | escape on harvest (1/825), NPC 18204 with `Capture`, capture inside 6 s yields the enhanced fragment 51489, Hunter XP = 10 × Hunter level; offering to a rift or from the backpack pays the wiki's published per‑level XP. An enhanced fragment is worth **×1.5 experience** (`Module:Chronicle fragment`: `num + 1.5 * num_enh`) and **×2 charge** — the implementation stage had ×1 XP at the rift and ×2 XP from the backpack; both corrected in verification | acceptance §6c |
| **B11** empowerment / enriched wisp | **added** | 30 regular or 15 enhanced fragments fill a rift (enhanced count double and are spent first); charge above 100 % is lost; overflow spawns the colony's enriched wisp with a 2‑minute idle life, and re‑empowering while one is alive only refreshes it | acceptance §6c |
| **B14** 800‑memory counter | **partial** | rift option 5 reports the player's cumulative converted‑memory count against the 800 target and says the cache itself is unavailable |
| **B16** cursed‑energy rows | **deferred** — see §4 |
| **B12, B15, B17, B18, B19** | **deferred** — see §4 |
| **C1–C10** | documented, not built (unchanged from the audit) |

### 1.3 The generic weave reader

`Native950DivinationProducts.recipe(product)` builds a `Native950Production.Recipe` from the cache alone. It differs from `Native950CraftingAssets.product` in exactly the four ways the audit predicted, each handled explicitly:

1. **Sub‑category 2641 is not required to be 0.** Boons set 62, attuned portents 6, god‑remnant transmutes 61. Membership is decided by the weave TSV instead.
2. **An input slot may carry an item with amount 0** (the four locators, e.g. Inferior locator `29315×100, 436×0`). The real amount comes from that item's alternative struct, whose first entry is the same item (`struct 42738: 436×20 …`).
3. **A row may have no direct input at all** and take everything from the struct — every boon (`29373`: no 2655 slot, `2665 = 100`, `struct 22975: 29313×100, 29314×100`) and rows whose primary material is interchangeable (Raw trout `29314×2` + `struct 22973: 327×5 13435×5 321×5 317×5`).
4. **`param 2653 > 1` is stored per single output** for the three charm rows only. Those three are whitelisted with the wiki calculator totals and asserted at load; **any other row with `2653 > 1` is refused outright** rather than silently multiplied. (The Arc rows 38591–38598, the other `2653 > 1` family, are not in any weave grid and never reach this reader.)

Inside every alternative family the first struct entry is the canonical material and carries the amount; the reader refuses a family whose entries disagree on amount.

---

## 2. Persistence

`Native950SkillProgress` moves from version **4** to version **5**.

* Header `int` version is now `5`.
* Everything written by versions 1–4 is unchanged and written in the same order. The existing `writeShort(boonBits)` is now explicitly masked to the **legacy 12 bits** (`Native950Divination.LEGACY_BOON_SLOTS`), so its meaning is exactly what a version‑4 reader expects.
* **Appended at the very end of `encode()`, as the version‑5 tail block: one byte.** `0` or `1` — the appended Elder boon flag (`Native950Divination.ELDER_BOON_SLOT` = 12). Any other value is rejected on decode.
* `decode()` accepts versions 1–5; the tail byte is read only when `version >= 5`. A version‑4 payload decodes exactly as before with the Elder slot cleared.
* `Native950Divination.validateBoons` accepts a **12‑ or 13‑element** array and always returns 13, so old in‑memory snapshots and old saves widen without moving ordinals 0‑11.
* `Player.boons` is allocated with 13 slots instead of 12 (one changed literal).

Round‑trip, byte position and the version‑4 back‑compat path are asserted in acceptance §7. No player file was written or migrated.

---

## 3. Local approximations (stated plainly)

| Where | What | Why |
|---|---|---|
| `DivinationHarvest.ordinaryMemoryChance` | `min(92, 62 + (level − tierLevel)/2)` % | The wiki says only "a good but not 100% chance" (Divination#Harvesting). No number has ever been published. Carried over unchanged from the third pass and now documented in the method's javadoc. |
| `DivinationHarvest.ordinaryEnrichedChance` **base** | `3 + (level − tierLevel)/4` % | The wiki publishes the *milestones* (39/59/79/99 → +2/+4/+7/+10, implemented exactly) and the enriched‑wisp +100 %, but only says the base "increases with the player's Divination level". The base curve is this port's own. |
| `DivinationConvert.ENERGY_CONVERSION_RATES`, **Elder row only** | a single value, 2.6 | The other twelve rows are the per‑level tables published on each memory page, verbatim. No Elder memory conversion table has ever been published, so its one row is this port's own, sized between Lustrous (2.8 at level 70) and Brilliant (2.85 at level 80). |
| Weave animation and timing | animation `-1`, delay **2 ticks** | No weave sequence is stored in the cache production params and the wiki publishes no weaving speed. Two ticks is the cadence every other `Native950Production` family uses. |
| Chronicle spawn rate | 1 in 825 per harvest | Carried over from the 910 port. The wiki says only "a small chance". |
| Enriched‑memory XP with crit > 100 % | still ×2, not ×3 | The wiki states enriched memories give double harvest experience; it does not say what a double crit pays. One doubling is applied. |
| Elder Halls access | ungated | Retail requires *Fate of the Gods* and the World Gate; this port has no quest model (audit C3). The 13 Elder wisps spawn unconditionally. |
| Spring +30 s cape bonus | not modelled | Needs a verified Divination cape identity and the Memorial to Guthix "Ethereal Connection" benefit; neither exists in this port. The +15 s‑per‑player accounting **is** implemented but, as the audit's C9 predicted, is only exercised synthetically. |
| Backpack `Offer` rate | the 75 % (May Stormbrewer) column | Retail pays the full rift rate only after *The World Wakes*. With no quest state the un‑quested rate is the honest default. |

### The February 2026 "Early‑Game Rebalance" decision

Per the audit's §2.1 recommendation, **A3 + A4 + A5 were applied together** as one coherent post‑rebalance set. The rev‑950 cache is a 2024 cache and stores none of these values, so it cannot arbitrate. Note that `Template:Divination rift locations` and the `Memory` overview table on the wiki **still show the pre‑rebalance numbers** (1/2/3/4/5 harvest XP and 3/4/5/7/12 conversion XP for pale…sparkling); the per‑wisp and per‑memory pages, and the 16 February 2026 patch notes quoted in the *Spring (Divination)* update history, show the numbers implemented here. Every documented relation still holds under the new set: enhanced = base × 1.25 for all 13 tiers (asserted for every tier in the acceptance and the unit test), enriched = ×2, boon = ×1.1.

---

## 4. Remaining gaps

| Audit | Item | Why it is not done |
|---|---|---|
| B12 | Memory Overflow buff (+1 base energy, +5 % conversion XP, +10 % crit, 10 min) | Needs a timed player‑effect slot that survives a relog; the rift overflow that triggers it **is** implemented, the buff itself is not. Low priority in the audit. |
| B14 | The 800‑memory counter as *shared, rift‑side* state and the 93489/93495 "Enter cache" transform | Option 5 reports the player's own cumulative count instead. The cache it leads to is C1 (out of reach). |
| B15 | May Stormbrewer (18198) `Offer chronicles` dialogue | The same 75 % rate is already reachable through the backpack `Offer` options; only the NPC dialogue is missing. |
| B16 | Cursed‑energy conversion rows (`37941 ×100 → 40…150 energy`) | These recipes live on the *energy* items, which are not members of any weave grid. Offering them alongside the grid rows would force `Native950ProductionMenu` to abandon the native Make‑X grid for a paginated dialogue and lose B2's whole benefit. Needs its own surface. |
| B17 | Divination urns (fill‑on‑harvest and teleport XP) | Crafting owns urn *making*; the fill/teleport hook is a separate subsystem. |
| B18 | Outfits, skillchompas, auras, the vacuum | The 910 implementations are still in `DivinationHarvest` but the native `HarvestJourney` does not consult them; wiring them needs equipment/aura/invention state the native route deliberately does not read yet. |
| B19 | Persisting the chosen conversion mode | `player.getConvertMode()` still defaults each session; the three modes are correctly named and selectable. |
| C1–C10 | Guthixian Cache, Hall of Memories, the Fate of the Gods gate, The Arc wisps, divine locations, prism of dowsing, sign/portent *effects*, pets and cape perks, multi‑player spring sharing beyond the accounting, protean memories | Unchanged from the audit: each needs instancing, unbound UI, quest state or a whole separate subsystem. Signs and portents are **craftable** (they are ordinary weave rows); their activation effects are not claimed. |

### Client‑side note (corrected in verification)

The implementation stage recorded that a viewer already tracking a wisp would keep the wisp model until the NPC left and re‑entered view, because `Native950NpcViewport` writes the definition id only in the *addition* record. That was true of the implementation but not of the engine: `Native950NpcMasks` already carries a fully derived **transform** block (bit 2, in `DERIVED_BLOCKS`), and `Native950EntityMasks.npcMasks` emits it for any non‑added NPC whose `getNextTransformation()` is set and whose target id the 910→947 validity table calls "same" — which every spring id (18173–18195, 13616, 13627) is.

`NPC.setNative950Definition` now sets `nextTransformation` after the new definition validates, so the change goes out to existing viewers on the same tick; `Native950World` clears every NPC's masks at the end of the tick, so it is sent exactly once. Acceptance §4 asserts the queued transformation, the mask flag and a non‑null viewer mask.

---

## 5. Commands and results

All run from Git Bash after `source <project>/temp/skills4/tools.sh`.

```
s4_probe divination <wt>/tools/DivinationPinProbe.java       DivinationPinProbe        # exit 0; 106 rows, 166 items, 25 structs
s4_probe divination <wt>/tools/DivinationColonyTileProbe.java DivinationColonyTileProbe # exit 0; 13 colony placements confirmed
s4_compile divination                                                                   # exit 0, zero errors
s4_run  divination com.rs.tools.modern.Native950CachePreflight                          # PASS
s4_run  divination com.rs.game.player.client.Native950DivinationFourthPassAcceptance     # 11 PASS sections
s4_run  divination com.rs.game.player.client.Native950RunecraftingDivinationAcceptance   # 3 PASS sections
s4_run  divination com.rs.game.player.client.Native950RunecraftingDivinationAcceptance --harvest-pause  # PASS
s4_test divination Native950RunecraftingDivinationTest Native950DivinationBoonsTest Native950DivinationHarvestPauseTest   # OK (15 tests)
bash <project>/temp/skills4/check-eol.sh divination              # 0 rewritten file(s) found
```

### Acceptance output

```
PASS: 13 colony energy rifts (2571 x11, 87306, 66522->89975) admitted with the full five-option retail
      menu; four decorative clickspots and a rune altar refused; conversion runs at every colony
PASS: 106 weave rows across 13 tier grids verified against the cache (level, XP, output count, no tools);
      106 completed with exact consumption and reward, 36 interchangeable materials accepted,
      0 rows too large for one backpack
PASS: weaving each of the 13 energies opens that tier's native Make-X grid (7814-7825 and 3300) with
      every cache row present, and an unlocked boon disappears from its grid
PASS: Boon of elder energy (31325, level 75, 1375 Elder or Lustrous, 16 XP) unlocks in the appended
      slot 12, refuses duplicates and level 74, and boosts elder conversion by exactly 10 percent
PASS: wisps transform into their springs on the first harvest, keep the Harvest option and their tier,
      expire after the retail 60-second life, revert to the wisp, stop the harvester, and enriched
      springs guarantee enriched memories
PASS: per-tier conversion experience matches the post-rebalance memory pages, enhanced is exactly x1.25,
      enriched exactly x2, Memories to Energy stays inside the 1-5 band, and level 75 always harvests
      3 energy
PASS: Elder tier (wisp 13614, spring 13616, energy 31312, memory 31326/31327) harvests and converts at
      level 75 through the Elder Halls rift 66522, and is refused at level 74
PASS: 13 Elder Halls wisps spawn from divination-elder-spawns-950.tsv when region 16994 loads, once
      only, wandering five tiles
PASS: rift Empower/Check power/Progress; 30 regular or 15 enhanced chronicle fragments fill a rift,
      overflow spawns the tier's enriched wisp and loses the excess charge; the published per-level
      chronicle XP table; backpack Offer-1/Offer-All; capture inside 6 seconds yields an enhanced
      fragment and Hunter XP
PASS: skill-progress version 5 appends one tail byte for the Elder boon, round-trips exactly, and still
      reads a version-4 payload with the Elder slot cleared
PASS: all 13 ;;nxt divination tiles are walkable and beside their colony's rift
```

### Unit tests (`tests/modern947`, JUnit 4)

`Native950RunecraftingDivinationTest` (8 tests, rewritten for the new tables: harvest XP per wisp page, conversion XP per memory page and its ×1.25 relation, the three energy bands, the crit milestones and >100 % overflow, the 1–5 energy band across every tier and level, and the appended boon slot), `Native950DivinationBoonsTest` (4 tests, now including the legacy 12‑slot widening), `Native950DivinationHarvestPauseTest` (3 tests, unchanged). **15 tests, OK.**

---

## 6. Shared files touched (all minimal and local)

| File | Change | Lines |
|---|---|---|
| `game/com/rs/game/player/Player.java` | `boons = new boolean[12]` → `[13]` | 1 |
| `game/com/rs/game/player/client/Native950Interactions.java` | rift option range 1–5; three `else if` dispatches; chronicle NPC in `npcSkill` + its approach branch; chronicle `Offer` backpack branch; weave menu title | +15 / −3 |
| `game/com/rs/game/player/client/Native950SkillProgress.java` | version 4 → 5, legacy 12‑bit mask, one‑byte version‑5 tail in `encode`/`decode` | +10 / −6 |
| `game/com/rs/game/player/client/Native950World.java` | one `Native950Divination.populateRegion(regionId)` beside the existing Archaeology/Invention hooks | +1 |
| `game/com/rs/game/player/client/Native950DevelopmentCommands.java` | one `divination` branch, one helper method, one help string | +16 / −1 |
| `npc/com/rs/game/npc/NPC.java` | new `setNative950Definition(int)` — the native equivalent of the legacy‑only `setNPC(int)`, validating the new definition, rolling back on refusal and queueing the confirmed transform mask | +35 |
| `game/com/rs/game/player/Player.java` | `getBoon(index)` is bounds‑checked, so a profile serialised with the old 12‑slot array cannot throw on the appended Elder slot | +1 / −1 |
| `game/com/rs/game/player/LoginManager.java` | the default boon array is 13 slots, matching `Player` | +1 |
| `tests/modern947/Native950SkillProgressTest.java` | the two fixtures that indexed the encoding **from the end** now compute their offsets from the front, so the version‑5 tail (and any later one) cannot move them; the version‑2 migration fixture expects a 13‑slot boon array | +9 / −3 |

Not touched: `resources/native950/runecrafting-divination-assets-950.properties` (shared with Runecrafting), `data/npcs/spawns.json`, `Skills.java`, `Native950Production.java`, `Native950ProductionMenu.java`.

`bash check-eol.sh divination` prints `0 rewritten file(s) found`; two intermediate CRLF regressions (introduced by a `sed -i` and a Python rewrite) were repaired with `fix-eol.sh` in commits `bd724c4` and `3431e0f`.

---

## 7. Verification pass

An adversarial verification pass re‑fetched the wiki independently, re‑derived the cache facts with its own probe and re‑ran everything. What it confirmed and what it changed:

**Confirmed unchanged.** The thirteen colony rift placements and the varbit‑52328 transform model (`2571` 2×2 → `87306`, `66522` 6×6 → `89975`, `87306` direct at the pale colony; slot 800 of the transform array is the Guthixian‑Cache form `93489`/`93495`, and `2572/2573/2574/16535` really do resolve to nameless, optionless scenery); the 106 weave rows, which are exactly the native catalogue's categories 7814–7825 and 3300 in grid order, minus Invention's Divine charge 36390; the three per‑unit charm rows against the wiki's own recipe infoboxes (250/750/1500 energy, 20/30/20 charms, 10 output, 134/154/174 XP); all twelve boons against both the wiki table and the cache params; the whole 99‑row chronicle experience table against `Module:Chronicle fragment` byte for byte, including the wiki's own anomalous level‑22 May Stormbrewer row; every harvest and conversion experience value against the per‑wisp and per‑memory pages; the three energy bands; the crit milestones and the over‑100 % rule; the 60 s + 15 s spring life; and all 213 pins against `dumps/*.txt`.

**Corrected.**

1. **Memory→energy yield.** Restored the level‑indexed table (see §1.2 A6 and §3). The implementation stage's claim that "the wiki publishes no per‑tier table" and that "level is deliberately not an input" was wrong: every memory page carries one.
2. **Enhanced chronicle fragments** pay ×1.5 experience, not ×1 (rift) or ×2 (backpack).
3. **The wisp→spring model now reaches existing viewers** through the engine's confirmed transform mask (see §4).
4. **`Player.getBoon`** is bounds‑checked and `LoginManager`'s default boon array is 13 slots, so the appended Elder ordinal cannot index past a profile that still holds the old 12‑slot array.
5. **`tests/modern947/Native950SkillProgressTest`** — two pre‑existing fixtures indexed the encoding from the end and broke on the version‑5 tail; they now compute their offsets from the front.

**Known divergence left alone.** The wiki's Inferior locator recipe lists nine interchangeable materials; the 2024 cache's struct 42738 holds eight (no Clean guam). The cache is authoritative for this revision, so the reader keeps eight.
