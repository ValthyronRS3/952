# Stream `instancing` - dynamic map regions on 950, and Death's office (21 September 2026)

Baseline `6761b31`, branch `r3/instancing`, worktree `temp/top50/wt/instancing`.

**The blocker is gone.** `REBUILD_REGION` is derived from the 950 client binary, emitted, and
consumed by a real instanced room. `Native950PacketDispatcher.sendDynamicMapRegion` is no longer
strict.

| | before | now |
|---|---|---|
| `REBUILD_REGION` | "unverified", refused | opcode 5, size -2, full field walk, emitted |
| instanced square | none | `Native950InstanceRegion`, collision copied from the source squares |
| ownership | none | one owner, entry/exit/logout/death/teleport/shutdown, no leaked region, NPC or roster entry, and no checkpoint ever records an instance tile (round 2) |
| #7 Death's office | "an instance, and instancing is blocked" | a private copy of the real office, with Death in it |

---

## 1. The packet

Full derivation, with the elimination trail and every address:
`reports/r3-instancing-rebuild-region-derivation.md`. In summary:

* **Opcode 5, size -2.** Reached by one chain with no assumptions about registration order:
  `REBUILD_NORMAL`'s loader `0x1402fdae0` -> the shared scene constructor `0x1402ff360` -> its only
  other caller `0x1402fdce0` -> that function's only caller, `0x1400f6bfa`, inside the registered
  parser `0x1400f6750`. The two loaders differ exactly as a static and a dynamic scene must: one
  fills the map-source slot and leaves the palette slot empty, the other does the reverse.
* **14-byte header**, field by field from the parser's cursor: chunkY (LE u16, b0..b1), an unused
  byte, npcBits (plain, b3), a map-size byte that must be 5 (b4), a scene-kind byte that must be
  `0x81..0x84` (b5), chunkX (LE u16, b6..b7), palette origin chunk X and Y (BE u16 each), width and
  height in chunks. Three fields differ from `REBUILD_NORMAL` in ways that frame silently and
  render wrongly: endianness on both chunk fields, and the missing `+128` on npcBits.
* **Palette**: for plane 0..3, x, y - one bit, and when set 26 more holding
  `(plane<<24)|(chunkX<<14)|(chunkY<<3)|(rotation<<1)`, most-significant-bit-first, flushed to a
  byte boundary. The 26-bit decode is read straight off the consumer at `0x140316033`.
* **Two facts recorded for the next agent**, neither used here: the packet takes the same optional
  5,119-byte login player bit stream in front of its header under the same first-scene gate
  (`0x140125570`), and a source square the client does not hold yet is *requested* rather than
  refused - `0x1403160bd` appends it to the scene's pending list.
* **Refused, and why**: kinds 5 and 7 (the "re-apply a palette to the existing scene" values) are
  derived but not emitted. Nothing this project can run distinguishes them from 4 and 6, so the
  always-construct value `0x81` is the only one on the wire.

`Native950Protocol.ServerPacket.REBUILD_REGION(5, -2)` carries the citation.

## 2. The server side

`network/com/rs/network/protocol/modern950/Native950DynamicScene.java` (new) - the palette model,
the encoder and a decoder used by the tests. Pure: no world, no session, no cache.

`game/com/rs/game/Native950InstanceRegion.java` (new) - one map square built from a palette.

* **Collision is the part the audit warned would silently break, so it is not copied.** Only the
  direction-independent floor bit (`RegionMap.addFloor`, `0x40000`) is copied positionally. Every
  wall and object bit is *regenerated* by re-placing the source chunk's objects at their rotated
  destination tiles, because those bits name a compass direction and a rotated copy of them would
  block the wrong side of a wall. The instance's clipping therefore comes from the source chunks,
  never from the destination coordinates.
* **The source is the already-loaded `Region`**, not the cache. This is deliberate and it fixed a
  live defect: `DynamicRegion.loadRegionMap` carries its own inline copy of the **910**
  map-settings decoder, and the 950 tile format `Region.loadMapSettings` handles starts with a
  `jagx` magic and a version byte and stores 16-bit heights. Feeding a 950 square to
  `DynamicRegion` desynchronises on the first tile and produces garbage collision. Nothing calls it
  today, which is why nobody had noticed. This stream does not use it and does not edit it.
* Tiles no palette entry covers stay fully blocked (`-1`), like a void square, so a partially built
  instance cannot be walked off the edge of itself.

`game/com/rs/game/player/client/Native950Instances.java` (new) - ownership and address space.

* **One owner per instance, one instance per owner.** A second `enter` for the same owner is
  refused.
* **Allocation only uses map squares the cache defines no group for at all** - no terrain, no
  locations, no spawn rows, nothing to overwrite. `MapBuilder.findEmptyRegionHash` does *not* make
  that check (it only asks `DynamicArea`), which is why this allocator exists instead of reusing
  it. A released square is reused, including when the world has since left its ordinary
  void-square placeholder behind.
* **Release is deferred to the per-tick sweep**, never done under the owner's feet: while a player
  stands in a square, every `World.updateEntityRegion` re-registers them in it and would resurrect
  the id the instant it was freed. `leave` starts the walk out; the sweep frees the square on the
  tick the owner arrives outside. That single mechanism also covers **death, a lodestone, a
  developer teleport and anything else that moves a player**, so no content has to know instances
  exist. `onLogout` additionally moves the saved position back outside *before* the session's
  checkpoint, so a *clean* logout never resumes in a square that no longer exists. **Round 2:** an
  *unclean* shutdown is covered too, at the root - no checkpoint ever records an instance tile
  (`savedPositionOf`, section 8). `releaseAll` still has no shutdown hook wired to it, but it now
  walks an owner who is still standing inside back out before freeing their square, so it is safe
  for whoever wires one.
* **NPCs go through the authored-population channel that already exists**
  (`Native950World.addAuthoredNpc` / `removeAuthoredNpc`), not a second roster. Release removes
  them from the world and the roster, then drops the region, which takes its ground items and
  objects with it.

