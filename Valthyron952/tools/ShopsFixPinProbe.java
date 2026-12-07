import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ItemsContainerDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.player.client.Native950ShopPrices;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeMap;

/**
 * TOP50 #3 round 2: pins for the rows and merchant batch 2 could not resolve.
 *
 * <p>Batch 2 matched a wiki {@code storeline} row by item NAME; 133 rows name a wiki PAGE instead
 * ("Boots (grey)"), whose 950 item carries only the base name. {@code tools/shops_name_map_950.py}
 * resolves those through the page's own {@code infobox_item} id. This probe is the cache side of
 * that proof: for every such row it requires the wiki page title to be exactly
 * {@code <950 name> (<qualifier>)}, and it pins the SHA-256 of the raw definition bytes of every
 * asset the round-2 data added that batch 2 did not already pin - the new merchant (index 18) and
 * the new stocked items (index 19) - into {@code resources/native950/shopsfix-950.properties},
 * disjoint from {@code shops-batch2-950.properties}.
 *
 * <p>It also prints the stock grid's real capacity from {@code ItemsContainerDefinitions} 139 and
 * checks the overflow manifest against the shipped data.
 *
 * <p>Usage: {@code t5_probe shopsfix tools/ShopsFixPinProbe.java ShopsFixPinProbe <worktree>}.
 */
public final class ShopsFixPinProbe {

    static final int FIRST_RETAIL_SHOP = 2000, STOCK_CONTAINER = 139;

