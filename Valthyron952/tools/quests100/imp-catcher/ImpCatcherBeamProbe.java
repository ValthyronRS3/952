import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import java.nio.file.Paths;
import java.util.*;

/** Imp Catcher round-1 fix: the Wizards' Tower beam (79770-79776) - definitions, map placements on every plane, free tiles around it (read-only). */
public final class ImpCatcherBeamProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int id = 79765; id <= 79780; id++) {
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
            System.out.println("DEF\t" + id + "\t" + d.name + "\topts=" + Arrays.toString(d.options) + "\tvarbit=" + d.configFileId + "\tvarp=" + d.configId
                    + "\ttransforms=" + Arrays.toString(d.transforms) + "\tsize=" + d.sizeX + "x" + d.sizeY + "\tclip=" + d.clipType);
        }
        for (int vb : new int[]{16886}) { VarBitDefinitions b = VarBitDefinitions.getClientVarpBitDefinitions(vb); System.out.println("VARBIT\t" + vb + "\tvarp=" + b.baseVar + "\tbits=" + b.startBit + "-" + b.endBit); }
        for (int plane = 0; plane < 4; plane++) {
            Region r = World.getRegion(new WorldTile(3101, 3154, plane).getRegionId(), true);
            for (int x = 3094; x <= 3108; x++) for (int y = 3147; y <= 3161; y++) {
                WorldObject[] all = r.getAllObjects(plane, x & 63, y & 63);
                if (all != null) for (WorldObject o : all) if (o != null) {
                    ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(o.getId());
                    if (o.getId() >= 79765 && o.getId() <= 79780 || d.name != null && d.name.toLowerCase().contains("beam"))
                        System.out.println("OBJ\t" + o.getId() + "\t" + d.name + "\t" + o.getX() + "," + o.getY() + "," + o.getPlane() + "\ttype=" + o.getType() + "\trot=" + o.getRotation());
                }
            }
            StringBuilder free = new StringBuilder();
            for (int y = 3159; y >= 3149; y--) { free.append("  y").append(y).append(' '); for (int x = 3096; x <= 3106; x++) free.append(World.isFloorFree(plane, x, y, 1) ? '.' : '#'); free.append('\n'); }
            System.out.println("PLANE " + plane + " free map x3096..3106 (beam at 3101,3154):\n" + free);
        }
    }
}
