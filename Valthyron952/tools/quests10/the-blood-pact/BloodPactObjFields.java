import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.nio.file.Paths;
import java.util.Arrays;

/** Read-only: every instance field of the given object definitions. */
public final class BloodPactObjFields {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int a = 1; a < args.length; a++) {
            int id = Integer.parseInt(args[a]);
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
            StringBuilder sb = new StringBuilder("OBJECT " + id + ":");
            for (Class<?> c = d.getClass(); c != null && c != Object.class; c = c.getSuperclass())
                for (Field f : c.getDeclaredFields()) {
                    if (Modifier.isStatic(f.getModifiers())) continue;
                    f.setAccessible(true);
                    Object v = f.get(d);
                    String s = v == null ? "null" : v.getClass().isArray() ? (v instanceof int[] ? Arrays.toString((int[]) v) : v instanceof short[] ? "short[" + ((short[]) v).length + "]" : v instanceof byte[] ? Arrays.toString((byte[]) v) : v instanceof Object[] ? Arrays.deepToString((Object[]) v) : "arr") : String.valueOf(v);
                    if (s.length() > 120) s = s.substring(0, 120) + "...";
                    sb.append(' ').append(f.getName()).append('=').append(s);
                }
            System.out.println(sb);
        }
        System.exit(0);
    }
}
