import com.rs.cache.Cache;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.player.client.Native950World;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Read-only: which tiles around the City of Um landmarks are free ground for an NPC to stand on? */
public final class NecromancyTileProbe {
    public static void main(String[] a) throws Exception {
        System.setProperty(Native950World.SPAWNS_PROPERTY, "false");
        System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY, "false");
        Cache.initFlatReadOnly(Paths.get(a[0]));
        Native950World.getInstance().execute(() -> { run(); return null; }).get(600, TimeUnit.SECONDS);
        System.exit(0);
    }
    static void run() {
        int[][] anchors = {{1148, 1807, 1}, {1096, 1798, 1}, {1150, 1804, 1}, {1135, 1707, 1},
                {1038, 1773, 1}, {1146, 1808, 1}, {1038, 1776, 1}, {1144, 1812, 1}};
        for (int[] anchor : anchors) {
            StringBuilder free = new StringBuilder();
            for (int dx = -4; dx <= 4; dx++)
                for (int dy = -4; dy <= 4; dy++) {
                    int x = anchor[0] + dx, y = anchor[1] + dy;
                    if (World.isFloorFree(anchor[2], x, y, 1)) free.append(x).append(",").append(y).append(" ");
                }
            System.out.println("ANCHOR " + anchor[0] + "," + anchor[1] + "," + anchor[2]
                    + " freeTiles=" + free.toString().trim());
        }
        for (int[] anchor : new int[][]{{1038, 1776, 1}, {1038, 1770, 1}, {1144, 1812, 1}, {1149, 1809, 1},
                {1150, 1804, 1}, {1033, 1762, 1}, {1037, 1786, 1}, {1135, 1707, 1}}) {
            List<String> found = new ArrayList<String>();
            for (int dx = -3; dx <= 3; dx++)
                for (int dy = -3; dy <= 3; dy++) {
                    WorldTile tile = new WorldTile(anchor[0] + dx, anchor[1] + dy, anchor[2]);
                    for (int slot = 0; slot < 4; slot++) {
                        WorldObject object = World.getRegion(tile.getRegionId(), true).getObjectWithSlot(
                                tile.getPlane(), tile.getXInRegion(), tile.getYInRegion(), slot);
                        if (object != null) found.add(object.getId() + " '" + object.getDefinitions().name
                                + "' at " + object.getX() + "," + object.getY());
                    }
                }
            System.out.println("SCENERY near " + anchor[0] + "," + anchor[1] + "," + anchor[2] + " = " + found);
        }
    }
}
