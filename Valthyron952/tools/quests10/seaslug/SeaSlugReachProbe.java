import com.rs.cache.Cache;
import com.rs.game.World;
import java.nio.file.Paths;
import java.util.ArrayDeque;

/** QUESTS10 sea-slug: cardinal BFS from a start tile inside a box; prints 'o' reachable, '#' blocked, '.' unreached. */
public final class SeaSlugReachProbe {
    static final int BLOCK = 0x200000 | 0x40000 | 0x100;
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int x0 = Integer.parseInt(args[1]), y0 = Integer.parseInt(args[2]), x1 = Integer.parseInt(args[3]), y1 = Integer.parseInt(args[4]), plane = Integer.parseInt(args[5]);
        int sx = Integer.parseInt(args[6]), sy = Integer.parseInt(args[7]);
        for (int rx = x0 >> 6; rx <= x1 >> 6; rx++) for (int ry = y0 >> 6; ry <= y1 >> 6; ry++) World.getRegion((rx << 8) | ry, true);
        int w = x1 - x0 + 1, h = y1 - y0 + 1; boolean[][] seen = new boolean[w][h];
        ArrayDeque<int[]> q = new ArrayDeque<>(); q.add(new int[]{sx, sy}); seen[sx - x0][sy - y0] = true;
        int[][] dirs = {{1, 0, 0x8, 0x80}, {-1, 0, 0x80, 0x8}, {0, 1, 0x2, 0x20}, {0, -1, 0x20, 0x2}};
        while (!q.isEmpty()) {
            int[] c = q.poll();
            for (int[] d : dirs) {
                int nx = c[0] + d[0], ny = c[1] + d[1];
                if (nx < x0 || ny < y0 || nx > x1 || ny > y1 || seen[nx - x0][ny - y0]) continue;
                int from = World.getMask(plane, c[0], c[1]), to = World.getMask(plane, nx, ny);
                if (to == -1 || (to & BLOCK) != 0 || (from & d[2]) != 0 || (to & d[3]) != 0) continue;
                seen[nx - x0][ny - y0] = true; q.add(new int[]{nx, ny});
            }
        }
        StringBuilder head = new StringBuilder("      "); for (int x = x0; x <= x1; x++) head.append(x % 10); System.out.println(head);
        for (int y = y1; y >= y0; y--) {
            StringBuilder row = new StringBuilder(y + "  ");
            for (int x = x0; x <= x1; x++) { int m = World.getMask(plane, x, y); row.append(x == sx && y == sy ? 'S' : seen[x - x0][y - y0] ? 'o' : (m != -1 && (m & BLOCK) != 0) ? '#' : '.'); }
            System.out.println(row);
        }
        System.exit(0);
    }
}
