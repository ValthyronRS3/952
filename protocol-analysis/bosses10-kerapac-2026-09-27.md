# Kerapac, the bound - BOSSES10 report (module 146, key `kerapac`, branch `q/kerapac`)

## 1. Summary
Kerapac is built natively on the 950 boss framework from the current RS3 wiki (dossier `status/kerapac-dossier.md`): the
Colosseum gateway in Senntisten, a private 1-3 player colosseum instance in normal or hard mode, the full phase 1-3 rotation with
Shatter / Jumping Slam (root) / Lightning Strike, the time-thread echoes, phase transitions, Warp Time (server-side), normal-mode
phase 4 with Kerapac's Fury, and hard mode (persistent tears, personal slam echoes, phase 4 echoes + per-viewer player clones +
the Fury stacking rules). Rewards: three piles per kill with the wiki's solo/duo/trio split, 1/256 uniques (normal), 1/400 staff
pieces in shaft-gem-symbol order then 1/180 uniques (hard), the 12-row common table, per-pile tertiaries/charms/pet, KC (normal and
hard), collection log 4392 and the Kerry unlock. The brief's "Scripture of Wen" is Arch-Glacor's drop; Kerapac drops the
**Scripture of Jas** and the **Greater Concentrated Blast** codex (wiki wins). No animations/graphics are emitted (no cache
evidence ties any sequence to an attack) - see LIMIT rows.

Commits: ba28e9e (data, module, encounter, time threads, rewards, module row), JUnit, 5a6c224 (acceptance), 4a7202e (Devotion /
anti-stun / Debilitate), 88a52e4 (hard-mode personal echoes), then the report/limits commit.

## 2. Identity and data
| id | what | evidence |
|---|---|---|
| 28069 | Kerapac, the bound (kill id, 3x3) | infobox id; dumps; cache acc p3 4756 (wiki magic 3862 - `cacheDisagreement p3=4756`) |
| 28068 | Kerapac (non-combat, instance-struct npc) - waits over the drain | struct 45397 p3343 |
| 28070 / 28076 | Echo of Kerapac (normal 3x3 / hard phase 4 1x1) | Echo of Kerapac id1/id2 |
| 28072 | Time thread tear (option Close) | Time thread tear id |
| 28073 / 28074 / 28075 | Player clones (option Enter time thread) | Player clone ids |
| 28188 | Kerry pet NPC (param 5051 = struct 45453) | Kerry id1 |
| 120046 @1664,1307,0 | Colosseum gateway (Enter / Join instance / Rejoin last instance / Enter (Non combat)) | cache scan + wiki |
| 120047 @367,156,0 (colosseum map) | Exit gate | cache scan |
| structs 45397 / 45398 / 45455 / 45453 | instance normal / hard, Beasts, pet | instance-structs-950.tsv, NPC params |
| log 4392 | Kerapac collection log (51776, 51779, 51782, 51767, 51843, 51812, 51861) | beasts-progress-950.properties |
All 48 ids pinned (`R/bosses/kerapac/pins.properties`, BossPinGen); every reward item verified by name in `dumps/items.txt`.

Data files (`resources/native950/bosses/kerapac/`): identity.properties, profiles.tsv (7 forms, wiki stats; Kerapac 200,000 LP,
level 3000, speed 4, max 1339/1339/1368, acc 2765/2765/3862, armour 1924, aff 90/55/55/55, stun-immune), attacks.tsv (8 attacks +
41 cited constants), loot.tsv + rates.tsv (every drop and rate with its wiki quote), pets.properties, presentation.tsv (the two
gates), pins.properties, LIMITATIONS.md.

Instance: `Copy.extended(32,16,16,8,...)` = the whole 128x64 colosseum map (x 256..383, y 128..191; struct p3338/p3339 128x64),
arena box 334..366 x 142..177 (floor probe), arrival 365,159, exit/grave 1667,1310 ("Outside the colosseum").

Attacks (wiki numbers): auto magic 0-1,368 (speed 4); Shatter start-up magic 0-1,368 + 5 rift pulses 0-1,368 (100 % accuracy),
stun+bind 3 ticks (1.8 s); Jumping Slam melee 0-1,339, 7x7, stun+bind 5 ticks (3 s), 3 jumps, root after 1-2 with 1,500 strikes,
45 s max, 50 % damage taken; Lightning Strike 2,000-4,000 soft typeless per tick, 1/2/3 walls; tear energy 0-500 soft typeless;
echo magic 0-2,123; echo vs clone 800-1,200; phases 200,000/450,000 -> 50,000; P4 75,000 (normal) / 200,000 (hard); Fury 25 start,
+10 per auto, max 200, +1 % damage and -0.25 % prayer per stack; hard Fury +25 per clone, +50 per restrained echo, +25 at three.

