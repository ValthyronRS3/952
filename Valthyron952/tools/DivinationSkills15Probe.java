import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.RenderAnimDefinitions;
import java.nio.file.Paths;
import java.util.*;

/**
 * SKILLS15 divination definitions probe. Args: <cache> then npc=a,b obj=c,d item=e,f find=npc:regex|obj:regex|item:regex.
 * Prints names, options, render-anim stand/walk sequences, transforms and client params, so presentation ids are graded
 * from the cache itself (never invented).
 */
public class DivinationSkills15Probe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int i = 1; i < args.length; i++) {
            String[] kv = args[i].split("=", 2); if (kv.length != 2 || kv[1].isEmpty()) continue;
            if (kv[0].equals("find")) { find(kv[1]); continue; }
            for (String s : kv[1].split(",")) {
                String t = s.trim(); int lo, hi;
                if (t.contains("-")) { lo = Integer.parseInt(t.split("-")[0]); hi = Integer.parseInt(t.split("-")[1]); } else lo = hi = Integer.parseInt(t);
                for (int id = lo; id <= hi; id++) {
                    if (kv[0].equals("npc")) npc(id); else if (kv[0].equals("obj")) obj(id); else if (kv[0].equals("item")) item(id);
                }
            }
        }
    }
    static String a(Object[] o) { return o == null ? "-" : Arrays.toString(o); }
    static String a(int[] o) { return o == null ? "-" : Arrays.toString(o); }
    static void npc(int id) {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        String bas = "";
        if (d.renderEmote > 0) {
            try { RenderAnimDefinitions r = RenderAnimDefinitions.getRenderAnimDefinitions(d.renderEmote);
                bas = " bas" + d.renderEmote + "(stand=" + r.standAnimation + ",walk=" + r.moveType1Anim + ",run=" + r.runAnimation + ",loop=" + a(r.loopAnimations) + ")"; }
            catch (RuntimeException e) { bas = " bas" + d.renderEmote + "(?)"; }
        }
        System.out.println("npc\t" + id + "\t" + d.name + "\tops=" + a(d.menuOptions) + "\tsize=" + d.size + bas + "\tvarbit=" + d.varbitId + " varp=" + d.varId + " transforms=" + a(d.transformTo) + "\tparams=" + d.clientScriptData);
    }
    static void obj(int id) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
        System.out.println("obj\t" + id + "\t" + d.name + "\tops=" + a(d.options) + "\tsize=" + d.sizeX + "x" + d.sizeY + "\tanim=" + a(d.objectAnimation) + "\tvarbit=" + d.configFileId + " varp=" + d.configId + " transforms=" + a(d.transforms));
    }
    static void item(int id) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        System.out.println("item\t" + id + "\t" + d.name + "\tinv=" + a(d.inventoryOptions) + "\tground=" + a(d.groundOptions) + "\tstack=" + d.isStackable() + "\tparams=" + d.clientScriptData);
    }
    static void find(String spec) {
        String kind = spec.substring(0, spec.indexOf(':')); java.util.regex.Pattern p = java.util.regex.Pattern.compile(spec.substring(spec.indexOf(':') + 1), java.util.regex.Pattern.CASE_INSENSITIVE);
        int max = kind.equals("npc") ? 40000 : kind.equals("obj") ? 140000 : 60000;
        for (int id = 0; id < max; id++) {
            try {
                String name = kind.equals("npc") ? NPCDefinitions.getNPCDefinitions(id).name : kind.equals("obj") ? ObjectDefinitions.getObjectDefinitions(id).name : ItemDefinitions.getItemDefinitions(id).name;
                if (name != null && p.matcher(name).find()) { if (kind.equals("npc")) npc(id); else if (kind.equals("obj")) obj(id); else item(id); }
            } catch (RuntimeException ignored) { }
        }
    }
}
