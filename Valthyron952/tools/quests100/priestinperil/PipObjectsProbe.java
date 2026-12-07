import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import java.nio.file.Paths;
import java.util.Arrays;

/** Priest in Peril survey: every named, optioned map object in a box (all planes). Args: cache x0 y0 x1 y1 [all]. */
public final class PipObjectsProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int x0 = Integer.parseInt(args[1]), y0 = Integer.parseInt(args[2]), x1 = Integer.parseInt(args[3]), y1 = Integer.parseInt(args[4]);
        boolean all = args.length > 5;
        for (int rx = x0 >> 6; rx <= x1 >> 6; rx++) for (int ry = y0 >> 6; ry <= y1 >> 6; ry++) World.getRegion((rx << 8) | ry, true);
        for (int plane = 0; plane < 4; plane++)
            for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) {
                WorldObject[] objs = World.getRegion(new WorldTile(x, y, plane).getRegionId()).getAllObjects(plane, x & 63, y & 63);
                if (objs == null) continue;
                for (WorldObject o : objs) {
                    if (o == null) continue;
                    ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(o.getId());
                    boolean opts = d.options != null && Arrays.stream(d.options).anyMatch(s -> s != null && !s.equals("null") && !s.isEmpty());
                    if (!all && !opts && d.transforms == null) continue;
                    System.out.println(o.getId() + "\t" + d.name + "\t" + x + "," + y + "," + plane + "\ttype " + o.getType() + " rot " + o.getRotation()
                            + "\tsize " + d.sizeX + "x" + d.sizeY + "\topts " + Arrays.toString(d.options)
                            + (d.transforms != null ? "\tmulti varbit " + d.configFileId + " varp " + d.configId + " -> " + Arrays.toString(d.transforms) : "")
                            + (d.objectAnimation != null ? "\tanim " + Arrays.toString(d.objectAnimation) : ""));
                }
            }
        System.exit(0);
    }
}
