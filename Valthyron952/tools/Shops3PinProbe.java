import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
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
 * TOP50 #3 round 3: pins for the magic-bean and zemomark stores, and the whole-file grid check.
 *
 * <p>Round 3 binds the two 1265 currency codes round 2 left unbound (4 magic beans, 5 zemomark)
 * and routes their three placed merchants. This probe is the cache side of that:
 *
 * <ul>
 * <li>every routed identity must still be named and carry its shop option in the 950 cache;</li>
 * <li>every row resolved through the wiki page's own {@code infobox_item} id must have the page
 * title {@code <950 name> (<qualifier>)}, as round 2 required;</li>
 * <li>no store may carry the same item id twice - one container, one row per id;</li>
 * <li>the SHA-256 of every raw definition the round-3 data added, which neither
 * {@code shops-batch2-950.properties} nor {@code shopsfix-950.properties} already pins, is written
 * to {@code resources/native950/shops3-950.properties}, disjoint from both;</li>
 * <li>the stock-grid manifest is checked against <b>every</b> shipped store, legacy ones included
 * (round 2 checked only stores 2000 and up);</li>
 * <li>and the client's own price for each new row is written next to the wiki's, so a difference is
 * recorded rather than hidden.</li>
 * </ul>
 *
 * <p>Usage: {@code t5_probe shops3 <abs>/tools/Shops3PinProbe.java Shops3PinProbe <worktree>}.
 */
public final class Shops3PinProbe {

    static final int FIRST_RETAIL_SHOP = 2000, STOCK_CONTAINER = 139;
    /** Fixed magic-bean buy prices, read by script 2720's code-4 branch. */
    static final int MAGIC_BEAN_PRICE_ENUM = 3295;

