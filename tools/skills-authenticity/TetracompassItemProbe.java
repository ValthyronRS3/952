import java.nio.file.Paths;
import java.util.Arrays;
import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
public final class TetracompassItemProbe {
 public static void main(String[] args)throws Exception {Cache.initFlatReadOnly(Paths.get(args[0]));for(int id:new int[]{49956,49957,49958}){ItemDefinitions d=ItemDefinitions.getItemDefinitions(id);System.out.println(id+" "+d.name+" "+Arrays.toString(d.inventoryOptions));}}
}
