# World-object navigation: current cache 2721 (29 September 2026)

Implemented three corrections in the native interaction path. No server restart or deployment was performed.

## Changes and evidence

1. **The Climb dialogue now uses the same direction-specific handler as right-click Climb-up/Climb-down.** Previously `Native950ObjectNavigation.climbBoth` called the generic same-tile plane change directly, bypassing validated destination rows. On the real Lumbridge middle staircase 36774, approaching from `(3205,3209,1)` and choosing up incorrectly landed at `(3205,3209,2)`, whereas its validated up option lands at `(3206,3208,2)`. Both directions on staircase 36774 and the opposite castle staircase 36777 are now tested from alternate reachable approach tiles. Stale-object/reach/origin checks and cancel behaviour remain in place. No destination coordinates were added.

2. **Leaving Armadyl's Eyrie across the deep chasm now works through the boss owner.** `Native950BSysGwd1Dungeon` intercepted the navigation table and used `(2872,5278,0)` as the return destination. That tile is clipped in the current cache, so the existing complete navigation acceptance failed on the return trip. The boss owner now delegates this exact chasm to `Native950ObjectDestinations`, sharing the already validated north `(2872,5280,0)` and south `(2872,5272,0)` banks, side selection, approach, and requirements. Entry remains base Ranged 70; a boosted base-69 player is refused; exit at base level 1 succeeds.

3. **The four Mining Guild entrance ladders accept visible Mining boosts.** A new explicit `boostedskill:<skill>:<level>` requirement reads the player's current visible skill level. Only the four placement-specific ladder 2113 rows opt into `boostedskill:mining:60`; the God Wars requirement remains base-only `skill:ranged:70`. Base 59/current 59 refuses entry; base 59/current 60 permits it. Parser and offline validator understand the new requirement. Only the navigation table checksum was refreshed; existing definition pins are unchanged.

RS3 Wiki sources read on 29 September 2026:

- [Lumbridge Castle](https://runescape.wiki/w/Lumbridge_Castle): castle floors and spiral stairs; its update history documents the direct top/bottom-floor options. Exact placement and arrival geometry come from the current cache and the existing validated table, not inferred Wiki coordinates.
- [Armadyl's Eyrie](https://runescape.wiki/w/Armadyl%27s_Eyrie): entry requires Ranged 70 and does not accept boosts. The exact bank coordinates are current-cache evidence and match the earlier ObjectHandler/table mapping.
- [Temporary skill boost](https://runescape.wiki/w/Combat_boost): specifically gives drinking dwarven stout to enter the Mining Guild as a use of a temporary boost.
- [Mining](https://runescape.wiki/w/Mining_critical_hit): Mining Guild level 60 requirement is explicitly boostable. These two Wiki URLs are the indexed aliases returned by the source lookup.

## Current-cache facts

`NavigationDefsProbe` and `NavigationValidate survey` were run against the root `cache` directory, not an older dump:

| Object | Actual placement / menu | Relevant map evidence |
|---|---|---|
| 36774 Staircase | `(3204,3207,1)`, type 10, rotation 3; `Climb / Climb-up / Climb-down` | `(3205,3209,1)` and `(3206,3208,1)` are free, zero-route approaches; the table's destination is `(3206,3208,0 or 2)` |
| 36777 Staircase | `(3204,3229,1)`, type 10, rotation 1; same menu | `(3205,3228,1)` and `(3206,3229,1)` are free, zero-route approaches; the table's destination is `(3206,3229,0 or 2)` |
| 75463 Deep chasm | `(2872,5276,0)`, type 10, rotation 0; `Cross` | Old return y=5278 is blocked; banks y=5280 and y=5272 are free |
| 2113 Ladder | Four placements around `(3019,3339,0)` | Current-cache exact placements and landings remain unchanged; only their boost policy changed |

Added `Valthyron952/tools/navigation/NavigationCurrentCacheAudit.java`. It checks every shipped table row's source placement (including documented open variants and transform children), destination clipping, and explicit approach clipping. Result: **327 rows; 0 missing placements; 0 blocked landings; 0 blocked approaches**. This is a placement/collision audit, not a claim that every table row has a newly verified Wiki policy.

## Verification

Used JDK 8 isolated `javac` output in `temp/navigation-20260929`, followed by actual-cache embedded native-protocol fixtures. Source `resources` was placed before build resources on the classpath during the requirement-table update.

- `Native950NavigationChoiceAcceptance`: PASS; four real-map staircase dialogue directions, cancel, boostable Mining Guild gate, unboostable chasm entry, and ungated chasm return.
- `Native950ObjectDestinationsAcceptance`: PASS; **122 checks, 104 actual-map encrypted-click passages**, including existing trapdoor open/close, underground links, quest/skill gates, stale/replaced objects, and return travel.
- `Native950ObjectDestinationsTest`: PASS; **9 JUnit tests**, including parser validation and mixed base/boosted requirement round trips.
- `NavigationCurrentCacheAudit`: PASS for all 327 rows.
- All currently shipped destination definition pins and Um cave-link pins passed against this cache.

Logs in this directory:

- `worldobjects-navigation-choice-before-2026-09-29.log`: pre-fix failing staircase regression.
- `worldobjects-navigation-choice-after-2026-09-29.log`: final new acceptance.
- `worldobjects-navigation-destinations-after-2026-09-29.log`: complete destination acceptance.
- `worldobjects-navigation-map-audit-2026-09-29.log`: complete row audit summary.
- `worldobjects-navigation-unit-2026-09-29.log`: parser JUnit result.

The existing acceptance also failed pre-fix at its chasm return: expected `(2872,5280,0)`, actual `(2872,5272,0)`, pending movement null. The final full acceptance proves the fix through the real boss-priority dispatch.

## Limits

Client rendering and animations still require live playtesting. Unmapped passages remain unmapped, and this pass adds no speculative same-name destinations. Other existing skill/quest/rope policies were preserved; for example, Lumbridge Swamp's rope requirement still checks possession rather than implementing permanent rope attachment. Full Gradle integration is coordinated by the parent agent after all parallel changes finish.
