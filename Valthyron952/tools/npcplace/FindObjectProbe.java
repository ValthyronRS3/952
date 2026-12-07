import com.rs.cache.Cache;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.utils.Utils;

import java.nio.file.Paths;

/** Locate a unique object id in the 950 cache to recover an area's real game coordinates. */
public final class FindObjectProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int objectId = Integer.parseInt(args[1]);
        int rx0 = Integer.parseInt(args[2]), rx1 = Integer.parseInt(args[3]);
        int ry0 = Integer.parseInt(args[4]), ry1 = Integer.parseInt(args[5]);
        int found = 0, scanned = 0;
        for (int rx = rx0; rx <= rx1; rx++)
            for (int ry = ry0; ry <= ry1; ry++) {
                int archive = Utils.getMapArchiveId(rx, ry);
                if (archive < 0 || !Cache.STORE.getIndexes()[5].fileExists(archive, 0)) continue;
                scanned++;
                int regionId = (rx << 8) | ry;
                try {
                    Region r = World.getRegion(regionId, true);
                    for (WorldObject o : r.getObjects().values())
                        if (o.getId() == objectId) {
                            found++;
                            System.out.println("FOUND object " + objectId + " at " + o.getX() + "," + o.getY()
                                    + "," + o.getPlane() + " region=" + regionId);
                        }
                } catch (Throwable t) { /* absent/partial region */ }
            }
        System.out.println("scanned=" + scanned + " found=" + found);
    }
}
