package modern947;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.BeforeClass;
import org.junit.Test;

import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

import static org.junit.Assert.*;

/**
 * Round 3 of roadmap #3: the two 1265 currency codes bound this round, the per-store restock rules
 * the wiki states, and the round-3 pin file all agree with the shipped data. File checks and the
 * decoded CS2 evidence; no cache is loaded (the cache side is {@code tools/Shops3PinProbe.java} and
 * the acceptances). One test reflects on {@code Native950ShopRestock}'s store-key cache, which needs
 * no cache either.
 */
public final class Native950ShopRoundThreeTest {

    private static final int FIRST = 2000, GRID = 40, IRONMAN_OFFSET = 1000;
    private static JsonArray shops;
    private static final Map<Integer, JsonObject> byId = new HashMap<Integer, JsonObject>();

    /**
     * The 19 shops the wiki's "Shop" update history, Patch Notes (26 June 2017), says now "reset at
     * 00:00 game time", transcribed from the page. Ten of them are routed in this world; the test
     * requires the manifest to be exactly that intersection - no shop the wiki does not list, and no
     * routed shop the wiki does list left out.
     */
    private static final String[] WIKI_DAILY_STORES = {
        "Gerrant's Fishy Business", "Shantay Pass Shop", "Lumbridge Fishing Supplies", "Fremennik Fishmonger",
        "Etceteria Fish", "Island Fishmonger", "Fernahei's Fishing Hut", "Gift Shop", "Fishing Guild Shop",
        "Ava's Odds and Ends", "Slayer Equipment (Burthorpe)", "Slayer Equipment", "Contraband Yak Produce",
        "Ali's Discount Wares", "Baba Yaga's Magic Shop", "Magic Guild Store - Runes and Staves",
        "Void Knight Magic Store", "Lundail's Arena-side Rune Shop", "Tutab's Magical Market",
    };

    @BeforeClass
    public static void load() throws Exception {
        String data = System.getProperty("valthyron952.data", "data");
        try (InputStreamReader in = new InputStreamReader(new FileInputStream(data + "/items/shops.json"), StandardCharsets.UTF_8)) {
            shops = new JsonParser().parse(in).getAsJsonArray();
        }
        for (JsonElement element : shops) {
            JsonObject store = element.getAsJsonObject();
            byId.put(Integer.valueOf(store.get("shopId").getAsInt()), store);
        }
    }

    private static Properties properties(String path) throws Exception {
        Properties out = new Properties();
        try (FileInputStream in = new FileInputStream(path)) { out.load(in); }
        return out;
    }

    private static String name(JsonObject store) {
        return store.has("name") ? store.get("name").getAsString() : "";
    }

    private static String currency(JsonObject store) {
        return store.has("currency") ? store.get("currency").getAsString() : "GP";
    }

    // ------------------------------------------------------------------ per-store restock rules

    @Test
    public void perStoreRestockRulesNameRealStores() throws Exception {
        Properties manifest = properties("resources/native950/shop-store-restock-950.properties");
        Set<String> daily = new HashSet<String>(), shared = new HashSet<String>();
        for (String key : manifest.stringPropertyNames()) {
            if(key.startsWith("paced.")){
                assertEquals("paced.2199.43412",key);
                assertEquals("20,720|Lumbridge Fishing Supplies|Feather pack",manifest.getProperty(key));
                assertEquals("Lumbridge Fishing Supplies",name(byId.get(2199)));
                boolean found=false;
                for(JsonElement item:byId.get(2199).getAsJsonArray("items")){JsonObject row=item.getAsJsonObject();if(row.get("id").getAsInt()==43412){assertEquals(20,row.get("amount").getAsInt());found=true;}}
                assertTrue("paced rule requires its exact shipped item cap",found);
                continue;
            }
            assertTrue("unknown per-store restock key " + key, key.startsWith("daily.") || key.startsWith("shared."));
            int shopId = Integer.parseInt(key.substring(key.indexOf('.') + 1));
            JsonObject store = byId.get(Integer.valueOf(shopId));
            assertNotNull("per-store restock rule names store " + shopId + ", which is not shipped", store);
            assertEquals("store " + shopId + " is named differently in the shipped data",
                    manifest.getProperty(key).trim(), name(store));
            assertTrue("a rule may only name a harvested store: " + shopId, shopId >= FIRST);
            (key.startsWith("daily.") ? daily : shared).add(name(store));
        }
        assertEquals("the Milk Shop is the one shared-stock store (wiki: its stock is still shared)",
                new HashSet<String>(Arrays.asList("The Milk Shop")), shared);
        for (String shop : shared) assertFalse("a store cannot be both daily and shared: " + shop, daily.contains(shop));
        // NPCSPAWNS3 fixes: + Fremennik Fishmonger (Rellekka 1315) and Island Fishmonger (Miscellania 1393), routed to their own wiki stores.
        assertEquals("twelve of the wiki's nineteen 00:00 stores are routed here", 12, daily.size());
    }

