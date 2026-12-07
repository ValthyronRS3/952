# Legacy combat acceptance fixture corrections — 2026-09-29

Two failures in the broader ability regression run were stale acceptance assumptions. Production was inspected but not changed. Original acceptance sources are saved in `backups/ability-pass-ranged-magic-20260929/`.

## Melee hitmark bytes

`Native950MeleeCombat.applyPlayerStrike` marks the actual ordinary hit as `MELEE`. `Native950Hits.Entry.type` now selects current-cache involved/observer preference wrappers 133/150. Their default transforms remain direct definitions 0/14, as independently documented in `melee-rendering-950.md` and confirmed by the actual cache files read by `tools/ability-pass/LegacyCombatRegressionProbe.java`.

For the original fixture's capped ten-engine-HP (100 LP), noncritical hit, the probe captured:

| Viewer | Actual mask bytes |
| --- | --- |
| Involved player | `00 00 20 ff 80 85 64 00 00` |
| Observer | `00 00 20 ff 80 96 64 00 00` |

Only the two expected literals and their explanatory comment changed in `Native950MeleeFourthPassAcceptance.java`. The test still checks the real combat hit, actual-cache snapshot, distinct viewer styling, and complete independent byte literals.

## Ranged projectile timing

The original suite assumed damage occurred on launch. Current ordinary ranged combat prepares and launches `Native950CombatProjectiles.Flight` and applies the hit at its deadline. The independent `Native950Projectiles.Shot` geometry reports adjacent start/end client cycles 35/42, giving `ceil(42/30) = 2` server ticks. Actual trace:

- Ammunition debit / launches: ticks 1, 4, 7, 10.
- Damage: ticks 3, 6, 9, with no damage during the first two ticks.

`Native950RangedAcceptance.java` now independently checks both exact sequences for all four weapon cadence cases. Single-hit fixtures assert that no hit exists at launch or before the emitted shot's cycle deadline, then require exactly one hit at the deadline. Recovery still checks launch-time ammunition debit; the collector fixture waits until tick 12 to observe all four impacts.

The chinchompa fixture exposed the same timing assumption: its primary melee NPC walked from `(3250,3238)` to `(3254,3238)` while the projectile travelled; its nominal splash neighbour stayed at `(3250,3239)`. The trace proves the neighbour was outside the 3x3 at impact. The fixture now freezes the primary NPC for the short test, retaining the real projectile, real explosion, 90–110% splash assertion, outside-area exclusion, ammunition consumption, and detached-player retirement checks.

The ranged suite's printed limitation was corrected to remove its obsolete claim that projectiles/hit delay and abilities were absent; it now describes the base-weapon suite's coverage.

## Validation

Narrow compilation used Java 8 with the latest `Valthyron952/build/runtime-classpath.txt`, writing only to `tools/ability-pass/legacy-regression-classes`. Execution used Java 25, the fresh runtime classpath and that acceptance-only override directory, cwd `Valthyron952`, cache argument `../cache`.

| Acceptance | Result | Exit |
| --- | --- | --- |
| `Native950MeleeFourthPassAcceptance` | PASS 145 actual-cache checks | 0 |
| `Native950RangedAcceptance` | PASS 192 actual-cache checks | 0 |

Final logs: `ability-pass-validation-2026-09-29/Native950MeleeFourthPassAcceptance.log` and `ability-pass-validation-2026-09-29/Native950RangedAcceptance.log`. Independent trace and raw cache bytes: `../tools/ability-pass/legacy-regression-evidence.txt`. Sources frozen and root notified to include the two acceptance files in the final coordinated compile.
