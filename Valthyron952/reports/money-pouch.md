# Money pouch — the coin "Add to pouch" and "Add X to pouch" backpack options

Branch `feature/money-pouch`, worktree `temp/skills4/wt/moneypouch`, based on scratch-repo
`master` = `f7832d0`.

> **Sections 1–13 are the first round.** A second round (branch `feature/money-pouch-ui`,
> worktree `temp/skills4/wt/pouchui`, based on `master` = `e3b4043`) fixed the two things that round
> left broken in the live client: the always-visible pouch counter under the backpack, and the pouch
> button, which sent no packet at all. **Section 14 is that round, and it corrects §5** — the claim
> there that nothing in this client transmits container 623 is wrong, and the scan it rested on was
> not able to see the answer.

## 1. The bug

Coins (item 995) carry `Add to pouch` at cache option 1 and `Add X to pouch` at cache option 2.
`Native950Interactions.backpack(...)` dispatches on the item's cache option **string**, and had
branches for `Drop`, `Destroy`, `Light`, `Eat`, `Bury`, `Scatter`, `Empty`, `Clean`, `Loot`,
`Release`, `Lay`, `Craft` and the toolbelt/ore-box/geode/familiar families — but none for either
pouch caption, so the click fell off the end of the chain into

```
reject("The " + itemOption + " action for " + item.name + " has not been ported yet");
```

Reproduced on the pre-fix build; see §8.

## 2. Retail behaviour (RS3 wiki)

Sources fetched with `s4_wiki moneypouch "<page>"` and cached under
`temp/skills4/wiki/moneypouch/`.

