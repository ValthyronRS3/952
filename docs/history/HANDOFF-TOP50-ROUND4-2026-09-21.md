# TOP50 round 4 - the five defects the user hit in live play

21 September 2026. Working project only: `<project>`. `950OpenSource` still
needs its own refresh. Entry #49 remains DO NOT ATTEMPT.

**Every stream this round fixes something a real player hit on the deployed build, in an area whose
acceptance programs were all passing.** That is the lesson of the round: five features were proven
correct at packet and state level and were broken in the game. The user's session log
(`temp/top50/live-session-2026-09-21.log`) was worth more than the test suite, and it is committed as
evidence.

Baseline `5700e96`. Five streams, each implemented then adversarially verified with an extra duty:
judge whether the reported symptom will actually be gone, and rewrite the live test steps if
following them would not distinguish fixed from broken. Several verifiers did rewrite them.

## 1. The action bar: the drag could never begin

**Reported:** "there is no way to drag abilities to the action bar. the abilities do not appear in
the mini windows."

The session log settles it: **no drag packet ever arrived**, and no action-bar slot activation either.
The only action-bar input in the whole session was the quick-prayer button.

**Cause.** The Powers ability rows are **dynamic children** - interfaces 1449, 1450, 1456, 1459 and
1880 author twelve mask-free components each - so their entire event mask comes from the server's
`IF_SETEVENTS`. The server was sending mask `2`: option 1 and nothing else. **With no drag bit set,
the client cannot start a drag at all**, which is exactly why nothing reached the server. This is the
same shape as the prayer-row defect in live test 2, where a missing mask meant no click event existed.

All five surfaces now send `0x200002` - option 1 plus bit 21 - per registered row. Bit 21 as the drag
bit is derived rather than disassembled, and the corroboration is this engine's own code: `Bank.java`
and `Inventory.java` arm draggable slots with exactly `1 << 21`. The fourteen action-bar slots' own
authored masks are restated on the wire at bootstrap so the contract is provable.

**Adrenaline** was two separate questions, as suspected. Auto-attacks generating none is the known,
three-times-refused item: the cache row for the 2026 Basic Attack ability carries no gain and no
number was invented. Whether the meter is bound is the part that was in scope.

## 2. Death: a deadlock meant every death was the first death, for ever

**Reported:** "death's office does not happen. you just return to lumbridge. there is also no
gravestone placed on death."

Two findings, and the second is the real one.

The character's save was created eleven days before that death, so **the 72-hour free-death window was
not active**. It carries no feature tag 2 at all, meaning the death warning was never acknowledged.
And `acknowledge()` has exactly one caller - Death's own conversation - reachable only through Death's
office, which only opened when the escrow held rows, which the unacknowledged-warning gate itself
prevented. **A closed loop: the first-death gate could never be cleared, so every death was the first
death, keeping everything, for ever.**

The verifier also found the death the implementer had missed, at line 981 of the capture: a dark
wizard's hit taking the character to zero, followed by a Lumbridge respawn.

Fixed with a single policy point every lethal path reaches, whatever the damage source, rather than
the previous single call site inside the creature-melee loop.

## 3. Creature attack animations: the source was in the cache

**Reported:** dark wizards attack "without an animation".

The authored rows have carried `-1` since they were written, deliberately, because the wiki does not
publish animation ids and this project refuses guessed sequences. The cache does publish them, one
indirection away: the **ParamType table types NPC parameter 2816 as a struct**, and struct parameters
2914 and 2917 as animations - and those are the same attack and block sequences this server **already
reads for player weapons**. An NPC's 2816 names the same weapon-family structs as the melee weapon
table: dagger, sword, battleaxe, halberd, maul, whip, staff, bow, crossbow.

432 attackable definitions carry the chain; 46 of them are placed. Sixteen wiki-corroborated rows
ship, including the Falador guards.

## 4. Projectiles: the shipped creatures had no placements

**Reported:** ranged creatures attack with nothing visible.

Measured rather than assumed: of the 135 placed creature ids the catalogue gives a ranged or magic
profile - 1,366 placements across all the tables - **exactly one id with seven placements had a
projectile**, underground on the Chaos Dwarf Battlefield. Karil, one of the two cannoneers and all
three Skeletal archers have **zero placements**. The user could not have met one.

The row schema now lets a caster's projectile come from a **named spell struct** rather than only a
named item, carrying that spell's impact graphic too. Nine new ids ship, notably the four elemental
wizards northwest of Port Sarim, which are low level, free to play and easy to reach.

## 5. Dropped UI writes

Every `Dropped ` line in the session log is a write the allow-list refused because its id is unbound -
by design, but each is something the player was meant to see. Interface 1448 is now bound, its
identity proved from the cache's own authored name rather than inferred: enum 7716 key 1001 names
struct 21301 whose parameter reads literally "Management Windows", matching the navigation constants
exactly. A round-1 claim was corrected on the way: there are five window columns, not four.

## Verification

**Gradle gate: 232 suites, 2,311 tests, 0 failures, 0 errors, 2 pre-existing skips.**

The five streams' acceptances pass, but **this round explicitly does not treat that as proof**, since
all five passed while the features were broken. Each report states what the client must send or draw
for the fix to be true, and ends with live test steps written to distinguish fixed from broken in one
attempt. Two sets of steps were rewritten by verifiers because the originals would have misled: the
action bar's put the drag first, which would have blocked every later step if the drag still failed,
and the animation stream's offered bow and crossbow guards as ranged examples when they close to one
tile like everything else.

## What the next live test should settle

1. **Action bar:** right-click the gear at the end of the bar and choose Auto-setup first, because it
   does not depend on the drag. Then try dragging an ability from the Powers book. The drag should now
   actually begin.
2. **Death:** die to a creature on the character that reported it. Expect a console line naming the
   outcome, and Death's office rather than a silent Lumbridge respawn.
3. **Animations:** attack a Falador guard. Each of the four kinds should swing differently from an
   adjacent tile, where before they stood rigid.
4. **Projectiles:** fight the four elemental wizards northwest of Port Sarim, around 3001,3267. Attack
   one, then step back so it is several tiles away, and watch for something travelling.

## Still not done

Death's office is this project's first dynamic-region consumer and **no instanced region has ever been
seen rendered by the real client**. That is the single largest unknown in this round.
