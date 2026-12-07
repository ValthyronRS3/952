import com.rs.cache.Cache;
import java.nio.file.Paths;
import java.security.MessageDigest;

/** SKILLS15 runecrafting: prints kind.id=sha256(raw definition) pins. Args: kind:id[-id],... (object/npc/item/sequence/graphic/struct). */
public class RcPins15 {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int i = 1; i < args.length; i++) for (String spec : args[i].split(",")) {
            String[] kv = spec.split(":"); String kind = kv[0];
            String[] range = kv[1].split("-"); int lo = Integer.parseInt(range[0]), hi = range.length > 1 ? Integer.parseInt(range[1]) : lo;
            int index = kind.equals("object") ? 16 : kind.equals("npc") ? 18 : kind.equals("item") ? 19 : kind.equals("graphic") ? 21 : kind.equals("struct") ? 22 : 20;
            int shift = index == 22 ? 5 : index == 18 || index == 20 ? 7 : 8;
            for (int id = lo; id <= hi; id++) {
                byte[] raw = Cache.STORE.getIndexes()[index].getFile(id >>> shift, id & ((1 << shift) - 1));
                if (raw == null) { System.out.println("# missing " + kind + "." + id); continue; }
                StringBuilder h = new StringBuilder();
                for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) h.append(String.format("%02x", b & 255));
                System.out.println(kind + "." + id + "=" + h);
            }
        }
        System.exit(0);
    }
}
