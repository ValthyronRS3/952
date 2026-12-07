import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;

import java.nio.file.Paths;
import java.util.Arrays;

/** NPCSPAWNS3 anachronia: definition facts for candidate ids, and whether given object ids exist near given tiles. */
public final class AnachroniaDefProbe {
    static String sha(byte[] raw) throws Exception {
        StringBuilder hex = new StringBuilder();
        for (byte v : java.security.MessageDigest.getInstance("SHA-256").digest(raw)) hex.append(String.format("%02x", v & 255));
        return hex.toString();
    }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (String s : args[1].split(",")) {
            int id = Integer.parseInt(s);
            byte[] raw = Cache.STORE.getIndexes()[18].getFile(id >>> 7, id & 127);
            NPCDefinitions d = NPCDefinitions.decodeStrict947(id, raw, null);
            System.out.println(id + "\t" + d.name + "\tsize=" + d.size + "\tcombat=" + d.combatLevel + "\tvarbit=" + d.varbitId
                    + "\ttransform=" + (d.transformTo == null ? "-" : Arrays.toString(d.transformTo))
                    + "\topts=" + Arrays.toString(d.menuOptions) + "\tmodels=" + (d.models == null ? 0 : d.models.length) + "\tsha256=" + sha(raw));
        }
        if (args.length > 2) for (String q : args[2].split(";")) {
            String[] c = q.split(",");
            int obj = Integer.parseInt(c[0]), x = Integer.parseInt(c[1]), y = Integer.parseInt(c[2]);
            Region r = World.getRegion(((x >> 6) << 8) | (y >> 6), true);
            int found = 0;
            for (WorldObject o : r.getObjects().values())
                if (o.getId() == obj) { found++; System.out.println("object " + obj + " at " + o.getX() + "," + o.getY() + "," + o.getPlane()); }
            System.out.println("object " + obj + " near " + x + "," + y + ": " + found);
        }
        System.exit(0);
    }
}
