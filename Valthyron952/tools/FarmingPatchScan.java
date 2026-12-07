import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import java.nio.file.Paths;
import java.util.*;

/** Scan every 950 object for multi-loc farming patch bases and print their morph tables (compressed). */
public class FarmingPatchScan {
    static final String[] KEYS = {"allotment","herb patch","flower patch","hops patch","bush patch","tree patch","fruit tree patch","cactus patch","mushroom patch","nightshade patch","calquat patch","spirit tree patch","elder tree patch","compost bin","vine patch","potato patch","crystal tree patch","money tree patch","evil turnip patch","jade vine patch","vine frame","belladonna"};
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        int max = 140252; boolean full = a.length > 1 && a[1].equals("full");
        Set<Integer> only = new TreeSet<>();
        for (int i = 1; i < a.length; i++) if (a[i].matches("[0-9]+")) only.add(Integer.parseInt(a[i]));
        for (int id = 0; id < max; id++) {
            if (!only.isEmpty() && !only.contains(id)) continue;
            ObjectDefinitions d;
            try { d = ObjectDefinitions.getObjectDefinitions(id); } catch (Throwable t) { continue; }
            if (d == null || !d.loaded || d.transforms == null || d.transforms.length < 3) continue;
            if (d.configFileId < 0 && d.configId < 0) continue;
            String firstName = null; boolean hit = false; int named = 0;
            for (int i = 0; i < Math.min(8, d.transforms.length); i++) {
                int t = d.transforms[i]; if (t < 0) continue;
                ObjectDefinitions m = ObjectDefinitions.getObjectDefinitions(t);
                if (m == null || m.name == null) continue; named++;
                String n = m.name.toLowerCase(Locale.ROOT);
                if (firstName == null) firstName = m.name;
                for (String k : KEYS) if (n.contains(k)) hit = true;
            }
            if (!hit && only.isEmpty()) continue;
            int varp = -1, start = -1, end = -1;
            if (d.configFileId >= 0) { try { VarBitDefinitions b = VarBitDefinitions.getClientVarpBitDefinitions(d.configFileId); varp = b.baseVar; start = b.startBit; end = b.endBit; } catch (Throwable t) {} }
            System.out.println("BASE " + id + " varbit=" + d.configFileId + " varp=" + varp + " bits=" + start + "-" + end + " configId=" + d.configId + " morphs=" + d.transforms.length + " size=" + d.sizeX + "x" + d.sizeY + " first=" + firstName + " baseOptions=" + Arrays.toString(d.options));
            if (!full && only.isEmpty()) continue;
            String prev = null; int from = 0;
            for (int i = 0; i <= d.transforms.length; i++) {
                String cur = null;
                if (i < d.transforms.length) {
                    int t = d.transforms[i];
                    if (t >= 0) { ObjectDefinitions m = ObjectDefinitions.getObjectDefinitions(t); cur = t + ":" + (m == null ? "?" : m.name + Arrays.toString(m.options)); }
                    else cur = "-1";
                }
                if (prev == null) { prev = cur; from = i; continue; }
                if (i == d.transforms.length || !cur.equals(prev)) {
                    // compress runs of identical id/name; also compress consecutive ids with same name/options
                    System.out.println("  [" + from + (i - 1 > from ? "-" + (i - 1) : "") + "] " + prev);
                    prev = cur; from = i;
                }
            }
        }
    }
}
