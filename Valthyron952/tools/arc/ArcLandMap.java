import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import java.nio.file.Paths;

/** ASCII walkability map: <cache> x0 y0 x1 y1 step. '#' >= half the cell walkable, '+' some, '.' none. */
public final class ArcLandMap {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        int x0 = Integer.parseInt(a[1]), y0 = Integer.parseInt(a[2]), x1 = Integer.parseInt(a[3]), y1 = Integer.parseInt(a[4]), s = Integer.parseInt(a[5]);
        for (int rx = x0 >> 6; rx <= x1 >> 6; rx++) for (int ry = y0 >> 6; ry <= y1 >> 6; ry++) World.getRegion((rx << 8) | ry, true);
        for (int y = y1; y >= y0; y -= s) {
            StringBuilder line = new StringBuilder(String.format("%5d ", y));
            for (int x = x0; x <= x1; x += s) {
                int free = 0;
                for (int dx = 0; dx < s; dx++) for (int dy = 0; dy < s; dy++) if (World.isFloorFree(0, x + dx, y - dy, 1)) free++;
                line.append(free * 2 >= s * s ? '#' : free > 0 ? '+' : '.');
            }
            System.out.println(line);
        }
        StringBuilder xs = new StringBuilder("      ");
        for (int x = x0; x <= x1; x += s) xs.append(((x - x0) / s) % 10 == 0 ? '|' : ' ');
        System.out.println(xs + "  (| every " + (10 * s) + " tiles from x=" + x0 + ")");
    }
}
