# Sharing privacy check — 12 September 2026

Personal Windows profile/machine references were removed from project text, metadata and optional research paths. Legacy public-address defaults and embedded mail contact values were removed; optional mail settings are empty and the diagnostic TLS proxy requires an explicit destination. Author/licence attribution remains intact.

Generated clients, client state, player saves, machine-specific build indexes, logs, temporary outputs, local AI settings and the old nested archive were moved into a private backup beside this project. Do not include that backup in a shared archive. The client is recreated from clean, hash-verified seeds on first launch.

The engine, frontend and overrides were rebuilt from sanitized source. Protocol checks, paired-cache preflight, 5,145 cache-transfer checks and offline dependency resolution with fresh Gradle caches passed. The rebuilt runtime archives were scanned across 43,310 entries with no matches for the checked personal identifiers or removed address/contact constants. Project text and the retained seed/compiler/override files were also checked. Original third-party game cache data and vendor distributions were preserved.

Localhost/loopback addresses and documentation-only test addresses remain because they are functional configuration or test fixtures, not the developer's network address. Bundled local-development RSA/TLS keys remain necessary for this self-hosted client and are not personal account credentials.

Offline development dependencies now live in dependencies/maven (67 POMs and 41 JARs). Gradle-generated indexes are deliberately excluded; builds regenerate them locally. Preserve the first local repository in Valthyron952/build.gradle when updating this portable package.

Zip the folder before launching or rebuilding it again. Those operations necessarily create new local paths, logs and state. The earlier 950OpenSource.7z was moved outside this folder and is not the cleaned release.

## Update — 14 September 2026

Re-checked after synchronizing the fourth skill pass from the main project. The sync added `Valthyron952/reports` (210 files) and `Valthyron952/tools` (191 files) alongside the updated engine source. Those documents are the evidence behind every implemented skill value and were kept, not deleted: 107 text files were rewritten to remove the developer's Windows profile path. Paths rooted in the development workspace became `<project>`, so a report now reads `<project>/Valthyron952/reports/cooking.md`. Paths to directories outside the workspace kept their shape and lost only the profile name, becoming `C:\Users\developer\...`, which is the spelling this package already used. Java, JSON and `.properties` files use that same `C:\Users\developer\...` spelling rather than `<project>`, because `<` and `>` are not legal in a Windows path and `Paths.get` rejects them; the affected files are byte-identical to the previous release.

A case-insensitive search for the developer's profile name across the whole folder now returns no personal path. Two files still match that search, on letters that fall inside an unrelated identifier: the standard `java.util.concurrent` thread-pool size parameter, whose name happens to end with the same five characters the profile name begins with. They are `Valthyron952/core/com/rs/cores/SlowThreadPoolExecutor.java` and the vendored `netty-all` jar, both unchanged from the previous release. The same coincidence accounts for matches inside 42 untouched third-party binaries (the bundled JDKs, the Gradle distribution, vendor jars and the original client binaries); none of them contains a profile path. This document is worded to stay out of that search's results.

The engine was rebuilt and its tests run in place on the bundled JDK 8, offline: 1650 tests, no failures. The rebuilt engine jar (7,304 entries) and the recompiled `patches/classes` were scanned and contain no personal path. The build's own generated state — `Valthyron952/build`, the Gradle caches it regenerates under `.gradle-valthyron`, `logs` and a test-written `Valthyron952/data/playersaves` log — does embed local paths and was removed again afterwards, as before. The offline `dependencies/maven` repository line in `Valthyron952/build.gradle` was preserved.

The same caution applies to this update: zip the folder before launching or rebuilding it again.

## Update — 15 September 2026

Re-checked after synchronizing Cook's Assistant and the modern-area NPC placement pass from the main
project. 60 engine files were copied in: 39 new and 21 rewritten, across `game`, `tests`, `resources`,
`data`, `reports` and `Valthyron952/tools`. Every text file went through the same rewrite the
14 September sync used, and the result was verified by rebuilding the previously sanitized files from
the main project's originals and confirming all 106 of them came out byte-identical to what this
package already shipped. Workspace-rooted paths become `<project>`; paths outside the workspace keep
their shape and lose only the profile name, becoming `C:\Users\developer\...`; `.java`, `.json`,
`.properties` and `.py` files use the `C:\Users\developer\...` spelling throughout, because `<` and
`>` are not legal in a Windows path.

Four things in the main project were deliberately **not** copied: the three character saves and the
`README.txt` under `Valthyron952/data/modern947/players`, a test-written
`Valthyron952/data/playersaves/logs/errors.txt`, a local AI settings file under
`game/com/rs/game/player/bots/.claude/`, and one engine-root note the package has never carried.

