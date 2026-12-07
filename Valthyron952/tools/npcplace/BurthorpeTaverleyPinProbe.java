import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;

import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.Arrays;

/** NPCSPAWNS burthorpe-taverley: prints name, options, transforms and the SHA-256 pin of each NPC id given. */
public final class BurthorpeTaverleyPinProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int i = 1; i < args.length; i++) {
            int id = Integer.parseInt(args[i]);
            NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
            byte[] raw = Cache.STORE.getIndexes()[18].getFile(id >>> 7, id & 127);
            StringBuilder hex = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) hex.append(String.format("%02x", b & 255));
            System.out.println("npc." + id + "=" + hex + "\t# " + d.name + " opts=" + Arrays.toString(d.menuOptions)
                    + " varbit=" + d.varbitId + " transformTo=" + Arrays.toString(d.transformTo));
        }
        System.exit(0);
    }
}
