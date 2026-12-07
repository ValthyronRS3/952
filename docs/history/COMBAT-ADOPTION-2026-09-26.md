# Combat adoption patch — 26 September 2026

The reviewed donor improvements have been adapted in the existing native950 owners. The friend's source remains read-only. Boss scope is unchanged: 41 of42 original families, all41 active families; Soul Wars is deferred.

Implemented groups:
- Delayed ordinary ranged/magic impacts with paid launch snapshots, target-switch/walk preservation, terminal lifecycle cancellation, landing-time protection and restricted multi-attacker support. Existing boss encounter projectile ownership is retained.
- Native typed/critical/Necromancy/conjure/poison/heal hit presentation with pinned cache transforms, plus small legacy fallback hit rounding correction.
- Necromancy wire17 with internal/saved29 unchanged; dynamic Skeleton command cooldown, native queued-action/cooldown publication, conjure presentation and collision-safe formations, cache-param soul-cap identity.
- Preparation, Bash, Revenge, Rejuvenate, Natural Instinct, Divert, Cease, Sacrifice, Limitless and Eat Food. Shared defensive interactions, physical-shield-only Bash/Revenge, Bone Shield costs elsewhere, current damage/gain coefficients, quest/codex admission, Constitution dock and action-bar routes.
- Bounded opt-in combat QA recording, NPC inspector using current boss/profile ownership, persistent equipment-driven action-bar preferences using existing ten named presets. Unknown preference records remain intact.

Mechanics references were fetched from current RuneScape Wiki API revisions and are saved under temp/combat-adoption/wiki-current. Cache definitions and UI script branches were independently checked. The donor's obsolete damage formulas, progression bypasses, save formats and boss ownership were not transplanted.

Validation: focused native utility38 and defensive68 checks passed; presentation56, existing Necromancy155, DGcost43, core projectile/display74, QA/preferences40 checks passed in focused outputs. Core92 and tools11 JUnit checks passed. Final primary Gradle test/jar/writeRuntimeClasspath succeeded: 2,958 tests, 2,956 passed, two conditional skips, zero failures/errors. Primary native checks passed: utility38, defensive68, combat impacts74, presentation56, tools40, and the complete41-family boss roster audit. All57 integrated file hashes match the receipt.

Known limits: packet/cache assertions do not prove rendered client appearance. Ghost/Phantom attack sequences remain unresolved; unsafe field/channel CS6570 redraws preserve field clocks, with per-slot cooldown overlays authoritative. Natural Instinct covers ordinary PvM gain; specialised NPC adrenaline stealing and PvP Sacrifice prayer disabling are outside current native PvM support. Existing food behavior is reused. Broader cache abilities not implemented by either reviewed source remain inventory entries, not completed gameplay.

Combat preferences are usable through the authenticated dialogue (`;;nxt combatprefs`) and server handlers. The bounded CS5591 dropdown bridge is staged under temp/combat-adoption/cache-bridge; it is not applied to the live cache and needs live client validation. Five bridge invariants passed. QA is opt-in (`;;nxt combatqa`); inspector is `;;nxt npcinspect <id>`.

Sources remain uncommitted. No live server/client restart or deployment. Adoption integration uses temp/combat-adoption/baseline.json, preserves pre-existing primary differences, and records backups and final SHA256 hashes in integration-applied.json.

Final integration backup: temp/combat-adoption/primary-backup-20260926T225645Z. Main receipt: temp/combat-adoption/integration-applied.json. Native logs: temp/combat-adoption/primary-native. Test totals: temp/combat-adoption/primary-test-summary.json.

Deferred validation: older standalone ranged acceptance mains still assert immediate impacts and were not counted passing in this adoption. The full51-suite boss gate was passed before adoption; this adoption reran the complete boss registry and defensive encounter smoke checks, not all51 mains. The staged dropdown bridge also needs compatible housing-ui-950.properties pin handling before activation.
