package com.rs.game.player.client;

import com.rs.game.*;import com.rs.game.npc.NPC;import com.rs.game.player.*;import java.util.*;

/** Instance-only Kalphite King and the shared hive's persistent optional shortcut. */
final class Native950BKalphiteKing implements Native950BossModule {
 static final String KEY="kalphite-king";
 static final WorldTile HOME=new WorldTile(2973,1758,0),ENTRY=new WorldTile(2974,1746,0),OUTSIDE=new WorldTile(2971,1656,0);
 static final Native950BossAreas.Area ARENA=Native950BossAreas.rect(2960,1746,2990,1774,0);
 final Native950BossInstanceSpec spec;
 final Native950BossEntrances.Entrance[] entrances={new Native950BossEntrances.Entrance(82014,new WorldTile(2971,1657,0),new String[]{"Enter","Join instance","Rejoin last instance"},new Native950BossEntrances.Kind[]{Native950BossEntrances.Kind.START_PRIVATE,Native950BossEntrances.Kind.JOIN_PRIVATE,Native950BossEntrances.Kind.REJOIN_PRIVATE})};
 Native950BKalphiteKing(){
  Native950BossLairState.register(KEY,82022,17711,v->v==0?82023:v==1?82024:-1,true,0);
  spec=Native950BossInstanceSpec.builder(KEY).template(Native950Instances.Template.timed(KEY,new WorldTile(30,18,0),new Native950Instances.Copy(368,216,8,8,0,0,0,0,0)))
   .arrival(ENTRY).exit(OUTSIDE).grave(new WorldTile(2952,1635,0)).maxPlayers(200).timerMaxPlayers(1).spawnSpeeds(true).instanceStruct(28664,-1)
   .onBuilt(s->{Native950BossBattle b=s.open(ARENA,Native950BossRandom.live());b.setLootPolicy(Native950BKalphiteKingRewards.policy());b.setAddRewards(17156,Native950BossBattle.AddRewards.TASKS_ONLY);int form=16697+b.random().between(0,2);b.spawn(form,HOME,new Native950BKalphiteKingEncounter());}).build();
 }
 public String key(){return KEY;}
 public int[] objectIds(){return new int[]{82014,82016,82022,82023,82024};}
 public List<Native950BossStanding.Row> standing(){return Collections.singletonList(new Native950BossStanding.Row(16697,2975,1759,0,Native950BossStanding.Action.SUPPRESS,KEY,"The King exists only in private instances"));}
 boolean shortcut(WorldObject o){return o!=null&&o.getPlane()==0&&o.getX()==2962&&o.getY()==1658&&(o.getId()==82022||o.getId()==82023||o.getId()==82024);}
 public boolean acceptsObject(Player p,WorldObject o,int op){if(p==null||o==null)return false;if(shortcut(o))return op==1;
  if(o.getId()==82014)return o.getX()==2971&&o.getY()==1657&&o.getPlane()==0&&op>=1&&op<=3;
  Native950BossInstances.Session s=Native950BossInstances.of(p);WorldTile t=s!=null&&KEY.equals(s.key())?s.instance().tileOf(new WorldTile(2972,1741,0)):null;
  return op==5&&o.getId()==82016&&t!=null&&o.getX()==t.getX()&&o.getY()==t.getY()&&o.getPlane()==t.getPlane();
 }
 public void useObject(Player p,WorldObject o,int op){if(!acceptsObject(p,o,op))return;
  if(shortcut(o)){if(Native950BossLairState.value(p,17711)==0){if(p.getX()<2965){p.sendMessage("You can't clear the debris from this side.");return;}Native950BossLairState.set(p,17711,1);p.sendMessage("You clear some of the debris, allowing you to crawl through.");return;}
   if(p.getSkills().getLevel(Skills.AGILITY)<23){p.sendMessage("You need level 23 Agility to squeeze through this tunnel.");return;}p.setNextWorldTile(new WorldTile(p.getX()<2965?2967:2961,1658,0));return;}
  if(o.getId()==82016){Native950BossInstances.leave(p);return;}
  Native950BossEntrances.use(this,entrances,p,o,op,spec,null,null);
 }
 public WorldTile portalDestination(){return new WorldTile(OUTSIDE);}
 public WorldTile devTile(){return new WorldTile(OUTSIDE);}
 public WorldTile graveTile(Player p){Native950BossInstances.Session s=Native950BossInstances.of(p);return s!=null&&KEY.equals(s.key())?new WorldTile(2952,1635,0):null;}
 public void verifyCacheBindings(){Native950BossProfiles.verify(KEY);Native950BossDropTables.verify(KEY);Native950BossPresentation.verify(KEY);Native950BossEntrances.verify(entrances);if(!Native950BossAreas.floorFree(HOME,5))throw new IllegalStateException("Kalphite King home blocked");}
}
