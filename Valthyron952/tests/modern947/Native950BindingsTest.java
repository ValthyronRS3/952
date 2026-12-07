package modern947;

import com.google.gson.JsonElement;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.rs.cache.Cache;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import com.rs.game.player.VarsManager;
import com.rs.game.player.client.ui.Native950Bindings;
import com.rs.game.player.client.ui.Native950CacheReader;
import com.rs.game.player.content.VarBitManager;
import io.netty.channel.embedded.EmbeddedChannel;
import java.io.InputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.Test;
import static org.junit.Assert.*;

/**
 * Validates the 950 UI binding table against a scripted cache: the real JSON
 * must load and every lookup resolve, and every mismatch class must reject the
 * whole table. The real cache is only touched by Native950BindingsProbe.
 */
public class Native950BindingsTest {
    private static final int ROOT = 1477;
    /** 910 ids with no group in index 3 of the 950 cache. */
    private static final int[] ABSENT = { 1578, 1607, 1628, 1680, 1929 };
    /**
     * 910 ids the 950 cache does hold, under unrelated content: 1530 is the 910
     * Invention interface and on 950 that group is a neighbourhood-invite popup.
     * They must be rejected exactly like the absent ones, by both policies.
     */
    private static final int[] REASSIGNED = { 1530 };

    /**
     * A cache that answers what the 950 cache answers for the ids this table
     * touches: group counts read from 950RevTest/cache, pins from the table under
     * test, slot structs resolved to the verified 1477 hashes. Anything not
     * registered is absent.
     */
    static final class FakeCache implements Native950CacheReader {
        final Map<Integer, Integer> interfaceCounts = new HashMap<Integer, Integer>();
        final Set<String> files = new HashSet<String>();
        final Map<String, String> hashes = new HashMap<String, String>();
        final Map<Integer, Integer> enumValues = new HashMap<Integer, Integer>();
        final Map<String, Integer> structParams = new HashMap<String, Integer>();
        final Map<Integer, int[]> varbits = new HashMap<Integer, int[]>();
        /** 2/60 on the 950 cache runs to id 13542; 947 stopped at 12797. */
        int varpCount = 13543;

