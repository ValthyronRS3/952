import com.rs.cache.Cache;
import com.rs.cache.loaders.GeneralRequirementMap;
import com.rs.cache.loaders.VarBitDefinitions;
import java.nio.file.Paths;
import java.util.*;

/** combatmath r6: what the Settings > Gameplay combat-mode checkbox structs (41598, 41599, 6371) bind to. Read-only. */
public final class R6CmSettingsProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int id : new int[]{41598, 41599, 6371}) {
            GeneralRequirementMap m = GeneralRequirementMap.getMap(id);
            System.out.println("struct " + id + " = " + m.getValues());
        }
        for (int varbit : new int[]{27168, 27169}) {
            VarBitDefinitions d = VarBitDefinitions.getClientVarpBitDefinitions(varbit);
            System.out.println("varbit " + varbit + " -> varp " + d.baseVar + " bits " + d.startBit + ".." + d.endBit);
        }
        System.exit(0);
    }
}
