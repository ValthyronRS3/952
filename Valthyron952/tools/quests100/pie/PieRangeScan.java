import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;

import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Locale;

/**
 * Let Them Eat Pie survey ("You can also cook it on any other range"): every object definition the Cooking skill would treat as a
 * range (loaded, not a multiloc, 1-16 tiles, named, a Cook/Cook-at/Cook-on option, not a fire by name), i.e.
 * Native950Cooking.isCookingObject minus the fires Native950CookingTable.kind classifies as FIRE.
 */
public final class PieRangeScan {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        int last = Integer.parseInt(a[1]);
        StringBuilder ids = new StringBuilder();
        int n = 0;
        for (int id = 0; id <= last; id++) {
            ObjectDefinitions d;
            try { d = ObjectDefinitions.getObjectDefinitions(id); } catch (RuntimeException missing) { continue; }
            if (d == null || !d.loaded || d.transforms != null || d.sizeX < 1 || d.sizeY < 1 || d.sizeX > 16 || d.sizeY > 16) continue;
            if (d.name == null || "null".equalsIgnoreCase(d.name)) continue;
            boolean cook = false;
            if (d.options != null) for (String o : d.options) if (o != null) {
                String s = o.trim().replace('-', ' ').toLowerCase(Locale.ROOT);
                if (s.equals("cook") || s.equals("cook at") || s.equals("cook on")) cook = true;
            }
            if (!cook) continue;
            String name = d.name.toLowerCase(Locale.ROOT);
            boolean fire = name.contains("fire") || name.contains("campfire") || name.contains("sulphur") || name.contains("bonfire") || name.contains("pyre");
            System.out.println(id + "\t" + d.name + "\t" + Arrays.toString(d.options) + "\t" + d.sizeX + "x" + d.sizeY + (fire ? "\tFIRE" : ""));
            if (!fire) { ids.append(ids.length() == 0 ? "" : ",").append(id); n++; }
        }
        System.out.println("ranges=" + n);
        System.out.println(ids);
        System.exit(0);
    }
}
