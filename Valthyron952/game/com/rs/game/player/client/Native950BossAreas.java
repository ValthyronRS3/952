package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.BiConsumer;

/**
 * BOSSES foundation (C0 skeleton, "rect/union work"; world-seam proves and extends): arenas and watched areas
 * (FOUNDATION 2.8). No PvM multicombat table is ported (wiki "Multicombat area": RS3 PvM is multicombat); Wilderness
 * levels arrive with the wilderness-areas pre-step.
 *
 * <p>C0 behaviour: {@link #rect} and {@link #union} are complete. {@link Area#mapped} maps an area into an instance by
 * reverse-mapping each tested tile through the instance's copies; all four per-chunk rotations are inverted exactly (object footprint anchors are
 * resolved by the object placement owner, rather than treated as point coordinates). {@link #floorFree} loads every region the
 * footprint touches first ({@code World.isFloorFree} is always false on an unloaded region, Region.getMask -1,
 * game/com/rs/game/Region.java:858-861). {@link Watch} tracks enter/leave on the movement hook (H2); world-seam proves
 * it on walk, teleport and relocation.
 */
final class Native950BossAreas {
    interface Area {
        boolean contains(WorldTile t);
        /** The same area inside an instance (source coordinates mapped through its copies). */
        Area mapped(Native950Instances.Instance instance);
        /** A reference tile of the area (a rectangle's south-west corner). */
        WorldTile anchor();
    }

    private Native950BossAreas() { }

    /** The inclusive rectangle x1..x2 x y1..y2 on one plane (corners may be given in any order). */
    static Area rect(int x1, int y1, int x2, int y2, int plane) {
        if (plane < 0 || plane > 3) throw new IllegalArgumentException("plane must be 0..3: " + plane);
        return new Rect(Math.min(x1, x2), Math.min(y1, y2), Math.max(x1, x2), Math.max(y1, y2), plane);
    }

    /** A tile is inside when any part contains it. */
    static Area union(Area... parts) {
        if (parts == null || parts.length == 0) throw new IllegalArgumentException("A union needs at least one part");
        for (Area a : parts) if (a == null) throw new IllegalArgumentException("A union part is null");
        return new Union(parts.clone());
    }

    /**
     * True when a {@code size} x {@code size} footprint whose south-west tile is {@code tile} is free for an NPC; loads
     * every region the footprint touches first.
     */
    static boolean floorFree(WorldTile tile, int size) {
        if (tile == null || size < 1 || size > 255) throw new IllegalArgumentException("floorFree needs a tile and a size >= 1");
        int far = size - 1;
        for (int regionX = tile.getX() >> 6; regionX <= ((tile.getX() + far) >> 6); regionX++)
            for (int regionY = tile.getY() >> 6; regionY <= ((tile.getY() + far) >> 6); regionY++)
                World.getRegion((regionX << 8) | regionY, true);
        return World.isFloorFree(tile.getPlane(), tile.getX(), tile.getY(), size);
    }

    /** Per module: enter/leave from H2, teleports and relocations. World thread only. */
    static final class Watch {
        private final Area area;
        private final BiConsumer<Player, Boolean> changed;
        private final Map<Player, Boolean> inside = Collections.synchronizedMap(new IdentityHashMap<Player, Boolean>());

        /** {@code changed(player, true)} on entering, {@code (player, false)} on leaving. */
        Watch(Area area, BiConsumer<Player, Boolean> changed) {
            if (area == null || changed == null) throw new IllegalArgumentException("A watch needs an area and a listener");
            this.area = area; this.changed = changed;
        }

        /** Call from {@code afterMovement}; compares the player's current tile with the remembered state. */
        void moved(Player p, int fromX, int fromY, int fromPlane) {
            if (p == null) return;
            boolean now = !p.hasFinished() && area.contains(p);
            Boolean before = inside.get(p);
            boolean was = before != null ? before : area.contains(new WorldTile(fromX, fromY, fromPlane));
            if (now) inside.put(p, Boolean.TRUE); else inside.remove(p);
            if (now != was) changed.accept(p, now);
        }

        boolean inside(Player p) { return p != null && inside.containsKey(p); }

        /** Forgets a player without a callback (logout, world tear-down). */
        void forget(Player p) { if (p != null) inside.remove(p); }

        Area area() { return area; }
    }

    // ------------------------------------------------------------------ implementations

    private static final class Rect implements Area {
        final int x1, y1, x2, y2, plane;
        Rect(int x1, int y1, int x2, int y2, int plane) { this.x1 = x1; this.y1 = y1; this.x2 = x2; this.y2 = y2; this.plane = plane; }
        public boolean contains(WorldTile t) {
            return t != null && t.getPlane() == plane && t.getX() >= x1 && t.getX() <= x2 && t.getY() >= y1 && t.getY() <= y2;
        }
        public Area mapped(Native950Instances.Instance instance) { return instance == null ? this : new Mapped(this, instance); }
        public WorldTile anchor() { return new WorldTile(x1, y1, plane); }
        @Override public String toString() { return "rect(" + x1 + "," + y1 + ".." + x2 + "," + y2 + "," + plane + ")"; }
    }

    private static final class Union implements Area {
        final Area[] parts;
        Union(Area[] parts) { this.parts = parts; }
        public boolean contains(WorldTile t) { for (Area a : parts) if (a.contains(t)) return true; return false; }
        public Area mapped(Native950Instances.Instance instance) { return instance == null ? this : new Mapped(this, instance); }
        public WorldTile anchor() { return parts[0].anchor(); }
        @Override public String toString() { return "union" + java.util.Arrays.toString(parts); }
    }

    /** A source-coordinate area seen through an instance: a tile is inside when its source tile is. */
    private static final class Mapped implements Area {
        final Area source;
        final Native950Instances.Instance instance;
        Mapped(Area source, Native950Instances.Instance instance) { this.source = source; this.instance = instance; }
        public boolean contains(WorldTile t) {
            WorldTile s = sourceOf(instance, t);
            return s != null && source.contains(s);
        }
        public Area mapped(Native950Instances.Instance other) {
            if (other != instance) throw new IllegalStateException("An area is already mapped into another instance");
            return this;
        }
        public WorldTile anchor() { WorldTile a = instance.tileOf(source.anchor()); return a == null ? source.anchor() : a; }
        @Override public String toString() { return source + " in instance " + instance.regionId(); }
    }

    /** The source tile an instance tile was copied from (inverse of its exact palette rotation), or null. */
    static WorldTile sourceOf(Native950Instances.Instance instance, WorldTile t) {
        if (instance == null || instance.released() || t == null || instance.region() == null) return null;
        int baseX = instance.region().getBaseChunkX(), baseY = instance.region().getBaseChunkY();
        int chunkX = t.getX() >> 3, chunkY = t.getY() >> 3;
        for (Native950Instances.Copy copy : instance.template().copies()) {
            if (t.getPlane() != copy.destinationPlane) continue;
            int dx = chunkX - (baseX + copy.destinationChunkX), dy = chunkY - (baseY + copy.destinationChunkY);
            if (dx < 0 || dy < 0 || dx >= copy.widthChunks || dy >= copy.heightChunks) continue;
            int[] sourceLocal=com.rs.game.DynamicRegion.translate(t.getX()&7,t.getY()&7,(4-copy.rotation)&3);
            return new WorldTile(((copy.sourceChunkX + dx) << 3) + sourceLocal[0], ((copy.sourceChunkY + dy) << 3) + sourceLocal[1], copy.sourcePlane);
        }
        return null;
    }
}
