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
import java.util.Map;
import java.util.Properties;
import java.util.Set;

import static org.junit.Assert.*;

/**
 * The harvested batch-2 shop data ({@code tools/harvest_shops_wiki_950.py --write}): the store
 * definitions, the merchant routing rows and the cache pins agree with each other and with the
 * rules the engine relies on (40-slot stock container, three client currencies, wiki
 * {@code buy=not} as noBuyback, stable ids from 2000). Pure file checks; no cache is loaded.
 */
public final class Native950ShopBatch2DataTest {
    private static final int FIRST = 2000, GRID = 40;
    private static JsonArray shops, routes;
    private static Properties pins;
    /** Round 6: the item pins economy-950.properties adds (its container, component, script and resource pins are not store rows). */
    private static int economyItemPins;
    private static final Map<Integer, JsonObject> byId = new HashMap<Integer, JsonObject>();

    private static JsonArray read(String path) throws Exception {
        try (InputStreamReader in = new InputStreamReader(new FileInputStream(path), StandardCharsets.UTF_8)) {
            return new JsonParser().parse(in).getAsJsonArray();
        }
    }

    @BeforeClass
    public static void load() throws Exception {
        String data = System.getProperty("valthyron952.data", "data");
        shops = read(data + "/items/shops.json");
        routes = read("resources/native950/shops-950.json");
        pins = new Properties();
        try (FileInputStream in = new FileInputStream("resources/native950/shops-batch2-950.properties")) { pins.load(in); }
        // Round 2 (stream shopsfix) pins the merchant and items the wiki-id name map added; the two
        // files are disjoint and the engine accepts a pin from either.
        try (FileInputStream in = new FileInputStream("resources/native950/shopsfix-950.properties")) { pins.load(in); }
        // Round 3 (stream shops3) pins Xuan, his two zemomark rows and the two currency items
        // script 12750 names for client codes 4 and 5; all three files are disjoint.
        try (FileInputStream in = new FileInputStream("resources/native950/shops3-950.properties")) { pins.load(in); }
        // Round 6 (economy) pins the wiki GE ids its Convert remap put into the stores (and the free-sample
        // containers and resources, which no store row names).
        Properties economy = new Properties();
        try (FileInputStream in = new FileInputStream("resources/native950/economy-950.properties")) { economy.load(in); }
        for (String key : economy.stringPropertyNames()) if (key.startsWith("19.")) { pins.setProperty(key, economy.getProperty(key)); economyItemPins++; }
        for (JsonElement e : shops) {
            JsonObject s = e.getAsJsonObject();
            assertNull("duplicate shop id " + s.get("shopId"), byId.put(s.get("shopId").getAsInt(), s));
        }
    }

    private static Iterable<JsonObject> batch2() {
        Set<JsonObject> out = new HashSet<JsonObject>();
        for (JsonObject s : byId.values()) if (s.get("shopId").getAsInt() >= FIRST) out.add(s);
        return out;
    }

    private static String currency(JsonObject s) { return s.has("currency") ? s.get("currency").getAsString() : "GP"; }

