package com.rs.game.player.client;

import com.google.gson.JsonObject;
import com.rs.cache.Cache;
import com.rs.game.item.Item;
import com.rs.game.player.Player;
import com.rs.game.player.content.shops.ShopViewer;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.utils.data.parsers.items.ItemExaminesDataParser;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.WeakHashMap;
import java.util.function.LongSupplier;

/**
 * Free samples: the shop screen's "Free!" section, per-player sample stock, and feature tag 24.
 *
 * <h2>What the client draws (its own scripts, 950 cache)</h2>
 * The shop screen 1265 is two stacked sections. The layout script 6087 is called with
 * (varp 304, varp 305, varp 303, varbit 987); its first loop draws the items container named by
 * <b>varp 305</b> into cells created under <b>1265:14</b>, its second the container in varp 304 under
 * 1265:20. The cell script 6089 picks the component family, the options and the price text by one
 * comparison - is my container varp 305's? - and for that section writes the literal price text
 * <b>"Free!"</b> (instructions 484-489) and the options <b>Info</b> (1), <b>Take 1, Take 5, Take 10,
 * Take 50, Take 500, Take All</b> (2..7; option 3 reads "Take 4" for the white candle). The info
 * panel script 6108 prints "Free!" and a "Take" button when the selected container (varp 299) is
 * varp 305's. 6087 registers the section's inventory transmit on 1265:6 (script 6092 -> 6093). The
 * section is not drawn on the Sell tab (6087 passes -1 for it there). This server used to send
 * varp 305 = -1, so the section never appeared and the samples were sold as ordinary stock.
 *
 * <h2>Which container</h2>
 * No script writes varp 305, so the container is the server's choice - but the 950 cache names the
 * retail one. Items containers carry a default stock list (cache opcode 21, which the engine's
 * {@code ItemsContainerDefinitions} does not read; see {@link #containerStock}), and for every store
 * with wiki free samples exactly one container's list equals the wiki's free rows item for item and
 * quantity for quantity: Lumbridge General Store 553, Bob's Brilliant Axes 554, Varrock Sword Shop
 * 555, Lowe's Archery Emporium 556, Aubury's Rune Shop 557, and so on
 * ({@code resources/native950/shop-free-samples-950.tsv}, {@code reports/r6-economy-inv-stock-950.tsv}).
 * Each container is SHA-256 pinned and its decoded stock list must equal the table at boot.
 *
 * <h2>Rules (wiki)</h2>
 * <ul>
 * <li>"Sample items or Free items are items that certain shops give out for free ... They are always
 * separate from the actual stock of the shop, so if a player would like to sell their sample items
 * back, they will return to the sample stock, unless the samples have respawned." ("Sample item");
 * "trying to sell a sample back to the shop will result in the sample being replaced and no money
 * gained" ("Lumbridge General Store"). {@link #giveBack} does exactly that.</li>
 * <li>Per player: "The amount of stock you see in each shop is now unique to your account"
 * ("Update:Personalised Shops", 2 September 2009), and samples are part of that shop.</li>
 * <li>Respawn: the wiki gives no separate sample rate ("once in a period of time, before the free
 * samples restock"). The only published shop rule is "General stores": stock "converges towards the
 * default stock by 1% of the number of items (with a minimum of 1 item) each minute, based on the
 * in-game clock". The samples use that rule ({@link Native950ShopStock#step}), on the UTC minute
 * clock, which is a stated application of the general rule rather than a sample-specific number.</li>
 * </ul>
 *
 * <h2>Feature tag 24</h2>
 * Only rows below their base are stored: {@code u8 version, u8 count, count x (u16 store key, u8 row,
 * i32 amount, i32 minute)}, where {@code minute} is the UTC minute the amount was set. The current
 * amount is computed from the clock, so the restock a player misses while logged out is applied when
 * the row is next read and nothing needs a catch-up pass. At most {@value #MAX_ROWS} rows; a
 * malformed block reads as "every sample at base".
 */
public final class Native950FreeSamples {

