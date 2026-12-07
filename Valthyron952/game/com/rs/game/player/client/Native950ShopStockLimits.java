package com.rs.game.player.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ItemsContainerDefinitions;
import com.rs.game.player.Player;
import com.rs.game.player.content.shops.ShopViewer;
import com.rs.utils.DataPaths;

import java.io.FileInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

/**
 * The shop stock grid's real capacity, and the stores whose wiki page does not fit in it.
 *
 * <p>The 1265 screen draws whatever items container varp 304 names, and for a shop that is
 * container 139, which {@code ItemsContainerDefinitions} declares with <b>40</b> slots. None of the
 * shop scripts (6083/6087/6089/6093, or the price scripts 2720/6077/12750) carries the container id
 * or a page offset - 6087 takes the container from the varp - so the server chooses the container,
 * and there is no second shop container or paging argument in the cache to choose. Binding one of
 * the 59 unrelated containers the cache happens to declare longer than 40 slots would be inventing
 * a binding, so the grid stays 40 rows wide.
 *
 * <p><b>Round 3 settled the question from the client's side</b> ({@code tools/Shops3GridProbe.java},
 * {@code tools/shops3_shop_scripts.py}):
 * <ul>
 * <li>the layout script 6087 loops to {@code inv_size(container)} and calls 6089 once per slot, so
 * the number of rows the client draws is the container's own declared length - the 40 is container
 * 139's, not a constant in the script;</li>
 * <li>not one of interface 1265's 218 components carries a static {@code invTransmitList} or
 * {@code onInvTransmitHook}: both sections of the screen are built at run time by 6087;</li>
 * <li>twelve scripts read varp 304 and <b>none writes it</b>. The only shop varp the client sets is
 * 303, the Buy/Sell tab. There is no page button and no client-side container switch.</li>
 * </ul>
 * So the row count of a section is the server's choice of container and nothing else.
 *
 * <p><b>The screen does have a second section, and this server leaves it empty</b> (corrected in the
 * verification pass; it is why the grid is 40 rows and not more). 6087 is called with
 * (varp 304, varp 305, varp 303, varbit 252672) by 6083/6084/6085/6093: its first loop draws the
 * container in <b>varp 305</b> and its second the container in varp 304, and the cell scripts
 * 6088/6089 choose their components by comparing the container they were handed to varp 305 -
 * 1265:14-18 for that section, 1265:20-25 for the varp-304 one - which 6087 then stacks inside the
 * scroll layer 1265:12 (it sets 1265:13's height to the first section's, moves 1265:19 below it and
 * sets the scroll size to their sum). {@code ShopViewer.sendStore} sends varp 305 = -1, so the first
 * loop is skipped and one section is drawn.
 *
 * <p><b>That second section is not a second page of stock, and the overflow must not go in it.</b>
 * 6089 chooses a cell's options and its price text by the same comparison it chooses the component
 * family with. When the container it was handed is varp 305's it writes the literal price text
 * <b>"Free!"</b> (instructions 484-489) and sets the options <b>Take 1 / Take 5 / Take 10 / Take 50
 * / Take 500 / Take All</b> (189-246); the varp-304 section gets "Buy ..." with a price from script
 * 2720, and the backpack gets "Sell ...". The upper section is a free-collection list. Sending a
 * truncated store's purchasable rows there would label them free to the player and leave the server
 * either charging for an item the client says is free or giving stock away, so this is a refusal on
 * the client's own evidence rather than a deferral: the truncation below stands and stays visible.
 * Round 6 binds that section to what it is for: {@link Native950FreeSamples} sends each store's wiki
 * free samples there, on the store's retail free-sample container (varp 305).
 * Pinned by {@code Native950ShopRoundThreeTest#theSecondSectionIsAFreeCollectionSectionNotASecondPageOfStock}
 * against {@code reports/r3-shops3-ui-scripts.json}.
 *
 * <p>What changes here is that the truncation is no longer silent. The harvester records every row
 * past slot 40 in {@code reports/r2-shopsfix-stock-overflow.tsv} and declares the stores that fill
 * the grid in {@code resources/native950/shop-stock-overflow-950.properties}; this class reads
 * container 139's length back from the cache, checks the shipped store data against both, and
 * <b>refuses to boot</b> when a store ships more rows than the grid can show or fills the grid
 * without being declared. A wiki edit that adds a 41st row therefore stops the server instead of
 * dropping an item nobody notices, and a player who opens one of the declared stores is told once
 * that the shop's list is longer than the window.
 *
 * <p>Round 3 widened that check to <b>every</b> shipped store. Round 2 only inspected stores with id
 * {@value #FIRST_RETAIL_SHOP} and above, so the 131 shipped legacy stores could have grown past the
 * grid and lost rows silently. None is near the limit today (the largest is 36 rows), which is
 * exactly why the check is cheap to make complete.
 */
