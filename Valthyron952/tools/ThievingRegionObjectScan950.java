import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.utils.Utils;
import java.nio.file.Paths;
import java.util.*;

/** Read-only scan of every 950 map region for thieving scenery (stalls, chests, safes, pickable doors, wire machines): exact coordinates. */
public final class ThievingRegionObjectScan950 {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Set<Integer> wanted = new TreeSet<>();
        for (int id : new int[]{635, 4277, 4278, 4705, 4706, 4707, 4708, 4874, 4875, 4876, 4877, 4878, 6162, 6163, 6164, 6165, 6166, 7053, 14011, 17031, 34382, 34383, 34384, 34385, 34386, 34387, 51654, 61836, 61839, 66692, 66694, 66696, 66698, 66700, 75886, 75887, 104420, 107477, 107479, 109000, 134685, 134687, 134689, 134691, 134693, 134695, 135636, 135638, 2792, 2793, 73972,
                134680, 134681, 134682, 134683, 134684, 135716, 135717, 135718, 135719, 135720, 135721, 135722, 135723, 135724, 135725, 135726, 135727, 135728, 135729,
                7235, 52306, 52307, 64296, 104736, 111233, 134525, 134587, 89309, 22728, 22729,
                2552, 2553, 2554, 2555, 2556, 2557, 2558, 2559, 4799, 4800, 7246, 9565, 15755, 15759, 34812, 40186, 40904, 65717, 5501, 111230, 44229, 89604, 20667, 16475, 95663, 50294, 50295, 53958, 55746, 13054, 13071, 13078, 13085, 13092, 13093}) wanted.add(id);
        com.rs.cache.filestore.store.Index index = Cache.STORE.getIndexes()[5];
        int scanned = 0, failed = 0, hits = 0;
        for (int regionId = 0; regionId < 65536; regionId++) {
            int rx = regionId >> 8, ry = regionId & 0xff;
            int archiveId = Utils.getMapArchiveId(rx, ry);
            if (archiveId < 0) continue;
            boolean exists;
            try { exists = index.fileExists(archiveId, 0); } catch (Throwable t) { exists = false; }
            if (!exists) continue;
            scanned++;
            Region region;
            try { region = World.getRegion(regionId, true); } catch (Throwable t) { failed++; continue; }
            for (int plane = 0; plane < 4; plane++) for (int x = 0; x < 64; x++) for (int y = 0; y < 64; y++) {
                WorldObject[] objects;
                try { objects = region.getAllObjects(plane, x, y); } catch (Throwable t) { continue; }
                if (objects == null) continue;
                for (WorldObject o : objects) {
                    if (o == null || !wanted.contains(o.getId())) continue;
                    hits++;
                    ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(o.getId());
                    System.out.println("OBJ\t" + o.getId() + "\t" + d.name + "\t" + o.getX() + "\t" + o.getY() + "\t" + o.getPlane() + "\ttype=" + o.getType() + "\trot=" + o.getRotation() + "\tregion=" + regionId);
                }
            }
            if (scanned % 500 == 0) System.err.println("scanned " + scanned + " regions, hits " + hits);
        }
        System.out.println("DONE scanned=" + scanned + " failed=" + failed + " hits=" + hits);
    }
}
