package com.rs.network.protocol.modern950;
import java.io.ByteArrayOutputStream;
import java.util.*;
import com.rs.network.protocol.modern950.Native950Packets.Packet;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
/** Independent950 native readers14014cfb0/14014f0b0/1400f32d0. Own slot0, guest slot-1. */
public final class Native950ClanPackets {
 public static final class Member {public final String name;public final int rank,world;public Member(String name,int rank,int world){check(name,12);if(rank<-1||rank>126||world<0||world>65535)throw new IllegalArgumentException("Clan member");this.name=name;this.rank=rank;this.world=world;}}
 private static void selector(int n){if(n!=0&&n!=-1)throw new IllegalArgumentException("Clan channel");}
 public static Packet clearRoster(int channel){selector(channel);return Native950Packets.packet(ServerPacket.CLANCHANNEL_FULL,new byte[]{(byte)channel});}
 public static Packet clearSettings(int channel){selector(channel);return Native950Packets.packet(ServerPacket.CLANSETTINGS_FULL,new byte[]{(byte)channel});}
 public static Packet roster(int channel,long id,long version,String title,boolean guestTalk,Collection<Member> members){selector(channel);check(title,20);if(id<1||version<1||members==null||members.size()>500)throw new IllegalArgumentException("Clan roster");W w=new W();w.b(channel);w.b(2);w.l(id);w.l(version);w.s(title);w.b(0);w.b(100);w.b(guestTalk?-1:0);w.h(members.size());for(Member m:members){w.s(m.name);w.b(m.rank);w.h(m.world);}return Native950Packets.packet(ServerPacket.CLANCHANNEL_FULL,w.bytes());}
 public static Packet settings(int channel,long version,String title,boolean enter,boolean talk,Collection<Member> members,Collection<String>bans,String motto){selector(channel);check(title,20);if(version<1||members==null||members.size()>500||bans==null||bans.size()>100)throw new IllegalArgumentException("Clan settings");W w=new W();w.b(channel);w.b(3);w.b(2);w.i((int)version);w.i(0);w.h(members.size());w.b(bans.size());w.s(title);w.b(enter?1:0);w.b(talk?-1:0);w.b(100);w.b(127);w.b(0);for(Member m:members){if(m.rank<0)throw new IllegalArgumentException("Guest in settings");w.s(m.name);w.b(m.rank);w.i(0);}for(String banned:bans){check(banned,12);w.s(banned);}w.h(motto.isEmpty()?0:1);if(!motto.isEmpty()){check(motto,80);w.i(0x80000001);w.s(motto);}return Native950Packets.packet(ServerPacket.CLANSETTINGS_FULL,w.bytes());}
 public static Packet message(int channel,String sender,long id,String text){return message(channel,sender,id,text,0);}
 public static Packet message(int channel,String sender,long id,String text,int rights){selector(channel);check(sender,12);if(id<0||id>0xffffffffffL||text==null||text.isEmpty()||text.length()>256)throw new IllegalArgumentException("Clan message");if(rights!=0&&rights!=2)throw new IllegalArgumentException("Clan rights");W w=new W();w.b(channel);w.s(sender);w.h((int)(id>>>24));w.t((int)id);w.b(rights);w.raw(Native950Actions.encodeHuffman(text));if(w.bytes().length>255)throw new IllegalArgumentException("Clan message frame");return Native950Packets.packet(ServerPacket.MESSAGE_CLANCHANNEL,w.bytes());}
 private static void check(String s,int max){if(s==null||s.length()<1||s.length()>max)throw new IllegalArgumentException("Clan string");Native950SocialPackets.encode(s);}
 private static final class W {final ByteArrayOutputStream out=new ByteArrayOutputStream();void b(int v){out.write(v);}void h(int v){b(v>>>8);b(v);}void t(int v){b(v>>>16);b(v>>>8);b(v);}void i(int v){h(v>>>16);h(v);}void l(long v){i((int)(v>>>32));i((int)v);}void raw(byte[] b){out.write(b,0,b.length);}void s(String s){raw(Native950SocialPackets.encode(s));b(0);}byte[] bytes(){return out.toByteArray();}}
 private Native950ClanPackets(){}
}