        static FakeCache fromTable(String json) {
            FakeCache cache = new FakeCache();
            // File counts read from 950RevTest/cache index 3 on 2026-09-10. Three grew
            // in the 950 recompile (1477 923->924, 1465 43->44, 1430 269->271), which is
            // why a component index the 947 fake accepted as out of range may now be in
            // range; the rejection tests below use the 950 numbers.
            int[][] counts = { {1477, 924}, {1482, 2}, {1465, 44}, {1473, 23}, {1462, 37}, {517, 341}, {137, 263},
                               {1466, 15}, {1430, 271}, {1448, 32}, {1213, 97}, {1919, 3},
                               {1183, 17},
                               // Shop pair, read from 950RevTest/cache index 3 on 2026-09-15.
                               {1265, 218}, {1266, 8}, {1458, 54},
                               // Quick-prayer preset editor, read from 950RevTest/cache index 3 on 2026-09-21
                               // (tools/BindingsFixtureProbe950.java).
                               {1890, 102},
                               // Death status timer HUD, read from 950RevTest/cache index 3
                               // on 2026-09-21 (tools/BindingsFixtureProbe950.java).
                               {1483, 11} };
            // Skills15 farming: independently decoded from paired cache 2721 on 7 October 2026.
            // Evidence: docs/farming-fixture-2026-10-07.txt; probe: tools/Native950FarmingFixtureProbe.java.
            cache.varbits.put(62014, new int[]{12780, 19, 24});
            cache.varbits.put(62017, new int[]{13712, 0, 7});
            cache.files.add(key(2, 60, 13712)); // sparse varp file; a group count is not a maximum id
            // Player Inspect: independently decoded from paired cache 2721 on 3 October 2026.
            // Evidence: docs/inspect-fixture-2026-10-03.txt; probe: tools/InspectFixtureProbe.java.
            cache.interfaceCounts.put(1560, 126);
            cache.interfaceCounts.put(1558, 10);
            cache.interfaceCounts.put(1831, 11);
            cache.interfaceCounts.put(1557, 15);
            cache.interfaceCounts.put(1559, 157);
            cache.interfaceCounts.put(1892, 118);
            cache.slot(1024, 29160, 701, 699);
            cache.varbits.put(26071, new int[]{4921, 0, 7});
            cache.varbits.put(26072, new int[]{4921, 8, 15});
            cache.varbits.put(26073, new int[]{4921, 16, 23});
            cache.varbits.put(26074, new int[]{4921, 24, 31});
            cache.varbits.put(26075, new int[]{4922, 0, 7});
            cache.varbits.put(26076, new int[]{4922, 8, 15});
            cache.varbits.put(26077, new int[]{4922, 16, 23});
            cache.varbits.put(26078, new int[]{4922, 24, 31});
            cache.varbits.put(26079, new int[]{4923, 0, 7});
            cache.varbits.put(26080, new int[]{4923, 8, 15});
            cache.varbits.put(26081, new int[]{4923, 16, 23});
            cache.varbits.put(26082, new int[]{4923, 24, 31});
            cache.varbits.put(26083, new int[]{4924, 0, 7});
            cache.varbits.put(26084, new int[]{4924, 8, 15});
            cache.varbits.put(26085, new int[]{4924, 16, 23});
            cache.varbits.put(26086, new int[]{4924, 24, 31});
            cache.varbits.put(26087, new int[]{4925, 0, 7});
            cache.varbits.put(26088, new int[]{4925, 8, 15});
            cache.varbits.put(26089, new int[]{4925, 16, 23});
            cache.varbits.put(26090, new int[]{4925, 24, 31});
            cache.varbits.put(26091, new int[]{4926, 0, 7});
            cache.varbits.put(26092, new int[]{4926, 8, 15});
            cache.varbits.put(26093, new int[]{4926, 16, 23});
            cache.varbits.put(26094, new int[]{4926, 24, 31});
            cache.varbits.put(26095, new int[]{4927, 0, 7});
            cache.varbits.put(26096, new int[]{4927, 8, 15});
            cache.varbits.put(26097, new int[]{4927, 16, 23});
            cache.varbits.put(26098, new int[]{4927, 24, 31});
            cache.varbits.put(26099, new int[]{4928, 0, 7});
            cache.varbits.put(26100, new int[]{4928, 8, 15});
            cache.varbits.put(26101, new int[]{4928, 16, 23});
            cache.varbits.put(26102, new int[]{4928, 24, 31});
            cache.varbits.put(26103, new int[]{4929, 0, 7});
            cache.varbits.put(26104, new int[]{4929, 8, 15});
            cache.varbits.put(26105, new int[]{4929, 16, 23});
            cache.varbits.put(26106, new int[]{4929, 24, 31});
            cache.varbits.put(26107, new int[]{4930, 0, 7});
            cache.varbits.put(26108, new int[]{4930, 8, 15});
            cache.varbits.put(26109, new int[]{4930, 16, 23});
            cache.varbits.put(26110, new int[]{4930, 24, 31});
            cache.varbits.put(26111, new int[]{4931, 0, 7});
            cache.varbits.put(26112, new int[]{4931, 8, 15});
            cache.varbits.put(26113, new int[]{4931, 16, 23});
            cache.varbits.put(26114, new int[]{4931, 24, 31});
            cache.varbits.put(26115, new int[]{4932, 0, 7});
            cache.varbits.put(26116, new int[]{4932, 8, 15});
            cache.varbits.put(26117, new int[]{4932, 16, 23});
            cache.varbits.put(26118, new int[]{4932, 24, 31});
            cache.varbits.put(26119, new int[]{4933, 0, 7});
            cache.varbits.put(26120, new int[]{4933, 8, 15});
            cache.varbits.put(26121, new int[]{4933, 16, 23});
            cache.varbits.put(26122, new int[]{4933, 24, 31});
            cache.varbits.put(26123, new int[]{5255, 0, 3});
            cache.varbits.put(26124, new int[]{4960, 1, 16});
            cache.varbits.put(26125, new int[]{3104, 19, 19});
            cache.varbits.put(26126, new int[]{4961, 0, 6});
            cache.varbits.put(26127, new int[]{4961, 7, 13});
            cache.varbits.put(26172, new int[]{4984, 0, 4});
            cache.varbits.put(26173, new int[]{4984, 5, 14});
            cache.varbits.put(26174, new int[]{4984, 15, 15});
            cache.varbits.put(30202, new int[]{6099, 0, 7});
            cache.varbits.put(30203, new int[]{6099, 8, 15});
            cache.varbits.put(46010, new int[]{6099, 16, 23});
            cache.varbits.put(46011, new int[]{6099, 24, 31});
            cache.varbits.put(53121, new int[]{11206, 0, 7});
            cache.varbits.put(53122, new int[]{11206, 8, 15});
            // Compass1919 was mounted after the initial fixture; actual950 index3 has three files (12 Sep).
            for (int[] c : counts) cache.interfaceCounts.put(c[0], c[1]);
            JsonObject root = JsonParser.parseString(json).getAsJsonObject();
            for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("interfaces").entrySet()) {
                if (e.getKey().startsWith("_")) continue;
                JsonObject o = e.getValue().getAsJsonObject();
                int id = o.get("id").getAsInt();
                if (o.has("sha256")) cache.hashes.put(key(3, id, 0), o.get("sha256").getAsString());
                if (o.has("componentHashes"))
                    for (Map.Entry<String, JsonElement> h : o.getAsJsonObject("componentHashes").entrySet())
                        cache.hashes.put(key(3, id, Integer.parseInt(h.getKey())), h.getValue().getAsString());
            }
            // Reassigned 910 ids: the group must be PRESENT with the pinned file count
            // and digest, the opposite of the absent list.
            for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("reassignedInterfaces").entrySet()) {
                if (e.getKey().startsWith("_")) continue;
                JsonObject o = e.getValue().getAsJsonObject();
                int id = o.get("id").getAsInt();
                cache.interfaceCounts.put(id, o.get("files").getAsInt());
                cache.hashes.put(key(3, id, 0), o.get("sha256").getAsString());
            }
            for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("scripts").entrySet()) {
                if (e.getKey().startsWith("_")) continue;
                JsonObject o = e.getValue().getAsJsonObject();
                cache.hashes.put(key(12, o.get("id").getAsInt(), 0), o.get("sha256").getAsString());
            }
            for (Map.Entry<String, JsonElement> e : root.getAsJsonObject("containers").entrySet()) {
                if (e.getKey().startsWith("_")) continue;
                JsonObject o = e.getValue().getAsJsonObject();
                cache.files.add(key(2, 5, o.get("id").getAsInt()));
                if (o.has("sha256")) cache.hashes.put(key(2, 5, o.get("id").getAsInt()), o.get("sha256").getAsString());
            }
            // Verified slot resolutions (inventory-cache-bindings.md, EQUIPMENT_CONTENT.md,
            // scene-interface-cache.json, ui/UI-EVIDENCE-SUMMARY.md s4.1).
            cache.slot(1000, 21275, 31, 29);
            cache.slot(1004, 21278, 95, 93);
            cache.slot(2, 21285, 104, 102);
            cache.slot(3, 29115, 115, 113);
            cache.slot(18, 21279, 421, 419);   // 21301 here was a stale fixture: enum 7716 key 18 is struct 21279 on both the 947 and 950 caches
            cache.slot(1017, 21308, 696, 694);
            cache.slot(0, 21293, 301, 299);      // skills
            cache.slot(1003, 21277, 71, 68);     // action bar
            cache.slot(1026, 30143, 667, 665);   // paired950 XP popups
            cache.slot(1007, 21304, 736, 733);   // central interface, where the shop mounts
            // Slot an interface mounted OVER the inventory occupies - the shop's sell side.
            // Measured from the real cache: enum 7716 key 1008 -> struct 21300, 3505 = 1477:741,
            // 3503 = 1477:738. InterfaceManager used to reach it as "3504 + 1" = 739, a sibling
            // under wrapper 737 that no slot declares, so every mount and close was dropped.
            cache.slot(1008, 21300, 741, 738);
        // Death Status overlay slot: enum 7716 key 1010 -> struct 21312, attach 1477:620,
        // wrapper 1477:618, read from the real cache on 2026-09-21.
        cache.slot(1010, 21312, 620, 618);
        // Management Windows shell slot: enum 7716 key 1001 -> struct 21301 (param 3493 =
        // "Management Windows"), attach 1477:716, wrapper 1477:709, read from the real cache on
        // 2026-09-21 with tools/UiDropSlotStructProbe950.java (r4/uidrops round 2).
        cache.slot(1001, 21301, 716, 709);
            // Base varp and bit range exactly as the 950 cache decodes them: re-read from
            // 950RevTest/cache 2/69 with the loader's own decoder on 2026-09-10. All ten
            // decode identically on the 947 and 950 caches. The table pins these, so a
            // fake with invented bases would reject it.
            // Current950 bank control fields, independently decoded in bank-ui-cache-950-evidence.json.
            for(int i=0;i<4;i++)cache.varbits.put(2121+i,new int[]{1042,i*8,i*8+7}); // Native canoe raw definitions.
            // Grace/Max Guild fields independently decoded from paired950 config2/69.
            cache.varbits.put(35985,new int[]{8176,20,20});
            cache.varbits.put(52157,new int[]{10709,0,0});
            cache.varbits.put(25054,new int[]{4772,22,26});
            cache.varbits.put(25055,new int[]{4772,27,31});
            cache.varbits.put(45139, new int[] {110, 20, 22});
            cache.varbits.put(45190, new int[] {8958, 4, 4});
            cache.varbits.put(45191, new int[] {8958, 5, 7});
            cache.varbits.put(45911, new int[] {10243, 0, 0});
            cache.varbits.put(45189, new int[] {8958, 0, 3});
            cache.varbits.put(45141, new int[] {110, 27, 30});
            cache.varbits.put(45158, new int[] {7755, 4, 4});
            cache.varbits.put(18797, new int[] {1772, 0, 0});
            cache.varbits.put(16736, new int[] {3274, 0, 14});
            // Quick prayers, curse book, prayer filters, the ten preset books and the codex/unlock
            // flags the TOP50 #5 pass binds. Decoded from 950RevTest/cache 2/69 on 2026-09-21 by
            // tools/BindingsFixtureProbe950.java, the same decode the runtime loader performs.
            cache.varbits.put(5941, new int[] {1769, 1, 1});
            cache.varbits.put(16789, new int[] {12219, 0, 0});
            cache.varbits.put(45115, new int[] {12219, 1, 1});
            cache.varbits.put(45116, new int[] {12219, 2, 2});
            cache.varbits.put(36829, new int[] {7053, 9, 13});
            cache.varbits.put(36830, new int[] {7053, 14, 18});
            cache.varbits.put(36842, new int[] {7057, 0, 1});
            cache.varbits.put(36843, new int[] {7057, 2, 3});
            cache.varbits.put(36844, new int[] {7057, 4, 5});
            cache.varbits.put(36845, new int[] {7057, 6, 7});
            cache.varbits.put(36846, new int[] {7057, 8, 9});
            cache.varbits.put(36847, new int[] {7057, 10, 11});
            cache.varbits.put(36848, new int[] {7057, 12, 13});
            cache.varbits.put(36849, new int[] {7057, 14, 15});
            cache.varbits.put(36850, new int[] {7057, 16, 17});
            cache.varbits.put(36851, new int[] {7057, 18, 19});
            cache.varbits.put(34890, new int[] {6773, 2, 2});
            cache.varbits.put(34891, new int[] {6773, 3, 3});
            cache.varbits.put(34892, new int[] {6773, 4, 4});
            cache.varbits.put(2369, new int[] {1096, 0, 0});
            cache.varbits.put(11319, new int[] {2393, 1, 4});
            // Gravestone remaining ticks, decoded from 950RevTest/cache 2/69 on 2026-09-21.
            cache.varbits.put(52412, new int[] {10748, 21, 31});
            // r6 systemsui: Het's Oasis masonry, varp 10348 bits 0..3 (950RevTest/cache 2/69, tools/r6systemsui/SystemsUiVarProbe.java).
            for (int i = 0; i < 4; i++) cache.varbits.put(50890 + i, new int[] {10348, i, i});
            // BIG8 dnd: D&D varbits, decoded from 950RevTest/cache 2/69 on 2026-09-27 (VarBitDefinitions probe): penguin bear well,
            // God Statues sites (varp 3500) and scaffolds (varp 3502), Big Chinchompa branches (varp 1570), Giant Oyster (varp 5952).
            cache.varbits.put(4167, new int[] {1408, 23, 25});
            cache.varbits.put(17687, new int[] {3500, 0, 4}); cache.varbits.put(60099, new int[] {3500, 5, 9}); cache.varbits.put(17689, new int[] {3500, 10, 14});
            cache.varbits.put(17690, new int[] {3500, 15, 19}); cache.varbits.put(24942, new int[] {3500, 27, 31});
            cache.varbits.put(17705, new int[] {3502, 1, 1}); cache.varbits.put(60101, new int[] {3502, 0, 0}); cache.varbits.put(17706, new int[] {3502, 2, 2});
            cache.varbits.put(17707, new int[] {3502, 3, 3}); cache.varbits.put(24945, new int[] {3502, 9, 9});
            for (int i = 0; i < 16; i++) cache.varbits.put(4884 + i, new int[] {1570, i, i});
            cache.varbits.put(30084, new int[] {5952, 30, 31});
            // Prayer drain rate (the "Prayer Drain" row client script 5808 prints), measured from
            // 950RevTest/cache 2/69 on 2026-09-21 with tools/BindingsFixtureProbe950.java.
            cache.varbits.put(38915, new int[] {6890, 18, 26});
            cache.varbits.put(41524, new int[] {8040, 0, 14});
            cache.varbits.put(19007, new int[] {458, 30, 30});
            cache.varbits.put(27168, new int[] {3680, 20, 20});
            cache.varbits.put(27169, new int[] {3680, 21, 21});
            cache.varbits.put(30224, new int[] {5987, 7, 7}); // paired950 Invention pouch unlock
            cache.varbits.put(54934, new int[] {2180, 4, 4});
            cache.varbits.put(22875, new int[] {3814, 5, 11});
            cache.varbits.put(228, new int[] {94, 15, 15});
            // Independently decoded current950 crop loc morph ranges (protocol-analysis/farming-vars-950.tsv).
            for(int i=0;i<8;i++)cache.varbits.put(52+i,new int[]{12+i/4,8*(i%4),8*(i%4)+7});
            for(int i=0;i<4;i++){cache.varbits.put(60+i,new int[]{14,8*i,8*i+7});cache.varbits.put(72+i,new int[]{16,8*i,8*i+7});}
            for(int i=0;i<3;i++)cache.varbits.put(124+i,new int[]{23,8*i,8*i+7});
            // Fourth-pass Farming patch families (tree, fruit tree, bush, cactus, mushroom,
            // nightshade, calquat and the extra allotment/herb/flower locations). Each triple is the
            // 950 cache 2/69 decode of the varbit named by that patch object's configFileId,
            // dumped by tools/Native950FarmingFourthPassProbe.java (reports/patch-scan.txt).
            cache.varbits.put(9012, new int[] {2084, 8, 15}); // patch 21950
            cache.varbits.put(60625, new int[] {12778, 24, 31}); // patch 136786
            cache.varbits.put(60626, new int[] {12779, 0, 7}); // patch 136787
            cache.varbits.put(44, new int[] {10, 0, 7}); // patch 8388
            cache.varbits.put(45, new int[] {10, 8, 15}); // patch 8389
            cache.varbits.put(46, new int[] {10, 16, 23}); // patch 8390
            cache.varbits.put(47, new int[] {10, 24, 31}); // patch 8391
            cache.varbits.put(136, new int[] {25, 11, 18}); // patch 19147
            cache.varbits.put(24963, new int[] {4794, 19, 26}); // patch 93288
            cache.varbits.put(52984, new int[] {10904, 0, 7}); // patch 125581
            cache.varbits.put(60617, new int[] {12778, 0, 7}); // patch 136781
            cache.varbits.put(59904, new int[] {10904, 22, 29}); // patch 134120
            cache.varbits.put(60628, new int[] {12779, 10, 17}); // patch 136763
            cache.varbits.put(48, new int[] {11, 0, 7}); // patch 7962
            cache.varbits.put(49, new int[] {11, 8, 15}); // patch 7963
            cache.varbits.put(50, new int[] {11, 16, 23}); // patch 7964
            cache.varbits.put(51, new int[] {11, 24, 31}); // patch 7965
            cache.varbits.put(140, new int[] {25, 23, 30}); // patch 28919
            cache.varbits.put(16082, new int[] {3118, 18, 25}); // patch 56667
            cache.varbits.put(25874, new int[] {4795, 8, 15}); // patch 94323
            cache.varbits.put(60621, new int[] {12778, 12, 19}); // patch 136764
            cache.varbits.put(76, new int[] {17, 0, 7}); // patch 7577
            cache.varbits.put(77, new int[] {17, 8, 15}); // patch 7578
            cache.varbits.put(78, new int[] {17, 16, 23}); // patch 7579
            cache.varbits.put(79, new int[] {17, 24, 31}); // patch 7580
            cache.varbits.put(24955, new int[] {28, 13, 20}); // patch 93285
            cache.varbits.put(127, new int[] {23, 24, 31}); // patch 8153
            cache.varbits.put(52218, new int[] {9059, 19, 26}); // patch 12230
            cache.varbits.put(24961, new int[] {4794, 9, 16}); // patch 93287
            cache.varbits.put(33382, new int[] {6461, 0, 7}); // patch 104327
            cache.varbits.put(60629, new int[] {12779, 18, 25}); // patch 136765
            cache.varbits.put(45332, new int[] {9058, 23, 30}); // patch 8337
            cache.varbits.put(45333, new int[] {9059, 0, 7}); // patch 95074
            cache.varbits.put(53267, new int[] {10904, 12, 19}); // patch 127259
            cache.varbits.put(92, new int[] {20, 16, 21}); // patch 7572
            cache.varbits.put(18416, new int[] {28, 5, 12}); // patch 7771
            cache.varbits.put(36907, new int[] {6461, 10, 17}); // patch 109546
            cache.varbits.put(45321, new int[] {6461, 22, 29}); // patch 114470
            cache.varbits.put(45633, new int[] {9059, 8, 15}); // patch 122609
            cache.varbits.put(70, new int[] {15, 24, 29}); // patch 7807
            // Farming wiki pass (2026-09-26) special patches, decoded by temp/farming/probes/PinGen.java.
            cache.varbits.put(64, new int[] {15, 0, 5}); // patch 8338
            cache.varbits.put(66, new int[] {15, 8, 13}); // patch 8382
            cache.varbits.put(68, new int[] {15, 16, 21}); // patch 8383
            cache.varbits.put(45329, new int[] {9058, 14, 19}); // patch 114572
            cache.varbits.put(24958, new int[] {4794, 0, 5}); // patch 93367
            cache.varbits.put(45334, new int[] {9021, 0, 4}); // patch 114528
            cache.varbits.put(25116, new int[] {4776, 10, 12}); // patch 92722
            cache.varbits.put(150, new int[] {28, 0, 3}); // patch 66572
            cache.varbits.put(146, new int[] {26, 12, 19}); // patch 37988
            cache.varbits.put(133, new int[] {25, 0, 7}); // patch 18816
            cache.varbits.put(6057, new int[] {1781, 7, 10}); // patch 23760
            cache.varbits.put(16084, new int[] {3119, 0, 5}); // patch 56562
            cache.varbits.put(16079, new int[] {3118, 0, 5}); // patch 56682
            cache.varbits.put(16080, new int[] {3118, 6, 11}); // patch 56683
            cache.varbits.put(16081, new int[] {3118, 12, 17}); // patch 56685
            // Varbit 1668 is NOT bound any more: on 950 it decodes to varp 13489 bits
            // 15..22 (8 bits), not the 947 varp 659 bits 1..15 the hitpoints binding used,
            // and the life-points readers moved to varp 13537. It is registered here with
            // its real 950 definition so the resolver tests can prove the table turns it
            // down even though the cache still holds it.
            cache.varbits.put(1668, new int[] {13489, 15, 22});
            return cache;
        }

        void slot(int key, int struct, int attach, int wrapper) {
            enumValues.put(key, struct);
            structParams.put(struct + ":3505", ROOT << 16 | attach);
            structParams.put(struct + ":3503", ROOT << 16 | wrapper);
        }

        static String key(int index, int group, int file) { return index + "/" + group + "/" + file; }

        @Override public boolean groupExists(int index, int group) {
            if (index == 3) return interfaceCounts.containsKey(group);
            if (index == 12) return hashes.containsKey(key(12, group, 0));
            if (index == 2) return group == 5 || group == 60 || group == 69;
            return false;
        }

        @Override public int fileCount(int index, int group) {
            if (index == 3) { Integer c = interfaceCounts.get(group); return c == null ? -1 : c; }
            if (index == 2 && group == 60) return varpCount;
            if (index == 2 && group == 69) return 61889;
            return groupExists(index, group) ? 1 : -1;
        }

        @Override public boolean fileExists(int index, int group, int file) {
            if (file < 0) return false;
            if (index == 3) return groupExists(3, group) && file < interfaceCounts.get(group);
            if (index == 2 && group == 60) return file < varpCount || files.contains(key(index, group, file));
            if (index == 2 && group == 69) return varbits.containsKey(file);
            if (index == 2 && group == 5) return files.contains(key(2, 5, file));
            if (index == 12) return groupExists(12, group) && file == 0;
            return false;
        }

        @Override public String sha256(int index, int group, int file) {
            if (!fileExists(index, group, file)) return null;
            String pinned = hashes.get(key(index, group, file));
            return pinned != null ? pinned : "0000000000000000000000000000000000000000000000000000000000000000";
        }

        @Override public int enumInt(int enumId, int key) {
            if (enumId != 7716) return -1;
            Integer v = enumValues.get(key);
            return v == null ? -1 : v;
        }

        @Override public int structInt(int structId, int param) {
            Integer v = structParams.get(structId + ":" + param);
            return v == null ? -1 : v;
        }

        @Override public int[] varbit(int varbitId) {
            int[] v = varbits.get(varbitId);
            return v == null ? null : v.clone();
        }
    }

    private static String table() throws Exception {
        InputStream in = Native950Bindings.class.getResourceAsStream(Native950Bindings.RESOURCE);
        assertNotNull("resources/native950/ui-bindings-950.json must be on the classpath", in);
        try {
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            for (int n; (n = in.read(buffer)) > 0; ) out.write(buffer, 0, n);
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        } finally { in.close(); }
    }

    private static Native950Bindings load(String json, FakeCache cache) {
        return Native950Bindings.load(new StringReader(json), cache);
    }

    private static String rejection(String json, FakeCache cache) {
        try {
            load(json, cache);
            fail("A mismatched table must be rejected");
            return null;
        } catch (IllegalStateException expected) {
            return expected.getMessage();
        }
    }

    @Test public void tableLoadsFromTheClasspathAndEveryLookupResolves() throws Exception {
        String json = table();
        Native950Bindings b = load(json, FakeCache.fromTable(json));
        assertEquals(ROOT, b.rootInterfaceId());
        assertEquals(517, b.interfaceId("bank"));
        assertEquals(1473, b.interfaceId("backpack"));
        assertEquals(5, b.component("backpack", "items"));
        assertEquals(31, b.component("worn_equipment", "items"));
        assertEquals(201, b.component("bank", "items"));
        assertEquals(15, b.component("bank", "inventory"));
        assertEquals(317, b.component("bank", "close"));
        assertEquals(39, b.component("bank", "deposit_all"));
        assertEquals(86, b.component("all_chat", "history"));
        assertEquals(45189, b.var("bank_quantity").id);
        assertTrue(b.var("bank_quantity").isVarbit());
        assertEquals(8971, b.var("bank_occupied_count").id);
        assertTrue(b.var("bank_occupied_count").isVarp());
        assertEquals(1362, b.script("chat_init"));
        assertEquals(8471, b.script("equipment_layout"));
        assertEquals(ROOT << 16 | 104, b.slotAttach("backpack"));
        assertEquals(ROOT << 16 | 102, b.slotWrapper("backpack"));
        assertEquals(ROOT << 16 | 696, b.slotAttach("bank"));
        assertEquals(ROOT << 16 | 115, b.slotAttach("worn_equipment"));
        assertEquals(1462 << 16 | 3, b.resolve("worn_equipment.root"));
        // r4/uidrops round 2: the Management Windows shell and its five window columns.
        assertEquals(1448, b.interfaceId("management_windows"));
        assertEquals(1, b.component("management_windows", "shell_chrome"));
        assertEquals(3, b.component("management_windows", "window_1"));
        assertEquals(4, b.component("management_windows", "attach_1"));
        assertEquals(11, b.component("management_windows", "window_5"));
        assertEquals(12, b.component("management_windows", "attach_5"));
        assertEquals(1001, b.slot("management_windows").enumKey);
        assertEquals(21301, b.slot("management_windows").structId);
        assertEquals(ROOT << 16 | 716, b.slotAttach("management_windows"));
        assertEquals(ROOT << 16 | 709, b.slotWrapper("management_windows"));
        assertEquals(94, b.resolve("container:equipment"));
        assertEquals(18, b.resolve("slotkey:all_chat"));
        assertEquals(143, b.scriptNames().size()); // +Player Inspect 10775; +shop_layout 8420 (150/1364/8862 reverted: they crashed the client); +quick_prayer_left_click_highlight 1023 (TOP50 #5); +main_interface_message 1211 and buff_bar_toggle 10624 (r4/uidrops)
        for (String name : b.slotNames()) { assertTrue(b.slotAttach(name) >= 0); assertEquals(ROOT, b.slotAttach(name) >>> 16); assertEquals(ROOT, b.slotWrapper(name) >>> 16); }
        for (String name : b.interfaceNames()) for (String comp : b.iface(name).components.keySet()) assertTrue(b.component(name, comp) >= 0);
        for (String name : b.varNames()) assertTrue(b.var(name).id >= 0);
        for (String name : b.scriptNames()) assertTrue(b.script(name) >= 0);
        for (String name : b.opNames()) {
            Native950Bindings.Op op = b.ops(name);
            assertTrue(name + " must only use verified packets", op.available);
            assertFalse(op.steps.isEmpty());
            for (Native950Bindings.Step step : op.steps) assertTrue(op.packetsRequired.contains(step.packet));
        }
        Native950Bindings.Op bootstrapSlots = b.ops("bootstrap.slots");
        int backpackEvents = 0;
        for (Native950Bindings.Step step : bootstrapSlots.steps) {
            if (!"IF_SETEVENTS".equals(step.packet) || !"backpack.items".equals(step.string("component"))) continue;
            backpackEvents++;
            assertEquals(0, step.integer("from")); assertEquals(27, step.integer("to"));
            assertEquals(com.rs.game.player.client.Native950InventoryMenu.EVENT_MASK, step.integer("settings"));
        }
        assertEquals(1, backpackEvents);
        Native950Bindings.Op open = b.ops("bank.open");
        assertEquals(45, open.steps.size());
        assertEquals("VARBIT_SMALL", open.steps.get(0).packet);
        assertEquals(2, open.steps.get(0).integer("value"));
        assertEquals("slot:bank.wrapper", open.steps.get(3).string("parent"));
        assertEquals(8970, b.var("bank_first_empty_slot").id);
        assertFalse(open.steps.get(3).bool("walkable"));
        boolean bankEvents=false;
        for(Native950Bindings.Step step:open.steps) {
            if("IF_SETEVENTS".equals(step.packet) && "bank.items".equals(step.string("component"))) {
                assertEquals(com.rs.game.player.client.Native950BankUi.ITEM_EVENTS,step.integer("settings")); bankEvents=true;
            }
        }
        assertTrue(bankEvents);
        assertEquals(2, b.ops("bank.close").steps.size());
        assertEquals(7, b.ops("equipment.bootstrap").steps.size());
        assertEquals(5, b.ops("equipment.bootstrap").steps.get(0).list("args").size());
        int[] withdraw = b.optionAmounts("bank", "withdraw");
        assertEquals(1, withdraw[1]); assertEquals(5, withdraw[3]); assertEquals(10, withdraw[4]); assertEquals(Integer.MAX_VALUE, withdraw[7]); assertEquals(0, withdraw[5]);
        try { b.interfaceId("hero"); fail(); } catch (IllegalArgumentException expected) { }
        try { b.component("bank", "frame"); fail(); } catch (IllegalArgumentException expected) { }
        try { b.resolve("slot:bank"); fail(); } catch (IllegalArgumentException expected) { }
    }

    /**
     * M3 (stats, vitals, run energy, skills tab). Everything asserted here is a
     * CONFIRMED row of {@code verified/ui/UI-EVIDENCE-SUMMARY.md}; the CANDIDATE
     * rows next to them (skills panel 320, XP tracker1015 and run-click1413)
     * stay absent. XP popups1026 now have paired950 component/script evidence.
     */
    @Test public void m3SlotsInterfacesAndVarsAreBoundExactlyAsTheEvidenceStates() throws Exception {
        String json = table();
        Native950Bindings b = load(json, FakeCache.fromTable(json));

        // Slots: enum 7716 key -> struct -> params 3505 attach / 3503 wrapper.
        assertEquals(0, b.slot("skills").enumKey);
        assertEquals(21293, b.slot("skills").structId);
        assertEquals(ROOT << 16 | 301, b.slotAttach("skills"));
        assertEquals(ROOT << 16 | 299, b.slotWrapper("skills"));
        assertEquals(1003, b.slot("action_bar").enumKey);
        assertEquals(21277, b.slot("action_bar").structId);
        assertEquals(ROOT << 16 | 71, b.slotAttach("action_bar"));
        assertEquals(ROOT << 16 | 68, b.slotWrapper("action_bar"));
        // The wrapper the pre-M3 table omitted for the minimap slot.
        assertEquals(ROOT << 16 | 95, b.slotAttach("minimap"));
        assertEquals(ROOT << 16 | 93, b.slotWrapper("minimap"));

        // Interfaces and their named components.
        assertEquals(1466, b.interfaceId("skills"));
        assertEquals(4, b.component("skills", "current_level"));
        assertEquals(5, b.component("skills", "base_level"));
        assertEquals(7, b.component("skills", "cells"));
        assertEquals(9, b.component("skills", "bottom_bar"));
        assertEquals(11, b.component("skills", "total_level"));
        assertEquals(12, b.component("skills", "combat_level"));
        assertEquals(1430, b.interfaceId("action_bar"));
        assertEquals(7, b.component("action_bar", "hp_bar"));
        assertEquals(14, b.component("action_bar", "prayer_bar"));
        assertEquals(20, b.component("action_bar", "summoning_bar"));
        assertEquals(54, b.component("action_bar", "auto_retaliate_icon"));
        assertEquals(55, b.component("action_bar", "adrenaline_bar"));
        assertEquals(57, b.component("action_bar", "auto_retaliate_button"));
        // 950 cache icon19 onLoad2304 names run15, bar18 and percentage20.
        assertEquals(18, b.component("minimap", "energy_bar"));
        assertEquals(19, b.component("minimap", "run_orb_icon"));
        assertEquals(15, b.component("minimap", "run_orb"));
        assertEquals(16, b.component("minimap", "run_orb_ring"));
        assertEquals(20, b.component("minimap", "energy_text"));

        // Vars, with the base varp and bit range the 950 cache decodes.
        // hitpoints is the one binding the 947->950 port had to re-derive rather than
        // re-pin: 950 script 8122 reads varp 13537 where the 947 build read varbit 1668,
        // and every one of the eleven scripts that read 1668 on 947 reads 13537 on 950.
        assertTrue("hitpoints is a varp on 950, not a varbit", b.var("hitpoints").isVarp());
        assertEquals(13537, b.var("hitpoints").id);
        assertEquals("a varp declares no base varp of its own", -1, b.var("hitpoints").varp);
        assertEquals(-1, b.var("hitpoints").bitWidth());
        assertVarbit(b, "prayer_points", 16736, 3274, 0, 14, 32767);
        assertVarbit(b, "summoning_points", 41524, 8040, 0, 14, 32767);
        assertVarbit(b, "virtual_levels", 19007, 458, 30, 30, 1);
        assertVarbit(b, "interface_mode", 27169, 3680, 21, 21, 1);
        assertVarbit(b, "excalibur_prioritize_wield", 54934, 2180, 4, 4, 1);
        assertVarbit(b, "legacy_combat_mode", 27168, 3680, 20, 20, 1);
        assertVarbit(b, "interface_skin", 22875, 3814, 5, 11, 127);
        assertTrue(b.var("adrenaline").isVarp());
        assertEquals(679, b.var("adrenaline").id);
        assertEquals(1000, b.var("adrenaline").maxValue);
        assertEquals(463, b.var("run_toggle").id);
        assertEquals(4, b.var("run_toggle").maxValue);
        assertEquals(462, b.var("auto_retaliate").id);
        assertEquals(1, b.var("auto_retaliate").maxValue);
        assertEquals(-1, b.var("run_toggle").varp); // only varbits carry a base varp

        // Pinned readers named by the evidence.
        assertEquals(8488, b.script("skills_tab_build"));
        assertEquals(8489, b.script("skills_cell_build"));
        assertEquals(1522, b.script("skills_bottom_bar"));
        assertEquals(11849, b.script("skills_level_from_xp"));
        assertEquals(2141, b.script("skills_slot_table"));
        assertEquals(8391, b.script("skills_slot_install"));
        assertEquals(8122, b.script("orb_hp_update"));
        assertEquals(8123, b.script("orb_prayer_update"));
        assertEquals(8124, b.script("orb_summoning_update"));
        assertEquals(8125, b.script("orb_adrenaline_update"));
        assertEquals(1315, b.script("run_orb_init"));
        assertEquals(1741, b.script("run_orb_redraw"));
        assertEquals(2306, b.script("run_energy_bar"));
        assertEquals(8129, b.script("auto_retaliate_toggle"));

        // CANDIDATE rows stay out of the table until a live test settles them.
        for (String name : b.interfaceNames()) assertNotEquals(320, b.iface(name).id);
        for (String name : b.slotNames()) {
            int key = b.slot(name).enumKey;
            assertNotEquals("XP tracker slot 1015 is CANDIDATE", 1015, key);

        }
        for (String name : b.varNames()) assertNotEquals("run-click gate varc 1413 is CANDIDATE", 1413, b.var(name).id);

        // Every M3 id passes the allow-list resolver; a neighbouring one does not.
        Native950Bindings.Resolver allow = b.allowListResolver();
        assertEquals(1213, allow.interfaceId(1213));
        assertEquals(ROOT << 16 | 667, b.slotAttach("xp_popups"));
        assertEquals(ROOT << 16 | 665, b.slotWrapper("xp_popups"));
        assertEquals(635, allow.componentId(ROOT, 635));
        assertEquals(636, allow.componentId(ROOT, 636));
        assertEquals(228, allow.varbit(228));
        assertEquals(1466, allow.interfaceId(1466));
        assertEquals(1430, allow.interfaceId(1430));
        assertEquals(7, allow.componentId(1430, 7));
        assertEquals(-1, allow.componentId(1430, 8));
        assertEquals(18, allow.componentId(1465, 18));
        assertEquals(-1, allow.componentId(1465, 14));
        assertEquals(13537, allow.varp(13537));
        assertEquals("varbit 1668 exists on 950 but means something else now", -1, allow.varbit(1668));
        assertEquals(16736, allow.varbit(16736));
        assertEquals(41524, allow.varbit(41524));
        assertEquals(19007, allow.varbit(19007));
        assertEquals(463, allow.varp(463));
        assertEquals(462, allow.varp(462));
        assertEquals(679, allow.varp(679));
        // The equipment bonus varps M3 parked "for M13 (equipment stats panel), which must verify
        // the encoding against 8461/8463/8465 before binding them" are bound as of r4/uidrops:
        // those three scripts draw interface 1463 (the 950 Equipment Stats screen) and print a
        // literal label beside each one. The 1559:25 branch M3 saw is the opponent-comparison
        // column and reads a different varp set (4973..4981), not these.
        for (int varp : new int[] {711, 712, 713, 714, 715, 716, 717, 718, 3561, 3562, 3563, 3596})
            assertEquals("equipment bonus varp " + varp + " must resolve", varp, allow.varp(varp));
        // The prayer stat-change panel that client script 5808 draws.
        for (int varp : new int[] {1029, 1030, 1031, 1032, 1033, 1034, 1035, 11306, 11307})
            assertEquals("prayer boost varp " + varp + " must resolve", varp, allow.varp(varp));
        assertEquals("prayer drain varbit must resolve", 38915, allow.varbit(38915));
        assertEquals("the centred message box script must resolve", 1211, allow.script(1211));
        assertEquals("the buff-bar toggle script must resolve", 10624, allow.script(10624));
        // Still refused, each for the reason recorded in reports/r4-uidrops-drop-table.tsv:
        // 150/1364/8862 crashed NXT, 620 is a reassigned id, 6992/7808/8178's effects are not
        // established, and 2360 has no reader anywhere in the 950 cache.
        for (int script : new int[] {150, 1364, 8862, 6992, 7808, 8178})
            assertEquals("script " + script + " is refused, not bound", -1, allow.script(script));
        assertEquals("interface 620 is a 950 cutscene-skip overlay, not the shop grid", -1, allow.interfaceId(620));
        assertEquals("varcstr 2360 has no reader in the 950 cache", -1, allow.varc(2360));
        // The varcs M3 deliberately retired (notes/M3-bindings.md section 3) must stay unbound.
        for (int varc : new int[] {779, 2911, 5886, 5896, 5906})
            assertEquals("bonus varc " + varc + " is retired, not bound", -1, allow.varc(varc));
        assertEquals("no varc is declared yet, so every varc is rejected", -1, allow.varc(5));
        assertTrue(allow.unmatched("varc") > 0);
    }

    private static void assertVarbit(Native950Bindings b, String name, int id, int varp, int lo, int hi, int max) {
        Native950Bindings.Var v = b.var(name);
        assertTrue(name + " must be a varbit", v.isVarbit());
        assertEquals(id, v.id);
        assertEquals(varp, v.varp);
        assertEquals(lo, v.startBit);
        assertEquals(hi, v.endBit);
        assertEquals(hi - lo + 1, v.bitWidth());
        assertEquals(max, v.maxValue);
    }

    /**
     * A varbit that moved onto a different varp, or onto a different bit range, must
     * reject the whole table: writing the declared bits of the wrong varp would
     * silently corrupt an unrelated player variable rather than fail.
     */
    @Test public void aVarbitThatMovedVarpOrBitRangeRejectsTheWholeTable() throws Exception {
        String json = table();
        // This is the check that caught the real one. On the 947 table hitpoints was
        // varbit 1668 on varp 659; the 950 cache decodes 1668 as varp 13489 bits 15..22,
        // so the table was rejected instead of writing life points into eight bits of an
        // unrelated varp. Re-run here against a varbit that is still bound.
        FakeCache cache = FakeCache.fromTable(json);
        cache.varbits.put(41524, new int[] {8041, 0, 14});
        String message = rejection(json, cache);
        assertTrue(message, message.contains("varbit summoning_points (41524) declares base varp 8040 but the 950 cache decodes varp 8041"));

        cache = FakeCache.fromTable(json);
        cache.varbits.put(16736, new int[] {3274, 1, 15});
        message = rejection(json, cache);
        assertTrue(message, message.contains("varbit prayer_points (16736) declares bits 0..14 but the 950 cache decodes 1..15"));

        // The width check, which is what made the hitpoints move impossible to paper over:
        // a 15-bit maximum does not fit the eight bits 1668 now occupies.
        cache = FakeCache.fromTable(json);
        cache.varbits.put(16736, new int[] {3274, 15, 22});
        message = rejection(json, cache);
        assertTrue(message, message.contains("varbit prayer_points (16736) is 8 bit(s) wide in the 950 cache; maxValue 32767 does not fit"));

        // A varbit with no declared base varp at all is a table bug, not a silent pass.
        JsonObject withoutRange = JsonParser.parseString(json).getAsJsonObject();
        JsonObject virtualLevels = withoutRange.getAsJsonObject("vars").getAsJsonObject("virtual_levels");
        assertEquals(458, virtualLevels.get("varp").getAsInt());
        assertEquals("30..30", virtualLevels.get("bits").getAsString());
        virtualLevels.remove("varp");
        virtualLevels.remove("bits");
        String stripped = withoutRange.toString();
        message = rejection(stripped, FakeCache.fromTable(json));
        assertTrue(message, message.contains("varbit virtual_levels (19007) must declare its bit range"));
        assertTrue(message, message.contains("varbit virtual_levels (19007) must declare the base varp"));
    }

    /** The M3 component pins and component ranges reject the same way the bank ones do. */
    @Test public void m3ComponentPinsAndRangesRejectTheWholeTable() throws Exception {
        String json = table();
        String hpPin = "beed8d642f8209c08a1002715ba48be7568321863cc1e737482107176ac97709"; // 1430:7, 950 pin
        assertTrue(json.contains(hpPin));
        String message = rejection(json.replace(hpPin, "0eed8d642f8209c08a1002715ba48be7568321863cc1e737482107176ac97709"),
                FakeCache.fromTable(json));
        assertTrue(message, message.contains("interface action_bar (1430) component 7 changed"));
        assertTrue(message, message.contains("re-verify"));

        String skillsPin = "6933909c87c4008b08f0e09118316d6b76b8e80a875dfe4eec95f515f0d0a5fa"; // 1466 file 0
        assertTrue(json.contains(skillsPin));
        message = rejection(json.replace(skillsPin, "1933909c87c4008b08f0e09118316d6b76b8e80a875dfe4eec95f515f0d0a5fa"),
                FakeCache.fromTable(json));
        assertTrue(message, message.contains("interface skills (1466) file 0 changed"));

        // A component index past the group's file count is a layout change.
        assertTrue(json.contains("\"combat_level\": 12"));
        message = rejection(json.replace("\"combat_level\": 12", "\"combat_level\": 15"), FakeCache.fromTable(json));
        assertTrue(message, message.contains("interface skills (1466) component combat_level = 15 is outside the 950 cache's 15 components"));
        // 1430 grew from 269 to 271 files in the 950 recompile, so the out-of-range index
        // this test uses had to move with it -- 269 is a real component on 950.
        message = rejection(json.replace("\"auto_retaliate_button\": 57", "\"auto_retaliate_button\": 271"), FakeCache.fromTable(json));
        assertTrue(message, message.contains("interface action_bar (1430) component auto_retaliate_button = 271 is outside the 950 cache's 271 components"));

        // A slot whose struct resolves somewhere else than the verified hash.
        FakeCache cache = FakeCache.fromTable(json);
        cache.structParams.put("21293:3503", ROOT << 16 | 300);
        message = rejection(json, cache);
        assertTrue(message, message.contains("slot skills resolved wrapper 1477:300 but the verified binding is 1477:299"));
        cache = FakeCache.fromTable(json);
        cache.enumValues.remove(1003);
        assertTrue(rejection(json, cache).contains("enum 7716 has no key 1003"));
    }

    @Test public void modifiedScriptHashRejectsTheWholeTable() throws Exception {
        String json = table();
        FakeCache cache = FakeCache.fromTable(json);
        String pin = "8c1dd80480365074a78744de4ca397bb7d809936b0b87811dab26b9398705ac1"; // chat_init 1362, 950 pin
        assertTrue(json.contains(pin));
        String message = rejection(json.replace(pin, "9c1dd80480365074a78744de4ca397bb7d809936b0b87811dab26b9398705ac1"), cache);
        assertTrue(message, message.contains("script chat_init (1362) changed"));
        assertTrue(message, message.contains("re-verify"));
        String interfacePin = "0693acb772e6db8cd24787c393e3831316d21614b7cae484b1e8aea0c0547ecd"; // bank 517 file 0
        message = rejection(json.replace(interfacePin, "1693acb772e6db8cd24787c393e3831316d21614b7cae484b1e8aea0c0547ecd"), cache);
        assertTrue(message, message.contains("interface bank (517) file 0 changed"));
    }

    @Test public void outOfRangeComponentRejectsTheWholeTable() throws Exception {
        String json = table();
        FakeCache cache = FakeCache.fromTable(json);
        assertTrue(json.contains("\"close\": 317"));
        String message = rejection(json.replace("\"close\": 317", "\"close\": 341"), cache);
        assertTrue(message, message.contains("interface bank (517) component close = 341 is outside the 950 cache's 341 components"));
        // A smaller cache group than the table needs is a layout change, not a lookup miss.
        cache.interfaceCounts.put(1473, 22);
        message = rejection(json, cache);
        assertTrue(message, message.contains("interface backpack (1473) has 22 components"));
    }

    @Test public void slotResolutionMustBeAFullRootHashNotAMaskedComponent() throws Exception {
        String json = table();
        FakeCache cache = FakeCache.fromTable(json);
        cache.structParams.put("21285:3505", 103); // what the legacy & 0xfff resolver would keep
        String message = rejection(json, cache);
        assertTrue(message, message.contains("slot backpack: struct 21285 param 3505 = 103 is not a component of root 1477"));
        cache = FakeCache.fromTable(json);
        cache.structParams.put("21308:3505", -1);
        assertTrue(rejection(json, cache).contains("slot bank: struct 21308 param 3505 = -1"));
        cache = FakeCache.fromTable(json);
        cache.structParams.put("29115:3505", ROOT << 16 | 116);
        message = rejection(json, cache);
        assertTrue(message, message.contains("slot worn_equipment resolved attach 1477:116 but the verified binding is 1477:115"));
        cache = FakeCache.fromTable(json);
        cache.enumValues.remove(1017);
        assertTrue(rejection(json, cache).contains("enum 7716 has no key 1017"));
    }

    @Test public void absentInterfacesVarbitWidthsAndMissingGroupsAreChecked() throws Exception {
        String json = table();
        FakeCache cache = FakeCache.fromTable(json);
        cache.interfaceCounts.put(1607, 10);
        assertTrue(rejection(json, cache).contains("interface 1607 is listed as absent but exists"));
        // The reassigned list is checked the other way round: the group must be there.
        // This is what stops 1530 from being quietly downgraded back to "absent" once the
        // group really exists, and it is the failure the 947 table produced on 950.
        cache = FakeCache.fromTable(json);
        cache.interfaceCounts.remove(1530);
        assertTrue(rejection(json, cache).contains("interface 1530 is listed as reassigned (invention_910) but is absent from index 3"));
        cache = FakeCache.fromTable(json);
        cache.interfaceCounts.put(1530, 8);
        assertTrue(rejection(json, cache).contains("reassigned interface invention_910 (1530) has 8 components in the 950 cache, table pins 7"));
        cache = FakeCache.fromTable(json);
        cache.hashes.put(FakeCache.key(3, 1530, 0), "f60d0263599cb980aba2c2c2c9af1828a22816b01e64518a9e3b654115c0b259");
        assertTrue(rejection(json, cache).contains("reassigned interface invention_910 (1530) file 0 changed"));
        cache = FakeCache.fromTable(json);
        cache.varbits.put(45189, new int[] {8970, 0, 1});
        assertTrue(rejection(json, cache).contains("varbit bank_quantity (45189) is 2 bit(s) wide"));
        cache = FakeCache.fromTable(json);
        cache.varbits.remove(18797);
        assertTrue(rejection(json, cache).contains("varbit chat_all_filter (18797) is absent from 2/69"));
        cache = FakeCache.fromTable(json);
        cache.interfaceCounts.remove(137);
        assertTrue(rejection(json, cache).contains("interface all_chat (137) is absent from index 3"));
        cache = FakeCache.fromTable(json);
        cache.hashes.remove(FakeCache.key(12, 8471, 0));
        assertTrue(rejection(json, cache).contains("script equipment_layout (8471) is absent from index 12"));
        cache = FakeCache.fromTable(json);
        cache.hashes.put(FakeCache.key(12, 8471, 0), "ffcd128ff71cfbc1a2456d886b62049bc37669d0cc64933150b90997c63fc4ce");
        assertTrue(rejection(json, cache).contains("script equipment_layout (8471) changed"));
    }

    @Test public void unverifiedPacketMarksTheOpUnavailableInsteadOfInventingAnOpcode() throws Exception {
        String json = table();
        JsonObject changed = JsonParser.parseString(json).getAsJsonObject();
        JsonObject rootOp = changed.getAsJsonObject("ops").getAsJsonObject("bootstrap.root");
        assertEquals(1, rootOp.getAsJsonArray("steps").size());
        assertEquals("IF_OPENTOP", rootOp.getAsJsonArray("packets_required").get(0).getAsString());
        rootOp.getAsJsonArray("packets_required").add("IF_SETNPCHEAD");
        JsonObject extra = new JsonObject();
        extra.addProperty("packet", "IF_SETNPCHEAD");
        extra.addProperty("component", "all_chat.history");
        rootOp.getAsJsonArray("steps").add(extra);
        String patched = changed.toString();
        assertNotEquals(json, patched);
        Native950Bindings b = load(patched, FakeCache.fromTable(json));
        Native950Bindings.Op op = b.ops("bootstrap.root");
        assertFalse(op.available);
        assertEquals(java.util.Collections.singletonList("IF_SETNPCHEAD"), op.missingPackets);
        assertEquals(2, op.steps.size());
        assertTrue(b.ops("bank.open").available);
        // A step whose packet is not declared in packets_required is a table bug.
        JsonObject undeclaredTable = JsonParser.parseString(json).getAsJsonObject();
        JsonObject undeclaredStep = new JsonObject();
        undeclaredStep.addProperty("packet", "IF_SETHIDE");
        undeclaredStep.addProperty("component", "slot:bank.wrapper");
        undeclaredStep.addProperty("hidden", true);
        undeclaredTable.getAsJsonObject("ops").getAsJsonObject("bootstrap.root").getAsJsonArray("steps").add(undeclaredStep);
        String undeclared = undeclaredTable.toString();
        assertTrue(rejection(undeclared, FakeCache.fromTable(json)).contains("uses IF_SETHIDE which packets_required does not list"));
        String badReference = json.replace("\"component\": \"bank.close\"", "\"component\": \"bank.frame\"");
        assertTrue(rejection(badReference, FakeCache.fromTable(json)).contains("unknown 950 component binding 'bank.frame'"));
    }

    @Test public void resolverPassesKnownIdsAndCountsEveryAbsentOne() throws Exception {
        String json = table();
        Native950Bindings b = load(json, FakeCache.fromTable(json));
        assertEquals(new HashSet<Integer>(java.util.Arrays.asList(1578, 1607, 1628, 1680, 1929)), b.absentInterfaceIds());
        assertEquals(java.util.Collections.singleton(1530), b.reassignedInterfaceIds());
        assertEquals(6, b.blockedInterfaceIds().size());
        Native950Bindings.Resolver r = b.resolver();
        for (int id : ABSENT) assertEquals(-1, r.interfaceId(id));
        // 1530 has a group in this cache, so only the reassigned declaration stops the
        // permissive resolver from waving it through on "the cache holds it".
        for (int id : REASSIGNED) assertEquals(-1, r.interfaceId(id));
        assertEquals(6, r.unmatched("interface"));
        assertEquals(517, r.interfaceId(517));
        assertEquals(1466, r.interfaceId(1466));
        assertEquals(-1, r.interfaceId(1200));
        assertEquals(5, r.componentId(1473, 5));
        assertEquals(22, r.componentId(1473, 22));
        assertEquals(-1, r.componentId(1473, 23));
        assertEquals(-1, r.componentId(1607, 0));
        assertEquals(8971, r.varp(8971));
        assertEquals("hitpoints is a varp on 950", 13537, r.varp(13537));
        assertEquals(13542, r.varp(13542));
        assertEquals(-1, r.varp(13543));
        assertEquals(45189, r.varbit(45189));
        assertEquals(-1, r.varbit(1));
        assertEquals(1362, r.script(1362));
        assertEquals(-1, r.script(19999));
        assertEquals(94, r.container(94));
        assertEquals(-1, r.container(96));
        assertEquals(1, r.unmatched("component"));
        assertEquals(1, r.unmatched("varp"));
        assertEquals(1, r.unmatched("script"));
        assertEquals(13, r.unmatched());
        assertTrue(r.report().contains("interface=8"));
        // repeated misses keep counting, log once
        for (int id : ABSENT) assertEquals(-1, r.interfaceId(id));
        for (int id : REASSIGNED) assertEquals(-1, r.interfaceId(id));
        assertEquals(14, r.unmatched("interface"));
        assertEquals(19, r.unmatched());
    }

    @Test public void tryLoadIsNullWithoutTheFlatCache() {
        assertFalse(Cache.isFlatReadOnly());
        assertNull(Native950Bindings.tryLoad());
    }

    @Test public void varBitManagerAndVarsManagerShareOneCacheAndOneForceRule() {
        EmbeddedChannel channel = new EmbeddedChannel();
        try {
            Player player = Player.createNative950("varsprobe", new WorldTile(3217, 3258, 0), channel);
            VarBitDefinitions.define(777001, 1234, 4, 7);
            VarsManager vars = player.getVarsManager();
            assertEquals(VarsManager.LEGACY_CAPACITY, vars.size()); // no flat cache in tests
            final List<int[]> sent = new ArrayList<int[]>();
            VarBitManager vbm = new VarBitManager(player);
            assertTrue(vbm.sendVarBit(777001, 5));
            assertEquals(1, vars.nativeUnsentVarps()); // no sink yet: cached and counted, never sent blind
            vars.setNativeVarpSink(new VarsManager.VarpSink() {
                @Override public void varp(int id, int value) { sent.add(new int[] { id, value }); }
            });
            assertEquals(5, vbm.getBitValue(777001));
            assertEquals(5, vars.getBitValue(777001));
            assertEquals(5 << 4, vars.getValue(1234));
            assertEquals(vars.getValue(1234), vbm.getValue(1234));
            assertFalse(vbm.sendVarBit(777001, 5)); // unchanged: nothing sent
            assertTrue(sent.isEmpty());
            vbm.forceSendVar(1234, 5 << 4); // the historic no-op now really sends
            assertEquals(1, sent.size());
            assertEquals(1234, sent.get(0)[0]);
            assertEquals(80, sent.get(0)[1]);
            vbm.sendVarBit(777001, 9);
            assertEquals(9, vars.getBitValue(777001));
            assertEquals(2, sent.size());
            assertEquals(9 << 4, sent.get(1)[1]);
            vars.sendVarBit(777001, 3);
            assertEquals(3, vbm.getBitValue(777001));
            assertEquals(3, sent.size());
            vbm.forceSendVarBit(777001, 3); // force pushes even when unchanged
            assertEquals(4, sent.size());
            vbm.sendVarBit(777001, 16); // above the 4-bit mask: legacy rule zeroes it
            assertEquals(0, vbm.getBitValue(777001));
            vars.sendVar(20000, 1); // outside the legacy range: dropped and counted
            assertEquals(1, vars.droppedWrites());
            assertEquals(0, vars.getValue(20000));
        } finally { channel.finishAndReleaseAll(); }
    }

    /**
     * A varbit id with no file in 2/69 (the flat getter installs the same marker via
     * defineAbsent) must never decode to {varp 0, bit 0}: the write is dropped, counted
     * and nothing reaches the native VARP_LARGE sink.
     */
    @Test public void absentVarbitIsDroppedAndCountedInsteadOfWritingVarpZero() {
        EmbeddedChannel channel = new EmbeddedChannel();
        try {
            Player player = Player.createNative950("absentvarbit", new WorldTile(3217, 3258, 0), channel);
            VarBitDefinitions marker = VarBitDefinitions.defineAbsent(777002);
            assertTrue(marker.isAbsent());
            assertEquals(VarBitDefinitions.ABSENT_BASE_VAR, marker.baseVar);
            assertSame("the marker is cached like any definition", marker, VarBitDefinitions.getClientVarpBitDefinitions(777002));
            assertSame("a second registration keeps the first marker", marker, VarBitDefinitions.defineAbsent(777002));
            assertTrue(VarBitDefinitions.absentCount() >= 1);
            VarsManager vars = player.getVarsManager();
            final List<int[]> sent = new ArrayList<int[]>();
            vars.setNativeVarpSink(new VarsManager.VarpSink() {
                @Override public void varp(int id, int value) { sent.add(new int[] { id, value }); }
            });
            long droppedBefore = vars.droppedWrites();
            assertFalse(vars.updateVarBit(777002, 1, true, true));
            assertFalse(new VarBitManager(player).sendVarBit(777002, 1));
            assertEquals(droppedBefore + 2, vars.droppedWrites());
            assertTrue("nothing may reach the sink", sent.isEmpty());
            assertEquals("varp 0 is untouched", 0, vars.getValue(0));
            assertEquals(0, vars.getBitValue(777002));
            assertEquals(0, vars.nativeUnsentVarps());
        } finally { channel.finishAndReleaseAll(); }
    }
}

