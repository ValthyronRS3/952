# QUESTS100 - acceptance kit (agent `kit`, branch `q/kit`)

Baseline master 262b5cc. Worktree `temp/quests100/wt/kit`. Nothing outside the worktree was edited; no gradle, no
server, no cache writes, no player files.

## What shipped

| file | lines | what |
|---|---|---|
| `game/.../client/Native950QuestAcceptanceKit.java` | 1147 (new) | the kit (package-private, wraps `Native950QuestTestFixture`) |
| `game/.../client/Native950GertrudesCatKitAcceptance.java` | 126 (new) | Gertrude's Cat rewritten on the kit |
| `game/.../client/Native950QuestKitSelfTestAcceptance.java` | 169 (new) | the kit's own proof (combat, Wear/worn, typed input, live world, viewers, negative controls) |
| `game/.../client/Native950QuestTestFixture.java` | +24 / -6 | minimal fixture edits (below) |
| `notes/QUEST-TESTING-950.md` | 207 | how to write a quest acceptance: guarantees, step semantics, A-L -> kit calls, API, gotchas, checklist |
| `notes/Native950QTemplateAcceptance.java` | 83 | the template to copy, sections A-L in order (compile-checked against the kit, never run) |
| `tools/quests100/KitPrereqProbe.java` | 75 | probe: every registered quest's kit prerequisite row reads complete and owes nothing (the quest's own claim pays nothing), vs {completed, 0} |
| `reports/quests100-kit-prereq-probe.txt` | 13 | that probe's output |
| `tools/quests100/eol_check.py` | 29 | byte-level line-ending check of a worktree (replaces the vacuous `q_check_eol` for this branch) |

### Fixture edits (`Native950QuestTestFixture`, LF file, EOL check 0)

1. NPC and object option arrays extended to option 6 (`{60,92,27,107,13,36}`, `{34,48,24,41,73,79}`; the 950 opcode
   tables in `Native950Actions.java:60,62`).
2. `final int index` + a constructor overload `(name, start, index)`; the old 2-argument constructor delegates with
   index 1 and `relog` keeps the index. Needed for a second logged-in viewer (PLAYER_INFO slot 2+).
3. `lastAction`: `send` records the action the transport decoded before handing it to the router, so the kit can
   check every encoder against the real decoder.
4. (verification fix) `worldTick(beforeMovement, afterPlayerMovement)`: one tick in `Native950World.worldTick`'s phase
   order, used only by `kill`; `run` keeps its historical order for every existing caller.

No existing caller changes behaviour (all existing fixture users pass index 1 and ignore `lastAction`).

## The kit (vs the survey prototype)

Kept from the prototype: chainable API, label-based options, the wire-rebuilt client varp/varbit model, the dialogue
transcript from IF_SETTEXT and script-5589 frames, relog through the real save codec, walk/kill/typed encoders, the
single `main()` runner.

