# Five system gaps: implementation research (15 September 2026)

Research only. No gameplay code was changed, nothing was deployed, and the server and client were not
started. Every number below was measured against the installed `Valthyron952` tree (post fourth-pass
merge and sync) and the read-only 950 cache. Probe sources are committed under `tools/`:
`NavOptionScan950.java`, `NavIdCheck950.java`, `If1Scan950.java`, `If1DecodeTest950.java`,
`IfaceFormat950.java`. Run them with JDK 8 and `Valthyron952/build/runtime-classpath.txt`, passing the
cache path as the first argument.

## Headline: two of the five premises need correcting

**The IF1 decoder is not missing, and it is not risky.** The decoder already implements both
interface formats — `IComponentDefinitions.decode` branches on the format byte in nine places
(`format >= 0` is the IF1 path, `format < 0` the IF3 path). The only defect is an over-strict guard
in the *accessor* above it:

```java
// game/com/rs/cache/loaders/IComponentDefinitions.java:836-839
if (data[0] != -1) {
    throw new IllegalStateException("if1");
}
defs.decode(new InputStream(data));
```

With that guard bypassed, **all 100,364 IF1 components in the cache decode without throwing**, and
89,555 of them (89.2%) consume their buffer exactly — a byte-perfect parse. `InterfaceFullDumper`
already ships a working bypass and documents the reason in a comment. This is a three-line fix plus a
bounded tail investigation, not a reverse-engineering project.

**IF1 format does not prevent an interface from being used.** Every interface the game currently
ships and drives successfully is IF1:

| interface | components | format | status |
|---|---|---|---|
| 1477 root / ribbon / HUD | 924 | **IF1** | shipping |
| 1462 equipment | 37 | **IF1** | shipping |
| 1370 / 1371 Make-X | 33 / 29 | **IF1** | shipping |
| 37 forge (Smithing/Smelting) | 174 | **IF1** | shipping |
| 1265 shop | 218 | **IF1** | target |
| 1458 prayer book | 54 | **IF1** | target |
| 1457 prayer menu | 56 | **IF1** | target |
| 1890 prayer presets | 102 | **IF1** | target |
| 1266 shop inventory side | 8 | IF3 | target |

The server never needs to decode an interface to open it and drive it — it sends `IF_OPENTOP` /
`IF_OPENSUB` and component hashes, and the client reads the cache itself. The decoder is needed for
*server-side introspection*: discovering which components exist, their types, their options. So
fixing it does not "open the prayer book"; it makes finding the prayer book's component map cheap and
certain instead of manual and error-prone (the destroy-button probe having to parse component tails
backwards is exactly the cost of not having it).

Net effect on sequencing: **item 2 is not the gate for items 3 and 5 — it is a cheap accelerator that
should be done first precisely because it is cheap.** The prayer book and the shop are the same
format as four interfaces already working in the game.

Cache scale for context: 1,609 interfaces are pure IF1 (100,364 components) against 274 pure IF3
(3,921 components). Nothing is mixed. 85% of the interface index was unreadable server-side.

---

## 1. Generic object navigation — doors, stairs, ladders, trapdoors, gates

### What actually blocks it

One fail-closed branch in the router, not a missing subsystem:

```java
// Native950Interactions.java:1279-1282
boolean skill = skillOption(object, action.option());
if (!skill && (action.option() != 2 || !validBank(object))) {
    reject("That object action is not available yet"); return;
}
```

Any object option not claimed by a skill handler — or bank option 2 — is refused. Doors and stairs
are refused here, before any handler could see them.

### Every primitive it needs already works

| primitive | status | evidence |
|---|---|---|
| move the player, including across planes | **working** | `Native950Agility` calls `setNextWorldTile(end)` onto plane 1/2 for course obstacles |
| change an object for the client | **working** | `LOC_ADD_CHANGE` / `LOC_DEL` are implemented in `Native950Packets` and asserted in acceptance programs (tree stumps, hunter traps, thieving doors) |
| walk to the object first | **working** | `RouteFinder` + `ObjectStrategy`, already used by the object path |
| the door/stairs mechanics themselves | **written, unrouted** | `ObjectHandler.handleDoor` / `handleGate` / `handleStaircases`, `Player.useStairs` |

