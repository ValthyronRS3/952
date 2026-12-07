import com.rs.cache.Cache;
import com.rs.utils.Utils;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/** Enumerates which map squares the 950 cache actually holds, and where Havenhythe should be. */
public final class MapCoverageProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        com.rs.cache.filestore.store.Index idx = Cache.STORE.getIndexes()[5];
        int present = 0, minRx = 999, maxRx = -1, minRy = 999, maxRy = -1;
        List<String> east = new ArrayList<String>();
        for (int rx = 0; rx < 256; rx++)
            for (int ry = 0; ry < 256; ry++) {
                int archive = Utils.getMapArchiveId(rx, ry);
                if (archive < 0) continue;
                if (!idx.fileExists(archive, 0)) continue;
                present++;
                if (rx < minRx) minRx = rx; if (rx > maxRx) maxRx = rx;
                if (ry < minRy) minRy = ry; if (ry > maxRy) maxRy = ry;
                if (rx >= 58 && rx <= 75) east.add("rx=" + rx + " ry=" + ry + " (tile " + (rx << 6) + "," + (ry << 6) + ")");
            }
        System.out.println("map squares present=" + present + " rx " + minRx + ".." + maxRx + " ry " + minRy + ".." + maxRy);
        System.out.println("squares with rx 58..75 (east of Morytania, where Havenhythe should be): " + east.size());
        for (String e : east) System.out.println("  " + e);
    }
}