Shared files touched, one hook each: `Native950Session.tickFrame` publishes the dynamic scene when
its player is inside an instance and calls the sweep; `Native950Session.close` calls `onLogout`;
`Native950PacketDispatcher.sendDynamicMapRegion` stops being strict;
`Native950Protocol` gains the enum row; `Player.sendDeath` gains one guarded line;
`Native950DeathDialogue`'s existing "Leave." option also leaves the office;
`Native950CachePreflight` verifies the new pins.

## 3. Death's office (#7)

The office is a **real place on this cache's world map**, not an invention: map square 6,10, chunks
(50,83)..(53,85), tiles 400..431 x 664..687. Located by scanning every map square in cache index 5
for the objects the RS3 wiki's *Death's office* article names
(`tools/instancing/ObjectPlacementScan.java`), and mapped tile by tile with
`tools/instancing/DeathsOfficeProbe.java`. The square carries **Death's door** (92118, 412,684),
the **War's Retreat** portal (92113, 406,677), **Closure's Study** (119121, 422,677), the **bank
chest** (83634, 415,677), the **boss collection log** (109558, 416,680), **Death's note** (92112,
414,677) and Muncher's **dog basket** (28338, 417,682) - every landmark the article lists. The
article's own infobox map point is `x=414 y=674` with `mapID=-1` ("this is a dynamic region"), and
414,674 lands inside that rectangle; it is the room's entry tile.

`Native950DeathsOffice` copies the office's three occupied planes into a private square, places
Death (30288 - the same NPC the ledger already knows) behind his desk, and walks the character in.
**The escrow is untouched**: the same `Native950DeathLedger`, the same rows, the same fees, the
same chatbox. `Player.sendDeath` gains one guarded line that runs after the ledger has already
committed; a character who lost nothing never sees the office, and if the room cannot be built the
character simply stays where they respawned with Death holding their items on the same terms.
That "only when something is held" gate is a **scope limit, not retail behaviour**: the RS3 wiki's
*Death's office* article says every death outside the Wilderness is transported here, and only its
account of the beta ties the visit to having lost items. Sending every death here is a later
decision; this build ships the office as the reclaim presentation.

Local approximations, stated rather than hidden:

* **Where Death stands.** Retail seats him at his desk and no source publishes the tile. He is put
  on the free tile immediately behind the desk block (414,681), and both that tile and the entry
  tile are asserted free *in the built instance*, not assumed.
* **The way out is Death's own "Leave." option.** The office's doors - Death's door, the War's
  Retreat portal, Closure's Study - all sit inside solid wall runs on this cache's map, so with the
  office's real collision copied faithfully none of them can be reached from inside the room; in
  retail they are opened by scripts this revision has no binding for, and the retail exit (the
  Death's Hourglass respawn choice) has no bound interface either. Carving a hole in the copied
  collision to make a door work would have been a lie about the map, so the conversation is the
  exit instead. This changes nothing about what Death holds or charges.
* **Planes.** Only the three planes the office occupies are copied, each to its own plane.
* **Rotation 0.** See the limit in section 5.

New pin file `resources/native950/instancing-950.properties` (stream-owned, 7 object definitions +
1 NPC definition, SHA-256 over the raw bytes; objects index 16 `id>>>8/id&255`, NPCs index 18
`id>>>7/id&127`), generated by `tools/instancing/DeathsOfficePins.java`. Every name is confirmed in
`dumps/objects.txt` / `dumps/npcs.txt`. `Native950DeathsOffice.verifyCacheBindings` re-hashes every
pin *and* re-checks the placement of six of the seven pinned objects - Death's door, Death's note,
the bank chest, the War's Retreat portal, Closure's Study and the boss collection log; Muncher's
dog basket (28338) is pinned and re-hashed but its tile is not asserted - so a cache change moves
the office loudly rather than silently. `Native950CachePreflight` calls it.

## 4. What was run

Commands are `source temp/top50/tools.sh` then:

```
t5_compile instancing                                        -> clean
t5_run instancing com.rs.game.player.client.Native950InstanceAcceptance
t5_run instancing com.rs.game.player.client.Native950DeathsOfficeAcceptance
t5_run instancing com.rs.game.player.client.Native950DeathAcceptance
t5_run instancing com.rs.game.player.client.Native950DeathLedgerAcceptance
t5_run instancing com.rs.game.player.client.Native950LodestonesAcceptance
t5_run instancing com.rs.game.player.client.Native950ObjectNavigationAcceptance
t5_run instancing com.rs.game.player.client.Native950WorldNavigationAcceptance
t5_run instancing com.rs.game.player.client.Native950RewardsAcceptance
t5_test instancing Native950DynamicSceneTest Native950InstanceTemplateTest ... (13 classes)
t5_check_eol instancing
```

**`Native950InstanceAcceptance` - PASS, 31 checks** (32 PASS lines with the summary), 538 parsed encrypted frames over 21 engine
ticks (27 checks / 518 frames / 18 ticks before round 2 added the persistence section). It drives a
real session and asserts, among others:

* the allocated square has no map group in index 5, and is a `Native950InstanceRegion`;
* a second instance for the same owner is refused;
* the entry tick publishes `REBUILD_REGION` and **no** `REBUILD_NORMAL`;
* the decoded frame's header fields are the owner's own chunk, the square's own chunk origin and
  8x8, and its palette carries exactly the nine copied chunks with every other slot skipped;
* the server's region and the published palette are **the same table**, entry for entry;
* **all 64 tiles of the interior chunk carry the source square's exact collision mask** (21 of them
  blocked), and unmapped chunks stay fully blocked;
* the map-placed Lumbridge door is copied as an *original* object (the door handler refuses spawned
  ones on purpose), an **encrypted Open click swings it inside the instance** and reaches the wire,
  and **the real world's door is untouched**;
* an NPC placed through the authored channel is registered in the instance region, has an exact
  walking route across the copied collision, and an **encrypted NPC option-1 click** routes without
  a handler failure;
* **rotations 1, 2 and 3**: the published palette carries the rotation, all 87 copied tiles around
  single-tile locs keep their walkability, and all 136 interior steps (30 blocked) are blocked in
  the *rotated* direction - the check a copied wall bit would silently fail;
* leaving releases the square, its NPC and its roster entry and republishes the real region;
* a second entry **reuses the freed square** and leaves the region table and authored roster at
  their baseline;
* a logout inside an instance moves the saved position back outside, and a teleport out is caught
  by the per-tick sweep with no content hook;
