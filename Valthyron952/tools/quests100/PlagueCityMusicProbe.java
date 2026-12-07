import com.rs.cache.Cache;
import com.rs.game.player.client.Native950RegionMusicCatalog;
import java.nio.file.Paths;

/** Read-only: the regional music track the 950 catalogue resolves for Plague City's regions. */
public final class PlagueCityMusicProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950RegionMusicCatalog c = new Native950RegionMusicCatalog();
        for (int region : new int[]{10292, 10291, 10035, 10036, 10136, 10135}) {
            Native950RegionMusicCatalog.Track t = c.lookup(region);
            System.out.println("REGION " + region + " -> " + (t == null ? "none" : t.name + " (track " + t.trackId + ", archive " + t.archiveId + ")"));
        }
        System.exit(0);
    }
}
