package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.game.*;
import com.rs.game.npc.NPC;
import com.rs.game.player.Skills;
import com.rs.game.route.RouteFinder;
import com.rs.game.route.strategy.ObjectStrategy;
import com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser;
import com.rs.utils.data.parsers.npcs.NPCStatsDataParser;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;

/** Actual-cache chamber resources and encrypted object/NPC/backpack packets; no player save writes. */
public final class Native950DaemonheimResourcesAcceptance{
 public static void main(String[]args)throws Exception{System.setProperty("native950.dungeoneering.chambers","true"); /* big8: the reserved-chamber fixture; play uses generated floors */ 
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
  if(args.length>1)com.rs.utils.DataPaths.install(Paths.get(args[1]));
  Cache.initFlatReadOnly(Paths.get(args[0]));NPCCombatDefinitionsDataParser.init();NPCStatsDataParser.init();
  Native950World.getInstance().execute(()->{
   Native950DaemonheimResources.verifyCacheBindings();
   try(Native950ProductionUiAcceptance.Fixture f=new Native950ProductionUiAcceptance.Fixture()){
    Native950MeleeCombat combat=new Native950MeleeCombat(Thread.currentThread());combat.attach(f.player);
    Native950NpcView view=new Native950NpcView(null,null);
    java.lang.reflect.Field field=Native950Interactions.class.getDeclaredField("npcView");field.setAccessible(true);field.set(f.input,view);
    try{
     for(int skill:new int[]{Skills.WOODCUTTING,Skills.MINING,Skills.FISHING,Skills.FIREMAKING,Skills.COOKING,Skills.SMITHING})f.level(skill,1);
     f.level(Skills.DUNGEONEERING,120);Native950Dungeoneering.progress(f.player).complete(1,120);
     move(f,Native950Dungeoneering.outside());
     String started=Native950Dungeoneering.start(f.player,1,Native950DungeoneeringRewards.COMPLEXITY_HIGH,0);
     require(Native950Dungeoneering.run(f.player)!=null,"Floor start failed: "+started);
     Native950Dungeoneering.Run run=Native950Dungeoneering.run(f.player);
     Native950DaemonheimResources.Resources r=run.resources;
     require(r!=null&&r.objects.size()==4&&r.fish!=null,"High-complexity nodes missing");
     move(f,Native950Dungeoneering.entry(run.room));f.clear();
     f.give(1925,28);f.run(2);double fullXp=f.xp(Skills.WOODCUTTING);
     approach(f,r.tree);f.object(r.tree,1);f.run(10);
     require(r.branches==5&&f.amount(17682)==0&&f.xp(Skills.WOODCUTTING)==fullXp,"Full backpack depleted resources or awarded XP");
     f.clear();approach(f,r.tree);f.object(r.tree,1);f.run(5);
     int firstBranches=f.amount(17682);require(firstBranches>0&&firstBranches<5,"Gathering cadence is not delayed");
     f.input.walking();f.run(8);require(f.amount(17682)==firstBranches,"Interrupted gathering continued producing");
     f.object(r.tree,1);f.run(30);
     require(f.amount(17682)==5&&r.branches==0,"Tree did not yield/deplete exactly five branches: amount="+f.amount(17682)+" left="+r.branches+" action="+f.player.getActionManager().getAction()+" position="+f.player+" teleported="+f.player.hasTeleported()+" combat="+f.player.isUnderCombat());
     require(f.xp(Skills.WOODCUTTING)>0,"Woodcutting XP missing");
     double wood=f.xp(Skills.WOODCUTTING);f.object(r.tree,1);f.run(8);
     require(f.amount(17682)==5&&f.xp(Skills.WOODCUTTING)==wood,"Stale tree duplicated output");
     approach(f,r.rock);f.object(r.rock,1);f.run(30);
     require(f.amount(17630)==5&&r.ores==0&&f.xp(Skills.MINING)>0,"Ore loop failed");
     WorldObject furnace=find(run.room,50191);approach(f,furnace);f.object(furnace,1);f.run(30);
     require(f.amount(17630)==0&&f.amount(17650)==5,"Furnace exchange failed");
     WorldObject anvil=find(run.room,50197);approach(f,anvil);f.object(anvil,1);f.run(30);
     require(f.amount(17650)==0&&f.amount(17885)==100&&f.xp(Skills.SMITHING)>0,"Arrowhead smithing failed");
     approach(f,r.range);f.object(r.range,1);f.run(4);require(r.range.getId()==49972&&f.amount(17682)==4,"Range filling failed");
     f.object(r.range,1);f.run(8);require(r.range.getId()==49982&&f.xp(Skills.FIREMAKING)>0,"Range lighting failed");
     io.netty.channel.embedded.EmbeddedChannel strangerChannel=new io.netty.channel.embedded.EmbeddedChannel();
     com.rs.game.player.Player stranger=com.rs.game.player.Player.createNative950("dungeon-stranger",new WorldTile(f.player),strangerChannel);
     stranger.setActive(true);
     require(!Native950DaemonheimResources.fish(stranger,r.fish,1)&&r.fishes==14,"Another adventurer used the owner's fishing node");
     strangerChannel.finishAndReleaseAll();
     approach(f,r.pond);view.synchronize(f.player,f.channel,15,true);f.drain();require(view.canInteract(f.player,r.fish.getIndex()),"Fishing spot was not published");
     npc(f,r.fish);f.run(40);
     require(f.amount(17797)==14&&f.amount(17796)==0&&r.fishes==0&&r.fish.hasFinished(),"Finite bait/catch/depletion failed");
     require(f.xp(Skills.FISHING)>0,"Fishing XP missing");
     f.level(Skills.COOKING,99);double cook=f.xp(Skills.COOKING);
     approach(f,r.range);f.object(r.range,1);f.run(65);
     require(f.amount(17797)==0&&f.amount(18159)==14&&f.xp(Skills.COOKING)>cook,"Cooking exchange/XP failed");
     f.level(Skills.HITPOINTS,99);f.player.setHitpoints(1);int hp=f.player.getHitpoints();f.run(2);f.button(18159,1);f.run(2);
     require(f.amount(18159)==13&&f.player.getHitpoints()>hp,"Dungeon food was not edible through the native backpack: count="+f.amount(18159)+" hp="+f.player.getHitpoints()+" max="+f.player.getMaxHitpoints());
     // r6 skillingfix: wiki "Heim crab": "It heals 200 life points" = 20 engine hit points (1 engine HP = 10 LP).
     // Round 5 healed the legacy pre-EoC 20 x 10 = 200 engine (2,000 LP), capped only by the maximum.
     require(f.player.getMaxHitpoints()>hp+200&&f.player.getHitpoints()==hp+20,"Heim crab must heal 200 life points (20 engine), healed "+(f.player.getHitpoints()-hp)+" engine");
     // An outsider with the same cached object id cannot use another player's resource state.
     require(!Native950DaemonheimResources.handlesFish(r.fish,1),"Depleted fishing spot remains actionable");
     f.give(1925,1);f.run(2);Native950Dungeoneering.onLogout(f.player);
     require(f.amount(1925)==1,"Retirement removed an outside item");
     for(com.rs.game.item.Item item:f.player.getInventory().items.getItems())require(item==null||!Native950DaemonheimResources.isDungeonItem(item.getId()),"Dungeon item escaped logout");
     for(WorldObject object:r.objects)require(World.getObjectWithSlot(object,2)==null,"Resource scenery leaked after retirement");
     require(World.getNPCs().isEmpty(),"Dungeon NPC leaked after retirement");
     for(int room=0;room<4;room++){
      Native950Dungeoneering.Run probe=new Native950Dungeoneering.Run(room,1,120,1,0,Native950Dungeoneering.guardianId(1),0);
      Native950Dungeoneering.verifyRoom(room,2);Native950DaemonheimResources.spawn(f.player,probe);
      Native950Dungeoneering.verifyRoom(room,2);Native950DaemonheimResources.retire(f.player,probe);
     }
    }finally{Native950Dungeoneering.onLogout(f.player);combat.detach(f.player);combat.clear();view.close();}
   }return null;
  }).get(120,TimeUnit.SECONDS);
  System.out.println("PASS: 147 cache pins; four chamber footprints; full-backpack/cancellation/ownership gates; encrypted finite Woodcutting/Mining/Fishing, bait, smelting/arrowheads, range Firemaking/Cooking, eating and logout cleanup.");
  System.out.println("LIMIT: authored solo-room resources; five branches/ores and fourteen fish, deterministic gathering; arrowheads are the current smithing recipe set.");
 }
 private static void npc(Native950ProductionUiAcceptance.Fixture f,NPC npc){ByteBuf b=Unpooled.buffer(4);b.writeByte((60+f.clientCipher.getAsInt())&255);b.writeByte(0);b.writeByte(npc.getIndex()>>>8);b.writeByte(npc.getIndex()+128);f.send(b);}
 private static WorldObject find(int room,int id){int y0=Native950Dungeoneering.ROOM_Y[room];for(int x=112;x<128;x++)for(int y=y0;y<y0+16;y++){WorldObject o=World.getObjectWithSlot(new WorldTile(x,y,0),2);if(o!=null&&o.getId()==id)return o;}throw new IllegalStateException("Station missing: "+id);}
 private static void approach(Native950ProductionUiAcceptance.Fixture f,WorldObject object){
  for(int radius=1;radius<=5;radius++)for(int dx=-radius;dx<=radius;dx++)for(int dy=-radius;dy<=radius;dy++){
   WorldTile t=new WorldTile(object.getX()+dx,object.getY()+dy,0);if(!World.isFloorFree(0,t.getX(),t.getY(),1))continue;
   if(RouteFinder.findRoute(0,t.getX(),t.getY(),0,1,new ObjectStrategy(object),false)==0&&!RouteFinder.lastIsAlternative()){move(f,t);return;}
  }throw new IllegalStateException("No route to "+object);
 }
 private static void move(Native950ProductionUiAcceptance.Fixture f,WorldTile tile){f.input.walking();f.player.resetWalkSteps();f.player.unlock();f.player.setNextWorldTile(null);f.player.setLocation(tile);World.updateEntityRegion(f.player);f.player.loadMapRegions();f.player.setClientHasLoadedMapRegion();f.player.resetMasks();f.run(2);}
 private static void require(boolean b,String m){if(!b)throw new IllegalStateException(m);}
}