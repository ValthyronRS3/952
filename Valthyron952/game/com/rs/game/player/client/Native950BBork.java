package com.rs.game.player.client;
import com.rs.game.WorldObject;
import com.rs.game.WorldTile;
import com.rs.game.npc.NPC;
import com.rs.game.player.Player;
import java.util.*;
/** Repeat Bork chamber, current post-Dailyscape rules: solo and no daily lockout. */
final class Native950BBork implements Native950BossModule {
 static final String KEY="bork";
 static final WorldTile PORTAL=new WorldTile(3142,5545,0),OUTSIDE=new WorldTile(3143,5545,0),ARRIVAL=new WorldTile(3114,5528,0),EXIT=new WorldTile(3115,5528,0),HOME=new WorldTile(3100,5536,0),ELITE=new WorldTile(3102,5540,0);
 static final Native950BossAreas.Area ARENA=Native950BossAreas.rect(3086,5525,3117,5549,0);
 private final Native950BossInstanceSpec spec=Native950BossInstanceSpec.builder(KEY).localSolo()
  .template(Native950Instances.Template.local(KEY,new WorldTile(34,8,0),new Native950Instances.Copy(385,690,5,4,0,0,0,0,0)))
  .arrival(ARRIVAL).exit(OUTSIDE).grave(OUTSIDE).timerMaxPlayers(0)
  .entryRefusal(p->Native950BossQuestGates.refusal(p,287,"enter Bork's chamber"))
  .onBuilt(s->{Native950BossBattle b=s.open(ARENA,Native950BossRandom.live());
   b.setLootPolicy(Native950BossLoot.Policy.custom((battle,n,kit)->{if(kit.ranking().isEmpty())return;Player owner=kit.ranking().keySet().iterator().next();List<com.rs.game.item.Item> loot=new ArrayList<>(kit.roll("main"));loot.addAll(kit.roll("charms"));loot.addAll(kit.roll("clues"));kit.award(owner,loot,Native950BossLoot.Destination.GROUND);}));
   b.setAddRewards(7135,Native950BossBattle.AddRewards.TASKS_ONLY);b.setAddRewards(7137,Native950BossBattle.AddRewards.NONE);
   NPC boss=b.spawn(7134,HOME,new Native950BBorkEncounter());b.spawn(7137,ELITE,new Native950BBorkEncounter.Elite(boss));
  }).build();
 public String key(){return KEY;}
 public int[] npcIds(){return new int[]{7134,7135,7137};}
 public int[] objectIds(){return new int[]{77745};}
 public List<Native950BossStanding.Row> standing(){return Arrays.asList(new Native950BossStanding.Row(7134,3098,5535,0,Native950BossStanding.Action.SUPPRESS,KEY,"Bork is a per-player encounter"),new Native950BossStanding.Row(7137,3110,5537,0,Native950BossStanding.Action.SUPPRESS,KEY,"Elite belongs to Bork's private chamber"));}
 public boolean acceptsObject(Player p,WorldObject o,int option){if(o==null||o.getId()!=77745||option!=1)return false;if(same(o,PORTAL))return true;Native950BossInstances.Session s=Native950BossInstances.of(p);return s!=null&&KEY.equals(s.key())&&same(o,s.instance().tileOf(EXIT));}
 public void useObject(Player p,WorldObject o,int option){if(!acceptsObject(p,o,option))return;if(same(o,PORTAL))Native950BossInstances.create(p,spec,new Native950BossInstances.Settings());else Native950BossInstances.leave(p);}
 public WorldTile approach(Player p,WorldObject o,int option){return option==1&&o!=null&&same(o,PORTAL)?new WorldTile(OUTSIDE):null;}
 public WorldTile graveTile(Player p){Native950BossInstances.Session s=Native950BossInstances.of(p);return s!=null&&KEY.equals(s.key())?new WorldTile(OUTSIDE):null;}
 // Bork is not attunable through War's Retreat; Max Guild's distinct portal owns its own choices.
 public WorldTile devTile(){return new WorldTile(OUTSIDE);}
 public void verifyCacheBindings(){Native950BossProfiles.verify(KEY);Native950BossPresentation.verify(KEY);if(!Native950BossAreas.floorFree(HOME,3)||!Native950BossAreas.floorFree(ELITE,1)||!Native950BossAreas.floorFree(ARRIVAL,1))throw new IllegalStateException("Bork chamber floor changed");}
 private static boolean same(WorldTile a,WorldTile b){return a!=null&&b!=null&&a.getX()==b.getX()&&a.getY()==b.getY()&&a.getPlane()==b.getPlane();}
}
