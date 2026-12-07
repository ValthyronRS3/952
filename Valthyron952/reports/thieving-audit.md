# Thieving (skill 17) — fourth-pass gap report

Worktree `temp/skills4/wt/thieving`, branch `skill/thieving`, baseline `c1c2df5`.
This stage is audit only: probes and this report, no gameplay changes.

## 0. How this was produced

Commands (Git Bash, `source <project>/temp/skills4/tools.sh`):

| Command | Output | Result |
|---|---|---|
| `s4_compile thieving` | `out/thieving-compile.log` | exit 0, baseline compiles clean |
| `s4_probe thieving tools/ThievingCacheProbe950.java ThievingCacheProbe950` | `out/thieving-probe.log` (1325 lines) | every 950 NPC with a Pickpocket/Lure/Knock-out option, every object with a thieving option, key items and sequences |
| `s4_probe thieving tools/ThievingAuditSites950.java ThievingAuditSites950 3` | `out/thieving-sites-probe.log` | map objects at every wiki chest/stall coordinate |
| `s4_probe thieving tools/ThievingDefProbe950.java ThievingDefProbe950` | `out/thieving-defs-probe.log` | exact definitions (options, size, transform, varbit) for every candidate object/item/NPC |
| `s4_probe thieving tools/ThievingLootFilterProbe950.java ThievingLootFilterProbe950` | `out/thieving-lootfilter-probe.log` | the values actually in use today, and which loot rows the current filter admits |
| `s4_probe thieving tools/ThievingSiteSweep950.java ThievingSiteSweep950` | stdout | all-plane sweep that resolved the Keldagrim, Wizards' Guild and Cadarn chests the fixed-plane probe missed |
| `tools/ThievingRegionObjectScan950B.java` (prior attempt) | `out/thieving-regionscanB.log` | whole-world placements for the 1346xx/1356xx families (aborted by OOM after ~9000 regions, but it covered every region up to ~45900) |

Wiki pages cached under `temp/skills4/wiki/thieving/` and relied on in this report:
`Thieving`, `Thieving/Level up table`, `Thieving training`, `Calculator:Thieving/Chance`, `Skilling success chance`,
`Template:Thieving chests`, `Template:Pickable Doors`, `Stalls`, `Safecracking`, `Lockpick`, `Stun`, `Blackjacks`,
`Rogues' Den`, `Thieves' Guild`, `Wall safe`, `Gem stall`, `Gem stall (Keldagrim)`, `Lamp stall`, `Silk stall (Menaphos)`,
`Market stall`, `Counter (Gu'tanoth)`, `Zanaris Market seed/spirit/trinket stall`, `Darkmeyer magic/meat/potion stall`,
`Veg stall`, `Vegetable Stalls`, `Bakery Stall`, `Baker's stall (Ardougne)`, `Bakery stall (Keldagrim)`,
`Crafting Stall (Lumbridge)`, `Crafting Stall (Ape Atoll)`, `Crafting stall (Keldagrim)`, `Crafting stall (From Tiny Acorns)`,
`Food Stall`, `General Stall`, `Magic Stall`, `Scimitar Stall`, `Tea stall`, `Silk stall`, `Silver stall`,
`Silver stall (Keldagrim)`, `Spice stall`, `Fur stall`, `Fur stall (Ardougne)`, `Fish stall`, `Fish Stall (Catherby)`,
`Seed Stall`, `Seed Stall (Draynor Village)`, `Wine Stall`, `Crossbow stall`, plus ~96 pickpocket-target pages
(`Man`, `Woman`, `Farmer`, `Guard (Varrock/Falador/Ardougne/Edgeville)`, `Port Sarim guard`, `H.A.M. Member (male/female)`,
`Guard (H.A.M.)`, `Warrior woman`, `Al Kharid warrior`, `Rogue`, `Cave goblin (Dorgesh-Kaan)`, `Master Farmer`,
`Martin the Master Gardener`, `Farmer Rowan/Rachel/Sharon`, `Master Farmer David/Lilah`, `Fremennik citizens`,
`Menaphite marketeer`, `Bandit (Pollnivneach)`, `Bandit (Kharidian Desert Bandit Camp)`, `Knight of Ardougne`, `Watchman`,
`Menaphite Thug`, `Paladin`, `Gnome`, `Gnome child`, `Gnome woman`, `Hero`, `Trader`, `Druid (Garden of Kharid)`,
`Ghotistix`, `Ranger`, `Crux Eqal Knight`, `Trainee archaeologist`, `Archaeologist`, `Wizards' Tower mage`,
`Wizards' Tower master mage`, `Archaeology professor`, `Elven clan worker`, `Waiko islander`, `Cyclops (Cyclosis)`,
`Vyrewatch tither`, `Vyrelord/Vyrelady consumer`, `Goebie scavenger`, `Menaphos market guard`, `TzHaar-Hur trader`,
`Fairy trader`, `Rogue Enforcer`, `Rogue Captain`, `Monkey knife fighter`, `Desert Phoenix`, `Dig Site workman`,
`Gullible tourist`, `Villager`, `Pompous merchant`, `Foppish Pierre`, `Drunken man`, `Coshing volunteer`,
`Pickpocketing volunteer`, `Dairy cow`).
A consolidated wiki/cache/binding cross-reference is at `out/thieving-crossref.txt`.

**Cache probe result on stored values.** The 950 cache stores **no** Thieving level or XP for pickpocket targets, stalls,
chests or doors. Correlating every `clientScriptData` param of 21 pickpocketable NPCs whose wiki Thieving level is known
produced no param that carries the level (only combat params `14`, `26`, `29`, `641`, `2848`, `2865`, plus
`2816/2918/2955` on guards and `3/4/643/965/6594` on the blackjackable Pollnivneach NPCs). `ObjectDefinitions` in this
engine does not even parse the param table (no `clientScriptData` field, no `getCSOpcode`), so no object param can hold a
level either. **Therefore the RS3 wiki is the only source for every Thieving level, XP and respawn number in this report;
the cache supplies identities (ids, names, menu options, sizes, transforms, varbits) only.** No cache-vs-wiki numeric
conflict exists to record.

---

## 1. Exhaustive inventory of what is implemented today

### 1.1 Files and ownership

| File | Role |
|---|---|
| `game/com/rs/game/player/client/Native950Thieving.java` | the whole native skill: `Journey` (pickpocket), `StallAction`, success formula, multi-loot, stun, stall depletion/respawn |
| `game/com/rs/game/player/client/Native950ThievingHunterAssets.java` | shared pin store for Thieving + Hunter; `verified(kind,id)`, `legacyLoot(id)`, `ready()`, `npcCurrent()`, `npcReach()` |
| `resources/native950/thieving-hunter-assets-950.properties` | 481 lines: `format=1`, `revision=950`, 151 `item.`, 73 `npc.`, 73 `npcName.`, 35 `object.`, 35 `objectName.`, 8 `sequence.` SHA-256 pins, plus 69 `pickpocket.<npcId>=<TYPE>` and 35 `stall.<objectId>=<TYPE>` bindings |
| `content/com/rs/game/player/actions/thieving/def/PickPocketableNPC.java` | 910 data enum, 19 groups (ids, thieving/agility level arrays, XP, stun time, stun damage, loot) |
| `content/com/rs/game/player/actions/thieving/def/Stalls.java` | 910 data enum, 16 stall types (objectId, level, loot ids, amount, seconds, XP, replaceObject) |
| `content/com/rs/game/player/actions/thieving/PickPocketAction.java` | original `Action`; every override delegates to `Native950Thieving.Journey` for native players |
| `content/com/rs/game/player/actions/thieving/Thieving.java` | 910 legacy helpers `handleStalls`, `checkGuards`, `pickDoor`, `outfitBoost` — **never reached on the native path** |
| `game/com/rs/game/player/client/Native950Interactions.java` | router: `skillOption` line 787 and `processSkillApproach` line 862 (stalls), `npcSkill` line 882/912/945 (pickpocket) |
| `game/com/rs/game/player/client/Native950ThievingHunterAcceptance.java` | acceptance program (thieving assertions at lines 42–71) |
| `tests/modern947/Native950ThievingHunterTest.java` | JUnit: multi-loot gate, success formula, stall option, respawn conversion |

Boundaries are correct and should be preserved: `ActionManager` owns timing/cancellation, `Skills.addXp` owns XP,
`Native950Skilling.canGiveItems/giveItems` owns atomic inventory, `WorldTasksManager` owns respawn.

### 1.2 Pickpocketing — everything supported today

