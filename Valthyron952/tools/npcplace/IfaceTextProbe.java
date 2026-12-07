import com.rs.cache.Cache;
import com.rs.cache.loaders.IComponentDefinitions;

import java.nio.file.Paths;

/** Dump component text/name/hooks so script-driven transport interfaces can be mapped. */
public final class IfaceTextProbe {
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
                if (c.name != null && !c.name.isEmpty()) sb.append(" name='").append(c.name).append('\'');
                if (c.text != null && !c.text.isEmpty()) sb.append(" text='").append(c.text).append('\'');
                if (c.pauseText != null && !c.pauseText.isEmpty()) sb.append(" pause='").append(c.pauseText).append('\'');
                if (c.opBase != null && !c.opBase.isEmpty()) sb.append(" opBase='").append(c.opBase).append('\'');
                if (c.ops != null) for (int k = 0; k < c.ops.length; k++)
                    if (c.ops[k] != null && !c.ops[k].isEmpty()) sb.append(" op").append(k).append("='").append(c.ops[k]).append('\'');
                if (c.onClickHook != null) sb.append(" onClickHook[len=").append(c.onClickHook.length).append("]");
                if (c.onVarpTransmitHook != null) sb.append(" onVarpTransmit[len=").append(c.onVarpTransmitHook.length).append("]");
                if (c.onVarcTransmitHook != null) sb.append(" onVarcTransmit[len=").append(c.onVarcTransmitHook.length).append("]");
                System.out.println(sb);
            }
        }
    }
}
