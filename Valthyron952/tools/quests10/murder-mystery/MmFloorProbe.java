import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import java.nio.file.Paths;

/** Murder Mystery survey: free-floor map of a box ('.' free, '#' blocked), north row first. Args: x0 y0 x1 y1 plane. */
public final class MmFloorProbe {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        int x0 = Integer.parseInt(a[1]), y0 = Integer.parseInt(a[2]), x1 = Integer.parseInt(a[3]), y1 = Integer.parseInt(a[4]), plane = Integer.parseInt(a[5]);
        for (int x = x0; x <= x1 + 64; x += 64) for (int y = y0; y <= y1 + 64; y += 64) World.getRegion(new WorldTile(Math.min(x, x1), Math.min(y, y1), 0).getRegionId(), true);
        StringBuilder head = new StringBuilder("      "); for (int x = x0; x <= x1; x++) head.append(x % 10); System.out.println(head);
        for (int y = y1; y >= y0; y--) {
            StringBuilder b = new StringBuilder(y + "  ");
            for (int x = x0; x <= x1; x++) b.append(World.isFloorFree(plane, x, y, 1) ? '.' : '#');
            System.out.println(b);
        }
        System.exit(0);
    }
}
