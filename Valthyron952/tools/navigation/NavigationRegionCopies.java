import com.rs.cache.Cache;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import com.rs.utils.Utils;
import java.io.PrintWriter;
import java.lang.reflect.Field;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.util.*;

/**
 * Which 950 map regions are COPIES of another region, byte for byte in their object layout.
 *
 * <p>Every "how many placements does this table still owe the player" figure the earlier rounds
 * published treats {@code x < 8192} as live world. That is the map's own explicit instance band and
 * it is not the only one: the map also lays template regions out on regular lattices well inside
 * x 8192 (113 of the 115 placements of {@code 40917 Tent} sit on a 128-tile grid between x 3951 and
 * x 4970), and a player never walks into them - the engine builds an instance from the template when
 * a minigame, a dungeon or a cutscene starts.</p>
 *
 * <p>The test here is not a guess about lattices: a region is a copy when the sorted multiset of its
 * object placements - local tile, plane, id, type, rotation - hashes to the same value as an earlier
 * region's. The FIRST region of each group (lowest region id) is called the original and the rest
 * are copies. Identical layouts are not proof that one is a template of the other, but they are
 * proof that a destination table would be answering the same placement N times over, which is what
 * the remaining-work figures need to stop doing.</p>
 *
 * <p>Usage: {@code NavigationRegionCopies <cache> <out.tsv>}</p>
 */
public class NavigationRegionCopies {

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Field objects = Region.class.getDeclaredField("objects");
        objects.setAccessible(true);
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        Map<String, List<Integer>> groups = new LinkedHashMap<String, List<Integer>>();
        Map<Integer, Integer> sizes = new HashMap<Integer, Integer>();
        int regions = 0, errors = 0, empty = 0;
        for (int rx = 0; rx < 256; rx++) for (int ry = 0; ry < 256; ry++) {
            int archive = Utils.getMapArchiveId(rx, ry);
            if (archive == -1 || !Cache.STORE.getIndexes()[5].fileExists(archive, 0)) continue;
            int id = (rx << 8) | ry;
            Region region;
            try { region = World.getRegion(id, true); } catch (Throwable broken) { errors++; continue; }
            regions++;
            Object map = objects.get(region);
            List<String> placements = new ArrayList<String>();
            if (map instanceof Map) for (Object value : ((Map<?, ?>) map).values()) {
                WorldObject object = (WorldObject) value;
                placements.add((object.getX() & 63) + "," + (object.getY() & 63) + "," + object.getPlane()
                        + "," + object.getId() + "," + object.getType() + "," + object.getRotation());
            }
            World.getRegions().remove(id);
            sizes.put(id, placements.size());
            if (placements.isEmpty()) { empty++; continue; }
            Collections.sort(placements);
            StringBuilder canonical = new StringBuilder();
            for (String placement : placements) canonical.append(placement).append(';');
            String key = hex(digest.digest(canonical.toString().getBytes("UTF-8")));
            List<Integer> group = groups.get(key);
            if (group == null) { group = new ArrayList<Integer>(); groups.put(key, group); }
            group.add(id);
        }
        PrintWriter out = new PrintWriter(args[1], "UTF-8");
        out.println("# regionId\tbaseX\tbaseY\tplacements\trole\tgroupSize\toriginalRegion\tlayoutSha256");
        int copies = 0;
        for (Map.Entry<String, List<Integer>> group : groups.entrySet()) {
            List<Integer> members = group.getValue();
            Collections.sort(members);
            int original = members.get(0);
            for (int id : members) {
                boolean isCopy = id != original;
                if (isCopy) copies++;
                out.println(id + "\t" + ((id >> 8) << 6) + "\t" + ((id & 255) << 6) + "\t" + sizes.get(id) + "\t"
                        + (isCopy ? "copy" : "original") + "\t" + members.size() + "\t" + original + "\t" + group.getKey());
            }
        }
        String line = "# DONE regions=" + regions + " withObjects=" + (regions - empty) + " distinctLayouts=" + groups.size()
                + " copyRegions=" + copies + " errors=" + errors;
        out.println(line);
        out.close();
        System.out.println(line.substring(2));
    }

    static String hex(byte[] data) {
        StringBuilder out = new StringBuilder();
        for (byte value : data) out.append(String.format("%02x", value & 255));
        return out.toString();
    }
}