public final class Native950ShopStockLimits {

    /** The shop stock container the screen is pointed at (varp 304); its length comes from the cache. */
    public static final int STOCK_CONTAINER = 139;

    static final String MANIFEST = "/native950/shop-stock-overflow-950.properties";
    static final String SHOPS_FILE = "items/shops.json";

    /** Stores harvested from the wiki start here; below it are the shipped private-server stores. */
    static final int FIRST_RETAIL_SHOP = 2000;

    /** One declared store: how many rows the grid shows, how many the wiki page has, and which are lost. */
    public static final class Limit {
        public final int shopId, shown, wikiRows;
        public final String name;
        /** The 950 id of every wiki row past the grid, in wiki order; empty when nothing is hidden. */
        public final int[] hiddenIds;
        Limit(int shopId, int shown, int wikiRows, String name, int[] hiddenIds) {
            this.shopId = shopId; this.shown = shown; this.wikiRows = wikiRows; this.name = name; this.hiddenIds = hiddenIds;
        }
        /** Rows the wiki lists that the grid cannot show. */
        public int hidden() { return Math.max(0, wikiRows - shown); }
    }

    /** How many of a truncated store's hidden rows the opening message names before saying "and N more". */
    static final int NAMED_HIDDEN_ROWS = 3;

    private static int capacity = -1;
    private static Map<Integer, Limit> limits = Collections.emptyMap();
    private static Map<String, Limit> byName = Collections.emptyMap();
    private static boolean verified;

    private Native950ShopStockLimits() { }

    /** Container 139's declared length, read from the cache; -1 before {@link #verify()} has run. */
    public static int capacity() { return capacity; }

    /** The declared limit for a store id, or null when the store does not fill the grid. */
    public static Limit limit(int shopId) { return limits.get(Integer.valueOf(shopId)); }

    /** Every store that fills the grid, in store order. */
    public static Map<Integer, Limit> limits() { return limits; }

