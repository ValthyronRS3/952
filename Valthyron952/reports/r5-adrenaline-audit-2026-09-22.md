# r5 adrenaline - audit (22 September 2026)

Baseline `0e1d522`. Worktree `temp/top50/wt/adrenaline`, branch `r5/adrenaline`.

User report, playing the deployed build:

> "right click the cog and selecting auto setup adds abilities to the bar. I can click the
> abilities but combat does not seem to generate adrenaline so i can not use them."

The prompt asks two questions to be separated with evidence before anything is built. Both are
answered below, and one of the two answers **refutes the premise the prompt was written on**.

## 1. Does the live capture prove that no slot activation reached the server? No - it cannot.

The prompt states: *"in that whole session the only action-bar input the client sent was
`Interface action 1430:59`. No slot activation arrived."*

That inference does not hold. `Native950Interactions.button(...)`
(`game/com/rs/game/player/client/Native950Interactions.java:1622`) runs its owned handlers
**before** it prints anything:

```
private void button(Native950Actions.InterfaceAction action) {
    ... eleven handlers ...
    if(Native950Abilities.handle(player,action))return;             // line 1632
    if(Native950Emotes.handle(player,action,this::walking))return;
    System.out.println("[Valthyron952] Interface action " + ...);    // line 1635
```

`Native950Abilities.handle` delegates to `Native950ActionBar.handle`, which returns **true** for
every component of 1430 it owns: the gear sprite `1430:256` (`if(a.componentId()==SETTINGS)return
settings(p,a);`) and every slot "Use" sprite `1430:66+13k` (`int slot=slotOfUse(...); if(slot<0)
return false;` - a real slot never reaches that `false`). So:

* an action-bar **slot click** is routed and therefore **never printed**;
* an **auto-setup** click is routed and therefore **never printed**;
* `1430:59` is printed *because it is not routed*: `slotOfUse(59) = -1` and 59 != 256.

The log line is a record of *unrouted* interface actions only. It is silent about every
action-bar input that worked. The user's own sentence - "right click the cog and selecting auto
setup adds abilities to the bar" - is direct evidence that a `1430:256` op-2 IF_BUTTON *did*
arrive and *was* routed, and that input appears in no log either.

`1430:59` itself is named from the cache (`tools/AdrenalineSourceProbe.java`): `type=5 mask=0x2
ops=[Toggle] onOp=[8129, 93716536]`, and `93716536 = (1430<<16)|56`. It is the toggle beside the
adrenaline bar whose client hook 8129 acts on `1430:56` (which transmits on varp 462). Its
neighbour `1430:57` is `ops=[Toggle Special Attack] varpTransmit=[679]`, and RS3 wiki,
*Adrenaline*, says "Clicking the adrenaline bar activates the Weapon Special Attack ability". So
the one action-bar input in the capture is a click in the **adrenaline / special-attack band** of
the bar - which is what a player does when the meter appears stuck - and no stream routes it. It
is *not* a slot activation, and its presence in the log is because of that, not because it is the
only input the client sent. (`ui-bindings-950.json` attributes script 8129 to `1430:57`'s `onOp`;
the cache read above puts it on `1430:59`. The existing note is one component out. Recorded, not
fixed here - it belongs to whoever owns that binding table.)

**Verdict: the capture cannot distinguish "the click never arrived" from "the click arrived and
was refused silently". This audit therefore claims neither. What it can and does establish is the
second failure, below, which is unconditional.**

## 2. Is the meter bound? Yes. Is anything moving it in ordinary combat? No.

**Bound.** `Native950Abilities.refresh` writes varp 679 on every change
(`p.getVarsManager().setVar(679,value)` plus an explicit `Native950Packets.varp(679,value)` frame),
and the binding is re-derived here rather than taken from the previous round's word:

| fact | evidence (this pass) |
| --- | --- |
| `1430:57` repaints on varp 679 | `varpTransmit=[679] onVarpTransmit=[8121,...]`, `tools/AdrenalineEvidenceProbe.java` |
| `1430:57` is the adrenaline/special bar | its own `ops=[Toggle Special Attack]`; RS3 wiki *Adrenaline*: "Clicking the adrenaline bar activates the Weapon Special Attack ability" |
| the meter's scale is 0..1000 | script 8125 (wired to the bar by 8110) contains the operand `679<<8` and the literal `1000`; `ui-bindings-950.json` `/vars/adrenaline` = varp 679, max 1000 |

**Never moved.** Every adrenaline write in the engine is an *ability activation*:
`Native950AbilityBook.afterActivation` (basics add struct 2800, enhanced/ultimates subtract 2798),
called from `Native950OffensiveAbilities.consume`/`castSelf` and `Native950Abilities.cast`.
`Native950MeleeCombat.afterMovement` grants **nothing** for an ordinary swing. Three previous
rounds refused to invent a number for it. So a player who has not yet cast an ability sits at 0%
for ever, and the meter - correctly bound, correctly published - shows a flat 0%. That is exactly
what the user described.

The live capture backs this: it contains **109** `Melee hit 32769 -> ...` lines (the player
hitting a creature) and no adrenaline could have moved for any of them.

## 3. Can a player at 0% use a basic ability today?

Yes, in principle: `Ability.requirement()` is 0 for `BASIC`, so `adrenalineRefusal` passes at 0.
But **five of the admission paths refuse in complete silence**, which is indistinguishable from
"the click never arrived" and is a plausible account of what the user experienced:

