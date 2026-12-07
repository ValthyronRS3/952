package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;

import java.io.PrintWriter;
import java.nio.file.Paths;
import java.util.Map;
import java.util.TreeMap;

/**
 * Stream projectiles2 (TOP50 round 4). Dumps every STRUCT (cache index 22) whose own name
 * parameter 2794 contains one of the substrings given on the command line, with its whole
 * parameter map. Round 3 only asked which structs carry parameter 2940; this asks what the
 * NAMED spells a creature is said to cast actually publish, so a spell with no 2940 can be told
 * apart from a spell this revision does not define at all.
 *
 * <p>Read-only: boots the flat cache, writes one text file, opens no world and no session.</p>
 *
 * Usage: StructNameScan &lt;cache&gt; &lt;out.txt&gt; &lt;substring&gt;...
 */
public final class StructNameScan {
    private StructNameScan() { }

    private static final int P_NAME = 2794;

    public static void main(String[] args) throws Exception {
        if (args.length < 3) throw new IllegalArgumentException("Usage: StructNameScan <cache> <out.txt> <substring>...");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        String[] wanted = new String[args.length - 2];
        for (int i = 2; i < args.length; i++) wanted[i - 2] = args[i].toLowerCase();
        PrintWriter out = new PrintWriter(args[1], "ISO-8859-1");
        out.println("# stream projectiles2 round 4: structs whose name parameter 2794 matches a wanted substring.");
        int hits = 0, named = 0;
        for (int id = 0; id < 100000; id++) {
            RS3GeneralRequirementMap map;
            try { map = RS3GeneralRequirementMap.getMap(id); } catch (RuntimeException broken) { continue; }
            if (map == null || map.getValues() == null) continue;
            Object name = map.getValues().get(Long.valueOf(P_NAME));
            if (!(name instanceof String)) continue;
            named++;
            String lower = ((String) name).toLowerCase();
            boolean match = false;
            for (String w : wanted) if (lower.contains(w)) { match = true; break; }
            if (!match) continue;
            hits++;
            Map<Long, Object> sorted = new TreeMap<Long, Object>(map.getValues());
            StringBuilder body = new StringBuilder();
            for (Map.Entry<Long, Object> entry : sorted.entrySet()) {
                if (body.length() > 0) body.append(", ");
                body.append(entry.getKey()).append('=').append(String.valueOf(entry.getValue()).replace('\n', ' '));
            }
            out.println("struct " + id + " \"" + name + "\"");
            out.println("    {" + body + "}");
        }
        out.println("# named structs scanned: " + named + "  matches: " + hits);
        out.close();
        System.out.println("named=" + named + " matches=" + hits);
    }
}
