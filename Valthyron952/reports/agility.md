# Agility - fourth skill pass (revision 950)

Branch `skill/agility`, baseline `c1c2df5`. The audit that this implementation follows is
`reports/agility-audit.md`; its probe output is under `reports/agility-audit-probes/`. Every path below is
project-relative to the worktree.

At the baseline the 950 client could reach three Agility courses (basic Gnome Stronghold, basic Barbarian
Outpost, basic Wilderness) whose per-obstacle experience was invented (`17 + level`, `80`, `220`), whose lap
bonuses were wrong, which could never fail, and whose run energy used two pre-port constants. This pass
replaced every one of those numbers with the RS3 wiki value, added six more courses and a shortcut table,
built a failure engine and rewrote the run-energy rates.

## 1. Sources

RS3 wiki pages relied on (raw wikitext cached under `temp/skills4/wiki/agility/`, fetched 2026-09-13/14):

Agility; Agility/Level up table; Agility training; Agility course; Gnome Stronghold Agility Course
(+ /Obstacles); Advanced Gnome Stronghold Agility Course; Barbarian Outpost Agility Course (+ /Basic,
/Advanced); Wilderness Agility Course (+ /Obstacles); Burthorpe Agility Course (+ /Obstacles); Hefin
Agility Course (+ /Obstacles); Anachronia Agility Course (+ the seven section subpages); Het's Oasis
Agility Course (+ /Obstacles); Ape Atoll Agility Course (+ /Obstacles); Penguin Agility Course; Agility
Pyramid; Brimhaven Agility Arena; Dorgesh-Kaan Agility Course; Bandos's Throne Room Agility Course;
Shortcuts; Energy; Module:Skilling success chart; Brawling gloves (Agility); Agile legs; Agile top;
Nimble outfit; Perfect juju agility potion; Surefooted aura; Silverhawk boots; Serenity posts;
2026 early-game rebalance; 2026 mid-game rebalance.

Cache evidence comes from the paired read-only 950 cache through probes kept under `tools/agility/`:

| Probe | What it produces |
|---|---|
| `AgilityScenery950Probe.java` | every scenery object with an Agility-like option inside each course area, with size/clip/rotation and varbit children |
| `AgilityShortcut950Probe.java` | shortcut scenery across the world |
| `AgilityAnimation950Probe.java` | existence and duration of every sequence/BAS/NPC/item the tables use |
| `AgilityRoute950Probe.java` | per-obstacle footprint, an 11x11 walkability map and a suggested pair of end tiles (modes `CHAINS`, `ANACHRONIA`, `SHORTCUTS`) |
| `AgilityMap950Probe.java` | (new this pass) walkability map, wall/corner flags, reachability flood fill and object list for an arbitrary rectangle - this is what resolved the Burthorpe, Het's Oasis and advanced-course routes |
| `AgilityShortcutRoute950Probe.java` | (new this pass) shortcut endpoint finder: accepts a pair of tiles only when both are walkable **and** a 22-tile flood fill using the route finder's own `World.checkWalkStep` cannot walk between them |
| `AgilityPin950Probe.java` | regenerates `resources/native950/agility-fourthpass-950.properties` (SHA-256 of every raw definition) |

## 2. What changed

### 2.1 Corrected experience, levels and mechanics on the three live courses

| Obstacle | Was | Now | Wiki page |
|---|---|---|---|
| Gnome log balance / both nets / balancing rope | 17 + level | 10 each | Gnome Stronghold Agility Course/Obstacles |
| Gnome tree branch up / down | 12 + level | 7.5 each | same |
| Gnome obstacle pipe + lap bonus | 12 + 90 | 10 + 65 (130 per lap) | same |
| Gnome reverse rope / reverse pipe | 12 / 12 | 0, and the lap is dropped | Gnome Stronghold Agility Course |
| Barbarian rope swing / log / net / ledge / two walls | 80 each | 40 / 30 / 15 / 40 / 22.5 / 22.5 | Barbarian Outpost Agility Course/Basic |
| Barbarian lap bonus | 300 | 180 (350 per lap) | same |
| Barbarian entry pipe | 0 | 10 | Barbarian Outpost Agility Course |
| Wilderness gate | 0 | 15 | Wilderness Agility Course |
| Wilderness obstacle pipe | 220 at level 52 | 12.5 at level 49 | Wilderness Agility Course/Obstacles |
| Wilderness rope / stones / log | 220 each | 20 each | same |
| Wilderness cliff lap bonus | 2000 | 498.9 (571.4 per lap) | same |
| Wilderness experience modifier | x1.03 for item 13849 in the Wilderness | removed; replaced by +5% on the lap bonus for Wilderness sword 2/3/4 (items 37905/37906/37907) equipped or carried, giving 523.8 / 596.3 per lap | Wilderness Agility Course; Brawling gloves (Agility) |

