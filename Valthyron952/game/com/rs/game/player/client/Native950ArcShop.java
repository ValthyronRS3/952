package com.rs.game.player.client;

import com.google.gson.Gson;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.content.shops.ShopViewer;
import com.rs.network.protocol.modern950.Native950Actions;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.utils.data.parsers.misc.pojos.ShopItem;
import com.rs.utils.data.parsers.misc.pojos.ShopPojo;
import io.netty.channel.Channel;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * big8 PASS 2 (arc): the Arc merchants on the retail shop screen (interface 1265) instead of pass 1's chatbox sale.
 *
 * <p><b>What the 950 client expects, read from its own scripts and inv definitions.</b> The Arc stores are ordinary
 * 1265 shops in client currency code <b>6 = chimes</b>:
 * <ul>
 *   <li>Script 12750 (held amount) case 6 reads <b>varp 6528</b> - the same varp the currency pouch (script 14966,
 *       currency DB row 2067 "chimes", item 37753) reads, i.e. the pouch balance.</li>
 *   <li>Script 6077 (Sell tab price): gosub 12649(6) = 1, so the percentage of the item's value the shop pays is
 *       enum 11422[varbit 33145] (10 / 11 / 12 by Commodity sell price increase tier), plus enum 11746[stock
 *       container] (811 and 813: +1) and a flat enum 11747[stock container] (812: +4); at least 1. Bundle of bamboo
 *       (value 100) therefore pays 10/11/12 - the wiki's Bamboo Market 101 table - and Wan Pian pays 1 + 4 = 5 for a
 *       sea shell, "5 chimes each, instead of 1 chime on Waiko".</li>
 *   <li>Script 2720 (Buy tab price) has no code-6 branch: the item's value ({@link Native950ShopPrices#buy}).</li>
 *   <li>The retail stock containers are the cache inv definitions whose authored stock lists are exactly each wiki
 *       store's rows ({@link #STORES}): 798 fish/oils, 800 bamboo, 801 salts, 802 tortle goods, 804 Tang, 808
 *       berries, 809 seeds, 810 energies, 811 Tuai Leit bamboo, 812 flotsam, 813 Sinuman; and two one-row "Free!"
 *       sections (varp 305): 799 Wushanko fishing bait x100 (Salmon Max) and 803 tortle traps x50 ('Reggie').</li>
 * </ul>
 *
 * <p><b>Rules (wiki store pages, Chimes).</b> Every store starts with 0 of each row and "any item that was sold to the
 * shop by the player will be kept permanently and will not reset": the player's own shelf is saved (tag 65). Sales pay
 * into the currency pouch and count against the daily trade cap ("Initially, a maximum of 20,000 chimes can be earned
 * per day through trade"); a sale stops at the cap. Buying back costs the item's value in chimes from the pouch.
 * The free rows refill by the general store rule (1% of the base, at least one, per minute) - the wiki publishes no
 * separate rate - and are kept in memory only.
 *
 * <p>The screen itself is the engine's {@link ShopViewer} (IF_OPENSUB 1265, the frame title script 8420, the tab and
 * close handling of {@link Native950ShopUi}); this subclass sends the Arc container, the currency code and the chime
 * balance before the screen opens, and replaces the transactions (which move pouch chimes, not an item).
 */
final class Native950ArcShop extends ShopViewer {
    static final int CURRENCY_CODE = 6, CHIMES_VARP = 6528, COMMODITY_VARBIT = 33145;
    static final int PERCENT_ENUM = 11422, BONUS_PERCENT_ENUM = 11746, BONUS_FLAT_ENUM = 11747, FIXED_SELL_ENUM = 1441;
    static final int SHOP = 1265, STOCK_GRID = 20, FREE_GRID = 14, GRID_EVENTS = 2097406;
    static final int STOCK_VARP = 304, FREE_VARP = 305, CURRENCY_VARP = 306, SELECTED_CONTAINER_VARP = 299, SELECTED_SLOT_VARP = 301;
    /** Grid option amounts (scripts 6089/6093): option 2..7 = 1, 5, 10, 50, 500, All. */
    static final int[] AMOUNTS = {0, 0, 1, 5, 10, 50, 500, Integer.MAX_VALUE};

