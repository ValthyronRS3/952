package com.rs.game.player.client;
import com.rs.game.*;import com.rs.game.npc.NPC;import com.rs.game.player.Player;import java.util.*;
/** Wiki36635566: actual bank access through a mapped Draynor banker or counter. */
final class Native950AchievementDraynorBank {
 static final int TASK=821,BIT=15473;
 static boolean banker(NPC n){if(n==null||!n.isNative950()||!Native950World.getInstance().isAuthoredNpc(n)||!Native950Cities.placed().contains(n)||!World.containsNPC(n)||n.isDead()||n.hasFinished()||Native950QuestNpcs.owner(n)!=null||n.getRespawnTile()==null)return false;int y=n.getId()==4459?3241:n.getId()==4457?3242:n.getId()==4458?3244:n.getId()==4456?3245:-1;return y>0&&n.getX()==3090&&n.getY()==y&&n.getPlane()==0&&n.getRespawnTile().matches(n);}
 static boolean booth(WorldObject o){if(o==null||o.getPlane()!=0||o.getX()!=3091||o.getType()!=10||o.getRotation()!=3)return false;int y=o.getY(),id=y==3240||y==3242||y==3245?2012:y==3241||y==3244?2015:y==3243?2019:-1;return id==o.getId()&&Native950QuestReach.current(o);}
 static Claim capture(Player p,NPC n,int option){Native950Bankers.Service service=Native950Bankers.npcService(n,option);return banker(n)&&(service==Native950Bankers.Service.BANK||service==Native950Bankers.Service.TALK)?new Claim(p,n,null):null;}
 static Claim capture(Player p,WorldObject o,int option){return booth(o)&&Native950Bankers.objectService(o,option)==Native950Bankers.Service.BANK?new Claim(p,null,o):null;}
 static final class Claim {
  final Player p;final NPC npc;final WorldObject object;final Object channel,controller,instance;final Native950Containers containers;final long generation;WorldTile from;boolean used;
  Claim(Player p,NPC n,WorldObject o){this.p=p;npc=n;object=o;channel=p.getRealChannel();controller=p.getControlerManager().getControler();instance=Native950Instances.of(p);containers=Native950Skilling.containers(p);generation=p.getNative950TeleportArrivalGeneration();}
  boolean session(){return !used&&Native950AchievementEarthAltar.live(p)&&!p.isLocked()&&!p.isStunned()&&!p.closeInterfaceLocked&&!p.isNative950ForceMovementActive()&&p.getNextWorldTile()==null&&p.getNative950TeleportArrivalGeneration()==generation&&channel==p.getRealChannel()&&controller==p.getControlerManager().getControler()&&instance==null&&Native950Instances.of(p)==null&&containers!=null&&containers==Native950Skilling.containers(p)&&(npc!=null?banker(npc):booth(object));}
  boolean near(){return npc!=null?Native950QuestReach.nearNpc(p,npc,3):Native950QuestReach.beside(p,object);}
  void arm(){if(session()&&near())from=new WorldTile(p);}
  boolean current(){return session()&&from!=null&&from.matches(p)&&near();}
  void opened(NPC n,WorldObject o,boolean realOpen){if(!realOpen||npc!=n||object!=o||!current()||Native950BankPin.locked(p))return;used=true;verify();try{Native950FeatureState before=Native950FeatureState.stored(p);TreeMap<Integer,Integer> j=Native950AchievementEvents.decode(before.get(301));j.put(TASK<<16,1);Native950FeatureState next=before.with(301,Native950AchievementEvents.encode(j));if(!Native950FarmingPlanterPurchase.saveFits(p,next,301))return;next.commit(p);Native950AchievementEvents.publish(p);}catch(IllegalArgumentException full){p.sendMessage("Your achievement progress could not fit in saved storage.");}}
 }
 static void verify(){Native950QuestPinFile.verify("/native950/achievement-draynor-bank-pins.properties");Native950AchievementDefinitions.Definition d=Native950AchievementDefinitions.get(TASK);if(d==null||d.removed||!"Money Down the Drayn".equals(d.name)||!d.requirements.isEmpty()||d.completion.size()!=1)throw new IllegalStateException("Draynor bank task drift");Native950AchievementDefinitions.Condition c=d.completion.get(0);if(c.kind!=Native950AchievementDefinitions.Kind.VARBIT||c.target!=1||!Arrays.equals(c.ids,new int[]{BIT}))throw new IllegalStateException("Draynor bank condition drift");}
 private Native950AchievementDraynorBank(){}
}
