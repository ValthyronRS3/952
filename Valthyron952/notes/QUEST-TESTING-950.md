# QUEST-TESTING-950 - writing a quest acceptance with the kit

Classes (all package-private, `package com.rs.game.player.client`, under `game/com/rs/game/player/client/`):

| file | what it is |
|---|---|
| `Native950QuestAcceptanceKit.java` | the kit: program runner, world helpers, real inputs by label, client model, expectations |
| `Native950QuestTestFixture.java` | the round-6 fixture the kit wraps (one player, embedded channel, real ISAAC transport, real router) |
| `Native950GertrudesCatKitAcceptance.java` | a complete quest acceptance on the kit (every check of the old 255-line one, plus more) |
| `Native950QuestKitSelfTestAcceptance.java` | proves the kit's own machinery (combat, Wear, typed input, live world, viewers, negative controls) |
| `notes/Native950QTemplateAcceptance.java` | the template to copy (compile-checked, never run) |

Run one acceptance: `q_compile <wt> && q_run <wt> com.rs.game.player.client.<Class>`. It prints
`PASS <title>: N checks, M encrypted inputs, R in-memory save/relog rounds, D dialogue lines, X negative controls; <summary>`
and exits 0, or prints `FAIL <title>: <the failed expectation, with the observed value>` plus a stack trace and exits 1.
Wall clock on this machine: 6-10 s per acceptance (Gertrude's Cat 7 s, the self-test 10 s with the live world).

## 1. What the kit guarantees (so you do not have to)

* **Every input is a real client packet.** NPC/object/backpack/worn options, item-on-item/object/NPC, ground-item Take,
  Attack, dialogue Continue/option, interface buttons, ground clicks and typed numbers/text are encoded as the 950
  client sends them, ISAAC-encrypted, decoded by the real `Native950GameTransport` and handled by the real router
  (`Native950Interactions`). The fixture asserts exactly one action reached the router, and the kit then checks the
  **decoded action** (`decoded()`) against what it meant to send, for every encoder it drives: NPC option + index;
  object option + drawn id + tile; IF_BUTTON hash/option/slot/item (backpack and worn options, `button`, the completion
  screen's 859:44 Continue); item-on-item/object/NPC ids; ground-item Take (option 3, id, tile); dialogue Continue,
  option, replayed and unarmed answers (interface:component, slot -1); opcode-101 answers with a slot; close-modal
  (opcode 5); typed amount/text; the ground click. A wrong encoder fails loudly instead of clicking something else.
* **Forged and stale inputs are sent from where the real one is answered.** `npcAs(n, option)` and
  `objectAs(o, option, drawnId)` stand beside the target exactly like `npc`/`object` (the fixture's approach refuses a
  tile the router could not use it from), and `objectAs` asserts the router resolves that object on the player's
  plane. This matters: the router resolves an object click on the **player's** plane, so a forged click sent from
  another floor is refused "That object action is not available yet" whatever the quest does - such a refusal proves
  nothing (the verifier's Gertrude mutant that gave kittens from every crate passed that way).
* **Options by label, from what the client draws.** `npc(n, "Talk to")` looks the label up in the drawn NPC form's
  cache menu (multi-NPCs resolved from the varbit/varp value the client holds); `object(o, "Search")` in the drawn
  multiloc form's options; `item(id, "Rub")` in the item's backpack captions (with the router's Wear/Wield/Equip
  mapping); `worn(id, "Remove")` in the worn captions; `choose("Accept Quest")` in the labels of the script-5589 menu
  frame. Hyphen/space differences ("Talk-to") are tolerated. "Examine" is option 6 (NPC opcode 36, object opcode 79,
  interface option 10).
* **A client model from the wire.** VARP and VARBIT frames are replayed in order into client varps (varbits written as
  bit ranges of their base varp). `expectStage`, `expectVar`, `expectVarbit`, `clientForm`, `clientNpcForm` read that
  model, so a value the server set but never sent fails. The model is reset on relog (a new session).
* **Recorded output.** Dialogue pages (`npc: `, `me: `, `box: ` + the page text, `menu: <title> | <opt> | ...`), chat
  (MESSAGE_GAME), audio (MUSIC/MUSIC_JINGLE archives), interface mounts (IF_OPENSUB), and the router's refusal counter.
* **Relog is the real save codec** in memory (`Native950SaveStore.encode` -> decode -> fresh player, channel, router,
  republished quest variables). `relog()` asserts the quest row, backpack, worn items, bank, every skill's XP, money
  pouch, quest points and varp 1297 survive, and that every quest variable on the wire equals the server's.
* **Program shell.** `main(...)` sets spawns off, opens the read-only cache, loads NPC combat data, verifies the quest
  catalogue, the round-6 pins and the completion screen pins, runs your quest's `verifyCacheBindings()` (refusing a
  module that only inherits the module interface's no-op default: override it and pin something), runs your body
  on the world thread, cleans up (placed NPCs, viewers, combat, private NPCs, data spawns) and prints PASS/FAIL.

## 2. Steps, marks and settling (read this once)

* A **step** starts at every world input: `npc`, `npcAs`, `open`/`talk`, `object`, `objectAs`, `item`, `worn`, `equip`,
  `use`, `pickup`, `kill`, `walkTo`/`walkAway`, `button`, `amount`, `text`, and at `relog`. Dialogue answers (`cont`,
  `choose`, `dialogue`, `replay`, `rawChoose`, `respond`) **continue** the step.
* "What just happened" expectations only look at the current step: `expectMessage`, `expectChat`, `expectNoChat`,
  `expectLine`, `expectTranscript`, `expectNoLine`, `expectOpened`, `expectAudio`, `expectAccepted`, and the
  completion screen/jingle/achievement line inside `expectCompleted`. A line from an earlier step does not satisfy them.
* `expectRejected()` judges the **last input** (including a dialogue answer): the router counted it as refused. It
  does not say why; `expectRejected("the refusal line")` also requires that chat line in the step. See gotcha 16.
* `mark()` snapshots XP, items owned anywhere, pouch, QP, status, completion screens and every ground item in the
  loaded regions for `expectXp` and `expectNoReward` (a reward dropped at the player's feet is still a reward).
* `pickup(id)` requires the Take to succeed (backpack + the floor stack, ground item gone); `tryPickup(id)` sends the
  same Take without requiring it (for refusals).
* Settling: world inputs tick `settle` (3) times; `use(item, item)` and `use(item, npc)` tick once; backpack and worn
  options twice; dialogue answers never tick; `give/take/fill` tick twice so the client has been shown the slot before
  it is clicked. `tick(n)` runs more engine ticks.

## 3. The proof obligations A-L mapped to kit calls

| | obligation (understand/TESTING.md section 5) | kit calls |
|---|---|---|
| A | Cache identity: the module's `verifyCacheBindings()` pins every id, name, multiloc and the catalogue row | `main(args, title, KEY, start, body)` calls it through the registry (or pass `Module::verifyCacheBindings`); a no-op verify proves nothing, so pin everything |
| B | Population: authored NPCs placed exactly once on the wiki tiles; standing NPCs used, never duplicated | `populate(yourPopulator, expected, tiles...)` (exact count, then a second pass places none); `liveWorld(tiles...)` + `expectPlacedOnce(id, tile)`; a test-only monster with `spawn(id, x, y, plane[, profile])` (the authored channel, combat registered by the world) |
| C | Nothing before the start; stage-gated NPCs not drawn | `mark().talk(npc).expectTranscript(...).expectStage(0).expectNoReward()`; `expectVisible(npc, false)`; `expectNpcVisible(viewer, npc, false)` |
| D | Decline keeps stage 0; unmet requirement refused by the shared gate; Accept sets the cache started value on the wire | `talk(npc).expectMenu(...).choose("No...")...expectStage(0)`; `talk(npc, "Yes").expectRequirementRefusal()` (with a skill pushed into `Native950QuestCatalog.get(KEY).skills`, or prerequisites left undone); `talk(npc, "Yes").expectStage(STARTED)` |
| E | Every quick-guide step through real input, in wiki order; stage/flags and the variable on the wire after each | `npc`, `talk`, `object`, `objectAs`, `item`, `worn`, `use`, `pickup`, `kill`, `walkTo`, `button`, `respond`, `amount`, `text`, `closeModal`, `lamp`; then `expectStage(stage[, flags])`, `expectVarbit`, `expectForm`, `expectNpcForm`, `expectItem`, `expectMessage`, `expectTranscript` |
| F | Relog after every stage keeps stage, flags, items, pending rewards; the variable is republished | `relog()` (all of it is asserted inside), then `expectStage(...)` |
| G | Stale / replayed / forged input: answer after walking away, replayed answer, unarmed row, stale multiloc form, wrong item | `walkAway().rawChoose(1).expectRejected()`, `replay().expectRejected()`, `rawChoose(5).expectRejected()`, `objectAs(o, 1, staleForm).expectRejected()` (sent from beside `o`, on its plane), `use(wrongItem, npc)`; each followed by `expectStage(unchanged)` and an unchanged-items check, and paired with an in-reach positive control (the right form or item from the same place is accepted, e.g. the real `object(o, "Search")` right after) or a specific refusal line (`expectRejected("...")`) - gotcha 16 |
| H | Full backpack and vetoes: all-or-nothing, pending reward paid exactly once | `fill(n)`, `unfill()`, `vetoAdds(() -> ...)`, `vetoDeletes(() -> ...)`, `withController(c, ...)`, `mark()...expectNoReward()` (also fails on a reward dropped to the floor instead of kept pending), `expectStage(stage, PENDING)` then `relog()` and the claim |
| I | Completion pipeline: status 2, QP and varp 1297, variables at completed value, screen 859 title + exact reward lines, Quest Complete 3 iff Novice, achievement line, Continue closes, rewards exact, survives relog, runs once | `expectCompleted(qpBefore, "wiki reward lines")` in the step that completed; `expectItem`, `expectXp` (after `mark()`), `lamp(id, skill)`; `relog().expectVar(1297, qp + points)` |
| J | Post-quest lines; lost quest items replaced only when not owned anywhere | `mark().talk(npc).expectLine(...).expectNoReward()`; `bank(id, 1)` / `equip(id)` then `expectOwned(id, 1)` after the replacement attempt |
| K | Malformed saved rows: never complete, cannot restart, in progress, published as the started value, preserved across a relog | `expectMalformedRows(new int[]{stage, flags}, ...)`, plus a JUnit rules test in `tests/modern947/` |
| L | Shared tables: the pipeline acceptance covers the quest | `Native950QuestPipelineAcceptance` (foundation-owned; it currently fails at baseline because key 370 has no row - understand/TESTING.md 8.1). Your own `expectCompleted` proves the same pipeline for your quest |
| + | Negative control: the acceptance fails when a step is skipped | `expectFails("stage X before step Y", () -> k.expectStage(X))`, or any expectation inside `expectFails` |

## 4. API reference (`k` is the kit; everything chains)

**Program**: `Native950QuestAcceptanceKit.main(args, title, KEY, startTile, k -> {...})` (verifies through the
registry) or `main(args, title, KEY, Module::verifyCacheBindings, startTile, body)`. `k.summary("...")` appends a plain
sentence of what passed to the PASS line.

**World**: `populate(populator, expected, tiles...)`, `liveWorld(tiles...)`, `npc(id, tile)` / `npc(id, x, y, plane)`
(within 3 tiles), `npcs(id, tile, distance)`, `expectPlacedOnce(id, tile)`, `spawn(id, x, y, plane[, profile])` (a
test-only NPC such as a monster, placed like a quest's own NPC: `NPC.createNative950Diagnostic` +
`Native950World.addAuthoredNpc`, so the world registers its combat; removed on close), `object(id, x, y, plane)` (any of
the four slots), `floorItem(id)`,
`groundItemPresent(id)`, `reachableTile(min, max)`, `viewer(name, x, y, plane)` (a second logged-in player for
per-viewer checks; move it with `v.move(x, y, plane)`; stage its quests with `Native950QuestProgress.set(v.player, ...)`
plus `Native950QuestRegistry.publish(v.player)`).

**Setup (server-side, never a step)**: `at(x, y, plane)`, `give(id, n)`, `take(id)`, `fill(freeSlots)`, `unfill()`,
`clearBackpack()`, `bank(id, n)`, `level(skill, lvl)`, `giveSkills(skill, lvl, skill, lvl, ...)`, `meetRequirements()`
(cache skills raised, cache prerequisites completed), `requirements()`, `stage(stage, flags)` (this quest's row,
published as login does), `questRow(key, stage, flags)` (any quest), `setPrerequisitesComplete(keys...)`,
`setPrerequisiteComplete(key, stage, flags)` (an explicit finished row), `stoodIn()`, `mark()`; static
`finishedRow(key)` and `rewardsOwed(player, key)` (what the prerequisite helpers write and check).

**Inputs**: `tick(n)`, `walkTo(x, y)` (opcode 88, routed like `Native950Session.route`), `walkAway()` (a real walk 1-4
tiles), `npc(n, "label")`, `npcAs(n, option)`, `open(n)`, `talk(n, choices...)`, `dialogue(choices...)` (Integer row
or String label per menu; stops at a menu when choices run out), `cont()`, `choose(rowOrLabel)`, `object(o, "label")`,
`objectAs(o, option, drawnId)`, `item(id, "label")`, `equip(id)`, `worn(id, "label")`, `use(item, targetItem)`,
`use(item, object)`, `use(item, npc)`, `pickup(id)`, `tryPickup(id)`, `button(iface, comp, option, slot, item)`, `respond(iface, comp,
slot)` (opcode 101 with a slot), `amount(n)` (opcode 120), `text("...")` (opcode 17), `closeModal()`, `kill(npc)`,
`lamp(lampId, skill)` (the 1263 lamp table), `replay()`, `rawChoose(row)`, `withController(c, run)`,
`vetoAdds(run)`, `vetoDeletes(run)`.

**Expectations**: `check(ok, why)`, `expectFails(what, body)`, `expectStage(stage[, flags])`, `expectStatus(s)`,
`expectQuestVars()`, `expectVar(varp, v)`, `expectVarbit(varbit, v)`, `expectItem(id, n)` (backpack),
`expectBanked(id, n)`, `expectWorn(id)`, `expectNotWorn(id)`, `expectOwned(id, n)` (backpack + worn + bank),
`expectXp(skill, gained)`, `expectNoReward()`, `expectMessage(text)`, `expectChat(lines...)`, `expectNoChat(text)`,
`expectLine(text)`, `expectTranscript(lines...)`, `expectNoLine(text)`, `expectText(iface, comp, text)`,
`expectFace(iface)`, `expectMenu(labels...)`, `expectNoDialogue()`, `expectRejected()`, `expectRejected(refusalLine)`, `expectAccepted()`,
`expectOpened(root, host, iface)`, `expectAudio(archive)`, `expectVisible(npc, drawn)`,
`expectNpcVisible(viewer, npc, drawn)`, `expectForm(object, id)`, `expectNpcForm(npc, id)`,
`expectCompleted(qpBefore, rewardLines)`, `expectRequirementRefusal()`, `expectMalformedRows(rows...)`, `relog()`.

**Reading state**: `p()`, `stage()`, `flags()`, `status()`, `questPoints()`, `questVar()`, `wireVarp(id)`,
`wireVarbit(id)`, `clientForm(o)`, `clientNpcForm(n)`, `npcOptions(n)`, `menu()`, `transcript()`, `chat()`,
`chatSinceStep()`, `rejections()`, `decoded()`, `banked(id)`, `wornSlot(id)`, `groundGainsSinceMark()`. `k.f` is the raw fixture (escape hatch for
setup the kit does not wrap; never use it to perform a quest step).

## 5. Gotchas

1. **The test is the clock.** Nothing moves unless the test ticks. `tick` and the settle ticks run the player's tick
   (input, movement, scheduler tasks, private quest NPCs) but move no NPC; world NPCs move (wander, chase) and the native
   combat owner runs only inside `kill`, in `Native950World.worldTick`'s phase order. `Player.lock` and the completion
   screen's close grace (1500 ms) are wall clock: close screen 859 with its Continue button (`expectCompleted` does),
   not `closeModal()`.
2. **Two ticks after a server-side backpack change** before that slot is clicked (`give`/`take`/`fill` do it). A raw
   `k.f.give` followed by a click is refused "That item has changed" - the self-test proves that refusal.
3. **Multilocs and multi-NPCs**: `object(o, label)` and `npc(n, label)` click the form the client draws, derived from
   the wire. Test the stale or forged form with `objectAs(o, option, staleId).expectRejected()`: it is sent from beside
   `o` on its plane, then follow it with the right form from the same place (`object(o, "Search")`) as the positive
   control. Never send a forged click from wherever the player happens to stand (gotcha 16).
4. **Transcript lines are whole pages.** `expectTranscript("me: You said something")` fails when the page is
   "Hello again. You said something ..." - the prefix belongs to the page start. Use a substring without the prefix, or
   the page's real first words.
5. **Step scoping**: assert chat/dialogue/mounts before the next world input. `expectCompleted` must run in the step
   that completed the quest (usually right after the `talk`).
6. **Private NPCs retire on relog** (`relog()` calls `Native950QuestNpcs.onLogout`); re-summon them afterwards.
7. **`populate()` takes your own populator**, not the global `Native950QuestHooks.populateRegion`: the global hook
   also places other quests' NPCs in the same regions, so your expected count would change whenever another quest
   lands. Standing NPCs are proved with `liveWorld` + `expectPlacedOnce`.
8. **`liveWorld`** turns on data spawns and the live launcher's city overlays for the whole process and runs
   `Native950World`'s own region drain (every populator, the id-validity gate). The first call loads the spawn file
   and the id-validity table; the self-test, which calls it once for two Lumbridge regions, runs in 10 s in all.
   NPCs in the spawn file whose id the validity table refuses are not placed (the log names them) - exactly as live.
9. **Prerequisites are finished rows, not {completed, 0}**: `setPrerequisitesComplete` writes the row of a character
   who finished the quest and collected everything it hands out, then requires status 2 and no reward owed. At
   {completed, 0} five of the nine existing quests still pay out: Vampyre Slayer (lamp), Goblin Diplomacy (gold bar +
   lamp), The Restless Ghost (lamp + five ancient bones), Ernest the Chicken (3,000 coins, feathers, eggs) and Sheep
   Shearer (Fred's 1,940 coins) - `tools/quests100/KitPrereqProbe.java` shows each row both ways by running the
   quest's own claim. The kit's rows: those five at their rewarded rows (VS 3/1, GD 6/15 = rewarded + the three
   once-only crates, RG 5/1, Ernest 3/2, Sheep 21/1), the other four at {completed, 0}; a foundation module's own
   `completedState()` (a `Native950QuestBase` writes {completed, DELIVERED}), checked with
   `Native950QuestRewards.owed`; a module's `devComplete(Player)` when it names no row (the foundation's housing
   tutorial adapter). An implemented quest with none of these fails loudly: stage it with
   `setPrerequisiteComplete(key, stage, flags)`. A key the build does not implement gets a test-only stand-in at
   {completed, 0} that counts its cache quest points, so the requirement gate and QP totals behave as for a real
   player; `stoodIn()` lists them.
10. **Multi-variable quests**: `expectStage` then checks every cache variable on the wire equals the server's value;
    assert each meaningful varbit with `expectVarbit`.
11. **Malformed rows** are expected to follow the shared policy (`Native950QuestStates`): in progress, never complete,
    start refused, published as the cache started value, preserved across a relog.
12. **`kill(npc)` heals the player every tick**: it proves routing and kill credit through the native combat owner
    (`Native950MeleeCombat` rewards), not survival. Drops appear at death; pick them up with `pickup(id)`. The NPC must
    already be registered with the combat owner by whatever placed it (your populator, `liveWorld`, `spawn`, your
    quest's private-NPC summon): `kill` never registers it, so a boss your quest places in a way the world refuses to
    fight ("Combat is not available for that creature yet") fails the kill, as it would live.
13. **Viewers** are only synced, not ticked; use them for visibility (`expectNpcVisible`) and per-player state checks.
14. **Router gaps the kit exposes (not kit bugs)**: NPC option 6 (Examine) works for authored/private NPCs
    (diagnostic definitions) but ordinary `spawns.json` NPCs fall to the 910 handler, which refuses; object option 6
    is refused "That object action is not available yet"; worn options other than Remove (plus the Pernix quiver and
    skillcape perks) are refused "That equipment action is not available here"; spells on NPCs/objects are not routed
    (understand/TESTING.md 8.5); typed amounts/text reach only the existing prompt owners (bank, pouch, GE, trade,
    housing, notes, grouping). A quest that needs one of these needs router work first - report it, do not fake it.
15. **Counts**: `checks` counts every expectation; relog and `expectNoReward` fold per-skill/per-slot comparisons into
    single checks, so the number reflects distinct facts.
16. **A refusal proves only that something refused.** `expectRejected()` checks the router's refused-input counter,
    not the reason. The router refuses a click on a tile where it finds no object with the same generic line it uses
    for an unported option, so an out-of-place forged input "passes" whatever the quest does. The kit sends forged
    NPC/object inputs from beside the target (see gotcha 3); still pair each forged/stale input with a positive control
    from the same place, or name the refusal with `expectRejected("...")` when the line is specific to the check.

## 6. Checklist before you commit a quest acceptance

* Every quick-guide step appears as a real input in wiki order, followed by `expectStage` (and `relog()` per stage).
* At least one `expectFails` negative control (a skipped step must not read as done).
* Refusals are asserted (`expectRejected()` or `expectRejected("exact refusal line")`) and followed by an unchanged
  stage/items check; every forged/stale input has an in-reach positive control (gotcha 16).
* `expectCompleted(qp, exact wiki reward lines)`, then rewards, then `relog().expectVar(1297, ...)`.
* `expectMalformedRows(...)` with rows just outside every legal stage/flag combination.
* `k.summary(...)` says in one sentence what passed; the PASS line is what the report quotes.
