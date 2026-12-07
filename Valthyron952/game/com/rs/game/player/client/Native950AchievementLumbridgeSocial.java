package com.rs.game.player.client;
import com.rs.game.*;import com.rs.game.npc.NPC;import com.rs.game.player.Player;import com.rs.game.player.dialogue.Dialogue;import java.util.*;

/** Current Wiki transcripts37088719/36844418: a real Duke greeting or completed warning explanation. */
final class Native950AchievementLumbridgeSocial {
 private static NPC actualDuke;
 static void dataSpawned(NPC n,int id,int x,int y,int plane){if(id==741&&x==3212&&y==3220&&plane==1)actualDuke=n;}
 static final WorldTile DUKE=new WorldTile(3212,3220,1),DOOM=new WorldTile(3230,3228,0);
 static final String GREETING="Greetings. Welcome to my castle.",WARNING="Do you need to turn on any warnings right now?";
 static boolean earned(Player p,int task){return Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(301)).getOrDefault(task<<16,0)>0;}
 static int mapped(NPC n){if(n==null||!n.isNative950()||!World.containsNPC(n)||n.hasFinished()||n.isDead()||n.getRespawnTile()==null)return -1;
  if(n.getId()==741&&n==actualDuke&&DUKE.matches(n.getRespawnTile())&&n.getPlane()==DUKE.getPlane()&&n.withinDistance(DUKE,Native950World.DATA_WANDER_RADIUS))return 784;
  if(n.getId()==3777&&Native950World.getInstance().isAuthoredNpc(n)&&Native950Cities.placed().contains(n)&&DOOM.matches(n)&&DOOM.matches(n.getRespawnTile()))return 785;return -1;}
 static Receipt speech(Player p,NPC n,Dialogue owner){int task=mapped(n);if(p==null||task<0||earned(p,task)||!Native950QuestReach.nearNpc(p,n,3)||Native950Instances.of(p)!=null||owner==null||p.getDialogueManager().getDialogue()!=owner)return null;verify();return new Receipt(p,n,owner,task);}
 static final class Receipt {
  final Player p;final NPC n;final Dialogue dialogue;final int task;final Object channel,controller;final WorldTile from,at;boolean used;
  Receipt(Player p,NPC n,Dialogue owner,int task){this.p=p;this.n=n;dialogue=owner;this.task=task;channel=p.getRealChannel();controller=p.getControlerManager().getControler();from=new WorldTile(p);at=new WorldTile(n);}
  boolean current(){return !used&&mapped(n)==task&&Native950QuestReach.nearNpc(p,n,3)&&Native950Instances.of(p)==null&&from.matches(p)&&at.matches(n)&&channel==p.getRealChannel()&&controller==p.getControlerManager().getControler()&&dialogue==p.getDialogueManager().getDialogue();}
  void spoken(String text){if(task==785?!WARNING.equals(text):!GREETING.equals(text)&&!"What, another one? You adventurers do like to stockpile, don't you... any particular dragon in mind?".equals(text)&&!"A knight going on a dragon quest, hmm? What dragon do you intend to slay?".equals(text))return;if(!current())return;used=true;
   try{Native950FeatureState before=Native950FeatureState.stored(p);TreeMap<Integer,Integer> rows=Native950AchievementEvents.decode(before.get(301));rows.put(task<<16,1);Native950FeatureState next=before.with(301,Native950AchievementEvents.encode(rows));if(!Native950FarmingPlanterPurchase.saveFits(p,next,301))return;next.commit(p);Native950AchievementEvents.publish(p);}catch(IllegalArgumentException full){p.sendMessage("Your achievement progress could not fit in saved storage.");}}
 }
 static void verify(){Native950QuestPinFile.verify("/native950/achievement-lumbridge-social-950.properties");int[] ids={784,785},bits={15440,15436};String[] names={"Hail to the Duke, Baby","Doom!"};for(int i=0;i<ids.length;i++){Native950AchievementDefinitions.Definition d=Native950AchievementDefinitions.get(ids[i]);if(d==null||d.removed||!names[i].equals(d.name)||d.completion.size()!=1)throw new IllegalStateException("Changed Lumbridge social task");Native950AchievementDefinitions.Condition c=d.completion.get(0);if(c.kind!=Native950AchievementDefinitions.Kind.VARBIT||c.target!=1||!Arrays.equals(c.ids,new int[]{bits[i]}))throw new IllegalStateException("Changed Lumbridge social condition");}}
 private Native950AchievementLumbridgeSocial(){}
}
