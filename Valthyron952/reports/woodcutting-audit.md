# Woodcutting audit (fourth skill pass, revision 950)

Audit stage only: no gameplay code was changed. This is the re-verified revision of the first audit draft: every current-implementation claim was re-read from the worktree sources, every wiki number was re-checked against the cached wikitext (TreeData/HatchetData modules, infoboxes, level-up table), every object/item id was re-checked in `dumps/objects.txt`/`dumps/items.txt`, and the item-param facts were re-extracted from the probe output; corrections are listed in section E. Probe sources and the decoded cache evidence they produced are under `reports/woodcutting-probe/` in this worktree (`WoodcuttingAuditProbe.java` + `LocTypeProbe.java`, a copy of `ObjectDefinitions` that keeps opcode-249 params; outputs `items-950.txt`, `sequences-950.txt`, `objects-choppable-950.txt`, `objects-candidates-950.txt`, `transform-parents-950.txt`, `map-placements-950.txt`, `map-main-surface-950.txt`, `varbits-950.txt`). Wiki pages were fetched with `s4_wiki woodcutting "<Page>"` into `temp/skills4/wiki/woodcutting/` (pages whose titles differ only by case were fetched by the API into `MapleTreeCap`, `ArcticPineCap`, `AcheyTreeCap`, `BlisterwoodTreeCap`, `BambooTree`, `GoldenBambooTree`, `BirdsNests`, `BirdsNestSeeds`, `BirdsNestRing`, `BirdsNestRedEgg`, `BirdsNestWoodSpirits`, `EnchantedBirdsNest`, `ObtainingBirdsNests`, `StrungRabbitFoot`).

Probe commands (Git Bash, after `s4_compile woodcutting`, exit 0):

```
javac -d temp/skills4/out/woodcutting-probe -cp <out>;<runtime-cp> WoodcuttingAuditProbe.java LocTypeProbe.java
java -Xmx3g -cp <probe>;<out>;<resources>;<runtime-cp> WoodcuttingAuditProbe <project>\cache items|seq|objects|transforms|map|mapmain <ids>|obj <ids>|item <ids>|varbit <ids>
```

`map` loaded every shipped map square read-only (10,333 squares with terrain+locations, 1 failed square) and counted every placed object that carries a Chop/Chop down/Cut down option itself or through a transform child.

Wiki pages relied on (all `https://runescape.wiki/w/<Title>`): Woodcutting, Woodcutting/Level up table, Pay-to-play Woodcutting training, Free-to-play Woodcutting training, Hatchets, Module:SkillUtils, Module:SkillUtils/TreeData, Module:SkillUtils/HatchetData, Module:Woodcutting chance calculator, Calculator:Woodcutting/Chance, Template:Woodcutting chance calculator/data, Template:Woodcutting fell chances, Tree, Dead tree, Evergreen, Oak, Willow, Teak, Maple Tree, Acadia tree, Arctic Pine, Eucalyptus tree, Mahogany, Hollow tree, Achey Tree, Yew, Magic tree, Cursed magic tree, Elder tree, Choking ivy, Creeping ivy, Bamboo (tree), Golden Bamboo (tree), Crystal tree, Eternal magic tree, Blisterwood Tree, Bloodwood tree, Tree stump, Bird's nests, Bird's nest (seeds), Bird's nest (ring), Bird's nest (red egg), Bird's nest (wood spirits), Enchanted bird's nest, Template:Obtaining bird's nests, Strung rabbit foot, Wood box, Template:Wood box types, Skillchompa, Dragon hatchet, Crystal hatchet, Inferno adze, Imcando hatchet, Logs.

---

## 1. Current implementation inventory (what exists today, exhaustively)

### 1.1 Routing and admission

| Item | Current behaviour | File |
|---|---|---|
| Object option | `Native950Interactions.skillOption`: option text `"Chop down"` (case-insensitive) **and** `Native950Woodcutting.isTree(object)`; `processSkillApproach` calls `Native950Woodcutting.start(player, object)` after the collision-aware approach. | `game/com/rs/game/player/client/Native950Interactions.java` lines 778, 841 |
| Admission | `Native950Woodcutting.definition(WorldObject)`: object type 10/11 only (`Native950Scenery.isHarvestableShape`), `loaded`, `transforms == null`, 1<=size<=16, then name+options dispatch. | `Native950Woodcutting.java` |
| Name dispatch | lower-cased name must be one of `tree, evergreen, dead tree, oak, willow, maple tree, mahogany, teak, yew, magic tree, elder tree` and some option must equal `Chop down`. Maps to `TreeDefinitions.NORMAL/EVERGREEN/DEAD/OAK/WILLOW/MAPLE/MAHOGANY/TEAK/YEW/MAGIC/ELDER`. | `Native950Woodcutting.definition(String,String[])` |
| Action | `player.getActionManager().setAction(new Woodcutting(tree, type, null))`; native branch of the original 910 `Woodcutting` action (`checkNative`, `processNativeWithDelay`). | `content/com/rs/game/player/actions/woodcutting/Woodcutting.java` |
| Stale-object guard | `Native950Woodcutting.current(tree)` re-reads the region slot each tick and before each reward. Also reused by `Native950Cooking`, `Native950Thieving`, the bonfire "Add logs" path and `Native950ThievingHunterAcceptance` – its signature must be kept. | |
| Reach | `Native950Woodcutting.inReach` delegates to `Native950Mining.inReach` (adjacency + `RouteFinder`/`ObjectStrategy` route == 0, no alternative). Keep. | |
| Inventory | `Native950Skilling.hasSpace` before start and before every reward; `Native950Skilling.giveItem` (atomic container transaction) before `Skills.addXp`. | |
| Cancellation | `checkNative` fails on dead/finished/locked/out of reach/changed definition/stale slot; `stop()` clears the animation. | |

### 1.2 Tree table in use (`WoodcuttingDefinitions.TreeDefinitions`, native-reachable rows)

| Enum | Level | XP | Log id | Stump id (size) | Respawn (ticks -> s) | Fell roll (/256, from `getTreeFellChance`) | Base chance / ratio (`getBaseChopChance`, `getTreeRatio`) |
|---|---|---|---|---|---|---|---|
| NORMAL | 1 | 25 | 1511 | 1341 (1x1) | 8 -> 4.8 s | 96 | 80 / 2.0 |
| EVERGREEN | 1 | 25 | 1511 | 57931 (2x2) | 8 -> 4.8 s | 96 | 80 / 2.0 |
| DEAD | 1 | 25 | 1511 | 12733 (2x2) | 8 -> 4.8 s | 96 | 80 / 2.0 |
| OAK | 15 | 37.5 | 1521 | 1341 (1x1) | 15 -> 9 s | 32 | 45 / 3.125 |
| WILLOW | 30 | 67.5 | 1519 | 1341 (1x1) | 51 -> 30.6 s | 32 | 30 / 3.125 |
| TEAK | 35 | 85 | 6333 | -1 (tree removed, no stump) | 51 -> 30.6 s | 32 | 30 / 3.125 |
| MAPLE | 45 | 100 | 1517 | 31057 (1x1) | 72 -> 43.2 s | 32 | 16 / 3.125 |
| MAHOGANY | 50 | 125 | 6332 | 31057 (1x1) | 72 -> 43.2 s | 32 | 16 / 3.125 |
| YEW | 60 | 175 | 1515 | 1341 (1x1) | 94 -> 56.4 s | 32 | 6 / 3.125 |
| MAGIC | 75 | 250 | 1513 | 37824 (2x2) | 121 -> 72.6 s | 32 | 3 / 3.5 |
| ELDER | 90 | 325 | 29556 | 37824 (2x2) | 150 -> 90 s | 0 (5 min active / 10 min regrow timer in temporary attributes) | 3 / 3.5 |

Rows present in the enum but not reachable natively (no name mapping or rejected shape): FRUIT_TREES, IVY (68/332.5, no log, stump 46319), CURSED_MAGIC (82/250), BLOOD, JADE_ROOT_*, DONOR_TREE, the ten Daemonheim trees, CRYSTAL_TREE_SHARD, BAMBOO (90/202.5, log 37770, stump 104008), DREAM_TREE. `logBaseTime`/`logRandomTime` are unused by the native path.

### 1.3 Tools in use (`AxeDef`)

| AxeDef | Item | `level` (legacy only) | `power` | `emote` (unused natively) | `specialEmote` (emitted) | Native level gate |
|---|---|---|---|---|---|---|
| BRONZE | 1351 | 1 | 100 | 879 | 17091 | item param 771 = 1 |
| IRON | 1349 | 1 | 200 | 877 | 17090 | 771 = 10 |
| STEEL | 1353 | 6 | 300 | 875 | 17089 | 771 = 20 |
| BLACK | 1361 | 11 | 350 | 873 | 17088 | 771 = 25 |
| MITHRIL | 1355 | 21 | 400 | 871 | 17087 | 771 = 30 |
| ADAMANT | 1357 | 31 | 500 | 869 | 17086 | 771 = 40 |
| RUNE | 1359 | 41 | 600 | 867 | 17085 | 771 = 50 |
| INFERNO adze | 13661 | 61 | 700 | 10251 | 17093 | 771 = 60 |
| DRAGON | 6739 | 61 | 700 | 2846 | 17092 | 771 = 60 |
| CRYSTAL | 32645 | 71 | 800 | 25165 | 25064 | 771 = 70 |

