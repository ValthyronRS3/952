# Leagues research (rev 950 cache) - read-only scratch output

Verdict: **Leagues II: Equilibrium is present in the cache** (alongside League I: Catalyst).
Evidence: dbtable 326 row 19883 = league id 2 "Leagues II: Equilibrium"; full relic, blessing (Order/Balance/Chaos),
region (incl. Havenhythe) and task data; items 63601-63635 (Equilibrium teleport/aura/Relic Hunter tokens,
Bria pet, trophies, Guthix greatsword token); trophy objects 139548-139584 / 140255-140261; gateway objects 139542/139543.

## Tooling
Python is not installed here, so this uses Java + Node:
- `Unpack.java` decompresses `cache/<idx>/*.dat` into `raw/<idx>/<group>.bin` (bundled commons-compress / xz jars).
- `lib.js`: reference tables, group splitting, enum/struct/param/varbit/dbtable/dbrow decoders, CS2 decoder
  (950 opcodes, widths from `Valthyron952/reports/r3-decoder3-cs2-registry-950.tsv`, names via the 947 map in
  `protocol-analysis/ui-scripts-950-evidence.json`; decodes 21113/21113 scripts). Unnamed ops show as `op947_xxx`.
- `iface.js`: interface component decoder (port of `cachedump950/dump950_configs.py`).
- `scan-scripts.js`, `vars-report.js`, `dump-league-data.js`, `tables-overview.js`, `find-consts.js`, `grep-defs.js`.

## Output files
| file | content |
|---|---|
| `leagues-table.md` | both dbtable-326 league rows, all columns, with var decoding |
| `tasks.tsv` / `tasks.json` | all 1272 tasks (membership per league, tier, points, category, locality, region, completion varbit) |
| `relics-and-blessings.tsv` | relic tiers + options (both leagues) and Equilibrium blessing tiers + options |
| `regions.tsv` | 11 Equilibrium regions (tables 382/383, enums 9321/9278) |
| `interfaces.md`, `shared-components.md`, `iface-search.txt` | league interfaces, hooks, var triggers |
| `script-hits.json`, `scripts/<id>.txt`, `vars-report.txt`, `cluster.json` | 182 hit scripts + 308-script league cluster, var/dbfield/interface usage |
| `tables-overview.txt`, `dbrows-all.jsonl`, `dbtables-all.jsonl` | raw dbtable dumps |
| `items-objects-hits.tsv`, `const-refs.txt` | item/object name hits; scripts touching league button hashes |

## Data model (db field id = table<<12 | column<<4; type-209 value: 0x01xxxxxx = varbit, else varp)
- **326 leagues**: col0 id (1 Catalyst, 2 Equilibrium) | 1 name | 2 short name | 4,5 unknown ints (8930/8972: probably start/end run-day) |
  6 = 20000 (= final relic threshold) | 7 task count (1152) | 8 = 26 (= final blessing threshold) | 9 relic tier list (327 row 19884) |
  10 blessing tier list (327 row 19885) | 11 -> 330 | 12 trophy thresholds (333 row 19898) | 13 task-filter config (335 row 19886) |
  21 bool (1 for Equilibrium) | 22 enum 9287 region-unlock task thresholds {50,150,275,400} | 23 enum 9321 region id -> 382 row |
  24 enum 9278 locality -> region id | 25 [8,5] = probably starting regions Misthalin + Havenhythe | 26 = 2 = probably F2P region-slot cap |
  27 -> 332 (placeholder text) | **28 league points var = varp 13521** (Catalyst varp 12426) | **29 blessing-task progress = varbit 61497** | 30-39 sprites | 40,41 colours.
- **327** tier list: col0 tier rows (328); 19885 col1=4, col2=varbit 61518 (blessing-related; meaning unknown).
- **328** tier: col1 option rows (329) | col2 threshold | col3 members-only | col4 XP multiplier | col5 tier passives (var,value,text) | col10 extra rewards | col11 flag.
- **329** relic/blessing option: col0 name | col1 desc | col2 =1 for blessings | col3 path 1 Order/Saradomin, 2 Balance/Guthix, 3 Chaos/Zamorak |
  col4 flag | col5 item | col7/8 sprites | col9 (alignment-counter varbit,+1): 61679 Order, 61680 Balance, 61678 Chaos | col10 effects (var,value,primary,text) | col13 extra text.
