import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import java.nio.file.Paths;
import java.util.Arrays;

/** The Knight's Sword: lists map objects in a box (optionally filtered by a name substring) with options and multiloc data. */
public final class KsObjectProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int a = 1; a < args.length; a++) {
        String[] c = args[a].split(",");
        int x0 = Integer.parseInt(c[0]), y0 = Integer.parseInt(c[1]), x1 = Integer.parseInt(c[2]), y1 = Integer.parseInt(c[3]);
        int plane = Integer.parseInt(c[4]);
        String filter = c.length > 5 ? c[5].toLowerCase() : null;
        System.out.println("== box " + args[a]);
        for (int x = x0; x <= x1; x += 8) for (int y = y0; y <= y1; y += 8) World.getRegion(new WorldTile(x, y, plane).getRegionId(), true);
        World.getRegion(new WorldTile(x1, y1, plane).getRegionId(), true);
        for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) {
            Region r = World.getRegion(new WorldTile(x, y, plane).getRegionId());
            for (int type = 0; type <= 22; type++) {
                WorldObject o = r.getObjectWithType(plane, x & 63, y & 63, type);
                if (o == null || o.getX() != x || o.getY() != y) continue;
                ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(o.getId());
                String name = d.name == null ? "null" : d.name;
                if (filter != null && !name.toLowerCase().contains(filter)) continue;
                if (filter == null && ("null".equals(name) || d.options == null || java.util.Arrays.stream(d.options).allMatch(java.util.Objects::isNull)) && d.transforms == null) continue;
                System.out.println(o.getId() + " '" + name + "' @" + x + "," + y + "," + plane + " type=" + o.getType() + " rot=" + o.getRotation()
                        + " size=" + d.sizeX + "x" + d.sizeY + " opts=" + Arrays.toString(d.options)
                        + (d.transforms != null ? " transforms=" + Arrays.toString(d.transforms) + " varp=" + d.configId + " varbit=" + d.configFileId : "")
                        + " anim=" + d.objectAnimation);
            }
        }
        }
        System.exit(0);
    }
}
