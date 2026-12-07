package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.route.Flags;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.RouteStrategy;
import com.rs.game.route.strategy.EntityStrategy;

/**
 * Round 7 stream {@code reach}: where a player may stand to use an NPC's non-combat options.
 *
 * <p>The 910 {@link EntityStrategy} only accepts a tile that touches the NPC's footprint along an
 * edge with no wall between. Every banker, Grand Exchange clerk and most shopkeepers stand BEHIND a
 * bank booth, the Exchange desk or a shop counter, so no public tile touches them: the native router
 * walked the player to the "alternative" tile in front of the counter and then refused the click
 * ("You cannot reach that NPC", live session 22 Sep, Grand Exchange clerk index 727). RuneScape lets a
 * player be served ACROSS the counter.</p>
 *
 * <p>The rule implemented here is the one the map itself encodes. A counter is a tile that blocks
 * walking through a solid object ({@link Flags#OBJ}) or a blocking floor decoration
 * ({@link Flags#FLOORDECO_BLOCKSWALK}) but does NOT block projectiles ({@link Flags#OBJ_BLOCKSFLY}
 * clear) and is not impassable floor ({@link Flags#FLOOR_BLOCKSWALK}, water or void). The 950 bank
 * booth 782 is decoded with {@code projectileClip=false} (LocType opcode 17/18 path) and its clip is
 * {@code OBJ} without {@code OBJ_BLOCKSFLY}; the Grand Exchange desk is a ring of
 * {@code FLOORDECO_BLOCKSWALK} tiles. A player may use an NPC when the player's footprint and the
 * NPC's footprint are separated by exactly one such tile in a straight (cardinal) line and no wall
 * lies on any edge of that line - the same line of sight a projectile would take, at the shortest
 * range a counter allows. Diagonals are never accepted, exactly as {@link EntityStrategy} refuses
 * them.</p>
 *
 * <p>The legacy 910 engine answered the same question with per-NPC distance hacks
 * ({@code NPCHandler}: {@code name.contains("banker") && player.withinDistance(npc, 2)}); this class
 * replaces that with the collision the 950 cache actually ships, for every NPC.</p>
 *
 * <p>Combat does NOT use this class: an attack still needs melee contact or its own range rules.</p>
 */
public final class Native950NpcReach {
    private Native950NpcReach() { }

    private static final int WALK_WALL_NORTH = Flags.WALLOBJ_NORTH | Flags.WALLOBJ_NORTH_BLOCKSWALK_ALTERNATIVE;
    private static final int WALK_WALL_EAST = Flags.WALLOBJ_EAST | Flags.WALLOBJ_EAST_BLOCKSWALK_ALTERNATIVE;
    private static final int WALK_WALL_SOUTH = Flags.WALLOBJ_SOUTH | Flags.WALLOBJ_SOUTH_BLOCKSWALK_ALTERNATIVE;
    private static final int WALK_WALL_WEST = Flags.WALLOBJ_WEST | Flags.WALLOBJ_WEST_BLOCKSWALK_ALTERNATIVE;

    /** The route strategy for a non-combat NPC option: touching the NPC, or across one counter tile. */
    public static RouteStrategy strategy(NPC npc) { return new CounterStrategy(npc); }

