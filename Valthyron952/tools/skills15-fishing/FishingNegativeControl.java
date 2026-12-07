import com.rs.cache.Cache;
import com.rs.game.player.client.Native950FishingTables;
import com.rs.game.player.client.Native950RegionMusicCatalog;
import java.nio.file.Paths;

/** SKILLS15 fishing negative control: the branch's key table/data facts, read only through APIs master already has.
 *  Run against out/base + master resources (expect FAIL) and against the branch (expect PASS). */
public class FishingNegativeControl {
    static int fails;
    static void check(boolean ok, String what) { System.out.println((ok ? "PASS " : "FAIL ") + what); if (!ok) fails++; }
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        Native950FishingTables.Spot cray = Native950FishingTables.row(6267, 1);
        check(cray != null && cray.animation == 10009, "crayfish cage spot plays 10009 (was " + (cray == null ? -1 : cray.animation) + ")");
        check(Native950FishingTables.row(25219, 1) != null, "Deep Sea Fishing minnow shoal row");
        check(Native950FishingTables.row(30285, 1) != null, "ghostly sole spot row");
        check(Native950FishingTables.fish("SAILFISH") != null, "sailfish catch row");
        Native950RegionMusicCatalog.Track t = new Native950RegionMusicCatalog().lookup(8559);
        check(t != null && "Deep Sea Fishing".equals(t.name), "hub region music (was " + (t == null ? null : t.name) + ")");
        boolean module = false;
        try { Class.forName("com.rs.game.player.client.Native950BSysDeepSeaFishing"); module = true; } catch (ClassNotFoundException absent) { }
        check(module, "Deep Sea Fishing module class");
        System.out.println(fails == 0 ? "ALL PASS" : fails + " FAIL");
    }
}
