# TOP50 round 3, stream `projectiles` - 21 September 2026

Goal **#10**: make a ranged or magic creature attack actually show a projectile. Branch
`r3/projectiles`, baseline `6761b31`. Paths are worktree-relative. The audit this round started
from is `reports/r3-projectiles-audit-2026-09-21.md`; the round-2 derivation it builds on is
`reports/r2-combat2-projanim-evidence.md`.

No quest content was added or changed. No persistent state was added: **PERSISTENCE_CHANGED: no**,
no feature tag taken.

## Summary

| item | result |
|---|---|
| **The graphic id** | **found, in the cache, on this revision.** RS3 parameter **2940** is the projectile graphic, and **752 named items and 26 named spell structs carry it**. Zero NPC definitions do - round 2's negative stands exactly as measured, it was simply the wrong table |
| **Creatures shipped** | **6 creature ids, 3 projectiles**, each with three independent sources agreeing on the number. The authored table carries a projectile for **119 NPC ids under 69 distinct creature names**; the remaining **66 names (113 ids)** are refused, by measurement, and listed |
| **The packet** | `MAP_PROJANIM` (950 opcode 114, 20 bytes) now has a **writer**, `Native950Packets.mapProjAnim`, with the zone-selection pair, and it is emitted on the swing by `Native950MeleeCombat` |
| **Generality** | the projectile is a per-row optional field on the combat profile (`Native950NpcCombatProfile.attackProjectile()`), backed by `resources/native950/projectiles-950.tsv`. **Adding a creature later is a row and two pins, not code** |
| **CS2** | measured negative, re-measured and reproduced by the verification pass: parameter 2940 is pushed **zero times** in all 21,098 scripts of cache index 12, and so are 2920 and 2933. No CS2 script reads the cache's projectile-graphic parameter family |
| **Client binary** | the graphic field is forwarded verbatim to `[effect+0x70]`, the head of the record that also holds the times, the lock-on and the two tiles; the client consults **no table and no default**, and the packet carries no range field |
| **Per-creature attack range** | **still nothing publishes one.** Restated as a limit, with two more directions checked and eliminated |

## Part 1 - where the id actually was

Round 2 proved that no NPC definition parameter is an attack projectile, over all 119 parameters on
7,822 attackable definitions, split by combat class. That measurement is correct and this round
re-confirms it: **zero** NPC definitions carry parameter 2940 at all.

But the inherited engine already reads parameter 2940 as the projectile graphic, in two independent
places written against an RS3 cache:

* `content/com/rs/game/player/combat/PlayerCombat.java:508` - `ammoDefs.getCSOpcode(2940)` for a
  ranged weapon's ammunition;
* `content/com/rs/game/player/combat/PlayerCombat.java:1731` -
  `int projectileGfx = spellData.getIntValue(2940);` for a magic spell.

`tools/projectiles/ProjectileSourceScan.java` asked the whole 950 cache who carries it:

```
t5_probe projectiles tools/projectiles/ProjectileSourceScan.java \
    com.rs.game.player.client.ProjectileSourceScan <out.tsv>
-> items=752  structs=26  npcs=0   (graphic index 9264, 63,741 item definitions)
-> reports/r3-projectiles-param2940-carriers.tsv
```

The 752 items are the ranged weapons and ammunition, **each one named in `dumps/items.txt`**, and
the values are internally coherent families: knives 212..218 in material order, darts 226..231,
javelins 200..205, throwing axes 35..41, the whole bolt family on 27, and single-carrier ids such
as `Hand cannon shot` 2143 and `Toktz-xil-ul` 2985. The 26 structs carry their own **name** in
parameter 2794 beside the cast (2920) and hit (2933) graphics: `Confuse` 103 / hit 104, `Weaken`
106 / 107, `Curse` 109 / 110, `Snare` 178 / 180, `Entangle` 178 / 179, `Bind` 178 / 181,
`Telekinetic Grab` 143, `Polypore Strike` 2035, `Soul Strike` 7873, `Death Skulls` 7882.

That is a projectile graphic id this revision publishes, name-checked, with nothing guessed. It is
keyed by item or spell, never by creature - so a creature can only inherit one if an independent
source says which named weapon it attacks with.

## Part 2 - the rule a row has to clear, and the sweep that applied it

**Three independent sources must produce the same number:**

1. **cache** - the id is published in parameter 2940 on a NAMED item; the item's raw index-19
   definition, its name and the parameter value are pinned and re-read at startup;
2. **wiki** - the RS3 wiki states, *in prose on the creature's own page*, that the creature attacks
   with that named weapon or ammunition. A drop table does not count: what a creature drops is not
   what it fires;
3. **authored** - the inherited 910-era `data/npcs/combatDefs.json` row for that creature already
   carries the same `attackProjectile` number and types it RANGE.

