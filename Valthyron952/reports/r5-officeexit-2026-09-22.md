# r5 officeexit - a player can no longer get stuck inside Death's office

Stream `officeexit`, branch `r5/officeexit`, baseline `0e1d522`.
Worktree `temp/top50/wt/officeexit`. Audit: `reports/r5-officeexit-audit-2026-09-22.md`.

> **The user, playing the deployed build:** *"the player is now sent to death's room and his dialogue
> options seem to work. there is no way to leave death's room however."*

## 1. What the player must be able to do

**Get out of Death's office without typing a command, without knowing about the lodestone, and
without having to complete a conversation.** Everything below is in service of that sentence.

## 2. The causal chain, from the change to what the player sees

This is the chain end to end. Each arrow is either measured here or present in the live capture.

1. The player dies with items held. `Native950Death.respawned` -> `Native950DeathsOffice.onRespawn`
   -> `send()` builds the instance and moves them in. **(Already worked - the live log shows
   `Player 1 moved to 86,82,0` and `Client finished a scene build ... map square 1,1`, three times.)**
2. `send()` now also prints, on arrival:
   *"You can leave whenever you like: step through the portal to the west or the door to the east, or
   talk to Death and choose "Leave.""* - the same `Player.sendMessage` -> `sendGameMessage` path as
   "You recover in Lumbridge."
3. The client renders the copied War's Retreat portal (92113) at instance tile 78,85 with its cache
   option 1 `Enter`. **This is not inference: the live log records the player clicking it three
   times** (`Object action id=92113 option=1 tile=78,85`).
4. The click reaches `Native950Interactions.object`. Before this change `skillOption` claimed
   nothing, so it was refused at the `!skill` gate - *before any route was computed* - with exactly
   the message the live log shows: `Interaction rejected: That object action is not available yet`.
   Now `skillOption` asks `Native950DeathsOffice.acceptsExit` first, which claims it.
5. The router routes: `RouteFinder` + `ObjectStrategy` from the entry tile returns a real route, not
   an alternative (`route=2` waypoints, eight tiles). It queues the walk steps.
6. `processSkillApproach` waits for the walk to finish, re-checks that the loc is still the one that
   was clicked and that `canReachNow(object)` is 0, then dispatches to
   `Native950DeathsOffice.useExit`.
7. `useExit` -> `leaveIfInside` -> `Native950Instances.leave`, which sets the return tile as the next
   world tile. Two messages: *"You leave Death's office."* and *"War's Retreat is not built in this
   world yet, so you arrive back where you woke up."*
8. The character arrives outside; `Native950Instances.sweep` (already running every session tick)
   frees the square; `Native950Session.tickFrame` publishes `REBUILD_NORMAL` for the real region.
   **The player is standing in Lumbridge.**

Steps 4-8 are driven end to end by `Native950DeathsOfficeAcceptance` with a real encrypted 950 object
frame. Step 3 is the live client's own behaviour, already in evidence.

## 3. The round-3 claim this refutes

`Native950DeathsOffice` said, and the acceptance repeated in prose:

> "none of the office's doors is reachable from inside the copied collision"

That was never measured. `tools/OfficeExitProbe.java` builds the office exactly as a death does and
runs the router's own pathfinder from the entry tile (`reports/r5-officeexit-room-objects.txt`):

| loc | id | instance tile | option 1 | `findRoute` |
|---|---|---|---|---|
| War's Retreat | 92113 | 78,85 | `Enter` | **2 waypoints, not an alternative** |
| Closure's Study | 119121 | 94,85 | `Enter` | **2 waypoints, not an alternative** |
| Death's door | 92118 | 84,92 | `Enter` | `-1` - genuinely unreachable (a 4x1 loc beyond the north wall) |
| Bank chest | 83634 | 87,85 | `Use`/`Collect` | 2 |
| Boss collection log | 109558 | 88,88 | `Pick-up` | 4 |

`WalkRouteFinder` returns **waypoints**, not tiles: `-1` is "no route at all", `0` is "already in
reach". Two of the three doorways were always walkable. The room was never sealed; the click was
simply unanswered.

