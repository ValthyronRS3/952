import com.rs.cache.Cache;
import java.nio.file.Paths;

public final class SkyCfgProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int from = Integer.parseInt(args[1]), to = Integer.parseInt(args[2]);
        for (int id = from; id <= to; id++) {
            byte[] d;
            try { d = Cache.STORE.getIndexes()[2].getFile(29, id); } catch (Throwable t) { System.out.println(id + " error " + t); continue; }
            if (d == null) { System.out.println(id + " null"); continue; }
            StringBuilder sb = new StringBuilder();
            for (int k = 0; k < d.length; k++) sb.append(String.format("%02x ", d[k] & 255));
            System.out.println(id + " len " + d.length + " : " + sb);
        }
    }
}
