import com.rs.cache.Cache;
import com.rs.utils.Utils;

import java.nio.file.Paths;

/** Which map squares (index 5, files 0 and 3) exist? Lumbridge = control, Havenhythe = suspect. */
public final class MapArchiveProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int[] regions = {12850, 12851, 12594, 16947, 16948, 17205, 16435, 17462, 16696,
                16384, 16640, 16896, 17152, 17408, 17664, 17920, 17170, 17187};
        for (int region : regions) {
            int archive = Utils.getMapArchiveId(region >> 8, region & 0xff);
            boolean f0 = Cache.STORE.getIndexes()[5].fileExists(archive, 0);
            boolean f3 = Cache.STORE.getIndexes()[5].fileExists(archive, 3);
            System.out.println("region " + region + " archive " + archive + " file0=" + f0 + " file3=" + f3);
        }
    }
}
