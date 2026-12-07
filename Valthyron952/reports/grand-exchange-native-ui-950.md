# Native 950 Grand Exchange UI and protocol

The paired 950 client and cache own the Exchange (105/107/651/1666), Sale History (1638), Favourites (707), Sets and bank Collection Box (109). The native UI adapter delegates every economic mutation to the separate durable local exchange service. It does not call the old 910 GrandExchange manager.

## Wire proof

`tools/verify_950_grand_exchange_ui.py` verifies 688 decompressed cache bindings and native instruction-range hashes against the original rs2client.exe SHA-256 fc7492548627a4068e88a7a45ba4f0be93004adf246bb4b174b24ae588768b36. `protocol-analysis/grand-exchange-950-wire.json` (one directory above Valthyron952) contains the machine instructions and byte layout.

* S2C 84 is fixed 36 bytes. Parser140105b60 selects book/slot and calls1401536b0, whose version3 has a three-byte item ID and eight-byte prices/gross. This is not the legacy 21-byte offer. Packets154 and196 are unrelated world effects.
* C2S32/2 is the actual native item-search selection, item ID big-endian. Native105 search is client-side and only the selected result is sent to the server.
* Inline quantity uses input VARC2236=7, script7208 and C2S114/4 signed big-endian. Price editing promotes that same active input to mode11, script7208 and C2S120/8 so prices above 2,147,483,647 remain intact.
* S2C165/10 sets a long VARP, including price137, guide140, recent trading price13483, and40 history gross values. See the root packet writer for the independently derived byte order.
* The native collection containers have three physical entries. Ordinary items stay at slot0; low995 and high54830 money occupy the rest. Client17386 merges both coin identities, and17402 computes995+54830*1,000,000,000. The high denomination is presentation only; actual collection remains the durable backend's responsibility.
* Collection Box109 mounts at1477:735 under wrapper732, using cache enum7716 slot1007/struct21304. Its claim backgrounds are dynamic actors0/2 under children14/12/10/7/4/1/62/67. The item-icon children1/3 do not own the collect operations.

## Scope and guards

The adapter supports all eight offers, native buy search and inventory sell selection, guide/quantity/custom price controls, customizable1..99percent buttons, cancellation, amendments, individual note/item collection, Collect All to backpack/bank, repeat offers and the forty-row history. Favourites has its own helper owned by the catalog stream. Native+Lim adds the full four-hour limit; native percentage changes truncate but change the price by at least one coin.

Every action validates its mounted surface, exact item/slot/operation, same clerk identity and original player tile, active channel, reachable NPC, player locks/movement, controller gate and published offer identity. The durable service independently validates escrow/items and persistence. History actors use a frozen copy of the displayed forty rows until explicit tab refresh, so an asynchronous fill cannot turn a queued Repeat click into a different item. Cache-native Sets operation4 (Buy set) opens a buy draft through this same checked context. A same-page refresh preserves the draft; a genuine page transition or walking closes pending input. Collection has the same player-lock/movement restrictions. The short native-open CloseModal grace matches existing native UI lifecycle behavior.

## Validation

