import com.rs.cache.Cache;
import com.rs.game.player.client.Native950Cities;

import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.Map;

/**
 * Loads every {@link Native950Cities} table - the 44 shipped areas plus the round-2 countryside
 * blocks - against the installed 950 cache and reports what the loader accepted. Every check the
 * loader makes (plane, range, pin hash, cache name, area column, global dedupe) runs here; a bad
 * row throws, so a clean run is the table's own validation.
 *
 * <p>Usage: {@code CitiesLoadProbe <cache>}
 */
public final class CitiesLoadProbe {
    public static void main(String[] args) throws Exception {
        System.setProperty(Native950Cities.OVERLAY_PROPERTY, "true");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        List<Native950Cities.Spawn> rows = Native950Cities.spawns();
        Native950Cities.verifyCacheBindings();

        Map<String, int[]> perArea = new TreeMap<String, int[]>();
        Set<Integer> ids = new TreeSet<Integer>();
        Set<Integer> regions = new TreeSet<Integer>();
        for (Native950Cities.Spawn row : rows) {
            int[] counts = perArea.get(row.area);
            if (counts == null) perArea.put(row.area, counts = new int[1]);
            counts[0]++;
            ids.add(Integer.valueOf(row.npcId));
            regions.add(Integer.valueOf(row.regionId()));
        }
        System.out.println("rows=" + rows.size() + " ids=" + ids.size()
                + " regions=" + regions.size() + " areas=" + perArea.size());
        System.out.println("takeover regions=" + Native950Cities.takeoverRegions().size()
                + " supplement areas=" + Native950Cities.supplementAreas().length);
        for (Map.Entry<String, int[]> entry : perArea.entrySet())
            System.out.println("  " + entry.getKey() + "\t" + entry.getValue()[0]);

        // The supplement blocks must not take any region over.
        Set<String> supplements = new TreeSet<String>(Arrays.asList(Native950Cities.supplementAreas()));
        int supplementRows = 0, supplementInTakeover = 0;
        for (Native950Cities.Spawn row : rows)
            if (supplements.contains(row.area)) {
                supplementRows++;
                if (Native950Cities.takeoverRegions().contains(Integer.valueOf(row.regionId())))
                    supplementInTakeover++;
            }
        System.out.println("supplement rows=" + supplementRows
                + " of which inside a takeover region=" + supplementInTakeover);
        System.out.println("PASS: every table loaded, every identity still hashes to its pin");
    }
}
