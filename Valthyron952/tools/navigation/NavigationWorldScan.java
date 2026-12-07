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

/** Dump every 950 map placement of an object whose definition carries a navigation option. */
public class NavigationWorldScan {
    static final String[] NAV = {"Climb-up","Climb up","Climb-down","Climb down","Climb","Ascend","Descend",
        "Enter","Exit","Open","Close","Go-through","Walk-through","Climb-over","Climb-through","Climb-into","Climb-out","Go-down","Go-up","Jump-down","Jump-in","Jump","Squeeze-through","Crawl-through","Crawl","Descend-into","Leave","Use",
        "Walk-up","Walk up","Walk-down","Walk down","Walk-Up","Walk-Down"}; // the Taverley Dungeon return stairs 74864 carry "Walk-up"; the first scan missed them
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        String outPath = a[1];
        Set<String> nav = new HashSet<String>(); for (String s : NAV) nav.add(s.toLowerCase());
        Field f = Region.class.getDeclaredField("objects"); f.setAccessible(true);
        PrintWriter out = new PrintWriter(outPath, "UTF-8");
        out.println("# id\tname\toptions\tx\ty\tplane\ttype\trot\tregion");
        int regions = 0, found = 0, errors = 0;
        Map<Integer,Boolean> navDef = new HashMap<Integer,Boolean>();
        for (int rx = 0; rx < 256; rx++) for (int ry = 0; ry < 256; ry++) {
            int archive = Utils.getMapArchiveId(rx, ry);
            if (archive == -1) continue;
            if (!Cache.STORE.getIndexes()[5].fileExists(archive, 0)) continue;
            int id = (rx << 8) | ry;
            Region r;
            try { r = World.getRegion(id, true); } catch (Throwable t) { errors++; out.println("# ERR region " + id + " " + t); continue; }
            regions++;
            Object map = f.get(r);
            if (map instanceof Map) {
                for (Object v : ((Map<?, ?>) map).values()) {
                    WorldObject o = (WorldObject) v;
                    Boolean isNav = navDef.get(o.getId());
                    ObjectDefinitions d = null;
                    if (isNav == null) {
                        try { d = ObjectDefinitions.getObjectDefinitions(o.getId()); } catch (Throwable t) { d = null; }
                        boolean any = false;
                        if (d != null && d.options != null) for (String opt : d.options) if (opt != null && nav.contains(opt.toLowerCase())) any = true;
                        isNav = any; navDef.put(o.getId(), isNav);
                    }
                    if (!isNav) continue;
                    if (d == null) d = ObjectDefinitions.getObjectDefinitions(o.getId());
                    StringBuilder opts = new StringBuilder();
                    for (int i = 0; i < d.options.length; i++) { if (i > 0) opts.append('|'); opts.append(d.options[i] == null ? "" : d.options[i]); }
                    found++;
                    out.println(o.getId() + "\t" + d.name + "\t" + opts + "\t" + o.getX() + "\t" + o.getY() + "\t" + o.getPlane() + "\t" + o.getType() + "\t" + o.getRotation() + "\t" + id);
                }
            }
            World.getRegions().remove(id);
        }
        out.println("# DONE regions=" + regions + " placements=" + found + " errors=" + errors);
        out.close();
        System.out.println("DONE regions=" + regions + " placements=" + found + " errors=" + errors + " -> " + outPath);
    }
}
