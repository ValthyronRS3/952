package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

/** Current950 native GE search identities, reciprocal certificates and pinned wiki market data. */
public final class Native950GrandExchangeCatalog {
    public static final long BUY_LIMIT_WINDOW_MILLIS = 4L * 60 * 60 * 1000;
    public static final long MAX_MONEY = 2147483649147483647L;
    public static final int MEMBER_SLOTS = 8, FREE_SLOTS = 3;
    public static final int TRADEABLE_BOND = 29492, RECEIVED_BOND = 29494;
    private static Object verified;
    private static Object entryStore;
    private static final Map<Integer,Entry> entries = new HashMap<Integer,Entry>();
    private Native950GrandExchangeCatalog() { }

    public static final class Entry {
        public final int id, baseId, noteId, purchaseId, buyLimit, limitKey;
        public final long guidePrice;
        public final boolean members, stackable, eligible, taxExempt;
        public final String name;
        private Entry(ItemDefinitions d) {
            id = baseId = d.getId(); noteId = reciprocalNote(d); limitKey = id;
            purchaseId = id == TRADEABLE_BOND ? RECEIVED_BOND : id;
            Native950GuidePrices.Row row = Native950GuidePrices.rows().get(id);
            guidePrice = row == null ? 0L : row.price;
            buyLimit = row == null ? d.unknownInt69 : row.limit;
            name = d.name; members = d.membersOnly; stackable = d.stackable == 1;
            eligible = true; taxExempt = id == TRADEABLE_BOND;
        }
    }

    /** Null is not exchangeable. A genuine note returns its ordinary base's entry. */
    public static synchronized Entry entry(int itemId) {
        if (Cache.STORE == null || itemId < 0 || itemId > Native950ItemCatalog.MAX_ITEM_ID) return null;
        if (entryStore != Cache.STORE) { entries.clear(); entryStore = Cache.STORE; }
        if (entries.containsKey(itemId)) return entries.get(itemId);
        ItemDefinitions d = Native950CacheItems.definition(itemId);
        Entry result = null;
        if (d != null && d.certTemplateId != -1) {
            ItemDefinitions base = Native950CacheItems.definition(d.certId);
            if (nativeBase(base) && reciprocalNote(base) == itemId) result = entry(base.getId());
        } else if (nativeBase(d)) result = new Entry(d);
        entries.put(itemId, result);
        return result;
    }

    public static int canonical(int id) { Entry e = entry(id); return e == null ? -1 : e.baseId; }

    /** An ordinary fungible item only; never discards augmentation, charges or unknown attributes. */
    public static int canonical(Item item) {
        if (item == null || item.getAmount() < 1 || !Native950ItemState.supported(item)
                || !Native950ItemState.capture(item).isEmpty()) return -1;
        Entry e = entry(item.getId());
        if (e == null) return -1;
        ItemDefinitions actual = Native950CacheItems.definition(item.getId());
        return actual.stackable == 1 || item.getAmount() == 1 ? e.baseId : -1;
    }

    /** The price shown on an offer and used for auto-fill. A live feed replaces the pinned snapshot for that item. */
    public static long guidePrice(int id) { Entry e = entry(id); return e == null ? -1 : quote(e); }
    static long quote(Entry e) {
        long live = Native950LiveExchangePrices.price(e.baseId);
        return live > 0 ? live : e.guidePrice;
    }
    public static int buyLimit(int id) { Entry e = entry(id); return e == null ? -1 : e.buyLimit; }
    public static int limitKey(int id) { Entry e = entry(id); return e == null ? -1 : e.limitKey; }
    public static int slots(boolean members) { return members ? MEMBER_SLOTS : FREE_SLOTS; }

    /** Base/note selection for escrow refunds. Bought bonds instead use Entry.purchaseId. */
    public static int collectionId(int id, boolean noted) {
        Entry e = entry(id);
        return e == null ? -1 : noted && e.noteId >= 0 ? e.noteId : e.baseId;
    }

    /** Purchase collection is distinct from returning an unsold tradeable bond. */
    public static int purchaseCollectionId(int id, boolean noted) {
        Entry e = entry(id);
        return e == null ? -1 : e.purchaseId != e.baseId ? e.purchaseId : collectionId(id, noted);
    }

