import com.rs.cache.Cache;
import com.rs.cache.loaders.AnimationDefinitions;
import java.nio.file.Paths;

/** SKILLS15 runecrafting: print each sequence's first frame archive/file and the frame's leading framebase short. */
public class RcSeqBase {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int i = 1; i < args.length; i++) for (String s : args[i].split(",")) {
            int id = Integer.parseInt(s.trim());
            AnimationDefinitions d = AnimationDefinitions.getAnimationDefinitions(id);
            if (d == null || d.anIntArray2139 == null || d.anIntArray2139.length == 0) { System.out.println("seq\t" + id + "\tno frames modern25=" + (d == null ? "null" : d.modernInt25)); continue; }
            int f = d.anIntArray2139[0]; int arch = f >>> 16, file = f & 0xffff;
            byte[] raw = Cache.STORE.getIndexes()[0].getFile(arch, file);
            String base = raw == null || raw.length < 2 ? "?" : String.valueOf(((raw[0] & 0xff) << 8) | (raw[1] & 0xff));
            System.out.println("seq\t" + id + "\tframes=" + d.anIntArray2139.length + "\tarch=" + arch + "\tbase=" + base + "\tleft=" + d.leftHandItem + "\tright=" + d.rightHandItem + "\tm25=" + d.modernInt25);
        }
    }
}