69 NPC ids are bound onto 15 of the 19 legacy groups. Exact values in use (measured, `out/thieving-lootfilter-probe.log`):

| Group | Bound NPC ids | Thieving levels x1/x2/x3/x4 | Agility x2/x3/x4 | Base XP | Stun (ticks) | Stun damage | Loot rows admitted |
|---|---|---|---|---|---|---|---|
| MAN | 1,2,3,4,5,6,16,24,170 | 1/11/21/31 | 1/11/21 | 12.0 | 2 | 10 | Coins×3 |
| FARMER | 7,1757,1758,1760 | 10/20/30/40 | 10/20/30 | 18.0 | 2 | 10 | Coins×9, Potato seed 5318 |
| FEMALE_HAM | 1715 | 15/25/35/45 | 15/25/35 | 24.0 | 2 | 10 | 24 rows (coins, tinderbox, gems, H.A.M. kit, food…) |
| MALE_HAM | 1714 | 20/30/40/50 | 20/30/40 | 30.0 | 2 | 20 | same 24 rows |
| HAM_GUARD | — (1710–1712 not bound; the real 950 H.A.M. guards are 4307–4311) | 20/30/40/50 | 20/30/40 | 35.0 | 2 | 30 | 24 rows + keys 8866–8869 (all four keys dropped by the filter) |
| WARRIOR | 15,18 | 25/35/45/55 | 25/35/45 | 40.0 | 2 | 20 | Coins×18 |
| ROGUE | 187 | 32/42/52/62 | 32/42/52 | 45.0 | 2 | 20 | Coins×25, Coins×40, Jug of wine, Air rune×2, Iron dagger(p), Lockpick, Egg |
| CAVE_GOBLIN | 5752,5753,5755,5756,5757,5758,5759,5761,5764,5765,5766,5767,5768 | 36/46/56/66 | 36/46/56 | 50.0 | 4 | 10 | 8 rows; Bullseye lantern 4544 dropped by the filter |
| MASTER_FARMER | 2234,2235 | 38/48/58/68 | 38/48/58 | 60.0 | 2 | 30 | 41 seed rows (all admitted) |
| GUARD | 9,32,296,297,298,299,5919,5920 | 40/50/60/70 | 40/50/60 | 70.0 | 2 | 20 | Coins×30 |
| FREMENNIK_CITIZEN | — (2462 not in the 950 pickpocket set; not bound) | 45/55/65/75 | 45/55/65 | 80.0 | 2 | 20 | Coins×40 |
| ARDOUGNE_KNIGHT | 23,26 | 55/65/75/85 | 55/65/75 | 90.0 | 2 | 30 | Coins×50 |
| MENAPHITE_THUG | 1905 | 65/75/85/95 | 65/75/85 | 137.5 | 2 | 50 | Coins×60 |
| PALADIN | 20,2256 | 70/80/90/100 | 70/80/90 | 151.75 | 2 | 30 | Coins×80, Chaos rune×2 |
| MONKEY_KNIFE_FIGHTER | — (13195/13212/13213 not bound) | 70/127/127/127 | 1/1/1 | 150.0 | 2 | 10 | 6 rows; adamant/rune scimitar dropped by the filter |
| GNOME | 66,67,68,168,169,6002 | 75/85/95/105 | 75/85/95 | 198.5 | 2 | 10 | Coins×300, Earth rune, Gold ore, Fire orb, Swamp toad, King worm |
| HERO | 21 | 80/90/100/110 | 80/90/100 | 275.0 | 2 | 40 | 8 rows |
| DESERT_PHOENIX | — (1911 has no Pickpocket option in 950; not bound) | 25/85 | 80 | 26.0 | 2 | 10 | Phoenix feather ×2 rows |
| DWARF_TRADER | 2109–2122,2124,2126 | 90/100/110/120 | 90/100/110 | 556.5 | 2 | 10 | 13 rows; steel/mithril/adamant/rune bars and ores |

Mechanics in use:

* **Start gate** (`Journey.start` / `valid`): player native/active/unlocked/not walking/not teleporting, unchanged controller,
  same origin tile, NPC registered + alive + not in combat, collision-checked adjacency, not under combat, level ≥ `thievingLevels[0]`,
  room in the backpack. Animation 24887/5074/5075/5078 pinned, stun animation 424 pinned. `setActionDelay(2)`.
* **Success roll** (`Native950Thieving.success`) — the unmodified 910 formula:
  `ratio = rand(level+16) / (rand(required+6) + 1);  success ⇔ round(ratio × level) ≥ required / auraMultiplier`.
  The `+16` is the original `+15` ordinary chance plus one; equipment bonuses (gloves of silence, Ardougne cloak, juju)
  are deliberately not applied on the native path.
* **Multi-loot** (`lootMultiplier`): a flat `rand(51) < 5` (≈9.8 %) roll, then the highest tier whose Thieving **and**
  Agility thresholds are met; 1–4 independent uniform draws from the admitted loot list.
* **Failure**: `resolved=true`, animation 424, direct `setHitpoints` damage capped at `hitpoints-1` (never lethal),
  one `Hit` display frame, `p.lock(stunTime)` = 2 ticks for every group except CAVE_GOBLIN (4), message, action stops.
* **Repeat**: on success `finish` returns 2, which with `ActionManager`'s countdown is one attempt every 3 engine ticks.
* **Loot admission** (`legacyLoot`): an item row is kept only if it has a SHA pin *and* `Native950NpcDrops.metadata(id) != null`
  (the 910→950 item identity audit). Rows failing that are silently deleted, which reweights the remaining table.
* **XP**: `Skills.addXp(THIEVING, group base XP)` once per successful attempt, regardless of multi-loot count.

### 1.3 Stalls — everything supported today

35 object ids bound onto 16 legacy types. Values in use (`Stalls` enum + `Native950Thieving.StallAction`):

| Type | Bound object ids | Level | XP | `seconds` | Respawn actually used (`ceil(1500×s/600)` ticks) | Amount roll | Loot ids admitted |
|---|---|---|---|---|---|---|---|
| VEGETABAL | 4706,4708,66696,135636,135638 | 1 | 8.0 | 2.0 | 5 ticks (3.0 s) | 1 | 1957,1965,1942,1982,1550 |
| CAKE | 34384,6163,66692 | 1 | 10.0 | 2.5 | 7 ticks (4.2 s) | 1 | 1891,1897,2309 |
| CRAFTING | 4874,6166,51654,66700 | 5 | 12.0 | 7.0 | 18 ticks (10.8 s) | 1 | 1755,1592,1597 |
| MONKEY_FOOD | 4875 | 5 | 12.0 | 7.0 | 18 ticks | 1 | 1963 |
| MONKEY_GENERAL | 4876 | 5 | 12.0 | 7.0 | 18 ticks | 1 | 1931,2347,590 |
| TEA_STALL | 635 | 5 | 12.0 | 7.0 | 18 ticks | 1 | 712 |
| SILK_STALL | 34383,107479 | 20 | 16.0 | 8.0 | 20 ticks (12.0 s) | 1 | 950 |
| WINE_STALL | 14011,66694 | 22 | 20.0 | 16.0 | 40 ticks (24.0 s) | 1 | 1937,1993,1987,1935,7919 |
| SEED_STALL | 7053,61839,66698,75886 | 27 | 14.0 | 11.0 | 28 ticks (16.8 s) | **1–30** | 5096–5103,5105 |
| FUR_STALL | 4278,34387 | 35 | 30.0 | 15.0 | 38 ticks (22.8 s) | 1 | 6814,958 |
| FISH_STALL | 4277,4705,4707,104420 | 42 | 40.0 | 16.0 | 40 ticks | 1 | 331,359,377 |
| CROSSBOW_STALL | 17031 | 49 | 52.0 | 11.0 | 28 ticks | 1 | 877 only (9420, 9440 dropped by the filter) |
| SILVER_STALL | 6164,34382 | 50 | 54.0 | 30.0 | 75 ticks (45.0 s) | 1 | 442 |
| SPICE_STALL | 34386 | 65 | 81.0 | 80.0 | 200 ticks (120 s) | 1 | 2007 |
| MAGIC_STALL | 4877 | 65 | 100.0 | 80.0 | 200 ticks | **1–30** | 556,557,554,555,563 |
| SCIMITAR_STALL | 4878 | 65 | 100.0 | 80.0 | 200 ticks | 1 | 1323 |

