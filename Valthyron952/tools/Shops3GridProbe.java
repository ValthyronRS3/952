import com.rs.cache.Cache;
import com.rs.cache.loaders.IComponentDefinitions;
import com.rs.cache.loaders.ItemsContainerDefinitions;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Cache evidence for round 3's first question: can the 950 shop screen show more than one grid of
 * stock, or page through a longer list?
 *
 * <p>Round 2 established that the stock grid draws items container 139 (40 slots), chosen by the
 * SERVER through varp 304, and that no shop script carries the container id. This probe goes
 * further and asks the cache three questions whose answers together decide the matter:
 *
 * <p><b>Correction (verification pass).</b> A static {@code invTransmitList} is not the only way a
 * second grid can exist, and 1265 has none: the layout script 6087 builds BOTH sections at run time.
 * It is called with (varp 304, varp 305, varp 303, varbit 252672); the first loop draws the
 * container in <b>varp 305</b> and the second the container in varp 304, and 6088/6089 pick their
 * cell components by comparing the container they were given to varp 305 - components 1265:14-18 for
 * that section and 1265:20-25 for the varp-304 one, stacked inside the scroll layer 1265:12 (see the
 * component parents printed below). {@code ShopViewer} sends varp 305 = -1, which is why only one
 * section is ever drawn. The row count of each section is its own container's declared length.
 *
 * <p><b>Second correction.</b> The varp-305 section is a FREE-COLLECTION list, not a second page of
 * stock: 6089 prints the literal price text "Free!" for it and labels its cells "Take 1/5/10/50/500/
 * All", where the varp-304 section gets "Buy ..." and a price from 2720. A truncated store's rows
 * cannot be put there. {@code tools/Shops3SecondSectionProbe.java} measures what the cache can still
 * say about a container choice; the option labels are in {@code reports/r3-shops3-ui-scripts.json}.
 *
 * <ol>
 * <li><b>Which components draw an items container at all?</b> A component redrawn by a container
 * declares that container in {@code invTransmitList} (or hooks {@code onInvTransmitHook}). Printed
 * for every component of 1265; none does, because both sections are built by the script.</li>
 * <li><b>Does any other interface draw container 139?</b> Every interface in the cache is scanned;
 * a paging screen or a wider counter elsewhere would have to name the container too.</li>
 * <li><b>How big is the grid layer, and is it scrollable?</b> The grid's layer height against the
 * height the layout script fills decides whether the client could scroll past 40 rows.</li>
 * </ol>
 *
 * <p>Container lengths are printed for the two the price script 2720 branches on (41 and 786) as
 * well as 139 and the backpack 93: a longer container the shop scripts already know about would be
 * a real binding rather than a guess.
 */
public final class Shops3GridProbe {

