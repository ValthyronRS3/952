import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import com.rs.cache.loaders.GeneralRequirementMap;
import java.nio.file.Paths;
import java.util.Map;
import java.util.TreeMap;

public class PrayerCatalogueProbe {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        for (int e : new int[]{6759, 6760}) {
            ClientScriptMap map = ClientScriptMap.getMap(e);
            System.out.println("ENUM " + e + " size " + map.getSize());
            for (int row = 0; row < map.getSize(); row++) {
                int sid = map.getIntValue(row);
                dump("row " + row, sid);
                GeneralRequirementMap s = GeneralRequirementMap.getMap(sid);
                if (s.getValues().containsKey(2964L)) {
                    for (long k : new long[]{2964, 2966, 2968}) if (s.getValues().containsKey(k)) dump("   tier", s.getIntValue(k));
                }
            }
        }
    }
    static void dump(String label, int sid) {
        GeneralRequirementMap s = GeneralRequirementMap.getMap(sid);
        StringBuilder b = new StringBuilder(label + " struct " + sid + ":");
        for (Map.Entry<Long, Object> en : new TreeMap<Long, Object>(s.getValues()).entrySet()) {
            Object v = en.getValue(); String str = String.valueOf(v);
            if (str.length() > 40) str = str.substring(0, 40);
            b.append(' ').append(en.getKey()).append('=').append(str);
        }
        System.out.println(b);
    }
}
