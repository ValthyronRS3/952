import com.rs.cache.Cache;
import com.rs.game.player.client.Native950AlKharid;
import com.rs.game.player.client.Native950Ardougne;
import com.rs.game.player.client.Native950Cities;
import com.rs.game.player.client.Native950Edgeville;
import com.rs.game.player.client.Native950Falador;
import com.rs.game.player.client.Native950Havenhythe;
import com.rs.game.player.client.Native950Lumbridge;
import com.rs.game.player.client.Native950ModernAreas;
import com.rs.game.player.client.Native950Rellekka;
import com.rs.game.player.client.Native950Taverley;
import com.rs.game.player.client.Native950Varrock;
import com.rs.game.player.client.Native950Yanille;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Measures the whole authored wiki-overlay corpus against the real 950 cache: rows per table,
 * regions per table, the union, the per-region maximum, and every (id,tile) a second table also
 * claims. This is the evidence behind the MAX_AUTHORED_NPCS decision and the dedupe rule.
 */
public final class CityCorpusProbe {

    private static final String[] TABLES = {
        "Cities", "Lumbridge", "Ardougne", "Falador", "Varrock", "Havenhythe",
        "Rellekka", "Yanille", "Taverley", "AlKharid", "Edgeville", "ModernAreas"
    };

    /** One row flattened out of whichever table produced it. */
    private static final class Row {
        final int npcId, x, y, plane;
        final String table;
        Row(int npcId, int x, int y, int plane, String table) {
            this.npcId = npcId; this.x = x; this.y = y; this.plane = plane; this.table = table;
        }
        int regionId() { return ((x >> 6) << 8) + (y >> 6); }
        String tileKey() { return npcId + ":" + x + ":" + y + ":" + plane; }
    }

    public static void main(String[] args) throws Exception {
        for (String property : new String[] {
                Native950Cities.OVERLAY_PROPERTY, Native950Lumbridge.OVERLAY_PROPERTY,
                Native950Ardougne.OVERLAY_PROPERTY, Native950Falador.OVERLAY_PROPERTY,
                Native950Varrock.OVERLAY_PROPERTY, Native950Havenhythe.OVERLAY_PROPERTY,
                Native950Rellekka.OVERLAY_PROPERTY, Native950Yanille.OVERLAY_PROPERTY,
                Native950Taverley.OVERLAY_PROPERTY, Native950AlKharid.OVERLAY_PROPERTY,
                Native950Edgeville.OVERLAY_PROPERTY })
            System.setProperty(property, "true");
        Cache.initFlatReadOnly(Paths.get(args[0]));

        List<Row> all = new ArrayList<Row>();
        Map<String, Set<Integer>> regionsByTable = new LinkedHashMap<String, Set<Integer>>();
        int grand = 0;
        for (String table : TABLES) {
            List<Row> rows = read(table);
            Set<Integer> regions = new LinkedHashSet<Integer>();
            for (Row row : rows) regions.add(Integer.valueOf(row.regionId()));
            regionsByTable.put(table, regions);
            all.addAll(rows);
            grand += rows.size();
            System.out.println(String.format("%-12s rows=%-5d regions=%d", table, rows.size(), regions.size()));
        }
        System.out.println("TOTAL authored overlay rows = " + grand);

        // Per-area breakdown of the bulk loader.
        Map<String, Integer> perArea = new TreeMap<String, Integer>();
        for (Native950Cities.Spawn row : Native950Cities.spawns()) {
            Integer prior = perArea.get(row.area);
            perArea.put(row.area, Integer.valueOf(prior == null ? 1 : prior.intValue() + 1));
        }
        for (Map.Entry<String, Integer> entry : perArea.entrySet())
            System.out.println("  cities." + entry.getKey() + " = " + entry.getValue());

        // Region union and the busiest regions.
        Map<Integer, Integer> perRegion = new TreeMap<Integer, Integer>();
        for (Row row : all) {
            Integer key = Integer.valueOf(row.regionId());
            Integer prior = perRegion.get(key);
            perRegion.put(key, Integer.valueOf(prior == null ? 1 : prior.intValue() + 1));
        }
        System.out.println("regions covered = " + perRegion.size());
        List<Map.Entry<Integer, Integer>> busiest = new ArrayList<Map.Entry<Integer, Integer>>(perRegion.entrySet());
        busiest.sort((a, b) -> b.getValue().intValue() - a.getValue().intValue());
        for (int i = 0; i < Math.min(12, busiest.size()); i++)
            System.out.println("  busiest region " + busiest.get(i).getKey() + " = " + busiest.get(i).getValue() + " rows");

        // The worst case a player can hold: a 3x3 block of loaded map regions around the viewer.
        int worstBlock = 0; int worstRegion = -1;
        for (Integer region : perRegion.keySet()) {
            int rx = region.intValue() >> 8, ry = region.intValue() & 255, sum = 0;
            for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) {
                Integer near = perRegion.get(Integer.valueOf(((rx + dx) << 8) + (ry + dy)));
                if (near != null) sum += near.intValue();
            }
            if (sum > worstBlock) { worstBlock = sum; worstRegion = region.intValue(); }
        }
        System.out.println("worst 3x3 loaded block = " + worstBlock + " rows around region " + worstRegion);