| Fact | Value | Source |
|---|---|---|
| What the pouch holds | coins only; "a storage area for coins … functions as an additional inventory slot purely for coins" | [Money pouch](https://runescape.wiki/w/Money_pouch) |
| Maximum | **2,147,483,649,147,483,647** (2.1 quintillion) | [Money pouch](https://runescape.wiki/w/Money_pouch) ("A maximum of 2,147,483,649,147,483,647 (2.1 quintillion) coins can be stored") |
| Before 12 June 2023 | 2,147,483,647 | [Money pouch](https://runescape.wiki/w/Money_pouch) update history, *Max Cash Update & Community Hit List: First Strike*, 12 June 2023 |
| At the ceiling | **partial move, not a refusal**: "If the maximum storage for the pouch has been reached, any additional coins will be placed in the player's inventory." | [Money pouch](https://runescape.wiki/w/Money_pouch) |
| Coin item options | 995 "Coins": `Add to pouch, Add X to pouch`; 54830 "Coins" (1B coin, released 12 June 2023, value 1e9): `Add to pouch` only | [Coins](https://runescape.wiki/w/Coins) infobox `options`/`options2`, `id`/`id2` |
| Coins destroy option | `Drop`; kept on death `always` | [Coins](https://runescape.wiki/w/Coins) infobox |
| Controller restriction | "Money **can not** be added to the pouch while the player opts-in PvP in the Wilderness" | [Money pouch](https://runescape.wiki/w/Money_pouch) |

Not implemented (retail systems out of reach here, flagged not built): trading/Grand Exchange/shop
payment from the pouch, the pouch's own right-click menu (Price checker / Examine / Withdraw), bank
PIN protection, keep-on-death, and the drag-an-item-onto-the-pouch High Level Alchemy shortcut.

## 3. Cache evidence (950)

`tools/MoneyPouchProbe.java`, run with `s4_probe moneypouch …`:

```
item 995   Coins  stackable=true  category=0  6799=0  4840=0  cert=-1:-1
           inv=[Add to pouch, Add X to pouch, null, null, drop]  ground=[null, null, take, null, null]
item 54830 Coins  stackable=true  inv=[Add to pouch, null, null, null, drop]
```

* `Native950InventoryMenu.usesOrdinaryOperations(995)` is true (category 0, params 6799/4840 both
  0, not in the specialised-menu ID list), and `ordinaryCacheOption` maps UI operation 1 → cache
  option 1 and operation 2 → cache option 2. So the two clicks the client sends are backpack
  operations 1 and 2 on `1473:5`, which reach the wire as opcodes **18** and **122**.
* `tools/PouchOptionScan.java` scanned all 63,414 decodable item definitions: **66** items carry an
  "Add…pouch" caption. 64 of them say *"Add to currency pouch"* / *"Add to Currency Pouch"* — a
  different system (event currencies) that this feature deliberately does not touch. Only **995**
  and **54830** carry the money-pouch caption `Add to pouch`, exactly matching the wiki.

## 4. What was implemented

### `Native950MoneyPouch` (new, `game/com/rs/game/player/client/`)

Owns the whole feature. `offer(player, containers, slot, expectedId, clickedOption)` validates at
click time and captures the clicked `Item` **object identity** (not just its id); `add(player,
containers, plan, requested)` re-validates everything and commits.

* Option 1 commits immediately with `requested = plan.held` (the whole clicked stack).
* Option 2 opens the quantity prompt and commits with the typed number.
* Moved = `min(requested, the stack, the room left)`.
* The removal goes through **`Native950Skilling.exchangeSlot(player, slot, 995, moved, new Item[0])`**
  — the shared atomic slot exchange (the same one `Native950Familiars` and `Native950Toolbelt` use).
  It re-checks the slot, identity, quantity, the ordinary-resource rule and the controller's
  `canDeleteInventoryItem` veto, and either removes exactly `moved` coins or changes nothing.
  There is no `items.set(...)` anywhere in this feature.
* `Player.money` is credited **only after** that exchange returns true, so a refused exchange
  leaves both sides untouched: coins can be neither duplicated nor lost.

### Routing (`Native950Interactions`)

One new branch in `backpack(...)`, immediately after `String itemOption = item.option(cacheOption);`:

```java
if (pouchOption(action, itemOption)) return;
```

`pouchOption` deliberately does **not** call `walking()`. Moving coins into the pouch is an instant
backpack operation like Eat or Add-to-toolbelt, not a new action, so it must not cancel the
player's route or close the very panel whose money-pouch field is about to be refreshed. (It did
call `walking()` in the first draft; that closed the Hero Summary and the readout assertion caught
it.) Opening the quantity prompt calls `cancelDialogue()`, exactly as `beginBankQuantity` does.

### The quantity prompt (`Native950QuantityInput`)

A new `Kind.POUCH` on the existing, cache-pinned adapter:

* `beginPouch(epoch, slot, claimedItem, inventorySnapshot)` — the state it locks is the **backpack**
  snapshot, not the bank's; the stock arithmetic is `WITHDRAW`'s (the clicked slot's stack).
* `promptPackets()` titles it "How many coins would you like to add?". *Local string:* the cache
  supplies the input frame but not this caption (script 17396 takes the title from the server), and
  the wiki does not publish the exact retail wording, so this is written here — the same honesty
  note `Native950InventoryDestroy.QUESTION` carries.
* `Native950Interactions.quantity(...)` branches to `pouchQuantity(...)` before the bank gate, and
  `afterMovement`'s `if (quantityInput.active() && !bankAvailable()) cancelQuantity();` now picks
  `pouchQuantityAvailable()` for a POUCH request (otherwise the pouch prompt would be cancelled one
  tick later for the crime of having no bank open).

`pouchQuantityAvailable()` requires: a live plan, `pouchAvailable()` (no bank, not locked, not
dead, no force movement/teleport), no walk steps, the same tile the prompt opened on, and the
anchor slot still holding the captured stack.

## 5. Display — how the pouch value reaches the client

> **CORRECTED BY §14.** The conclusion below — that 1446:22 is the only money-pouch readout this
> client has, and that container 623 reaches nothing — is **wrong**. Seven components transmit 623,
> including the counter under the backpack. The scan that produced this section could not see them:
> it called `IComponentDefinitions.getInterface`, which throws for every component whose format byte
> is not 255, i.e. for every 950-format group, and the probe caught the throw and skipped the group.
> The rest of this section is left as written so the mistake and its cause stay on the record.

**Answer: `IF_SETTEXT` on interface `1446:22`, written by `Native950Quests.renderHeroSummary()`.**
That is the "MoneyPouch … feedback corrected" in `HANDOFF-950.md`, and it is the *only* money-pouch
readout bound in this port. The feature drives that same field through a new
`Native950Quests.refreshMoneyPouch()` (a two-line addition) rather than adding a parallel
mechanism; the backpack itself is republished by the existing `observeInventory()`.

Evidence for "only":

* The 910 `MoneyPouch.refresh()` pushes `sendItems(623, …)` + `sendExecuteScript(5559, …)`, and
  `Player.refreshMoneyPouch()` pushes `sendRunScript(5560, …)`. `tools/MoneyPouchContainerProbe.java`
  decoded every if3 component in the cache's 1,947 interface groups and found containers
  `{93, 94, 95, 221, 222}` transmitted and **no component transmitting container 623**, so the 910
  container update reaches nothing in this client. (Caveat, stated honestly: this loader only
  decodes if3 components — 3,921 of them — and rejects 100,364 legacy-header component files, so
  the scan is a lower bound, not a proof.)
* `tools/MoneyPouchUiProbe.java` found **no** authored component text, name, pauseText, targetVerb
  or op anywhere in the cache mentioning "pouch" or "price checker": the retail pouch HUD's
  captions are supplied by CS2, not authored, so there is nothing to bind by string search.
* Grepping the whole engine, `getMoneyPouchValue()` reaches the 950 wire in exactly one place:
  `Native950Quests.moneyPouchSummary()` → `interfaceText(1446, 22, …)`.

**Gap (flagged, not built):** the always-visible backpack-pane pouch counter that retail shows under
the inventory is not bound in this port. Binding it needs the CS2 evidence for the HUD's pouch
component, which nothing in `resources/native950/ui-bindings-950.json` or `protocol-analysis/`
currently supplies. Until then the authoritative feedback is the Hero Summary field plus the chat
message (`"1,500 coins have been added to your money pouch."`), which is the 910 engine's own
wording.

## 6. `redirectPouchCoins` — what it was for, and staying consistent with it

`Native950Interactions.redirectPouchCoins(int pouchBefore)` serves the **opposite** direction. The
910 `Bank.withdrawItem` routes withdrawn coins straight into the money pouch, but the verified
947/950 bank open recipe promises coins to the backpack (varbit 45158 = 1). So after every bank
transfer the method measures what the 910 bank pouched, **puts the pouch total back**, and moves
those coins into the real inventory instead; if the inventory will not take them it restores the
pouch total rather than losing them.

The accounting rule it establishes — `Player.money` is the single source of truth for the pouch, and
it is adjusted directly rather than through `MoneyPouch.addMoney` — is the rule this feature
follows. `Native950MoneyPouch` never calls `MoneyPouch.addMoney/addMoneyMisc`: those emit 910
packets (`sendRunScript(5561, …)`, container 623) that reach nothing here, and would double-report.
`MoneyPouch.setTotal`/`getTotal` themselves just delegate to `Player.setMoneyPouchValue` /
`getMoneyPouchValue`, which is what this code calls (and which cannot NPE when `player.pouch` has
not been constructed yet). The one 910 gate that *is* preserved is
`player.getControlerManager().processMoneyPouch()`, the hook `MoneyPouch.addMoney` consults and the
engine's expression of the wiki's Wilderness-PvP restriction.

## 7. Persistence

**Before this branch the pouch total did not persist at all.** `Player.money` has no representation
in `Native950Save` (sections POSITION, BACKPACK, BANK, EQUIPMENT, KIT, SKILLS, VITALS, SETTINGS,
APPEARANCE, IDENTITY, SKILL_PROGRESS) and `Native950PlayerBinder.capture/restore` never touched it.
Shipping "Add to pouch" on top of that would have made the option **destroy the player's coins at
logout**, which is exactly the failure mode the quality bar forbids — so this is reported loudly
rather than left silent, and fixed through the documented mechanism.

Added, per the agent brief's rule for new persistent state, as a block at the **very end** of the
version-5 section, inside `Native950SkillProgress.V5` after Slayer:

```
s32 moneyPouch      coins held in the money pouch, 0 .. Integer.MAX_VALUE
```

* Bounded by `Native950MoneyPouch.validateSaved` (negative → 0); a corrupted value loses the pouch
  alone and keeps every other field, which is the section's documented field-granular policy.
* `capture` → `Native950MoneyPouch.snapshot(p)`; `restore` → `Native950MoneyPouch.restore(p, v)`.
* **Nothing before it moved.** An EMPTY profile goes from 1,075 to 1,079 bytes; the documented
  forward-computed offsets (research byte 793, toolbelt length 804, F1..F4 and V1..V4) are
  unchanged, and `Native950SkillProgressTest.versionFiveBlocksSitAtTheDocumentedOffsets` was
  extended with `V5_MONEY_POUCH = V5_SLAYER + 5` to assert exactly that.
* Versions 1–4 still decode with the pouch defaulting to 0
  (`versionFourSavesStillDecodeWithEveryVersionFiveFieldDefaulted` still passes).

`temp/skills4/SCHEMA-V5.md` should gain this row at merge time; the Java comment above `encode()`
already describes it.

## 8. Test gap — the new assertions fail on the pre-fix build

`tools/PreFixMoneyPouchProbe.java` names no class the fix introduced, so it compiles against
`master` (`f7832d0`). It drives the *same* transports the acceptance drives — client opcode **18**
(backpack operation 1), **122** (operation 2) and **120** (COUNT_DIALOGUE), all composed as bytes
and pushed through the real encrypted transport and the real decoder — and checks the acceptance's
three headline claims.

```
$ s4_compile moneypouch-base                 # worktree at master f7832d0, 899 client classes
$ s4_probe moneypouch-base tools/PreFixMoneyPouchProbe.java com.rs.game.player.client.PreFixMoneyPouchProbe
[Valthyron952] Interaction rejected: The Add to pouch action for Coins has not been ported yet
[Valthyron952] Interaction rejected: The Add X to pouch action for Coins has not been ported yet
PRE-FIX failures: 5
  FAIL Add to pouch left coins in the backpack
  FAIL Pouch total is 0, expected 1500
  FAIL The verified numeric input 1469 was not opened
  FAIL Typed 250 but the pouch holds 0
  FAIL The remainder of the stack is wrong: 900
GAP CONFIRMED: every money-pouch claim fails on the pre-fix build
```

This is the check the first Destroy acceptance missed: it simulated a click the real client never
sends. Every input in both the probe and the acceptance is real client bytes; none of them is
constructed at the action level.

## 9. Safety

| Risk | Handling |
|---|---|
| Stale slot | `Native950ActionRouter.exactClaim` at the top of `backpack(...)`, then `offer()` re-reads the slot, then `add()` requires `player.getInventory().items.get(slot) == plan.source` (object identity, not id) at commit time. Verified: a slot refilled with an equal-but-different 400-coin stack while the prompt is open moves nothing. |
| Forged slot / id | A slot that never held the claimed item, and the right slot with the wrong claimed id, are both rejected before any transaction ("The item in that slot has changed"). |
| Non-coin item | `offer()` refuses any id but 995. The 1B coin 54830 — which carries the *same* `Add to pouch` caption — is recognised and refused with its own reason, rather than being credited at one coin apiece. Bones clicked at operation 1 still bury and never touch the pouch. |
| Caption forgery | The caption must be one this cache authors on the item (`carriesOption`), so a renamed or reordered coin definition refuses instead of moving a stack by string alone. |
| Pouch limit | Partial move, as retail: `moved = min(requested, stack, room)`, the remainder stays in the backpack, and the player is told ("Your money pouch is full. 90 coins stay in your backpack."). A full pouch refuses both options at click time and the quantity prompt does not even open. `room()` uses long arithmetic and clamps a corrupted negative total, so it can never overflow or exceed the ceiling. |
| Duplication / loss | The pouch is credited only after `exchangeSlot` commits; if the exchange refuses, nothing is removed and nothing is credited. No rollback path exists because no state is written before the removal succeeds. |
| Quantity replies | 0, negative and "no prompt open" are all inert; an oversized reply caps at the clicked stack (650, not the typed 1,000,000), and the capacity callback caps again at the pouch room. |
| Cancellation | Walking away, changing tile, locking, dying, teleporting, force movement, opening the bank, or the slot losing its stack all cancel the pending prompt on the next tick; a reply after that moves nothing. |
| Controller | `processMoneyPouch()` is consulted both at offer and at commit; `canDeleteInventoryItem` is enforced inside `exchangeSlot`. |

## 10. Cache pins

`resources/native950/money-pouch-950.properties` (new file, this feature's own):

```
19.3.227  = 628c2fd1154e10ed7eb2cda75f31d9736d12636269323e6adab292bbffac45ff   item 995 Coins
3.1446.0  = f2ecc88d2fa05159cf24e2dcb5fc34dbb292dc87b1fbf61bd4287d85de2b67ff   Hero Summary root
3.1446.22 = 8edc14cf7551d1e14f8c9ddcd541c8491242283a54c5fee33cd4b247c6f7c4b8   the pouch readout
```

Generated by `tools/MoneyPouchPinProbe.java`, verified by
`Native950MoneyPouch.verifyCacheBindings()` through `NativeCacheVerification.requireBinding` (so it
obeys `-Dvalthyron.native.verifyCache`), and reached at startup from
`com.rs.tools.modern.Native950CachePreflight`. The numeric input's own group (3/1477/747, 3/1418/*,
3/1469/*, script 17396…) is already pinned by `Native950QuantityInput.verify()`, which the same
preflight runs; this feature adds no second copy of those pins. The 995 hash agrees with the copy
`destroy-option-950.properties` already holds for the same file, which is a useful cross-check;
that file was not edited.

## 11. Local approximations and known gaps

1. **The ceiling is 2,147,483,647, not retail's 2,147,483,649,147,483,647.** `Player.money` is an
   `int`, and so is `Item.amount`, so a single coin stack cannot exceed 2^31−1 either. Widening the
   pouch to a `long` would touch `Player`, `MoneyPouch`, `Bank`, `DuelArena`, the shops and every
   `getMoneyPouchValue()` caller, which is far outside this feature. Recorded, not approximated
   silently; the acceptance's LIMIT line says so too.
2. **Item 54830 (the 1B coin) is refused.** Retail admits it to the pouch at 1,000,000,000 coins
   each; with an int pouch only two would ever fit, so accepting it would produce partial moves
   retail never performs. It is refused with its own message rather than treated as one coin.
3. **The quantity prompt title is a local string** (see §4).
4. **No always-visible pouch HUD counter** (see §5) and none of the retail pouch right-click menu,
   trading/GE/shop payment, bank-PIN protection or keep-on-death behaviour.
5. **"Add to pouch" moves the clicked slot's stack**, not every coin stack in the backpack. Coins
   are stackable and always merge, so a second stack cannot normally exist; if one did (only
   possible by direct container manipulation) a second click moves it.

## 12. Commands and results

```
s4_compile moneypouch                                           -> exit 0, no diagnostics
s4_run moneypouch com.rs.game.player.client.Native950MoneyPouchAcceptance
  PASS: cache fixtures - 995 "Coins" option1 "Add to pouch", option2 "Add X to pouch";
        54830 carries "Add to pouch" only
  PASS: option 1 moved the whole 1,500-coin stack, emptied the slot and republished the backpack
  PASS: option 2 opened the verified numeric input and a typed 250 moved exactly 250 coins,
        leaving 650 in the slot
  PASS: a reply with no prompt, a zero, a negative and an oversized reply each behaved
  PASS: a forged slot, a forged item id and a replaced stack each moved nothing
  PASS: the 1B coin, a forged non-coin offer and an ordinary non-coin click were all refused
  PASS: the ceiling moved only the 10 coins that fit, left 90 behind and said so;
        a full pouch refuses both options
  PASS: walking away cancelled the prompt and a later reply was inert
  PASS: the emitted money-pouch readout 1446:22 carried "235,567" immediately after the add
  PASS: 254 parsed encrypted 950 frames
s4_test moneypouch Native950MoneyPouchTest                      -> OK (8 tests)
s4_test moneypouch Native950QuantityInputTest Native950MiningDataTest
        Native950PrayerTablesTest                               -> OK (48 tests)
JUnitCore modern947.Native950SkillProgressTest
          modern947.Native950SaveStoreTest                      -> OK (45 tests)
s4_run moneypouch com.rs.tools.modern.Native950CachePreflight   -> PASS
s4_run moneypouch com.rs.game.player.client.Native950RewardsAcceptance   -> PASS
s4_run moneypouch com.rs.game.player.client.Native950BankAcceptance      -> PASS
s4_run moneypouch com.rs.game.player.client.Native950DestroyAcceptance   -> PASS
s4_run moneypouch com.rs.game.player.client.Native950QuestsAcceptance    -> PASS
check-eol.sh (BASE=f7832d0, branch feature/money-pouch)          -> 0 rewritten file(s) found
```

`modern947.Native950ClassScanTest.getClassesLoadsEveryScannedNameOnce` fails ("duplicate class from
the directory and jar passes"), and fails identically on the unmodified `f7832d0` baseline build —
pre-existing, caused by the deployed `Valthyron952/build/classes` being on `runtime-classpath.txt`
alongside the `out/<skill>` tree. Not touched by this branch.

## 13. Files

New:
* `game/com/rs/game/player/client/Native950MoneyPouch.java`
* `game/com/rs/game/player/client/Native950MoneyPouchAcceptance.java`
* `resources/native950/money-pouch-950.properties`
* `tests/modern947/Native950MoneyPouchTest.java`
* `tools/MoneyPouchProbe.java`, `tools/MoneyPouchUiProbe.java`,
  `tools/MoneyPouchContainerProbe.java`, `tools/MoneyPouchPinProbe.java`,
  `tools/PouchOptionScan.java`, `tools/BackpackPanelProbe.java`,
  `tools/PreFixMoneyPouchProbe.java`

Edited (minimal, local):
* `game/com/rs/game/player/client/Native950Interactions.java` — one dispatch line in `backpack`,
  `pouchOption` / `pouchQuantity` / `commitPouch` / `pouchQuantityAvailable`, a POUCH branch in
  `quantity`, a POUCH clause in `afterMovement`, `pouchPlan = null` in `cancelQuantity`, two new
  fields, and `quests` promoted from a constructor local to a field.
* `game/com/rs/game/player/client/Native950QuantityInput.java` — `Kind.POUCH`, `beginPouch`, the
  prompt title.
* `game/com/rs/game/player/client/Native950Quests.java` — `refreshMoneyPouch()`, `isSummaryOpen()`.
* `game/com/rs/game/player/client/Native950SkillProgress.java` — the version-5 `moneyPouch` field
  (declaration, setter, copy, capture, restore, encode, decode, accessor) and the layout comment.
* `game/com/rs/tools/modern/Native950CachePreflight.java` — one `verifyCacheBindings()` line.
* `tests/modern947/Native950SkillProgressTest.java` — `V5_MONEY_POUCH` and one assertion.

---

# 14. Second round — the backpack counter and the pouch button

Branch `feature/money-pouch-ui`, worktree `temp/skills4/wt/pouchui`, based on scratch-repo
`master` = `e3b4043`.

Two live bugs, found on the running client after round 1 shipped. Adding coins worked and the
server logged `Money pouch add item=995 amount=2000 slot=11 total=0->2000`, but:

1. the always-visible coin counter under the backpack still read **0**;
2. clicking the money-pouch button below the inventory sent **no packet at all** — the server log
   shows the `1473:5` add click and then nothing for the button, so the client did not treat it as
   clickable. Withdrawal did not exist.

## 14.1 The scan that had to be redone first

Round 1's `tools/MoneyPouchUiProbe.java` and `tools/MoneyPouchContainerProbe.java` both reached the
cache through `IComponentDefinitions.getInterface(group)`, which begins

```java
if (data[0] != -1) throw new IllegalStateException("if1");
```

— it refuses every component whose format byte is not 255. The 950 cache ships formats 3, 4, 5, 6,
9 and 11; only 3,921 of its 104,285 components are format 255. Both probes caught the throw and
`continue`d, so they searched almost nothing and their two negative findings ("no component mentions
the pouch", "no component transmits 623") proved nothing.

`tools/PouchPanelProbe.java`, `tools/PouchSurfaceScan.java`, `tools/PouchComponentProbe.java` and
`tools/PouchContainerScan.java` redo it over raw bytes, with the same backwards-from-the-tail parse
`tools/DestroyEventMaskProbe.java` established, extended forwards past the option run to reach the
params, the CS2 hooks and the transmit lists.

**Calibration** (`PouchContainerScan`, every component in the cache; a parse is accepted only when
exactly one hook-slot count makes the walk land on EOF, and a component two counts can both explain
is reported as ambiguous rather than believed):

```
format 3         seen=1488    unique=1484    ambiguous=0  noAnchor=4     99.73%  hookSlots=21
format 4         seen=43933   unique=43914   ambiguous=0  noAnchor=9     99.96%  hookSlots=21
format 5         seen=8558    unique=8516    ambiguous=0  noAnchor=13    99.51%  hookSlots=21
format 6         seen=2599    unique=2587    ambiguous=0  noAnchor=0     99.54%  hookSlots=24
format 9         seen=6709    unique=6706    ambiguous=0  noAnchor=0     99.96%  hookSlots=25
format 11        seen=37077   unique=36987   ambiguous=1  noAnchor=0     99.76%  hookSlots=25
format -1 (255)  seen=3921    unique=0       ambiguous=0  noAnchor=3188   0.00%
```

Formats 3/4/5 carry the 910 reader's 21 hook slots; 6 carries 24 and 9/11 carry 25, then the five
transmit lists. One component in the whole cache is ambiguous. The legacy if1 components have no
such run at all, which is why they have no anchor. That ~99.8% exact-EOF rate is the evidence the
layout used below is the real one.

## 14.2 Bug 1 — the counter is container 623, and the port never sent it

```
$ s4_probe pouchui tools/PouchContainerScan.java com.rs.game.player.client.PouchContainerScan 623
container 623 transmitted by 517:18   invTransmitList=[623]  onInvTransmit=[14425]
container 623 transmitted by 1446:22  invTransmitList=[623]  onInvTransmit=[8276, <self>]
container 623 transmitted by 1473:9   invTransmitList=[623]  onInvTransmit=[11047]  varpTransmitList=[5987]
container 623 transmitted by 1474:12  invTransmitList=[623]  onInvTransmit=[11047]  varpTransmitList=[5987]
container 623 transmitted by 1666:0   invTransmitList=[623]  onInvTransmit=[11047]
container 623 transmitted by 1666:1   invTransmitList=[623]  onInvTransmit=[11047]
container 623 transmitted by 1920:10  invTransmitList=[623]  onInvTransmit=[11047]
```

**`1473:9` is the counter.** It is the icon strip under the backpack — the same component
`Native950InventionUi` already drives, recorded in `HANDOFF-950.md` as "backpack 1473:9 uses
enum 5134/type 2 -> enum 5136/row 0 -> DB row 1012" — and the client redraws it (script 11047)
whenever container **623** changes. 623 is exactly the container the 910 `MoneyPouch.refresh()`
writes (`sendItems(623, new Item[]{ new Item(995, total) })`); this port simply never put it on the
950 wire, so the client's own copy stayed empty and the readout stayed at 0 whatever the pouch held.

Note what else is in that list: **1446:22, the Hero Summary field round 1 drives by `IF_SETTEXT`,
transmits 623 too.** So the container update is a second, cache-native path to the field that
already worked; section 4's `IF_SETTEXT` is kept and this is added alongside it, never instead of it.
1474:12 is the Loadout page's copy of the strip and 1920:10 the legacy pouch plate — one container
update refreshes all of them, so they cost nothing extra.

`Native950MoneyPouchUi.counterPacket(total)` emits it. An empty pouch is sent as an **empty slot**
(item -1, amount 0), because `Native950Packets.inventoryFull` refuses a real item id with amount 0.

Driven from three places, so no source of a pouch change can leave the counter stale:

* `Native950Interactions.bootstrap()` — at login;
* `commitPouch` / `commitPouchWithdraw` — in the same tick as the transfer;
* `beginTick()` and `redirectPouchCoins` — `observeMoneyPouch()`, an int compare against the last
  published value, which catches drops, quest rewards and the 910 bank path this class does not own.

## 14.3 Bug 2 — what the cache authors on the button, and why it sent nothing

The pouch button is **an actor of that same `1473:9`**, not a component of its own. The strip is
built client-side from enum **5136**, one actor per row, each row a DB row in `2/41`:

```
$ s4_probe pouchui tools/PouchUiPinProbe.java com.rs.game.player.client.PouchUiPinProbe
  actor 0 row 1012 name=Invention Materials  ops=[1, Invention Materials]                    wireSlot(child 1)=1
  actor 1 row 1013 name=Currencies           ops=[0, Check Currency Pouch, 1, View All Currency] wireSlot=4097
  actor 2 row 1014 name=Wealth Evaluator     ops=[1, Wealth Evaluator]                       wireSlot=4353
  actor 3 row 6976 name=Toggle Dragging      ops=[1, Toggle]                                 wireSlot=4609
  actor 4 row 1015 name=Price Checker        ops=[1, Price Checker, 1, Examine Money Pouch,
                                                  1, Withdraw Money Pouch]                   wireSlot=4865
  actor 5 row 1016 name=                     ops=<none>                                      wireSlot=5121
```

Actor 3 is the padlock and actor 4 is the money pouch — which is exactly the row of icons the
player described ("alongside the lock and preset icons").

**What the cache authors on the component itself:**

```
1473:9  format=11 type=0 x=0 y=0 w=0 h=9 parent=7 hidden=false
        optionMask=0  opBase=<null>  ops=[]  pause=<null>
        onLoad=[16554, <self>, 2]  onVarpTransmit=[8679, 96534528]  onInvTransmit=[11047]
        varpTransmitList=[5987]  invTransmitList=[623]
```

`optionMask = 0`, no menu ops, **no pause text**. The ops live in the DB rows, and the event mask
that makes an actor submit a click is the server's to send. So this is the *opposite* of the Destroy
failure: there was no cache-authored mask for an `IF_SETEVENTS` to overwrite — there was never a
mask at all. `Native950InventionUi` armed exactly one slot,
`interfaceEvents(1473, 9, 1, 1, (1<<1)|(1<<21))`, the Invention actor. Every other actor on the
strip, the pouch included, was rendered and inert, which is precisely "no packet of any kind".

The fix is one more `IF_SETEVENTS` for the pouch actor, with **mask 14** = ops 1|2|3. No pause bit
(the cache asks for none here), and no drag bit (the wiki's drag-an-item-onto-the-pouch High Level
Alchemy shortcut is not ported).

### Which wire slot, and how sure

`protocol-analysis/toolbelt-950.md` records the packing from the NXT binary:

> Native constructor `0x1401d7ecd` reads actor+0x100/child+0x104 and packs positive actors as
> `((actor+15)<<8)|child`; `0x140269e4c` stores this at widget+0x1c. IFbutton `0x1401a9675` reads
> that field and passes it to writer `0x1401a9980`, which writes it as the final big-endian ushort.

The two strip bindings this port already ships are its fixed points, and between them they cover
both branches of the rule:

| binding | enum ordinal | actor | child | wire slot | source |
|---|---|---|---|---|---|
| Invention materials | 5136 ordinal 0 | 0 | 1 | **1** (actor 0 is not packed) | `HANDOFF-950.md`: "row0/child1 => slot1 ... Accept ONLY 1473:9/slot1" |
| Equipment tool belt | 5137 ordinal 2 | 2 | 1 | **4353** = ((2+15)<<8)\|1 | `Native950ToolbeltUi.isOpenRequest` |
| **Money pouch** | **5136 ordinal 4** | **4** | **1** | **4865** = ((4+15)<<8)\|1 | derived here |

Child 1 is the clickable background in both existing bindings (`HANDOFF-950.md`: "script 16557
mode 0 selects child1 (background) for 16563 operations; child2 is decorative").

`Native950MoneyPouchUi.slot()` does not hard-code 4865: it re-derives the actor by scanning enum
5136 for the row that authors the Withdraw caption, so a cache that reorders the strip moves the
binding with it, and a cache that drops the row arms nothing at all.

**Honest status: derived, not proven.** CS2 would settle it, and CS2 could not be made to settle it
here — the 947-era reader desynchronises on 950 scripts because the opcode numbering differs
(`tools/cs2_950_dis.py` solves script 16554's operand widths by search against its own declared
instruction count and finds twenty assignments that all fit; deriving the whole 950 opcode table is
a separate project). The consequence if the derivation is wrong is the safe one, and the same one
the player has today: the client is never told the icon is clickable, so it sends nothing, nothing
is withdrawn and nothing is lost. **To check it live:** click the pouch icon; a working binding logs
`[Valthyron952] Interface action 1473:9 option=3 slot=4865 item=-1`. If the menu appears but nothing
is logged, the actor number is wrong; if a line appears with a *different* slot, that number is the
answer and only `packSlot`'s inputs need to change.

## 14.4 Withdrawal — the option set, from the wiki and the cache

[Money pouch](https://runescape.wiki/w/Money_pouch), fetched to
`temp/skills4/wiki/pouchui/Money_pouch.wikitext`:

> There are three right-click options on the pouch:
> * Price checker (default) - brings up the price checker window ...
> * Examine money pouch - prints the amount of coins in the money pouch in the chat window.
> * Withdraw money pouch - opens a dialogue box that allows the player to enter the amount of money
>   they wish to withdraw from the pouch.

and

> There is no "Withdraw All" option in the money pouch. It is however possible to try to withdraw a
> larger number than what is in the pouch, and this way all coins are withdrawn.

The cache's DB row 1015 authors exactly those three captions, in that order. **The brief asked for
"Withdraw and Withdraw-X"; retail has neither pair — it has one `Withdraw money pouch` option that
*is* the quantity prompt**, and no Withdraw-All. That is what is implemented; inventing a fourth
option the cache does not author would have been an invented binding.

| op | caption | implemented as |
|---|---|---|
| 1 | Price Checker | refused with a reason — the price-checker window is not bound in this port. Flagged, not guessed. |
| 2 | Examine Money Pouch | a chat message with the exact total, in the 910 engine's own wording (`MoneyPouch.sendExamine`). |
| 3 | Withdraw Money Pouch | opens interface 1469 through `Native950QuantityInput` (new `Kind.POUCH_WITHDRAW`) and withdraws the reply. |

Also on the wiki and **not** implemented, flagged not built: the Price Checker window, the
drag-an-item-onto-the-pouch High Level Alchemy shortcut, the gold/red glow and the floating +/-
figure, the hover tooltip with the exact amount (strip children 13/14 of the legacy plate),
bank-PIN protection, and the Wealth Evaluator / Currency Pouch / Toggle Dragging actors that share
the strip.

## 14.5 Withdrawal correctness

`Native950MoneyPouch.withdraw(player, containers, requested)`:

* `moved = min(requested, the pouch total, the backpack's room for coins)`. `backpackRoom` is long
  arithmetic: the headroom of an existing 995 stack, or the whole int range when a slot is free, or
  0 — it cannot overflow and cannot be negative.
* **The backpack commits first.** The coins are added with `Native950Skilling.giveItem`, the shared
  all-or-nothing transaction that consults the controller's `canAddInventoryItem` and goes through
  `Native950Containers.receiveGroundItem`; the pouch is debited **only after** it returns true.
  There is no `items.set(...)` anywhere in this feature, and no path that can create or destroy a
  coin: a refused add leaves the pouch exactly as it was.
* **The pouch can never go negative.** `moved` is clamped to the total read in the same tick on the
  world thread, and `total()` already floors a corrupted negative field at 0.
* **A full backpack is a partial move with a message, not a silent loss.** The remainder stays in
  the pouch and the player is told: *"Your backpack is full. 995 coins stay in your money pouch."*
  A completely full backpack refuses at click time and the prompt does not open at all.
  `Native950QuantityInput.Accepted` gained a `requested` field for this: the capacity callback caps
  `amount`, so comparing against the capped value would have hidden every partial move — that bug
  was caught by the acceptance before this text was written.
* **Cancellation.** The reply is only honoured while `pouchWithdrawAvailable()` holds: a live
  POUCH_WITHDRAW request, `pouchAvailable()` (no bank open, not locked, not dead, no force movement,
  no pending teleport), no walk steps, the same tile the prompt opened on, and a pouch that still
  holds something. On top of that `consume()` compares the whole **backpack snapshot** the prompt
  locked, so a stack that changed under the prompt cancels it. `afterMovement` cancels the prompt on
  the next tick for any of those.
* **The quantity prompt is the verified one**, 1469 over `CountDialogueAction`, reached exactly as
  "Add X to pouch" reaches it — same `showQuantityPrompt`, same pins, same cancel packets.

## 14.6 Cache pins

`resources/native950/money-pouch-ui-950.properties` (new file), verified by
`Native950MoneyPouchUi.verifyCacheBindings()` through the shared `NativeCacheVerification` gate and
reached at startup from `com.rs.tools.modern.Native950CachePreflight`:

```
3.1473.9   = 81d30d654505ade03e70ed1a54d5538ea8ef215c1a1c89d893f342879284aa3d   the icon strip
3.1474.12  = 0b5eac2ff992e81cef2639ffac4ecd10a68d79d3fcaaf2039ab39dce7a422f5e   the Loadout copy
2.41.1015  = ca387b526da43eed68e4615c3156f1ee35250734daa09bbea25cc89ca4d2b0b8   the pouch DB row
17.20.16   = ba575430758e64550aebaecfa1d63899f5e26477bf1673d53b2b59b2fc1368c8   enum 5136
12.11047.0 = a40a883798a82bb96d574dac8e26ce9582010039eccfbac510cf0b74554241c7   the counter redraw
12.16554.0 = 163fc8c5e2a9dfbaa0b439acc5f5d4bdbf73330703bea865c2d635eb30c726db   the strip's onLoad
```

The 3/1473/9 and 12/16554/0 hashes agree with the copies `Native950InventionUi` already pins for the
same two files, which cross-checks both. `verifyCacheBindings()` additionally requires that enum
5136 still resolves the pouch actor to row 1015 and that the row still authors all three captions at
the option indexes this code routes — a hash match alone would not catch a reordered option list.

`resources/native950/ui-bindings-950.json` gains `icon_strip: 9` and its component hash under the
existing `backpack` entry, with a note naming both owners of the strip. The loader validates the new
component hash against the cache (`Native950Bindings.checkSha`, line 381) and still reports
*"loaded 9 slots, 12 interfaces, 108 vars, 138 scripts, 7 ops"*.

## 14.7 Test gap — the new assertions fail on the pre-fix build

`tools/PreFixMoneyPouchUiProbe.java` names no class and no constant the fix introduced, so it
compiles against `master` `e3b4043` unchanged. It drives the same real transports the acceptance
drives — client opcodes 18, 89 and 120, composed as bytes through the encrypted transport and the
real decoder — and checks the round's four headline claims.

```
$ s4_compile pouchui-base        # a detached worktree at master e3b4043
$ s4_probe pouchui-base tools/PreFixMoneyPouchUiProbe.java com.rs.game.player.client.PreFixMoneyPouchUiProbe
[Valthyron952] Interface action 1473:9 option=3 slot=4865 item=-1      <- decoded, then dropped
PRE-FIX failures: 7
  FAIL Login did not publish container 623: -1
  FAIL The pouch icon was not armed with ops 1..3; got -1
  FAIL The counter after an add is -1, expected 1500
  FAIL Withdraw money pouch did not open the numeric input 1469
  FAIL Withdrawing 1200 left 5000 in the pouch, expected 3800
  FAIL The backpack holds 0 coins after a withdrawal, expected 1200
  FAIL The counter after a withdrawal is -1, expected 3800
GAP CONFIRMED: every money-pouch UI claim fails on the pre-fix build

$ s4_probe pouchui  tools/PreFixMoneyPouchUiProbe.java com.rs.game.player.client.PreFixMoneyPouchUiProbe
PRE-FIX failures: 0                                                   <- the same probe, fixed build
```

## 14.8 Commands and results

```
source <project>/temp/skills4/tools.sh

s4_compile pouchui                                              -> exit 0, no diagnostics
s4_run pouchui com.rs.game.player.client.Native950MoneyPouchAcceptance
  PASS: cache fixtures - 995 "Coins" option1 "Add to pouch", option2 "Add X to pouch"
  PASS: strip fixtures - enum 5136 actor 4 is DB row 1015 (Price Checker / Examine Money Pouch /
        Withdraw Money Pouch), wire slot 4865; the Invention icon keeps slot 1
  PASS: login published container 623 with 7,000 coins and armed 1473:9 slot 4865 with mask 14
  PASS: option 1 moved the whole 1,500-coin stack ...                        (round 1, unchanged)
  PASS: option 2 opened the verified numeric input and a typed 250 moved exactly 250 coins ...
  PASS: a reply with no prompt, a zero, a negative and an oversized reply each behaved
  PASS: a forged slot, a forged item id and a replaced stack each moved nothing
  PASS: the 1B coin, a forged non-coin offer and an ordinary non-coin click were all refused
  PASS: the ceiling moved only the 10 coins that fit, left 90 behind and said so
  PASS: walking away cancelled the prompt and a later reply was inert
  PASS: the emitted money-pouch readout 1446:22 carried "235,567" immediately after the add
  PASS: an IF_BUTTON on 1473:9 slot 4865 option 3 opened the withdraw prompt
  PASS: Withdraw money pouch moved exactly 1,200 coins into the backpack, left 3,800 in the pouch
        and republished the counter
  PASS: withdrawing more than the pouch holds takes exactly what is there, and an empty pouch
        refuses without opening the prompt and never goes negative
  PASS: a backpack five coins from full took exactly five and left 995 in the pouch, with a
        message; nothing was lost
  PASS: a completely full backpack withdraws nothing, keeps the pouch intact and says why
  PASS: another strip actor, a forged option, a reply with no prompt, a backpack change, walking
        away, a lock, a zero and a negative reply each withdrew nothing
  PASS: Examine money pouch printed the exact total and the unported Price Checker refused
  PASS: 387 parsed encrypted 950 frames

s4_test pouchui Native950MoneyPouchTest                          -> OK (13 tests)
s4_test pouchui Native950MoneyPouchTest Native950QuantityInputTest
        Native950InventoryDestroyTest                            -> OK (58 tests)
JUnitCore modern947.Native950SkillProgressTest
          modern947.Native950SaveStoreTest                       -> OK (45 tests)
JUnitCore modern947.Native950BindingsTest                        -> OK (13 tests)
s4_run pouchui com.rs.tools.modern.Native950CachePreflight              -> PASS
s4_run pouchui com.rs.game.player.client.Native950RewardsAcceptance     -> PASS (134 frames)
s4_run pouchui com.rs.game.player.client.Native950BankAcceptance        -> PASS (1453 frames)
s4_run pouchui com.rs.game.player.client.Native950QuestsAcceptance      -> PASS (362 quests)
s4_run pouchui com.rs.game.player.client.Native950DestroyAcceptance     -> PASS (307 frames)
check-eol.sh with BASE=e3b4043 and feature/money-pouch-ui         -> 0 rewritten file(s) found
```

## 14.9 Files

New:
* `game/com/rs/game/player/client/Native950MoneyPouchUi.java`
* `resources/native950/money-pouch-ui-950.properties`
* `tools/PouchPanelProbe.java`, `tools/PouchSurfaceScan.java`, `tools/PouchComponentProbe.java`,
  `tools/PouchContainerScan.java`, `tools/PouchStripProbe.java`, `tools/PouchUiPinProbe.java`,
  `tools/PreFixMoneyPouchUiProbe.java`, `tools/cs2_950_dis.py`

Edited (minimal, local):
* `game/com/rs/game/player/client/Native950Interactions.java` — `moneyPouchBootstrap`,
  `observeMoneyPouch`, `publishMoneyPouch`, `moneyPouchIcon`, `beginPouchWithdraw`,
  `pouchWithdrawQuantity`, `commitPouchWithdraw`, `pouchWithdrawAvailable`, one field, one dispatch
  line in `button`, one branch in `quantity`, one clause in `afterMovement`, one call in
  `beginTick`, one call in `redirectPouchCoins`, and `commitPouch` now publishes both readouts.
* `game/com/rs/game/player/client/Native950MoneyPouch.java` — `backpackRoom`, `withdraw`,
  `withdrawnMessage`, `partialWithdrawMessage`.
* `game/com/rs/game/player/client/Native950QuantityInput.java` — `Kind.POUCH_WITHDRAW`,
  `beginPouchWithdraw`, the request's own `stock`, `Accepted.requested`, the prompt title.
* `game/com/rs/game/player/client/Native950MoneyPouchAcceptance.java` — eight new scenarios and the
  counter / event-mask / strip-click fixture helpers.
* `game/com/rs/tools/modern/Native950CachePreflight.java` — one `verifyCacheBindings()` line.
* `tests/modern947/Native950MoneyPouchTest.java` — five new tests.
* `resources/native950/ui-bindings-950.json` — `icon_strip` and its hash under `backpack`.
* `reports/money-pouch.md` — this section, and the section 5 correction.

## 14.10 Still unverified, and what is left

1. **The wire slot 4865 is derived** (14.3). Safe failure, and one live click settles it.
2. **Which child of the pouch actor renders the number** is not identified. It does not need to be:
   the counter redraws from container 623 through the strip's own script, whatever draws it.
3. **The pouch icon's glow and the +/- figure** the wiki describes are client artwork this port does
   not drive (`1920:17` / `1920:18` are the hidden gold/red glows on the legacy plate).
4. **Interface 1920** is a second, fuller money-pouch surface in this cache: `1920:15` is a single
   button with `optionMask 510` and eight cache-authored ops (Toggle money pouch, Price Checker,
   Examine money pouch, Withdraw money pouch, Wealth Evaluator, Currency Pouch, Invention materials,
   View all currencies), and `1920:10` is its own container-623 readout. Nothing in this port mounts
   1920 and nothing here binds it; it is recorded because it is the natural home of the Price
   Checker and of the remaining options.
5. **The pouch ceiling is still `Integer.MAX_VALUE`**, not retail's 2,147,483,649,147,483,647
   (section 11).
