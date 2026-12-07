# The inventory Destroy option (950 port)

Branch `feature/destroy-option`, worktree `temp/skills4/wt/destroy`, based on `master` (3fdd4f7).
Two live bugs found after that shipped were fixed on branch `fix/destroy-buttons`, worktree
`temp/skills4/wt/destroyfix`, based on `master` (4ec0539) - see **section 8** at the end, which
supersedes the "derived, not proven" items 1 and 3 of section 3 with actual cache evidence.

Before this change, clicking **Destroy** on a backpack item did nothing. That was deliberate:
`game/com/rs/game/player/client/Native950InventoryDrop.java` refused any item whose cache menu
carries `Destroy` or `Discard` with *"That item requires its own destroy or discard action."*, and
`Native950RewardsAcceptance` asserted that a Destroy click must never fall through to Drop, because
that would silently put an untradeable on the ground or lose it.

Destroy now has its own action. **The Drop refusal is unchanged and the guarantee still holds**: the
new code never constructs a `FloorItem`, never touches a region's ground list, and never calls into
`Native950InventoryDrop`. Both the acceptance program and the unit tests assert that directly.

---

## 1. Retail behaviour (RS3 wiki)

Source: [Destroy (option)](https://runescape.wiki/w/Destroy_(option)) (fetched to
`temp/skills4/wiki/destroy/Destroy_(option).wikitext`; the page `Destroy` itself is the Strength
ability, not this).

Verbatim facts taken from it:

| Fact | Wiki text |
| --- | --- |
| What it is | "a right-click option on items that cannot be dropped or are non-tradeable" |
| What it does | "it likewise removes the item from the inventory, but unlike drop, the item does not appear on the ground and cannot be recovered" |
| Confirmation | "a player attempting to destroy an item will always get a warning message beforehand. The message usually lists possible ways to recover the item along with any additional fees" |
| Buttons | Patch 13 August 2013: "The Y, N and Esc keys will now work as expected on confirm destroy"; ninja 22 July 2019: "In addition to the existing Y and N keybinds for confirming item destruction, Ctrl+A now triggers the **'All'** option." |
| Stored state | Patch 25 January 2016: "When destroying items with stored state, you will no longer be given the option to destroy all." |
| Origin | "The destroy option was introduced with the Forgettable Tale of a Drunken Dwarf" (26 July 2005) |

So retail is: click Destroy → a warning box with the item, a per-item recovery note, and **Yes / No /
All** → the answer removes the item permanently, with no ground item.

Version-specific notes from the same page, all **out of scope here** and not implemented:

* items can also be destroyed by dragging them out of the **bank** interface, and out of the
  inventory when that setting is enabled;
* Archaeology mystery journal pages replace Destroy with "Transcribe";
* Flash Powder Factory items use "Abandon" instead;
* on free worlds a members-only item shows "Drop" but still opens the destroy dialogue.

