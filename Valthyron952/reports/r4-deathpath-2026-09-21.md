# r4 deathpath - "death's office does not happen... no gravestone placed on death"

Stream `deathpath`, branch `r4/deathpath`, baseline `5700e96`, 21 September 2026.
Cause analysis, with the evidence, is in `reports/r4-deathpath-findings-2026-09-21.md` (committed
first, before any code changed). This report is the fix, the proof and the live test.

---

## 1. The cause, in one paragraph each

**Why no gravestone.** The live character's own save settles it. Read in place from
`players/modern950/players/` (read-only; nothing copied, nothing written), the character that
played the captured session was created **2026-09-10** - eleven days before the death - so the
72-hour new-player free-death window was **not** the cause. What the save does show is that
**feature tag 2, the death escrow, is absent entirely** (it carries only tag 11 music and tag 17
prayers). An absent tag 2 decodes as `State(warned=false, rows=[])`, so the `!warned` gate in
`Native950DeathPolicy.safeDeathReason` was active. That gate is cleared only by
`Native950DeathLedger.acknowledge`, whose one caller is Death's own conversation, which a player
reaches only through Death's office, which `Native950DeathsOffice.onRespawn` opened only for a
character who had already lost items - which the gate itself prevented. **The gate had no door.**
Every death was the first death, for ever, so nothing was ever escrowed and no grave was ever
placed. The empty tag 2 after eleven days of play is that loop's fingerprint.

**Why no Death's office.** Two lethal paths existed and did not agree.
`Native950MeleeCombat.damage` writes `target.setHitpoints(...)` directly, so `Entity.removeHitpoints`
and therefore `Player.sendDeath` never run for a creature kill - and `Player.sendDeath` was the only
caller of `Native950DeathsOffice.onRespawn`. `Native950MeleeCombat.java` did not contain the string
`Native950DeathsOffice` at all. It committed the ledger and teleported to Lumbridge 3217,3258 with
"You recover in Lumbridge." **"You just return to lumbridge" is that line of code.** Meanwhile the
other path (poison, scripted damage, legacy combat, anything through `applyHit`) opened the office
but never moved the character off the tile they died on.

**A correction to the brief - and to this report's own first draft.** The brief reads "the capture
contains no player-death line at all" as evidence the native hook did not run. That inference does
not hold: `playerDied` printed nothing on either path, so a death was invisible *as a death line*
however it happened. But the first draft of this report went further and claimed "no death occurred
inside [the capture] at all" - **and that was wrong.** The reported death is at
`live-session-2026-09-21.log:981`:

```
 981  [Valthyron952] Melee hit 604 -> 32769 damage=12 hp=0      <- npc 8872 "Dark wizard" kills the player
 989  [Valthyron952] Player 1 moved to 3217,3258,0 ...          <- Native950MeleeCombat.respawnTile(), exactly
 990  [Valthyron952] Client finished a scene build ...; player 1 is at 3217,3258,0 map square 50,50
```

Those `Melee hit` lines are printed by `Native950MeleeCombat.damage` itself, and the capture is a
single login (`build 1..17 this session`). So the log, not just the source, proves it: **the native
melee path ran, `playerDied` ran, and its Lumbridge teleport is the "you just return to lumbridge"
the user reported.** No second scene build, no instance square, no office. `Native950Death.commit`
now prints one line per player death, so the next capture says which path ran, what was held,
whether a grave stands and whether the office was owed - without anyone having to reconstruct it
from hit lines.

---

## 2. What changed

### One policy point - `game/com/rs/game/player/client/Native950Death.java` (new)

`commit(player, declaredSafe)` is now the single place a native death is decided. It calls
`Native950DeathLedger.onDeath` exactly once and passes its message straight through - **item custody
is untouched**: same safe-death table, same keep counts, same escrow rows, same overflow promotion,
same gravestone, same fees. What it adds is (a) the death log line and (b) a one-shot record of
whether this death earned Death's office, consumed once by `respawned(player)`.

