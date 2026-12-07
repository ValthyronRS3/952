package com.rs.game.player.client;
import com.rs.game.*;import com.rs.game.npc.NPC;import com.rs.game.player.Player;
import java.util.*;import java.util.function.DoubleSupplier;
/** Wiki Stranger37002768: mortal pursuer; retained timers never follow a teleport. */
final class Native950QDesertStranger {
 static DoubleSupplier rolls=Math::random;
 static final Map<Player,Pursuer> RUNS=new IdentityHashMap<>();
 static int carried(Player p,Native950QDesertTreasure q){int mask=0;for(int i=0;i<4;i++)if(q.branches[i].finished(p)&&Native950QuestExchange.ordinaryHeld(p,Native950QDesertTreasure.DIAMONDS[i],1))mask|=1<<i;return mask;}
 static void received(Player p,Native950QDesertTreasure q,int id,boolean reclaim){Native950QDesertTrace old=Native950QDesertTrace.read(p);if(old==null||old.strangerDead||!q.ready(p)||q.installedMask(p)==15)return;int bit=0;for(int i=0;i<4;i++)if(Native950QDesertTreasure.DIAMONDS[i]==id)bit=1<<i;if(bit==0||!reclaim&&(old.seen&bit)!=0)return;
  // The Wiki quotes variable delays, not an RS3 probability table; the delay and spawn roll remain explicit local approximations.
  long seconds=reclaim?300+(long)(rolls.getAsDouble()*300):id==4671?600+(long)(rolls.getAsDouble()*300):90+(long)(rolls.getAsDouble()*30);
  long due=System.currentTimeMillis()+seconds*1000;Native950FeatureState plan=new Native950QDesertTrace(old.shadowTile,old.seen|bit,false,old.strangerDue==0?due:Math.min(due,old.strangerDue)).plan(p);if(plan!=null)plan.commit(p);
 }
 static boolean surface(Player p){return p.getPlane()==0&&p.getY()<6400&&!(p.getX()>=2800&&p.getX()<=2900&&p.getY()>=3730&&p.getY()<=3830)&&!Native950QDesertBlood.GRAVE.contains(p)&&Native950QDesertPyramid.floor(p)==0;}
 static void tick(Player p,Native950QDesertTreasure q){Pursuer run=RUNS.get(p);if(run!=null&&!run.valid()){if(!run.completed)run.retire();RUNS.remove(p);}if(!q.ready(p)||!Native950QDesertCombat.here(p))return;
  Native950QDesertTrace trace=Native950QDesertTrace.read(p);if(trace==null||trace.strangerDead||q.installedMask(p)==15)return;int carried=carried(p,q);for(int i=0;i<4;i++)if((carried&(1<<i))!=0&&(trace.seen&(1<<i))==0)received(p,q,Native950QDesertTreasure.DIAMONDS[i],false);
  trace=Native950QDesertTrace.read(p);if(trace==null||trace.strangerDue==0||System.currentTimeMillis()<trace.strangerDue)return;
  Native950FeatureState plan=new Native950QDesertTrace(trace.shadowTile,trace.seen,false,0).plan(p);if(plan==null)return;plan.commit(p);
  if(carried==0||RUNS.containsKey(p)||!surface(p)||rolls.getAsDouble()>=Integer.bitCount(carried)*0.25)return;
  WorldTile tile=null;for(int[]d:new int[][]{{2,0},{0,2},{-2,0},{0,-2}}){WorldTile t=new WorldTile(p.getX()+d[0],p.getY()+d[1],p.getPlane());if(Native950BossAreas.floorFree(t,1)){tile=t;break;}}if(tile==null)return;
  Pursuer next=new Pursuer(q,p,tile);RUNS.put(p,next);if(!next.spawn())RUNS.remove(p);
 }
 static final class Pursuer extends Native950QDesertCombat.Actor {
  Pursuer(Native950QDesertTreasure q,Player p,WorldTile tile){super(q.shadow,p,15,1919,tile,2900,58,58,Native950BossAreas.rect(tile.getX()-32,tile.getY()-32,tile.getX()+32,tile.getY()+32,tile.getPlane()),()->q.ready(p)&&q.installedMask(p)!=15&&Native950QDesertTrace.read(p)!=null&&!Native950QDesertTrace.read(p).strangerDead);}
  @Override public boolean tick(Native950BossFight f){if(!valid()||!f.inMelee(p)||f.now()<f.nextAttackTick())return false;f.setNextAttack(4);boolean special=rolls.getAsDouble()<0.2;f.hit(p,Native950BossAttack.of(Native950BossAttack.Type.MELEE).name(special?"Stranger dagger special":"Stranger dagger").range(0,special?5500:232).build());return false;}
  @Override void committedDeath(){Native950QDesertTrace old=Native950QDesertTrace.read(p);if(old==null)return;Native950FeatureState plan=new Native950QDesertTrace(old.shadowTile,old.seen,true,0).plan(p);if(plan!=null){plan.commit(p);Native950QuestGroundItems.spawnPrivate(p,526,1,new WorldTile(n));}}
 }
 static void clear(Player p){Pursuer r=RUNS.remove(p);if(r!=null)r.retire();}
 static String attackRefusal(Player p,NPC n){if(n.getId()!=1919)return null;Pursuer r=RUNS.get(p);return r!=null&&r.n==n&&r.valid()?null:"He has no interest in fighting you.";}
 private Native950QDesertStranger(){}
}
