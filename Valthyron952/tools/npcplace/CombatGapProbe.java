import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.player.client.Native950IdValidity;
import com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser;
import com.rs.utils.data.parsers.npcs.NPCStatsDataParser;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.nio.file.Paths;
import java.util.TreeMap;
import java.util.TreeSet;

/** Every Attacking NPC id referenced by the spawn data/overlay tables, split by missing combat/stats row. */
public final class CombatGapProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        NPCCombatDefinitionsDataParser.init();
        NPCStatsDataParser.init();
        String dataRoot = args[1];
        TreeSet<Integer> ids = new TreeSet<Integer>();
        File spawns = new File(dataRoot, "npcs/spawns.json");
        String text = read(spawns);
        for (String m : text.split(",")) { }
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("\"npcId\"\\s*:\\s*(\\d+)").matcher(text);
        while (matcher.find()) ids.add(Integer.parseInt(matcher.group(1)));
        File dir = new File(dataRoot, "../resources/native950");
        File[] tables = dir.listFiles();
        int tablesRead = 0;
        if (tables != null) for (File f : tables) {
            if (!f.getName().endsWith("-npcs-950.tsv")) continue;
            tablesRead++;
            for (String line : read(f).split("\n")) {
                if (line.isEmpty() || line.charAt(0) == '#') continue;
                String[] c = line.split("\t");
                if (c.length < 1) continue;
                try { ids.add(Integer.parseInt(c[0])); } catch (NumberFormatException ignore) { }
            }
        }
        int attacking = 0, noCombat = 0, noStats = 0, neither = 0, both = 0, unsafe = 0, transform = 0, noAttack = 0;
        TreeMap<Integer, String> gaps = new TreeMap<Integer, String>();
        for (int id : ids) {
            byte[] raw = Cache.STORE.getIndexes()[18].getFile(id >>> 7, id & 127);
            if (raw == null) continue;
            NPCDefinitions d;
            try { d = NPCDefinitions.decodeStrict947(id, raw, null); } catch (RuntimeException bad) { continue; }
            if (!hasAttack(d)) { noAttack++; continue; }
            attacking++;
            boolean safe = Native950IdValidity.get().isSafe(Native950IdValidity.Kind.NPC, id);
            if (!safe) { unsafe++; continue; }
            if (d.transformTo != null) { transform++; continue; }
            boolean combat = NPCCombatDefinitionsDataParser.getDefinitions().containsKey(id);
            boolean stats = NPCStatsDataParser.getDefinitions().containsKey(id);
            if (!combat && !stats) { neither++; gaps.put(id, d.name + " (neither)"); }
            else if (!combat) { noCombat++; gaps.put(id, d.name + " (no combat)"); }
            else if (!stats) { noStats++; gaps.put(id, d.name + " (no stats)"); }
            else both++;
        }
        System.out.println("tables read: " + tablesRead + " distinct referenced ids: " + ids.size());
        System.out.println("attacking: " + attacking + "  complete rows: " + both
                + "  missing stats only: " + noStats + "  missing combat only: " + noCombat
                + "  missing both: " + neither + "  unsafe: " + unsafe
                + "  transform: " + transform + "  no attack: " + noAttack);
        System.out.println("GAP ids (safe, attack, missing at least one row): " + gaps.size());
        // Emit the gap set with the cache parameters a combat row is built from.
        java.io.PrintWriter out = new java.io.PrintWriter(new java.io.OutputStreamWriter(
                new java.io.FileOutputStream(args[2]), "UTF-8"));
        out.println("npcId\tname\tsize\tcombatLevel\tparam14\tparam26\tparam29\tparam641\tparam2865"
                + "\taff2849\taff2850\taff2851\taff2852\thasCombat\thasStats");
        for (int id : gaps.keySet()) {
            byte[] raw = Cache.STORE.getIndexes()[18].getFile(id >>> 7, id & 127);
            NPCDefinitions d = NPCDefinitions.decodeStrict947(id, raw, null);
            Integer p14 = param(d, 14), p26 = param(d, 26), p29 = param(d, 29), p641 = param(d, 641), p2865 = param(d, 2865);
            out.println(id + "\t" + d.name + "\t" + d.size + "\t" + d.combatLevel + "\t"
                    + p14 + "\t" + p26 + "\t" + p29 + "\t" + p641 + "\t" + p2865 + "\t"
                    + param(d, 2849) + "\t" + param(d, 2850) + "\t" + param(d, 2851) + "\t" + param(d, 2852) + "\t"
                    + NPCCombatDefinitionsDataParser.getDefinitions().containsKey(id) + "\t"
                    + NPCStatsDataParser.getDefinitions().containsKey(id));
        }
        out.close();
        System.out.println("wrote " + args[2]);
        int shown = 0;
        for (java.util.Map.Entry<Integer, String> e : gaps.entrySet()) {
            if (shown++ >= 20) { System.out.println("  ..."); break; }
            System.out.println("  " + e.getKey() + " " + e.getValue());
        }
    }

    static Integer param(NPCDefinitions d, int key) {
        Object v = d.clientScriptData == null ? null : d.clientScriptData.get(key);
        return v instanceof Integer ? (Integer) v : null;
    }

    static boolean hasAttack(NPCDefinitions d) {
        if (d.menuOptions != null) for (String o : d.menuOptions) if ("Attack".equalsIgnoreCase(o)) return true;
        return false;
    }

    static String read(File f) throws Exception {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"))) {
            for (String line; (line = r.readLine()) != null; ) sb.append(line).append('\n');
        }
        return sb.toString();
    }
}
