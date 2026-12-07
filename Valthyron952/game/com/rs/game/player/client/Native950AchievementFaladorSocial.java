package com.rs.game.player.client;
import com.rs.game.WorldTile;import com.rs.game.npc.NPC;import com.rs.game.player.Player;import com.rs.game.player.dialogue.Dialogue;import java.util.*;

/** Wiki36635768/36696055: a paid Rising Sun drink, and Party Pete's actual greeting. */
final class Native950AchievementFaladorSocial {
    static final int[] IDS={736,3217,3218,659},X={2954,2957,2956,3052},Y={3373,3370,3373,3373},Z={0,0,1,0};
    static void verify(){Native950QuestPinFile.verify("/native950/achievement-falador-social-950.properties");int[] tasks={653,666},bits={15766,15776};for(int i=0;i<tasks.length;i++){Native950AchievementDefinitions.Condition c=Native950AchievementDefinitions.get(tasks[i]).completion.get(0);if(c.kind!=Native950AchievementDefinitions.Kind.VARBIT||c.ids[0]!=bits[i]||c.target!=1)throw new IllegalStateException("Falador social task cache drift");}}
    static int mapped(NPC n){if(n==null||!Native950World.getInstance().isAuthoredNpc(n))return -1;for(int i=0;i<IDS.length;i++)if(n.getId()==IDS[i]&&n.getX()==X[i]&&n.getY()==Y[i]&&n.getPlane()==Z[i]&&n.getRespawnTile()!=null&&n.getRespawnTile().matches(new WorldTile(X[i],Y[i],Z[i])))return i;return -1;}
    static boolean earned(Player p,int task){return Native950AchievementEvents.decode(Native950FeatureState.stored(p).get(301)).getOrDefault(task<<16,0)>0;}
    static Receipt purchase(Player p,NPC n,int price,int item,int amount){int row=mapped(n);return row>=0&&row<3&&price==3&&amount==1&&(item==1905||item==1907||item==1913)?capture(p,n,653):null;}
    static Receipt speech(Player p,NPC n,Dialogue owner){return mapped(n)==3&&p.getDialogueManager().getDialogue()==owner?capture(p,n,666):null;}
    static Receipt capture(Player p,NPC n,int task){if(p==null||earned(p,task)||!Native950QuestReach.nearNpc(p,n,3)||Native950Instances.of(p)!=null)return null;verify();return new Receipt(p,n,task);}
    static final class Receipt {
        final Player p;final NPC n;final int task,row;final Object channel,controller,dialogue;final WorldTile from,at;boolean used;
        Receipt(Player p,NPC n,int task){this.p=p;this.n=n;this.task=task;row=mapped(n);channel=p.getRealChannel();controller=p.getControlerManager().getControler();dialogue=p.getDialogueManager().getDialogue();from=new WorldTile(p);at=new WorldTile(n);}
        boolean current(){return !used&&mapped(n)==row&&Native950QuestReach.nearNpc(p,n,3)&&Native950Instances.of(p)==null&&from.matches(p)&&at.matches(n)&&channel==p.getRealChannel()&&controller==p.getControlerManager().getControler()&&dialogue!=null&&dialogue==p.getDialogueManager().getDialogue();}
        Native950FeatureState plan(){if(!current())return null;try{Native950FeatureState before=Native950FeatureState.stored(p);TreeMap<Integer,Integer> j=Native950AchievementEvents.decode(before.get(301));j.put(task<<16,1);Native950FeatureState next=before.with(301,Native950AchievementEvents.encode(j));return Native950FarmingPlanterPurchase.saveFits(p,next,301)?next:null;}catch(IllegalArgumentException full){return null;}}
        void commit(Native950FeatureState next){if(next==null||!current())return;used=true;Native950FeatureState.stored(p).with(301,next.get(301)).commit(p);Native950AchievementEvents.publish(p);}
        void spoken(String text){if(task!=666||!"Hi! I'm Party Pete. Welcome to the Party Room!".equals(text))return;commit(plan());}
    }
    private Native950AchievementFaladorSocial(){}
}
