import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import java.nio.file.Paths;
import java.util.*;

/** Print definition facts for given ids, or for every definition whose name matches (prefix 'name:'). */
public class NavigationDefsProbe {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        for (int i = 1; i < a.length; i++) {
            String arg = a[i];
            if (arg.startsWith("name:")) {
                String want = arg.substring(5).toLowerCase();
                for (int id = 0; id < 150000; id++) {
                    ObjectDefinitions d; try { d = ObjectDefinitions.getObjectDefinitions(id); } catch (Throwable t) { continue; }
                    if (d == null || d.name == null || !d.name.toLowerCase().equals(want)) continue;
                    if (d.options == null) continue; boolean any=false; for (String o : d.options) if (o != null && !"null".equals(o)) any=true; if(!any)continue;
                    print(id, d);
                }
            } else if (arg.startsWith("range:")) {
                String[] p = arg.substring(6).split("-");
                for (int id = Integer.parseInt(p[0]); id <= Integer.parseInt(p[1]); id++) {
                    ObjectDefinitions d; try { d = ObjectDefinitions.getObjectDefinitions(id); } catch (Throwable t) { continue; }
                    if (d == null) continue; print(id, d);
                }
            } else {
                int id = Integer.parseInt(arg);
                ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
                print(id, d);
            }
        }
    }
    static void print(int id, ObjectDefinitions d) {
        StringBuilder opts = new StringBuilder();
        if (d.options != null) for (int i = 0; i < d.options.length; i++) { if (i > 0) opts.append('|'); opts.append(d.options[i] == null ? "" : d.options[i]); }
        System.out.println("DEF " + id + "\t" + d.name + "\t" + opts + "\tsize=" + d.sizeX + "x" + d.sizeY + "\tclip=" + d.clipType + "\ttransforms=" + Arrays.toString(d.transforms));
    }
}
