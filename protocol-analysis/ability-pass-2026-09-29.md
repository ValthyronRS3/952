# Ability implementation and melee approach pass — 29 September 2026

This pass compares the current three-style ability catalog with RS3 Wiki revisions retrieved on 29 September 2026 and the paired read-only OpenRS2 2721 / build 950.1 cache. It adds missing behavior and native presentation/input wiring. It also reproduces and fixes the reported reciprocal player/boss melee movement loop. The final build, tests and packaged-cache checks passed; the remaining fidelity limits below are explicit.

## Implemented coverage

The catalog contains **55 melee, ranged and magic rows: 18 melee, 17 ranged and 20 magic**, plus greater/recast variants. Ordinary combat spells are kept separate from ability rows. The native drag sweep exercises every row and all 130 supported ability-book drag sources; the style suites exercise casts and mechanics. Stable book/row identities, greater and empowered icons, cooldown overlays, saved bar slots, resource checks and unlock state are covered by native packet acceptance tests. The exhaustive cache census now rejects every missing row, including Sanguine offering; its former pending exception was removed.

- [Melee audit and per-ability details](ability-pass-melee-2026-09-29.md): recasts, charges, Bloodlust, Greater Fury, Greater Flurry, movement during melee channels, Bladed Dive admission/target selection, Passage/Agony modifiers.
- [Ranged and magic audit and per-ability details](ability-pass-ranged-magic-2026-09-29.md): Sanguine offering, Imbue: Shadows exclusions, Searing Winds snapshots, Sunshine/Death's Swiftness, Kerapac/Flames, Nightmare/Dread, Combust/Lunging, Exsanguinate and Incite Fear mechanics.
- [Action bar and unlock evidence](ability-pass-actionbar-2026-09-29.md): native drag-source flags, inclusive row265, all nine greater variants, empowered Flurry, Sanguine codex and three permanent enchantment Imbue flows with confirmation, item consumption and save/relogin checks.
- [Melee approach reproduction and fix](boss-approach-loop-2026-09-29.md): stale NPC follow queues and overlapping independently planned player/NPC routes. The correction preserves pursuit, encounter-owned movement and existing reach/collision rules.
- [Chaos Elemental spawn ownership correction](chaos-elemental-spawn-2026-09-29.md): final integration testing exposed a real collision with the current wilderness population table. The module now suppresses both its old and current table locations before placing the authored boss encounter. A deterministic two-lifecycle regression passes; the old module fails at the original collision.

Shared calculation changes use the target's actual drained Defence level when resolving ability loadouts. Current [Ability damage](https://runescape.wiki/w/Ability_damage), [Critical strike](https://runescape.wiki/w/Critical_strike), [Hit chance](https://runescape.wiki/w/Hit_chance) and [Damage over time](https://runescape.wiki/w/Damage_over_time) were checked against existing base damage, potential, critical and bleed calculations; matching formulas were retained. Current API snapshots and revision IDs are in `tools/ability-pass/shared-wiki-current.json`.

