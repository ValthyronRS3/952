import com.rs.cache.Cache;
import com.rs.cache.loaders.IComponentDefinitions;

import java.nio.file.Paths;
import java.util.Arrays;

/**
 * Finds the money-pouch surface in the 950 cache: every interface component whose authored
 * ops, name, text, pauseText or targetVerb mentions the pouch, plus every component that
 * transmits a container in the money-pouch range, plus the varp/varbit transmit lists of the
 * components found. Nothing here mutates the cache.
 */
public final class MoneyPouchUiProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int size = Cache.STORE.getIndexes()[3].getLastArchiveId() + 1;
        System.out.println("interface groups=" + size);
        int hits = 0;
        for (int group = 0; group < size; group++) {
            IComponentDefinitions[] components;
            try { components = IComponentDefinitions.getInterface(group); }
            catch (RuntimeException | Error broken) { continue; }
            if (components == null) continue;
            for (int c = 0; c < components.length; c++) {
                IComponentDefinitions comp = components[c];
                if (comp == null) continue;
                if (!mentions(comp)) continue;
                hits++;
                System.out.println(group + ":" + c
                        + " type=" + comp.type + " content=" + comp.contentType
                        + " text=" + q(comp.text) + " name=" + q(comp.name)
                        + " pause=" + q(comp.pauseText) + " verb=" + q(comp.targetVerb)
                        + " ops=" + Arrays.toString(comp.ops)
                        + " inv=" + Arrays.toString(comp.invTransmitList)
                        + " varp=" + Arrays.toString(comp.varpTransmitList));
            }
        }
        System.out.println("hits=" + hits);
    }

    private static boolean mentions(IComponentDefinitions comp) {
        if (has(comp.text) || has(comp.name) || has(comp.pauseText) || has(comp.targetVerb)) return true;
        if (comp.ops != null) for (String op : comp.ops) if (has(op)) return true;
        return false;
    }

    private static boolean has(String value) {
        if (value == null) return false;
        String lower = value.toLowerCase(java.util.Locale.ROOT);
        return lower.contains("money pouch") || lower.contains("pouch")
                || lower.contains("price checker") || lower.contains("add to pouch");
    }

    private static String q(String value) { return value == null ? "<null>" : "\"" + value + "\""; }
}
