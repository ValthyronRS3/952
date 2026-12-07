# Revision 950 Grand Exchange catalogue and mechanics

Verified 23 September 2026 against the paired client/cache. Ownership: catalog/rules only; order book, durable escrow and interface implementation are separate modules.

## Current RS3 rules and sources

Members have eight offer slots; free accounts have three. Favourites hold eighteen/six respectively. History retains forty transactions. Successful purchases start an item limit's four-hour clock. Editing changes queue position; cancellation preserves completed proceeds and returns the remainder. Ordinary items may be collected as genuine notes. Offline offers pause after seven days. Seller tax is two percent, rounded down per individual item; below-fifty sales and bonds are exempt. No Old School five-million tax cap is applied. The wiki also documents self-purchase after reaching a limit, but does not specify its timer accounting. [Grand Exchange](https://runescape.wiki/w/Grand_Exchange).

The June 2023 maximum is 2,147,483,649,147,483,647 coins for exchange offers/money pouch. Inventory and bank coin stacks remain signed-int quantities. Checked long arithmetic is therefore required throughout escrow, tax and collections. [Coins](https://runescape.wiki/w/Coins), [Money pouch](https://runescape.wiki/w/Money_pouch).

Bonds become untradeable on acquisition. This is separate from the seller's unsold-item refund and from the fee for making an acquired bond tradeable again. The catalogue exposes purchaseId29494 and baseId29492 distinctly. [Bond](https://runescape.wiki/w/Bond).

Use the contemporaneous local wiki export `temp/top50/wiki/r6-survey/Grand_Exchange.wikitext`: its July27 2026 update entry describes customizable percentage controls and recent-trade pricing. Search-index copies still describe the older fixed20% buttons. Native cache scripts must decide which interface controls to populate. The export also contains older shared-limit examples with numerical values contradicted by current item data; these are not used to invent cross-item buckets.

## Price/limit provenance

`ge-guide-prices-950.tsv` was already present. Generator `Valthyron952/tools/economy_wiki_tables_950.py` joins wiki Module:GEIDs/data.json, Module:GEPrices/data.json and Module:GELimits/data.json by exchange name. All three saved JSON exports carry exactly `22 September 2026 12:41:51 (UTC)`. The existing economy resource pins its SHA256. The new verifier independently reproduces every row against those originals and records hashes in `ge-catalog-950-evidence.json`.

There are7323 entries:7016 exact cache names and307 cache names followed only by a wiki disambiguation suffix. No unrelated name mismatch was admitted. There are24 prices exceeding signed-int range. Every positive cache opcode69 value agrees exactly with its wiki limit:4726 entries. The other2597 use the positive wiki limit. A cache zero must not be mistaken for no buying limit. The original TSV header's2024 description is stale metadata: bindings and hashes are against the actual paired950 cache, not a2024 cache.

Bulk modules are the wiki's documented export mechanism. The local server uses an explicit, reproducible snapshot, not fabricated live market prices. [Wiki usage and APIs](https://runescape.wiki/w/RuneScape:Grand_Exchange_Market_Watch/Usage_and_APIs), [Buying limits](https://runescape.wiki/w/Calculator:Grand_Exchange_buying_limits).

## Native identity proof

The paired client registry maps CS2 opcode9500x021c to1400a5fb0. It pops a query string and an integer and passes `integer==1` into1400a5350. When true, search requires ObjType+0x219 (raw definition opcode65), and always excludes certificate template+0x334, lending template+0x33c, binding template+0x344, and nonzero hidden flag+0x221 (opcode96). These are direct instruction-derived conditions, not guessed item names or old910 policy.

Template mode3 inherits+0x219 from its linked source at14037356b. These are LootShare shards. The general Java resolver already resolves their names/models but does not copy this boolean, so the catalogue derives the inherited flag recursively without changing shared item decoding.

The entire selected cache contains7233 normal native-market identities plus90 inherited shards: exactly the7323 wiki IDs. There are5899 reciprocal bank certificates. Thus current legitimate native-market rows are not removed just because an old direct-trade policy requires Drop or excludes special-disposal params; examples include chinchompas, clockwork cats and mjolnirs. Entry eligibility is determined by native identity; if a future native row has no price, guidePrice0 forbids autofill rather than inventing a cache-value quote.

Runtime verification hashes13225 raw market/notes/template/bond definitions, validates guide-name bindings, native-market shape and all nonzero limits. An ordinary item's instance metadata must be supported and empty; augmentation, charges and unknown attributes cannot be silently discarded. Notes use exact reciprocal template799 links, never adjacent-ID arithmetic. Coins995 and54830 are currency, not market items. Buying-limit identity currently canonicalizes notes only; broader shared item buckets remain unimplemented pending reliable current mapping.

## API and checks

`Native950GrandExchangeCatalog.Entry` exposes baseId/id, noteId, purchaseId, guidePrice(long), buyLimit, limitKey, members, stackable, eligible, taxExempt and name. `canonical(Item)` performs state/quantity checks. `collectionId` handles ordinary refunds; `purchaseCollectionId` handles acquisition transforms. `tax(id,unitPrice,quantity)` applies item-aware tax. `total` rejects negative, overflowing or over-maximum values. Preflight calls `verify()`.

`Native950GrandExchangeCatalogAcceptance cache` passes52920 assertions across every native-market identity and certificate, including missing/hidden/invalid items, special-disposal items, shard inheritance, bond acquisition/refund differences, tax49/50/4992 boundaries, uncapped rare-item tax and long overflow. The focused JUnit suite covers arithmetic and native predicate fixtures. `tools/verify_950_ge_catalog.py` verifies native instructions and reproducible dataset provenance independently.

Singleplayer autofill is an explicit server policy supplied by the backend: only a known snapshot guide quote, respecting offer price, buy-limit and tax/escrow rules. It is not presented as Jagex's matching algorithm or a connection to the live economy.
