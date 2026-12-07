# Runecrafting — fourth-pass audit (skill id 20)

Worktree `temp/skills4/wt/runecrafting`, branch `skill/runecrafting`, baseline `c1c2df5`.
Cache: read-only 950 flat store at `<project>\cache`.
Wiki source of truth: RS3 `https://runescape.wiki`, wikitext cached under `temp/skills4/wiki/runecrafting/`.

Probe sources (committed): `tools/Native950RunecraftingAuditProbe.java`,
`tools/Native950RunecraftingGuideProbe.java`, `tools/Native950RunecraftingPlacementProbe.java`.
Probe output (committed): `reports/runecrafting-audit-probe.log`, `reports/runecrafting-guide-probe.log`,
`reports/runecrafting-placement-probe.log`.

Commands used:

```
source <project>/temp/skills4/tools.sh
s4_probe runecrafting <worktree>/tools/Native950RunecraftingGuideProbe.java     Native950RunecraftingGuideProbe      # exit 0, 935 lines
s4_probe runecrafting <worktree>/tools/Native950RunecraftingPlacementProbe.java Native950RunecraftingPlacementProbe  # exit 0, 326 lines
s4_wiki  runecrafting "<Page>"
```

Note on revision: the 950 cache is **post-2025 "110 Runecrafting" update** — it contains the Time
rune (58450), Time altar (132584), Expansive pouch (58451/58453), eternal-weapon imbuing unlocks at
levels 101–107 and the `2 Law runes per essence @110` guide row. `Skills.LEVEL_CAP[20] == 110`
(`game/com/rs/game/player/Skills.java:102`), so levels 100–110 are in scope for this skill.

---

## 0. Exhaustive inventory of the current implementation

### 0.1 Native 950 surface (what a 950 player can actually reach)

