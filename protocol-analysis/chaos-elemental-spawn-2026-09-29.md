# Chaos Elemental overlay ownership regression — 2026-09-29

The final `Native950BossSeamAcceptance` run exposed a real missing standing-ownership row, not a battle teardown or fixture-counter problem.

`resources/native950/world-6-7-npcs-950.tsv:147` places NPC 3200 at (3261,3927,0), the boss module's current HOME. `Native950World.drainSpawnRegions` runs city populations before boss modules. `Native950BChaosElemental.standing()` previously suppressed only the old (3274,3913,0) row, so the current table row became an ordinary NPC first. The encounter then failed `Native950CityPopulations.claimAuthoredRow` while attempting to place its own NPC at that exact tile. The ordinary NPC could not use its required encounter script. Asynchronous region loading affected whether region 12861 was drained before the seam test's final failure assertion; population order on the world thread is deterministic.

The production change adds a SUPPRESS row for precisely (3200,3261,3927,0) while retaining the old-coordinate suppression. `Native950Cities.place` already checks this ownership before creating or claiming the NPC. No shared spawn, battle, world, or failure-counter code changed. No spawn table or cache was edited.

`Native950ChaosSpawnAcceptance` enables the actual Cities overlay and explicitly invokes the real city and boss populators in their production order on the native world thread. It verifies the competing source row exists, other wilderness NPCs are actually placed, the boss has its authored 17,250 LP profile and actual Chaos encounter, repeated population preserves the same single boss, and normal `clearNativeNpcs()` teardown allows a fresh encounter on the second complete cycle. Failure and duplicate-claim counters are inspected without resetting them.

- Java 8 narrow compilation: PASS.
- Fixed module: PASS, 100 checks over two complete cycles; no boss failures or duplicate claims.
- Negative control: the backed-up old module, with the same current acceptance and dependencies, fails after four checks with the original `Another authored table already placed npc 3200 at 3261,3927,0` error. Old city population places 36 NPCs; the corrected population places 35 and the boss module owns the remaining actor.
- Central logs: `protocol-analysis/ability-pass-validation-2026-09-29/Native950ChaosSpawnAcceptance.log` and `Native950ChaosSpawnAcceptance-negative.log`.
- Backup: `tools/boss-pass/chaos-spawn/backups/Native950BChaosElemental.java`.

Compile output is isolated under `tools/boss-pass/chaos-spawn/classes`; negative-control output is under `baseline-classes`. Run `com.rs.game.player.client.Native950ChaosSpawnAcceptance` with the absolute workspace `cache` argument, cwd `Valthyron952`, current resources first, isolated classes second, and `build/runtime-classpath.txt` thereafter. For the negative control prepend `baseline-classes` to the isolated classes. Final coordinated build and the broader Corp/Chaos, BossSeam and BossWorld acceptances are owned by the root agent.
