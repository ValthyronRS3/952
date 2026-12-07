# Dungeoneering — fourth-pass audit (skill 24)

Audit stage only. No gameplay was changed by this commit set; it adds probe sources under `tools/`,
filtered probe output under `reports/`, and this report.

Baseline commit `c1c2df5`, worktree `temp/skills4/wt/dungeoneering`, branch `skill/dungeoneering`.
Cache: `<project>\cache` (flat read-only 950). Wiki: `https://runescape.wiki`,
pages cached under `temp/skills4/wiki/dungeoneering/`.

---

## 0. Inventory of the current implementation

### 0.1 Native 950 sources (the live implementation)

| File | Lines | Role |
|---|---|---|
| `game/com/rs/game/player/client/Native950Dungeoneering.java` | 290 | The whole live feature: state, room reservation, guardian spawn, objectives, reward, tick, logout |
| `game/com/rs/game/player/client/Native950DungeoneeringAssets.java` | 56 | 17 SHA-256 cache pins + `verifiedTutor` identity check |
| `game/com/rs/game/player/client/Native950DungeoneeringDialogue.java` | 27 | Five-option choice dialogue (start / status / leave / nothing / challenge) |
| `game/com/rs/game/player/client/Native950DungeoneeringAcceptance.java` | 6 970 B | Cache-backed acceptance: asset/room admission, ownership, exactly-once reward, death/logout cleanup |
| `game/com/rs/game/player/client/Native950DungeoneeringRoutingAcceptance.java` | 17 731 B | Encrypted-frame routing acceptance: ring/entrance/exit, real combat deaths, wave replacement |
| `tests/modern947/Native950DungeoneeringTest.java` | — | 8 JUnit checks: objective ledger, object locations/options, ring menu scope |
| `tests/modern947/Native950CombatSecondPassTest.java` (lines 35–43) | — | Challenge objective count and `baseXp` ladder |
| `notes/Native950Dungeoneering.md` | 5 144 B | Existing design note |

Integration call sites (all shared files, one-line hooks — verified by grep):

* `Native950Interactions.java:790, 839` — object route (`handlesObject` / `object`)
* `Native950Interactions.java:883, 931` — NPC route (tutor)
* `Native950Interactions.java:1509, 1511` — inventory item route (ring)
* `Native950MeleeCombat.java:45` — `onNpcDeath` from the committed death callback
* `Native950MeleeCombat.java:100` — `attackRefusal`
* `Native950MeleeCombat.java:315` — `onPlayerDeath`
* `Native950Session.java:205` — `tick`; `:322` — `onLogout`
* `Native950SkillProgress.java:48–54` — `tokens` / `completed` / `interrupted` in the schema-4 save section
* `Native950Familiars.java:163` — familiars suppressed while `inAnyRoom` / `interrupted`
* `Native950Toolbelt.java:99` — toolbelt refused while `interrupted`
* `Native950SkillNpcPopulation.java:10, 16` — tutor 9712 admitted to the NPC population
* `com/rs/tools/modern/Native950CachePreflight.java:56` — `verifyCacheBindings()`

There is **no** `;;nxt` sub-command for Dungeoneering and **no** `resources/native950/dungeoneering-*`
data file. The whole feature is hard-coded constants in one class.

### 0.2 Everything supported today — exhaustive

**Entry points**

| Route | Detail |
|---|---|
| Dungeoneering tutor NPC `9712` | "Talk to" within 3 tiles; gives ring `15707` once if the player holds/wears none and has a free slot; opens the choice dialogue |
| Ring of kinship `15707` | Inventory options "Open party interface" (dialogue) and "Teleport to Daemonheim" (`travel`) |
| Dungeon entrance object `48496` | Option 1 "Climb down" at exactly `(3445,3722,0)` and `(3454,3722,0)`; opens the dialogue |
| Dungeon exit object `51156` | Option 1 "Climb up" at `(112, ROOM_Y+2, 0)` for the four chambers; finishes/aborts the run |

**Dialogue options (max 5, all five used)** — `Native950DungeoneeringDialogue`:
1. Start a solo dungeon / travel to Daemonheim, 2. Show my progress and tokens,
3. Leave my current dungeon, 4. Nothing thanks, 5. Start a three-wave frozen challenge (level 20).

**Geography (hard-coded)**

| Constant | Value |
|---|---|
| `ROOM_Y` | `{4992, 5008, 5040, 5056}` (four chambers) |
| Chamber footprint | x `112..127`, y `ROOM_Y..ROOM_Y+15`, plane 0 |
| Entry tile | `(119, ROOM_Y+7, 0)` |
| `GUARDIAN_OFFSETS` | `{{3,2},{7,2},{3,9}}` relative to `(112, ROOM_Y)` |
| `outside()` | `(3452, 3718, 0)` |
| `ringDestination()` | `(3448, 3699, 0)` |
| Lobby box | x `3438..3470`, y `3690..3730`, plane 0 |
| Map area | `115` for all 16 chunks (verified, `reports/dungeoneering-probe-fourthpass.txt`) |

**Combat content**

| Item | Value |
|---|---|
| Guardian NPC | `88` "Dungeon rat", combat level 18, size 2 |
| Authored combat row | hp 120, maxHit 20, att 8, def 8, attack speed 4, deathTicks 2 |
| Ordinary run | `OBJECTIVES = 3` guardians, one wave |
| Challenge run | `OBJECTIVES*3 = 9` guardians in 3 waves of 3; next wave spawns once the previous corpses retire |
| Challenge gate | Dungeoneering level 20 |
| Concurrency | 4 chambers, one owner each; `attackRefusal` blocks foreign players |

**Reward formula (the only XP/token source)**

| Run | Base XP passed to `Skills.addXp` | Tokens |
|---|---|---|
| Ordinary | `BASE_XP = 150` (flat, any level) | `150/10 = 15` |
| Challenge | `450 + (clamp(level,0,120) − 20) × 10` → 450 at level 20, 1 450 at level 120 | `baseXp / 10` (45 … 145) |

Reward is granted only by `exit(p, true)` after `Objectives.claim()` (all objectives dead, never
claimed before). `completed` increments by 1. Tokens are accumulated and displayed but **never spent**.

**Lifecycle**

* `tick(p)` — retires corpses (`max(deathTicks, deathAnimationTicks)+1`), aborts the run if the player
  leaves the chamber, spawns the next challenge wave, and returns interrupted players outside.
* `onPlayerDeath` → `retire(p, true)` (recovery flag). `onLogout` → retire + `setLocation(outside())`.
* `travel(p)` / dialogue option 3 → abort with no reward.
* Persistence: `tokens` (int), `completed` (int), `interrupted` (boolean) inside the schema-4
  `Native950SkillProgress` blob; an unfinished run is deliberately not reconstructed.

**Cache pins today** (`Native950DungeoneeringAssets.PINS`, 17 entries):
npc `88`, npc `9712`, item `15707`, object `48496`, object `51156`, and map groups
`5/9985/{3,0}`, `5/10113/{3,0}`, `5/7349/{3,0}`, `5/7477/{3,0}`, `5/7350/{3,0}`, `5/7478/{3,0}`.

### 0.3 The original 910 procedural system present in the tree (dead code)

`content/com/rs/game/player/content/dungeoneering/` + `game/com/rs/game/player/controllers/DungeonController.java`,
**12 032 lines** across 49 files: `DungeonManager` (1 943), `DungeonController` (1 585),
`DungeonConstants` (1 173), `Dungeoneering` (637), `DungeonUtils` (624), `DungeonPartyManager` (363),
`Dungeon` (332), `DungeonStructure` (330), `RingOfKinship` (223), `DungeoneeringBinds` (196),
`Room`/`RoomNode`/`VisibleRoom`/`RoomReference`, the `skills/*` sub-packages (Construction, Cooking,
Crafting, Divination, Farming, Firemaking, Fletching, Herblore, Mining, Runecrafting, Smithing,
Woodcutting, Traps, Fishing), `DungeonResourceShop`, `DungeonRewardShop`, `DungeoneeringJournals`.

**Nothing in the `Native950*` layer references `DungeonManager` or `DungeonController`** (verified by
grep over `game/com/rs/game/player/client/`). `DungeonController` is only registered by name in
`ControllerHandler.java:144`. Its own XP model is a pre-2011 custom formula
(`DungeonManager.getXPForFloor`: `Σ_{i=1..floor} floor(i + 100·1.3^(i/10))`, ×4 medium / ×10 large,
×`XP_RATE = 4`) with modifier tables (`DUNGEON_SIZE_BONUS {0, 0.07, 0.15}`,
`COMPLEXIYY_PENALTY_BASE {0.32, 0.35, 0.37}`, `MAX_BONUS_ROOM 0.13`, complexity 1–6) that match no
current wiki value.