| `Native950OffensiveAbilities.queue` refusal | silent? |
| --- | --- |
| `!ready(p,s,bar,book)` (mount, lock, stun, forced movement, pending step, area controller) | **silent** |
| `s.pending!=null \|\| Native950Abilities.globalBlocked(p)` | **silent** |
| `processButtonClick` refusing | **silent** |
| every post-callback recheck | **silent** |
| classic mode / level / cooldown / adrenaline / no target / gear | message |

`Native950Abilities.cast` (Anticipation) has the same hole: `if(blocked(p))return;`.

## Defects and work

| # | Defect | Priority |
| --- | --- | --- |
| a | Ordinary combat generates no adrenaline at all, so thresholds and ultimates are unreachable and the meter is a flat 0% | **blocking** |
| b | Five ability-admission refusals are silent, so "I clicked and nothing happened" cannot be told from "the click was lost" | high |
| c | The adrenaline binding was asserted from a previous round's report rather than re-derived and pinned by an owner | medium |

Out of reach / not attempted, stated rather than built:

* whether client opcode 12 (drag) or an IF_BUTTON on `1430:66+13k` reaches the server at all -
  owned by the sibling **abardrag** stream. Nothing here changes the drag routing or any event
  mask; this stream's only edit to `Native950ActionBar` is a message on an unmounted-bar slot
  click, in `handle`, which does not overlap that stream's hunks (`drag` and the class javadoc).
* the special-attack route on `1430:57`/`1430:59` (no weapon special-attack contract exists on
  this server, and the adrenaline cost of one is per-weapon data nothing here publishes).
* per-weapon and off-hand auto-attack adrenaline scaling: removed from the game by the same
  update this cache carries (section 4), so there is nothing left to model.

## 4. The sourcing question, settled

The wiki **does** publish the number, and it is cross-checkable against this cache.

* RS3 wiki, **Basic attacks**: "All basic attacks operate on a fixed 1.8 second global cooldown.
  They have no level requirements and are single-target abilities." / "Basic attacks are
  automatically triggered during combat unless this is toggled off..." / **"Like all other basic
  abilities, they generate 9% adrenaline per cast."**
* RS3 wiki, **Adrenaline** -> Gaining: **"Basic abilities, including basic attacks: +9%, with a
  few exceptions (e.g. Adaptive Strike grants 12% instead)"**.
* RS3 wiki, **Auto-attack**: "With the combat style modernisation update in March 2026,
  auto-attacks were removed from the game and replaced by basic attacks, which have the major
  distinction of being a type of ability."

So the engine's ordinary swing *is* the modern basic attack, and the wiki states its gain outright.

**This cache is the post-modernisation game, so the current wiki page describes this revision**
(`tools/AdrenalineEvidenceProbe.java`):

| modernisation change (Adrenaline update history, 2 March 2026) | this cache |
| --- | --- |
| "Removed the threshold ability type from melee, ranged, and magic (Defence and Constitution thresholds remain)" | rows with 2799==3: melee 10147 **none**, ranged 6738 **none**, magic 6740 **none**; Defence 6736 **4** (Reflect, Debilitate, Revenge, Devotion), Constitution 6737 **2** (Shatter, Reprisal) |
| "Introduced the enhanced ability type" | rows with 2799==2: melee 4, ranged 7, magic 6, Defence 0, Constitution 0 |
| "Magic, Ranged, and Melee basic attacks have been added ... fully replacing auto-attacks" | a `Basic<nbsp>Attack` row in exactly those three books: 10147:100 -> struct 49531, 6738:100 -> struct 52795, 6740:258 -> struct 52777; none in Defence or Constitution |

**What "9%" is in this cache's units.** Of the 29 rows this cache marks `2799 == 1` (basic),
**27 carry `2800 = 90`**; the only exceptions are Adaptive Strike (`120`) and the Constitution row
Siphon (`0`). That is the Adrenaline page's sentence verbatim - "+9%, with a few exceptions (e.g.
Adaptive Strike grants 12% instead)" - so in this cache **9% = 90 units** of the 0..1000 meter.
The gain to implement is therefore not a guessed number: the *percentage* is wiki-published and
the *unit conversion* is the cache's own.

**What the cache does not say.** The three Basic Attack structs carry no `2800` (gain), no `2796`
(cooldown) and no `2807` (level) at all - only `2793`, `2794`, `8170 = 1` (single target) and
`5542`. The previous rounds were right that the row carries no gain. It is the *wiki*, this
project's declared source of truth for mechanics, that supplies 9% and the 1.8 s global cooldown,
with the citation above.

## Plan

1. New stream-owned `Native950AdrenalineMeter`: the wiki contract (9% per basic attack, 1.8 s =
   3 ticks between casts), the meter's varp and scale, and a `verifyCacheBindings()` that
   re-hashes a new `resources/native950/adrenaline-950.properties` **and** re-derives every fact
   in the two tables above, so a cache that moves back to the pre-modernisation model refuses the
   gain instead of applying a number the wiki no longer covers.
2. `Native950Abilities.basicAttack(Player)`: the session-owned gain, bounded by the 3-tick global
   cooldown, marking combat and publishing varp 679 on the spot.
3. One-line hook in `Native950MeleeCombat.afterMovement` on the main-hand swing that is not an
   ability, which covers melee, ranged and magic alike.
4. Break the silence on the ability-admission refusals (defect b).
5. Acceptance: real encrypted inputs, real ticks, the varp 679 frames decoded off the wire,
   0% -> basic -> threshold reachable, and regressions for the drain and the gate.
