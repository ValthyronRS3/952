package com.rs.network.protocol.modern950;

import java.nio.ByteBuffer;

/** Native950 offer84: its version3 body supports24-bit item IDs and64-bit prices.
 * Evidence: protocol-analysis/grand-exchange-950-wire.json, parsers140105b60/1401536b0.
 * Byte0 is the book(ordinary0); byte1 is the offer slot. Version1's21byte body is not valid84.
 */
public final class Native950GrandExchangeWire {
    public static final long MAX_COINS=2147483649147483647L;
    private Native950GrandExchangeWire(){}
    public static Native950Packets.Packet offer(int slot,int state,int itemId,long unitPrice,int quantity,int filled,long gross){
        return Native950Packets.packet(Native950Protocol.ServerPacket.UPDATE_GE_OFFER,payload(slot,state,itemId,unitPrice,quantity,filled,gross));
    }
    public static byte[] payload(int slot,int state,int itemId,long unitPrice,int quantity,int filled,long gross){
        if(slot<0||slot>7)throw new IllegalArgumentException("GE slot");
        ByteBuffer out=ByteBuffer.allocate(36);out.put((byte)0).put((byte)slot);
        if(state==0){if(itemId!=-1||quantity!=0||filled!=0||unitPrice!=0||gross!=0)throw new IllegalArgumentException("Nonempty cleared GE offer");return out.array();}
        if(state!=2&&state!=5&&state!=10&&state!=13)throw new IllegalArgumentException("GE state");
        if(itemId<0||itemId>=0xffffff||unitPrice<1||unitPrice>MAX_COINS||quantity<1||filled<0||filled>quantity||gross<0||gross>MAX_COINS)
            throw new IllegalArgumentException("GE offer values");
        out.put((byte)7).put((byte)3).put((byte)state);
        out.put((byte)(itemId>>>16)).put((byte)(itemId>>>8)).put((byte)itemId);
        out.putLong(unitPrice).putInt(quantity).putInt(filled).putLong(gross).putInt(0);
        if(out.position()!=36)throw new AssertionError("GE v3 width");return out.array();
    }
    /** Three native collection slots: ordinary item, low coins, billion coins. The billion icon
     * is presentation only; the durable exchange service remains the sole collection authority. */
    public static Native950Packets.Packet collection(int container,int itemId,int quantity,long coins){
        if(quantity<0||coins<0||coins>MAX_COINS||itemId< -1||quantity>0&&itemId<0)throw new IllegalArgumentException("GE collection");
        long billions=coins/1000000000L;int low=(int)(coins%1000000000L);
        // Retail ceiling includes an extra2147483647 low coins beyond INT_MAX billions.
        if(billions>Integer.MAX_VALUE){low=(int)(coins-(long)Integer.MAX_VALUE*1000000000L);billions=Integer.MAX_VALUE;}
        // The UI reads the ordinary item's amount from display slot0. Keep it first. When
        // money is an exact billion, borrow one billion into lowcoins so the native coin merge
        // helper17386 sees a nonempty low-coin identity and preserves the second display slot.
        if(coins>0&&low==0){low=1000000000;billions--;}
        int[] ids,amounts;
        if(quantity>0){ids=new int[]{itemId,low==0?-1:995,billions==0?-1:54830};amounts=new int[]{quantity,low,(int)billions};}
        else{ids=new int[]{low==0?-1:995,billions==0?-1:54830,-1};amounts=new int[]{low,(int)billions,0};}
        return Native950Packets.inventoryFull(container,false,ids,amounts);
    }
}