---

## 1. Retail content for ordinary training, levels 1–120 (wiki)

Pages used (cached wikitext file names in `temp/skills4/wiki/dungeoneering/`):

`Dungeoneering`, `Dungeoneering/Level up table`, `Dungeoneering/Winterface`, `Dungeoneering floors`,
`Complexity`, `Dungeoneering/Prestige`, `Dungeoneering Remastered`, `Dungeoneering token`,
`Daemonheim Rewards`, `Resource dungeons`, `Daemonheim`, `Ring of kinship`, `Dungeoneering/Doors`,
`Dungeoneering/Equipment`, `Dungeoneering/Rooms`, `Dungeoneering/Mining`, `Dungeoneering/Woodcutting`,
`Dungeoneering/Fishing`, `Dungeoneering/Cooking`, `Dungeoneering/Firemaking`, `Dungeoneering/Smithing`,
`Dungeoneering/Tool belt`, `Dungeoneering/Monsters`, `Dungeoneering/Bosses`, `Dungeoneering/Hard mode`,
`Free-to-play Dungeoneering training`, `Pay-to-play Dungeoneering training`, `Smuggler`,
`Giant rat (Dungeoneering)`, `Dungeon rat`, `Dungeoneering tutor`, `Dungeoneering/Level up table`.

### 1.1 Floor XP formula — [Dungeoneering](https://runescape.wiki/w/Dungeoneering#Ending_a_dungeon), [Dungeoneering/Winterface](https://runescape.wiki/w/Dungeoneering/Winterface)

```
FloorXP  = floor × 100
LevelXP  = ceil(60 × e^(0.05 × level))
Base     = FloorXP + LevelXP
Adjusted = Base × (1 + PenaltyPercentage)          // Complexity + Deaths
Final    = Adjusted × (1 + BonusPercentage)        // Size + BonusRooms + Difficulty + MobsKilled + FloorXPBoost
Tokens   = floor(0.20 × Final)
```

`ceil(60·e^(0.05·L))` was verified against every sampled row of the published Level-XP table
(levels 1, 2, 5, 10, 20, 30, 40, 50, 60, 70, 80, 90, 99, 100, 110, 120 → 64, 67, 78, 99, 164, 269,
444, 731, 1 206, 1 987, 3 276, 5 402, 8 471, 8 905, 14 682, 24 206): **16/16 exact**
(`reports/dungeoneering-probe-system.txt`, section `WIKI LEVEL-XP CURVE CHECK`).

### 1.2 Modifiers — [Dungeoneering/Winterface](https://runescape.wiki/w/Dungeoneering/Winterface)

| Modifier | Small | Medium | Large |
|---|---|---|---|
| Dungeon size | +0 % | +250 % | +500 % |
| Bonus rooms (range) | 0 … +60 % | 0 … +110 % | 0 … +360 % |
| Difficulty, **solo** | +75 % | +150 % | +300 % |
| Difficulty, 0 (non-solo, matched) | +20 % | +20 % | +20 % |
| Difficulty, −1 / −2 / −3 / −4 players | −25/−50/−75/−100 % | −50/−100/−150/−200 % | −100/−200/−300/−400 % |
| Mobs killed (range; 80 % of spawned = max) | −10 … +10 % | −10 … +20 % | −10 … +30 % |
| Complexity | Low −75 %, High +0 % | | |
| Floor XP Boost | +25 % per 5 unique floors since reset, capped +300 % | | |
| Deaths | −6 % each, up to 4 → −24 % | | |

Maximum total modifier: **+1 010 %** (large, high complexity, all rooms, all mobs).

### 1.3 Complexity — [Complexity](https://runescape.wiki/w/Complexity)

Only **two** settings in current retail: **Low** (combat only, −75 % XP, no gatestones, no Smuggler
shop, gear auto-issued) and **High** (all 17 Dungeoneering skills, all doors/puzzles, Smuggler shop,
0 % penalty; unlocked after completing at least one dungeon).

### 1.4 Prestige — [Dungeoneering/Prestige](https://runescape.wiki/w/Dungeoneering/Prestige), [Dungeoneering Remastered](https://runescape.wiki/w/Dungeoneering_Remastered)

**Prestige is deleted content.** The wiki page carries `{{Deleted content|Dungeoneering Prestige|
update=Dungeoneering Remastered}}`. It was replaced by **floor buffs**: each floor completed inside a
theme ticks off one floor of that theme and awards, cycling in order,
(1) Death Penalty Reduction +1 %, (2) Extra Resource Chance +2 %, (3) Skilling XP Boost +1 %,
(4) Damage Reduction +1 %, (5) **Large Floor XP Boost +25 %**, then repeats. Buffs are awarded at the
WINterface. When "current progress" equals the number of floors available to the player, both the
buffs and the counter reset to zero. No buff is awarded when no unticked floor remains in the theme.

### 1.5 Floors and themes — [Dungeoneering floors](https://runescape.wiki/w/Dungeoneering_floors)

| Theme | Floors | Dungeoneering level | First-completion token reward |
|---|---|---|---|
| Frozen | 1 – 11 | 1 – 21 | 15 000 |
| Abandoned 1 | 12 – 17 | 23 – 33 | 30 000 |
| Furnished | 18 – 29 | 35 – 57 | 45 000 |
| Abandoned 2 | 30 – 35 | 59 – 69 | 60 000 |
| Occult (members) | 36 – 47 | 71 – 93 | not documented |
| Warped (members) | 48 – 60 | 95 – 119 | not documented |

Level requirement is exactly **`level = 2 × floor − 1`**; verified against all twelve published band
edges (`reports/dungeoneering-probe-system.txt`, `FLOOR LEVEL REQUIREMENT CHECK`, 12/12 true).
F2P cap is floor 35. A floor unlocks only when every floor below it has been completed once.

### 1.6 Tokens — [Dungeoneering token](https://runescape.wiki/w/Dungeoneering_token)

20 % of the experience received for completing a floor, rounded down. No tokens if the dungeon is left
early. Bonus experience does not affect token gain. Tokens also buy Dungeoneering XP at 1:1 from the
Daemonheim Rewards shop.

### 1.7 Bind milestones — [Dungeoneering/Level up table](https://runescape.wiki/w/Dungeoneering/Level_up_table)

1 bound item at level 1; 2 at level 20; 3 at level 50; 4 at level 90; 5 at level 120. One stack of 125
arrows/runes (or 125 spell charges in a magical blastbox) may also be bound from level 1.

### 1.8 Resource dungeons — [Resource dungeons](https://runescape.wiki/w/Resource_dungeons)

One-time Dungeoneering XP on first entry. 22 dungeons:

| Lv | Dungeon | XP | Lv | Dungeon | XP |
|---|---|---|---|---|---|
| 10 | Edgeville (chaos druids) | 1 100 | 60 | Taverley (blue dragons) | 7 000 |
| 15 | Dwarven Mine | 1 500 | 65 | Varrock Sewers | 8 500 |
| 20 | Edgeville (hill giants) | 1 600 | 67 | Dragontooth Island | 0 |
| 25 | Karamja Volcano | 2 100 | 70 | Chaos Tunnels | 9 600 |
| 30 | Daemonheim Peninsula Island | 2 400 | 75 | Al Kharid mining site | 11 400 |
| 35 | Baxtorian Falls | 3 000 | 80 | Brimhaven Dungeon | 12 800 |
| 40 | Flesh-hatcher Mhekarnahz | — | 82 | Polypore Dungeon | 13 500 |
| 45 | Mining Guild | 4 400 | 85 | Asgarnian Ice Dungeon | 15 000 |
| 50 | Braindeath Island | 0 (5 000 via quest) | 90 | Kal'gerion dungeon | 17 500 |
| 55 | Taverley (hellhounds) | 6 200 | 95 | Gorajo Hoardstalker | 30 000 |
| | | | 100 | Morytania Slayer Tower | 35 000 |
| | | | 115 | Edimmu resource dungeon | 100 000 |

### 1.9 In-dungeon skilling tables (these award their own skill's XP, not Dungeoneering XP)