- **334 tasks**: col0 task id | col1 in L1 | col2 in L2 | col3 achievement id (index 57; text = description, league-only ones have no name) |
  col4 completion varbit | col5 category | col6 locality | col7 tier 1-5 | col8 probably F2P flag.
- **133** filter lists (17049 tiers, 19887 categories, 19888 areas); **336** locality lists (19889 for L2); enum 9332 points per tier.
- **382/383** regions (11 rows); **384/385** reward-shop cosmetics; **333** trophies.

## Equilibrium numbers
- Tasks: 1152 (155 Equilibrium-only). Tiers: Easy 243, Medium 289, Hard 276, Elite 307, Master 37. Points 10/30/80/200/400 (enum 9332), 109,380 total.
  Categories (index into list 19887): 1 Blessings 55 (boss kills), 2 Combat 245, 3 Skilling 542, 4 Minigames 7, 5 Clues 45, 6 Exploration 186, 7 Task sets 44, 8 Quests 28.
- Completion: one 1-bit varbit per task in varps 12352-12386 and 13515-13519 (varbit 58537 = task 0 ...). Exact per-task varbit is in tasks.tsv.
- Relics: 7 tiers, 20 relics; thresholds 10/750/1750/3500/6000/12000/20000 points; XP multiplier 5/8/8/12/12/16/16.
- Blessings: 8 tiers x 3 (one per path) = 24; thresholds 1/3/5/9/12/16/20/26 blessing tasks.
- Trophies: bronze..dragon at 2000/4000/10000/17000/25000/35000/48000 points (items 63625-63631).
- Regions: Anachronia, Asgarnia, Desert, Fremennik, Havenhythe, Kandarin, Karamja, Misthalin, Morytania, Tirannwn, Wilderness.

## Vars
| var | meaning |
|---|---|
| varp 12314 | active league id (0 none, 1 Catalyst, **2 Equilibrium**); >0 shows league UI |
| varp 13521 | league points (Equilibrium) |
| varbit 58389 (varp 12324 b8-23) | tasks completed |
| varbit 61497 (varp 12324 b24-31) | blessing tasks completed |
| varbit 58388 (varp 12324 b0-7) | regions chosen so far (first choice must be Karamja, region 7) |
| varp 12327 | region-unlock bitmask (tested by script 20136) |
| varbit 58404/58405/58406 (varp 12331/12332) | relic tier unlocked / prev / next threshold (client-computed by 20147) |
| varbit 61499/1668/61498 | same for blessing tiers (20952) |
| varbit 61493 (varp 12328 b7) | relic vs blessing view mode in 1443 |
| varbit 58407/58408 (varp 12333) | selected tier / option in relic UI |
| varbits 61512-61517 (varp 13491) | 3-bit counters used for blessing choice rules (20945/20949/20946/20950) |
| varbit 58378 (varp 12316 b2) | world-list "League Worlds" filter state |
| varp 13541 | nominated-account link state (1442 trigger) |
Relic "chosen" state is the relic's primary effect varbits (table 329 col10 entries with flag 1) being non-zero (script 20144).

## Interfaces
1443 relic/blessing selection | 1361 task list (varp triggers 12314,12324) | 1479 relics summary/points (13521) |
1409 region map + unlock (enum 9081 maps region -> component) | 1442 overview: trophies, shop, hiscores, nominated account |
1395/1396/1401/1406 lobby Play-Leagues / account nomination / WikiSync | 1512 reward shop |
buttons: 1465:9, 1920:35, 1319:13, 1431:11 "View Leagues" (hidden unless varp 12314 > 0; scripts 9903, 9907, 13852/20344) |
world list: 910:90 and 1587:6 "League Worlds" (scripts 20331/20332, 20342).
No single parent "League" interface found: 1477 root and the 1448 menu-window tab hosting is not confirmed.

## Not certain
- League cols 4/5/6/8/21/25/26 and 327 col1/2: only guesses.
- Region unlock rules: thresholds and the forced-Karamja first pick come from scripts 21081/20134/20135. The varp 12327 bit index is unclear (region enums include locality numbers above 31).
- Task col8 as an F2P flag is a guess. Category 1 meaning for Catalyst is unclear.
- How the server signals a league world (flag in the world list) is not in client data I decoded.
- Unnamed CS2 ops are named by inference only (e.g. op947_e4 = if_sethide).
