# Round 3, stream `abilities3` - audit of #9 Combat abilities and adrenaline (21 September 2026)

Worktree `temp/top50/wt/abilities3`, branch `r3/abilities3`, baseline **6761b31**.
Specification: section 11 ("Remaining high-priority work") of `reports/r2-abilities2-2026-09-21.md`
plus the round-3 prompt. Necromancy stays out of scope. This file is the pre-implementation audit:
what the previous round left, what the cache actually supports, and what is out of reach.

## 0. Starting state

`git status --porcelain` was empty and `git log --oneline 6761b31..HEAD` was empty at the start, so
there was no interrupted draft to judge. Sixteen ability rows are registered, the style dimension is
in `Native950AbilityLoadout`, the action bar is routed on feature tag 18 at payload version 2, and
the slot cooldown overlay is driven with script 9524.

## 1. The buff bar - found, and it is a binding problem, not a refusal

The previous round wrote "no buff-bar interface is bound ... because no component or script for them
was derived". Both halves are derivable from this cache and were derived here.

**The slot.** Enum **7716** is the root-slot table every bound HUD in `ui-bindings-950.json` comes
from. Key **1009** -> struct **21313**, whose param 3493 is the string **"Buff Bar"**, param 3503 =
96797287 = **1477:615** (wrapper), 3504 = 96797288 (legacy), 3505 = 96797289 = **1477:617** (attach).
Key **1038** -> struct **35747**, param 3493 = **"Debuff Bar"**, 3503 = 96797283 = 1477:611,
3505 = 96797285 = **1477:613**. The two wrappers declare their own keys: `1477:615` carries
`onLoad [8409, 1009]` and `1477:611` carries `onLoad [8409, 1038]`, the same self-declaration the
grave-timer derivation used. (The same scan also finds key **1053 "Channel Bar"** at 1477:568 with
`onLoad [8409, 1053]`, and key **1049 "Combat Mode Icon"** at 1477:576.)

**The interfaces.** Client script **11428** is the client's own buff-bar self-test: it prints
"Testing buff bar" for component hash 18612242 and "Testing debuff bar" for 19070977, i.e.
**284:18** and **291:1**. Interface **284** is the buff bar (69 components: a hidden logic container
284:1 whose children carry the client's automatic stat/varp buffs, the head 284:18, and 50 slot
components 19..68 of 29x29 each) and **291** is the debuff bar (52 components, head 291:1, 50 slots
2..51). Each slot carries `onLoad [11422, prev, self, next]` and the head `onLoad [11421, -1, first,
<self>]`: the client keeps a doubly linked free list and active list in the component-scoped
variables 8100..8108. Setting 6731 hides or shows exactly 1477:611/613/615/617 with the messages
"Buff timers will no longer be displayed." / "Buff timers will now be displayed.", which confirms the
four components are the two bars.

**What a bar entry is.** A bar entry is a **struct**, not a component. `10624(struct, active)`
switches one on or off; it resolves `param 2961` through 9101 and then calls **10625** (add) or
**15426** (remove). 10625 -> 11293 -> 11095 reads **param 8109** (0 = buff bar, 1 = debuff bar) and
11294 turns that into the head component hash, then 15425/15428 walk the active list and 10626
allocates a free slot. Nothing in that path needs an active component supplied by the caller, so it
is reachable from the server as an ordinary RUNCLIENTSCRIPT.

The struct params the bar reads (10884 sprite, 10885 name, 10886 text, 10887 arc):

| Param | Meaning | Evidence |
| --- | --- | --- |
| 2794 | the name shown | 10885 -> 17676 |
| 2802 / 4677 | sprite / item icon | 10884 |
| 8109 | 0 buff bar, 1 debuff bar | 11095, 11294 |
| 8114 | category, 8115 priority | 11296 sorts by `8115 + enum 13485[8114]` |
| 8112 | has a countdown | 10884, 10886 and 10887 all gate on it |
| 8110 / 8111 | has a stack count / show it as a percentage | 10886 -> 11077 |
| 8113 | custom text instead of a timer | 10886 -> 11086 |
| 8116..8119 | charge, alternate sprite and alternate name flags | 10884, 10886 |

**The countdown.** `11073(struct)` is a 474-key switch (450 distinct branches) returning the buff's own *client* variable,
and the client computes `remaining = thatVariable - clock()` (10884/10886/10887/11318), so the
variable holds an absolute client timestamp in 20 ms units - 30 per game tick. The server cannot
know the client's clock, and does not have to: script **4252(struct, ticks)** is
`clock() + ticks * 30` written into exactly that variable, for 419 buff structs. That is the
server-side timer API, derived, not guessed. Anticipation is not one of 4252's keys: its bar
variable 3736 is written by **9379(14710, start, end)** as `varc2141 + (end-start)*30`, where varc
2141 is set to `clock()` by **6570(14710, ..., 1, 0)**. Both routes are ordinary RUNCLIENTSCRIPTs.

**The stack count.** `11077(struct)` is the stack switch, and for **52791 "Bloodlust"** it reads
**player varp 12655** (domain 0) - an ordinary server varp write. Bloodlust therefore has a real
cache identity and a real client surface, which the previous round did not know.

