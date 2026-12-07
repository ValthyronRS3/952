import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.FixedTileStrategy;
import java.nio.file.Paths;

/** Imp Catcher round-1 fix: walking routes on the tower floors from the beam's arrival tile (read-only). */
public final class ImpCatcherBeamRouteProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int[][] q = {{3102, 3155, 1, 3110, 3148}, {3102, 3155, 1, 3109, 3149}, {3102, 3155, 1, 3110, 3149}, {3102, 3155, 1, 3110, 3154},
                {3102, 3155, 0, 3106, 3163}, {3106, 3163, 0, 3102, 3155}, {3102, 3155, 0, 3109, 3166}, {3102, 3155, 3, 3104, 3156}};
        for (int[] r : q) {
            World.getRegion(new WorldTile(r[0], r[1], r[2]).getRegionId(), true);
            int steps = RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, r[0], r[1], r[2], 1, new FixedTileStrategy(r[3], r[4]), false);
            StringBuilder path = new StringBuilder();
            if (steps > 0) { int[] xs = RouteFinder.getLastPathBufferX(), ys = RouteFinder.getLastPathBufferY(); for (int s = steps - 1; s >= 0; s--) path.append(xs[s]).append(',').append(ys[s]).append(' '); }
            System.out.println("ROUTE " + r[0] + "," + r[1] + "," + r[2] + " -> " + r[3] + "," + r[4] + " steps=" + steps + " alt=" + RouteFinder.lastIsAlternative()
                    + " free=" + World.isFloorFree(r[2], r[3], r[4], 1) + " path=" + path);
        }
    }
}
