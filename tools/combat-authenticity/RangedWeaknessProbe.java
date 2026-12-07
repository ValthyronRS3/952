import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.player.client.Native950RangedWeapons;
import java.nio.file.Paths;

/** Read-only check separating the roster's projectile column from runtime attack affinity. */
public class RangedWeaknessProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int id : new int[]{841,9185,863,9705}) {
            ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);
            Native950RangedWeapons.Profile p=Native950RangedWeapons.resolve(id);
            System.out.println(id+" "+d.getName()+" item2853="+d.getCSOpcode(2853,-999)
                +" runtimeAttackType="+(p==null?"unresolved":p.attackType));
        }
        System.exit(0);
    }
}
