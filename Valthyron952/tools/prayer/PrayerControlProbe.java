import com.rs.cache.Cache;
import com.rs.cache.loaders.IComponentDefinitions;
import java.nio.file.Paths;
import java.util.Arrays;

/** Read-only: ops, text, transmit lists and hooks of the prayer controls this stream routes. */
public class PrayerControlProbe {
    static final int[][] COMPONENTS = {{1430,16},{1430,17},{1430,18},{1458,18},{1458,19},{1458,25},{1458,27},{1458,33},{1458,40},{1458,48},{1458,53},
        {1457,16},{1457,28},{1457,30},{1457,36},{1457,44},{1457,50},{1457,51},
        {1890,4},{1890,6},{1890,7},{1890,10},{1890,21},{1890,23},{1890,37},{1890,38},{1890,48},{1890,53},{1890,54},{1890,62},{1890,76},{1890,80},{1890,81},{1890,86},{1890,90},{1890,99},{1477,728},{1477,730},{1477,822}};
    public static void main(String[] args) throws Exception {
        System.setProperty("native950.spawns", "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int[] c : COMPONENTS) {
            IComponentDefinitions[] face = IComponentDefinitions.getInterface(c[0]);
            IComponentDefinitions d = face == null || c[1] >= face.length ? null : face[c[1]];
            if (d == null) { System.out.println(c[0] + ":" + c[1] + " ABSENT"); continue; }
            System.out.println(c[0] + ":" + c[1] + " type=" + d.type + " text='" + d.text + "' name='" + d.name + "' opBase='" + d.opBase
                + "' ops=" + Arrays.toString(d.ops) + " varpTransmit=" + Arrays.toString(d.varpTransmitList)
                + " onOp=" + hook(d.onOptHook) + " settings=" + (d.activeProperties == null ? "null" : Integer.toHexString(d.activeProperties.settings))
                + " hidden=" + d.hidden + " fail=" + d.decodeFailureReason);
        }
        if (args.length > 1 && args[1].equals("all1890")) {
            IComponentDefinitions[] face = IComponentDefinitions.getInterface(1890);
            for (int i = 0; i < face.length; i++) { IComponentDefinitions d = face[i]; if (d == null) continue;
                System.out.println("1890:" + i + " type=" + d.type + " text='" + d.text + "' ops=" + Arrays.toString(d.ops) + " onOp=" + hook(d.onOptHook) + " settings=" + (d.activeProperties == null ? "null" : Integer.toHexString(d.activeProperties.settings))); }
        }
        System.exit(0);
    }
    static String hook(Object[] hook) { return hook == null ? "null" : Arrays.toString(hook); }
}
