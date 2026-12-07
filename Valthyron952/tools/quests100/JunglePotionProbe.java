import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import java.nio.file.Paths;
import java.util.*;

/** Jungle Potion (key 66) cache facts: items, NPCs, objects and where the quest objects stand on the map. */
public final class JunglePotionProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int id : new int[]{1525, 1526, 1527, 1528, 1529, 1530, 1531, 1532, 1533, 1534, 39920}) {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            System.out.println("item " + id + "\t" + d.getName() + "\topts=" + Arrays.toString(d.inventoryOptions) + "\tstack=" + d.isStackable()
                    + "\tp58=" + d.getCSOpcode(58) + " p4242=" + d.getCSOpcode(4242, -1) + " p124=" + d.getCSOpcode(124) + " p2640=" + d.getCSOpcode(2640, -1) + " p2645=" + d.getCSOpcode(2645, -1));
        }
        for (int id : new int[]{1526, 1528, 1530, 1532, 1534, 249}) {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            StringBuilder s = new StringBuilder("record " + id + "\t" + d.getName());
            for (int p : new int[]{2640, 2641, 2645, 2646, 2653, 2655, 2656, 2665, 2666, 2675, 2650, 2696, 2697, 2698, 2699, 2989})
                s.append(" p").append(p).append('=').append(d.getCSOpcode(p, -1));
            System.out.println(s);
        }
        for (int id : new int[]{740, 871, 8041, 113, 3449, 3450}) {
            NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
            System.out.println("npc " + id + "\t" + d.getName() + "\topts=" + Arrays.toString(d.menuOptions) + "\tlvl=" + d.combatLevel + "\ttransform=" + Arrays.toString(d.transformTo) + " varp=" + d.varId + " varbit=" + d.varbitId);
        }
        for (int id : new int[]{2575, 2576, 2577, 2578, 2579, 2580, 2581, 2582, 2584, 2585, 32106, 32107, 2583, 6840}) {
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
            System.out.println("object " + id + "\t" + d.name + "\topts=" + Arrays.toString(d.options) + "\tsize=" + d.sizeX + "x" + d.sizeY + "\ttransforms=" + Arrays.toString(d.transforms)
                    + " varp=" + d.configId + " varbit=" + d.configFileId + " anim=" + Arrays.toString(d.objectAnimation));
        }
        Set<Integer> wanted = new HashSet<>(Arrays.asList(2575, 2576, 2577, 2578, 2579, 2580, 2581, 2582, 2584, 2585, 32106, 32107, 2583, 6840));
        int[][] boxes = {{2740, 3000, 2900, 3140}, {2816, 9464, 2890, 9535}};
        for (int[] b : boxes) {
            Set<Integer> regions = new TreeSet<>();
            for (int x = b[0]; x <= b[2]; x += 8) for (int y = b[1]; y <= b[3]; y += 8) regions.add(new WorldTile(x, y, 0).getRegionId());
            for (int r : regions) {
                Region region = World.getRegion(r, true);
                List<WorldObject> all = region.getAllObjects();
                if (all == null) continue;
                List<String> rows = new ArrayList<>();
                for (WorldObject o : all) if (o != null && wanted.contains(o.getId())) rows.add(o.getId() + " @ " + o.getX() + "," + o.getY() + "," + o.getPlane() + " type " + o.getType() + " rot " + o.getRotation());
                Collections.sort(rows);
                for (String s : rows) System.out.println("map r" + r + "\t" + s);
            }
        }
        if (args.length > 1) {
            int x0 = Integer.parseInt(args[1]), y0 = Integer.parseInt(args[2]), x1 = Integer.parseInt(args[3]), y1 = Integer.parseInt(args[4]), plane = Integer.parseInt(args[5]);
            World.getRegion(new WorldTile(x0, y0, plane).getRegionId(), true); World.getRegion(new WorldTile(x1, y1, plane).getRegionId(), true);
            for (int y = y1; y >= y0; y--) {
                StringBuilder row = new StringBuilder(y + "  ");
                for (int x = x0; x <= x1; x++) row.append(World.isFloorFree(plane, x, y, 1) ? '.' : '#');
                System.out.println(row);
            }
        }
        System.exit(0);
    }
}
