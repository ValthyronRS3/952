package com.rs.game.player.client;
import com.rs.cache.Cache;
import com.rs.cache.loaders.NPCDefinitions;
import com.rs.game.World;
import com.rs.game.WorldTile;
import com.rs.game.item.Item;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import com.rs.game.player.Skills;
import com.rs.network.modern.Native950GameTransport;
import com.rs.network.modern.Native950Isaac;
import io.netty.channel.embedded.EmbeddedChannel;
import java.nio.file.Paths;
import java.util.concurrent.TimeUnit;
public final class ApproachProbe {
 public static void main(String[] args)throws Exception{
  System.setProperty(Native950World.SPAWNS_PROPERTY,"false");System.setProperty(Native950World.LEGACY_SPAWNS_PROPERTY,"false");
  Cache.initFlatReadOnly(Paths.get(args[0]));com.rs.utils.data.parsers.npcs.NPCCombatDefinitionsDataParser.init();com.rs.utils.data.parsers.npcs.NPCStatsDataParser.init();
  Native950World w=Native950World.getInstance();w.manualTicksForTest(true);
  w.execute(()->{for(int id:new int[]{12353,6260,8133})for(boolean run:new boolean[]{false,true})for(int gap:new int[]{2,3,4,7})scenario(id,run,gap);return null;}).get(180,TimeUnit.SECONDS);System.exit(0);
 }
 static WorldTile patch(){for(int x=2975;x<2987;x++)for(int y=4373;y<4385;y++){WorldTile t=new WorldTile(x,y,2);World.getRegion(t.getRegionId(),true);if(Native950MeleeReach.clearFootprint(t,14))return t;}throw new AssertionError("no 14x14 patch");}
 static void scenario(int id,boolean run,int gap){
  WorldTile home=patch();int size=NPCDefinitions.getNPCDefinitions(id).size;
  Native950GameTransport transport=new Native950GameTransport(new Native950Isaac(new int[]{1,2,3,4}),new Native950Isaac(new int[]{5,6,7,8}),Thread.currentThread());EmbeddedChannel channel=new EmbeddedChannel(transport);
  Player p=Player.createNative950("approachtest",home.transform(size-1+gap,0,0),channel);p.setActive(true);p.setRunning(run);World.addNative950Player(p,1);World.updateEntityRegion(p);p.loadMapRegions();p.setClientHasLoadedMapRegion();p.setNextWorldTile(null);p.resetMasks();
  for(int skill:new int[]{Skills.ATTACK,Skills.STRENGTH,Skills.DEFENCE,Skills.HITPOINTS}){p.getSkills().setXp(skill,Skills.getXPForLevel(skill,99));p.getSkills().set(skill,99);}p.setHitpoints(990);p.getEquipment().getItems().set(3,new Item(1307));
  NPC n=NPC.createNative950(id,home,size);World.addNative950Npc(n);World.updateEntityRegion(n);n.loadMapRegions();n.setRun(false);
  Native950NpcCombatProfile profile=new Native950NpcCombatProfile(id,size,100,100000,1,1,0,4,3,100,-1,-1,-1,0,0);
  Native950MeleeCombat c=new Native950MeleeCombat(Thread.currentThread(),new Native950MeleeCombat.Rolls(){public boolean accurate(long a,long d){return false;}public int damage(int m){return 0;}public double unit(){return 1;}});
  c.attach(p);Native950Abilities.attach(p);c.attachEncounter(n,profile,new Native950BossEncounter(){},null);
  try{
   String refusal=c.attack(p,n);if(refusal!=null)throw new AssertionError(refusal);
   StringBuilder trace=new StringBuilder();int lastPx=p.getX(),lastPy=p.getY(),lastNx=n.getX(),lastNy=n.getY(),changes=0;
   for(int tick=0;tick<18;tick++){p.resetMasks();n.resetMasks();Native950Abilities.tick(p);c.beforeMovement();p.processMovement();n.processNative950Movement();c.afterMovement();
    if(tick>=8&&(lastPx!=p.getX()||lastPy!=p.getY()||lastNx!=n.getX()||lastNy!=n.getY()))changes++;
    trace.append(" ").append(tick).append(":p").append(p.getX()-home.getX()).append(",").append(p.getY()-home.getY()).append("/n").append(n.getX()-home.getX()).append(",").append(n.getY()-home.getY()).append("[q").append(p.getWalkSteps().size()).append(",").append(n.getWalkSteps().size()).append("]");
    lastPx=p.getX();lastPy=p.getY();lastNx=n.getX();lastNy=n.getY();
   }
   System.out.println("TRACE id="+id+" size="+size+" run="+run+" gap="+gap+" lateChanges="+changes+" reachable="+Native950MeleeReach.canReach(p,n)+trace);
  }finally{c.detach(p);c.clear();Native950Abilities.close(p);World.removeNative950Npc(n);World.removeNative950Player(p);channel.finishAndReleaseAll();}
 }
}

