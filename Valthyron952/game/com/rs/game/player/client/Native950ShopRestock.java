package com.rs.game.player.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.player.content.shops.ShopViewer;
import com.rs.utils.DataPaths;
import com.rs.utils.data.parsers.misc.ShopsDataParser;

import java.io.FileInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;
import java.util.WeakHashMap;
import java.util.function.LongSupplier;

/**
 * Which shop rows refresh on the daily reset instead of creeping back 1% a minute.
 *
 * <p>Wiki "Shop", <i>Personalised shops</i>: "The following items refresh based on daily reset
 * rather than slowly restock. This happens even without logging out: Runes, Broad arrowheads,
 * Bandit Camp (Wilderness) store." Every other row follows the general-store rule the wiki gives on
 * "General stores" - "converges towards the default stock by 1% of the number of items (with a
 * minimum of 1 item) each minute, based on the in-game clock" - which {@link Native950ShopStock}
 * already runs.
 *
 * <p>The item list is {@code resources/native950/shop-daily-restock-950.properties}: real 950 ids,
 * each checked at boot against the cache's own name and against the shop pin files, so a renamed or
 * missing definition stops the server rather than silently dropping the rule. The Bandit Camp
 * (Wilderness) store has no routed merchant in this world, so it contributes nothing.
 *
 * <p>Verified 16 March 2026 seven-day stock changes override these older rules through
 * {@link Native950WeeklyShopStock}. Its per-store rows carry the explicit wiki caps and daily
 * additions. Unverified rows keep their existing rule until evidence establishes their rates.
 *
 * <p>Reset boundary: midnight UTC, which is what "daily reset" means in RuneScape; the boundary is
 * read from the wall clock once per restock cycle, so a reset lands on the first cycle of the new
 * day whether or not anybody is looking at the shop.
 *
 * <p><b>Round 3 adds the two per-STORE rules the wiki states</b>, from
 * {@code resources/native950/shop-store-restock-950.properties}:
 * <ul>
 * <li><b>Whole-store daily reset.</b> Wiki "Shop", update history, Patch Notes (26 June 2017): "The
 * stock of the following shops now reset at 00:00 game time", listing 19 shops, ten of which are
 * routed in this world. Every row of such a store follows the daily rule, not the 1%-a-minute one.
 * Items a player sold into a general store's free slots are not stock and keep the ordinary
 * decay.</li>
 * <li><b>Shared stock.</b> Wiki "Shop", <i>Personalised shops</i>: "Inexplicably, this does not
 * apply to the Milk Shop as the shop's stock is still shared amongst all players on a given world."
 * That store therefore gets one world shelf instead of one per character
 * ({@link Native950ShopStock#SHARED_OWNER}), and nothing about it is saved with a character.</li>
 * </ul>
 */
public final class Native950ShopRestock {

    static final String MANIFEST = "/native950/shop-daily-restock-950.properties";
    /** Round 3: the per-store rules (whole-store daily reset, shared stock). */
    static final String STORE_MANIFEST = "/native950/shop-store-restock-950.properties";
    static final long DAY_MILLIS = 86_400_000L;

    /** The offset {@code ShopsDataParser.loadShops} gives every store's ironman clone. */
    static final int IRONMAN_CLONE_OFFSET = 1000;

    private static Map<Integer, String> daily = Collections.emptyMap();
    private static Map<Integer, String> dailyStores = Collections.emptyMap();
    private static Map<Integer, String> sharedStores = Collections.emptyMap();
    private static Map<String, String> dailyRows = Collections.emptyMap();
    private static Map<String, Integer> pacedRows = Collections.emptyMap();
    /**
     * Store key per live viewer, resolved once: {@code ShopsDataParser.keyOf} is a linear scan.
     *
     * <p>Weak, not identity-strong. {@code ShopsDataParser.resetShops()} - the {@code ;;reloadshops}
     * development command - drops every {@link ShopViewer} and builds 648 new ones, and a strong map
     * kept each dead viewer alive for the life of the process, one generation per reload. {@link
     * ShopViewer} declares no {@code equals}/{@code hashCode}, so a {@link WeakHashMap} keys by
     * identity exactly as the {@code IdentityHashMap} here did and additionally lets a discarded
     * viewer's entry go. A cleared entry is only a cache miss: {@link #keyOf} resolves it again.
     */
    private static final Map<ShopViewer, Integer> KEYS = new WeakHashMap<ShopViewer, Integer>();
    private static boolean verified;
    private static long lastDay = Long.MIN_VALUE;
    private static LongSupplier clock = new LongSupplier() {
        public long getAsLong() { return System.currentTimeMillis(); }
    };

