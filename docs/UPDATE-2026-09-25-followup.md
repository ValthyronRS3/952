# 950 - Free & Open Source: 25 September follow-up

This update brings the release folder up to date with the latest development work: 6 new and 20 updated source, resource, test and report files. The portable launchers, offline Maven build configuration, twelve hand-sanitized legacy sources and release-specific JS5/TLS frontend changes were preserved.

## Included changes

- Standard equipment siphoning: confirmation, equipment level/tier XP, conservation, item identity and gizmo preservation.
- On-task Slayer helmet accuracy and direct-damage bonuses, plus full helmet protection. Tiered upgrades and the Necromancy spectral-lens unlock remain separate work.
- Ten named ability-bar presets through the action-bar cog: save, load and rename, with persisted settings and preserved cooldowns/adrenaline.
- Combat and Slayer pet reward hooks, including the final Slayer task kill, using earned base XP and existing delivery/persistence safeguards.
- Earlier same-day improvements now synchronized: Slayer VIP task choice, helmet production recipes, Slayer/task and toolbelt data, boss-record aliases, the Death's office collection-log route, and Grand Exchange clerk History/Favourites routing. Boss-record routing does not establish that every boss encounter is implemented.
- Four corrected forum promo banners under `docs/promo`, using only **950 - Free & Open Source**. They are promotional illustrations, not gameplay screenshots.

## Validation performed in this release folder

- Offline engine build/tests/deployment: **2769 tests, 0 failures, 0 errors, 2 skipped**.
- Bundled-toolchain lobby overrides rebuilt against the new engine jar.
- Five focused real-cache acceptance programs passed: four new features (57 checks), Invention item transactions (215 checks), pet delivery (50 checks), Slayer and production interfaces. Protocol checks also passed. Exact program summaries are in `followup-validation-2026-09-25.json`.
- Tests used the paired cache from outside this release and isolated in-memory players; no game server or client was launched. Live client smoke testing remains pending.
- Engine SHA-256: `c687889e837f93bf2384018fe7dd78abf610bd38e5f6a6ba33ea1cfffb167141`.

The prior update's full 216-program acceptance sweep was not repeated. Its 22 known failures are documented in the earlier section of `VALIDATION.md`; this follow-up does not claim they are resolved.

## Sharing and remaining scope

The release remains a development snapshot. See `Valthyron952/reports/four-features-2026-09-25.md` for feature details and limits; that report describes development-tree validation, while the results above were measured in this release.

Generated build state and test logs were removed from the distribution after verification. Existing portable Gradle wrapper files were restored, the manifest refreshed, and the new source/runtime content checked for personal profile paths. The cache, player saves and client state are not included. Backups are outside this release folder.

The old dated `.7z` file in the root is a historical archive and was not rebuilt. It is excluded from `PACKAGE-MANIFEST.json` and must not be nested inside a new release archive. Use the updated folder contents for the current release.
