# Runecrafting — fourth-pass implementation report (skill id 20)

Worktree `temp/skills4/wt/runecrafting`, branch `skill/runecrafting`, baseline `c1c2df5`.
Specification: `reports/runecrafting-audit.md` (same worktree). Every section number below (A1…, B1…,
C1…) refers to that audit.

Cache: the read-only 950 flat store at `<project>\cache`.
Wiki source of truth: RS3 `https://runescape.wiki`; the wikitext this pass relied on is cached under
`temp/skills4/wiki/runecrafting/` (117 pages, listed in the audit's §6).

This run resumed an attempt that a usage limit interrupted at commit `cb60fcd`. Everything in §2 up
to and including the persistence block was already committed and is verified here; §3 (Abyss) and the
whole of §5 (tests) are new in this run. Nothing was rewritten from scratch.

---

## 1. Sources

### 1.1 Wiki pages cited per value

| Value implemented | Wiki page |
|---|---|
| Pouch capacities 3/6/9/12/18/70, levels 1/25/50/75/90/105, decay counts 45/29/10 | [Runecrafting pouches](https://runescape.wiki/w/Runecrafting_pouches), [Small](https://runescape.wiki/w/Small_pouch)/[Medium](https://runescape.wiki/w/Medium_pouch)/[Large](https://runescape.wiki/w/Large_pouch)/[Giant](https://runescape.wiki/w/Giant_pouch)/[Massive](https://runescape.wiki/w/Massive_pouch)/[Expansive pouch](https://runescape.wiki/w/Expansive_pouch) |
| Pouches hold one essence type at a time; they decay on filling, not emptying | [Runecrafting pouches](https://runescape.wiki/w/Runecrafting_pouches) |
| Dark mage / Wizard Korvak repair | [Dark mage](https://runescape.wiki/w/Dark_mage), [Wizard Korvak](https://runescape.wiki/w/Wizard_Korvak) |
| Soul runes: 4 essence → 1 charge (10 XP, 6 s); 5 charges → 12 runes at 220 XP per charge; charger cap 100 essence, altar cap 100 charges | [Template:Soul rune crafting](https://runescape.wiki/w/Template:Soul_rune_crafting), [Runecrafting § Crafting soul runes](https://runescape.wiki/w/Runecrafting#Crafting_soul_runes) |
| Master runecrafter robes: 1 % per piece + 1 % set = 5 % | [Master runecrafter robes](https://runescape.wiki/w/Runecrafting#Master_runecrafter_robes) |
| Plain runecrafter robes are cosmetic and grant nothing | [Runecrafter robes](https://runescape.wiki/w/Runecrafter_robes) |
| Ethereal outfits inherit the master-robe bonus rather than adding their own | [Runecrafting § Ethereal outfits](https://runescape.wiki/w/Runecrafting#Ethereal_outfits) |
| Tiara binding: blank tiara + matching talisman at the matching altar, no level requirement, 25 → 55 XP | [Tiara](https://runescape.wiki/w/Tiara), [Runecrafting § Tiaras](https://runescape.wiki/w/Runecrafting#Tiaras) |
| Combination runes: equal pure essence and opposite elemental runes, one talisman consumed, 50 % failure, binding necklace 100 % for 15 batches, never multi-crafted | [Combination runes](https://runescape.wiki/w/Combination_runes), [Binding necklace](https://runescape.wiki/w/Binding_necklace) |
| Alternative keys: omni-talisman, omni-tiara, talisman staves, elemental talisman (used **on** the ruins only), wicked hood | [Omni-talisman](https://runescape.wiki/w/Omni-talisman), [Omni-tiara](https://runescape.wiki/w/Omni-tiara), [Talisman staff](https://runescape.wiki/w/Talisman_staff), [Elemental talisman](https://runescape.wiki/w/Elemental_talisman), [Wicked hood](https://runescape.wiki/w/Wicked_hood) |
| The Abyss needs no talisman for its rifts | [Abyss](https://runescape.wiki/w/Abyss) |
| Ourania: no talisman/level, one rune per essence, no multiples, 1.5× XP | [Ourania Runecrafting Altar](https://runescape.wiki/w/Ourania_Runecrafting_Altar) |
| Time rune: level 100, 15.5 XP, pure essence | [Time rune](https://runescape.wiki/w/Time_rune), [Time altar](https://runescape.wiki/w/Time_altar) |
| Multiple-rune thresholds, including the rows above 99 | [Runecrafting § Crafting multiple runes](https://runescape.wiki/w/Runecrafting#Crafting_multiple_runes) |
| "Craft all the essence in their inventory, pouches…" | [Runecrafting § Crafting runes](https://runescape.wiki/w/Runecrafting#Crafting_runes) |

### 1.2 Cache evidence

Decoded by the committed probes, whose full output is committed alongside them:

| Probe source | Output | What it decoded |
|---|---|---|
| `tools/Native950RunecraftingAuditProbe.java` | `reports/runecrafting-audit-probe.log` (1,172 lines) | current-state inventory of the third-pass surface |
| `tools/Native950RunecraftingGuideProbe.java` | `reports/runecrafting-guide-probe.log` (935 lines) | the 206-row Runecrafting skill guide (`struct` param `2215 == 12`), item params, enums, floor-free arrival grids, 210 ready-to-paste pins |
| `tools/Native950RunecraftingPlacementProbe.java` | `reports/runecrafting-placement-probe.log` (326 lines) | world placements for the higher altars, ruins, portals, soul charger, Ourania, Time and the 15 Abyss inner-ring objects; 113 further pins |
| `tools/Native950RunecraftingPinProbe.java` | `reports/runecrafting-pin-probe.log` (160 lines) | regenerates `resources/native950/runecrafting-fourthpass-950.properties` |

Key cache facts used, with the probe line they came from (audit §1.1–1.5 has the full tables):

* Pouch capacities are the cache guide's own words — structs `2997`/`3000`/`3003`/`3009`/`10225`/`51250`
  read "Holds 3 / 6 / 9 / 12 / 18 / 70 extra essence" at levels 1/25/50/75/90/105.
* Tiara binding XP is **not** hard-coded: `Native950RunecraftingTiaras` reads `2640=12`, `2696=12`,
  `2645` level, `2655=5525` blank tiara, `2656` talisman, `2665/2666=1`, `2697` XP×10 straight off
  each tiara item. All thirteen rows decode; the values run 25.0 (air, `2697=250`) to 55.0
  (soul, `2697=550`). The astral tiara `9106` carries no recipe params and is therefore not bindable,
  which matches the wiki.
* Multiplier rows above 99 exist in this cache: `51242` Air 110→11×, `51311` Armadyl 110→11×,
  `51243` Law 110→2×, `51240` Earth 104→5×, `51241` Fire 105→4×.
* `Skills.LEVEL_CAP[20] == 110` (`game/com/rs/game/player/Skills.java:102`), so this cache is the
  post-2025 "110 Runecrafting" revision: Time rune `58450`, Time altar `132584`, Expansive pouch
  `58451`/`58453`.
* Every altar, ruins, portal, rift and charger tile in the tables below is a decoded placement, not a
  guess; each arrival tile was additionally confirmed floor-free with a non-negative
  `Native950MapAreas.resolvedAreaType` (condensed in `reports/runecrafting-anchors.tsv`).

---

## 2. Changes

### 2.1 Corrected numbers — audit A1, A2, A4, A5, A6, A7, A8, A9, A13

`content/com/rs/game/player/content/RuneCrafting.java`

| # | Was | Now | Evidence |
|---|---|---|---|
| A1 | `POUCH_SIZE = {5,10,15,20}` | `{3,6,9,12}` | guide structs 2997/3000/3003/3009; wiki Runecrafting pouches |
| A2/A13 | `craftSoulRunes`: 4 essence → 1 rune at 220 XP each | 4 essence → 1 charge (10 XP), 5 charges → 12 runes at 220 XP per charge, capped at 100 essence / 100 charges | Template:Soul rune crafting |
| A4 | Runecrafter robes `21484–21487` gave 1 %/piece + 1 % set (multiplicative ≈ 5.10 %) | those four are cosmetic and grant nothing; the bonus moved to master robes `21516–21519` and is **additive** (exactly ×1.05 for the full set) | Runecrafter robes / Master runecrafter robes |
| A5 | `hasEtherealOutfit` multiplied a separate ×1.06 | a worn ethereal outfit is treated as the full master set (×1.05) and never stacks with it | Runecrafting § Ethereal outfits |
| A6 | `tiaraXP` had 11 rows, blood and soul missing | `{5549, 52.5}` and `{5551, 55}` appended | item params `2697` = 525 / 550 |
| A7 | Air multipliers stopped at `99 → 10` | `110 → 11` and `121 → 12` appended | struct 51242; wiki table (121 is boost-only, like mind's 126) |
| A8 | Armadyl stopped at `99 → 10` | `110 → 11` and `121 → 12` appended | struct 51311; wiki table |
| A9 | Mind stopped at `112 → 9` | `126 → 10` appended (wiki-only; above the level cap) | Runecrafting § Crafting multiple runes |
| — | `OBJECTS[11]` (soul tiara altar) was `2478`, the **air** altar | `109429`, the real soul altar | placement probe |
| — | `getRunecraftingXpModifier` multiplied the outfit bonus a second time on top of `Skills.addXp` | returns `1.0` and is documented as a display-only seam; the two legacy call sites that double-counted it were removed | see §6 "Local approximations" |

New cache-derived constants: `SOUL_ESSENCE_PER_CHARGE=4`, `SOUL_CHARGES_PER_CRAFT=5`,
`SOUL_RUNES_PER_CRAFT=12`, `SOUL_CHARGER_ESSENCE_CAP=100`, `SOUL_ALTAR_CHARGE_CAP=100`,
`SOUL_CHARGE_XP=10`, `SOUL_CRAFT_XP_PER_CHARGE=220`, and `getStandardAltarExperience(58450) = 15.5`.

**Deliberately not "fixed"** (the audit confirmed each is already right): every base XP (Air 5 →
Blood 10.5, Astral 8.7), every altar level, every pre-existing multiplier threshold, `LEVEL_REQ =
{1,25,50,75}`, and the "linearly up to a 60 % chance of an extra rune below the next threshold"
behaviour in `getRuneOutput`, which is the documented RS3 mechanic rather than an approximation.

### 2.2 Altars — audit B8, B11

`Native950Runecrafting.Altar` grew from 13 rows to 15:

| Altar | object | rune | level | XP | note |
|---|---:|---:|---:|---:|---|
| TIME | 132584 | 58450 | 100 | 15.5 | pure essence; its published 2× multiplier sits at level 198, above the cap, so it never multiplies |
| OURANIA | 26847 | random | 1 | 1.5× per rune | no talisman, no level gate, exactly one rune per essence |

`definition()` now carries an explicit per-row `cacheName` instead of deriving `"<X> altar"` from the
enum constant: the Ourania altar's cache name is `"Runecrafting altar"`, which the derived form could
never match. Every other admission check is unchanged (type 0..22, pinned SHA, `loaded`, no
`transforms`, `options[2] == "Craft runes"`, pinned sequence 791 / graphic 186 / essence / rune).

`Craft` now draws the backpack **and** the runecrafting pouches in a single transaction, and pouch
essence is only removed after `Native950Skilling.exchange` has committed (`Native950Runecrafting.java`
lines 149–172), so a refused or overflowing output can never destroy pouched essence.

### 2.3 Travel — audit B1, B7, B13

`Native950RunecraftingTravel.Gateway` grew from 6 rows to 13. Every id, type, rotation and tile is a
decoded placement:

| Gateway | ruins (id/type/rot/tile) | inside arrival | portal(s) | outside arrival |
|---|---|---|---|---|
| COSMIC | 2458 / 11 / 1 / 2407,4376 | 2122,4833 | 2471 at 2121,4833 · 2142,4812 · 2142,4854 · 2163,4833 | 2406,4376 |
| CHAOS | 2461 / 10 / 3 / 3059,3590 | 2281,4837 | 2474 at 2282,4837 | 3058,3590 |
| NATURE | 2460 / 11 / 0 / 2868,3018 | 2400,4835 | 2473 at 2400,4834 | 2867,3018 |
| LAW | 2459 / 11 / 2 / 2857,3380 | 2464,4818 | 2472 at 2464,4817 | 2856,3380 |
| DEATH | 2462 / 10 / 1 / 1860,4638 | 2208,4830 | 2475 at 2208,4829 | 1859,4638 |
| BLOOD | 2464 / 10 / 1 / 3560,9780 | 2467,4888 **plane 1** | 2477 at 2468,4888 plane 1 | 3560,9779 |
| SOUL | 109425 / 11 / 3 / 2018,6877 | 1952,6670 | 2476 at 1952,6669 | 2017,6877 |

The blood ruins are a varbit transform pair: base `2464` carries no options of its own and
`configFileId 16261` selects `30529` (Search) or `30530` (Enter). `entryDefinition()` admits the row
only when the transform array is exactly `[30529, 30530, …]`, the varbit is `16261` and both targets
are pinned, then reads the `Enter` option off `30530`. The blood altar and its portal are on plane 1
and the arrival tiles carry that plane.

Entry keys (`hasKey`) now accept: the matching talisman in the backpack · the omni-talisman `13649` ·
the matching tiara or the omni-tiara `13655` worn · the wicked hood `22332` worn **and attuned to
that altar** · the matching talisman staff (`13630–13641`, `40354`) or the omni-staff `13642`
wielded. The elemental talisman `5516` is deliberately **absent** from `hasKey` and present only in
`isEntryItem`: per its wiki page it cannot use the ruins' own left-click `Enter` and must be used
*on* the ruins, and it opens only the four elemental temples.

`;;nxt runecrafting <name>` (`Native950RunecraftingTeleports`, wired through
`Native950DevelopmentCommands`) gives 18 destinations: the thirteen gateways' own verified outside
tiles plus `astral`, `ourania`, `time`, `charger` and `abyss`.

### 2.4 The Abyss — audit B9 (new in this run)

`Native950RunecraftingAbyss` binds the fourteen inner-ring rifts, all decoded at
`reports/runecrafting-placement-probe.log:176–191` (`AREA Abyss inner ring hits=15`):

`7139` Air 3047,4825 · `7140` Mind 3044,4822 · `7137` Water 3051,4833 · `7130` Earth 3031,4825 ·
`7129` Fire 3029,4830 · `7131` Body 3039,4821 · `7132` Cosmic 3028,4837 · `7134` Chaos 3044,4842 ·
`132613` Astral 3031,4841 · `7133` Nature 3035,4842 · `7135` Law 3049,4839 · `7136` Death 3050,4837 ·
`7141` Blood 3027,4834 · `7138` Soul 3050,4829 — all type 4, rotation as decoded, options
`[Exit-through, …]`.

Each rift lands on **the same verified tile its own gateway already uses**, so the Abyss adds no new
arrival coordinate to trust. The astral altar is a walk-in with no mysterious ruins, so its rift uses
the verified approach tile 2156,3863 from `reports/runecrafting-anchors.tsv`. No key of any kind is
checked — the wiki's whole point about the Abyss.

One engine detail worth recording: a rift is a **type-4 wall decoration**, and
`Native950Mining.inReach` is written for ground objects — its adjacency test explicitly excludes the
object's own tile, which is exactly where a wall decoration is used from
(`RouteStrategy.checkWallDecorationInteract` returns true immediately for
`currentX == targetX && currentY == targetY`). Every rift therefore failed `Native950Mining.inReach`
from every tile. `Native950RunecraftingAbyss.inReach` asks the engine's own `RouteFinder` +
`ObjectStrategy` instead, keeping the arrival rule the client's rather than inventing one; the
acceptance asserts both that the new check admits the rift and that the ground-object check does not.

### 2.5 Essence pouches — audit B3, A3, B4, B12

`Native950RunecraftingPouches`, six families:

| Pouch | ids (normal / degraded) | level | capacity | degraded capacity | fills before decay |
|---|---|---:|---:|---:|---:|
| Small | 5509 / 5509 | 1 | 3 | 3 | never decays |
| Medium | 5510 / 5511 | 25 | 6 | 3 | 45 |
| Large | 5512 / 5513 | 50 | 9 | 7 | 29 |
| Giant | 5514 / 5515 | 75 | 12 | 8 | 10 |
| Massive | 24205 / 24204 | 90 | 18 | 18 | not modelled (wiki: 42) |
| Expansive | 58451 | 105 | 70 | 70 | never decays |

Fill counts are the [Runecrafting pouches](https://runescape.wiki/w/Runecrafting_pouches) summary
table's "Uses before decay" column. Degraded capacities are each pouch's own article — [Medium
pouch](https://runescape.wiki/w/Medium_pouch) "will degrade and hold only three essence", [Large
pouch](https://runescape.wiki/w/Large_pouch) "can degrade and only hold 7 … pieces of essence" (the
first of its three published steps, the only one modelled here), [Giant
pouch](https://runescape.wiki/w/Giant_pouch) "will degrade and hold only 8 essence". The massive
pouch's 42 fills are deliberately **not** modelled: its own article describes 756 charges after
which the pouch "will crumble to dust" rather than degrading to a smaller capacity, and the cache's
`24204` is a **stackable** variant (`stack=true`, and it lacks `24205`'s param `6833`) rather than a
clearly degraded form, so degrading into it would be invented behaviour. Recorded as a gap in §5.1.

`Fill`, `Empty`, `Check` and `Configure` are resolved **by cache caption**, not by assuming a slot
order: `menu()` reads `ItemDefinitions.inventoryOptions[cacheOption-1]` and refuses anything it does
not recognise. Pure (`7936`), rune (`1436`) and impure (`55667`) essence are all storable, one type
per pouch at a time; `Configure` cycles the preferred type. Decay happens on filling, replaces the
item with its degraded identity through `Native950Skilling.exchangeSlot`, and leaves over-capacity
essence in the pouch until it is emptied, as it does in game. The Dark mage `2262` (`Repair-pouches`)
and Wizard Korvak `8029` (`Repair-all`) restore both the item identity and the fill counter. The
expansive pouch refuses to share a backpack with any other pouch.

### 2.6 Soul runes — audit B2

`Native950RunecraftingSoul` binds charger `109428` `[Deposit, Charge altar, Check storage]` at
1956,6688 and altar `109429` at 1952,6686, both at level 90.

* `Deposit` moves pure essence from the backpack and pouches into a store capped at 100.
* `Charge altar` is a repeating `Action`: 4 essence → 1 charge, `Skills.addXp(RUNECRAFTING, 10)`,
  10 ticks (6 s) each, altar store capped at 100 charges. It stops on cancellation, controller
  change, combat, movement or a stale object, and the acceptance asserts each of those.
* `Craft runes` on the altar binds whole batches only: 5 charges → 12 soul runes at 220 XP per
  charge. 4 charges buy nothing and are not consumed.
* `Check storage` reports both stores.

### 2.7 Tiara binding — audit B5

`Native950RunecraftingTiaras` reads all thirteen recipes out of the cache (§1.2) and binds a blank
tiara `5525` plus the matching talisman used on the matching altar, consuming both atomically through
`Native950Skilling.exchange` and awarding `2697/10` XP.

The soul tiara needed one extra step: the soul altar `109429` is not an ordinary `Altar` row (soul
runes come from charges, not essence), so `forObject()` resolves it separately and
`Native950Runecrafting.isAltarItem`/`itemOnAltar` consult the object-based check before the
`Altar`-based one. Without that, twelve of the thirteen tiaras were bindable and the soul tiara was
not.

### 2.8 Combination runes — audit B6

`Native950RunecraftingCombination`, six recipes, XP per altar (low-level altar / high-level altar):

| Rune | id | level | elements | XP low / high |
|---|---:|---:|---|---|
| Mist | 4695 | 6 | air + water | 8.0 / 8.5 |
| Dust | 4696 | 10 | air + earth | 8.3 / 9.0 |
| Mud | 4698 | 13 | water + earth | 9.3 / 9.5 |
| Smoke | 4697 | 15 | air + fire | 8.5 / 9.5 |
| Steam | 4694 | 19 | water + fire | 9.3 / 10.0 |
| Lava | 4699 | 23 | earth + fire | 10.0 / 10.5 |

Equal pure essence and opposite elemental runes are consumed one-for-one, one matching talisman is
consumed per batch, each rune has an independent 50 % chance to survive (failed runes vanish but the
inputs are still spent and no XP is paid for them), and the multiple-rune table is never applied. A
worn binding necklace `5521` forces 100 % for exactly 15 batches.

### 2.9 Wicked hood — audit B7

`Native950RunecraftingHood` implements only the hood's talisman role. Air and mind are attuned from
the start; every other altar needs its talisman or tiara fed to the hood (consumed), and the
omni-talisman/omni-tiara attune all thirteen at once while the elemental talisman attunes the four
elemental temples. State is one bit per gateway. The `Use item on item` route is hooked in
`Native950Interactions.itemOnItem`.

### 2.10 Router hooks (shared files, minimal and local)

`game/com/rs/game/player/client/Native950Interactions.java` — five small edits, no reformatting:

| Location | Edit |
|---|---|
| `processSkillApproach` | `Native950Runecrafting.start(player,object,pendingSkillOption)` now forwards the option (the charger needs 1/2/3) and calls `observeInventory()` |
| `npcSkill` / `processNpcSkillApproach` | one `||` and one `if` for `Native950RunecraftingPouches.isRepairer` / `.repair` |
| `itemOnItem` | one `if` for `Native950RunecraftingHood.isFeed` / `.feed` |
| `itemOnObjectMode` | `(itemId==1436||itemId==7936)&&…definition(object)!=null` replaced by `Native950Runecrafting.isAltarItem(object,itemId)` so talismans, blank tiaras and elemental runes reach mode 3 |
| `backpack` | one `if` for `Native950RunecraftingPouches.handles/menu`, placed immediately **before** the `usesOrdinaryOperations` rejection (the pouch ids sit in `Native950InventoryMenu.SPECIAL_IDS` and were rejected there) |

`game/com/rs/game/player/client/Native950DevelopmentCommands.java` — one dispatch line, one help
string and one new private `runecrafting(...)` method.

`com/rs/tools/modern/Native950CachePreflight.java` — **unchanged**; it already called
`Native950Runecrafting.verifyCacheBindings()`, which now fans out to all seven new verifiers.

### 2.11 Pins

New file `resources/native950/runecrafting-fourthpass-950.properties`, **207 SHA-256 pins**: 90 item,
69 object, 42 struct, 4 npc, 1 sequence, 1 graphic. Generated by
`tools/Native950RunecraftingPinProbe.java` (index/shift: object 16/8, item 19/8, npc 18/7,
sequence 20/7, graphic 21/8, struct 22/5; six pins were cross-checked against the existing shared
file and all six matched).

The third-pass `resources/native950/runecrafting-divination-assets-950.properties` is shared with
Divination and was **not** edited. `Native950RunecraftingAssets` is an independent verifier; the two
are consulted through `Native950Runecrafting.verifiedObject/verifiedNpc/verifiedItem`, so either file
may vouch for an identity and both must pass at startup.

`Native950Runecrafting.verifyCacheBindings()` now verifies both pin files in full and then asserts,
per subsystem: every altar row still resolves to itself, every gateway's ruins and every portal still
carry `Enter`, every gateway key item is pinned, every Abyss rift still carries `Exit-through`, every
pouch id still has its expected cache name, all thirteen tiara recipes still decode with level 1 and
25 ≤ XP ≤ 55, the combination table is still symmetric, the soul charger still carries its three
options, and every Ourania rune is pinned.

---

## 3. Persistence

One block was added at the **end** of `Native950SkillProgress.encode()`/`decode()`, guarded by
`version >= 5`. Versions 1–4 still decode and default the block. `MAX_BYTES` is unchanged.

`RUNECRAFTING_BLOCK_BYTES = 109`, laid out as:

| Bytes | Field |
|---:|---|
| 4 | `int` magic `0x52433935` (`'RC95'`) |
| 1 | `byte` layout version, currently 1 |
| 1 | `byte` pouch field count, currently 24 |
| 96 | 24 × `int`: `{storedItemId, storedCount, usesLeft, preferredEssence}` per pouch family, in `Pouch` ordinal order |
| 2 | `short` soul charger essence (0..100) |
| 2 | `short` soul altar charges (0..100) |
| 1 | `byte` binding-necklace charges (0..15) |
| 2 | `short` wicked-hood attunement bits (13 bits, air+mind always set) |

The magic keeps the block self-delimiting so the merge step can place other branches' version-5 bytes
ahead of it; `decode` throws `IOException("Misplaced Runecrafting progress block.")` if it is not
found where expected.

Validation is bounded and happens in the constructor, so an impossible save is rejected rather than
loaded: a pouch count above its family's capacity, a stored item that is not one of the three essence
types, a `usesLeft` above the family's fill count, a soul store above 100, necklace charges outside
0..15 and hood bits outside the gateway mask are all refused.
`capture(p)`/`restore(p)` were extended with matching calls.

No real player file was read, written or migrated.

---

## 4. Commands and results

```
source <project>/temp/skills4/tools.sh

s4_compile runecrafting
  -> exit 0, zero errors, zero warnings

s4_run runecrafting com.rs.tools.modern.Native950CachePreflight
  -> exit 0
  PASS 950 cache preflight: ... Runecrafting, Divination, Thieving, Hunter, Crafting, Summoning
  Smithing, Slayer masters and three Agility courses

s4_run runecrafting com.rs.game.player.client.Native950RunecraftingDivinationAcceptance
  -> exit 0
  PASS: 11 paired 950 boon recipes, 23 cache energy alternatives, ...
  PASS: stopped altar/harvest/conversion callbacks, controller replacement and combat ...
  PASS: 15 ordinary rune altars (incl. Time and Ourania); 13 actual-map altar entrances/exits;
        the 14 keyless Abyss rifts; every talisman/tiara/staff/omni/wicked-hood/elemental key;
        13 cache-read tiara bindings; 6 pouch families with capacity, one-type storage,
        degradation and repair; the soul charger and altar; 6 combination runes with the binding
        necklace; the level 99-126 multiplier boundaries; the version-5 save block; 12 Divination
        tiers; all 3 conversion modes; original action/XP; fullbag, overflow, controller,
        approach, stale target and movement cancellation checks

s4_test runecrafting Native950RunecraftingDivinationTest
  -> OK (13 tests)

# s4_test hard-codes the package com.rs.game.player.client, so the other two classes
# (packages modern947 and com.rs.game) are compiled and run directly:
javac -d out/runecrafting-tests tests/modern947/{Native950SkillProgressTest,
      Native950RunecraftingBlankRegionTest,Native950RunecraftingDivinationTest}.java
java  org.junit.runner.JUnitCore modern947.Native950SkillProgressTest
      com.rs.game.Native950RunecraftingBlankRegionTest
      com.rs.game.player.client.Native950RunecraftingDivinationTest
  -> OK (29 tests)

bash <project>/temp/skills4/check-eol.sh runecrafting
  -> 0 normalised file(s) found (run before every commit)
```

Runecrafting owns **none** of the seven known-stale baseline acceptance programs
(`temp/skills4/baseline-acceptance-batch.json`), so no tool-less assertion needed repairing. Its own
acceptance program and both unit-test classes passed unmodified at `c1c2df5`, so every result above
is a clean pass rather than a repaired one.

### 4.1 Acceptance coverage added

`Native950RunecraftingDivinationAcceptance` keeps every pre-existing assertion and adds eight checks:

1. `checkAbyss` — all 14 rifts admitted, reachable, keyless, landing on the gateway arrival, and the
   ground-object reach explicitly *not* admitting a wall decoration.
2. `checkKeys` — for all 13 gateways: no key refused; talisman, omni-talisman, tiara, omni-tiara,
   staff and omni-staff accepted; wicked hood refused until fed and accepted afterwards (air and
   mind attuned from the start and charging nothing); elemental talisman accepted on the four
   elemental ruins and refused on cosmic, and refused through the ruins' own `Enter`; a real
   elemental-talisman and omni-talisman round trip with the talisman not consumed.
3. `checkTiaras` — all 13 rows: both ingredients required, exchanged atomically, exact XP from the
   cache param, wrong-element talisman refused without consuming anything.
4. `checkPouches` — all 6 families: cache captions resolved, level gate, exact capacity, a full
   pouch taking neither essence nor a fill, `Check`, `Empty` returning the stored type and total,
   a second essence type refused, `Configure` changing the preference and being honoured, exact
   degradation after 45/29/10 fills, degraded capacity, repair restoring identity and counter, the
   expansive/other-pouch conflict, both repairer NPCs' options, and an altar craft drawing pouch
   essence for exact output and XP.
5. `checkSoul` — identity and options, level gate on both objects, deposit capping at 100, a full
   charger refusing more, 10 charges costing exactly 40 essence and paying exactly 100 base XP,
   a craft consuming 10 charges for 24 runes and 2,200 base XP, a partial batch refused without
   consuming charges, and cancellation / controller-change / stale-object safety on the repeating
   charge action.
6. `checkCombination` — all 6 recipes at **both** of their altars: level gate, refusal consuming
   nothing, binding necklace binding every rune with exact XP and one charge per batch, talisman
   required, unassisted batches consuming every input and paying XP only for surviving runes, never
   multi-crafted, the necklace lasting exactly 15 batches, and a spent necklace failing again.
7. `checkMultipliers` — the level 99/104/105/110/126 boundaries, Time and Ourania output shapes,
   every altar's base XP against `getStandardAltarExperience`, the pouch and soul constants, the 18
   dev-teleport destinations, and the outfit table (bare 1.00, cosmetic robes 1.00, one master piece
   1.01, full master set 1.05, ethereal outfit 1.05).
8. `checkSavedState` — a version-5 round trip, restore of all four slices, and every bounded-validation
   refusal.

XP assertions are exact. They are made against a `scaled(base)` helper that measures what
`Skills.addXp` actually credits for a given base award, because the account XP rate and the level
curve are applied inside `Skills` and are not this skill's to change.

One fixture change was necessary and is worth flagging for the merge: the live catalog resolves
equipment capability from `Native950EquipmentTypes` (via `Native950ItemCatalog.withLegacyDrops`),
but this acceptance builds its catalog by hand from skill entries, where `equipSlot` is always `-1`.
`Native950Containers.validateState` then refuses **any** state in which a tiara, talisman staff,
wicked hood, binding necklace or runecrafter robe is worn. The fixture now applies the same
resolution (`wearable(...)`), which is why worn keys can be tested at all. The shipped code was never
affected — `Native950EquipmentTypes.resolve` returns the correct slot for all of them (hat 0,
amulet 2, weapon 3, chest 4, legs 7, hands 9, feet 10), verified by probe.

### 4.2 Unit tests added

`tests/modern947/Native950RunecraftingDivinationTest.java` keeps its four existing cases (one
assertion updated: 13 altars → 15) and adds nine pure-logic cases: multiplier thresholds across the
100–126 band, the pouch table and snapshot validation, soul-charge arithmetic and its bounds, the
combination table's symmetry and per-altar XP, the gateway table (13 rows, unique keys, exactly four
elemental, only blood transformed, cosmic's four portals, blood arriving on plane 1, and the dev
teleports), the Abyss rift table, wicked-hood attunement bits, Ourania's one-rune-per-essence
invariant and 1.5× XP, and a version-5 save round trip including the documented defaults and the
109-byte block size. None of them touch the cache, so they run without it.

---

## 5. Remaining gaps and local approximations

### 5.1 Local approximations — stated plainly

| Where | Approximation | Why |
|---|---|---|
| `Native950RunecraftingOurania` rune weights | The wiki publishes **no** rune-selection formula. The only published distribution is the "Expected output per synapse" sample (81 abyssal runic synapses at level 110 with Ardougne cloak 2), used here as a fixed weight table at every level. The real altar shifts towards higher-level runes as the player's level rises; that shift is not published. | audit C4 |
| `Native950RunecraftingOurania` XP | 1.5× is used. The wiki contradicts itself: the altar-location table still prints a 2× column while the Ourania page's own update history records "Changed the Ourania altar XP balancing from 2x XP to 1.5x XP". The cache carries no Ourania XP value, so the more recent statement was taken. | audit A14 / C3 |
| `Native950RunecraftingOurania` soul value | Soul runes are normally paid per charge (220), not per essence; the per-essence value used in the Ourania table is 11, the wiki's footnoted per-essence soul rate and the base implied by the old 2× column (22 = 2 × 11). | — |
| `Native950RunecraftingSoul.craft` | Retail lets an individual charge fail to bind (no runes, full XP). The failure rate is not published and the wiki's own totals (100 charges → 240 runes, 22,000 XP) assume every charge binds, so this port binds every charge. | — |
| `Native950RunecraftingCombination.spendCharge` | "One charge is used per batch … tracked by player instead of by item." This port cannot destroy a worn item from inside a skill action, so a spent necklace stays equipped but inert (with a chat message) instead of crumbling. | — |
| `RuneCrafting.runecrafterSuit` ethereal branch | An elite ethereal outfit "inherits the highest Runecrafting experience boost provided by the master runecrafter robes, based on the greatest number of pieces previously worn". This port has no record of previously-worn pieces, so a complete worn ethereal outfit is treated as the full master set. The two never stack. | audit C11 |
| A4 cache/wiki disagreement | Both the cosmetic (`21484–21487`) and the master (`21516–21519`) sets carry `749=20, 750=50`, so the cache cannot distinguish them. The wiki split (master = bonus, plain = cosmetic) was used. **Both values are recorded here as the pass rules require.** | audit C11 |
| A12 cache/wiki disagreement | Every talisman staff carries a full `2697` XP recipe (250…550) in the cache; the wiki says binding a staff gives **no** Runecrafting XP. Staff binding is not implemented either way, so nothing was chosen. **Both values recorded.** | audit A12 |
| Wizard Korvak repair fee | Korvak's repair fee is not charged; repairs are free from both NPCs. | — |
| Massive pouch decay | The summary table's "42 uses before decay" is not modelled; the massive pouch never decays here. Its own article describes 756 charges after which it crumbles to dust rather than degrading, and the cache's `24204` is a stackable variant, not a clearly degraded form. | verify pass |
| Large pouch degrade steps | Retail degrades the large pouch 9 → 7 → 5 → 3 over three durability bands; only the first step (9 → 7 after 29 fills) is modelled. | verify pass |

### 5.2 Not implemented, with the concrete blocker

| Audit item | Status | Blocker |
|---|---|---|
| B9 (part) — Mage of Zamorak teleport and the Abyss **outer ring** | deferred | The six outer-ring obstacle definitions exist (`7154` Passage, `7158` Rock, `7161` Tendrils, `7164` Gap, `7165` Boil, `7168` Eyes) and are pinned, but **no world instance of any of them exists anywhere on the map** — confirmed by the verify pass's whole-map sweep of all 10,332 regions that have a map-objects group (every id in `7154…7170` is unplaced; only the unnamed `7155`/`7157` scenery is placed inside the ring). No inbound leg can be bound from cache evidence without inventing tiles, so the inner ring is reached with `;;nxt runecrafting abyss` and the rifts are exercised from there. |
| B14 / C1 — necromantic runes (spirit, bone, flesh, miasma) | deferred — **blocker restated by the verify pass** | The implement pass reported these altars as unplaced; that was wrong, and only because its sweep was centred on the wrong tiles (`AREA Necromantic temple` 1220,1780 r=60). The whole-map sweep finds all four **placed** in region 5150 on **plane 1**: `127380` Spirit 1313,1969 (type 10 rot 0), `127381` Bone 1294,1957 (rot 3), `127382` Flesh 1315,1934 (rot 0), `127383` Miasma 1325,1950 (rot 1). The real blockers are the ones after placement: `Native950Runecrafting.Craft` only draws rune (`1436`) and pure (`7936`) essence, so it cannot spend **impure essence** (`55667`); nothing in the engine produces impure essence; the Necromantic Rune Temple is entered through the dark portal in the Haunt on the Hill, whose placement and the Rune Mythos quest state are unbound; and the four rune items, levels, XP and per-rune multiplier rows are not pinned in `runecrafting-fourthpass-950.properties`. This is missing content with a known route, not an unreachable system. |
| B11 (part) / C2 — Time **ruins** entrance | deferred | The Time altar `132584` (3614,4905) and its exit portal `132582` (3615,4878) are placed and implemented; the inbound ruins `132565 [Interact]` / `132566 [Enter]` have **no placement anywhere on the map** — confirmed by the verify pass's whole-map sweep. The altar is reachable with `;;nxt runecrafting time`. |
| B16 / C6 — imbuing / ascending eternal weapons | deferred (system) | Needs the unbound per-weapon progress interface; `resources/native950/ui-bindings-950.json` carries no binding and no component evidence was found. |
| B15 / C5 — Runespan | deferred (system) | Requires binding the 910 `RunespanController`, its island map, node respawn scheduling and the point shop to the native router. A subsystem, not a skill row. |
| B18 / C7 — savvy runecrafting relic, anima stones, apoterrasaur perk, powerburst of sorcery | deferred (system) | External subsystems (Archaeology relics, Farm totems, Invention powerbursts) this skill does not own. |
| C8 — Great Orb Project, Runecrafting Guild minigame, wicked-hood **teleport** charges | deferred | Minigame plus the unbound `Configure` interface (item `22332` param `6712`). Only the hood's entry-key role is implemented. |
| C9 — Runecrafting gloves | deferred | Needs the Fist of Guthix reward shop, which does not exist on the 950 path. |
| C10 — quest gates (Lunar Diplomacy, Mourning's End II, Legacy of Seergaze, 'Phite Club, Lost City, Rune Mythos, Enter the Abyss) | deliberately not enforced | There is no quest-state system on the native path. Every altar the wiki gates behind a quest is open here; the gates are recorded in the audit's guide table (§1.1) rather than enforced. |
| B17 — the master-robe XP bonus on the native craft path | deferred (low) | For a native 950 player `Skills.addXp` returns early through `commitExperience(skill, applyExperienceRate(skill, exp), true)` and deliberately skips every content multiplier, including `RuneCrafting.runecrafterSuit`. Applying it inside `Native950Runecrafting.Craft` would make Runecrafting the only skill of the 29 whose outfit works, and the correct fix is in `Skills.addXp`, which the pass brief forbids changing. The corrected additive table is in place and unit-tested, ready for whoever owns that decision. The XP actually paid is therefore the base wiki/cache value, exactly as the brief requires. |

### 5.3 Known limitation worth a second pair of eyes at merge time

`Native950RunecraftingPouches`, `…Soul`, `…Combination` and `…Hood` keep their live state in
`player.getTemporaryAttributtes()`, the same mechanism the third-pass skills use, and persist it
through the version-5 block described in §3. Two branches appending a version-5 block will both
write a magic-prefixed section; the Runecrafting block is written last and reads itself by magic, so
the merge should keep it last or make every version-5 section magic-prefixed.

---

## 6. Files

New, owned by this skill:

```
game/com/rs/game/player/client/Native950RunecraftingAbyss.java
game/com/rs/game/player/client/Native950RunecraftingAssets.java
game/com/rs/game/player/client/Native950RunecraftingCombination.java
game/com/rs/game/player/client/Native950RunecraftingHood.java
game/com/rs/game/player/client/Native950RunecraftingOurania.java
game/com/rs/game/player/client/Native950RunecraftingPouches.java
game/com/rs/game/player/client/Native950RunecraftingSoul.java
game/com/rs/game/player/client/Native950RunecraftingTeleports.java
game/com/rs/game/player/client/Native950RunecraftingTiaras.java
resources/native950/runecrafting-fourthpass-950.properties
tools/Native950Runecrafting{Audit,Guide,Placement,Pin}Probe.java
reports/runecrafting-audit.md, runecrafting.md, runecrafting-anchors.tsv,
        runecrafting-{audit,guide,pin,placement}-probe.log
```

Modified:

```
game/com/rs/game/player/client/Native950Runecrafting.java                     (owned)
game/com/rs/game/player/client/Native950RunecraftingTravel.java               (owned)
game/com/rs/game/player/client/Native950RunecraftingDivinationAcceptance.java (owned)
tests/modern947/Native950RunecraftingDivinationTest.java                      (owned)
content/com/rs/game/player/content/RuneCrafting.java                          (shared, Runecrafting-only)
game/com/rs/game/player/client/Native950Interactions.java                     (SHARED - 5 local edits)
game/com/rs/game/player/client/Native950DevelopmentCommands.java              (SHARED - 1 dispatch line, 1 help string, 1 method)
game/com/rs/game/player/client/Native950SkillProgress.java                    (SHARED - version-5 block, see §3)
tests/modern947/Native950SkillProgressTest.java                              (SHARED - 2 tail offsets measured past the new block)
.gitignore                                                                    (probe output directories)
```

No file's line endings were changed: `check-eol.sh runecrafting` reports
`0 normalised file(s) found` and was run before every commit.

---

## 7. Verify pass

An adversarial verify pass re-fetched the wiki, re-decoded the cache and re-ran everything. Its
independent evidence and the five changes it committed:

**Independent whole-map placement sweep.** The implement pass reasoned about placement from nine
radius-limited area sweeps. The verify pass instead walked **every** region that has a map-objects
group in index 5 (10,332 of 65,535) and scanned all of them for the ids in question. Results:

* `7154…7170` (Abyss outer ring: Passage, Blockage, Rock, Broken rock, Tendrils, Chopped tendrils,
  Gap, Boil, Eyes) — **unplaced everywhere**. The deferral in §5.2 is confirmed.
* `132565` / `132566` Time ruins — **unplaced everywhere**. The deferral is confirmed.
* `127380…127383` necromantic altars — **placed** in region 5150 on plane 1. §5.2 corrected.
* Every altar, ruins, portal, rift, charger and Ourania tile this branch implements matched the
  sweep exactly, including the blood altar on plane 1 and the 14 inner-ring rifts.

**Changes made by the verify pass**

| # | Change | Why |
|---|---|---|
| V1 | `Pouch.MEDIUM` degraded capacity 5 → **3**, `Pouch.GIANT` 9 → **8** | The −1/−2/−3 ladder was a silent approximation: the wiki gives medium → 3, large → 7, giant → 8. Unit test row updated to `{3,3,7,8,18,70}`. |
| V2 | `AIR_RUNE_MULTIPLIERS` and `ARMADYL_RUNE_MULTIPLIERS` gained `121 → 12` | Both rows are in the wiki's multiplier table with the same "boost-only" footnote as the mind `126 → 10` row this branch already implements, and 121 is reachable from the level-110 cap with an extreme runecrafting potion (+17). New unit assertions cover both. |
| V3 | `Native950RunecraftingSoul.craft` now requires `isAltar(object)` and `Native950Mining.current(object)` | It was the only Runecrafting route that re-validated neither the cache definition nor world presence (the ruins, tiara and combination routes all do). Reach stays with the router, which owns it for one-shot object options. |
| V4 | New acceptance assertion "Removed soul altar still bound its charges" | Exercises V3. |
| V5 | §2.5, §5.1 and §5.2 of this report corrected | The necromantic-altar placement claim was wrong; the massive-pouch 42-fill decay and the large pouch's second and third degrade steps were unstated approximations. |

**Re-verified, unchanged:** all 15 altar levels and base XP (air 1/5 … blood 77/10.5, soul 90/220,
time 100/15.5) against each rune's `Infobox Recipe`; every multiplier threshold against the wiki
table and its `levelreq_k = (k-1)(n²+10)` formula; all 13 tiara XP rows (25…55, no level
requirement); all 6 combination rune levels and both XP columns; the soul arithmetic (4 essence → 1
charge, 10 XP, 6 s; 5 charges → 12 runes at 220/charge; caps 100/100); pouch levels, capacities and
fill counts; the master-robe 1 %-per-piece + 1 % set = 5 % additive rule; Ourania 1.5× and its
per-synapse weights. Every id the branch uses was confirmed present in `dumps/*.txt` under the name
the code assumes (including `5511`/`5513`/`5515` keeping their family names, which
`verifyCacheBindings` relies on).

**B17 (master-robe XP on the native path) — the deferral is sound.** `Skills.addXp` returns at
`Skills.java:495-500` for `player.isNative950()` through
`commitExperience(skill, applyExperienceRate(skill, exp), true)`, which skips *every* content
multiplier — Divination's suit, Thieving's outfit, Cooking's chef's suit and Fletching's bonus as
well as `RuneCrafting.runecrafterSuit`. Applying the bonus inside `Native950Runecrafting.Craft`
would mean passing `base × 1.05` to `addXp`, which the pass brief forbids ("Base XP passed to
`addXp` must equal the wiki/cache base XP"), and would make Runecrafting the only outfit of the 29
that works. The corrected additive table is in place and unit-tested for whoever owns `Skills.java`.

**Shared-file reordering (`Native950Interactions.backpack`) — safe.** The new pouch branch is
guarded solely by `Native950RunecraftingPouches.handles(itemId)`, which is true for exactly ten ids
(`5509`–`5515`, `24204`, `24205`, `58451`), all named `* pouch` in `dumps/items.txt`. For every
other item the branch is a no-op and control reaches `usesOrdinaryOperations` exactly as before.
Nine of the ten were already rejected there (they are in `Native950InventoryMenu.SPECIAL_IDS`); the
tenth, `24204`, previously fell through to the Light / toolbelt / Divination / Familiars /
Dungeoneering chain, none of which claims it. The equip branch still runs first, so wear behaviour
is untouched.

**Version-5 save block — bounds and back-compat verified.** `decode` accepts `1..5`; the version-5
body is read only under `version>=5`, the magic is checked, the layout byte is checked, the field
count must equal `defaults().length` (24) before any array is sized from it, and each field is read
with an unsigned width that cannot exceed its validator's range (`readUnsignedShort` ≤ 65535 into a
0–100 check, `readUnsignedByte` into 0–15, hood bits masked against the 13-bit gateway mask).
`Native950SkillProgressTest` still passes with its version-1…4 migration fixtures and its two
tail-offset assertions.

**Commands re-run by the verify pass**

```
s4_compile runecrafting                                                    -> exit 0, no errors
s4_run  runecrafting com.rs.tools.modern.Native950CachePreflight           -> exit 0, PASS
s4_run  runecrafting ...Native950RunecraftingDivinationAcceptance          -> exit 0, 3 PASS lines
s4_test runecrafting Native950RunecraftingDivinationTest                   -> OK (13 tests)
javac+JUnitCore modern947.Native950SkillProgressTest
                com.rs.game.Native950RunecraftingBlankRegionTest           -> OK (16 tests)
bash temp/skills4/check-eol.sh runecrafting                                -> 0 rewritten file(s)
```

A wider regression batch over the classes that exercise the shared files this branch edits
(`Native950SaveStoreTest`, `Native950InventoryMenuTest`, `Native950ActionRouterTest`,
`Native950DevelopmentCommandsTest`, `Native950DevelopmentCommandWireTest`, `Native950ItemOnItemTest`,
`Native950BindingsTest`, `Native950IdValidityTest`, `Native950ClassScanTest`, plus the three above)
ran **131 tests with one failure**: `Native950ClassScanTest.getClassesLoadsEveryScannedNameOnce`,
"duplicate class from the directory and jar passes: com.rs.game.npc.combat.impl.AbbysalTitanCombat".
That is a harness artefact, not a branch regression: `s4_*` puts the freshly compiled
`temp/skills4/out/<skill>` **and** the prebuilt `Valthyron952/build/classes/java/main` on the same
classpath, so `Utils.getClasses` sees every `npc/` class twice in any worktree. This branch changes
no file under `npc/`.
