# Sea Slug (QUESTS10)

- Catalogue key 94, module `Native950QSeaSlug` (Native950QSeaSlug, Native950QSeaSlugTalk)
- Branch `q/sea-slug`, merged into `temp/quests10/repo` master; finished 3 Oct 2026 (resume session).
- Step-by-step stage mapping, ids and transcript sources are in the module's class javadoc; every id is name-checked in `verifyMore` and SHA-256 pinned in `resources/native950/quest-94-950.properties`.

## Stages
varp 2700, started 1, completed 12; the rowboat (3), the wall (9) and Kennith (11) are cache-pinned; the rest follow the quest order (module javadoc).

## NPC placement
Caroline, Holgart, Bailey and Kent stand already; Holgart on the platform/island, Kennith, Kent at home, eleven fishermen and 25 sea slugs are placed (community spawn list matching the OSRS pins; the RS3 wiki publishes none). Damp sticks and broken glass are the world item spawns.

## Rewards
Per the wiki (module REWARD); give-or-pend.

## Limitations
- The damp tinderbox refusal applies to every unlit torch lit on the platform (wiki), not only during the quest.
- Taking the damp sticks opens the area-loot window because the platform's ropes lie within seven tiles (live behaviour).

## Shared edits
Native950LightSources.light: the platform's damp-tinderbox line ("QUESTS10 sea-slug").

## Tests
`q_run sea-slug com.rs.game.player.client.Native950QSeaSlugAcceptance` (source: temp/quests10/out/gate-merged-all/Native950QSeaSlugAcceptance.log):

```
PASS Sea Slug: 1219 checks, 357 encrypted inputs, 17 in-memory save/relog rounds, 256 dialogue lines, 6 negative controls; every Quick-guide step walked on the platform in wiki order; edge rows: torch dropped with a full backpack, walked-away paste hand-over, owed reward claimed once, malformed rows
```

Regression: full acceptance batch on the merged tree; see `reports/quests10/QUESTS10-REPORT.md`.

## Needs a live in-game check
- The platform route with the lit torch, the wall kick and the crane rescue.
