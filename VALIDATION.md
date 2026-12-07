# Current release validation — 7 October 2026

Traditional native 950.1 release, paired with external cache **2721**. Unreal Engine integrations are excluded from source and rebuilt runtime.

- Offline engine build: **3,836 tests, 0 failures, 0 errors, 2 skipped** across 444 suites.
- Changed and related gameplay acceptance: **193/198 passed** after isolated rechecks.
- Native client initializer: **26 checks passed**, covering both bundled renderers, relocation, idempotence and invalid seed/path rejection.
- Paired-cache preflight, **23 native admission checks**, **21 protocol groups** and **5,145 JS5/HTTP checks** passed.
- Full frontend and fresh lobby overrides rebuilt. Component source and runtime scans exclude alternate-client implementations. Generated build/test output is removed before packaging.

Remaining acceptance failures: `Native950InventionRoutingAcceptance`, `Native950QShieldOfArravAcceptance`, `Native950ShopSafetyAcceptance`, `Native950TargetHudAcceptance`, `Native950WorldnavAcceptance`. All five reproduce identically against a frozen copy of the current development runtime and match its documented historical failures. Their complete results and comparisons are recorded in the machine-readable report. These are not counted as passes.

The binding-test fixture was extended with independently decoded farming UI mappings; the earlier Inspect fixture remains intact. One first-pass quest check overlapped a copy of the identical engine jar and reported missing classes; the frozen-jar recheck passed all 288 assertions. Initial outcomes and retries are retained in the report.

No live graphical session or full historical acceptance sweep was run. See [results](docs/validation-2026-10-07.json) and [update notes](docs/UPDATE-2026-10-07.md). Engine SHA-256: `4ffad52bb8fa34ece4794bd89ea387c523fa92d444cf7f2d1e1009ac3ea9abbf`.

All entries below are historical.

---

# Current release validation - 3 October 2026

Offline engine build: **3,712 tests, 0 failures, 0 errors, 2 skipped**. Changed and related acceptance programs: **129/133 passed**. Full frontend and lobby overrides rebuilt. Protocol, cache 2721 preflight and **5,145 cache-transfer checks passed**.

Failing acceptance programs: `Native950AchievementRelicAcceptance`, `Native950NexAcceptance`, `Native950ProductionThirdPassAcceptance`, `Native950TargetHudAcceptance`. All remaining failures also occur in the development runtime with the same assertions. See the machine-readable results for details. These are not counted as passes. Dragonfire Shield and Kalphite King achievement checks failed in the concurrent batch, then passed individually in both runtimes; the initial failures and serial rechecks are retained in the results.

No live graphical session or full historical acceptance sweep was run. See [results](docs/validation-2026-10-03.json) and [update notes](docs/UPDATE-2026-10-03.md).

Engine SHA-256: `27c1b9bc978ab419ec0dc4a2c8a562935e58655bed3d55dc9c73c3ad96f04abf`.

All entries below are historical.

---

# Current release validation - 2 October 2026 (evening update)

Offline engine build: 3,674 tests, 0 failures, 0 errors, 2 skipped. Focused acceptance: 9/9 passed. Lobby overrides rebuilt (frontend source unchanged). Protocol, cache 2721 preflight and 5,145 cache-transfer checks passed.

The main project's full acceptance sweep on the same engine source ran 793 programs: 737 passed, and all 56 failures also fail with the identical first error on the build before this update. The area loot window and NPC nameplate fixes were checked live in the main project. See [results](docs/validation-2026-10-02b.json) and [update notes](docs/UPDATE-2026-10-02.md).

Engine SHA-256: `a3a1de51839fc204f0fcbdf712bb7264981a8dfdd26dfc4c2c9c2667ee0f416d`.

All entries below are earlier results.

---

## Morning snapshot - 2 October 2026

Offline engine build: 3,674 tests, 0 failures, 0 errors, 2 skipped. Focused acceptance: 17/19 passed. Full frontend and lobby overrides rebuilt. Protocol, cache 2721 preflight and 5,145 cache-transfer checks passed.