    /** Round-6 feature tag, pre-assigned to stream {@code economy}. */
    public static final int TAG = 24;
    static final int VERSION = 1, MAX_ROWS = 64, ROW_BYTES = 11;
    static final String TABLE = "shop-free-samples-950.tsv";
    /** The varp-305 section's cell parent (scripts 6088/6089/6093). */
    public static final int FREE_GRID = 14;
    static final int SHOP = 1265, FREE_CONTAINER_VARP = 305, SELECTED_CONTAINER_VARP = 299, SELECTED_SLOT_VARP = 301;
    /** The event mask the paid grid 1265:20 gets from ShopViewer (options 1-8 and bit 21). */
    static final int GRID_EVENTS = 2097406;
    static final long MINUTE_MILLIS = 60_000L;

    /** One store's samples, in the order of the container's own stock list. */
    public static final class Samples {
        public final int store, container, containerSize;
        public final int[] items, base;
        public final String[] names;
        public final String storeName;
        Samples(int store, int container, int containerSize, int[] items, int[] base, String[] names, String storeName) {
            this.store = store; this.container = container; this.containerSize = containerSize;
            this.items = items; this.base = base; this.names = names; this.storeName = storeName;
        }
        int row(int itemId) { for (int i = 0; i < items.length; i++) if (items[i] == itemId) return i; return -1; }
    }

    private static Map<Integer, Samples> table;
    private static int rows;
    private static LongSupplier clock = new LongSupplier() { public long getAsLong() { return System.currentTimeMillis(); } };
    /** Players with a sample store on screen, and the amounts last sent to them. */
    private static final Map<Player, int[]> VIEWERS = new WeakHashMap<Player, int[]>();

    private Native950FreeSamples() { }

    // ------------------------------------------------------------------ table

    /** The verified table, store id to samples (no cache access; parsed from the pinned resource). */
    static synchronized Map<Integer, Samples> table() {
        if (table != null) return table;
        String text = new String(Native950ShopEconomy.pinnedResource(TABLE), StandardCharsets.UTF_8);
        Map<Integer, List<String[]>> grouped = new LinkedHashMap<Integer, List<String[]>>();
        for (String line : text.split("\n")) {
            if (line.isEmpty() || line.startsWith("#")) continue;
            String[] c = line.split("\t");
            if (c.length != 8) throw new IllegalStateException("Malformed free-sample row: " + line);
            Integer store = Integer.valueOf(c[0]);
            List<String[]> list = grouped.get(store);
            if (list == null) grouped.put(store, list = new ArrayList<String[]>());
            list.add(c);
        }
        Map<Integer, Samples> out = new LinkedHashMap<Integer, Samples>();
        int count = 0;
        for (Map.Entry<Integer, List<String[]>> e : grouped.entrySet()) {
            List<String[]> list = e.getValue();
            int container = Integer.parseInt(list.get(0)[1]), size = Integer.parseInt(list.get(0)[2]);
            int[] items = new int[list.size()], base = new int[list.size()];
            String[] names = new String[list.size()];
            for (int i = 0; i < items.length; i++) {
                String[] c = list.get(i);
                if (Integer.parseInt(c[1]) != container || Integer.parseInt(c[2]) != size)
                    throw new IllegalStateException("Store " + e.getKey() + " names two free-sample containers");
                items[i] = Integer.parseInt(c[3]); base[i] = Integer.parseInt(c[4]); names[i] = c[5];
                if (base[i] < 1) throw new IllegalStateException("Free sample " + items[i] + " of store " + e.getKey() + " has no stock");
                for (int j = 0; j < i; j++) if (items[j] == items[i]) throw new IllegalStateException("Store " + e.getKey() + " repeats free sample " + items[i]);
            }
            if (items.length > size || items.length > 255)
                throw new IllegalStateException("Store " + e.getKey() + " has more free samples than container " + container + " holds");
            out.put(e.getKey(), new Samples(e.getKey().intValue(), container, size, items, base, names, list.get(0)[6]));
            count += items.length;
        }
        rows = count;
        table = Collections.unmodifiableMap(out);
        return table;
    }

