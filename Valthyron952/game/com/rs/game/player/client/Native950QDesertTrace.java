package com.rs.game.player.client;
import com.rs.game.WorldTile;
import com.rs.game.player.Player;
import java.io.*;

/** Bounded provenance for the actual Damis corpse and the one mortal Stranger. Unknown versions stay intact. */
final class Native950QDesertTrace {
 static final int TAG=309,VERSION=1,LENGTH=16;
 final int shadowTile,seen;final boolean strangerDead;final long strangerDue;
 Native950QDesertTrace(int tile,int seen,boolean dead,long due){shadowTile=tile;this.seen=seen;strangerDead=dead;strangerDue=due;}
 static Native950QDesertTrace read(Player p){
  byte[] b=Native950FeatureState.stored(p).get(TAG);if(b==null)return new Native950QDesertTrace(0,0,false,0);
  if(b.length!=LENGTH)return null;
  try{DataInputStream in=new DataInputStream(new ByteArrayInputStream(b));if(in.readUnsignedByte()!=VERSION)return null;int seen=in.readUnsignedByte(),dead=in.readUnsignedByte(),reserved=in.readUnsignedByte(),tile=in.readInt();long due=in.readLong();
   if(seen>15||dead>1||reserved!=0||due<0||due>32503680000000L||dead==1&&due!=0)return null;
   if(tile!=0&&!shadow(new WorldTile(tile)))return null;
   return new Native950QDesertTrace(tile,seen,dead==1,due);
  }catch(IOException bad){return null;}
 }
 static boolean valid(Player p){return read(p)!=null;}
 static boolean shadow(WorldTile t){return t!=null&&t.getPlane()==0&&t.getX()>=2624&&t.getX()<=2751&&t.getY()>=5056&&t.getY()<=5119;}
 Native950FeatureState plan(Player p){
  if(read(p)==null)return null;
  try{ByteArrayOutputStream bytes=new ByteArrayOutputStream(LENGTH);DataOutputStream out=new DataOutputStream(bytes);out.writeByte(VERSION);out.writeByte(seen);out.writeByte(strangerDead?1:0);out.writeByte(0);out.writeInt(shadowTile);out.writeLong(strangerDue);out.flush();
   Native950FeatureState next=Native950FeatureState.stored(p).with(TAG,bytes.toByteArray());return Native950FarmingPlanterPurchase.saveFits(p,next,TAG)?next:null;
  }catch(IOException|IllegalArgumentException full){return null;}
 }
 static boolean died(Player p,WorldTile tile){Native950QDesertTrace old=read(p);if(old==null||!shadow(tile))return false;Native950FeatureState next=new Native950QDesertTrace(tile.getTileHash(),old.seen,old.strangerDead,old.strangerDue).plan(p);if(next==null)return false;next.commit(p);return true;}
 static WorldTile shadowDeath(Player p,Native950QDesertShadow branch){Native950QDesertTrace s=read(p);return s!=null&&s.shadowTile!=0&&branch.ready(p)&&branch.finished(p)?new WorldTile(s.shadowTile):null;}
 private Native950QDesertTrace(){this(0,0,false,0);}
}
