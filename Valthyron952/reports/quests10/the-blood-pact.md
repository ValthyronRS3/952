# The Blood Pact (QUESTS10)

- Catalogue key 170, module `Native950QTheBloodPact` (Native950QTheBloodPact, Native950QTheBloodPactWorld, Native950QTheBloodPactTalk)
- Branch `q/the-blood-pact`, merged into `temp/quests10/repo` master; finished 3 Oct 2026 (resume session).
- Step-by-step stage mapping, ids and transcript sources are in the module's class javadoc; every id is name-checked in `verifyMore` and SHA-256 pinned in `resources/native950/quest-170-950.properties`.

## Stages
varbit 10826 (varp 2334 bits 0-5), started 10, completed 60; cache-pinned 0/10-11/55 (Xenia 11476), 60 (Xenia 9634, Wizard Ilona 16174, the inscription stairs); dungeon stages 12-42 chosen where Xenia is hidden (module javadoc). Flags: which cultists were spared, the lamp rubbed.

## NPC placement
Xenia 11476 stands in the Lumbridge table; post-quest Xenia 9634, rescued Ilona, tied Ilona and Wizard Ilona are placed per viewer; Xenia below ground and the three cultists are private actors. The tomb doors and spear walls (not in the cache map) are placed for everyone; the winch lowers the spear walls for 100 ticks.

## Rewards
The Combat XP lamp (100 XP in Attack, Defence, Strength, Ranged and Magic) and the cultists' weapons; missing weapons and an unrubbed lost lamp are returned by Xenia.

## Limitations
- Caitlin is fought across the chasm: the combat owner now walks a ranged or magic attacker to the nearest reachable tile in range with a clear shot (shared edit below); the acceptance attacks from the gallery doorway, 8 tiles away.
- The transcript names no weapons left by Reese; his sword and off-hand are left on his tile like the other cultists' weapons (Xenia returns them otherwise).
- Wizard Ilona's "spared" line is used when both Kayle and Caitlin were spared; otherwise the elemental-spells line.
- Camera cuts and fades are narrated as message boxes.

## Shared edits
Native950MeleeCombat: Access.approachRange + LiveAccess implementation and attackRange(); used where the contact-side approach fails ("QUESTS10 the-blood-pact"). Melee and reachable targets keep the old path.

## Tests
`q_run the-blood-pact com.rs.game.player.client.Native950QTheBloodPactAcceptance` (source: temp/quests10/out/gate-merged-all/Native950QTheBloodPactAcceptance.log):

```
PASS The Blood Pact: 964 checks, 236 encrypted inputs, 12 in-memory save/relog rounds, 175 dialogue lines, 7 negative controls; every Quick-guide step of The Blood Pact through real inputs: Xenia's offer and questions, the entrance scene, Xenia following below, Kayle's arrow and the bronze dagger, Kayle defeated and killed, the chargebow, the tomb door, Caitlin defeated across the chasm, the winch, Caitlin spared, the staff, the west stairs, Reese challenged, defeated and killed, Ilona untied, the finale's swords and the full-backpack lamp, the lamp's 500 XP, post-quest Xenia and Wizard Ilona, the inscription shortcut, relogs, refusals and malformed rows
```

Regression: full acceptance batch on the merged tree; see `reports/quests10/QUESTS10-REPORT.md`.

## Needs a live in-game check
- The full dungeon with Xenia following; Caitlin attacked from the gallery doorway; the finale at the graveyard.
