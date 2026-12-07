import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.FixedTileStrategy;

import java.nio.file.Paths;

/**
 * Dragon Slayer survey: which tiles of a box are reachable on foot (no alternative route) from a start tile, drawn as a map
 * (R reachable, . free but not reachable, # blocked). Args: cache x0 y0 x1 y1 plane startX startY
 */
public final class DsReachProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int x0 = Integer.parseInt(args[1]), y0 = Integer.parseInt(args[2]), x1 = Integer.parseInt(args[3]), y1 = Integer.parseInt(args[4]), plane = Integer.parseInt(args[5]);
        int sx = Integer.parseInt(args[6]), sy = Integer.parseInt(args[7]);
        for (int rx = x0 >> 6; rx <= x1 >> 6; rx++) for (int ry = y0 >> 6; ry <= y1 >> 6; ry++) World.getRegion((rx << 8) | ry, true);
        StringBuilder head = new StringBuilder("      "); for (int x = x0; x <= x1; x++) head.append(x % 10); System.out.println(head);
        for (int y = y1; y >= y0; y--) {
            StringBuilder row = new StringBuilder(y + "  ");
            for (int x = x0; x <= x1; x++) {
                if (x == sx && y == sy) { row.append('S'); continue; }
                if (!World.isFloorFree(plane, x, y, 1)) { row.append('#'); continue; }
                int steps = RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, sx, sy, plane, 1, new FixedTileStrategy(x, y), false);
                row.append(steps > 0 && !RouteFinder.lastIsAlternative() ? 'R' : '.');
            }
            System.out.println(row);
        }
        System.exit(0);
    }
}
