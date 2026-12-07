import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import java.nio.file.Paths;
import java.util.*;

/**
 * Fourth-pass Divination audit probe.
 *  - definitions of every energy-rift family object id listed by the wiki Energy rift infobox
 *  - full surface + Freneskae scan for those ids (the third-pass probe only scanned a subset)
 *  - elder tier NPC/item identities
 *  - production params (2640/2645/2653/2655../2665../2675../2697) for every transmutation
 *    recipe this audit cites, printed with explicit amount decoding
 */
public class DivinationAuditProbe {

    static String opts(String[] o) { return o == null ? "null" : Arrays.toString(o); }

    static void objDef(int id) {
        ObjectDefinitions d;
        try { d = ObjectDefinitions.getObjectDefinitions(id); } catch (Throwable t) { System.out.println("OBJDEF " + id + " FAILED " + t); return; }
        if (d == null) { System.out.println("OBJDEF " + id + " null"); return; }
        System.out.println("OBJDEF " + id + " loaded=" + d.loaded + " name=" + d.name + " size=" + d.sizeX + "x" + d.sizeY
                + " options=" + opts(d.options) + " varbit=" + d.configFileId + " varp=" + d.configId
                + " transforms=" + (d.transforms == null ? "null" : Arrays.toString(d.transforms)));
    }

    static void npcDef(int id) {
        NPCDefinitions d;
        try { d = NPCDefinitions.getNPCDefinitions(id); } catch (Throwable t) { System.out.println("NPCDEF " + id + " FAILED " + t); return; }
        if (d == null) { System.out.println("NPCDEF " + id + " null"); return; }
        System.out.println("NPCDEF " + id + " name=" + d.name + " options=" + opts(d.menuOptions) + " size=" + d.size
                + " move=" + d.movementCapabilities + " combat=" + d.combatLevel
                + " transforms=" + (d.transformTo == null ? "null" : Arrays.toString(d.transformTo)));
    }

    /** Prints one production recipe exactly the way an implementation would read it. */
    static void recipe(int id) {
        ItemDefinitions d;
        try { d = ItemDefinitions.getItemDefinitions(id); } catch (Throwable t) { System.out.println("RECIPE " + id + " FAILED " + t); return; }
        if (d == null || !d.loaded) { System.out.println("RECIPE " + id + " missing"); return; }
        StringBuilder sb = new StringBuilder();
        sb.append("RECIPE ").append(id).append('\t').append(d.name)
          .append("\tcat2640=").append(d.getCSOpcode(2640, -1))
          .append("\toutcat2696=").append(d.getCSOpcode(2696, -1))
          .append("\tlevel2645=").append(d.getCSOpcode(2645, -1))
          .append("\tout2653=").append(d.getCSOpcode(2653, -1))
          .append("\txp10_2697=").append(d.getCSOpcode(2697, -1))
          .append("\tstack=").append(d.isStackable())
          .append("\topts=").append(opts(d.inventoryOptions))
          .append("\tin=");
        for (int n = 0; n < 10; n++) {
            int item = d.getCSOpcode(2655 + n, 0), amount = d.getCSOpcode(2665 + n, 0);
            if (item > 0) sb.append(item).append('x').append(amount).append(' ');
        }
        System.out.println(sb);
        for (int n = 0; n < 10; n++) {
            int struct = d.getCSOpcode(2675 + n, 0);
            if (struct <= 0) continue;
            RS3GeneralRequirementMap m = RS3GeneralRequirementMap.getMap(struct);
            StringBuilder alt = new StringBuilder("   ALT struct " + struct + ": ");
            for (int k = 0; k < 10; k++) {
                int item = m.getIntValue(2655 + k), amount = m.getIntValue(2665 + k);
                if (item > 0 && item < 65535) alt.append(item).append('x').append(amount).append(' ');
            }
            System.out.println(alt);
        }
    }

