import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import java.nio.file.Paths;
import java.util.Arrays;

/** Shield of Arrav survey: every map object with options in a box (x0 y0 x1 y1 plane [filter]). */
public final class ArravObjectSurvey {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int a = 1; a + 4 < args.length + 1; a += 5) {
            if (a + 4 >= args.length) break;
            int x0 = Integer.parseInt(args[a]), y0 = Integer.parseInt(args[a + 1]), x1 = Integer.parseInt(args[a + 2]), y1 = Integer.parseInt(args[a + 3]), plane = Integer.parseInt(args[a + 4]);
            System.out.println("=== box " + x0 + "," + y0 + " - " + x1 + "," + y1 + " plane " + plane);
            for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) {
                WorldTile t = new WorldTile(x, y, plane);
                World.getRegion(t.getRegionId(), true);
                for (int slot = 0; slot <= 3; slot++) {
                    WorldObject o = World.getObjectWithSlot(t, slot);
                    if (o == null || o.getX() != x || o.getY() != y) continue;
                    ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(o.getId());
                    boolean any = false; if (d.options != null) for (String s : d.options) if (s != null && !s.isEmpty() && !"null".equals(s)) any = true;
                    boolean multi = d.transforms != null;
                    if (!any && !multi) continue;
                    StringBuilder sb = new StringBuilder();
                    sb.append(o.getId()).append(" '").append(d.name).append("' @").append(x).append(',').append(y).append(',').append(plane)
                      .append(" type=").append(o.getType()).append(" rot=").append(o.getRotation()).append(" slot=").append(slot)
                      .append(" size=").append(d.sizeX).append('x').append(d.sizeY)
                      .append(" ops=").append(Arrays.toString(d.options));
                    if (multi) {
                        sb.append(" varp=").append(d.configId).append(" varbit=").append(d.configFileId).append(" forms=").append(Arrays.toString(d.transforms));
                        for (int c : d.transforms) if (c >= 0) { ObjectDefinitions cd = ObjectDefinitions.getObjectDefinitions(c); sb.append("\n      child ").append(c).append(" '").append(cd.name).append("' ops=").append(Arrays.toString(cd.options)); }
                    }
                    System.out.println(sb);
                }
            }
        }
        System.exit(0);
    }
}
