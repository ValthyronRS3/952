package com.rs.game.player.client;

import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.FixedTileStrategy;
import com.rs.game.route.strategy.ObjectStrategy;

/**
 * The mystical trees between the farms ([[Mystical tree]]): Manor Farm (114617, top floor of the manor) -> the Anachronia
 * Dinosaur Farm; the ranch's tree (114328, beside Ben) -> Manor Farm, or "Teleport to Bill" -> mainland Anachronia; the
 * mainland tree (114327, beside Bill) -> the ranch ("Teleport" and "Teleport to Ben").
 *
 * <p>The wiki's gate ("You need to visit Anachronia before you are able to utilise this mystical tree") is coded in
 * {@link #visitedAnachronia} but switched off: native Anachronia visits are not tracked yet (standing rule: gated content stays
 * ungated until its prerequisite exists natively).
 */
public final class Native950PofTravel {
    private Native950PofTravel() { }

    public static final int MANOR_TREE = 114617, RANCH_TREE = 114328, MAINLAND_TREE = 114327;
    /** Tree tiles from the 950 map (map950 region scans, 28 Sep): the landing is the nearest free tile. */
    static final WorldTile MANOR = new WorldTile(2653, 3364, 1), RANCH = new WorldTile(5243, 2332, 0), MAINLAND = new WorldTile(5295, 2303, 0);
    /** Switch for the wiki's "visit Anachronia first" gate (off until Anachronia visits are recorded natively). */
    static boolean anachroniaGate = false;

    static boolean visitedAnachronia(Player p) { return !anachroniaGate; }

    public static boolean accepts(WorldObject o, int option) {
        if (o == null) return false;
        switch (o.getId()) {
            case MANOR_TREE: return option == 1;
            case RANCH_TREE: case MAINLAND_TREE: return option == 1 || option == 2;
            default: return false;
        }
    }

    public static void use(Player p, WorldObject o, int option) {
        if (!visitedAnachronia(p)) { p.sendMessage("The tree doesn't respond to your touch. You need to visit Anachronia before you are able to utilise this mystical tree."); return; }
        switch (o.getId()) {
            case MANOR_TREE: go(p, RANCH, "the Anachronia Dinosaur Farm"); break;
            case RANCH_TREE: if (option == 2) go(p, MAINLAND, "Anachronia"); else go(p, MANOR, "Manor Farm"); break;
            case MAINLAND_TREE: go(p, RANCH, "the Anachronia Dinosaur Farm"); break;
            default:
        }
    }

    /**
     * The tile to stand on to use a tree whose neighbouring tiles the 950 clip map blocks (the ranch tree sits on a rocky
     * shore: every tile beside its 2x2 footprint is blocked; the mainland tree's nearest free tile is 7 away). Null when the ordinary object route already reaches it.
     */
    public static WorldTile approach(Player p, WorldObject o, int option) {
        if (p == null || !accepts(o, option)) return null;
        int steps = RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, p.getX(), p.getY(), p.getPlane(), p.getSize(), new ObjectStrategy(o), false);
        if (steps >= 0 && !RouteFinder.lastIsAlternative()) return null;
        WorldTile best = null; int bestDistance = Integer.MAX_VALUE;
        for (int dx = -8; dx <= 9; dx++) for (int dy = -8; dy <= 9; dy++) {
            int x = o.getX() + dx, y = o.getY() + dy;
            if (!World.isFloorFree(o.getPlane(), x, y)) continue;
            int d = Math.max(Math.abs(dx), Math.abs(dy));
            if (d >= bestDistance) continue;
            int route = RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, p.getX(), p.getY(), p.getPlane(), p.getSize(), new FixedTileStrategy(x, y), false);
            if (route < 0 || RouteFinder.lastIsAlternative()) continue;
            best = new WorldTile(x, y, o.getPlane()); bestDistance = d;
        }
        return best;
    }

    static void go(Player p, WorldTile tree, String name) {
        Native950ArchaeologyTravel.teleport(p, tree, name);
    }
}
