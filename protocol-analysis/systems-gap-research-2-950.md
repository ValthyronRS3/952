# Items 6-12: implementation research (15 September 2026)

Research only. No gameplay code was changed and nothing was deployed. Every number below was measured
against the installed `Valthyron952` tree and the read-only 950 cache on 15 September 2026.

**Two of the seven briefs are out of date: item 8 is already finished, and item 7 describes a stub
that is not a stub.** Both are covered in full below rather than skipped.

---

## 6. NPC dialogue at scale — [SYSTEM][DATA]

### What exists

`Native950Dialogues` is **209 lines** and is a *rendering primitive*, not a conversation engine:
`open(interfaceId)`, `speech(playerSpeech, entityId, animationId, title, ...)`, `options(title,
options...)`, `message(continueEnabled, text)`, plus head rendering. It is proven and is what every
working conversation draws through.

Each conversation above that is a hand-written Java class, started by naming it:

```java
player.getDialogueManager().startDialogue(new Native950CookDialogue(npc));   // Native950CooksAssistant:221
player.getDialogueManager().startDialogue(new Native950SlayerDialogue(npc, quick)); // Native950Slayer:97
```

Six real native conversations exist: Cook, Slayer, Familiar, FamiliarStorage, Dungeoneering,
BarbarianFishing (the other three `Native950*Dialogue*` files are the framework and two smokes).
The 910 tree has **361** dialogue classes under `game/com/rs/game/player/dialogue/impl`, but they are
910-era and dispatch by class name.

**The scale gap in one line: 6 native conversations against 2,397 distinct NPC ids across 9,096 spawn
rows in `data/npcs/spawns.json`.**

### The wiki route is real and machine-parseable

This is the load-bearing feasibility question, and the answer is yes. The RS3 wiki's `Transcript:`
namespace is live over the same `?action=raw` route the project already uses, and the wikitext is
structured rather than prose. `Transcript:Bob` is 7,179 bytes, `Transcript:Hans` 22,123.

```
* {{tselect|Select an Option}}
** {{Topt|cond=With a construction contract for Bob's Axes|I want to talk about my contract.}}
** {{topt|I'd like to trade.}}
*** '''Player:''' I'd like to trade.
*** '''Bob:''' Great! I buy and sell pickaxes and hatchet...
*** {{tact|opens=Bob's Brilliant Axes}}
*** {{Tact|previous}}   {{Tact|end}}
** {{Topt|About the Task System…}}
*** {{tcond|If the player has completed the Easy tasks in the Lumbridge and Draynor set:}}
```

Everything a dialogue tree needs is encoded: `{{tselect}}` is an option menu, `{{topt}}` an option,
`'''Speaker:''' text` a speech line, `{{Tact|previous}}` / `{{Tact|end}}` / `{{tact|opens=...}}` the
terminal actions, and the `*` nesting depth is the tree structure itself.

### What it would take

1. A transcript **schema** (nodes: speech, option-menu, action; edges by nesting depth) and a parser
   from the wikitext above into it. The parser is the bulk of the work and is ordinary text handling.
2. An **interpreter** that walks a tree using the existing `Native950Dialogues` calls. Small: the
   primitive already does every draw the trees need.
3. A **binding** from npcId to transcript, plus the `Talk to` route through the NPC option path —
   which now maps slots correctly after the 15 September option-slot fix.
4. Ingestion and caching of transcripts, the way `s4_wiki` already caches skill pages.

### The honest limitation

`{{Topt|cond=With a construction contract...}}` and `{{tcond|If the player has completed...}}` are
**human prose, not machine-evaluable**, and `[Furniture 1]`, `[number]` are placeholders for runtime
values. A data-driven system can carry the *shape and the words* of a conversation faithfully; it
cannot decide which branch a player qualifies for without a condition vocabulary mapped by hand, and
it cannot fill placeholders without per-NPC code. The realistic split is: transcripts give you every
NPC's unconditional small talk cheaply and at scale, and conditional/quest-bearing conversations
still need code — which is what the six existing ones are.