* **(round 2)** a real per-tick checkpoint taken while the owner stands inside the instance, read
  back off disk from a real `Native950SaveStore`, records the tile **outside**; the instance square
  has neither of the two index-5 files the login path requires and the checkpointed square has
  both; `releaseAll()` walks an owner who is still inside back out before freeing the square; and
  outside an instance the checkpoint still records the player's own tile exactly as before.

**`Native950DeathsOfficeAcceptance` - PASS, 12 checks**: the pins and every landmark placement; a
respawn with nothing held builds no office; the **real** ledger escrows 11 stacks and the respawn
sends the character into their own office with the ledger unchanged; the palette carries all 36
office chunks on their own three planes, unrotated; all six pinned landmarks are in the copy; the
copied floor carries 139 blocked and 629 walkable tiles; Death stands in it through the authored
channel with an exact route to him; an **encrypted option-1 click walks the character to him and
opens the ledger's existing chatbox, unchanged**; the real square 6,10 keeps its door and gains no
NPC; and Death's "Leave." returns the character to the tile they respawned on, releases the office
and Death with it, and leaves the ledger at 11 stacks.

**Regressions - all PASS**: `Native950DeathAcceptance` (8 checks), `Native950DeathLedgerAcceptance`
(243 checks, 35 encrypted inputs), `Native950LodestonesAcceptance` (108 encrypted actions, 872
ticks, 6,126 frames), `Native950ObjectNavigationAcceptance` (12 checks),
`Native950WorldNavigationAcceptance`.

**JUnit - OK (194 tests)** in one run across thirteen classes: `Native950DynamicSceneTest` (new,
14), `Native950InstanceTemplateTest` (new, 5), `Native950PlayerInfoTest`,
`Native950GroundItemsViewTest`, `Native950ObjectClippingTest`, `Native950DeathLedgerTest`,
`Native950DeathExtrasTest`, `Native950MapAreasTest`, `Native950DispatcherTest`,
`Native950ActionRouterTest`, `Native950BindingsTest`, `Native950DialoguesTest`,
`Native950FeatureStateTest`.

### Two failures that are not this stream's

* **`Native950RewardsAcceptance` fails** with "Destroy did not open the confirm-destroy group".
  The **identical** failure is in `temp/top50/out/baseline-logs/Native950RewardsAcceptance.log`
  from the untouched pre-pass build; STATUS.md lists it among six known pre-existing failures.
