# Four feature implementation — 25 September 2026

Implemented in `950RevTest/Valthyron952`, packaged into the project's OpenNXT runtime jar, and rebuilt the Kotlin lobby overrides. No server restart, listener, saved-account edits or changes to the separate AstraNXT project.

## Player-facing changes

1. **Standard equipment siphoning.** Use equipment siphon **36730** on supported augmented equipment in the backpack, in either direction. The confirmation shows base Invention XP. Requires the discovery and level 27 Invention, plus equipment level 4+. Payout uses the two-level penalty, tier scaling and level-12 cap. Levels 13–15 have a 50% conservation chance; level 16+ always preserves the siphon. Resets item XP while preserving UUID, gizmos and other equipment state. Cancellation, changed items, replayed input and controller refusals cannot consume or reward the transaction.
2. **Slayer helmet bonuses.** Wear basic helmet **13263** for melee, or full helmet **15492** (and verified cache variants) for melee/ranged/magic. Matching native Slayer tasks and category aliases provide **12.5% accuracy** and **7.5% direct damage**. Off-task creatures and bleeds receive no damage bonus. Secondary attacks resolve their own target accuracy. Full helmets also retain the basic helmet's protective functions, including off-task protection. Cache item **13277 is masked earmuffs**, not a bonus-bearing helmet.
3. **Named ability presets.** Left-click the existing action-bar settings cog, select a slot, then Save current bar, Load or Rename. Ten presets store all 14 bar slots, combat mode and Revolution settings in the native character checkpoint (feature tag 35). Overwriting prompts for confirmation. Loading cancels a queued attack/channel but preserves cooldowns and adrenaline. Rename input is bounded and requires an owned, current input dialog. Corrupt saved preset data is preserved and refused.
4. **Combat and Slayer pet rolls.** Credited kill XP rolls pets for the selected combat training skills, Constitution and Necromancy. Successful Slayer task rewards roll Crabbe, including the final task kill. Rolls use earned base XP, respecting damage/skill splits without multiplying rates by server XP boosts. XP locks still allow eligible pet rolls. Generic XP grants do not roll pets. Existing ownership checks, bank/pending delivery, Inspect/unlock and persistence are reused.

## Validation

- **139 unit tests passed**, across the new feature tests and combat experience, Slayer, action-bar events, Invention experience, skilling pets, melee combat, offensive abilities, combat styles and second-pass combat suites.
- **57 new real-cache acceptance checks passed**: encrypted siphon and preset inputs, stale/cancelled/replayed confirmations, item identity/gizmos, conservation thresholds, naming, cooldown/adrenaline retention, atomic checkpoint round-trip, helmet on/off-task and bleed behavior, full helmet protection, combat pets and final-task-kill Crabbe rewards.
- Existing **215-check Invention** acceptance and **50-check pet delivery** acceptance suites passed.
- JDK 8 engine build and JDK 25 Kotlin lobby override compilation passed. Build emits existing compiler/deprecation warnings.
- Final runtime jar matches the built jar: SHA-256 `EEA3BB911BCF8F2BF1415F4D12D6F43BE39E0D77192634222E97311965E709D7`.
- Updated project audit: 101 implemented, 89 partial, 124 not implemented, 71 legacy-only, 21 absent, 2 excluded (408 entries). All section counts independently reconciled. Only 32 intended values changed; unrelated cell styling, dimensions, panes and filter preserved. Changed rows and Summary rendered for review.

Tests run in isolated JVMs with read-only cache access and in-memory players. A live client playthrough/relog is still pending; these results do not claim live-client visual verification.

## Files and evidence

New implementation classes: `Native950EquipmentSiphon`, `Native950SlayerHelmet`, `Native950AbilityPresets` under `game/com/rs/game/player/client/`.

Integration touches: `Native950InventionItems`, `Native950AbilityLoadout`, `Native950MeleeCombat`, `Native950OffensiveAbilities`, `Native950RangedMagicAbilityExpansion`, `Native950ActionBar`, `Native950Interactions`, `Native950CombatExperience`, `Native950Slayer`, and the outdated pet-hook comment in `Native950SkillingPets`.

New checks: `tests/modern947/Native950FourFeaturesTest.java` and `game/com/rs/game/player/client/Native950FourFeaturesAcceptance.java`.

Acceptance logs in this directory:

- `Native950FourFeaturesAcceptance-four-features-2026-09-25.log`
- `Native950InventionItemsAcceptance-four-features-2026-09-25.log`
- `Native950SkillingPetAcceptance-four-features-2026-09-25.log`
- `four-features-deployed-jar-2026-09-25.log`

Unit results: `../build/test-results/test/`. Build logs: project-root `logs/build-valthyron952.log` and `logs/build-950-lobby.log`. Source, original workbook and previous runtime jar backups: project-root `implementation-backup/four-features-2026-09-25/`.

## Remaining scope and live check

The spreadsheet's broader Slayer helmet and Pets rows remain **Partial**. Tiered helmet upgrades, enchantment, the Necromancy spectral-lens entitlement, Slayer-XP codex bonuses, boss pets, a pet log and the missing Summoning pet hook are not part of this pass. Crystal/mechanised siphons and bank-preset integration of action bars are also separate features.

On the next normal server start, validate the cog menu and rename input visually, save/load/relog a preset, siphon a levelled augmented item and inspect its gizmos, then compare on-task/off-task helmet combat. Do not use normal random pet drops as a deterministic smoke test; their reward and persistence paths were tested with injected deterministic entropy in the isolated acceptance harness.

Rule sources: [Equipment siphon](https://runescape.wiki/w/Equipment_siphon), [Equipment level](https://runescape.wiki/w/Equipment_level), [Full Slayer helmet](https://runescape.wiki/w/Full_slayer_helmet). Local 950 cache definitions and existing native skill/pet contracts determine supported IDs and persistence.
