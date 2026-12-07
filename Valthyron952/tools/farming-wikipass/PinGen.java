import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.*;

/** args: patch:<base> (base + every morph + varbit + varp) and item:<id>; prints properties lines and VARBIT decode rows. */
public class PinGen {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        TreeMap<String,String> out = new TreeMap<>();
        for (int i = 1; i < a.length; i++) {
            String[] kv = a[i].split(":"); int id = Integer.parseInt(kv[1]);
            if (kv[0].equals("item")) { out.put("item." + id, sha(19, id >>> 8, id & 255)); continue; }
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
            out.put("object." + id, sha(16, id >>> 8, id & 255));
            for (int t : d.transforms) if (t >= 0) out.put("object." + t, sha(16, t >>> 8, t & 255));
            VarBitDefinitions b = VarBitDefinitions.getClientVarpBitDefinitions(d.configFileId);
            out.put("varbit." + d.configFileId, sha(2, 69, d.configFileId));
            out.put("varp." + b.baseVar, sha(2, 60, b.baseVar));
            System.out.println("VARBIT\t" + id + "\t" + d.configFileId + "\t" + b.baseVar + "\t" + b.startBit + "\t" + b.endBit + "\tmorphs=" + d.transforms.length);
        }
        for (Map.Entry<String,String> e : out.entrySet()) System.out.println("PIN\t" + e.getKey() + "=" + e.getValue());
    }
    static String sha(int index, int archive, int file) throws Exception {
        byte[] data = Cache.STORE.getIndexes()[index].getFile(archive, file);
        if (data == null) return "-";
        StringBuilder h = new StringBuilder();
        for (byte v : MessageDigest.getInstance("SHA-256").digest(data)) h.append(String.format("%02x", v & 255));
        return h.toString();
    }
}
