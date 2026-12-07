import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.utils.Utils;
import java.nio.file.Paths;
import java.util.*;

/** Imp Catcher: read-only scan of the Misthalin map regions for the quest's locs (bead multilocs, checkpoints, Mizgog's desk). */
public final class ImpCatcherLocProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Set<Integer> wanted = new TreeSet<>();
        for (int id = 106606; id <= 106616; id++) wanted.add(id);
        for (int id : new int[]{61976, 16169, 16170, 73766, 73768, 73770, 73879}) wanted.add(id);
        Set<String> names = new HashSet<>(Arrays.asList(args).subList(1, args.length));
        int hits = 0;
        for (int rx = 44; rx <= 54; rx++) for (int ry = 47; ry <= 57; ry++) {
            int regionId = (rx << 8) | ry;
            Region region;
            try { region = World.getRegion(regionId, true); } catch (Throwable t) { continue; }
            for (int plane = 0; plane < 4; plane++) for (int x = 0; x < 64; x++) for (int y = 0; y < 64; y++) {
                WorldObject[] objects;
                try { objects = region.getAllObjects(plane, x, y); } catch (Throwable t) { continue; }
                if (objects == null) continue;
                for (WorldObject o : objects) {
                    if (o == null) continue;
                    ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(o.getId());
                    boolean nameHit = d != null && d.name != null && names.contains(d.name.toLowerCase());
                    if (!wanted.contains(o.getId()) && !nameHit) continue;
                    hits++;
                    System.out.println("OBJ\t" + o.getId() + "\t" + d.name + "\t" + o.getX() + "\t" + o.getY() + "\t" + o.getPlane() + "\ttype=" + o.getType() + "\trot=" + o.getRotation() + "\tregion=" + regionId
                        + "\tvarbit=" + d.configFileId + "\tvarp=" + d.configId + "\ttransforms=" + Arrays.toString(d.transforms) + "\topts=" + Arrays.toString(d.options));
                }
            }
        }
        System.out.println("DONE hits=" + hits);
    }
}
