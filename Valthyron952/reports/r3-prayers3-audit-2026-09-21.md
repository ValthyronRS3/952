# TOP50 #5 Prayers - round 3 audit (2026-09-21, stream `prayers3`)

Worktree `temp/top50/wt/prayers3`, branch `r3/prayers3`, baseline **`6761b31`**. Specification: the
remaining-work section of `reports/r2-prayers2-2026-09-21.md`, plus the head-icon derivation
`reports/r2-prayers2-head-icon-derivation.md`. Quest content is out of scope this round.

## 0. Starting state

`git -C <worktree> status --porcelain` was empty and `git log --oneline 6761b31..HEAD` showed no
commits: no colleague draft to inherit. A full `t5_compile prayers3` exits 0 on the baseline and
every prayer program named in the prompt passes before any change:

```
Native950PrayerBookAcceptance    PASS 52 checks, 1656 frames
Native950CursePrayerAcceptance   PASS 17 checks, 88 combat ticks, 982 frames
Native950PrayerIconAcceptance    PASS 15 checks, 552 frames, 8 decoded head-icon blocks
Native950PrayerCodexAcceptance   PASS 14 checks, 19 encrypted inputs
```

## 1. The prompt's five items against the tree as it stands

| # | Prompt item | Finding |
|---|---|---|
| 1 | Codex prayers stay locked, add the unlock route "if the cache publishes one" | **Already delivered in round 2** and merged into this baseline. `Native950PrayerCodex` + the two-line item-option hook in `Native950Interactions` unlock Malevolence, Desolation and Affliction from the praesul codex, Divine Rage and Eclipsed Soul from their own codices, atomically, persisted in feature tag 17's codex byte, and proved by `Native950PrayerCodexAcceptance`. The item's premise is stale. One stated gap remains: **activating** an unlocked codex prayer from the prayer window is driven by no test (only the locked refusal and the unlock are). |
| 2 | The preset name drop-down has no verified 950 packet | Round 2's **refutation rests on a false premise** and has to be redone - see section 2. |
| 3 | Prayers that activate but claim no effect | The two host systems the prompt names do **not** make their prayers reachable, and the wiki says why (section 3). But a *third* sibling system does: the abilities round added a real critical-strike model, which makes **Eclipsed Soul** implementable, and the wiki **does** publish Fortitude's magnitudes, contradicting round 2 (section 4). |
| 4 | Overhead icons under the new world | **Two real defects**, both introduced by the 910->950 port of the per-viewer suppression, both biting exactly at scale (section 5). |
| 5 | Anything else that has become reachable | Eclipsed Soul and Fortitude, as above. |

## 2. (b) The drop-down refutation is built on a false premise

Round 2 concluded: "In this cache NONE of 1477:891..902 carries an op, and neither does 1477:822, so
a pick cannot produce an IF_BUTTON on any of them."

That inference does not hold, because **the drop-down's rows are not static components**. Decoding
client script 10435 (4,236 bytes, index 12, sha256 `1f10e812...d02233`) with
`tools/prayer/decode_prayer_scripts.py` shows it creating its rows with `cc_create` (947 opcode
`0x691`) under a container and then giving each one an op at runtime with `cc_setop`
(`0x83c`):

```
035e iload 12          ; the row container
0511 push (0, 5)       ; component type
035e iload 12
07b2  0                ; child count
0691  1                ; cc_create(container, type, index)
...
0511 push (0, 1)
0511 push (2, 'Select')
083c  1                ; cc_setop(op 1, "Select")  <-- set at RUNTIME, not in the cache
0511 push (0, 13126)
035e iload 11
0883  0
0511 push (2, 'ii')
006a  1                ; cc_setonop(client script 13126, ...)
```

A component's absence of a *static* op therefore proves nothing about the ops it carries while the
drop-down is open. The round-2 conclusion may still be right, but not for the reason given, so it
is re-derived from the client binary in the implementation report.

What the script does fix, and round 2 did not record:

- 10435 chooses one of **three** root sets by a layout switch, and stores eight component hashes:
  `1477:891,896,897,895,893,892,902,894` / `906:159,164,165,163,161,160,166,162` /
  `744:361,366,367,365,363,362,368,364` (the literals 96797563.., 59375775.., 48759145..).
- The row **labels** are type-4 children of the second hash (`1477:896`); the **clickable overlays**
  that carry "Select" (and "Expand/Collapse" for a category head, and a status graphic) are type-5
  children of the third (`1477:897`).
- The field the player clicks to open the list is the drop-down container itself (3376 gives
  `iload 1` op 1 "View options" with `if_setop` `0x113`/`0x83c` and hooks 10434 -> 10435).

## 3. (c) The three prayers the prompt asks for are refused by the wiki, not by this engine

The prompt's premise is that the potions round's persisted run-energy timer and the abilities
round's adrenaline bar make Leech Run Energy and the two adrenaline curses expressible. The RS3
wiki refuses all three for PvM outright, in its own words:

- **Leech Run Energy**: "This prayer does not work against NPCs and therefore only works in PvP
  situations to prevent a player from running." (Its infobox `effect` field still says "Steals an
  enemy's Run Energy and restores it to the player. (10% every couple hits)"; the prose is the
  qualified statement and both are recorded.)
- **Sap Adrenaline**: "This curse does not work on monsters, as they have no adrenaline to drain."
- **Leech Adrenaline**: "it does not work on monsters (even ones that *can* use abilities, such as
  Cadarn rangers)".

