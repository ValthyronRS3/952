package com.rs.game.player.client;

import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.FixedTileStrategy;

import java.util.function.Predicate;

/**
 * Quest-locked doors and gates (ROUTERS 5, 23, P1-12). The generic door handler swings a wall door open for
 * EVERYONE for 60 s and checks nothing, so a door a quest must gate is claimed by the quest module and passed
 * with this helper instead: only the entitled player is moved through, from the side they stand on to the
 * other (Ernest the Chicken's puzzle doors), and nothing changes in the shared world.
 *
 * <pre>
 * public boolean acceptsObject(Player p, WorldObject o, int option) { return isMyDoor(o) &amp;&amp; option == 1; }
 * public WorldTile approach(Player p, WorldObject o, int option) { return Native950QuestDoors.approach(p, IN, OUT); }
 * public void useObject(Player p, WorldObject o, int option) {
 *     Native950QuestDoors.pass(p, o, IN, OUT, pl -&gt; at(pl, STARTED), "The door is locked.");
 * }
 * </pre>
 */
final class Native950QuestDoors {
    private Native950QuestDoors() { }

    /** The side tile to walk to: the one the player stands on, else the nearest one with a direct route. */
    static WorldTile approach(Player p, WorldTile sideA, WorldTile sideB) {
        WorldTile best = null; int bestSteps = Integer.MAX_VALUE;
        for (WorldTile side : new WorldTile[]{sideA, sideB}) {
            if (p.matches(side)) return side;
            if (side.getPlane() != p.getPlane()) continue;
            int steps = RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, p.getX(), p.getY(), p.getPlane(), p.getSize(), new FixedTileStrategy(side.getX(), side.getY()), false);
            if (steps >= 0 && !RouteFinder.lastIsAlternative() && steps < bestSteps) { best = side; bestSteps = steps; }
        }
        return best;
    }

    /** The side opposite the one the player stands on, or null when they stand on neither. */
    static WorldTile other(Player p, WorldTile sideA, WorldTile sideB) { return p.matches(sideA) ? sideB : p.matches(sideB) ? sideA : null; }

    /**
     * Moves the entitled player through; everyone else gets {@code refusal}. True when the player was moved.
     * The door object itself is never changed (no shared swing).
     */
    static boolean pass(Player p, WorldObject door, WorldTile sideA, WorldTile sideB, Predicate<Player> entitled, String refusal) {
        if (!Native950QuestReach.ready(p) || door == null || !Native950QuestReach.current(door)) return false;
        WorldTile to = other(p, sideA, sideB);
        if (to == null) return false;
        if (entitled != null && !entitled.test(p)) { if (refusal != null) p.sendMessage(refusal); return false; }
        p.useStairs(-1, new WorldTile(to), 0, 1);
        return true;
    }
}
