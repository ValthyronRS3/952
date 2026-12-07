import com.rs.cache.Cache;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.utils.Utils;
import java.nio.file.Paths;
import java.util.*;

/** Finds every placement of the given object ids anywhere on the 950 map. Usage: <cache> id... */
public final class ArcMapScan {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Set<Integer> want = new HashSet<>();
        for (int i = 1; i < args.length; i++) want.add(Integer.parseInt(args[i]));
        int scanned = 0, found = 0;
        for (int rx = 0; rx < 128; rx++) for (int ry = 0; ry < 256; ry++) {
            int archive = Utils.getMapArchiveId(rx, ry);
            if (archive < 0 || !Cache.STORE.getIndexes()[5].fileExists(archive, 0)) continue;
            scanned++;
            try {
                Region r = World.getRegion((rx << 8) | ry, true);
                for (WorldObject o : r.getObjects().values())
                    if (want.contains(o.getId())) { found++; if (found < 400) System.out.println(o.getId() + " at " + o.getX() + "," + o.getY() + "," + o.getPlane() + " region " + rx + "," + ry); }
                World.getRegions().remove((rx << 8) | ry);
            } catch (Throwable t) { }
        }
        System.out.println("scanned=" + scanned + " found=" + found);
    }
}