    @Test
    public void dailyStoresAreExactlyTheRoutedPartOfTheWikiList() throws Exception {
        Properties manifest = properties("resources/native950/shop-store-restock-950.properties");
        Set<String> declared = new HashSet<String>();
        for (String key : manifest.stringPropertyNames())
            if (key.startsWith("daily.")) declared.add(manifest.getProperty(key).trim());
        Set<String> wiki = new HashSet<String>(Arrays.asList(WIKI_DAILY_STORES));
        assertEquals("the wiki's 26 June 2017 list has nineteen shops", 19, wiki.size());
        for (String shop : declared)
            assertTrue("declared daily store is not on the wiki's list: " + shop, wiki.contains(shop));
        // Every wiki shop that IS routed here must be declared.
        Set<String> routed = new HashSet<String>();
        for (JsonObject store : byId.values()) if (store.get("shopId").getAsInt() >= FIRST) routed.add(name(store));
        // Official 16 March 2026 update supersedes the older hard reset: 3500 is a seven-day cap.
        // The 500 daily increment is inferred as cap/7; Wiki Feather pack37129303 says about 12 hours each.
        assertEquals("3500,500",properties("resources/native950/shop-weekly-restock-950.properties").getProperty("2199.314"));
        assertEquals("20,720|Lumbridge Fishing Supplies|Feather pack",manifest.getProperty("paced.2199.43412"));
        assertFalse(manifest.containsKey("row.2199.314"));
        assertFalse(manifest.containsKey("daily.2199"));
        for (String shop : wiki) if(!shop.equals("Lumbridge Fishing Supplies"))
            assertEquals("a routed shop from the wiki's 00:00 list must be declared: " + shop,
                    routed.contains(shop), declared.contains(shop));
    }

    @Test
    public void ironmanClonesInheritThePerStoreRules() throws Exception {
        // ShopsDataParser clones every store at +1000; Native950ShopRestock resolves a clone's key
        // back to the declared store, so the rules must never be declared on the clone itself.
        Properties manifest = properties("resources/native950/shop-store-restock-950.properties");
        for (String key : manifest.stringPropertyNames()) {
            if(key.startsWith("paced.")){assertFalse(manifest.containsKey("paced.3199.43412"));continue;}
            int shopId = Integer.parseInt(key.substring(key.indexOf('.') + 1));
            assertFalse("a rule must name the store, not its ironman clone: " + shopId,
                    byId.containsKey(Integer.valueOf(shopId + IRONMAN_OFFSET))
                            && manifest.containsKey(key.substring(0, key.indexOf('.') + 1) + (shopId + IRONMAN_OFFSET)));
        }
    }

    // ------------------------------------------------------------------ the currencies

    @Test
    public void onlyTheZemomarkStoreUsesARoundThreeCurrency() {
        int zemomark = 0, beans = 0;
        for (JsonObject store : byId.values()) {
            if ("ZEMOMARK".equals(currency(store))) {
                zemomark++;
                assertEquals("Xuan's Fresh Produce", name(store));
                assertEquals("the wiki page lists five rows", 5, store.getAsJsonArray("items").size());
                JsonArray npcs = store.getAsJsonArray("npcIds");
                assertEquals(1, npcs.size());
                assertEquals("Xuan", 20858, npcs.get(0).getAsInt());
            }
            if ("MAGIC_BEANS".equals(currency(store))) beans++;
        }
        assertEquals("exactly one zemomark store is routed", 1, zemomark);
        // Client code 4's item 31337 is the Treasure Hunter magic beans, whose shop is Martin the
        // Master Gardener's promotional store (enum 3295); Martin has no shop option in the 950
        // cache, and the player-owned farm's beans are item 43968, a different currency.
        assertEquals("no store claims client currency code 4", 0, beans);
    }

