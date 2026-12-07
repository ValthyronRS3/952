# Slayer equipment audit — 3 October 2026

This pass corrects equipment requirements shared by Slayer monster families. It does not establish complete special-attack coverage for every monster from Slayer 1–120.

## Implemented

- Protective items must occupy their proper equipment slot. Backpack and pocket-slot copies no longer satisfy earmuffs, nose peg, mirror shield, face mask, spiny helmet, Slayer gloves, lit bug lantern, insulated boots, witchwood icon, or spiked gauntlets requirements.
- Slayer bells and crystal chimes remain usable from the backpack or tool belt. Finishing items retain their separate backpack/tool-belt handling.
- Mask of Stone, Helm of Petrification, Mask of Reflection, and Helm of Little Kings substitute for a mirror shield against basilisks and cockatrice. Equipped sunglasses also substitute; inventory and cosmetic copies do not.
- Masked earmuffs protect against banshees and dust devils. They no longer incorrectly replace a nose peg, spiny helmet, or witchwood icon. Slayer helmets also no longer incorrectly replace the witchwood icon.
- Turoths and kurasks accept equipped leaf-bladed spear/sword, compatible broad arrows or broad/royal/ascension bolts, or selected Slayer Dart with its supported weapon. Arbitrary weapons with Slayer equipment in the backpack, mismatched arrow/bolt weapons, other selected spells, and Necromancy are refused.
- Pernix's quiver eligibility reads the compatible ammunition stack without changing its selected slot during the read-only attack gate.
- Slayer kill credit preserves the existing Slayer-level and Magister checks but does not repeat equipment checks after a successful killing hit. Consuming the last bolt or changing equipment while a projectile is in flight no longer cancels task credit or Slayer experience.

## Files

- `game/com/rs/game/player/client/Native950SlayerEquipment.java`: equipment and weapon eligibility.
- `game/com/rs/game/player/client/Native950Slayer.java`: equipment delegation and death-credit check.
- `resources/native950/slayer-gear-950.tsv`: corrected substitutions and weapon guidance.
- `tests/modern947/Native950SlayerEquipmentTest.java`: four focused regression tests.
- `game/com/rs/game/player/client/Native950SlayerEquipmentAcceptance.java`: paired-cache acceptance executable.

## Validation

Compiled changed sources with JDK 8 into an isolated overlay, using source resources ahead of previously built resources.

- `Native950SlayerEquipmentTest`: **4 tests passed**. Checks backpack/wrong-slot bypasses across 11 monster families, masked-earmuff substitutions, all four mirror-mask/helm variants, and retained backpack finishing items.
- `Native950SlayerEquipmentAcceptance ../cache`: **55 checks passed**. Checks actual cache weapon/ammunition identities, matching and mismatched ammunition, Necromancy refusal, Slayer Dart selection and weapon requirements, quiver fallback without mutation, full-helmet behavior, tool-belt exceptions, and task/XP credit after consuming the final bolt.
- Acceptance evidence: `temp/slayer-equipment/acceptance.log`.
- The final-bolt case models the firing transaction's resulting equipment state and invokes the real registered-NPC death-credit path. It does not claim a complete live projectile encounter.
- No server deployment or restart was performed.

## Sources

Public RS3 Wiki revision content was retrieved through its MediaWiki API on 3 October 2026; browser results were also inspected. The Wiki was used for gameplay rules; the paired local cache was used for item identity and equipment compatibility.

- [Turoth](https://runescape.wiki/w/Turoth), [Kurask](https://runescape.wiki/w/Kurask), [Slayer Dart](https://runescape.wiki/w/Slayer_Dart): permitted weapons, ammunition, spell and Necromancy exclusion.
- [Mirror shield](https://runescape.wiki/w/Mirror_shield), [Mask of Stone](https://runescape.wiki/w/Mask_of_Stone), [Mask of Reflection](https://runescape.wiki/w/Mask_of_Reflection), [Sunglasses](https://runescape.wiki/w/Sunglasses): equipped protection and substitutions.
- [Earmuffs](https://runescape.wiki/w/Earmuffs), [Face mask](https://runescape.wiki/w/Face_mask), [Nose peg](https://runescape.wiki/w/Nose_peg), [Slayer helmet](https://runescape.wiki/w/Slayer_helmet): headgear effects.
- [Harpie Bug Swarm](https://runescape.wiki/w/Harpie_Bug_Swarm), [Slayer gloves](https://runescape.wiki/w/Slayer_gloves), [Gelatinous abomination](https://runescape.wiki/w/Gelatinous_abomination), [Spiked gauntlets](https://runescape.wiki/w/Spiked_gauntlets): items must be worn.
- [Witchwood icon](https://runescape.wiki/w/Witchwood_icon), [Cave horror](https://runescape.wiki/w/Cave_horror): neck-slot scream protection.
- [Molanisk](https://runescape.wiki/w/Molanisk), [Warped tortoise](https://runescape.wiki/w/Warped_tortoise): carried/tool-belt exceptions.

## Remaining limitations

- Existing protection handling blocks attacks when required equipment is absent. Retail often allows attacks while inflicting special damage or stat drains; those penalties, and cave-horror safespot exceptions, are not implemented by this pass.
- Existing familiar eligibility calls the owner's Slayer attack gate. This still requires the owner's valid turoth/kurask weapon even though the Wiki permits familiar damage independently.
- This pass does not add endgame monster specials, elite spawn behavior, encounter transformations, or complete area-specific mechanics. Catalog/profile coverage and special-mechanic completeness must be reported separately.
- Magic eligibility reuses `Native950MagicSpecials` supported weapon list. Extending that subsystem's weapon variants is outside this change.
