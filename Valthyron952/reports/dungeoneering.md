# Dungeoneering — fourth-pass implementation (skill 24)

Worktree `temp/skills4/wt/dungeoneering`, branch `skill/dungeoneering`, baseline `c1c2df5`.
Specification: `reports/dungeoneering-audit.md` (this pass's audit stage). Cache:
`<project>\cache` (flat, read-only, never modified). Wiki:
`https://runescape.wiki`, pages cached under `temp/skills4/wiki/dungeoneering/`.

---

## 1. Sources

### 1.1 Wiki pages relied on, per value

| Value | Page |
|---|---|
| `FloorXP = floor x 100`, `LevelXP = ceil(60 x e^(0.05 x level))`, the modifier stack and "Complexity and Deaths are applied multiplicatively to the total modifier" | [Dungeoneering/Winterface](https://runescape.wiki/w/Dungeoneering/Winterface) |
| Size +0/+250/+500 %, bonus rooms 0..+60/110/360 %, solo difficulty +75/+150/+300 %, mobs killed −10 %..+10/20/30 % at 80 % of spawned, Floor XP Boost +25 % per stack capped +300 %, deaths −6 % each up to four | [Dungeoneering/Winterface](https://runescape.wiki/w/Dungeoneering/Winterface) |
| The same formula as algebra (`Penalty percentage = Complexity + Deaths`, `Adjusted = Base x (1 + Penalty percentage)`, `Final = Adjusted x (1 + Bonus XP percentage)`), the complete 120-row published Level XP table, the five floor-buff caps, and "The medium or large size can only be selected with high complexity" | [Dungeoneering](https://runescape.wiki/w/Dungeoneering) — sections *Floors*, *Dungeon size*, *Ending a dungeon* |
| Tokens = 20 % of the experience received, rounded down | [Dungeoneering token](https://runescape.wiki/w/Dungeoneering_token) |
| Complexity Low −75 % / High +0 %, High unlocked after one dungeon | [Complexity](https://runescape.wiki/w/Complexity) |
| 60 floors, six themes, `level = 2 x floor − 1`, unlock in order, F2P cap floor 35, and the **Milestones** table: theme first-completion token bonuses 15 000 / 30 000 / 45 000 / 60 000 / **75 000** / **90 000** on floors 11 / 17 / 29 / 35 / 47 / 60 | [Dungeoneering floors](https://runescape.wiki/w/Dungeoneering_floors) |
| Prestige deleted; replaced by the five floor buffs in cycle order, reset when current progress equals the floors available | [Dungeoneering Remastered](https://runescape.wiki/w/Dungeoneering_Remastered#Prestige_replaced_with_floor_buffs), [Dungeoneering/Prestige](https://runescape.wiki/w/Dungeoneering/Prestige) |
| Resource dungeon levels and one-time XP, and the 282 600 XP total | [Resource dungeons](https://runescape.wiki/w/Resource_dungeons) |
| Daemonheim melee monster combat levels, lifepoints, max melee hit, attack level, defence level and attack speed per version | [Giant rat (Dungeoneering)](https://runescape.wiki/w/Giant_rat_(Dungeoneering)), [Ice spider (Dungeoneering)](https://runescape.wiki/w/Ice_spider_(Dungeoneering)), [Ice warrior (Dungeoneering)](https://runescape.wiki/w/Ice_warrior_(Dungeoneering)), [Ice giant (Dungeoneering)](https://runescape.wiki/w/Ice_giant_(Dungeoneering)) |

### 1.2 Cache evidence generated this pass

| Probe (in `tools/`) | Output | What it established |
|---|---|---|
| `Native950DungeoneeringResourceProbe.java` | `reports/dungeoneering-probe-resource.txt` | Scanned all 32 768 map squares, 5 173 of which carry a location file, and found **29 "Mysterious entrance" placements**; 19 of them match a wiki resource-dungeon map pin. Their XP sums to exactly the published **282 600**, which is the cross-check that the 19 are the right 19. |
| `Native950DungeoneeringPinProbe.java` | `reports/dungeoneering-probe-pins.txt` | SHA-256 of 39 NPC and 19 object definitions, plus each decoded name / combat level / size / options. 0 missing. Every combat level matches the wiki infobox version list. |
| `Native950DungeoneeringCombatProbe.java` | `reports/dungeoneering-probe-combat.txt` | Which Daemonheim ids the shared `Native950NpcCombatCatalog` admits, and with what stats. |

The audit's earlier claim that ids such as `10481..10484` were missing authored combat rows, and that
`10485/10486` carried an "implausible hp=811", was measured against the installed
`Valthyron952/data` tree. **This branch's own `data/npcs/*.json` already carried the repaired rows**
(they were committed by the interrupted first attempt in `2229a76`, with the line endings restored in
`88cc2e9`); with that root all 37 guardian versions are admitted. See §4.

---

## 2. Changes, with the evidence for each value

### 2.1 Reward formula — fixes audit A1, A2, A3, A10, A18; builds B1, B2, B8, B9

New pure class `game/com/rs/game/player/client/Native950DungeoneeringRewards.java` (no engine, no
cache, no packets):

```
base            = floor * 100 + ceil(60 * e^(0.05 * clamp(level,1,120)))
totalModifier   = 1 + size + soloDifficulty + bonusRooms + mobsKilled + 0.25 * min(stacks,12)
penaltyFactor   = max(0, 1 + complexityPenalty + deathPenalty)
final           = floor( base * totalModifier * penaltyFactor )
tokens          = floor( 0.20 * final )
complexityPenalty = -0.75 (Low) | 0.00 (High)
deathPenalty      = -0.06 * min(deaths, 4)
```

* The level curve was verified against **all 120 published Level-XP rows** of the table on
  *Dungeoneering#Ending a dungeon* (levels 1..120): `ceil(60 * e^(0.05 * level))` reproduces every
  one of them exactly, 120/120, with no other rounding mode fitting level 1 (63.08 → 64). Twenty-one
  representative rows are asserted in the acceptance program and in
  `Native950DungeoneeringFourthPassTest`.
* Complexity and deaths are **summed with each other into one penalty percentage**, and that single
  factor is applied multiplicatively to the total modifier. *Dungeoneering#Ending a dungeon* states
  this as algebra — `Penalty percentage = Complexity + Deaths`, `Adjusted = Base x (1 + Penalty
  percentage)` — and the Winterface page as prose ("The Complexity and Deaths modifiers are then
  applied multiplicatively to the total modifier ... the penalty for these is very steep"). The two
  readings differ only when a Low-complexity floor also has deaths: four deaths on Low leave 1 % of
  the total modifier, not `0.25 x 0.76 = 19 %`. (The first implementation of this pass applied them
  as two separate factors; the verify pass corrected it to the published algebra.)
* Deleted: `BASE_XP = 150`, `tokens = baseXp / 10` (10 %), and the invented challenge ladder
  `450 + (level − 20) x 10`.

Worked examples now asserted in the tests and the acceptance run:

| Run | Result |
|---|---|
| Floor 1, level 1, small, low complexity, all 3 guardians | `164 x 1.85 x 0.25` → **75 XP, 15 tokens** |
| Same at high complexity | `164 x 1.85` → **303 XP** |
| Floor 1, level 1, large, high complexity, all 9 | `164 x 9.30` → **1 525 XP** |
| Same with four deaths (small, high) | `164 x 1.85 x 0.76` → **230 XP** |
| Floor 60, level 120, large, high, all rooms, all mobs, +300 % boost | `30 206 x 15.90` → **480 275 XP** |

### 2.2 Floors, themes, complexity and size — A4, A5, A6, A13; B3, B4, B5, B6

* `resources/native950/dungeoneering-floors-950.tsv` — 60 rows,
  `floor / theme / themeIndex / levelRequired / members / themeFirstCompletionTokens`. Theme names are
  the ones enum `9154`/`12064` carry in the cache; the level column is `2 x floor − 1` and is
  re-derived and compared at load time.
* `Native950DungeoneeringData.java` loads and validates the three tables, and holds the 58 new pins.
* `Native950Dungeoneering.start(player, floor, complexity, size)` gates on, in order: lobby, no live
  run, combat available, valid floor/complexity/size, `level >= 2*floor-1`, unlock-in-order, and the
  high-complexity unlock, and (added by the verify pass) the *Dungeoneering#Dungeon size* rule that
  "the medium or large size can only be selected with high complexity". Every refusal is a message
  and reserves nothing.
* Size maps onto the bounded run: **Small 3, Medium 6, Large 9** guardians, in waves of three. The
  old "three-wave frozen challenge" is now simply the Large size. The size screen labels Medium and
  Large as "needs high complexity" when Low is selected, keeping the five-row option count constant.
* Selection runs through `Native950DungeoneeringDialogue` as a chain of five-row screens on the bound
  1188 chatbox interface (the only verified dialogue surface): main → floor (paged four at a time,
  highest first, fifth row "More floors."/"Never mind.") → complexity → size. Row positions on the
  complexity and size screens are fixed, and every screen passes exactly five options so the client
  script and the response validation see a constant option count.
  `Native950QuantityInput` was **not** used for the floor number: it is bank-scoped (it requires a
  bank epoch and container snapshot) and cannot carry a free integer prompt.

### 2.3 Floor buffs replacing prestige — A7, A16; B7, B21

New pure class `Native950DungeoneeringProgress.java`:

* Completing floor *F* unlocks *F+1* when *F* is the frontier floor, then ticks off *F* if it is
  unticked, otherwise the lowest unticked floor of *F*'s theme; if the theme has none left, no floor
  is ticked and **no buff is awarded**.
* A tick awards the next buff in the fixed cycle: Death Penalty Reduction +1 %, Extra Resource Chance
  +2 %, Skilling XP Boost +1 %, Damage Reduction +1 %, Large Floor XP Boost +25 %, repeat.
  Stacks are derived from a single `buffsAwarded` counter as `(buffsAwarded + 4 − slot) / 5`, so the
  fifth floor completed carries one Large Floor XP Boost stack and the tenth carries two.
* `largeFloorXpStacks()` is capped at 12 (the published +300 %) and is snapshotted **at run entry**,
  so a buff earned by the run being claimed cannot pay for itself.
* When current progress reaches the number of floors available to the player
  (`min(highestUnlocked, (level+1)/2)`), the ticks and the buffs reset to zero.
* Theme first-completion token bonuses are paid once each, on the completion that unlocks the floor
  above the theme's last floor. The *Dungeoneering floors* page's **Milestones** table publishes all
  six: floor 11 → 15 000, 17 → 30 000, 29 → 45 000, 35 → 60 000, **47 → 75 000, 60 → 90 000**. (The
  first implementation of this pass read only the four prose sentences and paid Occult and Warped
  nothing; the verify pass added the two missing rows. Floor 60 unlocks no floor above it, so the
  Warped milestone is claimed on the completion that ticks floor 60 itself.)
* Only the four buffs' *bookkeeping* is implemented; Large Floor XP Boost is the only one that
  currently changes anything, because the other four affect death cost, resource yield, skilling XP
  and damage taken inside a dungeon, and this port has no in-dungeon skilling or resource nodes.
  **Stated approximation**, not a silent one.

### 2.4 Death penalty — A10, B8

`onPlayerDeath` no longer voids the run. It increments `run.deaths`, opens a 25-tick respawn grace
window (a repeat notification inside the window cannot double-count), and leaves the guardians and
the chamber reservation in place. The shared combat service recovers the player in Lumbridge; the
next `Native950Dungeoneering.tick` that finds them usable and not mid-teleport returns them to the
chamber entry. If they do not return within the window the run is retired with no reward. Four deaths
are counted, at −6 % each.

### 2.5 Daemonheim guardians — A8, A9; B11, B12

* `resources/native950/dungeoneering-monsters-950.tsv` — 37 rows across four families:
  Giant rat `10480..10486` (cb 4/14/25/36/47/58/70), Ice spider `10157..10167` (1..70),
  Ice warrior `10225..10235` (1..138), Ice giant `10762..10769` (18..138). Every id, name, combat
  level and size is re-checked against the running cache by the acceptance program, and every id is
  SHA-256 pinned.
* `GUARDIAN = 88` ("Dungeon rat", a Clock Tower NPC, not a Daemonheim monster) is gone from the
  spawn path. The floor now selects its guardian by a combat-level cap that runs linearly from the
  weakest version (cb 1) at floor 1 to the strongest (cb 138) at floor 60; ties are broken
  deterministically by `floor % tiedCount`, which gives variety without randomness.
* `Native950Dungeoneering.guardianFor(floor)` falls back to the strongest on-theme version the
  running data tree can actually admit, so the feature and its tests work against any `data/` root.

### 2.6 Resource dungeons — B19

* `resources/native950/dungeoneering-resource-dungeons-950.tsv` — 19 rows,
  `levelRequired / oneTimeXp / objectId / x / y / plane / name`. Coordinates come from the world-map
  scan, not from the wiki.
* `Native950Dungeoneering.handlesObject` accepts option 1 on an exact `(objectId, x, y, plane)`
  match, so a second placement of the same object id elsewhere in the world is **not** routed (this
  matters: `52860`, `52861`, `67212` and `64291` each appear twice in the map).
* First use pays the one-time experience and sets a bit in the saved 19-bit mask; a repeat says so and
  pays nothing; below the level requirement nothing is claimed and nothing is paid.
* No shared-file edit was needed: the existing single `Native950Dungeoneering.handlesObject` hook in
  `Native950Interactions` (lines 790 and 839) already carries these.

### 2.7 Token spending — A12, B20

Tokens buy Dungeoneering experience one for one from the Daemonheim Rewards shop. With no bound shop
interface, the dialogue's fifth main-menu row opens an "Exchange tokens" screen offering 100 / 1 000 /
10 000 / all. The exchange is atomic: the tokens are removed before `Skills.addXp` and an
over-request is refused with the balance. The rest of the Daemonheim Rewards catalogue is not
implemented (see §6).

### 2.8 Other

* `;;nxt daemonheim` teleports to the Daemonheim arrival tile (B25). One `case` line and the help
  string in `Native950DevelopmentCommands`.
* `Native950Dungeoneering.status` now also reports the floors available, the current progress and the
  Large Floor XP Boost.
* `notes/Native950Dungeoneering.md` rewritten: it claimed a 10 % token rule (audit A17).

---

## 3. Persistence (schema version 5)

`Native950SkillProgress` `encode()` now writes `5` as the version and appends, as the last block:

```
writeShort(length)            // 0 or 10
writeInt(v) x length          // the Dungeoneering progress snapshot
```

`decode()` accepts versions 1–5 unchanged and reads the block only when `version >= 5`, rejecting any
length that is neither 0 nor 10 and any snapshot that fails range validation (`IOException`, never a
clamp). Total 2 + 40 bytes. The ten ints are:

| # | Field | Range |
|---|---|---|
| 0 | `highestUnlocked` | 1 … 60 |
| 1 | `floorTicks` low 30 bits | 0 … 2^30−1 |
| 2 | `floorTicks` high 30 bits | combined value must fit 60 bits |
| 3 | `buffsAwarded` | 0 … 60 |
| 4 | `highComplexityUnlocked` | 0 or 1 |
| 5 | `themeBonusClaimed` | 6-bit mask |
| 6 | `resourceDungeonsClaimed` | 19-bit mask |
| 7 | `lastFloor` | 1 … 60 |
| 8 | `lastComplexity` | 0 or 1 |
| 9 | `lastSize` | 0 … 2 |

`capture`/`restore` were extended by one argument each; the pre-existing constructor overloads are
kept and delegate with an empty array, so no other caller changed. No player file was written or
migrated.

**Regression found and repaired by the verify pass.** The existing
`modern947.Native950SkillProgressTest` (11 checks, including the version 1→4 migrations) did **not**
pass unchanged, contrary to an earlier draft of this report:
`rejectsUnknownBoonBitsAndResearchWithoutDroppingOldFields` locates the Invention-research byte it
corrupts as `bytes.length - 13`, counted backwards from the end of the blob. The two extra bytes this
block appends moved that offset, so the test corrupted the Divination boon short instead and failed
with `IllegalArgumentException: Invalid saved familiar` rather than the expected `IOException`. The
test now computes the same offset **forwards** from the header
(`4 + 128*4 + 64*4 + 2*4 + 4 + 4 + 1 + 4` = 793), which no appended block of any future schema
version can move — so the eight sibling branches that also append a version-5 block will not
re-break it. Gameplay and the save format are unchanged by the repair; only the test's byte
arithmetic was wrong. 11/11 now pass.

---

## 4. Shared data files

`data/npcs/combatDefs.json` and `data/npcs/npcstats.json` carry the changes the interrupted first
attempt committed; they were reviewed this pass and kept, because every value is on the wiki:

* **combatDefs.json**: 29 rows added (`10158..10161`, `10163..10167`, `10226..10234`, `10481..10484`,
  `10763..10769`) and 8 corrected (`10157`, `10162`, `10225`, `10235`, `10480`, `10485`, `10486`,
  `10762`). The baseline rows were placeholders — `hitpoints 1000, maxHit 1` on every tier, plus
  `hp 53` for the cb-4 Giant rat and `hp 811` for both the cb-58 and cb-70 ones.
* **npcstats.json**: 37 rows corrected (attack and defence levels, affinities). No row added, none
  removed.
* Evidence, re-derived field by field in the verify pass against the four `{{Infobox Monster}}`
  version lists — **37/37 rows exact** on every checked field:
  * `hitpoints` = `lifepointsN` (Giant rat 300/1 000/1 800/2 600/3 400/4 200/5 000; Ice spider
    100..5 000 in 500s after the first; Ice warrior 100/1 000/…/9 000/9 900; Ice giant
    1 300/2 600/…/9 100/9 900).
  * `maxHit` = `max_meleeN`, which those pages **do** publish (Giant rat 12/40/72/104/136/168/200;
    Ice spider 4/20/…/200; Ice warrior 4/40/…/360/396; Ice giant 65/130/195/260/325/390/455/495).
    An earlier draft of this report called `maxHit` "derived as `hitpoints / 25`"; that description
    was wrong — the rows carry the published values, and the Ice giant family is `lifepoints / 20`,
    not `/25`, which a derived table would have got wrong.
  * `attackLevel`/`defenceLevel` = `attackN`/`defenceN` (Giant rat 3/10/18/26/34/42/50; Ice spider
    1/5/…/50; Ice warrior 1/10/…/90/99; Ice giant 13/26/…/91/99).
  * `attackDelay` = the infobox `speed` (4 for rat/spider/warrior, 5 for Ice giant).
* **Approximation, stated:** the three style affinities (`meleeAffinity` 60, `rangeAffinity` 50,
  `magicAffinity` 70) are **not** published on those pages — the infoboxes carry only `aff_weakness`
  (90, which these rows already had and which is unchanged). They are a uniform local choice, not a
  wiki value.
* Only Daemonheim-only NPC ids are touched, so the merge surface is narrow; a structural diff against
  the baseline confirms **every non-Daemonheim entry in both files is byte-identical and in the same
  order**, no row was removed, and the 29 new `combatDefs` rows are appended after the last baseline
  row. Both files keep their baseline line endings (`check-eol.sh dungeoneering` →
  `0 rewritten file(s) found`), and the earlier LF rewrite was repaired in `88cc2e9` before this pass
  started.

The `s4_run` helper pins the runtime data root to `Valthyron952/data`, which does **not** contain these
rows. `Native950DungeoneeringAcceptance` therefore takes an optional second argument naming a data
root, and was run both ways (§5).

---

## 5. Commands run and results

```
source <project>/temp/skills4/tools.sh

s4_probe dungeoneering .../tools/Native950DungeoneeringResourceProbe.java \
    com.rs.game.player.client.Native950DungeoneeringResourceProbe
  -> map squares scanned=32768 withLocations=5173 placements=29

s4_probe dungeoneering .../tools/Native950DungeoneeringPinProbe.java \
    com.rs.game.player.client.Native950DungeoneeringPinProbe
  -> 58 pins emitted (39 npc + 19 object), 0 MISSING

s4_probe dungeoneering .../tools/Native950DungeoneeringCombatProbe.java \
    com.rs.game.player.client.Native950DungeoneeringCombatProbe
  -> admitted=38/38 with this branch's data/, 8/37 with the installed Valthyron952/data

s4_compile dungeoneering                       -> 0 errors
s4_run dungeoneering com.rs.tools.modern.Native950CachePreflight
  -> PASS 950 cache preflight (Dungeoneering verifyCacheBindings included)

s4_run dungeoneering com.rs.game.player.client.Native950DungeoneeringAcceptance
  -> PASS (11 PASS lines; one LIMIT line naming the 29 guardian versions the installed
     data root cannot admit, for which the ladder falls back)

s4_run dungeoneering com.rs.game.player.client.Native950DungeoneeringAcceptance \
    '<project>\temp\skills4\wt\dungeoneering\data'
  -> PASS, including "this data root authors a melee combat row for all 37 guardian versions"

s4_run dungeoneering com.rs.game.player.client.Native950DungeoneeringRoutingAcceptance
  -> PASS ... 605 ticks and 1422 decoded encrypted frames

s4_test dungeoneering Native950DungeoneeringFourthPassTest Native950DungeoneeringTest \
    Native950CombatSecondPassTest
  -> OK (35 tests)     # 34 before the verify pass added one

# package modern947, so run directly rather than through s4_test:
java ... org.junit.runner.JUnitCore modern947.Native950SkillProgressTest
  -> OK (11 tests)     # 1 FAILURE before the verify pass repaired the test's byte offset (see section 3)
java ... org.junit.runner.JUnitCore modern947.Native950SaveStoreTest
  -> OK (29 tests)

s4_run dungeoneering com.rs.game.player.client.Native950InventionRoutingAcceptance
  -> PASS   # the only other acceptance program that exercises Native950SkillProgress

s4_probe dungeoneering .../tools/Native950DungeoneeringResourceProbe.java ...
  -> re-run during the verify pass: map squares scanned=32768 withLocations=5173 placements=29,
     byte-identical to reports/dungeoneering-probe-resource.txt

bash <project>/temp/skills4/check-eol.sh dungeoneering
  -> 0 rewritten file(s) found
```

### 5.1 What the acceptance programs now assert

`Native950DungeoneeringAcceptance` (rewritten):

* 60 floors, 6 themes, `level = 2*floor − 1` on every row, 25 members-only floors, the six theme band
  edges by name, and the four published theme token bonuses.
* All 37 guardian versions decode against the cache with the table's name, combat level and size, and
  are pinned; every one of the 60 floors resolves a melee-admitted guardian whose combat level never
  falls as the floor rises.
* 21/21 sampled published Level-XP rows, `floor x 100`, 20 % tokens, the −75 % complexity penalty,
  the −6 % per-death penalty and its four-death cap, their summed penalty factor (Low + four deaths
  → 1 %), the +300 % Floor XP Boost cap, and the three worked examples in §2.1.
* All 16 frozen room chunks resolve area 115 (unchanged from the baseline).
* All 19 resource dungeon rows: the object is a "Mysterious entrance" with an "Enter" option, it is
  pinned, a real placement of that id stands at that exact tile in the world map, the route accepts
  that tile and refuses a tile five squares away, the levels ascend, and the XP totals 282 600.
* Selection gates: floor 2 refused below level 3; floor 0 and floor 61 refused; high complexity
  refused before the first completion; floor 2 refused until floor 1 is completed — and none of those
  refusals reserves a chamber or spawns anything.
* Resource dungeon entry: refused below the level with nothing claimed, paid once, refused on repeat,
  out-of-range index refused, and the mask survives a snapshot round-trip.
* A floor-1 run at level 1: three guardians of the floor's own id, foreign-player attack refusal,
  owner admission, replayed and foreign death notifications ignored, 15 tokens (20 % of 75) and one
  completion at the exit, floor 2 unlocked, high complexity unlocked, exit replay pays nothing,
  no leaked NPCs.
* Five further completions covering Small/Medium/Large: the objective counts 3/6/9, three guardians
  per wave, the next floor unlocked each time, five ticks of progress, and the buff cycle landing the
  Large Floor XP Boost on exactly the fifth floor.
* The death penalty: the run survives a death, the guardians survive, a repeated notification inside
  the grace window does not double-count, the tick returns the player to the chamber, and the exit
  pays 20 % of the death-penalised experience.
* The schema-5 blob round-trips through `encode`/`decode` and a 61st floor is rejected, not clamped.

`Native950DungeoneeringRoutingAcceptance` (updated): the same encrypted ring/entrance/exit routes as
before, now driving the four-screen selection chain over real 1188 dialogue frames, a small floor-1
run and a large nine-target three-wave floor-2 run through production combat, the wiki reward paid
exactly once, an empty floor row starting nothing, and ring abort cleanup.

`tests/modern947/Native950DungeoneeringFourthPassTest.java` (new, 19 checks) covers the reward
arithmetic, the bounds rejections, the floor and resource-dungeon tables, the guardian ladder's
determinism, the buff cycle order, the reset rule, the tick-off-the-lowest-unticked-floor rule, the
"no unticked floor, no buff" rule, the theme bonus paid once, the selection gates, the resource mask,
and ten distinct out-of-range snapshot corruptions.

`Native950CombatSecondPassTest`'s `challengeRewardsAreCapturedAtEntryAndBounded` asserted the old
`450 + (level−20) x 10` ladder, which the wiki says never existed. It was rewritten (not deleted) as
`floorRewardsAreCapturedAtEntryAndFollowTheWikiFormula`; its sibling nine-objective ledger test is
unchanged.

---

## 6. Remaining gaps and every local approximation, stated plainly

### 6.1 Approximations in what was built

1. **The guardian-per-floor ladder is invented in shape, not in content.** The wiki publishes no
   floor-to-monster-version table. Ids, names, combat levels and sizes are all the real 950/wiki
   ones; the mapping from floor to version is a linear combat-level cap with a deterministic
   tie-break.
2. **All four monster families are marked as appearing on every floor.** The four reserved chambers
   are frozen rooms, and the Abandoned/Furnished/Occult/Warped families that exist in the cache
   (Hobgoblin `10236..`, Dungeon spider `10496..`, Forgotten warrior `10246..`, Hill giant
   `10706..`) have no authored melee combat rows in either data tree — a probe admits 7 of 44. The
   `themes` column and the `onTheme` filter are implemented and ready for them.
3. **Bonus rooms always contribute 0 %.** The bounded chamber has no optional sub-areas, so
   `bonusRoomsTotal` is 0. This is the **bottom** of the published 0..+60/110/360 % range, which the
   Winterface page itself treats as a legitimate outcome ("if the players instead choose to ... stop
   opening rooms once the boss is found"), so the approximation can only **under**-pay relative to a
   full retail clear — never inflate it. The full ramp is implemented and unit-tested, and
   `bonusPercent` is exercised with non-zero room counts, so it is live code waiting for a room
   graph, not dead code.
4. **Mobs killed always reaches the maximum on a completed floor.** This is forced by the design
   rather than assumed: the chamber spawns exactly the run's objectives and nothing else, the floor
   cannot be completed without killing all of them, and the wiki's rule is that the maximum is
   reached at *80 % of the total monsters that have been spawned* (its own parenthetical, "unopened
   rooms don't count", is exactly the case here — there are no unopened rooms). Killing 100 % of
   100 % of the spawned mobs therefore clears the 80 % knee in retail too, so this is a consequence
   of the bounded chamber, not an inflated reward. An abandoned or partly-cleared run pays nothing
   at all (no completion), and `finalXp()` still computes the ramp from the live kill count, so the
   −10 % floor and the interpolation are reachable code. The one genuinely local piece is that the
   wiki publishes only the two endpoints and the 80 % knee, so the shape between them is taken to be
   **linear**; the endpoints themselves are the wiki's.
5. **Only one of the five floor buffs has an effect.** Death Penalty Reduction, Extra Resource
   Chance, Skilling XP Boost and Damage Reduction are tracked and displayed but change nothing,
   because there is no in-dungeon skilling, no resource nodes, and the shared combat service owns
   damage and death cost.
6. **Resource dungeons pay their discovery experience but do not move the player.** The interiors are
   ordinary static map areas with no verified arrival tile: the probe found no second "inside"
   placement for 15 of the 19 entrances, and the four ids that do appear twice have their second
   placement in unrelated instance-template areas. Travelling into them is left out rather than
   guessed at.
7. **The three style affinities on the 37 `npcstats.json` rows are a local choice** (60/50/70); the
   wiki infoboxes publish only `aff_weakness` (90, unchanged). Lifepoints, max hit, attack, defence
   and attack speed are all the wiki's published values.
8. **The wiki's "maximum total modifier 1010 %" figure does reconcile** with its own current
   per-modifier table, for the case the sentence actually describes — a *matched non-solo* large,
   high-complexity floor with every optional room opened and every optional enemy killed:
   `100 (base) + 500 (size) + 360 (rooms) + 30 (mobs) + 20 (0 non-solo difficulty) = 1010 %`. It
   excludes the Floor XP Boost, which is a floor buff rather than a property of the floor, and it
   does not use the solo difficulty column, so it is not a cap on a solo run: a solo large floor
   reaches `100 + 500 + 360 + 30 + 300 = 1290 %` before the boost. The implementation follows the
   per-modifier table and asserts no total cap, which is consistent with the 1010 % sentence rather
   than in conflict with it. (An earlier draft of this report claimed the figure could not be
   reconciled; that was wrong.)
9. **Revision caveat, repeated from the audit.** The 950 cache is a 2024 snapshot and still carries
   the pre-remaster Prestige strings in enum `17580`; the wiki documents the May–June 2026
   "Dungeoneering Remastered" rebalance. The cache stores only display strings, not formulas, so the
   wiki governs every number here. There is no complexity table anywhere in the cache's 8 677 enums,
   so the Low/High split is wiki-sourced outright.

### 6.2 Audit items not implemented

| Audit item | Why |
|---|---|
| B10 bonus rooms as real optional areas | Needs the room graph, which needs dynamic regions (audit C1) |
| B13–B18 in-dungeon Woodcutting / Mining / Fishing / Cooking / Firemaking / Smithing | Not started this pass. The identities are all confirmed present (trees `49705..49763`, rocks `49766..49824`, branches `17682..17700`, ores `17630..17648`, bars `17650..17668`, fish `17797..17815`/`18159..18177`, fishing spot NPC `2859`), and the anvils `50195..50197` and furnace `50191` are physically placed in all four chambers, so this is the largest remaining tractable item. It needs a Daemonheim-owned resource module (the surface `Native950Woodcutting` matches option "Chop down", Daemonheim trees use "Chop") plus node spawning into the 155 free tiles per chamber. |
| B22 binds, B23 Smuggler shop, B24 Dungeoneering capes, B26 journals/outfit, B27 gatestones | Low priority; B22/B23/B26 need the undecodable interfaces 116/91/938 |
| A14 tutor "Open journal" / "Set outfit appearance", A15 ring "Passive effects" | Unbound interfaces 938 and 993 (audit C2d, C2k). The options are decoded and recorded; they are deliberately not wired to anything else |
| The rest of the Daemonheim Rewards catalogue | Only the XP-for-tokens exchange is bound; there is no shop interface anywhere in `ui-bindings-950.json` |
| C1 porting the 910 procedural `DungeonManager` | Confirmed not feasible: `sendDynamicMapRegion` is a `strict()` refusal, `REBUILD_REGION` is unimplemented and unverified, and 0 of 13 legacy Dungeoneering interfaces decode. Full evidence in `reports/dungeoneering-audit.md` §5. Nothing this pass changed that verdict. |

---

## 7. Files

New:

```
game/com/rs/game/player/client/Native950DungeoneeringRewards.java
game/com/rs/game/player/client/Native950DungeoneeringData.java
game/com/rs/game/player/client/Native950DungeoneeringProgress.java
resources/native950/dungeoneering-fourthpass-950.properties     (58 SHA-256 pins)
resources/native950/dungeoneering-floors-950.tsv                (60 rows)
resources/native950/dungeoneering-monsters-950.tsv              (37 rows)
resources/native950/dungeoneering-resource-dungeons-950.tsv     (19 rows)
tests/modern947/Native950DungeoneeringFourthPassTest.java       (19 checks)
tools/Native950DungeoneeringResourceProbe.java
tools/Native950DungeoneeringPinProbe.java
tools/Native950DungeoneeringCombatProbe.java
reports/dungeoneering-probe-resource.txt
reports/dungeoneering-probe-pins.txt
reports/dungeoneering-probe-combat.txt
reports/dungeoneering.md
```

Changed (skill-owned):

```
game/com/rs/game/player/client/Native950Dungeoneering.java
game/com/rs/game/player/client/Native950DungeoneeringDialogue.java
game/com/rs/game/player/client/Native950DungeoneeringAssets.java      (+1 line)
game/com/rs/game/player/client/Native950DungeoneeringAcceptance.java
game/com/rs/game/player/client/Native950DungeoneeringRoutingAcceptance.java
notes/Native950Dungeoneering.md
reports/dungeoneering-audit.md
```

Changed (shared — every edit is additive and local):

```
game/com/rs/game/player/client/Native950SkillProgress.java     one field, one constructor overload,
                                                               one accessor, version 4 -> 5, and one
                                                               delimited block at the end of
                                                               encode()/decode()
game/com/rs/game/player/client/Native950DevelopmentCommands.java   one case line, one help string
tests/modern947/Native950CombatSecondPassTest.java             one stale test rewritten
tests/modern947/Native950SkillProgressTest.java                one line: the corruption offset is
                                                               now counted forwards from the header
                                                               instead of backwards from the end,
                                                               so no appended schema block moves it
data/npcs/combatDefs.json                                      29 Daemonheim rows added, 8 corrected
data/npcs/npcstats.json                                        37 Daemonheim rows corrected
```

`Native950Interactions.java` was **not** touched: the resource dungeons ride the single existing
`Native950Dungeoneering.handlesObject` hook.

---

## 8. Adversarial verify pass (branch `skill/dungeoneering`, after `c2a6dab`)

Every wiki page in §1.1 was re-fetched independently and diffed against the cached copies under
`temp/skills4/wiki/dungeoneering/` — all byte-identical, so no cited page had been altered. The
shared NPC data files were diffed structurally (parsed, not textually) against the baseline. The
world-map resource probe was re-run from scratch. Findings:

| # | Finding | Severity | Resolution |
|---|---|---|---|
| 1 | `modern947.Native950SkillProgressTest` failed: the version-5 block moved the byte offset its corruption check counts backwards from the end of the blob. The report claimed it "still passes unchanged". | breaks a shared test | Fixed — offset now counted forwards from the header (§3). 11/11 pass. |
| 2 | Occult and Warped theme milestones paid 0 tokens; the *Dungeoneering floors* **Milestones** table publishes 75 000 (floor 47) and 90 000 (floor 60). | wrong reward | Fixed in `dungeoneering-floors-950.tsv`; asserted in the acceptance program and two unit tests. |
| 3 | Complexity and deaths were applied as two independent multiplicative factors; *Dungeoneering#Ending a dungeon* publishes `Penalty percentage = Complexity + Deaths` as one summed factor. Diverges only for Low complexity **and** deaths (0.25 x 0.76 = 19 % vs the published 1 %). | wrong formula | Fixed — `penaltyPercent`/`penaltyFactor` added, `finalXp` uses them, asserted in both suites. |
| 4 | *Dungeoneering#Dungeon size*: "the medium or large size can only be selected with high complexity" was not enforced. | missing wiki gate | Fixed in `start()`, surfaced in the size dialogue, asserted in the acceptance program. |
| 5 | `Native950DungeoneeringProgress.restore` silently masked bits 30+ of the two floor-tick words instead of rejecting them. | bounded-state hole | Fixed — both words are now explicitly range-checked. |
| 6 | The report said the level curve was checked against "16 published rows"; the page publishes **120**. | understated | All 120 re-derived: `ceil(60*e^(0.05*level))` matches 120/120. The acceptance program now asserts 21 sampled rows. |
| 7 | The report said `maxHit` was "not published" and "derived as `hitpoints / 25`". The infoboxes publish `max_meleeN`, the rows carry those published values, and the Ice giant family is `/20`, not `/25`. | report wrong, data right | Report corrected (§4). Data unchanged — all 37 rows verified field by field. |
| 8 | The report said the wiki's 1010 % maximum-total-modifier figure "does not reconcile". It reconciles exactly for the matched non-solo case it describes. | report wrong | Report corrected (§6.1 item 8). |
| 9 | The three style affinities on the 37 `npcstats.json` rows are not wiki-published, but §4 claimed "every value is on the wiki". | unstated approximation | Report corrected; the approximation is now stated (§4, §6.1 item 7). |

Checks that found nothing wrong, recorded for the record:

* **Shared data files.** Parsing both JSON files and comparing entry by entry: `combatDefs.json` has
  29 additions and 8 corrections, `npcstats.json` 37 corrections, **all** inside the Daemonheim id
  set `10157-10167 / 10225-10235 / 10480-10486 / 10762-10769`; no row removed; every non-Daemonheim
  entry byte-identical and in the same order (2 638 and 6 805 entries respectively); the pre-existing
  duplicate-id sets in both baselines are unchanged; new rows are appended after the last baseline
  row rather than interleaved. Nothing another branch reads was disturbed.
* **All 37 monster rows** re-derived against the four wiki infoboxes: lifepoints, max melee hit,
  attack level, defence level and attack speed, 37/37 exact on every field.
* **Resource dungeons.** The 19 rows' levels and one-time XP match the wiki table row for row, and
  they sum to exactly **282 600**. The 22-row wiki table's three XP-less rows (Flesh-hatcher
  Mhekarnahz, Braindeath Island, Dragontooth Island) are correctly the three omitted. Re-running the
  world-map probe reproduced 32 768 squares scanned / 5 173 with locations / 29 placements exactly;
  every TSV tile is one of those 29 real placements, and the coordinates sit within 1-2 tiles of the
  wiki map pins (the Edgeville hill-giant pin is 11 tiles away because that infobox marks a radius-5
  *area*, not the entrance object; id `52853` has exactly one placement in the world and it is inside
  that dungeon's map square, so the assignment is forced).
* **Schema 5.** Versions 1-4 still decode (the migration tests pass); an out-of-range field raises
  `IOException` from `decode()` and `IllegalArgumentException` from `restore()`, never a clamp; the
  block is the last thing `encode()` writes, is comment-delimited at both ends, and is 2 + 40 bytes.
  `Native950SaveStoreTest` (29 checks) and `Native950InventionRoutingAcceptance` — the only other
  acceptance program touching `Native950SkillProgress` — both still pass.
* **Cache ids.** All 58 pinned ids resolve in `dumps/npcs.txt` and `dumps/objects.txt` under the
  names the code assumes (0 missing), as do ring `15707`, tutor `9712`, entrance `48496` and exit
  `51156`.
* **Prestige.** `Dungeoneering/Prestige` carries `{{Deleted content}}` and *Dungeoneering Remastered*
  documents the replacement, including the exact five-buff cycle order and the "the 5th floor
  completed will get the large floor XP boost" example that the implementation reproduces. Deleting
  prestige is retail-accurate, not a convenience.
* **Merge surface.** `check-eol.sh dungeoneering` → `0 rewritten file(s) found` both before and after
  the verify-pass commits. `Native950Interactions.java` and every other skill's files and pin files
  are untouched.
