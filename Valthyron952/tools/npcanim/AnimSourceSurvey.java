package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.filestore.store.Index;
import com.rs.cache.loaders.AnimationDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.RenderAnimDefinitions;
import java.lang.reflect.Field;
import java.nio.file.Paths;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

/** Stream npcanim: where, if anywhere, does the 950 cache publish a creature's ATTACK sequence? */
public final class AnimSourceSurvey {
    private AnimSourceSurvey() { }

    static Index seq;

    static boolean sequenceExists(int id) {
        if (id < 0 || id > 0x3fffff) return false;
        try { return seq.getFile(id >>> 7, id & 127) != null; } catch (RuntimeException broken) { return false; }
    }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        Index[] idx = Cache.STORE.getIndexes();
        seq = idx[20];

        // ---- 0. how sparse is the sequence index? ----
        int last = seq.getLastArchiveId();
        int existing = 0, maxId = 0;
        for (int g = 0; g <= last; g++) {
            int lf;
            try { lf = seq.getLastFileId(g); } catch (RuntimeException broken) { continue; }
            for (int f = 0; f <= lf && f < 128; f++) {
                byte[] raw = null;
                try { raw = seq.getFile(g, f); } catch (RuntimeException broken) { }
                if (raw != null) { existing++; maxId = Math.max(maxId, (g << 7) | f); }
            }
        }
        System.out.println("SEQ index20 groups=" + (last + 1) + " existingSequences=" + existing + " maxId=" + maxId);

        // ---- 1. do sequence definitions carry params, and what keys ----
        Map<Integer, int[]> seqParamKeys = new TreeMap<Integer, int[]>();
        int seqWithParams = 0, seqDecoded = 0, seqFailed = 0;
        Map<Integer, TreeSet<String>> sample = new TreeMap<Integer, TreeSet<String>>();
        for (int g = 0; g <= last; g++) {
            int lf;
            try { lf = seq.getLastFileId(g); } catch (RuntimeException broken) { continue; }
            for (int f = 0; f <= lf && f < 128; f++) {
                byte[] raw;
                try { raw = seq.getFile(g, f); } catch (RuntimeException broken) { continue; }
                if (raw == null) continue;
                int id = (g << 7) | f;
                AnimationDefinitions d;
                try { d = AnimationDefinitions.decodeStrict947(id, raw, null); } catch (RuntimeException bad) { seqFailed++; continue; }
                seqDecoded++;
                if (d.clientScriptData == null || d.clientScriptData.isEmpty()) continue;
                seqWithParams++;
                for (Map.Entry<Integer, Object> e : d.clientScriptData.entrySet()) {
                    int[] c = seqParamKeys.get(e.getKey());
                    if (c == null) { c = new int[1]; seqParamKeys.put(e.getKey(), c); }
                    c[0]++;
                    TreeSet<String> s = sample.get(e.getKey());
                    if (s == null) { s = new TreeSet<String>(); sample.put(e.getKey(), s); }
                    if (s.size() < 6) s.add(id + "=>" + e.getValue());
                }
            }
        }
        System.out.println("SEQ decoded=" + seqDecoded + " failed=" + seqFailed + " withParams=" + seqWithParams);
        for (Map.Entry<Integer, int[]> e : seqParamKeys.entrySet())
            System.out.println("  seqParam " + e.getKey() + " count=" + e.getValue()[0] + " sample=" + sample.get(e.getKey()));

        // ---- 2. dark wizard definitions in full ----
        int[] wizards = {172, 174, 3242, 3243, 3244, 2028, 6050, 839};
        for (int id : wizards) dumpNpc(id);

        // ---- 3. BAS field census: which BAS slots hold sequence ids at all ----
        Index cfg = idx[2];
        int basLast = cfg.getLastFileId(32);
        Map<String, int[]> basSlots = new TreeMap<String, int[]>();
        int basCount = 0;
        for (int b = 0; b <= basLast; b++) {
            byte[] raw;
            try { raw = cfg.getFile(32, b); } catch (RuntimeException broken) { continue; }
            if (raw == null) continue;
            RenderAnimDefinitions r;
            try { r = RenderAnimDefinitions.decodeStrict947(b, raw, null); } catch (RuntimeException bad) { continue; }
            basCount++;
            for (Field field : RenderAnimDefinitions.class.getFields()) {
                if (field.getType() != int.class) continue;
                int v;
                try { v = field.getInt(r); } catch (IllegalAccessException bad) { continue; }
                if (v <= 0) continue;
                int[] c = basSlots.get(field.getName());
                if (c == null) { c = new int[2]; basSlots.put(field.getName(), c); }
                c[0]++;
                if (sequenceExists(v)) c[1]++;
            }
        }
        System.out.println("BAS definitions=" + basCount);
        for (Map.Entry<String, int[]> e : basSlots.entrySet())
            System.out.println("  bas." + e.getKey() + " nonZero=" + e.getValue()[0] + " resolvesToSequence=" + e.getValue()[1]);
    }

    static void dumpNpc(int id) {
        NPCDefinitions d = NPCDefinitions.getNPCDefinitions(id);
        if (d == null) { System.out.println("NPC " + id + " absent"); return; }
        StringBuilder sb = new StringBuilder();
        sb.append("NPC ").append(id).append(" name=").append(d.name).append(" lvl=").append(d.combatLevel)
          .append(" size=").append(d.size).append(" renderEmote=").append(d.renderEmote)
          .append(" models=").append(java.util.Arrays.toString(d.models));
        System.out.println(sb);
        if (d.clientScriptData != null) {
            TreeMap<Integer, Object> sorted = new TreeMap<Integer, Object>();
            for (Map.Entry<Integer, Object> e : d.clientScriptData.entrySet()) sorted.put(e.getKey(), e.getValue());
            for (Map.Entry<Integer, Object> e : sorted.entrySet()) {
                String tag = "";
                if (e.getValue() instanceof Integer) {
                    int v = ((Integer) e.getValue()).intValue();
                    if (sequenceExists(v)) tag = " [SEQ-EXISTS]";
                }
                System.out.println("    param " + e.getKey() + " = " + e.getValue() + tag);
            }
        }
        if (d.renderEmote >= 0) {
            RenderAnimDefinitions r = RenderAnimDefinitions.getRenderAnimDefinitions(d.renderEmote);
            if (r == null) { System.out.println("    BAS " + d.renderEmote + " absent"); return; }
            StringBuilder b = new StringBuilder("    BAS " + d.renderEmote + ":");
            for (Field field : RenderAnimDefinitions.class.getFields()) {
                try {
                    Object v = field.get(r);
                    if (v instanceof Integer) {
                        int iv = ((Integer) v).intValue();
                        if (iv > 0) b.append(' ').append(field.getName()).append('=').append(iv)
                                .append(sequenceExists(iv) ? "*" : "");
                    } else if (v instanceof int[]) {
                        int[] a = (int[]) v;
                        if (a.length > 0) b.append(' ').append(field.getName()).append('=').append(java.util.Arrays.toString(a));
                    }
                } catch (IllegalAccessException bad) { }
            }
            System.out.println(b);
        }
    }
}
