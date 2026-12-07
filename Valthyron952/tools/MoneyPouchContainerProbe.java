import com.rs.cache.Cache;
import com.rs.cache.loaders.IComponentDefinitions;
import com.rs.network.io.InputStream;
import com.rs.utils.Utils;

import java.nio.file.Paths;
import java.util.Arrays;
import java.util.TreeSet;

/**
 * Whole-cache interface scan that decodes if3 components one at a time, so a group holding a
 * single legacy if1 component does not hide the rest of the cache (which
 * {@code IComponentDefinitions.getInterface} does by throwing for the whole group).
 *
 * Prints: every component that transmits container 623 (the 910 money-pouch container), every
 * component whose authored strings mention the pouch, and the complete set of transmitted
 * container ids so the money-pouch container can be recognised if it has another id here.
 */
public final class MoneyPouchContainerProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int groups = Cache.STORE.getIndexes()[3].getLastArchiveId() + 1;
        TreeSet<Integer> containers = new TreeSet<Integer>();
        int if1Components = 0, decoded = 0, pouchHits = 0;
        for (int group = 0; group < groups; group++) {
            int size;
            try { size = Utils.getInterfaceDefinitionsComponentsSize(group); }
            catch (RuntimeException | Error broken) { continue; }
            for (int c = 0; c < size; c++) {
                byte[] data;
                try { data = Cache.STORE.getIndexes()[3].getFile(group, c); }
                catch (RuntimeException | Error broken) { continue; }
                if (data == null || data.length == 0) continue;
                if (data[0] != -1) { if1Components++; continue; }
                IComponentDefinitions comp = new IComponentDefinitions();
                try { comp.decode(new InputStream(data)); }
                catch (RuntimeException | Error broken) { continue; }
                decoded++;
                if (comp.invTransmitList != null)
                    for (int container : comp.invTransmitList) {
                        containers.add(container);
                        if (container == 623)
                            System.out.println("container 623 -> " + group + ":" + c
                                    + " type=" + comp.type + " ops=" + Arrays.toString(comp.ops));
                    }
                if (mentions(comp)) {
                    pouchHits++;
                    System.out.println("pouch text -> " + group + ":" + c + " text=" + q(comp.text)
                            + " name=" + q(comp.name) + " ops=" + Arrays.toString(comp.ops));
                }
            }
        }
        System.out.println("groups=" + groups + " decodedComponents=" + decoded
                + " if1Components=" + if1Components + " pouchTextHits=" + pouchHits);
        System.out.println("transmitted containers=" + containers);
    }

    private static boolean mentions(IComponentDefinitions comp) {
        if (has(comp.text) || has(comp.name) || has(comp.pauseText) || has(comp.targetVerb)) return true;
        if (comp.ops != null) for (String op : comp.ops) if (has(op)) return true;
        return false;
    }

    private static boolean has(String value) {
        if (value == null) return false;
        String lower = value.toLowerCase(java.util.Locale.ROOT);
        return lower.contains("pouch") || lower.contains("price checker");
    }

    private static String q(String value) { return value == null ? "<null>" : "\"" + value + "\""; }
}
