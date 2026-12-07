import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import java.nio.file.Paths;
import java.util.*;

/** SKILLS15 runecrafting: Abyss outer-ring obstacle definitions (7142..7171) and their 950 map placements. */
public class RcAbyssProbe {
    public static void main(String[] args) throws Exception {
        System.setProperty("native950.spawns", "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int id = 7142; id <= 7171; id++) {
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
            System.out.println("OBJDEF " + id + " name=" + d.name + " size=" + d.sizeX + "x" + d.sizeY + " options=" + Arrays.toString(d.options)
                + " transforms=" + (d.transforms == null ? "null" : Arrays.toString(Arrays.copyOf(d.transforms, Math.min(14, d.transforms.length)))) + " varbit=" + d.configFileId + " varp=" + d.configId + " anim=" + Arrays.toString(d.objectAnimation));
        }
        for (String s : args.length > 1 ? args[1].split(",") : new String[0]) {
            int vb = Integer.parseInt(s.trim());
            VarBitDefinitions v = VarBitDefinitions.getClientVarpBitDefinitions(vb);
            System.out.println("VARBIT " + vb + " -> varp " + (v == null ? "?" : v.baseVar + " bits " + v.startBit + ".." + v.endBit + " domain " + v.varDomain));
        }
        Set<Integer> regions = new LinkedHashSet<>();
        for (int x = 2990; x <= 3090; x += 8) for (int y = 4790; y <= 4880; y += 8) regions.add(((x >> 6) << 8) | (y >> 6));
        for (int region : regions) {
            List<WorldObject> l; try { l = World.getRegion(region, true).getAllObjects(); } catch (Throwable t) { continue; }
            if (l == null) continue;
            for (WorldObject o : l) if (o.getId() >= 7130 && o.getId() <= 7200 || o.getId() == 132613)
                System.out.println("PLACED " + o.getId() + " " + o.getX() + "," + o.getY() + "," + o.getPlane() + " type=" + o.getType() + " rot=" + o.getRotation() + " " + o.getDefinitions().name);
        }
        System.exit(0);
    }
}
