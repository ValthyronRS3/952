import com.rs.cache.Cache;
import com.rs.utils.Utils;
import java.nio.file.Paths;

/** Print, for each x,y arg pair, the region and whether index-5 map files 0/3 exist in the cache. */
public final class TileMapProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int i = 1; i + 1 < args.length; i += 2) {
            int x = Integer.parseInt(args[i]), y = Integer.parseInt(args[i + 1]);
            int region = ((x >> 6) << 8) + (y >> 6);
            int archive = Utils.getMapArchiveId(x >> 6, y >> 6);
            boolean f0 = archive >= 0 && Cache.STORE.getIndexes()[5].fileExists(archive, 0);
            boolean f3 = archive >= 0 && Cache.STORE.getIndexes()[5].fileExists(archive, 3);
            System.out.println("tile " + x + "," + y + " region=" + region + " file0=" + f0 + " file3=" + f3);
        }
    }
}
