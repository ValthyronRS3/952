import com.rs.cache.Cache;
import com.rs.game.player.client.Native950IdValidity;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.nio.file.Paths;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.TreeMap;
import java.util.Map;

/**
 * How the shared 910-era id-validity table judges every identity the modern-area table places.
 * The authored channel exists because these ids are UNVERIFIABLE; this probe measures how many
 * actually are, so the report states the real number rather than the expected one.
 *
 * <p>Usage: {@code ModernAreaValidityProbe <cache> <modern-area-npcs-950.tsv>}
 */
public final class ModernAreaValidityProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Set<Integer> ids = new LinkedHashSet<Integer>();
        BufferedReader in = new BufferedReader(new InputStreamReader(new FileInputStream(args[1]), "UTF-8"));
        for (String line; (line = in.readLine()) != null; ) {
            line = line.trim();
            if (line.isEmpty() || line.charAt(0) == '#') continue;
            ids.add(Integer.valueOf(line.split("\t")[0]));
        }
        in.close();
        Native950IdValidity validity = Native950IdValidity.get();
        Map<String, Integer> verdicts = new TreeMap<String, Integer>();
        StringBuilder safe = new StringBuilder();
        for (Integer id : ids) {
            Native950IdValidity.Verdict verdict = validity.verdict(Native950IdValidity.Kind.NPC, id.intValue());
            String name = verdict.name();
            Integer count = verdicts.get(name);
            verdicts.put(name, Integer.valueOf(count == null ? 1 : count.intValue() + 1));
            if (verdict.isSafe()) { if (safe.length() > 0) safe.append(','); safe.append(id); }
            else if (verdict != Native950IdValidity.Verdict.UNVERIFIABLE) {
                com.rs.cache.loaders.NPCDefinitions def =
                        com.rs.cache.loaders.NPCDefinitions.getNPCDefinitions(id.intValue());
                System.out.println("  " + name + " " + id + " = " + (def == null ? "?" : def.name)
                        + " :: " + validity.reason(Native950IdValidity.Kind.NPC, id.intValue()));
            }
        }
        System.out.println("ids=" + ids.size() + " verdicts=" + verdicts);
        System.out.println("safe=" + safe);
    }
}