`handleDoor` swings the door by rotation and calls `World.removeObjectTemporary` +
`World.spawnObjectTemporary` — both of which map onto the two verified packets. `handleStaircases`
is driven by the option *name* (`Climb-up` → plane+1, `Climb-down` → plane−1), so it needs no
per-object data at all.

### Scale in the 950 cache

Of 140,252 object definitions, 27,154 carry at least one real option and **7,460 carry a navigation
option**:

| option | count | option | count | option | count |
|---|---|---|---|---|---|
| Open | 1,854 | Climb | 364 | Go-through | 49 |
| Enter | 1,805 | Use | 319 | Descend | 33 |
| Close | 705 | Exit | 254 | Jump-over | 23 |
| Climb-up | 555 | Climb up | 197 | Ascend | 17 |
| Climb-down | 533 | Climb down | 188 | Travel | 17 |
| Cross | 171 | Pull | 145 | Board | 16 |
| Pass | 110 | Squeeze-through | 72 | Climb-into | 13 |
| Climb-over | 61 | Push | 56 | Squeeze-past | 11 |
| Walk-through | 9 | | | | |

### Object ids are stable between 910 and 950

This is the load-bearing finding for reuse. Of the **671** object ids the 910 `ObjectHandler`
references, **671 exist in the 950 cache** (zero missing) and 628 are named — and the names are
exactly right: Stairs ×37, Gate ×27, Staircase ×25, Ladder ×23, Portal ×20, Door ×15, Cave
entrance ×7. Re-checking the same ids against their 950 definitions, **359 still carry a navigation
option**. The other 266 carry non-navigation options because `ObjectHandler` is the whole object-click
handler (banks, stalls, agility obstacles, statues), not a navigation file.

Unlike item ids, object ids largely survived the revision gap. The 910 handler's curated destinations
are therefore reusable rather than something to re-derive.

### Implementation shape

Three tiers, in descending confidence:

1. **Generic, zero data** — doors and gates (`Open`/`Close`, ~2,559 objects). Geometry-driven by
   rotation and type; correct for essentially every ordinary door in the world. Same-tile
   plane±1 stairs and ladders (`Climb-up`/`Climb-down`/`Ascend`/`Descend`, ~1,523) covering
   building interiors, which is the "go upstairs in a building" case.
2. **Curated from 910** — the 359 verified navigation ids with explicit destinations, covering the
   named landmarks (Yanille, Al Kharid palace, Dagannoth stairs, cave entrances).
3. **Needs new destination data** — `Enter`/`Exit` (~2,059). These are almost all destination-specific
   cave mouths and portals; the cache stores no destination. Derive by pairing an entrance with the
   matching exit object in the target region, and fall back to explicit data rows.

New `Native950Navigation` class claimed from `skillOption` (or a sibling branch beside it), a pin file
for the curated ids, and an acceptance program driving each tier. The world-safety rules the rest of
the codebase follows apply unchanged: reach check, `canReachNow`, cancellation on walking/combat, and
no plane change while locked.

**Prayer's Ectofuntus and Necromancy's City of Um both fall out of tier 1 + tier 2**, which is why
they were reported as blocked by two separate skill audits.

### Wiki alignment

Doors and gates swing open and shut and auto-close (the 910 timer is 60,000 ms); staircases move one
plane per use; ladders and trapdoors are one-way pairs. The wiki documents destinations per location
rather than as a general rule, so tier 3 is a data-collection exercise against per-location pages, not
a formula.

**Risk: low. Value: the highest of the five** — it is the difference between a set of skills and a
world you can walk around in.

---

## 2. The IF1 / component interface decoder

See the headline section for the core finding. Remaining detail:

### The 10.8% that does not parse exactly

10,809 components decode without throwing but leave bytes unread. The leftovers are **systematic, not
random**, which points at one specific unparsed trailing block rather than a desync:

| bytes left | components | bytes left | components |
|---|---|---|---|
| 44 | 5,761 | 69 | 230 |
| 64 | 1,945 | 74 | 186 |
| 54 | 502 | 55 | 118 |
| 42 | 318 | 65 | 110 |
| 59 | 245 | 62 | 87 |

