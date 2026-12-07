import com.rs.cache.Cache;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import java.nio.file.Paths;
import java.util.*;

/** SKILLS15 agility: lists every layout slot of enum 7716 (key -> struct, name param 3493, wrapper 3503, host 3505). */
public class AgSlots {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        RS3ClientScriptMap m = RS3ClientScriptMap.getMap(7716);
        for (Map.Entry<Long, Object> e : new TreeMap<>(m.getValues()).entrySet()) {
            if (!(e.getValue() instanceof Integer)) continue;
            RS3GeneralRequirementMap s = RS3GeneralRequirementMap.getMap((Integer) e.getValue());
            if (s == null) continue;
            Object w = s.getValue(3503), h = s.getValue(3505);
            System.out.println(e.getKey() + "\t" + e.getValue() + "\t" + s.getValue(3493) + "\tw=" + (w instanceof Integer ? (((Integer) w) >> 16) + ":" + (((Integer) w) & 0xffff) : w)
                    + "\th=" + (h instanceof Integer ? (((Integer) h) >> 16) + ":" + (((Integer) h) & 0xffff) : h));
        }
    }
}