Going further than the entry tile: the acceptance now sweeps **every tile of the copied floor**. Of
768 office tiles, 629 are walkable and **166 are reachable from where the office puts the character**
(the rest are corridor beyond the walls). All 166 have a real walking route to one of the two
doorways. There is no pocket of this room with no way out.

## 4. Every way the conversation can end - and what happens now

| how it ends | before | now |
|---|---|---|
| menu option "Leave." | leaves | leaves (unchanged, still tested) |
| **the client's X** (`CloseModalAction`, opcode 5) | stuck | chatbox closes, character stays in the room, **clicking Death re-opens the same menu** (tested with real encrypted frames) |
| **Escape** | stuck | *believed* to reach this engine as the same `CloseModalAction`: no other decoded 950 opcode closes a chatbox, and `PauseButtonAction` is consumed only by trade, the social UI and the quantity input. **This is an inference about the client, not a disassembly** - nobody has driven Escape from a signed-in client and watched the opcode. If it were wrong, the doorways still get the player out, which is why the exit deliberately does not depend on how the chatbox closed. |
| **walking one tile away** | stuck | `dialogueNpcAvailable()` closes the chatbox as before; the character is still in the room and both doorways work (tested) |
| **a modal replacing the chatbox** | stuck | any modal open reaches `cancelConversations()`/`cancelDialogue()` - the same server state as the X, which is what is tested. Not driven separately. |
| "Not yet." to the warning; finishing a reclaim; an unreadable ledger | stuck | same - the exit no longer consults the dialogue at all |
| **logout / disconnect** | already safe | still safe, now asserted for this room: the square is freed and the character is put back outside |
| **dying inside the office** | `Player.sendDeath` left them standing in it | resolves to the Lumbridge hub |
| **the world stopping / a crash** | already safe | asserted for this room: the checkpoint taken while inside, read back off disk, holds `3222,3218,0` |

## 5. What changed

### `game/com/rs/game/player/client/Native950DeathsOffice.java`
- `EXIT_IDS` = {92113, 119121, 92118} and `EXIT_OPTION = "Enter"`, with the measurement above
  recorded on the field.
- `acceptsExit(Player, WorldObject, int)` - a pure, fail-closed predicate. It requires: a live office
  owned by this character; the loc to be standing **in that instance's own square** (so the authored
  portal at 406,677 on map square 6,10 is never claimed - asserted); the id to be one of the three;
  option 1; and the cache's own option-1 name to still be `Enter`.
- `useExit(Player, WorldObject)` - leaves the room and names the destination that is not built.
- `verifyCacheBindings` additionally asserts option 1 of all three doorways is still `Enter`, so a
  cache change that renamed it fails at startup rather than leaving a room with no wired exit. All
  three ids were **already pinned and SHA-256 re-hashed** in
  `resources/native950/instancing-950.properties` (`object.92113`, `object.119121`, `object.92118`);
  no new id and no new pin file.
- `send()` tells the player how to leave, on arrival, every time.
- The class comment's "no door is reachable" approximation is replaced by the measurement.

### `game/com/rs/game/player/client/Native950Interactions.java` (shared)
Two lines, both one-line branches, no surrounding code touched:
- `skillOption`: `if(Native950DeathsOffice.acceptsExit(player,object,option))return true;`
- the `processSkillApproach` dispatch chain: the matching `useExit` branch, first in the chain.

### `game/com/rs/game/player/client/Native950Death.java` (shared, this area)
`respawnTile` now returns the Lumbridge hub for a character standing in Death's office. The `null`
return ("this content places its own deaths") is right for Daemonheim and for an instance that is a
place; it is wrong for a conversation room, where it left a character standing in a private square
with a fresh escrow. The native melee path already teleported to the hub on its own; this makes the
poison/scripted path agree. Daemonheim's `null` is unchanged and asserted.

### `game/com/rs/game/player/client/Native950DeathsOfficeAcceptance.java`
Five new sections, a real `Native950SaveStore` on a disposable temp directory, and the corrected
prose. 25 checks (was 13; the 25th was added by the verify pass - see the verification section).

