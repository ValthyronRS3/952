# Cook's Assistant — the first quest, ported end to end

Branch `quest/cooks-assistant`, worktree `temp/skills4/wt/quest-cooks`, branched from scratch `master`
at `1543a30` and merged up to `439d400` before the final run.

Everything below is either quoted from the RS3 wiki or read back out of the 950 cache by a probe whose
command line is given. Every approximation is named in §8 and nowhere else.

---

## 1. Wiki sources

| Page | What it supplied |
|---|---|
| [Cook's Assistant](https://runescape.wiki/w/Cook%27s_Assistant) | infobox `id = 257`, `number = 1`, `create_id = 1`, `members = No`; Overview → Items needed (Empty pot, Bucket); the walkthrough's three ingredients; **Rewards**: `qp = 1`, `{{Sxp|Cooking|300}}`, `{{NoCoins|500|c}}`, `3 sardines`, "Permission to use the [[Cooking range (Lumbridge Castle)\|Cook-o-matic 25]]"; Update history (16 Feb 2026 revert to the pre-2009 form, 10 Aug 2026 sardines 20 → 3 noted, 27 May 2014 journal "not started" text replaced by a how-to-start summary) |
| [Transcript:Cook's Assistant](https://runescape.wiki/w/Transcript:Cook%27s_Assistant) | every dialogue line in `Native950CookDialogue`. The **current** version only; the page's own "Historical dialogue before 2026 early-game rebalance" section is the 2009 special-ingredient script and is deliberately unused |
| [Cook (Lumbridge)](https://runescape.wiki/w/Cook_(Lumbridge)) | `id1 = 278`, map pin 3209,3215, `options = Talk to, Examine`; "Talking to him about use of his magical range, he hands out a book called the Cook-o-matic manual" |
| [Cooking range (Lumbridge Castle)](https://runescape.wiki/w/Cooking_range_(Lumbridge_Castle)) | `id = 114`, 3212,3215, option `Cook-at`, "requires completion of the Cook's Assistant quest in order for players to use it" |
| [Bucket of milk](https://runescape.wiki/w/Bucket_of_milk) / [Egg](https://runescape.wiki/w/Egg) / [Pot of flour](https://runescape.wiki/w/Pot_of_flour) | `id = 1927` / `1944` / `1933` |
| [Empty pot](https://runescape.wiki/w/Empty_pot) / [Bucket](https://runescape.wiki/w/Bucket) / [Sardine](https://runescape.wiki/w/Sardine) | `id = 1931` / `1925` / `325` |
| [Cook-o-matic manual](https://runescape.wiki/w/Cook-o-matic_manual) | `id = 15411` |
| [Top-quality milk](https://runescape.wiki/w/Top-quality_milk), [Super large egg](https://runescape.wiki/w/Super_large_egg), [Extra fine flour](https://runescape.wiki/w/Extra_fine_flour) | checked only to confirm they were **removed on 16 February 2026** (`histid` 15413 / 15412 / 15414) and must not be used |

Raw wikitext is cached under `temp/skills4/wiki/quest-cooks/`.

### The RS3-vs-OSRS and version question, settled

The wiki's current RS3 version and this 950 cache **agree exactly**, so there was no conflict to resolve.
The 2009–2026 "special ingredient" form of the quest is gone from both: item ids 15412–15414 decode as
`<unnamed>` in `dumps/items.txt` (the names were stripped when the items were removed), and quest
definition 257 asks only for an empty pot and a bucket. No OSRS page was used anywhere.

---

## 2. Cache evidence

### The quest definition

`tools/quest/CooksAssistantPinProbe.java` and a one-off decoder over index 2 archive 35 file 257
(472 bytes, `sha256 9142bad2240714046219ca7bfeafb1eb4bc7816708a7178d7e30087d0ef5231e`) give:

```
op2  sortName = Cook's Assistant
op1  name     = Cook's Assistant
op7  difficulty = 0
op9  points     = 1                      <- wiki Rewards qp = 1
op3  varp 2492 {started = 1, completed = 2}
op249 params:
  1345 = 1        the public quest key (matches enum 2252)
  887  = 1931  Empty pot     + 3822 "(can be found in flour mill)"     <- wiki Items needed
  888  = 1925  Bucket        + 4061 "(can be found near dairy cow)"    <- wiki Items needed
  7814 = "Talk to the cook in the kitchen of Lumbridge Castle."        <- start point
  5968 = "The Lumbridge Castle cook needs ingredients to bake Duke Horacio's birthday cake."
  7818 = "300 Cooking XP"                                              <- wiki {{Sxp|Cooking|300}}
  6852 = 995 Coins   x 6864 = 500                                      <- wiki 500 coins
  6853 = 326 Sardine (noted) x 7705 = 3, 7876 = "(noted)"              <- wiki 3 sardines
  7823 = "Access to the cook's range"                                  <- wiki Cook-o-matic 25 permission
  7829 = 2379 (icon), 7834 = 2001 (release year), 7835 = 1, 7158/7159/7160, 7219 = "C", 7855, 9393
```

Param semantics were confirmed by decoding three more quests rather than assumed:
Imp Catcher (72) has `887 = 4456` (bowl of water) with `3822` giving the same "how to get it" note,
`7818 = "875 Magic XP lamp"` and `7823 = "An amulet of accuracy<br>Access to Mizgog's amulet shop"`;
Ernest the Chicken (15) has `7823 = "3,000 coins<br>10 eggs<br>300 feathers"`; The Restless Ghost (27)
has `7821 = "125 Prayer XP lamp<br>..."`. So 887/888 are the *items needed* slots and 6852/6853 with
6864/7705 are the *reward item* slots. Cross-checked against the wiki page of each of those quests.

`verifyCacheBindings()` re-reads **all** of the bold values above out of the running cache at startup
and throws if any one of them differs from the constant this port grants. A reward value in this code
cannot silently drift from the cache.

### No varbit exists for the partial hand-over

`tools`-side probe `VarbitScanProbe` walked **all 61,889 varbit files** in index 2 archive 69 and found
**zero** varbits whose base varp is 2492. A survey of all 362 quest definitions shows 65 quests keep
their whole state in a single varp like this one; the largest "completed" value anywhere in the
catalogue is 524,288. So the cache publishes exactly three states for Cook's Assistant
(0 / 1 / 2) and nothing finer. The "Thanks for the ingredients you have got so far" sub-state the
transcript describes therefore has **no cache binding on this revision** and is held server-side
(§4, §8-1).

### No journal text and no completion scroll in the cache

A scan of all 16,694 enums in index 17 for `"birthday cake"`, `"quest complete"` and
`"Congratulations! Quest"` found nothing for this quest (the only "quest complete" hits are enum 13209
keys 12/13, the two miniquest strings). The quest journal panel (interface 1500) has 300 server-filled
text components, which is how the real client is fed, so the journal text is written by the server —
that is not an approximation, it is the binding. The **completion scroll** is a different matter: no
interface for it is declared in `resources/native950/ui-bindings-950.json`, and there is no cache text
to drive one, so it is not faked (§8-2).

### Cache pins

`resources/native950/cooks-assistant-950.properties`, generated by
`tools/quest/CooksAssistantPinProbe.java` and verified by `Native950CooksAssistantAssets.verify()`
which `Native950CooksAssistant.verifyCacheBindings()` calls and
`com/rs/tools/modern/Native950CachePreflight.java` wires into startup. Twelve identities, SHA-256 over
the raw definition bytes (quest 2/35, item 19/8, npc 18/7, object 16/8):

| kind.id | name | why |
|---|---|---|
| quest.257 | Cook's Assistant definition | every reward, item and varp value |
| npc.278 | Cook | start and finish NPC |
| object.114 | Cooking range | the Cook-o-matic 25 the quest unlocks |
| item.1927 / 1944 / 1933 | Bucket of milk / Egg / Pot of flour | the three ingredients |
| item.1931 / 1925 | Empty pot / Bucket | the containers the quest page lists |
| item.995 / 326 / 325 | Coins / Sardine (noted) / Sardine | the rewards |
| item.15411 | Cook-o-matic manual | the post-quest book |

`verifyCacheBindings()` additionally asserts that item 326 really is the note of item 325
(`certTemplateId != -1 && certId == 325`), so "3 noted sardines" cannot become three unnoted ones.

### One addition to the shared UI binding table

`resources/native950/ui-bindings-950.json` gains **one** entry, `cooks_assistant_state`:
`{"kind":"varp","id":2492,"maxValue":2}`. Evidence: quest definition 257 op3; varp 2492 exists in
index 2 archive 60 (8 bytes). Without it the varp sink's `sendConfig` is rejected by the legacy facade
and every state change prints a "Dropped sendConfig" line. This is an additive insertion in the `vars`
section; nothing else in the file was touched and its CRLF line endings are intact.

---

## 3. What was implemented

New files (all owned by this quest):

- `game/com/rs/game/player/client/Native950QuestProgress.java` — the per-character quest-state store.
- `game/com/rs/game/player/client/Native950CooksAssistant.java` — the quest's rules, rewards and journal.
- `game/com/rs/game/player/client/Native950CookDialogue.java` — the conversation, from the transcript.
- `game/com/rs/game/player/client/Native950CooksAssistantAssets.java` — the pin verifier.
- `game/com/rs/game/player/client/Native950CooksAssistantAcceptance.java` — the acceptance program.
- `resources/native950/cooks-assistant-950.properties` — the pins.
- `tools/quest/CooksAssistantPinProbe.java` — the pin generator.
- `tests/modern947/Native950CooksAssistantTest.java` — 21 JUnit tests.

Existing files touched, each with a minimal local edit:

| File | Edit |
|---|---|
| `Native950Interactions.java` | one clause in `npcSkill`, one branch in `processNpcSkillApproach`, one guard line in `openCooking` |
| `Native950Quests.java` | `state()` consults the quest; `syncKnownProgress()` includes key 1; the journal and overview stop saying "not available yet" for an implemented quest |
| `Native950SkillProgress.java` | one `V5` field, its builder/capture/restore, its encode/decode block and the layout comment |
| `Native950DevelopmentCommands.java` | `;;nxt cooksassistant` dispatch + handler + one word in the help line |
| `com/rs/tools/modern/Native950CachePreflight.java` | one `verifyCacheBindings()` call |
| `resources/native950/ui-bindings-950.json` | one `vars` entry |
| `tests/modern947/Native950SkillProgressTest.java` | the `V5_QUESTS` offset constant and one assertion |

### The flow

**Not started.** Talking to the cook opens "What am I to do?" (or, once the player has answered
"Not Right Now" at least once, "Hey, it's you! Have you come back to help me?"). All four opening
options — "What's wrong?", "Can you make me a cake?", "You don't look very happy." (with its
seven-line "take the day off" sub-branch) and "Nice hat!" (five lines) — run line for line and rejoin
the `{{Anchor|mess}}` pair, then offer **Accept Quest / Not Right Now**.

- *Not Right Now* → "I can't right now. Maybe later." / "Fine. I always knew you adventurer types were
  callous beasts. Go on your merry way!" and the refusal is remembered.
- *Accept Quest* → "I'm always happy to help a cook in distress." / "Oh, thank you, thank you. I need
  milk, an egg and flour." The quest starts **here**, on the cook's reply, not on browsing or bookmarking.
  - Without the ingredients: "Where can I find those, then?" opens the directions list (flour / milk /
    eggs / "Actually, I know where to find this stuff."), each answer verbatim and returning to the list.
  - With all three already carried: the transcript's easter-egg branch ("That's an odd coincidence...")
    takes all three at once and goes straight to the farewell.

**In progress.** "How are you getting on with finding the ingredients?" then, per the transcript:
one ingredient is handed over per Continue in the order milk → flour → egg, each with its own box
("You give the milk to the cook.") ; when nothing is left to hand over the cook either says
"Thanks for the ingredients you have got so far..." or, with nothing delivered at all,
"I haven't got any of them yet, I'm still looking." → "Please get the ingredients quickly..." Both end
in the "You still need to get:" box listing **only** what he is still missing, then
"I'll get right on it." / "Where can I find the ingredients?".

**Completion.** The five-line farewell, then the reward. Per the transcript the reward — and therefore
the completion itself — needs backpack space: without it the cook says "Ah, I have some rewards for you,
but your inventory seems to be full." and the quest stays in progress with every ingredient already
delivered, so the player frees a slot and speaks to him again. This is the wiki's behaviour, not a
local invention, and it is what makes the transaction atomic.

**Complete.** A short post-quest greeting with one option about the range, which hands over the
Cook-o-matic manual once (§8-3).

---

## 4. Quest state and persistence

### The model

`Native950QuestProgress` keeps one row per started quest, keyed by the **public quest key** the cache's
own quest enum 2252 assigns (Cook's Assistant = 1, repeated inside the definition as param 1345 — the
same key `Native950QuestCatalog` indexes by). Each row carries:

- **stage** — the value of the quest's own varp, exactly as the cache describes it. For Cook's
  Assistant that is varp 2492 ∈ {0, 1, 2}. It is a cache-defined number, never an invented internal
  step id, and the old 910 `QuestManager` stage scale is never copied into it.
- **flags** — one byte of server-side sub-state for what the cache does not publish a varbit for:
  bit0 milk delivered, bit1 flour delivered, bit2 egg delivered, bit3 "answered Not Right Now".

`Native950CooksAssistant.status()` converts the stage to the 0/1/2 the journal counts with by comparing
it against the definition's own started/completed values, rather than assuming the stage scale is the
status scale — this quest's happen to coincide, but a quest whose completed value is 175 must still
report 2.

### Where it is saved, and why there

It is **appended to the consolidated version-5 block of `Native950SkillProgress`**, not given a new save
section. Quest state is not skill progress, but `Native950SaveStore.decode` has no per-section fallback:
a brand-new section that failed to decode would fail the entire profile — inventory, bank, skills and
appearance. Reusing the section that already has a documented field-granular failure policy is strictly
safer than adding one that does not.

The block is appended **after** every merge-round-2 block (it is the last thing in the encoding), so no
existing offset moves:

```
Q1 Quests   u8  started-quest row count (<= Native950QuestProgress.MAX_QUESTS = 64)
            rows x { u16 public quest key, s32 cache-defined stage, u8 server flags }
            strictly ascending by key                                        1 + 7n bytes
```

An empty profile therefore grows by exactly **1 byte**; `Native950SkillProgressTest` gains a `V5_QUESTS`
offset constant and asserts the row count is 0 there. Versions 1–4 still decode, with the quest block
absent and the quest state empty.

### Failure policy — a bad field never fails the profile

Following the policy recorded in `STATUS.md` and `SCHEMA-V5.md`:

- `Native950QuestProgress.validateSnapshot` **never throws**. A null array, a length that is not a whole
  number of rows, or more than 64 rows becomes an empty progress; an individual row that is out of
  range, out of order, duplicated or all-zero is **dropped on its own** and every other row survives.
- `decode()` returns `false` (abandon and drain the tail) only for a structurally impossible row count.
- A stage value that is in range for the store but impossible for *this* quest is caught by the quest's
  own reader: `Native950CooksAssistant.stage()` returns "not started" for anything outside 0..2, so a
  corrupt word can never complete the quest or pay a reward. Asserted by
  `aCorruptStageReadsBackAsNotStarted` and by the acceptance.
- Server-side writers (`Native950QuestProgress.set`) *do* refuse out-of-range input with an exception,
  because every caller is server code with a cache-derived value. Only the decode path defaults.

---

## 5. Does the native journal reflect real state?

**Yes.** All three of the quest UI's surfaces now read the character's actual state for Cook's Assistant:

- **Journal** (interface 1500, the 300 server-filled text components): `Native950CooksAssistant.journal()`
  supplies "I have not started this quest." plus the cache's own summary (param 5968) and start point
  (param 7814) — which is what the wiki's 27 May 2014 patch note describes — or the in-progress entry
  with the live "I still need to get:" list, or the completed entry naming the rewards.
- **Overview**: the status line reads "Not started" / "Started" / "Completed" with no
  "- not available yet" suffix; every other one of the 362 quests keeps that suffix, because they are
  still not playable.
- **Adventures summary and quest points**: `syncKnownProgress()` now writes varp 2492 from real state
  and counts the quest's 1 point into varp 1297. The acceptance asserts the summary counts move from
  `{332,0,0}` to `{331,0,1}` and that varp 1297 becomes 1.

**What I had to fall back on:** the retail **quest-completion scroll**. No interface for it is bound in
`ui-bindings-950.json`, and the cache carries no text for it (§2). Rather than fake it, completion is
reported through the already-verified dialogue message box (1186) listing the quest name, the quest
point and each reward, plus two chat lines. Stated again in §8-2.

---

## 6. Test routes

`;;nxt cooksassistant` — walks to the Lumbridge Castle kitchen and reports the quest state.
`;;nxt cooksassistant items` gives one bucket of milk, one egg and one pot of flour;
`;;nxt cooksassistant reset` puts the quest back to not-started so the whole conversation can be
replayed; `;;nxt cooksassistant status` reports only. **None of them completes the quest or grants a
reward** — the reward is reachable only through the cook's real dialogue. The existing `;;nxt cook`
teleport is unchanged.

The route is dispatched **above** the `parts.length > 2` guard in the `;;nxt` switch, like
`level` / `retaliate` / `woodcutting`; a unit test drives the real handler on a loopback channel and
fails if it is moved back below that guard (proved by mutation, §7).

---

## 7. Commands run and results

```
$ source temp/skills4/tools.sh
$ s4_compile quest-cooks                                          -> exit 0, no output
$ bash temp/skills4/check-eol.sh quest-cooks                      -> 0 rewritten file(s) found

$ s4_run quest-cooks com.rs.game.player.client.Native950CooksAssistantAcceptance
QUEST 257: varp 2492 {1,2}, 1 qp, 300 Cooking XP, 500 x item 995, 3 x item 326 (noted), Access to the cook's range
XP SCALE: Skills.addXp turns a base 100 into 350.0 on this account; a base 300 must therefore land as 1050.0
STATE Cook's Assistant: complete.
PASS: Cook's Assistant end to end - 223 assertions ...

$ s4_test quest-cooks Native950CooksAssistantTest                 -> OK (21 tests)
$ s4_test quest-cooks Native950DevelopmentCommandWireTest Native950CookAdmissionTest \
      Native950CookingTableTest Native950DialoguesTest              -> OK (32 tests)
$ (modern947 package) Native950SkillProgressTest, Native950BindingsTest,
      Native950DevelopmentCommandsTest                              -> OK (31 tests)

Regression acceptances after `git merge master`:
  Native950QuestsAcceptance            PASS (362 quests, summary counts, legacy state, stale input)
  Native950ProductionAcceptance        PASS
  Native950ProductionUiAcceptance      PASS
  Native950CookingFourthPassAcceptance PASS
  Native950FishingCookingAcceptance    PASS
```

### The experience assertion

`Skills.addXp` applies the account rate and a flat non-combat 3.5 multiplier, and the pass brief says
that scaling "is applied inside Skills and is not yours to change". The quest hands `addXp` the wiki's
**base 300**. The acceptance measures the server's own scaling once with a reference award on another
non-combat skill at the same level and then asserts the quest's grant equals `300 × scale`, so the
assertion tests the base value rather than hard-coding this server's 3.5×.

### Mutation testing (proof the assertions have teeth)

| Mutation | Result |
|---|---|
| `mayUseStation` always true (range gate removed) | FAIL "The range is open before the quest" |
| `finish()` drops the ingredient requirement and ignores a refused reward | FAIL "finish() paid out before every ingredient arrived" |
| `;;nxt cooksassistant` moved back below the one-word guard | FAIL in `theDevelopmentRouteAcceptsItsArguments` |
| dev handler removed entirely | FAIL in the same test |
| (each reverted) | PASS again |

### What the acceptance covers

Cache pins and the definition cross-check; the router claims the Cook's Talk-to option (checked through
`Native950Interactions.npcSkill` itself, not just the quest class); the locked range refusing its own
`Cook-at` option through the encrypted object route and opening it after completion; all four intro
branches reaching the "terrible mess" pair with the transcript's exact page counts and none of them
starting the quest; refusing and the changed re-greeting; accepting and varp 2492 = 1; the directions
loop; the empty-handed branch; one-at-a-time hand-over with the item actually leaving the backpack and
a second bucket of milk being refused *without* being eaten; `finish()` refusing before every ingredient
arrives; **cancellation safety** (walking 12 tiles away kills a stale page and changes nothing);
the full-backpack refusal paying no experience, coins or sardines and leaving the quest in progress;
completion granting exactly base 300 Cooking XP, 500 coins, 3 **noted** sardines, varp 2492 = 2 and
1 quest point; a repeat `finish()` paying nothing; the journal and Adventures summary; the manual handed
out exactly once; the version-5 save round trip and restore; corrupt-row validation; and the whole
one-visit easter-egg route on a reset character.

---

## 8. Approximations, stated plainly

1. **Partial hand-over state is server-side, not a cache varbit.** Retail tracks which ingredients the
   cook already holds; this cache publishes no varbit for it (all 61,889 varbit definitions scanned,
   zero based on varp 2492). Three bits live in the save instead. The varp the client sees is still the
   cache's own 0/1/2, so nothing wrong is put on the wire — the client simply cannot see the finer
   state, exactly as it cannot on this revision's data.
2. **No quest-completion scroll.** Reported in the dialogue message box plus two chat lines. No
   interface for it is bound and the cache carries no text for it; faking one was refused.
3. **The post-quest conversation is local wording.** The transcript has no "after the quest" section.
   The single option the completed cook offers is about his range, which the
   [Cook (Lumbridge)](https://runescape.wiki/w/Cook_(Lumbridge)) page *does* document ("Talking to him
   about use of his magical range, he hands out a book called the Cook-o-matic manual") — the item and
   the fact are sourced, the two sentences around them are mine.
4. **Accept Quest is a dialogue option pair, not the Quest Overview interface.** Retail opens the
   Quest Overview for Accept Quest / Not Right Now. This port's overview deliberately has no armed
   Accept button (`Native950Quests` disables component 1500:409 so browsing can never start a quest),
   so the same two choices are offered as an ordinary option list. The **labels are the transcript's**.
5. **The refusal for using the locked range is local wording.** The wiki records the reward
   ("Permission to use the Cook-o-matic 25") but publishes no refusal line for using it beforehand.
6. **"One free backpack space" is implemented as room for the whole reward.** The transcript says one
   space; the reward is two stacks (coins and noted sardines), so the check is
   `Native950Skilling.canGiveItems` over both, which needs two free slots for a player holding neither.
   That is stricter than the transcript's sentence and is the only way to keep the grant atomic.
7. **The transcript's own reward line is stale and was not followed.** It still says
   "receives=500 coins and 20 noted sardines". The quest page's Rewards section says 3 sardines, its
   update history dates the 20 → 3 change to 10 August 2026, and cache param 7705 is 3. **3 was used.**
8. **Ingredient sources are not implemented.** Milking a dairy cow, picking eggs at the Groats' farm
   and grinding wheat at Mill Lane Mill are separate content that this quest does not own; the cook's
   directions describe them and `;;nxt cooksassistant items` supplies the three items for testing.
   Gillie Groats (NPC 3807) and Millie Miller (NPC 3806) exist in this cache but have no dialogue here.
9. **Quest experience is scaled by the server's global rate.** The quest hands `Skills.addXp` the
   wiki's base 300; this server then applies the account rate and its flat 3.5× non-combat multiplier
   to *everything*, so a player actually banks 1,050. Retail quest experience is not rate-scaled. The
   brief forbids changing that pipeline, so the base is correct and the multiplier is the server's.
10. **The old 910 `CooksAssistant` was not revived, and nothing was taken from it.**
    `game/com/rs/game/player/questing/quests/cooks_assistant/` is unregistered dead code
    (`QuestHandler` imports only `ExampleQuest`), its `CookFinishDialogue` has
    `EGG_ID = FLOUR_ID = MILK_ID = 1` — three invented placeholder ids — and its dialogue is the 2009
    special-ingredient script for items that no longer exist. It is left untouched rather than deleted,
    since deleting it is not this branch's call.

---

## 9. What a second quest would reuse, and what would still need building

**Already generic, reuse as-is:**

- `Native950QuestProgress` — keyed by the cache's public quest key, bounded, saved, field-granular on
  failure. A second quest adds a row; it needs no schema change up to 64 quests.
- The version-5 quest block in `Native950SkillProgress` — same.
- The `Native950Quests` hooks: `state()`, `syncKnownProgress()`, and the journal/overview branch. The
  only per-quest thing in them is `Native950CooksAssistant.implemented(key)`, which wants to become a
  small registry (`questKey -> implementation`) the moment there is a second quest.
- The dialogue pattern (`Dialogue` subclass + `Native950Dialogues`), the router hook shape
  (`handlesNpc` / `interact` in `npcSkill` and `processNpcSkillApproach`), the pin-file shape
  (`Native950CooksAssistantAssets` is a copy of `Native950PrayerAssets` plus a `quest` kind), and the
  acceptance shape (`Native950ProductionUiAcceptance.Fixture` + a spawned NPC + `f.response(...)`).
- `CooksAssistantPinProbe` — change the id list.

**Still to build for quest number two:**

- **A quest registry.** `implemented()`, `state()` and the journal branch should dispatch through one
  table instead of naming a class. Ten lines, but do it before the third quest, not after.
- **Quest requirements actually gating.** `Native950Quests.requirements()` already renders prerequisite
  quests, skill levels and the quest-point requirement in red/green from the cache, but nothing
  *enforces* them — Cook's Assistant has none, so this was never exercised. A quest with prerequisites
  needs a check in the start dialogue.
- **The quest-completion scroll**, if anyone can find cache evidence for the interface.
- **Multi-varbit quests.** 297 of the 362 quests keep their state in a varbit rather than a varp, and
  some have started/completed values as far apart as 5 and 175 — i.e. real intermediate stages that
  *are* published. The stage field already carries them (it is an `s32` bounded at 1,048,576), and
  `status()` already converts correctly, but `Native950CooksAssistant.setStage`'s 0..2 guard is
  per-quest and each new quest needs its own.
- **World content**: item spawns, NPC dialogues for quest-relevant NPCs, cutscenes, instanced areas
  and combat encounters are all unported. Cook's Assistant is the only quest in the catalogue that
  needs none of them, which is exactly why it was a good first one.