    public static void main(String[] args) throws Exception {
        System.setProperty("valthyron952.npcSpawns", "false");
        System.setProperty("valthyron952.npcSpawns", "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));

        System.out.println("== ENERGY RIFT FAMILY DEFINITIONS ==");
        int[] riftIds = {2571, 2572, 2573, 2574, 2342, 16535, 66522, 66523, 87306, 87307, 87308, 87309, 87310, 87311,
                         89975, 90107, 93489, 93490, 93491, 93492, 93493, 93495, 110307, 119345, 87313, 87314, 87315};
        for (int id : riftIds) objDef(id);

        System.out.println("== FULL MAP SCAN FOR RIFT FAMILY PLACEMENTS ==");
        Set<Integer> want = new HashSet<>();
        for (int id : riftIds) want.add(id);
        int found = 0;
        for (int rx = 24; rx <= 75; rx++) {
            for (int ry = 20; ry <= 115; ry++) {
                int region = (rx << 8) | ry;
                Collection<WorldObject> objs;
                try { Region reg = World.getRegion(region, true); objs = reg.getObjects().values(); }
                catch (Throwable t) { continue; }
                if (objs == null) continue;
                for (WorldObject o : objs) {
                    if (!want.contains(o.getId())) continue;
                    ObjectDefinitions d = o.getDefinitions();
                    System.out.println("PLACED " + o.getId() + " " + o.getX() + "," + o.getY() + "," + o.getPlane()
                            + " type=" + o.getType() + " rot=" + o.getRotation()
                            + " name=" + d.name + " size=" + d.sizeX + "x" + d.sizeY + " options=" + opts(d.options));
                    found++;
                }
            }
        }
        System.out.println("placements=" + found);

        System.out.println("== ELDER HALLS SCENERY ==");
        Set<Integer> regions = new TreeSet<>();
        for (int x = 4256; x <= 4304; x += 8) for (int y = 6296; y <= 6344; y += 8) regions.add(((x >> 6) << 8) | (y >> 6));
        System.out.println("regions=" + regions);
        for (int region : regions) {
            Collection<WorldObject> objs;
            try { objs = World.getRegion(region, true).getObjects().values(); }
            catch (Throwable t) { System.out.println("region " + region + " failed " + t); continue; }
            for (WorldObject o : objs) {
                ObjectDefinitions d = o.getDefinitions();
                if (d == null || d.name == null || o.getType() == 22) continue;
                boolean interesting = d.name.toLowerCase(Locale.ROOT).contains("rift");
                if (d.options != null) for (String s : d.options) if (s != null && (s.startsWith("Convert") || s.equals("Empower") || s.equals("Harvest"))) interesting = true;
                if (interesting) System.out.println("ELDER " + o.getId() + " " + o.getX() + "," + o.getY() + "," + o.getPlane()
                        + " type=" + o.getType() + " rot=" + o.getRotation() + " name=" + d.name + " size=" + d.sizeX + "x" + d.sizeY + " " + opts(d.options));
            }
        }

        System.out.println("== ELDER / ENRICHED / OVERFLOW NPCS ==");
        for (int id : new int[]{13614, 13615, 13616, 13627, 18150, 18171, 18172, 18195, 18204, 18205, 18671, 18672, 18196, 18198}) npcDef(id);

        System.out.println("== ELDER + CHRONICLE ITEMS ==");
        for (int id : new int[]{31312, 31325, 31326, 31327, 29293, 51489}) {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            System.out.println("ITEM " + id + "\t" + d.name + "\tstack=" + d.isStackable() + "\topts=" + opts(d.inventoryOptions)
                    + "\tparams=" + (d.clientScriptData == null ? "{}" : new TreeMap<>(d.clientScriptData)));
        }

        System.out.println("== TRANSMUTATION RECIPES CITED BY THE AUDIT ==");
        int[] cited = {
            440, 442, 453, 447, 44820, 449, 451, 44822, 44824, 44826, 44828, 21778, 44830, 44832,
            1521, 1519, 1517, 1515, 1513, 1621, 1619, 1617, 1631, 6571, 56398,
            335, 359, 363, 7944, 383, 395, 15264, 389, 15270,
            12159, 12160, 12163,
            29239, 29241, 29243, 29245, 29247, 29249, 29251, 29253, 29255, 29257,
            29259, 29260, 29261, 29262, 29263, 29264, 29265, 29266, 29267, 29268,
            29269, 29271, 29273, 29275, 29277, 29279, 29281, 29283, 29285, 51490,
            29287, 29289, 29290, 29292, 31313, 31315, 31317, 31319, 31320, 31321, 31322, 31324,
            29294, 44773, 29295, 29296, 29297, 29298, 29299, 44774, 47824, 47825, 47826, 47827, 47828, 47829, 47830,
            29300, 29301, 29302, 29303, 29304, 29305, 29306, 29307, 29308, 29309,
            29310, 29311, 29312, 31080, 31081, 31082, 31083, 31084, 31085, 31086, 31087, 31088, 31310, 31311,
            15005, 15006, 15007, 15008,
            37363, 37364, 37365, 37366, 37367, 37368, 37369, 37370, 37371, 37372, 37373, 37374, 37375, 56757,
            55623, 55625, 55627, 55629, 55631,
            29373, 29374, 29375, 29376, 29377, 29378, 29379, 29380, 29381, 29382, 29383, 31325,
            29313, 29324, 38622, 31418, 31419, 31420, 31421,
            40768, 40776, 40784, 40792, 40800, 59135
        };
        for (int id : cited) recipe(id);

        System.exit(0);
    }
}
