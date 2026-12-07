# Player-owned housing (revision 950)

This implementation follows the July 2026 housing rework, using current RuneScape Wiki rules and the paired revision 950 cache. It is separate from the old revision 910 hotspot/room implementation.

## Getting started

1. Talk to Alfred Stonemason beside the Rimmington house portal, then the estate agent nearby. The tutorial supplies a free plot.
2. Enter the portal. House Controls appears in the minigames panel. Use Build Mode and Remove Furniture to clear the four broken pieces, then meet Alfred outside.
3. Saw the supplied logs, make the tutorial chair at the furniture workbench, and deposit it in Furniture Storage beside the portal. Bring a hammer and saw, or have them on your tool belt.
4. Enter, place and move the chair, add a square room, change a doorway to a wall/window, then return to Alfred. Completing the tutorial unlocks the full catalogue.
5. Craft furniture at a workbench, deposit it outside, then place it using the native catalogue and mouse preview. Removed furniture normally returns to storage; room construction costs are not refunded.

The tutorial temporarily filters the catalogue and storage to the lesson chair. Other deposited items remain saved and become visible after completion.

The existing diagnostic command `;;tele 2952 3228` reaches Alfred. `;;nxt house`, `;;nxt house build`, `;;nxt house leave`, and `;;nxt house status` are development shortcuts; they do not grant ownership or skip the tutorial.

## Implemented

- Durable 48 by 48 plots, 12 native room shapes, three floors, stairs, doorways, room movement/removal and Construction-based limits.
- 608 current furniture definitions with cache footprints, storage, placement, movement, removal and overlap checks. Ordinary furniture is reusable; the completed tutorial's crude chair follows its special removal rule.
- Native House Controls, furniture catalogue, construction and storage windows, plus Construction settings.
- Free plot tutorial, one-time rewards and quest progress.
- Five-owner homesteads with invitations, a finalised name, public/private access, shared grounds, visitors, plot swaps and leave-with-house-retained semantics.
- House Teleport from the Magic book, smaller Magic windows and action bar, including the free version unlocked by 50 Construction and the tutorial.
- Functional workbenches, ranges, water sources, larders, ordinary altars, Summoning restoration, potion cauldrons, portal nexuses and jewellery boxes, within the verified service coverage below.
- House/inventory/coin changes are prepared and checked before commit. Character checkpoints save furniture custody and layout together. Invalid housing saves are refused and retained for recovery.

## Settings and House Teleport

House Controls > Advanced Settings opens Gameplay > Skills & XP > Construction. Lock House controls access. Hide Furniture Storage, Continuous Placement and Expand Furniture Storage remember your preferences. Continuous Placement lets you place another copy while that furniture remains in storage.

Choose **House** or **Portal** in Arrival location. House Teleport then enters your own house (or your plot in your homestead) or arrives outside the Rimmington portal. The choice persists across logins.

Before the free unlock, House Teleport requires the normal spellbook, 40 Magic and one air, earth and law rune. At 50 Construction after completing There's No Place Like Home..., the free version works on all spellbooks without runes. You can drag either displayed spell from the main Magic book or its smaller windows onto an action bar, then activate it with a click or hotkey. Revolution does not cast house teleports automatically.

## Current limits

This is a substantial first implementation, not complete retail parity. Cosmetic wall/floor theme selection and several specialist furniture services still need their own verified bindings. Repair benches, costume/pet/trophy storage, lecterns, crystal of power, spirit trees/fairy rings and some unlock-dependent effects remain unavailable. Offline homestead houses can be visited, but facilities needing the owner's live state are refused.

Room floors now render correctly, but procedural grass tufts can still show through them. Native placement suppresses accidental walk clicks received in the same input batch; unusual packet timing can still leave ambiguity between a separate walk click and Alt walking. The doorway Window model, free House Teleport and immediate Arrival dropdown display are deployed and verified on screen. Stairs, upper floors and shared homestead visits have automated coverage but have not all been verified on screen.

Some nexus destinations require achievement or minigame progress that this server does not yet expose; these refuse before charging runes. Two travel arrivals remain withheld pending coordinate verification. Cauldrons admit only potion families supported by the existing effects engine; filling and drinking currently require the owner to be present and acting on their own cauldron. Altar of War restores Prayer and Summoning, but its cooldown reset is not implemented. Burners currently use the documented 130-second minimum with same-plot/same-floor counting; exact random duration and proximity need refinement.

See [current rules and facility coverage](Valthyron952/reports/housing-current-rules-2026-09-23.md), [native interface bindings](Valthyron952/reports/housing-ui-950-bindings.md), and [instances and homesteads](Valthyron952/reports/housing-instances-2026-09-23.md) for implementation evidence and precise limitations.

## Sources

- [Player-owned house](https://runescape.wiki/w/Player-owned_house)
- [Build mode](https://runescape.wiki/w/Build_mode)
- [There's No Place Like Home...](https://runescape.wiki/w/There%27s_No_Place_Like_Home...)
- [Homestead](https://runescape.wiki/w/Homestead)
- [Furniture storage](https://runescape.wiki/w/Furniture_storage)
- [House Teleport](https://runescape.wiki/w/House_Teleport)

Wiki revision snapshots and the source manifest are retained under `temp/housing2026/wiki`. Cache pins deliberately refuse changed definitions instead of guessing identities.
