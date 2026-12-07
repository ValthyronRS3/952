import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.client.Native950World;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;
/** QUESTS10 necromancy: lists every map object in a box (x0,y0,x1,y1,plane) with name/options; free tiles optional. */
public final class NecroScan {
    public static void main(String[] a) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(a[0]));
        Native950World.getInstance().execute(() -> { for (int i = 1; i < a.length; i++) run(a[i]); return null; }).get(600, TimeUnit.SECONDS);
        System.exit(0);
    }
    static void run(String box) {
        String[] c = box.split(",");
        int x0 = Integer.parseInt(c[0]), y0 = Integer.parseInt(c[1]), x1 = Integer.parseInt(c[2]), y1 = Integer.parseInt(c[3]), p = Integer.parseInt(c[4]);
        boolean filter = c.length > 5;
        System.out.println("BOX " + box);
        for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) {
            WorldTile t = new WorldTile(x, y, p);
            for (int slot = 0; slot < 4; slot++) {
                WorldObject o = World.getRegion(t.getRegionId(), true).getObjectWithSlot(p, t.getXInRegion(), t.getYInRegion(), slot);
                if (o == null || o.getX() != x || o.getY() != y) continue;
                String n = o.getDefinitions().name;
                if (filter && !n.toLowerCase().matches(c[5])) continue;
                System.out.println(o.getId() + "\t" + n + "\t" + x + "," + y + "," + p + "\ttype=" + o.getType() + " rot=" + o.getRotation() + "\t" + Arrays.toString(o.getDefinitions().options) + " vb=" + o.getDefinitions().configFileId);
            }
        }
    }
}
