# Ranged and Magic ability pass — 29 September 2026

Source baseline: OpenRS2 2721 / client 950.1, read-only `cache`; Java 8 server source in `Valthyron952`. No cache editing, global build, deployment or server restart was performed by this agent. Source backups are under `backups/ability-pass-ranged-magic-20260929`.

## Evidence and scope

The live Wiki API was read on 29 September, including the ability released on 28 September. Raw revision IDs, timestamps and content are retained in `tools/ability-pass/ranged-magic/wiki-*-current.json`, `wiki-current.json` and the individual `wiki/*.wikitext` files. This avoids relying on search-index copies predating combat modernisation or Sanguine offering. Current cache identities and SHA-256 values are in `tools/ability-pass/ranged-magic/cache-probe.txt`; the probe uses `Cache.initFlatReadOnly`.

The complete current ranged/magic roster contains **37 ability rows**, including the two basic attacks, two quiver controls, targeted and untargeted Magma Tempest, and Sanguine offering. The entire roster is activated through encrypted action-bar input by `Native950RangedMagicAbilityAcceptance`. Existing damage windows and mechanics were compared with the Wiki pages below; stronger numeric/timing regressions were added for the changed behaviors. This is not a claim that every interaction with every weapon special attack or piece of equipment has been implemented.

## Changes

