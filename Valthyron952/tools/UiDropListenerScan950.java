import com.rs.cache.Cache;
import com.rs.cache.filestore.store.Index;
import com.rs.cache.loaders.IComponentDefinitions;

import java.nio.file.Paths;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Sweeps every interface group in index 3 and reports every component that LISTENS for one of the
 * ids the live session's writes were dropped for: varpTransmitList / varcTransmitList /
 * varcstrTransmitList entries plus the hook the client runs when that var is transmitted.
 *
 * <p>This is the only evidence that establishes what a dropped write would have drawn: a component
 * that declares the id and names the script it redraws with. Read-only.
 */
public final class UiDropListenerScan950 {

    static final Set<Integer> VARPS = new HashSet<Integer>(Arrays.asList(
            1029,1030,1031,1032,1033,1034,1035,1037,1038,1039,
            711,712,713,714,715,716,717,718,722,895,3561,3562,3563,3596,10348,689,6890));
    static final Set<Integer> VARCS = new HashSet<Integer>(Arrays.asList(
            2360,779,2911,5886,5887,5888,5889,5890,5891,5892,5893,5894,5895,5896,
            5897,5898,5899,5900,5901,5902,5903,5904,5905,5906));

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Index index = Cache.STORE.getIndexes()[3];
        int last = index.getLastArchiveId();
        int groups = 0, scanned = 0;
        for (int iface = 0; iface <= last; iface++) {
            if (!index.archiveExists(iface)) continue;
            groups++;
            IComponentDefinitions[] components;
            try { components = IComponentDefinitions.getInterface(iface); }
            catch (RuntimeException failure) { System.out.println("interface " + iface + " decode failed: " + failure); continue; }
            if (components == null) continue;
            for (int c = 0; c < components.length; c++) {
                IComponentDefinitions comp = components[c];
                if (comp == null) continue;
                scanned++;
                report(iface, c, "varp", comp.varpTransmitList, VARPS, comp.onVarpTransmitHook, comp);
                report(iface, c, "varc", comp.varcTransmitList, VARCS, comp.onVarcTransmitHook, comp);
                report(iface, c, "varcstr", comp.varcstrTransmitList, VARCS, comp.onVarcstrTransmitHook, comp);
            }
        }
        System.out.println("scanned " + scanned + " components in " + groups + " interface groups");
    }

    static void report(int iface, int c, String kind, int[] list, Set<Integer> wanted, Object[] hook, IComponentDefinitions comp) {
        if (list == null) return;
        for (int id : list) {
            if (!wanted.contains(id)) continue;
            System.out.println(kind + " " + id + " -> " + iface + ":" + c + " type=" + comp.type
                    + " hook=" + hook(hook) + " list=" + Arrays.toString(list)
                    + " onLoad=" + hook(comp.onLoadHook) + " text=" + (comp.text == null ? "-" : "\"" + comp.text + "\""));
        }
    }

    static String hook(Object[] hook) {
        if (hook == null) return "-";
        StringBuilder out = new StringBuilder("[");
        for (int i = 0; i < hook.length; i++) { if (i > 0) out.append(' '); out.append(hook[i]); }
        return out.append(']').toString();
    }
}
