import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;

import java.nio.file.Paths;
import java.util.Arrays;

/**
 * Death Plateau survey probe: objects in a box (all planes or one), definitions of listed ids.
 * args: cache mode ...
 *   objs x0 y0 x1 y1 [plane]      every map object in the box with name/options/type/rotation
 *   obj id,id,...                 object definitions (name, options, multiloc)
 *   npc id,id,...                 NPC definitions
 *   item id,id,...                item definitions
 *   varp base                     varbits on a base varp
 *   free x0 y0 x1 y1 plane        floor-free map
 *   find name x0 y0 x1 y1         objects named like name in the box, all planes
 */
public final class DpMapProbe {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        String mode = a[1];
        switch (mode) {
            case "objs": {
                int x0 = i(a[2]), y0 = i(a[3]), x1 = i(a[4]), y1 = i(a[5]);
                int p0 = a.length > 6 ? i(a[6]) : 0, p1 = a.length > 6 ? i(a[6]) : 3;
                load(x0, y0, x1, y1);
                for (int p = p0; p <= p1; p++)
                    for (int y = y1; y >= y0; y--)
                        for (int x = x0; x <= x1; x++) {
                            Region r = World.getRegion(new WorldTile(x, y, p).getRegionId());
                            WorldObject[] all = r.getAllObjects(p, x & 63, y & 63);
                            if (all == null) continue;
                            for (WorldObject o : all) {
                                if (o == null) continue;
                                ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(o.getId());
                                boolean interesting = d.transforms != null || hasOptions(d);
                                if (!interesting && (a.length <= 7 || !"all".equals(a[7]))) continue;
                                System.out.println(x + "," + y + "," + p + " id=" + o.getId() + " '" + d.name + "' type=" + o.getType() + " rot=" + o.getRotation()
                                        + " size=" + d.sizeX + "x" + d.sizeY + " opts=" + Arrays.toString(d.options)
                                        + (d.transforms != null ? " multi(varbit=" + d.configFileId + ",varp=" + d.configId + ")=" + Arrays.toString(d.transforms) : "")
                                        + (d.objectAnimation != null ? " anim=" + Arrays.toString(d.objectAnimation) : ""));
                            }
                        }
                break;
            }
            case "obj":
                for (String s : a[2].split(",")) {
                    ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(i(s));
                    System.out.println("obj " + s + " '" + d.name + "' opts=" + Arrays.toString(d.options) + " size=" + d.sizeX + "x" + d.sizeY + " clip=" + d.clipType
                            + (d.transforms != null ? " multi(varbit=" + d.configFileId + ",varp=" + d.configId + ")=" + Arrays.toString(d.transforms) : "")
                            + (d.objectAnimation != null ? " anim=" + Arrays.toString(d.objectAnimation) : ""));
                }
                break;
            case "npc":
                for (String s : a[2].split(",")) {
                    NPCDefinitions d = NPCDefinitions.getNPCDefinitions(i(s));
                    System.out.println("npc " + s + " '" + d.name + "' lvl=" + d.combatLevel + " size=" + d.size + " opts=" + Arrays.toString(d.menuOptions)
                            + (d.transformTo != null ? " multi(varbit=" + d.varbitId + ",varp=" + d.varId + ")=" + Arrays.toString(d.transformTo) : "")
                            + " heads=" + Arrays.toString(d.headModels) + " params=" + d.clientScriptData);
                }
                break;
            case "item":
                for (String s : a[2].split(",")) {
                    ItemDefinitions d = ItemDefinitions.getItemDefinitions(i(s));
                    System.out.println("item " + s + " '" + d.getName() + "' inv=" + Arrays.toString(d.inventoryOptions) + " ground=" + Arrays.toString(d.groundOptions)
                            + " stack=" + d.isStackable() + " note=" + d.getCertId() + " params=" + d.clientScriptData);
                }
                break;
            case "varp": {
                int want = i(a[2]);
                int last = Cache.STORE.getIndexes()[2].getLastFileId(69);
                for (int v = 0; v <= last; v++) {
                    if (Cache.STORE.getIndexes()[2].getFile(69, v) == null) continue;
                    VarBitDefinitions d;
                    try { d = VarBitDefinitions.getClientVarpBitDefinitions(v); } catch (Throwable t) { continue; }
                    if (d.baseVar == want) System.out.println("varbit " + v + " bits " + d.startBit + ".." + d.endBit);
                }
                break;
            }
            case "free": {
                int x0 = i(a[2]), y0 = i(a[3]), x1 = i(a[4]), y1 = i(a[5]), plane = i(a[6]);
                load(x0, y0, x1, y1);
                StringBuilder head = new StringBuilder("      "); for (int x = x0; x <= x1; x++) head.append(x % 10); System.out.println(head);
                for (int y = y1; y >= y0; y--) {
                    StringBuilder row = new StringBuilder(y + "  ");
                    for (int x = x0; x <= x1; x++) row.append(World.isFloorFree(plane, x, y, 1) ? '.' : '#');
                    System.out.println(row);
                }
                break;
            }
            default: throw new IllegalArgumentException(mode);
        }
        System.exit(0);
    }
    static boolean hasOptions(ObjectDefinitions d) {
        if (d.options == null) return false;
        for (String s : d.options) if (s != null && !s.isEmpty() && !"null".equals(s) && !"hidden".equalsIgnoreCase(s)) return true;
        return false;
    }
    static void load(int x0, int y0, int x1, int y1) {
        for (int x = x0; x <= x1 + 63; x += 64) for (int y = y0; y <= y1 + 63; y += 64) {
            int xx = Math.min(x, x1), yy = Math.min(y, y1);
            World.getRegion(new WorldTile(xx, yy, 0).getRegionId(), true);
        }
    }
    static int i(String s) { return Integer.parseInt(s.trim()); }
}
