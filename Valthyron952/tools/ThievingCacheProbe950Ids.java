import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.game.player.client.Native950IdValidity;
import java.nio.file.Paths;
import java.util.*;

/** Read-only 950 cache dump of specific NPC and object ids named in the thieving audit. */
public final class ThievingCacheProbe950Ids {
    static String v(Native950IdValidity.Kind k, int id) { try { return String.valueOf(Native950IdValidity.get().verdict(k, id)); } catch (Throwable t) { return "?"; } }
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int[] npcs = {1911, 13195, 13212, 13213, 1710, 1711, 1712, 1716, 1717, 4318, 4320, 2462, 1759, 1761, 2249, 2250, 2251, 2371, 6004, 6564, 6604, 6605, 8122, 9676, 9677, 23142, 23143, 23144, 365, 1377, 20130, 20132, 20329, 20337, 20345, 20353, 20146, 20154, 20138, 19850, 19831, 22418, 1904, 1927, 1928, 1929, 1930, 7399, 15818, 2123, 2125, 14935, 17477, 17478, 17479, 17480, 22056, 5606, 2367, 22658, 22659, 3299, 15854, 17384, 15853, 2699, 2704, 2705, 22937, 22938, 23028, 1305, 11271, 34, 8250, 1086, 3224, 22603, 22604, 26644, 26650, 30855, 30858, 15920, 15914};
        for (int id : npcs) {
            NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
            System.out.println("NPC\t" + id + "\t" + d.name + "\t" + d.combatLevel + "\t" + d.size + "\t" + Arrays.toString(d.menuOptions) + "\t"
                    + (d.transformTo != null ? "transform" + Arrays.toString(d.transformTo) : "-") + "\t" + v(Native950IdValidity.Kind.NPC, id) + "\t" + (d.decodeFailure == null ? "ok" : d.decodeFailure));
        }
        int[] objs = {7235, 52306, 52307, 64296, 29401, 29402, 34756, 48850, 52423, 89309, 104736, 111233, 111234, 111243, 116481, 119372, 119373, 126626, 134525, 134526, 134587, 134588, 138242, 95867, 95868, 22728, 22729,
                15, 16, 17, 18, 19, 20, 629, 632, 634, 2046, 2047, 2106, 2566, 2567, 4276, 5430, 5431, 6162, 6572, 16524, 19810, 20344, 20345, 20348, 20349, 20331, 20332, 22772, 35437, 56846, 76254, 107472, 107473, 107478, 107480, 108619, 108620, 108621, 109486, 109487, 133807, 133808, 136190, 135505, 135506, 135507, 96299, 96300, 96302, 95781, 135635, 6165, 61837, 61838, 75887, 104421, 66693, 66695, 66697, 66699, 66701, 135637, 135639, 134686, 134688, 134690, 134692, 134694, 134696, 34381, 34385, 2792, 2793, 73972,
                2552, 2553, 2554, 2555, 2556, 2557, 2558, 2559, 4799, 4800, 7246, 9565, 15755, 15759, 34812, 40186, 40904, 65717, 5501, 111230, 44229, 89604, 134680, 134681, 134682, 134683, 134684, 135716, 135717, 135724, 135725, 135722, 135723, 135726, 135727, 135718, 135719, 135728, 135729, 135720, 135721, 6448, 2360, 2361, 2380, 2403, 2404, 3266, 3268};
        for (int id : objs) {
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
            System.out.println("OBJ\t" + id + "\t" + d.name + "\t" + Arrays.toString(d.options) + "\t" + d.sizeX + "x" + d.sizeY + "\t"
                    + (d.transforms != null ? "transform" + Arrays.toString(d.transforms) : "-") + "\t" + v(Native950IdValidity.Kind.OBJECT, id) + "\tloaded=" + d.loaded);
        }
    }
}
