import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;

/**
 * Answers one question the round-2 pass left open: for a closed trapdoor, manhole or hatch whose
 * {@code Open} leads nowhere, does the 950 cache carry the OPENED variant under a different name?
 *
 * <p>Round 2 looked only for a definition with the SAME name, a Climb option, the same footprint and
 * no map placement of its own, within +/-6 ids, and accepted it only when exactly one existed. 23
 * closed-lid placements resolved that way and 39 did not. This probe widens every one of those
 * conditions and reports what it finds, so "unresolvable" becomes a measured statement instead of
 * the default answer:</p>
 *
 * <ul>
 * <li>the id window widens to +/-{@code WINDOW};</li>
 * <li>the name may differ, and the report says how (identical, one contains the other, or unrelated);</li>
 * <li>the candidate's option may be any of {@code OPENED_OPTIONS}, not only Climb-down;</li>
 * <li>a candidate that IS placed in the map is still listed, marked {@code placed}, because a placed
 *     definition cannot be a spawn-only opened variant and that is itself evidence.</li>
 * </ul>
 *
 * <p>Usage: {@code NavigationLidVariants <cache> <scan.tsv> <out.tsv>}</p>
 */
public class NavigationLidVariants {

    static final int WINDOW = 32;

    /**
     * What an OPENED lid offers. Round 2 looked only for a downward climb, which is right for a
     * trapdoor in a floor and wrong for the same trapdoor seen from below: the 950 map places
     * closed lids underground too (the Champions' Arena basement lid at 3189,9764, the Ape Atoll
     * dungeon lids at plane 1), and the opened variant of one of those carries Climb-up.
     */
    static final Set<String> OPENED_OPTIONS = new HashSet<String>(Arrays.asList(
            "climb-down", "climb down", "climb", "climb-into", "descend", "enter", "go-down", "jump-in", "jump-down",
            "climb-up", "climb up", "ascend", "go-up", "exit", "leave", "climb-out"));

    static final Set<String> OPEN = Collections.singleton("open");

    static boolean lidded(String name) {
        String n = name.toLowerCase(Locale.ROOT);
        return n.contains("trapdoor") || n.contains("manhole") || n.contains("hatch");
    }

    static String option(ObjectDefinitions d, Set<String> family) {
        if (d == null || d.options == null) return null;
        for (String o : d.options) if (o != null && family.contains(o.toLowerCase(Locale.ROOT))) return o;
        return null;
    }

