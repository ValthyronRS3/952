package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectData;
import com.rs.network.io.InputStream;
import com.rs.utils.Utils;
import java.nio.file.Paths;
import java.util.*;

/** w1fix tooling: every map placement of the given object ids (raw map plane), decoded like Region.loadMapObjects. */
public final class W1ObjectWhereProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Set<Integer> wanted = new HashSet<>();
        for (String s : args[1].split(",")) if (!s.trim().isEmpty()) wanted.add(Integer.parseInt(s.trim()));
        Map<Integer, List<String>> hits = new TreeMap<>();
        com.rs.cache.filestore.store.Index index = Cache.STORE.getIndexes()[5];
        for (int rx = 0; rx < 256; rx++) for (int ry = 0; ry < 256; ry++) {
            int archive = Utils.getMapArchiveId(rx, ry);
            if (archive < 0 || !index.fileExists(archive, 0)) continue;
            byte[] data = index.getFile(archive, 0);
            if (data == null) continue;
            InputStream in = new InputStream(data, true);
            int id = -1, incr;
            while ((incr = in.readSmart2()) != 0) {
                id += incr; int location = 0, incr2;
                while ((incr2 = in.readUnsignedSmart()) != 0) {
                    location += incr2 - 1;
                    ObjectData od = new ObjectData(in);
                    if (!wanted.contains(id)) continue;
                    int x = (location >> 6 & 0x3f) + rx * 64, y = (location & 0x3f) + ry * 64, plane = location >> 12;
                    hits.computeIfAbsent(id, k -> new ArrayList<>()).add(x + "," + y + "," + plane + " t" + od.type);
                }
            }
        }
        for (int id : wanted) {
            List<String> h = hits.getOrDefault(id, Collections.emptyList());
            System.out.println("OBJ " + id + " count=" + h.size() + " " + h);
        }
    }
}
