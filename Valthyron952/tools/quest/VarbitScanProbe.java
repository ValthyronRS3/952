import com.rs.cache.Cache;
import com.rs.cache.loaders.VarBitDefinitions;
import java.nio.file.Paths;

public final class VarbitScanProbe {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        int want = a.length > 1 ? Integer.parseInt(a[1]) : 2492;
        int last = Cache.STORE.getIndexes()[2].getLastFileId(69);
        int found = 0, scanned = 0;
        for (int i = 0; i <= last; i++) {
            byte[] raw = Cache.STORE.getIndexes()[2].getFile(69, i);
            if (raw == null) continue;
            scanned++;
            VarBitDefinitions d;
            try { d = VarBitDefinitions.getClientVarpBitDefinitions(i); } catch (Throwable t) { continue; }
            if (d.baseVar == want) {
                StringBuilder sha = new StringBuilder();
                for (byte b : java.security.MessageDigest.getInstance("SHA-256").digest(raw)) sha.append(String.format("%02x", b & 255));
                System.out.println("varbit " + i + " base=" + d.baseVar + " bits=" + d.startBit + ".." + d.endBit
                        + " width=" + (d.endBit - d.startBit + 1) + " sha256=" + sha);
                found++;
            }
        }
        System.out.println("scanned " + scanned + " varbit files (last=" + last + "); matches=" + found);
    }
}
