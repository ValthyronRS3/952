import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import java.nio.file.*;
import java.util.*;

/** Dumps every NPC clientScript param for the given ids so slayer level / slayer XP params can be located. */
public final class SlayerParamProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        List<Integer> ids = new ArrayList<>();
        for (String token : args[1].split(",")) ids.add(Integer.parseInt(token.trim()));
        StringBuilder out = new StringBuilder();
        for (int id : ids) {
            byte[] raw = Cache.STORE.getIndexes()[18].getFile(id >>> 7, id & 127);
            if (raw == null) { out.append(id).append("\tMISSING\n"); continue; }
            NPCDefinitions d;
            try { d = NPCDefinitions.decodeStrict947(id, raw, null); }
            catch (RuntimeException e) { out.append(id).append("\tDECODE-FAIL\t").append(e.getMessage()).append('\n'); continue; }
            out.append(id).append('\t').append(d.name).append("\tcb=").append(d.combatLevel).append("\tsize=").append(d.size);
            if (d.menuOptions != null) { out.append("\topts="); for (String s : d.menuOptions) out.append(s == null ? "-" : s).append('|'); }
            out.append("\n  params:");
            if (d.clientScriptData != null) {
                List<Integer> keys = new ArrayList<>(d.clientScriptData.keySet());
                Collections.sort(keys);
                for (int k : keys) out.append(' ').append(k).append('=').append(d.clientScriptData.get(k));
            }
            out.append('\n');
        }
        System.out.print(out);
        if (args.length > 2) Files.write(Paths.get(args[2]), out.toString().getBytes("UTF-8"));
    }
}