    @Test
    public void everyRoutedStoreCarriesEachItemOnce() {
        for (JsonObject store : byId.values()) {
            if (store.get("shopId").getAsInt() < FIRST) continue;
            Set<Integer> seen = new HashSet<Integer>();
            for (JsonElement item : store.getAsJsonArray("items")) {
                int id = item.getAsJsonObject().get("id").getAsInt();
                assertTrue("store " + store.get("shopId").getAsInt() + " carries item " + id + " twice", seen.add(Integer.valueOf(id)));
            }
        }
    }

    // ------------------------------------------------------------------ the pin file

    @Test
    public void roundThreePinsAreDisjointAndComplete() throws Exception {
        Properties batch2 = properties("resources/native950/shops-batch2-950.properties");
        Properties round2 = properties("resources/native950/shopsfix-950.properties");
        Properties round3 = properties("resources/native950/shops3-950.properties");
        // Round 6 (economy) pins the wiki GE ids its Convert remap put into the stores, in its own file.
        Properties economy = properties("resources/native950/economy-950.properties");
        assertFalse("the round-3 pin file is empty", round3.isEmpty());
        for (String key : round3.stringPropertyNames()) {
            assertFalse("round-3 pin repeats a batch-2 pin: " + key, batch2.containsKey(key));
            assertFalse("round-3 pin repeats a round-2 pin: " + key, round2.containsKey(key));
            assertTrue("pin key " + key, key.matches("\\d+\\.\\d+\\.\\d+"));
            assertTrue("pin value " + key, round3.getProperty(key).matches("[0-9a-f]{64}"));
        }
        // Xuan (index 18), and the two currency items script 12750 names for codes 4 and 5 (index 19).
        assertTrue("Xuan 20858 is pinned", round3.containsKey("18." + (20858 >>> 7) + "." + (20858 & 127)));
        for (int item : new int[]{31337, 34338})
            assertTrue("currency item " + item + " is pinned", round3.containsKey("19." + (item >>> 8) + "." + (item & 255)));
        // Every stocked item of every routed store is pinned by one of the three files.
        int unpinned = 0;
        for (JsonObject store : byId.values()) {
            if (store.get("shopId").getAsInt() < FIRST) continue;
            for (JsonElement element : store.getAsJsonArray("items")) {
                int id = element.getAsJsonObject().get("id").getAsInt();
                String key = "19." + (id >>> 8) + "." + (id & 255);
                if (!batch2.containsKey(key) && !round2.containsKey(key) && !round3.containsKey(key) && !economy.containsKey(key)) unpinned++;
            }
        }
        assertEquals("every stocked item of a routed store is pinned", 0, unpinned);
    }

    // ------------------------------------------------------------------ the grid, now whole-file

    @Test
    public void noShippedStoreOfAnyKindOverflowsTheGrid() throws Exception {
        Properties manifest = properties("resources/native950/shop-stock-overflow-950.properties");
        assertEquals(GRID, Integer.parseInt(manifest.getProperty("grid.slots")));
        int legacy = 0, largestLegacy = 0;
        for (Map.Entry<Integer, JsonObject> entry : byId.entrySet()) {
            JsonObject store = entry.getValue();
            int count = store.getAsJsonArray("items").size();
            boolean general = store.has("isGeneralStore") && store.get("isGeneralStore").getAsBoolean();
            int cap = general ? GRID - 1 : GRID;
            assertTrue("store " + entry.getKey() + " (" + name(store) + ") ships " + count
                    + " rows, over the " + cap + " the grid gives it", count <= cap);
            String row = manifest.getProperty("store." + entry.getKey());
            if (count == cap) assertNotNull("store " + entry.getKey() + " fills the grid undeclared", row);
            else assertNull("store " + entry.getKey() + " has " + count + " rows but claims to fill the grid", row);
            if (entry.getKey().intValue() < FIRST) { legacy++; largestLegacy = Math.max(largestLegacy, count); }
        }
        assertEquals("the shipped legacy stores are covered too", 131, legacy);
        assertTrue("no legacy store is near the grid limit (largest " + largestLegacy + ")", largestLegacy < GRID);
    }

