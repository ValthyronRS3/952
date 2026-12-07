import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.FixedTileStrategy;
import java.nio.file.Paths;

/** Death Plateau: clip mask and floor presence per tile in a box; and walk-route length between two tiles. args: cache mask x0 y0 x1 y1 plane | cache route x y plane tx ty */
public final class DpClipProbe {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        if (a[1].equals("mask")) {
            int x0 = Integer.parseInt(a[2]), y0 = Integer.parseInt(a[3]), x1 = Integer.parseInt(a[4]), y1 = Integer.parseInt(a[5]), p = Integer.parseInt(a[6]);
            World.getRegion(new WorldTile(x0, y0, p).getRegionId(), true); World.getRegion(new WorldTile(x1, y1, p).getRegionId(), true);
            for (int y = y1; y >= y0; y--) { StringBuilder r = new StringBuilder(y + ": ");
                for (int x = x0; x <= x1; x++) { int m = World.getMask(p, x, y); r.append(String.format("%s%08x ", DpTerrainProbe.floor(x, y, p) ? "F" : "-", m)); }
                System.out.println(r); }
        } else {
            int x = Integer.parseInt(a[2]), y = Integer.parseInt(a[3]), p = Integer.parseInt(a[4]), tx = Integer.parseInt(a[5]), ty = Integer.parseInt(a[6]);
            World.getRegion(new WorldTile(x, y, p).getRegionId(), true); World.getRegion(new WorldTile(tx, ty, p).getRegionId(), true);
            int steps = RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, x, y, p, 1, new FixedTileStrategy(tx, ty), true);
            System.out.println("route " + x + "," + y + " -> " + tx + "," + ty + " plane " + p + ": steps=" + steps + " alternative=" + RouteFinder.lastIsAlternative());
            int[] bx = RouteFinder.getLastPathBufferX(), by = RouteFinder.getLastPathBufferY();
            StringBuilder s = new StringBuilder(); for (int i = steps - 1; i >= 0 && i >= steps - 40; i--) s.append(bx[i]).append(',').append(by[i]).append(' ');
            System.out.println("  path " + s);
        }
        System.exit(0);
    }
}