**Risk: low. Effort: high but mostly mechanical. Value: very high** — it is the difference between a
world of mutes and a world that talks.

---

## 7. Death mechanics — [CODE] — *the premise needs correcting*

### It is not a stub, and it is not 785 lines

The death package is **1,664 lines** across ten files: `DeathManager` 492, `Gravestone` 293,
`DeathItemsManager` 264, `DeathStatistics` 104, `DeathPurchaseD` 110, `DeathController` 94,
`DeathInstance` 79, `DeathMainD` 86, `DeathResetDegradeD` 72, `DeathWarningD` 70.

And it is wired: `Player.sendDeath` (line 5854) runs the real path — animation 836, "Oh dear, you
have died.", `deathItemsManager.handleDeath()`, `getDeathManager().reset()` and
`setDeathCoordinates(deathTile)`.

### Why your items survive

`DeathItemsManager.handleDeath()` returns early, twice, before any item loss:

```java
if (!player.heardDeathsWarning) {
    player.sendMessage(Colors.RED + "Death would like to speak with you...");
    return;
}
int hoursPlayedDiff = 72 - Utils.getHoursPlayed(player.getCreationDate());
if (hoursPlayedDiff > 0) {
    player.sendMessage(Colors.RED + "You have " + hoursPlayedDiff + " hours of free deaths remaining.");
    return;
}
```

**That is RS3's new-player grace period working as designed**: you keep everything until you have
spoken to Death, and for the first 72 hours of played time. A fresh test character is inside both
gates, which is exactly the "keeps every item" symptom. Nothing is missing here.

### What is actually unverified

- Whether **Death's Office** reaches the native client: `handleDeath` schedules
  `BossInstanceHandler.createInstance(player, new InstanceSettings(Boss.Death))`, an instance, and
  instancing is the subsystem the Dungeoneering audit found blocked by
  `sendDynamicMapRegion` throwing `"REBUILD_REGION unverified"`.
- Whether the **gravestone** and its reclaim UI bind natively. `Gravestone` is 910 content and the
  four `Death*D` dialogue classes are 910 dialogues, which are the same family as every other
  unbound 910 interface.
- The respawn tile, item-keep counts (3 kept, 0 when skulled, +1 protecting) and degrade percentages
  have not been checked against the current wiki.

**So item 7 is not "implement death" — it is "verify and bind what already exists, and audit its
numbers".** The fastest way to see the real behaviour is a character past both gates: set
`heardDeathsWarning` or age the creation date on a disposable profile.

**Risk: low. Effort: small for the audit, medium if the gravestone UI needs binding.**

---

## 8. Modern-area NPC placement phase 2 — [DATA] — *already done*

Every part of this brief has shipped.

- `resources/native950/modern-area-npcs-950.tsv` carries **669 rows**: anachronia 285, menaphos 247,
  digsites 80, um 57.
- **`MAX_AUTHORED_NPCS` is 2,048, not 256.** `Native950World` documents the change in place: *"It was
  256 because it was sized for the nineteen City of Um rows Necromancy added. The modern-area pass
  places 669 more, so the ceiling is raised to 2,048."*
- **Dedupe is implemented and asserted.** `Native950ModernAreaAcceptance:114` — *"Dedupe: the whole
  reason this pass exists. No (id, tile) may repeat"* — and the two named cross-area duplicates
  (Giles, Sharrigan) are asserted to survive exactly once as the anachronia rows.
- **The 20 Anachronia varbit shells are resolved.** *"Every Anachronia varbit shell the wiki pins,
  and the transform child the table places instead"*, with `check(def.transformTo == null, ...)`
  refusing any row that still names a transform base.

