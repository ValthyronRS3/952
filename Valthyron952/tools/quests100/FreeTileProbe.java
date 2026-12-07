import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldTile;
import java.nio.file.Paths;

/** Prints a floor-free map (. free, # blocked) of a box; rows from north to south. */
public final class FreeTileProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int x0 = Integer.parseInt(args[1]), y0 = Integer.parseInt(args[2]), x1 = Integer.parseInt(args[3]), y1 = Integer.parseInt(args[4]), plane = args.length > 5 ? Integer.parseInt(args[5]) : 0;
        World.getRegion(new WorldTile(x0, y0, plane).getRegionId(), true); World.getRegion(new WorldTile(x1, y1, plane).getRegionId(), true);
        StringBuilder head = new StringBuilder("      "); for (int x = x0; x <= x1; x++) head.append(x % 10); System.out.println(head);
        for (int y = y1; y >= y0; y--) {
            StringBuilder row = new StringBuilder(y + "  ");
            for (int x = x0; x <= x1; x++) row.append(World.isFloorFree(plane, x, y, 1) ? '.' : '#');
            System.out.println(row);
        }
        System.exit(0);
    }
}
