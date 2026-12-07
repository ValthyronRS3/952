# Per-player native interface layouts

Implemented against the current 950.1 client and read-only cache2721. The earlier [protocol research](interface-layout-persistence-950-2026-09-29.md) remains the evidence record; this document tracks the implementation.

## Saved state and protocol

- Character feature241 stores version1 of the native packed layout projection:925 integer words covering90 layout slots in active bank8 and Custom1–4 banks6,7,12,13, plus names, canvas dimensions and layout metadata. Positions, sizes, docking relationships, visibility and alpha retain their native packing. Scratch/edit-mode variables are excluded.
- Client opcode14 is decoded from its final-chunk byte and typed BEu16/BEi32 records. The input schema admits1082 exact current-cache server-permanent integer definitions, but only925 layout words reach the character save. Definitions, editor scripts, components and supporting enums are pinned with1158 SHA-256 checks.
- Multipart updates are deltas. They are bounded, staged on the owning session, merged only on the final chunk and checkpointed before the empty server ACK136. Explicit zeros survive. Incomplete uploads leave the previous durable layout intact. Failed writes restore the previous in-memory feature and close without acknowledging. A trade's temporary checkpoint freeze defers the completed update until persistence resumes.
- Unknown future versions remain opaque; edits do not destroy them. Unknown future words in the recognized format survive known edits but are never sent to the current client. Partial metadata masks preserve unrelated baseline bits.

## Login and Edit Mode

The authenticated handoff loads the saved projection and overlays it onto the existing login server-permanent variables before the login response creates interfaces. Initializers preserve saved geometry and docking. Visibility is reconciled for43 supported permanent layout slots only when their exact native owner is mounted: core HUD, skills/action bar, prayers, emotes, music, ability/spell panels, chat, metrics, grouping, activity tracker, buffs/debuffs and XP popups. Transient boss, bank, dialogue and service windows are not recreated from a visibility claim. Equipment and other HUD initializers retain content/events setup while omitting their default geometry writes for saved characters.

Gameplay Settings → Edit Mode and the native interface-manager entry open1475 at1477:693. The server captures live geometry into scratch9 before the native onLoad runs. Actual Save notification1475:48 supports all four custom slots, invokes the native save/exit script, and persists the resulting upload. Close cancels, Reset reloads active8 without leaving the editor, and Settings waits for the editor's asynchronous close acknowledgement before opening its new page.

## Validation

Final combined verification passed against the packaged Java jar:

- Java build and56 focused JUnit tests in5 suites; no failures/errors.
- Layout acceptance:20726 checks,22 encrypted inputs,6841 decoded frames, including all43 mounted permanent owners. Covers all925 saved words, final/partial/delta/zero behavior, disposable disk profiles, logout/relogin, two-player isolation, opaque/future state, injected disk failure, deferred checkpoints, first-login defaults, equipment initialization and editor ownership/save/reset/cancel sequencing.
- Interfaces/Camera regression:19078 checks,91 encrypted inputs,6284 decoded frames.
- Full packaged cache preflight, including all1158 layout pins.
- Kotlin integration compilation and28 login packet-policy checks, exit0.

Java artifact: `Valthyron952/build/libs/valthyron-952-1.0-UNTRACKED.jar`, SHA-256 `A75BDE4FB66EE6F01904377B21280CF6940520E31AD5B1B6BA4A4B469BA8AF2B`. Kotlin validation classes are isolated under `tools/layout-pass/kotlin-classes`. [Private account-usage detail omitted.]

Reproduce with `tools/layout-pass/Test-InterfaceLayouts.ps1`; use `-SkipBuild` only with the current packaged Java artifact. Resources are reproducible with `tools/layout-pass/generate-resources.py`. Logs are under `protocol-analysis/layout-pass-validation-2026-09-29` and `tools/layout-pass/kotlin-*.log`.

## Practical limits

These tests exercise protocol, saves and emitted client scripts; they do not render the native client. Moving/resizing, switching presets and relogging at different window resolutions still need an in-game visual check. The native upload is throttled: an immediate process termination/logout can lose local edits that the client has not transmitted. The server guarantees restoration of the last completed persisted upload, not unseen client state. Layout sharing/import and interfaces with no implemented native owner remain outside this change.

Changes are built locally; the running server and deployed runtime have not been replaced.
