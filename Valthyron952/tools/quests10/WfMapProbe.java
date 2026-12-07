import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.utils.Utils;
import java.nio.file.Paths;
import java.util.*;

/** Read-only: every map object in the given regions whose id or name matches (Waterfall Quest survey). args: cache regionIds... [--ids a,b] [--names x|y] */
public final class WfMapProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        List<Integer> regions = new ArrayList<>();
        Set<Integer> ids = new HashSet<>();
        String names = null;
        int[] box = null;
        for (int i = 1; i < args.length; i++) {
            if (args[i].equals("--ids")) { for (String s : args[++i].split(",")) ids.add(Integer.parseInt(s.trim())); }
            else if (args[i].equals("--names")) names = args[++i].toLowerCase();
            else if (args[i].equals("--box")) { String[] b = args[++i].split(","); box = new int[]{Integer.parseInt(b[0]), Integer.parseInt(b[1]), Integer.parseInt(b[2]), Integer.parseInt(b[3])}; }
            else regions.add(Integer.parseInt(args[i]));
        }
        for (int regionId : regions) {
            Region region = World.getRegion(regionId, true);
            for (int plane = 0; plane < 4; plane++) for (int x = 0; x < 64; x++) for (int y = 0; y < 64; y++) {
                WorldObject[] objects;
                try { objects = region.getAllObjects(plane, x, y); } catch (Throwable t) { continue; }
                if (objects == null) continue;
                for (WorldObject o : objects) {
                    if (o == null) continue;
                    ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(o.getId());
                    String n = d.name == null ? "" : d.name;
                    boolean hasOps = false; if (d.options != null) for (String s : d.options) if (s != null && !s.isEmpty() && !s.equals("null")) hasOps = true;
                    boolean hit = ("@ops".equals(names) && hasOps) || ids.contains(o.getId()) || (names != null && !n.isEmpty() && names.contains("|" + n.toLowerCase() + "|"));
                    if (box != null && o.getX() >= box[0] && o.getY() >= box[1] && o.getX() <= box[2] && o.getY() <= box[3]) hit = true;
                    if (!hit) continue;
                    StringBuilder ops = new StringBuilder();
                    if (d.options != null) for (String s : d.options) ops.append(s == null ? "-" : s).append('/');
                    System.out.println("OBJ\t" + o.getId() + "\t" + n + "\t" + o.getX() + "," + o.getY() + "," + o.getPlane() + "\ttype=" + o.getType() + "\trot=" + o.getRotation() + "\tsize=" + d.sizeX + "x" + d.sizeY + "\tops=" + ops + "\tvarbit=" + d.configFileId + " varp=" + d.configId + " transforms=" + Arrays.toString(d.transforms) + " region=" + regionId);
                }
            }
        }
    }
}
