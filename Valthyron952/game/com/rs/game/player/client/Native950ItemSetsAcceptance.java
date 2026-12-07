package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.game.*;import com.rs.game.item.Item;import com.rs.game.npc.NPC;import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;import io.netty.buffer.*;import java.nio.file.Paths;import java.util.*;import java.util.concurrent.TimeUnit;
/** Actual encrypted clerk/grid/quantity inputs; no listeners, authentication or character-file writes. */
public final class Native950ItemSetsAcceptance {
 static int checks,inputs;
 public static void main(String[]a)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(a[0]));Native950ItemSets.verify();
  Native950World.getInstance().execute(()->{check();return null;}).get(180,TimeUnit.SECONDS);
  System.out.println("PASS:183 current item-set recipes, actual clerk/1719/1721/mode17 quantity packets, exact mounts/events, atomic capacity, noted overload, stale/forged/modified/closed rejects; "+checks+" checks /"+inputs+" encrypted inputs. No accounts written.");
 }
 static void check()throws Exception{
  try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
   Native950NpcView view=new Native950NpcView(null,null);java.lang.reflect.Field field=Native950Interactions.class.getDeclaredField("npcView");field.setAccessible(true);field.set(f.input,view);
   NPC clerk=NPC.createNative950Diagnostic(1419,f.player.transform(1,0,0));World.addNative950Npc(clerk);World.updateEntityRegion(clerk);f.run(2);view.synchronize(f.player,f.channel,15,true);f.drain();
   try{
    f.clear();open(f,clerk);
    require(frame(f,ServerPacket.IF_OPENSUB,(1448<<16)|3,1719),"Missing actual Sets subinterface frame");
    require(frame(f,ServerPacket.IF_OPENSUB,(1448<<16)|5,1721)&&frame(f,ServerPacket.IF_OPENSUB,(1448<<16)|7,1720),"Missing inventory/instructions mounts");
    require(events(f,1719,6,0,182,62)&&events(f,1721,7,0,27,1038),"Wrong inherited dynamic-cell event mask");
    for(Native950ItemSets.Recipe r:Native950ItemSets.recipes()){
     f.clear();for(int id:r.parts)f.give(id,1);f.run(2);open(f,clerk);
     button(f,1719,6,r.ordinal,r.id,1);f.run(1);require(f.count(ServerPacket.IF_SETTEXT)>0,"No Components text");
     button(f,1719,6,r.ordinal,r.id,2);f.run(1);require(f.amount(r.id)==1,"Cannot pack "+r.id);
     for(int id:r.parts)require(f.amount(id)==0,"Packing retained component "+id);
     button(f,1721,7,f.slot(r.id),r.id,2);f.run(1);require(f.amount(r.id)==0,"Cannot unpack "+r.id);
     for(int id:r.parts)require(f.amount(id)==1,"Unpacking omitted component "+id);
    }
    Native950ItemSets.Recipe r=Native950ItemSets.recipe(11814);f.clear();for(int id:r.parts)f.give(id,3);f.run(2);open(f,clerk);
    button(f,1719,6,r.ordinal,r.id,3);quantity(f,3);f.run(1);require(f.amount(r.id)==3,"Pack-X did not exchange3");quantity(f,3);require(f.amount(r.id)==3,"Count replay mutated inventory");
    button(f,1721,7,f.slot(r.id),r.id,3);quantity(f,3);f.run(1);require(f.amount(r.id)==0,"Unpack-X did not exchange3");for(int id:r.parts)require(f.amount(id)==3,"Unpack-X lost units");
    f.clear();f.give(r.id,1);f.give(1511,27);f.run(2);open(f,clerk);button(f,1721,7,f.slot(r.id),r.id,2);f.run(1);require(f.amount(r.id)==1&&f.amount(1511)==27,"Full backpack lost contents");
    f.clear();for(int id:r.parts)f.give(id,1);f.run(2);open(f,clerk);f.player.getInventory().getItem(f.slot(r.parts[0])).setCharges(8);
    button(f,1719,6,r.ordinal,r.id,2);f.run(1);require(f.amount(r.id)==0&&f.amount(r.parts[0])==1,"Modified piece packed");
    f.clear();for(int id:r.parts)f.give(id,1);f.run(2);open(f,clerk);button(f,1719,6,r.ordinal+1,r.id,2);button(f,1719,5,r.ordinal,r.id,2);require(f.amount(r.id)==0,"Forged catalog row accepted");
    button(f,1719,6,r.ordinal,r.id,3);Item original=f.player.getInventory().getItem(0);f.player.getInventory().items.set(0,new Item(original.getId(),original.getAmount()));quantity(f,1);f.run(1);require(f.amount(r.id)==0,"Replaced source accepted pending-X");
    button(f,1719,6,r.ordinal,r.id,3);quantity(f,Long.MAX_VALUE);f.run(1);require(f.amount(r.id)==0,"Invalid count consumed parts");
    f.input.walking();button(f,1719,6,r.ordinal,r.id,2);require(f.amount(r.id)==0,"Closed screen accepted grid click");
    open(f,clerk);f.player.lock();button(f,1719,6,r.ordinal,r.id,2);require(f.amount(r.id)==0,"Locked player exchanged");f.player.unlock();
    Native950ItemSets.Recipe overload=Native950ItemSets.recipe(55193);f.clear();for(int id:overload.parts)f.give(id,200000);f.run(2);open(f,clerk);
    button(f,1719,6,overload.ordinal,overload.id,3);quantity(f,200000);f.run(1);require(f.amount(overload.id)==200000,"Large noted overload packing failed");
    button(f,1721,7,f.slot(overload.id),overload.id,3);quantity(f,200000);f.run(1);require(f.amount(overload.id)==0,"Large noted overload unpacking failed");for(int id:overload.parts)require(f.amount(id)==200000,"Noted overload units lost");
    f.clear();for(int id:r.parts)f.give(id,1);f.run(2);open(f,clerk);World.removeNative950Npc(clerk);button(f,1719,6,r.ordinal,r.id,2);require(f.amount(r.id)==0,"Removed clerk processed exchange");
    require(Native950ItemSets.recipe(19590).parts[2]==19419,"Old Armadyl skirt typo survived");require(Native950ItemSets.recipe(19580).parts.length==4,"Third age set invented a staff");require(Native950ItemSets.recipe(11864).parts.length==4,"Dragonhide set omitted boots");
   }finally{if(!clerk.hasFinished())World.removeNative950Npc(clerk);view.close();}
  }
 }
 static void open(Native950ProductionThirdPassAcceptance.Fixture f,NPC n){ByteBuf b=Unpooled.buffer(4);b.writeByte((60+f.clientCipher.getAsInt())&255);b.writeByte(0);b.writeByte(n.getIndex()>>>8);b.writeByte(n.getIndex()+128);f.send(b);inputs++;f.run(4);require(f.player.getInterfaceManager().getInterfaceParentId(105)==(1448<<16|3),"Encrypted Exchange did not mount the trading page");button(f,1477,715,11,-1,1);f.run(2);require(f.player.getInterfaceManager().getInterfaceParentId(1719)==(1448<<16|3),"Sets tab did not mount the native Sets page");}
 static void button(Native950ProductionThirdPassAcceptance.Fixture f,int face,int component,int slot,int id,int op){int h=face<<16|component;int[] codes={18,122,89,100,81};ByteBuf b=Unpooled.buffer(10);b.writeByte((codes[op-1]+f.clientCipher.getAsInt())&255);b.writeMedium(id);b.writeByte(h>>>16);b.writeByte(h>>>24);b.writeByte(h);b.writeByte(h>>>8);b.writeShort(slot);f.send(b);inputs++;}
 static void quantity(Native950ProductionThirdPassAcceptance.Fixture f,long n){ByteBuf b=Unpooled.buffer(9);b.writeByte((120+f.clientCipher.getAsInt())&255);b.writeLong(n);f.send(b);inputs++;}
 static boolean frame(Native950ProductionThirdPassAcceptance.Fixture f,ServerPacket kind,int parent,int face){for(Native950ProductionThirdPassAcceptance.Fixture.CapturedPacket p:f.captured){if(p.kind!=kind)continue;byte[] b=p.body;int h=(b[0]&255)<<24|(b[1]&255)<<16|(b[2]&255)<<8|b[3]&255;int id=(b[16]-128&255)|(b[17]&255)<<8;if(h==parent&&id==face)return true;}return false;}
 static boolean events(Native950ProductionThirdPassAcceptance.Fixture f,int face,int component,int from,int to,int mask){for(Native950ProductionThirdPassAcceptance.Fixture.CapturedPacket p:f.captured){if(p.kind!=ServerPacket.IF_SETEVENTS)continue;byte[] b=p.body;int m=(b[0]&255)<<8|b[1]&255|(b[2]&255)<<24|(b[3]&255)<<16;int h=b[8]&255|(b[9]&255)<<8|(b[10]&255)<<16|(b[11]&255)<<24;if(h==(face<<16|component)&&m==mask&&((b[4]&255)<<8|b[5]&255)==to&&((b[6]&255)<<8|(b[7]-128&255))==from)return true;}return false;}
 static void require(boolean b,String s){checks++;if(!b)throw new AssertionError(s);}
}