After the rebuild and cleanup, a case-insensitive search for the developer's profile name across the
whole folder except the third-party cache covered **6,063 files**, about 1.05 GB, and found the
profile name **nowhere** as a path or a standalone token. Twenty-nine files match on the five
letters falling inside a longer identifier: twenty-eight untouched third-party binaries (the bundled
JDKs, the Gradle distribution, vendor jars, the Kotlin compiler and the original client binaries,
all matching on ordinary thread-pool and object-pool type names) and
`Valthyron952/core/com/rs/cores/SlowThreadPoolExecutor.java`, whose standard
`java.util.concurrent` thread-pool size parameter is the documented permanent coincidence. As with
the 14 September note, this section is worded to stay out of that search's own results. The rebuilt
engine jar was scanned across **7,317 entries** and
matches only that same class; the frontend jar (766 entries) and all 41 recompiled `patches/classes`
files match nothing. The scan above covers every delivered file. The third-party cache was neither
modified nor re-scanned while it was still present, and it has since been removed from this folder
altogether: the shared bundle never carries it. Only the empty `cache` directory and `CACHE.json`
remain, so the recipient downloads unchanged OpenRS2 2691 data themselves and the pairing hash
travels with the bundle to confirm they got the right one.

One new leak was found and removed. This build created `Valthyron952/.gradle/4.9/taskHistory/`, a
*project-local* Gradle state directory distinct from the `.gradle-valthyron` Gradle home the previous
cleanups already covered, and its `taskHistory.bin` embedded the absolute build path tens of
thousands of times. It is gone, and it is the reason the scan above reports zero. Anyone repeating
this rebuild must delete `Valthyron952/.gradle` as well as `Valthyron952/build`, the regenerated caches
under `.gradle-valthyron`, `logs`, `temp` and any `Valthyron952/data/playersaves` log.

The same caution still applies: zip the folder before launching or rebuilding it again.

## Update — 15 September 2026 (second update)

Re-checked after synchronizing the five-system gap pass and the follow-on pass from the main
project. 28 engine files were copied in: 10 new and 18 rewritten, across `content`, `core`, `game`,
`tests`, `resources`, `data` and `Valthyron952/tools`, plus twelve research and probe documents under
`protocol-analysis/`. Every text file went through the same rewrite the earlier syncs used;
workspace-rooted paths become `<project>`, and paths outside the workspace keep their shape and lose
only the profile name.

Only three of the forty copied files carried a personal path at all — three probe logs whose first
line records the cache directory the probe read. Those became `<project>\cache`. The twenty-eight
engine files contained none: a scan of all of them before copying returned matches in two files, and
both were on the project NAME (`950RevTest/cache`, in a comment and in a table note), which this
package already ships unchanged and which is not a personal path.

Deliberately **not** copied, matching the previous update's exclusions: the character saves and
`README.txt` under `Valthyron952/data/modern947/players`, a local AI settings file under
`game/com/rs/game/player/bots/.claude/`, the engine build logs at the engine root, and one
engine-root note this package has never carried.

One file was copied and then removed: `docs/protocol-verification.txt`, refreshed from this
package's own verification run, recorded the cache path in its log header. It was rewritten to
`<project>\cache` before the manifest was generated. A test-written
`Valthyron952/data/playersaves/logs/errors.txt` appeared during the rebuild, as it has on previous
updates, and was removed again; the acceptance programs left no character saves behind.

A case-insensitive search for the developer's profile name across the whole folder now returns one
text file, the same standing false positive as before: the `java.util.concurrent` thread-pool size
parameter in `Valthyron952/core/com/rs/cores/SlowThreadPoolExecutor.java`, whose name happens to
contain those letters. The rebuilt engine jar (7,338 entries) matches only the compiled form of that
same file, and `patches/classes` matches nothing. The remaining matches are inside untouched
third-party binaries — the bundled JDKs, the Gradle distribution and vendor jars — none of which
contains a profile path. This document is worded to stay out of that search's results.

The engine was rebuilt and its tests run in place on the bundled JDK 8, offline: 1,689 tests, no
failures. The build's own generated state — `Valthyron952/build`, `Valthyron952/.gradle`, the Gradle
caches regenerated under `.gradle-valthyron`, and `logs` — does embed local paths and was removed
again afterwards, as before. The offline `dependencies/maven` repository line in
`Valthyron952/build.gradle` was preserved.

**One thing to deal with before sharing.** A 1 GB archive, `950OpenSource9152026.7z`, sits inside
this folder. It is a copy of an earlier state of the package and a byte search finds the profile
name inside it. It is excluded from `PACKAGE-MANIFEST.json`, but it should be moved out of this
folder rather than shipped inside it, the same way the earlier `950OpenSource.7z` was.

The same caution applies to this update: zip the folder before launching or rebuilding it again.


## Update — 25 September 2026

Re-checked after the 25 September sync (1,770 files added and 215 rewritten from the main project, see
`docs/UPDATE-2026-09-25.md`). Every copied text file went through the same rewrite as the 14 and 15 September syncs; the
rewrite was first calibrated on files this package already shipped (133 of 144 reproduced byte for byte, the rest were
edited since or shipped with the other, equally sanitized spelling). One new spelling of the profile path - a temporary
folder name of the form `C--Users-<profile>-...` - was found in a copied script and is now rewritten too.

