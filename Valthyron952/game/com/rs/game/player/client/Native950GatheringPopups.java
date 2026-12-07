package com.rs.game.player.client;

import com.rs.game.player.Player;

/** Verified compact client popup template, separate from modal interface848. */
final class Native950GatheringPopups {
    private Native950GatheringPopups() { }
    static void verify() { Native950QuestPinFile.verify("/native950/gathering-popups-950.properties"); }
    static void backpack(Player p,int slot,String body,boolean warning) {
        if(p==null||!p.isNative950()||p.getRealChannel()==null||!p.getRealChannel().isActive()||slot<0||slot>=28)return;
        verify();Native950InventionScreens.send(p,com.rs.network.protocol.modern950.Native950Packets.runClientScript(7774,body,(1473<<16)|5,slot,warning?1:0));
    }
    static void centre(Player p,String body) {centre(p,body,false);}
    static void centre(Player p,String body,boolean warning) {
        if(p==null||!p.isNative950()||p.getRealChannel()==null||!p.getRealChannel().isActive())return;
        verify();Native950InventionScreens.send(p,com.rs.network.protocol.modern950.Native950Packets.runClientScript(1211,body,5,-120,warning?1:0));
    }
}
