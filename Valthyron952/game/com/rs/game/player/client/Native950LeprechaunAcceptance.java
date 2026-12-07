package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.controllers.Controller;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.io.*;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.TimeUnit;

/** Real cache, real saved feature tail and encrypted NPC/interface/item-on-NPC commands. */
public final class Native950LeprechaunAcceptance {
 public static void main(String[]args)throws Exception {
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
  Cache.initFlatReadOnly(Paths.get(args[0]));
  Native950World.getInstance().execute(()->{check();return null;}).get(90,TimeUnit.SECONDS);
  System.out.println("PASS: 342 cache pins; encrypted Exchange761/Note produce/item-on-NPC, capacity and note caps, exact watering-can state, shared durable storage, corruption/stale/metadata/controller/remote-NPC refusals and untouched metadata preservation.");
  System.out.println("LIMIT: fourteen tool/supply categories and pinned crop/herb/root produce; automatic composting has separate acceptance; retail storage interface pixels remain unverified.");
 }
 private static void check()throws Exception{
  Native950Leprechaun.verifyCacheBindings();
  Native950LeprechaunSpawns.verifyCacheBindings();
  require(Native950LeprechaunSpawns.spawns().size()==1&&Native950LeprechaunSpawns.spawns().get(0).npcId==7560,"Harmony Island tool leprechaun spawn row missing");
  for(int id:new int[]{20109,20110,20111,20311,20470,8000,2861})
   require(Native950Leprechaun.isLeprechaun(NPC.createNative950Diagnostic(id,new WorldTile(0,0,0))),"Pinned tool attendant "+id+" was not admitted");
  try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
   Native950NpcView view=new Native950NpcView(null,null);java.lang.reflect.Field field=Native950Interactions.class.getDeclaredField("npcView");field.setAccessible(true);field.set(f.input,view);
   NPC a=NPC.createNative950Diagnostic(3021,f.player.transform(1,0,0)),b=NPC.createNative950Diagnostic(2861,f.player.transform(0,1,0));
   World.addNative950Npc(a);World.updateEntityRegion(a);World.addNative950Npc(b);World.updateEntityRegion(b);
   try{
    f.run(2);view.synchronize(f.player,f.channel,15,true);f.drain();require(view.canInteract(f.player,a.getIndex())&&Native950Leprechaun.ready(f.player,a),"Fixture cannot reach published leprechaun");
    f.give(1925,5);f.run(2);Item unrelated=new Item(1205,1,7);f.player.getInventory().items.set(27,unrelated);f.run(2);
    use(f,a,f.slot(1925),1925);f.run(2);
    require(f.amount(1925)==0&&Native950Leprechaun.stored(f.player,1)==5,"Encrypted bucket deposit failed");
    require(f.player.getInventory().getItem(27)==unrelated&&unrelated.getCharges()==7,"Deposit copied away unrelated metadata");
    Native950FeatureState.put(f.player,40000,new byte[]{4,9});byte[] data=save(f);Native950FeatureState.put(f.player,5,null);
    Native950FeatureState.decode(new DataInputStream(new ByteArrayInputStream(data))).restore(f.player);f.drain();
    require(Native950Leprechaun.stored(f.player,1)==5&&Arrays.equals(Native950FeatureState.stored(f.player).get(40000),new byte[]{4,9}),"Storage did not survive the shared feature checkpoint");
    // Exchange -> native761 bucket icon -> Remove1.
    int scripts=f.count(ServerPacket.RUNCLIENTSCRIPT);npc(f,b,1);f.run(2);require(f.count(ServerPacket.RUNCLIENTSCRIPT)>scripts,"Exchange did not publish native Farming Store");
    f.nativeButton(761,28,-1,1925);f.run(2);
    require(f.amount(1925)==1&&Native950Leprechaun.stored(f.player,1)==4,"Shared Teclyn withdrawal did not use encrypted761 control");
    f.input.walking();f.nativeButton(761,28,-1,1925);require(f.amount(1925)==1,"Stale761 panel withdrew another bucket");
    f.clear();f.give(1925,28);f.run(2);int stored=Native950Leprechaun.stored(f.player,1);
    require(!Native950Leprechaun.withdraw(f.player,a,1,1)&&Native950Leprechaun.stored(f.player,1)==stored&&f.amount(1925)==28,"Full inventory removed stored supplies");
    f.clear();f.give(1926,300);f.run(2);use(f,a,f.slot(1926),1926);f.run(2);
    require(Native950Leprechaun.stored(f.player,1)==255&&f.amount(1926)==49,"Noted deposit crossed cap or lost excess notes");
    f.clear();f.give(5336,1);f.run(2);use(f,a,f.slot(5336),5336);f.run(2);
    require(Native950Leprechaun.read(f.player).can==5336&&f.amount(5336)==0,"Stored can lost its water level");
    require(Native950Leprechaun.withdraw(f.player,b,0,1)&&f.amount(5336)==1,"Another leprechaun returned the wrong can");
    f.clear();f.give(5341,1);f.give(7409,1);f.run(2);use(f,a,f.slot(5341),5341);f.run(2);use(f,a,f.slot(7409),7409);f.run(2);
    require(Native950Leprechaun.stored(f.player,9)==1&&Native950Leprechaun.read(f.player).item(13)==7409,"Basic tool/magic secateurs storage failed");
    require(Native950Leprechaun.withdraw(f.player,b,13,1)&&f.amount(7409)==1&&Native950Leprechaun.stored(f.player,13)==0,"Magic secateurs withdrawal changed its variant");
    byte[] v1=new byte[19];v1[0]=1;v1[4]=7;require(Native950Leprechaun.decode(v1).count(1)==7&&Native950Leprechaun.decode(v1).count(9)==0,"Earlier bounded supply save was not retained");
    // A full backpack becomes a stack of notes with no need for a spare slot.
    f.clear();f.give(1942,28);f.run(2);use(f,a,f.slot(1942),1942);f.run(2);
    require(f.amount(1942)==0&&f.amount(1943)==28,"Full-backpack produce noting failed");
    f.clear();f.give(199,3);f.give(249,2);f.give(1511,1);f.give(1942,2);f.run(2);
    Item rich=new Item(1205,1,9);f.player.getInventory().items.set(27,rich);f.run(2);npc(f,a,4);f.run(2);
    require(f.amount(200)==3&&f.amount(250)==2&&f.amount(1943)==2&&f.amount(1511)==1,"Note produce menu omitted supported herbs or converted logs");
    require(f.player.getInventory().getItem(27)==rich&&rich.getCharges()==9,"Note-all copied an untouched metadata item");
    // A metadata-bearing source is never converted, and an overflowing note stack is unchanged.
    f.clear();Item special=new Item(1942,1,4);f.player.getInventory().items.set(0,special);f.run(2);use(f,a,0,1942);f.run(2);
    require(f.player.getInventory().getItem(0)==special&&special.getCharges()==4&&f.amount(1943)==0,"Noting discarded source metadata");
    f.clear();f.give(1942,1);f.give(1943,Integer.MAX_VALUE);f.run(2);use(f,a,f.slot(1942),1942);f.run(2);
    require(f.amount(1942)==1&&f.amount(1943)==Integer.MAX_VALUE,"Note-stack overflow was not atomic");
    f.clear();f.give(6032,1);f.run(2);int compost=Native950Leprechaun.stored(f.player,2);
    f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int count){return false;}});
    require(!Native950Leprechaun.store(f.player,a,2,1,-1,-1)&&f.amount(6032)==1&&Native950Leprechaun.stored(f.player,2)==compost,"Controller veto deleted supplies");f.player.getControlerManager().forceStop();
    final int compostSlot=f.slot(6032);final Item replaced=f.player.getInventory().getItem(compostSlot);
    f.player.getControlerManager().startControler(new Controller(){public void start(){}public boolean canDeleteInventoryItem(int id,int count){f.player.getInventory().items.set(compostSlot,new Item(id,1));return true;}});
    require(!Native950Leprechaun.store(f.player,a,2,1,-1,-1)&&f.amount(6032)==1&&Native950Leprechaun.stored(f.player,2)==compost&&f.player.getInventory().getItem(compostSlot)!=replaced,"Reentrant source replacement committed twice");f.player.getControlerManager().forceStop();
    byte[] good=Native950FeatureState.stored(f.player).get(5);Native950FeatureState.put(f.player,5,new byte[]{1});
    require(!Native950Leprechaun.store(f.player,a,2,1,-1,-1)&&f.amount(6032)==1,"Malformed saved storage erased inventory");Native950FeatureState.put(f.player,5,good);
    Native950Leprechaun.Stock invalid=Native950Leprechaun.read(f.player).copy();invalid.counts[0]=256;
    boolean rejected=false;try{Native950Leprechaun.encode(invalid);}catch(IllegalArgumentException expected){rejected=true;}require(rejected,"Out-of-cap stored row accepted");
    invalid.counts[0]=65536;rejected=false;try{Native950Leprechaun.encode(invalid);}catch(IllegalArgumentException expected){rejected=true;}require(rejected,"Stored row overflow silently wrapped");
    // Distance and removed targets are checked again by the callback, not merely when menu opened.
    npc(f,a,1);f.run(2);World.removeNative950Npc(a);f.nativeButton(761,61,-1,6032);
    require(f.amount(6032)==1&&Native950Leprechaun.stored(f.player,2)==compost,"Removed leprechaun accepted stale menu");
    require(!Native950Leprechaun.isLeprechaun(NPC.createNative950Diagnostic(30408,f.player)),"Retired Um leprechaun was given invented storage");
   }finally{f.player.getControlerManager().forceStop();if(!a.hasFinished())World.removeNative950Npc(a);World.removeNative950Npc(b);view.close();}
  }
 }
 private static byte[] save(Native950ProductionUiAcceptance.Fixture f)throws IOException{ByteArrayOutputStream bytes=new ByteArrayOutputStream();Native950FeatureState.capture(f.player).encode(new DataOutputStream(bytes));return bytes.toByteArray();}
 private static void npc(Native950ProductionUiAcceptance.Fixture f,NPC n,int option){int opcode=option==1?60:107;ByteBuf b=Unpooled.buffer(4);b.writeByte((opcode+f.clientCipher.getAsInt())&255);b.writeByte(0);b.writeByte(n.getIndex()>>>8);b.writeByte(n.getIndex()+128);f.send(b);}
 private static void use(Native950ProductionUiAcceptance.Fixture f,NPC n,int slot,int id){ByteBuf b=Unpooled.buffer(13);b.writeByte((19+f.clientCipher.getAsInt())&255);b.writeShort(n.getIndex());b.writeMediumLE(id);b.writeByte(0);b.writeShortLE(slot);b.writeInt((1473<<16)|5);f.send(b);}
 private static void require(boolean b,String m){if(!b)throw new IllegalStateException(m);}
}
