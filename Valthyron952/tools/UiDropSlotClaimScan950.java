import com.rs.cache.Cache;
import com.rs.cache.filestore.store.Index;
import com.rs.cache.loaders.IComponentDefinitions;

import java.nio.file.Paths;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Finds which interface belongs in a HUD slot by the cache's own declaration rather than by trying
 * mounts: a panel's component carries an onLoad hook {@code [8420, ..., <struct>, <slotKey>]} naming
 * the enum 7716 key it occupies. That is the convention the death2 round-2 derivation used to prove
 * interface 1483 belongs in slot 1010, and the convention interface 1448's own attach points use
 * ({@code [8409, 2001..2005]}).
 *
 * <pre>
 *   java ... UiDropSlotClaimScan950 &lt;cachePath&gt; &lt;slotKey&gt;...
 * </pre>
 *
 * Prints every component of every interface group whose onLoad (or any additional hook) contains one
 * of the requested keys next to a plausible struct id. Read-only.
 */
public final class UiDropSlotClaimScan950 {

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Set<Integer> keys = new HashSet<Integer>();
        for (int i = 1; i < args.length; i++) keys.add(Integer.valueOf(args[i].trim()));
        Index index = Cache.STORE.getIndexes()[3];
        int last = index.getLastArchiveId(), groups = 0, hits = 0;
        for (int iface = 0; iface <= last; iface++) {
            if (!index.archiveExists(iface)) continue;
            groups++;
            IComponentDefinitions[] components;
            try { components = IComponentDefinitions.getInterface(iface); }
            catch (RuntimeException failure) { continue; }
            if (components == null) continue;
            for (int c = 0; c < components.length; c++) {
                IComponentDefinitions comp = components[c];
                if (comp == null) continue;
                if (report(iface, c, "onLoad", comp.onLoadHook, keys)) hits++;
                if (comp.additionalHooks != null)
                    for (Object[] hook : comp.additionalHooks) if (report(iface, c, "hook", hook, keys)) hits++;
            }
        }
        System.out.println("scanned " + groups + " interface groups; " + hits + " component(s) claim one of " + keys);
    }

    static boolean report(int iface, int c, String kind, Object[] hook, Set<Integer> keys) {
        if (hook == null || hook.length < 2) return false;
        // The slot key is the LAST integer argument of the 8420-family attach hook.
        Object script = hook[0];
        if (!(script instanceof Integer)) return false;
        Object lastArgument = hook[hook.length - 1];
        if (!(lastArgument instanceof Integer) || !keys.contains(lastArgument)) return false;
        System.out.println(iface + ":" + c + " " + kind + "=" + Arrays.toString(hook));
        return true;
    }
}
