import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import java.nio.file.Paths;
import java.util.*;

/** Read-only definition dump for the exact object/item/NPC ids named in the Thieving audit. */
public final class ThievingDefProbe950 {
    static void obj(int id) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
        if (d == null) { System.out.println("OBJ\t" + id + "\tMISSING"); return; }
        System.out.println("OBJ\t" + id + "\t" + d.name + "\t" + Arrays.toString(d.options)
            + "\tsize=" + d.sizeX + "x" + d.sizeY + "\tloaded=" + d.loaded
            + "\ttransform=" + (d.transforms == null ? "-" : Arrays.toString(d.transforms))
            + "\tvarbit=" + d.configFileId + "\tvarp=" + d.configId);
    }
    static void item(int id) {
        ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
        if (d == null) { System.out.println("ITEM\t" + id + "\tMISSING"); return; }
        System.out.println("ITEM\t" + id + "\t" + d.name + "\tstack=" + d.isStackable() + "\tnoted=" + d.isNoted()
            + "\topts=" + Arrays.toString(d.inventoryOptions)
            + "\tparams=" + (d.clientScriptData == null ? "-" : new TreeMap<Integer, Object>(d.clientScriptData)));
    }
    static void npc(int id) {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        if (d == null) { System.out.println("NPC\t" + id + "\tMISSING"); return; }
        System.out.println("NPC\t" + id + "\t" + d.name + "\tcb=" + d.combatLevel + "\tsize=" + d.size
            + "\topts=" + Arrays.toString(d.menuOptions)
            + "\ttransform=" + (d.transformTo == null ? "-" : Arrays.toString(d.transformTo))
            + "\tvarbit=" + d.varbitId + "\tvarp=" + d.varId
            + "\tparams=" + (d.clientScriptData == null ? "-" : new TreeMap<Integer, Object>(d.clientScriptData)));
    }
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        System.out.println("== 120-update chest transform targets");
        for (int id = 134665; id <= 134700; id++) obj(id);
        for (int id = 135714; id <= 135735; id++) obj(id);
        System.out.println("== safes and safecracking scenery");
        for (int id : new int[]{7235, 52306, 52307, 64296, 29401, 34756, 48850, 52423, 89309, 104736, 111233, 111243,
            116481, 119372, 119373, 126626, 134525, 134587, 138242, 22728, 22729, 22730, 22731}) obj(id);
        System.out.println("== stall objects (bound and unbound)");
        for (int id : new int[]{635, 634, 2046, 2047, 2567, 2792, 2793, 4277, 4278, 4705, 4706, 4707, 4708,
            4874, 4875, 4876, 4877, 4878, 6162, 6163, 6164, 6165, 6166, 7053, 14011, 17031, 19810, 34381, 34382,
            34383, 34384, 34385, 34386, 34387, 51654, 51655, 61836, 61837, 61838, 61839, 66692, 66693, 66694, 66695,
            66696, 66697, 66698, 66699, 66700, 66701, 73972, 75886, 75887, 104420, 104421, 107477, 107478, 107479,
            109000, 129137, 134685, 134686, 134687, 134688, 134689, 134690, 134691, 134692, 134693, 134694, 134695,
            134696, 135636, 135637, 135638, 135639}) obj(id);
        System.out.println("== pickable doors");
        for (int id : new int[]{2552, 2553, 2554, 2555, 2556, 2557, 2558, 2559, 4799, 4800, 5501, 7246, 9565,
            15755, 15759, 20667, 34812, 40186, 40904, 44229, 65717, 13054, 13071}) obj(id);
        System.out.println("== items");
        for (int id : new int[]{995, 1523, 5560, 712, 950, 6814, 958, 442, 2007, 1891, 1897, 2309, 1965, 1957,
            1942, 1982, 1550, 1993, 7919, 1987, 1935, 1592, 1597, 1755, 1963, 1931, 2347, 590, 877, 9420, 9440,
            1323, 556, 557, 554, 555, 563, 331, 359, 377, 1635, 1637, 1639, 1641, 1643, 1645, 1617, 1619, 1621,
            1623, 1625, 1627, 5096, 5097, 5098, 5099, 5100, 5101, 5102, 5103, 5104, 5105, 5106, 5318, 5319, 5320,
            5321, 5322, 5323, 5324, 10075, 21480, 21481, 21482, 21483, 15349, 4621, 10981, 21621, 39360, 42616,
            42617, 42618, 58902, 58905, 31279, 11682, 19748, 18644}) item(id);
        System.out.println("== npcs of interest");
        for (int id : new int[]{1, 4, 7, 9, 15, 18, 20, 21, 23, 34, 66, 159, 168, 187, 308, 613, 1305, 1306,
            1714, 1715, 1880, 1905, 2109, 2234, 2683, 2684, 2699, 3222, 3237, 3299, 3915, 5752, 5919, 6174,
            8250, 10206, 11281, 11282, 11296, 13212, 14911, 15086, 16874, 17490, 17492, 17496, 17498, 17501,
            17502, 17503, 17505, 17506, 17507, 17510, 17511, 19627, 20129, 20153, 20352, 20912, 20937, 21530,
            22056, 23140, 23141, 23465, 23469, 24432, 24476, 29639, 32423, 32427, 32525, 32573, 32590}) npc(id);
        System.out.println("DONE");
    }
}
