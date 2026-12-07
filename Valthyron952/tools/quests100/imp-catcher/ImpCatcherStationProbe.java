import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import java.nio.file.Paths;
import java.util.*;

/** Imp Catcher: every object with a Cook option or a Fill option in Lumbridge / Draynor / the Wizards' Tower regions (read-only). */
public final class ImpCatcherStationProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int[][] boxes = {{48, 49, 51, 52}}; // rx0, ry0, rx1, ry1
        for (int[] b : boxes) for (int rx = b[0]; rx <= b[2]; rx++) for (int ry = b[1]; ry <= b[3]; ry++) {
            int regionId = (rx << 8) | ry;
            Region region;
            try { region = World.getRegion(regionId, true); } catch (Throwable t) { continue; }
            for (int plane = 0; plane < 4; plane++) for (int x = 0; x < 64; x++) for (int y = 0; y < 64; y++) {
                WorldObject[] objects;
                try { objects = region.getAllObjects(plane, x, y); } catch (Throwable t) { continue; }
                if (objects == null) continue;
                for (WorldObject o : objects) {
                    if (o == null) continue;
                    ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(o.getId());
                    if (d == null || d.options == null) continue;
                    boolean hit = false;
                    for (String op : d.options) if (op != null && (op.toLowerCase().startsWith("cook") || op.equalsIgnoreCase("fill"))) hit = true;
                    if (!hit) continue;
                    System.out.println("OBJ\t" + o.getId() + "\t" + d.name + "\t" + o.getX() + "\t" + o.getY() + "\t" + o.getPlane() + "\ttype=" + o.getType() + "\topts=" + Arrays.toString(d.options) + "\ttransforms=" + Arrays.toString(d.transforms));
                }
            }
        }
    }
}