Worth recording because the brief implies a ceiling problem that does not exist: the only limit a
populated world can reach is `Native950NpcInfo.MAX_LOCAL_NPCS = 255`, which is **per viewer** over a
15-tile view, and the densest 15-tile box in the modern areas holds **21** authored NPCs.

**Nothing to do.** If rows are still missing, it is a content question, not a blocker.

---

## 9. Combat abilities and adrenaline — [BIND][SYSTEM] — the largest

### What exists

- `ActionBar.java` — **1,329 lines**, the 910 action bar (slots, lock, bar switching). It is
  initialised natively: `Native950Bootstrap:596` registers `ActionBar.addActionBarTask()`.
- `AdrenalineHitBar` — **29 lines**, and it is a *hit bar renderer*, not an adrenaline system.
- **No ability data anywhere.** Nothing under `data/` or `resources/native950/` matches `*abilit*` or
  `*adrenal*`; the only `ability` sources are two boss-specific classes under
  `content/.../activities/aod/ability`.
- No native ability support: nothing in the `Native950*` layer references an ability book.

### What it would take

Effectively everything: an ability definition set (from the cache, cross-checked against the wiki),
an adrenaline model (gain per hit, thresholds at 50%, ultimates at 100%, decay out of combat), the
ability book interface bound, action-bar slots bound to abilities, cooldowns, and Revolution's
auto-queue on top.

One thing did get cheaper: the brief says this depends on item 2, and **item 2 is fixed** — the IF1
guard removal means the ability book's component map is now readable through `getInterface`, so the
binding no longer has to be reverse-engineered by hand.

One thing is worth knowing before starting: **animation and projectile packets are not all
verified**. `sendGraphics` is STRICT (`"entity/tile spotanim opcode unverified"`) and every
`sendProjectile` form is STRICT (`MAP_PROJANIM unverified`). Abilities are heavily graphical, so a
meaningful share of the feel depends on packets that do not currently reach the client.

**Risk: high. Effort: very high. This is a multi-milestone subsystem, not a task.**

---

## 10. Ranged and magic NPC attackers — [SYSTEM]

### The data is already there; one line refuses it

`data/npcs/combatDefs.json` holds 2,680 rows, and their attack styles are:

| style | rows | | style | rows |
|---|---|---|---|---|
| MELEE | 1,921 | | SPECIAL2 | 24 |
| SPECIAL | 297 | | MAGIC | 1 |
| MAGE | 264 | | **non-melee total** | **759** |
| RANGE | 173 | | rows with a projectile id | 119 |

Every one of those 759 is refused by a single gate:

```java
// Native950NpcCombatCatalog.java:50
if(!"MELEE".equalsIgnoreCase(combat.attackStyle)) return refused("non-melee attack style is not ported");
```

So this is not "no data" — it is "the data is complete and the engine declines to run it".

### The real blocker is the projectile packet

```java
@Override public void sendProjectile(...)      { strict("sendProjectile", "MAP_PROJANIM unverified", gfxId); }
@Override public void sendStillProjectile(...) { strict("sendStillProjectile", "MAP_PROJANIM unverified", gfxId); }
@Override public void sendTestProjectile(...)  { strict("sendTestProjectile", "MAP_PROJANIM unverified"); }
```

**`MAP_PROJANIM` is unverified, so no projectile can be drawn.** A ranged or magic NPC could be made
to deal damage on the right cadence today, and it would look like nothing is happening — the arrow or
spell would simply not exist. Verifying that packet is the prerequisite, not the attack loop.

Order of work: verify `MAP_PROJANIM` → lift the catalogue gate → implement attack-style timing and
hit delay → then the 759 rows light up.

**Risk: medium. Effort: medium, and gated on one packet.**

---

## 11. Combat data for modern monsters — [DATA]

Confirmed exactly as briefed. `combatDefs.json` covers ids 1..26,565 with 2,680 rows — 406 at id
≥14,000 and 224 at ≥20,000 — but the Anachronia dinosaurs are absent:

