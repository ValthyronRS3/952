import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import java.nio.file.Paths;
import java.util.*;

/**
 * Supplementary fourth-pass Archaeology audit probe. Fills the gaps left by
 * ArchaeologyCacheProbe: hotspot names the module table does not list, object
 * parameters on hotspot/support scenery, the soil "Uncover" covers, material
 * cache -> material mapping, and the collector/qualification NPCs.
 *
 * args: <cache>
 * Read-only: no server, no listener, no account file, no cache write.
 */
public final class ArchaeologyGapProbe {
    static final int MAX_OBJECT = 140252, MAX_ITEM = 63740, MAX_NPC = 32000;

    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        unresolvedHotspots();
        hotspotParams();
        soilCovers();
        supportScenery();
        collectors();
        soilAndConsumables();
        hotspotStructs();
    }

    static ObjectDefinitions obj(int id) {
        try { ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id); return d != null && d.loaded ? d : null; }
        catch (Throwable t) { return null; }
    }
    static ItemDefinitions item(int id) {
        try { ItemDefinitions d = ItemDefinitions.getItemDefinitions(id); return d != null && d.loaded ? d : null; }
        catch (Throwable t) { return null; }
    }
    static String opts(String[] o) { return o == null ? "-" : Arrays.toString(o).replace('\t', ' '); }

    /** This engine's ObjectDefinitions carries no client-script parameter table at all. */
    static String objParams(ObjectDefinitions d) {
        return "no-object-params-in-engine";
    }
    static String itemParams(ItemDefinitions d) {
        StringBuilder b = new StringBuilder();
        for (int p = 2640; p <= 2700; p++) {
            int v = d.getCSOpcode(p, Integer.MIN_VALUE);
            if (v != Integer.MIN_VALUE) b.append(b.length() == 0 ? "" : " ").append(p).append('=').append(v);
        }
        for (int p : new int[]{770, 771, 2940, 4084}) {
            int v = d.getCSOpcode(p, Integer.MIN_VALUE);
            if (v != Integer.MIN_VALUE) b.append(b.length() == 0 ? "" : " ").append(p).append('=').append(v);
        }
        return b.length() == 0 ? "-" : b.toString();
    }

    static final String[] MISSING = {
        "Centurion remains", "Mystery remains", "Fort debris", "Forum entrance", "Barricade",
        "Runic debris", "Standing stone debris", "Blood altar", "Legionary remains",
        "Dragonkin remains", "Orthen rubble", "Lunar wheel debris", "Arbour rubble",
        "Weaver's hut debris", "Shrine debris", "Cauldron debris"
    };

    static void unresolvedHotspots() {
        System.out.println("### SECTION unresolved-hotspots: names the module table omits or that map to several ids");
        System.out.println("name\tid\toptions\tsize\tparams");
        Set<String> want = new HashSet<String>(Arrays.asList(MISSING));
        for (int id = 0; id <= MAX_OBJECT; id++) {
            ObjectDefinitions d = obj(id);
            if (d == null || d.name == null || !want.contains(d.name)) continue;
            System.out.println(d.name + "\t" + id + "\t" + opts(d.options) + "\t" + d.sizeX + "x" + d.sizeY + "\t" + objParams(d));
        }
    }

    /** Do 950 hotspot objects carry a level/XP param the server could read? */
    static void hotspotParams() {
        System.out.println();
        System.out.println("### SECTION hotspot-object-params: every Excavate-option object with any CS param");
        System.out.println("id\tname\tparams");
        int withParams = 0, total = 0;
        for (int id = 0; id <= MAX_OBJECT; id++) {
            ObjectDefinitions d = obj(id);
            if (d == null || d.options == null) continue;
            boolean exc = false;
            for (String o : d.options) if ("Excavate".equals(o)) exc = true;
            if (!exc) continue;
            total++;
            String p = objParams(d);
            if (!"-".equals(p)) { withParams++; System.out.println(id + "\t" + d.name + "\t" + p); }
        }
        System.out.println("# excavate-objects=" + total + " with-any-probed-param=" + withParams);
    }

    static void soilCovers() {
        System.out.println();
        System.out.println("### SECTION soil-covers: objects whose first option is Uncover (undiscovered hotspot covers)");
        System.out.println("id\tname\toptions\tsize\tparams");
        for (int id = 0; id <= MAX_OBJECT; id++) {
            ObjectDefinitions d = obj(id);
            if (d == null || d.options == null) continue;
            boolean unc = false;
            for (String o : d.options) if ("Uncover".equals(o)) unc = true;
            if (!unc) continue;
            System.out.println(id + "\t" + d.name + "\t" + opts(d.options) + "\t" + d.sizeX + "x" + d.sizeY + "\t" + objParams(d));
        }
    }

    static void supportScenery() {
        System.out.println();
        System.out.println("### SECTION support-scenery: workbench, storage, screening, donation, map, caches, guild");
        System.out.println("id\tname\toptions\tsize\tparams");
        String[] names = {"Archaeologist's workbench", "Material storage container", "Screening station",
                          "Museum donation bin", "Dig sites map", "Mysterious monolith", "Research bench",
                          "Collectors' hall", "Auto-screener", "Soil box", "Tetracompass", "Chronotes",
                          "Travelling merchant", "Traveller's station", "Ancient casket"};
        Set<String> want = new HashSet<String>(Arrays.asList(names));
        for (int id = 0; id <= MAX_OBJECT; id++) {
            ObjectDefinitions d = obj(id);
            if (d == null || d.name == null) continue;
            boolean hit = want.contains(d.name) || d.name.startsWith("Material cache (");
            if (!hit) continue;
            if (d.name.startsWith("Material cache (") && (d.options == null || d.options[0] == null)) continue;
            System.out.println(id + "\t" + d.name + "\t" + opts(d.options) + "\t" + d.sizeX + "x" + d.sizeY + "\t" + objParams(d));
        }
    }

    static void collectors() {
        System.out.println();
        System.out.println("### SECTION collector-npcs: NPCs whose options mention collection/qualification/research/chronote");
        System.out.println("id\tname\toptions");
        for (int id = 0; id <= MAX_NPC; id++) {
            NPCDefinitions d;
            try { d = NPCDefinitions.getNPCDefinitions(id); } catch (Throwable t) { continue; }
            if (d == null || d.name == null || d.menuOptions == null) continue;
            String o = Arrays.toString(d.menuOptions);
            String lower = o.toLowerCase(Locale.ROOT);
            if (lower.contains("collection") || lower.contains("qualification") || lower.contains("research")
                    || lower.contains("chronote") || lower.contains("hand-in") || lower.contains("donate")
                    || lower.contains("artefact") || lower.contains("excavat")) {
                System.out.println(id + "\t" + d.name + "\t" + o.replace('\t', ' '));
            }
        }
    }

    /**
     * Does the 950 cache hold a struct (index 22) describing each hotspot -- object id plus
     * level/XP -- the way item production params describe restorations? Scan for structs whose
     * integer values include a known hotspot object id.
     */
    static void hotspotStructs() {
        System.out.println();
        System.out.println("### SECTION hotspot-structs: index-22 structs whose values include a hotspot object id");
        System.out.println("struct	values");
        Set<Integer> hotspotIds = new HashSet<Integer>();
        for (int id = 0; id <= MAX_OBJECT; id++) {
            ObjectDefinitions d = obj(id);
            if (d == null || d.options == null) continue;
            for (String o : d.options) if ("Excavate".equals(o)) hotspotIds.add(id);
        }
        System.out.println("# scanning for " + hotspotIds.size() + " hotspot/cache object ids");
        int hits = 0, scanned = 0;
        for (int s = 0; s < 60000; s++) {
            com.rs.cache.loaders.rs3.RS3GeneralRequirementMap m;
            try { m = com.rs.cache.loaders.rs3.RS3GeneralRequirementMap.getMap(s); } catch (Throwable t) { continue; }
            if (m == null || m.getValues() == null || m.getValues().isEmpty()) continue;
            scanned++;
            boolean hit = false;
            for (Object v : m.getValues().values()) if (v instanceof Integer && hotspotIds.contains(v)) hit = true;
            if (!hit) continue;
            hits++;
            StringBuilder b = new StringBuilder();
            List<Long> keys = new ArrayList<Long>(m.getValues().keySet());
            Collections.sort(keys);
            for (Long k : keys) b.append(b.length() == 0 ? "" : " ").append(k).append('=').append(m.getValues().get(k));
            System.out.println(s + "	" + b);
            if (hits > 400) { System.out.println("# truncated at 400 struct hits"); break; }
        }
        System.out.println("# non-empty structs scanned=" + scanned + " hits=" + hits);
    }

    static void soilAndConsumables() {
        System.out.println();
        System.out.println("### SECTION soil-items-and-consumables: soils, chronotes, screening consumables, sash brush");
        System.out.println("id\tname\tstack\tinvOptions\tparams");
        for (int id = 0; id <= MAX_ITEM; id++) {
            ItemDefinitions d = item(id);
            if (d == null || d.name == null) continue;
            if (d.certTemplateId >= 0 || d.lendTemplateId >= 0 || d.bindTemplateId >= 0 || d.shardTemplateId >= 0) continue;
            String n = d.name;
            boolean hit = n.endsWith(" soil") || n.endsWith(" mud") || n.endsWith(" gravel") || n.endsWith(" sediment")
                    || n.endsWith(" ash") || n.endsWith(" brimstone") || n.endsWith(" clay") || n.endsWith(" peat")
                    || n.equals("Chronotes") || n.equals("Material manual") || n.equals("Hi-spec monocle")
                    || n.equals("Tarpaulin sheet") || n.equals("Archaeologist's tea") || n.equals("Balarak's sash brush")
                    || n.startsWith("Auto-screener") || n.equals("Archaeological soil box") || n.startsWith("Tetracompass")
                    || n.equals("Ancient casket") || n.startsWith("Sign of the porter");
            if (!hit) continue;
            System.out.println(id + "\t" + n + "\t" + d.isStackable() + "\t" + opts(d.inventoryOptions) + "\t" + itemParams(d));
        }
    }
}
