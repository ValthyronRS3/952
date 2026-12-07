import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.utils.Utils;
import java.nio.file.Paths;
import java.util.*;

/** Object census of map squares rx0..rx1 x ry0..ry1. Usage: <cache> rx0 rx1 ry0 ry1 */
public final class ArcRegionDump {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        int rx0 = Integer.parseInt(a[1]), rx1 = Integer.parseInt(a[2]), ry0 = Integer.parseInt(a[3]), ry1 = Integer.parseInt(a[4]);
        for (int rx = rx0; rx <= rx1; rx++) for (int ry = ry0; ry <= ry1; ry++) {
            int archive = Utils.getMapArchiveId(rx, ry);
            boolean exists = archive >= 0 && Cache.STORE.getIndexes()[5].fileExists(archive, 0);
            if (!exists) continue;
            Map<String, Integer> census = new TreeMap<>();
            try {
                Region r = World.getRegion((rx << 8) | ry, true);
                for (WorldObject o : r.getObjects().values()) {
                    ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(o.getId());
                    census.merge(o.getId() + " " + d.name, 1, Integer::sum);
                }
            } catch (Throwable t) { System.out.println(rx + "," + ry + " " + t); }
            System.out.println("square " + rx + "," + ry + " objects=" + census.size() + " " + (census.size() > 40 ? new ArrayList<>(census.entrySet()).subList(0, 40) : census));
        }
    }
}
