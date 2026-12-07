# Native 950 Grand Exchange backend - approved production checkpoint, 23 September 2026

The user explicitly approved save/escrow activation. The reviewed backend and shared SaveStore hooks are integrated in production, and the initial normal build/deployment completed. Initial engine SHA256: `2769DEF07A84B91A4D3CA8F131647AF42BED436795568D4969E103F1B961C88D`; stopped-server save/runtime backup: `backups/grand-exchange-activation-20260923-045643`. The review copies remain archived under `tools/ge-persistence-proposal`.

## Production implementation

- Production helpers: `Native950GrandExchangeBook`, `Native950GrandExchangeJournal`, `Native950GrandExchangeTransfer` under `Valthyron952/game/com/rs/game/player/client`.
- Active facade: `Valthyron952/game/com/rs/game/player/client/Native950GrandExchange.java`.
- Active SaveStore: `Valthyron952/game/com/rs/game/player/client/Native950SaveStore.java`; historical reviewed copy and exact patch remain under `tools/ge-persistence-proposal`.
- Journal regressions: `Valthyron952/tests/modern947/Native950GrandExchangeJournalTest.java`.
- Cache-backed disposable-account acceptance: `Valthyron952/game/com/rs/game/player/client/Native950GrandExchangeBackendAcceptance.java`.
- Book tests: `Valthyron952/tests/modern947/Native950GrandExchangeBookTest.java`.

The matching engine prioritizes best price, then order arrival, executing at the older resting order's quote. Buy reserves, unsold item reserves, transferred gross, seller tax, outstanding collections, account history (40 rows), four-hour buy limits, 18 favourites and the last ten local execution prices are durable. Market identities/reciprocal notes, guide prices, limits, bond transforms and per-item 2% tax come from the separate paired-cache catalogue and pinned wiki snapshots. There is no runtime network lookup.

Partial fills preserve both proceeds and unmatched escrow. Atomic amendments take a TOTAL quantity including completed fills, retain prior executions/collections, reserve or return only the difference and lose time priority. Cancelling releases only unfilled escrow; collecting a finished offer empties its slot only after both claims are exhausted. Stale offer IDs, replayed collections, modified item instances, invalid notes/currency and checked-long overflows are refused. Concurrent live endpoint identities for the same canonical account are refused as a second layer behind world login ownership.

Player matches run before optional operator-controlled guide-price autofill. Autofill only crosses a known verified guide price within the submitted limit; it observes buy limits and seller tax. It does not use cache value as a synthetic price. History/recent-price statistics describe this local market's real completed executions, including explicitly enabled synthetic trades, rather than fabricated Jagex market history.

The native account receives fill notifications even when walking/away from the Exchange. Economic actions have stricter movement/combat/controller/session guards. Inactivity uses persisted last-seen time: after more than seven days offline, unmatched offers stop participating. Login resumes them at new order identities/time priority while preserving all balances and fills; online ticks and disconnect checkpoints maintain last-seen. Source for this behavior is the paired research snapshot `temp/top50/wiki/r6-survey/Grand_Exchange.wikitext`, paragraph at line 111, from the RS Wiki Grand Exchange article.

## Atomicity and recovery

The `.native950-exchange.ledger` lives in the configured native player directory. Every change uses the existing SaveStore directory lock and guarded atomic writes. A checksummed, forced `.native950-exchange.intent` contains a complete future ledger and optional future initiating profile, plus hashes of both original targets. Recovery validates BOTH targets against original/future bytes before changing either. Malformed/modified targets, unsafe filesystem entries and simultaneous pair-trade/GE intents fail closed.

Offline matching changes ledger escrow only; it never loads or rewrites the counterpart's profile. Only debit/collection/amendment actions changing a backpack, bank or pouch include a profile in the journal. Those actions first produce a detached complete future snapshot; the session suppresses ordinary/logout checkpoints before journalling. After commit it publishes the matching detached RAM plan and updates the session baseline. Uncertain disk failures disconnect the initiating endpoint with checkpoints still suppressed. A fresh ready session reloads/reconciles the ledger through its fresh store; recovery is not stuck behind the old failed in-memory Hub.

Collection plans preserve ordinary item metadata boundaries, bank placeholders, unchanged equipment/inventory identities, and controller decisions. Capacity allows a partial transfer, explicitly explains that the remainder stays claimable, and subtracts only the actually committed amounts. Bank collection routes items to bank; coins follow local pouch/backpack compatibility handling.

## Verification

- Initial normal production Gradle run: **2,574 passed, 2 skipped, 2,576 discovered across 264 suites; zero failures/errors**.
- The production SaveStore and facade matched their reviewed source bytes exactly. Both backend acceptance modes below were rerun against fresh production classes/resources, without staged-class shadows.

- **55 focused JUnit tests passed**: matching/priority/partial fills/self-buy/amendments/inactivity/price-history/codec; seven-stage GE journal fault recovery; all existing SaveStore tests.
- **147 real-cache acceptance checks passed with autofill=false**: two-profile partial and offline matching; seller tax; refunds; noted/unnoted collection; full backpack/full bank; placeholder refill; simultaneous bank+coin collection; >signed-int proceeds collected in batches; live stale/modified guards; exact amendment funding; all seven write-failure stages followed by same-process reconnect/cancel/collect; seven-day login refresh/priority; duplicate live profile protection.
- **13 real-cache acceptance checks passed with autofill=true**: known-guide crossing/overbid refund, non-crossing refusal, seller tax, untradeable purchased bond conversion.
- Independent sibling-agent audit: **100,000 randomized submit/amend/cancel/collect/serialize operations passed** item and coin conservation with/without autofill. Review found and fixed failed-Hub reconnect liveness plus lifetime-returned-escrow amendment accounting; exact regressions cover both.
- All acceptance player files are generated under separate `native950-ge-acceptance-*` OS temporary directories. No running user's items, coins or profile was used.

