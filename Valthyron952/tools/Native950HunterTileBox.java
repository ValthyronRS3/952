import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;

import java.lang.reflect.Field;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Map;

/**
 * Fourth-pass Hunter audit: print every placed object (named or not) inside a tile box,
 * so the pitfall hotspots near the larupia/graahk/kyatt spawns can be identified even
 * when the cache gives their definition no display name.
 *
 * Run: s4_probe hunter tools/Native950HunterTileBox.java Native950HunterTileBox <minX> <minY> <maxX> <maxY>
 */
public class Native950HunterTileBox {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int minX = Integer.parseInt(args[1]), minY = Integer.parseInt(args[2]);
        int maxX = Integer.parseInt(args[3]), maxY = Integer.parseInt(args[4]);
        Field objects = Region.class.getDeclaredField("objects");
        objects.setAccessible(true);
        for (int rx = minX >> 6; rx <= maxX >> 6; rx++) {
            for (int ry = minY >> 6; ry <= maxY >> 6; ry++) {
                int regionId = (rx << 8) | ry;
                Region region;
                try { region = World.getRegion(regionId, true); }
                catch (Throwable broken) { continue; }
                Object map = objects.get(region);
                if (map instanceof Map) {
                    for (Object value : ((Map<?, ?>) map).values()) {
                        WorldObject object = (WorldObject) value;
                        if (object.getX() < minX || object.getX() > maxX
                                || object.getY() < minY || object.getY() > maxY) continue;
                        ObjectDefinitions definitions;
                        try { definitions = ObjectDefinitions.getObjectDefinitions(object.getId()); }
                        catch (RuntimeException unavailable) { continue; }
                        System.out.println("BOX\t" + object.getId() + "\t"
                                + (definitions == null ? "?" : definitions.name) + "\t"
                                + (definitions == null || definitions.options == null ? "?" : Arrays.toString(definitions.options))
                                + "\t" + object.getX() + "," + object.getY() + "," + object.getPlane()
                                + "\ttype=" + object.getType());
                    }
                }
                World.getRegions().remove(regionId);
            }
        }
        System.out.println("DONE");
    }
}
