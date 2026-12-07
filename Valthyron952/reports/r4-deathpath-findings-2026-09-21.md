# deathpath round 4 - cause, established before any fix (21 September 2026)

User report (live play, deployed build):
> "death's office does not happen. you just return to lumbridge. there is also no gravestone placed on death."

## Correction to the brief's starting evidence

The brief says the capture "contains no player-death line at all - only creature deaths
(`Melee death npc=...`)", and reads that as evidence the native hook did not run.

**That inference is unsound: `Native950MeleeCombat.playerDied` prints nothing.**
`npcDied` ends with a `System.out.println("[Valthyron952] Melee death npc=...")`; `playerDied`
(game/com/rs/game/player/client/Native950MeleeCombat.java:770-787) has no print at all, and
neither does `Player.sendDeath`'s native branch. A player death is invisible in the log on
*every* path, so the log's silence distinguishes nothing.

> **VERIFY CORRECTION (21 September 2026).** The paragraph that stood here claimed the capture
> "shows the player at `hp=199` on every logged hit and never at 0 ... so no player death happened
> inside this capture". **That is wrong, and it threw away the best evidence in the file.** It read
> only the last engagement (`live-session-2026-09-21.log:1413-1419`). The reported death IS in the
> capture, at **line 981**, and the twelve lines after it are the user's symptom verbatim:
>
> ```
>  981  [Valthyron952] Melee hit 604 -> 32769 damage=12 hp=0
>  ...
>  989  [Valthyron952] Player 1 moved to 3217,3258,0 using Valthyron collision and movement
>  990  [Valthyron952] Client finished a scene build ...; player 1 is at 3217,3258,0 map square 50,50
> ```
>
> The capture is one login (`build 1..17 this session`, one `Local character 1 removed from world`),
> so this is the same session the user reported. Three things follow, and all three are *stronger*
> than the save:
>
> 1. The killer was **npc index 604, id 8872 = "Dark wizard"** (`dumps/npcs.txt`) - one of the
>    creatures the user named - and the `Melee hit 604 -> 32769` lines are printed by
>    `Native950MeleeCombat.damage` itself. **The native melee path ran.**
> 2. The character's very next position is **3217,3258** - `Native950MeleeCombat.respawnTile()`
>    exactly - with a fresh scene build. **`playerDied` ran, and its Lumbridge teleport is what the
>    user saw.** No office, no second scene build, no instance square.
> 3. So cause 2 below is not an inference from reading the source; it is observed. The brief's own
>    sentence ("no player-death *line*") is literally true - there is no `Melee death player=` print -
>    but the death itself is plainly in the log, which is why round 4 adds one.
>
> The save still settles *which gate* was active (below); the log settles *which path* ran.

## The evidence that does settle it: the live character's own save

Read in place, read-only, from `players/modern950/players/` (nothing copied, nothing written):

| character | created | last login | feature tags present |
|---|---|---|---|
| `2d711642...` (the one that played this session, mtime 2026-09-21 19:26) | 2026-09-10 08:21:59 | 2026-09-21 19:06 | **11** (music playlist), **17** (prayers) |
| `594e519a...` (sha256("z"), stale) | 2026-09-19 11:43 | 2026-09-20 12:23 | 13 (bank presets) |

Both facts are decisive:

1. **The 72-hour new-character free-death window was NOT active.** The live character was created
   11 days before the session, far outside `Native950DeathPolicy.FREE_MILLIS`. Candidate cause (2b)
   in the brief is refuted.
2. **Feature tag 2 (death escrow) is absent from the save.** `Native950DeathLedger.read` returns
   `new State(false, emptyList())` for an absent tag, so `warned == false`. The
   `!heardDeathsWarning` gate in `Native950DeathPolicy.safeDeathReason` WAS active - and it is the
   fifth gate consulted, reached before the 72-hour one.

## Cause 1 (the real one): the first-death gate is a deadlock, not a grace period

`warned` is set only by `Native950DeathLedger.acknowledge`, and the only caller is
`Native950DeathDialogue` stage 1 - i.e. **talking to Death and answering "Yes, I understand."**

But the player can only reach Death by walking to the City of Um or by being sent to Death's
office, and `Native950DeathsOffice.onRespawn` returns early when
`Native950DeathLedger.rows(player).isEmpty()`. A safe death escrows nothing, so rows stay empty, so
the office never opens, so the warning is never delivered, so `warned` stays false, so the next
death is safe too. **Every death is "the first death", forever.** No gravestone, no office, ever -
exactly what the user saw, and exactly what the save shows (tag 2 was never written even once).

RS3 wiki "Death (mechanic)" line 39 is explicit that retail closes this loop the other way:
> "Death's realm is accessed when new players die for the first time. Death will explain the death
> process, item losses, and gravestones."

The first death is supposed to *deliver* the tutorial, not merely wait for it.

`Native950DeathLedgerAcceptance` passes over this because it drives the warning dialogue by hand
(lines 71-81) *before* its first death. The acceptance proves the escrow; it never proves that a
player can get from a fresh character to an acknowledged one.

## Cause 2 (independent, also real): the native melee lethal path never enters Death's office

Two lethal paths exist for a native 950 character and they do not converge:

* **`Entity.removeHitpoints` -> `sendDeath(source)` -> `Player.sendDeath`** (poison, scripted damage,
  legacy NPC combat, `applyHit` from anything). Player.java:6044 commits the native ledger and
  Player.java:6073 calls `Native950DeathsOffice.onRespawn`. It **never teleports** a native
  character - they stand back up on the tile they died on.
* **`Native950MeleeCombat.playerDied`** (every creature in the live world). Its `damage(...)` helper
  calls `target.setHitpoints(...)` **directly** (Native950MeleeCombat.java:638-639), never
  `applyHit`/`removeHitpoints`, so `sendDeath` is never reached. It commits the ledger, then
  `beforeMovement` teleports to `respawnTile()` = Lumbridge 3217,3258 and prints "You recover in
  Lumbridge." **`Native950DeathsOffice` is not referenced anywhere in this file.**

So even with items held, a creature kill - the only way the user has ever died - could not open the
office. "You just return to lumbridge" is that literal line of code.

## What is NOT broken

* The gravestone machinery is fully wired: `Native950World.addAuthoredNpc` (the same proven route
  that puts NPCs in the live world), `Native950Gravestones.worldTick` from `Native950World:1322`,
  `Native950Interactions:1395` for Inspect/Repair/Bless, and the timer HUD varbit 52412. It is
  never reached because nothing ever escrows.
* Lumbridge for a no-loss death is retail: wiki "Death (mechanic)" line 34, "If the player died
  with no wealth risked, they will spawn at the last hub they have visited... Lumbridge."
* The office-only-when-items-held gate is retail too (wiki line 8/26/29, "placed at Death's office
  if there was wealth risked upon death or the nearest respawn hub if no wealth was risked"). The
  class comment in `Native950DeathsOffice.onRespawn` calling that "NOT retail behaviour" is wrong
  and is corrected.

## Consequence for the fix

1. One policy point every lethal path reaches (`Native950Death`).
2. The first death must deliver Death's tutorial: the office opens when wealth was risked **or**
   when the warning is still unheard on a durable session.
3. Both paths recover on the same respawn tile, and the office opens the tick *after* that tile has
   been applied, so leaving the office returns the player to the respawn point, not to the corpse.
4. The gravestone timer must not burn down while the owner is inside the office (wiki line 61).
