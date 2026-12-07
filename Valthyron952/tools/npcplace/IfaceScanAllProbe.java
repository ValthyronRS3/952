import com.rs.cache.Cache;
import com.rs.cache.loaders.IComponentDefinitions;

import java.nio.file.Paths;

/** Scan every interface component's text/name/opBase/ops for substrings, to locate UIs by label. */
public final class IfaceScanAllProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        String[] needles = new String[args.length - 1];
        for (int i = 1; i < args.length; i++) needles[i - 1] = args[i].toLowerCase();
        int hits = 0;
        for (int id = 0; id < 2600; id++) {
            IComponentDefinitions[] components;
            try { components = IComponentDefinitions.getInterface(id); }
            catch (RuntimeException e) { continue; }
            if (components == null) continue;
            for (IComponentDefinitions c : components) {
                if (c == null) continue;
                String[] fields = new String[]{ c.name, c.text, c.pauseText, c.opBase };
                boolean done = false;
                for (String field : fields) {
                    if (done || field == null || field.isEmpty()) continue;
                    String low = field.toLowerCase();
                    for (String needle : needles)
                        if (low.contains(needle)) {
                            System.out.println("iface " + id + " comp " + (c.ihash & 0xFFFF) + " type=" + c.type + " text='" + field + "'");
                            hits++; done = true; break;
                        }
                }
                if (done || c.ops == null) continue;
                for (String op : c.ops) {
                    if (done || op == null || op.isEmpty()) continue;
                    String low = op.toLowerCase();
                    for (String needle : needles)
                        if (low.contains(needle)) {
                            System.out.println("iface " + id + " comp " + (c.ihash & 0xFFFF) + " type=" + c.type + " op='" + op + "'");
                            hits++; done = true; break;
                        }
                }
            }
        }
        System.out.println("hits=" + hits);
    }
}
