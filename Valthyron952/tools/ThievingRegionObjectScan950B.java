import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.utils.Utils;
import java.nio.file.Paths;
import java.util.*;

/** Second pass: definitions (options, transforms, varbit/varp) of the 120-update chests, Zanaris/Darkmeyer stalls, safes, wire machine, counters and pickable doors, then every map coordinate of those ids and of their transform parents. */
public final class ThievingRegionObjectScan950B {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Set<Integer> defs = new TreeSet<>();
        for (int id = 135680; id <= 135729; id++) defs.add(id);
        for (int id = 134680; id <= 134696; id++) defs.add(id);
        for (int id = 135636; id <= 135639; id++) defs.add(id);
        for (int id : new int[]{89309, 104736, 111233, 134525, 134587, 22728, 22729, 22730, 22731, 2792, 2793, 51654, 51655, 75886, 75887, 109000, 107477, 107479, 6162, 6165, 2567, 104421, 634, 34381, 2046, 2047, 66693, 66695, 66697, 66699, 66701, 61837, 61838, 7235, 52306, 52307,
                2552, 2553, 2554, 2555, 2556, 2557, 2558, 2559, 4799, 4800, 7246, 9565, 15755, 15759, 34812, 40186, 40904, 44229, 65717, 5501, 111230, 89604, 20667, 16475, 95663, 50294, 50295, 53958, 55746, 50288, 50289, 53956, 55744, 6848, 6850, 6883, 35079, 36714, 3266, 3268, 13054, 13071, 13078, 13085, 13092, 13093}) defs.add(id);
        Set<Integer> wanted = new TreeSet<>(defs);
        for (int id : defs) {
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
            System.out.println("DEF\t" + id + "\t" + d.name + "\t" + Arrays.toString(d.options) + "\t" + d.sizeX + "x" + d.sizeY + "\t" + (d.transforms != null ? "transform" + Arrays.toString(d.transforms) : "-") + "\tvarbit=" + d.configFileId + "\tvarp=" + d.configId + "\tloaded=" + d.loaded);
            if (d.transforms != null) for (int t : d.transforms) if (t > 0) wanted.add(t);
        }
        // Also find every object whose transform list contains a wanted id (parent discovery).
        int objs = Utils.getObjectDefinitionsSize();
        for (int id = 0; id < objs; id++) {
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
            if (d == null || !d.loaded || d.transforms == null || defs.contains(id)) continue;
            boolean hit = false; for (int t : d.transforms) if (t > 0 && defs.contains(t)) hit = true;
            if (!hit) continue;
            wanted.add(id);
            System.out.println("PARENT\t" + id + "\t" + d.name + "\t" + Arrays.toString(d.options) + "\ttransform" + Arrays.toString(d.transforms) + "\tvarbit=" + d.configFileId + "\tvarp=" + d.configId);
        }
        com.rs.cache.filestore.store.Index index = Cache.STORE.getIndexes()[5];
        int scanned = 0, hits = 0;
        for (int regionId = 0; regionId < 65536; regionId++) {
            int archiveId = Utils.getMapArchiveId(regionId >> 8, regionId & 0xff);
            if (archiveId < 0) continue;
            boolean exists; try { exists = index.fileExists(archiveId, 0); } catch (Throwable t) { exists = false; }
            if (!exists) continue;
            scanned++;
            Region region; try { region = World.getRegion(regionId, true); } catch (Throwable t) { continue; }
            for (int plane = 0; plane < 4; plane++) for (int x = 0; x < 64; x++) for (int y = 0; y < 64; y++) {
                WorldObject[] objects; try { objects = region.getAllObjects(plane, x, y); } catch (Throwable t) { continue; }
                if (objects == null) continue;
                for (WorldObject o : objects) if (o != null && wanted.contains(o.getId())) { hits++;
                    System.out.println("OBJ\t" + o.getId() + "\t" + ObjectDefinitions.getObjectDefinitions(o.getId()).name + "\t" + o.getX() + "\t" + o.getY() + "\t" + o.getPlane() + "\ttype=" + o.getType() + "\trot=" + o.getRotation() + "\tregion=" + regionId); }
            }
            if (scanned % 1000 == 0) System.err.println("scanned " + scanned + " regions, hits " + hits);
        }
        System.out.println("DONE scanned=" + scanned + " hits=" + hits);
    }
}
