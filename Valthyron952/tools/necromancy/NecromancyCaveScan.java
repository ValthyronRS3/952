import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.client.Native950World;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * Read-only whole-map scan for the City of Um troll cave openings (objects 126997/126998/126999)
 * and for the interior scenery around them, so troll spawns can be placed on real ground.
 */
public final class NecromancyCaveScan {
    public static void main(String[] a) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(a[0]));
        Native950World.getInstance().execute(() -> { run(); return null; }).get(1800, TimeUnit.SECONDS);
        System.exit(0);
    }
    static void run() {
        int found = 0, scanned = 0;
        for (int regionX = 0; regionX < 256; regionX++)
            for (int regionY = 0; regionY < 256; regionY++) {
                int regionId = (regionX << 8) | regionY;
                Collection<WorldObject> objects;
                try { objects = World.getRegion(regionId, true).getObjects().values(); }
                catch (RuntimeException absent) { continue; }
                if (objects.isEmpty()) continue;
                scanned++;
                for (WorldObject o : objects) {
                    int id = o.getId();
                    if (id < 126990 || id > 127010) continue;
                    System.out.println("HIT region=" + regionId + " (" + regionX + "," + regionY + ") obj=" + id
                            + " '" + o.getDefinitions().name + "' ops="
                            + Arrays.toString(o.getDefinitions().options) + " at "
                            + o.getX() + "," + o.getY() + "," + o.getPlane());
                    found++;
                }
                World.getRegions().remove(regionId);
            }
        System.out.println("SCANNED regions=" + scanned + " hits=" + found);
    }
}
