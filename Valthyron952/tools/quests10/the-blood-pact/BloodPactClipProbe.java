import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import java.nio.file.Paths;

/** Read-only clip map: . free, # floor blocked, + wall flags on a free tile; rows north to south. args: cache x0 y0 x1 y1 plane */
public final class BloodPactClipProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int x0 = Integer.parseInt(args[1]), y0 = Integer.parseInt(args[2]), x1 = Integer.parseInt(args[3]), y1 = Integer.parseInt(args[4]), plane = Integer.parseInt(args[5]);
        for (int rx = x0 >> 6; rx <= x1 >> 6; rx++) for (int ry = y0 >> 6; ry <= y1 >> 6; ry++) World.getRegion((rx << 8) | ry, true);
        StringBuilder head = new StringBuilder("      "); for (int x = x0; x <= x1; x++) head.append(x % 10); System.out.println(head);
        for (int y = y1; y >= y0; y--) {
            StringBuilder row = new StringBuilder(y + "  ");
            for (int x = x0; x <= x1; x++) {
                int m = World.getMask(plane, x, y);
                char c;
                if (!World.isFloorFree(plane, x, y, 1)) c = '#';
                else if ((m & 0xff) != 0) c = '+';
                else c = '.';
                if (m == -1) c = ' ';
                row.append(c);
            }
            System.out.println(row);
        }
        System.exit(0);
    }
}
