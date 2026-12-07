# SKILLS15 Agility report (agent "agility", branch b/agility, 4-5 Oct 2026)

Branch commits on top of master 58a416f (the coordinator's zone-effects route): 42499b7 probes, 8aa1766 charts / falls / exact
moves / gates / pet / insignia / Burthorpe lines, 19ab4e4 EOL, 97e69e8 Werewolf Skullball, ad4ba9a Hefin systems, 4459d38 new
shortcut rows + incense + pins, f49595b JUnit fixes (resume), 46784bc Barbarian pipe Bar Crawl gate + master-compatible acceptance,
then the gate-triage commit listed in section 10. Audit (work list, corrected 5 Oct): status/agility-audit.md. Log: status/agility.md.

Evidence: RS3 wiki raw text fetched 4-5 Oct 2026 into temp/skills15/wiki (Agility, Agility training, every course and shortcut
obstacle page, Transcripts, Module:Skilling success chart, Skilling pets, Werewolf Skullball, Hefin Agility Course, Window (Hefin
Agility Course), Light creature, Hefin course multiplier, The Voice of the Elders, Barbarian Outpost, Bar Crawl (miniquest), 2026
mid-game rebalance), the wiki NPC map pins (Bucket), and the 2721 cache map read by tools/agility/skills15/{AgFx,AgSlots,AgFind,
AgCross}.java plus temp/skills15/probes/SkillFx.java (frame sounds). Every new id is verified by name in dumps/{items,npcs,
objects}.txt and SHA-256 pinned in resources/native950/agility-fourthpass-950.properties (49 pins appended: items, NPCs 1659/1660/
1662/20274-20277, objects, varbits 25015/25926/25927/25931/25932/25980). Data rows live in resources/native950/agility-skills15-950.tsv
(32 CHART, 13 AMULET, 17 MSG, 4 LAND, 14 PET rows, each with its evidence column) and agility-shortcuts-skills15-950.tsv (31
crossings, same columns as agility-courses-950.tsv).

## 1. Changes (item -> before -> after -> evidence -> test)

| item | before | after | evidence (wiki page/section "quote"; cache ids + grade) | test |
|---|---|---|---|---|
| Obstacle success chance on charted obstacles (Barbarian ropeswing/log/ledge, Wilderness ridge gates/ropeswing/log/stones, Burthorpe log beam/low wall, advanced Gnome signpost, advanced Barbarian balance beam, 6 Ape Atoll obstacles, 14 Agility Pyramid obstacles) | linear ramp "75% at the requirement -> certain at the no-fail level" (APPROX) | the obstacle page's published chart: (floor(low*(99-L)/98)+floor(high*(L-1)/98))/255 clamped 0..1; e.g. Barbarian log 180/260 = 0.812 at 35, Wilderness ridge 60/250 = 0.620 at 52, signpost -1780/496 = 0 below 85, 0.667 at 85, 1 from 89; Burthorpe 153/1263 = 0.6 at 1, certain from 11 | each obstacle page "Success chance" ({{DropLogProject|success=yes|jagex=yes}} low1/high1), Module:Skilling success chart formula; 32 CHART rows cite their page | Skills15Acceptance charts (0.78 roll crosses the log, 0.70 roll falls off the ridge); Native950AgilitySkills15Test.publishedChartsMatchTheModuleFormula |
| Agility Pyramid with a desert amulet 2+ | one chart | the amulet variant: p = r(low,high) + r(bonusLow,bonusHigh) - product (Module bonus_interp) | Agility Pyramid obstacle pages "Success chance" second chart (desert amulet); 13 AMULET rows | Skills15Test everyChartRowIsKeyed; Skills11 pyramid blocks use Native950AgilitySkills15.success |
| Wilderness gates (65365/65367) | unfailable, no ridge | the gate crossing is the ridge: chart 60/250, failure = pit (RETRY_PIT), transcript lines | Gate (Wilderness Agility Course): "the player will automatically try to cross the ridge when opening either gate, which can be failed"; Transcript lines "You go through the gate and try to edge over the ridge..." / "You skilfully balance across the ridge." / "You lose your footing and fall into the wolf pit." | Skills15Acceptance charts |
| Failure consequences | damage only, the player stayed on the entry tile | Wilderness ropeswing/log -> the Wilderness Agility Course Pit (ladder 64696 side 3004,10354 / 2999,10345), Barbarian ropeswing -> spike pit beside the ladder (2549,9951), Barbarian ledge -> ground under the ledge (2534,3548), lap position kept for the retry | course pages "Possible to fail?" columns: "fall into the pit of spikes below the ropeswing ... climb the ladder in the pit", "Players who fail the ropeswing or log balance ... enter the middle or end of the dungeon by falling on spikes", "fall to the ground taking damage; it is necessary to redo the obstacle net"; spikes 2304/2305 found in the map; 4 LAND rows (2 APPROX tiles) | Skills15Acceptance falls |
| Wilderness stepping stones (64699) | could fail on any stone | fail only on the third stone, damage, back to the start of the stones, lap kept | Wilderness Agility Course: "The players can only fail on the third stone" | Skills15Acceptance falls ("The stones failed on the third stone") |
| Obstacle chat messages | none for most obstacles | start/success/fail/level transcript lines (17 MSG rows: ridge, log, ropeswing, stones, Varrock/Falador grapple leaps) | Transcript pages / obstacle pages quoting the chat | Skills15Acceptance charts/falls (saidSince) |
| Rope swings, jumps, wall climb-overs, monkey bars, rock climbs | teleport after the sequence | native exact move (FORCE_MOVEMENT mask) with the sequence: 751 rope (1-tick wait on the rope, 910 timing), 2586 jump, 4853 wall, 16069 monkey bars, 3378 climb; rope scenery also plays LOC_ANIM 497 | sequences 751/2586/4853/16069/3378 CACHE-PROVEN with present frame-sound archives (SkillFx); exact-move pairing and 497 from the 910 handlers - INFERRED (preview: ;;tele 2551 3556 0, Swing-on the Barbarian rope) | Skills15Acceptance presentation (mask carries 751 + FORCE_MOVEMENT, LOC_ANIM 497, arrival through the native schedule) |
| Wilderness stepping stones presentation | one jump in place, then a teleport | six exact hops, 741 on every hop | 741 CACHE-PROVEN (frame sounds present); hop-per-stone INFERRED (910 WildernessCourseAgility) | Skills15Acceptance presentation ("Six stones, each an exact hop with 741") |
| Werewolf trapdoor | refused only while Creature of Fenkenstrain incomplete and no ring | a worn ring of charos is required (and the native quest 26 when enforced) | Werewolf Agility Course: "the player has to wear a ring of charos to be allowed to climb-down the trapdoor" | Skills15Acceptance gates; Skills11Acceptance now equips 4202 (its pinned ring-free entry was inauthentic) |
| Tree (Tree Gnome Stronghold) 68953/68954 | ungated | needs The Grand Tree (56, native) | Shortcuts: "The Grand Tree quest is required." | Skills15 refusal (gates via Native950AgilitySkills11.refusal) |
| Port Phasmatys low wall 91472 | ungated | needs Ghosts Ahoy (53) when native (predicate `questDone`) | Shortcuts: "Requires completion of the Ghosts Ahoy quest." | refusal predicate |
| Ape Atoll course | followers allowed | "You can't take a follower onto this course." (local text) | Ape Atoll Agility Course: "Familiars and pets cannot be used on this course." | refusal predicate |
| Barbarian Outpost entrance pipe 20210 (inward row, 35) | ungated (the outpost gate alone was Native950QBarCrawl's) | refuses until the native Bar Crawl miniquest (279) is complete; 10 XP after | Barbarian Outpost Agility Course: "Access to the course requires the completion of the Bar Crawl (miniquest) and 35 Agility (boostable) to squeeze through the obstacle pipe which gives 10 Agility experience" | Skills15Acceptance gates (refused, then completeQuest(279) -> 10 XP); Native950AgilityAcceptance / FourthPassAcceptance fixtures complete 279 first |
| Dojo Mojo | rolled only for Anachronia sections and Serenity | rolled on every course lap with T = the course's published lap time in ticks (14 PET rows), plus Brimhaven tickets and the Pyramid | Skilling pets: "Agility differs slightly in that the chance is generated upon completing a course lap, and T ... refers to the estimated completion time of each lap" | Skills15Acceptance pet ("A Gnome Stronghold lap rolled Dojo Mojo (pinned roll 0.0)") |
| Collector's insignia on Anachronia | island bonus only | every section bonus x1.10 (charged) / x1.05 (uncharged) | Anachronia Agility Course patch 21 Oct 2019: "The collector's insignia now works with Anachronia agility training, with XP bonuses triggered at the end of each of the seven segments" | Skills15Acceptance insignia (168 -> 184.8); Native950SupportGlovesAcceptance updated (section 9) |
| Burthorpe lap message | "You have completed the Burthorpe Agility course." | "You have completed one lap of the course." / "You have completed 2 (3) laps of the course." for the first three laps, nothing after | Transcript:Burthorpe Agility Course | Skills15Acceptance burthorpe |
| Grapple refusal lines | three local lines | the transcript's two lines | Transcript:Wall (Falador) #Grapple: "You need at least 19 Ranged, 11 Agility and 37 Strength to do that." / "You need a crossbow and a mithril grapple-tipped bolt with a rope equipped to do that." | Skills11 grapple refusal (existing acceptances) |
| Hefin zip line landing | 2176,3400,1 (a guess) | the Hefin Tower top 2187,3415,2 beside the light creature 20274 at the wiki pin 2186,3415 | Light creature: "another can be found on top of the Hefin Tower, which serves as the true end of the course"; NPC pin npcid 20274 x 2186 y 3415 | Skills15Acceptance hefin ("The zip line lands on the Hefin Tower top beside the light creature") |
| Hefin Agility Course systems | none (plain lap) | see section 3 | see section 3 | Skills15Acceptance hefin |
| Werewolf Skullball | not built | see section 2 | see section 2 | Native950AgilitySkullballAcceptance (62 checks) |
| Missing shortcuts | not routed | see section 4 (31 crossings) | see section 4 | Skills15Acceptance shortcuts (31 crossings, 311 XP, level gate); Skills15Test newShortcutRowsCarryTheirWikiValues |
| Toadflax incense | not applied | a failed roll on any failable course/arena hazard/pyramid block is cancelled when Firemaking's predicate says the incense saved it (Barbarian/Wilderness/Burthorpe/Gnome/Ape Atoll/Pyramid/Brimhaven, not the cracked plank) | Agility #Preventing failure: "Toadflax incense sticks have a 12.5% per potency (up to 50% at maximum potency) chance to prevent failure" | Skills15Acceptance incense (hook true: 0.99 roll crosses; hook off: the same roll fails) |

## 2. Werewolf Skullball (new: Native950AgilitySkullball, course id 23)

Wiki "Werewolf Skullball" (+ Transcript:Skullball Boss / Transcript:Skullball Trainer). Level 25 Agility; a worn ring of charos ("the
ring of charos is required to bypass the werewolf guard" - the Boss and Trainers answer "Grrr - you don't belong in here, human!"
without it). The Skullball Boss (NPC 1660) starts a game; the ball (NPC 1659 "Skullball" [Tap, -, Kick, Shoot, Show-Goal]) comes
"out of one of four holes on the wall south of the first goal in a predictable order ... The order is world based": the four 5151
wall decorations of the 2721 map at 3552,9859 / 3554,9860 / 3555,9860 / 3557,9859. "10 skeletal goals that a player must make in
order before being able to make the final goal": the ten 5147/5146/5148 goal triples of the map, each passed in the direction the
floor arrows 5150/5149 point, then the fifth hole 5151 at 3563,9866 northwards. Moves "Tap - 1 square, Kick - 4, Shoot - 9" with
the wiki rebound tables (a blockable object k squares ahead: end floor(r/2)+1 squares from it). XP "1,200 ... under 3 minutes ...
1,000 ... at 3 minutes or above with the timer starting as soon as the first goal is made ... 0 ... if 8 minutes have passed since
the Skullball has spawned". Hint arrow on the ball ("An arrow will point to your ball"), Show-Goal arrow 7 ticks ("4.2 seconds").
Spawns (data/npcs/spawns.json, marked rows): Boss 1660 at 3549,9867 and six Trainers 1662 along the course. Ids CACHE-PROVEN by
name (npcs.txt 1659 Skullball / 1660 Skullball Boss / 1662 Skullball Trainer; objects 5146-5151). Music "Barking Mad" already in
music-ui-950.tsv. Acceptance: real encrypted Tap/Kick/Shoot clicks, 10 goals + the final hole, 1,200 / 1,000 / 0 XP timings, the
expiry, the ring refusal (62 checks).

## 3. Hefin Agility Course systems (new: Native950AgilityHefin)

Wiki "Hefin Agility Course" #Velocity system / #Shortcuts / #Rewards, "Window (Hefin Agility Course)", "Light creature", "Hefin
course multiplier", "The Voice of the Elders".
- Velocity HUD: cache interface 1550 (components 3/4 time via CS 10921 from client var 7416; 7-13 velocity bar CS 5905 from varbit
  25931; 14/16 [Select] toggle, tooltip CS 5906 from varbit 25980; CS 10753 "Checkpoint: x/6" and "Completed laps: n"/"200+" from
  varbits 25926/25932/25015) - all CACHE-PROVEN by cs2scan; mounted on the HUD Overlays slot 1477:639 (wrapper 637, enum 7716 key
  1005 -> struct 21302, the slot the Serenity HUD 1551 uses) - slot INFERRED. Preview: ;;tele 2176 3402 1, level 77, Jump across.
- Velocity: "a velocity bar will slowly fill after every obstacle traversed. When the bar is filled, the next obstacle will be
  traversed automatically ... draining the entire bar"; toggle "Players can freely toggle it on or off". Fill rate APPROX +9.
- Shortcuts at the lap end ("two shortcuts have a chance of spawning ... They disappear as soon as another lap is completed"): the
  window 94052 (varbit 25927 -> 94053 [Leap through]) landing at the zip line, and the light creature 20276 [Merge with] on the
  cathedral roof finishing the lap; chat "A window shortcut has opened in the Hefin mountain." / "A light creature has appeared on
  the roof of the Hefin cathedral." Skipped sections pay nothing; the lap bonus is paid.
- Rewards: light creature 20275 [Claim reward from / Claim book from] at the course start (wiki pin 2176,3399 -> engine plane 1);
  table = the wiki reward table rows (Spicy stew 7479, Mint cake 9475, Prifddinian worker's robes 32618-32621 (skipped once owned),
  Hefin course multiplier 32616, shadow cores 32606-32608, corrupted ore 32262, small XP lamps 23757/23737, Agility potion (3)
  3034, crystal acorn 32264, summer pie 7218); rarity words -> weights APPROX. The Voice of the Elders 32617: "A page is received
  every 20 laps, until all 8 pages have been received by lap 160".
- Hefin course multiplier: "Complete a lap ... with this in your inventory, and you will receive 1.2x XP. The multiplier is destroyed
  in the process." Teleport refusal on the course ("teleportation is not allowed") via Native950MagicTeleports (marked line).
- Exact moves for the five scenery obstacles (sequences 24587/25011/25014/25015/25016, CACHE-PROVEN, straight-line path INFERRED).
- Resume fix (f49595b): the roof light creature is a diagnostic NPC that needs the paired cache; without it (JUnit) the roll is kept
  and nothing is placed, so the shortcut never exists without its creature.

## 4. New shortcut rows (agility-shortcuts-skills15-950.tsv, 31 crossings)

| shortcut | object @ tile | level / XP | wiki | grade |
|---|---|---|---|---|
| Climbing rocks (Yanille) | 2298 @2561,3108 (one way, south side) | 5 / 25 | Climbing rocks (Yanille) infobox; "Only accessible from south side." | CACHE-PROVEN |
| Crevice (Edgeville Dungeon) | 127852 @3151,9905 | 51 / 10 | Crevice (Edgeville Dungeon); Agility update history 4 Dec 2023 (replaced the Pipe) | CACHE-PROVEN |
| Balancing ledge (Yanille Agility dungeon) | 2303 @2580,9513 + 35969 @2580,9519 | 40 / 22.5 | Agility #Normal shortcuts | CACHE-PROVEN |
| Monkey bars (Yanille Agility dungeon) | 2321 @2598/2599,9489/9494 | 57 / 20 | Agility #Normal shortcuts | objects CACHE-PROVEN; swing sequence 16069 (Burthorpe monkey bars' own) INFERRED |
| Rocks (Cairn Isle) | 2231 @2792/2794,2978-2980 | 15 / 1 | Rocks (Cairn Isle) infobox; Transcript "You need an agility of at least 15 to attempt this task." | CACHE-PROVEN |
| Rocks (Death Plateau) | 35391 @2833,3592 and @2834,3626 | 15 / 1 | Rocks (Death Plateau) third infobox (the 2900,3608 rocks stay Native950QTrollStrongholdRoute's) | CACHE-PROVEN |

The other missing rows of the audit: Stile (Tree Gnome Stronghold), Underwall tunnel (Grand Exchange), Hole (Goblin Mine), Cliff
face (Prifddinas Waterfall) grapple - not placed/not reachable in the 2721 map by AgFind/AgCross; NOT built (section 7).

## 5. APPROX rows (wiki silent; marked `APPROX` in code/data)

| item | approximation |
|---|---|
| Non-charted failable obstacles (Werewolf, Dorgesh-Kaan, Het's Oasis...) | the earlier linear ramp stays (no chart published) |
| LAND tiles for the Barbarian ledge ground fall and the Wilderness log fall | nearest free tile under the obstacle |
| Wilderness ridge damage | the course pit formula |
| Dojo Mojo T per course | the course page's published lap time (PET rows) |
| Hefin velocity | +9 per obstacle; shortcut chance 1 in 8 per lap each; reward 1 in 4 laps; rarity -> weights 16/6/2/1; roof creature tile 2190,3444,2 |
| Werewolf Skullball | the ball rolls out to row 9863 and moves two squares a tick; local chat lines where no transcript exists |
| Bar Crawl pipe refusal text | "You need to have completed the Bar Crawl miniquest to use the Barbarian Outpost Agility Course." (local) |
| Grand Tree / Ghosts Ahoy / follower / trapdoor refusal texts | local text (the wiki states the rule, not the line) |

## 6. LIMIT rows

| item | why |
|---|---|
| Skullball kick sequence | no kick sequence id is evidenced in the cache |
| Voice of Seren (Hefin), Hefin emotes, "of the Hefin" title | no native Voice of Seren rotation / title system |
| Surefooted aura | auras not routed natively |
| Menaphos pyramid reputation, elite Desert 10,000 top | no native Menaphos reputation / elite achievements |
| Bandos's Throne Room course | entrance not native |
| Silverhawk ultimate-ability drain | abilities are combat's |
| Shortcut "small amount of damage" failures (Draynor stones, Ardougne log, Taverley pipe...) | no chance or damage published; rows stay unfailable |

## 7. Not built (recorded) and what still differs from the wiki

- Grapple hidey-holes; silverhawk boots skilling drain ("max 1 charge every 45 seconds"); Penguin Agility Course (course id 22 and
  its Dojo Mojo row are reserved, the scenery is not routed); Het's Oasis crocodile shortcuts (NPC crocodiles not spawned);
  Anachronia per-obstacle drops (rib bone 1/1000, essential oils 1/1800, hypnowand, totems); Wilderness lap loot (no published
  rate); Dorgesh-Kaan darkness insects (no rate); Gnome Ball (interface 139); the four unplaced shortcut rows of section 4.
- The audit of 4 Oct listed several of these as "built"; corrected 5 Oct to MISSING.
- Ape Atoll no-fail level: the course page says 70 (kept), the Agility page says 75.

## 8. Shared-file insertions (all marked `// SKILLS15 agility:`)

| file | insertion |
|---|---|
| game/com/rs/game/player/client/Native950SkillingPets.java:108 | `static void agilityLap(Player p,int ticks)` - Dojo Mojo roll per course lap |
| game/com/rs/game/player/client/Native950MagicTeleports.java:114 | Hefin course teleport refusal line |
| data/npcs/spawns.json | +9 rows at the end: Skullball Boss 1660 @3549,9867; Trainers 1662 x6; light creatures 20275 @2176,3399,1 and 20277 @2180,3399,1 |
| game/com/rs/game/player/client/Native950SkillcapePerksAcceptance.java, Native950SupportGlovesAcceptance.java | one pinned expectation each updated with its wiki citation (section 9) |

Agility-owned files (not shared) touched with markers: Native950Agility, Native950AgilityAnachronia/Arena/Boosts/Courses/Progress/
Serenity/Skills11 (+ their acceptances), agility-courses-950.tsv (RETRY_PIT gates, zip line landing), agility-fourthpass-950.properties
(49 pins), tests/modern947/Native950AgilityCoursesTest.java (one line). No FRAMEWORK CHANGE.

### Firemaking call site for the coordinator (convert after the merge)
`Native950AgilitySkills15.incenseSaves(Player)` (game/com/rs/game/player/client/Native950AgilitySkills15.java, "failure
preventers" section) looks up `com.rs.game.player.client.Native950FiremakingIncense.agilityFailureSaved(Player)` by name
(`Class.forName(...).getMethod("agilityFailureSaved", Player.class)`, cached once) because Firemaking's class lands on b/firemaking
(it exists there: `public static boolean agilityFailureSaved(Player p)`). After both branches are merged replace the reflective
block with `return Native950FiremakingIncense.agilityFailureSaved(p);` keeping the `incenseHook` test seam (the Skills15 acceptance
sets it by name too, so it compiles against master for the negative control).

## 9. Tests added / changed and results

- NEW Native950AgilitySkills15Acceptance (93 checks: charts, falls, presentation, gates incl. Bar Crawl, pet, insignia, burthorpe,
  hefin, shortcuts, incense) - PASS on the branch.
- NEW Native950AgilitySkullballAcceptance (62 checks) - PASS on the branch.
- NEW tests/modern947/Native950AgilitySkills15Test (5 tests: chart formula values, TSV row keys/evidence, new shortcut values...).
- CHANGED Native950AgilitySkills11Acceptance: equips the ring of charos 4202 before the Werewolf trapdoor (its pinned ring-free entry
  contradicted "has to wear a ring of charos"). CHANGED Native950AgilitySkills11P2Acceptance: Troll Stronghold rows are refused
  before / crossed after the native quest 113 (the pinned ungated crossing predates the native quest). CHANGED
  Native950AgilityAcceptance and Native950AgilityFourthPassAcceptance: complete Bar Crawl (279) before the entrance pipe (one marked
  line each). CHANGED tests/modern947/Native950AgilityCoursesTest: the shortcut-row check reads the skills15 TSV too.
- GATE TRIAGE (section 10): see the two updated pinned expectations there.
- Agility JUnit (6 classes): 49 run / 0 failures (q_test, 5 Oct).
- Negative control (5 Oct): both new acceptances compiled against master's classes out/base (javac OK: they use master APIs only,
  the incense seam is set by name) and run with Q_OUT=agility-neg: Native950AgilitySkills15Acceptance FAIL at its first check
  ("Barbarian log at 35 with a 0.78 roll crossed (chart 0.812) - ... xp 0.0", 0 PASS sections) and Native950AgilitySkullballAcceptance
  FAIL ("Skullball Boss: \"Grrr - you don't belong in here, human!\" without the ring of charos", 0 PASS sections). Logs:
  out/agility-neg-Native950AgilitySkills15Acceptance.log, out/agility-neg-Native950AgilitySkullballAcceptance.log,
  out/agility-neg-compile.txt.

## 10. Gates (frozen out/agility-full, 5 Oct 2026)

- Acceptance gate `gate.sh accept --tree wt/agility --classes out/agility-full --label agility` (17 programs, logs out/gate-agility/*.log, summary out/gate-agility.summary):

```
Native950AgilityAcceptance                           PASS (27s)
Native950AgilitySkills11P2Acceptance                 PASS (33s)
Native950AgilitySkills11Acceptance                   PASS (37s)
Native950AgilityFourthPassAcceptance                 PASS (45s)
Native950AgilitySerenityAcceptance                   PASS (22s)
Native950AgilityArenaShopAcceptance                  PASS (25s)
Native950AgilityCodicesAcceptance                    PASS (39s)
Native950AgilitySkullballAcceptance                  PASS (24s)
Native950AchievementAgilityAcceptance                PASS (44s)
Native950CollectorsInsigniaAcceptance                PASS (26s)
Native950AgilitySkills15Acceptance                   PASS (59s)
Native950SupportGlovesAcceptance                     PASS (26s)
Native950SkillcapePerksAcceptance                    PASS (30s)
Native950QBarCrawlAcceptance                         PASS (25s)
Native950SkillingAcceptance                          PASS (26s)
Native950SkillGuideAcceptance                        PASS (21s)
Native950ProductionAcceptance                        PASS (19s)
acceptance (agility): 17 passed, 0 failed of 17
```

- cmp_known (CMP_SUMMARY=out/gate-agility.summary python tools/cmp_known.py out/gate-agility out/known-failing-acceptances.txt):

```
NOW-PASS    Native950AgilitySkills11P2Acceptance
PASS=16 NOW-PASS=1 KNOWN=0 KNOWN-DIFF=0 NEW-FAIL=0 MISSING=0 total=17
```

  Native950AgilitySkills11P2Acceptance is in the known list (master: 'Obstacle did not start 26323@2928,3758') and is NOW-PASS here: its fixture completes the native Troll Stronghold quest before the handholds (section 9).

- JUnit gate `junit-gate.sh wt/agility out/agility-full agility-junit` (log out/gate-agility-junit/junit.log): suites listed: 436; Tests run: 3782,  Failures: 6; suites: 436; log: <project>/temp/skills15/out/gate-agility-junit/junit.log
  Failures: theHybridTakeoverReplacesOnlyTheIdentitiesTheTablesName (com.rs.game.player.client.Native950CityPopulationsTest), theAuthoredCeilingHoldsTheWholeCorpus (com.rs.game.player.client.Native950CityPopulationsTest), m3SlotsInterfacesAndVarsAreBoundExactlyAsTheEvidenceStates (modern947.Native950BindingsTest), resolverPassesKnownIdsAndCountsEveryAbsentOne (modern947.Native950BindingsTest), unverifiedPacketMarksTheOpUnavailableInsteadOfInventingAnOpcode (modern947.Native950BindingsTest), tableLoadsFromTheClasspathAndEveryLookupResolves (modern947.Native950BindingsTest) - the baseline six (City populations x2, Bindings x4); the run count grows by the 5 tests of Native950AgilitySkills15Test (baseline 3,777 / 6).

- Gate triage: the first gate run (46784bc) failed Native950SupportGlovesAcceptance ('Collector insignia correctly applies to island lap bonus alone') and Native950SkillcapePerksAcceptance ('Backpack Agility cape incorrectly prevents failure'), both absent from the known list, both pinning behaviour the wiki contradicts (Anachronia patch 21 Oct 2019: insignia on every segment; Wilderness Agility Course: a failed ropeswing drops into the pit). Updated with citations in 8fb02da and the whole gate rerun on the final frozen classes (above).

## 11. Live checks for the user (dev commands)

- `;;nxt level` Agility 35, `;;tele 2552 3561 0`: Squeeze through the pipe -> refused until Bar Crawl; after the miniquest 10 XP.
  `;;tele 2551 3556 0`, level 35: Swing-on the rope -> exact move with 751 and the rope's own 497 animation; fail = spike pit
  2549,9951 (ladder). Log balance fail -> water; ledge fail -> ground 2534,3548.
- `;;tele 2998 3915 0`, level 52: Open the Wilderness gate -> ridge messages; a fail drops into the pit (3004,10354 / 2999,10345).
  Stepping stones: six hops with 741, failure only on the third stone.
- `;;tele 3549 9866 0`, ring of charos `;;item 4202`, level 25: Talk to the Skullball Boss -> ball out of a hole, Tap/Kick/Shoot it
  through the goals in arrow order; hint arrow on the ball; Show-Goal; 1,200 XP under three minutes.
- `;;tele 2176 3402 1`, level 77: Hefin course - HUD 1550 (time, checkpoint x/6, laps, velocity bar, [Select] toggle), exact moves on
  the five scenery obstacles, zip line landing on the tower top beside the light creature 20274; lap end: window/roof shortcut chat
  lines (1 in 8), Claim reward from the light creature 20275 (1 in 4 laps), Claim book from after 20 laps; `;;item 32616` for 1.2x.
- `;;tele 2598 9495 0`, level 57: Yanille monkey bars (16069 exact move); `;;tele 2561 3107 0` level 5 Climbing rocks; `;;tele 3151
  9904 0` level 51 Crevice; `;;tele 2791 2979 0` level 15 Cairn Isle rocks; `;;tele 2833 3591 0` Death Plateau rocks.
- Burthorpe `;;tele 2535 3545 0`: first lap "You have completed one lap of the course."
- Dojo Mojo: any course lap rolls (pinned in the acceptance; live it is the wiki 1/T chance).

## 12. REQUESTS
- firemaking: `Native950FiremakingIncense.agilityFailureSaved(Player)` exists on b/firemaking - nothing further needed; the
  coordinator converts the reflective call (section 8) after the merge.
