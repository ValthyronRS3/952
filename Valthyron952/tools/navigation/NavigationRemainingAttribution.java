import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;

/**
 * Turns "996 Enter/Exit placements remain refused" into a line per placement that says WHERE it is
 * and WHOSE it is.
 *
 * <p>Three independent labels are joined onto every unanswered placement:</p>
 *
 * <ol>
 * <li>the 950 client's own world map (from {@code NavigationWorldMapAreas}): the named areas whose
 *     rectangles contain the tile, or {@code off-map} when no area draws it - a map square the client
 *     never shows is a template the engine copies into an instance, not a place;</li>
 * <li>whether the region is a byte-identical copy of an earlier region (from
 *     {@code NavigationRegionCopies});</li>
 * <li>the RS3 wiki page that documents the object id, harvested once from the wiki's Bucket API
 *     ({@code bucket('infobox_scenery').select('page_name','object_id')}).</li>
 * </ol>
 *
 * <p>Together they answer, for every placement this table still refuses, the only question that
 * matters: is it a passage a player can walk to that this table owes them, or is it minigame,
 * holiday-event, Dungeoneering, clan or instance content that belongs to another owner?</p>
 *
 * <p>Usage: {@code NavigationRemainingAttribution <cache> <scan.tsv> <worldmap-areas.tsv>
 * <region-copies.tsv> <object-navigation-950.tsv> <scenery-object-ids.tsv> <out.tsv>}</p>
 */
public class NavigationRemainingAttribution {

    static final Set<String> DOWN = new HashSet<String>(Arrays.asList("climb-down", "climb down", "descend"));

    static final class Place {
        int id, x, y, plane, type, region;
        String name;
        String[] options;
    }

    static boolean lidded(String name) {
        String n = name.toLowerCase(Locale.ROOT);
        return n.contains("trapdoor") || n.contains("manhole") || n.contains("hatch");
    }

    static boolean doorLike(Place p) {
        String n = p.name.toLowerCase(Locale.ROOT);
        if (lidded(n)) return false;
        return p.type <= 3 || p.type == 9 || n.contains("door") || n.contains("gate")
                || n.contains("portcullis") || n.contains("portal");
    }