    @Test
    public void everyHiddenRowIsNamedByIdInTheManifest() throws Exception {
        // Round 3: the overflow manifest carries the 950 id of every row the grid cannot show, so the
        // shop can name them to the player instead of only counting them.
        Properties manifest = properties("resources/native950/shop-stock-overflow-950.properties");
        Set<Integer> fromTsv = new HashSet<Integer>();
        List<String> tsv = java.nio.file.Files.readAllLines(
                java.nio.file.Paths.get("reports/r6-economy-stock-overflow.tsv"), StandardCharsets.UTF_8);
        int tsvRows = 0;
        for (String line : tsv) {
            if (line.startsWith("#") || line.startsWith("shopId")) continue;
            String[] cells = line.split("\t");
            if (cells.length >= 6) { fromTsv.add(Integer.valueOf(cells[5])); tsvRows++; }
        }
        int declaredHidden = 0;
        for (String key : manifest.stringPropertyNames()) {
            if (!key.startsWith("store.")) continue;
            String[] parts = manifest.getProperty(key).split(",");
            int shown = Integer.parseInt(parts[0].trim()), wikiRows = Integer.parseInt(parts[1].trim());
            String list = parts.length > 2 ? parts[2].trim() : "";
            String[] ids = list.isEmpty() ? new String[0] : list.split("\\s+");
            assertEquals("store " + key + " names one id per hidden row", wikiRows - shown, ids.length);
            for (String id : ids) {
                assertTrue("hidden id " + id, Integer.parseInt(id) > 0);
                assertTrue("hidden id " + id + " of " + key + " is in the overflow report",
                        fromTsv.contains(Integer.valueOf(id)));
            }
            declaredHidden += ids.length;
        }
        assertEquals("the manifest and the overflow report agree on the hidden rows", tsvRows, declaredHidden);
        // Round 6: Lowe's Archery Emporium's five free samples left the paid grid, so five hidden rows came back.
        assertEquals("122 wiki rows across five stores cannot be shown", 122, declaredHidden);
    }

    // ------------------------------------------------------------------ the CS2 evidence

    @Test
    public void noClientScriptWritesTheStockContainerVarp() throws Exception {
        // reports/r3-shops3-ui-scripts.json is written by tools/shops3_shop_scripts.py from the
        // read-only cache; this pins its conclusions so a later edit cannot quietly soften them.
        JsonObject evidence;
        try (InputStreamReader in = new InputStreamReader(
                new FileInputStream("reports/r3-shops3-ui-scripts.json"), StandardCharsets.UTF_8)) {
            evidence = new JsonParser().parse(in).getAsJsonObject();
        }
        JsonObject varps = evidence.getAsJsonObject("shopVarps");
        assertEquals("nothing in the cache writes varp 304, the shop's stock container", 0,
                varps.getAsJsonObject("304").getAsJsonArray("writers").size());
        assertTrue("the grid's container is read by the layout and price scripts",
                varps.getAsJsonObject("304").getAsJsonArray("readers").size() >= 12);
        assertEquals("varp 303, the Buy/Sell tab, is the only shop varp the client sets", 1,
                varps.getAsJsonObject("303").getAsJsonArray("writers").size());
        JsonObject header = evidence.getAsJsonObject("headerComponents");
        for (String component : new String[]{"8", "9", "216", "217"})
            assertEquals("no 950 script addresses the component the 910 branch titles the shop with (1265:"
                    + component + ")", 0, header.getAsJsonObject(component).getAsJsonArray("writers").size());
    }

    @Test
    public void theStockGridHasASecondSectionThisServerLeavesEmpty() throws Exception {
        JsonObject evidence;
        try (InputStreamReader in = new InputStreamReader(
                new FileInputStream("reports/r3-shops3-ui-scripts.json"), StandardCharsets.UTF_8)) {
            evidence = new JsonParser().parse(in).getAsJsonObject();
        }
        JsonObject writers = evidence.getAsJsonObject("componentWriters");
        assertTrue("script 6087 lays the screen out", writers.has("6087"));
        int grids = 0;
        for (Map.Entry<String, JsonElement> row : writers.entrySet())
            for (JsonElement component : row.getValue().getAsJsonArray())
                if (component.getAsInt() == 20) grids++;
        assertTrue("the varp-304 section's cells are addressed by the cell scripts", grids >= 5);
        // Corrected in the verification pass: the screen is TWO stacked sections, not one grid. The
        // cell scripts 6088 and 6089 own a component family each - 1265:14-18 for the section whose
        // container is varp 305, 1265:20-25 for the varp-304 one - and pick between them by
        // comparing the container 6087 handed them to varp 305. ShopViewer sends varp 305 = -1, so
        // only the varp-304 section is ever drawn; neither varp is written by any client script.
        for (String cell : new String[]{"6088", "6089"}) {
            Set<Integer> components = new HashSet<Integer>();
            for (JsonElement component : writers.getAsJsonArray(cell)) components.add(Integer.valueOf(component.getAsInt()));
            for (int upper = 14; upper <= 18; upper++)
                assertTrue(cell + " draws the second section's cell 1265:" + upper, components.contains(Integer.valueOf(upper)));
            for (int lower = 20; lower <= 25; lower++)
                assertTrue(cell + " draws the stock section's cell 1265:" + lower, components.contains(Integer.valueOf(lower)));
        }
        assertEquals("nothing in the cache writes varp 305 either: both containers are the server's choice",
                0, evidence.getAsJsonObject("shopVarps").getAsJsonObject("305").getAsJsonArray("writers").size());
    }

