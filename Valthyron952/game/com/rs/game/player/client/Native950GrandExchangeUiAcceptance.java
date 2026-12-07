package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;
import io.netty.buffer.*;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;
/** Real encrypted UI routes without a bound save store: no economy or accounts are written. */
public final class Native950GrandExchangeUiAcceptance {
 private static int checks,inputs;
 public static void main(String[] args)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(args[0]));Native950GrandExchangeUi.verify();
  Native950World.getInstance().execute(()->{check();return null;}).get(180,TimeUnit.SECONDS);
  System.out.println("GE UI PASS: "+checks+" assertions / "+inputs+" encrypted inputs; clerk/page mounts, 8 offer frames, search32, inline114, longprice120, history, collection109, stale/locked/closed guards. No accounts or economy written.");
 }
 private static void check()throws Exception{
  try(Native950ProductionThirdPassAcceptance.Fixture f=new Native950ProductionThirdPassAcceptance.Fixture()){
   Native950NpcView view=new Native950NpcView(null,null);java.lang.reflect.Field vf=Native950Interactions.class.getDeclaredField("npcView");vf.setAccessible(true);vf.set(f.input,view);
   NPC clerk=NPC.createNative950Diagnostic(1419,f.player.transform(1,0,0));World.addNative950Npc(clerk);World.updateEntityRegion(clerk);f.run(2);view.synchronize(f.player,f.channel,15,true);f.drain();
   Native950GrandExchangeUi ui=Native950GrandExchangeUi.forPlayer(f.player);require(ui!=null,"Missing player-owned GE UI");
   try{
    f.clear();open(f,clerk);require(ui.validContext(),"Clerk context missing");require(f.count(ServerPacket.UPDATE_GE_OFFER)>=8,"Did not publish eight native offer84 frames");
    require(Native950ItemSetsAcceptance.frame(f,ServerPacket.IF_OPENSUB,(1448<<16)|3,105),"GE105 not mounted");require(Native950ItemSetsAcceptance.frame(f,ServerPacket.IF_OPENSUB,(1448<<16)|5,107),"Sell inventory107 not mounted");
    selection(f,1511);require(ui.selectedItemId()==-1,"Selection without owned draft accepted");
    button(f,105,16,-1,-1,1);selection(f,1511);f.run(1);require(ui.selectedItemId()==1511,"Search32 item selection failed");
    require(number(ui,"quantity")==1,"New search quantity");button(f,105,175,-1,-1,1);require(number(ui,"quantity")==10,"Native first +10 should replace initial one");
    button(f,105,170,-1,-1,1);require(ui.inputActive(),"Inline quantity did not own reply");count(f,114,123);require(number(ui,"quantity")==123&&!ui.inputActive(),"Native int count114 not consumed");count(f,114,999);require(number(ui,"quantity")==123,"Unsolicited int count changed draft");
    button(f,105,185,-1,-1,1);count(f,120,5000000000L);f.run(1);require(number(ui,"price")==5000000000L,"Long price truncated");require(f.count(ServerPacket.VARP_LONG)>0,"Long price packet not sent");button(f,1477,715,3,-1,1);require(number(ui,"quantity")==123&&number(ui,"price")==5000000000L,"Same-page refresh discarded edited draft");
    button(f,105,172,1,-1,1);require(number(ui,"quantity")==123,"Forged static actor accepted");
    f.player.lock();button(f,105,172,-1,-1,1);require(number(ui,"quantity")==123,"Locked player edited draft");f.player.unlock();
    button(f,105,193,-1,-1,2);count(f,120,37);require(number(ui,"percentUp")==37,"Custom percent mode17 failed");button(f,105,193,-1,-1,1);require(number(ui,"price")==6850000000L,"Custom long percentage failed");
    f.give(1511,2);f.run(1);button(f,107,7,f.slot(1511),1521,1);require(ui.selectedItemId()==1511&&bool(ui,"buy"),"Stale sell identity changed draft");
    button(f,107,7,f.slot(1511),1511,1);require(!bool(ui,"buy")&&number(ui,"quantity")==2,"Sell selection did not use actual backpack");button(f,105,212,-1,-1,1);require(f.amount(1511)==2&&Native950GrandExchange.snapshot(f.player).get(0)==null,"Unavailable durable store permitted economic mutation");
    button(f,1477,715,7,-1,1);f.run(2);require(Native950ItemSetsAcceptance.frame(f,ServerPacket.IF_OPENSUB,(1448<<16)|3,1638),"History tab failed");require(f.scripts.contains(11602),"History list not rendered");
    button(f,1477,715,11,-1,1);Native950ItemSets.Recipe set=Native950ItemSets.recipe(11814);button(f,1719,6,set.ordinal,set.id,4);require(ui.selectedItemId()==11814&&bool(ui,"buy"),"Native Sets Buy-set failed to open a buy draft");
    ui.openCollection(()->true);f.run(1);require(Native950ItemSetsAcceptance.frame(f,ServerPacket.IF_OPENSUB,(1477<<16)|736,109),"Collection Box mount wrong");require(f.scripts.contains(4114),"Collection list not refreshed");f.player.lock();require(!ui.validContext(),"Locked player retained collection authority");f.player.unlock();require(Native950ItemSetsAcceptance.events(f,109,14,0,0,6)&&Native950ItemSetsAcceptance.events(f,109,14,2,2,6),"Collection backgrounds not armed");
    button(f,109,42,-1,-1,1);require(!ui.validContext(),"Collection close retained context");open(f,clerk);button(f,105,16,-1,-1,1);selection(f,1511);
    button(f,105,170,-1,-1,1);selection(f,1521);count(f,114,999);
    require(ui.selectedItemId()==1521&&number(ui,"quantity")==1&&!ui.inputActive(),"Old quantity reply changed a newly selected buy item");
    button(f,105,170,-1,-1,1);f.varps.remove(136);count(f,114,0);f.drain();
    require(Integer.valueOf(1).equals(f.varps.get(136)),"Rejected optimistic quantity was not restored in the client");
    button(f,105,185,-1,-1,1);int priceFrames=f.count(ServerPacket.VARP_LONG);count(f,120,Long.MAX_VALUE);f.drain();
    require(f.count(ServerPacket.VARP_LONG)>priceFrames&&number(ui,"price")==Native950GrandExchangeCatalog.guidePrice(1521),"Rejected optimistic price was not restored in the client");
    button(f,105,185,-1,-1,1);selection(f,1511);count(f,120,987654321L);
    require(number(ui,"price")==Native950GrandExchangeCatalog.guidePrice(1511)&&!ui.inputActive(),"Old price reply changed a newly selected buy item");
    f.give(1521,1);button(f,107,7,f.slot(1511),1511,1);button(f,105,170,-1,-1,1);button(f,107,7,f.slot(1521),1521,1);count(f,114,999);
    require(ui.selectedItemId()==1521&&number(ui,"quantity")==1&&!ui.inputActive(),"Old quantity reply changed a newly selected sell item");
    f.input.walking();selection(f,1521);require(ui.selectedItemId()==-1&&!ui.validContext(),"Closed GE accepted stale selection");
    require(Native950GrandExchangeUi.scalePrice(101,105,true)==106,"Retail percentage must truncate with min-one change");require(Native950GrandExchangeUi.scalePrice(1,105,true)==2,"Low price increase stalled");require(Native950GrandExchangeUi.scalePrice(2,95,false)==1,"Low price decrease stalled");require(Native950GrandExchangeUi.scalePrice(2147483649147483647L,199,true)==2147483649147483647L,"Long price overflow");
   }finally{if(!clerk.hasFinished())World.removeNative950Npc(clerk);view.close();}
  }
 }
 private static void open(Native950ProductionThirdPassAcceptance.Fixture f,NPC clerk){ByteBuf b=Unpooled.buffer(4);b.writeByte((60+f.clientCipher.getAsInt())&255);b.writeByte(0);b.writeByte(clerk.getIndex()>>>8);b.writeByte(clerk.getIndex()+128);f.send(b);inputs++;f.run(4);}
 private static void selection(Native950ProductionThirdPassAcceptance.Fixture f,int item){ByteBuf b=Unpooled.buffer(3);b.writeByte((32+f.clientCipher.getAsInt())&255);b.writeShort(item);f.send(b);inputs++;}
 private static void count(Native950ProductionThirdPassAcceptance.Fixture f,int opcode,long number){ByteBuf b=Unpooled.buffer(9);b.writeByte((opcode+f.clientCipher.getAsInt())&255);if(opcode==114)b.writeInt((int)number);else b.writeLong(number);f.send(b);inputs++;}
 private static void button(Native950ProductionThirdPassAcceptance.Fixture f,int face,int child,int slot,int item,int op){Native950ItemSetsAcceptance.button(f,face,child,slot,item,op);inputs++;}
 private static long number(Object target,String name)throws Exception{java.lang.reflect.Field field=target.getClass().getDeclaredField(name);field.setAccessible(true);return ((Number)field.get(target)).longValue();}
 private static boolean bool(Object target,String name)throws Exception{java.lang.reflect.Field field=target.getClass().getDeclaredField(name);field.setAccessible(true);return field.getBoolean(target);}
 private static void require(boolean valid,String text){checks++;if(!valid)throw new AssertionError(text);}
}
