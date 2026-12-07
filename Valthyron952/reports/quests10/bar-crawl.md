# Bar Crawl (miniquest) (QUESTS10)

- Catalogue key 279, module `Native950QBarCrawl` (Native950QBarCrawl, Native950QBarCrawlBars, tests/modern947/Native950QBarCrawlTest)
- Branch `q/bar-crawl`, merged into `temp/quests10/repo` master; finished 3 Oct 2026 (resume session).
- Step-by-step stage mapping, ids and transcript sources are in the module's class javadoc; every id is name-checked in `verifyMore` and SHA-256 pinned in `resources/native950/quest-279-950.properties`.

## Stages
varbit 43792 (varp 2748 bits 0-1): 0 not started, 1 started (card handed out), 2 complete. The ten signatures are flags bits 0-9 (server-only: the varp's sibling varbits have no cache consumer).

## NPC placement
Barbarian guard 384 at the outpost entrance owns its conversation. The ten bartenders are the standing NPCs of the city tables; the quest adds one chooser topic ("I'm doing Alfred Grimhand's Barcrawl.") so their ordinary Talk/Trade stays theirs (Zembo is also shared with Pirate's Treasure: covered).

## Rewards
Access to the Barbarian Outpost and its agility course: the outpost gate 2115/2116 passes inward only after completion (outward always). The completion state is the normal quest row, readable by later quests.

## Limitations
- Bartenders 733/11707 have no transcript: the barcrawl topic opens directly with their greeting.
- Per the standing decision, the outpost gate was ungated until this miniquest existed; it is now gated per the wiki.

## Shared edits
None.

## Tests
`q_run bar-crawl com.rs.game.player.client.Native950QBarCrawlAcceptance` (source: temp/quests10/out/gate-merged-all/Native950QBarCrawlAcceptance.log):

```
PASS Bar Crawl (miniquest): 1071 checks, 267 encrypted inputs, 18 in-memory save/relog rounds, 198 dialogue lines, 3 negative controls; guard start (money, decline, forced requirement refusal, Accept), card Read, all ten bars in Quick-guide order with backpack/pouch/mixed payments and every drink's effect, too-poor and vetoed payments, lost and banked card, Zembo shared with Pirate's Treasure, the bartenders' own conversations before/during/after, outpost gate refused before and passed after completion (outward always), completion with a full backpack, relog after every signature
```

Regression: full acceptance batch on the merged tree; see `reports/quests10/QUESTS10-REPORT.md`.

## Needs a live in-game check
- Talk to the barbarian guard, sign the card at all ten bars, return and walk through the outpost gate.
