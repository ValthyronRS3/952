import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import java.nio.file.Paths;

/** QUESTS10 sea-slug: clip map of a box. '#' blocked floor/object, else hex of wall bits N=1 E=2 S=4 W=8 ('.' = 0); '~' = unwalkable (mask -1 / no region). */
public final class SeaSlugClipProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int x0 = Integer.parseInt(args[1]), y0 = Integer.parseInt(args[2]), x1 = Integer.parseInt(args[3]), y1 = Integer.parseInt(args[4]), plane = Integer.parseInt(args[5]);
        for (int rx = x0 >> 6; rx <= x1 >> 6; rx++) for (int ry = y0 >> 6; ry <= y1 >> 6; ry++) World.getRegion((rx << 8) | ry, true);
        StringBuilder head = new StringBuilder("      "); for (int x = x0; x <= x1; x++) head.append(x % 10); System.out.println(head);
        for (int y = y1; y >= y0; y--) {
            StringBuilder row = new StringBuilder(y + "  ");
            for (int x = x0; x <= x1; x++) {
                int m = World.getMask(plane, x, y);
                if (m == -1) { row.append('~'); continue; }
                if ((m & (0x200000 | 0x40000 | 0x100)) != 0) { row.append('#'); continue; }
                int w = ((m & 0x2) != 0 ? 1 : 0) | ((m & 0x8) != 0 ? 2 : 0) | ((m & 0x20) != 0 ? 4 : 0) | ((m & 0x80) != 0 ? 8 : 0);
                row.append(w == 0 ? '.' : Integer.toHexString(w).charAt(0));
            }
            System.out.println(row);
        }
        System.exit(0);
    }
}
