import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import com.rs.game.World;
import com.rs.game.WorldObject;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.*;

/** Read-only audit probe for the fourth-pass Prayer audit: item/object/struct facts and scene placements. */
public class PrayerAuditProbe {
    static String sha(byte[] b) throws Exception {
        if (b == null) return "null";
        StringBuilder s = new StringBuilder();
        for (byte v : MessageDigest.getInstance("SHA-256").digest(b)) s.append(String.format("%02x", v & 255));
        return s.toString();
    }
    static byte[] file(int index, int id, int shift) { return Cache.STORE.getIndexes()[index].getFile(id >>> shift, id & ((1 << shift) - 1)); }

    public static void main(String[] args) throws Exception {
        System.setProperty("native950.spawns", "false");
        Cache.initFlatReadOnly(Paths.get(args[0]));
        String mode = args.length > 1 ? args[1] : "all";
        if (mode.equals("items") || mode.equals("all")) items();
        if (mode.equals("objects") || mode.equals("all")) objects();
        if (mode.equals("scene") || mode.equals("all")) scene();
        if (mode.equals("prayers") || mode.equals("all")) prayers();
        if (mode.equals("scene2")) scene2();
        if (mode.equals("ui")) ui();
        if (mode.equals("pins")) pins();
        System.exit(0);
    }

    static final int[] ITEMS = {526, 528, 530, 532, 534, 536, 592, 2530, 2859, 3123, 3125, 3127, 3128, 3129, 3130, 3131, 3132, 3133,
        3179, 3180, 3181, 3182, 3183, 3185, 3186, 3187, 3325,
        4255, 4256, 4257, 4258, 4259, 4260, 4261, 4262, 4263, 4264, 4265, 4266, 4267, 4268, 4269, 4270, 4271,
        4812, 4830, 4832, 4834, 4852, 4853, 4854, 4855, 5615, 6728, 6729, 6810, 6812,
        10976, 10977, 11337, 11338, 14638, 14693, 14793, 15410, 17670, 17672, 17674, 17676, 17680, 18830, 18832, 18834,
        20264, 20266, 20268, 22308, 22310, 22312, 23031, 23032, 26317, 28190, 30209, 30211, 32494, 32945, 33260, 34159,
        35004, 35006, 35008, 35010, 41058, 48001, 48075, 48169, 51841, 51858, 53935, 53936, 58711, 60333,
        4286, 1925, 1931, 4278, 4251, 52805, 32615, 18337, 25354, 19886, 19887, 19888, 27587, 27588, 27589, 27590, 27591, 34925, 9759, 9760, 10890, 2434, 3024, 3026, 3028, 3030};

    static void items() throws Exception {
        System.out.println("== ITEMS");
        for (int id : ITEMS) {
            byte[] raw = file(19, id, 8);
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            StringBuilder params = new StringBuilder();
            if (d.clientScriptData != null) {
                TreeMap<Integer, Object> sorted = new TreeMap<>();
                for (Map.Entry<Integer, Object> e : d.clientScriptData.entrySet()) sorted.put(e.getKey(), e.getValue());
                for (Map.Entry<Integer, Object> e : sorted.entrySet()) params.append(e.getKey()).append('=').append(e.getValue()).append(' ');
            }
            System.out.println("ITEM " + id + " | " + d.name + " | opts=" + Arrays.toString(d.inventoryOptions) + " | stack=" + d.isStackable()
                + " | cert=" + d.certTemplateId + " lend=" + d.lendTemplateId + " bind=" + d.bindTemplateId + " shard=" + d.shardTemplateId
                + " | members=" + d.isMembersOnly() + " | sha=" + sha(raw) + " | params: " + params);
        }
    }

    static void objects() throws Exception {
        System.out.println("== OBJECTS");
        Set<String> names = new HashSet<>(Arrays.asList("altar", "chaos altar", "ectofuntus", "pool of slime", "bone grinder", "bin", "hopper",
            "incense burner", "loader", "gilded altar", "marble altar", "oak altar", "teak altar", "cloth altar", "mahogany altar", "limestone altar",
            "altar of zaros", "altar of guthix", "altar of war", "elven grimoire", "war's grimoire", "trapdoor", "weathered wall", "chapel burner", "altar of nature"));
        for (String line : Files.readAllLines(Paths.get("C:/Users/developer/Desktop/950RevTest/dumps/objects.txt"), StandardCharsets.UTF_8)) {
            String[] cols = line.split("\t");
            if (cols.length < 2 || !cols[0].matches("[0-9]+")) continue;
            if (!names.contains(cols[1].toLowerCase(Locale.ROOT))) continue;
            int id = Integer.parseInt(cols[0]);
            if (cols[1].equalsIgnoreCase("trapdoor") || cols[1].equalsIgnoreCase("hopper") || cols[1].equalsIgnoreCase("bin")) {
                if (id != 11162 && id != 11164 && id != 5268 && id != 5264 && id != 100085) continue;
            }
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
            if (!d.loaded) continue;
            StringBuilder params = new StringBuilder();
            System.out.println("OBJ " + id + " | " + d.name + " | opts=" + Arrays.toString(d.options) + " | size=" + d.sizeX + "x" + d.sizeY
                + " | transforms=" + (d.transforms == null ? "none" : Arrays.toString(d.transforms)) + " | type10sha=" + sha(file(16, id, 8)) + " " + params);
        }
    }