Both lethal paths now call it:

| path | before | after |
|---|---|---|
| `Native950MeleeCombat.playerDied` (every creature) | ledger, then Lumbridge, never the office | `Native950Death.commit`, Lumbridge, then `Native950Death.respawned` one tick later |
| `Player.sendDeath` (poison, `applyHit`, scripted, legacy) | ledger, office, **no respawn move at all** | `Native950Death.commit`, the policy's respawn tile at loop 3, `Native950Death.respawned` at loop 4 |

`respawnTile(player, controllerTile)` returns the controller's own exit when it named one, else the
Lumbridge hub, else **null** inside Daemonheim or a native instance - content that places its own
deaths keeps them, so this round does not eject a dungeon death to Lumbridge.

**Why the office is one tick late.** `Native950Instances.enter` records `new WorldTile(player)` as
the way back out, and a pending `setNextWorldTile` has not been applied at that moment. Opening the
office in the same tick as the respawn teleport would make its exit the tile the character died on -
i.e. you would walk out of Death's office next to the thing that killed you. The office opens the
tick after the respawn tile lands, so leaving Death returns you to the hub. This is asserted, not
assumed (`Native950DeathPathAcceptance`, twice).

### The first death now delivers the tutorial

`Native950DeathPolicy.owesFirstDeathWarning(player)` is true only when the *sole* reason a death was
safe is the unheard warning: it re-checks Daemonheim, the guided tutorial, a `SafeDeath` controller
and the legacy `"safedeath"` attribute in `safeDeathReason`'s own order first, and requires a durable
save store (an acknowledgement that cannot be persisted would reopen the office every death of every
session). `Native950DeathsOffice.onRespawn`'s gate becomes
`rows.isEmpty() && !owesFirstDeathWarning(player)`.

Wiki `Death (mechanic)` is the authority for both halves:

- "Once dead, the player will either be placed at **Death's office if there was wealth risked** upon
  death **or the nearest respawn hub if no wealth was risked**." So the existing rows-only gate WAS
  retail; the class comment in `Native950DeathsOffice` calling it "NOT retail behaviour" was wrong
  and is corrected in place.
- "If the player died with no wealth risked, they will spawn at the **last hub they have visited**.
  The only basic respawn point every player unlocks automatically upon account creation is in
  **Lumbridge**." So Lumbridge for a no-loss death was right too.
- "**Death's realm is accessed when new players die for the first time.** Death will explain the
  death process, item losses, and gravestones." This is the half that was missing, and it is the
  whole defect: the first death is meant to *deliver* the tutorial, not wait for it.

The first death still keeps every carried item. The only behavioural change for that death is that
the character is handed to Death so the conversation can happen. Its message is now
`"Safe death: your first death keeps everything you carry. Speak to Death now - your next death will
cost you."` - it says plainly that this was a safe death, why, and what changes next time. The older
wording pointed at a City of Um conversation the player had no reason to seek out and, in practice,
could never be prompted to have.

### The grave no longer burns down while its owner is in the office

This one is a consequence of the fix, and without it the fix would have destroyed the feature it
restored: a 1:45 Memorial plaque would collapse while its owner was still reading Death's
explanation. Wiki `Death (mechanic)` #Gravestone: "The player's gravestone timer will silently count
down while in Death's office for up to five minutes, then the player gets a message stating that they
have spent too long in his office. If the player leaves Death's office before the message, the
visible timer will begin at the initial duration of the gravestone." So `Native950Gravestones.worldTick`
now holds `grave.ticks` while the owner is standing inside their office and spends a separate
`OFFICE_GRACE = 500`-tick (five minute) allowance instead; overrunning it removes the grave with
"You have spent too long in Death's office; your grave has gone. Death still holds your items."
Nothing about custody changes: Death holds the rows either way.

### Persistence

