import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import java.nio.file.Paths;
import java.util.*;

/** Print NPC names/options and item names/stackability/params for Farming candidates. */
public class FarmingDefProbe {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        int[] npcs = {2323,2324,2325,2326,2330,2331,2333,2334,2335,2336,2337,2339,2340,2341,2342,2343,2344,3021,3121,4965,7557,7558,7559,7560,7561,7562,7563,7564,7565,7567,7569,24796,1037,4560,4562,8041,3608,27945,36,3299,15854,17384};
        for (int id : npcs) {
            NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
            System.out.println("NPC " + id + "\t" + d.name + "\t" + Arrays.toString(d.menuOptions) + "\tsize=" + d.size + "\tcombat=" + d.combatLevel);
        }
        int[] items = {5318,5319,5324,5322,5320,5323,5321,28262,28261,28260,5096,5097,5098,5099,5100,14589,28265,58976,5291,5292,5293,5294,6311,5295,12176,5296,5297,14870,5298,5299,37952,5300,5301,5302,48201,5303,5304,21621,5305,5307,5308,60670,5306,5309,5310,5311,58882,28263,28264,5101,5102,5103,5104,5105,5106,28266,48718,48716,48717,5312,5313,5314,5315,5316,31437,5283,5284,5285,5286,5287,5288,5289,48769,48767,48768,5280,28259,28258,48763,48764,5282,21620,48765,48766,5281,5290,5317,48770,
            5370,5371,5372,5373,5374,32294,5496,5497,5498,5499,5500,5501,5502,5503,5375,48709,48705,48707,5358,5364,5480,5488,
            952,5325,5329,7409,5331,5333,5340,18682,5341,5343,5350,5354,5356,6032,6034,43966,6036,6055,6059,1925,
            1942,1957,1965,1982,5986,5504,5982,231,6010,6014,6012,1793,225,592,10020,199,201,203,205,3261,207,12174,3049,209,14836,211,213,37975,3051,215,2485,48243,217,219,21626,6006,5994,5996,5931,5998,6000,6002,1987,28312,1951,753,2126,247,239,6018,1521,1519,1517,1515,1513,29556,6043,6045,6047,6049,6051,5933,1955,1963,2108,5970,2114,5972,5974,6016,3138,6004,21622,2398,5980,
            1965,1967,34374,39726,43782};
        Set<Integer> seen = new LinkedHashSet<>(); for (int id : items) seen.add(id);
        for (int id : seen) {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            StringBuilder params = new StringBuilder();
            if (d.clientScriptData != null) for (Map.Entry<Integer, Object> e : d.clientScriptData.entrySet()) params.append(e.getKey()).append('=').append(e.getValue()).append(' ');
            System.out.println("ITEM " + id + "\t" + d.name + "\tstack=" + d.isStackable() + "\tnoted=" + d.isNoted() + "\tequipSlot=" + d.getEquipSlot() + "\topts=" + Arrays.toString(d.inventoryOptions) + "\tparams=" + params);
        }
    }
}
