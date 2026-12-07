# Mining — fourth skill pass (revision 950)

Worktree `temp/skills4/wt/mining`, branch `skill/mining`, baseline `c1c2df5`. The specification for this pass is
`reports/mining-audit.md` (audit stage, same branch); this file records what was built, the evidence for every value,
the exact commands that were run and everything that is still an approximation.

Project-relative paths throughout.

---

## 1. Sources

### Wiki (RS3, `https://runescape.wiki`, fetched with `s4_wiki mining "<Page>"` into `temp/skills4/wiki/mining/`)
**Mining** (sections *Core mechanics*, *Rocks*, *Durability*, *Hardness*, *Damage (mechanic)*, *Stamina*,
*Rockertunities*, *Rockertunity multiplier*, *Critical swing chance*, *Double ore chance*, *Experience*,
*Rock XP Multipliers*, *Miscellaneous rocks*, *Gem rocks*, *Pickaxes*, *Penetration*, *Ore boxes*, *Update history*),
**Template:Mining/Core rocks**, **Template:Geode Chance**, **Module:MiningPicks/Data**, **Mining/Level up table**,
**Pay-to-play / Free-to-play Mining training**, **Pickaxes**, **Ores**, **Rocks**, **Ore boxes**, **Stone spirits**,
**Geode**, **Sedimentary / Igneous / Metamorphic geode**, the rock pages **Copper / Tin / Iron / Coal / Mithril /
Adamantite / Luminite / Runite / Orichalcite / Drakolith / Necrite / Phasmatite / Banite / Light animica / Dark
animica / Novite rock**, **Clay / Soft clay / Silver / Gold / Sandstone / Granite / Limestone rock**, **Mineral
deposit**, **Common / Uncommon / Precious / Rare / Prifddinas gem rock**, **Rune essence (rock)**, **Seren stone**,
**Concentrated coal deposit**, **Concentrated gold deposit**, **Platinum rock**, **Porcelain clay rock**,
**Coal / Mithril / Luminite / Drakolith / Phasmatite vein**, **Dwarven army axe**, **Clan pickaxe**, every
**Bronze…Elder rune / Primal pickaxe** page and **Crystal / Imcando / Dragon / Gilded dragon pickaxe**,
**Pickaxe of Earth and Song**, **Stamina**, **Rockertunity**.

### Cache (revision 950, read-only)
`dumps/items.txt`, `dumps/objects.txt`, and four read-only probes under `tools/`, whose output is kept in
`reports/mining-audit-evidence/`:
`Native950MiningAuditProbe` (808 rock objects, 190 candidate items, 332 sequences),
`Native950MiningStructProbe`, `Native950MiningRockMapProbe` (1,195 + 325 regions swept for placed rocks),
`Native950MiningGateProbe` (`Native950InventoryMenu.usesOrdinaryOperations`, category, stackability and options for
every item this pass routes) and the new `tools/Native950MiningPinProbe.java`, which reads the five fourth-pass tables
and writes `resources/native950/mining-fourthpass-950.properties`.

---

## 2. Data files (all new, all owned by Mining)

| File | Contents | Rows |
|---|---|---|
| `resources/native950/mining-rocks-950.tsv` | one row per rock family: cache names (veins included), level, durability, hardness, XP multiplier, core flag, output, quantity, crit +5/+10 levels, rockertunity ×5/×6 levels, double-ore 5 %/10 % levels, geode 5/10/15 % levels, geode type, stamina drain, rockertunity flag | 44 |
| `resources/native950/mining-gems-950.tsv` | weighted, level-gated outputs for the five gem rocks plus the granite and sandstone weight splits | 26 |
| `resources/native950/mining-pickaxes-950.tsv` | every pickaxe in the cache: level, damage min/max, penetration, 1200 ms swing sequence, family base item, tool-belt flag | 59 |
| `resources/native950/mining-oreboxes-950.tsv` | the eleven ore boxes: Smithing level (param 2645), tier, previous box (param 2655) | 11 |
| `resources/native950/mining-orebox-items-950.tsv` | ores and stone spirits a box holds: tier, capacity level, fixed-100 flag, paired stone spirit | 47 |
| `resources/native950/mining-geodes-950.tsv` | sedimentary (/200), igneous (/100) and the bounded metamorphic table | 24 |
| `resources/native950/mining-fourthpass-950.properties` | SHA-256 pins: 146 items (index 19, shift 8), 325 rock objects (16/8), 34 swing sequences (20/7) | 505 |

