package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ObjectData;
import com.rs.cache.loaders.ObjectDefinitions;
import com.rs.network.io.InputStream;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;

/**
 * SKILLS15 woodcutting: fast read-only decode of every map location group (index 5, file 0) - no World, no
 * clipping - listing every placed loc whose definition (or a transform child) offers a woodcutting operation.
 * Also prints the definitions of explicit ids (def=a,b,c).
 * Usage: Native950WoodcuttingSkills15LocScan <cache> <out.tsv> [def=id,id,...]
 */
public final class Native950WoodcuttingSkills15LocScan {
    private static final Set<String> OPS = new HashSet<>(Arrays.asList("chop", "chop down", "cut", "cut down", "chop-down", "chop tree", "cut branch", "hack"));
    private static final Map<Integer, String> OP_CACHE = new HashMap<>();

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int i = 2; i < args.length; i++) if (args[i].startsWith("def=")) for (String s : args[i].substring(4).split(",")) dump(Integer.parseInt(s.trim()));
        for (int i = 2; i < args.length; i++) if (args[i].startsWith("names=")) {
            String regex = args[i].substring(6);
            int max = Cache.STORE.getIndexes()[16].getLastArchiveId() * 256 + 256;
            for (int id = 0; id < max; id++) {
                try { ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id); if (d != null && d.loaded && d.name != null && d.name.matches(regex)) dump(id); } catch (Throwable t) { }
            }
        }
        if ("-".equals(args[1])) { System.exit(0); }
        com.rs.cache.filestore.store.Index index = Cache.STORE.getIndexes()[5];
        TreeMap<Integer, List<String>> placed = new TreeMap<>();
        int groups = 0;
        for (int rx = 0; rx < 128; rx++) for (int ry = 0; ry < 256; ry++) {
            int archive = rx | ry << 7;
            byte[] data;
            try { if (!index.fileExists(archive, 0)) continue; data = index.getFile(archive, 0); } catch (Throwable t) { continue; }
            if (data == null) continue;
            groups++;
            try {
                InputStream in = new InputStream(data, true);
                int id = -1, incr;
                while ((incr = in.readSmart2()) != 0) {
                    id += incr;
                    int loc = 0, incr2;
                    while ((incr2 = in.readUnsignedSmart()) != 0) {
                        loc += incr2 - 1;
                        int lx = loc >> 6 & 0x3f, ly = loc & 0x3f, plane = loc >> 12;
                        ObjectData od = new ObjectData(in);
                        String op = op(id);
                        if (op == null) continue;
                        placed.computeIfAbsent(id, k -> new ArrayList<>()).add((rx * 64 + lx) + "," + (ry * 64 + ly) + "," + plane + "/t" + od.type + "/r" + od.rotation);
                    }
                }
            } catch (Throwable t) { System.out.println("decode fail group " + archive + ": " + t); }
        }
        List<String> lines = new ArrayList<>();
        lines.add("# groups decoded: " + groups);
        lines.add("id\tname\top\tplaced\tsamples");
        for (Map.Entry<Integer, List<String>> e : placed.entrySet()) {
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(e.getKey());
            List<String> v = e.getValue();
            lines.add(e.getKey() + "\t" + d.name + "\t" + op(e.getKey()) + "\t" + v.size() + "\t" + v.subList(0, Math.min(10, v.size())));
        }
        Files.write(Paths.get(args[1]), lines, StandardCharsets.UTF_8);
        System.out.println("PASS: " + groups + " location groups, " + placed.size() + " choppable loc ids");
        System.exit(0);
    }

    static String op(int id) {
        if (OP_CACHE.containsKey(id)) return OP_CACHE.get(id);
        String out = null;
        try {
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
            out = own(d);
            if (out == null && d.transforms != null) for (int c : d.transforms) {
                if (c < 0) continue;
                String co = own(ObjectDefinitions.getObjectDefinitions(c));
                if (co != null) { out = "child" + c + "(" + ObjectDefinitions.getObjectDefinitions(c).name + "):" + co; break; }
            }
        } catch (Throwable t) { out = null; }
        OP_CACHE.put(id, out);
        return out;
    }

    static String own(ObjectDefinitions d) {
        if (d == null || !d.loaded || d.options == null) return null;
        for (String o : d.options) if (o != null && OPS.contains(o.toLowerCase())) return o;
        return null;
    }

    static void dump(int id) {
        ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
        System.out.println("def\t" + id + "\t" + d.name + "\topts=" + Arrays.toString(d.options) + "\tsize=" + d.sizeX + "x" + d.sizeY
                + "\ttransforms=" + Arrays.toString(d.transforms) + "\tvarbit=" + d.configFileId + "\tvarp=" + d.configId + "\tanims=" + Arrays.toString(d.objectAnimation));
    }
}
