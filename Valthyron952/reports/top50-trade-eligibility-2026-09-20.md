# Ordinary current950 player trading — 2026-09-20

Implemented a reusable current-cache eligibility policy for native two-screen trading. Coverage expands from the original 29 verified resource identities to **11,673 identities: 6,248 ordinary bases and 5,425 reciprocal bank notes**. The existing bilateral transaction, controller checks, ownership claims, delays, capacity/overflow checks and durable paired-save commit are unchanged.

`Native950Trade` changes only its eligibility delegate and verification call. Existing preflight/bootstrap already calls `Native950Trade.verify()`, so no shared integration hooks are needed. The original 29-item resource remains a compatibility witness; it no longer limits trading.

## Source proof and scope

The reproducible strict-cache audit inspects 63,414 definitions. Of 7,233 bases carrying opcode65, the policy admits named ordinary bases with a Drop action, valid stack shape, no lent/bound/shard template, no dungeon identity, and no nonzero markers31/59/1047/3757/3758/3759. The existing pinned Coins995 currency exception remains. Notes must use current template799 and exact reciprocal links to an eligible base. The generated manifest pins every admitted definition, template799 and representative refusals: **11,686 raw SHA256 pins**. Startup verifies these hashes and the derived policy; runtime also rechecks definition shape and instance state.

The paired950 client writes opcode65 to `ObjType+0x219` at `0x14036f4ca`; the linked-definition copy at `0x14037356b` copies that same field. Java's old `unnoted` field name is misleading: it is this raw positive flag, distinct from `noted`. Opcode69 and flag178 were audited and are not permission rules. This is a conservative local ordinary-transfer policy, not a claim that any one cache flag completely specifies retail trading.

Marker31 is deliberately excluded rather than mislabelled a universal quest flag: it also appears on release/special-disposal items. The special-transfer markers exclude Bond29492, whose transfer requires conversion to untradeable29494. Destroy/Release items, special tokens, lent/bound/augmented items and metadata-bearing instances stay outside this scope. Zero placeholders, invalid quantities, missing definitions and nonstackable quantities greater than one refuse. Some retail-tradeable special-disposal items remain excluded intentionally.

Current identities matter: old1127 Rune platebody is Convert-only and refuses; the current base45543 and its non-adjacent note1128 trade correctly. No name substring or legacy ID allow-list grants permission. Legacy910 `ItemConstants.isTradeable` contains custom ID/name overrides followed by a permissive default; that policy was not transplanted.

Mechanics cross-check: [RuneScape Wiki trading](https://runescape.wiki/w/Trading#Tradeability) distinguishes ordinary tradeability from Grand Exchange coverage; [Bond](https://runescape.wiki/w/Bond_price) documents its transfer-time transformation. Those mechanics support the conservative exceptions; cache bytes and current strict decoding determine identities.

## Verification

- **Red:** `logs/top50-trade-eligibility-before-2026-09-20.log` fails a real encrypted Offer-1 for current Iron hatchet1349 under the original29-item implementation.
- **Green:** `logs/top50-trade-eligibility-after-2026-09-20.log`: **6,132 checks; 106 encrypted inputs; 1,866 independently framed outputs; paired temporary saves**.
- Eighteen representative identities cover tools, weapon, remapped armour, food, four-dose potion, runes, herbs, seeds, hides, bars, flax, bowstring, summoning currency and notes. A completed mixed offer verifies exact quantities in both live inventories and both actual saved profiles, then replays confirmation without duplication.
- Refusals cover quest item23097, charm12158, both bond forms, lent whip13444, bound20937, augmented36393, obsolete1127, missing/null definitions, non-bankable52312 and excluded marker-bearing30372/10033. Direct offers and Offer-All exclude refused inventory items, and their original owner retains them on disk.
- New definition guards cover a lost positive flag and broken reciprocal note link; charged, invention and malformed state refuse. An offered newly admitted whip is invalidated by nested state mutation. Existing capacity, overflow, same-ID replacement, controller reentry, stale quantities, movement, disconnect, recycled player index and final replay regressions continue to pass.
- Isolated explicit JDK8 compilation used `-proc:none`, an explicit isolated sourcepath, and the shared runtime classpath. No implicit source compilation, shared Gradle build, service restart, deployment or client UI operation was performed by this task.

The generator is `tools/generate_950_trade_eligibility.py`, invoking `tools/TradeEligibilityAudit.java`. Audit evidence is `protocol-analysis/trade-eligibility-950-audit.tsv` and `protocol-analysis/trade-eligibility-950-evidence.json`; generator output is logged at `logs/top50-trade-eligibility-audit-2026-09-20.log`. Generated runtime resource: `Valthyron952/resources/native950/trade-eligibility-950.tsv`.

Original Trade and TradeAcceptance bytes and their SHA256 manifest are backed up under `backups/top50-trade-eligibility-2026-09-20/`. Existing source CRLF was preserved.

Shared build and deployed live rendering remain for the root release pass. No new native UI layout or packet format was introduced. Money-pouch offers, lending, prices and special-transfer transformations remain outside this ordinary-item expansion.

## Shared deployment

Integrated, regression-tested and deployed with jar SHA-256 `458230C69429E53A9116E86B264958780C8D71760CD4C4DD276AC0FB0FCFF168`. See HANDOFF-TOP50-QUEST-MATERIALS-2026-09-20.md for the final shared acceptance results, live-check limits, backup and runtime details.
