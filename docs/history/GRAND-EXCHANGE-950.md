# Grand Exchange for revision 950

Status: the user explicitly approved save/escrow activation. The reviewed persistence code is integrated in production, the normal build passed, and the initial Exchange build was deployed and exercised in the live client. Live tax display and restart/cancellation checks are complete; final deployment details and remaining compatibility limits are recorded below.

## Server setting

Edit `server-settings.properties`, then restart the server:

```properties
grandExchange.autoFill=true
```

`true` matches real player offers first, then supplies eligible remaining trades at the known guide price. A buy price must meet or exceed that guide; a sell price must be at or below it. Buying limits and seller tax still apply. `false` uses real player orders only. Items without a verified positive guide price never autofill. An absent configuration in an embedded/test server defaults to false; malformed configured settings refuse startup.

## Player flow

Use Exchange on a Grand Exchange clerk. The native management screen contains Grand Exchange, Sale History, Sets and Favourites. Create a buy offer by searching; create a sell offer by selecting a backpack item. Set quantity and price, then confirm. Completed and partial fills remain in the collection slots until collected; cancellation returns only the unfilled escrow. Bankers (including Talk-to dialogue) and bank booths expose the native collection box. Sets also offers Buy set; Favourites stores 18 shortcuts, and Sale History retains 40 completed/cancelled rows.

The local world uses eight offer slots. Item eligibility is derived from the 950 native search predicate and cache definitions, including reciprocal notes and LootShare shards. The pinned RuneScape Wiki guide-price and buy-limit catalogue was captured on 22 September 2026; it is an offline snapshot, not a live market feed.

## Matching and current rules

The ledger retains partial fills, price-improvement refunds, cancellations, atomic quantity/price amendments and uncollected proceeds across restarts. Sellers pay 2% tax rounded down per item; items below 50 coins incur no tax and bonds are exempt. Four-hour buying limits begin with successful purchases, with the remaining limit/countdown shown in the offer screen. Real offers match by best price then arrival and execute at the resting offer price; this is the local server's deterministic policy, not a claim about undisclosed Jagex implementation details.

The recent-trading-price field averages the last ten executions on this local Exchange. After more than seven days offline, outstanding offers pause; login restores them at the back of their price queue without losing their reserves, completed fills or claims. Online players receive fill notifications while away from the Exchange.

## Current compatibility limits

The existing money pouch and ordinary coin stack each hold at most 2,147,483,647 coins. A buy can therefore reserve at most 4,294,967,294 coins from both together. The native UI and ledger support larger prices and seller proceeds, but those proceeds must be collected in batches as capacity becomes available. This pass does not migrate the character's legacy money representation.

Reciprocal noted items use their base item's buying limit. Other shared-limit groups have not been inferred without evidence. Self-trades are permitted and taxed; whether they advance a buying-limit timer is not specified by the reference, so this server leaves external-purchase allowance unchanged. Collected money goes to the pouch, then backpack; the bank destination applies to items.

## Persistence and backups

The active ledger is `.native950-exchange.ledger` inside the native character-save directory. Pending durable commits use `.native950-exchange.intent`. Back up the entire save directory together with the server stopped; copying individual character files without their market ledger cannot preserve escrow consistency. Never delete a pending intent to clear an error. Recovery validates checksums and original/future file hashes and refuses to overwrite divergent files.

Include the hidden/dot-prefixed ledger and intent files in the stopped-server backup. Run only one authoritative server process per save directory. Do not downgrade by replacing only the jar with a build that ignores Exchange journals; a rollback must restore a matching complete save-directory snapshot and its compatible server build. Recovery failures can block native character reads/checkpoints as well as Exchange actions. Preserve the original files and logs for diagnosis instead of deleting an intent or independently restoring one character.

The character file schema remains unchanged. The Exchange journal atomically couples each initiating character's future inventory/bank/pouch snapshot with the next full ledger. Matching offline orders moves escrow inside the ledger without rewriting the offline owner's character.

## Initial production deployment and live checks

Initial activated engine SHA256: `2769DEF07A84B91A4D3CA8F131647AF42BED436795568D4969E103F1B961C88D`. Stopped-server player-directory and previous-runtime backup: `backups/grand-exchange-activation-20260923-045643`.

The initial deployed client bought one log at 918 coins after reserving 963, and collected the log plus the 45-coin refund. Selling that log at 918 charged 18 coins in seller tax and produced 900 net coins. Collect All left 945 coins in the pouch and 37 in the backpack. Sale History displayed both transactions. Saving a favourite and selecting it to reopen the buy draft worked.

