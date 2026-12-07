import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.player.client.Native950ShopPrices;
import java.io.*;
import java.nio.file.Paths;

/**
 * r6 economy: cache facts per item id. Mode "convert" lists every item whose inventory option 1
 * is "Convert"; mode "ids <file>" prints facts for every id in the file (one per line).
 * Columns: id name value equipSlot options noted stackable buy(coins) sell(coins) param2195 buy(sticks) buy(tokkul) buy(zemomark)
 */
public final class EconomyItemFacts {
    static String opt(String[] o, int i) { return o == null || i >= o.length || o[i] == null ? "" : o[i]; }
    static int code(int id, int c) { try { return Native950ShopPrices.buy(id, c); } catch (RuntimeException e) { return -1; } }
    static String facts(int id) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        int buy = -1, sell = -1;
        try { buy = Native950ShopPrices.buy(id); sell = Native950ShopPrices.sell(id); } catch (RuntimeException e) { }
        return id + "\t" + d.name + "\t" + d.value + "\t" + d.equipSlot + "\t" + opt(d.inventoryOptions, 0) + "|" + opt(d.inventoryOptions, 1) + "|" + opt(d.inventoryOptions, 2) + "|" + opt(d.inventoryOptions, 3) + "|" + opt(d.inventoryOptions, 4)
            + "\t" + d.isNoted() + "\t" + d.isStackable() + "\t" + buy + "\t" + sell + "\t" + d.getCSOpcode(2195, 0)
            + "\t" + code(id, 1) + "\t" + code(id, 2) + "\t" + code(id, 5);
    }
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        if (args[1].equals("convert")) {
            int last = Cache.STORE.getIndexes()[19].getLastArchiveId();
            int n = 0;
            for (int id = 0; id < (last + 1) * 256; id++) {
                if (Cache.STORE.getIndexes()[19].getFile(id >>> 8, id & 255) == null) continue;
                ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
                if ("Convert".equals(opt(d.inventoryOptions, 0))) { System.out.println("CONVERT\t" + facts(id)); n++; }
            }
            System.out.println("convertIds=" + n);
        } else {
            try (BufferedReader in = new BufferedReader(new FileReader(args[2]))) {
                for (String line; (line = in.readLine()) != null; ) { line = line.trim(); if (line.isEmpty()) continue; System.out.println("FACT\t" + facts(Integer.parseInt(line))); }
            }
        }
    }
}
