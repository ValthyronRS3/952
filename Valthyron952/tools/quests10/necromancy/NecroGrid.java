import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.player.client.Native950World;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;
/** QUESTS10 necromancy: ASCII free-floor grid (x0,y0,x1,y1,plane[,size]): '.' free, '#' blocked. North at top. */
public final class NecroGrid {
    public static void main(String[] a) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(a[0]));
        Native950World.getInstance().execute(() -> { for (int i = 1; i < a.length; i++) grid(a[i]); return null; }).get(600, TimeUnit.SECONDS);
        System.exit(0);
    }
    static void grid(String box) {
        String[] c = box.split(",");
        int x0 = Integer.parseInt(c[0]), y0 = Integer.parseInt(c[1]), x1 = Integer.parseInt(c[2]), y1 = Integer.parseInt(c[3]), p = Integer.parseInt(c[4]);
        int size = c.length > 5 ? Integer.parseInt(c[5]) : 1;
        for (int x = x0; x <= x1; x++) World.getRegion(new WorldTile(x, y0, p).getRegionId(), true);
        for (int y = y0; y <= y1; y += 64) for (int x = x0; x <= x1; x += 8) World.getRegion(new WorldTile(x, y, p).getRegionId(), true);
        System.out.println("GRID " + box + " (x from " + x0 + ")");
        for (int y = y1; y >= y0; y--) {
            StringBuilder b = new StringBuilder(String.format("%5d ", y));
            for (int x = x0; x <= x1; x++) b.append(World.isFloorFree(p, x, y, size) ? '.' : '#');
            System.out.println(b);
        }
    }
}
