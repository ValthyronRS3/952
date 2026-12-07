import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import java.nio.file.Paths;
import java.util.Arrays;

/** Pirate's Treasure survey: NPC/item definitions and the objects inside boxes (id, name, options, multiloc). */
public final class PtProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int i = 1; i < args.length; i++) {
            String[] a = args[i].split(":");
            if (a[0].equals("npc")) for (String s : a[1].split(",")) { int id = Integer.parseInt(s); NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
                System.out.println("npc " + id + " " + d.name + " ops=" + Arrays.toString(d.menuOptions) + " transformTo=" + Arrays.toString(d.transformTo) + " size=" + d.size + " lvl=" + d.combatLevel); }
            else if (a[0].equals("item")) for (String s : a[1].split(",")) { int id = Integer.parseInt(s); ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
                System.out.println("item " + id + " " + d.name + " inv=" + Arrays.toString(d.inventoryOptions) + " ground=" + Arrays.toString(d.groundOptions) + " stack=" + d.isStackable() + " members=" + d.isMembersOnly() + " value=" + d.getValue()); }
            else if (a[0].equals("obj")) for (String s : a[1].split(",")) { int id = Integer.parseInt(s); obj(id, ""); }
            else if (a[0].equals("box")) { String[] b = a[1].split(","); int x0 = Integer.parseInt(b[0]), y0 = Integer.parseInt(b[1]), x1 = Integer.parseInt(b[2]), y1 = Integer.parseInt(b[3]), pl = Integer.parseInt(b[4]);
                String filter = a.length > 2 ? a[2].toLowerCase() : null;
                for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) { World.getRegion(new WorldTile(x, y, pl).getRegionId(), true); }
                for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) {
                    WorldObject[] all = World.getRegion(new WorldTile(x, y, pl).getRegionId(), true).getAllObjects(pl, x & 63, y & 63);
                    if (all == null) continue;
                    for (WorldObject o : all) { if (o == null) continue; ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(o.getId());
                        String line = "  @" + x + "," + y + "," + pl + " type=" + o.getType() + " rot=" + o.getRotation() + " ";
                        if (filter != null && !d.name.toLowerCase().contains(filter) && !hasOps(d)) continue;
                        if (filter != null && !filter.equals("*") && !d.name.toLowerCase().contains(filter)) continue;
                        obj(o.getId(), line); }
                }
            }
        }
        System.exit(0);
    }
    static boolean hasOps(ObjectDefinitions d) { if (d.options == null) return false; for (String s : d.options) if (s != null && !s.isEmpty()) return true; return false; }
    static void obj(int id, String prefix) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
        System.out.println(prefix + "obj " + id + " " + d.name + " ops=" + Arrays.toString(d.options) + " transforms=" + Arrays.toString(d.transforms) + " varbit=" + d.configFileId + " varp=" + d.configId + " size=" + d.sizeX + "x" + d.sizeY + " anim=" + Arrays.toString(d.objectAnimation));
    }
}
