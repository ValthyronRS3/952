import com.rs.cache.Cache;
import com.rs.cache.loaders.ItemDefinitions;
import java.nio.file.Paths;
import java.util.*;

/** Dumps the quest XP lamps 41350-41396: name, inventory options and every param. */
public final class LampProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int id = 41340; id <= 41400; id++) {
            ItemDefinitions d = ItemDefinitions.getItemDefinitions(id);
            if (d == null) continue;
            StringBuilder s = new StringBuilder();
            s.append(id).append('\t').append(d.getName()).append("\topts=").append(Arrays.toString(d.inventoryOptions));
            java.lang.reflect.Field f = null;
            for (Class<?> c = d.getClass(); c != null && f == null; c = c.getSuperclass())
                for (java.lang.reflect.Field x : c.getDeclaredFields()) if (x.getType() == HashMap.class || Map.class.isAssignableFrom(x.getType())) { if (x.getName().toLowerCase().contains("clientscript") || x.getName().toLowerCase().contains("param") || x.getName().toLowerCase().contains("cs")) { f = x; break; } }
            if (f != null) { f.setAccessible(true); Object m = f.get(d); s.append("\t").append(f.getName()).append('=').append(m == null ? "{}" : new TreeMap<Object,Object>((Map<?,?>) m)); }
            System.out.println(s);
        }
        System.exit(0);
    }
}