* `Native950GrandExchangeWireTest`: six JUnit tests passed. Independent byte decoding verifies version3, fixed empty frames and invalid-state/overfill refusals. Collection money reconstruction covers0,1,255,1b,2b,5b and the full native ceiling with and without item claims.
* `Native950GrandExchangeUiAcceptance`: passed35 assertions/27 actual ISAAC-encrypted inputs. It exercises the actual root clerk router, four mounted trading surfaces, eight offer frames, native search32, quantity114,5b-price120, custom37percent editing, stale sell identity, locked/dynamic-slot forgery rejection, unavailable-store refusal, history, standalone collection, close and movement lifecycle. It binds no save endpoint and writes no character or economy state.
* `Native950GrandExchangeEconomicUiAcceptance`: passed78 assertions/176 ISAAC-encrypted inputs against the real durable service. Every run creates a new temporary save directory. It covers buy/sell/autofill, exact tax and overbid refunds, repeated-confirm safety, the eighth offer slot, amended order identity, Favourites Add/Edit/Remove/Buy and persisted ledger values, asynchronous history row shifts, and a3-billion coin claim through native Collection Box109. The latter checks995/54830 presentation, full-inventory refusal, partial capacity, durable remainder, and duplicate collection refusal. Log: `950RevTest/temp/ge-economic-ui-review/acceptance.log`. No live profiles or running server are used.
* Native quotes include actual local recent execution averages and the cache-authored buy-limit countdown20876..20879; the input is50 client cycles per second, with used/total quantities in13484/9464.
* The separate economic stream owns additional escrow/matching/save/recovery tests. Live observations are recorded below; transport tests and visual checks remain separate evidence.

## Native sales-tax display follow-up

Live testing found sale proceeds text used gross coins while the claim container correctly held the net. Paired scripts593 and594 call12802, which skips the sales tariff unless script17081 reads offer version1. Slots0..7 use varbits52396..52403, four-bit fields spanning parent VARP10749. The UI now publishes10749=0x11111111 before offer84 frames. The packet still carries gross, and collection still carries actual net; no economic values are changed for presentation. Script594's native sale preview subtracts tax and exposes the authored2% tariff tooltip at105:217. Script593's status at105:200 subtracts its native tax estimate.

The cache's native12802 rounds tax from aggregate gross after checking average unit price; the service correctly computes tax on each executed unit. Thus some multi-item or mixed-price executions can show a native text estimate slightly different from the actual claim. A direct105:200 text override was intentionally not added: later native GE/inventory hooks rerun593 and can overwrite it. Collection containers, ledger, and saved balances remain authoritative and exact. Example:100 items sold at918 have1800 actual tax; the native aggregate estimate is1836. This is presentation only and must not be fixed by changing offer84 gross or escrow.

Validation: cache/native verifier688pinsPASS; encrypted economic UI38assertions/64inputsPASS, including all eight tax-version nibbles and unchanged exact gross/tax/claims. Latest log: `950RevTest/temp/ge-native-tax-review/acceptance.log`. Root owns live visual verification after deployment.
## Overview Abort buttons

The live overview X sends option1 on105:(25+14*slot), not card option2. All eight components already have authored mask2 and the operation `Abort Offer`; their cache scripts only perform pointer feedback. The adapter now explicitly arms and routes these buttons through the same validated cancellation path as detail202 and card operation2. No new cancellation/economic mechanism was introduced.

Cache verifier688pinsPASS. Extended actual encrypted economic UI acceptance78checks/176inputsPASS, including every overview X from the overview, malformed actor/item/operation rejection, exact refunds and duplicate/stale clicks after collection. Log: `950RevTest/temp/ge-overview-abort-review/acceptance.log`.
## Live Vulkan client verification

The native tax-version flag is now enabled and was verified in the live client: a one-log sale at 918 previews 900 net coins, reports 900 received after completion, and exposes a 900-coin collection. The 872-coin pending buy survived a full server/client restart, remained unfilled below guide price, and detail cancellation returned exactly 872; collection restored the previous balance. Favourites and the buying-limit countdown survived reconnect. Live testing also exposed the separate overview red X route; all eight buttons are now mapped to the checked cancellation path and passed encrypted-input regressions. That final red-X correction was validated by cache and packet acceptance, not a further on-screen session.

Other live checks: eight populated offer slots; native logs search without duplicated letters; quantity and +/-5% controls; overbid refund45 on a963 buy filled at918; individual item/coin collection and Collect All; native history bought/sold rows; favourite star and shortcut draft; populated Sets screen; close/reopen. Initial and final save backups and deployment hash are recorded in the root GE handoff. Final overview red-X correction passed78 checks/176 encrypted inputs and was installed after live testing.
