# Combat abilities handoff — 23 September 2026

## Result

The user's request was to implement all Melee, Ranged, Magic and Necromancy abilities using the current RuneScape Wiki. The four paired-cache books now have server actions for all **80 combat-ability rows: 18 Melee, 17 Ranged, 19 Magic and 26 Necromancy**. Greater versions, conjure commands and recast stages dynamically replace their base rows. Ordinary Magic spells are handled by the existing spell system and are not counted as new combat abilities. Work is confined to 950RevTest; 950OpenSource is unchanged.

Read ABILITIES-950.md for use and scope, and the per-style reports below for exact rules, Wiki references and fidelity limits. Current Wiki pages were fetched directly rather than relying on historical 910 mechanics or old search snippets. Cache structs, client scripts, animation data, item metadata and unlock variables were validated against the supplied revision 950 cache.

## Implementation map

Sources are under Valthyron952/game/com/rs/game/player/client unless noted.

- Native950AbilityBook and Native950AbilityExpansion register and route the four books. Native950OffensiveAbilities owns admission, adrenaline, shared global cooldowns, charges, channels and follow-ups. Native950AbilityLoadout and Native950BasicAttack implement current style damage and accuracy calculations.
- Native950MeleeAbilityExpansion and Native950AbilityCharges implement the expanded melee rows, greater variants, Dismember/Slaughter/Massacre chain, Greater Barge detached channels, movement, Meteor/Chaos effects and independent recharge clocks.
- Native950RangedMagicAbilityExpansion implements the Ranged/Magic rows, mobile Rapid Fire and eligible Snipe, personal Death's Swiftness, Sunshine field, Chain follow-ups, current costs, Flow/Runic Charge and targeted Magma. Native950PernixQuiver implements real two-slot stored ammunition for its ability selectors.
- Native950NecromancyAbilityExpansion, Native950Conjures and Native950Rituals cover all 26 rows, four spirits and commands, Necrosis/residual souls, incantations, talents and their native UI flags/statuses. Combat XP earns talent points separately from ritual XP.
- Native950MeleeCombat routes ability damage through the existing NPC ownership, controller, aggression, XP, loot and death system. Secondary damage does not stop an unrelated primary fight. Recoil respects life signs/death policy. Revolution self-buffs recheck GCD before a basic swing.
- Native950AbilityUnlocks persists bounded optional character feature tag 32. Codices are consumed only by validated inventory exchanges. Native950AbilityUnlockBindings publishes cache-derived flags without pretending quests were completed.
- Native950PowersUi, Native950Interactions, Native950Session and NativeDevelopmentCommands connect book/popout actions, normal action-bar assignment/activation, ground selection, codex/quiver operations and diagnostics. Native950BuffBar publishes verified Necromancy stacks/timers.
- Native950CombatPrayer handles Split Soul with recursion protection. Native950Loot applies eligible Golden Touch conversions while preserving original-item collection credit.

Save compatibility: old profiles remain readable. Ordinary item-state records remain version 1; Pernix quivers alone use a bounded version 2 item payload carried by existing inventory, equipment, bank, trade and death custody. No normal character is automatically given codex/talent unlocks. No changes were made to main account x.

## Validation

- Full integrated JUnit run: **2,633 tests, 0 failures, 0 errors, 2 skipped** (2,631 passed).
- Exhaustive cache inventory: 80/80 rows; reports/ability-coverage-950.tsv.
- Melee cache acceptance: 2,213 checks, 132 combat ticks, 650 decoded native packets.
- Ranged/Magic cache acceptance: 291 checks, including 49 encrypted activations.
- Necromancy cache acceptance: 155 checks; all rows activated, four conjure/command paths, native buffs, resource costs and teleport collision.
- Retained ability-bar regression: 17,794 checks, 99 encrypted inputs, 4,870 decoded frames. Assertions reflect two independent charges, Dismember recasts and delayed Ricochet returns.
- Independent buff oracle pins 175 cache identities/programs. Necromancy poison susceptibility imports 6,637 pinned Wiki NPC records; unknown IDs are not guessed susceptible.
- Cache-backed fixtures create disposable actors and do not load real account profiles.
- Initial deployed client login: bootstrap ok=28, failed=0, skipped=1. Live Vulkan smoke check using existing disposable z/z: entered World 1; Melee, Ranged, Magic and Necromancy Powers books all populated correctly. Low-level/locked rows displayed appropriately. Closed client and confirmed z removed from world before final repackaging/restart.
- These live checks verify book rendering and session stability, not every projectile, buff graphic or a full combat rotation. Server mechanics were exercised by the automated acceptance programs.

