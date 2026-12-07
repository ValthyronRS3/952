import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import java.nio.file.Paths;
import java.util.*;

/** All-plane sweep for the few Thieving sites the fixed-plane probe missed. Prints only transform-parent scenery. */
public final class ThievingSiteSweep950 {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int[][] sites = {{2860, 10210}, {2890, 10210}, {2860, 10180}, {2830, 10210}, {2890, 10180}};
        int radius = 24;
        for (int[] site : sites) {
            System.out.println("== " + site[0] + "," + site[1] + " (all planes, r=" + radius + ")");
            Set<String> seen = new TreeSet<>();
            for (int plane = 0; plane < 4; plane++)
                for (int x = site[0] - radius; x <= site[0] + radius; x++)
                    for (int y = site[1] - radius; y <= site[1] + radius; y++) {
                        int regionId = ((x >> 6) << 8) + (y >> 6);
                        Region region;
                        try { region = World.getRegion(regionId, true); } catch (Throwable t) { continue; }
                        WorldObject[] objects;
                        try { objects = region.getAllObjects(plane, x & 63, y & 63); } catch (Throwable t) { continue; }
                        if (objects == null) continue;
                        for (WorldObject o : objects) {
                            if (o == null) continue;
                            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(o.getId());
                            if (d == null || d.transforms == null || d.configFileId < 0) continue;
                            boolean chest = false;
                            for (int t : d.transforms) {
                                if (t <= 0) continue;
                                ObjectDefinitions td = ObjectDefinitions.getObjectDefinitions(t);
                                if (td != null && td.name != null && (td.name.toLowerCase(Locale.ROOT).contains("chest")
                                        || td.name.toLowerCase(Locale.ROOT).contains("safe"))) chest = true;
                            }
                            if (!chest) continue;
                            String line = o.getId() + "\t" + x + "," + y + "," + plane + "\tvarbit=" + d.configFileId
                                    + "\ttransform=" + Arrays.toString(d.transforms);
                            if (seen.add(line)) System.out.println("   " + line);
                        }
                    }
            World.getRegions().clear();
        }
        System.out.println("DONE");
    }
}
