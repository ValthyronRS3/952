import com.google.gson.*;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.player.client.Native950ShopPrices;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;

/**
 * TOP50 #3 batch 2: pins and price evidence for the harvested retail shops.
 *
 * <p>Reads the worktree's {@code data/items/shops.json} and {@code resources/native950/shops-950.json},
 * verifies every routed NPC by name and shop-option label against the read-only 950 cache, and writes
 * <ul>
 * <li>{@code resources/native950/shops-batch2-950.properties}: SHA-256 of the raw definition bytes of
 * every routed NPC (index 18, id>>>7, id&127), every stocked item of the batch-2 stores plus the three
 * currency items (index 19, id>>>8, id&255), the price enums 731/732/733/1441 (index 17) and the
 * client scripts 2720/6077/12750/12649/1425 (index 12);</li>
 * <li>{@code reports/top50-shops-batch2-prices.tsv}: per row, the price the client prints (scripts
 * 2720/6077 for the store's currency code) next to the wiki's, so every difference is on record.</li>
 * </ul>
 * Usage: {@code t5_probe shops tools/ShopBatch2PinProbe.java ShopBatch2PinProbe <worktree>}.
 */
public final class ShopBatch2PinProbe {
    static final int FIRST_BATCH2 = 2000;
    static String sha(byte[] raw) throws Exception { StringBuilder h = new StringBuilder(); for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) h.append(String.format("%02x", b & 255)); return h.toString(); }
    static void pin(Map<String, String> pins, int index, int archive, int file, String what) throws Exception {
        byte[] raw = Cache.STORE.getIndexes()[index].getFile(archive, file);
        if (raw == null) throw new IllegalStateException("Missing cache file " + index + "." + archive + "." + file + " for " + what);
        pins.put(index + "." + archive + "." + file, sha(raw));
    }
    static int code(String currency) { return "TOKKUL".equals(currency) ? 2 : "TRADING_STICKS".equals(currency) ? 1 : -1; }
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        String cache = a[0], wt = a[1];
        JsonArray shops = new JsonParser().parse(new InputStreamReader(new FileInputStream(wt + "/data/items/shops.json"), StandardCharsets.UTF_8)).getAsJsonArray();
        JsonArray routes = new JsonParser().parse(new InputStreamReader(new FileInputStream(wt + "/resources/native950/shops-950.json"), StandardCharsets.UTF_8)).getAsJsonArray();
        Map<String, String> pins = new TreeMap<>(new Comparator<String>() {
            public int compare(String x, String y) { String[] p = x.split("\\."), q = y.split("\\."); for (int i = 0; i < 3; i++) { int c = Integer.compare(Integer.parseInt(p[i]), Integer.parseInt(q[i])); if (c != 0) return c; } return 0; }
        });
        for (int s : new int[]{2720, 6077, 12750, 12649, 1425}) pin(pins, 12, s, 0, "script " + s);
        for (int e : new int[]{731, 732, 733, 1441}) pin(pins, 17, e >>> 8, e & 255, "enum " + e);
        for (int e : new int[]{731, 732, 733, 1441}) System.out.println("enum " + e + " size=" + ClientScriptMap.getMap(e).getSize() + " default=" + ClientScriptMap.getMap(e).getDefaultIntValue());
        for (int item : new int[]{995, 6529, 6306}) pin(pins, 19, item >>> 8, item & 255, "currency item " + item);
        int merchants = 0;
        for (JsonElement e : routes) {
            JsonObject r = e.getAsJsonObject(); String name = r.get("npcName").getAsString(); String option = r.has("option") ? r.get("option").getAsString() : "Trade";
            for (JsonElement idElement : r.getAsJsonArray("npcIds")) {
                int id = idElement.getAsInt(); NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
                if (d == null || !name.equals(d.name)) throw new IllegalStateException("NPC " + id + " is not named " + name + " in the 950 cache");
                if (d.transformTo != null) throw new IllegalStateException("NPC " + id + " is a morph base");
                boolean found = false; for (int i = 0; i < 5; i++) if (option.equals(d.menuOptions[i])) found = true;
                if (!found) throw new IllegalStateException("NPC " + id + " (" + name + ") has no " + option + " option: " + Arrays.toString(d.menuOptions));
                pin(pins, 18, id >>> 7, id & 127, "npc " + id); merchants++;
            }
        }
        int rows = 0, differBuy = 0, differSell = 0, free = 0;
        PrintWriter prices = new PrintWriter(new OutputStreamWriter(new FileOutputStream(wt + "/reports/top50-shops-batch2-prices.tsv"), StandardCharsets.UTF_8));
        prices.println("# Client price (scripts 2720/6077 for the store's currency code) next to the wiki store row. buyDiff/sellDiff: client - wiki.");
        prices.println("shopId\tshop\tcurrency\titemId\titem\tstock\tclientBuy\twikiBuy(sell=)\tbuyDiff\tclientSell\twikiSell(buy=)\tsellDiff\tnoBuyback");
        for (JsonElement e : shops) {
            JsonObject s = e.getAsJsonObject(); int shopId = s.get("shopId").getAsInt(); if (shopId < FIRST_BATCH2) continue;
            String currency = s.has("currency") ? s.get("currency").getAsString() : "GP"; int code = code(currency);
            for (JsonElement ie : s.getAsJsonArray("items")) {
                JsonObject i = ie.getAsJsonObject(); int id = i.get("id").getAsInt(); ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
                if (d == null || d.getName() == null) throw new IllegalStateException("Item " + id + " has no 950 definition");
                String wikiName = i.has("wikiName") ? i.get("wikiName").getAsString() : d.getName();
                if (!wikiName.equalsIgnoreCase(d.getName())) throw new IllegalStateException("Item " + id + " is " + d.getName() + " in the cache, wiki row " + wikiName);
                pin(pins, 19, id >>> 8, id & 255, "item " + id); rows++;
                int clientBuy = Native950ShopPrices.buy(id, code), clientSell = Native950ShopPrices.sell(id, code);
                int wikiSell = i.has("wikiSell") ? i.get("wikiSell").getAsInt() : -1, wikiBuy = i.has("wikiBuy") ? i.get("wikiBuy").getAsInt() : -1;
                boolean noBuyback = i.has("noBuyback") && i.get("noBuyback").getAsBoolean();
                if (wikiSell == 0) free++; else if (wikiSell > 0 && wikiSell != clientBuy) differBuy++;
                if (wikiBuy > 0 && wikiBuy != clientSell) differSell++;
                prices.println(shopId + "\t" + s.get("name").getAsString() + "\t" + currency + "\t" + id + "\t" + d.getName() + "\t" + i.get("amount").getAsInt() + "\t" + clientBuy + "\t" + wikiSell + "\t" + (wikiSell > 0 ? String.valueOf(clientBuy - wikiSell) : "-") + "\t" + clientSell + "\t" + wikiBuy + "\t" + (wikiBuy > 0 ? String.valueOf(clientSell - wikiBuy) : "-") + "\t" + noBuyback);
            }
        }
        prices.close();
        try (Writer w = new OutputStreamWriter(new FileOutputStream(wt + "/resources/native950/shops-batch2-950.properties"), StandardCharsets.ISO_8859_1)) {
            w.write("# TOP50 #3 batch 2: SHA-256 of raw 950 definitions - routed merchants (18), stocked and currency items (19), price enums 731/732/733/1441 (17), shop scripts 2720/6077/12750/12649/1425 (12). Generated by tools/ShopBatch2PinProbe.java.\n");
            for (Map.Entry<String, String> p : pins.entrySet()) w.write(p.getKey() + "=" + p.getValue() + "\n");
        }
        System.out.println("pins=" + pins.size() + " merchants=" + merchants + " rows=" + rows + " buyDiffers=" + differBuy + " sellDiffers=" + differSell + " freeSamples=" + free + " cache=" + cache);
    }
}
