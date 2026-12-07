# Hunter — fourth-pass gap audit (950)

Branch `skill/hunter`, worktree `temp/skills4/wt/hunter`, baseline `c1c2df5`.
Audit stage only: probes + report, no gameplay change.

Sources of truth: RS3 wiki (`https://runescape.wiki`, raw wikitext cached under
`temp/skills4/wiki/hunter/`) for mechanics; the paired read-only 950 cache for identities.
Every id below was decoded from the 950 cache by probe, never guessed.

## 0. Method and evidence

Probes (sources under `tools/`, filtered output under `reports/`):

| Probe | Command | Output |
|---|---|---|
| `tools/Native950HunterAuditProbe2.java` (carried over from an earlier attempt) | `s4_probe hunter tools/Native950HunterAuditProbe2.java com.rs.game.player.client.Native950HunterAuditProbe2` | `temp/skills4/out/hunter-audit-probe2.log`; filtered into `reports/hunter-probe-950-identities.txt` (178 items, 128 NPCs, 243 objects, 60 sequences, each with its SHA-256 pin) |
| `tools/Native950HunterWorldScan.java` | `s4_probe hunter tools/Native950HunterWorldScan.java Native950HunterWorldScan` | `temp/skills4/out/hunter-worldscan.log` — 10,332 map regions scanned, 429 placements of 62 candidate hotspot ids |
| `tools/Native950HunterOptionScan.java` | `s4_probe hunter tools/Native950HunterOptionScan.java Native950HunterOptionScan` | `temp/skills4/out/hunter-anchorscan.log` — every placed object in the world whose 950 menu names a trap action (25 distinct ids) |
| `tools/Native950HunterRegionDump.java` | `s4_probe hunter tools/Native950HunterRegionDump.java Native950HunterRegionDump` | `temp/skills4/out/hunter-regiondump.log` — every named interactive object inside the seven named Hunter areas |
| `tools/Native950HunterTileBox.java` | `s4_probe hunter tools/Native950HunterTileBox.java Native950HunterTileBox 2535 2895 2570 2925` | objects (named or not) around the Feldip larupia spawns, used to identify the unnamed pitfall markers |

Wiki pages relied on (all cached): `Hunter`, `Hunter/Level up table`, `Hunter training`,
`Hunter creatures`, `Template:Hunter creatures`, `Template:Box Trap Table`,
`Template:Bird Snare Table`, `Template:Marasamaw Plant Table (Herblore Habitat)`,
`Template:Marasamaw Plant Table (Anachronia)`, `Box trap`, `Bird snare`, `Rabbit snare`,
`Net trapping`, `Deadfall trapping`, `Pitfall trapping`, `Tracking`, `Falconry`,
`Marasamaw plant`, `Magic box`, `Implings`, `Impling jar`, `Butterfly`, `Butterfly (Hunter)`,
`Skillchompa`, `Salamanders`, `Kebbits`, `Jadinkos`, `Charm sprite`, `Tortle`,
`Ornate tortle`, `Tortle trap`, `Grenwall`, `Pawya`, `Clockwork box trap`, `Module:Hunter table`,
plus one `{{Hunter info}}` page per creature (83 pages; every infobox is transcribed verbatim
into `reports/hunter-wiki-creature-infoboxes.txt`).

## 1. What the port supports today (exhaustive)

### 1.1 Reachable in the Native950 client

Exactly **one** Hunter method is reachable: **net-and-jar catching of butterflies and implings.**

`game/com/rs/game/player/client/Native950Hunter.java` (93 lines)

* Entry points: `Native950Interactions.npcSkill` → `Native950Hunter.isCatchable(npc, option)` →
  `start(player, npc, option)`; backpack `"Release"` → `Native950Hunter.release`;
  backpack `"Loot"` → `Native950Implings.loot`.
* Constants: butterfly jar `10012`, butterfly net `10010`, magic butterfly net `11259`,
  catch animation `6606`, butterfly respawn `30` ticks, impling respawn `100` ticks.
* Requirements checked before every commit: NPC option 1 is literally `"Catch"` in the 950 menu;
  `FlyingEntities.forNPCId` row exists and is pinned; player Hunter level ≥ row level; weapon slot
  holds `10010` or `11259`; one empty jar (`10012` butterflies / `11260` implings) in the backpack;
  `Native950Skilling.canExchange` has room. Movement/controller/combat/reach gates come from
  `Native950ThievingHunterAssets.ready/npcCurrent/npcReach`.
* Timing: `setActionDelay(p, 2)` then one `processWithDelay` resolution; `stop()` sets delay 1.
* Success formula (**invented — no wiki formula exists**):
  `chance = clamp(5, 95, 35 + max(0, level − required)·2 + (magicNet ? 15 : 10))`, rolled against
  `random(100)`. Identical to the 910 `FlyingEntityHunter.isSuccessful` with
  `DynamicFormula·5` (magic net 3 → +15, normal net 2 → +10, hands 1 → +5).
* Reward: exactly one filled jar, `Skills.addXp(HUNTER, row.getRsExperience())`,
  `addCreaturesCaught()`, then `Native950World.respawnCapturedButterfly`.
* `release(player, slot, itemId, 1)`: exact-slot exchange of a filled butterfly jar for `10012`,
  no XP. Rejects implings, stacked/charged/attributed items.
* `itemEntry(id)`: admits `10010`/`11259` as Wield (slot 3, option 2) and each filled jar as
  `Release` (option 1 butterflies) / `Loot` (option 3 implings); rejects any stackable, certed,
  lent, bound or shard-template item.

`game/com/rs/game/player/client/Native950Implings.java` (115 lines)

* Pin store `resources/native950/impling-assets-950.properties` (258 `item.*`, 12 `npc.*`,
  1 `sequence.6606`; index 19/8 items, 18/7 NPCs, 20/7 sequences).
* `loot(player, slot, id, 3)`: rarity roll over 1000 — `<600` rarelyCommon, `<900` common,
  `<998` rare, else extremely rare; empty tiers fall back to the next populated lower tier;
  one row, quantity `1 + random(row.amount)`; 1-in-4 jar shatter (jar not returned) with a
  non-lethal `5 + random(10)` hit; Spirit impling adds one charm from `{12158,12159,12160,12163}`
  on a 1-in-2 roll. Single atomic `Native950Skilling.exchangeSlot`.