Mechanics: option must be `Steal-from`/`Steal from` at a shape-10/11 object whose id **and** name are pinned; level gate,
reach, controller, origin, combat and depletion checks; animation 881; `setActionDelay(2)`; one uniform item draw;
the object is **removed** (not replaced by the empty variant) and re-spawned by a `WorldTasksManager` task guarded by a
depletion token. There is **no failure chance and no guard reaction** on the native path.

### 1.4 Routing, commands, persistence, tests

* Router: `Native950Interactions.skillOption` (object option) → `Native950Thieving.isStall/startStall`;
  `npcSkill`/`processNpcSkillApproach` → `isPickpocket/startPickpocket`, with native Pickpocket slot 3 mapped to the
  original controller gate Click2.
* Dev commands: `;;npc <id>`, `;;obj <id>`, `;;tele`, `;;nxt level 17 <n>`. **There is no `;;nxt thieving` destination.**
* Persistence: none. Thieving XP/level ride the normal `Skills`/`Native950SkillProgress` snapshot; no thieving-specific
  saved state exists.
* Acceptance `Native950ThievingHunterAcceptance`: asserts ≥60 admitted pickpocket ids and ≥30 stall ids, menu-slot
  classification, repurposed-id refusal, original `PickPocketAction` ownership, first loot + XP, 3-tick auto-repeat,
  cancelled-journey safety, overflow stop, failure/stun without reward, teleport cancellation, full-bag and coin-overflow
  refusals, out-of-reach refusal, removed-NPC safety, Tea-stall reward/depletion/respawn/removal.
* `tests/modern947/Native950ThievingHunterTest.java`: multi-loot thresholds, success formula, stall option strings,
  `1500 × seconds` respawn conversion.

### 1.5 What is not implemented at all

Chests, pickable doors, safes/Safecracking, blackjacking (lure + knock-out), Thieves' Guild (coshing volunteers,
pickpocketing volunteers/trainers, practice chests/doors, hanky points), Pyramid Plunder, Heists, the fresh-target
success-rate system, the stun-dodge item table, the Ardougne-cloak/gloves-of-silence/camouflage bonuses, guard aggression,
stall-owner trade lockout, the 2025 multi-step chest progress bar, the Thieving level-120 content band, and every
pickpocket target group listed in §B.1.

---

## A. Inaccuracies (current value vs wiki value)

Wiki page for every pickpocket level/XP/stun/damage row: `Thieving` (§"Standard pickpocketing targets" DPL table,
cached as `Thieving.tables.txt` table 3) plus the per-NPC page named in the row. Wiki page for every stall row:
`Thieving` §Stalls DPL table (`Thieving.tables.txt` table 9) plus the per-stall page. Severity: **high** = wrong reward
rate or wrong gate on a main training path; **medium** = wrong number a player can measure; **low** = cosmetic.

### A.1 Pickpocketing values

| # | Target group | Current | Wiki | Wiki page | Severity |
|---|---|---|---|---|---|
| 1 | Man / Woman base XP | 12.0 | **8.0** | `Man`, `Woman` | high |
| 2 | Farmer base XP | 18.0 | **14.5** | `Farmer` | high |
| 3 | H.A.M. member (female) base XP | 24.0 | **22.2** | `H.A.M. Member (female)` | medium |
| 4 | H.A.M. member (male) level | 20 | **15** | `H.A.M. Member (male)` | high |
| 5 | H.A.M. member (male) base XP | 30.0 | **22.2** | `H.A.M. Member (male)` | high |
| 6 | H.A.M. member (male) multi-loot levels | 20/30/40/50 | **15/25/35/45** (Agility 15/25/35) | `Thieving` §Pickpocketing multiple loot | medium |
| 7 | Guard (H.A.M.) base XP | 35.0 | **22.2** | `Guard (H.A.M.)` | medium |
| 8 | Warrior woman / Al Kharid warrior base XP | 40.0 | **26.0** | `Warrior woman`, `Al Kharid warrior` | high |
| 9 | Rogue base XP | 45.0 | **12** | `Rogue` | high |
| 10 | Cave goblin base XP | 50.0 | **40.0** | `Cave goblin (Dorgesh-Kaan)` | high |
| 11 | Master Farmer base XP | 60.0 | **43.0** | `Master Farmer` | high |
| 12 | Guard base XP | 70.0 | **46.8** | `Guard (Varrock)` etc. | high |
| 13 | Fremennik citizen base XP | 80.0 | **65.0** | `Agnar`, `Inga`, … | high |
| 14 | Knight of Ardougne base XP | 90.0 | **84.3** | `Knight of Ardougne` | medium |
| 15 | Menaphite Thug base XP | 137.5 | **96.2** | `Menaphite Thug` | high |
| 16 | Paladin base XP | 151.75 | **106.2** | `Paladin` | high |
| 17 | Gnome base XP | 198.5 | **138.8** | `Gnome` | high |
| 18 | Hero base XP | 275.0 | **191.3** | `Hero` | high |
| 19 | Dwarf trader base XP | 556.5 | **389.5** | `Trader` | high |
| 20 | Dwarf trader ×4 multi-loot tier | Thieving 120 / Agility 110 | **N/A** (wiki caps a tier at >105) | `Thieving` §Pickpocketing multiple loot | low |
| 21 | Stun duration, every group | 2 ticks (4 for cave goblins) | **5 ticks (3 s)** for every ordinary target | `Thieving` §Stunning | high |
| 22 | Stun damage model | flat byte (10/20/30/40/50), capped at `hitpoints-1` | **base + 3 % of base life points** (e.g. Man 10+3 %, Menaphite Thug 50+3 %, Rogue Enforcer 200+3 %); H.A.M. 10–30 LP flat; Monkey knife fighter 60 LP flat; Goebie scavenger / Fairy trader 0 | `Thieving` table 3 | medium |
| 23 | Success chance | 910 `round(rand(lvl+16)/(rand(req+6)+1) × lvl) ≥ req/aura` | **75 % at the unlock level, +1 %/level, capped 100 %; plus a fresh-target boost of +15 % (req 1–30), +20 % (req 31–50), +25 % (req 51+) for the first 10 attempts (25 for req ≥100 and for elves/Waiko/Cyclosis); after the threshold −0.25 % per further attempt until a failure or a target switch resets it** | `Thieving` §Core mechanics → Success chance; `Calculator:Thieving/Chance`; `Skilling success chance` | high |
| 24 | Fresh-target warning | absent | chat message "Your pickpocket target becomes aware of your presence." when the chance drops below 100 % | `Thieving` §Success chance | low |
| 25 | Multi-loot trigger | flat `rand(51)<5` | wiki documents the level/Agility thresholds but **not** the per-attempt chance — the 9.8 % roll is an undocumented local approximation and must stay labelled as one | `Thieving` §Pickpocketing multiple loot | low |
| 26 | Multi-loot XP | one base XP per success (correct) | "experience is not increased for the additional loot" — matches | — | ok |
| 27 | Loot weights | uniform draw over the surviving rows | every wiki loot table is weighted (e.g. Guard `30–34` coins always; Master Farmer seed rarities; Rogue `20;40`) | per-NPC pages | high |
| 28 | Loot rows silently deleted by `legacyLoot` | Bullseye lantern 4544 (cave goblin), Adamant/Rune scimitar 1331/1333 (monkey knife fighter), H.A.M. keys 8866–8869 (H.A.M. guard), Bronze limbs 9420 + Wooden stock 9440 (crossbow stall) | all six ids exist in the 950 cache under exactly those names (`dumps/items.txt`); they are rejected only because the **910→950** identity audit marks them REPURPOSED/UNCLASSIFIED | `Crossbow stall`, `Cave goblin (Dorgesh-Kaan)`, `Monkey knife fighter` | medium |
| 29 | `Journey.start`/`valid` hard-code `definition(npc,3)` | a target whose Pickpocket option is not in menu slot 3 passes `startPickpocket` and then fails to start | 46 of the 364 pickpocketable 950 NPCs put Pickpocket in slot 1 (every Prifddinas clan worker 20129–20358, `Dig Site workman` 613, the three Spies) and 2 in slot 5 (`Grindxplox` 8250/8251) — `out/thieving-probe.log` | code defect | high (blocks §B.1 rows) |
| 30 | `HAM_GUARD`, `FREMENNIK_CITIZEN`, `MONKEY_KNIFE_FIGHTER`, `DESERT_PHOENIX` | defined but bound to **zero** NPC ids | the real 950 ids are H.A.M. guard 4307–4311, Fremennik citizens 1305–1314, Monkey knife fighter 13212, Desert Phoenix has no Pickpocket option in 950 | `out/thieving-crossref.txt` | high |
| 31 | Stun leaves ≥1 HP | never lethal | retail stun damage can kill | `Thieving` §Stunning | low (documented engine limit; keep) |