    /** RS3 tax rounds down per item, not after aggregating the entire stack. */
    public static long sellerTaxPerUnit(int id, long unitPrice) {
        Entry e = entry(id);
        if (e == null) throw new IllegalArgumentException("Not a current Grand Exchange item");
        checkedMoney(unitPrice);
        return e.taxExempt ? 0L : unitPrice / 50L;
    }
    public static long tax(int id, long unitPrice, int quantity) {
        total(unitPrice, quantity);
        return Math.multiplyExact(sellerTaxPerUnit(id, unitPrice), (long) quantity);
    }
    /** Ordinary-item tax. Call the id-aware overload for actual trades (bonds are exempt). */
    public static long tax(long unitPrice, int quantity) {
        total(unitPrice, quantity);
        return Math.multiplyExact(unitPrice / 50L, (long) quantity);
    }
    public static long total(long unitPrice, int quantity) {
        checkedMoney(unitPrice);
        if (quantity < 0) throw new IllegalArgumentException("Negative exchange quantity");
        long total = Math.multiplyExact(unitPrice, (long) quantity);
        checkedMoney(total); return total;
    }
    private static void checkedMoney(long amount) {
        if (amount < 0 || amount > MAX_MONEY) throw new IllegalArgumentException("Exchange money out of range");
    }

    // Native950 0x1400a5350 (CS2 0x021c): flag65, no certificates/lends/binds, opcode96==0.
    // LootShare shards inherit flag65 from their linked base at 0x14037356b. The general
    // Java resolver correctly copies their names/models but does not expose this inherited flag.
    static boolean nativeBase(ItemDefinitions d) {
        return d != null && d.name != null && !d.name.isEmpty() && !"null".equalsIgnoreCase(d.name)
                && d.certTemplateId == -1 && d.lendTemplateId == -1 && d.bindTemplateId == -1
                && d.unknownInt6 == 0 && marketFlag(d, new HashSet<Integer>(), 0);
    }
    private static boolean marketFlag(ItemDefinitions d, Set<Integer> seen, int depth) {
        if (d == null || depth > 16 || !seen.add(d.getId())) return false;
        return d.shardTemplateId == -1 ? d.unnoted
                : marketFlag(Native950CacheItems.definition(d.shardId), seen, depth + 1);
    }
    private static int reciprocalNote(ItemDefinitions base) {
        if (base.certId < 0) return -1;
        ItemDefinitions note = Native950CacheItems.definition(base.certId);
        return note != null && note.certTemplateId == 799 && note.certId == base.getId()
                && note.noted && note.stackable == 1 && base.name.equals(note.name)
                && note.lendTemplateId == -1 && note.bindTemplateId == -1 && note.shardTemplateId == -1
                ? note.getId() : -1;
    }

    /** Fail on a changed paired-cache definition or a silently substituted wiki market row. */
    public static synchronized void verify() {
        if (verified == Cache.STORE && verified != null) return;
        if (!Cache.isFlatReadOnly()) throw new IllegalStateException("Grand Exchange needs the paired cache");
        Native950GuidePrices.verifyCacheBindings();
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            InputStream input = Native950GrandExchangeCatalog.class.getResourceAsStream("/native950/ge-catalog-pins-950.tsv");
            if (input == null) throw new IOException("Missing Grand Exchange cache pins");
            int pins = 0;
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.isEmpty() || line.startsWith("#")) continue;
                    String[] p = line.split("\t");
                    if (p.length != 2) throw new IOException("Malformed Grand Exchange definition pin");
                    int id = Integer.parseInt(p[0]);
                    byte[] raw = Cache.STORE.getIndexes()[19].getFile(id >>> 8, id & 255);
                    if (raw == null || !Native950TradeEligibility.hex(digest.digest(raw)).equals(p[1]))
                        throw new IOException("Grand Exchange cache definition changed: " + id);
                    pins++;
                }
            }
            if (pins < Native950GuidePrices.size()) throw new IOException("Incomplete Grand Exchange pins");
            for (Native950GuidePrices.Row row : Native950GuidePrices.rows().values()) {
                Entry e = entry(row.id); ItemDefinitions d = Native950CacheItems.definition(row.id);
                if (e == null || e.baseId != row.id || e.guidePrice <= 0 || e.buyLimit <= 0
                        || !(row.geName.equals(e.name) || row.geName.startsWith(e.name + " ("))
                        || d.unknownInt69 != 0 && d.unknownInt69 != row.limit)
                    throw new IOException("Grand Exchange market/cache mismatch: " + row.id);
            }
            ItemDefinitions bond = Native950CacheItems.definition(TRADEABLE_BOND);
            ItemDefinitions received = Native950CacheItems.definition(RECEIVED_BOND);
            if (bond == null || !"Bond".equals(bond.name) || bond.stackable != 2
                    || bond.clientScriptData == null || !Integer.valueOf(RECEIVED_BOND).equals(bond.clientScriptData.get(3758))
                    || received == null || !"Bond (untradeable)".equals(received.name) || entry(RECEIVED_BOND) != null)
                throw new IOException("Bond transfer definition changed");
        } catch (Exception failure) { throw new IllegalStateException("Grand Exchange catalog verification failed", failure); }
        verified = Cache.STORE;
    }
}