`content/com/rs/game/player/actions/hunter/FlyingEntityHunter.java` — the data table
(`FlyingEntities` enum): 12 implings + 4 butterflies, each `(npcId, jarItemId, puroXp, gielinorXp,
level, 4 loot tiers)`. **All 16 level/XP pairs match the current wiki** (see §2).

World population: `Native950SkillNpcPopulation.candidate` whitelists NPC ids that may spawn from
`data/npcs/spawns.json` outside the configured region scope. For Hunter that is butterflies
`5082`–`5085` plus every `FlyingEntities` impling. `Native950World.spawnRegion` then requires
`hasOption("Catch")` + `Native950Hunter.supports(...)` + a free floor tile.

Tests/acceptance already present: `Native950ThievingHunterAcceptance`,
`Native950ImplingsAcceptance`, `Native950NpcSkillsAcceptance` (Hunter branch),
`tests/modern947/Native950ImplingsTest.java`, `tests/modern947/Native950ThievingHunterTest.java`.

### 1.2 Present in the 910 source but **unreachable** from a Native950 client

| 910 class | What it implements | Why it is dead in 950 |
|---|---|---|
| `content/.../hunter/TrapAction.java` (490 lines) | bird snare, box trap, deadfall/boulder trap, marasamaw plant; 25 `HunterNPC` rows | Only entered from `core/.../ObjectHandler.java:3545` and `core/.../InventoryOptionsHandler.java:5653`. Native object clicks go through `Native950Interactions.skillOption` (line 772), which has **no** Hunter branch; native backpack clicks go through `Native950Interactions.backpack`, which has no `"Lay"` branch and ends at `reject("The Lay action for Box trap has not been ported yet")`. |
| `npc/.../others/HunterTrapNPC.java` (212 lines) | the catch tick: 1-in-25 per tick within 4 tiles, 5/6/7/8/10-tick capture sequence, `ratio = ((trapLevel+20)/lureLevel)·hunterLevel` vs `random(95)`, bait consumption, failed-trap morph | Constructed only by `World.spawnNPC` (`game/com/rs/game/World.java:686`). Native creatures are made by `NPC.createNative950` (plain `NPC`) inside `Native950World.spawnDataNpc`, and native NPCs tick through `processNative950Movement()` (`Native950World.java:1033`), never `processNPC()`. So no native NPC can ever trip a trap. |
| `game/.../controllers/Falconry.java` (201 lines) | falconry controller | Reached only from `ObjectHandler:4159` / `ControllerHandler`; no native route, and native players do not run the legacy controller entry. |
| `content/.../hunter/JadinkoCatch.java`, `HunterContractList`, `ProteanHunter`, `HunterKit`, `PuroPuro`, `Big Chinchompa`, `DungeoneeringTraps`, `MastyxTrap` | jadinko bookkeeping, skilling contracts, protean traps, lunar kit, Puro-Puro, minigames, Daemonheim | No native route. Out of ordinary-training scope except where noted below. |
| `game/.../dialogue/impl/skillingteleports/HunterTeleportsD.java` | Hunter teleport menu (Falconry / Feldip / Puro-Puro / Isafdar) | Legacy dialogue; `Native950DevelopmentCommands` has no `;;nxt` Hunter destination. |

`TrapAction.getSkillChompa` **is** reachable (Mining/Fishing/Woodcutting/Divination read it for the
skillchompa speed bonus), but skillchompas themselves cannot be caught, so the bonus is unobtainable.

### 1.3 Cache identities the port already pins

`resources/native950/thieving-hunter-assets-950.properties` (267 pins) covers the four butterfly
NPCs `5082`–`5085`, items `10010`, `10012`, `10014`, `10016`, `10018`, `10020`, `11259` and
sequence `6606`. `impling-assets-950.properties` covers the 12 impling NPCs, their jars and 258
loot items. **No trap item, trap object, bait item, kebbit, chinchompa, salamander or skillchompa
identity is pinned anywhere.**

## 2. (A) Inaccuracies

Severity: **high** = wrong reward/level on a path a player can reach, or an id that resolves to the
wrong creature; **medium** = wrong number on a path that is currently dead but will be revived by
this pass; **low** = cosmetic/robustness.

### 2.1 Hunter XP tables — the 910 `TrapAction.HunterNPC` rows carry **Old School** values

The five bird-snare rows and two deadfall rows in `TrapAction` are the OSRS numbers, not RS3.
(The RS3 bird XP additionally changed on 16 February 2026; both the 2024/950-era value and the
current wiki value are given so the implementer can make an explicit choice. The brief makes the
wiki authoritative where the cache stores nothing, and Hunter XP is not a cache value — so the
**current wiki value is the target**.)

