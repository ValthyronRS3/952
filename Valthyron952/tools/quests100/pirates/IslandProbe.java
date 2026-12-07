import com.rs.cache.Cache;
import com.rs.game.World;

import java.nio.file.Paths;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Survey probe (Pirate's Treasure fix round 1): labels every walkable component of one plane in a box of the 950 map
 * (4-way walk steps, World.checkWalkStep), prints each component's size and bounding box, then an ASCII map of a window
 * with a stride: 'K' components holding a K= seed, 'C' components holding a C= seed, other components by letter
 * when at least minSize tiles, '+' smaller ones.
 * Args: cache x0 y0 x1 y1 plane stride minSize px0 py0 px1 py1 [K=x,y;x,y...] [C=x,y;...] [T=x,y;...] (tiles to classify).
 */
public final class IslandProbe {
    static List<int[]> tiles(String arg) {
        List<int[]> out = new ArrayList<>();
        for (String t : arg.substring(2).split(";")) { if (t.isEmpty()) continue; String[] xy = t.split(","); out.add(new int[]{Integer.parseInt(xy[0]), Integer.parseInt(xy[1])}); }
        return out;
    }
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int x0 = Integer.parseInt(args[1]), y0 = Integer.parseInt(args[2]), x1 = Integer.parseInt(args[3]), y1 = Integer.parseInt(args[4]), pl = Integer.parseInt(args[5]);
        int stride = Integer.parseInt(args[6]), min = Integer.parseInt(args[7]);
        int px0 = Integer.parseInt(args[8]), py0 = Integer.parseInt(args[9]), px1 = Integer.parseInt(args[10]), py1 = Integer.parseInt(args[11]);
        List<int[]> kSeeds = new ArrayList<>(), cSeeds = new ArrayList<>(), probes = new ArrayList<>();
        for (int i = 12; i < args.length; i++) {
            if (args[i].startsWith("K=")) kSeeds = tiles(args[i]); else if (args[i].startsWith("C=")) cSeeds = tiles(args[i]); else if (args[i].startsWith("T=")) probes = tiles(args[i]);
        }
        for (int rx = x0 >> 6; rx <= x1 >> 6; rx++) for (int ry = y0 >> 6; ry <= y1 >> 6; ry++) World.getRegion((rx << 8) | ry, true);
        int H = y1 - y0 + 1;
        int[] label = new int[(x1 - x0 + 1) * H];
        List<int[]> comps = new ArrayList<>();          // size, minx, maxx, miny, maxy, seedx, seedy
        int[][] d = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) {
            int i = (x - x0) * H + (y - y0);
            if (label[i] != 0 || !World.isFloorFree(pl, x, y, 1)) continue;
            int id = comps.size() + 1;
            int[] c = {0, x, x, y, y, x, y};
            ArrayDeque<int[]> q = new ArrayDeque<>();
            q.add(new int[]{x, y}); label[i] = id;
            while (!q.isEmpty()) {
                int[] t = q.poll(); c[0]++;
                c[1] = Math.min(c[1], t[0]); c[2] = Math.max(c[2], t[0]); c[3] = Math.min(c[3], t[1]); c[4] = Math.max(c[4], t[1]);
                for (int[] e : d) {
                    int nx = t[0] + e[0], ny = t[1] + e[1];
                    if (nx < x0 || nx > x1 || ny < y0 || ny > y1) continue;
                    int j = (nx - x0) * H + (ny - y0);
                    if (label[j] != 0 || !World.checkWalkStep(pl, t[0], t[1], e[0], e[1], 1)) continue;
                    label[j] = id; q.add(new int[]{nx, ny});
                }
            }
            comps.add(c);
        }
        Set<Integer> kar = new HashSet<>(), cra = new HashSet<>();
        for (int[] t : kSeeds) { int l = label[(t[0] - x0) * H + (t[1] - y0)]; if (l == 0) System.out.println("K seed blocked " + t[0] + "," + t[1]); else kar.add(l); }
        for (int[] t : cSeeds) { int l = label[(t[0] - x0) * H + (t[1] - y0)]; if (l == 0) System.out.println("C seed blocked " + t[0] + "," + t[1]); else cra.add(l); }
        char[] names = new char[comps.size() + 1];
        String letters = "abdefghijlmnopqrstuvwxyzABDEFGHIJLMNOPQRSTUVWXYZ0123456789";
        int next = 0;
        for (int k = 0; k < comps.size(); k++) {
            int[] c = comps.get(k);
            char n = kar.contains(k + 1) ? 'K' : cra.contains(k + 1) ? 'C' : c[0] < min ? '+' : letters.charAt(Math.min(next++, letters.length() - 1));
            names[k + 1] = n;
            if (n != '+') System.out.println("component " + n + ": " + c[0] + " tiles, x " + c[1] + "-" + c[2] + " y " + c[3] + "-" + c[4] + ", first tile " + c[5] + "," + c[6]);
        }
        for (int y = py1; y >= py0; y -= stride) {
            StringBuilder sb = new StringBuilder(String.format("%4d ", y));
            for (int x = px0; x <= px1; x += stride) {
                int l = label[(x - x0) * H + (y - y0)];
                sb.append(l == 0 ? ' ' : names[l]);
            }
            System.out.println(sb);
        }
        StringBuilder xs = new StringBuilder("     ");
        for (int x = px0; x <= px1; x += stride) xs.append(x % 10 < stride ? (char) ('0' + (x / 10) % 10) : ' ');
        System.out.println(xs + "  (tens digit of x at each multiple of 10)");
        for (int[] t : probes) {
            int l = label[(t[0] - x0) * H + (t[1] - y0)];
            System.out.println("tile " + t[0] + "," + t[1] + " -> " + (l == 0 ? "blocked" : String.valueOf(names[l])));
        }
        System.exit(0);
    }
}