    @Test
    public void storesAreWellFormed() {
        int count = 0, rows = 0, general = 0, tokkul = 0, sticks = 0, zemomark = 0;
        for (JsonObject s : batch2()) {
            count++;
            String name = s.get("name").getAsString();
            assertFalse(name.isEmpty());
            JsonArray items = s.getAsJsonArray("items");
            // Round 6: a store whose every wiki row is withheld (cache value 1, no retail price) ships empty.
            assertTrue(name + " has rows", items.size() >= 1 || name.equals("Ye Olde Tea Shoppe"));
            assertTrue(name + " fits container 139", items.size() <= GRID);
            boolean isGeneral = s.has("isGeneralStore") && s.get("isGeneralStore").getAsBoolean();
            if (isGeneral) { general++; assertTrue(name + " general store keeps a free slot", items.size() < GRID); }
            String currency = currency(s);
            // Round 3 bound client currency code 5; code 4 is priced but no store claims it.
            assertTrue(name + " currency " + currency, Arrays.asList("GP", "TOKKUL", "TRADING_STICKS", "ZEMOMARK").contains(currency));
            if (currency.equals("TOKKUL")) tokkul++;
            if (currency.equals("TRADING_STICKS")) sticks++;
            if (currency.equals("ZEMOMARK")) zemomark++;
            Set<Integer> ids = new HashSet<Integer>();
            for (JsonElement e : items) {
                JsonObject i = e.getAsJsonObject();
                rows++;
                int id = i.get("id").getAsInt();
                assertTrue(name + " item id " + id, id > 0);
                assertTrue(name + " repeats item " + id, ids.add(id));
                assertTrue(name + " stock", i.get("amount").getAsInt() >= 0);
                assertTrue(name + " price", i.get("price").getAsInt() >= 0);
                assertTrue(name + " keeps the wiki name for " + id, i.has("wikiName"));
                boolean noBuyback = i.has("noBuyback") && i.get("noBuyback").getAsBoolean();
                assertEquals(name + " row " + id + ": noBuyback follows the wiki's buy price", i.get("wikiBuy").getAsInt() <= 0, noBuyback);
                assertTrue(name + " item " + id + " is pinned", pins.containsKey("19." + (id >>> 8) + "." + (id & 255)));
            }
            assertTrue(s.has("wikiPage") && s.get("wikiPage").getAsString().startsWith("https://runescape.wiki/w/"));
        }
        // NPCSPAWNS3 fixes: +2 stores (2196 Fremennik Fishmonger, 2197 Island Fishmonger), 23 wiki rows each.
        assertEquals(201, count); // Hank's Lumbridge Fishing Supplies; SKILLS15 herblore: + 3550 Granny Rowan's Supplies; SKILLS15 crafting: + 2200 Crafting Guild Supplies; SKILLS15 hunter: + 2370 Elnock's Backup Supply; Fort Forinthry: + 2201 Construction Supplies
        // Round 6 (economy): 2474 - 53 free samples (to the Free! section) - 7 fork handles (a Buy 4
        // mechanic) - 27 withheld value-1 rows + 29 paid duplicates restored + 5 hidden Lowe's rows back.
        assertEquals(2421 + 46 + 13 + 15 + 12 + 11 + 1 + 8, rows); // SKILLS15 herblore: Granny Rowan's Supplies, 12 wiki rows; SKILLS15 crafting: + the 11 Crafting Guild Supplies rows; SKILLS15 hunter: Elnock's Backup Supply, 1 wiki row (impling jar); Fort Forinthry: Bill's 8 Construction Supplies rows
        assertEquals(33, general);
        assertEquals("three Tokkul stores", 3, tokkul);
        assertEquals("one trading-stick store", 1, sticks);
        assertEquals("one zemomark store", 1, zemomark);
    }

    @Test
    public void routesNameExistingStoresAndMerchants() {
        Set<Integer> seen = new HashSet<Integer>();
        Set<String> labels = new HashSet<String>();
        int merchants = 0;
        for (JsonElement e : routes) {
            JsonObject r = e.getAsJsonObject();
            int shopId = r.get("shopId").getAsInt();
            JsonObject shop = byId.get(shopId);
            assertNotNull("route to missing store " + shopId, shop);
            assertTrue(shopId >= FIRST);
            String label = r.has("option") ? r.get("option").getAsString() : "Trade";
            assertFalse(label.isEmpty());
            labels.add(label);
            Set<Integer> storeNpcs = new HashSet<Integer>();
            for (JsonElement n : shop.getAsJsonArray("npcIds")) storeNpcs.add(n.getAsInt());
            for (JsonElement n : r.getAsJsonArray("npcIds")) {
                int id = n.getAsInt();
                merchants++;
                assertTrue("merchant " + id + " routed twice", seen.add(id));
                assertTrue("store " + shopId + " does not list merchant " + id, storeNpcs.contains(id));
                assertTrue("merchant " + id + " is pinned", pins.containsKey("18." + (id >>> 7) + "." + (id & 127)));
            }
        }
        assertEquals(263, merchants); // NPCSPAWNS3 fixes: + Etceteria fishmonger 1369 and Miscellania fishmonger 1393; SKILLS15 herblore: + Granny Rowan 26136/26137; SKILLS15 crafting: + Almost Master Crafters 2732/2733; Fort Forinthry: + Bill 29806
        assertEquals(new HashSet<String>(Arrays.asList("Trade", "Shop", "Trade-Co-op", "Open shop")), labels);
        // The batch-1 merchants keep a route, now into retail stores.
        for (int id : new int[]{519, 546, 557, 550, 538, 549, 520, 521, 522, 523, 524, 525, 526, 527, 528, 529, 530, 531, 5913, 583, 594, 12261, 11699, 576})
            assertTrue("batch-1 merchant " + id + " lost its route", seen.contains(id));
        // Merchants another native handler owns are not routed here.
        for (int id : new int[]{6988, 4472, 20229}) assertFalse("summoning shop merchant " + id + " routed as a shop", seen.contains(id));
    }