A single 44-byte structure accounts for over half. The parse reaches the end of the fields it knows
and stops; it does not misread them. Identifying that block is a contained piece of work against a
handful of sample components.

### What to do

1. Replace the throw with a format-aware path (the decoder already handles both), keeping a counter
   for anything that genuinely fails so regressions stay visible.
2. Re-run `If1DecodeTest950` as the gate: 100,364 decoded, 89,555 exact, 0 thrown is the current
   baseline and must not regress.
3. Investigate the 44- and 64-byte tails on samples, extend the decoder, re-measure.
4. Then dump the component maps for the interfaces the other items need: 1265/1266 (shop),
   1458/1457/1890 (prayer), plus the ability book, quest scroll, Archaeology collection log and
   material storage grid named in the brief.

**The CS2 disassembler desync is a separate defect** (script 6793 decoding to 315 instructions against
a 159-instruction footer). I did not investigate it in this pass and cannot say whether it shares a
root cause with the component guard — on the evidence here it does not, since the component decoder
turned out to be correct. Treat it as its own item.

**Risk: low for the guard, medium for the tails. Effort: hours, not days.** Do it first because it
makes items 3 and 5 cheaper to get right.

---

## 3. Shops

### What exists

- `ShopViewer.java` — 709 lines, the trading logic.
- `data/items/shops.json` — 131 shops, each `{shopId, name, isSellingBlocked, items}`.
- **Already loaded at boot**: `Native950Bootstrap.java:543` runs `ShopsDataParser.init` and verifies
  the shop count as a startup step. The data is live in memory today.
- **Already reachable from a native click**: NPC options 1–4 dispatch through
  `Native950ActionRouter.npcOption` into the 910 `NPCHandler`, and `NPCHandler` already calls
  `ShopsDataParser.openShop(player, <id>)` at eight or more sites.

So the chain from clicking an NPC to opening a shop is **largely wired already**. What it terminates
in is `ShopViewer` calling `player.getInterfaceManager().sendInterface(1265)` and
`sendInventoryInterface(1266)` — and 1265/1266 are not in `ui-bindings-950.json`.

### What is actually missing

The interface binding and the native component wiring, not the shop logic and not the data. Concretely:

1. Bind 1265 (218 components, IF1) and 1266 (8 components, IF3) — the component map comes free once
   item 2 is fixed.
2. Native handlers for the shop's own buttons: buy 1/5/10/50, sell, value, and the currency display.
3. Route the "Trade" NPC option for the shop NPCs that exist in the world spawn data.

### Wiki alignment

RS3 shop mechanics that the implementation should follow (`Shop`):

- **Stock is per-player**, not shared, since 2 September 2009. One player buying does not reduce
  another's stock. (`The Milk Shop` is the documented exception.)
- Stock **restocks over time** toward the shop's default quantity; some items refresh on daily reset
  rather than restocking gradually.
- An item listed with **0 default stock means the shop buys it at a higher price** than other shops —
  a real mechanic, not a data error, and worth checking `shops.json` against.
- Prices are fixed rather than Grand Exchange-linked.

Worth auditing whether `ShopViewer`'s price and restock model already matches this or carries a
private-server variant; the fourth pass found inherited multipliers of exactly that kind in Cooking
and Mining.

**Risk: low. Effort: moderate.** The user's read is right — this is the best value-to-effort item
after navigation, and the reason the server currently has accurate skills but no economy.

---

## 4. Potions

### What exists

- `Pots.java` — 3,285 lines, **286 potion definitions**, not routed natively.
- Herblore (fourth pass) now brews its full table, and none of it can be drunk.

### What is actually missing

A single dispatch branch, mirroring how food already works. The item-option chain in
`Native950Interactions` reads:

```java
// Native950Interactions.java:1949
if ("Eat".equalsIgnoreCase(itemOption)) {
    Native950Food.Result result = Native950Food.eat(player,containers,action.slot(),action.itemId());
    if (!result.accepted) { reject(result.reason); return; }
    transactions++; observeInventory(); return;
}
```

`"Drink"` is the exact parallel. The work is a `Native950Potions` class with the same
`Result`-shaped contract, an atomic dose→vial exchange, and the boost/restore timers.

### Wiki alignment

