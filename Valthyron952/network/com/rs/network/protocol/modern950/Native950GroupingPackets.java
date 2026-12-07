package com.rs.network.protocol.modern950;

import java.io.ByteArrayOutputStream;
import java.util.*;
import com.rs.network.protocol.modern950.Native950Packets.Packet;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;

/** Native950 PLAYER_GROUP_FULL: dispatch140143990 / reader14030d790, members14030f650. */
public final class Native950GroupingPackets {
 public static final int CAPACITY=5;
 public static final class Member {
  public final String name;public final int rank,state;public final int[] xp;
  public Member(String name,int rank,int state,int[] xp){
   if(name==null||name.isEmpty()||name.length()>12||rank<0||rank>4||state<0||state>1||xp==null||xp.length>29)throw new IllegalArgumentException("Group member");
   Native950SocialPackets.encode(name);this.name=name;this.rank=rank;this.state=state;this.xp=xp.clone();for(int x:xp)if(x<0)throw new IllegalArgumentException("Group skill XP");
  }
 }
 public static Packet clear(){return Native950Packets.packet(ServerPacket.PLAYER_GROUP_FULL,new byte[0]);}
 public static Packet full(long id,int revision,String name,int activity,Collection<Member> members){
  if(id<1||revision<0||name==null||name.length()>40||members==null||members.isEmpty()||members.size()>CAPACITY||activity<0)throw new IllegalArgumentException("Group");
  Writer w=new Writer();w.u8(1);w.u8(4); // version1; bit2 includes member names, bit0 matchmaking=false.
  w.i32(revision);w.i64(id);w.string(name);w.u16(CAPACITY);w.i32(0);w.i64(0);w.u16(members.size());
  Set<String> seen=new HashSet<>();int leaders=0;
  for(Member m:members){if(m==null||!seen.add(m.name.toLowerCase(Locale.ROOT)))throw new IllegalArgumentException("Duplicate group member");if(m.rank==4)leaders++;
   w.string(m.name);w.u8(2); // online is bit1 -> member+0x34 (native0040); bit0 is unrelated.
   w.u8(m.xp.length);for(int xp:m.xp)w.i32(xp);w.u16(0); // no optional member variables.
   w.u16(1);w.u8(m.rank);w.u8(m.state);w.u8(0); // world1, rank, readiness, one local team.
  }
  if(leaders!=1)throw new IllegalArgumentException("Group must have one leader");
  w.u16(0); // no banned members.
  w.u16(1);w.u16(16);w.i32(activity); // group-domain9 variable16, cache2/80/16 type0 integer.
  return Native950Packets.packet(ServerPacket.PLAYER_GROUP_FULL,w.bytes());
 }
 /** Reader14010e1c0: ordinal:u16, clear:u8, typed varplayer entries until frame end. */
 public static Packet health(int ordinal,int lifePoints,int maximumLifePoints){
  if(ordinal<0||ordinal>=CAPACITY||lifePoints<0||maximumLifePoints<1)throw new IllegalArgumentException("Group health");
  Writer w=new Writer();w.u16(ordinal);w.u8(1);w.u16(13537);w.i32(lifePoints);w.u16(13538);w.i32(maximumLifePoints);
  return Native950Packets.packet(ServerPacket.PLAYER_GROUP_MEMBER_VARS,w.bytes());
 }
 static final class Writer {
  final ByteArrayOutputStream out=new ByteArrayOutputStream();void u8(int n){out.write(n);}void u16(int n){u8(n>>>8);u8(n);}void i32(int n){u16(n>>>16);u16(n);}void i64(long n){i32((int)(n>>>32));i32((int)n);}void string(String s){byte[] b=Native950SocialPackets.encode(s);out.write(b,0,b.length);u8(0);}byte[] bytes(){return out.toByteArray();}
 }
 private Native950GroupingPackets(){}
}
