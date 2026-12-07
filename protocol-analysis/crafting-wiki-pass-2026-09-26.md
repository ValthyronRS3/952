# Crafting RS3-wiki pass (2026-09-26, not deployed)

Scratch repo `temp/crafting/repo` (baseline 7f0a1e1), branch `q/crafting`, synced into Valthyron952 (40 files; originals in
`backups/crafting-20260926/`, list in CHANGED-FILES.txt). Research data in `temp/crafting/data` (wiki recipe bucket 1,645 rows,
urn bucket, cache census, compare.py). New acceptance `Native950CraftingWikiPassAcceptance` PASS (10,179 checks).
Crafting rows 443 -> 725. JUnit OK 2,958 (= baseline). Full acceptance run: no new failures versus baseline after the
fixes in the last commit (the targeted re-runs of every Crafting/Production/Skilling acceptance pass).

## Fixes (wiki wins)
- Production-only records' own award (param2696/2697) now paid: stone cutting 5/10 XP, granite 5kg->2kg 2.5 XP (+2x500g), 1 tick, knife.
- Extra fine sand: "Grind" with pestle and mortar, 10% per kg. Clay ring: moulded with a ring mould, 0 XP below level 4.
- Pre-nature amulet from a gem at a furnace (L31, 74 XP); tick corrections (black wizard gear, spiky vambraces, molten glass, pie dish, black cloth).
- Cooking and Farming urns filled 5x too slowly (stored a fifth against the full fill value) - fixed.
- Legacy 910 gem rows duplicated the Crafting rows and skipped the semi-precious crush roll - hidden.
- Wiki over record XP: monkeyspeak 4, demonic sigil 50, meteorite dust 80, hydrix dust 1,000, essence fragments 0, masterwork components.
- Kept: bowl firing 15 (wiki-internal clash), blurite keystone level 99 (wiki's 120 is above the cap).

## Added
- Native950CraftingWikiPass + crafting-wikipass-950.tsv: record decoder honouring secondary skill requirements/awards (birdhouses
  pay Fletching, dark ice shards pay Smithing, terrasaur maul, inquisitor staff), record cadence, quest gates, XP override.
  ~260 new rows: silver quest items, moonstone/platinum jewellery, hydrix brooch, ring of slaying, keystone, milestone capes,
  starbloom thread/cloth, masterwork components, shade staves, noxious weapons, god anima, khopeshes, cryptbloom, elite sirenic,
  dracolich/elite, dinosaurhide, blood necklaces, tier-90 rings, igneous capes, staffs of limitless, seed bag, flasks,
  polypore armour, blessed flask, feather headdresses, birdhouses, totems, brooches, refined anima cores, etc.
- Urns: Native950Urns for mining, fishing, woodcutting, smithing, hunter, runecrafting, divination and prayer (demonic ashes
  go into prayer urns); tier order, leftover, 10-urn cap (exquisite exempt), teleport/check; exquisite urn chain (porcelain clay).
- Tailoring (Native950Tailoring): pattern table, drafting table to 30%, tailor's dummy, focus windows, miscuts/damage/repairs,
  below-level halving, thread per wiki, adornment at the display (+5%/+10% at 106/109). 73 products from the records.
- Crafting cape family in the perk catalogue (64 capes / 68 pins): unlimited thread, 0.75% cut-all gems.
- Crafting Guild doors (Crafting 40, transcript lines), robust glass machine, clay/porcelain at water sources, item-on-station,
  Clockmaker's bench (POH, tiered), Wizard Jalarast splitbark, portable crafter (+10% XP, saves, 3x3), Pyrelord Immense Heat.

## Not done / not enforceable
- 67 wiki gates listed by Native950CraftingWikiPass.unenforced(): unimplemented quests (started/completed) and unknown unlock
  ids (62/10-18 milestone capes = all skills at N, 62/317 moonstone, 62/321-324 masterwork, 62/138-141 anima cores).
- Out of scope: player-owned ports (Death Lotus, leviathan, reefwalker), Dungeoneering floor crafting, Invention recipes,
  Lunar spells (Spin Flax, Superglass Make, String Jewellery, Tan Leather, Fire Urn), skillcape purchase from masters (no skill
  has it), Master Crafter custom-fit, urn enhancer, artificer's measure/bandana saves, Fremennik round shield, Suqah leather.
- Cross-skill note: other skills' decoders also read the output item's XP where the record carries its own (Fletching arrow
  shafts, some Summoning scrolls) - worth a follow-up.
