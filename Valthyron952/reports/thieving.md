# Thieving (skill 17) — fourth-pass implementation report

> **Superseded in part (26 Sep 2026):** the RS3-wiki pass in `protocol-analysis/thieving-wiki-pass-2026-09-26.md`
> transcribed the chest, 120-band stall and pickpocket drop tables this report lists as missing or coins-only, fixed
> the exoskeleton ids, and added the stun-dodge chain, camouflage, black ibis, Magpie and Thieving cape effects.

Worktree `temp/skills4/wt/thieving`, branch `skill/thieving`, baseline `c1c2df5`.
The gap report this implements is `reports/thieving-audit.md` (62 actionable inaccuracies, 98 missing
content rows, 12 out-of-reach entries). This document records what was built, the wiki citation and
cache evidence behind every value, the commands run and their results, and every remaining gap and
local approximation.

---

## 1. Sources

### 1.1 RS3 wiki pages relied on

All raw wikitext is cached under `temp/skills4/wiki/thieving/` (139 files). The pages that carry a
number used in the shipped tables:

* **Core**: `Thieving` (the §Standard pickpocketing targets DPL table, §Stalls, §Thievable chests,
  §Pickpocketing multiple loot, §Stunning, §Core mechanics → Success chance, §Useful items,
  §Boost types and stacking), `Thieving/Level up table`, `Thieving training`,
  `Calculator:Thieving/Chance`, `Skilling success chance`, `Stun`, `Lockpick`, `Pickpocketing`,
  `Stall`, `Stalls`, `Template:Thieving chests`, `Template:Pickable Doors`, `120 Thieving update`.
* **Pickpocket targets** (~96 per-NPC pages): `Man`, `Woman`, `Farmer`, `Farmer Rachel`,
  `Farmer Sharon`, `Farmer (Marigold Farm)`, `Master Farmer`, `Master Farmer David`,
  `Master Farmer Lilah`, `H.A.M. Member (male)`, `Guard (Varrock)`, `Guard (Ardougne)`, `Rogue`,
  `Cave goblin (Dorgesh-Kaan)`, `Agnar`, `Inga`, `Freygerd (Rellekka)`, `Lensa (Rellekka)`,
  `Jennella`, `Pontak`, `Sassilik`, `Freidir`, `Knight of Ardougne`, `Menaphos market guard`,
  `Monkey knife fighter`, `Paladin`, `Gnome`, `Hero`, `Archaeologist`, `Archaeology professor`,
  `Elven clan worker`, `Goreu`, `Mawrth`, `Lady Ithell`, `Bronwyn`, `Goebie scavenger`,
  `Fairy trader`, `Hengel`, `Anja`, `Cuffs`, `Rusty`, `Narf`, `Jeff`, `Ikis Krum`,
  `Coshing volunteer`, … (full list in `reports/thieving-audit.md` §0).
* **Stalls** (one page per stall): `Veg stall`, `Vegetable Stalls`, `Bakery Stall`,
  `Baker's stall (Ardougne)`, `Bakery stall (Keldagrim)`, `Crafting Stall (Lumbridge)`,
  `Crafting Stall (Ape Atoll)`, `Crafting stall (Keldagrim)`, `Crafting stall (From Tiny Acorns)`,
  `Food Stall`, `General Stall`, `Tea stall`, `Counter (Gu'tanoth)`, `Silk stall`,
  `Silk stall (Menaphos)`, `Market stall`, `Wine Stall`, `Seed Stall`,
  `Seed Stall (Draynor Village)`, `Fur stall`, `Fur stall (Ardougne)`, `Fish stall`,
  `Fish Stall (Catherby)`, `Lamp stall`, `Crossbow stall`, `Silver stall`,
  `Silver stall (Keldagrim)`, `Spice stall`, `Magic Stall`, `Scimitar Stall`, `Gem stall`,
  `Gem stall (Keldagrim)`, `Zanaris Market trinket stall`, `Darkmeyer magic/meat/potion stall`.
* **Doors** (added this stage, one page per door — this is what corrected the door table):
  `Door (house, chests, East Ardougne)`, `Door (house, chests, Ardougne Market)`,
  `Gate (Eastern Ardougne sewer)`, `Door (magic axe hut)`, `Door (Pirates' Hideout)`,
  `Door (Chaos Druid Tower)`, `Door (Ardougne Castle, chest)`, `Door (Yanille Agility Dungeon)`,
  `Cell door (Port Sarim jail)`, `Trapdoor (H.A.M. Hideout)`.
* **Safes** (added this stage): `Wall safe`, `Safecracking`, `Rogues' Den`, `Safe (Thieves' Guild)`.
* **Blackjacking** (added this stage): `Blackjacks`, `Villager`, `Brigand`, `Bandit (Pollnivneach)`,
  `Menaphite Thug`.

### 1.2 Cache evidence

The 950 cache stores **no** Thieving level or XP for any pickpocket target, stall, chest, door or
safe (see `reports/thieving-audit.md` §0: correlating every `clientScriptData` param of 21
pickpocketable NPCs with known wiki levels produced no carrier param, and this engine's
`ObjectDefinitions` does not parse the object param table at all). **The cache therefore supplies
identities only — ids, names, menu options, sizes, transforms, varbits, map placements — and the RS3
wiki is the sole source for every level, XP, respawn and chance number below. No cache-vs-wiki
numeric conflict exists to record.**

Probes written for this skill (sources under `tools/`, output under `temp/skills4/out/`):

| Probe | Output | What it established |
|---|---|---|
| `tools/ThievingCacheProbe950.java` | `out/thieving-probe.log` | every 950 NPC with a Pickpocket/Lure/Knock-out option, every object with a thieving option, key items and sequences |
| `tools/ThievingDefProbe950.java` | `out/thieving-defs-probe.log` | exact options, size, transform array and varbit for every candidate object/NPC/item |
| `tools/ThievingAuditSites950.java` | `out/thieving-sites-probe.log` | map objects at every wiki chest/stall coordinate |
| `tools/ThievingSiteSweep950.java` | stdout | all-plane sweep that resolved the Keldagrim, Wizards' Guild and Cadarn chests |
| `tools/ThievingChestDump950.java` | stdout | the 8-entry transform array and varbit of every chest parent |
| `tools/ThievingLootFilterProbe950.java` | `out/thieving-lootfilter-probe.log` | which third-pass loot rows the old `legacyLoot` filter silently dropped |
| `tools/ThievingDoorSweep950.java` | `out/thieving-doorsweep.log` | first (id-driven) door sweep |
| `tools/ThievingDoorSweep950B.java` | `out/thieving-doorsweep-b.log` | **this stage**: option-driven sweep at each door's published `{{Object map}} `coordinate — corrected four wrong door bindings and found the four doors the first sweep missed |
| `tools/ThievingSafeScan950.java` | `out/thieving-safescan.log` | **this stage**: whole-world (65,536-region) sweep for every `Safe`/`Wall safe` with a Crack option |
| `tools/ThievingBlackjackProbe950.java` | stdout | **this stage**: confirms all ten wieldable blackjacks exist in the 950 cache and are weapon-slot items |
| `tools/ThievingPinGenerator950.java` | `resources/native950/thieving-fourthpass-950.properties` | regenerates every SHA-256 pin from the shipped TSVs |

