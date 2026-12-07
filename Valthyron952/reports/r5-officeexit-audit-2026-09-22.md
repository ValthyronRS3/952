# r5 officeexit - audit: how a player gets stuck in Death's office

Baseline `0e1d522`. Worktree `temp/top50/wt/officeexit`, branch `r5/officeexit`.
User report, playing the deployed build: *"the player is now sent to death's room and his dialogue
options seem to work. there is no way to leave death's room however."*

## 1. What the live capture actually shows

`temp/top50/live-session-2026-09-22.log` holds three `Player death` lines and three visits to the
office. The office instance is map square 1,1 (region 257), so every tile printed as `8x,8y` is
inside it.

| line | what happened |
|---|---|
| 775 | `Player 1 moved to 86,82,0` - the office entry tile (source 414,674) |
| 779 | `NPC action index=1229 option=1` - the player clicked Death once |
| 780-813 | walk lines inside the room, including 82,88 / 84,89 / 85,89 (adjacent to Death, where his chatbox opens) and then back out of reach again, which closes it |
| 814, 817, 819 | **`Object action id=92113 option=1 tile=78,85` -> `Interaction rejected: That object action is not available yet` (815, 818, 820), three times** |
| 840-841 | `Object action id=109558 option=1 tile=88,88` -> same rejection (the boss collection log, option 1 `Pick-up`; furniture, not a doorway) |
| 844-845 | `Interface action 137:82` (chatbox) -> `Local teleport command: player=1 -> 3001,3267,0` - the player escaped with `;;tele` |
| 968-971 | second visit: entered at 86,82, no NPC click at all, escaped again with `;;tele` |
| 993-998 | third visit: entered at 86,82, `Interface action 1092:17` -> `Player 1 moved to 3233,3221,0` - escaped through the **lodestone network** (Lumbridge lodestone 3233,3221) |

(Line numbers re-checked line by line by the verify pass; the first draft of this table was one to
two lines out on four rows. The capture never shows a SECOND `NPC action index=1229`, so whether
re-clicking Death re-opens his menu is settled by the acceptance, not by this log.)

Two conclusions the log settles without any inference:

1. The player **did** find the office's War's Retreat portal, **did** walk to it, and **did** send
   the client's own `Enter` (option 1) packet for it - three times. The server answered
   "That object action is not available yet" every time. The exit the room already renders is the
   exit the router refuses.
2. The only routes out that worked were a developer command and the lodestone. Neither is a way out
   of the *room*; a player without `;;tele` has only the lodestone, and nothing tells them so.

## 2. What the code says, and what is wrong with it

`Native950DeathsOffice` documents the design decision:

> "none of the office's doors is reachable from inside the copied collision - see leaveIfInside.
> That is a presentation approximation"

and `Native950DeathsOfficeAcceptance` asserts the same in prose:

> "The office's own doors sit in solid wall runs on the real map (Death's door behind the desk, the
> War's Retreat portal and Closure's Study in the side walls), so with the office's real collision
> copied none of them is reachable from inside."

**That claim was never measured, and it is false for two of the three.** `tools/OfficeExitProbe.java`
builds the office exactly as a death does and runs the router's own `RouteFinder` +
`ObjectStrategy` from the entry tile (86,82) against every placed object:

```
OBJ id=92113 name=War's Retreat    type=10 at 78,85,0 opts=[Enter|-|-|-|-] route=2      <- reachable
OBJ id=119121 name=Closure's Study type=10 at 94,85,0 opts=[Enter|-|-|-|-] route=2      <- reachable
OBJ id=92118 name=Death's door     type=10 at 84,92,0 opts=[Enter|-|-|-|-] route=-1     <- genuinely unreachable
OBJ id=83634 name=Bank chest       type=10 at 87,85,0 opts=[-|Use|Collect|...] route=2
OBJ id=109558 name=Boss collection log type=10 at 88,88,0 opts=[Pick-up|...] route=4
```

`WalkRouteFinder` returns the number of **waypoints** (direction changes), not tiles: `-1` is "no
route at all", `0` is "already in reach", and anything >= 0 with `lastIsAlternative()` false is what
`Native950Interactions.object` requires before it will run a handler. The office acceptance's real
click on the portal walks eight tiles over those two waypoints. Only Death's door (a 4x1 loc placed
beyond the office's north wall) is truly unreachable.

So the real defect is not collision at all. It is that `Native950Interactions.skillOption` has no
branch for these objects, so the click is refused at the `!skill` gate, **before** the route is even
computed - which is exactly why the live rejection reads "not available yet" and not "You cannot
reach that object".

## 3. Every way the conversation can end without leaving

`leaveIfInside` has one caller: `Native950DeathDialogue`, `stage==MENU`, `choice==4` ("Leave.").
Every other end of the conversation leaves the player in the room:

| how the conversation ends | leaves the office? |
|---|---|
| menu option "Leave." | yes - the only one |
| the X / Escape (`Native950Interactions.cancelDialogue`) | no |
| **walking one tile away** - `tick()` runs `if (dialogues.isOpen() && !dialogueNpcAvailable()) cancelDialogue()`, and `dialogueNpcAvailable()` requires an exact route to Death | no |
| answering "Not yet." to the warning (`stage==1`, not OPTION_1) | no |
| finishing a reclaim (`stage=9` -> `run` -> `end()`) | no |
| a modal replacing the chatbox | no |
| ledger unreadable (`stage=9`) | no |
| logout / disconnect | the instance is released and the checkpoint is outside - safe |

## 4. Verified safe already (do not regress)

- **Logout/disconnect.** `Native950Session.close` -> `Native950Instances.onLogout` moves the owner
  to the return tile *before* the final checkpoint, and `Native950Interactions.saveSnapshot` asks
  `Native950Instances.savedPositionOf`, which never returns an instance tile. An unclean kill is
  covered by the same substitution because every per-tick checkpoint recorded the tile outside.
- **Teleports.** `Native950Instances.sweep` runs every session tick and releases the square as soon
  as the owner's region changes - which is why the live lodestone escape worked and left nothing
  behind.
- **A melee death inside the office** uses `Native950MeleeCombat.respawnTile()` (always Lumbridge),
  so it sweeps the office.

## 5. Defects to fix

1. **(severity 1) No reachable exit object.** Wire `Enter` on the office's own copies of 92113,
   119121 and 92118 so the click the client already sends is answered.
2. **(severity 1) Nothing tells the player how to leave.** The only arrival message is
   "Death is expecting you."
3. **(severity 2) `Player.sendDeath` leaves a native character standing in the office** when they
   die inside it: `Native950Death.respawnTile` returns `null` for *any* instance, which is right for
   Daemonheim and wrong for a room whose only purpose is a conversation.
4. **(severity 3) The class comment and the acceptance's prose assert an untrue collision claim**
   and must be corrected, or the next agent will re-derive the same wrong design.

## 6. Out of reach, stated

- **A real destination for these doorways.** War's Retreat, Closure's study and the River Noumenon
  are not built in this world; the cache stores no destination on the loc. The doorways therefore
  leave the *room* and return the character to the tile they respawned on, and each one says so.
- **The retail respawn choice (Death's Hourglass)** has no bound interface on this revision;
  unchanged from round 3.
