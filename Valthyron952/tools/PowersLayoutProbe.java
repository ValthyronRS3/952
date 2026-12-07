package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.IComponentDefinitions;

import java.lang.reflect.Field;
import java.nio.file.Paths;
import java.util.Arrays;

/** Read-only dump of every component of the Powers surfaces, hooks included. */
public final class PowersLayoutProbe {
    private PowersLayoutProbe() { }

    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        int[] faces = {1448, 1449, 1450, 1456, 1459, 1880};
        String[] hookNames = {"onLoadHook", "onMouseOverHook", "onMouseLeaveHook", "onTargetLeaveHook",
                "onTargetEnterHook", "onVarpTransmitHook", "onInvTransmitHook", "onStatTransmitHook",
                "onTimerHook", "onOptHook", "onUseOnObjHook", "onMouseRepeatHook", "onClickHook",
                "onClickRepeatHook", "onReleaseHook", "onHoldHook", "onDragHook", "onDragCompleteHook",
                "onScrollWheelHook", "onVarcTransmitHook", "onVarcstrTransmitHook"};
        for (int face : faces) {
            IComponentDefinitions[] comps = IComponentDefinitions.getInterface(face);
            if (comps == null) { System.out.println("interface " + face + " absent"); continue; }
            System.out.println("=== interface " + face + " (" + comps.length + " components) ===");
            for (int i = 0; i < comps.length; i++) {
                IComponentDefinitions c = comps[i];
                if (c == null) { System.out.println("  " + face + ":" + i + " <absent>"); continue; }
                StringBuilder b = new StringBuilder();
                b.append("  ").append(face).append(':').append(i)
                 .append(" type=").append(c.type)
                 .append(" content=").append(c.contentType)
                 .append(" parent=").append(c.parentLayer)
                 .append(" size=").append(c.width).append('x').append(c.height)
                 .append(" mask=0x").append(Integer.toHexString(c.activeProperties == null ? 0 : c.activeProperties.settings));
                if (c.text != null && !c.text.isEmpty()) b.append(" text='").append(c.text).append('\'');
                for (String name : hookNames) {
                    Field f = IComponentDefinitions.class.getField(name);
                    Object[] hook = (Object[]) f.get(c);
                    if (hook != null) b.append(' ').append(name).append('=').append(Arrays.toString(hook));
                }
                if (c.varpTransmitList != null) b.append(" varpTransmit=").append(Arrays.toString(c.varpTransmitList));
                if (c.varcTransmitList != null) b.append(" varcTransmit=").append(Arrays.toString(c.varcTransmitList));
                System.out.println(b);
            }
        }
    }
}
