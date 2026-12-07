package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.IComponentDefinitions;

import java.nio.file.Paths;

/**
 * Round 5. The 950 client resolves a drag's root by walking {@code (mask >> 18) & 7} parents up from
 * the dragged component (loop at 0x1401ab9a0, parent accessor 0x1401a8a50). This probe prints the
 * authored parent chain of the components whose depth the cache already states, so "depth N" can be
 * checked against "N hops to the interface root", and then prints the same chain for the five Powers
 * grids and the action bar slots, which is what the server has to arm.
 */
public final class DragParentChainProbe {
    private DragParentChainProbe() { }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        System.out.println("== cache-authored drag sources: does depth equal the hops to the root? ==");
        chain(116, 47); chain(116, 57); chain(422, 19); chain(1708, 14); chain(1708, 43);
        chain(1645, 35); chain(1351, 66); chain(1351, 95); chain(1017, 143); chain(991, 6);
        chain(164, 12); chain(866, 4); chain(1879, 12); chain(1594, 89); chain(891, 35);
        System.out.println("== the backpack grid this engine already arms with depth 3 ==");
        chain(1473, 5); chain(1473, 2); chain(1473, 9);
        System.out.println("== the five Powers grids (the ability rows are dynamic children of these) ==");
        chain(1449, 1); chain(1450, 3); chain(1456, 1); chain(1459, 1); chain(1880, 1);
        System.out.println("== the action bar slots ==");
        chain(1430, 65); chain(1430, 66); chain(1430, 78); chain(1430, 256); chain(1436, 20);
    }

    private static void chain(int face, int component) {
        IComponentDefinitions[] comps;
        try { comps = IComponentDefinitions.getInterface(face); } catch (RuntimeException bad) {
            System.out.println(face + ":" + component + "  <interface refused>"); return;
        }
        if (comps == null || component >= comps.length || comps[component] == null) {
            System.out.println(face + ":" + component + "  <absent>"); return;
        }
        StringBuilder b = new StringBuilder();
        int mask = comps[component].activeProperties == null ? 0 : comps[component].activeProperties.settings;
        b.append(face).append(':').append(component)
                .append(" mask=0x").append(Integer.toHexString(mask))
                .append(" depth=").append((mask & 0x1c0000) >>> 18)
                .append("  chain:");
        int cur = component, hops = 0;
        while (true) {
            b.append(' ').append(face).append(':').append(cur);
            int parent = comps[cur].parentLayer;
            if (parent == -1) break;
            int pFace = parent >>> 16, pComp = parent & 0xffff;
            if (pFace != face) { b.append(" ->[").append(pFace).append(':').append(pComp).append(" other interface]"); break; }
            if (pComp >= comps.length || comps[pComp] == null) { b.append(" ->[").append(pComp).append(" absent]"); break; }
            cur = pComp; hops++;
            b.append(" ->");
            if (hops > 12) { b.append(" ...loop"); break; }
        }
        b.append("   hopsToRoot=").append(hops);
        System.out.println("  " + b);
    }
}