    /**
     * True when the player may use {@code npc}'s non-combat options from where they stand now: same
     * plane, and the counter-aware route is a real (not alternative) route of zero steps.
     */
    public static boolean canInteract(Player player, NPC npc) {
        if (player == null || npc == null || player.getPlane() != npc.getPlane()) return false;
        return RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, player.getX(), player.getY(), player.getPlane(),
                player.getSize(), strategy(npc), false) == 0 && !RouteFinder.lastIsAlternative();
    }

    /** True when the player stands across a counter from the NPC (the case EntityStrategy refuses). */
    public static boolean acrossCounter(Player player, NPC npc) {
        if (player == null || npc == null || player.getPlane() != npc.getPlane()) return false;
        return acrossCounter(player.getPlane(), player.getX(), player.getY(), player.getSize(),
                npc.getX(), npc.getY(), npc.getSize());
    }

    /** World-coordinate form of the counter rule (the census and the tests use it). */
    public static boolean acrossCounter(int plane, int px, int py, int playerSize, int nx, int ny, int npcSize) {
        return across(new WorldMasks(plane), px, py, playerSize, nx, ny, npcSize);
    }

    /** Touching the NPC along an edge with no wall, from world masks (the EntityStrategy rule). */
    public static boolean adjacent(int plane, int px, int py, int playerSize, int nx, int ny, int npcSize) {
        int baseX = Math.min(px, nx) - 2, baseY = Math.min(py, ny) - 2;
        int span = Math.max(px + playerSize, nx + npcSize) - Math.min(px, nx) + 4;
        span = Math.max(span, Math.max(py + playerSize, ny + npcSize) - Math.min(py, ny) + 4);
        if (span > 64) return false;
        int[][] clip = new int[span][span];
        for (int x = 0; x < span; x++) for (int y = 0; y < span; y++) clip[x][y] = World.getMask(plane, baseX + x, baseY + y);
        return new EntityShape(nx, ny, npcSize).canExit(px, py, playerSize, clip, baseX, baseY);
    }

    // ------------------------------------------------------------------ rule

    /** Mask lookup: the route finder's graph-local clip array, or the live world. */
    private interface Masks { int at(int x, int y); }

    private static final class WorldMasks implements Masks {
        private final int plane;
        WorldMasks(int plane) { this.plane = plane; }
        public int at(int x, int y) { return World.getMask(plane, x, y); }
    }

    private static final class GraphMasks implements Masks {
        private final int[][] clip; private final int baseX, baseY;
        GraphMasks(int[][] clip, int baseX, int baseY) { this.clip = clip; this.baseX = baseX; this.baseY = baseY; }
        public int at(int x, int y) {
            int gx = x - baseX, gy = y - baseY;
            if (gx < 0 || gy < 0 || gx >= clip.length || gy >= clip[gx].length) return -1;
            return clip[gx][gy];
        }
    }

    /** A tile a player may be served across: blocks walking, lets projectiles through, is real floor. */
    static boolean counter(int mask) {
        return mask != -1 && (mask & (Flags.OBJ | Flags.FLOORDECO_BLOCKSWALK)) != 0
                && (mask & (Flags.OBJ_BLOCKSFLY | Flags.FLOOR_BLOCKSWALK)) == 0;
    }

    private static boolean clear(int mask, int walls) { return mask != -1 && (mask & walls) == 0; }

    private static boolean across(Masks m, int px, int py, int ps, int nx, int ny, int ns) {
        // Player west of the NPC, one counter column between.
        if (px + ps + 1 == nx) {
            int c = px + ps;
            for (int y = Math.max(py, ny); y < Math.min(py + ps, ny + ns); y++)
                if (counter(m.at(c, y)) && clear(m.at(c - 1, y), WALK_WALL_EAST)
                        && clear(m.at(c, y), WALK_WALL_EAST | WALK_WALL_WEST) && clear(m.at(nx, y), WALK_WALL_WEST)) return true;
        }
        // Player east of the NPC.
        if (nx + ns + 1 == px) {
            int c = nx + ns;
            for (int y = Math.max(py, ny); y < Math.min(py + ps, ny + ns); y++)
                if (counter(m.at(c, y)) && clear(m.at(px, y), WALK_WALL_WEST)
                        && clear(m.at(c, y), WALK_WALL_EAST | WALK_WALL_WEST) && clear(m.at(c - 1, y), WALK_WALL_EAST)) return true;
        }
        // Player south of the NPC.
        if (py + ps + 1 == ny) {
            int c = py + ps;
            for (int x = Math.max(px, nx); x < Math.min(px + ps, nx + ns); x++)
                if (counter(m.at(x, c)) && clear(m.at(x, c - 1), WALK_WALL_NORTH)
                        && clear(m.at(x, c), WALK_WALL_NORTH | WALK_WALL_SOUTH) && clear(m.at(x, ny), WALK_WALL_SOUTH)) return true;
        }
        // Player north of the NPC.
        if (ny + ns + 1 == py) {
            int c = ny + ns;
            for (int x = Math.max(px, nx); x < Math.min(px + ps, nx + ns); x++)
                if (counter(m.at(x, c)) && clear(m.at(x, py), WALK_WALL_SOUTH)
                        && clear(m.at(x, c), WALK_WALL_NORTH | WALK_WALL_SOUTH) && clear(m.at(x, c - 1), WALK_WALL_NORTH)) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ strategies

    /** EntityStrategy's exact rule (accessBlockFlag 0) for a fixed footprint, so no entity is needed. */
    private static final class EntityShape extends RouteStrategy {
        final int x, y, size;
        EntityShape(int x, int y, int size) { this.x = x; this.y = y; this.size = size; }
        @Override public boolean canExit(int currentX, int currentY, int sizeXY, int[][] clip, int clipBaseX, int clipBaseY) {
            return RouteStrategy.checkFilledRectangularInteract(clip, currentX - clipBaseX, currentY - clipBaseY, sizeXY,
                    sizeXY, x - clipBaseX, y - clipBaseY, size, size, 0);
        }
        @Override public int getApproxDestinationX() { return x; }
        @Override public int getApproxDestinationY() { return y; }
        @Override public int getApproxDestinationSizeX() { return size; }
        @Override public int getApproxDestinationSizeY() { return size; }
        @Override public boolean equals(Object other) {
            return other instanceof EntityShape && ((EntityShape) other).x == x && ((EntityShape) other).y == y
                    && ((EntityShape) other).size == size;
        }
        @Override public int hashCode() { return (x * 31 + y) * 31 + size; }
    }

    /** Touching the NPC (EntityStrategy's exact rule) or across one counter tile from it. */
    static final class CounterStrategy extends RouteStrategy {
        private final int x, y, size;
        private final EntityShape touching;
        CounterStrategy(NPC npc) { this(npc.getX(), npc.getY(), npc.getSize()); }
        /** A footprint without an entity (unit tests); the same rule. */
        CounterStrategy(int x, int y, int size) {
            this.x = x; this.y = y; this.size = size;
            touching = new EntityShape(x, y, size);
        }
        @Override public boolean canExit(int currentX, int currentY, int sizeXY, int[][] clip, int clipBaseX, int clipBaseY) {
            return touching.canExit(currentX, currentY, sizeXY, clip, clipBaseX, clipBaseY)
                    || across(new GraphMasks(clip, clipBaseX, clipBaseY), currentX, currentY, sizeXY, x, y, size);
        }
        @Override public int getApproxDestinationX() { return x; }
        @Override public int getApproxDestinationY() { return y; }
        @Override public int getApproxDestinationSizeX() { return size; }
        @Override public int getApproxDestinationSizeY() { return size; }
        @Override public boolean equals(Object other) {
            return other instanceof CounterStrategy && ((CounterStrategy) other).x == x && ((CounterStrategy) other).y == y
                    && ((CounterStrategy) other).size == size;
        }
        @Override public int hashCode() { return (x * 31 + y) * 31 + size + 7; }
    }
}
