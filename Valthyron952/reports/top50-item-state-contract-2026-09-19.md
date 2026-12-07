# Native950 typed item-state and Invention items — 2026-09-19

Status: typed storage/transactions, generated gizmo retention, direct augmentation, attachment, durable charge pack, combat drain, per-hit equipment XP, and nine equipped augmented gathering tools are implemented. Efficient, Enhanced Efficient and Enlightened have their specific effects. Real encrypted interaction and native combat acceptance passes. Remaining limits are explicit below.

## Contract

Native950ItemState is a bounded immutable value encoded without Java serialization. It accepts only ITEM_UUID, ITEM_INVENTION_DATA, ITEM_CHARGES_DATA and the integer charges field. Invention data includes the original item ID, finite XP up to 1,000,000, two gizmos, two perks per gizmo and up to nine material pairs per gizmo. Degradation includes its five typed integers; broken ID -1 retains the existing explicit degrade-to-dust sentinel. Every materialization deep-copies mutable state.

Unknown attributes, malformed values, stacked modified items and duplicate UUIDs are rejected. Cache stackability 1 cannot carry metadata; stackability 2 denotes distinct instances. UUIDs distinguish otherwise identical items and remain unchanged through legitimate transfers.

Native950ItemStates is a separately versioned sparse section with at most 647 rows. Each row includes its container, slot, expected item ID and typed state. Save construction validates rows against inventory/bank/equipment IDs and quantities, including global UUID uniqueness.

Native950Save schema 5 adds section 7 ITEM_STATES. Schemas 1–4 retain their original layouts and restore empty metadata. The metadata section is capped at 131072 bytes and complete files at 262144 bytes. The maximum fixture exceeds the former 65536-byte ceiling and round-trips. SkillProgress v6, FeatureState and the existing recovery backup policy are preserved. Malformed economic metadata refuses load and overwrite rather than discarding item state.

## Transfers and transactions

- Modified bank deposits move the selected instance into a distinct row and may refill an ordinary zero-quantity placeholder.
- Ordinary deposits/rewards never merge into or consume a modified row sharing the same ID.
- Modified withdrawals move one instance into a free inventory slot and never create notes.
- Placeholder withdrawal cannot create duplicate ordinary rows.
- Equip, swap, remove and equipment deposit retain metadata. Same-ID instance replacement still invokes removal policy.
- Staging freezes nested state before controller callbacks; controller-time XP, perk or material changes make the commit stale.
- Commit preserves untouched Item object identities, so unrelated operations do not invalidate pending exact-slot claims.
- Snapshot.same/sameSlot/sameState drive Session and Interactions dirty tracking. Delayed quantity requests reject changed nested state.
- prepareItemExchange is a bounded typed transaction for selected source slots and explicit outputs, with UUID and state validation both before and after policy callbacks. Empty input lists support storage-funded deliveries; empty-to-empty is invalid. Output objects are detached at preparation. Full capacity, stack overflow, state changes, replacement identities and repeat commits never deliver partially. Modified stackables are refused before staging and before any merge.
- Ordinary recipes, ground rewards and drops retain their metadata refusal. Familiar storage refuses modified items. Native trade uses a separately reviewed eligibility policy; typed state support alone does not imply an item is tradeable.
- commitTogether validates both live owner-thread plans, exact references and nested state, capacity, cross-character UUID uniqueness and conserved item/metadata quantities before publishing either inventory. canCommitTogether and previewSave provide read-only preflight and detached future saves; they do not reserve a plan.
- savePair writes a bounded SHA-256 journal containing both future saves and both old-profile digests before either forced atomic profile replacement. Recovery runs before every load/save and validates both targets first. It completes an interrupted pair; corrupt journals, unexpected target changes, noncanonical names, unsafe paths and bounds fail closed. Recovered-field and pre-rebalance backup policies are retained. The session integration must freeze both normal/logout checkpoints before savePair and keep both frozen on any failure.
- Death escrow currently stores ordinary ID/quantity only. If any carried item has metadata, the conservative death policy retains the whole carried loadout. Bank-only metadata does not trigger that policy.

