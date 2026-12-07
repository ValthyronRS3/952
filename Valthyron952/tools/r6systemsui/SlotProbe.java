package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import com.rs.cache.loaders.GeneralRequirementMap;
import com.rs.cache.loaders.IComponentDefinitions;
import java.nio.file.Paths;

/** r6 systemsui: resolves enum 7716 window slots and dumps the 623 root geometry (read-only). */
public final class SlotProbe {
    public static void main(String[] args) throws Exception {
        Cache.initFlatReadOnly(Paths.get(args[0]));
        ClientScriptMap slots = ClientScriptMap.getMap(7716);
        for (int key : new int[] {1006, 1007, 1040, 1047}) {
            int struct = slots.getIntValue(key);
            GeneralRequirementMap s = struct < 0 ? null : GeneralRequirementMap.getMap(struct);
            int attach = s == null ? -1 : s.getIntValue(3505), wrapper = s == null ? -1 : s.getIntValue(3503);
            System.out.println("slot " + key + " -> struct " + struct + " attach=" + (attach >> 16) + ":" + (attach & 0xffff)
                    + " wrapper=" + (wrapper >> 16) + ":" + (wrapper & 0xffff) + " all=" + (s == null ? null : s.getValues()));
        }
        for (int c : new int[] {28, 29, 30, 40, 41}) {
            IComponentDefinitions d = IComponentDefinitions.getInterface(623)[c];
            System.out.println("623:" + c + " w=" + d.baseWidth + " h=" + d.baseHeight + " x=" + d.basePositionX + " y=" + d.basePositionY + " parent=" + d.parentLayer);
        }
    }
}
