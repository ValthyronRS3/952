package com.rs.game.player.client;
import com.rs.cache.Cache;import com.rs.game.*;import com.rs.game.npc.NPC;import com.rs.game.player.controllers.Controller;import com.rs.game.route.RouteFinder;import com.rs.game.route.strategy.*;import com.rs.network.protocol.modern950.Native950Protocol.ServerPacket;import io.netty.buffer.*;import java.nio.file.Paths;import java.util.*;import java.util.concurrent.TimeUnit;
/** Current real-map sailing endpoints and encrypted Talk/Sail/options/cancellation. */
public final class Native950TransportsAcceptance {
 public static void main(String[]a)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");Cache.initFlatReadOnly(Paths.get(a[0]));
  Native950World.getInstance().execute(()->{check();return null;}).get(90,TimeUnit.SECONDS);
  System.out.println("PASS:4 actual cache pins; current Taverley and Daemonheim pier scenery/clear landing; idempotent two-NPC population; encrypted Talk1/Sail3 and explicit free-passage choices in both directions; landing paths; removed/remote/retiredNPC, stale dialogue, changed controller, lock, walk and missing destination boat refusal.");
  System.out.println("LIMIT: Taverley-Daemonheim only; no sailing map/cutscene, Shadow Reef entry, retired Al Kharid shipmaster or quest-only Bryll interactions.");
 }
 static void check()throws Exception{
  Native950Transports.verifyCacheBindings();Native950Transports.Port[]ports={Native950Transports.TAVERLEY,Native950Transports.DAEMONHEIM};List<NPC> created=new ArrayList<>();
  try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
   Native950NpcView view=new Native950NpcView(null,null);java.lang.reflect.Field field=Native950Interactions.class.getDeclaredField("npcView");field.setAccessible(true);field.set(f.input,view);
   try{for(Native950Transports.Port port:ports){World.getRegion(port.anchor.getRegionId(),true);require(Native950Transports.populateRegion(port.anchor.getRegionId())==1&&Native950Transports.populateRegion(port.anchor.getRegionId())==0,"Current port did not populate exactly once: "+port.name);
     for(NPC n:World.getNPCs())if(n!=null&&n.getId()==port.npc&&n.matches(port.anchor)){created.add(n);break;}}
    require(created.size()==2,"Current sailors missing");f.give(995,91);f.give(1925,1);int coins=f.amount(995);
    for(int option:new int[]{1,3})for(int i=0;i<ports.length;i++){
     NPC n=created.get(i);approach(f,n);publish(f,view);int scripts=f.count(ServerPacket.RUNCLIENTSCRIPT);npc(f,n,option);f.run(3);
     require(f.player.getDialogueManager().getDialogue() instanceof Native950Transports.Passage&&f.count(ServerPacket.RUNCLIENTSCRIPT)>scripts,"Encrypted sailing option did not render choices");
     f.response(1188,8);f.run(3);Native950Transports.Port dest=ports[1-i];require(f.player.matches(dest.arrival)&&f.amount(995)==coins&&f.amount(1925)==1,"Free sailing lost items or used wrong landing");
     WorldTile onshore=dest==Native950Transports.TAVERLEY?new WorldTile(2878,3442,0):new WorldTile(3450,3724,0);World.getRegion(onshore.getRegionId(),true);
     int route=RouteFinder.findRoute(0,f.player.getX(),f.player.getY(),0,1,new FixedTileStrategy(onshore.getX(),onshore.getY()),false);require(route>=0&&!RouteFinder.lastIsAlternative(),"Arrival is stranded from onshore route: "+dest.name);
    }
    NPC bryll=created.get(0);approach(f,bryll);publish(f,view);npc(f,bryll,3);f.run(3);WorldTile before=new WorldTile(f.player);f.response(1188,13);f.run(2);require(f.player.matches(before)&&!f.player.getDialogueManager().hasDialogue(),"Cancel sailed or stayed open");
    npc(f,bryll,3);f.run(2);f.input.walking();f.response(1188,8);f.run(2);require(f.player.matches(before),"Walking retained pending passage");
    npc(f,bryll,3);f.run(2);f.player.lock();f.response(1188,8);f.run(2);require(f.player.matches(before)&&f.player.getNextWorldTile()==null,"Locked response sailed");f.player.unlock();f.input.walking();
    npc(f,bryll,3);f.run(2);f.player.getControlerManager().startControler(new Controller(){public void start(){}});f.response(1188,8);f.run(2);require(f.player.matches(before),"Changed controller retained passage");f.player.getControlerManager().forceStop();
    npc(f,bryll,3);f.run(2);Native950Transports.Port dest=ports[1];WorldObject boat=World.getObjectWithSlot(new WorldTile(dest.bx,dest.by,0),2);World.removeObject(boat);try{f.response(1188,8);f.run(2);require(f.player.matches(before),"Missing destination boat sailed");}finally{World.spawnObject(boat);}
    require(!Native950Transports.handles(NPC.createNative950Diagnostic(9708,new WorldTile(3254,3170,0)),3),"Retired Al Kharid route revived");
    require(!Native950Transports.handles(NPC.createNative950Diagnostic(14889,new WorldTile(2874,3410,0)),3),"Misplaced legacy Bryll was accepted");
    require(!Native950Transports.handles(NPC.createNative950Diagnostic(26046,ports[0].anchor),1),"Quest Bryll was turned into a sailor");
    npc(f,bryll,3);f.run(2);Native950World.getInstance().removeAuthoredNpc(bryll);World.removeNative950Npc(bryll);f.response(1188,8);f.run(2);require(f.player.matches(before),"Removed sailor retained pending passage");
   }finally{f.player.getControlerManager().forceStop();view.close();for(NPC n:created){Native950World.getInstance().removeAuthoredNpc(n);if(!n.hasFinished())World.removeNative950Npc(n);}}
  }
 }
 static void approach(Native950ProductionUiAcceptance.Fixture f,NPC n){for(int dx=-1;dx<=1;dx++)for(int dy=-1;dy<=1;dy++){int x=n.getX()+dx,y=n.getY()+dy;if(!World.isFloorFree(0,x,y,1))continue;f.input.walking();f.player.unlock();f.player.setNextWorldTile(null);f.player.resetWalkSteps();f.player.setLocation(new WorldTile(x,y,0));World.updateEntityRegion(f.player);f.player.loadMapRegions();f.player.setClientHasLoadedMapRegion();f.player.resetMasks();f.run(3);if(Native950Transports.ready(f.player,n))return;}throw new IllegalStateException("No reachable sailor");}
 static void publish(Native950ProductionUiAcceptance.Fixture f,Native950NpcView view){view.synchronize(f.player,f.channel,15,true);f.drain();}
 static void npc(Native950ProductionUiAcceptance.Fixture f,NPC n,int option){ByteBuf b=Unpooled.buffer(4);b.writeByte(((option==1?60:27)+f.clientCipher.getAsInt())&255);b.writeByte(0);b.writeByte(n.getIndex()>>>8);b.writeByte(n.getIndex()+128);f.send(b);}
 static void require(boolean b,String message){if(!b)throw new IllegalStateException(message);}
}