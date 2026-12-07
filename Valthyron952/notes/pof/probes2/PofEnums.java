import com.rs.cache.Cache;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;
import com.rs.cache.loaders.rs3.RS3GeneralRequirementMap;
import java.nio.file.Paths;
import java.util.*;

/** e <enum ids...>: enum contents (struct values resolved: s <param>); s <struct ids...>: struct params. */
public final class PofEnums {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        String mode = a[1];
        int param = -1; int start = 2;
        if (mode.equals("es")) { param = Integer.parseInt(a[2]); start = 3; }
        for (int k = start; k < a.length; k++) {
            int lo, hi; String s = a[k];
            if (s.contains("-")) { lo = Integer.parseInt(s.split("-")[0]); hi = Integer.parseInt(s.split("-")[1]); } else lo = hi = Integer.parseInt(s);
            for (int id = lo; id <= hi; id++) {
                if (mode.startsWith("e")) {
                    RS3ClientScriptMap m = RS3ClientScriptMap.getMap(id);
                    if (m == null) { System.out.println("enum " + id + " null"); continue; }
                    TreeMap<Long, Object> sorted = new TreeMap<>(m.getValues());
                    StringBuilder b = new StringBuilder("enum " + id + " size " + m.getSize() + " default " + m.getDefaultStringValue() + ": ");
                    for (Map.Entry<Long, Object> e : sorted.entrySet()) {
                        b.append(e.getKey()).append('=').append(e.getValue());
                        if (param >= 0 && e.getValue() instanceof Integer) {
                            RS3GeneralRequirementMap st = RS3GeneralRequirementMap.getMap((Integer) e.getValue());
                            if (st != null) b.append('(').append(st.getValue(param)).append(')');
                        }
                        b.append("; ");
                    }
                    System.out.println(b);
                } else {
                    RS3GeneralRequirementMap st = RS3GeneralRequirementMap.getMap(id);
                    System.out.println("struct " + id + " " + (st == null ? null : new TreeMap<>(st.getValues())));
                }
            }
        }
    }
}
