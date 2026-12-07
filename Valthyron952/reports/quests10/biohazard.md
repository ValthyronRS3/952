# Biohazard (QUESTS10)

- Catalogue key 21, module `Native950QBiohazard` (Native950QBiohazard, Native950QBiohazardDialogue)
- Branch `q/biohazard`, merged into `temp/quests10/repo` master; finished 3 Oct 2026 (resume session).
- Step-by-step stage mapping, ids and transcript sources are in the module's class javadoc; every id is name-checked in `verifyMore` and SHA-256 pinned in `resources/native950/quest-21-950.properties`.

## Stages
varp 2535, started 1, completed 16; no cache morphs; flags only at the errand-boy stages (which vial each boy carries).

## NPC placement
Plague City's Elena, Jerico, Omart, Kilron and the Ardougne NPCs are shared; Plague City's post-quest lines stay (Edmond covered). Mourners and HQ doors are Plague's End multi-forms at their default value.

## Rewards
3 quest points, 1,250 Thieving XP, training-camp and West Ardougne gate access; an owed reward is claimed at King Lathas, who then continues with his post-quest lines.

## Limitations
- The watchtower fence has no walkable face on the 950 map (floor decoration on both sides): it is used from the open row south of it (2559,3300).

## Shared edits
Generic quest teleport signal: ControlerManager.magicTeleported -> Native950QuestRegistry.afterTeleport -> Native950QuestHooks -> Native950QuestModule.afterTeleport ("QUESTS10 biohazard"). Uses the waterfall-quest approachItem hook (branch merged q/waterfall-quest).

## Tests
`q_run biohazard com.rs.game.player.client.Native950QBiohazardAcceptance` (source: temp/quests10/out/gate-merged-all/Native950QBiohazardAcceptance.log):

```
PASS Biohazard: 2084 checks, 656 encrypted inputs, 24 in-memory save/relog rounds, 476 dialogue lines, 9 negative controls; Elena (Plague City gate, decline, requirement gate, Accept), Jerico, cupboard bird feed (held/banked), pigeon cage, Omart, the fence and the pigeons, Omart's rope ladder + Kilron both ways, rotten apple via the fence into the stew, Nurse Sarah, box gown (full backpack), HQ door (locked / no gown / doctor), inner door + stairs + upstairs door walked, mourner talk -> fight -> key, cage gate + key, crate, lodestone home, Elena's vials (full backpack), sample destroyed by a teleport + replaced, chemist (sample confiscated twice, touch paper, again), errand boys right/wrong/twice, Varrock gate search confiscating a vial, inn returns (full backpack drop), Guidor's wife + door (priest gown), Guidor (missing paper, test), Elena, King Lathas with XP locked (owed, claimed), 3 QP, gate + camp unlocks, post-quest lines, Plague City's Edmond, 6 malformed rows, relog after every stage
```

Regression: full acceptance batch on the merged tree; see `reports/quests10/QUESTS10-REPORT.md`.

## Needs a live in-game check
- The pigeons at the watchtower, the mourner HQ, the Varrock gate search.
