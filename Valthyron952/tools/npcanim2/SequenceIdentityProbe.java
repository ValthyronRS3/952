package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.AnimationDefinitions;
import com.rs.cache.loaders.ItemDefinitions;
import java.nio.file.Paths;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Stream npcanim2. A 950 sequence definition declares the items the animating entity is holding
 * ({@code rightHandItem} / {@code leftHandItem}) and the frame archives its frames come from. Both
 * are independent of the struct that named the sequence, so they can be used to ASK a candidate
 * attack sequence what it is - a sword swing, a bow draw, a spell cast - rather than trusting the
 * struct that pointed at it.
 *
 * Usage: SequenceIdentityProbe &lt;cache&gt; [sequenceId ...]
 */
public final class SequenceIdentityProbe {
    private SequenceIdentityProbe() { }

    static String itemName(int itemId) {
        if (itemId < 0) return "-";
        ItemDefinitions item;
        try { item = ItemDefinitions.getItemDefinitions(itemId); } catch (RuntimeException broken) { return "?"; }
        return item == null || item.getName() == null ? "?" : item.getName().trim() + "#" + itemId;
    }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        for (int i = 1; i < args.length; i++) {
            int id = Integer.parseInt(args[i]);
            byte[] raw;
            try { raw = Cache.STORE.getIndexes()[20].getFile(id >>> 7, id & 127); }
            catch (RuntimeException broken) { raw = null; }
            if (raw == null) { System.out.println("seq " + id + " ABSENT"); continue; }
            AnimationDefinitions d;
            try { d = AnimationDefinitions.decodeStrict947(id, raw, null); }
            catch (RuntimeException broken) { System.out.println("seq " + id + " UNDECODABLE"); continue; }
            long cycles = d.modernInt26b;
            if (d.anIntArray2153 != null) for (int c : d.anIntArray2153) cycles += c;
            TreeSet<Integer> archives = new TreeSet<Integer>();
            int frames = 0;
            if (d.anIntArray2139 != null) {
                frames = d.anIntArray2139.length;
                for (int packed : d.anIntArray2139) archives.add(Integer.valueOf(packed >>> 16));
            }
            StringBuilder params = new StringBuilder();
            if (d.clientScriptData != null)
                for (Map.Entry<Integer, Object> e : new TreeMap<Integer, Object>(d.clientScriptData).entrySet())
                    params.append(' ').append(e.getKey()).append('=').append(e.getValue());
            System.out.println("seq " + id
                    + "  cycles=" + cycles
                    + "  frames=" + frames
                    + "  frameArchives=" + archives
                    + "  modern25=" + d.modernInt25 + " modern26a=" + d.modernInt26a
                    + " modern26b=" + d.modernInt26b + " modern27=" + d.modernInt27
                    + "  rightHand=" + itemName(d.rightHandItem)
                    + "  leftHand=" + itemName(d.leftHandItem)
                    + (params.length() == 0 ? "" : "  params:" + params));
            if (d.clientScriptData != null)
                for (Map.Entry<Integer, Object> e : new TreeMap<Integer, Object>(d.clientScriptData).entrySet())
                    System.out.println("        param " + e.getKey() + " ["
                            + NpcAnimParamDecode.typeOf(e.getKey().intValue()) + "] = " + e.getValue());
        }
    }
}
