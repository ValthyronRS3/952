import com.rs.cache.Cache;
import com.rs.cache.loaders.IComponentDefinitions;

import java.nio.file.Paths;

/** Does the 950 cache still contain the legacy fairy-ring / spirit-tree interfaces? */
public final class IfaceProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int i = 1; i < args.length; i++) {
            int id = Integer.parseInt(args[i]);
            IComponentDefinitions[] components = IComponentDefinitions.getInterface(id);
            if (components == null) { System.out.println("interface " + id + ": null (out of range)"); continue; }
            int populated = 0;
            for (IComponentDefinitions c : components) if (c != null) populated++;
            System.out.println("interface " + id + ": size=" + components.length + " populated=" + populated);
            for (IComponentDefinitions c : components) {
                if (c == null) continue;
                StringBuilder sb = new StringBuilder();
                sb.append("   comp=").append(c.ihash & 0xFFFF).append(" type=").append(c.type)
                        .append(" parent=").append(c.parentLayer).append(" hidden=").append(c.hidden);
                if (c.ops != null) {
                    for (int k = 0; k < c.ops.length; k++)
                        if (c.ops[k] != null && !c.ops[k].isEmpty())
                            sb.append(" op").append(k).append("=").append(c.ops[k]);
                }
                System.out.println(sb);
            }
        }
    }
}