[Enchantment of agony](https://runescape.wiki/w/Enchantment_of_agony) now raises the enhanced Passage next-attack/bleed modifiers from 10%/20% to 16%/25% after fifteen continuously equipped ticks. The new/used forms share the timer; removing the glove family resets it. Out-of-combat wear is counted. Imbue consumes the verified item and persists the unlock; creation-level requirements are not incorrectly applied as use requirements.

The next-attack Passage/Agony factor is kept separate from shared cast modifiers, so it applies only to the Rend-marked target during area attacks. Native two-target regressions verify that nearby enemies retain ordinary Berserk/perk/prayer damage without inheriting another enemy's Passage bonus.

## Animation, effects and sound

New `Native950AbilityPresentation` resolves current authored cast, target impact and projectile references from typed struct/weapon-specific sequence parameters 2920, 2933 and 2940. It is called for accepted casts and landed primary/secondary/channel/field hits. Repeated channel hits do not restart the player's casting animation. Surge and Escape also use named legacy action roles corroborated by the current sequence-to-graphic chains (18358→3537 and 18527→3526).

`resources/native950/ability-presentation-950.properties` pins **877 raw assets, including 273 sequences, 104 spot animations and 319 sound archives**. The generator follows current definitions, graphic models, spot sequences and audio dependencies. Acceptance additionally checks actor legacy-frame/Animaya dependencies. Audio authored in SEQ opcode13 remains frame-timed on the client; it is not duplicated through synthetic sound packets. Actual encrypted casts verify actor animation, caster graphics, target graphics and projectile packets where the row authors them.

This verifies cache identity, referenced data and emitted server state, not observed rendering or audible playback in a logged-in client.

## Remaining fidelity gaps

Full row coverage is not complete retail parity:

- Default Berserk, Dive, Bladed Dive and Death's Swiftness presentation is still unbound where the current row lacks a proven body-animation/effect role. Cosmetic Berserk sequences were not substituted for the default ability.
- Some new ranged sequences carry SPOT-valued parameter9412. Its runtime role is not proven, so it is not assumed to be a projectile. Existing proven cast/impact/projectile references are wired.
- Frost Surge damage, area and cooldown are implemented; a distinct Frost Surge VFX/SFX mapping and new Blood Tithe/Glacial status-icon publication remain unverified.
- Certain melee first-impact delays remain immediate in the shared engine (notably Barge/Backhand, Overpower and the first Assault hit). This pass does not claim frame-perfect timing for every ability.
- Dragon Rider amulet's additional Dragon Breath proc, every special-weapon interaction, selected Bladed Dive skilling-tool exceptions and every equipment combination are not completed by this pass. See the style reports for the exact boundary.

## Validation and build

The reproducible suite is `tools/ability-pass/Test-AbilityPass.ps1`, with final logs under `protocol-analysis/ability-pass-validation-2026-09-29`. It builds with Java8 and executes cache-backed native acceptances with Java25 from the project directory. Native probes use disposable actors/channels and do not load player accounts.

The first combined JUnit run passed 501 of 502 selected tests. The classpath-scan test was blocked by the restricted Windows token denying Java8 `Path.toRealPath` for the project directory; the rerun with normal filesystem access passed all 502. No test or scanner implementation was relaxed to hide that environment failure.

Older negative-row fixtures were corrected to use independently verified absent rows because Freedom, Dive and Basic Attack are now supported. Two other historical fixtures were updated from direct hitmark IDs and immediate ranged impacts to current cache preference wrappers and measured projectile flight timing; see the [independent byte/flight evidence](ability-pass-legacy-fixtures-2026-09-29.md). The final boss seam failure was a production spawn collision, not a fixture assumption; its original failure log and old-module negative control are preserved.

Final coordinated JUnit result: **502 tests across 71 suites, zero failures, errors or skips**. All **19 selected native acceptance programs passed**, including the new movement, Chaos spawn, melee/Agony, ranged/magic, presentation and complete book-drag suites. After the final Chaos-only production correction, the affected boss seam/world/Corp+Chaos suites and deterministic spawn regression were rerun against the newly rebuilt classes; the stricter ability census was also rerun. The final packaged JAR passed full cache preflight and the exhaustive 81-row census (55 requested three-style rows plus 26 necromancy rows). No isolated class or source-resource overrides were used for the final validation runs.

Selected final evidence:

| Program | Final result |
| --- | --- |
| Ability presentation | 4,370 cache/audio/native-cast/effect checks |
| Melee expansion | 4,780 checks, 245 combat ticks; Agony and marked-target-only Meteor/Hurricane |
| Ranged/magic expansion | 414 checks, 78 encrypted casts, all 37 rows |
| Melee approach | 137 scenarios, 55,581 checks, 2,688 movement/combat ticks |
| Chaos spawn ownership | 100 checks, two complete real population/teardown cycles |
| Native book drag sweep | All 55 rows through 130 native book-source drags |

Machine-readable [JUnit summary](ability-pass-validation-2026-09-29/junit-summary.json), [acceptance summary](ability-pass-validation-2026-09-29/acceptance-summary.json), [build log](ability-pass-validation-2026-09-29/build.log), [packaged census](ability-pass-validation-2026-09-29/packaged-jar-census.log) and [cache preflight](ability-pass-validation-2026-09-29/cache-preflight.log) preserve the results. Earlier failed runs and negative controls remain available to distinguish fixture corrections from proven production defects.

Built artifact: `Valthyron952/build/libs/valthyron-952-1.0-UNTRACKED.jar`, SHA-256 `f4c01d75cead4d9c94164afe6a6ea60e01c22d6e2cdb0f7dc39251a047ee0d5e`; see [artifact metadata](ability-pass-validation-2026-09-29/build-artifact.json). No deployment or server restart was performed. The requested Settings menu behavior/persistence pass remains next in `work-queue-2026-09-29.json`; ability fidelity follow-ups remain recorded separately.
