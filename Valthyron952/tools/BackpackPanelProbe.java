import com.rs.cache.Cache;
import com.rs.cache.loaders.IComponentDefinitions;

import java.nio.file.Paths;
import java.util.Arrays;

/** Dumps one interface group's components so the money-pouch readout can be identified. */
public final class BackpackPanelProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int i = 1; i < args.length; i++) {
            int group = Integer.parseInt(args[i]);
            IComponentDefinitions[] components = IComponentDefinitions.getInterface(group);
            System.out.println("=== group " + group + " components=" + (components == null ? -1 : components.length));
            if (components == null) continue;
            for (int c = 0; c < components.length; c++) {
                IComponentDefinitions comp = components[c];
                if (comp == null) continue;
                System.out.println(group + ":" + c + " type=" + comp.type + " content=" + comp.contentType
                        + " x=" + comp.positionX + " y=" + comp.positionY + " w=" + comp.width + " h=" + comp.height
                        + " text=" + q(comp.text) + " name=" + q(comp.name) + " pause=" + q(comp.pauseText)
                        + " ops=" + Arrays.toString(comp.ops)
                        + " inv=" + Arrays.toString(comp.invTransmitList)
                        + " varp=" + Arrays.toString(comp.varpTransmitList));
            }
        }
    }
    private static String q(String value) { return value == null ? "<null>" : "\"" + value + "\""; }
}
