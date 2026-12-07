package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectData;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.network.io.InputStream;
import java.nio.file.Paths;
import java.util.*;

/**
 * SKILLS15 hunter: world-wide map placement search. Decodes every map square's loc file (index 5 file 0) of the read-only
 * 950 cache without loading regions and prints the tiles of the requested object ids (or of objects whose name contains
 * the given word). Args: cache ids=a,b,c-d name=word [limit=N]
 */
public class Native950HunterSkills15Locate {
    public static void main(String[] a) throws Exception {
        Cache.initFlatReadOnly(Paths.get(a[0]));
        Set<Integer> ids = new HashSet<>(); List<String> names = new ArrayList<>(); int limit = 40;
        for (int i = 1; i < a.length; i++) {
            if (a[i].startsWith("ids=")) for (String s : a[i].substring(4).split(",")) {
                if (s.contains("-")) { String[] r = s.split("-"); for (int x = Integer.parseInt(r[0]); x <= Integer.parseInt(r[1]); x++) ids.add(x); }
                else ids.add(Integer.parseInt(s));
            } else if (a[i].startsWith("name=")) names.add(a[i].substring(5).toLowerCase(Locale.ROOT));
            else if (a[i].startsWith("limit=")) limit = Integer.parseInt(a[i].substring(6));
        }
        com.rs.cache.filestore.store.Index index = Cache.STORE.getIndexes()[5];
        Map<Integer, Integer> counts = new TreeMap<>(); Map<Integer, List<String>> tiles = new TreeMap<>();
        Map<Integer, Boolean> nameHit = new HashMap<>();
        for (int rx = 0; rx < 128; rx++) for (int ry = 0; ry < 256; ry++) {
            int archive = rx | ry << 7;
            if (!index.fileExists(archive, 0)) continue;
            byte[] data = index.getFile(archive, 0);
            if (data == null) continue;
            InputStream s = new InputStream(data, true);
            int objectId = -1, incr;
            try {
                while ((incr = s.readSmart2()) != 0) {
                    objectId += incr; int location = 0, incr2;
                    while ((incr2 = s.readUnsignedSmart()) != 0) {
                        location += incr2 - 1;
                        int lx = location >> 6 & 63, ly = location & 63, plane = location >> 12;
                        ObjectData od = new ObjectData(s);
                        boolean hit = ids.contains(objectId);
                        if (!hit && !names.isEmpty()) {
                            Boolean h = nameHit.get(objectId);
                            if (h == null) { String n = String.valueOf(ObjectDefinitions.getObjectDefinitions(objectId).name).toLowerCase(Locale.ROOT); h = false; for (String w : names) if (n.contains(w)) h = true; nameHit.put(objectId, h); }
                            hit = h;
                        }
                        if (!hit) continue;
                        counts.merge(objectId, 1, Integer::sum);
                        List<String> l = tiles.computeIfAbsent(objectId, k -> new ArrayList<>());
                        if (l.size() < limit) l.add((rx * 64 + lx) + "," + (ry * 64 + ly) + "," + plane + "/t" + od.type + "r" + od.rotation);
                    }
                }
            } catch (RuntimeException e) { System.out.println("decode fail archive " + archive + ": " + e); }
        }
        for (Map.Entry<Integer, Integer> e : counts.entrySet()) {
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(e.getKey());
            System.out.println(e.getKey() + "\t'" + d.name + "'\t" + Arrays.toString(d.options) + "\tn=" + e.getValue() + "\t" + tiles.get(e.getKey()));
        }
    }
}
