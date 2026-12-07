import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;

import java.nio.file.Paths;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/**
 * Death Plateau: walkable components (floor present + checkWalkStep) on each plane of a box, labelled A, B, C...,
 * and for every optioned object the components touching its footprint (distance <= 2).
 * args: cache x0 y0 x1 y1
 */
public final class DpComponentsProbe {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        int x0 = Integer.parseInt(a[1]), y0 = Integer.parseInt(a[2]), x1 = Integer.parseInt(a[3]), y1 = Integer.parseInt(a[4]);
        int w = x1 - x0 + 1, h = y1 - y0 + 1;
        for (int x = x0; x <= x1 + 63; x += 64) for (int y = y0; y <= y1 + 63; y += 64) World.getRegion(new WorldTile(Math.min(x, x1), Math.min(y, y1), 0).getRegionId(), true);
        for (int plane = 0; plane < 3; plane++) {
            int[][] comp = new int[w][h];
            int next = 0;
            List<int[]> sizes = new ArrayList<>();
            for (int x = 0; x < w; x++) for (int y = 0; y < h; y++) {
                if (comp[x][y] != 0 || !walk(x0 + x, y0 + y, plane)) continue;
                next++;
                ArrayDeque<int[]> q = new ArrayDeque<>(); q.add(new int[]{x, y}); comp[x][y] = next; int n = 0;
                while (!q.isEmpty()) {
                    int[] c = q.poll(); n++;
                    int[][] d = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
                    for (int[] dd : d) {
                        int nx = c[0] + dd[0], ny = c[1] + dd[1];
                        if (nx < 0 || ny < 0 || nx >= w || ny >= h || comp[nx][ny] != 0) continue;
                        if (!walk(x0 + nx, y0 + ny, plane)) continue;
                        if (!World.checkWalkStep(plane, x0 + c[0], y0 + c[1], dd[0], dd[1], 1)) continue;
                        comp[nx][ny] = next; q.add(new int[]{nx, ny});
                    }
                }
                sizes.add(new int[]{next, n});
            }
            System.out.println("== plane " + plane + " components (id:size) " + sizes.stream().filter(s -> s[1] >= 3).map(s -> label(s[0]) + ":" + s[1]).reduce("", (p, q) -> p + " " + q));
            StringBuilder head = new StringBuilder("      "); for (int x = x0; x <= x1; x++) head.append(x % 10); System.out.println(head);
            for (int y = h - 1; y >= 0; y--) {
                StringBuilder row = new StringBuilder((y0 + y) + "  ");
                boolean any = false;
                for (int x = 0; x < w; x++) {
                    char c = comp[x][y] == 0 ? (DpTerrainProbe.floor(x0 + x, y0 + y, plane) ? '#' : ' ') : label(comp[x][y]);
                    if (comp[x][y] != 0) any = true;
                    WorldObject[] all = World.getRegion(new WorldTile(x0 + x, y0 + y, plane).getRegionId()).getAllObjects(plane, (x0 + x) & 63, (y0 + y) & 63);
                    if (all != null) for (WorldObject o : all) if (o != null && DpMapProbe.hasOptions(o.getDefinitions())) c = '*';
                    row.append(c);
                }
                if (any || row.indexOf("*") >= 0) System.out.println(row);
            }
            COMP[plane] = comp; X0 = x0; Y0 = y0; W = w; H = h;
        }
        for (int plane = 0; plane < 3; plane++) {
            for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) {
                WorldObject[] all = World.getRegion(new WorldTile(x, y, plane).getRegionId()).getAllObjects(plane, x & 63, y & 63);
                if (all == null) continue;
                for (WorldObject o : all) {
                    if (o == null || !DpMapProbe.hasOptions(o.getDefinitions())) continue;
                    int sx = o.getRotation() % 2 == 0 ? o.getDefinitions().sizeX : o.getDefinitions().sizeY;
                    int sy = o.getRotation() % 2 == 0 ? o.getDefinitions().sizeY : o.getDefinitions().sizeX;
                    StringBuilder near = new StringBuilder();
                    for (int p2 = 0; p2 < 3; p2++) {
                        java.util.Set<String> seen = new java.util.TreeSet<>();
                        for (int xx = o.getX() - 2; xx < o.getX() + sx + 2; xx++) for (int yy = o.getY() - 2; yy < o.getY() + sy + 2; yy++) {
                            if (walk(xx, yy, p2)) seen.add(xx + "," + yy);
                        }
                        near.append(" p").append(p2).append(seen.size() > 12 ? "[" + seen.size() + " tiles]" : seen.toString());
                    }
                    for (int p2 = 0; p2 < 3; p2++) {
                        if (COMP[p2] == null) continue;
                        java.util.Map<Integer, java.util.List<String>> by = new java.util.TreeMap<>();
                        for (int xx = o.getX() - 3; xx < o.getX() + sx + 3; xx++) for (int yy = o.getY() - 3; yy < o.getY() + sy + 3; yy++) {
                            int cx = xx - X0, cy = yy - Y0; if (cx < 0 || cy < 0 || cx >= W || cy >= H) continue;
                            int id = COMP[p2][cx][cy]; if (id == 0) continue;
                            by.computeIfAbsent(id, k -> new java.util.ArrayList<String>()).add(xx + "," + yy);
                        }
                        if (!by.isEmpty()) System.out.println("    near " + o.getId() + "@" + x + "," + y + "," + plane + " plane " + p2 + ": " + by);
                    }
                    System.out.println("  obj " + o.getId() + " '" + o.getDefinitions().name + "' " + o.getDefinitions().options[0] + " at " + x + "," + y + "," + plane + " rot " + o.getRotation() + " foot " + sx + "x" + sy + near);
                }
            }
        }
        System.exit(0);
    }
    static int[][][] COMP = new int[3][][]; static int X0, Y0, W, H;
    static char label(int i) { return i <= 26 ? (char) ('A' + i - 1) : i <= 52 ? (char) ('a' + i - 27) : '?'; }
    static boolean walk(int x, int y, int plane) { return DpTerrainProbe.floor(x, y, plane) && World.isFloorFree(plane, x, y, 1); }
}
