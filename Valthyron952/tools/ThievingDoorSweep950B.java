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
 * Fourth pass, second door sweep. The first sweep bound doors from guessed coordinates; this one
 * scans the exact {{Object map}} coordinates published on each door's own wiki page and reports ANY
 * object there whose definition carries a Pick-lock / Pick lock / Lockpick option, so the TSV can be
 * bound to the real 950 placements instead.
 */
public final class ThievingDoorSweep950B {

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int[][] sites = {
                {3165, 3252, 8},  // H.A.M. Hideout trapdoor (wiki 134447/134448 @3165,3252)
                {2610, 3316, 4},  // Door to the house south of Ardougne north bank (wiki 2556)
                {2672, 3304, 8},  // Doors to the houses in Ardougne Market (wiki 34812)
                {2565, 3356, 8},  // Chaos Druid Tower door (wiki 2554 @2565,3356)
                {2579, 3296, 16}, // Ardougne Castle doors (wiki 2555 @2579,3286 and @2579,3307, plane 1)
                {2655, 9715, 8},  // Eastern Ardougne sewer gate (wiki 2552/2553)
                {2601, 9482, 8},  // Yanille Agility Dungeon door (wiki 2559)
                {3015, 3184, 8},  // Port Sarim jail cell doors (wiki 40186)
        };
        for (int[] site : sites) {
            System.out.println("== " + site[0] + "," + site[1] + " r=" + site[2] + " (all planes)");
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
                            if (o == null) continue;
                            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(o.getId());
                            if (d == null || d.options == null) continue;
                            boolean pick = false;
                            for (String op : d.options) {
                                if (op == null) continue;
                                String n = op.toLowerCase(Locale.ROOT).replace('-', ' ');
                                if (n.equals("pick lock") || n.equals("lockpick")) pick = true;
                            }
                            if (!pick) continue;
                            String line = o.getId() + "\t" + d.name + "\t" + Arrays.toString(d.options)
                                    + "\t" + x + "," + y + "," + plane + "\ttype=" + o.getType() + "\trot=" + o.getRotation();
                            if (seen.add(line)) System.out.println("   " + line);
                        }
                    }
            World.getRegions().clear();
        }
        System.out.println("DONE");
    }
}