    static String options(ObjectDefinitions d) {
        StringBuilder out = new StringBuilder();
        if (d != null && d.options != null) for (int i = 0; i < d.options.length; i++) {
            if (i > 0) out.append('|');
            out.append(d.options[i] == null ? "" : d.options[i]);
        }
        return out.toString();
    }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        // Every placement in the map, by id, so "is this definition placed anywhere" is answerable.
        Map<Integer, Integer> placements = new HashMap<Integer, Integer>();
        Map<Integer, String> sample = new HashMap<Integer, String>();
        List<int[]> lids = new ArrayList<int[]>();
        Map<Integer, String> names = new HashMap<Integer, String>();
        for (String line : Files.readAllLines(Paths.get(args[1]), StandardCharsets.UTF_8)) {
            if (line.startsWith("#") || line.trim().isEmpty()) continue;
            String[] c = line.split("\t", -1);
            if (c.length < 9) continue;
            int id = Integer.parseInt(c[0]), x = Integer.parseInt(c[3]), y = Integer.parseInt(c[4]), plane = Integer.parseInt(c[5]);
            Integer seen = placements.get(id);
            placements.put(id, seen == null ? 1 : seen + 1);
            if (seen == null) { sample.put(id, x + "," + y + "," + plane); names.put(id, c[1]); }
            if (x >= 8192 || !lidded(c[1])) continue;
            boolean open = false;
            for (String o : c[2].split("\\|", -1)) if (o != null && OPEN.contains(o.toLowerCase(Locale.ROOT))) open = true;
            if (open) lids.add(new int[] { id, x, y, plane });
        }
        PrintWriter out = new PrintWriter(args[2], "UTF-8");
        out.println("# Closed lids carrying Open, and every opened-variant candidate the 950 cache offers.");
        out.println("# baseId\tbaseName\tbaseSize\tplacement\tverdict\tcandidateId\tcandidateName\tcandidateSize\tcandidateOptions\tnameRelation\tplacedInMap");
        Map<Integer, List<int[]>> byId = new TreeMap<Integer, List<int[]>>();
        for (int[] lid : lids) {
            List<int[]> here = byId.get(lid[0]);
            if (here == null) { here = new ArrayList<int[]>(); byId.put(lid[0], here); }
            here.add(lid);
        }
        int resolvedStrict = 0, resolvedWide = 0, none = 0, ambiguous = 0;
        int placementsStrict = 0, placementsWide = 0, placementsNone = 0, placementsAmbiguous = 0;
        for (Map.Entry<Integer, List<int[]>> entry : byId.entrySet()) {
            int id = entry.getKey();
            int count = entry.getValue().size();
            ObjectDefinitions base;
            try { base = ObjectDefinitions.getObjectDefinitions(id); } catch (Throwable broken) { base = null; }
            if (base == null || base.name == null) continue;
            String size = base.sizeX + "x" + base.sizeY;
            List<String> rows = new ArrayList<String>();
            int sameName = 0, otherName = 0;
            for (int candidate = id - WINDOW; candidate <= id + WINDOW; candidate++) {
                if (candidate == id || candidate < 1) continue;
                ObjectDefinitions d;
                try { d = ObjectDefinitions.getObjectDefinitions(candidate); } catch (Throwable broken) { continue; }
                if (d == null || d.name == null || "null".equals(d.name)) continue;
                if (d.sizeX != base.sizeX || d.sizeY != base.sizeY) continue;
                if (option(d, OPENED_OPTIONS) == null) continue;
                boolean placed = placements.containsKey(candidate);
                String relation = d.name.equalsIgnoreCase(base.name) ? "identical"
                        : d.name.toLowerCase(Locale.ROOT).contains(base.name.toLowerCase(Locale.ROOT))
                                || base.name.toLowerCase(Locale.ROOT).contains(d.name.toLowerCase(Locale.ROOT)) ? "contains" : "unrelated";
                if (!placed) { if ("identical".equals(relation)) sameName++; else otherName++; }
                rows.add(candidate + "\t" + d.name + "\t" + d.sizeX + "x" + d.sizeY + "\t" + options(d) + "\t"
                        + relation + "\t" + (placed ? "placed(" + placements.get(candidate) + ")" : "unplaced"));
            }
            String verdict;
            if (sameName == 1) { verdict = "resolved-strict"; resolvedStrict++; placementsStrict += count; }
            else if (sameName == 0 && otherName == 1) { verdict = "resolved-wide"; resolvedWide++; placementsWide += count; }
            else if (sameName + otherName == 0) { verdict = "no-candidate"; none++; placementsNone += count; }
            else { verdict = "ambiguous(" + sameName + " same-name, " + otherName + " other-name)"; ambiguous++; placementsAmbiguous += count; }
            if (rows.isEmpty())
                out.println(id + "\t" + base.name + "\t" + size + "\t" + count + "\t" + verdict + "\t\t\t\t\t\t");
            for (String row : rows)
                out.println(id + "\t" + base.name + "\t" + size + "\t" + count + "\t" + verdict + "\t" + row);
        }
        String line = "# DONE lidDefinitions=" + byId.size() + " lidPlacements=" + lids.size()
                + " resolvedStrict=" + resolvedStrict + "/" + placementsStrict
                + " resolvedWide=" + resolvedWide + "/" + placementsWide
                + " ambiguous=" + ambiguous + "/" + placementsAmbiguous
                + " noCandidate=" + none + "/" + placementsNone + " (definitions/placements)";
        out.println(line);
        out.close();
        System.out.println(line.substring(2));
    }
}