    /** One Arc store: its merchant, wiki name, retail stock container and optional free container. */
    static final class Store {
        final int npc, container, freeContainer; final String name;
        Store(int npc, String name, int container, int freeContainer) { this.npc = npc; this.name = name; this.container = container; this.freeContainer = freeContainer; }
    }

    static final Store[] STORES = {
            new Store(22981, "Bamboo Market 101", 800, -1),
            new Store(22980, "Fish Oil Sales", 798, 799),
            new Store(22982, "Salty Goods", 801, -1),
            new Store(22983, "Torts R Us", 802, 803),
            new Store(22984, "Tang Chufang", 804, -1),
            new Store(23372, "Power of the Ancestors", 810, -1),
            new Store(23370, "Terri's Merry Berry Bar", 808, -1),
            new Store(23371, "Ani's Seed Store by the Sea Shore", 809, -1),
            new Store(23369, "Big Bada Bamboo", 811, -1),
            new Store(23396, "Sweet Goods", 813, -1),
            new Store(23397, "The Junk of One Cyclops", 812, -1),
            new Store(23446, "Spirited Away", 814, -1),
    };


    private static final Map<Integer, Native950ArcShop> BY_NPC = new LinkedHashMap<>();
    private static Object loadedFor;
    /** Free rows taken per player: container -> {taken, minute of the last refill step}. */
    private static final Map<Player, Map<Integer, long[]>> FREE_TAKEN = new WeakHashMap<>();
    static volatile java.util.function.LongSupplier minuteClock = () -> Math.floorDiv(com.rs.utils.Utils.currentTimeMillis(), 60_000L);

    final Store store;
    final int[] items;
    final int[] freeItems, freeBase;

    private Native950ArcShop(Store store, ShopPojo pojo, int[] items, int[] freeItems, int[] freeBase) {
        super(pojo);
        this.store = store; this.items = items; this.freeItems = freeItems; this.freeBase = freeBase;
    }

    // ------------------------------------------------------------------ cache-derived store table

    /** The stock list an inv definition authors (opcode 21: u8 count, then u24 obj + u16 num), or null. */
    static int[][] cacheStock(int container) {
        byte[] raw = Cache.STORE.getIndexes()[2].getFile(5, container);
        if (raw == null) return null;
        int i = 0; int[][] out = null;
        while (i < raw.length) {
            int op = raw[i++] & 255;
            if (op == 0) break;
            if (op == 2) { i += 2; continue; }
            if (op == 21) {
                int n = raw[i++] & 255; out = new int[][]{new int[n], new int[n]};
                for (int k = 0; k < n; k++) {
                    out[0][k] = ((raw[i] & 255) << 16) | ((raw[i + 1] & 255) << 8) | (raw[i + 2] & 255);
                    out[1][k] = ((raw[i + 3] & 255) << 8) | (raw[i + 4] & 255);
                    i += 5;
                }
                continue;
            }
            if (op == 4) { int n = raw[i++] & 255; i += 4 * n; continue; }
            throw new IllegalStateException("Unknown inv opcode " + op + " in container " + container);
        }
        return out;
    }