The native tax-version flag is now enabled and was verified in the live client: a one-log sale at 918 previews 900 net coins, reports 900 received after completion, and exposes a 900-coin collection. The 872-coin pending buy survived a full server/client restart, remained unfilled below guide price, and detail cancellation returned exactly 872; collection restored the previous balance. Favourites and the buying-limit countdown survived reconnect. Live testing also exposed the separate overview red X route; all eight buttons are now mapped to the checked cancellation path and passed encrypted-input regressions. That final red-X correction was validated by cache and packet acceptance, not a further on-screen session.

## Evidence

- Requested reference: https://runescape.wiki/w/Grand_Exchange
- Cache/native catalogue derivation: `protocol-analysis/ge-catalog-950-mechanics.md` and `ge-catalog-950-evidence.json`.
- Economic persistence proposal: `Valthyron952/reports/proposals/grand-exchange-persistence-review.md`.
- Reviewable recovery patch: `tools/ge-persistence-proposal/Native950SaveStore.patch`.

## Validation checkpoint

- Normal production Gradle `test`, `jar`, `writeRuntimeClasspath` passed: 264 suites; 2,576 tests discovered, 2,574 passed, 2 skipped, zero failures and errors.
- Paired-cache startup preflight passed, including all Exchange catalogue/UI/favourites bindings.
- Backend acceptance against fresh production classes: 147 checks with autofill disabled and 13 with it enabled, including injected write failures and recovery, using generated temporary profiles only.
- Independent ledger audit: 100,000 randomized operations passed item/coin conservation and serialization checks.
- Native UI: 35 assertions / 27 encrypted inputs; banker dialogue collection: 30 assertions / 18 encrypted inputs.
- Economic UI with disposable saved accounts: 37 checks / 64 encrypted inputs, including buy/sell/autofill, amendments, Favourites, stable History actions and partial long-money collection.
- Item Sets regression: all 183 recipes, 2,451 checks / 951 encrypted inputs.

Production source and normal builds are fully integrated. `Native950GrandExchange.java`, `Native950SaveStore.java` and `Native950GrandExchangeBackendAcceptance.java` live under `Valthyron952/game/com/rs/game/player/client`; journal regressions live under `Valthyron952/tests/modern947`. `tools/ge-persistence-proposal` retains the historical reviewed copies and patch, rather than files still withheld from production. The initial activated facade and SaveStore were verified byte-for-byte against those reviewed copies.

Implementation backups are under `implementation-backup/2026-09-23-grand-exchange-030950`.

## Final deployed checkpoint - 23 September 2026

Final engine SHA256: `1318B7EB00088F2369FAC9EB5C002F95C2CE4CA10A6315B7FC62F05B7B90E169`. Server PID 9064 and Vulkan client PID 22664 were left running; the client was reopened at login for the user. `grandExchange.autoFill=true` remains enabled. The final stopped-server snapshot, including the ledger, all profiles and matching prior runtime, is `backups/grand-exchange-final-20260923-052123`. The original preactivation snapshot remains `backups/grand-exchange-activation-20260923-045643`.

Final UI-only follow-up: 40 focused Grand Exchange JUnit tests passed, zero skipped/failures/errors; paired-cache startup preflight passed; 688 native/cache bindings passed; economic UI acceptance passed 78 checks over 176 encrypted inputs, including all eight overview Abort buttons and malformed/stale/duplicate input rejection. Full initial production regression remains 2,574 passed plus 2 skipped (2,576 discovered). The latest Gradle XML now contains the focused run; it does not replace that earlier full-suite record.

Live testing used only disposable account z. After the original purchase/sale round trip and one additional one-log sale to verify native net text, z has 1,845 pouch coins, 37 backpack coins and four backpack logs; no offers or claims were left outstanding. The main account x profile remained byte-for-byte unchanged against the preactivation backup. The diagnostic clerk was a transient spawn and was removed by the final restart. Use a normal Grand Exchange clerk, or `;;npc 1419` for local diagnostics.

Known UI limitation: native CS2 estimates multi-item tax from aggregate gross, whereas the service applies the Wiki's per-item rounded tax. For example, 100 items at 918 incur 1,800 actual tax, but the native estimate is 1,836. The claim container, ledger and collected balance are exact. Do not distort gross execution packets or economic tax to hide this display difference. The inherited pouch and ordinary coin-stack caps and unverified non-note shared buying-limit groups are documented in GRAND-EXCHANGE-950.md.
