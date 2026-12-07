package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.AnimationDefinitions;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.cache.loaders.RenderAnimDefinitions;
import java.nio.file.Paths;

/**
 * Stream npcanim2. {@link Native950NpcCombatAnimations#compatibleWithRender} refuses a LEGACY
 * combat sequence (one with per-frame durations) on a creature whose BAS stand animation is a
 * MODERN "animaya" one (no per-frame durations, a single modern duration) - the known
 * legacy-frame-on-animaya mismatch. The catalogue applies that gate to the inherited authored
 * animation; the published per-row table added in round 4 bypasses it, so every row this stream
 * ships must be checked against it by hand.
 *
 * Usage: RenderCompatProbe &lt;cache&gt; npcId:sequence [npcId:sequence ...]
 */
public final class RenderCompatProbe {
    private RenderCompatProbe() { }

    static String kind(int sequence) {
        byte[] raw;
        try { raw = Cache.STORE.getIndexes()[20].getFile(sequence >>> 7, sequence & 127); }
        catch (RuntimeException broken) { return "unreadable"; }
        if (raw == null) return "absent";
        AnimationDefinitions d;
        try { d = AnimationDefinitions.decodeStrict947(sequence, raw, null); }
        catch (RuntimeException broken) { return "undecodable"; }
        boolean legacy = d.anIntArray2153 != null && d.anIntArray2153.length > 0;
        return legacy ? "LEGACY" : (d.modernInt26b > 0 ? "MODERN" : "neither");
    }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int i = 1; i < args.length; i++) {
            String[] pair = args[i].split(":");
            int npcId = Integer.parseInt(pair[0]);
            int sequence = Integer.parseInt(pair[1]);
            NPCDefinitions d;
            try { d = NPCDefinitions.getNPCDefinitions(npcId); } catch (RuntimeException broken) { d = null; }
            if (d == null) { System.out.println("npc " + npcId + " ABSENT"); continue; }
            int render = d.renderEmote;
            int stand = -1;
            String standKind = "-";
            try {
                byte[] raw = Cache.STORE.getIndexes()[2].getFile(32, render);
                if (raw != null) {
                    RenderAnimDefinitions bas = RenderAnimDefinitions.decodeStrict947(render, raw, null);
                    stand = bas.standAnimation;
                    if (stand >= 0) standKind = kind(stand);
                }
            } catch (RuntimeException broken) { standKind = "unreadable"; }
            boolean ok = Native950NpcCombatAnimations.compatibleWithRender(render, sequence);
            System.out.println("npc " + npcId + " \"" + d.name + "\" render=" + render
                    + " stand=" + stand + "(" + standKind + ")"
                    + "  seq " + sequence + "(" + kind(sequence) + ")"
                    + "  compatibleWithRender=" + ok);
        }
    }
}
