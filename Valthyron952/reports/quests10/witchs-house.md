# Witch's House (QUESTS10)

- Catalogue key 109, module `Native950QWitchsHouse` (Native950QWitchsHouse, Native950QWitchsHouseDialogue)
- Branch `q/witchs-house`, merged into `temp/quests10/repo` master; finished 3 Oct 2026 (resume session).
- Step-by-step stage mapping, ids and transcript sources are in the module's class javadoc; every id is name-checked in `verifyMore` and SHA-256 pinned in `resources/native950/quest-109-950.properties`.

## Stages
varp 2276, started 1, completed 7 (Harvey's multi-NPC 24812 switches at 7): 2 garden door unlocked, 3 shed unlocked, 4 fighting (flags = form 0-3), 5 defeated, 6 ball taken.

## NPC placement
Harvey-with-ball placed once; Nora T. Hagg from the Taverley table patrols the garden lane with a line-of-sight catch.

## Rewards
6,325 Constitution XP; give-or-pend (claimed at Harvey).

## Limitations
- Armoured gloves hit for 120 / Lunar 150 / Ice 190 at the gate per the wiki: a low-level character can die there.
- The mouse hole and witch glyph are Grim Tales variables: drawn in their default form.

## Shared edits
None.

## Tests
`q_run witchs-house com.rs.game.player.client.Native950QWitchsHouseAcceptance` (source: temp/quests10/out/gate-merged-all/Native950QWitchsHouseAcceptance.log):

```
PASS Witch's House: 1081 checks, 170 encrypted inputs, 14 in-memory save/relog rounds, 51 dialogue lines, 2 negative controls; Harvey's start and refusals, the plant's key and the front door, the cellar's crates (RNG pinned), the electrified gate (bare, armoured, leather), the cupboard's magnet, cheese on the drawn mouse-hole form, the magnet on the mouse, the garden door, Nora catching a player in front of her (shed key lost) and the hedge route behind her back, the fountain's key, the shed, the four shapeshifter forms through native combat (glare, relog restart), the ball kept through a catch, completion with 6,325 Constitution XP, the XP-locked owed claim, post-quest Harvey and re-locked doors, malformed rows
```

Regression: full acceptance batch on the merged tree; see `reports/quests10/QUESTS10-REPORT.md`.

## Needs a live in-game check
- Nora's patrol and the hedge route, the four shapeshifter forms.