`resources/native950/mining-assets-950.properties` (third pass) is untouched; it still backs
`Native950Mining.validEmptyRock` and the obsolete-pickaxe refusals.

`Native950MiningData.verifyCacheBindings()` re-hashes every pinned id, checks that each pickaxe row still carries its
cache name and that its sequence's held item belongs to the same smithed family, and that every rock name in the table
still resolves to at least one pinned object definition. It is called from `Native950Mining.verifyCacheBindings()`,
which is wired into `com/rs/tools/modern/Native950CachePreflight.java` (one added line) and asserted at the top of the
new acceptance program.

---

## 3. Changes, with the wiki value and the cache evidence per value

### 3.1 Damage, experience and the swing loop (`content/com/rs/game/player/actions/mining/Mining.java`)
The native branch now uses the retail formula (Mining#Damage (mechanic)):

```
damage = MiningLevel + floor(Strength/10) + roll(pickMin..pickMax) + CritBonus + min(penetration - hardness, 0)
damage = floor(damage x staminaMultiplier)          (stamina-draining rocks only)
damage = max(1, min(damage, rockDurability))        ("more than 100% of durability cannot be dealt in a single swing")
xp     = damage x rockXpMultiplier x 0.4            (+3 flat for the dwarven army axe)
```

* Replaces the old `rand(tier/2 .. tier*1.5) + (Mining-rockLevel)/4 + Strength/20` with a multiplicative
  `max(0.10, tier/hardness)` hardness penalty (audit A1). Hardness is now subtracted, never scaled.
* Per-pickaxe damage and penetration come from `mining-pickaxes-950.tsv` (Module:MiningPicks/Data) instead of one
  "tier" number used as both (audit A2/A3).
* The wiki's worked example is asserted in the acceptance: Mining 30, Strength 30, mithril pickaxe (15–45, penetration
  30) on an iron rock (120 durability, hardness 5) deals 48–78; the same swing on copper (40 durability) is capped at
  exactly 40; bronze (3–7, penetration 0) on iron deals 31–35 because `min(0-5,0) = -5`.
