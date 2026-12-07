package com.rs.game.player.client;

import com.rs.cache.Cache;
import java.nio.file.Paths;
import java.util.TreeMap;

/**
 * r6 drops: every item the wiki drop tables can emit must survive Native950NpcDrops.metadata() on the selected cache
 * (otherwise the roll would silently withhold it). Prints each withheld id with its row names.
 * Usage: t5_probe r6-drops tools/drops/DropsMetadataProbe.java com.rs.game.player.client.DropsMetadataProbe
 */
public final class DropsMetadataProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Native950DropTables.verifyCacheBindings();
        TreeMap<Integer, String> withheld = new TreeMap<>();
        int rows = 0, items = 0;
        java.util.Set<Integer> seen = new java.util.HashSet<>();
        java.util.Set<Native950DropTables.Table> tables = new java.util.HashSet<>();
        for (int npc = 1; npc < 65535; npc++) {
            Native950DropTables.Table t = Native950DropTables.table(npc);
            if (t == null || !tables.add(t)) continue;
            for (Native950DropTables.Row r : t.rows()) {
                rows++;
                if (r.itemId <= 0 || r.itemId == Native950DropTables.EASY_CLUE || !seen.add(r.itemId)) continue;
                items++;
                if (Native950NpcDrops.metadata(r.itemId) == null) withheld.put(r.itemId, r.name + " (" + t.page + ")");
            }
        }
        for (java.util.Map.Entry<Integer, String> e : withheld.entrySet()) System.out.println("WITHHELD " + e.getKey() + " " + e.getValue());
        System.out.println("tables=" + tables.size() + " rows=" + rows + " distinctItems=" + items + " withheld=" + withheld.size());
    }
}