    static int rows() { table(); return rows; }

    /**
     * The default stock list of items container {@code id} (cache index 2 group 5): opcode 2 size u16,
     * opcode 21 {@code count u8, count x (obj u24, num u16)}, opcode 0 end. Returns
     * {@code {size, obj0, num0, obj1, num1, ...}}; throws on any other opcode or trailing byte.
     */
    static int[] containerStock(int id) {
        byte[] raw = Cache.STORE.getIndexes()[2].getFile(5, id);
        if (raw == null) throw new IllegalStateException("Container " + id + " is absent from the 950 cache");
        return decodeContainer(raw, id);
    }

    static int[] decodeContainer(byte[] b, int id) {
        int i = 0, size = -1;
        int[] stock = new int[0];
        while (i < b.length) {
            int op = b[i++] & 255;
            if (op == 0) {
                if (i != b.length) throw new IllegalStateException("Container " + id + ": bytes after the terminator");
                int[] out = new int[1 + stock.length];
                out[0] = size;
                System.arraycopy(stock, 0, out, 1, stock.length);
                return out;
            }
            if (op == 2) { size = ((b[i] & 255) << 8) | (b[i + 1] & 255); i += 2; }
            else if (op == 21) {
                int n = b[i++] & 255;
                stock = new int[n * 2];
                for (int k = 0; k < n; k++) {
                    stock[2 * k] = ((b[i] & 255) << 16) | ((b[i + 1] & 255) << 8) | (b[i + 2] & 255);
                    stock[2 * k + 1] = ((b[i + 3] & 255) << 8) | (b[i + 4] & 255);
                    i += 5;
                }
            } else throw new IllegalStateException("Container " + id + ": unknown opcode " + op);
        }
        throw new IllegalStateException("Container " + id + ": no terminator");
    }

    /** Boot check, from {@link Native950ShopEconomy#verify}: table against the shipped stores and the cache. */
    static void verify(Map<Integer, JsonObject> stores, Set<Integer> routed) {
        for (Samples s : table().values()) {
            JsonObject store = stores.get(Integer.valueOf(s.store));
            if (store == null || !routed.contains(Integer.valueOf(s.store)) || !s.storeName.equals(store.get("name").getAsString()))
                throw new IllegalStateException("Free samples name store " + s.store + " (" + s.storeName + "), which no merchant routes under that name");
            if (!Native950ShopEconomy.pinned(2, 5, s.container))
                throw new IllegalStateException("Free-sample container " + s.container + " is not pinned");
            int[] stock = containerStock(s.container);
            if (stock[0] != s.containerSize)
                throw new IllegalStateException("Container " + s.container + " holds " + stock[0] + " slots; the table says " + s.containerSize);
            if (stock.length - 1 != s.items.length * 2)
                throw new IllegalStateException("Container " + s.container + " stocks " + (stock.length - 1) / 2 + " items; store " + s.store + " lists " + s.items.length + " samples");
            for (int i = 0; i < s.items.length; i++) {
                if (stock[1 + 2 * i] != s.items[i] || stock[2 + 2 * i] != s.base[i])
                    throw new IllegalStateException("Container " + s.container + " row " + i + " is " + stock[1 + 2 * i] + " x" + stock[2 + 2 * i]
                            + "; store " + s.store + " lists " + s.items[i] + " x" + s.base[i]);
                if (!Native950ShopEconomy.itemPinned(s.items[i]))
                    throw new IllegalStateException("Free sample " + s.items[i] + " of store " + s.store + " is not pinned");
            }
        }
        for (int[] script : new int[][]{{6088}, {6092}, {6108}})
            if (!Native950ShopEconomy.pinned(12, script[0], 0)) throw new IllegalStateException("Unpinned free-section script " + script[0]);
        if (!Native950ShopEconomy.pinned(3, SHOP, FREE_GRID)) throw new IllegalStateException("Unpinned free-section component 1265:" + FREE_GRID);
    }

    /** The samples a viewer's store offers (an ironman clone shares its store's), or null. */
    public static Samples of(ShopViewer shop) {
        return shop == null ? null : forKey(Native950ShopRestock.keyOf(shop));
    }

