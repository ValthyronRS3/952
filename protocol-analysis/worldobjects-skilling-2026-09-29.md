# World-object skill interactions, 29 September 2026

This pass used the mounted read-only OpenRS2 #2721 cache (950.1, captured 28 September 2026), not the older 2691 export. `Valthyron952/target-cache.json` remains unchanged. The native client reaches these features through `Native950Interactions`; the legacy `ObjectHandler` alone does not dispatch them.

## Changes

- **44 verified smithing station definitions now support their existing Deposit-all / Withdraw-all options.** `Native950MetalBankObjects` claims only the exact cache labels on existing pinned anvil, forge, burial anvil/forge and furnace owners. Deposit transfers ordinary and noted ores/bars plus contents of a held ore box. Withdraw returns notes through the existing metal-bank transaction. Unrelated inventory items and the ore box itself remain. These options previously failed the native object's admission gate.
- Withdraw asks for the existing Bank PIN when required. The deferred PIN continuation rechecks station identity, player state, distance and controller identity. Deposit does not ask for the PIN. Depositing in Wilderness combat is refused; withdrawal there reports the deposit restriction. The shared metal-bank transfer still checks inventory, storage caps and controller item policies.
- **Eternal magic tree Identify (cache option 5)** now reports its level, five-minute maximum and remaining shared felling timer through game chat. Identify does not start harvesting, award XP, yield a log, start a new timer or reset an existing timer. The usual approach/current-object/controller checks still apply.
- **Mining dispatch follows the selected cache label.** Only `Mine` starts the Mining action; `Prospect` prospects regardless of its slot. Empty, invalid and unrelated options do nothing. All currently admitted ordinary rocks put Prospect in slot 4; odd-slot Prospect definitions found in this cache belong to special/event resources not admitted by the ordinary Mining table. This is dispatch hardening, not a claim that common rocks had incorrect Prospect slots.

No skill rates, production recipes, resource levels or cache pins were replaced. No server was deployed or restarted and no account was written.

Changed runtime files: `Valthyron952/game/com/rs/game/player/client/Native950MetalBankObjects.java` (new), `Native950Mining.java`, `Native950Woodcutting.java`. Root integration adds the relevant calls to `Native950Interactions.java` without changing the legacy handler's skill math. Validation files: `Native950WorldSkillObjectsAcceptance.java`, `Valthyron952/tests/modern947/Native950WorldSkillObjectsTest.java`, and `Valthyron952/tools/Native950WorldSkillObjectProbe.java`.

## RS3 Wiki evidence

