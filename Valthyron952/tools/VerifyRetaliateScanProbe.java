package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.IComponentDefinitions;

import java.nio.file.Paths;
import java.util.Arrays;

/** VERIFY round 5: does any component of the action bar family name auto-retaliate? */
public final class VerifyRetaliateScanProbe {
    private VerifyRetaliateScanProbe() { }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int hits = 0, scanned = 0;
        for (int iface = 0; iface < 2100; iface++) {
            IComponentDefinitions[] face;
            try { face = IComponentDefinitions.getInterface(iface); } catch (RuntimeException e) { continue; }
            if (face == null) continue;
            for (int c = 0; c < face.length; c++) {
                IComponentDefinitions d = face[c];
                if (d == null || d.ops == null) continue;
                scanned++;
                for (String op : d.ops) {
                    if (op == null) continue;
                    String low = op.toLowerCase();
                    if (low.contains("retal")) {
                        hits++;
                        System.out.println("RETAL " + iface + ":" + c + " ops=" + Arrays.toString(d.ops)
                                + " onOp=" + (d.onOptHook == null ? "-" : Arrays.toString(d.onOptHook)));
                        break;
                    }
                }
            }
        }
        System.out.println("components with ops scanned=" + scanned + " retaliate hits=" + hits);
        IComponentDefinitions[] bar = IComponentDefinitions.getInterface(1430);
        System.out.println("-- every 1430 component that carries ops --");
        for (int c = 0; c < bar.length; c++) {
            IComponentDefinitions d = bar[c];
            if (d == null || d.ops == null) continue;
            System.out.println("1430:" + c + " ops=" + Arrays.toString(d.ops)
                    + " onOp=" + (d.onOptHook == null ? "-" : Arrays.toString(d.onOptHook)));
        }
    }
}
