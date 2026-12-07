import com.rs.cache.Cache;
import com.rs.cache.loaders.IComponentDefinitions;
import com.rs.cache.loaders.ItemsContainerDefinitions;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Round 3 follow-up: can the 950 shop screen's SECOND stock section be bound, and to what?
 *
 * <p>The verification pass established that interface 1265 draws two stacked sections - the layout
 * script 6087 loops the container in varp 305 into components 1265:14-18 and the container in
 * varp 304 into 1265:20-25 - and that this server sends varp 305 = -1, which is the only reason a
 * native player sees one 40-row counter. Two questions followed: what is that section FOR, and which
 * items container belongs in it?
 *
 * <p><b>The first question is settled, and it settles the matter.</b> Script 6089 chooses a cell's
 * options and price text by the same comparison it chooses the component family with: for the
 * varp-305 section it writes the literal price text "Free!" (instructions 484-489) and the options
 * "Take 1/5/10/50/500/All" (189-246), where the varp-304 section gets "Buy ..." priced by 2720 and
 * the backpack gets "Sell ...". The upper section is a free-collection list, so a truncated store's
 * purchasable overflow rows cannot be put in it whatever container is chosen. See
 * {@code reports/r3-shops3-ui-scripts.json}, key {@code secondSection}.
 *
 * <p>This probe is the remaining half of the record: <b>what the cache can and cannot say about the
 * container itself</b>, kept because it is the measurement any future free-stock binding would need.
 *
 * <p>What the cache can and cannot answer:
 * <ul>
 * <li>No client script writes varp 304 or varp 305 (measured at the byte level over all 21,098
 * scripts in {@code tools/shops3_shop_scripts.py}), so the cache carries no statement of the form
 * "the second section is container N". Both containers are the server's choice, exactly as the
 * lower one already is.</li>
 * <li>The price script 2720 does branch on varp 304 == 41 twice (instructions 59-62 and 96-99), so
 * 41 is a container the client's own shop pricing knows about. That is evidence about the LOWER
 * section's variable, not the upper one's.</li>
 * <li>What the cache CAN settle is whether a candidate container is free: its declared length, and
 * whether any component of any interface redraws from it. A container some other screen draws would
 * collide with the shop's sends.</li>
 * </ul>
 *
 * <p>So this probe prints, for every items container the cache declares: its length, and every
 * interface component whose {@code invTransmitList} names it. The shop candidates are called out.
 * A conclusion drawn from it must say plainly that the id is the server's choice and not a retail
 * binding read out of the cache.
 */
public final class Shops3SecondSectionProbe {

    static final int SHOP_STOCK = 139, BACKPACK = 93, EQUIPMENT = 94, BANK = 95;
    /** The containers the shop price script 2720 has its own branches for. */
    static final int[] SCRIPT_CONTAINERS = {41, 786};

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));

        int containerFiles = Cache.STORE.getIndexes()[2].getValidFilesCount(5);
        Map<Integer, Integer> lengths = new LinkedHashMap<Integer, Integer>();
        for (int id = 0; id < containerFiles; id++) {
            ItemsContainerDefinitions defs = ItemsContainerDefinitions.getItemsContainerDefinitions(id);
            if (defs != null && defs.length > 0) lengths.put(Integer.valueOf(id), Integer.valueOf(defs.length));
        }
        System.out.println("items containers declared=" + lengths.size() + " of " + containerFiles + " files");

        // Every interface, keyed by archive id, as Shops3GridProbe's corrected bound does.
        int interfaces = Cache.STORE.getIndexes()[3].getLastArchiveId() + 1, scanned = 0;
        Map<Integer, List<String>> drawnBy = new LinkedHashMap<Integer, List<String>>();
        for (int id = 0; id < interfaces; id++) {
            IComponentDefinitions[] defs;
            try { defs = IComponentDefinitions.getInterface(id); } catch (Throwable ignored) { continue; }
            if (defs == null) continue;
            scanned++;
            for (int i = 0; i < defs.length; i++) {
                IComponentDefinitions c = defs[i];
                if (c == null || c.invTransmitList == null) continue;
                for (int container : c.invTransmitList) {
                    List<String> where = drawnBy.get(Integer.valueOf(container));
                    if (where == null) drawnBy.put(Integer.valueOf(container), where = new ArrayList<String>());
                    where.add(id + ":" + i);
                }
            }
        }
        System.out.println("interfaces scanned=" + scanned
                + ", containers named by at least one component=" + drawnBy.size());

        System.out.println();
        System.out.println("== the containers this screen already uses, and the ones its scripts name ==");
        report(lengths, drawnBy, SHOP_STOCK, "shop stock grid, sent in varp 304");
        report(lengths, drawnBy, BACKPACK, "backpack; 6087 draws it in the LOWER section on the Sell tab");
        report(lengths, drawnBy, EQUIPMENT, "equipment");
        report(lengths, drawnBy, BANK, "bank");
        for (int id : SCRIPT_CONTAINERS) report(lengths, drawnBy, id, "branched on by price script 2720 (varp 304 == it)");

        System.out.println();
        System.out.println("== every container at least as long as the shop grid (40), and who draws it ==");
        List<Integer> big = new ArrayList<Integer>();
        for (Map.Entry<Integer, Integer> row : lengths.entrySet())
            if (row.getValue().intValue() >= 40) big.add(row.getKey());
        Collections.sort(big);
        System.out.println("(sorted by id)");
        int free = 0;
        for (Integer id : big) {
            List<String> where = drawnBy.get(id);
            if (where == null) free++;
            System.out.println("  container " + id + " length=" + lengths.get(id)
                    + " drawnBy=" + (where == null ? "NOTHING" : where.toString()));
        }
        System.out.println("containers >= 40 slots: " + big.size() + ", of which no interface component draws: " + free);

        System.out.println();
        System.out.println("== conclusion inputs ==");
        System.out.println("  no script writes varp 304 or varp 305, so the cache names no container for either section;");
        System.out.println("  the shop screen's own container (139) is drawn by " + describe(drawnBy.get(Integer.valueOf(SHOP_STOCK)))
                + ", which is how the server is free to choose it.");
    }

    static void report(Map<Integer, Integer> lengths, Map<Integer, List<String>> drawnBy, int id, String what) {
        Integer length = lengths.get(Integer.valueOf(id));
        List<String> where = drawnBy.get(Integer.valueOf(id));
        System.out.println("  container " + id + " length=" + (length == null ? -1 : length.intValue())
                + " drawnBy=" + describe(where) + "  (" + what + ")");
    }

    static String describe(List<String> where) {
        return where == null ? "NOTHING" : Arrays.toString(where.toArray());
    }
}
