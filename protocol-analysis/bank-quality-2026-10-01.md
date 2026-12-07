# Bank interaction and utility fixes — 1 October 2026

This change fixes native bank drag prediction, tab/view synchronisation, transaction correctness, and preset editor refreshes. The paired revision-950 cache provides the wire-level behavior; the [RS3 Wiki Bank page](https://runescape.wiki/w/Bank) and [bank rework description](https://runescape.wiki/w/Bank/Rework) provide the intended user behavior.

## Changes

| Area | Result |
| --- | --- |
| Item swaps | Accept the client actors after its optimistic swap, rather than rejecting legitimate drags because their IDs have already exchanged positions. |
| Insert and tab drops | Validate the rotated source actor; append to the chosen tab; retain selected-tab membership at its last gap; handle adjacent tab boundaries. |
| Backpack deposits | Drag deposits only the selected slot. Gaps, empty cells, existing tabs, the Add tab, and All items use the native predicted actor IDs. Existing stacks and placeholders retain their placement. |
| Occupied bank cells | Exchange the dragged backpack item with the bank item atomically. An unnoted non-stackable target withdraws one; a noted or stackable target uses available stack capacity. Notes, modified item identity, full banks, stack limits, and controller changes are checked before commit. |
| Bank-to-destination drags | Withdraw into a chosen backpack slot, merge an existing stack, exchange an occupied backpack slot, equip directly with displacement back to the bank, or transfer to a beast of burden. Destination events and container refreshes are enabled together. |
| Tab lifecycle | Correctly follow customisation through tab reorder/collapse, reject nonexistent tab targets, and make automatic switching deterministic. |
| Reopening | Restore the saved visible tab after the opening recipe resets the client. Keep first-deposit automatic switching and its disabled preference consistent. |
| Refreshes | Selecting a tab, changing its icon, or moving the tab bar avoids rebuilding unchanged bank item actors. Transfers and failed optimistic drags still receive authoritative corrections. |
| Item lifecycle | Preserve unchanged bank item objects; keep native reads current without corrupting packet-diff history; reject invalid removals; keep placeholders free of instance metadata. |
| Quantity input | A drag retires an outstanding X prompt. Same-tick changed-slot guards protect distinct modified items sharing one item ID. |
| Presets | Moving the same augmented selector to a different saved slot no longer creates a duplicate-identity error. Decode preview data once and send only changed preview containers. |
| Chat | Remove routine bank-open and ordinary deposit/withdraw success spam; retain failure messages and server diagnostics. |

No save format migration is introduced.

## Native client evidence

`tools/verify_950_bank_drag.py` reads the actual cache and verifies 19 exact script hashes, drag hooks, branches, actor mutations, tab insertion endpoints, and withdrawal/exchange/equipment chains. `--json` prints the decoded evidence.

- Bank item swap: `13353 → 8917 → 3714 → 14366 → 13796`.
- Insert: `5780 → 14364`; forward/backward rotations change the held source actor to its neighbouring row.
- Tab drop: `5785 → 5792/5787 → 5780`; the destination is the end of the tab.
- Backpack drop: `1616 → 3902 → 8918 → 3969`.
- Backpack deposit: `2347 → 14363 → 14367`; a consumed backpack actor becomes `-1`.
- Occupied-cell exchange: `5786 → 14365`; its non-stackable, unnoted branch requests one item. `14362 → 13796/13798` can clear a depleted held bank actor to `48447` before authoritative compaction.
- Bank-to-backpack/familiar/worn: `3714 → 3968 → 6794/5786`, with destination containers 93, 530, and 94 respectively.

## Verification

**Combined verification after the admin work completed:** the normal project build now passes, and its JAR is identical to the deployed runtime JAR (SHA-256 `0c254730e0b4d15d3954f28fc1e7f09ba803664f404e2e81f0ec5ea29361f2cb`). `tools/Test-950Bank.ps1 -SkipBuild -ProjectBuild -IncludeAdmin` passed all 218 focused tests and all nine acceptance suites. The 90-check bank UI review also passed against the deployed JDK 25 runtime classpath. Server PID 31748, started by the admin agent at 05:37:19 CDT, is running; cache preflight passed and its launch configuration responds with HTTP 200/revision 950. Both features are ready for in-game testing through `Start-950Test.cmd`; the admin command is `;;admin`.

Run `tools/Test-950Bank.ps1` from this workspace. It builds with the project's JDK 8/offline Gradle setup, runs the bank/container/quantity/router and boss-disarm JUnit classes, and runs seven bank acceptance programs plus the Grand Exchange backend acceptance against the actual cache with disposable players. The build uses separate `build-bank-qol` output and `.gradle-bank-qol` project state; tests load the resulting JAR so another agent's normal compilation cannot remove their classes. `-SkipBuild` reruns tests against the existing isolated artifact. Results are written to `logs/bank-qol-results.json` and individual `logs/bank-qol-*.log` files.

Use `-ProjectBuild` for the normal project output and `-IncludeAdmin` to add the admin unit tests and acceptance program. Without `-SkipBuild`, this rebuilds the selected output first. The runner does not deploy or restart anything.

The script never starts, stops, or deploys a server and never edits live player saves or the cache. The Grand Exchange suite uses temporary profiles to check persistence and collection into the shared bank transaction code.

Verified results:

- JDK 8/offline build: `compileJava`, `compileTestJava`, `writeRuntimeClasspath`, and `jar` passed with the final production bank changes (1m49s; JAR written at 05:25:35 CDT).
- All 186 focused JUnit tests pass, including shared boss-disarm transaction tests.
- All seven bank acceptance programs pass, including encrypted-input tab/drag checks, equipment/familiar transfers, PIN/deposit-box coverage, and preset editing. The UI review has 90 checks, UI pass 2 has 107, and presets have 239 assertions.
- The shared Grand Exchange backend acceptance passes 147 checks with autofill disabled, including full-bank and placeholder collection.
- The item catalogue acceptance decodes all 63,710 cache definitions, completes 51,670 real deposit/save-snapshot/withdraw round trips, and checks 9,934 note withdrawal links. It also verifies controller veto/mutation, capacity refusals, and modified item state.
- The independent Python drag verifier passes all 19 pinned client scripts.

Earlier concurrent-build issue (resolved): while the admin tool was being implemented, one rebuild failed on unfinished `Native950AdminActions` references and another compilation removed shared class output during testing. The initial bank pass was verified against an isolated successful JAR with the corrected metadata-aware acceptance fixture. The combined verification above supersedes that fallback: the current source tree builds successfully and both features are deployed together.

The old Python bank UI/mount verifiers still assert the pre-remap root component 693 and fail on this cache's remapped layout. They were not changed or counted as passing. The current Java bank acceptances check the mounted bank and packet lifecycle; the new Python verifier checks the affected drag scripts independently of the root layout.

## Remaining parity and live checks

This does not establish complete retail bank parity. Existing limits remain: Diango retrieval, direct costume-room storage, cleanup reclamation, persisted native tab/preset names, worn-item-to-preset dragging, and separate tab membership for modified items sharing an item ID. That last limitation comes from the existing membership-by-item-ID save model. Empty bank rows still compact immediately. Familiar storage uses a compact list, so a drop beyond its last occupied slot appends to the first free position rather than retaining a sparse visual slot.

Manually check mouse feel, scrolling and search focus, horizontal/vertical tab drags, full-bank exchanges, noted exchanges, and reopening a custom tab in the native client. Automated encrypted-packet tests establish the server and client-script contracts, not rendered pointer behavior.

The initial isolated snapshot remains at `Valthyron952/build-bank-qol/libs/valthyron-952-1.0-UNTRACKED.jar`. The current combined build is `Valthyron952/build/libs/valthyron-952-1.0-UNTRACKED.jar`, identical to `OpenNXT/runtime/lib/valthyron-952-1.0-UNTRACKED.jar`. The follow-up verification confirmed the admin agent's deployment and running server; another restart was unnecessary.