    private Native950ShopRestock() { }

    /** Loads and checks the daily-refresh list; called once the shop pins are verified. */
    public static synchronized void verify() {
        if (verified) return;
        Properties manifest = new Properties();
        try (InputStream in = Native950ShopRestock.class.getResourceAsStream(MANIFEST)) {
            if (in == null) throw new IllegalStateException("Missing daily shop restock manifest");
            manifest.load(in);
        } catch (Exception failure) {
            throw new IllegalStateException("Daily shop restock manifest unreadable", failure);
        }
        Map<Integer, String> found = new LinkedHashMap<Integer, String>();
        for (String key : manifest.stringPropertyNames()) {
            if (!key.startsWith("item.")) throw new IllegalStateException("Unknown daily restock key " + key);
            int id = Integer.parseInt(key.substring("item.".length()));
            String name = manifest.getProperty(key).trim();
            ItemDefinitions defs = ItemDefinitions.getItemDefinitions(id);
            if (defs == null || defs.getName() == null || !name.equals(defs.getName()))
                throw new IllegalStateException("Daily restock item " + id + " is "
                        + (defs == null ? "absent" : defs.getName()) + " in the 950 cache, not " + name);
            if (!Native950Shops.pinned(19, id >>> 8, id & 255))
                throw new IllegalStateException("Daily restock item " + id + " (" + name + ") is not pinned");
            found.put(Integer.valueOf(id), name);
        }
        if (found.isEmpty()) throw new IllegalStateException("Empty daily shop restock manifest");
        daily = Collections.unmodifiableMap(found);
        verifyStores();
        Native950WeeklyShopStock.verify();
        verified = true;
        System.out.println("[Valthyron952] Shop restock: " + found.size()
                + " item rows refresh at the daily reset; " + dailyStores.size()
                + " whole stores reset at 00:00 game time (wiki, 26 June 2017); " + sharedStores.size()
                + " store(s) keep one shelf for the whole world; everything else creeps 1% a minute");
    }