        // Overlapping claims: the same (id,tile) written by two tables, and two tables both
        // covering one region.
        Map<String, List<Row>> byTile = new LinkedHashMap<String, List<Row>>();
        for (Row row : all) {
            List<Row> bucket = byTile.get(row.tileKey());
            if (bucket == null) byTile.put(row.tileKey(), bucket = new ArrayList<Row>());
            bucket.add(row);
        }
        int duplicates = 0;
        for (Map.Entry<String, List<Row>> entry : byTile.entrySet())
            if (entry.getValue().size() > 1) {
                duplicates++;
                if (duplicates <= 30) {
                    StringBuilder tables = new StringBuilder();
                    for (Row row : entry.getValue()) tables.append(row.table).append(' ');
                    System.out.println("  DUPLICATE (id:x:y:plane) " + entry.getKey() + " from " + tables);
                }
            }
        System.out.println("duplicate (id,tile) claims across tables = " + duplicates);

        Map<Integer, List<String>> regionOwners = new TreeMap<Integer, List<String>>();
        for (Map.Entry<String, Set<Integer>> entry : regionsByTable.entrySet())
            for (Integer region : entry.getValue()) {
                List<String> owners = regionOwners.get(region);
                if (owners == null) regionOwners.put(region, owners = new ArrayList<String>());
                owners.add(entry.getKey());
            }
        int shared = 0;
        for (Map.Entry<Integer, List<String>> entry : regionOwners.entrySet())
            if (entry.getValue().size() > 1) {
                shared++;
                if (shared <= 40) System.out.println("  SHARED region " + entry.getKey() + " -> " + entry.getValue());
            }
        System.out.println("regions claimed by more than one table = " + shared);
    }

    private static List<Row> read(String table) {
        List<Row> rows = new ArrayList<Row>();
        if ("Cities".equals(table))
            for (Native950Cities.Spawn row : Native950Cities.spawns())
                rows.add(new Row(row.npcId, row.x, row.y, row.plane, table));
        else if ("Lumbridge".equals(table))
            for (Native950Lumbridge.Spawn row : Native950Lumbridge.spawns())
                rows.add(new Row(row.npcId, row.x, row.y, row.plane, table));
        else if ("Ardougne".equals(table))
            for (Native950Ardougne.Spawn row : Native950Ardougne.spawns())
                rows.add(new Row(row.npcId, row.x, row.y, row.plane, table));
        else if ("Falador".equals(table))
            for (Native950Falador.Spawn row : Native950Falador.spawns())
                rows.add(new Row(row.npcId, row.x, row.y, row.plane, table));
        else if ("Varrock".equals(table))
            for (Native950Varrock.Spawn row : Native950Varrock.spawns())
                rows.add(new Row(row.npcId, row.x, row.y, row.plane, table));
        else if ("Havenhythe".equals(table))
            for (Native950Havenhythe.Spawn row : Native950Havenhythe.spawns())
                rows.add(new Row(row.npcId, row.x, row.y, row.plane, table));
        else if ("Rellekka".equals(table))
            for (Native950Rellekka.Spawn row : Native950Rellekka.spawns())
                rows.add(new Row(row.npcId, row.x, row.y, row.plane, table));
        else if ("Yanille".equals(table))
            for (Native950Yanille.Spawn row : Native950Yanille.spawns())
                rows.add(new Row(row.npcId, row.x, row.y, row.plane, table));
        else if ("Taverley".equals(table))
            for (Native950Taverley.Spawn row : Native950Taverley.spawns())
                rows.add(new Row(row.npcId, row.x, row.y, row.plane, table));
        else if ("AlKharid".equals(table))
            for (Native950AlKharid.Spawn row : Native950AlKharid.spawns())
                rows.add(new Row(row.npcId, row.x, row.y, row.plane, table));
        else if ("Edgeville".equals(table))
            for (Native950Edgeville.Spawn row : Native950Edgeville.spawns())
                rows.add(new Row(row.npcId, row.x, row.y, row.plane, table));
        else if ("ModernAreas".equals(table))
            for (Native950ModernAreas.Spawn row : Native950ModernAreas.spawns())
                rows.add(new Row(row.npcId, row.x, row.y, row.plane, table));
        else throw new IllegalArgumentException("Unknown table " + table);
        return rows;
    }
}
