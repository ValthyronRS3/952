package com.rs.game.player.client;

import com.rs.cache.loaders.ItemDefinitions;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The RS3 wiki's Grand Exchange guide prices and 4-hour buy limits, keyed by 950 item id.
 *
 * <p>Source: {@code Module:GEPrices/data.json}, {@code Module:GELimits/data.json} and
 * {@code Module:GEIDs/data.json}, all three stamped "22 September 2026 12:41:51 (UTC)", joined on the GE
 * name by {@code tools/economy_wiki_tables_950.py} into {@code resources/native950/ge-guide-prices-950.tsv}
 * (7,323 items; every id is present in the 950 cache and 7,016 carry the GE name as their 950 name). The
 * file is SHA-256 pinned in {@code economy-950.properties}; each row also records the id's 950 cache
 * name, which {@link #verifyCacheBindings()} checks at boot so a renumbered item cannot be priced as
 * another.
 *
 * <p><b>Data only this round.</b> Nothing prices a trade, a death or a shop from it yet; it is the
 * source the Grand Exchange (#32), the trade wealth scale and death valuation will read. The prices are
 * the wiki's current values, newer than this revision's 2024 cache, which is a stated limit of using
 * them for anything the 950 client prints itself.
 */
public final class Native950GuidePrices {

    static final String TABLE = "ge-guide-prices-950.tsv";

    /** One item's guide price row. */
    public static final class Row {
        public final int id, limit;
        /** Coins; a long, because discontinued rares exceed 2^31 (Christmas cracker: 214,000,000,000). */
        public final long price;
        public final String geName, cacheName;
        Row(int id, long price, int limit, String geName, String cacheName) {
            this.id = id; this.price = price; this.limit = limit; this.geName = geName; this.cacheName = cacheName;
        }
    }

    private static volatile Map<Integer, Row> rows;
    private static volatile String stamp;
    private static boolean verified;

    private Native950GuidePrices() { }

    /** The table, parsed once from the pinned resource (no cache access). */
    public static Map<Integer, Row> rows() {
        Map<Integer, Row> r = rows;
        if (r != null) return r;
        synchronized (Native950GuidePrices.class) {
            if (rows != null) return rows;
            String text = new String(Native950ShopEconomy.pinnedResource(TABLE), StandardCharsets.UTF_8);
            Map<Integer, Row> loaded = new LinkedHashMap<Integer, Row>(1 << 13);
            String found = null;
            for (String line : text.split("\n")) {
                if (line.isEmpty()) continue;
                if (line.startsWith("#")) {
                    int at = line.indexOf("%LAST_UPDATE_F% ");
                    if (at >= 0) found = line.substring(at + "%LAST_UPDATE_F% ".length(), line.indexOf(')', at) + 1).trim();
                    continue;
                }
                String[] c = line.split("\t");
                if (c.length != 5) throw new IllegalStateException("Malformed guide price row: " + line);
                int id = Integer.parseInt(c[0]), limit = Integer.parseInt(c[2]);
                long price = Long.parseLong(c[1]);
                if (id < 0 || price < 0 || limit < 0) throw new IllegalStateException("Negative guide price field: " + line);
                if (loaded.put(Integer.valueOf(id), new Row(id, price, limit, c[3], c[4])) != null)
                    throw new IllegalStateException("Duplicate guide price id " + id);
            }
            if (loaded.isEmpty() || found == null) throw new IllegalStateException("Empty or unstamped guide price table");
            stamp = found;
            rows = Collections.unmodifiableMap(loaded);
            return rows;
        }
    }

    /** The wiki guide price of {@code itemId}, or -1 when the item is not traded on the GE. */
    public static long price(int itemId) { Row r = rows().get(Integer.valueOf(itemId)); return r == null ? -1L : r.price; }

    /** The 4-hour Grand Exchange buy limit of {@code itemId}, or -1. */
    public static int limit(int itemId) { Row r = rows().get(Integer.valueOf(itemId)); return r == null ? -1 : r.limit; }

    /** The modules' update stamp, e.g. "22 September 2026 12:41:51 (UTC)". */
    public static String stamp() { rows(); return stamp; }

    public static int size() { return rows().size(); }

    /** Boot check: every row's id still carries the 950 cache name recorded next to it. */
    public static synchronized void verifyCacheBindings() {
        if (verified) return;
        for (Row r : rows().values()) {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(r.id);
            if (d == null || !r.cacheName.equals(d.getName()))
                throw new IllegalStateException("Guide price row " + r.id + " (" + r.geName + ") expects 950 name '" + r.cacheName
                        + "', the cache has '" + (d == null ? "nothing" : d.getName()) + "'");
        }
        verified = true;
    }
}
