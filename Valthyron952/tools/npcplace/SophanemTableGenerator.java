import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.player.client.Native950MeleeReach;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.TreeMap;

/**
 * NPCSPAWNS menaphos-sophanem: writes {@code sophanem-npcs-950.tsv} + {@code .properties}, the
 * Sophanem surface takeover table loaded by {@code Native950Cities}.
 *
 * <p>Before this table Sophanem had no owner: the round-2 countryside block world-6-5 carried 65
 * wiki pins inside the town and the 910-era spawns.json carried 70 more live rows on top of them, so
 * almost every Sophanem NPC stood twice (and the varbit-10293 shells - Jamila, Stonemason, the six
 * Sophanem guards, Klenter, the musician - were refused as nameless and missing altogether).</p>
 *
 * <p>TILES are the RS3 wiki {@code {{NPC map}}} / {@code {{Map}}} pins of each page (29 Sep 2026).
 * IDENTITY is the page's infobox id for the standard (non-quest-cutscene) version; where the pin
 * names a varbit shell the concrete child the shell resolves to is used, because the authored
 * channel refuses transform bases. Every name is re-read from the installed cache and every id is
 * SHA-256 pinned. wanderRadius follows the city-table rule: 5 for an Attack option, else 0.</p>
 *
 * <p>Usage: {@code SophanemTableGenerator <cache> <resourcesDir>}</p>
 */
public final class SophanemTableGenerator {

