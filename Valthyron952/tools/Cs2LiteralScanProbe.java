package com.rs.game.player.client;

import com.rs.cache.Cache;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * Corpus scan of the 950 CS2 scripts with the 950 opcode numbers (PUSH is 0x0334 on this
 * revision, not the 947 0x0511 the normalised disassembly prints), for
 *   (a) pushed constants shaped like an interface event mask carrying the drag bit,
 *   (b) push_var / pop_var on the adrenaline varps,
 *   (c) if_setopkey (0x08e9) call sites.
 */
public final class Cs2LiteralScanProbe {
    private static final int PUSH = 0x0334, PUSH_VAR = 0x05d7, POP_VAR = 0x03e5,
            PUSH_VARBIT = 0x061c, POP_VARBIT = 0x01a7, SETOPKEY = 0x08e9;
    private Cs2LiteralScanProbe() { }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        List<String> masks = new ArrayList<String>();
        List<String> adrenaline = new ArrayList<String>();
        int setopkey = 0;
        StringBuilder setopkeyScripts = new StringBuilder();
        int scanned = 0;
        for (int id = 0; id < 30000; id++) {
            byte[] d;
            try { d = Cache.STORE.getIndexes()[12].getFile(id, 0); } catch (RuntimeException absent) { continue; }
            if (d == null || d.length < 8) continue;
            scanned++;
            boolean key = false;
            for (int i = 0; i + 6 < d.length; i++) {
                int op = ((d[i] & 255) << 8) | (d[i + 1] & 255);
                if (op == SETOPKEY && !key) { key = true; setopkey++; setopkeyScripts.append(' ').append(id); }
                if (op == PUSH && (d[i + 2] & 255) == 0) {
                    int v = ((d[i + 3] & 255) << 24) | ((d[i + 4] & 255) << 16)
                            | ((d[i + 5] & 255) << 8) | (d[i + 6] & 255);
                    if ((v & 0x200000) != 0 && (v & 0xFF000000) == 0 && (v & 0x7FF) != 0)
                        masks.add("script " + id + " @" + i + " push 0x" + Integer.toHexString(v));
                }
                if (op == PUSH_VAR || op == POP_VAR) {
                    int operand = ((d[i + 2] & 255) << 24) | ((d[i + 3] & 255) << 16)
                            | ((d[i + 4] & 255) << 8) | (d[i + 5] & 255);
                    int varp = operand >>> 8;
                    if (varp == 679 || varp == 680 || varp == 12655)
                        adrenaline.add("script " + id + " @" + i + (op == PUSH_VAR ? " push_var " : " pop_var ") + varp);
                }
            }
        }
        System.out.println("scanned " + scanned + " scripts");
        System.out.println("event-mask-shaped literals with bit21: " + masks.size());
        for (String s : masks) System.out.println("  " + s);
        System.out.println("adrenaline varp access sites: " + adrenaline.size());
        for (String s : adrenaline) System.out.println("  " + s);
        System.out.println("scripts containing if_setopkey (0x08e9): " + setopkey + setopkeyScripts);
    }
}
