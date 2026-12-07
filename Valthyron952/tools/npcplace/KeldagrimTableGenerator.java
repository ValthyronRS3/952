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
 * NPCSPAWNS2 keldagrim-barbarian: writes {@code keldagrim-npcs-950.tsv} + {@code .properties}, the
 * Keldagrim takeover table loaded by {@code Native950Cities}.
 *
 * <p>Before this table Keldagrim had no owner and almost no people: the 910-era spawns.json held only
 * twelve Traders stacked on one Trade Octagon tile, and one world-5-19 pin (a Customer) stood in the
 * whole city - no bankers, shopkeepers, Black Guards, Consortium or cart conductors.</p>
 *
 * <p>TILES are the RS3 wiki pins (29 Sep 2026). Keldagrim is drawn on the wiki's mapID 21, whose local
 * frame is the world frame shifted by (2816, 10048) - proved by the "Between a Rock..." quest pin
 * (local 8,120 = world 2824,10168). IDENTITY is the page's infobox id for the standard version; where
 * the pin names a varbit shell, the concrete child the shell draws at varbit 0 (the unstarted-quest
 * world) is used, and a shell that draws nothing at 0 (Hreidmar, Grundt, Meike, the King of the
 * Dwarves protesters, the Blast Furnace Foreman, the ore hauler, Klaas at the inn, Luitger (a chair),
 * the Red Axe cat 19661, Black Guard 8753, Black Guard Berserker 2231) is left out. Every name is
 * re-read from the installed cache and every id is SHA-256 pinned. wanderRadius follows the
 * city-table rule: 5 for an Attack option, else 0.</p>
 *
 * <p>Usage: {@code KeldagrimTableGenerator <cache> <resourcesDir>}</p>
 */
public final class KeldagrimTableGenerator {