The three courses' rows moved out of Java and into `resources/native950/agility-courses-950.tsv`, read by
`Native950AgilityCourses`. Columns: course, stage, id, x, y, plane, type, rotation, option, level,
boostable, xp, entry x/y/plane, end x/y/plane, movement, render, animation, duration, failure mode, hop
path, and (added for Het's Oasis) the varbit child id.

### 2.2 New courses

| Course | Level | Per lap | Rows | Wiki |
|---|---|---|---|---|
| Burthorpe | 1 | 7 x 9.2 + 74.8 = **139.2** | `agility-courses-950.tsv` course 3 | Burthorpe Agility Course/Obstacles |
| Advanced Gnome Stronghold | 85 | 4 x 220 + 893 = **1,773** (1,800.5 with the three shared basic obstacles) | course 4 | Advanced Gnome Stronghold Agility Course |
| Advanced Barbarian Outpost | 90 | 5 x 150 + 152 + 1,028 = **1,930** (2,000 with the shared rope swing and log) | course 5 | Barbarian Outpost Agility Course/Advanced |
| Hefin | 77, not boostable | 5 x 80 + 720 = **1,120** at 77, scaling in five-level bands to 5 x 133.33 + 1,200 at 97 | course 6 | Hefin Agility Course |
| Anachronia | 30 / 50 / 70 / 85 | 52 x 22 + 5,120 section bonuses + 21,736 island bonus = **28,000** | `agility-anachronia-950.tsv` (104 rows, both directions) | Anachronia Agility Course |
| Het's Oasis | 65 | 1,015 + 1,030 = **2,045** | `agility-hets-950.tsv` | Het's Oasis Agility Course/Obstacles |
| Agility shortcuts | 5 - 80 | per crossing | `agility-shortcuts-950.tsv` (46 directions over 23 objects) | Shortcuts |

Cache evidence per course (object id @ x,y,plane type/rotation, all re-found by probe and SHA-256 pinned):

- **Burthorpe** - Log beam 66894 @ 2917,3578,0 10/2 5x1; Wall 66912 @ 2913,3578,0 10/0; Balancing ledge
  66909 @ 2910,3572,1 **and** 2910,3574,1 22/2 (two placements, one obstacle); Obstacle low wall 66902 @
  2911,3570,1 10/0 3x1; Rope swing 66904 @ 2912,3573,1 10/2; Monkey bars 66897 @ 2914,3575,1 and
  2920,3575,1 10/1; Ledge 66910 @ 2921,3575,1 10/1.
  The route was resolved with `AgilityMap950Probe`: the upper floor is a set of pockets separated by walls
  (`WALLOBJ_EAST` on 2910 / `WALLOBJ_WEST` on 2911 for y3570..3576), so the balancing ledge lands at
  2910,3571 and the low wall is climbed **south to north** (2911,3569 -> 2911,3571) into the pocket the rope
  swing leaves from. The earlier draft had the low wall the wrong way round and no row for the northern
  ledge placement; both are fixed.
- **Advanced Gnome** - Tree 69506 @ 2472,3419,2 10/0; Signpost 69514 @ 2478,3417,3 0/1 (run 2477,3418,3 ->
  2484,3418,3); Pole 43529 @ 2483..2488,3425,3 10/0 (three swing positions y3425 -> y3429 -> y3432 at the
  entered x); Barrier 69389 @ 2485,3433,3 0/1 (jump down to 2485,3436,0).
- **Advanced Barbarian** - Wall 43533 @ 2538,3541,0 10/2; Wall 43597 @ 2537,3546,2 0/0; Spring device
  43587 @ 2532,3544,3 10/2; Balance beam 43527 @ 2534,3553,3 10/0 (BAS 330); Gap 43531 @ 2537,3553,3 10/1;
  Roof 43532 @ 2540,3553,2 10/3.
- **Hefin** - Walkway 94050 @ 2176,3403,1; Cliff 94051 @ 2179,3420,1; Cathedral 94055 @ 2170,3438,1; Roof
  94056 @ 2178,3447,2; Zip line 94057 @ 2188,3442,2, all 10/0, sequences 24587/25011/25014/25015/25016.
- **Anachronia** - the 52 obstacles 113687..113738 listed in the audit's section 5.6. Section membership
  follows the id order and is asserted against the wiki's own table: G 113687-113694 (8, level 30, bonus
  168), F 113695-113700 (6, 50, 518), E 113701-113708 (8, 70, 1124), D 113709-113716 (8, 85, 1500),
  C 113717-113724 (8, 70, 1124), B 113725-113732 (8, 50, 518), A 113733-113738 (6, 30, 168). Obstacle
  113734 "Cave entrance" has two placements (5481,2456 and 5431,2418) and is one tunnel; its two end tiles
  (5482,2456 and 5431,2417) were probed by hand.
