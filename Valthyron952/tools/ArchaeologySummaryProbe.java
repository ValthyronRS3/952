import com.rs.cache.Cache;
import java.nio.file.Paths;
import java.lang.reflect.*;

/** Prints the runtime size of every fourth-pass Archaeology table, for the report. args: <cache> */
public final class ArchaeologySummaryProbe {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        Class<?> data = Class.forName("com.rs.game.player.client.Native950ArchaeologyData");
        Class<?> arch = Class.forName("com.rs.game.player.client.Native950Archaeology");
        Method verify = arch.getMethod("verifyCacheBindings");
        verify.invoke(null);
        System.out.println("verifyCacheBindings: OK");
        System.out.println("hotspots=" + size(data, "hotspots"));
        System.out.println("materials=" + ((int[]) call(data, "materialIds")).length);
        System.out.println("materialCaches=" + size(data, "caches"));
        System.out.println("depletedCacheShells=" + ((int[]) call(data, "depletedCaches")).length);
        System.out.println("screeningSoils=" + size(data, "soils"));
        System.out.println("restorations=" + size(arch, "recipes"));
        Method chrono = arch.getDeclaredMethod("chronotes");chrono.setAccessible(true);
        System.out.println("chronoteRows=" + ((java.util.Map<?,?>) chrono.invoke(null)).size());
        int placed = 0;
        Method placements = data.getDeclaredMethod("placements", int.class);placements.setAccessible(true);
        for (int region = 0; region <= 0xffff; region++) placed += ((java.util.List<?>) placements.invoke(null, region)).size();
        System.out.println("placements=" + placed);
        java.util.List<?> rows = (java.util.List<?>) call(data, "hotspots");
        int min = 120, max = 1;java.util.TreeSet<Integer> levels = new java.util.TreeSet<>();
        for (Object row : rows) {
            Field field = row.getClass().getDeclaredField("level");field.setAccessible(true);
            int level = field.getInt(row);
            levels.add(level);min = Math.min(min, level);max = Math.max(max, level);
        }
        System.out.println("hotspotLevels=" + min + ".." + max + " distinct=" + levels.size());
    }
    static Object call(Class<?> owner, String name) throws Exception {
        Method m = owner.getDeclaredMethod(name);m.setAccessible(true);return m.invoke(null);
    }
    static int size(Class<?> owner, String name) throws Exception {
        Object v = call(owner, name);
        return v instanceof java.util.Collection ? ((java.util.Collection<?>) v).size() : -1;
    }
}
