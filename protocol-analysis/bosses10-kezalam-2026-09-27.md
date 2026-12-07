# Kezalam, the Wanderer - report (bosses10, module 147, key `kezalam`, branch q/kezalam)

## 1. Summary

Built: Kezalam, the Wanderer as a private (1-4 player) instanced fight in a copy of her real arena (region 21783, planes
0-1), normal and hard mode, reached through the Sanctum of Rebirth shared access that this agent owns (entrance,
outside and inside Sanctum of Rebirth Treasure, both gondolas, run progress, hard-mode unlock, Divine Protection).
Every wiki attack and mechanic is implemented with the wiki's numbers and timings: auto attacks (magic at range, melee up
close, 5 ticks / HM 4), the 4-auto adrenaline cycle with carry-over, the three phase rotation tables, all Sanctum Blast
variants (Dhaaarken, Graaah, Kyaaa, Hrrrr, Paiiin) with their message/telegraph/damage delays, Moonstone Prison + Soul
Bomb (stun + bind 6 ticks, 8 shards, knockback, bomb after 11 ticks, stacking shard LP, NM bomb clears shards, HM shards
persist), Unstable Scarabs (2 per player from the standing obelisks, immune until stunned, explode after 2+50 / 2+25
ticks for everyone), the Moonstone Obelisk siphon at 2/3 and 1/3 (Kezalam immune, 6,000 heal per 5 ticks, 40-tick timer,
one obelisk per phase, timeout -> two untelegraphed sweeps with safe tiles behind the standing obelisks, re-trigger at
the threshold), scarabs replaced by the prison when both obelisks are gone, stun susceptibility, group LP scaling,
Divine Protection (3 stacks, on-the-spot revive, 5-tick immunity, 20-tick Resurrection Sickness, 4th death ->
"Icthlarin brings you to safety."), hard mode (900k LP, 70/60/60 affinities, 90k obelisks, 3k scarabs, 10.5k shards,
faster blasts, extra blasts, normal death rules), rewards (unique 1/125 / 1/100, relic table, 2 / 4 common rolls
with the full template incl. the rare sub-table, Manuscript 1/10, The Beast of Darkness with the decreasing denominator,
Kezalam's head 1/50), separate NM/HM kill count on Beasts struct 50089 / log 13651.
Not built: Vermyx, Brood Mother (no agent in this pass; a new run starts on the platform above Kezalam's arena, the
wiki's first save point). No enrage exists on the wiki. No pet (Neffie comes from Nakatra).

Gate delta: `q_compile_full kezalam` OK; JUnit gate OK (3,014 = baseline 3,002 + 12 new); acceptances
Native950BKezalamAcceptance PASS (244 checks, pinned unit 0.9 and 0.1), Native950BossSeam/Data/Roster/Rewards/World
PASS on the full build; `q_check_eol kezalam` 0 rewritten files.

## 2. Identity and data

| id | what | evidence |
|---|---|---|
| npc 31100 | Kezalam, the Wanderer (NM, and HM with the HM profile) | infobox id1; cache size 5, params acc 3000/3000/4656, armour 2178, speed 5 |
| npc 31113 | Kezalam HM (wiki id2) - NOT spawned | cache definition is size 1 (LIMIT row) |
| npc 31101 / 31102 | Moonstone Obelisk north / south (wiki id 31102) | cache names; blocked base tiles 5471,1518 / 5471,1490 |
| npc 31097 | Volatile scarab akh | infobox + cache |
| npc 31090-31095 | Moonstone shards (1)-(6) | infobox + cache |
| obj 130744 @1007,9632,0 | The Sanctum of Rebirth "Enter" | cache map scan |
| obj 130663 @1009,9637,0 / 130664 | Sanctum of Rebirth Treasure outside / inside (placed at Kezalam's spot) | wiki id1/id2 + map |
| obj 130747 @1007,9603,0 | Gondola "Board" (sanctum pier) | map scan |
| obj 130745 @1078,1821,1 -> 130746 | City of Um gondola multiloc, varbit 55818 (45..65 -> Gondola) | cache transforms |
| obj 130673 @5454,1504,1 / 130670 @5448,1501,1 | Ledge "Jump down" / Archway "Escape" (platform) | map scan |
| items | relics 57113/57115/57117, 57122, 57124, 57127, 57156, 63500 + all 27 common rows | dumps/items.txt by name |
| struct 50089, log 13651 | Beasts record / "Sanctum of Rebirth" boss log | beasts-progress-950.properties |

Profiles (profiles.tsv): 31100 600,000 LP, level 1440, size 5, speed 5, max 2500/2500/3000, spec 8300, accuracy
3000/3000/4656, armour 2178, affinities 90/55/55/65, poison immune, aggressive; obelisks 60,000, armour 1924,
90/55/55/55 (cache p2850=65 recorded); scarab 2,000, armour 1694, 90/55/55/65; shards 7,000, armour 1924. HM derived:
900,000 LP and 60/60/70; adds via const rows (90,000 / 3,000 / 10,500). No cache disagreement on the verified params.

Attacks (attacks.tsv, 62 rows incl. constants, each with page, section, revid and verbatim quote):
Melee auto 0-2500 (prayer 0.5), Magic auto 0-3000 (prayer 0.5, 2-tick flight APX), Sanctum Blast scattered/targeted/line
9,079 soft typeless, Soul Bomb 8,000 soft typeless, Obelisk sweep 9,079 (APX), Scarab explosion 6,300 (max_spec).

## 3. Mechanic -> proof

| wiki mechanic | proof |
|---|---|
| Access (gondolas, entrance, normal/hard, join) | acceptance "Um gondola ...", "entrance dialogue ...", "group of two" (join by name), "hard mode ..." |
| Soul Searching requirement | entryRefusal (quest 352 satisfied until native, DECISIONS #2) |
| Obelisks attackable before the fight but immune | acceptance "obelisk immune before the fight" |
| Divine Protection 3 stacks on entering the boss | acceptance "ledge jump grants three ..." |
| Fight opens with scattered blast | acceptance "fight opens ..." |
| Scattered 2+4 ticks, 9,079 | acceptance "scattered blast ..."; JUnit scatteredGridLeavesWideningGaps |
| Targeted Graaah/Kyaaa/Hrrrr, 0/2 + 4 ticks | acceptance "targeted blasts pick ..." |
| Two targeted 6 ticks apart, rotation index | acceptance "two targeted blasts ..." |
| Line pairs edge->middle, 2 + 1/step | acceptance "line blast ..." (both axes via the two seeds); JUnit lineGoesFromBothEdgesToTheMiddle |
| Autos 5 ticks (HM 4), melee/magic | acceptance "auto attacks ...", "hard mode ..." |
| Prison: stun+bind 6, 8 shards, bomb 11 ticks 8,000, NM clears shards | acceptance "Moonstone Prison ..." |
| Escape by breaking a side shard | acceptance "breaking a side shard ..." |
| Knockback one tile in melee range | acceptance "prison knocks a player ..." |
| Stun susceptibility | acceptance "a stun delays Kezalam's next action" |
| Unstable Scarabs (2/player, stun first, 2+50 explode 6,300) | acceptance "Unstable Scarabs ..." |
| Siphon at 400k: immune, heal 6,000/5, obelisk -> phase 2 | acceptance "obelisk siphon at 400,000 ..." |
| Rotation carry-over into phase 2 | acceptance "phase 2 rotation continues ..." |
| Timeout 40 ticks -> 2 sweeps, safe behind obelisk | acceptance "siphon timeout at 200,000 ..." |
| Resurrection, immunity, sickness, Icthlarin rescue | acceptance "Divine Protection ..."; rejoin scenario |
| Kill: KC, chest at Kezalam's spot, loot, run advances, HM unlock | acceptance "kill: ..."; JUnit loot tables, boundary rolls, beast book |
| HM numbers, HM shards persist, HM telegraph 3 | acceptance "hard mode ..." |
| Outside chest must be searched before continuing | acceptance "outside treasure must be searched ..." |
| Group LP scaling, KC and loot for each damager | acceptance "group of two ..." |
| Rotation tables, thresholds, run word | JUnit rotationTablesMatchTheWiki, phaseThresholdsAreThirds, runWordRoundTrips |
| W frequencies (unique 1/125 & 1/100, relic 58 %, common 65/1000, phase-3 pool, line axis) | JUnit seededFrequencies |

## 4. APPROXIMATED and LIMIT rows

APPROXIMATED (flagged in attacks.tsv `approx`, no coordinator id needed in this pass): APX-kezalam-blast-fixed,
-bomb-fixed, -scattered-geometry, -line-axis (in code, even odds), -bomb-radius (1), -heal-total (6,000 total per 5
ticks), -timer-conflict (40 ticks vs obelisk page "30 seconds"), -sweep-timing (3 and 6 ticks), -sweep-damage (9,079),
-aggro-radius (4 tiles), -magic-flight (2 ticks), -scarab-hardness (soft). In code: next auto one cycle after a
special's last trigger; autos pause while siphoning; adds keep solo LP in groups; personal loot per damaging player;
one prison per player; revive at full LP; scarabs stationary; obelisk 31101 = north (only 31102 is on the wiki);
Um gondola varbit 55818 set to 65; texts without a wiki source: "You must search the Sanctum of Rebirth Treasure before
entering the Sanctum again.", "You must complete the Sanctum of Rebirth in normal mode before you can enter hard mode.",
"Divine Protection resurrects you. Stacks remaining: N.", the dialogue labels, "The Sanctum of Rebirth Treasure is
empty." and the treasure listing line.

LIMIT (pending live check / protocol): animation roles (36028 magic, 36031 melee, 36033 cast, 36037 siphon, 36030
death - Kezalam's rig group, roles by duration); telegraph spots 8212/8213/8214/8215 (Sanctum spot block, size
hypothesis); adrenaline bar, prison bar, scarab charge bars, obelisk timer bar, buff icons (50063/50064/50065), Soul Bomb
projectile, "Scarab/Prison" sounds - not bound; defensive counterplay only where native; treasure interface is a
dialogue; no luck tiers; Vermyx absent; HM spawns 31100 with the HM profile (31113 is size 1 in the cache); the first
Attack click in the very tick a player lands (teleport) is dropped by the framework (a second click works).

## 5. Negative control and mutations

The acceptance compiles WITHOUT the kezalam classes (registry + reflection, O' rule). Compiled against master
(out/base + repo/resources) it fails 26 of 27 scenarios by name (all but "hygiene"), exit 1
(out/kezalam-scratch/negative.log). Mutation battery (not run as a separate battery): each wiki number has a distinct
assertion (9,079 = 907/908 engine, 8,000 = 800, 6,300 = 630, 400,000 clamp, 406,000 after heal, 600k/900k/1.2M LP,
60k/90k obelisks, 7,000/10,500 shards, 2,000 scarab, 5/4-tick autos, 2/4/6/5/3-tick delays, 11-tick bomb, 52-tick
explosion, 40-tick timer), so changing any of them in attacks.tsv fails a named check.

## 6. Shared-file insertions

- `Native950BossModuleTable.java`: row `{147,"kezalam","Native950BKezalam",128}` (marked `// BOSSES10 kezalam`).
- `Native950MeleeCombat.java` playerDied, one line after Immortality:
  `if(Native950BKezalamSanctum.revive(player,bypassImmortality||bypassLifeSigns)){Native950BossCombat.playerRevived(player);return;} // BOSSES10 kezalam: ...`
  (normal-mode Sanctum Divine Protection / Icthlarin rescue on every lethal path; returns false for everyone else).

## 7. Still differs from the wiki

Vermyx not present (run starts at Kezalam); hard-mode NPC id; visual bars/icons/projectile; treasure interface; group
details (add scaling, loot distribution, signature-reward aura); first-time popups/messages; achievements, titles,
music unlocks, Grave Records pages; War's Retreat / Max Guild portals only through the portal system's
`portalDestination()` (outside the entrance).

## 8. How to reach it in game

City of Um docks (1078,1821,1 - north of Kharen): Board the gondola -> sanctum pier; walk north to "The Sanctum of
Rebirth" (1007,9632,0), Enter -> "Start a normal mode run." -> platform above the arena -> Jump down the Ledge.
Hard mode unlocks after the first normal Kezalam kill while no nakatra module exists (after the Nakatra merge: after a
normal Nakatra kill). `;;nxt boss kezalam tp` takes a local tester to the entrance (devTile). Groups: the owner starts a
run; others Enter -> "Join another player's run." and type the owner's name.

## 9. Needs a LIVE check (user)

1. Animation roles of 36028/36031/36033/36037/36030 on Kezalam (auto attacks, specials, siphon, death).
2. Whether spots 8212-8215 look like the Sanctum telegraph squares (3/5/7/10) and whether the re-send every 2 ticks reads well.
3. The Um gondola shows "Board" (varbit 55818 = 65) and both boat trips land on walkable tiles.
4. The platform -> Ledge jump and the arena view distance (Kezalam 10 tiles from the landing).
5. Knockback + shard prison visuals; shards block movement (NPC tile blocking).
6. Chest placement at Kezalam's centre (object 130664 over the map marker 130504).
