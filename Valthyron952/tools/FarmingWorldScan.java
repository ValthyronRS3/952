import com.rs.cache.Cache;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.utils.Utils;
import java.lang.reflect.Field;
import java.nio.file.Paths;
import java.util.*;

/** Locate every placement of the given base object ids across all 950 map regions. */
public class FarmingWorldScan {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        Set<Integer> wanted = new TreeSet<>();
        for (int i = 1; i < a.length; i++) wanted.add(Integer.parseInt(a[i]));
        Field f = Region.class.getDeclaredField("objects"); f.setAccessible(true);
        int regions = 0, found = 0;
        for (int rx = 0; rx < 256; rx++) for (int ry = 0; ry < 256; ry++) {
            int archive = Utils.getMapArchiveId(rx, ry);
            if (archive == -1) continue;
            if (!Cache.STORE.getIndexes()[5].fileExists(archive, 0)) continue;
            int id = (rx << 8) | ry;
            Region r;
            try { r = World.getRegion(id, true); } catch (Throwable t) { System.out.println("ERR region " + id + " " + t); continue; }
            regions++;
            Object map = f.get(r);
            if (map instanceof Map) {
                for (Object v : ((Map<?, ?>) map).values()) {
                    WorldObject o = (WorldObject) v;
                    if (wanted.contains(o.getId())) { found++; System.out.println("LOC " + o.getId() + "\t" + o.getX() + "\t" + o.getY() + "\t" + o.getPlane() + "\ttype=" + o.getType() + "\trot=" + o.getRotation() + "\tregion=" + id); }
                }
            }
            World.getRegions().remove(id);
        }
        System.out.println("DONE regions=" + regions + " found=" + found);
    }
}