- [Metal bank](https://runescape.wiki/w/Metal_bank): station access, ordinary/noted deposits, ore-box contents, noted Withdraw-all, capacity, Bank PIN exception for deposits, Wilderness combat restriction. This uses the existing store rather than a separate inventory implementation.
- [Eternal magic tree transcript](https://runescape.wiki/w/Transcript:Eternal_magic_tree): Identify shows level 100, maximum 05:00 and remaining time or an imminent-fall message.
- [110 Woodcutting update](https://runescape.wiki/w/Update:110_Woodcutting_%26_Fletching_%28%26_Firemaking%29_-_New_Skilling_Update): describes shared tree timers and further eternal-tree mechanics. Those details were consulted to distinguish this menu repair from a full mechanic rewrite.
- [Empty tree plot](https://runescape.wiki/w/Empty_tree_plot): the Havenhythe nursery's separate tree is achievement-gated. Its definition was not added as an unrestricted ordinary tree.

## Current-cache evidence

`worldobjects-skilling-cache/admission.tsv` inspects 1,776 gathering/station definitions and records the existing Woodcutting, Mining, Crafting, Smelting and Smithing owners. This is a generic-owner audit, not a claim that every excluded definition is unimplemented: quest, event, Dungeoneering, Construction and other dedicated owners are separate.

`worldobjects-skilling-cache/mining-objects-950.tsv` records 830 Mine/Prospect definitions, including options and transforms. The accompanying read-only Mining probe outputs item/animation evidence as well.

`worldobjects-skilling-cache/placements.tsv` records actual map objects in these bounded sweeps: x4000–4400/y3000–3550, x2300–2340/y3590–3700, x3100–3300/y3150–3450, x2900–3100/y3350–3550. Map squares are decoded whole, so sample coordinates can lie just outside these tile bounds.

| Object | Current cache options | Actual sample placement |
|---|---|---|
| 131907 Eternal magic tree | Chop down, null, null, null, Identify | 2323,3589,0 shape11 rotation1; 2329,3588,0 shape10 rotation2 |
| 113258 Anvil | Smith, Deposit-all (into metal bank), Withdraw-all (from metal bank), Open smithing interface | 2886,3505,0 and 2883,3505,0 |
| 113259 Forge | Heat, Deposit-all (into metal bank), Withdraw-all (from metal bank), Open smithing interface | 2888,3506,0 |
| 112738 Forge | Heat, Deposit-All (Into Metal Bank), Withdraw-All (From Metal Bank), Open Smithing Interface | 2961,3438,0 |
| 113262 Anvil | Smith, Deposit-all (into metal bank), Withdraw-all (from metal bank), Open smithing interface | 3043,3334,0 and other Falador stations |

The acceptance independently scans the entire object-definition index and verifies all five operation slots on each existing station; **44 station definitions have metal-bank transfer menus**. Lower/upper-case cache label differences are accepted without admitting loose substrings.

Definitions 137002/137004/137006 are nursery transform parents (varbits 55166/58054/60514); their children include empty plot137008, sapling137009 and eternal tree137010. The latter is not a normal wild-tree placement and remains excluded. Several newer Tree/Oak definitions were also inspected; none was established as a missing ordinary harvestable placement in the bounded sweeps, so no name-only binding was added.

## Validation

- Isolated Java 8 compilation against the project's compiled runtime succeeded.
- `Native950WorldSkillObjectsTest`: **2 tests passed**, covering label/slot boundaries and observation of an unstarted, expired and reset shared timer.
- `Native950WorldSkillObjectsAcceptance <flat-cache>`: **465 checks passed**. Includes the 44-station cache sweep; real encrypted option2/option3 inputs through `Native950Interactions`; conservation of regular and noted ores; unrelated inventory preservation; held ore-box emptying; object-controller veto; remote access refusal; deposits with a locked PIN; PIN-protected withdrawal; post-PIN distance revalidation; real encrypted Identify option5 with no XP/log/timer mutation; empty rock operation cannot start Mining. The fixture writes no accounts and opens no listener.
- Read-only definition and placement probes succeeded against the currently mounted cache. The root task coordinates the final combined build and regression run.

## Live checks and remaining limits

1. At Burthorpe anvils near 2886,3505 or a Falador forge/anvil, carry regular ores, noted bars, unrelated items and a filled ore box. Use Deposit-all; verify the exact stored increase and remaining unrelated items. Use Withdraw-all; the stored ores/bars return as notes.
2. Try a withdrawal with an active locked Bank PIN. Cancel it, retry and unlock; walking away while the prompt is open must not allow the deferred transfer.
3. At 2323,3589, use Identify on an eternal magic tree. Before gathering it reports 05:00. After its existing felling timer begins, it reports the same timer; the menu itself does not reset it. Check the chat output in the real client.
4. Use Prospect and Mine on a normal ore rock; verify only Mine starts gathering.

Identify uses game chat rather than the retail tooltip/pop-up. The existing eternal-tree implementation starts its timer on the first successful log and does not yet implement idle regeneration, all life-extension effects, the overhead progress bar or Lumberjack's Intuition. This pass deliberately exposes the existing timer without changing recently revised Woodcutting yield logic; full eternal-tree mechanic parity remains separate work. Generic skill admission data does not constitute coverage of every quest/event object.