    /**
     * Reads the grid's capacity from the cache and checks every shipped retail store against the
     * declared manifest. Throws when a store would be truncated silently.
     */
    public static synchronized void verify() {
        if (verified) return;
        ItemsContainerDefinitions container = ItemsContainerDefinitions.getItemsContainerDefinitions(STOCK_CONTAINER);
        if (container == null || container.length <= 0)
            throw new IllegalStateException("The 950 cache does not define shop stock container " + STOCK_CONTAINER);
        Properties manifest = new Properties();
        try (InputStream in = Native950ShopStockLimits.class.getResourceAsStream(MANIFEST)) {
            if (in == null) throw new IllegalStateException("Missing shop stock overflow manifest");
            manifest.load(in);
        } catch (Exception failure) {
            throw new IllegalStateException("Shop stock overflow manifest unreadable", failure);
        }
        int declaredSlots = Integer.parseInt(manifest.getProperty("grid.slots", "-1"));
        if (declaredSlots != container.length)
            throw new IllegalStateException("The shop stock manifest claims " + declaredSlots
                    + " grid slots; container " + STOCK_CONTAINER + " declares " + container.length);

        Map<Integer, Limit> found = new LinkedHashMap<Integer, Limit>();
        Map<Integer, Integer> shipped = new HashMap<Integer, Integer>();
        JsonArray stores;
        try (InputStreamReader reader = new InputStreamReader(
                new FileInputStream(DataPaths.resolve(SHOPS_FILE)), StandardCharsets.UTF_8)) {
            stores = new JsonParser().parse(reader).getAsJsonArray();
        } catch (Exception failure) {
            throw new IllegalStateException("Shop store data unreadable for the stock-grid check", failure);
        }
        int legacy = 0, largestLegacy = 0;
        for (JsonElement element : stores) {
            JsonObject store = element.getAsJsonObject();
            int shopId = store.get("shopId").getAsInt();
            JsonArray items = store.getAsJsonArray("items");
            int count = items == null ? 0 : items.size();
            String name = store.has("name") ? store.get("name").getAsString() : String.valueOf(shopId);
            shipped.put(Integer.valueOf(shopId), Integer.valueOf(count));
            if (shopId < FIRST_RETAIL_SHOP) { legacy++; if (count > largestLegacy) largestLegacy = count; }
            // A general store buys anything tradeable into a free slot, and the stock and the
            // items a player sells it share the same grid, so it may only fill it to one short.
            boolean general = store.has("isGeneralStore") && store.get("isGeneralStore").getAsBoolean();
            int cap = general ? container.length - 1 : container.length;
            if (count > cap)
                throw new IllegalStateException("Store " + shopId + " (" + name + ") ships " + count
                        + " rows; the 1265 stock grid holds " + cap + " for a store of its kind"
                        + ". Re-run tools/shops_name_map_950.py so the rows past the grid are recorded.");
            String row = manifest.getProperty("store." + shopId);
            if (count == cap) {
                if (row == null)
                    throw new IllegalStateException("Store " + shopId + " (" + name + ") fills the "
                            + cap + " rows the stock grid gives it but is not declared in the overflow manifest");
                String[] parts = row.split(",");
                int shown = Integer.parseInt(parts[0].trim()), wikiRows = Integer.parseInt(parts[1].trim());
                if (shown != count)
                    throw new IllegalStateException("Store " + shopId + " (" + name + ") shows " + count
                            + " rows; the overflow manifest says " + shown);
                int[] hiddenIds = hiddenIds(shopId, name, parts, wikiRows - shown);
                found.put(Integer.valueOf(shopId), new Limit(shopId, shown, wikiRows, name, hiddenIds));
            } else if (row != null) {
                throw new IllegalStateException("Store " + shopId + " (" + name + ") has " + count
                        + " rows but the overflow manifest declares it full");
            }
        }
        for (String key : manifest.stringPropertyNames()) {
            if (!key.startsWith("store.")) continue;
            Integer shopId = Integer.valueOf(key.substring("store.".length()));
            if (!shipped.containsKey(shopId))
                throw new IllegalStateException("The overflow manifest declares store " + shopId
                        + ", which the shipped store data does not have");
        }
        if (ShopViewer.nativeMaxShopItems() != container.length)
            throw new IllegalStateException("ShopViewer sizes a general store's free slots by "
                    + ShopViewer.nativeMaxShopItems() + "; container " + STOCK_CONTAINER + " holds " + container.length);
        Map<String, Limit> named = new LinkedHashMap<String, Limit>();
        for (Limit limit : found.values()) named.put(limit.name, limit);
        capacity = container.length;
        limits = Collections.unmodifiableMap(found);
        byName = Collections.unmodifiableMap(named);
        verified = true;
        int truncated = 0;
        for (Limit limit : found.values()) if (limit.hidden() > 0) truncated++;
        System.out.println("[Valthyron952] Shop stock grid: container " + STOCK_CONTAINER + " holds "
                + container.length + " rows; " + shipped.size() + " stores checked (" + legacy
                + " legacy, largest " + largestLegacy + " rows), " + found.size() + " fill the grid, "
                + truncated + " of them have more on the wiki (see reports/r3-shops3-stock-overflow.tsv)");
    }

    /**
     * The hidden rows a manifest line names, checked against what the line itself claims is hidden
     * and against the cache: an id with no 950 definition, or a count that does not match
     * {@code wikiRows - shown}, stops the server rather than mis-naming a row to the player.
     */
    private static int[] hiddenIds(int shopId, String name, String[] parts, int expected) {
        String list = parts.length > 2 ? parts[2].trim() : "";
        String[] cells = list.isEmpty() ? new String[0] : list.split("\\s+");
        if (cells.length != expected)
            throw new IllegalStateException("Store " + shopId + " (" + name + ") hides " + expected
                    + " rows; the overflow manifest names " + cells.length);
        int[] ids = new int[cells.length];
        for (int i = 0; i < cells.length; i++) {
            ids[i] = Integer.parseInt(cells[i]);
            ItemDefinitions item = ItemDefinitions.getItemDefinitions(ids[i]);
            if (item == null || item.getName() == null || item.getName().isEmpty() || "null".equals(item.getName()))
                throw new IllegalStateException("Store " + shopId + " (" + name + ") names hidden row "
                        + ids[i] + ", which the 950 cache has no item for");
        }
        return ids;
    }

