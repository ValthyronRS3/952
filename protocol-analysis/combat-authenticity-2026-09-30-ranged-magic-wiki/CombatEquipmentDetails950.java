import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import com.rs.game.player.client.Native950CacheItems;
import java.nio.file.Paths;
import java.util.TreeMap;

/** Read-only exact item params and options, for equipment passive derivation. */
public final class CombatEquipmentDetails950 {
    public static void main(String[] args)throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for(int i=1;i<args.length;i++) {
            int id=Integer.parseInt(args[i]);ItemDefinitions d=Native950CacheItems.definition(id);
            System.out.println(id+" "+d.getName()+" options="+java.util.Arrays.toString(d.inventoryOptions));
            System.out.println(new TreeMap<Integer,Object>(d.clientScriptData));
        }
    }
}
