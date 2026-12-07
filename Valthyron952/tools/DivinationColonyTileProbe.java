import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import java.nio.file.Paths;

/**
 * Finds, for each Divination colony rift, a walkable tile that satisfies the engine's own
 * adjacency rule (Native950Mining.inReach): inside the one-tile ring around the object footprint
 * and outside the footprint itself. Used to pick the ";;nxt divination <tier>" standing tiles.
 */
public class DivinationColonyTileProbe {

    static final Object[][] COLONIES = {
        {"pale", 87306, 3120, 3215}, {"flickering", 2571, 3006, 3401}, {"bright", 2571, 3302, 3395},
        {"glowing", 2571, 2734, 3412}, {"sparkling", 2571, 2768, 3598}, {"gleaming", 2571, 2889, 3046},
        {"vibrant", 2571, 2421, 2863}, {"lustrous", 2571, 3467, 3538}, {"elder", 66522, 4273, 6318},
        {"brilliant", 2571, 3404, 3293}, {"radiant", 2571, 3804, 3551}, {"luminous", 2571, 3314, 2657},
        {"incandescent", 2571, 2281, 3047}
    };

    public static void main(String[] args) throws Exception {
        System.setProperty("valthyron952.npcSpawns", "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (Object[] colony : COLONIES) {
            String key = (String) colony[0];
            int id = (Integer) colony[1], ox = (Integer) colony[2], oy = (Integer) colony[3];
            WorldObject rift = new WorldObject(id, 10, 0, ox, oy, 0);
            World.getRegion(rift.getRegionId(), true);
            ObjectDefinitions d = rift.getDefinitions();
            int w = d.sizeX, h = d.sizeY;
            StringBuilder free = new StringBuilder();
            for (int x = ox - 1; x <= ox + w; x++) {
                for (int y = oy - 1; y <= oy + h; y++) {
                    if (x >= ox && x < ox + w && y >= oy && y < oy + h) continue;
                    if (!World.isFloorFree(0, x, y)) continue;
                    free.append(' ').append(x).append(',').append(y);
                }
            }
            WorldObject placed = World.getRegion(rift.getRegionId()).getObjectWithType(0, rift.getXInRegion(), rift.getYInRegion(), 10);
            System.out.println(key + " rift=" + id + " at " + ox + "," + oy + " size=" + w + "x" + h
                    + " placed=" + (placed == null ? "none" : placed.getId() + "@rot" + placed.getRotation())
                    + " freeRing:" + (free.length() == 0 ? " NONE" : free));
        }
    }
}
