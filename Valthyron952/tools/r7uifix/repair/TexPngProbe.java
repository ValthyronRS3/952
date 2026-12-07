import com.rs.cache.Cache;
import java.io.FileOutputStream;
import java.nio.file.Paths;

/** Writes index-53 texture PNGs (5-byte header stripped) to a directory: args cache outDir id... */
public final class TexPngProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        String out = args[1];
        int index = Integer.parseInt(args[2]);
        for (int i = 3; i < args.length; i++) {
            int id = Integer.parseInt(args[i]);
            byte[] d = Cache.STORE.getIndexes()[index].getFile(id, 0);
            if (d == null) { System.out.println(id + " null"); continue; }
            int start = index == 54 ? 6 : 5;
            try (FileOutputStream f = new FileOutputStream(out + "/tex" + index + "_" + id + ".png")) { f.write(d, start, d.length - start); }
            System.out.println(id + " written " + (d.length - start));
        }
    }
}
