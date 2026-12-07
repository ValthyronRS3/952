import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.FixedTileStrategy;
import java.nio.file.Paths;

/** Elemental Workshop I: walk routes between quest spots (free floor + route steps, alternative flag). */
public final class EwRouteProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int i = 1; i < args.length; i++) {
            String[] c = args[i].split(",");
            int x0 = Integer.parseInt(c[0]), y0 = Integer.parseInt(c[1]), x1 = Integer.parseInt(c[2]), y1 = Integer.parseInt(c[3]), pl = Integer.parseInt(c[4]);
            World.getRegion(new WorldTile(x0, y0, pl).getRegionId(), true); World.getRegion(new WorldTile(x1, y1, pl).getRegionId(), true);
            boolean f0 = World.isFloorFree(pl, x0, y0, 1), f1 = World.isFloorFree(pl, x1, y1, 1);
            int steps = RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, x0, y0, pl, 1, new FixedTileStrategy(x1, y1), false);
            System.out.println(args[i] + " free=" + f0 + "/" + f1 + " steps=" + steps + " alt=" + RouteFinder.lastIsAlternative());
        }
        System.exit(0);
    }
}
