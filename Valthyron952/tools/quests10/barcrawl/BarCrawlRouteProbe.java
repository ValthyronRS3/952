import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.FixedTileStrategy;
import java.nio.file.Paths;

/** Bar Crawl probe: can a walker reach a target tile from several starts without opening anything? args: cache tx,ty,plane sx,sy ... */
public final class BarCrawlRouteProbe {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        String[] t = a[1].split(",");
        int tx = Integer.parseInt(t[0]), ty = Integer.parseInt(t[1]), plane = Integer.parseInt(t[2]);
        for (int dx = -2; dx <= 2; dx++) for (int dy = -2; dy <= 2; dy++) World.getRegion(new WorldTile(tx + dx * 64, ty + dy * 64, 0).getRegionId(), true);
        for (int i = 2; i < a.length; i++) {
            String[] s = a[i].split(",");
            int sx = Integer.parseInt(s[0]), sy = Integer.parseInt(s[1]);
            int n = RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, sx, sy, plane, 1, new FixedTileStrategy(tx, ty), false);
            System.out.println("from " + sx + "," + sy + " -> " + tx + "," + ty + ": steps=" + n + " alternative=" + RouteFinder.lastIsAlternative()
                    + " floorFree(start)=" + World.isFloorFree(plane, sx, sy, 1));
        }
    }
}
