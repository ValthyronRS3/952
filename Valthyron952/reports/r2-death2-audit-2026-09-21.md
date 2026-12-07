# TOP50 #7 Death mechanics - round 2 audit (stream death2, 21 September 2026)

Branch `r2/death2`, baseline `bf168e8` (the merged, deployed tree). The specification for this round is the
"Remaining gaps and local approximations (stated)" section of `reports/top50-death-2026-09-20.md`, plus the
round prompt. The user's instruction for this round excludes new quest content.

## What the baseline already delivers (verified present in this worktree, must stay green)

- `Native950Gravestones` - the interactive grave-marker family 6565/6566/6567 at the death tile through
  `Native950World.addAuthoredNpc`, with the 175/100/50 tick stages, Inspect/Repair/Bless routing through
  `Native950Interactions.npcSkill`, and the owner's paged retrieval dialogue.
- `Native950DeathLedger` - feature tag 2, codec version 2: durable escrow with `Native950ItemState` per row,
  atomic `reclaim`/`release`, the `max(100, value*amount/1000)` fee, keep counts 3/+1/0.
- `Native950DeathPolicy` - the single `isSafeDeath`/`safeDeathReason` point and the gravestone degradation
  arithmetic (10%/20% by level-90 tier, 7,200-charge augmented drain).
- `Native950LifeSigns` (tag 16) and `Native950Portents` - the life/restoration machinery this round reuses.

## (a) Defects found in the baseline

1. **`Native950Gravestones.interact` repair can jump two forms.** `if (ticks > COLLAPSING_AT && form ==
   COLLAPSING) reform(BROKEN); if (ticks > BROKEN_AT) reform(MARKER);` runs both statements, so a repair on a
   collapsing grave removes and re-adds the authored NPC twice in one tick. Harmless today (the second
   `reform` supersedes the first) but it burns two authored-roster slots transiently and publishes two NPC
   spawns for one action. Fixed to a single transition.
2. **Marker identity was recorded as an approximation.** The report calls the 6565 family "the cache's own
   interactive Grave marker family, not the Memorial plaque model". It is now provable that 6565 *is* the
   default Memorial plaque's interactive form: NPC 6565 carries param 356 = 175, the wiki's 1:45 Memorial
   plaque duration, and it is the only 1:45 family that enum 1098 (tier -> intact NPC) does not list. This is
   evidence, not a defect, but the report's wording understated what the cache proves.
3. **`keepCount` has no room for the documented protection effects** and no hard cap, so the wiki's "up to
   five items" ceiling was unenforceable.

## (b) Missing content the framework can support (this round's work)

| # | Gap from the previous report | Cache/wiki evidence found | Decision |
|---|---|---|---|
| 1 | Overflow storage (second death, 10x cost, 50-item cap) | wiki `Death_(mechanic)` "From Death"; client interface 1626 component 82 `opBase="Overflow"`, script 17088 "Overflow Storage"/"Reclaim items from overflow." | Implement on tag 2 (codec version 3, per-row flag byte) |
| 2 | Gravestone tiers and discounts | enums 1098 (tier -> intact NPC), 1099 (name), 1100 (description), 1101 (cost); NPC param 356 = initial duration in 1/100 minutes; script 687's switch table = claim reduction per tier | Implement tiers 0-3 (the only ones whose quest requirement exists in this tree), purchase from Father Aereck (NPC 456) after The Restless Ghost |
| 3 | Signs/portents of item protection, powder, fury shark, god-book charge, Death's deal, signs of respite | see the report's citation table | Implement each; `Powder of protection` (52802) is re-scoped - it is a protection-*prayer* damage buff, not an item-protection effect |
| 4 | "Items Kept on Death" preview | interface **1626** identified with real cache evidence (97 components; tabs Overview/Death Preview/Overflow/Dangerous PvP; Reclaim/Destroy/Confirm ops; inv 930; varps 5433, 10745; varbits 28114-28119, 1675, 52406) | Identify + pin the evidence; expose the information through the verified chatbox. The interface is NOT bound: which varbit value selects which tab, and whether inv 930 carries kept or lost rows, are still inference |
| 5 | Gravestone client surfaces | on-screen timer is script **17114** -> **17116** -> interface **1483** components 1/4/5/6/9/10, sprite 24190, label "Time until gravestone collapses", driven by **var domain 2 id 815** | Restate as unbound with the evidence: domain 0 is proven to be varplayer (comp 76 varpTransmit 10745 == script 17085's `getvar 2750720`), so domain 2 is a client var, and this tree's `Native950ActionRouter.IdMapAdapter.varc()` returns -1 for every id by documented policy |
| 6 | Fees are cache values; logout policy; bless/repair animations; 72-hour window | - | Restate precisely in the report |
| 7 | Death's Office | instance; `REBUILD_REGION` refused | Restate the dependency; not attempted |

## (c) Out of reach, and why

- **Death's Office** needs `REBUILD_REGION`, refused as unverified. Unchanged.
- **Gravestone tiers 4-13** (Font of Life, Stele, the six symbols, Ancient symbol, Angel of Death, Royal
  dwarven) require The Giant Dwarf / King of the Goblins / Temple of Ikov / Desert Treasure / King of the
  Dwarves. None exists in this tree and the user excluded new quest content this round. The cache rows, NPC
  ids and durations are pinned anyway so a later quest stream only has to raise the availability gate.
- **Tiers 14-15** (Icthlarin/Amascut statues) need Noumenon Favour or spooky tokens: no event currency exists.
- **Blasidar the sculptor** (the Keldagrim gravestone shop) needs The Giant Dwarf: same reason.
- **Hoarding perk** (+1 kept item) is an Invention perk; `Native950InventionGizmos` rolls perks but no perk is
  read back as an active effect anywhere in this tree, so the Hoarding contribution has no state to read.
- **Reaper points** do not exist in this tree, so Death's deal is purchasable only for the 250 slayer points
  the wiki's second price names (`player.getSlayerPoints()` exists).
- **The gravestone loot-box interface, hint icon and world-map marker** remain unbound (see (b) 5).
