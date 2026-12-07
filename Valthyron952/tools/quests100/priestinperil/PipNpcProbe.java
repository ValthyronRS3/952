import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import java.nio.file.Paths;
import java.util.Arrays;

/** Priest in Peril survey: NPC definitions (name, options, level, size, multi-NPC table, head models). Args: cache ids... */
public final class PipNpcProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int i = 1; i < args.length; i++) {
            int id = Integer.parseInt(args[i]);
            NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
            System.out.println(id + "\t" + d.name + "\tlvl " + d.combatLevel + "\tsize " + d.size + "\topts " + Arrays.toString(d.menuOptions)
                    + (d.transformTo != null ? "\tmulti varbit " + d.varbitId + " varp " + d.varId + " -> " + Arrays.toString(d.transformTo) : "")
                    + "\theads " + Arrays.toString(d.headModels)
                    + "\tparams " + (d.clientScriptData == null ? "{}" : d.clientScriptData.toString()));
        }
        System.exit(0);
    }
}
