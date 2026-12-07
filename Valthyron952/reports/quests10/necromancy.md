# Necromancy! (QUESTS10)

- Catalogue key 332, module `Native950QNecromancy` (Native950QNecromancy, Native950QNecromancyTalk)
- Branch `q/necromancy`, merged into `temp/quests10/repo` master; finished 3 Oct 2026 (resume session).
- Step-by-step stage mapping, ids and transcript sources are in the module's class javadoc; every id is name-checked in `verifyMore` and SHA-256 pinned in `resources/native950/quest-332-950.properties`.

## Stages
varbit 53549 (varp 10982 bits 0-6), started 5, completed 70; 10 is pinned (Angurvadal 30251); 15 office, 20 arrived, 25 dust, 30 focus, 35 candles, 40 glyphs, 45 repair, 50 ritual, 55 well, 57 talent tree seen, 60 trolls, 65 talent point, 67 lantern/ectoplasm, 70 complete. Flags per stage (mounds, candles, communes, trolls, gear handed over).

## NPC placement
Death, Lupe, Sostratus and Malignius are placed beside the Um ritual site (shown from 20 to 69); Angurvadal at the Draynor portal (stage 10); the tutorial's glyph/light spots, mounds and ghost trolls are private actors; Ted and Um's Malignius stand in the city table.

## Rewards
200 Necromancy XP (give-or-pend, owed claim at Malignius), death guard, skull lantern and 25 ectoplasm handed over in the story; Sostratus then gives the robes only.

## Limitations
- The ritual-selection and talent-tree interfaces are not bound: the pedestal places the tutorial focus directly and the Well of Souls offers its one talent through an option menu with the transcript's CONFIRM/CANCEL.
- Cutscenes (the sword, Rasial) are narrated as message boxes; Rasial and Hermod appear as private actors.
- The cache stores no tutorial spot layout: the glyph/light spots are clear tiles on a ring around the pedestal.
- Veteran rule: a character with Necromancy XP before starting the quest, Sostratus's kit already claimed, or a talent already learned keeps the ritual site and the full kit without the quest.

## Shared edits
Native950Rituals.starterKit: the kit follows the quest (veterans exempt) and is robes-only after it ("QUESTS10 necromancy"). Every Native950Necromancy*/AchievementNecromancy* acceptance passes or fails identically to master.

## Tests
`q_run necromancy com.rs.game.player.client.Native950QNecromancyAcceptance` (source: temp/quests10/out/gate-merged-all/Native950QNecromancyAcceptance.log):

```
PASS Necromancy!: 1210 checks, 404 encrypted inputs, 18 in-memory save/relog rounds, 354 dialogue lines, 7 negative controls; every Quick-guide step of Necromancy! through real inputs: the white portal's offer and the sword, Death's office, Rasial's visit, four mounds, the bones, four candles, two Commune I glyphs, the Elemental I repair, the makeshift communion, the Well of Souls, the death guard, both ghost trolls through native combat, Conjure Skeleton Warrior, the skull lantern, the ectoplasm and the completion; vetoed and full-backpack hand-overs, the owed reward, post-quest Ted and Sostratus, and the veteran rule
```

Regression: full acceptance batch on the merged tree; see `reports/quests10/QUESTS10-REPORT.md`.

## Needs a live in-game check
- A fresh character: the portal, the office, the tutorial and both trolls; a veteran character keeps using the ritual site.