    static String sha(byte[] raw) throws Exception {
        StringBuilder hash = new StringBuilder();
        for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) hash.append(String.format("%02x", b & 255));
        return hash.toString();
    }

    static void pin(Map<String, String> pins, Properties already, int index, int archive, int file, String what) throws Exception {
        String key = index + "." + archive + "." + file;
        if (already.containsKey(key)) return;
        byte[] raw = Cache.STORE.getIndexes()[index].getFile(archive, file);
        if (raw == null) throw new IllegalStateException("Missing cache file " + key + " for " + what);
        pins.put(key, sha(raw));
    }

    static int code(String currency) { return "TOKKUL".equals(currency) ? 2 : "TRADING_STICKS".equals(currency) ? 1 : -1; }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        String wt = args[1];
        JsonArray shops = new JsonParser().parse(new InputStreamReader(
                new FileInputStream(wt + "/data/items/shops.json"), StandardCharsets.UTF_8)).getAsJsonArray();
        JsonArray routes = new JsonParser().parse(new InputStreamReader(
                new FileInputStream(wt + "/resources/native950/shops-950.json"), StandardCharsets.UTF_8)).getAsJsonArray();
        Properties batch2 = new Properties();
        batch2.load(new InputStreamReader(new FileInputStream(wt + "/resources/native950/shops-batch2-950.properties"), StandardCharsets.ISO_8859_1));

        Map<String, String> pins = new TreeMap<String, String>(new Comparator<String>() {
            public int compare(String x, String y) {
                String[] p = x.split("\\."), q = y.split("\\.");
                for (int i = 0; i < 3; i++) {
                    int c = Integer.compare(Integer.parseInt(p[i]), Integer.parseInt(q[i]));
                    if (c != 0) return c;
                }
                return 0;
            }
        });

        int merchants = 0, newMerchants = 0;
        Set<Integer> routed = new HashSet<Integer>();
        for (JsonElement element : routes) {
            JsonObject row = element.getAsJsonObject();
            String name = row.get("npcName").getAsString();
            String option = row.has("option") ? row.get("option").getAsString() : "Trade";
            for (JsonElement idElement : row.getAsJsonArray("npcIds")) {
                int id = idElement.getAsInt();
                NPCDefinitions defs = NPCDefinitions.getNPCDefinitions(id);
                if (defs == null || !name.equals(defs.name))
                    throw new IllegalStateException("NPC " + id + " is not named " + name + " in the 950 cache");
                if (defs.transformTo != null) throw new IllegalStateException("NPC " + id + " is a morph base");
                boolean found = false;
                for (int i = 0; i < 5; i++) if (option.equals(defs.menuOptions[i])) found = true;
                if (!found) throw new IllegalStateException("NPC " + id + " (" + name + ") has no " + option
                        + " option: " + Arrays.toString(defs.menuOptions));
                if (!batch2.containsKey(18 + "." + (id >>> 7) + "." + (id & 127))) newMerchants++;
                pin(pins, batch2, 18, id >>> 7, id & 127, "npc " + id);
                routed.add(id);
                merchants++;
            }
        }

        PrintWriter prices = new PrintWriter(new OutputStreamWriter(
                new FileOutputStream(wt + "/reports/r2-shopsfix-prices.tsv"), StandardCharsets.UTF_8));
        prices.println("# Rows round 2 added: the price the client prints (scripts 2720/6077 for the store's currency code) next to the wiki store row.");
        prices.println("shopId\tshop\tcurrency\titemId\t950Name\twikiPage\tstock\tclientBuy\twikiSell\tclientSell\twikiBuy\tnoBuyback");
        int rows = 0, mapped = 0, newItems = 0;
        for (JsonElement element : shops) {
            JsonObject shop = element.getAsJsonObject();
            int shopId = shop.get("shopId").getAsInt();
            if (shopId < FIRST_RETAIL_SHOP) continue;
            String currency = shop.has("currency") ? shop.get("currency").getAsString() : "GP";
            int code = code(currency);
            for (JsonElement itemElement : shop.getAsJsonArray("items")) {
                JsonObject item = itemElement.getAsJsonObject();
                int id = item.get("id").getAsInt();
                ItemDefinitions defs = ItemDefinitions.getItemDefinitions(id);
                if (defs == null || defs.getName() == null)
                    throw new IllegalStateException("Item " + id + " has no 950 definition");
                String wikiName = item.has("wikiName") ? item.get("wikiName").getAsString() : defs.getName();
                boolean viaWikiId = item.has("wikiIdSource") && item.get("wikiIdSource").getAsBoolean();
                if (viaWikiId) {
                    // The wiki page title must be exactly "<950 name> (<qualifier>)": the colour or
                    // variant page of the item the cache names without it.
                    if (!wikiName.startsWith(defs.getName() + " (") || !wikiName.endsWith(")"))
                        throw new IllegalStateException("Wiki page " + wikiName + " does not qualify the 950 name "
                                + defs.getName() + " of item " + id);
                    mapped++;
                } else if (!wikiName.equalsIgnoreCase(defs.getName())) {
                    throw new IllegalStateException("Item " + id + " is " + defs.getName() + " in the cache, wiki row " + wikiName);
                }
                if (!batch2.containsKey(19 + "." + (id >>> 8) + "." + (id & 255))) newItems++;
                pin(pins, batch2, 19, id >>> 8, id & 255, "item " + id);
                rows++;
                if (!viaWikiId) continue;
                prices.println(shopId + "\t" + shop.get("name").getAsString() + "\t" + currency + "\t" + id + "\t"
                        + defs.getName() + "\t" + wikiName + "\t" + item.get("amount").getAsInt() + "\t"
                        + Native950ShopPrices.buy(id, code) + "\t" + (item.has("wikiSell") ? item.get("wikiSell").getAsInt() : -1)
                        + "\t" + Native950ShopPrices.sell(id, code) + "\t" + (item.has("wikiBuy") ? item.get("wikiBuy").getAsInt() : -1)
                        + "\t" + (item.has("noBuyback") && item.get("noBuyback").getAsBoolean()));
            }
        }
        prices.close();

        ItemsContainerDefinitions container = ItemsContainerDefinitions.getItemsContainerDefinitions(STOCK_CONTAINER);
        int capacity = container == null ? -1 : container.length;
        Properties overflow = new Properties();
        overflow.load(new InputStreamReader(new FileInputStream(wt + "/resources/native950/shop-stock-overflow-950.properties"), StandardCharsets.ISO_8859_1));
        if (Integer.parseInt(overflow.getProperty("grid.slots")) != capacity)
            throw new IllegalStateException("The overflow manifest claims " + overflow.getProperty("grid.slots")
                    + " grid slots; container " + STOCK_CONTAINER + " holds " + capacity);
        int declared = 0, truncated = 0;
        for (JsonElement element : shops) {
            JsonObject shop = element.getAsJsonObject();
            int shopId = shop.get("shopId").getAsInt();
            if (shopId < FIRST_RETAIL_SHOP) continue;
            int count = shop.getAsJsonArray("items").size();
            boolean general = shop.has("isGeneralStore") && shop.get("isGeneralStore").getAsBoolean();
            int cap = general ? capacity - 1 : capacity;
            if (count > cap) throw new IllegalStateException("Store " + shopId + " ships " + count + " rows, over the grid");
            String row = overflow.getProperty("store." + shopId);
            if (count == cap) {
                if (row == null) throw new IllegalStateException("Store " + shopId + " fills the grid but is not declared");
                declared++;
                String[] parts = row.split(",");
                if (Integer.parseInt(parts[0]) != count)
                    throw new IllegalStateException("Store " + shopId + " shows " + count + " rows, manifest says " + parts[0]);
                if (Integer.parseInt(parts[1]) > count) truncated++;
            } else if (row != null) {
                throw new IllegalStateException("Store " + shopId + " has " + count + " rows but claims to fill the grid");
            }
        }

        try (Writer writer = new OutputStreamWriter(
                new FileOutputStream(wt + "/resources/native950/shopsfix-950.properties"), StandardCharsets.ISO_8859_1)) {
            writer.write("# TOP50 #3 round 2 (stream shopsfix): SHA-256 of raw 950 definitions the round-2 store data added"
                    + " and shops-batch2-950.properties does not already pin - new routed merchants (18) and new stocked items (19)."
                    + " Generated by tools/ShopsFixPinProbe.java.\n");
            for (Map.Entry<String, String> entry : pins.entrySet()) writer.write(entry.getKey() + "=" + entry.getValue() + "\n");
        }
        System.out.println("pins=" + pins.size() + " newMerchants=" + newMerchants + " newItems=" + newItems
                + " merchants=" + merchants + " identities=" + routed.size() + " rows=" + rows
                + " wikiIdMapped=" + mapped + " gridSlots=" + capacity
                + " storesFillingTheGrid=" + declared + " ofWhichTruncated=" + truncated);
    }
}