`Native950Woodcutting.bestAxe`: highest `AxeDef` present in backpack, weapon slot or `Native950Toolbelt`, with a verified item pin, a verified sequence pin whose id equals item param 8835, and `getLevelForXp(WOODCUTTING) >= item param 771` (the native gate already reads the cache level; the `AxeDef.level` values are only used by the legacy `AxeDef.get` and `HatchetDefinitions`). `Native950Toolbelt.skillSupported` (line 69) admits only `AxeDef` ids, although `resources/native950/toolbelt-950.json` row base 1351 (varbit 18522, values 0..16) already lists 1351,1349,1353,1361,1355,1357,1359,6739,58073,58075,32645,58077,54890,58079,58244,58081,58247.

### 1.4 Mechanics in use

* Success roll (`Woodcutting.getWoodcuttingRoll`, native branch): `low = base + base/2 * (max(100,power)-100)/100` (double), `high = floor(low * ratio)`, `chance = low + (clamp(level,1,99)-1)*(high-low)/98`, floored and clamped to 1..254, success if `nextInt(255) < chance`. Uses the boosted level `getLevel(8)`, capped at 99. Base/ratio table above. Exposed as `Woodcutting.ordinaryChopChance(type, level, power)`.
* Cadence: `getWoodcuttingDelay` = 4 ticks (matches the wiki's 4-tick attempt delay).
* Felling: rolled only after a successful log, `nextInt(256) < chance` (table above), then `World.spawnObjectTemporary(stump, respawnDelay*600 ms)` or `World.removeObjectTemporary` when the stump id is -1.
* XP: one `Skills.addXp(WOODCUTTING, type.getXp())` per log, after the log is committed. Message "You get some <log>.".
* Animation: `AxeDef.specialEmote` (item param 8835, the cosmetic "Lumberjack Woodcutting" override named by struct 11172), replayed every 7 ticks.
* Elder tree: per-player `woodcuttingElderTree:<plane:x:y>:activeUntil/replenishUntil` temporary attributes, 5 min / 10 min, cleared on logout.
* Not present in the native path: bird's nests, wood boxes, inferno adze burning, skillchompas, lumberjack outfit, juju/wood spirits, Seer's headband, urns, special logs. (These exist only in the legacy 910 branch, e.g. `BirdNests.dropNest`, `woodcuttingSet`.)

### 1.5 Data, pins, tests, dev commands

* `resources/native950/woodcutting-assets-950.properties`: 10 sequence pins (17085-17093, 25064), 19 item pins (10 hatchets, 9 logs), 5 object pins (1341, 57931, 12733, 31057, 37824). No TSV; the tree table is the Java enum.
* Tests: `tests/modern947/Native950WoodcuttingTest.java` (7 name/curve tests); acceptance `Native950SkillingAcceptance` (Lumbridge tree: no-tool refusal, walk cancel, logs+XP, stump frame, respawn, full backpack, then firemaking), `Native950ToolbeltAcceptance` (bronze belt hatchet).
* Dev: `;;nxt skilling` gives 1351/590/1265 and moves to 3217,3258 (Lumbridge). No woodcutting-specific teleports.

---

## 2. Retail content (wiki, current) and cache identities

### 2.1 Success mechanic (wiki `Woodcutting#Mechanics`, `Module:SkillUtils`, `Module:SkillUtils/TreeData`, `Module:SkillUtils/HatchetData`)

```
chop      = tree.chance * 10000
tier_inc  = floor(chop / 2)
low       = chop + floor(tier_inc * (power - 100) / 100)
high      = floor(low * tree.ratio / 10000)          ; ratio 31250 for most trees
roll      = floor(low * (99 - level) / 98) + floor(high * (level - 1) / 98)   ; level = visible (boosted) level, NOT capped at 99
P(success)= (roll + 1) / (256 * 10000)               ; capped at 1
attempt delay = 4 ticks for every tree
```

Modifiers documented on the wiki (all optional content, not needed for the base skill): high-chance multipliers floored after each (sentinel outfit 1.05 / nature's 1.07, skillchompa 1.01-1.05, Ring of Whispers 1.03, overgrown idol 1.1, Menaphos rep 1.1 acadia only); Honed perk multiplies low and high (ceil); beaver familiar adds `floor(2 * floor(10*(high-low)/98) / 10)` to both. Hatchet proficiency: primal / bloom and blight get +20 power at level 106.

Tree data (TreeData module; XP = base XP passed to `addXp`):

| Tree | Level | XP | chance | ratio | fell (/256) | Logs |
|---|---|---|---|---|---|---|
| Tree (incl. dead, dying, evergreen, jungle, swamp) | 1 | 25 | 64 | 31250 | 96 | 1511 |
| Achey Tree | 1 | 25 | 64 | 31250 | -1 in TreeData ("standard tree felling mechanic does not apply"; the raw Achey/Woodcutting pages do not document its depletion) | 2862 |
| Oak | 10 | 37.5 | 32 | 31250 | 32 | 1521 |
| Willow | 20 | 67.5 | 16 | 31250 | 32 | 1519 |
| Teak | 30 | 85 | 15 | 31250 | 32 | 6333 |
| Creeping ivy | 35 | 162.5 | (not in TreeData; treat as Ivy family) | | | none |
| Maple Tree | 40 | 100 (110 with Seer's headband 2+) | 12.5 | 31250 | 32 | 1517 |
| Hollow tree | 45 | 82.5, or bark + 275 (`Hollow tree` page) / 357.7 (`Woodcutting` page) | 12 | 31250 | 32 | 3239 sometimes |
| Acadia tree | 50 | 80 | 16 | 31250 | 32 | 40285 |
| Arctic Pine | 54 | 145 | 8 | 31250 | 32 | 10810 |
| Eucalyptus tree | 58 (the Level up table lists it under level 55; the tree page infobox, body text and TreeData all say 58 - use 58) | 165 | 7 | 31250 | 32 | 12581 |
| Mahogany | 60 | 125 | 9.5 | 31250 | 32 | 6332 |
| Choking ivy | 68 | 332.5 | 7 | 18500 | 32 | none |
| Yew | 70 | 187.5 | 6 | 31250 | 32 | 1515 |
| Blisterwood Tree | 76 | 265 | 4 | 31250 | 64 | 21600 (quest) |
| Magic tree | 80 | 365 | 3 | 31250 | 32 | 1513 |
| Overgrown idol | 81 | 315 (page says 383.5) | 4 | 31250 | 0 | none |
| Cursed magic tree | 82 | 400 | as magic | | | 13567 (quest) |
| Bloodwood tree | 85 | 320 | 12 | 31250 | 64 | 24121 |
| Elder tree | 90 | 425 | 2.5 | 31250 | 0 (5 min active / 10 min regrow) | 29556 |
| Bamboo | 90 | 202.5 | 9 | 15000 | 8 | 37770 |
| Crystal tree | 94 | 350 | 7 | 18500 | 32 | none (geodes) |
| Golden Bamboo | 96 | 655.5 | 3.6 | 31250 | 0 (100 bamboo per plant per day) | 37771 |
| Eternal magic tree | 100 | 635 (647.7 at 103; +5%/+10% Perfect Cut) | 3.2 | 31250 | 0 (5-minute life, then stump 131908, 119.4 s) | 58250 |

Respawn (wiki infoboxes, `time` field): Tree/Dead/Evergreen 36-60 s random (infobox says 35.4-58.8 s); Oak, Willow, Teak, Maple, Acadia, Arctic pine, Eucalyptus, Mahogany, Magic 13.2 s (the Magic tree body text still says "always respawn in 3 minutes"; the infobox value 13.2 s is the post-2023 value); Yew 15 s; Choking ivy 38.4 s; Creeping ivy 33 s; Blisterwood 21 s; Eternal magic 119.4 s; Hollow, Achey, Bamboo: not stated.

### 2.2 Hatchets (wiki `Hatchets`, HatchetData; cache item params 771 = Woodcutting level, 485 = cutting power, 8835 = Lumberjack override sequence, 8827 = default chop sequence, 750/749 = wield level/skill)

| Hatchet | Item | Wiki level | Wiki power | Cache 771 | Cache 485 | Default chop seq (8827, 2140 ms) | Lumberjack seq (8835, 1850 ms) | Belt value (varbit 18522) |
|---|---|---|---|---|---|---|---|---|
| Bronze | 1351 | 1 | 100 | 1 | 100 | 12322 | 17091 | 0 |
| Iron | 1349 | 10 | 200 | 10 | 200 | 2847 | 17090 | 1 |
| Steel | 1353 | 20 | 300 | 20 | 300 | 880 | 17089 | 2 |
| Black | 1361 | 25 | 350 | 25 | 350 | 878 | 17088 | 3 |
| Mithril | 1355 | 30 | 420 | 30 | 420 | 876 | 17087 | 4 |
| Adamant | 1357 | 40 | 525 | 40 | 525 | 874 | 17086 | 5 |
| Rune | 1359 | 50 | 630 | 50 | 630 | 872 | 17085 | 6 |
| Dragon | 6739 | 60 | 800 | 60 | 800 | 870 | 17092 | 7 |
| Inferno adze | 13661 | 60 (+92 Firemaking) | 800 | 60 (749=11,750=92) | 800 | 12323 | 17093 | not beltable |
| Orikalkum | 58073 | 60 | 770 | 60 | 770 | 36534 | 36545 | 8 |
| Necronium | 58075 | 70 | 880 | 70 | 880 | 36519 | 36530 | 9 |
| Crystal | 32645 | 70 | 910 | 70 | 910 | 25170 | 25064 | 10 |
| Bane | 58077 | 80 | 990 | 80 | 990 | 36459 | 36470 | 11 |
| Imcando | 54890 | 80 | 1070 | 80 | 1070 | 35354 | 35364 | 12 |
| Elder rune | 58079 | 90 | 1150 | 90 | 1150 | 36489 | 36500 | 13 |
| Ember and glade | 58244 | 90 | 1185 | 90 | 1185 | 36474 | 36485 | 14 |
| Primal | 58081 | 100 (+20 power at 106) | 1265 | 100 (750=99) | 1265 | 36549 | 36560 | 15 |
| Bloom and blight | 58247 | 100 (+20 at 106) | 1300 | 100 (750=99) | 1300 | 36504 | 36515 | 16 |
| Dwarven army axe | 21340 | 1 | 100 | 1 | 100 | 35346 | 17096 | - |
| Blessed hatchet | 10491 | 30 (wiki: "equivalent to bronze", power tier 1) | 100 | 30 | **420** (cache) | 873 | 4243 | - |
| Sacred/volatile clay | 14108/14100 (29663/29655 charged) | 50 | 630 | 50 | 630 | 14108: 12338, 14100: 12325, 29663: 12324, 29655: 12325 | 17094/17095 | - |

The `Woodcutting#Mechanics` notes say the dwarven army axe is "equivalent to an iron hatchet", but HatchetData (power 100) and the cache (485 = 100) both say bronze-equivalent; use 100. The cache power values equal the wiki HatchetData values exactly (this cache post-dates the April 2026 aura overhaul: mithril-rune +5 %, orikalkum-bane +10 %, imcando+ +15 %). The only disagreement is the blessed hatchet (wiki tier 1 vs cache 420); per the brief the cache value is retail for this revision - record both. Sequences: every 8827 value is a 2140 ms loop whose left-hand item is the hatchet itself (`sequences-950.txt`); every 8835 value is the 1850 ms Lumberjack override (struct 11172 names it). Param 9216 is a 0 ms sequence; params 8822-8834 are the other cosmetic overrides. `AxeDef.emote` ids 867-879/2846 are now bound to item 10491 only.

### 2.3 Tree objects actually placed in the 950 map (probe `map`/`mapmain`; ids with options, no transforms unless stated)

| Retail tree | Placed ids (size) - placements on whole map | Sample surface coordinates | Stump candidate (size, evidence) |
|---|---|---|---|
| Tree | 38760 (1x1) 2128; 38783 (1x1) 1613; 38785 (1x1) 1504; 38782/38784/38786/38787/38788 (1x1) 169-724; 54787 (2x2) 1001; 54778 (3x3) 300; 57934/57964 86/206; 70060 (1753)/70063 (638); 104347-104352 (Anachronia/Havenhythe 78-194); 1276/1278 (2x2, 585/539, not on main surface); 2410/2411; 93384/93385 | 38760 @ 2336,3041; 38783 @ 2337,3053; 54787 @ 2256,3641; 54778 @ 2351,3578; Lumbridge acceptance already finds one at 3217,3258 | 1x1 -> 1341 (existing pin); 54787 -> 57931 (wiki Tree stump page id4); 54778 -> 54783 (wiki id4); 1276/1278 -> 1342/1343 (2x2, size match only) |
| Dead tree / Dying tree | 1282 (2x2) 1121; 1286 (1x1) 527; 1289 380; 1291 310; 1283 100; 69144 (1x1) 2624; 69139 840; 69141 515; 69142 620; 47594/47596 (1x1) 323/398; 47598/47600 (2x2) 253/232; 11866 143; 24168 Dying tree (1x1) 36; 37481-37483 | 1282 @ 2483,3333; 1286 @ 2361,3145; 69144 @ 2412,3199; 24168 @ 3235,3374 (Varrock) | 1282 -> 12733 (2x2, existing pin); 47594->47595, 47596->47597 (1x1), 47598->47599, 47600->47601 (2x2): adjacent-id "Tree stump" pairs; 69139-69144 -> 69140 (2x2)/1341 (1x1); 1286/24168 -> 1341 |
| Evergreen | the wiki `Evergreen` page ids 54778, 54787, 57934, 57964 are named "Tree" in this cache (examine "A hardy evergreen tree"); 91223/100759 "Evergreen" have no Chop option (decorative) | see Tree | 54783 / 57931 (wiki) |
| Swamp tree (normal logs per Level up table) | 2409 "Swamp Tree" 19; 3293, 3300, 9354, 9355, 9366, 9387, 9388, 58108, 58109, 58121, 58135, 58140-58142 (36-422 each) | 58142 @ 3496,3265 (Lumbridge swamp) | size-matched Tree stump (1341 / 12733) - not retail-verified |
| Achey Tree | 69554 (2x2) 165; 69556 (2x2) 73; 2023 (2x2) 3; option text is `Chop` | 69554 @ 2360,3044 (Feldip Hills) | 1342 (2x2, size match only) |
| Oak | 38731 (3x3) 1748; 38732 (3x3) 400; 37479 31; 11999 15; 1281 (3x3) 28 (not surface); 125563-125565 (Grove, via parents 125518-125522); 136329-136420, 137288/137289 (Havenhythe 3x3) | 38731 @ 2362,3428; 38732 @ 2361,3447; Draynor/Varrock/Lumbridge oaks are 38731/38732 | 38731 -> 38736, 38732 -> 38739 ("Oak" 3x3 without options; wiki `Oak` id pairs `38731, 38736` / `38732, 38739`) |
| Willow | 38616 (1x1) 387; 38627 (1x1) 189; 58006 (1x1) 27; 37480 6; 139/142/2210/2372 (instances); 125487-125489 (Grove parents 125524/125526); 135576-135588 (Havenhythe) | 38616 @ 2396,3407; 38627 @ 2392,3429; Draynor bank willows use 38616/38627 | 38725 ("Willow" 1x1 no options); 38717/38718 are 3x3 "Willow" stumps for the 3x3 variants |
| Teak | 9036 (1x1) 52 (also transform parent 82058 = [9037 stump, 9036]); 46275 (1x1) 8; 15062 (1x1) 1 | 9036 @ 2335,3048 (Castle Wars) / 2773,2698 (Ape Atoll) / 2837,2907 (Hardwood grove); 46275 @ 2595,3895 (Miscellania) | 9037 (1x1 "Tree stump"; confirmed by transform 82058) |
| Maple Tree | 51843 (2x2) 196; 46277 (2x2) 12; 4674 (2x2) 1 | 51843 @ 2592,3593 / 2646,3517 (Seers'); 46277 @ 2556,3859 (Miscellania) | 54766 (2x2, wiki Tree stump page id12) |
| Hollow tree | 2289 (1x1) 121; 4060 (2x2) 43 | 2289 @ 3579,3486; 4060 @ 3555,3486 (Haunted Woods) | 2289 -> 1341; 4060 -> 4061 (2x2, adjacent id) |
| Acadia tree | 109001 (1x1) 10; 109003 2; 109005 1; 109007 8; option text is `Cut down` | 109001 @ 3189,2722 (Menaphos Imperial district); 109003 @ 3304,3246 / 3471,3126; 109007 @ 3180,2747 | 109002 / 109004 / 109006 / 109008 (1x1 "Tree stump", interleaved ids) |
| Arctic Pine | 70057 (2x2) 97 | 2361,3802 (Neitiznot) | 70058 ("Arctic Pine" 2x2 without options; wiki page id = 70057, 70058) or 70059 "Tree Stump" 2x2 |
| Eucalyptus tree | 70066 (2x2) 19; 70068 (1x1) 25; 70071 (1x1) 24 | 2439,2842 / 2427,2819 / 2385,2832 (west of Oo'glog) | 70067 (2x2) / 70070 (1x1) / 70073 (1x1) (adjacent "Tree stump" ids) |
| Mahogany | 70075 (1x1) 10; 70076 (1x1) 7; 70077 6; 70074 (1x1) defined, 0 surface placements; 46274 (1x1) 3 | 70075 @ 2782,2949 (Kharazi); 70076 @ 2718,2710 (Ape Atoll) / 2822,3084 (Hardwood grove); 46274 @ 2599,3895 (Miscellania) | 70079 / 70080 / 70081 / 70082 ("Mahogany" 1x1 without options); 70078 (3x3) |
| Yew | 38755 (3x3) 147; 92442 (1x1, Prifddinas plane 1) 10; 125490 (Grove parent 125530); 12000/1309 instances | 38755 @ 2215,3136 (Lletya) / 2304,3466; Edgeville/Varrock/Seers yews are 38755 | 38758 ("Yew" 3x3 without options; wiki `Yew` id1 = 38755, 125490, 38758, 51645); 92442 -> 1341 |
| Magic tree | 63176 (2x2) 68; 92440 (1x1, Prifddinas plane 1) 8 | 63176 @ 2284,3137 (Lletya) / 2371,3426 / 2432,3410 (Gnome Stronghold) | 63179 (2x2 "Tree stump", adjacent id; 63178 is the 4x4 "Magic tree" model without options); 92440 -> 1341 |
| Choking ivy | wall objects, type 4/5: 470/670/673/675 (Falador 3011-3018,3393); 46318/46320/46322/46324 (Yanille 2410-2429,3061; Ardougne 2591-2597,3111; Castle Wars 2622,3304-3310; Varrock 3048,3327; Taverley 3233,3460); 66674/66676/66678 (Catherby 2939,3426-3430); 86561-86564 (Varrock palace north wall 3216-3219,3498); 92444 (Prifddinas plane 1); 125461-125463 (Grove) | above | 46319/46321/46323/46325, 66675/66677/66679, 125464/125465 ("Choking ivy stump"/"Ivy stump", per wiki `Choking ivy` id3); keep the wall object type/rotation |
| Creeping ivy | 137012-137017 (type 10, 1x1) 2-7 each; Havenhythe/Wendlewick (3440-3578, 1460-1684) | 137016 @ 3445,1684; 137014 @ 3460,1537 | 137018 / 137019 ("Creeping ivy stump", wiki id2) |
| Elder tree | **only through null-named transform parents**: 87512 (Piscatoris 2321,3599), 87514 (Gnome Stronghold 2426,3453), 87516 (Yanille 2572,3058), 87518 (Lletya 2296,3145, type 11), 87520 (Legends 2735,3402), 87522 (Edgeville 3091,3452, type 11), 87524 (Falador 3054,3318), 87526 (Rimmington 2929,3228), 87528 (Draynor 3095,3213), 87530 (Varrock 3260,3368); children `[87508 Elder tree (Chop down), 87509 Elder tree (Chop down), -1...]`, varbits 20594-20603 (varp 3881, one bit each). Grove elder: parent 125533 (3377,3543) -> 125584/125585, varbit 52992 bits 4-7 | matches every wiki `Elder tree#Locations` coordinate | state 1 = 87509 (branchless), no stump object |
| Bamboo | 104007 (1x1) 71 at Waiko (1740,11951 / 1850,11587); "Inferior bamboo" 104647 | The Arc only | 104008 "Bamboo stumps" (existing enum) |
| Golden Bamboo | 104009 defined; **0 placements** (Uncharted Isles are generated) | - | 104010 "Bamboo stumps" |
| Eternal magic tree | 131907 (3x3, options `Chop down, Identify`) 8 at Piscatoris (2325,3583 area); 137002/137004/137006 are Havenhythe plot parents (-> 137010) | 2329,3588 | 131908 (3x3, wiki Tree stump id21) |
| Crystal tree | 87533/87535 have only `Look at`; 87536 "Crystal tree shard" (Chop down) in an instance; 98535 "Branching crystal" (Crystal fragment, 80/160) 234 in 3975-4022,6469-6519 | - | quest/instance content |
| Cursed magic tree | 37821 (1 placement, 2862,4271 Spirit Realm) | - | 37822 |
| Blisterwood / Bloodwood | Blisterwood via parent 61321 (varbit 11039) -> 61325; Bloodwood via parents 70001-70006/94314/114334 (varbits 1701-1706, 25865, 45318) -> 4135/19153 | - | 31296 / 43493 |

Ordinary trees carry **no** opcode-249 params in this cache (the 2023 Woodcutting database is server-side); level, XP, chance, ratio, fell chance and respawn therefore come from the wiki, and only hatchet, log, nest, wood-box and wood-spirit numbers come from item params. Farming-grown "Oak tree"/"Willow Tree"/"Yew tree"/"Maple Tree"/"Magic Tree" 8396-8513, 13413-13424, 138076-138080 have Inspect/Guide/Remove/Move options only (Farming / player-owned house objects) and are not woodcutting trees.

### 2.4 Logs, nests, boxes, spirits (item params; all non-stackable except spirits)

* Logs and Light/Craft options: 1511 Logs, 1521 Oak, 1519 Willow, 6333 Teak, 1517 Maple, 40285 Acadia, 10810 Arctic pine (equip slot 5, `Light` in option 1), 12581 Eucalyptus, 6332 Mahogany, 1515 Yew, 1513 Magic, 29556 Elder, 58250 Eternal magic, 2862 Achey tree logs, 3239 Bark (no Light), 37770 Bamboo / 37771 Golden bamboo (Bundle/Destroy, untradeable), 21600 Blisterwood, 24121 Bloodwood (Fletch), 13567 Cursed magic, 47942 Jungle logs, 15289/15290 Special teak/mahogany log. The Firemaking port (`Log` enum + `Native950Firemaking.isSupportedLog`) already covers 1511, 2862, 1521, 1519, 6333, 10810, 1517, 6332, 12581, 1515, 1513, 13567, 29556; acadia 40285 and eternal 58250 are not in `Log` (Firemaking's domain).
* Bird's nests (Search/Search-all): 5073 seeds, 5074 ring, 5070 red egg, 5071 green egg, 5072 blue egg, 11966 raven egg, 5075 empty (Grind), 6693 crushed nest (Herblore recipe params: 2640=9, 2645=1, 2655=5075, 2697=10), 7413 cheap seeds, 54872 seeds+, 54874 ring+, 54876 wood spirits, 54878/54880/54882/54884 Imcando handle/base/top/head (param 8838 -> fragment 54886-54889), 58241 enchanted. Eggs 5076/5077/5078. Rings 1635/1637/1639/1641/1643; seeds 5312 acorn, 5283 apple, 5313 willow, 5284 banana, 5285 orange, 5286 curry, 5314 maple, 5287 pineapple, 5288 papaya, 5315 yew, 5289 palm, 5290 calquat, 5316 magic, 5317 spirit (all present in `items.txt`).
* Wood boxes (Fill/Empty/Inspect; params 2645 = box level, 2655 = log, 8836 = highest storable tree level): 54895 Wood box (1, logs, 8836=10), 54897 Oak (10, 20), 54899 Willow (20, 30), 54901 Teak (30, 40), 54903 Maple (40, 50), 54905 Acadia (50, 60), 54907 Mahogany (60, 70), 54909 Yew (70, 80), 54911 Magic (80, 90), 54913 Elder (90, 100), 58253 Eternal magic (100, 110). Wiki initial capacity 70, 80, 90, 100, 110, 120, 130, 140, 150, 160, 170 per log type (+10 at Woodcutting 5, 15, 25, 35, 45, 55, 65, 75, 85, 95, 105 => max 180..280); up to 30 item types; empties only at a bank/deposit box; bird's nests also storable (Grove tier 2 retail).
* Wood spirits (stackable, param 7832 = tree level): 54915 (1), 54916 Oak (10), 54917 Willow (20), 54918 Teak (30), 54919 Maple (40), 54920 Acadia (50), 54921 Mahogany (60), 54922 Yew (70), 54923 Magic (80), 54924 Elder (90), 58255 Eternal (100).
* Skillchompas 31595-31598, 40995 (params 770=14, 771=31/41/51/61/71; wiki: act as a hatchet tier / 1.01-1.05 high-chance multiplier, consumed per log, extra XP).

### 2.5 Bird's nest retail mechanics (wiki `Bird's nests`, `Template:Obtaining bird's nests`, `Bird's nest (seeds)` drop sources / DataTable)

* A nest may fall "on any chop attempt (successful or not)" next to the player; it despawns after 2 minutes; message "You find a bird's nest." (no Grove).
* Drop sources listed for nests: Oak, Willow, Teak, Maple, Hollow, Acadia, Arctic pine, Eucalyptus, Mahogany, Choking ivy, Creeping ivy, Yew, Magic, Cursed magic, Elder, Eternal magic, Overgrown idol, jungle vines - all "Rare". Normal/dead/achey trees, bamboo and crystal trees are not listed (crystal trees give geodes).
* Type distribution without Grove tier 3: the `Bird's nests` page carries it as a client-rendered `{{DataTable|schema=Bird's nest}}`; the raw wikitext and the parse API do not contain the numbers, and the DataTable backend was unreachable during this audit (HTTP 502). The first draft read roughly seeds 63-64 %, ring 32-33 %, egg 4 % from the rendered table; treat 635/325/40 per 1000 as an **approximation to be stated in the implementation report**, not a verified wiki value. The per-item seed and ring rarities below are verified from the raw `DropsLineReward` rows.
* Seeds nest (per 1000): acorn 214, apple 170, willow 135, banana 108, orange 85, curry 68, maple 54, pineapple 42, papaya 34, yew 27, palm 22, calquat 17, magic 13, spirit 11. Ring nest (per 100): gold 35, sapphire 40, emerald 15, ruby 9, diamond 1. Egg nests: one red/green/blue egg each; the red/green/blue split is not given.
* The per-attempt base rate is **not stated on the wiki** (only modifiers: +5/7 % sentinel, +300/400 % scrimshaw, +20 % Brooch, cape/rabbit foot unknown).

---

## A. Inaccuracies

Severity: **high** = wrong level/XP/rate for a 1-99 progression; **medium** = wrong timing/identity/collision; **low** = cosmetic or legacy-only.

| # | Item / method | Current value | Wiki value | Cache value | Wiki page | Severity |
|---|---|---|---|---|---|---|
| 1 | Oak tree level | 15 | 10 | n/a (no object params); wood spirit 54916 param 7832=10 | Woodcutting, Oak, Level up table | high |
| 2 | Willow tree level | 30 | 20 | spirit 54917 7832=20 | Woodcutting, Willow | high |
| 3 | Teak tree level | 35 | 30 | spirit 54918 7832=30 | Woodcutting, Teak | high |
| 4 | Maple tree level | 45 | 40 | spirit 54919 7832=40 | Woodcutting, Maple Tree | high |
| 5 | Mahogany level | 50 | 60 | spirit 54921 7832=60 | Woodcutting, Mahogany | high |
| 6 | Yew level / XP | 60 / 175 | 70 / 187.5 | spirit 54922 7832=70 | Woodcutting, Yew | high |
| 7 | Magic tree level / XP | 75 / 250 | 80 / 365 | spirit 54923 7832=80 | Woodcutting, Magic tree | high |
| 8 | Elder tree XP | 325 | 425 | - | Elder tree | high |
| 9 | Elder tree reachability | admission rejects `transforms != null`; world objects are null-named parents 87512-87530 -> never choppable | elder trees at 10 surface locations, 90 WC | parents 87512..87530 (varbit 20594..20603), children 87508/87509 | Elder tree#Locations, probe `transforms`/`mapmain` | high |
| 10 | Success formula | `low = base + base/2*(power-100)/100` in doubles, `high = floor(low*ratio)`, linear interpolation on 1..99, `/255`, floored once | integer formula in 1/10000 units, `floor` on each term, `(roll+1)/(256*10000)`, level not capped at 99 (110 max) | - | Woodcutting#Mechanics, Module:SkillUtils | high |
| 11 | Tree base chance / ratio | Tree 80 / 2.0; Oak 45; Willow 30; Teak 30; Maple 16; Mahogany 16; Ivy 14; Elder 3 / 3.5; Magic 3 / 3.5; Bamboo 18 / 3.125 | Tree 64 / 3.125; Oak 32; Willow 16; Teak 15; Maple 12.5; Mahogany 9.5; Ivy 7 / 1.85; Elder 2.5 / 3.125; Magic 3 / 3.125; Bamboo 9 / 1.5; Yew 6 (matches) | - | Module:SkillUtils/TreeData | high |
| 12 | Hatchet power | mithril 400, adamant 500, rune 600, dragon 700, adze 700, crystal 800 | 420, 525, 630, 800, 800, 910 | item param 485 = 420/525/630/800/800/910 | Module:SkillUtils/HatchetData, Hatchets | medium |
| 13 | `AxeDef.level` / `HatchetDefinitions` levels (legacy path, `AxeDef.get`, toolbelt add gate) | steel 6, black 11, mithril 21, adamant 31, rune 41, dragon/adze 61, crystal 71 | 20, 25, 30, 40, 50, 60, 70 | param 771 identical to wiki | Hatchets | low (native gate already reads 771) |
| 14 | Regular tree respawn | 8 ticks (4.8 s) for Tree/Dead/Evergreen | 36-60 s random (infobox 35.4-58.8 s) | - | Tree, Dead tree | medium |
| 15 | Oak / Willow / Teak / Maple / Mahogany respawn | 9 s / 30.6 s / 30.6 s / 43.2 s / 43.2 s | 13.2 s each | - | Oak, Willow, Teak, Maple Tree, Mahogany | medium |
| 16 | Yew / Magic respawn | 56.4 s / 72.6 s | 15 s / 13.2 s (Magic page body still says 3 min) | - | Yew, Magic tree | medium |
| 17 | Stump identity & footprint | 1341 (1x1) for 3x3 oaks 38731/38732 and 3x3 yew 38755; 31057 (1x1) for 2x2 maple 51843; 12733 (2x2) for 1x1 dead trees 1286/69144; 37824 (2x2) for 5x5 elder; teak removed with no stump | retail stump per tree ("Oak" 38736/38739, "Yew" 38758, 54766 maple, 9037 teak, "Mahogany" 70079-70082, 63179 magic, 54783/57931 evergreen, 70058 arctic pine, 109002.. acadia, 70067/70070/70073 eucalyptus) | object sizes from probe | Tree stump, Oak, Yew, Teak (transform 82058) | medium (a 1x1 stump under a 3x3 tree changes collision; a 2x2 stump under a 1x1 tree blocks tiles) |
| 18 | Elder stump / respawn | 37824 stump, 150-tick respawn, fell 0 | no stump; per-player 5 min active then branchless state (87509) for 10 min, "tracked through in-game time" | children 87508/87509 | Elder tree | medium |
| 19 | Chop animation | Lumberjack override (param 8835) | default chop animation | param 8827 (2140 ms loop, hatchet in left hand); 8835 is the cosmetic "Lumberjack Woodcutting" override (struct 11172) | - (cache) | low |
| 20 | Toolbelt hatchets | `Native950Toolbelt.skillSupported` (line 69) admits only `AxeDef` ids | any hatchet the player has the level for (not adze/blessed/clay/augmented) | toolbelt-950.json already lists 58073, 58075, 58077, 54890, 58079, 58244, 58081, 58247 | Hatchets | medium |
| 21 | Ivy admission | `IVY` row (68/332.5) exists but ivy objects are wall types 4/5 and named "Choking ivy"/"Ivy", so they are rejected; `checkNative` also requires a log item | Choking ivy 68 / 332.5, no logs, 38.4 s | 470.., 46318.., 66674.., 86561.., 92444 | Choking ivy | high (68-94 training method) |
| 22 | Bamboo row | level 90, XP 202.5, base 18 / ratio 3.125, respawn 30 ticks | 90, 202.5, chance 9, ratio 1.5, fell 8 | 104007 Waiko only | Bamboo (tree), TreeData | low (Arc) |
| 23 | Legacy bird's nest (`BirdNests.dropNest`) | 2 % per log, ring nest never awarded (5074 commented out -> 96 % seeds), 60 s ground time | nest on any attempt, seeds 63-64 % / ring 32-33 % / egg 4 %, 2 min | - | Bird's nests | low (legacy only; native path has none) |
| 24 | Cursed magic XP (enum row, unreachable) | 250 | 400 | - | Cursed magic tree | low |

## B. Missing content

Feasibility: **data** = rows on the existing action/table; **code** = moderate new logic on existing surfaces (router, `Woodcutting` action, varbits, backpack option router); **system** = unbound UI / instancing / large subsystem. Priority: **high** = needed for normal 1-99 (and 100-110) progression; **medium**; **low**.

| # | What | Ids (verified in `dumps/*.txt` and probe) | Feasibility | Priority | Notes |
|---|---|---|---|---|---|
| 1 | Data-driven tree table replacing the enum values for native play (level, XP, chance, ratio, fell, respawn, stump, log) | see 2.1/2.3 | data | high | New `resources/native950/woodcutting-trees-950.tsv`; keeps `TreeDefinitions` for legacy code |
| 2 | Wiki success formula (integer, 1/10000 units, `(roll+1)/2560000`, level to 110) | - | code | high | Replace `ordinaryChopChance` for the native branch; keep 4-tick cadence |
| 3 | Elder tree (90) through transform parents 87512-87530 (+125533 Grove) with per-player varbit states 20594-20603 (0 = 87508 full, 1 = 87509 branchless) | objects 87508, 87509, 87512-87530; varbits 20594-20603 (varp 3881) | code | high | Same pattern as `Native950Farming` (`getVarsManager().sendVarBit`, varbit/varp pins index 2 archives 69/60). 5 min active / 10 min regrow per player; no shared stump |
| 4 | Acadia tree (50 / 80 / 40285), option text `Cut down` | 109001, 109003, 109005, 109007; stumps 109002/4/6/8 | data + one router line (`"Cut down"`) | high (F2P 50-70 method) | Menaphos 3189,2722 / 3304,3246 (Al Kharid) / 3471,3126 (Sophanem); retail Menaphos entry is quest-gated, 3304,3246 is not |
| 5 | Choking ivy (68 / 332.5 / no logs / 38.4 s / nests) | 470, 670, 673, 675, 46318, 46320, 46322, 46324, 66674, 66676, 66678, 86561-86564, 92444, 125461-125463; stumps 46319, 46321, 46323, 46325, 66675, 66677, 66679, 125464, 125465 | code | high (68-94 method) | Needs `isHarvestableShape` widened to wall types 4/5 for this family, option text `Chop`, no-log reward path, stump keeps type/rotation |
| 6 | Creeping ivy (35 / 162.5 / no logs / 33 s) | 137012-137017; stumps 137018/137019 | code (same path as 5) | medium | Havenhythe (3440-3578,1460-1684); type 10 |
| 7 | Arctic pine (54 / 145 / 10810) | 70057; stump 70058 (or 70059) | data | medium | Neitiznot 2361,3802; retail requires The Fremennik Isles progress - not enforced here, state in report |
| 8 | Eucalyptus (58 / 165 / 12581) | 70066, 70068, 70071; stumps 70067, 70070, 70073 | data | medium | 2385-2481, 2818-2868 (Oo'glog) |
| 9 | Achey tree (1 / 25 / 2862, one log then depleted, option `Chop`) | 69554, 69556, 2023 | data + `"Chop"` router text | medium | Feldip Hills 2360,3044; TreeData `fell=-1` and no raw-text documentation of its depletion: use the normal-tree felling roll (96/256) and the normal-tree respawn as a stated approximation |
| 10 | Hollow tree (45 / 82.5 or bark 3239 + 275/357.7) | 2289 (1x1), 4060 (2x2); stumps 1341 / 4061 | code (secondary roll) | medium | Bark chance is not documented ("much more common" without bark); state the chosen split as an approximation |
| 11 | Dying tree / Swamp tree / extra "Tree" ids as normal trees | 24168 Dying tree; 2409, 3293, 3300, 9354, 9355, 9366, 9387, 9388, 58108, 58109, 58121, 58135, 58140-58142 Swamp tree; 70060, 70063, 104347-104352, 106287-106290, 110926-110933, 119457, 129641.., 131518.. Tree | data (name mapping "dying tree", "swamp tree") | medium | Level up table: swamp/jungle/dying trees give normal logs |
| 12 | New hatchet tiers: orikalkum 58073 (60/770), necronium 58075 (70/880), bane 58077 (80/990), imcando 54890 (80/1070), elder rune 58079 (90/1150), ember and glade 58244 (90/1185), primal 58081 (100/1265, +20 at 106), bloom and blight 58247 (100/1300, +20 at 106); dwarven army axe 21340 (1/100); sacred/volatile clay 14108/14100/29663/29655 (50/630); blessed 10491 (30/420 cache) | items as listed; sequences 8827/8835 per 2.2 | data (new `AxeDef`-like rows read from a TSV, power from param 485, level from 771) | high (60-99 progression uses these) | Toolbelt acceptance for beltable ones (`Native950Toolbelt.skillSupported`, line 69) |
| 13 | Inferno adze auto-burn (~1/3 per log: Firemaking XP for the log, no log kept) | 13661; Firemaking XP from `Log.getExperience` | code | low | wiki `Woodcutting#Types of hatchets`: "roughly 30 % chance"; not on ivy |
| 14 | Bird's nests in the native path | 5073/5074/5070/5071/5072 + Search rewards (2.4), 5075 empty, 6693 crushed via pestle 233 | code (ground item 200 ticks, backpack `Search`/`Search-all` hook in `Native950Interactions.backpack`) | medium | Base per-attempt rate is not on the wiki: choose and document one (the long-standing community figure is 1/256 per attempt) as an approximation; only the drop-source trees in 2.5 (level 10+ trees, hollow, ivy; not normal/dead/achey/bamboo); type split 635/325/40 per 1000 is itself an approximation (2.5); egg colour split unknown (use 1/3 each) |
| 15 | Wood boxes (11 tiers, Fill/Empty/Inspect, per-log capacity 70..170 + 10 per milestone level) | 54895..54913 odd, 58253; params 2645/2655/8836 | code + persistence (bounded per-log counters) | medium | Empty only at a bank; `backpack` hook for Fill/Inspect, bank hook for Empty; creation is Fletching (out of scope; `;;item`) |
| 16 | Eternal magic tree (100 / 635 / 58250; 5-minute life then stump 131908 for 119.4 s; Perfect Cut +5 %/+10 %; Lumberjack's Intuition) | 131907 (Piscatoris 2329,3588), stump 131908 | code (shared timer) / system for the timer bar + Identify | medium (needed for 100-110) | Base cut/XP is data-level; the on-tree progress bar and "Identify" are client UI (unbound) - implement the log/XP/timer without the bar and say so |
| 17 | Bamboo (90 / 202.5 / 37770; chance 9, ratio 1.5, fell 8) | 104007 Waiko (1740,11951) | data | low | Arc island; reachable only by `;;nxt`/`;;tele` |
| 18 | Magic/yew/ivy in Prifddinas (plane 1) | 92440 (1x1), 92442 (1x1), 92444 | data | low | plane-1 city objects |
| 19 | `;;nxt woodcutting` teleports | Draynor willows 3087,3232 (38616/38627 near 3090,3230), Varrock palace ivy 3217,3498, Seers' maples 2646,3517, Lletya yews/magics 2215,3136 / 2284,3137, Neitiznot pines 2361,3802, Oo'glog eucalyptus 2427,2819, Al Kharid acadia 3304,3246, Hardwood grove 2822,3084, Draynor elder 3095,3213, Piscatoris eternal 2329,3588, Wendlewick ivy 3445,1684, Feldip achey 2360,3044 | code (dev command) | medium | coordinates from `mapmain` samples / wiki |
| 20 | Skillchompas (31595-31598, 40995) as hatchet substitute + 1.01-1.05 high-chance | items verified | code | low | not ordinary training |
| 21 | Lumberjack outfit XP (+1 % per piece, +5 % set) 10939/10940/10941/10933 | items verified (params 749=8, 750=44) | code | low | XP multiplier must stay outside `Skills` (apply to base before `addXp` only if the brief's "base XP" rule allows - it does not; list as optional/documented deviation) |
| 22 | Special teak / mahogany logs (15289/15290) occasional drop | items verified | data | low | rate not on wiki |

## C. Out of reach (flagged, not to be built)

| What | Blocker |
|---|---|
| Golden bamboo 104009 (96 / 655.5) | Uncharted Isles are generated instances; 0 static placements in the 950 map |
| Crystal tree (94 / 350 / geodes) | 87533/87535 have only `Look at`; the active tree rotates by world timer and uses "Crystal tree shard" 87536 instances plus geode loot - needs the rotation/instance system |
| Cursed magic tree 37821 (82 / 400) | Spirit of Summer quest realm; single object in the Spirit Realm instance |
| Blisterwood 61325 (76 / 265) | Branches of Darkmeyer quest; parent 61321 varbit 11039 quest state |
| Bloodwood 4135/19153 (85 / 320) | Not ordinary training; logs turn to dust unless fletched at the tree; parents 70001-70006 varbit 1701-1706 |
| Overgrown idols 111307/114102 + jungle vines 111302-111305 (81) | Vine ring state machine, machete tool, Anachronia/Karamja scripting "unknown serverside scripting" (wiki) |
| Grove-only content: Woodcutters' Grove trees (parents 125502-125533 on varbit 52991/52992 default state = dead tree), bird's nest+ / Imcando fragment nests, wood spirits from nests, Grove auto-pickup | Fort Forinthry Grove construction tier system does not exist; default varbit state shows dead trees |
| Eternal magic tree progress bar, `Identify` option, Lumberjack's Intuition falling-leaves side effect, sharpening stones | Client UI/effects with no bound interface evidence; the log/XP/timer part is listed in B.16 |
| Perks (Honed/Refined), auras, sentinel outfits, scrimshaws, Brooch, Ring of Whispers, familiar (beaver) chance buffs, juju potions, urns, Seer's headband, incense sticks | Optional buff systems owned by other ports; formulas recorded in 2.1 for whoever ports them |
| Woodcutting cape/master cape, Wilfred shop, Woody pet, effigies, canoes, Tai Bwo Wannai jungle (machete), Daemonheim trees, Stealing Creation hatchets | Other subsystems (Dungeoneering has its own toolbelt/hatchets 16361-16381 already) |
| Wood box creation (Fletching recipe, 6 logs + knife) | Fletching skill's registry; box items can be granted with `;;item` for testing |

## D. Prioritised implementation plan

Owner classes stay: `ActionManager`, `Woodcutting` (native branch), `Native950Skilling`, `Skills.addXp`, `Native950SaveStore`. Keep `Native950Woodcutting.current/inReach/isTree/start/definition(String,String[])/itemEntry/animation/bestAxe` signatures (used by Cooking, Thieving, Toolbelt, acceptance programs and tests).

### D1. Data files (new, skill-owned)

1. `resources/native950/woodcutting-trees-950.tsv` - one row per **object id** (not per name): `objectId, family, level, xp10 (XP x10), chance10000, ratio10000, fell256, respawnMinTicks, respawnMaxTicks, logId, stumpId, optionText, shape(10|11|wall), notes`. Rows from section 2.3 (Tree ids -> 25/640000/31250/96/60-100 ticks/1511; Oak 38731 -> 10/375/320000/31250/32/22/1521/38736; ... Eternal 131907 -> 100/6350/32000/31250/0/199/58250/131908, etc.). Respawn ticks: 13.2 s = 22, 15 s = 25, 38.4 s = 64, 33 s = 55, 36-60 s = 60-100, 119.4 s = 199. Unstated respawns (Achey, Hollow, Bamboo) reuse the family value and are marked `approx` in the notes column.
2. `resources/native950/woodcutting-hatchets-950.tsv` - `itemId, name, level(=param 771), power(=param 485), chopSequence(=param 8827), lumberjackSequence(=param 8835), beltable, proficiencyLevel, proficiencyPower` for the 21 hatchets in 2.2 (dwarven army axe, blessed, sacred/volatile clay included; adze `beltable=false`).
3. `resources/native950/woodcutting-nests-950.tsv` - nest type weights (635/325/40 per 1000), seeds table (per 1000), ring table (per 100), egg ids, ground lifetime 200 ticks, per-attempt denominator (documented approximation).
4. `resources/native950/woodcutting-woodboxes-950.tsv` - `boxId, level, maxTreeLevel(param 8836), baseCapacity (70..170)`.
5. `resources/native950/woodcutting-fourthpass-950.properties` - pins (generated by a probe that hashes raw bytes; conventions: item index 19 shift 8, object 16/8, sequence 20/7, varbit index 2 archive 69 file id, varp index 2 archive 60 file id):
   * objects: every tree id and stump id in 2.3 (about 120 ids, including 87508, 87509, 87512-87530, 125533, 125584, 125585, 131907, 131908, 109001-109008, 70057-70059, 70066-70073, 70074-70082, 38731, 38732, 38736, 38739, 38755, 38758, 38616, 38627, 38725, 9036, 9037, 51843, 54766, 63176, 63179, 2289, 4060, 4061, 69554, 69556, 2023, 470, 670, 673, 675, 46318-46326, 66674-66679, 86561-86564, 92440, 92442, 92444, 125461-125465, 137012-137019, 24168, swamp/extra tree ids, 47594-47601, 69139-69144, 54778, 54783, 54787, 57931, 1282, 12733, 1286, 1341, 1342, 1343, 104007, 104008);
   * items: 58073, 58075, 58077, 54890, 58079, 58244, 58081, 58247, 21340, 10491, 14108, 14100, 29663, 29655, 40285, 10810, 12581, 2862, 3239, 58250, 37770, 5070-5078, 5073/5074, 5075, 6693, 233, 1635-1643 (odd), 5283-5290, 5312-5317, 54895-54913 (odd), 58253;
   * sequences: the 8827 default chop ids (12322, 2847, 880, 878, 876, 874, 872, 870, 12323, 25170, 36534, 36519, 36459, 35354, 36489, 36474, 36549, 36504, 35346, 873, 12324, 12325) and the new hatchets' 8835 ids (36545, 36530, 36470, 35364, 36500, 36485, 36560, 36515, 17096, 4243, 17094, 17095);
   * varbits 20594-20603 (and 52992 only if the Grove elder is ever bound; hashes already computed in `reports/woodcutting-probe/varbits-950.txt`). **Caveat:** the probe printed the same `varp-sha` for varps 3881, 10897 and 7903, so its varp hashing read the wrong archive/file; regenerate varp hashes with the reader used by the existing varbit/varp pins (confirm the index-2 archive ids against the existing pin files before use) and pin a varp only when the three hashes differ. Pinning the ten varbits alone is sufficient for the elder-tree binding.
   Existing pins in `woodcutting-assets-950.properties` are not edited.

### D2. Code (files/classes to touch)

1. `Native950Woodcutting` (skill-owned): load the TSVs; `definition(WorldObject)` resolves by **object id** first (falls back to the existing name dispatch for unlisted ids); accept transform parents whose child for the player's current varbit value is a listed tree (`ObjectDefinitions.transforms[varbitValue]`, `player.getVarsManager()`), accept wall shapes for the ivy family; `bestAxe` iterates the hatchet TSV (belt/backpack/weapon, level from param 771, power from param 485 with proficiency); `animation` returns the 8827 sequence (fallback 8835 if a pin fails); `verifyCacheBindings()` for every pinned id; keep old method signatures.
2. `Woodcutting.java` native branch (minimal, local edits): `checkNative` uses the row (no log requirement for ivy/hollow "no bark" results; achey single-log depletion; bark secondary roll); success roll via a new `Native950WoodcuttingRates.chance(row, power, level)` implementing the wiki integer formula; XP = row XP (x10 integer / 10.0) passed unchanged to `Skills.addXp`; felling uses row `fell256`, respawn random in `[min,max]` ticks; stump keeps the world object's type/rotation; elder/eternal timers; nest roll on every attempt (row family >= level 10 or ivy) -> `World.updateGroundItem(nest, tile, player, 200 ticks)`; adze burn hook.
3. `Native950Interactions`: extend `skillOption` (line 778) with `"Chop"` and `"Cut down"` option texts guarded by `Native950Woodcutting.isTree(object)`; in the instance method `backpack(...)` (line 1463) add one branch in the `handlesItem` style already used for `Native950Familiars`/`Native950Dungeoneering` (`if(Native950WoodcuttingItems.handlesItem(action.itemId(),itemOption)){walking();...;Native950WoodcuttingItems.item(player,action.slot(),action.itemId(),itemOption);observeInventory();return;}`) for nest `Search`/`Search-all`, empty-nest `Grind` (pestle 233 -> 6693; the crushed-nest recipe params 2640=9/2645=1/2697=10 are Herblore's - do not award Herblore XP here if Herblore's registry already owns it), wood box `Fill`/`Inspect`. `Empty` is only meaningful with the bank open, and `backpack(...)` rejects every ordinary option while `bankOpen` is true (the `if (bankOpen) { reject(...) }` line near the top): add the wood-box `Empty` check **before** that reject, moving stored logs into the bank through `Native950Banking`-style container transactions. Item catalog: `Native950ItemCatalog.withCurrentCache` only routes ordinary options for ids that some `itemEntry(id)` provider returns; `Native950Woodcutting.itemEntry` currently returns null for anything that is not a hatchet or a `Light` log, so add a `Native950WoodcuttingItems.itemEntry(id)` provider (nests 5070-5075/7413/11966, wood boxes 54895..54913 odd/58253, bark 3239, acadia/eternal logs if Firemaking's `Log` does not cover them) and merge it into the existing `for (Entry extra : new Entry[]{...})` list (one added element).
4. `Native950Toolbelt` line 69: accept ids from the hatchet TSV with `beltable=true` (keep the `AxeDef` check for the ten existing ids).
5. Elder trees: new `Native950ElderTrees` (per-player state keyed by parent object id: activeUntil/regrowUntil in game ticks; `player.getVarsManager().sendVarBit(20594+n, 0|1)` on login/region refresh and on state change - the same call `Native950Farming.refresh` uses with `configFileId`; block chopping while state 1 with the wiki message "This elder tree is regrowing and cannot be chopped yet."). The wiki states the 10-minute regrow only counts while the player is logged in, so keeping the timers in memory (temporary attributes, as today) and resetting on logout is an acceptable, stated approximation - **do not add elder persistence**. Persistence is needed only for wood-box contents: add a clearly delimited block at the END of `Native950SkillProgress.encode()/decode()` guarded by `version>=5` - `short typeCount; per type int itemId, int amount` (bounded: typeCount <= 30, amount 0..280, itemId must be a storable log/nest id) - with matching `capture`/`restore`. Describe the exact bytes under a "Persistence" heading in `reports/woodcutting.md`.
6. `Native950DevelopmentCommands`: `;;nxt woodcutting <spot>` teleports (list in B.19) - additive `case` lines only.
7. Tests: extend `Native950WoodcuttingTest` with the wiki formula fixtures below; new `Native950WoodcuttingTablesTest` (TSV integrity: every row's object exists in `objects.txt` names, XP/level match section 2.1, stump size == tree size, hatchet power/level == params); save round-trip test for the version-5 block.
8. Baseline repair (owned by this skill per the brief): `Native950SkillingAcceptance` fails on the unchanged baseline at "No-tool tree yielded a log" because the toolbelt now supplies a bronze hatchet; make the no-tool scenario also empty the belt (`Native950Toolbelt` remove/clear for the player) before the chop and keep every other assertion in that program.
9. Acceptance: new `Native950WoodcuttingAcceptance` (Fixture pattern from `Native950SkillingAcceptance`) covering: level gate per tree (spawn each tree with `;;obj`-style `World.spawnObject` next to the fixture player: oak refused at 9, accepted at 10; willow 20; teak 30; maple 40; acadia 50 ("Cut down"); arctic pine 54; eucalyptus 58; mahogany 60; ivy 68 (no log, XP only, wall shape); yew 70; magic 80; elder 90 through a parent object with varbit 20594 = 0 -> 87508, depletion flips the varbit to 1 and refuses until regrow; eternal 100 (level table max 110)); each new hatchet tier selected by level and power (bestAxe at 60 with 58073 vs 6739 prefers 800 power; primal proficiency at 106); toolbelt admission of 58073..58247; nest ground item appears with the forced RNG hook and is searchable; wood box fill/empty/capacity; achey single-log depletion; stump keeps type/rotation and restores; full backpack refusal; walking cancellation; save snapshot. Run with `s4_run woodcutting com.rs.game.player.client.Native950WoodcuttingAcceptance` plus the existing `Native950SkillingAcceptance`, `Native950ToolbeltAcceptance`, `Native950FishingCookingAcceptance` (uses `Native950Woodcutting.current`) and `Native950ThievingHunterAcceptance`.

### D3. Formula fixtures for the unit tests (wiki integer formula, `mult = 10000`; recomputed for this revision)

`chop = chance*10000`, `low = chop + floor(floor(chop/2) * (power-100) / 100)`, `high = floor(low*ratio/10000)`, `roll = floor(low*(99-L)/98) + floor(high*(L-1)/98)`, `P = (roll+1)/2560000` (visible level L, up to 110 for Woodcutting - `notes/SKILLS-persistence.md` lists the skill cap as 110; ratio 31250 unless stated).

| Tree (chance, ratio) | Hatchet (power) | L | low | high | roll | P(success) |
|---|---|---|---|---|---|---|
| Tree (64) | bronze (100) | 1 | 640000 | 2000000 | 640000 | 25.00 % |
| Tree (64) | bronze (100) | 99 | 640000 | 2000000 | 2000000 | 78.13 % |
| Oak (32) | iron (200) | 10 | 480000 | 1500000 | 573673 | 22.41 % |
| Willow (16) | steel (300) | 20 | 320000 | 1000000 | 451836 | 17.65 % |
| Teak (15) | mithril (420) | 30 | 390000 | 1218750 | 635241 | 24.81 % |
| Maple (12.5) | adamant (525) | 40 | 390625 | 1220703 | 720961 | 28.16 % |
| Acadia (16) | rune (630) | 50 | 584000 | 1825000 | 1204500 | 47.05 % |
| Mahogany (9.5) | dragon (800) | 60 | 427500 | 1335937 | 974415 | 38.06 % |
| Choking ivy (7, ratio 18500) | dragon (800) | 68 | 315000 | 582750 | 498052 | 19.46 % |
| Yew (6) | dragon (800) | 75 | 270000 | 843750 | 703239 | 27.47 % |
| Magic (3) | crystal (910) | 80 | 151500 | 473437 | 411020 | 16.06 % |
| Bamboo (9, ratio 15000) | crystal (910) | 90 | 454500 | 681750 | 660879 | 25.82 % |
| Elder (2.5) | bloom and blight (1300; level 99 < 106 so no proficiency) | 99 | 175000 | 546875 | 546875 | 21.36 % |
| Elder (2.5) | bloom and blight (1300 + 20 proficiency) | 106 | 177500 | 554687 | 581628 | 22.72 % |
| Eternal magic (3.2) | bloom and blight (1320) | 110 | 227200 | 710000 | 764190 | 29.85 % |

### D4. Order of work

1. D1.1 + D1.2 + D1.5 pins and `Native950Woodcutting` table loading (fixes A1-A8, A11-A13, A15-A17, B1, B4, B7-B9, B11, B12).
2. Wiki formula + respawn/felling/stump from rows (A10, A14).
3. Option texts `Chop`/`Cut down`, wall-shape ivy family, no-log rewards (A21, B5, B6).
4. Elder trees through varbit parents + persistence (A9, A18, B3).
5. New hatchet tiers in toolbelt (A20, B12), default chop animation (A19).
6. Nests (B14), adze (B13), hollow bark (B10), eternal magic tree without the bar (B16), wood boxes (B15), teleports (B19).
7. Acceptance + JUnit + full `s4_compile woodcutting`; write `reports/woodcutting.md`.

### D5. Approximations the implementation must state honestly

* Bird's nest per-attempt base rate (not on the wiki); hollow-tree bark probability ("much more common" without bark); red/green/blue egg split; Achey/Hollow/Bamboo respawn; Magic tree 13.2 s vs "3 minutes"; hollow bark XP 275 (Hollow tree page) vs 357.7 (Woodcutting page) - use the item page value 275 and cite both.
* Stump pairings marked "size match only" in 2.3 (1276/1278, 1286, 24168, achey, swamp trees, 92440/92442) are not retail-verified; the wiki-confirmed ones (Oak 38736/38739, Yew 38758, Teak 9037, Maple 54766, Evergreen 54783/57931, Arctic pine 70058, Eternal 131908, Creeping ivy 137018/137019, Choking ivy stumps) are.
* Quest/access gates (Fremennik Isles for arctic pines, Hardwood grove trading sticks, Menaphos reputation, Prifddinas) are not enforced.
* Blessed hatchet power: cache 420 vs wiki tier 1 - the cache value is used and recorded.

## E. Verification notes for this revision (what was re-checked and what changed)

* Re-read `Native950Woodcutting.java`, `Woodcutting.java` (native branch lines 686-722, formula lines 290-412), `WoodcuttingDefinitions.java`, `AxeDef.java`, `Native950Interactions.java` (778, 841, 1463-1560), `Native950Toolbelt.java` (31, 60-75), `Native950ItemCatalog.java` (48-70), `Native950Scenery.isHarvestableShape` (types 10/11 only), `Native950Farming.refresh` (`sendVarBit(configFileId, value)`), `Native950SkillProgress.decode` (versions 2-4 present; version 5 free), `World` temporary-object/ground-item signatures (`spawnObjectTemporary(WorldObject,long)`, `removeObjectTemporary(WorldObject,long,boolean)`, `addGroundItem(Item,WorldTile,Player,boolean,long,int,int,boolean)`), `tests/modern947/Native950WoodcuttingTest.java`, `Native950SkillingAcceptance.java` (lines 55-97), `protocol-analysis/woodcutting-port-950.md`, `skills-secondpass-gathering.md` (Woodcutting row), `skills-thirdpass-gathering.md`. Section 1 stands as written.
* Re-checked every wiki number in sections 2.1-2.2 against `Module:SkillUtils/TreeData`, `Module:SkillUtils/HatchetData`, `Module:SkillUtils` (`woodcutting_low_high`, `jagex_interpolate`, `stat_roll`), the infoboxes of Tree/Dead tree/Evergreen/Oak/Willow/Teak/Maple Tree/Hollow tree/Acadia tree/Arctic Pine/Eucalyptus tree/Mahogany/Choking ivy/Creeping ivy/Yew/Magic tree/Elder tree/Bamboo (tree)/Golden Bamboo (tree)/Eternal magic tree/Achey Tree/Cursed magic tree/Crystal tree/Overgrown idol/Blisterwood Tree/Bloodwood tree, `Woodcutting/Level up table`, `Woodcutting#Mechanics`, `Inferno adze` (1/3 burn), `Hatchets` (primal/bloom proficiency at 106), `Template:Wood box types` (70..170 initial, +10 per milestone), `Wood box` (30 types, empties at bank/deposit box), `Template:Obtaining bird's nests` (any attempt, 2 minutes, "You find a bird's nest."), `Bird's nest (seeds)`/`(ring)` drop rows. All matched the draft.
* Re-checked every object id in sections 2.3/D1 against `dumps/objects.txt` (names as listed; 87512-87530 and 125533 are `<unnamed>` transform parents) and every item id in 2.2/2.4 against `dumps/items.txt`; re-extracted item params 771/485/8827/8835/749/750/2645/2655/8836/7832 from `reports/woodcutting-probe/items-950.txt`.
* Corrections applied to the draft: sacred clay 14108 default chop sequence is 12338 (not 12324); the Achey "one log per tree" statement had no wiki support and was replaced by TreeData `fell=-1` plus a stated approximation; the nest type split is a JS-rendered DataTable and is now flagged as an approximation; `Native950Toolbelt.accepts` is really `skillSupported`; the D3 Magic-tree fixture roll was wrong (411020, not 411106) and the Elder fixture mixed level 99 with the level-106 proficiency - the whole table was recomputed; the dwarven army axe wiki/HatchetData disagreement and the Eucalyptus level-up-table (55) vs page (58) disagreement are recorded; the varp hash caveat was added; elder-tree persistence was dropped from the plan (wiki: timer runs only while logged in) and the version-5 block now carries wood-box contents only; the backpack/bank hook and item-catalog provider requirements were made precise; the baseline `Native950SkillingAcceptance` repair was added to the plan.
* Not re-run in this revision: the whole-map placement scan (`map`/`mapmain`, ~10k squares); its outputs (`map-placements-950.txt`, `map-main-surface-950.txt`) were re-read and the per-id coordinates quoted in 2.3 come from them. The compiled baseline in `temp/skills4/out/woodcutting` (compile exit 0) is the one the probes ran against.
