# Ability pass: action bar and Powers UI — 29 September 2026

The UI pass covers every current melee, ranged and magic ability row in the paired OpenRS2 cache 2721/build 950.1. All implemented rows can be placed on the action bar through native drag packets. This is protocol and server-side validation; no claim of rendered-client observation is made.

| Book | Enum | Ability rows | Exclusions | Native book coverage |
|---|---:|---:|---|---|
| Melee | 10147 | 18 | No positive unmapped rows | Docked 1460 and Powers 1450 |
| Ranged | 6738 | 17 | No positive unmapped rows | Docked 1452 and Powers 1456 |
| Magic | 6740 | 20 | 229 actual spell rows, not combat abilities | Docked 1461/1884 and Powers 1459 |

The machine-readable inventory is `tools/ability-pass/actionbar-inventory-2721.tsv`. It includes Basic Attack, movement, utility, targeted Magma Tempest and Sanguine offering. Greater variants retain their base enum row rather than becoming duplicate bar entries. Removed abilities are not reintroduced.

## Implemented fixes

- Action-bar Use sprites now receive `0xa00002`, retaining click/drop and adding the native client's source bit23. The existing authored cache mask remains independently verified as `0x200002`. Thus slot-to-slot moves can originate at the client. Static slot validation rejects forged dynamic source/target slots and the drop-only container as a drag source. Swapping persists both slots.
- The latest cache scripts 8423/8426 create rows **0 through 265 inclusive**. `Native950PowersRows.ROWS` is now 266. The prior last-row264 prevented Sanguine offering's docked click despite that ability being available in the September28 cache. All compiled consumers must be rebuilt because Java inlines these constants.
- The queue/cooldown structure resolver now follows all nine greater-ability selections in scripts8247/8248. Flurry also selects empowered52782 or greater-empowered52785 using scripts8744/7495's EoC, melee-weapon, Attack and Bloodlust checks. Root moved the combat snapshot before Bloodlust is spent. Stable book/row identities continue to persist through upgrades.
- Sanguine offering codex **63964** consumes exactly one item and grants `sanguine_offering`. Refresh publishes **varbit62141**. This is proved by struct53444 param9487=`0x0100f2bd`, script15411's generic reference path, and actual950 opcode05b3 handler `0x1400a9470` calling `0x140339f40`: bit24 marks VARBIT and the lower24bits give its ID. Its definition is varp9679 bit31. The struct, varbit and item bytes are SHA-256 pinned before consumption.
- Enchantment of flames53363, agony53365 and dread53367 now route their actual **Imbue** inventory option to the Wiki's item warning and Yes/No choice. Yes atomically consumes the original item slot and saves the appropriate `enchantment_of_*` flag. No, duplicates and a changed source slot preserve items/progression. The original channel and dialogue owner must still match. Item names/options and raw bytes were checked and pinned. Level80 Invention is a creation requirement; the sources specify no separate Imbue level gate. Combat effects belong to the style/shared agents.

## Verification

- `Native950AbilityBarAcceptance`: **PASS, exit0 — 32,067 checks, 277 encrypted inputs, 9,280 decoded frames**. Log: `tools/ability-pass/actionbar-full.log`.
- All55 ability rows across all corresponding surfaces: **130 encrypted opcode12 drags**, exact packed slot varps and saved row identity. Nine further drags verify upgraded rows retain stable identities.
- Native docked row265 click and subsequent action-bar click activate Sanguine offering unarmed during GCD, publish cooldown6570 with struct53444/150ticks, preserve adrenaline and do not extend GCD.
- All3 enchantment flows use encrypted inventory IF_BUTTON and dialogue opcode101, including Yes/No, duplicate and changed-slot cases. Full-save relogin preserves bar layout, mode, Sanguine/greater unlocks and all3 enchantments.
- Full existing combat regression still checks native bar/book activations, damage, adrenaline, channels, cooldowns, buffs, Revolution, targeted area effects and save restoration. Stale assertions were corrected for newly registered Defence row18, Constitution auto-setup, preserved cooldown epochs and the current Melee-level refusal text.
- `Native950ActionBarEventsTest`: **PASS, 9 JUnit tests**, independently transcribing native begin-drag/drop/option bit gates. Log: `tools/ability-pass/actionbar-events-junit.log`.
- Compiled with JDK8 into isolated `tools/ability-pass/actionbar-classes` and executed using JDK25 against the readonly paired cache. Tests use updated isolated style/shared classes and source resources; root coordinates the final plain-classpath build/test.

