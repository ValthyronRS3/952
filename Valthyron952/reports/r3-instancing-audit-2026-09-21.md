# Stream `instancing` - audit before implementing (21 September 2026)

Scope: the dynamic-region capability that blocks **#7 Death's Office**, and behind it **#19**
player-owned houses and **#47** procedural Dungeoneering floors. Baseline `6761b31`.

Audit rows this stream answers:

* #47 - "`sendDynamicMapRegion` still refuses `REBUILD_REGION` as unverified. Solve dynamic-map
  construction, ownership, collision and cleanup first; bounded chambers are not procedural floors."
* #19 - "Dynamic-region dependency is unresolved."
* #7 (round 2 report section 7) - "Untouched and still out of reach. It is an instance and
  `REBUILD_REGION` is refused as unverified."

## (a) Defects found in the code that already exists

1. **`Native950PacketDispatcher.sendDynamicMapRegion` (line 823) refuses the packet.** Correct for
   the evidence that existed; the blocker itself. Resolved by
   `reports/r3-instancing-rebuild-region-derivation.md`: the packet is opcode 5, size -2.
2. **`DynamicRegion.loadRegionMap` cannot read this cache.** It carries its own inline copy of the
   map-settings decoder, written for the 910 format: it starts reading tile records at offset 0 and
   reads one byte for the height flag. The 950 (RS3 >= 936) format that `Region.loadMapSettings`
   handles begins with a `jagx` magic plus a version byte and stores 16-bit heights, and is followed
   by an 8-byte membership bitmap. Feeding a 950 square to `DynamicRegion` therefore desynchronises
   the stream on the first tile and produces garbage collision. Nothing calls it today, which is why
   it was never caught. **This is why the instance regions in this stream do not use
   `DynamicRegion`** - a new `Native950InstanceRegion` sources its collision from the already-loaded
   source `Region`, i.e. from the proven 950 decoder, instead of re-decoding the cache.
3. **`DynamicArea.EXISTING_MAPS` is an unsynchronised `ArrayList` walked by iterator**
   (`getDynamicArea`, `removeDynamicArea`), and `MapBuilder.findEmptyRegionHash` registers an area
   *before* anything is built into it. On the native world every caller would be the world thread,
   but nothing enforces it and nothing releases an area when its owner disappears. The 910 leak
   model is "whoever built it must call `destroyMap`". That is not an ownership model; this stream
   does not reuse it.
4. **`MapBuilder.destroyRegion` calls `player.loadMapRegions()` on every player in the region while
   iterating**, and on the native path `loadMapRegions` only raises a refresh flag - so a native
   player left inside a destroyed region would be told to rebuild a region that no longer exists.
   Ownership has to evict the occupant first and destroy second.
5. **`Player.getMapSize()` returns 0 for a native player** with the comment that the wire scene is a
   fixed 256 tiles. The client's scene-base arithmetic is `chunk - [world+0x6a0]/16`, identical in
   both rebuild packets, so this is consistent and must stay that way: the dynamic rebuild has to
   send the player's own chunk exactly like `Native950Packets.rebuildScene` does, or every zone,
   ground-item and object packet in the scene shifts.

## (b) Missing content the framework can support

1. A **wire encoder** for the derived packet, with the palette entry and the bit stream as pure,
   testable logic.
2. **Instance construction**: allocate a free map square, copy source chunks into it, and keep the
   server's own collision and object views equal to what the client was told. The audit's standing
   instruction names collision as the part that silently breaks; concretely, the instance's clipping
   must be rebuilt from the *source* square's floor bits and objects, re-placed at the destination
   with the chunk rotation applied, not copied from destination coordinates.
3. **Ownership and cleanup**: one owner per instance; entry, exit, logout, disconnect, death inside
   and world shutdown; no leaked region, NPC or ground item; and the authored-NPC accounting that
   `Native950World` already keeps (`spawnNativeNpc` / `authoredNpcs`) reused rather than a second
   roster invented beside it.
4. **Session routing**: the per-tick rebuild in `Native950Session.tickFrame` must publish the
   dynamic scene while the player is inside an instance and the static one otherwise, keeping the
   existing ordering with `Native950GroundItemsView.beforeRebuild` and `Native950ObjectsView`.
5. **Death's Office (#7)** as the first consumer, once the above is proven.

## (c) Out of reach this pass, and why

* **Kinds 5 and 7 of the scene-kind byte** (the incremental "re-apply the palette to the existing
  scene" values). Derived, but nothing this stream can test distinguishes them from 4 and 6, so only
  4 is emitted. See the derivation, section 3.
* **Logging in directly inside an instance.** The optional 5,119-byte player bit stream in front of
  the header is derived and recorded, but a session that boots on a dynamic scene is a change to the
  login burst that belongs with the login owner, not here.
* **Multi-occupant instances.** The palette is per-viewer state on the client and the ownership
  model below is deliberately single-owner; a party instance needs a second design pass.
* **Live client rendering.** No signed-in verification exists in this project (STATUS.md, "Not
  done"). Everything here is proven at the wire and in the engine, not on screen.
* **#19 and #47 themselves.** This stream delivers the capability they were blocked on and one
  consumer (#7). Housing UI/persistence and procedural floor generation are their own goals.