Not copied: player saves and their logs, the frontend's runtime debug captures (`OpenNXT/data/debug`), build output and
Gradle state, development `*.bak*` backups, logs, local AI settings, the engine's `implementation-backup` and `temp`
folders, and a development note. The twelve hand-sanitized sources in `docs/sanitized-source-files.txt` were kept (none
changed in the main project since the last update), as were the package's own TLS-proxy and JS5 sources.

A case-insensitive search for the profile name across every text file now finds only identifiers that happen to contain
the same letters (the thread-pool size parameter noted above, and test variables named after a "pool" of lines or
outputs). The rebuilt engine jar (8,899 entries), the rebuilt OpenNXT jar and the recompiled `patches/classes` contain no
personal path; the engine jar's only matches are the same two identifiers.

## Follow-up - 25 September 2026

Six new and twenty updated source/resource/report files were synchronized with the existing path sanitizer. Portable launch/build files, previously sanitized sources and package-specific frontend work were retained. Four unnamed 950 promotional images were included; developer prompt provenance was not copied into this distribution.

The engine and lobby overrides were rebuilt inside the release using its bundled tools. New build indexes, outputs and test logs were removed afterward; pre-existing wrapper files were restored. Changed source and rebuilt runtime content were scanned for the developer's profile paths. The paired game cache stayed outside the bundle. Backups and raw validation logs stay outside the release, and the old dated archive remains excluded from the manifest.


## Update - 26 September 2026

The latest source, data, tests, resources and research were synchronized with the existing profile-path sanitizer. The twelve hand-sanitized legacy sources match the current development sources after line-ending normalization; their contents were retained. Portable build files, research-tool paths, client storage isolation and release-specific JS5/TLS changes were preserved. The launcher received current world flags and server-settings/data-root wiring.

The engine and overrides were rebuilt in this release with bundled offline tools. Automated tests used the external paired cache and isolated fixtures. Personal documents, account saves, generated clients/client state, local AI settings and development backups were not copied. Generated build/test state is removed after validation; backups and raw test logs remain outside the distribution. The refreshed manifest and final checks cover shipped source, runtime and protected package files.

The prior archive warnings above describe earlier releases; no old archive is included in this refreshed folder. Create a new archive from this folder before launching or building, which would generate new local state.


Final packaging scan: eight pre-existing frontend debug captures/save-log files were removed from this distribution after verified copies were saved in the external backup. They were historical runtime output, not project source.



## Update - 28 September 2026

The latest source, data, tests, resources and research were synchronized with the existing profile-path sanitizer. The hand-sanitized legacy sources, portable build files, research-tool paths, client storage isolation and release-specific JS5/TLS changes were preserved unchanged. The only launcher edits re-point the cache pairing from OpenRS2 2691 to 2721 (id, reference hash and messages).

The engine and overrides were rebuilt in this release with bundled offline tools. Automated tests used the external paired cache and isolated fixtures. Personal documents, account saves, generated clients/client state, local AI settings and development backups were not copied. Generated build/test state was removed after validation. The refreshed manifest and final checks cover shipped source, runtime and protected package files, and found no personal identifiers.


## Update - 2 October 2026

Updated source and research were sanitized using the established profile-path rules. Portable configuration and hand-sanitized sources were retained. Generated test profiles, archived test binaries, local screenshots, cache, saves, client state and local agent configuration were excluded. Engine, frontend and overrides were rebuilt with the bundled offline tools. Generated build state was removed afterwards, and the final file hashes and personal-path/archive scans were verified. Raw evidence and backups remain outside the public folder.


## Evening update - 2 October 2026

The updated files were sanitized using the same profile-path rules. Engine and lobby overrides were rebuilt with the bundled offline tools. Generated build state was removed afterwards, and the final file hashes and personal-path/archive scans were verified. Raw evidence and backups remain outside the public folder.


## Update - 3 October 2026

Synchronized source, data and research retain the established profile-path sanitization and protected service configuration. Private account-usage and credit-balance sentences were removed from four research notes. The previous archive was moved outside the public folder. Bundled offline tools rebuilt the engine, frontend and overrides. Generated build state is removed after validation; the final manifest and archive verification record hashes and scan results. Cache, real saves, client state, backups and local agent settings are excluded. Raw evidence and reversible backups remain outside this folder.


## Update — 7 October 2026

The native gameplay refresh preserves the existing sanitized service configuration and portable paths. New source and research underwent the established path rewrite. Private account-usage sentences and machine hostnames were removed from research evidence. Alternate-client source, tools and integrations were excluded; both native client seed binaries remain unchanged. Rebuilt source, runtime archives and final package contents are scanned for personal identifiers, common credential patterns and excluded integration symbols. These checks have defined patterns and are not a guarantee that arbitrary secrets can never be present.

The previous release is backed up outside the distribution. Build/test output, characters, cache, generated client binaries, client state and local agent settings are excluded from the package. The dated archive contains a regenerated per-file SHA-256 manifest and is verified entry by entry; its separate checksum travels beside it. Raw validation logs remain outside the distribution.
