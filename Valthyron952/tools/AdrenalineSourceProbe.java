package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.GeneralRequirementMap;
import com.rs.cache.loaders.IComponentDefinitions;
import com.rs.cache.loaders.rs3.RS3ClientScriptMap;

import java.nio.file.Paths;
import java.util.Arrays;

/**
 * Read-only probe for the r5 adrenaline round.
 *
 * (a) Every component of 1430 in the meter/gear band, so "Interface action 1430:59" can be named.
 * (b) The three Basic Attack rows (melee/ranged/magic enum row 100) with their whole struct maps.
 * (c) Every ordinary basic row's 2800 gain, to show what the cache itself says a basic generates.
 */
public final class AdrenalineSourceProbe {
    private AdrenalineSourceProbe() { }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));

        System.out.println("=== (a) interface 1430 components 40..90 ===");
        IComponentDefinitions[] bar = IComponentDefinitions.getInterface(1430);
        for (int i = 40; i < Math.min(92, bar.length); i++) {
            IComponentDefinitions c = bar[i];
            if (c == null) continue;
            int mask = c.activeProperties == null ? 0 : c.activeProperties.settings;
            StringBuilder b = new StringBuilder();
            b.append("  1430:").append(i).append(" type=").append(c.type)
             .append(" content=").append(c.contentType)
             .append(" mask=0x").append(Integer.toHexString(mask));
            if (c.ops != null) b.append(" ops=").append(Arrays.toString(c.ops));
            if (c.opBase != null && !c.opBase.isEmpty()) b.append(" opBase='").append(c.opBase).append('\'');
            if (c.varpTransmitList != null) b.append(" varpTransmit=").append(Arrays.toString(c.varpTransmitList));
            if (c.onVarpTransmitHook != null) b.append(" onVarpTransmit=").append(Arrays.toString(c.onVarpTransmitHook));
            if (c.onLoadHook != null) b.append(" onLoad=").append(Arrays.toString(c.onLoadHook));
            if (c.onOptHook != null) b.append(" onOp=").append(Arrays.toString(c.onOptHook));
            if (c.onMouseOverHook != null) b.append(" onMouseOver=").append(Arrays.toString(c.onMouseOverHook));
            System.out.println(b);
        }

        System.out.println("=== (b) Basic Attack rows ===");
        int[][] books = {{1, 10147}, {3, 6736}, {4, 6737}, {5, 6738}, {6, 6740}};
        for (int[] book : books) {
            RS3ClientScriptMap map = RS3ClientScriptMap.getMap(book[1]);
            Object v = map.getValue(100);
            if (!(v instanceof Integer)) { System.out.println("  book " + book[0] + " enum " + book[1] + ": no row 100"); continue; }
            int struct = (Integer) v;
            System.out.println("  book " + book[0] + " enum " + book[1] + " row 100 -> struct " + struct);
            dumpStruct(struct);
        }

        System.out.println("=== (c) every registered basic row's 2800 gain ===");
        for (int[] book : books) {
            RS3ClientScriptMap map = RS3ClientScriptMap.getMap(book[1]);
            for (int row = 0; row < 256; row++) {
                Object v = map.getValue(row);
                if (!(v instanceof Integer)) continue;
                GeneralRequirementMap p = GeneralRequirementMap.getMap((Integer) v);
                Object kind = p.getValue(2799), gain = p.getValue(2800), name = p.getValue(2794);
                if (!(kind instanceof Integer) || (Integer) kind != 1) continue;
                System.out.println("  enum " + book[1] + " row " + row + " '" + name + "' kind=1 gain2800=" + gain
                        + " cooldown2796=" + p.getValue(2796) + " level2807=" + p.getValue(2807));
            }
        }

    }

    private static void dumpStruct(int struct) {
        GeneralRequirementMap p = GeneralRequirementMap.getMap(struct);
        int[] keys = {2793, 2794, 2796, 2798, 2799, 2800, 2801, 2807, 2811, 2812, 2819, 2915,
                3740, 5335, 5542, 8109, 8112, 8114, 8115, 8120, 8170, 8884, 8885, 9087, 9089, 9090, 9410, 3394};
        StringBuilder b = new StringBuilder("    {");
        for (int k : keys) {
            Object v = p.getValue(k);
            if (v == null) continue;
            if (b.length() > 5) b.append(", ");
            b.append(k).append(": ").append(v);
        }
        System.out.println(b.append('}'));
    }
}
