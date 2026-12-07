import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.route.Flags;

import java.nio.file.Paths;

/**
 * Renders one region's plane-0 collision as ASCII so a blocked mass can be recognised for what it
 * is (sea, rock face, building) instead of guessed at:
 *   '.' walkable   '~' blocked ONLY by the map square's tile setting (Region.loadMapSettings bit 0x1
 *   -> RegionMap.addFloor, the 0x40000 bit)   '#' blocked by a decoded object   '*' the marked tile.
 *
 * args: cache, then any number of "x,y,plane" tiles; the region of each is rendered once with a
 * 3x3 block of regions loaded so region-edge neighbours are real and not -1.
 */
public final class RegionClipRenderProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int i = 1; i < args.length; i++) {
            String[] c = args[i].split(",");
            int mx = Integer.parseInt(c[0]), my = Integer.parseInt(c[1]), p = Integer.parseInt(c[2]);
            int sx = mx >> 6, sy = my >> 6;
            for (int ax = sx - 1; ax <= sx + 1; ax++)
                for (int ay = sy - 1; ay <= sy + 1; ay++) World.getRegion((ax << 8) + ay, true);
            System.out.println("=== region " + ((sx << 8) + sy) + " plane " + p + ", marked tile " + mx + "," + my
                    + " (rows are north at the top; column 0 is x=" + (sx << 6) + ")");
            for (int y = (sy << 6) + 63; y >= (sy << 6); y--) {
                StringBuilder line = new StringBuilder();
                for (int x = sx << 6; x < (sx << 6) + 64; x++) {
                    int mask = World.getMask(p, x, y);
                    char ch;
                    if (x == mx && y == my) ch = '*';
                    else if (mask == -1) ch = '?';
                    else if ((mask & (Flags.FLOOR_BLOCKSWALK | Flags.FLOORDECO_BLOCKSWALK | Flags.OBJ)) == 0) ch = '.';
                    else if ((mask & (Flags.OBJ | Flags.FLOOR_BLOCKSWALK)) != 0) ch = '#';
                    else ch = '~';
                    line.append(ch);
                }
                System.out.printf("%5d %s%n", y, line);
            }
        }
        System.exit(0);
    }
}