    /** npcId, x, y, plane, expected cache name, wiki source (page / note). */
    static final Object[][] ROWS = {
        // --- town: shops and named residents (standard versions; Eclipse of the Heart versions excluded)
        {1980, 3282, 2766, 0, "Embalmer", "Embalmer"},
        {1981, 3313, 2771, 0, "Carpenter", "Carpenter v1 Normal (Contact! 5289 has no options, same tile)"},
        {1982, 3304, 2789, 0, "Raetul", "Raetul v1"},
        {1983, 3314, 2784, 0, "Siamun", "Siamun"},
        {1990, 3298, 2787, 0, "Sphinx", "Sphinx v1"},
        {1992, 3298, 2757, 0, "Neite", "Neite"},
        {4478, 3289, 2787, 0, "Tarik", "Tarik"},
        {5264, 3300, 2762, 0, "Nathifa", "Nathifa map1 (map2 3287,2697 is the Eclipse of the Heart version)"},
        {5266, 3289, 2806, 0, "Urbi", "Urbi map1 (32101 at 3300,2762 is the Eclipse of the Heart version)"},
        {5279, 3302, 2801, 0, "Jex", "Jex v1"},
        {2815, 3293, 2755, 0, "Neferti the Camel", "Neferti the Camel"},
        {5268, 3306, 2781, 0, "Jamila", "Jamila infobox id 5268 (pin shell 5267)"},
        {5262, 3316, 2756, 0, "Stonemason", "Stonemason (Sophanem), shell 5261 -> 5262"},
        {2014, 3289, 2783, 0, "Klenter", "Klenter infobox id 2014 (pin shell 2013)"},
        {8711, 3282, 2798, 0, "Musician", "Musician (Sophanem) shell 8709, default child 8711"},
        {1986, 3311, 2729, 0, "High Priest", "High Priest (Sophanem) v1 id 1986 (pin shell 1985)"},
        {6782, 3316, 2727, 0, "Maisa", "Maisa v2 pin shell 6793 -> 6782 (v3 id 6792 is now Squishy ghost)"},
        {2298, 3309, 2822, 0, "Rug merchant", "Rug merchant version6 Sophanem, id6 2298"},
        {2005, 3315, 2849, 0, "Wanderer", "Wanderer v1 id 2005 (Icthlarin's Little Helper start)"},
        // --- Sophanem guards: male 5269-5272, female 5273-5276; shells -> children
        {5272, 3289, 2762, 0, "Sophanem guard", "Sophanem guard map1 (shell 5271)"},
        {5270, 3304, 2778, 0, "Sophanem guard", "Sophanem guard map1 (shell 5269)"},
        {5272, 3308, 2765, 0, "Sophanem guard", "Sophanem guard map1 (shell 5271)"},
        {5276, 3285, 2785, 0, "Sophanem guard", "Sophanem guard map2 (shell 5275)"},
        {5276, 3302, 2799, 0, "Sophanem guard", "Sophanem guard map2 (shell 5275)"},
        {5274, 3305, 2766, 0, "Sophanem guard", "Sophanem guard map2 (shell 5273)"},
        // --- Doorman
        {6769, 3294, 2812, 0, "Doorman", "Doorman"},
        {6769, 3300, 2812, 0, "Doorman", "Doorman"},
        {24685, 3322, 2760, 0, "Doorman", "Doorman"},
        {24685, 3322, 2762, 0, "Doorman", "Doorman"},
        {24732, 3331, 2759, 0, "Doorman", "Doorman"},
        {24732, 3331, 2763, 0, "Doorman", "Doorman"},
        // --- Priests (Priest (Sophanem) map1)
        {1988, 3300, 2730, 0, "Priest", "Priest (Sophanem)"},
        {1988, 3307, 2728, 0, "Priest", "Priest (Sophanem)"},
        {1988, 3307, 2732, 0, "Priest", "Priest (Sophanem)"},
        {1988, 3308, 2730, 0, "Priest", "Priest (Sophanem)"},
        {1989, 3294, 2820, 0, "Priest", "Priest (Sophanem)"},
        {1989, 3300, 2820, 0, "Priest", "Priest (Sophanem)"},
        // --- Slaves (Slave (Sophanem))
        {1979, 3283, 2769, 0, "Slave", "Slave (Sophanem)"},
        {1978, 3294, 2762, 0, "Slave", "Slave (Sophanem)"},
        {1978, 3297, 2798, 0, "Slave", "Slave (Sophanem)"},
        {1979, 3298, 2793, 0, "Slave", "Slave (Sophanem)"},
        {1978, 3304, 2770, 0, "Slave", "Slave (Sophanem)"},
        {1978, 3306, 2760, 0, "Slave", "Slave (Sophanem)"},
        {1979, 3306, 2774, 0, "Slave", "Slave (Sophanem)"},
        // --- Plague cows
        {1998, 3279, 2801, 0, "Plague cow", "Plague cow"},
        {1999, 3277, 2797, 0, "Plague cow", "Plague cow"},
        {2000, 3279, 2790, 0, "Plague cow", "Plague cow"},
        // --- Plague frogs (17 pins)
        {1997, 3276, 2760, 0, "Plague frog", "Plague frog"}, {1997, 3276, 2764, 0, "Plague frog", "Plague frog"},
        {1997, 3276, 2766, 0, "Plague frog", "Plague frog"}, {1997, 3276, 2769, 0, "Plague frog", "Plague frog"},
        {1997, 3276, 2796, 0, "Plague frog", "Plague frog"}, {1997, 3276, 2798, 0, "Plague frog", "Plague frog"},
        {1997, 3276, 2803, 0, "Plague frog", "Plague frog"}, {1997, 3276, 2806, 0, "Plague frog", "Plague frog"},
        {1997, 3278, 2754, 0, "Plague frog", "Plague frog"}, {1997, 3278, 2757, 0, "Plague frog", "Plague frog"},
        {1997, 3278, 2762, 0, "Plague frog", "Plague frog"}, {1997, 3278, 2766, 0, "Plague frog", "Plague frog"},
        {1997, 3278, 2788, 0, "Plague frog", "Plague frog"}, {1997, 3278, 2792, 0, "Plague frog", "Plague frog"},
        {1997, 3278, 2794, 0, "Plague frog", "Plague frog"}, {1997, 3278, 2801, 0, "Plague frog", "Plague frog"},
        {1997, 3278, 2804, 0, "Plague frog", "Plague frog"},
        // --- Locusts (18 pins)
        {1995, 3310, 2807, 0, "Locust", "Locust"}, {1995, 3314, 2806, 0, "Locust", "Locust"},
        {1995, 3316, 2807, 0, "Locust", "Locust"}, {1995, 3319, 2800, 0, "Locust", "Locust"},
        {1995, 3320, 2753, 0, "Locust", "Locust"}, {1995, 3320, 2765, 0, "Locust", "Locust"},
        {1995, 3320, 2772, 0, "Locust", "Locust"}, {1995, 3320, 2778, 0, "Locust", "Locust"},
        {1995, 3320, 2782, 0, "Locust", "Locust"}, {1995, 3320, 2786, 0, "Locust", "Locust"},
        {1995, 3320, 2794, 0, "Locust", "Locust"}, {1995, 3320, 2802, 0, "Locust", "Locust"},
        {1995, 3321, 2768, 0, "Locust", "Locust"}, {1995, 3321, 2790, 0, "Locust", "Locust"},
        {1995, 3321, 2798, 0, "Locust", "Locust"}, {1995, 3321, 2807, 0, "Locust", "Locust"},
        {1995, 3322, 2775, 0, "Locust", "Locust"}, {1995, 3322, 2783, 0, "Locust", "Locust"},
        // --- goats north-east of the town (region 13100 is a takeover region; Goat page pins)
        {4934, 3325, 2843, 0, "Goat", "Goat"}, {4934, 3325, 2845, 0, "Goat", "Goat"},
        {4933, 3326, 2847, 0, "Goat", "Goat"}, {4933, 3327, 2844, 0, "Goat", "Goat"},
    };

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        File dir = new File(args[1]);
        TreeMap<Integer, String> pins = new TreeMap<Integer, String>();
        Set<String> seen = new LinkedHashSet<String>();
        StringBuilder body = new StringBuilder();
        int blocked = 0;
        for (Object[] r : ROWS) {
            int id = (Integer) r[0], x = (Integer) r[1], y = (Integer) r[2], plane = (Integer) r[3];
            String expected = (String) r[4];
            if (!seen.add(id + ":" + x + ":" + y + ":" + plane)) throw new IllegalStateException("duplicate " + id + "@" + x + "," + y);
            byte[] raw = Cache.STORE.getIndexes()[18].getFile(id >>> 7, id & 127);
            if (raw == null) throw new IllegalStateException("missing " + id);
            NPCDefinitions def = NPCDefinitions.getNPCDefinitions(id);
            if (def == null || !expected.equals(def.name) || def.transformTo != null)
                throw new IllegalStateException("identity " + id + " is " + (def == null ? null : def.name));
            boolean attack = false;
            if (def.menuOptions != null) for (String o : def.menuOptions) if ("Attack".equals(o)) attack = true;
            WorldTile tile = new WorldTile(x, y, plane);
            World.getRegion(tile.getRegionId(), true);
            int size = def.size < 1 ? 1 : def.size;
            World.getRegion(new WorldTile(x + size, y + size, plane).getRegionId(), true);
            if (!Native950MeleeReach.clearFootprint(tile, size)) { blocked++; System.out.println("BLOCKED (kept) " + id + " " + expected + " @" + x + "," + y); }
            pins.put(id, sha(raw));
            body.append(id).append('\t').append(x).append('\t').append(y).append('\t').append(plane).append('\t')
                .append(attack ? 5 : 0).append('\t').append(def.name).append("\tsophanem\n");
        }
        try (PrintWriter out = new PrintWriter(new OutputStreamWriter(new FileOutputStream(new File(dir, "sophanem-npcs-950.tsv")), "UTF-8"))) {
            out.print("# Sophanem surface wiki-overlay NPC population for revision 950 (full takeover of regions\n"
                    + "# 13098, 13099, 13100 and 13355; the countryside creatures there stay in world-6-5).\n"
                    + "# npcId\tx\ty\tplane\twanderRadius\tcacheName\tarea\n#\n"
                    + "# GENERATED - edit tools/npcplace/SophanemTableGenerator.java and re-run, do not hand-edit.\n"
                    + "# Tiles: RS3 wiki NPC map pins (29 Sep 2026). Identity: the page infobox id, or the concrete\n"
                    + "# child of the varbit shell the pin names. wanderRadius 5 for an Attack option, else 0.\n"
                    + "# " + ROWS.length + " rows over " + pins.size() + " distinct ids; " + blocked + " on a blocked tile (kept unshifted).\n");
            out.print(body);
        }
        try (PrintWriter out = new PrintWriter(new OutputStreamWriter(new FileOutputStream(new File(dir, "sophanem-npcs-950.properties")), "UTF-8"))) {
            out.print("# SHA-256 of the raw index-18 file of every NPC identity the Sophanem overlay places,\n"
                    + "# generated by tools/npcplace/SophanemTableGenerator.java against the installed 950 cache.\n"
                    + "revision=950\n");
            for (java.util.Map.Entry<Integer, String> e : pins.entrySet()) out.print("npc." + e.getKey() + "=" + e.getValue() + "\n");
        }
        System.out.println("wrote " + ROWS.length + " rows, " + pins.size() + " ids, blocked " + blocked);
        System.exit(0);
    }

    static String sha(byte[] raw) throws Exception {
        StringBuilder hex = new StringBuilder();
        for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) hex.append(String.format("%02x", b & 255));
        return hex.toString();
    }
}
