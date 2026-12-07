import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.utils.Utils;

import java.nio.file.Paths;
import java.util.LinkedHashMap;
import java.util.Map;

/** Print objects in a region box whose definition name contains a filter, to locate an area's real tiles. */
public final class AreaObjectScan {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        String filter = args[1].toLowerCase();
        int rx0 = Integer.parseInt(args[2]), rx1 = Integer.parseInt(args[3]);
        int ry0 = Integer.parseInt(args[4]), ry1 = Integer.parseInt(args[5]);
        Map<String, String> hits = new LinkedHashMap<String, String>();
        int scanned = 0;
        for (int rx = rx0; rx <= rx1; rx++)
            for (int ry = ry0; ry <= ry1; ry++) {
                int archive = Utils.getMapArchiveId(rx, ry);
                if (archive < 0 || !Cache.STORE.getIndexes()[5].fileExists(archive, 0)) continue;
                scanned++;
                int regionId = (rx << 8) | ry;
                try {
                    Region r = World.getRegion(regionId, true);
                    for (WorldObject o : r.getObjects().values()) {
                        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(o.getId());
                        if (d == null || d.name == null) continue;
                        if (!"all".equals(filter) && !d.name.toLowerCase().contains(filter)) continue;
                        String key = o.getId() + " " + d.name + " @" + o.getX() + "," + o.getY() + "," + o.getPlane();
                        hits.put(key, key);
                    }
                } catch (Throwable t) { }
            }
        System.out.println("filter='" + filter + "' scanned=" + scanned + " distinct=" + hits.size());
        for (String k : hits.keySet()) System.out.println("  " + k);
    }
}
