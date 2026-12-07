import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import java.nio.file.Paths;

/** Read-only (Waterfall Quest survey): raw clip masks of a box, hex per tile, rows north to south. args: cache x0 y0 x1 y1 plane */
public final class WfMaskProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int x0 = Integer.parseInt(args[1]), y0 = Integer.parseInt(args[2]), x1 = Integer.parseInt(args[3]), y1 = Integer.parseInt(args[4]), plane = Integer.parseInt(args[5]);
        for (int rx = x0 >> 6; rx <= x1 >> 6; rx++) for (int ry = y0 >> 6; ry <= y1 >> 6; ry++) World.getRegion((rx << 8) | ry, true);
        StringBuilder head = new StringBuilder("      "); for (int x = x0; x <= x1; x++) head.append(String.format("%9d", x)); System.out.println(head);
        for (int y = y1; y >= y0; y--) {
            StringBuilder row = new StringBuilder(y + "  ");
            for (int x = x0; x <= x1; x++) row.append(String.format(" %08x", World.getMask(plane, x, y)));
            System.out.println(row);
        }
        System.exit(0);
    }
}
