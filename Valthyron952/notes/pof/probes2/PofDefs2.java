import com.rs.cache.Cache;
import com.rs.cache.loaders.*;
import java.nio.file.Paths;
import java.util.*;

/** o <ids...> objects, n <ids...> npcs, i <ids...> items; ranges a-b allowed. */
public class PofDefs2 {
    static boolean DEEP;
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        String mode = a[1]; DEEP = mode.endsWith("d"); mode = mode.substring(0, 1);
        for (int k = 2; k < a.length; k++) {
            int lo, hi; String s = a[k];
            if (s.contains("-")) { lo = Integer.parseInt(s.split("-")[0]); hi = Integer.parseInt(s.split("-")[1]); } else lo = hi = Integer.parseInt(s);
            for (int id = lo; id <= hi; id++) {
                try {
                    if (mode.equals("o")) obj(id, "");
                    else if (mode.equals("n")) npc(id, "");
                    else item(id);
                } catch (Throwable t) { System.out.println(id + " ERR " + t); }
            }
        }
    }
    static void obj(int id, String ind) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
        if (d == null) return;
        int varp = -1;
        try { if (d.configFileId >= 0) varp = VarBitDefinitions.getClientVarpBitDefinitions(d.configFileId).baseVar; } catch (Throwable ignored) {}
        System.out.println(ind + "O " + id + " '" + d.name + "' " + Arrays.toString(d.options) + " size=" + d.sizeX + "x" + d.sizeY
            + (d.transforms != null ? " varbit=" + d.configFileId + "(varp " + varp + ") varp=" + d.configId + " T=" + Arrays.toString(d.transforms) : ""));
        if (d.transforms != null && ind.isEmpty() && DEEP) {
            int i = 0; for (int t : d.transforms) { if (t >= 0) { System.out.print("  [" + i + "] "); obj(t, "  "); } i++; }
        }
    }
    static void npc(int id, String ind) {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        if (d == null) return;
        System.out.println(ind + "N " + id + " '" + d.name + "' " + Arrays.toString(d.menuOptions) + " size=" + d.size
            + (d.transformTo != null ? " varbit=" + d.varbitId + " varp=" + d.varId + " T=" + Arrays.toString(d.transformTo) : ""));
        if (d.transformTo != null && ind.isEmpty() && DEEP) {
            int i = 0; for (int t : d.transformTo) { if (t >= 0) { System.out.print("  [" + i + "] "); npc(t, "  "); } i++; }
        }
    }
    static void item(int id) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        if (d == null) return;
        System.out.println("I " + id + " '" + d.name + "' inv=" + Arrays.toString(d.inventoryOptions) + " stack=" + d.isStackable() + " note=" + d.getCertId() + " params=" + d.clientScriptData);
    }
}
