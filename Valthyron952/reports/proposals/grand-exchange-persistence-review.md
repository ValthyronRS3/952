Grand Exchange persistence proposal - approved and activated

The exchange must move items/coins from a character into persistent order escrow, and later move collections back. Saving character and market files separately would permit item loss or duplication if a process or disk write fails between those writes.

Approved concrete implementation
- Extend Native950SaveStore with loadExchange() and saveExchange(character,expectedLedger,futureLedger). The ledger stays under the existing native character save directory as .native950-exchange.ledger.
- A checksummed .native950-exchange.intent contains the full future ledger and optional initiating-character snapshot plus SHA256 hashes of their original files. Force this intent before replacing either target.
- Recover this journal before every native profile read, checkpoint and paired player trade. Validate BOTH target hashes before writing either target; reject external divergence, malformed state, symbolic links and overlapping trade/GE journals.
- Reuse the existing directory lock, forced temporary writes, atomic same-directory moves, profile validation, migration backups and session checkpoint suppression. Reconnect after uncertain failures; never roll back a committed intent with old RAM.
- Matching itself only moves already-escrowed ledger balances. Offline counterpart character saves do not need modification.
- Keep source backups and fault-injection tests for failure before intent, after intent, after character write, after ledger write and before retirement; also test checksum corruption, external divergence and repeated recovery.

Risk and review
Automatic approval review initially rejected applying this shared recovery edit without explicit user approval because a defect could corrupt profiles or ledger state across characters. Neither rejected operation applied live persistence changes. The user subsequently explicitly approved the reviewed save/escrow activation. The facade, SaveStore hooks and recovery tests are now integrated in production, and the normal build and initial deployment have completed.

Review checkpoint completed (23 September 2026)

Historical reviewed copies and the exact SaveStore patch remain under tools/ge-persistence-proposal. Active facade, SaveStore and BackendAcceptance are under Valthyron952/game/com/rs/game/player/client; JournalTest is under Valthyron952/tests/modern947. Matching/escrow, transfers, amendments, history, limits, favourites, inactivity and autofill were reviewed before applying the approved production changes.

Isolation evidence: 55 focused JUnit tests; 147 actual-cache player-only checks; 13 actual-cache autofill checks; independent 100000-operation conservation audit. Fault cases include all seven journal write stages, malformed/external-diverged targets, overlapping journals, and reconnecting then collecting exactly once. No live profiles were changed during those isolated tests. Approved live test-account transactions were subsequently exercised after deployment.

See protocol-analysis/grand-exchange-backend-950-evidence.md for implementation contracts, test scope, evidence and explicit compatibility limits. The user-approved activation has completed; completed live checks and remaining compatibility limits are described in the dedicated handoff.

Final combined checkpoint: 2,576 isolated regression tests passed, paired-cache startup preflight passed, and 37 actual encrypted UI-to-economy assertions over 64 inputs passed with disposable saved accounts. This was the preactivation isolated checkpoint, not a claim that all client rendering had been checked.


Approved production checkpoint

Initial engine SHA256: 2769DEF07A84B91A4D3CA8F131647AF42BED436795568D4969E103F1B961C88D. Stopped-server full player-directory and previous-runtime backup: backups/grand-exchange-activation-20260923-045643. Normal Gradle build: 264 suites; 2,576 tests discovered, 2,574 passed, 2 skipped, zero failures and errors. The activated SaveStore/facade matched the reviewed copies byte-for-byte. Production-classpath backend acceptance passed 147 player-only and 13 autofill checks using disposable profiles.

The initial deployed client bought one log at 918 coins after reserving 963, and collected the log plus the 45-coin refund. Selling that log at 918 charged 18 coins in seller tax and produced 900 net coins. Collect All left 945 coins in the pouch and 37 in the backpack. Sale History displayed both transactions. Saving a favourite and selecting it to reopen the buy draft worked.

The native tax-version flag is now enabled and was verified in the live client: a one-log sale at 918 previews 900 net coins, reports 900 received after completion, and exposes a 900-coin collection. The 872-coin pending buy survived a full server/client restart, remained unfilled below guide price, and detail cancellation returned exactly 872; collection restored the previous balance. Favourites and the buying-limit countdown survived reconnect. Live testing also exposed the separate overview red X route; all eight buttons are now mapped to the checked cancellation path and passed encrypted-input regressions. That final red-X correction was validated by cache and packet acceptance, not a further on-screen session.

Operator recovery guidance and final deployment follow-up: GRAND-EXCHANGE-950.md and HANDOFF-GRAND-EXCHANGE-2026-09-23.md.

## Final deployed checkpoint - 23 September 2026

Final engine SHA256: `1318B7EB00088F2369FAC9EB5C002F95C2CE4CA10A6315B7FC62F05B7B90E169`. Server PID 9064 and Vulkan client PID 22664 were left running; the client was reopened at login for the user. `grandExchange.autoFill=true` remains enabled. The final stopped-server snapshot, including the ledger, all profiles and matching prior runtime, is `backups/grand-exchange-final-20260923-052123`. The original preactivation snapshot remains `backups/grand-exchange-activation-20260923-045643`.

Final UI-only follow-up: 40 focused Grand Exchange JUnit tests passed, zero skipped/failures/errors; paired-cache startup preflight passed; 688 native/cache bindings passed; economic UI acceptance passed 78 checks over 176 encrypted inputs, including all eight overview Abort buttons and malformed/stale/duplicate input rejection. Full initial production regression remains 2,574 passed plus 2 skipped (2,576 discovered). The latest Gradle XML now contains the focused run; it does not replace that earlier full-suite record.

Live testing used only disposable account z. After the original purchase/sale round trip and one additional one-log sale to verify native net text, z has 1,845 pouch coins, 37 backpack coins and four backpack logs; no offers or claims were left outstanding. The main account x profile remained byte-for-byte unchanged against the preactivation backup. The diagnostic clerk was a transient spawn and was removed by the final restart. Use a normal Grand Exchange clerk, or `;;npc 1419` for local diagnostics.

Known UI limitation: native CS2 estimates multi-item tax from aggregate gross, whereas the service applies the Wiki's per-item rounded tax. For example, 100 items at 918 incur 1,800 actual tax, but the native estimate is 1,836. The claim container, ledger and collected balance are exact. Do not distort gross execution packets or economic tax to hide this display difference. The inherited pouch and ordinary coin-stack caps and unverified non-note shared buying-limit groups are documented in GRAND-EXCHANGE-950.md.