### A.2 Stall values

| # | Stall (950 object ids) | Current level / XP / respawn | Wiki level / XP / respawn | Wiki page | Severity |
|---|---|---|---|---|---|
| 32 | Veg stall 4706,4708 | 1 / 8.0 / 5 ticks | **2 / 10.0 / 1.2 s (2 ticks)** | `Veg stall` | medium |
| 33 | Vegetable Stalls 66696,135636,135638 | 1 / 8.0 / 5 ticks | **2 / 10.0 / 2 s (≈4 ticks)** | `Vegetable Stalls` | medium |
| 34 | Baker's stall (Ardougne) 34384 | 1 / 10.0 / 7 ticks | **5 / 16.0 / 1.8 s (3 ticks)** | `Baker's stall (Ardougne)` | high |
| 35 | Bakery Stall 66692 | 1 / 10.0 / 7 ticks | **5 / 16.0 / 1.8 s (3 ticks)** | `Bakery Stall` | high |
| 36 | Bakery stall (Keldagrim) 6163 | 1 / 10.0 / 7 ticks | **5 / 16.0 / 7.2 s (12 ticks)** | `Bakery stall (Keldagrim)` | high |
| 37 | Crafting stalls 4874, 6166, 51654, 66700 | 5 / 12.0 / 18 ticks | 5 / **16.0** / 7 s (**12 ticks**) | `Crafting Stall (Lumbridge)` etc. | medium |
| 38 | Food Stall 4875 | 5 / 12.0 / 18 ticks | 5 / **16.0** / 7 s (**12 ticks**) | `Food Stall` | medium |
| 39 | General Stall 4876 | 5 / 12.0 / 18 ticks | 5 / **16.0** / 7 s (**12 ticks**) | `General Stall` | medium |
| 40 | Tea stall 635 | 5 / 12.0 / 18 ticks | 5 / **16.0** / 7 s (**12 ticks**) | `Tea stall` | medium |
| 41 | Silk stall 34383 | 20 / 16.0 / 20 ticks | 20 / **24.0** / 4 s (**7 ticks**) | `Silk stall` | medium |
| 42 | Silk stall (Menaphos) 107479 | 20 / 16.0 / 20 ticks | 20 / **24.0** / 3.6 s (**6 ticks**) | `Silk stall (Menaphos)` | medium |
| 43 | Market stall (Draynor) 14011 | 22 / 20.0 / 40 ticks | 22 / **27.0** / 7 s (**12 ticks**) | `Market stall` | medium |
| 44 | Wine Stall 66694 | 22 / 20.0 / 40 ticks | 22 / **27.0** / 7.2 s (**12 ticks**) | `Wine Stall` | medium |
| 45 | Seed Stall (Lumbridge) 66698 | 27 / 14.0 / 28 ticks, **1–30 seeds** | 27 / **10.0** / 11 s (**19 ticks**), **1 seed** | `Seed Stall` | high |
| 46 | Seed Stall (Draynor) 7053 | 27 / 14.0 / 28 ticks, 1–30 seeds | 27 / **10.0** / **6.6 s (11 ticks)**, 1 seed | `Seed Stall (Draynor Village)` | high |
| 47 | Fur stall (Rellekka) 4278 | 35 / 30.0 / 38 ticks | 35 / **36.0** / 15 s (**25 ticks**) | `Fur stall` | medium |
| 48 | Fur stall (Ardougne) 34387 | 35 / 30.0 / 38 ticks | 35 / **36.0** / **7.2 s (12 ticks)** | `Fur stall (Ardougne)` | medium |
| 49 | Fish stall 4277,4705,4707 | 42 / 40.0 / 40 ticks | 42 / **42.0** / **7.2 s (12 ticks)** | `Fish stall` | medium |
| 50 | Fish Stall (Catherby) 104420 | 42 / 40.0 / 40 ticks | 42 / **42.0** / **7.2 s (12 ticks)** | `Fish Stall (Catherby)` | medium |
| 51 | Crossbow stall 17031 | 49 / 52.0 / 28 ticks | 49 / 52.0 / 11 s (**19 ticks**) | `Crossbow stall` | medium |
| 52 | Silver stall (Ardougne) 34382 | 50 / 54.0 / 75 ticks | 50 / 54.0 / 30 s (**50 ticks**) | `Silver stall` | medium |
| 53 | Silver stall (Keldagrim) 6164 | 50 / 54.0 / 75 ticks | 50 / 54.0 / **7.2 s (12 ticks)** | `Silver stall (Keldagrim)` | medium |
| 54 | Spice stall 34386 | 65 / 81.0 / 200 ticks | 65 / 81.0 / **28 s (47 ticks)** | `Spice stall` | medium |
| 55 | Magic Stall 4877 | 65 / 100.0 / 200 ticks, **1–30 runes** | 65 / 100.0 / **30 s (50 ticks)** | `Magic Stall` | medium |
| 56 | Scimitar Stall 4878 | 65 / **100.0** / 200 ticks | 65 / **160.0** / **30 s (50 ticks)** | `Scimitar Stall` | high |
| 57 | Respawn conversion itself | `ceil(1500 × seconds / 600)` = 2.5 ticks per wiki second | should be `round(seconds / 0.6)` = 1.667 ticks per second; every stall currently respawns ~1.5× too slowly | `Thieving` §Stalls table (respawn column is in seconds) | high |
| 58 | Depletion visual | object removed from the scene | the cache pairs every stall with an explicit empty variant (635↔634/34381, 66692↔66693, 66694↔66695, 66696↔66697, 66698↔66699, 66700↔66701, 51654↔51655, 104420↔104421, 107477↔107478, 134685↔134686, 134687↔134688, 134689↔134690, 134691↔134692, 134693↔134694, 134695↔134696, 135636↔135637, 135638↔135639, 7053↔2567, 34385↔18) — `out/thieving-defs-probe.log` | `Infobox Scenery` `version2 = Empty` on each stall page | medium |
| 59 | Stall loot weights | uniform over surviving ids | weighted, e.g. Baker's stall Bread 5/20, Cake 13/20, Chocolate slice 2/20; Fish stall salmon 105/140, tuna 30/140, lobster 5/140; Silver stall (Ardougne) silver ore 8/10, silver stone spirit 2/10; Market stall jug of water 416/1058, grapes 372/1058, jug of wine 257/1058, Wine of Guthix 6/1058, Saradomin 4/1058, Zamorak 3/1058 | per-stall pages | high |
| 60 | Cake stall loot item | Chocolate cake **1897** | **Chocolate slice 1901** | `Baker's stall (Ardougne)` | medium |
| 61 | Wine/Market stall loot | includes Jug 1935 and Bottle of wine 7919 | the wiki table has neither; it adds Wine of Guthix 28253 / Saradomin 28256 / Zamorak 245 | `Market stall` | medium |
| 62 | Fur stall loot | Fur 6814 + Grey wolf fur 958 | **Grey wolf fur 958 only** | `Fur stall`, `Fur stall (Ardougne)` | medium |
| 63 | Guard / stall-owner reaction | none on the native path (`Thieving.checkGuards` is unreachable) | "When nearby guards or the stall owner sees someone thieving they may attack"; owners refuse to trade for ~20 min | `Thieving` §Stalls | medium |
| 64 | Menaphos Lamp stall 107477 and Silk stall 107479 put `Steal from` in **menu slot 1** | routed correctly today (the option index is read from the definition), but the Menaphos Lamp stall is not bound at all | see §B.2 | — |

