import com.rs.cache.Cache;
import com.rs.cache.loaders.IComponentDefinitions;
import com.rs.cache.loaders.ClientScriptMap;
import java.nio.file.*; import java.security.MessageDigest; import java.util.*;

/** Verify the exact cache identities a native shop binding would need. */
public final class ShopBindingProbe950 {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        System.out.println("== interface 1265 components used by ShopViewer ==");
        IComponentDefinitions[] shop = IComponentDefinitions.getInterface(1265);
        for (int c : new int[]{20,28,82,0}) describe(shop, 1265, c);
        System.out.println();
        System.out.println("== interface 1266 (inventory side) ==");
        IComponentDefinitions[] inv = IComponentDefinitions.getInterface(1266);
        for (int c = 0; c < (inv == null ? 0 : inv.length); c++) describe(inv, 1266, c);
        System.out.println();
        System.out.println("== script 8420 (layout) ==");
        try {
            byte[] raw = Cache.STORE.getIndexes()[12].getFile(8420 >>> 8, 8420 & 255);
            System.out.println("  script 8420: " + (raw == null ? "<absent from index 12>" : raw.length + " bytes sha256=" + sha(raw)));
        } catch (Throwable t) { System.out.println("  script 8420 lookup failed: " + t); }
    }
    static void describe(IComponentDefinitions[] defs, int iface, int c) {
        if (defs == null || c >= defs.length || defs[c] == null) { System.out.println("  [" + c + "] absent"); return; }
        IComponentDefinitions d = defs[c];
        List<String> ops = new ArrayList<>();
        if (d.ops != null) for (String o : d.ops) if (o != null && !o.isEmpty()) ops.add(o);
        System.out.println("  [" + c + "] type=" + d.type + " contentType=" + d.contentType
            + " size=" + d.width + "x" + d.height
            + (ops.isEmpty() ? "" : " ops=" + ops)
            + (d.invTransmitList != null && d.invTransmitList.length > 0 ? " inv=" + Arrays.toString(d.invTransmitList) : "")
            + (d.text != null && !d.text.isEmpty() ? " text='" + d.text + "'" : ""));
    }
    static String sha(byte[] b) throws Exception {
        StringBuilder s = new StringBuilder();
        for (byte v : MessageDigest.getInstance("SHA-256").digest(b)) s.append(String.format("%02x", v & 255));
        return s.toString();
    }
}
