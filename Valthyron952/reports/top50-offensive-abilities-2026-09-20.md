# Native950 manual Punish — 20 September 2026

Status: implementation, isolated validation and acceptance against the first successful shared build are complete; final shared release/deployment and visual verification remain with the root task. No live account, save, process or cache was modified by this work.

## Scope

Powers → Melee now accepts the current Punish row with ordinary, individually cache-pinned metal equipment (78 weapons, including off-hands, and 63 armour pieces; reviewed neutral cosmetics remain usable). The player must already be attacking an adjacent, admitted native PvM target and have both current and earned Attack level60. Unsupported equipment, controllers, missing ownership and invalid UI input fail closed. Other offensive abilities, action-bar use and automatic rotations remain pending.

An encrypted book click queues a bounded request. The existing combat engine commits it at a due attack after movement, rechecking the exact player/channel, target, equipment objects, active page, reach and actor state. One Punish replaces that attack and suppresses an additional off-hand attack. Both hand timers and the shared Anticipation/Punish global gate prevent extra same-tick attacks. Closing/replacing the page, cancellation, equipment replacement, expiry, session replacement, teleport or incapacitation prevents queued payment. Successful damage uses the existing native hit, retaliation, kill-credit, experience and death path.

## Current evidence

`tools/verify_950_offensive_abilities.py` derives and verifies181 raw-cache hashes plus structural assertions. Reproducible output is `protocol-analysis/offensive-abilities-950-evidence.json`; runtime pins and the equipment list are under `resources/native950/offensive-*.properties/tsv`.

The current active enum10147 maps child9 to struct14700/Punish. Slice14677 is absent; its former child16 is now Rend52781. Interface1450 component11 loads8422;8423 selects grid1450:3, and8426 uses struct2793 for dynamic child identity and Activate operation1. The accepted input is the existing proven IF_BUTTON1 contract, exact parent1448:3, component3, child9 and item-1.

Script3111's switch14700 reaches18647. That tooltip specifies110–130% ability damage and2.5× damage strictly below half target health. Struct14700 specifies Attack60,40ticks recharge and90/1000 adrenaline. Animation enum6727 is keyed by weapon item686: explicit18562–18564 plus authored default18560 are pinned with their current sequences. No910 packet ID or animation was copied.

The current [combat modernisation table](https://runescape.wiki/w/Combat_Style_Modernisation) agrees with the cache:24second recharge,9% adrenaline and one Bloodlust stack. Earlier beta killing-blow refunds are not in this current contract. The [ability-damage formula](https://runescape.wiki/w/Ability_damage) supplies the2026 logarithmic boosted-Strength contribution, weapon-tier cap and separate main/off-hand/two-handed floor order. Existing PvM damage potential and supported prayer multipliers apply. Current [critical strikes](https://runescape.wiki/w/Critical_strike) supply10% base chance and earned-Strength damage bonuses from10% to50%; final damage converts once to the engine's10LP-per-HP units, capped at30,000LP. The [basic-attack contract](https://runescape.wiki/w/Basic_attacks) supplies the three-tick global interval.

## Validation

- `logs/top50-offensive-abilities-isolated.log`: PASS1232checks,21encrypted inputs,266decoded encrypted frames. Uses real current-cache goblin data, collision, Player/NPC objects, world-thread combat phases, native Player/NPC viewports and ISAAC input/output. Covers ordinary and execute damage, cooldown boundary, exact adrenaline gain, source-selected animation, duplicate input and stale/invalid lifecycle cases.
- `logs/top50-offensive-abilities-unit.log`: PASS46tests:13focused arithmetic/provoke checks and33existing melee-loop tests. Covers damage floors, strict half-health threshold, critical boundary, damage cap, creature-only provocation, taken/stale targets and controller mutation.
- Cache/evidence oracle passes, and edited Java files retain CRLF.
- `logs/top50-offensive-abilities-shared.log`: PASS1232checks/21encrypted inputs/266frames against freshly built shared production classes, with only the acceptance classes overlaid.
- `logs/top50-offensive-anticipation-regression.log`: PASS368checks/35encrypted inputs/71frames against the same shared classes. The fixture now allows the first GCD-delayed swing to establish NPC retaliation before cancelling the player action. It explicitly checks the initial two blocked ticks and preserves both reduced and expired incoming-hit assertions.

The integrated life-sign acceptance also passes against shared production classes after an acceptance-only clock correction:4035checks,4encrypted inputs,1320frames (`logs/top50-life-signs-shared-gcd.log`). Its prior one-phase fixture never advanced the new ability gate. It now observes a positive NPC hit exhausting the player's initial1HP, verifies quarter-maximum rescue and single-item consumption, accounts for naturally elapsed ability recharge, and retains persisted family-cooldown/relogin and second-lethal ordinary-death checks. The original failure is preserved in `logs/top50-quest-materials-final-Native950LifeSignsAcceptance-before-gcd-fixture.log`; no rescue or combat production code changed for this correction.

## Additional quest seam

`Native950MeleeCombat.provoke(Player,NPC)` returns a refusal string or null. It starts NPC retaliation without forcing the player to attack, preserving single-owner encounters, actor identity, controller, plane, teleport and leash guards. Repeated provocation preserves attack cadence. The Restless Ghost helper supplies an exact-profile-only engine-unit damage override for its cache-verified Warlock; unrelated NPC formulas remain unchanged.

## Limits

This is one manually activated ability within the existing native auto-attack model, not a full2026 EOC conversion. The accepted gear subset excludes special weapons, perks and equipment procs. Critical damage is calculated but uses the already proven ordinary hitmark presentation. Bloodlust accrues one per successful cast, capped at four in session state; native buff presentation, spenders and complete Bloodlust lifecycle are pending. Cooldown overlays, global UI animation, PvP, specialised controllers, other abilities and action-bar/Revolution execution remain unavailable. Cooldowns follow the existing session-owned ability lifecycle: death reset and logout clear them; life-sign resurrection retains recharge and clears active resources. No persistent ability feature tag was added. No live-client Punish visual verification has been performed in this task.

## Shared deployment

Integrated, regression-tested and deployed with jar SHA-256 `458230C69429E53A9116E86B264958780C8D71760CD4C4DD276AC0FB0FCFF168`. See HANDOFF-TOP50-QUEST-MATERIALS-2026-09-20.md for the final shared acceptance results, live-check limits, backup and runtime details.
