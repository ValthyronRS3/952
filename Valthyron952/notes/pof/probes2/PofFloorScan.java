import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.player.client.Native950World;
import java.nio.file.Paths;

/** Counts free floor tiles per 8x8 block over a rectangle (x0 y0 x1 y1 plane). */
public final class PofFloorScan {
    public static void main(String[] a) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(a[0]));
        int x0 = Integer.parseInt(a[1]), y0 = Integer.parseInt(a[2]), x1 = Integer.parseInt(a[3]), y1 = Integer.parseInt(a[4]), p = Integer.parseInt(a[5]);
        Native950World.getInstance().execute(() -> {
            for (int y = y1; y >= y0; y -= 8) {
                StringBuilder s = new StringBuilder(String.format("%5d ", y));
                for (int x = x0; x <= x1; x += 8) {
                    World.getRegion(new WorldTile(x, y, p).getRegionId(), true);
                    int free = 0; for (int dx = 0; dx < 8; dx++) for (int dy = 0; dy < 8; dy++) if (World.isFloorFree(p, x + dx, y - dy)) free++;
                    s.append(free == 0 ? '#' : free < 32 ? '+' : '.');
                }
                System.out.println(s);
            }
            return null;
        }).get();
        System.exit(0);
    }
}