    static void scene() throws Exception {
        System.out.println("== SCENE");
        int[][] areas = {
            {3240, 3200, 3250, 3212, 0, 0}, // Lumbridge church
            {3248, 3480, 3258, 3492, 0, 0}, // Varrock church
            {3204, 3490, 3212, 3498, 1, 1}, // Varrock palace
            {3047, 3494, 3056, 3502, 1, 1}, // Edgeville monastery
            {2978, 3340, 2986, 3350, 2, 2}, // Falador White Knights castle
            {2600, 3204, 2610, 3212, 0, 0}, // Ardougne monastery
            {2690, 3458, 2698, 3466, 0, 0}, // Seers' Village
            {2745, 3492, 2753, 3500, 1, 1}, // Camelot
            {2524, 3283, 2532, 3291, 0, 0}, // West Ardougne
            {2610, 3303, 2618, 3311, 0, 0}, // East Ardougne
            {2991, 3173, 2999, 3181, 0, 0}, // Port Sarim
            {2912, 3509, 2920, 3517, 1, 1}, // Heroes' Guild
            {2926, 3560, 2934, 3568, 0, 0}, // Burthorpe chapel
            {3448, 3159, 3456, 3167, 0, 0}, // Citharede abbey
            {2849, 3344, 2857, 3352, 0, 0}, // Entrana
            {3326, 3555, 3336, 3566, 0, 0}, // Fort Forinthry chapel
            {2724, 3278, 2732, 3286, 0, 0}, // Witchaven
            {2917, 3477, 2925, 3485, 0, 0}, // Taverley Altar of Guthix
            {3409, 3481, 3417, 3489, 0, 0}, // Paterdomus
            {3255, 3377, 3263, 3385, 0, 0}, // Varrock chaos altar
            {3234, 3603, 3244, 3613, 0, 0}, // Wilderness chaos temple
            {2942, 3815, 2952, 3825, 0, 0}, // Chaos temple hut
            {3175, 5700, 3187, 5710, 0, 0}, // Senntisten altar of Zaros
            {3125, 2795, 3135, 2803, 0, 0}, // Menaphos worker altar
            {3308, 2724, 3318, 2734, 0, 0}, // Sophanem
            {2185, 3450, 2193, 3460, 1, 1}, // Hefin altar
            {2180, 3277, 2188, 3285, 1, 1}, // Iorwerth altar
            {2352, 3167, 2360, 3175, 1, 1}, // Lletya
            {2236, 3346, 2244, 3354, 0, 0}, // Elven grimoire
            {2918, 3477, 2925, 3485, 0, 0}, // Altar of War (shares coordinates on wiki)
            {3640, 3500, 3680, 3535, 0, 1}, // Ectofuntus temple
            {3650, 9880, 3700, 9930, 0, 3}, // Ectofuntus basement / slime pool
        };
        for (int[] a : areas) {
            Set<Integer> regions = new LinkedHashSet<>();
            for (int x = a[0]; x <= a[2]; x += 8) for (int y = a[1]; y <= a[3]; y += 8) regions.add(((x >> 6) << 8) | (y >> 6));
            regions.add(((a[2] >> 6) << 8) | (a[3] >> 6));
            List<WorldObject> objects = new ArrayList<>();
            for (int region : regions) {
                try { objects.addAll(World.getRegion(region, true).getObjects().values()); } catch (Throwable t) { System.out.println("REGION " + region + " failed " + t); }
            }
            objects.sort(Comparator.comparingInt(WorldObject::getId).thenComparingInt(WorldObject::getX).thenComparingInt(WorldObject::getY));
            for (WorldObject o : objects) {
                if (o.getX() < a[0] || o.getX() > a[2] || o.getY() < a[1] || o.getY() > a[3] || o.getPlane() < a[4] || o.getPlane() > a[5]) continue;
                String n = o.getDefinitions().name == null ? "" : o.getDefinitions().name.toLowerCase(Locale.ROOT);
                if (!n.matches(".*(altar|ectofuntus|slime|grinder|\\bbin\\b|hopper|trapdoor|burner|grimoire|weathered wall|statue|coffin|ladder|stair).*")) continue;
                System.out.println("SCENE " + o.getId() + " " + o.getX() + "," + o.getY() + "," + o.getPlane() + " type=" + o.getType() + " rot=" + o.getRotation()
                    + " size=" + o.getDefinitions().sizeX + "x" + o.getDefinitions().sizeY + " " + o.getDefinitions().name + " " + Arrays.toString(o.getDefinitions().options));
            }
        }
    }

