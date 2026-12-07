import com.rs.cache.Cache;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.player.client.Native950WorldSpawns;

import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Loads data/items/worldSpawns.json, seeds the densest region, and reports the ground items. */
public final class WorldSpawnsProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        List<Native950WorldSpawns.Row> rows = Native950WorldSpawns.spawns();
        System.out.println("rows=" + rows.size() + " regions=" + Native950WorldSpawns.regionCount());
        Map<Integer, Integer> per = new TreeMap<Integer, Integer>();
        for (Native950WorldSpawns.Row r : rows) {
            int region = ((r.x >> 6) << 8) + (r.y >> 6);
            per.put(region, per.getOrDefault(region, 0) + 1);
        }
        int top = -1, best = -1;
        for (Map.Entry<Integer, Integer> e : per.entrySet())
            if (e.getValue() > best) { best = e.getValue(); top = e.getKey(); }
        World.getRegion(top, true);
        int added = Native950WorldSpawns.populateRegion(top);
        Region region = World.getRegion(top);
        int pile = region.getGroundItemsSafe().size();
        System.out.println("densest region " + top + " rows=" + best + " added=" + added + " groundItems=" + pile);
        // second call must be a no-op (no duplicates)
        int again = Native950WorldSpawns.populateRegion(top);
        System.out.println("second populate added=" + again + " groundItems=" + World.getRegion(top).getGroundItemsSafe().size());
    }
}
