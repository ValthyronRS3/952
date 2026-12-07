package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.ClientScriptMap;
import com.rs.cache.loaders.GeneralRequirementMap;
import com.rs.game.player.Player;
import com.rs.network.protocol.modern950.Native950Packets;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Rebuilds the native Backpack frame after interface mode/skin changes. */
public final class Native950BackpackLayout {
    static final int FACE=1473, HOST=104, SLOT=2;
    private Native950BackpackLayout() { }

    public static void refresh(Player p) {
        if(p==null||!p.isNative950()||p.getInterfaceManager()==null||p.getRealChannel()==null
                ||!p.getRealChannel().isActive()||(Cache.STORE==null&&!NativeCacheVerification.isEnforced()))return;
        List<Native950Packets.Packet> packets=packets(p.getInterfaceManager().getInterfaceParentId(FACE));
        if(packets.isEmpty())return;
        verify();
        for(Native950Packets.Packet packet:packets)p.getRealChannel().write(packet);
    }

    static List<Native950Packets.Packet> packets(int parent) {
        if(parent!=((1477<<16)|HOST))return Collections.emptyList();
        // 8418 chooses the actual skin and Classic's no-title style. Rebuilding
        // 8411 removes stale title children before 8680 lays out the inventory.
        // Neither call changes the wrapper rectangle or saved layout VARCs.
        return Arrays.asList(Native950Packets.runClientScript(8411,SLOT,0),
                Native950Packets.runClientScript(8680,FACE<<16));
    }

    public static void verify() {
        Native950QuestPinFile.verify("/native950/backpack-layout-950.properties");
        GeneralRequirementMap slot=GeneralRequirementMap.getMap(ClientScriptMap.getMap(7716).getIntValue(SLOT));
        if(slot.getIntValue(3503)!=((1477<<16)|102)||slot.getIntValue(3505)!=((1477<<16)|HOST))
            throw new IllegalStateException("Changed native Backpack layout binding");
    }
}