| npc | id | row |
|---|---|---|
| Baby bagrada rex | 14861 | **missing** |
| Bagrada lucidum | 14863 | **missing** |
| Bagrada rex | 14865 | **missing** |
| Bagrada nemus | 14867 | **missing** |
| Bagrada purpura | 14868 | **missing** |

A row is `{"npcId": N, "combatDefinition": {hitpoints, attackAnim, defenceAnim, deathAnim,
attackDelay, deathDelay, respawnDelay, maxHit, attackStyle, attackGfx, attackProjectile,
aggressivenessType}}`, so adding these is pure data, exactly as the brief says, and Dungeoneering's
29 rows already proved the pattern.

**One caveat the brief does not mention:** only `attackStyle: "MELEE"` rows will actually run until
item 10's gate is lifted. The dinosaurs are pure melee, so they work immediately — but any modern
monster added with a RANGE or MAGE style stays inert regardless of its data.

**Risk: very low. Effort: low. Best value-per-hour of the seven.**

---

## 12. Quest framework — registry and requirements — [CODE]

### No registry

Dispatch names classes directly. `Native950CookDialogue` hard-codes
`switch (Native950CooksAssistant.stage(player))`, and `Native950CooksAssistant:221` constructs
`new Native950CookDialogue(npc)`. There is no table mapping a quest id to its implementation, so a
third quest means another pair of mutually-naming classes.

### Requirements render but are not enforced — and may not even render

`Native950Quests.requirements(q)` (line 152) builds a **display string** which is sent as
`varcString(2554, requirements(q))` (line 128). Nothing consumes it as a gate — confirmed, the brief
is right.

**A further problem the brief does not know about:** varcs are refused wholesale.
`Native950ActionRouter.IdMapAdapter.varc()` returns `-1` for every id without consulting the binding
table, by documented policy (no varc has a verified 910-to-950 correspondence). `varcString` resolves
through that same `varcId` path, so **`varcString(2554, ...)` is almost certainly being dropped and
the requirements text never reaches the player**. Confirm that against the live log before building
on the assumption that it renders — it is one `grep Dropped logs/server.out.log` away.

### What it would take

1. A quest registry: quest id → {stage accessor, dialogue factory, requirement set, reward set},
   with `Native950CooksAssistant` as its first entry, so dispatch stops naming classes.
2. Requirement **enforcement**: the data is already read from the cache for display, so the work is
   evaluating it (skill levels, quest points, prerequisite quests) and refusing the start.
3. Decide what to do about the varc problem above: either verify that family, or render requirements
   through a channel that is verified.

**Risk: low. Effort: low-to-medium. Worth doing before quest three, exactly as the brief says.**

---

## Suggested order

1. **11 — modern combat data.** Lowest risk, immediate visible result, no dependencies.
2. **12 — quest registry and requirements.** Small, and it gets cheaper the sooner it lands, before a
   second quest doubles the class-naming. Check the varc question first.
3. **7 — death.** Mostly verification, not building. Cheap to establish the truth with a profile past
   the 72-hour gate.
4. **6 — dialogue at scale.** Self-contained, mechanical, and the largest single gain in how the
   world feels. Nothing blocks it.
5. **10 — ranged/magic NPCs.** Do `MAP_PROJANIM` verification first; the rest follows quickly.
6. **9 — abilities and adrenaline.** Largest by far; treat as its own milestone.
7. **8 — nothing to do.**

## What this research did not establish

- Whether the gravestone and Death's Office reach the native client (item 7) — not tested live.
- Whether `varcString(2554, ...)` is in fact being dropped (item 12) — inferred from the varc policy,
  not observed.
- How many of the 2,397 spawned NPCs have a wiki transcript at all (item 6) — the namespace was
  confirmed, not enumerated.
- What verifying `MAP_PROJANIM` actually involves (item 10).
- Whether the 950 cache carries usable ability definitions (item 9) — no server-side data was found,
  the cache itself was not searched.
