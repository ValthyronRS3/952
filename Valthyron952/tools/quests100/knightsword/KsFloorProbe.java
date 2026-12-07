import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import java.nio.file.Paths;

/** The Knight's Sword: floor grid of a box ('.' free, '#' blocked, letters = climb/door/cupboard objects) on one plane. */
public final class KsFloorProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int a = 1; a < args.length; a++) {
            String[] c = args[a].split(",");
            int x0 = Integer.parseInt(c[0]), y0 = Integer.parseInt(c[1]), x1 = Integer.parseInt(c[2]), y1 = Integer.parseInt(c[3]), plane = Integer.parseInt(c[4]);
            for (int x = x0 - 8; x <= x1 + 8; x += 8) for (int y = y0 - 8; y <= y1 + 8; y += 8) World.getRegion(new WorldTile(x, y, plane).getRegionId(), true);
            System.out.println("== plane " + plane + " x " + x0 + ".." + x1 + " (rows y descending)");
            StringBuilder head = new StringBuilder("      "); for (int x = x0; x <= x1; x++) head.append(x % 10); System.out.println(head);
            for (int y = y1; y >= y0; y--) {
                StringBuilder row = new StringBuilder(y + ": ");
                for (int x = x0; x <= x1; x++) {
                    char ch = World.isFloorFree(plane, x, y) ? '.' : '#';
                    Region r = World.getRegion(new WorldTile(x, y, plane).getRegionId());
                    for (int type = 0; type <= 22; type++) {
                        WorldObject o = r.getObjectWithType(plane, x & 63, y & 63, type);
                        if (o == null || o.getX() != x || o.getY() != y) continue;
                        String n = ObjectDefinitions.getObjectDefinitions(o.getId()).name; if (n == null) continue; n = n.toLowerCase();
                        if (n.contains("stair")) ch = 'S'; else if (n.contains("ladder")) ch = 'L'; else if (n.contains("door")) ch = 'D'; else if (n.contains("cupboard")) ch = 'C'; else if (n.contains("altar")) ch = 'A';
                    }
                    row.append(ch);
                }
                System.out.println(row);
            }
        }
        System.exit(0);
    }
}
