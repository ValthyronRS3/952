package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.AnimationDefinitions;
import java.nio.file.Paths;
import java.util.Map;

/** r6 systemsui: prints the params of the base emote sequences and scans every sequence for emote-struct params (read-only). */
public final class SequenceParamProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int[] base = {855, 856, 858, 859, 857, 14001, 2113, 862, 864, 861, 2109, 2111, 866, 2106, 2107, 2108, 860, 1374, 2105, 2110, 865, 2112};
        for (int s : base) {
            AnimationDefinitions d = AnimationDefinitions.getAnimationDefinitions(s);
            System.out.println("seq " + s + " params=" + d.clientScriptData + " emoteTime=" + d.getEmoteTime());
        }
        int last = Cache.STORE.getIndexes()[20].getLastArchiveId();
        int total = 0, withParams = 0;
        java.util.Map<Integer, Integer> keyCounts = new java.util.TreeMap<>();
        for (int g = 0; g <= last; g++) {
            int lf = Cache.STORE.getIndexes()[20].getLastFileId(g);
            for (int f = 0; f <= lf; f++) {
                int id = (g << 7) | f;
                AnimationDefinitions d;
                try { d = AnimationDefinitions.getAnimationDefinitions(id); } catch (RuntimeException e) { continue; }
                if (d == null) continue;
                total++;
                if (d.clientScriptData == null) continue;
                withParams++;
                for (Map.Entry<Integer, Object> e : d.clientScriptData.entrySet()) {
                    keyCounts.merge(e.getKey(), 1, Integer::sum);
                    Object v = e.getValue();
                    if (v instanceof Integer && ((Integer) v == 1789 || (Integer) v == 1783 || (Integer) v == 2317 || (Integer) v == 703))
                        System.out.println("seq " + id + " param " + e.getKey() + "=" + v + " all=" + d.clientScriptData);
                    if (v instanceof String && ((String) v).toLowerCase().contains("curts"))
                        System.out.println("seq " + id + " param " + e.getKey() + "='" + v + "'");
                }
            }
        }
        System.out.println("sequences " + total + " withParams " + withParams + " keys " + keyCounts);
    }
}
