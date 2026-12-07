import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import java.nio.file.Paths;

/** The Knight's Sword: wall flags of a box (N/E/S/W per tile, '#' object/floor block) on one plane, to read routes by eye. */
public final class KsWallProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int a = 1; a < args.length; a++) {
            String[] c = args[a].split(",");
            int x0 = Integer.parseInt(c[0]), y0 = Integer.parseInt(c[1]), x1 = Integer.parseInt(c[2]), y1 = Integer.parseInt(c[3]), plane = Integer.parseInt(c[4]);
            for (int x = x0 - 8; x <= x1 + 8; x += 8) for (int y = y0 - 8; y <= y1 + 8; y += 8) World.getRegion(new WorldTile(x, y, plane).getRegionId(), true);
            System.out.println("== plane " + plane + " each tile: [blocked?][N][E][S][W] walls");
            for (int y = y1; y >= y0; y--) {
                StringBuilder row = new StringBuilder(y + ": ");
                for (int x = x0; x <= x1; x++) {
                    int m = World.getMask(plane, x, y);
                    row.append(x % 100).append(':').append((m & 0x200100) != 0 || (m & 0x40000) != 0 ? '#' : '.')
                       .append((m & 0x2) != 0 ? 'N' : '-').append((m & 0x8) != 0 ? 'E' : '-').append((m & 0x20) != 0 ? 'S' : '-').append((m & 0x80) != 0 ? 'W' : '-').append(' ');
                }
                System.out.println(row);
            }
        }
        System.exit(0);
    }
}
