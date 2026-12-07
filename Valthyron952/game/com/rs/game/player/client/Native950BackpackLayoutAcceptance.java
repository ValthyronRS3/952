package com.rs.game.player.client;

import com.rs.cache.Cache;
import com.rs.cache.loaders.GeneralRequirementMap;
import com.rs.network.protocol.modern950.Native950Packets;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import java.nio.ByteBuffer;
import java.nio.file.Paths;
import java.util.List;

/** Paired native frame/style contract; actual pixels are verified in the client. */
public final class Native950BackpackLayoutAcceptance {
    private static int checks;
    public static void main(String[] args)throws Exception {
        if(args.length!=1)throw new IllegalArgumentException("Usage: Native950BackpackLayoutAcceptance <cache>");
        Cache.initFlatReadOnly(Paths.get(args[0]));Native950BackpackLayout.verify();
        List<Native950Packets.Packet> packets=Native950BackpackLayout.packets((1477<<16)|104);
        check(packets.size()==2,"only frame rebuild and inventory layout are requested");
        check(script(packets.get(0),8411,2,0),"outer Backpack frame rebuild precedes inventory layout");
        check(script(packets.get(1),8680,1473<<16),"native grid recalculates after its frame");
        for(int parent:new int[]{-1,(1448<<16)|3,(1477<<16)|105,(762<<16)|1})
            check(Native950BackpackLayout.packets(parent).isEmpty(),"non-HUD owner remains untouched");
        GeneralRequirementMap normal=GeneralRequirementMap.getMap(21255);
        GeneralRequirementMap classic=GeneralRequirementMap.getMap(normal.getIntValue(3795));
        int normalInset=normal.getIntValue(3547)+normal.getIntValue(3549)+normal.getIntValue(3586);
        int classicInset=classic.getIntValue(3547)+classic.getIntValue(3549)+classic.getIntValue(3586);
        check(normalInset==40&&classicInset==8,"paired normal and focused styles have distinct body insets");
        check(Math.min(15,(315-classicInset-33-7*36)/2)==11,
                "authored Classic315px rectangle already fits the full seven-row inventory");
        check(Math.min(15,(315-normalInset-33-7*36)/2)==-5,
                "using the normal frame inset inside Classic geometry can clip first row");
        // No geometry or persistence packets are emitted. Modern mode uses its own
        // native style on the same calls, preserving the user's rectangle and docking.
        System.out.println("PASS Backpack layout: "+checks+" native ownership, script ordering, style and Classic capacity checks.");
    }
    private static boolean script(Native950Packets.Packet packet,int id,int... values) {
        if(packet.type()!=ServerPacket.RUNCLIENTSCRIPT)return false;
        ByteBuffer b=ByteBuffer.wrap(packet.payload());
        for(int ignored:values)if(b.get()!='i')return false;
        if(b.get()!=0)return false;
        for(int i=values.length-1;i>=0;i--)if(b.getInt()!=values[i])return false;
        return b.getInt()==id&&!b.hasRemaining();
    }
    private static void check(boolean pass,String message){checks++;if(!pass)throw new AssertionError(message);}
}