- [Sanguine offering](https://runescape.wiki/w/Sanguine_offering), Wiki revision 37189971: registered Magic row 265 / struct 53444, level 96, 150-tick cooldown. It sacrifices 40% of base Constitution HP, resets Runic Charge, uses no weapon, adrenaline, global cooldown, animation or sound, and is manual-only. The UI agent handles codex 63964, persistent unlock and client learned-state binding. Admission and cooldown checks remain in the shared authenticated ability route.
- [Imbue: Shadows](https://runescape.wiki/w/Imbue:_Shadows), revision 37145690: adrenaline now excludes Corruption Shot damage-over-time hits and Shadow Tendrils self-damage. Direct ranged hits still grant 5%; Tendrils still extends the buff by six ticks.
- [Searing Winds](https://runescape.wiki/w/Searing_Winds), revision 36967180: ranged casts snapshot the bonus for their delayed hits. A Snipe cast exactly on expiry retains the bonus when it lands three ticks later. Each Rapid Fire hit can extend a buff that expires on the current tick. Temporary per-impact overrides are restored in `finally`; weak strike keys do not retain completed attacks.
- [Greater Sunshine](https://runescape.wiki/w/Greater_Sunshine), revision 37076119: restored its damage-over-time effect. Planted Feet suppresses the damage effect on either Sunshine version. [Death's Swiftness](https://runescape.wiki/w/Death%27s_Swiftness) now respects the actual powered Planted Feet perk; the prior branch incorrectly limited it to Magic. Duration follows the current tooltip/cache contract of 50/63 ticks; the Sunshine article body has older, conflicting 52/65-tick prose.
- [Kerapac's wrist wraps](https://runescape.wiki/w/Kerapac%27s_wrist_wraps), revision 36984762, and [enhanced wraps](https://runescape.wiki/w/Enhanced_Kerapac%27s_wrist_wraps), revision 37183130: Dragon Breath enables the next Combust within ten ticks to emit ten hits immediately, with a 25% bonus. In reverse order, remaining Combust hits collapse on the next scheduled burn tick. Enhanced wraps with [Enchantment of flames](https://runescape.wiki/w/Enchantment_of_flames) increase this to 40% after 15 continuously equipped ticks. A new-to-used degradation transition retains the wear timer; removing the glove family resets it. Consuming the next instant Combust clears the pending buff.
- [Enchantment of dread](https://runescape.wiki/w/Enchantment_of_dread), revision 36971722, and [enhanced nightmare gauntlets](https://runescape.wiki/w/Enhanced_nightmare_gauntlets), revision 37183132: after 15 equipped ticks, Snipe emits one additional 150–180% hit when the target is not facing the caster, using the same facing criterion as the existing Flanking perk. It retains the normal accuracy/movement benefit. The UI agent handles persistent Imbue unlocks for both enchantments.
- [Combust](https://runescape.wiki/w/Combust), revision 37076081: restored the distinct powered Lunging multiplier without incorrectly adding damage prayers. Reapplying a caster's own same-ability DoT refreshes its scheduled instance; another caster's state remains independent. The common landed-DoT path also applies the melee agent's target-side gloves-of-passage modifier.
- [Exsanguinate](https://runescape.wiki/w/Exsanguinate), revision 37179394: Blood Tithe now stacks before the generating hit and increases basic Magic base damage by 1% per stack, up to 12. It includes Combust and the ordinary Magic basic attack, survives a spell switch and expires after 34 ticks without a new cast. Channel continuations add stacks; secondary targets, ordinary multi-hits and continued DoTs do not.
- [Incite Fear](https://runescape.wiki/w/Incite_Fear), revision 37180707: Glacial Embrace reaches five stacks, reduces Tsunami by 12 adrenaline percentage points per existing stack and expires after 34 ticks. Stacks are not consumed. Glacial gains occur after the ability's resource payment so Tsunami admission and debit use the same stack count. At five stacks an eligible Magic cast triggers a 10–50% Frost Surge against the target and up to eight other targets within two tiles, at most every 20 ticks. It uses damage potential, Magic prayer, Sunshine and ordinary critical chance; criticals feed the existing Tsunami buff.
- Secondary/channel/ground-field impacts now call the root agent's typed, pinned `Native950AbilityPresentation` impact helper. Targeted Magma activation calls its cast helper. Continuations do not restart the player's cast animation. Embedded sequence audio remains authoritative.

Wear tracking runs for every active native player through `Native950World` → `Native950MeleeCombat.afterMovement` → `Native950AbilityExpansion.tick`, including time outside combat.

## Full row review

All rows below pass the real-cache identity verification and are included in the encrypted activation sweep. Percentages are ability damage, before the shared damage-potential/crit/equipment calculation. Greater forms replace their base icon/struct through the UI agent's registry rather than adding a second conflicting ability row.

| Book/row | Ability | Reviewed server behavior |
|---|---|---|
| R1 | Piercing Shot | Two 45–55% hits; Snipe cooldown reduction; Fleeting Boots extension |
| R2 | Binding Shot | 65–75%, stun/bind, shared two-charge recharge |
| R3 | Escape | Collision-checked reverse dash; off-GCD; weapon-range distance |
| R4 | Snipe | 300–360% delayed hit, no fake initial zero hit; Nightmare movement/accuracy; enchanted secondary |
| R5 | Ricochet | 75–85% primary; secondary/fallback hits; greater and Caroming variants |
| R6 | Snap Shot | Two 135–155% hits; 25% adrenaline; no inherited threshold gate |
| R7 | Rapid Fire | Eight 75–85% mobile channel hits; bind and Winds extensions |
| R8 | Bombardment | 220–260% area hit; 25% adrenaline; no cooldown |
| R9 | Deadshot | Four 105–125% hits, or eight 55–75% cape hits |
| R10 | Death's Swiftness | Self buff, 1.5× direct ranged damage, normal/greater/Planted Feet duration |
| R11 | Galeshot | 90–110% and ten-tick Searing Winds; delayed-cast snapshot |
| R12 | Shadow Tendrils | Guaranteed-crit 200–240% target hit, 100–135% self-hit, Imbue extension |
| R13 | Corruption Shot | Five decreasing damage-over-time hits, area application, shared Corruption cooldown |
| R17/18 | Quiver slot 1/2 | Actual Pernix item state, selected ammunition and persisted quantities |
| R19 | Imbue: Shadows | 40% adrenaline cost, 50-tick direct-hit adrenaline buff with exclusions |
| R100 | Ranged basic attack | 90–110%, shared 3-tick basic attack cadence and 9% adrenaline |
| M1 | Runic Charge | 25-tick buff, consumed only by supported Sonic/Concentrated/Dragon Breath activation |
| M2 | Surge | Collision-checked forward dash, off-GCD |
| M3 | Impact | 65–75%, stun/bind and shared two-charge recharge |
| M4 | Chain | 70–90%, or 80–100% greater, chain targets and next-ability mirrors |
| M5 | Combust | Ten 27–33% hits; no prayer/crit boost; Lunging, Blood Tithe and Kerapac variants |
| M6 | Dragon Breath | 110–130%, Runic 260–310%, combusted-target bonus and area hits |
| M7 | Asphyxiate | Four 120–140% hits; Tumeken four-piece eight-hit variant; Channelled Might |
| M9 | Wild Magic | Two 125–155% hits; extra crit chance/damage; Blast Diffusion buff |
| M10 | Tsunami | 225–275% oriented footprint, crit adrenaline buff and Glacial cost reduction |
| M11 | Omnipower | 420–500%, or four 120–150% cape hits |
| M164 | Sunshine | Fixed 7×7 area, delayed-start 1.5× direct Magic buff and original-target damage ticks |
| M165 | Sonic Wave | 90–110%, greater 115–135%, normal/greater Flow and Runic extra reduction |
| M166 | Concentrated Blast | Three 30–40% or greater 40–50% hits, per-hit crit stacks and Runic bonus |
| M169 | Smoke Tendrils | Four increasing guaranteed-crit hits plus self-damage; channel interruption |
| M172 | Corruption Blast | Five diminishing hits; spreads remaining damage/timing without reinfecting its targets |
| M204 | Golden Touch | Manual self buff, eligible-drop conversion hook and teleport clearing |
| M216/217 | Magma Tempest | Eight fixed-area pulses; targeted ground validation vs target-centered form; no crit |
| M258 | Magic basic attack | 90–110%, rune/weapon gates and Blood Tithe/basic spell interactions |
| M265 | Sanguine offering | Newly registered; base-HP sacrifice, Runic reset, off-GCD/manual/no-weapon |

Individual Wiki pages matching every named row are saved locally, with additional current pages for greater variants, Flow, Channelled Might, Tumeken, spell stacks and equipment. Existing shared ability charges, equipment/rune checks, ownership/LOS restrictions, cooldown groups and player death paths were preserved.

## Validation

- Java 8 narrow compilation succeeded with the current root shared classes and the melee agent's modifier helper.
- `Native950RangedMagicAbilityExpansionTest` plus `Native950MagicAbilityEquipmentTest`: **24 tests passed**. Log: `protocol-analysis/ability-pass-ranged-magic-junit-2026-09-29.log`.
- Real-cache encrypted acceptance initially passed **382 checks / 69 casts**, including all 37 rows and Senntisten mechanics. Final run adds powered equipment and enchantment regressions; see the final result appended below.
- The effects-only acceptance tick now advances both ability and combat clocks while suppressing ordinary attacks. This fixes a fixture timing error that otherwise made an allegedly expiry-tick Snipe actually cast two ticks too late.
- Enchantment item consumption/duplicate refusal/persistence and all-row drag publication are validated by the UI agent's separate acceptance. Root owns the final combined build and final-package rerun.

## Explicit remaining limits

- A distinct current-cache Frost Surge visual/audio role has not been proven. Its damage/area/cooldown mechanics are implemented; the Incite Fear cast assets are not falsely replayed as an invented Frost Surge effect. Root's presentation report owns other per-row asset gaps, including any cache row lacking a typed cast animation or named effect binding.
- Dedicated Blood Tithe, Glacial Embrace and Frost Surge buff-bar icons/stack counts have not been bound. Action-bar availability and ability cooldown publication are covered separately; they do not prove those status icons.
- The diagnostic native acceptance proves wire activation, server HP/adrenaline/cooldown changes and scheduled effects; it is not a human visual/audio playback review of the rendered client.
- Dragon Rider amulet's separate Dragon Breath modifier/proc and broad special-weapon systems such as Roar/Ode or Fractured Staff interactions were not completed by this file pass. They must not be inferred from the full core-row coverage.
- Existing quest admission follows the project's existing native-quest policy. This pass did not claim to implement missing quest content, crafting recipes, every armour set, or every special attack.

## Edited files

`Native950RangedMagicAbilityExpansion.java`, `Native950RangedMagicAbilityAcceptance.java`, `Native950RangedMagicAbilityExpansionTest.java`, `Native950SerenSpells.java` (corrected integration documentation), and `resources/native950/ability-expansion-ranged-magic-950.properties`. The root agent supplied the ordinary basic-attack hooks and typed presentation; the UI agent supplied new unlock consumption and learned-state/action-bar publication.

Final fresh-build result: **PASS, 414 checks / 78 encrypted casts / all 37 native ranged and Magic rows**. Command: JDK 25 java -Xmx1536m -cp (fresh build/runtime-classpath.txt) com.rs.game.player.client.Native950RangedMagicAbilityAcceptance ../cache, working directory Valthyron952. Exit 0. This run used plain fresh runtime classpath, no isolated class or source-resource override. It includes actual powered Zaryte bow Planted Feet, staff Lunging, all three dread conditions and both flames warm-up conditions. The source and resource files are frozen pending the root final coordinated rebuild.
