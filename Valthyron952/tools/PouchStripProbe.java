package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import com.rs.cache.loaders.DBRow;

import java.nio.file.Paths;
import java.util.Arrays;

/**
 * The 1473:9 icon strip under the backpack: its enum-driven row list and every DB row in it.
 *
 * <p>{@code HANDOFF-950.md} records that the Invention materials icon is "backpack 1473:9, enum
 * 5134 type 2 -> enum 5136 row 0 -> DB row 1012". The money pouch readout the wiki puts "at the
 * bottom of the inventory pane" is the other inhabitant of that strip, so this dumps the enum
 * chain and each row's fields to identify it, plus any row whose text mentions the pouch.
 *
 * <p>Usage: {@code s4_probe pouchui tools/PouchStripProbe.java
 * com.rs.game.player.client.PouchStripProbe [<enumId> ...]}
 */
public final class PouchStripProbe {

    private PouchStripProbe() { }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int[] enums = args.length > 1 ? parse(args, 1) : new int[] {5134, 5136};
        for (int id : enums) dumpEnum(id);
        System.out.println();
        System.out.println("=== the rows enum 5136 lists for the 1473:9 strip ===");
        ClientScriptMap strip = ClientScriptMap.getMap(5136);
        if (strip != null && strip.getValues() != null)
            for (java.util.Map.Entry<Long, Object> entry : strip.getValues().entrySet())
                if (entry.getValue() instanceof Integer)
                    System.out.println("slot " + entry.getKey() + " row " + entry.getValue()
                            + ": " + describe((Integer) entry.getValue()));
        System.out.println();
        System.out.println("=== every DB row (index 2 group 41) that mentions the pouch ===");
        int last = Cache.STORE.getIndexes()[2].getLastFileId(41);
        int rows = 0, hits = 0;
        for (int row = 0; row <= last; row++) {
            byte[] raw;
            try { raw = Cache.STORE.getIndexes()[2].getFile(41, row); }
            catch (RuntimeException absent) { continue; }
            if (raw == null) continue;
            rows++;
            String text = describe(row);
            if (text == null) continue;
            String lower = text.toLowerCase(java.util.Locale.ROOT);
            if (!lower.contains("pouch") && !lower.contains("coin") && !lower.contains("money")
                    && !lower.contains("wealth") && !lower.contains("currenc")) continue;
            hits++;
            System.out.println("row " + row + ": " + text);
        }
        System.out.println("rows=" + rows + " hits=" + hits);
    }

    private static void dumpEnum(int id) {
        ClientScriptMap def;
        try { def = ClientScriptMap.getMap(id); }
        catch (RuntimeException broken) { System.out.println("enum " + id + " unreadable: " + broken); return; }
        if (def == null || def.getValues() == null) { System.out.println("enum " + id + " absent"); return; }
        System.out.println("=== enum " + id + " keyType=" + def.keyType + " valueType=" + def.valueType
                + " size=" + def.getValues().size());
        for (java.util.Map.Entry<Long, Object> entry : def.getValues().entrySet())
            System.out.println("   " + entry.getKey() + " -> " + entry.getValue());
    }

    /** One DB row rendered as "field index = values". */
    private static String describe(int row) {
        DBRow def;
        try { def = DBRow.getDBRow(row); } catch (RuntimeException broken) { return null; }
        if (def == null || def.data == null) return null;
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < def.data.length; i++) {
            if (def.data[i] == null) continue;
            out.append(out.length() == 0 ? "" : "  ").append(i).append('=').append(Arrays.toString(def.data[i]));
        }
        return out.length() == 0 ? null : out.toString();
    }

    private static int[] parse(String[] args, int from) {
        int[] out = new int[args.length - from];
        for (int i = from; i < args.length; i++) out[i - from] = Integer.parseInt(args[i]);
        return out;
    }
}
