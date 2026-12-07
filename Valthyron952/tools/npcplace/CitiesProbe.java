import com.rs.cache.Cache;
import com.rs.game.player.client.Native950Cities;

import java.nio.file.Paths;
import java.util.LinkedHashMap;
import java.util.Map;

/** Loads every bulk city table against the real cache and reports per-area counts. */
public final class CitiesProbe {
    public static void main(String[] args) throws Exception {
        System.setProperty(Native950Cities.OVERLAY_PROPERTY, "true");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950Cities.verifyCacheBindings();
        System.out.println("verifyCacheBindings: PASS");
        Map<String, Integer> per = new LinkedHashMap<String, Integer>();
        for (Native950Cities.Spawn row : Native950Cities.spawns())
            per.put(row.area, per.getOrDefault(row.area, 0) + 1);
        System.out.println("total rows: " + Native950Cities.spawns().size()
                + "  areas: " + per.size() + "  regions: " + Native950Cities.rowRegions().size()
                + "  of which owned outright: " + Native950Cities.regions().size());
        for (Map.Entry<String, Integer> e : per.entrySet())
            System.out.println("  " + e.getKey() + " = " + e.getValue());
    }
}
