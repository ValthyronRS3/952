# Farming and Construction: first 950 pass

The port uses the 910 FarmingManager crop levels, seed costs, planting/harvest XP and growth durations, plus HouseConstants.HObject furniture XP. Current 950 cache definitions supply scene transforms, menu operations, crop model stages, Construction product IDs, materials, level requirements and tools.

Farming supports 36 seeds across allotments, herbs, flowers and hops at 19 verified logical patches. Rake, use compost, plant, inspect, harvest and clear all work through normal world interactions. Crops are private per character, grow by absolute time while logged out, and save with the character inventory and XP. A full backpack retains the unharvested produce. Different scenery tiles belonging to one allotment share one crop record; the cache's single patch varbit applies to every tile. Growth is healthy and deterministic on this first pass. Disease, watering effects, trees, fruit trees, bushes, specialist patches and new post-910 crops remain refinement work.

Construction supports 45 flatpack recipes at the natural Rimmington furniture workbench, and at matching furniture/POH workbenches. It consumes current-cache materials, keeps hammer and saw, grants Construction XP and puts the real current flatpack in the backpack. Full POH ownership, room building, placing furniture, servants and fort contracts are not part of this pass.

## Try normal world locations

- Farming: Falador farm, `;;tele 3053 3305 0`. Allotment lies around 3050–3054,3307–3313; flower patch at3054,3307; herb patch at3058,3311. Bring rake5341, seed dibber5325 and spade952. Potato seeds5318 require three seeds, Farming1, and40minutes growing time. Guam seed5291 requires Farming9, one seed and80minutes. Marigold5096 requires Farming2 and20minutes. These are the original source timings, not accelerated debug timers.
- Compost: use compost6032, supercompost6034 or ultracompost43966 on a raked empty patch before planting. The bucket1925 is returned and yield improves.
- Construction: `;;tele 2940 3228 0`, click Construct on Furniture workbench139147 at2941,3229. Bring hammer2347, saw8794, four planks960 and four steel nails1539. Choose Crude wooden chair, then Make5; it makes the two affordable flatpacks and stops. The current output is61929, not the old8309 build-menu icon or obsolete8496 flatpack.

## Validation

- Native950FarmingStateTest: snapshot immutability, invalid/duplicate saves, offline growth boundaries, same-patch multi-tile identity and bounded crop rates.
- Native950FarmingConstructionAcceptance: all36 full planting/harvest loops and all45 material/output/XP recipes against the actual paired cache; cancellation, walking away, full backpack, tool retention and updated207/208 object transforms.
- Native950FarmingRoutingAcceptance: encrypted client click/use/dialogue packets, including morphed patch IDs, approach before animations, two locs sharing one patch, stale harvest clicks, native skill XP and Construction quantity menus.
- Build-time generator: tools/Native950FarmingConstructionAssetDump.java records only reviewed paired-cache definitions; runtime reads the pinned manifests and never self-approves changed assets.

## Visible crop state

All19 supported logical patches declare their current950 varbit ranges in the UI binding table. These map to five parent variables:12,13,14,16 and23. Farming combines each parent's owned slices, preserves unrelated slices, and publishes explicit empty-state resets at initial login/restore. The normal verified packet facade sends small or large variable updates as appropriate. Parent definitions, patch definitions and varbit definitions are all pinned. The packet acceptance now decodes actual encrypted outgoing variable packets and checks every parent's reset, all19 packed cleared states, and potato rake/plant/mature transitions; server-side state assertions alone are insufficient.