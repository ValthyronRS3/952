# Revision 950 combat abilities

Implementation dated 23 September 2026. Work is confined to `950RevTest`; `950OpenSource` has not been updated.

## Coverage

Every combat-ability row in the paired cache books is registered and has a server action:

| Book | Rows |
| --- | ---: |
| Melee | 18 |
| Ranged | 17 |
| Magic abilities | 19 |
| Necromancy, conjures and incantations | 26 |
| Total | 80 |

Ordinary Magic spellbook spells share enum 6740 but are a separate existing spell system, not additional combat ability rows. See `Valthyron952/reports/ability-coverage-950.tsv` for the exhaustive inventory. Greater variants, conjure commands, Dismember/Slaughter/Massacre, and Spectral Scythe stages replace their base row dynamically.

The current RuneScape Wiki was read through its public parse API and compared with the local cache. This matters because the March 2026 combat changes differ substantially from the old 910 abilities and from older search snippets. Ability identity, animations, native unlock variables and relevant item metadata are validated against the paired cache before use.

## What is connected

- Powers books and smaller ability windows, action-bar clicks/keys, existing drag assignments and Revolution.
- Level, weapon, unlock, ammunition, rune, ectoplasm, soul, necrosis, adrenaline and cooldown checks before activation.
- Multi-hit attacks, channels and interruptions, damage-over-time, area attacks, greater variants, movement, independently recharging charges and supported item/perk modifiers.
- Native NPC damage, aggression, health bars, XP credit, loot, respawn, life signs and death handling. Ability effects do not maintain a second reward engine.
- All four conjures, their command transformations, talent purchases at the Well of Souls, and Necromancy incantations.
- Persistent codex/talent progress in optional character feature tag 32. Existing profiles remain readable. Existing characters are not automatically granted unlocks.
- Pernix quiver's two ammunition slots. Unlock a new quiver, then use arrows or bolts on it; select ammunition from the abilities or the worn quiver menu. It travels with the item through inventory, bank, equipment and saved storage. Existing non-quiver item-state records retain version 1; quiver records use bounded version 2.

## Testing in game

Use the existing skill/equipment commands to prepare a disposable character. `;;nxt abilities` reports coverage. `;;nxt abilities unlockall` deliberately grants the implemented unlock flags to the current character for local testing; it does not grant levels, equipment or resources.

`;;nxt bar 1 rapid fire`, `;;nxt bar 2 sunshine`, and `;;nxt bar 3 finger of death` assign ability rows. Choose the matching equipped style, attack a suitable creature, then use the ability. Use `;;nxt bar mode full` for manual tests or `;;nxt bar mode revolution` for automatic bar use. Normal codices can also be read from the backpack; learned greater versions share the original slot.

Dive/Bladed Dive and targeted Magma Tempest are armed from their icon, followed by a ground click (or an NPC Attack for damaging Bladed Dive). The normal client coordinate packet supplies the destination, with server collision/range checks.

## Validation

The JUnit regression suite, exhaustive cache-row inventory and three cache-backed ability acceptance programs are run before deployment. The latter create disposable actors and exercise native encrypted action-bar inputs, resource costs, damage ticks, commands and native variables. They do not load real account saves. Final counts, logs, runtime hash and any live client checks are in `HANDOFF-ABILITIES-2026-09-23.md`.

## Fidelity boundaries

This is a broad PvM implementation, not a claim of complete retail parity. The existing engine has no equivalent full PvP ruleset. Not every weapon special, perk, set bonus or exceptional area rule is covered by this ability pass. The Wiki does not document every AoE geometry exactly; the melee report identifies the inferred Adaptive Strike cone.

Bone Shield toggles, saved selection, effective shield tier and rune-payment API are implemented; there are no native shield-requiring defensive abilities yet to consume that API. Anticipation does not require a shield. A subsequent Defence ability pass must use that shared API.

Quest-gated unlocks remain explicit flags, never fabricated quest completion. Codices and the diagnostic unlock command can grant implemented flags; absent quest content cannot award its unlock through gameplay yet. Ground targeting uses the existing validated input route. Ability animations use cache data, but not every ability-specific projectile, graphic and optional settings variation has been reproduced or visually compared with retail.

Detailed mechanics, source links and remaining edge cases:
- `Valthyron952/reports/melee-ability-expansion-2026-09-23.md`
- `Valthyron952/reports/abilities-ranged-magic-2026-09-23.md`
- `Valthyron952/reports/necromancy-abilities-2026-09-23.md`

Useful current sources: [Abilities](https://runescape.wiki/w/Abilities), [Ability damage](https://runescape.wiki/w/Ability_damage), [Necromancy](https://runescape.wiki/w/Necromancy), [Greater Barge](https://runescape.wiki/w/Greater_Barge), [Death's Swiftness](https://runescape.wiki/w/Death%27s_Swiftness).
