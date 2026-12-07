# Gunnar's Ground (QUESTS10)

- Catalogue key 17, module `Native950QGunnarsGround` (Native950QGunnarsGround, Native950QGunnarsGroundDialogue, Native950QGunnarsGroundLamp, tests/modern947/Native950QGunnarsGroundTest)
- Branch `q/gunnars-ground`, merged into `temp/quests10/repo` master; finished 3 Oct 2026 (resume session).
- Step-by-step stage mapping, ids and transcript sources are in the module's class javadoc; every id is name-checked in `verifyMore` and SHA-256 pinned in `resources/native950/quest-17-950.properties`.

## Stages
varbit 9188 (varp 2111 bits 0-7), started 5, completed 100; 5/10/15/20/25/30/35/40/45/46/47/50/55/60/100 one per Quick-guide step (module javadoc). Sibling varbits 9190-9197 are published from the stage (Dororan/Gudrun/Kjell/Gunthor forms, signposts, 9195 the jewellery state).

## NPC placement
Standing NPCs reused (barbarian table 1175/2865/2873/2877/3090, Edgeville Jeffery 3323, Varrock manor 2651); the children nobody stands (2647, 2867, 2870, 2874, 2878) are placed per viewer on their multi-NPC parents' tiles.

## Rewards
300 Crafting XP, the antique lamp (own lamp handler), swanky boots; give-or-pend.

## Limitations
- The poem-writing interface is not decoded: the three-word poem is chosen through an honest dialogue-driven equivalent (words 45/46/47 stages).

## Shared edits
None.

## Tests
`q_run gunnars-ground com.rs.game.player.client.Native950QGunnarsGroundAcceptance` (source: temp/quests10/out/gate-merged-all/Native950QGunnarsGroundAcceptance.log):

```
PASS Gunnar's Ground: 1589 checks, 567 encrypted inputs, 21 in-memory save/relog rounds, 482 dialogue lines, 3 negative controls; every Quick-guide step through real inputs (Jeffery's chooser, Engrave with the tool-belt chisel, Gunthor, the poem game, the recital scene), the per-viewer village and manor, the completion and give-or-pend, the lamp, Dororan's jewellery and achievement 2163, the shared owners
```

Regression: full acceptance batch on the merged tree; see `reports/quests10/QUESTS10-REPORT.md`.

## Needs a live in-game check
- The whole quest at Barbarian Village and Edgeville; the signposts read "Gunnarsgrunn" afterwards.