- **Het's Oasis** - Fallen palm trees 122444 (child of 122443 @ 3339,3242,0), 122450 @ 3364,3241,0 and
  122451 @ 3364,3237,0 (the 0-experience statue-of-Het palm, two placements of one crossing), 122458 @
  3391,3239,0, 122462 @ 3369,3223,0; Rope ladder 122453 (child of 122452 @ 3367,3236,0); Gap 122454 @
  3368,3236,**1**; Stone pillar 122456 @ 3376,3236,**1**; Rock wall 122457 @ 3385,3242,0; Small gap 122460
  (child of 122459 @ 3390,3226,0); Medium gap 122461 @ 3381,3223,0; Collapsed walls 122464 (child of
  122463 @ 3349,3223,0); Large rocks 122465 @ 3329,3223,0; Ledge 122466 @ 3329,3226,0; Gap 122467 @
  3327,3232,0; Ledge 122468 @ 3329,3240,0; Large rock 122469 @ 3330,3242,0.

### 2.3 Failure engine

`Native950AgilityFailure` (pure, unit-tested) holds the mathematics and `Native950AgilityCourses.fails` /
`hurt` apply it inside `CourseAction.start` / `processWithDelay`:

- `chartSuccess(level, low, high)` is Module:Skilling success chart,
  `(floor(low*(99-level)/98) + floor(high*(level-1)/98)) / 255`. The only ordinary Agility course whose
  low/high pair the wiki publishes is Anachronia (200/240, minimum level 30), and that is where it is used.