**PERSISTENCE_CHANGED: no.** No new feature tag, no codec bump, no save-layout change. `warned` and
the escrow rows live in the existing tag 2 at its existing codec version 3. Existing saves load
unchanged; a character with no tag 2 (every live character today) is exactly the unwarned character
this fix hands to Death on their next death.

---

## 3. Proof

A passing acceptance is not evidence by itself in this round - the existing ones passed while the
feature did not work. So each new assertion was run against the pre-fix code and observed to fail.

### The new program: `Native950DeathPathAcceptance` (12 checks)

It kills the character the way the engine kills them, not the way a test can reach in:

1. **First death by real weapon poison** (`Poison.processPoison` -> `applyHit` ->
   `Entity.processReceivedHits` -> `removeHitpoints` -> `Player.sendDeath`). Keeps the whole loadout,
   escrows nothing, raises no grave - **and opens Death's office**, with its way out set to the hub.
2. **The gate is cleared through the real client protocol**: encrypted NPC option-1 click on the
   office Death (opcode 60), then `1186:8` and `1188:8` (opcode 101) for the explanation and
   "Yes, I understand." `warned` flips; `owesFirstDeathWarning` goes false.
3. **Second poison death, past the warning**: 13 stacks escrowed through the unchanged ledger,
   backpack + equipment balance exactly (nothing created, nothing destroyed), an intact grave marker
   (NPC 6565) standing **on the tile the character fell on** through the authored-population channel,
   varbit 52412 carrying the grave's remaining ticks, the character recovered at the hub, and the
   office opened from there.
4. **The grave is held**: 40 ticks inside the office spend the office allowance, not the grave.
   Outside it, the timer resumes one tick per tick.
5. **A real native-melee creature kill** - the only way the reporting player has ever died - drives
   `Native950MeleeCombat` with pinned rolls against an authored goblin and lands on the same policy
   point: escrow, grave at the fall tile, hub respawn, office one tick later.

### Regression proof (each observed failing before the fix)

| reverted | failure observed |
|---|---|
| `Native950DeathsOffice.onRespawn` gate back to `rows.isEmpty()` | `FAIL: The first death did not deliver Death's tutorial: no office was built` |
| the `officeAt` hook removed from `Native950MeleeCombat.beforeMovement` | `FAIL: THE REPORTED DEFECT: a native-melee death returned to Lumbridge and never opened Death's office` |

Both were restored and the program is green again. `Native950DeathsOfficeAcceptance`'s
`noOfficeWithoutEscrow` carries the same regression in its first half.

### Commands and results

```
t5_compile deathpath                                             -> exit 0
t5_check_eol deathpath                                           -> --- 0 rewritten file(s) found
t5_run deathpath Native950DeathPathAcceptance                    -> PASS 12 death-path checks       (NEW)
t5_run deathpath Native950DeathLedgerAcceptance                  -> PASS 262 checks, 35 encrypted inputs
t5_run deathpath Native950DeathAcceptance                        -> PASS 8 checks
t5_run deathpath Native950DeathsOfficeAcceptance                 -> PASS 13 checks (was 12)
t5_run deathpath Native950InstanceAcceptance                     -> PASS 31 checks, 545 frames
t5_run deathpath Native950LifeSignsAcceptance                    -> PASS 5067 checks
t5_run deathpath Native950MeleeAcceptance                        -> PASS
t5_run deathpath Native950MeleeFourthPassAcceptance              -> PASS
t5_run deathpath Native950DungeoneeringAcceptance                -> PASS
t5_run deathpath Native950CursePrayerAcceptance                  -> PASS
t5_run deathpath Native950RangedAcceptance                       -> PASS
t5_run deathpath Native950FamiliarCombatAcceptance               -> PASS
t5_test deathpath Native950DeathPathTest ... (7 classes)         -> OK (119 tests), of which 13 NEW
```

`Native950DeathLedgerAcceptance.recover` gained three lines: an unsafe death now also builds the
office, and that program is about the grave and the reclaim chatbox, so it walks straight back out.

