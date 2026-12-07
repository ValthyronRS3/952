import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.*;

/**
 * Fourth-pass Divination audit probe (verification stage).
 *
 * Confirms, against the read-only 950 cache, everything the audit report claims:
 *  - the thirteen retail wisp-colony rift placements and which object id each colony really uses
 *  - the varbit-52328 transform of the clickspot objects (2571/2572/2573/2574/16535/66522)
 *  - the Elder Halls rift and elder wisp/spring/memory identities
 *  - every wisp / spring / enriched NPC in 18150..18195 with its menu options
 *  - the SHA-256 pin line for every id the implementation plan asks to bind
 *
 * Pin shifts follow Native950RunecraftingDivinationAssets: object 16/8, npc 18/7,
 * item 19/8, sequence 20/7, graphic 21/8, struct 22/5. Varbit (index 14, shift 10)
 * is printed too; that kind is not yet accepted by the shared asset reader.
 */
public class DivinationFourthPassProbe {

    static final int[][] COLONIES = {
        {3120, 3215}, {3006, 3401}, {3302, 3395}, {2734, 3412}, {2768, 3598},
        {2889, 3046}, {2421, 2863}, {3467, 3538}, {4275, 6320}, {3404, 3293},
        {3804, 3551}, {3314, 2657}, {2281, 3047}
    };
    static final String[] TIERS = {
        "pale(1)", "flickering(10)", "bright(20)", "glowing(30)", "sparkling(40)",
        "gleaming(50)", "vibrant(60)", "lustrous(70)", "elder(75)", "brilliant(80)",
        "radiant(85)", "luminous(90)", "incandescent(95)"
    };

