import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import java.nio.file.Paths;
import java.util.Arrays;

/** Fourth pass: dump every candidate thievable-chest parent (transform array + varbit) so the
 *  chest table can be generated from the cache rather than transcribed. */
public final class ThievingChestDump950 {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int[] ranges = {134630, 134700, 135670, 135740};
        for (int r = 0; r < ranges.length; r += 2) {
            for (int id = ranges[r]; id <= ranges[r + 1]; id++) {
                ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
                if (d == null || !d.loaded) continue;
                String opts = d.options == null ? "-" : Arrays.toString(d.options);
                System.out.println(id + "\t" + d.name + "\t" + opts + "\t" + d.sizeX + "x" + d.sizeY
                        + "\ttransform=" + (d.transforms == null ? "-" : Arrays.toString(d.transforms))
                        + "\tvarbit=" + d.configFileId + "\tvarp=" + d.configId);
            }
        }
    }
}
