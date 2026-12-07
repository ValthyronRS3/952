import com.rs.cache.Cache;
import com.rs.game.player.client.Native950RegionMusicCatalog;
import java.nio.file.Paths;

/** SKILLS15 divination: which regional track the native catalogue selects for each Divination area region id. */
public class DivinationMusicProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950RegionMusicCatalog c = new Native950RegionMusicCatalog();
        for (int i = 1; i < args.length; i++) {
            String[] xy = args[i].split(",");
            int x = Integer.parseInt(xy[0]), y = Integer.parseInt(xy[1]), region = (x >> 6) << 8 | (y >> 6);
            Native950RegionMusicCatalog.Track t = c.lookup(region);
            System.out.println(x + "," + y + "\tregion=" + region + "\t" + (t == null ? "NONE" : t.name + " track=" + t.trackId + " archive=" + t.archiveId));
        }
    }
}
