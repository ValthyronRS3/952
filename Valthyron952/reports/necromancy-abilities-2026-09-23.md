# Necromancy abilities — revision 950

Implemented against the supplied cache and current RuneScape Wiki pages retrieved 23 September 2026. `Native950NecromancyAbilityExpansion` registers all 26 entries of enum 16973 (book 29), including four command replacements and both upgraded Spectral Scythe casts. `Native950Conjures` owns the four spirit NPCs. Existing attack admission, target ownership, collision, adrenaline, hitmarks, kill credits and saved-character infrastructure remain shared with the other combat styles.

## Cache contract

`resources/native950/necromancy-abilities-950.properties` pins the enum, all ability/command/recast structs, direct sequence definitions, spirit NPCs and consumed items. `reports/necromancy-abilities-cache-950.json` records the decoded struct parameters. Unlike the other style books, Necromancy's direct player sequences use struct param 2914 rather than an animation enum. Utility rows without such a sequence remain usable.

Powers page 4 and side panels 1219/1220/1221 use book 29. The shared `Native950AbilityUnlockBindings` pins the client programs and variables which decide whether the row is unlocked and whether to draw its conjure or command replacement. Necrosis and Residual Soul counts are published in varps 10986 and 11035. Conjure-active varps are literal booleans, not remaining durations; the client's replacement program compares them to 1. Scythe morph varps 11051/11054 select the second/third cast.

The native buff bar now publishes Necrosis, residual souls, all four conjure durations, Rage/Valour, Bone Shield tier, Living Death, Threads, Death Invocation, Darkness, Split Soul, Lord of Bones, Scythe recasts and Blood Siphon. Timers use the cache's own programs and only republish when the deadline changes. `tools/verify_950_buff_bar.py` independently derives the status structs, their exact timer readers/writers and stack variables, with **175 SHA-256 pins**. Living Death dynamically reads the ability struct 48324 from varp11059 for its sprite/description. Bone Shield varp11065 likewise takes 48326/48327, not a boolean or mode number. Resetting Necromancy clears only its own entries.

## Damage abilities

| Row | Ability | Implemented behaviour |
|---|---|---|
| 1 | Necromancy | 90–110% damage, 9% adrenaline; Living Death grants two Necrosis stacks |
| 2 | Touch of Death | 90–110%, four Necrosis, 24-tick recharge; additional adrenaline during Living Death |
| 3 | Finger of Death | 270–330%; costs 60% minus 10% per Necrosis stack, consuming at most six; Living Death multiplies damage by 1.5 |
| 5 | Soul Sap | 90–110%, one residual soul per target; 9-tick recharge |
| 6 | Soul Strike | Consumes one soul; 135–165% primary, 3-second stun/bind, 90–110% to up to nine nearby creatures |
| 7 | Volley of Souls | Requires at least two souls and consumes all; one 135–165% hit per soul |
| 10 | Bloat | 135–165% initial damage, ten periodic hits equal to one quarter of the initial roll; spreads four periodic hits to up to nine nearby creatures on death |
| 11 | Blood Siphon | Four 22–28% area pulses excluding the primary, healing 70%; final primary 117–143% plus healing scaled by accuracy; movement/stun/target changes cancel |
| 12 | Spectral Scythe | Facing-based first sweep, two optional larger-area recasts, 10/20/30% costs, per-target soul chances, missing-health multiplier on the final cast; cooldown begins on first cast |
| 13 | Death Skulls | 225–275% bouncing hits, 4 ordinary bounces or 6 with the Necromancy/hybrid igneous cape; harmless player bounces, six-tile range, Living Death cooldown |
| 14 | Living Death | 50-tick transformation, resets Touch/Skulls and changes their effects; 100% adrenaline |

The soul cap is three, or five while wearing a Soulbound lantern. Excess souls are trimmed when the lantern is removed. Residual souls expire after six seconds out of combat. Necrosis is capped at twelve and does not expire merely because combat ends.

