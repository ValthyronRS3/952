import com.rs.cache.Cache;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import java.nio.file.Paths;
import java.util.TreeMap;

/** Read-only inventory of every retail boss HUD and named Beasts guide in the paired cache. */
public final class BossHudScan {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int count = 0;
        for (int id = 0; id < 100000; id++) {
            RS3GeneralRequirementMap m = RS3GeneralRequirementMap.getMap(id);
            if (m.getValue(8849) instanceof String) {
                System.out.println("HUD\t" + id + "\t" + new TreeMap<>(m.getValues()));
                count++;
            }
            if (m.getValue(4832) instanceof String)
                System.out.println("GUIDE\t" + id + "\t" + new TreeMap<>(m.getValues()));
        }
        System.out.println("HUD_COUNT\t" + count);
        System.exit(0);
    }
}
