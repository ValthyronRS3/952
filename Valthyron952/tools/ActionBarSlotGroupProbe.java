package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.IComponentDefinitions;

import java.nio.file.Paths;
import java.util.Arrays;

/**
 * Round 5. Exactly which component of an action bar slot group the client can deliver a click on,
 * and which one it can deliver a drop on. The click gate the client uses is
 * {@code (effectiveMask >> (1 + option)) & 1} (0x14016a752 / 0x14019fc88) and the drop gate is bit
 * 21 (0x1401a4fe9); the hit test walks components, so a child painted over its parent is what the
 * cursor finds. This prints one slot group with the parent links, the geometry and the masks so the
 * "the click may be landing on the other component of the pair" question is answered from the
 * cache rather than assumed.
 */
public final class ActionBarSlotGroupProbe {
    private ActionBarSlotGroupProbe() { }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        dump(1430, 55, 92);
        dump(1436, 15, 35);
    }

    private static void dump(int face, int from, int to) {
        IComponentDefinitions[] comps = IComponentDefinitions.getInterface(face);
        System.out.println("== interface " + face + " components " + from + ".." + to + " ==");
        for (int i = from; i <= to && i < comps.length; i++) {
            IComponentDefinitions c = comps[i];
            if (c == null) { System.out.println("  " + face + ":" + i + " <absent>"); continue; }
            int mask = c.activeProperties == null ? 0 : c.activeProperties.settings;
            StringBuilder b = new StringBuilder();
            b.append("  ").append(face).append(':').append(i)
                    .append(" parent=").append(c.parentLayer == -1 ? "-" : ((c.parentLayer >>> 16) + ":" + (c.parentLayer & 0xffff)))
                    .append(" type=").append(c.type)
                    .append(" pos=").append(c.positionX).append(',').append(c.positionY)
                    .append(" size=").append(c.width).append('x').append(c.height)
                    .append(" hidden=").append(c.hidden)
                    .append(" noClickThrough=").append(c.noClickThrough)
                    .append(" mask=0x").append(Integer.toHexString(mask))
                    .append(" opts=");
            for (int op = 0; op < 10; op++) if ((mask & (1 << (1 + op))) != 0) b.append(op + 1).append(' ');
            b.append(" depth=").append((mask & 0x1c0000) >>> 18)
                    .append((mask & (1 << 21)) != 0 ? " drop" : "");
            if (c.ops != null) b.append(" ops=").append(Arrays.toString(c.ops));
            if (c.onOptHook != null) b.append(" onOp=").append(c.onOptHook[0]);
            if (c.onClickHook != null) b.append(" onClick=").append(c.onClickHook[0]);
            if (c.onDragHook != null) b.append(" onDrag=").append(Arrays.toString(c.onDragHook));
            if (c.onDragCompleteHook != null) b.append(" onDragComplete=").append(Arrays.toString(c.onDragCompleteHook));
            if (c.dragDeadZone != 0 || c.dragDeadTime != 0 || c.dragRenderBehaviour != 0)
                b.append(" deadZone=").append(c.dragDeadZone).append(" deadTime=").append(c.dragDeadTime)
                        .append(" renderBehaviour=").append(c.dragRenderBehaviour);
            System.out.println(b);
        }
    }
}