## 3. Mechanic -> proof
| wiki mechanic | proof |
|---|---|
| gateway Enter / Join instance / Rejoin, normal + hard | acceptance (encrypted object click, dialogue reply, name prompt) |
| arrival, no requirement, 3 players | acceptance; spec maxPlayers 3 |
| drain start, first player = tank, start line | acceptance |
| rotation 3-S-3-J-3-L-4 | JUnit + live acceptance (Shatter after three autos) |
| Shatter stun/bind 1.8 s, rift behind, pulses, dodge under centre, NM rift closes | acceptance |
| Jumping Slam 7x7, stun/bind, root, strikes 1,500 intensifying, 50 % taken, stalling, three jumps, no root on third | acceptance |
| Devotion stripped with "Your godly devotion won't save you here, <player>." | acceptance (real action-bar casts) |
| anti-stun blocks the stun and is knocked off ("The force of the impact knocks off your anti-stun effects.") | acceptance |
| Lightning Strike walls, 2,000-4,000 soft typeless per tick, 1/2/3 walls | acceptance + JUnit |
| phase end at 50,000, invulnerable, 0 damage, heal, phase lines/messages | acceptance |
| echoes replay Shatter/slams (1 in P2, 2 in P3), stop where he was kept in place | acceptance + JUnit |
| Warp Time snapshot/restore/cooldown | acceptance (direct call; no button - LIMIT) |
| NM phase 4: 75,000, Fury 25 +10/auto, damage/prayer math | acceptance + JUnit |
| kill, "NO! Let me die! JUST LET ME DIE!", KC each damager, 3 piles duo split | acceptance |
| pile contents, rates, staff order, pet threshold, effigy, charms | JUnit (seeded frequency W for the common table and charms) |
| Kerry unlock from the mask piece, collection log | acceptance |
| re-armed colosseum, grave outside, Exit gate | acceptance |
| HM 450,000 LP, persistent 15,000 LP tears, Close, 500 soft typeless pulse | acceptance |
| HM personal echoes for non-target players | acceptance |
| HM P4: 200,000, east edge, 3 echoes, 3 clones per player, per-viewer clones, Enter time thread swap, unsynced 10 %, Fury rules, invulnerable until restrained, HM KC | acceptance |
| hit chance B++ (3862 magic accuracy) | JUnit |

## 4. APPROXIMATED and LIMIT rows
See `resources/native950/bosses/kerapac/LIMITATIONS.md` (full list). APPROXIMATED (APX ids in attacks.tsv): auto flight 2 ticks;
Shatter start-up = magic max, 3-tick wind-up, rift 3 tiles behind; rift pulses 0-1,368 every 2 ticks along a 1-tile corridor; slam
damage 0-1,339 and 4-tick dive; root cadence 2 ticks, radius 1, +10 % per strike; lightning band 2 tiles, 1 tile/tick after a
4-tick channel; 5-tick transition; tear pulse every 5 ticks; unsynced 10 %; clone shots 0-200; drain = landing centre radius 3;
re-arm 20 ticks; arrival/east-edge/echo/clone tiles; clone speed/levels/armour; reroll token id 53278.
LIMIT: no attack animations/graphics/projectiles or wall/rift visuals; Warp Time has no in-game trigger (extra action button
unbound) and does not restore ability cooldowns; 1591 UI (chooser fallback), cutscene, Enter (Non combat); clone appearance;
Fury buff icon; perfect-tick movement-ability resets; pontifex ring; Elder Troves; tradeable anima; drop colours; achievements;
Kerry reskin; Reaper portal routing.

## 5. Shared-file insertions (all marked `// BOSSES10 kerapac:`)
1. `Native950BossModuleTable.java`: row `{146,"kerapac","Native950BKerapac",128}`.
2. `Native950DefensiveAbilities.java`: `cancelFreedom(Player)` (one line, mirrors `cancelDevotion`).
3. `Native950Abilities.java`: `cancelAntiStun(Player)` (clears Anticipation's effect + Freedom) - needed for the wiki's
   "Kerapac will remove its effects afterwards"; there was no per-ability cancel hook.
EOL check: 0 rewritten files.

## 6. Tests and gates
- `Native950BKerapacTest` (JUnit): 12 tests OK.
- `Native950BKerapacAcceptance`: PASS, 110 checks (normal + hard, two encrypted sessions).
- Negative control: on master (out/base) the acceptance FAILS ("Could not find or load main class").
- Framework acceptances on the branch build (gate.sh accept, out/kerapac-full): BossSeam PASS, BossData PASS, BossRoster PASS,
  BossRewards PASS, BossWorld PASS; Native950BKerapacAcceptance PASS (6/6).
- `q_compile_full kerapac` OK; JUnit gate OK (3,014 tests = baseline 3,002 + 12 new; 321 suites), no new failures.

## 7. How to reach it in game
Colosseum gateway at 1664,1307 (Senntisten / Nodon Front; stand on its east side, e.g. 1667,1310). "Enter" -> choose Normal or
Hard mode; "Join instance" + a player name joins a friend (max 3); "Rejoin last instance". Inside, run to the centre of the arena
(the drain) and Kerapac leaps down. Exit through the Gate on the east rim. `;;nxt boss kerapac tp|status|kc|reset` should work
through the generic dev command (devTile = 1667,1310).

## 8. What needs a LIVE check
- The colosseum instance renders correctly in the client (whole 128x64 copy, plane 0 only) and the arrival/drain feel right.
- Kerapac is visible from the arrival (16 tiles from the drain: view distance) and holds position (no engine follow).
- Chat overhead lines and messages; clones visible only to their owner; the tear's Close option; Enter time thread.
- Damage feel of the approximated numbers (rift pulses, slam, root cadence, lightning wall speed/width).
- Loot piles appear south of Kerapac with correct ownership; the mask piece Inspect unlocks Kerry.
