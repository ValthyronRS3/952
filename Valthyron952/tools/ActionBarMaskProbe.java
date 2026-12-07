package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.IComponentDefinitions;

import java.nio.file.Paths;
import java.util.Arrays;

/**
 * Read-only probe: the authored event mask, drag fields and drag hooks of every component of the
 * action bar (1430), its multi-bar siblings and every Powers surface, so the live "no drag packet
 * arrives" report can be settled against the cache instead of against the 910 engine's constants.
 */
public final class ActionBarMaskProbe {
    private ActionBarMaskProbe() { }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int[] faces = {1430, 1436, 1670, 1671, 1672, 1673, 1449, 1880, 1450, 1456, 1459, 1448, 1477};
        for (int face : faces) {
            IComponentDefinitions[] comps = IComponentDefinitions.getInterface(face);
            if (comps == null) { System.out.println("interface " + face + ": absent"); continue; }
            System.out.println("=== interface " + face + " components=" + comps.length + " ===");
            for (int i = 0; i < comps.length; i++) {
                IComponentDefinitions c = comps[i];
                if (c == null) continue;
                int mask = c.activeProperties == null ? 0 : c.activeProperties.settings;
                boolean interesting = mask != 0 || c.onDragHook != null || c.onDragCompleteHook != null
                        || c.dragDeadZone != 0 || c.dragDeadTime != 0 || c.dragRenderBehaviour != 0;
                if (!interesting) continue;
                StringBuilder b = new StringBuilder();
                b.append(face).append(':').append(i)
                 .append(" type=").append(c.type)
                 .append(" content=").append(c.contentType)
                 .append(" mask=0x").append(Integer.toHexString(mask))
                 .append(" bits=").append(bits(mask));
                if (c.ops != null) b.append(" ops=").append(Arrays.toString(c.ops));
                if (c.opBase != null && !c.opBase.isEmpty()) b.append(" opBase='").append(c.opBase).append('\'');
                if (c.pauseText != null) b.append(" pause='").append(c.pauseText).append('\'');
                b.append(" drag(dz=").append(c.dragDeadZone).append(",dt=").append(c.dragDeadTime)
                 .append(",render=").append(c.dragRenderBehaviour).append(')');
                if (c.targetVerb != null && !c.targetVerb.isEmpty()) b.append(" targetVerb='").append(c.targetVerb).append('\'');
                if (c.onDragHook != null) b.append(" onDrag=").append(Arrays.toString(c.onDragHook));
                if (c.onDragCompleteHook != null) b.append(" onDragComplete=").append(Arrays.toString(c.onDragCompleteHook));
                if (c.onLoadHook != null) b.append(" onLoad=").append(Arrays.toString(c.onLoadHook));
                if (c.onOptHook != null) b.append(" onOpt=").append(Arrays.toString(c.onOptHook));
                if (c.decodeIncomplete) b.append(" INCOMPLETE(").append(c.decodeFailureReason).append(')');
                System.out.println(b);
            }
        }
        System.out.println("decodeFailures=" + IComponentDefinitions.decodeFailures()
                + " incomplete=" + IComponentDefinitions.incompleteDecodes());
    }

    private static String bits(int mask) {
        StringBuilder b = new StringBuilder("[");
        for (int i = 0; i < 32; i++) if ((mask & (1 << i)) != 0) { if (b.length() > 1) b.append(','); b.append(i); }
        return b.append(']').toString();
    }
}
