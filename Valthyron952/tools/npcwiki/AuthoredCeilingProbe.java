import com.rs.cache.Cache;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Paths;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Measures the number {@code Native950World.MAX_AUTHORED_NPCS} has to hold.
 *
 * <p>An authored NPC is never freed once placed - {@code Region.unloadMap} has no caller and
 * {@code clearNativeNpcs} runs only when the last character leaves - so the authored roster is
 * cumulative over server uptime and a full world tour eventually asks for every row of every
 * authored table at once. That total, not the busiest region, is what the ceiling must clear.
 *
 * <p>This probe loads all thirteen authored tables against the installed 950 cache and reports
 * the corpus three ways: rows per table, the total, and the distinct {@code (id,x,y,plane)} keys
 * left after the cross-table dedupe the merged wiring applies. It deliberately measures the tables
 * only; the fourteen single-NPC owners add 39 more rows, counted by hand in the report because
 * their anchors are constants rather than an enumerable table.
 *
 * <p>Usage: {@code AuthoredCeilingProbe <cache>}
 */
public final class AuthoredCeilingProbe {

    /** class name -> the {@code -D} flag that has to be on for its table to load, or null. */
    private static final String[][] TABLES = {
        { "com.rs.game.player.client.Native950Lumbridge", "valthyron952.lumbridgeOverlay" },
        { "com.rs.game.player.client.Native950Varrock", "valthyron952.varrock" },
        { "com.rs.game.player.client.Native950Falador", "valthyron952.falador" },
        { "com.rs.game.player.client.Native950Ardougne", "valthyron952.ardougne" },
        { "com.rs.game.player.client.Native950AlKharid", "valthyron952.alkharid" },
        { "com.rs.game.player.client.Native950Edgeville", "valthyron952.edgeville" },
        { "com.rs.game.player.client.Native950Taverley", "valthyron952.taverley" },
        { "com.rs.game.player.client.Native950Yanille", "valthyron952.yanille" },
        { "com.rs.game.player.client.Native950Rellekka", "valthyron952.rellekka" },
        { "com.rs.game.player.client.Native950Havenhythe", "valthyron952.havenhythe" },
        { "com.rs.game.player.client.Native950Cities", "valthyron952.cities" },
        { "com.rs.game.player.client.Native950ModernAreas", null },
        { "com.rs.game.player.client.Native950Necromancy", null },
    };

    public static void main(String[] args) throws Exception {
        for (String[] table : TABLES) if (table[1] != null) System.setProperty(table[1], "true");
        Cache.initFlatReadOnly(Paths.get(args[0]));

        Map<String, Integer> perTable = new LinkedHashMap<String, Integer>();
        Set<String> keys = new LinkedHashSet<String>();
        Set<Integer> regions = new TreeSet<Integer>();
        Set<Integer> ids = new TreeSet<Integer>();
        int rows = 0, duplicates = 0;
        for (String[] table : TABLES) {
            Class<?> owner = Class.forName(table[0]);
            Method spawns = owner.getMethod("spawns");
            List<?> list = (List<?>) spawns.invoke(null);
            perTable.put(simple(table[0]), Integer.valueOf(list.size()));
            for (Object row : list) {
                Class<?> type = row.getClass();
                int npcId = field(type, row, "npcId");
                int x = field(type, row, "x"), y = field(type, row, "y"), plane = field(type, row, "plane");
                rows++;
                ids.add(Integer.valueOf(npcId));
                regions.add(Integer.valueOf(((x >> 6) << 8) + (y >> 6)));
                if (!keys.add(npcId + ":" + x + ":" + y + ":" + plane)) duplicates++;
            }
        }

        System.out.println("=== authored table corpus, installed 950 cache ===");
        for (Map.Entry<String, Integer> entry : perTable.entrySet())
            System.out.println(String.format("  %-24s %6d", entry.getKey(), entry.getValue()));
        System.out.println(String.format("  %-24s %6d", "TOTAL rows", Integer.valueOf(rows)));
        System.out.println(String.format("  %-24s %6d", "distinct (id,tile)", Integer.valueOf(keys.size())));
        System.out.println(String.format("  %-24s %6d", "cross-table duplicates", Integer.valueOf(duplicates)));
        System.out.println(String.format("  %-24s %6d", "distinct ids", Integer.valueOf(ids.size())));
        System.out.println(String.format("  %-24s %6d", "regions covered", Integer.valueOf(regions.size())));
        System.out.println();
        System.out.println("single-NPC authored owners (hand counted, see report): 39");
        System.out.println("ceiling a full world tour needs: " + (keys.size() + 39));
        System.out.println("MAX_AUTHORED_NPCS on this branch: "
                + com.rs.game.player.client.Native950World.MAX_AUTHORED_NPCS);
        System.out.println("Settings.SV_NPCS_LIMIT / 4: " + (com.rs.Settings.SV_NPCS_LIMIT / 4));
        System.out.println("Settings.SV_NPCS_LIMIT: " + com.rs.Settings.SV_NPCS_LIMIT);
    }

    private static int field(Class<?> type, Object row, String name) throws Exception {
        Field f = type.getField(name);
        return f.getInt(row);
    }

    private static String simple(String className) {
        return className.substring(className.lastIndexOf('.') + 1);
    }
}