Focused acceptance failures: Native950InventionTutorialAcceptance, Native950TutorialIslandFlowAcceptance. Both failures reproduce in the main project with identical assertions. The full acceptance suite and live gameplay were not tested in this update. See [results](docs/validation-2026-10-02.json) and [update notes](docs/UPDATE-2026-10-02.md).

Engine SHA-256: `5a563ca02c78f36f5160103b2b45df2225b7c701b77d7618341208d870fc06d0`.

All entries below are historical results for earlier snapshots.

---

# Current release validation - 28 September 2026

Paired cache: **OpenRS2 2721** (950.1). The updated release was built and deployed using its bundled offline tools. **3,187 unit tests, 0 failures, 0 errors, 2 skipped.** Full acceptance sweep: **288 of 327 programs passed**; all 39 failures are known failures of the development project on the same cache, none new. Protocol checks, full paired-cache startup preflight, the client-cache preparation test and **5,145 cache-transfer checks passed**. Lobby overrides were rebuilt. No live server/client was launched.

See [the current update notes](docs/UPDATE-2026-09-28.md) and [machine-readable results](docs/validation-2026-09-28.json) for scope and limitations.

Engine SHA-256: `c54b83b51ecb208f7ba758ab6f105c136fe917730b671cc299022fb9c167a3b1`.

The entries below are historical validation from earlier snapshots, made with the previously paired cache 2691.

---

# Current release validation - 26 September 2026

The updated release was built and deployed using its bundled offline tools. **2,958 unit tests, 0 failures, 0 errors, 2 skipped.** 72 of 73 native acceptance programs passed. The utility fixture passed on retry; the action-bar test still contains an obsolete rejection assertion for the now-implemented Cease ability. All 51 boss programs passed. Protocol checks, full paired-cache startup preflight and **5,145 cache-transfer checks passed**. Lobby overrides were rebuilt. No live server/client was launched.

The tests used this release's deployed engine and gameplay data, with the paired cache supplied externally. See [the current update notes](docs/UPDATE-2026-09-26.md) and [machine-readable results](docs/validation-2026-09-26.json) for scope and limitations.

Engine SHA-256: `dafcd6e2f4605d7f306779799b32cf3e0713ba2e071b17c7f5e3294fed5dd56f`.

The entries below are historical validation from earlier snapshots.

---

# Follow-up validation - 25 September 2026

Rebuilt with this release's bundled offline toolchain. **2769 unit tests, 0 failures, 0 errors, 2 skipped**; five focused acceptance programs and protocol checks passed. The new engine was deployed and the lobby overrides rebuilt. No live client/server was started.

Engine SHA-256: `c687889e837f93bf2384018fe7dd78abf610bd38e5f6a6ba33ea1cfffb167141`.

See [follow-up notes](docs/UPDATE-2026-09-25-followup.md) and [machine-readable results](docs/followup-validation-2026-09-25.json). Earlier results below are historical; their full acceptance batch was not repeated by this follow-up.

---

# Update validation — 25 September 2026

The standalone was brought up to date with 950RevTest after ten days of development (TOP50 rounds 2-7a, the ribbon
interfaces, the Grand Exchange, all combat abilities, the reworked player-owned houses and the first twelve quests of the
quest pass). 1,770 files were added and 215 rewritten from the development tree, sanitized as before; the package's own
launchers, portable build files and the twelve hand-sanitized sources were kept, and three OpenNXT sources that carry this
package's own JS5 and TLS-proxy work were kept in their package versions. Full write-up in `docs/UPDATE-2026-09-25.md`.

Every figure here was measured in this package's own build, with its bundled toolchain, offline.

- Engine build/tests (`Build-Valthyron952.ps1 -Tasks test,jar -Deploy`, bundled JDK 8, offline): **2,762 tests, 0 failures,
  0 errors, 2 skipped** - identical to the development tree.
- OpenNXT frontend rebuilt and installed (`Build-OpenNXT.ps1 -Deploy`); the 950 overrides recompiled
  (`Build-950Lobby.ps1`): all 41 files of `patches/classes` are byte-identical to the development tree's.
