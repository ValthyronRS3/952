import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.VarBitDefinitions;
import java.nio.file.Paths;
import java.util.Arrays;

/**
 * Jungle Potion (key 66), verification round 2: the ten Tai Bwo Wannai villager multi-NPCs 2504-2531 (every third id)
 * and their children, and the varbits 16203-16212 that draw them.
 */
public final class JunglePotionVillagerProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int multi = 2504; multi <= 2531; multi += 3) {
            for (int id = multi; id <= multi + 2; id++) {
                NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
                System.out.println("npc " + id + "\t" + d.getName() + "\topts=" + Arrays.toString(d.menuOptions) + "\ttransform=" + Arrays.toString(d.transformTo)
                        + " varp=" + d.varId + " varbit=" + d.varbitId);
            }
        }
        for (int v = 16203; v <= 16212; v++) {
            VarBitDefinitions b = VarBitDefinitions.getClientVarpBitDefinitions(v);
            System.out.println("varbit " + v + "\tvarp=" + b.baseVar + " bits=" + b.startBit + "-" + b.endBit + " domain=" + b.varDomain);
        }
        System.exit(0);
    }
}
