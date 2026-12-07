package com.rs.game.player.client;
import com.rs.game.*;import com.rs.game.npc.NPC;import com.rs.game.player.Player;import java.util.*;
/** Wiki36783863: the native ordinary combat owner supplies the credited dungeon kill. */
final class Native950AchievementIceIcy {
 static final int ID=671,BIT=15786;
 private static final Map<Native950MeleeCombat.Fighter,Integer> RECEIVED=new WeakHashMap<>();
 static void verify(){Native950QuestPinFile.verify("/native950/achievement-ice-icy-950.properties");Native950AchievementDefinitions.Definition d=Native950AchievementDefinitions.get(ID);if(d==null||d.removed||!"Ice the Icy".equals(d.name)||d.completion.size()!=1)throw new IllegalStateException("Changed Ice the Icy");Native950AchievementDefinitions.Condition c=d.completion.get(0);if(c.kind!=Native950AchievementDefinitions.Kind.VARBIT||c.ids.length!=1||c.ids[0]!=BIT||c.target!=1)throw new IllegalStateException("Changed Ice the Icy completion");}
 static boolean home(NPC n){if(n==null)return false;WorldTile t=n.getRespawnTile();if(t==null||t.getPlane()!=0)return false;return n.getId()==3072&&t.getX()==3061&&t.getY()==9573||n.getId()==4687&&(t.getX()==3057&&t.getY()==9573||t.getX()==3063&&t.getY()==9571);}
 static boolean dungeon(WorldTile t){return t!=null&&t.getPlane()==0&&t.getX()>=2944&&t.getX()<=3071&&t.getY()>=9472&&t.getY()<=9599;}
 static Native950FeatureState marked(Player p){try{Native950FeatureState base=Native950FeatureState.stored(p);TreeMap<Integer,Integer> j=Native950AchievementEvents.decode(base.get(301));j.put(ID<<16,1);Native950FeatureState next=base.with(301,Native950AchievementEvents.encode(j));return Native950FarmingPlanterPurchase.saveFits(p,next,301)?next:null;}catch(IllegalArgumentException|IllegalStateException failure){return null;}}
 static void killed(Player p,NPC n){if(p==null||n==null||!p.isNative950()||!p.isActive()||p.isDead()||p.hasFinished()||p.getRealChannel()==null||!p.getRealChannel().isActive()||!n.isDead()||n.hasFinished()||!World.containsNPC(n)||!home(n)||!dungeon(n)||!dungeon(p)||Native950Instances.of(p)!=null||n.getMostDamageReceivedSourcePlayer()!=p||p.getNative950Combat()==null||!Native950SlayerSpawns.placed().contains(n))return;
  Native950MeleeCombat.Fighter f=p.getNative950Combat().fighters.get(n);if(f==null||f.npc!=n||f.fight!=null||f.respawnAt<=0||!f.home.matches(n.getRespawnTile())||Objects.equals(RECEIVED.get(f),f.life))return;
  verify();RECEIVED.put(f,f.life);Native950FeatureState next=marked(p);if(next==null)return;next.commit(p);Native950AchievementSources.publishAtLeast(p,Native950AchievementDefinitions.get(ID).completion.get(0),1);
 }
 private Native950AchievementIceIcy(){}
}
