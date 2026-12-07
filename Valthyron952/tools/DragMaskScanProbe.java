package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.IComponentDefinitions;
import com.rs.utils.Utils;

import java.nio.file.Paths;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

/**
 * Whole-cache scan: which event-mask bits above the seven-bit use-on window (bits 11..17) actually
 * occur on 950 components, and which of them co-occur with a drag hook or a drag deadzone. The
 * question this settles is what "draggable" is spelled as in an IF_SETEVENTS mask, because the
 * live client started no drag at all on the Powers rows while the server was sending mask 2.
 */
public final class DragMaskScanProbe {
    private DragMaskScanProbe() { }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int total = Utils.getInterfaceDefinitionsSize();
        Map<Integer,Integer> highBitCount = new TreeMap<Integer,Integer>();
        Map<Integer,Integer> highBitWithDragHook = new TreeMap<Integer,Integer>();
        Map<Integer,Integer> maskCount = new LinkedHashMap<Integer,Integer>();
        int components = 0, withMask = 0, withDragComplete = 0, withDrag = 0, withDeadZone = 0;
        int dragCompleteNoBit21 = 0, bit21NoDragHook = 0;
        StringBuilder oddities = new StringBuilder();
        for (int face = 0; face < total; face++) {
            IComponentDefinitions[] comps;
            try { comps = IComponentDefinitions.getInterface(face); } catch (RuntimeException bad) { continue; }
            if (comps == null) continue;
            for (int i = 0; i < comps.length; i++) {
                IComponentDefinitions c = comps[i];
                if (c == null) continue;
                components++;
                int mask = c.activeProperties == null ? 0 : c.activeProperties.settings;
                boolean drag = c.onDragHook != null, dragDone = c.onDragCompleteHook != null;
                if (drag) withDrag++;
                if (dragDone) withDragComplete++;
                if (c.dragDeadZone != 0 || c.dragDeadTime != 0 || c.dragRenderBehaviour != 0) withDeadZone++;
                if (mask != 0) withMask++;
                int high = mask & ~0x3FFFF; // everything above the use-on window
                if (high != 0) {
                    Integer n = maskCount.get(high); maskCount.put(high, n == null ? 1 : n + 1);
                    for (int b = 18; b < 32; b++) if ((mask & (1 << b)) != 0) {
                        bump(highBitCount, b);
                        if (drag || dragDone) bump(highBitWithDragHook, b);
                    }
                }
                if (dragDone && (mask & 0x200000) == 0) {
                    dragCompleteNoBit21++;
                    if (dragCompleteNoBit21 <= 12) oddities.append("  dragComplete without bit21: ").append(face).append(':').append(i)
                            .append(" mask=0x").append(Integer.toHexString(mask))
                            .append(' ').append(Arrays.toString(c.onDragCompleteHook)).append('\n');
                }
                if ((mask & 0x200000) != 0 && !drag && !dragDone) {
                    bit21NoDragHook++;
                    if (bit21NoDragHook <= 12) oddities.append("  bit21 without a drag hook: ").append(face).append(':').append(i)
                            .append(" mask=0x").append(Integer.toHexString(mask))
                            .append(" type=").append(c.type)
                            .append(" ops=").append(c.ops == null ? "-" : Arrays.toString(c.ops)).append('\n');
                }
            }
        }
        System.out.println("interfaces=" + total + " components=" + components + " withMask=" + withMask
                + " onDrag=" + withDrag + " onDragComplete=" + withDragComplete + " dragFields=" + withDeadZone);
        System.out.println("high bit -> occurrences (and of those, with a drag hook):");
        for (Map.Entry<Integer,Integer> e : highBitCount.entrySet())
            System.out.println("  bit " + e.getKey() + " = " + e.getValue() + " (drag hook: "
                    + (highBitWithDragHook.containsKey(e.getKey()) ? highBitWithDragHook.get(e.getKey()) : 0) + ")");
        System.out.println("distinct high-bit patterns:");
        for (Map.Entry<Integer,Integer> e : maskCount.entrySet())
            System.out.println("  0x" + Integer.toHexString(e.getKey()) + " x" + e.getValue());
        System.out.println("dragCompleteWithoutBit21=" + dragCompleteNoBit21 + " bit21WithoutDragHook=" + bit21NoDragHook);
        System.out.print(oddities);
        System.out.println("decodeFailures=" + IComponentDefinitions.decodeFailures()
                + " incomplete=" + IComponentDefinitions.incompleteDecodes());
    }

    private static void bump(Map<Integer,Integer> map, int key) {
        Integer n = map.get(key); map.put(key, n == null ? 1 : n + 1);
    }
}