    /** The samples of a store key, or of the store an ironman clone key copies; null when none. */
    static Samples forKey(int key) {
        if (key < 0) return null;
        Samples s = table().get(Integer.valueOf(key));
        if (s == null && key >= Native950ShopRestock.IRONMAN_CLONE_OFFSET) s = table().get(Integer.valueOf(key - Native950ShopRestock.IRONMAN_CLONE_OFFSET));
        return s;
    }

    // ------------------------------------------------------------------ state (feature tag 24)

    /** One row below its base: the amount and the UTC minute it was set. */
    static final class Entry {
        final int amount, minute;
        Entry(int amount, int minute) { this.amount = amount; this.minute = minute; }
    }

    static long nowMinute() { return Math.floorDiv(clock.getAsLong(), MINUTE_MILLIS); }

    /** Test seam: the wall clock the sample restock is read from. */
    static synchronized void clock(LongSupplier source) {
        clock = source != null ? source : new LongSupplier() { public long getAsLong() { return System.currentTimeMillis(); } };
    }

    static int rowKey(int storeKey, int row) { return (storeKey << 8) | row; }

    /** The saved rows, or an empty map for a missing or malformed block (every sample at base). */
    static Map<Integer, Entry> decode(byte[] raw) {
        Map<Integer, Entry> out = new TreeMap<Integer, Entry>();
        if (raw == null) return out;
        try {
            validateSaved(raw);
            DataInputStream in = new DataInputStream(new ByteArrayInputStream(raw));
            in.readUnsignedByte();
            int count = in.readUnsignedByte();
            for (int i = 0; i < count; i++) {
                int store = in.readUnsignedShort(), row = in.readUnsignedByte(), amount = in.readInt(), minute = in.readInt();
                out.put(Integer.valueOf(rowKey(store, row)), new Entry(amount, minute));
            }
        } catch (IOException malformed) {
            out.clear();
        }
        return out;
    }