| File | Responsibility |
|---|---|
| `game/com/rs/game/player/client/Native950Runecrafting.java` (80 lines) | `Altar` enum (13 rows), `definition`, `isAltar`, `handles`, `start`, `Craft` action, `verifyCacheBindings`, `itemEntry`/`itemEntries` |
| `game/com/rs/game/player/client/Native950RunecraftingTravel.java` (38 lines) | `Gateway` enum (6 rows), `gateway`, `handles`, `enter`, `itemEntries`, `verifyCacheBindings` |
| `game/com/rs/game/player/client/Native950RunecraftingDivinationAssets.java` (29 lines) | SHA-256 pin verifier shared with Divination |
| `resources/native950/runecrafting-divination-assets-950.properties` (172 pins) | 75 item, 46 npc, 26 object, 11 struct, 9 sequence, 5 graphic pins (most of them Divination's) |
| `game/com/rs/game/player/client/Native950RunecraftingDivinationAcceptance.java` (178 lines) | Acceptance program: 13 altars, 6 gateway round trips, Divination |
| `tests/modern947/Native950RunecraftingDivinationTest.java` | 4 asserts on altar count / air output / xp / pureOnly |
| `tests/modern947/Native950RunecraftingBlankRegionTest.java` | 5 asserts on blank-region loading for the altar scenes |

Router hooks (`game/com/rs/game/player/client/Native950Interactions.java`):
* line 785 — `Native950Runecrafting.handles(object,option)` admits the approach
* lines 857–858 — `Native950Runecrafting.start(player,object)` on arrival
* line 1408 — `itemOnObjectMode` returns mode `3` for essence `1436`/`7936` on an admitted altar
* line 1444 — mode `3` → `Native950Runecrafting.start`
* `com/rs/tools/modern/Native950CachePreflight.java:42` — calls `verifyCacheBindings()`

### 0.2 Altars supported today (`Native950Runecrafting.Altar`)

All 13 rows delegate level/XP/multiplier policy to `content/com/rs/game/player/content/RuneCrafting.java`.

| Altar | object | rune | level | essence | base XP/essence | multiplier thresholds in code |
|---|---:|---:|---:|---|---:|---|
| AIR | 2478 | 556 | 1 | rune+pure | 5 | 11→2 22→3 33→4 44→5 55→6 66→7 77→8 88→9 99→10 |
| MIND | 2479 | 558 | 1 | rune+pure | 5.5 | 14,28,42,56,70,84,98,112 → 2..9 |
| WATER | 2480 | 555 | 5 | rune+pure | 6 | 19,38,57,76,95,114 → 2..7 |
| EARTH | 2481 | 557 | 9 | rune+pure | 6.5 | 26,52,78,104 → 2..5 |
| FIRE | 2482 | 554 | 14 | rune+pure | 7 | 35,70,105 → 2..4 |
| BODY | 2483 | 559 | 20 | rune+pure | 7.5 | 46,92 → 2,3 |
| COSMIC | 2484 | 564 | 27 | pure only | 8 | 59,118 → 2,3 |
| CHAOS | 2487 | 562 | 35 | pure only | 8.5 | 74 → 2 |
| ASTRAL | 17010 | 9075 | 40 | pure only | 8.7 | 82 → 2 |
| NATURE | 2486 | 561 | 44 | pure only | 9 | 91 → 2 |
| LAW | 2485 | 563 | 54 | pure only | 9.5 | 110 → 2 |
| DEATH | 2488 | 560 | 65 | pure only | 10 | 131 → 2 |
| BLOOD | 30624 | 565 | 77 | pure only | 10.5 | 154 → 2 |

Mechanics in `Native950Runecrafting.Craft`:
* one-shot: consumes **all** eligible backpack essence in one `Native950Skilling.exchange`, then `completed=true`
* refuses when `pure+normal <= 0` or `> 28`
* `xp = base * essenceUsed` via `Skills.addXp` (no outfit modifier on this path)
* animation 791, graphics 186, delay `Native950Mining.animationDelay(791)` (sequence-derived ticks)
* guards: stationary, no pending walk/teleport, controller unchanged, not in combat, object still current and in reach, `definition(altar)` still matches
* `definition()` additionally requires: object type 0..22, pinned SHA, `loaded`, no `transforms`, name `"<X> altar"`, `options[2] == "Craft runes"`, sequence 791 + graphic 186 pinned, and items 1436/7936/rune pinned

### 0.3 Travel supported today (`Native950RunecraftingTravel.Gateway`)

| Altar | ruins id / tile / type / rot | inside arrival | portal id / tile | outside arrival | talisman | tiara |
|---|---|---|---|---|---:|---:|
| AIR | 2452 / 3126,3404 / 11 / 3 | 2841,4829 | 2465 / 2841,4828 | 3128,3403 | 1438 | 5527 |
| MIND | 2453 / 2981,3513 / 11 / 2 | 2792,4827 | 2466 / 2793,4827 | 2983,3512 | 1448 | 5529 |
| WATER | 2454 / 3182,3157 / 11 / 0 | 3482,4838 | 2467 / 3495,4832 | 3181,3158 | 1444 | 5531 |
| EARTH | 2455 / 3305,3473 / 10 / 3 | 2655,4830 | 2468 / 2655,4829 | 3307,3476 | 1440 | 5535 |
| FIRE | 2456 / 3312,3254 / 11 / 1 | 2574,4848 | 2469 / 2576,4846 | 3311,3256 | 1442 | 5537 |
| BODY | 2457 / 3052,3444 / 11 / 1 | 2522,4833 | 2470 / 2521,4833 | 3051,3445 | 1446 | 5533 |

Entry key accepted: matching talisman in backpack, matching tiara equipped, or omni-tiara `13655` equipped.
Exit needs no item. Talismans are not consumed. `World.isFloorFree`, `Native950MapAreas.resolvedAreaType`
and `controller.processObjectTeleport` are checked before the teleport.

### 0.4 Original 910 logic still present but **unreachable from the 950 router**

`content/com/rs/game/player/content/RuneCrafting.java` (718 lines):
* `craftEssence` / `craftEssenceLoop` / `craftEssenceOnce` — legacy paths (`RC_LOOPING_ENABLED=false`), `player.lock(5)`, per-rune counters, contract hooks, achievement hooks, Armadyl-rune dialogue
* `craftSoulRunes(player)` — level 90, `4 pure essence → 1 soul rune`, `220 XP per rune`
* `fillPouch` / `emptyPouch` / `checkPouch` — `LEVEL_REQ = {1,25,50,75}`, `POUCH_SIZE = {5,10,15,20}`, rune essence `1436` only, stored in `player.getPouches()[0..3]`
* `infuseTiara(player,index)` — talisman `index*2+1438` + blank tiara `5525` → tiara, XP from a local `tiaraXP` table (11 rows, Air..Death)
* `enterAirAltar`/`enterBodyAltar`/... — six hardcoded `useStairs` teleports (Body target `2522,4825` is blocked terrain)
* `runecrafterSuit` (items 21484–21487, 1% per piece + 1% set), `hasEtherealOutfit` (×1.06), `getRunecraftingXpModifier`
* `getRuneMultiplier(String)` — unused dead helper
* `rollRunespanSiphonSuccess`, `getRunespanFailureXp` — Runespan support
* `isTiara`, `locate`, `OBJECTS`/`TIARA` arrays

Other legacy files: `content/.../RunespanData.java`, `game/.../controllers/RunespanController.java`,
`game/.../dialogue/impl/skillingteleports/RunecraftingTeleportsD.java`, `SkillDTeleports.java`,
`content/.../skillingcontracts/impl/RunecraftingContractList.java`,
`content/.../dungeoneering/skills/runecrafting/*`, `npc/.../randomevent/impl/RunecraftingRandomEvent.java`.
**None of these are reachable through `Native950Interactions`.**

### 0.4b Baseline test state (measured in this audit)

```
s4_run  runecrafting com.rs.game.player.client.Native950RunecraftingDivinationAcceptance   # exit 0
  PASS: 11 paired 950 boon recipes, 23 cache energy alternatives, ... controller refusal and 10 percent conversion boost
  PASS: stopped altar/harvest/conversion callbacks, controller replacement and combat cannot grant rewards ...
  PASS: 13 ordinary rune altars; six actual-map altar entrances/exits; 12 Divination tiers; all 3 conversion modes; ...
s4_test runecrafting Native950RunecraftingDivinationTest                                    # OK (4 tests)
javac+JUnitCore com.rs.game.Native950RunecraftingBlankRegionTest                             # OK (5 tests)
```

Runecrafting owns **none** of the seven known-stale baseline acceptance programs. Both of its test
classes and its acceptance program pass unmodified at `c1c2df5`, so any failure after implementation
is a regression introduced by this pass.

Caveat for the implementation agent: `s4_test` hard-codes the package `com.rs.game.player.client`,
so `Native950RunecraftingBlankRegionTest` (package `com.rs.game`) must be compiled and run manually
as above; it cannot be passed to `s4_test`.

### 0.5 Dev commands

`game/com/rs/game/player/client/Native950DevelopmentCommands.java` has `;;nxt barbarian|wilderness|slayer|agility|banker|cook|combat|skilling|effects|clear|bar|force|status|level`.
There is **no** `;;nxt runecrafting`. Diagnostics today are `;;item 1436 28`, `;;item 1438`, `;;obj 2478`.

### 0.6 Things NOT implemented anywhere on the 950 path

Soul altar and charger; Ourania altar; combination runes; essence pouches; tiara binding; talisman
staves; wicked hood; elemental/omni talisman entry; the seven higher gateways (cosmic, chaos, nature,
law, death, blood, soul); the Abyss; Runespan; necromantic (spirit/bone/flesh/miasma) altars; Time
altar; imbuing; impure/unstable essence; XP-bonus outfits on the native path; pouch degradation;
`;;nxt` teleports.

---

## 1. Cache evidence used in this audit

### 1.1 Complete Runecrafting skill guide (struct param `2215 == 12`) — 206 rows

`reports/runecrafting-guide-probe.log` lines 2–209. Field meanings: `2210` name, `2211` note,
`2212` level, `2213` item, `2214` relic/perk, `2216` extra requirement, `2217` members,
`2220` sub-category (1 general, 2 runes, 3 multipliers/perks, 4 Runespan, 5 activities, 6 Daemonheim, 7 items).

Rune unlock rows (`2220 == 2`):

| Rune | item | cache level | cache note |
|---|---:|---:|---|
| Air | 556 | 1 | — |
| Mind | 558 | 1 | — |
| Spirit | 55337 | 1 | Quest requirement: Rune Mythos |
| Water | 555 | 5 | — |
| Mist | 4695 | 6 | members |
| Earth | 557 | 9 | — |
| Dust | 4696 | 10 | members |
| Mud | 4698 | 13 | members |
| Fire | 554 | 14 | — |
| Smoke | 4697 | 15 | members |
| Steam | 4694 | 19 | members |
| Body | 559 | 20 | — |
| Bone | 55338 | 20 | Quest requirement: Rune Mythos |
| Lava | 4699 | 23 | members |
| Cosmic | 564 | 27 | members |
| Chaos | 562 | 35 | members |
| Astral | 9075 | 40 | Quest requirement: Lunar Diplomacy |
| Flesh | 55339 | 40 | Quest requirement: Rune Mythos |
| Nature | 561 | 44 | members |
| Law | 563 | 54 | members |
| Miasma | 55340 | 60 | Quest requirement: Rune Mythos |
| Death | 560 | 65 | Quest requirement: Mourning's End Part II |
| Armadyl | 21773 | 72 | Quest requirement: Ritual of the Mahjarrat |
| Blood | 565 | 77 | Quest requirement: Legacy of Seergaze |
| Soul | 566 | 90 | Quest requirement: 'Phite Club |
| Time | 58450 | 100 | members |

Multiplier rows (`2220 == 3`, struct → `"N <Rune> runes per essence"` at level `2212`):

* Air 2965→11, 2968→22, 2971→33, 2975→44, 2978→55, 2982→66, 2987→77, 2991→88, 2996→99, **51242→110 (11×)**
* Mind 2966→14, 2970→28, 2974→42, 2979→56, 2983→70, 2990→84, 2995→98
* Water 2967→19, 2973→38, 2980→57, 2986→76, 2994→95
* Earth 2969→26, 2977→52, 2988→78, **51240→104 (5×)**
* Fire 2972→35, 2984→70, **51241→105 (4×)**
* Body 2976→46, 2993→92
* Cosmic 2981→59
* Chaos 2985→74
* Astral 2989→82
* Nature 2992→91
* **Law 51243→110 (2×)**
* Armadyl 51308→77 (8×), 51309→88 (9×), 51310→99 (10×), 51311→110 (11×)
* Spirit 48203..48211 → 11,22,33,44,55,66,77,88,99 and 51244→110
* Bone 48212→46, 48213→92 · Flesh 48214→82

Pouch rows (`2220 == 7`): 2997 Small `5509` lvl 1 "Holds 3 extra essence"; 3000 Medium `5510` lvl 25
"6"; 3003 Large `5512` lvl 50 "9"; 3009 Giant `5514` lvl 75 "12"; 10225 Massive `24205` lvl 90 "18";
51250 Expansive `58453` "Holds 70 extra essence / Also requires: 95 Divination".
Also 4076 Small Rune Pouch crafting lvl 55, 4077 Large Rune Pouch crafting lvl 90, 37993 Grasping rune pouch lvl 90.
General rows: 3024 "Access to the Runecrafting Guild" lvl 50; 39721 "Skill mastery" lvl 99.

### 1.2 Item params

* Talismans carry `770 = 20` (Runecrafting) + `771 = level`: Mind 1, Water 5, Earth 9, Fire 14,
  Body 20, Cosmic 27, Chaos 35, Nature 44, Law 54, Death 65, Blood 77, Soul 90. Air 1438 has no
  `770/771` (level 1). Astral **tiara** 9106 has `770=20, 771=40`.
* Tiara binding recipes on every tiara item: `2640=12` (Runecrafting), `2645=1` (level 1),
  `2655=5525` (blank tiara), `2656=<talisman>`, `2665=1`, `2666=1`, `2696=12`, `2697 = XP×10`:
  5527=250, 5529=275, 5531=300, 5535=325, 5537=350, 5533=375, 5539=400, 5543=425, 5541=450,
  5545=475, 5547=500, **5549=525**, **5551=550**. Astral tiara 9106 has **no** recipe params.
* Talisman staves 13630–13641, 40354 carry the same shape with `2655=13629` (blank staff) and
  the same `2697` values, i.e. the cache *does* grant staff XP; the wiki says staves give none
  (see inaccuracy table).
* Essence: `1436` Rune essence, `7936` Pure essence (has a `Chisel` option), `55667` Impure essence,
  `39806` Unstable essence (stackable).
* Pouches: `5509` small; `5510`/`5511` medium (normal/degraded); `5512`/`5513` large; `5514`/`5515`
  giant; `24204`/`24205` massive; `58451` expansive (`58453` sealed, recipe `2645=105`,
  ingredients `58454/58455/58456`). All expose `Fill, Empty, Check, Configure, Destroy`.
* Outfits: `21484–21487` Runecrafter robes and `21516–21519` Master runecrafter robes both carry
  `749=20, 750=50`; wicked legs `24208/24209` `750=55`; wicked cape `24210/24211` `750=30`.
  The `750` unit is **not** decoded by this audit, and the cache does not distinguish the regular
  from the master set.

### 1.3 Enums (index 17, shift 8, via `RS3ClientScriptMap`)

* `739` / `13271` — essence + rune id lists (`1436, 7936, 554..566, 9075, 58450`)
* `9199` / `11885` — Runecrafting display order; `11664` — rune → ordinal; `9200` — rune → name
* `15940` — wicked-hood teleport captions keyed by rune id `554..566, 9075` ("Previous teleport: Fire altar" …)
* `13378` / `17223` — necrotic rune lists (`55336..55340`)
* No enum in this cache carries the per-altar base XP; XP comes from the wiki (§2).

### 1.4 Verified 950 world placements

Altars (all confirmed loaded, `options[2] == "Craft runes"` except where noted):

| Altar | object | tile | type/rot | map area |
|---|---:|---|---|---:|
| Air | 2478 | 2843,4833,0 | 10/1 | 521 |
| Mind | 2479 | 2785,4840,0 | 10/0 | 482 |
| Water | 2480 | 3483,4835,0 | 10/3 | 672 |
| Earth | 2481 | 2657,4840,0 | 10/2 | 445 |
| Fire | 2482 | 2584,4837,0 | 10/0 | 407 |
| Body | 2483 | 2522,4839,0 | 10/0 | 367 |
| Cosmic | 2484 | 2141,4832,0 | 10/0 | 170 |
| Chaos | 2487 | 2270,4841,0 | 10/0 | 252 |
| Nature | 2486 | 2399,4840,0 | 10/1 | 291 |
| Law | 2485 | 2463,4831,0 | 10/0 | 326 |
| Death | 2488 | 2204,4835,0 | 10/0 | 211 |
| Blood | 30624 | 2461,4894,**plane 1** | 10/0 (4×4) | 561 |
| Soul | 109429 | 1952,6686,0 | 10/3 | 733 |
| Astral | 17010 | 2157,3863,0 | 10/0 | 474 |
| Ourania | 26847 | 3315,4810,0 | 11/0 ("Runecrafting altar", opt 4 = `Ascend weapons`) | 513 |
| Time | 132584 | 3614,4905,0 | 10/2 | 837 |
| Soul charger | 109428 | 1956,6688,0 | 10/2 | 733 |

Ruins / portals:

| Altar | ruins object / tile / type / rot | map area | portal object / tile / type / rot |
|---|---|---:|---|
| Cosmic | 2458 / 2407,4376,0 / 11 / 1 (Zanaris) | 45 | 2471 / 2121,4833 · 2142,4812 · 2142,4854 · 2163,4833 (all 10/0) |
| Chaos | 2461 / 3059,3590,0 / 10 / 3 (Wilderness) | 474 | 2474 / 2282,4837,0 / 10/1 (also 2273,4856,p3 and 2276,4847,p3) |
| Nature | 2460 / 2868,3018,0 / 11 / 0 (Karamja) | 674 | 2473 / 2400,4834,0 / 10/0 |
| Law | 2459 / 2857,3380,0 / 11 / 2 (Entrana) | 682 | 2472 / 2464,4817,0 / 10/1 |
| Death | 2462 / 1860,4638,0 / 10 / 1 (Temple of Light) | 132 | 2475 / 2208,4829,0 / 10/0 |
| Blood | 2464 / 3560,9780,0 / 10 / 1 — "Strange bloodied stones", `transforms=[30529,30530,-1]`, varbit `16261` | 361 | 2477 / 2468,4888,**p1** / 10/0 |
| Soul | 109425 / 2018,6877,0 / 11 / 3 (Menaphos) | 729 | 2476 / 1952,6669,0 / 10/1 |
| Time | 132566 (`Enter`) — **no placement found** in the scanned Anachronia regions | — | 132582 / 3615,4878,0 / 10/0 |
| Astral | none (direct walk-in) | 474 | 132613 Astral rift is an **Abyss** exit only |
| Ourania | none (cave, entrance ≈2453,3232) | 513 | 26844/26845 "Crack" `Squeeze-through` 3312/3313,4818,0 |

Abyss inner ring (region complete, 15 rifts, all `Exit-through`, type 4):
`7139` Air 3047,4825 · `7140` Mind 3044,4822 · `7137` Water 3051,4833 · `7130` Earth 3031,4825 ·
`7129` Fire 3029,4830 · `7131` Body 3039,4821 · `7132` Cosmic 3028,4837 · `7134` Chaos 3044,4842 ·
`132613` Astral 3031,4841 · `7133` Nature 3035,4842 · `7135` Law 3049,4839 · `7136` Death 3050,4837 ·
`7141` Blood 3027,4834 · `7138` Soul 3050,4829 · `7171` Abyssal rift (centre) 3038,4831.
Outer-ring obstacles present: `7154` Passage `Go-through`, `7158` Rock `Mine`, `7161` Tendrils `Chop`,
`7164` Gap `Squeeze-through`, `7165` Boil `Burn-down`, `7168` Eyes `Distract`.
Abyss NPCs: `24241` Mage of Zamorak `[Talk to, null, Trade, Teleport, Configure]`,
`24242` `[Teleport, null, Trade, Talk to, Configure]`, `2262` Dark mage `[Talk to, null, Repair-pouches]`,
`8029` Wizard Korvak `[Talk to, null, Trade, Repair-all]`, `6362` Eniola `[Bank, null, Talk to, Collect]`.

Necromantic altars `127380` Spirit / `127381` Bone / `127382` Flesh / `127383` Miasma exist as 5×5
definitions with `options[0] = "Craft runes"`, but **no world placement was found** in the regions
this audit swept.

Floor-free arrival candidates for every anchor above are in
`reports/runecrafting-guide-probe.log` lines 265–688 (7×7 `F`/`X` grid + resolved map-area id),
condensed into `reports/runecrafting-anchors.tsv` (47 anchors; every one has a free tile at
Chebyshev distance 1 and a non-negative `Native950MapAreas.resolvedAreaType`, so the existing
`enter(...)` collision + map-area guards will accept them).

### 1.5 Pins

`reports/runecrafting-guide-probe.log` lines 689–897 contains **210 ready-to-paste SHA-256 pins**
(67 object, 92 item, 11 npc, 4 sequence, 3 graphic, 42 struct) and
`reports/runecrafting-placement-probe.log` lines 213–325 another 113. Six of them were cross-checked
against the existing `runecrafting-divination-assets-950.properties` (`object.2478`, `item.1436`,
`item.7936`, `item.5527`, `item.13655`, `item.9075`) and all six matched, confirming the index/shift
conventions (object 16/8, item 19/8, npc 18/7, sequence 20/7, graphic 21/8, struct 22/5).

---

## 2. (A) Inaccuracies

Severity: **high** = wrong reward/consumption or blocks progression; **medium** = wrong rate/behaviour
a player would notice; **low** = cosmetic or unreachable.

| # | Item / method | Current value | Wiki value | Cache value | Wiki page | Severity |
|---|---|---|---|---|---|---|
| A1 | `RuneCrafting.POUCH_SIZE` | `{5,10,15,20}` for small/medium/large/giant | 3 / 6 / 9 / 12 | structs 2997/3000/3003/3009 "Holds 3/6/9/12 extra essence" | [Runecrafting pouches](https://runescape.wiki/w/Runecrafting_pouches) | high |
| A2 | `RuneCrafting.craftSoulRunes` | 4 pure essence → **1 soul rune**, 220 XP per rune, single step | 4 essence → 1 charge (10 XP, 6 s) at the **charger**; 5 charges → **12 soul runes**, 220 XP **per charge**; charger caps at 100 essence, altar at 100 charges; individual charges may fail (no runes, XP still paid) | charger object `109428` `[Deposit, Charge altar, Check storage]`; altar `109429`; guide 9718 level 90 | [Runecrafting § Crafting soul runes](https://runescape.wiki/w/Runecrafting#Crafting_soul_runes) | high |
| A3 | `RuneCrafting.fillPouch` | only accepts rune essence `1436`; `emptyPouch` always returns `1436` | pouches store pure, rune **and impure** essence and return what was stored | `7936`, `1436`, `55667` all essence items | [Runecrafting § Pouches](https://runescape.wiki/w/Runecrafting#Pouches) | high |
| A4 | `RuneCrafting.runecrafterSuit` | Runecrafter robes `21484–21487` give 1% per piece + 1% set (~5.1%) | **Runecrafter robes are cosmetic** — "They provide no combat bonuses and are worn for cosmetic purposes"; the XP set is **Master** runecrafter robes `21516–21519` (1% per piece, 5% full set) | both sets carry `749=20, 750=50`; the cache does not distinguish them | [Runecrafter robes](https://runescape.wiki/w/Runecrafter_robes), [Runecrafting § Master runecrafter robes](https://runescape.wiki/w/Runecrafting#Master_runecrafter_robes) | medium |
| A5 | `RuneCrafting.hasEtherealOutfit` | flat ×1.06 | ethereal outfits grant **master runecrafter robes' +5%** (only if the master robes are owned), not a separate 6% | items `32342–32361` present | [Runecrafting § Ethereal outfits](https://runescape.wiki/w/Runecrafting#Ethereal_outfits) | medium |
| A6 | `RuneCrafting.tiaraXP` | 11 rows, Air 25 … Death 50; **Blood and Soul missing** | Blood 52.5, Soul 55 | `item.5549 2697=525`, `item.5551 2697=550` | [Runecrafting § Tiaras experience table](https://runescape.wiki/w/Runecrafting#Tiaras) | medium |
| A7 | Air multiplier table | stops at `99 → 10` | `110 → 11` (reachable with an extreme runecrafting potion at 99) | struct 51242 "11 Air runes per essence" level 110 | [Runecrafting § Crafting multiple runes](https://runescape.wiki/w/Runecrafting#Crafting_multiple_runes) | low |
| A8 | Armadyl multiplier table | `{72→7, 77→8, 88→9, 99→10}` | adds `110 → 11` | struct 51311 | same as A7 | low |
| A9 | Mind multiplier table | stops at `112 → 9` | adds `126 → 10` | not in cache guide | same as A7 | low |
| A10 | `Native950RunecraftingTravel` Body inside arrival | `2522,4833` | altar sits at 2522,4839; arrival must be floor-free | `FLOOR Body altar` grid confirms 2522,4833 is free — **current value is correct**; the *legacy* `RuneCrafting.enterBodyAltar` still uses the blocked `2522,4825` | [Body altar](https://runescape.wiki/w/Body_altar) | low (legacy path only) |
| A11 | `Native950Runecrafting` essence cap | rejects when `pure+normal > 28` | a full 28-slot backpack of essence is the normal case; the check is an upper bound only and is correct, but it silently refuses instead of clamping when pouches/familiars later add essence | — | — | low |
| A12 | Talisman staff XP | not implemented; legacy `infuseTiara` covers tiaras only | wiki: binding a staff gives **no** Runecrafting XP | cache **does** carry `2697` XP on every talisman staff (250…550), contradicting the wiki | [Runecrafting § Talisman staves](https://runescape.wiki/w/Runecrafting#Talisman_staves) | low — record both; prefer the cache value per the pass rule |
| A13 | `RuneCrafting.getStandardAltarExperience(566)` | 220 | 220 is the per-**charge** value, not per essence; per-essence it is 55 (220/4) plus 2.5 from charging | — | [Runecrafting § Crafting soul runes](https://runescape.wiki/w/Runecrafting#Crafting_soul_runes) | high (same root cause as A2) |
| A14 | Ourania XP | not implemented | the altar-location table lists Ourania XP = 2× the standard rune XP (Air 10 … Soul 22, Time 34) while the Ourania page says **1.5×** after a 2021 rebalance — the wiki is self-inconsistent | — | [Ourania Runecrafting Altar](https://runescape.wiki/w/Ourania_Runecrafting_Altar) | low — flagged, see C3 |

**Values that are already correct and must not be "fixed":**
* every base XP (Air 5 → Blood 10.5, Astral 8.7) matches the wiki rune table exactly;
* every altar level (1,1,5,9,14,20,27,35,40,44,54,65,77) matches both the wiki and cache guide rows 51220–51239;
* every multiplier threshold already in the code matches the cache guide struct for that rune;
* the "linearly up to ~60% chance of an extra rune below the next threshold" behaviour in
  `RuneCrafting.getRuneOutput` **is** the documented RS3 mechanic, not an approximation
  ("the player's probability of crafting that multiple of runes will increase linearly up to about a
  60% chance to create an extra rune for levels below the requirement" — Runecrafting § Crafting multiple runes);
* `LEVEL_REQ = {1,25,50,75}` for the four classic pouches matches structs 2997/3000/3003/3009;
* the six existing gateway ruins/portal ids, types, rotations and tiles match the cache placements exactly.

---

## 3. (B) Missing content

Feasibility: **data** = new rows on an existing code path · **code** = moderate new logic on an
existing bound surface · **system** = needs unbound UI, instancing or a large subsystem.
Priority: **high** = needed for a normal 1–99 progression · medium · low.

| # | Missing content | Detail (cache ids / wiki values) | Feasibility | Priority |
|---|---|---|---|---|
| B1 | **Seven higher altar gateways** | Cosmic ruins `2458` 2407,4376 type 11 rot 1 → portal `2471`; Chaos `2461` 3059,3590 type 10 rot 3 → `2474` 2282,4837; Nature `2460` 2868,3018 type 11 rot 0 → `2473` 2400,4834; Law `2459` 2857,3380 type 11 rot 2 → `2472` 2464,4817; Death `2462` 1860,4638 type 10 rot 1 → `2475` 2208,4829; Blood `2464` 3560,9780 (transform target `30530`, varbit 16261) → `2477` 2468,4888 plane 1; Soul `109425` 2018,6877 type 11 rot 3 → `2476` 1952,6669. Talismans 1454/1452/1462/1458/1456/1450/1460, tiaras 5539/5543/5541/5545/5547/5549/5551. | data (same `Gateway` enum) + a little code for the Blood varbit transform and the plane-1 Blood altar | **high** — without these, cosmic (27) through blood (77) are unreachable, i.e. levels 27–99 have no members route |
| B2 | **Soul altar + charger** | charger `109428` `[Deposit, Charge altar, Check storage]` at 1956,6688; altar `109429` at 1952,6686; level 90; 4 essence → 1 charge (10 XP, 6 s); 5 charges → 12 runes at 220 XP/charge; charger cap 100 essence, altar cap 100 charges; per-charge failure yields no runes but full XP | code (new action + two small saved counters) | **high** — the only 90–99 method |
| B3 | **Essence pouches on the native path** | `5509/5510/5511/5512/5513/5514/5515/24204/24205/58451`; options `Fill, Empty, Check, Configure`; capacities 3/6/9/12/18/70 at levels 1/25/50/75/90/105; store pure, rune and impure essence | code — a branch in `Native950Interactions.backpack(...)` **before** the `usesOrdinaryOperations` gate. `Native950InventoryMenu.SPECIAL_IDS` contains `5509,5510,5511,5512,5513,5514,5515,24205,58451` (verified) — those are rejected today with "That special item menu action has not been ported yet"; `24204` (the stack-1 massive variant) and the legacy `6819` are **not** in the list and fall through to `item.option(cacheOption)` instead, so both routes must be covered. Plus altar-side auto-draw | **high** — pouches are the standard training loop from level 1 |
| B4 | **Pouch degradation + repair** | medium 45 uses → −1 cap (`5510`→`5511`), large 29 → −2 (`5512`→`5513`), giant 10 → −3 (`5514`→`5515`), massive 42; small never decays; decay happens on **filling**; Dark mage `2262` `Repair-pouches` and Wizard Korvak `8029` `Repair-all` restore | code + bounded saved counters | medium |
| B5 | **Tiara binding on the native path** | talisman + blank tiara `5525` used on the matching altar; no level requirement; XP = `item.<tiara>.2697/10` (25 … 55); 13 tiaras `5527,5529,5531,5533,5535,5537,5539,5541,5543,5545,5547,5549,5551` | data + a small `itemOnObject` mode | **high** — the standard low-level XP boost and the only way to obtain tiaras |
| B6 | **Combination runes** | Mist `4695` lvl 6 (air+water, 8.0 XP at Air altar / 8.5 at Water); Dust `4696` lvl 10 (air+earth, 8.3/9.0); Mud `4698` lvl 13 (water+earth, 9.3/9.5); Smoke `4697` lvl 15 (air+fire, 8.5/9.5); Steam `4694` lvl 19 (water+fire, 9.3/10.0); Lava `4699` lvl 23 (earth+fire, 10.0/10.5). Inputs: pure essence + equal count of the *opposite* elemental rune + one matching talisman **consumed per binding**; 50 % failure (failed runes vanish, essence and rune still consumed); binding necklace `5521` → 100 % success for 15 charges; **never multi-crafted** | code (new `itemOnObject` mode: rune-on-altar) + data table | medium |
| B7 | **Alternative altar keys** | elemental talisman `5516` (air/water/earth/fire only); omni-talisman `13649` (all altars, effectively level 50); talisman staves `13630–13641`, `40354`, omni `13642` (wielded, slot 3); astral tiara `9106`; wicked hood `22332` (equipped, acts as any fed tiara) | data (extend `Gateway.enter` key test) | medium |
| B8 | **Ourania Runecrafting Altar** | object `26847` at 3315,4810 (type 11, `options[2]="Craft runes"`, `options[3]="Ascend weapons"`); no talisman; no level requirement; 1 rune per pure essence, **no** multiples; random rune weighted by level; XP per the altar-location table (Air 10 … Soul 22, Time 34) | code (new random-output altar branch) — but see C3 for the XP ambiguity | medium |
| B9 | **The Abyss** | Mage of Zamorak `24241`/`24242` `Teleport`; inner ring rifts `7139,7140,7137,7130,7129,7131,7132,7134,132613,7133,7135,7136,7141,7138` at the tiles in §1.4; centre `7171`; outer-ring obstacles `7154` (Agility), `7158` (Mining), `7161` (Woodcutting), `7164` (Agility/squeeze), `7165` (Firemaking), `7168` (Thieving); Dark mage `2262` at the centre | code (teleport + rift travel are ordinary object/NPC routes) | medium — the standard travel method for cosmic..blood |
| B10 | **Multiplier rows at level ≥100** | Air `51242` 110→11×; Earth `51240` 104→5× (already in code); Fire `51241` 105→4× (already in code); Law `51243` 110→2× (already in code); Armadyl `51311` 110→11× | data | low |
| B11 | **Time rune / Time altar** | rune `58450` level 100, 15.5 XP, pure essence; altar `132584` at 3614,4905; ruins `132566` (`Enter`) — **no world placement found**; portal `132582` at 3615,4878; multiplier 2× at 198 (unreachable) | code + a placement probe for the ruins | low (100–110 band) |
| B12 | **Expansive pouch** | `58451` (sealed `58453`, recipe level 105, ingredients `58454/58455/58456`, +95 Divination); 70 essence; replaces all other pouches | data once B3 exists | low |
| B13 | **`;;nxt runecrafting` dev teleports** | Use the verified approach tiles in `reports/runecrafting-anchors.tsv` (derived from the FLOOR probe; every anchor has a free tile at Chebyshev distance 1 and a non-negative map-area id): `air` 3125,3404 · `mind` 2980,3513 · `water` 3181,3157 · `earth` 3304,3473 · `fire` 3311,3254 · `body` 3051,3444 · `cosmic` 2406,4376 · `chaos` 3058,3590 · `nature` 2867,3018 · `law` 2856,3380 · `death` 1859,4638 · `blood` 3560,9779 · `soul` 2017,6877 · `astral` 2156,3863 · `ourania` 3314,4810 · `abyss` 3038,4834 | data | medium — needed to exercise B1 manually |
| B14 | **Necromantic runes** | Spirit `55337` lvl 1 (11 XP), Bone `55338` lvl 20 (15 XP), Flesh `55339` lvl 40 (18 XP), Miasma `55340` lvl 60 (20 XP) from **impure essence** `55667`; altars `127380–127383` (5×5, `options[0]="Craft runes"`); multiplier tables identical to air/body/astral/law shapes (structs 48203–48214, 51244) | code — but **no world placement found** for the altars in the regions swept, and the engine has no impure-essence source | low |
| B15 | **Runespan** | `RunespanController` + `RunespanData` exist but are reachable only from 910 dialogues; the cache guide enumerates the full node set (`24234–24289`, structs 10232–10277) | system (needs the Runespan controller wired into the native router and a native entry point) | low |
| B16 | **Imbuing / ascending weapons** | `options[3]` on every altar is `Imbue weapons` (`Ascend weapons` on Ourania); structs 51252–51255 give levels 101/102/106/107 | system (unbound progress UI) | low |
| B17 | **XP-bonus outfit on the native craft path** | `Native950Runecrafting.Craft` never applies `getRunecraftingXpModifier`; master robes `21516–21519` 1 %/piece + 5 % set | data + one line — but only after A4/A5 are corrected | low |
| B18 | **Savvy runecrafting relic** | structs 52310–52315 (`2214=1496`), +75/150/200/250/275/300 % altar XP at levels 25/35/60/70/95/105 | system (Archaeology relic subsystem) | low |

---

## 4. (C) Out of reach — concrete blockers

| # | Content | Blocker |
|---|---|---|
| C1 | Necromantic altars (Spirit/Bone/Flesh/Miasma) | The four object definitions exist (`127380–127383`) but the placement probe found **no world instance** in the Anachronia/Um regions swept (`AREA Necromantic temple hits=0`). There is also no impure-essence (`55667`) source in the engine and no Rune Mythos quest state. A dedicated full-map object scan would be needed before any row could be written. |
| C2 | Time ruins entrance | `132566 Time ruins [Enter]` has no placement in the scanned Anachronia regions (`AREA Time ruins Anachronia wide hits=0`). Only the altar `132584` and portal `132582` are placed, so the inbound leg cannot be bound from cache evidence. |
| C3 | Ourania XP multiplier | The wiki contradicts itself: the altar-location table lists Ourania XP at exactly 2× base (Air 10 … Blood 21) while the Ourania page states 1.5× after a 4 May 2021 rebalance. The cache carries no Ourania XP value, so neither number can be confirmed. Implement the altar with the **table** column and record the discrepancy, or defer. |
| C4 | Ourania rune-selection weighting | The wiki gives only an empirical "expected output per synapse at level 110 with Ardougne cloak 2" sample (Air 3.0, Mind 1.9, Water 6.2, …). There is no published weight formula and no cache table, so any distribution would be invented. |
| C5 | Runespan | Requires binding the Runespan controller, its island map, node respawn scheduling and the point shop to the native router — a subsystem, not a skill row. The 910 `RunespanController` has never been validated on the 950 map. |
| C6 | Imbuing / ascending eternal magic weapons | Needs the unbound per-weapon progress interface; `resources/native950/ui-bindings-950.json` carries no binding for it and no component evidence was found. |
| C7 | Savvy runecrafting / anima stones / apoterrasaur perk / powerburst of sorcery | All are external subsystems (Archaeology relics, Farm totems, Invention powerbursts) that this skill does not own. |
| C8 | Great Orb Project, Runecrafting Guild minigame, wicked-hood teleport charges | Minigame + a `Configure` interface (`item.22332` param `6712=Configure`) that is not bound. Only the *entry key* role of the wicked hood (B7) is reachable. |
| C9 | Runecrafting gloves (Fist of Guthix) | Double XP with a 1,000-essence charge counter; requires the Fist of Guthix reward shop, which does not exist on the 950 path. |
| C10 | Quest gates (Lunar Diplomacy, Mourning's End II, Legacy of Seergaze, 'Phite Club, Lost City, Rune Mythos, Enter the Abyss) | No quest-state system on the native path. Altars must be opened without the gate; record each gate in the report rather than enforcing it. |
| C11 | `750` outfit-bonus param unit | Both the cosmetic and the master runecrafter sets carry `749=20, 750=50`, so the cache cannot decide A4. Use the wiki split (master = bonus, regular = cosmetic) and state the approximation. |

---

## 5. (D) Prioritised implementation plan

### Step 1 — Correct the existing numbers (fixes A1, A4, A5, A6, A7, A8, A9, A13)

Files: `content/com/rs/game/player/content/RuneCrafting.java`,
new `game/com/rs/game/player/client/Native950RunecraftingData.java`.

* Change `POUCH_SIZE` to `{3,6,9,12}` and add massive (18) / expansive (70) alongside `LEVEL_REQ` `{1,25,50,75,90,105}`.
* Move the XP-bonus check from `21484–21487` to `21516–21519` (master robes, 1 % per piece, 5 % full set);
  make `hasEtherealOutfit` grant the master-robe 5 % rather than an independent 6 %.
* Extend `tiaraXP` with `{5549, 52.5}` and `{5551, 55}` (cache `2697/10`).
* Append `110,11` to `AIR_RUNE_MULTIPLIERS`, `110,11` to `ARMADYL_RUNE_MULTIPLIERS`, `126,10` to `MIND_RUNE_MULTIPLIERS`.
* Split `getStandardAltarExperience(566)` into the two soul values (10 per charge, 220 per charge-craft) used by Step 3.
* Keep every other base XP, level and threshold exactly as it is.

New data file: `resources/native950/runecrafting-fourthpass-950.tsv` — one row per altar carrying
altar object, rune, level, essence policy, base XP, multiplier thresholds, ruins/portal/arrival/exit
and map-area id, so the enum stops being hand-maintained.

### Step 2 — Seven higher gateways + alternative keys (B1, B7, B13) — **highest value**

Files: `Native950RunecraftingTravel.java`, `Native950RunecraftingData.java`,
`resources/native950/runecrafting-fourthpass-950.properties` (new pin file),
`Native950DevelopmentCommands.java`.

* Add `COSMIC, CHAOS, NATURE, LAW, DEATH, BLOOD, SOUL` rows to `Gateway` with the exact ids, types,
  rotations and tiles from §1.4; pick arrivals from the FLOOR grids
  (`reports/runecrafting-guide-probe.log` lines 265–688).
* Blood needs the `2464 → 30530` transform (varbit `16261`) admitted; treat the transform target as
  the `Enter` identity rather than the base id, and keep the plane-1 Blood altar in mind for reach checks.
* Widen the key test in `enter(...)` to: matching talisman in backpack · omni-talisman `13649` ·
  elemental talisman `5516` (air/water/earth/fire only) · matching tiara or omni-tiara `13655` or
  astral tiara `9106` equipped · wicked hood `22332` equipped · matching or omni talisman staff
  (`13630–13642`, `40354`) wielded.
* Astral (`17010`, 2157,3863) and Ourania (`26847`, 3315,4810) have no ruins — they are direct walk-ins.
  Astral already passes `definition()` (its name is `"Astral altar"` and `options[2]` is `"Craft runes"`;
  `options[1]="Pray"` is not inspected), so only its travel row is missing. Ourania does **not** pass:
  `definition()` builds the expected name from the enum constant, which would produce `"Ourania altar"`
  while the cache name is `"Runecrafting altar"`. Replace the derived-name check with an explicit
  per-row expected name so both `"<X> altar"` and `"Runecrafting altar"` are admitted.
* Add `;;nxt runecrafting <altar>` with the 16 destinations in B13.

Pins to add (all already generated): objects `2458,2459,2460,2461,2462,2464,2471,2472,2473,2474,
2475,2476,2477,30529,30530,109425,109428,109429,26847,17010,132584,132582,132566` and items
`1450,1452,1454,1456,1458,1460,1462,5516,13649,5539,5541,5543,5545,5547,5549,5551,9106,22332,
13629,13630..13642,40354,566`.

### Step 3 — Soul altar and charger (B2, A2, A13)

New file `game/com/rs/game/player/client/Native950RunecraftingSoul.java`; hook from
`Native950Runecrafting.handles/start` for object `109428` options 1–3 and from the SOUL altar row.

* `Deposit` — move pure essence into a charger store capped at 100.
* `Charge altar` — repeating action: 4 essence → 1 charge, `Skills.addXp(RUNECRAFTING, 10)` per charge,
  10 ticks (6 s) each, altar charge store capped at 100, stops on cancellation/controller change.
* `Craft runes` on `109429` — consume 5 charges → 12 soul runes, 220 XP per charge; per-charge failure
  roll yields no runes but still pays XP (rate not published — state the local value in the report).
* `Check storage` — message only.
* Persistence: two bounded shorts (`chargerEssence` 0..100, `altarCharges` 0..100) appended at the
  **end** of `Native950SkillProgress.encode()`/`decode()` under `version>=5`, with matching
  `capture`/`restore`, documented under a "Persistence" heading.

### Step 4 — Essence pouches (B3, A3, B4, B12)

New file `game/com/rs/game/player/client/Native950RunecraftingPouches.java`.

* Insert a pouch branch in `Native950Interactions.backpack(...)` **immediately before** the
  `if(!Native950InventoryMenu.usesOrdinaryOperations(...)) reject(...)` line (pouch ids sit in
  `Native950InventoryMenu.SPECIAL_IDS`, so nothing reaches the existing handlers). Keep the edit to
  a single `if` so the merge stays clean.
* `Fill` — level gate per pouch, move up to `capacity - stored` of one essence type from the backpack;
  `Empty` — return the stored type; `Check` — report contents; `Configure` — preferred essence type.
* Degradation on `Fill`: medium 45 uses → `5510`→`5511` cap 5; large 29 → `5512`→`5513` cap 7;
  giant 10 → `5514`→`5515` cap 9; massive 42; small never. Repair through Dark mage `2262`
  (`Repair-pouches`) and Wizard Korvak `8029` (`Repair-all`).
* Altar-side: when a craft starts, draw essence from pouches into the transaction so a full trip is
  one action, matching "they will then craft all the essence in their inventory, pouches …".
* Persistence: per-pouch `{storedType, storedCount, usesLeft, degraded}` appended in the same
  `version>=5` block as Step 3.

### Step 5 — Tiara binding (B5)

* Add `itemOnObjectMode` case: talisman ids `1438,1440,1442,1444,1446,1448,1450,1452,1454,1456,
  1458,1460,1462` **or** blank tiara `5525` on an admitted altar → new mode.
* Require both items, require the talisman to match that altar's element, consume both atomically via
  `Native950Skilling.exchange`, award `item.<tiara>.2697 / 10` XP, output the tiara.
* Read the level (always 1) and XP from the cache params rather than a hard-coded table.

### Step 6 — Combination runes (B6)

New file `game/com/rs/game/player/client/Native950RunecraftingCombination.java` + a row table in
`resources/native950/runecrafting-fourthpass-950.tsv`.

* New `itemOnObjectMode`: elemental rune `554/555/556/557` on an elemental altar whose element differs.
* Requirements: pure essence only, an equal count of the elemental rune, one matching talisman
  **per binding** (consumed), level per B6.
* 50 % per-rune failure (essence and rune still consumed, no output); binding necklace `5521` equipped
  → 100 % success, 15 player-scoped charges, then it dissolves with a chat message.
* Output is always 1 rune per essence — never apply the multiplier table.
* XP per the altar used (the "Low"/"High" columns in B6).

### Step 7 — Abyss (B9) and Ourania (B8)

* Mage of Zamorak `24241`/`24242` `Teleport` → abyss inner ring; centre rift `7171`; the 14 element
  rifts `Exit-through` → the matching altar's inside tile (reuse the Step 2 arrival table).
* Outer-ring obstacles map onto the existing Agility/Mining/Woodcutting/Thieving/Firemaking routes —
  keep them as a single `Squeeze-through`/`Go-through` pair first and note the rest as remaining work.
* Ourania: 1 rune per pure essence, no multiplier, no level gate, XP = the altar-location-table value;
  record the 1.5×/2× wiki contradiction (C3) and the invented weighting risk (C4) in the final report.

### Step 8 — Pins, verification and tests

* New pin file `resources/native950/runecrafting-fourthpass-950.properties` seeded from
  `reports/runecrafting-guide-probe.log` lines 689–897 and `reports/runecrafting-placement-probe.log`
  lines 213–325 (do **not** edit `runecrafting-divination-assets-950.properties`, which Divination shares).
* Extend `Native950Runecrafting.verifyCacheBindings()` to verify every new object, item and struct,
  and to assert each new gateway's `handles(ruins,1)` and `handles(portal,1)`.

Acceptance checks to add to `Native950RunecraftingDivinationAcceptance` (keep all existing asserts):

1. all 20 altars admitted (13 current + soul, ourania, astral direct-entry, and the necromantic/time rows only if C1/C2 are resolved);
2. all 13 gateway round trips (ruins → inside tile → portal → outside tile), including the Blood transform and the plane-1 Blood altar;
3. each alternative key accepted: elemental talisman on air/water/earth/fire and rejected on cosmic; omni-talisman; talisman staff wielded; wicked hood equipped; astral tiara;
4. tiara binding: correct talisman+blank consumed atomically, correct XP per tiara, wrong-element talisman refused, missing blank tiara refused;
5. pouches: fill at level, refuse below level, capacity 3/6/9/12/18, empty returns the stored type, mixed types refused, degradation after the exact use count, repair restores;
6. soul: deposit caps at 100 essence, charge consumes 4 → 1 and pays 10 XP, craft consumes 5 charges → 12 runes and pays 1,100 XP, a failed charge pays XP but yields no runes, all stores survive a save round trip;
7. combination runes: correct level gate, talisman consumed per binding, 50 % failure consumes inputs, binding necklace forces success for exactly 15 bindings, never multi-crafted;
8. multiplier boundaries: air 10× at 99 and 11× at 110, armadyl 11× at 110, mind 10× at 126, law 2× at 110;
9. full-backpack and overflow rollback on every new output path;
10. cancellation safety on the new soul/charger repeating action (walking, combat, controller change, stale object).

JUnit (`tests/modern947`): extend `Native950RunecraftingDivinationTest` with pure-logic asserts for
the corrected pouch capacities, the tiara XP table (all 13 rows from cache params), the combination
recipe table, the soul charge arithmetic, and the new multiplier boundaries; add a save round-trip
test for the `version>=5` block covering legacy versions 1–4.

### Suggested order

`Step 1 → Step 2 → Step 5 → Step 4 → Step 3 → Step 6 → Step 7 → Step 8`
(numbers first, then the travel that unlocks 27–99, then the two cheap XP/loop features, then the
90+ method, then the optional members content).

---

## 6. Wiki pages cited

Runecrafting · Runecrafting/Level up table · Runecrafting training · Free-to-play Runecrafting training ·
Pay-to-play Runecrafting training · Rune essence · Pure essence · Impure essence · Runecrafting altars ·
Rune temples · Mysterious ruins · Talisman · Tiara · Talisman staff · Omni-talisman · Omni-tiara ·
Elemental talisman · Combination runes · Binding necklace · Essence pouch · Runecrafting pouches ·
Small pouch · Medium pouch · Large pouch · Giant pouch · Massive pouch · Expansive pouch ·
Air/Mind/Water/Earth/Fire/Body/Cosmic/Chaos/Astral/Nature/Law/Death/Blood/Soul/Time rune ·
Mist/Dust/Mud/Smoke/Steam/Lava rune · Spirit rune · Air/Mind/Water/Earth/Fire/Body/Cosmic/Chaos/
Astral/Nature/Law/Death/Blood/Soul/Time altar · Ourania Runecrafting Altar · Abyss ·
Enter the Abyss (miniquest) · Dark mage · Mage of Zamorak · Wizard Korvak · Wizard Finix ·
Runecrafting Guild · Runespan · Wicked hood · Runecrafter robes · Master runecrafter robes ·
Savvy runecrafting · Runecrafting potion · Rune Mythos · Catalytic runes · Elemental runes ·
2025 Runecrafting update · Calculator:Runecrafting · Template:Soul rune crafting.

Cached wikitext: `temp/skills4/wiki/runecrafting/*.wikitext` (117 files).