- Standard potions are **3 doses** (Apothecary Strength potion is the 4-dose exception); decanting
  moves doses between vials and needs enough empty vials when reducing.
- Combat boosts are percentage-plus-flat, e.g. Attack/Strength/Ranged/Magic potions boost by
  **8% + 1**. Each family needs its own formula, not a shared constant.
- Boosts decay over time; restores do not. Overloads, antifire, prayer renewal and antipoison each
  have distinct durations and stacking rules.
- Drinking returns the vial and is interrupted by nothing, but the timers must survive logout
  correctly or be dropped deliberately — and that choice must be stated.

The saved-state question matters: active boost timers are per-session state. If they are to persist,
they belong in a version-6 `Native950SkillProgress` block following the same append-only,
bounded-validation pattern the fourth pass used for schema v5 — and the STATUS.md warning about the
five sites that count offsets backwards applies.

**Risk: low. Effort: moderate** — 286 definitions is a data-verification job more than a coding one,
and every value should be checked against the 950 cache params the way the skill audits did.

---

## 5. Prayers — the prayer book

### What exists

- `Prayer.java` — 1,515 lines: activation, drain, presets, curses, incompatibility.
- Interfaces **1458** (book, 54 components), **1457** (menu, 56), **1890** (presets, 102) — all IF1,
  all decodable once item 2 lands.
- The 910 code already knows concrete component values, e.g.
  `sendIComponentSettings(menu ? 1457 : 1458, menu ? 15 : 39, 0, 50, 12845058)` — interface 1458,
  component 39, slots 0–50, settings hash 12845058.
- Activation enters at `Prayer.delayUsePrayer(slotId, false)`, driven from `ButtonHandler`.
- Prayer *training* is complete and accurate to 99 from the fourth pass; only activation is missing.

### What is actually missing

Binding 1458/1457 and routing their button events to the existing `delayUsePrayer`. Because the
component values are already written down in the 910 code, this is less speculative than the brief
assumes — item 2 turns those values from "inherited guesses" into something verifiable before a single
packet is sent.

### Wiki alignment

The drain model is specific and worth getting exactly right (`Prayer`):

- Drain is expressed as a **drain interval** — seconds per point.
- **Each point of Prayer bonus reduces the drain rate by 1%**, so
  `interval = base_interval × 100 / (100 − bonus)`. The wiki's worked example: Protect from Melee at
  bonus 0 drains 1 point per 0.4 s; at bonus +20 it becomes 0.4 × 100 / 80 = **0.5 s** per point.
- Prayer **level does not affect drain rate** — only maximum points.
- Multiple simultaneous prayers **compound** their drain.
- Incompatible prayers auto-deactivate each other (activating Smite drops Protect from Melee).

Check `Prayer.java`'s inherited drain constants against these before trusting them; a 910 private
server is exactly where a non-retail drain table would hide.

**Risk: low-to-medium** (it is the first genuinely new interface binding). **Effort: moderate.**
**Value: high** — protection prayers and damage boosts change every combat encounter.

---

## Recommended order

1. **Item 2, the IF1 guard** — hours, low risk, and it makes 3 and 5 cheaper and more certain.
   Do it first for that reason, not because the others are blocked on it.
2. **Item 1, generic navigation** — biggest single gain in the game's feel; every primitive is proven;
   tiers 1 and 2 are deliverable before tier 3 is finished.
3. **Item 3, shops** — data and logic already ship and the NPC click already routes; it needs the
   interface binding that item 2 just made straightforward.
4. **Item 4, potions** — independent of everything above; can run in parallel with 1 and 3.
5. **Item 5, prayers** — last of the five, because it benefits most from item 2's component maps.

Items 1 and 4 have no dependency on item 2 and could start immediately in parallel.

## What this research did not establish

- The CS2 disassembler desync (script 6793) was not investigated.
- The 44/64-byte IF1 tails were identified as systematic but not decoded.
- No destination data was collected for the ~2,059 `Enter`/`Exit` objects; only the approach is
  proposed.
- `ShopViewer`'s and `Prayer.java`'s inherited numeric tables were not audited against the wiki
  value by value — flagged as required work, not done here.
- Nothing was built, compiled into the engine, or run against a live server.
