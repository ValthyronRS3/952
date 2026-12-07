package com.rs.game.player.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.content.shops.ShopViewer;
import com.rs.utils.DataPaths;
import com.rs.utils.data.parsers.misc.pojos.ShopItem;

import java.io.ByteArrayOutputStream;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

/**
 * Round 6 (stream {@code economy}): the checks and small rules that keep the shop tables honest.
 *
 * <h2>Pins</h2>
 * {@code resources/native950/economy-950.properties} pins, in the shop pin convention
 * ({@code <index>.<archive>.<file>=<sha256 of the raw cache file>}), every cache file this stream
 * depends on and the earlier shop pin files do not already carry: the modern item ids the Convert
 * remap put into the stores, the free-sample containers (2.5.id), component 1265:14 and the client
 * scripts 6088/6092/6108 that draw the free section, plus {@code resource.<file>} pins (SHA-256 of
 * the file bytes) for the wiki-derived tables. The file is disjoint from the batch-2, round-2 and
 * round-3 pin files.
 *
 * <h2>Convert-only ids</h2>
 * 710 items of the 950 cache carry a single inventory option, {@code Convert}: the deprecated
 * pre-rework ids (1127 "Rune platebody": value 1, not wearable; the real item is 45543). Round 6
 * found 210 routed shop rows on them and remapped each to the wiki's Grand Exchange id; this class
 * refuses to boot when any routed store row, free sample, withheld row or declared hidden row is
 * such an id, so a re-harvest cannot bring one back.
 *
 * <h2>Withheld rows</h2>
 * {@code resources/native950/shop-withheld-950.tsv} lists the wiki store rows that are deliberately
 * NOT stocked: the 950 cache values the item at 0 or 1, the client's price script 2720 therefore
 * prints 1, and the wiki sells it for ten times that or more (Thalmund's Wares' Greater ensouled
 * cloth: 1,000,000). The cache carries no retail price for them, so they are neither sold at 1 nor at
 * an invented price. Each row is re-checked at boot: the store must exist under the recorded name
 * and must not stock the item, the cache must still value it at 0 or 1, and the client price must
 * still be a tenth of the wiki's or less. A player who opens such a store is told once which items
 * it does not stock here.
 *
 * <h2>Fork handle</h2>
 * Wiki "Fork handle": "Selecting this option [Buy 4 on the white candle] or using the transaction
 * buttons to attempt to buy exactly 4 white candles at once, will give the player a fork handle
 * rather than any candles. The player will not be charged any coins, and can do this even when not
 * carrying enough coins to purchase any candles. The shop's stock of candles will still be reduced by
 * 4. If there are fewer than 4 candles in stock, or if the player has fewer than 4 backpack spaces,
 * they will not receive a fork handle, but will instead buy as many candles as possible." The client
 * already labels the white candle's option 3 "Buy 4" (script 6089 instructions 212-218).
 */
public final class Native950ShopEconomy {

    static final String PINS = "/native950/economy-950.properties";
    static final String WITHHELD = "shop-withheld-950.tsv";
    static final int WHITE_CANDLE = 36, FORK_HANDLE = 24170, FORK_HANDLE_CANDLES = 4;

    /** One withheld wiki row. */
    public static final class Withheld {
        public final int store, item, cacheValue, clientPrice, wikiPrice;
        public final String cacheName, wikiName, storeName, reason;
        Withheld(String[] c) {
            store = Integer.parseInt(c[0]); item = Integer.parseInt(c[1]); cacheName = c[2]; wikiName = c[3];
            cacheValue = Integer.parseInt(c[4]); clientPrice = Integer.parseInt(c[5]); wikiPrice = Integer.parseInt(c[6]);
            storeName = c[7]; reason = c[8];
        }
    }

    private static Properties pins;
    private static Map<Integer, List<Withheld>> withheld = Collections.emptyMap();
    private static boolean verified;
    private static int convertChecked;

    private Native950ShopEconomy() { }