- Acceptance batch (every `Native950*Acceptance` program, against this package's built classes and resources, with the
  paired 950.1 cache supplied from outside the package): **194 passed, 22 failed of 216**. The 22 are exactly the
  development tree's own known failures on the same source (AbilityBar, ActivityTracker, Adrenaline, Beasts, DeathLedger,
  DialogueRoutes, FamiliarCombat, FarmingRouting, six Grand Exchange programs, Grouping, LifeSigns, Navigation,
  OffensiveAbilities, ProductionThirdPass, Reach, SessionAdmission, SystemsUi) - no failure is new to the package. The
  previous package ran 76 programs; this one runs 216.
- Protocol checks (`Verify950Kt`, as `Test-Protocol.ps1` runs it, from a folder holding the paired cache): all passed,
  0 failures.
- `tools/Verify-Js5Payload.ps1`: **all 5,145 JS5/HTTP payload checks passed** (run because JS5-serving sources are in
  this update's frontend build).
- `Native950CachePreflight` was not re-run for this update.

Deployed engine SHA256: `2b3d56e45a66a85ef6438a72160b827f097691754a77e93874be1bef6cb7518e`.
Deployed OpenNXT SHA256: `4c60943dc74d5f8f03b7f9da221b2597e5ab214bb72049d3b7f54c9df3ea9e7e`.

`PACKAGE-MANIFEST.json` was regenerated against the previous one: files are only added or rewritten, **none removed**;
`cacheIncluded` is still false and no path under `cache/` is listed. Generated build state (`Valthyron952/build`,
`Valthyron952/.gradle`, `build/opennxt`, `logs`, test-written data files) was removed afterwards and `.gradle-valthyron`
restored byte for byte, as on previous updates.

---

# Update validation — 15 September 2026 (second update)

The standalone was updated from 950RevTest a second time on 15 September, carrying two development
passes: the five-system gap pass (object navigation, the IF1 component decoder, shops, potions,
prayers) and the follow-on pass (combat data for the modern creatures, a quest registry with
enforced requirements, and death mechanics). 28 engine files changed against the earlier
15 September package — 10 new and 18 rewritten — plus twelve research and probe documents under
`protocol-analysis/`. The package's own launchers, build scripts, portable `build.gradle` and
OpenNXT source were not touched, and the main project's engine JAR was **not** copied: everything
below was built by this package's own bundled toolchain, offline. Full write-up in
`docs/UPDATE-2026-09-15b.md`.

Every figure here was measured in this package, not carried over from the development tree.

- Engine build/tests (`Build-Valthyron952.ps1 -Tasks test,jar -Deploy`, bundled JDK 8, offline):
  **1,689 tests, 0 failures, 0 errors, 2 skipped** across 165 suites.
- Acceptance batch: every `Native950*Acceptance` program run against this package's built classes
  and `Valthyron952/resources` — **76 passed, 0 failed** (five more programs than the previous
  package). Not part of the Gradle test task, so run as a separate gate; per-program results in
  `docs/acceptance-batch-2026-09-15b.json`.
- `Build-950Lobby.ps1` recompiled the Kotlin/Java 950 overrides against the new engine jar and
  reproduced all 41 files of `patches/classes` byte for byte, verified against a pre-rebuild copy.
- `Test-Protocol.ps1` — **20 protocol checks passed**, including the ribbon pins against the paired
  cache (`docs/protocol-verification.txt`).
- `tools/Verify-Js5Payload.ps1` — all **5,145** JS5/HTTP payload checks passed.
- `Native950CachePreflight` run read-only — PASS, naming every check it runs.
- Deployed engine SHA256
  `c4b8bc749ff9a63bff33821ac13234150a6fc1f8dadb578a830aea63a71c8de3`. The OpenNXT frontend was not
  rebuilt and `OpenNXT-1.0.0.jar` still hashes to
  `42127c595d44781ed9056a81a3474758addf921e5cc8985d3e9b3d3415e82a49`.
- `PACKAGE-MANIFEST.json` regenerated: **6,088 files** (about 1.05 GB), `cacheIncluded: false`,
  no path under `cache/`. Its delta against the previous manifest is exactly this update: 26 files
  added, 18 rewritten, none removed.
- Privacy scan: a case-insensitive search of the whole folder for the developer's Windows profile
  name returns **one text file**, `Valthyron952/core/com/rs/cores/SlowThreadPoolExecutor.java`, on the
  standing false positive described in `PRIVACY-CHECK.md` (a thread-pool size parameter whose name
  contains those letters). The rebuilt engine jar was scanned across its 7,338 entries and matches
  only the compiled form of that same file; `patches/classes` matches nothing.

**The cache-dependent checks were run against a cache supplied from outside this package.** The
acceptance batch, the last protocol check and the preflight all need the paired 950.1 cache, which
this package deliberately does not ship (see `CACHE.json` and the README). The `cache/` directory
here is still empty.

No server or client was started from this bundle.

# Update validation — 15 September 2026

The standalone was updated from 950RevTest with Cook's Assistant, the 669-NPC modern-area placement
pass, the version-5 save-offset repairs, the removal of the misplaced Laniakea spawn and the
self-describing cache preflight. 60 engine files changed (39 new, 21 rewritten); the package's own
launchers, build scripts, portable `build.gradle` and OpenNXT source were not touched, and only its
documentation and manifest were rewritten alongside them. The main project's engine JAR was **not**
copied — everything below was built by this package's own bundled toolchain, offline.

Every figure here was measured in this package, not carried over from the development tree.

- Engine build/tests (`Build-Valthyron952.ps1 -Tasks test,jar -Deploy`, bundled JDK 8, offline):
  **1,689 tests, 0 failures, 0 errors, 2 skipped** across 165 suites.
- Acceptance batch: every `Native950*Acceptance` program run against the built classes,
  `Valthyron952/resources` and this bundle's paired cache — **71 passed, 0 failed** (243 s total).
  These programs are not part of the Gradle test task, so they are run as a separate gate; the
  per-program result is in `docs/acceptance-batch-2026-09-15.json`.
- `Build-950Lobby.ps1` recompiled the Kotlin/Java 950 overrides against the new engine jar and
  reproduced all 41 files of `patches/classes` byte for byte.
- `Test-Protocol.ps1` — 21 protocol checks passed, including the expanded ribbon pins against the
  paired cache (`docs/protocol-verification.txt`).
- `tools/Verify-Js5Payload.ps1` — all **5,145** JS5/HTTP payload checks passed.
- `Native950CachePreflight` run read-only against this bundle's own cache — PASS, with the rewritten
  message that now names all of its checks, including Cook's Assistant, the money-pouch backpack
  counter and the modern-area NPC population.
- Deployed engine SHA256:
  `e9cb4f7f8ba266949acc6ba83dd03f3345d5c3ddb36596512264e427e38340b9`.
- Frontend SHA256 (**not rebuilt** — `OpenNXT/src` is unchanged in this update):
  `42127c595d44781ed9056a81a3474758addf921e5cc8985d3e9b3d3415e82a49`.
- Privacy re-scan after the rebuild and cleanup: **6,063 files** (about 1.05 GB, everything except
  the third-party cache) searched case-insensitively for the developer's profile name, with
  **0 matches as a path or standalone token**. 29 files match only on the five letters
  falling inside a longer third-party identifier — the ordinary thread-pool and object-pool names
  whose spelling happens to contain them. 28 of those are untouched vendor binaries and the 29th is
  `Valthyron952/core/com/rs/cores/SlowThreadPoolExecutor.java`, the documented permanent coincidence.
  (This entry is worded to stay out of that search's own results.) The rebuilt engine jar (7,317 entries)
  matches only on that same class; the frontend jar (766 entries) and all 41 recompiled
  `patches/classes` files match nothing. See PRIVACY-CHECK.md.
- `PACKAGE-MANIFEST.json` regenerated over the delivered files. `cache/` stays excluded
  (`cacheIncluded: false`) and is supplied separately from OpenRS2 2691.

Generated build state was removed again afterwards: `Valthyron952/build`, the project-local
`Valthyron952/.gradle` task history (new this time, and the only file the privacy scan flagged), a
test-written `Valthyron952/data/playersaves` log, the regenerated Gradle caches under
`.gradle-valthyron`, `logs` and `temp`. Builds recreate all of it locally.

No standalone server or client was launched; no port was bound. The main project's running server
and client were left alone and were still running afterwards. Known gaps a player will notice are
listed in docs/UPDATE-2026-09-15.md. No archive was rebuilt.

---

# Note — 14 September 2026

The 14 September fourth-skill-pass refresh recorded its verification only in
docs/UPDATE-2026-09-14.md and left no entry here, which is why this file skipped from 12 to 15
September. Its figures (1,650 tests, 0 failures) are stated there and were not re-measured on
15 September; the 1,689 figure above supersedes them.

---

# Privacy-clean build — 12 September 2026

Source and deployed engine/frontend/overrides rebuilt after privacy cleanup. Protocol, paired-cache preflight and 5,145 JS5 checks passed. Offline dependencies resolved successfully with all previous Gradle caches removed. Generated validation logs were preserved outside the shareable folder. See PRIVACY-CHECK.md.

Engine SHA256: `0a241431d045c88f2a4270cadf771a991e62da0c616cf8c3583718a08aad65c1`. Frontend SHA256: `42127c595d44781ed9056a81a3474758addf921e5cc8985d3e9b3d3415e82a49`.

---

# Update validation — 12 September 2026

The standalone was updated from 950RevTest while retaining portable launchers, sanitized local service settings and JS5/cache-preparation improvements. Its source was rebuilt using the bundled tools; the main project's engine JAR was not copied.

- Engine build/tests: 1277 tests, 0 failures, 0 errors, 2 skipped.
- Current lobby/ribbon overrides rebuilt and protocol verification passed.
- Both client renderers, portable paths, bundled runtimes and paired-cache preflight passed.
- All 5,145 JS5/HTTP payload checks passed.
- All 214 synchronized source/resource/report files matched the main project before building.
- Deployed engine SHA256: `f029b09cea07f9456222b62161daba87433c3821d5b53a8ad9c7b5872a7e838a`.

No standalone server or game session was launched. The existing main-project game remains running. Known exit-menu and boss-stat issues are documented in docs/UPDATE-2026-09-12.md. The older .7z archive was not rebuilt.

---

# Package validation — September 12, 2026

- Rebuilt the sanitized Valthyron engine with bundled Java 8 and local offline Gradle dependencies: 1,187 tests, 1,185 passed, 2 existing skips, no failures/errors.
- Rebuilt the full OpenNXT frontend from 335 Kotlin and 2 Java sources with bundled Java 25/Kotlin. The original frontend JAR and patch classes were excluded from the full compiler classpath.
- Rebuilt current 950 overrides against the new frontend and engine; existing protocol vectors passed, including bank mounts, inventory menus, movement and interface packets.
- The complete Build-All chain ran under Windows PowerShell 5.1. All root PowerShell entrypoints passed parsing. The standalone protocol check needs no cache.
- Portable client initializer passed 28 checks each under Windows PowerShell 5.1 and PowerShell 7, including exact known-client reproduction, changed folder paths, spaces/Unicode, idempotence, bad seeds and path-capacity failures.
- Bundled tools passed the current 950 cache preflight against the existing project's cache read-only: UI bindings, settings, dialogue, maps/lodestones, combat assets/equipment, and implemented skill cache data.
- The bundled server successfully started on a separate loopback address and served a revision 950 configuration. The smoke server was stopped and its configuration restored. The original project stayed running and its engine hash stayed unchanged.
- Missing-cache startup and Check-Setup show cache 2691 extraction guidance. Stop succeeds safely with no bundle processes. No player session was created during package validation; a fresh interactive login was not tested in this copy.
- Sanitized source/classes/JAR checks found no remaining matches for 11 known old operational credential/token literals across 22,948 files and archive entries.

No cache, existing character saves or existing client state is included. Temporary build output and smoke-test state were removed after recording these results. PACKAGE-MANIFEST.json records the delivered files and hashes; runtime state and generated client binaries are excluded from that manifest because launch regenerates them for the current path.

## Startup performance update

The September 12 startup preparation and compressed-transfer changes were additionally validated with a fresh native client, existing-profile preservation, and 5,145 transfer checks. See [performance results](docs/performance/RESULTS.md).