    static String sha(byte[] raw) throws Exception {
        StringBuilder hash = new StringBuilder();
        for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) hash.append(String.format("%02x", b & 255));
        return hash.toString();
    }

    static void pin(Map<String, String> pins, Properties[] already, int index, int archive, int file, String what) throws Exception {
        String key = index + "." + archive + "." + file;
        for (Properties p : already) if (p.containsKey(key)) return;
        byte[] raw = Cache.STORE.getIndexes()[index].getFile(archive, file);
        if (raw == null) throw new IllegalStateException("Missing cache file " + key + " for " + what);
        pins.put(key, sha(raw));
    }

    /** The client currency code the server sends in varp 306 for a store's currency. */
    static int code(String currency) {
        if ("TOKKUL".equals(currency)) return 2;
        if ("TRADING_STICKS".equals(currency)) return 1;
        if ("MAGIC_BEANS".equals(currency)) return 4;
        if ("ZEMOMARK".equals(currency)) return 5;
        return -1;
    }

    static JsonArray json(String path) throws Exception {
        return new JsonParser().parse(new InputStreamReader(
                new FileInputStream(path), StandardCharsets.UTF_8)).getAsJsonArray();
    }

    static Properties props(String path) throws Exception {
        Properties p = new Properties();
        p.load(new InputStreamReader(new FileInputStream(path), StandardCharsets.ISO_8859_1));
        return p;
    }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        String wt = args[1];
        JsonArray shops = json(wt + "/data/items/shops.json");
        JsonArray routes = json(wt + "/resources/native950/shops-950.json");
        Properties batch2 = props(wt + "/resources/native950/shops-batch2-950.properties");
        Properties round2 = props(wt + "/resources/native950/shopsfix-950.properties");
        Properties[] already = {batch2, round2};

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

        // The currency items round 3 added to Native950ShopCurrencies: the transaction path moves
        // the zemomark and refuses either as stock, so both definitions are pinned like 995/6529/6306.
        for (int item : new int[]{31337, 34338}) {
            ItemDefinitions defs = ItemDefinitions.getItemDefinitions(item);
            String expected = item == 31337 ? "Magic beans" : "Zemomark";
            if (defs == null || !expected.equals(defs.getName()))
                throw new IllegalStateException("Currency item " + item + " is "
                        + (defs == null ? "absent" : defs.getName()) + " in the 950 cache, not " + expected);
            pin(pins, already, 19, item >>> 8, item & 255, "currency item " + item);
        }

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
                String key = 18 + "." + (id >>> 7) + "." + (id & 127);
                if (!batch2.containsKey(key) && !round2.containsKey(key)) newMerchants++;
                pin(pins, already, 18, id >>> 7, id & 127, "npc " + id);
                routed.add(id);
                merchants++;
            }
        }

        PrintWriter prices = new PrintWriter(new OutputStreamWriter(
                new FileOutputStream(wt + "/reports/r3-shops3-prices.tsv"), StandardCharsets.UTF_8));
        prices.println("# Round 3: the price the 950 client prints (scripts 2720/6077 for the store's currency code)"
                + " next to the wiki store row, for every row of a magic-bean or zemomark store.");
        prices.println("shopId\tshop\tcurrency\tcode\titemId\t950Name\twikiPage\tstock\tclientBuy\twikiBuy\tclientSell\twikiSell\tbeanEnum\tnoBuyback");
        int rows = 0, mapped = 0, newItems = 0, currencyRows = 0, priceMatches = 0;
        for (JsonElement element : shops) {
            JsonObject shop = element.getAsJsonObject();
            int shopId = shop.get("shopId").getAsInt();
            if (shopId < FIRST_RETAIL_SHOP) continue;
            String currency = shop.has("currency") ? shop.get("currency").getAsString() : "GP";
            int code = code(currency);
            Set<Integer> seen = new HashSet<Integer>();
            for (JsonElement itemElement : shop.getAsJsonArray("items")) {
                JsonObject item = itemElement.getAsJsonObject();
                int id = item.get("id").getAsInt();
                if (!seen.add(Integer.valueOf(id)))
                    throw new IllegalStateException("Store " + shopId + " carries item " + id + " twice");
                ItemDefinitions defs = ItemDefinitions.getItemDefinitions(id);
                if (defs == null || defs.getName() == null)
                    throw new IllegalStateException("Item " + id + " has no 950 definition");
                String wikiName = item.has("wikiName") ? item.get("wikiName").getAsString() : defs.getName();
                boolean viaWikiId = item.has("wikiIdSource") && item.get("wikiIdSource").getAsBoolean();
                if (viaWikiId) {
                    if (!wikiName.startsWith(defs.getName() + " (") || !wikiName.endsWith(")"))
                        throw new IllegalStateException("Wiki page " + wikiName + " does not qualify the 950 name "
                                + defs.getName() + " of item " + id);
                    mapped++;
                } else if (!wikiName.equalsIgnoreCase(defs.getName())) {
                    throw new IllegalStateException("Item " + id + " is " + defs.getName() + " in the cache, wiki row " + wikiName);
                }
                String key = 19 + "." + (id >>> 8) + "." + (id & 255);
                if (!batch2.containsKey(key) && !round2.containsKey(key)) newItems++;
                pin(pins, already, 19, id >>> 8, id & 255, "item " + id);
                rows++;
                if (code != 4 && code != 5) continue;
                currencyRows++;
                int clientBuy = Native950ShopPrices.buy(id, code), clientSell = Native950ShopPrices.sell(id, code);
                int wikiSell = item.has("wikiSell") ? item.get("wikiSell").getAsInt() : -1;
                int wikiBuy = item.has("wikiBuy") ? item.get("wikiBuy").getAsInt() : -1;
                ClientScriptMap beans = ClientScriptMap.getMap(MAGIC_BEAN_PRICE_ENUM);
                int beanEnum = beans == null ? -1 : beans.getIntValue(id);
                if (clientBuy == wikiSell) priceMatches++;
                prices.println(shopId + "\t" + shop.get("name").getAsString() + "\t" + currency + "\t" + code + "\t" + id
                        + "\t" + defs.getName() + "\t" + wikiName + "\t" + item.get("amount").getAsInt()
                        + "\t" + clientBuy + "\t" + wikiBuy + "\t" + clientSell + "\t" + wikiSell
                        + "\t" + beanEnum + "\t" + (item.has("noBuyback") && item.get("noBuyback").getAsBoolean()));
            }
        }
        prices.close();

        ItemsContainerDefinitions container = ItemsContainerDefinitions.getItemsContainerDefinitions(STOCK_CONTAINER);
        int capacity = container == null ? -1 : container.length;
        Properties overflow = props(wt + "/resources/native950/shop-stock-overflow-950.properties");
        if (Integer.parseInt(overflow.getProperty("grid.slots")) != capacity)
            throw new IllegalStateException("The overflow manifest claims " + overflow.getProperty("grid.slots")
                    + " grid slots; container " + STOCK_CONTAINER + " holds " + capacity);
        // Round 3: EVERY shipped store, legacy ones included.
        int declared = 0, truncated = 0, legacy = 0, legacyLargest = 0;
        for (JsonElement element : shops) {
            JsonObject shop = element.getAsJsonObject();
            int shopId = shop.get("shopId").getAsInt();
            int count = shop.getAsJsonArray("items").size();
            boolean general = shop.has("isGeneralStore") && shop.get("isGeneralStore").getAsBoolean();
            int cap = general ? capacity - 1 : capacity;
            if (shopId < FIRST_RETAIL_SHOP) { legacy++; legacyLargest = Math.max(legacyLargest, count); }
            if (count > cap) throw new IllegalStateException("Store " + shopId + " ships " + count
                    + " rows, over the " + cap + " the grid gives it");
            String row = overflow.getProperty("store." + shopId);
            if (count == cap) {
                if (row == null) throw new IllegalStateException("Store " + shopId + " fills the grid but is not declared");
                declared++;
                String[] parts = row.split(",");
                if (Integer.parseInt(parts[0].trim()) != count)
                    throw new IllegalStateException("Store " + shopId + " shows " + count + " rows, manifest says " + parts[0]);
                if (Integer.parseInt(parts[1].trim()) > count) truncated++;
            } else if (row != null) {
                throw new IllegalStateException("Store " + shopId + " has " + count + " rows but claims to fill the grid");
            }
        }

        for (String key : pins.keySet())
            if (batch2.containsKey(key) || round2.containsKey(key))
                throw new IllegalStateException("Round-3 pin " + key + " repeats an earlier pin file");

        try (Writer writer = new OutputStreamWriter(
                new FileOutputStream(wt + "/resources/native950/shops3-950.properties"), StandardCharsets.ISO_8859_1)) {
            writer.write("# TOP50 #3 round 3 (stream shops3): SHA-256 of the raw 950 definitions the magic-bean and"
                    + " zemomark stores added, which neither shops-batch2-950.properties nor shopsfix-950.properties"
                    + " pins - new routed merchants (index 18) and new stocked items (index 19)."
                    + " Generated by tools/Shops3PinProbe.java.\n");
            for (Map.Entry<String, String> entry : pins.entrySet()) writer.write(entry.getKey() + "=" + entry.getValue() + "\n");
        }
        System.out.println("pins=" + pins.size() + " newMerchants=" + newMerchants + " newItems=" + newItems
                + " merchants=" + merchants + " identities=" + routed.size() + " rows=" + rows
                + " wikiIdMapped=" + mapped + " gridSlots=" + capacity
                + " storesFillingTheGrid=" + declared + " ofWhichTruncated=" + truncated
                + " legacyStoresChecked=" + legacy + " largestLegacyStore=" + legacyLargest
                + " currencyRows=" + currencyRows + " clientBuyEqualsWiki=" + priceMatches);
    }
}
