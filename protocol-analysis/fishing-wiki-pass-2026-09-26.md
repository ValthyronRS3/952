# Fishing - RS3 wiki authenticity pass (26 Sep 2026)

Compared native Fishing (fourth pass) with the current wiki: Module:Fishing chance calculator/data (unchanged since
15 Apr 2026), the Fishing page (Mechanics/Buffs; its only XP edit since then, 270 -> 460, is the Wendlewick fish farm's
giant crayfish, not a fishing spot) and the item/outfit pages. Backup: `backups/fishing-20260926/`.

## Already matching (verified by script)

- Every catch row's level, XP, low and high chance matches the module (45 catches incl. the Big net junk rows and swamp
  weed). Lava eel keeps 60 XP: the module says 30, the item page (more specific, and current) says 60.
- The catch formula floor(((99-level)*low + (level-1)*high)/98) against 0..255; the tool multipliers (rod-o-matics,
  crystal rod, dragon harpoon, Tavia's rod) and the Fishing cape perk were already implemented.

## Added (`Native950FishingBoosts`)

| Source | Effect |
|---|---|
| Shark / tiger shark / burnt shark outfit (full, mixable) | high chance x1.05 |
| Fury shark outfit (full) | x1.07; 10% extra fish without XP; 50-60% chance to save bait |
| Granite crab / ibis / granite lobster familiar | x1.01 / x1.02 / x1.03 and 1 / 3 / 4 invisible levels |
| Ring of Whispers | +3 invisible Fishing levels (item page; the Buffs table's x1.03 row conflicts - the item page wins) |
| Fishing outfit | 1% XP per piece + 1% set (5%); shark outfits inherit it per worn slot |

Invisible levels use the wiki formula floor(levels * floor(10*(high-low)/98) / 10), added to both chances after the
multipliers.

## Verification

- `Native950FishingCookingAcceptance`: PASS incl. a new boosts stage (cache names, set detection, XP %, the exact chance
  math - shrimps 48/256 with fury + Ring of Whispers -> 54/279, extra fish and bait-save thresholds) and all existing
  real-catch stages on the new code path.
- JUnit green; 18 related acceptance programs: 17 pass, the 1 failure (FamiliarCombat) is a known baseline failure.

## Not done (with reason)

- Deep Sea Fishing hub fish (magnetic minnow, sailfish, jellyfish, manta ray, sea turtle...) - the hub is not placed
  natively; The Arc fish (Waiko) and Tarddiad floating crystals (The Light Within) - areas/quests absent; Wendlewick
  fish farm.
- Skillchompas, Honed perk, perfect juju potions, Menaphos Port reputation, Deep Sea hub catch boost; the shark outfits'
  "consume all" toggle; "worn at least once" inheritance history.