    // ------------------------------------------------------------------ pins

    static String sha256(byte[] raw) {
        try {
            StringBuilder hash = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) hash.append(String.format("%02x", b & 255));
            return hash.toString();
        } catch (Exception impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    /** The stream's pin file (cache and resource pins), loaded once; no cache access. */
    static synchronized Properties pins() {
        if (pins != null) return pins;
        Properties loaded = new Properties();
        try (InputStream in = Native950ShopEconomy.class.getResourceAsStream(PINS)) {
            if (in == null) throw new IllegalStateException("Missing economy pins " + PINS);
            loaded.load(in);
        } catch (IllegalStateException missing) {
            throw missing;
        } catch (Exception failure) {
            throw new IllegalStateException("Economy pins unreadable", failure);
        }
        pins = loaded;
        return pins;
    }

    /**
     * The bytes of {@code resources/native950/<name>}, refused unless they hash to the
     * {@code resource.<name>} pin. Needs no cache, so the unit tests use it too.
     */
    public static byte[] pinnedResource(String name) {
        String expected = pins().getProperty("resource." + name);
        if (expected == null) throw new IllegalStateException("No resource pin for " + name);
        byte[] raw;
        try (InputStream in = Native950ShopEconomy.class.getResourceAsStream("/native950/" + name)) {
            if (in == null) throw new IllegalStateException("Missing resource " + name);
            ByteArrayOutputStream out = new ByteArrayOutputStream(1 << 16);
            byte[] buffer = new byte[1 << 14];
            for (int n; (n = in.read(buffer)) > 0; ) out.write(buffer, 0, n);
            raw = out.toByteArray();
        } catch (IllegalStateException missing) {
            throw missing;
        } catch (Exception failure) {
            throw new IllegalStateException("Resource unreadable: " + name, failure);
        }
        if (!expected.equals(sha256(raw)))
            throw new IllegalStateException("Changed resource " + name + ": re-run its generator and re-pin it");
        return raw;
    }

    /** True when this stream's pin file carries the cache file {@code index.archive.file}. */
    static boolean pinned(int index, int archive, int file) {
        return pins().containsKey(index + "." + archive + "." + file);
    }

    /** True when any shop pin file (batch 2, round 2, round 3 or this stream's) pins item {@code id}. */
    static boolean itemPinned(int id) {
        return Native950Shops.pinned(19, id >>> 8, id & 255) || pinned(19, id >>> 8, id & 255);
    }

    private static void verifyCachePins() {
        int checked = 0;
        for (String key : pins().stringPropertyNames()) {
            if (key.startsWith("resource.")) continue;
            String[] f = key.split("\\.");
            if (f.length != 3) throw new IllegalStateException("Malformed economy pin " + key);
            int index = Integer.parseInt(f[0]), archive = Integer.parseInt(f[1]), file = Integer.parseInt(f[2]);
            if (Native950Shops.pinned(index, archive, file))
                throw new IllegalStateException("Economy pin " + key + " repeats an earlier shop pin");
            byte[] raw = Cache.STORE.getIndexes()[index].getFile(archive, file);
            if (raw == null) throw new IllegalStateException("Missing economy asset " + key);
            if (!pins().getProperty(key).equals(sha256(raw))) throw new IllegalStateException("Changed economy asset " + key);
            checked++;
        }
        if (checked == 0) throw new IllegalStateException("The economy pin file pins no cache file");
    }

    // ------------------------------------------------------------------ Convert-only ids

    /** True for a 950 item whose inventory option 1 is "Convert": a deprecated pre-rework id. */
    public static boolean convertOnly(int itemId) {
        if (itemId < 0) return false;
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(itemId);
        return d != null && d.inventoryOptions != null && d.inventoryOptions.length > 0 && "Convert".equals(d.inventoryOptions[0]);
    }

    static void refuseConvert(int itemId, String where) {
        convertChecked++;
        if (convertOnly(itemId))
            throw new IllegalStateException(where + " names item " + itemId + " ("
                    + ItemDefinitions.getItemDefinitions(itemId).getName()
                    + "), a Convert-only 950 id; use the wiki GE id (tools/economy_shop_rows_950.py)");
    }

    // ------------------------------------------------------------------ boot verification

    /** Store id to the shipped JSON object, read straight from the data file (no parser state needed). */
    static Map<Integer, JsonObject> shippedStores() {
        Map<Integer, JsonObject> out = new LinkedHashMap<Integer, JsonObject>();
        try (InputStreamReader reader = new InputStreamReader(
                new FileInputStream(DataPaths.resolve(Native950ShopStockLimits.SHOPS_FILE)), StandardCharsets.UTF_8)) {
            JsonArray stores = new JsonParser().parse(reader).getAsJsonArray();
            for (JsonElement element : stores) {
                JsonObject store = element.getAsJsonObject();
                out.put(Integer.valueOf(store.get("shopId").getAsInt()), store);
            }
        } catch (Exception failure) {
            throw new IllegalStateException("Shop store data unreadable for the economy checks", failure);
        }
        return out;
    }

    /** The stores a native merchant route opens. */
    static Set<Integer> routedStores() {
        Set<Integer> out = new HashSet<Integer>();
        for (int npc : Native950Shops.merchantIds()) { int store = Native950Shops.shopId(npc); if (store > 0) out.add(Integer.valueOf(store)); }
        return out;
    }

    static Set<Integer> itemIds(JsonObject store) {
        Set<Integer> ids = new HashSet<Integer>();
        JsonArray items = store.getAsJsonArray("items");
        if (items != null) for (JsonElement e : items) ids.add(Integer.valueOf(e.getAsJsonObject().get("id").getAsInt()));
        return ids;
    }

    /**
     * Called from {@code Native950Shops.verifyCacheBindings} once the earlier shop pins are verified.
     * Throws when any table this stream owns disagrees with the cache or the shipped store data.
     */
    public static synchronized void verify() {
        if (verified) return;
        if (!Cache.isFlatReadOnly()) throw new IllegalStateException("Current950 cache required");
        verifyCachePins();
        Map<Integer, JsonObject> stores = shippedStores();
        Set<Integer> routed = routedStores();
        convertChecked = 0;
        int rows = 0;
        for (Integer id : routed) {
            JsonObject store = stores.get(id);
            if (store == null) throw new IllegalStateException("A merchant routes to store " + id + ", which the shipped data does not have");
            for (Integer item : itemIds(store)) {
                refuseConvert(item.intValue(), "Store " + id + " (" + store.get("name").getAsString() + ")");
                if (!itemPinned(item.intValue())) throw new IllegalStateException("Store " + id + " stocks unpinned item " + item);
                rows++;
            }
        }
        for (Native950ShopStockLimits.Limit limit : Native950ShopStockLimits.limits().values())
            for (int hidden : limit.hiddenIds) refuseConvert(hidden, "The overflow manifest's hidden rows of store " + limit.shopId);
        withheld = loadWithheld(stores, routed);
        Native950FreeSamples.verify(stores, routed);
        for (Native950FreeSamples.Samples samples : Native950FreeSamples.table().values())
            for (int item : samples.items) refuseConvert(item, "The free samples of store " + samples.store);
        Native950GuidePrices.verifyCacheBindings();
        verified = true;
        int withheldRows = 0;
        for (List<Withheld> list : withheld.values()) withheldRows += list.size();
        System.out.println("[Valthyron952] Shop economy: " + rows + " routed rows in " + routed.size()
                + " stores, " + convertChecked + " ids checked, none Convert-only; " + Native950FreeSamples.rows()
                + " free samples in " + Native950FreeSamples.table().size() + " stores on their retail containers; "
                + withheldRows + " wiki rows withheld (cache value 1, no retail price); "
                + Native950GuidePrices.size() + " GE guide prices");
    }

    private static Map<Integer, List<Withheld>> loadWithheld(Map<Integer, JsonObject> stores, Set<Integer> routed) {
        String text = new String(pinnedResource(WITHHELD), StandardCharsets.UTF_8);
        Map<Integer, List<Withheld>> out = new LinkedHashMap<Integer, List<Withheld>>();
        for (String line : text.split("\n")) {
            if (line.isEmpty() || line.startsWith("#")) continue;
            String[] c = line.split("\t");
            if (c.length != 9) throw new IllegalStateException("Malformed withheld row: " + line);
            Withheld w = new Withheld(c);
            JsonObject store = stores.get(Integer.valueOf(w.store));
            if (store == null || !routed.contains(Integer.valueOf(w.store)) || !w.storeName.equals(store.get("name").getAsString()))
                throw new IllegalStateException("Withheld row names store " + w.store + " (" + w.storeName + "), which no merchant routes under that name");
            if (itemIds(store).contains(Integer.valueOf(w.item)))
                throw new IllegalStateException("Store " + w.store + " stocks withheld item " + w.item + " (" + w.wikiName + ")");
            refuseConvert(w.item, "Withheld row of store " + w.store);
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(w.item);
            if (d == null || !w.cacheName.equals(d.getName()))
                throw new IllegalStateException("Withheld item " + w.item + " is " + (d == null ? "absent" : d.getName()) + " in the 950 cache, not " + w.cacheName);
            if (d.getValue() > 1)
                throw new IllegalStateException("Withheld item " + w.item + " now has cache value " + d.getValue() + "; re-run tools/economy_shop_rows_950.py");
            Native950ShopCurrencies.Family family = Native950ShopCurrencies.of(currency(store));
            int client = family == null ? -1 : family.buyPrice(w.item);
            if (client < 1 || (long) client * 10 > w.wikiPrice)
                throw new IllegalStateException("Withheld item " + w.item + " is priced " + client + " by the client; the withholding rule no longer holds");
            List<Withheld> list = out.get(Integer.valueOf(w.store));
            if (list == null) out.put(Integer.valueOf(w.store), list = new ArrayList<Withheld>());
            list.add(w);
        }
        if (out.isEmpty()) throw new IllegalStateException("Empty withheld manifest");
        return Collections.unmodifiableMap(out);
    }

    private static com.rs.utils.data.parsers.misc.pojos.ShopCurrency currency(JsonObject store) {
        return store.has("currency") ? com.rs.utils.data.parsers.misc.pojos.ShopCurrency.valueOf(store.get("currency").getAsString())
                : com.rs.utils.data.parsers.misc.pojos.ShopCurrency.GP;
    }

    /** The withheld rows of a store key (its ironman clone shares them), empty when none. */
    public static List<Withheld> withheld(int storeKey) {
        List<Withheld> list = withheld.get(Integer.valueOf(storeKey));
        if (list == null && storeKey >= Native950ShopRestock.IRONMAN_CLONE_OFFSET)
            list = withheld.get(Integer.valueOf(storeKey - Native950ShopRestock.IRONMAN_CLONE_OFFSET));
        return list == null ? Collections.<Withheld>emptyList() : list;
    }

    /** Every withheld row, by store (tests, reports). */
    public static Map<Integer, List<Withheld>> withheld() { return withheld; }

    private static final Object TOLD = new Object();

    /**
     * Tells a native player, once per store per session, which wiki rows this store does not stock
     * here and why. Silent for every other store.
     */
    @SuppressWarnings("unchecked")
    public static boolean announceWithheld(Player player, ShopViewer shop) {
        if (player == null || !player.isNative950() || shop == null || player.getTemporaryAttributtes() == null) return false;
        int key = Native950ShopRestock.keyOf(shop);
        List<Withheld> rows = key < 0 ? Collections.<Withheld>emptyList() : withheld(key);
        if (rows.isEmpty()) return false;
        Object value = player.getTemporaryAttributtes().get(TOLD);
        Set<Integer> told = value instanceof Set ? (Set<Integer>) value : null;
        if (told == null) player.getTemporaryAttributtes().put(TOLD, told = Collections.synchronizedSet(new HashSet<Integer>()));
        if (!told.add(Integer.valueOf(key))) return false;
        StringBuilder names = new StringBuilder();
        for (int i = 0; i < rows.size(); i++) {
            if (i > 0) names.append(i == rows.size() - 1 ? " and " : ", ");
            names.append(rows.get(i).cacheName);
        }
        player.sendMessage("Not stocked on this server: " + names + " (this revision's cache has no shop price for "
                + (rows.size() == 1 ? "it" : "them") + ").");
        return true;
    }

    // ------------------------------------------------------------------ saved shelves

    /**
     * The 34 stores whose row order round 6 changed (free samples, fork handles and withheld rows out,
     * paid duplicates and hidden rows in; reports/r6-economy-shop-changes.tsv). A shop shelf saved
     * before round 6 (tag 21, version 1) indexes their rows by the old order. The Convert remap alone
     * kept every row in place, so its stores are not listed.
     */
    private static final int[] RELAID_IN_ROUND6 = {2012, 2014, 2015, 2019, 2024, 2025, 2035, 2069, 2072, 2077, 2079, 2084, 2085,
            2086, 2095, 2099, 2100, 2101, 2105, 2107, 2115, 2117, 2122, 2123, 2129, 2142, 2144, 2145, 2151, 2153, 2157, 2176, 2183, 2188};

    /** True for a store key (or its ironman clone) whose row order round 6 changed. */
    public static boolean relaidInRound6(int storeKey) {
        for (int store : RELAID_IN_ROUND6)
            if (storeKey == store || storeKey == store + Native950ShopRestock.IRONMAN_CLONE_OFFSET) return true;
        return false;
    }

    // ------------------------------------------------------------------ fork handle

    /**
     * "Buy 4" on a white candle (wiki "Fork handle"): with at least four candles in stock and four
     * free backpack spaces, the player gets one fork handle, pays nothing, and the candle stock drops
     * by four. Returns false - leaving an ordinary candle purchase to run - in every other case.
     */
    static boolean forkHandle(Player p, ShopViewer shop, int slot, int requested) {
        if (requested != FORK_HANDLE_CANDLES) return false;
        ShopItem row = shop.nativeStock(p, slot);
        if (row == null || row.getId() != WHITE_CANDLE || row.getAmount() < FORK_HANDLE_CANDLES) return false;
        if (p.getInventory().getFreeSlots() < FORK_HANDLE_CANDLES) return false;
        Native950Containers c = Native950Skilling.containers(p);
        if (c == null || !c.ownsInventory(p)) return false;
        Native950Containers.EquipmentChange change = c.prepareItemExchange(new int[0], new int[0], new int[0], new Item[]{new Item(FORK_HANDLE, 1)});
        if (change.result.moved == 0) return false;
        if (!p.getControlerManager().canAddInventoryItem(FORK_HANDLE, 1)) return true;
        if (!Native950ShopTransactions.available(p, shop) || shop.nativeStock(p, slot) != row || row.getAmount() < FORK_HANDLE_CANDLES
                || Native950Skilling.containers(p) != c || !c.ownsInventory(p)) return true;
        if (change.commit().moved == 0) return true;
        shop.nativeSetStock(p, slot, new ShopItem(row.getId(), row.getAmount() - FORK_HANDLE_CANDLES, row.getPrice(), row.isNoBuyback()));
        System.out.println("[Valthyron952] Shop: Buy 4 on the white candle gave a fork handle (candle stock "
                + row.getAmount() + " -> " + (row.getAmount() - FORK_HANDLE_CANDLES) + ", no coins)");
        shop.refreshShop();
        shop.sendInventory(p);
        Native950AchievementEvents.mark(p,349,0);
        return true;
    }

    /** Diagnostics for tests: the number of ids the last {@link #verify()} checked for Convert. */
    static int convertChecked() { return convertChecked; }
}
