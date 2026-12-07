import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.*;
import java.nio.file.Paths;
import java.util.*;

/**
 * Fourth-pass Archaeology audit probe: does the loaded 950 map already place the
 * excavation hotspots, material caches, workbenches, storage containers and the
 * screening station, and where? Answers whether the server must spawn them.
 *
 * args: <cache> [regionXFrom regionXTo]
 * Read-only: no server, no listener, no account file, no cache write.
 */
public final class ArchaeologyMapProbe {
    static final int MAX_OBJECT = 140252;

    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        int rxFrom = a.length > 1 ? Integer.parseInt(a[1]) : 0;
        int rxTo = a.length > 2 ? Integer.parseInt(a[2]) : 255;

        Set<Integer> hotspot = new HashSet<Integer>(), cache = new HashSet<Integer>(),
                     support = new HashSet<Integer>(), cover = new HashSet<Integer>();
        Map<Integer, String> names = new HashMap<Integer, String>();
        for (int id = 0; id <= MAX_OBJECT; id++) {
            ObjectDefinitions d;
            try { d = ObjectDefinitions.getObjectDefinitions(id); } catch (Throwable t) { continue; }
            if (d == null || !d.loaded || d.name == null || d.options == null) continue;
            boolean exc = false, unc = false;
            for (String o : d.options) {
                if ("Excavate".equals(o)) exc = true;
                if ("Uncover".equals(o)) unc = true;
            }
            String n = d.name;
            boolean sup = n.equals("Archaeologist's workbench") || n.equals("Material storage container")
                    || n.equals("Screening station") || n.equals("Museum donation bin") || n.equals("Dig sites map");
            if (!exc && !unc && !sup) continue;
            names.put(id, n);
            if (sup) support.add(id);
            else if (unc) cover.add(id);
            else if (n.startsWith("Material cache")) cache.add(id);
            else hotspot.add(id);
        }
        System.out.println("### SECTION map-placements: Archaeology scenery actually present in the 950 map");
        System.out.println("# tracking hotspots=" + hotspot.size() + " caches=" + cache.size()
                + " covers=" + cover.size() + " support=" + support.size());
        System.out.println("kind\tid\tname\tx\ty\tplane\tregion");

        int regionsLoaded = 0, found = 0;
        for (int rx = rxFrom; rx <= rxTo; rx++) {
            for (int ry = 0; ry <= 255; ry++) {
                int region = (rx << 8) | ry;
                Region r;
                try { r = World.getRegion(region, true); } catch (Throwable t) { continue; }
                if (r == null) continue;
                List<WorldObject> objects;
                try { objects = r.getAllObjects(); } catch (Throwable t) { continue; }
                if (objects == null || objects.isEmpty()) continue;
                regionsLoaded++;
                for (WorldObject o : objects) {
                    if (o == null) continue;
                    int id = o.getId();
                    String kind = hotspot.contains(id) ? "hotspot" : cache.contains(id) ? "cache"
                            : cover.contains(id) ? "cover" : support.contains(id) ? "support" : null;
                    if (kind == null) continue;
                    found++;
                    System.out.println(kind + "\t" + id + "\t" + names.get(id) + "\t" + o.getX() + "\t" + o.getY()
                            + "\t" + o.getPlane() + "\t" + region);
                }
                try { World.getRegions().remove(Integer.valueOf(region)); } catch (Throwable t) { /* best effort */ }
            }
        }
        System.out.println("# regions with objects loaded=" + regionsLoaded + " matching placements=" + found);
    }
}
