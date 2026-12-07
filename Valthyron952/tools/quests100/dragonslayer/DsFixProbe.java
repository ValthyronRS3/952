import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.FixedTileStrategy;
import com.rs.game.route.strategy.ObjectStrategy;

import java.nio.file.Paths;
import java.util.Arrays;

/**
 * Dragon Slayer verification round 1 survey: the menus of the maze's outside ladder/trapdoor/basement ladders, walk
 * reachability maps from the tower corridor and from outside the zombie room's exit door, and where the router's
 * item-on-object walk (ObjectStrategy) ends for the doors items are used on. Args: cache
 */
public final class DsFixProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int[] r : new int[][]{{2880, 9560}, {2944, 9600}, {2880, 9600}, {2944, 9660}, {3040, 9830}}) World.getRegion(((r[0] >> 6) << 8) | (r[1] >> 6), true);
        for (int id : new int[]{1752, 25214, 25038, 1754, 32015, 2605, 1746, 1747})
            System.out.println(id + " " + ObjectDefinitions.getObjectDefinitions(id).name + " " + Arrays.toString(ObjectDefinitions.getObjectDefinitions(id).options)
                    + " size " + ObjectDefinitions.getObjectDefinitions(id).sizeX + "x" + ObjectDefinitions.getObjectDefinitions(id).sizeY);
        map(2886, 9570, 2926, 9600, 0, 2924, 9584);
        map(2918, 9636, 2942, 9662, 0, 2930, 9640);
        int[][] objs = {{25214, 2899, 9594, 0}, {1752, 2896, 9594, 0}, {25038, 2928, 9658, 0}, {1754, 2910, 9593, 0}, {1754, 2895, 9586, 0}, {2605, 2903, 9576, 0},
                {32015, 2924, 9650, 0}, {32015, 2939, 9657, 0}, {2603, 2935, 9657, 0}, {2596, 2897, 9589, 0}, {2595, 2912, 9584, 0}, {25115, 3050, 9839, 0}};
        int[][] starts = {{2924, 9584}, {2900, 9595}, {2913, 9592}, {2930, 9640}, {2928, 9657}, {2936, 9656}, {2900, 9586}, {2901, 9588}, {2914, 9586}, {3046, 9838}, {3046, 9840}, {3046, 9842}};
        for (int[] o : objs) {
            WorldObject w = find(o);
            if (w == null) { System.out.println("object " + o[0] + " at " + o[1] + "," + o[2] + " NOT FOUND"); continue; }
            StringBuilder sb = new StringBuilder("object " + o[0] + " at " + o[1] + "," + o[2] + " type " + w.getType() + " rot " + w.getRotation() + ":");
            for (int[] s : starts) {
                if (Math.abs(s[0] - o[1]) > 48 || Math.abs(s[1] - o[2]) > 48) continue;
                int steps = RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, s[0], s[1], o[3], 1, new ObjectStrategy(w), false);
                boolean alt = RouteFinder.lastIsAlternative();
                String end = steps > 0 ? RouteFinder.getLastPathBufferX()[0] + "," + RouteFinder.getLastPathBufferY()[0] : steps == 0 ? "here" : "-";
                sb.append(" from ").append(s[0]).append(',').append(s[1]).append(" steps ").append(steps).append(alt ? " ALT" : "").append(" end ").append(end).append(';');
            }
            System.out.println(sb);
        }
        for (int[] t : new int[][]{{2899, 9595}, {2900, 9594}, {2899, 9593}, {2899, 9594}})
            System.out.println("floor free " + t[0] + "," + t[1] + " = " + World.isFloorFree(0, t[0], t[1], 1));
        System.exit(0);
    }
    static WorldObject find(int[] o) {
        for (int slot = 0; slot <= 3; slot++) { WorldObject w = World.getObjectWithSlot(new WorldTile(o[1], o[2], o[3]), slot); if (w != null && w.getId() == o[0]) return w; }
        return null;
    }
    static void map(int x0, int y0, int x1, int y1, int plane, int sx, int sy) {
        System.out.println("reach from " + sx + "," + sy + "," + plane);
        StringBuilder head = new StringBuilder("      "); for (int x = x0; x <= x1; x++) head.append(x % 10); System.out.println(head);
        for (int y = y1; y >= y0; y--) {
            StringBuilder row = new StringBuilder(y + "  ");
            for (int x = x0; x <= x1; x++) {
                if (x == sx && y == sy) { row.append('S'); continue; }
                if (!World.isFloorFree(plane, x, y, 1)) { row.append('#'); continue; }
                int steps = RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, sx, sy, plane, 1, new FixedTileStrategy(x, y), false);
                row.append(steps > 0 && !RouteFinder.lastIsAlternative() ? 'R' : '.');
            }
            System.out.println(row);
        }
    }
}
