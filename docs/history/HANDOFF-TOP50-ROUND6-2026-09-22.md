# Round 6 - authenticity survey and eleven streams (22 September 2026)

Working project only: `<project>`. `950OpenSource` is deliberately NOT refreshed
yet: the user asked to test this round live first, so the package gets a tested build. Entry #49 remains
DO NOT ATTEMPT.

## Why

The user asked for a survey of the whole project against the RS3 wiki and for work toward authenticity.
Their decisions (recorded in `temp/top50/R6-BRIEF.md` and memory): revision 950 is the current RS3 and the
wiki describes this cache exactly; the current wiki wins every contradiction; death follows the wiki rules
including overflow; teleport networks stay ungated until their quests exist; `;;nxt level` was used during
the live test.

- Survey: `SURVEY-AUTHENTICITY-2026-09-22.md` (50-goal table, mean authenticity 4.4/10, live-session
  diagnosis, 910 port census, round-6 plan). Band reports in `temp/top50/r6/survey/`.
- Coverage grading of the user's friend's list `C:\Users\developer\Desktop\rspsroadmap.txt` (412 items, used as
  a coverage reference only): 17.5% weighted, 34% of items with anything reachable, 12% mostly done, 0 fully
  matching the wiki. Per-item grades and evidence: `temp/top50/r6/rspsroadmap-grades.json`.

## What shipped (each stream implemented, then adversarially verified; reports under `Valthyron952/reports/r6-*`)

| Stream | Player-facing result |
|---|---|
| vitals | Life points regenerate (wiki 0.1%/6 s out of combat); respawn restores stats; respawn tile 3221,3219; office only when this death escrowed items; wiki kept-on-death table (29,622 ids); Death 8867 with Reclaim items; "Oh dear, you are dead!"; real Wilderness bounds; `;;nxt level` refuses Constitution < 10 |
| combatmath | Ordinary swing = the 2026 Basic Attack every 3 ticks in every mode (the wiki says Legacy's 230% window was removed in March 2026; Classic uses the same attack without adrenaline); every hit rolled in life points with exact-mean rounding; RS3 NPC->player hit chance (affinity x accuracy / armour rating); unarmed punches land; clear unarmed/gear refusals; ability queueing |
| npccombat | 105 wiki creature rows (Lumbridge goblins, rats, spiders, frogs, imps, cows, guards; Man max 8 LP, Chicken 15); wiki-placed 950 identities admitted; `maxHitLifePoints()`; Slayer table 905 -> 2,931 rows; Jacquelyn; dev Turael removed |
| drops | RS3 drop model (always, one main roll, tertiary, RDT) from the wiki for 1,242 creatures (88% of placements); one charm per kill; 2-minute public loot; wiki easy-clue sources |
| dialogue | GE clerk disconnect fixed (deferred route failures are contained); current wiki sections chosen (41 conversations, incl. the Duke); Hans's menu; "What are you selling?" opens shops (142); wiki-priced purchases (Karim's kebab); ten legacy 910 conversations replaced by transcripts |
| economy | 210 Convert-only shop rows remapped; "Free!" section with 53 per-player samples in 17 stores (tag 24); 27 1-coin rows withheld; wiki examine text; GE guide prices/limits loaded (data only) |
| worldnav | Climb top/bottom; 289 underground dead-end ladders refused; 31 stiles; GE tunnel; Wilderness wall with warning; 4 more fairy rings; spirit trees (ungated); prized dairy cow; all five mills; flax/potato/cabbage picking |
| quests | Ernest the Chicken and Gertrude's Cat end to end; shared completion (screen, quest points, jingle, wiki chat line) for all 9 quests |
| skillingfix | Portents of restoration (correct heal, 12 s cooldown, 50% rule); Defence cape revive; skillcape Boost reachable for the first time; Mining/Fishing cape perks; Daemonheim food and four skilling hazards were 10x; pet modifiers; Archie |
| systemsui | World-map World Select, Skybox and filters (tag 22), High Contrast; Friends Chat/Clan buttons reply; makeover armour refusals removed; dropped login/exit writes bound; clue Destroy via the retail box |
| deathrules | Wiki overflow (earlier stacks to overflow; beyond 50 the cheapest destroyed); reclaim fees from GE guide prices (escrow codec v4); never-kept items destroyed, drop-on-death items dropped; skulled Wilderness deaths drop items; Wilderness deaths respawn in Edgeville |

Integration on master: `Native950CombatUnits.npcMaxHitLifePoints` prefers `maxHitLifePoints()`; two stale
combat fixtures fixed (report `reports/r6-integ-2026-09-22.md`, no code defect); the session-admission worst
case re-measured with the two new quests (16 packets, 32x inside the bound); one quests/dialogue conflict in
the NPC handler chain resolved (quest claims, then dialogue claims, transcripts still last).

## Gates

- Acceptance after every merge (`temp/top50/r6/gates/`): baseline 148/153 -> final **168/168, 0 failed**
  (first fully green batch; the five programs failing since before round 1 are all fixed - two of them were
  wrong tests, not wrong code).
- Gradle: **248 suites, 2,442 tests, 0 failures, 2 pre-existing skips**.
- Official acceptance batch on the Gradle build: **168 passed, 0 failed**.
- EOL: 0 rewritten files across the round. **Tooling note:** `check-eol.sh` had silently checked nothing in
  rounds 2-5 (hard-coded baseline and branch prefix); it is now round-aware and fails on a missing branch.
- Cache preflight PASS on the deployed jar.
- Deployed jar SHA-256 `52304a7c459221fba15bc57e6123975fc3074b3c375bed43d4fb06c614f70880` (built = installed);
  lobby rebuilt; server PID 10556, client PID 5832 (22 Sep 17:59 local).

## Save format and rollback

Death escrow (feature tag 2) now writes codec v4 (long item values); v1-v3 still read. **A round-5 jar
cannot read a v4 field**, so rolling back needs the profiles from `implementation-backup/2026-09-22-r6-pre/`
as well as the jar. New tags: 22 systemsui (skybox/filters), 24 economy (free samples). Source rollback point:
scratch repo commit `029136b`; round-6 master is `1d5f4a1`.

## Live test

`LIVE-TEST-R6.md` - about 45 short steps with fixed/broken outcomes. Read `logs/server.out.log` first after
the session (it is decisive); keep it as `temp/top50/r6/live-session-<date>.log`.

## Known limits worth remembering

- Hitsplats still show multiples of 10 LP (a Man shows 0 or 10, never 1-8): the engine HP unit is 10 LP.
  Averages are exact. Moving the engine to 1 LP is the real fix (XL).
- Deferred with reasons in each report; the largest: GE trading (#32), boss/encounter framework (about 120 of
  the friend's items wait on it), instance rotations and multi-square instances, curse-book switching (built
  but unreachable), the Curtsy sequence, completion screen 1244, pet followers, achievements (#17).
- Follow-ups not yet done: withdraw content the wiki lists as removed (divine locations), and refresh
  `950OpenSource` after the live test (`temp/top50/r6/FOLLOWUPS.md`).