Final packaging after the full test run only incorporates the already-passing revised ability-bar acceptance assertions. Production ability code is the tested code. Build-Valthyron952.ps1 -Tasks @('jar','writeRuntimeClasspath') succeeded and the final jar was deployed.

Final runtime SHA256: **12E5C39AD4266D5C4021926C98E237F06DDF1DD4DBB0ACADE610189A1A9ED723**.

## Backups and operation

- backups/ability-expansion-20260923-053256 contains the initial prior client-side Java source subtree and runtime jar.
- backups/abilities-predeploy-20260923-061015 contains the complete players tree, server settings and previous runtime, copied with the server stopped.
- Previous runtime SHA256: 1318B7EB00088F2369FAC9EB5C002F95C2CE4CA10A6315B7B90E169.
- Use Build-Valthyron952.ps1 with JDK 8; server uses JDK 25. Runtime classpath: patches/classes plus OpenNXT/runtime/lib/*. Stop via Stop-950Test.ps1 before replacing the jar.
- Server and client PID records in logs are authoritative; numeric PIDs in older handoffs are historical.
- Grand Exchange settings and the previously implemented roadmap content are retained. Auto-fill remains controlled by server-settings.properties.

Diagnostic commands: `;;nxt abilities` reports coverage; `;;nxt abilities unlockall` deliberately grants implemented unlock flags to that character only, without granting levels, weapons, runes, ammunition or other resources. Examples: `;;nxt bar 1 rapid fire`, `;;nxt bar 2 sunshine`, `;;nxt bar 3 finger of death`. Manual/revolution modes use `;;nxt bar mode full` and `;;nxt bar mode revolution`. Use a disposable account for destructive/level-changing tests.

## Remaining fidelity boundaries

This is a broad PvM implementation; do not describe it as exact complete retail parity. There is no full player-versus-player ability engine. Every specialist weapon/passive, Invention perk, boss-phase exception, cosmetic projectile and optional client setting is not included.

Bone Shield activates, pays its initial rune cost, persists mode and exposes effective shield tier/payment APIs. There are **no shield-requiring native Defence ability consumers yet**; Anticipation is the existing defensive ability and needs no shield. A Defence pass must call the shared shield API.

Some quest-gated abilities can only gain their flag through diagnostics until those quests award it. Talent purchases are exposed by the Well menu, not a verified graphical talent tree. Ground-target abilities arm the next validated tile/Attack packet; no guessed native targeting-cursor script is sent. Rune pouch/nexus rune storage is not added in this pass. Adaptive Strike's precise cone is inferred; completely blocked far-Dive currently refuses without consuming cooldown; optional one-tick Double Surge/Escape delay is not exposed. Ungael lands on a collision-verified ritual-site tile, but its exact retail offset is unverified. Individual reports enumerate additional equipment/geometry limits.

## Evidence and references

All report paths below are inside Valthyron952/reports:

- melee-ability-expansion-2026-09-23.md
- ability-unlock-bindings-2026-09-23.md
- abilities-ranged-magic-2026-09-23.md
- necromancy-abilities-2026-09-23.md
- melee-expansion-acceptance-2026-09-23.log
- ability-bar-expansion-regression-2026-09-23.log
- abilities-ranged-magic-acceptance-2026-09-23.txt
- necromancy-abilities-acceptance-2026-09-23.log

Primary Wiki starting points: https://runescape.wiki/w/Abilities and https://runescape.wiki/w/Ability_damage. The per-style reports link every mechanic's source and explain disagreements between historical patch prose and current descriptions.
