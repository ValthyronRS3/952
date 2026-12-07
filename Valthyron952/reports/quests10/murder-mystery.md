# Murder Mystery (QUESTS10)

- Catalogue key 78, module `Native950QMurderMystery` (Native950QMurderMystery, Native950QMurderMysteryDialogue, tests/modern947/Native950QMurderMysteryTest)
- Branch `q/murder-mystery`, merged into `temp/quests10/repo` master; finished 3 Oct 2026 (resume session).
- Step-by-step stage mapping, ids and transcript sources are in the module's class javadoc; every id is name-checked in `verifyMore` and SHA-256 pinned in `resources/native950/quest-78-950.properties`.

## Stages
varp 2364, started 1, completed 2; everything between is flags: bits 0-2 the murderer (random at the start, saved, so stable across relogs; tests pin it), 3 salesman, 4-9 asked, 10 proof, 11 thread, 12 handed.

## NPC placement
Guard 812, servants 806-811, gossip 813 and the poison salesman 820 already stand. The six Sinclairs (814-819) stood nowhere; they are placed on the King's Ransom multi-NPC pins and drawn per viewer like the multi-NPC table. The study window is multiloc 26123 (smashed 26110).

## Rewards
2,000 coins and 1,406 Crafting XP; give-or-pend.

## Limitations
- The criminal's dagger and pungent pot are the world item spawns, drawn and taken only while the viewer's quest runs.

## Shared edits
None.

## Tests
`q_run murder-mystery com.rs.game.player.client.Native950QMurderMysteryAcceptance` (source: temp/quests10/out/gate-merged-all/Native950QMurderMysteryAcceptance.log):

```
PASS Murder Mystery: 1430 checks, 395 encrypted inputs, 16 in-memory save/relog rounds, 286 dialogue lines, 3 negative controls; Bob: crime scene, red thread, Bob/Carol/David barrels via the real stairs, flour + flypaper prints, gossip, salesman, the beehive lie, completion with 2,000 coins + 1,406 Crafting XP; Elizabeth: blue thread lost and re-found, fountain lie, partial-evidence answers, a vetoed reward owed then claimed once; malformed rows held; the default murderer pick spans the suspects
```

Regression: full acceptance batch on the merged tree; see `reports/quests10/QUESTS10-REPORT.md`.

## Needs a live in-game check
- Start at the Sinclair Mansion guard, investigate, hand the evidence over; relog mid-quest and confirm the same murderer.