## Invention items

The actual gizmo build action now stores its rolled Gizmo, Perks and materials in the output Item. Selected shell identity, amount, metadata, chosen board and component stock are rechecked before commit. Components and XP change only after a successful exact-source exchange.

Standard weapon, armour and tool gizmos are validated against cache categories, stackability and type param 5553. Ancient gizmo production is not enabled.

Augmentation uses only cache param 5551 with the target's reciprocal original ID (5525), kind (5524), matching category/slot and valid equipment assets. No legacy ID fallback is used. Research and Invention unlock requirements apply; only ordinary sources are accepted, conservatively refusing partially charged metadata. Cache evidence includes repaired Dharok's greataxe 4718 -> 36555; worn 4886–4890 have no direct link.

Use opens the standard two-choice confirmation. It validates face 1188 and exactly OPTION_1/OPTION_2, and retains original source identities/amounts/state. Cancellation, stale replacement and repeated responses cannot consume an item. Root's route also revalidates its pre-controller snapshot and source references.

Attachment requires matching types, free capacity and current Invention eligibility, and retains the equipment UUID. One-handed weapons accept one gizmo, two-handed weapons/body/legs two, and tools two including one-handed hatchets. Specialized shieldbow mixed-type sockets and internally charged/manufactured augmentation recipes remain outside this direct-item slice.

Check perks and Check show stored perk names/ranks, equipment XP and researched item level through existing game messages. The cache's fourth inventory option maps to UI operation 7.

## Client evidence and limitations

Native950Packets.inventoryFull/inventorySlots encode IDs and amounts; per-item parameter blocks remain disabled. No verified item-variable/tooltip payload exists in the enabled packet set. Server state is therefore retained and Inspect reports it, but this work does not invent a tooltip packet or claim per-instance client tooltip rendering.

The generic legacy Item copy constructor aliases attributes and clone drops state. Native paths use the lossless typed adapter without changing legacy-wide semantics.

## Charge pack and equipment XP

FeatureState tag 8 stores a versioned, bounded installed flag and balance in millionths of a charge. Cache-verified Add to tool belt consumes one researched pack and grants the published starting balance. Duplicate installation preserves the spare pack. Add 1/Add X/Add all consume only the selected ordinary divine-charge stack, respect researched capacity and never waste a partly fitting charge. Pending quantities bind channel, controller, tile, expiry, container owner, FeatureState identity, full inventory state and exact selected object. Cancellation, stale requests, replay and invalid long values cannot spend. Malformed stored pack bytes remain intact and unusable.

Combat pays each augmented instance's six-second interval once per ten server ticks. Rate uses cache tier/slot, charge-drain research, item level and Invention cape. Efficient reduces its item's drain; Enhanced Efficient takes priority. Perk duplicates do not stack. Insufficient balances exhaust safely and cannot authorize free attacks.

Direct committed native melee/ranged/magic hits grant fractional item XP to powered worn weapons, shields, bodies and legs. The current rates are 9% for two-handed weapons and 4.5% otherwise, applied to damage-proportional base combat XP excluding Constitution. Enlightened adds 3% per rank only to its item. Misses, reflection and conjure strikes are excluded; no kill-time second grant occurs. XP persists through the typed save and accumulates past the current research level cap, up to one million. Ordinary account XP rates and rewards cannot inflate it.

Equipped augmented Mining tools 36537/36539/36541/44835 and Woodcutting tools 36543/36545/54891/58245/58248 resolve through their verified ordinary profiles and current-cache sequences. Original native gathering Actions debit only the selected tool's charge interval and award item XP only for its actual successful resource XP. The gathering formula is floor(118 × base XP) / 1000 before applying per-item Enlightened; account XP rates do not inflate it. Twenty-seven pinned cache identities/animations are verified. Backpack augmented tools do not receive XP through this equipped-tool implementation.

