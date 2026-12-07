import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * Demon Slayer (quests100): dumps the named objects of the two crypt template squares (Silverlight Crypt 10333,
 * Zamorakian Crypt 10589) and of the church / temple surroundings, plus a walkability grid. Read-only.
 * Run: q_probe demon-slayer tools/quests100/DemonSlayerMapProbe.java DemonSlayerMapProbe [region x0 y0 x1 y1 plane]...
 */
public class DemonSlayerMapProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        String mode = args.length > 1 ? args[1] : "objects";
        if (mode.equals("objects")) {
            for (int i = 2; i + 5 < args.length + 1; i += 6) {
                int x0 = Integer.parseInt(args[i]), y0 = Integer.parseInt(args[i + 1]), x1 = Integer.parseInt(args[i + 2]), y1 = Integer.parseInt(args[i + 3]);
                int plane = Integer.parseInt(args[i + 4]); boolean all = args[i + 5].equals("all");
                dump(x0, y0, x1, y1, plane, all);
            }
        } else if (mode.equals("grid")) {
            int x0 = Integer.parseInt(args[2]), y0 = Integer.parseInt(args[3]), x1 = Integer.parseInt(args[4]), y1 = Integer.parseInt(args[5]), plane = Integer.parseInt(args[6]);
            grid(x0, y0, x1, y1, plane);
        } else if (mode.equals("def")) {
            for (int i = 2; i < args.length; i++) def(Integer.parseInt(args[i]));
        } else if (mode.equals("reach")) {
            int x0 = Integer.parseInt(args[2]), y0 = Integer.parseInt(args[3]), x1 = Integer.parseInt(args[4]), y1 = Integer.parseInt(args[5]), plane = Integer.parseInt(args[6]);
            int sx = Integer.parseInt(args[7]), sy = Integer.parseInt(args[8]);
            reach(x0, y0, x1, y1, plane, sx, sy);
        }
    }

    /** BFS with the engine's own walk-step check from (sx, sy): 'S' start, '.' reachable, 'x' terrain-blocked floor, 'o' object, ' ' other. */
    static void reach(int x0, int y0, int x1, int y1, int plane, int sx, int sy) {
        for (int rx = x0 >> 6; rx <= x1 >> 6; rx++) for (int ry = y0 >> 6; ry <= y1 >> 6; ry++) World.getRegion((rx << 8) | ry, true);
        int w = x1 - x0 + 1, h = y1 - y0 + 1;
        boolean[][] seen = new boolean[w][h];
        java.util.ArrayDeque<int[]> q = new java.util.ArrayDeque<>();
        seen[sx - x0][sy - y0] = true; q.add(new int[]{sx, sy});
        int[][] dirs = {{0, 1}, {0, -1}, {1, 0}, {-1, 0}};
        while (!q.isEmpty()) {
            int[] t = q.poll();
            for (int[] d : dirs) {
                int nx = t[0] + d[0], ny = t[1] + d[1];
                if (nx < x0 || nx > x1 || ny < y0 || ny > y1 || seen[nx - x0][ny - y0]) continue;
                if (!World.checkWalkStep(plane, t[0], t[1], d[0], d[1], 1)) continue;
                seen[nx - x0][ny - y0] = true; q.add(new int[]{nx, ny});
            }
        }
        System.out.println("=== reach from " + sx + "," + sy + " plane " + plane + " ('.' reachable, 'x' 0x200000 floor, 'o' 0x100 object, 'd' 0x40000 deco, ' ' unreachable)");
        StringBuilder head = new StringBuilder("      ");
        for (int x = x0; x <= x1; x++) head.append((x % 10));
        System.out.println(head);
        for (int y = y1; y >= y0; y--) {
            StringBuilder row = new StringBuilder(String.format("%5d ", y));
            for (int x = x0; x <= x1; x++) {
                int m = World.getMask(plane, x, y);
                char c = x == sx && y == sy ? 'S' : seen[x - x0][y - y0] ? '.' : (m & 0x200000) != 0 ? 'x' : (m & 0x100) != 0 ? 'o' : (m & 0x40000) != 0 ? 'd' : ' ';
                row.append(c);
            }
            System.out.println(row);
        }
    }

    static void def(int id) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
        System.out.println("DEF " + id + " '" + d.name + "' options=" + Arrays.toString(d.options) + " size=" + d.sizeX + "x" + d.sizeY
                + " varbit=" + d.configFileId + " varp=" + d.configId + " transforms=" + Arrays.toString(d.transforms) + " anim=" + Arrays.toString(d.objectAnimation)
                + " clip=" + d.clipType);
    }

    static void dump(int x0, int y0, int x1, int y1, int plane, boolean all) {
        List<WorldObject> found = new ArrayList<>();
        for (int rx = x0 >> 6; rx <= x1 >> 6; rx++) for (int ry = y0 >> 6; ry <= y1 >> 6; ry++) {
            Region r = World.getRegion((rx << 8) | ry, true);
            List<WorldObject> objs = r.getAllObjects();
            if (objs == null) { System.out.println("REGION " + ((rx << 8) | ry) + " has no objects"); continue; }
            for (WorldObject o : objs) {
                if (o.getX() < x0 || o.getX() > x1 || o.getY() < y0 || o.getY() > y1) continue;
                if (plane >= 0 && o.getPlane() != plane) continue;
                found.add(o);
            }
        }
        found.sort(Comparator.comparingInt(WorldObject::getPlane).thenComparingInt(WorldObject::getY).thenComparingInt(WorldObject::getX));
        System.out.println("=== objects " + x0 + "," + y0 + " .. " + x1 + "," + y1 + " plane " + plane + ": " + found.size());
        for (WorldObject o : found) {
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(o.getId());
            boolean named = d.name != null && !d.name.equals("null");
            boolean opts = false; if (d.options != null) for (String s : d.options) if (s != null) opts = true;
            if (!all && !(named && (opts || d.transforms != null)) && d.transforms == null) continue;
            System.out.println("OBJ " + o.getId() + "\t'" + d.name + "'\t" + o.getX() + "," + o.getY() + "," + o.getPlane() + "\ttype=" + o.getType() + " rot=" + o.getRotation()
                    + "\topts=" + Arrays.toString(d.options) + (d.transforms != null ? "\tvarbit=" + d.configFileId + " varp=" + d.configId + " transforms=" + Arrays.toString(d.transforms) : "")
                    + " size=" + d.sizeX + "x" + d.sizeY);
        }
    }

    static void grid(int x0, int y0, int x1, int y1, int plane) {
        for (int rx = x0 >> 6; rx <= x1 >> 6; rx++) for (int ry = y0 >> 6; ry <= y1 >> 6; ry++) World.getRegion((rx << 8) | ry, true);
        System.out.println("=== grid " + x0 + "," + y0 + " .. " + x1 + "," + y1 + " plane " + plane + " ('.' floor free, '#' blocked; rows north to south)");
        StringBuilder head = new StringBuilder("      ");
        for (int x = x0; x <= x1; x++) head.append((x % 10));
        System.out.println(head);
        for (int y = y1; y >= y0; y--) {
            StringBuilder row = new StringBuilder(String.format("%5d ", y));
            for (int x = x0; x <= x1; x++) row.append(World.isFloorFree(plane, x, y) ? '.' : '#');
            System.out.println(row);
        }
    }
}