So the host systems exist and the prayers still have no PvM effect. #30 PvP is not implemented, so
all three stay refused, restated with these citations. Nothing is invented for them.

**Chronicle Attraction** is already implemented (round 2, `Native950PrayerForms` ->
`Native950Divination.spawnChronicle`).

**Light Form** and **Dark Form** double the chance of a *spell's* special effect. Dark Form's
Zaros-aligned spells (Shadow, Smoke, Ice, Blood) and Light Form's Seren auroras (Opal, Sapphire,
Emerald, Ruby) have no effect model anywhere in this tree (`grep -ril "aurora\|blood barrage\|smoke
rush"` over `game/` finds nothing), so the listed effect is not expressible. Light Form's *second*
half - "Using Light Form with Crystallise gives 40% more experience instead of the usual 20% ...
Crystal Mask adds 30% instead of 15% ... Prism of Dowsing and Rapid Growth save one of each
requisite rune per cast" - is not expressible either: Crystallise exists in this tree only as a
buff-timer name and a quest dialogue line, and Crystal Mask, Prism of Dowsing and Rapid Growth do
not exist at all. Both stay refused with that stated.

## 4. (b) Two prayers that HAVE become reachable

- **Eclipsed Soul** (normal 26, struct 50228). Round 2 refused it because "the native combat layer
  has no critical-strike concept". It has one now: `Native950OffensiveAbilities` (abilities round)
  computes `double critChance = s.furyCrit && s.furyStyle == a.style() ? 0.35 : 0.10;` and applies
  `criticalMultiplier(strength)` inside `hit(...)`. The wiki's numbers are exact and complete:
  "+4% critical strike chance" and "heals the player for 1% of their max life points every 0.6
  seconds for six seconds ... any time they critically strike", not stacking, refreshable, surviving
  the prayer being switched off, and with no hitsplat at or above full life points.
- **Fortitude** (curse 31). Round 2 refused it as having "no published magnitudes". That is
  **refuted**: its infobox and prose give +15% Defence, +10 life points per Constitution level
  (capped at 1,000), +3% damage reduction, +10% accuracy on Debilitate and Bash, doubled base
  regeneration and regeneration in combat. Only some of those have a sink in this tree; what is
  implemented and what is not is stated in the implementation report rather than glossed.

## 5. (a) Two defects in the overhead-icon path, both only visible at scale

`Native950PlayerInfo` ported 910 `LocalPlayerUpdate`'s per-viewer suppression. Two parts of that
port dropped a condition the original has, and both are invisible on the quiet fixture round 2
proved the icon path on.

**D1 - the icon block ignores the render-data budget.** 910:

```java
public boolean needIconsUpdate(int index, byte[] hash) {
    if (totalRenderDataSentLength > ((ProtocolSet.PROTOCOL_LIMIT - 500) / 2) || hash == null)
        return false;
    ...
}
```

950 (`Native950PlayerInfo.needsIconsUpdate`) has no budget term at all, while its appearance twin
`needsAppearanceUpdate(view, actor, blocks.size())` does (`APPEARANCE_BUDGET = (15000-500)/2`). In a
region crowded enough to spend the budget on bodies, the icon blocks keep piling on unbounded; the
frame body is hard-capped at `MAX_BODY` 65535 and `frame()` **throws** `IllegalStateException` past
it rather than deferring.

**D2 - an icon-only change starves behind an idle neighbour.** 910's local skip-run lookahead breaks
on `needIconsUpdate`:

```java
if (needsRemove(p2) || p2.hasTeleported() || p2.getNextWalkDirection() != -1
        || (p2.needMasksUpdate() || needAppearenceUpdate(...) || needIconsUpdate(...)))
    break;
```

950's `processLocal` lookahead checks removal, occupant change, movement, `hasMasks()` and
`needsAppearanceUpdate` - **but not icons**. Toggling a prayer changes only `Actor.headIcons`
(`Native950EntityFrames.actor` sets `headIcons` from `Native950PrayerIcons.of`, and leaves
`appearance` and `masks` alone), so a standing player who turns on Protect from Melee is swallowed
into the skip run of whichever local slot precedes them, and because `appendBlock` is never reached
the per-viewer cache is never updated, so the same thing happens on the next tick, and the next.
The icon is never sent for as long as the preceding slot stays idle.

Everything else in the path was re-read and is correct: `HeadIcons.equals` is value-based (so an
unchanged set is not re-sent every tick), `Native950PrayerIcons.of` is called once per character per
tick in the shared snapshot rather than per viewer, and `view.iconStates[index]` is cleared at all
five sites `appearanceHashes` is (`forget`, `reset`, the out path and both removal paths), so a
reused player index cannot inherit the previous occupant's icons.

## 6. Plan, in priority order

1. D1 and D2, with a regression that fails before the fix, and a dense-region acceptance scenario.
2. Eclipsed Soul: +4% critical chance and the six-second 1%-per-tick heal.
3. The drop-down: re-derive from the client binary what actually gates the pick packet, and state
   exactly what is missing.
4. Fortitude, as far as the tree has sinks for it; Light Form, Dark Form, Leech Run Energy, Sap and
   Leech Adrenaline restated with their citations.
5. The missing test for activating an unlocked codex prayer.

Out of reach and not attempted: Ruination's unlock (Selene in the City of Um is NPC content), PvP
variants (#30), live client rendering.
