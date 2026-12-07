import com.rs.cache.Cache;
import com.rs.game.Region;
import com.rs.game.player.client.Native950RegionMusicCatalog;
import java.nio.file.Paths;
import java.util.Arrays;

/** SKILLS15 thieving: which regional music the catalogue resolves for the given region ids (read-only cache). */
public final class ThievingMusicProbe950 {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950RegionMusicCatalog c = new Native950RegionMusicCatalog();
        for (int i = 1; i < args.length; i++) {
            int region = Integer.parseInt(args[i]);
            Native950RegionMusicCatalog.Track t = c.lookup(region);
            System.out.println("REGION\t" + region + "\tnames=" + Arrays.toString(Region.getMusicNames(region)) + "\ttrack=" + (t == null ? "-" : t.name + "/" + t.trackId + "/" + t.archiveId));
        }
        for (String n : new String[]{"Tomb Raider", "Thieves' Guild I", "Thieves' Guild II", "Thieves' Guild III", "Thieves' Guild IV"}) {
            Native950RegionMusicCatalog.Track t = c.named(n);
            System.out.println("NAMED\t" + n + "\t" + (t == null ? "-" : t.trackId + "/" + t.archiveId));
        }
    }
}