    static final int SHOP = 1265, STOCK_CONTAINER = 139, BACKPACK_CONTAINER = 93;
    /** The containers client script 2720 has its own price branches for. */
    static final int[] SCRIPT_CONTAINERS = {41, 786};
    /** The components scripts 6082/6087/6088/6089/6093 address, from the CS2 decode. */
    static final int[] SCRIPT_COMPONENTS = {5, 6, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 21, 22, 23, 24, 25, 31, 40, 50};

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));

        System.out.println("== containers ==");
        printContainer(STOCK_CONTAINER, "shop stock grid (varp 304)");
        printContainer(BACKPACK_CONTAINER, "backpack");
        for (int id : SCRIPT_CONTAINERS) printContainer(id, "branched on by price script 2720");

        int files = Cache.STORE.getIndexes()[2].getValidFilesCount(5);
        List<int[]> rows = new ArrayList<int[]>();
        for (int id = 0; id < files; id++) {
            ItemsContainerDefinitions defs = ItemsContainerDefinitions.getItemsContainerDefinitions(id);
            if (defs != null && defs.length > 0) rows.add(new int[]{id, defs.length});
        }
        Collections.sort(rows, new Comparator<int[]>() {
            public int compare(int[] a, int[] b) { return b[1] - a[1]; }
        });
        int over = 0;
        for (int[] row : rows) if (row[1] > 40) over++;
        System.out.println("containers defined=" + rows.size() + " of " + files + " files, longer than 40 slots=" + over);

        System.out.println();
        System.out.println("== interface " + SHOP + ": which components draw an items container ==");
        IComponentDefinitions[] shop = IComponentDefinitions.getInterface(SHOP);
        if (shop == null) { System.out.println("interface " + SHOP + " absent"); return; }
        System.out.println("components=" + shop.length + " decodeFailures=" + IComponentDefinitions.decodeFailures()
                + " incomplete=" + IComponentDefinitions.incompleteDecodes());
        int drawers = 0;
        for (int i = 0; i < shop.length; i++) {
            IComponentDefinitions c = shop[i];
            if (c == null) continue;
            if (c.invTransmitList == null && c.onInvTransmitHook == null) continue;
            drawers++;
            System.out.println("  " + SHOP + ":" + i + " type=" + c.type + " invList=" + Arrays.toString(c.invTransmitList)
                    + " invHook=" + hook(c.onInvTransmitHook) + geometry(c));
        }
        System.out.println("components of " + SHOP + " redrawn by an items container: " + drawers);

        System.out.println();
        System.out.println("== interface " + SHOP + ": the components the layout scripts address ==");
        System.out.println("   (1265:14-18 are the varp-305 section's cells, 1265:20-25 the varp-304 section's;"
                + " both hang under the scroll layer 1265:12 - scripts 6087/6088/6089)");
        for (int i : SCRIPT_COMPONENTS) {
            if (i >= shop.length || shop[i] == null) { System.out.println("  " + SHOP + ":" + i + " absent"); continue; }
            IComponentDefinitions c = shop[i];
            System.out.println("  " + SHOP + ":" + i + " type=" + c.type + " contentType=" + c.contentType
                    + geometry(c) + " parent=" + c.parentLayer + " hidden=" + c.hidden
                    + " invList=" + Arrays.toString(c.invTransmitList)
                    + " varpList=" + Arrays.toString(c.varpTransmitList));
        }

        System.out.println();
        System.out.println("== every interface whose components draw container " + STOCK_CONTAINER + " ==");
        // Index 3 keys interfaces by ARCHIVE and components by file, so the bound is the last
        // archive id; getValidFilesCount(5) is the component count of interface 5 and scanned five
        // interfaces, which is not a measurement of "every interface".
        int interfaces = Cache.STORE.getIndexes()[3].getLastArchiveId() + 1, scanned = 0, hits = 0;
        for (int id = 0; id < interfaces; id++) {
            IComponentDefinitions[] defs;
            try { defs = IComponentDefinitions.getInterface(id); } catch (Throwable ignored) { continue; }
            if (defs == null) continue;
            scanned++;
            for (int i = 0; i < defs.length; i++) {
                IComponentDefinitions c = defs[i];
                if (c == null || c.invTransmitList == null) continue;
                for (int container : c.invTransmitList) {
                    if (container != STOCK_CONTAINER) continue;
                    hits++;
                    System.out.println("  " + id + ":" + i + " type=" + c.type + geometry(c));
                }
            }
        }
        System.out.println("interfaces scanned=" + scanned + ", components naming container " + STOCK_CONTAINER + "=" + hits);
    }

    static void printContainer(int id, String what) {
        ItemsContainerDefinitions defs = ItemsContainerDefinitions.getItemsContainerDefinitions(id);
        System.out.println("  container " + id + " length=" + (defs == null ? -1 : defs.length) + "  (" + what + ")");
    }

    static String geometry(IComponentDefinitions c) {
        return " pos=" + c.positionX + "," + c.positionY + " size=" + c.width + "x" + c.height
                + " layer=" + c.layerWidth + "x" + c.layerHeight + " scrollPos=" + c.scrollPosition;
    }

    static String hook(Object[] hook) {
        if (hook == null) return "-";
        StringBuilder out = new StringBuilder("[");
        for (int i = 0; i < hook.length; i++) {
            if (i > 0) out.append(' ');
            out.append(hook[i] == null ? "null" : hook[i].toString());
        }
        return out.append(']').toString();
    }
}
