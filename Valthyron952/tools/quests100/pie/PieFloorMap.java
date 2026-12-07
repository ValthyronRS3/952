import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;

import java.nio.file.Paths;

/** Let Them Eat Pie survey: a walkability map ('.' free floor, '#' blocked, letters = objects with options) of a box on one plane. */
public final class PieFloorMap {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        int x0 = Integer.parseInt(a[1]), y0 = Integer.parseInt(a[2]), x1 = Integer.parseInt(a[3]), y1 = Integer.parseInt(a[4]), plane = Integer.parseInt(a[5]);
        World.getRegion(new WorldTile(x0, y0, plane).getRegionId(), true);
        World.getRegion(new WorldTile(x1, y1, plane).getRegionId(), true);
        for (int y = y1; y >= y0; y--) {
            StringBuilder row = new StringBuilder(String.format("%4d ", y));
            for (int x = x0; x <= x1; x++) {
                char c = World.isFloorFree(plane, x, y) ? '.' : '#';
                for (int slot = 0; slot <= 3; slot++) {
                    WorldObject o = World.getObjectWithSlot(new WorldTile(x, y, plane), slot);
                    if (o == null) continue;
                    ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(o.getId());
                    if (d.options != null && d.options[0] != null && !"null".equals(d.options[0]) && slot == 2 || o.getId() == 7104 || o.getId() == 7107) {
                        c = d.name == null || d.name.isEmpty() ? '?' : Character.toUpperCase(d.name.charAt(0));
                        System.out.println(x + "," + y + "," + plane + " " + o.getId() + " " + d.name + " " + java.util.Arrays.toString(d.options));
                    }
                }
                row.append(c);
            }
            System.out.println(row);
        }
        StringBuilder xs = new StringBuilder("     ");
        for (int x = x0; x <= x1; x++) xs.append(x % 10);
        System.out.println(xs);
        System.exit(0);
    }
}
