import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.WorldObject;
import com.rs.game.player.client.Native950MeleeReach;

import java.nio.file.Paths;
import java.util.TreeSet;

/**
 * Tile-level evidence for the phase-2 reconciliation decisions: collision, plane density and the
 * named static scenery inside a small box, plus the cache identity of any NPC ids given.
 *
 * <p>Usage: {@code ModernAreaTileProbe <cache> tile:x:y:plane[:size] | npc:<id> | box:x:y:plane:radius ...}
 */
public final class ModernAreaTileProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int i = 1; i < args.length; i++) {
            String[] cell = args[i].split(":");
            if ("npc".equals(cell[0])) {
                int id = Integer.parseInt(cell[1]);
                byte[] raw = Cache.STORE.getIndexes()[18].getFile(id >>> 7, id & 127);
                if (raw == null) { System.out.println("NPC\t" + id + "\tabsent"); continue; }
                NPCDefinitions def = NPCDefinitions.decodeStrict947(id, raw, null);
                StringBuilder o = new StringBuilder();
                if (def.menuOptions != null) for (String s : def.menuOptions) if (s != null) {
                    if (o.length() > 0) o.append('|'); o.append(s);
                }
                System.out.println("NPC\t" + id + "\t" + def.name + "\tsize=" + def.size
                        + "\tlevel=" + def.combatLevel + "\toptions=" + (o.length() == 0 ? "<none>" : o));
            } else if ("tile".equals(cell[0])) {
                int x = Integer.parseInt(cell[1]), y = Integer.parseInt(cell[2]), p = Integer.parseInt(cell[3]);
                int size = cell.length > 4 ? Integer.parseInt(cell[4]) : 1;
                World.getRegion(new WorldTile(x, y, p).getRegionId(), true);
                boolean clear = Native950MeleeReach.clearFootprint(new WorldTile(x, y, p), size);
                int density = 0;
                for (int dx = -16; dx < 16; dx++) for (int dy = -16; dy < 16; dy++) {
                    World.getRegion(new WorldTile(x + dx, y + dy, p).getRegionId(), true);
                    if (World.getMask(p, x + dx, y + dy) != 0) density++;
                }
                System.out.println("TILE\t" + x + "," + y + "," + p + "\tsize=" + size + "\tclear=" + clear
                        + "\tmask=0x" + Integer.toHexString(World.getMask(p, x, y)) + "\tdensity=" + density + "/1024");
            } else if ("box".equals(cell[0])) {
                int x = Integer.parseInt(cell[1]), y = Integer.parseInt(cell[2]), p = Integer.parseInt(cell[3]);
                int r = Integer.parseInt(cell[4]);
                TreeSet<String> names = new TreeSet<String>();
                for (int dx = -r; dx <= r; dx++) for (int dy = -r; dy <= r; dy++) {
                    WorldTile t = new WorldTile(x + dx, y + dy, p);
                    World.getRegion(t.getRegionId(), true);
                    for (int type = 0; type < 23; type++) {
                        WorldObject object = World.getObjectWithType(t, type);
                        if (object == null) continue;
                        ObjectDefinitions def = ObjectDefinitions.getObjectDefinitions(object.getId());
                        if (def != null && def.name != null && !"null".equalsIgnoreCase(def.name))
                            names.add(def.name + "(" + object.getId() + ")@" + t.getX() + "," + t.getY());
                    }
                }
                System.out.println("BOX\t" + x + "," + y + "," + p + "\tr=" + r + "\t" + names);
            }
        }
    }
}
