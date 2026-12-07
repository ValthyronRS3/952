# Combat & Action Bar settings pass — 29 September 2026

Current-cache evidence: OpenRS2 2721, client 950.1, read-only `cache/`. The native Gameplay interface is 365, DB31/enum14569 category0 is Combat & Action Bar, and its sections are25–29 plus15–16. This pass uses the existing native settings rows; it does not replace Gameplay with a custom menu.

## Scope and evidence

`tools/settings-combat-probe.py` decodes the current rows, structs and CS2 getters. Full machine-readable inventory and reader traces are in `tools/settings-pass/combat/cache-settings-2721.json`, `combat-reader-bindings.json`, and `inventory.txt`. CS2526 identifies raw getters, CS2973 transforms their display, and CS9670 proves that combat mode varbit21685 compares **0=Full Manual, 1=Revolution**. 41598/41599 are struct IDs, not varbit IDs. Classic still uses27168.

Wiki sources, read through the public revision API and saved with revision IDs/timestamps in `wiki-regenerate-queue-2026-09-29.json`:

- [Regenerate](https://runescape.wiki/w/Regenerate), revision37076156 (21 June2026): healing, partial adrenaline, Stubborn perk, Persistent Rage and Infernal Puzzle Box exclusions.
- [Ability queueing](https://runescape.wiki/w/Ability_queueing): bar-only buffering, own/shared cooldown, channel buffering and cancelling by pressing the same queued ability again.

The cache tooltip—not an inferred global spell rule—defines32485 as selecting a spell when equipping a magic weapon. Struct19409/enum1663 explicitly define familiar modes0=Attack Same Target,1=Reactive (self-defence),2=Passive. `more-bindings.txt` preserves the exact tooltips and enum.

## Complete section inventory

Counts below include headings and client-only keybind entries; they are not claims that every listed row needs a server mutation.

| Native section | Rows | Result and boundary |
|---|---:|---|
| Combat Mode, category25 |15| Correct0/1 native mode publication; existing Classic selector retained. Full Manual Auto Attack now controls actual ordinary and scripted-boss fallback damage/adrenaline. Revolution range and all four independent kind toggles drive the real bar search. Equip-time automatic spell selection and all three familiar automatic combat modes are wired. |
| Action Bar, category26 |32| Existing saved numeric cooldown preference bridged; queue preference controls real buffer admission/cancellation. Automatic Regenerate now has real healing and adrenaline effects. Optional auto-setup confirmation uses the existing native dialogue surface and verifies the unchanged bar/channel before replacing it. Four additional HUD selections refuse nonzero with an explanation and row refresh. Native18-preset name controls and mobile-specific bars have no complete server-side multi-bar owner; see limits below. |
| Action Bar Binding, category27 |75| Existing18 binding rows, saved styles, bank-preset switch flag and first-match loading of10 existing named main-bar presets retained and reachable from native controls. Additional HUD destinations and preset11–18 refuse with explanations. Invalid/unknown legacy preference bytes remain opaque. |
| Targeting, category28 |11| Direct native target-info, reticule, scenery-movement and distance variables are handled by the shared settings catalog. Three keybind rows are client-owned. The shared compound helper publishes both native PvP target flags from the selected enum key; this does not add a PvP combat or target-cycling engine. |
| Combat XP, category29 |15| Melee/ranged/magic choices mutate authoritative engine selections and reject clearing the last skill. Magic selections now survive the full profile roundtrip. Necromancy can train Necromancy, Defence, or both; actual kill rewards split accordingly and Constitution remains paid once. Login republishes actual selections. Block-PvP-XP is a persisted native preference; PvP combat itself is not implemented by this pass. |
| Choose Option, category15 |6| Shared native settings publication/persistence drives player/NPC attack priorities and familiar/duel menu visibility. Duplicated normal/Classic rows alias their same native variables. These controls affect client menus. |
| Hitsplats, category16 |12| Shared native settings publication/persistence drives the ten cache-authored own/other damage-colour selectors. Two rows are headings. No replacement hitsplat renderer was introduced. |

## Behaviour and persistence

`Native950CombatGameplaySettings` bridges the shared struct-key preference store to existing bar and combat state. Melee/ranged remain authoritative in their historical saved combat byte; Magic choices are restored from the shared feature block. Existing preference tag42 and action-bar tag18 remain authoritative over duplicate generic values, so commands and native controls cannot diverge after login.

The action-bar format is now version3. Versions1 and2 remain readable. Version2 used one Enhanced bit for both enhanced and threshold abilities; migration sets both new bits, preserving the old preset's behaviour. Version3 stores thresholds independently and keeps an enhanced-only choice after relog. Existing10 named presets remain intact; no new preset or ability unlock is granted.

Full Manual's inverted Auto Attack raw value1 suppresses automatic basic attacks, including rune/ammunition/adrenaline side effects, in both ordinary and scripted boss branches. Manually accepted abilities still fire. Revolution and Classic keep their respective existing fallback rules.

Queue raw0 retains the pre-pass enabled default. Enabled native bar requests can wait through their own cooldown, global cooldown and an existing channel. Consumption rechecks target, gear, controller/liveness, resources and expiry. Pressing the same queued bar ability again cancels it. Turning queueing off clears a pending request without interrupting an already committed channel. Book clicks retain immediate admission rules. The pending request is still bounded and tied to one target and gear snapshot.

Automatic Regenerate begins after leaving combat stance, spends up to100 adrenaline units (10%) per tick and heals2% maximum life proportionately. The existing Stubborn farm perk raises this to3%/4%. Re-entering combat, full health, disabling the setting, an owned toolbelt Puzzle Box53443 or active Persistent Rage suppresses it. Ordinary adrenaline drain is skipped for a tick that Regenerate consumes, avoiding double payment. Existing native healing hitsplats/health bars publish the real healing.

Familiar automatic target selection reads enum1663. Passive prevents automatic attacks. Reactive only attacks the currently admitted creature when that creature is the familiar's own current aggressor. Explicit authenticated special-move commands remain available in all modes. This does not broaden familiar attack authority to arbitrary actors.

Automatic magic selection runs only after a successful equipment transaction, with the preference enabled and a magic weapon equipped. It uses the existing level/book/unlock-aware spell resolver and saves that actual autocast selection; it does not change spell damage or grant spells.

## Verification

Java8 isolated compile output: `tools/settings-pass/combat/classes`; compile log `compile.log`. Native probes run with Java25, cwd `Valthyron952`, classpath source `resources`, isolated classes, then `build/runtime-classpath.txt` and cache argument `../cache`. No listener, account file, deployment or restart is used.

- `Native950CombatGameplayAcceptance`: **passed63 checks,31 encrypted native inputs and172 real combat ticks**, log `native-core.log`. Includes ordinary and scripted-boss Auto Attack, a real summoned Steel Titan in all three modes plus explicit special moves, Regenerate boundaries/perks, XP rewards/profile replay, version2-to3 preset migration, native opcode124 dropdown routing, native1188 auto-setup confirmation/decline, real magic equip transactions, stale-input rejection and opaque-save preservation. The first native dropdown run exposed missing shared `Selection` dispatch; root fixed it and this final run proves the routed result.
- `Native950MeleeExpansionAcceptance`: passed4,780 checks,245 real combat ticks and1,433 native packets after queue semantic correction. The depleted Backhand-charge test now verifies a buffered cooldown request without payment.
- `Native950CombatToolsAcceptance`: passed40 checks, including actual equipment switching to the tenth preset, guarded row values, opaque preservation and profile roundtrip.
- `Native950SummoningSkills11P2Acceptance`: passed3,115 checks,46 encrypted inputs,897 decoded frames,30 world ticks and4 familiar animation masks against the final familiar-mode implementation.
- Negative control: compiling only the backed-up pre-settings `Native950MeleeCombat` ahead of the same current classes fails at “auto-attack off deals no basic damage or adrenaline”, with two unwanted60-engine-HP hits. Log `native-negative-control.log`. It is not a passing test masked by resetting a counter.

Final logs are also copied to `protocol-analysis/settings-pass-validation-2026-09-29/` under their acceptance class names; the intentionally failing control has the `-negative` suffix.

## Remaining limits

- Additional action bars require independent native interface mounts, slot state, drag/cast ownership and persistence. Current production has one14-slot interface1430 owner and10 named presets. Nonzero additional-bar selections and unsupported binding destinations now explicitly refuse, rather than displaying an active option with no working bar.
- Native18-preset naming/mobile layouts, incoming bar sharing, PvP and target cycling do not gain complete server implementations in this pass. Direct client display/menu preferences are persisted where the cache binding is established; unsupported composite/action rows remain unhandled by the generic catalog.
- Manual spell-casting selection is published to its native variable; this pass does not claim a verified new manual-target casting flow. The automatic spell feature above is independently tested at the real equipment transaction.
- Regenerate's automatic setting is implemented. Manual Constitution registration/heart-icon activation, and a verified Regenerate animation/sound chain, remain unimplemented. No animation or sound ID was guessed from the ability name or an icon parameter.
- Self/utility abilities still use their existing direct activation paths; the queue change does not claim a universal buffer for every defensive or targetless ability. Replacing a pending ability while keeping the old request is not added. Existing enabled queue and immediate auto-setup defaults are preserved for migration, despite retail's newer new-player queue default.
- Embedded-channel tests prove routing, state, damage/healing, ownership and packet encoding. They do not prove live-client visual rendering or audible playback.

## Changed production files

`Native950CombatGameplaySettings.java` (new), `Native950ActionBar.java`, `Native950CombatPreferences.java`, `Native950OffensiveAbilities.java`, `Native950MeleeCombat.java`, `Native950CombatExperience.java`, `Native950Abilities.java`, `Native950Magic.java`, `Native950FamiliarCombat.java`. Root owns the shared catalog/store/router/UI entry changes. New native acceptance: `Native950CombatGameplayAcceptance.java`; existing `Native950MeleeExpansionAcceptance.java` updates one queue assertion. Originals are preserved in `tools/settings-pass/combat/backups`.
