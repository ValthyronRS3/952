# Boss port completed in primary sources - 26 September 2026

**41 of 41 active boss families now have integrated core ports in Valthyron952.** The original roster has 42 families: Soul Wars avatars are deferred at the user's request, leaving 34 primary and seven historical families active. These are family counts, not individual NPC counts; Dungeoneering includes all 30 boss scripts.

## Validation

| Gate | Result |
| --- | --- |
| Fresh staging source compilation | 3,886 Java sources |
| Final combined native staging gate | 51 of 51 suites passed |
| Primary Gradle test, jar, writeRuntimeClasspath | BUILD SUCCESSFUL |
| Primary JUnit XML | 312 suites; 2,945 passed, two skipped, zero failures/errors |
| Primary runtime classpath verification | 10 of 10 native suites passed |
| Primary ability-bar acceptance | 18,407 checks, 99 encrypted inputs |
| Primary defensive acceptance | 68 checks, including actual Kalphite King rescue |

The two conditional JUnit skips are Native950QuantityInputTest.independentlyInspectedFilesPassPinsAndEverySingleFileDriftIsRejected and Native950VarWireTest.serverPacketNamesAgreeWithVerifiedNamesTomlWhenItIsAvailable. The standalone JUnit runner reports OK (2947 tests); the primary Gradle XML separates the two skips.

The final native run covers every active family and shared routing, fault isolation, rewards, pets, cache/profile bindings, records, death/exit/rejoin and save custody. See [the family-to-suite mapping](temp/bosses/FINAL-NATIVE-SUITES-2026-09-26.md), [staging evidence](temp/bosses/out/boss-port-staging-verified/verified-summary.json), and [primary evidence](temp/bosses/out/boss-port-primary-smoke/results.json). Primary runtime checks used only its freshly generated build/runtime-classpath.txt, without staging or scratch class overrides.

## Integration and recovery

Integrated 738 files: 80 existing files and 658 new files, compared against the user's current-source snapshot f849383 with zero conflicts. All 738 primary file hashes match the reviewed source; all 80 backed-up originals match their previous content. No user edits were discarded.

Originals, reviewed hashes and replacement intent journal: `temp/bosses/primary-backup-20260926T222548.950273Z`. Receipt: [integration-applied-current.json](temp/bosses/integration-applied-current.json). Built jar: `Valthyron952/build/libs/valthyron-952-1.0-UNTRACKED.jar`. The live runtime was not deployed or restarted, and real player saves were not used by tests.

## Scope and material limits

Historical families included: Dungeoneering floor bosses, Dominion Tower, Nomad, Barrelchest, Culinaromancer, Dream Mentor bosses and Pest Queen. Soul Wars research and reserved module 137 are retained for later work.

Current published Wiki mechanics are the rules source; paired 950 cache data identifies assets. Some unpublished timing, scaling and probability values remain explicitly documented legacy or provisional fallbacks. Automated checks establish runtime/cache/save behavior, not rendered-client visual fidelity. Per-family details are in `Valthyron952/resources/native950/bosses/*/LIMITATIONS.md` and `Valthyron952/reports`.

Material examples: Dungeoneering is static and solo, not procedural or party content; achievement-dependent binds and the unverified warped-stone consumer remain unavailable. Dominion crossbow use is not exposed without its charge/usage owner. Some boss HUDs, camera/transform effects, achievement/luck entitlements and rare-condition fidelity remain unverified or unimplemented as documented. Core port completion is not a claim of exact live-game fidelity.

## Follow-up

The requested friend combat/abilities review is complete: [review and recommended ports](/<project>/FRIEND-COMBAT-REVIEW-2026-09-26.md). No friend code was imported. It identified a source-confirmed presentation wiring gap: Native950BossHitDisplay marks are not consumed by Native950Hits, so typed distinctions are lost and unsupported typeless/poison looks remain refused. This is an open correction; the passing encounter/state suites did not establish this display behavior. The same audit found separate pre-existing action-bar wire/cooldown defects. Core implementation coverage remains41 active families; do not describe it as complete presentation fidelity.