    public static void main(String[] args) throws Exception {
        List<Place> places = new ArrayList<Place>();
        for (String line : Files.readAllLines(Paths.get(args[1]), StandardCharsets.UTF_8)) {
            if (line.startsWith("#") || line.trim().isEmpty()) continue;
            String[] c = line.split("\t", -1);
            if (c.length < 9) continue;
            Place p = new Place();
            p.id = Integer.parseInt(c[0]); p.name = c[1]; p.options = c[2].split("\\|", -1);
            p.x = Integer.parseInt(c[3]); p.y = Integer.parseInt(c[4]); p.plane = Integer.parseInt(c[5]);
            p.type = Integer.parseInt(c[6]); p.region = Integer.parseInt(c[8]);
            places.add(p);
        }
        // world map squares -> the named areas that draw them
        Map<Integer, Set<String>> squares = new HashMap<Integer, Set<String>>();
        for (String line : Files.readAllLines(Paths.get(args[2]), StandardCharsets.UTF_8)) {
            if (line.startsWith("#") || line.trim().isEmpty()) continue;
            String[] c = line.split("\t", -1);
            if (c.length < 18 || c[7].isEmpty() || !"exact".equals(c[17])) continue;
            int x0 = Integer.parseInt(c[9]), y0 = Integer.parseInt(c[10]);
            int x1 = Integer.parseInt(c[11]), y1 = Integer.parseInt(c[12]);
            for (int sx = x0 >> 6; sx <= (x1 >> 6); sx++) for (int sy = y0 >> 6; sy <= (y1 >> 6); sy++) {
                int key = (sx << 8) | sy;
                Set<String> here = squares.get(key);
                if (here == null) { here = new TreeSet<String>(); squares.put(key, here); }
                here.add(c[2]);
            }
        }
        Map<Integer, String> role = new HashMap<Integer, String>();
        for (String line : Files.readAllLines(Paths.get(args[3]), StandardCharsets.UTF_8)) {
            if (line.startsWith("#") || line.trim().isEmpty()) continue;
            String[] c = line.split("\t", -1);
            if (c.length < 7) continue;
            role.put(Integer.parseInt(c[0]), c[4] + ("copy".equals(c[4]) ? " of " + c[6] : ""));
        }
        Set<String> answered = new HashSet<String>();
        for (String line : Files.readAllLines(Paths.get(args[4]), StandardCharsets.UTF_8)) {
            if (line.startsWith("#") || line.trim().isEmpty()) continue;
            String[] c = line.split("\t", -1);
            if (c.length < 16) continue;
            answered.add(c[0] + "/" + c[4] + "/" + c[5] + "/" + c[6] + "/" + c[7].toLowerCase(Locale.ROOT));
        }
        Map<Integer, TreeSet<String>> wiki = new HashMap<Integer, TreeSet<String>>();
        for (String line : Files.readAllLines(Paths.get(args[5]), StandardCharsets.UTF_8)) {
            if (line.startsWith("#") || line.trim().isEmpty()) continue;
            String[] c = line.split("\t", -1);
            if (c.length < 2) continue;
            int id;
            try { id = Integer.parseInt(c[0].trim()); } catch (NumberFormatException bad) { continue; }
            TreeSet<String> pages = wiki.get(id);
            if (pages == null) { pages = new TreeSet<String>(); wiki.put(id, pages); }
            pages.add(c[1].trim());
        }
        PrintWriter out = new PrintWriter(args[6], "UTF-8");
        out.println("# Every placement of the three families the roadmap counts that the destination table does not answer,");
        out.println("# labelled with the 950 client's own world map, the region's copy status and the RS3 wiki page for the id.");
        out.println("# family\tid\tname\toption\tx\ty\tplane\tregion\tregionRole\tworldMapAreas\twikiPage");
        Map<String, int[]> perFamily = new LinkedHashMap<String, int[]>();
        Map<String, Integer> perArea = new HashMap<String, Integer>();
        for (Place p : places) {
            for (String option : p.options) {
                if (option == null || option.isEmpty()) continue;
                String o = option.toLowerCase(Locale.ROOT);
                String family = null;
                if (("enter".equals(o) || "exit".equals(o)) && !doorLike(p)) family = "enter-exit";
                else if (DOWN.contains(o) && p.plane == 0) family = "ground-climb-down";
                else if (lidded(p.name)) family = "trapdoor-manhole-hatch";
                if (family == null) continue;
                int[] counts = perFamily.get(family);
                if (counts == null) { counts = new int[4]; perFamily.put(family, counts); }
                counts[0]++;
                if (answered.contains(p.id + "/" + p.x + "/" + p.y + "/" + p.plane + "/" + o)) { counts[1]++; continue; }
                Set<String> areas = squares.get(((p.x >> 6) << 8) | (p.y >> 6));
                String label = areas == null ? "off-map" : join(areas);
                if (areas == null) counts[2]++; else counts[3]++;
                Integer seen = perArea.get(label);
                perArea.put(label, seen == null ? 1 : seen + 1);
                String regionRole = role.get(p.region);
                TreeSet<String> pages = wiki.get(p.id);
                out.println(family + "\t" + p.id + "\t" + p.name + "\t" + option + "\t" + p.x + "\t" + p.y + "\t"
                        + p.plane + "\t" + p.region + "\t" + (regionRole == null ? "unknown" : regionRole) + "\t"
                        + label + "\t" + (pages == null ? "" : join(pages)));
            }
        }
        out.println("# family\tplacements\tanswered\tunanswered-off-map\tunanswered-on-map");
        for (Map.Entry<String, int[]> entry : perFamily.entrySet()) {
            int[] c = entry.getValue();
            out.println("# " + entry.getKey() + "\t" + c[0] + "\t" + c[1] + "\t" + c[2] + "\t" + c[3]);
            System.out.println(entry.getKey() + ": placements=" + c[0] + " answered=" + c[1]
                    + " unansweredOffMap=" + c[2] + " unansweredOnMap=" + c[3]);
        }
        List<Map.Entry<String, Integer>> areas = new ArrayList<Map.Entry<String, Integer>>(perArea.entrySet());
        Collections.sort(areas, new Comparator<Map.Entry<String, Integer>>() {
            public int compare(Map.Entry<String, Integer> a, Map.Entry<String, Integer> b) { return b.getValue() - a.getValue(); }
        });
        out.println("# unanswered placements by world-map area:");
        for (Map.Entry<String, Integer> area : areas) out.println("# " + area.getValue() + "\t" + area.getKey());
        out.close();
        System.out.println("areas with unanswered placements: " + areas.size());
    }

    static String join(Collection<String> values) {
        StringBuilder out = new StringBuilder();
        for (String value : values) { if (out.length() > 0) out.append(" / "); out.append(value); }
        return out.toString();
    }
}
