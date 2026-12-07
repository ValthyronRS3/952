import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.utils.Utils;
import java.io.PrintWriter;
import java.lang.reflect.Field;
import java.nio.file.Paths;
import java.util.*;

/**
 * A SUPERSET of {@code NavigationWorldScan}: every 950 map placement of an object whose definition
 * carries a traversal option, where "traversal" is the vocabulary {@code NavigationOptionCensus}
 * actually found in the cache rather than the hand-written list the first pass guessed.
 *
 * <p>The first pass's list held no {@code Jump-over}, {@code Cross}, {@code Squeeze-past},
 * {@code Swing-to}, {@code Step-onto}, {@code Push-through}, {@code Traverse} or {@code Grapple},
 * which is why the earlier rounds reported that the two-ended Agility shortcuts "have no 950 map
 * placement carrying a navigation option". They have one; the scan could not see it. This scan is
 * written to a NEW file so the committed {@code navigation-map-scan-950.tsv.gz} - the input every
 * shipped row was derived from - stays byte-for-byte what it was.</p>
 *
 * <p>Usage: {@code NavigationTraversalScan <cache> <out.tsv>}</p>
 */
public class NavigationTraversalScan {

    /** The first pass's list, kept verbatim so this file is a strict superset. */
    static final String[] NAV = {"Climb-up","Climb up","Climb-down","Climb down","Climb","Ascend","Descend",
        "Enter","Exit","Open","Close","Go-through","Walk-through","Climb-over","Climb-through","Climb-into",
        "Climb-out","Go-down","Go-up","Jump-down","Jump-in","Jump","Squeeze-through","Crawl-through","Crawl",
        "Descend-into","Leave","Use","Walk-up","Walk up","Walk-down","Walk down","Walk-Up","Walk-Down"};

    /** Traversal verbs the census found on placed 950 objects that the list above does not hold. */
    static final String[] EXTRA = {"Jump-over","Jump over","Jump-to","Jump to","Jump-through","Jump-across",
        "Jump across","Jump-from","Jump from","Jump-on","Cross","Climb over","Climb-across","Climb-on",
        "Climb top floor","Climb bottom floor","Climb top","Climb bottom","Swing-to","Swing-on","Swing-across",
        "Swing across","Squeeze-past","Squeeze through","Step-onto","Step-on","Step-through","Slide",
        "Slide-down","Slide down","Traverse","Grapple","Walk-across","Walk across","Walk-on","Pass",
        "Pass through","Pass-through","Push-through","Exit-through","Exit-cave","Exit-room","Quick exit",
        "Swim through","Dive","Leap","Escape"};

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Set<String> traversal = new HashSet<String>();
        for (String option : NAV) traversal.add(option.toLowerCase(Locale.ROOT));
        for (String option : EXTRA) traversal.add(option.toLowerCase(Locale.ROOT));
        Field field = Region.class.getDeclaredField("objects");
        field.setAccessible(true);
        PrintWriter out = new PrintWriter(args[1], "UTF-8");
        out.println("# id\tname\toptions\tx\ty\tplane\ttype\trot\tregion");
        Map<Integer, Boolean> known = new HashMap<Integer, Boolean>();
        int regions = 0, found = 0, errors = 0;
        for (int rx = 0; rx < 256; rx++) for (int ry = 0; ry < 256; ry++) {
            int archive = Utils.getMapArchiveId(rx, ry);
            if (archive == -1) continue;
            if (!Cache.STORE.getIndexes()[5].fileExists(archive, 0)) continue;
            int id = (rx << 8) | ry;
            Region region;
            try { region = World.getRegion(id, true); } catch (Throwable broken) { errors++; out.println("# ERR region " + id + " " + broken); continue; }
            regions++;
            Object map = field.get(region);
            if (map instanceof Map) {
                for (Object value : ((Map<?, ?>) map).values()) {
                    WorldObject object = (WorldObject) value;
                    Boolean is = known.get(object.getId());
                    ObjectDefinitions d = null;
                    if (is == null) {
                        try { d = ObjectDefinitions.getObjectDefinitions(object.getId()); } catch (Throwable broken) { d = null; }
                        boolean any = false;
                        if (d != null && d.options != null)
                            for (String option : d.options) if (option != null && traversal.contains(option.toLowerCase(Locale.ROOT))) any = true;
                        is = any;
                        known.put(object.getId(), is);
                    }
                    if (!is) continue;
                    if (d == null) d = ObjectDefinitions.getObjectDefinitions(object.getId());
                    StringBuilder options = new StringBuilder();
                    for (int i = 0; i < d.options.length; i++) {
                        if (i > 0) options.append('|');
                        options.append(d.options[i] == null ? "" : d.options[i]);
                    }
                    found++;
                    out.println(object.getId() + "\t" + d.name + "\t" + options + "\t" + object.getX() + "\t" + object.getY()
                            + "\t" + object.getPlane() + "\t" + object.getType() + "\t" + object.getRotation() + "\t" + id);
                }
            }
            World.getRegions().remove(id);
        }
        out.println("# DONE regions=" + regions + " placements=" + found + " errors=" + errors);
        out.close();
        System.out.println("DONE regions=" + regions + " placements=" + found + " errors=" + errors + " -> " + args[1]);
    }
}