Added or changed:
* **Every input is checked against the real decoder** (`decodedAs`): NPC option + index, object option + drawn id + tile,
  IF_BUTTON hash/option/slot/item (incl. the completion screen's 859:44 Continue), item-on-item/object/NPC ids, typed
  amount value, typed text, opcode-101 answers with a slot, dialogue Continue/option/replayed/unarmed answers,
  close-modal, ground-item Take (the last five added by the verification fixes; before them the class Javadoc and
  notes claimed more than the code checked).
* **Step scoping**: chat, dialogue lines, audio and interface mounts are recorded in kit-lifetime logs; `expectMessage`,
  `expectChat`, `expectNoChat`, `expectLine`, `expectTranscript`, `expectNoLine`, `expectOpened`, `expectAudio` and the
  completion checks look only at the current step (the prototype's `expectMessage` matched anything since login).
* **Router refusals**: `expectRejected()` (the last input was refused by the router's counter) and `expectAccepted()`
  (nothing refused in the step). Used for walk-away answers, replayed Accept, unarmed rows, wrong/stale multiloc forms
  and a stale backpack slot.
* **Multi-NPC forms**: NPC option labels come from the drawn form (`clientNpcForm`, NPC transform list + wire var),
  `expectNpcForm`; "Examine" maps to option 6 for NPCs and objects.
* **Prerequisites and requirements**: `setPrerequisitesComplete(keys...)` (after the verification fixes: each key's
  *finished* row - completed and nothing left to collect - then status 2 and "no reward owed" are required; a test-only
  stand-in registry entry for keys the build does not implement, so the requirement gate and QP behave as for a real
  player; `stoodIn()`), `setPrerequisiteComplete(key, stage, flags)`, `questRow`, `meetRequirements()`,
  `requirements()`, `expectRequirementRefusal()` (the gate's exact refusal line in this step), `giveSkills(...)`.
* **World**: `liveWorld(tiles...)` runs the live server's own region drain (`Native950World.drainSpawnRegions` by
  reflection) with data spawns and the launcher's city overlays on, so a test proves a quest uses the NPC that already
  stands there; `expectPlacedOnce`, `npcs`, size-aware `spawn`.
* **Per-viewer visibility**: `viewer(name, x, y, plane)` (a second player with its own channel, router and NPC view) and
  `expectNpcVisible(viewer, npc, drawn)` - checks that viewer's published NPC_INFO list and click permission.
* **Combat** (verification fixes): `spawn(id, x, y, plane[, profile])` places a test NPC through the production
  authored channel (`createNative950Diagnostic` + `addAuthoredNpc`, combat registered by the world); `kill` requires
  the NPC to be registered by whatever placed it and ticks in `worldTick`'s phase order.
* **Items**: `expectBanked`, `expectWorn`, `expectNotWorn`, `expectOwned` (backpack + worn + bank), `bank`, `equip`,
  `worn(id, label)` (worn-item options via 1462:31), `lamp(id, skill)` (the 1263 lamp flow), `respond(iface, comp, slot)`.
* **Rewards**: `mark()` / `expectNoReward()` (XP, items owned anywhere, pouch, QP, status, no completion screen);
  `expectCompleted` now requires exactly one completion screen and exactly one achievement line in the step, the
  jingle in the step, and non-null exact reward lines.
* **Relog** also asserts worn items, bank, every skill's XP, pouch, QP and varp 1297; `expectMalformedRows` also checks
  status 1, the started value on the wire (single-variable quests) and survival across a relog.
* **Program**: `main(args, title, key, start, body)` verifies through the registered implementation's
  `verifyCacheBindings()` by reflection (works for a legacy entry that declares it and for a foundation module, with no
  compile-time dependency on the module API); `expectFails(what, body)` negative controls are counted in the PASS line;
  `summary(...)` adds what passed.

Independence from the parallel foundation work: the kit references only `Native950QuestRegistry`
(`implemented`, `implementation`, `register`, `status`, `start`, `publish`, `questPoints`, `completionMessage`),
`Native950QuestProgress`, `Native950QuestCatalog`, `Native950QuestRequirements`, `Native950QuestCompletion`,
`Native950QuestR6Pins`, `Native950QuestNpcs.onLogout` and the router/fixture. No quest implementation class was edited.
Since the verification fixes it also reads the nine legacy quest classes' public/package constants and saved-reward
predicates (the finished prerequisite rows), calls `Native950World.addAuthoredNpc` (`spawn`) and reads
`Native950World.npcs` by reflection (`kill`); the foundation's `completedState()`, `devComplete(Player)`,
`Native950QuestBase` and `Native950QuestRewards.owed` are reached only by reflection, so the kit compiles and runs on
master and after the foundation merge.

## Results

`q_compile_full kit` OK (1 min). `q_check_eol kit`: `--- 0 rewritten file(s) found` (that check turned out to be
vacuous in this Git Bash - see "Verification fixes"; a byte-level check confirms all touched files kept LF).

New programs (`gate.sh accept --tree wt/kit --classes out/kit-full --label kit`):

| program | result | wall |
|---|---|---|
| Native950GertrudesCatKitAcceptance | before the verification fixes: `PASS ... 507 checks ...`; after: see "Verification fixes" (the wrong-crate check was vacuous before) | 7 s |
| Native950QuestKitSelfTestAcceptance | before: `PASS ... 179 checks, 18 encrypted inputs, ... 10 negative controls ...`; after: see "Verification fixes" | 10 s |

The Gertrude rewrite is 126 lines against the original 255 and covers every check of the original (population,
pre-quest lines, Not Right Now, requirement gate, both boys, the veto, Stroke, disdain for a wrong item, milk, the
doogle bush and sardine, the raw sardine refusal, "afraid to leave", the wrong crate (only since the verification fix:
before it the click was sent from plane 1 and proved nothing), the full backpack, the stale form,
lost kittens re-hidden, the pitiful look, the reunion, presents owed, completion, lamp, post-quest kittens bought for
100 coins, malformed rows) plus: the exact requirement refusal line, walk-away/replay/unarmed-row refusals counted by
the router, a stage-0 second player who cannot see the hideout Fluffs, relog after every stage with items/XP/QP/bank,
no second completion on a post-quest talk, and two negative controls.

The self-test proves: a stand-in prerequisite for an unimplemented key (status 2, cache QP counted, survives the
codec), `meetRequirements` with a temporarily added skill + prerequisite requirement, `verifyRegistered` on an entry
that declares `verifyCacheBindings()` (and the refusal for one that does not), `liveWorld` on Lumbridge (Duke Horacio
from spawns.json and Hans from the clues populator, each exactly once), the private Count Draynor drawn for its owner
and not for a second player, NPC option 6 (opcode 36) Examine answered, the staked Count kill through the native combat
owner with quest credit, an ordinary chicken kill whose bones are taken with ground-item Take, Wear/Remove of the
ghostspeak amulet and Wield of a bronze sword surviving a relog, object option 6 (opcode 79) decoded, "Add X to pouch"
answered by a typed 250 (opcode 120), a note created by typed text (opcode 17), a stale-slot Rub refused "That item has
changed", a small XP lamp paying exactly `Native950XpLamps.reward(Mining, 1, 0)`, bank/owned counts across a relog, a
real walk, and (before the verification fixes) 10 negative controls (unpublished stage, missing completion, unsaid line, earlier-step chat, XP since the
mark, a lamp counted as no reward, a wrong backpack count, a varbit value the client lacks, a private NPC claimed
visible to another player, `verifyRegistered` without the method).

Regression (fixture edits), same gate run:

| program | kit branch | master baseline |
|---|---|---|
| Native950QuestCompletionAcceptance, Native950QuestIngredientsAcceptance, Native950QuestsAcceptance, Native950QuestR6Regressions | PASS (5-7 s each) | PASS (survey) |
| Native950CooksAssistant / DruidicRitual / SheepShearer / WitchsPotion / RestlessGhost / GoblinDiplomacy / VampyreSlayer / ErnestTheChicken / GertrudesCat Acceptance | all 9 PASS (6-9 s each) | PASS |
| Native950QuestPipelineAcceptance | FAIL `every registered quest is covered: [1, 33, 263, 264, 11, 6, 16, 5, 52, 370]` | identical failure at baseline (understand/TESTING.md 8.1; housing tutorial 370 has no row - foundation's to fix) |
| JUnit gate (`gate.sh junit`, 275 suites) | `OK (2678 tests)` | `OK (2678 tests)` |

Logs: `temp/quests100/out/gate-kit/*.log`, `temp/quests100/out/kit-junit-gate.txt`.

## Findings for other agents (router gaps the kit exposes; not faked, not fixed here)

1. **NPC Examine (option 6)** works for authored/private NPCs (`isNative950DiagnosticDefinition`,
   `Native950Interactions.java:1657-1664`) but an ordinary spawns.json NPC falls into the 910 handler, which throws
   `Native 947 NPC cannot use legacy NPC definitions` and the router refuses (observed on Duke Horacio 741).
2. **Object option 6** reaches the router as `ObjectAction option=6` and is refused "That object action is not
   available yet" (observed on coffin 158).
3. **Worn-item options** other than Remove (and the Pernix quiver / skillcape perks) are refused "That equipment action
   is not available here" (`Native950Interactions.java:2538-2540`): a quest that needs Operate on a worn item needs a
   router hook first.
4. **Typed number/text** only reach the existing prompt owners (bank, pouch, GE, trade, housing, notes, grouping,
   `Native950Interactions.java:454-466`). A quest puzzle with a typed answer needs its own prompt owner in the router.
5. **Housing tutorial (370)** status comes from `Native950HousingState`, not the progress row, so
   `setPrerequisitesComplete(370)` fails loudly on master (after the foundation lands the kit uses the adapter's own
   `devComplete`). The nine other registered quests read status 2 at {completed value, flags 0}, but five of them
   still pay out there (see "Verification fixes", finding 3), so the kit no longer uses that row for them.
6. The pipeline acceptance failure (8.1) is unchanged; `Native950QuestPipelineAcceptance` should derive its rows from
   the registry/modules before quests land.
7. **Foundation (`q/foundation`, `Native950QuestLegacyModules.sheepShearer`)**: the adapter's `completedState()` is
   {COMPLETE, 0}. At that row Fred still pays his once-only 1,940 coins (`claimBonus`, see
   `reports/quests100-kit-prereq-probe.txt`), so `;;nxt quest 263 complete` and any tooling that stages
   `completedState()` leave a reward owed. `Native950SheepShearer.BONUS_CLAIMED` (21/1) is the row with nothing owed.
   The kit is not affected (its legacy table takes precedence). Goblin Diplomacy's {COMPLETE, 8} owes no reward but
   leaves the three once-only goblin-mail crates unsearched; the kit uses 6/15.
8. **Coordinator (`temp/quests100/tools.sh`, `q_check_eol`)**: in this Git Bash, `$'\r$'` inside `$(...)` loses its
   CR, so `grep -c` counts every line. The check then always passes for files that existed at master (vacuous), and it
   reports `EOL REWRITE (LF->CRLF)` for files new on the branch that have uncommitted edits. A byte-level check is reliable:
   `python tools/quests100/eol_check.py <worktree>` (the merge-base or first-commit version against the working tree).

## Limitations (honest)

* NPC and object inputs are made from a tile beside the target placed server-side (`approachNpc`/`approach`), as the
  fixture always did, so routes to a distant NPC are not exercised by `npc()`/`object()`; `walkTo` proves real walking
  separately.
* `walkTo` replicates `Native950Session.route` (the session is not instantiated by the fixture); its guards and the
  route finder call are copied, not invoked.
* The client model starts from the frames after login (the fixture clears the bootstrap frames); quest variables are
  republished after every relog, so quest checks are complete, but a non-quest varp sent only at login reads "never
  sent".
* `liveWorld` enables data spawns and the city overlay properties for the rest of the process, and calls the private
  `drainSpawnRegions` by reflection (the only way to get exact live parity without editing `Native950World`).
* `expectMalformedRows` checks "cannot be (re)started" through `Native950QuestRegistry.start` (the shared start gate),
  not through the quest's own start dialogue.
* Stand-ins are registered with the package-private `Native950QuestRegistry.register`; if the foundation renames it,
  that one line in the kit changes.
* Viewers are synced, not ticked; they are for visibility and per-player state checks.
* World NPCs move only inside `kill` (every NPC in `Native950World`'s roster, in the live phase order); `tick` and the
  settle ticks move none, as before.
* `expectNoReward`'s ground check counts new ground items this player can see in regions loaded at the mark, plus any
  owned by this player anywhere; a public item appearing in a region first loaded after the mark is not counted.

## Verification fixes (23 Sep 2026, after the adversarial verifiers)

Six findings came back from the verifiers (branch `q/kit-v-kit`, probe `Native950KitVerifierProbe`). All six were
reproduced first on the unfixed kit (commit fd1190c): the verifier probe copied to `temp/quests100/out/kit-fix-repro/`
(never committed) printed the reported lines (`out/kit-fix-repro/before.log`), and the Gertrude mutant runs are in
`out/kit-fix-repro/M1-before-*.log`. All six are fixed in commit 5234b75 (plus the report commit). The same probe after
the fixes is `out/kit-fix-repro/after.log`.

| # | severity | finding | outcome |
|---|---|---|---|
| 1 | major | `kill()` registered the NPC with the combat owner itself, so the "native combat profile" check always passed | **fixed** |
| 2 | major | the Gertrude rewrite's wrong-crate click was sent from plane 1, 11 tiles away, so it proved nothing | **fixed** |
| 3 | major | `setPrerequisitesComplete` wrote {completed, 0}, which still owes rewards for several quests | **fixed** (5 quests, not 4) |
| 4 | minor | `verifyRegistered` passed on a module whose `verifyCacheBindings()` is the interface's empty default | **fixed** |
| 5 | minor | `expectNoReward` missed a reward dropped on the floor | **fixed** |
| 6 | minor | the docs said every input was checked against the decoder; several encoders were not | **fixed in code** (every encoder is now checked) |

**1. kill() and combat registration.** Reproduced: `PROBE P5b kill() on it: NO FAILURE supports after=true dead=true`
for an NPC the probe had placed without registration, while an encrypted Attack on such an NPC is refused by
production (`Combat is not available for that creature yet.`).
Fix: `kill()` no longer calls `combat.register`. It first checks `combat.supports(n)` ("registered with the native
combat owner by what placed it") and only then sends the Attack. `spawn(id, x, y, plane[, profile])` now places the
NPC the same way `Native950QuestNpcs.summon` places a quest's own NPC: `NPC.createNative950Diagnostic` and
`Native950World.addAuthoredNpc(npc, profile, 0)`. The world's own `combat.register` (or `register(npc, profile)`) then
decides whether the NPC can fight. The kill loop now follows `Native950World.worldTick`'s phase order through a new
fixture method `worldTick(beforeMovement, afterPlayerMovement)`: input, `combat.beforeMovement`, the player moves,
every NPC in `Native950World`'s roster moves (read by reflection), `combat.afterMovement`, frame end, NPC masks reset.
`run()` keeps its old order for every existing caller.
Tests: a self-test negative control places a chicken with bare `World.addNative950Npc` and requires
`kill()` to fail, and to leave the chicken unregistered. The existing kills still pass through production registration:
Count Draynor (placed by `Native950QuestNpcs.summon` with the Vampyre Slayer profile) is killed with quest credit, and
a `spawn()`ed chicken drops bones that are taken. After the fix, the probe's P5 shows `spawn()` registering through
production (`supports before kill()=true`; the encrypted Attack engages with 0 refusals).

**2. Gertrude's wrong crate.** Reproduced with mutant M1 (`Native950GertrudesCat.jiggling` -> `row != null && c > 0`,
so every crate jiggles). The kit rewrite still printed `PASS ... 507 checks`, while the original acceptance failed
`a crate this player does not see jiggling is rejected`. The cause is in the router: it looks up a clicked object on
the **player's** plane (`Native950Interactions.findObject`). A click sent from plane 1 therefore finds nothing and gets
the generic `That object action is not available yet`, whatever the quest does.
Fix (kit): `objectAs` and `npcAs` now stand beside the target exactly like `object`/`npc` do (the fixture's approach
refuses any tile the router could not use the target from). `objectAs` also asserts that the router resolves that
object on the player's plane. A new `expectRejected(String refusal)` additionally requires the refusal chat line in the
step.
Fix (rewrite): the wrong-crate click is now sent from beside `other`. The rewrite asserts the plane, then asserts that
the stage is still FED with the same crate and that no kittens were given.
Re-run with M1: the kit rewrite now fails at that line (`the router refused the last input (0 -> 0), chat [You search
the crate.]`, `M1-after-kit.log`). Control M2 (`matches` accepts any form) is still caught at the stale plain-crate
step (line 91, `M2-after-kit.log`). Both mutants were reverted.
Notes updated: section 1 (a new bullet on forged inputs), section 2, the G row (in-reach positive control or a
specific refusal line), gotcha 3, a new gotcha 16 ("a refusal proves only that something refused") and the checklist.
The template now shows a forged click followed by the in-reach positive control.

**3. Prerequisite rows.** Reproduced: `VampyreSlayer status=2 rewarded=false`, `GoblinDiplomacy status=2
rewarded=false`, and `claimRewards ... paid=true lamp 0 -> 1`. The extended `tools/quests100/KitPrereqProbe.java`
runs each quest's own claim at both rows (`reports/quests100-kit-prereq-probe.txt`). At {completed, 0}, **five** of
the nine quests still pay out: VS (lamp), GD (gold bar + lamp), RG (lamp + 5 ancient bones), Ernest (3,000 coins, 300
feathers, 10 eggs), and also **Sheep Shearer** (Fred's 1,940 coins), which the verifiers had not listed.
Fix: `setPrerequisitesComplete` now writes `finishedRow(key)`, chosen in this order:
- the five quests above at their rewarded rows (VS 3/1, GD 6/15, RG 5/1, Ernest 3/2, Sheep 21/1) and the other four
  at {completed, 0}. These are table constants taken from the legacy classes. GD 6/15 also marks the three once-only
  goblin-mail crates as taken: they are not a quest reward, but a finished character should be handed nothing;
- otherwise the module's own `completedState()`, found by reflection (a foundation `Native950QuestBase` gives
  {completed, DELIVERED});
- otherwise the module's own `devComplete(Player)`, if the class declares one (the foundation's housing adapter);
- otherwise, for an unimplemented key, the stand-in at {completed, 0}.

An implemented quest with none of these fails loudly and names `setPrerequisiteComplete(key, stage, flags)`, the new
explicit-row variant. Every key must then read status 2 **and** owe no reward (`rewardsOwed`). For a
`Native950QuestBase` module that is `Native950QuestRewards.owed`, called by reflection so that the kit still compiles
and runs on master. For the legacy quests it is each quest's own saved-reward rule.
Tests:
- the probe prints `OK` for all nine quests (status 2, owed=false, paid nothing at the kit row) and shows what each
  one pays at {completed, 0};
- the self-test stages GD, RG, Ernest and Sheep as prerequisites and checks that their claims return false and
  `expectNoReward` holds;
- a self-test negative control stages GD at {completed, 0}: the reward is owed, the claim pays, and `expectNoReward`
  fails.

After the fix the probe's P6 prints `rewarded=true` and `paid=false`.
Not tested: the foundation-side reflection (`completedState`, `devComplete`, `Native950QuestRewards.owed`). That code
exists only on `q/foundation`, another agent's worktree, which I must not build or run. It must be exercised after the
merge (open issue).

**4. verifyRegistered and the no-op default.** Reproduced: `PROBE P7 ... NO FAILURE`. Fix: when the resolved
`verifyCacheBindings` method is declared by an interface, verification fails with "does not pin anything ... override
verifyCacheBindings() (obligation A)". Test: a self-test negative control (an entry that implements only a
`DefaultVerify` interface). After the fix, P7 prints that AssertionError. Remaining limit: an override that does
nothing (for example, a foundation legacy adapter built without a verify, such as the housing tutorial's) cannot be
detected by reflection.

**5. Ground rewards.** Reproduced: `PROBE P4 ... NO FAILURE groundItemPresent=true`. Fix: `mark()` now also snapshots
every ground item in every loaded region (by identity, with its amount). `expectNoReward` fails on any ground item the
player can see that is new or has grown since the mark. That covers items in a region that was loaded at the mark,
and items owned by this player anywhere (`groundGainsSinceMark()`). Test: a self-test negative control drops 1,000
coins at the player's feet, owned by the player, and requires `expectNoReward` to fail. The coins are then removed
and `expectNoReward` passes again. After the fix, P4 prints `no ground item for this player since the mark, got [1000
x 995 (Coins) at 3149,3409,0 owned by kit52]`.

**6. Decoder checks.** The report's list was accurate, but the class Javadoc and the notes overstated it. Instead of
narrowing the wording, every encoder now has a `decodedAs` check:
- `cont`, `choose`, `replay` and `rawChoose`: DialogueClickAction, with interface, component and slot -1;
- `closeModal`: CloseModalAction;
- ground-item Take: GroundItemAction, with option 3, the item id and the tile;
- the completion screen's 859:44 Continue inside `expectCompleted`: InterfaceAction.

`pickup(id)` now requires the item to be taken (the backpack gains the floor stack and the ground item is gone). The
new `tryPickup(id)` is for Takes that should be refused. The self-test now uses `closeModal` (it cancels the pouch
prompt, and a typed amount afterwards is refused) as well as `pickup`. The Gertrude rewrite answers 220 dialogue pages
through the checked encoders. The Javadoc and notes section 1 list exactly the checked encoders.

**Found in passing: `q_check_eol` is unreliable in this Git Bash.** Inside `$(...)`, the `$'\r$'` pattern loses its CR,
so `grep -c` counts every line. The effects:
- a file that existed at master always passes, so the check is vacuous;
- a file that is new on the branch and modified in the working tree is reported as `EOL REWRITE (LF->CRLF)`.

On this branch it reported six false rewrites before the commit. I checked line endings byte by byte with
`tools/quests100/eol_check.py` (merge-base or first-commit version against the working tree): every touched file is LF before and after,
`--- 0 rewritten file(s) found`. `tools.sh` belongs to the coordinator, so I did not change it (open issue).

**Rerun of affected programs (out/kit, `q_run`):**
- `PASS quest kit self-test: 240 checks, 21 encrypted inputs, 4 in-memory save/relog rounds, 0 dialogue lines, 14
  negative controls; stand-in prerequisites, finished prerequisites owe nothing (GD/RG/Ernest/Sheep), meetRequirements,
  live-world Duke/Hans, NPC+object option 6, private Count per viewer, quest kill + loot pickup, unregistered NPC
  refused, Wear/Wield/Remove, typed amount + text, close-modal, stale-slot refusal, lamp, bank/owned, walk, ground-item
  reward caught`
- `PASS Gertrude's Cat (kit): 768 checks, 260 encrypted inputs, 12 in-memory save/relog rounds, 220 dialogue lines, 2
  negative controls; pre-quest, Not Right Now, requirement gate, Accept, boys + veto, milk, doogle sardine, jiggling
  crate (varbit 9677) incl. wrong/stale forms and a full backpack, lost kittens, reunion, presents owed across a relog,
  8 -> 9 QP, Quest Complete 3, lamp, post-quest kittens, 5 malformed rows` (507 -> 768 checks: the new
  per-input checks - decoder checks on every dialogue answer, reach checks on every NPC/object click - are counted)
- `PASS kit prerequisite rows: every registered quest's kit row reads complete and owes nothing` (KitPrereqProbe)
- `notes/Native950QTemplateAcceptance.java` compiles against the kit (javac against out/kit + out/base).

**Full gates** (`q_compile_full kit` OK; `gate.sh junit` and `gate.sh accept --all` with `--tree wt/kit --classes
out/kit-full --label kit-fix`, compared with `out/gate-baseline`):

| gate | kit-fix (`out/gate-kit-fix`) | master baseline (`out/gate-baseline`) |
|---|---|---|
| JUnit, 275 suites | `OK (2678 tests)` | `OK (2678 tests)` |
| acceptance `--all` | 176 passed, 23 failed of 199 | 174 passed, 23 failed of 197 (the two kit programs are new) |
| per program | 174 PASS in both; the same 23 FAIL in both, each with the identical first failure line (compared by script); `Native950GertrudesCatKitAcceptance` and `Native950QuestKitSelfTestAcceptance` PASS (new) | - |

No regression. The 23 failures at baseline are the known ones (AbilityBar, ActivityTracker, Adrenaline, Beasts,
DeathLedger, DialogueRoutes, FamiliarCombat, FarmingRouting, six GrandExchange programs, Grouping, LifeSigns,
Navigation, OffensiveAbilities, ProductionThirdPass, QuestPipeline (8.1), Reach, SessionAdmission, SystemsUi). The nine
legacy quest acceptances, QuestsAcceptance, QuestCompletion, QuestIngredients and GertrudesCatAcceptance all PASS.
`Native950QuestR6Regressions` (not matched by the `*Acceptance` glob) was also run with `q_run`: every R line PASS.
Summary: `temp/quests100/out/kit-fix-accept-summary.txt`, `out/kit-fix-junit-summary.txt`.

## Time

About 3 hours (survey reading, productising, the rewrite and self-test, regression gate, notes); the verification
fixes about 2 more (reproduction, fixes, mutants, probe, full gates).
