import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.Region;
import com.rs.game.World;
import com.rs.game.WorldObject;
import java.nio.file.Paths;
import java.util.*;

/**
 * Audit probe: for each wiki-documented Thieving site coordinate (chests, stalls, safes, pickable doors),
 * print every map object within a small radius so the wiki row can be bound to a real 950 object id.
 * Regions are evicted after each scan so the whole list fits in the default heap.
 */
public final class ThievingAuditSites950 {
    static final int[][] SITES = {
        // {x, y, plane, tag} tag index into LABELS
        {2614, 3314, 1, 0}, {2613, 3314, 1, 0},
        {3188, 3961, 0, 1}, {2783, 4390, 0, 1},
        {2671, 3300, 1, 2},
        {2676, 3310, 0, 3},
        {2639, 3425, 0, 4},
        {2749, 5324, 0, 5}, {2695, 5304, 0, 5},
        {2743, 5350, 2, 6}, {2706, 5365, 2, 7},
        {2579, 9736, 0, 8},
        {3287, 3929, 1, 9},
        {3284, 7609, 0, 10},
        {2968, 9819, 0, 11},
        {2582, 3309, 1, 12},
        {2562, 3358, 1, 13},
        {3105, 3140, 1, 14},
        {2703, 5348, 1, 15}, {2731, 5278, 1, 15},
        {2975, 3332, 2, 16},
        {56, 155, 0, 17},
        {3007, 3575, 2, 18},
        {3650, 5120, 0, 19},
        {2240, 3343, 0, 20},
        {3302, 4824, 0, 21},
        {2585, 3089, 0, 22},
        {1090, 1809, 0, 23},
        {3613, 3378, 0, 24},
        {884, 1755, 0, 25},
        // Stalls / safes / other sites
        {2667, 3310, 0, 26},   // Ardougne market gem stall area
        {2658, 3312, 0, 27},   // Ardougne market general
        {3271, 3169, 0, 28},   // Rogues' Den / Burthorpe? (wall safes)
        {3045, 4973, 0, 29},   // Rogues' Den safes
        {2436, 3417, 0, 30},   // Gu'Tanoth counter
        {3182, 3438, 0, 31},   // Varrock tea stall
        {2836, 5273, 0, 32},   // Keldagrim stalls
        {2795, 3440, 0, 33},   // Rellekka stalls
        {2809, 3441, 0, 33},
        {3080, 3250, 0, 34},   // Draynor market
        {3220, 3245, 0, 35},   // Lumbridge market
        {2809, 3441, 0, 36},
        {2721, 3489, 0, 37},   // Zanaris market? (placeholder)
        {2382, 4459, 0, 38},   // Zanaris
        {3630, 3362, 0, 39},   // Darkmeyer
        {3168, 2790, 0, 40},   // Menaphos merchant district
        {2731, 3379, 0, 41},   // Catherby
    };
    static final String[] LABELS = {
        "Simple Chest (13)", "Magic axe hut chest (23)", "Secure Chest nature runes (28)",
        "Reinforced Chest E Ardougne (43)", "Robust Chest (47)", "Secure chest Dorgesh-Kaan (52)",
        "Secure chest Zanik (52)", "Secure chest Oldak (52)", "Chaos Druid Tower Dungeon chest (59)",
        "Rogues' Castle chest (65)", "Scabarite Cavern chest (70)", "Dwarven mines chest (71)",
        "Ardougne Castle chest (72)", "Chaos Druid Tower chest (75)", "Wizards' Tower chest (77)",
        "Reinforced chest Dorgesh-Kaan (78)", "White Knights' Castle chest (88)", "Keldagrim chest (94)",
        "Black Knights' Fortress chest (98)", "Living Rock Caverns chest (101)", "Cadarn district chest (103)",
        "Ourania Cave chest (107)", "Wizards' Guild chest (110)", "City of Um chest (112)",
        "Darkmeyer chest (116)", "Rasial's Citadel chest (119)",
        "Ardougne gem stall area", "Ardougne market general", "Burthorpe safes", "Rogues' Den safes",
        "Gu'Tanoth counter", "Varrock tea stall", "Keldagrim stalls", "Rellekka stalls",
        "Draynor market", "Lumbridge market", "Rellekka 2", "Zanaris a", "Zanaris b",
        "Darkmeyer", "Menaphos merchant district", "Catherby"
    };

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int radius = args.length > 1 ? Integer.parseInt(args[1]) : 6;
        for (int[] site : SITES) {
            int cx = site[0], cy = site[1], plane = site[2];
            System.out.println("== " + LABELS[site[3]] + " around " + cx + "," + cy + "," + plane);
            Set<Integer> seen = new TreeSet<>();
            for (int x = cx - radius; x <= cx + radius; x++) {
                for (int y = cy - radius; y <= cy + radius; y++) {
                    int regionId = ((x >> 6) << 8) + (y >> 6);
                    Region region;
                    try { region = World.getRegion(regionId, true); } catch (Throwable t) { continue; }
                    WorldObject[] objects;
                    try { objects = region.getAllObjects(plane, x & 63, y & 63); } catch (Throwable t) { continue; }
                    if (objects == null) continue;
                    for (WorldObject o : objects) {
                        if (o == null || !seen.add(o.getId() * 100000 + (x - cx + 50) * 200 + (y - cy + 50))) continue;
                        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(o.getId());
                        String name = d == null ? "?" : d.name;
                        String opts = d == null || d.options == null ? "-" : Arrays.toString(d.options);
                        System.out.println("   OBJ\t" + o.getId() + "\t" + name + "\t" + opts + "\t" + x + "," + y + "," + o.getPlane()
                            + "\ttype=" + o.getType() + "\trot=" + o.getRotation()
                            + "\tsize=" + (d == null ? "?" : d.sizeX + "x" + d.sizeY)
                            + "\ttransform=" + (d == null || d.transforms == null ? "-" : Arrays.toString(d.transforms))
                            + "\tvarbit=" + (d == null ? -1 : d.configFileId) + "\tvarp=" + (d == null ? -1 : d.configId));
                    }
                }
            }
            World.getRegions().clear();
        }
        System.out.println("DONE");
    }
}
