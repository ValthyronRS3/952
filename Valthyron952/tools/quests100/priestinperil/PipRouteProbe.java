import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.ObjectStrategy;
import com.rs.game.route.strategy.FixedTileStrategy;
import java.nio.file.Paths;

/** Priest in Peril survey: route lengths from a tile to objects (id@x,y) and tiles (x,y) on one plane. Args: cache sx sy plane targets... */
public final class PipRouteProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int sx = Integer.parseInt(args[1]), sy = Integer.parseInt(args[2]), plane = Integer.parseInt(args[3]);
        World.getRegion(new WorldTile(sx, sy, plane).getRegionId(), true);
        for (int i = 4; i < args.length; i++) {
            String t = args[i];
            int steps; boolean alt;
            if (t.contains("@")) {
                int id = Integer.parseInt(t.substring(0, t.indexOf('@'))); String[] xy = t.substring(t.indexOf('@') + 1).split(",");
                WorldObject o = null; WorldTile at = new WorldTile(Integer.parseInt(xy[0]), Integer.parseInt(xy[1]), plane);
                for (int slot = 0; slot <= 3; slot++) { WorldObject c = World.getObjectWithSlot(at, slot); if (c != null && c.getId() == id) o = c; }
                if (o == null) { System.out.println(t + " not found"); continue; }
                steps = RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, sx, sy, plane, 1, new ObjectStrategy(o), true); alt = RouteFinder.lastIsAlternative();
            } else {
                String[] xy = t.split(",");
                steps = RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, sx, sy, plane, 1, new FixedTileStrategy(Integer.parseInt(xy[0]), Integer.parseInt(xy[1])), true); alt = RouteFinder.lastIsAlternative();
            }
            System.out.println(t + " from " + sx + "," + sy + "," + plane + ": steps=" + steps + " alternative=" + alt + (steps > 0 ? " ends " + RouteFinder.getLastPathBufferX()[0] + "," + RouteFinder.getLastPathBufferY()[0] : ""));
        }
        System.exit(0);
    }
}
