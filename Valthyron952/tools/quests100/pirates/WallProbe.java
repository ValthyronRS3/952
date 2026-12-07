import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import java.nio.file.Paths;

/** Wall map: for each tile, W/N/E/S walls (type 0-3 and 9) as letters. */
public final class WallProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int x0 = Integer.parseInt(args[1]), y0 = Integer.parseInt(args[2]), x1 = Integer.parseInt(args[3]), y1 = Integer.parseInt(args[4]), pl = Integer.parseInt(args[5]);
        World.getRegion(new WorldTile(x0, y0, pl).getRegionId(), true); World.getRegion(new WorldTile(x1, y1, pl).getRegionId(), true);
        for (int y = y1; y >= y0; y--) for (int x = x0; x <= x1; x++) {
            WorldObject[] all = World.getRegion(new WorldTile(x, y, pl).getRegionId(), true).getAllObjects(pl, x & 63, y & 63);
            if (all == null) continue;
            for (WorldObject o : all) { if (o == null || o.getType() > 3 && o.getType() != 9) continue; ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(o.getId());
                System.out.println(x + "," + y + " type=" + o.getType() + " rot=" + o.getRotation() + " " + o.getId() + " " + d.name + " clip=" + d.clipType); }
        }
        System.exit(0);
    }
}
