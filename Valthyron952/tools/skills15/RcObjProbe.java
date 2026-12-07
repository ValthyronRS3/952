import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectDefinitions;
import java.nio.file.Paths;
import java.util.*;

/** SKILLS15 runecrafting: object names, sizes, options, transforms for the given ids. */
public class RcObjProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int i = 1; i < args.length; i++) for (String s : args[i].split(",")) {
            int id = Integer.parseInt(s.trim());
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
            System.out.println("OBJ " + id + " name=" + d.name + " size=" + d.sizeX + "x" + d.sizeY + " options=" + Arrays.toString(d.options)
                + " transforms=" + (d.transforms == null ? "null" : Arrays.toString(Arrays.copyOf(d.transforms, Math.min(16, d.transforms.length)))) + " varbit=" + d.configFileId + " varp=" + d.configId + " anim=" + Arrays.toString(d.objectAnimation));
        }
        System.exit(0);
    }
}
