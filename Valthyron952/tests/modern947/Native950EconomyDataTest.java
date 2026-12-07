package com.rs.game.player.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.BeforeClass;
import org.junit.Test;

import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

import static org.junit.Assert.*;

/**
 * Round 6 (economy) data, checked without a cache: the shipped store rows against the Convert-only list
 * and the retail container stock lists (both measured from the 950 cache and committed under reports/),
 * the free-sample and withheld tables, the pins, the examine table and the guide prices.
 */
public class Native950EconomyDataTest {

    private static final Map<Integer, JsonObject> stores = new HashMap<Integer, JsonObject>();
    private static final Set<Integer> routed = new HashSet<Integer>();
    private static final Set<Integer> convert = new HashSet<Integer>();
    private static final Map<Integer, List<int[]>> containers = new HashMap<Integer, List<int[]>>();

    private static List<String> lines(String path) throws Exception {
        List<String> out = new ArrayList<String>();
        for (String line : Files.readAllLines(Paths.get(path), StandardCharsets.UTF_8)) if (!line.isEmpty() && !line.startsWith("#")) out.add(line);
        return out;
    }

    @BeforeClass
    public static void load() throws Exception {
        String data = System.getProperty("valthyron952.data", "data");
        try (InputStreamReader in = new InputStreamReader(new FileInputStream(data + "/items/shops.json"), StandardCharsets.UTF_8)) {
            for (JsonElement e : new JsonParser().parse(in).getAsJsonArray()) stores.put(e.getAsJsonObject().get("shopId").getAsInt(), e.getAsJsonObject());
        }
        try (InputStreamReader in = new InputStreamReader(new FileInputStream("resources/native950/shops-950.json"), StandardCharsets.UTF_8)) {
            for (JsonElement e : new JsonParser().parse(in).getAsJsonArray()) routed.add(e.getAsJsonObject().get("shopId").getAsInt());
        }
        for (String line : lines("reports/r6-economy-convert-ids-950.tsv")) convert.add(Integer.parseInt(line.split("\t")[0]));
        for (String line : lines("reports/r6-economy-inv-stock-950.tsv")) {
            String[] c = line.split("\t");
            List<int[]> stock = new ArrayList<int[]>();
            for (String s : c[2].split(" ")) { String[] p = s.split(":"); stock.add(new int[]{Integer.parseInt(p[0]), Integer.parseInt(p[1])}); }
            containers.put(Integer.parseInt(c[0]), stock);
        }
    }

    private static Set<Integer> ids(JsonObject store) {
        Set<Integer> out = new HashSet<Integer>();
        for (JsonElement e : store.getAsJsonArray("items")) out.add(e.getAsJsonObject().get("id").getAsInt());
        return out;
    }

    @Test
    public void theMeasuredListsAreWhole() {
        assertEquals("710 Convert-only ids in the 950 cache", 710, convert.size());
        assertTrue(convert.contains(1127));
        assertFalse(convert.contains(45543));
        assertEquals("539 containers carry a stock list", 539, containers.size());
        for (List<int[]> stock : containers.values()) for (int[] row : stock) assertFalse("no retail container stocks a Convert-only id", convert.contains(row[0]));
    }

    @Test
    public void noRoutedStoreStocksAConvertOnlyIdOrAFreeRowOrAForkHandle() {
        int rows = 0;
        for (int id : routed) {
            JsonObject store = stores.get(id);
            for (JsonElement e : store.getAsJsonArray("items")) {
                JsonObject row = e.getAsJsonObject();
                rows++;
                assertFalse(store.get("name").getAsString() + " stocks Convert-only " + row.get("id"), convert.contains(row.get("id").getAsInt()));
                assertNotEquals(store.get("name").getAsString() + " still sells a wiki free row", 0, row.get("wikiSell").getAsInt());
                assertNotEquals("fork handles are a Buy 4 mechanic, not stock", 24170, row.get("id").getAsInt());
            }
        }
        // NPCSPAWNS3 fixes: + Fremennik Fishmonger (2196) and Island Fishmonger (2197), 23 wiki rows each.
        assertEquals(2421 + 46 + 13 + 15 + 12 + 11 + 8, rows); // Hank; SKILLS15 herblore: + Granny Rowan's Supplies (12 rows); SKILLS15 crafting: + the 11 Crafting Guild Supplies rows (store 2200); Fort Forinthry: Bill's 8 Construction Supplies rows
        // Oziach's Armour after the remap is exactly container 35's stock list.
        Set<Integer> oziach = ids(stores.get(2119));
        Set<Integer> retail = new HashSet<Integer>();
        for (int[] row : containers.get(35)) retail.add(row[0]);
        assertEquals(retail, oziach);
        assertTrue(oziach.contains(45543));
    }

