import com.rs.cache.Cache;
import com.rs.cache.loaders.IComponentDefinitions;

import java.nio.file.Paths;

/** Scan every interface component's ops for substrings, to locate modern transport UIs by name. */
public final class IfaceSearchProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        String[] needles = new String[args.length - 1];
        for (int i = 1; i < args.length; i++) needles[i - 1] = args[i].toLowerCase();
        int scanned = 0, hits = 0;
        for (int id = 0; id < 2600; id++) {
            IComponentDefinitions[] components;
            try { components = IComponentDefinitions.getInterface(id); }
            catch (RuntimeException e) { continue; }
            if (components == null) continue;
            boolean populated = false;
            for (IComponentDefinitions c : components) if (c != null) { populated = true; break; }
            if (!populated) continue;
            scanned++;
            for (IComponentDefinitions c : components) {
                if (c == null || c.ops == null) continue;
                for (String op : c.ops) {
                    if (op == null || op.isEmpty()) continue;
                    String low = op.toLowerCase();
                    for (String needle : needles) {
                        if (low.contains(needle)) {
                            System.out.println("iface " + id + " comp " + (c.ihash & 0xFFFF) + " type=" + c.type + " op='" + op + "'");
                            hits++;
                            break;
                        }
                    }
                }
            }
        }
        System.out.println("scanned=" + scanned + " hits=" + hits);
    }
}
