# TOP50 round 3, stream `projectiles` - audit (21 September 2026)

Goal **#10**, the part round 2 left open: make a ranged or magic creature attack actually draw a
projectile. Branch `r3/projectiles`, baseline `6761b31`. Paths are worktree-relative.

Round 2 (`reports/r2-combat2-2026-09-21.md`, `reports/r2-combat2-projanim-evidence.md`) derived the
packet and measured a negative on the graphic id. This audit re-checks that state, then answers the
three avenues the round-3 prompt names.

## 1. What is already there, and is it still true

| claim from round 2 | re-checked how | verdict |
|---|---|---|
| `MAP_PROJANIM` is 950 opcode 114, 20 bytes, full field walk | re-disassembled `0x140114720` with `tools/dis950.py func` | **holds**; the walk in `Native950Protocol.ServerPacket.MAP_PROJANIM` matches the instructions byte for byte |
| No writer exists | `grep MAP_PROJANIM` over the tree | **holds**; the five `PacketDispatcher` projectile facades are STRICT refusals |
| No NPC definition parameter is an attack projectile | `reports/r2-combat2-projectile-param-scan.tsv`, and re-measured here for parameter 2940 alone | **holds**, and is now sharper: **zero** of the revision's NPC definitions carry parameter 2940 at all (`tools/projectiles/ProjectileSourceScan.java`) |
| The graphic index gives no validity signal | round 2's `resolvesToGraphic == inGraphicRange` on all 119 parameters | **holds**; still true that a stale 910 id "resolving" proves nothing |

## 2. The defect: the blocker was never the whole cache, only the NPC definitions

Round 2 asked the NPC definitions and got "no". It did not ask the **item** definitions or the
**structs**, and this revision answers both.

`content/com/rs/game/player/combat/PlayerCombat.java` - the inherited 910-era engine, written
against an RS3 cache - already reads **parameter 2940 as the projectile graphic** in two independent
places: line 504/508 for a ranged weapon and its ammunition, and line 1731 for a magic spell
(`int projectileGfx = spellData.getIntValue(2940);`). A previous pass in this project had already
extracted the same parameter from item definitions under the column name `ammunitionParam2940`
(`protocol-analysis/combat-thrown-950.tsv`).

`tools/projectiles/ProjectileSourceScan.java` asks the whole 950 cache who carries it:

```
items=752  structs=26  npcs=0   (graphic index size 9264, 63741 item definitions)
-> reports/r3-projectiles-param2940-carriers.tsv
```

* **752 item definitions** carry parameter 2940, and they are exactly the ranged weapons and
  ammunition, each one **named** in `dumps/items.txt`. The values fall into contiguous
  material-ordered families: knives 212..218 (bronze 212, iron 213, steel 214, black 215,
  mithril 216, adamant 217, rune 218), darts 226..231, javelins 200..205, throwing axes 35..41,
  arrows (rune 15, dragon 1120), the whole bolt family on 27, `Hand cannon shot` alone on 2143,
  `Toktz-xil-ul` alone on 2985.
* **26 structs** carry it, each with its own **name** in parameter 2794 and its cast graphic
  (2920) and hit graphic (2933) beside it: `Confuse` 103/hit 104, `Weaken` 106/107, `Curse`
  109/110, `Bind` 178/181, `Snare` 178/180, `Entangle` 178/179, `Vulnerability` 168, `Enfeeble`
  171, `Stagger` 174, `Telekinetic Grab` 143, `Teleport Block` 1842, `Polypore Strike` 2035,
  `Soul Strike` 7873, `Death Skulls` 7882, and nine more.
* **Zero NPC definitions** carry it. That is the round 2 negative, restated exactly.

So the cache **does** publish projectile graphic ids on this revision - keyed by named items and
named spells, never by creature. That is the opening: a creature whose weapon or ammunition the RS3
wiki names by name inherits a cache-published, name-checked projectile id without anyone guessing a
number.

## 3. The three avenues the prompt names

### 3a. A 950 CS2 script that issues a projectile - measured negative

`tools/projectiles/cs2_literal_census.py` decodes nothing (the operand-width search is not needed):
every CS2 constant is pushed by the 950 push opcode **0x0334**
(`protocol-analysis/ui-scripts-950-evidence.json` maps 947 `0x511` -> 950 `0x334` with 396,157
supporting instances), so an int32 literal is the exact byte sequence `03 34 00 <BE int32>`. The
census over **all 21,098 scripts in cache index 12** finds 45,313 distinct int literals, and:

* parameter **2940 is pushed zero times**; so are **2920** and **2933**.
* the candidate projectile ids that are not also ordinary small numbers - 2143, 2985 - are pushed
  zero and one time respectively, and the single 2985 is in script 2984 (an id-adjacent constant,
  not a projectile call).

The client's own scripts never read the projectile/cast/hit graphic parameter family. **No CS2
script issues a projectile**, which is consistent with projectiles being server-driven on this
revision. Output: `reports/r3-projectiles-cs2-literals.tsv`.

### 3b. The client binary - how opcode 114 resolves the graphic id

Following the field through the client:

* `0x140114982 mov edx, r14d` puts the **BE u16 with the `0xFFFF` abort** (bytes 6..7) into the
  second integer argument of the pooled effect creator `0x140127860`; the BE u24 lock-on (`ebx`)
  goes to a stack slot much further down the argument list (`0x140114a04`).
