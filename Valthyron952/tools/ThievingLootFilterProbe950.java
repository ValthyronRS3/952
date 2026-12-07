import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.item.Item;
import com.rs.game.player.actions.thieving.def.PickPocketableNPC;
import com.rs.game.player.actions.thieving.def.Stalls;
import com.rs.game.player.client.Native950IdValidity;
import com.rs.game.player.client.Native950NpcDrops;
import java.nio.file.Paths;
import java.util.*;

/** Which original 910 loot rows survive the current legacyLoot filter (item pin + safe identity), and candidate new loot ids. */
public final class ThievingLootFilterProbe950 {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (PickPocketableNPC data : PickPocketableNPC.values()) {
            List<String> kept = new ArrayList<>(), dropped = new ArrayList<>();
            for (Item item : data.getLoot()) {
                String d = item.getId() + ":" + ItemDefinitions.getItemDefinitions(item.getId()).name + "x" + item.getAmount() + "(" + Native950IdValidity.get().verdict(Native950IdValidity.Kind.ITEM, item.getId()) + ")";
                (Native950NpcDrops.metadata(item.getId()) != null ? kept : dropped).add(d);
            }
            System.out.println("PP\t" + data.name() + "\tlevels=" + Arrays.toString(data.getThievingLevels()) + "\txp=" + data.getExperience() + "\tstun=" + data.getStunTime() + "/" + data.getStunDamage() + "\tkept=" + kept + "\tdropped=" + dropped);
        }
        for (Stalls s : Stalls.values()) {
            List<String> kept = new ArrayList<>(), dropped = new ArrayList<>();
            for (int id : s.getItem()) {
                String d = id + ":" + ItemDefinitions.getItemDefinitions(id).name + "(" + Native950IdValidity.get().verdict(Native950IdValidity.Kind.ITEM, id) + ")";
                (Native950NpcDrops.metadata(id) != null ? kept : dropped).add(d);
            }
            System.out.println("ST\t" + s.name() + "\tobj=" + s.getObjectId() + "\tlevel=" + s.getLevel() + "\txp=" + s.getExperience() + "\tsecs=" + s.getTime() + "\tamount=" + s.getAmount() + "\tkept=" + kept + "\tdropped=" + dropped);
        }
        int[] candidates = {995, 562, 560, 565, 1993, 5288, 5289, 5290, 5291, 5292, 5293, 5294, 5295, 5296, 5297, 5298, 5299, 5300, 5301, 5302, 5303, 5304, 5305, 5306, 5307, 5308, 5309, 5310, 5311, 5312, 5313, 5314, 5315, 5316, 5317, 5318, 5319, 5320, 5321, 5322, 5323, 5324, 5096, 5097, 5098, 5099, 5100, 5101, 5102, 5103, 5104, 5105, 5106, 21621, 2309, 1891, 1901, 1965, 1957, 1982, 1550, 1942, 1987, 1935, 1937, 7919, 712, 950, 958, 6814, 442, 2007, 1755, 1592, 1597, 1623, 1621, 1619, 1617, 877, 9420, 9440, 9375, 9440, 1323, 556, 557, 554, 555, 563, 2379, 331, 359, 377, 10981, 8866, 8867, 8868, 8869, 4298, 4300, 4302, 4304, 4306, 4308, 4310, 4522, 4544, 596, 1939, 441, 199, 201, 203, 590, 1621, 1623, 1625, 1269, 321, 2138, 1267, 1353, 205, 686, 697, 453, 688, 314, 1219, 1523, 1944, 869, 874, 379, 1331, 1333, 4587, 2150, 2162, 569, 444, 1601, 2350, 2352, 2354, 2360, 2362, 2364, 437, 439, 448, 450, 452, 454, 4621, 44806, 44813, 44807, 44808, 44809, 44810, 44811, 44812, 44814, 44815, 44816, 44817, 44818, 44819, 44820, 44821, 44822, 44823, 44824, 44825, 44826, 44827, 44828, 44829, 44830, 44831, 44832, 44833, 44834, 44835, 44836, 44837, 44838, 44839, 44840, 44841, 44842, 44843, 44844, 44845, 44846, 44847, 44848, 44849, 44850, 44851, 44852, 44853, 44854, 44855, 44856, 44857, 44858, 44859, 44860, 44861, 44862, 44863, 44864, 44865, 44866, 44867, 44868, 44869, 44870, 44871, 44872, 44873, 44874, 44875, 44876, 44877, 44878, 44879, 44880, 44881, 44882, 44883, 44884, 44885, 44886, 44887, 44888, 44889, 44890, 44891, 44892, 44893, 44894, 44895, 44896, 44897, 44898, 44899, 44900, 44901, 44902, 44903, 44904, 44905, 44906, 44907, 44908, 44909, 44910, 44911, 44912, 44913, 44914, 44915, 44916, 44917, 44918, 44919, 44920, 44921, 44922, 44923, 44924, 44925, 44926, 44927, 44928, 44929, 44930, 44931, 44932, 44933, 44934, 44935, 44936, 44937, 44938, 44939, 44940, 44941, 44942, 44943, 44944, 44945, 44946, 44947, 44948, 44949, 44950, 44951, 44952, 44953, 44954, 44955, 44956, 44957, 44958, 44959, 44960, 44961, 44962, 44963, 44964, 44965, 44966, 44967, 44968, 44969, 44970, 44971, 44972, 44973, 44974, 44975, 44976, 44977, 44978, 44979, 44980, 44981, 44982, 44983, 44984, 44985, 44986, 44987, 44988, 44989, 44990, 44991, 44992, 44993, 44994, 44995, 44996, 44997, 44998, 44999, 45000, 45001, 45002, 45003, 45004, 45005, 45006, 45007, 45008, 45009, 45010, 45011, 45012, 45013, 45014, 45015, 45016, 45017, 45018, 45019, 45020, 45021, 45022, 45023, 45024, 45025, 45026, 45027, 45028, 45029, 45030, 45031, 45032, 45033, 45034, 45035, 45036, 45037, 45038, 45039, 45040, 45041, 45042, 45043, 45044, 45045, 45046, 45047, 45048, 45049, 45050, 45051, 45052, 45053, 45054, 45055, 45056, 45057, 45058, 45059, 45060, 45061, 45062, 45063, 45064, 45065, 45066, 45067, 45068, 45069, 45070, 45071, 45072, 45073, 45074, 45075, 45076, 45077, 45078, 45079, 45080, 45081, 45082, 45083, 45084, 45085, 45086, 45087, 45088, 45089, 45090, 45091, 45092, 45093, 45094, 45095, 45096, 45097, 45098, 45099, 45100, 45101, 45102, 45103, 45104, 45105, 45106, 45107, 45108, 45109, 45110, 45111, 45112, 45113, 45114, 45115, 45116, 45117, 45118, 45119, 45120, 45121, 45122, 45123, 45124, 45125, 45126, 45127, 45128, 45129, 45130, 45131, 45132, 45133, 45134, 45135, 45136, 45137, 45138, 45139, 45140, 45141, 45142, 45143, 45144, 45145, 45146, 45147, 45148, 45149, 45150, 45151, 45152, 45153, 45154, 45155, 45156, 45157, 45158, 45159, 45160, 45161, 45162, 45163, 45164, 45165, 45166, 45167, 45168, 45169, 45170, 45171, 45172, 45173, 45174, 45175, 45176, 45177, 45178, 45179, 45180, 45181, 45182, 45183, 45184, 45185, 45186, 45187, 45188, 45189, 45190, 45191, 45192, 45193, 45194, 45195, 45196, 45197, 45198, 45199, 45200};
        System.out.println("== candidate loot ids (id name verdict metadata?)");
        Set<Integer> done = new TreeSet<>(); for (int id : candidates) done.add(id);
        for (int id : done) {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            if (id >= 44806 && !(d.name.toLowerCase().contains("stone spirit"))) continue;
            System.out.println("CAND\t" + id + "\t" + d.name + "\t" + Native950IdValidity.get().verdict(Native950IdValidity.Kind.ITEM, id) + "\tmeta=" + (Native950NpcDrops.metadata(id) != null) + "\tstack=" + d.isStackable());
        }
    }
}