- `rampSuccess(level, required, noFail)` is the local approximation used where the wiki gives only a
  "cannot fail from level N" threshold: a linear ramp from 75% at the course's own level requirement to
  certainty at the published no-fail level (Barbarian 93, Wilderness 99, Burthorpe 10, advanced Gnome 89,
  advanced Barbarian 93, Het's Oasis 94).
- Failure modes and what they do: `RETRY_PIT` (damage `floor(lp/7.75)+8`, skulled `floor(lp*0.15)+10`, the
  obstacle is not traversed and the lap position is kept for the retry), `RETRY_STONES`
  (`floor(lp/5.8125)+8`, skulled `floor(lp*0.2)+10`), `RETRY_SAFE` (no damage - Burthorpe log beam and low
  wall, which the wiki says take no damage), `PASS_PERCENT5` (Anachronia: 5% of current life points, the
  obstacle is still traversed for full experience), `PASS_NOLAP` (advanced Gnome signpost: traversed but
  the lap earns no bonus), `PASS_ONE_XP` (Het's Oasis: traversed for 1 experience plus one stack).
- Failure preventers: the Agility cape/master cape (items 9771/9772/10648, worn or carried) removes every
  failure, per the cape's perk.
- Damage never takes a player below one life point; it is applied with the `Native950Thieving` pattern
  (`setHitpoints`, `getNextHits().add`, `addHitBars`, `refreshHitPoints`).
- `Native950AgilityCourses.rolls` is the single roll source, so the acceptance program can pin a lap
  deterministically.

### 2.4 Anachronia section and island bookkeeping

`Native950AgilityAnachronia` keeps, per player and per session, a bitmask of the obstacles traversed inside
each unfinished section plus a bitmask of the sections finished since the last island lap. Finishing a
section in **either** direction pays its bonus and clears that section's bits; finishing all seven pays
21,736, records a lap and clears the record. Repeating an obstacle is idempotent, which is what the wiki
describes ("Accidentally repeating an obstacle will not reset the progress"). Every obstacle has one row per
direction, so `select()` picks the direction by the end the player is standing at.

### 2.5 Het's Oasis fallen masonry

Four of the sixteen obstacles are varbit children the map does not hold directly: 122443/122452/122459/122463
transform through varbits 50890/50891/50892/50893 into `Fallen masonry` (state 0) or the usable obstacle
(state 1). Three small changes make them work:

1. `Native950AgilityCourses.publishVariables` sends the four varbits as 1 for native players; it is called
   once from `Native950Interactions.bootstrap` and does nothing if a varbit is not pinned.
2. The TSV row carries the child id, and `handles()` matches the row's option against the **child's**
   definition rather than the parent's (the parent's first option is "Interact").
3. `Native950Interactions.findObject` accepts a click that names the child id
   (`|| Native950Agility.matches(object, id)`), so the object resolves whichever id the client sends.

The wiki allows clearing the masonry before Eye of Het I (10 Mining experience each), so publishing the
cleared state is a quest-free equivalent, recorded as an approximation below.

### 2.6 Agility shortcuts

`resources/native950/agility-shortcuts-950.tsv` holds 46 directions over 23 distinct shortcut objects, all
at course id 9 with stage -1 (a shortcut pays its own experience and never touches a lap). Level and
experience are the "Shortcuts" table's values; several of them differ from the numbers the audit recorded
and the wiki table won:

| Level | Shortcut | Objects | XP |
|---|---|---|---|
| 5 | Falador crumbling wall | 11844 @ 2935,3355,0 | 0.5 |
| 10 | Moss Giant Island rope swings | 2322 @ 2705,3209,0; 2323 @ 2703,3205,0 | 3 |
| 13 | Varrock south fence | 9300 @ 3230,3331,0 | 0 |
| 16 | Yanille underwall tunnel | 9301 @ 2575,3108,0; 9302 @ 2575,3111,0 | 0 |
| 20 | Coal truck log balance | 2296 @ 2599,3477,0 and 2602,3477,0 | 8.5 |
| 26 | Falador south wall crawl | 9309 @ 2948,3310,0; 9310 @ 2948,3312,0 | 0 |
| 30 | South-east Karamja stepping stones | 2333 @ 2925,2950,0; 2335 @ 2925,2948,0 | 0 |
| 33 | Ardougne log balance | 35997/35998/35999 @ 2599..2601,3336,0 | 4 |
| 34 | Brimhaven Dungeon pipe contortion | 77424 @ 2698,9498,0 | 10 |
| 19 | Tree Gnome Stronghold rocks | 91251 @ 2458,3516,0; 91250 @ 2458,3513,0 | 0 |
| 38 | Al Kharid mining pit rocks | 76210 @ 3294,3308,0 | 0 |
| 48 | Log balance to the Fremennik Province | 9323 @ 2722,3594,0 | 0 |
| 61 | Fremennik Slayer Dungeon chasm | 44339 @ 2769,10002,0 | 0 |
| 70 | Taverley Dungeon pipe | 9293 @ 2887,9799,0 and 2891,9799,0 | 10 |
| 71 | Slayer Tower plank | 82605 @ 3416,3546,2 and 3416,3549,2 | 0 |
| 80 | Taverley Dungeon strange floor | 9294 @ 2879,9813,0 | 12.5 |

The level of the two Tree Gnome Stronghold rocks (91250/91251) was corrected from 37 to **19** during
verification: `Rocks (Tree Gnome Stronghold)` is a level-19 shortcut, and the level-37 row in the wiki's
shortcut table is a different object ("Tree (Tree Gnome Stronghold)", the Grand Tree tree shortcut),
which this table does not implement.

Every crossing was chosen by `AgilityShortcutRoute950Probe`, which only accepts a pair of tiles that the
route finder cannot walk between **inside the probe's 22-tile flood fill** - that is what makes the axis
of a 1x1 wall, fence or tunnel unambiguous rather than guessed. Verified independently with a 40-tile
fill: four of the twenty-three objects do have an ordinary walking route between their two endpoints, but
a long one, so the crossing is a genuine time-saver rather than the only way across (detour in walking
steps, for a crossing of 2-7 tiles): Varrock south fence 9300 **70**, Ardougne log balance 35997/35998/35999
**116**, Al Kharid mining pit rocks 76210 **72**, Fremennik Slayer Dungeon chasm 44339 **151**. The other
nineteen objects have no walking route at all within 80 tiles. No row's endpoints were found to be on the
same side of its obstacle.

### 2.7 Run energy

`Native950RunEnergy` replaces the two constants in `Player` with the published endpoints of the wiki
"Energy" page (two one-line edits, no other change to `Player`):

- Drain: 100% of energy lasts 86 s at level 1 and 120 s at level 99 (linear between), divided by the page's
  weight efficiency `0.92^(W/10)`; weight is clamped to 0..64 kg.
- Recovery: 75 s to refill at level 1 and 55 s at 99 while walking or standing, 35 s -> 15 s resting and
  25 s -> 15 s listening to a musician; weight has no effect ("Weight does not have any impact on energy
  recovery").
- Run re-enables automatically for native players on the tick energy climbs back to exactly 40%. The page
  reads "When the energy reaches 0%, running will be disabled automatically ... it will automatically
  re-enable when the player has at least 40% run energy", so the re-enable belongs to the automatic
  disable that `Entity.processMovement` already performs at 0 energy. Testing for `== 40` rather than
  `>= 40`, and skipping the check while the player is locked, keeps it from overriding a player who chose
  to walk at a higher energy and from flipping the run flag in the middle of a locked Agility obstacle.

The old rates gave roughly 200 s of running regardless of Agility and 220 s -> 81 s of recovery; both are
gone.

### 2.8 Routing and player-facing routes

No new router was added. `Native950Interactions` gained exactly two lines: the child-id clause in
`findObject` and the `Native950Agility.publishCourseVariables(player)` call at the end of `bootstrap`.
Every new obstacle enters through the existing `skillOption` -> `Native950Agility.handles` ->
`processSkillApproach` -> `Native950Agility.start` path, with `Native950Agility.approach` supplying the
exact entrance tile as a `FixedTileStrategy`.

`Native950DevelopmentCommands` gained five teleports (one added line each):
`;;nxt burthorpe` 2922,3578,0 | `;;nxt gnomeadvanced` 2472,3420,2 | `;;nxt hefin` 2176,3402,1 |
`;;nxt anachronia` 5428,2386,0 | `;;nxt hets` 3338,3242,0, plus the existing `agility`, `barbarian` and
`wilderness`. The help line lists them.

### 2.9 Cache pins

`resources/native950/agility-fourthpass-950.properties` (regenerated by `tools/agility/AgilityPin950Probe.java`)
holds 215 pins: 139 objects, 44 sequences, 7 body-animation sets, 18 items, 3 NPCs and 4 varbits, each the
SHA-256 of the raw definition bytes (object index 16 shift 8, item 19/8, npc 18/7, sequence 20/7, bas index 2
file 32, varbit index 2 file 69 - the shifts used by the existing `Native950FarmingConstructionAssets`
reader). `Native950AgilityAssets.verify()` checks every one of them and is called from
`Native950Agility.verifyCacheBindings()`, which `com/rs/tools/modern/Native950CachePreflight` already
invokes, so the preflight covers the new file without an edit. The older
`resources/native950/agility-assets-950.properties` (13 sequences, 3 BAS, 24 objects) is unchanged.

## 3. Persistence

`Native950SkillProgress` gained a version-5 block appended at the very END of `encode()`, with versions 1-4
still decoding (all new fields zero):

```
int   blockLength      bytes that follow, <= 64, for forward skipping
short lap counter x N  N = blockLength/2, unsigned, clamped to 0..10000
```

The counters are `Native950AgilityProgress`: slot 0 is the basic Gnome Stronghold course and slots 1..8 are
the `Native950AgilityCourses` ids (Barbarian, Wilderness, Burthorpe, advanced Gnome, advanced Barbarian,
Hefin, Anachronia, Het's Oasis), so the block is currently 9 shorts = 18 bytes. The decoder reads
`blockLength/2` shorts, keeps the ones that fit the current slot count and skips any trailing byte, so a
save written with fewer slots (an earlier version-5 file with 7) still loads. `validate()` rejects a wrong
length, a negative value or anything above 10,000 with an `IllegalArgumentException`, and `decode` throws
`IOException` on a block length outside 0..64. `capture`/`restore` were extended with matching calls.

In-progress state stays transient, as on every other course: the ordered lap stage (temporary attribute or
the original 910 `GnomeCourse` / Barbarian / Wilderness attributes), the Anachronia section bitmasks and the
Het's Oasis failure stacks. Nothing writes a real player file.

## 4. Commands and results

```
source <project>/temp/skills4/tools.sh
s4_compile agility                                                          # exit 0, zero errors
s4_run agility com.rs.game.player.client.Native950AgilityFourthPassAcceptance   # exit 0
s4_run agility com.rs.game.player.client.Native950AgilityAcceptance             # exit 0
s4_test agility Native950AgilityCoursesTest Native950AgilityAnachroniaTest \
                Native950AgilityFailureTest Native950RunEnergyTest              # OK (30 tests)
bash <project>/temp/skills4/check-eol.sh agility         # 0 rewritten file(s)
```

`Native950AgilityFourthPassAcceptance` (183 routed encrypted clicks, 3,651 frames) prints:

```
PASS Gnome basic lap 130 base experience
PASS Barbarian 360 and Wilderness 586.4 base experience per routed lap
PASS Burthorpe lap 139.2 base experience and cancellation safety
PASS advanced Gnome lap 1773 base experience (1,800.5 with the three shared basic obstacles)
PASS advanced Barbarian lap 1930 base experience (2,000 with the shared ropeswing and log)
PASS Hefin lap 1120 base experience at level 77 (five of the six retail obstacles)
PASS Anachronia: 104 routed rows, section A 300, forced failure, island lap 28000 base experience
PASS Het's Oasis lap 2045 base experience, masonry children and the 1%-per-fail lap bonus
PASS 26 Agility shortcut objects, 46 routed directions, 136.0 base experience
PASS failure engine: damage, no movement, no experience, lap position retained for the retry
PASS run-energy rates and the live Player drain hook
```

Every assertion is made against **base** experience: the fixture measures the account rate once
(`addXp(100)`) and multiplies the wiki value by it, so the numbers stay correct whatever the server rate is.
Each obstacle is entered by an encrypted client click through `Native950Interactions`, walked to its
entrance through the real route finder, and checked for the right render override, the right end tile, the
unlock, the restored run flag and an un-withheld appearance afterwards.

Regression: all 47 pre-existing acceptance programs in `temp/skills4/baseline-acceptance-batch.json` were run
against this branch. Exactly the seven that already fail at the baseline for the toolbelt reason described in
the agent brief still fail (`Native950CraftingRoutingAcceptance`, `Native950FishingCookingAcceptance`,
`Native950MiningAcceptance`, `Native950ProductionAcceptance`, `Native950ProductionSecondPassAcceptance`,
`Native950SkillingAcceptance`, `Native950SmithingAcceptance`); the other 40 pass. Agility owns none of them.

JUnit (`tests/modern947`): `Native950AgilityCoursesTest` (lap ordering, skipped/repeated obstacles,
Wilderness totals and the sword bonus, Burthorpe, the advanced courses, the signpost fail, the Hefin bands,
Het's Oasis and its 1%-per-fail lap bonus, the shortcut table's levels and experience, and a whole-table
sanity pass), `Native950AgilityAnachroniaTest` (section coverage, wiki levels/bonuses, either-direction
section completion, idempotent repeats, the 28,000 island lap, reset, the table's two directions per
obstacle, the 200/240 chart), `Native950AgilityFailureTest` (the chart across all 99 levels, clamping, the
ramp, the damage formulas, mode round-trips) and `Native950RunEnergyTest` (all six published endpoints,
weight efficiency, clamping, the 40% auto-run threshold).

### Independent verification pass

A verify agent re-fetched every wiki page above and re-checked the tables against the read-only cache with
its own probes (kept under `temp/skills4/out/agility-probe-src/`, not committed):

- `VerifyAgilityRows` walks all 210 rows of the four TSVs: every row's object exists in the 950 map at its
  x/y/plane with the recorded type and rotation (0 mismatches), every row's option equals the first option
  of the definition the client shows (the varbit child where there is one, 0 mismatches), every entry and
  end tile is floor-free (0 blocked), and all 133 distinct object ids are SHA-256 pinned and still hash
  correctly (0 unpinned). It also re-ran the shortcut non-connectivity test with a 40-tile fill, which is
  what produced the correction in section 2.6.
- `VerifyVersion5` exercises the version-5 block directly: round trip, a shorter block (7 shorts) and a
  longer one (32 shorts) both load, an odd block length skips its pad byte, block lengths of -1 and 66 and
  a truncated block are rejected with `IOException`, a foreign length-prefixed block appended after the
  Agility block is ignored without corrupting the counters, a version-4 save decodes with all counters
  zero, and an out-of-range counter is clamped to 10,000. All ten checks pass.

Two defects were found and fixed in that pass: the Tree Gnome Stronghold rocks were gated at level 37
instead of 19 (section 2.6), and the 40% auto-run hook in `Player.restoreRunEnergy` used `>= 40` without a
lock check, so it forced run back on for any native player who chose to walk and could flip the run flag
during a locked obstacle (section 2.7).

One repair to an existing assertion: `Native950AgilityAcceptance` asserted that the reverse Gnome pipe pays
12 experience; the wiki lists only the forward direction, so it now asserts 0. Every other assertion in that
program is unchanged and still passes.

## 5. Local approximations (stated plainly)

1. **Failure chances without a published chart.** Only Anachronia (200/240 at level 30) has a wiki success
   chart. For Barbarian, Wilderness, Burthorpe, advanced Gnome, advanced Barbarian and Het's Oasis the wiki
   gives only a "cannot fail from level N" threshold, so `rampSuccess` interpolates linearly from 75% at the
   course level to certainty at that threshold. The threshold, the damage formula and the consequence of a
   failure are all wiki-exact; only the probability curve is invented.
2. **Quest gates are not enforced.** Hefin normally needs Plague's End, Het's Oasis' masonry is cleared
   during Eye of Het I, Burthorpe/Barbarian need no quest. The port gates on Agility level only and
   publishes the Het's Oasis masonry varbits (50890-50893) as cleared for every native player, which the
   wiki allows a player to do before the quest.
3. **Anachronia obstacle animations.** The wiki and the cache give no animation for the 52 island obstacles
   in this revision, so each row traverses with no animation over 2-3 ticks. Everything else about them
   (level, experience, section bonus, island bonus, failure) is wiki-exact.
4. **Anachronia codex pages are not dropped.** The guaranteed 10 pages per island lap and the "1-3
   uncommon" per obstacle are documented but not implemented; item 47925 is pinned for when they are.
5. **Anachronia and Het's Oasis routes are verified obstacle by obstacle, not end to end.** Both endpoints
   of every row are asserted walkable and every obstacle is driven by a real click, but the island is far
   larger than the route finder's window, so the acceptance teleports between obstacles instead of walking
   the whole circuit.
6. **Het's Oasis palm #2 is one obstacle over two objects.** The wiki lists four palms, one of which pays
   nothing; the cache has two placements (122450 @ 3364,3241 and 122451 @ 3364,3237) on the same crossing,
   so both objects carry the same 0-experience lap stage. The same pattern covers the two Burthorpe
   balancing-ledge placements.
7. **Shortcuts never fail.** The wiki says some shortcuts can be failed with a loss of life points but
   publishes no chance or damage for any of the ones implemented, so every shortcut row is `NONE`.
8. ~~**Hefin is five obstacles, not six.**~~ **CLOSED at merge round 2.** The sixth obstacle
   ("Merge with light creature") is implemented, so a Hefin lap now pays the retail 1,200 at level 77
   (six obstacles x 80 plus the 720 lap bonus). **The id prescribed here was wrong:** NPC 2021 is the
   Lumbridge Swamp Caves light creature and carries `[Travel, -, Travel across cavern, Travel into
   cavern, -]`, no "Merge with" option at all. A sweep of every NPC in the 950 file found exactly two
   with a "Merge with" option, **20274** and **20276**, both named "Light creature"; 20274 is placed at
   the lap end (2177,3400,1, a probed free tile beside the fifth obstacle's landing tile) through the
   world's authored-population channel, and the interaction is fenced to that tile so the Hall of
   Memories light creature, which carries the same option, never pays Agility experience.
9. **No experience multipliers.** Brawling gloves (Agility), the nimble outfit, Silverhawk boots, the
   surefooted aura, Voice of Seren, the Roar of Osseous and the Anachronia base-camp Spa are not applied.
   Base experience passed to `Skills.addXp` is always the wiki base value.
10. **A failed `RETRY_PIT`/`RETRY_STONES` obstacle does not move the player.** The wiki sends a failed
   Wilderness ropeswing or log balance (and a failed Barbarian ropeswing) into the pit below, to be left
   by a ladder, and says a failed Barbarian balancing ledge costs the obstacle net as well. The port
   applies the wiki-exact damage and refuses the crossing, leaving the player on the entry tile with the
   lap position intact, because the pit landing tiles were never probed. The experience consequence (no
   lap bonus unless the obstacle is retried and passed) is the same; only the forced relocation is missing.
11. **The Agility cape preventer accepts the cape in the backpack.** Retail requires it worn (or on a
   cape stand). `carries()` accepts equipped or carried, as it does for the Wilderness sword, which the
   wiki does allow for the sword but not for the cape.
12. **Weight is clamped to 0..64 kg in the drain rate.** The wiki "Weight" page puts the drain floor at
   0.7 %/tick (0 kg) and the ceiling at 1.4 %/tick, which `0.92^(W/10)` only reaches at about 83 kg, so a
   player above 64 kg drains slightly slower here (1.19 %/tick) than on retail. The level-1, 0 kg rate is
   0.698 %/tick against the page's 0.7.

## 6. Remaining gaps

High priority, not finished:

- ~~**Hefin light creature** (the sixth obstacle)~~ — **done at merge round 2** (see approximation 8).
  Note that the `npc.2021` entry in `agility-fourthpass-950.properties` is hashed against cache index 20
  (sequences) by this skill's pin loader, which only understands `bas`/`object`, so it never was an NPC
  pin; it is left alone because it is stable and removing it would change no behaviour.

Medium priority, not started:

- **Ape Atoll Agility Course** (level 48, 615 per lap). Scenery is identified and pinned (12568, 12570,
  12575, 12573, 95626, 12578, 12618) but the course needs the ninja greegree (items 4024/4025) enforced as a
  wielded item without the monkey model, and the failure descent tiles probed.
- **Werewolf Agility Course** (level 60, 750 per lap). Needs a ground-item drop of the stick (item 4179), an
  NPC "Give-stick" dialogue with the Agility Trainer (1663/1664) and a ring-of-charos check; none of those
  NPCs is spawned in `data/npcs/spawns.json`.
- **Seven more shortcuts whose crossing the probe could not resolve**: Edgeville Dungeon stepping stones
  (127964/127966, level 15, 20 XP), Grand Exchange underwall tunnel (9311/9312, level 21), Brimhaven Dungeon
  stepping-stone pipe 77423 (level 22, 8.5 XP), Eagles' Peak rocks (19849, level 25, 1 XP), Dwarven mines
  crevice (5906, level 42), God Wars Dungeon boulder (35390, level 60) and the Paterdomus broken Saradomin
  statue (102085, level 65). Each needs a hand-read walkability map like the ones in section 2.2; all the
  object ids are already pinned. The four Trollheim cliffsides (levels 41/43/44/47, 8 XP each) were left out
  because the wiki does not say which of the two objects found (3803, 9305) is which level.
- **Per-course reward claims**: agile legs/top after 250 advanced laps (items 14938/14936 from NPC 162 /
  Gunnjorn 607). The lap counters they need are already saved; Gunnjorn is not spawned.

Low priority, not started: brawling-glove charges, the nimble outfit bonus, the Agility Pyramid (level 30).

Out of reach at this revision (unchanged from the audit's section C): Bandos's Throne Room (quest instance),
Dorgesh-Kaan (quest state, light sources, grapple), the Hefin velocity bar / shortcut spawning / Voice of
Seren, Anachronia lap records and guards, Het's Oasis crocodile shortcuts and the Statue of Het bonus, the
Ape Atoll monkey morph (no server path writes the appearance npc-morph slot), the Penguin course, Werewolf
Skullball, clockwork suits, Brimhaven Arena tickets, the Empty Throne Room and serenity posts, and resting /
musician energy recovery (the rates exist in `Native950RunEnergy` but nothing native drives `isResting`).

Object definitions discard their params (opcode 249), so the cache stores no Agility level or experience for
scenery obstacles: there is no cache-versus-wiki conflict to record for any value in this report, and the
wiki is the sole source for every number above.
