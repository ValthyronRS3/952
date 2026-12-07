package com.rs.game.player.client;

import com.google.gson.*;
import com.rs.game.player.content.shops.ShopViewer;
import com.rs.utils.DataPaths;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Explicit 2026 wiki stock changes, kept per store because the same item can restock differently. */
public final class Native950WeeklyShopStock {
    static final String MANIFEST = "/native950/shop-weekly-restock-950.properties";
    private static Map<String, int[]> rules = Collections.emptyMap();
    private Native950WeeklyShopStock() { }

    static synchronized void verify() {
        Properties input = new Properties();
        Map<Integer, JsonObject> stores = new HashMap<Integer, JsonObject>();
        try (InputStream stream = Native950WeeklyShopStock.class.getResourceAsStream(MANIFEST);
             Reader reader = new InputStreamReader(new FileInputStream(DataPaths.resolve(Native950ShopStockLimits.SHOPS_FILE)), StandardCharsets.UTF_8)) {
            if (stream == null) throw new IOException("Missing weekly shop rules");
            input.load(stream);
            for (JsonElement e : new JsonParser().parse(reader).getAsJsonArray()) {
                JsonObject store = e.getAsJsonObject(); stores.put(store.get("shopId").getAsInt(), store);
            }
        } catch (Exception e) { throw new IllegalStateException("Cannot read weekly shop rules", e); }
        Map<String, int[]> checked = new HashMap<String, int[]>();
        for (String key : input.stringPropertyNames()) {
            if (!key.matches("\\d+\\.\\d+")) throw new IllegalStateException("Invalid weekly stock key " + key);
            String[] parts = key.split("\\."), amounts = input.getProperty(key).split(",");
            if (amounts.length != 2) throw new IllegalStateException("Invalid weekly stock amounts " + key);
            int storeId = Integer.parseInt(parts[0]), itemId = Integer.parseInt(parts[1]);
            int cap = Integer.parseInt(amounts[0]), grant = Integer.parseInt(amounts[1]);
            if (grant <= 0 || (long) grant * 7 != cap) throw new IllegalStateException("Invalid seven-day stock " + key);
            JsonObject store = stores.get(storeId); boolean found = false;
            if (store != null) for (JsonElement e : store.getAsJsonArray("items")) {
                JsonObject item = e.getAsJsonObject();
                if (item.get("id").getAsInt() == itemId && item.get("amount").getAsInt() == cap) found = true;
            }
            if (!found || !Native950Shops.pinned(19, itemId >>> 8, itemId & 255))
                throw new IllegalStateException("Weekly stock rule no longer matches pinned store row " + key);
            checked.put(key, new int[]{cap, grant});
        }
        if (checked.isEmpty()) throw new IllegalStateException("Empty weekly shop rules");
        rules = Collections.unmodifiableMap(checked);
        System.out.println("[Valthyron952] Weekly shop stock: " + rules.size() + " verified rows accumulate daily to seven-day caps");
    }

    /** -1 means this row has no verified weekly rule and retains its existing restock policy. */
    static int next(ShopViewer shop, int item, int current, int base, int days) {
        int key = Native950ShopRestock.keyOf(shop);
        int[] rule = rules.get(key + "." + item);
        if (rule == null && key >= Native950ShopRestock.IRONMAN_CLONE_OFFSET)
            rule = rules.get((key - Native950ShopRestock.IRONMAN_CLONE_OFFSET) + "." + item);
        if (rule == null) return -1;
        if (rule[0] != base) throw new IllegalStateException("Weekly shop cap changed after verification");
        return accumulate(current, base, rule[1], days);
    }

    static int accumulate(int current, int cap, int grant, int days) {
        if (days <= 0) return current;
        return (int) Math.min((long) cap, (long) current + (long) grant * Math.min(7, days));
    }
}
