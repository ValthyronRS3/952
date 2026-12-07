# Native950 life signs and portents — 20 September 2026

Implemented the ordinary Sign of life (29290) and Portent of life (29292) family for roadmap #27. Both items were already craftable through the verified Divination weaving catalogue; they now prevent one supported native combat death when available. Shared build/deployment validation is pending the parent release run.

## Behavior and safety

The native melee service calls `Native950LifeSigns.revive` after a lethal NPC hit has reduced HP to zero, before death escrow, prayer cleanup, respawn locking or teleport scheduling. A sign must occupy pocket slot17; a portent must occupy a backpack slot. Only an ordinary amount-one item with no charges, attributes or Invention data is eligible. Exactly that selected object and slot are checked again before mutation. An equipped sign takes priority, then the first backpack portent; this ordering is a disclosed local policy, not a claim about retail precedence.

A successful rescue consumes one item and restores `max(1, currentMaximumHP / 4)` in the existing engine HP units. The denominator includes the current Constitution level and current equipment HP bonus. Active prayers and stat boosts remain; adrenaline and the currently implemented ability effect are cleared, while its recharge timer remains. The existing current950 HP update and health-bar encoder publish the result. A later lethal hit during cooldown enters ordinary native death. No delayed resurrection callback can consume another item.

Both items share an absolute one-hour expiry in optional feature tag16: version byte1 followed by a big-endian signed64-bit millisecond deadline (9 bytes). The timer continues offline and expires at the exact deadline. Missing state is ready; malformed, negative or out-of-range state fails closed without discarding the original data or consuming an item. Clock rollback extends the wait. The complete feature snapshot, including live mill progress and the bank placeholder preference, is captured and its cooldown insertion validated before consuming the item. That same validated snapshot is committed. The existing full atomic character checkpoint saves the item, HP and feature state together; no separate save file or timer task was added. This retains the existing checkpoint/crash window rather than introducing synchronous disk writes inside combat.

Rescue requires an active running native player, an active channel, durable native save binding and the attached world-thread inventory owner. PvP, controllers, reserved dungeon rooms, pending teleports, detached containers and nondurable sessions are refused. Modified or malformed item stacks are preserved. Backpack `Check cooldown` is routed through the existing exact-item and changed-slot guards and is read-only.

## Evidence

- Current flat-cache item records are pinned at `19/114/106` (29290) and `19/114/108` (29292). Strict current definitions validate names, pocket/non-equippable slots, nonstackability, ordinary unnoted shape and inventory option3 `Check cooldown`.
- `resources/native950/life-signs-950.properties`, `protocol-analysis/life-signs-950-evidence.json` and `tools/verify_950_life_signs.py` retain/recheck both hashes. The verifier is read-only unless invoked with `--write`.
- Mechanics were checked against [Sign of life](https://runescape.wiki/w/Sign_of_life) and [Portent of life](https://runescape.wiki/w/Portent_of_life) on 20 September 2026. Their raw public-page snapshots and SHA256 hashes are retained in `protocol-analysis/wiki-life-signs/` and the evidence JSON. They establish equipped versus carried use, 25% maximum health, the shared one-hour offline countdown, PvP exclusion, retained prayers/potions and drained adrenaline/cancelled ability buffs.
- The existing Divination catalogue already creates 29290 from lustrous energy and 29292 from incandescent energy. The older 910 craft recipes agree on identity but provide no usable life-resurrection implementation. No 910 packet or resurrection animation was copied.
- The actual current interface input path uses standard encrypted IF_BUTTON2/Wear and IF_BUTTON3/Check cooldown through `Native950Actions`, `Native950Session` and `Native950Interactions`; no new opcode was needed.

## Validation

Isolated JDK8 unit/regression run: **43 tests passed** (10 new life-item tests plus 33 existing native melee tests), recorded in `logs/top50-life-signs-unit.log`. Covers record version/length/timestamp bounds, exact expiry/offline countdown without mutation, correct item location, single-candidate precedence, modified/stacked-item refusal, dead/live/session guards and unknown-feature preservation.

Actual-cache acceptance: **4,024 checks, 4 encrypted inputs, 1,317 independently decoded encrypted frames**, recorded in `logs/top50-life-signs-isolated.log`. It uses real `Native950Session` instances, the current ISAAC transport, current item definitions, the native combat service and actual current goblin profile. Combat is started by the engine API with deterministic hit rolls; the encrypted inputs exercise Wear, both cooldown states and Anticipation. Saves are disposable temporary profiles.

Acceptance verifies a real lethal combat rescue, one equipped item consumed while two portents remain, a boosted Constitution plus actual tank-helmet HP denominator, unchanged prayers/escrow/economy, cleared ability effect/energy with recharge retained, valid player masks, complete save and relogin, exact expiry, only the first backpack portent consumed, and a subsequent real lethal hit taking normal death during cooldown. Corrupt/full feature state, PvP, controller, reserved room, pending teleport, nondurable owner and retired containers all refuse without consuming the item.

Near-capacity regressions cover live bank-only, mill-only and combined fields that are absent from stored state: each refuses before consumption and preserves both stored and live state. An exactly 24,576-byte complete snapshot succeeds and its consumed item, cooldown and both live fields are verified through the actual full save. This prevents a stored-only capacity check from admitting a rescue that would fail the next checkpoint.

The first mask acceptance exposed that legacy `HEALED_DAMAGE` has no proved current950 hitmark identity. That queued splat was removed; the passing implementation uses the established HP and health bar only. No guessed healing style reaches the client.

## Limits

This covers the native combat death boundary only. Poison, environmental damage and arbitrary legacy death callbacks have not been redirected or claimed. Resurrection animation, temporary animation binding, a green healing splat, cooldown buff-bar icon, equipped-item Check cooldown, Death variants, Defence cape perk, Immortality precedence, Death's Support and War's Blessing cooldown modifiers remain unimplemented. There is no live client visual verification for this batch yet. Roadmap #27 remains partial rather than claiming all signs/portents.

## Shared deployment checkpoint

Deployed20September2026; full shared suite1,998tests,0failures/errors,2existing skips. Cache preflight and lobby build pass. Current jar SHA256:80AF46A4C663205DFC7178E37C8F88C899D3DF56E6D25D5C5514D765129285DF. This feature passed actual-cache shared acceptance under logs/top50-shops-life-shared-; final navigation-only rebuild leaves its feature class/resource bytes unchanged. Full release evidence and limitations: HANDOFF-TOP50-SHOPS-LIFE-2026-09-20.md.
