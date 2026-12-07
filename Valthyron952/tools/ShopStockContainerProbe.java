import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemsContainerDefinitions;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * What the 950 cache says about the shop stock grid's capacity.
 *
 * <p>Prints container 139 (the shop stock container the 1265 screen is told to draw through varp
 * 304), every other items container the cache defines with a usable length, and the raw sizes of
 * the shop scripts so a second container or a paging argument can be looked for in them.
 */
public final class ShopStockContainerProbe {

    static final int SHOP_STOCK_CONTAINER = 139, BACKPACK_CONTAINER = 93;
    static final int[] SHOP_SCRIPTS = {6083, 6087, 6089, 6093, 2720, 6077, 12750, 6074};

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        ItemsContainerDefinitions shop = ItemsContainerDefinitions.getItemsContainerDefinitions(SHOP_STOCK_CONTAINER);
        ItemsContainerDefinitions backpack = ItemsContainerDefinitions.getItemsContainerDefinitions(BACKPACK_CONTAINER);
        System.out.println("container " + SHOP_STOCK_CONTAINER + " length=" + (shop == null ? -1 : shop.length));
        System.out.println("container " + BACKPACK_CONTAINER + " length=" + (backpack == null ? -1 : backpack.length));

        int count = Cache.STORE.getIndexes()[2].getValidFilesCount(5);
        List<int[]> rows = new ArrayList<int[]>();
        for (int id = 0; id < count; id++) {
            ItemsContainerDefinitions defs = ItemsContainerDefinitions.getItemsContainerDefinitions(id);
            if (defs != null && defs.length > 0) rows.add(new int[]{id, defs.length});
        }
        Collections.sort(rows, new Comparator<int[]>() {
            public int compare(int[] a, int[] b) { return b[1] - a[1]; }
        });
        System.out.println("containers defined=" + rows.size() + " of " + count + " files");
        System.out.print("largest:");
        for (int i = 0; i < Math.min(25, rows.size()); i++) System.out.print(" " + rows.get(i)[0] + "=" + rows.get(i)[1]);
        System.out.println();
        int over40 = 0;
        for (int[] row : rows) if (row[1] > 40) over40++;
        System.out.println("containers longer than 40 slots=" + over40);

        for (int script : SHOP_SCRIPTS) {
            byte[] raw = Cache.STORE.getIndexes()[12].getFile(script, 0);
            System.out.println("script " + script + " bytes=" + (raw == null ? -1 : raw.length)
                    + " mentions139=" + mentions(raw, SHOP_STOCK_CONTAINER)
                    + " mentions93=" + mentions(raw, BACKPACK_CONTAINER));
        }
    }

    /** True when the 32-bit big-endian constant appears anywhere in the script body. */
    static boolean mentions(byte[] raw, int value) {
        if (raw == null) return false;
        for (int at = 0; at + 4 <= raw.length; at++) {
            int read = ((raw[at] & 255) << 24) | ((raw[at + 1] & 255) << 16) | ((raw[at + 2] & 255) << 8) | (raw[at + 3] & 255);
            if (read == value) return true;
        }
        return false;
    }
}