    /**
     * Round-3 follow-up, and the reason the second section stays unbound.
     *
     * <p>The verification pass called the varp-305 section "the honest home for the 127 hidden rows".
     * It is not. Script 6089 chooses a cell's options and its price text by the same comparison it
     * chooses the component family with - is the container it was handed varp 305? - and for that
     * section it writes the literal price text <b>"Free!"</b> and the options <b>Take 1/5/10/50/500/
     * All</b>, where the varp-304 section gets "Buy ..." with a price from script 2720 and the
     * backpack gets "Sell ...". Putting a truncated store's purchasable overflow rows there would
     * label them free to the player. This test pins that so a later pass cannot bind it by mistake.
     */
    @Test
    public void theSecondSectionIsAFreeCollectionSectionNotASecondPageOfStock() throws Exception {
        JsonObject evidence;
        try (InputStreamReader in = new InputStreamReader(
                new FileInputStream("reports/r3-shops3-ui-scripts.json"), StandardCharsets.UTF_8)) {
            evidence = new JsonParser().parse(in).getAsJsonObject();
        }
        JsonObject section = evidence.getAsJsonObject("secondSection");
        assertEquals("the cell script the families come from", 6089, section.get("cellScript").getAsInt());
        assertEquals("the varp-305 section prints no price: its cells read 'Free!'",
                "Free!", section.get("varp305PriceText").getAsString());
        assertEquals("the varp-304 section is the priced one", "gosub 2720",
                section.get("varp304PriceSource").getAsString());
        JsonObject families = section.getAsJsonObject("optionLabels");
        assertEquals("the varp-305 section's options are Take, not Buy",
                Arrays.asList("Take 1", "Take 5", "Take 4", "Take 10", "Take 50", "Take 500", "Take All"),
                labels(families.getAsJsonArray("varp305")));
        assertEquals("the varp-304 section's options are the purchase ones",
                Arrays.asList("Buy 1", "Buy 5", "Buy 4", "Buy 10", "Buy 50", "Buy 500", "Buy All"),
                labels(families.getAsJsonArray("varp304")));
        assertEquals("the backpack section's options are the sale ones",
                Arrays.asList("Sell 1", "Sell 5", "Sell 4", "Sell 10", "Sell 50", "Sell 500", "Sell All"),
                labels(families.getAsJsonArray("backpack93")));
    }

    /**
     * Round-3 follow-up: {@code Native950ShopRestock} caches a store key per live {@code ShopViewer}
     * because {@code ShopsDataParser.keyOf} is a linear scan. That cache used to be an
     * {@code IdentityHashMap}, and {@code ShopsDataParser.resetShops()} - the {@code ;;reloadshops}
     * development command - discards every viewer and builds 648 new ones, so each reload left a
     * whole generation of dead viewers pinned for the life of the process. The cache is weak now.
     *
     * <p>The entry is planted and dropped through the raw map, so this needs no cache and no real
     * viewer; it fails against the strong map, whose size never comes back down.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    @Test
    public void theStoreKeyCacheDoesNotRetainDiscardedShopViewers() throws Exception {
        Class<?> restock = Class.forName("com.rs.game.player.client.Native950ShopRestock");
        java.lang.reflect.Field field = restock.getDeclaredField("KEYS");
        field.setAccessible(true);
        Map cache = (Map) field.get(null);
        int before = cache.size();
        Object viewer = new Object();
        cache.put(viewer, Integer.valueOf(4242));
        assertEquals("the key stays cached while the viewer is alive", before + 1, cache.size());
        viewer = null;
        for (int attempt = 0; attempt < 300 && cache.size() > before; attempt++) {
            System.gc();
            Thread.sleep(5L);
        }
        assertEquals("a discarded ShopViewer must not be held alive by the store-key cache",
                before, cache.size());
    }

    private static List<String> labels(com.google.gson.JsonArray array) {
        List<String> out = new java.util.ArrayList<String>();
        for (JsonElement element : array) out.add(element.getAsString());
        return out;
    }
}
