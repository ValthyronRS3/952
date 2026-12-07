import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import java.nio.file.Paths;
import java.util.*;

/**
 * SKILLS15 runecrafting: flood-fills the Abyss floor from the centre (inner ring) and from an outer-ring spawn tile, then
 * for each outer-ring obstacle multiloc (7142..7153) prints its footprint and the nearest inner/outer floor tiles that touch
 * it. Uses World.isFloorFree with each tile's 1x1 movement (walls and solid locs block).
 */
public class RcAbyssRegions {
    static final int X0 = 3000, Y0 = 4795, W = 85, H = 75;
    public static void main(String[] args) throws Exception {
        System.setProperty("native950.spawns", "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int x = X0; x < X0 + W; x += 8) for (int y = Y0; y < Y0 + H; y += 8) World.getRegion(((x >> 6) << 8) | (y >> 6), true);
        boolean[][] inner = fill(3039, 4836), outer = fill(3016, 4832); boolean[][] middle = new boolean[W][H];
        for (int x = X0; x < X0 + W; x++) for (int y = Y0; y < Y0 + H; y++) if (!inner[x-X0][y-Y0] && !outer[x-X0][y-Y0] && World.isFloorFree(0, x, y, 1)) middle[x-X0][y-Y0] = true;
        int ni = 0, no = 0; for (int i = 0; i < W; i++) for (int j = 0; j < H; j++) { if (inner[i][j]) ni++; if (outer[i][j]) no++; }
        System.out.println("inner tiles=" + ni + " outer tiles=" + no + " overlap=" + overlap(inner, outer));
        for (int id = 7142; id <= 7153; id++) {
            WorldObject o = null;
            for (int x = 3010; x < 3070 && o == null; x++) for (int y = 4800; y < 4865 && o == null; y++) {
                WorldObject w = World.getObjectWithType(new com.rs.game.WorldTile(x, y, 0), 10);
                if (w != null && w.getId() == id) o = w;
            }
            if (o == null) { System.out.println("OBST " + id + " not found"); continue; }
            int sx = o.getRotation() % 2 == 0 ? 3 : 2, sy = o.getRotation() % 2 == 0 ? 2 : 3;
            R = 14; int[] in = nearest(inner, o.getX(), o.getY(), sx, sy); R = 3; int[] mid = nearest(middle, o.getX(), o.getY(), sx, sy), out = nearest(outer, o.getX(), o.getY(), sx, sy);
            System.out.println("OBST " + id + " at " + o.getX() + "," + o.getY() + " rot=" + o.getRotation() + " size=" + sx + "x" + sy
                + " inner=" + (in == null ? "none" : in[0] + "," + in[1] + "(d" + in[2] + ")") + " middle=" + (mid == null ? "none" : mid[0] + "," + mid[1] + "(d" + mid[2] + ")") + " outer=" + (out == null ? "none" : out[0] + "," + out[1]));
        }
        System.exit(0);
    }
    static int overlap(boolean[][] a, boolean[][] b) { int n = 0; for (int i = 0; i < W; i++) for (int j = 0; j < H; j++) if (a[i][j] && b[i][j]) n++; return n; }
    static boolean[][] fill(int sx, int sy) {
        boolean[][] seen = new boolean[W][H]; ArrayDeque<int[]> q = new ArrayDeque<>();
        if (!World.isFloorFree(0, sx, sy, 1)) { System.out.println("seed not free " + sx + "," + sy); return seen; }
        q.add(new int[]{sx, sy}); seen[sx - X0][sy - Y0] = true;
        int[][] dirs = {{1,0},{-1,0},{0,1},{0,-1}};
        while (!q.isEmpty()) {
            int[] c = q.poll();
            for (int[] d : dirs) {
                int nx = c[0] + d[0], ny = c[1] + d[1];
                if (nx < X0 || ny < Y0 || nx >= X0 + W || ny >= Y0 + H || seen[nx - X0][ny - Y0]) continue;
                if (!World.checkWalkStep(0, c[0], c[1], d[0], d[1], 1)) continue;
                seen[nx - X0][ny - Y0] = true; q.add(new int[]{nx, ny});
            }
        }
        return seen;
    }
    static int R = 3;
    static int[] nearest(boolean[][] region, int ox, int oy, int sx, int sy) {
        int[] best = null; int bd = 99;
        for (int x = ox - R; x < ox + sx + R; x++) for (int y = oy - R; y < oy + sy + R; y++) {
            if (x < X0 || y < Y0 || x >= X0 + W || y >= Y0 + H || !region[x - X0][y - Y0]) continue;
            int dx = x < ox ? ox - x : x >= ox + sx ? x - (ox + sx - 1) : 0, dy = y < oy ? oy - y : y >= oy + sy ? y - (oy + sy - 1) : 0;
            int d = Math.max(dx, dy);
            if (d < bd) { bd = d; best = new int[]{x, y, d}; }
        }
        return best;
    }
}
