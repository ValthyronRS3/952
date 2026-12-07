# Waterfall Quest (QUESTS10)

- Catalogue key 50, module `Native950QWaterfallQuest` (Native950QWaterfallQuest, Native950QWaterfallQuestTalk)
- Branch `q/waterfall-quest`, merged into `temp/quests10/repo` master; finished 3 Oct 2026 (resume session).
- Step-by-step stage mapping, ids and transcript sources are in the module's class javadoc; every id is name-checked in `verifyMore` and SHA-256 pinned in `resources/native950/quest-50-950.properties`.

## Stages
varp 2353, started 1, completed 10: 1 started, 2 met Hudon, 3 read the book, 4 Golrie's pebble, 5 tomb opened, 6 in the waterfall, 7 chalice chamber (flags 0-17 = the 18 pillar runes), 8 runes placed, 9 amulet on the statue, 10 complete. No cache morphs on varp 2353.

## NPC placement
Almera, Hudon and Hadley stand in the tables; Golrie is placed once in his cell (RS3 dungeon copy, mapID 363). Only the current copies of the Gnome Village Dungeon and the chalice chamber are answered.

## Rewards
13,750 Attack and Strength XP, 2 gold bars, 2 diamonds, 40 mithril seeds; give-or-pend (an owed treasure is taken from the chalice).

## Limitations
- The 950 map splits the land mound at 2512,3475 (river tile), so the rope is thrown at the rock from wherever the raft landed (no walk to the mound's south end).
- Glarial's tomb's restricted items are approximated from cache facts (equip slots, armour param, summoning) plus the wiki's named items.
- "You need 5 free backpack spaces to carry the treasure." is not a quoted line (the wiki gives none).

## Shared edits
Native950QuestModule.reachesNpc/approachItem + Native950QuestHooks dispatchers; Native950Interactions: dialogueNpcAvailable keeps a conversation within a module's approach range, npc route uses a fixed tile when reachesNpc, item-on-object walks to approachItem's stand tile. All marked "QUESTS10 waterfall-quest". (This session also restored 34 line endings the agent had flipped in Native950Interactions.)

## Tests
`q_run waterfall-quest com.rs.game.player.client.Native950QWaterfallQuestAcceptance` (source: temp/quests10/out/gate-merged-all/Native950QWaterfallQuestAcceptance.log):

```
PASS Waterfall Quest: 1630 checks, 300 encrypted inputs, 17 in-memory save/relog rounds, 121 dialogue lines, 9 negative controls; every Quick-guide step of Waterfall Quest through real inputs from Almera to the Chalice of Eternity, Hudon over the river, Golrie's cell, Glarial's tomb gate on combat items, the rope route, 18 pillar runes, the floods and the owed treasure
```

Regression: full acceptance batch on the merged tree; see `reports/quests10/QUESTS10-REPORT.md`.

## Needs a live in-game check
- Hudon from the land mound, the rope route over the falls, the chalice finale.
