package com.rs.game.player.client;
import com.rs.game.*;import com.rs.game.npc.NPC;import com.rs.game.player.Player;import com.rs.game.player.dialogue.Dialogue;import java.util.*;

/** Wiki36804877: the mapped Otto has actually explained a barbarian fishing technique. */
final class Native950AchievementOtto {
 static final WorldTile HUT=new WorldTile(2501,3487,0);
 static boolean earned(Player p){return Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(301)).getOrDefault(700<<16,0)>0;}
 static boolean mapped(NPC n){return n!=null&&n.isNative950()&&n.getId()==2725&&HUT.matches(n)&&n.getRespawnTile()!=null&&HUT.matches(n.getRespawnTile())&&World.containsNPC(n)&&!n.isDead()&&!n.hasFinished();}
 static Receipt capture(Player p,NPC n,Dialogue owner){if(p==null||earned(p)||!mapped(n)||!Native950QuestReach.nearNpc(p,n,3)||Native950Instances.of(p)!=null||p.getDialogueManager().getDialogue()!=owner)return null;verify();return new Receipt(p,n,owner);}
 static final class Receipt {
  final Player p;final NPC n;final Dialogue dialogue;final Object channel,controller;final WorldTile from;boolean used;
  Receipt(Player p,NPC n,Dialogue owner){this.p=p;this.n=n;dialogue=owner;channel=p.getRealChannel();controller=p.getControlerManager().getControler();from=new WorldTile(p);}
  boolean current(){return !used&&mapped(n)&&Native950QuestReach.nearNpc(p,n,3)&&Native950Instances.of(p)==null&&from.matches(p)&&channel==p.getRealChannel()&&controller==p.getControlerManager().getControler()&&dialogue==p.getDialogueManager().getDialogue();}
  void spoken(){if(!current())return;used=true;try{Native950FeatureState before=Native950FeatureState.stored(p);TreeMap<Integer,Integer> j=Native950AchievementEvents.decode(before.get(301));j.put(700<<16,1);Native950FeatureState next=before.with(301,Native950AchievementEvents.encode(j));if(!Native950FarmingPlanterPurchase.saveFits(p,next,301))return;next.commit(p);Native950AchievementEvents.publish(p);}catch(IllegalArgumentException full){p.sendMessage("Your achievement progress could not fit in saved storage.");}}
 }
 static void verify(){Native950QuestPinFile.verify("/native950/achievement-otto-950.properties");Native950AchievementDefinitions.Definition d=Native950AchievementDefinitions.get(700);if(d==null||d.removed||!"Oxymoron Incarnate".equals(d.name)||d.completion.size()!=1)throw new IllegalStateException("Changed Otto achievement");Native950AchievementDefinitions.Condition c=d.completion.get(0);if(c.kind!=Native950AchievementDefinitions.Kind.VARBIT||c.target!=1||!Arrays.equals(c.ids,new int[]{15715}))throw new IllegalStateException("Changed Otto condition");}
 private Native950AchievementOtto(){}
}