    @Test
    public void everyFreeSampleTableRowIsItsRetailContainer() throws Exception {
        Map<Integer, List<int[]>> byStore = new HashMap<Integer, List<int[]>>();
        Map<Integer, Integer> containerOf = new HashMap<Integer, Integer>();
        for (String line : lines("resources/native950/shop-free-samples-950.tsv")) {
            String[] c = line.split("\t");
            int store = Integer.parseInt(c[0]), container = Integer.parseInt(c[1]);
            assertTrue("sample store " + store + " is routed", routed.contains(store));
            assertEquals(c[6], stores.get(store).get("name").getAsString());
            Integer before = containerOf.put(store, container);
            assertTrue("one container per store", before == null || before == container);
            List<int[]> list = byStore.get(store);
            if (list == null) byStore.put(store, list = new ArrayList<int[]>());
            list.add(new int[]{Integer.parseInt(c[3]), Integer.parseInt(c[4])});
            assertFalse(convert.contains(Integer.parseInt(c[3])));
        }
        assertEquals(18, byStore.size());
        int rows = 0;
        for (Map.Entry<Integer, List<int[]>> e : byStore.entrySet()) {
            List<int[]> retail = containers.get(containerOf.get(e.getKey()));
            assertNotNull("container " + containerOf.get(e.getKey()) + " has a stock list", retail);
            assertEquals("store " + e.getKey() + " lists exactly its container's stock", retail.size(), e.getValue().size());
            for (int i = 0; i < retail.size(); i++) {
                assertArrayEquals("store " + e.getKey() + " row " + i, retail.get(i), e.getValue().get(i));
                rows++;
            }
        }
        assertEquals(55, rows);
        assertEquals(553, (int) containerOf.get(2100));
    }

    @Test
    public void withheldRowsAreNotStocked() throws Exception {
        int rows = 0;
        for (String line : lines("resources/native950/shop-withheld-950.tsv")) {
            String[] c = line.split("\t");
            assertEquals(9, c.length);
            int store = Integer.parseInt(c[0]), item = Integer.parseInt(c[1]);
            assertTrue(routed.contains(store));
            assertFalse(c[7] + " stocks withheld " + item, ids(stores.get(store)).contains(item));
            assertTrue("cache value 0 or 1", Integer.parseInt(c[4]) <= 1);
            assertTrue("wiki price at least ten times the client's", Long.parseLong(c[6]) >= 10L * Integer.parseInt(c[5]));
            assertFalse("a named reason", c[8].trim().isEmpty());
            rows++;
        }
        assertEquals(27, rows);
    }

    @Test
    public void pinsCoverEveryRoutedItemAndEveryResource() throws Exception {
        Properties earlier = new Properties(), economy = new Properties();
        for (String file : new String[]{"shops-batch2-950.properties", "shopsfix-950.properties", "shops3-950.properties"})
            try (FileInputStream in = new FileInputStream("resources/native950/" + file)) { earlier.load(in); }
        try (FileInputStream in = new FileInputStream("resources/native950/economy-950.properties")) { economy.load(in); }
        for (String key : economy.stringPropertyNames()) assertFalse("economy pin repeats an earlier one: " + key, earlier.containsKey(key));
        for (int id : routed) for (int item : ids(stores.get(id))) {
            String key = "19." + (item >>> 8) + "." + (item & 255);
            assertTrue("item " + item + " is pinned", earlier.containsKey(key) || economy.containsKey(key));
        }
        for (String name : new String[]{"shop-free-samples-950.tsv", "shop-withheld-950.tsv", "item-examines-950.tsv", "ge-guide-prices-950.tsv"}) {
            byte[] raw = Files.readAllBytes(Paths.get("resources/native950/" + name));
            assertEquals("resource pin of " + name, economy.getProperty("resource." + name), Native950ShopEconomy.sha256(raw));
        }
        for (int container : new int[]{553, 554, 555, 556, 557}) assertTrue(economy.containsKey("2.5." + container));
        assertTrue(economy.containsKey("3.1265.14"));
    }

    @Test
    public void theWikiTablesLoadThroughTheirPins() {
        assertEquals(7323, Native950GuidePrices.size());
        assertEquals(31116L, Native950GuidePrices.price(45543));
        assertEquals(100, Native950GuidePrices.limit(45543));
        assertEquals(214_000_000_000L, Native950GuidePrices.price(962));
        assertEquals(-1L, Native950GuidePrices.price(1127));
        assertEquals("22 September 2026 12:41:51 (UTC)", Native950GuidePrices.stamp());
        assertEquals("A rune platebody.", Native950ItemExamines.byId(45543));
        assertEquals("A rune platebody.", Native950ItemExamines.byId(1127));
        assertEquals("Short but pointy.", Native950ItemExamines.byId(1205));
        assertTrue(Native950ItemExamines.size() > 36000);
        for (String text : Native950ItemExamines.table().values()) {
            assertFalse("markup in " + text, text.contains("<") || text.contains("[[") || text.contains("{{") || text.contains("''") || text.contains("\t"));
            for (char ch : text.toCharArray()) assertTrue("ISO-8859-1 only: " + text, ch < 256);
        }
        try { Native950ShopEconomy.pinnedResource("shops-950.json"); fail("an unpinned resource is refused"); } catch (IllegalStateException expected) { }
    }
}