Sources: [Necromancy ability](https://runescape.wiki/w/Necromancy_(ability)), [Touch of Death](https://runescape.wiki/w/Touch_of_Death), [Finger of Death](https://runescape.wiki/w/Finger_of_Death), [Soul Sap](https://runescape.wiki/w/Soul_Sap), [Soul Strike](https://runescape.wiki/w/Soul_Strike), [Volley of Souls](https://runescape.wiki/w/Volley_of_Souls), [Bloat](https://runescape.wiki/w/Bloat), [Blood Siphon](https://runescape.wiki/w/Blood_Siphon), [Spectral Scythe](https://runescape.wiki/w/Spectral_Scythe), [Death Skulls](https://runescape.wiki/w/Death_Skulls), [Living Death](https://runescape.wiki/w/Living_Death), [Necrosis](https://runescape.wiki/w/Necrosis), [Residual Soul](https://runescape.wiki/w/Residual_Soul).

## Conjuration

Rows 4/8/9/16 summon Skeleton Warrior, Putrid Zombie, Vengeful Ghost and Phantom Guardian. Row 15 summons the learned absent spirits that fit the player's level-based capacity, charging two ectoplasm per spirit atomically. Individual summons consume one. Summoning needs a siphon and conduit. Commands can continue after removing the main hand; removing the conduit dismisses spirits unless replaced with a spectral spirit shield or dragonfire shroud carrying Underworld Connection.

The spirits snapshot Necromancy ability damage at summon time. Their active duration follows the five-tick materialisation period. Spirit Pact adds 10/20/30 ticks, and four/five First Necromancer pieces extend the duration. First Necromancer damage and the Conjurer's raising amulet apply to basic spirit attacks.

- Skeleton attacks at a five-tick cadence, gains Rage up to 25, and its command issues ten faster attacks with a separate cooldown. Invoke Lord of Bones adds Shattered Armour, reducing armour by 0.2% per stack up to 200.
- Zombie attacks every six ticks and emits 8–12% poison every three ticks after its initial delay. Command freezes it in place and explodes four ticks later. Poison susceptibility comes from 6,637 cache-pinned NPC records imported from the Wiki, with 4,591 positively identified susceptible definitions; unknown definitions are not assumed susceptible.
- Ghost attacks every seven ticks, heals the owner, and its command enables Haunted. Haunted adds 10% to a hit capped at 20% of the summon's snapshotted ability damage, using the shared combat clock so multiple players do not disagree about expiry.
- Phantom absorbs 5% of ordinary incoming damage up to 10% of ability damage, stores up to 25 Valour, and spends Valour on its area command.

Sources: [Conjuration](https://runescape.wiki/w/Conjuration), [Skeleton Warrior](https://runescape.wiki/w/Conjure_Skeleton_Warrior), [Skeleton command](https://runescape.wiki/w/Command_Skeleton_Warrior), [Zombie](https://runescape.wiki/w/Conjure_Putrid_Zombie), [Zombie timings](https://runescape.wiki/w/Putrid_Zombie/Hit_timings), [Ghost](https://runescape.wiki/w/Conjure_Vengeful_Ghost), [Phantom](https://runescape.wiki/w/Conjure_Phantom_Guardian), [Wiki database API](https://runescape.wiki/w/Help:Editing/Bucket).

## Incantations and progress

Rows 101–110 implement Um/Ungael teleports, Life Transfer, both Bone Shields, Threads of Fate, Invoke Death, Darkness, Split Soul and Invoke Lord of Bones. Runes are consumed through the inventory exchange layer. Life Transfer refuses lethal self-cost and extends all active spirits. Darkness stacks duration up to one hour and gives 20% ordinary-attack evasion. Threads repeats single-target attacks against up to four nearby targets, including the full Volley sequence. Invoke Death marks the next ability's affected creatures; execution requires both the 20% and 30,000-life-point boundaries. Split Soul converts Soul Split healing to capped damage with a recursion guard.

Bone Shield's selected mode survives logout via the bounded optional ability-progress record; activating it and subsequent qualifying uses have their rune/XP cost, deactivating costs nothing. Its tier uses the Necromancy percentage and Zemouregal's nexus bonus. The shield-tier/payment API is available to the shared defensive-ability implementation. **That consumption hook currently has no shield-ability callers:** this pass covers the four offensive style books and only the previously implemented Anticipation defensive ability. Bone Shield toggles, initial payment, persistence and displayed tier are implemented, but shield-dependent defensive abilities still require their own implementation to consume its qualifying-use runes.

Combat Necromancy XP earns the exact cumulative talent-point curve. The Well of Souls offers twenty-one permanent talents with skill, souls, prior-tier and direct prerequisite checks. Ritual XP does not earn talent points. Lord of Bones uses the shared codex unlock record. Learning a talent refreshes the native client unlock flags.

Um lands at the ritual site (1038,1760,1), distinct from its lodestone. Ungael uses the ritual-site map location (5796,6436,2), checked against actual cache collision; the Wiki teleport page itself does not publish an exact arrival tile. Both were checked in the cache acceptance, without modifying cache files.

Sources: [Talents](https://runescape.wiki/w/Talents), [Um teleport](https://runescape.wiki/w/City_of_Um_Teleport), [Ungael ritual site](https://runescape.wiki/w/Ungael_ritual_site), [Life Transfer](https://runescape.wiki/w/Life_Transfer), [Lesser Bone Shield](https://runescape.wiki/w/Lesser_Bone_Shield), [Greater Bone Shield](https://runescape.wiki/w/Greater_Bone_Shield), [Threads](https://runescape.wiki/w/Threads_of_Fate), [Invoke Death](https://runescape.wiki/w/Invoke_Death), [Darkness](https://runescape.wiki/w/Darkness), [Split Soul](https://runescape.wiki/w/Split_Soul), [Lord of Bones](https://runescape.wiki/w/Invoke_Lord_of_Bones).

## Validation and scope

`Native950NecromancyAbilityAcceptance <cache>` passed **155 checks** on the actual cache, activating every registered row from an encrypted action-bar input. It checks primary damage/resource admission, all four summons and commands, ectoplasm/rune payments, the zombie's delayed disappearance, imported poison facts and both teleport collision tiles. It also mounts and checks the native status bar, transformation metadata, shield tier source, all spirit timers, preservation of another style's buff during a Necromancy reset, and correct non-stacking Bloat reapplication on Threads-of-Fate secondary targets. Its fixture is disposable and opens no network listeners or player save files. Eight additional JUnit cases cover stack costs, execution thresholds, Phantom caps, talent XP, Scythe scaling, Living Death and persistent Bone Shield, alongside the existing Necromancy skill tests.

This verifies server behaviour, not live rendering. Native graphical talent-tree layout, per-spirit attack/projectile cosmetic sequences and the native duration icons have not been visually verified. The existing Well menu exposes talent progression. Unimplemented Necromancy quests are not fabricated as completed by learning talents. The NPC combat system has no player-versus-player ability path. The poison table deliberately has no guess for missing Wiki records. Rune pouches/nexus rune storage and every possible Invention/perk, boss-phase or equipment special-attack interaction are outside this ability-book pass. Ungael's exact official teleport offset still needs a live reference; its chosen ritual-site landing is sourced and collision-safe. These limits do not disable any of the 26 book rows.