    @Test
    public void legacyStoresNoLongerClaimRetailMerchants() {
        Set<Integer> routed = new HashSet<Integer>();
        for (JsonElement e : routes) for (JsonElement n : e.getAsJsonObject().getAsJsonArray("npcIds")) routed.add(n.getAsInt());
        for (JsonObject s : byId.values()) {
            if (s.get("shopId").getAsInt() >= FIRST || !s.has("npcIds")) continue;
            for (JsonElement n : s.getAsJsonArray("npcIds"))
                assertFalse("legacy store " + s.get("shopId") + " still maps retail merchant " + n, routed.contains(n.getAsInt()));
        }
    }

    @Test
    public void pinsCoverScriptsEnumsAndCurrencies() {
        for (int script : new int[]{2720, 6077, 12750, 12649, 1425}) assertTrue("script " + script, pins.containsKey("12." + script + ".0"));
        for (int e : new int[]{731, 732, 733, 1441}) assertTrue("enum " + e, pins.containsKey("17." + (e >>> 8) + "." + (e & 255)));
        for (int item : new int[]{995, 6529, 6306, 31337, 34338}) assertTrue("currency item " + item, pins.containsKey("19." + (item >>> 8) + "." + (item & 255)));
        for (String key : pins.stringPropertyNames()) {
            assertTrue(key, key.matches("(12|17|18|19)\\.\\d+\\.\\d+"));
            assertTrue(key + " value", pins.getProperty(key).matches("[0-9a-f]{64}"));
        }
        assertEquals(1437 + 2 + 2 + 1 + 7 + economyItemPins, pins.size()); // NPCSPAWNS3 fixes: + merchant pins 18.10.89 (1369), 18.10.113 (1393); SKILLS15 herblore: + 18.204.24/25 (Granny Rowan 26136/26137); SKILLS15 crafting: + 2 Almost Master Crafter pins; SKILLS15 hunter: + 19.43.252 (impling jar 11260, Elnock's Backup Supply); Fort Forinthry: + Bill 18.232.110 and 6 stock pins (logs and bronze nails were already pinned)
        assertEquals("round 6 pins the 105 item ids its remap and returned rows stock", 105, economyItemPins);
    }

    @Test
    public void knownStoresMatchTheWikiRows() {
        JsonObject runes = byId.get(2170);
        assertEquals("TzHaar-Mej-Roh's Rune Store", runes.get("name").getAsString());
        assertEquals("TOKKUL", currency(runes));
        JsonObject fire = runes.getAsJsonArray("items").get(0).getAsJsonObject();
        assertEquals(554, fire.get("id").getAsInt());
        assertEquals(7000, fire.get("amount").getAsInt());
        assertEquals(26, fire.get("wikiSell").getAsInt());
        assertTrue(fire.get("noBuyback").getAsBoolean());
        JsonObject coop = byId.get(2054);
        assertEquals("Gabooty's Tai Bwo Wannai Cooperative", coop.get("name").getAsString());
        assertEquals("TRADING_STICKS", currency(coop));
        JsonObject bob = byId.get(2019);
        assertEquals("Bob's Brilliant Axes", bob.get("name").getAsString());
        assertEquals(519, bob.getAsJsonArray("npcIds").get(0).getAsInt());
        JsonObject lumbridge = byId.get(2100);
        assertEquals("Lumbridge General Store", lumbridge.get("name").getAsString());
        assertTrue(lumbridge.get("isGeneralStore").getAsBoolean());
        // Round 6: 17 wiki rows = 4 free samples (Free! section, container 553) + 13 paid rows, the paid
        // tinderbox and hammer included.
        assertEquals(13, lumbridge.getAsJsonArray("items").size());
    }
}

