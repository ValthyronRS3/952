import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import java.nio.file.Paths;

/** Read-only: ASCII floor-free map (. free, # blocked, letters = interactive objects) for boxes x0,y0,x1,y1,plane. */
public final class PlagueCityClipProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int a = 1; a < args.length; a++) {
            String[] b = args[a].split(",");
            int x0 = Integer.parseInt(b[0]), y0 = Integer.parseInt(b[1]), x1 = Integer.parseInt(b[2]), y1 = Integer.parseInt(b[3]), plane = Integer.parseInt(b[4]);
            for (int x = x0; x <= x1; x += 8) for (int y = y0; y <= y1; y += 8) World.getRegion(((x >> 6) << 8) | (y >> 6), true);
            World.getRegion(((x1 >> 6) << 8) | (y1 >> 6), true);
            System.out.println("BOX " + args[a]);
            for (int y = y1; y >= y0; y--) {
                StringBuilder row = new StringBuilder(String.format("%5d ", y));
                for (int x = x0; x <= x1; x++) {
                    boolean free = World.isFloorFree(plane, x, y, 1);
                    char c = free ? '.' : '#';
                    try {
                        WorldObject o = World.getObjectWithType(new com.rs.game.WorldTile(x, y, plane), 10);
                        if (o == null) o = World.getObjectWithType(new com.rs.game.WorldTile(x, y, plane), 22);
                        if (o != null && o.getDefinitions().options != null) for (String s : o.getDefinitions().options) if (s != null && !s.isEmpty()) { c = free ? 'o' : 'O'; break; }
                        for (int t = 0; t <= 3; t++) { WorldObject w = World.getObjectWithType(new com.rs.game.WorldTile(x, y, plane), t); if (w != null) { c = free ? (c == '.' ? '|' : c) : c; if (w.getDefinitions().options != null) for (String s : w.getDefinitions().options) if (s != null && !s.isEmpty()) { c = 'D'; break; } } }
                    } catch (Throwable ignored) { }
                    row.append(c);
                }
                System.out.println(row);
            }
            StringBuilder xs = new StringBuilder("      ");
            for (int x = x0; x <= x1; x++) xs.append(x % 10);
            System.out.println(xs + "   (x from " + x0 + ")");
        }
        System.exit(0);
    }
}
