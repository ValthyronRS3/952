# r5 adrenaline - implementation report (22 September 2026)

Stream `adrenaline`, branch `r5/adrenaline`, baseline `0e1d522`, worktree
`temp/top50/wt/adrenaline`. Audit: `reports/r5-adrenaline-audit-2026-09-22.md`.

> "right click the cog and selecting auto setup adds abilities to the bar. I can click the
> abilities but combat does not seem to generate adrenaline so i can not use them."

## 0. The two things the prompt asked to be separated

**(1) "No slot activation arrived" is not something the live capture can show.**
`Native950Interactions.button` calls `Native950Abilities.handle` on line 1632 and prints the
`Interface action ...` line on line 1635. `Native950ActionBar.handle` returns `true` for the gear
sprite `1430:256` and for every slot "Use" sprite `1430:66+13k`, so **every routed action-bar
input is invisible in that log**. `1430:59` appears precisely because nothing routes it
(`slotOfUse(59) = -1`, and 59 is not 256). The user's own account of auto-setup working is proof
that a `1430:256` op-2 IF_BUTTON arrived and was routed, and that input is in no log either.
So the capture cannot tell "the click never arrived" from "the click was refused in silence", and
nothing in this round claims it can. Section 3 closes the silence so the *next* capture can.

**(2) The meter is bound and published; nothing was moving it.** varp 679 is written on every
change by `Native950Abilities.refresh`. Re-derived from the cache this round rather than taken
from round 4's word (`tools/AdrenalineEvidenceProbe.java`): `1430:57` carries
`ops=[Toggle Special Attack]` and `varpTransmit=[679]`, and script 8125 - wired onto the bar by
8110 - contains both the varp-operand word `679<<8` and the literal maximum `1000`.
Every adrenaline write in the engine was an *ability activation*; `Native950MeleeCombat` granted
nothing for an ordinary swing, so a player who had never cast an ability sat at a flat 0% for ever
and could never reach an enhanced or ultimate row. **That is the defect, and it is unconditional.**

## 1. The sourcing question, settled with a citation

The cache row is still silent, and this round re-asserts that rather than quietly assuming
otherwise. All three `Basic<nbsp>Attack` structs carry `2793`, `2794`, `8170 = 1` and `5542` and
**no** `2800` (gain), `2796` (cooldown) or `2807` (level):

| book | enum row | struct | params |
| --- | --- | --- | --- |
| melee | 10147:100 | 49531 | `{2793: 100, 2794: Basic<nbsp>Attack, 2799: 0, 5542: 9, 8120: 35555, 8170: 1}` |
| ranged | 6738:100 | 52795 | `{2793: 100, 2794: Basic<nbsp>Attack, 2799: 0, 5542: 6, 8120: 35567, 8170: 1}` |
| magic | 6740:258 | 52777 | `{2793: 100, 2794: Basic<nbsp>Attack, 2799: 0, 5542: 9, ..., 8170: 1}` |

The **wiki** publishes the number, and the wiki is this project's declared source of truth for
mechanics:

* **Basic attacks**: "All basic attacks operate on a fixed 1.8 second global cooldown. They have
  no level requirements and are single-target abilities." / "Basic attacks are automatically
  triggered during combat unless this is toggled off..." / **"Like all other basic abilities, they
  generate 9% adrenaline per cast."**
* **Adrenaline** -> Gaining: **"Basic abilities, including basic attacks: +9%, with a few
  exceptions (e.g. Adaptive Strike grants 12% instead)"**.
* **Auto-attack**: "With the combat style modernisation update in March 2026, auto-attacks were
  removed from the game and replaced by basic attacks, which have the major distinction of being a
  type of ability."

Cached wikitext: `temp/top50/wiki/adrenaline/Basic_attacks.wikitext`, `Adrenaline.wikitext`,
`Auto-attack.wikitext`.

