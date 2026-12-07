# Melee approach oscillation — reproduced and fixed

The reported boss/player back-and-forth loop was **reproduced in the native movement engine** and fixed. The earlier boss presentation/mechanics pass did not contain a regression for this reciprocal approach defect.

## Reproduction and cause

The original `Native950BossCombat.move` asked the NPC to follow the player's current position and then asked the player to approach the NPC's current footprint. Both actors consumed those independently planned routes in the same movement pass. At a two-tile gap both stepped toward the same space. The next pass found overlapping footprints and made both step apart, repeating indefinitely. At a three-tile gap they briefly reached valid contact, but the boss retained its queued follow steps and walked under the player on the next tick.

Read-only cache2721/build950.1 reproduction used actual `LiveAccess`, `RouteFinder`, `Entity.processMovement`, `NPC.processNative950Movement` and boss combat phases. NPC identities/footprints were read from the cache: Goblin12353/1tile, General Graardor6260/3tiles, Corporeal Beast8133/5tiles. Harmless disposable combat profiles/default encounter callbacks isolated pursuit from boss specials. They were not mocks of movement, reach or routefinding.

Original traces: `tools/ability-pass/melee/approach-baseline.log`. Example Graardor at an east-side gap2, relative to initial NPC origin:

| Tick | Player | NPC southwest anchor | Result |
|---|---|---|---|
| 0 | (3,0) | (1,0) | Player inside3x3NPC footprint |
| 1 | (4,0) | (0,0) | Both step apart; outside melee reach |
| 2 | (3,0) | (1,0) | Overlap again |
| 3–17 | Repeats | Repeats | No stable attack contact |

All24 initial trace cases (three sizes, four starting gaps, two player preference settings) showed continuing oscillation. The permanent regression additionally sets the actual `Entity` run flag and exercises genuine walking/running on both actors.

## Production changes

- `Native950BossCombat.move`: clear the NPC's stale engine follow route when it reaches its target. Encounter-owned movement (`move` returning true) retains ownership of its queue.
- New `Native950CombatApproach.reserveContact`: after both engine routes are planned, predict this tick's one/two-step destination. If the NPC's moving footprint would cover the player's destination, the NPC yields for that tick so the player's approach finishes against a stationary target. Otherwise both retain their routes. The forecast follows `Entity.processMovement`'s representable-running-direction rule, including stopping after one step at a90-degree turn.
- One call in ordinary `Native950MeleeCombat` retaliation movement applies the same contact reservation to ordinary reciprocal pursuit. No combat damage blocks, attack ranges, map collision, pathfinder, scripted boss movement, teleport or account state were changed by this fix.

The fix keeps weapon reach rules and the boss's own melee/ranged reach. It does not make bosses stationary or stop pursuit of a player who manually walks away. Backups of both edited existing source files are in `tools/boss-approach-loop/backups/`.

## Validation

`Native950BossApproachAcceptance` passed **137scenarios,55,581checks,2,688real movement/combat ticks and15,639encrypted native packets**. Log: `tools/boss-approach-loop/native-acceptance.log`.

Coverage:

- Cache-authored1x1,3x3and5x5NPC footprints, four genuine player/NPC walking/running combinations, gaps2/3/7, east/north/diagonal approaches.
- No overlap during opposing approach; both actors reach melee range; final attack tiles remain stable for the last10ticks; player continues damaging the NPC and retains combat ownership.
- Ordinary retaliating NPCs use the same correction.
- Boss pursues a manually retreating player and settles again after an Attack reengagement.
- Ranged boss retains its position while the melee player closes to weapon range.
- Script-owned NPC walking remains intact.
- Recovery from an existing overlapping footprint.
- A running90-degree turn predicts the actual first-step destination, preventing a less obvious overlap after a corner.
- Actual player/NPC frames are composed and passed through the native ISAAC transport with independent opcode/length decoding; disposable actors and channels are cleaned up.

**Negative control:** compile the backed-up pre-fix `Native950BossCombat` and `Native950MeleeCombat` into a separate directory and run the same permanent regression with those classes first. It fails at the first scenario/tick with `no opposing-step overlap 12353 size=1 run=false/false gap=2 direction=1,0 boss=true tick=0`. Log: `tools/boss-approach-loop/negative-control.log`. This establishes that the regression detects the original defect.

Existing `Native950MeleeAcceptance` also passed: **444owner-thread ticks,1504parsed encrypted frames**, covering ordinary combat/respawn, approach, manual-walk pursuit/retaliation, exact-home return and actual map-wall isolation. Log: `tools/boss-approach-loop/existing-melee-acceptance.log`.

Compilation was isolated Java8, with the current shared ability classes and runtime dependency classpath. Execution used Java25, cwd `Valthyron952`, source resources first, then `tools/ability-pass/melee/classes`, then `build/runtime-classpath.txt`; argument `<project>\cache`. Negative control additionally prepends `tools/boss-approach-loop/baseline-classes`. No global build, server restart or deployment was performed by this subtask.

These results establish the server movement/state and encrypted-frame behavior. They do not claim live-client visual observation or that every boss's scripted forced movement was individually replayed. The shared engine pursuit path implicated in the reported melee loop is covered directly.
