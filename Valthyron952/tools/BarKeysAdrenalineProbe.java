package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.IComponentDefinitions;
import com.rs.utils.Utils;

import java.nio.file.Paths;
import java.util.Arrays;

/**
 * Two read-only questions in one probe.
 *
 * <p>(a) Do the action bar's slot components carry authored option keys? If the cache binds a key
 * to op 1 of the "Use" sprite, a keybind press is an ordinary IF_BUTTON1 on that component and
 * needs no separate server route.
 *
 * <p>(b) Which components transmit on the adrenaline varp, i.e. what the meter actually reads.
 */
public final class BarKeysAdrenalineProbe {
    private BarKeysAdrenalineProbe() { }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        System.out.println("--- action bar slot option keys (1430) ---");
        IComponentDefinitions[] bar = IComponentDefinitions.getInterface(1430);
        for (int slot = 0; slot < 14; slot++) {
            for (int base : new int[] {65, 66, 70, 71}) {
                int id = base + 13 * slot;
                if (id >= bar.length || bar[id] == null) continue;
                IComponentDefinitions c = bar[id];
                if (!c.hasOptionKeys && c.aByteArray1185 == null) continue;
                System.out.println("  1430:" + id + " hasOptionKeys=" + c.hasOptionKeys
                        + " keys=" + Arrays.toString(c.aByteArray1185)
                        + " modifiers=" + Arrays.toString(c.aByteArray1222)
                        + " rates=" + Arrays.toString(c.anIntArray1276));
            }
        }
        System.out.println("--- components that transmit on the adrenaline varps ---");
        int[] watch = {679, 680, 681, 12655};
        int total = Utils.getInterfaceDefinitionsSize();
        for (int face = 0; face < total; face++) {
            IComponentDefinitions[] comps;
            try { comps = IComponentDefinitions.getInterface(face); } catch (RuntimeException bad) { continue; }
            if (comps == null) continue;
            for (int i = 0; i < comps.length; i++) {
                IComponentDefinitions c = comps[i];
                if (c == null || c.varpTransmitList == null) continue;
                for (int v : watch)
                    if (contains(c.varpTransmitList, v))
                        System.out.println("  " + face + ":" + i + " varp " + v
                                + " transmit=" + Arrays.toString(c.varpTransmitList)
                                + " onVarpTransmit=" + Arrays.toString(c.onVarpTransmitHook));
            }
        }
        System.out.println("--- CS2 scripts reading/writing those varps ---");
        for (int v : watch) {
            StringBuilder readers = new StringBuilder(), writers = new StringBuilder();
            for (int id = 0; id < 30000; id++) {
                byte[] d;
                try { d = Cache.STORE.getIndexes()[12].getFile(id, 0); } catch (RuntimeException absent) { continue; }
                if (d == null || d.length < 6) continue;
                for (int i = 0; i + 5 < d.length; i++) {
                    int op = ((d[i] & 255) << 8) | (d[i + 1] & 255);
                    if (op != 0x01ca && op != 0x0195) continue;
                    int operand = ((d[i + 2] & 255) << 24) | ((d[i + 3] & 255) << 16)
                            | ((d[i + 4] & 255) << 8) | (d[i + 5] & 255);
                    if ((operand >>> 8) != v) continue;
                    (op == 0x01ca ? readers : writers).append(' ').append(id);
                    break;
                }
            }
            System.out.println("  varp " + v + " readers:" + readers + " | writers:" + writers);
        }
    }

    private static boolean contains(int[] a, int v) {
        for (int x : a) if (x == v) return true;
        return false;
    }
}
