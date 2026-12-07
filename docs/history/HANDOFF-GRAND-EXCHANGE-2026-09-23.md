# Grand Exchange handoff - 23 September 2026

User request: a working native 950 Grand Exchange using current RuneScape Wiki mechanics where verified, with an operator setting for single-player autofill. Target: 950RevTest only.

## Approved production activation

The user explicitly approved the reviewed save/escrow activation. Production source is fully integrated and the normal Gradle build passed. The initial activated engine was deployed; the live client has completed buy, refund, sale, collection, history and favourite checks. No further approval is required for the already-authorized implementation and testing.

Initial activated engine SHA256: `2769DEF07A84B91A4D3CA8F131647AF42BED436795568D4969E103F1B961C88D`.
Stopped-server complete player-directory and prior runtime backup: `backups/grand-exchange-activation-20260923-045643`.
Original source/runtime implementation backup: `implementation-backup/2026-09-23-grand-exchange-030950`.

The previous automatic-review rejection is historical: rejected writes were not applied, then the user approved the reviewable proposal. The approved files were copied into production and verified byte-for-byte against their review copies:
- SaveStore before activation: `EC07E4DAB4EFC2D909A509FDF42FC8196780DACBA6607ACB1FE87ED7C5980CF2`.
- Activated reviewed SaveStore: `CD20BBA00967E2DDF31541588108C5C9CFD887FDE6C7A5A1BC95854EAD7A8E33`.
- Activated reviewed facade: `40993C457CDFC9C2FD1D9178676DEAC58034A2441911467154ED67788168E95C`.

Production facade, SaveStore and BackendAcceptance are in `Valthyron952/game/com/rs/game/player/client`; JournalTest is in `Valthyron952/tests/modern947`. Copies in `tools/ge-persistence-proposal` are retained review history. A normal source build no longer needs staged sources supplied manually.

## Live verification

The initial deployed client bought one log at 918 coins after reserving 963, and collected the log plus the 45-coin refund. Selling that log at 918 charged 18 coins in seller tax and produced 900 net coins. Collect All left 945 coins in the pouch and 37 in the backpack. Sale History displayed both transactions. Saving a favourite and selecting it to reopen the buy draft worked.

The native tax-version flag is now enabled and was verified in the live client: a one-log sale at 918 previews 900 net coins, reports 900 received after completion, and exposes a 900-coin collection. The 872-coin pending buy survived a full server/client restart, remained unfilled below guide price, and detail cancellation returned exactly 872; collection restored the previous balance. Favourites and the buying-limit countdown survived reconnect. Live testing also exposed the separate overview red X route; all eight buttons are now mapped to the checked cancellation path and passed encrypted-input regressions. That final red-X correction was validated by cache and packet acceptance, not a further on-screen session.

Packet acceptance and live visual checks are distinct; the final checkpoint below records both scopes. Initial hashes above are retained as historical deployment evidence.

## Implemented behavior

Native clerk Exchange/History/Sets/Favourites, eight offer slots, buy search32, inline quantity114 and i64 price120, user percentages, buy limits/countdown, local recent execution price, native offer84/36 and longvarp165/10, native collect109 at bankers/booths/dialogue, Sets Buy set, 18 saved favourites and 40 history rows. Bindings have paired-cache/native-executable evidence; do not revert to 910 packet/component guesses.

The durable detached book supports best-price/time real matching, atomic amendments, partial fills, refunds, seller tax, four-hour buying limits, seven-day offline pause, history, favourites and local recent prices. Optional autofill crosses known guide prices only after real orders. A forced checksummed intent couples a future initiating profile and ledger; offline matching writes only escrow in the ledger. The catalogue is a 22 September 2026 Wiki snapshot, with 950-native eligibility, reciprocal notes and inherited shard support.

`server-settings.properties` sets `grandExchange.autoFill=true` for this single-player server. False uses actual player orders only. Start-950Server passes an absolute settings path. Restart is required after changing it; malformed configured settings refuse startup. Compatibility limits, including legacy pouch/coin-stack capacity and unproved non-note shared-limit groups, remain explicit in `GRAND-EXCHANGE-950.md`.

## Validation