    /**
     * The per-store manifest, checked against the shipped store data: the store must exist and still
     * carry exactly the recorded name, so a re-harvest that renumbers a store stops the server
     * rather than losing its rule.
     */
    private static void verifyStores() {
        Properties manifest = new Properties();
        try (InputStream in = Native950ShopRestock.class.getResourceAsStream(STORE_MANIFEST)) {
            if (in == null) throw new IllegalStateException("Missing per-store shop restock manifest");
            manifest.load(in);
        } catch (Exception failure) {
            throw new IllegalStateException("Per-store shop restock manifest unreadable", failure);
        }
        Map<Integer, String> names = new HashMap<Integer, String>();
        Map<Integer, JsonObject> definitions = new HashMap<Integer, JsonObject>();
        try (InputStreamReader reader = new InputStreamReader(
                new FileInputStream(DataPaths.resolve(Native950ShopStockLimits.SHOPS_FILE)), StandardCharsets.UTF_8)) {
            JsonArray stores = new JsonParser().parse(reader).getAsJsonArray();
            for (JsonElement element : stores) {
                JsonObject store = element.getAsJsonObject();
                definitions.put(store.get("shopId").getAsInt(),store);
                names.put(Integer.valueOf(store.get("shopId").getAsInt()),
                        store.has("name") ? store.get("name").getAsString() : "");
            }
        } catch (Exception failure) {
            throw new IllegalStateException("Shop store data unreadable for the per-store restock check", failure);
        }
        Map<Integer, String> dailyFound = new LinkedHashMap<Integer, String>();
        Map<Integer, String> sharedFound = new LinkedHashMap<Integer, String>();
        Map<String, String> rowsFound = new LinkedHashMap<String, String>();
        Map<String, Integer> pacedFound = new LinkedHashMap<String, Integer>();
        for (String key : manifest.stringPropertyNames()) {
            if(key.startsWith("paced.")){
                String[] parts=key.split("\\."),label=manifest.getProperty(key).split("\\|",-1);
                if(parts.length!=3||label.length!=3)throw new IllegalStateException("Invalid paced shop row "+key);
                String[] rate=label[0].split(",");if(rate.length!=2)throw new IllegalStateException("Invalid paced shop rate "+key);
                int shopId=Integer.parseInt(parts[1]),itemId=Integer.parseInt(parts[2]),cap=Integer.parseInt(rate[0]),minutes=Integer.parseInt(rate[1]);boolean stocked=false;
                JsonObject definition=definitions.get(shopId);
                if(definition!=null)for(JsonElement item:definition.getAsJsonArray("items")){
                    JsonObject row=item.getAsJsonObject();if(row.get("id").getAsInt()==itemId&&row.get("amount").getAsInt()==cap)stocked=true;
                }
                if(!stocked||cap<1||minutes<1||minutes>10080||!label[1].equals(names.get(shopId))
                        ||!label[2].equals(ItemDefinitions.getItemDefinitions(itemId).getName())||!Native950Shops.pinned(19,itemId>>>8,itemId&255))
                    throw new IllegalStateException("Changed paced shop row "+key);
                pacedFound.put(shopId+"."+itemId,minutes);continue;
            }
            if(key.startsWith("row.")){
                String[] parts=key.split("\\."),label=manifest.getProperty(key).split("\\|",-1);
                if(parts.length!=3||label.length!=2)throw new IllegalStateException("Invalid daily shop row "+key);
                int shopId=Integer.parseInt(parts[1]),itemId=Integer.parseInt(parts[2]);boolean stocked=false;
                JsonObject definition=definitions.get(shopId);
                if(definition!=null)for(JsonElement item:definition.getAsJsonArray("items"))if(item.getAsJsonObject().get("id").getAsInt()==itemId)stocked=true;
                if(!stocked||!label[0].equals(names.get(shopId))||!label[1].equals(ItemDefinitions.getItemDefinitions(itemId).getName())
                        ||!Native950Shops.pinned(19,itemId>>>8,itemId&255))throw new IllegalStateException("Changed daily shop row "+key);
                rowsFound.put(shopId+"."+itemId,label[1]);continue;
            }
            Map<Integer, String> target;
            if (key.startsWith("daily.")) target = dailyFound;
            else if (key.startsWith("shared.")) target = sharedFound;
            else throw new IllegalStateException("Unknown per-store restock key " + key);
            int shopId = Integer.parseInt(key.substring(key.indexOf('.') + 1));
            String name = manifest.getProperty(key).trim();
            String shipped = names.get(Integer.valueOf(shopId));
            if (shipped == null)
                throw new IllegalStateException("Per-store restock rule names store " + shopId
                        + " (" + name + "), which the shipped store data does not have");
            if (!name.equals(shipped))
                throw new IllegalStateException("Per-store restock rule calls store " + shopId + " '" + name
                        + "'; the shipped store data calls it '" + shipped + "'");
            target.put(Integer.valueOf(shopId), name);
        }
        for (Integer shopId : sharedFound.keySet())
            if (dailyFound.containsKey(shopId))
                throw new IllegalStateException("Store " + shopId + " is declared both daily and shared");
        dailyStores = Collections.unmodifiableMap(dailyFound);
        dailyRows = Collections.unmodifiableMap(rowsFound);
        pacedRows = Collections.unmodifiableMap(pacedFound);
        sharedStores = Collections.unmodifiableMap(sharedFound);
    }

