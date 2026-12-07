import com.rs.cache.Cache;
import com.rs.cache.loaders.AnimationDefinitions;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.filestore.store.Index;
import com.rs.game.Region;
import com.rs.game.WorldObject;
import com.rs.utils.Utils;
import java.io.BufferedReader;
import java.io.FileReader;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.*;

/** Read-only 950 cache audit probe for Woodcutting: object params, map placements, item params, sequences, hashes. */
public class WoodcuttingAuditProbe {
    static final String DUMPS = "C:\\Users\\developer\\Desktop\\950RevTest\\dumps\\";
    static String sha(int index, int id, int shift) {
        try {
            byte[] b = Cache.STORE.getIndexes()[index].getFile(id >>> shift, id & ((1 << shift) - 1));
            if (b == null) return "MISSING";
            StringBuilder hex = new StringBuilder();
            for (byte x : MessageDigest.getInstance("SHA-256").digest(b)) hex.append(String.format("%02x", x & 255));
            return hex.toString();
        } catch (Exception e) { return "ERR:" + e; }
    }
    static String shaFile(int index, int archive, int file) {
        try {
            byte[] b = Cache.STORE.getIndexes()[index].getFile(archive, file);
            if (b == null) return "MISSING";
            StringBuilder hex = new StringBuilder();
            for (byte x : MessageDigest.getInstance("SHA-256").digest(b)) hex.append(String.format("%02x", x & 255));
            return hex.toString();
        } catch (Exception e) { return "ERR:" + e; }
    }
    static boolean chopOption(String[] options) {
        if (options == null) return false;
        for (String o : options) if (o != null && (o.equalsIgnoreCase("Chop down") || o.equalsIgnoreCase("Chop") || o.equalsIgnoreCase("Cut down") || o.equalsIgnoreCase("Cut"))) return true;
        return false;
    }
    static String opts(String[] o) { return o == null ? "null" : Arrays.toString(o); }
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        String mode = args.length > 1 ? args[1] : "all";
        if (mode.equals("all") || mode.equals("objects")) objects();
        if (mode.equals("all") || mode.equals("map")) map();
        if (mode.equals("all") || mode.equals("items")) items();
        if (mode.equals("all") || mode.equals("seq")) sequences();
        if (mode.equals("all") || mode.equals("transforms")) transforms();
        if (mode.equals("varbit")) { for (int i = 2; i < args.length; i++) { int id = Integer.parseInt(args[i]);
            com.rs.cache.loaders.VarBitDefinitions v = com.rs.cache.loaders.VarBitDefinitions.getClientVarpBitDefinitions(id);
            System.out.println("VARBIT|" + id + "|baseVar=" + v.baseVar + "|startBit=" + v.startBit + "|endBit=" + v.endBit + "|" + shaFile(2, 69, id) + "|varp-sha=" + shaFile(2, 60, v.baseVar)); } }
        if (mode.equals("mapmain")) mapMain(args);
        if (mode.equals("obj")) { for (int i = 2; i < args.length; i++) { int id = Integer.parseInt(args[i]); LocTypeProbe d = LocTypeProbe.getLocTypeProbe(id);
            System.out.println("OBJ|" + id + "|" + d.name + "|" + opts(d.options) + "|" + d.sizeX + "|" + d.sizeY + "|" + (d.transforms == null ? "null" : Arrays.toString(d.transforms)) + "|" + d.configFileId + "|" + d.configId + "|" + d.clipType + "|" + (d.params == null ? "{}" : d.params) + "|" + sha(16, id, 8)); } }
        if (mode.equals("item")) { int[] ids = new int[args.length - 2]; for (int i = 2; i < args.length; i++) ids[i - 2] = Integer.parseInt(args[i]); items(ids); }
        System.out.println("PROBE DONE");
    }
    static List<int[]> objectIds() throws Exception {
        List<int[]> ids = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(new FileReader(DUMPS + "objects.txt"))) {
            String line;
            while ((line = r.readLine()) != null) {
                String[] p = line.split("\t");
                if (p.length < 2) continue;
                try { ids.add(new int[]{Integer.parseInt(p[0])}); } catch (NumberFormatException e) { }
            }
        }
        return ids;
    }
    /** Every object definition with a Chop/Cut style option, plus every stump, with params. */
    static void objects() throws Exception {
        System.out.println("=== OBJECTS (id|name|options|sizeX|sizeY|transforms|varbit|varp|clipType|params|sha)");
        int n = 0;
        for (int[] e : objectIds()) {
            int id = e[0];
            LocTypeProbe d;
            try { d = LocTypeProbe.getLocTypeProbe(id); } catch (RuntimeException ex) { continue; }
            String name = d.name == null ? "" : d.name.toLowerCase(Locale.ROOT);
            boolean chop = chopOption(d.options);
            boolean stump = name.contains("stump");
            boolean treeName = name.matches(".*(tree|oak|willow|maple|teak|mahogany|yew|magic|elder|acadia|pine|eucalyptus|ivy|bamboo|hollow|achey|evergreen|blisterwood|bloodwood|crystal tree|jungle).*");
            if (!(chop || stump || (treeName && d.transforms != null))) continue;
            n++;
            System.out.println("OBJ|" + id + "|" + d.name + "|" + opts(d.options) + "|" + d.sizeX + "|" + d.sizeY + "|"
                    + (d.transforms == null ? "null" : Arrays.toString(d.transforms)) + "|" + d.configFileId + "|" + d.configId
                    + "|" + d.clipType + "|" + (d.params == null ? "{}" : d.params) + "|" + sha(16, id, 8));
        }
        System.out.println("=== OBJECTS COUNT " + n);
    }
    /** Scan every shipped map square for placed objects that carry a Chop/Cut option (or are stumps). */
    static void map() throws Exception {
        System.out.println("=== MAP (id|name|placements|types|sample coords x,y,plane,type,rot)");
        Index index = Cache.STORE.getIndexes()[5];
        Map<Integer, int[]> counts = new TreeMap<>();
        Map<Integer, List<String>> samples = new TreeMap<>();
        Map<Integer, Set<Integer>> types = new TreeMap<>();
        int squares = 0, failed = 0;
        for (int rx = 0; rx < 256; rx++) for (int ry = 0; ry < 256; ry++) {
            int archive = Utils.getMapArchiveId(rx, ry);
            boolean hasObjects = index.fileExists(archive, 0), hasSettings = index.fileExists(archive, 3);
            if (!hasObjects || !hasSettings) continue;
            squares++;
            int regionId = (rx << 8) | ry;
            Region region = new Region(regionId);
            try { region.loadRegionMap(); } catch (Throwable t) { failed++; System.out.println("MAPFAIL|" + regionId + "|" + t); continue; }
            if (region.getObjects() == null) continue;
            for (WorldObject o : region.getObjects().values()) {
                LocTypeProbe d;
                try { d = LocTypeProbe.getLocTypeProbe(o.getId()); } catch (RuntimeException ex) { continue; }
                String name = d.name == null ? "" : d.name.toLowerCase(Locale.ROOT);
                if (!chopFamily(d) && !name.contains("stump")) continue;
                counts.computeIfAbsent(o.getId(), k -> new int[1])[0]++;
                types.computeIfAbsent(o.getId(), k -> new TreeSet<>()).add(o.getType());
                List<String> s = samples.computeIfAbsent(o.getId(), k -> new ArrayList<>());
                if (s.size() < 4) s.add(o.getX() + "," + o.getY() + "," + o.getPlane() + "," + o.getType() + "," + o.getRotation());
            }
        }
        for (Map.Entry<Integer, int[]> e : counts.entrySet()) {
            LocTypeProbe d = LocTypeProbe.getLocTypeProbe(e.getKey());
            System.out.println("MAP|" + e.getKey() + "|" + d.name + "|" + e.getValue()[0] + "|" + types.get(e.getKey()) + "|" + samples.get(e.getKey()));
        }
        System.out.println("=== MAP squares scanned " + squares + " failed " + failed);
    }
    /** True when the definition itself or any of its transform children carries a chop option. */
    static boolean chopFamily(LocTypeProbe d) {
        if (chopOption(d.options)) return true;
        if (d.transforms == null) return false;
        for (int t : d.transforms) {
            if (t < 0) continue;
            try { if (chopOption(LocTypeProbe.getLocTypeProbe(t).options)) return true; } catch (RuntimeException ignored) { }
        }
        return false;
    }
    static void transforms() throws Exception {
        System.out.println("=== TRANSFORM PARENTS (id|name|options|size|varbit|varp|children id:name:chop)");
        for (int[] e : objectIds()) {
            int id = e[0];
            LocTypeProbe d;
            try { d = LocTypeProbe.getLocTypeProbe(id); } catch (RuntimeException ex) { continue; }
            if (d.transforms == null || chopOption(d.options)) continue;
            StringBuilder kids = new StringBuilder(); boolean any = false;
            for (int t : d.transforms) {
                if (t < 0) { kids.append("-1 "); continue; }
                LocTypeProbe c; try { c = LocTypeProbe.getLocTypeProbe(t); } catch (RuntimeException ex) { kids.append(t).append(":? "); continue; }
                boolean chop = chopOption(c.options); any |= chop;
                kids.append(t).append(':').append(c.name).append(':').append(chop ? "CHOP" : "-").append(' ');
            }
            if (!any) continue;
            System.out.println("TRP|" + id + "|" + d.name + "|" + opts(d.options) + "|" + d.sizeX + "x" + d.sizeY + "|" + d.configFileId + "|" + d.configId + "|" + kids);
        }
    }
    /** Sample placements on the main surface (x 2000-3700, y 2700-3900) for the listed ids. */
    static void mapMain(String[] args) throws Exception {
        Set<Integer> want = new TreeSet<>(); for (int i = 2; i < args.length; i++) want.add(Integer.parseInt(args[i]));
        Index index = Cache.STORE.getIndexes()[5];
        Map<Integer, List<String>> samples = new TreeMap<>(); Map<Integer, int[]> counts = new TreeMap<>();
        for (int rx = 31; rx < 58; rx++) for (int ry = 42; ry < 61; ry++) {
            int archive = Utils.getMapArchiveId(rx, ry);
            if (!index.fileExists(archive, 0) || !index.fileExists(archive, 3)) continue;
            Region region = new Region((rx << 8) | ry);
            try { region.loadRegionMap(); } catch (Throwable t) { continue; }
            if (region.getObjects() == null) continue;
            for (WorldObject o : region.getObjects().values()) {
                if (!want.contains(o.getId())) continue;
                counts.computeIfAbsent(o.getId(), k -> new int[1])[0]++;
                List<String> l = samples.computeIfAbsent(o.getId(), k -> new ArrayList<>());
                if (l.size() < 5) l.add(o.getX() + "," + o.getY() + "," + o.getPlane() + ",t" + o.getType() + ",r" + o.getRotation());
            }
        }
        for (int id : want) System.out.println("MAIN|" + id + "|" + LocTypeProbe.getLocTypeProbe(id).name + "|" + (counts.containsKey(id) ? counts.get(id)[0] : 0) + "|" + samples.get(id));
    }
    static final int[] ITEMS = {
        1351,1349,1353,1361,1355,1357,1359,6739,13661,32645,58073,58075,58077,54890,58079,58244,58081,58247,21340,10491,14108,14100,29663,29655,4415,4444,15298,
        1511,1521,1519,6333,1517,40285,10810,12581,6332,1515,1513,29556,2862,3239,37770,37771,58250,21600,24121,13567,15289,15290,47942,
        5070,5071,5072,5073,5074,5075,5076,5077,5078,6693,7413,11964,11966,54872,54874,54876,54878,54880,54882,54884,58241,
        54895,54897,54899,54901,54903,54905,54907,54909,54911,54913,58253,
        54915,54916,54917,54918,54919,54920,54921,54922,54923,54924,58255,
        31595,31596,31597,31598,40995,590
    };
    static void items() { items(ITEMS); }
    static void items(int[] ids) {
        System.out.println("=== ITEMS (id|name|stackable|equipSlot|invOptions|params|sha)");
        for (int id : ids) {
            ItemDefinitions d;
            try { d = ItemDefinitions.decodeStrict947(id, Cache.STORE.getIndexes()[19].getFile(id >>> 8, id & 255), null); }
            catch (RuntimeException ex) { System.out.println("ITEM|" + id + "|DECODE-FAIL " + ex); continue; }
            if (d == null) { System.out.println("ITEM|" + id + "|NULL"); continue; }
            Map<Integer, Object> params = d.clientScriptData == null ? Collections.<Integer, Object>emptyMap() : new TreeMap<>(d.clientScriptData);
            System.out.println("ITEM|" + id + "|" + d.getName() + "|" + d.isStackable() + "|" + d.getEquipSlot() + "|" + opts(d.inventoryOptions)
                    + "|" + params + "|" + sha(19, id, 8));
        }
    }
    static void sequences() {
        System.out.println("=== SEQUENCES (id|emoteTimeMs|leftHandItem|rightHandItem|sha)");
        Set<Integer> seqs = new TreeSet<>();
        int[] hatchets = {1351,1349,1353,1361,1355,1357,1359,6739,13661,32645,58073,58075,58077,54890,58079,58244,58081,58247,21340,10491,14108};
        for (int id : hatchets) {
            ItemDefinitions d = ItemDefinitions.decodeStrict947(id, Cache.STORE.getIndexes()[19].getFile(id >>> 8, id & 255), null);
            if (d == null || d.clientScriptData == null) continue;
            for (Map.Entry<Integer, Object> e : d.clientScriptData.entrySet()) {
                if (!(e.getValue() instanceof Integer)) continue;
                int v = (Integer) e.getValue();
                if (v > 0 && v < 60000) {
                    try {
                        AnimationDefinitions a = AnimationDefinitions.getAnimationDefinitions(v);
                        if (a != null && (a.leftHandItem == id || a.rightHandItem == id)) { seqs.add(v); System.out.println("HATCHET-SEQ|" + id + "|param " + e.getKey() + "|" + v); }
                    } catch (RuntimeException ignored) { }
                }
            }
        }
        for (int s : seqs) {
            AnimationDefinitions a = AnimationDefinitions.getAnimationDefinitions(s);
            System.out.println("SEQ|" + s + "|" + a.getEmoteTime() + "|" + a.leftHandItem + "|" + a.rightHandItem + "|" + sha(20, s, 7));
        }
    }
}
