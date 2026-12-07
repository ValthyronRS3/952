package com.rs.network.protocol.modern950;

import java.io.ByteArrayOutputStream;

/** Current950 0x1400f1320. This packet updates the named actor's overhead AND the chatbox. */
public final class Native950PublicChatPackets {
    public static Native950Packets.Packet message(int playerIndex,int colour,int effect,String text) {
        return message(playerIndex,colour,effect,text,0);
    }
    public static Native950Packets.Packet message(int playerIndex,int colour,int effect,String text,int rights) {
        if(playerIndex<1||playerIndex>2047)throw new IllegalArgumentException("Public speaker index");
        if(colour<0||colour>11||effect<0||effect>5)throw new IllegalArgumentException("Public style");
        if(rights!=0&&rights!=2)throw new IllegalArgumentException("Public rights");
        if(text==null||text.isEmpty()||text.length()>1536)throw new IllegalArgumentException("Public text");
        for(char c:text.toCharArray())if(Character.isISOControl(c))throw new IllegalArgumentException("Public control character");
        byte[] encoded=Native950Actions.encodeHuffman(text);
        // Both input87 and output89 use a single-byte length. Output adds three bytes to the input body.
        if(encoded.length+5>255)throw new IllegalArgumentException("Public message exceeds native frame");
        ByteArrayOutputStream out=new ByteArrayOutputStream(encoded.length+5);
        out.write(playerIndex>>>8);out.write(playerIndex);out.write(colour);out.write(effect);
        // 0 is ordinary chat type 2. 2 is crown-table row 2, chat image 1. Bit15 of style stays clear.
        out.write(rights);
        out.write(encoded,0,encoded.length);
        return Native950Packets.packet(Native950Protocol.ServerPacket.MESSAGE_PUBLIC,out.toByteArray());
    }
    private Native950PublicChatPackets(){}
}
