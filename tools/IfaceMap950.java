import com.rs.cache.Cache;
import com.rs.cache.loaders.IComponentDefinitions;
import java.nio.file.*;
import java.util.*;

/** Component map for an interface, now that getInterface() decodes IF1. Shows the bindable surface. */
public final class IfaceMap950 {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        for (int i = 1; i < a.length; i++) {
            int id = Integer.parseInt(a[i]);
            IComponentDefinitions[] defs = IComponentDefinitions.getInterface(id);
            System.out.println("==== interface " + id + " : " + (defs == null ? "null" : defs.length + " components") + " ====");
            if (defs == null) continue;
            for (int c = 0; c < defs.length; c++) {
                IComponentDefinitions d = defs[c];
                if (d == null) continue;
                List<String> ops = new ArrayList<>();
                if (d.ops != null) for (String o : d.ops) if (o != null && !o.isEmpty()) ops.add(o);
                boolean interesting = !ops.isEmpty() || (d.invTransmitList != null && d.invTransmitList.length > 0)
                        || (d.text != null && !d.text.isEmpty()) || d.onOptHook != null || d.onClickHook != null;
                if (!interesting) continue;
                StringBuilder b = new StringBuilder();
                b.append(String.format("  [%3d] type=%-2d contentType=%-5d size=%dx%d", c, d.type, d.contentType, d.width, d.height));
                if (!ops.isEmpty()) b.append(" ops=").append(ops);
                if (d.opBase != null && !d.opBase.isEmpty()) b.append(" opBase='").append(d.opBase).append("'");
                if (d.text != null && !d.text.isEmpty()) b.append(" text='").append(d.text.replace("\n","\n")).append("'");
                if (d.invTransmitList != null && d.invTransmitList.length > 0) b.append(" inv=").append(Arrays.toString(d.invTransmitList));
                if (d.onOptHook != null) b.append(" onOpt=").append(hook(d.onOptHook));
                if (d.onClickHook != null) b.append(" onClick=").append(hook(d.onClickHook));
                System.out.println(b);
            }
        }
    }
    static String hook(Object[] h) {
        if (h == null || h.length == 0) return "[]";
        StringBuilder b = new StringBuilder("[");
        for (int i = 0; i < h.length && i < 6; i++) { if (i>0) b.append(","); b.append(h[i]); }
        return b.append(h.length > 6 ? ",..." : "").append("]").toString();
    }
}