---

## 2. What was implemented

### 2.1 New files owned by this skill

| File | Role |
|---|---|
| `resources/native950/thieving-fourthpass-950.properties` | 1,312 lines: `format=1`, `revision=950`, and SHA-256 + name pins for 189 items, 263 NPCs, 176 objects, 6 sequences, 39 varbits, 5 varps. Generated by `tools/ThievingPinGenerator950.java`; verified in full by `Native950Thieving.verifyCacheBindings()` before any Thieving action runs. The third-pass `thieving-hunter-assets-950.properties` is shared with Hunter and was **not** touched. |
| `resources/native950/thieving-targets-950.tsv` | 68 pickpocket target rows over 263 NPC ids |
| `resources/native950/thieving-stalls-950.tsv` | 49 stall rows (one per bound object id, 36 distinct wiki stall rows) |
| `resources/native950/thieving-chests-950.tsv` | 26 multi-step chest rows |
| `resources/native950/thieving-doors-950.tsv` | 18 pickable-door placements (9 of the wiki's 10 doors) |
| `resources/native950/thieving-safes-950.tsv` | 4 Rogues' Den wall-safe placements |
| `resources/native950/thieving-blackjack-950.tsv` | 4 blackjacking knock-out rows |
| `resources/native950/thieving-loot-950.tsv` | 271 weighted loot rows in 77 tables |
| `game/com/rs/game/player/client/Native950ThievingAssets.java` | pin store and TSV reader for this pass |
| `game/com/rs/game/player/client/Native950ThievingTables.java` | parses the target/stall/chest/loot TSVs, exposes `target()`, `stall()`, `chest()`, `loot()` and the weighted `roll()` |
| `game/com/rs/game/player/client/Native950ThievingChance.java` | the published success models (pure arithmetic, unit-testable) |
| `game/com/rs/game/player/client/Native950ThievingChests.java` | the multi-step chest state machine and transform resolver |
| `game/com/rs/game/player/client/Native950ThievingDoors.java` | pickable doors |
| `game/com/rs/game/player/client/Native950ThievingSafes.java` | crackable safes |
| `game/com/rs/game/player/client/Native950ThievingBlackjack.java` | blackjacking knock-outs |
| `game/com/rs/game/player/client/Native950ThievingFourthPassAcceptance.java` | the new acceptance program |
| `tests/modern947/Native950ThievingFourthPassTest.java` | 15 JUnit tests over the pure logic and the shipped tables (the 5 in `Native950ThievingHunterTest` make 20) |
| `tools/Thieving*950*.java` | the probes listed in §1.2 |

### 2.2 Success models (`Native950ThievingChance`)

Two distinct published models, each used where the wiki uses it:

**Pickpocket / chest curve** (wiki `Thieving` §Core mechanics → Success chance,
`Calculator:Thieving/Chance`):

```
base    = min(100, 75 + (level - requirement))
spent   = max(0, attempts - boostAttempts + 1)
chance  = clamp(base + boostPercent - 0.25 * spent + itemBonus, 0, 100)
```

* 75 % at the level the target unlocks, +1 % per level, capped at 100 % — replaces the third-pass 910
  formula `round(rand(lvl+16)/(rand(req+6)+1) × lvl) ≥ req/aura` (audit #23).
* Fresh-target boost: **+15 %** for requirement 1–30, **+20 %** for 31–50, **+25 %** for 51+; kept for
  **10** attempts, or **25** for requirement ≥ 100 and for the elves / Waiko / Cyclosis targets; after
  that the chance decays by **0.25 % per further attempt** until a failure or a target switch resets
  it (`Native950Thieving.attempts`/`recordAttempt`, stored in `getTemporaryAttributtes()`).
* The wiki's warning line is sent the first time the chance drops below 100 %:
  *"Your pickpocket target becomes aware of your presence."* (audit #24).

Note: the wiki publishes this curve for **pickpocketing only**. The chests do not publish a
`low`/`high` pair on any of their articles and no other chest formula is documented, so the same
curve is reused for the chest lock rolls as a stated local approximation (§4.16).

**Generic skilling success function** (wiki `Skilling success chance`), used by the wall safes, the
**pickable doors** and the blackjack knock-outs, whose articles publish a `low`/`high` pair instead:

```
interpolate(level) = low + floor((high - low) * (level - 1) / 98)
chance             = 10000 * interpolate / 2550001
```

The level input is deliberately **not** clamped at 99, which is what lets a 120 Thieving account keep
improving (the article states this explicitly). Verified against the article's own worked examples
(leaping sturgeon 8/64 at level 85 = 21.96 %, leaping salmon 16/96 at 85 = 32.94 %) in
`Native950ThievingFourthPassTest.statRandomFollowsThePublishedInterpolation`.

**Multiple loot** (wiki `Thieving` §Pickpocketing multiple loot): tier *n* needs Thieving
`requirement + 10*(n-1)` and Agility `requirement + 10*(n-2)`; a per-target `maxTier` column carries
the rows the wiki marks N/A, so no tier is invented beyond the published table (fixes audit #20, the
third pass invented a Thieving-120/Agility-110 ×4 tier for Traders).

### 2.3 Pickpocketing

* **68 target rows over 263 NPC ids** (the third pass bound 69 ids onto 15 groups). Every id was read
  out of the 950 cache with a confirmed `Pickpocket` menu option (`out/thieving-probe.log`) and is
  SHA-pinned by id **and** name.
* Every base XP, level and stun value is the wiki value; the 19 wrong numbers listed in audit §A.1
  (#1–#19) are corrected, e.g. Man/Woman 12.0 → **8.0**, Farmer 18.0 → **14.5**, male H.A.M. level
  20 → **15** and XP 30.0 → **22.2**, Warrior 40.0 → **26.0**, Rogue 45.0 → **12.0**, Cave goblin
  50.0 → **40.0**, Master Farmer 60.0 → **43.0**, Guard 70.0 → **46.8**, Fremennik 80.0 → **65.0**,
  Knight 90.0 → **84.3**, Menaphite Thug 137.5 → **96.2**, Paladin 151.75 → **106.2**, Gnome 198.5 →
  **138.8**, Hero 275.0 → **191.3**, Trader 556.5 → **389.5**.
* **Stun** (audit #21/#22): 5 ticks (3 s) for every ordinary target instead of the third-pass 2, and
  damage = a flat life-point figure (a range for the H.A.M. rows) **plus** the wiki's percentage of
  the caught player's own base life points, per `Thieving` §Stunning. Targets the wiki lists with no
  stun (Goebie scavenger, the Prifddinas clan workers, Waiko/Cyclosis) carry `stunTicks = 0` and deal
  no damage; the Fairy trader, which the wiki gives a 5-tick stun but `damage = 0`, keeps the stun and
  deals nothing.
* **The slot-3 defect (audit #29) is fixed**: `Journey` now carries the menu slot it was started
  with, so the 46 bound ids whose Pickpocket option sits in slot 1 (the Prifddinas clan workers, the
  Dig Site workman, the gullible tourist, …) start correctly.
* **Loot** is drawn from the new weighted tables, not a uniform draw over whatever survived the old
  `legacyLoot` filter (audit #27/#28). The six rows the filter used to silently delete — Bullseye
  lantern 4544, Adamant/Rune scimitar 1331/1333, H.A.M. keys 8866–8869, Bronze limbs 9420 and Wooden
  stock 9440 — are back, because the new pin file is the authority.
* **Natural reachability**: `Native950SkillNpcPopulation.candidate/verified` now admits every bound
  pickpocket id, so the spawn rows that already exist in `data/npcs/spawns.json` load. No spawn
  coordinate was invented (see §5).

### 2.4 Stalls

* **49 bound object ids / 36 distinct wiki stall rows** (third pass: 35 ids / 16 types), including the
  previously unbound Gem stall (Ardougne 34385 and Keldagrim 6162, level 75 / 160 XP), the
  Gu'tanoth counter, the Menaphos lamp stall, the extra Market stalls and the six Zanaris/Darkmeyer
  120-band stalls.
* Every level, XP and respawn is the wiki value; audit rows #32–#56 are corrected.
* **Respawn conversion (audit #57) fixed**: `round(seconds / 0.6)` instead of the third-pass
  `ceil(1500 × seconds / 600)`, which made every stall respawn 1.5× too slowly (Tea stall 18 → **12**
  ticks, Spice stall 200 → **47**, Magic stall 200 → **50**, Gem stall **134**).
* **Depletion (audit #58)**: where the 950 cache publishes an explicit empty variant the stall is
  swapped to it and swapped back on respawn (635↔634, 66692↔66693, 66694↔66695, 66696↔66697,
  66698↔66699, 66700↔66701, 51654↔51655, 104420↔104421, 107477↔107478, 134685↔134686 …, 7053↔2567,
  34383/34385/34386/34387/34382↔34381). Stalls with no published empty variant keep the third-pass
  removal behaviour.
* **Weighted loot (audit #59)**: every stall draws from its wiki table, e.g. Baker's stall Bread
  5/20 + Cake 13/20 + Chocolate slice 2/20, Fish stall salmon 105/140 + tuna 30/140 + lobster 5/140,
  Market stall jug of water 416/1058 … Wine of Zamorak 3/1058, Gem stall sapphire 105/128 + emerald
  17/128 + ruby 5/128 + diamond 1/128. Audit #60 (Chocolate cake 1897 → **Chocolate slice 1901**),
  #61 (jug/bottle-of-wine rows dropped, Wine of Guthix/Saradomin/Zamorak added) and #62 (Fur stall is
  Grey wolf fur 958 only) are corrected. The bogus third-pass 1–30 item roll on the Seed and Magic
  stalls (audit #45/#55) is gone; quantities now come from the table's own min/max.

### 2.5 Thievable chests (the whole family was missing)

* **26 chests, levels 13–119**, from `Template:Thieving chests` and the §Thievable chests table.
* Each map placement is a transform parent with its own varbit; the 8-entry transform array is
  `[Search, Pick lock ×6, Search]` and the varbit is a **per-player** 0–7 step counter, so every
  player keeps their own progress and their own respawn window
  (`tools/ThievingChestDump950.java` confirmed this for all 69 parents).
* Mechanic per `Thieving` §Thievable chests / `Thieving training` §Multi-step chests: six steps, one
  roll every three ticks; steps 1–5 each award `floor(total/10, 0.1)`; step 6 awards the remainder
  (≈ total/2) plus one weighted loot roll; a failed roll awards `floor(total/40, 0.1)` and **keeps**
  the progress. A lockpick 1523 adds +3 %, the master thief's lockpick 42617 +7 %.
* Routed through `Native950Interactions.skillOption` / `processSkillApproach`, with a
  `Native950ThievingChests.matches` term added to `findObject` so a click on the transformed id
  resolves back to the parent (the same pattern as `Native950Farming.matches`).

### 2.6 Pickable doors (rebuilt this stage)

The interrupted attempt had bound doors from **guessed** coordinates. Re-fetching each door's own
wiki article and re-sweeping the map at its published `{{Object map}}` coordinate
(`tools/ThievingDoorSweep950B.java`, `out/thieving-doorsweep-b.log`) showed four of the bindings were
wrong, and found the four doors the first sweep had missed. The corrected table:

| Door | Level | XP | Lockpick | 950 object @ tile (confirmed on the map) | Wiki page |
|---|---|---|---|---|---|
| Port Sarim jail cell door | 1 | 4 (0.5 on a failure) | no | 40186 @3015,3182,0 and @3018,3187,0 | `Cell door (Port Sarim jail)` |
| House south of Ardougne north bank | 13 | 15 | no | **2556** @2610,3316,0 (was wrongly 34812@2672,3308) | `Door (house, chests, East Ardougne)` |
| Houses in Ardougne Market | 16 | 15 | no | **34812 @2672,3301,0 and @2672,3308,0** (both, not one) | `Door (house, chests, Ardougne Market)` |
| Eastern Ardougne sewer gate | 31 | 25 | no | **2552 @2655,9715,0 and 2553 @2655,9714,0** (was unbound) | `Gate (Eastern Ardougne sewer)` |
| Magic axe hut door + its Spirit Realm copy | **32** | 22.5 | yes | 2557 @3190,3957,0 / @3191,3963,0 / @2785,4385,0 / @2786,4391,0 | `Door (magic axe hut)` |
| Pirates' Hideout door | 39 | 35 | yes | 65717 @3038,3956,0 / @3041,3959,0 / @3044,3956,0 | `Door (Pirates' Hideout)` |
| Chaos Druid Tower door | 46 | 37.5 | no | **2554 @2565,3356,0** (was wrongly 2555@2579,3307,1) | `Door (Chaos Druid Tower)` |
| Ardougne Castle doors | 61 | 50 | no | **2555 @2579,3286,1 and @2579,3307,1** (was unbound) | `Door (Ardougne Castle, chest)` |
| Yanille Agility Dungeon door | 82 | 50 | yes | **2559 @2601,9482,0** (was unbound) | `Door (Yanille Agility Dungeon)` |

18 placements in total, bound by object id **and** coordinate because ids 2552–2559 are reused all
over the world. Every one of the 18 was re-confirmed at the verify stage by an independent probe that
reads the live map at each coordinate and requires the expected object id *and* a `Pick-lock` option
(`DOORS ok=18 bad=0`).

**Success model (corrected at the verify stage).** Doors do **not** use the pickpocket curve. Every
door article states the lock is decided by "two successive [skilling success chance] rolls" and
publishes its own `{{Thieving success calculator}}` `low`/`high` pair, so the door rolls now use
`Native950ThievingChance.statRandomBasisPoints`, with the pairs carried in
`resources/native950/thieving-doors-950.tsv`:

| Door | Trap disarm `low/high` | Lock `low/high` |
|---|---|---|
| Port Sarim cell door | – | `0/100`, then `70/175`, `140/250`, `210/325` on consecutive failures ("stacking up to 3 times"); with a lockpick `60/300`, `130/375`, `200/450`, then **guaranteed** |
| House south of Ardougne north bank | `32/250` | `4/40` |
| Houses in Ardougne Market | – | `32/250` |
| Eastern Ardougne sewer gate | – | `16/100` |
| Magic axe hut door (+ Spirit Realm) | – | `24/175` |
| Pirates' Hideout door | – | `12/87` |
| Chaos Druid Tower door | `220/280` | `8/75` |
| Ardougne Castle doors | `200/270` | `4/40` |
| Yanille Agility Dungeon door | – | `4/40` |

Worn `+5 %` bonuses are applied the way `Thieving` §Boost types and stacking describes them for this
formula — additive to each other, then a single multiplier on the interpolated value — rather than
added to a final percentage. Also implemented from those articles: the **trap roll** the three
trapped doors document ("the first one is for a trap that if failed deals 10 % of your maximum life
points in damage, and has no level requirement" — 10 % for the East Ardougne and Ardougne Castle
doors, 6 % for the Chaos Druid Tower door), and the cell door's
"0.5 experience on failure". The 910 `Thieving.pickDoor` routine is **not** reused on the native path
(it is wired only into the legacy Wilderness controller and applies a hard-coded difficulty and a
"numb fingers" penalty the wiki does not describe); the 910 method is left untouched for the legacy
path.

### 2.7 Crackable safes — what the 950 map actually contains

The audit listed Safecracking (level 62+) as the main 62–99 method. A **whole-world sweep of all
65,536 regions** (`tools/ThievingSafeScan950.java`, `out/thieving-safescan.log`) found the following,
and nothing else:

```
safe object ids with a Crack option = [7235, 52306, 104736, 111233, 134525, 134587]
7235  Wall safe [Crack]  3041,4957,0 | 3041,4962,0 | 3043,4957,0 | 3043,4962,0   (Rogues' Den)
7235  Wall safe [Crack]  11233/11235 × 4893/4898/4957/4962                       (instance templates)
52306 Wall safe [Crack]  4641-4646 × 5796-5801 and 4769-4774 × 5796-5801         (instance templates)
DONE placements=20
```

**The Safecracking activity's own safes — 111233, 134525, 134587 (`Safe [Crack open]`) and 104736
(`Safe [Crack]`) — have zero placements anywhere in the 950 map.** They exist as definitions only.
The activity therefore cannot be bound without inventing ~40 world coordinates, which this pass does
not do (see §5). What *is* on the map is the **Rogues' Den wall safe**, and it is now implemented in
full from wiki `Wall safe`:

* level **25**, **70 XP**, four placements, action time **3.6 s (6 ticks)**;
* success chance from the article's `{{Skilling success chart}}` parameters: `low 8 / high 160`
  without a stethoscope, `low 16 / high 196` with a **Stethoscope (5560)** in the backpack, evaluated
  with the generic `stat_random` function of §2.2;
* failure: *"there is a 50 % chance that floor spikes activate, dealing 20-60 life points of damage
  and halting your attempt; otherwise, you will automatically attempt to crack the safe again after
  2 ticks"* — implemented exactly, including the 2-tick retry;
* loot from the article's drop-log table (1,243 samples): coins ×20 **1006/1243**, uncut sapphire
  1623 **125/1243**, uncut emerald 1621 **78/1243**, uncut ruby 1619 **34/1243**. The four published
  fractions already total 1243/1243, so the table's "Nothing" row never comes up;
* the object has no transform and no varbit (`out/thieving-defs-probe.log`), matching the wiki's
  *"Re-spawn of the wall safe is mere seconds"*: the action simply repeats.

Bound by id **and** coordinate, so the instance-template copies (x > 11000, and object 52306) are
unreachable through this path.

### 2.8 Blackjacking

From wiki `Blackjacks` and each target's own Knock-out `{{Thieving info}}` block and
`{{Skilling success chart}}`:

| Target | 950 ids with a Knock-Out option | Level | Knock-out XP | Chance low/high | Failure | Pickpockets granted | Pickpocket XP while out |
|---|---|---|---|---|---|---|---|
| Villager (Pollnivneach) | 1890, 1894, 1898 | 1 | 0 | 180 / 240 | 100 LP | 1 | **8.0** |
| Brigand | 6388 | 45 | 10 | 80 / 240 | 100 LP | 2 | 65.0 |
| Bandit (Pollnivneach) | 1881 | 55 | 10 | 80 / 240 | 100 LP | 2 | 84.3 |
| Menaphite Thug | 1905 | 65 | 10 | 80 / 240 | 100 LP | 2 | 96.2 |

The knock-out chance is the **generic** `stat_random` function of §2.2, which is what these pages
publish, not the pickpocket curve. A successful knock-out credits the player with the wiki's number
of automatic pickpockets on that exact NPC (`Villager`: *"Only the first pickpocketing attempt after
knocking out a villager is considered successful"*; `Menaphite Thug`: *"players can pickpocket the
thug twice"*); while a credit is held a pickpocket cannot fail and pays the block's `xp2`, which is
what makes the Villager worth 8.0 XP instead of its ordinary 0. A failed knock-out costs 100 life
points and ends the action. Credits live in `getTemporaryAttributtes()`, keyed by NPC index and id.
Only the ids that actually carry a `Knock-Out` menu option in the 950 cache are bound — the plain and
Lure-only villager variants (1888/1889/1892/1893/1896/1897) and Bandit 1880 / Brigand 6174 are not.
The wieldable blackjacks (4599, 4600, 6408, 6410, 6412, 6414, 6416, 6418, 6420, 18644) are all pinned
and one must be in the weapon slot. Routed through `Native950Interactions.npcSkill` /
`processNpcSkillApproach`.

**The `Lure` option is not implemented** — it walks the target to a spot with no other NPC of the
same kind in sight, which needs NPC pathing the native layer does not own. Knocking out works where
the target already stands.

### 2.9 Equipment bonuses

From `Thieving` §Boost types and stacking and §Useful items:

* **Ring of Vitur 59954** — +5 % on every Thieving action.
* **Gloves of silence 10075 or exoskeleton bracers 31769** — +5 % while pickpocketing only; the wiki
  lists them as alternatives, so they do not stack.
* **Complete Trahaearn exoskeleton set** (headband 31766, torso 31767, legs 31768, bracers 31769) —
  *"gives a 10 % to avoid being stunned and damaged while pick pocketing"*: a failed pickpocket on a
  target that would normally stun instead prints the plain failure message.
* **Lockpick 1523 (+3 %) / master thief's lockpick 42617 (+7 %)** on the chest and door lock rolls.

### 2.10 Routing, commands, shared files

Shared files touched, each with a minimal local edit:

| File | Edit |
|---|---|
| `game/com/rs/game/player/client/Native950Interactions.java` | one term added to `skillOption`, three `else if` branches added to `processSkillApproach`, one term added to `npcSkill`, one branch added to `processNpcSkillApproach`, one term added to `findObject` |
| `game/com/rs/game/player/client/Native950DevelopmentCommands.java` | three new `;;nxt` destinations (`thieving` → Ardougne market 2662,3310,0; `stalls` → Varrock tea stall 3181,3438,0; `roguesden` → 3042,4959,0) and the help line |
| `game/com/rs/game/player/client/Native950SkillNpcPopulation.java` | two lines so bound thieving NPC ids are admitted by the existing spawn loader |
| `content/com/rs/game/player/actions/thieving/PickPocketAction.java` | one added constructor so the native journey can be built by the caller; the 910 constructor and every override are unchanged |

`ActionManager`, `Skills.addXp`, `Native950Skilling.canGiveItems/giveItems` and `WorldTasksManager`
remain the owners of timing, XP, atomic inventory and respawn. The base XP handed to `addXp` is the
wiki base XP in every case. `content/.../def/PickPocketableNPC.java` and `def/Stalls.java` were **not**
edited: they stay as the legacy 910 data for the non-native path.

### 2.11 Persistence

**PERSISTENCE_CHANGED: no.** No version-5 save block was opened and no `Native950Save*` or
`Native950SkillProgress` file was touched. The two pieces of per-player state this pass introduces —
the fresh-target attempt counter and the per-chest 0–7 step — both reset on a target switch or a
logout in retail, so they live in `Player.getTemporaryAttributtes()`. Thieving XP and level continue
to ride the ordinary `Skills` / `Native950SkillProgress` snapshot.

---

## 3. Commands run and results

All from Git Bash after `source <project>/temp/skills4/tools.sh`.

| Command | Result |
|---|---|
| `s4_compile thieving` | **exit 0, zero errors** (run before every commit; final run after the last change) |
| `s4_run thieving com.rs.game.player.client.Native950ThievingFourthPassAcceptance` | **PASS** (8 assertion blocks, listed below) |
| `s4_run thieving com.rs.game.player.client.Native950ThievingHunterAcceptance` | **PASS** (both blocks; 263 pickpocket ids, 49 stall ids, 4 butterflies) |
| `s4_test thieving Native950ThievingFourthPassTest Native950ThievingHunterTest` | **OK (20 tests)** |
| `s4_probe thieving tools/ThievingSafeScan950.java ThievingSafeScan950` | `DONE placements=20` (see §2.7) |
| `s4_probe thieving tools/ThievingDoorSweep950B.java ThievingDoorSweep950B` | all nine bindable doors confirmed on the map; no Pick-lock/Lockpick object at the H.A.M. trapdoor |
| `s4_probe thieving tools/ThievingPinGenerator950.java ThievingPinGenerator950 <resources>/native950` | `items=189 npcs=263 objects=176 sequences=6 varbits=39 varps=5 missing=0`, and re-running it leaves `thieving-fourthpass-950.properties` byte-identical |
| `bash temp/skills4/check-eol.sh thieving` | `0 normalised file(s) found` (run before every commit) |

`Native950ThievingFourthPassAcceptance` output:

```
PASS: 68 pickpocket rows over 263 NPC ids, 49 stall rows, 26 chest rows admitted by the 950 cache
PASS: wiki success curve, fresh-target decay, multiple-loot tiers and respawn conversion
PASS: slot-1 Pickpocket targets start, reward and award XP; worn success bonuses apply
PASS: stall level gate, wiki XP, empty-variant depletion, 12-tick respawn and weighted loot
PASS: chest level gate, six-step lock-picking, wiki XP split, loot and respawn
PASS: 18 pickable door placements, level and lockpick gates, failure experience and the wiki open/failure XP ratio
PASS: 4 Rogues' Den wall safes, stat_random chance, stethoscope, floor-spike failure, retry cadence and the drop-log loot table
PASS: 4 blackjack knock-out rows, level/blackjack gates, 100 life-point failure and the automatic post-knock-out pickpockets
PASS: fourth-pass Thieving tables, chance curve, stall respawn/empty variant and multi-step chests
```

### Repaired pre-existing tests

Neither of this skill's two pre-existing programs was in the brief's list of seven stale
toolbelt-related acceptance programs, but both had assertions that were only true of the third-pass
code. They were repaired without weakening them:

* `Native950ThievingHunterAcceptance`: the bound-id count now accepts a Pickpocket option in **any**
  menu slot (it hard-coded slot 3); the roll operator was inverted (`b->b-1` used to mean "succeed"
  under the 910 formula and now means "fail" under the wiki curve); and the failure/stun scenario now
  runs at the target's own unlock level, because at level 99 a level-1 target is a 100 % chance and
  cannot fail. Every other assertion is unchanged and still passes.
* `Native950ThievingHunterTest`: the three Thieving tests now assert the wiki models
  (`Native950ThievingChance`) instead of the deleted 910 helpers; the four Hunter tests are untouched.

---

## 4. Local approximations (stated plainly)

1. **Multiple-loot trigger rate.** The wiki publishes the level/Agility thresholds for ×2/×3/×4 but
   **not** the per-attempt chance of a multiple-loot roll. The third-pass `rand(51) < 5` (≈ 9.8 %)
   roll is kept unchanged and remains an undocumented local approximation.
2. **Chest step feedback.** There is no bound progress-bar component, so the six lock-picking steps
   are surfaced as chat messages ("You pick another of the chest's locks (3/6)."). The varbit itself
   is set correctly, so a running client renders the right chest state.
3. **Chest `AVAILABLE_STEP` / `LOOTED_STEP`.** Transform indices 0 and 7 both resolve to the same
   "Search" variant, so which one the client draws as an untouched chest cannot be confirmed
   headlessly. Index 0 is treated as available and index 7 as looted; swapping the two constants in
   `Native950ThievingChests` is the complete change if a running client shows otherwise.
4. **Magic axe hut door level.** `Template:Pickable Doors` says **23**; the door's own article says
   **32** twice (its `{{Thieving info}}` and its success calculator `req1=32`). The dedicated article
   is used. Both citations are recorded here.
5. **Yanille Agility Dungeon door XP.** The pickable-doors table and the article's prose both say
   **50**; the article's `{{Thieving info}}` says `xp=500`. 50 is used.
6. **Door trap ordering.** The wiki says a trapped door takes "two successive rolls", the trap one
   first, without saying whether a sprung trap also ends the attempt. It is implemented as the
   literal reading: the trap damages the player and the lock roll still follows in the same attempt.
7. **Wall safe animation.** The 950 cache has no separate safecracking sequence bound, so the generic
   thieving reach animation 881 is used.
8. **Stun never kills.** A stun is capped at `hitpoints - 1`. Retail stun damage can kill; the general
   non-combat death/recovery service is still unported, so the third-pass floor is kept deliberately.
9. **Word rarities.** Where a wiki loot row gives only a word ("Common", "Uncommon", "Rare",
   "Very rare") instead of a fraction, `thieving-loot-950.tsv` uses the documented local mapping
   60 / 25 / 10 / 1. Every row with a published fraction uses the fraction.
10. **Chests with no published coin row** carry the `nothing` loot table: the wiki describes their
    item tables in prose only, and no item id was invented. They still award the full wiki XP.
11. **Quest and reputation gating is absent.** Targets and stalls that retail gates behind a quest or
    behind Menaphos district reputation (Monkey knife fighters, cave goblins, H.A.M. guards, the
    Menaphos marketeers/market guard/lamp stall/silk stall, the Prifddinas clan workers, the Cadarn
    chest, the Zanaris and Darkmeyer stalls) are bound **ungated**, because there is no quest engine
    on the native path. Nothing else about them is changed.
12. **Area lock-outs are absent.** The Rogues' Castle 2-minute per-floor lock-out, the Arc 5-minute
    per-island lock-out and the Prifddinas 20-minute per-clan lock-out are not implemented (their
    client overhead sprite is unbound), so the effective rate of the Rogue Enforcer, Rogue Captain,
    Cyclops, Waiko islander and clan-worker rows is higher here than in retail.
13. **Brigand knock-out looting count.** The wiki gives the number of pickpockets a knock-out
    allows for the Villager (1, `Villager`), the Menaphite Thug (2, "players can pickpocket the
    thug twice") and the Bandit (2, `Blackjacks` §'Double Double Hit': "a bandit or Menaphite
    Thug has been knocked-out, been pick-pocketed twice"), but **not** for the Brigand. The
    Brigand is given 2, inferred from the Bandit and Thug rows it otherwise matches exactly
    (same 80/240 chance, same 10 XP, same 100 life-point failure). It is one TSV column
    (`looting`) to change if it turns out to be 1.
14. **Blackjack coshing animation.** The cache has no separate coshing sequence bound, so the
    generic thieving reach animation 881 is used, as for the wall safe.
15. **Post-quest loot variants** are not implemented: the Rogues' Den wall safe keeps its
    pre-`Dishonour among Thieves` table (no noted gems, no tripled coins), and the
    `Lost Her Marbles` miniquest loot upgrade for men/women/farmers/master farmers is not applied.
16. **Chest lock chance.** No chest article publishes a `low`/`high` pair and the wiki documents no
    chest-specific formula, so the chest lock rolls reuse the pickpocket 75 %+1 %/level curve with
    the published lockpick percentages on top. This is an approximation, not a published model. (The
    doors, which *do* publish pairs, were moved to the generic skilling-success function at the
    verify stage — §2.6.)
17. **Chest total experience.** `Template:Thieving chests`, which `Thieving` §Thievable chests calls
    "the total experience values *x*", is used. Four individual chest articles give a very slightly
    different *x* in their own `{{Thieving info}}` (Simple Chest 79 vs 80, Robust Chest 372.4 vs
    372.5, Chest (Ardougne Castle) 1131.3 vs 1130, Chest (magic axe hut) 135.1 vs 135). The template
    is used throughout; the difference is at most 1.3 XP per chest.
18. **Stall failures are not rolled.** See §5.1: six stall articles publish a success chart, but the
    consequences of a failed steal are not documented anywhere, so no failure was invented.

---

## 5. Remaining gaps

### 5.1 Not implemented, with the concrete blocker

| Content | Blocker |
|---|---|
| **Safecracking (62–120)** — the activity | Its safes (111233, 134525, 134587, 104736) have **no map placement anywhere in the 950 cache** (whole-world sweep, §2.7; re-run independently at the verify stage over a wider id set — any object with a `Crack*` option or a name containing "safe" — with the same result: `111233/134525/134587/104736 placements = 0/0/0/0`). None of the four is a transform parent either (`transforms=null`, `configFileId=-1`), so there is no varbit state that turns a placed object into them. What *is* placed is the looted variant **134526 `Safe (looted)`** (no menu options), at 965,2890,0 / 997,2885,0 / 964,2893,2 plus their instance-template copies — so a later pass that wants to port the activity has real coordinates to spawn the crackable variant on and need not invent any. Separately, the loop is a click-on-cue timing minigame whose flash/audio cue is not bound, and the stethoscope shop, small loot bag 42611, pilfer points, Dodgy Derek's and Chief Thief Robin's fencing dialogue are all unbound. The per-region XP tables are recorded in `reports/thieving-audit.md` §B.5 and in `temp/skills4/wiki/thieving/Safecracking.tables.txt` for whoever ports the placements. |
| **Loot for five 120-band stalls** (Zanaris Market spirit 107, Zanaris Market seed 114, Darkmeyer meat 115, Darkmeyer magic 117, Darkmeyer potion 119) | **Correction made at the verify stage:** an earlier draft of this report claimed these stalls have no published loot table. That is wrong. Their articles carry `{{DataTable|view = drops}}`, which renders a full table with exact rarities out of the wiki's structured drops data (Darkmeyer meat 9 rows / 2,720 samples, Zanaris spirit 12 rows / 5,515, Zanaris seed 17 rows / 22,517, Darkmeyer potion 13 rows / 1,000, Darkmeyer magic 11 rows / 1,200 plus Ring of Vitur 1/10,000); the tables are simply not in the page wikitext, so `s4_wiki` does not show them. The five rows still ship with the `nothing` loot table — no item was invented — but this is now a **known missing table, not an absent one**, and the 60-odd item ids can be read off the rendered pages by whoever closes it. (The sixth 120-band stall, the Zanaris Market trinket stall, does publish its table inline and **is** implemented.) |
| **Stall failure rolls** | Six stall articles publish a `{{Skilling success chart}}` for stealing — Food Stall `192/512`, General Stall `128/512`, Crafting Stall (Ape Atoll) `128/512`, Silk stall (Menaphos) `117/240`, Magic Stall `0/180`, Scimitar Stall `0/180`, all at their own requirement. Every other stall article publishes none. This implementation always succeeds, so the Magic and Scimitar stalls in particular are roughly twice as fast here as in retail at level 65 (`0 + floor(180×64/98) = 117` → 45.9 %). It is not implemented because the wiki documents no consequence of a failed steal at all — no stun, no damage, and no statement about whether the stall still depletes — and inventing one is exactly what this pass forbids. The six low/high pairs are recorded here so a later pass can bind them once the failure behaviour is known. |
| **H.A.M. Hideout trapdoor** (level 1, 4 XP) | The wiki's `Trapdoor (H.A.M. Hideout)` gives ids 134447/134448 with a members-only `Lockpick` option at 3165,3252, but a sweep of that whole area for any object carrying a `Pick-lock`/`Lockpick` option found none (`out/thieving-doorsweep-b.log`). The option does not exist in this cache's placement, so the row is left unbound rather than guessed. |
| **Blackjacking's `Lure` option** | The knock-out half is implemented (§2.8). `Lure` walks the target to a spot with no other NPC of its kind in sight, which needs NPC pathing owned by the combat/AI layer, not by the native skill layer. |
| **Blackjack failure aggression** | The wiki says a failed knock-out also makes the target attack. The 100 life-point cost is applied; turning the NPC aggressive is owned by the native combat layer and is not triggered from the skill action. |
| **Guard aggression on a stall theft and the 20-minute stall-owner trade lock-out** | The wiki states only that nearby guards "may attack" and that owners refuse to trade for "about 20 minutes"; there is no published chance, no aggro radius and no trade-lockout flag to bind. Building it would mean inventing all three numbers. |
| **Ogre coffins** (level 20, 27 XP, 1 XP on failure, 1–4 level drain) | Fully documented (`Ogre Coffin`) and the objects are placed, but the mechanic needs a temporary Thieving-level drain and a two-table loot roll (items + bones), and it is quest-gated behind `Zogre Flesh Eaters`. Audit priority **low**; deferred with the data recorded. |
| **Dorgesh-Kaan wire machine** (level 44) | Objects 22728/22730 exist at 2716,5272–5274; the wiki documents it as a quest-only `The Lost Tribe` step, not an ordinary training method. Audit priority **low**. |
| **Thieves' Guild** (coshing/pickpocketing volunteers, practice chests and doors, hanky points, Jerrod's cape) | Needs the `Buyers and Cellars` / `A Guild of Our Own` quest chain, a guild instance, a weekly-capped hanky-point counter and a reward shop. |
| **Pyramid Plunder** (21–91) and **Heists** (95+/108+) | Minigame/instance interfaces (room varbits, urns, mummy, sarcophagus, timers; guard patrols and traps) — none bound. |
| **Ardougne cloak / Ardougne achievements (+10 %)**, **Black ibis outfit (+5 % XP)**, **soul-in-a-box (+2 %)**, **Magpie familiar (+3 %)**, **finger discounts (+2…10 %)**, **Crystal Mask (+15 %)** | Each needs a state this engine does not have: an achievement-tier flag (the wiki is explicit that the Ardougne cloak need not even be worn — the achievements are what count), a Pyramid Plunder drop, an activated pocket item, a familiar, a pilfer-point unlock, or a prayer/Light Form state. The Black ibis XP bonus would additionally have to multiply the XP handed to `Skills.addXp`, which the pass brief reserves. |
| **The rest of the stun-dodge table** (featherfingered necklace, camouflage sets, shock absorber) | Reward-shop and minigame items with no bound source; only the Trahaearn exoskeleton set's published 10 % is implemented. |
| **Boost arithmetic model** | The wiki says equipment boosts are "additive to each other, then applied as a single multiplier to the interpolated value" of the generic skilling-success formula, and that is now exactly what the safes, the doors and the blackjack knock-outs do. The pickpocket and chest paths use the Thieving-specific 75 %+1 %/level curve, on which the wiki publishes no multiplier form, so the +5 %/+3 %/+7 % figures are added to the final percentage there. That is the one place where the two published models are reconciled by hand. |
| **Lethal stun damage** | A general non-combat death/recovery service is still unported. |
| **World spawns** | Only 66 of the 364 pickpocketable 950 ids have rows in `data/npcs/spawns.json`. The loader now admits every bound id, but H.A.M. members, most city guards, master farmers, knights, thugs, elves and every Menaphos/Um/Darkmeyer target still have no spawn row, so they must be spawned with `;;npc <id>` for now. **No spawn coordinate was invented** and `data/npcs/spawns.json` was not modified. |

### 5.2 High-priority audit items status

Every audit item marked **high** is implemented, with one documented exception: Safecracking (audit
§B.5, "high for 62–99"), which §2.7 shows cannot be bound in this cache. The band it was meant to
cover is served instead by the chests (levels 13–119, implemented in full), the pickpocket targets
from 62 up (Rogue Enforcer 62, Wizards' Tower mage 64, Watchman 65, Paladin 70, Monkey knife fighter
70, Gnome 75, Archaeologist 78, Hero 80, Crux Eqal Knight 83, Elves 85, Trader 90 …) and the Gem,
Magic, Scimitar and Spice stalls.

---

## 6. Commit history on `skill/thieving`

```
3c294af  work in progress recovered after usage-limit interruption (uncompiled)
eb99420  audit probes (site scan, definition dump, loot-filter)
76a0a84  fourth-pass audit report (62 inaccuracies, 98 missing rows, 12 out-of-reach)
a83e270  pin down safe/coffin/wire-machine placements in the audit report
2537a07  wiki-accurate tables (targets/stalls/loot/chests), success-chance model, chest lock-picking, cache pins
4f2dd25  fourth-pass acceptance program, repaired existing acceptance, chest reach fix, nxt destinations, natural spawns
2dc8024  JUnit coverage for the wiki chance model, chest XP split, weighted loot and shipped tables
47e2265  worn success-chance bonuses on the wiki chance path
b733a66  work in progress committed after usage-limit interruption (first door binding)
c9897ac  restore baseline line endings on 2 file(s) (merge hygiene, no content change)
aa5b3c5  rebind every pickable door to its published wiki placement, add trap/failure XP, acceptance and JUnit cover
9e91249  Rogues' Den wall safes (stat_random chance, stethoscope, floor spikes, drop-log loot) plus the whole-world safe sweep
df9c328  exoskeleton bracers as the gloves-of-silence alternative and the full-set 10% stun dodge
d817166  fourth-pass implementation report
13c5be2  blackjacking knock-outs (wiki stat_random chance, 100 LP failure, automatic pickpockets)
```

---

## 7. Verify-stage findings and changes

An adversarial verify pass re-fetched the wiki independently (not from `temp/skills4/wiki/thieving`),
re-ran every probe with its own code, and spot-checked 60+ shipped values. Results:

**Confirmed as shipped** — every pickpocket level/XP/stun/damage sampled (Man, Woman, Farmer, male
H.A.M., Master Farmer, Guard, Rogue, Cave goblin, Knight of Ardougne, Paladin, Gnome, Hero, Watchman,
Monkey knife fighter, Goebie scavenger, Trader, Vyrewatch tither, Archaeologist, Archaeology
professor, Crux Eqal Knight, Rogue Enforcer, Rogue Captain, Trainee archaeologist, Wizards' Tower
mage/master mage, Waiko islander, Cyclops, Gullible tourist, Menaphite marketeer, Menaphos market
guard, Vyrelord consumer, TzHaar-Hur trader); all 26 chest rows (level, total XP, respawn) against
`Template:Thieving chests`; all 36 distinct stall rows (level, XP, respawn) against each stall's own
`{{Thieving info}}`; the four blackjack rows against each target's Knock-out block and
`{{Skilling success chart}}`; the Rogues' Den wall safe in full (placements, 25/70, 3.6 s, 8/160,
16/196, 50 % spikes, 20-60 LP, 2-tick retry, 1006/125/78/34 of 1243); the Bakery, Fish, Gem, Market
and Fur loot fractions and every item id behind them.

* **Stall completeness** — every page in the wiki's `Category:Stalls` was checked for a
  `{{Thieving info}}` block. Only the 36 rows already bound have one, so the stall table is complete.
* **Door placements** — an independent probe read the live 950 map at each of the 18 bound
  coordinates and required the expected object id *and* a `Pick-lock` option: `DOORS ok=18 bad=0`.
* **Safe sweep** — re-run over all 65,536 regions with a wider id set (any object with a `Crack*`
  option, plus any object whose name contains "safe", plus the four Safecracking ids explicitly):
  `111233/134525/134587/104736 placements = 0/0/0/0`. The only `Crack` placements in the world are
  object 7235 (the four Rogues' Den safes plus instance-template copies) and object 52306 (Thieves'
  Guild instance templates only). §5.1 records the one new detail this turned up.
* **Pins** — regenerating `thieving-fourthpass-950.properties` produces a byte-identical file.

**Defects found and fixed at the verify stage:**

1. **Pickable doors used the wrong success model.** They rolled the pickpocket 75 %+1 %/level curve,
   which makes every door 75 % at its own unlock level and 100 % not long after — e.g. the Yanille
   Agility Dungeon door was 100 % at level 82 against a published ~13 % at level 99. Every door
   article publishes its own skilling-success `low`/`high` pair and says the lock is decided by
   "two successive skilling success chance rolls". The rolls now use
   `Native950ThievingChance.statRandomBasisPoints` with the published pairs, including the Port Sarim
   cell door's four-step stacking failure bonus and its lockpick pairs (§2.6). The trap rolls use
   their own published "Disarming the trap" pairs instead of a requirement-1 pickpocket roll, which
   at level 26+ had made a trap effectively impossible to spring.
2. **Boost arithmetic on that path.** Worn bonuses on the door rolls are now the wiki's single
   multiplier on the interpolated value, not an addition to a final percentage
   (`statRandomBasisPoints(level, low, high, boostPercent)`).
3. **"The six 120-band stalls have no published loot table" was false.** Five of them publish theirs
   through `{{DataTable|view = drops}}`, which renders from the wiki's structured drops data and
   therefore never appears in the raw wikitext `s4_wiki` fetches. Nothing was invented, so no shipped
   value is wrong, but the gap is now recorded accurately in §5.1 and in the TSV header.
4. **Report wording** — the Fairy trader was described as carrying no stun; the wiki gives it a
   5-tick stun with zero damage, which is what the table already shipped. The pin count in §3 said
   189 items in §2.1 and 179 in §3.

**Found, recorded, not implemented** (see §4.16-4.18 and §5.1): the chest lock rolls reuse the
pickpocket curve because no chest article publishes a pair; six stall articles publish a success
chart that this implementation does not roll, because the wiki documents no consequence of a failed
steal; `Template:Thieving chests` and four individual chest articles disagree about *x* by up to
1.3 XP; and a knocked-out blackjack target keeps its automatic-pickpocket credit until it is spent
rather than expiring on a timer the wiki does not publish.
