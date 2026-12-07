package com.rs.game.player.client;
import com.rs.game.*;import com.rs.game.npc.NPC;import com.rs.game.player.Player;import java.util.*;

/** Wiki36637189: the actual Musa Point customs ferry, after its paid journey arrives. */
final class Native950AchievementKaramjaFerry {
 private static final Object PENDING=new Object();
 static final class Receipt {final Object channel,controller;final WorldTile to,request;final long generation;Receipt(Player p,WorldTile to){channel=p.getRealChannel();controller=p.getControlerManager().getControler();this.to=new WorldTile(to);request=p.getNextWorldTile();generation=p.getNative950TeleportArrivalGeneration()+1;}}
 static boolean live(Player p){return p!=null&&p.isNative950()&&p.isActive()&&!p.hasFinished()&&!p.isDead()&&p.getRealChannel()!=null&&p.getRealChannel().isActive();}
 static void departed(Player p,NPC source,int from,WorldTile origin,WorldTile to,Object channel,Object controller){
  p.getTemporaryAttributtes().remove(PENDING);
  Native950KaramjaFerry.Port port=Native950KaramjaFerry.PORTS[1],destination=Native950KaramjaFerry.PORTS[0];
  if(from!=1||!live(p)||!origin.matches(p)||channel!=p.getRealChannel()||controller!=p.getControlerManager().getControler()||Native950Instances.of(p)!=null
    ||source==null||!Native950World.getInstance().isAuthoredNpc(source)||!World.containsNPC(source)||source.isDead()||source.hasFinished()||source.getId()!=port.npc||!port.anchor.matches(source)||!port.anchor.matches(source.getRespawnTile())
    ||p.getPlane()!=0||!p.withinDistance(source,3)||!Native950NpcReach.canInteract(p,source)||!to.matches(destination.arrival)||p.getNextWorldTile()==null||!to.matches(p.getNextWorldTile()))return;
  p.getTemporaryAttributtes().put(PENDING,new Receipt(p,to));
 }
 static void arrived(Player p){
  Object value=p.getTemporaryAttributtes().get(PENDING);if(!(value instanceof Receipt))return;Receipt r=(Receipt)value;
  if(p.getNative950TeleportArrivalGeneration()<r.generation&&p.getNextWorldTile()==r.request)return;p.getTemporaryAttributtes().remove(PENDING);
  if(!live(p)||p.getRealChannel()!=r.channel||p.getControlerManager().getControler()!=r.controller||Native950Instances.of(p)!=null||!p.hasNative950TeleportArrival(r.generation,r.request)||!r.to.matches(p))return;
  verify();try{Native950FeatureState before=Native950FeatureState.stored(p);TreeMap<Integer,Integer> rows=Native950AchievementEvents.decode(before.get(301));rows.put(738<<16,1);Native950FeatureState after=before.with(301,Native950AchievementEvents.encode(rows));if(!Native950FarmingPlanterPurchase.saveFits(p,after,301))return;after.commit(p);Native950AchievementEvents.publish(p);}catch(IllegalArgumentException full){p.sendMessage("Your achievement progress could not fit in saved storage.");}
 }
 static void verify(){Native950QuestPinFile.verify("/native950/achievement-karamja-ferry-950.properties");Native950AchievementDefinitions.Definition d=Native950AchievementDefinitions.get(738);if(d==null||d.removed||!"Put to Port in Port Sarim".equals(d.name)||d.completion.size()!=1)throw new IllegalStateException("Changed ferry achievement");Native950AchievementDefinitions.Condition c=d.completion.get(0);if(c.kind!=Native950AchievementDefinitions.Kind.VARBIT||c.target!=1||!Arrays.equals(c.ids,new int[]{15965}))throw new IllegalStateException("Changed ferry achievement condition");}
 private Native950AchievementKaramjaFerry(){}
}
