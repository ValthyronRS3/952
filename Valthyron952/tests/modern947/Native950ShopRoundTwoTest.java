package modern947;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.rs.game.player.client.Native950ShopShelves;
import org.junit.BeforeClass;
import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.FileInputStream;
import java.io.IOException;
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
 * Round 2 of roadmap #3: the wiki-id name map, the declared stock-grid limits, the daily-refresh
 * list and the saved shelf codec (feature tag 21) all agree with the shipped data. Pure file and
 * codec checks; no cache is loaded.
 */
public final class Native950ShopRoundTwoTest {

    private static final int FIRST = 2000, GRID = 40;
    private static JsonArray shops;
    private static final Map<Integer, JsonObject> byId = new HashMap<Integer, JsonObject>();
    private static final Set<Integer> stockedItems = new HashSet<Integer>();

    @BeforeClass
    public static void load() throws Exception {
        String data = System.getProperty("valthyron952.data", "data");
        try (InputStreamReader in = new InputStreamReader(new FileInputStream(data + "/items/shops.json"), StandardCharsets.UTF_8)) {
            shops = new JsonParser().parse(in).getAsJsonArray();
        }
        for (JsonElement element : shops) {
            JsonObject store = element.getAsJsonObject();
            byId.put(store.get("shopId").getAsInt(), store);
            if (store.get("shopId").getAsInt() < FIRST) continue;
            for (JsonElement item : store.getAsJsonArray("items")) stockedItems.add(item.getAsJsonObject().get("id").getAsInt());
        }
    }

    /** Item ids the overflow record says the stock grid cannot show. */
    private static Set<Integer> hiddenItems() throws Exception {
        Set<Integer> out = new HashSet<Integer>();
        for (String line : Files.readAllLines(Paths.get("reports/r2-shopsfix-stock-overflow.tsv"), StandardCharsets.UTF_8)) {
            if (line.startsWith("#") || line.startsWith("shopId")) continue;
            String[] cells = line.split("\t");
            if (cells.length >= 6) out.add(Integer.valueOf(cells[5]));
        }
        return out;
    }

    private static Properties properties(String path) throws Exception {
        Properties out = new Properties();
        try (FileInputStream in = new FileInputStream(path)) { out.load(in); }
        return out;
    }

    // ------------------------------------------------------------------ the 40-row grid

    @Test
    public void everyStoreAtTheGridLimitIsDeclared() throws Exception {
        Properties manifest = properties("resources/native950/shop-stock-overflow-950.properties");
        assertEquals(GRID, Integer.parseInt(manifest.getProperty("grid.slots")));
        int declared = 0, truncated = 0;
        for (Map.Entry<Integer, JsonObject> entry : byId.entrySet()) {
            int shopId = entry.getKey().intValue();
            if (shopId < FIRST) continue;
            JsonObject store = entry.getValue();
            int count = store.getAsJsonArray("items").size();
            boolean general = store.has("isGeneralStore") && store.get("isGeneralStore").getAsBoolean();
            int cap = general ? GRID - 1 : GRID;
            String name = store.get("name").getAsString();
            assertTrue(name + " ships " + count + " rows for a " + cap + "-row grid", count <= cap);
            String row = manifest.getProperty("store." + shopId);
            if (count == cap) {
                assertNotNull(name + " fills the grid but is not declared", row);
                String[] parts = row.split(",");
                assertEquals(name + " declared row count", count, Integer.parseInt(parts[0].trim()));
                assertTrue(name + " wiki row count", Integer.parseInt(parts[1].trim()) >= count);
                declared++;
                if (Integer.parseInt(parts[1].trim()) > count) truncated++;
            } else {
                assertNull(name + " does not fill the grid but is declared", row);
            }
        }
        assertEquals("stores filling the grid", 7, declared);
        assertEquals("of which the wiki has more rows for", 5, truncated);
        for (String key : manifest.stringPropertyNames())
            if (key.startsWith("store."))
                assertTrue(key + " names no shipped store", byId.containsKey(Integer.valueOf(key.substring(6))));
    }

    @Test
    public void everyHiddenRowIsNamed() throws Exception {
        Properties manifest = properties("resources/native950/shop-stock-overflow-950.properties");
        Map<Integer, Integer> counted = new HashMap<Integer, Integer>();
        // Round 6 (economy) remapped the Convert-only hidden ids and returned five Lowe's rows to the grid;
        // its report carries the hidden rows as they now stand (round 2's file is the historical record).
        List<String> lines = Files.readAllLines(Paths.get("reports/r6-economy-stock-overflow.tsv"), StandardCharsets.UTF_8);
        for (String line : lines) {
            if (line.startsWith("#") || line.startsWith("shopId")) continue;
            String[] cells = line.split("\t");
            if (cells.length < 7) continue;
            Integer shopId = Integer.valueOf(cells[0]);
            counted.put(shopId, Integer.valueOf((counted.containsKey(shopId) ? counted.get(shopId).intValue() : 0) + 1));
            assertTrue("hidden row names an item", Integer.parseInt(cells[5]) > 0);
            assertFalse("hidden row names its wiki item", cells[6].isEmpty());
        }
        for (String key : manifest.stringPropertyNames()) {
            if (!key.startsWith("store.")) continue;
            Integer shopId = Integer.valueOf(key.substring(6));
            String[] parts = manifest.getProperty(key).split(",");
            int hidden = Integer.parseInt(parts[1].trim()) - Integer.parseInt(parts[0].trim());
            int named = counted.containsKey(shopId) ? counted.get(shopId).intValue() : 0;
            assertEquals("store " + shopId + " names every hidden row", hidden, named);
        }
    }