    /** Key under which a player is remembered as already told about a store's hidden rows. */
    private static final Object TOLD = new Object();

    /** The offset {@code ShopsDataParser.loadShops} gives every store's ironman clone. */
    static final int IRONMAN_CLONE_OFFSET = 1000;

    /**
     * Tells the player, once per store per session, that this shop's list is longer than the
     * window. Silent for every store whose rows all fit.
     */
    public static boolean announce(Player player, ShopViewer shop) {
        if (player == null || !player.isNative950() || shop == null || player.getTemporaryAttributtes() == null) return false;
        Limit limit = declaredFor(shop);
        if (limit == null || limit.hidden() <= 0) return false;
        if (!told(player).add(Integer.valueOf(limit.shopId))) return false;
        player.sendMessage("This shop's counter only holds " + limit.shown + " lines; "
                + limit.hidden() + " more of its " + limit.wikiRows + " are not on this screen.");
        // Round 3: name what is missing. A count alone still leaves the player guessing which item
        // the shop should have and does not; the manifest carries every hidden row's 950 id.
        String named = names(limit);
        if (!named.isEmpty()) player.sendMessage("Not shown: " + named + ".");
        return true;
    }

    /** The first {@link #NAMED_HIDDEN_ROWS} hidden rows by 950 name, then "and N more". */
    static String names(Limit limit) {
        if (limit == null || limit.hiddenIds.length == 0) return "";
        StringBuilder out = new StringBuilder();
        int named = Math.min(NAMED_HIDDEN_ROWS, limit.hiddenIds.length);
        for (int i = 0; i < named; i++) {
            if (i > 0) out.append(i == named - 1 && limit.hiddenIds.length == named ? " and " : ", ");
            ItemDefinitions item = ItemDefinitions.getItemDefinitions(limit.hiddenIds[i]);
            out.append(item == null ? String.valueOf(limit.hiddenIds[i]) : item.getName());
        }
        if (limit.hiddenIds.length > named) out.append(" and ").append(limit.hiddenIds.length - named).append(" more");
        return out.toString();
    }

    /**
     * The declared limit of the store {@code shop} really is, or null.
     *
     * <p>A {@code ShopViewer} does not carry its store key, and the wiki page title it is named
     * after is shared by the ironman clone - correctly, the same rows are hidden on both. It is
     * <b>not</b> unique across the shipped data, though: stores 8 and 108 are also called
     * "Lowe's Archery Emporium" and carry 23 rows each, which all fit. So the name only selects a
     * candidate and the store key confirms it, or its ironman clone
     * ({@code ShopsDataParser.loadShops} clones every store at +{@value #IRONMAN_CLONE_OFFSET}).
     */
    static Limit declaredFor(ShopViewer shop) {
        Limit limit = shop == null ? null : byName.get(shop.getName());
        if (limit == null) return null;
        int key = com.rs.utils.data.parsers.misc.ShopsDataParser.keyOf(shop);
        return key == limit.shopId || key == limit.shopId + IRONMAN_CLONE_OFFSET ? limit : null;
    }

    @SuppressWarnings("unchecked")
    private static java.util.Set<Integer> told(Player player) {
        Object value = player.getTemporaryAttributtes().get(TOLD);
        if (value instanceof java.util.Set) return (java.util.Set<Integer>) value;
        java.util.Set<Integer> fresh = Collections.synchronizedSet(new java.util.HashSet<Integer>());
        player.getTemporaryAttributtes().put(TOLD, fresh);
        return fresh;
    }

    /** True once this player has been told about {@code shopId}'s hidden rows this session (tests). */
    public static boolean toldAbout(Player player, int shopId) {
        return player != null && player.getTemporaryAttributtes() != null
                && told(player).contains(Integer.valueOf(shopId));
    }
}
