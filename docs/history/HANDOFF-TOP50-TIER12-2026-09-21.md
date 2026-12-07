# TOP50 tier 1 and tier 2 - implementation handoff, 21 September 2026

Working project only: `<project>`. `950OpenSource` was **not** touched and
still needs its own refresh. Entry #49 remains DO NOT ATTEMPT and was not attempted.

This turn implemented the remaining work for **every tier 1 goal (#1-5) and every tier 2 goal
(#6-15)** named in `ROADMAP-TOP50-AUDIT-2026-09-20.md`, including the four disconnected production
routes and the two correctness risks that audit identified. Goals #8 and #12 were already core
implemented and were carried only as regression.

## How it was done

Eleven parallel streams, each in its own git worktree over a scratch repository whose baseline
`e92f813` is a byte-exact copy of the Valthyron952 source subset as it stood after the audit
(`temp/top50/`, see `temp/top50/STATUS.md`, `AGENT-BRIEF.md`, `MERGE-PLAN.md`). Each stream ran an
audit, an implementation and then an **adversarial verification pass with fix authority** whose job
was to refute the implementation's own claims. The verifiers checked 526 claims in total and refuted
38; every refutation was either fixed or recorded. The branches were merged one at a time, the
merged tree was compiled and run as a whole, and only then synced into `Valthyron952`.

**The verifiers earned their place.** Among the defects they found and fixed: the dialogue fallback
would have refused every NPC on a live server (its `handBuilt` gate is true once `Scanner` registers
dialogue classes, which only happens on a real boot, not in the coverage probe); 16 ranged/magic
creatures resolved to an exact max hit of 0 and could never deal damage again; a shop shelf kept a
`Player` retained after an abnormal close; death reset cleared half of an elder overload.

## What changed, by goal

### Tier 1

**#1 Generic object navigation.** A validated destination table of 154 passages
(`resources/native950/object-navigation-950.tsv`, 125 object ids SHA-256 pinned plus a table hash),
keyed by placement (id + type + rotation + tile + plane) rather than by object id, because one
staircase definition is placed in many buildings. Kinds are Climb-up/Climb-down/Enter/Exit and
Open/Close for trapdoors and manholes. Every row was validated against the real 950 map before being
written: the definition carries that name and option, the object is a real map original at that tile,
the arrival tile is free floor, and a tile within two squares routes to it. 361 legacy sites were
harvested from the 910 `ObjectHandler`, 242 rejected (87 relative destinations, 37 with no 950
placement, 40 whose 950 placement carries no navigation option, and others). Acceptance drives 57
real-map passages by encrypted object click. The verifier added a flood-fill check across all 154
rows and found one sealed pocket (the Baxtorian "Dead tree", legacy row 2020, a one-tile box with
every neighbour blocked); the validator now rejects sealed destinations and the row was dropped.

**#2 IF1/component decoder and CS2 tooling.** All **104,285 of 104,285** interface components now
decode completely, up from 104,142: the five native widget types (11, 12, 13, 15, 16) were decoded
from the record layouts. CS2 script coverage rose to **21,091 of 21,098** 950 scripts (was 20,918)
and 20,576 of 20,577 947 scripts, with 22 new exact opcode mappings and a footer-consistency
self-check. The long-standing script 6793 "315 vs 159" desync is explained: 159 is the footer count,
now pinned by the self-check.

**#3 Shops.** From 24 merchant identities in 7 stores to **251 identities in 191 wiki stores, 2,356
stock rows**. Every placed NPC whose 950 definition carries a shop option and whose wiki store trades
in a currency the 1265 screen can print is routed; 317 shop-option identities were found, 51 excluded
on purpose (Grand Exchange clerks, tool leprechauns, estate agents), 13 have no wiki store. Prices are
what the client's own scripts print. **Tokkul** and **trading sticks** trade end to end. Stock is
personalised per player, restocks at 1% per minute (minimum 1) on the real world-task scheduler,
decays items sold into it and honours the wiki's "does not buy" rows. Nothing is persisted: a restart
restocks every shelf.

**#4 Potions.** Every family the fourth-pass Herblore table brews and every id the Drink route admits
(**1,023 ids in 231 ladders, all SHA-256 pinned**) was audited value by value against the wiki and now
applies the wiki's boost, drain, restore, heal, duration, warning, cooldown and container rules.
Overloads with their tier re-boosts, prayer renewal, antifire, antipoison, saradomin brew, energy,
summoning and adrenaline potions all behave per the wiki. Timed effects survive death and relogin
(**feature tag 19**, a 54-byte bounded block of absolute expiries). The old acceptance LIMIT line is
replaced by what is now true. Not admitted, because no native system exists to attach them to:
Stamina, Summoning renewal, Extreme cooking, Harvest, Charming, Camouflage, Spirit attraction,
Perfect plus, and the four weapon poisons (#22 is separately blocked).

**#5 Prayers.** Quick prayers are bound and routed: the action-bar button, the prayer-window and
Powers-page controls, and the **preset editor 1890** mounted in its cache-named overlay slot, with up
to ten presets persisted (**feature tag 17**). Ancient Curses now have effects in native combat: sap
and leech curses drain the creature's accuracy, Defence and damage and boost yours, Turmoil/Anguish/
Torment and the Malevolence family apply their constants, **Soul Split** heals on the wiki's tiered
percentages, deflect curses return 10% of the blocked half, Redemption, Retribution, Wrath and
Berserker behave per the wiki. 203 cache pins; all bindings declared with decoded-script evidence.

### Tier 2

**#6 NPC dialogue at scale.** The transcript fallback is **actually wired**, in two production routes,
both strictly after every explicit handler: a legacy tail hook in `NPCHandler` (four two-line
insertions) and an unported-id route in `Native950Interactions`. The catalogue grew from 356 names
and 812 rows to **1,150 names, 10,227 rows (7,609 spoken prompts, 1,861 options) and 445 branching
conversations**. This closes the audit's finding 1.

**#7 Death mechanics.** **Gravestones** are placed at the death tile using the cache's interactive
grave-marker family (NPC 6565/6566/6567, whose Inspect/Repair/Bless options the cache actually
publishes; the wiki's default memorial plaque publishes no options in this cache). A 175-tick timer
deteriorates the marker through broken and collapsing stages; retrieval is atomic and applies
**per-item degradation on gravestone retrieval only** (10% of maximum charge at level 90+, else 20%;
reclaiming from Death never degrades). Other players can Repair, or Bless with 70 Prayer. **Typed
items are no longer a blanket keep-everything**: charged, degradable and Invention-augmented items are
ranked with ordinary items by their base item's cache value and escrowed with their full item state.
A single `isSafeDeath` policy point is consulted by every path. Death's Office remains out of reach
(instancing is blocked), so the approved escrow stands in for it.

**#9 Combat abilities and adrenaline.** A reusable contract (`Native950AbilityBook`) carries each
ability's book, enum row, struct, kind, level, cooldown, adrenaline cost and gain, requirements,
damage window and effect; Anticipation and Punish were migrated onto it with their acceptances still
green. Adrenaline follows the wiki: basics generate, enhanced and ultimates cost, 17 idle ticks then
decay. The **action bar** is routed: slot activation by real IF_BUTTON1, assignment by client drag,
contents published on the wire, layout persisted (**feature tag 18**). Melee basics (Barge, Adaptive
Strike, Backhand, Punish, Fury, Rend), two enhanced (Hurricane, Dismember) and one ultimate
(Overpower) are implemented. Ranged and magic basics are deferred with reasons; Revolution,
Necromancy and channelled abilities remain out of scope.

**#10 Ranged and magic NPC attackers.** Aggression now works for native players, with the wiki's
combat-level rule corrected (docile **above** twice the creature's level, not at it) and a
1,000-tick per-region residence tolerance. 20 placed ranged/magic creatures that had no row got
wiki-cited rows. All 372 admitted rows were audited against the wiki. **Projectiles remain out of
reach**: no verified projectile opcode or layout exists anywhere in the readable sources, so hits land
without one, and nothing was guessed.

**#11 Combat data for modern monsters.** The audit's suspected unit defect was **reproduced on the
wire**: at baseline the Feral dinosaur's pinned-maximum hit requested **12,200 life points** and
one-shot a 99-Constitution player. Fixed at one normalisation point, with the unit **declared per row
source** rather than inferred from magnitude: 28 rows are declared in life points, the 1,561 authored
legacy rows keep the classic roll, and the Restless Ghost warlock adapter is untouched. The same
creature now lands **1,220**.

**#13 Multi-stage varbit quests.** Six saved-state defects were fixed: a malformed or unsupported
saved row is now reported in progress and never complete, so a stage of 9, 15 or 175 can no longer
earn Druidic Ritual's quest points, and flags outside the defined bits no longer pass a mask. Two new
varbit quests are implemented end to end: **Goblin Diplomacy** (varbit 9363, six stages) and
**Vampyre Slayer** (varbit 9655, three stages), each with registry entry, requirement gate, journal
state per stage, native dialogue, the completion scroll, wiki-exact rewards, saved progress and
relogin. Goblin Diplomacy's dye supply was routed naturally through Aggie and Wyson.

**#14 World item spawns.** Population is **wired into the region drain** (the audit's finding 2).
1,007 rows across 178 regions and 192 pinned item identities now seed on region entry, publish as
native ground items, can be taken, and respawn 100 ticks (60 s) after being taken. Items on blocking
tiles (tables, crates, counters) are takeable from one step away. 87 rows are excluded at seed time
because their 22 regions are void map squares with no collision data; 19 adjacent-only rows have no
walkable neighbour and are visible but not takeable, both recorded honestly.

**#15 Natural quest ingredients.** With eggs now seeded, the **entire natural Cook's Assistant chain**
is proven in one acceptance: milk a dairy cow, pick wheat, mill flour, take an egg from a real spawn,
hand everything over and complete the quest.

## Verification

**Gradle gate (the shared suite): 215 suites, 2,110 tests, 0 failures, 0 errors, 2 skips.** The two
skips are the pre-existing `Native950QuantityInputTest` and `Native950VarWireTest` ones. The baseline
was 2,011 tests, so the pass added 99.

**Acceptance batch: see `logs/top50-tier12-batch.log`** and the per-program logs
`logs/top50-tier12-Native950*.log`. Seven new acceptance programs were added:
`Native950WorldSpawnsAcceptance` (104 assertions), `Native950ComponentDecoderAcceptance` (97 checks),
`Native950ObjectDestinationsAcceptance` (63 checks, 57 real-map passages),
`Native950AbilityBarAcceptance` (5,294 checks), `Native950CursePrayerAcceptance`,
`Native950GoblinDiplomacyAcceptance` (562 checks), `Native950VampyreSlayerAcceptance` (470 checks).

**Six acceptance programs fail, and all six failed identically before this pass.** They were each run
against the untouched pre-pass build to prove it (`temp/top50/out/baseline-logs/`):

| program | assertion, on both builds |
|---|---|
| `Native950DestroyAcceptance` | Confirm-destroy group 1183 was not attached to 1477:750 |
| `Native950RewardsAcceptance` | Destroy did not open the confirm-destroy group |
| `Native950InventionFourthPassAcceptance` | Version-5 Invention block is not u16(20) + 20 bits + u8 progress |
| `Native950MagicFourthPassAcceptance` | A tampered autocast spell id was accepted |
| `Native950WitchsPotionAcceptance` | expected owned options |
| `Native950WorldAcceptance` | Authored population NPC has no authored source row: 14889 at 2858,3406,0 |

They are **not** this pass's work and are left exactly as found, flagged for a separate turn. The
first two are the same confirm-destroy binding.

`Native950ModernAreaAcceptance` was failing before this pass and now passes: it asserted that a
ranged or magic Slayer creature must stay inert, which the #10 work made false.

## Integration decisions made at merge time

Three streams each allocated **save feature tag 17** in isolation and each flagged it for renumbering.
Resolved: **prayers keeps 17, abilities took 18, potions took 19.** No profile had been written with
any of these tags, so no migration was needed. Each class references its tag only through its own
symbolic constant.

Three merge conflicts, all "two streams appended a hook": the world tick now carries the spawn
respawn, quest-NPC and gravestone hooks together; session close carries both the quick-prayer close
and the quest-NPC logout; and the NPC handler chain carries the new quest claimants **before**
`Native950Transcripts.handles`, which must remain the last term so a generic transcript can never
shadow real quest dialogue.

Two shared-test fixtures needed extending, both committed separately from the streams:
`Native950BindingsTest`'s scripted cache did not know the prayer bindings (interface 1890, 21 varbits,
script 1023), so the shared table check rejected the whole table; the values were **measured** from
the real cache by a new probe, `tools/BindingsFixtureProbe950.java`, not invented. And
`Native950MeleeCombatTest`'s lethal-deflection test encoded the superseded deflect formula; it now
rebuilds its creature with a 20 max hit and keeps every assertion it is named for.

## Deployment and runtime

Built jar SHA-256 is recorded in the deployment section appended to `HANDOFF-950.md`. Deploy order is
unchanged: `Stop-950Test.ps1`, copy the jar to `OpenNXT/runtime/lib/`, `Build-950Lobby.ps1`,
`Start-950Server.ps1`, `Start-950Client.ps1`, then verify built and installed SHA-256 equality.

**No live signed-in verification was performed in this turn.** Everything above is proven at compile,
unit, encrypted-frame and session level. The prayer preset editor, the action bar, gravestones, the
new quests and the shop currencies have never been seen rendered by the real client. That is the
single largest remaining risk and should be the next turn's first work.

## What remains on tiers 1 and 2

- **#10 projectiles** need a verified projectile packet before ranged and magic attacks can look right.
- **#9** has no ranged or magic abilities, no Revolution, no cooldown or buff overlays.
- **#3** has 13 placed merchants with no wiki store and no persisted stock.
- **#4** cannot prove antifire without a native dragonfire source.
- **#7** has no Death's Office, which needs instancing.
- **#13** implemented two varbit quests; the catalogue holds 297.
- **#1** still refuses passages outside the 154-row table.
- **#14** has 87 rows in void map squares and 19 unreachable adjacent-only rows.

Read `ROADMAP-TOP50-AUDIT-2026-09-20.md` for the tier 3-5 picture, which this turn did not change.
Per-stream evidence is under `Valthyron952/reports/top50-<stream>-2026-09-20.md`, each with its own
appended adversarial verification section.
