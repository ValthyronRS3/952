import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.FixedTileStrategy;
import java.nio.file.Paths;

/**
 * Prints the walkable floor of a rectangle of the 950 map, with the objects standing in it, so a
 * hand-written approach or arrival tile can be read off the map instead of guessed. Also reports
 * whether a route exists between two named tiles, which is what tells a two-ended crossing apart
 * from a pair of tiles that are simply connected by ordinary floor.
 *
 * <p>Usage: {@code NavigationTileMap <cache> <x0> <y0> <x1> <y1> <plane> [routeFromX,routeFromY,routeToX,routeToY]}</p>
 */
public class NavigationTileMap {

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int x0 = Integer.parseInt(args[1]), y0 = Integer.parseInt(args[2]);
        int x1 = Integer.parseInt(args[3]), y1 = Integer.parseInt(args[4]);
        int plane = Integer.parseInt(args[5]);
        StringBuilder header = new StringBuilder("      ");
        for (int x = x0; x <= x1; x++) header.append(x % 10);
        System.out.println(header);
        for (int y = y1; y >= y0; y--) {
            StringBuilder line = new StringBuilder(String.format("%5d ", y));
            for (int x = x0; x <= x1; x++) line.append(free(plane, x, y) ? '.' : '#');
            System.out.println(line);
        }
        System.out.println("objects in the box:");
        for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) {
            Region region = World.getRegion(new WorldTile(x, y, plane).getRegionId(), true);
            for (int slot = 0; slot < 4; slot++) {
                WorldObject o = region.getObjectWithSlot(plane, x & 63, y & 63, slot);
                if (o == null) continue;
                ObjectDefinitions d;
                try { d = o.getDefinitions(); } catch (Throwable unreadable) { continue; }
                if (d == null || d.name == null || "null".equals(d.name)) continue;
                StringBuilder options = new StringBuilder();
                if (d.options != null) for (String option : d.options) if (option != null && !option.isEmpty()) options.append(option).append('|');
                System.out.println("   " + o.getId() + " " + d.name + " [" + options + "] @" + x + "," + y + "," + plane
                        + " type=" + o.getType() + " rot=" + o.getRotation() + " size=" + d.sizeX + "x" + d.sizeY);
            }
        }
        if (args.length > 6) {
            String[] r = args[6].split(",");
            int fx = Integer.parseInt(r[0]), fy = Integer.parseInt(r[1]), tx = Integer.parseInt(r[2]), ty = Integer.parseInt(r[3]);
            int steps = RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, fx, fy, plane, 1, new FixedTileStrategy(tx, ty), true);
            System.out.println("route " + fx + "," + fy + " -> " + tx + "," + ty + ": steps=" + steps
                    + " alternative=" + RouteFinder.lastIsAlternative());
        }
    }

    static boolean free(int plane, int x, int y) {
        World.getRegion(new WorldTile(x, y, plane).getRegionId(), true);
        return World.isFloorFree(plane, x, y, 1);
    }
}