**Status structs.** Several abilities have a separate *status* struct that is the bar entry, exactly
as the wiki infoboxes' `buff=` field says: **52793 "Berserk"** (8109=0, 8112=1, timer variable 8387,
a 4252 key), **52792 "Dismember"** (the empowered-recast status), **52791 "Bloodlust"** (8110=1
stacks, no timer). Other abilities are their own bar entry: Anticipation 14710, Flurry 14684,
Assault 14704, Pulverise 14709 (8109=1, i.e. the *target's* debuff bar).
(Fury 14701 was listed here as a bar entry in the first draft of this audit; the adversarial
verification refuted that - struct 14701 carries no 8109, 8112, 8114 or 8115 at all.)

**Consequence for bleeds and burns.** Dismember (44244) and Combust (14729) carry **8109 = 1**: they
are entries on the *victim's* debuff bar. A bleed or burn this server applies to an NPC therefore has
no entry on the player's own bar, and inventing one would misrepresent the cache. That is a
correction to the prompt's assumption, with the evidence in this table.

## 2. Channelled abilities - the contract exists in the cache

| Row | Struct | 2801 | 8884 | 8885 | 3740 | Wiki |
| --- | --- | --- | --- | --- | --- | --- |
| melee 4 Flurry | 14684 | 1 | 1 | 7 | 8 | "Attack 8 times over 8 ticks", 60-70% per hit, up to 8 enemies within 1 tile, stun+bind 6 ticks |
| melee 11 Assault | 14704 | 1 | 2 | 3 | 8 | "Attack 4 times over 7 ticks", 130-150% per hit, hits at ticks 1, 3, 5, 7 |

`8884` is the tick interval and `8885` the number of hits **after** the first: Flurry 1+7 = 8 hits
one tick apart, Assault 1+3 = 4 hits two ticks apart, which reproduces the wiki's own hit-timing
table for Assault (0 cast, hits at 1/3/5/7) exactly. `3740` is the channel duration in ticks. This is
a derivation, not a guess, and it is what makes channel state buildable.

`9090` is the PvP damage scale, not a channel field: Assault carries `9090 = 75` and its wiki page
says "Damage is 75% effective in PvP". No PvP in this tree, so it is recorded and unused.

## 3. Self buffs and charge-ups

| Row | Struct | 8170 | Duration | Effect |
| --- | --- | --- | --- | --- |
| melee 13 Berserk | 14707 | 3 self | 3740 = 33 ticks (wiki 33) | melee damage x1.75, damage taken x1.25, +4 Bloodlust, max Bloodlust +4, basic abilities bank 2x Bloodlust, Overpower cooldown -> 15 ticks |
| melee 6 Meteor Strike | 14688 | 4 area | 3740 = 50 | 220-250% to the target and up to 8 within 1 tile, then an adrenaline-over-time buff |
| melee 14 Pulverise | 14709 | 1 single | 3740 = 50 | 300-340%, applies "Pulverised" (8109 = 1, the target's bar), 50% adrenaline on a killing blow |

Berserk is the one whose whole effect the engine can already express: a damage multiplier on the
outgoing ability hit, a multiplier on `Native950Abilities.incoming`, and the Bloodlust counter that
`Native950OffensiveAbilities` already keeps.

## 4. Movement abilities - the previous round's refusal was wrong

"The engine has `isNative950ForceMovementActive` but no verified client force-movement frame for an
ability" is not right. `game/com/rs/game/player/client/Native950ForceMovement.java` is a **verified**
frame with its own protocol evidence file (`protocol-analysis/player-force-movement-950.md`): it
converts a legacy `ForceMovement` into one immutable native plan of 20 ms cycles, validates every
relative field, and is already used by the agility courses. What is actually missing is different and
is stated in the implementation report: Dive (**struct 47129** in this cache, not the 14680-family id
the previous round assumed) and Bladed Dive (**1488**) carry **no `2915` animation enum at all**, and
both are aimed at a **tile the player clicks**, for which this tree has no verified ability-target
input. Barge's charge needs no new input, because its destination is the creature already engaged.

## 5. The Combat Settings sub-interface

Op 6 of 1430:256 is "Combat Settings". The window behind it is interface **1945**: it carries
"Main Action Bar:" (1945:212) and **"Revolution Action Bar:"** (1945:17) with a *Select* dropdown
(1945:18/176, `onLoad [11804, ...]`) and fourteen Use slots, and 1945:20 listens on varp 10160 - the
bar-number varp. Interface **1946** is the same thing for mobile (HUD slot 1044 "Mobile Revo Bar",
struct 38981). There is **no** basic/threshold/ultimate filter anywhere in the cache: a
case-insensitive scan of every interface for "Thresholds", "Ultimates" and "Revolution+" returns
nothing. So retail's Revolution setting is "**which action bar number** Revolution reads", not
"how many slots and which kinds", and this server's slot-count-plus-kind-filter is a server-side
approximation with no client control - which is what the previous round already said, but for the
wrong reason.

## 6. Ordinary auto-attacks and adrenaline

Re-derived independently this round. Enum 10147 row 100 is struct **49531** with the full param map
`{2793:100, 2794:'Basic<nbsp>Attack', 2799:0, 8120:35555, 8170:1, 5542:9}` and the ranged twin 52795
is `{2793:100, 2794, 2806:3, 2802:23726, 8120:35567, 2799:0, 5542:6, 8170:1}`. There is no 2796
cooldown, no 2798/2800 adrenaline, no 2807 level and no 2915 animation enum; `2799 = 0` is not even
one of the four kinds (1 basic, 2 enhanced, 4 ultimate, 7 utility). Two further sources were checked
this round and are also empty: **49531 and 52795 are not keys of the buff-duration switch 4252, of
the ability-timer switch 6570, or of the bar-timer switch 11073**, so no client script anywhere
associates a number with them. The refusal stands, for a third independent reason.

## 7. Plan, in priority order

1. Bind the buff and debuff bars (`Native950BuffBar`), pinned and re-derived at startup.
2. Channel state in the contract; register Flurry and Assault.
3. Register Berserk as a self buff on that hook; publish Bloodlust stacks to varp 12655.
4. Report the movement and Combat Settings derivations with what is still missing.
5. Restate the Basic Attack refusal with the new evidence.

Nothing here needs a new save feature tag: every buff, stack and channel is session state.
