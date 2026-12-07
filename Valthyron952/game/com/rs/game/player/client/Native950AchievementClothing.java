package com.rs.game.player.client;
import com.rs.game.*;import com.rs.game.npc.NPC;import com.rs.game.player.Player;import java.util.*;
/** Wiki36863903: actual Change-clothes editor access through Thessalia, never Talk-to or a preview. */
final class Native950AchievementClothing {
 static final Object APPROACH=new Object();
 static void capture(Player p,NPC n){p.getTemporaryAttributtes().put(APPROACH,new Claim(p,n));}
 static boolean approached(Player p,NPC n){Object v=p.getTemporaryAttributtes().remove(APPROACH);return v instanceof Claim&&((Claim)v).npc==n&&((Claim)v).session();}
 static boolean mapped(NPC n){return n!=null&&n.getId()==548&&Native950World.getInstance().isAuthoredNpc(n)&&Native950QuestNpcs.owner(n)==null&&n.getRespawnTile()!=null&&n.getRespawnTile().matches(new WorldTile(3204,3417,0));}
 static final class Claim {
  final Player p;final NPC npc;final Object channel,controller,instance;final WorldTile from,at;final boolean qualified;boolean used;
  Claim(Player p,NPC n){this.p=p;npc=n;channel=p.getRealChannel();controller=p.getControlerManager().getControler();instance=Native950Instances.of(p);from=new WorldTile(p);at=new WorldTile(n);qualified=mapped(n)&&instance==null;}
  boolean session(){return Native950AchievementEarthAltar.live(p)&&channel==p.getRealChannel()&&controller==p.getControlerManager().getControler()&&instance==Native950Instances.of(p)&&at.matches(npc)&&World.containsNPC(npc)&&!npc.hasFinished()&&!npc.isDead()&&!npc.isCantInteract()&&npc.getId()==548&&p.getNextWorldTile()==null&&!p.isLocked()&&(!qualified||mapped(npc));}
  boolean current(){return session()&&from.matches(p)&&Native950QuestReach.nearNpc(p,npc,3);}
  void opened(){if(used)return;used=true;if(!qualified||!current()||!Native950Clothing.isOpen(p))return;verify();try{Native950FeatureState before=Native950FeatureState.stored(p);TreeMap<Integer,Integer> j=Native950AchievementEvents.decode(before.get(301));j.put(935<<16,1);Native950FeatureState after=before.with(301,Native950AchievementEvents.encode(j));if(!Native950FarmingPlanterPurchase.saveFits(p,after,301))return;after.commit(p);Native950AchievementEvents.publish(p);}catch(IllegalArgumentException full){p.sendMessage("Your achievement progress could not fit in saved storage.");}}
 }
 static void verify(){Native950QuestPinFile.verify("/native950/achievement-clothing-pins.properties");Native950AchievementDefinitions.Definition d=Native950AchievementDefinitions.get(935);if(d==null||d.removed||!"Strike a Pose".equals(d.name)||d.completion.size()!=1)throw new IllegalStateException("Clothing task drift");Native950AchievementDefinitions.Condition c=d.completion.get(0);if(c.kind!=Native950AchievementDefinitions.Kind.VARBIT||c.target!=1||!Arrays.equals(c.ids,new int[]{15562}))throw new IllegalStateException("Clothing task condition drift");}
 private Native950AchievementClothing(){}
}
