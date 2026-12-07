package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.filestore.store.Index;
import com.rs.cache.loaders.AnimationDefinitions;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Stream npcanim: group every 950 sequence by the FRAME ARCHIVE (skeleton) its frames come from,
 * so a creature's own BAS movement sequences name the whole set of sequences built on that
 * creature's skeleton. Prints the group for each sequence id given on the command line.
 */
public final class SkeletonGroupProbe {
    private SkeletonGroupProbe() { }

    static final class Seq {
        int id; TreeSet<Integer> archives = new TreeSet<Integer>();
        int frames; int cycles; int modern25, modern26a, modern26b, modern27;
        String params = "";
        int rightHand = -1, leftHand = -1;
    }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Index seqIdx = Cache.STORE.getIndexes()[20];
        int last = seqIdx.getLastArchiveId();
        Map<Integer, Seq> all = new LinkedHashMap<Integer, Seq>();
        Map<Integer, List<Integer>> byArchive = new TreeMap<Integer, List<Integer>>();
        Map<Integer, List<Integer>> byModern25 = new TreeMap<Integer, List<Integer>>();
        int noFrames = 0;
        for (int g = 0; g <= last; g++) {
            int lf;
            try { lf = seqIdx.getLastFileId(g); } catch (RuntimeException broken) { continue; }
            for (int f = 0; f <= lf && f < 128; f++) {
                byte[] raw;
                try { raw = seqIdx.getFile(g, f); } catch (RuntimeException broken) { continue; }
                if (raw == null) continue;
                int id = (g << 7) | f;
                AnimationDefinitions d;
                try { d = AnimationDefinitions.decodeStrict947(id, raw, null); } catch (RuntimeException bad) { continue; }
                Seq s = new Seq();
                s.id = id;
                s.modern25 = d.modernInt25; s.modern26a = d.modernInt26a;
                s.modern26b = d.modernInt26b; s.modern27 = d.modernInt27;
                s.rightHand = d.rightHandItem; s.leftHand = d.leftHandItem;
                if (d.anIntArray2139 != null) {
                    s.frames = d.anIntArray2139.length;
                    for (int frame : d.anIntArray2139) s.archives.add(Integer.valueOf(frame >>> 16));
                }
                if (d.anIntArray2153 != null) for (int c : d.anIntArray2153) s.cycles += c;
                s.cycles += d.modernInt26b;
                if (d.clientScriptData != null && !d.clientScriptData.isEmpty()) {
                    TreeMap<Integer, Object> sorted = new TreeMap<Integer, Object>();
                    for (Map.Entry<Integer, Object> e : d.clientScriptData.entrySet()) sorted.put(e.getKey(), e.getValue());
                    s.params = sorted.toString();
                }
                all.put(Integer.valueOf(id), s);
                if (s.archives.isEmpty()) noFrames++;
                for (Integer a : s.archives) {
                    List<Integer> list = byArchive.get(a);
                    if (list == null) { list = new ArrayList<Integer>(); byArchive.put(a, list); }
                    list.add(Integer.valueOf(id));
                }
                if (d.modernInt25 >= 0) {
                    List<Integer> list = byModern25.get(Integer.valueOf(d.modernInt25));
                    if (list == null) { list = new ArrayList<Integer>(); byModern25.put(Integer.valueOf(d.modernInt25), list); }
                    list.add(Integer.valueOf(id));
                }
            }
        }
        System.out.println("sequences=" + all.size() + " withoutFrameList=" + noFrames
                + " distinctFrameArchives=" + byArchive.size() + " distinctModern25=" + byModern25.size());

        for (int i = 1; i < args.length; i++) {
            int query = Integer.parseInt(args[i]);
            Seq s = all.get(Integer.valueOf(query));
            System.out.println();
            if (s == null) { System.out.println("QUERY " + query + " absent"); continue; }
            System.out.println("QUERY " + query + " archives=" + s.archives + " frames=" + s.frames
                    + " cycles=" + s.cycles + " m25=" + s.modern25 + " m26a=" + s.modern26a
                    + " m26b=" + s.modern26b + " m27=" + s.modern27 + " params=" + s.params);
            TreeSet<Integer> group = new TreeSet<Integer>();
            for (Integer a : s.archives) group.addAll(byArchive.get(a));
            System.out.println("  frame-archive group size=" + group.size());
            for (Integer member : group) {
                Seq m = all.get(member);
                System.out.println("    seq " + member + " archives=" + m.archives + " frames=" + m.frames
                        + " cycles=" + m.cycles + " rh=" + m.rightHand + " lh=" + m.leftHand
                        + (m.params.isEmpty() ? "" : " params=" + m.params));
            }
            if (s.modern25 >= 0) {
                List<Integer> g2 = byModern25.get(Integer.valueOf(s.modern25));
                System.out.println("  modern25=" + s.modern25 + " group size=" + (g2 == null ? 0 : g2.size())
                        + " " + (g2 == null ? "" : g2.subList(0, Math.min(40, g2.size())).toString()));
            }
        }
    }
}
