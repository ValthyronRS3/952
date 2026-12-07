import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.ObjectStrategy;
import java.nio.file.Paths;

/** Jungle Potion: which fungus covered Cavern walls (32106) can be searched, and from which tiles. */
public final class JunglePotionWallProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        World.getRegion(new WorldTile(2850, 9500, 0).getRegionId(), true);
        int[][] walls = {{2831,9490},{2840,9496},{2843,9480},{2847,9510},{2849,9492},{2850,9475},{2852,9498},{2853,9513},{2854,9487},{2857,9484},
                {2857,9494},{2859,9505},{2860,9492},{2861,9512},{2862,9520},{2865,9522},{2869,9491},{2869,9501},{2869,9504},{2870,9527},{2873,9494}};
        for (int[] w : walls) {
            WorldObject o = null;
            for (int slot = 0; slot <= 3; slot++) { WorldObject c = World.getObjectWithSlot(new WorldTile(w[0], w[1], 0), slot); if (c != null && c.getId() == 32106) o = c; }
            StringBuilder s = new StringBuilder(w[0] + "," + w[1] + (o == null ? " MISSING" : " rot " + o.getRotation()) + ":");
            if (o != null) for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) {
                int x = w[0] + dx, y = w[1] + dy;
                if (!World.isFloorFree(0, x, y, 1) && !(dx == 0 && dy == 0)) continue;
                int steps = RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, x, y, 0, 1, new ObjectStrategy(o), false);
                if (steps == 0 && !RouteFinder.lastIsAlternative()) s.append(" ").append(x).append(",").append(y);
            }
            System.out.println(s);
        }
        System.exit(0);
    }
}