**Mining** — [Dungeoneering/Mining](https://runescape.wiki/w/Dungeoneering/Mining)

| Ore | Lv | XP | Pickaxe | Lv |
|---|---|---|---|---|
| Novite | 1 | 15 | Novite | 1 |
| Bathus | 10 | 27.5 | Bathus | 10 |
| Marmaros | 20 | 41 | Marmaros | 20 |
| Kratonium | 30 | 56.5 | Kratonite | 30 |
| Fractite | 40 | 71 | Fractite | 40 |
| Zephyrium | 50 | 85 | Zephyrium | 50 |
| Argonite | 60 | 100.5 | Argonite | 60 |
| Katagon | 70 | 117 | Katagon | 70 |
| Gorgonite | 80 | 131.5 | Gorgonite | 80 |
| Promethium | 90 | 148 | Promethium | 90 |
| — | — | — | Primal (boss drop) | 99 |

**Woodcutting** — [Dungeoneering/Woodcutting](https://runescape.wiki/w/Dungeoneering/Woodcutting)

| Tree | Lv | XP | Members |
|---|---|---|---|
| Tangle gum | 1 | 35 | no |
| Seeping elm | 10 | 60 | no |
| Blood spindle | 20 | 85 | no |
| Utuku | 30 | 115 | no |
| Spinebeam | 40 | 145 | no |
| Bovistrangler | 50 | 175 | no |
| Thigat | 60 | 210 | yes |
| Corpsethorn | 70 | 245 | yes |
| Entgallow | 80 | 285 | yes |
| Grave creeper | 90 | 330 | yes |

Hatchet tiers mirror the pickaxes: Novite 1, Bathus 10, Marmaros 20, Kratonite 30, Fractite 40,
Zephyrium 50, Argonite 60, Katagon 70, Gorgonite 80, Promethium 90, Primal 99.

**Fishing** — [Dungeoneering/Fishing](https://runescape.wiki/w/Dungeoneering/Fishing)

| Raw fish | Spot | Lv | XP |
|---|---|---|---|
| Heim crab | Heim crabs | 1 | 9 |
| Red-eye | Red-eye | 10 | 27 |
| Dusk eel | Dusk eels | 20 | 45 |
| Giant flatfish | Giant flatfish | 30 | 63 |
| Short-finned eel | Short-finned eels | 40 | 81 |
| Web snipper | Web snippers | 50 | 99 |
| Bouldabass (m) | Bouldabass | 60 | 117 |
| Salve eel (m) | Salve eels | 70 | 135 |
| Blue crab (m) | Blue crabs | 80 | 153 |
| Cave moray (m) | Cave morays | 90 | 171 |

**Cooking (plain fish rows)** — [Dungeoneering/Cooking](https://runescape.wiki/w/Dungeoneering/Cooking)

| Cooked | Lv | XP | Heals |
|---|---|---|---|
| Heim crab | 1 | 22 | 200 |
| Red-eye | 10 | 41 | 250 |
| Dusk eel | 20 | 61 | 500 |
| Giant flatfish | 30 | 82 | 750 |
| Short-finned eel | 40 | 103 | 1 000 |
| Web snipper | 50 | 124 | 1 250 |
| Bouldabass | 60 | 146 | 1 500 |
| Salve eel | 70 | 168 | 1 750 |
| Blue crab | 80 | 191 | 2 000 |
| Cave moray | 90 | 215 | 2 250 |

(The page also documents baked cave potato 1/9/25, gissel potato 1/12.5/110, edicap potato 1/16.7/700
and 30 further "<fish> potato" / "& gissel" / "& edicap" combinations at levels 3–99.)

**Firemaking** — [Dungeoneering/Firemaking](https://runescape.wiki/w/Dungeoneering/Firemaking)

| Branches | Lv | XP |
|---|---|---|
| Tangle gum | 1 | 25 |
| Seeping elm | 10 | 44.5 |
| Blood spindle | 20 | 65.6 |
| Utuku | 30 | 88.3 |
| Spinebeam | 40 | 112.6 |
| Bovistrangler | 50 | 138.5 |
| Thigat | 60 | 166 |
| Corpsethorn | 70 | 195.1 |
| Entgallow | 80 | 225.8 |
| Grave creeper | 90 | 258.1 |

**Smithing / Smelting** — [Dungeoneering/Smithing](https://runescape.wiki/w/Dungeoneering/Smithing)

| Bar | Lv | Smelt XP | Smith XP range |
|---|---|---|---|
| Novite | 1 | 7 | 10 – 14.5 |
| Bathus | 10 | 13.3 | 19 – 23.5 |
| Marmaros | 20 | 19.6 | 28 – 32.5 |
| Kratonite | 30 | 25.9 | 37 – 41.5 |
| Fractite | 40 | 32.2 | 46 – 50.5 |
| Zephyrium | 50 | 38.5 | 55 – 59.5 |
| Argonite | 60 | 44.8 | 64 – 68.5 |
| Katagon | 70 | 51.1 | 73 – 77.5 |
| Gorgonite | 80 | 57.4 | 82 – 86.5 |
| Promethium | 90 | 63.7 | 91 – 95.5 |

---

## 2. 950 cache evidence

All decoded facts below come from the four probes committed under `tools/` and their filtered output
under `reports/`. Run command used for the new probe:

```
source <project>/temp/skills4/tools.sh
s4_probe dungeoneering .../tools/Native950DungeoneeringSystemProbe.java \
    com.rs.game.player.client.Native950DungeoneeringSystemProbe
```

### 2.1 Enums that carry Daemonheim selection data (index 17)

| Enum | Size | Content |
|---|---|---|
| `9154` | 7 | `0=Any Theme 1=Frozen 2=Abandoned 3=Furnished 4=Abandoned 2 5=Occult 6=Warped` |
| `9157` | 4 | `0=Any Size 1=Small 2=Medium 3=Large` |
| `12064` | 6 | `1=Frozen 2=Abandoned 1 3=Furnished 4=Occult 5=Warped 6=Abandoned 2` |
| `17580` | 16 | `0=. 1= with 1 Prestige. … 15= with 15 Prestige.` |
| `3482` | 52 | contains `4775=Easy Daemonheim 4776=Medium … 4778=Elite Daemonheim` (area tasks) |

A full sweep of **8 677** enums with values found **no complexity table** at all — the two-value
Low/High complexity list is not an enum in this cache. Enum `17580` proves the 950 cache still carries
the **pre-remaster Prestige** strings; the wiki (post-May-2026) documents prestige as removed. Record
both: the cache is a 2024 snapshot, the wiki describes 2026 retail.

### 2.2 Daemonheim identities confirmed present (name + options decoded from the running cache)

**Start-room fixtures actually placed in the four reserved chambers** (room probe, chunks 14,624 /
14,626 / 14,630 / 14,632 — each has 155 of 256 free tiles):

`137198` Pedestal [Create] · `2342` Energy rift [Convert memories/Configure] · `49934` Spinning wheel
[Spin] · `49937`/`49939` Water trough [Fill vial] · `50035` Runecrafting altar [Imbue/Imbue runes/Imbue
staff] · `50191` Furnace [Smelt] · `50195`/`50196`/`50197` Anvil [Smith] · `50205` Summoning obelisk
[Infuse pouch/Renew points] · `50342` Door [Enter] · `51156` Dungeon exit [Climb up] · `53124` Group
gatestone portal [Enter/Replace].

**Resource objects present in the cache but NOT placed in any chamber's map data** (`skillNodeChunks=0`
across map squares 1,78 / 1,79):

* Trees, three id blocks × 10 species: `49705..49723`, `49725..49743`, `49745..49763` (Tangle gum,
  Seeping elm, Blood spindle, Utuku, Spinebeam, Bovistrangler, Thigat, Corpsethorn, Entgallow,
  Grave creeper), option **"Chop"**; stumps `49746..49764`.
* Rocks, two id blocks × 10: `49766..49784` and `49806..49824` (Novite, Bathus, Marmaros, Kratonite,
  Fractite, Zephyrium, Argonite, Katagon, Gorgonite, Promethium), option **"Mine"**.
* Fishing: object `49922` "Water" and NPC `2859` "Fishing spot" [Fish].
* Misc: `49866` Salve nettles [Pick], `49345` Locked chest [Open], `49348` Open chest [Search],
  `49265` Pillar of light [Light], `49268` Debris [Mine], `49297` Unholy font [Recharge-stats],
  `50076` Farming patch [Inspect], `49971` Cooking range (empty) [Add logs], `49972` Cooking range
  (with logs) [Light], `50346` Guardian door, `50350` Boss door, `51607` Water trough.

**Items** (all decode, all pinned in `reports/dungeoneering-probe-fourthpass.txt`):
ores `17630..17648`; bars `17650..17668`; branches `17682..17700`; raw fish `17797..17815`; cooked fish
`18159..18177`; burnt fish `18179..18197`; pickaxes `16295..16316`; hatchets `16361..16382`;
`17678` Tinderbox, `17776` Rune essence, `17796` Feather, `17489` Gatestone, `18829` Group gatestone,
`18201` Rusty coins, `17819/17821` Gissel/Edicap mushroom, `17448` Salve nettles, `17374/17375` Raw
vile fish/Vile fish; `15707` Ring of kinship, `30824` + `37411` Dungeoneering token, `15706`/`18508`/
`18509` Dungeoneering cape(s), `18510` hood, `19709`/`19710` master cape, `32747..32750` token boxes
(10/50/100/500), reward unlocks `18336` Scroll of life, `19670` Scroll of efficiency, `19890` Scroll
of cleansing, `18338` Gem bag, `18339` Coal bag, `18337` Bonecrusher, `19675` Herbicide,
`19892` Amulet of zealots, `18335` Arcane stream necklace, `18363` Farseer kiteshield, `18342` Law staff.

**Absent from the 950 cache** (probed by name, `reports/dungeoneering-probe-enums.txt`):
`Cave potato`, `Bovimastyx`, `Law altar`, `Dungeoneering tome`.

**NPCs** — the Daemonheim monster families are complete and level-banded:

| Family | 950 ids (combat levels) |
|---|---|
| Giant rat (Dungeoneering) | `10480`(4) `10481`(14) `10482`(25) `10483`(36) `10484`(47) `10485`(58) `10486`(70) |
| Ice spider | `10157`(1) … `10167`(70) |
| Ice warrior | `10225`(1) `10226`(14) `10227`(28) `10228`(42) `10229`(56) `10230`(70) `10231`(84) `10232`(98) `10233`(112) `10234`(126) `10235`(138) |
| Ice giant | `10762`(18) … `10769`(138) |
| Hobgoblin | `10236`(14) … `10244`(126) |
| Hill giant | `10706`(14) … `10715`(112) |
| Dungeon spider | `10496`(5) … `10505`(94) |
| Forgotten warrior/mage/ranger | `10246..`, `10549..`, `10309..` |
| Bosses (frozen) | Gluttonous behemoth `9948..9959`, Astea Frostweb `9965..9976`, Icy Bones `10040..10051`, Luminescent icefiend `9912..9923`, Plane-freezer Lakhrahnaz `9929..9940`, To'Kash `10024..10035` |
| Camp NPCs | `9711` Marmaros the rewards trader, `9712` Dungeoneering tutor, `9713` Thok of Daemonheim, `11226`/`20523`/`31073` Smuggler |

The Giant rat combat-level ladder `4/14/25/36/47/58/70` **matches the wiki's
[Giant rat (Dungeoneering)](https://runescape.wiki/w/Giant_rat_(Dungeoneering)) versions exactly**.

### 2.3 Map-data evidence for the procedural room library

150 Daemonheim template map squares have both terrain (file 3) and locations (file 0) in cache index 5:
regionX 1–9 × regionY 66–87 plus scattered squares up to regionY 100
(`reports/dungeoneering-probe-system.txt`, `map squares probed=656 terrainPresent=150 locsPresent=150`).
All four 910 `START_ROOM` chunks resolve to present archives (`9985` for chunks 14,624/626/628/630 and
`10113` for 14,632). **The room template library is present in the 950 cache.**

### 2.4 Interface evidence

Every legacy Dungeoneering interface **fails to decode** with the engine's 910 `IComponentDefinitions`
parser (`IllegalStateException: if1`):

| Interface | 910 use | Components | Decode |
|---|---|---|---|
| `933` | WINterface | 311 | FAIL |
| `938` | tutor/journals | 71 | FAIL |
| `940` | reward shop | 8 | FAIL |
| `942` | floor complete | 12 | FAIL |
| `944` | skills chatbox | 149 | FAIL |
| `945` | dungeon map overlay | 43 | FAIL |
| `947` | party interface | 762 | FAIL |
| `949` | party invite | 71 | FAIL |
| `993` | ring of kinship | 154 | FAIL |
| `116` | binds | 152 | FAIL |
| `1178` | dungeon toolbelt | 201 | FAIL |
| `91` / `131` | minigame tab / shop | 55 / 18 | FAIL |
| `951` | — | 69 | decoded, 0 hooked |

Independently, `resources/native950/ui-bindings-950.json` binds exactly **eleven** interfaces
(`xp_popups` 1213, `root` 1477, `game_view` 1482, `minimap` 1465, `skills` 1466, `action_bar` 1430,
`backpack` 1473, `worn_equipment` 1462, `bank` 517, `all_chat` 137, `compass` 1919). No Dungeoneering
interface is bound, and `Native950PacketDispatcher.iface()` turns any unbound 910 interface id into a
counted `UnboundIdException` drop (`Native950PacketDispatcher.java:261`).

---

## 3. (A) Inaccuracies

Severity: **high** = wrong reward magnitude or wrong retail identity a player would notice immediately;
**medium** = wrong shape of a real mechanic; **low** = cosmetic / naming.

| # | Item / method | Current value | Wiki value | Cache value | Wiki page | Severity |
|---|---|---|---|---|---|---|
| A1 | `Native950Dungeoneering.exit` token award ratio | `tokens = baseXp / 10` (10 %) | `floor(0.20 × XP)` (20 %) | — | [Dungeoneering token](https://runescape.wiki/w/Dungeoneering_token) | **high** |
| A2 | `BASE_XP = 150` ordinary run, flat at every level | `Base = floor×100 + ceil(60·e^(0.05·level))`; floor 1 at level 1 = 164, at level 99 = 8 571, at level 120 = 24 306 | curve verified 16/16 by probe | [Dungeoneering/Winterface](https://runescape.wiki/w/Dungeoneering/Winterface) | **high** |
| A3 | Challenge `baseXp = 450 + (level−20)×10` (linear 450→1 450) | no such mechanic; XP is floor-based with the modifier stack | — | [Dungeoneering/Winterface](https://runescape.wiki/w/Dungeoneering/Winterface) | **high** |
| A4 | No floor concept at all; one fixed room set | 60 floors, level requirement `2×floor−1`, 6 themes, unlock-in-order, F2P cap floor 35 | enum `9154`/`12064` carry the 6 theme names; probe confirms `2×floor−1` 12/12 | [Dungeoneering floors](https://runescape.wiki/w/Dungeoneering_floors) | **high** |
| A5 | No complexity concept | Low (−75 % XP, combat only) / High (0 %, all skills) | no complexity enum found in 8 677 enums | [Complexity](https://runescape.wiki/w/Complexity) | **high** |
| A6 | No size concept | Small +0 %, Medium +250 %, Large +500 %; solo difficulty +75/+150/+300 % | enum `9157` = `Any Size/Small/Medium/Large` | [Dungeoneering/Winterface](https://runescape.wiki/w/Dungeoneering/Winterface) | **high** |
| A7 | No prestige / floor-buff concept; `completed` is a bare counter | Prestige **removed**; replaced by a 5-buff cycle per theme floor, Large Floor XP Boost +25 % per 5 unique floors, capped +300 %, reset when progress = available floors | enum `17580` still holds the **pre-remaster** "with N Prestige." strings (cache is 2024, wiki is 2026) | [Dungeoneering/Prestige](https://runescape.wiki/w/Dungeoneering/Prestige), [Dungeoneering Remastered](https://runescape.wiki/w/Dungeoneering_Remastered) | **high** |
| A8 | Guardian NPC `88` "Dungeon rat" cb 18 | Dungeon rat is a Clock Tower / generic-dungeon NPC, not a Daemonheim monster; the all-floor Daemonheim vermin is **Giant rat (Dungeoneering)** at cb 4/14/25/36/47/58/70 | `10480`(4) `10481`(14) `10482`(25) `10483`(36) `10484`(47) `10485`(58) `10486`(70) — exact match to the wiki ladder | [Giant rat (Dungeoneering)](https://runescape.wiki/w/Giant_rat_(Dungeoneering)), [Dungeon rat](https://runescape.wiki/w/Dungeon_rat) | **high** |
| A9 | Fixed 3 (or 9) guardians regardless of level | Monster selection scales with floor/theme; mobs-killed modifier ranges −10 % … +10/20/30 % | full level-banded families present (§2.2) | [Dungeoneering floors](https://runescape.wiki/w/Dungeoneering_floors) | medium |
| A10 | No death penalty | −6 % per death, capped −24 % at 4 deaths; death currently just aborts the run with no reward | — | [Dungeoneering/Winterface](https://runescape.wiki/w/Dungeoneering/Winterface) | medium |
| A11 | No bonus-room modifier | 0 … +60 % small, 0 … +110 % medium, 0 … +360 % large | 150 template map squares present | [Dungeoneering/Winterface](https://runescape.wiki/w/Dungeoneering/Winterface) | medium |
| A12 | Tokens accumulate but cannot be spent | Tokens buy Daemonheim Rewards, including **Dungeoneering XP at 1:1** | Marmaros `9711`, token items `30824`/`37411`, boxes `32747..32750` all decode | [Dungeoneering token](https://runescape.wiki/w/Dungeoneering_token), [Daemonheim Rewards](https://runescape.wiki/w/Daemonheim_Rewards) | medium |
| A13 | Challenge level gate 20 is invented | The real level gates are the per-floor `2×floor−1` requirements | — | [Dungeoneering/Level up table](https://runescape.wiki/w/Dungeoneering/Level_up_table) | medium |
| A14 | `verifiedTutor` requires option "Talk to" only | NPC 9712 in 950 has `Talk to / Open journal / Set outfit appearance`; journals and outfit are unexposed | probe: `9712 Dungeoneering tutor [Talk to, null, Open journal, Set outfit appearance, null]` | [Dungeoneering tutor](https://runescape.wiki/w/Dungeoneering_tutor) | low |
| A15 | Ring of kinship exposes only 2 of its 5 options | Cache options are `Open party interface / Wear / Teleport to Daemonheim / Passive effects / Destroy`; "Passive effects" is the post-remaster class system | probe: item `15707` option list | [Ring of kinship](https://runescape.wiki/w/Ring_of_kinship) | low |
| A16 | No theme-completion token bonus | 15 000 / 30 000 / 45 000 / 60 000 / 75 000 / 90 000 for first completion of the final Frozen / Abandoned 1 / Furnished / Abandoned 2 / Occult / Warped floor (floors 11/17/29/35/47/60) &mdash; the page's **Milestones** table; the four-value reading in an earlier draft of this row missed the Occult and Warped entries | — | [Dungeoneering floors](https://runescape.wiki/w/Dungeoneering_floors) | low |
| A17 | Notes claim tokens are "one tenth of base XP … drawn from Dungeoneering" | The wiki has always said 20 % | — | [Dungeoneering](https://runescape.wiki/w/Dungeoneering#Rewards) | low (doc) |
| A18 | Dead 910 tables would be wrong if revived: `DUNGEON_SIZE_BONUS {0, .07, .15}`, `COMPLEXIYY_PENALTY_BASE {.32,.35,.37}`, `MAX_BONUS_ROOM .13`, complexity 1–6, `XP_RATE 4`, `getXPForFloor = Σ floor(i+100·1.3^(i/10))` | size +0/+250/+500 %, complexity Low/High, bonus rooms up to +360 %, `floor×100 + ceil(60·e^(0.05·L))` | — | [Dungeoneering/Winterface](https://runescape.wiki/w/Dungeoneering/Winterface), [Complexity](https://runescape.wiki/w/Complexity) | medium (latent) |

---

## 4. (B) Missing content, with feasibility and priority

Feasibility key: **data** = rows/tables on an existing code path; **code** = moderate new logic on
existing verified surfaces; **system** = needs an unbound UI, instancing, or a large subsystem.

| # | Missing content | Feasibility | Priority | Notes / evidence |
|---|---|---|---|---|
| B1 | Correct floor-XP formula `floor×100 + ceil(60·e^(0.05·level))` with the full modifier stack | **code** | **high** | Pure arithmetic inside `Native950Dungeoneering`; probe proved the curve 16/16 |
| B2 | Token award at 20 % of final XP, floored | **code** | **high** | One-line change plus the modifier stack |
| B3 | Floor selection 1–60 with the `2×floor−1` level gate and unlock-in-order rule | **code** | **high** | Use `Native950QuantityInput` (verified, `FRAME 1418` / `INPUT 1469`) for the number, existing dialogue for confirm; the 5-option dialogue cap forbids a 60-entry menu |
| B4 | Theme derivation from floor + theme names shown in dialogue text | **data** | **high** | Enum `9154`/`12064` give the exact retail strings; a new `resources/native950/dungeoneering-floors-950.tsv` can hold floor→theme→level rows |
| B5 | Complexity Low/High selection with the −75 % / 0 % penalty, High unlocked after one completion | **code** | **high** | Two dialogue options; no cache enum exists so the two labels are wiki-sourced |
| B6 | Size Small/Medium/Large selection with +0/+250/+500 % size and +75/+150/+300 % solo-difficulty bonuses | **code** | **high** | Enum `9157` supplies `Small/Medium/Large`; size maps to objective count in a bounded run |
| B7 | Floor-buff progression replacing prestige: per-theme tick-off, 5-buff cycle, Large Floor XP Boost +25 % per 5 unique floors capped +300 %, reset at progress = available floors | **code** + **data** | **high** | Needs new saved state (see §6); buff list is wiki-sourced |
| B8 | Deaths modifier −6 % per death up to −24 % (and dying inside the run no longer voiding it outright) | **code** | **high** | Requires a per-run death counter and a "return to start room" instead of full abort |
| B9 | Mobs-killed modifier −10 % … +10/20/30 % at 80 % of spawned | **code** | **high** | The objective ledger already counts kills; add the spawned/killed ratio |
| B10 | Bonus-rooms modifier 0 … +60/110/360 % | **code** | medium | Needs the bounded run to have optional sub-areas; achievable as extra reserved chunks or extra objective groups, not as retail rooms |
| B11 | Correct Daemonheim guardian identities scaled by floor (Giant rat 4→70, Ice spider 1→70, Ice warrior 1→138, Ice giant 18→138, Hobgoblin 14→126, Hill giant 14→112, Dungeon spider 5→94) | **data** | **high** | All ids decode; see §2.2 |
| B12 | `Native950NpcCombatCatalog` rows for the banded Daemonheim NPCs | **data** | **high** | Probe shows `10481..10484`, `10226..10233`, `10763..10765`, `10158/10159`, `10247..10250`, `10041/10042` all report **"missing authored combat row"**; `10485/10486` report an implausible `hp=811`, `10480` `hp=53`, `10040` `hp=1` |
| B13 | Daemonheim Woodcutting: 10 trees × 3 id blocks, levels 1–90, XP 35–330, tiered hatchets | **code** + **data** | medium | `Native950Woodcutting.definition(name, options)` only matches option **"Chop down"** and 11 surface names (`Native950Woodcutting.java:44-62`); Daemonheim trees use option **"Chop"** — needs a new branch or a Daemonheim-owned resource module |
| B14 | Daemonheim Mining: 10 ores, levels 1–90, XP 15–148, tiered pickaxes | **code** + **data** | medium | Option is "Mine", which `Native950Interactions.java:780` already routes; `Native950Mining.definition` must learn the Daemonheim rock names |
| B15 | Daemonheim Fishing: 10 spots, levels 1–90, XP 9–171 | **code** + **data** | medium | Fishing spot NPC `2859` and object `49922` decode; `Native950Fishing.isFishingSpot` needs the Daemonheim spot names |
| B16 | Daemonheim Cooking: 10 plain fish (1–90, 22–215 XP) + 30 potato combinations + burnt variants | **code** + **data** | medium | Cooking range `49971`/`49972` (Add logs → Light) is a two-stage object the current Firemaking/Cooking path does not model |
| B17 | Daemonheim Firemaking: 10 branch types, levels 1–90, XP 25–258.1 | **code** + **data** | medium | Branches `17682..17700` have a "Light" inventory option |
| B18 | Daemonheim Smelting/Smithing: 10 bars, levels 1–90, smelt XP 7–63.7, smith XP 10–95.5 | **code** + **data** | medium | Furnace `50191` and Anvils `50195/50196/50197` **are placed in all four chambers** — the stations already exist |
| B19 | Resource dungeons: 22 one-time Dungeoneering XP awards, levels 10–115, 1 100 → 100 000 XP | **code** + **data** | **high** | This is the only non-floor Dungeoneering XP source a normal 1–120 progression uses; needs per-dungeon entry objects and a saved "claimed" bitmask |
| B20 | Token spending: Daemonheim Rewards including XP-for-tokens at 1:1 | **code** | medium | No shop interface is bound; expose through `Native950Dialogues` (5 options) or the production Make-X menu |
| B21 | Theme-completion token bonuses 15 000 / 30 000 / 45 000 / 60 000 | **data** | low | Depends on B7's per-theme tick-off state |
| B22 | Binds: 1/2/3/4/5 bound items at levels 1/20/50/90/120, plus one 125-stack | **code** | medium | No bind interface (116) is decodable; a dialogue/`;;` surface can bind by item |
| B23 | Smuggler shop (`11226`/`20523`/`31073`) and Daemonheim starter gear | **code** | medium | NPC decodes with no Attack option; needs a dialogue-driven shop |
| B24 | Dungeoneering cape / master cape at 99 / 120 from Thok (`9713`) | **data** | low | Items `15706`, `18508`, `18509`, `18510`, `19709`, `19710` all decode |
| B25 | `;;nxt daemonheim` dev teleport | **data** | low | No Dungeoneering entry exists in `Native950DevelopmentCommands` |
| B26 | Journals (tutor option "Open journal") and outfit appearance (tutor option "Set outfit appearance") | **system** | low | Both need unbound interfaces |
| B27 | Gatestone `17489` / Group gatestone `18829` / portal `53124` | **code** | low | The portal object is in every chamber; a two-tile teleport is implementable without a UI |

---

## 5. (C) Out of reach — with the concrete blocker

### C1. **Porting the 910 procedural `DungeonManager` onto 950 map data — NOT FEASIBLE**

Verdict: **blocked by the client protocol, not by the map data.** Evidence, in order of decisiveness:

1. **`REBUILD_REGION` is unimplemented and explicitly unverified.**
   `game/com/rs/game/player/client/Native950PacketDispatcher.java:784`:
   ```java
   @Override public void sendDynamicMapRegion(boolean sendLswp) {
       strict("sendDynamicMapRegion", "REBUILD_REGION unverified", sendLswp);
   }
   ```
   `strict()` (line 202-207) throws `UnsupportedOperationException` whenever
   `-Dvalthyron952.strict` is true, which is the default (`Native950PacketDispatcher.java:74`).
   The only scene packet the 950 layer can emit is `REBUILD_NORMAL`
   (`network/com/rs/network/protocol/modern950/Native950Packets.java:628` `rebuildScene`, and
   `:602` `initialSinglePlayerScene`), whose header is a static-world header: `chunkY`, a mapSize byte
   that **must be 5 or the client aborts the packet and mis-parses the next rebuild**, `npcBits`,
   `chunkX`, `areaType`, `hash1`, `hash2`. It carries no per-chunk source coordinates and no rotation
   field. `DungeonManager` is built entirely on `MapBuilder.copy2RatioSquare(srcChunkX, srcChunkY,
   dstChunkX, dstChunkY, rotation, …)` (`DungeonManager.java:347`) plus
   `MapBuilder.findEmptyChunkBound` / `cutMap` / `destroyMap` (`:1729, :1732, :1231`). Those copies
   mutate the **server's** `Region` collision and object ledger only. Without `REBUILD_REGION` the 950
   client renders the *static* map at the destination coordinates — which the probe shows is empty
   (regions 590 at chunk 16–22,624 have `free=0/256` and no objects) — so the player would walk through
   an invisible, unrenderable dungeon. Binding `REBUILD_REGION` means reverse-engineering a new 950
   packet family (chunk table, rotation encoding, XTEA key list, the GPI gate-byte interaction noted in
   `sceneHeader`), which is a protocol-research project of its own, not a skill-pass change.

2. **Every Dungeoneering interface the port needs is undecodable and unbound.**
   The system probe decoded 0 of 13 legacy Dungeoneering interfaces: 933 (WINterface), 947 (party,
   762 components), 945 (dungeon map overlay), 940 (reward shop), 944 (skills chatbox), 993 (ring of
   kinship), 116 (binds), 1178 (dungeon toolbelt), 938, 942, 949, 91, 131 — all
   `IllegalStateException: if1` from the engine's `IComponentDefinitions` parser, meaning their 950
   component format is newer than the parser. Independently, `resources/native950/ui-bindings-950.json`
   binds only 11 interfaces, none of them Dungeoneering, and
   `Native950PacketDispatcher.iface()` (line 261) turns every unbound 910 interface id into a counted
   `UnboundIdException` drop. `DungeonController.sendInterfaces()` (`:258`) and its
   `sendOverlay(945,…)` (`:101`), `DungeonManager.sendInterface(933)` (`:1371`), `942` (`:1764`),
   `DungeonRewardShop` (`940`), `RingOfKinship` (`993`), `DungeoneeringBinds` (`116`) and
   `DungeoneeringToolbelt` (`1178`) would therefore all silently do nothing. The player would have no
   map, no party screen, no WINterface, no bind screen and no shop.

3. **The port's own numbers are wrong for current retail anyway.** `DungeonManager.getXPForFloor`
   (`:1516`) is `Σ_{i=1..floor} floor(i + 100·1.3^(i/10))` × {1,4,10} × `XP_RATE 4`, with
   `DUNGEON_SIZE_BONUS {0, 0.07, 0.15}`, `COMPLEXIYY_PENALTY_BASE {0.32, 0.35, 0.37}`,
   `MAX_BONUS_ROOM 0.13`, complexity 1–6, a prestige-average base
   (`averageXP = (floorXP + prestigeXP)/2`, `:1465`) and `tokens = totalXp/10`. None of that survives
   the current wiki: base is `floor×100 + ceil(60·e^(0.05·level))`, complexity is Low/High, size is
   +0/+250/+500 %, prestige is deleted, and tokens are 20 %. Every formula would have to be rewritten,
   so the port buys no correctness.

4. **What is NOT the blocker** (stated so the implementation agent does not waste effort chasing it):
   * The room template **map data is present**: 150 Daemonheim template map squares hold both terrain
     and locations in cache index 5 (`map squares probed=656 terrainPresent=150 locsPresent=150`), and
     all four 910 `START_ROOM` chunks resolve (archives `9985`, `10113`).
   * `MapBuilder.java` is present in the worktree and compiles.
   * Spawning objects into the **shared** `Region` does render: `Native950ObjectsView` publishes Region
     object mutations to the client, and `sendSpawnedObject` is a deliberate no-op because of that.
     So *bounded, statically-addressed* Daemonheim content works; only *dynamically-constructed*
     regions do not.

**Conclusion:** treat the 910 procedural system as permanently dead code for this revision. Build the
fourth pass on the four statically-addressed, already-verified chambers and make the *rewards, floors,
complexity, size and progression* accurate there.

### C2. Other out-of-reach items

| # | Item | Blocker |
|---|---|---|
| C2a | Multiplayer parties, party interface (947), invites (949) | `REBUILD_REGION` for shared instances; interface 947 undecodable (762 components); no native party/group subsystem |
| C2b | WINterface XP breakdown screen (933) | Interface 933 undecodable; the modifier breakdown must be printed as chat lines instead |
| C2c | Daemonheim Rewards shop UI (940) and Smuggler shop (91) | No shop interface bound anywhere in `ui-bindings-950.json`; must be a dialogue |
| C2d | Ring of kinship class/"Passive effects" screen (993) | Interface 993 undecodable |
| C2e | Bind management screen (116) and dungeon toolbelt (1178) | Both undecodable; binds must be exposed via dialogue/item option |
| C2f | Dungeon map overlay (945) | Undecodable; also meaningless without dynamic regions |
| C2g | Real puzzle rooms, skill doors, guardian/boss doors as retail room graph | Requires dynamic regions (C1) |
| C2h | Boss encounters with mechanics (Astea Frostweb, To'Kash, Gluttonous behemoth, …) | NPC ids decode, but every 910 boss class (`com.rs.game.npc.dungeonnering.*`) drives its fight through `DungeonManager`, projectiles, graphics and object animations; `sendGraphics`, `sendObjectAnimation`, `sendStillProjectile` are all `strict`/unverified in `Native950PacketDispatcher` |
| C2i | Ranged/Magic/Necromancy Daemonheim monsters | Probe reports "non-melee attack style is not ported" for `10831`, `10821`, `10460`, `10212`, `10791`, `10770`, `10560`, `10320`, `10024`, `9929`, `9912`, `9948..9950` — the shared native combat service is melee-only |
| C2j | Hard mode floors, Sinkholes, Elite Dungeons, Fremennik Sagas, Gorajo cards | Separate activities, each needing its own instancing and UI |
| C2k | Tutor "Open journal" and "Set outfit appearance" | Unbound interfaces |
| C2l | Items absent from the 950 cache: `Cave potato`, `Bovimastyx`, `Law altar`, `Dungeoneering tome` | Not in the cache at all; the Cooking potato chain therefore cannot use its retail base item |

---

## 6. Persistence needed (schema version 5)

Current Dungeoneering state in `Native950SkillProgress` (version 4): `int tokens`, `int completions`,
`boolean interrupted`. The plan below needs, appended as a clearly delimited block at the **end** of
`encode()` / `decode()` guarded by `version >= 5` (versions 1–4 must still decode):

| Field | Bytes | Bounds |
|---|---|---|
| `dgHighestFloorUnlocked` | `writeByte` | 0 … 60, rejected otherwise |
| `dgFloorTicks` | `writeLong` ×1 (60 bits used) | bit *n* = floor *n+1* ticked off since the last reset |
| `dgCurrentProgress` | `writeByte` | 0 … 60 |
| `dgFloorBuffCycle` | `writeByte` | 0 … 4 (position in the 5-buff cycle) |
| `dgLargeFloorXpStacks` | `writeByte` | 0 … 12 (12 × 25 % = the +300 % cap) |
| `dgHighComplexityUnlocked` | `writeBoolean` | true after the first completion |
| `dgThemeBonusClaimed` | `writeByte` | 6-bit mask, one bit per theme |
| `dgResourceDungeons` | `writeInt` | 22-bit mask of claimed one-time XP awards |
| `dgLastFloor`, `dgLastComplexity`, `dgLastSize` | `writeByte` ×3 | 1…60, 0…1, 0…2 — remembered selection |

Total 20 bytes. Every field must be range-validated on decode and the whole block rejected (throw
`IOException`) on any out-of-range value, matching the existing style.

---

## 7. (D) Prioritised implementation plan

### Step 1 — Accurate reward formula (fixes A1, A2, A3, A10; builds B1, B2, B8, B9)

* **Touch:** `game/com/rs/game/player/client/Native950Dungeoneering.java`.
* **New file:** `game/com/rs/game/player/client/Native950DungeoneeringRewards.java` — a pure, static,
  side-effect-free class:
  * `int levelXp(int level)` = `(int) Math.ceil(60.0 * Math.exp(0.05 * clamp(level, 1, 120)))`
  * `int floorXp(int floor)` = `floor * 100`
  * `int baseXp(int floor, int level)` = sum of the two
  * `double penaltyPercent(boolean lowComplexity, int deaths)` = `(lowComplexity ? -0.75 : 0) + (-0.06 * min(deaths, 4))`
  * `double bonusPercent(Size, int bonusRoomsOpened, int bonusRoomsTotal, int mobsKilled, int mobsSpawned, int largeFloorXpStacks)`
    implementing size +0/+250/+500 %, solo difficulty +75/+150/+300 %, bonus rooms up to
    +60/+110/+360 %, mobs killed linear from −10 % to +10/+20/+30 % reaching max at 80 % of spawned,
    and `min(stacks, 12) * 0.25`
  * `int finalXp(...)` = `(int) (base * (1 + penalty) * (1 + bonus))`
  * `int tokens(int finalXp)` = `(int) Math.floor(finalXp * 0.20)`
  * a hard assertion that the total modifier never exceeds `+10.10` for a high-complexity large run
* **Wire:** `Native950Dungeoneering.Run` gains `floor`, `complexity`, `size`, `deaths`,
  `mobsSpawned`; `State.claim()` calls `Native950DungeoneeringRewards.finalXp/tokens`.
  Delete the `baseXp/10` token line and the `450 + (level−20)*10` challenge ladder.
* **Acceptance checks to add:** `Native950DungeoneeringRewardsTest` (JUnit, pure) —
  level-XP table vs the 16 published rows; floor-1 level-1 small high-complexity solo =
  `(100 + 64) × 1.0 × (1 + 0 + 0.75 + mobsBonus)`; tokens = `floor(0.20 × xp)`; a 4-death run loses
  exactly 24 %; low complexity loses exactly 75 %; the maximum modifier equals +1 010 %.

### Step 2 — Floor, theme, complexity and size selection through the existing dialogue (A4, A5, A6, A13; B3–B6)

* **Touch:** `Native950DungeoneeringDialogue.java` (restructure the 5 options into a short chain, no
  more than 5 per screen), `Native950Dungeoneering.start(...)`.
* **Use:** `Native950QuantityInput` (verified surface, `FRAME 1418` / `INPUT 1469`) for the floor
  number 1–60; reject with a chat message when `level < 2*floor − 1` or when
  `floor > dgHighestFloorUnlocked + 1`.
* **New data file:** `resources/native950/dungeoneering-floors-950.tsv` —
  `floor \t theme \t levelRequired \t members \t themeFirstCompletionTokens`, 60 rows; theme names
  taken verbatim from enum `9154` (`Frozen`, `Abandoned`, `Furnished`, `Abandoned 2`, `Occult`,
  `Warped`).
* **New pin file:** `resources/native950/dungeoneering-fourthpass-950.properties` — see Step 6.
* **Acceptance checks:** floor 2 refused at level 1; floor 12 refused until floor 11 is completed;
  floor 36 (Occult) refused for a non-member profile if the engine models membership; High complexity
  refused until one completion exists; the selected floor/complexity/size survive a save round-trip.

### Step 3 — Floor buffs replacing prestige, and the schema-5 save block (A7; B7, B21)

* **Touch:** `Native950SkillProgress.java` (append-only version-5 block, §6),
  `Native950Dungeoneering.java` (capture/restore).
* **New file:** `Native950DungeoneeringProgress.java` — the tick-off rule (completing an already
  ticked floor ticks the lowest unticked floor of the same theme instead), the 5-buff cycle, the
  `stacks = currentProgress / 5` Large Floor XP Boost capped at 12 stacks, and the reset when
  `currentProgress == availableFloors`.
* **Acceptance checks:** completing floor 1 five times awards stacks 0,0,0,0,1 in the documented
  cycle order; a theme with no unticked floors awards no buff; progress resets at
  `availableFloors`; version-4 saves still decode; a version-5 blob with `dgHighestFloorUnlocked = 61`
  is rejected.

### Step 4 — Correct Daemonheim guardians and their combat rows (A8, A9; B11, B12)

* **Touch:** `Native950Dungeoneering.java` (replace `GUARDIAN = 88` with a floor-driven selection),
  `resources/native950/dungeoneering-fourthpass-950.properties` (pins).
* **New data file:** `resources/native950/dungeoneering-monsters-950.tsv` —
  `npcId \t name \t combatLevel \t size \t theme \t minFloor \t maxFloor` for the melee-capable
  families in §2.2 only (Giant rat `10480..10486`, Ice spider `10157..10167`, Ice warrior
  `10225..10235`, Ice giant `10762..10769`, Hobgoblin `10236..10244`, Hill giant `10706..10715`,
  Dungeon spider `10496..10505`, Skeleton `10630`/`10680`, Forgotten warrior `10246..10258`).
  Exclude every id the probe marks "non-melee attack style is not ported".
* **Also:** add the missing `Native950NpcCombatCatalog` rows for `10481..10484`, `10226..10233`,
  `10763..10765`, `10158..10167`, `10247..10258`, `10497..10505`, `10707..10715`, `10237..10244`,
  and re-derive the implausible `hp=811` for `10485`/`10486` and `hp=53` for `10480` from the wiki's
  Giant rat infobox.
* **Acceptance checks:** a floor-1 run spawns Giant rat `10480` (cb 4) and a floor-11 run spawns
  `10486` (cb 70); every id in the TSV resolves a combat profile; no id in the TSV is one the probe
  rejects; ownership refusal and exactly-once credit still hold.

### Step 5 — Resource dungeons (B19, high priority for a normal 1–120 progression)

* **New file:** `game/com/rs/game/player/client/Native950DungeoneeringResourceDungeons.java`.
* **New data file:** `resources/native950/dungeoneering-resource-dungeons-950.tsv` —
  `objectId \t x \t y \t plane \t levelRequired \t oneTimeXp \t name`, 22 rows from §1.8.
* **Wire:** one branch in `Native950Interactions.handlesObject` chain (next to the existing
  Dungeoneering branch at line 790/839); claimed state in the schema-5 `dgResourceDungeons` mask.
* **Acceptance checks:** first entry awards the listed XP once; re-entry awards nothing; entry below
  the level requirement is refused; the mask survives a save round-trip.

### Step 6 — Pins and preflight

* **New file:** `resources/native950/dungeoneering-fourthpass-950.properties` — every new id pinned
  with SHA-256 of its raw definition bytes, using the shifts already proven in the existing probes
  (item index 19 shift 8, npc 18/7, object 16/8, enum 17/8). The four committed probes already print
  ready-to-paste pin blocks for: objects `48496`, `49265`, `49268`, `49297`, `49345`, `49348`,
  `49705..49764`, `49766..49786`, `49806..49824`, `49866`, `49922`, `49934`, `49935`, `49937`,
  `49939`, `49971`, `49972`, `50035`, `50076`, `50191`, `50195..50197`, `50205`, `50342`, `50346`,
  `50350`, `51156`, `51607`, `53124`, `137198`, `2342`; items `15705..15707`, `17251..17289`,
  `17630..17700`, `17797..17815`, `18159..18197`, `18201`, `18335..18365`, `19669..19892`, `30824`,
  `32747..32750`, `37411`; npcs `88`, `9711..9713`, `9948..9950`, `10040..10042`, `10157..10159`,
  `10225..10233`, `10246..10250`, `10480..10486`, `10630`, `10680`, `10762..10765`, `11226`.
* **Touch:** `Native950DungeoneeringAssets.verifyCacheBindings()` to load the new properties file in
  addition to its 17 inline pins (keep the inline list unchanged to avoid a merge conflict).
* **Acceptance check:** `com.rs.tools.modern.Native950CachePreflight` still passes (it already calls
  `Native950Dungeoneering.verifyCacheBindings()` at line 56).

### Step 7 — Daemonheim in-chamber resources (B13–B18), only after Steps 1–6

* **New file:** `game/com/rs/game/player/client/Native950DungeoneeringResources.java` — spawns the
  Daemonheim trees/rocks/fishing spots into the free tiles of the reserved chamber
  (155 of 256 are free per chamber, measured) via `World.spawnObject`, which `Native950ObjectsView`
  publishes to the client. Owns its own level/XP tables so the surface Woodcutting/Mining/Fishing
  enums are untouched.
* **New data file:** `resources/native950/dungeoneering-resources-950.tsv` — one row per node:
  `kind \t objectOrNpcId \t name \t level \t xp \t productItemId \t tier`, from §1.9.
* **Touch (minimal):** one extra condition each in `Native950Interactions` line 778 (accept option
  "Chop" for Daemonheim trees) and line 780 (Daemonheim rock names).
* **Acceptance checks:** a level-1 chamber yields Tangle gum branches at 35 Woodcutting XP and Novite
  ore at 15 Mining XP; a level-89 player is refused Grave creeper (90); the node depletes and the
  object mutation is published; leaving the chamber removes every spawned node.

### Step 8 — Token spending and remaining low-priority items (B20, B22–B25, B27, A12, A14–A16)

* Token shop as a `Native950Dialogues` chain on Marmaros `9711` (XP-for-tokens 1:1 first, then a
  short fixed list of reward unlocks); `;;nxt daemonheim` teleport; Dungeoneering cape at 99 and
  master cape at 120 from Thok `9713`; theme-completion token bonuses; gatestone via portal `53124`.

### Step 9 — Regression and documentation

* Re-run `Native950DungeoneeringAcceptance`, `Native950DungeoneeringRoutingAcceptance`,
  `Native950DungeoneeringTest`, `Native950CombatSecondPassTest` (its lines 35–43 assert the old
  `baseXp` ladder and **must be rewritten**, not deleted — keep the objective-ledger assertions).
* Full `s4_compile dungeoneering` before the final commit.
* Rewrite `notes/Native950Dungeoneering.md` (it currently states the 10 % token rule, A17) and write
  `reports/dungeoneering.md`.

### Deliberately NOT in the plan

Dynamic regions, parties, the WINterface, real room graphs, skill/guardian/boss doors, bosses,
puzzles, hard mode, Sinkholes, Elite Dungeons, non-melee Daemonheim monsters, the bind/ring/toolbelt
interfaces, journals and outfit appearance. Every one of these is blocked by §5 C1 or C2 and must be
stated as a limitation, not approximated.

---

## 8. Probe sources and output committed with this report

| File | What it produces |
|---|---|
| `tools/Native950DungeoneeringAuditProbe.java` | NPC/object/item identity + combat-admission sweep → `reports/dungeoneering-probe-audit.txt` |
| `tools/Native950DungeoneeringFourthPassProbe.java` | Area types, start-room fixtures, resource/reward item families, varbits, pins → `reports/dungeoneering-probe-fourthpass.txt` |
| `tools/Native950DungeoneeringEnumProbe.java` | Unfiltered enum sweep, name→id resolution, reward-item check, pins → `reports/dungeoneering-probe-enums.txt` |
| `tools/Native950DungeoneeringRoomProbe.java` | Per-chunk interactive-object census of the Daemonheim map squares |
| `tools/Native950DungeoneeringSystemProbe.java` (new) | Legacy-interface decode test, full enum sweep, Level-XP curve verification, floor-level-requirement verification, map-square presence → `reports/dungeoneering-probe-system.txt` |

### 8.1 Dump cross-check

Every id named in §7 was cross-checked by name against
`<project>\dumps\{items,npcs,objects}.txt`; the full listing is
`reports/dungeoneering-dump-crosscheck.txt`. Result: **0 missing, 0 name mismatches** across
240 ids in 24 groups — 30 tree objects, 20 rock objects, 29 station/door/chest objects, 10 ores,
10 bars, 10 branches, 10 raw fish, 10 cooked fish, 10 burnt fish, 11 pickaxes, 11 hatchets, 35 misc
items, and NPC families Giant rat (7), Ice spider (11), Ice warrior (11), Ice giant (8), Hobgoblin (9),
Hill giant (10), Dungeon spider (10), Forgotten warrior (13), camp NPCs (8).

Two naming facts worth carrying into the implementation:

* The ore **item** at `17636` is named `Kratonium ore` while the ore **object** at `49772` / `49812`
  is named `Kratonite ore` and the bar at `17656` is `Kratonite bar`. Do not "correct" either — both
  spellings are the real 950 cache names and the wiki's Mining table uses `Kratonium ore` for the item.
* `Salve nettles` exists twice: object `49866` [Pick] and item `17448`.

---

## 9. Revision caveat (must be repeated in the implementation report)

The 950 cache is a 2024-era snapshot; the RuneScape Wiki now documents the May–June 2026
"Dungeoneering Remastered" rebalance. Where the two disagree the report records both:

* Enum `17580` still carries the **pre-remaster Prestige** strings; the wiki marks prestige deleted.
  The plan follows the wiki (floor buffs), because the cache stores only display strings, not the
  formula.
* No complexity enum exists in the cache at all, so the Low/High split is wiki-sourced.
* The Level-XP curve, floor×100 base, size/difficulty/bonus-room percentages and the 20 % token rule
  are all server-side values that the cache does not store, so the wiki governs them outright.

---

## 10. Corrections found during implementation

Recorded here so this audit is not left asserting something the implementation disproved. The full
account is in `reports/dungeoneering.md`.

1. **B12 / §2.2 "missing authored combat row" was measured against the wrong data root.** The probe
   that produced it read `Valthyron952/data`, which the `s4_run` helper pins with
   `-Dvalthyron952.data`. This branch's own `data/npcs/*.json` already carried repaired Daemonheim
   rows (committed in `2229a76`, line endings restored in `88cc2e9`). Against that root the shared
   `Native950NpcCombatCatalog` admits **all 37** guardian versions of the four melee families, and
   the hitpoints are the wiki infobox `lifepointsN` values, not `hp=811`/`hp=53`.
   The Hobgoblin, Dungeon spider, Forgotten warrior and Hill giant families genuinely do lack rows in
   both roots (7 of 44 admitted) and remain unbuilt.

2. **§1.2 and step 1 put complexity and deaths in the additive sum.** The Winterface page states
   that the modifiers "are then added together (with the exceptions of the Complexity and Deaths
   modifiers)" and that those two "are then applied multiplicatively to the total modifier". The
   implementation follows the page: `final = base x (1 + sum) x complexityFactor x deathFactor`.

3. **The planned "hard assertion that the total modifier never exceeds +10.10" is not assertable.**
   The page's 1010 % sentence predates its own 1 June 2026 patch note (solo difficulty +20 % ->
   +75/150/300 %, Floor XP Boost +10 % -> +25 % per stack); the current per-modifier table sums to
   +1490 % for a large high-complexity solo floor. No total cap is asserted.

4. **Step 2's `Native950QuantityInput` floor prompt is not usable.** That surface is bank-scoped: it
   requires a bank epoch and a container snapshot and has no free-integer mode. Floor selection is a
   paged five-row dialogue chain on the bound 1188 interface instead.

5. **Step 5's planned `Native950Interactions` edit was unnecessary.** Resource dungeons ride the
   single existing `Native950Dungeoneering.handlesObject` hook, so no shared router file changed.

6. **The resource dungeon table is 19 rows, not 22.** Flesh-hatcher Mhekarnahz, Braindeath Island and
   Dragontooth Island publish no one-time experience; the remaining 19 sum to exactly the 282 600 the
   wiki states as the total, which is what confirms the set. Their entrance objects and real world
   tiles were found by scanning all 32 768 map squares
   (`reports/dungeoneering-probe-resource.txt`): 29 "Mysterious entrance" placements exist, and four
   object ids appear twice, so the route matches on the exact `(id, x, y, plane)`.
