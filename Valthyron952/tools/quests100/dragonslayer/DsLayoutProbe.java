import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.FixedTileStrategy;

import java.nio.file.Paths;

/**
 * Dragon Slayer survey: a floor map of a box with scenery marks (. free, # blocked, D door, L ladder up, l ladder down,
 * C chest, T trapdoor, o other option), rows north to south, then reachability of each marked tile from a start tile.
 * Args: cache x0 y0 x1 y1 plane [startX startY]
 */
public final class DsLayoutProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int x0 = Integer.parseInt(args[1]), y0 = Integer.parseInt(args[2]), x1 = Integer.parseInt(args[3]), y1 = Integer.parseInt(args[4]), plane = Integer.parseInt(args[5]);
        for (int rx = x0 >> 6; rx <= x1 >> 6; rx++) for (int ry = y0 >> 6; ry <= y1 >> 6; ry++) World.getRegion((rx << 8) | ry, true);
        StringBuilder head = new StringBuilder("      "); for (int x = x0; x <= x1; x++) head.append(x % 10); System.out.println(head);
        for (int y = y1; y >= y0; y--) {
            StringBuilder row = new StringBuilder(y + "  ");
            for (int x = x0; x <= x1; x++) {
                char c = World.isFloorFree(plane, x, y, 1) ? '.' : '#';
                for (int slot = 0; slot <= 3; slot++) {
                    WorldObject o = World.getObjectWithSlot(new WorldTile(x, y, plane), slot);
                    if (o == null || o.getX() != x || o.getY() != y) continue;
                    ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(o.getId());
                    String op = d.options == null || d.options[0] == null ? "" : d.options[0].toLowerCase();
                    String n = d.name == null ? "" : d.name.toLowerCase();
                    if (n.contains("door")) c = 'D'; else if (n.equals("ladder")) c = op.contains("up") ? 'L' : 'l'; else if (n.contains("chest")) c = 'C'; else if (n.contains("trapdoor")) c = 'T';
                    else if (!op.isEmpty() && c != 'D' && c != 'L' && c != 'l') c = 'o';
                }
                row.append(c);
            }
            System.out.println(row);
        }
        if (args.length > 7) {
            int sx = Integer.parseInt(args[6]), sy = Integer.parseInt(args[7]);
            for (int y = y1; y >= y0; y--) for (int x = x0; x <= x1; x++) {
                for (int slot = 0; slot <= 3; slot++) {
                    WorldObject o = World.getObjectWithSlot(new WorldTile(x, y, plane), slot);
                    if (o == null || o.getX() != x || o.getY() != y) continue;
                    ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(o.getId());
                    if (d.options == null || d.options[0] == null) continue;
                    int steps = RouteFinder.findRoute(RouteFinder.WALK_ROUTEFINDER, sx, sy, plane, 1, new com.rs.game.route.strategy.ObjectStrategy(o), false);
                    boolean alt = RouteFinder.lastIsAlternative();
                    System.out.println(x + "," + y + " " + o.getId() + " '" + d.name + "' " + d.options[0] + " rot " + o.getRotation() + " route " + steps + (alt ? " (alternative)" : ""));
                }
            }
        }
        System.exit(0);
    }
}
