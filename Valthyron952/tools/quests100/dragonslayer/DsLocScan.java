import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectData;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.network.io.InputStream;
import com.rs.utils.Utils;

import java.nio.file.Paths;
import java.util.HashSet;
import java.util.Set;

/**
 * Dragon Slayer survey: scans every map square's loc file for the given object ids (or names with "name:<text>") and
 * prints absolute tiles (plane before the bridge flag). Args: cache id|name:text ...
 */
public final class DsLocScan {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Set<Integer> ids = new HashSet<>(); Set<String> names = new HashSet<>(), exact = new HashSet<>();
        for (int i = 1; i < args.length; i++) { if (args[i].startsWith("name:")) names.add(args[i].substring(5).toLowerCase()); else if (args[i].startsWith("exact:")) exact.add(args[i].substring(6).toLowerCase()); else ids.add(Integer.parseInt(args[i])); }
        com.rs.cache.filestore.store.Index index = Cache.STORE.getIndexes()[5];
        int found = 0;
        for (int rx = 0; rx < 256; rx++) for (int ry = 0; ry < 256; ry++) {
            int archive = Utils.getMapArchiveId(rx, ry);
            if (archive < 0 || !index.fileExists(archive, 0)) continue;
            byte[] data; try { data = index.getFile(archive, 0); } catch (Throwable t) { continue; }
            if (data == null) continue;
            try {
                InputStream in = new InputStream(data, true);
                int objectId = -1, incr;
                while ((incr = in.readSmart2()) != 0) {
                    objectId += incr; int location = 0, incr2;
                    while ((incr2 = in.readUnsignedSmart()) != 0) {
                        location += incr2 - 1;
                        int lx = location >> 6 & 0x3f, ly = location & 0x3f, plane = location >> 12;
                        ObjectData od = new ObjectData(in);
                        boolean hit = ids.contains(objectId);
                        if (!hit && !(names.isEmpty() && exact.isEmpty())) {
                            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(objectId);
                            String n = d == null || d.name == null ? "" : d.name.toLowerCase();
                            for (String s : names) if (n.contains(s)) hit = true;
                            if (exact.contains(n)) hit = true;
                        }
                        if (hit && found++ < 4000) {
                            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(objectId);
                            System.out.println((rx * 64 + lx) + "," + (ry * 64 + ly) + "," + plane + " id " + objectId + " '" + d.name + "' type " + od.type + " rot " + od.rotation
                                    + " ops " + java.util.Arrays.toString(d.options) + (d.transforms != null ? " varp " + d.configId + " varbit " + d.configFileId + " -> " + java.util.Arrays.toString(d.transforms) : ""));
                        }
                    }
                }
            } catch (Throwable t) { System.out.println("region " + rx + "," + ry + " " + t); }
        }
        System.out.println("found " + found);
        System.exit(0);
    }
}