    // ------------------------------------------------------------------ the wiki-id name map

    @Test
    public void everyMappedRowQualifiesItsCacheName() throws Exception {
        List<String> lines = Files.readAllLines(Paths.get("reports/r2-shopsfix-name-map.tsv"), StandardCharsets.UTF_8);
        int mapped = 0, unresolved = 0;
        boolean afterBreak = false;
        for (String line : lines) {
            if (line.startsWith("# still unresolved")) { afterBreak = true; continue; }
            if (line.isEmpty() || line.startsWith("#") || line.startsWith("page\t")) continue;
            String[] cells = line.split("\t");
            if (afterBreak) { unresolved++; assertTrue(line, cells[2].contains("not an item")); continue; }
            assertEquals(line, 4, cells.length);
            int id = Integer.parseInt(cells[2]);
            // A mapped row either reached a store's grid or is one of the rows the grid cannot show.
            assertTrue("mapped row " + cells[1] + " is neither stocked nor recorded as hidden",
                    stockedItems.contains(Integer.valueOf(id)) || hiddenItems().contains(Integer.valueOf(id)));
            assertTrue("wiki page " + cells[1] + " must qualify the 950 name " + cells[3],
                    cells[1].startsWith(cells[3] + " (") && cells[1].endsWith(")"));
            mapped++;
        }
        assertEquals("rows resolved through the page's own infobox_item id", 121, mapped);
        assertEquals("rows that name a title rather than an item", 12, unresolved);
    }

    // ------------------------------------------------------------------ daily refresh

    @Test
    public void dailyRefreshListIsStockedAndComplete() throws Exception {
        Properties manifest = properties("resources/native950/shop-daily-restock-950.properties");
        Set<String> names = new HashSet<String>();
        for (String key : manifest.stringPropertyNames()) {
            assertTrue(key, key.startsWith("item."));
            int id = Integer.parseInt(key.substring(5));
            assertTrue("daily row " + id + " is stocked by a routed store", stockedItems.contains(Integer.valueOf(id)));
            String name = manifest.getProperty(key);
            assertTrue("daily row " + id + " is a rune or broad arrowheads",
                    name.endsWith(" rune") || name.equals("Broad arrowheads"));
            assertTrue("duplicate daily row " + name, names.add(name));
        }
        assertEquals("the runes routed stores sell, plus broad arrowheads", 19, manifest.size());
        assertTrue(names.contains("Broad arrowheads"));
        for (String rune : new String[]{"Air rune", "Water rune", "Earth rune", "Fire rune", "Blood rune", "Soul rune",
                "Astral rune", "Spirit rune", "Bone rune", "Flesh rune", "Miasma rune"})
            assertTrue(rune + " missing from the daily list", names.contains(rune));
    }

    // ------------------------------------------------------------------ the saved shelf codec

    private static byte[] block(long savedAt, int[][] rows) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(bytes);
        out.writeByte(1);
        out.writeLong(savedAt);
        out.writeByte(1);
        out.writeShort(2001);
        out.writeByte(rows.length);
        for (int[] row : rows) { out.writeByte(row[0]); out.writeInt(row[1]); }
        out.writeByte(0);
        out.flush();
        return bytes.toByteArray();
    }

    @Test
    public void aWellFormedShelfBlockIsAccepted() throws Exception {
        Native950ShopShelves.validateSaved(block(1_000_000L, new int[][]{{0, 5}, {3, 0}, {9, 12}}));
    }

    @Test
    public void nullIsNotABlock() throws Exception {
        Native950ShopShelves.validateSaved(null);
    }

    @Test
    public void malformedShelfBlocksAreRefused() throws Exception {
        List<byte[]> bad = new ArrayList<byte[]>();
        byte[] version = block(1L, new int[][]{{0, 1}}); version[0] = 9; bad.add(version);
        bad.add(block(1L, new int[][]{{2, 1}, {2, 1}}));            // slots out of order
        bad.add(block(1L, new int[][]{{5, 1}, {1, 1}}));            // slots descending
        bad.add(block(1L, new int[][]{{0, -4}}));                   // negative stock
        byte[] trailing = block(1L, new int[][]{{0, 1}});
        byte[] longer = new byte[trailing.length + 1];
        System.arraycopy(trailing, 0, longer, 0, trailing.length);
        bad.add(longer);                                            // trailing byte
        // [0] version, [1..8] savedAt, [9] shelf count, [10..11] store key, [12] row count.
        byte[] tooMany = block(1L, new int[][]{{0, 1}}); tooMany[12] = (byte) (Native950ShopShelves.MAX_ROWS + 1);
        bad.add(tooMany);
        for (byte[] raw : bad) {
            try {
                Native950ShopShelves.validateSaved(raw);
                fail("accepted a malformed shelf block");
            } catch (IOException expected) {
                assertNotNull(expected.getMessage());
            }
        }
    }

    @Test
    public void theBlockStaysInsideTheFieldBudget() {
        assertTrue(Native950ShopShelves.MAX_BYTES <= 16384);
        assertEquals(21, Native950ShopShelves.TAG); // renumbered at merge: death2 took 20
        assertTrue(Native950ShopShelves.MAX_SHELVES > 0 && Native950ShopShelves.MAX_SHELVES <= 48);
    }
}
