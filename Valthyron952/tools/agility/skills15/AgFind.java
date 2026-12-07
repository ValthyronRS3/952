import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import java.nio.file.Paths;
import java.util.*;
import java.util.regex.Pattern;

/**
 * SKILLS15 agility map search. Args: cache then repeated "x1,y1,x2,y2,plane|plane=-1 for all,regex[,ids]" queries.
 * Prints every object whose name or options match the regex (or whose id is listed) inside the box.
 */
public class AgFind {
    public static void main(String[] args) throws Exception {
        System.setProperty("native950.spawns", "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int a = 1; a < args.length; a++) {
            String[] q = args[a].split(",", 6);
            int x1 = Integer.parseInt(q[0]), y1 = Integer.parseInt(q[1]), x2 = Integer.parseInt(q[2]), y2 = Integer.parseInt(q[3]), plane = Integer.parseInt(q[4]);
            String rest = q[5];
            Set<Integer> ids = new HashSet<>();
            Pattern re = null;
            if (rest.startsWith("ids:")) for (String s : rest.substring(4).split(";")) ids.add(Integer.parseInt(s));
            else re = Pattern.compile(rest, Pattern.CASE_INSENSITIVE);
            System.out.println("== " + args[a]);
            Set<Integer> regions = new LinkedHashSet<>();
            for (int x = x1; x <= x2 + 63; x += 64) for (int y = y1; y <= y2 + 63; y += 64) regions.add(((Math.min(x, x2) >> 6) << 8) | (Math.min(y, y2) >> 6));
            List<String> out = new ArrayList<>();
            for (int region : regions) {
                Collection<WorldObject> objs;
                try { objs = World.getRegion(region, true).getObjects().values(); } catch (Throwable t) { continue; }
                for (WorldObject o : objs) {
                    if (o.getX() < x1 || o.getX() > x2 || o.getY() < y1 || o.getY() > y2 || plane >= 0 && o.getPlane() != plane) continue;
                    ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(o.getId());
                    String text = d.name + " " + Arrays.toString(d.options);
                    boolean hit = ids.isEmpty() ? re.matcher(text).find() : ids.contains(o.getId());
                    if (!hit) continue;
                    out.add(o.getId() + "\t" + d.name + "\t" + Arrays.toString(d.options) + "\t@" + o.getX() + "," + o.getY() + "," + o.getPlane()
                            + "\ttype=" + o.getType() + " rot=" + o.getRotation() + " size=" + d.sizeX + "x" + d.sizeY
                            + (d.configFileId != -1 || d.configId != -1 ? " varbit=" + d.configFileId + " varp=" + d.configId + " transforms=" + Arrays.toString(d.transforms) : "")
                            + (d.objectAnimation != null ? " anim=" + Arrays.toString(d.objectAnimation) : ""));
                }
            }
            Collections.sort(out);
            for (String s : out) System.out.println(s);
        }
    }
}
