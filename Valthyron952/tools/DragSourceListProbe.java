package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.IComponentDefinitions;
import com.rs.utils.Utils;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Round 5. Every component in the 950 cache that the client's begin-drag gate (0x1401aa780) would
 * accept as a drag <em>source</em>: drag parent depth (mask bits 18..20) non-zero, or bit 23.
 * One line per interface so the families are visible, because the mask the server must send for a
 * Powers ability row should be the spelling this cache already uses for an equivalent row, not a
 * number chosen for its own sake.
 */
public final class DragSourceListProbe {
    private DragSourceListProbe() { }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int total = Utils.getInterfaceDefinitionsSize();
        for (int face = 0; face < total; face++) {
            IComponentDefinitions[] comps;
            try { comps = IComponentDefinitions.getInterface(face); } catch (RuntimeException bad) { continue; }
            if (comps == null) continue;
            List<String> rows = new ArrayList<String>();
            for (int i = 0; i < comps.length; i++) {
                IComponentDefinitions c = comps[i];
                if (c == null) continue;
                int mask = c.activeProperties == null ? 0 : c.activeProperties.settings;
                int depth = (mask & 0x1c0000) >>> 18;
                if (depth == 0 && (mask & (1 << 23)) == 0) continue;
                StringBuilder b = new StringBuilder();
                b.append(i).append("(0x").append(Integer.toHexString(mask))
                        .append(" d").append(depth)
                        .append((mask & (1 << 21)) != 0 ? "+drop" : "")
                        .append(" t").append(c.type);
                if (c.ops != null) b.append(' ').append(Arrays.toString(c.ops));
                if (c.onDragHook != null) b.append(" onDrag=").append(c.onDragHook[0]);
                if (c.onDragCompleteHook != null) b.append(" onDragComplete=").append(c.onDragCompleteHook[0]);
                b.append(')');
                rows.add(b.toString());
            }
            if (rows.isEmpty()) continue;
            System.out.println("iface " + face + " (" + rows.size() + "):");
            for (String r : rows) System.out.println("    " + r);
        }
    }
}
