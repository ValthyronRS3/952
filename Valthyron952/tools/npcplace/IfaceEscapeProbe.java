import com.rs.cache.Cache;
import com.rs.cache.loaders.IComponentDefinitions;

import java.nio.file.Paths;

/** Print component opBase/text as escaped code points so non-ASCII labels are readable. */
public final class IfaceEscapeProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int i = 1; i < args.length; i++) {
            int id = Integer.parseInt(args[i]);
            IComponentDefinitions[] components = IComponentDefinitions.getInterface(id);
            if (components == null) { System.out.println("interface " + id + ": null"); continue; }
            System.out.println("interface " + id + ": size=" + components.length);
            for (IComponentDefinitions c : components) {
                if (c == null) continue;
                StringBuilder sb = new StringBuilder();
                sb.append("   comp=").append(c.ihash & 0xFFFF).append(" type=").append(c.type);
                if (c.opBase != null && !c.opBase.isEmpty()) sb.append(" opBase=").append(esc(c.opBase));
                if (c.text != null && !c.text.isEmpty()) sb.append(" text=").append(esc(c.text));
                if (c.name != null && !c.name.isEmpty()) sb.append(" name=").append(esc(c.name));
                if (c.ops != null) for (int k = 0; k < c.ops.length; k++)
                    if (c.ops[k] != null && !c.ops[k].isEmpty()) sb.append(" op").append(k).append('=').append(esc(c.ops[k]));
                System.out.println(sb);
            }
        }
    }

    private static String esc(String value) {
        StringBuilder out = new StringBuilder("'");
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            if (ch >= 32 && ch < 127) out.append(ch);
            else out.append(String.format("\\u%04x", (int) ch));
        }
        return out.append('\'').toString();
    }
}