| Creature / method | Code value (`TrapAction.HunterNPC`) | Current wiki value | Pre-16-Feb-2026 wiki value | Wiki page | Severity |
|---|---|---|---|---|---|
| Crimson swift (bird snare) | level 1, **34 xp** | 1, **22** | 20 | `Crimson swift`, `Template:Bird Snare Table` | medium |
| Golden warbler | 5, **48** | 5, **41** | 39 | `Golden warbler` | medium |
| Copper longtail | 9, **61** | 9, **55** | 34 | `Copper longtail` | medium |
| Cerulean twitch | 11, **64.5** | 11, **61** | 56 | `Cerulean twitch` | medium |
| Tropical wagtail | 19, **95.8** | 19, **100** | 170 | `Tropical wagtail` | medium |
| Wimpy bird | 39, 167 | 39, 167 | — | `Wimpy bird` | ok |
| Wild kebbit (deadfall) | 23, 128 | 23, 128 | — | `Wild kebbit` | ok |
| Barb-tailed kebbit | 33, **168** | 33, **93** | — | `Barb-tailed kebbit` | medium |
| Prickly kebbit | 37, **204** | 37, **155** | — | `Prickly kebbit` | medium |
| Diseased kebbit | **level 44**, 200 | **level 48**, 200 | — | `Diseased kebbit` | medium |
| Sabre-toothed kebbit | 51, 200 | 51, 200 | — | `Sabre-toothed kebbit` | ok |
| Ferret (box trap) | 27, **115** | 27, **115.2** | — | `Ferret (Hunter)` | low |
| Gecko / Raccoon / Monkey (box trap) | 27, 100 | 27, 100 (+ Summoning 10 / 80 / 95) | — | `Template:Box Trap Table` | ok (level), see §3 for the missing Summoning gate and banana bait |
| Chinchompa (box trap) | 53, 198.4 | 53, 198.4 | — | `Chinchompa (Hunter)` | ok |
| Carnivorous chinchompa | 63, **265** | 63, **230.5** | — | `Carnivorous chinchompa` | medium |
| Pawya | 66, 400 | 66, 400 | — | `Pawya` | ok |
| Grenwall | 77, **1100** | 77, **726** | — | `Grenwall` | medium |
| Cobalt skillchompa | 27, **80.7** | 27, **121** | — | `Cobalt skillchompa (Hunter)` | medium |
| Viridian skillchompa | 46, **119** | 46, **176** | — | `Viridian skillchompa (Hunter)` | medium |
| Azure skillchompa | 68, **178** | 68, **199** | — | `Azure skillchompa (Hunter)` | medium |
| Crimson skillchompa | 89, **382** | 89, **309** | — | `Crimson skillchompa (Hunter)` | medium |
| Crystal skillchompa | 97, **476** | 97, **410** | — | `Crystal skillchompa (Hunter)` | medium |
| Common jadinko (marasamaw) | 70, **350** | 70, **200** (Anachronia variant: level 80) | — | `Common jadinko` | medium |
| Igneous jadinko | 74, **465** | 74, **500** (Anachronia 84) | — | `Igneous jadinko` | medium |
| Cannibal jadinko | 75, **475** | 75, **510** (Anachronia 85) | — | `Cannibal jadinko` | medium |
| Aquatic jadinko | 76, **475** | 76, **570** (Anachronia 86) | — | `Aquatic jadinko` | medium |
| Amphibious jadinko | 77, **485** | 77, **450** (Anachronia 87) | — | `Amphibious jadinko` | medium |
| Carrion jadinko | 78, **505** | 78, **635** (Anachronia 88) | — | `Carrion jadinko` | medium |
| Draconic jadinko | 80, **525** | 80, **554** (Anachronia 90) | — | `Draconic jadinko` | medium |
| Saradomin jadinko | 81, **600** | 81, **453** | — | `Saradomin jadinko` | medium |
| Guthix jadinko | 81, **600** | 81, **453** | — | `Guthix jadinko` | medium |
| Zamorak jadinko | 81, **600** | 81, **453** | — | `Zamorak jadinko` | medium |

### 2.2 Wrong 950 cache identities in `TrapAction`

| Code | Value used | 950 cache says (probe `reports/hunter-probe-950-identities.txt`) | Correct id | Severity |
|---|---|---|---|---|
| `HunterNPC.DRACONIC_JADINKO` npcId | `13796` | `13796 = "Carrion jadinko"` | `13131` (Herblore Habitat set) or `13793` (second set) — both decode as `Draconic jadinko` in `dumps/npcs.txt` | high |
| `Traps.MARASAMAW_FAILS` key for Draconic | `13796 → 56812` | same mix-up | rekey to the Draconic id | high |
| `HunterNPC.GECKO` npcIds | `{7289, 7290, 7291, 7292}` | `7291 = "Wolf"` (combat level 35, options `[null, Attack, Mark, …]`) | `{7289, 7290, 7292}` | high |
| `HunterNPC.MONKEY` box-trap object | `28557` (shared with `GREY_CHINCHOMPA`) | `28557` is a valid `Shaking box`, but sharing it with the chinchompa row makes `TrapAction.isTrap` resolve monkeys to chinchompas first (enum order) | give monkeys their own `Shaking box` morph (`28925`–`28927` are free `Shaking box` ids in 950) | medium |
| `HunterNPC.CARRION_JADINKO` / `GUTHIX_JADINKO` ids array | length 3 (`{56819, 65535, -1}`) where every other jadinko row is length 4 | `TrapAction.sendTrapAction` reads `ids[i]` from index 3 — a length-3 array silently skips the legacy reward path | pad to length 4 | low |
| `Traps.BOX` / `SNARE` / `BOULDER_TRAP` object morphs | `19187/19192`, `19175/19174`, `19205/19206/19219` | **all correct in 950** (`Box trap [Dismantle, Investigate]` / `[Rebuild, …, Dismantle]`; `Bird snare [Dismantle, Investigate]` / `[Reset, …, Dismantle]`; `Boulder [Set-trap]`, `Deadfall [Dismantle, Investigate]`) | — | ok |
| Deadfall kebbit catch morphs | `19215` for wild/barb/prickly/diseased, `19216` for sabre-toothed | `19215`–`19218` are all `Boulder [Check]` in 950 | acceptable; retail uses a distinct morph per kebbit but the cache does not name which | low |

### 2.3 Mechanics that are wrong or missing on the reachable path

| Item | Current behaviour | Wiki | Wiki page | Severity |
|---|---|---|---|---|
| Butterfly / impling catch chance | `35 + (lvl−req)·2 + net bonus`, clamped 5..95 | No published formula. Wiki documents only the modifiers: hunter's outfit +5 %/+7 % success, camouflage/hunter gear raises success, bait raises success, torch smoking raises success, Hunter potion is an invisible boost | `Hunter`, `Hunter training` §Useful equipment | low (approximation — must be declared, not "fixed") |
| Barehanded butterfly / impling catching | not implemented | Ruby harvest 80 Hunter/75 Agility → 276 Hunter + 50 Agility XP; Sapphire glacialis 85/80 → 318 + 70; Snowy knight 90/85 → 355 + 100; Black warlock 95/90 → 475 + 125; implings barehanded at any level (Agility raises success) | `Ruby harvest`, `Sapphire glacialis`, `Snowy knight`, `Black warlock`, `Implings` | medium |
| Impling jar break | flat 25 % | Wiki does not publish a rate; the 910 25 % is retained deliberately | `Impling jar` | low (declared approximation) |
| Butterfly respawn | 30 ticks (18 s) | not published | — | low |
| `Native950Hunter.itemEntry` rejects every stackable item | box trap, bird snare, rabbit snare, clockwork box trap and marasamaw plant are all `stackable = 1` in 950 | — | probe `reports/hunter-probe-950-identities.txt` | medium — the guard must not be reused for trap items |
| `TrapAction.getMaximumTrap` | `≥80→5, ≥60→4, ≥30→3, else 2`; `if (!trap.isItem()) return 1` | exactly matches the wiki table (1→2, 30→3, 60→4, 80→5; deadfall always 1); Volcanic trapper outfit adds +1 | `Hunter` §Multiple traps | ok |
| `TrapAction.start` trap-count check uses `== maxAmount` | a player over the cap (e.g. after a perk expires) can keep laying | should be `>=` | — | low |
| `TrapAction.getLogsId` | picks the first of a fixed 15-id log list, defaults to `1511` even when absent | "any log (lower level logs will be used first)" and a knife (toolbelt counts) | `Deadfall trapping`, `Pitfall trapping` | medium |
| Deadfall requires a knife | not checked at all | knife required (toolbelt counts) | `Deadfall trapping` | medium |
| Bait | only Pawya (`5972` papaya) and Grenwall (`12535` raw pawya meat) in `HunterTrapNPC.getRequiredBait` | full bait table, see §3.3 | `Hunter` §Bait, `Template:Box Trap Table` | medium |
| `HunterTrapNPC` success formula | `((trapLevel + 20)/lureLevel)·hunterLevel ≥ random(95)` | invented; no wiki formula | — | low (declared approximation) |
| `HunterTrapNPC` capture rate | 1-in-25 per tick within 4 tiles | not published | — | low |

