package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import java.nio.ByteBuffer;
import java.nio.file.Paths;
import java.util.*;

/** Cache-verified ownership and literal packet geometry. Live rendering is a separate check. */
public final class Native950HudFramesAcceptance {
    private static int checks;
    public static void main(String[] args)throws Exception {
        if(args.length!=1)throw new IllegalArgumentException("Usage: Native950HudFramesAcceptance <cache>");
        Cache.initFlatReadOnly(Paths.get(args[0]));Native950HudFrames.verify();
        for(int[] row:Native950HudFrames.FRAMES) {
            List<Native950Packets.Packet> hud=Native950HudFrames.mountPackets(row[1],1477,row[2]);
            check(hud.size()==4,"root mount has exactly chrome/inset edits for slot "+row[0]);
            check(hide(hud.get(0),(row[1]<<16)|row[3],true),"only inner background hidden");
            check(hide(hud.get(1),(row[1]<<16)|row[5],true),"only inner title/edge chrome hidden");
            check(script(hud.get(2),13268,0,0,0,0,(row[1]<<16)|row[4]),"content begins at available body origin");
            check(script(hud.get(3),11145,0,0,1,1,(row[1]<<16)|row[4]),"content fills parent rather than retaining title inset");
            check(Native950HudFrames.mountPackets(row[1],1477,9999).isEmpty(),"unrelated root slot untouched");
            check(Native950HudFrames.mountPackets(row[1],1448,4).isEmpty(),"management wrapper sibling untouched");
        }
        check(Native950HudFrames.FRAMES.size()==30,"all paired frame contracts covered");
        for(int column:new int[]{3,5,7,9,11}) {
            List<Native950Packets.Packet> page=Native950HudFrames.mountPackets(1462,1448,column);
            check(page.size()==3&&hide(page.get(0),(1462<<16)|1,false)
                    &&hide(page.get(1),(1462<<16)|36,false)&&script(page.get(2),8410,3),
                    "management equipment recovers its own title and native inset");
        }
        check(Native950HudFrames.mountPackets(1473,1477,104).isEmpty(),"unframed HUD backpack is not mistaken for framed Loadout1474");
        check(Native950HudFrames.mountPackets(1466,1477,301).isEmpty(),"unframed HUD skills are not mistaken for management320");
        check(Native950HudFrames.mountPackets(662,1477,126).isEmpty(),"familiar has no duplicate inner frame");
        check(Native950HudFrames.mountPackets(1462,1426,0).isEmpty(),"service-owned modal untouched");
        // The same face must switch policies on every relocation, including repeated cycles.
        for(int cycle=0;cycle<3;cycle++) {
            check(hide(Native950HudFrames.mountPackets(1783,1477,377).get(1),(1783<<16)|30,true),"quest HUD single header");
            check(hide(Native950HudFrames.mountPackets(1783,1448,3).get(1),(1783<<16)|30,false),"quest management title restored");
        }
        System.out.println("PASS HUD frames: "+checks+" checks; 30 cache-pinned contracts, root/management relocation, inner-only chrome, proportional body geometry and unframed exclusions.");
    }
    private static boolean hide(Native950Packets.Packet packet,int hash,boolean hidden) {
        if(packet.type()!=ServerPacket.IF_SETHIDE)return false;byte[] b=packet.payload();
        return b.length==5&&((b[2]&255)<<24|(b[3]&255)<<16|(b[0]&255)<<8|b[1]&255)==hash
                &&(b[4]!=0)==hidden;
    }
    private static boolean script(Native950Packets.Packet packet,int id,int... expected) {
        if(packet.type()!=ServerPacket.RUNCLIENTSCRIPT)return false;ByteBuffer b=ByteBuffer.wrap(packet.payload());
        for(int ignored:expected)if(b.get()!='i')return false;
        if(b.get()!=0)return false;
        for(int i=expected.length-1;i>=0;i--)if(b.getInt()!=expected[i])return false;
        return b.getInt()==id&&!b.hasRemaining();
    }
    private static void check(boolean value,String message){checks++;if(!value)throw new AssertionError(message);}
}
