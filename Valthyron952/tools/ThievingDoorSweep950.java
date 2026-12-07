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

/** Fourth pass: locate the real map placements of every Pick-lock door at the wiki's door locations. */
public final class ThievingDoorSweep950 {

    private static final Set<Integer> DOORS = new TreeSet<>(Arrays.asList(
            2552, 2553, 2554, 2555, 2556, 2557, 2558, 2559, 4799, 4800, 34812, 40186, 65717, 5501, 9565, 15759));

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int[][] sites = {
                {3166, 3252, 12, 0}, // H.A.M. hideout / Lumbridge trapdoor area
                {3013, 3182, 14, 0}, // Port Sarim jail
                {2672, 3308, 10, 0}, // house south of the Ardougne north bank
                {2657, 3302, 14, 0}, // Ardougne market houses
                {3190, 3960, 10, 0}, // Magic axe hut
                {2785, 4388, 10, 0}, // Magic axe hut, Spirit Realm copy
                {2600, 3300, 24, 0}, // eastern Ardougne sewers / castle
                {3039, 3956, 12, 0}, // Pirates' Hideout
                {2578, 3306, 12, 1}, // Chaos Druid Tower
                {2574, 3308, 12, 0},
                {2601, 3282, 12, 0}, // Ardougne Castle
                {2601, 9762, 14, 0}, // Yanille Agility Dungeon
    };
        for (int[] site : sites) {
            System.out.println("== " + site[0] + "," + site[1] + " r=" + site[2]);
            Set<String> seen = new TreeSet<>();
            for (int plane = 0; plane < 4; plane++)
                for (int x = site[0] - site[2]; x <= site[0] + site[2]; x++)
                    for (int y = site[1] - site[2]; y <= site[1] + site[2]; y++) {
                        int regionId = ((x >> 6) << 8) + (y >> 6);
                        Region region;
                        try { region = World.getRegion(regionId, true); } catch (Throwable t) { continue; }
                        WorldObject[] objects;
                        try { objects = region.getAllObjects(plane, x & 63, y & 63); } catch (Throwable t) { continue; }
                        if (objects == null) continue;
                        for (WorldObject o : objects) {
                            if (o == null || !DOORS.contains(o.getId())) continue;
                            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(o.getId());
                            String opts = d == null || d.options == null ? "-" : Arrays.toString(d.options);
                            String line = o.getId() + "\t" + (d == null ? "?" : d.name) + "\t" + opts
                                    + "\t" + x + "," + y + "," + plane + "\ttype=" + o.getType() + "\trot=" + o.getRotation();
                            if (seen.add(line.toLowerCase(Locale.ROOT))) System.out.println("   " + line);
                        }
                    }
            World.getRegions().clear();
        }
        System.out.println("DONE");
    }
}