## 3. (B) Missing content

Feasibility: **data** = new rows on an existing code path; **code** = moderate new logic on
existing surfaces (router branch, new `Native950*` class, `worldTick` hook); **system** = needs an
unbound interface, instancing, or a subsystem this port does not have.

Priority: **high** = required for a normal 1→99 progression; **medium**; **low**.

### 3.1 The structural gap (blocks everything below)

| # | Missing | Feasibility | Priority | Notes |
|---|---|---|---|---|
| B1 | Backpack `"Lay"` routing for trap items | **code** | **high** | `Native950Interactions.backpack` needs one branch, exactly like the existing `"Loot"`/`"Release"` branches (`Native950Interactions.java:1538-1547`). The cache already publishes `Lay` as inventory option 1 on `10006`, `10008`, `10031`, `19965`, `37775`, `60739`, and `Native950ItemCatalog.withCacheOptions` already hands the client the cache option list, so no catalog change is needed. |
| B2 | Object routing for laid traps | **code** | **high** | `Native950Interactions.skillOption` (line 772) needs a `Native950HunterTraps.handles(object, option)` term. Options to accept, all confirmed present in 950: `Check`, `Dismantle`, `Investigate`, `Reset`, `Rebuild`, `Set-trap`, `Set trap`, `Pick`, `Flush`, `Deactivate`, `Retrieve`, `Inspect`, `Search`, `Trap`, `Jump`. |
| B3 | A native trap tick (creature walks into trap, springs it, morphs the object) | **code** | **high** | `HunterTrapNPC` cannot run: native NPCs are plain `NPC` objects created by `NPC.createNative950` and ticked by `processNative950Movement()`. The hook is one line in `Native950World.worldTick()` immediately after the NPC movement loop (`Native950World.java:1029-1033`), calling a new `Native950HunterTraps.tick(npcs)`. |
| B4 | Player-owned trap objects with a lifetime | **code** | **high** | `World.spawnObject` + `Region` already publish to every viewer through `Native950ObjectsView.refresh` (world-global mutation ledger), and `WorldTasksManager` already owns lifetimes elsewhere in the native layer (`Native950Firemaking`). Ownership can reuse `content/.../OwnedObjectManager` (`addOwnedObjectManager(player, WorldObject[], long[])`, `isPlayerObject`, `convertIntoObject`, `getObjectsforValue`) — it is plain server-side bookkeeping with no legacy packet dependency. |
| B5 | Cache pins for everything Hunter beyond butterflies/implings | **data** | **high** | New `resources/native950/hunter-fourthpass-950.properties` (never touch the two existing pin files). All ids below were decoded and hashed by `Native950HunterAuditProbe2`; the pins are already in `reports/hunter-probe-950-identities.txt`. |

### 3.2 Methods, in the order a 1→99 account needs them

All ids below are confirmed present in the 950 cache. "Spawns" is the count of usable rows already
in `data/npcs/spawns.json` (world-scan and spawn counts in §5).

