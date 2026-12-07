import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/**
 * Audit probe for the fourth-pass Archaeology gap report.
 *
 * args: <cache> <reports dir holding archaeology-wiki-*.tsv> <section>
 * sections: objects | items | npcs | all
 *
 * Prints tab-separated rows only; no cache writes, no server, no account files.
 */
public final class ArchaeologyCacheProbe {
    static final int MAX_OBJECT = 140252, MAX_ITEM = 63740, MAX_NPC = 32000;

    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        String dir = a.length > 1 ? a[1] : ".";
        String section = a.length > 2 ? a[2] : "all";
        if (section.equals("objects") || section.equals("all")) objects(dir);
        if (section.equals("items") || section.equals("items2") || section.equals("all")) items(dir, section);
        if (section.equals("npcs") || section.equals("all")) npcs(dir);
    }

    static List<Map<String, String>> tsv(String path) throws IOException {
        List<Map<String, String>> rows = new ArrayList<>();
        try (BufferedReader r = Files.newBufferedReader(Paths.get(path), StandardCharsets.UTF_8)) {
            String[] head = r.readLine().split("\t", -1);
            for (String line; (line = r.readLine()) != null; ) {
                String[] cells = line.split("\t", -1);
                Map<String, String> row = new LinkedHashMap<>();
                for (int i = 0; i < head.length; i++) row.put(head[i], i < cells.length ? cells[i] : "");
                rows.add(row);
            }
        }
        return rows;
    }

    static Map<String, List<Integer>> objectsByName() {
        Map<String, List<Integer>> byName = new HashMap<>();
        for (int id = 0; id <= MAX_OBJECT; id++) {
            ObjectDefinitions d;
            try { d = ObjectDefinitions.getObjectDefinitions(id); } catch (Throwable t) { continue; }
            if (d == null || !d.loaded || d.name == null || d.name.equals("null")) continue;
            List<Integer> list = byName.get(d.name);
            if (list == null) byName.put(d.name, list = new ArrayList<Integer>());
            list.add(id);
        }
        return byName;
    }

    static Map<String, List<Integer>> itemsByName() {
        Map<String, List<Integer>> byName = new HashMap<>();
        for (int id = 0; id <= MAX_ITEM; id++) {
            ItemDefinitions d;
            try { d = ItemDefinitions.getItemDefinitions(id); } catch (Throwable t) { continue; }
            if (d == null || !d.loaded || d.name == null || d.name.equals("null")) continue;
            if (d.certTemplateId >= 0 || d.lendTemplateId >= 0 || d.bindTemplateId >= 0 || d.shardTemplateId >= 0) continue;
            List<Integer> list = byName.get(d.name);
            if (list == null) byName.put(d.name, list = new ArrayList<Integer>());
            list.add(id);
        }
        return byName;
    }

    static String opt(ObjectDefinitions d) {
        return d.options == null ? "-" : Arrays.toString(d.options).replace('\t', ' ');
    }

    static void objects(String dir) throws IOException {
        Map<String, List<Integer>> byName = objectsByName();

        System.out.println("### SECTION excavate-option-objects: every 950 object whose option list contains Excavate");
        System.out.println("id\tname\toptions\tsizeX\tsizeY\tvarbit\tvarp\ttransforms");
        for (int id = 0; id <= MAX_OBJECT; id++) {
            ObjectDefinitions d;
            try { d = ObjectDefinitions.getObjectDefinitions(id); } catch (Throwable t) { continue; }
            if (d == null || !d.loaded || d.options == null) continue;
            boolean hit = false;
            for (String o : d.options) if (o != null && o.equalsIgnoreCase("Excavate")) hit = true;
            if (!hit) continue;
            System.out.println(id + "\t" + d.name + "\t" + opt(d) + "\t" + d.sizeX + "\t" + d.sizeY
                    + "\t" + d.configFileId + "\t" + d.configId + "\t"
                    + (d.transforms == null ? "-" : Arrays.toString(d.transforms)));
        }

        System.out.println("### SECTION hotspot-name-resolution: wiki hotspot -> 950 objects sharing that name");
        System.out.println("hotspot\tlevel\tids\toptions\tsize\tvarbit\tvarp\ttransforms");
        for (Map<String, String> row : tsv(dir + "/archaeology-wiki-hotspots.tsv")) {
            String name = row.get("name");
            List<Integer> ids = byName.get(name);
            if (ids == null) {
                int cut = name.indexOf(" (");
                if (cut > 0) ids = byName.get(name.substring(0, cut));
            }
            if (ids == null) { System.out.println(name + "\t" + row.get("level") + "\tNONE\t-\t-\t-\t-\t-"); continue; }
            for (int id : ids) {
                ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
                System.out.println(name + "\t" + row.get("level") + "\t" + id + "\t" + opt(d) + "\t"
                        + d.sizeX + "x" + d.sizeY + "\t" + d.configFileId + "\t" + d.configId + "\t"
                        + (d.transforms == null ? "-" : Arrays.toString(d.transforms)));
            }
        }

        System.out.println("### SECTION named-support-objects: workbenches, screening, caches, donation, map, soil covers");
        System.out.println("id\tname\toptions\tsize\tvarbit\tvarp\ttransforms");
        String[] needles = {"archaeologist's workbench", "screening station", "material cache", "museum donation",
                "dig sites map", "mattock", "soil box", "material storage", "excavation", "cache", "gravel",
                "brimstone", "saltwater mud", "earthen clay", "aerated sediment", "volcanic ash", "mossy peat",
                "delicate soil", "soil"};
        for (int id = 0; id <= MAX_OBJECT; id++) {
            ObjectDefinitions d;
            try { d = ObjectDefinitions.getObjectDefinitions(id); } catch (Throwable t) { continue; }
            if (d == null || !d.loaded || d.name == null) continue;
            String lower = d.name.toLowerCase(Locale.ROOT);
            boolean hit = false;
            for (String n : needles) if (lower.contains(n)) hit = true;
            if (!hit) continue;
            System.out.println(id + "\t" + d.name + "\t" + opt(d) + "\t" + d.sizeX + "x" + d.sizeY
                    + "\t" + d.configFileId + "\t" + d.configId + "\t"
                    + (d.transforms == null ? "-" : Arrays.toString(d.transforms)));
        }
    }

    static void items(String dir, String section) throws IOException {
        Map<String, List<Integer>> byName = itemsByName();

        if (!section.equals("items2")) {
            System.out.println("### SECTION restored-artefacts: wiki artefact -> 950 item id and production params");
            System.out.println("artefact\twikiLevel\twikiXp\tid\tcacheCat2640\tcacheLevel2645\tcacheXp2697div10\tout2653\tinputs\tparams");
            for (Map<String, String> row : tsv(dir + "/archaeology-wiki-artefacts.tsv")) {
                String name = row.get("name");
                List<Integer> ids = byName.get(name);
                if (ids == null) { System.out.println(name + "\t" + row.get("level") + "\t" + row.get("xp") + "\tNONE"); continue; }
                for (int id : ids) {
                    ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
                    StringBuilder inputs = new StringBuilder();
                    for (int i = 0; i < 10; i++) {
                        int item = d.getCSOpcode(2655 + i, 0), amount = d.getCSOpcode(2665 + i, 0);
                        if (item != 0) inputs.append(item).append('x').append(amount).append(' ');
                    }
                    StringBuilder params = new StringBuilder();
                    for (int p = 2640; p < 2700; p++) { int v = d.getCSOpcode(p, 0); if (v != 0) params.append(p).append('=').append(v).append(' '); }
                    System.out.println(name + "\t" + row.get("level") + "\t" + row.get("xp") + "\t" + id + "\t"
                            + d.getCSOpcode(2640, 0) + "\t" + d.getCSOpcode(2645, 0) + "\t"
                            + (d.getCSOpcode(2697, -1) / 10.0) + "\t" + d.getCSOpcode(2653, 0) + "\t"
                            + inputs.toString().trim() + "\t" + params.toString().trim());
                }
            }
        }

        System.out.println("### SECTION materials-soils-damaged: wiki name -> 950 item id, stackable, options");
        System.out.println("kind\tname\tid\tstack\tinvOptions\tparams");
        Set<String> mats = new TreeSet<>(), arts = new TreeSet<>(), soils = new TreeSet<>();
        for (Map<String, String> row : tsv(dir + "/archaeology-wiki-hotspots.tsv")) {
            for (String cell : row.get("materials").split(";")) if (!cell.isEmpty()) mats.add(cell.substring(0, cell.lastIndexOf(':')));
            for (String cell : row.get("artefacts").split(";")) if (!cell.isEmpty()) arts.add(cell.substring(0, cell.lastIndexOf(':')));
            if (!row.get("soil").isEmpty()) soils.add(row.get("soil"));
        }
        emit("material", mats, byName);
        emit("soil", soils, byName);
        emit("damaged", arts, byName);

        System.out.println("### SECTION mattocks: name -> id, param 770 skill, 771 level, 2940-range params");
        System.out.println("name\tid\tskill770\tlevel771\tparams\tequipSlot");
        String[] mattocks = {"Bronze mattock", "Iron mattock", "Steel mattock", "Mithril mattock", "Adamant mattock",
                "Rune mattock", "Orikalkum mattock", "Dragon mattock", "Necronium mattock", "Crystal mattock",
                "Bane mattock", "Imcando mattock", "Elder rune mattock", "Mattock of Time and Space",
                "Guildmaster Tony's mattock", "Golden mattock", "Balarak's sash brush"};
        for (String name : mattocks) {
            List<Integer> ids = byName.get(name);
            if (ids == null) { System.out.println(name + "\tNONE"); continue; }
            for (int id : ids) {
                ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
                StringBuilder params = new StringBuilder();
                for (int p : new int[]{770, 771, 772, 773, 774, 775, 776, 777, 778, 779, 2940, 2641, 2642}) {
                    int v = d.getCSOpcode(p, 0); if (v != 0) params.append(p).append('=').append(v).append(' ');
                }
                System.out.println(name + "\t" + id + "\t" + d.getCSOpcode(770, -1) + "\t" + d.getCSOpcode(771, 0)
                        + "\t" + params.toString().trim() + "\t" + d.getCSOpcode(2940, -1));
            }
        }

        System.out.println("### SECTION consumables-and-currency");
        System.out.println("name\tid\tstack\tinvOptions");
        String[] extras = {"Chronotes", "Material manual", "Hi-spec monocle", "Tarpaulin sheet", "Archaeologist's tea",
                "Archaeology journal", "Archaeological soil box", "Auto-screener v1.080", "Ancient casket",
                "Tetracompass", "Tetracompass (unpowered)", "Tetracompass piece", "Time sprite",
                "Master archaeologist's top", "Archaeologist's top", "Sign of the porter I", "Soil box"};
        for (String name : extras) {
            List<Integer> ids = byName.get(name);
            if (ids == null) { System.out.println(name + "\tNONE"); continue; }
            for (int id : ids) {
                ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
                System.out.println(name + "\t" + id + "\t" + d.isStackable() + "\t" + Arrays.toString(d.inventoryOptions));
            }
        }
    }

    static void emit(String kind, Set<String> names, Map<String, List<Integer>> byName) {
        for (String name : names) {
            List<Integer> ids = byName.get(name);
            if (ids == null) { System.out.println(kind + "\t" + name + "\tNONE"); continue; }
            for (int id : ids) {
                ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
                StringBuilder params = new StringBuilder();
                for (int p = 2640; p < 2700; p++) { int v = d.getCSOpcode(p, 0); if (v != 0) params.append(p).append('=').append(v).append(' '); }
                System.out.println(kind + "\t" + name + "\t" + id + "\t" + d.isStackable() + "\t"
                        + Arrays.toString(d.inventoryOptions) + "\t" + params.toString().trim());
            }
        }
    }

    static void npcs(String dir) {
        System.out.println("### SECTION npcs: collectors, dig site managers, screening, researchers");
        System.out.println("id\tname\tmenuOptions");
        String[] needles = {"collector", "archaeologist", "guildmaster", "reiniger", "curator", "museum guard",
                "dig site", "researcher", "professor", "matty ock", "hemlock", "bill", "lucia", "tony"};
        for (int id = 0; id <= MAX_NPC; id++) {
            NPCDefinitions d;
            try { d = NPCDefinitions.getNPCDefinitions(id); } catch (Throwable t) { continue; }
            if (d == null || d.name == null || d.name.equals("null")) continue;
            String lower = d.name.toLowerCase(Locale.ROOT);
            boolean hit = false;
            for (String n : needles) if (lower.contains(n)) hit = true;
            if (!hit) continue;
            System.out.println(id + "\t" + d.name + "\t"
                    + (d.menuOptions == null ? "-" : Arrays.toString(d.menuOptions)));
        }
    }
}
