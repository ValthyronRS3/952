import com.rs.cache.Cache;
import java.nio.file.Paths;

public final class TexHeadProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int[] indexes = {8, 26, 47, 48};
        for (int i = 1; i < args.length; i++) {
            int id = Integer.parseInt(args[i]);
            for (int idx : indexes) {
                byte[] d;
                try { d = Cache.STORE.getIndexes()[idx].getFile(id, 0); } catch (Throwable t) { System.out.println(id + " idx " + idx + " error " + t); continue; }
                if (d == null) { System.out.println(id + " idx " + idx + " null"); continue; }
                StringBuilder sb = new StringBuilder();
                for (int k = 0; k < Math.min(48, d.length); k++) sb.append(String.format("%02x ", d[k] & 255));
                System.out.println(id + " idx " + idx + " len " + d.length + " : " + sb);
            }
        }
    }
}