| # | Method / creatures | Levels | Feasibility | Priority | Cache evidence |
|---|---|---|---|---|---|
| B6 | **Bird snaring** — crimson swift 1, golden warbler 5, copper longtail 9, cerulean twitch 11, tropical wagtail 19, wimpy bird 39 | 1–39 | **code** (B1–B4) + **data** | **high** | item `10006 Bird snare [Lay]`; objects `19175` laid, `19174` failed, `19178/19180/19182/19184/19186/28930` `Bird snare [Check]`; anims `5171/5172`; NPCs `5072/5073/5074/5075/5076/7031`; **114 world spawns already present** |
| B7 | **Box trapping** — ferret 27, gecko 27 (Summoning 10), raccoon 27 (Summoning 80), monkey 27 (Summoning 95, banana bait), cobalt skillchompa 27, viridian 46, chinchompa 53, carnivorous chinchompa 63, pawya 66, azure 68, grenwall 77, crimson 89, crystal 97 | 27–97 | **code** + **data** | **high** | item `10008 Box trap [Lay, Craft]`; objects `19187` laid, `19192` failed, `Shaking box` `19189/19190/19191/28557/28558/28925-28929/91230-91233/97413`; NPCs `5081/7289/7290/7292/6997/7275/7276/6944/7228-7236/19440-19443/24807/5079/5080/7012/7010`; **~200 world spawns present** |
| B8 | **Deadfall trapping** — wild kebbit 23, barb-tailed 33, prickly 37, diseased 48, sabre-toothed 51 | 23–51 | **code** + **data** | **high** | `Boulder 19205 [Set-trap]` ×90 placements (Piscatoris, Feldip, Rellekka, Oo'glog) and `Boulder 28935 [Set-trap]` ×10 (Feldip/Oo'glog — **not in the 910 source**); `Deadfall 19206 [Dismantle, Investigate]`, `19219` collapsed, `Boulder 19215-19218 [Check]`; NPCs `5089/5088/5086/7039/5087`; **102 spawns present** |
| B9 | **Net trapping** — green salamander 29 (76 xp), squirrel 29 (29 xp, Summoning 60, nuts required), orange salamander 47 (204), penguin 50 (250), red salamander 59 (224), black salamander 67 (517), yellow salamander 86 (450) | 29–86 | **code** + **data** | **high** | `Young tree [Set-trap]` `19652` ×10 (Uzer), `19663` ×8 (Canifis), `19671` ×18 (Boneyard), `19679` ×81, `28564` ×44, `114091` ×18; `Net trap` `19651/19665/19673/19681` laid, `19654/19659/19667/19675` `[Check]`, `19656/19661/19669/19677` `[Dismantle]`; anims `5267-5271`; needs `954 Rope` + `303 Small fishing net` in the **backpack** (toolbelt must not count); NPCs `5114/5116` have spawns, `5115/5117/26576/5428` do not |
| B10 | **Rabbit snaring** — white rabbit 27 (144), jackalope 32 (202) | 27–32 | **code** + **data** | **medium** | item `10031 Rabbit snare [Lay]`; objects `19333` laid, `19334 Broken snare`, `19335 [Check]`, `19337 Rabbit burrow [Flush]` ×30 (Piscatoris), `136978 Jackalope burrow [Flush]` ×16 (Havenhythe); needs `10029 Teasing stick` or a caught ferret; own trap-count table (27→2, 30→3, 60→4, 80→5) |
| B11 | **Tracking** — polar kebbit 1 (17.5), common kebbit 3 (41), feldip weasel 7 (54.5), desert devil 13 (93), penguin 45 (250), razor-backed kebbit 49 (470) | 1–49 | **code** | **medium** | `Burrow [Inspect]` `19438/19439/19440/19492/19493/19494` (Piscatoris), `19552/19553` (Uzer), `19593/19594` (Feldip); search scenery `Bush 19427/19428/19429`, `Disturbed sand 19430`, `Snow drift 19435`, `Cactus 19388/19389`, `Rockslide 19390/19393/19396/19397/19400/19402`, `Jungle plant 19403/19404/19405`, `Tunnel 19419/19420`, `Hole 19640/19641`, `Hollow log 36688/36689/36690`; tool `10150 Noose wand [Wield, Add to tool belt]`; **the creature NPCs have no spawns — the catch is an object interaction, not an NPC catch, so none are needed** |
| B12 | **Falconry** — spotted kebbit 43 (42), dark kebbit 57 (99), dashing kebbit 69 (156) | 43–69 | **code** | **medium** | `Matthias 5092/5093 [Talk to, ·, Falconry]` (one spawn at 2375,3607), `Gyr Falcon 5094/5095/5096 [Retrieve]`, gloves `10023/10024 Falconer's glove [Wear]`, NPCs `5098 Spotted [Catch]` ×7, `5099 Dark [Catch]` ×7, `5100 Dashing [Catch]` ×3 — **all already spawn**, and the NPCs already carry a literal `Catch` option, so this is the cheapest new method after B6 |
| B13 | **Missing implings** — pirate 76 (350/497), divine 79 (375/520), zombie 87 (412/585), crystal 95 (820/820), ghost 68 (442/442) | 68–95 | **data** | **medium** | NPCs `7845/14932/7902/20102/30175`, all `[Catch, …]`; jars `13337/31335/15515/32272/55195`, all `[·, ·, Loot, ·, Destroy]`; only `7845` has a world spawn (1 row). Adding rows to `FlyingEntities` + the pin file is enough for `;;npc` testing |
| B14 | **Missing butterflies** — charming moth 88 (barehanded 570 Hunter + 90 Agility), Guthixian butterfly, golden butterfly | 88+ | **data**/**code** | **low** | NPCs `23139 Charming moth [Catch]`, `17129 Guthixian butterfly [Catch]`, `26944 Golden butterfly [Catch]`; no jars, no spawns; charming moth needs barehanded catching (B18) |
| B15 | **Marasamaw plant / jadinkos** — 10 Herblore Habitat jadinkos 70–81 | 70–81 | **code** + **data** | **low** | item `19965 Marasamaw plant [Lay]`; `56806 Marasamaw plant [Pick, Investigate]`, `56807-56818 Wilted marasamaw plant`, `56819-56828 Shaking marasamaw plant [Check]`; bait `19971 Withered vine`; **no jadinko has a world spawn and the Herblore Habitat region is not populated** |
| B16 | **Magic boxes / imps** — imp 71 (450) | 71 | **code** | **low** | item `10025 Magic box [Activate]`; objects `19223 Magic box [Deactivate, Investigate]`, `19224 Magic box failed`, `19225`, `19226 Magic box [Retrieve]`, `Perch 19220` ×6 and `Occupied perch 19221` ×3 (Piscatoris 9528); bead bait `1470/1472/1474/1476`; rewards `10027/10028 Imp-in-a-box` |
| B17 | **Skillchompa multi-catch** | 27–97 | **code** | **low** | "chance of catching multiple in a single trap, up to 6, higher Agility improves it; guaranteed multiple at 99 Agility" — `Crystal skillchompa (Hunter)` |
| B18 | **Barehanded butterfly / impling catching** | 80–95 | **code** | **medium** | Needs an Agility level gate + Agility XP award alongside the Hunter XP; values in §2.3 |
| B19 | **Clockwork box trap multi-catch** (55→1, 70→3, 95→4, 105→5) | 55+ | **code** | **low** | item `60739 Clockwork box trap [Lay]` exists in 950 |
| B20 | **Tortle trapping** — tortle 90 (329), ornate tortle 96 (698) | 90–96 | **code** + **data** | **low** | item `37775 Tortle trap [Lay]`, objects `104011 [Reset, ·, Dismantle]`, `104012 [Dismantle]`, `104015/104017/104019 [Check]` (3 placements at 1132,7532 — The Arc); NPCs `8959/22997/22998/22999`; no spawns |
| B21 | **Charm sprites** — 72 | 72 | **code** | **low** | NPCs `12342 Gleaelg`, `12343 Tranart`, `12344 Slithtils`, all `[Target]`; tools `19808 Yaktwee stick`, `28084 Enhanced yaktwee stick`; no spawns |
| B22 | **Plover birds / rockodile deadfall** — 73 (578.5) | 73 | **code** + **data** | **low** | `Rockodile 109405 [Set trap]` ×15 (Sophanem 13097), `109407 [Dismantle, Investigate]`, `109411/109412 [Check]`; NPC `24493 Plover bird`, item `40302 Plover bird`; no spawns |
| B23 | **`;;nxt hunter` teleports** | — | **data** | **medium** | `Native950DevelopmentCommands` has no Hunter destination. Verified-clear anchors from the world scan: Piscatoris `2318,3561,0` (boulder), Feldip `2576,2925,0` (boulder), Rellekka `2715,3765,0` (boulder), Uzer `3407,3088,0` (young tree), Canifis `2463,3251,0` (young tree), Piscatoris falconry `2375,3607,0` (Matthias) |
| B24 | **Hunter potion / temporary boosts** | — | **data** | **low** | `9998/10000/10002/10004 Hunter potion (4..1) [Drink]` all decode; invisible boost, does not unlock higher creatures |
| B25 | **Hunter outfits and their success bonus** | — | **data** | **low** | `10035-10071`, `10075` all decode (kyatt/larupia/graahk/camo/spotted/spottier/gloves of silence). Wiki: hunter's outfit +5 %/+7 % success; camouflage gear raises success in the matching area |
| B26 | **Torch smoking (level 39)** | 39 | **code** | **low** | `596 Unlit torch [Light]`, `594 Lit torch`; reduces the player's scent, raising trap success |

### 3.3 Bait table (all ids confirmed in the 950 cache)

| Creature | Bait item | 950 id | Required? | Wiki page |
|---|---|---|---|---|
| Ferret | Raw meat (raw beef) | `2132` | preferred | `Ferret (Hunter)` |
| Baby monkey | Banana | `1964` | **required** | `Baby monkey (Hunter)` |
| Baby platypus | Smouldering lavender (equipped) | `12579` | **required** | `Template:Box Trap Table` |
| Cobalt/viridian/azure/crimson/crystal skillchompa, chinchompa | Spicy tomato | `9994` | preferred | `Template:Box Trap Table` |
| Carnivorous chinchompa | Spicy minced meat | `9996` | preferred | `Carnivorous chinchompa` |
| Pawya | Papaya fruit | `5972` | **required** | `Pawya` |
| Grenwall | Raw pawya meat | `12535` | **required** (unless medium Tirannwn achievements) | `Grenwall` |
| Wild kebbit, sabre-toothed kebbit | Raw meat | `2132` | preferred | `Deadfall trapping` |
| Barb-tailed kebbit | Raw rainbow fish | `10138` | preferred | `Barb-tailed kebbit` |
| Prickly kebbit | Barley | `6006` | preferred | `Prickly kebbit` |
| Diseased kebbit | Fever grass | `12574` | preferred | `Diseased kebbit` |
| Wimpy bird | Smouldering tansymum | `12580` | preferred | `Wimpy bird` |
| Penguin (net/deadfall/box) | Raw cod | `341` | preferred | `Penguin (Hunter)` |
| Baby squirrel | Nuts | `12130` | **required** | `Net trapping` |
| Green / orange / red / black salamander | Guam / Marrentill / Tarromin / Harralander tar | `10142` / `10143` / `10144` / `10145` | optional | `Net trapping` |
| Jadinkos | Withered vine | `19971` | preferred | `Jadinkos` |
| Imp | Black / red / white / yellow bead | `1474` / `1470` / `1476` / `1472` | preferred | `Magic box` |
| Whirligigs | Roses / irises / hydrangeas / hollyhocks / golden roses | `52807`/`52829`/`60265`, `52808`/`52830`/`60266`, `52809`/`52831`/`60267`, `52810`/`52832`/`60268`, `52811`/`52833`/`60269` | **required** | `Hunter training` |

## 4. (C) Out of reach — flagged, not to be built

| # | Retail content | Concrete blocker |
|---|---|---|
| C1 | **Pitfall trapping** — spined larupia 31 (165), horned graahk 41 (231), sabre-toothed kyatt 55 (315) | The full world scan of 10,332 regions found **zero** placements of `19227 Pit`, `19228 Spiked pit` or any `Collapsed trap` (`19229`, `19231`–`19236`), and no object anywhere in the world has a `Trap`/`Build` menu that could be a pitfall hotspot (`hunter-anchorscan.log`, 25 distinct anchors, none a pit). A tile-box dump of the Feldip larupia area (`2535,2895`–`2570,2925`) shows the hotspots exist only as **unnamed, option-less type-22 decor pairs** `19292/19293`, `19308/19309`, `19324/19325` — the 950 cache gives them no menu at all, so the client cannot send a click for them. Building a pit therefore needs a hand-authored hotspot tile list plus an invented interaction; both are outside "use the real 950 identities". The three NPCs (`5104`, `5105`, `5103`, each `[Tease]`, 7 / 4 / 0 spawns) and the fur rewards all exist, so this is the single biggest genuinely unreachable ordinary method. |
| C2 | **Whirligigs** — plain 16 (20), gliding 30 (100), swift 50 (180), hasty 70 (300), speedy 90 (500), dazzling 20 (100) — the modern main 30→99 training route | The six NPCs (`28727`–`28732`, all `[Catch]`), the six shells (`52795`–`52800`) and all five flower baits decode in 950, but **no whirligig has a spawn row** in `data/npcs/spawns.json` and the Het's Oasis wiki pages carry no `LocLine` coordinates, so spawn positions would have to be invented. Reachable only through `;;npc`. Also needs the flower-picking loop and the Het's Oasis scarab/crocodile framework. |
| C3 | **Big Game Hunter** (75–110) and **Havenhythe Big Game Hunter** (96–110+) | Instanced boss-mechanic activity; no instancing in this port. |
| C4 | **Birdhouses** (Havenhythe, 5–110) | `136849 Birdhouse plot [·, ·, Build]`, `136850`–`136852 Birdhouse` decode, but the world scan found **zero** plot placements — the Havenhythe birdhouse map is not in the 950 map data. |
| C5 | **Puro-Puro / Impetuous Impulses** (Puro-Puro XP column of every impling) | Needs the maze controller, wheat-trampling and the Puro-Puro instance; `PuroPuro` exists in the 910 source but has no native route. `Native950Hunter` therefore always uses `getRsExperience()`, which is the correct Gielinor value. |
| C6 | **Daemonheim mastyx trapping** (1–99 parallel track) | Dungeoneering instancing. |
| C7 | **Big Chinchompa / soporith moths**, **Scarab catching** (Het's Oasis, 16), **Kami** (90/95), **Spirit moths**, **Protean traps**, **Skilling contracts**, **Dinosaur hunting (Anachronia)** | Minigame / D&D / activity frameworks with no native route; Anachronia jadinko and dinosaur spawns are absent from the world data. |
| C8 | **Fungal spore / enriched fungal spore** (79/92, the top XP route) | `52325`/`52327` decode, but the method is part of the Anachronia big-game-hunter loop (C3). |
| C9 | **Falcon rental fee, glove lending and the "both hands free" rule** | The glove is a worn item (`10023/10024`, slot 3) so the equip half is fine, but renting requires a `Native950Dialogues` shop/rental flow with a coin charge; classify the rental as **code**, the 500 gp fee as trivial — only the "arctic/desert/jungle/volcanic trapper arms are an exception" rule needs the trapper-arms items, which are not in the audit's pin set. |
| C10 | **Volcanic trapper outfit +1 trap**, **Hunter cape perk**, **Ace pet** | Cosmetic/reward systems outside ordinary training. |
| C11 | **Snow impling** (level 1, 10 xp) | NPC `8815 Snow impling` has **no menu options at all** in 950 (`[null × 5]`), and jar `56171` carries `Loot` in option **1**, not 3. It is a seasonal event creature; there is nothing to click. |

## 5. World data (`data/npcs/spawns.json`, 9,092 rows)

608 rows are Hunter creatures. Counts and regions that matter for the plan:

| Creature | NPC id | Spawns | Regions (sample tile) |
|---|---|---|---|
| Crimson swift | 5073 | 48 | 10284/10285 (2588,2879) |
| Golden warbler | 5075 | 3 | 13616 (3402,3089) |
| Copper longtail | 5076 | 14 | 9271/9272 (2310,3581) |
| Cerulean twitch | 5074 | 7 | 10810/10811 (2722,3784) |
| Tropical wagtail | 5072 | 27 | 9772/10029/10030 (2526,2928) |
| Wimpy bird | 7031 | 15 | 9771/10283/10284 (2588,2801) |
| Wild kebbit | 5089 | 20 | 9271 (2315,3523) |
| Barb-tailed kebbit | 5088 | 42 | 10029/10285 (2538,2889) |
| Prickly kebbit | 5086 | 20 | 9272 (2321,3593) |
| Diseased kebbit | 7039 | 10 | 9772/10283/10284 (2589,2808) |
| Sabre-toothed kebbit | 5087 | 10 | 10810/10811 (2715,3778) |
| Ferret | 5081 | 9 | 9270/9271 (2318,3501) |
| Chinchompa | 5079 | 22 | 9271/9272/9527 (2323,3538) |
| Carnivorous chinchompa | 5080 | 42 | 9772/9773/10029/10030/10285 (2557,2915) |
| Pawya | 7012 | 24 | 5192/9009 (1313,4655) |
| Grenwall | 7010 | 23 | 5192/9009 (1315,4640) |
| Gecko | 7289/7290/7292 | 6 | 11311/11312/11567 |
| Baby raccoon | 6997/7275/7276 | 5 | 11826 (3007,3261) |
| Baby monkey | 6944/7228 | 10 | 11311/11312/11568 |
| Cobalt skillchompa | 19440 | 18 | 9783 (2463,3540) |
| Viridian skillchompa | 19441 | 19 | 14133/14645 (3561,3421) |
| Azure skillchompa | 19442 | 20 | 10812 (2739,3845) |
| Crimson skillchompa | 19443 | 22 | 12588 (3154,2860) |
| Crystal skillchompa | 24807 | 11 | 8497/8498 (2167,3193) |
| Orange salamander | 5114 | 5 | 13616 (3405,3089) |
| Black salamander | 5116 | 7 | 13113 (3291,3675) |
| Spotted / dark / dashing kebbit | 5098/5099/5100 | 7 / 7 / 3 | 9527/9528 |
| Matthias | 5093 | 1 | 9528 (2375,3607) |
| Spined larupia / horned graahk | 5104 / 5105 | 7 / 4 | 10029,10285 / 11054,11055 |
| Butterflies | 5082/5083/5084/5085 | 36/8/6/42 | already spawning |
| Implings | 1028–1035, 6053, 7845, 7903 | 16 total | already spawning |

**No spawns at all:** red salamander `5115`, green salamander `5117`, yellow salamander `26576`,
penguins `5428/5429/5430`, squirrel `3283`, platypus `7015`, polar kebbit `15749`,
plover bird `24493`, jackalope `15785`, tortles `8959/22997/22999`, charm sprites
`12342/12343/12344`, whirligigs `28727`–`28732`, charming moth `23139`, all jadinkos,
sabre-toothed kyatt `5103`, imps `708/1531`, and implings `1034/6054/7866/7902/14932/20102/30175`.

`Native950SkillNpcPopulation.candidate` currently admits only butterflies `5082`–`5085` and
implings, so **none of the 400+ existing trap-creature spawns reach the world**.

## 6. (D) Prioritised implementation plan

### Step 1 — Foundation: make traps reachable (required by every later step)

New files (owned by this skill):

* `game/com/rs/game/player/client/Native950HunterTraps.java` — the trap system:
  * `handles(WorldObject, int option)` / `interact(Player, WorldObject, int option)` for laid,
    sprung and collapsed traps;
  * `lay(Player, int slot, int itemId)` for the backpack `Lay` option, including the level gate,
    the trap-count cap (`1→2, 30→3, 60→4, 80→5`; deadfall always 1; rabbit snares 27→2 …), the
    "not on an occupied floor slot" check and the one-tile step-off;
  * `tick(List<NPC>)` — the per-tick creature/trap interaction, called from
    `Native950World.worldTick()`;
  * `verifyCacheBindings()` over the new pin file.
* `game/com/rs/game/player/client/Native950HunterAssets.java` — pin loader/verifier
  (`item`/`npc`/`object`/`sequence`, index-shift pairs 19/8, 18/7, 16/8, 20/7), mirroring
  `Native950ThievingHunterAssets`.
* `resources/native950/hunter-fourthpass-950.properties` — new pins only (do **not** edit
  `thieving-hunter-assets-950.properties` or `impling-assets-950.properties`).
* `resources/native950/hunter-creatures-950.tsv` — one row per creature:
  `name, npcIds, trapKind, level, xp, baitItem, baitRequired, trapObjectLaid, trapObjectFailed,
  trapObjectCaught, catchAnimation, rewards…`, populated from the wiki tables in §2/§3.3 and the
  ids in `reports/hunter-probe-950-identities.txt`.

Minimal edits to shared files (one line / one branch each, no reformatting):

* `Native950Interactions.java:772` `skillOption(...)` — add `|| Native950HunterTraps.handles(object, option)`.
* `Native950Interactions.java` `processSkillApproach()`/the skill dispatch that follows it — add the
  `Native950HunterTraps.interact(...)` call next to the existing `Native950Thieving.isStall` branch.
* `Native950Interactions.java:~1538` `backpack(...)` — add a `"Lay"` branch before the production
  fall-through, mirroring the `"Loot"`/`"Release"` branches.
* `Native950World.java:1029-1033` `worldTick()` — one line `Native950HunterTraps.tick(npcs);` after
  the `processNative950Movement()` loop.
* `Native950SkillNpcPopulation.candidate/verified` — admit the trap-creature NPC ids (verified by
  the new asset class, same shape as the existing `Native950Hunter.supports` branch).
* `Native950Bootstrap` / `Native950CachePreflight` — register `Native950HunterTraps.verifyCacheBindings()`.
* `Native950DevelopmentCommands` — add `;;nxt hunter` (see B23 for the six verified tiles).

Acceptance: new `Native950HunterTrapsAcceptance` (Fixture pattern from
`Native950FarmingConstructionAcceptance`): lay/level-gate/cap/occupied-tile refusal, trap object
appears and is owner-checked, creature springs it, `Check` awards exactly the table XP and rewards,
`Dismantle` returns the trap item, collapse returns nothing, walking cancels, full backpack refuses
before the XP, and a second player cannot check someone else's trap.

### Step 2 — Correct every number already in the tables (Section A)

Edit `content/com/rs/game/player/actions/hunter/TrapAction.java` **only** for the values and ids in
§2.1/§2.2 (or, preferably, move the numbers into `hunter-creatures-950.tsv` and leave the 910 enum
untouched so the merge stays clean). Fix `13796 → 13131` (draconic jadinko), drop `7291` from the
gecko list, give monkeys their own shaking-box morph, pad the two short `ids` arrays, and change
`getTrapsCount(...) == maxAmount` to `>=`.
Add a JUnit test (`tests/modern947/Native950HunterTablesTest.java`) asserting every row's level/XP
against the values in this report.

### Step 3 — Bird snaring + box trapping (levels 1–97, the backbone of the progression)

B6 and B7 on the Step-1 machinery. This alone gives a continuous 1→97 route using spawns that
already exist (114 bird rows, ~200 box rows). Include the bait table (§3.3), the Summoning gates for
gecko/raccoon/monkey, and the skillchompa reward items `31595`–`31598`, `40995`.

### Step 4 — Deadfall + net trapping (fills 23–86)

B8 and B9. Deadfall needs the "any log, lowest first, toolbelt knife" rule and `Boulder 28935` as
well as `19205`. Net trapping needs `954` + `303` in the **backpack** (not the toolbelt) and the
four herb tars as optional bait. Add spawn rows for red/green/yellow salamander and penguin from the
wiki `LocLine` coordinates on `Red salamander (Hunter)`, `Green salamander (Hunter)`,
`Penguin (Hunter)` — cite them in the port report; do **not** invent tiles for creatures whose wiki
page has no `LocLine` block.

### Step 5 — Falconry (43–69) and rabbit snaring (27–32)

B12 is cheap: `5098/5099/5100` already spawn and already carry a `Catch` option, so it needs a
`Native950Falconry` with the glove-equip + both-hands-free rule, `Gyr Falcon 5094-5096 [Retrieve]`
spawn/retrieve, and Matthias's 500 gp rental through `Native950Dialogues`.
B10 needs `Rabbit burrow 19337 [Flush]` + teasing stick `10029`, and its own trap-count table.

### Step 6 — Tracking (1–49) and the remaining implings/butterflies

B11 is an object-only method (burrow `Inspect` → 4–5 scenery `Search` steps → `Attack` with the
noose wand) needing no NPC spawns. B13 adds five impling rows + pins. B18 adds barehanded catching
with the Agility gates and Agility XP.

### Step 7 — Low-priority extras

B15 (marasamaw/jadinkos), B16 (magic boxes), B17 (skillchompa multi-catch), B19 (clockwork box),
B20 (tortles), B21 (charm sprites), B22 (plover birds), B24–B26 (potion, outfits, torch smoking).

### Acceptance checks to add overall

1. `Native950HunterTrapsAcceptance` — Step 1 list above, plus one row per trap kind.
2. Extend `Native950ThievingHunterAcceptance` with the corrected butterfly values (no change
   expected — they already match the wiki) and the new impling rows.
3. `tests/modern947/Native950HunterTablesTest.java` — every level/XP/bait/id row against §2/§3.3.
4. `tests/modern947/Native950HunterTrapCountTest.java` — the 1/30/60/80 cap table, the deadfall
   single-trap rule and the rabbit-snare 27-start table.
5. Re-run `Native950ImplingsAcceptance`, `Native950NpcSkillsAcceptance`,
   `Native950ThievingHunterAcceptance`, `Native950ImplingsTest`, `Native950ThievingHunterTest`
   for regressions, and a full `s4_compile hunter` before the final commit.

### Explicit approximations the implementation must declare

* Trap and catch success formulas: the wiki publishes no formula for any Hunter method. Keep the
  910 curves (`35 + (lvl−req)·2 + netBonus` for netting; `((trapLevel+20)/lureLevel)·level` vs
  `random(95)` for traps) and say so.
* Trap spring rate (1-in-25 per tick within 4 tiles) and trap lifetime (5 min) are invented.
* Impling jar break chance 25 % and butterfly respawn 30 ticks are invented.
* The five bird XP values are the post-16-February-2026 rebalance numbers; the 2024-era (950) values
  were 20/39/34/56/170. Record whichever set is used and why.