---

## 4. What the client must receive or send - stated plainly

Nothing in this fix needs a new packet, a new interface, an invented id or an unverified opcode.
Every frame below is one this build already emits and already has an acceptance for. What was
missing was never a protocol capability; it was that no death asked for it.

**For the gravestone to be visible.** The marker is NPC **6565 "Grave marker"** added through
`Native950World.addAuthoredNpc` - the same authored-population channel that puts the Lumbridge NPCs
in the world, which the user has already confirmed works live. The client needs only the ordinary
`NPC_INFO` add for that index when the marker is inside the player's local view. **It will not be in
view at the moment of death**, because the character is respawned at the Lumbridge hub (retail: the
hub for a no-wealth death, Death's office for a wealth-risked one) while the grave stands where they
fell. The player has to walk back to it. Live capacity is not a concern: the captured session placed
1,618 authored NPCs against a ceiling of 16,383.

**For the grave timer to appear.** One `IF_OPENSUB` mounting interface **1483** into the cache-derived
"Death Status" slot **1477:621**, then one `VARP_LARGE` per tick writing varbit **52412**
(varp **10748**, bits 21..31) with the grave's remaining ticks. The client's own script 17112 reads
that varbit, multiplies by 30 into its own countdown variable and runs 17113/17114/17116 itself -
the server sends no per-second text. Asserted in `Native950DeathLedgerAcceptance` and again here.

> **What the player actually sees while the grave is held (VERIFY correction).**
> `VarsManager.updateVarBit` transmits the varp **only when its value changes**, and
> `Native950GraveTimerHud.update` uses `sendVarBit`, not `forceSendVarBit`. So while the grave is
> held inside the office the server sends **nothing**, script 17112 does not re-run, and the
> client's own 17113 goes on decrementing the copy it already has. **The number on screen keeps
> falling while the player is in Death's office**; only the server's authoritative `grave.ticks` is
> frozen. The first tick outside the office changes the varbit (175 -> 174), 17112 re-runs, and the
> visible timer jumps back to the full duration.
>
> That is not a defect - it is what the wiki describes: "The player's gravestone timer will
> **silently** count down while in Death's office for up to five minutes... If the player leaves
> Death's office before the message, **the visible timer will begin at the initial duration of the
> gravestone**." The held server counter plus a change-only varp reproduces exactly that. It does
> mean the live test must NOT be written as "the timer does not move in the office", which is what
> §5 first said; see the corrected step.

**For Death's office to appear.** `REBUILD_REGION` carrying the office's own 36 chunks on their three
planes, the player's coordinates inside the freshly allocated square, and `NPC_INFO` carrying Death
(**30288**) on his copied tile. The player then sends an ordinary NPC option-1 click (opcode 60) and
answers the chatbox with opcode 101 on `1186:8` and `1188:8`.

**The one live unknown.** Death's office is the first consumer of `REBUILD_REGION` in this project
and **no instanced region has ever been seen rendered by the real 950 client** - the round-3 status
note says so explicitly. If the client refuses or mis-renders the rebuild, the player will see a void
or black square instead of the office. That is an instancing-packet result, not a death-path one, and
the live test below distinguishes them. There is a working escape hatch either way:
`Native950Session.close` calls `Native950Instances.onLogout`, and the instancing stream's round-2 fix
already refuses to checkpoint a position inside an instance square, so **logging out and back in
returns the character to the tile outside** and frees the square.

---

## 5. Live test - one attempt settles it

Use the character that reported this (`x`). Its save has **no feature tag 2**, so it is still on its
"first death" and is exactly the case this fixes. Do not reset it.

1. **Log in and check the server console is quiet about death.** Note your position.
2. **Die to any creature** - a goblin or a dark wizard outside Lumbridge is fine. Let it kill you;
   do not use a command.
   * **Expect in the console:** one new line,
     `[Valthyron952] Player death player=<n> at <x>,<y>,<plane> held=0 grave=false office=true outcome=Safe death: your first death keeps everything you carry. Speak to Death now - your next death will cost you.`
     If that line is absent, the death did not reach the policy point at all - copy the console.
   * **Expect on screen:** the death animation, then Lumbridge (3217,3258) for about half a second,
     then **Death's office**: a small stone room with a desk, and **Death** standing behind it.
     Your backpack and worn equipment are **untouched** - that is correct for a first death.
   * **If you see the Lumbridge respawn and then a black/void square instead of a room**, that is the
     `REBUILD_REGION` packet, not the death path. Log out and back in (you will be returned to
     Lumbridge), and say so - that result is still useful.
3. **Click Death, read the explanation, and answer "Yes, I understand."** He will **not** start
   talking on his own - you have to click him. (Retail auto-initiates it; see §6.) **Do not skip
   this step**: the acknowledgement is what makes step 5 an unsafe death. If you leave without it,
   step 5 will be another safe death with no grave, and that is not a failure of the fix.
   * The chatbox should show the explanation, then a two-option question, then Death's five-option
     menu ("Reclaim items", "Reclaim from overflow storage", "What would I keep if I died?", "Buy
     Death's deal", "Leave.").
4. **Choose "Leave."** You should be back at Lumbridge 3217,3258.
5. **Pick up anything of value** (the starter runes are enough) and **die to a creature again, and
   note the tile you die on.**
   * **Expect in the console:** a second `Player death` line, this time with `held=<n>` greater than
     zero, `grave=true`, `office=true` and an outcome of "Death holds N item stacks for you."
   * **Expect on screen:** "Oh dear, you have died.", then Lumbridge, then Death's office again -
     and this time a **countdown timer** on screen labelled "Time until gravestone collapses",
     starting at **1:45**.
   * **The timer WILL appear to keep counting down while you stand in the office - that is correct
     and is not the bug.** The client runs that countdown itself (script 17113) off a value the
     server sends only when it changes; the server's real counter is frozen. Retail does the same
     ("the gravestone timer will silently count down while in Death's office"). **The thing to
     watch for is the next step:** when you walk out, the timer should **jump back up to 1:45**.
     If instead it carries on from whatever it had fallen to, the hold is not working - say so.
6. **Leave through Death's "Leave." option, then run back to the tile you died on.** The visible
   timer should reset to **1:45** as you leave, and run down from there. You have 1:45.
   * **Expect:** a **grave marker** standing on that exact tile with an **Inspect** option. Inspect
     it and take an item back; it should arrive free, with degradable items degraded and Death's row
     gone from his list.
7. **Anything you do not retrieve is still Death's.** Walk to him (or die again) and "Reclaim items"
   should list them with a coin fee.

**The single most informative failure to report** is which of these stops: the console line missing
(the death did not route), the room not rendering (instancing/`REBUILD_REGION`), or the marker not
appearing when you return to the tile (the authored-NPC publish for a one-off spawn).

---

## 6. Remaining gaps, stated

* **No live signed-in verification of anything here.** This is a server-state and frame-composition
  proof only, like every other acceptance in this project.
* **The hub is always Lumbridge.** Retail respawns at the last hub visited; this build has no
  hub-unlock model and no Spawning hub list. Stated, not approximated silently.
* **The way out of the office is Death's "Leave." option**, not the retail Death's Hourglass with its
  choice of Camelot/Falador/Lumbridge/Soul Wars/Prifddinas/Draynor. That interface is unbound on this
  revision; inventing it would be a guess. Unchanged from round 3.
* **The hub hop is visible.** Retail is "either the office or the hub"; this build does hub, then the
  office one tick later, so the exit tile is correct and a failed office build leaves the character
  safe at the hub rather than lying on the tile that killed them. Setting the instance's return tile
  directly would need a signature change in `Native950Instances`, which another stream owns.
* **The grave spawns at death, not on leaving the office.** Retail (wiki, 2011 update note) spawns it
  when the player declines to reclaim and walks out. Here it is placed at death and its timer is held
  while they are inside, which produces the same visible timer when they leave. Deliberate, and
  smaller than re-sequencing the escrow.
* **Death does not open the tutorial conversation by himself.** Wiki `Death (mechanic)`, update
  history: "Death will once again **automatically initiate** the death tutorial conversation after
  dying for the first time." This build puts the character in the room and leaves the first click to
  them; auto-starting a chatbox on arrival is a separate behaviour and was not added this round.
  Consequence: a player who walks out without speaking to him is still unwarned, so their next
  death is safe too and opens the office again. That loop ends the moment they answer
  "Yes, I understand." - which is the whole point of the fix - but it is a real divergence and it is
  why the live test says not to skip step 3.
* **Wilderness/PvP deaths are unchanged** (roadmap #30): escrow only, no grave, and
  `owesFirstDeathWarning` is reached the same way.
* **The 72-hour free-death window still has no wiki citation** and remains an approved local rule,
  as recorded in round 1. This round changes only its position relative to the warning gate:
  nothing - it was already second, and the tutorial now fires before it either way.

---

## Verification (adversarial)

VERIFY agent, 21 September 2026, against baseline `5700e96`. Every claim below was re-derived from
the log, the dumps, the wiki or a run of the program - not read from this report.

### Spot checks (44 claims)

| # | claim | verdict | evidence |
|---|---|---|---|
| 1 | the capture contains no player death at all | **REFUTED** | `live-session-2026-09-21.log:981`: `Melee hit 604 -> 32769 damage=12 hp=0`. Report and findings corrected; the log is now the primary evidence |
| 2 | "no death occurred inside [the capture] at all" | **REFUTED** | same line. The draft had read only the last engagement, lines 1413-1419 |
| 3 | the capture is a single login | CONFIRMED | `build 1..17 this session` monotonic; one `Local character 1 removed from world` at :1461 |
| 4 | the killer was one of the creatures the user named | CONFIRMED (new) | npc index 604 = id **8872 "Dark wizard"**, `dumps/npcs.txt` |
| 5 | the native melee path ran live | CONFIRMED - now observed, not inferred | the `Melee hit` lines are printed by `Native950MeleeCombat.damage`; the character's next position (:989) is **3217,3258**, `respawnTile()` exactly, with a fresh scene build at :990 and no instance square |
| 6 | `Native950MeleeCombat` never referenced Death's office | CONFIRMED | `git show 5700e96:...Native950MeleeCombat.java \| grep -c Native950DeathsOffice` -> **0** |
| 7 | `Player.sendDeath` was the only production caller of `onRespawn` | CONFIRMED | `git grep` at 5700e96: Player.java:6073 plus two acceptance call sites |
| 8 | `acknowledge` has exactly one production caller | CONFIRMED | `git grep` at 5700e96: `Native950DeathDialogue:140` plus two acceptances. The deadlock is real |
| 9 | `Native950MeleeCombat.damage` bypasses `applyHit` | CONFIRMED | writes `setHitpoints` directly; `Entity.removeHitpoints` is never reached |
| 10 | `getDeathTile` is a respawn destination, not the corpse tile | CONFIRMED | Player.java:6094-6102 - instance outside-coords, QBD tile, else **null**. So `respawnTile(player, deathTile)` is sound and not a name trap |
| 11 | `onDeath(player,false)` is identical to `onDeath(player)` | CONFIRMED | Native950DeathLedger:200-203; a false `declaredSafe` falls straight through. Item custody on the melee path is unchanged |
| 12 | `owesFirstDeathWarning` repeats `safeDeathReason`'s gate order | CONFIRMED | lines 74-90 vs 109-120: Daemonheim, tutorial ACTIVE, SafeDeath/"safedeath", durable, warned - same order, same predicates |
| 13 | native `reset(false)` keeps temporary attributes | CONFIRMED | `Player.reset(attributes,pots)` -> `super.reset(false)`; OFFICE_OWED survives from loop 0 to loop 4 |
| 14 | the legacy death path is unchanged | CONFIRMED | legacy still `stop()`s at loop 3, so `loop == 4` is unreachable for it |
| 15 | wiki "placed at Death's office if there was wealth risked" | CONFIRMED verbatim | `Death_(mechanic).wikitext:8` |
| 16 | wiki "last hub they have visited... Lumbridge" | CONFIRMED verbatim | line 34 |
| 17 | wiki "Death's realm is accessed when new players die for the first time" | CONFIRMED verbatim | line 39 |
| 18 | wiki "silently count down... up to five minutes" / "begin at the initial duration" | CONFIRMED verbatim | line 61 |
| 19 | 1:45 is the shortest grave duration | CONFIRMED | line 61, "between 1 minute and 45 seconds with the Memorial plaque"; 175 ticks x 0.6s = 105s |
| 20 | OFFICE_GRACE = 500 ticks is five minutes | CONFIRMED | 500 x 0.6s = 300s |
| 21 | **the grave timer does not move on screen while in the office** | **REFUTED (report fixed)** | `VarsManager.updateVarBit` transmits only when the varp changes and the HUD uses `sendVarBit`, not `forceSendVarBit`; client script 17113 keeps decrementing its own copy. The number keeps falling and snaps back to full on exit - which is exactly what the wiki describes. §4 and live steps 5-6 corrected |
| 22 | the marker is NPC 6565 | CONFIRMED | `dumps/npcs.txt`: 6565 Grave marker, 6566 Broken grave marker, 6567 Collapsing grave marker, 29457 Memorial plaque |
| 23 | Death is NPC 30288 | CONFIRMED | `dumps/npcs.txt` |
| 24 | 1,618 authored NPCs placed in the captured session | CONFIRMED | summing the `region N: M authored` lines gives **1618** |
| 25 | `durable` will be true on the live server | CONFIRMED - load-bearing | `Native950Session:138` binds `saveStore != null`, and the live save's mtime is the end of the captured session. Had this been false, `owesFirstDeathWarning` would be false and the entire fix would be invisible live |
| 26 | `Cache.isFlatReadOnly()` is true on the live server | CONFIRMED - load-bearing | the server logs "Modern read-only cache initiated" (Cache.java:135, inside `initFlatReadOnly`), so `onRespawn` passes its first guard |
| 27 | an absent tutorial tag cannot block the office | CONFIRMED | `Native950Tutorial.read` yields null / UNSEEN for an absent tag 12; only ACTIVE gates |
| 28 | `Native950Instances.inside` means the owner's own square | CONFIRMED | Native950Instances:215-218 |
| 29 | the office opens a tick after the respawn tile lands | CONFIRMED | asserted twice in the new program through `office.returnTile()`; reverting either hook fails it |
| 30 | the new acceptance has 12 checks | CONFIRMED | re-run: 12 numbered checks plus the summary |
| 31 | `Native950DeathLedgerAcceptance` 262 checks / 35 encrypted inputs | CONFIRMED | re-run, strings match exactly |
| 32 | `Native950DeathAcceptance` 8 checks | CONFIRMED | re-run |
| 33 | `Native950DeathsOfficeAcceptance` 13 checks, was 12 | CONFIRMED | re-run; the added one is the first-death regression |
| 34 | `Native950InstanceAcceptance` 31 checks / 545 frames | CONFIRMED | re-run |
| 35 | `Native950LifeSignsAcceptance` 5067 checks | CONFIRMED | re-run |
| 36 | JUnit OK (119 tests), 13 of them new | CONFIRMED | re-run of the 7 classes: `OK (119 tests)` |
| 37 | the regression sweep is green | CONFIRMED | Melee, MeleeFourthPass, Dungeoneering, Ranged, FamiliarCombat, CursePrayer all PASS on this branch |
| 38 | the new acceptance drives real encrypted input | CONFIRMED | `f.npc(death,1)` (opcode 60) and `f.response(1186,8)` / `(1188,8)` (opcode 101) through the router, with `handlerFailures` asserted unchanged across the click |
| 39 | it kills through a source that is not native melee | CONFIRMED | real `Poison.makePoisoned` / `processPoison` -> `applyHit` -> `processReceivedHits` -> `removeHitpoints` -> `sendDeath`; a separate check then drives `Native950MeleeCombat` itself with pinned rolls |
| 40 | PERSISTENCE_CHANGED: no | CONFIRMED | the diff touches no save codec, no pin file, no `resources/native950` file and no TSV |
| 41 | no new cache id is depended on | CONFIRMED | `Native950Death` reads no definition and the diff adds no pin |
| 42 | line endings clean | CONFIRMED | `t5_check_eol deathpath` -> `--- 0 rewritten file(s) found`, including after my own edit |
| 43 | content that places its own deaths is not ejected to Lumbridge | CONFIRMED | `respawnTile` returns null for Daemonheim and native instances; `Native950DungeoneeringAcceptance` PASS |
| 44 | the loop-4 office call "fails soft" | **REFUTED (code fixed)** | `WorldTasksManager.processTasks` logs an exception out of `run()` but does **not** drop the task, and `stop()` sat after the unguarded `respawned` call. A throw would have left this task retrying loop 4, and logging, every tick for the rest of the session. See fix 1 |

### Fixes made here

1. **`Player.java` loop 4 - `stop()` moved into a `finally`.** The native melee path already wrapped
   its `Native950Death.respawned` call in try/catch; the `sendDeath` path did not, and its `stop()`
   sat behind the unguarded call. Two lines, entirely inside the block this round added; nothing
   else in the method moves.
2. **The findings report's central evidence claim, corrected.** It said no player death was in the
   capture. The death is at line 981 and the lines after it are the user's symptom verbatim. The
   corrected text makes the log the primary proof that the melee path ran and teleported the
   character to 3217,3258 - which is stronger than the save-based argument it replaced. The
   conclusion the implementer reached was right; the reasoning that got there was not, and a wrong
   reading of the one live capture in this project is not a small thing.
3. **Section 1 of this report, the same correction.**
4. **Section 4 and live steps 5-6: what the grave timer actually does on screen.** The report
   promised a timer that does not move inside the office. It will move - the server sends the varbit
   only when it changes and the client counts down its own copy. The checkable signal is that it
   **jumps back to 1:45 on leaving**, and the steps now say that instead. As written before, a
   correctly working build would have been reported as broken.
5. **Live step 3 and a new section 6 gap: Death does not open the conversation himself.** The wiki's
   update history says retail auto-initiates the tutorial; this build leaves the first click to the
   player. Because the acknowledgement is what makes step 5 an unsafe death, a tester who skipped it
   would see "still no gravestone" and call the fix failed.

### Unresolved

* **HIGH - unchanged from the implementer's own `REMAINING_HIGH`, and I agree with it.** Death's
  office is this project's first `REBUILD_REGION` consumer and no instanced region has ever been
  seen rendered by the real 950 client. The server-side chain is now verified end to end against the
  live configuration (checks 25, 26, 27), so if step 2 of the live test produces a void square the
  fault is the instancing packet and not the death path. It cannot be settled headlessly; the live
  test distinguishes it and the logout escape hatch is real.
* LOW - the office re-opens on every safe death until the player answers Death. Now stated in §6.
* LOW - the way out is Death's "Leave." rather than the Hourglass (unbound interface); the hub is
  always Lumbridge; the grave spawns at death rather than on leaving the office. All three were
  already stated honestly in §6 and none is reachable without work another stream owns.