* When penetration is below hardness the retail chat line is sent once per action:
  *"Your pickaxe is a lower level than this mining node, so you are getting reduced rates."* (Mining#Penetration).
* Critical chance is `base(10 % / 15 % at 59 / 20 % at 85) + rock bonus(+5 % or +10 %, not cumulative)`, and the rock
  bonus applies only to core rocks — the wiki's own example (runite at Mining 60 = 25 %) is a unit test (audit A5).
* Double-ore and rockertunity and geode thresholds are per rock from the tables, replacing the "+2 over level → 5 %"
  approximation (audit A6).
* The donor "Master Miner" ×1.25 experience perk, the ×1.10 damage perk, the golden mining suit and the golem outfit
  multipliers are no longer applied on the native path, so `Skills.addXp(MINING, ...)` receives retail base XP and the
  account rate stays the sole multiplier (audit A15, brief rule).
* Rocks no longer deplete for native players — "Mining rocks do not deplete" (Mining#Rocks). The object-224 swap,
  `player.oresLeft` and the respawn timer stay on the original 910 route only (audit A13).
* Mining progress carries over by **rock family**, not by object identity, which is what makes rockertunities worth
  taking (Mining#Damage: "provided they resume mining the same type of rock") — audit A14/B22.
* Yield per completed durability: base quantity from the row (1, 4 for essence, 5 for concentrated deposits), the
  double-ore roll, then stone spirits, ore-box autofill and the geode roll. Nothing is consumed until the ore can be
  delivered, bonus ore is trimmed before the base yield, and a failed delivery restores the progress.

### 3.2 Rocks (`resources/native950/mining-rocks-950.tsv`, `game/.../Native950Mining.java`)
Rock admission is now a lookup of the cache object's name in the rock table (veins included) plus a pinned-object
check, instead of a 21-entry name switch. Corrections and additions:

| Rock | was | now (wiki) | cache evidence |
|---|---|---|---|
| Clay | 40 durability, ×0.25 | 50, ×0.66 | 113032–113034, 113092–113094, 113152–113154 |
| Soft clay | level 1, 40, ×0.25 | level 75, 75, ×0.66 | 112996–112997 (Ithell) |
| Silver | 120, hardness 0, ×0.33 | 140, 15, ×0.70 | 113044–113046, … |
| Gold | 200, hardness 0, ×0.30 | 200, 50, ×0.74 | 113059–113061, … |
| Sandstone | 120, hardness 0, ×0.25 | 150, 30, ×0.72 | 112935–112937 (Desert quarry) |
| Granite | 160, hardness 0, ×0.31 | 400, 50, ×0.74, 33/33/34 % weight split | 112955–112957 |
| Common gem rock | level 40, 80 durability, ×1.25, uniform 1/8 of eight gems | level 1, 50, ×0.66, lapis 25 / opal 30 / jade 25 (13) / red topaz 20 (16) | 113035–113037, 113095–113097, 113155–113157 |
| Uncommon gem rock | as above | level 20, 140, hardness 15, ×0.70, sapphire 50 / emerald 30 (27) / ruby 20 (34) | 113047–113049, … |
| Precious gem rock | as above | level 25, 380, hardness 50, ×0.74, emerald 50 / ruby 30 (30) / diamond 20 (43) | 113062–113064, … |
| Rare gem rock | as above | level 23, 1300, hardness 140, ×0.80, emerald 10 / ruby 45 (29) / diamond 35 (38) / dragonstone 10 (55) | 113074–113076, … |
| Prifddinas gem rock | not routed; 1/2500 onyx | level 75, 1150, hardness 140, ×0.80, 220/230/240/190/116 of 996 and **no onyx** (removed 11 March 2019) | 112998–112999 |
| Limestone | not routed | level 10, 150, hardness 5, ×0.68 → 3211 | 112893–112895 (Arandar) |
| Mineral deposit | not routed | level 50, 150, hardness 75, ×0.76, sandstone split | 112966 (Menaphos) |
| Rune essence | not routed | level 1, 50, ×0.66, **4 ×** 1436, 4 × 7936 from Mining 30 | 2491 (5×5), 16684 |
| Concentrated coal | level 77, unreachable | level 70, 500, hardness 140, ×0.80, 5 × 453, igneous geode 10 % | 113009 (Living Rock Caverns) |
| Concentrated gold | unreachable | level 80, 750, hardness 180, ×0.82, 5 × 444 | 113010 |
| Seren stone | 1500 durability, 296.7 xp field, depleting | level 89, 2000, hardness 140, ×1.2, stackable 32262, **no stamina drain** | 113016 (Prifddinas, plane 1) |
| Novite…Promethium (10 primal rocks) | not routed | level 100, 3000, hardness 275, ×0.86 → 57175…57193 | 130767–130826 (Daemonheim peninsula) |
| Platinum | not routed | level 104, 1900, hardness 275, ×0.86 → 59207 | 133400–133405, 133412–133414 |
| Porcelain clay | not routed | level 102, 1800, hardness 275, ×0.86 → **59205** Porcelain clay | 133406–133408 |
| Coal / mithril / luminite / drakolith / phasmatite **vein** | not routed (placed as wall shape 0) | same statistics as their rock | 112917–112920, 112928–112931, 112943–112946, 112967–112970, 112992–112995 |

Core rock statistics (copper…dark animica) already matched Template:Mining/Core rocks and are unchanged; their
levelling thresholds are now exact per rock rather than "+2/+3/+8 over the rock's level".

Mining's level cap in this engine is 110 (`Skills.LEVEL_CAP[14]`), matching the wiki's `maxlevel = 110`, so the
level-100/102/104 rows are reachable.

### 3.3 Pickaxes
`Native950Mining.PICKAXES` is now loaded from the table: 59 rows (was 13), sorted by damage. Added: dwarven army axe
21340, the seven gilded pickaxes 20780–20786, every smithed `+N` variant (45952, 47063, 46288/46291, 45069/45072,
46942/46945/46948, 46581/46584/46587, 46374–46380, 45156–45162, 45644–45652, 57393–57401), sacred and volatile clay
14107/14099/29662/29654, orikalkum 46578, imcando 29522, primal 57391 and the pickaxe of life and death 57195.
The inferno adze is corrected from level 60/tier 60 to level 50, 28–78 damage, 75 penetration (Module:MiningPicks/Data;
the cache gives it no Mining param — 749=11/750=92 is its Firemaking requirement).

* Selection order is now **Equipped > Tool belt > Inventory** (Mining#Pickaxes), best usable inside each group.
* `animation()` accepts a swing sequence whose held item is any member of the same smithed family, because no
  intermediate `+N` item has its own sequence (verified in `reports/mining-audit-evidence/mining-sequences-950.tsv`:
  e.g. bane +1…+3 → 32606 holds 45154, bane +4 → 32607 holds 45162). Obsolete 1269/1271/1273/1275 are still refused.
* `Native950Toolbelt.skillSupported` is unchanged; because it iterates `Native950Mining.PICKAXES`, all 57 rows the
  cache marks "Add to tool belt" became belt-addable. The dwarven army axe and the inferno adze carry no such cache
  option and stay backpack-only.
* Dwarven army axe: bronze statistics and a fixed **+3 Mining experience per strike** (Dwarven army axe page).

### 3.4 Rockertunities (`game/.../Native950Rockertunities.java`, new)
On the first swing of a core rock (and after the cooldown) a same-type rock at most six squares away — never the rock
being mined — becomes that player's rockertunity. Mining it replaces the random damage roll with the rounded-down
average, multiplies the whole swing (crit included) by ×4, or ×5/×6 at the rock's own levels, and starts a random
24–36 second cooldown that runs whether or not the player is mining. The rockertunity is cleared when the player
starts mining a different rock family. Concentrated coal keeps rockertunities but is always ×4; rocks that give no
core ore have none (Mining#Rockertunities, #Rockertunity multiplier).

### 3.5 Ore boxes (`game/.../Native950OreBox.java`, new)
Backed by the existing `Player.getOreBoxContents()` map so a character keeps one set of contents on both routes.
`Fill`, `Empty`, `Inspect` and `View metal bank` are routed from the backpack menu through
`Native950Interactions.backpack()`. Mined ore autofills the held box before the backpack. One box at a time
("I can't hold all these ore boxes!"). Capacity is 100 per item, 120 once the item's own Mining level is reached
(7 copper/tin, 18 iron, 29 coal and silver, 37 mithril, 41 adamantite/luminite/gold, 55 runite, 66
orichalcite/drakolith, 72 necrite/phasmatite, 85 banite, 95 animica, 102 primal ores and platinum); silver, gold and
platinum are fixed at 100. The primal ore box 57172 (Smithing 100, previous box 44797, param 2645/2655) is added.
Every backpack transaction goes through `Native950Skilling`, never `player.getInventory()` directly.

### 3.6 Stone spirits
One matching stone spirit is consumed per **base** ore (so five on a concentrated deposit), granting that many extra
ore and no extra experience; a double-ore roll still consumes only one spirit. The backpack stack is spent before the
ore-box stack. Spirits are paired to their ore in `mining-orebox-items-950.tsv` (param 7797 rock-type index in the
audit evidence); the primal spirit 57174 is shared by all ten primal ores and 59209 is platinum's.

### 3.7 Geodes (`game/.../Native950Geodes.java`, new)
A geode rolls on each ore gained at the rock's own chance (5/10/15 % by level, Template:Geode Chance), sedimentary
below Mining-60 rocks and igneous at and above, with a 1 % metamorphic replacement. `Open` and `Open-all` are routed
from the backpack menu; `Open-all` interrupts the Mining action (Mining update history). Rewards use
`Native950Skilling.exchange`, so a geode is never consumed unless its reward is delivered.

### 3.8 Prospect
The cache's option 4 on every rock is now admitted by `Native950Interactions.skillOption` and dispatched to
`Native950Mining.prospect`, which reports the rock's name, what it yields, its Mining level, durability, hardness and
experience multiplier in chat. See §6 for why this is a chat substitute.

### 3.9 Item catalog
`Native950Mining.itemEntry` previously refused every stackable item and every id outside a 35-entry ore list, which
made corrupted ore, stone spirits, geodes, essence, limestone, lapis lazuli, the primal ores and platinum unreachable
even with a rock row. It now admits any id the tables produce and passes the cache's own ordinary inventory options
through, keeping the pinned-definition and template checks.

### 3.10 Teleports
`;;nxt mining | ironmine | alkharid | quarry | shilo | limestone | lrc | essence | prif | banite | necrite |
orichalcite | animica | darkanimica | primal | platinum | lunar | guilddungeon`, coordinates taken from
`reports/mining-audit-evidence/mining-rock-map-950.tsv`. `;;nxt skilling`, `;;item`, `;;obj`, `;;npc` are unchanged.

---

## 4. Persistence

`game/com/rs/game/player/client/Native950SkillProgress.java` writes version **5** and decodes versions 1–5
(1–4 decode exactly as before, with an empty ore box). The new block is appended at the very END of `encode()`, after
the tool-belt list:

```
unsigned short  pairCount                 (0..64; more is rejected)
pairCount x {
    int             itemId                (must be a row of mining-orebox-items-950.tsv)
    unsigned short  amount                (1..150)
}
```

`Native950OreBox.validateSnapshot` rejects an odd length, more than 64 pairs, an unknown item id, a duplicate id and
an amount outside 1..150; `capture`/`restore` call `Native950OreBox.snapshot`/`restore`, which own
`Player.getOreBoxContents()`. No player file was written or migrated. The round trip is asserted in the acceptance
program (`captured.oreBox()` equals `decode(encode()).oreBox()` and restores into the box).

---

## 5. Commands and results

```
source <project>/temp/skills4/tools.sh

s4_compile mining                                            -> exit 0, zero errors
s4_probe mining tools/Native950MiningPinProbe.java \
    com.rs.game.player.client.Native950MiningPinProbe \
    <resources/native950> <mining-objects-950.tsv>           -> pins: items=146 sequences=34 objects=325

s4_run mining com.rs.game.player.client.Native950MiningFourthPassAcceptance
    -> PASS: 74 fourth-pass mining checks over 738 engine ticks
s4_run mining com.rs.game.player.client.Native950MiningAcceptance
    -> PASS: 158 original engine skill ticks, 1440 parsed encrypted950 frames   (was exit 1 at the baseline)
s4_run mining com.rs.game.player.client.Native950ToolbeltAcceptance
    -> PASS toolbelt: 60 actual-cache transaction, skill-lookup and native-UI packet checks
s4_run mining com.rs.tools.modern.Native950CachePreflight
    -> PASS 950 cache preflight (now including the fourth-pass Mining bindings)

s4_test mining Native950MiningTest Native950MiningDataTest   -> OK (17 tests)
modern947.Native950MiningBarsTest                            -> OK (4 tests)
```

### Verification re-run (adversarial verify stage, after the pin-file regeneration)
```
bash temp/skills4/check-eol.sh mining                        -> 0 rewritten file(s) found
s4_compile mining                                            -> exit 0, zero errors
tools/Native950MiningPinProbe.java regenerated into a scratch copy of resources/native950
    -> pins: items=146 sequences=34 objects=325; byte-identical to the committed
       mining-fourthpass-950.properties (the interrupted pass's regeneration is complete and consistent)
s4_run mining com.rs.game.player.client.Native950MiningFourthPassAcceptance  -> exit 0 (74 checks, 738 ticks)
s4_run mining com.rs.game.player.client.Native950MiningAcceptance            -> exit 0 (158 ticks, 1440 frames)
s4_run mining com.rs.game.player.client.Native950ToolbeltAcceptance          -> exit 0 (60 checks)
s4_run mining com.rs.tools.modern.Native950CachePreflight                    -> exit 0
s4_run mining com.rs.game.player.client.Native950SkillingAcceptance          -> exit 1, unchanged baseline
    failure "No-tool tree yielded a log" (Woodcutting-owned stale fixture, not this branch)
s4_test mining Native950MiningTest Native950MiningDataTest                   -> OK (17 tests)
modern947.Native950MiningBarsTest + Native950SkillProgressTest + Native950HitbarsTest -> OK (24 tests)
```

All 47 pre-existing acceptance programs were re-run against this branch and compared with
`temp/skills4/baseline-acceptance-batch.json`. `Native950MiningAcceptance` moved from exit 1 to exit 0; the six other
baseline failures are unchanged and are the known stale tool-less fixtures owned by other skills
(`Native950CraftingRoutingAcceptance`, `Native950FishingCookingAcceptance`, `Native950ProductionAcceptance`,
`Native950ProductionSecondPassAcceptance`, `Native950SkillingAcceptance`, `Native950SmithingAcceptance`). No other
program changed state.

### Test coverage added
`game/com/rs/game/player/client/Native950MiningFourthPassAcceptance.java` (new): pinned-binding verification; every
rock output, ore box and geode resolving through the item catalog; the damage formula on copper and iron with two
pickaxes; equipped-beats-backpack ordering; rockertunity spawn/consumption/cooldown; ore-box autofill, capacity,
`Fill`/`Empty`/`Inspect` through the encrypted backpack click, refused metal bank, refused second box and the
version-5 save round trip; stone spirits; geode `Open`/`Open-all`, mining interruption and full-backpack safety;
Prospect; common gem rock at Mining 1 with the level-gated table and the uncommon gem rock refusal below 20;
limestone; rune and pure essence; Seren stone with a hidden stamina bar; the concentrated coal deposit's five coal;
32 wall-shaped veins; and the dwarven army axe.

`tests/modern947/Native950MiningDataTest.java` (new, 9 tests): core and non-core rock statistics, the critical-chance
stacking rule with the wiki's runite example, the double-ore / rockertunity / geode thresholds, gem weight
renormalisation when a gem is still locked, ore-box capacity, the bounded ore-box snapshot validation and the
version-5 wire block (well-formed pairs round-trip, versions 1–4 still decode empty, and a hostile pair count, item
id, duplicate or amount is refused).
`tests/modern947/Native950MiningTest.java` was updated for the expanded pickaxe table and the split gem rocks.

### Repaired fixtures
* `Native950MiningAcceptance` line 125 ("No-pickaxe rock yielded ore") now empties the tool belt
  (`Native950Toolbelt.state(player).remove(1265)`) before asserting, because the tool-belt milestone supplies a free
  bronze pickaxe; every other assertion in the program is kept. The clay fixture now asserts repeated yield **without**
  depletion instead of the object-224 swap and respawn, because the wiki states rocks do not deplete.
* `Native950ToolbeltAcceptance` line 47 asserted that the primal pickaxe could not be stored ("Unported Primal action
  consumed tool"). Module:MiningPicks/Data lists it as an ordinary level-100 pickaxe and the cache gives it
  "Add to tool belt", so the fixture now asserts that it stores, becomes the best pickaxe, returns the previous tool,
  and can be exchanged back down a tier.

---

## 6. Remaining gaps and local approximations, stated plainly

**Out of reach (documented, not built — audit section C)**

* **Rockertunity highlight.** Retail highlights the rock client-side. `Native950PacketDispatcher.sendGraphics` and
  `sendObjectAnimation` are strict/unverified for 950 and `sendHintIcon` is a no-op, and no binding evidence exists in
  `resources/native950/ui-bindings-950.json` or `protocol-analysis/*`. The rockertunity is announced in chat with the
  rock's name and compass direction instead. Everything else about the mechanic (selection, range, exclusivity,
  multiplier, cooldown) is server-side and implemented.
* **Prospect tooltip interface.** Retail shows a tooltip; no component is bound. A chat line is sent instead.
* **"View metal bank".** No native metal-bank surface exists in this port; the option refuses with a message and
  `Empty` returns the ore to the backpack.
* **Salty and Alaea crablets** (Mining 90/97, the best 97–99 route), **shooting stars**, the **Lava Flow Mine**, the
  **red / crystal-flecked sandstone** dailies, **meteorites**, **Cabbage Facepunch**, **Stealing Creation**,
  **Barbarian Assault**, **Daeyalt**, **blurite**, the **stone slab vein**, the **Underworld shadow animica rock** and
  **Havensilver** (Havenhythe): D&D, minigame or quest content, or areas with no placed instance in the region sweep.
* **Achievement capacity bonuses** ("Everything Is Oresome" +20, "Everything Is Still Oresome" +10), the Mining cape
  perk, Varrock armour, Invention perks, juju potions, urns, scrimshaws, the Rocky pet and the Brooch of the Gods:
  those systems are not present natively. Ore boxes therefore cap at 100/120.
* **Augmented pickaxes** 36537, 36539, 36541, 44835, 57196 and the augmented adze 36547 are Invention-owned item data
  and are not in the pickaxe table; the legacy `Mining.getAugmentedMiningTool` path is unchanged for 910 players.
* **Clan pickaxe 21405** is a Clan Citadel battlefield item, deliberately excluded.
* **The Tai Bwo Wannai `Gem rock` (objects 112890–112892)** — Mining 1, 300 durability, hardness 0, ×0.66, eight gems
  at 15/15/15/15/10/10/10/10 — is **not** in the rock table, so it is no longer admitted (the third-pass name switch
  mapped it to `GEM_ROCK` and gave it a uniform 1/8 roll). It is Tai Bwo Wannai Cleanup minigame scenery: it only
  appears when jungle is hacked during that minigame, it gives three gems and then vanishes (it is one of the few
  rocks that still deplete), and the region sweep finds no placed instance of it in this cache
  (`reports/mining-audit-evidence/mining-rock-map-950.tsv`). Removing it is therefore a deliberate, stated behaviour
  deletion, not an oversight; `tests/modern947/Native950MiningTest.java` lost its `"Gem rock"` admission row for the
  same reason.
* **Quest and area gates are not enforced.** Seren stones and Prifddinas gem rocks need Plague's End, the Menaphos
  mineral deposit needs the Menaphos storyline, rare gem rocks at Lunar Isle need Lunar Diplomacy and the Mining Guild
  resource-dungeon veins need Dungeoneering 25. This port has no quest gating for them, so they are reachable through
  `;;nxt` and by walking. This is a deliberate, stated deviation.
* **Metamorphic geode rows** that need other systems are omitted: the guaranteed Shattered Heart strange rock and
  golden rock, starved ancient effigies, First Age coins, sealed clues, Triskelion pieces, concentrated/enriched alloy
  bars, hydrix bolt tips and the dragon-equipment rows. The remaining rows (banite / light animica / dark animica /
  primal stone spirits, corrupted ore, onyx dust and uncut onyx) keep their relative weights, so a metamorphic geode
  in this port is worth less than in retail.

**Local approximations in what *was* built**

1. **Geode rolls are once per ore-gain event, not once per ore.** The wiki says "per ore gained"; a concentrated coal
   deposit gives five coal at once and rolls once here. This makes geodes from concentrated deposits about five times
   rarer than retail.
2. **Concentrated gold deposit hardness is 180** (Concentrated gold deposit page). `Mining#Miscellaneous rocks` lists
   185 for the same rock; both values are recorded in the header of `mining-rocks-950.tsv` and the rock page wins.
3. **Geodes on non-core rocks.** The Mining page prose gives a 5 % base geode chance for every rock, but only core
   rocks and concentrated coal carry a geode type in their infoboxes and only those are listed as sources on the geode
   pages. Non-core rocks therefore drop no geodes here (`geodeType = -`).
4. **Rockertunity target choice** is the nearest same-type rock within six squares. The wiki does not state how retail
   picks among candidates.
5. **Rockertunity cooldown uses wall-clock milliseconds** (24,000–36,000 ms), matching the wiki's "this timer runs
   whether the player is mining or not", rather than engine ticks.
6. **Stone spirits are all-or-nothing per ore-gain, and the ore box tops the backpack stack up.** The spirit bonus is
   only taken when the full base quantity of spirits is available, so a concentrated deposit needs five spirits or
   spends none; and when the backpack stack is short, the remainder is taken from the ore box. Retail is stricter on
   both counts — Stone spirits: "when a stack of stone spirits exists in the inventory and the ore box at the same
   time, the inventory stack will be consumed first, without using the stone spirits in the ore box (even if the
   inventory has fewer than 5)". This port is therefore slightly more generous than retail in that one case. Everything
   else on that page is exact: one spirit per **base** ore, one extra ore per spirit, no extra experience, and a
   double-ore roll still costs only one spirit (base 1 + double 1 + spirit 1 = three ore for one spirit).
7. **The dwarven army axe's uncut lapis lazuli chance on copper and tin is not implemented** — the wiki page states
   the effect but publishes no rate. Its +3 experience per strike is implemented.
8. **The magic golem outfit's and Brooch of the Gods' "+1 rockertunity tier"** is not implemented (no outfit/brooch
   systems natively), so the multiplier caps at the rock's own ×6.
9. **Golden mining suit and golem outfit experience bonuses are no longer applied on the native path.** They are real
   retail bonus XP, but the brief requires `Skills.addXp` to receive base XP; bonus-XP plumbing is not this skill's to
   add. The legacy 910 branch still applies them.
10. **Sacred clay and volatile clay pickaxes** (14107/14099/29662/29654) are usable as level-50 pickaxes, but their
    `Gain xp` and `Revert` options (Stealing Creation) are not ported.
11. **Porcelain clay rock 133406–133408 and the "enhanced" variant.** The row exists with the wiki's statistics, but
    the region sweep found no placed instance in this cache, so it is unreachable in practice; the enhanced ×0.88 /
    quantity-2 version is a separate rock and is not modelled.
12. **Wall-shaped veins** (type 0) are admitted with their rock's statistics and 32 of them resolve in the Mining Guild
    resource dungeon, but the acceptance only asserts admission — walking to and mining one was not exercised, because
    reach for a wall object depends on the route finder rather than on Mining.
13. **Ore-box amounts are clamped to 150** in the saved block (retail maximum is 120 with achievements); this is a
    bounded-validation choice, not a retail number.
14. **The stamina multiplier is floored**: `damage = floor(damage x stamina%)`. The wiki's own worked examples do not
    floor (Mining 30/Strength 30, mithril pickaxe on mithril rock: 48–78 full, "43.2–70.2" partial, "9.6–15.6" empty,
    and 2.8–4.5 XP at empty stamina), but damage here is an integer, so partial and empty swings are up to one point
    of damage (≈0.3 XP) lower than the wiki's unrounded figures.
15. **The Quarrymaster aura damage multiplier is no longer applied on the native path.** `rollMiningDamage` multiplies
    damage by `AuraManager.getMiningAccurayMultiplier()` (auras 22284/22286/22913/23858/30800, ×1.025…×1.10); the
    native `nativeSwingDamage` does not, for the same reason as the donor perk and outfit bonuses in item 9 — the
    swing must produce the wiki's base damage, and hence the wiki's base experience. The legacy 910 branch is
    unchanged. If an aura system is wired up natively later, this is the hook it needs.
16. **A geode can be lost when the backpack fills on the same ore-gain.** The room check covers the ore, not the
    geode; if the geode roll succeeds and `giveItem` then finds no slot, the geode is simply not granted (nothing is
    consumed and no error is raised). Geodes are stackable, so this only happens with 28 distinct other items and no
    existing geode stack.

---

## 7. Files changed

New: `game/com/rs/game/player/client/Native950MiningData.java`,
`Native950OreBox.java`, `Native950Geodes.java`, `Native950Rockertunities.java`,
`Native950MiningFourthPassAcceptance.java`, `tests/modern947/Native950MiningDataTest.java`,
`tools/Native950MiningPinProbe.java`, the six `resources/native950/mining-*-950.tsv|properties` files and
`reports/mining-audit.md` / `reports/mining-audit-evidence/*`.

Modified (Mining-owned): `game/com/rs/game/player/client/Native950Mining.java`,
`content/com/rs/game/player/actions/mining/Mining.java`,
`game/com/rs/game/player/client/Native950MiningAcceptance.java`, `tests/modern947/Native950MiningTest.java`.

Modified (shared, minimal and local):
* `game/com/rs/game/player/client/Native950Interactions.java` — one condition in `skillOption` (Prospect), one
  dispatch line (`Native950Mining.objectOption`), two `if` blocks in `backpack()` (ore box, geodes).
* `game/com/rs/game/player/client/Native950SkillProgress.java` — version 5, one extra field/constructor, the appended
  ore-box block in `encode`/`decode`, `capture`/`restore` calls.
* `game/com/rs/game/player/client/Native950DevelopmentCommands.java` — 19 `case` lines in the `;;nxt` switch and the
  help string.
* `game/com/rs/tools/modern/Native950CachePreflight.java` — one `verifyCacheBindings()` call.
* `game/com/rs/game/player/client/Native950ToolbeltAcceptance.java` — the primal-pickaxe assertion (see §5).

`content/com/rs/game/player/content/items/OreBox.java`, `RockDefinitions.java`, `MiningBase.java`, `Skills.java` and
`Player.java` are unchanged.