## Files changed

`Valthyron952/game/com/rs/game/player/client/Native950ActionBar.java`, `Native950ActionBarEvents.java`, `Native950PowersRows.java`, `Native950AbilityUnlockBindings.java`, `Native950AbilityUnlocks.java`, `Native950AbilityBarAcceptance.java`; `Valthyron952/tests/modern947/Native950ActionBarEventsTest.java`; `Valthyron952/resources/native950/ability-unlock-bindings-950.properties`.

Backups precede all source edits in `backups/ability-pass-actionbar-20260929`. No cache, deployment, runtime service, reward or player-save files were modified. No shared Gradle build was run by this agent.

## Evidence and limits

Source references: [Action bar](https://runescape.wiki/w/Action_bar), [Abilities](https://runescape.wiki/w/Abilities), [Sanguine offering](https://runescape.wiki/w/Sanguine_offering), [Sanguine offering codex](https://runescape.wiki/w/Sanguine_offering_codex), [Enchantments](https://runescape.wiki/w/Enchantments), [Enchantment of agony](https://runescape.wiki/w/Enchantment_of_agony), [its transcript](https://runescape.wiki/w/Transcript:Enchantment_of_agony), [Enchantment of flames](https://runescape.wiki/w/Enchantment_of_flames), [Enchantment of dread](https://runescape.wiki/w/Enchantment_of_dread). Current API evidence includes agony revision36971721, transcript36882897 and Enchantments37023440 in `tools/ability-pass/enchantments-wiki-current.json`; the ranged/magic agent saved the other current pages.

Reproduction evidence: `actionbar-scripts-2721.txt`, `actionbar-cooldown-scripts-2721.txt`, `sanguine-unlock-evidence-2721.txt`, `ability-variants-2721.txt`, `enchantment-items-2721.txt`, with adjacent read-only probes under `tools/ability-pass`.

The existing off-bar drag leaves its slot in place; clearing is available through the bar UI. Input packet tests plus independently derived native gates prove the available routes, but cannot observe actual cursor motion, rendering, or audible playback. Default Berserk/Dive/Bladed Dive/Death's Swiftness animation IDs were not guessed. A short AV audit supplied root with current Surge18358/Escape18527 typed cast links3537/3526 and Surge embedded audio; cosmetic Berserk sequences were explicitly not adopted as default combat animation.

## Fresh-build regression follow-up

The coordinated build exposed two older acceptance fixtures that treated real, supported abilities as invalid input. `Native950AbilitiesAcceptance` now uses Defence row99 instead of Freedom2, and `Native950OffensiveAbilitiesAcceptance` uses melee99/101 instead of Dive7/Basic Attack100. Each replacement is explicitly checked absent from both the current cache enum and registry. Wrong component/item/option, closed page and owner/session mutation coverage remain intact. No production behavior changed.

Narrow compile of those two acceptance classes ahead of the otherwise plain fresh runtime classpath:

- `Native950AbilitiesAcceptance`: **PASS, exit0; 1,997 checks, 26 encrypted inputs, 620 decoded frames**.
- `Native950OffensiveAbilitiesAcceptance`: **PASS, exit0; 2,063 checks, 22 encrypted inputs, 540 decoded frames**.

Logs: `protocol-analysis/ability-pass-validation-2026-09-29/Native950AbilitiesAcceptance-narrow.log` and `Native950OffensiveAbilitiesAcceptance-narrow.log`. Both acceptance source edits were reported to root for the final rebuild. Backups are in the same pre-edit backup directory.
