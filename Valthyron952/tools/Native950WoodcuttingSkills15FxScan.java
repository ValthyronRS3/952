package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.AnimationDefinitions;
import com.rs.cache.loaders.GraphicDefinitions;
import com.rs.cache.loaders.ObjectDefinitions;

import java.nio.file.Paths;
import java.util.Arrays;

/**
 * SKILLS15 woodcutting: presentation-id discovery. Prints the model ids of given locs, then every spot animation whose model
 * is within +/-window of any of them (with its sequence and that sequence's frame sounds).
 * Args: <cache> locs=a,b window=N [spots=from-to]
 */
public final class Native950WoodcuttingSkills15FxScan {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int[] locs = new int[0]; int window = 300; int from = 0, to = 70000;
        for (int i = 1; i < args.length; i++) {
            String[] kv = args[i].split("=", 2);
            if (kv[0].equals("locs")) locs = Arrays.stream(kv[1].split(",")).mapToInt(Integer::parseInt).toArray();
            if (kv[0].equals("window")) window = Integer.parseInt(kv[1]);
            if (kv[0].equals("spots")) { from = Integer.parseInt(kv[1].split("-")[0]); to = Integer.parseInt(kv[1].split("-")[1]); }
        }
        int lo = Integer.MAX_VALUE, hi = -1;
        for (int id : locs) {
            ObjectDefinitions d = ObjectDefinitions.getObjectDefinitions(id);
            StringBuilder m = new StringBuilder();
            if (d.models != null) for (int[] ms : d.models) if (ms != null) for (int x : ms) { m.append(x).append(' '); lo = Math.min(lo, x); hi = Math.max(hi, x); }
            System.out.println("loc\t" + id + "\t" + d.name + "\tmodels=" + m + "\tanims=" + Arrays.toString(d.objectAnimation));
        }
        if (hi < 0) { System.exit(0); }
        for (int id = from; id <= to; id++) {
            byte[] raw;
            try { raw = Cache.STORE.getIndexes()[21].getFile(id >>> 8, id & 255); } catch (Throwable t) { continue; }
            if (raw == null) continue;
            GraphicDefinitions g;
            try { g = GraphicDefinitions.getGraphicDefinitions(id); } catch (Throwable t) { continue; }
            if (g.modelId < lo - window || g.modelId > hi + window) continue;
            StringBuilder s = new StringBuilder();
            if (g.emoteId >= 0) {
                try {
                    AnimationDefinitions a = AnimationDefinitions.getAnimationDefinitions(g.emoteId);
                    if (a.handledSounds != null) for (int f = 0; f < a.handledSounds.length; f++) {
                        int[] v = a.handledSounds[f]; if (v == null || v.length == 0) continue;
                        s.append(" f").append(f).append(':').append(v[0] >>> 8);
                    }
                } catch (Throwable t) { s.append(" seqfail"); }
            }
            System.out.println("spot\t" + id + "\tmodel=" + g.modelId + "\tseq=" + g.emoteId + "\tsounds:" + s);
        }
        System.exit(0);
    }
}
