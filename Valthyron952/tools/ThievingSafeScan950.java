import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/**
 * Fourth pass: whole-world sweep for the Safecracking safes ({@code Safe [Crack open]} /
 * {@code Safe [Crack]} / {@code Wall safe [Crack]}), so every placement can be bound by coordinate
 * to the wiki's per-region Safecracking tier. Regions are dropped as soon as they are scanned, which
 * is what the earlier region scan was missing when it ran out of memory.
 */
public final class ThievingSafeScan950 {

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Set<Integer> wanted = new TreeSet<>();
        for (int id = 0; id < 200000; id++) {
            ObjectDefinitions d;
            try { d = ObjectDefinitions.getObjectDefinitions(id); } catch (Throwable t) { continue; }
            if (d == null || !d.loaded || d.name == null || d.options == null) continue;
            String name = d.name.toLowerCase(Locale.ROOT);
            if (!name.equals("safe") && !name.equals("wall safe")) continue;
            for (String op : d.options) {
                if (op == null) continue;
                String n = op.toLowerCase(Locale.ROOT);
                if (n.startsWith("crack")) { wanted.add(id); break; }
            }
        }
        System.out.println("safe object ids = " + wanted);
        int found = 0;
        for (int regionId = 0; regionId <= 65535; regionId++) {
            Region region;
            try { region = World.getRegion(regionId, true); } catch (Throwable t) { continue; }
            try {
                for (int plane = 0; plane < 4; plane++)
                    for (int x = 0; x < 64; x++)
                        for (int y = 0; y < 64; y++) {
                            WorldObject[] objects;
                            try { objects = region.getAllObjects(plane, x, y); } catch (Throwable t) { continue; }
                            if (objects == null) continue;
                            for (WorldObject o : objects) {
                                if (o == null || !wanted.contains(o.getId())) continue;
                                int wx = ((regionId >> 8) << 6) + x, wy = ((regionId & 255) << 6) + y;
                                ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(o.getId());
                                System.out.println(o.getId() + "\t" + (d == null ? "?" : d.name) + "\t"
                                        + (d == null || d.options == null ? "-" : Arrays.toString(d.options))
                                        + "\t" + wx + "," + wy + "," + plane
                                        + "\ttype=" + o.getType() + "\trot=" + o.getRotation() + "\tregion=" + regionId);
                                found++;
                            }
                        }
            } finally {
                World.getRegions().remove(regionId);
            }
        }
        System.out.println("DONE placements=" + found);
    }
}
