# Reviewed native death escrow proposal — approved and implemented

The user explicitly approved implementing and testing this policy on2026-09-19 after automatic approval review requested confirmation. The original proposal text files remain historical review material, not build inputs. Active code is Native950DeathLedger/Native950DeathDialogue with additional checkpoint and Dungeoneering safety guards. See ../top50-combat-2026-09-19.md for current behavior and tests.

Proposed behavior:
- Only saved native sessions may escrow items; temporary sessions retain all items.
- First-death explanation remains free until the player acknowledges the rules at Death.
- Characters retain all items within the existing 72-hour creation-based grace window.
- After grace, keep three ordinary item stacks (four with Protect Item); skull removes the normal three protections.
- Keep coins, modified/charged/augmented items, untradeable/special-rule items and unsupported rows conservatively.
- Other supported stacks move atomically with the inventory checkpoint into at most 188 persistent rows. A full ledger preserves all items from the new death.
- Reclaim through the existing Death NPC 30288 in the City of Um using explicit fee confirmation.
- Fee: max(100 coins, floor(stack value / 1000)). Local cache values are used, explicitly disclosed; exact retail market values are not available.
- Escrow never expires and later deaths never overwrite earlier items.
- No new gravestone identifier, instance or location is invented.

Required integration after approval and tests:
1. Add proposed Java classes to the native source tree.
2. Session, after restoring features: Native950DeathLedger.binding(player, saveStore != null).
3. Talk-to dispatch before generic dialogue: if Native950DeathLedger.handles(npc, option), start new Native950DeathDialogue(npc).
4. Native combat death, before clearing prayers: String outcome = Native950DeathLedger.onDeath(player); include the returned outcome in the death message.
5. Save field tag 2 is already reserved by the root agent for the bounded ledger.
6. Test actual death, inventory/equipment snapshot + encoded feature round trip, restart/reclaim, insufficient coins/full inventory, capacity and duplicate clicks before enabling the durable gate.

Sources:
- https://runescape.wiki/w/Death_%28mechanic%29 (0.1% and minimum100 per stack; January2023 indefinite overflow)
- Existing cache-authored Um NPC population: resources/native950/modern-area-npcs-950.tsv row for Death30288.
- Existing raw cache value contract: ItemDefinitions.getDeathValue returns raw item value, not GE valuation.

Known fidelity limits: Death's Office instancing and gravestone visuals remain unbound; exact market valuation, special death items, PvP floor-drop rules and all per-encounter safe-death rules need separate work. The draft must be reviewed against safe Dungeoneering death ordering before activation.
