package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.IComponentDefinitions;
import com.rs.utils.Utils;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Round 5. The 950 client's begin-drag gate, disassembled at 0x1401aa780, is
 *
 * <pre>
 *   call 0x1401a1070          ; effective event mask for (componentHash, slot)
 *   mov  ecx, [rax]
 *   test ecx, 0x1c0000        ; bits 18..20 != 0  -> draggable
 *   jne  begin
 *   shr  ecx, 0x17
 *   test cl, 1                ; bit 23            -> draggable
 *   jne  begin
 *                             ; otherwise the drag never starts
 * </pre>
 *
 * and the drop-target gate at 0x1401a4fe9 is bit 21. This probe asks the cache which of the two
 * draggable spellings it actually authors, so the server sends the one the client's own content
 * uses rather than a third invention.
 */
public final class DragBitCensusProbe {
    private DragBitCensusProbe() { }

    private static final int DEPTH = 0x1c0000;   // bits 18..20, the drag parent depth
    private static final int BIT21 = 1 << 21;    // drop target
    private static final int BIT22 = 1 << 22;
    private static final int BIT23 = 1 << 23;    // drag source, no parent walk
    private static final int BIT24 = 1 << 24;

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int total = Utils.getInterfaceDefinitionsSize();
        Map<Integer,Integer> depthCount = new TreeMap<Integer,Integer>();
        Map<Integer,Integer> highPattern = new TreeMap<Integer,Integer>();
        List<String> bit23 = new ArrayList<String>();
        List<String> depthExamples = new ArrayList<String>();
        int components = 0, drag = 0, dragAndDrop = 0, dropOnly = 0;
        for (int face = 0; face < total; face++) {
            IComponentDefinitions[] comps;
            try { comps = IComponentDefinitions.getInterface(face); } catch (RuntimeException bad) { continue; }
            if (comps == null) continue;
            for (int i = 0; i < comps.length; i++) {
                IComponentDefinitions c = comps[i];
                if (c == null) continue;
                components++;
                int mask = c.activeProperties == null ? 0 : c.activeProperties.settings;
                int depth = (mask & DEPTH) >>> 18;
                boolean source = depth != 0 || (mask & BIT23) != 0;
                boolean target = (mask & BIT21) != 0;
                if (source) drag++;
                if (source && target) dragAndDrop++;
                if (!source && target) dropOnly++;
                if (depth != 0) {
                    bump(depthCount, depth);
                    if (depthExamples.size() < 40) depthExamples.add(describe(face, i, c, mask));
                }
                if ((mask & BIT23) != 0 && bit23.size() < 40) bit23.add(describe(face, i, c, mask));
                int high = mask & ~0x3ffff;
                if (high != 0) bump(highPattern, high);
            }
        }
        System.out.println("components=" + components
                + " dragSources(depth!=0 || bit23)=" + drag
                + " dragSource+dropTarget=" + dragAndDrop
                + " dropTargetOnly(bit21)=" + dropOnly);
        System.out.println("drag parent depth -> components:");
        for (Map.Entry<Integer,Integer> e : depthCount.entrySet())
            System.out.println("  depth " + e.getKey() + " = " + e.getValue());
        System.out.println("bit23 (drag, no parent walk) components: " + bit23.size() + (bit23.size() == 40 ? "+" : ""));
        for (String s : bit23) System.out.println("  " + s);
        System.out.println("distinct high patterns (mask & ~0x3ffff):");
        for (Map.Entry<Integer,Integer> e : highPattern.entrySet()) {
            int p = e.getKey();
            System.out.println("  0x" + Integer.toHexString(p) + " x" + e.getValue()
                    + "   depth=" + ((p & DEPTH) >>> 18)
                    + (((p & BIT21) != 0) ? " bit21" : "")
                    + (((p & BIT22) != 0) ? " bit22" : "")
                    + (((p & BIT23) != 0) ? " bit23" : "")
                    + (((p & BIT24) != 0) ? " bit24" : ""));
        }
        System.out.println("first drag-source components with a non-zero depth:");
        for (String s : depthExamples) System.out.println("  " + s);

        System.out.println();
        for (int face : new int[] { 1430, 1436, 1670, 1671, 1672, 1673, 1449, 1450, 1456, 1459, 1880, 1473 }) {
            IComponentDefinitions[] comps;
            try { comps = IComponentDefinitions.getInterface(face); } catch (RuntimeException bad) { continue; }
            if (comps == null) continue;
            int shown = 0;
            System.out.println("interface " + face + " components=" + comps.length);
            for (int i = 0; i < comps.length; i++) {
                IComponentDefinitions c = comps[i];
                if (c == null) continue;
                int mask = c.activeProperties == null ? 0 : c.activeProperties.settings;
                boolean interesting = mask != 0 || c.onDragHook != null || c.onDragCompleteHook != null
                        || c.dragDeadZone != 0 || c.dragDeadTime != 0;
                if (!interesting) continue;
                if (++shown > 24) { System.out.println("  ..."); break; }
                System.out.println("  " + describe(face, i, c, mask));
            }
        }
        System.out.println("decodeFailures=" + IComponentDefinitions.decodeFailures()
                + " incomplete=" + IComponentDefinitions.incompleteDecodes());
    }

    private static String describe(int face, int i, IComponentDefinitions c, int mask) {
        StringBuilder b = new StringBuilder();
        b.append(face).append(':').append(i)
                .append(" mask=0x").append(Integer.toHexString(mask))
                .append(" depth=").append((mask & DEPTH) >>> 18)
                .append(((mask & BIT21) != 0) ? " bit21" : "")
                .append(((mask & BIT23) != 0) ? " bit23" : "")
                .append(" type=").append(c.type)
                .append(" ops=").append(c.ops == null ? "-" : Arrays.toString(c.ops));
        if (c.onDragHook != null) b.append(" onDrag=").append(Arrays.toString(c.onDragHook));
        if (c.onDragCompleteHook != null) b.append(" onDragComplete=").append(Arrays.toString(c.onDragCompleteHook));
        if (c.dragDeadZone != 0 || c.dragDeadTime != 0 || c.dragRenderBehaviour != 0)
            b.append(" deadZone=").append(c.dragDeadZone).append(" deadTime=").append(c.dragDeadTime)
                    .append(" renderBehaviour=").append(c.dragRenderBehaviour);
        return b.toString();
    }

    private static void bump(Map<Integer,Integer> map, int key) {
        Integer n = map.get(key); map.put(key, n == null ? 1 : n + 1);
    }
}
