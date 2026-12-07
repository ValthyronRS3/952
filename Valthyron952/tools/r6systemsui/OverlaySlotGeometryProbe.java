package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.IComponentDefinitions;
import java.nio.file.Paths;

/** r6 systemsui: geometry and size modes of the central/overlay hosts and of 623's root (read-only). */
public final class OverlaySlotGeometryProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        print(1477, new int[] {724, 726, 728, 730, 732, 735});
        print(623, new int[] {28, 29, 30, 31, 32, 34, 40, 41});
        print(1092, new int[] {0, 1});
        print(900, new int[] {0});
    }
    private static void print(int iface, int[] comps) {
        IComponentDefinitions[] all = IComponentDefinitions.getInterface(iface);
        for (int c : comps) {
            IComponentDefinitions d = all[c];
            System.out.println(iface + ":" + c + " type=" + d.type + " w=" + d.baseWidth + " h=" + d.baseHeight
                    + " x=" + d.basePositionX + " y=" + d.basePositionY + " modes w/h/x/y=" + d.aspectWidthType + "/" + d.aspectHeightType
                    + "/" + d.aspectXType + "/" + d.aspectYType + " parent=" + (d.parentLayer == -1 ? -1 : (d.parentLayer & 0xffff)) + " hidden=" + d.hidden);
        }
    }
}
