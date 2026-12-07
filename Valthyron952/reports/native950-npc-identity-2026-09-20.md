# Native950 NPC roster identity addendum — 2026-09-20

The native-world registry audit found the same coordinate-equality hazard as the separately corrected nearby-NPC collector. `NPC` inherits `WorldTile.equals`, so distinct NPCs at the same coordinates compare equal. `Native950World.npcs` used an ordinary `ArrayList`: removing a later colocated NPC could remove the earlier NPC from the movement/frame/cleanup roster while the exact later NPC was removed from the global registry. Admission rollback could also remove a colocated existing NPC before the failed NPC had ever entered the roster.

The bounded fix changes only the private roster implementation in `Native950World.java`. It retains ordered List access and uses reference identity for `contains`, `indexOf`, `lastIndexOf` and `remove(Object)`. Existing capture, authored-population cleanup, admission rollback, familiar, conjure, dungeon fish/guardian and fire-spirit callers therefore remove the exact entity without needing individual call-site patches. Existing Hunter membership checks also receive identity semantics.

The authored-NPC subset was already backed by `IdentityHashMap` and was left unchanged. Global `World.containsNPC`, native NPC region registration and `World.removeNative950Npc` use `EntityList.contains(T)`, which compares the indexed object by reference; those paths were left unchanged. No legacy-world behavior or entity-wide equality contract was changed.

`Native950NpcRosterTest` uses the actual world thread and roster. It proves that removing colocated B preserves A in the global registry, invokes the real world tick and confirms A still moves, proves cleanup of a failed nonmember admission cannot remove A, and verifies exact List membership/removal with stable ordering.

JDK8 isolated compilation and focused regression: **PASS3 tests**. The bounded adjacent suite (`Native950NpcOwnershipTest`, `Native950NpcEntityTest`, `Native950WorldLifecycleTest`, `Native950NpcRosterTest`): **PASS23 tests**. No full build, deployment or live account changes were performed by this subtask. The root task subsequently completed the shared build and deployed these changes alongside the viewport and Hairdresser corrections.


The final shared suite passed **1,978 tests with zero failures or errors and two existing skips**. The deployed server JAR SHA256 is `35303E7F87BA562B70E702E0E1EB54AFCAD9753DD027DAD60ACE8AEDC00AFDEF`. Shared Hairdresser acceptance passed **1,155 checks over305 inputs**, recorded in `logs/top50-hairdresser-category-final-shared.log`. The roster's identity and movement guarantees are covered by the focused regressions above; no separate live NPC-removal claim is made here.