**Total inaccuracies: 64 numbered rows (A.1 #1–31, A.2 #32–64). Rows #26 and #64 are confirmations rather than defects, so 62 are actionable.**

---

## B. Missing content

Feasibility: **data** = new rows on an existing code path; **code** = moderate new logic on existing, already-bound
surfaces; **system** = needs an unbound interface, instancing, quests or a large subsystem.
Priority: **high** = needed for a normal 1–99 progression; **medium**; **low**.

### B.1 Pickpocket targets that exist in the 950 cache and are not bound

Every id below was confirmed to carry a `Pickpocket` menu option in the 950 cache (`out/thieving-probe.log`) and is
cross-referenced against the wiki in `out/thieving-crossref.txt`. Levels/XP are wiki values.

| Target | Lvl | XP | 950 NPC ids | Feas. | Prio |
|---|---|---|---|---|---|
| Man/Woman variants not bound | 1 | 8.0 | 25 (Woman, East Ardougne), 3223, 3225, 3226, 5923, 5924, 7873–7879, 7880–7884, 8868, 12345–12347, 3915, 32423–32426 | data | high |
| Hengel, Anja, Cuffs, Rusty, Narf, Jeff (Burthorpe/Taverley citizens) | 1 | 8.0 | 2683, 2684, 3237, 3238, 3239, 3240 | data | medium |
| Drunken man | 1 | 8.0 | 3222 | data | low |
| Pompous merchant (wiki's recommended 1–5 target) | 1 | 8.0 | 14911 | data | high |
| Foppish Pierre | 1 | 8.0 | 15086 | data | low |
| Gullible tourist | 1 | 29.5 | 24432 | data | medium |
| Villager (Tai Bwo Wannai) | 1 | 0 | 1888, 1892, 1893, 1896, 1897 | data | low |
| Farmer Rachel / Sharon / Marigold Farm farmer | 10 | 14.5 | 10206, 32526, 32529, 32531 | data | medium |
| Guard (H.A.M.) — the real ids | 20 | 22.2 | 4307–4311 | data | high |
| Dig Site workman (Pickpocket in **slot 1**) | 25 | 10.4 | 613 | data + fix #29 | low |
| Master Farmer (3rd id), Martin the Master Gardener, Farmer Rowan, Master Farmer David/Lilah | 38 | 43.0 | 32427, 3299, 21530, 32525, 32528 | data | high |
| Guard — the unbound city ids | 40 | 46.8 | 3228–3233, 3241, 3407, 3408, 8173, 9234, 2699–2703 (Port Sarim) | data | high |
| Ranger | 40 | 46.8 | 32573, 32574 | data | medium |
| Druid (Garden of Kharid) | 42 | 58.0 | 20937, 20938, 29637, 29638 | data | medium |
| Ghotistix | 42 | 58.0 | 3342 | data | low |
| Fremennik citizens | 45 | 65.0 | 1305, 1306, 1307, 1308, 1309, 1310, 1311, 1312, 1313, 1314 | data | high |
| Brigand | 45 | 65.0 | 6174, 6388 | data | medium |
| Menaphite marketeer | 46 | 66.6 | 24476–24485 | data | medium |
| Trainee archaeologist | 50 | 75.0 | 17490, 17491 | data | high |
| Bandit (Kharidian Desert camp) | 53 | 79.4 | 1926, 1931 | data | medium |
| Bandit (Pollnivneach) | 55 | 84.3 | 1880, 1881 | data | medium |
| Rogue Enforcer | 62 | 35 | 23140 | data (+ lock-out, see §C) | low |
| Wizards' Tower mage | 64 | 94.5 | 17492–17495 | data | high |
| Watchman | 65 | 96.2 | 34 | data | high |
| Monkey knife fighter | 70 | 150.0 | 13212 | data | medium |
| Gnome child | 75 | 138.8 | 159, 160, 161 | data | medium |
| Archaeologist | 78 | 168.0 | 17496, 17497 | data | high |
| Crux Eqal Knight | 83 | 194.2 | 29639, 29640 | data | medium |
| Elves: Goreu, Ysgawyn, Arvel, Mawrth, Lady Ithell, Bronwyn | 85 | 247.3 | 2363, 2364, 2365, 2366, 2367, 19626, 19627 | data | high |
| Cyclops (Cyclosis) | 88 | 42.5 | 23469–23472 | data (+ lock-out) | low |
| Rogue Captain | 92 | 125 | 23141 | data (+ lock-out) | low |
| Vyrewatch tither | 100 | 422.0 | 17498–17500 | data | medium (120 band) |
| Goebie scavenger (no stun, no damage) | 102 | 441.0 | 17501 | data | medium |
| Menaphos market guard | 104 | 462.0 | 17502 | data | medium |
| Wizards' Tower master mage | 106 | 483.0 | 17503, 17504 | data | medium |
| Archaeology professor | 108 | 493.5 | 17505 | data | medium |
| TzHaar-Hur trader | 111 | 504.0 | 17506 | data | medium |
| Fairy trader (0 stun damage) | 113 | 525.0 | 17507, 17508, 17509 | data | medium |
| Vyrelord / Vyrelady consumer | 118 | 577.5 | 17510, 17511 | data | medium |
| Prifddinas clan workers (Pickpocket in **slot 1**): Iorwerth 91/125, Ithell 92/130, Cadarn 93/135, Amlodd 94/140, Trahaearn 95/145, Hefin 96/150, Crwys 97/155, Meilyr 98/170 | 91–98 | 125–170 | 20129,20131,20133,20135 / 20328,20330,20332,20334 / 20145,20147,20149,20151 / 20336,20338,20340,20342 / 20153,20155,20157,20159 / 20344,20346,20348,20350 / 20137,20139,20141,20143 / 20352,20354,20356,20358 | code (fix #29 + per-clan lock-out) | medium |

**40 target groups missing** (the 950 cache exposes 364 pickpocketable NPC ids in total; 69 are bound today).

### B.2 Stalls that exist in the 950 cache and are not bound

| Stall | Lvl | XP | Respawn | 950 ids (full / empty) | Wiki loot | Feas. | Prio |
|---|---|---|---|---|---|---|---|
| Counter (Gu'tanoth), "rock cake stall" | 15 | 6.5 | 7 s | 2792, 2793 | Rock cake 2379 always | data | medium |
| Market stall (Ardougne/other) | 22 | 27.0 | 7 s | 61836, 75887 | as `Market stall` | data | medium |
| Lamp stall (Menaphos) | 46 | 57.5 | 6.6 s | 107477 / 107478, and 109000 | Nothing (common), Small XP lamp (rare), Fly dragon in amber 40618 (very rare) | data | medium |
| Gem stall (Ardougne) | 75 | 160.0 | 80.4 s | 34385 / 18 | Uncut sapphire 1623 105/128, emerald 1621 17/128, ruby 1619 5/128, diamond 1617 1/128 | data | **high** |
| Gem stall (Keldagrim) | 75 | 160.0 | 80.4 s | 6162 | same | data | high |
| Clothes stall (Keldagrim) | — | — | — | 6165 | not documented as thievable on the wiki — **do not bind** | — | — |
| Zanaris Market spirit stall | 107 | 1025.9 | 3.6 s | 134685 @2478,4432,0 / 134686 | not published | data | low (120 band) |
| Zanaris Market seed stall | 114 | 1234.5 | 3.6 s | 134687 @2479,4426,0 / 134688 | not published | data | low |
| Zanaris Market trinket stall | 116 | 1294.0 | 4.8 s | 134689 @2483,4429,0 / 134690 | published, 17 weighted rows (`Zanaris Market trinket stall`) | data | low |
| Darkmeyer meat stall | 115 | 1264.3 | 3.6 s | 134691 @3607,3381,0 / 134692 | not published | data | low |
| Darkmeyer magic stall | 117 | 1323.8 | 3.6 s | 134693 @3608,3387,0 / 134694 | not published | data | low |
| Darkmeyer potion stall | 119 | 1404.6 | 3.6 s | 134695 @3602,3384,0 / 134696 | not published | data | low |

Also **unbound but already covered by an existing type**: nothing — every remaining `Steal-from` object in the cache
(`Table` 73972, `Liquor stall` 129137, `Toy stall` 61838, `Market stall` 634/34381) either has no thieving option or is
not documented as thievable.

**11 stalls missing** (51 objects in the 950 cache carry a steal option; 35 are bound; `Clothes stall` 6165 is
deliberately excluded).

### B.3 Thievable chests — the whole family is missing

The cache has the full modern chest family. Each map placement is a **transform parent** carrying its own varbit; the
8-entry transform array resolves to the two visible states, `Chest [Pick lock]` (in progress) and `Chest [Search]`
(available/looted). Confirmed placements (`out/thieving-sites-probe.log`):

Every row below was read out of the live 950 map (`out/thieving-sites-probe.log`, `out/thieving-regionscanB.log` and the
all-plane sweep `tools/ThievingSiteSweep950.java`). Each parent id has its **own** varbit, so each chest keeps its own
independent state; the transform pair is the same for a whole chest family.

| Chest | Lvl | Total XP | Parent object ids @ tile (varbit) | Transform pair (Search / Pick lock) | Respawn |
|---|---|---|---|---|---|
| Simple Chest (Ardougne) | 13 | 80 | 135682 @2614,3314,1 (56259); 135683 @2613,3314,1 (60453); 135684 @2615,3319,1 (60454) | 135725 / 135724 | 18 s |
| Magic axe hut chest | 23 | 135 | 135696 @3188,3961,0 and @2783,4390,0 (56259); 135697 @3189,3961,0 and @2784,4390,0 (60453); 135698 @3193,3961,0 and @2788,4390,0 | 135717 / 135716 | 18 s |
| Secure Chest (nature runes) | 28 | 160 | 135680 @2671,3300,1 and @2650,3659,0 (56259); 135681 @2671,3299,1 and @2643,3662,0 (60453) | 135723 / 135722 | 18 s |
| Reinforced Chest (E Ardougne) | 43 | 315 | 135685 @2671,3306,1 (60455); 135686 @2677,3310,1 (60456); 135687 @2676,3310,0 (60457) | 135719 / 135718 | 18 s |
| Robust Chest (Hemenster / Rellekka) | 47 | 372.5 | 135688 @2639,3425,0 and @2668,3692,1 (56259); 135689 @2638,3421,0 and @2668,3695,1 (60453) | 135721 / 135720 | 9 s |
| Secure chest (Dorgesh-Kaan) | 52 | 460 | 135699 (56259) and 135700 (60453) at 2697,5305,0 / 2695,5304,0 / 2749,5324,0 / 2743,5253,0 / 2746,5295,0 / 2749,5328,0 and several plane-1/2 tiles | 135727 / 135726 | 9 s |
| Secure chest (Zanik) | 52 | 460 | 135701 @2743,5350,2 (56259); 135702 @2746,5350,2 (60453) | 135727 / 135726 | 9 s |
| Secure chest (Oldak) | 52 | 460 | 135703 @2706,5365,2 (56259); 135704 @2706,5363,2 (60453) | 135727 / 135726 | 9 s |
| Chaos Druid Tower Dungeon chest | 59 | 620 | 135690 @2579,9736,0 (56259); 135691 @2583,9730,0 (60453); 135692 @2592,9735,0 (60454) | 135717 / 135716 | 18 s |
| Rogues' Castle chest | 65 | 810 | 135707 @3289,3929,1 (56259); 135708 @3288,3929,1 (60453); 135709 @3287,3929,1 (60454) | 135717 / 135716 | 18 s |
| Scabarite Cavern chest | 70 | 1035 | 135713 @3284,7609,0 (56259); 135710–135712 @2720–2722,4314,1 | 134682 / 134681 | 9 s |
| Dwarven mines chest | 71 | 1078.4 | 134635 @2968,9819,0 | 134672 / 134671 | 18 s |
| Ardougne Castle chest | 72 | 1130 | 135693 @2582,3309,1 (56259); 135694 @2589,3302,1; 135695 @2587,3300,1 | 135717 / 135716 | 18 s |
| Chaos Druid Tower chest | 75 | 1282 | 134638 @2562,3358,1 (60224); 134639 @2564,3356,1 (60225) | 134674 / 134673 | 18 s |
| Wizards' Tower chest | 77 | 1400 | 134641 @3105,3140,1 (60227); 134642 @3102,3138,1 (60228) | 134676 / 134675 | 15 s |
| Reinforced chest (Dorgesh-Kaan) | 78 | 1455 | 135705 @2700,5348,1 (56259); 135706 @2703,5348,1 / 2731,5278,1 / 2734,5368,2 / 2745,5359,2 (60453) | 135729 / 135728 | 9 s |
| White Knights' Castle chest | 88 | 2274 | 134644 @2974,3331,2 (60230); 134645 @2971,3330,2; 134646 @2974,3328,2 | 134682 / 134681 | 18 s |
| Keldagrim chest | 94 | 2892 | 134647 @2872,10203,0 (60233); 134648 @2866,10211,0 (60234); 134649 @2863,10205,0 (60235) | 134672 / 134671 | 18 s |
| Black Knights' Fortress chest | 98 | 3638 | 134650 @3007,3575,2 (60236); 134651 @3002,3570,2; 134652 @3007,3565,2 | 134680 / 134679 | 18 s |
| Living Rock Caverns chest | 101 | 3874 | 134653 @3650,5120,0 (60239); 134654 @3653,5123,0 (60240) | 134680 / 134679 | 9 s |
| Cadarn district chest | 103 | 4144 | 134655 @2240,3343,1 (60242); 134656 @2238,3346,1 (60243) | 134678 / 134677 | 9 s |
| Ourania Cave chest | 107 | 4689 | 134657 @3302,4824,0 (60245); 134658 @3294,4824,0; 134659 @3304,4830,0 | 134682 / 134681 | 18 s |
| Wizards' Guild chest | 110 | 5098 | 134660 @2585,3089,1 (60248); 134661 @2585,3086,1 (60249) | 134672 / 134671 | 9 s |
| City of Um chest | 112 | 5370 | 134662 @1090,1809,**1** (60251); 134663 @1094,1804,1 (60252); 134664 @1098,1805,1 (60253) | 134684 / 134683 | 18 s |
| Darkmeyer chest | 116 | 5914 | 134665 @3613,3378,0 (60254); 134666 @3611,3380,0 (60255); 134667 @3613,3382,0 (60256) | 134672 / 134671 | 18 s |
| Rasial's Citadel chest | 119 | 6420.4 | 134668 @884,1755,**1** (60257); 134669 @889,1747,1 (60258); 134670 @885,1759,1 (60259) | 134684 / 134683 | 18 s |

Transform layout is uniform: index 0 and index 7 resolve to the `Search` variant, indices 1–6 to the `Pick lock`
variant — i.e. the varbit is the 0–7 step counter, which lines up exactly with the wiki's six pick-lock steps plus an
available and a looted state. Which of index 0 / index 7 is "available" and which is "looted" must be confirmed in a
running client before the state machine is fixed; the implementation should treat it as a single named constant.

Mechanic (wiki `Thieving` §Thievable chests, `Thieving training` §Multi-step chests):
6 steps; a roll every 3 ticks; steps 1–5 each award `floor(x/10, 0.1)`; step 6 unlocks the chest and awards the
remainder (≈`x/2`) plus loot; a failed roll awards `floor(x/40, 0.1)` and does not lose progress;
a lockpick 1523 adds +3 % success, master thief's lockpick 42617 adds +7 %.
Feasibility **code** (needs a per-object progress record, a transform resolver like `Native950Farming.matches`, and a
progress-bar or chat-message surface); priority **high** for levels 13–101 (this is the only non-Safecracking
non-pickpocket path across that whole band).

### B.4 Pickable doors — missing entirely

| Door | Lvl | XP | Lockpick needed | 950 candidates (`Pick-lock` option) | Feas. | Prio |
|---|---|---|---|---|---|---|
| H.A.M. Hideout trapdoor | 1 | 4 | no | to bind by placement | code | medium |
| Cell door (Port Sarim jail) | 1 | 4 | no | 4799, 4800, 40186 | code | medium |
| Door south of Ardougne north bank | 13 | 15 | no | 34812 @2672,3308,0 | code | medium |
| Door in Ardougne Market | 16 | 15 | no | 34812 family | code | medium |
| Magic axe hut door + Spirit Realm copy | 23 | 22.5 | **yes** | 2557 @3190,3957,0 and @3191,3963,0; @2785,4385,0 and @2786,4391,0 | code | medium |
| Eastern Ardougne sewer gate | 31 | 25 | no | 2552/2553 gates | code | medium |
| Pirates' Hideout door | 39 | 35 | **yes** | 2555/2556 | code | medium |
| Chaos Druid Tower door | 46 | 37.5 | no | 2555 @2579,3307,1 | code | medium |
| Ardougne Castle door | 61 | 50 | no | 2554/2555 family | code | medium |
| Yanille Agility Dungeon door | 82 | 50 | **yes** | 2558/2559 | code | medium |

`Thieving.pickDoor` (910) already contains a lock-pick routine but is only wired into the legacy `Wilderness` controller
and uses hard-coded difficulty 40/50 with a "numbFingers" penalty that the wiki does not describe. It should be replaced,
not reused. 54 objects in the 950 cache carry `Pick-lock` and 24 carry `Pick lock` (`out/thieving-probe.log`).

### B.5 Other missing ordinary-training content

| Item | Lvl | Detail | Feas. | Prio |
|---|---|---|---|---|
| Fresh-target success-rate system (the shared engine behind every pickpocket) | all | see A.1 #23 | code | high |
| Stun-dodge chance from featherfingered necklace / camouflage sets / exoskeleton / shock absorber | all | `Thieving` §Stunning, 7-step ordered table with exact ranges | code | low |
| Gloves of silence 10075 (+5 %), Ardougne cloak 15345/15347/15349/19748, Black ibis outfit (+5 % XP), mushroomy pickpocketing bag 58905 / pickpocketing bag 58902 | all | flat modifiers on the new success/XP path | data (once the new formula exists) | medium |
| Guard aggression when stealing from a stall, and the 20-minute stall-owner trade lockout | all | `Thieving` §Stalls | code | medium |
| Ogre coffins (Jiggig) | 20 | objects 6848, 6850, 6883, 35079, 36714 (`Pick-lock`); real-world placements at Jiggig 2447–2484, 3034–3050, plane 0 and in the Feldip caves 2434–2488, 9371–9467, plane 2 | code | low |
| Dorgesh-Kaan wire machine | 44 | object 22728 `Wire machine` @2716,5272,0 and 22730 `Wire` @2716,5274,0 | code | low |
| Blackjacking (lure + knock-out + multi-pickpocket window) | 30/45/55 | NPCs already carry the options: Bandit 1881, Brigand 6388, Menaphite Thug 1905, Villager 1890/1894/1898. Blackjack items 4599, 4600/4612, 6416/6417, oak/willow/maple (o)/(d) variants, Rubber blackjack 18644 | code | medium |
| Safecracking | 62/69/76/83/90 | `Safe [Crack open]` 111233, 134525, 134587, 89309, 104736; `Wall safe [Crack]` 7235 (Rogues' Den, 3041/3043 × 4957/4962, plane 0), 52306/52307 (instance-template regions only, x>9000 — a real-world placement was not found by the scan). XP: Misthalin 3 dials, 405 + 405 + 1600 = 2410; Kharidian 4 dials, 580×3 + 2875; Asgarnia 4 dials, 780×3 + 3875; Kandarin 5 dials, 805×4 + 4800. 5 min reset. | system (timing cue) / partial code | high for 62–99 (see §C) |
| Thieves' Guild practice doors (160/215 XP) and practice chests (240 XP) | 15/35 | wiki's recommended 15–42 method | system (quest + guild instance) | low |
| `;;nxt thieving` diagnostic destination | — | no thieving teleport exists | data | medium |
| World spawns for the new targets | — | only 66 of the 364 pickpocketable ids have rows in `data/npcs/spawns.json` (187 rows). Of the currently bound 69, ~26 appear naturally. H.A.M. members, Varrock/Falador guards, master farmers, knights, thugs, elves and every Menaphos/Um/Darkmeyer target have no spawn row at all. | data | high |

**Missing content rows: 40 pickpocket groups + 11 stalls + 26 chests + 10 doors + 11 other = 98.**

---

## C. Out of reach this pass (with the concrete blocker)

| Content | Blocker |
|---|---|
| **Safecracking as retail plays it** (62–120, the wiki's main 62–99 method) | The loop is a timing minigame: the safe flashes blue / plays an audio cue and the player must re-click within the window. No safe-flash animation or cue binding exists in `resources/native950/ui-bindings-950.json`, and the stethoscope 5560 / small loot bag 42611 / pilfer-point shop (Dodgy Derek's) / fencing dialogue with Chief Thief Robin are all unbound. A **reduced** version (no stethoscope: one automatic attempt every 3 ticks, per-dial success roll, per-region XP as tabulated, loot left behind) is implementable on the existing object path; the loot bag, pilfer points, master thief's stethoscope/lockpick and the cue-click speed-up are not. |
| **Heists** (Vault of Hereditas 95+, Asuran Arsenal 108+) | Instanced encounters with guard patrols, traps and a bespoke interface. Needs instancing plus unbound UI. |
| **Pyramid Plunder** (21–91, Black ibis outfit source) | Minigame: room varbits, urns, mummy, sarcophagus, timer interface; none bound. |
| **Thieves' Guild** (coshing volunteers 11288/11290/11292, pickpocketing volunteers 11282/11284/11286, trainers 11281/11296, practice chests, hanky points, Jerrod's cape, vial of stench) | Requires the `Buyers and Cellars` / `A Guild of Our Own` quest chain, a guild instance, a hanky-point counter with a weekly cap and a reward shop. |
| **Prifddinas clan workers** (91–98) and the **Cadarn district chest** (103) | Requires `Plague's End`, the eight clan districts, the Voice of Seren varbit (+20 % base XP in the active district), a 20-minute per-clan lock-out and the elf thieving reset token. The NPC ids and the Pickpocket option exist in the cache, so the *targets* are bindable; the lock-out/Voice-of-Seren layer is not. |
| **Rogues' Castle (65) and the Arc (86/88) lock-outs** | 2-minute per-floor and 5-minute per-island lock-outs with a client overhead sprite (`Pickpocketing area lock-out sprite`) that is not bound. The targets themselves can be bound without the lock-out, but that would overstate their rate. |
| **Menaphos targets** (46 marketeers, 104 market guards, lamp stall, Menaphos silk stall) | Gated behind `The Jack of Spades` and district reputation in retail. The objects/NPCs exist; only the gating is out of reach — bind them ungated and say so. |
| **Quest-gated pickpocket targets** (Monkey knife fighters/`Do No Evil`, cave goblins/`The Lost Tribe`, H.A.M. guards/`Death to the Dorgeshuun`, blackjacking/`The Feud`, Desert Phoenix, dairy cows/`Cold War`, Villager (Wendlewick), Ikis Krum) | No quest engine on the native path. Bind ungated where the cache has the target; skip the ones with no 950 Pickpocket option (Desert Phoenix 1911, Dairy cow, Ikis Krum, Villager (Wendlewick), Coshing volunteer, Waiko islander ids 23077–23082). |
| **`Lost Her Marbles` loot upgrade** (men/women 20 coins, farmers low-level seeds, master farmers better seed rate) | Miniquest state. Implement the pre-miniquest table and record the choice. |
| **Lethal stun damage** | A general non-combat death/recovery service is still unported; stun keeps the existing ≥1 HP floor. |
| **Skilling pet Ralph, camouflage fragments, ancient effigies, Balthazar's Big Top Bonanza** | Reward subsystems outside ordinary training. |

**Out-of-reach entries: 12.**

---

## D. Prioritised implementation plan

### D.0 Ground rules for the implementer

* Put every new table in **new** files named after this skill; do not edit `thieving-hunter-assets-950.properties`
  (it is shared with Hunter) beyond leaving it untouched.
* Keep `ActionManager`, `Skills.addXp`, `Native950Skilling` and `WorldTasksManager` as the owners. Base XP passed to
  `addXp` must be the wiki base XP.
* Every new id needs a SHA-256 pin (item index 19 shift 8, npc 18/7, object 16/8, sequence 20/7, varbit 14/10) plus a
  name pin, exactly as `Native950ThievingHunterAssets.verified` does it.
* **No new persistent state is required.** Fresh-target counters and chest progress both reset on target switch, so they
  belong in per-player transient fields, not in `Native950SkillProgress`. Do not open a version-5 save block for Thieving.

### D.1 Phase 1 — correct what exists (all of §A)

New files:
* `resources/native950/thieving-fourthpass-950.properties` — `format=1`, `revision=950`, and `item.`/`npc.`/`npcName.`/
  `object.`/`objectName.`/`sequence.`/`varbit.` SHA pins for every new id in D.2–D.5.
* `resources/native950/thieving-targets-950.tsv` — one row per pickpocket group:
  `key, level, baseXp, stunTicks, stunBaseDamage, stunPercentOfBaseLp, bonusPercent, bonusThreshold, lootTableKey, npcIds…`
* `resources/native950/thieving-stalls-950.tsv` — `key, level, baseXp, respawnSeconds, fullObjectId, emptyObjectId, lootTableKey`.
* `resources/native950/thieving-loot-950.tsv` — shared weighted tables: `tableKey, itemId, minAmount, maxAmount, weight, totalWeight`.

New classes:
* `game/com/rs/game/player/client/Native950ThievingAssets950.java` — loads the new properties, verifies pins
  (same `MessageDigest` pattern as `Native950ThievingHunterAssets.verified`), exposes `pin(kind,id)` and `name(kind,id)`.
* `game/com/rs/game/player/client/Native950ThievingTables.java` — parses the three TSVs, exposes
  `target(npcId)`, `stall(objectId)`, `roll(tableKey, Random)`.
* `game/com/rs/game/player/client/Native950ThievingChance.java` — the wiki success model:
  `percent(level, requirement, attemptsOnThisTarget, bonusPercent, bonusThreshold, itemBonusPercent)` =
  `clamp(75 + (level - requirement), .., 100) + (attempts < threshold ? bonus : bonus - 0.25 × (attempts - threshold)) + itemBonus`,
  clamped to `[0,100]`; plus `multiLootTier(level, agility, requirement)` implementing
  x2 = Thieving `req+10` & Agility `req`, x3 = `req+20`/`req+10`, x4 = `req+30`/`req+20`, and **N/A when the x(n-1)
  Thieving threshold exceeds 105** (fixes A.1 #20).

Edits (minimal, local):
* `Native950Thieving.java` — replace `success(...)` with `Native950ThievingChance`; read level/XP/stun/loot from
  `Native950ThievingTables` with the legacy enums as a fallback only for groups not yet in the TSV; change
  `definition(npc,3)` in `Journey.start` and `Journey.valid` to the option slot the journey was started with (fixes #29);
  change `stallRespawnTicks` to `Math.max(1, (int) Math.round(seconds / 0.6))` (fixes #57); replace the uniform loot draw
  with `Native950ThievingTables.roll`; drop the `1..amount` roll in `StallAction` in favour of the table's min/max
  (fixes #45/#46/#55); replace `World.removeObject(object)` with a swap to the pinned empty variant and swap back on
  respawn (fixes #58); set `p.lock(5)` and apply `base + 3 % of base life points` for stun damage (fixes #21/#22);
  send the "Your pickpocket target becomes aware of your presence." message when the chance first drops below 100 %
  (fixes #24).
* `content/.../def/PickPocketableNPC.java` and `def/Stalls.java` — **do not edit**; they stay as the fallback/legacy data.
  All corrected numbers live in the new TSVs so the 910 project stays untouched in spirit.

Acceptance checks to add (new `Native950ThievingFourthPassAcceptance`, plus assertions kept in the existing program):
* every TSV row's level, base XP and stun ticks match the table after a real pickpocket;
* a level-1 player on a Man has exactly 75 % + 15 % chance, and at level 26 exactly 100 %;
* attempt 11 on the same target lowers the chance by 0.25 %, attempt 12 by 0.5 %, and a target switch resets it;
* a failed attempt locks the player for 5 ticks and deals `base + 3 %` damage;
* Tea stall respawns in 12 ticks, not 18, and shows object 634/34381 while depleted;
* a stall loot roll over 10 000 draws lands within tolerance of the wiki weights;
* `x2/x3/x4` gates fire only at the wiki Thieving+Agility pairs and never above Thieving 105.

JUnit (`tests/modern947/Native950ThievingFourthPassTest.java`): chance curve, threshold decay, multi-loot tiers,
respawn tick conversion, weighted-roll determinism with a seeded `Random`, TSV parse/round-trip.

### D.2 Phase 2 — bind every missing pickpocket target (§B.1)

* Add the 41 groups to `thieving-targets-950.tsv` and the ids to `thieving-fourthpass-950.properties`
  (`npc.<id>` SHA + `npcName.<id>`), using the ids listed in §B.1.
* Write the per-group loot tables into `thieving-loot-950.tsv` from the per-NPC wiki pages
  (e.g. Guard `30–34` coins always; Fremennik citizen `40` coins always; elf `280`/`350` coins; Master Farmer seed weights).
* Do **not** route new targets through `legacyLoot`; the new pin file is the authority, which recovers the six rows
  listed in A.1 #28.
* Extend `Native950Interactions.npcSkill`'s controller-gate mapping so a slot-1 Pickpocket maps to Click1 (it already
  falls through correctly; only the slot-3 special case at line 912 needs to stay slot-3 specific).
* Add `;;nxt thieving` to `Native950DevelopmentCommands` (one `case` line) moving to Ardougne market (2662, 3310, 0),
  which puts the Baker's/Silk/Silver/Gem stalls, the Simple/Secure/Reinforced chests and the guards/knights in reach.
* Add a second destination `;;nxt stalls` → Varrock tea stall (3181, 3438, 0) if a low-level start point is wanted.
* For natural reachability, extend `Native950SkillNpcPopulation.candidate(int)` with the bound thieving NPC ids so the
  existing spawn rows load, and record in the report that only 66 of the 364 ids have rows in `data/npcs/spawns.json`;
  do **not** invent spawn coordinates.

### D.3 Phase 3 — stalls (§B.2)

* Add the 12 stalls to `thieving-stalls-950.tsv` with their full/empty object id pairs and wiki loot tables.
* Gem stall (34385, level 75, 160 XP) is the highest-value addition and should be first.
* Pin `object.<id>` + `objectName.<id>` for each new id in the new properties file.
* No router change is needed: `skillOption` already accepts any pinned `Steal-from`/`Steal from` object of shape 10/11,
  and the Menaphos stalls' slot-1 option is read from the definition.

### D.4 Phase 4 — thievable chests (§B.3) — the biggest single win

* New `resources/native950/thieving-chests-950.tsv`: `key, level, totalXp, respawnSeconds, parentObjectId(s),
  pickLockObjectId, searchObjectId, varbitId, lootTableKey` for the 26 rows in §B.3.
* New `game/com/rs/game/player/client/Native950ThievingChests.java`:
  * `accepts(WorldObject, int option)` — parent id pinned, option text `Pick lock`;
  * `matches(WorldObject, int clickedId, Player)` — the transform-parent resolver, modelled exactly on
    `Native950Farming.matches`, so `Native950Interactions.findObject` (line 1764) recognises a click on the transformed id;
  * a `ChestAction extends Action` with 6 steps, a roll every 3 ticks, `floor(total/10, 0.1)` XP per successful step,
    `floor(total/40, 0.1)` on a failure, the remainder plus one weighted loot roll on step 6, then the chest goes to the
    looted state and a `WorldTasksManager` task restores it after the tabulated respawn;
  * lockpick 1523 `+3 %`, master thief's lockpick 42617 `+7 %` to the step chance.
* Router: one line in `skillOption`, one `else if` in `processSkillApproach`, one term in `findObject`.
* Progress feedback: there is no bound progress-bar component — surface steps as chat messages
  ("You pick another of the chest's locks (3/6)") and record that as a stated approximation.
* Acceptance: each of the 26 rows reaches step 6 from a forced-success roll, XP split sums to the wiki total,
  a failure awards `total/40` without losing progress, cancellation mid-chest loses nothing, and the chest restores.

### D.5 Phase 5 — pickable doors (§B.4)

* New `resources/native950/thieving-doors-950.tsv`: `key, level, xp, lockpickRequired, objectIds, x, y, plane`
  (bind by object id **and** coordinate, because ids 2552–2559 are reused across the world).
* New `game/com/rs/game/player/client/Native950ThievingDoors.java` reusing `Native950ThievingChance` for the roll and
  `ObjectHandler.handleDoor` for the open/close, with a `Native950Interactions.skillOption` term for the
  `Pick-lock`/`Pick lock` option. Retire `Thieving.pickDoor` on the native path (leave the 910 method untouched).
* Acceptance: level gate, lockpick requirement on the three doors that need one, XP on success only, door re-closes.

### D.6 Phase 6 — optional, if time allows

* Reduced Safecracking (§C) on the `Safe [Crack open]` / `Wall safe [Crack]` objects: 3/4/5 dials by region,
  the tabulated per-dial and per-safe XP, a 3-tick attempt cadence, 5-minute reset, no loot bag and no pilfer points.
  This is the only way to give levels 62–99 their retail method; flag every omitted part.
* Guard aggression on a stall theft (reuse `Thieving.checkGuards`'s target selection but through the native combat owner)
  and the 20-minute stall-owner trade lock-out.
* Equipment modifiers (gloves of silence, Ardougne cloak tiers, Black ibis XP set) once `Native950ThievingChance` exists.
* Blackjacking on the five already-optioned NPC groups.

### D.7 Ordered work list

1. D.1 (all 62 actionable inaccuracies) — nothing else is trustworthy until the formula, XP, stun and respawn are right.
2. D.4 chests for levels 13–101 — the only broad non-pickpocket path.
3. D.2 pickpocket targets — fills every band from 1 to 118.
4. D.3 stalls — Gem stall first.
5. D.5 doors.
6. D.6 reduced Safecracking and the modifier/aggression layer.

---

## Counts

* **Inaccuracies: 62 actionable** (64 numbered rows, 2 of which are confirmations).
* **Missing content: 98 rows** — 40 pickpocket target groups, 11 stalls, 26 chests, 10 doors, 11 other mechanics/data items.
* **Out of reach: 12 entries.**