**Why that page describes THIS cache.** The 2 March 2026 Combat Style Modernisation left a
fingerprint, and this cache has all of it (`tools/AdrenalineEvidenceProbe.java`):

| update note | this cache |
| --- | --- |
| "Removed the threshold ability type from melee, ranged, and magic (Defence and Constitution thresholds remain)" | rows with `2799 == 3`: melee 10147 **0**, ranged 6738 **0**, magic 6740 **0**; Defence 6736 **4** (Reflect, Debilitate, Revenge, Devotion), Constitution 6737 **2** (Shatter, Reprisal) |
| "Introduced the enhanced ability type" | rows with `2799 == 2`: melee 4, ranged 7, magic 6, Defence 0, Constitution 0 |
| "Magic, Ranged, and Melee basic attacks have been added ... fully replacing auto-attacks" | a `Basic<nbsp>Attack` row in exactly those three books and in neither of the other two |

**Why 9% is 90 units here.** Of the 29 rows this cache marks `2799 == 1` (basic), **27 carry
`2800 = 90`**; the only exceptions are Adaptive Strike (`120`) and the Constitution row Siphon
(`0`). That is the Adrenaline page's sentence verbatim, so in this cache 9% is 90 units of the
0..1000 meter. The *percentage* is the wiki's, with the citation above; the *unit conversion* is
the cache's own; neither is reasoned to.

`Native950AdrenalineMeter.verifyCacheBindings()` re-derives every row of both tables at startup, so
a cache that goes back to the pre-modernisation combat model, or changes what a basic's gain is
worth, refuses the feature instead of applying a number the wiki no longer covers for it.

## 2. What was implemented