The native UI/wire and catalogue have separate cache/packet acceptance reports. Initial live observations are distinct from those headless tests:

The initial deployed client bought one log at 918 coins after reserving 963, and collected the log plus the 45-coin refund. Selling that log at 918 charged 18 coins in seller tax and produced 900 net coins. Collect All left 945 coins in the pouch and 37 in the backpack. Sale History displayed both transactions. Saving a favourite and selecting it to reopen the buy draft worked.

The native tax-version flag is now enabled and was verified in the live client: a one-log sale at 918 previews 900 net coins, reports 900 received after completion, and exposes a 900-coin collection. The 872-coin pending buy survived a full server/client restart, remained unfilled below guide price, and detail cancellation returned exactly 872; collection restored the previous balance. Favourites and the buying-limit countdown survived reconnect. Live testing also exposed the separate overview red X route; all eight buttons are now mapped to the checked cancellation path and passed encrypted-input regressions. That final red-X correction was validated by cache and packet acceptance, not a further on-screen session.

## Integration API

`Native950GrandExchange.onLogin(player)` runs once after the session endpoint is ready and interactions bootstrap has completed. `onLogout(player)` runs before persistence unbinding; it does not require the disconnected channel to be active. `tick()` runs on the native world thread and internally throttles to 60 seconds. `setListener(Consumer<Player>)` refreshes the native UI after committed changes. Root owns those shared hooks.

The facade exposes eight nullable snapshot slots; submitBuy/submitSell; cancel; atomic update(totalQuantity,newPrice); collect(items,coins,noted[,toBank]); immutable history; favourites/setFavourites; recentPrice(-1 until locally traded); remainingBuyLimit; buyLimitReset(epoch milliseconds or zero). Offer gross is pretax; claimable coins are actual net/refund. Native collection's virtual billion-coin display item 54830 never enters real inventory.

## Operator recovery

Include the hidden/dot-prefixed ledger and intent files in the stopped-server backup. Run only one authoritative server process per save directory. Do not downgrade by replacing only the jar with a build that ignores Exchange journals; a rollback must restore a matching complete save-directory snapshot and its compatible server build. Recovery failures can block native character reads/checkpoints as well as Exchange actions. Preserve the original files and logs for diagnosis instead of deleting an intent or independently restoring one character.

## Deliberate limits and policies

- The current Player money pouch and ordinary coin stack are each signed-int capped. Buy funding can therefore use at most their combined available value in one action; the UI and ledger support long prices, but this pass does not rewrite the legacy Player money representation. Higher-value sale proceeds remain durable and collectable in capacity-limited batches.
- Exact cross-item/shared variant buy-limit groups are not guessed. Verified reciprocal notes share the canonical base limit; unproved non-note groups remain separately keyed and need later evidence.
- The wiki permits self-buying, even after a normal buy limit is exhausted. The local implementation permits that and charges seller tax. It does not advance/consume the external-purchase allowance for self-trades; that timer/count choice is an explicitly documented local inference because the wiki does not specify it.
- Buy debit priority is pouch then backpack. Collected money goes to pouch, then ordinary backpack coins if capacity permits; the bank destination applies to items. Exact retail overflow/bank precedence was not established, so this is stated compatibility policy.
- This is a self-hosted local exchange, with the operator's optional synthetic liquidity. It has no Jagex server, companion app, external market, or cross-server access. Use one authoritative server process per save directory.

## Final deployed checkpoint - 23 September 2026

Final engine SHA256: `1318B7EB00088F2369FAC9EB5C002F95C2CE4CA10A6315B7FC62F05B7B90E169`. Server PID 9064 and Vulkan client PID 22664 were left running; the client was reopened at login for the user. `grandExchange.autoFill=true` remains enabled. The final stopped-server snapshot, including the ledger, all profiles and matching prior runtime, is `backups/grand-exchange-final-20260923-052123`. The original preactivation snapshot remains `backups/grand-exchange-activation-20260923-045643`.

Final UI-only follow-up: 40 focused Grand Exchange JUnit tests passed, zero skipped/failures/errors; paired-cache startup preflight passed; 688 native/cache bindings passed; economic UI acceptance passed 78 checks over 176 encrypted inputs, including all eight overview Abort buttons and malformed/stale/duplicate input rejection. Full initial production regression remains 2,574 passed plus 2 skipped (2,576 discovered). The latest Gradle XML now contains the focused run; it does not replace that earlier full-suite record.

Live testing used only disposable account z. After the original purchase/sale round trip and one additional one-log sale to verify native net text, z has 1,845 pouch coins, 37 backpack coins and four backpack logs; no offers or claims were left outstanding. The main account x profile remained byte-for-byte unchanged against the preactivation backup. The diagnostic clerk was a transient spawn and was removed by the final restart. Use a normal Grand Exchange clerk, or `;;npc 1419` for local diagnostics.

Known UI limitation: native CS2 estimates multi-item tax from aggregate gross, whereas the service applies the Wiki's per-item rounded tax. For example, 100 items at 918 incur 1,800 actual tax, but the native estimate is 1,836. The claim container, ledger and collected balance are exact. Do not distort gross execution packets or economic tax to hide this display difference. The inherited pouch and ordinary coin-stack caps and unverified non-note shared buying-limit groups are documented in GRAND-EXCHANGE-950.md.
