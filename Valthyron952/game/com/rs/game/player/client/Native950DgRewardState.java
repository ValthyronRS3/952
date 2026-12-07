package com.rs.game.player.client;
import com.rs.game.player.Player;import java.io.*;import java.util.*;
/** 88 bytes within module135's128-byte envelope; unknown/corrupt versions are preserved and refused. */
final class Native950DgRewardState {
 static final int SLOT=0,BYTES=88;final int[] pool=new int[16],quantity=new int[16],ammo=new int[2],amount=new int[2];final int[][] sets=new int[4][6];int selected;long journals;
 Native950DgRewardState(){for(int[] s:sets)Arrays.fill(s,-1);}
 static Native950DgRewardState read(Player p){byte[] raw=Native950BossState.get(p,Native950DgRewardData.KEY,SLOT);Native950DgRewardState s=new Native950DgRewardState();if(raw==null)return s;
  try{DataInputStream in=new DataInputStream(new ByteArrayInputStream(raw));int v=in.readUnsignedByte();if(v==1?raw.length!=72:v!=2||raw.length!=BYTES)throw new IOException();for(int i=0;i<16;i++){s.pool[i]=in.readUnsignedShort();s.quantity[i]=v==2?in.readUnsignedByte():s.pool[i]==0?0:1;}for(int[] set:s.sets)for(int i=0;i<6;i++)set[i]=in.readUnsignedByte()-1;s.selected=in.readUnsignedByte();for(int i=0;i<2;i++){s.ammo[i]=in.readUnsignedShort();s.amount[i]=in.readUnsignedByte();}s.journals=in.readLong();s.validate();return s;}catch(IOException|IllegalArgumentException bad){throw new IllegalStateException("Saved Dungeoneering bindings are unavailable; existing progress has been preserved.");}}
 void validate(){Set<Integer> seen=new HashSet<>();for(int id:pool)if(id!=0&&(!seen.add(id)||!Native950DgRewardData.BOUND.containsKey(id)||Native950DgRewardData.BOUND.get(id).ammo))throw new IllegalArgumentException();
  for(int i=0;i<16;i++)if(pool[i]==0?quantity[i]!=0:quantity[i]<1||quantity[i]>125||Native950CacheItems.definition(pool[i]).stackable!=1&&quantity[i]!=1)throw new IllegalArgumentException();
  if(selected<0||selected>3||(journals>>>60)!=0)throw new IllegalArgumentException();for(int[] set:sets){Set<Integer> indices=new HashSet<>();for(int n:set)if(n< -1||n>15||n>=0&&(pool[n]==0||!indices.add(n)))throw new IllegalArgumentException();}
  for(int i=0;i<2;i++)if(ammo[i]==0?amount[i]!=0:amount[i]<1||amount[i]>225||!Native950DgRewardData.BOUND.containsKey(ammo[i])||!Native950DgRewardData.BOUND.get(ammo[i]).ammo)throw new IllegalArgumentException();if(ammo[0]!=0&&ammo[0]==ammo[1])throw new IllegalArgumentException();}
 byte[] encode(){validate();try{ByteArrayOutputStream bytes=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(bytes);out.writeByte(2);for(int i=0;i<16;i++){out.writeShort(pool[i]);out.writeByte(quantity[i]);}for(int[] set:sets)for(int n:set)out.writeByte(n+1);out.writeByte(selected);for(int i=0;i<2;i++){out.writeShort(ammo[i]);out.writeByte(amount[i]);}out.writeLong(journals);if(bytes.size()!=BYTES)throw new AssertionError();return bytes.toByteArray();}catch(IOException impossible){throw new AssertionError(impossible);}}
 Native950FeatureState prepare(Player p){return Native950BossState.apply(Native950FeatureState.stored(p),Native950DgRewardData.KEY,SLOT,encode());}
 boolean known(int id){int n=Native950DgRewardData.JOURNALS.indexOf(id);return n>=0&&(journals&(1L<<n))!=0;}
 void learn(int id){int n=Native950DgRewardData.JOURNALS.indexOf(id);if(n<0)throw new IllegalArgumentException();journals|=1L<<n;}
}
