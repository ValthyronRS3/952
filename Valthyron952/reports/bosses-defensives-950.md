# Native 950 defensive counterplay

Eight cache-backed Defence abilities now run through the real Powers grid and action bar: Freedom, Provoke, Resonance, Reflect, Debilitate, Barricade, Immortality and Devotion. Ability rows, structures, animation enums, sequences and buff presentation bindings are pinned to the paired cache. Thresholds require 50% adrenaline and spend 15%; individual cooldowns, the global cooldown, level, unlock and shield checks run before payment. Provoke is off the global cooldown and adds no adrenaline when used during it.

Freedom clears native stun/bind and explicitly removable boss bleeds, with ten ticks of subsequent immunity. It preserves unremovable encounter locks. Resonance captures damage after prayer and before Defence reduction, consumes one eligible hit, supports shield-tier healing and explicit boss exceptions. Reflect and Debilitate use the actual attacking NPC; reflected damage preserves player kill credit without awarding combat XP. Barricade supports declared hard-typeless exceptions. Immortality intercepts actual lethal damage before life-saving items and restores 40% life with three ticks of immunity. Both successful revival paths notify participating encounters through `playerRevived`. Devotion supports matching protection prayers and extends on actual kills, once per tick, to its 32-tick cap. Changing/removing a physical shield ends its dependent effects; Bone Shield delegates rune checks to the existing native implementation.

The boss damage SPI now runs in production for encounter hits, ordinary NPC attacks and the preserved direct KBD route. Boss attack interaction declarations can opt out of particular defenses. Launch-time Resonance cancellation is separate from landing-time resolution: Demon Flash Mobs cancel a previously active effect, while an activation after launch still works.

NPC-to-NPC lethal damage preserves an existing player contribution ledger and canonical rewards; it invents no player contribution for a pure environment kill. Explicit scripted actor removal remains separate. Provoke's threat token is consumed once by scripted target rotations. Dynamic NPC body blocking applies at route planning and queued movement without mutating the underlying map collision; movement, hiding and detachment update the effective footprint by NPC identity.

## Verification

- `Build-Port.ps1 -Label defensive-finish -Changed`: all 309 changed main sources compiled.
- `Native950BossCombatTest`: 26 JUnit checks passed, including NPC-source contribution credit, pure environment kill exclusion, revival dispatch, dynamic blocking, one-use Provoke, lethal restoration and shared battle timers.
- `Native950DefensiveAcceptance`: 45 native checks passed with encrypted Powers and action-bar inputs, live KK actors, two players, shield replacement, cooldown/payment refusals, real marauder kill extensions and an actual delayed 32,000-LP Beetlejuice rescue using Provoke then Resonance.
- Existing `Native950AbilityBarAcceptance`: 18,353 checks passed, 99 encrypted inputs, 5,051 decoded encrypted frames. Its obsolete fixed Powers-row count was updated to the current 265-row cache, and its deliberately unimplemented-row probe moved away from newly implemented Freedom.
- Demon Flash Mob acceptance, maintained by the roster stream: 257 native checks passed, including real basic/offensive adrenaline gains inside/outside Terrifying range and Resonance cancellation before launch versus activation after launch.

## Reference and explicit limits

Current RuneScape Wiki pages were read for [Freedom](https://runescape.wiki/w/Freedom), [Provoke](https://runescape.wiki/w/Provoke), [Resonance](https://runescape.wiki/w/Resonance), [Reflect](https://runescape.wiki/w/Reflect), [Debilitate](https://runescape.wiki/w/Debilitate), [Barricade](https://runescape.wiki/w/Barricade), [Immortality](https://runescape.wiki/w/Immortality), [Devotion](https://runescape.wiki/w/Devotion), [Kalphite King](https://runescape.wiki/w/Kalphite_King/Strategies) and [Demon Flash Mobs](https://runescape.wiki/w/Demon_Flash_Mob).

Unimplemented equipment/perk extensions (Turtling, Bulwark, farm Malletops), other defensive abilities such as Preparation/Divert/Incite, and visual rendering in the real client are not claimed. Native buff records and duration scripts are verified on the wire and against cache scripts. Devotion requires its quest/unlock state; these changes do not implement the quest itself. Wiki does not give a general duration for PvM Provoke: target transfer is immediate, and encounter-requested automatic rotation consumes the token once; the six-second PvP duration is not imposed on bosses.

## Resumed all-prayer lock check (26 September 2026)

`Native950BossPlayer.lockPrayers(player,ticks)` is a separate timed gate for all prayers and curses. It closes active prayers, rejects ordinary and quick activation through `Native950CombatPrayer.encounterRefusal`, expires on the boss tick clock, and is removed by the existing player/world cleanup. Reapplying a shorter lock does not shorten a current lock. Existing `disablePrayers` retains its protection-only native prayer delay.

Fresh `out/combat-prayer-lock`: all 373 then-current changed sources compile; `Native950DefensiveAcceptance` passes 68 checks (nine additional all-prayer checks), and Nomad53 still passes after its clone bolt was changed to use the attacking actor's caller-supplied profile.
