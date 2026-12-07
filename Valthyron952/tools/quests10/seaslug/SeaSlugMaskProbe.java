import com.rs.cache.Cache;
import com.rs.game.World;
import java.nio.file.Paths;

/** QUESTS10 sea-slug: raw clip masks (hex) of a small box, rows north to south. */
public final class SeaSlugMaskProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int x0 = Integer.parseInt(args[1]), y0 = Integer.parseInt(args[2]), x1 = Integer.parseInt(args[3]), y1 = Integer.parseInt(args[4]), plane = Integer.parseInt(args[5]);
        for (int rx = x0 >> 6; rx <= x1 >> 6; rx++) for (int ry = y0 >> 6; ry <= y1 >> 6; ry++) World.getRegion((rx << 8) | ry, true);
        StringBuilder head = new StringBuilder("      "); for (int x = x0; x <= x1; x++) head.append(String.format("%9d", x)); System.out.println(head);
        for (int y = y1; y >= y0; y--) {
            StringBuilder row = new StringBuilder(y + "  ");
            for (int x = x0; x <= x1; x++) row.append(String.format("%9x", World.getMask(plane, x, y)));
            System.out.println(row);
        }
        System.exit(0);
    }
}