    /** The store key a viewer belongs to, resolved once per viewer; -1 when it is not a shipped store. */
    static synchronized int keyOf(ShopViewer shop) {
        if (shop == null) return -1;
        Integer known = KEYS.get(shop);
        if (known != null) return known.intValue();
        int key = ShopsDataParser.keyOf(shop);
        if (key >= 0) KEYS.put(shop, Integer.valueOf(key));
        return key;
    }

    private static boolean declared(Map<Integer, String> rules, ShopViewer shop) {
        if (rules.isEmpty() || shop == null) return false;
        int key = keyOf(shop);
        if (key < 0) return false;
        return rules.containsKey(Integer.valueOf(key))
                || key >= IRONMAN_CLONE_OFFSET && rules.containsKey(Integer.valueOf(key - IRONMAN_CLONE_OFFSET));
    }

    /**
     * True for a store whose whole stock resets at 00:00 game time (wiki, 26 June 2017) rather than
     * creeping back 1% a minute.
     */
    public static boolean refreshesDailyStore(ShopViewer shop) { return declared(dailyStores, shop); }

    /**
     * True for a store the wiki keeps shared across the world rather than personalised (the Milk
     * Shop). Such a store gets one shelf for everybody and is never written to a character's save.
     */
    public static boolean sharedStock(ShopViewer shop) { return declared(sharedStores, shop); }

    /** The declared whole-store daily resets, store key to name. */
    public static Map<Integer, String> dailyStores() { return dailyStores; }

    /** The declared shared-stock stores, store key to name. */
    public static Map<Integer, String> sharedStores() { return sharedStores; }

    /** True for a row the wiki refreshes at the daily reset rather than by the 1%-a-minute rule. */
    public static boolean refreshesDaily(int itemId) { return daily.containsKey(Integer.valueOf(itemId)); }
    static boolean refreshesDaily(ShopViewer shop,int itemId){
        int key=keyOf(shop);return refreshesDaily(itemId)||dailyRows.containsKey(key+"."+itemId)
                ||key>=IRONMAN_CLONE_OFFSET&&dailyRows.containsKey((key-IRONMAN_CLONE_OFFSET)+"."+itemId);
    }

    /** Real-time row cadence; the anchor is owned and persisted by the personal shelf. */
    static int pacedMinutes(ShopViewer shop,int itemId){
        int key=keyOf(shop);Integer rate=pacedRows.get(key+"."+itemId);
        if(rate==null&&key>=IRONMAN_CLONE_OFFSET)rate=pacedRows.get((key-IRONMAN_CLONE_OFFSET)+"."+itemId);
        return rate==null?0:rate;
    }

    /** The verified list, id to 950 name. */
    public static Map<Integer, String> dailyItems() { return daily; }

    /**
     * True once per UTC day, on the first restock cycle that sees a new day. The very first call
     * only records the day, so a server start is not a reset.
     */
    public static synchronized boolean consumeDayBoundary() { return consumeElapsedDays() > 0; }

    static synchronized long currentDay(){return Math.floorDiv(clock.getAsLong(),DAY_MILLIS);}

    /** Counts missed UTC boundaries, with no reset on startup or a backwards clock adjustment. */
    static synchronized int consumeElapsedDays() {
        long day = Math.floorDiv(clock.getAsLong(), DAY_MILLIS);
        if (lastDay == Long.MIN_VALUE) { lastDay = day; return 0; }
        if (day <= lastDay) return 0;
        int elapsed = (int) Math.min(7L, day - lastDay);
        lastDay = day;
        return elapsed;
    }

    /** Test seam: the wall clock the day boundary is read from. */
    static synchronized void clock(LongSupplier source) {
        clock = source == null ? new LongSupplier() {
            public long getAsLong() { return System.currentTimeMillis(); }
        } : source;
        lastDay = Long.MIN_VALUE;
    }
}
