package com.rs.game.player.client;
import com.rs.game.*;import com.rs.game.npc.NPC;import com.rs.game.player.*;import java.util.*;
/** The five authentic opponents implemented by the 910 Tower, in their current native arena forms. */
final class Native950DominionNormal {
 static final String KEY=Native950BDominionTower.KEY;
 static final int[] SCENARIOS={20,22,25,28,38},IDS={14514,14522,14483,22787,14548},QUESTS={120,243,46,61,4};
 static final String[] NAMES={"Barrelchest","Evil Chicken","Bouncer","Black Knight Titan","Elvarg"};
 static final WorldTile[] HOMES={new WorldTile(3685,6174,2),new WorldTile(3686,6304,2),new WorldTile(3685,6303,2),new WorldTile(3686,6176,2),new WorldTile(3684,6174,2)};
 static final Native950BossAreas.Area SMALL=Native950BossAreas.rect(3665,6288,3694,6319,2),AREA=Native950BossAreas.union(Native950BDominionTower.AREA,SMALL);
 final Native950BDominionTower module;final Native950BossInstances.Session session;final Native950BossBattle battle;final Player player;final boolean freestyle;
 int index,floors;boolean complete,between;NPC npc;Encounter encounter;
 Native950DominionNormal(Native950BDominionTower m,Native950BossInstances.Session s,Native950BossBattle b,Player p,boolean free,int selected){module=m;session=s;battle=b;player=p;freestyle=free;index=selected;}
 static int index(int scenario){for(int i=0;i<SCENARIOS.length;i++)if(SCENARIOS[i]==scenario)return i;return -1;}
 static int seen(Player p){return Native950BossState.getInt(p,KEY,4,0);}
 static int best(Player p){return Native950BossState.getInt(p,KEY,5,0);}
 static String refusal(Player p,boolean free,int selected){String no=Native950BDominionTower.towerRefusal(p);if(no!=null)return no;if(selected<0||selected>=IDS.length)return "That Tower opponent is unavailable.";if(Native950QuestRegistry.status(p,QUESTS[selected])!=2)return "Complete the quest for this opponent first.";if(free&&(seen(p)&(1<<selected))==0)return "Defeat this opponent in Endurance before selecting it for Freestyle.";return null;}
 static List<Integer> eligible(Player p){List<Integer> a=new ArrayList<>();for(int i=0;i<IDS.length;i++)if(Native950QuestRegistry.status(p,QUESTS[i])==2)a.add(i);return a;}
 static int choose(Player p){List<Integer>a=eligible(p);return a.isEmpty()?-1:Native950BossRandom.live().pick(a);}
 // Cache enums5222/5223 do not name their server-side scaling formula. Keep the 910 level*10 policy, without account boosts.
 int reward(){return Native950BossProfiles.row(KEY,IDS[index]).level*10;}
 WorldTile arrival(){return new WorldTile(3673,index==1||index==2?6304:6176,2);}
 void spawn(){between=false;encounter=new Encounter(this);npc=battle.spawn(IDS[index],HOMES[index],encounter);battle.after(1,"target-dominion-normal",b->{if(!complete&&encounter.fight!=null)encounter.fight.setTarget(player);});}
 void won(){if(complete||between||npc==null||!npc.isDead())return;between=true;floors++;if(freestyle){complete=true;player.sendMessage("Freestyle complete. This practice match awards no Dominion Factor or Tower kill count.");return;}
  int df=Native950BDominionTower.factor(player),kc=Native950BDominionTower.kills(player),earned=Math.min(reward(),Math.max(0,1000000-df));
  Native950FeatureState next=Native950FeatureState.stored(player);next=put(next,0,df+earned);next=put(next,1,kc==Integer.MAX_VALUE?kc:kc+1);next=put(next,4,seen(player)|(1<<index));next=put(next,5,Math.max(best(player),floors));if(next!=null)next.commit(player);
  Native950LeaguesDesert.dominionBoss(player);
  player.sendMessage("Endurance floor "+floors+" cleared. You earn "+earned+" Dominion Factor. Use the stairs for the next floor, or leave to claim your rewards.");if(floors>=250){complete=true;player.sendMessage("The tower is incredibly impressed with your skills. You have climbed as high as he is willing to allow.");}
 }
 static Native950FeatureState put(Native950FeatureState base,int slot,int value){return base==null?null:Native950BossState.apply(base,KEY,slot,java.nio.ByteBuffer.allocate(4).putInt(value).array());}
 void next(int selected){if(complete||!between||freestyle||floors>=250)return;if(selected<0||selected>=IDS.length||Native950QuestRegistry.status(player,QUESTS[selected])!=2)return;if(npc!=null&&Native950BossBattle.of(npc)==battle)battle.remove(npc);index=selected;player.setNextWorldTile(battle.tile(arrival()));spawn();}
 void finish(){complete=true;between=false;}
 static void verify(){for(int i=0;i<IDS.length;i++){if(!Native950BossAreas.floorFree(HOMES[i],Native950BossProfiles.row(KEY,IDS[i]).size))throw new IllegalStateException("Dominion normal home blocked "+IDS[i]);}if(!Native950BossAreas.floorFree(new WorldTile(3673,6304,2),1))throw new IllegalStateException("Dominion small-pillar arrival blocked");}
 static final class Encounter implements Native950BossEncounter {
  final Native950DominionNormal run;Native950BossFight fight;long next,breath;String last="none";
  Encounter(Native950DominionNormal r){run=r;}
  public void attached(Native950BossFight f){fight=f;f.setRespawn(Native950BossFight.Respawn.NEVER);next=f.now()+3;breath=f.now()+8;}
  public boolean move(Native950BossFight f){return run.index==3||f.target()!=null&&f.distance(f.target())<=1;}
  public boolean tick(Native950BossFight f){Player p=f.target();if(run.complete||run.between||p==null||p.isDead()||f.npc().isDead())return false;
   if(run.index==4&&f.now()>=breath&&f.distance(p)<=12&&f.npc().clipedProjectile(p,false)){breath=f.now()+(f.distance(p)<=1?8:4);dragonfire(p);}
   if(run.index!=0&&run.index!=1)return true;
   if(f.now()<next||!f.npc().clipedProjectile(p,false)||f.distance(p)>12)return false;next=f.now()+Native950BossProfiles.row(KEY,f.npc().getId()).speedTicks;
   boolean melee=run.index==0&&f.distance(p)<=1;last=run.index==1?"Magic":melee?"Anchor":"Earthquake";
   Native950BossProfiles.Row row=Native950BossProfiles.row(KEY,f.npc().getId());if(row.attackAnim>=0)f.animate(row.attackAnim);
   Native950BossFight.Result hit=f.hit(p,Native950BossAttack.of(melee?Native950BossAttack.Type.MELEE:run.index==1?Native950BossAttack.Type.MAGIC:Native950BossAttack.Type.RANGED).name(last).range(0,row.maxLifePoints[melee?0:run.index==1?2:1]).build());
   if(run.index==0&&hit.applied()){f.drainPrayer(p,f.random().between(1,65));if(f.random().chance(.2))p.getPrayer().closeAllPrayers();if(!hit.missed()&&hit.lifePoints()>0)f.drainSkill(p,Skills.DEFENCE,1);}return false;
  }
  void dragonfire(Player p){last="Dragonfire";boolean unprotected=Native950Dragonfire.protection(p)==Native950Dragonfire.NONE&&!Native950Dragonfire.shield(p)&&!Native950CombatPrayer.protecting(p,Native950CombatStyles.MAGIC);Native950BossFight.Result hit=fight.hit(p,Native950BossAttack.of(Native950BossAttack.Type.MAGIC).name("Elvarg dragonfire").range(0,1500).accuracy(Native950BossAttack.Accuracy.ALWAYS).dragonfire("DOMINION_ELVARG").build());if(unprotected&&hit.applied()&&hit.lifePoints()>0){Native950QDragonSlayer.drain(p);int base=p.getSkills().getLevelForXp(Skills.NECROMANCY);fight.drainSkill(p,Skills.NECROMANCY,Math.max(1,base/10));}}
  public void died(Native950BossFight f,Player p){run.won();}
  public void left(Native950BossFight f,Player p,Native950BossFight.Leave why){if(why==Native950BossFight.Leave.DEATH||why==Native950BossFight.Leave.LOGOUT)run.finish();}
 }
 static {List<String[]> rows=new ArrayList<>();for(int potion=0;potion<3;potion++)for(boolean shield:new boolean[]{false,true})for(boolean prayer:new boolean[]{false,true}){int cap=potion==2||potion==1&&shield?0:shield?1000:potion==1?900:1500;if(prayer)cap/=2;rows.add(new String[]{""+potion,""+shield,""+prayer,"cap",""+cap,cap==0?"You are fully protected from Elvarg's dragonfire.":"Elvarg breathes dragonfire!","https://runescape.wiki/w/Elvarg"});}Native950Dragonfire.registerTier("DOMINION_ELVARG",new Native950Dragonfire.Table(rows));}
}
