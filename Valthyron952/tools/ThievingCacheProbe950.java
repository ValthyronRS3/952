import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.player.client.Native950IdValidity;
import com.rs.utils.Utils;
import java.nio.file.Paths;
import java.util.*;

/** Read-only 950 cache scan: every NPC with a Pickpocket-style option, every object with a thieving option, and key items. */
public final class ThievingCacheProbe950 {
    static String verdict(Native950IdValidity.Kind kind, int id) {
        try { return String.valueOf(Native950IdValidity.get().verdict(kind, id)); } catch (Throwable t) { return "?"; }
    }
    static boolean npcOption(String o) {
        if (o == null) return false; String l = o.toLowerCase(Locale.ROOT);
        return l.contains("pickpocket") || l.equals("lure") || l.equals("knock-out") || l.equals("pluck") || l.equals("steal-from") || l.equals("steal from");
    }
    static boolean objOption(String o) {
        if (o == null) return false; String l = o.toLowerCase(Locale.ROOT);
        return l.equals("steal-from") || l.equals("steal from") || l.equals("picklock") || l.equals("pick-lock") || l.equals("pick lock")
                || l.equals("crack") || l.equals("crack-open") || l.equals("search for traps") || l.equals("open lock") || l.contains("pick-lock") || l.equals("loot") || l.equals("disarm");
    }
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        System.out.println("== NPCS (id\tname\tcombat\tsize\toptions\ttransform\tverdict\tparams)");
        int npcs = Utils.getNPCDefinitionsSize();
        for (int id = 0; id < npcs; id++) {
            NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
            if (d == null || d.decodeFailure != null || d.menuOptions == null) continue;
            boolean hit = false; for (String o : d.menuOptions) if (npcOption(o)) hit = true;
            if (!hit) continue;
            System.out.println("NPC\t" + id + "\t" + d.name + "\t" + d.combatLevel + "\t" + d.size + "\t" + Arrays.toString(d.menuOptions)
                    + "\t" + (d.transformTo != null ? "transform" + Arrays.toString(d.transformTo) : "-") + "\t" + verdict(Native950IdValidity.Kind.NPC, id)
                    + "\t" + (d.clientScriptData == null ? "-" : new TreeMap<Integer, Object>(d.clientScriptData)));
        }
        System.out.println("== OBJECTS (id\tname\toptions\tsize\ttransform\tverdict)");
        int objs = Utils.getObjectDefinitionsSize();
        for (int id = 0; id < objs; id++) {
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
            if (d == null || !d.loaded || d.options == null) continue;
            boolean hit = false; for (String o : d.options) if (objOption(o)) hit = true;
            String ln = d.name == null ? "" : d.name.toLowerCase(Locale.ROOT);
            boolean named = ln.contains("stall") || ln.contains("safe") || ln.contains("chest") || ln.contains("coffin") || ln.contains("wire machine");
            if (!hit && !named) continue;
            if (!hit) { boolean any = false; for (String o : d.options) if (o != null) any = true; if (!any) continue; }
            System.out.println("OBJ\t" + id + "\t" + d.name + "\t" + Arrays.toString(d.options) + "\t" + d.sizeX + "x" + d.sizeY
                    + "\t" + (d.transforms != null ? "transform" + Arrays.toString(d.transforms) : "-") + "\t" + verdict(Native950IdValidity.Kind.OBJECT, id));
        }
        System.out.println("== ITEMS");
        for (int id : new int[]{1523, 11682, 42617, 42618, 5560, 58902, 58905, 10075, 39360, 9777, 9778, 9779, 31279, 42616, 21480, 21481, 21482, 21483, 15345, 15347, 15349, 19748, 18644, 10981, 712, 950, 6814, 958, 442, 2007, 1891, 2309, 1901, 1965, 1957, 1982, 1550, 1993, 7919, 1987, 1935, 1592, 1597, 1755, 1623, 1621, 1619, 1617, 877, 9140, 9141, 9174, 9177, 9179, 9438, 2528, 1323, 556, 557, 554, 555, 563, 2379, 5318, 5319, 5320, 5321, 5322, 5323, 5324, 5096, 5097, 5098, 5099, 5100, 5101, 5102, 5103, 5104, 5105, 5106, 4627, 995}) {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            System.out.println("ITEM\t" + id + "\t" + d.name + "\t" + Arrays.toString(d.inventoryOptions) + "\tstack=" + d.isStackable() + "\tnoted=" + d.isNoted()
                    + "\t" + verdict(Native950IdValidity.Kind.ITEM, id) + "\t" + (d.clientScriptData == null ? "-" : new TreeMap<Integer, Object>(d.clientScriptData)));
        }
        System.out.println("== SEQUENCES");
        for (int id : new int[]{24887, 5074, 5075, 5078, 881, 424, 422, 5169, 5170, 6606, 32316, 32317}) {
            byte[] raw = Cache.STORE.getIndexes()[20].getFile(id >>> 7, id & 127);
            System.out.println("SEQ\t" + id + "\t" + (raw == null ? "missing" : raw.length + " bytes"));
        }
    }
}
