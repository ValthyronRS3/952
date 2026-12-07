import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;

import java.nio.file.Paths;

/** Feasibility probe: is Havenhythe terrain and identity actually in the installed 950 cache? */
public final class HavenhytheProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int[][] spots = {{4230, 3296}, {4250, 3345}, {4300, 3400}, {4100, 3300}, {4400, 3500}, {4200, 3600}};
        for (int[] s : spots) {
            WorldTile tile = new WorldTile(s[0], s[1], 0);
            int region = tile.getRegionId();
            World.getRegion(region, true);
            int hits = 0, total = 0;
            for (int x = (region >> 8) << 6; x < ((region >> 8) << 6) + 64; x++)
                for (int y = (region & 0xff) << 6; y < ((region & 0xff) << 6) + 64; y++) {
                    total++;
                    if (World.getMask(0, x, y) != 0) hits++;
                }
            System.out.println("spot " + s[0] + "," + s[1] + " region=" + region
                    + " maskHits=" + hits + "/" + total + " floorFree=" + World.isFloorFree(0, s[0], s[1]));
        }
        int[] ids = {32622, 32623, 32624, 32625, 32626, 32628, 32629, 26621, 32523, 32665, 32568, 22148, 24153};
        for (int id : ids) {
            byte[] raw = Cache.STORE.getIndexes()[18].getFile(id >>> 7, id & 127);
            if (raw == null) { System.out.println("id " + id + " ABSENT"); continue; }
            try {
                NPCDefinitions d = NPCDefinitions.decodeStrict947(id, raw, null);
                StringBuilder opts = new StringBuilder();
                if (d.menuOptions != null) for (String o : d.menuOptions) if (o != null) { if (opts.length() > 0) opts.append('|'); opts.append(o); }
                System.out.println("id " + id + " name=" + d.name + " size=" + d.size + " level=" + d.combatLevel
                        + " models=" + (d.models == null ? 0 : d.models.length)
                        + " transform=" + (d.transformTo != null) + " options=" + opts);
            } catch (RuntimeException bad) { System.out.println("id " + id + " decode FAIL " + bad.getMessage()); }
        }
    }
}