    static String opts(String[] o) {
        if (o == null) return "null";
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < o.length; i++) sb.append(i == 0 ? "" : ", ").append(o[i]);
        return sb.append(']').toString();
    }

    static int index(String kind) {
        return kind.equals("object") ? 16 : kind.equals("npc") ? 18 : kind.equals("item") ? 19
             : kind.equals("graphic") ? 21 : kind.equals("struct") ? 22 : kind.equals("varbit") ? 14 : 20;
    }

    static int shift(int index) {
        return index == 22 ? 5 : index == 14 ? 10 : (index == 18 || index == 20) ? 7 : 8;
    }

    /** Prints the properties line an implementation would paste into its pin file. */
    static void pin(String kind, int id) {
        int index = index(kind), shift = shift(index);
        try {
            // Varbits live in index 2 archive 69 (the Native950FarmingConstructionAssets convention),
            // not in a shifted index-14 archive; every other kind uses the id>>>shift layout.
            byte[] raw = kind.equals("varbit") ? Cache.STORE.getIndexes()[2].getFile(69, id)
                       : Cache.STORE.getIndexes()[index].getFile(id >>> shift, id & ((1 << shift) - 1));
            if (raw == null) { System.out.println("PIN " + kind + "." + id + "=<absent>"); return; }
            StringBuilder hash = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256").digest(raw)) hash.append(String.format("%02x", b & 255));
            System.out.println("PIN " + kind + "." + id + "=" + hash);
        } catch (Exception e) {
            System.out.println("PIN " + kind + "." + id + "=<error " + e + ">");
        }
    }

    static void objDef(int id) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
        if (d == null) { System.out.println("OBJ " + id + " null"); return; }
        String transform = "null";
        if (d.transforms != null) {
            Map<Integer, Integer> counts = new LinkedHashMap<>();
            for (int v : d.transforms) counts.merge(v, 1, Integer::sum);
            transform = "len=" + d.transforms.length + " first=" + d.transforms[0]
                      + " fallback=" + d.transforms[d.transforms.length - 1] + " distinct=" + counts;
        }
        System.out.println("OBJ " + id + " name=" + d.name + " size=" + d.sizeX + "x" + d.sizeY
                + " options=" + opts(d.options) + " varbit=" + d.configFileId + " varp=" + d.configId
                + " transforms=" + transform);
    }

    static void npcDef(int id) {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        if (d == null) { System.out.println("NPC " + id + " null"); return; }
        System.out.println("NPC " + id + " name=" + d.name + " options=" + opts(d.menuOptions)
                + " size=" + d.size + " walk=" + d.movementCapabilities);
    }

    static void itemDef(int id) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        if (d == null || !d.loaded) { System.out.println("ITEM " + id + " missing"); return; }
        System.out.println("ITEM " + id + " name=" + d.name + " stack=" + d.isStackable()
                + " opts=" + opts(d.inventoryOptions)
                + " level2645=" + d.getCSOpcode(2645, -1) + " xp10_2697=" + d.getCSOpcode(2697, -1)
                + " cat2640=" + d.getCSOpcode(2640, -1) + " out2653=" + d.getCSOpcode(2653, -1));
    }

    public static void main(String[] args) throws Exception {
        System.setProperty("valthyron952.npcSpawns", "false");
        System.setProperty("valthyron952.npcSpawns", "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));

        System.out.println("== A. RIFT CLICKSPOT OBJECTS AND THEIR VARBIT TRANSFORM ==");
        for (int id : new int[]{2571, 2572, 2573, 2574, 16535, 66522, 87306, 87307, 89975, 90107, 93489, 93495}) objDef(id);
        VarBitDefinitions bit = VarBitDefinitions.getClientVarpBitDefinitions(52328);
        System.out.println("VARBIT 52328 baseVar=" + (bit == null ? "null" : bit.baseVar)
                + " startBit=" + (bit == null ? "-" : bit.startBit) + " endBit=" + (bit == null ? "-" : bit.endBit));

        System.out.println("== B. PLACED OBJECTS AT EACH RETAIL COLONY (within 3 tiles of the wiki rift tile) ==");
        for (int c = 0; c < COLONIES.length; c++) {
            int cx = COLONIES[c][0], cy = COLONIES[c][1];
            System.out.println("-- " + TIERS[c] + " rift tile " + cx + "," + cy);
            Set<Integer> regions = new TreeSet<>();
            for (int x = cx - 4; x <= cx + 4; x += 4) for (int y = cy - 4; y <= cy + 4; y += 4) regions.add(((x >> 6) << 8) | (y >> 6));
            for (int region : regions) {
                Collection<WorldObject> objects;
                try { Region r = World.getRegion(region, true); objects = r.getObjects().values(); }
                catch (Throwable t) { System.out.println("   region " + region + " unavailable " + t); continue; }
                if (objects == null) continue;
                for (WorldObject o : new ArrayList<>(objects)) {
                    if (Math.abs(o.getX() - cx) > 3 || Math.abs(o.getY() - cy) > 3 || o.getType() == 22) continue;
                    ObjectDefinitions d = o.getDefinitions();
                    if (d == null) continue;
                    boolean rift = d.transforms != null || (d.name != null && d.name.toLowerCase(Locale.ROOT).contains("rift"));
                    if (!rift) continue;
                    int resolved = d.transforms == null ? o.getId() : d.transforms[0];
                    ObjectDefinitions r = ObjectDefinitions.getObjectDefinitions(resolved);
                    System.out.println("   PLACED " + o.getId() + " at " + o.getX() + "," + o.getY() + "," + o.getPlane()
                            + " type=" + o.getType() + " rot=" + o.getRotation()
                            + " -> resolved " + resolved + " name=" + (r == null ? "?" : r.name)
                            + " size=" + (r == null ? "?" : r.sizeX + "x" + r.sizeY)
                            + " options=" + (r == null ? "?" : opts(r.options)));
                }
            }
        }

        System.out.println("== C. ORDINARY WISP / SPRING NPCS 18150..18195 ==");
        for (int id = 18150; id <= 18195; id++) npcDef(id);
        System.out.println("== D. ELDER TIER NPCS AND ITEMS ==");
        for (int id : new int[]{13614, 13615, 13616, 13627}) npcDef(id);
        for (int id : new int[]{31312, 31325, 31326, 31327}) itemDef(id);

        System.out.println("== E. CHRONICLE / OVERFLOW NPCS ==");
        for (int id : new int[]{18196, 18198, 18204, 18205}) npcDef(id);
        for (int id : new int[]{29293, 51489}) itemDef(id);

        System.out.println("== F. PINS THE PLAN NEEDS ==");
        for (int id : new int[]{2571, 2572, 2573, 2574, 16535, 66522, 87306, 89975, 93489, 93495}) pin("object", id);
        for (int id : new int[]{13614, 13615, 13616, 13627}) pin("npc", id);
        for (int id : new int[]{31312, 31325, 31326, 31327, 29293, 51489}) pin("item", id);
        // every cache-backed Divination weave product cited by the fourth-pass plan
        int[] products = {
            440, 442, 453, 447, 44820, 449, 451, 44822, 44824, 44826, 44828, 21778, 44830, 44832,
            1521, 1519, 1517, 1515, 1513, 1621, 1619, 1617, 1631, 6571, 56398,
            335, 359, 363, 7944, 383, 395, 15264, 389, 15270,
            12159, 12160, 12163, 55623, 55625, 55627, 55629, 55631,
            29239, 29241, 29243, 29245, 29247, 29249, 29251, 29253, 29255, 29257,
            29259, 29260, 29261, 29262, 29263, 29264, 29265, 29266, 29267, 29268,
            29269, 29271, 29273, 29275, 29277, 29279, 29281, 29283, 29285, 51490,
            29287, 29289, 29290, 29292, 31313, 31315, 31317, 31319, 31320, 31321, 31322, 31324
        };
        for (int id : products) pin("item", id);
        pin("varbit", 52328);

        System.out.println("== G. PRODUCT SANITY (level / xp / inputs already read in section F order) ==");
        for (int id : products) itemDef(id);

        System.exit(0);
    }
}