    /** Throws when the block is not a well-formed, in-bounds tag-24 field. */
    public static void validateSaved(byte[] raw) throws IOException {
        if (raw == null) return;
        if (raw.length < 2) throw new IOException("Free-sample block too short");
        if ((raw[0] & 255) != VERSION) throw new IOException("Unknown free-sample version " + (raw[0] & 255));
        int count = raw[1] & 255;
        if (count < 1 || count > MAX_ROWS) throw new IOException("Free-sample row count " + count);
        if (raw.length != 2 + count * ROW_BYTES) throw new IOException("Free-sample block length " + raw.length);
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(raw, 2, raw.length - 2));
        int previous = -1;
        for (int i = 0; i < count; i++) {
            int key = rowKey(in.readUnsignedShort(), in.readUnsignedByte());
            int amount = in.readInt(), minute = in.readInt();
            if (key <= previous) throw new IOException("Free-sample rows out of order");
            if (amount < 0 || minute < 0) throw new IOException("Negative free-sample field");
            previous = key;
        }
    }

    static byte[] encode(Map<Integer, Entry> rows) {
        if (rows.isEmpty()) return null;
        if (rows.size() > MAX_ROWS) throw new IllegalStateException("Too many free-sample rows");
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream(2 + rows.size() * ROW_BYTES);
            DataOutputStream out = new DataOutputStream(bytes);
            out.writeByte(VERSION);
            out.writeByte(rows.size());
            for (Map.Entry<Integer, Entry> e : rows.entrySet()) {
                int key = e.getKey().intValue();
                out.writeShort(key >>> 8);
                out.writeByte(key & 255);
                out.writeInt(e.getValue().amount);
                out.writeInt(e.getValue().minute);
            }
            out.flush();
            return bytes.toByteArray();
        } catch (IOException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    /** The amount of sample {@code row} the clock has restored by {@code minute}. */
    static int current(Entry e, int base, long minute) {
        if (e == null) return base;
        long elapsed = Math.max(0L, minute - e.minute);
        long amount = e.amount + elapsed * Native950ShopStock.step(base);
        return (int) Math.min((long) base, Math.max(0L, amount));
    }

    /** The player's current amounts for a store, in row order. */
    static int[] amounts(Player p, int storeKey, Samples s) {
        Map<Integer, Entry> saved = decode(Native950FeatureState.stored(p).get(TAG));
        long minute = nowMinute();
        int[] out = new int[s.items.length];
        for (int i = 0; i < out.length; i++) out[i] = current(saved.get(Integer.valueOf(rowKey(storeKey, i))), s.base[i], minute);
        return out;
    }

    /** Records {@code amount} for a row now, pruning every row that has restocked to base. */
    private static void set(Player p, int storeKey, Samples s, int row, int amount) {
        Map<Integer, Entry> saved = decode(Native950FeatureState.stored(p).get(TAG));
        long minute = nowMinute();
        Map<Integer, Entry> next = new TreeMap<Integer, Entry>();
        for (Map.Entry<Integer, Entry> e : saved.entrySet()) {
            int key = e.getKey().intValue(), store = key >>> 8, r = key & 255;
            Samples owner = forKey(store);
            if (owner == null || r >= owner.items.length) continue;          // a store or row that no longer exists
            int now = current(e.getValue(), owner.base[r], minute);
            if (now < owner.base[r]) next.put(e.getKey(), new Entry(now, (int) minute));
        }
        Integer key = Integer.valueOf(rowKey(storeKey, row));
        if (amount < s.base[row]) next.put(key, new Entry(Math.max(0, amount), (int) minute)); else next.remove(key);
        while (next.size() > MAX_ROWS) next.remove(((TreeMap<Integer, Entry>) next).firstKey());
        Native950FeatureState.put(p, TAG, encode(next));
    }

    // ------------------------------------------------------------------ the screen

    private static int storeKey(ShopViewer shop) { return Native950ShopRestock.keyOf(shop); }

    private static boolean ready(Player p) {
        return p != null && p.isNative950() && p.getRealChannel() != null && p.getRealChannel().isActive();
    }

    /**
     * Called by {@code ShopViewer.addPlayer} for the varp-305 write: sends the player's samples into the
     * store's retail container and returns the container, or -1 (no section) for a store without samples.
     */
    public static int opening(Player p, ShopViewer shop) {
        if (!ready(p)) return -1;
        Samples s = of(shop);
        if (s == null) { synchronized (Native950FreeSamples.class) { VIEWERS.remove(p); } return -1; }
        int[] now = amounts(p, storeKey(shop), s);
        send(p, s, now);
        synchronized (Native950FreeSamples.class) { VIEWERS.put(p, now); }
        return s.container;
    }

    /** Called by {@code ShopViewer.addPlayer} once the screen is open: the section's cells accept clicks. */
    public static void unlock(Player p, ShopViewer shop) {
        Samples s = ready(p) ? of(shop) : null;
        if (s == null) return;
        p.getRealChannel().write(Native950Packets.interfaceEvents(SHOP, FREE_GRID, 0, s.containerSize, GRID_EVENTS));
    }

    private static void send(Player p, Samples s, int[] amounts) {
        int[] ids = new int[s.items.length], counts = new int[s.items.length];
        for (int i = 0; i < ids.length; i++) {
            // An emptied sample is an empty slot; 6087 skips it and the section closes up.
            ids[i] = amounts[i] > 0 ? s.items[i] : -1;
            counts[i] = amounts[i] > 0 ? amounts[i] : 0;
        }
        p.getRealChannel().write(Native950Packets.inventoryFull(s.container, false, ids, counts));
    }

    /** The sample in {@code slot} while it has stock, else -1 (an emptied or stale cell). */
    public static int itemAt(Player p, ShopViewer shop, int slot) {
        Samples s = of(shop);
        if (s == null || slot < 0 || slot >= s.items.length) return -1;
        return amounts(p, storeKey(shop), s)[slot] > 0 ? s.items[slot] : -1;
    }

    /** Info: select the cell, which 6108 draws as "Free!" with a "Take" button. */
    public static void info(Player p, ShopViewer shop, int slot) {
        Samples s = of(shop);
        if (s == null || slot < 0 || slot >= s.items.length) return;
        p.getPackets().sendConfig(SELECTED_CONTAINER_VARP, s.container);
        p.getPackets().sendConfig(SELECTED_SLOT_VARP, slot);
    }

    /** Examine on a sample cell: the item's own examine. */
    public static void examine(Player p, ShopViewer shop, int slot) {
        Samples s = of(shop);
        if (s == null || slot < 0 || slot >= s.items.length) return;
        p.getPackets().sendGameMessage(ItemExaminesDataParser.getExamine(new Item(s.items[slot], 1)));
    }

    /**
     * Take 1/5/10/50/500/All: the sample moves into the backpack for nothing. Planned and committed
     * through {@link Native950Containers} after every policy callback, like a purchase.
     */
    public static boolean take(Player p, ShopViewer shop, int slot, int requested) {
        Samples s = of(shop);
        if (s == null || requested < 1 || slot < 0 || slot >= s.items.length) return false;
        if (!Native950ShopTransactions.available(p, shop)) return false;
        int key = storeKey(shop), id = s.items[slot];
        int have = amounts(p, key, s)[slot];
        if (have <= 0) { p.sendMessage("There is no stock of that item at the moment."); return false; }
        Native950Containers c = Native950Skilling.containers(p);
        if (c == null || !c.ownsInventory(p)) return false;
        boolean stackable = Native950CacheItems.definition(id).isStackable();
        int q = Math.min(requested, have);
        if (!stackable) q = Math.min(q, Math.min(28, p.getInventory().getFreeSlots()));
        Native950Containers.EquipmentChange change = null;
        while (q > 0) {
            Item[] out = stackable ? new Item[]{new Item(id, q)} : ones(id, q);
            change = c.prepareItemExchange(new int[0], new int[0], new int[0], out);
            if (change.result.moved > 0) break;
            if (stackable) { q = 0; break; }
            q--;
        }
        if (q <= 0 || change == null) { p.sendMessage("You do not have enough inventory space to take this."); return false; }
        byte[] before = Native950FeatureState.stored(p).get(TAG);
        if (!p.getControlerManager().canAddInventoryItem(id, q)) return false;
        if (!Native950ShopTransactions.available(p, shop) || Native950Skilling.containers(p) != c || !c.ownsInventory(p)
                || !java.util.Arrays.equals(before, Native950FeatureState.stored(p).get(TAG))) return false;
        if (change.commit().moved == 0) return false;
        set(p, key, s, slot, have - q);
        Native950AchievementShops.sampled(p,shop,id,q);
        Native950LeaguesGlobal.freeItem(p);
        System.out.println("[Valthyron952] Shop free sample: took " + q + " x " + s.names[slot] + " (item " + id + ") from "
                + s.storeName + "; sample stock " + have + " -> " + (have - q) + ", no coins");
        refresh(p, shop);
        return true;
    }

    private static Item[] ones(int id, int q) { Item[] out = new Item[q]; for (int i = 0; i < q; i++) out[i] = new Item(id, 1); return out; }

    /** True when a sale of {@code itemId} here would put a missing sample back rather than sell it. */
    public static boolean returnsToSample(Player p, ShopViewer shop, int itemId) {
        Samples s = of(shop);
        if (s == null) return false;
        int row = s.row(itemId);
        return row >= 0 && amounts(p, storeKey(shop), s)[row] < s.base[row];
    }

    /**
     * Selling a sample back while the sample stock is short: the item returns to the sample stock and
     * no money is paid (wiki "Sample item", "Lumbridge General Store"). Only the missing amount goes
     * back; anything beyond it is left in the backpack for an ordinary sale.
     */
    static boolean giveBack(Player p, ShopViewer shop, int backpackSlot, int itemId, int requested) {
        Samples s = of(shop);
        if (s == null || requested < 1) return false;
        int row = s.row(itemId), key = storeKey(shop);
        if (row < 0) return false;
        int have = amounts(p, key, s)[row], missing = s.base[row] - have;
        if (missing <= 0) return false;
        Native950Containers c = Native950Skilling.containers(p);
        if (c == null || !c.ownsInventory(p)) return false;
        List<Integer> slots = new ArrayList<Integer>(), counts = new ArrayList<Integer>();
        int left = Math.min(requested, missing);
        for (int pass = 0; pass < 2 && left > 0; pass++)
            for (int slot = 0; slot < 28 && left > 0; slot++) {
                if ((pass == 0) != (slot == backpackSlot)) continue;
                Item item = p.getInventory().getItem(slot);
                if (item == null || item.getId() != itemId) continue;
                if (!Native950ItemState.supported(item) || !Native950ItemState.capture(item).isEmpty()) return false;
                int t = Math.min(left, item.getAmount());
                slots.add(Integer.valueOf(slot)); counts.add(Integer.valueOf(t)); left -= t;
            }
        int q = Math.min(requested, missing) - left;
        if (q <= 0) return false;
        int[] ss = new int[slots.size()], ii = new int[slots.size()], aa = new int[slots.size()];
        for (int i = 0; i < ss.length; i++) { ss[i] = slots.get(i).intValue(); ii[i] = itemId; aa[i] = counts.get(i).intValue(); }
        Native950Containers.EquipmentChange change = c.prepareItemExchange(ss, ii, aa, new Item[0]);
        if (change.result.moved == 0) return false;
        byte[] before = Native950FeatureState.stored(p).get(TAG);
        if (!p.getControlerManager().canDeleteInventoryItem(itemId, q)) return false;
        if (!Native950ShopTransactions.available(p, shop) || Native950Skilling.containers(p) != c || !c.ownsInventory(p)
                || !java.util.Arrays.equals(before, Native950FeatureState.stored(p).get(TAG))) return false;
        if (change.commit().moved == 0) return false;
        set(p, key, s, row, have + q);
        System.out.println("[Valthyron952] Shop free sample: " + q + " x " + s.names[row] + " went back to " + s.storeName
                + "'s sample stock (" + have + " -> " + (have + q) + "), no coins");
        Native950LeaguesGlobal.returned(p);
        refresh(p, shop);
        shop.sendInventory(p);
        return true;
    }

    /** Re-sends this player's sample container. */
    static void refresh(Player p, ShopViewer shop) {
        Samples s = of(shop);
        if (s == null || !ready(p)) return;
        int[] now = amounts(p, storeKey(shop), s);
        send(p, s, now);
        synchronized (Native950FreeSamples.class) { VIEWERS.put(p, now); }
    }

    /**
     * One restock minute for everyone with a sample store open: a row the clock restored is re-sent,
     * so a sample reappears on an open screen. Called from {@code Native950ShopStock.cycle}.
     */
    static void refreshViewers() {
        List<Player> players;
        synchronized (Native950FreeSamples.class) { players = new ArrayList<Player>(VIEWERS.keySet()); }
        for (Player p : players) {
            ShopViewer shop = Native950ShopUi.viewing(p);
            Samples s = of(shop);
            if (s == null || p.hasFinished() || !shop.nativeViewing(p) || !ready(p)) {
                synchronized (Native950FreeSamples.class) { VIEWERS.remove(p); }
                continue;
            }
            int[] now = amounts(p, storeKey(shop), s), last;
            synchronized (Native950FreeSamples.class) { last = VIEWERS.get(p); }
            if (last != null && java.util.Arrays.equals(now, last)) continue;
            send(p, s, now);
            // A sample that reappears needs a cell the refresh script 6093 does not create for an empty
            // slot, so the client's own rebuild (6083, as after a trade) lays the screen out again.
            p.getRealChannel().write(Native950Packets.runClientScript(Native950ShopUi.GRID_REDRAW_SCRIPT));
            synchronized (Native950FreeSamples.class) { VIEWERS.put(p, now); }
        }
    }

    /** Diagnostics for tests. */
    static synchronized int viewers() { return VIEWERS.size(); }
}
