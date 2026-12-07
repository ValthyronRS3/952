import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.utils.Utils;

import java.io.PrintWriter;
import java.nio.file.Paths;
import java.util.*;

/** The Arc survey: NPC definitions in the Arc id bands and every object on the Arc map squares. Usage: <cache> <out-dir> */
public final class ArcSurveyProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        String out = args[1];
        try (PrintWriter w = new PrintWriter(out + "/arc-npcs.tsv", "UTF-8")) {
            int[][] bands = {{22900, 23600}, {8925, 8965}, {24018, 24035}, {25610, 25620}, {26040, 26055}};
            for (int[] band : bands) for (int id = band[0]; id <= band[1]; id++) {
                byte[] raw = Cache.STORE.getIndexes()[18].getFile(id >>> 7, id & 127);
                if (raw == null) continue;
                NPCDefinitions d;
                try { d = NPCDefinitions.decodeStrict947(id, raw, null); } catch (RuntimeException bad) { w.println(id + "\tDECODE-FAIL"); continue; }
                w.println(id + "\t" + d.name + "\t" + Arrays.toString(d.menuOptions) + "\tcb=" + d.combatLevel + "\tsize=" + d.size
                        + "\tvarbit=" + d.varbitId + "\tvarp=" + d.varId + "\tto=" + Arrays.toString(d.transformTo));
            }
        }
        Map<Integer, List<String>> tiles = new TreeMap<>();
        int scanned = 0;
        for (int rx = 26; rx <= 40; rx++) for (int ry = 173; ry <= 189; ry++) {
            int archive = Utils.getMapArchiveId(rx, ry);
            if (archive < 0 || !Cache.STORE.getIndexes()[5].fileExists(archive, 0)) continue;
            scanned++;
            try {
                Region r = World.getRegion((rx << 8) | ry, true);
                for (WorldObject o : r.getObjects().values())
                    tiles.computeIfAbsent(o.getId(), k -> new ArrayList<>()).add(o.getX() + "," + o.getY() + "," + o.getPlane() + "/t" + o.getType() + "r" + o.getRotation());
            } catch (Throwable t) { System.out.println("region " + rx + "," + ry + ": " + t); }
        }
        try (PrintWriter w = new PrintWriter(out + "/arc-objects.tsv", "UTF-8")) {
            for (Map.Entry<Integer, List<String>> e : tiles.entrySet()) {
                ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(e.getKey());
                String opts = d.options == null ? "[]" : Arrays.toString(d.options);
                boolean any = false; if (d.options != null) for (String s : d.options) if (s != null && !s.isEmpty() && !"null".equals(s)) any = true;
                w.println(e.getKey() + "\t" + d.name + "\t" + opts + "\t" + (any ? "OPT" : "-") + "\tn=" + e.getValue().size() + "\tsize=" + d.sizeX + "x" + d.sizeY
                        + "\tvarbit=" + d.configFileId + "\tconfig=" + d.configId + "\tto=" + Arrays.toString(d.transforms)
                        + "\t" + String.join(" ", e.getValue().subList(0, Math.min(8, e.getValue().size()))));
            }
        }
        System.out.println("scanned squares=" + scanned + " distinct objects=" + tiles.size());
    }
}
