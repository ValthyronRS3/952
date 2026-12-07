import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;

import java.nio.file.Paths;
import java.util.Arrays;

/**
 * Dragon Slayer survey probe: map objects with a menu in a box (id, name, type, rotation, options, multiloc) and the NPC
 * definitions the quest uses. Args: cache npc|box ...  box: x0 y0 x1 y1 plane [nameFilter]
 */
public final class DsMapProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        if ("npc".equals(args[1])) {
            for (int i = 2; i < args.length; i++) {
                int id = Integer.parseInt(args[i]);
                NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
                System.out.println("npc " + id + " '" + d.name + "' lvl " + d.combatLevel + " size " + d.size + " ops " + Arrays.toString(d.menuOptions)
                        + (d.transformTo != null ? " varp " + d.varId + " varbit " + d.varbitId + " -> " + Arrays.toString(d.transformTo) : "")
                        + " params " + d.clientScriptData);
            }
        } else if ("varbit".equals(args[1])) {
            for (int i = 2; i < args.length; i++) {
                com.rs.cache.loaders.VarBitDefinitions d = com.rs.cache.loaders.VarBitDefinitions.getClientVarpBitDefinitions(Integer.parseInt(args[i]));
                System.out.println("varbit " + args[i] + " base " + d.baseVar + " bits " + d.startBit + ".." + d.endBit);
            }
        } else if ("item".equals(args[1])) {
            for (int i = 2; i < args.length; i++) {
                com.rs.cache.loaders.ItemDefinitions d = com.rs.cache.loaders.ItemDefinitions.getItemDefinitions(Integer.parseInt(args[i]));
                System.out.println("item " + args[i] + " '" + d.getName() + "' inv " + Arrays.toString(d.inventoryOptions) + " stack " + d.isStackable() + " noted " + d.isNoted() + " params " + d.clientScriptData);
            }
        } else if ("obj".equals(args[1])) {
            for (int i = 2; i < args.length; i++) {
                int id = Integer.parseInt(args[i]);
                ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
                System.out.println("obj " + id + " '" + d.name + "' ops " + Arrays.toString(d.options) + " anim " + d.objectAnimation
                        + (d.transforms != null ? " varp " + d.configId + " varbit " + d.configFileId + " -> " + Arrays.toString(d.transforms) : "")
                        + " size " + d.sizeX + "x" + d.sizeY);
            }
        } else {
            int x0 = Integer.parseInt(args[2]), y0 = Integer.parseInt(args[3]), x1 = Integer.parseInt(args[4]), y1 = Integer.parseInt(args[5]), plane = Integer.parseInt(args[6]);
            String filter = args.length > 7 ? args[7].toLowerCase() : null;
            for (int rx = x0 >> 6; rx <= x1 >> 6; rx++) for (int ry = y0 >> 6; ry <= y1 >> 6; ry++) World.getRegion((rx << 8) | ry, true);
            for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) {
                WorldTile t = new WorldTile(x, y, plane);
                for (int slot = 0; slot <= 3; slot++) {
                    WorldObject o = World.getObjectWithSlot(t, slot);
                    if (o == null || o.getX() != x || o.getY() != y) continue;
                    ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(o.getId());
                    boolean hasOp = false; if (d.options != null) for (String s : d.options) if (s != null) hasOp = true;
                    if (!hasOp && d.transforms == null) continue;
                    if (filter != null && (d.name == null || !d.name.toLowerCase().contains(filter))) continue;
                    System.out.println(x + "," + y + "," + plane + " slot " + slot + " id " + o.getId() + " '" + d.name + "' type " + o.getType() + " rot " + o.getRotation()
                            + " ops " + Arrays.toString(d.options) + (d.transforms != null ? " varp " + d.configId + " varbit " + d.configFileId + " -> " + Arrays.toString(d.transforms) : ""));
                }
            }
        }
        System.exit(0);
    }
}