`tools/projectiles/wiki_weapon_match.py` applies that join mechanically over **all 69 distinct
creature names** that carry an authored projectile - 119 NPC ids collapse to those 69 names, and
the sweep keys on the name because the wiki page does - against their own wiki pages
(`temp/top50/wiki/projectiles/`, fetched with `t5_wiki`; every one of the 69 has a page there, so
nothing is skipped for want of a fetch). Output: `reports/r3-projectiles-wiki-match.txt`.

```
python tools/projectiles/wiki_weapon_match.py reports/r3-projectiles-param2940-carriers.tsv \
    <wiki-dir> data/npcs/combatDefs.json <dumps>/npcs.txt reports/r3-projectiles-wiki-match.txt
-> creatures with an authored projectile: 69; where the wiki names a carrying item and the
   two numbers agree: 3
```

### The three that clear it

| creature | ids | projectile | cache carrier (parameter 2940) | wiki sentence |
|---|---|---:|---|---|
| Karil the Tainted | 2028 | **27** | item 4740 **Bolt rack** (and the whole bolt family) | "He attacks with ranged using his [[Karil's crossbow\|2-handed crossbow]] and [[bolt racks]]." |
| Chaos dwarf hand cannoneer | 8776, 8777 | **2143** | item 15243 **Hand cannon shot** - the **only** item on the revision that publishes 2143 | "a [[chaos dwarf]] toting a [[hand cannon]]. These are the only monsters in the game that drop the weapon and its ammo, [[hand cannon shot]]s" + "Cannoneers attack mainly with slow, but powerful [[ranged]] attacks" |
| Skeletal archer | 12044, 12045, 12046 | **2487** | items 16477 **Sagittarian arrows** / 15957 (b) | "He appears to be wearing a [[Sagittarian equipment\|Sagittarian armour set]], along with a [[sagittarian longbow]] and [[Sagittarian arrows\|arrows]]." |

