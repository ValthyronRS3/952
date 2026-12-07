import com.rs.cache.Cache;
import java.nio.file.Paths;
import java.security.MessageDigest;

/** Prints kind.id=sha256(raw definition) for item (19/8), npc (18/7), object (16/8), sequence (20/7). */
public final class ArcShaTool {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int a = 1; a < args.length; a++) {
            String[] kv = args[a].split(":"); int id = Integer.parseInt(kv[1]);
            int index, shift;
            switch (kv[0]) { case "item": index = 19; shift = 8; break; case "npc": index = 18; shift = 7; break;
                case "object": index = 16; shift = 8; break; default: index = 20; shift = 7; }
            byte[] raw = Cache.STORE.getIndexes()[index].getFile(id >>> shift, id & ((1 << shift) - 1));
            StringBuilder hex = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) hex.append(String.format("%02x", b & 255));
            System.out.println(kv[0] + "." + id + "=" + hex);
        }
    }
}