### `game/com/rs/game/player/client/Native950DeathPathAcceptance.java`
One stale `LIMIT` sentence corrected ("the way out of the office is Death's Leave. option").

### New files
- `tests/modern947/Native950OfficeExitTest.java` - 7 JUnit tests.
- `tools/OfficeExitProbe.java` + `reports/r5-officeexit-room-objects.txt` - the measurement.

## 6. The regression that fails at the baseline

Run with the `skillOption` hook disabled (one line reverted to `if(false)`), everything else in
place, against the real cache:

```
[Valthyron952] Interaction rejected: That object action is not available yet
Exception in thread "main" java.lang.AssertionError: The encrypted Enter on the office portal was
rejected; the character is at 86,82
```

That is the identical server message the live capture recorded three times, reproduced from the
identical encrypted frame. With the hook in place the same section passes and the character ends at
3222,3218. The hook was restored and the full compile re-run afterwards.

## 7. Commands and results

```
t5_compile officeexit                                       -> FULL_COMPILE_OK
t5_probe   officeexit tools/OfficeExitProbe.java ...        -> reports/r5-officeexit-room-objects.txt
t5_run officeexit ...Native950DeathsOfficeAcceptance        -> PASS: 25 Death's office checks
t5_run officeexit ...Native950InstanceAcceptance            -> PASS: 31 instancing checks
t5_run officeexit ...Native950DeathLedgerAcceptance         -> PASS: 262 actual-cache death checks
t5_run officeexit ...Native950DeathAcceptance               -> PASS: 8 death checks
t5_run officeexit ...Native950LifeSignsAcceptance           -> PASS native life signs: 5922 checks
t5_run officeexit ...Native950DeathPathAcceptance           -> PASS: 12 death-path checks
t5_test officeexit Native950OfficeExitTest Native950DeathPathTest Native950InstanceTemplateTest
                                                            -> OK (25 tests)
t5_check_eol officeexit                                     -> --- 0 rewritten file(s) found
```

Persistence: **no change.** No new feature tag, no new save field, no change to the save envelope or
to any escrow row. `Native950Instances.savedPositionOf` is unchanged; this stream only asserts it.

## 8. Approximations and limits, stated

- **The doorways leave the room, not the world.** War's Retreat, Closure's study and the River
  Noumenon are not built in this world and the cache stores no destination on the loc, so each
  doorway returns the character to the tile they respawned on and says so in chat. Inventing three
  teleport destinations would be a guess; this is not.
- **Death's door (92118) is wired but measured unreachable** (`route=-1`) inside the copied
  collision. It costs nothing and it will behave correctly if the copy ever changes.
