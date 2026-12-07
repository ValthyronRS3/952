import com.rs.cache.Cache;
import com.rs.cache.loaders.IComponentDefinitions;
import java.nio.file.Paths;

/** Search every interface component's text/name/ops for substrings. */
public final class ArcIfaceSearch {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int id = 0; id < 2700; id++) {
            IComponentDefinitions[] components;
            try { components = IComponentDefinitions.getInterface(id); } catch (RuntimeException e) { continue; }
            if (components == null) continue;
            for (IComponentDefinitions c : components) {
                if (c == null) continue;
                StringBuilder all = new StringBuilder();
                if (c.text != null) all.append(c.text).append(" | ");
                if (c.name != null) all.append(c.name).append(" | ");
                if (c.opBase != null) all.append(c.opBase).append(" | ");
                if (c.ops != null) for (String op : c.ops) if (op != null) all.append(op).append(" | ");
                String low = all.toString().toLowerCase();
                for (int i = 1; i < args.length; i++) if (low.contains(args[i].toLowerCase())) {
                    System.out.println("iface " + id + " comp " + (c.ihash & 0xFFFF) + " type=" + c.type + " :: " + all.toString().replace('\n', ' '));
                    break;
                }
            }
        }
    }
}
