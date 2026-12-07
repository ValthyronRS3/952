# Area loot window and NPC nameplate fixes (2 Oct 2026)

The user reported two live bugs after the 12:56 redeploy:
- the NPC nameplate was not drawn over the NPC's head while attacking;
- loot could not be picked up after a kill, and the area loot window never appeared.

Both bugs were the same mistake: a server-mounted interface sat in the wrong `1477` component.

## 1. Area loot (interface 1622) was mounted at the wrong component

**Symptom.** With two or more items in the 15x15 grid, Take hands control to the loot window
(`Native950AreaLoot.offer`). The window was never visible, so no item could be taken.

**Cause.** The cache's layout slot for the window is enum 7716 key 1028, struct 31389, named "Loot":

| param | component | role |
|---|---|---|
| 3503 | 1477:704 | wrapper (the visibility toggle) |
| 3504 | 1477:705 | not a host |
| 3505 | 1477:706 | content host |
| 3506 | 1477:707 | |

Every working layout window mounts at param 3505 and toggles param 3503. Examples are Familiar 124/126,
Quests 375/377, Minigames 289/291 and Central 733/736. The client's own open test agrees: CS8181 calls
CS8081(1028, 1622), which reads param 3505. The window's onload (CS11406 then CS11407) unhides 1477:704.

The code had used 1477:9 (before 12:53 today), then 1477:705 with 703/704 toggles (the 12:53 change).
Neither component is the host.

**Fix.** `Native950AreaLoot` now uses `WRAPPER = 704` and `HOST = 706`. Open mounts 1622 at 1477:706 and unhides 704.
Close closes 706 and hides 704.
- The pins in `area-loot-window-950.properties` (20 pins) cover:
  - struct 31389 (`22.980.29`);
  - 1477:704, 705 and 706;
  - CS8081 and CS11406-11410;
  - the 1622 components.
- `Native950AreaLootAcceptance` asserts the 706 mount and the 704 unhide, and checks that nothing mounts at 705.

## 2. The target nameplate (1488/1490) was mounted inside the 200x100 Combat Target window

**Symptom.** The nameplate (target box 1490 inside 1488:4, bound to the NPC by IF_OPENSUB_ACTIVE_NPC) did not follow
the NPC's head.

**Cause.** `Native950TargetHud` mounted 1488 in the Combat Target layout slot (key 2008, struct 28052):
- the wrapper 1477:593 is a 200x100 box at (170,150);
- the host is 1477:595.

The client picks between two modes using varbit 22332, "target information undocked". The server never sets it,
so it is 0, which means over-head mode:
- **CS7** (an engine hook) projects the target's head to screen coordinates (opcodes 0x6d5 and 0x7e7).
- **CS5** places 1490:13 at those coordinates, clamped to the width and height of 1488:0.
  - Inside the 200x100 slot, the clamp pinned the plate in that small box.
- **CS7702**, in over-head mode, *hides* slot 2008 once 1490 is mounted in 1488:4.

So 1488 must fill the whole window.

**Where real RS3 mounts it.** OpenNXT919's packet-derived login opens 1488 walkable at 1477:760.
- **919 data.** OpenRS2 cache 533 (build 919.1) shows 1477:760 there is a fill-parent, visible, childless container
  directly under root 23. Only group 3/1477 was fetched, to the session scratchpad.
- **Alignment.** A structural alignment of root 23's children in 919 with root 28's children in 950 maps
  919 755/760/761 one-to-one to 950 806/811/812.
- **950 component.** 950's 1477:811 has the same shape. No layout slot owns it, and no client script references it.

Two other leads were ruled out:
- The 947 engine's `sendCombatTargetInterface` puts 1488 in a root layer when docked, and in slot 2008 only when
  undocked. Its literal component (523/524) is a different revision's numbering; in 950 that number is the Group Chat
  List host.
- **Trap:** importing `verify_950_components` re-points the cache reader to the 950 cache. A first "919" read
  therefore showed the 950 layout. Read the foreign cache's bytes in a separate process first.

**Fix.** `Native950TargetHud.host(p)` picks the component:
- varbit 22332 = 0 (the default): mount 1488 at 1477:811 and keep wrapper 593 hidden.
- varbit 22332 = 1: mount at 1477:595 and unhide 593/595, as before.

`bootstrap` closes a stale mount if the mode changed.

The pins and checks were updated as follows:
- `target_hud_evidence.py` now pins 1477:811 and asserts its shape and that it has no slot owner (180 pins).
- `Native950TargetHudAcceptance` asserts:
  - the 811 mount and the hidden slot;
  - the undocked move to 595;
  - the return to 811, with the same NPC context restored.

## Verification

- `Build-Valthyron952.ps1 -Tasks compileJava,compileTestJava` passes.
- Targeted acceptances on frozen classes (`temp/loot-nameplate`): 8 of 8 pass.
  - AreaLoot, DropSocialSettings, TargetHud (42 checks), Abyssal, EkZekKil, StormShards, NecromancyAbility, BVorago.
- **Full batch:** 793 programs, 737 pass. All 56 failures also fail on the pre-change jar with the identical first
  error (28 known, 28 missing from the known list).
- **JUnit:** 3,674 tests, 0 failures.
- **Deployed 16:02 CDT** (server PID 25108).
- **Not verified headlessly:** rendered pixels, i.e. that the plate sits over the head and the loot window is on
  screen. That needs a live client check.
