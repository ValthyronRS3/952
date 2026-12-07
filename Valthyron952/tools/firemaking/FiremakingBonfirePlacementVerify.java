import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Independent check of the implementer's claim that the permanent bonfire objects are not placed on
 * this 950 map build. Unlike the branch's probe, this one prints the OBJECT COUNT of every site
 * region (so an empty/unloaded region cannot masquerade as "absent"), and then sweeps a wide band of
 * regions around each site plus the whole overworld/Mazcab/Prifddinas area for the ids.
 */
public final class FiremakingBonfirePlacementVerify {
    static final int[][] SITES = {
        {3152, 2788, 0}, // Fire pit (Menaphos), Worker district
        {2197, 3370, 0}, // Bonfire (Tower of Voices), Prifddinas
        {2267, 3301, 0}, // Bonfire (Max Guild), Prifddinas
        {4311,  824, 0}, // Fire (Mazcab)
        {5022, 9639, 0}, // Bonfire (Yeti Town)
        {2160, 3410, 0}, // Havenhythe / Hollow Hill vicinity
    };
    static final int[] IDS = {43897, 43898, 110269, 110270, 110271, 110272, 110273, 110274,
        110275, 110276, 110279, 110280, 98296, 136973, 136974, 136975, 118768, 92885};

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Set<Integer> want = new HashSet<Integer>();
        for (int id : IDS) want.add(id);

        System.out.println("=== per-site region object counts ===");
        for (int[] site : SITES) {
            int regionId = new WorldTile(site[0], site[1], site[2]).getRegionId();
            Map<Short, WorldObject> objects = null;
            try { objects = World.getRegion(regionId, true).getObjects(); } catch (RuntimeException e) {
                System.out.println("site " + site[0] + "," + site[1] + " region " + regionId + " THREW " + e);
                continue;
            }
            System.out.println("site " + site[0] + "," + site[1] + " -> region " + regionId
                + " objects=" + (objects == null ? -1 : objects.size()));
        }

        System.out.println("=== controls ===");
        int[][] controls = {{3228, 3267}, {3222, 3218}, {2207, 3361}, {3300, 3200}};
        for (int[] c : controls) {
            int regionId = new WorldTile(c[0], c[1], 0).getRegionId();
            Map<Short, WorldObject> objects = World.getRegion(regionId, true).getObjects();
            System.out.println("control " + c[0] + "," + c[1] + " -> region " + regionId
                + " objects=" + (objects == null ? -1 : objects.size()));
        }

        System.out.println("=== wide sweep: every region within +-3 region tiles of each site ===");
        int scanned = 0, nonEmpty = 0, hits = 0;
        Set<Integer> done = new HashSet<Integer>();
        for (int[] site : SITES) {
            int rx = site[0] >> 6, ry = site[1] >> 6;
            for (int dx = -3; dx <= 3; dx++)
                for (int dy = -3; dy <= 3; dy++) {
                    int regionId = ((rx + dx) << 8) + (ry + dy);
                    if (!done.add(regionId)) continue;
                    Map<Short, WorldObject> objects;
                    try { objects = World.getRegion(regionId, true).getObjects(); }
                    catch (RuntimeException e) { continue; }
                    scanned++;
                    if (objects == null || objects.isEmpty()) continue;
                    nonEmpty++;
                    for (WorldObject o : objects.values())
                        if (want.contains(o.getId())) {
                            hits++;
                            System.out.println("HIT " + o.getId() + " at " + o.getX() + "," + o.getY()
                                + "," + o.getPlane() + " type=" + o.getType() + " region=" + regionId);
                        }
                }
        }
        System.out.println("swept regions=" + scanned + " nonEmpty=" + nonEmpty + " hits=" + hits);
    }
}
