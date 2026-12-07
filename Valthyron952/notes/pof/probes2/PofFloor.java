import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.player.client.Native950World;
import java.nio.file.Paths;

/** Prints a floor-free map (#=blocked, .=free, O=centre) around x y plane, radius r. */
public final class PofFloor {
    public static void main(String[] a) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false"); System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(a[0]));
        int x = Integer.parseInt(a[1]), y = Integer.parseInt(a[2]), p = Integer.parseInt(a[3]), r = Integer.parseInt(a[4]);
        Native950World.getInstance().execute(() -> {
            World.getRegion(new WorldTile(x, y, p).getRegionId(), true);
            for (int dy = r; dy >= -r; dy--) {
                StringBuilder s = new StringBuilder(String.format("%5d ", y + dy));
                for (int dx = -r; dx <= r; dx++) s.append(dx == 0 && dy == 0 ? 'O' : World.isFloorFree(p, x + dx, y + dy) ? '.' : '#');
                System.out.println(s);
            }
            return null;
        }).get();
        System.exit(0);
    }
}
