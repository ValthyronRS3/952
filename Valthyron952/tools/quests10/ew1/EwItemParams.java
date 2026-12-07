import com.rs.cache.Cache;
import com.rs.cache.loaders.*;
import java.nio.file.Paths;

public final class EwItemParams {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int id : new int[]{2890, 2886, 9715, 2887, 2893, 2892}) {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            System.out.println(id + " " + d.name + " params=" + d.clientScriptData);
        }
        System.exit(0);
    }
}
