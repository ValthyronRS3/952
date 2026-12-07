# Elemental Workshop I (QUESTS10)

- Catalogue key 37, module `Native950QElementalWorkshopI` (Native950QElementalWorkshopI, Native950QElementalWorkshopIRooms)
- Branch `q/elemental-workshop-i`, merged into `temp/quests10/repo` master; finished 3 Oct 2026 (resume session).
- Step-by-step stage mapping, ids and transcript sources are in the module's class javadoc; every id is name-checked in `verifyMore` and SHA-256 pinned in `resources/native950/quest-37-950.properties`.

## Stages
varp 2675 is a bit field: bit 1 started, bit 20 complete (client script 2193 tests those bits); machinery bits 3/4/5/7/9 drive the water controls, wheel, furnace and bellows multilocs. Server-only facts live in flags.

## NPC placement
Elemental rocks 4911 stand in the world table; the earth elemental 4910 is summoned privately; stairs 3415/3416 use the object-navigation rows.

## Rewards
5,000 Crafting and 5,000 Smithing XP, the elemental shield; give-or-pend.

## Limitations
- Varbits 13255/13259/13262-13264 have no verifiable consumer and are not written.

## Shared edits
None.

## Tests
`q_run elemental-workshop-i com.rs.game.player.client.Native950QElementalWorkshopIAcceptance` (source: temp/quests10/out/gate-merged-all/Native950QElementalWorkshopIAcceptance.log):

```
PASS Elemental Workshop I: 1088 checks, 132 encrypted inputs, 19 in-memory save/relog rounds, 17 dialogue lines, 5 negative controls; bookcase (no space/found/carried/lost key), Cut-open refused before the start, wall shut without the key; Read: Not Right Now, walked-away answer, requirement gate, Accept (varp 2675 bit 1 = client status script 2193's 'started'), book text; Cut-open (+ full backpack drop, knife); wall opened with the key and walked through both ways, stairs down/up (navigation rows), first-descent remark once; controls/lever (gates reset, wheel starts, stale control form refused); leather once, needle, empty crate; bellows lever before fix, fix refused without thread/needle, fixed, stale Fix form refused, pumping; rock mined into a private earth elemental (hidden rock for its owner only) killed through native combat, ore + rock dropped; stone bowl, lava trough, furnace lit, coal refused, ore smelted with 4 coal (+7.5 XP); workbench refused without book/hammer, vetoed smith all-or-nothing, shield completes the quest (bit 20, 0 -> 1 QP, 5,000 Crafting + 5,000 Smithing XP); shield wield refused before, worn after; post-quest storage (bowl, thread), second elemental/bar/shield without the book; XP-locked completion owed then paid once; not-hot-enough furnace; malformed rows; 7 item boxes answered with 1189:20
```

Regression: full acceptance batch on the merged tree; see `reports/quests10/QUESTS10-REPORT.md`.

## Needs a live in-game check
- The Seers' house bookcase, the workshop machinery, smelting and smithing the shield.