- **The retail respawn choice (Death's Hourglass) is still unbound** on this revision - unchanged.
- **Death's seat tile** is still the free tile behind the desk; no source publishes it.
- **The lodestone is a fifth way out and needed no work** - the live capture shows it working from
  inside the office (`Interface action 1092:17` -> `Player 1 moved to 3233,3221,0`). It is not driven
  by this acceptance.
- **`Native950Instances.releaseAll()` is still not wired to a shutdown hook.** Deliberate: nothing
  about an instance is persisted, the per-tick checkpoint always records the tile outside (asserted
  here, off disk), and `ServerLauncher.shutdown` runs off the world thread, where `releaseAll` - a
  world-thread registry - would be a new hazard rather than a fix.
- **No live signed-in rendering check exists in this project.** What the client does with the portal
  is taken from the live capture, not from a screenshot taken here.

## Verification (adversarial)

Verify pass on `r5/officeexit` at `9fd8cf8`, baseline `0e1d522`. Method: re-read every changed diff,
re-run every program named in section 7, re-derive every cache id and tile from the dumps and the
probe output, and re-read `temp/top50/live-session-2026-09-22.log` line by line rather than trusting
this report's reading of it. 44 claims checked, 3 refuted, all 3 fixed here.

### The one experiment that matters

The report claims the new section fails at the baseline. That was reproduced, not taken on trust: the
single `skillOption` hook was changed to `if(false&&...)`, the worktree fully recompiled, and the
acceptance re-run. It failed at exactly the claimed point, with exactly the message the live capture
recorded:

```
[Valthyron952] Interaction rejected: That object action is not available yet
java.lang.AssertionError: The encrypted Enter on the office War's Retreat portal was rejected;
                          the character is at 86,82
```

The hook was restored with `git checkout --`, the tree fully recompiled, and everything re-run green.
So the causal chain is closed at both ends by measurement: the same encrypted frame the live client
sent is refused without the change and leaves the room with it.

### Spot-check table

| # | claim | verdict | evidence |
|---|---|---|---|
| 1 | The live client sent `Object action id=92113 option=1 tile=78,85` | CONFIRMED | log lines 814, 817, 819 |
| 2 | Each was answered "That object action is not available yet" | CONFIRMED | log lines 815, 818, 820 |
| 3 | That message is the `!skill` gate, raised before any route | CONFIRMED | `Native950Interactions.object` line 1488; the reach refusal is a different string |
| 4 | The logged `option=` is the same int passed to `skillOption` | CONFIRMED | the print at line 1481 and the call at line 1487 both use `action.option()` |
| 5 | Option numbering is 1-based into `definitions.options` | CONFIRMED | `options[pendingSkillOption-1]` at line 1216 |
| 6 | 92113 is "War's Retreat" | CONFIRMED | `dumps/objects.txt` |
| 7 | 92118 is "Death's door" | CONFIRMED | `dumps/objects.txt` |
| 8 | 119121 is "Closure's Study" | CONFIRMED | `dumps/objects.txt` |
| 9 | All three carry `Enter` as option 1 | CONFIRMED | probe output, and `expectExitOption` now asserts it against the real cache |
| 10 | All three are already pinned with a SHA-256 | CONFIRMED | `resources/native950/instancing-950.properties` lines 6, 7, 9; the file is unchanged from the baseline |
| 11 | `verifyCacheBindings` really runs at startup | CONFIRMED | `com/rs/tools/modern/Native950CachePreflight.java:36` |
| 12 | Portal route from the entry tile is 2 waypoints, not an alternative | CONFIRMED | `reports/r5-officeexit-room-objects.txt`; probe re-run |
| 13 | Closure's Study likewise | CONFIRMED | same |
| 14 | Death's door is `-1`, genuinely unreachable | CONFIRMED | same |
| 15 | The instance tiles 78,85 / 94,85 / 84,92 follow from the copy offsets | CONFIRMED | chunk 50,83 into dest chunk 1,1 of square 1,1: 406-400+72 = 78, 677-664+72 = 85 |
| 16 | The live tile 78,85 is the same tile the probe measures | CONFIRMED | log line 814 against the probe's first row - capture and fixture agree |
| 17 | 166 reachable tiles, all with a route to a doorway | CONFIRMED | re-run: `every one of the 166 tiles ...` |
| 18 | 629 walkable of 768 | CONFIRMED | re-run: `139 blocked and 629 walkable`; 32x24 = 768 |
| 19 | 36 office chunks published | CONFIRMED | re-run; 4x3 chunks on 3 planes |
| 20 | `f.object(...)` is a real encrypted frame, not a helper call | CONFIRMED | `Fixture.object` writes opcode 34 plus ISAAC through the `EmbeddedChannel`; `send` asserts exactly one action reached session input |
| 21 | The acceptance's portal click emits the identical server log line as the live client | CONFIRMED | `Object action id=92113 option=1 tile=78,85` in both |
| 22 | The exit section fails at the baseline | CONFIRMED | reproduced above |
| 23 | `acceptsExit` is fail-closed for a character with no office | CONFIRMED | code, plus `Native950OfficeExitTest.noOfficeMeansNoDoor` |
| 24 | The AUTHORED portal on map square 6,10 is never claimed | CONFIRMED | region check in `acceptsExit`, asserted in `exitThroughDoorway(scope=true)` |
| 25 | Only option 1 is claimed | CONFIRMED | code, JUnit and acceptance |
| 26 | The two `Native950Interactions` edits are one-line branches with nothing around them touched | CONFIRMED | the diff on that file is 7 lines |
| 27 | `Native950Death.respawnTile`'s new branch is reachable on the real death path | CONFIRMED | `Player.getDeathTile` returns null except for a legacy instance or the QBD controller, so `controllerTile` is null for a death in the office |
| 28 | Daemonheim still returns `null` | CONFIRMED | branch order, and `Native950OfficeExitTest` |
| 29 | A character ejected to the hub does not keep a stale office | CONFIRMED | `Native950Instances.sweep` releases as soon as the owner's region differs |
| 30 | Logout frees the square and puts the owner outside | CONFIRMED | acceptance section 3, re-run |
| 31 | A checkpoint taken inside records the tile outside, read back off disk | CONFIRMED | re-run: `wrote 3222,3218,0` |
| 32 | `Native950Instances.savedPositionOf` is unchanged | CONFIRMED | that file is not in the diff at all |
| 33 | No persistence change, no new feature tag | CONFIRMED | no save file in the diff |
| 34 | Acceptance counts 31 / 262 / 8 / 5922 / 12 | CONFIRMED | all five re-run by this pass; every number matched |
| 35 | "24 checks, was 13" | CONFIRMED | the baseline file has 13 `check(` sites; the re-run printed 24 (now 25) |
| 36 | `OK (25 tests)` | CONFIRMED | re-run |
| 37 | `t5_check_eol` 0 rewritten | CONFIRMED | re-run after this pass's own edits |
| 38 | The lodestone already worked from inside the office | CONFIRMED | log 997-998, `Interface action 1092:17` then 3233,3221 |
| 39 | The player's only live escapes were `;;tele` and the lodestone | CONFIRMED | log 844-845, 971, 997-998 |
| 40 | Death's menu really ends in "Leave." | CONFIRMED | `Native950DeathDialogue.menu()` choice 4, and it is offered even when Death holds nothing once the warning is acknowledged |
| 41 | The audit's live-log line numbers | **REFUTED** | four rows were one to two lines out; corrected in the audit report |
| 42 | "Escape reaches this engine as the same `CloseModalAction`", stated as fact | **REFUTED** | true of every opcode this project has decoded, but it is an inference about the client and was written as settled; re-worded as an inference in section 4 |
| 43 | The arrival chat line - the live steps' first discriminator - actually reaches the client | **REFUTED, now fixed** | nothing asserted it; only `Player.sendMessage` was called. Three `MESSAGE_GAME` frame assertions added; they pass, so the line is proven to leave the server |
| 44 | The exit chat lines reach the client | CONFIRMED by the new assertion | the same `chatSaid` helper, asserted on both doorways |

### Fixes made by this pass

1. **`Native950DeathsOfficeAcceptance`** - a `chatSaid(fixture, from, text)` helper that scans the
   decoded `MESSAGE_GAME` frame bodies, and five assertions using it: both arrival lines (including
   the phrase that names the west portal and the east door) and both doorway lines. This matters
   because the live test steps tell the player to treat the arrival line as the proof they are on the
   fixed build, and that line was previously a `sendMessage` call nothing checked. 25 checks now.
2. **`reports/r5-officeexit-audit-2026-09-22.md`** - live-log line numbers corrected row by row, plus
   a note that the capture contains no second click on Death, so re-opening his menu is proven by the
   acceptance and not by the log.
3. **`reports/r5-officeexit-2026-09-22.md`** - the Escape row re-worded as an inference; check counts
   updated.

### Unresolved

- **Nothing here has been seen rendered by a signed-in client.** Unchanged from the implementation
  report, and correctly stated there. The evidence that the client offers and sends `Enter` on the
  portal is the user's own 22 September capture, which is strong - same client, same loc, same option
  - but it is not a screenshot taken in this pass.
- **The branch is not merged and `950OpenSource` is not refreshed.** If the user re-tests the
  currently deployed package, nothing will have changed. This is the single most likely reason for a
  "still broken" report.
- **Escape** (table row 42) remains an inference. It costs nothing, because the doorways do not
  depend on how the chatbox closed.
- **The boss collection log (109558)** was also clicked live (log 840) and also refused. It is
  furniture with option 1 `Pick-up`, not a way out, so this stream is right not to wire it - but it
  is a second unanswered click in the same room and belongs to a collection-log stream.