    /** npcId, x, y, plane, expected cache name, wiki source (page / note). */
    static final Object[][] ROWS = {
        // --- west bank: bank, inn, Black Guard HQ, library, palace gardens
        {2163, 2836, 10205, 0, "Banker", "Banker (Keldagrim LocLine)"},
        {2164, 2838, 10205, 0, "Banker", "Banker (Keldagrim LocLine)"},
        {2179, 2841, 10197, 0, "Barman", "Barman (King's Axe Inn)"},
        {2177, 2839, 10195, 1, "Inn Keeper", "Inn Keeper (King's Axe Inn, upstairs)"},
        {2196, 2838, 10195, 0, "Gauss", "Gauss"},
        {2138, 2836, 10192, 1, "Gnome traveller", "Gnome traveller"},
        {2139, 2835, 10193, 1, "Gnome traveller", "Gnome traveller"},
        {2153, 2827, 10199, 0, "Saro", "Saro (Quality Armour Shop)"},
        {2152, 2828, 10229, 0, "Santiri", "Santiri (Quality Weapons Shop)"},
        {2169, 2835, 10225, 0, "Dromund", "Dromund"},
        {2140, 2835, 10226, 0, "Dromund's cat", "Dromund's cat"},
        {2165, 2858, 10225, 0, "Librarian", "Librarian"},
        {2166, 2860, 10226, 0, "Assistant", "Assistant (Keldagrim Library)"},
        {2168, 2864, 10227, 0, "Customer", "Customer"},
        {2167, 2862, 10225, 1, "Customer", "Customer (Dwarf); was the only world-5-19 pin in the city"},
        {2197, 2855, 10224, 0, "Myndill", "Myndill"},
        {2189, 2850, 10223, 0, "Haera", "Haera"},
        {2188, 2851, 10225, 0, "Hegir", "Hegir"},
        {4248, 2849, 10184, 0, "Stonemason", "Stonemason (Keldagrim Stonemason)"},
        {2170, 2854, 10195, 0, "Rind the gardener", "Rind the gardener"},
        {2199, 2854, 10199, 0, "Tombar", "Tombar"},
        {2200, 2865, 10194, 0, "Odmar", "Odmar"},
        {2201, 2866, 10206, 0, "Audmann", "Audmann"},
        {2154, 2869, 10190, 0, "Gunslik", "Gunslik"},
        {2161, 2869, 10211, 0, "Agmundi", "Agmundi"},
        {18449, 2873, 10209, 0, "Vigr", "Vigr's Warhammers: shell 2151 draws Vigr 18449 at varbit 0 (Sieglinde 18329 later)"},
        {2155, 2871, 10199, 0, "Wemund", "Wemund"},
        {1840, 2871, 10198, 0, "Dwarven Engineer", "Dwarven Engineer"},
        {4583, 2868, 10198, 0, "Professor Manglethorp", "Professor Manglethorp (own page pin; Gnome Restaurant page pins 2863,10199)"},
        {22158, 2866, 10201, 0, "Drorkar", "Drorkar"},
        {8819, 2827, 10209, 1, "Supreme Commander", "Supreme Commander (Black Guard HQ)"},
        {18437, 2827, 10213, 0, "Klaas", "Klaas v1 Standard (pin 13357 has no options; infobox ids 6737,13357,18437)"},
        {18444, 2827, 10214, 0, "Lieutenant Brae", "Lieutenant Brae: shell 8749 -> 18444 (infobox id)"},
        {1837, 2824, 10168, 0, "Dondakan the Dwarf", "Dondakan the Dwarf: shell 1836 -> 1837"},
        {8786, 2872, 10235, 0, "Thak", "Thak"},
        // --- Black Guard / Black Guard Berserker (LocLine mapID 21)
        {2131, 2822, 10212, 0, "Black Guard", "Black Guard"},
        {2132, 2828, 10210, 0, "Black Guard", "Black Guard"},
        {2133, 2847, 10190, 0, "Black Guard", "Black Guard"},
        {2130, 2889, 10207, 0, "Black Guard", "Black Guard"},
        {2131, 2891, 10192, 0, "Black Guard", "Black Guard"},
        {2132, 2891, 10199, 0, "Black Guard", "Black Guard"},
        {2134, 2823, 10220, 0, "Black Guard Berserker", "Black Guard Berserker"},
        {2135, 2825, 10209, 0, "Black Guard Berserker", "Black Guard Berserker"},
        {2136, 2827, 10212, 0, "Black Guard Berserker", "Black Guard Berserker"},
        // --- palace: the Consortium (plane 1) and the Trade Octagon
        {2100, 2870, 10196, 1, "Purple Pewter Director", "Purple Pewter Director"},
        {2092, 2868, 10194, 1, "Purple Pewter Secretary", "Purple Pewter Secretary"},
        {2101, 2867, 10203, 1, "Blue Opal Director", "Blue Opal Director"},
        {2094, 2869, 10205, 1, "Blue Opal Secretary", "Blue Opal Secretary"},
        {2107, 2872, 10189, 1, "Red Axe Director", "Orange Flame director: shell 2404 -> 2107"},
        {2099, 2869, 10189, 1, "Red Axe Secretary", "Red Axe Secretary / Orange Flame secretary: shell 2403 -> 2099"},
        {2108, 2870, 10190, 1, "Red Axe Cat", "Red Axe cat: shell 2405 -> 2108"},
        {2137, 2872, 10190, 1, "Gnome emissary", "Gnome emissary: shell 2406 -> 2137"},
        {2106, 2892, 10190, 1, "Brown Engine Director", "Brown Engine Director"},
        {2098, 2890, 10192, 1, "Brown Engine Secretary", "Brown Engine Secretary"},
        {2105, 2893, 10196, 1, "Silver Cog Director", "Silver Cog Director"},
        {2097, 2891, 10196, 1, "Silver Cog Secretary", "Silver Cog Secretary"},
        {2104, 2890, 10205, 1, "White Chisel Director", "White Chisel Director"},
        {2096, 2890, 10207, 1, "White Chisel Secretary", "White Chisel Secretary"},
        {2103, 2891, 10210, 1, "Green Gemstone Director", "Green Gemstone Director"},
        {2095, 2889, 10211, 1, "Green Gemstone Secretary", "Green Gemstone Secretary"},
        {2127, 2880, 10199, 1, "Octagon Referee", "Octagon Referee"},
        {2109, 2877, 10199, 1, "Trader", "Trader"}, {2110, 2875, 10198, 1, "Trader", "Trader"},
        {2111, 2877, 10201, 1, "Trader", "Trader"}, {2112, 2877, 10202, 1, "Trader", "Trader"},
        {2113, 2881, 10201, 1, "Trader", "Trader"}, {2114, 2879, 10202, 1, "Trader", "Trader"},
        {2115, 2882, 10201, 1, "Trader", "Trader"}, {2116, 2884, 10203, 1, "Trader", "Trader"},
        {2117, 2882, 10199, 1, "Trader", "Trader"}, {2118, 2885, 10199, 1, "Trader", "Trader"},
        {2119, 2882, 10196, 1, "Trader", "Trader"}, {2120, 2884, 10195, 1, "Trader", "Trader"},
        {2121, 2880, 10195, 1, "Trader", "Trader"}, {2122, 2880, 10194, 1, "Trader", "Trader"},
        {2124, 2878, 10196, 1, "Trader", "Trader: shell 2123 -> 2124"},
        {2126, 2877, 10195, 1, "Trader", "Trader: shell 2125 -> 2126"},
        {8813, 2874, 10196, 1, "Trade floor guard", "Trade floor guard"}, {8813, 2874, 10201, 1, "Trade floor guard", "Trade floor guard"},
        {8813, 2877, 10193, 1, "Trade floor guard", "Trade floor guard"}, {8813, 2877, 10204, 1, "Trade floor guard", "Trade floor guard"},
        {8813, 2882, 10193, 1, "Trade floor guard", "Trade floor guard"}, {8813, 2882, 10204, 1, "Trade floor guard", "Trade floor guard"},
        {8813, 2885, 10196, 1, "Trade floor guard", "Trade floor guard"}, {8813, 2885, 10201, 1, "Trade floor guard", "Trade floor guard"},
        // --- east bank: market, Laughing Miner, factory, station
        {2162, 2887, 10189, 0, "Vermundi", "Vermundi"},
        {2159, 2885, 10197, 0, "Gulldamar", "Gulldamar (Silver Cog Silver Stall)"},
        {4558, 2885, 10202, 0, "Hirko", "Hirko (Crossbow Shop)"},
        {2158, 2885, 10207, 0, "Nolar", "Nolar (Carefree Crafting Stall)"},
        {2157, 2888, 10212, 0, "Hervi", "Hervi (Green Gemstone Gems)"},
        {2156, 2892, 10212, 0, "Randivor", "Randivor (Keldagrim's Best Bread)"},
        {2141, 2906, 10205, 0, "Blasidar the sculptor", "Blasidar the sculptor"},
        {2143, 2904, 10207, 0, "Riki the sculptor's model", "Riki the sculptor's model: shell 2142 -> 2143"},
        {2187, 2906, 10198, 0, "Rowdy dwarf", "Rowdy dwarf"},
        {2198, 2906, 10216, 0, "Kjut", "Kjut (Kjut's Kebabs)"},
        {2203, 2912, 10222, 0, "Drunken Dwarf", "Drunken Dwarf (Keldagrim): shell 2202 -> 2203"},
        {2193, 2899, 10218, 0, "Ulifed", "Ulifed"},
        {2195, 2900, 10227, 0, "Karl", "Karl"},
        {2941, 2913, 10189, 0, "The Beast", "The Beast (Rat Pits)"},
        {2178, 2916, 10195, 0, "Barmaid", "Barmaid (Laughing Miner Pub)"},
        {2321, 2915, 10194, 1, "Blandebir", "Blandebir (brewery, upstairs)"},
        {2190, 2923, 10203, 0, "Runvastr", "Runvastr"},
        {2160, 2925, 10210, 0, "Tati", "Tati (Pickaxe-Is-Mine)"},
        {2191, 2924, 10213, 0, "Sune", "Sune (Pickaxe-Is-Mine)"},
        {2952, 2930, 10213, 0, "Smokin' Joe", "Smokin' Joe"},
        {2194, 2926, 10225, 0, "Reinald", "Reinald"},
        {2192, 2933, 10219, 0, "Bentamir", "Bentamir"},
        {2171, 2931, 10184, 0, "Factory Manager", "Factory Manager"},
        {2172, 2929, 10191, 0, "Factory Worker", "Factory Worker"},
        {2173, 2931, 10191, 0, "Factory Worker", "Factory Worker"},
        {2174, 2930, 10188, 0, "Factory Worker", "Factory Worker"},
        {2175, 2931, 10187, 0, "Factory Worker", "Factory Worker"},
        {2183, 2906, 10171, 0, "Cart conductor", "Cart conductor"},
        {2184, 2908, 10188, 0, "Cart conductor", "Cart conductor"},
        {2180, 2919, 10180, 0, "Cart conductor", "Cart conductor"},
        {2409, 2922, 10166, 0, "Cart conductor", "Cart conductor"},
        {2181, 2925, 10176, 0, "Cart conductor", "Cart conductor"},
        {2183, 2925, 10180, 0, "Cart conductor", "Cart conductor"},
        {2182, 2936, 10181, 0, "Cart conductor", "Cart conductor"},
        // --- Lava-flow miners (pickaxe versions, location Keldagrim) and Sven
        {13403, 2847, 10210, 0, "Lava-flow miner", "Lava-flow miner v19"},
        {13407, 2848, 10195, 0, "Lava-flow miner", "Lava-flow miner v23"},
        {13408, 2867, 10231, 0, "Lava-flow miner", "Lava-flow miner v24"},
        {13406, 2892, 10232, 0, "Lava-flow miner", "Lava-flow miner v22"},
        {13404, 2914, 10202, 0, "Lava-flow miner", "Lava-flow miner v20"},
        {13405, 2924, 10192, 0, "Lava-flow miner", "Lava-flow miner v21"},
        {13396, 2939, 10200, 0, "Lava-flow miner Sven", "Lava-flow miner Sven"},
        // --- river and the southern mines
        {8818, 2871, 10170, 0, "Colonel Grenda", "Colonel Grenda"},
        {2206, 2888, 10227, 0, "Dwarven Boatman", "Dwarven Boatman (north quay)"},
        {16902, 2842, 10129, 0, "Dwarven Boatman", "Dwarven Boatman: shell 2205 -> 16902"},
        {1843, 2839, 10128, 0, "Dwarven Ferryman", "Dwarven Ferryman"},
        {1844, 2855, 10144, 0, "Dwarven Ferryman", "Dwarven Ferryman"},
        {1849, 2870, 10138, 0, "Derni", "Derni"},
        {1848, 2870, 10139, 0, "Dernu", "Dernu"},
        {1847, 2870, 10140, 0, "Miodvetnir", "Miodvetnir"},
        {120, 2826, 10152, 0, "Dwarf", "Dwarf (Keldagrim LocLine)"}, {120, 2837, 10148, 0, "Dwarf", "Dwarf"},
        {120, 2854, 10125, 0, "Dwarf", "Dwarf"}, {120, 2854, 10164, 0, "Dwarf", "Dwarf"},
        {120, 2861, 10167, 0, "Dwarf", "Dwarf"}, {120, 2866, 10126, 0, "Dwarf", "Dwarf"},
        {120, 2872, 10118, 0, "Dwarf", "Dwarf"},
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
                .append(attack ? 5 : 0).append('\t').append(def.name).append("\tkeldagrim\n");
        }
        try (PrintWriter out = new PrintWriter(new OutputStreamWriter(new FileOutputStream(new File(dir, "keldagrim-npcs-950.tsv")), "UTF-8"))) {
            out.print("# Keldagrim wiki-overlay NPC population for revision 950 (takeover of regions 11422, 11423,\n"
                    + "# 11678 and 11679: both river banks, the palace, the market, the station, the southern mines).\n"
                    + "# npcId\tx\ty\tplane\twanderRadius\tcacheName\tarea\n#\n"
                    + "# GENERATED - edit tools/npcplace/KeldagrimTableGenerator.java and re-run, do not hand-edit.\n"
                    + "# Tiles: RS3 wiki pins (29 Sep 2026; mapID 21 local = world - 2816,10048). Identity: the page infobox id, or the concrete\n"
                    + "# child of the varbit shell the pin names. wanderRadius 5 for an Attack option, else 0.\n"
                    + "# " + ROWS.length + " rows over " + pins.size() + " distinct ids; " + blocked + " on a blocked tile (kept unshifted).\n");
            out.print(body);
        }
        try (PrintWriter out = new PrintWriter(new OutputStreamWriter(new FileOutputStream(new File(dir, "keldagrim-npcs-950.properties")), "UTF-8"))) {
            out.print("# SHA-256 of the raw index-18 file of every NPC identity the Keldagrim overlay places,\n"
                    + "# generated by tools/npcplace/KeldagrimTableGenerator.java against the installed 950 cache.\n"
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