Per-item wording, e.g. [Clue scroll (easy)](https://runescape.wiki/w/Clue_scroll_(easy))
`|destroy = Are you sure you want to destroy this item? This item cannot be reclaimed.` The 950
cache stores a slightly different sentence for that item (below); per the project rule the cache is
the retail value for this revision, and both are recorded here.

---

## 2. Cache evidence

All of this came from `tools/DestroyCacheProbe.java`, `tools/DestroyItemSurvey.java` and
`tools/DestroyPinProbe.java` in this worktree, run with `s4_probe destroy ...` against the read-only
950 cache. Nothing was written to the cache.

### 2.1 The confirmation interface exists: group 3/1183

A scan of **every index** of the 950 cache for the string `destroy` and for
`sure you want to destroy` produced exactly one candidate screen:

```
3/1183/6  ... "All"  ... "Destroy"      (17 files in the group, 0..16)
3/1183/7  ... "Yes"  ... "Destroy"
3/1183/8  ... "No"   ... "Stop"
```

That is the confirm-destroy box: three buttons whose text is All / Yes / No and whose second string
is Destroy / Destroy / Stop. (This section originally read those second strings as right-click menu
ops, and the table below said so. They are not: section 8.1 decodes them as the components'
`pauseText`, and the row carries no menu op at all. The table is corrected accordingly, and that
correction is what fixed the dead buttons.)
It is also the same group id the 910 engine addressed
(`game/com/rs/game/player/dialogue/impl/DestroyItemOption.java`). Decoding the component headers:

| File | Type | x, y | w x h | Parent | Authored |
| --- | --- | --- | --- | --- | --- |
| 0 | layer | 0, 0 | 20x30 | 9 | |
| 1 | text | 6, 35 | 400x50 | 9 | no text |
| 2 | layer | 45, -5 | 52x43 | 9 | |
| 3 | layer | 0, -4 | 124x130 | 9 | |
| 4 | text | 90, -6 | 229x32 | 9 | no text, colour c8c8c8 |
| 5 | text | 90, -6 | 164x32 | 9 | no text, colour c8c8c8 |
| **6** | 10 (button) | 255, -5 | 65x27 | 9 | **"All", pauseText "Destroy", settings bit 0 set = hidden** |
| **7** | 10 (button) | 324, -5 | 80x27 | 9 | **"Yes", pauseText "Destroy", visible** |
| **8** | 10 (button) | 408, -5 | 80x27 | 9 | **"No", pauseText "Stop", visible** |
| 9 | layer | 0, 0 | 506x0 | 12 | |
| 13 | text | full size | | 0 | no text, colour ffcb05 (gold) |
| 14 | graphic | -15, 14 | 128x128 | 3 | |
| 15/16 | layer/graphic | | 64x64 / 36x32 | 3 / 15 | |

The button row reads left to right All (255), Yes (324), No (408), and **All is authored hidden**,
which is exactly the wiki's rule that the All option is conditional.

### 2.2 The per-item warning is item param 5417

`DestroyItemSurvey` decoded all 63,414 item definitions in the cache:

```
items with a Destroy option   = 14469  (stackable 1697, with param5417 4944, without param5417 9525)
items with a Discard option   = 6
items with param 5417         = 6764   (start with "Are you sure" 1275, no Destroy/Discard option 1820)
```

Sample values:

| Item | param 5417 |
| --- | --- |
| 2677 Clue scroll (easy) | `This item cannot be reclaimed if destroyed.` |
| 2801 Clue scroll (medium) | `This item cannot be reclaimed if destroyed.` |
| 20970 Dervish head wrap | `Are you sure you want to destroy this item? You can now activate this outfit as an override from the Customisation Interface.` |
| 757 The Shield of Arrav book | `You can check this book out at the Varrock palace library.` |
| 526 Bones | (none - it has ordinary Drop) |

So param 5417 is the wiki's `|destroy =` field. Most values are the *detail* sentence that follows
the question; 1,275 of the 6,764 are authored as a whole sentence that already contains it.

### 2.3 The fixed question is not in the cache

Scanning every index for `sure you want to destroy` returns hits in only two places: index 3 group
398 (`Are you sure you want to destroy this **object**?` - a different, object-destruction screen)
and index 19, the item definitions themselves. **"Are you sure you want to destroy this item?" does
not exist anywhere in the 950 cache**, so it is supplied by the server, exactly as the 910 engine
supplied it. `Native950InventoryDestroy.QUESTION` holds it.

### 2.4 Known fixture

Item 2677 (Clue scroll (easy)): `options=[Read, null, null, null, Destroy]`, `stackable=0`,
`param 5417 = "This item cannot be reclaimed if destroyed."` The cache says it is **not** stackable,
while the wiki infobox says `stackable = Yes`; the cache wins for this revision, and the code does
not depend on either (it reads `Native950ItemCatalog.Entry.stackable`).

---

## 3. What was bound

`resources/native950/destroy-option-950.properties` pins, by SHA-256 of the raw cache bytes:

* all 17 files of `3/1183` (the confirmation group);
* `3/1477/750`, the dialogue-box host it is attached to - this hash is identical to the one
  `Native950Dialogues` already pins for the same slot, which cross-checks both;
* item definitions `19/*` for 2677, 2801, 2722, 526 and 995, the fixtures the tests assert on.

`Native950DestroyPrompt.verify()` checks every pin through the shared
`NativeCacheVerification.requireBinding` gate, and is called from
`com/rs/tools/modern/Native950CachePreflight` and before the box is first opened in a session.

`resources/native950/ui-bindings-950.json` gains a `confirm_destroy` entry (id 1183, mounted at
1477:750, components message/caption_wide/caption_narrow/all/yes/no, plus component hashes for
6/7/8). The loader validates it against the cache on startup: it now reports *"loaded 9 slots, **12**
interfaces"* (was 11).

### What is proven and what is derived

**Proven from the cache:** that 1183 is the confirm-destroy group; that 6/7/8 are its button row
with text All/Yes/No; that 6 is authored hidden; that param 5417 is the per-item warning.

**Derived, not proven** - stated plainly because the port's rule is that an approximation is named:

1. **Which text component is which.** Files 1, 4, 5 and 13 carry no authored text, so their contents
   come from whoever opens the group, and the CS2 that the client itself uses for 1183 was not
   disassembled (the 947-era CS2 reader in the AstraNXT tools desynchronises on 950 scripts - it
   assumes a 1-byte operand for every opcode it does not know, so script 6793, the one holding the
   strings "Destroy Item"/"Destroy", decodes to 315 instructions where its own footer says 159).
   The binding therefore carries over the 910 engine's roles for this group: **1 = the message**
   (it is the only two-line area, 400x50) and **4 = the item name**, with **5** bound to the same
   name because it is the same origin at a narrower width (164 vs 229 - 164 ends exactly where the
   All button begins at 255), i.e. the variant used when All is shown. That carry-over is sound for
   the rest of this chatbox family: 1186:3/4/8 and 1184:4/8/10 have identical roles in the 910
   sources and in this project's already-verified 950 bindings. It is *not* separately proven for
   1183, whose button row clearly was renumbered in the port (910 used 5 = Yes and 7 = All; 950 has
   6 = All, 7 = Yes, 8 = No).
2. **Files 13, 14, 15 and 16 are left unset.** 13 is a gold (ffcb05) text field and 14/16 are
   graphics, most likely the item picture and a stack count, but nothing proves it, so nothing is
   written to them rather than guessing.
3. **How a click comes back.** Rather than assuming the authored hooks send anything, the three
   buttons are armed explicitly with `IF_SETEVENTS` option 1 (mask 2), the same mechanism
   `Native950ExitUi` uses for its own confirmation buttons, which is a verified working surface in
   this project. A click then arrives as an ordinary interface action on 1183:6/7/8. The same
   components are *also* accepted over the dialogue transport, because the cache hooks on those
   buttons were not decoded and either route is plausible.
4. **Consequence if 1 or 3 is wrong.** The failure is safe and visible, never destructive: at worst
   the box renders with a caption in an unexpected field, or the client does not answer at all, in
   which case the player closes the chatbox (or walks away) and **nothing is destroyed**. As a
   hedge, the composed warning is also sent to the chat box as a game message when the confirmation
   opens, so the player always reads it.

---

## 4. Stack behaviour

**Yes destroys one item. All destroys every one the player is carrying. All is offered only when
more than one is held.**

Evidence:

* the 950 cache authors the **All** button (1183:6) hidden, next to Yes and No;
* the wiki's 22 July 2019 ninja note names Ctrl+A as the "All" option alongside Y and N;
* the wiki's 25 January 2016 note - "When destroying items with stored state, you will no longer be
  given the option to destroy all" - only makes sense if All means *all of them*;
* the 910 engine implemented exactly this split on the same group (component 5 "Yes" deleted
  `new Item(id, 1)` from the clicked slot, component 7 "All" deleted `getAmountOf(item)`, and 7 was
  hidden when the amount was 1).

For a **stackable** item, `held` is the summed amount, Yes removes 1 and writes the remainder back
into the same slot, and All removes the whole stack (and every other stack of it). For a
**non-stackable** item, `held` is the number of slots holding it. This is implemented and tested
both ways even though the known fixture (2677) is non-stackable in this cache.

Following the 2016 note, an item with stored state (charges, item attributes, Invention data) is
refused outright by this action, and a stored-state copy elsewhere in the backpack **withdraws the
All button** rather than being quietly skipped.

---

## 5. Implementation

| File | Role |
| --- | --- |
| `game/com/rs/game/player/client/Native950InventoryDestroy.java` | new. The transaction: `offer(...)` validates the click and returns an inert `Plan`; `destroy(player, containers, plan, all)` re-validates everything and commits. |
| `game/com/rs/game/player/client/Native950DestroyPrompt.java` | new. The 1183 surface: opens, renders, arms the buttons, answers, cancels, and owns the cache pins. |
| `game/com/rs/game/player/client/Native950Interactions.java` | +8 lines: one field, one construction, `commitDestroy`, the `Destroy` branch next to `Drop` in `backpack()`, `handle` in `button()` and `dialogue()`, `close()` in `cancelDialogue()`, `tick()` in `afterMovement()`. |
| `game/com/rs/tools/modern/Native950CachePreflight.java` | +1 line: verify the new pins at preflight. |
| `resources/native950/destroy-option-950.properties` | new. 23 SHA-256 pins. |
| `resources/native950/ui-bindings-950.json` | +1 entry `confirm_destroy`. |
| `game/com/rs/game/player/client/Native950DestroyAcceptance.java` | new acceptance program. |
| `tests/modern947/Native950InventoryDestroyTest.java` | new, 21 JUnit tests. |
| `game/com/rs/game/player/client/Native950RewardsAcceptance.java` | the existing "Destroy is not Drop" assertion kept; one added assertion that the click now opens 1183, and two message strings updated. |
| `tools/DestroyCacheProbe.java`, `tools/DestroyItemSurvey.java`, `tools/DestroyPinProbe.java`, `tools/destroy_cs2_dump.py` | the read-only probes behind every fact above. |

### The flow

1. The client sends backpack operation 8, which `Native950InventoryMenu.ordinaryCacheOption` maps to
   cache option 5. `Native950Interactions.backpack` resolves the caption; when it is `Destroy` the
   new branch runs (the `Drop` branch above it is untouched).
2. `Native950InventoryDestroy.offer` validates and builds the plan (item, slot, item identity, name,
   composed message, held count, whether All may be offered). A refusal is a normal `reject(...)`
   with a reason and nothing else happens.
3. The branch stops the player's route, cancels any open conversation, verifies the cache pins, and
   `Native950DestroyPrompt.open(plan)` attaches 1183 to 1477:750, writes the message and both
   captions, hides or shows All, arms Yes/No (and All when offered) with `IF_SETEVENTS` op 1, and
   sends the warning to chat as well.
4. The answer arrives on 1183:6/7/8. **No** just closes. **Yes**/**All** close first, then
   `Native950InventoryDestroy.destroy` re-validates and commits, and the session republishes the
   authoritative backpack and prints `You destroy the <item>.`

### Correctness

* **Exact item at the moment of destruction.** The plan holds the `Item` *object*, not just its id,
  and the commit requires `inventory.get(slot) == plan.source`. Every removal then goes through
  `Native950Containers.removeInventorySlot`, which independently re-checks slot, object identity,
  id, amount and ordinary state. A slot that was emptied, swapped, or refilled with an equal but
  different copy destroys nothing. Amounts are re-read at commit time, so a stack that grew while
  the box was open still loses exactly one.
* **Atomic.** For All, every matching slot is collected first; a single failure restores, in reverse
  order, every slot already taken and refuses. A stored-state copy anywhere aborts the whole
  request instead of partially completing.
* **Exact quantity.** Yes removes 1 (writing the remainder of a stack back into the same slot inside
  the same transaction); All removes the summed amount. `Result.destroyed` is the count removed and
  is 0 for every refusal.
* **Cancellation.** Walking, moving tile, teleporting, dying, being locked, force movement, the
  client closing the chatbox (`CloseModalAction`), any other interface or dialogue click, another
  chatbox page taking the dialogue host, or logging out all cancel; every one of them destroys
  nothing, and a Yes arriving after a cancel is inert because the plan is gone.
* **Refusals.** No backpack, not the owner's container, not active/dead/locked/teleporting, a slot
  out of range, a caption that is not `Destroy`, an item whose cache menu carries no `Destroy`, an
  item with charges/attributes/Invention data, a controller veto on `canDeleteInventoryItem`, an
  `All` on a box that never offered it, and a forged component id. The bank case is already
  excluded upstream (`backpack()` rejects every item action while the bank is open).
* **Never Drop.** `canDropItem` is deliberately not consulted (this is a deletion, not a drop), no
  `FloorItem` is created, and `Native950InventoryDrop` still refuses Destroy items. Asserted in both
  test suites.

### Deliberately not implemented

* **`Discard`** (6 items in the cache) still refuses with the original message. It is a different,
  area-owned action, and no evidence was gathered for it here.
* Dragging an item out of the **bank** or out of the backpack to destroy it (the wiki's alternative
  entry points).
* Archaeology's "Transcribe" replacement and Flash Powder Factory's "Abandon".
* The client-side **Y / N / Ctrl+A** keybinds: those are the client's own handling of an open 1183
  and need no server support, but they are untested here.
* Item-specific side effects the 910 `DestroyItemOption` had (Ectoplasmator charge reset,
  Dungeoneering unbinding). Those items are refused by the stored-state gate anyway.

---

## 6. Commands and results

```
source <project>/temp/skills4/tools.sh

s4_compile destroy
  -> exit 0, no warnings

s4_run destroy com.rs.tools.modern.Native950CachePreflight
  -> "UI bindings: loaded 9 slots, 12 interfaces, 108 vars, 138 scripts, 7 ops against the 950 cache"
  -> PASS 950 cache preflight

s4_run destroy com.rs.game.player.client.Native950DestroyAcceptance
  PASS: cache fixtures - 2677 "Clue scroll (easy)" Destroy at option 5, warning param 5417 present; 526 keeps ordinary Drop
  PASS: Destroy on clue scroll 2677 opened 1183 with the composed warning, both captions, Yes/No armed and All hidden
  PASS: No closed the confirmation and destroyed nothing; a later Yes was inert
  PASS: Yes removed exactly the clicked duplicate slot, republished the backpack and left no ground item
  PASS: replaced slot, forged component, forged All and forged slot each destroyed nothing
  PASS: walking away cancelled the confirmation and a later Yes was inert
  PASS: the client's chatbox close cancelled the confirmation and a later Yes was inert
  PASS: All removed every copy carried and nothing else, with no ground item
  PASS: Drop still refuses a Destroy item, and ordinary Drop is untouched by the new branch
  PASS: 248 parsed encrypted 950 frames

s4_run destroy com.rs.game.player.client.Native950RewardsAcceptance
  -> PASS (unchanged behaviour; "Destroy opens its own confirmation and preserves the item")

s4_test destroy Native950InventoryDestroyTest Native950InventoryDropTest
  -> OK (39 tests)

bash <project>/temp/skills4/check-eol.sh destroy
  -> 0 rewritten file(s) found
```

Note on `check-eol.sh`: it enumerates `skill/<name>` branches, and this work is on
`feature/destroy-option`, so the stock invocation matches nothing. The same script was also run
with `BASE=3fdd4f7` and the branch name substituted, and reported 0 rewritten files. One file
(`Native950RewardsAcceptance.java`, a mixed-ending file) was accidentally normalised to all-CRLF by
an editor pass; that was reverted and the edit re-applied byte-wise, leaving its CR count at the
baseline 212.

## 7. Trying it in the running client

`;;item 2677` puts an easy clue scroll in the backpack; right-click it and choose Destroy. Expect a
chatbox confirmation with Yes and No (and All once you hold two or more), the warning line
*"Are you sure you want to destroy this item? This item cannot be reclaimed if destroyed."* also
printed in chat, and `[Valthyron952] Inventory Destroy item=2677 amount=1 all=false` in the server
log on confirmation. If the box's text lands in an unexpected field, section 3 lists exactly which
component bindings are the derived ones to revisit; nothing about that affects what is destroyed.

---

## 8. Post-deploy fix: the buttons sent nothing, and the name was drawn twice

Branch `fix/destroy-buttons` (worktree `temp/skills4/wt/destroyfix`, based on `master` 4ec0539).

Live symptom, on the real NXT client with the server running: the box opened with the right warning
text and an All / Yes / No row, but clicking any of the three produced **no packet at all**. The
server log showed the Destroy click arriving (`Interface action 1473:5 option=8 slot=18 item=49444`)
and then nothing whatsoever for 1183 - not even an unhandled-opcode line. Separately, a screenshot
showed the item name rendered as two overlapping copies.

### 8.1 Root cause: the buttons are cache *pause* targets, and mask 2 erased that

Section 3 armed 6/7/8 with `IF_SETEVENTS` op1 (mask **2**) on the assumption that the strings
"Destroy"/"Destroy"/"Stop" found next to "All"/"Yes"/"No" were right-click menu ops. They are not.
They are the components' **`pauseText`**, and the button row carries **no menu op at all**.

`tools/DestroyEventMaskProbe.java` reads the fixed tail of each IF3 component - the 3-byte native
`optionMask`, the key-rate byte, `opBase`, the packed menu-option count, the option strings, then
`pauseText` - backwards from its `targetVerb`/mouse-over-cursor anchor, because the 910-era reader in
this tree has no body decoder for a 950 format-11 **type 10** component and desynchronises before it
reaches those fields. The probe cross-checks itself against the two components the stock reader *can*
decode, which are also the two whose live behaviour this project already established. Output is kept
verbatim in `reports/destroy-buttons-cache-probe.txt`:

```
1183:6  optionMask=1 ops=[]      pauseText="Destroy"   -> dialogue opcode 101 (pause button, slot -1)
1183:7  optionMask=1 ops=[]      pauseText="Destroy"   -> dialogue opcode 101
1183:8  optionMask=1 ops=[]      pauseText="Stop"      -> dialogue opcode 101
1186:8  optionMask=1 ops=[]      pauseText="Continue"  -> dialogue opcode 101
1184:15 optionMask=1 ops=[]      pauseText="Continue"  -> dialogue opcode 101
1191:15 optionMask=1 ops=[]      pauseText="Continue"  -> dialogue opcode 101
1370:30 optionMask=1 ops=[]      pauseText="Select"    -> dialogue opcode 101   [stock reader agrees]
1370:32 optionMask=2 ops=[Close] pauseText=(none)      -> IF_BUTTON option 1    [stock reader agrees]
```

So 1183's row is byte-for-byte the same class of component as the chatbox **Continue** targets
1186:8 / 1184:15 / 1191:15 that `Native950Dialogues` already relies on **on this very host
(1477:750)**, and as the Make-X **Select** target 1370:30. All of them are pause buttons: the client
submits them as dialogue opcode **101** with slot -1, which `Native950Actions.decodeDialogueClick`
already decodes. 1370:32 is the control - an ordinary IF_BUTTON with a real op string and mask 2.

Writing mask 2 over a component that has *no* op1 text therefore leaves it with neither a pause bit
nor a menu entry, so the NXT client renders it and never makes it clickable: no packet, of any kind.
That is exactly the failure `protocol-analysis/native950-production-ui.md` records for 1370:30
("setting mask 2 on 1370:30 removed its cached pause bit 0 and made mouse/Space inert") and that
`HANDOFF-950.md` summarises as "native Make 1370:30 pause mask 1 / DialogueClick 101".

The fix in `Native950DestroyPrompt.open` arms all three with **mask 1** (and mask **0** for All while
it is hidden, so no stale arming can survive a reopen).

### 8.2 Script 1364 was not the cause, and its position is unchanged

The "overwritten pause mask" in the earlier handoff note was overwritten by the *server's own*
`IF_SETEVENTS`, not by a client script. `Native950ProductionInterface.open` arms 1370:30 with mask 1
and *then* runs `runClientScript(1364)` as its last packet, and that exact ordering is the one the
live client was confirmed working on. `Native950DestroyPrompt.open` keeps the same order - arm, then
1364 - and the acceptance now decodes the emitted `IF_SETEVENTS` frames to prove the mask that
actually goes out is 1. Moving or dropping 1364 was not needed and was not done.

### 8.3 Transport accepted by the handler

`handle(DialogueClickAction)` (interface 1183, slot -1, component 6/7/8) is the only path that can
answer. `handle(InterfaceAction)` no longer answers at all: an ordinary IF_BUTTON naming 1183 cannot
come from the real client now that the row is armed as pause buttons, so it is treated as a stale or
forged click and **cancels** the box, the same stance `Native950ProductionMenu` takes for 1370:30.
The component ids were re-checked against the cache and are unchanged: 6 = All (authored hidden),
7 = Yes, 8 = No.

### 8.4 Bug 2: one caption, not two

Components 4 and 5 are both text fields at the **same origin** (x=90, y=-6) and differ only in
width, so writing the name to both drew it twice, overlapping. Geometry settles which is which:
5 is 164 wide and ends at x=254, one pixel before the All button at x=255; 4 is 229 wide and runs to
x=319, just short of Yes at x=324. `open` now writes the name to **CAPTION_NARROW (5) when the All
button is shown** and to **CAPTION_WIDE (4) when it is hidden**, writes an empty string to the other
one and hides it. That confirms the role assignment section 3 derived, on the geometry rather than on
the 910 carry-over.

### 8.5 The test gap, and proof the new assertions catch it

`Native950DestroyAcceptance` passed against the broken build because it answered with
`staticButton(...)` - a synthesised IF_BUTTON the real client can never send for these components -
and its `armed()` helper only asked whether *some* mask with bit 1 had been sent. It therefore could
not see either bug. It now:

* decodes the **actual emitted `IF_SETEVENTS` frame** per component (`eventMask(interface, component)`,
  the mask under the intv1 permutation, parent hash intle) and requires Yes/No/offered-All == 1 and
  hidden-All == 0, instead of "bit 1 is set somewhere";
* answers through `dialogueAnswer(...)`, which puts the **real client opcode 101** on the encrypted
  wire (component hash big-endian, then the 65535 slot sentinel) and asserts the decoder produced a
  `DialogueClickAction` naming that component with slot -1 - the same way
  `Native950ProductionUiAcceptance` drives 1370:30;
* asserts exactly one caption carries the name, in both the All-shown and All-hidden cases;
* adds `onlyTheDialogueTransportAnswers`, which requires a forged IF_BUTTON Yes and a stale 1186
  continue to cancel and destroy nothing.

Each of the three new assertions was run against pre-fix behaviour and fails:

```
pre-fix open() (both captions written, mask 2, IF_BUTTON accepted)
  -> AssertionError: The unused caption width variant must be blanked, not drawn over the other one
caption fix only, arming still mask 2
  -> AssertionError: Yes/No must be armed with the cache pause mask 1, not IF_BUTTON op1; got 2/2
arming and captions fixed, pre-fix IF_BUTTON-accepting handler
  -> AssertionError: A forged IF_BUTTON Yes destroyed the item
```

### 8.6 Commands and results

```
source <project>/temp/skills4/tools.sh

s4_compile destroyfix                                   -> exit 0
s4_probe destroyfix tools/DestroyEventMaskProbe.java com.rs.game.player.client.DestroyEventMaskProbe
  -> the eight rows above; "PASS: tail parse agrees with the stock IF3 reader on 2 calibration component(s)"

s4_run destroyfix com.rs.game.player.client.Native950DestroyAcceptance
  PASS: cache fixtures - 2677 "Clue scroll (easy)" Destroy at option 5, warning param 5417 present
  PASS: Destroy on clue scroll 2677 opened 1183 with the composed warning, one caption,
        Yes/No armed with pause mask 1 and All hidden and disarmed
  PASS: No closed the confirmation and destroyed nothing; a later Yes was inert
  PASS: only the armed dialogue transport answers 1183; a forged IF_BUTTON and a stale chatbox page
        each cancel and destroy nothing
  PASS: Yes removed exactly the clicked duplicate slot, republished the backpack and left no ground item
  PASS: replaced slot, forged component, forged All and forged slot each destroyed nothing
  PASS: walking away cancelled the confirmation and a later Yes was inert
  PASS: the client's chatbox close cancelled the confirmation and a later Yes was inert
  PASS: All removed every copy carried and nothing else, with no ground item
  PASS: Drop still refuses a Destroy item, and ordinary Drop is untouched by the new branch
  PASS: 305 parsed encrypted 950 frames

s4_run destroyfix com.rs.game.player.client.Native950RewardsAcceptance   -> PASS (10 checks, 133 frames)
s4_test destroyfix Native950InventoryDestroyTest Native950InventoryDropTest -> OK (39 tests)
s4_run destroyfix com.rs.tools.modern.Native950CachePreflight
  -> "UI bindings: loaded 9 slots, 12 interfaces, 108 vars, 138 scripts, 7 ops"; PASS 950 cache preflight

bash check-eol.sh (BASE=4ec0539, branch fix/destroy-buttons)  -> 0 rewritten file(s) found
```

No cache pin changed: the fix reads the same 17 files of 3/1183 that were already pinned, and the
three components' bytes are covered by those pins, so a cache change still trips `verify()`.

### 8.7 Still unverified

The two caption width variants are now used per the geometry, but which one the client actually
paints, and what it puts in the gold field 13 and the graphics 14/16, still needs eyes on the running
client. Nothing about that affects what is destroyed. To try it: `;;item 2677`, right-click, Destroy;
expect Yes/No (and All once you hold two or more), the item name once, and
`[Valthyron952] Inventory Destroy item=2677 amount=1 all=false` in the server log on Yes.