* **`Native950ClassScanTest` fails under `t5_test`** with "duplicate class from the directory and
  jar passes". It is a harness artifact: `t5_test` puts the worktree's `out/<stream>` *and* the
  runtime classpath (which contains `Valthyron952/build/classes/java/main`) on the classpath, so
  every `com.rs.game.npc.combat.impl` class is scanned twice. Measured: running the same test class
  with only the project's own build classes on the classpath gives **OK (4 tests)**. It passes
  under gradle (STATUS.md's 2,110-test gate) and fails for any stream that runs it through
  `t5_test`.

### A regression that fails before the fix

`Native950DynamicSceneTest.headerMatchesTheParsersReads` and `bitsAreWrittenMostSignificantFirst`
both fail on any encoder that writes the two chunk fields big-endian, biases npcBits by 128, or
packs the 26-bit word least-significant-bit-first - the three mistakes an encoder ported from
`REBUILD_NORMAL` or from the 910 writer would actually make. They were written against the parser
walk, not against the encoder.

## 5. Remaining gaps and limits, stated plainly

1. **No live signed-in verification.** Nothing here has been seen rendered by the real client; this
   project has no such route (STATUS.md, "Not done"). Everything is proven at the wire and in the
   engine.
2. **Multi-tile locs under rotation.** A loc whose definition is bigger than one tile moves its
   anchor when its chunk is rotated, by the rule `DynamicRegion.translate(x,y,rot,sizeX,sizeY,objRot)`
   implements. That rule is the engine's inherited 910 convention and this project has no way to
   check it against the 950 client, so the rotation acceptance excludes tiles within two of such a
   loc (87 of 576 tiles survive the filter, which is why the sample is stated rather than implied),
   and **everything this stream ships uses rotation 0**. Rotations 1-3 are encoded, built and
   proven for single-tile locs.
3. **`REBUILD_REGION` carries no area field.** An instance therefore cannot change the client's
   declared cache area; a source square outside it is requested by the client rather than refused
   (`0x1403160bd`), but that path is unexercised here. A room copied from a distant area is
   untested.
4. **Scene kinds 5, 6 and 7** are derived but not emitted; what distinguishes 4 from 6 and 5 from 7
   is not determined.
5. **Login inside an instance** is not built. The optional player bit-stream prefix is derived and
   recorded; changing the login burst belongs to the login owner.
6. **Multi-occupant instances** are out of scope: the palette is per-viewer state on the client and
   this ownership model is deliberately single-owner. A party instance needs a second design pass.
7. **The office's own doors are not usable from inside**, and the retail Death's Hourglass respawn
   choice is still unbound; see section 3.
8. **Neighbouring void squares are not evicted.** Walking into an instance makes the engine's
   ordinary region window create plain `Region` placeholders for the void squares around it, and
   `World.getRegion` creates one for any id it is asked about. The world has never evicted those
   for any square a player visits; the allocator reuses them rather than leaking a square per
   instance, and the acceptance proves a second cycle does not grow the region table.
9. **#19 and #47 are not built.** This stream delivers the capability they were blocked on and one
   consumer. `DynamicArea`/`MapBuilder`/`DynamicRegion` are left untouched and still carry the 910
   defects listed in `reports/r3-instancing-audit-2026-09-21.md`; a future housing or Dungeoneering
   pass should build on `Native950Instances`, not on them.
10. ~~**An unclean shutdown can strand a character in a released square.**~~ **Fixed in round 2**,
   at the root rather than at the login path: nothing ever checkpoints an instance tile any more.
   See section 8. The residual is one line of honesty: a profile written by an *earlier build of
   this branch* while its owner stood inside an instance still holds that tile, and the login path
   refuses it (it does not silently strand it). No such profile exists outside a disposable
   acceptance directory, because no acceptance and no probe in this stream reads or writes an
   account file.

## 6. Persistence

**No persistent state was added. No feature tag was taken.** An instance is runtime-only: it is
released on logout, and the owner's saved position is moved back outside before the session's
checkpoint. Round 2 closed the gap the verification pass found: the session checkpoints every tick,
so `Native950Interactions.saveSnapshot` now asks `Native950Instances.savedPositionOf(player)` for
the position it writes, and that is the tile the owner will be put back on whenever they stand
inside their own instance. **No checkpoint, clean or unclean, can record an instance tile**, and
the engine's live position is untouched - only the bytes written to the profile change. Outside an
instance the answer is the player's own tile, which is why the login burst is byte-identical to the
baseline (section 8). Death's escrow keeps its existing tag 2 and its existing layout, untouched.

## 7. Files

New, owned by this stream:

* `network/com/rs/network/protocol/modern950/Native950DynamicScene.java`
* `game/com/rs/game/Native950InstanceRegion.java`
* `game/com/rs/game/player/client/Native950Instances.java`
* `game/com/rs/game/player/client/Native950DeathsOffice.java`
* `game/com/rs/game/player/client/Native950InstanceAcceptance.java`
* `game/com/rs/game/player/client/Native950DeathsOfficeAcceptance.java`
* `tests/modern947/Native950DynamicSceneTest.java`, `tests/modern947/Native950InstanceTemplateTest.java`
* `resources/native950/instancing-950.properties`
* `tools/instancing/{scene_family_scan,shift_scan,disp_scan}.py`,
  `tools/instancing/{ObjectPlacementScan,DeathsOfficeProbe,DeathsOfficePins}.java`,
  `tools/instancing/check-eol-branch.sh` (round 2)
* `reports/r3-instancing-rebuild-region-derivation.md`,
  `reports/r3-instancing-audit-2026-09-21.md`, this report

Shared files, one local hook each: `Native950Protocol.java` (+1 enum row),
`Native950Session.java` (the dynamic scene, the sweep, `onLogout`),
`Native950PacketDispatcher.java` (`sendDynamicMapRegion` no longer strict),
`Native950DeathDialogue.java` ("Leave." also leaves the office),
`Native950CachePreflight.java` (+1 verification call),
`Player.java` (+1 guarded line at the end of the respawn step),
`Native950DeathAcceptance.java` (a LIMIT message that said instancing was blocked),
`Native950Interactions.java` (round 2: `saveSnapshot` asks for the position instead of reading it
off the player - the only line of the router this stream touches).

---

## Verification (adversarial)

Independent pass on branch `r3/instancing` at `fef2aaf`, baseline `6761b31`. Everything below was
re-measured in this session; nothing is taken from the implementation report. 65 claims checked,
**6 refuted**, all six wording defects in comments or in this report, none a behaviour defect.
The working tree was clean when the pass started (`git status --porcelain` empty).

### A. The packet derivation - re-walked from the binary

| # | claim | verdict | evidence |
|---|---|---|---|
| 1 | client binary SHA-256 `fc749254...` | CONFIRMED | `sha256sum` on `OpenNXT/data/clients/950/win64/original/rs2client.exe` |
| 2 | `serverProtNames.toml` names 19 packets, only `63 = REBUILD_NORMAL` is map-related | CONFIRMED | re-read the file: 19 rows, one match |
| 3 | `dis950.py str rebuild` / `str mapsquare` give 0 hits | CONFIRMED | re-ran both: `# 0 string hits` |
| 4 | `0x1402ff360` has exactly two callers | CONFIRMED | `xrefs` -> `1402fdbaf`, `1402fddd8` |
| 5 | `0x1402fdce0` has exactly one caller, `0x1400f6bfa` | CONFIRMED | `xrefs` -> 1 direct xref |
| 6 | `0x1400f6bfa` sits inside parser `0x1400f6750` | CONFIRMED | `func 0x1400f6750` prints `1400f6bfa call 0x1402fdce0` |
| 7 | opcode 5 registers `0x1400f6750`, size -2 | CONFIRMED | `protocol-analysis/950-native.json` handler row; `950-server-sizes.toml` `5 = -2` |
| 8 | only opcode 5 of the 221 registered handlers reaches the palette loader | CONFIRMED | re-ran `scene_family_scan.py --calls 0x1402fdae0,0x1402fdce0`: exactly `5 -> 0x1402fdce0`, `63 -> 0x1402fdae0`, `# 2 handlers` |
| 9 | b0..b1 centre chunk Y, LE u16, no bias | CONFIRMED | `1400f67a1..1400f67b0`: `movzx eax,[rdx+rcx-2]`, `movzx r8d,[rdx+rcx-1]`, `shl r8d,8`, `add r8d,eax` |
| 10 | b2 is never read | CONFIRMED | cursor advances by 2 at `1400f67b3`; only `[rcx+rdx+1]` (b3) is read |
| 11 | b3 NPC bit width, PLAIN | CONFIRMED | `1400f67bb` -> `edi`, stored raw at `1400f686f` `mov [rcx+0xc0e8],edi`; no bias, unlike REBUILD_NORMAL's `add al,0x80` |
| 12 | b4 must be 5 or the packet aborts | CONFIRMED | `1400f683b cmp r11b,5 / jne 0x1400f6df4`, the error return |
| 13 | b5 `0x81..0x84` map to kinds 4..7, anything else aborts | CONFIRMED | `1400f67ed lea ecx,[r10+0x80]` then `cmp cl,1/2/3` and `cmp r10b,0x84`, else `jne 0x1400f6df4` |
| 14 | b6..b7 centre chunk X, LE u16, no bias | CONFIRMED | `1400f67e2` / `1400f67e8`, `shl r9d,8; add r9d,eax` |
| 15 | b8..b9 and b10..b11 are BIG-endian u16 | CONFIRMED | `1400f68c6 rol cx,8` and `1400f68e2 rol dx,8`, both gated on the `0x3020100` byte-order probe |
| 16 | the header is exactly 14 bytes | CONFIRMED | the cursor walk ends at `old+14`, then `1400f69a0 mov eax,[rbx+0x18]; shl eax,3` starts the bit stream |
| 17 | **b8..b9 is the X axis, b10..b11 the Y axis** | CONFIRMED | `0x1402fdce0` puts `[rdi+4]` (b8b9) in arg10 `[rsp+0x48]` and `[rdi+8]` (b10b11) in arg11 `[rsp+0x50]`; `0x1402fdae0` fills the same two slots with its `r8d`/`r9d`, and `r8d` is hash1's high 14 bits, which `Native950Packets.sceneHeader` already records as X. The width byte b12 pairs with arg12 |
| 18 | the centre pair lands in the same globals as REBUILD_NORMAL | CONFIRMED | `1400f6c98 mov rax,[rbp-0x39]; mov [rbx+0x698],rax` writes both dwords at once |
| 19 | palette loop is plane(4), then x(b12), then y(b13) | CONFIRMED | `[rbp-0x41]=4` at `1400f6800`, decremented at `1400f6b32`; `r12=b12` loop `1400f6aa2..1400f6b28`; `r14=b13` loop `1400f6ae0..1400f6b1e` |
| 20 | 1 presence bit then 26 payload bits | CONFIRMED | `1400f6ae0 mov edx,1` then `1400f6af3 lea edx,[rax+0x19]` with `rax==1` |
| 21 | `-1` is the skip sentinel | CONFIRMED | `1400f69af mov r15d,0xffffffff`, written at `1400f6b14` |
| 22 | the byte cursor resumes at `(bitPos+7)/8` | CONFIRMED | `1400f6b3d..1400f6b67` |
| 23 | `0x1400fef30` reads most-significant-bit-first | CONFIRMED | disassembled: `8-(bitPos&7)` remainder masked and shifted LEFT, tail `shr edx,cl` - the standard RS bit reader |
| 24 | entry is `(plane<<24)|(chunkX<<14)|(chunkY<<3)|(rot<<1)` | CONFIRMED | `140316038 shr eax,0x18; and eax,3`; `140316041 shr ecx,1; and cl,3`; `140316050 shr r13d,3; and r13d,0x7ff`; `140316054 shr r12d,0xe; and r12d,0x3ff`. The 10-bit field is X and the 11-bit field Y by the world's own shape |
| 25 | out-of-range palette indices are skipped, not fatal | CONFIRMED | `140316002 js` and `14031601e jge`, both to `140316126` |
| 26 | kinds 4 and 6 always construct | CONFIRMED | `1400f6b92 lea eax,[rsi-4]; test eax,0xfffffffd; je` the construct path |
| 27 | the same optional login bit-stream prefix gates both parsers | CONFIRMED | `1400f6775..1400f678c` is byte-identical to REBUILD_NORMAL's `1400f6e34..1400f6e4b` |
| 28 | the 5,119-byte figure | CONFIRMED | `Native950Packets.java:723 byte[] initial = new byte[5119]` |
| 29 | the engine's own 910 NXT encoder writes the same 26-bit word and the same 6-byte header tail | CONFIRMED | `core/com/rs/network/packet/PacketDispatcher.java:1482-1507` |
| 30 | `REBUILD_REGION(5,-2)` does not collide with an existing row | CONFIRMED | 53 `ServerPacket` rows parsed, no duplicate opcode; opcode 5 appears once |
| 31 | the -2 size descriptor is right | CONFIRMED | the acceptance's ISAAC drain reads 518 frames through the length prefix and `Native950DynamicScene.decode` asserts `consumed == body.length`; a wrong descriptor would desynchronise the whole stream |

### B. Encoder, engine and ownership

| # | claim | verdict | evidence |
|---|---|---|---|
| 32 | `Native950DynamicSceneTest` 14 tests, `Native950InstanceTemplateTest` 5 | CONFIRMED | counted `@Test`: 14 and 5 |
| 33 | those tests fail on a BE / +128 / LSB-first encoder | CONFIRMED | they assert raw `body[0..13]` positions and bit `(entry>>>(25-i))&1` against the parser addresses, not against the encoder's own model |
| 34 | the 13-class JUnit run is OK (194 tests) | CONFIRMED | re-ran `t5_test`: `OK (194 tests)` |
| 35 | collision is regenerated, not copied; only the floor bit is positional | CONFIRMED | `Native950InstanceRegion.copyChunk`; the acceptance compares all 64 masks of the interior chunk with the source (21 blocked) |
| 36 | tiles no palette entry covers stay fully blocked | CONFIRMED | `Arrays.fill(..., -1)` before the copy; the acceptance asserts an unmapped chunk is not walkable |
| 37 | the allocator only takes squares with no index-5 group | CONFIRMED | `allocate()` tests `fileExists(archive,3)` and `(archive,0)`, the same two files `DynamicRegion`/`Region` read; the acceptance re-tests the allocated id |
| 38 | `MapBuilder.findEmptyRegionHash` makes no cache check | CONFIRMED | it only calls `regionExists` -> `DynamicArea.regionExists` |
| 39 | `DynamicRegion.loadRegionMap` cannot read this cache | CONFIRMED | it starts tile records at offset 0 and reads one byte for flag `0x8`; `Region.loadMapSettings` requires `0x6a616778` plus version 1 and reads a short |
| 40 | a second entry reuses the freed square and the region table does not grow | CONFIRMED | measured: same square 1,1; 21 regions, 1 authored NPC |
| 41 | instanced NPCs use the existing authored channel | CONFIRMED | `addAuthoredNpc`/`removeAuthoredNpc`; the roster returns to baseline |
| 42 | **`releaseAll` covers shutdown** | **REFUTED** | nothing calls it outside the two acceptance programs' `finally` blocks. Corrected in the class javadoc and in section 2 |
| 43 | **"nothing about a character's save changes"** | **REFUTED** | `tickFrame` checkpoints every tick, so a shutdown that never runs `onLogout` leaves the last checkpoint inside the instance square and the character resumes on a blocked void square. Recorded as limit 10 in section 5 and in section 6 |

### C. The login and session path - frame-level before and after

| # | claim | verdict | evidence |
|---|---|---|---|
| 44 | a FRESH profile's wire is unchanged | CONFIRMED, measured | `6761b31` was exported with `git archive` and compiled separately; one VERIFY-only probe outside the worktree drives the same fresh-profile admission burst plus 25 engine ticks, including a move and an explicit `loadMapRegions()`, on both builds. Baseline and `fef2aaf` both emit **484 frames, SHA-256 `314ea243e02d841eee55687108a2d5d188213536af8c0f5de7f0b47130a18ca2`** - byte-identical, and repeatable |
| 45 | `tickFrame` publishes the dynamic scene only inside an instance | CONFIRMED | `Native950Instances.scene` returns null unless the owner's region IS the instance; the ternary falls back to the untouched `rebuildScene` call |
| 46 | `sweep` is a no-op outside an instance | CONFIRMED | one `LinkedHashMap.get` that returns null; covered by #44 |
| 47 | `onLogout` runs before the session checkpoint | CONFIRMED | `Native950Session.close` order |
| 48 | `sendDynamicMapRegion` is no longer strict | CONFIRMED, with a note | true, but the hook is unreachable for a native player: its only caller in the tree is the `isAtDynamicRegion()` branch of `Player.loadMapRegions`, which the native branch returns before |

### D. Death's office

| # | claim | verdict | evidence |
|---|---|---|---|
| 49 | the office is map square 6,10, chunks 50..53 x 83..85 | CONFIRMED, independently | re-ran `ObjectPlacementScan` over all **5,173** map squares for the seven ids: every landmark hits square 6,10 only, at 412,684 / 414,677 / 415,677 / 406,677 / 422,677 / 416,680 / 417,682 - exactly the pinned tiles |
| 50 | the wiki infobox point is `x=414 y=674`, `mapID=-1` | CONFIRMED | re-fetched *Death's office*: `{{Map|mapID=-1|x=414|y=674|zoom=3}}` |
| 51 | the seven object ids and NPC 30288 are named as claimed | CONFIRMED | `dumps/objects.txt` / `dumps/npcs.txt` |
| 52 | the pin file holds 7 object and 1 NPC SHA-256s, verified at preflight | CONFIRMED | file read; `verifyCacheBindings` runs in both acceptances under `-Dvalthyron.native.verifyCache=true` |
| 53 | **`verifyCacheBindings` re-checks that each landmark is still placed** | **REFUTED** | six of the seven: the dog basket (28338) is pinned and re-hashed but its tile is not asserted. Section 3 corrected |
| 54 | **"Death's door is the way back" / "the office's only exit in this build"** | **REFUTED** | `DOOR_ID` is only ever used as a landmark; the exit is Death's "Leave." option, as `leaveIfInside` and section 3 already said. Both comments corrected |
| 55 | **the office acceptance "leaves through the copied Death's door with an encrypted object click"** | **REFUTED** | it leaves with an encrypted interface response to Death's "Leave.". Class javadoc corrected |
| 56 | **"a character who lost nothing never sees the office, exactly as the wiki describes"** | **REFUTED** | the wiki's *Getting there* says every death outside the Wilderness is transported here; only its account of the **beta** ties the visit to having lost items. The gate is a defensible scope limit, not retail behaviour. Javadoc and section 3 corrected |
| 57 | the "Leave." hook fires only for the menu's fifth option | CONFIRMED | `Native950DeathDialogue`, `stage==MENU`, `choice==4` |
| 58 | the escrow is untouched | CONFIRMED | measured: 11 stacks before the office, 11 after leaving |
| 59 | the real square 6,10 keeps its door and gains no NPC | CONFIRMED | acceptance check re-run |

### E. Gates, re-run in this session

| # | claim | verdict | evidence |
|---|---|---|---|
| 60 | `t5_compile instancing` clean | CONFIRMED | exit 0, no diagnostics, before and after the fixes |
| 61 | the acceptance numbers | CONFIRMED, exact | `Native950InstanceAcceptance` 27 checks / 518 frames / 18 ticks; `Native950DeathsOfficeAcceptance` 12 checks; `Native950DeathAcceptance` 8; `Native950DeathLedgerAcceptance` 243 checks / 35 encrypted inputs; `Native950LodestonesAcceptance` 108 actions / 872 ticks / 6,126 frames; `Native950ObjectNavigationAcceptance` 12; `Native950WorldNavigationAcceptance` PASS |
| 62 | `Native950RewardsAcceptance` fails identically on the untouched baseline | CONFIRMED | same message, `Destroy did not open the confirm-destroy group`, at the same line of `out/baseline-logs/Native950RewardsAcceptance.log` |
| 63 | `Native950ClassScanTest` is a `t5_test` harness artifact | CONFIRMED, re-measured | it fails under `t5_test`; with `Valthyron952/build/classes/java/main` off the classpath the same class gives `OK (4 tests)`. `Utils.getClasses` collects one directory per `getResources` hit, so a package present in two directories is scanned twice |
| 64 | `t5_check_eol instancing` does not see this branch | CONFIRMED | `check-eol.sh` hardcodes `BASE=e92f813` and `top50/$s`, so `r3/instancing` is never compared. Hand check against `6761b31`: all seven pre-existing files are 100% CRLF before and after, and their CR counts grew by exactly the number of added lines |
| 65 | `Native950Interactions.java` is byte-identical to the baseline | CONFIRMED | it does not appear in `git diff --name-only 6761b31..HEAD` |

### Fixes made by this pass

All six are wording, in comments or in this report. No behaviour was changed and no test was
weakened; the acceptances and the JUnit set were re-run afterwards.

1. `Native950DeathsOffice` class javadoc: the way out is Death's "Leave.", not Death's door.
2. `Native950DeathsOffice.DOOR_ID` comment: a pinned landmark, explicitly **not** an exit.
3. `Native950DeathsOffice.onRespawn` javadoc: the "only when something is held" gate is a scope
   limit, and the wiki says the opposite for retail.
4. `Native950DeathsOfficeAcceptance` class javadoc: it leaves through an encrypted interface
   response to Death's "Leave.", not through an object click on the door.
5. `Native950Instances` class javadoc and section 2: `releaseAll()` is offered but unwired, and it
   would not rescue a checkpoint written inside the square.
6. Sections 3, 5 and 6 of this report: the six-of-seven placement checks, the new limit 10, and the
   save caveat.

### Unresolved

> **Round 2 status of this list, added afterwards and not by the verification pass:** the high item
> and two of the four low items are fixed - see section 8, which also corrects what an in-instance
> save actually does (it is refused at admission, not walked into a void square) and shows the fix
> did not need the login-path guard this list expected. The office exit and the dead
> `sendDynamicMapRegion` hook remain open, with reasons, in 8.5.

* **Highest-value follow-up, not merge-blocking: the unclean-shutdown stranding (limit 10).** It
  needs a login-path guard, and the brief is right that the login burst is not this stream's to
  change without its own frame-level before-and-after. It matters far more for #19 and #47, whose
  instances would be long-lived, than for an office a character walks out of in one conversation.
* `Native950Instances.enter`'s failure path removes the region and the `BY_REGION` row but not the
  `BY_OWNER` row, so an exception thrown after the owner is registered leaves a dangling ownership
  entry. It self-heals on the next `sweep` - the owner is not in the region, so the instance is
  released - which is why it is recorded rather than patched.
* `Native950InstanceRegion.copyChunk` leaves the projectile mask at 0 for a source tile that is
  fully blocked (`-1`) while setting the movement mask to `-1`. No projectile crosses an instance
  in this stream, so nothing exercises it.
* The office has no exit other than Death's conversation. A character who dismisses the chatbox can
  re-click Death, teleport, or log out (which returns them), so it is recoverable, but a reachable
  door or the Death's Hourglass interface would be better once either is bound.
* `Native950PacketDispatcher.sendDynamicMapRegion`'s new hook is dead code for a native player.
  Harmless, and honest about why, but it proves nothing at runtime.

---

## 8. Round 2 - the unresolved high item, resolved

The adversarial pass left exactly one high item, and it was right:

> An unclean shutdown can strand a character. `Native950Session.tickFrame` checkpoints the owner's
> position every tick and only `Native950Instances.onLogout` moves it back outside, so a kill or a
> crash that never closes the session leaves the last checkpoint on an instance tile.

### 8.1 What actually happens then - measured, and worse than it was described

The round-1 report and the verification section both said such a character "resumes on a fully
blocked void square and has to teleport out". That is not what this engine does. The native login
path already tests the saved square against the cache, in `Native950World.attachOnWorld`:

```java
int archive = com.rs.utils.Utils.getMapArchiveId(saved.x() >> 6, saved.y() >> 6);
if (!Cache.STORE.getIndexes()[5].fileExists(archive, 3)
        || !Cache.STORE.getIndexes()[5].fileExists(archive, 0))
    throw new IllegalStateException("Saved position has no map square in the selected modern cache");
```

and `Native950Instances.allocate()` only ever takes a square for which **both** of those files are
absent. The two conditions are exact complements: a profile that recorded an instance tile is
**refused at admission** - that character cannot log in at all until someone edits the file. It
fails closed, which is the right direction, but it is a lockout, not a teleport home. The
acceptance now asserts both halves of that complement rather than asserting the words:

```
PASS: the instance square 1,1 has no index-5 map group - a profile saved there is refused at
      admission - while the checkpointed square 50,50 has one
```

### 8.2 The fix: the checkpoint never sees an instance tile

The brief is right that the login burst is not this stream's to change, so the fix is at the other
end - where the value is written, not where it is read. One new method:

```java
public static WorldTile savedPositionOf(Player player) {
    if (player == null) return null;
    Instance instance = of(player);
    if (instance == null || instance.released) return new WorldTile(player);
    if (player.getRegionId() != instance.regionId
            && (player.getNextWorldTile() == null
                    || player.getNextWorldTile().getRegionId() != instance.regionId))
        return new WorldTile(player);
    return instance.returnTile();
}
```

and one line in the single place a checkpoint reads a position,
`Native950Interactions.saveSnapshot()`:

```java
WorldTile at = Native950Instances.savedPositionOf(player);
return containers.saveSnapshot(player.getUsername(), at.getX(), at.getY(), at.getPlane());
```

Properties this has that a login-path guard would not:

* it holds for **every** checkpoint - the per-tick one, the starter one in `ready()`, the one in
  `close()` - not only for the login that follows a crash;
* it needs no new persistent state, no new tag and no migration;
* the engine's live position is untouched, so movement, NPC and ground-item views, region ownership
  and every emitted frame are unchanged. Entering an instance no longer dirties `POSITION` at all,
  so it does not even cost a save write;
* it degrades to the identity function outside an instance, which is why the login burst is
  byte-identical (8.4).

`onLogout` still moves the owner out and is still what makes a *clean* logout correct; this is the
belt under that brace. `releaseAll()` now also walks an owner who is still standing inside back out
before it frees the square, so it is a usable shutdown hook rather than half of one - the round-1
javadoc's "it would not help anyway" is gone, together with the thing it described.

### 8.3 The regression, measured in both directions

`Native950InstanceAcceptance` gained a `persistence` section (4 new checks, 31 in total). It drives
the real session with a real `Native950SaveStore` in a temporary directory, enters the instance,
dirties one section so the ordinary per-tick checkpoint really writes while the owner stands
inside - that is exactly the checkpoint an unclean shutdown leaves behind - and then reads the
profile back **off disk**:

* with the fix (`bd5c9ee`):
  `PASS: a checkpoint taken while the owner stood inside the instance wrote 3222,3218,0 - outside
  it - so a kill or a crash between ticks cannot strand this character`
* with that one line reverted and nothing else changed, the same program stops at the first
  assertion of that section:
  `AssertionError: A checkpoint taken inside the instance saved the instance square itself
  (87,88,0)` - region 1,1, the allocated instance square.

The revert was compiled with `t5_compile_files` and run in the same session; the file was then
restored from a byte copy and the whole tree recompiled.

### 8.4 The shared router: a frame-level before and after

This is the one line of `Native950Interactions.java` - the router every stream shares - that this
stream touches, and it runs inside the login path's own `ready()` checkpoint, so it gets the
treatment the brief demands for a login change.

`6761b31` was exported with `git archive` into a scratch directory and compiled separately. One
VERIFY-only probe **outside** the worktree (`LoginBurstProbe`, package `com.rs.game.player.client`,
compiled against each build in turn) drives a fresh profile's admission burst **with a real save
store attached**, then 25 engine ticks including a move and an explicit `loadMapRegions()`, and
prints the frame count and the SHA-256 of the concatenated encrypted bytes:

| build | frames | sha256 | checkpoints | final tile |
|---|---|---|---|---|
| baseline `6761b31` | 486 | `5f7d478edf7b447c6954759c238b95e5a25d4ca7e6d4bcd859dedf6425a36459` | 3 | 3223,3218,0 |
| branch `bd5c9ee` | 486 | `5f7d478edf7b447c6954759c238b95e5a25d4ca7e6d4bcd859dedf6425a36459` | 3 | 3223,3218,0 |

Byte-identical, including the number of checkpoints the session wrote and where it ended up.

### 8.5 The low items from the verification pass

| item | round 2 |
|---|---|
| (a) `enter`'s failure path leaves the `BY_OWNER` row | **fixed**: the catch removes it with the other two rows, so a throw cannot refuse the owner's next entry |
| (b) `copyChunk` leaves the projectile mask at 0 for a fully blocked source tile | **fixed**: such a tile is now `-1` in both masks, exactly what the untouched remainder of the square already is. It is unreachable from a real source square - a `Region`'s masks start at 0 and the native loader never writes `-1` - so it is defensive only |
| (c) the office has no exit but Death's conversation | **open, and out of reach**: the doors sit in solid wall runs and Death's Hourglass has no bound interface on this revision. Recoverable by re-clicking Death, teleporting or logging out |
| (d) `sendDynamicMapRegion`'s new hook is dead code for a native player | **open, deliberately**: its only caller is the `isAtDynamicRegion()` branch of `Player.loadMapRegions`, which the native branch returns before. Removing the 910 entry point is a bigger shared-file edit than leaving it lenient and documented |
| (e) `t5_check_eol` is structurally blind to `r3/*` branches | **worked around, not patched**: see 8.6 |

### 8.6 Line endings, checked for real

`t5_check_eol instancing` prints `--- 0 rewritten file(s) found`, and that is still vacuous:
`temp/top50/check-eol.sh` hardcodes `BASE=e92f813` and the branch name `top50/<stream>`, so it
compares nothing for `r3/instancing`. That script is shared harness tooling that eleven agents are
using concurrently, so this pass did **not** edit it. Instead the same two tests, with the baseline
and the branch as arguments, are committed as `tools/instancing/check-eol-branch.sh` (stream-owned,
so it cannot conflict), and its output is the evidence:

```
$ bash tools/instancing/check-eol-branch.sh 6761b31 r3/instancing
    ok game/com/rs/game/player/Player.java CR 12456->12460, lines 12456->12460 (100% -> 100%)
    ok game/com/rs/game/player/client/Native950DeathAcceptance.java CR 222->222, lines 222->222 (100% -> 100%)
    ok game/com/rs/game/player/client/Native950DeathDialogue.java CR 179->182, lines 179->182 (100% -> 100%)
    ok game/com/rs/game/player/client/Native950Interactions.java CR 2655->2660, lines 2655->2660 (100% -> 100%)
    ok game/com/rs/game/player/client/Native950PacketDispatcher.java CR 1216->1220, lines 1216->1220 (100% -> 100%)
    ok game/com/rs/game/player/client/Native950Session.java CR 607->617, lines 607->617 (100% -> 100%)
    ok game/com/rs/tools/modern/Native950CachePreflight.java CR 124->125, lines 124->125 (100% -> 100%)
    ok network/com/rs/network/protocol/modern950/Native950Protocol.java CR 199->201, lines 199->201 (100% -> 100%)
--- 8 pre-existing file(s) compared between 6761b31 and r3/instancing, 0 rewritten file(s) found
```

All eight pre-existing files are 100% CRLF before and after, and every CR count grew by exactly the
number of lines added. The script is offered to whoever runs the r3 merge; the harness fix itself -
making `BASE` and the branch prefix overridable - belongs to whoever owns `temp/top50`.

### 8.7 Everything re-run in round 2

```
t5_compile instancing                                                   -> clean, exit 0
Native950InstanceAcceptance        -> PASS, 31 checks, 538 frames, 2 encrypted actions, 21 ticks
Native950DeathsOfficeAcceptance    -> PASS, 12 checks
Native950DeathAcceptance           -> PASS, 8 checks
Native950DeathLedgerAcceptance     -> PASS, 243 checks, 35 encrypted inputs
Native950LodestonesAcceptance      -> PASS, 108 encrypted actions, 872 ticks, 6,126 frames
Native950ObjectNavigationAcceptance-> PASS, 12 checks
Native950WorldNavigationAcceptance -> PASS
Native950BankAcceptance            -> PASS, 104 encrypted actions, 4,952 frames   (new in round 2)
Native950EquipmentAcceptance       -> PASS, 314 frames                            (new in round 2)
JUnit, 13 classes in one run       -> OK (194 tests)
bash tools/instancing/check-eol-branch.sh 6761b31 r3/instancing         -> 0 rewritten
```

`Native950BankAcceptance` and `Native950EquipmentAcceptance` were added to the regression set for
round 2 because both drive `Native950Interactions.saveSnapshot` through a real container round
trip, which is the method this pass changed.

Two failures were re-measured against the untouched baseline build in this session and are **not**
this stream's:

* `Native950RewardsAcceptance` - `Destroy did not open the confirm-destroy group`, character for
  character the message in `temp/top50/out/baseline-logs/Native950RewardsAcceptance.log`.
* `Native950PersistenceSmoke` - `Initial encrypted REBUILD must use authoritative saved position
  and the live cipher stream`. **It fails identically on `6761b31`**, at the same assertion
  (`Native950PersistenceSmoke.assertInitialScene`, line 603), on a build compiled from the
  `git archive` export described in 8.4. It was not run in round 1; it is recorded here because it
  exercises the saved position and therefore had to be measured on both builds before the change in
  8.2 could be called clean.

### 8.8 What is still open after round 2

* Nothing that blocks a merge, and nothing high.
* (c) and (d) above, unchanged and explained.
* Limits 1-9 in section 5, unchanged: no live signed-in rendering check exists in this project,
  multi-tile locs under rotation follow the inherited 910 rule, `REBUILD_REGION` carries no area
  field, scene kinds 5/6/7 are derived but not emitted, login *inside* an instance is still not
  built (and no longer needs to be for safety - a crashed owner now resumes outside), instances are
  single-owner, the office's doors are not usable from inside, neighbouring void squares are not
  evicted, and #19 and #47 are not built.