- Normal production Gradle `test`, `jar`, `writeRuntimeClasspath`: 264 suites; 2,576 tests discovered, 2,574 passed, 2 skipped, zero failures and errors. XML: `Valthyron952/build/test-results/test`, initial activation run completed 04:56:42 local time.
- Paired-cache full startup preflight passed.
- Fresh production-classpath backend acceptance: 147 player-only checks and 13 autofill checks; all used generated OS-temp profiles. Seven write-failure points include same-process reconnect and exact recovery/collection.
- 55 focused matching/recovery/SaveStore tests; independent 100,000-operation item/coin conservation audit.
- Native UI acceptance: 35 assertions / 27 encrypted inputs; banker dialogue: 30 assertions / 18 inputs; Sets: 183 recipes, 2,451 checks / 951 inputs.
- Disposable-account economic UI acceptance: 37 checks / 64 encrypted inputs, including actual journalled buy/sell/autofill/amend/refund/collection/favourites, three-billion-coin partial claims and stale-history guards. Log: `temp/ge-economic-ui-review/acceptance.log`.
- Earlier isolated integration records remain in `temp/ge-integration-review`. These are acceptance evidence, distinct from the live observations above.

The two skipped production checks are `Native950QuantityInputTest.independentlyInspectedFilesPassPinsAndEverySingleFileDriftIsRejected` and `Native950VarWireTest.serverPacketNamesAgreeWithVerifiedNamesTomlWhenItIsAvailable`.

## Persistence operations

Back up the ENTIRE native player directory with the server stopped. Character files, `.native950-exchange.ledger`, `.native950-exchange.intent` and any paired-trade intent belong to the same snapshot. Never delete a pending intent to clear an error. Include the hidden/dot-prefixed ledger and intent files in the stopped-server backup. Run only one authoritative server process per save directory. Do not downgrade by replacing only the jar with a build that ignores Exchange journals; a rollback must restore a matching complete save-directory snapshot and its compatible server build. Recovery failures can block native character reads/checkpoints as well as Exchange actions. Preserve the original files and logs for diagnosis instead of deleting an intent or independently restoring one character.

Shared lifecycle: Session.onLogin after interactions bootstrap; onLogout before persistence unbind; World.tick even with no sessions; listener refreshes native UI. Interactions owns packet/navigation/clerk/booth routes, with Favourites before general GE selection. Router passes the actual banker NPC to dialogue.

## References

- `GRAND-EXCHANGE-950.md`: operator settings, gameplay and compatibility limits.
- `protocol-analysis/grand-exchange-backend-950-evidence.md`: backend invariants, fault tests and API.
- `protocol-analysis/ge-catalog-950-mechanics.md`, catalogue/favourites/UI reports and pinned resources.
- `Valthyron952/reports/proposals/grand-exchange-persistence-review.md`: review and explicit-approval history.

No changes to AstraNXT or 950OpenSource are part of this activation.

## Final deployed checkpoint - 23 September 2026

Final engine SHA256: `1318B7EB00088F2369FAC9EB5C002F95C2CE4CA10A6315B7FC62F05B7B90E169`. Server PID 9064 and Vulkan client PID 22664 were left running; the client was reopened at login for the user. `grandExchange.autoFill=true` remains enabled. The final stopped-server snapshot, including the ledger, all profiles and matching prior runtime, is `backups/grand-exchange-final-20260923-052123`. The original preactivation snapshot remains `backups/grand-exchange-activation-20260923-045643`.

Final UI-only follow-up: 40 focused Grand Exchange JUnit tests passed, zero skipped/failures/errors; paired-cache startup preflight passed; 688 native/cache bindings passed; economic UI acceptance passed 78 checks over 176 encrypted inputs, including all eight overview Abort buttons and malformed/stale/duplicate input rejection. Full initial production regression remains 2,574 passed plus 2 skipped (2,576 discovered). The latest Gradle XML now contains the focused run; it does not replace that earlier full-suite record.

Live testing used only disposable account z. After the original purchase/sale round trip and one additional one-log sale to verify native net text, z has 1,845 pouch coins, 37 backpack coins and four backpack logs; no offers or claims were left outstanding. The main account x profile remained byte-for-byte unchanged against the preactivation backup. The diagnostic clerk was a transient spawn and was removed by the final restart. Use a normal Grand Exchange clerk, or `;;npc 1419` for local diagnostics.

Known UI limitation: native CS2 estimates multi-item tax from aggregate gross, whereas the service applies the Wiki's per-item rounded tax. For example, 100 items at 918 incur 1,800 actual tax, but the native estimate is 1,836. The claim container, ledger and collected balance are exact. Do not distort gross execution packets or economic tax to hide this display difference. The inherited pouch and ordinary coin-stack caps and unverified non-note shared buying-limit groups are documented in GRAND-EXCHANGE-950.md.