Six creature ids. The table is `resources/native950/projectiles-950.tsv`, one line per creature
with the carrier item, the wiki page and the quoted sentence; the pins are
`resources/native950/projectiles-950.properties` (SHA-256 of each creature's raw index-18
definition and each carrier's raw index-19 definition), generated by
`tools/projectiles/ProjectilePinGenerator.java`, which name-checks every id before writing it.

### Refused, with the reason (the rest of the elimination trail)

* **TokHaar-Xil 15202** (authored projectile 2985). The cache carrier is unambiguous - item 6522
  `Toktz-xil-ul` is the only item that publishes 2985 - and the item page says "a [[Ranged]] weapon
  used by the [[TzHaar]], most notably the [[TzHaar-Xil]]". But that sentence names the **TzHaar**
  variant, not the TokHaar one the authored row is for, and the TokHaar-Xil page itself never says
  what it throws. **The named variant fails on the other side:** the wiki's ranged TzHaar-Xil ids
  are 2606 and 2609, and their authored rows are MELEE with no projectile, so shipping them would
  mean promoting their *reach* as well - which nothing on this revision publishes. Refused on both
  routes rather than half-sourced.
* **Zamorakian sniper 22492** (215 = the `Black knife` projectile). The wiki's sniper page has
  three versions with published ids 17591/21483 (Bow) and 17593/21485 (knives, crossbow); **22492
  is not among them**, so the wiki says nothing about the creature the authored row means.
* **Wight ranger 22479 (15), Ancient ranger 22499 (1066), Wight hunter (Ranged) 22448 and Fallen
  champion 22483 (1120), Seren archer 22470 / Automaton 22475 (249)**: their ids have carriers
  (rune arrow, Zaryte bow, dragon arrow, chargebow), but every mention of ammunition on those pages
  is in the **drop table**. No prose says what they fire.
* **Airut 18622** (authored 2143, the hand-cannon shot). Airuts are not hand cannoneers; the
  authored row is a reuse. The wiki page says nothing about thrown ammunition. Refused.
* **The remaining 57 names** have no cache carrier for their authored id at all (38 of the 47
  distinct authored ids are carried by nothing), so there is nothing to corroborate. 3 shipped +
  9 named above + 57 = the 69 names; re-counted by the verification pass, which found the earlier
  "60" and "63" wrong because they mixed creature names with NPC ids.

## Part 3 - the writer

`Native950Packets.mapProjAnim(offsetX, offsetY, deltaX, deltaY, lockOn, graphic, startHeight,
endHeight, startTime, endTime, angle, slope)` writes the twenty bytes in the order the client's own
parser reads them, with a range check on every field and the graphic sentinel `0xFFFF` refused
because it aborts the packet at `0x140114893`. A shot is always the **pair**
`UPDATE_ZONE_PARTIAL_FOLLOWS` + `MAP_PROJANIM`, because the projectile's start tile is expressed
relative to the zone base that packet sets.

`Native950Projectiles` owns the table, the pins, `verifyCacheBindings()`, the pure geometry
(`shot(from, to, sceneOrigin, graphic)`) and the per-viewer emission. The geometry refuses rather
than wraps: a cross-plane shot, a start tile outside the viewer's scene and a tile delta that does
not fit a signed byte all return null and nothing is sent.

### Every constant, and where it comes from

| field | value | source |
|---|---|---|
| start tile | the shooter's `getCoordFaceX/Y(size)` | the legacy encoder's own start tile for a creature projectile (`World.java:2232`) |
| destination | the target's tile at launch | written explicitly, because the lock-on is 0 |
| start / end height | **41 / 16** | the inherited engine's own values for an ordinary creature ranged attack: `npc/com/rs/game/npc/combat/Default.java:38` and `KarilCombat.java:29` both call `World.sendProjectile(npc, target, projectile, 41, 16, 41, 35, 16, 0)` |
| launch delay (start time) | **35** cycles | the same call's `delay` argument |
| duration (end time) | `35 + distance*30/(41/10)` | the legacy encoder's own formula, `core/com/rs/network/packet/PacketDispatcher.java:720`, at the authored speed 41, with `distance` that encoder's own `Utils.getDistance` - the floored **Euclidean** distance (`game/com/rs/utils/Utils.java:772`), so a diagonal flies longer than a straight shot of the same tile span (corrected by the verification pass; it first shipped as the Chebyshev tile count) |
| angle (legacy `curve`) | **255** | the only byte value that says "no angle": `0x140114860` reads it and `0x140114874` folds **255 to -1**, and a byte 0..254 can only ever produce a non-negative angle (`0x140132730`: `value * 0x140BBFC74` = value x 2pi/256 radians, stored at `[effect+0xac]`). **Corrected by the verification pass:** the constructor's own `cmp eax, 0xff` default at `0x14013271f` (which would load `0x140BC0330` = `-1.0f`) is *unreachable from this packet*, because the parser has already folded `0xff` away; the folded -1 goes down the multiply branch and lands as `-0.0245437f`. Negative either way, but not the `-1.0f` constant the first wording claimed. The legacy field here is `curve`, and the engine's own creature call passes **16**; that value is deliberately not sent, because the unit of a non-negative angle on this revision is not derived |
| slope (legacy `creatorSize*64 + startDistanceOffset*64`) | **0** | the parser multiplies this field by four (`0x140114972`) against a 512-world-units-per-tile scale (`0x140BC01C4 = 512.0f`, `0x140BBFD54 = 0.5f`), so the legacy 64 a size-1 creature sends is half a tile of **start-distance offset**, not a slope. The unit was not derived when the writer was written, so it sends 0 - the projectile starts exactly on the shooter's face tile instead of half a tile along the line of flight. A stated deviation from the legacy value, not a copy of it |
| lock-on | **0** ("none") | the value the legacy encoder writes with no receiver. The 24-bit encoding of a *negative* player reference is not derived (947 wrote it in sixteen bits), so it is not guessed - see the limits |
| b0 bit 7 | **clear** | the legacy encoder's b0 is `offsetX<<3 \| offsetY`, so the flag the parser keeps separately is never set |
| trailing 3 bytes | **0** | the parser advances the cursor past them and never reads them |

### The hook

One branch in `Native950MeleeCombat`, in the single place a creature's swing resolves:

```java
// #10: the creature's optional verified attack projectile, emitted with the swing.
if(fighter.profile.attackProjectile()>0)
    Native950Projectiles.emit(npc,player,fighter.profile.attackProjectile());
```

`attackProjectile()` is a lookup on the profile, not a constructor field, so no other stream's
profile call sites move and adding a creature does not touch Java at all.

## Part 4 - proof, from independently decoded frames

`Native950ProjectilesAcceptance` (`t5_run projectiles com.rs.game.player.client.Native950ProjectilesAcceptance`):

```
PASS projectiles: 2937 checks, 2 independently decoded projectile frames
   (2923 before the verification pass added the diagonal-distance checks)
```

* **Part A** re-reads all six rows against the running cache: creature and carrier hash to their
  pins, both still carry their names, the carrier still publishes the projectile in parameter 2940,
  the authored row still carries the same number and types the creature RANGE, and the profile the
  catalogue builds carries the projectile.
* **Part B**, on the encrypted wire, decodes the two emitted frames **byte by byte with a reader
  transcribed from the parser walk**, never by calling the writer:

```
DECODED 8776 Chaos dwarf hand cannoneer: projectile graphic 2143 (item 15243 "Hand cannon shot"
  parameter 2940) flew from 3252,3235 to 3253,3235 over 1 tile(s), heights 41->16, cycles 35->42,
  on the same swing that landed a RANGE_DAMAGE hit of 350 life points.
DECODED 8776 Chaos dwarf hand cannoneer: the same creature shooting 3 tiles takes cycles 35->57
  against 35->42 for one tile, so the flight follows the distance.
```

  The zone selection is decoded the way the client parser reads it (`zoneY`, `-zoneX`, `plane+128`)
  and the start tile is reconstructed from the viewer's own scene origin and checked against the
  shooter's face coordinate; the destination is checked against the target's tile; the flag bit,
  lock-on, heights, launch delay, duration, angle, slope and the three skipped bytes are each
  asserted. The second shot is fired after the player is moved out to range, so the scene origin,
  the zone selection and the flight time all move with it.
* **Part C** is the negative control: an ordinary creature (Goblin 12353) fights for twelve ticks,
  lands hits, and emits **no** `MAP_PROJANIM` frame. (Corrected wording: Part C passes on the old
  tree too, because nothing emitted a projectile there. The part that fails before the change is
  **Part B** - on the old tree 8776 never puts a `MAP_PROJANIM` on the wire at all.)
* **Part D** proves the scene guards and that the flight time follows the legacy formula for
  distances 1..7 straight and 1..7 diagonal (the diagonal cases were added by the verification
  pass with the Euclidean-distance fix).

`Native950ProjectileTest` (JUnit, `tests/modern947/`): `OK (8 tests)` after the verification pass
added the diagonal-distance regression (it was 7). Three literal twenty-byte
fixtures transcribed from the parser walk (including an all-maximums fixture, so a widened or
narrowed field moves a byte, and a negative-deltas fixture, so a signed field cannot become a
biased one), the `0xFFFF` graphic sentinel and every out-of-range field refused, the geometry and
its guards, the flight-time formula over fifteen distances, and the table's own integrity.

### Regressions

| program / suite | result |
|---|---|
| `Native950ModernAreaAcceptance` | PASS (11,812 checks, 669 NPCs placed) |
| `Native950MeleeAcceptance` | PASS |
| `Native950RangedAcceptance` | PASS |
| `Native950LifeSignsAcceptance` | PASS (4,971 checks, 1,632 decoded frames) |
| `Native950CombatRowsAcceptance` | PASS (18,855 checks) |
| `Native950CombatDataAcceptance` | PASS (5,630 checks) |
| JUnit `Native950ProjectileTest Native950GroundPacketsTest Native950CombatDataTest Native950CombatRowCorrectionsTest Native950MeleeCombatTest Native950NpcCombatProfileTest Native950CombatStylesTest` | `OK (91 tests)` (90 before the verification pass added one) |
| `t5_compile projectiles` | ok |
| `t5_check_eol projectiles` | `0 rewritten` |

## Part 5 - per-creature attack range: still nothing, from two more directions

Round 2 measured that nothing on this revision publishes a per-creature attack range. This round
checked the two sources the prompt named and found the same answer:

* **the client binary.** The derived twenty-byte `MAP_PROJANIM` carries no range, speed or creature
  field, and the effect the client builds from it stores the graphic id verbatim at
  `[effect+0x70]` (`0x140127afc` -> `0x140132610`, `0x140132646`/`0x140132651`), beside the start
  time `+0x74`, the end time `+0x78`, the lock-on `+0x80` and the two tiles `+0x84`..`+0x90`.
  **No table and no default is consulted.** A per-creature reach is not a client-side concept here.
  (The verification pass corrected the slot: `[this+0x50]`, which the first wording named, takes
  the plane global `0x140C6E900`, not the graphic. See the audit, section 3b.)
* **CS2.** Parameter 2940 is pushed zero times across all 21,098 scripts, and so are 2920 and 2933
  (`reports/r3-projectiles-cs2-literals.tsv`, re-measured by the verification pass and reproduced
  exactly); the client's scripts never read this parameter family at all, let alone a reach. What
  this measures is the parameter family, not every possible projectile call: it is evidence that
  no script reads the cache's projectile ids, not a proof that no script can draw one.
* **the wiki.** `Infobox Monster` has no attack-range field. It publishes `speed`, the attack
  *interval*, which the engine already uses.

So the limit stands unchanged and is **restated, not fixed**: a promoted ranged or magic creature
keeps the reach its authored row gave it, and the engine's blanket seven-tile RANGE/MAGE reach is
what every ranged row uses - including the three shipped here, which fire from up to seven tiles.

## Part 6 - limits, stated plainly

1. **The hitsplat is drawn as the projectile leaves, not as it lands.** The engine resolves a
   creature's swing on the launch tick, and `Native950Hits` deliberately refuses any hit with a
   non-zero delay ("Delays in arbitrary legacy content have not been assigned a native clock
   unit"), pinning the mask's delay field to 0. The client's hit mask **does** carry a delay -
   `Native950PlayerMasks.Hit.of(type, damage, delay)`, written by `hitSmart` in the derived 0x40
   writer at `0x14012D140..0x14012D844` and forwarded by the client at `0x14012d498` to
   `0x14037c0d0`, which compares it against existing entries' `+8` field. Assigning that field a
   clock unit is a separate derivation and was **not** done here, so it is not used. The visible
   consequence is bounded: the flight is 35..102 client cycles inside a seven-tile reach - 35..87
   straight (one to seven tiles), and up to 35 + 9*30/4 = 102 on the longest diagonal, which the
   legacy encoder's Euclidean distance measures as nine tiles.
2. **The projectile does not follow a moving target.** The lock-on field is written as 0 because
   the 24-bit encoding of a negative player reference is not derived (947 wrote that field in
   sixteen bits). The destination tile is written explicitly, so the shot flies to where the target
   stood at launch.
3. **Which of the packet's two id fields is the graphic remains an inference**, as round 2 stated.
   Three consistent datapoints now support it - the `0xFFFF` sentinel shared with opcode 14's
   graphic field, the one-for-one match with the legacy encoder's field order, and the fact that
   the u16 is the unnamed head of the effect's own record (`[effect+0x70]`, with the start time,
   end time, lock-on and both tiles at `+0x74`..`+0x90`) while the u24 is stored separately at
   `+0x80` - but no single instruction names the spot-animation index.
4. **The angle and slope fields are written at 255 and zero, which are not the legacy values.**
   In the legacy layout these two are `curve` and `creatorSize*64 + startDistanceOffset*64`, and
   the engine's own creature call sends 16 and 64. 255 is the one byte the client folds to a
   negative angle (`0x140114874`), i.e. "no curve"; 0 is no start-distance offset. So the
   projectile flies straight and starts exactly on the shooter's face tile rather than half a tile
   along the line of flight. Stated as a deviation, not as a copy of the legacy encoder.
5. **Karil the Tainted never fires today.** His row is verified and pinned, but
   `Native950NpcCombatCatalog` refuses the creature for an unrelated reason - "invalid authored
   combat stats" - so no profile is ever built for him. The acceptance reports this per row rather
   than hiding it; the row is already correct for whenever another stream fixes those stats.
6. **Six NPC ids (three creature names) out of the 119 ids / 69 names that carry an authored
   projectile.** Every other one is refused by measurement and listed in Part 2. Creatures without
   a verified id land hits with nothing drawn, exactly as before.
7. **Magic creatures get nothing.** All three shipped rows are ranged. The 26 named spell structs
   publish projectiles for *spells*, and no creature page names a spell in a way that clears the
   same bar. The mechanism is identical the day one does.
8. **Emission is per viewer, to native players in the shooter's map regions only**, and a viewer
   whose scene cannot express the shot is skipped rather than sent a wrong zone.

## Part 7 - reproducing this

```
source <project>/temp/top50/tools.sh
t5_compile projectiles
t5_probe projectiles tools/projectiles/ProjectileSourceScan.java \
    com.rs.game.player.client.ProjectileSourceScan <out.tsv>        # the 752/26/0 carrier census
t5_probe projectiles tools/projectiles/NpcParamStructScan.java \
    com.rs.game.player.client.NpcParamStructScan <out.tsv>          # NPC parameter -> struct: eliminated
t5_probe projectiles tools/projectiles/ProjectilePinGenerator.java \
    com.rs.game.player.client.ProjectilePinGenerator <out.properties>
t5_probe projectiles tools/projectiles/ProjectileRowAdmission.java \
    com.rs.game.player.client.ProjectileRowAdmission                # which rows the catalogue admits
python tools/projectiles/cs2_literal_census.py <out.tsv> 2940 2920 2933 2143 2985
python tools/projectiles/wiki_weapon_match.py <carriers.tsv> <wiki-dir> data/npcs/combatDefs.json \
    <dumps>/npcs.txt <out.txt>
t5_run projectiles com.rs.game.player.client.Native950ProjectilesAcceptance
t5_test projectiles Native950ProjectileTest
python <950RevTest>/tools/dis950.py func 0x140114720   # the opcode 114 field walk
python <950RevTest>/tools/dis950.py func 0x140127860   # the pooled effect creator
python <950RevTest>/tools/dis950.py func 0x140132610   # where the graphic id is stored ([effect+0x70])
python <950RevTest>/tools/dis950.py func 0x14010eaa0   # the shared effect base constructor
```

## Files

New, owned by this stream:

* `game/com/rs/game/player/client/Native950Projectiles.java`
* `game/com/rs/game/player/client/Native950ProjectilesAcceptance.java`
* `resources/native950/projectiles-950.tsv`, `resources/native950/projectiles-950.properties`
* `tests/modern947/Native950ProjectileTest.java`
* `tools/projectiles/ProjectileSourceScan.java`, `NpcParamStructScan.java`,
  `NpcAttackStructDump.java`, `ProjectilePinGenerator.java`, `ProjectileRowAdmission.java`,
  `cs2_literal_census.py`, `wiki_weapon_match.py`
* `reports/r3-projectiles-audit-2026-09-21.md`, `reports/r3-projectiles-2026-09-21.md`,
  `reports/r3-projectiles-param2940-carriers.tsv`, `reports/r3-projectiles-cs2-literals.tsv`,
  `reports/r3-projectiles-wiki-match.txt`, `reports/r3-projectiles-npc-2098-structs.txt`,
  `reports/r3-projectiles-npc-param-structs.tsv`

Shared files, one local addition each:

* `network/com/rs/network/protocol/modern950/Native950Packets.java` - the `mapProjAnim` writer
  (new method; nothing else touched)
* `game/com/rs/game/player/client/Native950NpcCombatProfile.java` - the `attackProjectile()`
  accessor (new method; no constructor changed)
* `game/com/rs/game/player/client/Native950MeleeCombat.java` - one guarded branch in the creature
  swing
* `game/com/rs/game/player/client/Native950NpcCombatCatalog.java` - one line calling
  `Native950Projectiles.verifyCacheBindings()` for a creature that has a row

## Verification (adversarial)

A second agent re-checked this branch against the cache, the client binary, the wiki and the
running programs, assuming the implementation and this report were wrong. 52 claims were
spot-checked; 11 were refuted. One was a real code defect (the flight-time distance metric), the
rest were wrong or overstated evidence in the report, the audit and one stale protocol comment.
Everything else reproduced exactly, including both measured negatives, which were re-run rather
than believed.

### Spot-check table

| # | claim | verdict | evidence |
|---|---|---|---|
| 1 | `MAP_PROJANIM` is opcode 114 with a 20-byte body | CONFIRMED | own walk of `dis950.py func 0x140114720`: the cursor advances p0 -> p0+20, matching the descriptor size |
| 2 | b0 is `offsetX<<3` or `offsetY` with bit 7 a separate flag | CONFIRMED | `0x140114757`..`0x14011477f`; the writer's `offsetX<=7` keeps bit 7 clear |
| 3 | b0's high bits pair with zone global `0x140C6E904`, the low three with `0x140C6E908` | CONFIRMED | the same pairing as the OBJ_ADD parser `0x140140b80` (`(offset>>4)&7` -> 904, `offset&7` -> 908), whose writer is already live-verified |
| 4 | bytes 1,2 are signed tile deltas added to the start tile | CONFIRMED | `0x14011478a`, `0x1401147a1` |
| 5 | bytes 3..5 are the BE u24 lock-on | CONFIRMED | `0x1401147bc`..`0x1401147d6`; passed on at `0x140114a04` |
| 6 | bytes 6,7 are the BE u16 graphic and `0xFFFF` aborts the packet | CONFIRMED | `0x1401147e2`, `cmp r14d, 0xffff` at `0x140114893` |
| 7 | bytes 8,9 are signed heights the client scales by sixteen | CONFIRMED | `shl ebp,4` / `shl esi,4` at `0x1401499f3` / `0x1401499ec` |
| 8 | bytes 10..13 are BE u16 start and end time | CONFIRMED | `0x140114818`, `0x14011483a` |
| 9 | byte 14 is the angle and 0xFF folds to -1 | CONFIRMED | read at `0x140114860`, folded by `cmove` at `0x140114874` (the report cited the read address for the fold) |
| 10 | bytes 15,16 are a BE u16 the client multiplies by four | CONFIRMED | `lea ecx,[r15*4]` at `0x140114972` |
| 11 | the last three bytes are never read | CONFIRMED | `lea rax,[r8+3]` at `0x14011488b` and no further read |
| 12 | the layout is field-for-field the legacy `sendProjectileProperNew` with the lock-on widened u16->u24 | CONFIRMED | `core/com/rs/network/packet/PacketDispatcher.java:690-702`: 18 legacy bytes, +1 for the widened lock-on, +1 for the third trailing byte |
| 13 | `UPDATE_ZONE_PARTIAL_FOLLOWS` writes zoneY, -zoneX, plane+128 into 908/904/900 | CONFIRMED | parser `0x140141040` |
| 14 | the client stores the graphic at `[this+0x50]` with `[this+0x54] = -1` | **REFUTED** | re-walking both frames: `[this+0x50]` takes the **plane** global; the graphic is argument 6 of `0x140132610` and lands at `[effect+0x70]`, beside `+0x74` start time, `+0x78` end time, `+0x80` lock-on and `+0x84`..`+0x90` the two tiles. Corrected in the audit and Part 5 - the real slot is better evidence than the one claimed |
| 15 | `0x14013271f` turns the folded -1 into the client's float default | **REFUTED** | that branch tests `== 0xff`, which the parser has already folded away; the -1 goes down `movd/cvtdq2ps/mulss` and lands as `-1 x 2pi/256 = -0.0245437f` at `[effect+0xac]`. The `-1.0f` constant at `0x140BC0330` belongs to the constructor's other callers |
| 16 | 255 is the only angle byte whose meaning is derived | CONFIRMED (reworded) | a byte 0..254 can only produce a non-negative angle, so 255 remains the only "no angle" value - but by the parser's fold, not by that default branch |
| 17 | "slope 0 is the only unambiguous value" | REFUTED as described | positionally this u16 is the legacy `creatorSize*64 + startDistanceOffset*64`, a start-distance offset at 512 world units per tile (`0x140BC01C4`), and the legacy wire never carries 0 for a creature (size 1 -> 64). Writing 0 is a deliberate deviation and is now stated as one |
| 18 | the duration is the legacy encoder's own formula | **REFUTED - real defect, FIXED** | the legacy line measures with `Utils.getDistance`, the floored **Euclidean** distance (`game/com/rs/utils/Utils.java:772`); the writer used the Chebyshev tile count. A 3,3 diagonal flew 57 cycles instead of 65. Fixed in `Native950Projectiles.shot`, with a JUnit regression that fails before the fix (`expected:<65> but was:<57>`) and diagonal cases in the acceptance |
| 19 | heights 41/16, speed 41, delay 35 come from the engine's own creature call | CONFIRMED | `npc/com/rs/game/npc/combat/Default.java:38` |
| 20 | the shot starts at the shooter's `getCoordFaceX/Y(size)` | CONFIRMED | `game/com/rs/game/World.java:2232` |
| 21 | the inherited engine already reads parameter 2940 as the projectile graphic | CONFIRMED | `content/com/rs/game/player/combat/PlayerCombat.java:504-508` (ammunition) and `:1731` (spell) |
| 22 | items=752, structs=26, **npcs=0** carry parameter 2940 | CONFIRMED | `ProjectileSourceScan` re-run against the cache; output byte-identical to the committed TSV |
| 23 | the 26 structs are named spells carrying 2920/2933 beside 2940 | CONFIRMED | Confuse 103/104, Weaken 106/107, Curse 109/110, Bind 178/181, Snare 178/180, Entangle 178/179, Telekinetic Grab 143, Polypore Strike 2035, Soul Strike 7873, Death Skulls 7882 all present in the TSV |
| 24 | CS2 pushes 2940, 2920 and 2933 zero times in all 21,098 scripts | CONFIRMED | census re-run: 21,098 scanned, 45,313 distinct literals, 2940/2920/2933 = 0, 2143 = 0, 2985 = 1 (script 2984); controls 27 (406 pushes) and 2487 (6) prove the scan is not vacuous |
| 25 | "No CS2 script issues a projectile" | OVERSTATED | the measurement covers the projectile parameter family, not every possible call; wording softened in the summary and Part 5 |
| 26 | item 4740 "Bolt rack" publishes 27 | CONFIRMED | dumps + carriers TSV + the startup pin check that runs in the acceptance |
| 27 | item 15243 "Hand cannon shot" is the revision's only carrier of 2143 | CONFIRMED | one row in the carriers TSV |
| 28 | item 16477 "Sagittarian arrows" publishes 2487 | CONFIRMED | carriers TSV (9 carriers, all Sagittarian variants plus Deathspore arrows) |
| 29 | the authored rows carry the same numbers and type all six RANGE | CONFIRMED | `data/npcs/combatDefs.json`: 2028 -> 27, 8776/8777 -> 2143, 12044/12045/12046 -> 2487, every one RANGE |
| 30 | the three wiki sentences exist in prose on those pages | CONFIRMED | `temp/top50/wiki/projectiles/*.wikitext` |
| 31 | the wiki pages are about these NPC ids | CONFIRMED (extra) | the infoboxes publish `id1 = 2028`, `id1 = 8776 / id2 = 8777`, `id1 = 12044,12045,12046` - an identity check the report did not claim |
| 32 | "all 69 creatures that carry an authored projectile" | **REFUTED** | 119 NPC ids carry one, under 69 distinct names; the sweep keys on names. Corrected throughout |
| 33 | "the remaining 63 creatures are refused" | **REFUTED** | 66 names / 113 ids. Corrected |
| 34 | "the remaining 60 have no cache carrier" | **REFUTED** | 57 names (3 shipped + 9 named + 57 = 69). Corrected |
| 35 | 38 of the 47 distinct authored ids are carried by nothing | CONFIRMED | recomputed from the carriers TSV and `combatDefs.json` |
| 36 | the NPC-parameter-to-struct route dies on structs 14532 (Dessourt) and 14703 (Tarn) | **REFUTED** | neither struct carries 2940; the only 2940-carrying struct parameter 2098 reaches is **14766, the Snare spell row** (Treus Dayth, Ghost). The elimination still holds and the corrected example is stronger |
| 37 | the pins are SHA-256 of the raw index-18/19 definitions and are re-read at startup | CONFIRMED | `ProjectilePinGenerator` name-checks every id before writing; `verifyCacheBindings()` runs in the acceptance and passes |
| 38 | every profile build reaches `verifyCacheBindings()` | CONFIRMED | `Native950NpcCombatCatalog.inspectRunningCache` is the single entry for `fromRunningCache` and `supports` |
| 39 | the acceptance decodes real encrypted frames, not writer output | CONFIRMED | the fixture drains the `EmbeddedChannel`, un-ISAACs each opcode and re-reads the body with a transcribed parser walk |
| 40 | `PASS projectiles: 2923 checks, 2 decoded frames` | CONFIRMED | re-run before the fix: 2923; after the added diagonal checks: 2937 |
| 41 | Karil is verified but refused by the catalogue | CONFIRMED | acceptance row line: "the combat catalogue refuses the creature (invalid authored combat stats)" |
| 42 | the six regression programs pass with the quoted numbers | CONFIRMED | ModernArea 11812, LifeSigns 4971/1632, CombatRows 18855, CombatData 5630, Melee and Ranged all PASS on re-run |
| 43 | JUnit batch `OK (90 tests)` | CONFIRMED | re-run: 90 before, `OK (91 tests)` with the added regression |
| 44 | `Native950Hits` pins the delay to 0 while the mask can carry one | CONFIRMED | `Native950Hits.java:69` refuses `hit.getDelay()!=0`; `Native950PlayerMasks.Hit.of(type,damage,delay)` at :515 |
| 45 | no persistence change, no feature tag | CONFIRMED | nothing under the save layer is touched by the diff |
| 46 | the four shared-file edits are additive and local | CONFIRMED | +49 / +7 / +4 / +4 lines, no reordering or reformatting |
| 47 | the five legacy projectile facades still refuse | CONFIRMED | `Native950PacketDispatcher` lines 840-851 are still `strict(...)` |
| 48 | the zone-selection pair cannot corrupt another packet's zone | CONFIRMED | every zone writer in the tree emits its own selection immediately before its one packet |
| 49 | "Part C is the regression that fails before the change" | **REFUTED** | Part C passes on the old tree as well; Part B is the one that fails there. Wording corrected |
| 50 | the `MAP_PROJANIM` enum comment ("no writer exists", "must not be sent to a 950 client") | **REFUTED - stale** | contradicted by this branch's own writer; the two sentences were corrected in place |
| 51 | the in-zone offset arithmetic | CONFIRMED with a caveat | `x & 7` is correct because every scene origin in the tree is 8-aligned (`(chunk-16)<<3`, `SCENE_SIZE 256`); it would be wrong for an unaligned origin, which nothing produces today |
| 52 | the three twenty-byte JUnit fixtures match the writer | CONFIRMED | each decoded by hand, field by field |

### Fixes made by the verification pass

1. **`Native950Projectiles.shot`** now measures the flight with the legacy encoder's own
   `Utils.getDistance` (floored Euclidean) instead of the Chebyshev tile count, so a diagonal shot
   is in the air as long as the encoder says. `Native950ProjectileTest`
   `aDiagonalShotUsesTheLegacyEuclideanDistanceNotTheTileCount` fails before the fix
   (`expected:<65> but was:<57>`) and passes after; the acceptance gained seven diagonal checks.
2. **The acceptance and the unit test** now derive the expected flight time from a transcription of
   `Utils.getDistance`, so they still check the writer against the legacy source rather than
   against itself.
3. **The client-binary evidence** in the audit (3b) and Part 5 was corrected from `[this+0x50]` to
   `[effect+0x70]`, with the neighbouring record members named.
4. **The angle and slope entries** in Part 3 now say what those fields are in the legacy layout
   (`curve`, `creatorSize*64 + startDistanceOffset*64`), what the client actually does with 255,
   and that 255/0 are deviations from the legacy 16/64 rather than copies of them.
5. **The NPC-parameter-to-struct elimination** (audit 3d) now names the struct that actually
   carries 2940 (14766, Snare) instead of two that do not.
6. **The creature counts** (69/63/60) were corrected to names and ids: 69 names over 119 ids,
   66 names / 113 ids refused, 57 names with no carrier at all.
7. **Part 4's "Part C fails before the change"** was corrected to Part B.
8. **`Native950Protocol.ServerPacket.MAP_PROJANIM`'s** stale "no writer exists / must not be sent"
   comment now points at the writer and the three-source rule.

### Unresolved after verification

* **High: none.** Nothing found would block merging.
* Low: the angle and slope bytes are still sent at 255/0 rather than the legacy 16/64, because the
  unit of a non-negative angle and of the start-distance offset is still not derived; the visible
  consequence is a flat shot that starts on the shooter's own tile.
* Low: `Native950Projectiles.shot` assumes an 8-aligned scene origin (true of every origin in the
  tree today) rather than deriving the in-zone offset from the origin it is given.
* Low: breadth is unchanged - 6 NPC ids of 119. The Skeletal archer's higher Dungeoneering tiers
  (12047 upward) are on the same wiki page but carry no authored combat row, so the three-source
  rule cannot reach them either.
* Low: the hitsplat still lands on the launch tick (limit 1), which remains the highest-value
  piece of unfinished work on this feature.