Limits: toolbelt pack highlight/Check counter and per-instance tooltip blocks are not bound; messages and Inspect expose the available state. Empty universal packs explicitly refuse augmented combat, an approved interim policy pending retail tier-one fallback. Internally charged manufactured gear, specialized mixed sockets, ancient gizmo production, other active perks and augmented disassembly/siphon rewards remain outside this implemented slice. Conjure-specific item-XP eligibility remains unverified. Newest augmented pickaxe 57196 remains excluded: base 57195 has a verified 1200 ms Mining sequence, but the found augmented-held sequence is 1500 ms and its role is unproven. Cache param 7796 is not an animation or struct link; bounded script research did not establish the correct Mining sequence. Empty packs also explicitly refuse augmented gathering pending retail tier-one fallback.

## Verification

- reports/top50-item-state-junit.txt: **153 tests passed**, including 26 item-state tests and existing save recovery, container, bank, equipment, delayed quantity, selected-pair, selected-slot and death tests.
- reports/top50-item-state-bank-acceptance.txt: **98 encrypted actions, 76 entity ticks, 1737 parsed frames**. Covers modified deposit/withdraw, distinct same-ID rows, compaction/replay, note refusal, delayed metadata mutation and schema-5 round-trip.
- reports/top50-item-state-equipment-acceptance.txt: **264 parsed frames**, actual encrypted equip/remove and same-ID replacement under a controller removal veto.
- reports/top50-invention-items-acceptance.txt: **215 checks, 153 entity ticks, 37 encrypted inputs, 511 parsed frames**. Real Action gizmo generation; typed bank/save; encrypted Use/confirmation/attachment/Inspect; Add to tool belt/Add 1/Add X/Add all; stale/replay/Escape/invalid quantities; encrypted augmented equip and actual NPC combat admission. Controlled committed hits through the native central damage method prove fractional item XP, per-item Enlightened, research/XP caps and empty-pack refusal. Actual encrypted Mine/Chop run the original gathering Actions and validate selected-tool charge debit, item XP, Enlightened and the emitted native animation mask across the supported tool profiles. This is protocol/entity acceptance, not live-client visual testing.
- reports/top50-chargepack-junit.txt: **207 focused tests passed**, including nine equipment-XP tests, seven charge-pack tests and five added zero-input transfer regressions alongside the combat, save, bank, equipment and metadata suites.
- reports/top50-invention-tools-junit.txt: **77 tests passed**; gathering selectors, tables, equipment XP and item-state contract.
- reports/top50-bilateral-and-tools-junit.txt: **87 tests passed**, including ten bilateral transfer/preview tests.
- reports/top50-paired-persistence-junit.txt: **136 tests passed**, including thirteen paired-journal tests plus the existing save, recovery, metadata, gathering and bilateral suites. Interruptions cover before intent, before/after each replacement, and before retirement; modified-item recovery, stale-intent replay, malformed/truncated/oversized journals and recovery backups are exercised in temporary directories. This proves process-interruption recovery under the existing force-file/atomic-move filesystem contract; hardware power-loss behavior is not simulated.
- Ordinary native gathering acceptance remains green: Mining **153 ticks / 1532 frames**, Woodcutting **26931 checks / 7431 frames**, in reports/top50-invention-ordinary-mining.txt and top50-invention-ordinary-woodcutting.txt.
- reports/top50-invention-item-cache.txt and top50-invention-tools-cache.txt contain read-only paired-cache identity/parameter evidence.

Sources for rules: [Augmentation](https://runescape.wiki/w/Augmentation), [Invention](https://runescape.wiki/w/Invention), [Equipment level](https://runescape.wiki/w/Equipment_level), [Invention training](https://runescape.wiki/w/Invention_training), [Charge pack](https://runescape.fandom.com/wiki/Charge_pack), [Perks](https://runescape.wiki/w/Perks). Current-cache definitions and authored inventory-menu scripts determine identities and UI operations.

Edited originals are backed up under implementation-backup/2026-09-19-top50-combat/item-state-contract. Tests use RAM-only acceptance players and temporary unit-test directories. No cache, real player save, standalone or server process was modified.
