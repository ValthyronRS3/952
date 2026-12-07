package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.IComponentDefinitions;
import java.nio.file.Paths;
import java.util.Arrays;

public final class LevelUpIfaceProbe {
    static String h(Object[] o) { return o == null ? "-" : Arrays.toString(o); }
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]).toAbsolutePath().normalize());
        int[] groups = args.length > 1 ? parse(args[1]) : new int[] {1216};
        for (int g : groups) {
            IComponentDefinitions[] comps = IComponentDefinitions.getInterface(g);
            System.out.println("=== interface " + g + " comps=" + (comps == null ? -1 : comps.length));
            if (comps == null) continue;
            for (int i = 0; i < comps.length; i++) {
                IComponentDefinitions c = comps[i];
                if (c == null) { System.out.println("  [" + i + "] null"); continue; }
                StringBuilder s = new StringBuilder();
                s.append("  [").append(i).append("] type=").append(c.type)
                 .append(" content=").append(c.contentType)
                 .append(" pos=").append(c.positionX).append(",").append(c.positionY)
                 .append(" size=").append(c.width).append("x").append(c.height)
                 .append(" hidden=").append(c.hidden)
                 .append(" parent=").append(c.parentLayer)
                 .append(" gfx=").append(c.graphicId);
                if (c.text != null && !c.text.isEmpty()) s.append(" text='").append(c.text).append("'");
                if (c.onLoadHook != null) s.append(" onLoad=").append(h(c.onLoadHook));
                if (c.onVarpTransmitHook != null) s.append(" onVarp=").append(h(c.onVarpTransmitHook));
                if (c.onStatTransmitHook != null) s.append(" onStat=").append(h(c.onStatTransmitHook));
                if (c.onVarcTransmitHook != null) s.append(" onVarc=").append(h(c.onVarcTransmitHook));
                if (c.onVarcstrTransmitHook != null) s.append(" onVarcstr=").append(h(c.onVarcstrTransmitHook));
                if (c.onTimerHook != null) s.append(" onTimer=").append(h(c.onTimerHook));
                if (c.onClickHook != null) s.append(" onClick=").append(h(c.onClickHook));
                if (c.onOptHook != null) s.append(" onOpt=").append(h(c.onOptHook));
                System.out.println(s);
            }
        }
    }
    static int[] parse(String s) {
        String[] parts = s.split(",");
        int[] out = new int[parts.length];
        for (int i = 0; i < parts.length; i++) out[i] = Integer.parseInt(parts[i].trim());
        return out;
    }
}