    static synchronized Map<Integer, Native950ArcShop> stores() {
        if (loadedFor == Cache.STORE && !BY_NPC.isEmpty()) return BY_NPC;
        BY_NPC.clear();
        Gson gson = new Gson();
        for (Store s : STORES) {
            int[][] stock = cacheStock(s.container);
            if (stock == null) throw new IllegalStateException("Arc store container " + s.container + " has no stock list");
            int[][] free = s.freeContainer < 0 ? new int[][]{new int[0], new int[0]} : cacheStock(s.freeContainer);
            if (free == null) throw new IllegalStateException("Arc free container " + s.freeContainer + " has no stock list");
            List<Map<String, Object>> rows = new ArrayList<>();
            for (int item : stock[0]) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("id", item); row.put("amount", 0); row.put("price", Native950ShopPrices.buy(item, CURRENCY_CODE));
                rows.add(row);
            }
            Map<String, Object> json = new LinkedHashMap<>();
            json.put("shopId", -1); json.put("name", s.name); json.put("npcIds", new int[]{s.npc}); json.put("currency", "CHIMES");
            json.put("items", rows); json.put("isGeneralStore", false); json.put("isSellingBlocked", false);
            ShopPojo pojo = gson.fromJson(gson.toJson(json), ShopPojo.class);
            BY_NPC.put(s.npc, new Native950ArcShop(s, pojo, stock[0], free[0], free[1]));
        }
        loadedFor = Cache.STORE;
        return BY_NPC;
    }

    static Native950ArcShop forNpc(int npc) { return stores().get(npc); }
    static boolean isStoreNpc(int npc) { for (Store s : STORES) if (s.npc == npc) return true; return false; }

    // ------------------------------------------------------------------ prices (scripts 2720 / 6077 for code 6)

    private static int enumInt(int enumId, long key, int fallback) {
        ClientScriptMap m = ClientScriptMap.getMap(enumId);
        if (m == null) return fallback;
        Object v = m.getValue(key);
        return v instanceof Integer ? (Integer) v : fallback;
    }

    static int unnoted(int item) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(item);
        return d != null && d.isNoted() && d.getCertId() > 0 ? d.getCertId() : item;
    }

    /** What the store pays for one {@code itemId} at commodity tier {@code tier}: script 6077 with code 6. */
    static int sellPrice(int container, int itemId, int tier) {
        int item = unnoted(itemId);
        int fixed = enumInt(FIXED_SELL_ENUM, item, -1);
        if (fixed > 0) return fixed;
        int percent = enumInt(PERCENT_ENUM, tier, 0);
        int bonus = enumInt(BONUS_PERCENT_ENUM, container, 0);
        if (bonus > 0) percent += bonus;
        int flat = Math.max(0, enumInt(BONUS_FLAT_ENUM, container, 0));
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(item);
        long value = d == null ? 0 : Math.max(0, d.getValue());
        return (int) Math.max(1L, value * percent / 100 + flat);
    }

    /** What the store charges for one {@code itemId}: script 2720 (no code-6 branch, so the item's value rules). */
    static int buyPrice(int itemId) { return Native950ShopPrices.buy(unnoted(itemId), CURRENCY_CODE); }

    int rowOf(int itemId) { int item = unnoted(itemId); for (int i = 0; i < items.length; i++) if (items[i] == item) return i; return -1; }

    // ------------------------------------------------------------------ the player's shelf (saved, tag 65)

    static int stockKey(int container, int item) { return container * 65536 + item; }

    int stock(Player p, int row) {
        Integer n = Native950ArcState.get(p).shopStock.get(stockKey(store.container, items[row]));
        return n == null ? 0 : n;
    }

    void setStock(Player p, int row, int amount) {
        Native950ArcState s = Native950ArcState.get(p);
        int key = stockKey(store.container, items[row]);
        if (amount <= 0) s.shopStock.remove(key); else s.shopStock.put(key, amount);
        s.save(p);
    }

    @Override public ShopItem nativeStock(Player p, int slot) {
        if (slot < 0 || slot >= items.length) return null;
        return new ShopItem(items[slot], stock(p, slot), buyPrice(items[slot]));
    }
    @Override public int nativeStockItemId(Player p, int slot) { return slot < 0 || slot >= items.length ? -1 : items[slot]; }
    @Override public int nativeSaleSlot(Player p, int id) { return rowOf(id); }

    // ------------------------------------------------------------------ free rows (varp 305)

    /** Free units left in {@code row}: base minus what was taken, refilled 1% of the base (at least 1) per minute. */
    int freeLeft(Player p, int row) {
        long[] t = freeTaken(p).get(row);
        if (t == null) return freeBase[row];
        long now = minuteClock.getAsLong();
        long step = Math.max(1, freeBase[row] / 100);
        long refilled = Math.max(0, now - t[1]) * step;
        t[0] = Math.max(0, t[0] - refilled); t[1] = now;
        return (int) Math.max(0, freeBase[row] - t[0]);
    }

    private Map<Integer, long[]> freeTaken(Player p) {
        synchronized (FREE_TAKEN) { return FREE_TAKEN.computeIfAbsent(p, k -> new LinkedHashMap<>()); }
    }

    /** "Take" 1/5/10/50/500/All from a free row. */
    boolean take(Player p, int row, int requested) {
        if (row < 0 || row >= freeItems.length || requested < 1) return false;
        if (!Native950ShopTransactions.available(p, this)) return false;
        int left = freeLeft(p, row), id = freeItems[row];
        if (left <= 0) { p.sendMessage("There is no stock of that item at the moment."); return false; }
        boolean stack = ItemDefinitions.getItemDefinitions(id).isStackable();
        int q = Math.min(requested, left);
        if (!stack) q = Math.min(q, p.getInventory().getFreeSlots());
        while (q > 0 && !Native950Skilling.hasSpace(p, id, q)) q--;
        if (q <= 0 || !Native950Skilling.giveItem(p, id, q)) { p.sendMessage("You don't have enough inventory space."); return false; }
        long[] t = freeTaken(p).computeIfAbsent(row, k -> new long[]{0, minuteClock.getAsLong()});
        t[0] += q;
        sendFree(p);
        return true;
    }

    private void sendFree(Player p) {
        Channel c = p.getRealChannel();
        if (c == null || store.freeContainer < 0) return;
        int[] ids = new int[freeItems.length], counts = new int[freeItems.length];
        for (int i = 0; i < ids.length; i++) { int n = freeLeft(p, i); ids[i] = n > 0 ? freeItems[i] : -1; counts[i] = Math.max(0, n); }
        c.write(Native950Packets.inventoryFull(store.freeContainer, false, ids, counts));
    }

    // ------------------------------------------------------------------ the screen

    /** Opens this store for {@code p} at merchant {@code npc}; true when the screen is up. */
    boolean open(Player p, NPC npc) {
        if (p.getRealChannel() == null) return false;
        p.stopAll(true, true);
        addPlayer(p);
        if (Native950ShopUi.viewing(p) != this) return false;
        Native950ShopTransactions.bindMerchant(p, npc);
        Native950FaceLock.lock(p, npc);
        Channel c = p.getRealChannel();
        // Grid 1265:20 shows the stock on the Buy tab and the backpack on the Sell tab: both ranges accept clicks.
        c.write(Native950Packets.interfaceEvents(SHOP, STOCK_GRID, 0, Math.max(28, items.length), GRID_EVENTS));
        if (store.freeContainer >= 0) c.write(Native950Packets.interfaceEvents(SHOP, FREE_GRID, 0, freeItems.length, GRID_EVENTS));
        return true;
    }

    /**
     * Called by {@link ShopViewer#addPlayer} before IF_OPENSUB and after every trade: the Arc container, the free
     * section, the currency code and the balance/tier the client prints prices and "You have" from. Sending them here
     * (not after the open) matters: 1265's onLoad reads varp 304 as it mounts.
     */
    @Override public void sendStore(Player p) {
        if (!p.isNative950() || p.getRealChannel() == null) return;
        Channel c = p.getRealChannel();
        Native950ArcVars.publish(p, true);
        p.getPackets().sendConfig(STOCK_VARP, store.container);
        p.getPackets().sendConfig(FREE_VARP, store.freeContainer);
        p.getPackets().sendConfig(CURRENCY_VARP, CURRENCY_CODE);
        int[] ids = new int[items.length], counts = new int[items.length];
        for (int i = 0; i < ids.length; i++) { int n = stock(p, i); ids[i] = n > 0 ? items[i] : -1; counts[i] = Math.max(0, n); }
        c.write(Native950Packets.inventoryFull(store.container, false, ids, counts));
        sendFree(p);
    }

    /** After the screen is built: the engine wrote varp 306 = 37753 and -1; the client wants the code. */
    @Override public void sendExtraConfigs(Player p) {
        super.sendExtraConfigs(p);
        p.getPackets().sendConfig(CURRENCY_VARP, CURRENCY_CODE);
    }

    /** Buy-tab Info: select the cell (the client draws its price from 2720) and say it. */
    @Override public void sendInfo(Player p, int slot, boolean buying) {
        if (buying) {
            if (slot < 0 || slot >= items.length) return;
            p.getPackets().sendConfig(SELECTED_CONTAINER_VARP, store.container);
            p.getPackets().sendConfig(SELECTED_SLOT_VARP, slot);
            p.getPackets().sendConfig(CURRENCY_VARP, CURRENCY_CODE);
            p.sendMessage(ItemDefinitions.getItemDefinitions(items[slot]).getName() + ": shop will sell for "
                    + Native950ArcChimes.format(buyPrice(items[slot])) + " chimes.");
            return;
        }
        sendValue(p, slot);
    }

    /** Sell-tab Value: what the store pays for the backpack item in {@code slot}. */
    @Override public void sendValue(Player p, int slot) {
        Item item = slot < 0 || slot >= 28 ? null : p.getInventory().getItem(slot);
        if (item == null) return;
        if (rowOf(item.getId()) < 0) { p.sendMessage("You can't sell " + item.getName() + " to this shop."); return; }
        int price = sellPrice(store.container, item.getId(), Native950ArcState.get(p).commodityTier);
        p.sendMessage((item.getAmount() > 1 ? Native950ArcChimes.format(item.getAmount()) + " x " : "") + item.getName()
                + ": shop will buy for: " + Native950ArcChimes.format(price) + " chimes each; right-click to sell.");
    }

    // ------------------------------------------------------------------ transactions

    @Override public void buy(Player p, int slot, int requested) { buyChecked(p, slot, requested); }

    boolean buyChecked(Player p, int slot, int requested) {
        if (!p.isNative950() || !Native950ShopTransactions.available(p, this) || requested < 1 || slot < 0 || slot >= items.length) return false;
        int id = items[slot], have = stock(p, slot);
        if (have <= 0) { p.sendMessage("There is no stock of that item at the moment."); return false; }
        int price = buyPrice(id);
        Native950ArcState s = Native950ArcState.get(p);
        long afford = s.chimes / price;
        int q = (int) Math.min(Math.min((long) requested, have), afford);
        boolean stack = ItemDefinitions.getItemDefinitions(id).isStackable();
        if (!stack) q = Math.min(q, p.getInventory().getFreeSlots());
        while (q > 0 && !Native950Skilling.hasSpace(p, id, q)) q--;
        if (afford <= 0) { p.sendMessage("You don't have enough chimes."); return false; }
        if (q <= 0) { p.sendMessage("You don't have enough inventory space."); return false; }
        if (!Native950Skilling.giveItem(p, id, q)) return false;
        s = Native950ArcState.get(p);
        s.chimes -= (long) price * q;
        int key = stockKey(store.container, id); int left = have - q;
        if (left <= 0) s.shopStock.remove(key); else s.shopStock.put(key, left);
        s.save(p);
        refreshShop();
        return true;
    }

    @Override public void sell(Player p, int slot, int requested) { sellChecked(p, slot, requested); }

    /** Sells from backpack {@code slot}; the proceeds go to the pouch and stop at the day's trade cap. */
    boolean sellChecked(Player p, int slot, int requested) {
        if (!p.isNative950() || !Native950ShopTransactions.available(p, this) || requested < 1 || slot < 0 || slot >= 28) return false;
        Item item = p.getInventory().getItem(slot);
        if (item == null) return false;
        int id = item.getId(), row = rowOf(id);
        if (row < 0 || Native950ShopCurrencies.isCurrencyItem(id)) { p.sendMessage("You can't sell this item to this shop."); return false; }
        Native950ArcState s = Native950ArcState.get(p);
        int price = sellPrice(store.container, id, s.commodityTier);
        long room = Math.max(0, s.dailyCap() - s.tradedToday);
        int held = p.getInventory().getAmountOf(id);
        int q = (int) Math.min(Math.min((long) requested, held), room / price);
        if (q <= 0) {
            p.sendMessage("You have traded all the chimes the market allows today (" + Native950ArcChimes.format(s.dailyCap()) + "). Come back after the daily reset.");
            return false;
        }
        if (!Native950Skilling.exchange(p, new Item[]{new Item(id, q)}, new Item[0])) return false;
        s = Native950ArcState.get(p);
        long paid = (long) price * q;
        s.chimes += paid; s.tradedToday += (int) paid;
        int key = stockKey(store.container, items[row]);
        Integer before = s.shopStock.get(key);
        s.shopStock.put(key, (int) Math.min(Integer.MAX_VALUE, (long) (before == null ? 0 : before) + q));
        s.save(p);
        if (q < Math.min(requested, held))
            p.sendMessage("You can only earn " + Native950ArcChimes.format(s.dailyCap()) + " chimes a day through trade; the rest stays in your backpack.");
        refreshShop();
        return true;
    }

    // ------------------------------------------------------------------ routing

    /** Merchant "Trade": opens the store. */
    static boolean trade(Player p, NPC npc) {
        Native950ArcShop shop = forNpc(npc.getId());
        return shop != null && shop.open(p, npc);
    }

    /** The one 1265 area {@link Native950ShopUi} cannot serve for an Arc store: the Free! section (1265:14). */
    static boolean button(Player p, Native950Actions.InterfaceAction a) {
        if (a == null || a.interfaceId() != SHOP || a.componentId() != FREE_GRID) return false;
        ShopViewer viewing = Native950ShopUi.viewing(p);
        if (!(viewing instanceof Native950ArcShop)) return false;
        Native950ArcShop shop = (Native950ArcShop) viewing;
        int slot = a.slot();
        if (slot < 0 || slot >= shop.freeItems.length) return true;
        if (a.itemId() >= 0 && a.itemId() != shop.freeItems[slot]) return true;
        int option = a.option();
        if (option == 1) {
            p.getPackets().sendConfig(SELECTED_CONTAINER_VARP, shop.store.freeContainer);
            p.getPackets().sendConfig(SELECTED_SLOT_VARP, slot);
            return true;
        }
        if (option == Native950ActionRouter.NATIVE_EXAMINE_OPTION) { p.sendMessage(ItemDefinitions.getItemDefinitions(shop.freeItems[slot]).getName() + "."); return true; }
        int amount = option >= 2 && option < AMOUNTS.length ? AMOUNTS[option] : -1;
        if (amount > 0 && shop.take(p, slot, amount) && p.getRealChannel() != null) {
            p.getRealChannel().write(Native950Packets.runClientScript(Native950ShopUi.GRID_REDRAW_SCRIPT));
        }
        return true;
    }

    /**
     * The five wiki cells (of 136 rows x 3 tiers) that disagree with the client's own formula: the wiki tables round
     * these differently from script 6077 (value x percent / 100, floored). The shop screen prints the client value, so
     * the transaction pays it; the wiki's own neighbouring cells follow the client formula.
     */
    static final String[] KNOWN_WIKI_ROUNDING = {
            "Sweet Goods Rosaberry seed tier 1: client 6 wiki 5", "Sweet Goods Musaberry seed tier 1: client 6 wiki 5",
            "Spirited Away Ancestral bakami jar tier 2: client 18 wiki 17", "Spirited Away Murderous bakami jar tier 2: client 19 wiki 18",
            "Spirited Away Salty orokami jar tier 2: client 31 wiki 30"};

    /** {@link #auditAgainstWiki} without the five documented rounding cells: empty when every other row agrees. */
    static List<String> unexplainedWikiDifferences() {
        List<String> out = new ArrayList<>(auditAgainstWiki());
        out.removeAll(java.util.Arrays.asList(KNOWN_WIKI_ROUNDING));
        return out;
    }

    /** Every store's rows against the wiki table (arc-merchants-950.tsv): container identity and every tier price. */
    static List<String> auditAgainstWiki() {

        List<String> problems = new ArrayList<>();
        for (Store st : STORES) {
            Native950ArcShop shop = forNpc(st.npc);
            List<Native950ArcMerchants.Row> rows = Native950ArcMerchants.table().get(st.npc);
            if (rows == null) { problems.add("no wiki rows for " + st.npc); continue; }
            List<Integer> wikiPaid = new ArrayList<>(), wikiFree = new ArrayList<>();
            for (Native950ArcMerchants.Row r : rows) (r.free ? wikiFree : wikiPaid).add(r.item);
            List<Integer> cachePaid = new ArrayList<>(); for (int i : shop.items) cachePaid.add(i);
            List<Integer> cacheFree = new ArrayList<>(); for (int i : shop.freeItems) cacheFree.add(i);
            List<Integer> a = new ArrayList<>(wikiPaid), b = new ArrayList<>(cachePaid); Collections.sort(a); Collections.sort(b);
            if (!a.equals(b)) problems.add(st.name + " rows differ: wiki " + wikiPaid + " cache " + cachePaid);
            if (!wikiFree.equals(cacheFree)) problems.add(st.name + " free rows differ: wiki " + wikiFree + " cache " + cacheFree);
            for (Native950ArcMerchants.Row r : rows) if (!r.free)
                for (int tier = 0; tier < 3; tier++) {
                    int client = sellPrice(st.container, r.item, tier);
                    if (client != r.price[tier]) problems.add(st.name + " " + r.name + " tier " + tier + ": client " + client + " wiki " + r.price[tier]);
                }
        }
        return problems;
    }
}