    static void scene2() throws Exception {
        System.out.println("== SCENE2");
        int[][] areas = {
            {3236, 3196, 3256, 3216, 0, 1}, // Lumbridge church
            {2970, 3335, 2995, 3355, 0, 3}, // Falador castle
            {3316, 3550, 3340, 3572, 0, 1}, // Fort Forinthry chapel
            {2910, 3470, 2932, 3492, 0, 0}, // Taverley Altar of Guthix
            {2845, 3340, 2862, 3356, 0, 1}, // Entrana
            {2230, 3340, 2250, 3360, 0, 1}, // Elven grimoire
            {3280, 10120, 3320, 10160, 0, 0}, // War's Retreat guess
            {2938, 3465, 2955, 3482, 0, 0}, // Captured Temple chaos altar
            {2940, 3810, 2955, 3828, 0, 0}, // Chaos temple hut wider
        };
        for (int[] a : areas) {
            Set<Integer> regions = new LinkedHashSet<>();
            for (int x = a[0]; x <= a[2]; x += 8) for (int y = a[1]; y <= a[3]; y += 8) regions.add(((x >> 6) << 8) | (y >> 6));
            regions.add(((a[2] >> 6) << 8) | (a[3] >> 6));
            List<WorldObject> objects = new ArrayList<>();
            for (int region : regions) {
                try { objects.addAll(World.getRegion(region, true).getObjects().values()); } catch (Throwable t) { System.out.println("REGION " + region + " failed " + t); }
            }
            objects.sort(Comparator.comparingInt(WorldObject::getId).thenComparingInt(WorldObject::getX).thenComparingInt(WorldObject::getY));
            System.out.println("AREA " + Arrays.toString(a) + " objects=" + objects.size());
            for (WorldObject o : objects) {
                if (o.getX() < a[0] || o.getX() > a[2] || o.getY() < a[1] || o.getY() > a[3] || o.getPlane() < a[4] || o.getPlane() > a[5]) continue;
                ObjectDefinitions d = o.getDefinitions();
                String n = d.name == null ? "null" : d.name;
                boolean interesting = n.toLowerCase(Locale.ROOT).matches(".*(altar|grimoire|burner|chapel|statue|shrine).*") || d.transforms != null;
                if (!interesting) continue;
                System.out.println("SCENE2 " + o.getId() + " " + o.getX() + "," + o.getY() + "," + o.getPlane() + " type=" + o.getType() + " rot=" + o.getRotation()
                    + " size=" + d.sizeX + "x" + d.sizeY + " " + n + " " + Arrays.toString(d.options) + (d.transforms == null ? "" : " transforms=" + Arrays.toString(d.transforms) + " varbit=" + d.configFileId + " varp=" + d.configId));
            }
        }
    }
    static void ui() throws Exception {
        System.out.println("== UI");
        com.rs.cache.filestore.store.Index index = Cache.STORE.getIndexes()[3];
        System.out.println("interfaces lastArchive=" + index.getLastArchiveId());
        for (int id : new int[]{1458, 1457, 1430, 1505, 1890}) {
            try { System.out.println("iface " + id + " valid=" + index.archiveExists(id) + " files=" + index.getLastFileId(id) + " file0sha=" + sha(index.getFile(id, 0))); } catch (Throwable t) { System.out.println("iface " + id + " error " + t); }
            try {
                com.rs.cache.loaders.IComponentDefinitions[] comps = com.rs.cache.loaders.IComponentDefinitions.getInterface(id);
                if (comps == null) { System.out.println("  no components"); continue; }
                for (com.rs.cache.loaders.IComponentDefinitions c : comps) {
                    if (c == null) continue;
                    boolean interesting = (c.varpTransmitList != null && c.varpTransmitList.length > 0) || (c.onLoadHook != null && c.onLoadHook.length > 0) || (c.text != null && !c.text.isEmpty());
                    if (!interesting) continue;
                    System.out.println("  comp " + (c.id & 0xffff) + " type=" + c.type + " text=" + (c.text == null ? "" : c.text.replace((char)10, (char)32)) + " varps=" + Arrays.toString(c.varpTransmitList)
                        + " onLoad=" + Arrays.toString(c.onLoadHook) + " onVarp=" + Arrays.toString(c.onVarpTransmitHook));
                }
            } catch (Throwable t) { System.out.println("  components error " + t); }
        }
        for (int vb : new int[]{48412, 15809, 13376, 11915, 52503, 16736, 16789, 34890, 34891, 34892, 11105, 11319, 2369, 38915, 45684}) {
            try { com.rs.cache.loaders.VarBitDefinitions v = com.rs.cache.loaders.VarBitDefinitions.getClientVarpBitDefinitions(vb); System.out.println("varbit " + vb + " baseVar=" + v.baseVar + " bits=" + v.startBit + ".." + v.endBit + " sha=" + sha(file(14, vb, 10))); } catch (Throwable t) { System.out.println("varbit " + vb + " error " + t); }
        }
    }
    static void pins() throws Exception {
        System.out.println("== PINS");
        int[] items = {526, 528, 530, 532, 534, 536, 2859, 3123, 3125, 3127, 3130, 3133, 3179, 3180, 3181, 3182, 3183, 3185, 3186, 3187,
            4812, 4830, 4832, 4834, 6729, 6812, 10976, 10977, 14793, 15410, 18832, 20264, 20266, 20268, 30209, 33260, 34159, 35008, 35010, 48075, 51858, 60333,
            4255, 4256, 4257, 4258, 4259, 4260, 4261, 4262, 4263, 4264, 4265, 4266, 4267, 4268, 4269, 4270, 4271, 4852, 4853, 4854, 4855, 5615, 6728, 6810, 18834, 30211, 35004, 35006, 48169, 51841,
            4286, 4278, 52805, 52804};
        for (int id : items) System.out.println("item." + id + "=" + sha(file(19, id, 8)) + "  # " + ItemDefinitions.getItemDefinitions(id).name);
        int[] objects = {409, 2640, 24343, 19145, 34616, 39842, 86344, 66822, 63207, 18254, 102033, 107738, 20377, 94047, 93069, 8749, 36972, 118321, 35400, 67369, 67372, 10638, 127764,
            61, 122374, 78228, 5282, 11162, 11163, 11164, 17119, 5267, 5268, 5262, 5263, 5264, 9307, 9308, 47120, 114748, 124893, 124844, 114831, 112124};
        for (int id : objects) System.out.println("object." + id + "=" + sha(file(16, id, 8)) + "  # " + ObjectDefinitions.getObjectDefinitions(id).name + " " + Arrays.toString(ObjectDefinitions.getObjectDefinitions(id).options));
        for (int id : new int[]{827, 445, 896, 645, 1651, 1649, 1648, 1650, 4471, 828}) System.out.println("sequence." + id + "=" + sha(file(20, id, 7)));
        for (int id : new int[]{624, 40, 47, 56}) System.out.println("graphic." + id + "=" + sha(file(21, id, 8)));
        for (int id : new int[]{48412, 15809, 13376, 11915, 52503, 16736, 16789}) System.out.println("varbit." + id + "=" + sha(Cache.STORE.getIndexes()[2].getFile(69, id)));
        for (int id : new int[]{6759, 6760}) System.out.println("enum." + id + "=" + sha(file(17, id, 8)));
        for (int id : new int[]{1686, 1684, 1694, 801}) System.out.println("npc." + id + "=" + sha(file(18, id, 7)));
    }
    static void prayers() throws Exception {
        System.out.println("== PRAYERS");
        for (int enumId : new int[]{6759, 6760}) {
            ClientScriptMap map = ClientScriptMap.getMap(enumId);
            System.out.println("ENUM " + enumId + " size=" + map.getSize() + " sha=" + sha(file(17, enumId, 8)));
            TreeMap<Long, Object> sorted = new TreeMap<>(map.getValues());
            for (Map.Entry<Long, Object> e : sorted.entrySet()) {
                int struct = ((Number) e.getValue()).intValue();
                dumpStruct("  slot " + e.getKey(), struct, 0);
            }
        }
    }
    static void dumpStruct(String label, int struct, int depth) throws Exception {
        RS3GeneralRequirementMap m = RS3GeneralRequirementMap.getMap(struct);
        TreeMap<Long, Object> p = new TreeMap<>(m.getValues());
        StringBuilder s = new StringBuilder();
        for (Map.Entry<Long, Object> e : p.entrySet()) s.append(e.getKey()).append('=').append(String.valueOf(e.getValue()).replace('\n', ' ')).append(" | ");
        System.out.println(label + " struct " + struct + " sha=" + sha(file(22, struct, 5)) + " :: " + s);
        if (depth < 1 && m.getIntValue(2961) == 1) {
            for (long k : new long[]{2964, 2966, 2968}) { int sub = m.getIntValue(k); if (sub > 0) dumpStruct("    tier(" + k + ")", sub, depth + 1); }
        }
    }
}