**`Native950AdrenalineMeter`** (new, stream-owned): the contract above -
`BASIC_ATTACK_GAIN = 90`, `BASIC_ATTACK_TICKS = 3` (the wiki's fixed 1.8 s = three 0.6 s ticks),
`VARP = 679`, `MAX = 1000`, the three Basic Attack rows, `afterBasicAttack(int)`, and
`verifyCacheBindings()`. It re-hashes 15 pins and re-derives the meter, the three rows, the
modernisation census and the gain census. Reached from the existing `Native950Abilities.verify()`,
so there is no new startup hook.

**`Native950Abilities.basicAttack(Player)`** (new): the session-owned gain. It refuses when the
session is not live, refuses inside the three-tick cadence gate, marks the combat stance (so the
out-of-combat drain restarts), adds 90 clamped to 1000, counts the cast, and calls `refresh` so the
varp 679 frame leaves on the same tick. `reset` clears the gate with everything else.
`basicAttacks(Player)` exposes the cast count so a test can assert a window exactly.

**`Native950MeleeCombat.afterMovement`** (one line): after `abilityUsed=ability!=null;` and inside
the `paid` branch, `if(!abilityUsed)Native950Abilities.basicAttack(player);`. One call covers melee,
ranged and magic, because all three styles reach that same main-hand swing.

**The causal chain, end to end.** `Native950Session.tickInput` calls `Native950Abilities.tick` every
world tick; the world loop calls `Native950MeleeCombat.afterMovement`, which is the method that
produced the `Melee hit 32769 -> 1239` lines in the live capture; a swing that is not an ability
now calls `basicAttack`, which adds 90 and writes `VARP_LARGE(679, value)` straight to the player's
channel; component `1430:57` is authored to repaint on varp 679 and script 8125 draws the bar from
varp 679 against 1000. Every link except the last is asserted in the acceptance from decoded
encrypted frames. **The last link - the client actually repainting the bar sprite - cannot be
proven headlessly and is not claimed here.** What is new and testable live is that the value now
changes at all; before this round it never did, which is why nobody could tell.

> **Corrected by the verification pass (see the last section).** The repaint link *can* be shown
> from the client's own authored scripts, and is now a binding rather than a hope: `1430:57` has
> `varpTransmit=[679]` **and** `onVarpTransmit=[8121, self]`; disassembled, script 8121 is
> `iload 0 ; push 1 ; gosub 8125 ; return`, and 8125 is `... getvar 679<<8 ; push 1000 ; ... gosub
> 8126`, where 8126 scales the value by 100 to produce the percentage the player reads. Only the
> pixels themselves are unverified.

**Silent refusals closed** (defect b of the audit). Five ability-admission paths returned without a
word, which is exactly what a lost packet looks like:

* `Native950ActionBar.handle`: a slot click on a bar this server does not believe is mounted now
  says "Your action bar is not open." A forged option, slot or item stays silent, because that is
  not something a player can produce.
* `Native950OffensiveAbilities.queue` and `castSelf`: `readyRefusal` names the reason - unmounted
  bar, closed Powers page, stunned, area controller, still moving, or a generic refusal.
  `revolution` and the post-callback rechecks stay silent: they run with no click behind them.
* `Native950Abilities.cast` (Anticipation): `blockedReason` does the same for the defensive row.

## 3. What is deliberately NOT modelled, and why

* **The off-hand swing is not a second basic attack.** The modern model has one basic attack per
  global cooldown; the pre-modernisation per-hand, per-speed adrenaline scaling was deleted from the
  game by the same update this cache carries (Auto-attack: "this amount was increased for
  slower-hitting weapons but reduced for off-hand weapons" - past tense, deleted content).
* **This engine still swings at the weapon's own attack rate**, not the modernised fixed 1.8 s.
  Rather than rewrite the combat cadence, the gain is capped at one cast per three ticks, which is
  the wiki's own figure, so a weapon faster than three ticks cannot out-generate retail. On this
  engine's weapon speeds the cap never binds; it is a bound, not a simulation of the retail rate.
  A slower weapon therefore generates more slowly than retail would. Stated, not hidden.
* **No multipliers**: Invigorating, Fury of the Small, Impatient, adrenaline/replenishment potions,
  Divert, Siphon, Leech Adrenaline, Natural Instinct, Persistent Rage, boss drains and PvP effects
  are all out of scope and unimplemented.
* **Weapon special attacks** (`1430:57` "Toggle Special Attack", and the `1430:59` toggle the live
  capture recorded) are not routed by any stream; this round does not route them either, because
  the adrenaline cost of a special attack is per-weapon data nothing here publishes.
* **The drag and the slot click** belong to the sibling `abardrag` stream. This stream changes no
  event mask and no drag routing.

## 4. Cache pins

`resources/native950/adrenaline-950.properties` (new, stream-owned; generated verbatim by
`tools/AdrenalinePinProbe.java`): `revision=950` plus **15** SHA-256 pins of raw definition bytes -
`iface.1430.55/56/57/59` (the meter band, index 3), `script.8110`, `script.8121` and `script.8125`
(index 12; 8121 added by the verification pass below),
`struct.49531/52795/52777` (index 22, `id/32`, `id&31`) and `enum.10147/6736/6737/6738/6740`
(index 17, `id>>>8`, `id&0xff`). No other stream's pin file or TSV was touched.

## 5. Tests and results

Commands are from `temp/top50/tools.sh`.

| command | result |
| --- | --- |
| `t5_compile adrenaline` | ok (full worktree) |
| `t5_run adrenaline com.rs.game.player.client.Native950AdrenalineAcceptance` | **PASS** - 1357 checks, 8 encrypted inputs, 356 decoded encrypted frames |
| `t5_run ... Native950AbilityBarAcceptance` | PASS - 14293 checks, 95 encrypted inputs, 3733 frames |
| `t5_run ... Native950AbilitiesAcceptance` | PASS - 849 checks |
| `t5_run ... Native950OffensiveAbilitiesAcceptance` | PASS - 1610 checks |
| `t5_run ... Native950MeleeAcceptance` | PASS |
| `t5_run ... Native950MeleeFourthPassAcceptance`, `Native950CombatRowsAcceptance`, `Native950CombatDataAcceptance`, `Native950LifeSignsAcceptance`, `Native950CombatStylesAcceptance`, `Native950FamiliarCombatAcceptance`, `Native950EclipsedSoulAcceptance`, `Native950ProjectilesAcceptance`, `Native950NpcAttackAnimationsAcceptance` | PASS (regression sweep) |
| `t5_test adrenaline Native950AdrenalineTest` | OK (8 tests) |
| `t5_test adrenaline Native950OffensiveAbilitiesTest Native950MeleeCombatTest Native950MeleeSafetyTest Native950CombatInputTest` | OK (80 tests) |
| `t5_check_eol adrenaline` | `--- 0 rewritten file(s) found` |

**The regression that fails before the fix.** `Native950AdrenalineAcceptance` section 1 drives 24
real world ticks of plain combat with no ability input at all and asserts that at least four basic
attacks generated, that each one added exactly 90, that each one put the new value on the wire as
varp 679, and that no two generated inside three ticks. Disabling the single
`Native950MeleeCombat` hook and recompiling turns that into:

```
AssertionError: ordinary combat produced at least four basic attacks in 24 ticks, got 0
```

which is the baseline behaviour, i.e. the user's report. The hook was restored and the acceptance
re-run green. Section 6 (the loud refusals) likewise fails at baseline, where those paths returned
without a message.

**What the new acceptance proves**, all through real encrypted inputs and real engine ticks:

1. login publishes the meter at 0% on varp 679;
2. the user's own route - an encrypted op-2 IF_BUTTON on `1430:256` - fills the bar;
3. ordinary combat generates 9% per swing, on the wire, at most once per three ticks;
4. an enhanced row is refused one unit below its cost, **out loud**, and queues once ordinary
   combat alone has carried the bar to 25% - the loop the user could not complete;
5. the ability swing itself counts no basic attack, so a cast is paid for once;
6. a basic queues and lands at 0% adrenaline, and the defensive basic activates at 0%;
7. the 17-tick stance and the 5%-per-two-ticks drain are unchanged;
8. an unmounted bar and a stunned player both produce a message instead of silence.

## 6. Files

New:
`game/com/rs/game/player/client/Native950AdrenalineMeter.java`,
`game/com/rs/game/player/client/Native950AdrenalineAcceptance.java`,
`tests/modern947/Native950AdrenalineTest.java`,
`resources/native950/adrenaline-950.properties`,
`tools/AdrenalinePinProbe.java`, `tools/AdrenalineSourceProbe.java`,
`tools/AdrenalineEvidenceProbe.java`,
`reports/r5-adrenaline-audit-2026-09-22.md`, this report.

Changed:
`game/com/rs/game/player/client/Native950Abilities.java` (the gain, the cadence gate, the cast
counter, the meter verification hook, `blockedReason`),
`game/com/rs/game/player/client/Native950OffensiveAbilities.java` (`readyRefusal` on the two click
paths),
`game/com/rs/game/player/client/Native950MeleeCombat.java` (**one line**: the hook),
`game/com/rs/game/player/client/Native950ActionBar.java` (**three lines**: a message on an
unmounted-bar slot click, in `handle`),
`game/com/rs/game/player/client/Native950AbilityBarAcceptance.java` and
`game/com/rs/game/player/client/Native950OffensiveAbilitiesAcceptance.java` (assertions that were
running totals over windows in which ordinary swings now generate are now exact deltas from the
bar at the moment the cast was paid for, which is a stricter statement than the constants they
replace).

**Merge note.** `Native950ActionBar.java` is also edited by the sibling `abardrag` stream, in
`drag()` and in the class javadoc; this stream's edit is in `handle()` and does not overlap.
`Native950AbilityBarAcceptance.java` is edited by both: abardrag changes the mask assertions,
this stream changes the adrenaline assertions.

## 7. Persistence

**None.** No new feature tag. Adrenaline is session state by the wiki's own rule - "Logging out or
hopping worlds will reset the player's adrenaline" - and the cast counter and cadence gate live in
the same session state.

## 8. Live test - one attempt that distinguishes fixed from broken

1. Log in. Look at the adrenaline number beside your life points: **0%**.
2. Right-click the cog on the action bar, choose **Auto-setup Action Bar**. The bar fills and the
   chat says "Action bar set up with N ability/abilities." (unchanged from round 4).
3. **Attack any creature and just watch the meter for ten seconds, pressing nothing.**
   * **Fixed:** it climbs in 9% steps - 9, 18, 27, 36 ... - roughly one step every swing, and stops
     at 100%.
   * **Broken:** it stays on 0%.
   This single step is the whole round. Everything else below is diagnosis.
4. Stop attacking and walk away. After about ten seconds out of combat the number starts falling by
   5% every 1.2 seconds until it reaches 0%.
5. Attack again, and with the meter at 0% click the slot holding **Anticipation** - auto-setup
   sorts basics by level first, and Anticipation is the lowest (Defence 3), so it is slot 1 for any
   character with 3+ Defence. It should fire immediately and the meter should jump to 9%: a basic
   costs nothing, so 0% is never a dead end.
6. Keep attacking until the meter passes **25%**, then click the slot holding **Hurricane** (it is
   on the bar only at 37+ Attack; with a lower Attack level auto-setup places no enhanced row and
   this step does not apply). It should fire on the next swing and the meter should drop by 25%.
   Below 25% the same click says "You need 25% adrenaline to use Hurricane." - that message
   appearing *at all* is itself the proof that the slot click reaches the server.
7. If clicking a slot still does nothing at all, **read the chat box**: it now always says why -
   "Your action bar is not open.", "You are stunned.", "You cannot use abilities here.",
   "You are still moving.", "Attack a nearby creature before using X.", or the ability's own
   level/cooldown/gear refusal. **Silence from a slot click now means the input never reached the
   server** (the `abardrag` stream's question), and that distinction did not exist before this
   round.

## Verification (adversarial)

Verified against baseline `0e1d522` in the same worktree. Every claim below was re-derived from the
cache, the wiki, the live capture or a re-run of the programs; nothing was accepted because an
acceptance printed PASS. Two defects this round tried to fix had already been "fixed" once with
passing acceptances, so the standard applied here was the causal chain from the change to what the
player sees.

### The chain the whole round rests on, checked link by link

The implementation report said the last link - the client repainting when varp 679 changes - could
not be shown headlessly. **It can, and it now is.** Decoding the client's own CS2 with
`tools/verify_950_ui_scripts.py` and the `opcodeMap947to950` of
`protocol-analysis/ui-scripts-950-evidence.json` (950 `getvar` is `0x5d7`; the probe's 947 `0x1ca`
was the wrong opcode, see below):

| link | evidence |
| --- | --- |
| a swing calls `basicAttack` | `Native950MeleeCombat.afterMovement`, inside the `paid` branch, `if(!abilityUsed)` |
| the session exists and its clock runs live | `Native950Session` line 141 `attach`, line 229 `Native950Abilities.tick` in `tickInput` every world tick |
| the value reaches the wire | `Native950Abilities.refresh` -> `Native950Packets.varp(679, value)` written straight to the channel. It is **not** an `Native950IdMap`-resolved id, so it cannot be dropped the way the live capture's `sendConfig(895, ...)` was ("id is not bound in the 947 table" lives in `Native950PacketDispatcher`, which this path does not use) |
| nothing else moves varp 679 | `grep 679` over `game content core network npc api`: only `Native950Abilities.refresh` |
| the client re-runs a script on the change | `1430:57` `varpTransmit=[679]` **and** `onVarpTransmit=[8121, self]` |
| script 8121 | `iload 0 ; push 1 ; gosub 8125 ; return` (4 instructions, disassembled) |
| script 8125 | `iload 0 ; getvar 173824 (= 679<<8) ; push 1000 ; ... ; gosub 8126` |
| script 8126 | generic meter drawer: `push 100 ; scale` on the value - the percentage the player reads, plus the bar fill |

Only the pixels are unproven now. This pass turned that chain into a *binding*:
`METER_TRANSMIT = 8121` is pinned (`script.8121`) and `verifyCacheBindings()` refuses if 1430:57
stops repainting through it or if 8121 stops calling 8125. Negative test: setting `METER_TRANSMIT`
to 8122 and re-running makes the acceptance die with
`IllegalStateException: 950 component 1430:57 no longer repaints through script 8122 when varp 679 changes`,
so the new gate is not vacuous.

### Spot checks

| # | claim | verdict | evidence |
| --- | --- | --- | --- |
| 1 | branch is four commits on `0e1d522`, head `3590328`, tree clean | CONFIRMED | `git log --oneline 0e1d522..HEAD`, `git status --porcelain` empty |
| 2 | `t5_compile adrenaline` succeeds | CONFIRMED | re-run, no output |
| 3 | wiki: "Like all other basic abilities, they generate 9% adrenaline per cast." | CONFIRMED | `wiki/adrenaline/Basic_attacks.wikitext`, verbatim |
| 4 | wiki: "All basic attacks operate on a fixed 1.8 second global cooldown." | CONFIRMED | same page, first line |
| 5 | wiki Adrenaline -> Gaining: "Basic abilities, including basic attacks: +9%, with a few exceptions (e.g. Adaptive Strike grants 12% instead)" | CONFIRMED | `Adrenaline.wikitext` line 134 |
| 6 | wiki Auto-attack: removed March 2026, replaced by basic attacks | CONFIRMED | `Auto-attack.wikitext` line 6; page carries `{{Deleted content}}` |
| 7 | per-hand / per-weapon-speed auto-attack scaling is deleted content, so no off-hand gain | CONFIRMED | same page, line 12, past tense under the deleted-content banner |
| 8 | 29 rows carry `2799 == 1`; 27 of them `2800 == 90` | CONFIRMED | probe census: 8+7+4+4+6 = 29, 27 nineties |
| 9 | the only exceptions are Adaptive Strike (120) and Constitution Siphon (0) | CONFIRMED | probe section (3) |
| 10 | thresholds (`2799 == 3`) gone from melee/ranged/magic, kept on Defence (4) and Constitution (2) | CONFIRMED | probe section (2) |
| 11 | enhanced (`2799 == 2`) present in melee 4, ranged 7, magic 6 | CONFIRMED | probe section (2) |
| 12 | Basic Attack rows 10147:100=49531, 6738:100=52795, 6740:258=52777 | CONFIRMED | probe section (4b) |
| 13 | those rows publish no `2800`, `2796` or `2807` | CONFIRMED | probe section (4b): all null |
| 14 | the row name is the literal `Basic<nbsp>Attack` (17 chars, not a space) | CONFIRMED | probe section (1) |
| 15 | script 8125 reads varp 679 against the literal 1000 | CONFIRMED | full disassembly, not a byte search: `getvar 173824`, `push 1000` |
| 16 | 8110 wires 8125 onto the bar | CONFIRMED | 8110 tail: `push 93716537 (=1430:57) ; push 0 ; gosub 8125` |
| 17 | `1430:57` is `ops=[Toggle Special Attack] varpTransmit=[679]` | CONFIRMED | component read |
| 18 | "the client repainting the bar cannot be proven headlessly" | REFUTED (understated) | `onVarpTransmit=[8121,self]`, 8121 -> 8125 -> 8126; now asserted and pinned |
| 19 | `AdrenalineEvidenceProbe` prints `readsVarp679=false` | REFUTED (false negative) | it scanned for the **947** opcodes 0x1ca/0x195 in **950** bytes; 950 is 0x5d7/0x3e5. Fixed |
| 20 | "re-hashes 19 pins" / "19 SHA-256 pins" | REFUTED | the file held 14 (4 iface + 2 script + 3 struct + 5 enum). Report corrected; the count is now 15 with `script.8121` |
| 21 | the pins are SHA-256 of raw definition bytes | CONFIRMED | 8110 and 8125 reproduced byte-identically through an independent python reader |
| 22 | struct split `id/32, id&31` matches the running readers | CONFIRMED | `Native950BuffBar`, `Native950CombatStyles` (`struct>>>5, struct&31`) |
| 23 | the probe's javadoc calls that split `id>>>8, id&0xff` | REFUTED (comment only) | the code is correct; the comment is fixed |
| 24 | `Native950MeleeCombat` is **one line** and does not reformat | CONFIRMED | diff: one statement plus three comment lines inside the existing `paid`/`abilityUsed` branch |
| 25 | `Native950ActionBar` is three lines in `handle()` only | CONFIRMED | diff; `drag()` and the class javadoc (the abardrag stream's area) untouched |
| 26 | one hook covers melee, ranged and magic | CONFIRMED | all three styles reach the same main-hand swing; the ranged and magic damage branches follow the hook |
| 27 | an unpaid swing generates nothing | CONFIRMED | the hook sits inside the `else` of `if(!paid)` |
| 28 | an ability swing is not also a basic attack | CONFIRMED | `if(!abilityUsed)`; acceptance section 3 asserts the cast tick counts no basic attack |
| 29 | the 1.8 s cadence is a ceiling, not a rewrite of the swing rate | CONFIRMED | `basicAttackUntil = tick + 3`; slower weapons still generate more slowly, and the report says so |
| 30 | the ability clock advances on a live server | CONFIRMED | `Native950Session.tickInput` line 229, every world tick, before the combat phases |
| 31 | the session state exists for an ordinary logged-in player | CONFIRMED | `Native950Session` line 141; independently, the user's auto-setup working proves `attach` ran |
| 32 | varp 679 cannot be dropped the way the capture's `sendConfig(895)` was | CONFIRMED | `Native950Packets.varp` resolves no id; the "not bound in the 947 table" path is `Native950PacketDispatcher` only |
| 33 | nothing else in the engine writes varp 679 | CONFIRMED | grep over all source roots |
| 34 | routed action-bar inputs are invisible in the live log | CONFIRMED | `Native950Interactions.button` calls `Native950Abilities.handle` (line 1632) before the `println` (line 1635); `Native950ActionBar.handle` returns true for `1430:256` and every `1430:66+13k` |
| 35 | `1430:59` appears because nothing routes it | CONFIRMED | `slotOfUse(59) = -1`, `59 != 256` |
| 36 | the prompt's "no slot activation arrived" is not established by the capture | CONFIRMED (the refutation is right) | the capture holds exactly one `1430:*` line in 1017, and routed inputs are unlogged. It equally does **not** show that one *did* arrive; the report claims neither |
| 37 | the new acceptance drives real encrypted input, not helper calls | CONFIRMED | ISAAC-keyed bytes through `Native950GameTransport`; its `VARP_LARGE` decoder matches `Native950Packets.varp` byte for byte |
| 38 | FAILS-BEFORE-THE-FIX | CONFIRMED by re-running it | hook disabled and recompiled: `AssertionError: ordinary combat produced at least four basic attacks in 24 ticks, got 0`; restored and green |
| 39 | drain check "a stopped encounter casts no basic attacks" | REFUTED | it compared `basicAttacks(p)` with itself - a tautology behind a PASS line. Fixed to an exact delta |
| 40 | `Native950AdrenalineTest.elevenCastsFillAnEmptyBar` | REFUTED (name and doc) | it asserts twelve casts (1000/90 = 11.1). Renamed and the javadoc corrected |
| 41 | acceptance figures: Adrenaline 1357, Abilities 849, Offensive 1610, Melee PASS | CONFIRMED | re-run; Adrenaline is 1358 after the contract check added here |
| 42 | ability bar "14293 checks, 3733 frames" | REFUTED as an exact figure | reproduced at 14299, 14299 and 14296: several loops are bounded by pending state, so the counter is not deterministic. The PASS is reproducible; the number is a sample |
| 43 | JUnit: 88 tests OK across the five classes | CONFIRMED | re-run |
| 44 | the nine-program regression sweep passes | CONFIRMED | all nine re-run here, exit 0 |
| 45 | `t5_check_eol adrenaline` prints `0 rewritten` | CONFIRMED | re-run after these fixes |
| 46 | no persistence change, no new feature tag | CONFIRMED | the state lives in `getTemporaryAttributtes`; action-bar tag 18 unchanged |
| 47 | drain is 17 idle ticks then 50 units per 2 ticks (10.2 s, then 5% per 1.2 s) | CONFIRMED | `Native950AbilityBook.STANCE_TICKS/DRAIN/DRAIN_INTERVAL` and `drained()` |
| 48 | `readyRefusal` names the real reason | CONFIRMED with one caveat | it covers every condition `ready()` tests except `isLocked`/`closeInterfaceLocked`, which fall to the generic "You cannot use an ability right now." |
| 49 | live step 5: the first slot is Anticipation | CONFIRMED conditionally | auto-setup sorts basics by level, and Anticipation is Defence **3**, the lowest registered basic - so slot 1 for any character with 3+ Defence. Qualified in the step |
| 50 | live step 6: Hurricane is on the bar | CONFIRMED conditionally | Hurricane is Attack 37; below that auto-setup places no enhanced row. Qualified in the step |
| 51 | no OSRS numbers, no invented ids, no consumption before checks | CONFIRMED | every number is either the RS3 wiki's with a citation or a cache read, and the gain is added only after the swing is paid for |

### Fixes made by this pass

1. `Native950AdrenalineMeter`: pinned `script.8121` and asserted the repaint path - 1430:57's
   `onVarpTransmit` hook must be 8121, and 8121 must call 8125. Shown to bite by a negative run.
2. `Native950AdrenalineAcceptance`: the tautological drain check now compares against a recorded
   cast count, and a contract check names the repaint chain.
3. `tools/AdrenalineEvidenceProbe`: `readsVarp` used 947 opcodes against 950 bytes and printed a
   false negative that contradicted the class it was evidence for; its struct-split javadoc was
   wrong. Both fixed, and the probe now prints script 8121 as well.
4. `tools/AdrenalinePinProbe` and `resources/native950/adrenaline-950.properties`: `script.8121`.
5. `Native950AdrenalineTest`: the "eleven casts" test asserts twelve; renamed and documented.
6. This report: 19 pins -> 15, the repaint link corrected from "cannot be proven" to the
   disassembled chain, and the two live steps that assume particular levels qualified.

### Unresolved

* **High: none.** Nothing found here blocks merging.
* Low: the ability-bar acceptance's printed check count is not deterministic, so the number cannot
  be used as a regression signal on its own (the PASS can).
* Low: `readyRefusal` reports `isLocked` and `closeInterfaceLocked` as the generic refusal rather
  than naming them, so a live report of "You cannot use an ability right now." will not say which
  lock it was.
* Low (not this stream): whether an IF_BUTTON on a slot sprite reaches the server at all is still
  open and belongs to `abardrag`. This round makes the next capture able to answer it, because a
  slot click that reaches the server now always produces a message.
* Low (not this stream): `ui-bindings-950.json` attributes script 8129 to `1430:57`'s `onOp`; the
  cache puts it on `1430:59`. Recorded by the audit, still owned by whoever maintains that table.
