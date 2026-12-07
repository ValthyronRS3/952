package com.rs.network.protocol.modern950;

import java.io.ByteArrayOutputStream;
import java.util.Collection;
import com.rs.network.protocol.modern950.Native950Packets.Packet;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;

/** 950 full Friends Chat roster and ordinary chat: native readers1400f88f0/1400f2c80. */
public final class Native950FriendsChatPackets {
    public static final int CAPACITY=100;
    public static final class Member {
        public final String name;public final int world,rank;
        public Member(String name,int world,int rank){checkName(name);if(world<1||world>65535||rank<-1||rank>7)throw new IllegalArgumentException("Friends Chat member");this.name=name;this.world=world;this.rank=rank;}
    }
    public static Packet leave(){return Native950Packets.packet(ServerPacket.UPDATE_FRIENDS_CHAT,new byte[0]);}
    public static Packet roster(String owner,String title,Collection<Member> members){return roster(owner,title,7,members);}
    public static Packet roster(String owner,String title,int minKick,Collection<Member> members){
        checkName(owner);checkName(title);if(minKick<2||minKick>7)throw new IllegalArgumentException("Kick rank");if(members==null||members.size()>CAPACITY)throw new IllegalArgumentException("Friends Chat roster");
        Writer w=new Writer();w.string(owner);w.u8(0);w.string(title);w.u8(minKick);
        w.smart(members.size()+1); // Native reader subtracts1;0 means keep existing roster.
        for(Member member:members){if(member==null)throw new IllegalArgumentException("Member");w.string(member.name);w.u8(0);w.u16(member.world);w.u8(member.rank);w.string("World "+member.world);}
        return Native950Packets.packet(ServerPacket.UPDATE_FRIENDS_CHAT,w.bytes());
    }
    public static Packet message(String sender,String title,long id,String text){return message(sender,title,id,text,0);}
    public static Packet message(String sender,String title,long id,String text,int rights){
        checkName(sender);checkName(title);if(id<0||id>0xffffffffffL||text==null||text.isEmpty()||text.length()>256)throw new IllegalArgumentException("Friends Chat message");
        if(rights!=0&&rights!=2)throw new IllegalArgumentException("Friends Chat rights");
        Writer w=new Writer();w.u8(0);w.string(sender);w.string(title);w.u16((int)(id>>>24));w.u24((int)id);w.u8(rights);w.raw(Native950Actions.encodeHuffman(text));
        byte[] body=w.bytes();if(body.length>255)throw new IllegalArgumentException("Friends Chat message exceeds native byte frame");
        return Native950Packets.packet(ServerPacket.MESSAGE_FRIENDS_CHAT,body);
    }
    private static void checkName(String s){if(s==null||s.length()<1||s.length()>12)throw new IllegalArgumentException("Friends Chat name");Native950SocialPackets.encode(s);}
    private static final class Writer {
        final ByteArrayOutputStream out=new ByteArrayOutputStream();void u8(int n){out.write(n);}void u16(int n){u8(n>>>8);u8(n);}void u24(int n){u8(n>>>16);u8(n>>>8);u8(n);}
        void smart(int n){if(n<0||n>32767)throw new IllegalArgumentException("Smart");if(n<128)u8(n);else u16(n+32768);}
        void raw(byte[] b){out.write(b,0,b.length);}void string(String s){raw(Native950SocialPackets.encode(s));u8(0);}byte[] bytes(){return out.toByteArray();}
    }
    private Native950FriendsChatPackets(){}
}
