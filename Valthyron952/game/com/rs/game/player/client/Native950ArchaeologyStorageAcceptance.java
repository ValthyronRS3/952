package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.WorldObject;
import com.rs.game.player.Skills;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import com.rs.network.protocol.modern950.Native950Packets;
import java.io.*;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;
/** Actual object/dialogue/button ISAAC path and independently decoded storage frames. */
public final class Native950ArchaeologyStorageAcceptance {
 static int checks,inputs;
 static void require(boolean b,String why){checks++;if(!b)throw new AssertionError(why);}
 public static void main(String[] a)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
  Cache.initFlatReadOnly(Paths.get(a[0]));Native950ArchaeologyStorageUi.verify();
  Native950World.getInstance().execute(()->{try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){check(f);}return null;}).get(180,TimeUnit.SECONDS);
  require(com.rs.cores.CoresManager.getNative950Scheduler().failed()==0,"Scheduler errors");
  System.out.println("PASS Archaeology material catalogue: "+checks+" checks; "+inputs+" encrypted inputs; 45 ordinary materials; saved-slot remap, live refresh, no mutation, detail/close/walk and replacement ownership. Read-only477 regression; interactive660 is covered by Native950MaterialTransferAcceptance. Collections/relics remain pending.");
 }
 static Map<Integer,Integer> wire(Native950ProductionThirdPassAcceptance.Fixture f)throws Exception{
  byte[] last=null;
  for(Native950ProductionThirdPassAcceptance.Fixture.CapturedPacket p:f.captured)if(p.kind==ServerPacket.UPDATE_INV_FULL&&p.body.length>=5&&((p.body[0]&255)<<8|(p.body[1]&255))==885)last=p.body;
  require(last!=null,"Missing885 frame");DataInputStream in=new DataInputStream(new ByteArrayInputStream(last));
  require(in.readUnsignedShort()==885&&in.readUnsignedByte()==0&&in.readUnsignedShort()==45,"Wrong885 span");Map<Integer,Integer> out=new HashMap<>();
  for(int i=0;i<45;i++){int id=(in.readUnsignedByte()<<16|in.readUnsignedShort())-1;int count=in.readUnsignedByte();if(count==255)count=in.readInt();if(id>=0){require(count>0&&out.put(id,count)==null,"Invalid duplicate885 cell");}}
  require(in.available()==0,"Trailing885 data");return out;
 }
 static void button(Native950ProductionThirdPassAcceptance.Fixture f,int comp,int slot,int id,int op){Native950ItemSetsAcceptance.button(f,477,comp,slot,id,op);inputs++;f.run(1);}
 static void check(Native950ProductionThirdPassAcceptance.Fixture f)throws Exception{
  f.clear();f.level(Skills.ARCHAEOLOGY,120);WorldObject bench=f.station(115421);int[] ids=Native950Archaeology.materialIds(),stock=new int[64];
  for(int i=0;i<ids.length;i++)stock[i]=100000+i;Native950Archaeology.restoreMaterials(f.player,stock);
  f.object(bench,1);inputs++;f.run(4);f.choose(1);inputs++;f.run(2);
  require(Native950ArchaeologyStorageUi.isOpen(f.player),"Workbench View stored materials did not mount native477");
  f.send(io.netty.buffer.Unpooled.buffer(1).writeByte((5+f.clientCipher.getAsInt())&255));inputs++;f.run(1);
  require(Native950ArchaeologyStorageUi.isOpen(f.player),"Dialogue close echo removed fresh catalogue");
  Map<Integer,Integer> view=wire(f);require(view.size()==45,"Lost catalogue material");
  for(int i=2;i<ids.length;i++)require(view.get(ids[i])!=null&&view.get(ids[i])==stock[i],"Save-to-client slot identity mismatch "+ids[i]);
  require(!view.containsKey(49444)&&!view.containsKey(49445),"Tutorial material leaked into ordinary catalogue");
  int[] before=Native950Archaeology.materials(f.player);
  button(f,8,2,ids[2],4);require(Arrays.equals(before,Native950Archaeology.materials(f.player))&&f.player.getInventory().getFreeSlots()==28,"Forged catalogue withdrawal mutated items");
  button(f,21,-1,-1,1);require(Native950ArchaeologyStorageUi.isOpen(f.player),"Local detail close closed the whole view");
  button(f,11,0,-1,1);require(Native950ArchaeologyStorageUi.isOpen(f.player),"Malformed close admitted");
  stock[5]++;Native950Archaeology.restoreMaterials(f.player,stock);f.run(1);require(wire(f).get(ids[5])==stock[5],"Open catalogue stopped refreshing");
  button(f,11,-1,-1,1);require(!Native950ArchaeologyStorageUi.isOpen(f.player),"Exact native Close did not close477");
  Native950Archaeology.showMaterials(f.player);f.run(1);require(Native950ArchaeologyStorageUi.isOpen(f.player),"Reopen failed");
  Thread.sleep(1550);f.send(io.netty.buffer.Unpooled.buffer(1).writeByte((5+f.clientCipher.getAsInt())&255));inputs++;f.run(1);
  require(!Native950ArchaeologyStorageUi.isOpen(f.player),"Settled native CLOSE_MODAL left catalogue open");
  Native950Archaeology.showMaterials(f.player);f.run(1);
  f.input.walking();f.run(1);require(!Native950ArchaeologyStorageUi.isOpen(f.player),"Walking left catalogue mounted");
  Native950Archaeology.showMaterials(f.player);f.run(1);
  f.player.getInterfaceManager().registerNativeOpen(859,1477,736);f.captured.clear();f.run(1);
  require(!Native950ArchaeologyStorageUi.isOpen(f.player),"Superseded477 owner stayed current");
  require(f.player.getInterfaceManager().getInterfaceParentId(859)==(1477<<16|736),"Old catalogue removed replacement window");
  for(Native950ProductionThirdPassAcceptance.Fixture.CapturedPacket frame:f.captured)require(frame.kind!=ServerPacket.IF_CLOSESUB,"Stale catalogue emitted close against replacement");
  f.player.getInterfaceManager().unregisterNativeOpen(859);
  Native950Archaeology.showMaterials(f.player);f.run(1);f.player.setHitpoints(0);f.run(1);
  require(f.player.getInterfaceManager().getInterfaceParentId(477)!= (1477<<16|736),"Death left catalogue mounted");
  f.player.setHitpoints(f.player.getMaxHitpoints());Native950Archaeology.restoreMaterials(f.player,new int[64]);Native950Archaeology.showMaterials(f.player);f.run(1);
  require(wire(f).isEmpty(),"Empty storage reused stale cells");button(f,11,-1,-1,1);
 }
}
