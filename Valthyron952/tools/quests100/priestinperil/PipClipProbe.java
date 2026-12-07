import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;
import java.nio.file.Paths;

/** Priest in Peril survey: clip type of objects and raw clip flags of tiles around a point. Args: cache x y plane ids... */
public final class PipClipProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int x = Integer.parseInt(args[1]), y = Integer.parseInt(args[2]), plane = Integer.parseInt(args[3]);
        World.getRegion(new WorldTile(x, y, plane).getRegionId(), true);
        for (int i = 4; i < args.length; i++) {
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(Integer.parseInt(args[i]));
            System.out.println(args[i] + " " + d.name + " clipType=" + d.clipType + " projectileClip=" + d.projectileClip + " size=" + d.sizeX + "x" + d.sizeY);
        }
        for (int dy = 2; dy >= -2; dy--) {
            StringBuilder row = new StringBuilder((y + dy) + ":");
            for (int dx = -2; dx <= 2; dx++) row.append(String.format(" %08x", World.getMask(plane, x + dx, y + dy)));
            System.out.println(row);
        }
        System.exit(0);
    }
}
