import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import java.nio.file.Paths;
import java.util.*;

/** Lists map objects with options (and multilocs) around a tile, and NPC menus for a few ids: candidate sites for Native950QuestModulesAcceptance. */
public final class HookSiteProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int cx = Integer.parseInt(args[1]), cy = Integer.parseInt(args[2]), r = Integer.parseInt(args[3]);
        World.getRegion(new WorldTile(cx, cy, 0).getRegionId(), true);
        for (int x = cx - r; x <= cx + r; x++) for (int y = cy - r; y <= cy + r; y++) for (int slot = 0; slot < 4; slot++) {
            WorldObject o = World.getObjectWithSlot(new WorldTile(x, y, 0), slot);
            if (o == null) continue;
            ObjectDefinitions d = o.getDefinitions();
            boolean opts = d.options != null && Arrays.stream(d.options).anyMatch(s -> s != null && !s.isEmpty());
            boolean multi = d.transforms != null;
            if (!opts && !multi) continue;
            System.out.println("obj " + o.getId() + " '" + d.name + "' at " + x + "," + y + " type=" + o.getType() + " slot=" + slot + " rot=" + o.getRotation() + " opts=" + Arrays.toString(d.options)
                    + (multi ? " varbit=" + d.configFileId + " varp=" + d.configId + " transforms=" + Arrays.toString(d.transforms) : "") + " floorFreeW=" + World.isFloorFree(0, x - 1, y, 1) + " floorFreeS=" + World.isFloorFree(0, x, y - 1, 1));
        }
        for (int i = 4; i < args.length; i++) {
            int id = Integer.parseInt(args[i]); NPCDefinitions n = NPCDefinitions.getNPCDefinitions(id);
            System.out.println("npc " + id + " '" + n.name + "' menu=" + Arrays.toString(n.menuOptions) + " size=" + n.size + " combat=" + n.combatLevel);
        }
        System.exit(0);
    }
}