* Inside the creator that argument is re-read at `0x140127afc`, passed on as the **sixth**
  argument of `0x140132610`, and stored there at `[effect+0x70]` (`0x140132646` reads it back,
  `0x140132651` writes it).
* **Corrected by the round-3 verification pass.** The earlier wording of this bullet said the
  graphic was the value `0x14013261f` hands to the base constructor `0x14010eaa0`, which
  `0x14010eace` stores at `[this+0x50]` beside `[this+0x54] = -1`. Re-walking both frames
  (`0x140127860` shifts its arguments by `8 + 5*8 + 0xe0 = 0x110`, `0x140132610` by
  `8 + 8 + 0x30 = 0x38`) shows that fifth argument is the **plane** global `0x140C6E900`, not the
  graphic. The graphic's real slot is better evidence than the old one: `[effect+0x70]` is the
  head of a record whose next members are `+0x74` start time, `+0x78` end time, `+0x80` the BE u24
  lock-on and `+0x84/+0x88/+0x8c/+0x90` the start and destination tiles (each scaled by the parser
  with `0x140BBFD54 = 0.5f` and `0x140BC01C4 = 512.0f`, i.e. 512 world units per tile).
* The client consults **no table and no default** for it, and the packet carries **no range,
  speed or creature field** beyond the twenty bytes already walked.

This does not turn round 2's "which of the two id fields is the graphic" inference into a proof -
no single instruction names the spot-animation index - but it adds a third consistent datapoint to
the two round 2 gave (the shared `0xFFFF` sentinel with opcode 14's graphic, and the one-for-one
match with the legacy encoder's field order): the u16 is the unnamed head of a record whose every
other member is a field this packet demonstrably carries.

### 3c. The RS3 wiki - no graphic ids, but it names the weapon

No monster page and no `Module:` data page publishes a graphic or projectile id; `Infobox Monster`
has no such field (the complete field list of a page such as `TokHaar-Xil` is in
`temp/top50/wiki/projectiles/`). What the wiki **does** publish in prose, per creature, is the
weapon or ammunition the creature attacks with - and that is the second source the cache needs.

### 3d. Also checked and eliminated: NPC parameter -> struct

`tools/projectiles/NpcParamStructScan.java` resolved every integer value of every parameter on
every attackable NPC definition as a struct id (cache index 22). Only parameter 2098 resolves at
all often (170 of 211 values), and only **two of those values** land on a struct that carries 2940
at all - and reading the dump (`reports/r3-projectiles-npc-2098-structs.txt`, all 58 distinct
structs the parameter reaches) shows the collision is meaningless. **Corrected by the
verification pass:** the single 2940-carrying struct in that dump is **14766, the *Snare* spell
row** (`2794=Snare, 2933=180, 2940=178`), reached by *Treus Dayth* (14489, 17314) and *Ghost*
(14490) - a spell row, not a creature projectile, and the same 26-struct spell family section 2
already lists. The structs this section first named, 14532 (*Bomb Firemaking*, from *Dessourt*)
and 14703 (*Cleave*, from *Tarn*), are two of the other 56 and carry no 2940 at all; they
illustrate what parameter 2098 really is - a Dungeoneering boss index whose values happen to land
inside the struct id space. **Eliminated.**

## 4. Per-creature attack range - still nothing

Same answer as round 2, re-checked from two more directions:

* `Infobox Monster` has no attack-range field (direct inspection of the full infobox on several
  pages; it publishes `speed`, the attack *interval*, not a reach).
* The derived 20-byte `MAP_PROJANIM` carries no range field, and the client applies no table to
  the effect it builds (3b). A per-creature reach is not a client-side concept on this revision.
* No CS2 script reads anything of the kind (3a).

A promoted ranged/magic creature therefore keeps its authored reach and the engine's blanket
seven-tile RANGE/MAGE reach stands. Restated, not fixed.

## 5. What this round will implement

1. A writer for `MAP_PROJANIM` (`Native950Packets.mapProjAnim`) plus the zone-selection pair, with
   the same range checks every other zone writer has.
2. A **data** table of per-creature projectile rows, `resources/native950/projectiles-950.tsv`,
   with SHA-256 pins in `resources/native950/projectiles-950.properties`, verified at startup.
   Adding a creature later is a row, not code.
3. The emission path on the creature's combat profile as an optional per-row projectile, hooked
   into the one place `Native950MeleeCombat` resolves a creature's swing.
4. Rows only where **three** sources agree: the cache publishes the projectile id on a named item
   (parameter 2940, pinned), the RS3 wiki states that this creature attacks with that named
   weapon/ammunition, and the authored 910-era `data/npcs/combatDefs.json` row already carries the
   same number. Creatures without that keep landing hits with no projectile.
5. Acceptance and unit tests that decode the emitted frames independently.

## 6. Known residual before starting (carried into the report)

* The engine resolves a creature's swing on the launch tick and `Native950Hits` pins the hit mask's
  delay field to 0 ("Delays in arbitrary legacy content have not been assigned a native clock
  unit"), so the hitsplat is drawn as the projectile leaves rather than as it lands. The mask
  *does* carry a delay field; assigning it a clock unit is a separate derivation and is not done
  here.
* Which of `MAP_PROJANIM`'s two id fields is the graphic stays an inference (3b).
